package com.example.ui.screens

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.BayaanQuestEngine
import com.example.game.GamePhase
import com.example.game.QuestDifficulty
import com.example.game.QuestGameState
import com.example.game.QuestSoundEffect
import com.example.game.TokenKind
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.SkyInfo
import com.example.ui.theme.Slate700
import com.example.ui.theme.Slate800
import com.example.ui.theme.Slate900
import com.example.ui.theme.Slate950
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural lightweight PCM sine chime synthesizer so the game delivers responsive audio
 * feedback without bundling external sound files.
 */
private class QuestAudioSynth {
    private val sampleRate = 22050

    fun play(effect: QuestSoundEffect) {
        when (effect) {
            QuestSoundEffect.CATCH_GOOD -> playTone(660.0, 95, 0.22)
            QuestSoundEffect.CATCH_STAR -> playChord(listOf(784.0, 988.0), 110)
            QuestSoundEffect.HAZARD_HIT -> playTone(190.0, 140, 0.28)
            QuestSoundEffect.WAVE_CLEAR -> playChord(listOf(523.25, 659.25, 783.99), 140)
            QuestSoundEffect.VICTORY -> playChord(listOf(523.25, 659.25, 783.99, 1046.5), 220)
        }
    }

    private fun playChord(freqs: List<Double>, noteMs: Int) {
        freqs.forEachIndexed { idx, f ->
            playTone(f, noteMs, 0.18, delaySamples = idx * 450)
        }
    }

    private fun playTone(freqHz: Double, durationMs: Int, gain: Double, delaySamples: Int = 0) {
        try {
            val toneSamples = (sampleRate * durationMs) / 1000
            val totalSamples = delaySamples + toneSamples
            val pcm = ShortArray(totalSamples)
            for (i in 0 until toneSamples) {
                val env = (1.0 - (i.toDouble() / toneSamples)).coerceIn(0.0, 1.0)
                val angle = 2.0 * PI * freqHz * i / sampleRate
                pcm[delaySamples + i] = (sin(angle) * Short.MAX_VALUE * gain * env).toInt().toShort()
            }
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread {
                try {
                    Thread.sleep((durationMs + 80).toLong())
                    track.release()
                } catch (_: Exception) {
                }
            }.start()
        } catch (_: Exception) {
        }
    }
}

