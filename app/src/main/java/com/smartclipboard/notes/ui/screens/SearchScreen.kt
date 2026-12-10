package com.smartclipboard.notes.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smartclipboard.notes.ui.SmartNotesUiState
import com.smartclipboard.notes.ui.components.EmptyStateView
import com.smartclipboard.notes.ui.components.NoteListCard
import com.smartclipboard.notes.ui.theme.BrandPurple
import com.smartclipboard.notes.ui.theme.LightBackground
import com.smartclipboard.notes.ui.theme.LightBorder
import com.smartclipboard.notes.ui.theme.LightSurface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    uiState: SmartNotesUiState,
    onBack: () -> Unit,
    onOpenFolder: (Long) -> Unit,
    onOpenNote: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var selectedTopic by remember { mutableStateOf<String?>(null) }
    val trimmedQuery = query.trim()

    val matchingFolders = remember(uiState.folders, trimmedQuery, selectedTopic) {
        if (trimmedQuery.isEmpty() || selectedTopic != null) emptyList()
        else uiState.folders.filter { it.name.contains(trimmedQuery, ignoreCase = true) }
    }

    val matchingNotes = remember(uiState.allNotes, trimmedQuery, selectedTopic) {
        if (trimmedQuery.isEmpty() && selectedTopic == null) {
            emptyList()
        } else {
            uiState.allNotes.filter { note ->
                val matchesText = trimmedQuery.isEmpty() ||
                    note.content.contains(trimmedQuery, ignoreCase = true) ||
                    note.topic.contains(trimmedQuery, ignoreCase = true)
                val matchesTopic = selectedTopic == null ||
                    note.topic.trim().equals(selectedTopic, ignoreCase = true)
                matchesText && matchesTopic
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = LightBackground,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text("Search", fontWeight = FontWeight.Bold) },
                windowInsets = WindowInsets(0),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = LightBackground
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search folders, topics, or notes...") },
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

            if (uiState.availableTopics.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.availableTopics.forEach { topic ->
                        val isSelected = selectedTopic.equals(topic, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedTopic = if (isSelected) null else topic
                            },
                            label = { Text(topic) },
                            shape = RoundedCornerShape(20.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandPurple,
                                selectedLabelColor = Color.White,
                                containerColor = LightSurface
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when {
                trimmedQuery.isEmpty() && selectedTopic == null -> {
                    EmptyStateView(
                        icon = Icons.Outlined.Search,
                        title = "Search your notes",
                        subtitle = "Find folders by name, filter by topic, or search across saved text."
                    )
                }

                matchingFolders.isEmpty() && matchingNotes.isEmpty() -> {
                    EmptyStateView(
                        icon = Icons.Outlined.Search,
                        title = "No results found",
                        subtitle = "Try a different keyword or topic filter."
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (matchingFolders.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Folders (${matchingFolders.size})",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            items(matchingFolders, key = { "folder_${it.id}" }) { folder ->
                                val count = uiState.noteCountsByFolder[folder.id] ?: 0
                                val isActive = folder.id == uiState.activeFolder?.id
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenFolder(folder.id) },
                                    shape = MaterialTheme.shapes.medium,
                                    color = LightSurface,
                                    border = BorderStroke(1.dp, LightBorder),
                                    shadowElevation = 1.dp
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Filled.Folder,
                                                contentDescription = null,
                                                tint = if (isActive) BrandPurple else Color(0xFFA09CB0),
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = folder.name,
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                        }
                                        Text(
                                            text = "$count ${if (count == 1) "note" else "notes"}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }

                        if (matchingNotes.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Notes (${matchingNotes.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            items(matchingNotes, key = { "note_${it.id}" }) { note ->
                                NoteListCard(
                                    note = note,
                                    onClick = { onOpenNote(note.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
