package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val displayName: String) {
    ADMIN("Admin"),
    TEACHER("Teacher"),
    STUDENT("Student"),
    PARENT("Parent");

    val isStaff: Boolean get() = this == ADMIN || this == TEACHER

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: STUDENT
    }
}

enum class ChannelType {
    CLASS,
    ANNOUNCEMENTS,
    GENERAL_CHAT;

    companion object {
        fun fromRaw(raw: String?): ChannelType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CLASS
    }
}

enum class ClassworkType(val label: String) {
    LESSON_LINK("Lesson Link"),
    ASSIGNMENT("Assignment"),
    STUDY_MATERIAL("Study Material"),
    RESOURCE("Resource");

    companion object {
        fun fromRaw(raw: String?): ClassworkType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: STUDY_MATERIAL
    }
}

enum class ProctorStatus(val label: String) {
    ACTIVE("Active"),
    TAB_SWITCHED("Tab Switched"),
    FLAGGED("Flagged"),
    LOCKED("Locked"),
    SUBMITTED("Submitted");

    companion object {
        fun fromRaw(raw: String?): ProctorStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

enum class LinkRequestStatus(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): LinkRequestStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class AttendanceStatus(val label: String) {
    PRESENT("Present"),
    LATE("Late"),
    EXCUSED("Excused"),
    ABSENT("Absent");

    companion object {
        fun fromRaw(raw: String?): AttendanceStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PRESENT
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = UserRole.STUDENT.name,
    val institutionName: String = "",
    val dailyProgressEnabled: Boolean = true,
    val linkedStudentEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole get() = UserRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class Classroom(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val channelType: String = ChannelType.CLASS.name,
    val ownerId: String = "",
    val staffUids: List<String> = emptyList(),
    val studentUids: List<String> = emptyList(),
    val enrolledEmails: List<String> = emptyList(),
    val approvedParentUids: List<String> = emptyList(),
    val muteStudentChat: Boolean = false,
    val proctorModeActive: Boolean = false,
    val dailyProgressEnabled: Boolean = true,
    val pinnedAnnouncementId: String = "",
    val pinnedAnnouncementText: String = "",
    val liveSessionActive: Boolean = false,
    val liveHostName: String = "",
    val classLocked: Boolean = false,
    val whiteboardLocked: Boolean = false,
    val screenShareAllowedForStudents: Boolean = false,
    val spotlightUid: String = "",
    val screenShareActive: Boolean = false,
    val screenSharePresenterUid: String = "",
    val screenSharePresenterName: String = "",
    val screenShareMode: String = "",
    val screenShareTitle: String = "",
    val screenShareBody: String = "",
    val lessonTimerEndMs: Long = 0L,
    val canvasCourseId: String = "",
    val canvasInstanceUrl: String = "",
    val screenShareProctorRequired: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedChannelType: ChannelType get() = ChannelType.fromRaw(channelType)

    fun allMemberUids(): List<String> =
        (staffUids + studentUids + approvedParentUids + ownerId).filter { it.isNotBlank() }.distinct()
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = UserRole.STUDENT.name,
    val text: String = "",
    val pinned: Boolean = false,
    val audioDurationSec: Long? = null,
    val audioLocalPath: String? = null,
    val classOwnerId: String = "",
    val memberUids: List<String> = emptyList(),
    val enrolledEmails: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole get() = UserRole.fromRaw(senderRole)
    val isVoiceNote: Boolean get() = audioDurationSec != null && audioDurationSec > 0L
}

@Keep
@IgnoreExtraProperties
data class LiveParticipant(
    @DocumentId val id: String = "",
    val uid: String = "",
    val name: String = "",
    val role: String = UserRole.STUDENT.name,
    val cameraEnabled: Boolean = false,
    val micMuted: Boolean = true,
    val handRaised: Boolean = false,
    val speaking: Boolean = false,
    val reaction: String = "",
    val classOwnerId: String = "",
    val memberUids: List<String> = emptyList(),
    val enrolledEmails: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole get() = UserRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class LivePoll(
    @DocumentId val id: String = "",
    val question: String = "",
    val options: List<String> = emptyList(),
    val optionCounts: List<Long> = emptyList(),
    val votedUids: List<String> = emptyList(),
    val active: Boolean = true,
    val authorId: String = "",
    val classOwnerId: String = "",
    val memberUids: List<String> = emptyList(),
    val enrolledEmails: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ClassworkItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val itemType: String = ClassworkType.STUDY_MATERIAL.name,
    val resourceCategory: String = "",
    val resourceUrl: String = "",
    val dueDateLabel: String = "",
    val lessonContent: String = "",
    val maxPoints: Long = 100L,
    val externalSource: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val classOwnerId: String = "",
    val memberUids: List<String> = emptyList(),
    val enrolledEmails: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: ClassworkType get() = ClassworkType.fromRaw(itemType)
}

@Keep
@IgnoreExtraProperties
data class DailyProgressEntry(
    @DocumentId val id: String = "",
    val studentEmail: String = "",
    val studentName: String = "",
    val studentUid: String = "",
    val dateLabel: String = "",
    val memorizationCompleted: Boolean = false,
    val tajweedPracticed: Boolean = false,
    val homeworkSubmitted: Boolean = false,
    val adabParticipation: Boolean = false,
    val teacherNotes: String = "",
    val updatedByUid: String = "",
    val classOwnerId: String = "",
    val memberUids: List<String> = emptyList(),
    val enrolledEmails: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuizQuestion(
    val prompt: String = "",
    val options: List<String> = emptyList(),
    val correctIndex: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class AssessmentQuiz(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val proctorEnabled: Boolean = false,
    val durationMinutes: Long = 10L,
    val questions: List<QuizQuestion> = emptyList(),
    val authorId: String = "",
    val classOwnerId: String = "",
    val memberUids: List<String> = emptyList(),
    val enrolledEmails: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProctorSession(
    @DocumentId val id: String = "",
    val studentUid: String = "",
    val studentName: String = "",
    val studentEmail: String = "",
    val assessmentId: String = "",
    val assessmentTitle: String = "",
    val status: String = ProctorStatus.ACTIVE.name,
    val tabSwitchCount: Long = 0L,
    val focusLossCount: Long = 0L,
    val copyPasteCount: Long = 0L,
    val warningMessage: String = "",
    val testLocked: Boolean = false,
    val submittedScore: Long? = null,
    val recentEvents: List<String> = emptyList(),
    val screenShareProctored: Boolean = false,
    val screenShareViolationCount: Long = 0L,
    val classOwnerId: String = "",
    val staffUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: ProctorStatus get() = ProctorStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class ParentLinkRequest(
    @DocumentId val id: String = "",
    val parentUid: String = "",
    val parentName: String = "",
    val parentEmail: String = "",
    val studentIdentifier: String = "",
    val classId: String = "",
    val classTitle: String = "",
    val classOwnerId: String = "",
    val staffUids: List<String> = emptyList(),
    val status: String = LinkRequestStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: LinkRequestStatus get() = LinkRequestStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val studentEmail: String = "",
    val studentName: String = "",
    val studentUid: String = "",
    val dateLabel: String = "",
    val status: String = AttendanceStatus.PRESENT.name,
    val markedByUid: String = "",
    val classOwnerId: String = "",
    val memberUids: List<String> = emptyList(),
    val enrolledEmails: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: AttendanceStatus get() = AttendanceStatus.fromRaw(status)
}

enum class SubmissionStatus(val label: String) {
    COMPLETED("Completed"),
    SUBMITTED("Submitted"),
    GRADED("Graded");

    companion object {
        fun fromRaw(raw: String?): SubmissionStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SUBMITTED
    }
}

@Keep
@IgnoreExtraProperties
data class ClassworkSubmission(
    @DocumentId val id: String = "",
    val classworkId: String = "",
    val classworkTitle: String = "",
    val studentUid: String = "",
    val studentName: String = "",
    val studentEmail: String = "",
    val responseText: String = "",
    val attachmentUrl: String = "",
    val status: String = SubmissionStatus.SUBMITTED.name,
    val gradeScore: Long? = null,
    val teacherFeedback: String = "",
    val classOwnerId: String = "",
    val memberUids: List<String> = emptyList(),
    val enrolledEmails: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: SubmissionStatus get() = SubmissionStatus.fromRaw(status)
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
