package com.example.data.repository

import com.example.data.bacwhw.BaCwHwClient
import com.example.data.model.AssessmentQuiz
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.BayaanBucksTx
import com.example.data.model.BucksTxType
import com.example.data.model.ChannelType
import com.example.data.model.ChatMessage
import com.example.data.model.Classroom
import com.example.data.model.ClassworkItem
import com.example.data.model.ClassworkSubmission
import com.example.data.model.ClassworkType
import com.example.data.model.CourseDivision
import com.example.data.model.DailyProgressEntry
import com.example.data.model.LinkRequestStatus
import com.example.data.model.LiveParticipant
import com.example.data.model.LivePoll
import com.example.data.model.ParentLinkRequest
import com.example.data.model.ProctorSession
import com.example.data.model.ProctorStatus
import com.example.data.model.QuizQuestion
import com.example.data.model.SubmissionStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Shared in-memory Demo Sandbox repository for 1-click testing of all 4 roles
 * (Admin, Teacher, Student, Parent) without requiring multiple Google accounts.
 */
object DemoAcademyStore {
    const val ADMIN_UID = "demo_admin_uid"
    const val TEACHER_UID = "demo_teacher_uid"
    const val STUDENT_UID = "demo_student_uid"
    const val PARENT_UID = "demo_parent_uid"
    const val DEMO_STUDENT_EMAIL = "amina@bayaan.edu"

    private fun tsOffset(minutesAgo: Int): Timestamp =
        Timestamp(Date(System.currentTimeMillis() - minutesAgo * 60_000L))

    private fun dateOffsetLabel(daysAgo: Int): String {
        val cal = Calendar.getInstance(Locale.US).apply {
            add(Calendar.DAY_OF_MONTH, -daysAgo)
        }
        return SimpleDateFormat("MMM dd, yyyy", Locale.US).format(cal.time)
    }

    private fun demoAtt(
        id: String,
        email: String,
        name: String,
        uid: String,
        daysAgo: Int,
        status: AttendanceStatus,
        ownerId: String = TEACHER_UID
    ): AttendanceRecord {
        val ts = tsOffset(daysAgo * 1440 + 30)
        return AttendanceRecord(
            id = id,
            studentEmail = email,
            studentName = name,
            studentUid = uid,
            dateLabel = dateOffsetLabel(daysAgo),
            status = status.name,
            markedByUid = TEACHER_UID,
            classOwnerId = ownerId,
            createdAt = ts,
            updatedAt = ts
        )
    }

    val profiles = MutableStateFlow(
        mapOf(
            ADMIN_UID to UserProfile(
                id = ADMIN_UID,
                uid = ADMIN_UID,
                name = "Dr. Yusuf Rahman",
                email = "admin@bayaan.edu",
                role = UserRole.ADMIN.name,
                institutionName = "Bayaan Academy",
                dailyProgressEnabled = true,
                createdAt = tsOffset(1440),
                updatedAt = tsOffset(10)
            ),
            TEACHER_UID to UserProfile(
                id = TEACHER_UID,
                uid = TEACHER_UID,
                name = "Ustadha Maryam Aziz",
                email = "maryam@bayaan.edu",
                role = UserRole.TEACHER.name,
                institutionName = "Bayaan Academy",
                dailyProgressEnabled = true,
                createdAt = tsOffset(1440),
                updatedAt = tsOffset(10)
            ),
            STUDENT_UID to UserProfile(
                id = STUDENT_UID,
                uid = STUDENT_UID,
                name = "Amina Hassan",
                email = DEMO_STUDENT_EMAIL,
                role = UserRole.STUDENT.name,
                dailyProgressEnabled = true,
                createdAt = tsOffset(720),
                updatedAt = tsOffset(5)
            ),
            PARENT_UID to UserProfile(
                id = PARENT_UID,
                uid = PARENT_UID,
                name = "Brother Tariq Hassan",
                email = "tariq.parent@bayaan.edu",
                role = UserRole.PARENT.name,
                linkedStudentEmail = DEMO_STUDENT_EMAIL,
                dailyProgressEnabled = true,
                createdAt = tsOffset(720),
                updatedAt = tsOffset(5)
            )
        )
    )

    val classrooms = MutableStateFlow(
        listOf(
            Classroom(
                id = "es_qaida_quran",
                title = "ES Quran & Noorani Qaida",
                description = "Elementary division • Letters, Harakat & short Surah memorization.",
                channelType = ChannelType.CLASS.name,
                ownerId = TEACHER_UID,
                staffUids = listOf(ADMIN_UID, TEACHER_UID),
                studentUids = listOf(STUDENT_UID),
                enrolledEmails = listOf(DEMO_STUDENT_EMAIL, "zayd@bayaan.edu"),
                approvedParentUids = listOf(PARENT_UID),
                dailyProgressEnabled = true,
                division = CourseDivision.ES.code,
                baCourseCode = "BA-ES-101",
                createdAt = tsOffset(1420),
                updatedAt = tsOffset(10)
            ),
            Classroom(
                id = "es_prophets_stories",
                title = "ES Stories of the Prophets",
                description = "Elementary division • Prophetic character, Adab & guided reading.",
                channelType = ChannelType.CLASS.name,
                ownerId = TEACHER_UID,
                staffUids = listOf(ADMIN_UID, TEACHER_UID),
                studentUids = listOf(STUDENT_UID),
                enrolledEmails = listOf(DEMO_STUDENT_EMAIL),
                approvedParentUids = listOf(PARENT_UID),
                dailyProgressEnabled = true,
                division = CourseDivision.ES.code,
                baCourseCode = "BA-ES-102",
                createdAt = tsOffset(1410),
                updatedAt = tsOffset(14)
            ),
            Classroom(
                id = "quran_tajweed",
                title = "MS Quran & Tajweed",
                description = "Middle School division • Makharij, Noon Sakinah rules & daily Hifz fluency.",
                channelType = ChannelType.CLASS.name,
                ownerId = TEACHER_UID,
                staffUids = listOf(ADMIN_UID, TEACHER_UID),
                studentUids = listOf(STUDENT_UID, "demo_zayd_uid"),
                enrolledEmails = listOf(DEMO_STUDENT_EMAIL, "zayd@bayaan.edu", "bilal.new@bayaan.edu"),
                approvedParentUids = listOf(PARENT_UID),
                muteStudentChat = false,
                proctorModeActive = true,
                dailyProgressEnabled = true,
                pinnedAnnouncementId = "msg_qt_1",
                pinnedAnnouncementText = "Assalamu alaikum! Surah Al-Mulk verses 1–10 Tajweed assessment is live with Proctor Mode ON.",
                liveSessionActive = true,
                liveHostName = "Ustadha Maryam Aziz",
                division = CourseDivision.MS.code,
                baCourseCode = "BA-MS-101",
                screenShareProctorRequired = true,
                createdAt = tsOffset(1400),
                updatedAt = tsOffset(5)
            ),
            Classroom(
                id = "islamic_studies",
                title = "MS Islamic Studies",
                description = "Middle School division • Seerah, character (Adab) & foundational Fiqh.",
                channelType = ChannelType.CLASS.name,
                ownerId = TEACHER_UID,
                staffUids = listOf(ADMIN_UID, TEACHER_UID),
                studentUids = listOf(STUDENT_UID),
                enrolledEmails = listOf(DEMO_STUDENT_EMAIL, "zayd@bayaan.edu"),
                approvedParentUids = listOf(PARENT_UID),
                muteStudentChat = false,
                proctorModeActive = false,
                dailyProgressEnabled = true,
                pinnedAnnouncementId = "msg_is_1",
                pinnedAnnouncementText = "Read Chapter 4 on the Makkan period before Thursday's live discussion.",
                division = CourseDivision.MS.code,
                baCourseCode = "BA-MS-102",
                createdAt = tsOffset(1300),
                updatedAt = tsOffset(12)
            ),
            Classroom(
                id = "arabic_level_1",
                title = "MS Arabic Level 1",
                description = "Middle School division • Alphabet mastery, harakat & core conversational roots.",
                channelType = ChannelType.CLASS.name,
                ownerId = TEACHER_UID,
                staffUids = listOf(ADMIN_UID, TEACHER_UID),
                studentUids = listOf(STUDENT_UID),
                enrolledEmails = listOf(DEMO_STUDENT_EMAIL, "zayd@bayaan.edu"),
                approvedParentUids = listOf(PARENT_UID),
                muteStudentChat = false,
                proctorModeActive = false,
                dailyProgressEnabled = true,
                division = CourseDivision.MS.code,
                baCourseCode = "BA-MS-103",
                createdAt = tsOffset(1200),
                updatedAt = tsOffset(20)
            ),
            Classroom(
                id = "hs_tafsir_ulum",
                title = "HS Tafsir & Ulum al-Quran",
                description = "High School division • Thematic Tafsir, Asbab al-Nuzul & critical seminar.",
                channelType = ChannelType.CLASS.name,
                ownerId = ADMIN_UID,
                staffUids = listOf(ADMIN_UID, TEACHER_UID),
                studentUids = listOf(STUDENT_UID),
                enrolledEmails = listOf(DEMO_STUDENT_EMAIL, "zayd@bayaan.edu"),
                approvedParentUids = listOf(PARENT_UID),
                dailyProgressEnabled = true,
                division = CourseDivision.HS.code,
                baCourseCode = "BA-HS-101",
                createdAt = tsOffset(1150),
                updatedAt = tsOffset(22)
            ),
            Classroom(
                id = "hs_fiqh_ethics",
                title = "HS Fiqh & Contemporary Ethics",
                description = "High School division • Usul al-Fiqh, community leadership & applied ethics.",
                channelType = ChannelType.CLASS.name,
                ownerId = ADMIN_UID,
                staffUids = listOf(ADMIN_UID, TEACHER_UID),
                studentUids = listOf(STUDENT_UID),
                enrolledEmails = listOf(DEMO_STUDENT_EMAIL),
                approvedParentUids = listOf(PARENT_UID),
                dailyProgressEnabled = true,
                division = CourseDivision.HS.code,
                baCourseCode = "BA-HS-102",
                createdAt = tsOffset(1100),
                updatedAt = tsOffset(25)
            ),
            Classroom(
                id = "teacher_announcements",
                title = "Teacher Announcements",
                description = "Official school notices from Bayaan Academy faculty & leadership.",
                channelType = ChannelType.ANNOUNCEMENTS.name,
                ownerId = ADMIN_UID,
                staffUids = listOf(ADMIN_UID, TEACHER_UID),
                studentUids = listOf(STUDENT_UID),
                enrolledEmails = listOf(DEMO_STUDENT_EMAIL),
                approvedParentUids = listOf(PARENT_UID),
                muteStudentChat = true,
                proctorModeActive = false,
                dailyProgressEnabled = false,
                pinnedAnnouncementId = "msg_ta_1",
                pinnedAnnouncementText = "Term 2 Parent-Teacher Conferences open next Monday.",
                division = CourseDivision.ALL.code,
                createdAt = tsOffset(1440),
                updatedAt = tsOffset(30)
            ),
            Classroom(
                id = "general_school_chat",
                title = "General School Chat",
                description = "Community lounge for students, parents, and teachers.",
                channelType = ChannelType.GENERAL_CHAT.name,
                ownerId = ADMIN_UID,
                staffUids = listOf(ADMIN_UID, TEACHER_UID),
                studentUids = listOf(STUDENT_UID),
                enrolledEmails = listOf(DEMO_STUDENT_EMAIL),
                approvedParentUids = listOf(PARENT_UID),
                muteStudentChat = false,
                proctorModeActive = false,
                dailyProgressEnabled = false,
                division = CourseDivision.ALL.code,
                createdAt = tsOffset(1440),
                updatedAt = tsOffset(40)
            )
        )
    )

