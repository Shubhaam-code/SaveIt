package com.smartclipboard.notes.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Hierarchical folder entity supporting unlimited nesting via parentFolderId.
 * Root folders have parentFolderId = null.
 */
@Entity(
    tableName = "folders",
    foreignKeys = [
        ForeignKey(
            entity = FolderEntity::class,
            parentColumns = ["id"],
            childColumns = ["parentFolderId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["parentFolderId"]),
        Index(value = ["parentFolderId", "nameNormalized"], unique = true)
    ]
)
data class FolderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val nameNormalized: String,
    val parentFolderId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val lastOpenedAt: Long = 0L
)
