package com.arijeet.cleanscan.core.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey val id: String,
    val title: String,
    @ColumnInfo(name = "doc_type") val docType: String,
    val folder: String,
    @ColumnInfo(name = "file_path") val filePath: String,
    @ColumnInfo(name = "size_bytes") val sizeBytes: Long,
    @ColumnInfo(name = "page_count") val pageCount: Int,
    @ColumnInfo(name = "is_vault_locked") val isVaultLocked: Boolean,
    @ColumnInfo(name = "is_digitally_signed") val isDigitallySigned: Boolean,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(
    tableName = "document_pages",
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["document_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["document_id", "page_index"])],
)
data class DocumentPageEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "document_id") val documentId: String,
    @ColumnInfo(name = "page_index") val pageIndex: Int,
    @ColumnInfo(name = "source_path") val sourcePath: String,
    @ColumnInfo(name = "recipe_json") val recipeJson: String,
    @ColumnInfo(name = "ocr_text") val ocrText: String,
)

@Fts4
@Entity(tableName = "document_ocr_fts")
data class DocumentOcrFtsEntity(
    @ColumnInfo(name = "document_id") val documentId: String,
    val title: String,
    @ColumnInfo(name = "ocr_text") val ocrText: String,
)

@Entity(
    tableName = "tasks",
    indices = [Index(value = ["status", "updated_at"])],
)
data class TaskEntity(
    @PrimaryKey
    @ColumnInfo(name = "task_id")
    val taskId: String,
    @ColumnInfo(name = "task_type") val taskType: String,
    @ColumnInfo(name = "payload_json") val payloadJson: String,
    val status: String,
    val progress: Int,
    @ColumnInfo(name = "current_step_label") val currentStepLabel: String,
    @ColumnInfo(name = "attempt_count") val attemptCount: Int,
    @ColumnInfo(name = "error_code") val errorCode: String? = null,
    @ColumnInfo(name = "error_message") val errorMessage: String? = null,
    @ColumnInfo(name = "output_document_id") val outputDocumentId: String? = null,
    @ColumnInfo(name = "staging_path") val stagingPath: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)
