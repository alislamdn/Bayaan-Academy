package com.example.data.bacwhw

import com.example.data.model.CourseDivision
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

data class ParsedBaJoinLink(
    val classIdOrCode: String = "",
    val baCourseCode: String = ""
)

data class BaStarterCourseTemplate(
    val title: String,
    val description: String,
    val division: CourseDivision,
    val baCourseCode: String
)

data class BaCwHwItemTemplate(
    val title: String,
    val description: String,
    val lessonContent: String,
    val isAssignment: Boolean,
    val dueDateLabel: String,
    val maxPoints: Long
)

object BaCwHwClient {
    private fun urlEncode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    private fun urlDecode(value: String): String =
        runCatching { URLDecoder.decode(value, StandardCharsets.UTF_8.name()) }.getOrDefault(value)

    fun buildBaJoinDeepLink(
        classId: String,
        baCourseCode: String = ""
    ): String {
        val base = "livebaclass://join?classId=${urlEncode(classId.trim())}"
        return if (baCourseCode.isNotBlank()) {
            "$base&baCode=${urlEncode(baCourseCode.trim())}"
        } else {
            base
        }
    }

    fun generateCourseCode(division: CourseDivision, title: String): String {
        val divCode = if (division == CourseDivision.ALL) "BA" else division.code
        val prefix = title
            .uppercase()
            .replace(Regex("[^A-Z0-9]+"), "")
            .take(4)
            .ifBlank { "CLS" }
        val suffix = ((title.hashCode() and 0x7FFFFFFF) % 900 + 100)
        return "BA-$divCode-$prefix-$suffix"
    }

    fun parseBaJoinLink(rawInput: String): ParsedBaJoinLink {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return ParsedBaJoinLink()

        val queryIdx = trimmed.indexOf('?')
        val fragIdx = trimmed.indexOf('#')
        val queryString = when {
            queryIdx >= 0 -> trimmed.substring(queryIdx + 1).substringBefore('#')
            fragIdx >= 0 -> trimmed.substring(fragIdx + 1).trimStart('?', '/')
            else -> ""
        }

        if (queryString.contains("=")) {
            val params = queryString
                .split('&')
                .mapNotNull { pair ->
                    val eq = pair.indexOf('=')
                    if (eq <= 0) null
                    else urlDecode(pair.substring(0, eq)).trim() to urlDecode(pair.substring(eq + 1)).trim()
                }
                .toMap()

            val classParam = (
                params["classId"]
                    ?: params["join"]
                    ?: params["code"]
                    ?: ""
                ).trim()

            val baCodeParam = (
                params["baCode"]
                    ?: params["courseCode"]
                    ?: params["ba"]
                    ?: ""
                ).trim()

            if (classParam.isNotBlank() || baCodeParam.isNotBlank()) {
                return ParsedBaJoinLink(
                    classIdOrCode = classParam,
                    baCourseCode = baCodeParam
                )
            }
        }

        // Recognize BA-* style codes directly (e.g. BA-ES-101, BA-MS-204, BA-HS-301)
        if (trimmed.startsWith("BA-", ignoreCase = true) && trimmed.matches(Regex("^[A-Za-z0-9_-]{3,64}$"))) {
            return ParsedBaJoinLink(baCourseCode = trimmed.uppercase())
        }

        return ParsedBaJoinLink(classIdOrCode = trimmed)
    }

    fun starterCoursesFor(division: CourseDivision): List<BaStarterCourseTemplate> {
        val all = listOf(
            BaStarterCourseTemplate(
                title = "ES Quran & Noorani Qaida",
                description = "Elementary division • Letters, Harakat & short Surah memorization",
                division = CourseDivision.ES,
                baCourseCode = "BA-ES-101"
            ),
            BaStarterCourseTemplate(
                title = "ES Stories of the Prophets",
                description = "Elementary division • Prophetic character, Adab & illustrated lessons",
                division = CourseDivision.ES,
                baCourseCode = "BA-ES-102"
            ),
            BaStarterCourseTemplate(
                title = "MS Quran & Tajweed",
                description = "Middle School division • Makharij, Noon Sakinah & Juz Amma mastery",
                division = CourseDivision.MS,
                baCourseCode = "BA-MS-101"
            ),
            BaStarterCourseTemplate(
                title = "MS Islamic Studies & Seerah",
                description = "Middle School division • Makkan & Madinan Seerah + daily Fiqh",
                division = CourseDivision.MS,
                baCourseCode = "BA-MS-102"
            ),
            BaStarterCourseTemplate(
                title = "MS Arabic Level 1",
                description = "Middle School division • Conversational Arabic, Sarf & Quranic roots",
                division = CourseDivision.MS,
                baCourseCode = "BA-MS-103"
            ),
            BaStarterCourseTemplate(
                title = "HS Tafsir & Ulum al-Quran",
                description = "High School division • Thematic Tafsir, Asbab al-Nuzul & analysis",
                division = CourseDivision.HS,
                baCourseCode = "BA-HS-101"
            ),
            BaStarterCourseTemplate(
                title = "HS Fiqh & Contemporary Ethics",
                description = "High School division • Usul al-Fiqh, community leadership & ethics",
                division = CourseDivision.HS,
                baCourseCode = "BA-HS-102"
            ),
            BaStarterCourseTemplate(
                title = "Tahfeez (Hifz) Mastery Circle",
                description = "Tahfeez division • Daily Sabaq, Sabqi, Manzil & Tajweed memorization",
                division = CourseDivision.TAHFEEZ,
                baCourseCode = "BA-TAHFEEZ-101"
            ),
            BaStarterCourseTemplate(
                title = "Tahfeez Muraja'ah & Mutashabihat",
                description = "Tahfeez division • Juz review lab & similar-verse mastery",
                division = CourseDivision.TAHFEEZ,
                baCourseCode = "BA-TAHFEEZ-102"
            )
        )
        return if (division == CourseDivision.ALL) all else all.filter { it.division == division }
    }

