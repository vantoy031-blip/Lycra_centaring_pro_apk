package com.example.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateTimeUtil {
    private val dateKeyFormat = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd", Locale.US)
    }
    private val displayDateFormat = ThreadLocal.withInitial {
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    }
    private val displayTimeFormat = ThreadLocal.withInitial {
        SimpleDateFormat("hh:mm a", Locale.getDefault())
    }
    private val displayTimeSecondsFormat = ThreadLocal.withInitial {
        SimpleDateFormat("hh:mm:ss a", Locale.getDefault())
    }
    private val displayDateTimeFormat = ThreadLocal.withInitial {
        SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.getDefault())
    }
    private val fileTimestampFormat = ThreadLocal.withInitial {
        SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
    }

    fun toDateKey(epochMs: Long): String = dateKeyFormat.get()!!.format(Date(epochMs))
    fun formatDate(epochMs: Long): String = displayDateFormat.get()!!.format(Date(epochMs))
    fun formatTime(epochMs: Long): String = displayTimeFormat.get()!!.format(Date(epochMs))
    fun formatTimeSeconds(epochMs: Long): String = displayTimeSecondsFormat.get()!!.format(Date(epochMs))
    fun formatDateTime(epochMs: Long): String = displayDateTimeFormat.get()!!.format(Date(epochMs))
    fun formatFileStamp(epochMs: Long): String = fileTimestampFormat.get()!!.format(Date(epochMs))

    fun todayKey(nowMs: Long = System.currentTimeMillis()): String = toDateKey(nowMs)

    fun daysAgoKey(days: Int, nowMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            add(Calendar.DAY_OF_YEAR, -days)
        }
        return toDateKey(cal.timeInMillis)
    }

    fun lastMonthRange(nowMs: Long = System.currentTimeMillis()): Pair<String, String> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, -1)
        }
        val start = toDateKey(cal.timeInMillis)
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        val end = toDateKey(cal.timeInMillis)
        return start to end
    }

    fun thisMonthRange(nowMs: Long = System.currentTimeMillis()): Pair<String, String> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val start = toDateKey(cal.timeInMillis)
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        val end = toDateKey(cal.timeInMillis)
        return start to end
    }

    fun isWithinDateRange(dateKey: String, startDate: String?, endDate: String?): Boolean {
        if (startDate != null && dateKey < startDate) return false
        if (endDate != null && dateKey > endDate) return false
        return true
    }
}
