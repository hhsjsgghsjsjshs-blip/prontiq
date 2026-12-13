package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private val ptBr = Locale("pt", "BR")
    private fun isoFmt() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private fun timeFmt() = SimpleDateFormat("HH:mm", Locale.US)
    private fun displayDateFmt() = SimpleDateFormat("EEEE, d 'de' MMMM", ptBr)
    private fun monthYearFmt() = SimpleDateFormat("MMMM yyyy", ptBr)
    private fun shortDateFmt() = SimpleDateFormat("dd/MM", ptBr)

    fun todayIso(): String = isoFmt().format(Date())

    fun offsetDaysIso(daysOffset: Int, baseIso: String = todayIso()): String {
        val cal = parseIsoToCalendar(baseIso)
        cal.add(Calendar.DAY_OF_YEAR, daysOffset)
        return isoFmt().format(cal.time)
    }

    fun parseIsoToCalendar(iso: String): Calendar {
        val cal = Calendar.getInstance()
        try {
            val parsed = isoFmt().parse(iso)
            if (parsed != null) cal.time = parsed
        } catch (_: Exception) {
        }
        return cal
    }

    fun formatDisplayDate(iso: String = todayIso()): String {
        val cal = parseIsoToCalendar(iso)
        val raw = displayDateFmt().format(cal.time)
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(ptBr) else it.toString() }
    }

    fun formatShortDate(iso: String): String {
        return shortDateFmt().format(parseIsoToCalendar(iso).time)
    }

    fun formatMonthYear(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, monthZeroBased)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val raw = monthYearFmt().format(cal.time)
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(ptBr) else it.toString() }
    }

    fun currentYearMonth(): Pair<Int, Int> {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun daysInMonth(year: Int, monthZeroBased: Int): List<String> {
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, monthZeroBased)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        return (1..maxDay).map { day ->
            cal.set(Calendar.DAY_OF_MONTH, day)
            isoFmt().format(cal.time)
        }
    }

    fun currentMonthPrefix(): String = todayIso().substring(0, 7)

    fun yearMonthPrefix(year: Int, monthZeroBased: Int): String {
        return String.format(Locale.US, "%04d-%02d", year, monthZeroBased + 1)
    }

    fun dayOfMonth(iso: String): Int = parseIsoToCalendar(iso).get(Calendar.DAY_OF_MONTH)

    /** Returns 1 = Monday .. 7 = Sunday */
    fun isoDayOfWeek(iso: String = todayIso()): Int {
        val cal = parseIsoToCalendar(iso)
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
    }

    fun greetingForCurrentHour(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11 -> "Bom dia"
            in 12..17 -> "Boa tarde"
            else -> "Boa noite"
        }
    }

    fun currentWeekDates(baseIso: String = todayIso()): List<String> {
        val cal = parseIsoToCalendar(baseIso)
        val isoDow = isoDayOfWeek(baseIso)
        cal.add(Calendar.DAY_OF_YEAR, -(isoDow - 1))
        return (0..6).map { offset ->
            val c = cal.clone() as Calendar
            c.add(Calendar.DAY_OF_YEAR, offset)
            isoFmt().format(c.time)
        }
    }

    fun lastNDays(n: Int, endIso: String = todayIso()): List<String> {
        return ((n - 1) downTo 0).map { offset -> offsetDaysIso(-offset, endIso) }
    }

    fun parseTimeToMinutes(hhmm: String): Int? {
        val parts = hhmm.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    fun calculateSleepDurationMinutes(bedtime: String, wakeTime: String, fallAsleepMinutes: Int): Int {
        val bed = parseTimeToMinutes(bedtime) ?: return 0
        val wake = parseTimeToMinutes(wakeTime) ?: return 0
        val raw = if (wake >= bed) wake - bed else (24 * 60 - bed) + wake
        return (raw - fallAsleepMinutes.coerceAtLeast(0)).coerceIn(0, 960)
    }

    fun formatMinutesAsHours(minutes: Long): String {
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}min"
            h > 0 -> "${h}h"
            else -> "${m}min"
        }
    }

    fun formatTimerSeconds(totalSeconds: Long): String {
        val s = totalSeconds.coerceAtLeast(0)
        val mins = s / 60
        val secs = s % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    fun currentTimeHHmm(): String = timeFmt().format(Date())

    fun calculateStreakDays(activeDates: Set<String>, today: String = todayIso()): Int {
        if (activeDates.isEmpty()) return 0
        var streak = 0
        var cursor = if (activeDates.contains(today)) today else offsetDaysIso(-1, today)
        while (activeDates.contains(cursor)) {
            streak++
            cursor = offsetDaysIso(-1, cursor)
        }
        return streak
    }
}
