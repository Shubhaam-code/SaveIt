package com.smartclipboard.notes.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.smartclipboard.notes.data.FolderEntity
import com.smartclipboard.notes.data.NoteEntity

@Database(
    entities = [FolderEntity::class, NoteEntity::class],
    version = 6,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun folderDao(): FolderDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        /**
         * Non-destructive migration from v1 (notes only) to v2 (folders + folder-scoped notes).
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `folders` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `nameNormalized` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE UNIQUE INDEX IF NOT EXISTS `index_folders_nameNormalized`
                    ON `folders` (`nameNormalized`)
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `folders` (`id`, `name`, `nameNormalized`, `createdAt`)
                    SELECT 1, 'General', 'general', CAST(strftime('%s', 'now') AS INTEGER) * 1000
                    WHERE EXISTS (SELECT 1 FROM `notes`)
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `notes_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `folderId` INTEGER NOT NULL,
                        `content` TEXT NOT NULL,
                        `contentHash` TEXT NOT NULL,
                        `source` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`folderId`) REFERENCES `folders`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    INSERT INTO `notes_new` (`id`, `folderId`, `content`, `contentHash`, `source`, `createdAt`)
                    SELECT `id`, 1, `content`, `contentHash`, `source`, `createdAt` FROM `notes`
                    """.trimIndent()
                )

                db.execSQL("DROP TABLE `notes`")
                db.execSQL("ALTER TABLE `notes_new` RENAME TO `notes`")

                db.execSQL(
                    """
                    CREATE UNIQUE INDEX IF NOT EXISTS `index_notes_folderId_contentHash`
                    ON `notes` (`folderId`, `contentHash`)
                    """.trimIndent()
                )
            }
        }

        /**
         * Non-destructive migration from v2 to v3:
         * Adds lastOpenedAt to folders and isPinned + tags to notes while preserving all user data.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `folders` ADD COLUMN `lastOpenedAt` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `isPinned` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `tags` TEXT NOT NULL DEFAULT ''")
            }
        }

        /**
         * Non-destructive migration from v3 to v4:
         * Adds custom topic field to notes while preserving all existing notes and folders.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `topic` TEXT NOT NULL DEFAULT ''")
            }
        }

        /**
         * Non-destructive migration from v4 to v5:
         * Adds attachmentPath to notes for synchronized local file storage cleanup.
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `attachmentPath` TEXT NOT NULL DEFAULT ''")
            }
        }

        /**
         * Non-destructive migration from v5 to v6:
         * Adds parentFolderId to folders (hierarchical nesting) and title + updatedAt to notes,
         * preserving all existing folders and notes.
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `folders_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `nameNormalized` TEXT NOT NULL,
                        `parentFolderId` INTEGER,
                        `createdAt` INTEGER NOT NULL,
                        `lastOpenedAt` INTEGER NOT NULL,
                        FOREIGN KEY(`parentFolderId`) REFERENCES `folders`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `folders_new` (`id`, `name`, `nameNormalized`, `parentFolderId`, `createdAt`, `lastOpenedAt`)
                    SELECT `id`, `name`, `nameNormalized`, NULL, `createdAt`, `lastOpenedAt` FROM `folders`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `folders`")
                db.execSQL("ALTER TABLE `folders_new` RENAME TO `folders`")
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS `index_folders_parentFolderId`
                    ON `folders` (`parentFolderId`)
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE UNIQUE INDEX IF NOT EXISTS `index_folders_parentFolderId_nameNormalized`
                    ON `folders` (`parentFolderId`, `nameNormalized`)
                    """.trimIndent()
                )

                db.execSQL("ALTER TABLE `notes` ADD COLUMN `title` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `updatedAt` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE `notes` SET `updatedAt` = `createdAt`")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "smart_clipboard_notes.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6
                    )
                    .build()
                    .also { instance = it }
            }
        }
    }
}
