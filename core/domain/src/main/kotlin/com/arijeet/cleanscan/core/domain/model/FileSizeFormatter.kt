package com.arijeet.cleanscan.core.domain.model

import java.util.Locale

/**
 * Unified human-readable file size formatter across CleanScan & CleanScan PDF.
 * Any size over 1024 KB (>= 1024 KB / 1 MB) is displayed in MB; smaller sizes in KB.
 */
object FileSizeFormatter {
    const val BYTES_PER_KB = 1024L
    const val BYTES_PER_MB = 1024L * 1024L

    fun formatBytes(bytes: Long): String {
        val safeBytes = bytes.coerceAtLeast(0L)
        if (safeBytes >= BYTES_PER_MB) {
            return formatMb(safeBytes.toDouble() / BYTES_PER_MB.toDouble())
        }
        val kb = (safeBytes / BYTES_PER_KB).coerceAtLeast(1L)
        return "$kb KB"
    }

    fun formatKb(kb: Int): String {
        val safeKb = kb.coerceAtLeast(1)
        if (safeKb >= 1024) {
            return formatMb(safeKb.toDouble() / 1024.0)
        }
        return "$safeKb KB"
    }

    private fun formatMb(mb: Double): String {
        val formatted = String.format(Locale.US, "%.2f", mb)
            .trimEnd('0')
            .trimEnd('.')
        return "$formatted MB"
    }
}
