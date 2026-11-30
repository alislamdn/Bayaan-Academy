package com.example.ui.components

import com.example.data.model.AssessmentQuiz
import com.example.data.model.Classroom
import com.example.data.model.ClassworkItem
import com.example.data.model.ClassworkSubmission
import com.example.data.model.ClassworkType
import com.example.data.model.ProctorSession
import com.example.data.model.SubmissionStatus

data class CourseGradebookColumn(
    val id: String,
    val title: String,
    val kind: String, // "CW" | "QUIZ"
    val cwHwKind: String, // "CW" | "HW" | "QUIZ"
    val maxPoints: Long,
    val rawClasswork: ClassworkItem? = null,
    val rawQuiz: AssessmentQuiz? = null
)

data class CourseGradebookCell(
    val columnId: String,
    val status: String, // "GRADED" | "SUBMITTED" | "COMPLETED" | "MISSING" | "LATE" | "EXCUSED" | "NOT_STARTED" | "ACTIVE"
    val score: Long?,
    val maxPoints: Long,
    val pct: Int?,
    val feedback: String,
    val submission: ClassworkSubmission? = null,
    val gradeTag: String = status,
    val cleanFeedback: String = stripGradeTagPrefix(feedback)
)

data class CourseGradebookStudentRow(
    val uid: String,
    val name: String,
    val email: String,
    val cells: Map<String, CourseGradebookCell>,
    val earnedPoints: Long,
    val possiblePoints: Long,
    val overallPct: Int?,
    val letterGrade: String,
    val completedCount: Int,
    val missingCount: Int,
    val pendingReviewCount: Int = 0,
    val excusedCount: Int = 0,
    val lateCount: Int = 0
)

data class CourseGradebookData(
    val columns: List<CourseGradebookColumn>,
    val rows: List<CourseGradebookStudentRow>,
    val columnAverages: Map<String, Int?>,
    val classAveragePct: Int?,
    val pendingReviewCount: Int = 0,
    val gradeDistribution: Map<String, Int> = emptyMap(),
    val honorRollCount: Int = 0,
    val needsSupportCount: Int = 0
)

private val GRADE_TAG_PREFIX_REGEX = Regex("^\\[(LATE|MISSING|EXCUSED|EXEMPT)]\\s*", RegexOption.IGNORE_CASE)

fun stripGradeTagPrefix(feedback: String): String =
    feedback.trim().replace(GRADE_TAG_PREFIX_REGEX, "").trim()

fun parseSubmissionGradeTag(submission: ClassworkSubmission): String {
    val trimmed = submission.teacherFeedback.trim()
    val match = GRADE_TAG_PREFIX_REGEX.find(trimmed)
    if (match != null) {
        return when (val tag = match.groupValues[1].uppercase()) {
            "EXEMPT" -> "EXCUSED"
            else -> tag
        }
    }
    return submission.parsedStatus.name
}

fun matchesStudentIdentity(
    recordUid: String,
    recordEmail: String,
    studentUid: String,
    studentEmail: String
): Boolean {
    if (studentUid.isNotBlank() && recordUid == studentUid) return true
    val cleanTarget = studentEmail.trim().lowercase()
    val cleanRec = recordEmail.trim().lowercase()
    return cleanTarget.isNotBlank() && cleanRec.isNotBlank() && cleanTarget == cleanRec
}

fun buildEnrolledStudentSeeds(
    classroom: Classroom,
    submissions: List<ClassworkSubmission> = emptyList(),
    proctorSessions: List<ProctorSession> = emptyList()
): List<Triple<String, String, String>> {
    data class Seed(val uid: String, val name: String, val email: String)
    val studentMap = linkedMapOf<String, Seed>()

    fun ensureStudent(uidRaw: String, emailRaw: String, nameRaw: String) {
        val emailLower = emailRaw.trim().lowercase()
        val key = emailLower.ifBlank { uidRaw.trim() }
        if (key.isBlank()) return
        val existing = studentMap[key]
        val resolvedUid = uidRaw.ifBlank { existing?.uid ?: "email_$key" }
        val resolvedName = nameRaw.ifBlank {
            existing?.name ?: emailLower.substringBefore("@").replaceFirstChar { it.uppercase() }
        }
        val resolvedEmail = emailLower.ifBlank { existing?.email.orEmpty() }
        studentMap[key] = Seed(resolvedUid, resolvedName, resolvedEmail)
    }

    classroom.enrolledEmails.forEachIndexed { idx, email ->
        val uid = classroom.studentUids.getOrNull(idx).orEmpty()
        ensureStudent(uid, email, email.substringBefore("@").replaceFirstChar { it.uppercase() })
    }
    submissions.forEach { sub ->
        ensureStudent(sub.studentUid, sub.studentEmail, sub.studentName)
    }
    proctorSessions.forEach { ps ->
        ensureStudent(ps.studentUid, ps.studentEmail, ps.studentName)
    }

    return studentMap.values
        .map { Triple(it.uid, it.name, it.email) }
        .sortedBy { it.second.lowercase() }
}

