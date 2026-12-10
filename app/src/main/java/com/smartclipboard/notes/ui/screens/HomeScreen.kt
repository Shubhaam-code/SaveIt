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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.sp
import com.smartclipboard.notes.data.FolderEntity
import com.smartclipboard.notes.ui.SmartNotesUiState
import com.smartclipboard.notes.ui.components.DeleteConfirmDialog
import com.smartclipboard.notes.ui.components.EmptyStateView
import com.smartclipboard.notes.ui.components.FolderNameDialog
import com.smartclipboard.notes.ui.components.FolderPickerDialog
import com.smartclipboard.notes.ui.theme.BrandPurple
import com.smartclipboard.notes.ui.theme.BrandPurpleBorder
import com.smartclipboard.notes.ui.theme.BrandPurpleContainer
import com.smartclipboard.notes.ui.theme.BrandPurpleLight
import com.smartclipboard.notes.ui.theme.ErrorContainerLight
import com.smartclipboard.notes.ui.theme.ErrorTextDark
import com.smartclipboard.notes.ui.theme.LightBackground
import com.smartclipboard.notes.ui.theme.LightBorder
import com.smartclipboard.notes.ui.theme.LightSurface
import com.smartclipboard.notes.ui.theme.LightSurfaceVariant
import com.smartclipboard.notes.util.DateFormatUtils

@Composable
fun HomeScreen(
    uiState: SmartNotesUiState,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onViewAllFolders: () -> Unit,
    onOpenFolder: (Long) -> Unit,
    onSetActiveFolder: (FolderEntity) -> Unit,
    onCreateFolder: (String, Boolean, Long?) -> Unit,
    onRenameFolder: (Long, String) -> Unit,
    onDeleteFolder: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var createAndMakeActive by remember { mutableStateOf(false) }
    var createSubfolderParent by remember { mutableStateOf<FolderEntity?>(null) }
    var showFolderPicker by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<FolderEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<FolderEntity?>(null) }

    val visibleMyFolders = remember(uiState.rootFolders) {
        uiState.rootFolders.take(2)
    }
    val folderRows = remember(visibleMyFolders) {
        visibleMyFolders.chunked(2)
    }
    val recentFolders = remember(uiState.recentFolders) {
        uiState.recentFolders.take(2)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = LightBackground,
        contentWindowInsets = WindowInsets(0)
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header: SaveIt logo + tagline + Settings button
                item {
                    SaveItHeader(
                        onOpenSettings = onOpenSettings
                    )
                }

                // Active Folder Card
                item {
                    ActiveFolderCard(
                        activeFolder = uiState.activeFolder,
                        activeFolderPath = uiState.activeFolder?.let {
                            uiState.folderPathMap[it.id] ?: it.name
                        },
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

                // My Folders Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "My Folders (${uiState.rootFolders.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .clickable {
                                    createAndMakeActive = uiState.activeFolder == null
                                    showCreateDialog = true
                                },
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
                }

                // Two-column Folder Grid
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
                    items(
                        items = folderRows,
                        key = { row -> "row_${row.first().id}" }
                    ) { rowFolders ->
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

                // Recent Folders Section
                if (recentFolders.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Recent Folders",
                                style = MaterialTheme.typography.titleMedium
                            )
                            TextButton(onClick = onViewAllFolders) {
                                Text(
                                    text = "View More",
                                    color = BrandPurple,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                    contentDescription = null,
                                    tint = BrandPurple,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    items(recentFolders, key = { "recent_${it.id}" }) { folder ->
                        val count = uiState.noteCountsByFolder[folder.id] ?: 0
                        val isActive = folder.id == uiState.activeFolder?.id
                        RecentFolderRowCard(
                            folder = folder,
                            noteCount = count,
                            isActive = isActive,
                            onClick = { onOpenFolder(folder.id) }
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
                onCreateFolder(name, createAndMakeActive, null)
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
private fun SaveItHeader(
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "SaveIt",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Capture • Organize • Learn",
                fontSize = 11.5.sp,
                letterSpacing = 0.2.sp,
                color = BrandPurple.copy(alpha = 0.78f),
                fontWeight = FontWeight.Medium
            )
        }

        Surface(
            modifier = Modifier.size(38.dp),
            shape = CircleShape,
            color = LightSurfaceVariant
        ) {
            IconButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Settings",
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

internal fun formatActiveFolderHierarchy(fullPath: String?): String? {
    val segments = fullPath
        ?.split(" / ")
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
        .orEmpty()
    if (segments.size <= 1) return null
    return if (segments.size <= 3) {
        segments.joinToString(" › ")
    } else {
        "${segments.first()} › … › ${segments[segments.size - 2]} › ${segments.last()}"
    }
}

@Composable
private fun ActiveFolderCard(
    activeFolder: FolderEntity?,
    activeFolderPath: String?,
    activeNoteCount: Int,
    autoCaptureEnabled: Boolean,
    hasAnyFolders: Boolean,
    onChangeFolder: () -> Unit
) {
    val isSelected = activeFolder != null
    val containerColor = if (isSelected) BrandPurpleContainer else ErrorContainerLight
    val borderColor = if (isSelected) BrandPurpleBorder else MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
    val hierarchyPath = remember(activeFolderPath) {
        formatActiveFolderHierarchy(activeFolderPath)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = LightSurface
                ) {
                    Text(
                        text = "ACTIVE FOLDER",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) BrandPurple else ErrorTextDark,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = LightSurface
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier.size(7.dp),
                            shape = CircleShape,
                            color = if (autoCaptureEnabled) BrandPurple else MaterialTheme.colorScheme.onSurfaceVariant
                        ) {}
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (autoCaptureEnabled) "Auto Capture ON" else "Auto Capture OFF",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = LightSurface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isSelected) BrandPurpleBorder else MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
                    )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Folder,
                            contentDescription = null,
                            tint = if (isSelected) BrandPurple else ErrorTextDark,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeFolder?.name ?: "No Active Folder Selected",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else ErrorTextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isSelected && hierarchyPath != null) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = hierarchyPath,
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandPurple.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isSelected) {
                            "$activeNoteCount ${if (activeNoteCount == 1) "note" else "notes"} saved"
                        } else {
                            "Select or create a folder to enable clipboard saving"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isSelected) MaterialTheme.colorScheme.onSurfaceVariant else ErrorTextDark,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onChangeFolder,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandPurple,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Outlined.Sync,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        isSelected -> "Change Folder"
                        hasAnyFolders -> "Select Folder"
                        else -> "Create Folder"
                    },
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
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
                Text(
                    text = "$noteCount ${if (noteCount == 1) "note" else "notes"}",
                    style = MaterialTheme.typography.bodySmall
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

@Composable
private fun RecentFolderRowCard(
    folder: FolderEntity,
    noteCount: Int,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val openedText = remember(folder.lastOpenedAt, folder.createdAt) {
        DateFormatUtils.formatOpenedDate(folder.lastOpenedAt, folder.createdAt)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = LightSurface,
        border = BorderStroke(1.dp, LightBorder),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.Folder,
                    contentDescription = null,
                    tint = if (isActive) BrandPurple else Color(0xFFA09CB0),
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = folder.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$openedText • $noteCount ${if (noteCount == 1) "note" else "notes"}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
