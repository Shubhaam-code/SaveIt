package com.smartclipboard.notes.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smartclipboard.notes.data.FolderEntity
import com.smartclipboard.notes.data.NoteEntity
import com.smartclipboard.notes.ui.SmartNotesUiState
import com.smartclipboard.notes.ui.components.DeleteConfirmDialog
import com.smartclipboard.notes.ui.components.EditNoteDialog
import com.smartclipboard.notes.ui.components.EmptyStateView
import com.smartclipboard.notes.ui.components.FolderPickerDialog
import com.smartclipboard.notes.ui.components.NoteListCard
import com.smartclipboard.notes.ui.theme.BrandBlueLight
import com.smartclipboard.notes.ui.theme.LightBackground
import com.smartclipboard.notes.ui.theme.LightBorder
import com.smartclipboard.notes.ui.theme.LightSurface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderDetailsScreen(
    folderId: Long,
    uiState: SmartNotesUiState,
    onBack: () -> Unit,
    onSetActiveFolder: (FolderEntity) -> Unit,
    onOpenNote: (Long) -> Unit,
    onEditNote: (Long, String) -> Unit,
    onMoveNote: (Long, Long) -> Unit,
    onDeleteNote: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val folder = remember(uiState.folders, folderId) {
        uiState.folders.firstOrNull { it.id == folderId }
    }
    val folderNotes = remember(uiState.allNotes, folderId) {
        uiState.allNotes.filter { it.folderId == folderId }
    }
    val isActive = uiState.activeFolder?.id == folderId

    var query by remember { mutableStateOf("") }
    val filteredNotes = remember(folderNotes, query) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) folderNotes
        else folderNotes.filter { it.content.contains(trimmed, ignoreCase = true) }
    }

    var editTarget by remember { mutableStateOf<NoteEntity?>(null) }
    var moveTarget by remember { mutableStateOf<NoteEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<NoteEntity?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = LightBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = folder?.name ?: "Folder",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${folderNotes.size} ${if (folderNotes.size == 1) "note" else "notes"}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                },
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
                    if (folder != null) {
                        if (isActive) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = BrandBlueLight,
                                modifier = Modifier.padding(end = 12.dp)
                            ) {
                                Text(
                                    text = "Active",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        } else {
                            FilledTonalButton(
                                onClick = { onSetActiveFolder(folder) },
                                modifier = Modifier.padding(end = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Set Active")
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (folder == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp)
            ) {
                EmptyStateView(
                    icon = Icons.Outlined.Description,
                    title = "Folder not found",
                    subtitle = "This folder may have been deleted.",
                    actionLabel = "Go Back",
                    onActionClick = onBack
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search in ${folder.name}...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(
                                    imageVector = Icons.Outlined.Clear,
                                    contentDescription = "Clear search"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = LightSurface,
                        unfocusedContainerColor = LightSurface,
                        unfocusedBorderColor = LightBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (filteredNotes.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Outlined.Description,
                        title = if (query.isBlank()) "No notes in ${folder.name}" else "No matching notes",
                        subtitle = if (query.isBlank()) {
                            if (isActive) {
                                "This folder is active. Copied text will appear here."
                            } else {
                                "Tap 'Set Active' above to save new clipboard notes into this folder."
                            }
                        } else {
                            "Try a different search keyword."
                        }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredNotes, key = { it.id }) { note ->
                            NoteListCard(
                                note = note,
                                folderName = folder.name,
                                onClick = { onOpenNote(note.id) },
                                onEdit = { editTarget = note },
                                onMove = { moveTarget = note },
                                onDelete = { deleteTarget = note }
                            )
                        }
                    }
                }
            }
        }
    }

    editTarget?.let { target ->
        EditNoteDialog(
            initialContent = target.content,
            onDismiss = { editTarget = null },
            onConfirm = { newContent ->
                onEditNote(target.id, newContent)
                editTarget = null
            }
        )
    }

    moveTarget?.let { target ->
        FolderPickerDialog(
            title = "Move Note to Folder",
            folders = uiState.folders,
            selectedFolderId = null,
            excludeFolderId = target.folderId,
            onDismiss = { moveTarget = null },
            onSelectFolder = { destination ->
                onMoveNote(target.id, destination.id)
                moveTarget = null
            }
        )
    }

    deleteTarget?.let { target ->
        DeleteConfirmDialog(
            title = "Delete Note",
            message = "Delete this note permanently?",
            onDismiss = { deleteTarget = null },
            onConfirm = {
                onDeleteNote(target.id)
                deleteTarget = null
            }
        )
    }
}