@Composable
fun BayaanQuestGameScreen(
    studentName: String,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    var gameState by remember { mutableStateOf(QuestGameState()) }
    var targetPointerX by remember { mutableStateOf<Float?>(null) }
    var keyMoveDir by remember { mutableFloatStateOf(0f) }

    val audioSynth = remember { QuestAudioSynth() }
    val audioScope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        try {
            focusRequester.requestFocus()
        } catch (_: Exception) {
        }
    }

    DisposableEffect(Unit) {
        onDispose { targetPointerX = null }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Slate950, Slate900, EmeraldDeep)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { ev ->
                when (ev.key) {
                    Key.DirectionLeft, Key.A -> {
                        keyMoveDir = if (ev.type == KeyEventType.KeyDown) {
                            targetPointerX = null
                            -1f
                        } else if (ev.type == KeyEventType.KeyUp && keyMoveDir < 0f) {
                            0f
                        } else {
                            keyMoveDir
                        }
                        true
                    }
                    Key.DirectionRight, Key.D -> {
                        keyMoveDir = if (ev.type == KeyEventType.KeyDown) {
                            targetPointerX = null
                            1f
                        } else if (ev.type == KeyEventType.KeyUp && keyMoveDir > 0f) {
                            0f
                        } else {
                            keyMoveDir
                        }
                        true
                    }
                    Key.Spacebar, Key.Enter -> {
                        if (ev.type == KeyEventType.KeyDown) {
                            when (gameState.phase) {
                                GamePhase.TITLE, GamePhase.VICTORY, GamePhase.GAME_OVER -> {
                                    gameState = BayaanQuestEngine.startNewGame(
                                        difficulty = gameState.difficulty,
                                        bestScore = gameState.bestScore,
                                        isMuted = gameState.isMuted
                                    )
                                }
                                GamePhase.PLAYING -> gameState = gameState.copy(phase = GamePhase.PAUSED)
                                GamePhase.PAUSED -> gameState = gameState.copy(phase = GamePhase.PLAYING)
                            }
                            true
                        } else false
                    }
                    Key.Escape -> {
                        if (ev.type == KeyEventType.KeyDown) {
                            if (gameState.phase == GamePhase.PLAYING) {
                                gameState = gameState.copy(phase = GamePhase.PAUSED)
                            } else {
                                onClose()
                            }
                            true
                        } else false
                    }
                    else -> false
                }
            }
    ) {
        // Isolated 60fps simulation runner so HUD / dialogs stay crisp without dropping frames
        if (gameState.phase == GamePhase.PLAYING) {
            QuestSimulationLoop(
                getTargetX = { targetPointerX },
                getKeyDelta = { keyMoveDir },
                onStep = { dt, ptrX, keyDx ->
                    val (nextState, feedback) = BayaanQuestEngine.stepSimulation(
                        state = gameState,
                        rawDtSec = dt,
                        targetPlayerX = ptrX,
                        keyboardDeltaX = keyDx
                    )
                    gameState = nextState
                    val sfx = feedback.soundEffect
                    if (sfx != null && !nextState.isMuted) {
                        audioScope.launch(Dispatchers.Default) {
                            audioSynth.play(sfx)
                        }
                    }
                }
            )
        }

        // Full-viewport Playfield Canvas (>=85% unobstructed during PLAYING)
        QuestPlayfieldCanvas(
            state = gameState,
            onPointerXChanged = { normX ->
                targetPointerX = normX
            },
            modifier = Modifier
                .fillMaxSize()
                .testTag("quest_playfield_canvas")
        )

        // Minimal Translucent HUD during PLAYING (top bar + target prompt strip)
        if (gameState.phase == GamePhase.PLAYING) {
            PlayingHudOverlay(
                state = gameState,
                onToggleMute = { gameState = gameState.copy(isMuted = !gameState.isMuted) },
                onPause = { gameState = gameState.copy(phase = GamePhase.PAUSED) },
                onExit = onClose
            )
        } else {
            // Top bar for Title / Modal states
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .background(Slate800.copy(alpha = 0.7f), CircleShape)
                        .testTag("quest_exit_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Live BA class",
                        tint = PureWhite
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(
                    onClick = { gameState = gameState.copy(isMuted = !gameState.isMuted) },
                    modifier = Modifier
                        .size(48.dp)
                        .background(Slate800.copy(alpha = 0.7f), CircleShape)
                        .testTag("quest_mute_button")
                ) {
                    Icon(
                        imageVector = if (gameState.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = if (gameState.isMuted) "Unmute Sound" else "Mute Sound",
                        tint = PureWhite
                    )
                }
            }
        }

        when (gameState.phase) {
            GamePhase.TITLE -> {
                QuestTitleOverlay(
                    studentName = studentName,
                    selectedDifficulty = gameState.difficulty,
                    bestScore = gameState.bestScore,
                    onSelectDifficulty = { diff ->
                        gameState = gameState.copy(difficulty = diff, lives = diff.startingLives)
                    },
                    onStartGame = {
                        gameState = BayaanQuestEngine.startNewGame(
                            difficulty = gameState.difficulty,
                            bestScore = gameState.bestScore,
                            isMuted = gameState.isMuted
                        )
                    }
                )
            }
            GamePhase.PAUSED -> {
                QuestResultOrPauseModal(
                    title = "Game Paused",
                    subtitle = "Wave ${gameState.waveIndex + 1} of ${gameState.difficulty.targetWaves} • Score ${gameState.score}",
                    isVictory = false,
                    isPause = true,
                    bestScore = gameState.bestScore,
                    score = gameState.score,
                    onPrimaryAction = { gameState = gameState.copy(phase = GamePhase.PLAYING) },
                    onRestart = {
                        gameState = BayaanQuestEngine.startNewGame(
                            difficulty = gameState.difficulty,
                            bestScore = gameState.bestScore,
                            isMuted = gameState.isMuted
                        )
                    },
                    onReturnHome = onClose
                )
            }
            GamePhase.VICTORY -> {
                QuestResultOrPauseModal(
                    title = "Masha'Allah — Quest Complete!",
                    subtitle = "You mastered all ${gameState.difficulty.targetWaves} waves in ${gameState.difficulty.label}!",
                    isVictory = true,
                    isPause = false,
                    bestScore = gameState.bestScore,
                    score = gameState.score,
                    onPrimaryAction = {
                        gameState = BayaanQuestEngine.startNewGame(
                            difficulty = gameState.difficulty,
                            bestScore = gameState.bestScore,
                            isMuted = gameState.isMuted
                        )
                    },
                    onRestart = {
                        gameState = gameState.copy(phase = GamePhase.TITLE)
                    },
                    onReturnHome = onClose
                )
            }
            GamePhase.GAME_OVER -> {
                QuestResultOrPauseModal(
                    title = "Run Ended — Try Again!",
                    subtitle = "Reached Wave ${gameState.waveIndex + 1}. Keep practicing ${gameState.currentPrompt.category}!",
                    isVictory = false,
                    isPause = false,
                    bestScore = gameState.bestScore,
                    score = gameState.score,
                    onPrimaryAction = {
                        gameState = BayaanQuestEngine.startNewGame(
                            difficulty = gameState.difficulty,
                            bestScore = gameState.bestScore,
                            isMuted = gameState.isMuted
                        )
                    },
                    onRestart = {
                        gameState = gameState.copy(phase = GamePhase.TITLE)
                    },
                    onReturnHome = onClose
                )
            }
            GamePhase.PLAYING -> Unit
        }
    }
}

