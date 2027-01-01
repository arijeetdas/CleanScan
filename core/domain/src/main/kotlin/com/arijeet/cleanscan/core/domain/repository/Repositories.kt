package com.arijeet.cleanscan.core.domain.repository

import com.arijeet.cleanscan.core.domain.model.AppAccentColor
import com.arijeet.cleanscan.core.domain.model.AppPreferences
import com.arijeet.cleanscan.core.domain.model.Document
import com.arijeet.cleanscan.core.domain.model.DocumentPage
import com.arijeet.cleanscan.core.domain.model.SignaturePreset
import com.arijeet.cleanscan.core.domain.model.TaskRecord
import com.arijeet.cleanscan.core.domain.model.TaskSpec
import com.arijeet.cleanscan.core.domain.model.ThemePreference
import kotlinx.coroutines.flow.Flow

interface DocumentRepository {
    fun observeAllDocuments(): Flow<List<Document>>
    fun observeVaultDocuments(): Flow<List<Document>>
    fun searchDocumentsByOcr(query: String): Flow<List<Document>>
    suspend fun getDocumentById(id: String): Document?
    suspend fun getPagesForDocument(documentId: String): List<DocumentPage>
    suspend fun upsertDocument(document: Document, pages: List<DocumentPage>)
    suspend fun updatePageOcrText(pageId: String, ocrText: String)
    suspend fun deleteDocument(documentId: String)
}

interface PreferencesRepository {
    fun observePreferences(): Flow<AppPreferences>
    suspend fun setOnboardingCompleted(completed: Boolean, version: Int = 1)
    suspend fun setThemePreference(theme: ThemePreference)
    suspend fun setDynamicColorEnabled(enabled: Boolean)
    suspend fun setAccentColor(color: AppAccentColor)
    suspend fun setAmoledBlackEnabled(enabled: Boolean)
    suspend fun setBiometricVaultEnabled(enabled: Boolean)
    suspend fun setLauncherVisibility(scannerEnabled: Boolean, pdfEnabled: Boolean)
}

interface TaskOrchestrator {
    suspend fun enqueue(spec: TaskSpec): String
    suspend fun cancel(taskId: String)
    fun observeTask(taskId: String): Flow<TaskRecord?>
    fun observeActiveTasks(): Flow<List<TaskRecord>>
}

/**
 * Isolated encrypted storage for reusable Signature Presets.
 * Completely separate from DocumentRepository and Biometric Vault PDFs.
 */
interface SignaturePresetRepository {
    fun observePresets(): Flow<List<SignaturePreset>>
    suspend fun savePreset(name: String, pngBytes: ByteArray): SignaturePreset
    suspend fun loadPresetPngBytes(presetId: String): ByteArray?
    suspend fun deletePreset(presetId: String)
}
