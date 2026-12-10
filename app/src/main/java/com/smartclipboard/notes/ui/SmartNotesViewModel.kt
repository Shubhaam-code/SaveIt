package com.smartclipboard.notes.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.smartclipboard.notes.data.ActiveFolderPreferences
import com.smartclipboard.notes.data.FolderEntity
import com.smartclipboard.notes.data.LocalStorageManager
import com.smartclipboard.notes.data.NoteEntity
import com.smartclipboard.notes.data.StorageUsageInfo
import com.smartclipboard.notes.database.AppDatabase
import com.smartclipboard.notes.repository.CaptureSaveResult
import com.smartclipboard.notes.repository.FolderActionResult
import com.smartclipboard.notes.repository.NoteActionResult
import com.smartclipboard.notes.repository.NotesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SmartNotesUiState(
    val isLoading: Boolean = true,
    val folders: List<FolderEntity> = emptyList(),
    val rootFolders: List<FolderEntity> = emptyList(),
    val recentFolders: List<FolderEntity> = emptyList(),
    val noteCountsByFolder: Map<Long, Int> = emptyMap(),
    val subfolderCountsByFolder: Map<Long, Int> = emptyMap(),
    val folderPathMap: Map<Long, String> = emptyMap(),
    val activeFolder: FolderEntity? = null,
    val allNotes: List<NoteEntity> = emptyList(),
    val availableTopics: List<String> = emptyList(),
    val storageUsage: StorageUsageInfo = StorageUsageInfo(),
    val autoCaptureEnabled: Boolean = true,
    val statusMessage: String? = null
)