@Composable
private fun QuestSimulationLoop(
    getTargetX: () -> Float?,
    getKeyDelta: () -> Float,
    onStep: (dtSec: Float, pointerX: Float?, keyDelta: Float) -> Unit
) {
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                    onStep(dt, getTargetX(), getKeyDelta())
                }
                lastNanos = frameNanos
            }
        }
    }
}

@Composable
private fun QuestPlayfieldCanvas(
    state: QuestGameState,
    onPointerXChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val tokenTextStyle = remember(density) {
        TextStyle(
            color = PureWhite,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }

    val ambientTransition = rememberInfiniteTransition(label = "sky_twinkle")
    val twinkle by ambientTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(animation = tween(2200), repeatMode = RepeatMode.Reverse),
        label = "twinkle"
    )

    val starCoords = remember {
        val rng = Random(42)
        List(32) { Triple(rng.nextFloat(), rng.nextFloat() * 0.78f, 1.5f + rng.nextFloat() * 2.5f) }
    }

    Canvas(
        modifier = modifier
            .pointerInput(state.phase) {
                if (state.phase == GamePhase.PLAYING) {
                    detectTapGestures { offset ->
                        if (size.width > 0) {
                            onPointerXChanged((offset.x / size.width.toFloat()).coerceIn(0.08f, 0.92f))
                        }
                    }
                }
            }
            .pointerInput(state.phase) {
                if (state.phase == GamePhase.PLAYING) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        if (size.width > 0) {
                            onPointerXChanged((change.position.x / size.width.toFloat()).coerceIn(0.08f, 0.92f))
                        }
                    }
                }
            }
    ) {
        val shakeX = if (state.shakeIntensity > 0.2f) ((Random.nextFloat() - 0.5f) * 2f * state.shakeIntensity) else 0f
        val shakeY = if (state.shakeIntensity > 0.2f) ((Random.nextFloat() - 0.5f) * 2f * state.shakeIntensity) else 0f

        // Twinkling night sky stars
        starCoords.forEachIndexed { idx, (sx, sy, rad) ->
            val alpha = if (idx % 2 == 0) twinkle * 0.65f else (1.2f - twinkle) * 0.5f
            drawCircle(
                color = AmberContainer.copy(alpha = alpha.coerceIn(0.15f, 0.8f)),
                radius = rad,
                center = Offset(sx * size.width + shakeX * 0.3f, sy * size.height + shakeY * 0.3f)
            )
        }

        // Crescent Moon in upper right background
        val moonCenter = Offset(size.width * 0.84f, size.height * 0.22f)
        drawCircle(
            color = AmberContainer.copy(alpha = 0.14f),
            radius = size.minDimension * 0.11f,
            center = moonCenter
        )
        drawCircle(
            color = AmberContainer.copy(alpha = 0.28f),
            radius = size.minDimension * 0.068f,
            center = moonCenter
        )
        drawCircle(
            color = Slate900,
            radius = size.minDimension * 0.058f,
            center = Offset(moonCenter.x + size.minDimension * 0.025f, moonCenter.y - size.minDimension * 0.015f)
        )

        // Subtle emerald horizon floor
        val floorY = size.height * 0.91f
        drawLine(
            color = EmeraldLight.copy(alpha = 0.35f),
            start = Offset(0f, floorY),
            end = Offset(size.width, floorY),
            strokeWidth = 3f
        )

        // Falling knowledge tokens & distractors
        state.tokens.forEach { token ->
            drawTokenPill(
                label = token.label,
                kind = token.kind,
                cx = token.x * size.width + shakeX,
                cy = token.y * size.height + shakeY,
                textMeasurer = textMeasurer,
                textStyle = tokenTextStyle
            )
        }

        // Burst particles
        state.particles.forEach { p ->
            if (p.active) {
                val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                drawCircle(
                    color = (if (p.isPositive) AmberWarning else RoseDanger).copy(alpha = alpha),
                    radius = p.size * (0.5f + alpha * 0.6f),
                    center = Offset(p.x * size.width + shakeX, p.y * size.height + shakeY)
                )
            }
        }

        // Player Lantern Catcher with squash-and-stretch + hit flash
        val px = state.playerX * size.width + shakeX
        val py = size.height * 0.87f + shakeY
        val baseW = (size.width * 0.23f).coerceIn(140f, 240f)
        val baseH = 44f
        val drawnW = baseW / state.playerStretch.coerceIn(0.75f, 1.3f)
        val drawnH = baseH * state.playerStretch.coerceIn(0.75f, 1.3f)
        val catcherColor = when {
            state.hitFlashSec > 0f -> RoseDanger
            state.multiplier >= 3 -> AmberWarning
            else -> EmeraldPrimary
        }

        // Glow under catcher
        drawOval(
            color = catcherColor.copy(alpha = 0.28f),
            topLeft = Offset(px - drawnW * 0.62f, py - drawnH * 0.7f),
            size = Size(drawnW * 1.24f, drawnH * 1.4f)
        )
        drawRoundRect(
            color = catcherColor,
            topLeft = Offset(px - drawnW / 2f, py - drawnH / 2f),
            size = Size(drawnW, drawnH),
            cornerRadius = CornerRadius(drawnH / 2f, drawnH / 2f)
        )
        drawRoundRect(
            color = PureWhite.copy(alpha = 0.8f),
            topLeft = Offset(px - drawnW / 2f, py - drawnH / 2f),
            size = Size(drawnW, drawnH),
            cornerRadius = CornerRadius(drawnH / 2f, drawnH / 2f),
            style = Stroke(width = 3f)
        )
    }
}