fun buildCourseGradebook(
    classroom: Classroom,
    classworkItems: List<ClassworkItem>,
    submissions: List<ClassworkSubmission>,
    assessments: List<AssessmentQuiz>,
    proctorSessions: List<ProctorSession>
): CourseGradebookData {
    val gradableItems = classworkItems.filter {
        !isClassLogEntry(it) && it.parsedType != ClassworkType.RESOURCE
    }
    val columns = buildList {
        gradableItems.forEach { item ->
            add(
                CourseGradebookColumn(
                    id = item.id,
                    title = item.title,
                    kind = "CW",
                    cwHwKind = inferCwHwKind(item),
                    maxPoints = item.maxPoints.coerceAtLeast(1L),
                    rawClasswork = item
                )
            )
        }
        assessments.forEach { quiz ->
            add(
                CourseGradebookColumn(
                    id = "quiz_${quiz.id}",
                    title = quiz.title,
                    kind = "QUIZ",
                    cwHwKind = "QUIZ",
                    maxPoints = 100L,
                    rawQuiz = quiz
                )
            )
        }
    }

    val seeds = buildEnrolledStudentSeeds(classroom, submissions, proctorSessions)

    val rows = seeds
        .map { (stUid, stName, stEmail) ->
            var earned = 0L
            var possible = 0L
            var completed = 0
            var missing = 0
            var pendingReview = 0
            var excused = 0
            var late = 0
            val cells = linkedMapOf<String, CourseGradebookCell>()

            columns.forEach { col ->
                if (col.kind == "CW") {
                    val matched = submissions.firstOrNull { sub ->
                        sub.classworkId == col.id &&
                            matchesStudentIdentity(sub.studentUid, sub.studentEmail, stUid, stEmail)
                    }
                    if (matched != null) {
                        val tag = parseSubmissionGradeTag(matched)
                        val isExcused = tag == "EXCUSED"
                        val isExplicitMissing = tag == "MISSING"
                        val isLate = tag == "LATE"
                        when {
                            isExcused -> excused += 1
                            isExplicitMissing -> missing += 1
                            else -> {
                                completed += 1
                                if (isLate) late += 1
                                if (matched.parsedStatus == SubmissionStatus.SUBMITTED) pendingReview += 1
                            }
                        }

                        val hasScore = !isExcused &&
                            (matched.parsedStatus == SubmissionStatus.GRADED ||
                                matched.parsedStatus == SubmissionStatus.COMPLETED) &&
                            matched.gradeScore != null
                        val pct = if (hasScore) {
                            val sc = matched.gradeScore ?: 0L
                            earned += sc
                            possible += col.maxPoints
                            ((sc * 100L) / col.maxPoints).toInt().coerceIn(0, 100)
                        } else null
                        val effectiveStatus = when {
                            isExcused -> "EXCUSED"
                            isExplicitMissing -> "MISSING"
                            isLate -> "LATE"
                            else -> matched.parsedStatus.name
                        }
                        cells[col.id] = CourseGradebookCell(
                            columnId = col.id,
                            status = effectiveStatus,
                            score = if (hasScore) matched.gradeScore else null,
                            maxPoints = col.maxPoints,
                            pct = pct,
                            feedback = matched.teacherFeedback,
                            submission = matched,
                            gradeTag = tag,
                            cleanFeedback = stripGradeTagPrefix(matched.teacherFeedback)
                        )
                    } else {
                        val isAssignment = col.rawClasswork?.parsedType == ClassworkType.ASSIGNMENT
                        if (isAssignment) missing += 1
                        val status = if (isAssignment) "MISSING" else "NOT_STARTED"
                        cells[col.id] = CourseGradebookCell(
                            columnId = col.id,
                            status = status,
                            score = null,
                            maxPoints = col.maxPoints,
                            pct = null,
                            feedback = "",
                            gradeTag = status,
                            cleanFeedback = ""
                        )
                    }
                } else {
                    val quizId = col.rawQuiz?.id.orEmpty()
                    val ps = proctorSessions.firstOrNull { p ->
                        (p.assessmentId == quizId || p.assessmentTitle == col.title) &&
                            matchesStudentIdentity(p.studentUid, p.studentEmail, stUid, stEmail)
                    }
                    if (ps?.submittedScore != null) {
                        val sc = ps.submittedScore
                        earned += sc
                        possible += 100L
                        completed += 1
                        cells[col.id] = CourseGradebookCell(
                            columnId = col.id,
                            status = "GRADED",
                            score = sc,
                            maxPoints = 100L,
                            pct = sc.toInt().coerceIn(0, 100),
                            feedback = ps.status,
                            gradeTag = "GRADED",
                            cleanFeedback = ps.status
                        )
                    } else {
                        missing += 1
                        val status = ps?.status ?: "MISSING"
                        cells[col.id] = CourseGradebookCell(
                            columnId = col.id,
                            status = status,
                            score = null,
                            maxPoints = 100L,
                            pct = null,
                            feedback = "",
                            gradeTag = status,
                            cleanFeedback = ""
                        )
                    }
                }
            }

            val overallPct = if (possible > 0L) {
                ((earned * 100L) / possible).toInt().coerceIn(0, 100)
            } else null

            CourseGradebookStudentRow(
                uid = stUid,
                name = stName,
                email = stEmail,
                cells = cells,
                earnedPoints = earned,
                possiblePoints = possible,
                overallPct = overallPct,
                letterGrade = gradeLetterFromPct(overallPct),
                completedCount = completed,
                missingCount = missing,
                pendingReviewCount = pendingReview,
                excusedCount = excused,
                lateCount = late
            )
        }

    val colAverages = columns.associate { col ->
        val vals = rows.mapNotNull { it.cells[col.id]?.pct }
        col.id to if (vals.isNotEmpty()) vals.sum() / vals.size else null
    }
    val rowPcts = rows.mapNotNull { it.overallPct }
    val classAvg = if (rowPcts.isNotEmpty()) rowPcts.sum() / rowPcts.size else null

    val distCounts = linkedMapOf("A" to 0, "B" to 0, "C" to 0, "D" to 0, "F" to 0)
    rows.forEach { row ->
        val base = row.letterGrade.firstOrNull()?.uppercaseChar()?.toString()
        if (base != null && base in distCounts) {
            distCounts[base] = (distCounts[base] ?: 0) + 1
        }
    }

    val totalPending = rows.sumOf { it.pendingReviewCount }
    val honorRoll = rows.count { (it.overallPct ?: -1) >= 90 }
    val needsSupport = rows.count { (it.overallPct != null && it.overallPct < 70) || it.missingCount >= 2 }

    return CourseGradebookData(
        columns = columns,
        rows = rows,
        columnAverages = colAverages,
        classAveragePct = classAvg,
        pendingReviewCount = totalPending,
        gradeDistribution = distCounts,
        honorRollCount = honorRoll,
        needsSupportCount = needsSupport
    )
}

