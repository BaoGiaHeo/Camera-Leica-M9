package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptureOutputCallbackLeaseTest {
    @Test
    fun ordinaryJpegReleasesAfterOneCallback() {
        val lease = CaptureOutputCallbackLease(expectedCallbacks = 1)
        assertFalse(lease.onCallbackCompleted())
        assertEquals(0, lease.remainingCallbacks())
    }

    @Test
    fun rawJpegKeepsLeaseUntilBothCallbacksComplete() {
        val lease = CaptureOutputCallbackLease(expectedCallbacks = 2)
        assertTrue(lease.onCallbackCompleted())
        assertEquals(1, lease.remainingCallbacks())
        assertFalse(lease.onCallbackCompleted())
        assertEquals(0, lease.remainingCallbacks())
    }

    @Test
    fun rawJpegLeaseIsIndependentOfCallbackOrder() {
        val rawFirst = CaptureOutputCallbackLease(expectedCallbacks = 2)
        val jpegFirst = CaptureOutputCallbackLease(expectedCallbacks = 2)
        assertTrue(rawFirst.onCallbackCompleted())
        assertFalse(rawFirst.onCallbackCompleted())
        assertTrue(jpegFirst.onCallbackCompleted())
        assertFalse(jpegFirst.onCallbackCompleted())
    }

    @Test
    fun duplicateCallbacksNeverMakeAnAlreadyReleasedLeaseBusyAgain() {
        val lease = CaptureOutputCallbackLease(expectedCallbacks = 2)
        assertTrue(lease.onCallbackCompleted())
        assertFalse(lease.onCallbackCompleted())
        assertFalse(lease.onCallbackCompleted())
        assertEquals(0, lease.remainingCallbacks())
    }

    @Test
    fun terminalFailureReleasesAllOutstandingCallbacks() {
        val lease = CaptureOutputCallbackLease(expectedCallbacks = 2)
        assertTrue(lease.onCaptureFailed())
        assertEquals(0, lease.remainingCallbacks())
        assertTrue(lease.isTerminal())
        assertFalse(lease.onCallbackCompleted())
        assertFalse(lease.onCaptureFailed())
    }

    @Test
    fun lateCallbackAfterOneRawOutputCannotChangeTerminalLease() {
        val lease = CaptureOutputCallbackLease(expectedCallbacks = 2)
        assertTrue(lease.onCallbackCompleted())
        assertTrue(lease.onCaptureFailed())
        assertFalse(lease.onCallbackCompleted())
        assertEquals(0, lease.remainingCallbacks())
    }
}
