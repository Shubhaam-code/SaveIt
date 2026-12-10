package com.smartclipboard.notes.data

import android.content.Context
import java.io.File
import java.util.Locale

data class StorageUsageInfo(
    val databaseBytes: Long = 0L,
    val attachmentsBytes: Long = 0L,
    val attachmentFileCount: Int = 0
) {
    val totalBytes: Long get() = databaseBytes + attachmentsBytes
}

/**
 * Manages internal app file storage for SaveIt note attachments and calculates
 * actual local storage consumed by Room database files and attachments.
 */
class LocalStorageManager(
    private val attachmentsDir: File,
    private val databaseDir: File?,
    private val databaseName: String
) {
    constructor(context: Context, databaseName: String = "smart_clipboard_notes.db") : this(
        attachmentsDir = File(context.applicationContext.filesDir, ATTACHMENTS_DIR_NAME),
        databaseDir = context.applicationContext.getDatabasePath(databaseName).parentFile,
        databaseName = databaseName
    )

    fun ensureAttachmentsDir(): File {
        if (!attachmentsDir.exists()) {
            attachmentsDir.mkdirs()
        }
        return attachmentsDir
    }

    /**
     * Safely deletes a file only if it resides inside the managed attachments directory.
     * Never deletes unrelated application files or directories.
     */
    fun deleteAttachmentFile(path: String?): Boolean {
        if (path.isNullOrBlank()) return true
        val target = File(path)
        if (!isInsideAttachmentsDir(target)) return false
        if (!target.exists()) return true
        return runCatching { target.delete() }.getOrDefault(false)
    }

    /**
     * Deletes any files in the managed attachments directory that are not referenced
     * by any existing database record. Returns the number of orphaned files deleted.
     */
    fun cleanupOrphanedFiles(referencedPaths: Set<String>): Int {
        if (!attachmentsDir.exists() || !attachmentsDir.isDirectory) return 0

        val normalizedRefs = referencedPaths
            .filter { it.isNotBlank() }
            .mapNotNull { runCatching { File(it).canonicalPath }.getOrNull() }
            .toSet()

        var deletedCount = 0
        val children = attachmentsDir.listFiles() ?: return 0
        for (file in children) {
            if (!file.isFile) continue
            val canonical = runCatching { file.canonicalPath }.getOrNull() ?: continue
            if (canonical !in normalizedRefs) {
                if (runCatching { file.delete() }.getOrDefault(false)) {
                    deletedCount++
                }
            }
        }
        return deletedCount
    }

    /**
     * Calculates actual disk space used by the Room database (including WAL/SHM files)
     * and managed attachment files.
     */
    fun calculateStorageUsage(): StorageUsageInfo {
        var dbBytes = 0L
        if (databaseDir != null && databaseDir.exists()) {
            val dbFiles = listOf(
                File(databaseDir, databaseName),
                File(databaseDir, "$databaseName-wal"),
                File(databaseDir, "$databaseName-shm")
            )
            for (file in dbFiles) {
                if (file.exists() && file.isFile) {
                    dbBytes += file.length()
                }
            }
        }

        var attBytes = 0L
        var attCount = 0
        if (attachmentsDir.exists() && attachmentsDir.isDirectory) {
            val files = attachmentsDir.listFiles().orEmpty()
            for (file in files) {
                if (file.isFile) {
                    attBytes += file.length()
                    attCount++
                }
            }
        }

        return StorageUsageInfo(
            databaseBytes = dbBytes,
            attachmentsBytes = attBytes,
            attachmentFileCount = attCount
        )
    }

    private fun isInsideAttachmentsDir(file: File): Boolean {
        return runCatching {
            val base = attachmentsDir.canonicalPath
            val target = file.canonicalPath
            target.startsWith(base + File.separator)
        }.getOrDefault(false)
    }

    companion object {
        const val ATTACHMENTS_DIR_NAME = "attachments"

        fun formatBytes(bytes: Long): String {
            if (bytes < 1024L) return "$bytes B"
            val kb = bytes / 1024.0
            if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
            val mb = kb / 1024.0
            return String.format(Locale.US, "%.2f MB", mb)
        }
    }
}
