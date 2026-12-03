package com.example.camui

/**
 * Number of still-output callbacks expected from CameraX.
 * RAW+JPEG emits one callback for each output, and their order is unspecified.
 */
internal class CaptureOutputCallbackLease(expectedCallbacks: Int) {
    private var remaining = expectedCallbacks.coerceAtLeast(1)

    @Synchronized
    fun onCallbackCompleted(): Boolean {
        remaining = (remaining - 1).coerceAtLeast(0)
        return remaining > 0
    }

    @Synchronized
    fun remainingCallbacks(): Int = remaining
}
