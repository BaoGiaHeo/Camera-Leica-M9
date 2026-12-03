package com.example.camui

/** Native libjpeg tile-resampling algorithms. Mode 0 preserves the legacy result. */
enum class JpegTileResampler(internal val nativeMode: Int) {
    BILINEAR(0),
    HQ_BICUBIC(1),
    LUNA_UP_LANCZOS3(2)
}

/** Only the selected LunaDream version controls which output resampler is used. */
internal fun lunaDreamTileResampler(modeId: String): JpegTileResampler = when (modeId) {
    "luna10" -> JpegTileResampler.HQ_BICUBIC
    "luna20" -> JpegTileResampler.LUNA_UP_LANCZOS3
    else -> JpegTileResampler.BILINEAR
}

/** Human-readable output engine name, kept separate from the model's merge algorithm. */
internal fun lunaDreamUpscaleEngineName(modeId: String): String = when (lunaDreamTileResampler(modeId)) {
    JpegTileResampler.BILINEAR -> "Legacy"
    JpegTileResampler.HQ_BICUBIC -> "LunaDream 1.0"
    JpegTileResampler.LUNA_UP_LANCZOS3 -> "LunaDream 2.0"
}
