package com.example.camui

import android.hardware.camera2.CaptureRequest
import android.os.Build
import android.util.Log
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.core.Camera

internal enum class CameraZoomBackend {
    CAMERA2_ZOOM_RATIO,
    CAMERAX_ZOOM_RATIO,
    NO_ZOOM_RANGE
}

internal data class CameraZoomApplyResult(
    val backend: CameraZoomBackend,
    val appliedRatio: Float
)

/**
 * Apply optical zoom through Camera2's standard CONTROL_ZOOM_RATIO when the active
 * logical camera advertises a valid range. This lets a Camera HAL switch its physical
 * wide/tele lens even when the CameraX adapter exposes a narrower ZoomState.
 * If Camera2 does not expose the key/range, use CameraX's supported range; the
 * independent DigitalZoomProcessor handles only the remaining crop segment.
 */
internal fun applyCameraZoomRatio(
    camera: Camera,
    requestedRatio: Float,
    cameraXMinimum: Float,
    cameraXMaximum: Float,
    camera2Minimum: Float?,
    camera2Maximum: Float?
): CameraZoomApplyResult {
    val requested = requestedRatio.takeIf { it.isFinite() && it > 0f } ?: 1f
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
        canUseCamera2ZoomRatio(requested, camera2Minimum, camera2Maximum)
    ) {
        val options = CaptureRequestOptions.Builder()
            .setCaptureRequestOption(CaptureRequest.CONTROL_ZOOM_RATIO, requested)
            .build()
        return runCatching {
            Camera2CameraControl.from(camera.cameraControl).addCaptureRequestOptions(options)
            CameraZoomApplyResult(CameraZoomBackend.CAMERA2_ZOOM_RATIO, requested)
        }.onFailure {
            Log.w("FUJI_ZOOM_CONTROL", "Camera2 CONTROL_ZOOM_RATIO rejected; falling back to CameraX", it)
        }.getOrElse {
            val minimum = cameraXMinimum.takeIf { value -> value.isFinite() && value > 0f } ?: 1f
            val maximum = cameraXMaximum.takeIf { value -> value.isFinite() && value >= minimum } ?: minimum
            val fallback = requested.coerceIn(minimum, maximum)
            runCatching { camera.cameraControl.setZoomRatio(fallback) }
                .onFailure { fallbackFailure ->
                    Log.e("FUJI_ZOOM_CONTROL", "CameraX fallback zoom failed ratio=$fallback", fallbackFailure)
                }
            CameraZoomApplyResult(CameraZoomBackend.CAMERAX_ZOOM_RATIO, fallback)
        }
    }

    val minimum = cameraXMinimum.takeIf { it.isFinite() && it > 0f } ?: 1f
    val maximum = cameraXMaximum.takeIf { it.isFinite() && it >= minimum } ?: minimum
    val fallback = requested.coerceIn(minimum, maximum)
    return runCatching {
        camera.cameraControl.setZoomRatio(fallback)
        CameraZoomApplyResult(CameraZoomBackend.CAMERAX_ZOOM_RATIO, fallback)
    }.onFailure {
        Log.e("FUJI_ZOOM_CONTROL", "CameraX setZoomRatio failed ratio=$fallback", it)
    }.getOrElse {
        CameraZoomApplyResult(CameraZoomBackend.NO_ZOOM_RANGE, minimum)
    }
}
