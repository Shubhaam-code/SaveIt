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
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smartclipboard.notes.data.FolderEntity
import com.smartclipboard.notes.ui.SmartNotesUiState
import com.smartclipboard.notes.ui.components.DeleteConfirmDialog
import com.smartclipboard.notes.ui.components.EmptyStateView
import com.smartclipboard.notes.ui.components.FolderNameDialog
import com.smartclipboard.notes.ui.theme.BrandPurple
import com.smartclipboard.notes.ui.theme.BrandPurpleLight
import com.smartclipboard.notes.ui.theme.LightBackground
import com.smartclipboard.notes.ui.theme.LightBorder
import com.smartclipboard.notes.ui.theme.LightSurface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoldersScreen(
    uiState: SmartNotesUiState,
    onOpenFolder: (Long) -> Unit,
    onSetActiveFolder: (FolderEntity) -> Unit,
    onCreateFolder: (String, Boolean, Long?) -> Unit,
    onRenameFolder: (Long, String) -> Unit,
    onDeleteFolder: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var createSubfolderParent by remember { mutableStateOf<FolderEntity?>(null) }
    var renameTarget by remember { mutableStateOf<FolderEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<FolderEntity?>(null) }

    val folderRows = remember(uiState.rootFolders) {
        uiState.rootFolders.chunked(2)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = LightBackground,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Folders (${uiState.rootFolders.size})",
                        fontWeight = FontWeight.Bold
                    )
                },
                windowInsets = WindowInsets(0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = LightBackground
                ),
                actions = {
                    Surface(
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { showCreateDialog = true },
                        shape = RoundedCornerShape(20.dp),
                        color = BrandPurpleLight
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                tint = BrandPurple,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Create Folder",
                                style = MaterialTheme.typography.labelMedium,
                                color = BrandPurple,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (uiState.folders.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp)
            ) {
                EmptyStateView(
                    icon = Icons.Outlined.CreateNewFolder,
                    title = "No folders yet",
                    subtitle = "Create a folder to organize and auto-save your copied notes.",
                    actionLabel = "Create Folder",
                    onActionClick = { showCreateDialog = true }
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = folderRows,
                    key = { row -> "all_row_${row.first().id}" }
                ) { rowFolders ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowFolders.forEach { folder ->
                            val isActive = folder.id == uiState.activeFolder?.id
                            val count = uiState.noteCountsByFolder[folder.id] ?: 0
                            val subCount = uiState.subfolderCountsByFolder[folder.id] ?: 0
                            AllFoldersGridCard(
                                folder = folder,
                                noteCount = count,
                                subfolderCount = subCount,
                                isActive = isActive,
                                onClick = { onOpenFolder(folder.id) },
                                onCreateSubfolder = { createSubfolderParent = folder },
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
        }
    }

    if (showCreateDialog) {
        FolderNameDialog(
            title = "Create Folder",
            initialName = "",
            confirmLabel = "Create",
            onDismiss = { showCreateDialog = false },
            onConfirm = { name ->
                onCreateFolder(name, uiState.activeFolder == null, null)
                showCreateDialog = false
            }
        )
    }

    createSubfolderParent?.let { parent ->
        FolderNameDialog(
            title = "Create Subfolder in ${parent.name}",
            initialName = "",
            confirmLabel = "Create",
            onDismiss = { createSubfolderParent = null },
            onConfirm = { name ->
                onCreateFolder(name, false, parent.id)
                createSubfolderParent = null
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
        val subCount = uiState.subfolderCountsByFolder[target.id] ?: 0
        val message = if (count > 0 || subCount > 0) {
            "Delete \"${target.name}\" and all subfolders and notes inside it?"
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
private fun AllFoldersGridCard(
    folder: FolderEntity,
    noteCount: Int,
    subfolderCount: Int,
    isActive: Boolean,
    onClick: () -> Unit,
    onCreateSubfolder: () -> Unit,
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
            color = if (isActive) BrandPurple else LightBorder
        ),
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Icon(
                    imageVector = Icons.Filled.Folder,
                    contentDescription = null,
                    tint = if (isActive) BrandPurple else Color(0xFFA09CB0),
                    modifier = Modifier.size(30.dp)
                )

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
                        onDismissRequest = { menuExpanded = false },
                        containerColor = LightSurface
                    ) {
                        DropdownMenuItem(
                            text = { Text("Open") },
                            onClick = {
                                menuExpanded = false
                                onClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Create Subfolder") },
                            onClick = {
                                menuExpanded = false
                                onCreateSubfolder()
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
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val countSummary = buildString {
                    append("$noteCount ${if (noteCount == 1) "note" else "notes"}")
                    if (subfolderCount > 0) {
                        append(" • $subfolderCount sub")
                    }
                    if (isActive) {
                        append(" • Active")
                    }
                }
                Text(
                    text = countSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isActive) BrandPurple else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
