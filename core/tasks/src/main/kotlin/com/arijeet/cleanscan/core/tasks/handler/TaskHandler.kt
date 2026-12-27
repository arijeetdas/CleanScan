package com.arijeet.cleanscan.core.tasks.handler

import com.arijeet.cleanscan.core.domain.model.TaskSpec
import com.arijeet.cleanscan.core.domain.model.TaskType
import dagger.MapKey
import java.io.File

data class TaskExecutionContext(
    val taskId: String,
    val stagingDir: File,
    val onProgress: suspend (progress: Int, stepLabel: String) -> Unit,
    val isCancelled: () -> Boolean,
)

data class TaskExecutionResult(
    val outputDocumentId: String? = null,
)

interface TaskHandler {
    suspend fun execute(spec: TaskSpec, context: TaskExecutionContext): TaskExecutionResult
}

@MapKey
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class TaskTypeKey(val value: TaskType)