fun formatGradebookSummary(classroomTitle: String, gradebook: CourseGradebookData): String = buildString {
    appendLine("Live BA class — Gradebook Summary")
    appendLine("Course: $classroomTitle")
    appendLine("Students: ${gradebook.rows.size} • Items & Quizzes: ${gradebook.columns.size} • Class Avg: ${gradebook.classAveragePct?.let { "$it%" } ?: "Pending"}")
    appendLine("Pending Review: ${gradebook.pendingReviewCount} • Honor Roll (90%+): ${gradebook.honorRollCount} • Needs Support: ${gradebook.needsSupportCount}")
    appendLine("----------------------------------------")
    gradebook.rows.forEach { row ->
        val gradeStr = row.overallPct?.let { "$it% (${row.letterGrade})" } ?: "Pending"
        appendLine("${row.name} (${row.email}): $gradeStr • Completed: ${row.completedCount} • Missing: ${row.missingCount}")
    }
}

fun formatStudentGradeReport(
    classroomTitle: String,
    row: CourseGradebookStudentRow,
    columns: List<CourseGradebookColumn>
): String = buildString {
    appendLine("Bayaan Academy — Student Grade Report")
    appendLine("Course: $classroomTitle")
    appendLine("Student: ${row.name}${if (row.email.isNotBlank()) " (${row.email})" else ""}")
    val overall = row.overallPct?.let { "$it% (${row.letterGrade})" } ?: "Pending"
    appendLine("Overall Standing: $overall • Points: ${row.earnedPoints}/${row.possiblePoints}")
    appendLine("Completed: ${row.completedCount} • Missing: ${row.missingCount} • Pending Review: ${row.pendingReviewCount} • Excused: ${row.excusedCount}")
    appendLine("----------------------------------------")
    columns.forEach { col ->
        val cell = row.cells[col.id]
        val scoreStr = when {
            cell == null -> "—"
            cell.status == "EXCUSED" -> "EXCUSED"
            cell.score != null -> "${cell.score}/${cell.maxPoints} (${cell.pct ?: 0}%)${if (cell.status == "LATE") " [LATE]" else ""}"
            else -> cell.status
        }
        val fb = cell?.cleanFeedback?.takeIf { it.isNotBlank() }?.let { " — Feedback: $it" }.orEmpty()
        appendLine("• [${col.cwHwKind}] ${col.title}: $scoreStr$fb")
    }
}

