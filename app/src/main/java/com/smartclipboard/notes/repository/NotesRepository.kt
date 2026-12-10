package com.smartclipboard.notes.repository

import androidx.room.withTransaction
import com.smartclipboard.notes.data.ActiveFolderPreferences
import com.smartclipboard.notes.data.ClipboardCaptureHelper
import com.smartclipboard.notes.data.FolderEntity
import com.smartclipboard.notes.data.LocalStorageManager
import com.smartclipboard.notes.data.NoteEntity
import com.smartclipboard.notes.data.StorageUsageInfo
import com.smartclipboard.notes.database.AppDatabase
import com.smartclipboard.notes.database.FolderDao
import com.smartclipboard.notes.database.NoteDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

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

data class StorageCleanupResult(
    val deletedOrphanFiles: Int,
    val usage: StorageUsageInfo
)

/**
 * Single source of truth for folders, active folder selection, capture settings,
 * notes CRUD, and synchronized Room + local file storage cleanup.
 */
class NotesRepository(
    private val database: AppDatabase,
    private val folderDao: FolderDao,
    private val noteDao: NoteDao,
    private val activeFolderPreferences: ActiveFolderPreferences,
    private val localStorageManager: LocalStorageManager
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

    private val _storageUsage = MutableStateFlow(StorageUsageInfo())
    val storageUsage: StateFlow<StorageUsageInfo> = _storageUsage.asStateFlow()

    suspend fun setActiveFolder(folderId: Long?) {
        activeFolderPreferences.setActiveFolderId(folderId)
    }

    suspend fun setAutoCaptureEnabled(enabled: Boolean) {
        activeFolderPreferences.setAutoCaptureEnabled(enabled)
    }

    suspend fun markFolderOpened(folderId: Long) {
        if (folderId > 0L) {
            folderDao.updateLastOpened(folderId, System.currentTimeMillis())
        }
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
        refreshStorageUsage()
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

    /**
     * Atomically deletes a folder and all its notes inside a Room transaction,
     * then deletes all unreferenced local attachment files and updates storage usage.
     */
    suspend fun deleteFolder(folderId: Long): FolderActionResult {
        val candidateAttachments = noteDao.getAttachmentPathsByFolder(folderId)

        database.withTransaction {
            noteDao.deleteByFolder(folderId)
            folderDao.deleteById(folderId)
        }

        if (activeFolderPreferences.activeFolderId.first() == folderId) {
            activeFolderPreferences.setActiveFolderId(null)
        }

        withContext(Dispatchers.IO) {
            val remainingRefs = noteDao.getAllAttachmentPaths().toSet()
            for (path in candidateAttachments) {
                if (path !in remainingRefs) {
                    localStorageManager.deleteAttachmentFile(path)
                }
            }
            localStorageManager.cleanupOrphanedFiles(remainingRefs)
            checkpointDatabaseWal()
            _storageUsage.value = localStorageManager.calculateStorageUsage()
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
            refreshStorageUsage()
            CaptureSaveResult.Saved(folderName = folder.name, source = source)
        } else {
            CaptureSaveResult.Duplicate(folderName = folder.name, source = source)
        }
    }

    /**
     * Manually creates a note inside a specific folder with an optional custom topic,
     * preventing duplicate note content within that folder.
     */
    suspend fun createManualNote(
        folderId: Long,
        rawContent: String,
        rawTopic: String = ""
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

        val insertedId = noteDao.insert(
            NoteEntity(
                folderId = folderId,
                content = trimmed,
                contentHash = hash,
                source = "Manual Note",
                topic = rawTopic.trim()
            )
        )
        return if (insertedId > 0) {
            refreshStorageUsage()
            NoteActionResult.Success("Saved note to \"${folder.name}\"")
        } else {
            NoteActionResult.Error("An identical note already exists in \"${folder.name}\"")
        }
    }

    suspend fun updateNote(
        noteId: Long,
        rawNewContent: String,
        rawNewTopic: String
    ): NoteActionResult {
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

        noteDao.updateNote(
            noteId = noteId,
            newContent = trimmed,
            newHash = newHash,
            newTopic = rawNewTopic.trim()
        )
        refreshStorageUsage()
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

    /**
     * Atomically deletes a note from Room and removes its associated local file
     * if no other note references that file.
     */
    suspend fun deleteNote(noteId: Long): NoteActionResult {
        val existing = noteDao.getById(noteId)
            ?: return NoteActionResult.Error("Note not found")

        val deleted = database.withTransaction {
            noteDao.deleteById(noteId)
        }

        if (deleted > 0) {
            withContext(Dispatchers.IO) {
                val path = existing.attachmentPath
                if (path.isNotBlank() && noteDao.countOtherNotesUsingAttachment(path, noteId) == 0) {
                    localStorageManager.deleteAttachmentFile(path)
                }
                checkpointDatabaseWal()
                _storageUsage.value = localStorageManager.calculateStorageUsage()
            }
            return NoteActionResult.Success("Note deleted")
        }
        return NoteActionResult.Error("Note not found")
    }

    /**
     * Identifies and deletes orphaned local files not referenced by any Room note record,
     * checkpoints the SQLite WAL, and updates live storage usage.
     */
    suspend fun runStorageCleanup(): StorageCleanupResult = withContext(Dispatchers.IO) {
        val referenced = noteDao.getAllAttachmentPaths().toSet()
        val deletedOrphans = localStorageManager.cleanupOrphanedFiles(referenced)
        checkpointDatabaseWal()
        val usage = localStorageManager.calculateStorageUsage()
        _storageUsage.value = usage
        StorageCleanupResult(deletedOrphanFiles = deletedOrphans, usage = usage)
    }

    suspend fun refreshStorageUsage() = withContext(Dispatchers.IO) {
        _storageUsage.value = localStorageManager.calculateStorageUsage()
    }

    private fun checkpointDatabaseWal() {
        runCatching {
            val cursor = database.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)")
            cursor.close()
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
