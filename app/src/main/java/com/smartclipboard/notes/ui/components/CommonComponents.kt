package com.smartclipboard.notes.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.smartclipboard.notes.data.FolderEntity
import com.smartclipboard.notes.data.NoteEntity
import com.smartclipboard.notes.ui.theme.BrandPurple
import com.smartclipboard.notes.ui.theme.BrandPurpleBorder
import com.smartclipboard.notes.ui.theme.BrandPurpleLight
import com.smartclipboard.notes.ui.theme.LightBorder
import com.smartclipboard.notes.ui.theme.LightSurface
import com.smartclipboard.notes.ui.theme.LightSurfaceVariant
import com.smartclipboard.notes.ui.theme.PinGold
import com.smartclipboard.notes.util.DateFormatUtils

@Composable
fun formatNoteDate(timestamp: Long): String = remember(timestamp) {
    DateFormatUtils.formatNoteTimestamp(timestamp)
}

@Composable
fun NoteListCard(
    note: NoteEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onTopicClick: (() -> Unit)? = null,
    onTogglePin: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val showMenu = onTogglePin != null || onEdit != null || onDelete != null
    val hasTopic = note.topic.isNotBlank()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = LightSurface,
        border = BorderStroke(1.dp, LightBorder),
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (hasTopic) {
                    Surface(
                        modifier = if (onTopicClick != null) {
                            Modifier.clickable(onClick = onTopicClick)
                        } else {
                            Modifier
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = BrandPurpleLight
                    ) {
                        Text(
                            text = note.topic,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    Text(
                        text = formatNoteDate(note.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (hasTopic) {
                        Text(
                            text = formatNoteDate(note.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (onTogglePin != null) {
                        IconButton(
                            onClick = onTogglePin,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = if (note.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                contentDescription = if (note.isPinned) "Unpin note" else "Pin note",
                                tint = if (note.isPinned) PinGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else if (note.isPinned) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Filled.PushPin,
                            contentDescription = "Pinned",
                            tint = PinGold,
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    if (showMenu) {
                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = "Note options",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                                containerColor = LightSurface
                            ) {
                                if (onTogglePin != null) {
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.PushPin,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        text = { Text(if (note.isPinned) "Unpin Note" else "Pin Note") },
                                        onClick = {
                                            menuExpanded = false
                                            onTogglePin()
                                        }
                                    )
                                }
                                if (onEdit != null) {
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.Edit,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        text = { Text("Edit Note") },
                                        onClick = {
                                            menuExpanded = false
                                            onEdit()
                                        }
                                    )
                                }
                                if (onDelete != null) {
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.Delete,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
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
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = LightSurfaceVariant
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    if (note.title.isNotBlank()) {
                        Text(
                            text = note.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                    }
                    Text(
                        text = parseBoldAnnotatedString(note.content),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = LightSurface,
        border = BorderStroke(1.dp, LightBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = LightSurfaceVariant
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(12.dp)
                        .size(26.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onActionClick != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onActionClick) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun FolderNameDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember(initialName) { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LightSurface,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Folder name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(text) },
                enabled = text.isNotBlank()
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun TopicEditorDialog(
    initialTopic: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var topic by remember(initialTopic) { mutableStateOf(initialTopic) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LightSurface,
        title = { Text(if (initialTopic.isBlank()) "Add Topic" else "Edit Topic") },
        text = {
            OutlinedTextField(
                value = topic,
                onValueChange = { topic = it },
                label = { Text("Topic") },
                placeholder = { Text("e.g. Interfaces, Hooks, Decorators") },
                trailingIcon = {
                    if (topic.isNotEmpty()) {
                        IconButton(onClick = { topic = "" }) {
                            Icon(
                                imageVector = Icons.Outlined.Clear,
                                contentDescription = "Remove topic"
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(topic) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun AddNoteDialog(
    folderName: String,
    onDismiss: () -> Unit,
    onSave: (title: String, content: String, topic: String) -> Unit
) {
    NoteEditorDialog(
        dialogTitle = "Create Note in $folderName",
        initialTitle = "",
        initialContent = "",
        initialTopic = "",
        confirmLabel = "Save",
        onDismiss = onDismiss,
        onConfirm = onSave
    )
}

@Composable
fun EditNoteDialog(
    initialTitle: String,
    initialContent: String,
    initialTopic: String,
    onDismiss: () -> Unit,
    onConfirm: (title: String, content: String, topic: String) -> Unit
) {
    NoteEditorDialog(
        dialogTitle = "Edit Note",
        initialTitle = initialTitle,
        initialContent = initialContent,
        initialTopic = initialTopic,
        confirmLabel = "Save",
        onDismiss = onDismiss,
        onConfirm = onConfirm
    )
}

fun parseBoldAnnotatedString(text: String): AnnotatedString {
    if (!text.contains("**")) return AnnotatedString(text)
    return buildAnnotatedString {
        var index = 0
        while (index < text.length) {
            val openIndex = text.indexOf("**", index)
            if (openIndex == -1) {
                append(text.substring(index))
                break
            }
            val closeIndex = text.indexOf("**", openIndex + 2)
            if (closeIndex == -1) {
                append(text.substring(index))
                break
            }
            if (openIndex > index) {
                append(text.substring(index, openIndex))
            }
            if (closeIndex > openIndex + 2) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(text.substring(openIndex + 2, closeIndex))
                }
            } else {
                append("****")
            }
            index = closeIndex + 2
        }
    }
}

internal fun isBoldSelectedOrFull(value: TextFieldValue): Boolean {
    val text = value.text
    if (text.isBlank()) return false
    val start = minOf(value.selection.start, value.selection.end)
    val end = maxOf(value.selection.start, value.selection.end)
    if (start < end) {
        val selected = text.substring(start, end)
        if (selected.startsWith("**") && selected.endsWith("**") && selected.length >= 4) {
            return true
        }
        if (start >= 2 && end + 2 <= text.length &&
            text.substring(start - 2, start) == "**" &&
            text.substring(end, end + 2) == "**"
        ) {
            return true
        }
        return false
    }
    val trimmed = text.trim()
    return trimmed.startsWith("**") && trimmed.endsWith("**") && trimmed.length >= 4
}

internal fun toggleBoldInTextField(value: TextFieldValue): TextFieldValue {
    val text = value.text
    if (text.isBlank()) return value
    val start = minOf(value.selection.start, value.selection.end)
    val end = maxOf(value.selection.start, value.selection.end)

    if (start < end) {
        val selected = text.substring(start, end)
        if (selected.startsWith("**") && selected.endsWith("**") && selected.length >= 4) {
            val inner = selected.substring(2, selected.length - 2)
            val updated = text.replaceRange(start, end, inner)
            return TextFieldValue(
                text = updated,
                selection = TextRange(start, start + inner.length)
            )
        }
        if (start >= 2 && end + 2 <= text.length &&
            text.substring(start - 2, start) == "**" &&
            text.substring(end, end + 2) == "**"
        ) {
            val updated = text.removeRange(end, end + 2).removeRange(start - 2, start)
            return TextFieldValue(
                text = updated,
                selection = TextRange(start - 2, end - 2)
            )
        }
        val wrapped = "**$selected**"
        val updated = text.replaceRange(start, end, wrapped)
        return TextFieldValue(
            text = updated,
            selection = TextRange(start + 2, end + 2)
        )
    }

    val leadingSpaces = text.indexOfFirst { !it.isWhitespace() }.coerceAtLeast(0)
    val trailingEnd = text.indexOfLast { !it.isWhitespace() } + 1
    if (trailingEnd <= leadingSpaces) return value
    val core = text.substring(leadingSpaces, trailingEnd)
    return if (core.startsWith("**") && core.endsWith("**") && core.length >= 4) {
        val unwrapped = core.substring(2, core.length - 2)
        val updated = text.replaceRange(leadingSpaces, trailingEnd, unwrapped)
        TextFieldValue(
            text = updated,
            selection = TextRange(updated.length)
        )
    } else {
        val wrapped = "**$core**"
        val updated = text.replaceRange(leadingSpaces, trailingEnd, wrapped)
        TextFieldValue(
            text = updated,
            selection = TextRange(updated.length)
        )
    }
}

private object NoOpTextToolbar : TextToolbar {
    override val status: TextToolbarStatus = TextToolbarStatus.Hidden

    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?
    ) {
        // Intentionally suppress the floating Copy/Paste/Cut/Select All popup while editing.
    }

    override fun hide() {}
}

@Composable
private fun NoteEditorDialog(
    dialogTitle: String,
    initialTitle: String,
    initialContent: String,
    initialTopic: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (title: String, content: String, topic: String) -> Unit
) {
    var contentState by remember(initialContent) {
        mutableStateOf(
            TextFieldValue(
                text = initialContent,
                selection = TextRange(initialContent.length)
            )
        )
    }
    val boldActive = remember(contentState) { isBoldSelectedOrFull(contentState) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LightSurface,
        title = { Text(dialogTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CompositionLocalProvider(LocalTextToolbar provides NoOpTextToolbar) {
                    OutlinedTextField(
                        value = contentState,
                        onValueChange = { contentState = it },
                        label = { Text("Note text") },
                        minLines = 5,
                        maxLines = 9,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { contentState = toggleBoldInTextField(contentState) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (boldActive) BrandPurple else BrandPurpleLight,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (boldActive) BrandPurple else BrandPurpleBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "B",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (boldActive) androidx.compose.ui.graphics.Color.White else BrandPurple
                            )
                            Text(
                                text = "Bold",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (boldActive) androidx.compose.ui.graphics.Color.White else BrandPurple
                            )
                        }
                    }

                    Text(
                        text = "Select text or tap Bold",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(initialTitle, contentState.text, initialTopic) },
                enabled = contentState.text.isNotBlank()
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun DeleteConfirmDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LightSurface,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Delete", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

internal object FolderPickerHierarchy {
    fun immediateChildren(
        folders: List<FolderEntity>,
        parentFolderId: Long?,
        excludeFolderId: Long? = null
    ): List<FolderEntity> = folders.filter {
        it.parentFolderId == parentFolderId && it.id != excludeFolderId
    }

    fun hasChildren(
        folders: List<FolderEntity>,
        folderId: Long,
        excludeFolderId: Long? = null
    ): Boolean = folders.any { it.parentFolderId == folderId && it.id != excludeFolderId }

    fun resolveSafeFolderId(
        folders: List<FolderEntity>,
        currentFolderId: Long?
    ): Long? {
        if (currentFolderId == null) return null
        return if (folders.any { it.id == currentFolderId }) currentFolderId else null
    }

    fun buildBreadcrumbs(
        folders: List<FolderEntity>,
        currentFolderId: Long?
    ): List<FolderEntity> {
        if (currentFolderId == null) return emptyList()
        val byId = folders.associateBy { it.id }
        val chain = mutableListOf<FolderEntity>()
        var cursor = byId[currentFolderId]
        var guard = 0
        while (cursor != null && guard < 32) {
            chain.add(cursor)
            cursor = cursor.parentFolderId?.let { byId[it] }
            guard++
        }
        return chain.reversed()
    }
}

@Composable
fun FolderPickerDialog(
    title: String,
    folders: List<FolderEntity>,
    selectedFolderId: Long?,
    excludeFolderId: Long? = null,
    initialFolderId: Long? = null,
    onDismiss: () -> Unit,
    onSelectFolder: (FolderEntity) -> Unit,
    onCreateNewFolder: (() -> Unit)? = null
) {
    var currentFolderId by remember(initialFolderId) {
        mutableStateOf(FolderPickerHierarchy.resolveSafeFolderId(folders, initialFolderId))
    }

    // Safely recover if the currently viewed folder is deleted while the picker is open.
    LaunchedEffect(folders, currentFolderId) {
        val safeId = FolderPickerHierarchy.resolveSafeFolderId(folders, currentFolderId)
        if (safeId != currentFolderId) {
            currentFolderId = safeId
        }
    }

    val currentFolder = remember(folders, currentFolderId) {
        currentFolderId?.let { id -> folders.firstOrNull { it.id == id } }
    }
    val displayedFolders = remember(folders, currentFolderId, excludeFolderId) {
        FolderPickerHierarchy.immediateChildren(folders, currentFolderId, excludeFolderId)
    }
    val breadcrumbs = remember(folders, currentFolderId) {
        FolderPickerHierarchy.buildBreadcrumbs(folders, currentFolderId)
    }
    val subfolderCounts = remember(folders) {
        folders.mapNotNull { it.parentFolderId }.groupingBy { it }.eachCount()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LightSurface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title)
                if (currentFolder != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { currentFolderId = currentFolder.parentFolderId },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Back to parent folder",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Root",
                                style = MaterialTheme.typography.labelMedium,
                                color = BrandPurple,
                                modifier = Modifier
                                    .clickable { currentFolderId = null }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                            breadcrumbs.forEach { crumb ->
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                val isCurrent = crumb.id == currentFolder.id
                                Text(
                                    text = crumb.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isCurrent) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        BrandPurple
                                    },
                                    modifier = Modifier
                                        .clickable(enabled = !isCurrent) {
                                            currentFolderId = crumb.id
                                        }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Root Folders",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (displayedFolders.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = LightSurfaceVariant
                    ) {
                        Text(
                            text = if (currentFolder != null) {
                                "No subfolders"
                            } else {
                                "No folders available. Create a folder first."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(displayedFolders, key = { it.id }) { folder ->
                            val isSelected = folder.id == selectedFolderId
                            val childCount = subfolderCounts[folder.id] ?: 0
                            val hasChildren = FolderPickerHierarchy.hasChildren(
                                folders = folders,
                                folderId = folder.id,
                                excludeFolderId = excludeFolderId
                            )
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (hasChildren) {
                                            currentFolderId = folder.id
                                        } else {
                                            // Leaf folder: select directly without showing an empty subfolders screen.
                                            onSelectFolder(folder)
                                            onDismiss()
                                        }
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) BrandPurpleLight else LightSurfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Folder,
                                            contentDescription = null,
                                            tint = if (isSelected) {
                                                BrandPurple
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = folder.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (childCount > 0) {
                                                Text(
                                                    text = "$childCount ${if (childCount == 1) "subfolder" else "subfolders"}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Outlined.Check,
                                                contentDescription = "Active",
                                                tint = BrandPurple,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            if (hasChildren) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                            }
                                        }
                                        if (hasChildren) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                                contentDescription = "Open folder",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (currentFolder != null) {
                    Button(
                        onClick = {
                            onSelectFolder(currentFolder)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandPurple,
                            contentColor = androidx.compose.ui.graphics.Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Select This Folder",
                            color = androidx.compose.ui.graphics.Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (currentFolder == null && onCreateNewFolder != null) {
                TextButton(
                    onClick = {
                        onDismiss()
                        onCreateNewFolder()
                    }
                ) {
                    Text("+ New Folder")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
