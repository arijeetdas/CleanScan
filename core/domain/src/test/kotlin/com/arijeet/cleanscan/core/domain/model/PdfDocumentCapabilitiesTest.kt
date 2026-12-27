package com.arijeet.cleanscan.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfDocumentCapabilitiesTest {

    private fun normalMeta(pages: Int = 5, chars: Int = 120, sizeBytes: Long = 350_000L) = PdfMetadata(
        pageCount = pages,
        sizeBytes = sizeBytes,
        embeddedTextCharCount = chars,
        isEncrypted = false,
        metadataTags = mapOf("Author" to "Test User", "Producer" to "Skia"),
        hasAnnotationsOrForms = true,
    )

    @Test
    fun `unencrypted pdf shows Lock and hides Unlock`() {
        val caps = PdfDocumentCapabilities.resolve(
            metadata = normalMeta(),
            livePageCount = 5,
            isEncryptedLocked = false,
            wasUnlockedInSession = false,
            isSignedReadOnlyLock = false,
            isDirty = false,
            canUndo = false,
            canRedo = false,
            targetCompressKb = 200,
            hasLoadError = false,
        )
        assertTrue(caps.showPasswordLock)
        assertFalse(caps.showPasswordUnlock)
        assertFalse(caps.showSaveUnlockedCopy)
        assertTrue(caps.isEditingAllowed)
        assertTrue(caps.canSplit)
        assertTrue(caps.canReorderPages)
        assertTrue(caps.canDeletePage)
        assertEquals(2, caps.metadataTagCount)
        assertFalse(caps.isMetadataClean)
        assertFalse(caps.isAlreadyUnderCompressTarget)
    }

    @Test
    fun `encrypted locked pdf shows Unlock only and disables editing`() {
        val caps = PdfDocumentCapabilities.resolve(
            metadata = normalMeta().copy(isEncrypted = true),
            livePageCount = 0,
            isEncryptedLocked = true,
            wasUnlockedInSession = false,
            isSignedReadOnlyLock = false,
            isDirty = false,
            canUndo = false,
            canRedo = false,
            targetCompressKb = 200,
            hasLoadError = false,
        )
        assertFalse(caps.showPasswordLock)
        assertTrue(caps.showPasswordUnlock)
        assertFalse(caps.isEditingAllowed)
        assertFalse(caps.canSplit)
        assertFalse(caps.canReorderPages)
        assertFalse(caps.canDeletePage)
    }

    @Test
    fun `session unlocked pdf shows Save Unlocked Copy and hides Lock`() {
        val caps = PdfDocumentCapabilities.resolve(
            metadata = normalMeta(),
            livePageCount = 5,
            isEncryptedLocked = false,
            wasUnlockedInSession = true,
            isSignedReadOnlyLock = false,
            isDirty = false,
            canUndo = false,
            canRedo = false,
            targetCompressKb = 200,
            hasLoadError = false,
        )
        assertFalse(caps.showPasswordLock)
        assertFalse(caps.showPasswordUnlock)
        assertTrue(caps.showSaveUnlockedCopy)
        assertTrue(caps.isEditingAllowed)
    }

    @Test
    fun `single page pdf disables Split, Reorder, and Delete`() {
        val caps = PdfDocumentCapabilities.resolve(
            metadata = normalMeta(pages = 1, sizeBytes = 90_000L),
            livePageCount = 1,
            isEncryptedLocked = false,
            wasUnlockedInSession = false,
            isSignedReadOnlyLock = false,
            isDirty = false,
            canUndo = false,
            canRedo = false,
            targetCompressKb = 200,
            hasLoadError = false,
        )
        assertFalse(caps.canSplit)
        assertFalse(caps.canReorderPages)
        assertFalse(caps.canDeletePage)
        assertTrue(caps.isAlreadyUnderCompressTarget)
    }

    @Test
    fun `image-only pdf routes text export to OCR`() {
        val caps = PdfDocumentCapabilities.resolve(
            metadata = normalMeta(chars = 0),
            livePageCount = 2,
            isEncryptedLocked = false,
            wasUnlockedInSession = false,
            isSignedReadOnlyLock = false,
            isDirty = true,
            canUndo = true,
            canRedo = false,
            targetCompressKb = 200,
            hasLoadError = false,
        )
        assertFalse(caps.canDirectExportText)
        assertTrue(caps.requiresOcrForTextExport)
        assertTrue(caps.showDirtyBackConfirm)
    }

    @Test
    fun `corrupt pdf disables all viewer and editing capabilities`() {
        val caps = PdfDocumentCapabilities.resolve(
            metadata = null,
            livePageCount = 0,
            isEncryptedLocked = false,
            wasUnlockedInSession = false,
            isSignedReadOnlyLock = false,
            isDirty = false,
            canUndo = false,
            canRedo = false,
            targetCompressKb = 200,
            hasLoadError = true,
        )
        assertTrue(caps.isCorruptOrUnreadable)
        assertFalse(caps.hasOpenDocument)
        assertFalse(caps.isEditingAllowed)
    }
}
