package com.example.data.beta

import android.content.Context
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BetaFeatureFlags(
    val focusPomodoroEnabled: Boolean = false,
    val devTelemetryEnabled: Boolean = false,
    val pythonSecurityLabEnabled: Boolean = true,
    val shortcutTipsEnabled: Boolean = false,
    val compactUiEnabled: Boolean = true,
    val zenFocusModeEnabled: Boolean = false,
    val dailyStudyTipEnabled: Boolean = true
)

data class DevTrackProfile(
    val track: String = "BOTH",
    val experienceLevel: String = "Beginner (Learning Python)",
    val motivation: String = "",
    val status: String = "NOT_SUBMITTED"
)

data class PythonBotStarter(
    val id: String,
    val label: String,
    val code: String
)

data class DiscordSecurityIssue(
    val severity: String,
    val title: String,
    val fix: String
)

object BetaLabPreferences {
    private const val PREFS_NAME = "bayaan_beta_prefs"
    private const val KEY_POMODORO = "beta_focus_pomodoro"
    private const val KEY_TELEMETRY = "beta_dev_telemetry"
    private const val KEY_PYTHON_LAB = "beta_python_lab"
    private const val KEY_SHORTCUTS = "beta_shortcut_tips"
    private const val KEY_COMPACT_UI = "beta_compact_ui"
    private const val KEY_ZEN_FOCUS = "beta_zen_focus"
    private const val KEY_DAILY_TIP = "beta_daily_tip"

    private const val KEY_DEV_TRACK = "dev_track"
    private const val KEY_DEV_EXP = "dev_experience"
    private const val KEY_DEV_MOTIVATION = "dev_motivation"
    private const val KEY_DEV_STATUS = "dev_status"

    private val _flags = MutableStateFlow(BetaFeatureFlags())
    val flags: StateFlow<BetaFeatureFlags> = _flags.asStateFlow()

    fun load(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _flags.value = BetaFeatureFlags(
            focusPomodoroEnabled = prefs.getBoolean(KEY_POMODORO, false),
            devTelemetryEnabled = prefs.getBoolean(KEY_TELEMETRY, false),
            pythonSecurityLabEnabled = prefs.getBoolean(KEY_PYTHON_LAB, true),
            shortcutTipsEnabled = prefs.getBoolean(KEY_SHORTCUTS, false),
            compactUiEnabled = prefs.getBoolean(KEY_COMPACT_UI, true),
            zenFocusModeEnabled = prefs.getBoolean(KEY_ZEN_FOCUS, false),
            dailyStudyTipEnabled = prefs.getBoolean(KEY_DAILY_TIP, true)
        )
    }

    fun toggleFlag(context: Context, flagKey: String) {
        val current = _flags.value
        val updated = when (flagKey) {
            KEY_POMODORO -> current.copy(focusPomodoroEnabled = !current.focusPomodoroEnabled)
            KEY_TELEMETRY -> current.copy(devTelemetryEnabled = !current.devTelemetryEnabled)
            KEY_PYTHON_LAB -> current.copy(pythonSecurityLabEnabled = !current.pythonSecurityLabEnabled)
            KEY_SHORTCUTS -> current.copy(shortcutTipsEnabled = !current.shortcutTipsEnabled)
            KEY_COMPACT_UI -> current.copy(compactUiEnabled = !current.compactUiEnabled)
            KEY_ZEN_FOCUS -> current.copy(zenFocusModeEnabled = !current.zenFocusModeEnabled)
            KEY_DAILY_TIP -> current.copy(dailyStudyTipEnabled = !current.dailyStudyTipEnabled)
            else -> current
        }
        saveFlags(context, updated)
    }

    fun resetAll(context: Context) {
        saveFlags(context, BetaFeatureFlags())
    }

