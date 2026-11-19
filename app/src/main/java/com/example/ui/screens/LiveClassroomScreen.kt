package com.example.ui.screens

import android.Manifest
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BackHand
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.Classroom
import com.example.data.model.LiveParticipant
import com.example.data.model.LivePoll
import com.example.data.model.UserProfile
import com.example.media.PermissionUtils
import com.example.media.micLevelFlow
import com.example.ui.components.RoleBadgeChip
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import kotlinx.coroutines.delay

private data class WhiteboardStroke(
    val points: List<Offset>,
    val color: Color
)

@Composable
fun LiveClassroomScreen(
    classroom: Classroom,
    profile: UserProfile,
    participants: List<LiveParticipant>,
    polls: List<LivePoll>,
    onSyncPresence: (cameraEnabled: Boolean, micMuted: Boolean, handRaised: Boolean, speaking: Boolean, reaction: String) -> Unit,
    onMuteParticipant: (participantUid: String, muted: Boolean, lowerHand: Boolean) -> Unit,
    onMuteAllStudents: () -> Unit,
    onCreatePoll: (question: String, options: List<String>) -> Unit,
    onVotePoll: (poll: LivePoll, optionIndex: Int) -> Unit,
    onClosePoll: (pollId: String) -> Unit,
    onEndSessionForAll: () -> Unit,
    onLeaveRoom: () -> Unit
) {
    val context = LocalContext.current
    val isStaff = profile.parsedRole.isStaff

    var hasCameraPerm by remember { mutableStateOf(PermissionUtils.hasCamera(context)) }
    var hasAudioPerm by remember { mutableStateOf(PermissionUtils.hasAudio(context)) }

    var cameraEnabled by remember { mutableStateOf(hasCameraPerm && isStaff) }
    var useFrontCamera by remember { mutableStateOf(true) }
    var micMuted by remember { mutableStateOf(!hasAudioPerm || !isStaff) }
    var handRaised by remember { mutableStateOf(false) }
    var activeReaction by remember { mutableStateOf("") }
    var showWhiteboard by remember { mutableStateOf(false) }
    var showCreatePollDialog by remember { mutableStateOf(false) }
    var showPollsSheet by remember { mutableStateOf(true) }

    val strokes = remember { mutableStateListOf<WhiteboardStroke>() }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var brushColor by remember { mutableStateOf(EmeraldLight) }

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

    // Real microphone RMS amplitude metering when mic is unmuted
    var micLevel by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(micMuted, hasAudioPerm) {
        micLevelFlow(active = !micMuted, hasPermission = hasAudioPerm).collect { level ->
            micLevel = level
        }
    }
    val isSpeakingNow = !micMuted && micLevel > 0.14f

    // Respect remote staff mute on our participant record
    val myRemoteRecord = participants.firstOrNull { it.uid == profile.uid }
    LaunchedEffect(myRemoteRecord?.micMuted, myRemoteRecord?.handRaised) {
        if (myRemoteRecord != null && myRemoteRecord.micMuted && !micMuted && !isStaff) {
            micMuted = true
        }
    }

    // Sync local presence to Firestore / Demo store
    LaunchedEffect(cameraEnabled, micMuted, handRaised, isSpeakingNow, activeReaction) {
        onSyncPresence(cameraEnabled, micMuted, handRaised, isSpeakingNow, activeReaction)
    }

    // Auto-clear reaction after 4 seconds
    LaunchedEffect(activeReaction) {
        if (activeReaction.isNotBlank()) {
            delay(4000L)
            activeReaction = ""
        }
    }

    BackHandler {
        onLeaveRoom()
    }

    val animatedRingScale by animateFloatAsState(
        targetValue = if (!micMuted) (1f + micLevel * 0.25f) else 1f,
        label = "micRing"
    )

    val activePoll = polls.firstOrNull { it.active }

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
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Surface(
                    color = RoseDanger,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "LIVE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = classroom.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${participants.size} in room • ${if (micMuted) "Mic Muted" else "Voice Live"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate400
                    )
                }
                if (isStaff) {
                    OutlinedButton(
                        onClick = onMuteAllStudents,
                        border = BorderStroke(1.dp, Slate700),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("live_mute_all_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = "Mute all students",
                            tint = AmberWarning,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Mute All", color = PureWhite, style = MaterialTheme.typography.labelMedium)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }
                IconButton(
                    onClick = onLeaveRoom,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("close_live_room_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Minimize Live Room", tint = PureWhite)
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
                // Local Video / Voice Stage Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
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
                        // Voice / Avatar Stage View
                        Column(
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size((76 * animatedRingScale).dp)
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

                    // Overlay Badges (Name, Role, Audio Meter, Camera Flip)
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
                    Text("React:", style = MaterialTheme.typography.labelMedium, color = Slate400)
                    listOf("✋", "✨", "👍", "🤲").forEach { emoji ->
                        Surface(
                            onClick = { activeReaction = emoji },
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
                                Text(
                                    text = "Classroom Whiteboard",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhite,
                                    modifier = Modifier.weight(1f)
                                )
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
                            Spacer(modifier = Modifier.height(6.dp))
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Slate950)
                                    .pointerInput(brushColor) {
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

                // Live Quick Poll Card (or Staff Create Poll Prompt)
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
                            ParticipantStageTile(
                                participant = participant,
                                isStaffViewer = isStaff,
                                isSelf = participant.uid == profile.uid,
                                onToggleMute = {
                                    onMuteParticipant(participant.uid, !participant.micMuted, participant.handRaised)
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
                        .padding(horizontal = 8.dp, vertical = 10.dp)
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
                            } else {
                                cameraEnabled = !cameraEnabled
                            }
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (cameraEnabled) EmeraldPrimary else Slate800,
                            contentColor = PureWhite
                        ),
                        modifier = Modifier.size(48.dp).testTag("live_camera_button")
                    ) {
                        Icon(
                            if (cameraEnabled) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                            contentDescription = if (cameraEnabled) "Turn camera off" else "Turn camera on"
                        )
                    }

                    // Raise Hand
                    FilledIconButton(
                        onClick = { handRaised = !handRaised },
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

                    // Leave or End Class
                    FilledIconButton(
                        onClick = {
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

    if (showCreatePollDialog) {
        CreateQuickPollDialog(
            onDismiss = { showCreatePollDialog = false },
            onCreate = { q, opts ->
                onCreatePoll(q, opts)
                showCreatePollDialog = false
            }
        )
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
    onToggleMute: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Slate900),
        border = BorderStroke(
            width = if (participant.speaking || participant.handRaised) 1.5.dp else 1.dp,
            color = when {
                participant.handRaised -> AmberWarning
                participant.speaking -> EmeraldLight
                else -> Slate700
            }
        ),
        modifier = Modifier.width(156.dp)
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
                    imageVector = if (participant.micMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = if (participant.micMuted) Slate400 else EmeraldLight,
                    modifier = Modifier.size(15.dp)
                )
            }
            if (isStaffViewer && !isSelf && !participant.parsedRole.isStaff) {
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onToggleMute,
                    border = BorderStroke(1.dp, Slate700),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.fillMaxWidth().height(34.dp)
                ) {
                    Text(
                        text = if (participant.micMuted) "Allow Mic" else "Mute",
                        style = MaterialTheme.typography.labelSmall,
                        color = PureWhite
                    )
                }
            }
        }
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
