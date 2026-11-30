package com.example.camui

/**
 * Finalizer must apply a requested camera look only when it has not already been
 * committed into the merged working image by the preflight ImageSink write.
 *
 * Watermark verification may fail after the filter pixels have already been committed.
 * That failure must not make the finalizer apply the same LUT a second time.
 */
internal fun shouldApplyCameraLookInFinalizer(
    lookRequestedAtCapture: Boolean,
    filterCommittedDuringPreflight: Boolean
): Boolean = lookRequestedAtCapture && !filterCommittedDuringPreflight
