package com.example

import com.example.data.canvas.CanvasLmsClient
import com.example.data.model.AssessmentQuiz
import com.example.data.model.ClassworkType
import com.example.data.model.ProctorStatus
import com.example.data.model.SubmissionStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.repository.DemoAcademyRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CanvasAndProctorUnitTest {

    @Test
    fun `canvas url and deep link parser extracts courseId and classId`() {
        val deepLink = CanvasLmsClient.buildCanvasJoinDeepLink(
            classId = "quran_tajweed",
            canvasCourseId = "10425",
            canvasInstanceUrl = "https://bayaan.instructure.com"
        )
        val parsedDeep = CanvasLmsClient.parseCanvasOrJoinLink(deepLink)
        assertEquals("quran_tajweed", parsedDeep.classIdOrCode)
        assertEquals("10425", parsedDeep.canvasCourseId)

        val parsedCanvasUrl = CanvasLmsClient.parseCanvasOrJoinLink(
            "https://school.instructure.com/courses/10425/modules"
        )
        assertEquals("10425", parsedCanvasUrl.canvasCourseId)
        assertEquals("https://school.instructure.com", parsedCanvasUrl.canvasInstanceUrl)

        val parsedCodeOnly = CanvasLmsClient.parseCanvasOrJoinLink("10425")
        assertEquals("10425", parsedCodeOnly.canvasCourseId)

        val parsedSchemeless = CanvasLmsClient.parseCanvasOrJoinLink("school.instructure.com/courses/55901/assignments")
        assertEquals("55901", parsedSchemeless.canvasCourseId)
        assertEquals("https://school.instructure.com", parsedSchemeless.canvasInstanceUrl)

        val parsedHash = CanvasLmsClient.parseCanvasOrJoinLink("https://bayaan.pages.dev/#/?classId=quran_tajweed&courseId=10425")
        assertEquals("quran_tajweed", parsedHash.classIdOrCode)
        assertEquals("10425", parsedHash.canvasCourseId)
    }

    @Test
    fun `demo repository supports canvas join, assignment submission and grading, and screen-share proctoring`() = runBlocking {
        val repo = DemoAcademyRepository()
        val teacher = UserProfile(
            uid = "demo_teacher_uid",
            name = "Ustadh Tariq",
            email = "tariq.teacher@bayaan.demo",
            role = UserRole.TEACHER.name
        )
        val newStudent = UserProfile(
            uid = "canvas_student_99",
            name = "Bilal Canvas",
            email = "bilal.canvas@example.com",
            role = UserRole.STUDENT.name
        )

        // Student joins Quran & Tajweed via linked Canvas course ID 10425
        val joinResult = repo.joinClassroomFromCanvasOrCode(
            profile = newStudent,
            classIdOrCode = "",
            canvasCourseId = "10425"
        )
        assertTrue(joinResult.isSuccess)
        val joinedClassId = joinResult.getOrThrow()
        assertEquals("quran_tajweed", joinedClassId)

        val classes = repo.observeClassroomsForUser(newStudent).first()
        val quranClass = classes.first { it.id == "quran_tajweed" }
        assertTrue(newStudent.uid in quranClass.studentUids)

        // Student completes lesson and submits assignment
        val items = repo.observeClasswork(quranClass.id, newStudent.uid, newStudent.email).first()
        val assignment = items.first { it.parsedType == ClassworkType.ASSIGNMENT }
        val submitResult = repo.submitClasswork(
            classroom = quranClass,
            studentProfile = newStudent,
            item = assignment,
            responseText = "Practiced Surah Al-Mulk 1-5 with Idgham",
            attachmentUrl = "",
            completedOnly = false
        )
        assertTrue(submitResult.isSuccess)

        val submissionsAfterSubmit = repo.observeSubmissions(quranClass.id, teacher.uid, true).first()
        val studentSub = submissionsAfterSubmit.first { it.studentUid == newStudent.uid && it.classworkId == assignment.id }
        assertEquals(SubmissionStatus.SUBMITTED, studentSub.parsedStatus)

        // Teacher grades submission
        val gradeResult = repo.gradeClassworkSubmission(quranClass, studentSub.id, 96L, "Excellent Makharij!")
        assertTrue(gradeResult.isSuccess)
        val submissionsAfterGrade = repo.observeSubmissions(quranClass.id, teacher.uid, true).first()
        val gradedSub = submissionsAfterGrade.first { it.id == studentSub.id }
        assertEquals(SubmissionStatus.GRADED, gradedSub.parsedStatus)
        assertEquals(96L, gradedSub.gradeScore)

        // Teacher verifies Screen-Share Proctor Mode & violation telemetry
        repo.toggleScreenShareProctorRequired(quranClass.id, true)
        val quiz = AssessmentQuiz(id = "q_test", title = "Tajweed Live Quiz", proctorEnabled = true)
        repo.upsertStudentProctorSession(
            classroom = quranClass,
            studentProfile = newStudent,
            assessment = quiz,
            status = ProctorStatus.FLAGGED,
            tabSwitchCount = 0L,
            focusLossCount = 0L,
            copyPasteCount = 0L,
            recentEvents = listOf("Proctor Screen Share stopped mid-assessment"),
            screenShareProctored = false,
            screenShareViolationCount = 1L
        )
        val sessions = repo.observeProctorSessions(quranClass.id, true, teacher.uid).first()
        val recorded = sessions.first { it.studentUid == newStudent.uid }
        assertEquals(ProctorStatus.FLAGGED, recorded.parsedStatus)
        assertEquals(1L, recorded.screenShareViolationCount)
    }

    @Test
    fun `demo repository creates multiple courses with bulk student email invite and resources`() = runBlocking {
        val repo = DemoAcademyRepository()
        val teacher = UserProfile(
            uid = "demo_teacher_uid",
            name = "Ustadha Maryam Aziz",
            email = "maryam@bayaan.edu",
            role = UserRole.TEACHER.name
        )
        val created = repo.createMultipleCourses(
            ownerProfile = teacher,
            courses = listOf(
                "Hifz Intensive" to "Daily Juz Amma memorization",
                "Fiqh Workshop" to "Practical Ibadah rulings"
            ),
            studentEmails = listOf("sara@school.edu", "omar@school.edu"),
            dailyProgressEnabled = true
        )
        assertTrue(created.isSuccess)
        val ids = created.getOrThrow()
        assertEquals(2, ids.size)

        val sara = UserProfile(
            uid = "sara_uid_real",
            name = "Sara",
            email = "sara@school.edu",
            role = UserRole.STUDENT.name
        )
        val saraClasses = repo.observeClassroomsForUser(sara).first()
        assertTrue(saraClasses.any { it.id == ids[0] && it.title == "Hifz Intensive" })
        assertTrue(saraClasses.any { it.id == ids[1] && it.title == "Fiqh Workshop" })

        val targetClass = saraClasses.first { it.id == ids[0] }
        val resAdd = repo.addClasswork(
            classroom = targetClass,
            authorProfile = teacher,
            title = "Makharij Chart PDF",
            description = "Articulation points reference chart",
            itemType = ClassworkType.RESOURCE,
            resourceUrl = "https://bayaan.edu/makharij.pdf",
            dueDateLabel = "Library",
            resourceCategory = "PDF Guide"
        )
        assertTrue(resAdd.isSuccess)
        val cw = repo.observeClasswork(targetClass.id, sara.uid, sara.email).first()
        assertTrue(cw.any { it.parsedType == ClassworkType.RESOURCE && it.resourceCategory == "PDF Guide" })
    }
}
