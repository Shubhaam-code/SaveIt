package com.smartclipboard.notes.data

import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import java.security.MessageDigest

sealed interface ClipboardReadResult {
    data class Success(val text: String) : ClipboardReadResult
    data object Empty : ClipboardReadResult
    data object SensitiveSkipped : ClipboardReadResult
}

data class ExtractedIntentText(
    val text: String,
    val source: String
)

object ClipboardCaptureHelper {

    const val SOURCE_FOREGROUND_CLIPBOARD = "Foreground Clipboard"
    const val SOURCE_ACTION_SEND = "Share (ACTION_SEND)"
    const val SOURCE_PROCESS_TEXT = "Text Selection (ACTION_PROCESS_TEXT)"

    /**
     * Reads the current system clipboard safely.
     * Must be called only when the app has window focus on Android 10+ (API 29+).
     */
    fun readClipboardSafely(context: Context): ClipboardReadResult {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return ClipboardReadResult.Empty

        if (!clipboard.hasPrimaryClip()) {
            return ClipboardReadResult.Empty
        }

        val clip = clipboard.primaryClip ?: return ClipboardReadResult.Empty
        if (clip.itemCount == 0) {
            return ClipboardReadResult.Empty
        }

        // Respect Android 13+ (API 33+) sensitive content flag (e.g. passwords, OTPs).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val isSensitive = clip.description.extras?.getBoolean(
                ClipDescription.EXTRA_IS_SENSITIVE,
                false
            ) == true
            if (isSensitive) {
                return ClipboardReadResult.SensitiveSkipped
            }
        }

        val rawText = runCatching {
            clip.getItemAt(0).coerceToText(context)?.toString()?.trim()
        }.getOrNull()
        return if (rawText.isNullOrEmpty()) {
            ClipboardReadResult.Empty
        } else {
            ClipboardReadResult.Success(rawText)
        }
    }

    /**
     * Extracts user-initiated text from ACTION_SEND or ACTION_PROCESS_TEXT intents.
     */
    fun extractIntentText(intent: Intent?): ExtractedIntentText? {
        if (intent == null) return null

        return when (intent.action) {
            Intent.ACTION_SEND -> {
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()
                if (text.isNullOrEmpty()) null
                else ExtractedIntentText(text = text, source = SOURCE_ACTION_SEND)
            }

            Intent.ACTION_PROCESS_TEXT -> {
                val text = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()?.trim()
                if (text.isNullOrEmpty()) null
                else ExtractedIntentText(text = text, source = SOURCE_PROCESS_TEXT)
            }

            else -> null
        }
    }

    fun sha256(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