    private fun saveFlags(context: Context, flags: BetaFeatureFlags) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_POMODORO, flags.focusPomodoroEnabled)
            .putBoolean(KEY_TELEMETRY, flags.devTelemetryEnabled)
            .putBoolean(KEY_PYTHON_LAB, flags.pythonSecurityLabEnabled)
            .putBoolean(KEY_SHORTCUTS, flags.shortcutTipsEnabled)
            .putBoolean(KEY_COMPACT_UI, flags.compactUiEnabled)
            .putBoolean(KEY_ZEN_FOCUS, flags.zenFocusModeEnabled)
            .putBoolean(KEY_DAILY_TIP, flags.dailyStudyTipEnabled)
            .apply()
        _flags.value = flags
    }

    fun loadDevTrackProfile(context: Context): DevTrackProfile {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return DevTrackProfile(
            track = prefs.getString(KEY_DEV_TRACK, "BOTH") ?: "BOTH",
            experienceLevel = prefs.getString(KEY_DEV_EXP, "Beginner (Learning Python)") ?: "Beginner (Learning Python)",
            motivation = prefs.getString(KEY_DEV_MOTIVATION, "") ?: "",
            status = prefs.getString(KEY_DEV_STATUS, "NOT_SUBMITTED") ?: "NOT_SUBMITTED"
        )
    }

    fun saveDevTrackProfile(context: Context, profile: DevTrackProfile) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_DEV_TRACK, profile.track)
            .putString(KEY_DEV_EXP, profile.experienceLevel)
            .putString(KEY_DEV_MOTIVATION, profile.motivation)
            .putString(KEY_DEV_STATUS, profile.status)
            .apply()
    }

    const val FLAG_POMODORO = KEY_POMODORO
    const val FLAG_TELEMETRY = KEY_TELEMETRY
    const val FLAG_PYTHON_LAB = KEY_PYTHON_LAB
    const val FLAG_SHORTCUTS = KEY_SHORTCUTS
    const val FLAG_COMPACT_UI = KEY_COMPACT_UI
    const val FLAG_ZEN_FOCUS = KEY_ZEN_FOCUS
    const val FLAG_DAILY_TIP = KEY_DAILY_TIP
}

val PYTHON_BOT_STARTERS = listOf(
    PythonBotStarter(
        id = "secure_env",
        label = "Secure .env Bot",
        code = """
import os
import discord
from discord.ext import commands
from dotenv import load_dotenv

load_dotenv()  # Loads secret from .env (never commit .env!)
TOKEN = os.getenv("DISCORD_TOKEN")

intents = discord.Intents.default()
intents.message_content = True
bot = commands.Bot(command_prefix="!", intents=intents)

@bot.command()
async def ping(ctx):
    await ctx.send("Assalamu Alaikum! Bot online safely.")

if TOKEN:
    bot.run(TOKEN)
        """.trimIndent()
    ),
    PythonBotStarter(
        id = "adab_bot",
        label = "Jumuah & Adab Bot",
        code = """
import os
import discord
from discord.ext import commands

intents = discord.Intents.default()
intents.message_content = True
bot = commands.Bot(command_prefix="!", intents=intents)

@bot.command()
async def schedule(ctx):
    await ctx.send("Live BA class: Mon-Thu | Friday: Jumuah & Async CW/HW!")

@bot.command()
async def tajweed(ctx):
    await ctx.send("Tip: Hold Madd Muttasil 4-5 counts with calm articulation.")

bot.run(os.getenv("DISCORD_TOKEN", ""))
        """.trimIndent()
    ),
    PythonBotStarter(
        id = "role_guard",
        label = "Role & Adab Guard",
        code = """
import os
import discord
from discord.ext import commands

intents = discord.Intents.default()
intents.message_content = True
bot = commands.Bot(command_prefix="!", intents=intents)

@bot.command()
@commands.has_role("BA Staff")
async def announce(ctx, *, message: str):
    clean_msg = discord.utils.escape_mentions(message)
    await ctx.send(f"Bayaan Notice: {clean_msg}")

bot.run(os.getenv("DISCORD_TOKEN", ""))
        """.trimIndent()
    ),
    PythonBotStarter(
        id = "audit_broken",
        label = "Security Challenge",
        code = """
import discord
from discord.ext import commands

# CHALLENGE: Find 3 security mistakes before running!
TOKEN = "MTk4NjIyNDgzNDcxOTI1MjQ4.G0xFake.DoNotHardcodeTokens"
intents = discord.Intents.all()
bot = commands.Bot(command_prefix="!", intents=intents)

@bot.command()
async def calc(ctx, *, expr):
    # Dangerous if a user sends malicious Python!
    await ctx.send(str(eval(expr)))

bot.run(TOKEN)
        """.trimIndent()
    )
)

