package com.arijeet.cleanscan.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class FileSizeFormatterTest {

    @Test
    fun `sizes below 1024 KB display in KB`() {
        assertEquals("1 KB", FileSizeFormatter.formatBytes(0L))
        assertEquals("1 KB", FileSizeFormatter.formatBytes(512L))
        assertEquals("200 KB", FileSizeFormatter.formatBytes(200L * 1024L))
        assertEquals("1023 KB", FileSizeFormatter.formatBytes(1023L * 1024L))
        assertEquals("500 KB", FileSizeFormatter.formatKb(500))
        assertEquals("1023 KB", FileSizeFormatter.formatKb(1023))
    }

    @Test
    fun `sizes at or above 1024 KB display cleanly in MB`() {
        assertEquals("1 MB", FileSizeFormatter.formatBytes(1024L * 1024L))
        assertEquals("1.5 MB", FileSizeFormatter.formatBytes(1536L * 1024L))
        assertEquals("2.25 MB", FileSizeFormatter.formatBytes(2304L * 1024L))
        assertEquals("1 MB", FileSizeFormatter.formatKb(1024))
        assertEquals("2 MB", FileSizeFormatter.formatKb(2048))
        assertEquals("4.88 MB", FileSizeFormatter.formatKb(5000))
    }
}
