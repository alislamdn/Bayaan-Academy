package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Grade
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Classroom
import com.example.data.model.ClassworkItem
import com.example.data.model.ClassworkSubmission
import com.example.data.model.SubmissionStatus
import com.example.ui.components.CourseGradebookColumn
import com.example.ui.components.CourseGradebookStudentRow
import com.example.ui.components.buildEnrolledStudentSeeds
import com.example.ui.components.matchesStudentIdentity
import com.example.ui.components.parseSubmissionGradeTag
import com.example.ui.components.stripGradeTagPrefix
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentSpeedGraderDialog(
    classroom: Classroom,
    item: ClassworkItem,
    submissions: List<ClassworkSubmission>,
    initialStudentUid: String? = null,
    initialStudentEmail: String? = null,
    onDismiss: () -> Unit,
    onSaveStudentGrade: (
        studentUid: String,
        studentName: String,
        studentEmail: String,
        score: Long?,
        gradeTag: String,
        feedback: String
    ) -> Unit,
    onBulkMarkMissing: (enrolledRoster: List<Triple<String, String, String>>) -> Unit,
    onAwardBonusBucks: (studentUid: String, studentName: String, studentEmail: String) -> Unit,
    onOpenAttachmentUrl: (String) -> Unit,
    onOpenHowToGrade: () -> Unit
) {
    val studentRoster = remember(classroom, submissions) {
        buildEnrolledStudentSeeds(classroom = classroom, submissions = submissions)
    }

    val startIdx = remember(studentRoster, initialStudentUid, initialStudentEmail) {
        val matchedIdx = studentRoster.indexOfFirst { (uid, _, email) ->
            matchesStudentIdentity(
                recordUid = uid,
                recordEmail = email,
                studentUid = initialStudentUid.orEmpty(),
                studentEmail = initialStudentEmail.orEmpty()
            )
        }
        if (matchedIdx >= 0) matchedIdx else 0
    }

    var studentIdx by remember(item.id, startIdx) { mutableIntStateOf(startIdx) }
    LaunchedEffect(studentRoster.size) {
        if (studentIdx >= studentRoster.size && studentRoster.isNotEmpty()) {
            studentIdx = 0
        }
    }

    val activeStudent = studentRoster.getOrNull(studentIdx)
    val activeSub = remember(activeStudent, submissions, item.id) {
        activeStudent?.let { (stUid, _, stEmail) ->
            submissions.firstOrNull { sub ->
                sub.classworkId == item.id &&
                    matchesStudentIdentity(sub.studentUid, sub.studentEmail, stUid, stEmail)
            }
        }
    }

    val maxPts = item.maxPoints.coerceAtLeast(1L)
    var gradeTag by remember(activeStudent, activeSub) {
        mutableStateOf(
            when {
                activeSub == null -> "GRADED"
                else -> {
                    val parsed = parseSubmissionGradeTag(activeSub)
                    if (parsed in listOf("GRADED", "LATE", "MISSING", "EXCUSED")) parsed else "GRADED"
                }
            }
        )
    }
    var scoreText by remember(activeStudent, activeSub) {
        mutableStateOf(
            when {
                activeSub?.gradeScore != null -> activeSub.gradeScore.toString()
                activeSub?.parsedStatus == SubmissionStatus.SUBMITTED -> maxPts.toString()
                else -> ""
            }
        )
    }
    var feedbackText by remember(activeStudent, activeSub) {
        mutableStateOf(activeSub?.let { stripGradeTagPrefix(it.teacherFeedback) }.orEmpty())
    }
    var rubricScores by remember(activeStudent) {
        mutableStateOf(listOf(4, 4, 4, 4)) // Tajweed/Clarity, Accuracy, Effort, Adab (out of 4 each)
    }

    val gradedCount = remember(studentRoster, submissions, item.id) {
        studentRoster.count { (stUid, _, stEmail) ->
            val sub = submissions.firstOrNull {
                it.classworkId == item.id && matchesStudentIdentity(it.studentUid, it.studentEmail, stUid, stEmail)
            }
            sub != null && sub.parsedStatus == SubmissionStatus.GRADED
        }
    }
    val pendingCount = remember(studentRoster, submissions, item.id) {
        studentRoster.count { (stUid, _, stEmail) ->
            val sub = submissions.firstOrNull {
                it.classworkId == item.id && matchesStudentIdentity(it.studentUid, it.studentEmail, stUid, stEmail)
            }
            sub != null && sub.parsedStatus == SubmissionStatus.SUBMITTED
        }
    }

    fun submitActiveGrade(advanceNext: Boolean) {
        val (stUid, stName, stEmail) = activeStudent ?: return
        val scoreValue: Long? = when (gradeTag) {
            "EXCUSED" -> null
            "MISSING" -> (scoreText.toLongOrNull() ?: 0L).coerceIn(0L, maxPts * 2)
            else -> (scoreText.toLongOrNull() ?: maxPts).coerceIn(0L, maxPts * 2)
        }
        onSaveStudentGrade(stUid, stName, stEmail, scoreValue, gradeTag, feedbackText)
        if (advanceNext && studentIdx < studentRoster.lastIndex) {
            studentIdx += 1
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 12.dp)
                .testTag("speed_grader_dialog")
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header Row
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SpeedGrader: ${item.title}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Max $maxPts pts • Graded $gradedCount/${studentRoster.size} • Pending $pendingCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldDeep
                        )
                    }
                    IconButton(
                        onClick = onOpenHowToGrade,
                        modifier = Modifier.size(48.dp).testTag("speed_grader_help_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = "How to grade each student tutorial",
                            tint = EmeraldPrimary
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp).testTag("speed_grader_close_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close SpeedGrader")
                    }
                }

                if (studentRoster.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No students enrolled in this course yet. Enroll students in Roster to grade individually.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Slate600,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    // Student Navigator Strip (Prev / Next + Quick Chips)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = { if (studentIdx > 0) studentIdx -= 1 },
                            enabled = studentIdx > 0,
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.height(48.dp).testTag("speed_grader_prev_student")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous student", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Prev")
                        }
                        Surface(
                            color = EmeraldContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp)
                            ) {
                                Text(
                                    text = "Student ${studentIdx + 1} of ${studentRoster.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldDeep
                                )
                                Text(
                                    text = activeStudent?.second.orEmpty(),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { if (studentIdx < studentRoster.lastIndex) studentIdx += 1 },
                            enabled = studentIdx < studentRoster.lastIndex,
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.height(48.dp).testTag("speed_grader_next_student")
                        ) {
                            Text("Next")
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next student", modifier = Modifier.size(16.dp))
                        }
                    }

                    // Selectable Student Queue Strip
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(studentRoster, key = { idx, st -> "${idx}_${st.first}_${st.third}" }) { idx, (stUid, stName, stEmail) ->
                            val stSub = submissions.firstOrNull { sub ->
                                sub.classworkId == item.id && matchesStudentIdentity(sub.studentUid, sub.studentEmail, stUid, stEmail)
                            }
                            val chipSuffix = when {
                                stSub == null -> "•"
                                parseSubmissionGradeTag(stSub) == "EXCUSED" -> "EX"
                                parseSubmissionGradeTag(stSub) == "MISSING" -> "M"
                                stSub.gradeScore != null -> "${stSub.gradeScore}p"
                                stSub.parsedStatus == SubmissionStatus.SUBMITTED -> "⏳"
                                else -> "✓"
                            }
                            FilterChip(
                                selected = idx == studentIdx,
                                onClick = { studentIdx = idx },
                                label = { Text("${stName.substringBefore(" ")} ($chipSuffix)", maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldPrimary,
                                    selectedLabelColor = PureWhite
                                ),
                                modifier = Modifier.testTag("speed_grader_student_chip_$idx")
                            )
                        }
                    }

                    // Active Student Work Preview Card
                    val stStatusTag = activeSub?.let { parseSubmissionGradeTag(it) } ?: "NOT_SUBMITTED"
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(activeStudent?.second.orEmpty(), fontWeight = FontWeight.Bold)
                                    if (!activeStudent?.third.isNullOrBlank()) {
                                        Text(activeStudent?.third.orEmpty(), style = MaterialTheme.typography.labelSmall, color = Slate600)
                                    }
                                }
                                val (bg, fg, label) = when (stStatusTag) {
                                    "EXCUSED" -> Triple(IndigoContainer, IndigoAccent, "Excused")
                                    "MISSING" -> Triple(RoseContainer, RoseDanger, "Missing")
                                    "LATE" -> Triple(AmberContainer, AmberWarning, "Late ${activeSub?.gradeScore ?: 0}/$maxPts")
                                    "GRADED" -> Triple(EmeraldContainer, EmeraldDeep, "Graded ${activeSub?.gradeScore ?: 0}/$maxPts")
                                    "SUBMITTED" -> Triple(SkyContainer, SkyInfo, "Submitted")
                                    "COMPLETED" -> Triple(EmeraldContainer, EmeraldDeep, "Completed")
                                    else -> Triple(AmberContainer, AmberWarning, "Not Submitted")
                                }
                                Surface(color = bg, shape = RoundedCornerShape(50)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = fg,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = activeSub?.responseText?.takeIf { it.isNotBlank() }
                                    ?: "No response submitted yet — you can still enter a grade, mark Missing (0), or mark Excused.",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (activeSub != null) MaterialTheme.colorScheme.onSurface else Slate600
                            )
                            if (activeSub?.attachmentUrl?.isNotBlank() == true) {
                                OutlinedButton(
                                    onClick = { onOpenAttachmentUrl(activeSub.attachmentUrl) },
                                    modifier = Modifier.height(40.dp)
                                ) {
                                    Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open Attachment", maxLines = 1)
                                }
                            }
                        }
                    }

                    // Grade Status Selector
                    Text(
                        text = "Grade Status",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Slate600
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "GRADED" to "Graded",
                            "LATE" to "Late",
                            "MISSING" to "Missing (0)",
                            "EXCUSED" to "Excused"
                        ).forEach { (tag, label) ->
                            FilterChip(
                                selected = gradeTag == tag,
                                onClick = {
                                    gradeTag = tag
                                    if (tag == "MISSING") {
                                        scoreText = "0"
                                        if (feedbackText.isBlank()) feedbackText = "Missing assignment — please submit for credit."
                                    } else if (tag == "EXCUSED") {
                                        scoreText = ""
                                    } else if (scoreText.isBlank()) {
                                        scoreText = maxPts.toString()
                                    }
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("speed_grader_status_$tag")
                            )
                        }
                    }

                    // Score + Quick Percentages
                    OutlinedTextField(
                        value = scoreText,
                        onValueChange = { scoreText = it.filter { ch -> ch.isDigit() } },
                        enabled = gradeTag != "EXCUSED",
                        label = { Text(if (gradeTag == "EXCUSED") "Score (Excused from GPA)" else "Score (out of $maxPts pts)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("speed_grader_score_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(
                            "Mastery" to 100,
                            "Great" to 92,
                            "Proficient" to 85,
                            "Review" to 75,
                            "Zero" to 0
                        ).forEach { (lbl, pct) ->
                            OutlinedButton(
                                onClick = {
                                    if (gradeTag == "EXCUSED") gradeTag = "GRADED"
                                    val pts = ((maxPts * pct) / 100L).coerceIn(0L, maxPts)
                                    scoreText = pts.toString()
                                    if (pct == 0 && gradeTag == "GRADED") {
                                        gradeTag = "MISSING"
                                    }
                                    if (feedbackText.isBlank() && pct > 0) {
                                        feedbackText = "$lbl ($pct%)"
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 40.dp)
                            ) {
                                Text("$pct%", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                    }

                    // 4-Criterion Evaluator Rubric
                    Surface(
                        color = EmeraldContainer.copy(alpha = 0.28f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "4-Point Quick Rubric (Tap 1–4 to auto-calculate score)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldDeep
                            )
                            val criteria = listOf("Tajweed & Clarity", "Accuracy", "Effort", "Adab")
                            criteria.forEachIndexed { idx, crit ->
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Text(crit, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        listOf(1, 2, 3, 4).forEach { pt ->
                                            val selected = rubricScores[idx] == pt
                                            Surface(
                                                onClick = {
                                                    val next = rubricScores.toMutableList()
                                                    next[idx] = pt
                                                    rubricScores = next
                                                    val avgRatio = next.sum().toFloat() / 16f
                                                    val calc = kotlin.math.round(avgRatio * maxPts).toLong().coerceIn(0L, maxPts)
                                                    if (gradeTag == "EXCUSED") gradeTag = "GRADED"
                                                    scoreText = calc.toString()
                                                },
                                                color = if (selected) EmeraldPrimary else PureWhite,
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, if (selected) EmeraldPrimary else MaterialTheme.colorScheme.outlineVariant),
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = pt.toString(),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (selected) PureWhite else Slate600
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Feedback + Quick Praise Chips
                    OutlinedTextField(
                        value = feedbackText,
                        onValueChange = { feedbackText = it },
                        label = { Text("Teacher Feedback / Praise") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("speed_grader_feedback_input")
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val chips = listOf(
                            "MashaAllah, great work!",
                            "Review Tajweed rules",
                            "Late submission accepted",
                            "Please add more detail"
                        )
                        itemsIndexed(chips) { _, chip ->
                            OutlinedButton(
                                onClick = { feedbackText = chip },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Text("+ $chip", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                    }

                    // Save Actions
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { submitActiveGrade(advanceNext = true) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("speed_grader_save_next_button")
                        ) {
                            Text(
                                text = if (studentIdx < studentRoster.lastIndex) "Save & Next →" else "Save Grade",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        if (studentIdx < studentRoster.lastIndex) {
                            OutlinedButton(
                                onClick = { submitActiveGrade(advanceNext = false) },
                                modifier = Modifier.height(48.dp).testTag("speed_grader_save_only_button")
                            ) {
                                Text("Save")
                            }
                        }
                        activeStudent?.let { (stUid, stName, stEmail) ->
                            OutlinedButton(
                                onClick = { onAwardBonusBucks(stUid, stName, stEmail) },
                                modifier = Modifier.height(48.dp).testTag("speed_grader_award_bucks_button")
                            ) {
                                Icon(Icons.Rounded.MonetizationOn, contentDescription = "Award 5 Bayaan Bucks", tint = AmberWarning, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("+5 BB", color = AmberWarning, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TextButton(
                            onClick = { onBulkMarkMissing(studentRoster) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("speed_grader_bulk_missing_button")
                        ) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = RoseDanger, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mark Unsubmitted Missing (0)", color = RoseDanger, style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Done", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HowToGradeTutorialDialog(
    onDismiss: () -> Unit,
    onOpenGradebook: (() -> Unit)? = null
) {
    var stepIndex by remember { mutableIntStateOf(0) }
    val steps = listOf(
        Triple(
            "Step 1: Open an Assignment in SpeedGrader",
            "Go to Classwork -> BA CW/HW and tap Grade on any assignment card, or open Gradebook and tap any student assignment cell or Quick Grade button.",
            listOf(
                "Every enrolled student appears in SpeedGrader—even those who haven't clicked Submit yet.",
                "Pending turned-in work also shows up in the Gradebook's Pending Review queue."
            )
        ),
        Triple(
            "Step 2: Pick Status, Score & 4-Pt Rubric",
            "Use Prev / Next or the top student chips to jump to each student. Inspect their written response or attachment link on the top card.",
            listOf(
                "Pick a Grade Status: Graded, Late, Missing (0), or Excused (excluded from GPA).",
                "Tap 100% / 92% / 85% / 75% quick-fill or score the 4-Pt Rubric (Tajweed, Accuracy, Effort, Adab) to auto-calculate points."
            )
        ),
        Triple(
            "Step 3: Leave Feedback, Save & Next + Bonus Bucks",
            "Add personalized praise or tap a quick feedback chip, then tap Save & Next → to move smoothly through your entire class roster.",
            listOf(
                "Tap +5 BB anytime to award bonus Bayaan Bucks for neat work or great recitation.",
                "Use Mark Unsubmitted Missing (0) at the bottom to update missing work in one tap."
            )
        ),
        Triple(
            "Step 4: Track Progress & Share Gradebook Reports",
            "Switch to the Gradebook sub-tab to view the A–F grade distribution, filter students (Pending Grade, Has Missing, Honor Roll), and export reports.",
            listOf(
                "Tap any student header card in Gradebook to open their full Student Grade Report and Copy Parent Report.",
                "Tap Copy CSV in the Gradebook header to export the entire course spreadsheet."
            )
        )
    )
    val current = steps[stepIndex]

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.School, contentDescription = null, tint = EmeraldPrimary)
                Text("How to Grade Each Student", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    steps.indices.forEach { idx ->
                        Surface(
                            color = if (idx <= stepIndex) EmeraldPrimary else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clickable { stepIndex = idx }
                        ) {}
                    }
                }
                Surface(
                    color = EmeraldContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "STEP ${stepIndex + 1} OF ${steps.size}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldDeep
                        )
                        Text(current.first, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(current.second, style = MaterialTheme.typography.bodySmall)
                        current.third.forEach { bullet ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                                Text(bullet, style = MaterialTheme.typography.bodySmall, color = Slate600)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (stepIndex > 0) {
                    TextButton(onClick = { stepIndex -= 1 }) { Text("← Back") }
                }
                if (stepIndex < steps.lastIndex) {
                    Button(
                        onClick = { stepIndex += 1 },
                        modifier = Modifier.testTag("grading_tutorial_next_button")
                    ) {
                        Text("Next Step →")
                    }
                } else {
                    if (onOpenGradebook != null) {
                        OutlinedButton(onClick = {
                            onDismiss()
                            onOpenGradebook()
                        }) {
                            Text("Open Gradebook")
                        }
                    }
                    Button(onClick = onDismiss) { Text("Start Grading") }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentGradeDetailReportDialog(
    classroomTitle: String,
    row: CourseGradebookStudentRow,
    columns: List<CourseGradebookColumn>,
    isStaff: Boolean,
    onDismiss: () -> Unit,
    onCopyParentReport: () -> Unit,
    onGradeColumnForStudent: (CourseGradebookColumn) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("${row.name} — Grade Report", fontWeight = FontWeight.Bold)
                if (row.email.isNotBlank()) {
                    Text(row.email, style = MaterialTheme.typography.labelSmall, color = Slate600)
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Surface(
                    color = EmeraldContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(classroomTitle, style = MaterialTheme.typography.labelSmall, color = EmeraldDeep)
                            Text(
                                text = row.overallPct?.let { "$it% (${row.letterGrade})" } ?: "Pending Grades",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldDeep
                            )
                            Text(
                                text = "Points: ${row.earnedPoints}/${row.possiblePoints}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate600
                            )
                        }
                        Icon(Icons.Rounded.Assessment, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(28.dp))
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(color = SkyContainer, shape = RoundedCornerShape(8.dp)) {
                        Text("Done: ${row.completedCount}", style = MaterialTheme.typography.labelSmall, color = SkyInfo, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                    Surface(color = if (row.missingCount > 0) RoseContainer else EmeraldContainer, shape = RoundedCornerShape(8.dp)) {
                        Text("Missing: ${row.missingCount}", style = MaterialTheme.typography.labelSmall, color = if (row.missingCount > 0) RoseDanger else EmeraldDeep, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                    if (row.pendingReviewCount > 0) {
                        Surface(color = AmberContainer, shape = RoundedCornerShape(8.dp)) {
                            Text("Pending: ${row.pendingReviewCount}", style = MaterialTheme.typography.labelSmall, color = AmberWarning, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                        }
                    }
                    if (row.excusedCount > 0) {
                        Surface(color = IndigoContainer, shape = RoundedCornerShape(8.dp)) {
                            Text("Excused: ${row.excusedCount}", style = MaterialTheme.typography.labelSmall, color = IndigoAccent, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                if (columns.isEmpty()) {
                    Text("No assignments or quizzes posted yet.", style = MaterialTheme.typography.bodySmall, color = Slate600)
                } else {
                    columns.forEach { col ->
                        val cell = row.cells[col.id]
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("[${col.cwHwKind}] ${col.title}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    val statusText = when {
                                        cell == null -> "—"
                                        cell.status == "EXCUSED" -> "Excused (excluded)"
                                        cell.score != null -> "${cell.score}/${cell.maxPoints} (${cell.pct ?: 0}%)${if (cell.status == "LATE") " • Late" else ""}"
                                        else -> cell.status.lowercase().replaceFirstChar { it.uppercase() }
                                    }
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (cell?.status == "MISSING") RoseDanger else EmeraldDeep
                                    )
                                    if (cell?.cleanFeedback?.isNotBlank() == true) {
                                        Text(
                                            text = "Feedback: ${cell.cleanFeedback}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Slate600
                                        )
                                    }
                                }
                                if (isStaff && col.rawClasswork != null) {
                                    OutlinedButton(
                                        onClick = { onGradeColumnForStudent(col) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                        modifier = Modifier.height(36.dp)
                                    ) {
                                        Icon(Icons.Rounded.Grade, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Grade", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onCopyParentReport,
                modifier = Modifier.testTag("copy_student_parent_report_button")
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copy Parent Report")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
