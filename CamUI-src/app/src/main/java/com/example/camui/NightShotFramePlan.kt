package com.example.camui

/** Night Shot uses the shared LunaDream 2.0 fusion stack with a fixed eight-frame cap. */
internal object NightShotFramePlan {
    const val FRAME_COUNT = 8

    fun targetFrames(durationSeconds: Int): Int {
        // Duration still controls the capture deadline/exposure window in CameraScreen.
        // It no longer multiplies the burst count, avoiding dozens of frames and thermal load.
        durationSeconds.coerceIn(3, 10)
        return FRAME_COUNT
    }
}
