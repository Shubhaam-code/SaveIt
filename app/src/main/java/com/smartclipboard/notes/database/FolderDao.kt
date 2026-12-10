package com.smartclipboard.notes.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.smartclipboard.notes.data.FolderEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders ORDER BY createdAt ASC")
    suspend fun getAllSync(): List<FolderEntity>

    @Query("SELECT * FROM folders WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): FolderEntity?

    @Query("SELECT * FROM folders WHERE parentFolderId IS NULL AND nameNormalized = :normalized LIMIT 1")
    suspend fun getRootByNormalizedName(normalized: String): FolderEntity?

    @Query("SELECT * FROM folders WHERE parentFolderId = :parentId AND nameNormalized = :normalized LIMIT 1")
    suspend fun getChildByNormalizedName(parentId: Long, normalized: String): FolderEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(folder: FolderEntity): Long

    @Query("UPDATE folders SET name = :newName, nameNormalized = :newNormalized WHERE id = :id")
    suspend fun rename(id: Long, newName: String, newNormalized: String): Int

    @Query("UPDATE folders SET lastOpenedAt = :timestamp WHERE id = :id")
    suspend fun updateLastOpened(id: Long, timestamp: Long): Int

    @Query("DELETE FROM folders WHERE id = :id")
    suspend fun deleteById(id: Long): Int
}
