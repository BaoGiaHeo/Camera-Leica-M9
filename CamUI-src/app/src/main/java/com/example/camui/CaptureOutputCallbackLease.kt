package com.example.camui

/**
 * Exactly-once lease for CameraX still-output callbacks.
 * RAW+JPEG can complete in either order; terminal failure closes the lease permanently.
 */
internal class CaptureOutputCallbackLease(expectedCallbacks: Int) {
    private var remaining = expectedCallbacks.coerceAtLeast(1)
    private var terminal = false

    @Synchronized
    fun onCallbackCompleted(): Boolean {
        if (terminal) return false
        if (remaining > 0) remaining--
        if (remaining == 0) terminal = true
        return !terminal
    }

    @Synchronized
    fun onCaptureFailed(): Boolean {
        if (terminal) return false
        terminal = true
        remaining = 0
        return true
    }

    @Synchronized
    fun isTerminal(): Boolean = terminal

    @Synchronized
    fun remainingCallbacks(): Int = remaining
}
