package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatMessage
import com.example.data.model.Classroom
import com.example.data.model.LivePoll
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.media.PermissionUtils
import com.example.media.VoiceNotePlayer
import com.example.media.VoiceNoteRecorder
import com.example.ui.components.RoleBadgeChip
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

    val voiceRecorder = remember(context) { VoiceNoteRecorder(context) }
    val voicePlayer = remember { VoiceNotePlayer() }
    var isRecording by remember(classroom.id) { mutableStateOf(false) }
    var recordingSeconds by remember(classroom.id) { mutableLongStateOf(0L) }
    var playingMessageId by remember { mutableStateOf<String?>(null) }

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
            onFeedback("Microphone permission is needed to record voice recitation notes.")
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
                    .padding(horizontal = 16.dp, vertical = 8.dp)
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

        // Chat Search & Pinned Filter Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            FilterChip(
                selected = pinnedOnly,
                onClick = { pinnedOnly = !pinnedOnly },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.PushPin,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text("Pinned Only") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EmeraldContainer,
                    selectedLabelColor = EmeraldDeep
                ),
                modifier = Modifier.testTag("chat_pinned_filter_chip")
            )
            FilterChip(
                selected = showSearchBar,
                onClick = {
                    showSearchBar = !showSearchBar
                    if (!showSearchBar) searchQuery = ""
                },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text("Search") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EmeraldContainer,
                    selectedLabelColor = EmeraldDeep
                ),
                modifier = Modifier.testTag("chat_search_toggle_chip")
            )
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
                        (!pinnedOnly || msg.pinned) &&
                            (q.isEmpty() || msg.text.contains(q, ignoreCase = true) || msg.senderName.contains(q, ignoreCase = true))
                    }
                    if (messages.isEmpty()) {
                        Text(
                            text = if (pinnedOnly || q.isNotEmpty()) {
                                "No matching messages found."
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
                                MessageBubbleCard(
                                    message = msg,
                                    isOwnMessage = msg.senderId == profile.uid,
                                    canPin = isStaff,
                                    isPlayingAudio = playingMessageId == msg.id,
                                    onToggleAudioPlay = {
                                        if (playingMessageId == msg.id) {
                                            voicePlayer.stop()
                                            playingMessageId = null
                                        } else {
                                            playingMessageId = msg.id
                                            voicePlayer.play(
                                                path = msg.audioLocalPath,
                                                context = context,
                                                onComplete = { playingMessageId = null },
                                                onUnavailable = {
                                                    playingMessageId = null
                                                    onFeedback("Voice recording is stored on the sender's device.")
                                                }
                                            )
                                        }
                                    },
                                    onTogglePin = { onTogglePin(msg) }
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
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val quickReplies = listOf(
                            "Assalamu alaikum!",
                            "JazakAllahu khayran",
                            "Ready to recite",
                            "Question on lesson"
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
                            .padding(horizontal = 12.dp, vertical = 8.dp)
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
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            placeholder = { Text("Message ${classroom.title}...") },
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
                                    onSendMessage(draft)
                                    draft = ""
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

@Composable
private fun MessageBubbleCard(
    message: ChatMessage,
    isOwnMessage: Boolean,
    canPin: Boolean,
    isPlayingAudio: Boolean,
    onToggleAudioPlay: () -> Unit,
    onTogglePin: () -> Unit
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
            } else if (isOwnMessage) {
                MaterialTheme.colorScheme.surface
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
                Spacer(modifier = Modifier.width(8.dp))
                RoleBadgeChip(role = message.parsedRole)
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate500
                )
                if (canPin) {
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = if (message.pinned) "Unpin announcement" else "Pin announcement",
                            tint = if (message.pinned) EmeraldPrimary else Slate500,
                            modifier = Modifier.size(18.dp)
                        )
                    }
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
                            text = if (isPlayingAudio) "Playing Recitation..." else message.text,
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
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
