package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatMessage
import com.example.data.model.Classroom
import com.example.data.model.LivePoll
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.media.LiveChatChannel
import com.example.media.LiveChatFormatting
import com.example.media.LiveSpeechRecognizerController
import com.example.media.PermissionUtils
import com.example.media.VoiceNotePlayer
import com.example.media.VoiceNoteRecorder
import com.example.ui.components.RoleBadgeChip
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600
import com.google.firebase.Timestamp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Locale

private val chatEmojiChoices = listOf("👍", "❤️", "🔥", "🌟", "✅")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveMessagingTab(
    classroom: Classroom,
    profile: UserProfile,
    messagesState: UiState<List<ChatMessage>>,
    activePoll: LivePoll? = null,
    onSendMessage: (String) -> Unit,
    onSendVoiceNote: (durationSec: Long, localPath: String) -> Unit = { _, _ -> },
    onTogglePin: (ChatMessage) -> Unit,
    onToggleMuteStudentChat: (Boolean) -> Unit,
    onVotePoll: (LivePoll, Int) -> Unit = { _, _ -> },
    onClosePoll: (String) -> Unit = {},
    onFeedback: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isStaff = profile.parsedRole.isStaff
    val isStudentMuted = profile.parsedRole == UserRole.STUDENT && classroom.isStudentChatMuted(profile.uid)
    val isIndividuallyTimedOut = profile.uid in classroom.mutedChatStudentUids
    var draft by remember(classroom.id) { mutableStateOf("") }
    var searchQuery by remember(classroom.id) { mutableStateOf("") }
    var showSearchBar by remember(classroom.id) { mutableStateOf(false) }
    var pinnedOnly by remember(classroom.id) { mutableStateOf(false) }
    var starredOnly by remember(classroom.id) { mutableStateOf(false) }
    var selectedChannel by remember(classroom.id) { mutableStateOf<LiveChatChannel?>(null) }
    var replyTarget by remember(classroom.id) { mutableStateOf<ChatMessage?>(null) }
    val starredIds = remember(classroom.id) { mutableStateMapOf<String, Boolean>() }
    val messageReactions = remember(classroom.id) { mutableStateMapOf<String, Map<String, Int>>() }

    val voiceRecorder = remember(context) { VoiceNoteRecorder(context) }
    val voicePlayer = remember { VoiceNotePlayer() }
    var isRecording by remember(classroom.id) { mutableStateOf(false) }
    var recordingSeconds by remember(classroom.id) { mutableLongStateOf(0L) }
    var playingMessageId by remember { mutableStateOf<String?>(null) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }

    var isDictatingTranscript by remember(classroom.id) { mutableStateOf(false) }
    var interimTranscript by remember(classroom.id) { mutableStateOf("") }

    val speechController = remember(context, classroom.id) {
        LiveSpeechRecognizerController(
            context = context,
            onPartialResult = { partial -> interimTranscript = partial },
            onFinalResult = { spoken ->
                val activeCh = selectedChannel ?: LiveChatChannel.VOICE_TRANSCRIPTS
                val textOut = LiveChatFormatting.encode(
                    channel = activeCh,
                    body = "[Live Transcript] $spoken"
                )
                onSendMessage(textOut)
                interimTranscript = ""
            },
            onError = { err -> onFeedback(err) },
            onListeningChanged = { listening -> isDictatingTranscript = listening }
        )
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (voiceRecorder.startRecording()) {
                isRecording = true
                recordingSeconds = 0L
            } else {
                onFeedback("Microphone unavailable on this device.")
            }
        } else {
            onFeedback("Microphone permission is needed to record voice notes & transcripts.")
        }
    }

    val transcriptPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            speechController.start()
        } else {
            onFeedback("Microphone permission is required for live speech-to-text transcripts.")
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            while (isRecording) {
                delay(1000L)
                recordingSeconds += 1L
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            voiceRecorder.cancel()
            voicePlayer.stop()
            speechController.destroy()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Staff Mute Student Chat Control Bar
        if (isStaff) {
            Surface(
                color = if (classroom.muteStudentChat) RoseContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = if (classroom.muteStudentChat) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = if (classroom.muteStudentChat) RoseDanger else EmeraldPrimary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mute Student Chat",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (classroom.muteStudentChat) {
                                "Students cannot post messages during live lesson"
                            } else {
                                "All class members can participate"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate600
                        )
                    }
                    Switch(
                        checked = classroom.muteStudentChat,
                        onCheckedChange = onToggleMuteStudentChat,
                        modifier = Modifier.testTag("mute_student_chat_switch")
                    )
                }
            }
        }

        // Pinned Announcement Banner
        if (classroom.pinnedAnnouncementText.isNotBlank()) {
            Surface(
                color = EmeraldContainer.copy(alpha = 0.6f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = "Pinned Announcement",
                        tint = EmeraldDeep,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PINNED ANNOUNCEMENT",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldDeep
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = classroom.pinnedAnnouncementText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Active Live Quick Poll Card inline in Chat
        if (activePoll != null) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                LivePollSection(
                    activePoll = activePoll,
                    currentUid = profile.uid,
                    isStaff = isStaff,
                    onVote = onVotePoll,
                    onClosePoll = onClosePoll,
                    onOpenCreatePoll = {},
                    lightSurface = true
                )
            }
        }

        // Discord-style Text Channel Selector Strip
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                FilterChip(
                    selected = selectedChannel == null,
                    onClick = { selectedChannel = null },
                    leadingIcon = { Icon(Icons.Rounded.Tag, contentDescription = null, modifier = Modifier.size(15.dp)) },
                    label = { Text("All Channels") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldContainer,
                        selectedLabelColor = EmeraldDeep
                    ),
                    modifier = Modifier.testTag("chat_channel_all")
                )
            }
            items(LiveChatChannel.entries) { ch ->
                FilterChip(
                    selected = selectedChannel == ch,
                    onClick = { selectedChannel = if (selectedChannel == ch) null else ch },
                    label = { Text(ch.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldContainer,
                        selectedLabelColor = EmeraldDeep
                    ),
                    modifier = Modifier.testTag("chat_channel_${ch.name.lowercase()}")
                )
            }
        }

        // Chat Search, Pinned, Starred & Playback Speed Strip
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                FilterChip(
                    selected = pinnedOnly,
                    onClick = { pinnedOnly = !pinnedOnly },
                    leadingIcon = {
                        Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("Pinned") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldContainer,
                        selectedLabelColor = EmeraldDeep
                    ),
                    modifier = Modifier.testTag("chat_pinned_filter_chip")
                )
            }
            item {
                FilterChip(
                    selected = starredOnly,
                    onClick = { starredOnly = !starredOnly },
                    leadingIcon = {
                        Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("Starred") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AmberContainer,
                        selectedLabelColor = AmberWarning
                    ),
                    modifier = Modifier.testTag("chat_starred_filter_chip")
                )
            }
            item {
                FilterChip(
                    selected = showSearchBar,
                    onClick = {
                        showSearchBar = !showSearchBar
                        if (!showSearchBar) searchQuery = ""
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("Search") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldContainer,
                        selectedLabelColor = EmeraldDeep
                    ),
                    modifier = Modifier.testTag("chat_search_toggle_chip")
                )
            }
            item {
                val speedLabel = if (playbackSpeed == 1.0f) "1x Audio" else "${playbackSpeed}x Audio"
                AssistChip(
                    onClick = {
                        playbackSpeed = when (playbackSpeed) {
                            1.0f -> 1.5f
                            1.5f -> 2.0f
                            else -> 1.0f
                        }
                    },
                    label = { Text(speedLabel) },
                    modifier = Modifier.testTag("voice_playback_speed_chip")
                )
            }
        }

        if (showSearchBar) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search messages or sender...") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("chat_search_input")
            )
        }

        if (isDictatingTranscript || interimTranscript.isNotBlank()) {
            Surface(
                color = RoseContainer.copy(alpha = 0.65f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, RoseDanger.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
                    Icon(Icons.Rounded.ClosedCaption, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = interimTranscript.ifBlank { "Listening for live transcript... speak clearly" },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = RoseDanger,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { speechController.stop() }) {
                        Text("Stop", color = RoseDanger)
                    }
                }
            }
        }

        // Messages Feed
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (messagesState) {
                is UiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                is UiState.Error -> {
                    Text(
                        text = messagesState.message,
                        color = RoseDanger,
                        modifier = Modifier.align(Alignment.Center).padding(16.dp)
                    )
                }
                is UiState.Success -> {
                    val q = searchQuery.trim()
                    val messages = messagesState.data.filter { msg ->
                        val decoded = LiveChatFormatting.decode(msg.text)
                        val matchesChannel = selectedChannel == null || decoded.channel == selectedChannel
                        val matchesStar = !starredOnly || (starredIds[msg.id] == true)
                        matchesChannel &&
                            matchesStar &&
                            (!pinnedOnly || msg.pinned) &&
                            (q.isEmpty() || msg.text.contains(q, ignoreCase = true) || msg.senderName.contains(q, ignoreCase = true))
                    }
                    if (messages.isEmpty()) {
                        Text(
                            text = if (pinnedOnly || starredOnly || selectedChannel != null || q.isNotEmpty()) {
                                "No matching messages in this channel filter."
                            } else {
                                "No messages yet. Start the class conversation!"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Slate600,
                            modifier = Modifier.align(Alignment.Center).padding(24.dp)
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(messages, key = { it.id }) { msg ->
                                val decoded = LiveChatFormatting.decode(msg.text)
                                val isStarred = starredIds[msg.id] == true
                                val reactionsForMsg = messageReactions[msg.id].orEmpty()
                                MessageBubbleCard(
                                    message = msg,
                                    decoded = decoded,
                                    isOwnMessage = msg.senderId == profile.uid,
                                    canPin = isStaff,
                                    isStarred = isStarred,
                                    reactions = reactionsForMsg,
                                    isPlayingAudio = playingMessageId == msg.id,
                                    playbackSpeed = playbackSpeed,
                                    onToggleAudioPlay = {
                                        if (playingMessageId == msg.id) {
                                            voicePlayer.stop()
                                            playingMessageId = null
                                        } else {
                                            playingMessageId = msg.id
                                            voicePlayer.play(
                                                path = msg.audioLocalPath,
                                                context = context,
                                                speed = playbackSpeed,
                                                onComplete = { playingMessageId = null },
                                                onUnavailable = {
                                                    playingMessageId = null
                                                    onFeedback("Voice recording is stored on the sender's device.")
                                                }
                                            )
                                        }
                                    },
                                    onTogglePin = { onTogglePin(msg) },
                                    onReply = { replyTarget = msg },
                                    onToggleStar = {
                                        starredIds[msg.id] = !isStarred
                                    },
                                    onReactEmoji = { emoji ->
                                        val cur = messageReactions[msg.id].orEmpty().toMutableMap()
                                        cur[emoji] = (cur[emoji] ?: 0) + 1
                                        messageReactions[msg.id] = cur
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Composer Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isStudentMuted) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeOff, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isIndividuallyTimedOut && !classroom.muteStudentChat) {
                            "Your chat is paused on timeout by the teacher."
                        } else {
                            "Student chat is muted by the teacher during this live lesson."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = RoseDanger
                    )
                }
            } else if (isRecording) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(RoseContainer.copy(alpha = 0.5f))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(RoseDanger)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = String.format(
                            Locale.US,
                            "Recording Recitation %d:%02d...",
                            recordingSeconds / 60L,
                            recordingSeconds % 60L
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = RoseDanger,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            voiceRecorder.cancel()
                            isRecording = false
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cancel voice note", tint = Slate600)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    FilledIconButton(
                        onClick = {
                            isRecording = false
                            val result = voiceRecorder.stopRecording()
                            if (result != null) {
                                onSendVoiceNote(result.second, result.first.absolutePath)
                            } else {
                                onFeedback("Recording was too short or microphone was unavailable.")
                            }
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = PureWhite
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("stop_send_voice_note_button")
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = "Stop and send voice note")
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Reply Preview Banner (WhatsApp-style quote)
                    replyTarget?.let { target ->
                        val decodedTarget = LiveChatFormatting.decode(target.text)
                        Surface(
                            color = EmeraldContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = null, tint = EmeraldDeep, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Replying to ${target.senderName}: ${decodedTarget.body}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldDeep,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { replyTarget = null },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Cancel reply", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val quickReplies = listOf(
                            "@Teacher",
                            "@Class",
                            "Assalamu alaikum!",
                            "JazakAllahu khayran",
                            "Ready to recite"
                        )
                        items(quickReplies) { snippet ->
                            AssistChip(
                                onClick = { draft = if (draft.isBlank()) snippet else "$draft $snippet" },
                                label = { Text(snippet, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        IconButton(
                            onClick = {
                                if (PermissionUtils.hasAudio(context)) {
                                    if (voiceRecorder.startRecording()) {
                                        isRecording = true
                                        recordingSeconds = 0L
                                    } else {
                                        onFeedback("Microphone unavailable on this device.")
                                    }
                                } else {
                                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("record_voice_note_button")
                        ) {
                            Icon(
                                Icons.Rounded.Mic,
                                contentDescription = "Record Voice Recitation Note",
                                tint = EmeraldPrimary
                            )
                        }
                        IconButton(
                            onClick = {
                                if (isDictatingTranscript) {
                                    speechController.stop()
                                } else if (PermissionUtils.hasAudio(context)) {
                                    speechController.start()
                                } else {
                                    transcriptPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("dictate_transcript_chat_button")
                        ) {
                            Icon(
                                Icons.Rounded.ClosedCaption,
                                contentDescription = "Dictate Live Transcript",
                                tint = if (isDictatingTranscript) RoseDanger else EmeraldPrimary
                            )
                        }
                        val activeTargetChannel = selectedChannel ?: LiveChatChannel.GENERAL
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            placeholder = { Text("Message ${activeTargetChannel.label}...") },
                            maxLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_message_input")
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        FilledIconButton(
                            onClick = {
                                if (draft.isNotBlank()) {
                                    val encoded = LiveChatFormatting.encode(
                                        channel = activeTargetChannel,
                                        body = draft,
                                        replyToSender = replyTarget?.senderName,
                                        replyToSnippet = replyTarget?.let { LiveChatFormatting.decode(it.text).body }
                                    )
                                    onSendMessage(encoded)
                                    draft = ""
                                    replyTarget = null
                                }
                            },
                            enabled = draft.isNotBlank(),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = PureWhite
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("send_message_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send message")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MessageBubbleCard(
    message: ChatMessage,
    decoded: com.example.media.DecodedChatMessage,
    isOwnMessage: Boolean,
    canPin: Boolean,
    isStarred: Boolean,
    reactions: Map<String, Int>,
    isPlayingAudio: Boolean,
    playbackSpeed: Float,
    onToggleAudioPlay: () -> Unit,
    onTogglePin: () -> Unit,
    onReply: () -> Unit,
    onToggleStar: () -> Unit,
    onReactEmoji: (String) -> Unit
) {
    val timeText = remember(message.createdAt) {
        val date = (message.createdAt ?: Timestamp.now()).toDate()
        SimpleDateFormat("h:mm a", Locale.US).format(date)
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (message.pinned) {
                EmeraldContainer.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (message.pinned) 1.5.dp else 1.dp,
            color = if (message.pinned) EmeraldPrimary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = message.senderName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                RoleBadgeChip(role = message.parsedRole)
                if (decoded.channel != LiveChatChannel.GENERAL) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(color = EmeraldContainer.copy(alpha = 0.7f), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = decoded.channel.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldDeep,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate500
                )
                if (isOwnMessage) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.DoneAll,
                        contentDescription = "Delivered",
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            if (decoded.replyHeader != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "↩ ${decoded.replyHeader}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate600,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            if (message.isVoiceNote) {
                val dur = message.audioDurationSec ?: 1L
                Surface(
                    onClick = onToggleAudioPlay,
                    color = EmeraldContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlayingAudio) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlayingAudio) "Stop voice note" else "Play voice note",
                            tint = EmeraldDeep
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = EmeraldPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isPlayingAudio) "Playing (${playbackSpeed}x)..." else decoded.body,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldDeep,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = String.format(Locale.US, "%d:%02d", dur / 60L, dur % 60L),
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldDeep
                        )
                    }
                }
            } else {
                Text(
                    text = decoded.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                chatEmojiChoices.forEach { emoji ->
                    val count = reactions[emoji] ?: 0
                    Surface(
                        color = if (count > 0) EmeraldContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onReactEmoji(emoji) }
                    ) {
                        Text(
                            text = if (count > 0) "$emoji $count" else emoji,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onReply,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = "Reply to message", tint = Slate600, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = onToggleStar,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = if (isStarred) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = if (isStarred) "Unstar message" else "Star message",
                        tint = if (isStarred) AmberWarning else Slate600,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (canPin) {
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = if (message.pinned) "Unpin message" else "Pin message",
                            tint = if (message.pinned) EmeraldPrimary else Slate500,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
