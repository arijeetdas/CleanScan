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

    fun safeVersion(): Int = if (isAvailable) runCatching { nativeVersion() }.getOrDefault(0) else 0
}
