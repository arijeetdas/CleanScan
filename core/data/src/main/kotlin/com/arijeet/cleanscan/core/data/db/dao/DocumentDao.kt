package com.arijeet.cleanscan.core.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.arijeet.cleanscan.core.data.db.entity.DocumentEntity
import com.arijeet.cleanscan.core.data.db.entity.DocumentOcrFtsEntity
import com.arijeet.cleanscan.core.data.db.entity.DocumentPageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentDao {

    @Query("SELECT * FROM documents WHERE is_vault_locked = 0 ORDER BY updated_at DESC")
    fun observeLibraryDocuments(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE is_vault_locked = 1 ORDER BY updated_at DESC")
    fun observeVaultDocuments(): Flow<List<DocumentEntity>>

    @Query(
        """
        SELECT d.* FROM documents d
        INNER JOIN document_ocr_fts fts ON d.id = fts.document_id
        WHERE document_ocr_fts MATCH :ftsQuery AND d.is_vault_locked = 0
        ORDER BY d.updated_at DESC
        """,
    )
    fun searchDocumentsByOcr(ftsQuery: String): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DocumentEntity?

    @Query("SELECT * FROM document_pages WHERE document_id = :documentId ORDER BY page_index ASC")
    suspend fun getPagesForDocument(documentId: String): List<DocumentPageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDocument(document: DocumentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPages(pages: List<DocumentPageEntity>)

    @Query("DELETE FROM document_ocr_fts WHERE document_id = :documentId")
    suspend fun deleteFtsForDocument(documentId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFts(entry: DocumentOcrFtsEntity)

    @Query("UPDATE document_pages SET ocr_text = :ocrText WHERE id = :pageId")
    suspend fun updatePageOcrText(pageId: String, ocrText: String)

    @Query("SELECT document_id FROM document_pages WHERE id = :pageId LIMIT 1")
    suspend fun getDocumentIdForPage(pageId: String): String?

    @Query("DELETE FROM documents WHERE id = :documentId")
    suspend fun deleteDocument(documentId: String)

    @Transaction
    suspend fun upsertDocumentWithPagesAndFts(
        document: DocumentEntity,
        pages: List<DocumentPageEntity>,
    ) {
        upsertDocument(document)
        upsertPages(pages)
        deleteFtsForDocument(document.id)
        val combinedOcr = pages.joinToString("\n") { it.ocrText }
        insertFts(
            DocumentOcrFtsEntity(
                documentId = document.id,
                title = document.title,
                ocrText = combinedOcr,
            ),
        )
    }
}
