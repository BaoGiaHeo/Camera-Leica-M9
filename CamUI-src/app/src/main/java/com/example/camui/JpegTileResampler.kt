package com.example.camui

/** Native libjpeg tile-resampling algorithms. Mode 0 preserves the legacy result. */
internal enum class JpegTileResampler(val nativeMode: Int) {
    BILINEAR(0),
    HQ_BICUBIC(1),
    LUNA_UP_LANCZOS2(2)
}

/** Only the selected LunaDream version controls which output resampler is used. */
internal fun lunaDreamTileResampler(modeId: String): JpegTileResampler = when (modeId.lowercase()) {
    "luna20" -> JpegTileResampler.HQ_BICUBIC
    "luna30" -> JpegTileResampler.LUNA_UP_LANCZOS2
    else -> JpegTileResampler.BILINEAR
}

/** Human-readable output engine name, kept separate from the model's merge algorithm. */
internal fun lunaDreamUpscaleEngineName(modeId: String): String = when (lunaDreamTileResampler(modeId)) {
    JpegTileResampler.BILINEAR -> "Legacy"
    JpegTileResampler.HQ_BICUBIC -> "HQ"
    JpegTileResampler.LUNA_UP_LANCZOS2 -> "Luna UP"
}
