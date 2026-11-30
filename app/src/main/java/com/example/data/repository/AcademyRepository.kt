package com.example.data.repository

import com.example.data.model.AssessmentQuiz
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.BayaanBucksTx
import com.example.data.model.ChannelType
import com.example.data.model.ChatMessage
import com.example.data.model.Classroom
import com.example.data.model.ClassworkItem
import com.example.data.model.ClassworkSubmission
import com.example.data.model.ClassworkType
import com.example.data.model.CourseDivision
import com.example.data.model.DailyProgressEntry
import com.example.data.model.LiveParticipant
import com.example.data.model.LivePoll
import com.example.data.model.ParentLinkRequest
import com.example.data.model.ProctorSession
import com.example.data.model.ProctorStatus
import com.example.data.model.QuizQuestion
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import kotlinx.coroutines.flow.Flow

interface AcademyRepository {
    fun observeUserProfile(uid: String): Flow<UserProfile?>

    suspend fun saveUserProfile(
        uid: String,
        name: String,
        email: String,
        role: UserRole,
        institutionName: String,
        dailyProgressEnabled: Boolean,
        linkedStudentEmail: String
    ): Result<UserProfile>

    suspend fun seedDefaultSchoolIfNeeded(profile: UserProfile): Result<Unit>

    fun observeClassroomsForUser(profile: UserProfile): Flow<List<Classroom>>

    suspend fun createClassroom(
        ownerProfile: UserProfile,
        title: String,
        description: String,
        channelType: ChannelType,
        dailyProgressEnabled: Boolean,
        division: CourseDivision = CourseDivision.ALL,
        baCourseCode: String = ""
    ): Result<String>

    suspend fun createMultipleCourses(
        ownerProfile: UserProfile,
        courses: List<Triple<String, String, CourseDivision>>,
        studentEmails: List<String>,
        dailyProgressEnabled: Boolean
    ): Result<List<String>>

    suspend fun toggleMuteStudentChat(classId: String, muted: Boolean): Result<Unit>

    suspend fun toggleProctorMode(classId: String, active: Boolean): Result<Unit>

    suspend fun enrollStudentEmail(classroom: Classroom, studentEmail: String): Result<Unit>

    suspend fun enrollStudentEmails(classroom: Classroom, studentEmails: List<String>): Result<Int>

    suspend fun updateStudentClassRole(
        classroom: Classroom,
        studentEmail: String,
        newRole: UserRole,
        studentUid: String = ""
    ): Result<Unit>

    fun observeMessages(classId: String, uid: String, email: String): Flow<List<ChatMessage>>

    suspend fun sendMessage(
        classroom: Classroom,
        senderProfile: UserProfile,
        text: String,
        audioDurationSec: Long? = null,
        audioLocalPath: String? = null
    ): Result<Unit>

    suspend fun togglePinMessage(
        classroom: Classroom,
        message: ChatMessage,
        pinned: Boolean
    ): Result<Unit>

    fun observeClasswork(classId: String, uid: String, email: String): Flow<List<ClassworkItem>>

    suspend fun addClasswork(
        classroom: Classroom,
        authorProfile: UserProfile,
        title: String,
        description: String,
        itemType: ClassworkType,
        resourceUrl: String,
        dueDateLabel: String,
        lessonContent: String = "",
        maxPoints: Long = 100L,
        externalSource: String = "",
        resourceCategory: String = ""
    ): Result<Unit>

    fun observeSubmissions(classId: String, uid: String, isStaff: Boolean): Flow<List<ClassworkSubmission>>

    suspend fun submitClasswork(
        classroom: Classroom,
        studentProfile: UserProfile,
        item: ClassworkItem,
        responseText: String,
        attachmentUrl: String,
        completedOnly: Boolean
    ): Result<Unit>

    suspend fun gradeClassworkSubmission(
        classroom: Classroom,
        submissionId: String,
        gradeScore: Long,
        teacherFeedback: String
    ): Result<Unit>

    suspend fun upsertStudentAssignmentGrade(
        classroom: Classroom,
        item: ClassworkItem,
        studentUid: String,
        studentName: String,
        studentEmail: String,
        gradeScore: Long?,
        gradeTag: String,
        teacherFeedback: String
    ): Result<Unit>

    fun observeDailyProgress(classId: String, uid: String, email: String): Flow<List<DailyProgressEntry>>

    suspend fun upsertDailyProgress(
        classroom: Classroom,
        staffUid: String,
        entry: DailyProgressEntry
    ): Result<Unit>

    fun observeAssessments(classId: String, uid: String, email: String): Flow<List<AssessmentQuiz>>

    suspend fun createAssessment(
        classroom: Classroom,
        authorUid: String,
        title: String,
        description: String,
        proctorEnabled: Boolean,
        durationMinutes: Long,
        questions: List<QuizQuestion>
    ): Result<Unit>

    fun observeProctorSessions(classId: String, isStaff: Boolean, uid: String): Flow<List<ProctorSession>>

    suspend fun upsertStudentProctorSession(
        classroom: Classroom,
        studentProfile: UserProfile,
        assessment: AssessmentQuiz,
        status: ProctorStatus,
        tabSwitchCount: Long,
        focusLossCount: Long,
        copyPasteCount: Long,
        recentEvents: List<String>,
        submittedScore: Long? = null,
        screenShareProctored: Boolean = false,
        screenShareViolationCount: Long = 0L
    ): Result<Unit>

