package com.example.media

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt

object PermissionUtils {
    fun hasCamera(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

    fun hasAudio(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
}

/**
 * Configures Android AudioManager focus and speakerphone routing so live classroom audio,
 * Gemini Live voice, voice notes, and chimes always play audibly on both phones and emulators.
 */
object AppAudioRouter {
    private const val TAG = "AppAudioRouter"
    private var focusRequest: AudioFocusRequest? = null

    private fun hasExternalAudioOutput(audioManager: AudioManager): Boolean {
        val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        return outputs.any { dev ->
            when (dev.type) {
                AudioDeviceInfo.TYPE_WIRED_HEADSET,
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                AudioDeviceInfo.TYPE_USB_HEADSET -> true
                else -> Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    dev.type == AudioDeviceInfo.TYPE_BLE_HEADSET
            }
        }
    }

    private fun setSpeakerEnabled(audioManager: AudioManager, enable: Boolean) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (enable) {
                    val speaker = audioManager.availableCommunicationDevices
                        .firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                    if (speaker != null) {
                        audioManager.setCommunicationDevice(speaker)
                    }
                } else {
                    audioManager.clearCommunicationDevice()
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "setCommunicationDevice fallback", e)
        }
        try {
            @Suppress("DEPRECATION")
            audioManager.isSpeakerphoneOn = enable
        } catch (e: Exception) {
            Log.w(TAG, "isSpeakerphoneOn ignored", e)
        }
    }

