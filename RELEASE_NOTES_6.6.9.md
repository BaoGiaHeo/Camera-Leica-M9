# FujiFilm Mode 6.6.9 HOTFIX — Feature Inventory

## Build identity

- App version: **6.6.9 HOTFIX**
- `versionCode = 69`
- Application ID: `com.fujiflim.mode`
- Namespace: `com.example.camui`
- Android minimum: API 29
- Compile SDK / target SDK: 37 / 37
- Java: 17
- Native C++: C++17
- NDK: 27.2.12479018
- CMake: 3.22.1
- Current Gradle configuration exposes a Debug build only; Release variants are disabled.
- Main camera Activity is locked to landscape and uses adaptive UI scaling.

This document describes what is present in the 6.6.9 source branch. Hardware-dependent functions remain conditional on CameraX/Camera2/HAL capabilities.

---

## 1. Camera interface and navigation

- Fujifilm-inspired X-Pro 3 camera body / landscape camera surface.
- Adaptive scale for camera geometry, keys, icons and typography.
- Camera screen remains composed while Settings overlays are opened, instead of disposing and recreating the camera preview.
- Main app pages include Camera, Settings, Toolbox, Content/LUT Management, Watermark Panel/Studio, Camera IDs/Hardware Scanner, Backup & Restore, AI Hub and activation/crash-report surfaces.
- Customizable camera UI options include standard or swapped W/T zoom-key order, left-handed layout, pixel-OSD scale, LCD texture overlay, Simple Mode, shutter-button color or imported PNG/JPG face.
- Sound and haptic controls include master volume, shutter sound, interface sound, haptic feedback and selectable boot/shutter audio assets.
- UI motion settings honor the Android animator-duration scale.

### Independent X-Pro 3 / X Half surfaces
- The camera-interface switcher can move between the standard camera, X-Pro 3 and X Half surfaces without leaving the live camera screen.
- X-Pro 3 and X Half have separate Compose camera layouts and action sets; each offers a route back to the standard camera.
- X Half is a reduced single-frame surface: Nova 1, Night Shot and Star Trails are unavailable, and stale saved selections are forced off when X Half is activated or restored on app start.
- X Half forces a portrait 3:4 CameraX ViewPort and saved-photo crop inside its landscape LCD/body; it does not overwrite the user's Standard/X-Pro 3 aspect-ratio preference.
- X Half locks camera zoom to **1.0×**. The lock is enforced for initial preferences, CameraX binding/restoration, Camera2 result observation, the throttled zoom command queue and independent tele-camera routing.
- X Half exposes only the Fujifilm film-simulation subset. The film tray contains the complete filtered list, scrolls vertically and uses a fade transition when expanded/collapsed.

## 2. Camera hardware and capture controls

- CameraX handles live preview and still/video use cases; Camera2 metadata and interop provide sensor, lens and capture controls.
- Photo and Pro camera surfaces.
- Camera ID / hardware scanner reads public CameraManager IDs, logical-camera physical IDs and a bounded read-only numeric OEM probe (0–511). Results are labeled as public, hidden physical or numeric-probe candidates. A metadata-readable candidate is not proof that the camera can be opened independently.
- Sensor readout includes available focal lengths, 35mm-equivalent estimates, sensor and pixel-array dimensions, aperture, ISO/exposure ranges, AE compensation, AF/AE/AWB modes, OIS, RAW/JPEG sizes and camera capabilities.
- Optical zoom routing can use an independently CameraX-openable public tele camera at its focal-length boundary. Logical-camera physical lenses remain controlled through their logical parent. Camera2 `CONTROL_ZOOM_RATIO_RANGE` is preferred when valid; a bounded digital crop fills only the remaining ratio.
- Digital zoom includes a GPU preview effect where supported and a still-image crop/export path. Zoom controls can be standard or W/T swapped.
- AF touch/metering, configurable AF area size, AF mode selection including manual focus where supported, face and face/eye tracking where exposed, and low-light AF retry policy.
- Pro controls include manual/automatic exposure paths, ISO, shutter/exposure time, EV compensation, white balance / manual colour temperature and focus control, subject to the selected camera's reported capabilities.
- Viewfinder aids include luminance histogram, RGB histogram, focus peaking, zebra warning, level/horizon indicator and X-Pro 3 composition grid behavior.
- Image quality setting (Low / Medium / High / Best), aspect-ratio selection, flash toggle and timer (0 / 3 / 5 / 10 seconds).
- Burst queue policies and bounded continuous burst handling are present. CameraGraph rebind is leased/deferred during active capture, zoom interaction, burst, Night Shot, Star Trails, bracketing and post-capture export.
- Camera2 ZSL is restricted to eligible ordinary single-frame stills with no pending pixel rewrite. Filtered, watermarked and multi-frame captures use the stable non-ZSL path.
- Live Photo has a CameraX video/still path; it is mutually exclusive with computational stack modes that cannot share the same capture graph.
- RAW capture uses the actual sensor output; it does not invent/interpolate DNG sensor pixels.

