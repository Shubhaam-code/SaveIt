package com.smartclipboard.notes.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DateFormatUtils {
    private const val NOTE_DATE_PATTERN = "MMM dd, yyyy • HH:mm"

    fun formatNoteTimestamp(timestamp: Long): String {
        val formatter = SimpleDateFormat(NOTE_DATE_PATTERN, Locale.getDefault())
        return formatter.format(Date(timestamp))
    }
}