private val HARDCODED_TOKEN_REGEX = Regex("""(TOKEN\s*=\s*|bot\.run\(\s*)["'][A-Za-z0-9_.-]{16,}["']""")
private val UNSAFE_EVAL_REGEX = Regex("""\b(eval|exec)\s*\(""")
private val INTENTS_ALL_REGEX = Regex("""Intents\.all\s*\(\s*\)""")
private val BLOCK_HEADER_REGEX = Regex("""^(async\s+def|def|if|elif|else|for|while|try|except)\b""")
private val SAFE_MATH_REGEX = Regex("""^[0-9+\-*/().\s]+$""")

fun analyzePythonDiscordBotSnippet(code: String): List<DiscordSecurityIssue> {
    val src = code
    val issues = mutableListOf<DiscordSecurityIssue>()

    if (HARDCODED_TOKEN_REGEX.containsMatchIn(src)) {
        issues += DiscordSecurityIssue(
            severity = "HIGH",
            title = "Hardcoded Discord Bot Token Detected",
            fix = "Move the token into .env and load it via os.getenv(\"DISCORD_TOKEN\") so secrets stay private."
        )
    }

    if (UNSAFE_EVAL_REGEX.containsMatchIn(src)) {
        issues += DiscordSecurityIssue(
            severity = "HIGH",
            title = "Unsafe eval() / exec() on User Input",
            fix = "Never pass chat messages into eval() or exec(). Use safe dictionary lookups or explicit math parsing."
        )
    }

    if (INTENTS_ALL_REGEX.containsMatchIn(src)) {
        issues += DiscordSecurityIssue(
            severity = "MEDIUM",
            title = "Over-Privileged discord.Intents.all()",
            fix = "Follow Least Privilege: start with discord.Intents.default() and enable only needed intents."
        )
    }

    if (src.contains("discord") && !src.contains("os.getenv") && !src.contains("os.environ")) {
        issues += DiscordSecurityIssue(
            severity = "MEDIUM",
            title = "Missing Environment Variable Secret Loading",
            fix = "Import os and call os.getenv(\"DISCORD_TOKEN\") instead of string literals."
        )
    }

    if (src.contains("@bot.command") && src.contains("ctx.send") && src.contains("{") &&
        !src.contains("escape_mentions") && !src.contains("has_role")
    ) {
        issues += DiscordSecurityIssue(
            severity = "LOW",
            title = "Unescaped Mentions in Bot Output",
            fix = "Use discord.utils.escape_mentions(...) so users cannot trigger @everyone pings."
        )
    }

    src.lines().forEachIndexed { idx, line ->
        val trimmed = line.trim()
        if (BLOCK_HEADER_REGEX.containsMatchIn(trimmed) &&
            !trimmed.startsWith("#") &&
            !trimmed.endsWith(":") &&
            !trimmed.endsWith("\\")
        ) {
            issues += DiscordSecurityIssue(
                severity = "MEDIUM",
                title = "Missing Colon on Line ${idx + 1}",
                fix = "Python block statements need a trailing ':' -> $trimmed:"
            )
        }
    }

    return issues
}

fun computePythonSecurityScore(issues: List<DiscordSecurityIssue>): Int {
    val penalty = issues.sumOf { issue ->
        when (issue.severity.uppercase(Locale.US)) {
            "HIGH" -> 35
            "MEDIUM" -> 20
            else -> 10
        }
    }
    return (100 - penalty).coerceIn(0, 100)
}

