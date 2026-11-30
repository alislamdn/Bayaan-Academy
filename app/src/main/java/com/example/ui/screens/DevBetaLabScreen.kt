package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.beta.BetaLabPreferences
import com.example.data.beta.DISCORD_BOT_PERMISSIONS
import com.example.data.beta.DevTrackProfile
import com.example.data.beta.PYTHON_BOT_STARTERS
import com.example.data.beta.PYTHON_SECURITY_QUESTS
import com.example.data.beta.analyzePythonDiscordBotSnippet
import com.example.data.beta.buildDiagnosticBundle
import com.example.data.beta.computeDiscordPermissionsInteger
import com.example.data.beta.computePythonSecurityScore
import com.example.data.beta.simulateDiscordBotCommand
import com.example.data.beta.verifyPythonSecurityQuest
import com.example.data.model.UserProfile
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate900
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DevBetaLabScreen(
    profile: UserProfile,
    classroomsCount: Int,
    divisionLabel: String = "ALL",
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val betaFlags by BetaLabPreferences.flags.collectAsStateWithLifecycle()
    var activeTab by remember { mutableIntStateOf(0) } // 0: Beta Flags, 1: Python & Bot Lab, 2: Dev Track & Diagnostics

    var selectedStarterId by remember { mutableStateOf(PYTHON_BOT_STARTERS.first().id) }
    var pythonCode by remember { mutableStateOf(PYTHON_BOT_STARTERS.first().code) }
    var auditIssues by remember { mutableStateOf(analyzePythonDiscordBotSnippet(PYTHON_BOT_STARTERS.first().code)) }
    var activeQuestId by remember { mutableStateOf(PYTHON_SECURITY_QUESTS.first().id) }
    var questVerification by remember { mutableStateOf(verifyPythonSecurityQuest(PYTHON_SECURITY_QUESTS.first().id, PYTHON_BOT_STARTERS.first().code)) }
    val completedQuests = remember { mutableStateMapOf<String, Boolean>() }
    var selectedDiscordPerms by remember { mutableStateOf(setOf("send_messages", "read_history", "embed_links")) }
    var commandInput by remember { mutableStateOf("!ping") }
    val consoleLogs = remember {
        mutableStateListOf("Bayaan Python & Discord Security Lab ready! Pick a starter script or run !security.")
    }

    var savedTrack by remember(context) { mutableStateOf(BetaLabPreferences.loadDevTrackProfile(context)) }
    var trackChoice by remember { mutableStateOf(savedTrack.track) }
    var expChoice by remember { mutableStateOf(savedTrack.experienceLevel) }
    var motivationDraft by remember { mutableStateOf(savedTrack.motivation) }

    val diagnosticBundle = remember(profile, classroomsCount, divisionLabel, betaFlags) {
        buildDiagnosticBundle(
            userName = profile.name,
            userRole = profile.parsedRole.name,
            division = divisionLabel.ifBlank { "ALL" },
            classroomsCount = classroomsCount,
            flags = betaFlags
        )
    }

    fun showMsg(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(48.dp).testTag("dev_beta_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to workspace")
                    }
                },
                title = {
                    Column {
                        Text("Bayaan Dev & Beta Lab", fontWeight = FontWeight.Bold)
                        Text(
                            text = "Experimental Flags • Python & Bot Security • IT Diagnostics",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate600
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                listOf(
                    Triple(0, "Beta Flags", Icons.Rounded.Science),
                    Triple(1, "Python & Bot Lab", Icons.Rounded.Code),
                    Triple(2, "IT Diagnostics & Dev", Icons.Rounded.BugReport)
                ).forEach { (idx, label, icon) ->
                    FilterChip(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(label, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldContainer,
                            selectedLabelColor = EmeraldDeep
                        ),
                        modifier = Modifier.height(48.dp).testTag("dev_beta_tab_$idx")
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                when (activeTab) {
                    0 -> {
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Experimental Feature Flags",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(
                                            onClick = {
                                                BetaLabPreferences.resetAll(context)
                                                showMsg("Reset all Beta flags to defaults.")
                                            },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset Beta Flags", modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Reset")
                                        }
                                    }

                                    listOf(
                                        Triple(
                                            BetaLabPreferences.FLAG_COMPACT_UI,
                                            "Compact Workspace Density",
                                            betaFlags.compactUiEnabled to "Fits more classroom cards & tools cleanly without excessive scrolling."
                                        ),
                                        Triple(
                                            BetaLabPreferences.FLAG_POMODORO,
                                            "Beta Focus Pomodoro Bar",
                                            betaFlags.focusPomodoroEnabled to "Shows a live 25m Study / 5m Break timer bar inside the workspace."
                                        ),
                                        Triple(
                                            BetaLabPreferences.FLAG_TELEMETRY,
                                            "Developer Telemetry Strip",
                                            betaFlags.devTelemetryEnabled to "Displays live course count, role, and device diagnostics at a glance."
                                        ),
                                        Triple(
                                            BetaLabPreferences.FLAG_PYTHON_LAB,
                                            "Python & Discord Bot Security Lab",
                                            betaFlags.pythonSecurityLabEnabled to "Enables interactive discord.py secret & intent auditing."
                                        ),
                                        Triple(
                                            BetaLabPreferences.FLAG_SHORTCUTS,
                                            "Productivity Shortcut Tips",
                                            betaFlags.shortcutTipsEnabled to "Displays helpful quick-navigation tips for tablets & Chromebooks."
                                        ),
                                        Triple(
                                            BetaLabPreferences.FLAG_ZEN_FOCUS,
                                            "Zen Focus Mode",
                                            betaFlags.zenFocusModeEnabled to "Softens rank pressure and highlights a calm study focus badge in the workspace."
                                        ),
                                        Triple(
                                            BetaLabPreferences.FLAG_DAILY_TIP,
                                            "Daily Coding & Study Tip Strip",
                                            betaFlags.dailyStudyTipEnabled to "Shows rotating Python security, Gradebook & Tajweed study tips you can tap to cycle."
                                        )
                                    ).forEach { (key, title, statePair) ->
                                        val (checked, desc) = statePair
                                        Surface(
                                            color = if (checked) EmeraldContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                    Text(desc, style = MaterialTheme.typography.bodySmall, color = Slate600)
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Switch(
                                                    checked = checked,
                                                    onCheckedChange = {
                                                        BetaLabPreferences.toggleFlag(context, key)
                                                    },
                                                    modifier = Modifier.testTag("beta_flag_switch_$key")
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        item {
                            val score = computePythonSecurityScore(auditIssues)
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Security, contentDescription = null, tint = EmeraldPrimary)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Python & Discord Bot Security Lab",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            color = if (score >= 90) EmeraldContainer else if (score >= 60) AmberContainer else RoseContainer,
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text(
                                                text = "Score: $score/100",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (score >= 90) EmeraldDeep else if (score >= 60) AmberWarning else RoseDanger,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    LinearProgressIndicator(
                                        progress = { score / 100f },
                                        color = if (score >= 90) EmeraldPrimary else if (score >= 60) AmberWarning else RoseDanger,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        PYTHON_BOT_STARTERS.forEach { starter ->
                                            FilterChip(
                                                selected = selectedStarterId == starter.id,
                                                onClick = {
                                                    selectedStarterId = starter.id
                                                    pythonCode = starter.code
                                                    auditIssues = analyzePythonDiscordBotSnippet(starter.code)
                                                },
                                                label = { Text(starter.label, style = MaterialTheme.typography.labelSmall) },
                                                modifier = Modifier.height(48.dp)
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = pythonCode,
                                        onValueChange = { pythonCode = it },
                                        label = { Text("Python / discord.py Script") },
                                        minLines = 7,
                                        maxLines = 12,
                                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                        modifier = Modifier.fillMaxWidth().testTag("python_bot_editor")
                                    )

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Button(
                                            onClick = {
                                                val res = analyzePythonDiscordBotSnippet(pythonCode)
                                                auditIssues = res
                                                val summary = if (res.isEmpty()) {
                                                    "Security Audit PASSED (100/100)!"
                                                } else {
                                                    "Security Audit found ${res.size} item(s)."
                                                }
                                                consoleLogs += summary
                                                showMsg(summary)
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                                            modifier = Modifier.weight(1f).height(48.dp).testTag("run_python_audit_button")
                                        ) {
                                            Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Audit Code", fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(pythonCode))
                                                showMsg("Copied Python bot script!")
                                            },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Python code", modifier = Modifier.size(18.dp))
                                        }
                                    }

                                    if (auditIssues.isEmpty()) {
                                        Surface(color = EmeraldContainer.copy(alpha = 0.5f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                            Text(
                                                text = "Clean script! Secret token uses os.getenv() and intents follow Least Privilege.",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = EmeraldDeep,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    } else {
                                        auditIssues.forEach { issue ->
                                            Surface(
                                                color = RoseContainer.copy(alpha = 0.45f),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(modifier = Modifier.padding(10.dp)) {
                                                    Text(
                                                        text = "[${issue.severity}] ${issue.title}",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = RoseDanger
                                                    )
                                                    Text(issue.fix, style = MaterialTheme.typography.bodySmall)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Slate900, contentColor = PureWhite),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Text("Bot Command Simulator", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("!ping", "!schedule", "!tajweed", "!check_env", "!intents", "!gitignore", "!calc 2+2").forEach { cmd ->
                                            OutlinedButton(
                                                onClick = {
                                                    commandInput = cmd
                                                    val out = simulateDiscordBotCommand(cmd, pythonCode, profile.name, profile.parsedRole.name)
                                                    consoleLogs += "> $cmd"
                                                    consoleLogs += out
                                                },
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Text(cmd, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelSmall, color = PureWhite)
                                            }
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = commandInput,
                                            onValueChange = { commandInput = it },
                                            singleLine = true,
                                            label = { Text("Command", color = PureWhite.copy(alpha = 0.75f)) },
                                            modifier = Modifier.weight(1f).testTag("bot_command_input")
                                        )
                                        Button(
                                            onClick = {
                                                val out = simulateDiscordBotCommand(commandInput, pythonCode, profile.name, profile.parsedRole.name)
                                                consoleLogs += "> $commandInput"
                                                consoleLogs += out
                                            },
                                            modifier = Modifier.height(48.dp).testTag("run_bot_command_button")
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Run bot command")
                                        }
                                    }
                                    consoleLogs.takeLast(6).forEach { line ->
                                        Text(
                                            text = line,
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                            color = EmeraldContainer
                                        )
                                    }
                                }
                            }
                        }

                        // Guided Python & Discord Bot Security Quests
                        item {
                            val activeQuest = PYTHON_SECURITY_QUESTS.firstOrNull { it.id == activeQuestId } ?: PYTHON_SECURITY_QUESTS.first()
                            val passedCount = completedQuests.values.count { it }
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Coding Quests: Secure Discord Bots",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(color = EmeraldContainer, shape = RoundedCornerShape(50)) {
                                            Text(
                                                text = "$passedCount/${PYTHON_SECURITY_QUESTS.size} Verified",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = EmeraldDeep,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        PYTHON_SECURITY_QUESTS.forEachIndexed { qIdx, q ->
                                            val done = completedQuests[q.id] == true
                                            FilterChip(
                                                selected = activeQuestId == q.id,
                                                onClick = {
                                                    activeQuestId = q.id
                                                    pythonCode = q.starterCode
                                                    auditIssues = analyzePythonDiscordBotSnippet(q.starterCode)
                                                    questVerification = verifyPythonSecurityQuest(q.id, q.starterCode)
                                                },
                                                label = { Text("${if (done) "✓ " else ""}Q${qIdx + 1}", style = MaterialTheme.typography.labelSmall) },
                                                modifier = Modifier.testTag("python_quest_chip_${q.id}")
                                            )
                                        }
                                    }
                                    Surface(
                                        color = EmeraldContainer.copy(alpha = 0.35f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(10.dp)) {
                                            Text(activeQuest.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = EmeraldDeep)
                                            Text(activeQuest.goal, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = {
                                                pythonCode = activeQuest.starterCode
                                                auditIssues = analyzePythonDiscordBotSnippet(activeQuest.starterCode)
                                                questVerification = verifyPythonSecurityQuest(activeQuest.id, activeQuest.starterCode)
                                            },
                                            modifier = Modifier.weight(1f).height(44.dp)
                                        ) {
                                            Text("Load Broken Code", maxLines = 1)
                                        }
                                        Button(
                                            onClick = {
                                                val res = verifyPythonSecurityQuest(activeQuest.id, pythonCode)
                                                questVerification = res
                                                if (res.passed) {
                                                    completedQuests[activeQuest.id] = true
                                                    showMsg("Quest Verified! ${activeQuest.title}")
                                                } else {
                                                    showMsg("Fix ${res.failedChecks.size} check(s) in the editor above.")
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                                            modifier = Modifier.weight(1f).height(44.dp).testTag("verify_python_quest_button")
                                        ) {
                                            Text("Verify Solution", fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                    }
                                    questVerification.passedChecks.forEach { msg ->
                                        Text("✓ $msg", style = MaterialTheme.typography.labelSmall, color = EmeraldDeep)
                                    }
                                    questVerification.failedChecks.forEach { msg ->
                                        Text("• Fix: $msg", style = MaterialTheme.typography.labelSmall, color = RoseDanger)
                                    }
                                }
                            }
                        }

                        // Least-Privilege Discord Permissions & .gitignore Safety Builder
                        item {
                            val (permMask, hasRiskyAdmin) = remember(selectedDiscordPerms) {
                                computeDiscordPermissionsInteger(selectedDiscordPerms)
                            }
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, if (hasRiskyAdmin) RoseDanger else MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Discord Bot Least-Privilege Permissions",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            color = if (hasRiskyAdmin) RoseContainer else EmeraldContainer,
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text(
                                                text = "Mask: $permMask",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (hasRiskyAdmin) RoseDanger else EmeraldDeep,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    if (hasRiskyAdmin) {
                                        Surface(color = RoseContainer.copy(alpha = 0.6f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                            Text(
                                                text = "Security Warning: Administrator bypasses every channel lock! Only request exact permissions your bot needs.",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = RoseDanger,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    }
                                    DISCORD_BOT_PERMISSIONS.forEach { opt ->
                                        val checked = opt.id in selectedDiscordPerms
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                            Checkbox(
                                                checked = checked,
                                                onCheckedChange = { next ->
                                                    selectedDiscordPerms = if (next) selectedDiscordPerms + opt.id else selectedDiscordPerms - opt.id
                                                }
                                            )
                                            Text(
                                                text = opt.label,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (opt.risky) RoseDanger else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text("+${opt.bitValue}", style = MaterialTheme.typography.labelSmall, color = Slate600)
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(".env\n__pycache__/\n*.db\n.venv/\n"))
                                                showMsg("Copied safe .gitignore template!")
                                            },
                                            modifier = Modifier.weight(1f).height(44.dp).testTag("copy_gitignore_button")
                                        ) {
                                            Text("Copy .gitignore", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString("permissions = discord.Permissions($permMask)"))
                                                showMsg("Copied discord.Permissions($permMask)!")
                                            },
                                            modifier = Modifier.weight(1f).height(44.dp).testTag("copy_discord_perms_button")
                                        ) {
                                            Text("Copy Permissions", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Text(
                                        text = "Environment Diagnostic Bundle",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = diagnosticBundle,
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(diagnosticBundle))
                                            showMsg("Copied Android diagnostic bundle!")
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("copy_diagnostics_button")
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Copy Diagnostic Bundle", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Bayaan Dev & Beta Track",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(color = EmeraldContainer, shape = RoundedCornerShape(50)) {
                                            Text(
                                                text = savedTrack.status,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = EmeraldDeep,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("DEV" to "Developer", "BETA" to "Beta QA", "BOTH" to "Dev + Beta").forEach { (id, lbl) ->
                                            FilterChip(
                                                selected = trackChoice == id,
                                                onClick = { trackChoice = id },
                                                label = { Text(lbl) },
                                                modifier = Modifier.height(48.dp)
                                            )
                                        }
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("Beginner (Learning Python)", "Intermediate", "Advanced Builder").forEach { exp ->
                                            FilterChip(
                                                selected = expChoice == exp,
                                                onClick = { expChoice = exp },
                                                label = { Text(exp) },
                                                modifier = Modifier.height(48.dp)
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = motivationDraft,
                                        onValueChange = { motivationDraft = it },
                                        label = { Text("Project Idea / Beta Notes") },
                                        placeholder = { Text("e.g., Python Tajweed bot or Voice test QA") },
                                        minLines = 2,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        onClick = {
                                            val updated = DevTrackProfile(
                                                track = trackChoice,
                                                experienceLevel = expChoice,
                                                motivation = motivationDraft.trim(),
                                                status = "SAVED_IN_GUILD"
                                            )
                                            BetaLabPreferences.saveDevTrackProfile(context, updated)
                                            savedTrack = updated
                                            showMsg("Saved Bayaan Dev & Beta profile!")
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_dev_track_button")
                                    ) {
                                        Text("Save Dev & Beta Registration", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
