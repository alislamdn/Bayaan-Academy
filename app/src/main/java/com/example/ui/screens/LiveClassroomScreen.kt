package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.ScreenShare
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.StopScreenShare
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BackHand
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.PresentToAll
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ChatMessage
import com.example.data.model.Classroom
import com.example.data.model.LiveParticipant
import com.example.data.model.LivePoll
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.media.AppAudioRouter
import com.example.media.PermissionUtils
import com.example.media.ScreenShareHolder
import com.example.media.ScreenShareService
import com.example.media.micLevelFlow
import com.example.ui.components.RoleBadgeChip
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import com.example.ui.viewmodel.LiveBreakoutPod
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private data class WhiteboardStroke(
    val points: List<Offset>,
    val color: Color
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LiveClassroomScreen(
    classroom: Classroom,
    profile: UserProfile,
    participants: List<LiveParticipant>,
    polls: List<LivePoll>,
    messages: List<ChatMessage>,
    onSendMessage: (String) -> Unit,
    onTogglePinMessage: (ChatMessage) -> Unit,
    onSyncPresence: (cameraEnabled: Boolean, micMuted: Boolean, handRaised: Boolean, speaking: Boolean, reaction: String, cameraComplianceStatus: String) -> Unit,
    onMuteParticipant: (participantUid: String, muted: Boolean, lowerHand: Boolean) -> Unit,
    onMuteAllStudents: () -> Unit,
    onCreatePoll: (question: String, options: List<String>) -> Unit,
    onVotePoll: (poll: LivePoll, optionIndex: Int) -> Unit,
    onClosePoll: (pollId: String) -> Unit,
    onToggleClassLocked: (Boolean) -> Unit,
    onToggleWhiteboardLocked: (Boolean) -> Unit,
    onToggleStudentScreenShareAllowed: (Boolean) -> Unit,
    onToggleScreenShareProctor: (Boolean) -> Unit,
    onToggleMuteStudentChat: (Boolean) -> Unit,
    onToggleForceStudentCameras: (Boolean) -> Unit = {},
    onSetStudentCameraForced: (studentUid: String, forced: Boolean) -> Unit = { _, _ -> },
    onToggleStudentChatMuted: (studentUid: String, muted: Boolean) -> Unit = { _, _ -> },
    onKickParticipant: (participantUid: String, kicked: Boolean) -> Unit = { _, _ -> },
    onToggleReactionsLocked: (Boolean) -> Unit = {},
    onToggleAutoMuteOnJoin: (Boolean) -> Unit = {},
    onQuickAwardBucks: (toUid: String, toName: String, toEmail: String, amount: Long, reason: String) -> Unit = { _, _, _, _, _ -> },
    onSpotlightParticipant: (String) -> Unit,
    onCallOnStudent: (String) -> Unit,
    onLowerAllHands: () -> Unit,
    onStartLessonTimer: (Int) -> Unit,
    onStartScreenShare: (mode: String, title: String, body: String) -> Unit,
    onStopScreenShare: () -> Unit,
    onFeedback: (String) -> Unit,
    onMinimize: () -> Unit,
    onEndSessionForAll: () -> Unit,
    onLeaveRoom: () -> Unit,
    breakoutPods: List<LiveBreakoutPod> = emptyList(),
    breakoutSelfSelect: Boolean = true,
    breakoutTimerEndMs: Long = 0L,
    onAutoAssignBreakoutPods: (Int) -> Unit = {},
    onMoveBreakoutParticipant: (uid: String, displayName: String, targetPodId: String) -> Unit = { _, _, _ -> },
    onToggleBreakoutSelfSelect: (Boolean) -> Unit = {},
    onJoinBreakoutPod: (String) -> Unit = {},
    onStartBreakoutTimer: (Int) -> Unit = {},
    onCloseBreakoutPods: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isStaff = profile.parsedRole.isStaff

    var hasCameraPerm by remember { mutableStateOf(PermissionUtils.hasCamera(context)) }
    var hasAudioPerm by remember { mutableStateOf(PermissionUtils.hasAudio(context)) }

    var speakerEnabled by remember { mutableStateOf(true) }
    var cameraEnabled by remember { mutableStateOf(hasCameraPerm && isStaff) }
    var useFrontCamera by remember { mutableStateOf(true) }
    var micMuted by remember { mutableStateOf(!hasAudioPerm || !isStaff || classroom.autoMuteOnJoin) }
    var handRaised by remember { mutableStateOf(false) }
    var activeReaction by remember { mutableStateOf("") }
    var showWhiteboard by remember { mutableStateOf(false) }
    var showCreatePollDialog by remember { mutableStateOf(false) }
    var showShareScreenDialog by remember { mutableStateOf(false) }
    var showClassControlsDialog by remember { mutableStateOf(false) }
    var showAssistantSheet by remember { mutableStateOf(false) }
    var showBreakoutSheet by remember { mutableStateOf(false) }
    var showPollsSheet by remember { mutableStateOf(true) }
    var showLiveChatSheet by remember { mutableStateOf(false) }
    var seenMessagesCount by remember { mutableIntStateOf(messages.size) }
    val unreadChatCount = (messages.size - seenMessagesCount).coerceAtLeast(0)
    LaunchedEffect(showLiveChatSheet, messages.size) {
        if (showLiveChatSheet) {
            seenMessagesCount = messages.size
        }
    }

    LaunchedEffect(speakerEnabled) {
        AppAudioRouter.enableCommunicationSpeaker(context, speakerOn = speakerEnabled)
    }

    LaunchedEffect(classroom.id) {
        if (speakerEnabled) {
            AppAudioRouter.playClassroomChime(context, "JOIN")
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            AppAudioRouter.restoreAudio(context)
        }
    }

    val strokes = remember { mutableStateListOf<WhiteboardStroke>() }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var brushColor by remember { mutableStateOf(EmeraldLight) }

    val isDeviceCaptureActive by ScreenShareHolder.isDeviceCaptureActive.collectAsStateWithLifecycle()
    val latestScreenBitmap by ScreenShareHolder.latestFrame.collectAsStateWithLifecycle()

    val mediaProjectionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            ScreenShareService.start(context, result.resultCode, result.data!!)
            if (isStaff || classroom.screenShareAllowedForStudents) {
                onStartScreenShare(
                    "DEVICE_SCREEN",
                    "${profile.name}'s Device Screen",
                    "Live mobile screen broadcast active."
                )
            } else {
                onFeedback("Proctor screen capture active on device.")
            }
        } else {
            onFeedback("Screen capture was cancelled.")
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        val mgr = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        mediaProjectionLauncher.launch(mgr.createScreenCaptureIntent())
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasCameraPerm = grants[Manifest.permission.CAMERA] ?: PermissionUtils.hasCamera(context)
        hasAudioPerm = grants[Manifest.permission.RECORD_AUDIO] ?: PermissionUtils.hasAudio(context)
        if (!hasCameraPerm) cameraEnabled = false
        if (!hasAudioPerm) micMuted = true
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPerm || !hasAudioPerm) {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            )
        }
    }

    // Countdown tick for Lesson Focus Timer & Breakout Timer
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(classroom.lessonTimerEndMs, breakoutTimerEndMs) {
        val targetEnd = maxOf(classroom.lessonTimerEndMs, breakoutTimerEndMs)
        while (targetEnd > System.currentTimeMillis()) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
        nowMs = System.currentTimeMillis()
    }
    val remainingTimerSec = ((classroom.lessonTimerEndMs - nowMs) / 1000L).coerceAtLeast(0L)
    val remainingBreakoutSec = ((breakoutTimerEndMs - nowMs) / 1000L).coerceAtLeast(0L)
    val myBreakoutPod = breakoutPods.firstOrNull { profile.uid in it.memberUids }

    // Real microphone RMS amplitude metering when mic is unmuted
    var micLevel by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(micMuted, hasAudioPerm) {
        micLevelFlow(active = !micMuted, hasPermission = hasAudioPerm).collect { level ->
            micLevel = level
        }
    }
    val isSpeakingNow = !micMuted && micLevel > 0.14f

    // Respect remote staff mute/lower hand on our participant record
    val myRemoteRecord = participants.firstOrNull { it.uid == profile.uid }
    LaunchedEffect(myRemoteRecord?.micMuted, myRemoteRecord?.handRaised) {
        if (myRemoteRecord != null) {
            if (myRemoteRecord.micMuted && !micMuted && !isStaff) {
                micMuted = true
            }
            if (!myRemoteRecord.handRaised && handRaised) {
                handRaised = false
            }
        }
    }

    val isKickedFromLive = !isStaff && profile.uid in classroom.kickedLiveUids
    LaunchedEffect(isKickedFromLive) {
        if (isKickedFromLive) {
            onFeedback("You were removed from this live session by the teacher.")
            onLeaveRoom()
        }
    }

    val isCameraForced = profile.parsedRole == UserRole.STUDENT &&
        classroom.isCameraForcedForStudent(profile.uid, profile.email)

    LaunchedEffect(isCameraForced, hasCameraPerm) {
        if (isCameraForced) {
            if (hasCameraPerm) {
                cameraEnabled = true
            } else {
                cameraEnabled = false
                permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA))
            }
        }
    }

    val cameraComplianceStatus = when {
        cameraEnabled && hasCameraPerm -> "ACTIVE"
        isCameraForced && !hasCameraPerm -> "PERMISSION_REQUIRED"
        isCameraForced -> "FORCED_PENDING"
        else -> "OFF"
    }

    // Sync local presence to Firestore / Demo store
    LaunchedEffect(cameraEnabled, micMuted, handRaised, isSpeakingNow, activeReaction, cameraComplianceStatus) {
        onSyncPresence(cameraEnabled, micMuted, handRaised, isSpeakingNow, activeReaction, cameraComplianceStatus)
    }

    LaunchedEffect(activeReaction) {
        if (activeReaction.isNotBlank()) {
            delay(4000L)
            activeReaction = ""
        }
    }

    BackHandler(onBack = onMinimize)

    val animatedRingScale by animateFloatAsState(
        targetValue = if (!micMuted) (1f + micLevel * 0.25f) else 1f,
        label = "micRing"
    )

    val activePoll = polls.firstOrNull { it.active }
    val raisedHands = participants.filter { it.handRaised }
    val spotlightedParticipant = participants.firstOrNull { it.uid == classroom.spotlightUid }
    val canShareScreen = isStaff || classroom.screenShareAllowedForStudents
    val isMyScreenShare = classroom.screenShareActive && classroom.screenSharePresenterUid == profile.uid

    fun launchDeviceScreenCapture() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            val mgr = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            mediaProjectionLauncher.launch(mgr.createScreenCaptureIntent())
        }
    }

    Surface(
        color = Slate950,
        contentColor = PureWhite,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Live Header Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Slate900)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Surface(color = RoseDanger, shape = RoundedCornerShape(50)) {
                    Text(
                        text = "LIVE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = classroom.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (classroom.classLocked) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                Icons.Rounded.Lock,
                                contentDescription = "Class Locked",
                                tint = AmberWarning,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = "${participants.size} in room • ${if (micMuted) "Mic Muted" else "Voice Live"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate400
                    )
                }
                if (remainingTimerSec > 0L) {
                    Surface(
                        color = AmberContainer,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = String.format(Locale.US, "%d:%02d", remainingTimerSec / 60L, remainingTimerSec % 60L),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Slate900
                            )
                        }
                    }
                }
                IconButton(
                    onClick = {
                        speakerEnabled = !speakerEnabled
                        onFeedback(if (speakerEnabled) "Speaker audio ON" else "Speaker muted")
                    },
                    modifier = Modifier.size(48.dp).testTag("live_speaker_toggle_button")
                ) {
                    Icon(
                        imageVector = if (speakerEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = if (speakerEnabled) "Mute room speaker" else "Unmute room speaker",
                        tint = if (speakerEnabled) EmeraldLight else RoseDanger
                    )
                }
                IconButton(
                    onClick = { showBreakoutSheet = true },
                    modifier = Modifier.size(48.dp).testTag("live_breakout_pods_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = "Breakout Pods",
                        tint = if (breakoutPods.isNotEmpty()) EmeraldLight else PureWhite
                    )
                }
                IconButton(
                    onClick = { showAssistantSheet = true },
                    modifier = Modifier.size(48.dp).testTag("live_assistant_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Classroom Assistant Menu & Audio Check",
                        tint = AmberWarning
                    )
                }
                if (isStaff) {
                    IconButton(
                        onClick = { showClassControlsDialog = true },
                        modifier = Modifier.size(48.dp).testTag("live_class_controls_button")
                    ) {
                        Icon(
                            imageVector = if (classroom.classLocked) Icons.Rounded.Lock else Icons.Rounded.Tune,
                            contentDescription = "Class Controls & Lock",
                            tint = if (classroom.classLocked) AmberWarning else PureWhite
                        )
                    }
                }
                IconButton(
                    onClick = onMinimize,
                    modifier = Modifier.size(48.dp).testTag("minimize_live_room_button")
                ) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Minimize live room without leaving", tint = PureWhite)
                }
            }

            // Scrollable Main Stage + Interactive Tools
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp)
            ) {
                // Prominent Force Camera Required Banner (Teachers / Parents)
                if (isCameraForced) {
                    Surface(
                        color = RoseContainer.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, RoseDanger),
                        modifier = Modifier.fillMaxWidth().testTag("forced_camera_banner")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Rounded.Videocam, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Camera Required by Teacher / Parent",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhite
                                )
                                Text(
                                    text = if (hasCameraPerm) {
                                        "Your camera is locked ON for accountability during this live session."
                                    } else {
                                        "Camera permission is needed to comply with your teacher or parent's camera requirement."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate200
                                )
                            }
                            if (!hasCameraPerm) {
                                Button(
                                    onClick = { permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA)) },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier.height(38.dp).testTag("grant_forced_camera_button")
                                ) {
                                    Text("Allow Cam", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Teacher Raised-Hand Queue Bar
                if (isStaff && raisedHands.isNotEmpty()) {
                    val firstHand = raisedHands.first()
                    Surface(
                        color = AmberContainer.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AmberWarning),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.BackHand, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${raisedHands.size} Hand${if (raisedHands.size > 1) "s" else ""} Raised",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = AmberWarning
                                )
                                Text(
                                    text = "Next: ${firstHand.name}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate200
                                )
                            }
                            Button(
                                onClick = { onCallOnStudent(firstHand.uid) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier.height(38.dp).testTag("call_on_student_button")
                            ) {
                                Text("Call On", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            TextButton(onClick = onLowerAllHands) {
                                Text("Lower All", color = Slate200, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                // Screen-Share Proctor Mode Live Audit / Student Prompt Banner
                if (classroom.screenShareProctorRequired) {
                    if (isStaff) {
                        Surface(
                            color = EmeraldContainer.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, EmeraldLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ScreenShare,
                                    contentDescription = null,
                                    tint = EmeraldLight,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Screen-Share Proctor Active",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldLight
                                    )
                                    Text(
                                        text = if (classroom.screenShareActive) {
                                            "Active stage feed: ${classroom.screenSharePresenterName}"
                                        } else {
                                            "Students see live screen-share prompt."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Slate200
                                    )
                                }
                                if (!classroom.screenShareAllowedForStudents) {
                                    Button(
                                        onClick = { onToggleStudentScreenShareAllowed(true) },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                                        contentPadding = PaddingValues(horizontal = 10.dp),
                                        modifier = Modifier.height(38.dp).testTag("allow_student_share_shortcut_button")
                                    ) {
                                        Text("Allow Student Share", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    } else if (!isDeviceCaptureActive && !isMyScreenShare) {
                        Surface(
                            color = AmberContainer.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, AmberWarning),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ScreenShare,
                                    contentDescription = null,
                                    tint = AmberWarning,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Screen-Share Proctor Active",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = AmberWarning
                                    )
                                    Text(
                                        text = "Tap to start proctored device screen share.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Slate200
                                    )
                                }
                                Button(
                                    onClick = ::launchDeviceScreenCapture,
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier.height(38.dp).testTag("live_student_proctor_share_button")
                                ) {
                                    Text("Share My Screen", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Active Shared Screen Stage (Device Screen Capture OR Synced Lesson Slide)
                if (classroom.screenShareActive) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Slate900),
                        border = BorderStroke(1.5.dp, EmeraldLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.PresentToAll, contentDescription = null, tint = EmeraldLight)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = classroom.screenShareTitle.ifBlank { "Shared Screen" },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite
                                    )
                                    Text(
                                        text = "Presenting: ${classroom.screenSharePresenterName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldLight
                                    )
                                }
                                if (isMyScreenShare || isStaff) {
                                    Button(
                                        onClick = {
                                            if (isDeviceCaptureActive) ScreenShareService.stop(context)
                                            onStopScreenShare()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = RoseDanger, contentColor = PureWhite),
                                        contentPadding = PaddingValues(horizontal = 10.dp),
                                        modifier = Modifier.height(38.dp).testTag("stop_screen_share_button")
                                    ) {
                                        Text("Stop Share", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            if (isMyScreenShare && isDeviceCaptureActive && latestScreenBitmap != null) {
                                Image(
                                    bitmap = latestScreenBitmap!!.asImageBitmap(),
                                    contentDescription = "Live shared device screen",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(220.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Slate950)
                                )
                            } else {
                                Surface(
                                    color = Slate950,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Slate700),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(
                                            text = if (classroom.screenShareMode == "DEVICE_SCREEN") {
                                                "Live Device Screen Presentation Active"
                                            } else {
                                                classroom.screenShareTitle
                                            },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = EmeraldLight
                                        )
                                        if (classroom.screenShareBody.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = classroom.screenShareBody,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = Slate200
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Spotlight Banner (if Teacher spotlighted a speaker/reciter)
                if (spotlightedParticipant != null) {
                    Surface(
                        color = EmeraldPrimary.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, EmeraldLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Spotlight: ${spotlightedParticipant.name}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                                modifier = Modifier.weight(1f)
                            )
                            RoleBadgeChip(role = spotlightedParticipant.parsedRole)
                            if (isStaff) {
                                TextButton(onClick = { onSpotlightParticipant("") }) {
                                    Text("Unpin", color = Slate200)
                                }
                            }
                        }
                    }
                }

                // Local Video / Voice Stage Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Slate900)
                        .border(
                            width = if (isSpeakingNow) 2.5.dp else 1.dp,
                            color = if (isSpeakingNow) EmeraldLight else Slate700,
                            shape = RoundedCornerShape(20.dp)
                        )
                ) {
                    if (cameraEnabled && hasCameraPerm) {
                        CameraXPreviewBox(
                            useFrontCamera = useFrontCamera,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size((72 * animatedRingScale).dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (!micMuted) EmeraldPrimary.copy(alpha = 0.25f) else Slate800
                                    )
                                    .border(
                                        width = 2.dp,
                                        color = if (!micMuted) EmeraldLight else Slate700,
                                        shape = CircleShape
                                    )
                            ) {
                                Text(
                                    text = profile.name.take(1).uppercase(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhite
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = profile.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite
                            )
                            Text(
                                text = when {
                                    !hasCameraPerm && !hasAudioPerm -> "Listen-Only Mode • Tap Camera or Mic to grant access"
                                    !cameraEnabled -> "Camera Off • Voice ${if (micMuted) "Muted" else "Active"}"
                                    else -> "Connecting camera..."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate400
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .background(Slate950.copy(alpha = 0.65f))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "You (${profile.name})",
                            style = MaterialTheme.typography.labelLarge,
                            color = PureWhite,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (activeReaction.isNotBlank()) {
                            Text(activeReaction, style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        if (!micMuted) {
                            Surface(
                                color = EmeraldPrimary.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (isSpeakingNow) EmeraldLight else Slate400)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (isSpeakingNow) "Speaking" else "Mic Live",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PureWhite
                                    )
                                }
                            }
                        } else {
                            Icon(
                                Icons.Rounded.MicOff,
                                contentDescription = "Mic muted",
                                tint = RoseDanger,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (cameraEnabled && hasCameraPerm) {
                        IconButton(
                            onClick = { useFrontCamera = !useFrontCamera },
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = Slate950.copy(alpha = 0.6f),
                                contentColor = PureWhite
                            ),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .size(48.dp)
                                .testTag("flip_camera_button")
                        ) {
                            Icon(Icons.Rounded.Cameraswitch, contentDescription = "Switch front/back camera")
                        }
                    }
                }

                // Quick Reaction Strip
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (classroom.reactionsLocked && !isStaff) "Reactions locked" else "React:",
                        style = MaterialTheme.typography.labelMedium,
                        color = Slate400
                    )
                    listOf("✋", "✨", "👍", "🤲").forEach { emoji ->
                        Surface(
                            onClick = {
                                if (classroom.reactionsLocked && !isStaff) {
                                    onFeedback("Reactions are currently locked by the teacher.")
                                } else {
                                    activeReaction = emoji
                                }
                            },
                            color = if (activeReaction == emoji) EmeraldPrimary else Slate800,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.height(38.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(emoji, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }

                // Collapsible Lightweight Interactive Whiteboard
                val canDrawOnWhiteboard = isStaff || !classroom.whiteboardLocked
                AnimatedVisibility(visible = showWhiteboard) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Slate900),
                        border = BorderStroke(1.dp, Slate700),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Draw, contentDescription = null, tint = EmeraldLight)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Classroom Whiteboard",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite
                                    )
                                    if (classroom.whiteboardLocked) {
                                        Text(
                                            text = if (isStaff) "Locked for students" else "View only (Locked by teacher)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AmberWarning
                                        )
                                    }
                                }
                                if (isStaff) {
                                    IconButton(
                                        onClick = { onToggleWhiteboardLocked(!classroom.whiteboardLocked) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            if (classroom.whiteboardLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                            contentDescription = "Lock or unlock whiteboard",
                                            tint = if (classroom.whiteboardLocked) AmberWarning else Slate400
                                        )
                                    }
                                }
                                if (canDrawOnWhiteboard) {
                                    listOf(EmeraldLight, AmberWarning, PureWhite).forEach { c ->
                                        Surface(
                                            onClick = { brushColor = c },
                                            color = c,
                                            shape = CircleShape,
                                            border = BorderStroke(
                                                width = if (brushColor == c) 2.5.dp else 1.dp,
                                                color = if (brushColor == c) Slate200 else Slate700
                                            ),
                                            modifier = Modifier
                                                .padding(horizontal = 3.dp)
                                                .size(26.dp)
                                        ) {}
                                    }
                                    IconButton(
                                        onClick = {
                                            strokes.clear()
                                            activePoints = emptyList()
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear whiteboard", tint = Slate400)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Slate950)
                                    .pointerInput(brushColor, canDrawOnWhiteboard) {
                                        if (!canDrawOnWhiteboard) return@pointerInput
                                        detectDragGestures(
                                            onDragStart = { offset -> activePoints = listOf(offset) },
                                            onDrag = { change, _ ->
                                                change.consume()
                                                activePoints = activePoints + change.position
                                            },
                                            onDragEnd = {
                                                if (activePoints.size > 1) {
                                                    strokes.add(WhiteboardStroke(activePoints, brushColor))
                                                }
                                                activePoints = emptyList()
                                            },
                                            onDragCancel = { activePoints = emptyList() }
                                        )
                                    }
                            ) {
                                fun drawStroke(points: List<Offset>, color: Color) {
                                    if (points.size < 2) return
                                    val path = Path().apply {
                                        moveTo(points.first().x, points.first().y)
                                        for (i in 1 until points.size) {
                                            lineTo(points[i].x, points[i].y)
                                        }
                                    }
                                    drawPath(
                                        path = path,
                                        color = color,
                                        style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    )
                                }
                                strokes.forEach { drawStroke(it.points, it.color) }
                                drawStroke(activePoints, brushColor)
                            }
                        }
                    }
                }

                // Live Quick Poll Card
                if (showPollsSheet && (activePoll != null || isStaff)) {
                    LivePollSection(
                        activePoll = activePoll,
                        currentUid = profile.uid,
                        isStaff = isStaff,
                        onVote = onVotePoll,
                        onClosePoll = onClosePoll,
                        onOpenCreatePoll = { showCreatePollDialog = true }
                    )
                }

                // Live Participants Strip
                Text(
                    text = "ON STAGE & PARTICIPANTS (${participants.size})",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Slate400
                )
                if (participants.isEmpty()) {
                    Text(
                        text = "Joining classroom stage...",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400
                    )
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(participants, key = { it.uid }) { participant ->
                            val isParticipantCamForced = !participant.parsedRole.isStaff &&
                                classroom.isCameraForcedForStudent(participant.uid)
                            val isParticipantChatMuted = !participant.parsedRole.isStaff &&
                                participant.uid in classroom.mutedChatStudentUids
                            ParticipantStageTile(
                                participant = participant,
                                isStaffViewer = isStaff,
                                isSelf = participant.uid == profile.uid,
                                isSpotlighted = classroom.spotlightUid == participant.uid,
                                isCameraForced = isParticipantCamForced,
                                isChatTimedOut = isParticipantChatMuted,
                                onToggleMute = {
                                    onMuteParticipant(participant.uid, !participant.micMuted, participant.handRaised)
                                },
                                onToggleSpotlight = {
                                    onSpotlightParticipant(participant.uid)
                                },
                                onToggleForceCam = {
                                    onSetStudentCameraForced(participant.uid, !isParticipantCamForced)
                                },
                                onToggleChatTimeout = {
                                    onToggleStudentChatMuted(participant.uid, !isParticipantChatMuted)
                                },
                                onAwardBucks = {
                                    onQuickAwardBucks(
                                        participant.uid,
                                        participant.name,
                                        "",
                                        5L,
                                        "Live participation in ${classroom.title}"
                                    )
                                },
                                onKickParticipant = {
                                    onKickParticipant(participant.uid, true)
                                }
                            )
                        }
                    }
                }
            }

            // Bottom Control Dock
            Surface(
                color = Slate900,
                border = BorderStroke(1.dp, Slate800),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 10.dp)
                ) {
                    // Mic Toggle
                    FilledIconButton(
                        onClick = {
                            if (!hasAudioPerm) {
                                permissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                            } else {
                                micMuted = !micMuted
                            }
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (micMuted) RoseDanger.copy(alpha = 0.25f) else EmeraldPrimary,
                            contentColor = PureWhite
                        ),
                        modifier = Modifier.size(48.dp).testTag("live_mic_button")
                    ) {
                        Icon(
                            if (micMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            contentDescription = if (micMuted) "Unmute microphone" else "Mute microphone"
                        )
                    }

                    // Camera Toggle
                    FilledIconButton(
                        onClick = {
                            if (!hasCameraPerm) {
                                permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA))
                            } else if (isCameraForced && cameraEnabled) {
                                onFeedback("Camera is required ON by your teacher or parent.")
                            } else {
                                cameraEnabled = !cameraEnabled
                            }
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = when {
                                isCameraForced && cameraEnabled -> AmberWarning
                                cameraEnabled -> EmeraldPrimary
                                else -> Slate800
                            },
                            contentColor = PureWhite
                        ),
                        modifier = Modifier.size(48.dp).testTag("live_camera_button")
                    ) {
                        Icon(
                            imageVector = when {
                                isCameraForced && cameraEnabled -> Icons.Rounded.Lock
                                cameraEnabled -> Icons.Rounded.Videocam
                                else -> Icons.Rounded.VideocamOff
                            },
                            contentDescription = if (cameraEnabled) "Turn camera off" else "Turn camera on"
                        )
                    }

                    // Share Screen Toggle
                    FilledIconButton(
                        onClick = {
                            if (isMyScreenShare) {
                                if (isDeviceCaptureActive) ScreenShareService.stop(context)
                                onStopScreenShare()
                            } else if (!canShareScreen) {
                                onFeedback("Only the teacher can share screen right now.")
                            } else {
                                showShareScreenDialog = true
                            }
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (isMyScreenShare) EmeraldPrimary else Slate800,
                            contentColor = if (canShareScreen || isMyScreenShare) PureWhite else Slate400
                        ),
                        modifier = Modifier.size(48.dp).testTag("live_share_screen_button")
                    ) {
                        Icon(
                            if (isMyScreenShare) Icons.AutoMirrored.Rounded.StopScreenShare else Icons.AutoMirrored.Rounded.ScreenShare,
                            contentDescription = if (isMyScreenShare) "Stop sharing screen" else "Share screen"
                        )
                    }

                    // Raise Hand
                    FilledIconButton(
                        onClick = {
                            if (classroom.reactionsLocked && !isStaff) {
                                onFeedback("Hand-raise & reactions are locked by the teacher.")
                            } else {
                                handRaised = !handRaised
                            }
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (handRaised) AmberWarning else Slate800,
                            contentColor = PureWhite
                        ),
                        modifier = Modifier.size(48.dp).testTag("live_hand_button")
                    ) {
                        Icon(Icons.Rounded.BackHand, contentDescription = "Raise or lower hand")
                    }

                    // Whiteboard Toggle
                    FilledIconButton(
                        onClick = { showWhiteboard = !showWhiteboard },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (showWhiteboard) EmeraldPrimary else Slate800,
                            contentColor = PureWhite
                        ),
                        modifier = Modifier.size(48.dp).testTag("live_whiteboard_button")
                    ) {
                        Icon(Icons.Rounded.Draw, contentDescription = "Toggle whiteboard")
                    }

                    // Polls Toggle
                    FilledIconButton(
                        onClick = { showPollsSheet = !showPollsSheet },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (showPollsSheet && activePoll != null) EmeraldPrimary else Slate800,
                            contentColor = PureWhite
                        ),
                        modifier = Modifier.size(48.dp).testTag("live_polls_button")
                    ) {
                        Icon(Icons.Rounded.Poll, contentDescription = "Toggle live poll")
                    }

                    // In-Meeting Live Chat Toggle (does NOT leave the meeting)
                    BadgedBox(
                        badge = {
                            if (unreadChatCount > 0) {
                                Badge(containerColor = EmeraldPrimary, contentColor = PureWhite) {
                                    Text(if (unreadChatCount > 9) "9+" else unreadChatCount.toString())
                                }
                            }
                        }
                    ) {
                        FilledIconButton(
                            onClick = { showLiveChatSheet = true },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = if (showLiveChatSheet) EmeraldPrimary else Slate800,
                                contentColor = PureWhite
                            ),
                            modifier = Modifier.size(48.dp).testTag("live_in_room_chat_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = "Open live session chat")
                        }
                    }

                    // Leave or End Class
                    FilledIconButton(
                        onClick = {
                            if (isDeviceCaptureActive) ScreenShareService.stop(context)
                            if (isStaff) onEndSessionForAll() else onLeaveRoom()
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = RoseDanger,
                            contentColor = PureWhite
                        ),
                        modifier = Modifier.size(48.dp).testTag("live_end_or_leave_button")
                    ) {
                        Icon(
                            Icons.Rounded.CallEnd,
                            contentDescription = if (isStaff) "End live class for all" else "Leave live class"
                        )
                    }
                }
            }
        }
    }

    if (showLiveChatSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showLiveChatSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            InMeetingChatSheet(
                classroom = classroom,
                profile = profile,
                messages = messages,
                onSendMessage = onSendMessage,
                onTogglePin = onTogglePinMessage,
                onToggleMuteStudentChat = onToggleMuteStudentChat,
                onClose = { showLiveChatSheet = false }
            )
        }
    }

    if (showCreatePollDialog) {
        CreateQuickPollDialog(
            onDismiss = { showCreatePollDialog = false },
            onCreate = { q, opts ->
                onCreatePoll(q, opts)
                showCreatePollDialog = false
            }
        )
    }

    if (showShareScreenDialog) {
        ShareScreenChooserDialog(
            classroomTitle = classroom.title,
            onDismiss = { showShareScreenDialog = false },
            onShareDeviceScreen = {
                showShareScreenDialog = false
                launchDeviceScreenCapture()
            },
            onShareLessonSlide = { title, body ->
                showShareScreenDialog = false
                onStartScreenShare("LESSON_SLIDE", title, body)
            }
        )
    }

    if (showClassControlsDialog) {
        ClassControlsDialog(
            classroom = classroom,
            onDismiss = { showClassControlsDialog = false },
            onToggleClassLocked = onToggleClassLocked,
            onToggleMuteStudentChat = onToggleMuteStudentChat,
            onToggleWhiteboardLocked = onToggleWhiteboardLocked,
            onToggleStudentScreenShare = onToggleStudentScreenShareAllowed,
            onToggleScreenShareProctor = onToggleScreenShareProctor,
            onToggleForceStudentCameras = onToggleForceStudentCameras,
            onToggleReactionsLocked = onToggleReactionsLocked,
            onToggleAutoMuteOnJoin = onToggleAutoMuteOnJoin,
            onStartLessonTimer = onStartLessonTimer
        )
    }

    if (showAssistantSheet) {
        val assistantSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var echoStatus by remember { mutableStateOf("Tap Test Speaker or Mic Echo to verify audio routing.") }
        var isRunningEcho by remember { mutableStateOf(false) }

        ModalBottomSheet(
            onDismissRequest = { showAssistantSheet = false },
            sheetState = assistantSheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = EmeraldPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Classroom Assistant Menu",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${classroom.title} • Audio Check, Queue & Quick Actions",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate700
                        )
                    }
                    IconButton(onClick = { showAssistantSheet = false }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close assistant menu")
                    }
                }

                // Sound & Audio Diagnostics Card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = EmeraldContainer.copy(alpha = 0.45f)),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = EmeraldDeep)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Sound & Microphone Check",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldDeep,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = speakerEnabled,
                                onCheckedChange = { speakerEnabled = it },
                                modifier = Modifier.testTag("assistant_speaker_switch")
                            )
                        }
                        Text(
                            text = "Live Mic Level (${if (micMuted) "Muted" else "Active"})",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate700
                        )
                        LinearProgressIndicator(
                            progress = { if (micMuted) 0f else micLevel.coerceIn(0f, 1f) },
                            color = EmeraldPrimary,
                            trackColor = Slate200,
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                        )
                        Text(text = echoStatus, style = MaterialTheme.typography.bodySmall, color = EmeraldDeep)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    speakerEnabled = true
                                    scope.launch {
                                        AppAudioRouter.playClassroomChime(context, "TEST")
                                        echoStatus = "Played speaker chime via device loudspeaker."
                                    }
                                },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("assistant_test_speaker_button")
                            ) {
                                Text("Test Speaker", maxLines = 1)
                            }
                            Button(
                                onClick = {
                                    if (!hasAudioPerm) {
                                        permissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                                    } else if (!isRunningEcho) {
                                        isRunningEcho = true
                                        speakerEnabled = true
                                        scope.launch {
                                            AppAudioRouter.runMicToSpeakerLoopbackTest(context) { status ->
                                                echoStatus = status
                                            }
                                            AppAudioRouter.enableCommunicationSpeaker(context, speakerOn = speakerEnabled)
                                            isRunningEcho = false
                                        }
                                    }
                                },
                                enabled = !isRunningEcho,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("assistant_mic_echo_button")
                            ) {
                                Text(if (isRunningEcho) "Testing..." else "Mic Echo Test", maxLines = 1)
                            }
                        }
                    }
                }

                if (isStaff) {
                    Text("Host & Next-Gen Controls", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val next = raisedHands.firstOrNull()
                                if (next != null) {
                                    onCallOnStudent(next.uid)
                                    showAssistantSheet = false
                                } else {
                                    onFeedback("No raised hands in queue.")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                            modifier = Modifier.height(48.dp).testTag("assistant_call_next_button")
                        ) {
                            Icon(Icons.Rounded.BackHand, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Call Next (${raisedHands.size})")
                        }
                        OutlinedButton(
                            onClick = {
                                onMuteAllStudents()
                                showAssistantSheet = false
                            },
                            modifier = Modifier.height(48.dp).testTag("assistant_mute_all_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeOff, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mute All")
                        }
                        OutlinedButton(
                            onClick = {
                                val targets = participants.filter { !it.parsedRole.isStaff }
                                if (targets.isEmpty()) {
                                    onFeedback("No student participants in room to praise.")
                                } else {
                                    targets.forEach { p ->
                                        onQuickAwardBucks(p.uid, p.name, "", 5L, "Active participation in ${classroom.title}")
                                    }
                                    onFeedback("Awarded +5 BB to ${targets.size} student(s)!")
                                }
                            },
                            modifier = Modifier.height(48.dp).testTag("assistant_praise_all_button")
                        ) {
                            Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("+5 BB Room")
                        }
                        OutlinedButton(
                            onClick = {
                                showAssistantSheet = false
                                showBreakoutSheet = true
                            },
                            modifier = Modifier.height(48.dp).testTag("assistant_open_breakouts_button")
                        ) {
                            Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Breakout Pods (${breakoutPods.size})")
                        }
                        OutlinedButton(
                            onClick = {
                                showAssistantSheet = false
                                showClassControlsDialog = true
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Moderation")
                        }
                    }
                } else {
                    Text(
                        text = if (myBreakoutPod != null) {
                            "Current Room: ${myBreakoutPod.title}"
                        } else {
                            "Current Room: Main Classroom"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                showAssistantSheet = false
                                showBreakoutSheet = true
                            },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Breakout Pods")
                        }
                        OutlinedButton(
                            onClick = {
                                showAssistantSheet = false
                                showLiveChatSheet = true
                            },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Session Chat")
                        }
                    }
                }
            }
        }
    }

    if (showBreakoutSheet) {
        val breakoutSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showBreakoutSheet = false },
            sheetState = breakoutSheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Groups, contentDescription = null, tint = EmeraldPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Breakout Pods", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (remainingBreakoutSec > 0L) {
                                String.format(Locale.US, "Pod timer: %d:%02d remaining", remainingBreakoutSec / 60L, remainingBreakoutSec % 60L)
                            } else {
                                "Small-group study & recitation pods"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate700
                        )
                    }
                    IconButton(onClick = { showBreakoutSheet = false }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close breakout sheet")
                    }
                }

                if (isStaff) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Allow Student Self-Select", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("Students can switch pods freely", style = MaterialTheme.typography.bodySmall, color = Slate700)
                        }
                        Switch(
                            checked = breakoutSelfSelect,
                            onCheckedChange = onToggleBreakoutSelfSelect,
                            modifier = Modifier.testTag("breakout_self_select_switch")
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2, 3, 4).forEach { count ->
                            Button(
                                onClick = { onAutoAssignBreakoutPods(count) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                                modifier = Modifier.height(44.dp).testTag("breakout_auto_${count}_button")
                            ) {
                                Text("Auto $count Pods")
                            }
                        }
                        if (breakoutPods.isNotEmpty()) {
                            listOf(3, 5, 10).forEach { mins ->
                                OutlinedButton(
                                    onClick = { onStartBreakoutTimer(mins) },
                                    modifier = Modifier.height(44.dp)
                                ) {
                                    Text("${mins}m Timer")
                                }
                            }
                            OutlinedButton(
                                onClick = onCloseBreakoutPods,
                                modifier = Modifier.height(44.dp).testTag("breakout_pull_all_button")
                            ) {
                                Text("Pull All Back", color = RoseDanger)
                            }
                        }
                    }
                }

                if (breakoutPods.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isStaff) {
                                "Tap Auto 2/3/4 Pods above to divide students into small groups."
                            } else {
                                "No breakout pods are active right now — everyone is in the Main Room."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    breakoutPods.forEach { pod ->
                        val isInPod = profile.uid in pod.memberUids
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isInPod) EmeraldContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            ),
                            border = BorderStroke(1.dp, if (isInPod) EmeraldPrimary else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${pod.title} (${pod.memberUids.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isStaff || breakoutSelfSelect) {
                                        OutlinedButton(
                                            onClick = { onJoinBreakoutPod(pod.id) },
                                            enabled = !isInPod,
                                            modifier = Modifier.height(38.dp)
                                        ) {
                                            Text(if (isInPod) "Current Pod" else "Join Pod")
                                        }
                                    }
                                }
                                if (pod.memberUids.isEmpty()) {
                                    Text("Empty pod", style = MaterialTheme.typography.bodySmall, color = Slate700)
                                } else {
                                    pod.memberUids.forEach { memberUid ->
                                        val memberName = pod.memberNames[memberUid] ?: memberUid
                                        var showMoveMenu by remember(pod.id, memberUid) { mutableStateOf(false) }
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                            Text("• $memberName", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                            if (isStaff && breakoutPods.size > 1) {
                                                Box {
                                                    TextButton(onClick = { showMoveMenu = true }) {
                                                        Text("Move")
                                                    }
                                                    DropdownMenu(
                                                        expanded = showMoveMenu,
                                                        onDismissRequest = { showMoveMenu = false }
                                                    ) {
                                                        breakoutPods.filter { it.id != pod.id }.forEach { dest ->
                                                            DropdownMenuItem(
                                                                text = { Text("Move to ${dest.title}") },
                                                                onClick = {
                                                                    showMoveMenu = false
                                                                    onMoveBreakoutParticipant(memberUid, memberName, dest.id)
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InMeetingChatSheet(
    classroom: Classroom,
    profile: UserProfile,
    messages: List<ChatMessage>,
    onSendMessage: (String) -> Unit,
    onTogglePin: (ChatMessage) -> Unit,
    onToggleMuteStudentChat: (Boolean) -> Unit,
    onClose: () -> Unit
) {
    val isStaff = profile.parsedRole.isStaff
    val isStudentMuted = profile.parsedRole == UserRole.STUDENT && classroom.isStudentChatMuted(profile.uid)
    var draft by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(520.dp)
            .padding(horizontal = 16.dp)
            .padding(bottom = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, tint = EmeraldPrimary)
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Live Session Chat",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${classroom.title} • Stay in meeting while chatting",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate700
                )
            }
            if (isStaff) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Mute", style = MaterialTheme.typography.labelSmall, color = Slate700)
                    Spacer(modifier = Modifier.width(4.dp))
                    Switch(
                        checked = classroom.muteStudentChat,
                        onCheckedChange = onToggleMuteStudentChat,
                        modifier = Modifier.testTag("in_meeting_mute_chat_switch")
                    )
                }
            }
            IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Close live chat sheet")
            }
        }

        if (classroom.pinnedAnnouncementText.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                color = EmeraldContainer.copy(alpha = 0.6f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
                    Icon(Icons.Rounded.PushPin, contentDescription = null, tint = EmeraldDeep, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = classroom.pinnedAnnouncementText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = EmeraldDeep
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (messages.isEmpty()) {
                Text(
                    text = "No messages yet. Ask a question or greet the class!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate700,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(messages, key = { it.id }) { msg ->
                        Surface(
                            color = if (msg.pinned) EmeraldContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (msg.pinned) EmeraldPrimary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = msg.senderName,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    RoleBadgeChip(role = msg.parsedRole)
                                    Spacer(modifier = Modifier.weight(1f))
                                    if (isStaff) {
                                        IconButton(onClick = { onTogglePin(msg) }, modifier = Modifier.size(36.dp)) {
                                            Icon(
                                                Icons.Rounded.PushPin,
                                                contentDescription = if (msg.pinned) "Unpin" else "Pin",
                                                tint = if (msg.pinned) EmeraldPrimary else Slate400,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(text = msg.text, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (isStudentMuted) {
            Surface(
                color = AmberContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Student chat is currently muted by the teacher.",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = AmberWarning,
                    modifier = Modifier.padding(12.dp)
                )
            }
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                items(listOf("Assalamu alaikum!", "Ready to recite", "Question", "JazakAllahu khayran")) { chip ->
                    AssistChip(
                        onClick = { draft = if (draft.isBlank()) chip else "$draft $chip" },
                        label = { Text(chip, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Message live class...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("in_meeting_chat_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                FilledIconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onSendMessage(draft)
                            draft = ""
                        }
                    },
                    enabled = draft.isNotBlank(),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                    modifier = Modifier.size(48.dp).testTag("in_meeting_chat_send")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send live chat message")
                }
            }
        }
    }
}

@Composable
private fun CameraXPreviewBox(
    useFrontCamera: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }

    DisposableEffect(useFrontCamera, lifecycleOwner) {
        val future = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var boundProvider: ProcessCameraProvider? = null

        future.addListener({
            try {
                val provider = future.get()
                boundProvider = provider
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val selector = if (useFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, selector, preview)
            } catch (e: Exception) {
                Log.w("CameraXPreviewBox", "Camera bind unavailable", e)
            }
        }, executor)

        onDispose {
            try {
                boundProvider?.unbindAll()
            } catch (_: Exception) {
            }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}

@Composable
private fun ParticipantStageTile(
    participant: LiveParticipant,
    isStaffViewer: Boolean,
    isSelf: Boolean,
    isSpotlighted: Boolean,
    isCameraForced: Boolean,
    isChatTimedOut: Boolean,
    onToggleMute: () -> Unit,
    onToggleSpotlight: () -> Unit,
    onToggleForceCam: () -> Unit,
    onToggleChatTimeout: () -> Unit,
    onAwardBucks: () -> Unit,
    onKickParticipant: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Slate900),
        border = BorderStroke(
            width = if (isSpotlighted || participant.speaking || participant.handRaised || isCameraForced) 1.5.dp else 1.dp,
            color = when {
                isSpotlighted -> AmberWarning
                isCameraForced && !participant.cameraEnabled -> RoseDanger
                participant.handRaised -> AmberWarning
                participant.speaking -> EmeraldLight
                else -> Slate700
            }
        ),
        modifier = Modifier.width(196.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (participant.parsedRole.isStaff) EmeraldPrimary else Slate800)
                ) {
                    Text(
                        text = participant.name.take(1).uppercase(),
                        fontWeight = FontWeight.Bold,
                        color = PureWhite
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                if (isSpotlighted) {
                    Icon(
                        Icons.Rounded.Star,
                        contentDescription = "Spotlighted",
                        tint = AmberWarning,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                if (participant.reaction.isNotBlank()) {
                    Text(participant.reaction)
                    Spacer(modifier = Modifier.width(4.dp))
                }
                if (participant.handRaised) {
                    Icon(
                        Icons.Rounded.BackHand,
                        contentDescription = "Hand raised",
                        tint = AmberWarning,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isSelf) "${participant.name} (You)" else participant.name,
                style = MaterialTheme.typography.labelLarge,
                color = PureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoleBadgeChip(role = participant.parsedRole)
                Spacer(modifier = Modifier.weight(1f))
                Icon(
                    imageVector = if (participant.cameraEnabled) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                    contentDescription = null,
                    tint = when {
                        participant.cameraEnabled -> EmeraldLight
                        isCameraForced -> RoseDanger
                        else -> Slate400
                    },
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = if (participant.micMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = if (participant.micMuted) Slate400 else EmeraldLight,
                    modifier = Modifier.size(15.dp)
                )
            }
            if (isCameraForced) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (participant.cameraComplianceStatus == "PERMISSION_REQUIRED") {
                        "CAM REQ • NEEDS PERM"
                    } else if (participant.cameraEnabled) {
                        "CAM FORCED: ON"
                    } else {
                        "CAM FORCED: PENDING"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (participant.cameraEnabled) EmeraldLight else AmberWarning
                )
            }
            if (isStaffViewer) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onToggleSpotlight,
                        border = BorderStroke(1.dp, if (isSpotlighted) AmberWarning else Slate700),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier.weight(1f).height(34.dp)
                    ) {
                        Text(
                            text = if (isSpotlighted) "Unpin" else "Spotlight",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSpotlighted) AmberWarning else PureWhite
                        )
                    }
                    if (!isSelf && !participant.parsedRole.isStaff) {
                        OutlinedButton(
                            onClick = onToggleMute,
                            border = BorderStroke(1.dp, Slate700),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            modifier = Modifier.weight(1f).height(34.dp)
                        ) {
                            Text(
                                text = if (participant.micMuted) "Unmute" else "Mute",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite
                            )
                        }
                    }
                }
                if (!isSelf && !participant.parsedRole.isStaff) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = onToggleForceCam,
                            border = BorderStroke(1.dp, if (isCameraForced) AmberWarning else Slate700),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            modifier = Modifier.weight(1f).height(34.dp)
                        ) {
                            Text(
                                text = if (isCameraForced) "Free Cam" else "Force Cam",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCameraForced) AmberWarning else PureWhite
                            )
                        }
                        OutlinedButton(
                            onClick = onToggleChatTimeout,
                            border = BorderStroke(1.dp, if (isChatTimedOut) RoseDanger else Slate700),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            modifier = Modifier.weight(1f).height(34.dp)
                        ) {
                            Text(
                                text = if (isChatTimedOut) "Unmute Chat" else "Timeout",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isChatTimedOut) RoseDanger else PureWhite
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = onAwardBucks,
                            border = BorderStroke(1.dp, EmeraldLight),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            modifier = Modifier.weight(1f).height(34.dp)
                        ) {
                            Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("+5 BB", style = MaterialTheme.typography.labelSmall, color = EmeraldLight)
                        }
                        OutlinedButton(
                            onClick = onKickParticipant,
                            border = BorderStroke(1.dp, RoseDanger),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            modifier = Modifier.weight(1f).height(34.dp)
                        ) {
                            Icon(Icons.Rounded.PersonRemove, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Kick", style = MaterialTheme.typography.labelSmall, color = RoseDanger)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareScreenChooserDialog(
    classroomTitle: String,
    onDismiss: () -> Unit,
    onShareDeviceScreen: () -> Unit,
    onShareLessonSlide: (title: String, body: String) -> Unit
) {
    var slideTitle by remember { mutableStateOf("$classroomTitle — Today's Focus") }
    var slideBody by remember {
        mutableStateOf("Surah Al-Mulk (Verses 1–5)\n• Practice Madd Munfasil (4–5 counts)\n• Observe Qalqalah on ending consonants")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Share Screen to Class") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onShareDeviceScreen,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("start_device_screen_share_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ScreenShare, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share Full Device Screen", fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "Or present a synced lesson slide directly:",
                    style = MaterialTheme.typography.labelMedium,
                    color = Slate700
                )
                OutlinedTextField(
                    value = slideTitle,
                    onValueChange = { slideTitle = it },
                    label = { Text("Slide / Board Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = slideBody,
                    onValueChange = { slideBody = it },
                    label = { Text("Lesson Notes / Verses") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onShareLessonSlide(slideTitle, slideBody) },
                enabled = slideTitle.isNotBlank(),
                modifier = Modifier.testTag("start_lesson_slide_share_button")
            ) {
                Text("Present Slide")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClassControlsDialog(
    classroom: Classroom,
    onDismiss: () -> Unit,
    onToggleClassLocked: (Boolean) -> Unit,
    onToggleMuteStudentChat: (Boolean) -> Unit,
    onToggleWhiteboardLocked: (Boolean) -> Unit,
    onToggleStudentScreenShare: (Boolean) -> Unit,
    onToggleScreenShareProctor: (Boolean) -> Unit,
    onToggleForceStudentCameras: (Boolean) -> Unit = {},
    onToggleReactionsLocked: (Boolean) -> Unit = {},
    onToggleAutoMuteOnJoin: (Boolean) -> Unit = {},
    onStartLessonTimer: (Int) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Class Moderation & Controls") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                ControlToggleRow(
                    title = "Force All Student Cameras ON",
                    subtitle = "Require students to keep camera active during live class",
                    checked = classroom.forceStudentCamerasOn,
                    testTag = "control_force_cameras_switch",
                    onCheckedChange = onToggleForceStudentCameras
                )
                ControlToggleRow(
                    title = "Lock Class",
                    subtitle = "Block new students from entering live room",
                    checked = classroom.classLocked,
                    testTag = "control_lock_class_switch",
                    onCheckedChange = onToggleClassLocked
                )
                ControlToggleRow(
                    title = "Mute Student Chat",
                    subtitle = "Only teachers & admins can post in chat",
                    checked = classroom.muteStudentChat,
                    testTag = "control_mute_chat_switch",
                    onCheckedChange = onToggleMuteStudentChat
                )
                ControlToggleRow(
                    title = "Auto-Mute Students on Join",
                    subtitle = "Start student mics muted when entering live room",
                    checked = classroom.autoMuteOnJoin,
                    testTag = "control_automute_switch",
                    onCheckedChange = onToggleAutoMuteOnJoin
                )
                ControlToggleRow(
                    title = "Lock Reactions & Hand-Raise",
                    subtitle = "Pause emoji reactions & hand raising",
                    checked = classroom.reactionsLocked,
                    testTag = "control_lock_reactions_switch",
                    onCheckedChange = onToggleReactionsLocked
                )
                ControlToggleRow(
                    title = "Lock Whiteboard",
                    subtitle = "Make whiteboard view-only for students",
                    checked = classroom.whiteboardLocked,
                    testTag = "control_lock_whiteboard_switch",
                    onCheckedChange = onToggleWhiteboardLocked
                )
                ControlToggleRow(
                    title = "Student Screen Share",
                    subtitle = "Allow enrolled students to present slides/screen",
                    checked = classroom.screenShareAllowedForStudents,
                    testTag = "control_student_screenshare_switch",
                    onCheckedChange = onToggleStudentScreenShare
                )
                ControlToggleRow(
                    title = "Screen-Share Proctor",
                    subtitle = "Require student screen-share monitoring in quizzes & room",
                    checked = classroom.screenShareProctorRequired,
                    testTag = "control_screenshare_proctor_switch",
                    onCheckedChange = onToggleScreenShareProctor
                )
                Text(
                    text = "Lesson Focus Timer",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(5, 10, 15).forEach { mins ->
                        FilterChip(
                            selected = false,
                            onClick = { onStartLessonTimer(mins) },
                            label = { Text("${mins}m") }
                        )
                    }
                    if (classroom.lessonTimerEndMs > System.currentTimeMillis()) {
                        FilterChip(
                            selected = true,
                            onClick = { onStartLessonTimer(0) },
                            label = { Text("Clear Timer") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
private fun ControlToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Slate700)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
fun LivePollSection(
    activePoll: LivePoll?,
    currentUid: String,
    isStaff: Boolean,
    onVote: (LivePoll, Int) -> Unit,
    onClosePoll: (String) -> Unit,
    onOpenCreatePoll: () -> Unit,
    lightSurface: Boolean = false
) {
    val bg = if (lightSurface) EmeraldContainer.copy(alpha = 0.35f) else Slate900
    val border = if (lightSurface) EmeraldPrimary.copy(alpha = 0.3f) else Slate700
    val titleColor = if (lightSurface) EmeraldDeep else PureWhite
    val subColor = if (lightSurface) Slate700 else Slate400

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
        border = BorderStroke(1.dp, border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Poll, contentDescription = null, tint = EmeraldLight)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "LIVE QUICK POLL",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldLight,
                    modifier = Modifier.weight(1f)
                )
                if (isStaff && activePoll == null) {
                    TextButton(onClick = onOpenCreatePoll) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Create Poll")
                    }
                } else if (isStaff && activePoll != null) {
                    TextButton(onClick = { onClosePoll(activePoll.id) }) {
                        Text("Close Poll", color = RoseDanger)
                    }
                }
            }

            if (activePoll == null) {
                Text(
                    text = "Launch a live multiple-choice check-in for students.",
                    style = MaterialTheme.typography.bodySmall,
                    color = subColor
                )
            } else {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = activePoll.question,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = titleColor
                )
                Spacer(modifier = Modifier.height(8.dp))
                val hasVoted = currentUid in activePoll.votedUids
                val totalVotes = activePoll.optionCounts.sum().coerceAtLeast(1L)
                activePoll.options.forEachIndexed { idx, opt ->
                    val count = activePoll.optionCounts.getOrElse(idx) { 0L }
                    val pct = (count.toFloat() / totalVotes.toFloat()).coerceIn(0f, 1f)
                    Surface(
                        onClick = { if (!hasVoted) onVote(activePoll, idx) },
                        enabled = !hasVoted && activePoll.active,
                        color = if (lightSurface) PureWhite else Slate800,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .testTag("poll_option_$idx")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = opt,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = titleColor,
                                    modifier = Modifier.weight(1f)
                                )
                                if (hasVoted || isStaff) {
                                    Text(
                                        text = "$count (${(pct * 100).toInt()}%)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldLight,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            if (hasVoted || isStaff) {
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { pct },
                                    color = EmeraldPrimary,
                                    trackColor = if (lightSurface) Slate200 else Slate700,
                                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50))
                                )
                            }
                        }
                    }
                }
                if (isStaff) {
                    Spacer(modifier = Modifier.height(4.dp))
                    TextButton(onClick = onOpenCreatePoll) {
                        Text("+ New Poll", color = EmeraldLight)
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateQuickPollDialog(
    onDismiss: () -> Unit,
    onCreate: (question: String, options: List<String>) -> Unit
) {
    var question by remember { mutableStateOf("") }
    var opt1 by remember { mutableStateOf("Yes, clear!") }
    var opt2 by remember { mutableStateOf("Please repeat") }
    var opt3 by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Live Poll") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = { Text("Poll Question") },
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = opt1,
                    onValueChange = { opt1 = it },
                    label = { Text("Option 1") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = opt2,
                    onValueChange = { opt2 = it },
                    label = { Text("Option 2") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = opt3,
                    onValueChange = { opt3 = it },
                    label = { Text("Option 3 (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val opts = listOf(opt1, opt2, opt3).filter { it.isNotBlank() }
                    onCreate(question, opts)
                },
                enabled = question.trim().length >= 2 && opt1.isNotBlank() && opt2.isNotBlank()
            ) {
                Text("Launch Poll")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