    fun enableCommunicationSpeaker(context: Context, speakerOn: Boolean = true) {
        try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            requestFocus(am, AudioAttributes.USAGE_VOICE_COMMUNICATION)
            am.mode = AudioManager.MODE_IN_COMMUNICATION
            val useSpeaker = speakerOn && !hasExternalAudioOutput(am)
            setSpeakerEnabled(am, useSpeaker)
            am.isMicrophoneMute = false
        } catch (e: Exception) {
            Log.w(TAG, "Failed to configure communication audio", e)
        }
    }

    fun enableMediaPlaybackSpeaker(context: Context) {
        try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            requestFocus(am, AudioAttributes.USAGE_MEDIA)
            am.mode = AudioManager.MODE_NORMAL
            val useSpeaker = !hasExternalAudioOutput(am)
            setSpeakerEnabled(am, useSpeaker)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to configure media speaker", e)
        }
    }

    fun restoreAudio(context: Context) {
        try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                try {
                    am.clearCommunicationDevice()
                } catch (_: Exception) {
                }
            }
            @Suppress("DEPRECATION")
            am.isSpeakerphoneOn = false
            am.mode = AudioManager.MODE_NORMAL
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
            }
            focusRequest = null
        } catch (e: Exception) {
            Log.w(TAG, "Error restoring audio", e)
        }
    }

    private fun requestFocus(am: AudioManager, usage: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { am.abandonAudioFocusRequest(it) }
            val attrs = AudioAttributes.Builder()
                .setUsage(usage)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attrs)
                .setAcceptsDelayedFocusGain(true)
                .setOnAudioFocusChangeListener { }
                .build()
            focusRequest = req
            am.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        }
    }

    /**
     * Synthesizes a clean multi-note notification chime through USAGE_MEDIA so classroom
     * join/hand/poll/test audio cues always play clearly even on muted ringer profiles.
     */
    suspend fun playClassroomChime(context: Context, kind: String = "JOIN") = withContext(Dispatchers.IO) {
        enableMediaPlaybackSpeaker(context)
        val freqs = when (kind.uppercase()) {
            "HAND" -> doubleArrayOf(587.33, 880.0)
            "POLL" -> doubleArrayOf(523.25, 659.25, 783.99)
            "TEST" -> doubleArrayOf(440.0, 554.37, 659.25, 880.0)
            else -> doubleArrayOf(523.25, 783.99)
        }
        val sampleRate = 22_050
        val noteSamples = (sampleRate * 0.11).toInt()
        val totalSamples = noteSamples * freqs.size
        val pcm = ShortArray(totalSamples)
        var idx = 0
        for (f in freqs) {
            for (n in 0 until noteSamples) {
                val env = (1.0 - n.toDouble() / noteSamples).coerceIn(0.0, 1.0)
                val v = sin(2.0 * PI * f * n / sampleRate) * env * 0.35
                pcm[idx++] = (v * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        playPcmSamples(sampleRate, pcm)
    }

    /**
     * Records ~2.4 seconds from the device microphone and plays it straight back through the
     * speaker so students/teachers can confirm both Mic Input and Speaker Output work.
     */
    suspend fun runMicToSpeakerLoopbackTest(
        context: Context,
        onStatus: (String) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        if (!PermissionUtils.hasAudio(context)) {
            onStatus("Microphone permission needed")
            return@withContext false
        }
        val sampleRate = 16_000
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) {
            onStatus("Audio hardware unavailable")
            return@withContext false
        }
        val targetSamples = (sampleRate * 2.4).toInt()
        val captured = ShortArray(targetSamples)
        var offset = 0
        var record: AudioRecord? = null
        try {
            onStatus("Listening (2.4s)... speak clearly")
            record = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf.coerceAtLeast(2048)
            )
            if (record.state != AudioRecord.STATE_INITIALIZED) {
                onStatus("Unable to initialize microphone")
                return@withContext false
            }
            record.startRecording()
            val chunk = ShortArray(1024)
            while (offset < targetSamples && currentCoroutineContext().isActive) {
                val toRead = minOf(chunk.size, targetSamples - offset)
                val read = record.read(chunk, 0, toRead)
                if (read > 0) {
                    System.arraycopy(chunk, 0, captured, offset, read)
                    offset += read
                } else {
                    break
                }
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "Mic permission missing during loopback test", e)
            onStatus("Microphone permission denied")
            return@withContext false
        } catch (e: Exception) {
            Log.w(TAG, "Loopback capture failed", e)
            onStatus("Capture failed: ${e.localizedMessage ?: "error"}")
            return@withContext false
        } finally {
            try {
                record?.stop()
            } catch (_: Exception) {
            }
            try {
                record?.release()
            } catch (_: Exception) {
            }
        }

        if (offset <= 0) {
            onStatus("No audio captured")
            return@withContext false
        }

        onStatus("Playing back your voice on speaker...")
        enableMediaPlaybackSpeaker(context)
        val trimmed = captured.copyOf(offset)
        playPcmSamples(sampleRate, trimmed)
        onStatus("Audio check complete! Mic & Speaker working.")
        true
    }

    private suspend fun playPcmSamples(sampleRate: Int, pcm: ShortArray) {
        if (pcm.isEmpty()) return
        val minOut = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(pcm.size * 2)

        var track: AudioTrack? = null
        try {
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minOut)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            val durationMs = ((pcm.size.toDouble() / sampleRate) * 1000.0).toLong() + 120L
            delay(durationMs)
        } catch (e: Exception) {
            Log.w(TAG, "AudioTrack playback failed", e)
        } finally {
            try {
                track?.stop()
            } catch (_: Exception) {
            }
            try {
                track?.release()
            } catch (_: Exception) {
            }
        }
    }
}

/**
 * Lightweight voice-note recorder saving AAC .m4a files to app cacheDir.
 */
class VoiceNoteRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startTimeMs: Long = 0L

    fun startRecording(): Boolean {
        if (!PermissionUtils.hasAudio(context)) return false
        cancel()
        return try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            am?.mode = AudioManager.MODE_NORMAL
            val file = File(context.cacheDir, "bayaan_voice_${System.currentTimeMillis()}.m4a")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioEncodingBitRate(96_000)
            mr.setAudioSamplingRate(44_100)
            mr.setOutputFile(file.absolutePath)
            mr.prepare()
            mr.start()
            recorder = mr
            outputFile = file
            startTimeMs = System.currentTimeMillis()
            true
        } catch (e: Exception) {
            Log.w(TAG, "Unable to start voice note recording", e)
            cancel()
            false
        }
    }

    fun stopRecording(): Pair<File, Long>? {
        val mr = recorder ?: return null
        val file = outputFile
        val elapsedSec = ((System.currentTimeMillis() - startTimeMs) / 1000L).coerceAtLeast(1L)
        recorder = null
        outputFile = null
        return try {
            mr.stop()
            mr.release()
            if (file != null && file.exists() && file.length() > 0L) {
                file to elapsedSec
            } else {
                file?.delete()
                null
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping voice note recording", e)
            try {
                mr.release()
            } catch (_: Exception) {
            }
            file?.delete()
            null
        }
    }

    fun cancel() {
        try {
            recorder?.reset()
            recorder?.release()
        } catch (_: Exception) {
        } finally {
            recorder = null
        }
        outputFile?.delete()
        outputFile = null
    }

    private companion object {
        const val TAG = "VoiceNoteRecorder"
    }
}