## 3. Capture and processing modes

### Ordinary JPEG / Pro
- Standard single-photo JPEG path.
- Image quality and aspect ratio follow the camera output formats actually exposed by the device.
- Shared finalization path applies the selected look and watermark before gallery publication.

### RAW / DNG
- Native RAW/DNG capture remains a separate sensor-output path when the selected camera exposes the required format.
- The former RawDream 2.0 selection is removed because its processing contract depended on the legacy LunaDream processor.
- Nova 1 does not process RAW-only or RAW+JPEG captures; it accepts ordinary JPEG only.
- A RAW capability/format mismatch is reported rather than silently substituting ordinary JPEG.

### Luna Nova 1
- Nova 1 is the **only** selectable multi-frame model. The old LunaDream 1.0 / 1.5 / 2.0 / 2.6 / 3.0 processing modes and their runtime processors are removed from the active app source.
- Capture collects up to eight same-exposure JPEG frames and requires at least five valid frames before native fusion.
- Before native fusion, the processor validates EXIF exposure time and ISO across all frames with a 12% maximum spread. Missing metadata or a bracket-like change rejects the stack; it never silently treats changing exposures as an HDR merge.
- The Kotlin capture processor converts captured JPEG frames into YUV 4:2:0 and passes them to the bundled JNI/C++ Luna Nova engine.
- The native processing path performs frame alignment/fusion, motion-aware ghost rejection, denoising and detail restoration. It does not use HDR or exposure bracketing.
- The final JPEG output target is 60,000,000 pixels through the shared tiled encoder. The app verifies the photographed content region and rejects undersized or invalid output before publication.
- The 60MP value is a final JPEG pixel target after Lanczos-3 tile resampling, not native 60MP sensor detail; the interface and diagnostics identify that distinction.
- Nova 1 is JPEG-only. RAW/DNG remains separate. A failed Nova operation does not fall back to old LunaDream code, another processor or an unprocessed image reported as success.
- Legacy preference IDs are accepted only during one-time settings migration to `lunanova_mode=nova1`; the legacy preference key is then removed.

### Night Shot
- Separate Pro-mode multi-frame capture/merge path.
- Fixed eight-frame cap; settings expose 3 / 5 / 10 second capture durations and an 8 FPS target when the camera can sustain it. Actual rate depends on exposure duration, sensor and HAL limits.
- Own alignment/merge path, with optional Milky Way / sky-alignment branch.
- Night Shot remains a separate mode with its own capture and merge pipeline; it is not an alias for Nova 1.

### Star Trails
- Long-exposure multi-frame path with 1 / 2 / 4 / 8 second per-frame settings on supported hardware.
- User starts/stops the sequence with the shutter; frames are merged to form star trails.
- Requires appropriate stability/tripod use; actual manual sensor support depends on the device.

### Native ISP / Live Photo
- Native image processing preference uses the device's ordinary ISP/JPEG path; it is mutually exclusive with RAW, Live Photo and computational stack modes in the capture policy.
- Live Photo has a separate video/still path and is locked while incompatible computational modes are active.

