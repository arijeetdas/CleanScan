package com.arijeet.cleanscan.core.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.arijeet.cleanscan.core.data.db.entity.TaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: TaskEntity)

    @Query("SELECT * FROM tasks WHERE task_id = :taskId LIMIT 1")
    suspend fun getById(taskId: String): TaskEntity?

    @Query("SELECT * FROM tasks WHERE task_id = :taskId LIMIT 1")
    fun observeById(taskId: String): Flow<TaskEntity?>

    @Query("SELECT * FROM tasks WHERE status IN ('QUEUED', 'RUNNING') ORDER BY created_at ASC")
    fun observeActiveTasks(): Flow<List<TaskEntity>>

    @Query(
        """
        UPDATE tasks
        SET status = 'RUNNING', attempt_count = attempt_count + 1, staging_path = :stagingPath, updated_at = :updatedAt
        WHERE task_id = :taskId
        """,
    )
    suspend fun markRunning(taskId: String, stagingPath: String, updatedAt: Long)

    @Query(
        """
        UPDATE tasks
        SET progress = :progress, current_step_label = :stepLabel, updated_at = :updatedAt
        WHERE task_id = :taskId
        """,
    )
    suspend fun updateProgress(taskId: String, progress: Int, stepLabel: String, updatedAt: Long)

    @Query(
        """
        UPDATE tasks
        SET status = 'SUCCEEDED', progress = 100, current_step_label = 'Completed',
            output_document_id = :outputDocumentId, staging_path = NULL, updated_at = :updatedAt
        WHERE task_id = :taskId
        """,
    )
    suspend fun markSucceeded(taskId: String, outputDocumentId: String?, updatedAt: Long)

    @Query(
        """
        UPDATE tasks
        SET status = 'FAILED', error_code = :errorCode, error_message = :errorMessage, updated_at = :updatedAt
        WHERE task_id = :taskId
        """,
    )
    suspend fun markFailed(taskId: String, errorCode: String, errorMessage: String, updatedAt: Long)

    @Query(
        """
        UPDATE tasks
        SET status = 'CANCELLED', current_step_label = 'Cancelled', updated_at = :updatedAt
        WHERE task_id = :taskId
        """,
    )
    suspend fun markCancelled(taskId: String, updatedAt: Long)

    @Query("SELECT task_id FROM tasks WHERE status IN ('QUEUED', 'RUNNING')")
    suspend fun getActiveTaskIds(): List<String>
}
