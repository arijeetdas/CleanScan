package com.arijeet.cleanscan.core.tasks.staging

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class AtomicStagingManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun commitsValidPdfAndSweepsStaging() {
        val stagingRoot = tempFolder.newFolder("staging")
        val destDir = tempFolder.newFolder("docs")
        val manager = AtomicStagingManager(stagingRoot)

        val taskDir = manager.createTaskStagingDir("task-1")
        val stagedPdf = File(taskDir, "out.pdf").apply {
            writeBytes("%PDF-1.7\n%CleanScan".toByteArray())
        }
        val destPdf = File(destDir, "final.pdf")

        manager.verifyAndCommit(stagedPdf, destPdf, ExpectedOutputFormat.PDF)
        manager.cleanupTaskStaging("task-1")

        assertTrue(destPdf.exists())
        assertTrue(destPdf.length() > 0L)
        assertFalse(taskDir.exists())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsCorruptPdfMissingHeader() {
        val stagingRoot = tempFolder.newFolder("staging")
        val destDir = tempFolder.newFolder("docs")
        val manager = AtomicStagingManager(stagingRoot)

        val taskDir = manager.createTaskStagingDir("task-bad")
        val corrupt = File(taskDir, "corrupt.pdf").apply {
            writeText("NOT_A_PDF")
        }

        manager.verifyAndCommit(corrupt, File(destDir, "bad.pdf"), ExpectedOutputFormat.PDF)
    }

    @Test(expected = IllegalArgumentException::class)
    fun refusesToOverwriteSourceInPlace() {
        val stagingRoot = tempFolder.newFolder("staging")
        val source = tempFolder.newFile("original.pdf").apply {
            writeBytes("%PDF-1.7\norig".toByteArray())
        }
        val manager = AtomicStagingManager(stagingRoot)
        val taskDir = manager.createTaskStagingDir("task-overwrite")
        val staged = File(taskDir, "out.pdf").apply {
            writeBytes("%PDF-1.7\nnew".toByteArray())
        }

        manager.verifyAndCommit(
            stagedFile = staged,
            destinationFile = source,
            expectedFormat = ExpectedOutputFormat.PDF,
            protectedSourcePath = source.absolutePath,
        )
    }

    @Test
    fun sweepsOnlyOrphanedStagingDirs() {
        val stagingRoot = tempFolder.newFolder("staging")
        val manager = AtomicStagingManager(stagingRoot)
        manager.createTaskStagingDir("active-1")
        manager.createTaskStagingDir("orphan-1")
        manager.createTaskStagingDir("orphan-2")

        val removed = manager.sweepOrphanedStaging(activeTaskIds = setOf("active-1"))

        assertEquals(2, removed)
        assertTrue(File(stagingRoot, "active-1").exists())
        assertFalse(File(stagingRoot, "orphan-1").exists())
    }
}
