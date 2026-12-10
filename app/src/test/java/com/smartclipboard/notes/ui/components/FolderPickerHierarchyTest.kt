package com.smartclipboard.notes.ui.components

import com.smartclipboard.notes.data.FolderEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderPickerHierarchyTest {

    private val folders = listOf(
        FolderEntity(id = 1L, name = "rahul", nameNormalized = "rahul", parentFolderId = null),
        FolderEntity(id = 2L, name = "shubham", nameNormalized = "shubham", parentFolderId = null),
        FolderEntity(id = 3L, name = "aws", nameNormalized = "aws", parentFolderId = 1L),
        FolderEntity(id = 4L, name = "s3", nameNormalized = "s3", parentFolderId = 3L)
    )

    @Test
    fun immediateChildren_returnsOnlyRootFoldersAtRootLevel() {
        val roots = FolderPickerHierarchy.immediateChildren(folders, parentFolderId = null)
        assertEquals(listOf(1L, 2L), roots.map { it.id })
    }

    @Test
    fun immediateChildren_returnsOnlyDirectChildrenForNestedFolder() {
        val rahulChildren = FolderPickerHierarchy.immediateChildren(folders, parentFolderId = 1L)
        assertEquals(listOf(3L), rahulChildren.map { it.id })

        val awsChildren = FolderPickerHierarchy.immediateChildren(folders, parentFolderId = 3L)
        assertEquals(listOf(4L), awsChildren.map { it.id })

        val s3Children = FolderPickerHierarchy.immediateChildren(folders, parentFolderId = 4L)
        assertEquals(emptyList<Long>(), s3Children.map { it.id })
    }

    @Test
    fun buildBreadcrumbs_returnsOrderedChainFromRootToCurrent() {
        val crumbs = FolderPickerHierarchy.buildBreadcrumbs(folders, currentFolderId = 4L)
        assertEquals(listOf("rahul", "aws", "s3"), crumbs.map { it.name })
    }

    @Test
    fun resolveSafeFolderId_fallsBackToNullWhenFolderDeleted() {
        assertEquals(3L, FolderPickerHierarchy.resolveSafeFolderId(folders, 3L))
        assertNull(FolderPickerHierarchy.resolveSafeFolderId(folders, 999L))
    }

    @Test
    fun hasChildren_distinguishesParentAndLeafFolders() {
        assertTrue(FolderPickerHierarchy.hasChildren(folders, 1L))   // rahul -> aws
        assertTrue(FolderPickerHierarchy.hasChildren(folders, 3L))   // aws -> s3
        assertFalse(FolderPickerHierarchy.hasChildren(folders, 2L))  // shubham (leaf root)
        assertFalse(FolderPickerHierarchy.hasChildren(folders, 4L))  // s3 (leaf nested)
    }
}
