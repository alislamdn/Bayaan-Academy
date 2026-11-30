package com.example

import com.example.data.bacwhw.BaCwHwClient
import com.example.data.beta.BetaFeatureFlags
import com.example.data.beta.PYTHON_BOT_STARTERS
import com.example.data.beta.PYTHON_SECURITY_QUESTS
import com.example.data.beta.analyzePythonDiscordBotSnippet
import com.example.data.beta.buildDiagnosticBundle
import com.example.data.beta.computeDiscordPermissionsInteger
import com.example.data.beta.computePythonSecurityScore
import com.example.data.beta.simulateDiscordBotCommand
import com.example.data.beta.verifyPythonSecurityQuest
import com.example.data.model.AssessmentQuiz
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.BayaanBucksTx
import com.example.data.model.BucksTxType
import com.example.data.model.Classroom
import com.example.data.model.ClassworkItem
import com.example.data.model.ClassworkSubmission
import com.example.data.model.ClassworkType
import com.example.data.model.CourseDivision
import com.example.data.model.ProctorSession
import com.example.data.model.ProctorStatus
import com.example.data.model.SubmissionStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.repository.DemoAcademyRepository
import com.example.data.repository.DemoAcademyStore
import com.example.data.schedule.AcademyDayKind
import com.example.data.schedule.AcademyScheduleHelper
import com.example.game.BayaanQuestEngine
import com.example.game.FallingToken
import com.example.game.GamePhase
import com.example.game.QuestDifficulty
import com.example.game.QuestSoundEffect
import com.example.game.TokenKind
import com.example.media.LiveChatChannel
import com.example.media.LiveChatFormatting
import com.example.media.TranscriptEntry
import com.example.ui.components.AttendanceRiskLevel
import com.example.ui.components.buildCourseGradebook
import com.example.ui.components.computeAttendanceTrends
import com.example.ui.components.computeStudentDashboardMetrics
import com.example.ui.components.computeStudentEarnedLeaderboard
import com.example.ui.components.computeTargetGoalProgress
import com.example.ui.components.computeWhatIfProjection
import com.example.ui.components.formatGradebookCsv
import com.example.ui.components.formatGradebookSummary
import com.example.ui.components.formatStudentGradeReport
import com.example.ui.components.inferCwHwKind
import com.example.ui.components.isAuthenticatedStudentSession
import com.example.ui.components.isClassLogEntry
import com.example.ui.components.matchesStudentIdentity
import com.example.ui.components.normalizeExternalUri
import com.example.ui.components.parseSubmissionGradeTag
import com.example.ui.components.stripGradeTagPrefix
import com.example.ui.screens.BayaanCampusCatalog
import com.example.ui.screens.CampusCategory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

    @Test
    fun attendanceTrendsGroupsWeeksAndFlagsFrequentlyLateOrAbsentStudents() {
        val now = 1_763_600_000_000L // Fixed reference timestamp for deterministic buckets
        val dayMs = 86_400_000L
        val fmt = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.US)

        fun rec(email: String, name: String, daysAgo: Int, status: AttendanceStatus) = AttendanceRecord(
            id = "${email}_$daysAgo",
            studentEmail = email,
            studentName = name,
            dateLabel = fmt.format(java.util.Date(now - daysAgo * dayMs)),
            status = status.name
        )

        val records = listOf(
            rec("amina@bayaan.edu", "Amina Hassan", 0, AttendanceStatus.PRESENT),
            rec("amina@bayaan.edu", "Amina Hassan", 7, AttendanceStatus.PRESENT),
            rec("amina@bayaan.edu", "Amina Hassan", 14, AttendanceStatus.PRESENT),
            rec("zayd@bayaan.edu", "Zayd Omar", 0, AttendanceStatus.LATE),
            rec("zayd@bayaan.edu", "Zayd Omar", 7, AttendanceStatus.LATE),
            rec("zayd@bayaan.edu", "Zayd Omar", 14, AttendanceStatus.PRESENT),
            rec("bilal@bayaan.edu", "Bilal Siddiqui", 0, AttendanceStatus.ABSENT),
            rec("bilal@bayaan.edu", "Bilal Siddiqui", 7, AttendanceStatus.ABSENT),
            rec("bilal@bayaan.edu", "Bilal Siddiqui", 14, AttendanceStatus.ABSENT)
        )

        val report = computeAttendanceTrends(
            records = records,
            enrolledEmails = listOf("amina@bayaan.edu", "zayd@bayaan.edu", "bilal@bayaan.edu"),
            referenceTimeMs = now,
            weeksWindow = 4
        )

        assertEquals(4, report.weeklyBuckets.size)
        assertEquals(9, report.totalRecords)
        assertEquals(4, report.presentCount)
        assertEquals(2, report.lateCount)
        assertEquals(3, report.absentCount)
        assertEquals(2, report.flaggedCount)

        val bilal = report.studentRisks.first { it.studentEmail == "bilal@bayaan.edu" }
        val zayd = report.studentRisks.first { it.studentEmail == "zayd@bayaan.edu" }
        val amina = report.studentRisks.first { it.studentEmail == "amina@bayaan.edu" }

        assertEquals(AttendanceRiskLevel.HIGH_RISK, bilal.riskLevel)
        assertEquals(AttendanceRiskLevel.WATCH, zayd.riskLevel)
        assertEquals(AttendanceRiskLevel.ON_TRACK, amina.riskLevel)
    }

    @Test
    fun studentDashboardMetricsComputeGradesDeadlinesAndExcludeClassLogs() {
        val logItem = ClassworkItem(
            id = "log_1",
            title = "Surah Al-Mulk Session Log",
            description = "Practice verses 1-5",
            itemType = ClassworkType.RESOURCE.name,
            resourceCategory = "Class Log",
            dueDateLabel = "Today",
            maxPoints = 10L
        )
        val resourcePdf = ClassworkItem(
            id = "res_1",
            title = "Tajweed Chart PDF",
            itemType = ClassworkType.RESOURCE.name,
            resourceCategory = "PDF Guide",
            maxPoints = 100L
        )
        val gradedHw = ClassworkItem(
            id = "cw_1",
            title = "HW: Surah Al-Mulk Oral Check",
            itemType = ClassworkType.ASSIGNMENT.name,
            dueDateLabel = "HW • Yesterday",
            maxPoints = 100L
        )
        val pendingHw = ClassworkItem(
            id = "cw_2",
            title = "Tajweed Practice Assignment",
            itemType = ClassworkType.ASSIGNMENT.name,
            dueDateLabel = "Due Tomorrow",
            maxPoints = 50L
        )
        val pendingLesson = ClassworkItem(
            id = "cw_3",
            title = "Noon Sakinah Interactive Guide",
            itemType = ClassworkType.STUDY_MATERIAL.name,
            dueDateLabel = "CW • Today",
            maxPoints = 100L
        )

        val submissions = listOf(
            ClassworkSubmission(
                id = "sub_1",
                classworkId = "cw_1",
                studentUid = "stu_1",
                status = SubmissionStatus.GRADED.name,
                gradeScore = 90L
            )
        )
        val quizzes = listOf(
            ProctorSession(
                id = "stu_1",
                studentUid = "stu_1",
                submittedScore = 100L
            )
        )

        assertTrue(isClassLogEntry(logItem))
        assertFalse(isClassLogEntry(resourcePdf))
        assertEquals("HW", inferCwHwKind(pendingHw))
        assertEquals("CW", inferCwHwKind(pendingLesson))

        val metrics = computeStudentDashboardMetrics(
            studentUid = "stu_1",
            classworkItems = listOf(logItem, resourcePdf, gradedHw, pendingHw, pendingLesson),
            submissions = submissions,
            proctorSessions = quizzes
        )

        assertEquals(95, metrics.overallGradePct)
        assertEquals("A", metrics.letterGrade)
        assertEquals(2, metrics.gradedCount)
        assertEquals(1, metrics.completedCount)
        assertEquals(3, metrics.totalLearningCount)
        assertEquals(2, metrics.upcomingDeadlines.size)
        assertEquals("cw_2", metrics.upcomingDeadlines.first().classworkId)
        assertEquals(1, metrics.classLogCount)
        assertEquals("Surah Al-Mulk Session Log", metrics.latestClassLogTitle)
        assertEquals(1, metrics.recentAssignmentGrades.size)
        assertEquals(90, metrics.recentAssignmentGrades.first().percentage)

        // Verify 6+ graded assignments returns only the last 5 chronologically
        val manyItems = (1..6).map { idx ->
            ClassworkItem(
                id = "a_$idx",
                title = "Assignment $idx",
                itemType = ClassworkType.ASSIGNMENT.name,
                maxPoints = 100L
            )
        }
        val manySubs = (1..6).map { idx ->
            ClassworkSubmission(
                id = "s_$idx",
                classworkId = "a_$idx",
                studentUid = "stu_1",
                status = SubmissionStatus.GRADED.name,
                gradeScore = (70 + idx * 4).toLong(),
                updatedAt = com.google.firebase.Timestamp(1000L * idx, 0)
            )
        }
        val cappedMetrics = computeStudentDashboardMetrics(
            studentUid = "stu_1",
            classworkItems = manyItems,
            submissions = manySubs
        )
        assertEquals(5, cappedMetrics.recentAssignmentGrades.size)
        assertEquals(listOf("a_2", "a_3", "a_4", "a_5", "a_6"), cappedMetrics.recentAssignmentGrades.map { it.classworkId })
        assertEquals(listOf(78, 82, 86, 90, 94), cappedMetrics.recentAssignmentGrades.map { it.percentage })

        // Verify target goal progress calculation
        val goalBehind = computeTargetGoalProgress(
            recentAssignmentGrades = cappedMetrics.recentAssignmentGrades,
            overallGradePct = cappedMetrics.overallGradePct,
            targetGradePct = 90
        )!!
        assertEquals(90, goalBehind.targetGradePct)
        assertEquals(86, goalBehind.currentAvgPct)
        assertEquals(-4, goalBehind.deltaFromTarget)
        assertEquals(2, goalBehind.assignmentsMetCount)
        assertEquals(5, goalBehind.totalRecentCount)

        val goalMet = computeTargetGoalProgress(
            recentAssignmentGrades = cappedMetrics.recentAssignmentGrades,
            overallGradePct = cappedMetrics.overallGradePct,
            targetGradePct = 85
        )!!
        assertEquals(1, goalMet.deltaFromTarget)
        assertEquals(1.0f, goalMet.progressFraction)
        assertEquals(3, goalMet.assignmentsMetCount)
    }

    @Test
    fun bayaanQuestEngineClampsDtScoresCombosAndTriggersHazardHitstop() {
        val initial = BayaanQuestEngine.startNewGame(
            difficulty = QuestDifficulty.ES_EXPLORER,
            bestScore = 0,
            isMuted = false
        ).copy(
            playerX = 0.5f,
            tokens = listOf(
                FallingToken(
                    id = 1,
                    label = "ش (Sheen)",
                    kind = TokenKind.TARGET_ANSWER,
                    x = 0.5f,
                    y = 0.86f
                )
            )
        )

        val (afterCatch, catchFeedback) = BayaanQuestEngine.stepSimulation(
            state = initial,
            rawDtSec = 0.5f, // huge spike should clamp to 0.05s
            targetPlayerX = 0.5f,
            keyboardDeltaX = 0f,
            random = kotlin.random.Random(1)
        )
        assertTrue(catchFeedback.caughtCorrect)
        assertEquals(QuestSoundEffect.CATCH_GOOD, catchFeedback.soundEffect)
        assertEquals(100, afterCatch.score)
        assertEquals(1, afterCatch.streak)
        assertTrue(afterCatch.particles.any { it.active })

        val hazardState = afterCatch.copy(
            tokens = listOf(
                FallingToken(
                    id = 2,
                    label = "ق (Qaf)",
                    kind = TokenKind.DISTRACTOR_OR_HAZARD,
                    x = 0.5f,
                    y = 0.865f
                )
            )
        )
        val (afterHazard, hazardFeedback) = BayaanQuestEngine.stepSimulation(
            state = hazardState,
            rawDtSec = 0.016f,
            targetPlayerX = 0.5f,
            keyboardDeltaX = 0f,
            random = kotlin.random.Random(2)
        )
        assertTrue(hazardFeedback.hitHazard)
        assertEquals(QuestSoundEffect.HAZARD_HIT, hazardFeedback.soundEffect)
        assertEquals(initial.lives - 1, afterHazard.lives)
        assertEquals(0, afterHazard.streak)
        assertTrue(afterHazard.hitstopSec > 0f)
        assertTrue(afterHazard.shakeIntensity > 0f)
    }

    @Test
    fun bayaanCampusCatalogFiltersCategoriesAndValidatesMapsApiKey() {
        assertFalse(BayaanCampusCatalog.isMapsApiKeyConfigured(""))
        assertFalse(BayaanCampusCatalog.isMapsApiKeyConfigured("MY_MAPS_API_KEY"))
        assertTrue(BayaanCampusCatalog.isMapsApiKeyConfigured("AIzaFakeTestKey123"))

        val all = BayaanCampusCatalog.filterBy(CampusCategory.ALL)
        val libs = BayaanCampusCatalog.filterBy(CampusCategory.LIBRARIES)
        assertEquals(BayaanCampusCatalog.locations.size, all.size)
        assertTrue(libs.isNotEmpty() && libs.all { it.category == CampusCategory.LIBRARIES })
    }

    @Test
    fun academyScheduleMarksMonToThuAsLiveAndFridayAsJumuahNoClass() {
        val monThu = listOf(
            java.util.Calendar.MONDAY,
            java.util.Calendar.TUESDAY,
            java.util.Calendar.WEDNESDAY,
            java.util.Calendar.THURSDAY
        )
        monThu.forEach { dow ->
            val st = AcademyScheduleHelper.evaluateForDayOfWeek(dow)
            assertTrue(st.isLiveClassDay)
            assertFalse(st.isFridayNoClass)
            assertEquals(AcademyDayKind.LIVE_SCHOOL_DAY, st.dayKind)
        }

        val friday = AcademyScheduleHelper.evaluateForDayOfWeek(java.util.Calendar.FRIDAY)
        assertFalse(friday.isLiveClassDay)
        assertTrue(friday.isFridayNoClass)
        assertEquals(AcademyDayKind.JUMUAH_OFF_DAY, friday.dayKind)
        assertEquals("Monday", friday.nextLiveClassDay)
        assertTrue(friday.bannerTitle.contains("No Live Class", ignoreCase = true))

        val saturday = AcademyScheduleHelper.evaluateForDayOfWeek(java.util.Calendar.SATURDAY)
        assertFalse(saturday.isLiveClassDay)
        assertFalse(saturday.isFridayNoClass)
        assertEquals(AcademyDayKind.WEEKEND_OFF_DAY, saturday.dayKind)
        assertEquals("Monday", saturday.nextLiveClassDay)
    }

    @Test
    fun liveChatFormattingHandlesDiscordChannelsQuoteRepliesAndTranscripts() {
        val encodedQuote = LiveChatFormatting.encode(
            channel = LiveChatChannel.HOMEWORK_HELP,
            body = "Review page 4 for Madd rules",
            replyToSender = "Ustadh Ahmad",
            replyToSnippet = "Remember Madd Muttasil is 4-5 counts"
        )
        val decodedQuote = LiveChatFormatting.decode(encodedQuote)
        assertEquals(LiveChatChannel.HOMEWORK_HELP, decodedQuote.channel)
        assertTrue(decodedQuote.replyHeader?.contains("Ustadh Ahmad") == true)
        assertEquals("Review page 4 for Madd rules", decodedQuote.body)
        assertFalse(decodedQuote.isTranscript)

        val encodedTranscript = LiveChatFormatting.encode(
            channel = LiveChatChannel.VOICE_TRANSCRIPTS,
            body = "[Live Transcript] Amina: Surah Al-Mulk verses 1-5"
        )
        val decodedTranscript = LiveChatFormatting.decode(encodedTranscript)
        assertEquals(LiveChatChannel.VOICE_TRANSCRIPTS, decodedTranscript.channel)
        assertTrue(decodedTranscript.isTranscript)
        assertNull(decodedTranscript.replyHeader)

        val legacy = LiveChatFormatting.decode("Assalamu alaikum class!")
        assertEquals(LiveChatChannel.GENERAL, legacy.channel)
        assertEquals("Assalamu alaikum class!", legacy.body)

        val doc = LiveChatFormatting.formatTranscriptDocument(
            classroomTitle = "Quran Tajweed",
            entries = listOf(
                TranscriptEntry("t1", "Ustadh Ahmad", "Teacher", "Begin with Bismillah", 1_763_600_000_000L),
                TranscriptEntry("t2", "Amina Hassan", "Student", "Reciting verses 1-3", 1_763_600_010_000L)
            )
        )
        assertTrue(doc.contains("Quran Tajweed"))
        assertTrue(doc.contains("Ustadh Ahmad (Teacher): Begin with Bismillah"))
        assertTrue(doc.contains("Amina Hassan (Student): Reciting verses 1-3"))
    }

    @Test
    fun unifiedGradebookMatchesByUidOrCaseInsensitiveEmailAndCombinesQuizzes() {
        assertTrue(matchesStudentIdentity("other_uid", "Amina@Bayaan.EDU", "stu_uid", "amina@bayaan.edu"))
        assertFalse(matchesStudentIdentity("other_uid", "zayd@bayaan.edu", "stu_uid", "amina@bayaan.edu"))

        val classroom = Classroom(
            id = "c1",
            title = "Tajweed 101",
            enrolledEmails = listOf("amina@bayaan.edu", "zayd@bayaan.edu"),
            studentUids = listOf("uid_amina", "uid_zayd")
        )
        val cw1 = ClassworkItem(
            id = "hw1",
            title = "HW: Madd Worksheet",
            itemType = ClassworkType.ASSIGNMENT.name,
            dueDateLabel = "HW • Tomorrow",
            maxPoints = 50L
        )
        val log = ClassworkItem(
            id = "log1",
            title = "Session Log",
            itemType = ClassworkType.RESOURCE.name,
            resourceCategory = "Class Log"
        )
        val quiz = AssessmentQuiz(id = "q1", title = "Midterm Tajweed Quiz")

        val subs = listOf(
            ClassworkSubmission(
                id = "s1",
                classworkId = "hw1",
                studentUid = "legacy_uid",
                studentName = "Amina Hassan",
                studentEmail = "AMINA@BAYAAN.EDU",
                status = SubmissionStatus.GRADED.name,
                gradeScore = 45L
            )
        )
        val sessions = listOf(
            ProctorSession(
                id = "ps1",
                assessmentId = "q1",
                assessmentTitle = "Midterm Tajweed Quiz",
                studentUid = "uid_amina",
                studentName = "Amina Hassan",
                studentEmail = "amina@bayaan.edu",
                submittedScore = 90L
            )
        )

        val gb = buildCourseGradebook(
            classroom = classroom,
            classworkItems = listOf(cw1, log),
            submissions = subs,
            assessments = listOf(quiz),
            proctorSessions = sessions
        )
        assertEquals(2, gb.columns.size)
        assertEquals(2, gb.rows.size)

        val aminaRow = gb.rows.first { it.email == "amina@bayaan.edu" }
        assertEquals(135L, aminaRow.earnedPoints)
        assertEquals(150L, aminaRow.possiblePoints)
        assertEquals(90, aminaRow.overallPct)
        assertEquals("A-", aminaRow.letterGrade)
        assertEquals(0, aminaRow.missingCount)

        val zaydRow = gb.rows.first { it.email == "zayd@bayaan.edu" }
        assertEquals(2, zaydRow.missingCount)
        assertNull(zaydRow.overallPct)

        val summary = formatGradebookSummary(classroom.title, gb)
        assertTrue(summary.contains("Tajweed 101"))
        assertTrue(summary.contains("90% (A-)"))

        val emailMetrics = computeStudentDashboardMetrics(
            studentUid = "new_uid",
            studentEmail = "amina@bayaan.edu",
            classworkItems = listOf(cw1, log),
            submissions = subs,
            proctorSessions = sessions
        )
        assertEquals(90, emailMetrics.overallGradePct)
        assertEquals(2, emailMetrics.gradedCount)
    }

    @Test
    fun studentDashboardLeaderboard_ranksByTotalEarnedAndRequiresAuthenticatedStudent() {
        val authStudent = UserProfile(
            uid = "uid_amina",
            name = "Amina Hassan",
            email = "amina@bayaan.edu",
            role = UserRole.STUDENT.name
        )
        val teacher = authStudent.copy(uid = "uid_teacher", role = UserRole.TEACHER.name)
        val parent = authStudent.copy(uid = "uid_parent", role = UserRole.PARENT.name)
        val admin = authStudent.copy(uid = "uid_admin", role = UserRole.ADMIN.name)

        // Strict visibility gate: only authenticated non-demo STUDENT role passes
        assertTrue(isAuthenticatedStudentSession(authStudent, isAuthenticatedSession = true, isDemoMode = false))
        assertFalse(isAuthenticatedStudentSession(authStudent, isAuthenticatedSession = false, isDemoMode = false))
        assertFalse(isAuthenticatedStudentSession(authStudent, isAuthenticatedSession = true, isDemoMode = true))
        assertFalse(isAuthenticatedStudentSession(null, isAuthenticatedSession = true, isDemoMode = false))
        assertFalse(isAuthenticatedStudentSession(teacher, isAuthenticatedSession = true, isDemoMode = false))
        assertFalse(isAuthenticatedStudentSession(parent, isAuthenticatedSession = true, isDemoMode = false))
        assertFalse(isAuthenticatedStudentSession(admin, isAuthenticatedSession = true, isDemoMode = false))

        val classroom = Classroom(
            id = "c1",
            title = "Tajweed 101",
            ownerId = "uid_teacher",
            staffUids = listOf("uid_teacher"),
            enrolledEmails = listOf("amina@bayaan.edu", "zayd@bayaan.edu", "fatima@bayaan.edu")
        )
        val txs = listOf(
            // Amina earned 60 + 20 = 80 total, even after redeeming 50 BB in store
            BayaanBucksTx(
                id = "t1",
                txType = BucksTxType.AWARD.name,
                amount = 60L,
                toUid = "uid_amina",
                toName = "Amina Hassan",
                toEmail = "amina@bayaan.edu"
            ),
            BayaanBucksTx(
                id = "t2",
                txType = BucksTxType.DONATE.name,
                amount = 20L,
                fromUid = "uid_zayd",
                fromName = "Zayd Ali",
                fromEmail = "zayd@bayaan.edu",
                toUid = "uid_amina",
                toName = "Amina Hassan",
                toEmail = "amina@bayaan.edu"
            ),
            BayaanBucksTx(
                id = "t3",
                txType = BucksTxType.REDEEM.name,
                amount = 50L,
                fromUid = "uid_amina",
                fromName = "Amina Hassan",
                fromEmail = "amina@bayaan.edu",
                toUid = "bayaan_shop",
                toName = "Bayaan Rewards Shop"
            ),
            // Zayd earned 95 total
            BayaanBucksTx(
                id = "t4",
                txType = BucksTxType.AWARD.name,
                amount = 95L,
                toUid = "uid_zayd",
                toName = "Zayd Ali",
                toEmail = "zayd@bayaan.edu"
            ),
            // Fatima earned 40 total
            BayaanBucksTx(
                id = "t5",
                txType = BucksTxType.AWARD.name,
                amount = 40L,
                toUid = "uid_fatima",
                toName = "Fatima Noor",
                toEmail = "fatima@bayaan.edu"
            )
        )

        val summary = computeStudentEarnedLeaderboard(
            transactions = txs,
            classrooms = listOf(classroom),
            currentProfile = authStudent,
            maxEntries = 5
        )
        assertEquals(3, summary.entries.size)
        assertEquals("zayd@bayaan.edu", summary.entries[0].email)
        assertEquals(95L, summary.entries[0].totalEarned)
        assertEquals(1, summary.entries[0].rank)

        assertEquals("amina@bayaan.edu", summary.entries[1].email)
        assertEquals(80L, summary.entries[1].totalEarned)
        assertEquals(2, summary.entries[1].rank)
        assertTrue(summary.entries[1].isCurrentUser)

        assertEquals("fatima@bayaan.edu", summary.entries[2].email)
        assertEquals(40L, summary.entries[2].totalEarned)
        assertEquals(3, summary.entries[2].rank)
        assertEquals(215L, summary.totalCohortEarned)
    }

    @Test
    fun ownerRankEmailsGrantStaffControlEvenWithStudentRole() {
        val dawudSchoolOwner = UserProfile(
            uid = "owner_ba_1",
            name = "Dawud Ehtasham",
            email = "Dawud.Ehtasham@student.bayaanacademy.com",
            role = UserRole.STUDENT.name
        )
        val dawudPersonalOwner = UserProfile(
            uid = "owner_ba_2",
            name = "Dawud Owner",
            email = "dawude627@gmail.com",
            role = UserRole.STUDENT.name
        )
        val regularStudent = UserProfile(
            uid = "regular_student_1",
            name = "Regular Student",
            email = "student@bayaan.edu",
            role = UserRole.STUDENT.name
        )

        assertTrue(dawudSchoolOwner.isAcademyOwner())
        assertTrue(dawudSchoolOwner.hasStaffControl)
        assertTrue(dawudPersonalOwner.isAcademyOwner())
        assertTrue(dawudPersonalOwner.hasStaffControl)
        assertFalse(regularStudent.isAcademyOwner())
        assertFalse(regularStudent.hasStaffControl)
    }

    @Test
    fun tahfeezDivisionProvidesStarterCoursesAndCwHwPacks() {
        val starters = BaCwHwClient.starterCoursesFor(CourseDivision.TAHFEEZ)
        assertTrue(starters.isNotEmpty())
        assertTrue(starters.all { it.division == CourseDivision.TAHFEEZ })

        val tahfeezPack = BaCwHwClient.cwHwPacksFor(CourseDivision.TAHFEEZ, "Tahfeez Circle")
        assertEquals(2, tahfeezPack.size)
        assertTrue(tahfeezPack.any { !it.isAssignment } && tahfeezPack.any { it.isAssignment })
    }

    @Test
    fun rosterRoleUpdatePromotesAndDemotesClassAssistantAndCoTeacher() {
        runBlocking {
            val classroom = DemoAcademyStore.classrooms.value.first { it.id == "quran_tajweed" }
            val student = DemoAcademyStore.profiles.value.getValue(DemoAcademyStore.STUDENT_UID)

            val promoteAssistant = repository.updateStudentClassRole(
                classroom = classroom,
                studentEmail = student.email,
                newRole = UserRole.CLASS_ASSISTANT,
                studentUid = student.uid
            )
            assertTrue(promoteAssistant.isSuccess)
            var updated = DemoAcademyStore.classrooms.value.first { it.id == "quran_tajweed" }
            assertTrue(updated.isClassAssistantEmail(student.email))
            assertFalse(student.uid in updated.staffUids)

            val promoteCoTeacher = repository.updateStudentClassRole(
                classroom = updated,
                studentEmail = student.email,
                newRole = UserRole.TEACHER,
                studentUid = student.uid
            )
            assertTrue(promoteCoTeacher.isSuccess)
            updated = DemoAcademyStore.classrooms.value.first { it.id == "quran_tajweed" }
            assertFalse(updated.isClassAssistantEmail(student.email))
            assertTrue(student.uid in updated.staffUids)

            val demoteStudent = repository.updateStudentClassRole(
                classroom = updated,
                studentEmail = student.email,
                newRole = UserRole.STUDENT,
                studentUid = student.uid
            )
            assertTrue(demoteStudent.isSuccess)
            updated = DemoAcademyStore.classrooms.value.first { it.id == "quran_tajweed" }
            assertFalse(updated.isClassAssistantEmail(student.email))
            assertFalse(student.uid in updated.staffUids)
        }
    }

    @Test
    fun normalizeExternalUriAddsHttpsAndBlocksUnsafeSchemes() {
        assertEquals("https://bayaanacademy.com", normalizeExternalUri("bayaanacademy.com"))
        assertEquals("https://portal.bayaanacademy.com/help", normalizeExternalUri("  https://portal.bayaanacademy.com/help  "))
        assertEquals("mailto:support@bayaanacademy.com", normalizeExternalUri("mailto:support@bayaanacademy.com"))
        assertEquals("", normalizeExternalUri("javascript:alert(1)"))
        assertEquals("", normalizeExternalUri("   "))
    }

    @Test
    fun pythonDiscordLabDetectsSecurityMistakesAndEvaluatesSafeCommands() {
        val secureStarter = PYTHON_BOT_STARTERS.first { it.id == "secure_env" }
        val secureIssues = analyzePythonDiscordBotSnippet(secureStarter.code)
        assertTrue(secureIssues.isEmpty())
        assertEquals(100, computePythonSecurityScore(secureIssues))

        val challengeStarter = PYTHON_BOT_STARTERS.first { it.id == "audit_broken" }
        val challengeIssues = analyzePythonDiscordBotSnippet(challengeStarter.code)
        assertTrue(challengeIssues.any { it.title.contains("Hardcoded Discord Bot Token") })
        assertTrue(challengeIssues.any { it.title.contains("eval()") })
        assertTrue(challengeIssues.any { it.title.contains("Intents.all()") })
        assertTrue(computePythonSecurityScore(challengeIssues) < 50)

        val missingColon = analyzePythonDiscordBotSnippet("async def ping(ctx)\n    await ctx.send('hi')")
        assertTrue(missingColon.any { it.title.contains("Missing Colon on Line 1") })

        val pingOut = simulateDiscordBotCommand("!ping", secureStarter.code, userName = "Amina", userRole = "STUDENT")
        assertTrue(pingOut.contains("Pong"))

        val safeCalc = simulateDiscordBotCommand("!calc (2 + 3) * 4", secureStarter.code)
        assertTrue(safeCalc.contains("20.0"))

        val blockedCalc = simulateDiscordBotCommand("!calc __import__('os').system('ls')", secureStarter.code)
        assertTrue(blockedCalc.contains("Blocked Input"))

        val diag = buildDiagnosticBundle(
            userName = "Amina",
            userRole = "STUDENT",
            division = "MS",
            classroomsCount = 4,
            flags = BetaFeatureFlags(compactUiEnabled = true, focusPomodoroEnabled = true)
        )
        assertTrue(diag.contains("Live BA class"))
        assertTrue(diag.contains("compactUi"))
        assertTrue(diag.contains("focusPomodoro"))
    }

    @Test
    fun gradebookParsesTagsComputesDistributionAndExportsReports() {
        val classroom = Classroom(
            id = "gradebook_test_cls",
            title = "Tajweed Mastery",
            enrolledEmails = listOf("amina@bayaan.edu", "zayd@bayaan.edu", "fatima@bayaan.edu"),
            studentUids = listOf("u_amina", "u_zayd", "u_fatima")
        )
        val hw1 = ClassworkItem(
            id = "cw_1",
            title = "Makharij Drill",
            itemType = ClassworkType.ASSIGNMENT.name,
            maxPoints = 100L
        )
        val hw2 = ClassworkItem(
            id = "cw_2",
            title = "Madd Practice",
            itemType = ClassworkType.ASSIGNMENT.name,
            maxPoints = 50L
        )
        val subs = listOf(
            ClassworkSubmission(
                id = "s_amina_1",
                classworkId = "cw_1",
                studentUid = "u_amina",
                studentName = "Amina",
                studentEmail = "amina@bayaan.edu",
                status = SubmissionStatus.GRADED.name,
                gradeScore = 95L,
                teacherFeedback = "Excellent clarity!"
            ),
            ClassworkSubmission(
                id = "s_amina_2",
                classworkId = "cw_2",
                studentUid = "u_amina",
                studentName = "Amina",
                studentEmail = "amina@bayaan.edu",
                status = SubmissionStatus.GRADED.name,
                gradeScore = null,
                teacherFeedback = "[EXCUSED] Travel exemption"
            ),
            ClassworkSubmission(
                id = "s_zayd_1",
                classworkId = "cw_1",
                studentUid = "u_zayd",
                studentName = "Zayd",
                studentEmail = "zayd@bayaan.edu",
                status = SubmissionStatus.GRADED.name,
                gradeScore = 76L,
                teacherFeedback = "[LATE] Submitted after review"
            ),
            ClassworkSubmission(
                id = "s_zayd_2",
                classworkId = "cw_2",
                studentUid = "u_zayd",
                studentName = "Zayd",
                studentEmail = "zayd@bayaan.edu",
                status = SubmissionStatus.SUBMITTED.name,
                gradeScore = null,
                teacherFeedback = ""
            ),
            ClassworkSubmission(
                id = "s_fatima_1",
                classworkId = "cw_1",
                studentUid = "u_fatima",
                studentName = "Fatima",
                studentEmail = "fatima@bayaan.edu",
                status = SubmissionStatus.GRADED.name,
                gradeScore = 0L,
                teacherFeedback = "[MISSING] Please turn in soon"
            )
        )

        assertEquals("EXCUSED", parseSubmissionGradeTag(subs[1]))
        assertEquals("Travel exemption", stripGradeTagPrefix(subs[1].teacherFeedback))
        assertEquals("LATE", parseSubmissionGradeTag(subs[2]))
        assertEquals("MISSING", parseSubmissionGradeTag(subs[4]))

        val gb = buildCourseGradebook(
            classroom = classroom,
            classworkItems = listOf(hw1, hw2),
            submissions = subs,
            assessments = emptyList(),
            proctorSessions = emptyList()
        )
        assertEquals(3, gb.rows.size)
        assertEquals(1, gb.pendingReviewCount)
        assertEquals(1, gb.honorRollCount)
        assertEquals(1, gb.needsSupportCount)
        assertEquals(1, gb.gradeDistribution["A"])
        assertEquals(1, gb.gradeDistribution["C"])
        assertEquals(1, gb.gradeDistribution["F"])

        val aminaRow = gb.rows.first { it.uid == "u_amina" }
        assertEquals(95, aminaRow.overallPct)
        assertEquals(1, aminaRow.excusedCount)
        assertEquals("EXCUSED", aminaRow.cells["cw_2"]?.status)

        val zaydRow = gb.rows.first { it.uid == "u_zayd" }
        assertEquals(1, zaydRow.lateCount)
        assertEquals(1, zaydRow.pendingReviewCount)
        assertEquals("LATE", zaydRow.cells["cw_1"]?.status)

        val report = formatStudentGradeReport("Tajweed Mastery", aminaRow, gb.columns)
        assertTrue(report.contains("Bayaan Academy — Student Grade Report"))
        assertTrue(report.contains("EXCUSED"))
        assertTrue(report.contains("Travel exemption"))

        val csv = formatGradebookCsv("Tajweed Mastery", gb)
        assertTrue(csv.contains("Student Name"))
        assertTrue(csv.contains("Amina"))
        assertTrue(csv.contains("76/100 [LATE]"))
    }

    @Test
    fun demoRepositoryUpsertStudentAssignmentGradeCreatesAndUpdatesRecords() {
        runBlocking {
            val classroom = DemoAcademyStore.classrooms.value.first { it.id == "quran_tajweed" }
            val classwork = DemoAcademyStore.classworkByClass.value[classroom.id].orEmpty()
                .first { it.parsedType == ClassworkType.ASSIGNMENT }

            val createMissing = repository.upsertStudentAssignmentGrade(
                classroom = classroom,
                item = classwork,
                studentUid = "new_unsubmitted_uid",
                studentName = "Bilal Test",
                studentEmail = "bilal.test@bayaan.edu",
                gradeScore = 0L,
                gradeTag = "MISSING",
                teacherFeedback = "No recitation turned in"
            )
            assertTrue(createMissing.isSuccess)

            var subs = DemoAcademyStore.submissionsByClass.value[classroom.id].orEmpty()
            var bilalSub = subs.first { it.classworkId == classwork.id && it.studentUid == "new_unsubmitted_uid" }
            assertEquals(SubmissionStatus.GRADED.name, bilalSub.status)
            assertEquals(0L, bilalSub.gradeScore)
            assertEquals("MISSING", parseSubmissionGradeTag(bilalSub))

            val updateExcused = repository.upsertStudentAssignmentGrade(
                classroom = classroom,
                item = classwork,
                studentUid = "new_unsubmitted_uid",
                studentName = "Bilal Test",
                studentEmail = "bilal.test@bayaan.edu",
                gradeScore = 50L,
                gradeTag = "EXCUSED",
                teacherFeedback = "[MISSING] Excused due to illness"
            )
            assertTrue(updateExcused.isSuccess)

            subs = DemoAcademyStore.submissionsByClass.value[classroom.id].orEmpty()
            bilalSub = subs.first { it.classworkId == classwork.id && it.studentUid == "new_unsubmitted_uid" }
            assertNull(bilalSub.gradeScore)
            assertEquals("EXCUSED", parseSubmissionGradeTag(bilalSub))
            assertEquals("Excused due to illness", stripGradeTagPrefix(bilalSub.teacherFeedback))
        }
    }

    @Test
    fun whatIfGradeProjectionComputesHypotheticalScoreDeltaAndGoalAdvisor() {
        val classroom = Classroom(
            id = "whatif_cls",
            title = "Tajweed & Coding",
            enrolledEmails = listOf("amina@bayaan.edu"),
            studentUids = listOf("u_amina")
        )
        val cw1 = ClassworkItem(
            id = "cw_1",
            title = "Makharij Check",
            itemType = ClassworkType.ASSIGNMENT.name,
            maxPoints = 100L
        )
        val cw2 = ClassworkItem(
            id = "cw_2",
            title = "Discord Bot Quiz",
            itemType = ClassworkType.ASSIGNMENT.name,
            maxPoints = 100L
        )
        val subs = listOf(
            ClassworkSubmission(
                id = "s_1",
                classworkId = "cw_1",
                studentUid = "u_amina",
                studentName = "Amina",
                studentEmail = "amina@bayaan.edu",
                status = SubmissionStatus.GRADED.name,
                gradeScore = 80L
            )
        )
        val gb = buildCourseGradebook(
            classroom = classroom,
            classworkItems = listOf(cw1, cw2),
            submissions = subs,
            assessments = emptyList(),
            proctorSessions = emptyList()
        )
        val row = gb.rows.first()
        assertEquals(80, row.overallPct)

        // Without hypothetical score on cw_2, target 90% requires 100% on remaining 100 pts
        val baselineProj = computeWhatIfProjection(
            row = row,
            columns = gb.columns,
            hypotheticalScores = emptyMap(),
            targetPct = 90
        )
        assertEquals(80, baselineProj.projectedPct)
        assertEquals(100L, baselineProj.remainingPossiblePoints)
        assertEquals(100, baselineProj.neededRemainingAvgPct)

        // Simulating 100/100 on cw_2 lifts overall grade from 80% to 90% (+10%)
        val simulatedProj = computeWhatIfProjection(
            row = row,
            columns = gb.columns,
            hypotheticalScores = mapOf("cw_2" to 100L),
            targetPct = 90
        )
        assertEquals(90, simulatedProj.projectedPct)
        assertEquals("A-", simulatedProj.projectedLetter)
        assertEquals(10, simulatedProj.deltaPct)
        assertEquals(0L, simulatedProj.remainingPossiblePoints)
        assertNull(simulatedProj.neededRemainingAvgPct)
    }

    @Test
    fun pythonSecurityQuestsPermissionsAndExpandedBotCommandsWork() {
        val defaultFlags = BetaFeatureFlags()
        assertTrue(defaultFlags.dailyStudyTipEnabled)
        assertFalse(defaultFlags.zenFocusModeEnabled)

        val questEnv = PYTHON_SECURITY_QUESTS.first { it.id == "quest_env" }
        val brokenCheck = verifyPythonSecurityQuest(questEnv.id, questEnv.starterCode)
        assertFalse(brokenCheck.passed)
        assertTrue(brokenCheck.failedChecks.any { it.contains("TOKEN", ignoreCase = true) })

        val fixedEnvCode = """
            import os
            from dotenv import load_dotenv
            import discord
            from discord.ext import commands

            load_dotenv()
            TOKEN = os.getenv("DISCORD_TOKEN")
            bot = commands.Bot(command_prefix="!", intents=discord.Intents.default())
            if TOKEN:
                bot.run(TOKEN)
        """.trimIndent()
        val fixedCheck = verifyPythonSecurityQuest(questEnv.id, fixedEnvCode)
        assertTrue(fixedCheck.passed)
        assertTrue(fixedCheck.failedChecks.isEmpty())

        val (safeMask, safeRisk) = computeDiscordPermissionsInteger(setOf("send_messages", "read_history"))
        assertEquals(2048L or 65536L, safeMask)
        assertFalse(safeRisk)

        val (adminMask, adminRisk) = computeDiscordPermissionsInteger(setOf("send_messages", "administrator"))
        assertEquals(2048L or 8L, adminMask)
        assertTrue(adminRisk)

        assertTrue(simulateDiscordBotCommand("!check_env", fixedEnvCode).contains("PASSED"))
        assertTrue(simulateDiscordBotCommand("!intents", fixedEnvCode).contains("Least-privilege"))
        assertTrue(simulateDiscordBotCommand("!gitignore", fixedEnvCode).contains(".gitignore"))
    }
}