private fun DrawScope.drawTokenPill(
    label: String,
    kind: TokenKind,
    cx: Float,
    cy: Float,
    textMeasurer: TextMeasurer,
    textStyle: TextStyle
) {
    val fill = when (kind) {
        TokenKind.TARGET_ANSWER -> EmeraldDark
        TokenKind.BONUS_STAR -> AmberWarning
        TokenKind.DISTRACTOR_OR_HAZARD -> Slate800
    }
    val border = when (kind) {
        TokenKind.TARGET_ANSWER -> EmeraldLight
        TokenKind.BONUS_STAR -> AmberContainer
        TokenKind.DISTRACTOR_OR_HAZARD -> RoseDanger.copy(alpha = 0.75f)
    }
    val measured = textMeasurer.measure(label, style = textStyle)
    val padX = 28f
    val padY = 18f
    val pillW = (measured.size.width + padX).coerceAtLeast(108f)
    val pillH = (measured.size.height + padY).coerceAtLeast(46f)

    drawRoundRect(
        color = fill,
        topLeft = Offset(cx - pillW / 2f, cy - pillH / 2f),
        size = Size(pillW, pillH),
        cornerRadius = CornerRadius(pillH / 2f, pillH / 2f)
    )
    drawRoundRect(
        color = border,
        topLeft = Offset(cx - pillW / 2f, cy - pillH / 2f),
        size = Size(pillW, pillH),
        cornerRadius = CornerRadius(pillH / 2f, pillH / 2f),
        style = Stroke(width = 3f)
    )
    drawText(
        textLayoutResult = measured,
        topLeft = Offset(cx - measured.size.width / 2f, cy - measured.size.height / 2f)
    )
}