private fun csvEscape(value: String): String {
    val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n')
    return if (needsQuotes) "\"${value.replace("\"", "\"\"")}\"" else value
}

fun formatGradebookCsv(classroomTitle: String, gradebook: CourseGradebookData): String {
    val header = listOf(
        "Student Name",
        "Student Email",
        "Overall %",
        "Letter",
        "Completed",
        "Missing",
        "Pending",
        "Excused"
    ) + gradebook.columns.map { "${it.title} (/${it.maxPoints})" }

    val lines = mutableListOf(
        listOf(classroomTitle, "Live BA class Gradebook").joinToString(",") { csvEscape(it) },
        header.joinToString(",") { csvEscape(it) }
    )
    gradebook.rows.forEach { row ->
        val rowCols = listOf(
            row.name,
            row.email,
            row.overallPct?.let { "$it%" } ?: "Pending",
            row.letterGrade,
            row.completedCount.toString(),
            row.missingCount.toString(),
            row.pendingReviewCount.toString(),
            row.excusedCount.toString()
        ) + gradebook.columns.map { col ->
            val cell = row.cells[col.id]
            when {
                cell == null -> ""
                cell.status == "EXCUSED" -> "EXCUSED"
                cell.score != null -> "${cell.score}/${cell.maxPoints}${if (cell.status == "LATE") " [LATE]" else ""}"
                else -> cell.status
            }
        }
        lines.add(rowCols.joinToString(",") { csvEscape(it) })
    }
    return lines.joinToString("\n")
}

data class WhatIfProjectionResult(
    val currentPct: Int?,
    val projectedPct: Int?,
    val projectedLetter: String,
    val earnedPoints: Long,
    val possiblePoints: Long,
    val deltaPct: Int?,
    val remainingPossiblePoints: Long,
    val neededRemainingAvgPct: Int?
)

fun computeWhatIfProjection(
    row: CourseGradebookStudentRow,
    columns: List<CourseGradebookColumn>,
    hypotheticalScores: Map<String, Long?>,
    targetPct: Int? = null
): WhatIfProjectionResult {
    var earned = 0L
    var possible = 0L
    var remainingPossible = 0L

    columns.forEach { col ->
        val cell = row.cells[col.id]
        val isExcused = cell?.status == "EXCUSED"
        val hasHypothetical = hypotheticalScores.containsKey(col.id)
        val hypScore = hypotheticalScores[col.id]
        when {
            hasHypothetical && hypScore != null -> {
                earned += hypScore.coerceIn(0L, col.maxPoints * 2L)
                possible += col.maxPoints
            }
            !isExcused && cell?.score != null -> {
                earned += cell.score.coerceIn(0L, col.maxPoints * 2L)
                possible += col.maxPoints
            }
            !isExcused -> {
                remainingPossible += col.maxPoints
            }
        }
    }

    val projectedPct = if (possible > 0L) {
        ((earned * 100L) / possible).toInt().coerceIn(0, 100)
    } else null
    val currentPct = row.overallPct
    val deltaPct = if (projectedPct != null && currentPct != null) projectedPct - currentPct else null

    val neededAvg = if (targetPct != null && remainingPossible > 0L) {
        val totalPossibleWithRemaining = possible + remainingPossible
        val requiredTotalEarned = kotlin.math.ceil((targetPct.toDouble() / 100.0) * totalPossibleWithRemaining.toDouble()).toLong()
        val neededPoints = (requiredTotalEarned - earned).coerceAtLeast(0L)
        ((neededPoints * 100.0) / remainingPossible.toDouble()).let { kotlin.math.ceil(it).toInt() }
    } else null

    return WhatIfProjectionResult(
        currentPct = currentPct,
        projectedPct = projectedPct,
        projectedLetter = gradeLetterFromPct(projectedPct),
        earnedPoints = earned,
        possiblePoints = possible,
        deltaPct = deltaPct,
        remainingPossiblePoints = remainingPossible,
        neededRemainingAvgPct = neededAvg
    )
}