class SmartNotesViewModel(
    private val repository: NotesRepository
) : ViewModel() {

    private val statusMessage = MutableStateFlow<String?>(null)

    init {
        // Recover from any incomplete deletions or crashes on app startup.
        viewModelScope.launch {
            repository.runStorageCleanup()
        }
    }

    val uiState: StateFlow<SmartNotesUiState> = combine(
        repository.folders,
        repository.activeFolder,
        repository.notes,
        repository.autoCaptureEnabled,
        repository.storageUsage,
        statusMessage
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val folders = values[0] as List<FolderEntity>
        val activeFolder = values[1] as FolderEntity?
        @Suppress("UNCHECKED_CAST")
        val allNotes = values[2] as List<NoteEntity>
        val autoCapture = values[3] as Boolean
        val storage = values[4] as StorageUsageInfo
        val status = values[5] as String?

        val counts = allNotes.groupingBy { it.folderId }.eachCount()
        val rootFolders = folders.filter { it.parentFolderId == null }
        val subfolderCounts = folders
            .mapNotNull { it.parentFolderId }
            .groupingBy { it }
            .eachCount()
        val folderById = folders.associateBy { it.id }
        val pathMap = folders.associate { folder ->
            val segments = mutableListOf<String>()
            var cursor: FolderEntity? = folder
            var guard = 0
            while (cursor != null && guard < 32) {
                segments.add(cursor.name)
                cursor = cursor.parentFolderId?.let { folderById[it] }
                guard++
            }
            folder.id to segments.reversed().joinToString(" / ")
        }
        val recent = folders.sortedWith(
            compareByDescending<FolderEntity> { it.lastOpenedAt }
                .thenByDescending { it.createdAt }
        )
        val topics = allNotes
            .map { it.topic.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
        SmartNotesUiState(
            isLoading = false,
            folders = folders,
            rootFolders = rootFolders,
            recentFolders = recent,
            noteCountsByFolder = counts,
            subfolderCountsByFolder = subfolderCounts,
            folderPathMap = pathMap,
            activeFolder = activeFolder,
            allNotes = allNotes,
            availableTopics = topics,
            storageUsage = storage,
            autoCaptureEnabled = autoCapture,
            statusMessage = status
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SmartNotesUiState()
    )

    fun clearStatusMessage() {
        statusMessage.value = null
    }

    fun setStatusMessage(message: String) {
        statusMessage.value = message
    }

    fun setAutoCaptureEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoCaptureEnabled(enabled)
            statusMessage.value = if (enabled) {
                "Auto Capture turned ON"
            } else {
                "Auto Capture turned OFF"
            }
        }
    }

    fun setActiveFolder(folder: FolderEntity) {
        viewModelScope.launch {
            repository.setActiveFolder(folder.id)
            statusMessage.value = "Active Folder: ${folder.name}"
        }
    }

    fun markFolderOpened(folderId: Long) {
        viewModelScope.launch {
            repository.markFolderOpened(folderId)
        }
    }

    fun createFolder(name: String, makeActive: Boolean = false, parentFolderId: Long? = null) {
        viewModelScope.launch {
            when (val result = repository.createFolder(name, parentFolderId)) {
                is FolderActionResult.Success -> {
                    if (makeActive && result.folderId != null) {
                        repository.setActiveFolder(result.folderId)
                    }
                    statusMessage.value = result.message
                }
                is FolderActionResult.Error -> {
                    statusMessage.value = result.message
                }
            }
        }
    }

    fun renameFolder(folderId: Long, newName: String) {
        viewModelScope.launch {
            when (val result = repository.renameFolder(folderId, newName)) {
                is FolderActionResult.Success -> statusMessage.value = result.message
                is FolderActionResult.Error -> statusMessage.value = result.message
            }
        }
    }

    fun deleteFolder(folderId: Long) {
        viewModelScope.launch {
            when (val result = repository.deleteFolder(folderId)) {
                is FolderActionResult.Success -> statusMessage.value = result.message
                is FolderActionResult.Error -> statusMessage.value = result.message
            }
        }
    }

    fun saveCapturedText(
        text: String,
        source: String,
        showDuplicateMessage: Boolean = true
    ) {
        viewModelScope.launch {
            when (val result = repository.saveCapturedText(text, source)) {
                is CaptureSaveResult.Saved ->
                    statusMessage.value = "Saved to \"${result.folderName}\""
                is CaptureSaveResult.Duplicate -> {
                    if (showDuplicateMessage) {
                        statusMessage.value = "Already saved in \"${result.folderName}\""
                    }
                }
                CaptureSaveResult.NoActiveFolder ->
                    statusMessage.value = "No Active Folder selected. Select or create a folder first."
            }
        }
    }

    fun createManualNote(folderId: Long, title: String, content: String, topic: String) {
        viewModelScope.launch {
            when (val result = repository.createManualNote(folderId, title, content, topic)) {
                is NoteActionResult.Success -> statusMessage.value = result.message
                is NoteActionResult.Error -> statusMessage.value = result.message
            }
        }
    }

    fun updateNote(noteId: Long, newTitle: String, newContent: String, newTopic: String) {
        viewModelScope.launch {
            when (val result = repository.updateNote(noteId, newTitle, newContent, newTopic)) {
                is NoteActionResult.Success -> statusMessage.value = result.message
                is NoteActionResult.Error -> statusMessage.value = result.message
            }
        }
    }

    fun togglePinNote(noteId: Long) {
        viewModelScope.launch {
            when (val result = repository.togglePinNote(noteId)) {
                is NoteActionResult.Success -> statusMessage.value = result.message
                is NoteActionResult.Error -> statusMessage.value = result.message
            }
        }
    }

    fun updateNoteTags(noteId: Long, tags: String) {
        viewModelScope.launch {
            when (val result = repository.updateNoteTags(noteId, tags)) {
                is NoteActionResult.Success -> statusMessage.value = result.message
                is NoteActionResult.Error -> statusMessage.value = result.message
            }
        }
    }

    fun moveNoteToFolder(noteId: Long, targetFolderId: Long) {
        viewModelScope.launch {
            when (val result = repository.moveNoteToFolder(noteId, targetFolderId)) {
                is NoteActionResult.Success -> statusMessage.value = result.message
                is NoteActionResult.Error -> statusMessage.value = result.message
            }
        }
    }

    fun deleteNote(noteId: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            when (val result = repository.deleteNote(noteId)) {
                is NoteActionResult.Success -> {
                    statusMessage.value = result.message
                    onDeleted()
                }
                is NoteActionResult.Error -> statusMessage.value = result.message
            }
        }
    }

    fun cleanUnusedStorage() {
        viewModelScope.launch {
            val result = repository.runStorageCleanup()
            val formatted = LocalStorageManager.formatBytes(result.usage.totalBytes)
            statusMessage.value = if (result.deletedOrphanFiles > 0) {
                "Removed ${result.deletedOrphanFiles} unused file(s) • $formatted used"
            } else {
                "Storage is clean • $formatted used"
            }
        }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val appContext = context.applicationContext
            val db = AppDatabase.getInstance(appContext)
            val prefs = ActiveFolderPreferences(appContext)
            val storageManager = LocalStorageManager(appContext)
            val repo = NotesRepository(
                database = db,
                folderDao = db.folderDao(),
                noteDao = db.noteDao(),
                activeFolderPreferences = prefs,
                localStorageManager = storageManager
            )
            return SmartNotesViewModel(repo) as T
        }
    }
}
