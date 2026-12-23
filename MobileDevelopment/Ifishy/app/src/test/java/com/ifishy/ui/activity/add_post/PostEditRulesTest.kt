package com.ifishy.ui.activity.add_post

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PostEditRulesTest {

    @Test
    fun isEditPostFormValid_rejectsBlankTitleOrContent() {
        assertFalse(isEditPostFormValid("   ", "Isi"))
        assertFalse(isEditPostFormValid("Judul", "   "))
        assertTrue(isEditPostFormValid(" Judul ", " Isi "))
    }

    @Test
    fun hasUnsavedPostEdit_detectsTitleContentAndImageChanges() {
        assertFalse(hasUnsavedPostEdit("Judul", "Isi", "Judul", "Isi", false))
        assertTrue(hasUnsavedPostEdit("Judul 2", "Isi", "Judul", "Isi", false))
        assertTrue(hasUnsavedPostEdit("Judul", "Isi 2", "Judul", "Isi", false))
        assertTrue(hasUnsavedPostEdit("Judul", "Isi", "Judul", "Isi", true))
    }
}