    val messagesByClass = MutableStateFlow(
        mapOf(
            "quran_tajweed" to listOf(
                ChatMessage(
                    id = "msg_qt_1",
                    senderId = TEACHER_UID,
                    senderName = "Ustadha Maryam Aziz",
                    senderRole = UserRole.TEACHER.name,
                    text = "Assalamu alaikum! Surah Al-Mulk verses 1–10 Tajweed assessment is live with Proctor Mode ON.",
                    pinned = true,
                    classOwnerId = TEACHER_UID,
                    createdAt = tsOffset(28)
                ),
                ChatMessage(
                    id = "msg_qt_2",
                    senderId = STUDENT_UID,
                    senderName = "Amina Hassan",
                    senderRole = UserRole.STUDENT.name,
                    text = "Wa alaikum assalam Ustadha! Ready for the Madd Munfasil review.",
                    pinned = false,
                    classOwnerId = TEACHER_UID,
                    createdAt = tsOffset(16)
                ),
                ChatMessage(
                    id = "msg_qt_3",
                    senderId = PARENT_UID,
                    senderName = "Brother Tariq Hassan",
                    senderRole = UserRole.PARENT.name,
                    text = "JazakAllahu khayran for posting the practice audio sheet!",
                    pinned = false,
                    classOwnerId = TEACHER_UID,
                    createdAt = tsOffset(9)
                )
            ),
            "islamic_studies" to listOf(
                ChatMessage(
                    id = "msg_is_1",
                    senderId = TEACHER_UID,
                    senderName = "Ustadha Maryam Aziz",
                    senderRole = UserRole.TEACHER.name,
                    text = "Read Chapter 4 on the Makkan period before Thursday's live discussion.",
                    pinned = true,
                    classOwnerId = TEACHER_UID,
                    createdAt = tsOffset(45)
                )
            ),
            "arabic_level_1" to listOf(
                ChatMessage(
                    id = "msg_ar_1",
                    senderId = TEACHER_UID,
                    senderName = "Ustadha Maryam Aziz",
                    senderRole = UserRole.TEACHER.name,
                    text = "Ahlan wa sahlan! Practice connecting Jim, Ha, and Kha in your workbook.",
                    pinned = false,
                    classOwnerId = TEACHER_UID,
                    createdAt = tsOffset(60)
                )
            ),
            "teacher_announcements" to listOf(
                ChatMessage(
                    id = "msg_ta_1",
                    senderId = ADMIN_UID,
                    senderName = "Dr. Yusuf Rahman",
                    senderRole = UserRole.ADMIN.name,
                    text = "Term 2 Parent-Teacher Conferences open next Monday. Daily Progress Sheets are synced live.",
                    pinned = true,
                    classOwnerId = ADMIN_UID,
                    createdAt = tsOffset(120)
                )
            ),
            "general_school_chat" to listOf(
                ChatMessage(
                    id = "msg_gc_1",
                    senderId = ADMIN_UID,
                    senderName = "Dr. Yusuf Rahman",
                    senderRole = UserRole.ADMIN.name,
                    text = "Welcome to Bayaan Academy! Remember to keep respectful Adab in all channels.",
                    pinned = false,
                    classOwnerId = ADMIN_UID,
                    createdAt = tsOffset(180)
                )
            )
        )
    )

    val classworkByClass = MutableStateFlow(
        mapOf(
            "quran_tajweed" to listOf(
                ClassworkItem(
                    id = "log_qt_1",
                    title = "Surah Al-Mulk (1–5) — Noon Sakinah & Madd Review",
                    description = "Tajweed Practice Assignment: Surah Al-Mulk 1–5 (Due Tomorrow)",
                    itemType = ClassworkType.RESOURCE.name,
                    resourceCategory = "Class Log",
                    resourceUrl = "",
                    dueDateLabel = "Today",
                    lessonContent = "Attendance: 2/2 present (Amina, Zayd). Practiced Izhar Halqi and 2-count Madd Munfasil recitation.",
                    maxPoints = 10L,
                    externalSource = "BA_CW_HW",
                    authorId = TEACHER_UID,
                    authorName = "Ustadha Maryam Aziz",
                    createdAt = tsOffset(15)
                ),
                ClassworkItem(
                    id = "cw_qt_1",
                    title = "Noon Sakinah & Tanween Interactive Guide",
                    description = "Visual guide covering Idgham, Ikhfa, Izhar, and Iqlab with Surah examples.",
                    itemType = ClassworkType.STUDY_MATERIAL.name,
                    resourceUrl = "https://quran.com/67",
                    dueDateLabel = "CW • Review Daily",
                    lessonContent = "Lesson Focus — Four Rules of Noon Sakinah (نْ) & Tanween:\n\n1. Izhar Halqi (Clear Pronunciation): Before throat letters ء هـ ع ح غ خ.\n2. Idgham (Merging): Before ي ر م ل و ن (with Ghunnah on ي ن م و, without Ghunnah on ل ر).\n3. Iqlab (Conversion): Before ب — pronounce as hidden Meem with 2-count Ghunnah.\n4. Ikhfa Haqiqi (Concealment): Before the remaining 15 letters with gentle nasalization.\n\nPractice Activity: Read Surah Al-Mulk verses 1–5 aloud and highlight every Noon Sakinah rule.",
                    maxPoints = 100L,
                    externalSource = "BA_CW_HW",
                    authorId = TEACHER_UID,
                    authorName = "Ustadha Maryam Aziz",
                    createdAt = tsOffset(120)
                ),
                ClassworkItem(
                    id = "cw_qt_4",
                    title = "HW: Surah Al-Mulk 1–3 Oral Tajweed Check",
                    description = "Submit recitation notes highlighting Qalqalah and Ghunnah counts.",
                    itemType = ClassworkType.ASSIGNMENT.name,
                    resourceUrl = "",
                    dueDateLabel = "HW • Completed",
                    lessonContent = "Record your 2-count Ghunnah markers across verses 1–3.",
                    maxPoints = 100L,
                    externalSource = "BA_CW_HW",
                    authorId = TEACHER_UID,
                    authorName = "Ustadha Maryam Aziz",
                    createdAt = tsOffset(140)
                ),
                ClassworkItem(
                    id = "cw_qt_3",
                    title = "Tajweed Practice Assignment: Surah Al-Mulk 1–5",
                    description = "List 3 Noon Sakinah or Madd examples from verses 1–5 and submit your reflection.",
                    itemType = ClassworkType.ASSIGNMENT.name,
                    resourceUrl = "",
                    dueDateLabel = "Due Tomorrow",
                    lessonContent = "Write down 3 words from Surah Al-Mulk (1–5) demonstrating Izhar, Idgham, or Madd Munfasil, and note how many counts (harakat) you held each one.",
                    maxPoints = 100L,
                    externalSource = "BA_CW_HW",
                    authorId = TEACHER_UID,
                    authorName = "Ustadha Maryam Aziz",
                    createdAt = tsOffset(80)
                ),
                ClassworkItem(
                    id = "cw_qt_2",
                    title = "Live Recitation Room — Surah Al-Mulk",
                    description = "Join the live recitation session at 5:00 PM.",
                    itemType = ClassworkType.LESSON_LINK.name,
                    resourceUrl = "https://quran.com/67",
                    dueDateLabel = "Today 5:00 PM",
                    lessonContent = "Prepare verses 1–10 before joining the live audio/video room. Focus on steady breath control and clear Qalqalah.",
                    maxPoints = 100L,
                    authorId = TEACHER_UID,
                    authorName = "Ustadha Maryam Aziz",
                    createdAt = tsOffset(60)
                )
            ),
            "islamic_studies" to listOf(
                ClassworkItem(
                    id = "log_is_1",
                    title = "Seerah Chapter 4 — Makkan Perseverance & Adab",
                    description = "Reflection Essay: Patience in Makkah (Due Friday)",
                    itemType = ClassworkType.RESOURCE.name,
                    resourceCategory = "Class Log",
                    resourceUrl = "",
                    dueDateLabel = "Yesterday",
                    lessonContent = "Covered Dar al-Arqam lessons and early community support.",
                    maxPoints = 10L,
                    externalSource = "BA_CW_HW",
                    authorId = TEACHER_UID,
                    authorName = "Ustadha Maryam Aziz",
                    createdAt = tsOffset(110)
                ),
                ClassworkItem(
                    id = "cw_is_1",
                    title = "Reflection Essay: Patience in Makkah",
                    description = "Write 150 words summarizing 3 lessons from early Makkan perseverance.",
                    itemType = ClassworkType.ASSIGNMENT.name,
                    resourceUrl = "",
                    dueDateLabel = "Due Friday",
                    lessonContent = "Reflect on how sincerity, community support, and steady character strengthened the early companions in Makkah.",
                    maxPoints = 100L,
                    authorId = TEACHER_UID,
                    authorName = "Ustadha Maryam Aziz",
                    createdAt = tsOffset(90)
                )
            ),
            "arabic_level_1" to listOf(
                ClassworkItem(
                    id = "cw_ar_1",
                    title = "Sun & Moon Letters Interactive Sheet",
                    description = "Identify Al-Shamsiyyah vs Al-Qamariyyah prefixes.",
                    itemType = ClassworkType.STUDY_MATERIAL.name,
                    resourceUrl = "https://bayaan.academy/arabic/sun-moon",
                    dueDateLabel = "This Week",
                    lessonContent = "When 'Al-' (ال) precedes a Sun Letter (ت ث د ذ ر ز س ش ص ض ط ظ ل ن), the Lam assimilates into the letter with a Shaddah (e.g., Ash-Shams). Moon letters keep the Lam crisp (e.g., Al-Qamar).",
                    maxPoints = 100L,
                    authorId = TEACHER_UID,
                    authorName = "Ustadha Maryam Aziz",
                    createdAt = tsOffset(150)
                ),
                ClassworkItem(
                    id = "cw_ar_2",
                    title = "HW: Connecting Jim, Ha, and Kha Practice",
                    description = "Write 6 vocabulary words in initial, medial, and final positions.",
                    itemType = ClassworkType.ASSIGNMENT.name,
                    resourceUrl = "",
                    dueDateLabel = "HW • Graded",
                    lessonContent = "Focus on baseline alignment and dot placement for ج ح خ.",
                    maxPoints = 100L,
                    externalSource = "BA_CW_HW",
                    authorId = TEACHER_UID,
                    authorName = "Ustadha Maryam Aziz",
                    createdAt = tsOffset(170)
                )
            )
        )
    )

