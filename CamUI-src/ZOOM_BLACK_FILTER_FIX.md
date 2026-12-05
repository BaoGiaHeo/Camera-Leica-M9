# Zoom black-screen and slow-filter fix

## Base and branch
- Base: `fuji-6.6.9-lunanova-integrated`
- Fix branch: `fuji-6.6.9-zoom-black-filter-fix`
- No APK build was run.

## Applied changes

### 1. Digital zoom preview
`DigitalZoomPreviewEffect.kt` now:
- Ignores non-finite and non-positive zoom readings instead of resetting the live crop.
- Keeps the AGSL RenderEffect attached with an identity crop when the requested zoom returns to 1x.
- Delays effect removal for 400 ms at 1x; a new zoom cancels the pending removal.
- Clears immediately when the effect is disposed or the camera preview is rebound.
- Falls back to View scaling if AGSL installation fails.
- Logs `ZOOM_EFFECT_INSTALL` and `ZOOM_EFFECT_RELEASE` using tag `FUJI_DIGITAL_ZOOM_PREVIEW`.

### 2. Standalone tele-camera route hysteresis
`ZoomCapabilityPolicy.kt` adds `activeCameraId` and `releaseHysteresis` (default 0.9).
The active tele route is retained until the requested field of view falls clearly below its native focal boundary. New tele routes still engage at the normal optical boundary.

Crucially, the active ID is now passed from all three real call paths in `CameraScreen.kt`:
- saved route restoration,
- post-bind zoom restoration,
- live zoom camera route synchronization.

At the release boundary a standalone tele lens can remain at its minimum native magnification until the main camera is rebound. This avoids repeated lens rebinds but can create a small framing step; it cannot be eliminated by zooming a fixed tele lens wider than its optical minimum.

### 3. Filter CPU work
`UtilityScreens.kt` computed `Math.pow(2.0, toneY)` inside `applyColorPipelinePixel`, which is called once for every source pixel. `toneY` is constant during one image render. The identical Float multiplier is now computed once in `applyCameraLookPixels` and passed into the pixel function.

This preserves the same LUT, tone roll-off, saturation, contrast, highlights/shadows, chroma and spatial denoise/sharpen equations; only an invariant calculation is moved out of the per-pixel loop. Expected CPU savings are not quantified because no device benchmark has been run.

### 4. Shutter / preview black-frame fallback
`CameraScreen.kt` now promotes a bitmap to the persistent last-good preview cache only after two consecutive readable PreviewView frames pass the existing black-frame test. The cache is separate from the temporary LunaDream/Night Shot processing freeze, so those animations can clear their own overlay without destroying the last-known-good frame. If the shutter-time snapshot is already black, the callback keeps the last verified frame available while CameraX/Camera2 resumes the live preview.

The live validation effect no longer uses `frozenPreviewBitmap` as a restart key. This prevents assigning the saved snapshot from restarting its own validation coroutine.

### 5. Filter/export diagnostics
`WatermarkFinalizer.kt` logs:
- `STAGE` duration for filter, watermark, JPEG encode and file-write callbacks,
- `TIMING preflightMs / renderMs`,
- `verifyMs / totalMs`.

The full watermark-only retry is included in render time. This instruments remaining latency; it does not claim to optimize every stage.

### 6. Tests added
- `ZoomRouteHysteresisTest.kt`: tele route hand-off and release hysteresis.
- `DigitalZoomPreviewEffectTest.kt`: invalid zoom readings, transient 1x, pending-release cancellation, immediate clear.

## Validation status
- Source/API wiring checked after commit.
- The three camera-route resolver call sites now all pass an active camera ID.
- The LUT transform has one `Math.pow(2.0, toneY)` per output image instead of per pixel.
- CI run `47530437297` passed `compileDebugKotlin`, `compileDebugJavaWithJavac`, `compileDebugAndroidTestKotlin` and `testDebugUnitTest`; Gradle reported `BUILD SUCCESSFUL`.
- The workflow does not run `assembleDebug`, execute instrumentation tests on an emulator/device, or compile the native CMake target. No APK was generated.
- Validate zoom/lens hand-off, shutter-time preview gaps, filter latency and thermal behavior on the target phone before treating the runtime issues as resolved.
