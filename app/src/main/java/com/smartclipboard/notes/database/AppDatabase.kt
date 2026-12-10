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
    version = 2,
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
         * Existing notes are preserved and assigned to a migrated "General" folder only if
         * pre-existing notes exist, maintaining foreign key integrity without creating an
         * arbitrary folder for fresh/empty databases.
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

                // Preserve any existing v1 notes by creating a "General" folder (id = 1) only when needed.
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

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "smart_clipboard_notes.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
