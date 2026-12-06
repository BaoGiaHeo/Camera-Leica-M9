package com.example.camui

/** Native libjpeg tile-resampling algorithms. Mode 0 preserves the legacy result. */
enum class JpegTileResampler(internal val nativeMode: Int) {
    BILINEAR(0),
    HQ_BICUBIC(1),
    LANCZOS3(2)
}

/** Nova 1 uses the six-tap Lanczos-3 resampler for the 60MP JPEG canvas. */
internal fun lunaNovaTileResampler(modeId: String): JpegTileResampler =
    if (modeId == LunaNovaCapturePolicy.MODE_NOVA_1) JpegTileResampler.LANCZOS3
    else JpegTileResampler.BILINEAR

internal fun novaUpscaleEngineName(modeId: String): String =
    if (modeId == LunaNovaCapturePolicy.MODE_NOVA_1) "Luna Nova 1 · Lanczos-3"
    else "Camera JPEG"
