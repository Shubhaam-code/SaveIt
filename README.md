# SaveIt

**Capture • Organize • Learn**

A privacy-first Android notes & clipboard organizer built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room**, **DataStore Preferences**, **SplashScreen API**, and **Navigation Compose**.

---

## Features

- **Folder Organization**:
  - Create, rename, and safely delete folders (with case-insensitive duplicate name prevention).
  - **Active Folder**: Persisted via DataStore Preferences; captured notes are automatically saved into the currently active folder.
  - **Recent Folders**: Tracks recently opened folders (`lastOpenedAt`) with quick **View More** access.
- **Note Management**:
  - Add, view, copy, edit, pin/unpin, and delete notes.
  - Pinned notes stay prioritized at the top and can be filtered with the **Pinned** chip.
  - Global **Search** across folder names and note content, plus per-folder search.
- **Clipboard & Intent Capture**:
  - **Foreground Auto-Capture**: Reads the system clipboard when SaveIt gains window focus (`onWindowFocusChanged`), with an ON/OFF toggle in Settings.
  - **Text Selection (`ACTION_PROCESS_TEXT`)**: Select text in Chrome, ChatGPT, or PDF readers and tap **Save to SaveIt**.
  - **Share Sheet (`ACTION_SEND`)**: Share selected text directly to SaveIt.
- **Privacy & Android Compliance**:
  - **100% Local Storage**: Stored in private Room SQLite (`smart_clipboard_notes.db`) and DataStore (`smart_clipboard_prefs.preferences_pb`) with **no `INTERNET` permission**.
  - Respects Android 10+ background clipboard restrictions (never monitors silently in the background).
  - Skips clips marked sensitive (`ClipDescription.EXTRA_IS_SENSITIVE`) on Android 13+.
  - Folder-scoped SHA-256 deduplication prevents duplicate entries within the same folder while allowing identical text in different folders.

---

## Architecture & Screens

- `data/` — `FolderEntity`, `NoteEntity`, `ActiveFolderPreferences` (DataStore), `ClipboardCaptureHelper`
- `database/` — `AppDatabase` (`version = 3`, non-destructive `MIGRATION_1_2` & `MIGRATION_2_3`), `FolderDao`, `NoteDao`
- `repository/` — `NotesRepository` (single source of truth)
- `ui/` — `SmartNotesViewModel`, Material 3 lavender/purple theme, reusable components, and screens (`HomeScreen`, `FoldersScreen`, `FolderDetailsScreen`, `NoteDetailsScreen`, `SearchScreen`, `SettingsScreen`)
- `navigation/` — `AppNavigation` with `Home`, `Folders`, and `Settings` bottom navigation

---

## Build & Install

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
adb install -r app\build\outputs\apk\debug\app-debug.apk
```
