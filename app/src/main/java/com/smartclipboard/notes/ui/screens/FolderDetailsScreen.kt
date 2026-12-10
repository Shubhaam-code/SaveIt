package com.smartclipboard.notes.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smartclipboard.notes.data.FolderEntity
import com.smartclipboard.notes.data.NoteEntity
import com.smartclipboard.notes.ui.SmartNotesUiState
import com.smartclipboard.notes.ui.components.DeleteConfirmDialog
import com.smartclipboard.notes.ui.components.EditNoteDialog
import com.smartclipboard.notes.ui.components.EmptyStateView
import com.smartclipboard.notes.ui.components.FolderNameDialog
import com.smartclipboard.notes.ui.components.FolderPickerDialog
import com.smartclipboard.notes.ui.components.NoteListCard
import com.smartclipboard.notes.ui.components.TopicEditorDialog
import com.smartclipboard.notes.ui.theme.BrandPurple
import com.smartclipboard.notes.ui.theme.BrandPurpleBorder
import com.smartclipboard.notes.ui.theme.BrandPurpleContainer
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
    onOpenFolder: (Long) -> Unit,
    onSetActiveFolder: (FolderEntity) -> Unit,
    onCreateSubfolder: (name: String, parentFolderId: Long) -> Unit,
    onRenameFolder: (Long, String) -> Unit,
    onDeleteFolder: (Long) -> Unit,
    onOpenNote: (Long) -> Unit,
    onCreateNote: (folderId: Long, title: String, content: String, topic: String) -> Unit,
    onTogglePinNote: (Long) -> Unit,
    onEditNote: (noteId: Long, title: String, content: String, topic: String) -> Unit,
    onDeleteNote: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(folderId) {
        onFolderOpened(folderId)
    }

    val folderById = remember(uiState.folders) {
        uiState.folders.associateBy { it.id }
    }
    val folder = folderById[folderId]

    val breadcrumbs = remember(folder, folderById) {
        val chain = mutableListOf<FolderEntity>()
        var cursor = folder
        var guard = 0
        while (cursor != null && guard < 32) {
            chain.add(cursor)
            cursor = cursor.parentFolderId?.let { folderById[it] }
            guard++
        }
        chain.reversed()
    }

    val childFolders = remember(uiState.folders, folderId) {
        uiState.folders.filter { it.parentFolderId == folderId }
    }
    val childFolderRows = remember(childFolders) {
        childFolders.chunked(2)
    }

    val folderNotes = remember(uiState.allNotes, folderId) {
        uiState.allNotes.filter { it.folderId == folderId }
    }
    val pinnedCount = remember(folderNotes) {
        folderNotes.count { it.isPinned }
    }
    val isActive = uiState.activeFolder?.id == folderId

    var filterMode by remember { mutableStateOf(FolderFilterMode.ALL) }

    val filteredNotes = remember(folderNotes, filterMode) {
        when (filterMode) {
            FolderFilterMode.ALL -> folderNotes
            FolderFilterMode.PINNED -> folderNotes.filter { it.isPinned }
        }
    }

    var showCreateSubfolderDialog by remember { mutableStateOf(false) }
    var showSelectSubfolderDialog by remember { mutableStateOf(false) }
    var createNestedParent by remember { mutableStateOf<FolderEntity?>(null) }
    var renameFolderTarget by remember { mutableStateOf<FolderEntity?>(null) }
    var deleteFolderTarget by remember { mutableStateOf<FolderEntity?>(null) }

    var topicTarget by remember { mutableStateOf<NoteEntity?>(null) }
    var editNoteTarget by remember { mutableStateOf<NoteEntity?>(null) }
    var deleteNoteTarget by remember { mutableStateOf<NoteEntity?>(null) }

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
                        val subtitle = buildString {
                            if (childFolders.isNotEmpty()) {
                                append("${childFolders.size} ${if (childFolders.size == 1) "subfolder" else "subfolders"}")
                                append(" • ")
                            }
                            append("${folderNotes.size} ${if (folderNotes.size == 1) "note" else "notes"}")
                        }
                        Text(
                            text = subtitle,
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Breadcrumb bar when inside a nested hierarchy (or always clear path)
                if (breadcrumbs.size > 1) {
                    item {
                        BreadcrumbBar(
                            breadcrumbs = breadcrumbs,
                            currentFolderId = folderId,
                            onNavigateFolder = onOpenFolder
                        )
                    }
                }

                // Action Row: Create Subfolder & Select Subfolder
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showCreateSubfolderDialog = true },
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CreateNewFolder,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Create Subfolder",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (childFolders.isNotEmpty()) {
                            Button(
                                onClick = { showSelectSubfolderDialog = true },
                                shape = RoundedCornerShape(20.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BrandPurple,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Select Subfolder",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Helpful tip for saving copied text into a specific subfolder
                if (childFolders.isNotEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = BrandPurpleContainer,
                            border = BorderStroke(1.dp, BrandPurpleBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = BrandPurple,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Select a subfolder as Active to save copied text directly inside that specific subfolder.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Immediate Child Folders section (if any)
                if (childFolders.isNotEmpty()) {
                    item {
                        Text(
                            text = "Subfolders (${childFolders.size})",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    items(
                        items = childFolderRows,
                        key = { row -> "sub_row_${row.first().id}" }
                    ) { rowFolders ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowFolders.forEach { child ->
                                val childNotes = uiState.noteCountsByFolder[child.id] ?: 0
                                val childSubs = uiState.subfolderCountsByFolder[child.id] ?: 0
                                val isChildActive = child.id == uiState.activeFolder?.id
                                SubfolderGridCard(
                                    folder = child,
                                    noteCount = childNotes,
                                    subfolderCount = childSubs,
                                    isActive = isChildActive,
                                    onClick = { onOpenFolder(child.id) },
                                    onCreateSubfolder = { createNestedParent = child },
                                    onSetActive = { onSetActiveFolder(child) },
                                    onRename = { renameFolderTarget = child },
                                    onDelete = { deleteFolderTarget = child },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowFolders.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Notes section header when both subfolders & notes exist
                if (childFolders.isNotEmpty()) {
                    item {
                        Text(
                            text = "Notes (${folderNotes.size})",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }

                // Filter Chips: All, Pinned
                item {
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
                }

                if (filteredNotes.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Outlined.Description,
                            title = if (filterMode == FolderFilterMode.PINNED) {
                                "No pinned notes"
                            } else {
                                "No notes in ${folder.name}"
                            },
                            subtitle = when {
                                filterMode == FolderFilterMode.PINNED -> "Pin important notes from their three-dot menu."
                                isActive -> "This folder is active. Copied text will save here automatically."
                                else -> "Tap 'Set Active' or select a subfolder to save copied text."
                            }
                        )
                    }
                } else {
                    items(filteredNotes, key = { it.id }) { note ->
                        NoteListCard(
                            note = note,
                            onClick = { onOpenNote(note.id) },
                            onTopicClick = { topicTarget = note },
                            onTogglePin = { onTogglePinNote(note.id) },
                            onEdit = { editNoteTarget = note },
                            onDelete = { deleteNoteTarget = note }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }

    if (showCreateSubfolderDialog && folder != null) {
        FolderNameDialog(
            title = "Create Subfolder in ${folder.name}",
            initialName = "",
            confirmLabel = "Create",
            onDismiss = { showCreateSubfolderDialog = false },
            onConfirm = { name ->
                onCreateSubfolder(name, folder.id)
                showCreateSubfolderDialog = false
            }
        )
    }

    createNestedParent?.let { parent ->
        FolderNameDialog(
            title = "Create Subfolder in ${parent.name}",
            initialName = "",
            confirmLabel = "Create",
            onDismiss = { createNestedParent = null },
            onConfirm = { name ->
                onCreateSubfolder(name, parent.id)
                createNestedParent = null
            }
        )
    }

    if (showSelectSubfolderDialog && folder != null) {
        FolderPickerDialog(
            title = "Select Active Subfolder",
            folders = uiState.folders,
            selectedFolderId = uiState.activeFolder?.id,
            initialFolderId = folder.id,
            onDismiss = { showSelectSubfolderDialog = false },
            onSelectFolder = { chosen ->
                onSetActiveFolder(chosen)
                onOpenFolder(chosen.id)
            }
        )
    }

    renameFolderTarget?.let { target ->
        FolderNameDialog(
            title = "Rename Subfolder",
            initialName = target.name,
            confirmLabel = "Rename",
            onDismiss = { renameFolderTarget = null },
            onConfirm = { newName ->
                onRenameFolder(target.id, newName)
                renameFolderTarget = null
            }
        )
    }

    deleteFolderTarget?.let { target ->
        val count = uiState.noteCountsByFolder[target.id] ?: 0
        val subCount = uiState.subfolderCountsByFolder[target.id] ?: 0
        val message = if (count > 0 || subCount > 0) {
            "Delete \"${target.name}\" and all subfolders and notes inside it?"
        } else {
            "Delete empty subfolder \"${target.name}\"?"
        }
        DeleteConfirmDialog(
            title = "Delete Subfolder",
            message = message,
            onDismiss = { deleteFolderTarget = null },
            onConfirm = {
                onDeleteFolder(target.id)
                deleteFolderTarget = null
            }
        )
    }

    topicTarget?.let { target ->
        TopicEditorDialog(
            initialTopic = target.topic,
            onDismiss = { topicTarget = null },
            onSave = { newTopic ->
                onEditNote(target.id, target.title, target.content, newTopic)
                topicTarget = null
            }
        )
    }

    editNoteTarget?.let { target ->
        EditNoteDialog(
            initialTitle = target.title,
            initialContent = target.content,
            initialTopic = target.topic,
            onDismiss = { editNoteTarget = null },
            onConfirm = { newTitle, newContent, newTopic ->
                onEditNote(target.id, newTitle, newContent, newTopic)
                editNoteTarget = null
            }
        )
    }

    deleteNoteTarget?.let { target ->
        DeleteConfirmDialog(
            title = "Delete Note",
            message = "Delete this note permanently?",
            onDismiss = { deleteNoteTarget = null },
            onConfirm = {
                onDeleteNote(target.id)
                deleteNoteTarget = null
            }
        )
    }
}

@Composable
private fun BreadcrumbBar(
    breadcrumbs: List<FolderEntity>,
    currentFolderId: Long,
    onNavigateFolder: (Long) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically
    ) {
        breadcrumbs.forEachIndexed { index, crumb ->
            val isCurrent = crumb.id == currentFolderId
            Surface(
                modifier = Modifier.clickable(enabled = !isCurrent) {
                    onNavigateFolder(crumb.id)
                },
                shape = RoundedCornerShape(10.dp),
                color = if (isCurrent) BrandPurpleLight else LightSurface,
                border = if (isCurrent) null else BorderStroke(1.dp, LightBorder)
            ) {
                Text(
                    text = crumb.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isCurrent) BrandPurple else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            if (index < breadcrumbs.lastIndex) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SubfolderGridCard(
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
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Icon(
                    imageVector = Icons.Filled.Folder,
                    contentDescription = null,
                    tint = if (isActive) BrandPurple else Color(0xFFA09CB0),
                    modifier = Modifier.size(26.dp)
                )

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = "Subfolder options",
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

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = folder.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val summary = buildString {
                    append("$noteCount ${if (noteCount == 1) "note" else "notes"}")
                    if (subfolderCount > 0) {
                        append(" • $subfolderCount sub")
                    }
                }
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
