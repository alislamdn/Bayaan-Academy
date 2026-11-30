package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ScreenShare
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import android.content.Context
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AttendanceRecord
import com.example.data.model.ChannelType
import com.example.data.model.Classroom
import com.example.data.model.CourseDivision
import com.example.data.model.LivePoll
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.beta.BAYAAN_CODING_AND_STUDY_TIPS
import com.example.data.beta.BetaLabPreferences
import com.example.data.schedule.AcademyScheduleHelper
import com.example.data.schedule.AcademyScheduleStatus
import com.example.ui.components.DivisionBadgeChip
import com.example.ui.components.JumuahScheduleBanner
import com.example.ui.components.RoleBadgeChip
import com.example.ui.components.StudentDashboardCard
import com.example.ui.components.computeStudentDashboardMetrics
import com.example.ui.components.openSafeExternalUri
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AppDisplayMode
import com.example.ui.theme.AppThemePalette
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.Slate600
import com.example.ui.theme.ThemePreferences
import com.example.ui.viewmodel.AcademyViewModel
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import com.example.data.model.ClassworkItem
import com.example.data.model.ClassworkType
import com.example.ui.components.isClassLogEntry
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcademyWorkspaceScreen(
    viewModel: AcademyViewModel,
    profile: UserProfile,
    onSwitchDemoRole: ((UserRole) -> Unit)?,
    onSignOut: () -> Unit,
    isAuthenticatedSession: Boolean = !viewModel.isDemoMode
) {
    val classroomsState by viewModel.classroomsState.collectAsStateWithLifecycle()
    val selectedClassroom by viewModel.selectedClassroom.collectAsStateWithLifecycle()
    val activeLiveClassroom by viewModel.activeLiveClassroom.collectAsStateWithLifecycle()
    val selectedTabIndex by viewModel.selectedTabIndex.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val classworkState by viewModel.classworkState.collectAsStateWithLifecycle()
    val submissionsState by viewModel.submissionsState.collectAsStateWithLifecycle()
    val progressState by viewModel.progressState.collectAsStateWithLifecycle()
    val assessmentsState by viewModel.assessmentsState.collectAsStateWithLifecycle()
    val proctorSessionsState by viewModel.proctorSessionsState.collectAsStateWithLifecycle()
    val parentRequestsState by viewModel.parentRequestsState.collectAsStateWithLifecycle()
    val liveParticipantsState by viewModel.liveParticipantsState.collectAsStateWithLifecycle()
    val pollsState by viewModel.pollsState.collectAsStateWithLifecycle()
    val attendanceState by viewModel.attendanceState.collectAsStateWithLifecycle()
    val bucksTransactionsState by viewModel.bucksTransactionsState.collectAsStateWithLifecycle()
    val selectedDivisionFilter by viewModel.selectedDivisionFilter.collectAsStateWithLifecycle()
    val isInLiveRoom by viewModel.isInLiveRoom.collectAsStateWithLifecycle()
    val isLiveMinimized by viewModel.isLiveMinimized.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val activeQuiz by viewModel.activeQuiz.collectAsStateWithLifecycle()
    val breakoutPods by viewModel.breakoutPodsState.collectAsStateWithLifecycle()
    val breakoutSelfSelect by viewModel.breakoutSelfSelectState.collectAsStateWithLifecycle()
    val breakoutTimerEndMs by viewModel.breakoutTimerEndMs.collectAsStateWithLifecycle()

    var showWorkspaceControlsDialog by remember { mutableStateOf(false) }
    var showWorkspaceOptionsMenu by remember { mutableStateOf(false) }
    var showTutorialDialog by remember { mutableStateOf(false) }
    var showManageAccountDialog by remember { mutableStateOf(false) }
    var showMeetingsDialog by remember { mutableStateOf(false) }
    var showLiveSection by remember { mutableStateOf(false) }
    var showAllCoursesView by remember { mutableStateOf(false) }
    var showBucksCenter by remember { mutableStateOf(false) }
    var showAiTutor by remember { mutableStateOf(false) }
    var aiTutorInitialTab by remember { mutableIntStateOf(0) }
    var showQuestGame by remember { mutableStateOf(false) }
    var showMapsExplorer by remember { mutableStateOf(false) }
    var showDevBetaLab by remember { mutableStateOf(false) }
    var showHelpDeskDialog by remember { mutableStateOf(false) }
    var classworkSubTab by remember { mutableIntStateOf(0) }
    val scheduleStatus = remember { AcademyScheduleHelper.evaluate() }

    val appContext = LocalContext.current.applicationContext
    LaunchedEffect(appContext) {
        BetaLabPreferences.load(appContext)
    }
    val betaFlags by BetaLabPreferences.flags.collectAsStateWithLifecycle()

    var pomodoroRunning by remember { mutableStateOf(false) }
    var pomodoroSecLeft by remember { mutableIntStateOf(25 * 60) }
    LaunchedEffect(pomodoroRunning) {
        if (pomodoroRunning) {
            while (pomodoroRunning && pomodoroSecLeft > 0) {
                delay(1000L)
                pomodoroSecLeft--
            }
            if (pomodoroSecLeft == 0 && pomodoroRunning) {
                pomodoroRunning = false
                viewModel.showFeedback("Focus timer completed! Take a quick stretch.")
            }
        }
    }

    val bucksTransactions = (bucksTransactionsState as? UiState.Success)?.data.orEmpty()
    val currentBucksBalance = viewModel.calculateBalance(profile.uid, profile.email, bucksTransactions)

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val currentQuiz = activeQuiz
    val currentClass = selectedClassroom

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(currentClass?.lessonTimerEndMs) {
        val endMs = currentClass?.lessonTimerEndMs ?: 0L
        if (endMs > 0L) {
            while (System.currentTimeMillis() < endMs + 1000L) {
                nowMs = System.currentTimeMillis()
                delay(1000L)
            }
        }
        nowMs = System.currentTimeMillis()
    }

    // Full-screen Live Video & Voice Classroom Stage (unless minimized to inspect tabs/chat)
    val liveRoomClass = activeLiveClassroom ?: currentClass
    if (isInLiveRoom && !isLiveMinimized && liveRoomClass != null) {
        val participants = (liveParticipantsState as? UiState.Success)?.data.orEmpty()
        val polls = (pollsState as? UiState.Success)?.data.orEmpty()
        val liveMessages = (messagesState as? UiState.Success)?.data.orEmpty()
        LiveClassroomScreen(
            classroom = liveRoomClass,
            profile = profile,
            participants = participants,
            polls = polls,
            messages = liveMessages,
            onSendMessage = viewModel::sendMessage,
            onTogglePinMessage = viewModel::togglePinMessage,
            onSyncPresence = viewModel::syncLivePresence,
            onMuteParticipant = viewModel::setParticipantMicMuted,
            onMuteAllStudents = viewModel::muteAllLiveStudents,
            onCreatePoll = viewModel::createPoll,
            onVotePoll = viewModel::votePoll,
            onClosePoll = viewModel::closePoll,
            onToggleClassLocked = viewModel::toggleClassLocked,
            onToggleWhiteboardLocked = viewModel::toggleWhiteboardLocked,
            onToggleStudentScreenShareAllowed = viewModel::toggleStudentScreenShareAllowed,
            onToggleScreenShareProctor = viewModel::toggleScreenShareProctorRequired,
            onToggleMuteStudentChat = viewModel::toggleMuteChat,
            onToggleForceStudentCameras = viewModel::toggleForceStudentCameras,
            onSetStudentCameraForced = { studentUid, forced ->
                viewModel.setStudentCameraForced(liveRoomClass, studentUid, forced)
            },
            onToggleStudentChatMuted = { studentUid, muted ->
                viewModel.toggleStudentChatMuted(liveRoomClass, studentUid, muted)
            },
            onKickParticipant = { participantUid, kicked ->
                viewModel.kickLiveParticipant(liveRoomClass, participantUid, kicked)
            },
            onToggleReactionsLocked = viewModel::toggleReactionsLocked,
            onToggleAutoMuteOnJoin = viewModel::toggleAutoMuteOnJoin,
            onQuickAwardBucks = { toUid, toName, toEmail, amount, reason ->
                viewModel.awardBayaanBucks(liveRoomClass, toUid, toName, toEmail, amount, reason)
            },
            onSpotlightParticipant = viewModel::setSpotlightParticipant,
            onCallOnStudent = viewModel::callOnStudent,
            onLowerAllHands = viewModel::lowerAllHands,
            onStartLessonTimer = viewModel::startLessonTimer,
            onStartScreenShare = viewModel::startScreenShare,
            onStopScreenShare = viewModel::stopScreenShare,
            onFeedback = viewModel::showFeedback,
            onMinimize = viewModel::minimizeLiveClassroom,
            onEndSessionForAll = viewModel::endLiveSessionForAll,
            onLeaveRoom = viewModel::leaveLiveClassroom,
            breakoutPods = breakoutPods,
            breakoutSelfSelect = breakoutSelfSelect,
            breakoutTimerEndMs = breakoutTimerEndMs,
            onAutoAssignBreakoutPods = viewModel::autoAssignBreakoutPods,
            onMoveBreakoutParticipant = viewModel::moveBreakoutParticipant,
            onToggleBreakoutSelfSelect = viewModel::toggleBreakoutSelfSelect,
            onJoinBreakoutPod = viewModel::joinBreakoutPod,
            onStartBreakoutTimer = viewModel::startBreakoutTimer,
            onCloseBreakoutPods = viewModel::closeAllBreakoutPods,
            onSaveTranscriptToLog = { title, body ->
                val todayLabel = SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date())
                viewModel.addClasswork(
                    title = title,
                    description = "Live Classroom Transcript",
                    itemType = ClassworkType.RESOURCE,
                    resourceUrl = "",
                    dueDateLabel = todayLabel,
                    lessonContent = body,
                    maxPoints = 10L,
                    resourceCategory = "Class Log"
                )
            }
        )
        return
    }

    // If Student is taking a Proctored Quiz, render full-screen Proctored Assessment
    if (currentQuiz != null && currentClass != null) {
        val liveSessions = (proctorSessionsState as? UiState.Success)?.data.orEmpty()
        val mySession = liveSessions.firstOrNull { it.studentUid == profile.uid }
        ProctoredQuizSessionScreen(
            quiz = currentQuiz,
            classroomProctorActive = currentClass.proctorModeActive,
            screenShareProctorRequired = currentClass.screenShareProctorRequired,
            liveSession = mySession,
            onRecordProctorEvent = viewModel::recordProctorEvent,
            onSubmitScore = viewModel::submitAssessment,
            onExit = viewModel::exitAssessment
        )
        return
    }

    val classrooms = (classroomsState as? UiState.Success)?.data.orEmpty()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpandedWidth = maxWidth >= 840.dp
        val drawerState = rememberDrawerState(DrawerValue.Closed)
        val scope = rememberCoroutineScope()

        val sidebarContent: @Composable () -> Unit = {
            SidebarDrawerContent(
                profile = profile,
                classrooms = classrooms,
                selectedClassId = currentClass?.id,
                selectedDivisionFilter = selectedDivisionFilter,
                showAllCoursesView = showAllCoursesView,
                showBucksCenter = showBucksCenter,
                bayaanBucksBalance = currentBucksBalance,
                isDemoMode = viewModel.isDemoMode,
                onSelectClass = { id ->
                    showLiveSection = false
                    showAllCoursesView = false
                    showBucksCenter = false
                    showAiTutor = false
                    showQuestGame = false
                    showMapsExplorer = false
                    showDevBetaLab = false
                    viewModel.selectClass(id)
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                },
                onSelectDivisionFilter = viewModel::setDivisionFilter,
                onOpenAllCourses = {
                    showLiveSection = false
                    showAllCoursesView = true
                    showBucksCenter = false
                    showAiTutor = false
                    showQuestGame = false
                    showMapsExplorer = false
                    showDevBetaLab = false
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                },
                onOpenBucksCenter = {
                    showLiveSection = false
                    showBucksCenter = true
                    showAllCoursesView = false
                    showAiTutor = false
                    showQuestGame = false
                    showMapsExplorer = false
                    showDevBetaLab = false
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                },
                onJoinLiveForClass = { id ->
                    showLiveSection = false
                    showAllCoursesView = false
                    showBucksCenter = false
                    showAiTutor = false
                    showQuestGame = false
                    showMapsExplorer = false
                    showDevBetaLab = false
                    viewModel.enterLiveClassroomFor(id)
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                },
                onCreateMultipleCourses = { courses, emailsRaw ->
                    showLiveSection = false
                    showAllCoursesView = false
                    showBucksCenter = false
                    viewModel.createMultipleCourses(courses, emailsRaw)
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                },
                onImportStarterPack = { division, emailsRaw ->
                    showLiveSection = false
                    showAllCoursesView = false
                    showBucksCenter = false
                    viewModel.importStarterDivisionCourses(division, emailsRaw)
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                },
                onJoinFromBaCode = { input ->
                    showLiveSection = false
                    showAllCoursesView = false
                    showBucksCenter = false
                    viewModel.joinFromBaCodeOrInvite(input)
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                },
                onSwitchDemoRole = onSwitchDemoRole,
                onSignOut = onSignOut,
                showAiTutor = showAiTutor,
                showQuestGame = showQuestGame,
                showMapsExplorer = showMapsExplorer,
                onOpenAiTutor = {
                    aiTutorInitialTab = 0
                    showLiveSection = false
                    showAiTutor = true
                    showQuestGame = false
                    showMapsExplorer = false
                    showBucksCenter = false
                    showAllCoursesView = false
                    showDevBetaLab = false
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                },
                onOpenLiveVoice = {
                    aiTutorInitialTab = 1
                    showLiveSection = false
                    showAiTutor = true
                    showQuestGame = false
                    showMapsExplorer = false
                    showBucksCenter = false
                    showAllCoursesView = false
                    showDevBetaLab = false
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                },
                onOpenQuestGame = {
                    showLiveSection = false
                    showQuestGame = true
                    showAiTutor = false
                    showMapsExplorer = false
                    showBucksCenter = false
                    showAllCoursesView = false
                    showDevBetaLab = false
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                },
                onOpenMapsExplorer = {
                    showLiveSection = false
                    showMapsExplorer = true
                    showAiTutor = false
                    showQuestGame = false
                    showBucksCenter = false
                    showAllCoursesView = false
                    showDevBetaLab = false
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                },
                onOpenManageAccount = {
                    showManageAccountDialog = true
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                },
                onOpenMeetings = {
                    showMeetingsDialog = true
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                },
                showLiveSection = showLiveSection,
                onOpenLiveSection = {
                    showLiveSection = true
                    showAllCoursesView = false
                    showBucksCenter = false
                    showAiTutor = false
                    showQuestGame = false
                    showMapsExplorer = false
                    showDevBetaLab = false
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                },
                showDevBetaLab = showDevBetaLab,
                onOpenDevBetaLab = {
                    showDevBetaLab = true
                    showLiveSection = false
                    showAllCoursesView = false
                    showBucksCenter = false
                    showAiTutor = false
                    showQuestGame = false
                    showMapsExplorer = false
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                },
                onOpenHelpDesk = {
                    showHelpDeskDialog = true
                    if (!isExpandedWidth) scope.launch { drawerState.close() }
                }
            )
        }

        if (showAiTutor) {
            BayaanAiTutorScreen(
                selectedClassroom = currentClass,
                initialModeTab = aiTutorInitialTab,
                onClose = { showAiTutor = false }
            )
            return@BoxWithConstraints
        }

        if (showQuestGame) {
            BayaanQuestGameScreen(
                studentName = profile.name,
                onClose = { showQuestGame = false }
            )
            return@BoxWithConstraints
        }

        if (showMapsExplorer) {
            BayaanMapsScreen(
                onClose = { showMapsExplorer = false }
            )
            return@BoxWithConstraints
        }

        if (showDevBetaLab) {
            DevBetaLabScreen(
                profile = profile,
                classroomsCount = classrooms.size,
                divisionLabel = selectedDivisionFilter.code,
                onClose = { showDevBetaLab = false }
            )
            return@BoxWithConstraints
        }

        if (showBucksCenter) {
            BayaanBucksCenterScreen(
                profile = profile,
                classrooms = classrooms,
                selectedClassroom = currentClass,
                transactions = bucksTransactions,
                currentBalance = currentBucksBalance,
                isMutating = isMutating,
                onAwardBucks = viewModel::awardBayaanBucks,
                onAwardWholeClass = viewModel::awardWholeClassBayaanBucks,
                onDonateBucks = viewModel::donateBayaanBucks,
                onRedeemReward = viewModel::redeemBayaanBucksReward,
                onClose = { showBucksCenter = false }
            )
            return@BoxWithConstraints
        }

        val workspaceScaffold: @Composable () -> Unit = {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        navigationIcon = {
                            if (!isExpandedWidth) {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.size(48.dp).testTag("open_sidebar_button")
                                ) {
                                    Icon(Icons.Rounded.Menu, contentDescription = "Open Classes Sidebar")
                                }
                            }
                        },
                        title = {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = when {
                                            showLiveSection -> "Live Hub"
                                            showAllCoursesView -> "All Courses"
                                            else -> currentClass?.title ?: "Live BA class"
                                        },
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    RoleBadgeChip(role = profile.parsedRole, isOwner = profile.isAcademyOwner())
                                }
                                if (!showLiveSection && !showAllCoursesView && currentClass?.description?.isNotBlank() == true) {
                                    Text(
                                        text = currentClass.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Slate600,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        },
                        actions = {
                            if (viewModel.isDemoMode) {
                                Surface(
                                    color = EmeraldContainer,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.padding(end = 8.dp)
                                ) {
                                    Text(
                                        text = "DEMO",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldDeep,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (currentClass != null) {
                                val isEntryLocked = currentClass.classLocked && !profile.hasStaffControl
                                Button(
                                    onClick = viewModel::enterLiveClassroom,
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = when {
                                            isEntryLocked -> AmberContainer
                                            currentClass.liveSessionActive -> EmeraldPrimary
                                            else -> EmeraldContainer
                                        },
                                        contentColor = when {
                                            isEntryLocked -> AmberWarning
                                            currentClass.liveSessionActive -> PureWhite
                                            else -> EmeraldDeep
                                        }
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    modifier = Modifier
                                        .height(40.dp)
                                        .testTag("join_live_room_button")
                                ) {
                                    Icon(
                                        imageVector = if (isEntryLocked) Icons.Rounded.Lock else Icons.Rounded.Videocam,
                                        contentDescription = if (isEntryLocked) "Class Locked" else "Join Video & Voice Class",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = when {
                                            isEntryLocked -> "Locked"
                                            currentClass.liveSessionActive -> "Live"
                                            scheduleStatus.isFridayNoClass -> if (profile.hasStaffControl) "Extra" else "No Class"
                                            else -> "Video"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Box {
                                IconButton(
                                    onClick = { showWorkspaceOptionsMenu = true },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("workspace_options_menu_button")
                                ) {
                                    Icon(
                                        imageVector = if (currentClass?.classLocked == true && profile.hasStaffControl) Icons.Rounded.Lock else Icons.Rounded.MoreVert,
                                        contentDescription = "Workspace Options",
                                        tint = if (currentClass?.classLocked == true && profile.hasStaffControl) AmberWarning else EmeraldDeep
                                    )
                                }
                                DropdownMenu(
                                    expanded = showWorkspaceOptionsMenu,
                                    onDismissRequest = { showWorkspaceOptionsMenu = false }
                                ) {
                                    if (currentClass != null && profile.hasStaffControl) {
                                        DropdownMenuItem(
                                            text = { Text("Classroom Controls") },
                                            leadingIcon = { Icon(Icons.Rounded.Tune, contentDescription = null) },
                                            onClick = {
                                                showWorkspaceOptionsMenu = false
                                                showWorkspaceControlsDialog = true
                                            },
                                            modifier = Modifier.testTag("workspace_class_controls_button")
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Manage Account & Themes") },
                                        leadingIcon = { Icon(Icons.Rounded.ManageAccounts, contentDescription = null) },
                                        onClick = {
                                            showWorkspaceOptionsMenu = false
                                            showManageAccountDialog = true
                                        },
                                        modifier = Modifier.testTag("options_manage_account_button")
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Live Hub & Transcripts") },
                                        leadingIcon = { Icon(Icons.Rounded.Videocam, contentDescription = null) },
                                        onClick = {
                                            showWorkspaceOptionsMenu = false
                                            showLiveSection = true
                                            showAllCoursesView = false
                                        },
                                        modifier = Modifier.testTag("options_live_section_button")
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Live Meetings & Conferences") },
                                        leadingIcon = { Icon(Icons.Rounded.Groups, contentDescription = null) },
                                        onClick = {
                                            showWorkspaceOptionsMenu = false
                                            showMeetingsDialog = true
                                        },
                                        modifier = Modifier.testTag("options_meetings_button")
                                    )
                                    DropdownMenuItem(
                                        text = { Text("All Courses") },
                                        leadingIcon = { Icon(Icons.Rounded.GridView, contentDescription = null) },
                                        onClick = {
                                            showWorkspaceOptionsMenu = false
                                            showLiveSection = false
                                            showAllCoursesView = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Dev & Beta Lab") },
                                        leadingIcon = { Icon(Icons.Rounded.Science, contentDescription = null, tint = EmeraldPrimary) },
                                        onClick = {
                                            showWorkspaceOptionsMenu = false
                                            showDevBetaLab = true
                                        },
                                        modifier = Modifier.testTag("options_dev_beta_button")
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Help Desk & Contact BA") },
                                        leadingIcon = { Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = EmeraldPrimary) },
                                        onClick = {
                                            showWorkspaceOptionsMenu = false
                                            showHelpDeskDialog = true
                                        },
                                        modifier = Modifier.testTag("options_help_desk_button")
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Portal Tutorial") },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null) },
                                        onClick = {
                                            showWorkspaceOptionsMenu = false
                                            showTutorialDialog = true
                                        },
                                        modifier = Modifier.testTag("options_tutorial_button")
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Sign Out", color = RoseDanger) },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = RoseDanger) },
                                        onClick = {
                                            showWorkspaceOptionsMenu = false
                                            onSignOut()
                                        }
                                    )
                                }
                            }
                        }
                    )
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Dedicated, generously spaced Studio & Tools Bar (keeps AI well separated from Options & Menu)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (betaFlags.compactUiEnabled) 10.dp else 16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = if (betaFlags.compactUiEnabled) 4.dp else 8.dp)
                        ) {
                            Surface(
                                onClick = {
                                    showLiveSection = !showLiveSection
                                    showAllCoursesView = false
                                },
                                color = if (showLiveSection) EmeraldPrimary else EmeraldContainer,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("topbar_live_section_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Videocam,
                                        contentDescription = "Open Live Hub",
                                        tint = if (showLiveSection) PureWhite else EmeraldPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    val liveCount = classrooms.count { it.liveSessionActive }
                                    Text(
                                        text = if (liveCount > 0) "Live Hub ($liveCount)" else "Live Hub",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (showLiveSection) PureWhite else EmeraldDeep
                                    )
                                }
                            }
                            if (profile.parsedRole != UserRole.PARENT) {
                                Surface(
                                    onClick = { showBucksCenter = true },
                                    color = AmberContainer,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("topbar_bucks_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    ) {
                                        Icon(Icons.Rounded.MonetizationOn, contentDescription = "Bayaan Bucks Center", tint = AmberWarning, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (profile.hasStaffControl) "Award Bucks" else "$currentBucksBalance BB",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = EmeraldDeep
                                        )
                                    }
                                }
                            }
                            Surface(
                                onClick = {
                                    aiTutorInitialTab = 0
                                    showAiTutor = true
                                },
                                color = EmeraldContainer,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("topbar_ai_tutor_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "Open Bayaan AI & Live Voice", tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Bayaan AI",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldDeep
                                    )
                                }
                            }
                            Surface(
                                onClick = { showQuestGame = true },
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("topbar_quest_game_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                ) {
                                    Icon(Icons.Rounded.SportsEsports, contentDescription = "Play Noor Quest Game", tint = EmeraldDeep, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Noor Quest",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = EmeraldDeep
                                    )
                                }
                            }
                            Surface(
                                onClick = { showMapsExplorer = true },
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("topbar_maps_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                ) {
                                    Icon(Icons.Rounded.Map, contentDescription = "Open Campus & World Map", tint = EmeraldDeep, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Campus Map",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = EmeraldDeep
                                    )
                                }
                            }
                            Surface(
                                onClick = { showHelpDeskDialog = true },
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("topbar_help_desk_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                ) {
                                    Icon(Icons.Rounded.SupportAgent, contentDescription = "Open Bayaan Help Desk", tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Help Desk",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = EmeraldDeep
                                    )
                                }
                            }
                            Surface(
                                onClick = { showDevBetaLab = true },
                                color = EmeraldContainer.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("topbar_dev_beta_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                ) {
                                    Icon(Icons.Rounded.Science, contentDescription = "Open Dev and Beta Lab", tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Dev & Beta",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldDeep
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    if (betaFlags.devTelemetryEnabled || betaFlags.focusPomodoroEnabled || betaFlags.zenFocusModeEnabled || betaFlags.dailyStudyTipEnabled) {
                        var tipIndex by remember { mutableIntStateOf(0) }
                        Surface(
                            color = EmeraldContainer.copy(alpha = 0.35f),
                            modifier = Modifier.fillMaxWidth().testTag("beta_hud_strip")
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (betaFlags.devTelemetryEnabled || betaFlags.focusPomodoroEnabled || betaFlags.zenFocusModeEnabled) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 4.dp)
                                    ) {
                                        if (betaFlags.devTelemetryEnabled) {
                                            val liveCount = classrooms.count { it.liveSessionActive }
                                            Text(
                                                text = "HUD • Classes $liveCount/${classrooms.size} • ${if (viewModel.isDemoMode) "Demo" else "Cloud"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = EmeraldDeep,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        } else if (betaFlags.zenFocusModeEnabled) {
                                            Text(
                                                text = "Zen Focus Active • Calm study pacing enabled",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = EmeraldDeep,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        } else {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                        if (betaFlags.focusPomodoroEnabled) {
                                            val mins = (pomodoroSecLeft / 60).toString().padStart(2, '0')
                                            val secs = (pomodoroSecLeft % 60).toString().padStart(2, '0')
                                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = "$mins:$secs",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = EmeraldDeep
                                            )
                                            IconButton(
                                                onClick = { pomodoroRunning = !pomodoroRunning },
                                                modifier = Modifier.size(48.dp).testTag("beta_pomodoro_toggle")
                                            ) {
                                                Icon(
                                                    imageVector = if (pomodoroRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                    contentDescription = if (pomodoroRunning) "Pause focus timer" else "Start focus timer",
                                                    tint = EmeraldPrimary
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    pomodoroRunning = false
                                                    pomodoroSecLeft = 25 * 60
                                                },
                                                modifier = Modifier.size(48.dp).testTag("beta_pomodoro_reset")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.RestartAlt,
                                                    contentDescription = "Reset focus timer",
                                                    tint = Slate600
                                                )
                                            }
                                        }
                                    }
                                }
                                if (betaFlags.dailyStudyTipEnabled && BAYAAN_CODING_AND_STUDY_TIPS.isNotEmpty()) {
                                    val tip = BAYAAN_CODING_AND_STUDY_TIPS[tipIndex % BAYAAN_CODING_AND_STUDY_TIPS.size]
                                    Surface(
                                        onClick = { tipIndex += 1 },
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                                        modifier = Modifier.fillMaxWidth().testTag("daily_study_tip_banner")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(14.dp))
                                            Text(
                                                text = tip,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EmeraldDeep,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "Next →",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = EmeraldPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }

                    if (isInLiveRoom && isLiveMinimized && activeLiveClassroom != null) {
                        val activeLive = activeLiveClassroom!!
                        Surface(
                            color = EmeraldPrimary,
                            contentColor = PureWhite,
                            modifier = Modifier.fillMaxWidth().testTag("minimized_live_banner")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "ACTIVE MEETING: ${activeLive.title}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Tap Return to re-open video stage without dropping",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PureWhite.copy(alpha = 0.9f)
                                    )
                                }
                                Button(
                                    onClick = viewModel::resumeLiveClassroom,
                                    colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = EmeraldDeep),
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    modifier = Modifier.height(38.dp).testTag("return_to_live_button")
                                ) {
                                    Icon(Icons.Rounded.OpenInFull, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Return", fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                IconButton(
                                    onClick = viewModel::leaveLiveClassroom,
                                    modifier = Modifier.size(40.dp).testTag("leave_minimized_live_button")
                                ) {
                                    Icon(Icons.Rounded.CallEnd, contentDescription = "Leave meeting", tint = PureWhite)
                                }
                            }
                        }
                    }

                    if (classroomsState is UiState.Loading) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else if (showLiveSection) {
                        val cwLogs = (classworkState as? UiState.Success)?.data.orEmpty().filter { isClassLogEntry(it) }
                        LiveSectionScreen(
                            profile = profile,
                            classrooms = classrooms,
                            savedTranscriptLogs = cwLogs,
                            onJoinLiveForClass = { id ->
                                showLiveSection = false
                                viewModel.enterLiveClassroomFor(id)
                            },
                            onOpenMeetings = { showMeetingsDialog = true },
                            onOpenCourse = { id ->
                                showLiveSection = false
                                viewModel.selectClass(id)
                            },
                            onFeedback = viewModel::showFeedback,
                            onBackToCourse = { showLiveSection = false }
                        )
                    } else if (showAllCoursesView) {
                        AllCoursesOverview(
                            classrooms = classrooms.filter { it.parsedChannelType == ChannelType.CLASS },
                            selectedDivisionFilter = selectedDivisionFilter,
                            onSelectDivisionFilter = viewModel::setDivisionFilter,
                            profile = profile,
                            scheduleStatus = scheduleStatus,
                            onOpenCourse = { id ->
                                showAllCoursesView = false
                                viewModel.selectClass(id)
                            },
                            onJoinLiveForClass = { id ->
                                showAllCoursesView = false
                                viewModel.enterLiveClassroomFor(id)
                            },
                            onCreateStarterDivision = { div ->
                                showAllCoursesView = false
                                viewModel.importStarterDivisionCourses(div)
                            }
                        )
                    } else if (currentClass == null) {
                        EmptyClassroomDashboard(
                            profile = profile,
                            onCreateStarterDivision = { div ->
                                viewModel.importStarterDivisionCourses(div)
                            }
                        )
                    } else {
                        val liveParticipants = (liveParticipantsState as? UiState.Success)?.data.orEmpty()
                        val polls = (pollsState as? UiState.Success)?.data.orEmpty()
                        val remainingSec = ((currentClass.lessonTimerEndMs - nowMs) / 1000L).coerceAtLeast(0L)

                        if (currentClass.classLocked || remainingSec > 0L) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                if (currentClass.classLocked) {
                                    Surface(
                                        color = AmberContainer,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (profile.hasStaffControl) {
                                                    "Class Locked (tap controls to unlock)"
                                                } else {
                                                    "Class Locked by Instructor"
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = AmberWarning,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                if (remainingSec > 0L) {
                                    Surface(
                                        color = EmeraldContainer,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = EmeraldDeep, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = String.format(Locale.US, "%02d:%02d", remainingSec / 60, remainingSec % 60),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = EmeraldDeep
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (currentClass.liveSessionActive) {
                            Surface(
                                color = EmeraldContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Surface(color = RoseDanger, shape = RoundedCornerShape(50)) {
                                        Text(
                                            text = "LIVE",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = PureWhite,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "Live Video & Voice Class Active",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = EmeraldDeep,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (currentClass.screenShareActive) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Icon(
                                                    Icons.AutoMirrored.Rounded.ScreenShare,
                                                    contentDescription = "Screen Share Active",
                                                    tint = EmeraldPrimary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = buildString {
                                                if (currentClass.liveHostName.isNotBlank()) {
                                                    append("Host: ${currentClass.liveHostName} • ")
                                                }
                                                append("${liveParticipants.size} active")
                                                if (currentClass.screenShareActive) {
                                                    append(" • Screen Shared")
                                                }
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Slate600
                                        )
                                    }
                                    val isEntryLocked = currentClass.classLocked && !profile.hasStaffControl
                                    Button(
                                        onClick = viewModel::enterLiveClassroom,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isEntryLocked) AmberContainer else EmeraldPrimary,
                                            contentColor = if (isEntryLocked) AmberWarning else PureWhite
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(40.dp).testTag("banner_join_live_button")
                                    ) {
                                        Text(
                                            text = if (isEntryLocked) "Locked" else "Join Room",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        if (scheduleStatus.isFridayNoClass) {
                            JumuahScheduleBanner(
                                scheduleStatus = scheduleStatus,
                                onOpenAsyncCwHw = {
                                    classworkSubTab = 0
                                    viewModel.selectTab(1)
                                }
                            )
                        }

                        if (profile.parsedRole.isStudentOrAssistant) {
                            val appContext = LocalContext.current
                            val studentPrefs = remember(appContext) {
                                appContext.getSharedPreferences("bayaan_student_prefs", Context.MODE_PRIVATE)
                            }
                            var targetGradePct by remember(profile.uid, studentPrefs) {
                                val saved = studentPrefs.getInt("target_grade_${profile.uid}", -1)
                                mutableStateOf(if (saved in 50..100) saved else null)
                            }
                            val classworkList = (classworkState as? UiState.Success)?.data.orEmpty()
                            val submissionsList = (submissionsState as? UiState.Success)?.data.orEmpty()
                            val proctorList = (proctorSessionsState as? UiState.Success)?.data.orEmpty()
                            val dashboardMetrics = remember(profile.uid, profile.email, classworkList, submissionsList, proctorList) {
                                computeStudentDashboardMetrics(
                                    studentUid = profile.uid,
                                    studentEmail = profile.email,
                                    classworkItems = classworkList,
                                    submissions = submissionsList,
                                    proctorSessions = proctorList
                                )
                            }
                            val allClassrooms = (classroomsState as? UiState.Success)?.data.orEmpty()
                            StudentDashboardCard(
                                classroom = currentClass,
                                metrics = dashboardMetrics,
                                bayaanBucksBalance = currentBucksBalance,
                                targetGradePct = targetGradePct,
                                onSetTargetGrade = { nextTarget ->
                                    targetGradePct = nextTarget
                                    if (nextTarget != null) {
                                        studentPrefs.edit().putInt("target_grade_${profile.uid}", nextTarget).apply()
                                    } else {
                                        studentPrefs.edit().remove("target_grade_${profile.uid}").apply()
                                    }
                                },
                                scheduleStatus = scheduleStatus,
                                currentProfile = profile,
                                isAuthenticatedSession = isAuthenticatedSession,
                                isDemoMode = viewModel.isDemoMode,
                                bucksTransactions = bucksTransactions,
                                studentClassrooms = allClassrooms,
                                onOpenBucksCenter = { showBucksCenter = true },
                                onOpenCwHw = {
                                    classworkSubTab = 0
                                    viewModel.selectTab(1)
                                },
                                onOpenClassLog = {
                                    classworkSubTab = 3
                                    viewModel.selectTab(1)
                                }
                            )
                        } else if (profile.parsedRole == UserRole.PARENT) {
                            val classworkList = (classworkState as? UiState.Success)?.data.orEmpty()
                            val submissionsList = (submissionsState as? UiState.Success)?.data.orEmpty()
                            val proctorList = (proctorSessionsState as? UiState.Success)?.data.orEmpty()
                            val attList = (attendanceState as? UiState.Success)?.data.orEmpty()
                            val linkedEmail = profile.linkedStudentEmail.trim().lowercase()
                            val childMetrics = remember(linkedEmail, classworkList, submissionsList, proctorList) {
                                computeStudentDashboardMetrics(
                                    studentUid = "",
                                    studentEmail = linkedEmail,
                                    classworkItems = classworkList,
                                    submissions = submissionsList.filter { s ->
                                        linkedEmail.isBlank() || s.studentEmail.trim().lowercase() == linkedEmail
                                    },
                                    proctorSessions = proctorList.filter { ps ->
                                        linkedEmail.isBlank() || ps.studentEmail.trim().lowercase() == linkedEmail
                                    }
                                )
                            }
                            val childAtt = remember(linkedEmail, attList) {
                                attList.filter { a ->
                                    linkedEmail.isBlank() || a.studentEmail.trim().lowercase() == linkedEmail
                                }
                            }
                            val childAnnouncements = remember(classrooms, currentClass) {
                                buildList {
                                    classrooms
                                        .filter { it.parsedChannelType == ChannelType.ANNOUNCEMENTS || it.pinnedAnnouncementText.isNotBlank() }
                                        .forEach { c ->
                                            val text = c.pinnedAnnouncementText.trim()
                                            if (text.isNotBlank()) {
                                                add("${c.title}: $text")
                                            }
                                        }
                                }.distinct()
                            }
                            val liveParentMeetings = remember(classrooms) {
                                classrooms.filter { c ->
                                    c.liveSessionActive ||
                                        c.description.contains("[PARENT_MEETING]") ||
                                        c.title.contains("Parent", ignoreCase = true)
                                }
                            }
                            ParentGuardianSummaryCard(
                                studentEmail = profile.linkedStudentEmail,
                                overallGradePct = childMetrics.overallGradePct,
                                missingCount = childMetrics.upcomingDeadlines.size,
                                presentCount = childAtt.count { it.status.equals("PRESENT", ignoreCase = true) },
                                lateCount = childAtt.count { it.status.equals("LATE", ignoreCase = true) },
                                absentCount = childAtt.count { it.status.equals("ABSENT", ignoreCase = true) },
                                childAnnouncements = childAnnouncements,
                                activeMeetings = liveParentMeetings,
                                onJoinLiveMeeting = { classId -> viewModel.enterLiveClassroomFor(classId) }
                            )
                        }

                        ClassroomTabsContent(
                            classroom = currentClass,
                            profile = profile,
                            scheduleStatus = scheduleStatus,
                            selectedTabIndex = selectedTabIndex,
                            onSelectTab = viewModel::selectTab,
                            classworkSubTab = classworkSubTab,
                            onSelectClassworkSubTab = { classworkSubTab = it },
                            messagesState = messagesState,
                            classworkState = classworkState,
                            submissionsState = submissionsState,
                            progressState = progressState,
                            assessmentsState = assessmentsState,
                            proctorSessionsState = proctorSessionsState,
                            parentRequestsState = parentRequestsState,
                            attendanceState = attendanceState,
                            activePoll = polls.firstOrNull { it.active },
                            viewModel = viewModel
                        )
                    }
                }
            }
        }

        if (showWorkspaceControlsDialog && currentClass != null && profile.hasStaffControl) {
            ClassControlsDialog(
                classroom = currentClass,
                onDismiss = { showWorkspaceControlsDialog = false },
                onToggleClassLocked = viewModel::toggleClassLocked,
                onToggleMuteStudentChat = viewModel::toggleMuteChat,
                onToggleWhiteboardLocked = viewModel::toggleWhiteboardLocked,
                onToggleStudentScreenShare = viewModel::toggleStudentScreenShareAllowed,
                onToggleScreenShareProctor = viewModel::toggleScreenShareProctorRequired,
                onToggleForceStudentCameras = viewModel::toggleForceStudentCameras,
                onToggleReactionsLocked = viewModel::toggleReactionsLocked,
                onToggleAutoMuteOnJoin = viewModel::toggleAutoMuteOnJoin,
                onStartLessonTimer = viewModel::startLessonTimer
            )
        }

        if (showTutorialDialog) {
            PortalTutorialDialog(
                role = profile.parsedRole,
                onDismiss = { showTutorialDialog = false },
                onOpenGradebook = {
                    showTutorialDialog = false
                    viewModel.selectTab(1)
                    classworkSubTab = 4
                }
            )
        }

        if (showManageAccountDialog) {
            ManageAccountDialog(
                profile = profile,
                onDismiss = { showManageAccountDialog = false },
                onSaveProfile = { name, inst, daily, linked ->
                    viewModel.updateAccountProfile(name, inst, daily, linked)
                    showManageAccountDialog = false
                },
                onOpenBucksCenter = {
                    showManageAccountDialog = false
                    showBucksCenter = true
                }
            )
        }

        if (showMeetingsDialog) {
            MeetingsDialog(
                profile = profile,
                classrooms = classrooms,
                onDismiss = { showMeetingsDialog = false },
                onJoinMeeting = { id ->
                    showMeetingsDialog = false
                    viewModel.enterLiveClassroomFor(id)
                },
                onCreateMeeting = { title, isParent, emailsRaw, notes ->
                    showMeetingsDialog = false
                    viewModel.createStaffOrParentMeeting(title, isParent, emailsRaw, notes)
                }
            )
        }

        if (showHelpDeskDialog) {
            HelpDeskContactDialog(
                onDismiss = { showHelpDeskDialog = false },
                onCopied = { msg -> viewModel.showFeedback(msg) }
            )
        }

        if (isExpandedWidth) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.width(288.dp).fillMaxHeight()) {
                    sidebarContent()
                }
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    workspaceScaffold()
                }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(modifier = Modifier.width(300.dp)) {
                        sidebarContent()
                    }
                }
            ) {
                workspaceScaffold()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClassroomTabsContent(
    classroom: Classroom,
    profile: UserProfile,
    scheduleStatus: AcademyScheduleStatus,
    selectedTabIndex: Int,
    onSelectTab: (Int) -> Unit,
    classworkSubTab: Int,
    onSelectClassworkSubTab: (Int) -> Unit,
    messagesState: UiState<List<com.example.data.model.ChatMessage>>,
    classworkState: UiState<List<com.example.data.model.ClassworkItem>>,
    submissionsState: UiState<List<com.example.data.model.ClassworkSubmission>>,
    progressState: UiState<List<com.example.data.model.DailyProgressEntry>>,
    assessmentsState: UiState<List<com.example.data.model.AssessmentQuiz>>,
    proctorSessionsState: UiState<List<com.example.data.model.ProctorSession>>,
    parentRequestsState: UiState<List<com.example.data.model.ParentLinkRequest>>,
    attendanceState: UiState<List<AttendanceRecord>>,
    activePoll: LivePoll?,
    viewModel: AcademyViewModel
) {
    val tabTitles = listOf("Live Chat", "Classwork", "Proctor", "Roster")
    val tabIcons = listOf(
        Icons.AutoMirrored.Rounded.Chat,
        Icons.AutoMirrored.Rounded.Assignment,
        Icons.Rounded.Shield,
        Icons.Rounded.Groups
    )

    PrimaryTabRow(
        selectedTabIndex = selectedTabIndex,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = EmeraldPrimary
    ) {
        tabTitles.forEachIndexed { idx, label ->
            Tab(
                selected = selectedTabIndex == idx,
                onClick = { onSelectTab(idx) },
                icon = { Icon(tabIcons[idx], contentDescription = null, modifier = Modifier.size(18.dp)) },
                text = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("workspace_tab_$idx")
            )
        }
    }

    when (selectedTabIndex) {
        0 -> LiveMessagingTab(
            classroom = classroom,
            profile = profile,
            messagesState = messagesState,
            activePoll = activePoll,
            onSendMessage = viewModel::sendMessage,
            onSendVoiceNote = viewModel::sendVoiceNote,
            onTogglePin = viewModel::togglePinMessage,
            onToggleMuteStudentChat = viewModel::toggleMuteChat,
            onVotePoll = viewModel::votePoll,
            onClosePoll = viewModel::closePoll,
            onFeedback = viewModel::showFeedback
        )
        1 -> ClassworkProgressTab(
            classroom = classroom,
            profile = profile,
            classworkState = classworkState,
            submissionsState = submissionsState,
            progressState = progressState,
            onAddClasswork = viewModel::addClasswork,
            onSubmitClasswork = viewModel::submitClasswork,
            onCompleteLesson = viewModel::completeLesson,
            onGradeSubmission = viewModel::gradeSubmission,
            onUpdateBaCourseLink = viewModel::updateBaCourseLink,
            onImportBaCwHwPack = viewModel::importBaCwHwPack,
            onSaveDailyProgress = viewModel::saveDailyProgress,
            onFeedback = viewModel::showFeedback,
            selectedSubTab = classworkSubTab,
            onSelectSubTab = onSelectClassworkSubTab,
            onAwardBucks = { toUid, toName, toEmail, amount, reason ->
                viewModel.awardBayaanBucks(classroom, toUid, toName, toEmail, amount, reason)
            },
            assessmentsState = assessmentsState,
            proctorSessionsState = proctorSessionsState,
            onUpsertStudentGrade = viewModel::upsertStudentGrade,
            onBulkMarkMissing = viewModel::bulkMarkUnsubmittedMissing
        )
        2 -> ProctorAssessmentsTab(
            classroom = classroom,
            profile = profile,
            assessmentsState = assessmentsState,
            proctorSessionsState = proctorSessionsState,
            onToggleProctorMode = viewModel::toggleProctorMode,
            onToggleScreenShareProctor = viewModel::toggleScreenShareProctorRequired,
            onCreateAssessment = viewModel::createAssessment,
            onStartAssessment = viewModel::startAssessment,
            onSendWarning = viewModel::sendProctorWarning,
            onSetTestLocked = viewModel::setProctorTestLocked
        )
        else -> RosterEnrollmentTab(
            classroom = classroom,
            profile = profile,
            scheduleStatus = scheduleStatus,
            parentRequestsState = parentRequestsState,
            attendanceState = attendanceState,
            onEnrollStudentEmails = viewModel::enrollStudentEmailsBulk,
            onSubmitParentLinkRequest = viewModel::submitParentLinkRequest,
            onResolveParentLink = viewModel::resolveParentLinkRequest,
            onSelfCheckInPresent = viewModel::selfCheckInPresent,
            onMarkAttendance = viewModel::markAttendance,
            onMarkAllPresent = viewModel::markAllPresent,
            onSetStudentCameraForced = { studentUid, forced ->
                viewModel.setStudentCameraForced(classroom, studentUid, forced)
            },
            onAwardStudentBucks = { toUid, toName, toEmail, amount, reason ->
                viewModel.awardBayaanBucks(classroom, toUid, toName, toEmail, amount, reason)
            },
            onUpdateStudentRole = viewModel::updateRosterStudentRole
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AllCoursesOverview(
    classrooms: List<Classroom>,
    selectedDivisionFilter: CourseDivision,
    onSelectDivisionFilter: (CourseDivision) -> Unit,
    profile: UserProfile,
    scheduleStatus: AcademyScheduleStatus,
    onOpenCourse: (String) -> Unit,
    onJoinLiveForClass: (String) -> Unit,
    onCreateStarterDivision: (CourseDivision) -> Unit
) {
    val visibleCourses = if (selectedDivisionFilter == CourseDivision.ALL) {
        classrooms
    } else {
        classrooms.filter { it.parsedDivision == selectedDivisionFilter }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (scheduleStatus.isFridayNoClass) {
            item {
                JumuahScheduleBanner(
                    scheduleStatus = scheduleStatus,
                    modifier = Modifier.padding(horizontal = 0.dp)
                )
            }
        }
        item {
            Surface(
                color = EmeraldContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.GridView, contentDescription = null, tint = EmeraldDeep)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Live BA class Courses (ES / MS / HS / Tahfeez)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldDeep
                            )
                            Text(
                                text = "${visibleCourses.size} course${if (visibleCourses.size == 1) "" else "s"} • Mon–Thu live schedule (Fri Jumu'ah off)",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate600
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CourseDivision.entries.forEach { div ->
                            FilterChip(
                                selected = selectedDivisionFilter == div,
                                onClick = { onSelectDivisionFilter(div) },
                                label = { Text(div.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PureWhite,
                                    selectedLabelColor = EmeraldDeep
                                )
                            )
                        }
                    }
                }
            }
        }

        if (visibleCourses.isEmpty()) {
            item {
                EmptyClassroomDashboard(
                    profile = profile,
                    onCreateStarterDivision = onCreateStarterDivision
                )
            }
        } else {
            items(visibleCourses, key = { it.id }) { course ->
                val isEntryLocked = course.classLocked && !profile.hasStaffControl
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, if (course.liveSessionActive) EmeraldPrimary else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = course.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    DivisionBadgeChip(division = course.parsedDivision)
                                }
                                if (course.description.isNotBlank()) {
                                    Text(
                                        text = course.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Slate600,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (course.liveSessionActive) {
                                Surface(color = RoseDanger, shape = RoundedCornerShape(50)) {
                                    Text(
                                        text = "LIVE",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${course.enrolledEmails.size} enrolled • ID: ${course.id}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate600,
                                modifier = Modifier.weight(1f)
                            )
                            if (course.baCourseCode.isNotBlank()) {
                                Surface(color = EmeraldContainer, shape = RoundedCornerShape(50)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Icon(Icons.Rounded.Link, contentDescription = null, tint = EmeraldDeep, modifier = Modifier.size(12.dp))
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "BA CW/HW ${course.baCourseCode}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = EmeraldDeep
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { onOpenCourse(course.id) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Course")
                            }
                            Button(
                                onClick = { onJoinLiveForClass(course.id) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isEntryLocked) AmberContainer else EmeraldPrimary,
                                    contentColor = if (isEntryLocked) AmberWarning else PureWhite
                                ),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("all_courses_live_${course.id}")
                            ) {
                                Icon(
                                    imageVector = if (isEntryLocked) Icons.Rounded.Lock else Icons.Rounded.Videocam,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        isEntryLocked -> "Locked"
                                        course.liveSessionActive -> "Join Live"
                                        profile.hasStaffControl -> "Start Live"
                                        else -> "Join Live"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyClassroomDashboard(
    profile: UserProfile,
    onCreateStarterDivision: (CourseDivision) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize().padding(28.dp)
    ) {
        Text(
            text = when (profile.parsedRole) {
                UserRole.STUDENT -> "Waiting for Class Enrollment"
                UserRole.PARENT -> "Waiting for Teacher Link Approval"
                else -> "Clean Account — Create Your Courses"
            },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = when (profile.parsedRole) {
                UserRole.STUDENT, UserRole.CLASS_ASSISTANT -> "No demo courses are added to regular accounts. Your classes will appear automatically as soon as your teacher adds ${profile.email} or you enter a BA CW/HW code."
                UserRole.PARENT -> "Once a teacher or admin approves your link request for ${profile.linkedStudentEmail}, classes will appear here."
                else -> "Regular accounts start clean with zero demo classes. Create ES, MS, HS, or Tahfeez courses now or open the sidebar to invite students."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = Slate600
        )
        if (profile.hasStaffControl) {
            Spacer(modifier = Modifier.height(16.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onCreateStarterDivision(CourseDivision.ES) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                    modifier = Modifier.height(48.dp).testTag("empty_create_es_button")
                ) {
                    Text("+ ES Courses")
                }
                Button(
                    onClick = { onCreateStarterDivision(CourseDivision.MS) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                    modifier = Modifier.height(48.dp).testTag("empty_create_ms_button")
                ) {
                    Text("+ MS Courses")
                }
                Button(
                    onClick = { onCreateStarterDivision(CourseDivision.HS) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                    modifier = Modifier.height(48.dp).testTag("empty_create_hs_button")
                ) {
                    Text("+ HS Courses")
                }
                Button(
                    onClick = { onCreateStarterDivision(CourseDivision.TAHFEEZ) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                    modifier = Modifier.height(48.dp).testTag("empty_create_tahfeez_button")
                ) {
                    Text("+ Tahfeez Pack")
                }
            }
        }
    }
}

@Composable
private fun ParentGuardianSummaryCard(
    studentEmail: String,
    overallGradePct: Int?,
    missingCount: Int,
    presentCount: Int,
    lateCount: Int,
    absentCount: Int,
    childAnnouncements: List<String> = emptyList(),
    activeMeetings: List<Classroom> = emptyList(),
    onJoinLiveMeeting: (String) -> Unit = {}
) {
    Surface(
        color = EmeraldContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .testTag("parent_guardian_summary_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Parent Guardian View (Read-Only)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldDeep
                )
                Surface(color = AmberContainer, shape = RoundedCornerShape(50)) {
                    Text(
                        text = "READ-ONLY",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = AmberWarning,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            if (studentEmail.isNotBlank()) {
                Text(
                    text = "Linked Student: $studentEmail",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Overall Grade", style = MaterialTheme.typography.labelSmall, color = Slate600)
                        Text(
                            text = overallGradePct?.let { "$it%" } ?: "Pending",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldDeep
                        )
                    }
                }
                Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Missing Work", style = MaterialTheme.typography.labelSmall, color = Slate600)
                        Text(
                            text = "$missingCount",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (missingCount > 0) RoseDanger else EmeraldPrimary
                        )
                    }
                }
                Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Attendance (30d)", style = MaterialTheme.typography.labelSmall, color = Slate600)
                        Text(
                            text = "${presentCount}P • ${lateCount}L • ${absentCount}A",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldDeep
                        )
                    }
                }
            }

            if (childAnnouncements.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("parent_announcements_box")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Announcements for Your Child",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldDeep
                        )
                        childAnnouncements.take(3).forEach { notice ->
                            Text(
                                text = "• $notice",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (activeMeetings.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Live Meetings & Conferences",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldDeep
                    )
                    activeMeetings.take(3).forEach { meeting ->
                        Button(
                            onClick = { onJoinLiveMeeting(meeting.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(42.dp).testTag("parent_join_meeting_${meeting.id}")
                        ) {
                            Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Join Live: ${meeting.title}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManageAccountDialog(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onSaveProfile: (name: String, institutionName: String, dailyProgressEnabled: Boolean, linkedStudentEmail: String) -> Unit,
    onOpenBucksCenter: () -> Unit
) {
    val context = LocalContext.current
    val themeSettings by ThemePreferences.settings.collectAsStateWithLifecycle()
    var name by remember(profile.uid) { mutableStateOf(profile.name) }
    var linkedEmail by remember(profile.uid) { mutableStateOf(profile.linkedStudentEmail) }
    var dailyProgress by remember(profile.uid) { mutableStateOf(profile.dailyProgressEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.ManageAccounts, contentDescription = null, tint = EmeraldPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Manage Account & Themes", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "${profile.parsedRole.displayName} • ${profile.email}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Slate600
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("manage_account_name_input")
                )
                Surface(
                    color = EmeraldContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "School: Bayaan Academy",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldDeep,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
                if (profile.parsedRole == UserRole.PARENT) {
                    OutlinedTextField(
                        value = linkedEmail,
                        onValueChange = { linkedEmail = it },
                        label = { Text("Linked Student Email") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Daily Progress Tracking", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("Sync daily lesson and recitation updates", style = MaterialTheme.typography.bodySmall, color = Slate600)
                    }
                    Switch(checked = dailyProgress, onCheckedChange = { dailyProgress = it })
                }

                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Color Theme", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppThemePalette.entries.forEach { pal ->
                        FilterChip(
                            selected = themeSettings.palette == pal,
                            onClick = { ThemePreferences.setPalette(context, pal) },
                            label = { Text(pal.badgeLabel) },
                            modifier = Modifier.testTag("theme_palette_${pal.name.lowercase()}")
                        )
                    }
                }

                Text("Display Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppDisplayMode.entries.forEach { mode ->
                        FilterChip(
                            selected = themeSettings.mode == mode,
                            onClick = { ThemePreferences.setMode(context, mode) },
                            label = { Text(mode.displayName) },
                            modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                        )
                    }
                }

                if (profile.parsedRole.isStudentOrAssistant) {
                    OutlinedButton(
                        onClick = onOpenBucksCenter,
                        modifier = Modifier.fillMaxWidth().height(44.dp)
                    ) {
                        Text("Open BA Bucks Bank Vault Security")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveProfile(name, "Bayaan Academy", dailyProgress, linkedEmail) },
                enabled = name.trim().length >= 2,
                modifier = Modifier.testTag("manage_account_save_button")
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MeetingsDialog(
    profile: UserProfile,
    classrooms: List<Classroom>,
    onDismiss: () -> Unit,
    onJoinMeeting: (String) -> Unit,
    onCreateMeeting: (title: String, isParentMeeting: Boolean, inviteEmailsRaw: String, notes: String) -> Unit
) {
    val isStaff = profile.hasStaffControl
    var title by remember { mutableStateOf("") }
    var isParentMeeting by remember { mutableStateOf(true) }
    var inviteEmails by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val meetingRooms = classrooms.filter { c ->
        c.description.contains("[PARENT_MEETING]") ||
            c.description.contains("[STAFF_MEETING]") ||
            c.liveSessionActive
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Groups, contentDescription = null, tint = EmeraldPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Live Meetings & Conferences", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                if (meetingRooms.isNotEmpty()) {
                    Text("Active & Scheduled Rooms", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    meetingRooms.forEach { room ->
                        Surface(
                            color = EmeraldContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(room.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = room.description.ifBlank { "Live room" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Slate600,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = { onJoinMeeting(room.id) },
                                    modifier = Modifier.height(40.dp).testTag("join_meeting_${room.id}")
                                ) {
                                    Text("Join")
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = if (isStaff) "No active meetings yet. Start a Parent or Staff live room below." else "No active meetings right now.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate600
                    )
                }

                if (isStaff) {
                    HorizontalDivider()
                    Text("Start New Live Meeting", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = isParentMeeting,
                            onClick = { isParentMeeting = true },
                            label = { Text("Parent–Teacher") }
                        )
                        FilterChip(
                            selected = !isParentMeeting,
                            onClick = { isParentMeeting = false },
                            label = { Text("Staff Sync") }
                        )
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Meeting Title") },
                        placeholder = { Text(if (isParentMeeting) "e.g., Hassan Family Conference" else "e.g., Weekly Faculty Huddle") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("meeting_title_input")
                    )
                    OutlinedTextField(
                        value = inviteEmails,
                        onValueChange = { inviteEmails = it },
                        label = { Text("Invite Emails (Optional)") },
                        placeholder = { Text("parent@school.edu, teacher@school.edu") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Agenda Notes (Optional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            if (isStaff) {
                Button(
                    onClick = { onCreateMeeting(title, isParentMeeting, inviteEmails, notes) },
                    enabled = title.trim().length >= 2,
                    modifier = Modifier.testTag("start_meeting_button")
                ) {
                    Text("Start Live Room")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PortalTutorialDialog(
    role: UserRole,
    onDismiss: () -> Unit,
    onOpenGradebook: () -> Unit = {}
) {
    val defaultTrack = if (role == UserRole.TEACHER || role == UserRole.ADMIN) "GRADING" else role.name
    var activeTrack by remember { mutableStateOf(defaultTrack) }
    var stepIndex by remember { mutableIntStateOf(0) }

    val trackSteps: List<Pair<String, String>> = when (activeTrack) {
        "GRADING" -> listOf(
            "1. Open Assignment in SpeedGrader" to "Go to Classwork -> BA CW/HW and tap SpeedGrader on any assignment card, or tap any student's assignment row inside the Gradebook tab.",
            "2. Grade Each Student Individually" to "Use Prev/Next or the top student chips to step through EVERY enrolled student. Inspect written responses or attachments, pick Graded / Late / Missing (0) / Excused, tap % pills or the 4-Pt Rubric (Tajweed, Accuracy, Effort, Adab), and type or tap feedback.",
            "3. Save & Advance + Award Bucks" to "Tap Save & Next → to store the score cleanly and jump immediately to the next student. Award +5 BB bonus bucks or click Mark Unsubmitted Missing (0) in 1 tap.",
            "4. Analyze Gradebook & Share Reports" to "Inside Gradebook, monitor the A–F grade distribution, filter by Needs Grading / Has Missing / Honor Roll, tap any student header to Copy Parent Report, or tap Copy CSV to export."
        )
        UserRole.STUDENT.name -> listOf(
            "1. Live Hub & Transcripts" to "Open Live Hub in the sidebar or top bar to see active classes, conferences, and saved Class Log transcripts.",
            "2. Discord & WhatsApp Live Chat" to "Switch channels (#general, #announcements, #homework-help, #voice-transcripts), quote-reply, star messages, or speed up voice notes.",
            "3. Unified Course Gradebook" to "Open Classwork -> Gradebook to review your overall %, completed/missing counts, BA CW/HW scores, teacher feedback, and Proctored Quiz results.",
            "4. Themes & Bayaan Bucks" to "Customize Emerald/Indigo/Gold/Teal palettes in Manage Account & Themes, and track earned rewards in the Bucks Center."
        )
        UserRole.PARENT.name -> listOf(
            "1. Parent Guardian View & Gradebook" to "See your child's read-only Overall Grade, Missing Work, 30-day Attendance, Announcements, and per-assignment Gradebook breakdown.",
            "2. Live Hub & Conferences" to "Tap Live Hub or Live Meetings to join Parent–Teacher conferences with 1 tap.",
            "3. Themes & Account" to "Customize color theme palettes and High-Contrast or Dark mode from Manage Account & Themes."
        )
        UserRole.CLASS_ASSISTANT.name -> listOf(
            "1. Class Assistant Role" to "Help answer peer questions in #homework-help and model great adab in live rooms.",
            "2. Unified Course Gradebook" to "Open Classwork -> Gradebook to track your own overall %, BA CW/HW scores, and Proctored Quiz results.",
            "3. Help Desk & Bayaan Bucks" to "Tap Help Desk anytime for live BA student support during class hours."
        )
        else -> listOf(
            "1. Live Hub, Recorder & CC" to "Use Live Hub to launch or jump into active classes and conferences; tap CC to record live transcripts or save to Class Log.",
            "2. Next-Gen Live Teaching Tools" to "Use Q&A Queue, Fair Cold-Call, Interactive Flashcard Drill, 1-Click Exit Tickets, Breakout Pods, and Whiteboard Pen/Highlighter.",
            "3. SpeedGrader & Gradebook" to "Switch to the How to Grade tab above for the step-by-step student grading walkthrough, or jump straight to Gradebook.",
            "4. Roster Role Switcher & Divisions" to "In Roster, promote students to Class Assistant or Co-Teacher across ES, MS, HS, and Tahfeez courses."
        )
    }

    val safeStep = trackSteps[stepIndex.coerceIn(0, trackSteps.lastIndex)]

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Live BA class — Interactive Guide",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "GRADING" to "How to Grade",
                        UserRole.STUDENT.name to "Student",
                        UserRole.TEACHER.name to "Teacher",
                        UserRole.PARENT.name to "Parent"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = activeTrack == key,
                            onClick = {
                                activeTrack = key
                                stepIndex = 0
                            },
                            label = { Text(label) }
                        )
                    }
                }
                Surface(
                    color = EmeraldContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Step ${stepIndex + 1} of ${trackSteps.size}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldDeep
                        )
                        Text(safeStep.first, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(safeStep.second, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (stepIndex > 0) {
                    TextButton(onClick = { stepIndex -= 1 }) { Text("Prev") }
                }
                if (stepIndex < trackSteps.lastIndex) {
                    Button(onClick = { stepIndex += 1 }) { Text("Next →") }
                } else {
                    OutlinedButton(onClick = onOpenGradebook) { Text("Open Gradebook") }
                    Button(onClick = onDismiss) { Text("Done", fontWeight = FontWeight.Bold) }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun LiveSectionScreen(
    profile: UserProfile,
    classrooms: List<Classroom>,
    savedTranscriptLogs: List<ClassworkItem>,
    onJoinLiveForClass: (String) -> Unit,
    onOpenMeetings: () -> Unit,
    onOpenCourse: (String) -> Unit,
    onFeedback: (String) -> Unit,
    onBackToCourse: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val classRoomsOnly = classrooms.filter { it.parsedChannelType == ChannelType.CLASS }
    val activeRooms = classRoomsOnly.filter { it.liveSessionActive }
    val meetings = classrooms.filter {
        it.description.contains("[PARENT_MEETING]") || it.description.contains("[STAFF_MEETING]")
    }
    val transcriptLogs = savedTranscriptLogs.filter {
        it.title.contains("Transcript", ignoreCase = true) ||
            it.description.contains("Transcript", ignoreCase = true) ||
            it.lessonContent.contains("Live Transcript", ignoreCase = true)
    }.ifEmpty { savedTranscriptLogs }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().testTag("live_section_screen")
    ) {
        item {
            Surface(
                color = EmeraldContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Videocam, contentDescription = null, tint = EmeraldDeep)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Live Hub & Active Rooms",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldDeep
                            )
                            Text(
                                text = "${activeRooms.size} active live classroom(s) • ${meetings.size} meeting room(s)",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate600
                            )
                        }
                        TextButton(onClick = onBackToCourse, modifier = Modifier.height(48.dp)) {
                            Text("Back")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onOpenMeetings,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("live_hub_meetings_button")
                        ) {
                            Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (profile.hasStaffControl) "Start / Join Meeting" else "Live Meetings")
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "CLASSROOMS & LIVE ROOMS (${classRoomsOnly.size})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Slate600
            )
        }

        items(classRoomsOnly, key = { "livehub_${it.id}" }) { room ->
            val isLockedForStudent = room.classLocked && !profile.hasStaffControl
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, if (room.liveSessionActive) EmeraldPrimary else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (room.liveSessionActive) {
                                Surface(color = RoseDanger, shape = RoundedCornerShape(50), modifier = Modifier.padding(end = 6.dp)) {
                                    Text(
                                        text = "LIVE",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = room.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = if (room.liveSessionActive) {
                                "Host: ${room.liveHostName.ifBlank { "Instructor" }} • Active now"
                            } else {
                                "${room.enrolledEmails.size} enrolled • Ready to open"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate600
                        )
                    }
                    TextButton(onClick = { onOpenCourse(room.id) }, modifier = Modifier.height(48.dp)) {
                        Text("Open")
                    }
                    Button(
                        onClick = { onJoinLiveForClass(room.id) },
                        enabled = !isLockedForStudent,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp).testTag("live_hub_join_${room.id}")
                    ) {
                        Text(
                            text = when {
                                isLockedForStudent -> "Locked"
                                room.liveSessionActive -> "Join Live"
                                profile.hasStaffControl -> "Start Live"
                                else -> "Enter"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (meetings.isNotEmpty()) {
            item {
                Text(
                    text = "PARENT & STAFF CONFERENCES (${meetings.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Slate600
                )
            }
            items(meetings, key = { "livehub_mtg_${it.id}" }) { mtg ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = EmeraldContainer.copy(alpha = 0.35f)),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mtg.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(mtg.description.ifBlank { "Scheduled live conference" }, style = MaterialTheme.typography.bodySmall, color = Slate600)
                        }
                        Button(
                            onClick = { onJoinLiveForClass(mtg.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Join Room")
                        }
                    }
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.HistoryEdu, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "SAVED LIVE TRANSCRIPTS & LOGS (${transcriptLogs.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Slate600
                )
            }
        }

        if (transcriptLogs.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No saved transcripts yet. Open any Live Classroom and tap CC -> Record Live Voice -> Save to Log.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate600,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(transcriptLogs.take(10), key = { "livehub_tr_${it.id}" }) { log ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(log.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(log.dueDateLabel.ifBlank { "Session" }, style = MaterialTheme.typography.labelSmall, color = Slate600)
                            }
                            OutlinedButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString("${log.title}\n${log.lessonContent}"))
                                    onFeedback("Copied transcript log!")
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy transcript", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Copy")
                            }
                        }
                        if (log.lessonContent.isNotBlank()) {
                            Text(
                                text = log.lessonContent,
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate600,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val BA_HELP_DESK_URL =
    "https://portal.bayaanacademy.com/help-desk?_gl=1*16o1lu7*_ga*OTMzODUzODc5LjE3ODg2Mzg5Mjc.*_ga_W0QTF8TBV3*czE3OTU5NTQ3NDUkbzQwJGcwJHQxNzk1OTU0NzQ1JGo2MCRsMCRoMA..*_gcl_au*MTczNDUzNDM0NC4xNzg4NjM4OTI4"
private const val BA_WEBSITE_URL = "https://bayaanacademy.com"
private const val BA_PHONE_DISPLAY = "(813) 489-4089"
private const val BA_PHONE_URI = "tel:8134894089"
private const val BA_INFO_EMAIL = "info@bayaanacademy.com"
private const val BA_SUPPORT_EMAIL = "support@bayaanacademy.com"

@Composable
private fun HelpDeskContactDialog(
    onDismiss: () -> Unit,
    onCopied: (String) -> Unit
) {
    val uriHandler = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = EmeraldPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Bayaan Academy Help Desk", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Need live student tech support during class hours or direct Bayaan Academy contact info?",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600
                )
                Button(
                    onClick = { openSafeExternalUri(uriHandler, BA_HELP_DESK_URL, onCopied) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("help_desk_portal_button")
                ) {
                    Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Bayaan Help Desk", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { openSafeExternalUri(uriHandler, BA_WEBSITE_URL, onCopied) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("help_desk_website_button")
                ) {
                    Icon(Icons.Rounded.Language, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Visit bayaanacademy.com", fontWeight = FontWeight.SemiBold)
                }
                HorizontalDivider()
                Text("Direct Contact", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Surface(
                    color = EmeraldContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Icon(Icons.Rounded.Call, contentDescription = null, tint = EmeraldDeep, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Phone", style = MaterialTheme.typography.labelSmall, color = Slate600)
                            Text(BA_PHONE_DISPLAY, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = EmeraldDeep)
                        }
                        TextButton(
                            onClick = { openSafeExternalUri(uriHandler, BA_PHONE_URI, onCopied) },
                            modifier = Modifier.testTag("help_desk_call_button")
                        ) {
                            Text("Call")
                        }
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(BA_PHONE_DISPLAY))
                            onCopied("Copied $BA_PHONE_DISPLAY")
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy phone number", modifier = Modifier.size(18.dp))
                        }
                    }
                }
                listOf("General Inquiries" to BA_INFO_EMAIL, "Technical Support" to BA_SUPPORT_EMAIL).forEach { (label, email) ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Icon(Icons.Rounded.Email, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(label, style = MaterialTheme.typography.labelSmall, color = Slate600)
                                Text(email, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            }
                            TextButton(onClick = { openSafeExternalUri(uriHandler, "mailto:$email", onCopied) }) {
                                Text("Email")
                            }
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString(email))
                                onCopied("Copied $email")
                            }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy email", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        }
    )
}