### HDR status
- HDR-related switches/legacy state exist in Settings, but the current CameraScreen capture path sets `hdrCaptureRequested = false`; Ultra HDR is hidden and forcibly disabled.
- Nova 1 uses same-exposure JPEG frames and never requests HDR or exposure bracketing.
- The licensed LUT import policy excludes HDR-conversion LUTs.
- Therefore HDR/Ultra HDR should not be advertised as an active, verified 6.6.9 capture feature.

## 4. Film looks, filters and LUT management

### 95 always-present app-authored film looks

The source integrity check expects 95 selectable app-authored entries in these groups:

- Fujifilm (12): Provia, Velvia, Astia, Classic Chrome, Classic Neg, Eterna, Pro Neg Std, Pro Neg Hi, Nostalgic Neg, Reala Ace, Bleach Bypass, Acros.
- Color Film (12): Portra 160, Portra 400, Portra 800, Gold 200, Ektar 100, Kodachrome 64, ColorPlus 200, CineStill 800T, Vision3 250D, Vision3 500T, 400H, Ektachrome 100.
- Classic (4): Kodak Portra 400, Agfa, Kodak Gold, Fuji 400.
- Black & White (3): Tri-X 400, T-Max 400, Monochrome.
- Leica (3): Leica Vivid, Leica Natural, Leica Mono.
- Hasselblad (1): Hasselblad HNCS.
- Zeiss (2): Zeiss Cool, Zeiss Warm.
- Sony (2): Sony S-Cinetone, Sony S-Log3.
- Cinema / Log (3): Cine Tone, Cinematic Log, Soft Log.
- Basic (4): Vivid, Natural, Cool, Warm.
- Camera Looks (22): Fujifilm CC II, Pearl Glow, Pocket, Fujifilm NN, Fujifilm NC, Ricoh Positive Film, Ricoh Negative Film, All-Round 400, Hasselblad Blue, Kodak 5207, Fujifilm CC, 800T Cool Tone, Fujifilm C200, G7X II, Kodak 5219, Classic U, G12, Kodak Positive 64, Hasselblad Blue II, Panasonic S9 Warm Tone, Ricoh GR III, Sigma BF.
- Cloud Filters (27): High-Contrast Monochrome, Brown Fade, Blue Monochrome, Dream Blossom, Distinct, Black & Gold, Cool White, Original Portrait, Classic, Crimson Glow, Distant Mountain Teal, Neutral, Cream, Clean White, Bright Shine, Fresh, Clarity, Korean Film, Besson, Freehand Brushwork, High Contrast, High Texture, Reversal, Monsoon, Kyoto, Relaxed, Old Alley.

These app-authored looks are approximations of their named film/camera aesthetics, not pixel-identical conversions of Fujifilm, Leica, Kodak or third-party camera profiles.

### Live preview and final image
- The live camera preview has a GPU LUT/effect path.
- The selected look is applied again in the final photo pipeline; preview-only display is not treated as a committed final filter.
- Imported licensed looks take precedence over same-name built-in entries. Duplicate names are normalized for replacement.
- LUT catalog changes refresh the camera look list and prepared preview shaders; deleting a selected look clears stale selection rather than leaving an invalid shader active.
- Half Mode filters the list to Fujifilm-associated looks only.
- The current 6.6.9 fix also moves the per-image invariant `2^toneY` calculation outside the per-pixel filter loop; filter/tone/LUT equations are otherwise unchanged.

### Optional LUT/resource-pack data — not bundled in this Git source
- Code defines a 41-entry binary camera-LUT archive catalog and 23 supplied look-LUT mappings.
- The expected `camera_lut_pack.zip` and `camera_look_lut_pack.aes` payloads are not present under this branch's committed `app/src/main/assets` or `res/raw` paths. Do not count these 41 / 23 payloads as guaranteed installed in a clean APK from this source alone.
- Content Management supports importing a complete licensed ZIP resource pack. The importer expects the four groups `1_LUT`, `2_BO_LOC`, `3_XU_LY_BO_LOC` and `4_WATERMARK`, validates paths and required catalog assets, and installs transactionally.
- Verified imported PNG 3D LUTs can be registered for the camera filter pipeline. The importer excludes HDR-conversion LUT source paths.
- The PNG atlas reader documents 16³ and 64³ 3D-LUT atlas layouts; the source also contains a CLU1 LUT reader.
- No count of all imported PNG filters is stated here because it depends on the actual licensed ZIP supplied/imported on the device.

