package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.AssessmentQuiz
import com.example.data.model.Classroom
import com.example.data.model.ProctorSession
import com.example.data.model.ProctorStatus
import com.example.data.model.QuizQuestion
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.components.ProctorStatusChip
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600

@Composable
fun ProctorAssessmentsTab(
    classroom: Classroom,
    profile: UserProfile,
    assessmentsState: UiState<List<AssessmentQuiz>>,
    proctorSessionsState: UiState<List<ProctorSession>>,
    onToggleProctorMode: (Boolean) -> Unit,
    onCreateAssessment: (title: String, desc: String, proctor: Boolean, minutes: Long, questions: List<QuizQuestion>) -> Unit,
    onStartAssessment: (AssessmentQuiz) -> Unit,
    onSendWarning: (studentUid: String, message: String) -> Unit,
    onSetTestLocked: (studentUid: String, locked: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val isStaff = profile.parsedRole.isStaff
    var showCreateQuizDialog by remember { mutableStateOf(false) }
    var warningTargetSession by remember { mutableStateOf<ProctorSession?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Proctor Mode Header Card
        item {
            Surface(
                color = if (classroom.proctorModeActive) EmeraldContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    1.dp,
                    if (classroom.proctorModeActive) EmeraldPrimary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = if (classroom.proctorModeActive) EmeraldPrimary else Slate500
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (classroom.proctorModeActive) "Proctor Mode ON" else "Proctor Mode OFF",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tracks app/tab switching, window focus loss, and copy-paste attempts with live alerts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate600
                        )
                    }
                    if (isStaff) {
                        Switch(
                            checked = classroom.proctorModeActive,
                            onCheckedChange = onToggleProctorMode,
                            modifier = Modifier.testTag("proctor_mode_switch")
                        )
                    }
                }
            }
        }

        // Teacher/Admin Live Proctor Dashboard
        if (isStaff) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Live Proctor Dashboard",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        onClick = { showCreateQuizDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                        modifier = Modifier.height(48.dp).testTag("create_quiz_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Create Quiz")
                    }
                }
            }

            when (proctorSessionsState) {
                is UiState.Loading -> item { CircularProgressIndicator() }
                is UiState.Error -> item { Text(proctorSessionsState.message, color = RoseDanger) }
                is UiState.Success -> {
                    val sessions = proctorSessionsState.data
                    if (sessions.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "No active student proctoring sessions in this class yet. When a student launches a proctored quiz, live focus & copy-paste telemetry appears here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate600,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(sessions, key = { it.id }) { session ->
                            LiveProctorStudentCard(
                                session = session,
                                onSendWarning = { warningTargetSession = session },
                                onToggleLock = { onSetTestLocked(session.studentUid, !session.testLocked) }
                            )
                        }
                    }
                }
            }
        }

        // Quizzes & Assessments List
        item {
            Text(
                text = "Assessments & Quizzes",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        when (assessmentsState) {
            is UiState.Loading -> item { CircularProgressIndicator() }
            is UiState.Error -> item { Text(assessmentsState.message, color = RoseDanger) }
            is UiState.Success -> {
                val quizzes = assessmentsState.data
                if (quizzes.isEmpty()) {
                    item {
                        Text(
                            text = "No quizzes posted yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Slate600
                        )
                    }
                } else {
                    items(quizzes, key = { it.id }) { quiz ->
                        AssessmentQuizCard(
                            quiz = quiz,
                            canLaunch = profile.parsedRole == UserRole.STUDENT,
                            onStart = { onStartAssessment(quiz) }
                        )
                    }
                }
            }
        }
    }

    if (showCreateQuizDialog) {
        CreateQuizDialog(
            onDismiss = { showCreateQuizDialog = false },
            onCreate = { title, desc, proctor, mins, questions ->
                onCreateAssessment(title, desc, proctor, mins, questions)
                showCreateQuizDialog = false
            }
        )
    }

    warningTargetSession?.let { target ->
        SendWarningDialog(
            studentName = target.studentName,
            onDismiss = { warningTargetSession = null },
            onSend = { msg ->
                onSendWarning(target.studentUid, msg)
                warningTargetSession = null
            }
        )
    }
}

