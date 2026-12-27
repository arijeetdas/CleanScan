package com.arijeet.cleanscan.core.data.repository

import com.arijeet.cleanscan.core.data.db.dao.DocumentDao
import com.arijeet.cleanscan.core.data.db.entity.DocumentEntity
import com.arijeet.cleanscan.core.data.db.entity.DocumentOcrFtsEntity
import com.arijeet.cleanscan.core.data.db.entity.DocumentPageEntity
import com.arijeet.cleanscan.core.domain.model.Document
import com.arijeet.cleanscan.core.domain.model.DocumentPage
import com.arijeet.cleanscan.core.domain.model.DocumentType
import com.arijeet.cleanscan.core.domain.model.PageRecipe
import com.arijeet.cleanscan.core.domain.repository.DocumentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomDocumentRepository @Inject constructor(
    private val documentDao: DocumentDao,
    private val json: Json,
) : DocumentRepository {

    override fun observeAllDocuments(): Flow<List<Document>> =
        documentDao.observeLibraryDocuments().map { list -> list.map { it.toDomain() } }

    override fun observeVaultDocuments(): Flow<List<Document>> =
        documentDao.observeVaultDocuments().map { list -> list.map { it.toDomain() } }

    override fun searchDocumentsByOcr(query: String): Flow<List<Document>> {
        val sanitized = sanitizeFtsQuery(query)
        if (sanitized.isBlank()) return observeAllDocuments()
        return documentDao.searchDocumentsByOcr(sanitized).map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getDocumentById(id: String): Document? =
        documentDao.getById(id)?.toDomain()

    override suspend fun getPagesForDocument(documentId: String): List<DocumentPage> =
        documentDao.getPagesForDocument(documentId).map { it.toDomain(json) }

    override suspend fun upsertDocument(document: Document, pages: List<DocumentPage>) {
        documentDao.upsertDocumentWithPagesAndFts(
            document = document.toEntity(),
            pages = pages.map { it.toEntity(json) },
        )
    }

    override suspend fun updatePageOcrText(pageId: String, ocrText: String) {
        documentDao.updatePageOcrText(pageId, ocrText)
        val docId = documentDao.getDocumentIdForPage(pageId) ?: return
        val doc = documentDao.getById(docId) ?: return
        val allPages = documentDao.getPagesForDocument(docId)
        documentDao.deleteFtsForDocument(docId)
        documentDao.insertFts(
            DocumentOcrFtsEntity(
                documentId = docId,
                title = doc.title,
                ocrText = allPages.joinToString("\n") { it.ocrText },
            ),
        )
    }

    override suspend fun deleteDocument(documentId: String) {
        documentDao.deleteFtsForDocument(documentId)
        documentDao.deleteDocument(documentId)
    }

    private fun sanitizeFtsQuery(raw: String): String =
        raw.trim()
            .replace(Regex("""[^\p{L}\p{N}\s]"""), " ")
            .split(Regex("""\s+"""))
            .filter { it.isNotBlank() }
            .joinToString(" ") { "$it*" }
}

private fun DocumentEntity.toDomain(): Document = Document(
    id = id,
    title = title,
    docType = runCatching { DocumentType.valueOf(docType) }.getOrDefault(DocumentType.DOCUMENT),
    folder = folder,
    filePath = filePath,
    sizeBytes = sizeBytes,
    pageCount = pageCount,
    isVaultLocked = isVaultLocked,
    isDigitallySigned = isDigitallySigned,
    createdAtEpochMs = createdAt,
    updatedAtEpochMs = updatedAt,
)

private fun Document.toEntity(): DocumentEntity = DocumentEntity(
    id = id,
    title = title,
    docType = docType.name,
    folder = folder,
    filePath = filePath,
    sizeBytes = sizeBytes,
    pageCount = pageCount,
    isVaultLocked = isVaultLocked,
    isDigitallySigned = isDigitallySigned,
    createdAt = createdAtEpochMs,
    updatedAt = updatedAtEpochMs,
)

private fun DocumentPageEntity.toDomain(json: Json): DocumentPage = DocumentPage(
    id = id,
    documentId = documentId,
    pageIndex = pageIndex,
    sourcePath = sourcePath,
    recipe = runCatching { json.decodeFromString(PageRecipe.serializer(), recipeJson) }
        .getOrDefault(PageRecipe()),
    ocrText = ocrText,
)

private fun DocumentPage.toEntity(json: Json): DocumentPageEntity = DocumentPageEntity(
    id = id,
    documentId = documentId,
    pageIndex = pageIndex,
    sourcePath = sourcePath,
    recipeJson = json.encodeToString(PageRecipe.serializer(), recipe),
    ocrText = ocrText,
)
