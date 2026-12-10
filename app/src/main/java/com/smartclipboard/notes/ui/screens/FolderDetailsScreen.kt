package com.smartclipboard.notes.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smartclipboard.notes.data.FolderEntity
import com.smartclipboard.notes.data.NoteEntity
import com.smartclipboard.notes.ui.SmartNotesUiState
import com.smartclipboard.notes.ui.components.AddNoteDialog
import com.smartclipboard.notes.ui.components.DeleteConfirmDialog
import com.smartclipboard.notes.ui.components.EditNoteDialog
import com.smartclipboard.notes.ui.components.EmptyStateView
import com.smartclipboard.notes.ui.components.NoteListCard
import com.smartclipboard.notes.ui.theme.BrandPurple
import com.smartclipboard.notes.ui.theme.BrandPurpleLight
import com.smartclipboard.notes.ui.theme.LightBackground
import com.smartclipboard.notes.ui.theme.LightBorder
import com.smartclipboard.notes.ui.theme.LightSurface

private enum class FolderFilterMode {
    ALL, PINNED
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderDetailsScreen(
    folderId: Long,
    uiState: SmartNotesUiState,
    onBack: () -> Unit,
    onFolderOpened: (Long) -> Unit,
    onSetActiveFolder: (FolderEntity) -> Unit,
    onOpenNote: (Long) -> Unit,
    onAddNote: (Long, String) -> Unit,
    onTogglePinNote: (Long) -> Unit,
    onEditNote: (Long, String) -> Unit,
    onDeleteNote: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(folderId) {
        onFolderOpened(folderId)
    }

    val folder = remember(uiState.folders, folderId) {
        uiState.folders.firstOrNull { it.id == folderId }
    }
    val folderNotes = remember(uiState.allNotes, folderId) {
        uiState.allNotes.filter { it.folderId == folderId }
    }
    val pinnedCount = remember(folderNotes) {
        folderNotes.count { it.isPinned }
    }
    val isActive = uiState.activeFolder?.id == folderId

    var query by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(FolderFilterMode.ALL) }

    val filteredNotes = remember(folderNotes, query, filterMode) {
        val trimmed = query.trim()
        folderNotes.filter { note ->
            val matchesSearch = trimmed.isEmpty() ||
                note.content.contains(trimmed, ignoreCase = true)

            val matchesFilter = when (filterMode) {
                FolderFilterMode.ALL -> true
                FolderFilterMode.PINNED -> note.isPinned
            }
            matchesSearch && matchesFilter
        }
    }

    var showAddNoteDialog by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<NoteEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<NoteEntity?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = LightBackground,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = folder?.name ?: "Folder",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${folderNotes.size} ${if (folderNotes.size == 1) "note" else "notes"}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                },
                windowInsets = WindowInsets(0),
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
                        Surface(
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .clickable(enabled = !isActive) { onSetActiveFolder(folder) },
                            shape = RoundedCornerShape(20.dp),
                            color = if (isActive) BrandPurpleLight else LightSurface,
                            border = if (isActive) null else BorderStroke(1.dp, LightBorder)
                        ) {
                            Text(
                                text = if (isActive) "Active" else "Set Active",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isActive) BrandPurple else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            )
        },
        floatingActionButtonPosition = FabPosition.Center,
        floatingActionButton = {
            if (folder != null) {
                ExtendedFloatingActionButton(
                    onClick = { showAddNoteDialog = true },
                    containerColor = BrandPurple,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Add Note",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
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
                    shape = RoundedCornerShape(28.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = LightSurface,
                        unfocusedContainerColor = LightSurface,
                        unfocusedBorderColor = LightBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Filter Chips: All, Pinned
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filterMode == FolderFilterMode.ALL,
                        onClick = { filterMode = FolderFilterMode.ALL },
                        label = { Text("All (${folderNotes.size})") },
                        shape = RoundedCornerShape(20.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandPurple,
                            selectedLabelColor = Color.White,
                            containerColor = LightSurface
                        )
                    )
                    FilterChip(
                        selected = filterMode == FolderFilterMode.PINNED,
                        onClick = { filterMode = FolderFilterMode.PINNED },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.PushPin,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Pinned ($pinnedCount)") },
                        shape = RoundedCornerShape(20.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandPurple,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White,
                            containerColor = LightSurface
                        )
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (filteredNotes.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        EmptyStateView(
                            icon = Icons.Outlined.Description,
                            title = when {
                                query.isNotBlank() -> "No matching notes"
                                filterMode == FolderFilterMode.PINNED -> "No pinned notes"
                                else -> "No notes in ${folder.name}"
                            },
                            subtitle = when {
                                query.isNotBlank() -> "Try a different search keyword."
                                filterMode == FolderFilterMode.PINNED -> "Pin important notes from their three-dot menu."
                                isActive -> "This folder is active. Copied text will appear here, or tap + Add Note below."
                                else -> "Tap 'Set Active' above for clipboard capture, or tap + Add Note below."
                            }
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredNotes, key = { it.id }) { note ->
                            NoteListCard(
                                note = note,
                                folderName = folder.name,
                                onClick = { onOpenNote(note.id) },
                                onTogglePin = { onTogglePinNote(note.id) },
                                onEdit = { editTarget = note },
                                onDelete = { deleteTarget = note }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddNoteDialog && folder != null) {
        AddNoteDialog(
            folderName = folder.name,
            onDismiss = { showAddNoteDialog = false },
            onSave = { content ->
                onAddNote(folder.id, content)
                showAddNoteDialog = false
            }
        )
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
