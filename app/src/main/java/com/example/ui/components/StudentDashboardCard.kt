package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Classroom
import com.example.data.model.ClassworkItem
import com.example.data.model.ClassworkSubmission
import com.example.data.model.ClassworkType
import com.example.data.model.ProctorSession
import com.example.data.model.SubmissionStatus
import com.example.data.schedule.AcademyScheduleHelper
import com.example.data.schedule.AcademyScheduleStatus
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.SkyInfo
import com.example.ui.theme.Slate600

data class StudentDeadlineItem(
    val classworkId: String,
    val title: String,
    val dueDateLabel: String,
    val kindTag: String,
    val maxPoints: Long
)

data class StudentDashboardMetrics(
    val overallGradePct: Int?,
    val letterGrade: String,
    val gradedCount: Int,
    val completedCount: Int,
    val totalLearningCount: Int,
    val upcomingDeadlines: List<StudentDeadlineItem>,
    val latestClassLogTitle: String?,
    val latestClassLogDate: String?,
    val classLogCount: Int
)

fun isClassLogEntry(item: ClassworkItem): Boolean =
    item.parsedType == ClassworkType.RESOURCE &&
        item.resourceCategory.equals("Class Log", ignoreCase = true)

fun inferCwHwKind(item: ClassworkItem): String {
    val combined = "${item.dueDateLabel} ${item.title} ${item.description} ${item.resourceCategory}".lowercase()
    return when {
        "hw:" in combined || "homework" in combined || "hw •" in combined || "(hw)" in combined ||
            "reflection" in combined || "essay" in combined || "due friday" in combined ||
            "due tomorrow" in combined || "next monday" in combined -> "HW"
        else -> "CW"
    }
}

fun gradeLetterFromPct(pct: Int?): String = when {
    pct == null -> "--"
    pct >= 93 -> "A"
    pct >= 90 -> "A-"
    pct >= 87 -> "B+"
    pct >= 83 -> "B"
    pct >= 80 -> "B-"
    pct >= 77 -> "C+"
    pct >= 73 -> "C"
    pct >= 70 -> "C-"
    pct >= 60 -> "D"
    else -> "F"
}

