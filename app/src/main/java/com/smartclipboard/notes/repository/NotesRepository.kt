package com.smartclipboard.notes.repository

import com.smartclipboard.notes.data.ActiveFolderPreferences
import com.smartclipboard.notes.data.ClipboardCaptureHelper
import com.smartclipboard.notes.data.FolderEntity
import com.smartclipboard.notes.data.NoteEntity
import com.smartclipboard.notes.database.FolderDao
import com.smartclipboard.notes.database.NoteDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

sealed interface FolderActionResult {
    data class Success(val message: String, val folderId: Long? = null) : FolderActionResult
    data class Error(val message: String) : FolderActionResult
}

sealed interface NoteActionResult {
    data class Success(val message: String) : NoteActionResult
    data class Error(val message: String) : NoteActionResult
}

sealed interface CaptureSaveResult {
    data class Saved(val folderName: String, val source: String) : CaptureSaveResult
    data class Duplicate(val folderName: String, val source: String) : CaptureSaveResult
    data object NoActiveFolder : CaptureSaveResult
}

/**
 * Single source of truth for folders, active folder selection, capture settings, and notes CRUD.
 */
class NotesRepository(
    private val folderDao: FolderDao,
    private val noteDao: NoteDao,
    private val activeFolderPreferences: ActiveFolderPreferences
) {
    val folders: Flow<List<FolderEntity>> = folderDao.observeAll()

    val notes: Flow<List<NoteEntity>> = noteDao.observeAll()

    val autoCaptureEnabled: Flow<Boolean> = activeFolderPreferences.autoCaptureEnabled

    val activeFolder: Flow<FolderEntity?> = combine(
        folderDao.observeAll(),
        activeFolderPreferences.activeFolderId
    ) { allFolders, activeId ->
        if (activeId == null) null else allFolders.firstOrNull { it.id == activeId }
    }

    suspend fun setActiveFolder(folderId: Long?) {
        activeFolderPreferences.setActiveFolderId(folderId)
    }

    suspend fun setAutoCaptureEnabled(enabled: Boolean) {
        activeFolderPreferences.setAutoCaptureEnabled(enabled)
    }

    suspend fun markFolderOpened(folderId: Long) {
        folderDao.updateLastOpened(folderId, System.currentTimeMillis())
    }

    suspend fun createFolder(rawName: String): FolderActionResult {
        val name = rawName.trim()
        if (name.isEmpty()) {
            return FolderActionResult.Error("Folder name cannot be empty")
        }
        val normalized = name.lowercase()
        if (folderDao.getByNormalizedName(normalized) != null) {
            return FolderActionResult.Error("Folder \"$name\" already exists")
        }
        val newId = folderDao.insert(
            FolderEntity(
                name = name,
                nameNormalized = normalized
            )
        )
        return FolderActionResult.Success("Created folder \"$name\"", folderId = newId)
    }

    suspend fun renameFolder(folderId: Long, rawNewName: String): FolderActionResult {
        val newName = rawNewName.trim()
        if (newName.isEmpty()) {
            return FolderActionResult.Error("Folder name cannot be empty")
        }
        val normalized = newName.lowercase()
        val existing = folderDao.getByNormalizedName(normalized)
        if (existing != null && existing.id != folderId) {
            return FolderActionResult.Error("Folder \"$newName\" already exists")
        }
        folderDao.rename(id = folderId, newName = newName, newNormalized = normalized)
        return FolderActionResult.Success("Renamed folder to \"$newName\"")
    }

    suspend fun deleteFolder(folderId: Long): FolderActionResult {
        val noteCount = noteDao.countByFolder(folderId)
        if (noteCount > 0) {
            return FolderActionResult.Error(
                "Cannot delete folder with $noteCount note(s). Move or delete its notes first."
            )
        }
        folderDao.deleteById(folderId)
        if (activeFolderPreferences.activeFolderId.first() == folderId) {
            activeFolderPreferences.setActiveFolderId(null)
        }
        return FolderActionResult.Success("Folder deleted")
    }

    /**
     * Saves captured text into the currently selected Active Folder.
     * Never silently falls back to an arbitrary folder when none is selected.
     */
    suspend fun saveCapturedText(text: String, source: String): CaptureSaveResult {
        val activeId = activeFolderPreferences.activeFolderId.first()
            ?: return CaptureSaveResult.NoActiveFolder

        val folder = folderDao.getById(activeId)
        if (folder == null) {
            activeFolderPreferences.setActiveFolderId(null)
            return CaptureSaveResult.NoActiveFolder
        }

        val hash = ClipboardCaptureHelper.sha256(text)
        val existing = noteDao.getByFolderAndHash(folder.id, hash)
        if (existing != null) {
            return CaptureSaveResult.Duplicate(folderName = folder.name, source = source)
        }

        val insertedId = noteDao.insert(
            NoteEntity(
                folderId = folder.id,
                content = text,
                contentHash = hash,
                source = source
            )
        )
        return if (insertedId > 0) {
            CaptureSaveResult.Saved(folderName = folder.name, source = source)
        } else {
            CaptureSaveResult.Duplicate(folderName = folder.name, source = source)
        }
    }

    /**
     * Manually creates a note inside a specific folder, preventing duplicates within that folder.
     */
    suspend fun createManualNote(
        folderId: Long,
        rawContent: String,
        rawTags: String = ""
    ): NoteActionResult {
        val trimmed = rawContent.trim()
        if (trimmed.isEmpty()) {
            return NoteActionResult.Error("Note content cannot be empty")
        }
        val folder = folderDao.getById(folderId)
            ?: return NoteActionResult.Error("Folder not found")

        val hash = ClipboardCaptureHelper.sha256(trimmed)
        if (noteDao.getByFolderAndHash(folderId, hash) != null) {
            return NoteActionResult.Error("An identical note already exists in \"${folder.name}\"")
        }

        val cleanTags = normalizeTags(rawTags)
        val insertedId = noteDao.insert(
            NoteEntity(
                folderId = folderId,
                content = trimmed,
                contentHash = hash,
                source = "Manual Note",
                tags = cleanTags
            )
        )
        return if (insertedId > 0) {
            NoteActionResult.Success("Saved note to \"${folder.name}\"")
        } else {
            NoteActionResult.Error("An identical note already exists in \"${folder.name}\"")
        }
    }

    suspend fun updateNoteContent(noteId: Long, rawNewContent: String): NoteActionResult {
        val trimmed = rawNewContent.trim()
        if (trimmed.isEmpty()) {
            return NoteActionResult.Error("Note content cannot be empty")
        }
        val existingNote = noteDao.getById(noteId)
            ?: return NoteActionResult.Error("Note not found")

        val newHash = ClipboardCaptureHelper.sha256(trimmed)
        val duplicate = noteDao.getByFolderAndHash(existingNote.folderId, newHash)
        if (duplicate != null && duplicate.id != noteId) {
            return NoteActionResult.Error("An identical note already exists in this folder")
        }

        noteDao.updateContent(noteId = noteId, newContent = trimmed, newHash = newHash)
        return NoteActionResult.Success("Note updated")
    }

    suspend fun togglePinNote(noteId: Long): NoteActionResult {
        val note = noteDao.getById(noteId)
            ?: return NoteActionResult.Error("Note not found")
        val newPinned = !note.isPinned
        noteDao.setPinned(noteId = noteId, isPinned = newPinned)
        return NoteActionResult.Success(if (newPinned) "Note pinned" else "Note unpinned")
    }

    suspend fun updateNoteTags(noteId: Long, rawTags: String): NoteActionResult {
        if (noteDao.getById(noteId) == null) {
            return NoteActionResult.Error("Note not found")
        }
        val normalized = normalizeTags(rawTags)
        noteDao.updateTags(noteId = noteId, tags = normalized)
        return NoteActionResult.Success("Tags updated")
    }

    suspend fun moveNoteToFolder(noteId: Long, targetFolderId: Long): NoteActionResult {
        val note = noteDao.getById(noteId)
            ?: return NoteActionResult.Error("Note not found")
        if (note.folderId == targetFolderId) {
            return NoteActionResult.Success("Note is already in this folder")
        }
        val targetFolder = folderDao.getById(targetFolderId)
            ?: return NoteActionResult.Error("Target folder not found")

        val duplicateInTarget = noteDao.getByFolderAndHash(targetFolderId, note.contentHash)
        if (duplicateInTarget != null) {
            return NoteActionResult.Error(
                "An identical note already exists in \"${targetFolder.name}\""
            )
        }

        noteDao.moveToFolder(noteId = noteId, targetFolderId = targetFolderId)
        return NoteActionResult.Success("Moved note to \"${targetFolder.name}\"")
    }

    suspend fun deleteNote(noteId: Long): NoteActionResult {
        val deleted = noteDao.deleteById(noteId)
        return if (deleted > 0) {
            NoteActionResult.Success("Note deleted")
        } else {
            NoteActionResult.Error("Note not found")
        }
    }

    private fun normalizeTags(rawTags: String): String {
        return rawTags.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .joinToString(", ")
    }
}
