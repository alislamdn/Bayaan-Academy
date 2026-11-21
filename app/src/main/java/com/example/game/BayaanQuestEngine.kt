package com.example.game

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

enum class QuestDifficulty(
    val label: String,
    val divisionTag: String,
    val subtitle: String,
    val baseFallSpeed: Float,
    val spawnIntervalSec: Float,
    val startingLives: Int,
    val targetWaves: Int
) {
    ES_EXPLORER(
        label = "ES Explorer",
        divisionTag = "Elementary",
        subtitle = "Gentle pace • 4 lives • Foundational Huruf & Python",
        baseFallSpeed = 0.24f,
        spawnIntervalSec = 1.45f,
        startingLives = 4,
        targetWaves = 5
    ),
    MS_SCHOLAR(
        label = "MS Scholar",
        divisionTag = "Middle School",
        subtitle = "Balanced speed • 3 lives • Tajweed & Coding Logic",
        baseFallSpeed = 0.31f,
        spawnIntervalSec = 1.15f,
        startingLives = 3,
        targetWaves = 6
    ),
    HS_MASTER(
        label = "HS Master",
        divisionTag = "High School",
        subtitle = "Fast arcade • 3 lives • Balaghah, Seerah & Security",
        baseFallSpeed = 0.39f,
        spawnIntervalSec = 0.92f,
        startingLives = 3,
        targetWaves = 8
    )
}

enum class GamePhase {
    TITLE,
    PLAYING,
    PAUSED,
    VICTORY,
    GAME_OVER
}

enum class TokenKind {
    TARGET_ANSWER,
    DISTRACTOR_OR_HAZARD,
    BONUS_STAR
}

data class QuestPrompt(
    val id: String,
    val category: String,
    val question: String,
    val correctToken: String,
    val distractors: List<String>,
    val hint: String
)

data class FallingToken(
    val id: Int,
    val label: String,
    val kind: TokenKind,
    val x: Float, // normalized 0.1f..0.9f
    val y: Float, // normalized 0.0f..1.1f
    val radius: Float = 0.068f,
    val speedScale: Float = 1.0f
)

data class BurstParticle(
    val active: Boolean = false,
    val x: Float = 0f,
    val y: Float = 0f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val life: Float = 0f,
    val maxLife: Float = 0.45f,
    val size: Float = 6f,
    val isPositive: Boolean = true
)

enum class QuestSoundEffect {
    CATCH_GOOD,
    CATCH_STAR,
    HAZARD_HIT,
    WAVE_CLEAR,
    VICTORY
}

data class QuestStepFeedback(
    val soundEffect: QuestSoundEffect? = null,
    val caughtCorrect: Boolean = false,
    val hitHazard: Boolean = false
)

data class QuestGameState(
    val phase: GamePhase = GamePhase.TITLE,
    val difficulty: QuestDifficulty = QuestDifficulty.MS_SCHOLAR,
    val score: Int = 0,
    val bestScore: Int = 0,
    val streak: Int = 0,
    val multiplier: Int = 1,
    val lives: Int = 3,
    val waveIndex: Int = 0,
    val catchesInWave: Int = 0,
    val catchesNeededPerWave: Int = 3,
    val playerX: Float = 0.5f,
    val playerStretch: Float = 1.0f, // > 1.0 vertical stretch, < 1.0 squash
    val currentPrompt: QuestPrompt = QuestQuestionBank.promptsFor(QuestDifficulty.MS_SCHOLAR).first(),
    val tokens: List<FallingToken> = emptyList(),
    val particles: List<BurstParticle> = List(MAX_PARTICLES) { BurstParticle() },
    val spawnCooldownSec: Float = 0.45f,
    val hitstopSec: Float = 0f,
    val hitFlashSec: Float = 0f,
    val shakeIntensity: Float = 0f,
    val statusBanner: String = "",
    val statusBannerSec: Float = 0f,
    val nextTokenId: Int = 1,
    val isMuted: Boolean = false
)

