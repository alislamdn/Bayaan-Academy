package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import com.example.data.model.LiveParticipant
import com.example.data.model.LivePoll
import com.example.data.model.ParentLinkRequest
import com.example.data.model.ProctorSession
import com.example.data.model.ProctorStatus
import com.example.data.model.QuizQuestion
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.repository.AcademyRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LiveBreakoutPod(
    val id: String,
    val title: String,
    val memberUids: List<String> = emptyList(),
    val memberNames: Map<String, String> = emptyMap()
)

@OptIn(ExperimentalCoroutinesApi::class)
class AcademyViewModel(
    private val repository: AcademyRepository,
    val currentUserId: String,
    val authEmail: String,
    val authDisplayName: String,
    val isDemoMode: Boolean
) : ViewModel() {

    private val _selectedClassId = MutableStateFlow<String?>(null)
    val selectedClassId: StateFlow<String?> = _selectedClassId.asStateFlow()

    private val _selectedTabIndex = MutableStateFlow(0)
    val selectedTabIndex: StateFlow<Int> = _selectedTabIndex.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _activeQuiz = MutableStateFlow<AssessmentQuiz?>(null)
    val activeQuiz: StateFlow<AssessmentQuiz?> = _activeQuiz.asStateFlow()

    private val _isInLiveRoom = MutableStateFlow(false)
    val isInLiveRoom: StateFlow<Boolean> = _isInLiveRoom.asStateFlow()

    private val _isLiveMinimized = MutableStateFlow(false)
    val isLiveMinimized: StateFlow<Boolean> = _isLiveMinimized.asStateFlow()

    private val _activeLiveClassId = MutableStateFlow<String?>(null)
    val activeLiveClassId: StateFlow<String?> = _activeLiveClassId.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _selectedDivisionFilter = MutableStateFlow(CourseDivision.ALL)
    val selectedDivisionFilter: StateFlow<CourseDivision> = _selectedDivisionFilter.asStateFlow()

    private val _breakoutPodsState = MutableStateFlow<List<LiveBreakoutPod>>(emptyList())
    val breakoutPodsState: StateFlow<List<LiveBreakoutPod>> = _breakoutPodsState.asStateFlow()

    private val _breakoutSelfSelectState = MutableStateFlow(true)
    val breakoutSelfSelectState: StateFlow<Boolean> = _breakoutSelfSelectState.asStateFlow()

    private val _breakoutTimerEndMs = MutableStateFlow(0L)
    val breakoutTimerEndMs: StateFlow<Long> = _breakoutTimerEndMs.asStateFlow()

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .unwrapErrors("profile")
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val classroomsState: StateFlow<UiState<List<Classroom>>> =
        profileState.flatMapLatest { state ->
            when (state) {
                is UiState.Loading -> flowOf(UiState.Loading)
                is UiState.Error -> flowOf(UiState.Error(state.message))
                is UiState.Success -> {
                    val profile = state.data
                    if (profile == null) {
                        flowOf(UiState.Success(emptyList()))
                    } else {
                        repository.observeClassroomsForUser(profile)
                            .map<List<Classroom>, UiState<List<Classroom>>> { list ->
                                if (_selectedClassId.value == null || list.none { it.id == _selectedClassId.value }) {
                                    _selectedClassId.value = list.firstOrNull()?.id
                                }
                                UiState.Success(list)
                            }
                            .unwrapErrors("classrooms")
                    }
                }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val selectedClassroom: StateFlow<Classroom?> =
        combine(classroomsState, selectedClassId) { state, id ->
            val list = (state as? UiState.Success)?.data.orEmpty()
            list.firstOrNull { it.id == id } ?: list.firstOrNull()
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    val activeLiveClassroom: StateFlow<Classroom?> =
        combine(classroomsState, activeLiveClassId) { state, liveId ->
            if (liveId.isNullOrBlank()) return@combine null
            val list = (state as? UiState.Success)?.data.orEmpty()
            list.firstOrNull { it.id == liveId }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    private val activeProfileAndClass = combine(profileState, selectedClassroom) { pState, classroom ->
        (pState as? UiState.Success)?.data to classroom
    }

    val messagesState: StateFlow<UiState<List<ChatMessage>>> =
        activeProfileAndClass.flatMapLatest { (profile, classroom) ->
            if (profile == null || classroom == null) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeMessages(classroom.id, profile.uid, profile.email)
                    .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                    .unwrapErrors("messages")
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val classworkState: StateFlow<UiState<List<ClassworkItem>>> =
        activeProfileAndClass.flatMapLatest { (profile, classroom) ->
            if (profile == null || classroom == null) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeClasswork(classroom.id, profile.uid, profile.email)
                    .map<List<ClassworkItem>, UiState<List<ClassworkItem>>> { UiState.Success(it) }
                    .unwrapErrors("classwork")
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val submissionsState: StateFlow<UiState<List<ClassworkSubmission>>> =
        activeProfileAndClass.flatMapLatest { (profile, classroom) ->
            if (profile == null || classroom == null) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeSubmissions(classroom.id, profile.uid, profile.hasStaffControl)
                    .map<List<ClassworkSubmission>, UiState<List<ClassworkSubmission>>> { UiState.Success(it) }
                    .unwrapErrors("submissions")
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val progressState: StateFlow<UiState<List<DailyProgressEntry>>> =
        activeProfileAndClass.flatMapLatest { (profile, classroom) ->
            if (profile == null || classroom == null) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeDailyProgress(classroom.id, profile.uid, profile.email)
                    .map<List<DailyProgressEntry>, UiState<List<DailyProgressEntry>>> { UiState.Success(it) }
                    .unwrapErrors("progress")
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val assessmentsState: StateFlow<UiState<List<AssessmentQuiz>>> =
        activeProfileAndClass.flatMapLatest { (profile, classroom) ->
            if (profile == null || classroom == null) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeAssessments(classroom.id, profile.uid, profile.email)
                    .map<List<AssessmentQuiz>, UiState<List<AssessmentQuiz>>> { UiState.Success(it) }
                    .unwrapErrors("assessments")
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val proctorSessionsState: StateFlow<UiState<List<ProctorSession>>> =
        activeProfileAndClass.flatMapLatest { (profile, classroom) ->
            if (profile == null || classroom == null) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeProctorSessions(classroom.id, profile.hasStaffControl, profile.uid)
                    .map<List<ProctorSession>, UiState<List<ProctorSession>>> { UiState.Success(it) }
                    .unwrapErrors("proctor_sessions")
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val parentRequestsState: StateFlow<UiState<List<ParentLinkRequest>>> =
        profileState.flatMapLatest { state ->
            val profile = (state as? UiState.Success)?.data
            if (profile == null) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeParentLinkRequests(profile.uid, profile.hasStaffControl)
                    .map<List<ParentLinkRequest>, UiState<List<ParentLinkRequest>>> { UiState.Success(it) }
                    .unwrapErrors("parent_link_requests")
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val liveParticipantsState: StateFlow<UiState<List<LiveParticipant>>> =
        activeProfileAndClass.flatMapLatest { (profile, classroom) ->
            if (profile == null || classroom == null) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeLiveParticipants(classroom.id, profile.uid, profile.email)
                    .map<List<LiveParticipant>, UiState<List<LiveParticipant>>> { UiState.Success(it) }
                    .unwrapErrors("live_participants")
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val pollsState: StateFlow<UiState<List<LivePoll>>> =
        activeProfileAndClass.flatMapLatest { (profile, classroom) ->
            if (profile == null || classroom == null) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observePolls(classroom.id, profile.uid, profile.email)
                    .map<List<LivePoll>, UiState<List<LivePoll>>> { UiState.Success(it) }
                    .unwrapErrors("polls")
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val attendanceState: StateFlow<UiState<List<AttendanceRecord>>> =
        activeProfileAndClass.flatMapLatest { (profile, classroom) ->
            if (profile == null || classroom == null) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeAttendance(classroom.id, profile.uid, profile.email)
                    .map<List<AttendanceRecord>, UiState<List<AttendanceRecord>>> { UiState.Success(it) }
                    .unwrapErrors("attendance")
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val bucksTransactionsState: StateFlow<UiState<List<BayaanBucksTx>>> =
        profileState.flatMapLatest { state ->
            val profile = (state as? UiState.Success)?.data
            if (profile == null) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeBucksTransactions(profile.uid)
                    .map<List<BayaanBucksTx>, UiState<List<BayaanBucksTx>>> { UiState.Success(it) }
                    .unwrapErrors("bucks_transactions")
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    fun setDivisionFilter(division: CourseDivision) {
        _selectedDivisionFilter.value = division
    }

    fun selectClass(classId: String) {
        _selectedClassId.value = classId
        _activeQuiz.value = null
        if (_isInLiveRoom.value) {
            _isLiveMinimized.value = true
        }
    }

    fun selectTab(index: Int) {
        _selectedTabIndex.value = index.coerceIn(0, 3)
    }

    fun showFeedback(message: String) {
        _feedbackMessage.value = message
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun completeOnboarding(
        name: String,
        email: String,
        role: UserRole,
        institutionName: String,
        dailyProgressEnabled: Boolean,
        linkedStudentEmail: String,
        parentClassCode: String,
        onboardingCoursesByLevel: Map<CourseDivision, String> = emptyMap(),
        onboardingInviteEmails: String = ""
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.saveUserProfile(
                uid = currentUserId,
                name = name,
                email = email,
                role = role,
                institutionName = institutionName,
                dailyProgressEnabled = dailyProgressEnabled,
                linkedStudentEmail = linkedStudentEmail
            )
            result.onSuccess { saved ->
                if (role.isStaff) {
                    repository.seedDefaultSchoolIfNeeded(saved)
                    val parsedCourses = onboardingCoursesByLevel.entries.flatMap { (division, rawNames) ->
                        rawNames.split(',', ';', '\n')
                            .map { it.trim() }
                            .filter { it.length >= 2 }
                            .map { title -> Triple(title, "${division.label} • Bayaan Academy", division) }
                    }
                    if (parsedCourses.isNotEmpty()) {
                        val invited = parseEmailList(onboardingInviteEmails)
                        repository.createMultipleCourses(
                            ownerProfile = saved,
                            courses = parsedCourses,
                            studentEmails = invited,
                            dailyProgressEnabled = dailyProgressEnabled
                        ).onSuccess { ids ->
                            ids.firstOrNull()?.let { _selectedClassId.value = it }
                        }
                    }
                }
                if (role == UserRole.PARENT && linkedStudentEmail.isNotBlank() && parentClassCode.isNotBlank()) {
                    repository.createParentLinkRequest(saved, linkedStudentEmail, parentClassCode)
                        .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Profile saved; class code lookup failed." }
                }
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Failed to save profile."
            }
            _isMutating.value = false
        }
    }

    fun createClassroom(
        title: String,
        description: String,
        channelType: ChannelType,
        division: CourseDivision = CourseDivision.ALL
    ) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isMutating.value = true
            repository.createClassroom(
                ownerProfile = profile,
                title = title,
                description = description,
                channelType = channelType,
                dailyProgressEnabled = profile.dailyProgressEnabled,
                division = division,
                baCourseCode = BaCwHwClient.generateCourseCode(division, title)
            ).onSuccess { newId ->
                _selectedClassId.value = newId
                _feedbackMessage.value = "Created '$title'."
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Unable to create classroom."
            }
            _isMutating.value = false
        }
    }

    fun createMultipleCourses(
        courses: List<Triple<String, String, CourseDivision>>,
        studentEmailsRaw: String
    ) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val cleanedCourses = courses
            .map { Triple(it.first.trim(), it.second.trim(), it.third) }
            .filter { it.first.length >= 2 }
        if (cleanedCourses.isEmpty()) {
            _feedbackMessage.value = "Enter at least one course name (min 2 characters)."
            return
        }
        val parsedEmails = parseEmailList(studentEmailsRaw)
        viewModelScope.launch {
            _isMutating.value = true
            repository.createMultipleCourses(
                ownerProfile = profile,
                courses = cleanedCourses,
                studentEmails = parsedEmails,
                dailyProgressEnabled = profile.dailyProgressEnabled
            ).onSuccess { createdIds ->
                createdIds.firstOrNull()?.let { _selectedClassId.value = it }
                val inviteNote = if (parsedEmails.isNotEmpty()) {
                    " & invited ${parsedEmails.size} student${if (parsedEmails.size == 1) "" else "s"}"
                } else ""
                _feedbackMessage.value = "Created ${createdIds.size} course${if (createdIds.size == 1) "" else "s"}$inviteNote."
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Unable to create courses."
            }
            _isMutating.value = false
        }
    }

    fun importStarterDivisionCourses(division: CourseDivision, studentEmailsRaw: String = "") {
        val templates = BaCwHwClient.starterCoursesFor(division)
        val triples = templates.map { Triple(it.title, it.description, it.division) }
        createMultipleCourses(triples, studentEmailsRaw)
    }

    private fun parseEmailList(raw: String): List<String> =
        raw.split(',', ';', '\n', '\r', ' ', '\t')
            .map { it.trim().lowercase() }
            .filter { it.contains("@") && "." in it.substringAfter("@") }
            .distinct()

    fun toggleMuteChat(muted: Boolean) {
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.toggleMuteStudentChat(classroom.id, muted)
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun toggleProctorMode(active: Boolean) {
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.toggleProctorMode(classroom.id, active)
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun sendMessage(text: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.sendMessage(classroom, profile, text)
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Message failed." }
        }
    }

    fun sendVoiceNote(durationSec: Long, localPath: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val classroom = selectedClassroom.value ?: return
        val mins = durationSec / 60L
        val secs = durationSec % 60L
        val formatted = String.format(Locale.US, "%d:%02d", mins, secs)
        viewModelScope.launch {
            repository.sendMessage(
                classroom = classroom,
                senderProfile = profile,
                text = "Voice Recitation Note ($formatted)",
                audioDurationSec = durationSec,
                audioLocalPath = localPath
            ).onFailure { _feedbackMessage.value = it.localizedMessage ?: "Voice note failed." }
        }
    }

    fun togglePinMessage(message: ChatMessage) {
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.togglePinMessage(classroom, message, !message.pinned)
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun addClasswork(
        title: String,
        description: String,
        itemType: ClassworkType,
        resourceUrl: String,
        dueDateLabel: String,
        lessonContent: String = "",
        maxPoints: Long = 100L,
        resourceCategory: String = ""
    ) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.addClasswork(
                classroom = classroom,
                authorProfile = profile,
                title = title,
                description = description,
                itemType = itemType,
                resourceUrl = resourceUrl,
                dueDateLabel = dueDateLabel,
                lessonContent = lessonContent,
                maxPoints = maxPoints,
                resourceCategory = resourceCategory
            ).onSuccess {
                _feedbackMessage.value = if (itemType == ClassworkType.RESOURCE) {
                    "Added '$title' to Resource Library."
                } else {
                    "Posted to Classwork."
                }
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Failed to post classwork."
            }
        }
    }

    fun submitClasswork(item: ClassworkItem, responseText: String, attachmentUrl: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.submitClasswork(
                classroom = classroom,
                studentProfile = profile,
                item = item,
                responseText = responseText,
                attachmentUrl = attachmentUrl,
                completedOnly = false
            ).onSuccess { _feedbackMessage.value = "Assignment submitted!" }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Submission failed." }
        }
    }

    fun completeLesson(item: ClassworkItem) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.submitClasswork(
                classroom = classroom,
                studentProfile = profile,
                item = item,
                responseText = "Lesson completed",
                attachmentUrl = item.resourceUrl,
                completedOnly = true
            ).onSuccess { _feedbackMessage.value = "Marked '${item.title}' completed!" }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Could not mark completed." }
        }
    }

    fun gradeSubmission(submissionId: String, score: Long, feedback: String) {
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.gradeClassworkSubmission(classroom, submissionId, score, feedback)
                .onSuccess { _feedbackMessage.value = "Grade saved ($score pts)." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to save grade." }
        }
    }

    fun upsertStudentGrade(
        item: ClassworkItem,
        studentUid: String,
        studentName: String,
        studentEmail: String,
        score: Long?,
        gradeTag: String,
        feedback: String
    ) {
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.upsertStudentAssignmentGrade(
                classroom = classroom,
                item = item,
                studentUid = studentUid,
                studentName = studentName,
                studentEmail = studentEmail,
                gradeScore = score,
                gradeTag = gradeTag,
                teacherFeedback = feedback
            ).onSuccess {
                val label = when (gradeTag.uppercase()) {
                    "EXCUSED" -> "Marked Excused for $studentName."
                    "MISSING" -> "Marked Missing (0 pts) for $studentName."
                    "LATE" -> "Saved Late grade (${score ?: 0} pts) for $studentName."
                    else -> "Saved grade (${score ?: 0} pts) for $studentName."
                }
                _feedbackMessage.value = label
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Failed to save student grade."
            }
        }
    }

    fun bulkMarkUnsubmittedMissing(
        item: ClassworkItem,
        enrolledRoster: List<Triple<String, String, String>>,
        existingSubmissions: List<com.example.data.model.ClassworkSubmission>
    ) {
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            var count = 0
            enrolledRoster.forEach { (uid, name, email) ->
                val alreadyHasSub = existingSubmissions.any { sub ->
                    sub.classworkId == item.id &&
                        ((uid.isNotBlank() && sub.studentUid == uid) ||
                            (email.isNotBlank() && sub.studentEmail.equals(email, ignoreCase = true)))
                }
                if (!alreadyHasSub) {
                    val res = repository.upsertStudentAssignmentGrade(
                        classroom = classroom,
                        item = item,
                        studentUid = uid,
                        studentName = name,
                        studentEmail = email,
                        gradeScore = 0L,
                        gradeTag = "MISSING",
                        teacherFeedback = "Missing assignment — please submit for credit."
                    )
                    if (res.isSuccess) count += 1
                }
            }
            _feedbackMessage.value = if (count > 0) {
                "Marked $count unsubmitted student(s) as Missing (0 pts)."
            } else {
                "All enrolled students already have a submission or grade for ${item.title}."
            }
        }
    }

    fun updateBaCourseLink(baCourseCode: String, division: CourseDivision) {
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            _isMutating.value = true
            repository.updateBaCourseLink(
                classId = classroom.id,
                title = classroom.title,
                division = division,
                ownerId = classroom.ownerId,
                staffUids = classroom.staffUids,
                baCourseCode = baCourseCode
            ).onSuccess {
                _feedbackMessage.value = if (baCourseCode.isBlank()) {
                    "Updated division to ${division.shortLabel}."
                } else {
                    "Saved BA CW/HW Code $baCourseCode (${division.shortLabel})!"
                }
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Unable to update BA CW/HW link."
            }
            _isMutating.value = false
        }
    }

    fun importBaCwHwPack(division: CourseDivision, baCourseCode: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            _isMutating.value = true
            if (baCourseCode.isNotBlank() || division != classroom.parsedDivision) {
                repository.updateBaCourseLink(
                    classId = classroom.id,
                    title = classroom.title,
                    division = division,
                    ownerId = classroom.ownerId,
                    staffUids = classroom.staffUids,
                    baCourseCode = baCourseCode.ifBlank { BaCwHwClient.generateCourseCode(division, classroom.title) }
                )
            }
            val packItems = BaCwHwClient.cwHwPacksFor(division, classroom.title)
            var importedCount = 0
            packItems.forEach { pack ->
                val addRes = repository.addClasswork(
                    classroom = classroom,
                    authorProfile = profile,
                    title = pack.title,
                    description = pack.description,
                    itemType = if (pack.isAssignment) ClassworkType.ASSIGNMENT else ClassworkType.STUDY_MATERIAL,
                    resourceUrl = "",
                    dueDateLabel = pack.dueDateLabel,
                    lessonContent = pack.lessonContent,
                    maxPoints = pack.maxPoints,
                    externalSource = "BA_CW_HW"
                )
                if (addRes.isSuccess) importedCount++
            }
            _feedbackMessage.value = "Added $importedCount BA CW/HW items (${division.shortLabel}) to ${classroom.title}!"
            _isMutating.value = false
        }
    }

    fun joinFromBaCodeOrInvite(rawUrlOrCode: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val parsed = BaCwHwClient.parseBaJoinLink(rawUrlOrCode)
        if (parsed.classIdOrCode.isBlank() && parsed.baCourseCode.isBlank()) {
            _feedbackMessage.value = "Paste a BA CW/HW code (e.g., BA-MS-101), Class ID, or livebaclass:// join link."
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            repository.joinClassroomByBaCode(
                profile = profile,
                classIdOrCode = parsed.classIdOrCode,
                baCourseCode = parsed.baCourseCode
            ).onSuccess { joinedId ->
                _selectedClassId.value = joinedId
                _feedbackMessage.value = "Joined classroom via BA CW/HW invite!"
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Could not join classroom."
            }
            _isMutating.value = false
        }
    }

    fun saveDailyProgress(entry: DailyProgressEntry) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.upsertDailyProgress(classroom, profile.uid, entry)
                .onSuccess { _feedbackMessage.value = "Saved Daily Progress for ${entry.studentName}." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to save progress." }
        }
    }

    fun createAssessment(
        title: String,
        description: String,
        proctorEnabled: Boolean,
        durationMinutes: Long,
        questions: List<QuizQuestion>
    ) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.createAssessment(classroom, profile.uid, title, description, proctorEnabled, durationMinutes, questions)
                .onSuccess { _feedbackMessage.value = "Assessment '$title' published." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to create assessment." }
        }
    }

    fun startAssessment(quiz: AssessmentQuiz) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val classroom = selectedClassroom.value ?: return
        _activeQuiz.value = quiz
        if (quiz.proctorEnabled || classroom.proctorModeActive || classroom.screenShareProctorRequired) {
            viewModelScope.launch {
                val event = "${nowTime()} • Entered proctored assessment: ${quiz.title}"
                repository.upsertStudentProctorSession(
                    classroom = classroom,
                    studentProfile = profile,
                    assessment = quiz,
                    status = ProctorStatus.ACTIVE,
                    tabSwitchCount = 0L,
                    focusLossCount = 0L,
                    copyPasteCount = 0L,
                    recentEvents = listOf(event),
                    screenShareProctored = false,
                    screenShareViolationCount = 0L
                )
            }
        }
    }

    fun exitAssessment() {
        _activeQuiz.value = null
    }

    fun recordProctorEvent(
        eventLabel: String,
        isTabSwitch: Boolean = false,
        isFocusLoss: Boolean = false,
        isCopyPaste: Boolean = false,
        isScreenShareViolation: Boolean = false,
        screenShareProctored: Boolean? = null
    ) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val classroom = selectedClassroom.value ?: return
        val quiz = _activeQuiz.value ?: return
        if (profile.hasStaffControl) return
        val currentSession = (proctorSessionsState.value as? UiState.Success)
            ?.data?.firstOrNull { it.studentUid == profile.uid }
        if (currentSession?.testLocked == true) return

        val nextTab = (currentSession?.tabSwitchCount ?: 0L) + if (isTabSwitch) 1L else 0L
        val nextFocus = (currentSession?.focusLossCount ?: 0L) + if (isFocusLoss) 1L else 0L
        val nextCopy = (currentSession?.copyPasteCount ?: 0L) + if (isCopyPaste) 1L else 0L
        val nextScreenShareViolations = (currentSession?.screenShareViolationCount ?: 0L) +
            if (isScreenShareViolation) 1L else 0L
        val nextScreenProctored = screenShareProctored ?: (currentSession?.screenShareProctored ?: false)
        val totalViolations = nextTab + nextFocus + nextCopy + nextScreenShareViolations
        val nextStatus = when {
            totalViolations >= 3L || isCopyPaste || isScreenShareViolation -> ProctorStatus.FLAGGED
            totalViolations >= 1L -> ProctorStatus.TAB_SWITCHED
            else -> ProctorStatus.ACTIVE
        }
        val stampedEvent = "${nowTime()} • $eventLabel"
        val events = (currentSession?.recentEvents.orEmpty() + stampedEvent).takeLast(30)

        viewModelScope.launch {
            repository.upsertStudentProctorSession(
                classroom = classroom,
                studentProfile = profile,
                assessment = quiz,
                status = nextStatus,
                tabSwitchCount = nextTab,
                focusLossCount = nextFocus,
                copyPasteCount = nextCopy,
                recentEvents = events,
                screenShareProctored = nextScreenProctored,
                screenShareViolationCount = nextScreenShareViolations
            )
        }
    }

    fun submitAssessment(scorePercent: Long) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val classroom = selectedClassroom.value ?: return
        val quiz = _activeQuiz.value ?: return
        val currentSession = (proctorSessionsState.value as? UiState.Success)
            ?.data?.firstOrNull { it.studentUid == profile.uid }

        viewModelScope.launch {
            val events = (currentSession?.recentEvents.orEmpty() + "${nowTime()} • Submitted ($scorePercent%)").takeLast(30)
            repository.upsertStudentProctorSession(
                classroom = classroom,
                studentProfile = profile,
                assessment = quiz,
                status = ProctorStatus.SUBMITTED,
                tabSwitchCount = currentSession?.tabSwitchCount ?: 0L,
                focusLossCount = currentSession?.focusLossCount ?: 0L,
                copyPasteCount = currentSession?.copyPasteCount ?: 0L,
                recentEvents = events,
                submittedScore = scorePercent,
                screenShareProctored = currentSession?.screenShareProctored ?: false,
                screenShareViolationCount = currentSession?.screenShareViolationCount ?: 0L
            ).onSuccess {
                _feedbackMessage.value = "Assessment submitted! Score: $scorePercent%"
                _activeQuiz.value = null
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Submission blocked."
            }
        }
    }

    fun sendProctorWarning(studentUid: String, warning: String) {
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.sendProctorWarning(classroom.id, studentUid, warning)
                .onSuccess { _feedbackMessage.value = "Warning sent to student." }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun setProctorTestLocked(studentUid: String, locked: Boolean) {
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.setProctorTestLocked(classroom.id, studentUid, locked)
                .onSuccess {
                    _feedbackMessage.value = if (locked) "Test locked for student." else "Test unlocked."
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun enrollStudentEmail(email: String) {
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.enrollStudentEmail(classroom, email)
                .onSuccess {
                    _feedbackMessage.value = "Enrolled ${email.trim().lowercase()}. Classes sync automatically on sign-in."
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Invalid email address." }
        }
    }

    fun enrollStudentEmailsBulk(rawEmails: String) {
        val classroom = selectedClassroom.value ?: return
        val emails = parseEmailList(rawEmails)
        if (emails.isEmpty()) {
            _feedbackMessage.value = "Enter one or more valid student email addresses."
            return
        }
        viewModelScope.launch {
            if (emails.size == 1) {
                repository.enrollStudentEmail(classroom, emails.first())
                    .onSuccess {
                        _feedbackMessage.value = "Invited ${emails.first()}. Course syncs automatically on sign-in."
                    }
                    .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Invalid email address." }
            } else {
                repository.enrollStudentEmails(classroom, emails)
                    .onSuccess { count ->
                        _feedbackMessage.value = "Invited $count student${if (count == 1) "" else "s"} to ${classroom.title}. Courses sync automatically on sign-in."
                    }
                    .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Unable to enroll student emails." }
            }
        }
    }

    fun updateRosterStudentRole(
        studentEmail: String,
        newRole: UserRole,
        studentUid: String = ""
    ) {
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.updateStudentClassRole(classroom, studentEmail, newRole, studentUid)
                .onSuccess {
                    _feedbackMessage.value = when (newRole) {
                        UserRole.CLASS_ASSISTANT -> "Promoted $studentEmail to Class Assistant (Perk Active)!"
                        UserRole.TEACHER -> "Updated $studentEmail to Co-Teacher."
                        else -> "Updated $studentEmail role to ${newRole.displayName}."
                    }
                }
                .onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: "Failed to update student role."
                }
        }
    }

    fun submitParentLinkRequest(studentIdentifier: String, classCodeOrId: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.createParentLinkRequest(profile, studentIdentifier, classCodeOrId)
                .onSuccess { _feedbackMessage.value = "Parent link request sent for Teacher/Admin approval." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Could not submit link request." }
        }
    }

    fun resolveParentLinkRequest(request: ParentLinkRequest, approved: Boolean) {
        viewModelScope.launch {
            repository.resolveParentLinkRequest(request, approved)
                .onSuccess {
                    _feedbackMessage.value = if (approved) {
                        "Approved ${request.parentName} for ${request.classTitle}."
                    } else {
                        "Declined request from ${request.parentName}."
                    }
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun enterLiveClassroom() {
        val classroom = selectedClassroom.value ?: return
        enterLiveClassroomFor(classroom.id)
    }

    fun enterLiveClassroomFor(classId: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val allClasses = (classroomsState.value as? UiState.Success)?.data.orEmpty()
        val targetClass = allClasses.firstOrNull { it.id == classId } ?: return
        if (targetClass.classLocked && !profile.hasStaffControl) {
            _feedbackMessage.value = "This class is locked by the teacher."
            return
        }
        if (profile.uid in targetClass.kickedLiveUids && !profile.hasStaffControl) {
            _feedbackMessage.value = "You were removed from this live room by the teacher."
            return
        }
        val prevLiveId = _activeLiveClassId.value
        if (_isInLiveRoom.value && prevLiveId != null && prevLiveId != classId) {
            viewModelScope.launch {
                repository.leaveLiveSession(prevLiveId, profile.uid)
            }
        }
        _selectedClassId.value = classId
        _activeLiveClassId.value = classId
        _isLiveMinimized.value = false
        _isInLiveRoom.value = true
        if (profile.hasStaffControl && !targetClass.liveSessionActive) {
            viewModelScope.launch {
                repository.setLiveSessionActive(targetClass, true, profile.name)
            }
        }
    }

    fun minimizeLiveClassroom() {
        if (_isInLiveRoom.value) {
            _isLiveMinimized.value = true
        }
    }

    fun resumeLiveClassroom() {
        val liveId = _activeLiveClassId.value ?: selectedClassroom.value?.id ?: return
        _selectedClassId.value = liveId
        _isLiveMinimized.value = false
        _isInLiveRoom.value = true
    }

    fun leaveLiveClassroom() {
        val profile = (profileState.value as? UiState.Success)?.data
        val allClasses = (classroomsState.value as? UiState.Success)?.data.orEmpty()
        val classroom = allClasses.firstOrNull { it.id == _activeLiveClassId.value } ?: selectedClassroom.value
        _isInLiveRoom.value = false
        _isLiveMinimized.value = false
        _activeLiveClassId.value = null
        if (profile != null && classroom != null) {
            viewModelScope.launch {
                if (classroom.screenShareActive && classroom.screenSharePresenterUid == profile.uid) {
                    repository.setScreenShareState(classroom, false, "", "", "", "", "")
                }
                repository.leaveLiveSession(classroom.id, profile.uid)
            }
        }
    }

    fun endLiveSessionForAll() {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val allClasses = (classroomsState.value as? UiState.Success)?.data.orEmpty()
        val classroom = allClasses.firstOrNull { it.id == _activeLiveClassId.value } ?: selectedClassroom.value ?: return
        _isInLiveRoom.value = false
        _isLiveMinimized.value = false
        _activeLiveClassId.value = null
        viewModelScope.launch {
            if (classroom.screenShareActive) {
                repository.setScreenShareState(classroom, false, "", "", "", "", "")
            }
            repository.leaveLiveSession(classroom.id, profile.uid)
            repository.setLiveSessionActive(classroom, false, "")
                .onSuccess { _feedbackMessage.value = "Ended live class session." }
        }
    }

    fun syncLivePresence(
        cameraEnabled: Boolean,
        micMuted: Boolean,
        handRaised: Boolean,
        speaking: Boolean,
        reaction: String,
        cameraComplianceStatus: String = if (cameraEnabled) "ACTIVE" else "OFF"
    ) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val classroom = activeLiveClassroom.value ?: selectedClassroom.value ?: return
        if (!_isInLiveRoom.value) return
        viewModelScope.launch {
            repository.joinOrUpdateLiveParticipant(
                classroom = classroom,
                profile = profile,
                cameraEnabled = cameraEnabled,
                micMuted = micMuted,
                handRaised = handRaised,
                speaking = speaking,
                reaction = reaction,
                cameraComplianceStatus = cameraComplianceStatus
            )
        }
    }

    fun setParticipantMicMuted(participantUid: String, muted: Boolean, lowerHand: Boolean = false) {
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.setParticipantMicMuted(classroom.id, participantUid, muted, lowerHand)
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun muteAllLiveStudents() {
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.muteAllLiveStudents(classroom)
                .onSuccess { _feedbackMessage.value = "Muted all student microphones." }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun createPoll(question: String, options: List<String>) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.createPoll(classroom, profile.uid, question, options)
                .onSuccess { _feedbackMessage.value = "Live poll launched!" }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun votePoll(poll: LivePoll, optionIndex: Int) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.votePoll(classroom.id, poll, profile.uid, optionIndex)
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun closePoll(pollId: String) {
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.closePoll(classroom.id, pollId)
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun toggleClassLocked(locked: Boolean) {
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.toggleClassLocked(classroom.id, locked)
                .onSuccess {
                    _feedbackMessage.value = if (locked) {
                        "Class locked — new students cannot enter."
                    } else {
                        "Class unlocked for student entry."
                    }
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun toggleWhiteboardLocked(locked: Boolean) {
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.toggleWhiteboardLocked(classroom.id, locked)
                .onSuccess {
                    _feedbackMessage.value = if (locked) "Whiteboard locked for students." else "Whiteboard unlocked."
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun toggleStudentScreenShareAllowed(allowed: Boolean) {
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.toggleStudentScreenShareAllowed(classroom.id, allowed)
                .onSuccess {
                    _feedbackMessage.value = if (allowed) "Students allowed to share screen." else "Screen share restricted to staff."
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun toggleScreenShareProctorRequired(required: Boolean) {
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.toggleScreenShareProctorRequired(classroom.id, required)
                .onSuccess {
                    _feedbackMessage.value = if (required) {
                        "Screen-Share Proctor Mode ON — students are prompted to share screen during assessments & live room."
                    } else {
                        "Screen-Share Proctor requirement turned OFF."
                    }
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun setSpotlightParticipant(uid: String) {
        val classroom = selectedClassroom.value ?: return
        val next = if (classroom.spotlightUid == uid) "" else uid
        viewModelScope.launch {
            repository.setSpotlightParticipant(classroom.id, next)
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun callOnStudent(participantUid: String) {
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.setSpotlightParticipant(classroom.id, participantUid)
            repository.setParticipantMicMuted(classroom.id, participantUid, muted = false, lowerHand = true)
            _feedbackMessage.value = "Student spotlighted and unmuted."
        }
    }

    fun lowerAllHands() {
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.lowerAllHands(classroom)
                .onSuccess { _feedbackMessage.value = "Lowered all raised hands." }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun startLessonTimer(minutes: Int) {
        val classroom = selectedClassroom.value ?: return
        val endMs = if (minutes > 0) System.currentTimeMillis() + minutes * 60_000L else 0L
        viewModelScope.launch {
            repository.setLessonTimer(classroom.id, endMs)
                .onSuccess {
                    _feedbackMessage.value = if (minutes > 0) "Started ${minutes}-minute focus timer." else "Lesson timer cleared."
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun startScreenShare(mode: String, title: String, body: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.setScreenShareState(
                classroom = classroom,
                active = true,
                presenterUid = profile.uid,
                presenterName = profile.name,
                mode = mode,
                title = title,
                body = body
            ).onSuccess {
                _feedbackMessage.value = "Screen sharing started."
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Unable to share screen."
            }
        }
    }

    fun stopScreenShare() {
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.setScreenShareState(
                classroom = classroom,
                active = false,
                presenterUid = "",
                presenterName = "",
                mode = "",
                title = "",
                body = ""
            ).onSuccess {
                _feedbackMessage.value = "Screen sharing stopped."
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage
            }
        }
    }

    fun markAttendance(
        studentEmail: String,
        studentName: String,
        studentUid: String,
        status: AttendanceStatus
    ) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.markAttendance(
                classroom = classroom,
                studentEmail = studentEmail,
                studentName = studentName,
                studentUid = studentUid,
                status = status,
                markedByUid = profile.uid
            ).onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to update attendance." }
        }
    }

    fun selfCheckInPresent() {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.markAttendance(
                classroom = classroom,
                studentEmail = profile.email,
                studentName = profile.name,
                studentUid = profile.uid,
                status = AttendanceStatus.PRESENT,
                markedByUid = profile.uid
            ).onSuccess { _feedbackMessage.value = "Checked in Present for ${classroom.title}!" }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Check-in failed." }
        }
    }

    fun markAllPresent() {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val classroom = selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.markAllEnrolledPresent(classroom, profile.uid)
                .onSuccess { _feedbackMessage.value = "Marked all enrolled students Present." }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun toggleForceStudentCameras(forced: Boolean) {
        val classroom = activeLiveClassroom.value ?: selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.toggleForceStudentCameras(classroom.id, forced)
                .onSuccess {
                    _feedbackMessage.value = if (forced) {
                        "Force Student Cameras ON — students are prompted to keep cameras on."
                    } else {
                        "Class-wide forced camera requirement turned OFF."
                    }
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun setStudentCameraForced(classroom: Classroom, studentUid: String, forced: Boolean) {
        viewModelScope.launch {
            repository.setStudentCameraForced(classroom, studentUid, forced)
                .onSuccess {
                    _feedbackMessage.value = if (forced) {
                        "Camera requirement enabled for student."
                    } else {
                        "Camera requirement cleared for student."
                    }
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Unable to update camera requirement." }
        }
    }

    fun toggleStudentChatMuted(classroom: Classroom, studentUid: String, muted: Boolean) {
        viewModelScope.launch {
            repository.toggleStudentChatMuted(classroom, studentUid, muted)
                .onSuccess {
                    _feedbackMessage.value = if (muted) "Student placed on chat timeout." else "Student chat restored."
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun kickLiveParticipant(classroom: Classroom, participantUid: String, kicked: Boolean = true) {
        viewModelScope.launch {
            repository.kickLiveParticipant(classroom, participantUid, kicked)
                .onSuccess {
                    _feedbackMessage.value = if (kicked) "Removed participant from live session." else "Restored participant live access."
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun toggleReactionsLocked(locked: Boolean) {
        val classroom = activeLiveClassroom.value ?: selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.toggleReactionsLocked(classroom.id, locked)
                .onSuccess {
                    _feedbackMessage.value = if (locked) "Reactions & hand-raise locked." else "Reactions & hand-raise unlocked."
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun toggleAutoMuteOnJoin(autoMute: Boolean) {
        val classroom = activeLiveClassroom.value ?: selectedClassroom.value ?: return
        viewModelScope.launch {
            repository.toggleAutoMuteOnJoin(classroom.id, autoMute)
                .onSuccess {
                    _feedbackMessage.value = if (autoMute) "Auto-Mute on Join enabled." else "Auto-Mute on Join disabled."
                }
                .onFailure { _feedbackMessage.value = it.localizedMessage }
        }
    }

    fun awardBayaanBucks(
        classroom: Classroom,
        toUid: String,
        toName: String,
        toEmail: String,
        amount: Long,
        reason: String
    ) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isMutating.value = true
            repository.awardBayaanBucks(
                classroom = classroom,
                staffProfile = profile,
                toUid = toUid,
                toName = toName,
                toEmail = toEmail,
                amount = amount,
                reason = reason
            ).onSuccess {
                _feedbackMessage.value = "Awarded $amount Bayaan Bucks to $toName!"
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Failed to award Bayaan Bucks."
            }
            _isMutating.value = false
        }
    }

    fun awardWholeClassBayaanBucks(classroom: Classroom, amount: Long, reason: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val emails = classroom.enrolledEmails
        if (emails.isEmpty()) {
            _feedbackMessage.value = "Enroll students in ${classroom.title} first."
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            var count = 0
            emails.forEachIndexed { idx, email ->
                val studentUid = classroom.studentUids.getOrNull(idx).orEmpty()
                val res = repository.awardBayaanBucks(
                    classroom = classroom,
                    staffProfile = profile,
                    toUid = studentUid,
                    toName = email.substringBefore("@").replaceFirstChar { it.uppercase() },
                    toEmail = email,
                    amount = amount,
                    reason = reason.ifBlank { "Whole class reward in ${classroom.title}" }
                )
                if (res.isSuccess) count++
            }
            _feedbackMessage.value = "Awarded $amount Bayaan Bucks to $count enrolled students!"
            _isMutating.value = false
        }
    }

    fun donateBayaanBucks(
        classroom: Classroom,
        toUid: String,
        toName: String,
        toEmail: String,
        amount: Long,
        reason: String
    ) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val currentBalance = calculateBalanceFor(profile)
        if (amount <= 0L || amount > currentBalance) {
            _feedbackMessage.value = "Insufficient Bayaan Bucks balance ($currentBalance available)."
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            repository.donateBayaanBucks(
                classroom = classroom,
                fromProfile = profile,
                toUid = toUid,
                toName = toName,
                toEmail = toEmail,
                amount = amount,
                reason = reason
            ).onSuccess {
                _feedbackMessage.value = "Donated $amount Bayaan Bucks to $toName!"
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Donation failed."
            }
            _isMutating.value = false
        }
    }

    fun redeemBayaanBucksReward(classroom: Classroom, rewardTitle: String, cost: Long) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val currentBalance = calculateBalanceFor(profile)
        if (cost <= 0L || cost > currentBalance) {
            _feedbackMessage.value = "Need $cost Bayaan Bucks to redeem '$rewardTitle'."
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            repository.redeemBayaanBucksReward(
                classroom = classroom,
                studentProfile = profile,
                rewardTitle = rewardTitle,
                cost = cost
            ).onSuccess {
                _feedbackMessage.value = "Redeemed '$rewardTitle' for $cost Bayaan Bucks!"
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Redeem failed."
            }
            _isMutating.value = false
        }
    }

    fun calculateBalanceFor(profile: UserProfile): Long {
        val txs = (bucksTransactionsState.value as? UiState.Success)?.data.orEmpty()
        return calculateBalance(profile.uid, profile.email, txs)
    }

    fun calculateBalance(uid: String, email: String, txs: List<BayaanBucksTx>): Long {
        val normalizedEmail = email.trim().lowercase()
        var total = 0L
        txs.forEach { tx ->
            val isRecipient = (uid.isNotBlank() && tx.toUid == uid) ||
                (normalizedEmail.isNotBlank() && tx.toEmail.equals(normalizedEmail, ignoreCase = true))
            val isSender = uid.isNotBlank() && tx.fromUid == uid
            when (tx.parsedType) {
                BucksTxType.AWARD -> if (isRecipient) total += tx.amount
                BucksTxType.DONATE -> {
                    if (isRecipient) total += tx.amount
                    if (isSender) total -= tx.amount
                }
                BucksTxType.REDEEM -> if (isSender) total -= tx.amount
            }
        }
        return total.coerceAtLeast(0L)
    }

    fun updateAccountProfile(
        name: String,
        institutionName: String,
        dailyProgressEnabled: Boolean,
        linkedStudentEmail: String
    ) {
        val current = (profileState.value as? UiState.Success)?.data ?: return
        val cleanName = name.trim()
        if (cleanName.length < 2) {
            _feedbackMessage.value = "Display name must be at least 2 characters."
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            repository.saveUserProfile(
                uid = current.uid,
                name = cleanName,
                email = current.email,
                role = current.parsedRole,
                institutionName = institutionName.trim().ifBlank { "Bayaan Academy" },
                dailyProgressEnabled = dailyProgressEnabled,
                linkedStudentEmail = linkedStudentEmail.trim().lowercase()
            ).onSuccess {
                _feedbackMessage.value = "Account settings saved!"
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Unable to update account settings."
            }
            _isMutating.value = false
        }
    }

    fun autoAssignBreakoutPods(roomCount: Int) {
        val count = roomCount.coerceIn(2, 4)
        val participants = (liveParticipantsState.value as? UiState.Success)?.data.orEmpty()
        val studentsFirst = participants.filter { !it.hasStaffControl }.ifEmpty { participants }
        val pods = (1..count).map { idx ->
            LiveBreakoutPod(id = "pod_$idx", title = "Breakout Pod $idx")
        }.toMutableList()

        studentsFirst.forEachIndexed { idx, p ->
            val targetIdx = idx % count
            val pod = pods[targetIdx]
            pods[targetIdx] = pod.copy(
                memberUids = pod.memberUids + p.uid,
                memberNames = pod.memberNames + (p.uid to p.name)
            )
        }
        _breakoutPodsState.value = pods
        _feedbackMessage.value = "Assigned ${studentsFirst.size} participant(s) across $count breakout pods."
    }

    fun moveBreakoutParticipant(uid: String, displayName: String, targetPodId: String) {
        val current = _breakoutPodsState.value
        if (current.isEmpty()) return
        val updated = current.map { pod ->
            val cleanedUids = pod.memberUids.filterNot { it == uid }
            val cleanedNames = pod.memberNames - uid
            if (pod.id == targetPodId) {
                pod.copy(
                    memberUids = cleanedUids + uid,
                    memberNames = cleanedNames + (uid to displayName)
                )
            } else {
                pod.copy(memberUids = cleanedUids, memberNames = cleanedNames)
            }
        }
        _breakoutPodsState.value = updated
        val targetTitle = updated.firstOrNull { it.id == targetPodId }?.title ?: "Pod"
        _feedbackMessage.value = "Moved $displayName to $targetTitle."
    }

    fun toggleBreakoutSelfSelect(enabled: Boolean) {
        _breakoutSelfSelectState.value = enabled
        _feedbackMessage.value = if (enabled) {
            "Students can now switch Breakout Pods freely."
        } else {
            "Breakout Pods locked to teacher assignments."
        }
    }

    fun joinBreakoutPod(podId: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        if (!_breakoutSelfSelectState.value && !profile.hasStaffControl) {
            _feedbackMessage.value = "Breakout pod switching is locked by the teacher."
            return
        }
        moveBreakoutParticipant(profile.uid, profile.name, podId)
    }

    fun startBreakoutTimer(minutes: Int) {
        val endMs = if (minutes > 0) System.currentTimeMillis() + minutes * 60_000L else 0L
        _breakoutTimerEndMs.value = endMs
        _feedbackMessage.value = if (minutes > 0) {
            "Breakout countdown set for ${minutes}m."
        } else {
            "Breakout timer cleared."
        }
    }

    fun closeAllBreakoutPods() {
        _breakoutPodsState.value = emptyList()
        _breakoutTimerEndMs.value = 0L
        _feedbackMessage.value = "Pulled all participants back to the Main Room."
    }

    fun createStaffOrParentMeeting(
        title: String,
        isParentMeeting: Boolean,
        inviteEmailsRaw: String,
        notes: String
    ) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        if (!profile.hasStaffControl) {
            _feedbackMessage.value = "Only teachers or admins can start new meetings."
            return
        }
        val cleanTitle = title.trim()
        if (cleanTitle.length < 2) {
            _feedbackMessage.value = "Meeting title must be at least 2 characters."
            return
        }
        val tag = if (isParentMeeting) "[PARENT_MEETING]" else "[STAFF_MEETING]"
        val desc = buildString {
            append(tag)
            append(" ")
            append(notes.trim().ifBlank {
                if (isParentMeeting) "Parent–Teacher live conference room" else "Faculty & staff planning sync"
            })
        }
        val emails = inviteEmailsRaw.split(',', ';', '\n', ' ')
            .map { it.trim().lowercase() }
            .filter { it.contains("@") }
            .distinct()

        viewModelScope.launch {
            _isMutating.value = true
            repository.createClassroom(
                ownerProfile = profile,
                title = cleanTitle,
                description = desc,
                channelType = ChannelType.GENERAL_CHAT,
                dailyProgressEnabled = false,
                division = CourseDivision.ALL,
                baCourseCode = ""
            ).onSuccess { newId ->
                val allClasses = (classroomsState.value as? UiState.Success)?.data.orEmpty()
                val created = allClasses.firstOrNull { it.id == newId }
                if (created != null && emails.isNotEmpty()) {
                    repository.enrollStudentEmails(created, emails)
                }
                _selectedClassId.value = newId
                _activeLiveClassId.value = newId
                _isLiveMinimized.value = false
                _isInLiveRoom.value = true
                if (created != null) {
                    repository.setLiveSessionActive(created, true, profile.name)
                }
                _feedbackMessage.value = "Started live meeting '$cleanTitle'."
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "Could not start meeting."
            }
            _isMutating.value = false
        }
    }

    private fun nowTime(): String =
        SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())

    private fun <T> Flow<UiState<T>>.unwrapErrors(label: String): Flow<UiState<T>> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing $label", root)
            emit(UiState.Error(root.message ?: "Failed to observe $label"))
        }

    private companion object {
        const val TAG = "AcademyVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
