# Luna Nova native engine — integration into FujiFilm Mode

This change embeds the supplied Luna Nova native engine into the Android app source.

## Added

- Native C++ implementation and JNI bridge are stored in
  `app/src/main/cpp/luna_nova_native_sources.zip.b64` and extracted into
  `app/build/generated/lunanova-native/cpp` during Gradle configuration.
- Kotlin JNI wrapper: `app/src/main/java/com/luna/nova/LunaNova.kt`.
- OpenCV Android AAR 4.10.0 is added as a Gradle dependency and its Prefab
  native target is linked by CMake.
- The native target is named `luna_nova`; it does not replace
  `fuji_jpeg_tile`.

## Deliberately not changed

- No Activity, CameraX UI, camera controls, filter, watermark, or MediaStore code
  is replaced.
- Existing LunaDream, Night Shot, RAW, and multi-frame processing paths are
  unchanged. Luna Nova is packaged as a callable engine, not silently selected
  as the active capture processor.
- The engine is not yet connected to the shutter flow. This avoids routing
  full-resolution stills through the Luna Nova YUV path, which operates on the
  YUV stream size selected by the existing Camera2 engine and could reduce the
  current output resolution.
- App version remains 6.6.9 HOTFIX / versionCode 69.

## Build status

Kotlin source compilation passed in CI, but the workflow did not configure/build the Luna Nova CMake target or verify the OpenCV Prefab native link. No APK was generated. A full `assembleDebug`/NDK build and device test are still required before wiring Luna Nova into the active shutter/capture flow.
