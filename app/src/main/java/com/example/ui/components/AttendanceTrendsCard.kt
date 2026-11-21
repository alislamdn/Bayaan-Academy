package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate600
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class AttendanceRiskLevel(val label: String) {
    HIGH_RISK("HIGH RISK"),
    WATCH("WATCH"),
    ON_TRACK("ON TRACK")
}

enum class AttendanceWatchFilter(val label: String) {
    AT_RISK("Flagged"),
    LATE("Freq. Late"),
    ABSENT("Freq. Absent"),
    ALL("All")
}

data class WeeklyAttendanceBucket(
    val weekKey: String,
    val label: String,
    val presentCount: Int,
    val lateCount: Int,
    val absentCount: Int
) {
    val total: Int get() = presentCount + lateCount + absentCount
    val onTimeRatePct: Int get() = if (total > 0) ((presentCount * 100f) / total).toInt() else 0
}

data class StudentAttendanceRisk(
    val studentEmail: String,
    val studentName: String,
    val presentCount: Int,
    val lateCount: Int,
    val absentCount: Int,
    val riskLevel: AttendanceRiskLevel
) {
    val total: Int get() = presentCount + lateCount + absentCount
    val onTimeRatePct: Int get() = if (total > 0) ((presentCount * 100f) / total).toInt() else 100
}

data class AttendanceTrendsReport(
    val totalRecords: Int,
    val presentCount: Int,
    val lateCount: Int,
    val absentCount: Int,
    val onTimeRatePct: Int,
    val flaggedCount: Int,
    val weeklyBuckets: List<WeeklyAttendanceBucket>,
    val studentRisks: List<StudentAttendanceRisk>
)

private fun parseRecordDateMs(record: AttendanceRecord, referenceTimeMs: Long): Long {
    val raw = record.dateLabel.trim()
    if (raw.isEmpty() || raw.equals("Today", ignoreCase = true)) {
        return record.createdAt?.toDate()?.time ?: referenceTimeMs
    }
    val formats = listOf("MMM dd, yyyy", "yyyy-MM-dd", "MM/dd/yyyy")
    for (pattern in formats) {
        try {
            val fmt = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
            val parsed = fmt.parse(raw)
            if (parsed != null) return parsed.time
        } catch (_: Exception) {
        }
    }
    return record.createdAt?.toDate()?.time ?: referenceTimeMs
}

private fun weekStartCalendar(timeMs: Long): Calendar {
    return Calendar.getInstance(Locale.US).apply {
        timeInMillis = timeMs
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        val dow = get(Calendar.DAY_OF_WEEK)
        val diffFromMonday = if (dow == Calendar.SUNDAY) -6 else Calendar.MONDAY - dow
        add(Calendar.DAY_OF_MONTH, diffFromMonday)
    }
}

