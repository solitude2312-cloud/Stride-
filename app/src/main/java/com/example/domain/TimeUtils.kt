package com.example.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object TimeUtils {
    fun currentZoneOffsetSeconds(utcMillis: Long = System.currentTimeMillis()): Int {
        return TimeZone.getDefault().getOffset(utcMillis) / 1000
    }

    fun toLocalDateKey(utcMillis: Long, zoneOffsetSeconds: Int? = null): String {
        val cal = Calendar.getInstance().apply {
            if (zoneOffsetSeconds != null) {
                timeZone = TimeZone.getTimeZone("UTC")
                timeInMillis = utcMillis + zoneOffsetSeconds * 1000L
            } else {
                timeZone = TimeZone.getDefault()
                timeInMillis = utcMillis
            }
        }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
    }

    fun todayLocalDateKey(nowUtc: Long = System.currentTimeMillis()): String =
        toLocalDateKey(nowUtc, null)

    fun shiftDateKey(dateKey: String, deltaDays: Int): String {
        val cal = calendarFromDateKey(dateKey)
        cal.add(Calendar.DAY_OF_MONTH, deltaDays)
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun daysBetween(earlierKey: String, laterKey: String): Int {
        val c1 = calendarFromDateKey(earlierKey)
        val c2 = calendarFromDateKey(laterKey)
        val diffMillis = c2.timeInMillis - c1.timeInMillis
        return (diffMillis / 86_400_000L).toInt()
    }

    fun weekKeyMondayStart(dateKey: String): String {
        val cal = calendarFromDateKey(dateKey)
        // Normalize to Monday of that week
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val daysFromMonday = when (dow) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
        cal.add(Calendar.DAY_OF_MONTH, -daysFromMonday)
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun monthKey(dateKey: String): String = dateKey.take(7) // YYYY-MM

    fun previousMonthKey(monthKey: String): String {
        val parts = monthKey.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val month = parts.getOrNull(1)?.toIntOrNull() ?: 1
        return if (month <= 1) {
            String.format(Locale.US, "%04d-12", year - 1)
        } else {
            String.format(Locale.US, "%04d-%02d", year, month - 1)
        }
    }

    fun calendarFromDateKey(dateKey: String): Calendar {
        val parts = dateKey.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val month = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
        val day = parts.getOrNull(2)?.toIntOrNull() ?: 1
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month, day, 12, 0, 0)
        }
    }

    fun localMillisForTodayTime(hour: Int, minute: Int, dayOffset: Int = 0): Long {
        val cal = Calendar.getInstance(TimeZone.getDefault()).apply {
            add(Calendar.DAY_OF_MONTH, dayOffset)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun formatClockTime(utcMillis: Long): String {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        return fmt.format(Date(utcMillis))
    }

    fun formatDateTimeShort(utcMillis: Long): String {
        val fmt = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
        return fmt.format(Date(utcMillis))
    }

    fun formatCountdown(totalSeconds: Long): String {
        val clamped = totalSeconds.coerceAtLeast(0L)
        val hours = clamped / 3600L
        val mins = (clamped % 3600L) / 60L
        val secs = clamped % 60L
        return if (hours > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }

    fun formatDurationMinutes(minutes: Int): String {
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }
}