    val submissionsByClass = MutableStateFlow(
        mapOf(
            "quran_tajweed" to listOf(
                ClassworkSubmission(
                    id = "cw_qt_4_${STUDENT_UID}",
                    classworkId = "cw_qt_4",
                    classworkTitle = "HW: Surah Al-Mulk 1–3 Oral Tajweed Check",
                    studentUid = STUDENT_UID,
                    studentName = "Amina Hassan",
                    studentEmail = DEMO_STUDENT_EMAIL,
                    responseText = "Practiced verses 1-3 with 2-count Ghunnah and clear Qalqalah on Tabaraka/Khalaqa.",
                    attachmentUrl = "",
                    status = SubmissionStatus.GRADED.name,
                    gradeScore = 95L,
                    teacherFeedback = "MashaAllah! Crisp Qalqalah and consistent Ghunnah timing.",
                    classOwnerId = TEACHER_UID,
                    createdAt = tsOffset(100),
                    updatedAt = tsOffset(50)
                ),
                ClassworkSubmission(
                    id = "cw_qt_3_demo_zayd_uid",
                    classworkId = "cw_qt_3",
                    classworkTitle = "Tajweed Practice Assignment: Surah Al-Mulk 1–5",
                    studentUid = "demo_zayd_uid",
                    studentName = "Zayd Omar",
                    studentEmail = "zayd@bayaan.edu",
                    responseText = "1) Tabaraka alladhi bi-yadihi al-mulk (Al-Qamariyyah Lam)\n2) Khalaqa al-mawta (natural Madd 2 counts)\n3) Min tafawutin (Ikhfa with 2-count Ghunnah)",
                    attachmentUrl = "",
                    status = SubmissionStatus.SUBMITTED.name,
                    gradeScore = null,
                    teacherFeedback = "",
                    classOwnerId = TEACHER_UID,
                    createdAt = tsOffset(25),
                    updatedAt = tsOffset(25)
                ),
                ClassworkSubmission(
                    id = "cw_qt_1_${STUDENT_UID}",
                    classworkId = "cw_qt_1",
                    classworkTitle = "Noon Sakinah & Tanween Interactive Guide",
                    studentUid = STUDENT_UID,
                    studentName = "Amina Hassan",
                    studentEmail = DEMO_STUDENT_EMAIL,
                    responseText = "Completed guided reading",
                    attachmentUrl = "",
                    status = SubmissionStatus.COMPLETED.name,
                    gradeScore = null,
                    teacherFeedback = "",
                    classOwnerId = TEACHER_UID,
                    createdAt = tsOffset(35),
                    updatedAt = tsOffset(35)
                )
            ),
            "arabic_level_1" to listOf(
                ClassworkSubmission(
                    id = "cw_ar_2_${STUDENT_UID}",
                    classworkId = "cw_ar_2",
                    classworkTitle = "HW: Connecting Jim, Ha, and Kha Practice",
                    studentUid = STUDENT_UID,
                    studentName = "Amina Hassan",
                    studentEmail = DEMO_STUDENT_EMAIL,
                    responseText = "Completed all 6 connecting letter forms neatly.",
                    attachmentUrl = "",
                    status = SubmissionStatus.GRADED.name,
                    gradeScore = 92L,
                    teacherFeedback = "Very neat letter joins, keep up the neatness!",
                    classOwnerId = TEACHER_UID,
                    createdAt = tsOffset(130),
                    updatedAt = tsOffset(90)
                )
            )
        )
    )

    val progressByClass = MutableStateFlow(
        mapOf(
            "quran_tajweed" to listOf(
                DailyProgressEntry(
                    id = "prog_amina",
                    studentEmail = DEMO_STUDENT_EMAIL,
                    studentName = "Amina Hassan",
                    studentUid = STUDENT_UID,
                    dateLabel = "Today",
                    memorizationCompleted = true,
                    tajweedPracticed = true,
                    homeworkSubmitted = true,
                    adabParticipation = true,
                    teacherNotes = "MashaAllah, strong Ghunnah timing on verses 1–5.",
                    updatedByUid = TEACHER_UID,
                    createdAt = tsOffset(40),
                    updatedAt = tsOffset(10)
                ),
                DailyProgressEntry(
                    id = "prog_zayd",
                    studentEmail = "zayd@bayaan.edu",
                    studentName = "Zayd Omar",
                    studentUid = "demo_zayd_uid",
                    dateLabel = "Today",
                    memorizationCompleted = true,
                    tajweedPracticed = false,
                    homeworkSubmitted = true,
                    adabParticipation = true,
                    teacherNotes = "Needs extra practice on Qalqalah endings.",
                    updatedByUid = TEACHER_UID,
                    createdAt = tsOffset(45),
                    updatedAt = tsOffset(15)
                )
            )
        )
    )

    val assessmentsByClass = MutableStateFlow(
        mapOf(
            "quran_tajweed" to listOf(
                AssessmentQuiz(
                    id = "quiz_tajweed_1",
                    title = "Noon Sakinah & Tanween Assessment",
                    description = "Proctored assessment. Switching apps, losing window focus, or pasting text triggers live alerts.",
                    proctorEnabled = true,
                    durationMinutes = 15L,
                    questions = listOf(
                        QuizQuestion(
                            prompt = "Which letters belong to Izhar Halqi (clear pronunciation)?",
                            options = listOf(
                                "ء هـ ع ح غ خ",
                                "ي ر م ل و ن",
                                "ب only",
                                "ت ث ج د ذ"
                            ),
                            correctIndex = 0L
                        ),
                        QuizQuestion(
                            prompt = "When Noon Sakinah is followed by the letter Ba (ب), which rule applies?",
                            options = listOf("Idgham", "Iqlab", "Izhar", "Madd Lazim"),
                            correctIndex = 1L
                        ),
                        QuizQuestion(
                            prompt = "How many counts (harakat) is Ghunnah held in Ikhfa Haqiqi?",
                            options = listOf("1 count", "2 counts", "4–5 counts", "6 counts"),
                            correctIndex = 1L
                        )
                    ),
                    authorId = TEACHER_UID,
                    createdAt = tsOffset(90)
                )
            ),
            "arabic_level_1" to listOf(
                AssessmentQuiz(
                    id = "quiz_arabic_1",
                    title = "Sun & Moon Letters Quick Drill",
                    description = "Practice identifying Al-Shamsiyyah words.",
                    proctorEnabled = false,
                    durationMinutes = 10L,
                    questions = listOf(
                        QuizQuestion(
                            prompt = "Which word begins with a Sun Letter (Al-Shamsiyyah)?",
                            options = listOf("Al-Qamar (القمر)", "Al-Shams (الشمس)", "Al-Bayt (البيت)", "Al-Kitab (الكتاب)"),
                            correctIndex = 1L
                        )
                    ),
                    authorId = TEACHER_UID,
                    createdAt = tsOffset(100)
                )
            )
        )
    )

    val proctorByClass = MutableStateFlow(
        mapOf(
            "quran_tajweed" to listOf(
                ProctorSession(
                    id = STUDENT_UID,
                    studentUid = STUDENT_UID,
                    studentName = "Amina Hassan",
                    studentEmail = DEMO_STUDENT_EMAIL,
                    assessmentId = "quiz_tajweed_1",
                    assessmentTitle = "Noon Sakinah & Tanween Assessment",
                    status = ProctorStatus.ACTIVE.name,
                    tabSwitchCount = 0L,
                    focusLossCount = 0L,
                    copyPasteCount = 0L,
                    warningMessage = "",
                    testLocked = false,
                    recentEvents = listOf("13:25:10 • Entered proctored assessment"),
                    classOwnerId = TEACHER_UID,
                    staffUids = listOf(ADMIN_UID, TEACHER_UID),
                    createdAt = tsOffset(10),
                    updatedAt = tsOffset(2)
                ),
                ProctorSession(
                    id = "demo_zayd_uid",
                    studentUid = "demo_zayd_uid",
                    studentName = "Zayd Omar",
                    studentEmail = "zayd@bayaan.edu",
                    assessmentId = "quiz_tajweed_1",
                    assessmentTitle = "Noon Sakinah & Tanween Assessment",
                    status = ProctorStatus.TAB_SWITCHED.name,
                    tabSwitchCount = 2L,
                    focusLossCount = 2L,
                    copyPasteCount = 0L,
                    warningMessage = "",
                    testLocked = false,
                    recentEvents = listOf(
                        "13:26:02 • Window focus lost (split-screen / app switch)",
                        "13:28:19 • App moved to background"
                    ),
                    classOwnerId = TEACHER_UID,
                    staffUids = listOf(ADMIN_UID, TEACHER_UID),
                    createdAt = tsOffset(12),
                    updatedAt = tsOffset(1)
                ),
                ProctorSession(
                    id = "demo_bilal_uid",
                    studentUid = "demo_bilal_uid",
                    studentName = "Bilal Siddiqui",
                    studentEmail = "bilal.new@bayaan.edu",
                    assessmentId = "quiz_tajweed_1",
                    assessmentTitle = "Noon Sakinah & Tanween Assessment",
                    status = ProctorStatus.FLAGGED.name,
                    tabSwitchCount = 3L,
                    focusLossCount = 4L,
                    copyPasteCount = 2L,
                    warningMessage = "Multiple clipboard paste attempts detected.",
                    testLocked = false,
                    recentEvents = listOf(
                        "13:24:11 • Clipboard paste attempt blocked",
                        "13:27:45 • App switched away for 14s"
                    ),
                    classOwnerId = TEACHER_UID,
                    staffUids = listOf(ADMIN_UID, TEACHER_UID),
                    createdAt = tsOffset(15),
                    updatedAt = tsOffset(1)
                )
            )
        )
    )

    val parentRequests = MutableStateFlow(
        listOf(
            ParentLinkRequest(
                id = "req_khadija",
                parentUid = "demo_parent_khadija",
                parentName = "Sister Khadija Noor",
                parentEmail = "khadija.noor@bayaan.edu",
                studentIdentifier = "zayd@bayaan.edu",
                classId = "quran_tajweed",
                classTitle = "Quran & Tajweed",
                classOwnerId = TEACHER_UID,
                staffUids = listOf(ADMIN_UID, TEACHER_UID),
                status = LinkRequestStatus.PENDING.name,
                createdAt = tsOffset(22),
                updatedAt = tsOffset(22)
            )
        )
    )

