# Fujifilm Mode 6.6.8 — LunaDream 2.6.2 integration notes

## No-HDR policy

HDR is disabled for this integration, not merely bypassed inside the new denoise core.

- CameraX vendor extension selection is disabled for this capture path.
- JPEG_R / Ultra HDR output is not requested.
- The Software HDR finalizer is not called; device photo enhancement receives softwareHdr = false.
- The HDR Bracketing UI action is rejected with a user-facing message.
- NightShotProcessor rejects MergeMode.HDR_BRACKET in both public merge entry points.
- The former HdmpEngine and HdrByHdmpEngine source files are removed from the active app module.

The enum value HDR_BRACKET remains only as a guarded compatibility value. It cannot produce an output through the merge API.

## LunaDream quality pipeline 2.6.2

The 2.6.2 tile processor is called by the LunaDream 1.0 and 2.0 stack finalization path, and by the LunaDream 2.0 single-frame recovery path.

1. Estimate noise by luma region from robust 2x2 diagonal residuals.
2. Apply adaptive luma/chroma denoising.
3. Restore fine/mid/coarse detail only where edge/texture gates indicate supported structure.
4. Clamp against a local 3x3 range with a small noise-dependent margin to suppress ringing and dark outlines.
5. Process the existing mutable RGB_565 work bitmap in 256-row bands and 256-pixel tiles with a 20-pixel halo; do not allocate a second full-resolution bitmap.

Deghosting continues to use the stack aligner and motion mask. The exposure-gain normalization previously present in the mask calculation is removed. Moving regions remain sourced from the selected reference frame rather than blended across displaced objects.

## Exposure safety

LunaDream and Milky Way stack input frames are checked before fusion:

- ExposureTime and ISO metadata must be present and parseable in every frame.
- If aperture metadata is present for only some frames, the check fails closed.
- The relative exposure proxy difference must remain within 12%.
- Missing, incomplete, or mismatched metadata rejects the merge; no gain compensation or exposure-bracket merge is attempted.

The sharpest ranked frame is used as the metadata/reference frame.

## Previously unfinished Fujifilm Mode work — source audit

| Area | Current source evidence | Remaining validation |
|---|---|---|
| Built-in film looks | 95 unique built-in recipes covered by unit tests | Does not establish 326 functioning filters |
| Supplied looks | 22 new supplied looks plus a mapped Portra 160 entry are covered by tests | Verify the complete licensed asset archive and every imported file |
| Optional archive | Separate 41-entry archive catalog is referenced in source comments | Confirm the archive assets are bundled and surfaced in the UI |
| PNG / CLU1 / LUT assets | Parsers and LUT application code exist | The current branch does not prove all 247 PNG and 23 CLU1 files are present and loadable |
| Duplicate handling | Normalized-name merge prefers the supplied/imported look | Run a full catalog/asset duplicate audit after the complete archive is available |
| Half Mode | Existing policy and tests restrict the allowed look families and block LunaDream/Night Shot | Device UI and preview/capture parity test |
| Live filter preview | API 33+ uses AGSL/RenderEffect; unsupported older APIs do not claim a live LUT preview | Device/GPU validation across target Android versions |
| Watermark / orientation | Shared finalizer, EXIF handling and geometry policies exist | Portrait and landscape camera-device validation |
| Model MP targets | 50 MP / 108 MP output geometry and watermark-canvas targets have unit tests | Validate actual saved dimensions and model identity on-device |
| LunaDream/Night Shot | Output validation, EXIF restoration and watchdog paths exist | Full burst, watermark, MP and thermal test on target hardware |
| UI smoothness / heat | Worker limits, bounded row/tile work and watchdogs are present in source | Measure frame pacing, memory pressure and device temperature under sustained capture |

Do not report the 326-filter / 247-PNG / 23-CLU1 requirement as complete until the complete asset archive is present, cataloged, decoded and tested in the APK. Do not treat JVM tests as a substitute for CameraX/device tests.

## Build and release gate

Required before declaring the integrated build release-ready:

1. Run the full Android Gradle unit-test and debug APK build workflows.
2. Check the merged APK contains the complete intended LUT/filter asset set.
3. Test LunaDream 1.0/2.0 and Night Shot on real hardware for orientation, actual saved MP, watermark integrity, moving-subject ghosting, low-light noise and thermal stability.
4. Verify HDR controls remain blocked and no HDR/Ultra-HDR bytes are produced by the capture pipeline.