@Composable
private fun PlayingHudOverlay(
    state: QuestGameState,
    onToggleMute: () -> Unit,
    onPause: () -> Unit,
    onExit: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(
                onClick = onExit,
                modifier = Modifier
                    .size(48.dp)
                    .background(Slate800.copy(alpha = 0.72f), CircleShape)
                    .testTag("quest_hud_back_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Exit Game", tint = PureWhite)
            }

            // Score + Wave + Combo + Lives pill
            Surface(
                color = Slate900.copy(alpha = 0.82f),
                border = BorderStroke(1.dp, EmeraldLight.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Column {
                        Text(
                            text = "SCORE ${state.score}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = PureWhite
                        )
                        Text(
                            text = "Wave ${state.waveIndex + 1}/${state.difficulty.targetWaves} • ${state.catchesInWave}/${state.catchesNeededPerWave}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = EmeraldContainer
                        )
                    }
                    if (state.multiplier > 1) {
                        Surface(color = AmberWarning, shape = RoundedCornerShape(50)) {
                            Text(
                                text = "${state.multiplier}x",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.ExtraBold,
                                color = PureWhite,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        repeat(state.difficulty.startingLives) { idx ->
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = if (idx < state.lives) RoseDanger else Slate700,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = onToggleMute,
                modifier = Modifier
                    .size(48.dp)
                    .background(Slate800.copy(alpha = 0.72f), CircleShape)
                    .testTag("quest_hud_mute_button")
            ) {
                Icon(
                    imageVector = if (state.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "Toggle Sound",
                    tint = PureWhite
                )
            }
            IconButton(
                onClick = onPause,
                modifier = Modifier
                    .size(48.dp)
                    .background(Slate800.copy(alpha = 0.72f), CircleShape)
                    .testTag("quest_hud_pause_button")
            ) {
                Icon(Icons.Rounded.Pause, contentDescription = "Pause Game", tint = PureWhite)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Compact Question Banner
        Surface(
            color = EmeraldDeep.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, EmeraldLight.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Surface(color = EmeraldLight.copy(alpha = 0.25f), shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = state.currentPrompt.category,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = state.currentPrompt.question,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (state.statusBannerSec > 0f && state.statusBanner.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Surface(
                color = Slate900.copy(alpha = 0.78f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = state.statusBanner,
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuestTitleOverlay(
    studentName: String,
    selectedDifficulty: QuestDifficulty,
    bestScore: Int,
    onSelectDifficulty: (QuestDifficulty) -> Unit,
    onStartGame: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Slate900.copy(alpha = 0.92f)),
            border = BorderStroke(1.5.dp, EmeraldLight.copy(alpha = 0.55f)),
            modifier = Modifier.widthIn(max = 500.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(22.dp)
            ) {
                Surface(color = EmeraldContainer.copy(alpha = 0.2f), shape = RoundedCornerShape(50)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = EmeraldLight, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Bayaan Academy Arcade",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldContainer
                        )
                    }
                }

                Text(
                    text = "Noor Collector",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = PureWhite,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Ilm & Huruf Quest — Drag or use Arrow keys to catch the correct Tajweed, Seerah & Python answers while dodging distractors!",
                    style = MaterialTheme.typography.bodySmall,
                    color = EmeraldContainer.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center
                )

                if (bestScore > 0) {
                    Surface(color = AmberWarning.copy(alpha = 0.2f), shape = RoundedCornerShape(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "$studentName Best Score: $bestScore",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = AmberContainer
                            )
                        }
                    }
                }

                Text(
                    text = "Choose Division Difficulty",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuestDifficulty.entries.forEach { diff ->
                        FilterChip(
                            selected = selectedDifficulty == diff,
                            onClick = { onSelectDifficulty(diff) },
                            label = { Text(diff.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldPrimary,
                                selectedLabelColor = PureWhite,
                                containerColor = Slate800,
                                labelColor = EmeraldContainer
                            ),
                            modifier = Modifier.testTag("quest_diff_${diff.name.lowercase()}")
                        )
                    }
                }

                Text(
                    text = selectedDifficulty.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = SkyInfo,
                    textAlign = TextAlign.Center
                )

                Button(
                    onClick = onStartGame,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("quest_play_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Start Quest", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun QuestResultOrPauseModal(
    title: String,
    subtitle: String,
    isVictory: Boolean,
    isPause: Boolean,
    score: Int,
    bestScore: Int,
    onPrimaryAction: () -> Unit,
    onRestart: () -> Unit,
    onReturnHome: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .padding(20.dp)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Slate900),
            border = BorderStroke(1.5.dp, if (isVictory) AmberWarning else EmeraldLight.copy(alpha = 0.5f)),
            modifier = Modifier.widthIn(max = 440.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Icon(
                    imageVector = if (isVictory) Icons.Rounded.EmojiEvents else Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = if (isVictory) AmberWarning else EmeraldLight,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = EmeraldContainer,
                    textAlign = TextAlign.Center
                )
                Surface(
                    color = Slate800,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("SCORE", style = MaterialTheme.typography.labelSmall, color = EmeraldContainer)
                            Text(
                                text = "$score",
                                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = PureWhite
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("BEST", style = MaterialTheme.typography.labelSmall, color = AmberContainer)
                            Text(
                                text = "$bestScore",
                                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = AmberWarning
                            )
                        }
                    }
                }
                Button(
                    onClick = onPrimaryAction,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("quest_modal_primary_button")
                ) {
                    Icon(if (isPause) Icons.Rounded.PlayArrow else Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isPause) "Resume" else "Play Again", fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onRestart,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(if (isPause) "Restart" else "Change Level", color = PureWhite)
                    }
                    OutlinedButton(
                        onClick = onReturnHome,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Back to Class", color = EmeraldContainer)
                    }
                }
            }
        }
    }
}
