package com.smartclipboard.notes

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import com.smartclipboard.notes.data.ClipboardCaptureHelper
import com.smartclipboard.notes.data.ClipboardReadResult
import com.smartclipboard.notes.navigation.AppNavigation
import com.smartclipboard.notes.ui.SmartNotesViewModel
import com.smartclipboard.notes.ui.theme.BrandPurpleDark
import com.smartclipboard.notes.ui.theme.LightBackground
import com.smartclipboard.notes.ui.theme.SmartClipboardNotesTheme
import com.smartclipboard.notes.ui.theme.TextSecondary
import kotlinx.coroutines.delay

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

    // Only auto-check clipboard when entering/returning to the app, not when closing in-app dialogs.
    private var shouldCheckClipboardOnFocus = true

    override fun onStart() {
        super.onStart()
        shouldCheckClipboardOnFocus = true
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            )
        )

        val launchedFromCaptureIntent = ClipboardCaptureHelper.extractIntentText(intent) != null
        handleIncomingIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsState()
            var showBrandedSplash by rememberSaveable { mutableStateOf(!launchedFromCaptureIntent) }

            LaunchedEffect(showBrandedSplash) {
                if (showBrandedSplash) {
                    delay(450)
                    showBrandedSplash = false
                }
            }

            SmartClipboardNotesTheme {
                SideEffect {
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    controller.isAppearanceLightStatusBars = true
                    controller.isAppearanceLightNavigationBars = true
                }
                Crossfade(
                    targetState = showBrandedSplash,
                    animationSpec = tween(durationMillis = 220),
                    label = "splash_crossfade"
                ) { isSplash ->
                    if (isSplash) {
                        SaveItSplashScreen()
                    } else {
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
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && shouldCheckClipboardOnFocus) {
            shouldCheckClipboardOnFocus = false
            if (viewModel.uiState.value.autoCaptureEnabled) {
                captureFromForegroundClipboard(manual = false)
            }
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
                    source = ClipboardCaptureHelper.SOURCE_FOREGROUND_CLIPBOARD,
                    showDuplicateMessage = manual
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

@Composable
private fun SaveItSplashScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LightBackground),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.saveit_splash_logo),
            contentDescription = "SaveIt official logo",
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(132.dp)
        )
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = "SaveIt",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = BrandPurpleDark
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Capture • Organize • Learn",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
    }
}