    suspend fun sendProctorWarning(
        classId: String,
        studentUid: String,
        warningMessage: String
    ): Result<Unit>

    suspend fun setProctorTestLocked(
        classId: String,
        studentUid: String,
        locked: Boolean
    ): Result<Unit>

    fun observeParentLinkRequests(uid: String, isStaff: Boolean): Flow<List<ParentLinkRequest>>

    suspend fun createParentLinkRequest(
        parentProfile: UserProfile,
        studentIdentifier: String,
        classCodeOrId: String
    ): Result<Unit>

    suspend fun resolveParentLinkRequest(
        request: ParentLinkRequest,
        approved: Boolean
    ): Result<Unit>

    suspend fun setLiveSessionActive(
        classroom: Classroom,
        active: Boolean,
        hostName: String
    ): Result<Unit>

    fun observeLiveParticipants(classId: String, uid: String, email: String): Flow<List<LiveParticipant>>

    suspend fun joinOrUpdateLiveParticipant(
        classroom: Classroom,
        profile: UserProfile,
        cameraEnabled: Boolean,
        micMuted: Boolean,
        handRaised: Boolean,
        speaking: Boolean,
        reaction: String,
        cameraComplianceStatus: String = if (cameraEnabled) "ACTIVE" else "OFF"
    ): Result<Unit>

    suspend fun leaveLiveSession(classId: String, uid: String): Result<Unit>

    suspend fun setParticipantMicMuted(
        classId: String,
        participantUid: String,
        muted: Boolean,
        lowerHand: Boolean = false
    ): Result<Unit>

    suspend fun muteAllLiveStudents(classroom: Classroom): Result<Unit>

    fun observePolls(classId: String, uid: String, email: String): Flow<List<LivePoll>>

    suspend fun createPoll(
        classroom: Classroom,
        authorUid: String,
        question: String,
        options: List<String>
    ): Result<Unit>

    suspend fun votePoll(
        classId: String,
        poll: LivePoll,
        voterUid: String,
        optionIndex: Int
    ): Result<Unit>

    suspend fun closePoll(classId: String, pollId: String): Result<Unit>

    suspend fun toggleClassLocked(classId: String, locked: Boolean): Result<Unit>

    suspend fun toggleWhiteboardLocked(classId: String, locked: Boolean): Result<Unit>

    suspend fun toggleStudentScreenShareAllowed(classId: String, allowed: Boolean): Result<Unit>

    suspend fun toggleScreenShareProctorRequired(classId: String, required: Boolean): Result<Unit>

    suspend fun toggleForceStudentCameras(classId: String, forced: Boolean): Result<Unit>

    suspend fun setStudentCameraForced(classroom: Classroom, studentUid: String, forced: Boolean): Result<Unit>

    suspend fun toggleStudentChatMuted(classroom: Classroom, studentUid: String, muted: Boolean): Result<Unit>

    suspend fun kickLiveParticipant(classroom: Classroom, participantUid: String, kicked: Boolean): Result<Unit>

    suspend fun toggleReactionsLocked(classId: String, locked: Boolean): Result<Unit>

    suspend fun toggleAutoMuteOnJoin(classId: String, autoMute: Boolean): Result<Unit>

    suspend fun updateBaCourseLink(
        classId: String,
        title: String,
        division: CourseDivision,
        ownerId: String,
        staffUids: List<String>,
        baCourseCode: String
    ): Result<Unit>

    suspend fun joinClassroomByBaCode(
        profile: UserProfile,
        classIdOrCode: String,
        baCourseCode: String
    ): Result<String>

    suspend fun setSpotlightParticipant(classId: String, uid: String): Result<Unit>

    suspend fun setLessonTimer(classId: String, endTimeMs: Long): Result<Unit>

    suspend fun setScreenShareState(
        classroom: Classroom,
        active: Boolean,
        presenterUid: String,
        presenterName: String,
        mode: String,
        title: String,
        body: String
    ): Result<Unit>

    suspend fun lowerAllHands(classroom: Classroom): Result<Unit>

    fun observeAttendance(classId: String, uid: String, email: String): Flow<List<AttendanceRecord>>

    suspend fun markAttendance(
        classroom: Classroom,
        studentEmail: String,
        studentName: String,
        studentUid: String,
        status: AttendanceStatus,
        markedByUid: String
    ): Result<Unit>

    suspend fun markAllEnrolledPresent(classroom: Classroom, markedByUid: String): Result<Unit>

    fun observeBucksTransactions(uid: String): Flow<List<BayaanBucksTx>>

    suspend fun awardBayaanBucks(
        classroom: Classroom,
        staffProfile: UserProfile,
        toUid: String,
        toName: String,
        toEmail: String,
        amount: Long,
        reason: String
    ): Result<Unit>

    suspend fun donateBayaanBucks(
        classroom: Classroom,
        fromProfile: UserProfile,
        toUid: String,
        toName: String,
        toEmail: String,
        amount: Long,
        reason: String
    ): Result<Unit>

    suspend fun redeemBayaanBucksReward(
        classroom: Classroom,
        studentProfile: UserProfile,
        rewardTitle: String,
        cost: Long
    ): Result<Unit>
}
