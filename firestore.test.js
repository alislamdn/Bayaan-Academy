const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const TEACHER_UID = "teacher_uid_1";
const STUDENT_UID = "student_uid_1";
const PARENT_UID = "parent_uid_1";
const OUTSIDER_UID = "outsider_uid_9";
const STUDENT_EMAIL = "amina.student@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function pastDate(ms = 5000) {
  return new Date(Date.now() - ms);
}

async function seedQuranClassroom() {
  const now = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("classrooms").doc("quran_tajweed").set({
      title: "Quran & Tajweed",
      description: "Recitation and Makharij mastery",
      channelType: "CLASS",
      ownerId: TEACHER_UID,
      staffUids: [TEACHER_UID],
      studentUids: [],
      enrolledEmails: [STUDENT_EMAIL],
      approvedParentUids: [],
      muteStudentChat: false,
      proctorModeActive: true,
      dailyProgressEnabled: true,
      createdAt: now,
      updatedAt: now,
    });
  });
}

test("Unauthenticated users cannot read or write classrooms or profiles", async () => {
  await seedQuranClassroom();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("classrooms").get());
  await assertFails(unauthDb.collection("classrooms").doc("quran_tajweed").get());
  await assertFails(
    unauthDb.collection("users").doc("anon").set({
      uid: "anon",
      name: "Anon",
      email: "anon@example.com",
      role: "STUDENT",
      dailyProgressEnabled: false,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User profile: owner create/update succeeds, role escalation & cross-user read fail", async () => {
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, {
    email: "ustadh@bayaan.org",
    email_verified: true,
  }).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID, {
    email: "outsider@gmail.com",
    email_verified: true,
  }).firestore();

  const created = pastDate(10000);
  await assertSucceeds(
    teacherDb.collection("users").doc(TEACHER_UID).set({
      uid: TEACHER_UID,
      name: "Ustadh Tariq",
      email: "ustadh@bayaan.org",
      role: "TEACHER",
      institutionName: "Bayaan Academy",
      dailyProgressEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject ghost field / @DocumentId 'id'
  await assertFails(
    outsiderDb.collection("users").doc(OUTSIDER_UID).set({
      id: OUTSIDER_UID,
      uid: OUTSIDER_UID,
      name: "Outsider",
      email: "outsider@gmail.com",
      role: "STUDENT",
      dailyProgressEnabled: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject role self-escalation on update
  await assertFails(
    teacherDb.collection("users").doc(TEACHER_UID).update({
      role: "ADMIN",
      updatedAt: pastDate(),
    })
  );

  // Valid partial update succeeds
  await assertSucceeds(
    teacherDb.collection("users").doc(TEACHER_UID).update({
      name: "Ustadh Tariq Al-Amin",
      updatedAt: pastDate(),
    })
  );

  // Cross-user PII read denied
  await assertFails(outsiderDb.collection("users").doc(TEACHER_UID).get());
  await assertFails(outsiderDb.collection("users").get());
});

test("Student Email Auto-Matching & Self-Claim works; outsiders are blocked", async () => {
  await seedQuranClassroom();

  const studentDb = testEnv.authenticatedContext(STUDENT_UID, {
    email: "Amina.Student@gmail.com",
    email_verified: true,
  }).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID, {
    email: "random@gmail.com",
    email_verified: true,
  }).firestore();

  // Student queries by normalized enrolledEmails -> succeeds immediately!
  await assertSucceeds(
    studentDb.collection("classrooms").where("enrolledEmails", "array-contains", STUDENT_EMAIL).get()
  );

  // Student claims their UID in studentUids
  await assertSucceeds(
    studentDb.collection("classrooms").doc("quran_tajweed").update({
      studentUids: [STUDENT_UID],
      updatedAt: pastDate(),
    })
  );

  // Student cannot hijack muteStudentChat or staffUids
  await assertFails(
    studentDb.collection("classrooms").doc("quran_tajweed").update({
      muteStudentChat: true,
      updatedAt: pastDate(),
    })
  );

  // Outsider cannot read or list classrooms
  await assertFails(outsiderDb.collection("classrooms").doc("quran_tajweed").get());
  await assertFails(outsiderDb.collection("classrooms").get());
});

test("Live Messaging: muteStudentChat blocks students at DB rules layer", async () => {
  await seedQuranClassroom();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("classrooms").doc("quran_tajweed").update({
      studentUids: [STUDENT_UID],
    });
  });

  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, {
    email: "ustadh@bayaan.org",
    email_verified: true,
  }).firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_UID, {
    email: STUDENT_EMAIL,
    email_verified: true,
  }).firestore();

  // Student posts while unmuted -> succeeds
  await assertSucceeds(
    studentDb.collection("classrooms").doc("quran_tajweed").collection("messages").doc("msg_1").set({
      senderId: STUDENT_UID,
      senderName: "Amina",
      senderRole: "STUDENT",
      text: "Assalamu alaikum Ustadh!",
      pinned: false,
      classOwnerId: TEACHER_UID,
      memberUids: [TEACHER_UID, STUDENT_UID],
      enrolledEmails: [STUDENT_EMAIL],
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Student cannot pin own message
  await assertFails(
    studentDb.collection("classrooms").doc("quran_tajweed").collection("messages").doc("msg_pin_hack").set({
      senderId: STUDENT_UID,
      senderName: "Amina",
      senderRole: "STUDENT",
      text: "Look at me",
      pinned: true,
      classOwnerId: TEACHER_UID,
      memberUids: [TEACHER_UID, STUDENT_UID],
      enrolledEmails: [STUDENT_EMAIL],
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Teacher enables muteStudentChat
  await assertSucceeds(
    teacherDb.collection("classrooms").doc("quran_tajweed").update({
      muteStudentChat: true,
      updatedAt: pastDate(),
    })
  );

  // Student message blocked while muted
  await assertFails(
    studentDb.collection("classrooms").doc("quran_tajweed").collection("messages").doc("msg_2").set({
      senderId: STUDENT_UID,
      senderName: "Amina",
      senderRole: "STUDENT",
      text: "Should be blocked",
      pinned: false,
      classOwnerId: TEACHER_UID,
      memberUids: [TEACHER_UID, STUDENT_UID],
      enrolledEmails: [STUDENT_EMAIL],
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Teacher can still post and pin while muted
  await assertSucceeds(
    teacherDb.collection("classrooms").doc("quran_tajweed").collection("messages").doc("msg_3").set({
      senderId: TEACHER_UID,
      senderName: "Ustadh Tariq",
      senderRole: "TEACHER",
      text: "Focus on Surah Al-Mulk verses 1-5.",
      pinned: true,
      classOwnerId: TEACHER_UID,
      memberUids: [TEACHER_UID, STUDENT_UID],
      enrolledEmails: [STUDENT_EMAIL],
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Proctor Mode: student logs focus loss, teacher sends warning & locks test; student cannot unlock", async () => {
  await seedQuranClassroom();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("classrooms").doc("quran_tajweed").update({
      studentUids: [STUDENT_UID],
    });
  });

  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, {
    email: "ustadh@bayaan.org",
    email_verified: true,
  }).firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_UID, {
    email: STUDENT_EMAIL,
    email_verified: true,
  }).firestore();

  const created = pastDate(8000);
  await assertSucceeds(
    studentDb.collection("classrooms").doc("quran_tajweed").collection("proctor_sessions").doc(STUDENT_UID).set({
      studentUid: STUDENT_UID,
      studentName: "Amina",
      studentEmail: STUDENT_EMAIL,
      assessmentId: "quiz_1",
      assessmentTitle: "Tajweed Noon Sakinah Quiz",
      status: "ACTIVE",
      tabSwitchCount: 0,
      focusLossCount: 0,
      copyPasteCount: 0,
      warningMessage: "",
      testLocked: false,
      recentEvents: ["13:40:00 • Session started"],
      classOwnerId: TEACHER_UID,
      staffUids: [TEACHER_UID],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Student logs tab switch / focus loss
  await assertSucceeds(
    studentDb.collection("classrooms").doc("quran_tajweed").collection("proctor_sessions").doc(STUDENT_UID).update({
      status: "TAB_SWITCHED",
      tabSwitchCount: 1,
      focusLossCount: 1,
      recentEvents: ["13:40:00 • Session started", "13:40:25 • App backgrounded / focus lost"],
      updatedAt: pastDate(),
    })
  );

  // Teacher sends warning and locks test
  await assertSucceeds(
    teacherDb.collection("classrooms").doc("quran_tajweed").collection("proctor_sessions").doc(STUDENT_UID).update({
      status: "LOCKED",
      warningMessage: "Please remain inside the exam screen.",
      testLocked: true,
      updatedAt: pastDate(),
    })
  );

  // Student cannot unlock or erase warning once locked
  await assertFails(
    studentDb.collection("classrooms").doc("quran_tajweed").collection("proctor_sessions").doc(STUDENT_UID).update({
      status: "ACTIVE",
      testLocked: false,
      warningMessage: "",
      updatedAt: pastDate(),
    })
  );
});

test("Parent Link Request: parent creates PENDING, teacher approves once (terminal state locked)", async () => {
  await seedQuranClassroom();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, {
    email: "parent@gmail.com",
    email_verified: true,
  }).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, {
    email: "ustadh@bayaan.org",
    email_verified: true,
  }).firestore();

  const created = pastDate(6000);
  await assertSucceeds(
    parentDb.collection("parent_link_requests").doc("req_1").set({
      parentUid: PARENT_UID,
      parentName: "Sister Fatima",
      parentEmail: "parent@gmail.com",
      studentIdentifier: STUDENT_EMAIL,
      classId: "quran_tajweed",
      classTitle: "Quran & Tajweed",
      classOwnerId: TEACHER_UID,
      staffUids: [TEACHER_UID],
      status: "PENDING",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Parent cannot self-approve
  await assertFails(
    parentDb.collection("parent_link_requests").doc("req_1").update({
      status: "APPROVED",
      updatedAt: pastDate(),
    })
  );

  // Teacher approves
  await assertSucceeds(
    teacherDb.collection("parent_link_requests").doc("req_1").update({
      status: "APPROVED",
      updatedAt: pastDate(),
    })
  );

  // Terminal state cannot be flipped back after approval
  await assertFails(
    teacherDb.collection("parent_link_requests").doc("req_1").update({
      status: "REJECTED",
      updatedAt: pastDate(),
    })
  );
});

test("Role-scoped classroom and subcollection queries match rules 1:1", async () => {
  await seedQuranClassroom();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("classrooms").doc("quran_tajweed").update({
      studentUids: [STUDENT_UID],
      approvedParentUids: [PARENT_UID],
    });
    await db.collection("classrooms").doc("quran_tajweed").collection("classwork").doc("cw_1").set({
      title: "Makharij Chart",
      description: "Review articulation points",
      itemType: "STUDY_MATERIAL",
      resourceUrl: "https://bayaan.academy/tajweed",
      authorId: TEACHER_UID,
      authorName: "Ustadh Tariq",
      classOwnerId: TEACHER_UID,
      memberUids: [TEACHER_UID, STUDENT_UID, PARENT_UID],
      enrolledEmails: [STUDENT_EMAIL],
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    });
    await db.collection("classrooms").doc("quran_tajweed").collection("progress").doc("prog_1").set({
      studentEmail: STUDENT_EMAIL,
      studentName: "Amina",
      studentUid: STUDENT_UID,
      dateLabel: "2026-11-19",
      memorizationCompleted: true,
      tajweedPracticed: true,
      homeworkSubmitted: false,
      adabParticipation: true,
      teacherNotes: "Excellent Madd control",
      updatedByUid: TEACHER_UID,
      classOwnerId: TEACHER_UID,
      memberUids: [TEACHER_UID, STUDENT_UID, PARENT_UID],
      enrolledEmails: [STUDENT_EMAIL],
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    });
    await db.collection("classrooms").doc("quran_tajweed").collection("assessments").doc("quiz_1").set({
      title: "Noon Sakinah Check",
      description: "5 minute proctored quiz",
      proctorEnabled: true,
      durationMinutes: 5,
      questions: [{ prompt: "How many rules?", options: ["2", "3", "4", "5"], correctIndex: 2 }],
      authorId: TEACHER_UID,
      classOwnerId: TEACHER_UID,
      memberUids: [TEACHER_UID, STUDENT_UID, PARENT_UID],
      enrolledEmails: [STUDENT_EMAIL],
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    });
  });

  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, { email: "ustadh@bayaan.org", email_verified: true }).firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_UID, { email: STUDENT_EMAIL, email_verified: true }).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, { email: "parent@gmail.com", email_verified: true }).firestore();

  await assertSucceeds(teacherDb.collection("classrooms").where("staffUids", "array-contains", TEACHER_UID).get());
  await assertSucceeds(studentDb.collection("classrooms").where("studentUids", "array-contains", STUDENT_UID).get());
  await assertSucceeds(parentDb.collection("classrooms").where("approvedParentUids", "array-contains", PARENT_UID).get());

  await assertSucceeds(studentDb.collection("classrooms").doc("quran_tajweed").collection("classwork").where("memberUids", "array-contains", STUDENT_UID).get());
  await assertSucceeds(parentDb.collection("classrooms").doc("quran_tajweed").collection("progress").where("memberUids", "array-contains", PARENT_UID).get());
  await assertSucceeds(studentDb.collection("classrooms").doc("quran_tajweed").collection("assessments").where("memberUids", "array-contains", STUDENT_UID).get());

  // Students cannot create classwork or assessments
  await assertFails(
    studentDb.collection("classrooms").doc("quran_tajweed").collection("classwork").doc("cw_bad").set({
      title: "Fake",
      description: "Nope",
      itemType: "ASSIGNMENT",
      authorId: STUDENT_UID,
      authorName: "Amina",
      classOwnerId: TEACHER_UID,
      memberUids: [TEACHER_UID, STUDENT_UID],
      enrolledEmails: [STUDENT_EMAIL],
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Class join codes: exact get succeeds, list scraping denied
  await assertSucceeds(
    teacherDb.collection("class_codes").doc("quran_tajweed").set({
      title: "Quran & Tajweed",
      classOwnerId: TEACHER_UID,
      staffUids: [TEACHER_UID],
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(parentDb.collection("class_codes").doc("quran_tajweed").get());
  await assertFails(parentDb.collection("class_codes").get());
});

test("Next-Gen Live Classroom: liveSessionActive, audio notes, live_participants, and single-vote polls", async () => {
  await seedQuranClassroom();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("classrooms").doc("quran_tajweed").update({
      studentUids: [STUDENT_UID],
    });
  });

  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, { email: "ustadh@bayaan.org", email_verified: true }).firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_UID, { email: STUDENT_EMAIL, email_verified: true }).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID, { email: "outsider@gmail.com", email_verified: true }).firestore();

  // Teacher starts live classroom session; student cannot toggle liveSessionActive
  await assertSucceeds(
    teacherDb.collection("classrooms").doc("quran_tajweed").update({
      liveSessionActive: true,
      liveHostName: "Ustadh Tariq",
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    studentDb.collection("classrooms").doc("quran_tajweed").update({
      liveSessionActive: false,
      updatedAt: pastDate(),
    })
  );

  // Voice note message succeeds for class member
  const msgDate = pastDate(4000);
  await assertSucceeds(
    studentDb.collection("classrooms").doc("quran_tajweed").collection("messages").doc("voice_1").set({
      senderId: STUDENT_UID,
      senderName: "Amina",
      senderRole: "STUDENT",
      text: "Voice Recitation Note (0:08)",
      pinned: false,
      audioDurationSec: 8,
      audioLocalPath: "/cache/voice_1.m4a",
      classOwnerId: TEACHER_UID,
      memberUids: [TEACHER_UID, STUDENT_UID],
      enrolledEmails: [STUDENT_EMAIL],
      createdAt: msgDate,
      updatedAt: msgDate,
    })
  );

  // Live participant joins, toggles camera/hand; teacher mutes student; outsider blocked
  const joinedAt = pastDate(3000);
  await assertSucceeds(
    studentDb.collection("classrooms").doc("quran_tajweed").collection("live_participants").doc(STUDENT_UID).set({
      uid: STUDENT_UID,
      name: "Amina",
      role: "STUDENT",
      cameraEnabled: true,
      micMuted: false,
      handRaised: false,
      speaking: false,
      reaction: "",
      classOwnerId: TEACHER_UID,
      memberUids: [TEACHER_UID, STUDENT_UID],
      enrolledEmails: [STUDENT_EMAIL],
      createdAt: joinedAt,
      updatedAt: joinedAt,
    })
  );
  await assertFails(
    outsiderDb.collection("classrooms").doc("quran_tajweed").collection("live_participants").doc(OUTSIDER_UID).set({
      uid: OUTSIDER_UID,
      name: "Intruder",
      role: "STUDENT",
      cameraEnabled: false,
      micMuted: true,
      handRaised: false,
      speaking: false,
      reaction: "",
      classOwnerId: TEACHER_UID,
      memberUids: [TEACHER_UID, STUDENT_UID, OUTSIDER_UID],
      enrolledEmails: [],
      createdAt: joinedAt,
      updatedAt: joinedAt,
    })
  );
  await assertSucceeds(
    studentDb.collection("classrooms").doc("quran_tajweed").collection("live_participants").doc(STUDENT_UID).update({
      handRaised: true,
      reaction: "✋",
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(
    teacherDb.collection("classrooms").doc("quran_tajweed").collection("live_participants").doc(STUDENT_UID).update({
      micMuted: true,
      handRaised: false,
      updatedAt: pastDate(),
    })
  );

  // Teacher creates Live Poll; student votes once; duplicate vote fails
  const pollAt = pastDate(2000);
  await assertSucceeds(
    teacherDb.collection("classrooms").doc("quran_tajweed").collection("polls").doc("poll_1").set({
      question: "Ready for Surah Al-Mulk live recitation?",
      options: ["Yes, ready!", "Need 2 more mins"],
      optionCounts: [0, 0],
      votedUids: [],
      active: true,
      authorId: TEACHER_UID,
      classOwnerId: TEACHER_UID,
      memberUids: [TEACHER_UID, STUDENT_UID],
      enrolledEmails: [STUDENT_EMAIL],
      createdAt: pollAt,
      updatedAt: pollAt,
    })
  );
  await assertFails(
    studentDb.collection("classrooms").doc("quran_tajweed").collection("polls").doc("poll_bad").set({
      question: "Student fake poll",
      options: ["A", "B"],
      optionCounts: [0, 0],
      votedUids: [],
      active: true,
      authorId: STUDENT_UID,
      classOwnerId: TEACHER_UID,
      memberUids: [TEACHER_UID, STUDENT_UID],
      enrolledEmails: [STUDENT_EMAIL],
      createdAt: pollAt,
      updatedAt: pollAt,
    })
  );
  await assertSucceeds(
    studentDb.collection("classrooms").doc("quran_tajweed").collection("polls").doc("poll_1").update({
      optionCounts: [1, 0],
      votedUids: [STUDENT_UID],
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    studentDb.collection("classrooms").doc("quran_tajweed").collection("polls").doc("poll_1").update({
      optionCounts: [2, 0],
      votedUids: [STUDENT_UID],
      updatedAt: pastDate(),
    })
  );
});

test("Class Controls: Lock Class blocks new live joins, Share Screen & Spotlight & Timer & Attendance work", async () => {
  await seedQuranClassroom();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("classrooms").doc("quran_tajweed").update({
      studentUids: [STUDENT_UID],
    });
  });

  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, { email: "ustadh@bayaan.org", email_verified: true }).firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_UID, { email: STUDENT_EMAIL, email_verified: true }).firestore();

  // Teacher locks class, enables screen share, sets spotlight & timer
  await assertSucceeds(
    teacherDb.collection("classrooms").doc("quran_tajweed").update({
      classLocked: true,
      whiteboardLocked: true,
      spotlightUid: STUDENT_UID,
      screenShareActive: true,
      screenSharePresenterUid: TEACHER_UID,
      screenSharePresenterName: "Ustadh Tariq",
      screenShareMode: "LESSON_SLIDE",
      screenShareTitle: "Surah Al-Mulk Ayah 1-3",
      screenShareBody: "Focus on Noon Sakinah rules.",
      lessonTimerEndMs: Date.now() + 300000,
      updatedAt: pastDate(),
    })
  );

  // Student blocked from joining live_participants while classLocked == true
  const now = pastDate(1000);
  await assertFails(
    studentDb.collection("classrooms").doc("quran_tajweed").collection("live_participants").doc(STUDENT_UID).set({
      uid: STUDENT_UID,
      name: "Amina",
      role: "STUDENT",
      cameraEnabled: false,
      micMuted: true,
      handRaised: false,
      speaking: false,
      reaction: "",
      classOwnerId: TEACHER_UID,
      memberUids: [TEACHER_UID, STUDENT_UID],
      enrolledEmails: [STUDENT_EMAIL],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student cannot unlock class or hijack screen share while disallowed
  await assertFails(
    studentDb.collection("classrooms").doc("quran_tajweed").update({
      classLocked: false,
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    studentDb.collection("classrooms").doc("quran_tajweed").update({
      screenShareActive: false,
      updatedAt: pastDate(),
    })
  );

  // Student self check-in attendance succeeds; teacher can mark LATE
  const attId = "amina_today";
  await assertSucceeds(
    studentDb.collection("classrooms").doc("quran_tajweed").collection("attendance").doc(attId).set({
      studentEmail: STUDENT_EMAIL,
      studentName: "Amina",
      studentUid: STUDENT_UID,
      dateLabel: "Today",
      status: "PRESENT",
      markedByUid: STUDENT_UID,
      classOwnerId: TEACHER_UID,
      memberUids: [TEACHER_UID, STUDENT_UID],
      enrolledEmails: [STUDENT_EMAIL],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    teacherDb.collection("classrooms").doc("quran_tajweed").collection("attendance").doc(attId).update({
      status: "LATE",
      markedByUid: TEACHER_UID,
      updatedAt: pastDate(),
    })
  );
});

test("BA CW/HW join, ES/MS/HS divisions, Classwork submissions & grading, and Screen-Share Proctor Mode work", async () => {
  await seedQuranClassroom();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, { email: "ustadh@bayaan.org", email_verified: true }).firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_UID, { email: STUDENT_EMAIL, email_verified: true }).firestore();
  const baJoinerDb = testEnv.authenticatedContext(OUTSIDER_UID, { email: "ba.learner@bayaan.academy", email_verified: true }).firestore();
  const now = pastDate(10000);

  // Teacher links BA CW/HW course code & ES/MS/HS division + Screen-Share Proctor Required
  await assertSucceeds(
    teacherDb.collection("classrooms").doc("quran_tajweed").update({
      division: "MS",
      baCourseCode: "BA-MS-104",
      screenShareProctorRequired: true,
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(
    teacherDb.collection("ba_courses").doc("BA-MS-104").set({
      classId: "quran_tajweed",
      title: "Quran & Tajweed",
      division: "MS",
      classOwnerId: TEACHER_UID,
      staffUids: [TEACHER_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student joining via BA CW/HW code looks up ba_courses/BA-MS-104 (list blocked, get allowed) and joins class
  await assertSucceeds(baJoinerDb.collection("ba_courses").doc("BA-MS-104").get());
  await assertFails(baJoinerDb.collection("ba_courses").get());
  await assertSucceeds(
    baJoinerDb.collection("classrooms").doc("quran_tajweed").update({
      studentUids: [OUTSIDER_UID],
      updatedAt: pastDate(),
    })
  );

  // Student submits BA CW/HW assignment; cannot self-grade; another student cannot read; teacher grades
  const subId = `cw1_${OUTSIDER_UID}`;
  await assertSucceeds(
    baJoinerDb.collection("classrooms").doc("quran_tajweed").collection("submissions").doc(subId).set({
      classworkId: "cw1",
      classworkTitle: "Surah Al-Mulk BA Homework",
      studentUid: OUTSIDER_UID,
      studentName: "BA Learner",
      studentEmail: "ba.learner@bayaan.academy",
      responseText: "Completed recitation notes for verses 1-5.",
      attachmentUrl: "livebaclass://join?classId=quran_tajweed&baCode=BA-MS-104",
      status: "SUBMITTED",
      teacherFeedback: "",
      classOwnerId: TEACHER_UID,
      memberUids: [TEACHER_UID, OUTSIDER_UID],
      enrolledEmails: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    baJoinerDb.collection("classrooms").doc("quran_tajweed").collection("submissions").doc(subId).update({
      gradeScore: 100,
      status: "GRADED",
      updatedAt: pastDate(),
    })
  );

  await assertFails(
    studentDb.collection("classrooms").doc("quran_tajweed").collection("submissions").doc(subId).get()
  );

  await assertSucceeds(
    teacherDb.collection("classrooms").doc("quran_tajweed").collection("submissions").doc(subId).update({
      gradeScore: 96,
      teacherFeedback: "MashaAllah, strong Madd timing!",
      status: "GRADED",
      updatedAt: pastDate(),
    })
  );

  await assertSucceeds(
    baJoinerDb.collection("classrooms").doc("quran_tajweed").collection("proctor_sessions").doc(OUTSIDER_UID).set({
      studentUid: OUTSIDER_UID,
      studentName: "BA Learner",
      studentEmail: "ba.learner@bayaan.academy",
      assessmentId: "quiz_1",
      assessmentTitle: "Tajweed Exam",
      status: "ACTIVE",
      tabSwitchCount: 0,
      focusLossCount: 0,
      copyPasteCount: 0,
      warningMessage: "",
      testLocked: false,
      recentEvents: ["14:00 • Proctor Screen Share active"],
      screenShareProctored: true,
      screenShareViolationCount: 0,
      classOwnerId: TEACHER_UID,
      staffUids: [TEACHER_UID],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    baJoinerDb.collection("classrooms").doc("quran_tajweed").collection("proctor_sessions").doc(OUTSIDER_UID).update({
      status: "FLAGGED",
      screenShareProctored: false,
      screenShareViolationCount: 1,
      recentEvents: ["14:00 • Proctor Screen Share active", "14:05 • Proctor Screen Share stopped mid-exam"],
      updatedAt: pastDate(),
    })
  );

  await assertSucceeds(
    teacherDb.collection("classrooms").doc("quran_tajweed").collection("messages").doc("pre_msg").set({
      senderId: TEACHER_UID,
      senderName: "Ustadh Tariq",
      senderRole: "TEACHER",
      text: "Welcome to Quran & Tajweed!",
      pinned: true,
      classOwnerId: TEACHER_UID,
      memberUids: [TEACHER_UID],
      enrolledEmails: [],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    teacherDb.collection("classrooms").doc("quran_tajweed").collection("classwork").doc("res_1").set({
      title: "Makharij PDF Chart",
      description: "Visual articulation points reference sheet.",
      itemType: "RESOURCE",
      resourceCategory: "PDF Guide",
      resourceUrl: "https://quran.com",
      authorId: TEACHER_UID,
      authorName: "Ustadh Tariq",
      classOwnerId: TEACHER_UID,
      memberUids: [TEACHER_UID],
      enrolledEmails: [],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    baJoinerDb.collection("classrooms").doc("quran_tajweed").collection("messages").get()
  );
  await assertSucceeds(
    baJoinerDb.collection("classrooms").doc("quran_tajweed").collection("classwork").get()
  );
});

test("Moderation & Force Student Camera ON (Staff + Approved Parent) and Bayaan Bucks ledger", async () => {
  await seedQuranClassroom();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("classrooms").doc("quran_tajweed").update({
      studentUids: [STUDENT_UID, OUTSIDER_UID],
      approvedParentUids: [PARENT_UID],
    });
  });

  const teacherDb = testEnv.authenticatedContext(TEACHER_UID, { email: "ustadh@bayaan.org", email_verified: true }).firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_UID, { email: STUDENT_EMAIL, email_verified: true }).firestore();
  const peerDb = testEnv.authenticatedContext(OUTSIDER_UID, { email: "zayd@bayaan.academy", email_verified: true }).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID, { email: "parent@gmail.com", email_verified: true }).firestore();

  // Teacher enables class-wide moderation: autoMuteOnJoin, reactionsLocked, chat timeout, kick
  await assertSucceeds(
    teacherDb.collection("classrooms").doc("quran_tajweed").update({
      autoMuteOnJoin: true,
      reactionsLocked: true,
      forceStudentCamerasOn: true,
      mutedChatStudentUids: [STUDENT_UID],
      kickedLiveUids: [STUDENT_UID],
      updatedAt: pastDate(),
    })
  );

  // Timed-out student cannot post message
  await assertFails(
    studentDb.collection("classrooms").doc("quran_tajweed").collection("messages").doc("msg_timeout").set({
      senderId: STUDENT_UID,
      senderName: "Amina",
      senderRole: "STUDENT",
      text: "Trying to chat while timed out",
      pinned: false,
      classOwnerId: TEACHER_UID,
      memberUids: [TEACHER_UID, STUDENT_UID],
      enrolledEmails: [STUDENT_EMAIL],
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Kicked student cannot join live_participants
  await assertFails(
    studentDb.collection("classrooms").doc("quran_tajweed").collection("live_participants").doc(STUDENT_UID).set({
      uid: STUDENT_UID,
      name: "Amina",
      role: "STUDENT",
      cameraEnabled: true,
      micMuted: true,
      handRaised: false,
      speaking: false,
      reaction: "",
      cameraForcedByStaff: true,
      cameraComplianceStatus: "ACTIVE",
      classOwnerId: TEACHER_UID,
      memberUids: [TEACHER_UID, STUDENT_UID],
      enrolledEmails: [STUDENT_EMAIL],
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Approved Parent can toggle forceCameraStudentUids, but cannot change proctorModeActive
  await assertSucceeds(
    parentDb.collection("classrooms").doc("quran_tajweed").update({
      forceCameraStudentUids: [STUDENT_UID],
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    parentDb.collection("classrooms").doc("quran_tajweed").update({
      proctorModeActive: false,
      updatedAt: pastDate(),
    })
  );

  // Bayaan Bucks: Teacher awards Amina +25 BB; Student cannot award BB; Amina donates 10 BB to peer; Amina redeems 5 BB
  const txNow = pastDate(3000);
  await assertSucceeds(
    teacherDb.collection("bucks_transactions").doc("tx_award_1").set({
      txType: "AWARD",
      amount: 25,
      fromUid: TEACHER_UID,
      fromName: "Ustadh Tariq",
      fromEmail: "ustadh@bayaan.org",
      toUid: STUDENT_UID,
      toName: "Amina",
      toEmail: STUDENT_EMAIL,
      reason: "Tajweed Excellence",
      classId: "quran_tajweed",
      classOwnerId: TEACHER_UID,
      staffUids: [TEACHER_UID],
      memberUids: [TEACHER_UID, STUDENT_UID],
      createdAt: txNow,
      updatedAt: txNow,
    })
  );

  await assertFails(
    studentDb.collection("bucks_transactions").doc("tx_award_hack").set({
      txType: "AWARD",
      amount: 500,
      fromUid: STUDENT_UID,
      fromName: "Amina",
      fromEmail: STUDENT_EMAIL,
      toUid: STUDENT_UID,
      toName: "Amina",
      toEmail: STUDENT_EMAIL,
      reason: "Self hack",
      classId: "quran_tajweed",
      classOwnerId: TEACHER_UID,
      staffUids: [TEACHER_UID],
      memberUids: [TEACHER_UID, STUDENT_UID],
      createdAt: txNow,
      updatedAt: txNow,
    })
  );

  await assertSucceeds(
    studentDb.collection("bucks_transactions").doc("tx_donate_1").set({
      txType: "DONATE",
      amount: 10,
      fromUid: STUDENT_UID,
      fromName: "Amina",
      fromEmail: STUDENT_EMAIL,
      toUid: OUTSIDER_UID,
      toName: "Zayd",
      toEmail: "zayd@bayaan.academy",
      reason: "Helping with Hifz review!",
      classId: "quran_tajweed",
      classOwnerId: TEACHER_UID,
      staffUids: [TEACHER_UID],
      memberUids: [TEACHER_UID, STUDENT_UID, OUTSIDER_UID],
      createdAt: txNow,
      updatedAt: txNow,
    })
  );

  // Self-donation blocked
  await assertFails(
    studentDb.collection("bucks_transactions").doc("tx_self_donate").set({
      txType: "DONATE",
      amount: 10,
      fromUid: STUDENT_UID,
      fromName: "Amina",
      fromEmail: STUDENT_EMAIL,
      toUid: STUDENT_UID,
      toName: "Amina",
      toEmail: STUDENT_EMAIL,
      reason: "Loop",
      classId: "quran_tajweed",
      classOwnerId: TEACHER_UID,
      staffUids: [TEACHER_UID],
      memberUids: [TEACHER_UID, STUDENT_UID],
      createdAt: txNow,
      updatedAt: txNow,
    })
  );

  // Student queries ledger by memberUids
  await assertSucceeds(
    studentDb.collection("bucks_transactions").where("memberUids", "array-contains", STUDENT_UID).get()
  );
  await assertSucceeds(
    peerDb.collection("bucks_transactions").where("memberUids", "array-contains", OUTSIDER_UID).get()
  );
});

test("Owner Rank (dawud.ehtasham@student.bayaanacademy.com): auto-controls any classroom without being ownerId", async () => {
  await seedQuranClassroom();
  const ownerDb = testEnv.authenticatedContext("owner_dawud_uid", {
    email: "Dawud.Ehtasham@student.bayaanacademy.com",
    email_verified: true,
  }).firestore();

  // Can list and read classrooms even though not ownerId or in staffUids/studentUids
  await assertSucceeds(ownerDb.collection("classrooms").get());
  await assertSucceeds(ownerDb.collection("classrooms").doc("quran_tajweed").get());

  // Can update class moderation/controls on another teacher's course
  await assertSucceeds(
    ownerDb.collection("classrooms").doc("quran_tajweed").update({
      muteStudentChat: true,
      classLocked: true,
      updatedAt: pastDate(),
    })
  );
});
