# Smart Clipboard Notes (SaveIt)

A privacy-first Android application built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room**, **DataStore Preferences**, and **Navigation Compose** that organizes copied and shared text into folders.

## Features

- **Folder Management**: Create, rename, and safely delete empty folders with case-insensitive duplicate name prevention.
- **Active Folder**: Select an Active Folder persisted via DataStore Preferences; all captured notes are automatically routed to it.
- **Clipboard & Intent Capture**:
  - **Foreground Auto-Capture**: Reads the system clipboard when the app gains window focus (`onWindowFocusChanged`).
  - **Text Selection (`ACTION_PROCESS_TEXT`)**: Select text in Chrome, ChatGPT, or PDF readers and tap **Save to Smart Notes**.
  - **Share Sheet (`ACTION_SEND`)**: Share selected text directly to Smart Clipboard Notes.
- **Privacy & Safety**:
  - Local-only Room database (no `INTERNET` permission).
  - Respects Android 10+ background clipboard restrictions (no silent background spying).
  - Skips clips flagged with `ClipDescription.EXTRA_IS_SENSITIVE` on Android 13+.
  - Folder-scoped SHA-256 deduplication.
- **Note Management**: View, copy, edit, move between folders, search across folders/notes, and delete notes.

## Build & Install

```powershell
.\gradlew.bat assembleDebug
adb install -r app\build\outputs\apk\debug\app-debug.apk
```