object QuestQuestionBank {
    private val esPrompts = listOf(
        QuestPrompt(
            id = "es_1",
            category = "Huruf & Tajweed",
            question = "Catch the Sun Letter (Shamsiyyah):",
            correctToken = "ش (Sheen)",
            distractors = listOf("ق (Qaf)", "ب (Ba)", "م (Meem)"),
            hint = "Ash-Shams merges the Lam sound into Sheen!"
        ),
        QuestPrompt(
            id = "es_2",
            category = "Python Basics",
            question = "Keyword to display text in Python:",
            correctToken = "print()",
            distractors = listOf("echo()", "say()", "write()"),
            hint = "Use print(\"Salaam\") to show output."
        ),
        QuestPrompt(
            id = "es_3",
            category = "Surah Meanings",
            question = "Meaning of 'Al-Falaq':",
            correctToken = "Daybreak",
            distractors = listOf("Mountain", "Ocean", "Desert"),
            hint = "Surah 113 begins: Qul a'udhu bi Rabbil-Falaq."
        ),
        QuestPrompt(
            id = "es_4",
            category = "Coding Safety",
            question = "Never share your Discord Bot:",
            correctToken = "TOKEN",
            distractors = listOf("Prefix", "Avatar", "Nickname"),
            hint = "Keep bot tokens in secret .env variables!"
        ),
        QuestPrompt(
            id = "es_5",
            category = "Islamic Pillars",
            question = "First month of the Hijri calendar:",
            correctToken = "Muharram",
            distractors = listOf("Rajab", "Shawwal", "Safar"),
            hint = "Muharram opens the Islamic lunar year."
        )
    )

    private val msPrompts = listOf(
        QuestPrompt(
            id = "ms_1",
            category = "Tajweed",
            question = "Noon Sakinah before ب (Ba) rule:",
            correctToken = "Iqlab",
            distractors = listOf("Izhar", "Ikhfa", "Qalqalah"),
            hint = "Iqlab flips the Noon into a concealed Meem sound."
        ),
        QuestPrompt(
            id = "ms_2",
            category = "Python & Bots",
            question = "Python loop for iterating items:",
            correctToken = "for item in",
            distractors = listOf("repeat x", "loop until", "switch"),
            hint = "for loops iterate cleanly over lists and channels."
        ),
        QuestPrompt(
            id = "ms_3",
            category = "Qalqalah",
            question = "Which letter is part of Qalqalah (قطب جد)?",
            correctToken = "ط (Ta)",
            distractors = listOf("س (Seen)", "ف (Fa)", "ن (Noon)"),
            hint = "Qaf, Ta, Ba, Jeem, Dal form Qutb Jad."
        ),
        QuestPrompt(
            id = "ms_4",
            category = "Bot Security",
            question = "Check before running an admin command:",
            correctToken = "has_perm",
            distractors = listOf("sleep(1)", "random()", "clear()"),
            hint = "Always verify role permissions before moderation commands."
        ),
        QuestPrompt(
            id = "ms_5",
            category = "Seerah",
            question = "City of Masjid An-Nabawi:",
            correctToken = "Madinah",
            distractors = listOf("Taif", "Damascus", "Cordoba"),
            hint = "Al-Madinah Al-Munawwarah."
        ),
        QuestPrompt(
            id = "ms_6",
            category = "Surah Al-Mulk",
            question = "Surah Al-Mulk is Surah number:",
            correctToken = "67",
            distractors = listOf("36", "78", "55"),
            hint = "Juz 29 opens with Surah Al-Mulk (67)."
        )
    )

    private val hsPrompts = listOf(
        QuestPrompt(
            id = "hs_1",
            category = "Ulum al-Quran",
            question = "Madd with Hamza in the SAME word:",
            correctToken = "Muttasil",
            distractors = listOf("Munfasil", "Badal", "Asli"),
            hint = "Madd Wajib Muttasil stays connected in one word (4–5 counts)."
        ),
        QuestPrompt(
            id = "hs_2",
            category = "App Security",
            question = "Safe HTTP pattern against SQL injection:",
            correctToken = "Parameterized",
            distractors = listOf("f-string", "eval()", "concat +"),
            hint = "Never interpolate user input into raw SQL strings."
        ),
        QuestPrompt(
            id = "hs_3",
            category = "Python Async",
            question = "Keyword to pause a coroutine in discord.py:",
            correctToken = "await",
            distractors = listOf("yield*", "defer", "goto"),
            hint = "Async Discord bot handlers await non-blocking I/O."
        ),
        QuestPrompt(
            id = "hs_4",
            category = "Islamic History",
            question = "Founder of Al-Qarawiyyin (859 CE):",
            correctToken = "Fatima al-Fihri",
            distractors = listOf("Al-Khwarizmi", "Ibn Battuta", "Tariq"),
            hint = "Established in Fez, Morocco—oldest continually operating university."
        ),
        QuestPrompt(
            id = "hs_5",
            category = "Python Data",
            question = "O(1) average lookup collection in Python:",
            correctToken = "dict / set",
            distractors = listOf("linked list", "sorted arr", "csv string"),
            hint = "Hash tables back Python dictionaries and sets."
        ),
        QuestPrompt(
            id = "hs_6",
            category = "Tajweed Mastery",
            question = "Idgham with Ghunnah letters (ينمو):",
            correctToken = "ي ن م و",
            distractors = listOf("ل ر", "ع ح خ غ", "ص ض ط ظ"),
            hint = "Yarmaloon minus Lam & Ra equals Yanmu!"
        ),
        QuestPrompt(
            id = "hs_7",
            category = "Cloud Security",
            question = "Verify Android app integrity via Firebase:",
            correctToken = "App Check",
            distractors = listOf("Hardcode", "Plaintext", "Disable TLS"),
            hint = "App Check attests requests with Play Integrity / reCAPTCHA."
        ),
        QuestPrompt(
            id = "hs_8",
            category = "Arabic Grammar",
            question = "Case ending of a direct object (Maf'ul bihi):",
            correctToken = "Mansub",
            distractors = listOf("Marfu'", "Majrur", "Majzum"),
            hint = "Direct objects take Nasb (typically Fathah)."
        )
    )