@Composable
private fun LiveProctorStudentCard(
    session: ProctorSession,
    onSendWarning: () -> Unit,
    onToggleLock: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (session.parsedStatus == ProctorStatus.FLAGGED || session.testLocked) 1.5.dp else 1.dp,
            color = if (session.testLocked || session.parsedStatus == ProctorStatus.FLAGGED) {
                RoseDanger.copy(alpha = 0.6f)
            } else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(session.studentName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${session.studentEmail} • ${session.assessmentTitle}", style = MaterialTheme.typography.bodySmall, color = Slate600)
                }
                ProctorStatusChip(status = session.parsedStatus)
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                TelemetryMetricPill("Tab/App Switch", session.tabSwitchCount, Modifier.weight(1f))
                TelemetryMetricPill("Focus Loss", session.focusLossCount, Modifier.weight(1f))
                TelemetryMetricPill("Copy/Paste", session.copyPasteCount, Modifier.weight(1f))
            }

            if (session.submittedScore != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Submitted Score: ${session.submittedScore}%",
                    style = MaterialTheme.typography.titleSmall,
                    color = EmeraldPrimary
                )
            }

            if (session.recentEvents.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        session.recentEvents.takeLast(4).forEach { evt ->
                            Text(
                                text = evt,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = MonoFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (session.warningMessage.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = AmberContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Last Warning: ${session.warningMessage}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = AmberWarning,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onSendWarning,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("send_warning_${session.studentUid}")
                ) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Send Warning")
                }
                Button(
                    onClick = onToggleLock,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (session.testLocked) EmeraldPrimary else RoseDanger,
                        contentColor = PureWhite
                    ),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("lock_test_${session.studentUid}")
                ) {
                    Icon(
                        imageVector = if (session.testLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (session.testLocked) "Unlock Test" else "Lock Test")
                }
            }
        }
    }
}

@Composable
private fun TelemetryMetricPill(label: String, count: Long, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (count > 0) RoseDanger else EmeraldPrimary
            )
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = Slate600)
        }
    }
}

