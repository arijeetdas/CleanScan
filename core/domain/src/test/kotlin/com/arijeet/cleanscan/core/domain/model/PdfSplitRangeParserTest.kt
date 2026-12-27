package com.arijeet.cleanscan.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfSplitRangeParserTest {

    @Test
    fun `parses multi-part range groups into exact 0-based page lists`() {
        val res = PdfSplitRangeParser.parseRangeGroups("1-4, 5-8, 9-12", totalPages = 12)
        assertTrue(res is SplitParseResult.Valid)
        val valid = res as SplitParseResult.Valid
        assertEquals(3, valid.outputFileCount)
        assertEquals(listOf(0, 1, 2, 3), valid.parts[0])
        assertEquals(listOf(4, 5, 6, 7), valid.parts[1])
        assertEquals(listOf(8, 9, 10, 11), valid.parts[2])
    }

    @Test
    fun `rejects reversed range and out-of-bounds page`() {
        assertTrue(PdfSplitRangeParser.parseRangeGroups("5-2", totalPages = 12) is SplitParseResult.Invalid)
        assertTrue(PdfSplitRangeParser.parseRangeGroups("1-99", totalPages = 12) is SplitParseResult.Invalid)
        assertTrue(PdfSplitRangeParser.parseRangeGroups("", totalPages = 12) is SplitParseResult.Invalid)
        assertTrue(PdfSplitRangeParser.parseRangeGroups("1", totalPages = 1) is SplitParseResult.Invalid)
    }

    @Test
    fun `splits every N pages accurately`() {
        val res = PdfSplitRangeParser.splitEveryN(totalPages = 10, pagesPerPart = 4)
        assertTrue(res is SplitParseResult.Valid)
        val valid = res as SplitParseResult.Valid
        assertEquals(3, valid.outputFileCount)
        assertEquals(listOf(0, 1, 2, 3), valid.parts[0])
        assertEquals(listOf(4, 5, 6, 7), valid.parts[1])
        assertEquals(listOf(8, 9), valid.parts[2])
    }
}