    fun promptsFor(difficulty: QuestDifficulty): List<QuestPrompt> = when (difficulty) {
        QuestDifficulty.ES_EXPLORER -> esPrompts
        QuestDifficulty.MS_SCHOLAR -> msPrompts
        QuestDifficulty.HS_MASTER -> hsPrompts
    }
}

const val MAX_PARTICLES = 40

object BayaanQuestEngine {

    fun startNewGame(
        difficulty: QuestDifficulty,
        bestScore: Int,
        isMuted: Boolean
    ): QuestGameState {
        val prompts = QuestQuestionBank.promptsFor(difficulty)
        return QuestGameState(
            phase = GamePhase.PLAYING,
            difficulty = difficulty,
            score = 0,
            bestScore = bestScore,
            streak = 0,
            multiplier = 1,
            lives = difficulty.startingLives,
            waveIndex = 0,
            catchesInWave = 0,
            catchesNeededPerWave = 3,
            playerX = 0.5f,
            playerStretch = 1.0f,
            currentPrompt = prompts.first(),
            tokens = emptyList(),
            particles = List(MAX_PARTICLES) { BurstParticle() },
            spawnCooldownSec = 0.35f,
            hitstopSec = 0f,
            hitFlashSec = 0f,
            shakeIntensity = 0f,
            statusBanner = "Wave 1 • ${prompts.first().category}",
            statusBannerSec = 1.8f,
            nextTokenId = 1,
            isMuted = isMuted
        )
    }

    fun scoreForCatch(streakAfterCatch: Int, isStarBonus: Boolean): Int {
        val mult = (1 + (streakAfterCatch / 2)).coerceIn(1, 5)
        val base = if (isStarBonus) 60 else 100
        return base * mult
    }

