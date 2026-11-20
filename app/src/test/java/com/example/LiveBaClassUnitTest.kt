package com.example

import com.example.data.bacwhw.BaCwHwClient
import com.example.data.model.BucksTxType
import com.example.data.model.ClassworkType
import com.example.data.model.CourseDivision
import com.example.data.model.ProctorStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.repository.DemoAcademyRepository
import com.example.data.repository.DemoAcademyStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveBaClassUnitTest {

    private val repository = DemoAcademyRepository()

    @Test
    fun baCwHwBuildsAndParsesDeepLinksAndBaCodes() {
        val deepLink = BaCwHwClient.buildBaJoinDeepLink("quran_tajweed", "BA-MS-101")
        assertTrue(deepLink.startsWith("livebaclass://join?"))

        val parsedLink = BaCwHwClient.parseBaJoinLink(deepLink)
        assertEquals("quran_tajweed", parsedLink.classIdOrCode)
        assertEquals("BA-MS-101", parsedLink.baCourseCode)

        val parsedWebUrl = BaCwHwClient.parseBaJoinLink("https://liveba.bayaan.academy/?join=es_qaida_quran&baCode=BA-ES-101")
        assertEquals("es_qaida_quran", parsedWebUrl.classIdOrCode)
        assertEquals("BA-ES-101", parsedWebUrl.baCourseCode)

        val parsedDirectCode = BaCwHwClient.parseBaJoinLink("ba-hs-101")
        assertEquals("", parsedDirectCode.classIdOrCode)
        assertEquals("BA-HS-101", parsedDirectCode.baCourseCode)
    }

    @Test
    fun starterCoursesAndCwHwPacksCoverEsMsHsDivisions() {
        assertTrue(BaCwHwClient.starterCoursesFor(CourseDivision.ES).all { it.division == CourseDivision.ES })
        assertTrue(BaCwHwClient.starterCoursesFor(CourseDivision.MS).all { it.division == CourseDivision.MS })
        assertTrue(BaCwHwClient.starterCoursesFor(CourseDivision.HS).all { it.division == CourseDivision.HS })

        val hsPack = BaCwHwClient.cwHwPacksFor(CourseDivision.HS, "HS Tafsir")
        assertEquals(2, hsPack.size)
        assertTrue(hsPack.any { !it.isAssignment } && hsPack.any { it.isAssignment })
    }

    @Test
    fun joinClassroomByBaCodeEnrollsStudentAndBatchCreatesDivisionCourses() {
        runBlocking {
            val newStudent = UserProfile(
                uid = "test_student_ba",
                name = "Hafsa Ali",
                email = "hafsa.test@bayaan.edu",
                role = UserRole.STUDENT.name
            )

            val joinResult = repository.joinClassroomByBaCode(
                profile = newStudent,
                classIdOrCode = "",
                baCourseCode = "BA-HS-101"
            )
            assertTrue(joinResult.isSuccess)
            val joinedClassId = joinResult.getOrThrow()
            assertEquals("hs_tafsir_ulum", joinedClassId)

            val classes = DemoAcademyStore.classrooms.value
            val matched = classes.first { it.id == "hs_tafsir_ulum" }
            assertTrue(newStudent.uid in matched.studentUids)
            assertTrue("hafsa.test@bayaan.edu" in matched.enrolledEmails)

            val teacher = DemoAcademyStore.profiles.value.getValue(DemoAcademyStore.TEACHER_UID)
            val batchRes = repository.createMultipleCourses(
                ownerProfile = teacher,
                courses = listOf(
                    Triple("HS Arabic Rhetoric", "Balagha seminar", CourseDivision.HS),
                    Triple("ES Daily Duas", "Morning & evening adhkar", CourseDivision.ES)
                ),
                studentEmails = listOf("hafsa.test@bayaan.edu"),
                dailyProgressEnabled = true
            )
            assertTrue(batchRes.isSuccess)
            assertEquals(2, batchRes.getOrThrow().size)
        }
    }

    @Test
    fun bayaanBucksAwardsDonationsAndRewardsUpdateLedgerAccurately() {
        runBlocking {
            val classroom = DemoAcademyStore.classrooms.value.first { it.id == "quran_tajweed" }
            val teacher = DemoAcademyStore.profiles.value.getValue(DemoAcademyStore.TEACHER_UID)
            val student = DemoAcademyStore.profiles.value.getValue(DemoAcademyStore.STUDENT_UID)

            val awardRes = repository.awardBayaanBucks(
                classroom = classroom,
                staffProfile = teacher,
                toUid = student.uid,
                toName = student.name,
                toEmail = student.email,
                amount = 20L,
                reason = "Unit test mastery"
            )
            assertTrue(awardRes.isSuccess)

            val selfDonate = repository.donateBayaanBucks(
                classroom = classroom,
                fromProfile = student,
                toUid = student.uid,
                toName = student.name,
                toEmail = student.email,
                amount = 5L,
                reason = "Self test"
            )
            assertTrue(selfDonate.isFailure)

            val peerDonate = repository.donateBayaanBucks(
                classroom = classroom,
                fromProfile = student,
                toUid = "demo_zayd_uid",
                toName = "Zayd Omar",
                toEmail = "zayd@bayaan.edu",
                amount = 10L,
                reason = "Great teamwork"
            )
            assertTrue(peerDonate.isSuccess)

            val redeem = repository.redeemBayaanBucksReward(
                classroom = classroom,
                studentProfile = student,
                rewardTitle = "BA CW/HW Pass",
                cost = 15L
            )
            assertTrue(redeem.isSuccess)

            val txs = repository.observeBucksTransactions(student.uid).first()
            assertTrue(txs.any { it.parsedType == BucksTxType.AWARD && it.reason == "Unit test mastery" })
            assertTrue(txs.any { it.parsedType == BucksTxType.DONATE && it.reason == "Great teamwork" })
            assertTrue(txs.any { it.parsedType == BucksTxType.REDEEM && it.reason.contains("BA CW/HW Pass") })
        }
    }

    @Test
    fun forceStudentCameraAndExtendedModerationControlsWorkAcrossUidAndEmail() {
        runBlocking {
            val classroom = DemoAcademyStore.classrooms.value.first { it.id == "islamic_studies" }
            val student = DemoAcademyStore.profiles.value.getValue(DemoAcademyStore.STUDENT_UID)

            // Force by lowercase email (like Roster pre-enrollment)
            repository.setStudentCameraForced(classroom, student.email.lowercase(), true)
            var updated = DemoAcademyStore.classrooms.value.first { it.id == "islamic_studies" }
            assertTrue(updated.isCameraForcedForStudent(student.uid, student.email))
            assertTrue(updated.isCameraForcedForStudent("unmatched_uid", student.email.uppercase()))

            // Class-wide force camera ON
            repository.setStudentCameraForced(updated, student.email.lowercase(), false)
            repository.toggleForceStudentCameras(updated.id, true)
            updated = DemoAcademyStore.classrooms.value.first { it.id == "islamic_studies" }
            assertTrue(updated.isCameraForcedForStudent(student.uid, ""))

            // Per-student chat timeout & kick moderation
            repository.toggleStudentChatMuted(updated, student.uid, true)
            repository.kickLiveParticipant(updated, student.uid, true)
            updated = DemoAcademyStore.classrooms.value.first { it.id == "islamic_studies" }
            assertTrue(updated.isStudentChatMuted(student.uid))
            assertTrue(student.uid in updated.kickedLiveUids)

            // Restore defaults so demo sandbox remains clean
            repository.toggleForceStudentCameras(updated.id, false)
            repository.toggleStudentChatMuted(updated, student.uid, false)
            repository.kickLiveParticipant(updated, student.uid, false)
        }
    }

    @Test
    fun screenShareProctorAndBaCwHwResourceInsertionWork() {
        runBlocking {
            val classroom = DemoAcademyStore.classrooms.value.first { it.id == "quran_tajweed" }
            val teacher = DemoAcademyStore.profiles.value.getValue(DemoAcademyStore.TEACHER_UID)
            val student = DemoAcademyStore.profiles.value.getValue(DemoAcademyStore.STUDENT_UID)
            val quiz = DemoAcademyStore.assessmentsByClass.value.getValue("quran_tajweed").first()

            val cwRes = repository.addClasswork(
                classroom = classroom,
                authorProfile = teacher,
                title = "BA CW/HW Practice Pack",
                description = "Madd rules guide",
                itemType = ClassworkType.RESOURCE,
                resourceUrl = "https://quran.com/67",
                dueDateLabel = "Today",
                lessonContent = "Review verses 1-10",
                maxPoints = 100L,
                externalSource = "BA_CW_HW",
                resourceCategory = "Tajweed"
            )
            assertTrue(cwRes.isSuccess)
            assertFalse(DemoAcademyStore.classworkByClass.value.getValue("quran_tajweed").isEmpty())

            val procRes = repository.upsertStudentProctorSession(
                classroom = classroom,
                studentProfile = student,
                assessment = quiz,
                status = ProctorStatus.FLAGGED,
                tabSwitchCount = 1L,
                focusLossCount = 1L,
                copyPasteCount = 0L,
                recentEvents = listOf("Stopped required screen share during proctored session"),
                submittedScore = null,
                screenShareProctored = true,
                screenShareViolationCount = 1L
            )
            assertTrue(procRes.isSuccess)
            val session = DemoAcademyStore.proctorByClass.value.getValue("quran_tajweed").first { it.studentUid == student.uid }
            assertEquals(1L, session.screenShareViolationCount)
            assertTrue(session.screenShareProctored)
        }
    }
}