fun computeAttendanceTrends(
    records: List<AttendanceRecord>,
    enrolledEmails: List<String>,
    referenceTimeMs: Long = System.currentTimeMillis(),
    weeksWindow: Int = 4
): AttendanceTrendsReport {
    val safeWeeks = weeksWindow.coerceIn(1, 12)
    val shortFormat = SimpleDateFormat("MMM d", Locale.US)
    val keyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    val currentWeekCal = weekStartCalendar(referenceTimeMs)
    val windowStartCal = (currentWeekCal.clone() as Calendar).apply {
        add(Calendar.WEEK_OF_YEAR, -(safeWeeks - 1))
    }
    val windowStartMs = windowStartCal.timeInMillis

    val bucketOrder = mutableListOf<String>()
    val bucketLabels = mutableMapOf<String, String>()
    val bucketCounts = mutableMapOf<String, IntArray>() // [present, late, absent]

    for (i in (safeWeeks - 1) downTo 0) {
        val cal = (currentWeekCal.clone() as Calendar).apply {
            add(Calendar.WEEK_OF_YEAR, -i)
        }
        val key = keyFormat.format(Date(cal.timeInMillis))
        bucketOrder.add(key)
        bucketLabels[key] = shortFormat.format(Date(cal.timeInMillis))
        bucketCounts[key] = IntArray(3)
    }

    val studentNames = mutableMapOf<String, String>()
    val studentCounts = mutableMapOf<String, IntArray>()

    enrolledEmails.forEach { rawEmail ->
        val clean = rawEmail.trim().lowercase()
        if (clean.isNotEmpty()) {
            studentNames.putIfAbsent(clean, clean.substringBefore("@").replaceFirstChar { it.uppercase() })
            studentCounts.putIfAbsent(clean, IntArray(3))
        }
    }

    var totalPresent = 0
    var totalLate = 0
    var totalAbsent = 0

    records.forEach { rec ->
        val recMs = parseRecordDateMs(rec, referenceTimeMs)
        if (recMs < windowStartMs) return@forEach

        val wkKey = keyFormat.format(Date(weekStartCalendar(recMs).timeInMillis))
        val idx = when (rec.parsedStatus) {
            AttendanceStatus.PRESENT, AttendanceStatus.EXCUSED -> 0
            AttendanceStatus.LATE -> 1
            AttendanceStatus.ABSENT -> 2
        }
        when (idx) {
            0 -> totalPresent++
            1 -> totalLate++
            2 -> totalAbsent++
        }
        bucketCounts[wkKey]?.let { it[idx]++ }

        val cleanEmail = rec.studentEmail.trim().lowercase()
        if (cleanEmail.isNotEmpty()) {
            if (rec.studentName.isNotBlank()) {
                studentNames[cleanEmail] = rec.studentName
            } else {
                studentNames.putIfAbsent(cleanEmail, cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() })
            }
            val arr = studentCounts.getOrPut(cleanEmail) { IntArray(3) }
            arr[idx]++
        }
    }

    val weeklyBuckets = bucketOrder.map { key ->
        val arr = bucketCounts.getValue(key)
        WeeklyAttendanceBucket(
            weekKey = key,
            label = bucketLabels.getValue(key),
            presentCount = arr[0],
            lateCount = arr[1],
            absentCount = arr[2]
        )
    }

    val studentRisks = studentCounts.entries.map { (email, arr) ->
        val p = arr[0]
        val l = arr[1]
        val a = arr[2]
        val total = p + l + a
        val issueCount = l + a
        val issuePct = if (total > 0) (issueCount * 100f) / total else 0f
        val risk = when {
            a >= 3 || (issueCount >= 4 && issuePct >= 40f) || (a >= 1 && total >= 3 && issuePct >= 50f) -> AttendanceRiskLevel.HIGH_RISK
            l >= 2 || a >= 1 || (total >= 2 && issuePct >= 25f) -> AttendanceRiskLevel.WATCH
            else -> AttendanceRiskLevel.ON_TRACK
        }
        StudentAttendanceRisk(
            studentEmail = email,
            studentName = studentNames[email] ?: email,
            presentCount = p,
            lateCount = l,
            absentCount = a,
            riskLevel = risk
        )
    }.sortedWith(
        compareBy<StudentAttendanceRisk> {
            when (it.riskLevel) {
                AttendanceRiskLevel.HIGH_RISK -> 0
                AttendanceRiskLevel.WATCH -> 1
                AttendanceRiskLevel.ON_TRACK -> 2
            }
        }.thenByDescending { it.absentCount }
            .thenByDescending { it.lateCount }
            .thenBy { it.studentName }
    )

    val total = totalPresent + totalLate + totalAbsent
    val onTimePct = if (total > 0) ((totalPresent * 100f) / total).toInt() else 0
    val flagged = studentRisks.count { it.riskLevel != AttendanceRiskLevel.ON_TRACK }

    return AttendanceTrendsReport(
        totalRecords = total,
        presentCount = totalPresent,
        lateCount = totalLate,
        absentCount = totalAbsent,
        onTimeRatePct = onTimePct,
        flaggedCount = flagged,
        weeklyBuckets = weeklyBuckets,
        studentRisks = studentRisks
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttendanceTrendsCard(
    classTitle: String,
    records: List<AttendanceRecord>,
    enrolledEmails: List<String>,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var selectedFilter by remember { mutableStateOf(AttendanceWatchFilter.AT_RISK) }
    val report = remember(records, enrolledEmails) {
        computeAttendanceTrends(records = records, enrolledEmails = enrolledEmails, weeksWindow = 4)
    }

    val filteredStudents = remember(report, selectedFilter) {
        report.studentRisks.filter { st ->
            when (selectedFilter) {
                AttendanceWatchFilter.AT_RISK -> st.riskLevel != AttendanceRiskLevel.ON_TRACK
                AttendanceWatchFilter.LATE -> st.lateCount > 0
                AttendanceWatchFilter.ABSENT -> st.absentCount > 0
                AttendanceWatchFilter.ALL -> true
            }
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("attendance_trends_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Assessment, contentDescription = null, tint = EmeraldPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Weekly Attendance Trends (4W)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${report.onTimeRatePct}% on-time • ${report.presentCount} Present, ${report.lateCount} Late, ${report.absentCount} Absent",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate600
                    )
                }
                Surface(
                    color = if (report.flaggedCount > 0) RoseContainer else EmeraldContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = if (report.flaggedCount > 0) "${report.flaggedCount} Flagged" else "All On Track",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (report.flaggedCount > 0) RoseDanger else EmeraldDeep,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Native Compose Canvas Weekly Stacked Bar Chart
            if (report.totalRecords == 0) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Mark student attendance below to generate weekly trend charts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate600,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                val maxWeekTotal = (report.weeklyBuckets.maxOfOrNull { it.total } ?: 1).coerceAtLeast(1)
                Column {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                    ) {
                        val buckets = report.weeklyBuckets
                        val count = buckets.size.coerceAtLeast(1)
                        val slotWidth = size.width / count
                        val barWidth = (slotWidth * 0.46f).coerceAtMost(44.dp.toPx())
                        val chartHeight = size.height

                        buckets.forEachIndexed { idx, bucket ->
                            val x = slotWidth * idx + (slotWidth - barWidth) / 2f
                            drawRoundRect(
                                color = Slate200.copy(alpha = 0.45f),
                                topLeft = Offset(x, 0f),
                                size = Size(barWidth, chartHeight),
                                cornerRadius = CornerRadius(10f, 10f)
                            )

                            val presentH = (bucket.presentCount.toFloat() / maxWeekTotal) * chartHeight
                            val lateH = (bucket.lateCount.toFloat() / maxWeekTotal) * chartHeight
                            val absentH = (bucket.absentCount.toFloat() / maxWeekTotal) * chartHeight

                            var cursorY = chartHeight
                            if (presentH > 0f) {
                                cursorY -= presentH
                                drawRect(
                                    color = EmeraldPrimary,
                                    topLeft = Offset(x, cursorY),
                                    size = Size(barWidth, presentH)
                                )
                            }
                            if (lateH > 0f) {
                                cursorY -= lateH
                                drawRect(
                                    color = AmberWarning,
                                    topLeft = Offset(x, cursorY),
                                    size = Size(barWidth, lateH)
                                )
                            }
                            if (absentH > 0f) {
                                cursorY -= absentH
                                drawRect(
                                    color = RoseDanger,
                                    topLeft = Offset(x, cursorY),
                                    size = Size(barWidth, absentH)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        report.weeklyBuckets.forEach { bucket ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = bucket.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate600,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (bucket.total > 0) "${bucket.onTimeRatePct}%" else "—",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldDeep
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TrendLegendItem(color = EmeraldPrimary, label = "Present")
                        TrendLegendItem(color = AmberWarning, label = "Late")
                        TrendLegendItem(color = RoseDanger, label = "Absent")
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Student Late / Absent Watchlist",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AttendanceWatchFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("trends_filter_${filter.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            if (filteredStudents.isEmpty()) {
                Text(
                    text = if (selectedFilter == AttendanceWatchFilter.AT_RISK) {
                        "No students flagged for frequent late or absent patterns."
                    } else {
                        "No student records match this filter."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filteredStudents.forEach { student ->
                        val (badgeBg, badgeFg) = when (student.riskLevel) {
                            AttendanceRiskLevel.HIGH_RISK -> RoseContainer to RoseDanger
                            AttendanceRiskLevel.WATCH -> AmberContainer to AmberWarning
                            AttendanceRiskLevel.ON_TRACK -> EmeraldContainer to EmeraldDeep
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("trends_student_row_${student.studentEmail}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(color = badgeBg, shape = RoundedCornerShape(50)) {
                                            Text(
                                                text = student.riskLevel.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = badgeFg,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = student.studentName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${student.presentCount} Present • ${student.lateCount} Late • ${student.absentCount} Absent (${student.onTimeRatePct}% on-time)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Slate600
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val note = "Assalamu Alaikum — Attendance check-in for $classTitle: ${student.studentName} recorded ${student.absentCount} Absent and ${student.lateCount} Late mark(s) over the past 4 weeks."
                                        clipboard.setText(AnnotatedString(note))
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("copy_parent_alert_${student.studentEmail}")
                                ) {
                                    Icon(
                                        Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy Parent Attendance Alert for ${student.studentName}",
                                        tint = EmeraldPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendLegendItem(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = Slate600)
    }
}
