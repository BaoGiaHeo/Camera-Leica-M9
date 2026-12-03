# FujiFilm Mode — 6.6.7 DEV

FujiFilm Mode is an Android camera application built with Kotlin, Jetpack Compose, CameraX and Camera2.

## Current development baseline

- Version: **6.6.7 DEV** (versionCode **66**)
- Android application ID: `com.fujiflim.mode`
- Minimum Android version: API 29
- Compile / target SDK: API 37
- Java: JDK 17
- Native build: C++17, NDK 27.2.12479018, CMake 3.22.1
- The Activity is locked to landscape; the camera UI scales its geometry, buttons, icons and typography to the available display bounds and density.
- The shipped build variant is Debug only. Release variants are intentionally disabled in the current Gradle configuration.

## Camera and capture paths

- CameraX owns the live preview and still capture use cases. Camera2 metadata discovery and interop provide sensor, lens and capture controls.
- The Camera2 ZSL interop request is limited to eligible ordinary single-frame stills. Multi-frame stacks and captures that require watermark or film-look rewriting stay on a stable non-ZSL CameraGraph; actual ZSL use remains subject to CameraX and device HAL capability.
- LunaDream 1.0 captures 5 frames and targets a 50 MP JPEG output.
- LunaDream 2.0 captures 8 frames and targets a 108 MP JPEG output.
- Night Shot uses its own multi-frame capture and processing path.
- CameraGraph rebind is deferred while a still request, Burst Session, Night Shot, Star Trails, bracketing, Live Photo or post-capture export is active.
- A shutter request is rejected rather than sent through an outdated CameraX graph if the active capture generation has changed.

## Image finalization and watermark proof

- Film-look application and watermark rendering are finalized through the shared image-output path.
- Ordinary watermarked photos require a matching watermark marker and verification of the rendered watermark pixels.
- High-resolution multi-frame exports additionally require a valid photo-content rectangle before their megapixel target can be accepted.
- A watermark-only recovery is not reported as a successful filtered export when the selected film look was not committed.
- The source retains the selected image's actual dimensions and the existing output-resolution safety checks; output megapixels do not imply new optical detail.

## Interface and responsiveness

- The X-Pro 3 camera body and LunaDream Engine use a shared adaptive scale so positions, touch targets, icons and text respond together to screen bounds and density.
- The X-Pro 3 battery glyph is drawn inside its own silhouette; it does not use an external rectangular view shadow.
- The shutter feedback is confined to a thin top-edge highlight so the animation does not cover the live preview.
- User-facing engine labels are **LunaDream 1.0** and **LunaDream 2.0**.

## Build and test locally

Run from the `CamUI-src` directory with JDK 17 and the Android SDK/NDK configured:

```bash
gradle :app:testDebugUnitTest :app:assembleDebug
```

The current project configuration disables Release variants; do not use `:app:assembleRelease` for this branch.

The branch-specific GitHub Actions workflow is `.github/workflows/build-fuji-6.6.7-dev.yml` and is manually dispatched only (it does not build on every source push). It verifies versionCode 66 / versionName 6.6.7 DEV, runs unit tests, assembles the Debug APK, checks APK package metadata and uploads the build artifact.

## Validation status

The 6.6.7 DEV source has not yet been built or installed on a physical device in this review pass. Unit tests added or modified on the branch have not yet been executed. CameraGraph recovery, watermark/filter output, preview continuity, DPI layouts and thermal behavior therefore still require `assembleDebug` and real-device validation on the target phones.

Do not claim the camera is free of capture failures, preview gaps, overheating or image-quality defects until those device tests pass.
