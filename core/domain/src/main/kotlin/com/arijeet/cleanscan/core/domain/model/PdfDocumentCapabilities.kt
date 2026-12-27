package com.arijeet.cleanscan.core.domain.model

/**
 * Centralized, pure-Kotlin conditional UI & action availability resolver for CleanScan PDF Studio.
 * Single source of truth driving what tools are visible/enabled based on inspected PDF metadata & state.
 */
data class PdfDocumentCapabilities(
    val hasOpenDocument: Boolean,
    val isCorruptOrUnreadable: Boolean,
    val showPasswordLock: Boolean,
    val showPasswordUnlock: Boolean,
    val showSaveUnlockedCopy: Boolean,
    val isEditingAllowed: Boolean,
    val showSignedBanner: Boolean,
    val canSplit: Boolean,
    val canReorderPages: Boolean,
    val canDeletePage: Boolean,
    val canDirectExportText: Boolean,
    val requiresOcrForTextExport: Boolean,
    val canUndo: Boolean,
    val canRedo: Boolean,
    val showDirtyBackConfirm: Boolean,
    val metadataTagCount: Int,
    val isMetadataClean: Boolean,
    val showFlattenAnnotations: Boolean,
    val isAlreadyUnderCompressTarget: Boolean,
) {
    companion object {
        fun resolve(
            metadata: PdfMetadata?,
            livePageCount: Int,
            isEncryptedLocked: Boolean,
            wasUnlockedInSession: Boolean,
            isSignedReadOnlyLock: Boolean,
            isDirty: Boolean,
            canUndo: Boolean,
            canRedo: Boolean,
            targetCompressKb: Int,
            hasLoadError: Boolean,
            hasCachedOcrText: Boolean = false,
        ): PdfDocumentCapabilities {
            if (hasLoadError || metadata == null) {
                return PdfDocumentCapabilities(
                    hasOpenDocument = false,
                    isCorruptOrUnreadable = hasLoadError,
                    showPasswordLock = false,
                    showPasswordUnlock = false,
                    showSaveUnlockedCopy = false,
                    isEditingAllowed = false,
                    showSignedBanner = false,
                    canSplit = false,
                    canReorderPages = false,
                    canDeletePage = false,
                    canDirectExportText = false,
                    requiresOcrForTextExport = false,
                    canUndo = false,
                    canRedo = false,
                    showDirtyBackConfirm = false,
                    metadataTagCount = 0,
                    isMetadataClean = true,
                    showFlattenAnnotations = false,
                    isAlreadyUnderCompressTarget = false,
                )
            }

            // Mutual exclusion: NEVER show Lock & Unlock side-by-side!
            val showUnlock = isEncryptedLocked
            val showLock = !isEncryptedLocked && !wasUnlockedInSession && !metadata.isEncrypted
            val showSaveUnlocked = wasUnlockedInSession && !isEncryptedLocked

            val editingAllowed = !isEncryptedLocked && !isSignedReadOnlyLock
            val multiPage = livePageCount >= 2
            val hasText = metadata.embeddedTextCharCount > 0 || hasCachedOcrText
            val tagCount = metadata.metadataTags.size
            val underTarget = metadata.sizeBytes > 0L && metadata.sizeBytes <= targetCompressKb.toLong() * 1024L

            return PdfDocumentCapabilities(
                hasOpenDocument = true,
                isCorruptOrUnreadable = false,
                showPasswordLock = showLock,
                showPasswordUnlock = showUnlock,
                showSaveUnlockedCopy = showSaveUnlocked,
                isEditingAllowed = editingAllowed,
                showSignedBanner = isSignedReadOnlyLock,
                canSplit = editingAllowed && multiPage,
                canReorderPages = editingAllowed && multiPage,
                canDeletePage = editingAllowed && multiPage,
                canDirectExportText = !isEncryptedLocked && hasText,
                requiresOcrForTextExport = !isEncryptedLocked && !hasText,
                canUndo = editingAllowed && canUndo,
                canRedo = editingAllowed && canRedo,
                showDirtyBackConfirm = editingAllowed && isDirty,
                metadataTagCount = tagCount,
                isMetadataClean = tagCount == 0,
                showFlattenAnnotations = editingAllowed && metadata.hasAnnotationsOrForms,
                isAlreadyUnderCompressTarget = underTarget,
            )
        }
    }
}
