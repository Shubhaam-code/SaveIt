package com.smartclipboard.notes.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.smartclipboard.notes.data.NoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY isPinned DESC, createdAt ASC, id ASC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE folderId = :folderId ORDER BY isPinned DESC, createdAt ASC, id ASC")
    fun observeByFolder(folderId: Long): Flow<List<NoteEntity>>

    @Query("SELECT COUNT(*) FROM notes WHERE folderId = :folderId")
    suspend fun countByFolder(folderId: Long): Int

    @Query("SELECT * FROM notes WHERE folderId = :folderId AND contentHash = :hash LIMIT 1")
    suspend fun getByFolderAndHash(folderId: Long, hash: String): NoteEntity?

    @Query("SELECT * FROM notes WHERE id = :noteId LIMIT 1")
    suspend fun getById(noteId: Long): NoteEntity?

    @Query("SELECT attachmentPath FROM notes WHERE folderId = :folderId AND attachmentPath != ''")
    suspend fun getAttachmentPathsByFolder(folderId: Long): List<String>

    @Query("SELECT attachmentPath FROM notes WHERE attachmentPath != ''")
    suspend fun getAllAttachmentPaths(): List<String>

    @Query("SELECT COUNT(*) FROM notes WHERE attachmentPath = :path AND id != :excludeNoteId")
    suspend fun countOtherNotesUsingAttachment(path: String, excludeNoteId: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(note: NoteEntity): Long

    @Query(
        "UPDATE notes SET title = :newTitle, content = :newContent, contentHash = :newHash, " +
            "topic = :newTopic, updatedAt = :updatedAt WHERE id = :noteId"
    )
    suspend fun updateNote(
        noteId: Long,
        newTitle: String,
        newContent: String,
        newHash: String,
        newTopic: String,
        updatedAt: Long
    ): Int

    @Query("UPDATE notes SET isPinned = :isPinned WHERE id = :noteId")
    suspend fun setPinned(noteId: Long, isPinned: Boolean): Int

    @Query("UPDATE notes SET tags = :tags WHERE id = :noteId")
    suspend fun updateTags(noteId: Long, tags: String): Int

    @Query("UPDATE notes SET folderId = :targetFolderId WHERE id = :noteId")
    suspend fun moveToFolder(noteId: Long, targetFolderId: Long): Int

    @Query("DELETE FROM notes WHERE id = :noteId")
    suspend fun deleteById(noteId: Long): Int

    @Query("DELETE FROM notes WHERE folderId = :folderId")
    suspend fun deleteByFolder(folderId: Long): Int
}
