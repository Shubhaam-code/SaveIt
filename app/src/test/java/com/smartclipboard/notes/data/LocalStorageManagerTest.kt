package com.smartclipboard.notes.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class LocalStorageManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun cleanupOrphanedFiles_deletesOnlyUnreferencedFiles() {
        val attachmentsDir = tempFolder.newFolder("attachments")
        val dbDir = tempFolder.newFolder("databases")
        val manager = LocalStorageManager(attachmentsDir, dbDir, "smart_clipboard_notes.db")

        val activeFile = File(attachmentsDir, "active_note.txt").apply { writeText("keep me") }
        val orphanFile = File(attachmentsDir, "orphan_note.txt").apply { writeText("delete me") }

        val deletedCount = manager.cleanupOrphanedFiles(setOf(activeFile.absolutePath))

        assertEquals(1, deletedCount)
        assertTrue(activeFile.exists())
        assertFalse(orphanFile.exists())
    }

    @Test
    fun deleteAttachmentFile_refusesFilesOutsideManagedDirectory() {
        val attachmentsDir = tempFolder.newFolder("attachments")
        val dbDir = tempFolder.newFolder("databases")
        val outsideFile = tempFolder.newFile("important_unrelated.txt").apply { writeText("safe") }
        val manager = LocalStorageManager(attachmentsDir, dbDir, "smart_clipboard_notes.db")

        val deleted = manager.deleteAttachmentFile(outsideFile.absolutePath)

        assertFalse(deleted)
        assertTrue(outsideFile.exists())
    }

    @Test
    fun calculateStorageUsage_andFormatBytes_workAccurately() {
        val attachmentsDir = tempFolder.newFolder("attachments")
        val dbDir = tempFolder.newFolder("databases")
        File(dbDir, "smart_clipboard_notes.db").writeBytes(ByteArray(2048))
        File(attachmentsDir, "img.bin").writeBytes(ByteArray(1024))

        val manager = LocalStorageManager(attachmentsDir, dbDir, "smart_clipboard_notes.db")
        val usage = manager.calculateStorageUsage()

        assertEquals(2048L, usage.databaseBytes)
        assertEquals(1024L, usage.attachmentsBytes)
        assertEquals(1, usage.attachmentFileCount)
        assertEquals(3072L, usage.totalBytes)
        assertEquals("3.0 KB", LocalStorageManager.formatBytes(usage.totalBytes))
    }
}
