package com.example.camui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviewSnapshotPolicyTest {
    @Test
    fun rejectsEmptyAndAllBlackSurfaceSnapshots() {
        assertFalse(isUsablePreviewSnapshot(intArrayOf()))
        assertFalse(isUsablePreviewSnapshot(IntArray(25)))
        assertFalse(isUsablePreviewSnapshot(IntArray(25) { 0xFF050505.toInt() }))
    }

    @Test
    fun acceptsDarkSceneWhenAtLeastOneSampleContainsRealImageSignal() {
        val samples = IntArray(25) { 0xFF030303.toInt() }
        samples[12] = 0xFF28A050.toInt()
        assertTrue(isUsablePreviewSnapshot(samples))
    }

    @Test
    fun ordinaryStillCaptureUsesFrozenFrameWhenPreviewStreamDrops() {
        assertTrue(
            shouldDisplayFrozenPreview(
                snapshotAvailable = true,
                previewStreamIsStreaming = false,
                isProcessing = true,
                previewFreezeEffect = "off"
            )
        )
    }

    @Test
    fun liveOrdinaryPreviewIsNeverCoveredByFrozenFrame() {
        assertFalse(
            shouldDisplayFrozenPreview(
                snapshotAvailable = true,
                previewStreamIsStreaming = true,
                isProcessing = true,
                previewFreezeEffect = "off"
            )
        )
    }

    @Test
    fun stillCaptureKeepsTheLastFrameEvenIfStreamStateStaysStreaming() {
        assertTrue(
            shouldDisplayFrozenPreview(
                snapshotAvailable = true,
                previewStreamIsStreaming = true,
                isProcessing = false,
                previewFreezeEffect = "off",
                stillCaptureInFlight = true
            )
        )
    }

    @Test
    fun computationalCaptureKeepsItsFrozenFrameEvenWhileStreamStillReportsStreaming() {
        assertTrue(
            shouldDisplayFrozenPreview(
                snapshotAvailable = true,
                previewStreamIsStreaming = true,
                isProcessing = true,
                previewFreezeEffect = "luna"
            )
        )
    }

    @Test
    fun unavailablePreviewDoesNotDisplayAnAbsentSnapshot() {
        assertFalse(
            shouldDisplayFrozenPreview(
                snapshotAvailable = false,
                previewStreamIsStreaming = false,
                isProcessing = true,
                previewFreezeEffect = "off"
            )
        )
    }

    @Test
    fun acceptsNormalPreviewSnapshot() {
        assertTrue(
            isUsablePreviewSnapshot(
                intArrayOf(0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFF202020.toInt())
            )
        )
    }
}
