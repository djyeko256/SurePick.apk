package com.example.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class WeekDayFilter(
    val shortLabel: String,
    val fullLabel: String,
    val calendarDayOfWeek: Int
) {
    MONDAY("Mon", "Monday", Calendar.MONDAY),
    TUESDAY("Tue", "Tuesday", Calendar.TUESDAY),
    WEDNESDAY("Wed", "Wednesday", Calendar.WEDNESDAY),
    THURSDAY("Thu", "Thursday", Calendar.THURSDAY),
    FRIDAY("Fri", "Friday", Calendar.FRIDAY),
    SATURDAY("Sat", "Saturday", Calendar.SATURDAY),
    SUNDAY("Sun", "Sunday", Calendar.SUNDAY)
}

data class WeekDayEntry(
    val day: WeekDayFilter,
    val dateKey: String,
    val shortDateLabel: String,
    val isToday: Boolean
)

object WeekSchedule {

    fun dateKeyForOffset(offsetDays: Int, referenceMillis: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("yyyyMMdd", Locale.US)
        val cal = Calendar.getInstance().apply {
            timeInMillis = referenceMillis
            add(Calendar.DAY_OF_YEAR, offsetDays)
        }
        return formatter.format(cal.time)
    }

    fun buildMondayToSundayWeek(referenceMillis: Long = System.currentTimeMillis()): List<WeekDayEntry> {
        val keyFormatter = SimpleDateFormat("yyyyMMdd", Locale.US)
        val labelFormatter = SimpleDateFormat("d MMM", Locale.US)
        val todayKey = keyFormatter.format(Date(referenceMillis))

        val mondayCal = Calendar.getInstance().apply {
            timeInMillis = referenceMillis
            val currentDow = get(Calendar.DAY_OF_WEEK)
            val daysSinceMonday = (currentDow - Calendar.MONDAY + 7) % 7
            add(Calendar.DAY_OF_YEAR, -daysSinceMonday)
        }

        return WeekDayFilter.entries.mapIndexed { index, day ->
            val dayCal = (mondayCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, index)
            }
            val key = keyFormatter.format(dayCal.time)
            WeekDayEntry(
                day = day,
                dateKey = key,
                shortDateLabel = labelFormatter.format(dayCal.time),
                isToday = key == todayKey
            )
        }
    }

    fun buildFetchDateKeys(referenceMillis: Long = System.currentTimeMillis()): List<String> {
        val weekKeys = buildMondayToSundayWeek(referenceMillis).map { it.dateKey }
        val yesterdayKey = dateKeyForOffset(-1, referenceMillis)
        val tomorrowKey = dateKeyForOffset(1, referenceMillis)
        return (listOf(yesterdayKey) + weekKeys + listOf(tomorrowKey)).distinct()
    }
}