    val liveParticipantsByClass = MutableStateFlow(
        mapOf(
            "quran_tajweed" to listOf(
                LiveParticipant(
                    id = TEACHER_UID,
                    uid = TEACHER_UID,
                    name = "Ustadha Maryam Aziz",
                    role = UserRole.TEACHER.name,
                    cameraEnabled = true,
                    micMuted = false,
                    handRaised = false,
                    speaking = true,
                    reaction = "✨",
                    classOwnerId = TEACHER_UID,
                    createdAt = tsOffset(15),
                    updatedAt = tsOffset(1)
                ),
                LiveParticipant(
                    id = "demo_zayd_uid",
                    uid = "demo_zayd_uid",
                    name = "Zayd Omar",
                    role = UserRole.STUDENT.name,
                    cameraEnabled = false,
                    micMuted = true,
                    handRaised = true,
                    speaking = false,
                    reaction = "✋",
                    classOwnerId = TEACHER_UID,
                    createdAt = tsOffset(10),
                    updatedAt = tsOffset(1)
                )
            )
        )
    )

    val pollsByClass = MutableStateFlow(
        mapOf(
            "quran_tajweed" to listOf(
                LivePoll(
                    id = "poll_tajweed_1",
                    question = "Which Tajweed rule applies when Noon Sakinah meets Ba (ب) in مِنْ بَعْدِ?",
                    options = listOf("Izhar Halqi", "Iqlab", "Idgham", "Ikhfa"),
                    optionCounts = listOf(1L, 7L, 2L, 1L),
                    votedUids = listOf("demo_zayd_uid"),
                    active = true,
                    authorId = TEACHER_UID,
                    classOwnerId = TEACHER_UID,
                    createdAt = tsOffset(12),
                    updatedAt = tsOffset(2)
                )
            )
        )
    )

    val attendanceByClass = MutableStateFlow(
        mapOf(
            "quran_tajweed" to listOf(
                // Today (daysAgo = 0)
                demoAtt("att_qt_amina_0", DEMO_STUDENT_EMAIL, "Amina Hassan", STUDENT_UID, 0, AttendanceStatus.PRESENT),
                demoAtt("att_qt_zayd_0", "zayd@bayaan.edu", "Zayd Omar", "demo_zayd_uid", 0, AttendanceStatus.LATE),
                demoAtt("att_qt_bilal_0", "bilal.new@bayaan.edu", "Bilal Siddiqui", "demo_bilal_uid", 0, AttendanceStatus.ABSENT),
                // 2-4 days ago
                demoAtt("att_qt_amina_2", DEMO_STUDENT_EMAIL, "Amina Hassan", STUDENT_UID, 2, AttendanceStatus.PRESENT),
                demoAtt("att_qt_zayd_2", "zayd@bayaan.edu", "Zayd Omar", "demo_zayd_uid", 2, AttendanceStatus.LATE),
                demoAtt("att_qt_bilal_2", "bilal.new@bayaan.edu", "Bilal Siddiqui", "demo_bilal_uid", 2, AttendanceStatus.ABSENT),
                // 1 week ago
                demoAtt("att_qt_amina_7", DEMO_STUDENT_EMAIL, "Amina Hassan", STUDENT_UID, 7, AttendanceStatus.PRESENT),
                demoAtt("att_qt_zayd_7", "zayd@bayaan.edu", "Zayd Omar", "demo_zayd_uid", 7, AttendanceStatus.LATE),
                demoAtt("att_qt_bilal_7", "bilal.new@bayaan.edu", "Bilal Siddiqui", "demo_bilal_uid", 7, AttendanceStatus.ABSENT),
                demoAtt("att_qt_amina_9", DEMO_STUDENT_EMAIL, "Amina Hassan", STUDENT_UID, 9, AttendanceStatus.PRESENT),
                demoAtt("att_qt_zayd_9", "zayd@bayaan.edu", "Zayd Omar", "demo_zayd_uid", 9, AttendanceStatus.PRESENT),
                demoAtt("att_qt_bilal_9", "bilal.new@bayaan.edu", "Bilal Siddiqui", "demo_bilal_uid", 9, AttendanceStatus.LATE),
                // 2 weeks ago
                demoAtt("att_qt_amina_14", DEMO_STUDENT_EMAIL, "Amina Hassan", STUDENT_UID, 14, AttendanceStatus.PRESENT),
                demoAtt("att_qt_zayd_14", "zayd@bayaan.edu", "Zayd Omar", "demo_zayd_uid", 14, AttendanceStatus.LATE),
                demoAtt("att_qt_bilal_14", "bilal.new@bayaan.edu", "Bilal Siddiqui", "demo_bilal_uid", 14, AttendanceStatus.PRESENT),
                // 3 weeks ago
                demoAtt("att_qt_amina_21", DEMO_STUDENT_EMAIL, "Amina Hassan", STUDENT_UID, 21, AttendanceStatus.PRESENT),
                demoAtt("att_qt_zayd_21", "zayd@bayaan.edu", "Zayd Omar", "demo_zayd_uid", 21, AttendanceStatus.PRESENT),
                demoAtt("att_qt_bilal_21", "bilal.new@bayaan.edu", "Bilal Siddiqui", "demo_bilal_uid", 21, AttendanceStatus.ABSENT)
            ),
            "islamic_studies" to listOf(
                demoAtt("att_is_amina_1", DEMO_STUDENT_EMAIL, "Amina Hassan", STUDENT_UID, 1, AttendanceStatus.PRESENT, ADMIN_UID),
                demoAtt("att_is_zayd_1", "zayd@bayaan.edu", "Zayd Omar", "demo_zayd_uid", 1, AttendanceStatus.LATE, ADMIN_UID),
                demoAtt("att_is_amina_8", DEMO_STUDENT_EMAIL, "Amina Hassan", STUDENT_UID, 8, AttendanceStatus.PRESENT, ADMIN_UID),
                demoAtt("att_is_zayd_8", "zayd@bayaan.edu", "Zayd Omar", "demo_zayd_uid", 8, AttendanceStatus.ABSENT, ADMIN_UID)
            )
        )
    )

    val bucksTransactions = MutableStateFlow(
        listOf(
            BayaanBucksTx(
                id = "tx_demo_1",
                txType = BucksTxType.AWARD.name,
                amount = 35L,
                fromUid = TEACHER_UID,
                fromName = "Ustadha Maryam Aziz",
                fromEmail = "maryam@bayaan.edu",
                toUid = STUDENT_UID,
                toName = "Amina Hassan",
                toEmail = DEMO_STUDENT_EMAIL,
                reason = "Tajweed Makharij Excellence",
                classId = "quran_tajweed",
                classOwnerId = TEACHER_UID,
                staffUids = listOf(ADMIN_UID, TEACHER_UID),
                memberUids = listOf(ADMIN_UID, TEACHER_UID, STUDENT_UID),
                createdAt = tsOffset(180),
                updatedAt = tsOffset(180)
            ),
            BayaanBucksTx(
                id = "tx_demo_2",
                txType = BucksTxType.AWARD.name,
                amount = 25L,
                fromUid = ADMIN_UID,
                fromName = "Dr. Yusuf Rahman",
                fromEmail = "admin@bayaan.edu",
                toUid = STUDENT_UID,
                toName = "Amina Hassan",
                toEmail = DEMO_STUDENT_EMAIL,
                reason = "On-Time BA CW/HW Streak",
                classId = "quran_tajweed",
                classOwnerId = TEACHER_UID,
                staffUids = listOf(ADMIN_UID, TEACHER_UID),
                memberUids = listOf(ADMIN_UID, TEACHER_UID, STUDENT_UID),
                createdAt = tsOffset(90),
                updatedAt = tsOffset(90)
            ),
            BayaanBucksTx(
                id = "tx_demo_3",
                txType = BucksTxType.AWARD.name,
                amount = 45L,
                fromUid = TEACHER_UID,
                fromName = "Ustadha Maryam Aziz",
                fromEmail = "maryam@bayaan.edu",
                toUid = "demo_zayd_uid",
                toName = "Zayd Omar",
                toEmail = "zayd@bayaan.edu",
                reason = "Helping Classmates & Adab",
                classId = "quran_tajweed",
                classOwnerId = TEACHER_UID,
                staffUids = listOf(ADMIN_UID, TEACHER_UID),
                memberUids = listOf(ADMIN_UID, TEACHER_UID, "demo_zayd_uid", STUDENT_UID),
                createdAt = tsOffset(70),
                updatedAt = tsOffset(70)
            ),
            BayaanBucksTx(
                id = "tx_demo_4",
                txType = BucksTxType.DONATE.name,
                amount = 10L,
                fromUid = STUDENT_UID,
                fromName = "Amina Hassan",
                fromEmail = DEMO_STUDENT_EMAIL,
                toUid = "demo_zayd_uid",
                toName = "Zayd Omar",
                toEmail = "zayd@bayaan.edu",
                reason = "Thank you for helping review Surah Al-Mulk!",
                classId = "quran_tajweed",
                classOwnerId = TEACHER_UID,
                staffUids = listOf(ADMIN_UID, TEACHER_UID),
                memberUids = listOf(ADMIN_UID, TEACHER_UID, STUDENT_UID, "demo_zayd_uid"),
                createdAt = tsOffset(25),
                updatedAt = tsOffset(25)
            )
        )
    )
}

class DemoAcademyRepository : AcademyRepository {

    override fun observeUserProfile(uid: String): Flow<UserProfile?> =
        DemoAcademyStore.profiles.map { it[uid] }

