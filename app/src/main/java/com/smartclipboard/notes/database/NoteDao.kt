package com.smartclipboard.notes.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.smartclipboard.notes.data.NoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY isPinned DESC, createdAt DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE folderId = :folderId ORDER BY isPinned DESC, createdAt DESC")
    fun observeByFolder(folderId: Long): Flow<List<NoteEntity>>

    @Query("SELECT COUNT(*) FROM notes WHERE folderId = :folderId")
    suspend fun countByFolder(folderId: Long): Int

    @Query("SELECT * FROM notes WHERE folderId = :folderId AND contentHash = :hash LIMIT 1")
    suspend fun getByFolderAndHash(folderId: Long, hash: String): NoteEntity?

    @Query("SELECT * FROM notes WHERE id = :noteId LIMIT 1")
    suspend fun getById(noteId: Long): NoteEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(note: NoteEntity): Long

    @Query("UPDATE notes SET content = :newContent, contentHash = :newHash WHERE id = :noteId")
    suspend fun updateContent(noteId: Long, newContent: String, newHash: String): Int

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
