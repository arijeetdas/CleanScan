package com.arijeet.cleanscan.core.engine.media

import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest
import kotlin.math.min

/**
 * Repeatable JVM baseline benchmark measuring pure Kotlin pixel-kernel latency (ms)
 * for 12 MP (4000x3000) and 48 MP (8000x6000) buffers prior to Rust acceleration.
 */
class KotlinKernelBenchmarkTest {

    @Test
    fun benchmarkKotlinKernels12MpAnd48Mp() {
        val (filter12Ms, mosaic12Ms, sha12Ms) = runSuite(width = 4000, height = 3000)
        val (filter48Ms, _, _) = runSuite(width = 8000, height = 6000, runMosaicAndSha = false)

        println("BENCH_KOTLIN_12MP_FILTER_MS=$filter12Ms")
        println("BENCH_KOTLIN_12MP_MOSAIC_MS=$mosaic12Ms")
        println("BENCH_KOTLIN_12MP_SHA256_MS=$sha12Ms")
        println("BENCH_KOTLIN_48MP_FILTER_MS=$filter48Ms")

        assertTrue(filter12Ms >= 0L)
        assertTrue(filter48Ms >= 0L)
    }

    private fun runSuite(
        width: Int,
        height: Int,
        runMosaicAndSha: Boolean = true,
    ): Triple<Long, Long, Long> {
        val pixels = IntArray(width * height) { idx ->
            (0xFF shl 24) or ((idx and 0xFF) shl 16) or (((idx shr 3) and 0xFF) shl 8) or ((idx shr 6) and 0xFF)
        }

        // 1. Magic Color contrast/brightness filter
        val t0 = System.nanoTime()
        for (i in pixels.indices) {
            val p = pixels[i]
            val r = (((p shr 16) and 0xFF) * 118 / 100 - 12).coerceIn(0, 255)
            val g = (((p shr 8) and 0xFF) * 118 / 100 - 12).coerceIn(0, 255)
            val b = ((p and 0xFF) * 118 / 100 - 12).coerceIn(0, 255)
            pixels[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
        val filterMs = (System.nanoTime() - t0) / 1_000_000L

        if (!runMosaicAndSha) return Triple(filterMs, 0L, 0L)

        // 2. Irreversible Mosaic (25% central KYC region, 24px blocks)
        val t1 = System.nanoTime()
        val l = width / 4
        val r = width * 3 / 4
        val t = height / 4
        val b = height * 3 / 4
        val block = 24
        var y = t
        while (y < b) {
            val bh = min(block, b - y)
            var x = l
            while (x < r) {
                val bw = min(block, r - x)
                var sr = 0L
                var sg = 0L
                var sb = 0L
                for (by in y until y + bh) {
                    val row = by * width
                    for (bx in x until x + bw) {
                        val p = pixels[row + bx]
                        sr += (p shr 16) and 0xFF
                        sg += (p shr 8) and 0xFF
                        sb += p and 0xFF
                    }
                }
                val cnt = (bw * bh).coerceAtLeast(1)
                val avg = (0xFF shl 24) or (((sr / cnt).toInt()) shl 16) or (((sg / cnt).toInt()) shl 8) or (sb / cnt).toInt()
                for (by in y until y + bh) {
                    val row = by * width
                    for (bx in x until x + bw) {
                        pixels[row + bx] = avg
                    }
                }
                x += block
            }
            y += block
        }
        val mosaicMs = (System.nanoTime() - t1) / 1_000_000L

        // 3. SHA-256 over 12 MB payload (representative 12 MP JPEG/buffer)
        val bytes = ByteArray(12 * 1024 * 1024) { (it and 0xFF).toByte() }
        val t2 = System.nanoTime()
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val shaMs = (System.nanoTime() - t2) / 1_000_000L
        assertTrue(digest.size == 32)

        return Triple(filterMs, mosaicMs, shaMs)
    }
}
