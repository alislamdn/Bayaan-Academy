package com.example.media

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TranscriptEntry(
    val id: String,
    val speakerName: String,
    val speakerRole: String,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis()
)

enum class LiveChatChannel(val tag: String, val label: String, val description: String) {
    GENERAL("#general", "#general", "Main class discussion & live Q&A"),
    ANNOUNCEMENTS("#announcements", "#announcements", "Staff notices & schedule updates"),
    HOMEWORK_HELP("#homework-help", "#homework-help", "BA CW/HW peer & teacher support"),
    VOICE_TRANSCRIPTS("#voice-transcripts", "#voice-transcripts", "Recorded live transcripts & audio recitations");

    companion object {
        fun fromTag(raw: String?): LiveChatChannel =
            entries.firstOrNull { it.tag.equals(raw, ignoreCase = true) } ?: GENERAL
    }
}

data class DecodedChatMessage(
    val channel: LiveChatChannel,
    val replyHeader: String?,
    val body: String,
    val isTranscript: Boolean
)

object LiveChatFormatting {
    private val channelRegex = Regex("^\\[(#[a-zA-Z0-9_-]+)]\\s*")

    fun encode(
        channel: LiveChatChannel,
        body: String,
        replyToSender: String? = null,
        replyToSnippet: String? = null
    ): String {
        val cleanBody = body.trim()
        val channelPrefix = if (channel == LiveChatChannel.GENERAL) "" else "[${channel.tag}] "
        val replyLine = if (!replyToSender.isNullOrBlank() && !replyToSnippet.isNullOrBlank()) {
            val snippet = replyToSnippet.trim().replace("\n", " ").take(80)
            "↩ $replyToSender: \"$snippet\"\n"
        } else {
            ""
        }
        return "$channelPrefix$replyLine$cleanBody"
    }

    fun decode(rawText: String): DecodedChatMessage {
        var remaining = rawText
        var channel = LiveChatChannel.GENERAL
        val match = channelRegex.find(remaining)
        if (match != null) {
            channel = LiveChatChannel.fromTag(match.groupValues[1])
            remaining = remaining.removeRange(match.range)
        }
        var replyHeader: String? = null
        if (remaining.startsWith("↩ ")) {
            val nl = remaining.indexOf('\n')
            if (nl > 0) {
                replyHeader = remaining.substring(2, nl).trim()
                remaining = remaining.substring(nl + 1)
            }
        }
        val isTranscript = channel == LiveChatChannel.VOICE_TRANSCRIPTS ||
            remaining.startsWith("[Live Transcript]", ignoreCase = true)
        return DecodedChatMessage(
            channel = channel,
            replyHeader = replyHeader,
            body = remaining.trim(),
            isTranscript = isTranscript
        )
    }

    fun formatTranscriptDocument(
        classroomTitle: String,
        entries: List<TranscriptEntry>
    ): String {
        val fmt = SimpleDateFormat("hh:mm:ss a", Locale.US)
        val header = buildString {
            appendLine("Live BA class — Live Transcript")
            appendLine("Course / Room: ${classroomTitle.ifBlank { "Live Classroom" }}")
            appendLine("Generated: ${SimpleDateFormat("MMM dd, yyyy h:mm a", Locale.US).format(Date())}")
            appendLine("Entries: ${entries.size}")
            append("----------------------------------------")
        }
        if (entries.isEmpty()) return header
        val lines = entries.joinToString("\n") { e ->
            val timeStr = fmt.format(Date(e.timestampMs))
            "[$timeStr] ${e.speakerName} (${e.speakerRole}): ${e.text}"
        }
        return "$header\n$lines"
    }
}

class LiveSpeechRecognizerController(
    private val context: Context,
    private val onPartialResult: (String) -> Unit,
    private val onFinalResult: (String) -> Unit,
    private val onError: (String) -> Unit,
    private val onListeningChanged: (Boolean) -> Unit
) {
    private var recognizer: SpeechRecognizer? = null
    private var keepAlive = false

    fun isAvailable(): Boolean = try {
        SpeechRecognizer.isRecognitionAvailable(context)
    } catch (_: Exception) {
        false
    }

    fun start(): Boolean {
        if (!PermissionUtils.hasAudio(context)) {
            onError("Microphone permission is required for speech transcription.")
            return false
        }
        if (!isAvailable()) {
            onError("On-device speech service unavailable — use quick caption entry below.")
            return false
        }
        keepAlive = true
        launchListeningCycle()
        return true
    }

    private fun launchListeningCycle() {
        try {
            recognizer?.destroy()
            val sr = SpeechRecognizer.createSpeechRecognizer(context)
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    onListeningChanged(true)
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}

                override fun onError(error: Int) {
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Mic permission denied"
                        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> ""
                        else -> "Speech service code $error"
                    }
                    onPartialResult("")
                    if (keepAlive && (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)) {
                        launchListeningCycle()
                    } else {
                        keepAlive = false
                        onListeningChanged(false)
                        if (msg.isNotBlank()) onError(msg)
                    }
                }

                override fun onResults(results: Bundle?) {
                    val text = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    onPartialResult("")
                    if (text.isNotBlank()) {
                        onFinalResult(text)
                    }
                    if (keepAlive) {
                        launchListeningCycle()
                    } else {
                        onListeningChanged(false)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    onPartialResult(partial)
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            }
            sr.startListening(intent)
            recognizer = sr
        } catch (e: Exception) {
            Log.w("LiveSpeechRecognizer", "Failed to start speech recognizer", e)
            keepAlive = false
            onListeningChanged(false)
            onError("Unable to start voice recognizer — type quick captions below.")
        }
    }

    fun stop() {
        keepAlive = false
        onListeningChanged(false)
        onPartialResult("")
        try {
            recognizer?.stopListening()
        } catch (_: Exception) {
        }
    }

    fun destroy() {
        keepAlive = false
        try {
            recognizer?.destroy()
        } catch (_: Exception) {
        }
        recognizer = null
    }
}
