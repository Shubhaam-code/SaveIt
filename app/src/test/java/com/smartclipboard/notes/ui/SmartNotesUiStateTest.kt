package com.smartclipboard.notes.ui

import com.smartclipboard.notes.ui.screens.formatActiveFolderHierarchy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartNotesUiStateTest {

    @Test
    fun defaultUiState_hasExpectedInitialValues() {
        val state = SmartNotesUiState()
        assertTrue(state.isLoading)
        assertTrue(state.folders.isEmpty())
        assertTrue(state.allNotes.isEmpty())
        assertNull(state.activeFolder)
        assertTrue(state.autoCaptureEnabled)
        assertNull(state.statusMessage)
        assertEquals(emptyMap<Long, Int>(), state.noteCountsByFolder)
    }

    @Test
    fun formatActiveFolderHierarchy_returnsNullForRootOrBlank() {
        assertNull(formatActiveFolderHierarchy(null))
        assertNull(formatActiveFolderHierarchy(""))
        assertNull(formatActiveFolderHierarchy("Python Basics"))
    }

    @Test
    fun formatActiveFolderHierarchy_formatsShallowNestedPaths() {
        assertEquals(
            "rahul › rahul singh",
            formatActiveFolderHierarchy("rahul / rahul singh")
        )
        assertEquals(
            "Programming › Python › Python Basics",
            formatActiveFolderHierarchy("Programming / Python / Python Basics")
        )
    }

    @Test
    fun formatActiveFolderHierarchy_compactsDeeplyNestedPaths() {
        assertEquals(
            "Computer Science › … › Python › Python Basics",
            formatActiveFolderHierarchy("Computer Science / Programming / Python / Python Basics")
        )
        assertEquals(
            "Root › … › Level 4 › Leaf",
            formatActiveFolderHierarchy("Root / Level 2 / Level 3 / Level 4 / Leaf")
        )
    }
}
