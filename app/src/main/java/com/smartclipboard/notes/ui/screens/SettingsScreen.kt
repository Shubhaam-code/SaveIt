package com.smartclipboard.notes.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smartclipboard.notes.R
import com.smartclipboard.notes.data.FolderEntity
import com.smartclipboard.notes.data.LocalStorageManager
import com.smartclipboard.notes.ui.SmartNotesUiState
import com.smartclipboard.notes.ui.components.FolderNameDialog
import com.smartclipboard.notes.ui.components.FolderPickerDialog
import com.smartclipboard.notes.ui.theme.BrandPurple
import com.smartclipboard.notes.ui.theme.BrandPurpleBorder
import com.smartclipboard.notes.ui.theme.LightBackground
import com.smartclipboard.notes.ui.theme.LightBorder
import com.smartclipboard.notes.ui.theme.LightSurface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: SmartNotesUiState,
    onToggleAutoCapture: (Boolean) -> Unit,
    onSetActiveFolder: (FolderEntity) -> Unit,
    onCreateFolder: (String, Boolean) -> Unit,
    onManualReadClipboard: () -> Unit,
    onCleanStorage: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showFolderPicker by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = LightBackground,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                windowInsets = WindowInsets(0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = LightBackground
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SettingsSectionCard(title = "Auto Capture") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Foreground Auto Capture",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Automatically saves eligible clipboard text when SaveIt gains window focus.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(
                            checked = uiState.autoCaptureEnabled,
                            onCheckedChange = onToggleAutoCapture
                        )
                    }
                }
            }

            item {
                SettingsSectionCard(title = "Active Folder") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = uiState.activeFolder?.let {
                                    uiState.folderPathMap[it.id] ?: it.name
                                } ?: "None selected",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "New captured notes are saved to this folder.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        TextButton(onClick = { showFolderPicker = true }) {
                            Text("Change")
                        }
                    }
                }
            }

            item {
                SettingsSectionCard(title = "Clipboard Capture & Privacy") {
                    Text(
                        text = "• Android 10+ Compliance: Clipboard is read only when SaveIt has window focus—never silently in the background.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "• Supported Fallback Actions: Select text in any app and tap 'Save to SaveIt' (ACTION_PROCESS_TEXT) or use Share (ACTION_SEND).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "• Sensitive Data Protection: Clips marked sensitive by the OS (passwords/OTPs on Android 13+) are automatically skipped.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "• Duplicate Detection: Identical text is skipped within the same folder while still allowed in different folders.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onManualReadClipboard,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Read Clipboard Now")
                    }
                }
            }

            item {
                SettingsSectionCard(title = "About SaveIt") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.saveit_logo),
                            contentDescription = "SaveIt logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "SaveIt",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Capture • Organize • Learn",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandPurple.copy(alpha = 0.8f)
                            )
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = LightBorder
                    )
                    InfoRow(label = "Application", value = "SaveIt")
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = LightBorder
                    )
                    InfoRow(label = "Version", value = "1.0.0")
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = LightBorder
                    )
                    InfoRow(label = "Storage", value = "Local Room Database (No Internet)")
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = LightBorder
                    )
                    InfoRow(
                        label = "Saved Data",
                        value = "${uiState.folders.size} folders • ${uiState.allNotes.size} notes"
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = LightBorder
                    )
                    InfoRow(
                        label = "Local Storage Used",
                        value = LocalStorageManager.formatBytes(uiState.storageUsage.totalBytes)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onCleanStorage,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Clean Up Unused Storage")
                    }
                }
            }
        }
    }

    if (showFolderPicker) {
        FolderPickerDialog(
            title = "Select Active Folder",
            folders = uiState.folders,
            selectedFolderId = uiState.activeFolder?.id,
            onDismiss = { showFolderPicker = false },
            onSelectFolder = onSetActiveFolder,
            onCreateNewFolder = { showCreateDialog = true }
        )
    }

    if (showCreateDialog) {
        FolderNameDialog(
            title = "Create Folder",
            initialName = "",
            confirmLabel = "Create",
            onDismiss = { showCreateDialog = false },
            onConfirm = { name ->
                onCreateFolder(name, true)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = LightSurface,
        border = BorderStroke(1.dp, LightBorder),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