    override suspend fun saveUserProfile(
        uid: String,
        name: String,
        email: String,
        role: UserRole,
        institutionName: String,
        dailyProgressEnabled: Boolean,
        linkedStudentEmail: String
    ): Result<UserProfile> {
        val profile = UserProfile(
            id = uid,
            uid = uid,
            name = name.trim().ifBlank { "Bayaan Demo User" },
            email = email.trim().lowercase().ifBlank { "demo@bayaan.edu" },
            role = role.name,
            institutionName = institutionName.trim(),
            dailyProgressEnabled = dailyProgressEnabled,
            linkedStudentEmail = linkedStudentEmail.trim().lowercase(),
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        DemoAcademyStore.profiles.update { it + (uid to profile) }
        return Result.success(profile)
    }

    override suspend fun seedDefaultSchoolIfNeeded(profile: UserProfile): Result<Unit> =
        Result.success(Unit)

    override fun observeClassroomsForUser(profile: UserProfile): Flow<List<Classroom>> =
        DemoAcademyStore.classrooms.map { list ->
            if (profile.isAcademyOwner()) {
                list.sortedWith(compareBy<Classroom> { it.parsedChannelType.ordinal }.thenBy { it.title })
            } else {
                val role = profile.parsedRole
                val email = profile.email.trim().lowercase()
                list.filter { c ->
                    when (role) {
                        UserRole.ADMIN, UserRole.TEACHER -> true
                        UserRole.STUDENT, UserRole.CLASS_ASSISTANT ->
                            profile.uid in c.studentUids || email in c.enrolledEmails || c.parsedChannelType != ChannelType.CLASS
                        UserRole.PARENT -> profile.uid in c.approvedParentUids || c.parsedChannelType != ChannelType.CLASS
                    }
                }.sortedWith(compareBy<Classroom> { it.parsedChannelType.ordinal }.thenBy { it.title })
            }
        }

    override suspend fun createClassroom(
        ownerProfile: UserProfile,
        title: String,
        description: String,
        channelType: ChannelType,
        dailyProgressEnabled: Boolean,
        division: CourseDivision,
        baCourseCode: String
    ): Result<String> {
        val clean = title.trim()
        if (clean.length < 2) return Result.failure(IllegalArgumentException("Class title must be at least 2 characters."))
        val id = "class_${UUID.randomUUID().toString().take(8)}"
        val code = baCourseCode.trim().uppercase().ifBlank {
            if (channelType == ChannelType.CLASS) BaCwHwClient.generateCourseCode(division, clean) else ""
        }
        val newClass = Classroom(
            id = id,
            title = clean,
            description = description.trim(),
            channelType = channelType.name,
            ownerId = ownerProfile.uid,
            staffUids = listOf(DemoAcademyStore.ADMIN_UID, DemoAcademyStore.TEACHER_UID, ownerProfile.uid).distinct(),
            studentUids = listOf(DemoAcademyStore.STUDENT_UID),
            enrolledEmails = listOf(DemoAcademyStore.DEMO_STUDENT_EMAIL),
            approvedParentUids = listOf(DemoAcademyStore.PARENT_UID),
            dailyProgressEnabled = dailyProgressEnabled,
            division = division.code,
            baCourseCode = code,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        DemoAcademyStore.classrooms.update { it + newClass }
        return Result.success(id)
    }

    override suspend fun createMultipleCourses(
        ownerProfile: UserProfile,
        courses: List<Triple<String, String, CourseDivision>>,
        studentEmails: List<String>,
        dailyProgressEnabled: Boolean
    ): Result<List<String>> {
        val cleanedCourses = courses.mapNotNull { (title, desc, div) ->
            val t = title.trim()
            if (t.length >= 2) Triple(t, desc.trim(), div) else null
        }
        if (cleanedCourses.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter at least one course title."))
        }
        val validEmails = studentEmails
            .map { it.trim().lowercase() }
            .filter { it.contains("@") }
            .distinct()
        val createdIds = mutableListOf<String>()
        val newClasses = cleanedCourses.map { (title, desc, division) ->
            val id = "${title.lowercase().replace(Regex("[^a-z0-9]+"), "_")}_${UUID.randomUUID().toString().take(4)}"
            createdIds.add(id)
            Classroom(
                id = id,
                title = title,
                description = desc,
                channelType = ChannelType.CLASS.name,
                ownerId = ownerProfile.uid,
                staffUids = listOf(DemoAcademyStore.ADMIN_UID, DemoAcademyStore.TEACHER_UID, ownerProfile.uid).distinct(),
                enrolledEmails = validEmails,
                approvedParentUids = listOf(DemoAcademyStore.PARENT_UID),
                dailyProgressEnabled = dailyProgressEnabled,
                division = division.code,
                baCourseCode = BaCwHwClient.generateCourseCode(division, title),
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        }
        DemoAcademyStore.classrooms.update { it + newClasses }
        return Result.success(createdIds)
    }

    override suspend fun toggleMuteStudentChat(classId: String, muted: Boolean): Result<Unit> {
        DemoAcademyStore.classrooms.update { list ->
            list.map { if (it.id == classId) it.copy(muteStudentChat = muted, updatedAt = Timestamp.now()) else it }
        }
        return Result.success(Unit)
    }

    override suspend fun toggleProctorMode(classId: String, active: Boolean): Result<Unit> {
        DemoAcademyStore.classrooms.update { list ->
            list.map { if (it.id == classId) it.copy(proctorModeActive = active, updatedAt = Timestamp.now()) else it }
        }
        return Result.success(Unit)
    }

    override suspend fun enrollStudentEmail(classroom: Classroom, studentEmail: String): Result<Unit> =
        enrollStudentEmails(classroom, listOf(studentEmail)).map { Unit }

    override suspend fun enrollStudentEmails(classroom: Classroom, studentEmails: List<String>): Result<Int> {
        val cleaned = studentEmails
            .map { it.trim().lowercase() }
            .filter { it.contains("@") }
            .distinct()
        if (cleaned.isEmpty()) return Result.failure(IllegalArgumentException("Enter at least one valid student email address."))
        DemoAcademyStore.classrooms.update { list ->
            list.map {
                if (it.id == classroom.id) {
                    it.copy(enrolledEmails = (it.enrolledEmails + cleaned).distinct(), updatedAt = Timestamp.now())
                } else it
            }
        }
        return Result.success(cleaned.size)
    }

    override suspend fun updateStudentClassRole(
        classroom: Classroom,
        studentEmail: String,
        newRole: UserRole,
        studentUid: String
    ): Result<Unit> {
        val normalizedEmail = studentEmail.trim().lowercase()
        if (normalizedEmail.isBlank() && studentUid.isBlank()) {
            return Result.failure(IllegalArgumentException("Select a valid student."))
        }
        DemoAcademyStore.classrooms.update { list ->
            list.map { c ->
                if (c.id != classroom.id) c
                else {
                    val nextEnrolled = if (normalizedEmail.isNotBlank()) {
                        (c.enrolledEmails + normalizedEmail).distinct()
                    } else c.enrolledEmails
                    val nextAssistants = when (newRole) {
                        UserRole.CLASS_ASSISTANT -> (c.classAssistantEmails + normalizedEmail).filter { it.isNotBlank() }.distinct()
                        else -> c.classAssistantEmails.filterNot { it.equals(normalizedEmail, ignoreCase = true) }
                    }
                    val nextStaff = when {
                        newRole.isStaff && studentUid.isNotBlank() -> (c.staffUids + studentUid).distinct()
                        !newRole.isStaff && studentUid.isNotBlank() && studentUid != c.ownerId ->
                            c.staffUids.filterNot { it == studentUid }
                        else -> c.staffUids
                    }
                    c.copy(
                        enrolledEmails = nextEnrolled,
                        classAssistantEmails = nextAssistants,
                        staffUids = nextStaff,
                        updatedAt = Timestamp.now()
                    )
                }
            }
        }
        DemoAcademyStore.profiles.update { map ->
            map.mapValues { (_, p) ->
                val emailMatch = normalizedEmail.isNotBlank() && p.email.equals(normalizedEmail, ignoreCase = true)
                val uidMatch = studentUid.isNotBlank() && p.uid == studentUid
                if (emailMatch || uidMatch) {
                    p.copy(role = newRole.name, updatedAt = Timestamp.now())
                } else p
            }
        }
        return Result.success(Unit)
    }

    override fun observeMessages(classId: String, uid: String, email: String): Flow<List<ChatMessage>> =
        DemoAcademyStore.messagesByClass.map { it[classId].orEmpty() }

    override suspend fun sendMessage(
        classroom: Classroom,
        senderProfile: UserProfile,
        text: String,
        audioDurationSec: Long?,
        audioLocalPath: String?
    ): Result<Unit> {
        val clean = text.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Message cannot be empty."))
        if (classroom.muteStudentChat && !senderProfile.hasStaffControl) {
            return Result.failure(IllegalStateException("Student chat is muted during the live lesson."))
        }
        val msg = ChatMessage(
            id = "msg_${UUID.randomUUID().toString().take(8)}",
            senderId = senderProfile.uid,
            senderName = senderProfile.name,
            senderRole = senderProfile.parsedRole.name,
            text = clean,
            pinned = false,
            audioDurationSec = audioDurationSec,
            audioLocalPath = audioLocalPath,
            classOwnerId = classroom.ownerId,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        DemoAcademyStore.messagesByClass.update { map ->
            map + (classroom.id to (map[classroom.id].orEmpty() + msg))
        }
        return Result.success(Unit)
    }

    override suspend fun togglePinMessage(classroom: Classroom, message: ChatMessage, pinned: Boolean): Result<Unit> {
        DemoAcademyStore.messagesByClass.update { map ->
            val updated = map[classroom.id].orEmpty().map {
                if (it.id == message.id) it.copy(pinned = pinned) else it
            }
            map + (classroom.id to updated)
        }
        DemoAcademyStore.classrooms.update { list ->
            list.map {
                if (it.id == classroom.id) {
                    it.copy(
                        pinnedAnnouncementId = if (pinned) message.id else "",
                        pinnedAnnouncementText = if (pinned) message.text else ""
                    )
                } else it
            }
        }
        return Result.success(Unit)
    }

    override fun observeClasswork(classId: String, uid: String, email: String): Flow<List<ClassworkItem>> =
        DemoAcademyStore.classworkByClass.map { it[classId].orEmpty() }

    override suspend fun addClasswork(
        classroom: Classroom,
        authorProfile: UserProfile,
        title: String,
        description: String,
        itemType: ClassworkType,
        resourceUrl: String,
        dueDateLabel: String,
        lessonContent: String,
        maxPoints: Long,
        externalSource: String,
        resourceCategory: String
    ): Result<Unit> {
        val clean = title.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Title is required."))
        val item = ClassworkItem(
            id = "cw_${UUID.randomUUID().toString().take(8)}",
            title = clean,
            description = description.trim(),
            itemType = itemType.name,
            resourceCategory = resourceCategory.trim(),
            resourceUrl = resourceUrl.trim(),
            dueDateLabel = dueDateLabel.trim(),
            lessonContent = lessonContent.trim(),
            maxPoints = maxPoints.coerceIn(1L, 1000L),
            externalSource = externalSource.trim(),
            authorId = authorProfile.uid,
            authorName = authorProfile.name,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        DemoAcademyStore.classworkByClass.update { map ->
            map + (classroom.id to (listOf(item) + map[classroom.id].orEmpty()))
        }
        return Result.success(Unit)
    }

    override fun observeSubmissions(classId: String, uid: String, isStaff: Boolean): Flow<List<ClassworkSubmission>> =
        DemoAcademyStore.submissionsByClass.map { map ->
            val list = map[classId].orEmpty()
            if (isStaff) list else list.filter { it.studentUid == uid }
        }

    override suspend fun submitClasswork(
        classroom: Classroom,
        studentProfile: UserProfile,
        item: ClassworkItem,
        responseText: String,
        attachmentUrl: String,
        completedOnly: Boolean
    ): Result<Unit> {
        val cleanText = responseText.trim()
        if (!completedOnly && cleanText.isEmpty() && attachmentUrl.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter your written response or link before submitting."))
        }
        val subId = "${item.id}_${studentProfile.uid}"
        DemoAcademyStore.submissionsByClass.update { map ->
            val list = map[classroom.id].orEmpty().toMutableList()
            val idx = list.indexOfFirst { it.id == subId }
            val existing = if (idx >= 0) list[idx] else null
            val next = ClassworkSubmission(
                id = subId,
                classworkId = item.id,
                classworkTitle = item.title,
                studentUid = studentProfile.uid,
                studentName = studentProfile.name,
                studentEmail = studentProfile.email,
                responseText = if (completedOnly && cleanText.isEmpty()) "Lesson completed" else cleanText,
                attachmentUrl = attachmentUrl.trim(),
                status = if (completedOnly) SubmissionStatus.COMPLETED.name else SubmissionStatus.SUBMITTED.name,
                gradeScore = existing?.gradeScore,
                teacherFeedback = existing?.teacherFeedback.orEmpty(),
                classOwnerId = classroom.ownerId,
                createdAt = existing?.createdAt ?: Timestamp.now(),
                updatedAt = Timestamp.now()
            )
            if (idx >= 0) list[idx] = next else list.add(0, next)
            map + (classroom.id to list)
        }
        return Result.success(Unit)
    }

    override suspend fun gradeClassworkSubmission(
        classroom: Classroom,
        submissionId: String,
        gradeScore: Long,
        teacherFeedback: String
    ): Result<Unit> {
        DemoAcademyStore.submissionsByClass.update { map ->
            val updated = map[classroom.id].orEmpty().map { sub ->
                if (sub.id == submissionId) {
                    sub.copy(
                        gradeScore = gradeScore.coerceIn(0L, 1000L),
                        teacherFeedback = teacherFeedback.trim(),
                        status = SubmissionStatus.GRADED.name,
                        updatedAt = Timestamp.now()
                    )
                } else sub
            }
            map + (classroom.id to updated)
        }
        return Result.success(Unit)
    }

    override suspend fun upsertStudentAssignmentGrade(
        classroom: Classroom,
        item: ClassworkItem,
        studentUid: String,
        studentName: String,
        studentEmail: String,
        gradeScore: Long?,
        gradeTag: String,
        teacherFeedback: String
    ): Result<Unit> {
        val cleanEmail = studentEmail.trim().lowercase().ifBlank { "student@bayaan.edu" }
        val resolvedUid = studentUid.trim().ifBlank { "email_$cleanEmail" }
        val cleanTag = gradeTag.trim().uppercase()
        val rawFeedback = teacherFeedback.trim()
            .replace(Regex("^\\[(LATE|MISSING|EXCUSED|EXEMPT)]\\s*"), "")
            .trim()
        val taggedFeedback = when (cleanTag) {
            "LATE", "MISSING", "EXCUSED" -> if (rawFeedback.isNotBlank()) "[$cleanTag] $rawFeedback" else "[$cleanTag]"
            else -> rawFeedback
        }.take(1000)
        val effectiveScore = when (cleanTag) {
            "EXCUSED", "EXEMPT" -> null
            "MISSING" -> (gradeScore ?: 0L).coerceIn(0L, 1000L)
            else -> gradeScore?.coerceIn(0L, 1000L)
        }
        DemoAcademyStore.submissionsByClass.update { map ->
            val list = map[classroom.id].orEmpty().toMutableList()
            val idx = list.indexOfFirst { sub ->
                sub.classworkId == item.id &&
                    ((resolvedUid.isNotBlank() && sub.studentUid == resolvedUid) ||
                        (cleanEmail.isNotBlank() && sub.studentEmail.trim().lowercase() == cleanEmail))
            }
            if (idx >= 0) {
                val existing = list[idx]
                list[idx] = existing.copy(
                    gradeScore = effectiveScore,
                    teacherFeedback = taggedFeedback,
                    status = SubmissionStatus.GRADED.name,
                    updatedAt = Timestamp.now()
                )
            } else {
                list.add(
                    0,
                    ClassworkSubmission(
                        id = "${item.id}_$resolvedUid",
                        classworkId = item.id,
                        classworkTitle = item.title,
                        studentUid = resolvedUid,
                        studentName = studentName.trim().ifBlank { cleanEmail.substringBefore("@") },
                        studentEmail = cleanEmail,
                        responseText = if (cleanTag == "MISSING") "Unsubmitted assignment marked Missing by instructor." else "Graded directly by instructor.",
                        attachmentUrl = "",
                        status = SubmissionStatus.GRADED.name,
                        gradeScore = effectiveScore,
                        teacherFeedback = taggedFeedback,
                        classOwnerId = classroom.ownerId,
                        createdAt = Timestamp.now(),
                        updatedAt = Timestamp.now()
                    )
                )
            }
            map + (classroom.id to list)
        }
        return Result.success(Unit)
    }

    override fun observeDailyProgress(classId: String, uid: String, email: String): Flow<List<DailyProgressEntry>> =
        DemoAcademyStore.progressByClass.map { it[classId].orEmpty() }

    override suspend fun upsertDailyProgress(
        classroom: Classroom,
        staffUid: String,
        entry: DailyProgressEntry
    ): Result<Unit> {
        val docId = entry.id.ifBlank { "prog_${entry.studentEmail.hashCode()}" }
        val updatedEntry = entry.copy(
            id = docId,
            updatedByUid = staffUid,
            updatedAt = Timestamp.now(),
            createdAt = entry.createdAt ?: Timestamp.now()
        )
        DemoAcademyStore.progressByClass.update { map ->
            val current = map[classroom.id].orEmpty().toMutableList()
            val idx = current.indexOfFirst { it.id == docId || it.studentEmail.equals(entry.studentEmail, true) }
            if (idx >= 0) current[idx] = updatedEntry else current.add(updatedEntry)
            map + (classroom.id to current)
        }
        return Result.success(Unit)
    }

    override fun observeAssessments(classId: String, uid: String, email: String): Flow<List<AssessmentQuiz>> =
        DemoAcademyStore.assessmentsByClass.map { it[classId].orEmpty() }

    override suspend fun createAssessment(
        classroom: Classroom,
        authorUid: String,
        title: String,
        description: String,
        proctorEnabled: Boolean,
        durationMinutes: Long,
        questions: List<QuizQuestion>
    ): Result<Unit> {
        val clean = title.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Quiz title is required."))
        val quiz = AssessmentQuiz(
            id = "quiz_${UUID.randomUUID().toString().take(8)}",
            title = clean,
            description = description.trim(),
            proctorEnabled = proctorEnabled,
            durationMinutes = durationMinutes,
            questions = questions,
            authorId = authorUid,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        DemoAcademyStore.assessmentsByClass.update { map ->
            map + (classroom.id to (listOf(quiz) + map[classroom.id].orEmpty()))
        }
        return Result.success(Unit)
    }

    override fun observeProctorSessions(classId: String, isStaff: Boolean, uid: String): Flow<List<ProctorSession>> =
        DemoAcademyStore.proctorByClass.map { map ->
            val list = map[classId].orEmpty()
            if (isStaff) list else list.filter { it.studentUid == uid }
        }

    override suspend fun upsertStudentProctorSession(
        classroom: Classroom,
        studentProfile: UserProfile,
        assessment: AssessmentQuiz,
        status: ProctorStatus,
        tabSwitchCount: Long,
        focusLossCount: Long,
        copyPasteCount: Long,
        recentEvents: List<String>,
        submittedScore: Long?,
        screenShareProctored: Boolean,
        screenShareViolationCount: Long
    ): Result<Unit> {
        DemoAcademyStore.proctorByClass.update { map ->
            val list = map[classroom.id].orEmpty().toMutableList()
            val idx = list.indexOfFirst { it.studentUid == studentProfile.uid }
            val existing = if (idx >= 0) list[idx] else null
            if (existing?.testLocked == true) {
                return Result.failure(IllegalStateException("Assessment is locked by your teacher."))
            }
            val next = ProctorSession(
                id = studentProfile.uid,
                studentUid = studentProfile.uid,
                studentName = studentProfile.name,
                studentEmail = studentProfile.email,
                assessmentId = assessment.id,
                assessmentTitle = assessment.title,
                status = status.name,
                tabSwitchCount = tabSwitchCount,
                focusLossCount = focusLossCount,
                copyPasteCount = copyPasteCount,
                warningMessage = existing?.warningMessage.orEmpty(),
                testLocked = existing?.testLocked ?: false,
                submittedScore = submittedScore ?: existing?.submittedScore,
                recentEvents = recentEvents.takeLast(30),
                screenShareProctored = screenShareProctored,
                screenShareViolationCount = screenShareViolationCount,
                classOwnerId = classroom.ownerId,
                staffUids = classroom.staffUids,
                createdAt = existing?.createdAt ?: Timestamp.now(),
                updatedAt = Timestamp.now()
            )
            if (idx >= 0) list[idx] = next else list.add(0, next)
            map + (classroom.id to list)
        }
        return Result.success(Unit)
    }

    override suspend fun sendProctorWarning(classId: String, studentUid: String, warningMessage: String): Result<Unit> {
        DemoAcademyStore.proctorByClass.update { map ->
            val updated = map[classId].orEmpty().map {
                if (it.studentUid == studentUid) {
                    it.copy(
                        status = ProctorStatus.FLAGGED.name,
                        warningMessage = warningMessage.trim(),
                        updatedAt = Timestamp.now()
                    )
                } else it
            }
            map + (classId to updated)
        }
        return Result.success(Unit)
    }

    override suspend fun setProctorTestLocked(classId: String, studentUid: String, locked: Boolean): Result<Unit> {
        DemoAcademyStore.proctorByClass.update { map ->
            val updated = map[classId].orEmpty().map {
                if (it.studentUid == studentUid) {
                    it.copy(
                        status = if (locked) ProctorStatus.LOCKED.name else ProctorStatus.ACTIVE.name,
                        testLocked = locked,
                        updatedAt = Timestamp.now()
                    )
                } else it
            }
            map + (classId to updated)
        }
        return Result.success(Unit)
    }

    override fun observeParentLinkRequests(uid: String, isStaff: Boolean): Flow<List<ParentLinkRequest>> =
        DemoAcademyStore.parentRequests.map { list ->
            if (isStaff) list else list.filter { it.parentUid == uid }
        }

    override suspend fun createParentLinkRequest(
        parentProfile: UserProfile,
        studentIdentifier: String,
        classCodeOrId: String
    ): Result<Unit> {
        val cleanStudent = studentIdentifier.trim()
        if (cleanStudent.isEmpty()) return Result.failure(IllegalArgumentException("Enter student email or username."))
        val matchingClass = DemoAcademyStore.classrooms.value.firstOrNull {
            it.id.equals(classCodeOrId.trim(), true) || it.title.equals(classCodeOrId.trim(), true)
        } ?: DemoAcademyStore.classrooms.value.first()

        val req = ParentLinkRequest(
            id = "req_${UUID.randomUUID().toString().take(8)}",
            parentUid = parentProfile.uid,
            parentName = parentProfile.name,
            parentEmail = parentProfile.email,
            studentIdentifier = cleanStudent,
            classId = matchingClass.id,
            classTitle = matchingClass.title,
            classOwnerId = matchingClass.ownerId,
            staffUids = matchingClass.staffUids,
            status = LinkRequestStatus.PENDING.name,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        DemoAcademyStore.parentRequests.update { listOf(req) + it }
        return Result.success(Unit)
    }

    override suspend fun resolveParentLinkRequest(request: ParentLinkRequest, approved: Boolean): Result<Unit> {
        DemoAcademyStore.parentRequests.update { list ->
            list.map {
                if (it.id == request.id) {
                    it.copy(
                        status = if (approved) LinkRequestStatus.APPROVED.name else LinkRequestStatus.REJECTED.name,
                        updatedAt = Timestamp.now()
                    )
                } else it
            }
        }
        if (approved) {
            DemoAcademyStore.classrooms.update { list ->
                list.map {
                    if (it.id == request.classId) {
                        it.copy(approvedParentUids = (it.approvedParentUids + request.parentUid).distinct())
                    } else it
                }
            }
        }
        return Result.success(Unit)
    }

    override suspend fun setLiveSessionActive(
        classroom: Classroom,
        active: Boolean,
        hostName: String
    ): Result<Unit> {
        DemoAcademyStore.classrooms.update { list ->
            list.map {
                if (it.id == classroom.id) {
                    it.copy(
                        liveSessionActive = active,
                        liveHostName = if (active) hostName else "",
                        updatedAt = Timestamp.now()
                    )
                } else it
            }
        }
        return Result.success(Unit)
    }

    override fun observeLiveParticipants(classId: String, uid: String, email: String): Flow<List<LiveParticipant>> =
        DemoAcademyStore.liveParticipantsByClass.map { map ->
            map[classId].orEmpty()
                .sortedWith(
                    compareByDescending<LiveParticipant> { it.hasStaffControl }
                        .thenByDescending { it.handRaised }
                        .thenBy { it.name }
                )
        }

    override suspend fun joinOrUpdateLiveParticipant(
        classroom: Classroom,
        profile: UserProfile,
        cameraEnabled: Boolean,
        micMuted: Boolean,
        handRaised: Boolean,
        speaking: Boolean,
        reaction: String,
        cameraComplianceStatus: String
    ): Result<Unit> {
        val forced = !profile.hasStaffControl && classroom.isCameraForcedForStudent(profile.uid)
        DemoAcademyStore.liveParticipantsByClass.update { map ->
            val current = map[classroom.id].orEmpty().toMutableList()
            val idx = current.indexOfFirst { it.uid == profile.uid }
            val existing = if (idx >= 0) current[idx] else null
            val updated = LiveParticipant(
                id = profile.uid,
                uid = profile.uid,
                name = profile.name,
                role = profile.parsedRole.name,
                cameraEnabled = cameraEnabled,
                micMuted = micMuted,
                handRaised = handRaised,
                speaking = speaking,
                reaction = reaction,
                cameraForcedByStaff = forced,
                cameraComplianceStatus = cameraComplianceStatus,
                classOwnerId = classroom.ownerId,
                createdAt = existing?.createdAt ?: Timestamp.now(),
                updatedAt = Timestamp.now()
            )
            if (idx >= 0) current[idx] = updated else current.add(updated)
            map + (classroom.id to current)
        }
        return Result.success(Unit)
    }

    override suspend fun leaveLiveSession(classId: String, uid: String): Result<Unit> {
        DemoAcademyStore.liveParticipantsByClass.update { map ->
            val filtered = map[classId].orEmpty().filterNot { it.uid == uid }
            map + (classId to filtered)
        }
        return Result.success(Unit)
    }

    override suspend fun setParticipantMicMuted(
        classId: String,
        participantUid: String,
        muted: Boolean,
        lowerHand: Boolean
    ): Result<Unit> {
        DemoAcademyStore.liveParticipantsByClass.update { map ->
            val updated = map[classId].orEmpty().map { p ->
                if (p.uid == participantUid) {
                    p.copy(
                        micMuted = muted,
                        speaking = false,
                        handRaised = if (lowerHand) false else p.handRaised,
                        updatedAt = Timestamp.now()
                    )
                } else p
            }
            map + (classId to updated)
        }
        return Result.success(Unit)
    }

    override suspend fun muteAllLiveStudents(classroom: Classroom): Result<Unit> {
        DemoAcademyStore.liveParticipantsByClass.update { map ->
            val updated = map[classroom.id].orEmpty().map { p ->
                if (!p.hasStaffControl) {
                    p.copy(micMuted = true, speaking = false, updatedAt = Timestamp.now())
                } else p
            }
            map + (classroom.id to updated)
        }
        return Result.success(Unit)
    }

    override fun observePolls(classId: String, uid: String, email: String): Flow<List<LivePoll>> =
        DemoAcademyStore.pollsByClass.map { it[classId].orEmpty() }

    override suspend fun createPoll(
        classroom: Classroom,
        authorUid: String,
        question: String,
        options: List<String>
    ): Result<Unit> {
        val cleanQ = question.trim()
        val cleanOptions = options.map { it.trim() }.filter { it.isNotEmpty() }.take(4)
        if (cleanQ.length < 2 || cleanOptions.size < 2) {
            return Result.failure(IllegalArgumentException("Enter a poll question and at least 2 options."))
        }
        val poll = LivePoll(
            id = "poll_${UUID.randomUUID().toString().take(8)}",
            question = cleanQ,
            options = cleanOptions,
            optionCounts = List(cleanOptions.size) { 0L },
            votedUids = emptyList(),
            active = true,
            authorId = authorUid,
            classOwnerId = classroom.ownerId,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        DemoAcademyStore.pollsByClass.update { map ->
            map + (classroom.id to (listOf(poll) + map[classroom.id].orEmpty()))
        }
        return Result.success(Unit)
    }

    override suspend fun votePoll(
        classId: String,
        poll: LivePoll,
        voterUid: String,
        optionIndex: Int
    ): Result<Unit> {
        if (!poll.active) return Result.failure(IllegalStateException("Poll is closed."))
        if (voterUid in poll.votedUids) return Result.failure(IllegalStateException("You have already voted."))
        if (optionIndex !in poll.options.indices) return Result.failure(IllegalArgumentException("Invalid option."))
        DemoAcademyStore.pollsByClass.update { map ->
            val updated = map[classId].orEmpty().map { p ->
                if (p.id == poll.id && voterUid !in p.votedUids) {
                    val counts = p.optionCounts.toMutableList()
                    counts[optionIndex] = counts[optionIndex] + 1L
                    p.copy(
                        optionCounts = counts,
                        votedUids = p.votedUids + voterUid,
                        updatedAt = Timestamp.now()
                    )
                } else p
            }
            map + (classId to updated)
        }
        return Result.success(Unit)
    }

    override suspend fun closePoll(classId: String, pollId: String): Result<Unit> {
        DemoAcademyStore.pollsByClass.update { map ->
            val updated = map[classId].orEmpty().map { p ->
                if (p.id == pollId) p.copy(active = false, updatedAt = Timestamp.now()) else p
            }
            map + (classId to updated)
        }
        return Result.success(Unit)
    }

    override suspend fun toggleClassLocked(classId: String, locked: Boolean): Result<Unit> {
        DemoAcademyStore.classrooms.update { list ->
            list.map { if (it.id == classId) it.copy(classLocked = locked, updatedAt = Timestamp.now()) else it }
        }
        return Result.success(Unit)
    }

    override suspend fun toggleWhiteboardLocked(classId: String, locked: Boolean): Result<Unit> {
        DemoAcademyStore.classrooms.update { list ->
            list.map { if (it.id == classId) it.copy(whiteboardLocked = locked, updatedAt = Timestamp.now()) else it }
        }
        return Result.success(Unit)
    }

    override suspend fun toggleStudentScreenShareAllowed(classId: String, allowed: Boolean): Result<Unit> {
        DemoAcademyStore.classrooms.update { list ->
            list.map { if (it.id == classId) it.copy(screenShareAllowedForStudents = allowed, updatedAt = Timestamp.now()) else it }
        }
        return Result.success(Unit)
    }

    override suspend fun toggleScreenShareProctorRequired(classId: String, required: Boolean): Result<Unit> {
        DemoAcademyStore.classrooms.update { list ->
            list.map { if (it.id == classId) it.copy(screenShareProctorRequired = required, updatedAt = Timestamp.now()) else it }
        }
        return Result.success(Unit)
    }

    override suspend fun toggleForceStudentCameras(classId: String, forced: Boolean): Result<Unit> {
        DemoAcademyStore.classrooms.update { list ->
            list.map { if (it.id == classId) it.copy(forceStudentCamerasOn = forced, updatedAt = Timestamp.now()) else it }
        }
        return Result.success(Unit)
    }

    override suspend fun setStudentCameraForced(classroom: Classroom, studentUid: String, forced: Boolean): Result<Unit> {
        DemoAcademyStore.classrooms.update { list ->
            list.map { c ->
                if (c.id == classroom.id) {
                    val next = if (forced) (c.forceCameraStudentUids + studentUid).distinct() else c.forceCameraStudentUids.filterNot { it == studentUid }
                    c.copy(forceCameraStudentUids = next, updatedAt = Timestamp.now())
                } else c
            }
        }
        return Result.success(Unit)
    }

    override suspend fun toggleStudentChatMuted(classroom: Classroom, studentUid: String, muted: Boolean): Result<Unit> {
        DemoAcademyStore.classrooms.update { list ->
            list.map { c ->
                if (c.id == classroom.id) {
                    val next = if (muted) (c.mutedChatStudentUids + studentUid).distinct() else c.mutedChatStudentUids.filterNot { it == studentUid }
                    c.copy(mutedChatStudentUids = next, updatedAt = Timestamp.now())
                } else c
            }
        }
        return Result.success(Unit)
    }

    override suspend fun kickLiveParticipant(classroom: Classroom, participantUid: String, kicked: Boolean): Result<Unit> {
        DemoAcademyStore.classrooms.update { list ->
            list.map { c ->
                if (c.id == classroom.id) {
                    val next = if (kicked) (c.kickedLiveUids + participantUid).distinct() else c.kickedLiveUids.filterNot { it == participantUid }
                    c.copy(kickedLiveUids = next, updatedAt = Timestamp.now())
                } else c
            }
        }
        if (kicked) {
            DemoAcademyStore.liveParticipantsByClass.update { map ->
                map + (classroom.id to map[classroom.id].orEmpty().filterNot { it.uid == participantUid })
            }
        }
        return Result.success(Unit)
    }

    override suspend fun toggleReactionsLocked(classId: String, locked: Boolean): Result<Unit> {
        DemoAcademyStore.classrooms.update { list ->
            list.map { if (it.id == classId) it.copy(reactionsLocked = locked, updatedAt = Timestamp.now()) else it }
        }
        return Result.success(Unit)
    }

    override suspend fun toggleAutoMuteOnJoin(classId: String, autoMute: Boolean): Result<Unit> {
        DemoAcademyStore.classrooms.update { list ->
            list.map { if (it.id == classId) it.copy(autoMuteOnJoin = autoMute, updatedAt = Timestamp.now()) else it }
        }
        return Result.success(Unit)
    }

    override suspend fun updateBaCourseLink(
        classId: String,
        title: String,
        division: CourseDivision,
        ownerId: String,
        staffUids: List<String>,
        baCourseCode: String
    ): Result<Unit> {
        val cleanCode = baCourseCode.trim().uppercase()
        DemoAcademyStore.classrooms.update { list ->
            list.map {
                if (it.id == classId) {
                    it.copy(
                        division = division.code,
                        baCourseCode = cleanCode,
                        updatedAt = Timestamp.now()
                    )
                } else it
            }
        }
        return Result.success(Unit)
    }

    override suspend fun joinClassroomByBaCode(
        profile: UserProfile,
        classIdOrCode: String,
        baCourseCode: String
    ): Result<String> {
        val cleanCode = classIdOrCode.trim()
        val cleanBa = baCourseCode.trim()
        val match = DemoAcademyStore.classrooms.value.firstOrNull { c ->
            (cleanCode.isNotBlank() && c.id.equals(cleanCode, ignoreCase = true)) ||
                (cleanBa.isNotBlank() && c.baCourseCode.equals(cleanBa, ignoreCase = true))
        } ?: return Result.failure(
            IllegalArgumentException("No classroom matched '${cleanBa.ifBlank { cleanCode }}'. Ask your teacher for the BA CW/HW Code or Class Code.")
        )
        if (match.classLocked && !profile.hasStaffControl) {
            return Result.failure(IllegalStateException("This classroom is currently locked by the instructor."))
        }
        DemoAcademyStore.classrooms.update { list ->
            list.map { c ->
                if (c.id == match.id && !profile.hasStaffControl) {
                    c.copy(
                        studentUids = (c.studentUids + profile.uid).distinct(),
                        enrolledEmails = (c.enrolledEmails + profile.email.lowercase()).distinct(),
                        updatedAt = Timestamp.now()
                    )
                } else c
            }
        }
        return Result.success(match.id)
    }

    override suspend fun setSpotlightParticipant(classId: String, uid: String): Result<Unit> {
        DemoAcademyStore.classrooms.update { list ->
            list.map { if (it.id == classId) it.copy(spotlightUid = uid, updatedAt = Timestamp.now()) else it }
        }
        return Result.success(Unit)
    }

    override suspend fun setLessonTimer(classId: String, endTimeMs: Long): Result<Unit> {
        DemoAcademyStore.classrooms.update { list ->
            list.map { if (it.id == classId) it.copy(lessonTimerEndMs = endTimeMs.coerceAtLeast(0L), updatedAt = Timestamp.now()) else it }
        }
        return Result.success(Unit)
    }

    override suspend fun setScreenShareState(
        classroom: Classroom,
        active: Boolean,
        presenterUid: String,
        presenterName: String,
        mode: String,
        title: String,
        body: String
    ): Result<Unit> {
        DemoAcademyStore.classrooms.update { list ->
            list.map {
                if (it.id == classroom.id) {
                    it.copy(
                        screenShareActive = active,
                        screenSharePresenterUid = if (active) presenterUid else "",
                        screenSharePresenterName = if (active) presenterName else "",
                        screenShareMode = if (active) mode else "",
                        screenShareTitle = if (active) title else "",
                        screenShareBody = if (active) body else "",
                        updatedAt = Timestamp.now()
                    )
                } else it
            }
        }
        return Result.success(Unit)
    }

    override suspend fun lowerAllHands(classroom: Classroom): Result<Unit> {
        DemoAcademyStore.liveParticipantsByClass.update { map ->
            val updated = map[classroom.id].orEmpty().map { p ->
                if (p.handRaised) p.copy(handRaised = false, updatedAt = Timestamp.now()) else p
            }
            map + (classroom.id to updated)
        }
        return Result.success(Unit)
    }

    override fun observeAttendance(classId: String, uid: String, email: String): Flow<List<AttendanceRecord>> =
        DemoAcademyStore.attendanceByClass.map { map ->
            map[classId].orEmpty().sortedBy { it.studentName.lowercase() }
        }

    override suspend fun markAttendance(
        classroom: Classroom,
        studentEmail: String,
        studentName: String,
        studentUid: String,
        status: AttendanceStatus,
        markedByUid: String
    ): Result<Unit> {
        val cleanEmail = studentEmail.trim().lowercase()
        val todayLabel = SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date())
        val id = "att_${cleanEmail.hashCode()}_${todayLabel.hashCode()}"
        val cleanName = studentName.trim().ifBlank { cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() } }
        DemoAcademyStore.attendanceByClass.update { map ->
            val list = map[classroom.id].orEmpty().toMutableList()
            val idx = list.indexOfFirst {
                it.studentEmail.equals(cleanEmail, ignoreCase = true) &&
                    (it.dateLabel == todayLabel || it.dateLabel.equals("Today", ignoreCase = true))
            }
            val existing = if (idx >= 0) list[idx] else null
            val next = AttendanceRecord(
                id = existing?.id ?: id,
                studentEmail = cleanEmail,
                studentName = cleanName,
                studentUid = studentUid.ifBlank { existing?.studentUid.orEmpty() },
                dateLabel = todayLabel,
                status = status.name,
                markedByUid = markedByUid,
                classOwnerId = classroom.ownerId,
                createdAt = existing?.createdAt ?: Timestamp.now(),
                updatedAt = Timestamp.now()
            )
            if (idx >= 0) list[idx] = next else list.add(next)
            map + (classroom.id to list)
        }
        return Result.success(Unit)
    }

    override suspend fun markAllEnrolledPresent(classroom: Classroom, markedByUid: String): Result<Unit> {
        for (email in classroom.enrolledEmails) {
            markAttendance(
                classroom = classroom,
                studentEmail = email,
                studentName = email.substringBefore("@").replaceFirstChar { it.uppercase() },
                studentUid = "",
                status = AttendanceStatus.PRESENT,
                markedByUid = markedByUid
            )
        }
        return Result.success(Unit)
    }

    override fun observeBucksTransactions(uid: String): Flow<List<BayaanBucksTx>> =
        DemoAcademyStore.bucksTransactions.map { list ->
            list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    override suspend fun awardBayaanBucks(
        classroom: Classroom,
        staffProfile: UserProfile,
        toUid: String,
        toName: String,
        toEmail: String,
        amount: Long,
        reason: String
    ): Result<Unit> {
        val safeAmount = amount.coerceIn(1L, 1000L)
        val tx = BayaanBucksTx(
            id = "tx_${UUID.randomUUID().toString().take(8)}",
            txType = BucksTxType.AWARD.name,
            amount = safeAmount,
            fromUid = staffProfile.uid,
            fromName = staffProfile.name,
            fromEmail = staffProfile.email,
            toUid = toUid.ifBlank { "email_${toEmail.lowercase().hashCode()}" },
            toName = toName.ifBlank { toEmail.substringBefore("@") },
            toEmail = toEmail.lowercase(),
            reason = reason.ifBlank { "Class Excellence" },
            classId = classroom.id,
            classOwnerId = classroom.ownerId,
            staffUids = classroom.staffUids,
            memberUids = (classroom.allMemberUids() + toUid).distinct(),
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        DemoAcademyStore.bucksTransactions.update { listOf(tx) + it }
        return Result.success(Unit)
    }

    override suspend fun donateBayaanBucks(
        classroom: Classroom,
        fromProfile: UserProfile,
        toUid: String,
        toName: String,
        toEmail: String,
        amount: Long,
        reason: String
    ): Result<Unit> {
        val safeAmount = amount.coerceIn(1L, 500L)
        if (toUid == fromProfile.uid || toEmail.equals(fromProfile.email, true)) {
            return Result.failure(IllegalArgumentException("You cannot donate Bayaan Bucks to yourself."))
        }
        val tx = BayaanBucksTx(
            id = "tx_${UUID.randomUUID().toString().take(8)}",
            txType = BucksTxType.DONATE.name,
            amount = safeAmount,
            fromUid = fromProfile.uid,
            fromName = fromProfile.name,
            fromEmail = fromProfile.email,
            toUid = toUid.ifBlank { "email_${toEmail.lowercase().hashCode()}" },
            toName = toName.ifBlank { toEmail.substringBefore("@") },
            toEmail = toEmail.lowercase(),
            reason = reason.ifBlank { "Peer Kindness Gift" },
            classId = classroom.id,
            classOwnerId = classroom.ownerId,
            staffUids = classroom.staffUids,
            memberUids = (classroom.allMemberUids() + toUid).distinct(),
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        DemoAcademyStore.bucksTransactions.update { listOf(tx) + it }
        return Result.success(Unit)
    }

    override suspend fun redeemBayaanBucksReward(
        classroom: Classroom,
        studentProfile: UserProfile,
        rewardTitle: String,
        cost: Long
    ): Result<Unit> {
        val tx = BayaanBucksTx(
            id = "tx_${UUID.randomUUID().toString().take(8)}",
            txType = BucksTxType.REDEEM.name,
            amount = cost.coerceIn(1L, 1000L),
            fromUid = studentProfile.uid,
            fromName = studentProfile.name,
            fromEmail = studentProfile.email,
            toUid = "BAYAAN_STORE",
            toName = "Bayaan Rewards Shop",
            toEmail = "rewards@bayaan.academy",
            reason = "Redeemed: $rewardTitle",
            classId = classroom.id,
            classOwnerId = classroom.ownerId,
            staffUids = classroom.staffUids,
            memberUids = classroom.allMemberUids(),
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        DemoAcademyStore.bucksTransactions.update { listOf(tx) + it }
        return Result.success(Unit)
    }
}
