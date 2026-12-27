package com.arijeet.cleanscan.core.tasks.di

import android.content.Context
import androidx.work.WorkManager
import com.arijeet.cleanscan.core.domain.model.TaskType
import com.arijeet.cleanscan.core.domain.repository.TaskOrchestrator
import com.arijeet.cleanscan.core.tasks.handler.TaskHandler
import com.arijeet.cleanscan.core.tasks.orchestrator.WorkManagerTaskOrchestrator
import com.arijeet.cleanscan.core.tasks.staging.AtomicStagingManager
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object TasksProvidesModule {

    @Provides
    @Singleton
    fun provideWorkManager(@ApplicationContext context: Context): WorkManager =
        WorkManager.getInstance(context)

    @Provides
    @Singleton
    fun provideAtomicStagingManager(@ApplicationContext context: Context): AtomicStagingManager =
        AtomicStagingManager(File(context.cacheDir, "staging"))
}

@Module
@InstallIn(SingletonComponent::class)
abstract class TasksBindsModule {

    @Binds
    @Singleton
    abstract fun bindTaskOrchestrator(impl: WorkManagerTaskOrchestrator): TaskOrchestrator

    @Multibinds
    abstract fun bindTaskHandlers(): Map<TaskType, TaskHandler>
}
