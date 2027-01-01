package com.arijeet.cleanscan.core.engine.nativecore

/**
 * JNI bridge to the 16 KB-aligned Rust native kernel (`libcleanscan_core.so`).
 * Safe to query on JVM unit-test hosts where Android .so libraries are not loaded.
 */
object NativeKernelBridge {

    val isAvailable: Boolean = runCatching {
        System.loadLibrary("cleanscan_core")
        true
    }.getOrDefault(false)

    external fun nativeVersion(): Int

    external fun nativeUpscaleDocumentArgb(
        src: IntArray,
        srcW: Int,
        srcH: Int,
        dst: IntArray,
        dstW: Int,
        dstH: Int,
        strength: Float,
    ): Int

    fun safeVersion(): Int = if (isAvailable) runCatching { nativeVersion() }.getOrDefault(0) else 0

    /**
     * Runs the 3-pass Rust Document Super-Resolution kernel (edge-preserving de-ringing,
     * Scharr structure-tensor edge-directed bicubic upscaling, and two-color sub-pixel
     * anti-aliased text/diagram contour reconstruction).
     *
     * @return true if native SR executed successfully, false if unavailable or invalid args.
     */
    fun upscaleDocumentArgb(
        src: IntArray,
        srcW: Int,
        srcH: Int,
        dst: IntArray,
        dstW: Int,
        dstH: Int,
        strength: Float = 1.0f,
    ): Boolean {
        if (!isAvailable) return false
        return runCatching {
            nativeUpscaleDocumentArgb(src, srcW, srcH, dst, dstW, dstH, strength) == 0
        }.getOrDefault(false)
    }
}