    fun stepSimulation(
        state: QuestGameState,
        rawDtSec: Float,
        targetPlayerX: Float?,
        keyboardDeltaX: Float,
        random: Random = Random.Default
    ): Pair<QuestGameState, QuestStepFeedback> {
        if (state.phase != GamePhase.PLAYING) {
            return state to QuestStepFeedback()
        }

        // Fixed timestep clamp <= 0.05s to avoid tunneling on lag spikes
        val dt = rawDtSec.coerceIn(0.001f, 0.05f)

        // Move player smoothly even during slight visual recovery
        var nextPlayerX = state.playerX
        if (targetPlayerX != null) {
            val delta = targetPlayerX.coerceIn(0.08f, 0.92f) - nextPlayerX
            nextPlayerX += delta * min(1f, dt * 16f)
        }
        if (keyboardDeltaX != 0f) {
            nextPlayerX = (nextPlayerX + keyboardDeltaX * 0.78f * dt).coerceIn(0.08f, 0.92f)
        }

        // Decay hit flash, shake, squash-stretch, banner, and particles every frame
        val nextHitFlash = max(0f, state.hitFlashSec - dt)
        val nextShake = max(0f, state.shakeIntensity - dt * 28f)
        val nextStretch = state.playerStretch + (1f - state.playerStretch) * min(1f, dt * 14f)
        val nextBannerSec = max(0f, state.statusBannerSec - dt)
        val updatedParticles = stepParticles(state.particles, dt)

        // Hitstop freezes token physics briefly for crisp impact feel
        if (state.hitstopSec > 0f) {
            return state.copy(
                playerX = nextPlayerX,
                playerStretch = nextStretch,
                hitstopSec = max(0f, state.hitstopSec - dt),
                hitFlashSec = nextHitFlash,
                shakeIntensity = nextShake,
                statusBannerSec = nextBannerSec,
                particles = updatedParticles
            ) to QuestStepFeedback()
        }

        val prompts = QuestQuestionBank.promptsFor(state.difficulty)
        var score = state.score
        var bestScore = state.bestScore
        var streak = state.streak
        var multiplier = state.multiplier
        var lives = state.lives
        var waveIndex = state.waveIndex
        var catchesInWave = state.catchesInWave
        var prompt = state.currentPrompt
        var hitstopSec = 0f
        var hitFlashSec = nextHitFlash
        var shakeIntensity = nextShake
        var stretch = nextStretch
        var banner = if (nextBannerSec > 0f) state.statusBanner else ""
        var bannerSec = nextBannerSec
        var particles = updatedParticles
        var sound: QuestSoundEffect? = null
        var caughtCorrect = false
        var hitHazard = false
        var nextPhase = state.phase

        val difficultyRamp = 1f + waveIndex * 0.085f
        val fallSpeed = state.difficulty.baseFallSpeed * difficultyRamp
        val catcherY = 0.87f
        val catcherHalfWidth = 0.115f

        val survivingTokens = mutableListOf<FallingToken>()
        for (token in state.tokens) {
            val ny = token.y + fallSpeed * token.speedScale * dt
            val moved = token.copy(y = ny)

            val inYBand = abs(ny - catcherY) <= (0.048f + token.radius * 0.45f)
            val inXBand = abs(moved.x - nextPlayerX) <= (catcherHalfWidth + token.radius * 0.35f)

            if (inYBand && inXBand) {
                when (moved.kind) {
                    TokenKind.TARGET_ANSWER -> {
                        streak += 1
                        multiplier = (1 + (streak / 2)).coerceIn(1, 5)
                        val gained = scoreForCatch(streak, isStarBonus = false)
                        score += gained
                        bestScore = max(bestScore, score)
                        catchesInWave += 1
                        stretch = 0.78f // squash on catch
                        particles = emitBurst(particles, moved.x, catcherY, positive = true, random = random)
                        sound = QuestSoundEffect.CATCH_GOOD
                        caughtCorrect = true
                        banner = "+$gained pts (${multiplier}x) • ${prompt.hint}"
                        bannerSec = 1.65f

                        if (catchesInWave >= state.catchesNeededPerWave) {
                            waveIndex += 1
                            catchesInWave = 0
                            if (waveIndex >= state.difficulty.targetWaves) {
                                nextPhase = GamePhase.VICTORY
                                sound = QuestSoundEffect.VICTORY
                                banner = "Quest Complete! All ${state.difficulty.targetWaves} waves mastered!"
                                bannerSec = 3.0f
                            } else {
                                prompt = prompts[waveIndex % prompts.size]
                                sound = QuestSoundEffect.WAVE_CLEAR
                                banner = "Wave ${waveIndex + 1} • ${prompt.category}"
                                bannerSec = 2.0f
                            }
                        }
                    }

                    TokenKind.BONUS_STAR -> {
                        streak += 1
                        multiplier = (1 + (streak / 2)).coerceIn(1, 5)
                        val gained = scoreForCatch(streak, isStarBonus = true)
                        score += gained
                        bestScore = max(bestScore, score)
                        stretch = 1.18f
                        particles = emitBurst(particles, moved.x, catcherY, positive = true, random = random)
                        if (sound == null) sound = QuestSoundEffect.CATCH_STAR
                        banner = "Noor Star +$gained pts!"
                        bannerSec = 1.3f
                    }

                    TokenKind.DISTRACTOR_OR_HAZARD -> {
                        lives = (lives - 1).coerceAtLeast(0)
                        streak = 0
                        multiplier = 1
                        hitstopSec = 0.08f
                        hitFlashSec = 0.22f
                        shakeIntensity = 12f
                        stretch = 1.24f
                        particles = emitBurst(particles, moved.x, catcherY, positive = false, random = random)
                        sound = QuestSoundEffect.HAZARD_HIT
                        hitHazard = true
                        banner = "Distractor caught! Target: ${prompt.correctToken}"
                        bannerSec = 1.7f
                        if (lives <= 0) {
                            nextPhase = GamePhase.GAME_OVER
                        }
                    }
                }
            } else if (ny < 1.06f) {
                survivingTokens.add(moved)
            }
        }

        // Spawn next falling token if playing
        var spawnCooldown = state.spawnCooldownSec - dt
        var nextId = state.nextTokenId
        if (nextPhase == GamePhase.PLAYING && spawnCooldown <= 0f) {
            val activeTargets = survivingTokens.count { it.kind == TokenKind.TARGET_ANSWER }
            val roll = random.nextFloat()
            val kind = when {
                activeTargets == 0 || roll < 0.42f -> TokenKind.TARGET_ANSWER
                roll < 0.88f -> TokenKind.DISTRACTOR_OR_HAZARD
                else -> TokenKind.BONUS_STAR
            }
            val label = when (kind) {
                TokenKind.TARGET_ANSWER -> prompt.correctToken
                TokenKind.BONUS_STAR -> "★ Noor"
                TokenKind.DISTRACTOR_OR_HAZARD -> prompt.distractors[random.nextInt(prompt.distractors.size)]
            }
            val laneX = chooseNonOverlappingX(survivingTokens, random)
            survivingTokens.add(
                FallingToken(
                    id = nextId++,
                    label = label,
                    kind = kind,
                    x = laneX,
                    y = -0.06f,
                    speedScale = if (kind == TokenKind.BONUS_STAR) 1.12f else (0.94f + random.nextFloat() * 0.16f)
                )
            )
            spawnCooldown = (state.difficulty.spawnIntervalSec / (1f + waveIndex * 0.06f)).coerceAtLeast(0.55f)
        }

        return state.copy(
            phase = nextPhase,
            score = score,
            bestScore = bestScore,
            streak = streak,
            multiplier = multiplier,
            lives = lives,
            waveIndex = waveIndex,
            catchesInWave = catchesInWave,
            playerX = nextPlayerX,
            playerStretch = stretch,
            currentPrompt = prompt,
            tokens = if (nextPhase == GamePhase.PLAYING) survivingTokens else emptyList(),
            particles = particles,
            spawnCooldownSec = spawnCooldown,
            hitstopSec = hitstopSec,
            hitFlashSec = hitFlashSec,
            shakeIntensity = shakeIntensity,
            statusBanner = banner,
            statusBannerSec = bannerSec,
            nextTokenId = nextId
        ) to QuestStepFeedback(
            soundEffect = sound,
            caughtCorrect = caughtCorrect,
            hitHazard = hitHazard
        )
    }

