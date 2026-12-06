# Luna Nova 1 — active capture integration

Luna Nova 1 replaces the legacy LunaDream multi-frame processing path in FujiFilm Mode 6.6.9.

## Capture path

- The only selectable Nova mode is **Nova 1**.
- Capture uses up to eight same-exposure JPEG frames (minimum five accepted frames).
- CameraScreen routes the captured frame set to `LunaNovaCaptureProcessor`.
- The Kotlin processor decodes each JPEG, converts it to YUV 4:2:0 and feeds the native JNI engine in `com.luna.nova.LunaNova`.
- The C++/OpenCV engine performs frame registration/fusion, motion-aware deghosting, denoising and detail restoration. It does not request HDR or bracketed exposures.
- The merged result enters the shared tiled JPEG output path with a **60,000,000-pixel target**. The output validator checks the photographed content region, not only the watermark canvas.
- A failed or undersized Nova result is rejected. There is no fallback to LunaDream, an alternate processor, an unprocessed image reported as Nova, or an invented sensor-resolution claim.
- Nova 1 is JPEG-only. RAW/DNG remains a separate sensor-output mode; RAW+JPEG and RAW processing are not part of Nova 1.
- Night Shot remains a separate mode and processor. Nova 1 and Night Shot are not aliases.

## Exposure and output verification

- Before native fusion, the Kotlin processor verifies shutter-time and ISO EXIF across all frames with a maximum 12% spread. Missing or materially inconsistent metadata rejects the stack; it does not allow a bracket-like input.
- The 60MP figure is a final JPEG pixel target after Lanczos-3 tile resampling, not a claim of 60MP native sensor detail.

## Legacy removal

- LunaDream 1.0 / 1.5 / 2.0 / 2.6 / 3.0 processor policies, tests and UI mode labels are removed from the active app source.
- Older saved LunaDream preference values are migrated once to the single `lunanova_mode=nova1` preference, then the legacy preference key is removed. These values are used only for settings migration; no legacy processor is loaded.
- RawDream 2.0 is removed because its old UI contract depended on the LunaDream processor. Ordinary RAW/DNG capture remains available.

## Native build requirements

- Native sources are bundled in `app/src/main/cpp/luna_nova_native_sources.zip.b64` and extracted during Gradle configuration.
- Kotlin JNI wrapper: `app/src/main/java/com/luna/nova/LunaNova.kt`.
- OpenCV Android AAR 4.10.0 is linked through Prefab/CMake.
- The native target is named `luna_nova`; the existing `fuji_jpeg_tile` target remains available for the shared 60MP JPEG output path.

## Validation boundary

CI must run `externalNativeBuildDebug`, JVM unit tests, Android test-source compilation and `assembleDebug`. These checks validate compilation/linkage and packaging, not camera behavior on a physical phone. Device testing is still required for frame acquisition, real-world motion rejection, thermal behavior, final 60MP output, EXIF/orientation and gallery publication.
