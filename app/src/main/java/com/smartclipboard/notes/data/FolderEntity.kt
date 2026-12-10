package com.smartclipboard.notes.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Folder entity with unique normalized name constraint to prevent duplicate folder names.
 */
@Entity(
    tableName = "folders",
    indices = [Index(value = ["nameNormalized"], unique = true)]
)
data class FolderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val nameNormalized: String,
    val createdAt: Long = System.currentTimeMillis(),
    val lastOpenedAt: Long = 0L
)
