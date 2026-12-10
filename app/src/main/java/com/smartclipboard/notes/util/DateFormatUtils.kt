package com.smartclipboard.notes.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateFormatUtils {
    private const val NOTE_DATE_PATTERN = "MMM dd, yyyy • HH:mm"
    private const val SHORT_DATE_PATTERN = "MMM dd, yyyy"

    fun formatNoteTimestamp(timestamp: Long): String {
        val formatter = SimpleDateFormat(NOTE_DATE_PATTERN, Locale.getDefault())
        return formatter.format(Date(timestamp))
    }

    fun formatOpenedDate(lastOpenedAt: Long, fallbackCreatedAt: Long): String {
        if (lastOpenedAt <= 0L) {
            val formatter = SimpleDateFormat(SHORT_DATE_PATTERN, Locale.getDefault())
            return "Created ${formatter.format(Date(fallbackCreatedAt))}"
        }
        val today = Calendar.getInstance()
        val opened = Calendar.getInstance().apply { timeInMillis = lastOpenedAt }
        val isToday = today.get(Calendar.YEAR) == opened.get(Calendar.YEAR) &&
            today.get(Calendar.DAY_OF_YEAR) == opened.get(Calendar.DAY_OF_YEAR)
        return if (isToday) {
            "Opened today"
        } else {
            val formatter = SimpleDateFormat(SHORT_DATE_PATTERN, Locale.getDefault())
            "Opened ${formatter.format(Date(lastOpenedAt))}"
        }
    }
}
