package com.smartclipboard.notes.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smartclipboard.notes.data.FolderEntity
import com.smartclipboard.notes.ui.SmartNotesUiState
import com.smartclipboard.notes.ui.components.DeleteConfirmDialog
import com.smartclipboard.notes.ui.components.EmptyStateView
import com.smartclipboard.notes.ui.components.FolderNameDialog
import com.smartclipboard.notes.ui.components.FolderPickerDialog
import com.smartclipboard.notes.ui.components.NoteListCard
import com.smartclipboard.notes.ui.theme.BrandBlueBorder
import com.smartclipboard.notes.ui.theme.BrandBlueLight
import com.smartclipboard.notes.ui.theme.ErrorContainerLight
import com.smartclipboard.notes.ui.theme.ErrorTextDark
import com.smartclipboard.notes.ui.theme.LightBackground
import com.smartclipboard.notes.ui.theme.LightBorder
import com.smartclipboard.notes.ui.theme.LightSurface
import com.smartclipboard.notes.ui.theme.LightSurfaceVariant
import com.smartclipboard.notes.ui.theme.SuccessContainerLight
import com.smartclipboard.notes.ui.theme.SuccessGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: SmartNotesUiState,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFolder: (Long) -> Unit,
    onOpenNote: (Long) -> Unit,
    onSetActiveFolder: (FolderEntity) -> Unit,
    onCreateFolder: (String, Boolean) -> Unit,
    onRenameFolder: (Long, String) -> Unit,
    onDeleteFolder: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var createAndMakeActive by remember { mutableStateOf(false) }
    var showFolderPicker by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<FolderEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<FolderEntity?>(null) }

    val folderNamesById = remember(uiState.folders) {
        uiState.folders.associate { it.id to it.name }
    }
    val folderRows = remember(uiState.folders) {
        uiState.folders.chunked(2)
    }
    val recentNotes = remember(uiState.allNotes) {
        uiState.allNotes.take(10)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = LightBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Smart Notes",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = LightBackground
                ),
                actions = {
                    IconButton(onClick = onOpenSearch) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search notes and folders"
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Settings"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // B. Active Folder Card
                item {
                    ActiveFolderCard(
                        activeFolder = uiState.activeFolder,
                        activeNoteCount = uiState.activeFolder?.let {
                            uiState.noteCountsByFolder[it.id] ?: 0
                        } ?: 0,
                        autoCaptureEnabled = uiState.autoCaptureEnabled,
                        hasAnyFolders = uiState.folders.isNotEmpty(),
                        onChangeFolder = {
                            if (uiState.folders.isEmpty()) {
                                createAndMakeActive = true
                                showCreateDialog = true
                            } else {
                                showFolderPicker = true
                            }
                        }
                    )
                }

                // C. My Folders Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "My Folders (${uiState.folders.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        TextButton(
                            onClick = {
                                createAndMakeActive = uiState.activeFolder == null
                                showCreateDialog = true
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Create Folder")
                        }
                    }
                }

                // C. Two-column Folder Grid
                if (uiState.folders.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Outlined.CreateNewFolder,
                            title = "No folders yet",
                            subtitle = "Create a folder to organize and auto-save your copied notes.",
                            actionLabel = "Create Folder",
                            onActionClick = {
                                createAndMakeActive = true
                                showCreateDialog = true
                            }
                        )
                    }
                } else {
                    items(folderRows) { rowFolders ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowFolders.forEach { folder ->
                                FolderGridCard(
                                    folder = folder,
                                    noteCount = uiState.noteCountsByFolder[folder.id] ?: 0,
                                    isActive = folder.id == uiState.activeFolder?.id,
                                    onClick = { onOpenFolder(folder.id) },
                                    onSetActive = { onSetActiveFolder(folder) },
                                    onRename = { renameTarget = folder },
                                    onDelete = { deleteTarget = folder },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowFolders.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // D. Recent Notes Header
                item {
                    Text(
                        text = "Recent Notes",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                if (recentNotes.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Outlined.ContentPaste,
                            title = "No saved notes yet",
                            subtitle = "Select text and tap 'Save to Smart Notes', Share to Smart Notes, or copy text and open the app."
                        )
                    }
                } else {
                    items(recentNotes, key = { it.id }) { note ->
                        NoteListCard(
                            note = note,
                            folderName = folderNamesById[note.folderId] ?: "Unknown",
                            onClick = { onOpenNote(note.id) }
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        FolderNameDialog(
            title = "Create Folder",
            initialName = "",
            confirmLabel = "Create",
            onDismiss = { showCreateDialog = false },
            onConfirm = { name ->
                onCreateFolder(name, createAndMakeActive)
                showCreateDialog = false
            }
        )
    }

    if (showFolderPicker) {
        FolderPickerDialog(
            title = "Select Active Folder",
            folders = uiState.folders,
            selectedFolderId = uiState.activeFolder?.id,
            onDismiss = { showFolderPicker = false },
            onSelectFolder = onSetActiveFolder,
            onCreateNewFolder = {
                createAndMakeActive = true
                showCreateDialog = true
            }
        )
    }

    renameTarget?.let { target ->
        FolderNameDialog(
            title = "Rename Folder",
            initialName = target.name,
            confirmLabel = "Rename",
            onDismiss = { renameTarget = null },
            onConfirm = { newName ->
                onRenameFolder(target.id, newName)
                renameTarget = null
            }
        )
    }

    deleteTarget?.let { target ->
        val count = uiState.noteCountsByFolder[target.id] ?: 0
        val message = if (count > 0) {
            "\"${target.name}\" contains $count note(s). Move or delete its notes before deleting this folder."
        } else {
            "Delete empty folder \"${target.name}\"?"
        }
        DeleteConfirmDialog(
            title = "Delete Folder",
            message = message,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                onDeleteFolder(target.id)
                deleteTarget = null
            }
        )
    }
}

@Composable
private fun ActiveFolderCard(
    activeFolder: FolderEntity?,
    activeNoteCount: Int,
    autoCaptureEnabled: Boolean,
    hasAnyFolders: Boolean,
    onChangeFolder: () -> Unit
) {
    val isSelected = activeFolder != null
    val containerColor = if (isSelected) BrandBlueLight else ErrorContainerLight
    val borderColor = if (isSelected) BrandBlueBorder else MaterialTheme.colorScheme.error.copy(alpha = 0.35f)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "ACTIVE FOLDER",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else ErrorTextDark,
                    fontWeight = FontWeight.SemiBold
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (autoCaptureEnabled) SuccessContainerLight else LightSurfaceVariant
                ) {
                    Text(
                        text = if (autoCaptureEnabled) "Auto Capture ON" else "Auto Capture OFF",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (autoCaptureEnabled) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (activeFolder != null) {
                Text(
                    text = activeFolder.name,
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$activeNoteCount ${if (activeNoteCount == 1) "note" else "notes"} saved",
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                Text(
                    text = "No Active Folder Selected",
                    style = MaterialTheme.typography.titleLarge,
                    color = ErrorTextDark
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Select or create a folder so captured clipboard notes have a destination.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ErrorTextDark
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (isSelected) {
                OutlinedButton(
                    onClick = onChangeFolder,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SwapHoriz,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Change Folder")
                }
            } else {
                Button(
                    onClick = onChangeFolder,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(if (hasAnyFolders) "Select Folder" else "Create Folder")
                }
            }
        }
    }
}

@Composable
private fun FolderGridCard(
    folder: FolderEntity,
    noteCount: Int,
    isActive: Boolean,
    onClick: () -> Unit,
    onSetActive: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = LightSurface,
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) MaterialTheme.colorScheme.primary else LightBorder
        ),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isActive) BrandBlueLight else LightSurfaceVariant
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Folder,
                        contentDescription = null,
                        tint = if (isActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp)
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = "Folder options",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Open") },
                            onClick = {
                                menuExpanded = false
                                onClick()
                            }
                        )
                        if (!isActive) {
                            DropdownMenuItem(
                                text = { Text("Set as Active") },
                                onClick = {
                                    menuExpanded = false
                                    onSetActive()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Rename") },
                            onClick = {
                                menuExpanded = false
                                onRename()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "Delete",
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = folder.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = "$noteCount ${if (noteCount == 1) "note" else "notes"}",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
