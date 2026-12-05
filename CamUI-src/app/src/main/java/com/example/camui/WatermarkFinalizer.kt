package com.example.camui

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import android.util.Log

/**
 * Last safety check at the final-save boundary. The sink verifies the EXIF marker
 * and the watermark-region pixel sample. If the marker is absent, this finalizer
 * attempts one final WatermarkStage/ImageSink pass and records a red warning if it
 * still cannot prove the selected watermark state.
 */
internal object WatermarkFinalizer {
    private const val TAG = "FUJI_WATERMARK_FINALIZER"

    fun ensure(
        context: Context,
        uri: Uri,
        focal: String,
        aperture: String,
        shutter: String,
        iso: String,
        captureTimestampMillis: Long,
        onStageDuration: ((String, Long) -> Unit)? = null,
        forceSkipWatermark: Boolean = false,
        applyFilter: Boolean = true,
        onFilterCommitted: ((Boolean) -> Unit)? = null,
        requirePhotoContentRect: Boolean = false,
        filterPresetOverride: String? = null
    ): Boolean {
        val startedAtMs = SystemClock.elapsedRealtime()
        val stageTimingCallback: (String, Long) -> Unit = { stage, durationMs ->
            Log.i(TAG, "STAGE stage=$stage durationMs=$durationMs uri=$uri")
            onStageDuration?.invoke(stage, durationMs)
        }
        val enabled = !forceSkipWatermark && WatermarkPreferences.isEnabled(context)
        val expected = if (enabled) "FM-WM=1" else "FM-WM=0"
        val preferences = context.getSharedPreferences("fujifilm_settings", Context.MODE_PRIVATE)
        val selectedFilter = (filterPresetOverride
            ?: preferences.getString("selected_filter", "None")
            ?: "None").trim()
        val tonePadActive = isNightShotTonePadEnabled(
            nightShotMode = preferences.getString("nightshot_mode", "off"),
            storedEnabled = preferences.getBoolean("nightshot_tone_pad_enabled", false),
            cameraMode = preferences.getString("camera_mode", "Pro"),
            lunaDreamMode = preferences.getString("lunadream_mode", "off")
        )
        val toneIntensity = preferences.getFloat("nightshot_tone_pad_intensity", 1f).coerceIn(0f, 1f)
        val tonePadHasAdjustment = tonePadActive && (
            kotlin.math.abs(preferences.getFloat("nightshot_tone_pad_x", 0f).coerceIn(-1f, 1f) * toneIntensity) > 0.001f ||
                kotlin.math.abs(preferences.getFloat("nightshot_tone_pad_y", 0f).coerceIn(-1f, 1f) * toneIntensity) > 0.001f
            )
        val filterRequested = applyFilter && (
            !isNeutralFilmLookPreset(selectedFilter) ||
                tonePadHasAdjustment
            )
        // A watermark-only recovery may preserve the photo, but it must never be reported
        // as a successful filtered export when the requested LUT/tone operation failed.
        var filterCommitted = !filterRequested
        val filterCommitCallback: ((Boolean) -> Unit)? = { committed ->
            filterCommitted = committed
            onFilterCommitted?.invoke(committed)
        }
        val existing = ImageSink.readWatermarkMarker(context, uri)
        val existingPhotoContentPixels = if (
            enabled && !filterRequested && requirePhotoContentRect && existing == "FM-WM=1"
        ) {
            PhotoOutputResolution.readWatermarkedPhotoContentPixels(context, uri)
        } else null
        val existingWatermarkPixelsVerified =
            enabled && !filterRequested && existing == "FM-WM=1" &&
                ImageSink.verifyStoredWatermark(context, uri)
        if (canReuseExistingFinalizedPhoto(
                watermarkEnabled = enabled,
                existingMarker = existing,
                watermarkPixelsVerified = existingWatermarkPixelsVerified,
                photoContentPixels = existingPhotoContentPixels,
                requirePhotoContentRect = requirePhotoContentRect,
                filterRequested = filterRequested
            )
        ) {
            Log.i(
                TAG,
                "FINALIZER_REUSE uri=$uri marker=$existing filterRequested=$filterRequested " +
                    "preflightMs=${SystemClock.elapsedRealtime() - startedAtMs}"
            )
            return true
        }
        if (enabled && requirePhotoContentRect && existing == "FM-WM=1" &&
            existingPhotoContentPixels == null
        ) {
            val warning = "CẢNH BÁO: FM-WM=1 có nhưng thiếu FM-WM-PHOTO-RECT; đang dựng lại watermark và vùng ảnh."
            CaptureDiagnostics.recordWarning(context, warning)
            Log.w(TAG, "$warning uri=$uri")
        }
        if (enabled && !filterRequested && existing == "FM-WM=1" && !existingWatermarkPixelsVerified) {
            val warning = "CẢNH BÁO ĐỎ: EXIF FM-WM=1 tồn tại nhưng vùng pixel watermark không xác minh được; đang thử đóng watermark lại."
            CaptureDiagnostics.recordWarning(context, warning)
            Log.e(TAG, "$warning uri=$uri")
        }

        val markerBeforeRender = existing
        val renderStartedAtMs = SystemClock.elapsedRealtime()
        var rendered = runCatching {
            applyCameraWatermark(
                context = context,
                uri = uri,
                focal = focal,
                aperture = aperture,
                shutter = shutter,
                iso = iso,
                preservePhotoAspectRatio = true,
                applyFilter = applyFilter,
                captureTimestampMillis = captureTimestampMillis,
                onStageDuration = stageTimingCallback,
                onFilterCommitted = filterCommitCallback,
                forceSkipWatermark = forceSkipWatermark,
                filterPresetOverride = selectedFilter
            )
        }.onFailure {
            Log.e(TAG, "Watermark/filter finalizer failed for $uri", it)
        }.getOrDefault(false)

        var actual = ImageSink.readWatermarkMarker(context, uri)
        // A missing/custom LUT must not suppress the watermark itself. Retry watermark-only
        // only when the first attempt failed before changing the final JPEG/EXIF marker.
        if (enabled && !rendered && actual == markerBeforeRender) {
            Log.w(TAG, "Retrying watermark-only finalization after filter/export failure uri=$uri")
            rendered = runCatching {
                applyCameraWatermark(
                    context = context,
                    uri = uri,
                    focal = focal,
                    aperture = aperture,
                    shutter = shutter,
                    iso = iso,
                    preservePhotoAspectRatio = true,
                    applyFilter = false,
                    captureTimestampMillis = captureTimestampMillis,
                    onStageDuration = stageTimingCallback,
                    onFilterCommitted = filterCommitCallback,
                    forceSkipWatermark = false,
                    filterPresetOverride = selectedFilter
                )
            }.onFailure {
                Log.e(TAG, "Watermark-only fallback failed for $uri", it)
            }.getOrDefault(false)
            actual = ImageSink.readWatermarkMarker(context, uri)
        }
        // Include the watermark-only retry in the render duration so diagnostics
        // reflect the full work done before final marker/pixel verification.
        val renderFinishedAtMs = SystemClock.elapsedRealtime()
        Log.i(
            TAG,
            "TIMING preflightMs=${renderStartedAtMs - startedAtMs} " +
                "renderMs=${renderFinishedAtMs - renderStartedAtMs} " +
                "filterRequested=$filterRequested rendered=$rendered"
        )
        // A successful applyCameraWatermark() means ImageSink.write() has already
        // reopened the just-published JPEG and verified its watermark pixel region
        // before writing FM-WM=1. Avoid decoding and sampling that same region again.
        // When rendering failed or only partially changed the JPEG, keep the defensive
        // stored-image verification path unchanged.
        val pixelVerified = !enabled || (
            actual == "FM-WM=1" &&
                (rendered || ImageSink.verifyStoredWatermark(context, uri))
            )
        val finalPhotoContentPixels = if (
            enabled && requirePhotoContentRect && actual == "FM-WM=1"
        ) {
            PhotoOutputResolution.readWatermarkedPhotoContentPixels(context, uri)
        } else null
        val verified = isWatermarkFinalizationVerified(
            watermarkEnabled = enabled,
            expectedMarker = expected,
            actualMarker = actual,
            pixelVerified = pixelVerified,
            photoContentPixels = finalPhotoContentPixels,
            requirePhotoContentRect = requirePhotoContentRect
        )
        val photoContentVerified = !enabled || !requirePhotoContentRect || finalPhotoContentPixels != null
        if (!verified) {
            val message = "CẢNH BÁO ĐỎ: watermark cuối không được xác minh: enabled=$enabled expected=$expected actual=$actual pixelVerified=$pixelVerified photoContentVerified=$photoContentVerified rendered=$rendered"
            CaptureDiagnostics.recordWarning(context, message)
            Log.e(TAG, "$message uri=$uri")
            return false
        }
        Log.i(
            TAG,
            "FINALIZER_OK uri=$uri marker=$actual rendered=$rendered pixelVerified=$pixelVerified " +
                "photoContentPixels=${finalPhotoContentPixels ?: -1L} " +
                "verifyMs=${SystemClock.elapsedRealtime() - renderFinishedAtMs} " +
                "totalMs=${SystemClock.elapsedRealtime() - startedAtMs}"
        )
        if (!isFinalPhotoOutputAccepted(
                watermarkVerified = verified,
                filterRequested = filterRequested,
                filterCommitted = filterCommitted
            )
        ) {
            val message = "CẢNH BÁO: watermark có thể đã được đóng nhưng bộ lọc được yêu cầu chưa được xác minh; " +
                "filterRequested=$filterRequested filterCommitted=$filterCommitted rendered=$rendered"
            CaptureDiagnostics.recordWarning(context, message)
            Log.e(TAG, "$message uri=$uri")
            return false
        }
        return rendered && verified
    }
}