    fun cwHwPacksFor(division: CourseDivision, classTitle: String): List<BaCwHwItemTemplate> {
        val label = when (division) {
            CourseDivision.ES -> "Elementary (ES)"
            CourseDivision.MS -> "Middle School (MS)"
            CourseDivision.HS -> "High School (HS)"
            CourseDivision.TAHFEEZ -> "Tahfeez (Hifz)"
            CourseDivision.ALL -> "Bayaan Academy"
        }
        return when (division) {
            CourseDivision.ES -> listOf(
                BaCwHwItemTemplate(
                    title = "BA CW: Daily Qaida & Short Surah Warm-Up ($classTitle)",
                    description = "$label Classwork • 10-minute guided recitation practice.",
                    lessonContent = "1. Recite Surah Al-Fatihah with clear vowel endings.\n2. Identify 3 heavy letters in today's Qaida line.\n3. Share your favorite lesson takeaway in class.",
                    isAssignment = false,
                    dueDateLabel = "In-Class CW",
                    maxPoints = 50L
                ),
                BaCwHwItemTemplate(
                    title = "BA HW: Parent Read-Along Check-In",
                    description = "$label Homework • Read 5 lines aloud at home & submit a quick summary.",
                    lessonContent = "Practice today's lines 5 times with a parent or guardian and write which ayah or rule felt easiest.",
                    isAssignment = true,
                    dueDateLabel = "Due Friday • BA CW/HW",
                    maxPoints = 100L
                )
            )
            CourseDivision.MS -> listOf(
                BaCwHwItemTemplate(
                    title = "BA CW: Tajweed & Concept Application Lab ($classTitle)",
                    description = "$label Classwork • Guided rule spotting & reflection.",
                    lessonContent = "Highlight examples of Idgham, Ikhfa, or key Seerah milestones from today's live slide and summarize in 3 bullet points.",
                    isAssignment = false,
                    dueDateLabel = "In-Class CW",
                    maxPoints = 50L
                ),
                BaCwHwItemTemplate(
                    title = "BA HW: Weekly BA CW/HW Written Mastery Task",
                    description = "$label Homework • Complete written analysis and earn Bayaan Bucks!",
                    lessonContent = "Submit a structured 1-paragraph explanation covering today's lesson rules and include two Quranic or Hadith examples.",
                    isAssignment = true,
                    dueDateLabel = "Due Next Class • BA CW/HW",
                    maxPoints = 100L
                )
            )
            CourseDivision.TAHFEEZ -> listOf(
                BaCwHwItemTemplate(
                    title = "BA CW: Daily Sabaq & Sabqi Hifz Check ($classTitle)",
                    description = "$label Classwork • Recite today's new lines & recent Sabaq.",
                    lessonContent = "1. Recite your new Sabaq lines clearly with Tajweed.\n2. Review the last 7 days of Sabqi smoothly without prompts.\n3. Mark tricky Mutashabihat verses in your Mushaf.",
                    isAssignment = false,
                    dueDateLabel = "In-Class CW",
                    maxPoints = 50L
                ),
                BaCwHwItemTemplate(
                    title = "BA HW: Manzil Revision & Audio Log",
                    description = "$label Homework • Complete Manzil review and log lines memorized.",
                    lessonContent = "Revise 1 full Juz (Manzil) at home and submit which Surah or Juz section needs extra focus tomorrow.",
                    isAssignment = true,
                    dueDateLabel = "Due Next Hifz Circle • BA CW/HW",
                    maxPoints = 100L
                )
            )
            CourseDivision.HS, CourseDivision.ALL -> listOf(
                BaCwHwItemTemplate(
                    title = "BA CW: Primary Text Seminar ($classTitle)",
                    description = "$label Classwork • Analytical seminar notes & discussion.",
                    lessonContent = "Analyze today's primary text excerpt, outline the scholarly reasoning, and prepare one seminar question for live breakout.",
                    isAssignment = false,
                    dueDateLabel = "In-Class CW",
                    maxPoints = 50L
                ),
                BaCwHwItemTemplate(
                    title = "BA HW: Research Brief & Case Reflection",
                    description = "$label Homework • Submit a reasoned ethical or Tafsir brief.",
                    lessonContent = "Write a 200-word synthesis connecting today's classical principles to contemporary student leadership.",
                    isAssignment = true,
                    dueDateLabel = "Due Sunday • BA CW/HW",
                    maxPoints = 100L
                )
            )
        }
    }
}
