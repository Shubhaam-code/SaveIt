package com.smartclipboard.notes.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Note entity scoped to a folder.
 * Unique index on (folderId, contentHash) prevents duplicate text within the same folder
 * while allowing identical text to be saved in different folders.
 */
@Entity(
    tableName = "notes",
    foreignKeys = [
        ForeignKey(
            entity = FolderEntity::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index(value = ["folderId", "contentHash"], unique = true)]
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val folderId: Long,
    val content: String,
    val contentHash: String,
    val source: String,
    val createdAt: Long = System.currentTimeMillis(),
    val isPinned: Boolean = false,
    val tags: String = ""
) {
    fun tagList(): List<String> = tags
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
}
