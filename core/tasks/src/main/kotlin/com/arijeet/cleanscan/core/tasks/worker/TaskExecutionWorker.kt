package com.arijeet.cleanscan.core.tasks.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.arijeet.cleanscan.core.data.db.dao.TaskDao
import com.arijeet.cleanscan.core.domain.model.TaskSpec
import com.arijeet.cleanscan.core.domain.model.TaskType
import com.arijeet.cleanscan.core.tasks.handler.TaskExecutionContext
import com.arijeet.cleanscan.core.tasks.handler.TaskHandler
import com.arijeet.cleanscan.core.tasks.staging.AtomicStagingManager
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import javax.inject.Provider

@HiltWorker
class TaskExecutionWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val taskDao: TaskDao,
    private val stagingManager: AtomicStagingManager,
    private val json: Json,
    private val handlers: Map<TaskType, @JvmSuppressWildcards Provider<TaskHandler>>,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val taskId = inputData.getString(KEY_TASK_ID) ?: return Result.failure()
        val entity = taskDao.getById(taskId) ?: return Result.failure()
        val stagingDir = stagingManager.createTaskStagingDir(taskId)

        taskDao.markRunning(
            taskId = taskId,
            stagingPath = stagingDir.absolutePath,
            updatedAt = System.currentTimeMillis(),
        )

        runCatching { setForeground(createForegroundInfo(taskId, "Starting offline task…", 0)) }

        return try {
            val spec = json.decodeFromString(TaskSpec.serializer(), entity.payloadJson)
            val handler = handlers[spec.taskType]?.get()
                ?: error("No TaskHandler registered for ${spec.taskType}")

            val executionResult = handler.execute(
                spec = spec,
                context = TaskExecutionContext(
                    taskId = taskId,
                    stagingDir = stagingDir,
                    onProgress = { progress, stepLabel ->
                        val clamped = progress.coerceIn(0, 100)
                        taskDao.updateProgress(
                            taskId = taskId,
                            progress = clamped,
                            stepLabel = stepLabel,
                            updatedAt = System.currentTimeMillis(),
                        )
                        runCatching { setForeground(createForegroundInfo(taskId, stepLabel, clamped)) }
                    },
                    isCancelled = { isStopped },
                ),
            )

            taskDao.markSucceeded(
                taskId = taskId,
                outputDocumentId = executionResult.outputDocumentId,
                updatedAt = System.currentTimeMillis(),
            )
            Result.success()
        } catch (cancelled: CancellationException) {
            taskDao.markCancelled(taskId, System.currentTimeMillis())
            throw cancelled
        } catch (t: Throwable) {
            taskDao.markFailed(
                taskId = taskId,
                errorCode = t::class.java.simpleName,
                errorMessage = t.message ?: "Task execution failed",
                updatedAt = System.currentTimeMillis(),
            )
            Result.failure()
        } finally {
            stagingManager.cleanupTaskStaging(taskId)
        }
    }

    private fun createForegroundInfo(taskId: String, stepLabel: String, progress: Int): ForegroundInfo {
        ensureNotificationChannel()
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setContentTitle("CleanScan Offline Task")
            .setContentText(stepLabel)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, progress, progress == 0)
            .build()

        val notificationId = taskId.hashCode()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                notificationId,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            ForegroundInfo(notificationId, notification)
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = applicationContext.getSystemService(NotificationManager::class.java)
            if (manager?.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Offline Document Processing",
                    NotificationManager.IMPORTANCE_LOW,
                )
                manager?.createNotificationChannel(channel)
            }
        }
    }

    companion object {
        const val KEY_TASK_ID = "task_id"
        private const val CHANNEL_ID = "cleanscan_tasks"
    }
}
