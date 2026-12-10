package com.smartclipboard.notes.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.smartclipboard.notes.ui.SmartNotesUiState
import com.smartclipboard.notes.ui.components.DeleteConfirmDialog
import com.smartclipboard.notes.ui.components.EditNoteDialog
import com.smartclipboard.notes.ui.components.EmptyStateView
import com.smartclipboard.notes.ui.components.FolderPickerDialog
import com.smartclipboard.notes.ui.components.ManageTagsDialog
import com.smartclipboard.notes.ui.components.formatNoteDate
import com.smartclipboard.notes.ui.theme.BrandPurpleLight
import com.smartclipboard.notes.ui.theme.LightBackground
import com.smartclipboard.notes.ui.theme.LightBorder
import com.smartclipboard.notes.ui.theme.LightSurface
import com.smartclipboard.notes.ui.theme.LightSurfaceVariant
import com.smartclipboard.notes.ui.theme.PinGold

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteDetailsScreen(
    noteId: Long,
    uiState: SmartNotesUiState,
    onBack: () -> Unit,
    onCopyMessage: (String) -> Unit,
    onTogglePin: (Long) -> Unit,
    onEditNote: (Long, String) -> Unit,
    onUpdateTags: (Long, String) -> Unit,
    onMoveNote: (Long, Long) -> Unit,
    onDeleteNote: (Long, () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val note = remember(uiState.allNotes, noteId) {
        uiState.allNotes.firstOrNull { it.id == noteId }
    }
    val folderName = remember(uiState.folders, note?.folderId) {
        uiState.folders.firstOrNull { it.id == note?.folderId }?.name ?: "Unknown"
    }
    val tags = remember(note?.tags) {
        note?.tagList() ?: emptyList()
    }

    var showEditDialog by remember { mutableStateOf(false) }
    var showTagsDialog by remember { mutableStateOf(false) }
    var showMoveDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = LightBackground,
        topBar = {
            TopAppBar(
                title = { Text("Note Details") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = LightBackground
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    if (note != null) {
                        IconButton(onClick = { onTogglePin(note.id) }) {
                            Icon(
                                imageVector = if (note.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                contentDescription = if (note.isPinned) "Unpin note" else "Pin note",
                                tint = if (note.isPinned) PinGold else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (note != null) {
                Surface(
                    color = LightSurface,
                    border = BorderStroke(1.dp, LightBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        NoteActionButton(
                            icon = Icons.Outlined.ContentCopy,
                            label = "Copy",
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("SaveIt Note", note.content))
                                onCopyMessage("Copied to clipboard")
                            }
                        )
                        NoteActionButton(
                            icon = Icons.Outlined.Edit,
                            label = "Edit",
                            onClick = { showEditDialog = true }
                        )
                        NoteActionButton(
                            icon = Icons.Outlined.Label,
                            label = "Tags",
                            onClick = { showTagsDialog = true }
                        )
                        NoteActionButton(
                            icon = Icons.AutoMirrored.Outlined.DriveFileMove,
                            label = "Move",
                            onClick = { showMoveDialog = true }
                        )
                        NoteActionButton(
                            icon = Icons.Outlined.Delete,
                            label = "Delete",
                            isDestructive = true,
                            onClick = { showDeleteDialog = true }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        if (note == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp)
            ) {
                EmptyStateView(
                    icon = Icons.Outlined.Description,
                    title = "Note not found",
                    subtitle = "This note may have been deleted.",
                    actionLabel = "Go Back",
                    onActionClick = onBack
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = LightSurface,
                    border = BorderStroke(1.dp, LightBorder),
                    shadowElevation = 1.dp
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = BrandPurpleLight
                            ) {
                                Text(
                                    text = folderName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = formatNoteDate(note.createdAt),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Source: ${note.source} • ${note.content.length} chars",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (tags.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                tags.forEach { tag ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = LightSurfaceVariant
                                    ) {
                                        Text(
                                            text = "#$tag",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 12.dp),
                            color = LightBorder
                        )

                        SelectionContainer {
                            Text(
                                text = note.content,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showEditDialog && note != null) {
        EditNoteDialog(
            initialContent = note.content,
            onDismiss = { showEditDialog = false },
            onConfirm = { newContent ->
                onEditNote(note.id, newContent)
                showEditDialog = false
            }
        )
    }

    if (showTagsDialog && note != null) {
        ManageTagsDialog(
            initialTags = note.tags,
            onDismiss = { showTagsDialog = false },
            onSave = { newTags ->
                onUpdateTags(note.id, newTags)
                showTagsDialog = false
            }
        )
    }

    if (showMoveDialog && note != null) {
        FolderPickerDialog(
            title = "Move Note to Folder",
            folders = uiState.folders,
            selectedFolderId = null,
            excludeFolderId = note.folderId,
            onDismiss = { showMoveDialog = false },
            onSelectFolder = { destination ->
                onMoveNote(note.id, destination.id)
                showMoveDialog = false
            }
        )
    }

    if (showDeleteDialog && note != null) {
        DeleteConfirmDialog(
            title = "Delete Note",
            message = "Delete this note permanently?",
            onDismiss = { showDeleteDialog = false },
            onConfirm = {
                showDeleteDialog = false
                onDeleteNote(note.id, onBack)
            }
        )
    }
}

@Composable
private fun NoteActionButton(
    icon: ImageVector,
    label: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val tint = if (isDestructive) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(21.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint
        )
    }
}
