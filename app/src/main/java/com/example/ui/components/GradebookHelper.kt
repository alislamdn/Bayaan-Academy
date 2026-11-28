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
    val status: String, // "GRADED" | "SUBMITTED" | "COMPLETED" | "MISSING" | "NOT_STARTED" | "ACTIVE"
    val score: Long?,
    val maxPoints: Long,
    val pct: Int?,
    val feedback: String,
    val submission: ClassworkSubmission? = null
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
    val missingCount: Int
)

data class CourseGradebookData(
    val columns: List<CourseGradebookColumn>,
    val rows: List<CourseGradebookStudentRow>,
    val columnAverages: Map<String, Int?>,
    val classAveragePct: Int?
)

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

    data class StudentSeed(val uid: String, val name: String, val email: String)
    val studentMap = linkedMapOf<String, StudentSeed>()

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
        studentMap[key] = StudentSeed(resolvedUid, resolvedName, resolvedEmail)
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

    val rows = studentMap.values
        .map { st ->
            var earned = 0L
            var possible = 0L
            var completed = 0
            var missing = 0
            val cells = linkedMapOf<String, CourseGradebookCell>()

            columns.forEach { col ->
                if (col.kind == "CW") {
                    val matched = submissions.firstOrNull { sub ->
                        sub.classworkId == col.id &&
                            matchesStudentIdentity(sub.studentUid, sub.studentEmail, st.uid, st.email)
                    }
                    if (matched != null) {
                        completed += 1
                        val hasScore = (matched.parsedStatus == SubmissionStatus.GRADED ||
                            matched.parsedStatus == SubmissionStatus.COMPLETED) &&
                            matched.gradeScore != null
                        val pct = if (hasScore) {
                            val sc = matched.gradeScore ?: 0L
                            earned += sc
                            possible += col.maxPoints
                            ((sc * 100L) / col.maxPoints).toInt().coerceIn(0, 100)
                        } else null
                        cells[col.id] = CourseGradebookCell(
                            columnId = col.id,
                            status = matched.parsedStatus.name,
                            score = if (hasScore) matched.gradeScore else null,
                            maxPoints = col.maxPoints,
                            pct = pct,
                            feedback = matched.teacherFeedback,
                            submission = matched
                        )
                    } else {
                        val isAssignment = col.rawClasswork?.parsedType == ClassworkType.ASSIGNMENT
                        if (isAssignment) missing += 1
                        cells[col.id] = CourseGradebookCell(
                            columnId = col.id,
                            status = if (isAssignment) "MISSING" else "NOT_STARTED",
                            score = null,
                            maxPoints = col.maxPoints,
                            pct = null,
                            feedback = ""
                        )
                    }
                } else {
                    val quizId = col.rawQuiz?.id.orEmpty()
                    val ps = proctorSessions.firstOrNull { p ->
                        (p.assessmentId == quizId || p.assessmentTitle == col.title) &&
                            matchesStudentIdentity(p.studentUid, p.studentEmail, st.uid, st.email)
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
                            feedback = ps.status
                        )
                    } else {
                        missing += 1
                        cells[col.id] = CourseGradebookCell(
                            columnId = col.id,
                            status = ps?.status ?: "MISSING",
                            score = null,
                            maxPoints = 100L,
                            pct = null,
                            feedback = ""
                        )
                    }
                }
            }

            val overallPct = if (possible > 0L) {
                ((earned * 100L) / possible).toInt().coerceIn(0, 100)
            } else null

            CourseGradebookStudentRow(
                uid = st.uid,
                name = st.name,
                email = st.email,
                cells = cells,
                earnedPoints = earned,
                possiblePoints = possible,
                overallPct = overallPct,
                letterGrade = gradeLetterFromPct(overallPct),
                completedCount = completed,
                missingCount = missing
            )
        }
        .sortedBy { it.name.lowercase() }

    val colAverages = columns.associate { col ->
        val vals = rows.mapNotNull { it.cells[col.id]?.pct }
        col.id to if (vals.isNotEmpty()) vals.sum() / vals.size else null
    }
    val rowPcts = rows.mapNotNull { it.overallPct }
    val classAvg = if (rowPcts.isNotEmpty()) rowPcts.sum() / rowPcts.size else null

    return CourseGradebookData(
        columns = columns,
        rows = rows,
        columnAverages = colAverages,
        classAveragePct = classAvg
    )
}

fun formatGradebookSummary(classroomTitle: String, gradebook: CourseGradebookData): String = buildString {
    appendLine("Live BA class — Gradebook Summary")
    appendLine("Course: $classroomTitle")
    appendLine("Students: ${gradebook.rows.size} • Items & Quizzes: ${gradebook.columns.size} • Class Avg: ${gradebook.classAveragePct?.let { "$it%" } ?: "Pending"}")
    appendLine("----------------------------------------")
    gradebook.rows.forEach { row ->
        val gradeStr = row.overallPct?.let { "$it% (${row.letterGrade})" } ?: "Pending"
        appendLine("${row.name} (${row.email}): $gradeStr • Completed: ${row.completedCount} • Missing: ${row.missingCount}")
    }
}
