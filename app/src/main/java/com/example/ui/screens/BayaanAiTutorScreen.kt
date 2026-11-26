package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.example.media.AppAudioRouter
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.AiChatMessage
import com.example.ai.AiModelOption
import com.example.ai.AiTutorPersona
import com.example.ai.BayaanAiTutorViewModel
import com.example.ai.LiveTranscriptLine
import com.example.ai.LiveVoiceOption
import com.example.ai.LiveVoiceStatus
import com.example.data.model.Classroom
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.SkyInfo
import com.example.ui.theme.Slate600

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BayaanAiTutorScreen(
    selectedClassroom: Classroom?,
    initialModeTab: Int = 0,
    onClose: () -> Unit,
    aiViewModel: BayaanAiTutorViewModel = viewModel()
) {
    BackHandler {
        aiViewModel.stopLiveVoiceConversation()
        onClose()
    }

    val uiState by aiViewModel.uiState.collectAsStateWithLifecycle()
    var activeTab by remember(initialModeTab) { mutableIntStateOf(initialModeTab.coerceIn(0, 1)) }

    LaunchedEffect(selectedClassroom?.id) {
        aiViewModel.setCourseContext(
            courseTitle = selectedClassroom?.title.orEmpty(),
            divisionLabel = selectedClassroom?.parsedDivision?.shortLabel.orEmpty()
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(
                        onClick = {
                            aiViewModel.stopLiveVoiceConversation()
                            onClose()
                        },
                        modifier = Modifier.size(48.dp).testTag("ai_tutor_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Classroom")
                    }
                },
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Bayaan AI Studio",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = if (activeTab == 0) {
                                "${uiState.selectedModel.label} • ${if (uiState.searchGroundingEnabled) "Google Search ON" else "Direct Tutor"}"
                            } else {
                                "Gemini Live Voice • ${BayaanAiTutorViewModel.LIVE_VOICE_MODEL_ID}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate600,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    if (activeTab == 0 && uiState.messages.isNotEmpty()) {
                        IconButton(
                            onClick = aiViewModel::clearChat,
                            modifier = Modifier.size(48.dp).testTag("ai_tutor_clear_chat_button")
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear Chat History")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            PrimaryTabRow(
                selectedTabIndex = activeTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = EmeraldPrimary
            ) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    icon = { Icon(Icons.Rounded.Psychology, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    text = { Text("Gemini Tutor & Search") },
                    modifier = Modifier.testTag("ai_tab_chat")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    icon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    text = { Text("Live Voice (Audio)") },
                    modifier = Modifier.testTag("ai_tab_voice")
                )
            }

            if (activeTab == 0) {
                GeminiChatPane(
                    uiState = uiState,
                    onSelectModel = aiViewModel::selectModel,
                    onSelectPersona = aiViewModel::selectPersona,
                    onToggleSearchGrounding = aiViewModel::toggleSearchGrounding,
                    onToggleMapsGrounding = aiViewModel::toggleMapsGrounding,
                    onSendMessage = aiViewModel::sendMessage,
                    onDismissError = aiViewModel::dismissError
                )
            } else {
                GeminiLiveVoicePane(
                    uiState = uiState,
                    onSelectPersona = aiViewModel::selectPersona,
                    onSelectVoice = aiViewModel::selectVoice,
                    onStartLive = aiViewModel::startLiveVoiceConversation,
                    onStopLive = aiViewModel::stopLiveVoiceConversation,
                    onSendTextToLive = aiViewModel::sendTextPromptToLiveSession,
                    onDismissError = aiViewModel::dismissError
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GeminiChatPane(
    uiState: com.example.ai.AiTutorUiState,
    onSelectModel: (AiModelOption) -> Unit,
    onSelectPersona: (AiTutorPersona) -> Unit,
    onToggleSearchGrounding: (Boolean) -> Unit,
    onToggleMapsGrounding: (Boolean) -> Unit,
    onSendMessage: (String) -> Unit,
    onDismissError: () -> Unit
) {
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(uiState.messages.size, uiState.messages.lastOrNull()?.text?.length) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Controls: Persona + Model + Search/Maps Grounding toggles
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp)
                ) {
                    items(AiTutorPersona.entries) { persona ->
                        FilterChip(
                            selected = uiState.selectedPersona == persona,
                            onClick = { onSelectPersona(persona) },
                            label = { Text(persona.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = EmeraldDeep
                            ),
                            modifier = Modifier.testTag("ai_persona_${persona.name.lowercase()}")
                        )
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp)
                ) {
                    item {
                        FilterChip(
                            selected = uiState.searchGroundingEnabled,
                            onClick = { onToggleSearchGrounding(!uiState.searchGroundingEnabled) },
                            leadingIcon = { Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Google Search") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SkyContainer,
                                selectedLabelColor = SkyInfo
                            ),
                            modifier = Modifier.testTag("ai_toggle_google_search")
                        )
                    }
                    item {
                        FilterChip(
                            selected = uiState.mapsGroundingEnabled,
                            onClick = { onToggleMapsGrounding(!uiState.mapsGroundingEnabled) },
                            leadingIcon = { Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Google Maps") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberContainer,
                                selectedLabelColor = AmberWarning
                            ),
                            modifier = Modifier.testTag("ai_toggle_google_maps")
                        )
                    }
                    items(AiModelOption.entries) { m ->
                        FilterChip(
                            selected = uiState.selectedModel == m,
                            onClick = { onSelectModel(m) },
                            label = { Text(m.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = IndigoContainer,
                                selectedLabelColor = IndigoAccent
                            ),
                            modifier = Modifier.testTag("ai_model_${m.name.lowercase()}")
                        )
                    }
                }
            }
        }

        if (uiState.errorMessage != null) {
            Surface(
                color = RoseContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Text(
                        text = uiState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = RoseDanger,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onDismissError, modifier = Modifier.height(48.dp)) {
                        Text("Dismiss", color = RoseDanger)
                    }
                }
            }
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (uiState.messages.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = EmeraldContainer.copy(alpha = 0.35f)),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                text = "Assalamu alaikum! ${uiState.selectedPersona.label}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldDeep
                            )
                            Text(
                                text = "${uiState.selectedPersona.shortDescription}. Powered by Firebase AI Logic (${uiState.selectedModel.modelId}) with live Google Search citations.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate600
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "Explain Noon Sakinah rules with Surah Al-Mulk examples",
                                    "Search recent Muslim youth robotics & STEM competitions",
                                    "Teach me Python loops by building a simple Discord bot command"
                                ).forEach { starter ->
                                    OutlinedButton(
                                        onClick = { onSendMessage(starter) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text(starter, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                items(uiState.messages, key = { it.id }) { msg ->
                    AiMessageBubble(
                        message = msg,
                        onOpenSource = { url ->
                            try {
                                uriHandler.openUri(url)
                            } catch (_: Exception) {
                            }
                        }
                    )
                }
            }
        }

        Surface(
            tonalElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Ask ${uiState.selectedPersona.label}...") },
                    maxLines = 4,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_chat_input")
                )
                Button(
                    onClick = {
                        val toSend = draft
                        draft = ""
                        onSendMessage(toSend)
                    },
                    enabled = draft.isNotBlank() && !uiState.isGenerating,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ai_chat_send_button")
                ) {
                    if (uiState.isGenerating) {
                        CircularProgressIndicator(color = PureWhite, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    } else {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send prompt")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiMessageBubble(
    message: AiChatMessage,
    onOpenSource: (String) -> Unit
) {
    Row(
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start,
        modifier = Modifier.fillMaxWidth()
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (message.isUser) EmeraldPrimary else MaterialTheme.colorScheme.surface
            ),
            border = if (message.isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.widthIn(max = 520.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(14.dp)
            ) {
                if (!message.isUser && message.text.isBlank() && message.isStreaming) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Thinking & searching...", style = MaterialTheme.typography.bodySmall, color = Slate600)
                    }
                } else {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (message.isUser) PureWhite else MaterialTheme.colorScheme.onSurface
                    )
                }

                if (message.sources.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (message.sources.any { it.isMaps }) "Sources (Google Search & Google Maps)" else "Grounded Google Search Sources",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldDeep
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            message.sources.take(5).forEach { src ->
                                OutlinedButton(
                                    onClick = { onOpenSource(src.uri) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (src.isMaps) Icons.Rounded.Map else Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (src.isMaps) "${src.title} • Google Maps" else src.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                if (!message.searchSuggestionHtml.isNullOrBlank()) {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = false
                                loadDataWithBaseURL(null, message.searchSuggestionHtml, "text/html", "UTF-8", null)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GeminiLiveVoicePane(
    uiState: com.example.ai.AiTutorUiState,
    onSelectPersona: (AiTutorPersona) -> Unit,
    onSelectVoice: (LiveVoiceOption) -> Unit,
    onStartLive: () -> Unit,
    onStopLive: () -> Unit,
    onSendTextToLive: (String) -> Unit,
    onDismissError: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var liveTextNudge by remember { mutableStateOf("") }
    var micDeniedMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(uiState.liveStatus) {
        if (uiState.liveStatus == LiveVoiceStatus.CONNECTING || uiState.liveStatus == LiveVoiceStatus.ACTIVE) {
            AppAudioRouter.enableCommunicationSpeaker(context, speakerOn = true)
        } else {
            AppAudioRouter.restoreAudio(context)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            AppAudioRouter.restoreAudio(context)
        }
    }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micDeniedMessage = null
            onStartLive()
        } else {
            micDeniedMessage = "Microphone permission is required for real-time voice conversations with Gemini Live."
        }
    }

    val pulse = rememberInfiniteTransition(label = "live_orb_pulse")
    val orbScale by pulse.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(animation = tween(900), repeatMode = RepeatMode.Reverse),
        label = "orb_scale"
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Voice & Persona selector
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(LiveVoiceOption.entries) { voice ->
                FilterChip(
                    selected = uiState.selectedVoice == voice,
                    onClick = { onSelectVoice(voice) },
                    enabled = uiState.liveStatus == LiveVoiceStatus.IDLE || uiState.liveStatus == LiveVoiceStatus.ERROR,
                    label = { Text(voice.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldContainer,
                        selectedLabelColor = EmeraldDeep
                    ),
                    modifier = Modifier.testTag("live_voice_${voice.voiceName.lowercase()}")
                )
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(AiTutorPersona.entries) { persona ->
                FilterChip(
                    selected = uiState.selectedPersona == persona,
                    onClick = { onSelectPersona(persona) },
                    enabled = uiState.liveStatus == LiveVoiceStatus.IDLE || uiState.liveStatus == LiveVoiceStatus.ERROR,
                    label = { Text(persona.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SkyContainer,
                        selectedLabelColor = SkyInfo
                    )
                )
            }
        }

        if (uiState.liveErrorMessage != null || micDeniedMessage != null) {
            Surface(
                color = RoseContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Text(
                        text = micDeniedMessage ?: uiState.liveErrorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = RoseDanger,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            micDeniedMessage = null
                            onDismissError()
                        },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Close", color = RoseDanger)
                    }
                }
            }
        }

        // Live Voice Stage Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = EmeraldContainer.copy(alpha = 0.3f)),
            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(84.dp)
                        .scale(if (uiState.liveStatus == LiveVoiceStatus.ACTIVE) orbScale else 1f)
                        .background(
                            color = when (uiState.liveStatus) {
                                LiveVoiceStatus.ACTIVE -> EmeraldPrimary
                                LiveVoiceStatus.CONNECTING -> AmberWarning
                                LiveVoiceStatus.ERROR -> RoseDanger
                                LiveVoiceStatus.IDLE -> EmeraldDeep
                            },
                            shape = CircleShape
                        )
                ) {
                    if (uiState.liveStatus == LiveVoiceStatus.CONNECTING) {
                        CircularProgressIndicator(color = PureWhite, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
                    } else {
                        Icon(
                            imageVector = if (uiState.liveStatus == LiveVoiceStatus.ACTIVE) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                            contentDescription = "Gemini Live Voice Orb",
                            tint = PureWhite,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                Text(
                    text = when (uiState.liveStatus) {
                        LiveVoiceStatus.IDLE -> "Real-Time Gemini Live Tutor"
                        LiveVoiceStatus.CONNECTING -> "Connecting bidirectional audio..."
                        LiveVoiceStatus.ACTIVE -> "Live Conversation Active — Speak naturally"
                        LiveVoiceStatus.ERROR -> "Voice Session Interrupted"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldDeep
                )
                Text(
                    text = "Two-way voice coaching with automatic interruption support and live transcripts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600
                )

                if (uiState.liveStatus == LiveVoiceStatus.ACTIVE || uiState.liveStatus == LiveVoiceStatus.CONNECTING) {
                    Button(
                        onClick = onStopLive,
                        colors = ButtonDefaults.buttonColors(containerColor = RoseDanger, contentColor = PureWhite),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("stop_live_voice_button")
                    ) {
                        Icon(Icons.Rounded.CallEnd, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("End Voice Conversation", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = {
                            val hasMic = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasMic) {
                                onStartLive()
                            } else {
                                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("start_live_voice_button")
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Start Live Voice Conversation", fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(
                    onClick = {
                        scope.launch { AppAudioRouter.playClassroomChime(context, "TEST") }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("live_voice_test_speaker_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Test Speaker Audio", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Live Transcripts Feed
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (uiState.liveTranscripts.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Live speech transcripts from you and ${uiState.selectedPersona.label} will appear here in real time.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate600
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(uiState.liveTranscripts, key = { it.id }) { line: LiveTranscriptLine ->
                        Surface(
                            color = if (line.speaker.startsWith("You")) EmeraldContainer.copy(alpha = 0.45f) else SkyContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = line.speaker,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldDeep
                                )
                                Text(line.text, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        if (uiState.liveStatus == LiveVoiceStatus.ACTIVE) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = liveTextNudge,
                    onValueChange = { liveTextNudge = it },
                    placeholder = { Text("Send a text follow-up mid-call...") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val txt = liveTextNudge
                        liveTextNudge = ""
                        onSendTextToLive(txt)
                    },
                    enabled = liveTextNudge.isNotBlank(),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send to voice session")
                }
            }
        }
    }
}
