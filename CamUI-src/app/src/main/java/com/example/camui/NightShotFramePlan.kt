package com.example.camui

/** Night Shot owns a separate merge pipeline and a fixed eight-frame capture cap. */
internal object NightShotFramePlan {
    const val FRAME_COUNT = 8

    fun targetFrames(durationSeconds: Int): Int {
        // Duration still controls the capture deadline/exposure window in CameraScreen.
        // It no longer multiplies the burst count, avoiding dozens of frames and thermal load.
        durationSeconds.coerceIn(3, 10)
        return FRAME_COUNT
    }
}