fun simulateDiscordBotCommand(
    rawCmd: String,
    code: String,
    userName: String = "Builder",
    userRole: String = "STUDENT"
): String {
    val cmd = rawCmd.trim().lowercase(Locale.US)
    if (cmd.isEmpty()) return "Type a command like !ping, !schedule, !tajweed, !whoami, or !security."
    return when {
        cmd == "!ping" -> "[BayaanBot]: Wa Alaikum Assalam! Pong! (19ms • Token safe in .env)"
        cmd == "!schedule" -> "[BayaanBot]: Live Classes run Mon-Thu. Friday is Jumuah Off-Day + Async BA CW/HW!"
        cmd == "!tajweed" -> "[BayaanBot]: Tajweed Check — Hold Ghunnah (2 counts) on Noon & Meem Mushaddadah!"
        cmd == "!whoami" -> "[BayaanBot]: $userName • Role: $userRole • Verified Studio Session"
        cmd == "!security" -> {
            val issues = analyzePythonDiscordBotSnippet(code)
            if (issues.isEmpty()) {
                "[Security Shield]: 100/100 Score! Zero vulnerabilities found — clean .env & least privilege."
            } else {
                "[Security Shield]: Found ${issues.size} issue(s) (${issues.joinToString("; ") { it.title }})."
            }
        }
        cmd == "!check_env" -> {
            val safeEnv = code.contains("os.getenv") || code.contains("os.environ")
            val hasHardcoded = HARDCODED_TOKEN_REGEX.containsMatchIn(code)
            if (safeEnv && !hasHardcoded) {
                "[Env Guard]: Secret check PASSED! Token stays safely in .env via os.getenv()."
            } else {
                "[Env Guard]: Warning! Use load_dotenv() + os.getenv(\"DISCORD_TOKEN\") and never hardcode tokens."
            }
        }
        cmd == "!intents" -> {
            if (INTENTS_ALL_REGEX.containsMatchIn(code)) {
                "[Intents Check]: Over-privileged Intents.all() detected. Switch to Intents.default() + message_content = True."
            } else {
                "[Intents Check]: Least-privilege intents look clean!"
            }
        }
        cmd == "!gitignore" -> "[Git Safety]: Always add `.env`, `__pycache__/`, and `*.db` to `.gitignore` before pushing!"
        cmd == "!help" -> "Sandbox Commands: !ping, !schedule, !tajweed, !whoami, !security, !check_env, !intents, !gitignore, !calc 2+2"
        cmd.startsWith("!calc ") -> {
            val expr = cmd.removePrefix("!calc ").trim()
            if (!SAFE_MATH_REGEX.matches(expr)) {
                "[Blocked Input]: Only digits and + - * / ( ) are allowed — unsafe eval() prevented!"
            } else {
                runCatching { evaluateSafeArithmetic(expr) }
                    .map { result -> "[Safe Parser]: $expr = $result" }
                    .getOrElse { "Invalid math expression." }
            }
        }
        else -> "[BayaanBot]: Unknown command \"$rawCmd\". Try !help, !ping, !check_env, !intents, !security, or !calc 2+2."
    }
}

private fun evaluateSafeArithmetic(expr: String): Double {
    val tokens = expr.replace(" ", "")
    var pos = 0

    fun peek(): Char? = tokens.getOrNull(pos)

    lateinit var parseExpr: () -> Double

    fun parseFactor(): Double {
        return when (val ch = peek()) {
            '(' -> {
                pos++
                val v = parseExpr()
                require(peek() == ')') { "Missing closing parenthesis" }
                pos++
                v
            }
            '-' -> {
                pos++
                -parseFactor()
            }
            '+' -> {
                pos++
                parseFactor()
            }
            else -> {
                val start = pos
                while (peek()?.let { it.isDigit() || it == '.' } == true) {
                    pos++
                }
                require(pos > start) { "Expected number at $pos" }
                tokens.substring(start, pos).toDouble()
            }
        }
    }

    fun parseTerm(): Double {
        var value = parseFactor()
        while (peek() == '*' || peek() == '/') {
            val op = tokens[pos++]
            val rhs = parseFactor()
            value = if (op == '*') value * rhs else value / rhs
        }
        return value
    }

    parseExpr = {
        var value = parseTerm()
        while (peek() == '+' || peek() == '-') {
            val op = tokens[pos++]
            val rhs = parseTerm()
            value = if (op == '+') value + rhs else value - rhs
        }
        value
    }

    val result = parseExpr()
    require(pos == tokens.length) { "Unexpected trailing character" }
    return result
}

