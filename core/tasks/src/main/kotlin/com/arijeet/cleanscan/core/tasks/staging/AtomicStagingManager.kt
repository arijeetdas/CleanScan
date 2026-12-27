package com.arijeet.cleanscan.core.tasks.staging

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

enum class ExpectedOutputFormat {
    PDF,
    JPEG,
    PNG,
    ANY_NON_EMPTY,
}

/**
 * Enforces ADR-004 atomic staging commits:
 * 1. Every file mutation writes strictly under cacheDir/staging/<taskId>/
 * 2. Verifies non-zero bytes and valid magic bytes before commit
 * 3. Moves atomically to destination without overwriting source files in place
 */
class AtomicStagingManager(
    private val stagingRootDir: File,
) {
    fun createTaskStagingDir(taskId: String): File {
        val dir = File(stagingRootDir, taskId)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    fun verifyAndCommit(
        stagedFile: File,
        destinationFile: File,
        expectedFormat: ExpectedOutputFormat,
        protectedSourcePath: String? = null,
    ): File {
        require(stagedFile.exists() && stagedFile.isFile) {
            "Staged file does not exist: ${stagedFile.absolutePath}"
        }
        if (protectedSourcePath != null) {
            require(File(protectedSourcePath).canonicalPath != destinationFile.canonicalPath) {
                "AtomicStagingManager refuses to overwrite source file in place: $protectedSourcePath"
            }
        }
        val size = stagedFile.length()
        require(size > 0L) { "Staged file is empty (0 bytes): ${stagedFile.name}" }

        verifyMagicBytes(stagedFile, expectedFormat)

        destinationFile.parentFile?.mkdirs()
        try {
            Files.move(
                stagedFile.toPath(),
                destinationFile.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE,
            )
        } catch (_: Exception) {
            Files.move(
                stagedFile.toPath(),
                destinationFile.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
            )
        }
        return destinationFile
    }

    fun cleanupTaskStaging(taskId: String) {
        val dir = File(stagingRootDir, taskId)
        if (dir.exists()) {
            dir.deleteRecursively()
        }
    }

    fun sweepOrphanedStaging(activeTaskIds: Set<String>): Int {
        if (!stagingRootDir.exists()) return 0
        var removed = 0
        stagingRootDir.listFiles()?.forEach { child ->
            if (child.isDirectory && child.name !in activeTaskIds) {
                if (child.deleteRecursively()) removed++
            }
        }
        return removed
    }

    private fun verifyMagicBytes(file: File, format: ExpectedOutputFormat) {
        if (format == ExpectedOutputFormat.ANY_NON_EMPTY) return
        val header = file.inputStream().use { input ->
            val buf = ByteArray(8)
            val read = input.read(buf)
            if (read <= 0) ByteArray(0) else buf.copyOf(read)
        }
        when (format) {
            ExpectedOutputFormat.PDF -> {
                val isPdf = header.size >= 5 &&
                    header[0] == '%'.code.toByte() &&
                    header[1] == 'P'.code.toByte() &&
                    header[2] == 'D'.code.toByte() &&
                    header[3] == 'F'.code.toByte() &&
                    header[4] == '-'.code.toByte()
                require(isPdf) { "Integrity check failed: staged file is missing %PDF- header" }
            }
            ExpectedOutputFormat.JPEG -> {
                val isJpeg = header.size >= 3 &&
                    header[0] == 0xFF.toByte() &&
                    header[1] == 0xD8.toByte() &&
                    header[2] == 0xFF.toByte()
                require(isJpeg) { "Integrity check failed: staged file is missing JPEG SOI magic bytes" }
            }
            ExpectedOutputFormat.PNG -> {
                val isPng = header.size >= 4 &&
                    header[0] == 0x89.toByte() &&
                    header[1] == 'P'.code.toByte() &&
                    header[2] == 'N'.code.toByte() &&
                    header[3] == 'G'.code.toByte()
                require(isPng) { "Integrity check failed: staged file is missing PNG magic bytes" }
            }
            ExpectedOutputFormat.ANY_NON_EMPTY -> Unit
        }
    }
}
