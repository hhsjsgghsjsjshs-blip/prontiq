package com.example.ui.components

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private val ptBr = Locale("pt", "BR")

    fun todayKey(): String = formatDateKey(Calendar.getInstance())

    fun formatDateKey(cal: Calendar): String =
        String.format(Locale.US, "%04d-%02d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))

    fun monthPrefix(year: Int, monthZeroBased: Int): String =
        String.format(Locale.US, "%04d-%02d", year, monthZeroBased + 1)

    fun daysInMonth(year: Int, monthZeroBased: Int): Int {
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, monthZeroBased)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun firstDayOffsetSunday(year: Int, monthZeroBased: Int): Int {
        val cal = Calendar.getInstance()
        cal.set(year, monthZeroBased, 1)
        return cal.get(Calendar.DAY_OF_WEEK) - 1 // Sunday = 0
    }

    fun monthTitle(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance()
        cal.set(year, monthZeroBased, 1)
        val raw = SimpleDateFormat("MMMM yyyy", ptBr).format(cal.time)
        return raw.replaceFirstChar { it.titlecase(ptBr) }
    }

    fun readableToday(): String {
        val raw = SimpleDateFormat("EEEE, d 'de' MMMM", ptBr).format(Date())
        return raw.replaceFirstChar { it.titlecase(ptBr) }
    }

    fun readableDateKey(dateKey: String): String {
        val cal = parseDateKey(dateKey) ?: return dateKey
        val raw = SimpleDateFormat("d 'de' MMM", ptBr).format(cal.time)
        return raw.replaceFirstChar { it.titlecase(ptBr) }
    }

    fun parseDateKey(dateKey: String): Calendar? {
        return try {
            val parts = dateKey.split("-")
            if (parts.size != 3) return null
            Calendar.getInstance().apply {
                set(Calendar.YEAR, parts[0].toInt())
                set(Calendar.MONTH, parts[1].toInt() - 1)
                set(Calendar.DAY_OF_MONTH, parts[2].toInt())
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
        } catch (_: Exception) {
            null
        }
    }

    /** 1 = Monday ... 7 = Sunday */
    fun isoDayOfWeek(dateKey: String): Long {
        val cal = parseDateKey(dateKey) ?: Calendar.getInstance()
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1L
            Calendar.TUESDAY -> 2L
            Calendar.WEDNESDAY -> 3L
            Calendar.THURSDAY -> 4L
            Calendar.FRIDAY -> 5L
            Calendar.SATURDAY -> 6L
            else -> 7L
        }
    }

    fun greetingForHour(hour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): String = when (hour) {
        in 5..11 -> "Bom dia"
        in 12..17 -> "Boa tarde"
        else -> "Boa noite"
    }

    fun shiftDateKey(dateKey: String, deltaDays: Int): String {
        val cal = parseDateKey(dateKey) ?: Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, deltaDays)
        return formatDateKey(cal)
    }

    fun formatMinutes(minutes: Long): String {
        val m = minutes.coerceAtLeast(0L)
        val h = m / 60L
        val rem = m % 60L
        return when {
            h > 0 && rem > 0 -> "${h}h ${rem}min"
            h > 0 -> "${h}h"
            else -> "${rem}min"
        }
    }

    fun calculateSleepMinutes(bedtime: String, wakeTime: String, fallAsleepMin: Long): Long {
        return try {
            val bParts = bedtime.split(":")
            val wParts = wakeTime.split(":")
            val bedTotal = bParts[0].toLong() * 60L + bParts[1].toLong()
            val wakeTotal = wParts[0].toLong() * 60L + wParts[1].toLong()
            var diff = wakeTotal - bedTotal
            if (diff <= 0) diff += 24L * 60L
            (diff - fallAsleepMin).coerceAtLeast(1L)
        } catch (_: Exception) {
            420L
        }
    }
}
