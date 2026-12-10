package com.smartclipboard.notes.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ClipboardCaptureHelperTest {

    @Test
    fun sha256_isDeterministicForIdenticalInput() {
        val first = ClipboardCaptureHelper.sha256("Hello Smart Notes")
        val second = ClipboardCaptureHelper.sha256("Hello Smart Notes")
        assertEquals(first, second)
        assertEquals(64, first.length)
    }

    @Test
    fun sha256_differsForDifferentInputs() {
        val a = ClipboardCaptureHelper.sha256("TypeScript snippet")
        val b = ClipboardCaptureHelper.sha256("Python snippet")
        assertNotEquals(a, b)
    }
}
