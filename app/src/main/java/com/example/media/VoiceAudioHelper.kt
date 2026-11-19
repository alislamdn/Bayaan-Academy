package com.example.media

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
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
import java.io.File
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
            mr.setAudioEncodingBitRate(64_000)
            mr.setAudioSamplingRate(22_050)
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
 * Lightweight local .m4a voice note player with automatic cleanup.
 */
class VoiceNotePlayer {
    private var player: MediaPlayer? = null

    fun play(path: String?, onComplete: () -> Unit, onUnavailable: () -> Unit) {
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
        try {
            val mp = MediaPlayer().apply {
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
