package com.example.util

import com.example.data.model.ColoradoSeason
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private const val MILLIS_PER_DAY = 86_400_000L

    fun todayEpochDay(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return (cal.timeInMillis + cal.timeZone.getOffset(cal.timeInMillis)) / MILLIS_PER_DAY
    }

    fun currentColoradoSeason(nowMillis: Long = System.currentTimeMillis()): ColoradoSeason {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return when (cal.get(Calendar.MONTH)) {
            Calendar.MARCH, Calendar.APRIL, Calendar.MAY -> ColoradoSeason.SPRING
            Calendar.JUNE, Calendar.JULY, Calendar.AUGUST -> ColoradoSeason.SUMMER
            Calendar.SEPTEMBER, Calendar.OCTOBER, Calendar.NOVEMBER -> ColoradoSeason.FALL
            else -> ColoradoSeason.WINTER
        }
    }

    fun isEveningQuietHours(
        nowMillis: Long = System.currentTimeMillis(),
        quietStartHour: Int = 19,
        quietEndHour: Int = 7
    ): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        return hour >= quietStartHour || hour < quietEndHour
    }

    fun formatShortDate(epochDay: Long): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = epochDay * MILLIS_PER_DAY + 12 * 3_600_000L
        }
        val formatter = SimpleDateFormat("MMM d, yyyy", Locale.US)
        return formatter.format(Date(cal.timeInMillis))
    }

    fun formatDueLabel(dueEpochDay: Long, todayEpochDay: Long = todayEpochDay()): String {
        val diff = dueEpochDay - todayEpochDay
        return when {
            diff < -1 -> "${-diff}d overdue"
            diff == -1L -> "1d overdue"
            diff == 0L -> "Due today"
            diff == 1L -> "Due tomorrow"
            diff <= 7L -> "In ${diff}d"
            else -> formatShortDate(dueEpochDay)
        }
    }

    fun formatCurrency(costCents: Int): String {
        if (costCents <= 0) return "DIY / \$0"
        val dollars = costCents / 100
        val cents = costCents % 100
        return if (cents == 0) "\$$dollars" else String.format(Locale.US, "\$%d.%02d", dollars, cents)
    }
}
