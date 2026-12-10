package com.smartclipboard.notes

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.smartclipboard.notes.data.ClipboardCaptureHelper
import com.smartclipboard.notes.data.ClipboardReadResult
import com.smartclipboard.notes.navigation.AppNavigation
import com.smartclipboard.notes.ui.SmartNotesViewModel
import com.smartclipboard.notes.ui.theme.SmartClipboardNotesTheme

/**
 * Main entry activity preserving:
 * 1. User-initiated ACTION_PROCESS_TEXT and ACTION_SEND intents.
 * 2. Foreground clipboard capture when the activity window gains focus.
 * All captured notes are assigned to the DataStore-persisted Active Folder.
 */
class MainActivity : ComponentActivity() {

    private val viewModel: SmartNotesViewModel by viewModels {
        SmartNotesViewModel.Factory(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        handleIncomingIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsState()
            SmartClipboardNotesTheme {
                AppNavigation(
                    uiState = uiState,
                    viewModel = viewModel,
                    onManualReadClipboard = {
                        captureFromForegroundClipboard(manual = true)
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && viewModel.uiState.value.autoCaptureEnabled) {
            captureFromForegroundClipboard(manual = false)
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val extracted = ClipboardCaptureHelper.extractIntentText(intent) ?: return
        viewModel.saveCapturedText(text = extracted.text, source = extracted.source)
    }

    private fun captureFromForegroundClipboard(manual: Boolean) {
        when (val result = ClipboardCaptureHelper.readClipboardSafely(this)) {
            is ClipboardReadResult.Success -> {
                viewModel.saveCapturedText(
                    text = result.text,
                    source = ClipboardCaptureHelper.SOURCE_FOREGROUND_CLIPBOARD
                )
            }

            ClipboardReadResult.SensitiveSkipped -> {
                viewModel.setStatusMessage("Skipped sensitive clipboard content (EXTRA_IS_SENSITIVE)")
            }

            ClipboardReadResult.Empty -> {
                if (manual) {
                    viewModel.setStatusMessage("Clipboard is empty or has no readable text")
                }
            }
        }
    }
}
