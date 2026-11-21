package com.example.data.schedule

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

enum class AcademyDayKind {
    LIVE_SCHOOL_DAY,
    JUMUAH_OFF_DAY,
    WEEKEND_OFF_DAY
}

data class AcademyScheduleStatus(
    val dayOfWeek: Int,
    val dayName: String,
    val dayKind: AcademyDayKind,
    val isLiveClassDay: Boolean,
    val isFridayNoClass: Boolean,
    val nextLiveClassDay: String,
    val scheduleSummary: String = "Mon–Thu Live Classes • Fri Jumu'ah Off",
    val bannerTitle: String,
    val bannerSubtitle: String
)

object AcademyScheduleHelper {

    fun evaluate(
        timeMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): AcademyScheduleStatus {
        val cal = Calendar.getInstance(timeZone, Locale.US).apply {
            timeInMillis = timeMs
        }
        return evaluateForDayOfWeek(cal.get(Calendar.DAY_OF_WEEK))
    }

    fun evaluateForDayOfWeek(dayOfWeek: Int): AcademyScheduleStatus {
        val dayName = when (dayOfWeek) {
            Calendar.MONDAY -> "Monday"
            Calendar.TUESDAY -> "Tuesday"
            Calendar.WEDNESDAY -> "Wednesday"
            Calendar.THURSDAY -> "Thursday"
            Calendar.FRIDAY -> "Friday"
            Calendar.SATURDAY -> "Saturday"
            Calendar.SUNDAY -> "Sunday"
            else -> "Today"
        }

        return when (dayOfWeek) {
            Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY -> {
                AcademyScheduleStatus(
                    dayOfWeek = dayOfWeek,
                    dayName = dayName,
                    dayKind = AcademyDayKind.LIVE_SCHOOL_DAY,
                    isLiveClassDay = true,
                    isFridayNoClass = false,
                    nextLiveClassDay = "Today ($dayName)",
                    bannerTitle = "Mon–Thu Live Class Day",
                    bannerSubtitle = "Regular live classes are in session today ($dayName)."
                )
            }
            Calendar.FRIDAY -> {
                AcademyScheduleStatus(
                    dayOfWeek = dayOfWeek,
                    dayName = dayName,
                    dayKind = AcademyDayKind.JUMUAH_OFF_DAY,
                    isLiveClassDay = false,
                    isFridayNoClass = true,
                    nextLiveClassDay = "Monday",
                    bannerTitle = "Jumu'ah — No Live Class Today",
                    bannerSubtitle = "Regular Bayaan Academy classes run Mon–Thu. Live sessions resume Monday; optional async BA CW/HW homework and study tools remain open."
                )
            }
            else -> {
                AcademyScheduleStatus(
                    dayOfWeek = dayOfWeek,
                    dayName = dayName,
                    dayKind = AcademyDayKind.WEEKEND_OFF_DAY,
                    isLiveClassDay = false,
                    isFridayNoClass = false,
                    nextLiveClassDay = "Monday",
                    bannerTitle = "$dayName — No Regular Live Class",
                    bannerSubtitle = "Regular live classes run Monday through Thursday and resume Monday."
                )
            }
        }
    }
}
