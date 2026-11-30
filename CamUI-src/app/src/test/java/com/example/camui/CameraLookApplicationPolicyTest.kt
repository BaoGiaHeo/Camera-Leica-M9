package com.example.camui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraLookApplicationPolicyTest {

    @Test
    fun appliesRequestedLookWhenPreflightDidNotCommitIt() {
        assertTrue(shouldApplyCameraLookInFinalizer(
            lookRequestedAtCapture = true,
            filterCommittedDuringPreflight = false
        ))
    }

    @Test
    fun doesNotApplySameLookAgainAfterPreflightCommittedIt() {
        // A later watermark verification failure does not undo the ImageSink write.
        assertFalse(shouldApplyCameraLookInFinalizer(
            lookRequestedAtCapture = true,
            filterCommittedDuringPreflight = true
        ))
    }

    @Test
    fun neverAppliesLookWhenUserHadNoLookSelectedAtShutter() {
        assertFalse(shouldApplyCameraLookInFinalizer(
            lookRequestedAtCapture = false,
            filterCommittedDuringPreflight = false
        ))
        assertFalse(shouldApplyCameraLookInFinalizer(
            lookRequestedAtCapture = false,
            filterCommittedDuringPreflight = true
        ))
    }
}
