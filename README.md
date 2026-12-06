# FujiFilm Mode — 6.6.9 HOTFIX

FujiFilm Mode is an Android camera application using Kotlin, Jetpack Compose, CameraX and Camera2, with a separate C++/JNI image-processing module.

- **Version:** 6.6.9 HOTFIX (`versionCode 69`)
- **Application ID:** `com.fujiflim.mode`
- **Minimum Android:** API 29
- **Compile / target SDK:** 37 / 37
- **Java:** 17 · **C++:** 17
- **NDK:** 27.2.12479018 · **CMake:** 3.22.1
- **Camera UI:** landscape, Fujifilm / X-Pro 3 inspired adaptive layout
- **Build variants:** Debug only; Release is disabled in this project configuration.

## Main feature groups

- Photo / Pro camera, Camera2 hardware scanner, camera and lens metadata, optical/digital zoom, AF/face-eye tracking, manual exposure/focus controls and viewfinder tools.
- JPEG, RAW/DNG, Luna Nova 1 (multi-frame JPEG, 60MP output target), Night Shot, Star Trails, burst and Live Photo paths, subject to hardware capability and mode compatibility.
- 95 app-authored film looks with live preview and final-photo application; optional licensed LUT resource-pack import and an independent X Half interface with portrait 3:4 capture, a fixed 1× lens, Fujifilm-only filters, no Nova/Night Shot modes, and a scrollable fade-animated film tray.
- Watermark Studio with native layouts, configurable EXIF/location/text fields and optional licensed watermark templates.
- Capture diagnostics, crash reports, backup/restore, camera hardware inventory and UI/sound/haptic customization.
- Luna Nova JNI/C++ engine connected to the Nova 1 shutter path; shutter-time and ISO EXIF are checked across the stack (12% maximum drift), and inconsistent/missing exposure metadata rejects the capture without fallback.

## Important resource and validation notes

- The 296 licensed camera recipes are a reference catalog; the source marks many as needing a native adapter and they are **not 296 active filters**.
- The 85 licensed watermark templates and extra licensed LUT assets require their complete licensed ZIP pack to be imported. The pack payload is not committed in this branch.
- HDR conversion LUTs are excluded. Ultra HDR / HDR capture requests are disabled in the current capture path.
- The 6.6.9 verification workflow is configured to run the Nova native CMake build, JVM unit tests, Android test-source compilation and `assembleDebug`. This validates compilation/package linkage, not camera behavior on a physical device; use the Actions run linked from the PR for the current result.

See [RELEASE_NOTES_6.6.9.md](RELEASE_NOTES_6.6.9.md) for the detailed feature inventory and exact filter/resource counts.
- **Release gate:** Do not publish 6.6.9 until Nova 1 passes native CMake, JVM tests, Android test-source compilation, `assembleDebug`, and physical-device capture/output checks.