fun buildDiagnosticBundle(
    userName: String,
    userRole: String,
    division: String,
    classroomsCount: Int,
    flags: BetaFeatureFlags
): String {
    val active = buildList {
        if (flags.compactUiEnabled) add("compactUi")
        if (flags.focusPomodoroEnabled) add("focusPomodoro")
        if (flags.devTelemetryEnabled) add("devTelemetry")
        if (flags.pythonSecurityLabEnabled) add("pythonSecurityLab")
        if (flags.shortcutTipsEnabled) add("shortcutTips")
        if (flags.zenFocusModeEnabled) add("zenFocusMode")
        if (flags.dailyStudyTipEnabled) add("dailyStudyTip")
    }
    val ts = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
    return listOf(
        "--- Bayaan Academy Android Diagnostics ---",
        "App: Live BA class (Android)",
        "User: $userName ($userRole) • Division: $division",
        "Classrooms Loaded: $classroomsCount",
        "Device: ${Build.MANUFACTURER} ${Build.MODEL} (SDK ${Build.VERSION.SDK_INT})",
        "Active Beta Flags: ${if (active.isEmpty()) "None" else active.joinToString(", ")}",
        "Timestamp: $ts"
    ).joinToString("\n")
}

data class PythonSecurityQuest(
    val id: String,
    val title: String,
    val goal: String,
    val starterCode: String
)

data class PythonQuestVerification(
    val questId: String,
    val passed: Boolean,
    val passedChecks: List<String>,
    val failedChecks: List<String>
)

val PYTHON_SECURITY_QUESTS = listOf(
    PythonSecurityQuest(
        id = "quest_env",
        title = "Quest 1: Zero-Secret .env Loading",
        goal = "Remove the hardcoded bot token and load DISCORD_TOKEN with load_dotenv() + os.getenv().",
        starterCode = """
import os
from dotenv import load_dotenv
import discord
from discord.ext import commands

# Fix: load token from .env instead of hardcoding!
TOKEN = "MTk4NjIy_HARDCODED_FAKE_TOKEN_123456"
bot = commands.Bot(command_prefix="!", intents=discord.Intents.default())
bot.run(TOKEN)
        """.trimIndent()
    ),
    PythonSecurityQuest(
        id = "quest_intents",
        title = "Quest 2: Least-Privilege Intents",
        goal = "Replace Intents.all() with discord.Intents.default() and enable only intents.message_content = True.",
        starterCode = """
import os, discord
from discord.ext import commands

# Fix: avoid requesting every Discord Gateway intent!
intents = discord.Intents.all()
bot = commands.Bot(command_prefix="!", intents=intents)
bot.run(os.getenv("DISCORD_TOKEN", ""))
        """.trimIndent()
    ),
    PythonSecurityQuest(
        id = "quest_safe_cmd",
        title = "Quest 3: Banish eval() & Escape Mentions",
        goal = "Eliminate eval()/exec(), protect with @commands.has_role(...), and sanitize with discord.utils.escape_mentions(...).",
        starterCode = """
import os, discord
from discord.ext import commands

intents = discord.Intents.default()
intents.message_content = True
bot = commands.Bot(command_prefix="!", intents=intents)

@bot.command()
async def echo(ctx, *, text: str):
    # Fix: never call eval() and escape @everyone mentions!
    await ctx.send(eval(text))
        """.trimIndent()
    ),
    PythonSecurityQuest(
        id = "quest_cooldown",
        title = "Quest 4: Spam Cooldown & Input Guard",
        goal = "Add @commands.cooldown(...) and check message length (len(...)) before replying.",
        starterCode = """
import os, discord
from discord.ext import commands

intents = discord.Intents.default()
intents.message_content = True
bot = commands.Bot(command_prefix="!", intents=intents)

@bot.command()
async def dua(ctx, *, note: str):
    # Fix: add @commands.cooldown(1, 5, commands.BucketType.user) and check len(note)
    await ctx.send(discord.utils.escape_mentions(note))
        """.trimIndent()
    )
)

