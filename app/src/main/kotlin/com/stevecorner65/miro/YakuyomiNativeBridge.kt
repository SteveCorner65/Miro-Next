package com.stevecorner65.miro

/**
 * JNI bridge contract for the optional native `yakuyomi-engine` NCNN C++ library (`libyakuyomi_ncnn.so`).
 * Safely checks library presence at runtime and NEVER claims on-device inference is active unless
 * the compiled native library and verified model weights are actually loaded.
 */
object YakuyomiNativeBridge {
    const val LIBRARY_NAME = "yakuyomi_ncnn"

    val isNativeLibraryLoaded: Boolean by lazy {
        runCatching {
            System.loadLibrary(LIBRARY_NAME)
            true
        }.getOrDefault(false)
    }

    fun availabilitySummary(): String = if (isNativeLibraryLoaded) {
        "Native $LIBRARY_NAME loaded (ready to load verified NCNN models)."
    } else {
        "Native $LIBRARY_NAME not bundled in this build (compile via Android NDK + CMake to enable local NCNN inference)."
    }

    // Native entry points — resolved once `libyakuyomi_ncnn.so` is compiled and packaged.
    external fun nativeInit(modelsDirPath: String, threads: Int): Boolean
    external fun nativeDetectTextRegions(argbPixels: IntArray, width: Int, height: Int): String
    external fun nativeRecognizeText(argbPixels: IntArray, width: Int, height: Int, languageCode: String): String
    external fun nativeInpaintBackground(argbPixels: IntArray, maskPixels: ByteArray, width: Int, height: Int): IntArray
    external fun nativeRelease()
}