/**
 * Local .m4a voice note player configured with explicit Media AudioAttributes & speaker routing.
 */
class VoiceNotePlayer {
    private var player: MediaPlayer? = null

    fun play(path: String?, onComplete: () -> Unit, onUnavailable: () -> Unit) {
        play(path = path, context = null, onComplete = onComplete, onUnavailable = onUnavailable)
    }

    fun play(
        path: String?,
        context: Context?,
        speed: Float = 1.0f,
        onComplete: () -> Unit,
        onUnavailable: () -> Unit
    ) {
        stop()
        if (path.isNullOrBlank()) {
            onUnavailable()
            return
        }
        val file = File(path)
        if (!file.exists()) {
            onUnavailable()
            return
        }
        context?.let { AppAudioRouter.enableMediaPlaybackSpeaker(it) }
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setVolume(1.0f, 1.0f)
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    stop()
                    onComplete()
                }
                setOnErrorListener { _, _, _ ->
                    stop()
                    onUnavailable()
                    true
                }
                prepare()
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && speed != 1.0f) {
                        playbackParams = playbackParams.setSpeed(speed.coerceIn(0.5f, 2.5f))
                    }
                } catch (_: Exception) {
                }
                start()
            }
            player = mp
        } catch (e: Exception) {
            Log.w("VoiceNotePlayer", "Playback failed", e)
            stop()
            onUnavailable()
        }
    }

    fun stop() {
        try {
            player?.stop()
        } catch (_: Exception) {
        }
        try {
            player?.release()
        } catch (_: Exception) {
        }
        player = null
    }
}

/**
 * Samples real microphone PCM RMS amplitude (0f..1f) while unmuted in Live Classroom.
 */
fun micLevelFlow(active: Boolean, hasPermission: Boolean): Flow<Float> = flow {
    if (!active || !hasPermission) {
        emit(0f)
        return@flow
    }

    val sampleRate = 16_000
    val minBuf = AudioRecord.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_IN_MONO,
        AudioFormat.ENCODING_PCM_16BIT
    )
    if (minBuf <= 0) {
        emit(0f)
        return@flow
    }

    var record: AudioRecord? = null
    try {
        record = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuf.coerceAtLeast(1024)
        )
        if (record.state != AudioRecord.STATE_INITIALIZED) {
            emit(0f)
            return@flow
        }
        record.startRecording()
        val buffer = ShortArray(minBuf / 2)
        while (currentCoroutineContext().isActive) {
            val read = record.read(buffer, 0, buffer.size)
            if (read > 0) {
                var sumSq = 0.0
                for (i in 0 until read) {
                    val sample = buffer[i].toDouble() / 32768.0
                    sumSq += sample * sample
                }
                val rms = sqrt(sumSq / read).toFloat()
                val normalized = (rms * 5f).coerceIn(0f, 1f)
                emit(normalized)
            }
            delay(85L)
        }
    } catch (e: SecurityException) {
        Log.w("MicLevelFlow", "Audio permission missing", e)
        emit(0f)
    } catch (e: Exception) {
        Log.w("MicLevelFlow", "Mic meter fallback", e)
        emit(0f)
    } finally {
        try {
            record?.stop()
        } catch (_: Exception) {
        }
        try {
            record?.release()
        } catch (_: Exception) {
        }
    }
}.flowOn(Dispatchers.IO)
