package com.smartclipboard.notes.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.smartclipboard.notes.data.ActiveFolderPreferences
import com.smartclipboard.notes.data.FolderEntity
import com.smartclipboard.notes.data.NoteEntity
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
    val recentFolders: List<FolderEntity> = emptyList(),
    val noteCountsByFolder: Map<Long, Int> = emptyMap(),
    val activeFolder: FolderEntity? = null,
    val allNotes: List<NoteEntity> = emptyList(),
    val autoCaptureEnabled: Boolean = true,
    val statusMessage: String? = null
)

class SmartNotesViewModel(
    private val repository: NotesRepository
) : ViewModel() {

    private val statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SmartNotesUiState> = combine(
        repository.folders,
        repository.activeFolder,
        repository.notes,
        repository.autoCaptureEnabled,
        statusMessage
    ) { folders, activeFolder, allNotes, autoCapture, status ->
        val counts = allNotes.groupingBy { it.folderId }.eachCount()
        val recent = folders.sortedWith(
            compareByDescending<FolderEntity> { it.lastOpenedAt }
                .thenByDescending { it.createdAt }
        )
        SmartNotesUiState(
            isLoading = false,
            folders = folders,
            recentFolders = recent,
            noteCountsByFolder = counts,
            activeFolder = activeFolder,
            allNotes = allNotes,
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

    fun createFolder(name: String, makeActive: Boolean = false) {
        viewModelScope.launch {
            when (val result = repository.createFolder(name)) {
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

    fun saveCapturedText(text: String, source: String) {
        viewModelScope.launch {
            statusMessage.value = when (val result = repository.saveCapturedText(text, source)) {
                is CaptureSaveResult.Saved ->
                    "Saved to \"${result.folderName}\""
                is CaptureSaveResult.Duplicate ->
                    "Already saved in \"${result.folderName}\""
                CaptureSaveResult.NoActiveFolder ->
                    "No Active Folder selected. Select or create a folder first."
            }
        }
    }

    fun createManualNote(folderId: Long, content: String, tags: String) {
        viewModelScope.launch {
            when (val result = repository.createManualNote(folderId, content, tags)) {
                is NoteActionResult.Success -> statusMessage.value = result.message
                is NoteActionResult.Error -> statusMessage.value = result.message
            }
        }
    }

    fun updateNoteContent(noteId: Long, newContent: String) {
        viewModelScope.launch {
            when (val result = repository.updateNoteContent(noteId, newContent)) {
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

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val db = AppDatabase.getInstance(context.applicationContext)
            val prefs = ActiveFolderPreferences(context.applicationContext)
            val repo = NotesRepository(
                folderDao = db.folderDao(),
                noteDao = db.noteDao(),
                activeFolderPreferences = prefs
            )
            return SmartNotesViewModel(repo) as T
        }
    }
}
