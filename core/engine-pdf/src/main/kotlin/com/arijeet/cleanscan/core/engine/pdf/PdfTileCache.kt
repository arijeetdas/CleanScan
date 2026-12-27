package com.arijeet.cleanscan.core.engine.pdf

import android.graphics.Bitmap
import android.util.LruCache
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Memory-bounded LRU cache for PdfRenderer page tiles and thumbnails.
 * Caps usage at 1/8th of available VM memory to prevent OOM on zoomed multi-page PDFs.
 */
@Singleton
class PdfTileCache @Inject constructor() {

    private val maxKb: Int = (Runtime.getRuntime().maxMemory() / 1024L / 8L).toInt().coerceIn(4096, 65536)

    private val cache = object : LruCache<String, Bitmap>(maxKb) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    fun get(key: String): Bitmap? = cache.get(key)?.takeIf { !it.isRecycled }

    fun put(key: String, bitmap: Bitmap) {
        if (!bitmap.isRecycled) {
            cache.put(key, bitmap)
        }
    }

    fun clear() {
        cache.evictAll()
    }
}
