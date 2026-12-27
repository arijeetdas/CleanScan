package com.arijeet.cleanscan.core.tasks.orchestrator

import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.arijeet.cleanscan.core.data.db.dao.TaskDao
import com.arijeet.cleanscan.core.data.db.entity.TaskEntity
import com.arijeet.cleanscan.core.domain.model.TaskRecord
import com.arijeet.cleanscan.core.domain.model.TaskSpec
import com.arijeet.cleanscan.core.domain.model.TaskStatus
import com.arijeet.cleanscan.core.domain.model.TaskType
import com.arijeet.cleanscan.core.domain.repository.TaskOrchestrator
import com.arijeet.cleanscan.core.tasks.worker.CleanupWorker
import com.arijeet.cleanscan.core.tasks.worker.TaskExecutionWorker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkManagerTaskOrchestrator @Inject constructor(
    private val taskDao: TaskDao,
    private val workManager: WorkManager,
    private val json: Json,
) : TaskOrchestrator {

    override suspend fun enqueue(spec: TaskSpec): String {
        val taskId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val payloadJson = json.encodeToString(TaskSpec.serializer(), spec)

        // Persist QUEUED record in Room first so state survives immediate process death.
        taskDao.upsert(
            TaskEntity(
                taskId = taskId,
                taskType = spec.taskType.name,
                payloadJson = payloadJson,
                status = TaskStatus.QUEUED.name,
                progress = 0,
                currentStepLabel = "Queued",
                attemptCount = 0,
                createdAt = now,
                updatedAt = now,
            ),
        )

        val request = OneTimeWorkRequestBuilder<TaskExecutionWorker>()
            .setInputData(workDataOf(TaskExecutionWorker.KEY_TASK_ID to taskId))
            .addTag(taskId)
            .build()

        workManager.enqueueUniqueWork(
            "task_$taskId",
            ExistingWorkPolicy.KEEP,
            request,
        )
        return taskId
    }

    override suspend fun cancel(taskId: String) {
        workManager.cancelUniqueWork("task_$taskId")
        taskDao.markCancelled(taskId, System.currentTimeMillis())
    }

    override fun observeTask(taskId: String): Flow<TaskRecord?> =
        taskDao.observeById(taskId).map { it?.toDomain() }

    override fun observeActiveTasks(): Flow<List<TaskRecord>> =
        taskDao.observeActiveTasks().map { list -> list.map { it.toDomain() } }

    fun scheduleStartupCleanup() {
        val cleanup = OneTimeWorkRequestBuilder<CleanupWorker>().build()
        workManager.enqueueUniqueWork(
            "cleanscan_staging_cleanup",
            ExistingWorkPolicy.KEEP,
            cleanup,
        )
    }
}

private fun TaskEntity.toDomain(): TaskRecord = TaskRecord(
    taskId = taskId,
    taskType = runCatching { TaskType.valueOf(taskType) }.getOrDefault(TaskType.RUN_OCR_INDEX),
    payloadJson = payloadJson,
    status = runCatching { TaskStatus.valueOf(status) }.getOrDefault(TaskStatus.QUEUED),
    progress = progress,
    currentStepLabel = currentStepLabel,
    attemptCount = attemptCount,
    errorCode = errorCode,
    errorMessage = errorMessage,
    outputDocumentId = outputDocumentId,
    stagingPath = stagingPath,
    createdAtEpochMs = createdAt,
    updatedAtEpochMs = updatedAt,
)
