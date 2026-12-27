package com.example.inkstudio.engine

import android.util.Log

/**
 * JNI bridge to `libvtracer_jni.so` (vtracer 1.1.0, MIT OR Apache-2.0). The library is loaded
 * once inside a `runCatching`, so a device whose ABI has no build (or a host unit test) simply
 * gets [available] = false and the caller falls back to the DrPTrace engine.
 */
object VtracerNative {
    private const val TAG = "VtracerNative"

    val available: Boolean by lazy {
        runCatching { System.loadLibrary("vtracer_jni") }.isSuccess
    }

    /** "vtracer 1.1.0" from the native library, or null when it is not loaded. */
    val version: String? by lazy {
        if (!available) null else runCatching { nativeVersion() }.getOrNull()
    }

    /** Latest progress: phase * 1000 + permille (1 segment, 2 compose, 3 optimise, 4 done). */
    fun progress(): Int = if (available) runCatching { nativeProgress() }.getOrDefault(0) else 0

    fun cancel() {
        if (available) runCatching { nativeCancel() }
    }

    /**
     * Traces ARGB pixels. Returns the raw line protocol (see [TraceProtocol]); never throws.
     */
    fun trace(argb: IntArray, width: Int, height: Int, cfg: IntArray): String {
        if (!available) return "ERR native library not loaded"
        return runCatching { nativeTrace(argb, width, height, cfg) }
            .getOrElse { e ->
                Log.w(TAG, "native trace failed", e)
                "ERR ${e.message ?: "native failure"}"
            }
    }

    // Config slots, mirrored in rust/vtracer_jni/src/lib.rs.
    const val CFG_MODE = 0
    const val CFG_MAX_COLORS = 1
    const val CFG_SPECKLE = 2
    const val CFG_SIMPLIFY_X100 = 3
    const val CFG_CORNER_DEG = 4
    const val CFG_LENGTH_X100 = 5
    const val CFG_SPLICE_DEG = 6
    const val CFG_MAX_ITERATIONS = 7
    const val CFG_OPTIMIZE = 8
    const val CFG_PATH_PRECISION = 9
    const val CFG_BINARY_THRESHOLD = 10
    const val CFG_COLOR_PRECISION = 11
    const val CFG_LAYER_DIFFERENCE = 12
    const val CFG_INVERT = 13

    @JvmStatic private external fun nativeTrace(argb: IntArray, width: Int, height: Int, cfg: IntArray): String
    @JvmStatic private external fun nativeCancel()
    @JvmStatic private external fun nativeProgress(): Int
    @JvmStatic private external fun nativeVersion(): String
}
