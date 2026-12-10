package com.smartclipboard.notes.ui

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
}
