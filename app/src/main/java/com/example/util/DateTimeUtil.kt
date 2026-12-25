package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class LocalDay(
    val year: Int,
    val month: Int, // 1..12
    val dayOfMonth: Int // 1..31
) : Comparable<LocalDay> {

    fun toIsoString(): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, month, dayOfMonth)

    override fun compareTo(other: LocalDay): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return dayOfMonth.compareTo(other.dayOfMonth)
    }

    companion object {
        fun fromIsoString(iso: String): LocalDay? {
            val parts = iso.split("-")
            if (parts.size != 3) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            val d = parts[2].toIntOrNull() ?: return null
            if (m !in 1..12 || d !in 1..31) return null
            return LocalDay(y, m, d)
        }
    }
}

data class CalendarGridCell(
    val day: LocalDay,
    val isCurrentMonth: Boolean
)

object DateTimeUtil {

    fun today(): LocalDay {
        val cal = Calendar.getInstance()
        return LocalDay(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun currentMinuteOfDay(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    fun toCalendar(day: LocalDay): Calendar {
        return Calendar.getInstance().apply {
            clear()
            set(day.year, day.month - 1, day.dayOfMonth, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    fun LocalDay.plusDays(days: Int): LocalDay {
        val cal = toCalendar(this)
        cal.add(Calendar.DAY_OF_MONTH, days)
        return LocalDay(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun addMonths(year: Int, month: Int, deltaMonths: Int): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, 1)
            add(Calendar.MONTH, deltaMonths)
        }
        return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
    }

    fun daysInMonth(year: Int, month: Int): Int {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun dayOfWeekCalendar(day: LocalDay): Int {
        return toCalendar(day).get(Calendar.DAY_OF_WEEK)
    }

    fun weekDaysAround(center: LocalDay, weekStartsOnMonday: Boolean): List<LocalDay> {
        val firstDayOfWeek = if (weekStartsOnMonday) Calendar.MONDAY else Calendar.SUNDAY
        val currentDow = dayOfWeekCalendar(center)
        val offset = (currentDow - firstDayOfWeek + 7) % 7
        val start = center.plusDays(-offset)
        return (0 until 7).map { start.plusDays(it) }
    }

    fun buildMonthGrid(year: Int, month: Int, weekStartsOnMonday: Boolean): List<CalendarGridCell> {
        val firstOfMonth = LocalDay(year, month, 1)
        val firstDayOfWeek = if (weekStartsOnMonday) Calendar.MONDAY else Calendar.SUNDAY
        val dow = dayOfWeekCalendar(firstOfMonth)
        val leadingDays = (dow - firstDayOfWeek + 7) % 7
        val daysCount = daysInMonth(year, month)
        val totalCells = if (leadingDays + daysCount <= 35) 35 else 42

        val startDay = firstOfMonth.plusDays(-leadingDays)
        return (0 until totalCells).map { idx ->
            val day = startDay.plusDays(idx)
            CalendarGridCell(
                day = day,
                isCurrentMonth = day.year == year && day.month == month
            )
        }
    }

    fun weekdayHeaders(weekStartsOnMonday: Boolean): List<String> {
        return if (weekStartsOnMonday) {
            listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        } else {
            listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        }
    }

    fun formatFullDate(day: LocalDay): String {
        val cal = toCalendar(day)
        return SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(cal.time)
    }

    fun formatFullDateWithYear(day: LocalDay): String {
        val cal = toCalendar(day)
        return SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()).format(cal.time)
    }

    fun formatShortDate(day: LocalDay): String {
        val cal = toCalendar(day)
        return SimpleDateFormat("MMM d", Locale.getDefault()).format(cal.time)
    }

    fun formatShortWeekday(day: LocalDay): String {
        val cal = toCalendar(day)
        return SimpleDateFormat("EEE", Locale.getDefault()).format(cal.time)
    }

    fun formatMonthYear(year: Int, month: Int): String {
        val cal = toCalendar(LocalDay(year, month, 1))
        return SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
    }

    fun formatTime(minutesFromMidnight: Int): String {
        val clamped = minutesFromMidnight.coerceIn(0, 1439)
        val hour24 = clamped / 60
        val minute = clamped % 60
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour24)
            set(Calendar.MINUTE, minute)
        }
        return SimpleDateFormat("h:mm a", Locale.getDefault()).format(cal.time)
    }

    fun formatCompactHour(hour24: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour24.coerceIn(0, 23))
            set(Calendar.MINUTE, 0)
        }
        return SimpleDateFormat("h a", Locale.getDefault()).format(cal.time)
    }

    fun formatTimeRange(startMinute: Int?, endMinute: Int?): String? {
        return when {
            startMinute != null && endMinute != null ->
                "${formatTime(startMinute)} – ${formatTime(endMinute)}"
            startMinute != null -> formatTime(startMinute)
            else -> null
        }
    }

    fun formatDuration(startMinute: Int?, endMinute: Int?): String? {
        if (startMinute == null || endMinute == null || endMinute <= startMinute) return null
        val diff = endMinute - startMinute
        val hours = diff / 60
        val mins = diff % 60
        return when {
            hours > 0 && mins > 0 -> "${hours}h ${mins}m"
            hours > 0 -> "${hours}h"
            else -> "${mins}m"
        }
    }

    fun toEpochMillis(day: LocalDay, minuteOfDay: Int): Long {
        val cal = Calendar.getInstance().apply {
            set(day.year, day.month - 1, day.dayOfMonth, minuteOfDay / 60, minuteOfDay % 60, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun localDayToDatePickerMillis(day: LocalDay): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(day.year, day.month - 1, day.dayOfMonth, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun datePickerMillisToLocalDay(utcMillis: Long): LocalDay {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        return LocalDay(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun greetingForCurrentHour(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }
}
