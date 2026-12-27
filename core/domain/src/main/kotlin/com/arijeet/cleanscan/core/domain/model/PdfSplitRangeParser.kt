package com.arijeet.cleanscan.core.domain.model

/**
 * Pure-Kotlin PDF Split range & interval parser with strict inline validation.
 * Supports:
 * - Multi-part groups: "1-4, 5-8, 9-12" -> 3 parts (each part is a list of 0-based page indices)
 * - Single pages & ranges: "1, 3-5, 8" -> 3 parts (or combined into 1 PDF if caller merges)
 * - Every-N-pages split: splitEveryN(totalPages = 12, chunkSize = 4) -> 3 parts
 */
sealed interface SplitParseResult {
    data class Valid(val parts: List<List<Int>>) : SplitParseResult {
        val outputFileCount: Int get() = parts.size
    }

    data class Invalid(val reason: String) : SplitParseResult
}

object PdfSplitRangeParser {

    fun parseRangeGroups(expression: String, totalPages: Int): SplitParseResult {
        if (totalPages < 2) {
            return SplitParseResult.Invalid("Split requires a multi-page PDF (at least 2 pages)")
        }
        val tokens = expression.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (tokens.isEmpty()) {
            return SplitParseResult.Invalid("Enter page ranges like 1-4, 5-8")
        }

        val parts = mutableListOf<List<Int>>()
        for (token in tokens) {
            if ("-" in token) {
                val pieces = token.split("-").map { it.trim() }
                if (pieces.size != 2) {
                    return SplitParseResult.Invalid("Invalid range syntax: \"$token\"")
                }
                val start = pieces[0].toIntOrNull()
                    ?: return SplitParseResult.Invalid("Invalid start page in \"$token\"")
                val end = pieces[1].toIntOrNull()
                    ?: return SplitParseResult.Invalid("Invalid end page in \"$token\"")
                if (start < 1 || end < 1) {
                    return SplitParseResult.Invalid("Page numbers must start at 1 (\"$token\")")
                }
                if (start > end) {
                    return SplitParseResult.Invalid("Reversed range \"$token\" (start > end)")
                }
                if (end > totalPages) {
                    return SplitParseResult.Invalid("Page $end exceeds document page count ($totalPages)")
                }
                parts += (start..end).map { it - 1 }
            } else {
                val page = token.toIntOrNull()
                    ?: return SplitParseResult.Invalid("Invalid page number: \"$token\"")
                if (page < 1 || page > totalPages) {
                    return SplitParseResult.Invalid("Page $page is out of bounds (1..$totalPages)")
                }
                parts += listOf(page - 1)
            }
        }
        return SplitParseResult.Valid(parts)
    }

    fun splitEveryN(totalPages: Int, pagesPerPart: Int): SplitParseResult {
        if (totalPages < 2) {
            return SplitParseResult.Invalid("Split requires at least 2 pages")
        }
        if (pagesPerPart < 1 || pagesPerPart >= totalPages) {
            return SplitParseResult.Invalid("Chunk size must be between 1 and ${totalPages - 1}")
        }
        val parts = (0 until totalPages).chunked(pagesPerPart)
        return SplitParseResult.Valid(parts)
    }
}