@Composable
private fun AssessmentQuizCard(
    quiz: AssessmentQuiz,
    canLaunch: Boolean,
    onStart: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Quiz, contentDescription = null, tint = EmeraldPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(quiz.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (quiz.proctorEnabled) {
                    Surface(color = EmeraldContainer, shape = RoundedCornerShape(50)) {
                        Text(
                            text = "PROCTORED",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldDeep,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(quiz.description, style = MaterialTheme.typography.bodySmall, color = Slate600)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${quiz.questions.size} Questions • ${quiz.durationMinutes} min",
                style = MaterialTheme.typography.labelMedium,
                color = Slate500
            )
            if (canLaunch) {
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onStart,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("start_quiz_${quiz.id}")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Start Assessment", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProctoredQuizSessionScreen(
    quiz: AssessmentQuiz,
    classroomProctorActive: Boolean,
    liveSession: ProctorSession?,
    onRecordProctorEvent: (label: String, isTabSwitch: Boolean, isFocusLoss: Boolean, isCopyPaste: Boolean) -> Unit,
    onSubmitScore: (Long) -> Unit,
    onExit: () -> Unit
) {
    BackHandler { onExit() }

    val proctoring = quiz.proctorEnabled || classroomProctorActive
    val lifecycleOwner = LocalLifecycleOwner.current
    val windowInfo = LocalWindowInfo.current
    val selectedAnswers = remember(quiz.id) { mutableStateMapOf<Int, Int>() }
    var reflectionResponse by remember(quiz.id) { mutableStateOf("") }
    var isFirstFocusObservation by remember { mutableStateOf(true) }

    // 1. Track Android App Backgrounding / App Switching (ON_PAUSE)
    DisposableEffect(lifecycleOwner, proctoring) {
        val observer = LifecycleEventObserver { _, event ->
            if (proctoring && event == Lifecycle.Event.ON_PAUSE) {
                onRecordProctorEvent("App / Tab switched away from assessment", true, false, false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 2. Track Window Focus Loss (Notification shade, split-screen, dialog overlay)
    LaunchedEffect(windowInfo.isWindowFocused, proctoring) {
        if (isFirstFocusObservation) {
            isFirstFocusObservation = false
            return@LaunchedEffect
        }
        if (proctoring && !windowInfo.isWindowFocused) {
            onRecordProctorEvent("Window focus lost during assessment", false, true, false)
        }
    }

    val isLocked = liveSession?.testLocked == true
    val warningMessage = liveSession?.warningMessage.orEmpty()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(quiz.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (proctoring) "Proctor Guard Active • App switch & paste monitored" else "Practice Mode",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (proctoring) EmeraldPrimary else Slate600
                    )
                }
                TextButton(onClick = onExit, modifier = Modifier.height(48.dp)) {
                    Text("Exit")
                }
            }

            if (warningMessage.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    color = AmberContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AmberWarning),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                        Icon(Icons.Rounded.Warning, contentDescription = "Teacher Warning", tint = AmberWarning)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Teacher Warning: $warningMessage",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = AmberWarning
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            quiz.questions.forEachIndexed { qIndex, question ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Q${qIndex + 1}. ${question.prompt}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        question.options.forEachIndexed { optIndex, optionText ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                RadioButton(
                                    selected = selectedAnswers[qIndex] == optIndex,
                                    onClick = { if (!isLocked) selectedAnswers[qIndex] = optIndex }
                                )
                                Text(text = optionText, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            // Short written reflection with automatic copy-paste detection
            OutlinedTextField(
                value = reflectionResponse,
                onValueChange = { incoming ->
                    if (proctoring && incoming.length - reflectionResponse.length > 8) {
                        onRecordProctorEvent("Clipboard paste attempt detected in written field", false, false, true)
                    } else {
                        reflectionResponse = incoming
                    }
                },
                label = { Text("Short Reflection (Pasting disabled in Proctor Mode)") },
                enabled = !isLocked,
                minLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("proctored_reflection_input")
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    val total = quiz.questions.size.coerceAtLeast(1)
                    val correct = quiz.questions.indices.count { i ->
                        selectedAnswers[i]?.toLong() == quiz.questions[i].correctIndex
                    }
                    onSubmitScore(((correct * 100L) / total))
                },
                enabled = !isLocked,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_assessment_button")
            ) {
                Text("Submit Assessment", fontWeight = FontWeight.Bold)
            }
        }

        // Real-time Lock Test Overlay when Teacher clicks "Lock Test"
        if (isLocked) {
            Surface(
                color = RoseContainer.copy(alpha = 0.96f),
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxSize().padding(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Test Locked",
                        tint = RoseDanger,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Assessment Locked by Teacher",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = RoseDanger
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = warningMessage.ifBlank { "Your proctored session has been locked. Please speak with your teacher." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    OutlinedButton(onClick = onExit, modifier = Modifier.height(48.dp)) {
                        Text("Return to Classroom")
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateQuizDialog(
    onDismiss: () -> Unit,
    onCreate: (title: String, desc: String, proctor: Boolean, minutes: Long, questions: List<QuizQuestion>) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var proctorEnabled by remember { mutableStateOf(true) }
    var durationText by remember { mutableStateOf("10") }
    var prompt by remember { mutableStateOf("") }
    var optA by remember { mutableStateOf("") }
    var optB by remember { mutableStateOf("") }
    var optC by remember { mutableStateOf("") }
    var correctIdx by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Quick Quiz") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Quiz Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Instructions") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Proctor Mode ON", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = proctorEnabled, onCheckedChange = { proctorEnabled = it })
                }
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Duration (Minutes)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("Question 1 Prompt") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("Option A (Correct if 0)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("Option B") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("Option C") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val mins = durationText.toLongOrNull() ?: 10L
                    val q = QuizQuestion(
                        prompt = prompt.ifBlank { "Sample Question" },
                        options = listOf(
                            optA.ifBlank { "Option A" },
                            optB.ifBlank { "Option B" },
                            optC.ifBlank { "Option C" }
                        ),
                        correctIndex = correctIdx.toLong()
                    )
                    onCreate(title, desc, proctorEnabled, mins, listOf(q))
                },
                enabled = title.isNotBlank()
            ) { Text("Publish") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun SendWarningDialog(
    studentName: String,
    onDismiss: () -> Unit,
    onSend: (String) -> Unit
) {
    var msg by remember { mutableStateOf("Please stay inside the assessment screen and avoid switching apps.") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Warn $studentName") },
        text = {
            OutlinedTextField(
                value = msg,
                onValueChange = { msg = it },
                label = { Text("Proctor Warning Message") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = { onSend(msg) }, enabled = msg.isNotBlank()) { Text("Send Warning") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
