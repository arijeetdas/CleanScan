package com.arijeet.cleanscan.core.tasks.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.arijeet.cleanscan.core.data.db.dao.TaskDao
import com.arijeet.cleanscan.core.tasks.staging.AtomicStagingManager
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * Sweeps orphaned staging directories left behind after unexpected process death or crashes.
 */
@HiltWorker
class CleanupWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val taskDao: TaskDao,
    private val stagingManager: AtomicStagingManager,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val activeIds = taskDao.getActiveTaskIds().toSet()
        stagingManager.sweepOrphanedStaging(activeIds)
        return Result.success()
    }
}