### 296 camera recipes — reference catalog, not 296 active filters
- The separate 296-entry licensed recipe catalog is loaded from imported metadata.
- Its own data model marks entries as requiring a native adapter or as preview-catalog-only when there is no transform payload.
- These 296 entries must not be advertised or added to the 95 active app-authored filter count as if every recipe were already a working live camera filter.

## 5. Watermark Studio

- Native layouts available in the UI: Bar, Caption, Gallery, Dot Light, Dot Dark, Split, Palette and Film Frame. The legacy Black layout enum is hidden from the selectable UI.
- Appearance choices include White, Black, Auto and LiquidGlass; invert and size controls are available.
- Configurable metadata fields include camera/model name, lens, focal length, aperture, shutter, ISO, date, time, location, filter name, night label, copyright, megapixels and EXIF/specification text where supported.
- Location can use place text or coordinates; custom camera/model, location and copyright text can be entered. True focal-length display is selectable.
- Output choice: save the watermarked image only or save both original and watermarked versions.
- Native watermark rendering and the licensed-template JSON renderer are separate paths.
- The optional licensed package contains metadata for 85 still-photo watermark templates. Only templates that pass renderer structure/resource/photo-region checks are enabled; unsupported templates are disabled rather than silently replaced.
- The current Git branch does not include the complete licensed ZIP or the 85 template assets. They require the licensed resource pack import.

## 6. Photo output, reliability and diagnostics

- Common image-output path for film-look application, watermark, EXIF/orientation work, JPEG encoding and MediaStore publication.
- Watermark output checks both its marker and rendered pixel region; high-resolution exports also validate the photo-content rectangle.
- A selected filter that did not commit is not reported as a successful filtered export.
- Gallery publication is deferred until the final image passes the applicable checks; the camera can show a fast filtered thumbnail while full export is finalized.
- Capture output callback leases enforce exactly-once completion across multi-output RAW/JPEG capture callbacks.
- Capture-generation and CameraGraph lease checks prevent stale capture requests and defer graph rebinds while capture/export owns the graph.
- Preview freeze logic validates frames rather than using an unverified black PreviewView bitmap. The latest fix keeps a persistent last-good preview frame across shutter/lens-switch gaps.
- Capture Diagnostics retain the latest 30 capture records and can export/share a TXT report. Stages include capture, merge, enhancement, filter, watermark, JPEG encoding and file writing, plus capture-to-thumbnail time, dimensions, memory and warnings.
- Crash capture/report surfaces are present.
- Thermal/battery and frame/jank policy classes are present; actual thermal behavior is device/OS dependent.

## 7. Luna Nova 1 engine

- Native Kotlin/JNI wrapper: `com.luna.nova.LunaNova`.
- Gradle extracts the bundled C++ sources (`luna_nova.cpp`, `luna_nova.h`, `jni_bridge.cpp`) and CMake links the dedicated `luna_nova` target with OpenCV Android 4.10.0.
- CameraScreen routes Nova 1 captures into `LunaNovaCaptureProcessor`; the result then enters the shared tiled JPEG output path with a strict 60MP target and output verification.
- The old processor classes, old mode controller, old self-test and LunaDream-specific test matrix have been removed from the active release source and test suite. Night Shot retains its independent processor.
- The 60MP value is the validated JPEG output target after the tiled output stage, not a claim that the sensor natively captured 60MP.

## 8. Nova 1 build and validation

- CI workflow: `.github/workflows/verify-zoom-black-filter.yml`.
- Required tasks: `externalNativeBuildDebug`, JVM unit tests, Android test-source compilation and `assembleDebug`.
- The workflow validates Kotlin compilation, native CMake/NDK linkage and debug APK packaging. It does not execute instrumentation tests on a physical phone.
- CI result for the Nova 1 replacement commit: pending. A successful compile/package check is not proof of real-camera quality, motion rejection, thermal stability or gallery behavior.
- Physical-device validation remains required for captured frame count, final 60MP photo-content pixels, EXIF/orientation, watermark/filter completion and rejection when Nova cannot finish.