fun verifyPythonSecurityQuest(questId: String, code: String): PythonQuestVerification {
    val passed = mutableListOf<String>()
    val failed = mutableListOf<String>()
    fun check(ok: Boolean, passMsg: String, failMsg: String) {
        if (ok) passed += passMsg else failed += failMsg
    }

    when (questId) {
        "quest_env" -> {
            check(!HARDCODED_TOKEN_REGEX.containsMatchIn(code), "No hardcoded token string", "Remove hardcoded TOKEN string literal")
            check(code.contains("load_dotenv"), "Uses load_dotenv()", "Call load_dotenv() to read .env locally")
            check(code.contains("os.getenv") || code.contains("os.environ"), "Reads secret from os.getenv()", "Use os.getenv(\"DISCORD_TOKEN\")")
        }
        "quest_intents" -> {
            check(!INTENTS_ALL_REGEX.containsMatchIn(code), "Removed Intents.all()", "Remove discord.Intents.all()")
            check(code.contains("Intents.default()"), "Uses Intents.default()", "Start from discord.Intents.default()")
            check(code.contains("message_content"), "Enables message_content only", "Set intents.message_content = True")
        }
        "quest_safe_cmd" -> {
            check(!UNSAFE_EVAL_REGEX.containsMatchIn(code), "Removed eval()/exec()", "Delete eval() / exec() calls")
            check(code.contains("escape_mentions"), "Uses escape_mentions()", "Wrap user text in discord.utils.escape_mentions(...)")
            check(code.contains("has_role") || code.contains("has_permissions"), "Role/permission guard present", "Add @commands.has_role(...) guard")
        }
        "quest_cooldown" -> {
            check(code.contains("commands.cooldown"), "Rate-limit cooldown added", "Add @commands.cooldown(1, 5, commands.BucketType.user)")
            check(code.contains("len("), "Input length validation added", "Check len(note) <= 200 before sending")
            check(code.contains("escape_mentions"), "Output mentions escaped", "Keep discord.utils.escape_mentions(...)")
        }
        else -> {
            val issues = analyzePythonDiscordBotSnippet(code)
            check(issues.isEmpty(), "Zero security issues found", "Resolve remaining security warnings")
        }
    }
    return PythonQuestVerification(
        questId = questId,
        passed = failed.isEmpty(),
        passedChecks = passed,
        failedChecks = failed
    )
}

data class DiscordPermissionOption(
    val id: String,
    val label: String,
    val bitValue: Long,
    val risky: Boolean = false
)

val DISCORD_BOT_PERMISSIONS = listOf(
    DiscordPermissionOption("send_messages", "Send Messages", 2048L),
    DiscordPermissionOption("read_history", "Read Message History", 65536L),
    DiscordPermissionOption("embed_links", "Embed Links", 16384L),
    DiscordPermissionOption("add_reactions", "Add Reactions", 64L),
    DiscordPermissionOption("manage_messages", "Manage Messages (Mod)", 8192L),
    DiscordPermissionOption("administrator", "Administrator (Avoid!)", 8L, risky = true)
)

fun computeDiscordPermissionsInteger(selectedIds: Set<String>): Pair<Long, Boolean> {
    var mask = 0L
    var hasRisky = false
    DISCORD_BOT_PERMISSIONS.forEach { opt ->
        if (opt.id in selectedIds) {
            mask = mask or opt.bitValue
            if (opt.risky) hasRisky = true
        }
    }
    return mask to hasRisky
}

val BAYAAN_CODING_AND_STUDY_TIPS = listOf(
    "Python Security Tip: Never commit `.env` to GitHub—put `.env` in `.gitignore` and use `os.getenv()`.",
    "Discord Bot Tip: Always start with `discord.Intents.default()` instead of `Intents.all()` for least privilege.",
    "Gradebook Tip: Use the What-If Calculator inside Gradebook to see exact scores needed to reach Honor Roll!",
    "SpeedGrader Tip: Switch rubric tracks between Tajweed & Python Security and tap 1-4 to auto-calculate points.",
    "Tajweed & Study Tip: Pair 25-minute Pomodoro blocks with the interactive Study Flashcard Deck before class.",
    "Cyber Safety Tip: Never pass Discord user text into `eval()`—sanitize mentions with `discord.utils.escape_mentions()`."
)

