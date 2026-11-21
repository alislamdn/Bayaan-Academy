package com.example.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.Chat
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AudioTranscriptionConfig
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.liveAudioConversationConfig
import com.google.firebase.ai.type.liveGenerationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.util.UUID

enum class AiModelOption(
    val modelId: String,
    val label: String,
    val subtitle: String
) {
    BALANCED(
        modelId = "gemini-3.8-flash",
        label = "Gemini 3.8 Flash",
        subtitle = "General Tutor & Search"
    ),
    FAST(
        modelId = "gemini-3.5-flash-lite",
        label = "Gemini 3.5 Flash-Lite",
        subtitle = "Instant Study Answers"
    ),
    DEEP_REASONING(
        modelId = "gemini-4-argon",
        label = "Gemini 4 Argon",
        subtitle = "Deep STEM & Coding"
    )
}

enum class AiTutorPersona(
    val label: String,
    val shortDescription: String,
    val systemInstruction: String
) {
    USTADH_TUTOR(
        label = "Ustadh AI Tutor",
        shortDescription = "Quran, Arabic, Islamic Studies & BA CW/HW",
        systemInstruction = "You are Ustadh AI, an encouraging and knowledgeable tutor for Bayaan Academy students (ES, MS, HS). Explain Tajweed, Arabic grammar, Seerah, and general school subjects clearly with practical examples and respectful Islamic Adab."
    ),
    PYTHON_MENTOR(
        label = "Coding & Bot Mentor",
        shortDescription = "Python, Discord bots & digital security",
        systemInstruction = "You are an encouraging coding instructor helping young Bayaan Academy developers learn Python, build safe Discord bots, and understand cybersecurity and input validation step by step."
    ),
    RESEARCH_GROUNDED(
        label = "Web Research Guide",
        shortDescription = "Current facts & verified web sources",
        systemInstruction = "You are Bayaan Research Guide. Always check Google Search grounding when enabled to give accurate, up-to-date answers with clear factual summaries."
    ),
    HOMEWORK_COACH(
        label = "BA CW/HW Coach",
        shortDescription = "Socratic hints without spoilers",
        systemInstruction = "You are a patient Socratic homework coach at Bayaan Academy. Guide students through their classwork and homework with hints, check questions, and encouragement rather than giving away final answers right away."
    )
}

enum class LiveVoiceOption(val voiceName: String, val label: String) {
    AOEDE("Aoede", "Aoede (Bright)"),
    PUCK("Puck", "Puck (Upbeat)"),
    KORE("Kore", "Kore (Clear)"),
    CHARON("Charon", "Charon (Informative)")
}

data class GroundingSource(
    val title: String,
    val uri: String,
    val isMaps: Boolean = false
)

data class AiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val sources: List<GroundingSource> = emptyList(),
    val searchQueries: List<String> = emptyList(),
    val searchSuggestionHtml: String? = null,
    val isStreaming: Boolean = false
)

data class LiveTranscriptLine(
    val id: String = UUID.randomUUID().toString(),
    val speaker: String,
    val text: String
)

enum class LiveVoiceStatus {
    IDLE,
    CONNECTING,
    ACTIVE,
    ERROR
}

data class AiTutorUiState(
    val selectedModel: AiModelOption = AiModelOption.BALANCED,
    val selectedPersona: AiTutorPersona = AiTutorPersona.USTADH_TUTOR,
    val searchGroundingEnabled: Boolean = true,
    val mapsGroundingEnabled: Boolean = false,
    val messages: List<AiChatMessage> = emptyList(),
    val isGenerating: Boolean = false,
    val errorMessage: String? = null,
    val activeCourseContext: String = "",
    val selectedVoice: LiveVoiceOption = LiveVoiceOption.AOEDE,
    val liveStatus: LiveVoiceStatus = LiveVoiceStatus.IDLE,
    val liveErrorMessage: String? = null,
    val liveTranscripts: List<LiveTranscriptLine> = emptyList()
)

class BayaanAiTutorViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(AiTutorUiState())
    val uiState: StateFlow<AiTutorUiState> = _uiState.asStateFlow()

    private val aiBackend by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI())
    }

    private var cachedModelKey: String? = null
    private var cachedModel: GenerativeModel? = null
    private var activeChat: Chat? = null

    @OptIn(PublicPreviewAPI::class)
    private var liveSession: LiveSession? = null

    fun setCourseContext(courseTitle: String, divisionLabel: String) {
        val next = if (courseTitle.isBlank()) "" else "$courseTitle ($divisionLabel)"
        if (_uiState.value.activeCourseContext != next) {
            _uiState.update { it.copy(activeCourseContext = next) }
            resetChatSession(clearMessages = false)
        }
    }

    fun selectModel(option: AiModelOption) {
        _uiState.update { it.copy(selectedModel = option, errorMessage = null) }
        resetChatSession(clearMessages = false)
    }

    fun selectPersona(persona: AiTutorPersona) {
        _uiState.update { it.copy(selectedPersona = persona, errorMessage = null) }
        resetChatSession(clearMessages = false)
    }

    fun toggleSearchGrounding(enabled: Boolean) {
        _uiState.update { it.copy(searchGroundingEnabled = enabled, errorMessage = null) }
        resetChatSession(clearMessages = false)
    }

    fun toggleMapsGrounding(enabled: Boolean) {
        _uiState.update { it.copy(mapsGroundingEnabled = enabled, errorMessage = null) }
        resetChatSession(clearMessages = false)
    }

    fun selectVoice(voice: LiveVoiceOption) {
        _uiState.update { it.copy(selectedVoice = voice) }
    }

    fun clearChat() {
        _uiState.update { it.copy(messages = emptyList(), errorMessage = null) }
        resetChatSession(clearMessages = true)
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null, liveErrorMessage = null) }
    }

    private fun resetChatSession(clearMessages: Boolean) {
        cachedModelKey = null
        cachedModel = null
        activeChat = null
        if (clearMessages) {
            _uiState.update { it.copy(messages = emptyList()) }
        }
    }

    private fun getOrCreateChat(): Chat {
        val state = _uiState.value
        val key = "${state.selectedModel.modelId}|${state.selectedPersona.name}|${state.searchGroundingEnabled}|${state.mapsGroundingEnabled}|${state.activeCourseContext}"
        val existingChat = activeChat
        if (cachedModelKey == key && existingChat != null) {
            return existingChat
        }

        val tools = buildList {
            if (state.searchGroundingEnabled) add(Tool.googleSearch())
            if (state.mapsGroundingEnabled) add(Tool.googleMaps())
        }

        val fullSystemInstruction = buildString {
            append(state.selectedPersona.systemInstruction)
            if (state.activeCourseContext.isNotBlank()) {
                append("\nActive classroom context: ${state.activeCourseContext}.")
            }
        }

        val model = aiBackend.generativeModel(
            modelName = state.selectedModel.modelId,
            tools = tools.ifEmpty { null },
            systemInstruction = content { text(fullSystemInstruction) }
        )

        val history: List<Content> = state.messages
            .filter { !it.isStreaming && it.text.isNotBlank() }
            .map { msg ->
                content(if (msg.isUser) "user" else "model") { text(msg.text) }
            }

        val chat = model.startChat(history = history)
        cachedModelKey = key
        cachedModel = model
        activeChat = chat
        return chat
    }

    fun sendMessage(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || _uiState.value.isGenerating) return

        val userMsg = AiChatMessage(isUser = true, text = prompt)
        val assistantMsgId = UUID.randomUUID().toString()
        val placeholderMsg = AiChatMessage(id = assistantMsgId, isUser = false, text = "", isStreaming = true)

        _uiState.update {
            it.copy(
                messages = it.messages + userMsg + placeholderMsg,
                isGenerating = true,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            val accumulated = StringBuilder()
            val sourcesMap = linkedMapOf<String, GroundingSource>()
            val queriesSet = linkedSetOf<String>()
            var suggestionHtml: String? = null

            try {
                val chat = getOrCreateChat()
                withTimeout(60_000L) {
                    chat.sendMessageStream(prompt).collect { chunk ->
                        val chunkText = chunk.text.orEmpty()
                        accumulated.append(chunkText)

                        val grounding = chunk.candidates.firstOrNull()?.groundingMetadata
                        if (grounding != null) {
                            grounding.webSearchQueries.forEach { q ->
                                if (q.isNotBlank()) queriesSet.add(q)
                            }
                            grounding.searchEntryPoint?.renderedContent?.let { html ->
                                if (html.isNotBlank()) suggestionHtml = html
                            }
                            grounding.groundingChunks.forEach { gChunk ->
                                gChunk.web?.let { web ->
                                    val uri = web.uri.orEmpty()
                                    if (uri.isNotBlank()) {
                                        sourcesMap[uri] = GroundingSource(
                                            title = web.title?.ifBlank { web.domain ?: uri } ?: uri,
                                            uri = uri,
                                            isMaps = false
                                        )
                                    }
                                }
                                gChunk.maps?.let { maps ->
                                    val uri = maps.uri.orEmpty()
                                    if (uri.isNotBlank()) {
                                        sourcesMap[uri] = GroundingSource(
                                            title = maps.title?.ifBlank { "Google Maps Place" } ?: "Google Maps Place",
                                            uri = uri,
                                            isMaps = true
                                        )
                                    }
                                }
                            }
                        }

                        _uiState.update { state ->
                            state.copy(
                                messages = state.messages.map { m ->
                                    if (m.id == assistantMsgId) {
                                        m.copy(
                                            text = accumulated.toString(),
                                            sources = sourcesMap.values.toList(),
                                            searchQueries = queriesSet.toList(),
                                            searchSuggestionHtml = suggestionHtml
                                        )
                                    } else m
                                }
                            )
                        }
                    }
                }

                val finalText = accumulated.toString().trim()
                if (finalText.isEmpty()) {
                    throw IllegalStateException("Gemini returned an empty response.")
                }

                _uiState.update { state ->
                    state.copy(
                        isGenerating = false,
                        messages = state.messages.map { m ->
                            if (m.id == assistantMsgId) {
                                m.copy(
                                    text = finalText,
                                    sources = sourcesMap.values.toList(),
                                    searchQueries = queriesSet.toList(),
                                    searchSuggestionHtml = suggestionHtml,
                                    isStreaming = false
                                )
                            } else m
                        }
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini request timed out after 60s", e)
                removeIncompleteMessage(assistantMsgId)
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        errorMessage = "Request timed out after 60 seconds. Please try again."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini chat generation failed", e)
                removeIncompleteMessage(assistantMsgId)
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        errorMessage = e.localizedMessage ?: "Failed to generate response from Firebase AI Logic."
                    )
                }
            }
        }
    }

    private fun removeIncompleteMessage(id: String) {
        _uiState.update { state ->
            state.copy(
                messages = state.messages.filterNot { it.id == id && it.text.isBlank() }
                    .map { if (it.id == id) it.copy(isStreaming = false) else it }
            )
        }
    }

    @OptIn(PublicPreviewAPI::class)
    fun startLiveVoiceConversation() {
        if (_uiState.value.liveStatus == LiveVoiceStatus.CONNECTING ||
            _uiState.value.liveStatus == LiveVoiceStatus.ACTIVE
        ) {
            return
        }

        _uiState.update {
            it.copy(
                liveStatus = LiveVoiceStatus.CONNECTING,
                liveErrorMessage = null
            )
        }

        viewModelScope.launch {
            try {
                val state = _uiState.value
                val sysText = buildString {
                    append(state.selectedPersona.systemInstruction)
                    append(" Keep spoken replies natural, warm, concise (2-4 sentences), and easy to follow aloud.")
                    if (state.activeCourseContext.isNotBlank()) {
                        append(" Active class: ${state.activeCourseContext}.")
                    }
                }

                val liveModel = aiBackend.liveModel(
                    modelName = LIVE_VOICE_MODEL_ID,
                    generationConfig = liveGenerationConfig {
                        responseModality = ResponseModality.AUDIO
                        speechConfig = SpeechConfig(voice = Voice(state.selectedVoice.voiceName))
                        inputAudioTranscription = AudioTranscriptionConfig()
                        outputAudioTranscription = AudioTranscriptionConfig()
                    },
                    systemInstruction = content { text(sysText) }
                )

                val session = withTimeout(30_000L) {
                    liveModel.connect()
                }
                liveSession = session

                val config = liveAudioConversationConfig {
                    enableInterruptions = true
                    transcriptHandler = { inputTx, outputTx ->
                        val userText = inputTx?.text.orEmpty().trim()
                        val modelText = outputTx?.text.orEmpty().trim()
                        if (userText.isNotEmpty() || modelText.isNotEmpty()) {
                            _uiState.update { cur ->
                                val nextList = cur.liveTranscripts.toMutableList()
                                if (userText.isNotEmpty()) {
                                    nextList.add(LiveTranscriptLine(speaker = "You", text = userText))
                                }
                                if (modelText.isNotEmpty()) {
                                    nextList.add(LiveTranscriptLine(speaker = "Gemini Live", text = modelText))
                                }
                                cur.copy(liveTranscripts = nextList.takeLast(40))
                            }
                        }
                    }
                    goAwayHandler = { _ ->
                        _uiState.update {
                            it.copy(
                                liveStatus = LiveVoiceStatus.IDLE,
                                liveErrorMessage = "Live session closed by server. Tap Start to reconnect."
                            )
                        }
                    }
                }

                session.startAudioConversation(config)
                _uiState.update {
                    it.copy(
                        liveStatus = LiveVoiceStatus.ACTIVE,
                        liveErrorMessage = null
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini Live connection timed out", e)
                cleanupLiveSession()
                _uiState.update {
                    it.copy(
                        liveStatus = LiveVoiceStatus.ERROR,
                        liveErrorMessage = "Live voice connection timed out. Please try again."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini Live voice session failed", e)
                cleanupLiveSession()
                _uiState.update {
                    it.copy(
                        liveStatus = LiveVoiceStatus.ERROR,
                        liveErrorMessage = e.localizedMessage ?: "Live voice conversation failed to connect."
                    )
                }
            }
        }
    }

    @OptIn(PublicPreviewAPI::class)
    fun sendTextPromptToLiveSession(text: String) {
        val clean = text.trim()
        val session = liveSession ?: return
        if (clean.isEmpty() || _uiState.value.liveStatus != LiveVoiceStatus.ACTIVE) return
        viewModelScope.launch {
            try {
                session.send(clean)
                _uiState.update { cur ->
                    cur.copy(
                        liveTranscripts = (cur.liveTranscripts + LiveTranscriptLine(speaker = "You (Text)", text = clean)).takeLast(40)
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed sending text to live session", e)
                _uiState.update { it.copy(liveErrorMessage = e.localizedMessage ?: "Could not send message to live session.") }
            }
        }
    }

    fun stopLiveVoiceConversation() {
        viewModelScope.launch {
            cleanupLiveSession()
            _uiState.update { it.copy(liveStatus = LiveVoiceStatus.IDLE) }
        }
    }

    @OptIn(PublicPreviewAPI::class)
    private suspend fun cleanupLiveSession() {
        val session = liveSession
        liveSession = null
        if (session != null) {
            try {
                if (session.isAudioConversationActive()) {
                    session.stopAudioConversation()
                }
            } catch (e: Exception) {
                Log.w(TAG, "Error stopping audio conversation", e)
            }
            try {
                if (!session.isClosed()) {
                    session.close()
                }
            } catch (e: Exception) {
                Log.w(TAG, "Error closing live session", e)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        @OptIn(PublicPreviewAPI::class)
        try {
            liveSession?.stopAudioConversation()
        } catch (_: Exception) {
        }
    }

    companion object {
        private const val TAG = "BayaanAiTutorVM"
        const val LIVE_VOICE_MODEL_ID = "gemini-3.1-flash-live-preview"
    }
}
