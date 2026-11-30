package com.example.camui

/**
 * Camera2 still-processing modes borrowed from XPAN's single-JPEG capture path.
 *
 * These modes are deliberately restricted to ordinary single-photo captures. Multi-frame
 * computational captures keep their separate FAST/HAL request policy so LunaDream/NightShot
 * burst cadence and model inputs are not changed.
 */
internal data class Camera2StillCaptureQualityModes(
    val noiseReduction: Int?,
    val edge: Int?
)

internal fun selectCamera2StillCaptureQualityModes(
    ordinarySinglePhoto: Boolean,
    availableNoiseReductionModes: Set<Int>,
    availableEdgeModes: Set<Int>,
    highQualityNoiseReductionMode: Int,
    highQualityEdgeMode: Int
): Camera2StillCaptureQualityModes {
    if (!ordinarySinglePhoto) {
        return Camera2StillCaptureQualityModes(noiseReduction = null, edge = null)
    }
    return Camera2StillCaptureQualityModes(
        noiseReduction = highQualityNoiseReductionMode
            .takeIf { it in availableNoiseReductionModes },
        edge = highQualityEdgeMode
            .takeIf { it in availableEdgeModes }
    )
}
