package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.bacwhw.BaCwHwClient
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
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
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class FirebaseAcademyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : AcademyRepository {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun sanitizeId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "id_${UUID.randomUUID().toString().take(8)}" }

    private fun <T> Flow<T>.logAndRethrow(uid: String, operation: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, operation, path)
            }
            throw error
        }

    override fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        val activeUid = requireUserId()
        check(activeUid == uid)
        val path = "users/$uid"
        db.collection("users").document(uid)
            .snapshots()
            .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrow(uid, OperationType.GET, path)
            .collect { emit(it) }
    }

    override suspend fun saveUserProfile(
        uid: String,
        name: String,
        email: String,
        role: UserRole,
        institutionName: String,
        dailyProgressEnabled: Boolean,
        linkedStudentEmail: String
    ): Result<UserProfile> {
        val path = "users/$uid"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val cleanName = name.trim().take(80).ifBlank { "Bayaan Member" }
            val cleanEmail = email.trim().lowercase().take(150).ifBlank { "member@bayaan.edu" }
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mapOf(
                    "name" to cleanName,
                    "institutionName" to institutionName.trim().take(120),
                    "dailyProgressEnabled" to dailyProgressEnabled,
                    "linkedStudentEmail" to linkedStudentEmail.trim().lowercase().take(150),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "uid" to uid,
                    "name" to cleanName,
                    "email" to cleanEmail,
                    "role" to role.name,
                    "institutionName" to institutionName.trim().take(120),
                    "dailyProgressEnabled" to dailyProgressEnabled,
                    "linkedStudentEmail" to linkedStudentEmail.trim().lowercase().take(150),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            val saved = docRef.get().await()
                .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserProfile(
                    id = uid,
                    uid = uid,
                    name = cleanName,
                    email = cleanEmail,
                    role = role.name,
                    institutionName = institutionName.trim(),
                    dailyProgressEnabled = dailyProgressEnabled,
                    linkedStudentEmail = linkedStudentEmail.trim().lowercase()
                )
            Result.success(saved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun seedDefaultSchoolIfNeeded(profile: UserProfile): Result<Unit> {
        // Real Google accounts never receive demo courses or channels automatically.
        // Staff create their own ES/MS/HS courses (or import starter packs intentionally),
        // and Students/Parents see courses once enrolled or approved.
        return Result.success(Unit)
    }

    override fun observeClassroomsForUser(profile: UserProfile): Flow<List<Classroom>> = flow {
        val uid = requireUserId()
        val emailLower = profile.email.trim().lowercase()
        val role = profile.parsedRole
        val baseFlow: Flow<List<Classroom>> = if (profile.isAcademyOwner()) {
            db.collection("classrooms")
                .snapshots()
                .map { it.toObjects(Classroom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        } else when (role) {
            UserRole.ADMIN, UserRole.TEACHER -> {
                db.collection("classrooms")
                    .whereArrayContains("staffUids", uid)
                    .snapshots()
                    .map { it.toObjects(Classroom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            }
            UserRole.STUDENT, UserRole.CLASS_ASSISTANT -> {
                val byUid = db.collection("classrooms")
                    .whereArrayContains("studentUids", uid)
                    .snapshots()
                    .map { it.toObjects(Classroom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                if (emailLower.isNotBlank()) {
                    val byEmail = db.collection("classrooms")
                        .whereArrayContains("enrolledEmails", emailLower)
                        .snapshots()
                        .map { it.toObjects(Classroom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                    combine(byUid, byEmail) { a, b ->
                        (a + b).distinctBy { it.id }
                    }
                } else {
                    byUid
                }
            }
            UserRole.PARENT -> {
                db.collection("classrooms")
                    .whereArrayContains("approvedParentUids", uid)
                    .snapshots()
                    .map { it.toObjects(Classroom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            }
        }

        baseFlow
            .map { list ->
                if (role.isStudentOrAssistant) {
                    list.forEach { classroom ->
                        if (uid !in classroom.studentUids && emailLower in classroom.enrolledEmails) {
                            claimStudentUidSilently(classroom, uid)
                        }
                    }
                }
                list.sortedWith(
                    compareBy<Classroom> { it.parsedChannelType.ordinal }
                        .thenBy { it.title }
                )
            }
            .logAndRethrow(uid, OperationType.LIST, "classrooms")
            .collect { emit(it) }
    }

    private suspend fun claimStudentUidSilently(classroom: Classroom, uid: String) {
        try {
            val updatedStudents = (classroom.studentUids + uid).distinct()
            db.collection("classrooms").document(classroom.id).update(
                mapOf(
                    "studentUids" to updatedStudents,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "classrooms/${classroom.id}")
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
        val uid = ownerProfile.uid
        val classId = sanitizeId("${title.lowercase().replace(" ", "_")}_${UUID.randomUUID().toString().take(6)}")
        val path = "classrooms/$classId"
        return try {
            requireUserId()
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.length >= 2) { "Class title must be at least 2 characters." }
            val cleanDesc = description.trim().take(240)
            val resolvedCode = if (baCourseCode.isNotBlank()) {
                baCourseCode.trim().uppercase().take(64)
            } else if (channelType == ChannelType.CLASS) {
                BaCwHwClient.generateCourseCode(division, cleanTitle)
            } else ""

            val batch = db.batch()
            val classRef = db.collection("classrooms").document(classId)
            batch.set(
                classRef,
                mapOf(
                    "title" to cleanTitle,
                    "description" to cleanDesc,
                    "channelType" to channelType.name,
                    "ownerId" to uid,
                    "staffUids" to listOf(uid),
                    "studentUids" to emptyList<String>(),
                    "enrolledEmails" to emptyList<String>(),
                    "approvedParentUids" to emptyList<String>(),
                    "muteStudentChat" to false,
                    "proctorModeActive" to false,
                    "dailyProgressEnabled" to dailyProgressEnabled,
                    "division" to division.code,
                    "baCourseCode" to resolvedCode,
                    "forceStudentCamerasOn" to false,
                    "forceCameraStudentUids" to emptyList<String>(),
                    "mutedChatStudentUids" to emptyList<String>(),
                    "kickedLiveUids" to emptyList<String>(),
                    "reactionsLocked" to false,
                    "autoMuteOnJoin" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("class_codes").document(classId),
                mapOf(
                    "title" to cleanTitle,
                    "classOwnerId" to uid,
                    "staffUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (resolvedCode.isNotBlank()) {
                val safeBaCode = sanitizeId(resolvedCode)
                batch.set(
                    db.collection("ba_courses").document(safeBaCode),
                    mapOf(
                        "classId" to classId,
                        "title" to cleanTitle,
                        "division" to division.code,
                        "classOwnerId" to uid,
                        "staffUids" to listOf(uid),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(classId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun createMultipleCourses(
        ownerProfile: UserProfile,
        courses: List<Triple<String, String, CourseDivision>>,
        studentEmails: List<String>,
        dailyProgressEnabled: Boolean
    ): Result<List<String>> {
        val uid = ownerProfile.uid
        val path = "classrooms"
        return try {
            requireUserId()
            val cleanedCourses = courses.mapNotNull { (title, desc, div) ->
                val t = title.trim().take(80)
                if (t.length >= 2) Triple(t, desc.trim().take(240), div) else null
            }.take(10)
            require(cleanedCourses.isNotEmpty()) { "Enter at least one course title (2+ characters)." }
            val validEmails = studentEmails
                .map { it.trim().lowercase() }
                .filter { it.contains("@") && it.length in 3..150 }
                .distinct()
                .take(100)

            val batch = db.batch()
            val createdIds = mutableListOf<String>()
            for ((cleanTitle, cleanDesc, division) in cleanedCourses) {
                val classId = sanitizeId("${cleanTitle.lowercase().replace(" ", "_")}_${UUID.randomUUID().toString().take(6)}")
                val baCode = BaCwHwClient.generateCourseCode(division, cleanTitle)
                createdIds.add(classId)
                val classRef = db.collection("classrooms").document(classId)
                batch.set(
                    classRef,
                    mapOf(
                        "title" to cleanTitle,
                        "description" to cleanDesc,
                        "channelType" to ChannelType.CLASS.name,
                        "ownerId" to uid,
                        "staffUids" to listOf(uid),
                        "studentUids" to emptyList<String>(),
                        "enrolledEmails" to validEmails,
                        "approvedParentUids" to emptyList<String>(),
                        "muteStudentChat" to false,
                        "proctorModeActive" to false,
                        "dailyProgressEnabled" to dailyProgressEnabled,
                        "division" to division.code,
                        "baCourseCode" to baCode,
                        "forceStudentCamerasOn" to false,
                        "forceCameraStudentUids" to emptyList<String>(),
                        "mutedChatStudentUids" to emptyList<String>(),
                        "kickedLiveUids" to emptyList<String>(),
                        "reactionsLocked" to false,
                        "autoMuteOnJoin" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    db.collection("class_codes").document(classId),
                    mapOf(
                        "title" to cleanTitle,
                        "classOwnerId" to uid,
                        "staffUids" to listOf(uid),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val safeBaCode = sanitizeId(baCode)
                batch.set(
                    db.collection("ba_courses").document(safeBaCode),
                    mapOf(
                        "classId" to classId,
                        "title" to cleanTitle,
                        "division" to division.code,
                        "classOwnerId" to uid,
                        "staffUids" to listOf(uid),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(createdIds)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun toggleMuteStudentChat(classId: String, muted: Boolean): Result<Unit> =
        updateClassroomField(classId, "muteStudentChat", muted)

    override suspend fun toggleProctorMode(classId: String, active: Boolean): Result<Unit> =
        updateClassroomField(classId, "proctorModeActive", active)

    private suspend fun updateClassroomField(classId: String, field: String, value: Any): Result<Unit> {
        val path = "classrooms/$classId"
        return try {
            requireUserId()
            db.collection("classrooms").document(classId).update(
                mapOf(
                    field to value,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun enrollStudentEmail(classroom: Classroom, studentEmail: String): Result<Unit> =
        enrollStudentEmails(classroom, listOf(studentEmail)).map { Unit }

    override suspend fun enrollStudentEmails(classroom: Classroom, studentEmails: List<String>): Result<Int> {
        val path = "classrooms/${classroom.id}"
        return try {
            requireUserId()
            val cleaned = studentEmails
                .map { it.trim().lowercase() }
                .filter { it.contains("@") && it.length in 3..150 }
                .distinct()
            require(cleaned.isNotEmpty()) { "Enter at least one valid student email address." }
            val updatedEmails = (classroom.enrolledEmails + cleaned).distinct().take(100)
            db.collection("classrooms").document(classroom.id).update(
                mapOf(
                    "enrolledEmails" to updatedEmails,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            syncSubcollectionMembership(classroom.id, classroom.allMemberUids(), updatedEmails)
            Result.success(cleaned.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun syncSubcollectionMembership(
        classId: String,
        memberUids: List<String>,
        enrolledEmails: List<String>
    ) {
        val subcollections = listOf("messages", "classwork", "progress", "assessments", "live_participants", "polls", "attendance")
        val classRef = db.collection("classrooms").document(classId)
        for (sub in subcollections) {
            try {
                val docs = classRef.collection(sub).get().await()
                if (!docs.isEmpty) {
                    val batch = db.batch()
                    for (doc in docs.documents) {
                        batch.update(
                            doc.reference,
                            mapOf(
                                "memberUids" to memberUids.take(200),
                                "enrolledEmails" to enrolledEmails.take(100),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    batch.commit().await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.UPDATE, "classrooms/$classId/$sub")
            }
        }
    }

    private fun <T> observeClassSubcollection(
        classId: String,
        subcollection: String,
        uid: String,
        email: String,
        mapper: (DocumentSnapshot) -> T?
    ): Flow<List<T>> = flow {
        requireUserId()
        val path = "classrooms/$classId/$subcollection"
        val col = db.collection("classrooms").document(classId).collection(subcollection)
        col.snapshots()
            .map { snap -> snap.documents.mapNotNull(mapper) }
            .logAndRethrow(uid, OperationType.LIST, path)
            .collect { emit(it) }
    }

    override fun observeMessages(classId: String, uid: String, email: String): Flow<List<ChatMessage>> =
        observeClassSubcollection(classId, "messages", uid, email) {
            it.toObject(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }.map { list ->
            list.distinctBy { it.id }
                .sortedBy { it.createdAt ?: Timestamp(0, 0) }
        }

    override suspend fun sendMessage(
        classroom: Classroom,
        senderProfile: UserProfile,
        text: String,
        audioDurationSec: Long?,
        audioLocalPath: String?
    ): Result<Unit> {
        val path = "classrooms/${classroom.id}/messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(1000)
            require(cleanText.isNotEmpty()) { "Message cannot be empty." }
            val docRef = db.collection("classrooms").document(classroom.id)
                .collection("messages").document()
            val payload = mutableMapOf<String, Any>(
                "senderId" to uid,
                "senderName" to senderProfile.name.trim().take(80).ifBlank { "Member" },
                "senderRole" to senderProfile.parsedRole.name,
                "text" to cleanText,
                "pinned" to false,
                "classOwnerId" to classroom.ownerId,
                "memberUids" to (classroom.allMemberUids() + uid).distinct().take(200),
                "enrolledEmails" to classroom.enrolledEmails.take(100),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (audioDurationSec != null && audioDurationSec > 0L) {
                payload["audioDurationSec"] = audioDurationSec.coerceIn(1L, 300L)
            }
            if (!audioLocalPath.isNullOrBlank()) {
                payload["audioLocalPath"] = audioLocalPath.take(500)
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun togglePinMessage(
        classroom: Classroom,
        message: ChatMessage,
        pinned: Boolean
    ): Result<Unit> {
        val path = "classrooms/${classroom.id}/messages/${message.id}"
        return try {
            requireUserId()
            val batch = db.batch()
            val msgRef = db.collection("classrooms").document(classroom.id)
                .collection("messages").document(message.id)
            batch.update(
                msgRef,
                mapOf(
                    "pinned" to pinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val classRef = db.collection("classrooms").document(classroom.id)
            batch.update(
                classRef,
                mapOf(
                    "pinnedAnnouncementId" to if (pinned) message.id else "",
                    "pinnedAnnouncementText" to if (pinned) message.text.take(500) else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override fun observeClasswork(classId: String, uid: String, email: String): Flow<List<ClassworkItem>> =
        observeClassSubcollection(classId, "classwork", uid, email) {
            it.toObject(ClassworkItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }.map { list ->
            list.distinctBy { it.id }
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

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
        val path = "classrooms/${classroom.id}/classwork"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Title is required." }
            val docRef = db.collection("classrooms").document(classroom.id)
                .collection("classwork").document()
            val payload = mapOf(
                "title" to cleanTitle,
                "description" to description.trim().take(1000),
                "itemType" to itemType.name,
                "resourceCategory" to resourceCategory.trim().take(40).ifBlank { null },
                "resourceUrl" to resourceUrl.trim().take(500).ifBlank { null },
                "dueDateLabel" to dueDateLabel.trim().take(60).ifBlank { null },
                "lessonContent" to lessonContent.trim().take(3000).ifBlank { null },
                "maxPoints" to maxPoints.coerceIn(1L, 1000L),
                "externalSource" to externalSource.trim().take(60).ifBlank { null },
                "authorId" to uid,
                "authorName" to authorProfile.name.trim().take(80).ifBlank { "Teacher" },
                "classOwnerId" to classroom.ownerId,
                "memberUids" to classroom.allMemberUids().take(200),
                "enrolledEmails" to classroom.enrolledEmails.take(100),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override fun observeSubmissions(classId: String, uid: String, isStaff: Boolean): Flow<List<ClassworkSubmission>> = flow {
        requireUserId()
        val path = "classrooms/$classId/submissions"
        val col = db.collection("classrooms").document(classId).collection("submissions")
        val query = if (isStaff) {
            col.whereArrayContains("memberUids", uid)
        } else {
            col.whereEqualTo("studentUid", uid)
        }
        query.snapshots()
            .map { snap ->
                snap.toObjects(ClassworkSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(uid, OperationType.LIST, path)
            .collect { emit(it) }
    }

    override suspend fun submitClasswork(
        classroom: Classroom,
        studentProfile: UserProfile,
        item: ClassworkItem,
        responseText: String,
        attachmentUrl: String,
        completedOnly: Boolean
    ): Result<Unit> {
        val cleanText = responseText.trim().take(3000)
        val cleanUrl = attachmentUrl.trim().take(500)
        if (!completedOnly && cleanText.isEmpty() && cleanUrl.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter your written response or link before submitting."))
        }
        val uid = requireUserId()
        val subId = sanitizeId("${item.id}_$uid")
        val path = "classrooms/${classroom.id}/submissions/$subId"
        return try {
            val docRef = db.collection("classrooms").document(classroom.id)
                .collection("submissions").document(subId)
            val snap = docRef.get().await()
            val status = if (completedOnly) SubmissionStatus.COMPLETED.name else SubmissionStatus.SUBMITTED.name
            val resolvedText = if (completedOnly && cleanText.isEmpty()) "Lesson completed" else cleanText
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "responseText" to resolvedText,
                        "attachmentUrl" to cleanUrl,
                        "status" to status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val allowedReaders = (listOf(uid, classroom.ownerId) + classroom.staffUids + classroom.approvedParentUids)
                    .filter { it.isNotBlank() }
                    .distinct()
                    .take(200)
                docRef.set(
                    mapOf(
                        "classworkId" to item.id.take(128),
                        "classworkTitle" to item.title.trim().take(120).ifBlank { "Classwork" },
                        "studentUid" to uid,
                        "studentName" to studentProfile.name.trim().take(80).ifBlank { "Student" },
                        "studentEmail" to studentProfile.email.trim().lowercase().take(150).ifBlank { "student@bayaan.edu" },
                        "responseText" to resolvedText,
                        "attachmentUrl" to cleanUrl,
                        "status" to status,
                        "teacherFeedback" to "",
                        "classOwnerId" to classroom.ownerId,
                        "memberUids" to allowedReaders,
                        "enrolledEmails" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun gradeClassworkSubmission(
        classroom: Classroom,
        submissionId: String,
        gradeScore: Long,
        teacherFeedback: String
    ): Result<Unit> {
        val path = "classrooms/${classroom.id}/submissions/$submissionId"
        return try {
            requireUserId()
            db.collection("classrooms").document(classroom.id)
                .collection("submissions").document(submissionId)
                .update(
                    mapOf(
                        "gradeScore" to gradeScore.coerceIn(0L, 1000L),
                        "teacherFeedback" to teacherFeedback.trim().take(1000),
                        "status" to SubmissionStatus.GRADED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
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
        val cleanEmail = studentEmail.trim().lowercase().take(150).ifBlank { "student@bayaan.edu" }
        val resolvedUid = studentUid.trim().take(128).ifBlank { sanitizeId("email_$cleanEmail") }
        val subId = sanitizeId("${item.id}_$resolvedUid")
        val path = "classrooms/${classroom.id}/submissions/$subId"
        val cleanTag = gradeTag.trim().uppercase()
        val rawFeedback = teacherFeedback.trim()
            .replace(Regex("^\\[(LATE|MISSING|EXCUSED|EXEMPT)]\\s*"), "")
            .trim()
        val taggedFeedback = when (cleanTag) {
            "LATE", "MISSING", "EXCUSED" -> if (rawFeedback.isNotBlank()) "[$cleanTag] $rawFeedback" else "[$cleanTag]"
            else -> rawFeedback
        }.take(1000)
        val isExcused = cleanTag == "EXCUSED" || cleanTag == "EXEMPT"
        val resolvedScore = if (isExcused) null else (gradeScore ?: 0L).coerceIn(0L, 1000L)

        return try {
            requireUserId()
            val col = db.collection("classrooms").document(classroom.id).collection("submissions")
            val docRef = col.document(subId)
            val snap = docRef.get().await()
            val allowedMembers = (listOf(resolvedUid, classroom.ownerId) + classroom.staffUids + classroom.approvedParentUids)
                .filter { it.isNotBlank() }
                .distinct()
                .take(200)
            if (snap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "teacherFeedback" to taggedFeedback,
                    "status" to SubmissionStatus.GRADED.name,
                    "memberUids" to allowedMembers,
                    "enrolledEmails" to listOf(cleanEmail),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (resolvedScore != null) {
                    updates["gradeScore"] = resolvedScore
                } else {
                    updates["gradeScore"] = FieldValue.delete()
                }
                docRef.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "classworkId" to item.id.take(128),
                    "classworkTitle" to item.title.trim().take(120).ifBlank { "Classwork" },
                    "studentUid" to resolvedUid,
                    "studentName" to studentName.trim().take(80).ifBlank { "Student" },
                    "studentEmail" to cleanEmail,
                    "responseText" to if (cleanTag == "MISSING") "Unsubmitted assignment marked Missing by instructor." else "Graded directly by instructor.",
                    "attachmentUrl" to "",
                    "status" to SubmissionStatus.GRADED.name,
                    "teacherFeedback" to taggedFeedback,
                    "classOwnerId" to classroom.ownerId,
                    "memberUids" to allowedMembers,
                    "enrolledEmails" to listOf(cleanEmail),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (resolvedScore != null) {
                    payload["gradeScore"] = resolvedScore
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override fun observeDailyProgress(classId: String, uid: String, email: String): Flow<List<DailyProgressEntry>> =
        observeClassSubcollection(classId, "progress", uid, email) {
            it.toObject(DailyProgressEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }.map { list ->
            list.distinctBy { it.id }
                .sortedBy { it.studentName }
        }

    override suspend fun upsertDailyProgress(
        classroom: Classroom,
        staffUid: String,
        entry: DailyProgressEntry
    ): Result<Unit> {
        val docId = sanitizeId(entry.id.ifBlank { "${entry.studentEmail}_${entry.dateLabel}" })
        val path = "classrooms/${classroom.id}/progress/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("classrooms").document(classroom.id)
                .collection("progress").document(docId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "studentName" to entry.studentName.trim().take(80).ifBlank { entry.studentEmail },
                        "studentUid" to entry.studentUid.take(128),
                        "memorizationCompleted" to entry.memorizationCompleted,
                        "tajweedPracticed" to entry.tajweedPracticed,
                        "homeworkSubmitted" to entry.homeworkSubmitted,
                        "adabParticipation" to entry.adabParticipation,
                        "teacherNotes" to entry.teacherNotes.trim().take(500),
                        "updatedByUid" to uid,
                        "memberUids" to classroom.allMemberUids().take(200),
                        "enrolledEmails" to classroom.enrolledEmails.take(100),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "studentEmail" to entry.studentEmail.trim().lowercase().take(150),
                        "studentName" to entry.studentName.trim().take(80).ifBlank { entry.studentEmail },
                        "studentUid" to entry.studentUid.take(128),
                        "dateLabel" to entry.dateLabel.trim().take(40).ifBlank { "Today" },
                        "memorizationCompleted" to entry.memorizationCompleted,
                        "tajweedPracticed" to entry.tajweedPracticed,
                        "homeworkSubmitted" to entry.homeworkSubmitted,
                        "adabParticipation" to entry.adabParticipation,
                        "teacherNotes" to entry.teacherNotes.trim().take(500),
                        "updatedByUid" to uid,
                        "classOwnerId" to classroom.ownerId,
                        "memberUids" to classroom.allMemberUids().take(200),
                        "enrolledEmails" to classroom.enrolledEmails.take(100),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override fun observeAssessments(classId: String, uid: String, email: String): Flow<List<AssessmentQuiz>> =
        observeClassSubcollection(classId, "assessments", uid, email) {
            it.toObject(AssessmentQuiz::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }.map { list ->
            list.distinctBy { it.id }
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    override suspend fun createAssessment(
        classroom: Classroom,
        authorUid: String,
        title: String,
        description: String,
        proctorEnabled: Boolean,
        durationMinutes: Long,
        questions: List<QuizQuestion>
    ): Result<Unit> {
        val path = "classrooms/${classroom.id}/assessments"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Quiz title is required." }
            val docRef = db.collection("classrooms").document(classroom.id)
                .collection("assessments").document()
            val serializedQuestions = questions.take(20).map { q ->
                mapOf(
                    "prompt" to q.prompt.trim().take(300),
                    "options" to q.options.take(4).map { it.trim().take(150) },
                    "correctIndex" to q.correctIndex.coerceIn(0L, 3L)
                )
            }
            docRef.set(
                mapOf(
                    "title" to cleanTitle,
                    "description" to description.trim().take(500),
                    "proctorEnabled" to proctorEnabled,
                    "durationMinutes" to durationMinutes.coerceIn(1L, 240L),
                    "questions" to serializedQuestions,
                    "authorId" to uid,
                    "classOwnerId" to classroom.ownerId,
                    "memberUids" to classroom.allMemberUids().take(200),
                    "enrolledEmails" to classroom.enrolledEmails.take(100),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override fun observeProctorSessions(
        classId: String,
        isStaff: Boolean,
        uid: String
    ): Flow<List<ProctorSession>> = flow {
        requireUserId()
        val path = "classrooms/$classId/proctor_sessions"
        val col = db.collection("classrooms").document(classId).collection("proctor_sessions")
        val query = if (isStaff) {
            col.whereArrayContains("staffUids", uid)
        } else {
            col.whereEqualTo("studentUid", uid)
        }
        query.snapshots()
            .map { snap ->
                snap.toObjects(ProctorSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(uid, OperationType.LIST, path)
            .collect { emit(it) }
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
        val uid = studentProfile.uid
        val path = "classrooms/${classroom.id}/proctor_sessions/$uid"
        return try {
            requireUserId()
            val docRef = db.collection("classrooms").document(classroom.id)
                .collection("proctor_sessions").document(uid)
            val existing = docRef.get().await()
            val boundedEvents = recentEvents.takeLast(30)
            if (existing.exists()) {
                val alreadyLocked = existing.getBoolean("testLocked") == true
                if (alreadyLocked) {
                    return Result.failure(IllegalStateException("Assessment is locked by your teacher."))
                }
                val updates = mutableMapOf<String, Any>(
                    "assessmentId" to assessment.id,
                    "assessmentTitle" to assessment.title.take(120),
                    "status" to status.name,
                    "tabSwitchCount" to tabSwitchCount.coerceIn(0L, 1000L),
                    "focusLossCount" to focusLossCount.coerceIn(0L, 1000L),
                    "copyPasteCount" to copyPasteCount.coerceIn(0L, 1000L),
                    "screenShareProctored" to screenShareProctored,
                    "screenShareViolationCount" to screenShareViolationCount.coerceIn(0L, 1000L),
                    "recentEvents" to boundedEvents,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (submittedScore != null) {
                    updates["submittedScore"] = submittedScore.coerceIn(0L, 100L)
                }
                docRef.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "studentUid" to uid,
                    "studentName" to studentProfile.name.trim().take(80).ifBlank { "Student" },
                    "studentEmail" to studentProfile.email.trim().lowercase().take(150).ifBlank { "student@bayaan.edu" },
                    "assessmentId" to assessment.id,
                    "assessmentTitle" to assessment.title.take(120),
                    "status" to status.name,
                    "tabSwitchCount" to tabSwitchCount.coerceIn(0L, 1000L),
                    "focusLossCount" to focusLossCount.coerceIn(0L, 1000L),
                    "copyPasteCount" to copyPasteCount.coerceIn(0L, 1000L),
                    "screenShareProctored" to screenShareProctored,
                    "screenShareViolationCount" to screenShareViolationCount.coerceIn(0L, 1000L),
                    "warningMessage" to "",
                    "testLocked" to false,
                    "recentEvents" to boundedEvents,
                    "classOwnerId" to classroom.ownerId,
                    "staffUids" to classroom.staffUids.take(20),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (submittedScore != null) {
                    payload["submittedScore"] = submittedScore.coerceIn(0L, 100L)
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun sendProctorWarning(
        classId: String,
        studentUid: String,
        warningMessage: String
    ): Result<Unit> {
        val path = "classrooms/$classId/proctor_sessions/$studentUid"
        return try {
            requireUserId()
            db.collection("classrooms").document(classId)
                .collection("proctor_sessions").document(studentUid)
                .update(
                    mapOf(
                        "status" to ProctorStatus.FLAGGED.name,
                        "warningMessage" to warningMessage.trim().take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun setProctorTestLocked(
        classId: String,
        studentUid: String,
        locked: Boolean
    ): Result<Unit> {
        val path = "classrooms/$classId/proctor_sessions/$studentUid"
        return try {
            requireUserId()
            db.collection("classrooms").document(classId)
                .collection("proctor_sessions").document(studentUid)
                .update(
                    mapOf(
                        "status" to if (locked) ProctorStatus.LOCKED.name else ProctorStatus.ACTIVE.name,
                        "testLocked" to locked,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override fun observeParentLinkRequests(uid: String, isStaff: Boolean): Flow<List<ParentLinkRequest>> = flow {
        requireUserId()
        val path = "parent_link_requests"
        val query = if (isStaff) {
            db.collection(path).whereArrayContains("staffUids", uid)
        } else {
            db.collection(path).whereEqualTo("parentUid", uid)
        }
        query.snapshots()
            .map { snap ->
                snap.toObjects(ParentLinkRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(uid, OperationType.LIST, path)
            .collect { emit(it) }
    }

    override suspend fun createParentLinkRequest(
        parentProfile: UserProfile,
        studentIdentifier: String,
        classCodeOrId: String
    ): Result<Unit> {
        val path = "parent_link_requests"
        return try {
            val uid = requireUserId()
            val cleanCode = sanitizeId(classCodeOrId.trim())
            val cleanStudent = studentIdentifier.trim().take(150)
            require(cleanStudent.isNotEmpty()) { "Student email or username is required." }
            val codeSnap = db.collection("class_codes").document(cleanCode).get().await()
            if (!codeSnap.exists()) {
                return Result.failure(IllegalArgumentException("No class found for Class Code '$cleanCode'. Ask the teacher for the exact Class Code shown in Roster."))
            }
            val classTitle = codeSnap.getString("title") ?: "Classroom"
            val classOwnerId = codeSnap.getString("classOwnerId") ?: ""
            val staffUids = (codeSnap.get("staffUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()

            val docRef = db.collection(path).document()
            docRef.set(
                mapOf(
                    "parentUid" to uid,
                    "parentName" to parentProfile.name.trim().take(80).ifBlank { "Parent" },
                    "parentEmail" to parentProfile.email.trim().lowercase().take(150).ifBlank { "parent@bayaan.edu" },
                    "studentIdentifier" to cleanStudent,
                    "classId" to cleanCode,
                    "classTitle" to classTitle.take(80),
                    "classOwnerId" to classOwnerId,
                    "staffUids" to staffUids.take(20),
                    "status" to LinkRequestStatus.PENDING.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun resolveParentLinkRequest(
        request: ParentLinkRequest,
        approved: Boolean
    ): Result<Unit> {
        val path = "parent_link_requests/${request.id}"
        return try {
            requireUserId()
            val status = if (approved) LinkRequestStatus.APPROVED else LinkRequestStatus.REJECTED
            db.collection("parent_link_requests").document(request.id).update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (approved) {
                val classRef = db.collection("classrooms").document(request.classId)
                val snap = classRef.get().await()
                val classroom = snap.toObject(Classroom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (classroom != null) {
                    val updatedParents = (classroom.approvedParentUids + request.parentUid).distinct().take(100)
                    classRef.update(
                        mapOf(
                            "approvedParentUids" to updatedParents,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    val allMembers = (classroom.allMemberUids() + request.parentUid).distinct()
                    syncSubcollectionMembership(classroom.id, allMembers, classroom.enrolledEmails)
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun setLiveSessionActive(
        classroom: Classroom,
        active: Boolean,
        hostName: String
    ): Result<Unit> {
        val path = "classrooms/${classroom.id}"
        return try {
            requireUserId()
            db.collection("classrooms").document(classroom.id).update(
                mapOf(
                    "liveSessionActive" to active,
                    "liveHostName" to if (active) hostName.trim().take(80) else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override fun observeLiveParticipants(classId: String, uid: String, email: String): Flow<List<LiveParticipant>> =
        observeClassSubcollection(classId, "live_participants", uid, email) {
            it.toObject(LiveParticipant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }.map { list ->
            list.distinctBy { it.uid }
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
        val uid = profile.uid
        val path = "classrooms/${classroom.id}/live_participants/$uid"
        return try {
            requireUserId()
            val docRef = db.collection("classrooms").document(classroom.id)
                .collection("live_participants").document(uid)
            val snap = docRef.get().await()
            val memberUids = (classroom.allMemberUids() + uid).distinct().take(200)
            val enrolledEmails = classroom.enrolledEmails.take(100)
            val forced = !profile.hasStaffControl && classroom.isCameraForcedForStudent(uid)
            val safeCompliance = if (cameraComplianceStatus in listOf("ACTIVE", "PERMISSION_REQUIRED", "OFF")) {
                cameraComplianceStatus
            } else if (cameraEnabled) "ACTIVE" else "OFF"

            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "cameraEnabled" to cameraEnabled,
                        "cameraComplianceStatus" to safeCompliance,
                        "micMuted" to micMuted,
                        "handRaised" to handRaised,
                        "speaking" to speaking,
                        "reaction" to reaction.take(24),
                        "memberUids" to memberUids,
                        "enrolledEmails" to enrolledEmails,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "uid" to uid,
                        "name" to profile.name.trim().take(80).ifBlank { "Member" },
                        "role" to if (profile.isAcademyOwner()) "OWNER" else profile.parsedRole.name,
                        "cameraEnabled" to cameraEnabled,
                        "micMuted" to micMuted,
                        "handRaised" to handRaised,
                        "speaking" to speaking,
                        "reaction" to reaction.take(24),
                        "cameraForcedByStaff" to forced,
                        "cameraComplianceStatus" to safeCompliance,
                        "classOwnerId" to classroom.ownerId,
                        "memberUids" to memberUids,
                        "enrolledEmails" to enrolledEmails,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun leaveLiveSession(classId: String, uid: String): Result<Unit> {
        val path = "classrooms/$classId/live_participants/$uid"
        return try {
            requireUserId()
            db.collection("classrooms").document(classId)
                .collection("live_participants").document(uid)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun setParticipantMicMuted(
        classId: String,
        participantUid: String,
        muted: Boolean,
        lowerHand: Boolean
    ): Result<Unit> {
        val path = "classrooms/$classId/live_participants/$participantUid"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "micMuted" to muted,
                "speaking" to false,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (lowerHand) {
                updates["handRaised"] = false
            }
            db.collection("classrooms").document(classId)
                .collection("live_participants").document(participantUid)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun muteAllLiveStudents(classroom: Classroom): Result<Unit> {
        val path = "classrooms/${classroom.id}/live_participants"
        return try {
            requireUserId()
            val docs = db.collection("classrooms").document(classroom.id)
                .collection("live_participants")
                .get()
                .await()
            if (!docs.isEmpty) {
                val batch = db.batch()
                var changed = false
                for (doc in docs.documents) {
                    val role = doc.getString("role") ?: "STUDENT"
                    if (!UserRole.fromRaw(role).isStaff) {
                        batch.update(
                            doc.reference,
                            mapOf(
                                "micMuted" to true,
                                "speaking" to false,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        changed = true
                    }
                }
                if (changed) batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override fun observePolls(classId: String, uid: String, email: String): Flow<List<LivePoll>> =
        observeClassSubcollection(classId, "polls", uid, email) {
            it.toObject(LivePoll::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }.map { list ->
            list.distinctBy { it.id }
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    override suspend fun createPoll(
        classroom: Classroom,
        authorUid: String,
        question: String,
        options: List<String>
    ): Result<Unit> {
        val path = "classrooms/${classroom.id}/polls"
        return try {
            val uid = requireUserId()
            val cleanQ = question.trim().take(200)
            val cleanOptions = options.map { it.trim().take(80) }.filter { it.isNotEmpty() }.take(4)
            require(cleanQ.length >= 2 && cleanOptions.size >= 2) { "Enter a question and at least 2 options." }
            val docRef = db.collection("classrooms").document(classroom.id)
                .collection("polls").document()
            docRef.set(
                mapOf(
                    "question" to cleanQ,
                    "options" to cleanOptions,
                    "optionCounts" to List(cleanOptions.size) { 0L },
                    "votedUids" to emptyList<String>(),
                    "active" to true,
                    "authorId" to uid,
                    "classOwnerId" to classroom.ownerId,
                    "memberUids" to classroom.allMemberUids().take(200),
                    "enrolledEmails" to classroom.enrolledEmails.take(100),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun votePoll(
        classId: String,
        poll: LivePoll,
        voterUid: String,
        optionIndex: Int
    ): Result<Unit> {
        val path = "classrooms/$classId/polls/${poll.id}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("classrooms").document(classId)
                .collection("polls").document(poll.id)
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val current = snap.toObject(LivePoll::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalStateException("Poll not found.")
                if (!current.active) throw IllegalStateException("Poll is already closed.")
                if (uid in current.votedUids) throw IllegalStateException("You have already voted in this poll.")
                val nextCounts = current.optionCounts.toMutableList()
                if (optionIndex !in nextCounts.indices) throw IllegalArgumentException("Invalid option.")
                nextCounts[optionIndex] = nextCounts[optionIndex] + 1L
                val nextVoters = (current.votedUids + uid).distinct()
                tx.update(
                    docRef,
                    mapOf(
                        "optionCounts" to nextCounts,
                        "votedUids" to nextVoters,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun closePoll(classId: String, pollId: String): Result<Unit> {
        val path = "classrooms/$classId/polls/$pollId"
        return try {
            requireUserId()
            db.collection("classrooms").document(classId)
                .collection("polls").document(pollId)
                .update(
                    mapOf(
                        "active" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun toggleClassLocked(classId: String, locked: Boolean): Result<Unit> =
        updateClassroomField(classId, "classLocked", locked)

    override suspend fun toggleWhiteboardLocked(classId: String, locked: Boolean): Result<Unit> =
        updateClassroomField(classId, "whiteboardLocked", locked)

    override suspend fun toggleStudentScreenShareAllowed(classId: String, allowed: Boolean): Result<Unit> =
        updateClassroomField(classId, "screenShareAllowedForStudents", allowed)

    override suspend fun toggleScreenShareProctorRequired(classId: String, required: Boolean): Result<Unit> =
        updateClassroomField(classId, "screenShareProctorRequired", required)

    override suspend fun toggleForceStudentCameras(classId: String, forced: Boolean): Result<Unit> =
        updateClassroomField(classId, "forceStudentCamerasOn", forced)

    override suspend fun setStudentCameraForced(
        classroom: Classroom,
        studentUid: String,
        forced: Boolean
    ): Result<Unit> {
        val path = "classrooms/${classroom.id}"
        return try {
            requireUserId()
            val updated = if (forced) {
                (classroom.forceCameraStudentUids + studentUid).distinct().take(100)
            } else {
                classroom.forceCameraStudentUids.filterNot { it == studentUid }
            }
            db.collection("classrooms").document(classroom.id).update(
                mapOf(
                    "forceCameraStudentUids" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun toggleStudentChatMuted(
        classroom: Classroom,
        studentUid: String,
        muted: Boolean
    ): Result<Unit> {
        val updated = if (muted) {
            (classroom.mutedChatStudentUids + studentUid).distinct().take(100)
        } else {
            classroom.mutedChatStudentUids.filterNot { it == studentUid }
        }
        return updateClassroomField(classroom.id, "mutedChatStudentUids", updated)
    }

    override suspend fun kickLiveParticipant(
        classroom: Classroom,
        participantUid: String,
        kicked: Boolean
    ): Result<Unit> {
        val path = "classrooms/${classroom.id}"
        return try {
            requireUserId()
            val updated = if (kicked) {
                (classroom.kickedLiveUids + participantUid).distinct().take(100)
            } else {
                classroom.kickedLiveUids.filterNot { it == participantUid }
            }
            db.collection("classrooms").document(classroom.id).update(
                mapOf(
                    "kickedLiveUids" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (kicked) {
                runCatching {
                    db.collection("classrooms").document(classroom.id)
                        .collection("live_participants").document(participantUid)
                        .delete().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun toggleReactionsLocked(classId: String, locked: Boolean): Result<Unit> =
        updateClassroomField(classId, "reactionsLocked", locked)

    override suspend fun toggleAutoMuteOnJoin(classId: String, autoMute: Boolean): Result<Unit> =
        updateClassroomField(classId, "autoMuteOnJoin", autoMute)

    override suspend fun updateBaCourseLink(
        classId: String,
        title: String,
        division: CourseDivision,
        ownerId: String,
        staffUids: List<String>,
        baCourseCode: String
    ): Result<Unit> {
        val path = "classrooms/$classId"
        return try {
            val uid = requireUserId()
            val cleanCode = baCourseCode.trim().uppercase().take(64)
            db.collection("classrooms").document(classId).update(
                mapOf(
                    "division" to division.code,
                    "baCourseCode" to cleanCode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (cleanCode.isNotBlank()) {
                val safeCode = sanitizeId(cleanCode)
                val mappingRef = db.collection("ba_courses").document(safeCode)
                val existing = mappingRef.get().await()
                val staffList = (staffUids + uid).filter { it.isNotBlank() }.distinct().take(20)
                if (existing.exists()) {
                    mappingRef.update(
                        mapOf(
                            "classId" to classId,
                            "title" to title.trim().take(80).ifBlank { "Bayaan Class" },
                            "division" to division.code,
                            "staffUids" to staffList,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    mappingRef.set(
                        mapOf(
                            "classId" to classId,
                            "title" to title.trim().take(80).ifBlank { "Bayaan Class" },
                            "division" to division.code,
                            "classOwnerId" to ownerId.ifBlank { uid },
                            "staffUids" to staffList,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun joinClassroomByBaCode(
        profile: UserProfile,
        classIdOrCode: String,
        baCourseCode: String
    ): Result<String> {
        val uid = requireUserId()
        return try {
            val candidateCode = classIdOrCode.trim().takeIf { it.isNotBlank() }?.let { sanitizeId(it) }.orEmpty()
            val cleanBaCode = baCourseCode.trim().uppercase()
            var resolvedClassId = ""

            if (candidateCode.isNotBlank()) {
                val codeSnap = runCatching {
                    db.collection("class_codes").document(candidateCode).get().await()
                }.getOrNull()
                if (codeSnap != null && codeSnap.exists()) {
                    resolvedClassId = candidateCode
                }
            }

            if (resolvedClassId.isBlank() && cleanBaCode.isNotBlank()) {
                val safeCode = sanitizeId(cleanBaCode)
                val mapping = db.collection("ba_courses").document(safeCode).get().await()
                if (!mapping.exists()) {
                    return Result.failure(
                        IllegalArgumentException("No Bayaan classroom matches BA CW/HW code '$cleanBaCode'. Check the code with your teacher.")
                    )
                }
                resolvedClassId = mapping.getString("classId").orEmpty()
            }

            if (resolvedClassId.isBlank()) {
                resolvedClassId = candidateCode
            }

            if (resolvedClassId.isBlank()) {
                return Result.failure(IllegalArgumentException("Enter a valid BA CW/HW Code, Invite Link, or Class Code."))
            }
            if (!profile.hasStaffControl) {
                db.collection("classrooms").document(resolvedClassId).update(
                    mapOf(
                        "studentUids" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(resolvedClassId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "classrooms/$classIdOrCode")
            Result.failure(
                IllegalStateException("Unable to join classroom. Ensure the BA CW/HW course code is valid and the class is unlocked.")
            )
        }
    }

    override suspend fun setSpotlightParticipant(classId: String, uid: String): Result<Unit> =
        updateClassroomField(classId, "spotlightUid", uid.trim().take(128))

    override suspend fun setLessonTimer(classId: String, endTimeMs: Long): Result<Unit> =
        updateClassroomField(classId, "lessonTimerEndMs", endTimeMs.coerceAtLeast(0L))

    override suspend fun setScreenShareState(
        classroom: Classroom,
        active: Boolean,
        presenterUid: String,
        presenterName: String,
        mode: String,
        title: String,
        body: String
    ): Result<Unit> {
        val path = "classrooms/${classroom.id}"
        return try {
            requireUserId()
            db.collection("classrooms").document(classroom.id).update(
                mapOf(
                    "screenShareActive" to active,
                    "screenSharePresenterUid" to if (active) presenterUid.take(128) else "",
                    "screenSharePresenterName" to if (active) presenterName.trim().take(80) else "",
                    "screenShareMode" to if (active) mode.take(32) else "",
                    "screenShareTitle" to if (active) title.trim().take(120) else "",
                    "screenShareBody" to if (active) body.trim().take(1000) else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun lowerAllHands(classroom: Classroom): Result<Unit> {
        val path = "classrooms/${classroom.id}/live_participants"
        return try {
            requireUserId()
            val docs = db.collection("classrooms").document(classroom.id)
                .collection("live_participants")
                .get()
                .await()
            if (!docs.isEmpty) {
                val batch = db.batch()
                var changed = false
                for (doc in docs.documents) {
                    if (doc.getBoolean("handRaised") == true) {
                        batch.update(
                            doc.reference,
                            mapOf(
                                "handRaised" to false,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        changed = true
                    }
                }
                if (changed) batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override fun observeAttendance(classId: String, uid: String, email: String): Flow<List<AttendanceRecord>> =
        observeClassSubcollection(classId, "attendance", uid, email) {
            it.toObject(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }.map { list ->
            list.distinctBy { it.id }
                .sortedBy { it.studentName.lowercase() }
        }

    override suspend fun markAttendance(
        classroom: Classroom,
        studentEmail: String,
        studentName: String,
        studentUid: String,
        status: AttendanceStatus,
        markedByUid: String
    ): Result<Unit> {
        val cleanEmail = studentEmail.trim().lowercase().take(150)
        val docId = sanitizeId("${cleanEmail}_today")
        val path = "classrooms/${classroom.id}/attendance/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("classrooms").document(classroom.id)
                .collection("attendance").document(docId)
            val snap = docRef.get().await()
            val cleanName = studentName.trim().take(80).ifBlank {
                cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() }
            }
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "studentName" to cleanName,
                        "studentUid" to studentUid.take(128),
                        "status" to status.name,
                        "markedByUid" to uid,
                        "memberUids" to classroom.allMemberUids().take(200),
                        "enrolledEmails" to classroom.enrolledEmails.take(100),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "studentEmail" to cleanEmail,
                        "studentName" to cleanName,
                        "studentUid" to studentUid.take(128),
                        "dateLabel" to "Today",
                        "status" to status.name,
                        "markedByUid" to uid,
                        "classOwnerId" to classroom.ownerId,
                        "memberUids" to classroom.allMemberUids().take(200),
                        "enrolledEmails" to classroom.enrolledEmails.take(100),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun markAllEnrolledPresent(classroom: Classroom, markedByUid: String): Result<Unit> {
        val path = "classrooms/${classroom.id}/attendance"
        return try {
            val uid = requireUserId()
            for (email in classroom.enrolledEmails) {
                val name = email.substringBefore("@").replaceFirstChar { it.uppercase() }
                markAttendance(
                    classroom = classroom,
                    studentEmail = email,
                    studentName = name,
                    studentUid = "",
                    status = AttendanceStatus.PRESENT,
                    markedByUid = uid
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override fun observeBucksTransactions(uid: String): Flow<List<BayaanBucksTx>> = flow {
        requireUserId()
        val path = "bucks_transactions"
        db.collection(path)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(BayaanBucksTx::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(uid, OperationType.LIST, path)
            .collect { emit(it) }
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
        val path = "bucks_transactions"
        return try {
            val uid = requireUserId()
            val safeAmount = amount.coerceIn(1L, 1000L)
            val cleanEmail = toEmail.trim().lowercase().take(150).ifBlank { "student@bayaan.edu" }
            val resolvedToUid = toUid.trim().ifBlank { "email_${sanitizeId(cleanEmail)}" }.take(128)
            val cleanToName = toName.trim().take(80).ifBlank { cleanEmail.substringBefore("@") }
            val members = (classroom.allMemberUids() + uid + resolvedToUid).filter { it.isNotBlank() }.distinct().take(200)
            db.collection(path).document().set(
                mapOf(
                    "txType" to BucksTxType.AWARD.name,
                    "amount" to safeAmount,
                    "fromUid" to uid,
                    "fromName" to staffProfile.name.trim().take(80).ifBlank { "Teacher" },
                    "fromEmail" to staffProfile.email.trim().lowercase().take(150).ifBlank { "teacher@bayaan.edu" },
                    "toUid" to resolvedToUid,
                    "toName" to cleanToName,
                    "toEmail" to cleanEmail,
                    "reason" to reason.trim().take(200).ifBlank { "Class Excellence" },
                    "classId" to classroom.id,
                    "classOwnerId" to classroom.ownerId,
                    "staffUids" to classroom.staffUids.take(20),
                    "memberUids" to members,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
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
        val path = "bucks_transactions"
        return try {
            val uid = requireUserId()
            val safeAmount = amount.coerceIn(1L, 500L)
            val cleanEmail = toEmail.trim().lowercase().take(150).ifBlank { "peer@bayaan.edu" }
            val resolvedToUid = toUid.trim().ifBlank { "email_${sanitizeId(cleanEmail)}" }.take(128)
            require(resolvedToUid != uid) { "You cannot donate Bayaan Bucks to yourself." }
            val cleanToName = toName.trim().take(80).ifBlank { cleanEmail.substringBefore("@") }
            val members = (classroom.allMemberUids() + uid + resolvedToUid).filter { it.isNotBlank() }.distinct().take(200)
            db.collection(path).document().set(
                mapOf(
                    "txType" to BucksTxType.DONATE.name,
                    "amount" to safeAmount,
                    "fromUid" to uid,
                    "fromName" to fromProfile.name.trim().take(80).ifBlank { "Student" },
                    "fromEmail" to fromProfile.email.trim().lowercase().take(150).ifBlank { "student@bayaan.edu" },
                    "toUid" to resolvedToUid,
                    "toName" to cleanToName,
                    "toEmail" to cleanEmail,
                    "reason" to reason.trim().take(200).ifBlank { "Peer Kindness Gift" },
                    "classId" to classroom.id,
                    "classOwnerId" to classroom.ownerId,
                    "staffUids" to classroom.staffUids.take(20),
                    "memberUids" to members,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun redeemBayaanBucksReward(
        classroom: Classroom,
        studentProfile: UserProfile,
        rewardTitle: String,
        cost: Long
    ): Result<Unit> {
        val path = "bucks_transactions"
        return try {
            val uid = requireUserId()
            val safeCost = cost.coerceIn(1L, 1000L)
            val members = (classroom.allMemberUids() + uid).filter { it.isNotBlank() }.distinct().take(200)
            db.collection(path).document().set(
                mapOf(
                    "txType" to BucksTxType.REDEEM.name,
                    "amount" to safeCost,
                    "fromUid" to uid,
                    "fromName" to studentProfile.name.trim().take(80).ifBlank { "Student" },
                    "fromEmail" to studentProfile.email.trim().lowercase().take(150).ifBlank { "student@bayaan.edu" },
                    "toUid" to "BAYAAN_STORE",
                    "toName" to "Bayaan Rewards Shop",
                    "toEmail" to "rewards@bayaan.academy",
                    "reason" to "Redeemed: ${rewardTitle.trim().take(160)}",
                    "classId" to classroom.id,
                    "classOwnerId" to classroom.ownerId,
                    "staffUids" to classroom.staffUids.take(20),
                    "memberUids" to members,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateStudentClassRole(
        classroom: Classroom,
        studentEmail: String,
        newRole: UserRole,
        studentUid: String
    ): Result<Unit> {
        val normalizedEmail = studentEmail.trim().lowercase()
        val path = "classrooms/${classroom.id}"
        return try {
            requireUserId()
            require(normalizedEmail.isNotBlank() || studentUid.isNotBlank()) { "Select a valid student." }
            val nextAssistants = when (newRole) {
                UserRole.CLASS_ASSISTANT -> (classroom.classAssistantEmails + normalizedEmail).filter { it.isNotBlank() }.distinct().take(100)
                else -> classroom.classAssistantEmails.filterNot { it.equals(normalizedEmail, ignoreCase = true) }
            }
            val nextStaff = when {
                newRole.isStaff && studentUid.isNotBlank() -> (classroom.staffUids + studentUid).distinct().take(20)
                !newRole.isStaff && studentUid.isNotBlank() && studentUid != classroom.ownerId ->
                    classroom.staffUids.filterNot { it == studentUid }
                else -> classroom.staffUids
            }
            db.collection("classrooms").document(classroom.id).update(
                mapOf(
                    "classAssistantEmails" to nextAssistants,
                    "staffUids" to nextStaff,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
