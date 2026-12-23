package com.example.domain

import java.text.SimpleDateFormat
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
}