fun computeStudentDashboardMetrics(
    studentUid: String,
    classworkItems: List<ClassworkItem>,
    submissions: List<ClassworkSubmission>,
    proctorSessions: List<ProctorSession> = emptyList()
): StudentDashboardMetrics {
    val classLogs = classworkItems.filter { isClassLogEntry(it) }
    val learningItems = classworkItems.filter {
        !isClassLogEntry(it) && it.parsedType != ClassworkType.RESOURCE
    }

    val mySubmissions = submissions.filter { it.studentUid == studentUid }
    val completedIds = mySubmissions.map { it.classworkId }.toSet()
    val completedCount = learningItems.count { it.id in completedIds }

    val gradedSubs = mySubmissions.filter {
        it.parsedStatus == SubmissionStatus.GRADED && it.gradeScore != null
    }
    val subEarned = gradedSubs.sumOf { it.gradeScore ?: 0L }
    val subPossible = gradedSubs.sumOf { sub ->
        classworkItems.firstOrNull { it.id == sub.classworkId }?.maxPoints ?: 100L
    }

    val myQuizScores = proctorSessions.filter {
        it.studentUid == studentUid && it.submittedScore != null
    }
    val quizEarned = myQuizScores.sumOf { it.submittedScore ?: 0L }
    val quizPossible = myQuizScores.size * 100L

    val totalEarned = subEarned + quizEarned
    val totalPossible = subPossible + quizPossible
    val overallPct = if (totalPossible > 0L) {
        ((totalEarned * 100L) / totalPossible).toInt().coerceIn(0, 100)
    } else null

    val pendingItems = learningItems
        .filter { it.id !in completedIds }
        .sortedByDescending { it.parsedType == ClassworkType.ASSIGNMENT }
        .map { item ->
            StudentDeadlineItem(
                classworkId = item.id,
                title = item.title,
                dueDateLabel = item.dueDateLabel.ifBlank { "Upcoming" },
                kindTag = inferCwHwKind(item),
                maxPoints = item.maxPoints
            )
        }

    val latestLog = classLogs.firstOrNull()

    return StudentDashboardMetrics(
        overallGradePct = overallPct,
        letterGrade = gradeLetterFromPct(overallPct),
        gradedCount = gradedSubs.size + myQuizScores.size,
        completedCount = completedCount,
        totalLearningCount = learningItems.size,
        upcomingDeadlines = pendingItems,
        latestClassLogTitle = latestLog?.title,
        latestClassLogDate = latestLog?.dueDateLabel,
        classLogCount = classLogs.size
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentDashboardCard(
    classroom: Classroom,
    metrics: StudentDashboardMetrics,
    bayaanBucksBalance: Long,
    onOpenBucksCenter: () -> Unit,
    onOpenCwHw: () -> Unit,
    onOpenClassLog: () -> Unit,
    modifier: Modifier = Modifier,
    scheduleStatus: AcademyScheduleStatus = remember { AcademyScheduleHelper.evaluate() }
) {
    var expanded by remember(classroom.id) { mutableStateOf(true) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.28f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .testTag("student_dashboard_card")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = EmeraldContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.School,
                        contentDescription = null,
                        tint = EmeraldDeep,
                        modifier = Modifier.padding(7.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Student Dashboard",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldDeep,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        AcademySchedulePill(scheduleStatus = scheduleStatus)
                    }
                    Text(
                        text = buildString {
                            append(classroom.title)
                            if (classroom.baCourseCode.isNotBlank()) {
                                append(" • ${classroom.baCourseCode}")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate600,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Clickable Bayaan Bucks Balance Link
                Surface(
                    onClick = onOpenBucksCenter,
                    color = AmberContainer,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("student_dashboard_bucks_link")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = "Bayaan Bucks Balance",
                            tint = AmberWarning,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "$bayaanBucksBalance BB",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = AmberWarning
                        )
                    }
                }

                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("student_dashboard_toggle")
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Collapse Student Dashboard" else "Expand Student Dashboard",
                        tint = Slate600
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Overall Grade Box
                        Surface(
                            color = EmeraldContainer.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.2f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "OVERALL GRADE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldDeep
                                )
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (metrics.overallGradePct != null) "${metrics.overallGradePct}%" else "--%",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = EmeraldDeep
                                    )
                                    if (metrics.overallGradePct != null) {
                                        Surface(color = EmeraldPrimary, shape = RoundedCornerShape(6.dp)) {
                                            Text(
                                                text = metrics.letterGrade,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = PureWhite,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${metrics.completedCount}/${metrics.totalLearningCount} BA CW/HW done",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate600,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (metrics.totalLearningCount > 0) {
                                    Spacer(modifier = Modifier.height(5.dp))
                                    LinearProgressIndicator(
                                        progress = {
                                            (metrics.completedCount.toFloat() / metrics.totalLearningCount.toFloat())
                                                .coerceIn(0f, 1f)
                                        },
                                        color = EmeraldPrimary,
                                        trackColor = PureWhite,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(50))
                                    )
                                }
                            }
                        }

                        // Latest Class Log Box
                        Surface(
                            onClick = onOpenClassLog,
                            color = SkyContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SkyInfo.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("student_dashboard_classlog_button")
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.HistoryEdu,
                                        contentDescription = null,
                                        tint = SkyInfo,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "CLASS LOG (${metrics.classLogCount})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = SkyInfo
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = metrics.latestClassLogTitle ?: "No session logged yet",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = metrics.latestClassLogDate?.let { "$it • Tap to open" } ?: "Tap to view logs",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate600,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Upcoming Deadlines from BA CW/HW
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = EmeraldDeep,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Upcoming BA CW/HW Deadlines (${metrics.upcomingDeadlines.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldDeep,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = onOpenCwHw,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("student_dashboard_cwhw_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Assignment,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Open CW/HW", fontWeight = FontWeight.Bold)
                                }
                            }

                            if (scheduleStatus.isFridayNoClass) {
                                Text(
                                    text = "Jumu'ah off-day: no live classes today — optional Friday async HW due dates stay open.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberWarning,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (metrics.upcomingDeadlines.isEmpty()) {
                                Text(
                                    text = "All BA CW/HW lessons and assignments are caught up!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldDeep,
                                    fontWeight = FontWeight.SemiBold
                                )
                            } else {
                                metrics.upcomingDeadlines.take(2).forEach { deadline ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Surface(
                                            color = if (deadline.kindTag == "HW") IndigoContainer else SkyContainer,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = deadline.kindTag,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (deadline.kindTag == "HW") IndigoAccent else SkyInfo,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = deadline.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = deadline.dueDateLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AmberWarning,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenBucksCenter,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("student_dashboard_bucks_center_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = null,
                                tint = AmberWarning,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Bayaan Bucks Center ($bayaanBucksBalance BB)", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