    private fun chooseNonOverlappingX(existing: List<FallingToken>, random: Random): Float {
        val topTokens = existing.filter { it.y < 0.25f }
        repeat(5) {
            val candidate = 0.13f + random.nextFloat() * 0.74f
            if (topTokens.none { abs(it.x - candidate) < 0.16f }) {
                return candidate
            }
        }
        return 0.14f + random.nextFloat() * 0.72f
    }

    private fun emitBurst(
        pool: List<BurstParticle>,
        x: Float,
        y: Float,
        positive: Boolean,
        random: Random
    ): List<BurstParticle> {
        val mutable = pool.toMutableList()
        var spawned = 0
        for (i in mutable.indices) {
            if (!mutable[i].active && spawned < 10) {
                val angle = (spawned / 10f) * (Math.PI * 2.0) + random.nextDouble(-0.2, 0.2)
                val speed = 0.25f + random.nextFloat() * 0.35f
                mutable[i] = BurstParticle(
                    active = true,
                    x = x,
                    y = y,
                    vx = (kotlin.math.cos(angle) * speed).toFloat(),
                    vy = (kotlin.math.sin(angle) * speed).toFloat() - 0.12f,
                    life = 0.45f,
                    maxLife = 0.45f,
                    size = if (positive) 7f else 9f,
                    isPositive = positive
                )
                spawned += 1
            }
        }
        return mutable
    }

    private fun stepParticles(pool: List<BurstParticle>, dt: Float): List<BurstParticle> {
        return pool.map { p ->
            if (!p.active) {
                p
            } else {
                val nextLife = p.life - dt
                if (nextLife <= 0f) {
                    BurstParticle(active = false)
                } else {
                    p.copy(
                        x = p.x + p.vx * dt,
                        y = p.y + p.vy * dt,
                        vy = p.vy + 0.55f * dt,
                        life = nextLife
                    )
                }
            }
        }
    }
}
