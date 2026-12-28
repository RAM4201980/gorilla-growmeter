# HCGT Gorilla GrowMeter v0.2.2-dev — Canopy measurement workflow
**2026-12-28 · Humboldt County Gorilla Tech · Free Android sandbox**

## User direction
The user supplied competitor measurement steps from Photone, proposed example PPFD stage ranges (seedling 100–300, vegetative 300–600, flowering 600–900 µmol/m²/s), and correctly emphasized phone sensor spectral and calibration limitations. Implement our own usable workflow; preserve existing adjustable controls, spectrum references, local journal, and offline operation. No copied competitor UI, calibration profiles, or proprietary algorithms.

## Changes
- Measurement guide: identify source (white LED, red/blue LED, HPS, CMH, fluorescent, sunlight, other; unknown/mixed available for lux). Hold uncovered ambient light sensor at consistent canopy height, face fixture, prevent shadows, wait for a steady reading and measure evenly spaced points. Photone's camera diffuser procedure does not automatically apply to GrowMeter's ALS mode.
- Stage reference bands are user-supplied planning examples, **not universal crop targets**. Optional seedling, vegetative, flowering, and custom entries are editable before saving. The most recent valid target is stored per profile/space in a versioned journal note, compatible with existing database and backup. Comparison is descriptive (below/within/above *selected* range) and only when a valid estimated PPFD is available. No automatic crop-optimization decision or light control.
- Optional live paired-reference model: user selects a specific source, confirms unchanged setup and enters an independent quantum meter's PPFD reading taken at the same point as a steady, live, nonzero, nonsaturated ALS reading. Estimated PPFD = external PPFD × current raw lux / reference raw lux. This is a one-point empirical approximation; no factory calibration or validated sensor linearity. No default light source multipliers, no conversion based on camera RGB/Kelvin. No estimate for missing reference, unknown/mixed source, mismatched source, unconfirmed conditions, variable/near-limit readings or raw values outside 0.5–2 times the reference. This numerical guard is a chosen software limitation, not proof of physical accuracy. A changed spectrum, sensor orientation, angle, fixture, covering or device invalidates the assumption. Calibration is session-only and cleared on app pause, profile change, source change, saving fixture/reference settings, changing lux calibration, or explicit clear. Explicitly saved estimated PPFD journal notes contain provenance (source, raw lux, paired reference values).
- Native 9-point relative lux map now has amber-to-green color coding relative to captured readings; point count/partial map, minimum, mean, maximum and minimum/mean uniformity percentage. All-zero map has no defined uniformity ratio. This is relative coverage, not absolute plant target compliance. Existing map schema/history preserved.
- Added Seedling, CMH and Fluorescent options to existing plant-reference choices without removing old entries. Prior controls and simulator remain; still no Bluetooth or Internet permission and no actual fixture control. Existing nine-point map stays fixed-size; before/after map comparison has not been implemented.
- No phone-model accuracy claims. Existing external PPFD DLI projection remains separate from optional paired-reference estimate. Phone camera still provides visual RGB only, not measured spectrum or intensity. Lux sensor and calibration remain estimates.

## Evidence and citation trail
- Photone, Different Light Intensity Sensors: https://growlightmeter.com/guides/different-light-intensity-sensors/ — camera mode uses device-specific calibration; ALS fallback less accurate.
- Photone, Common Mistakes: https://growlightmeter.com/guides/common-mistakes/ — diffuser requirements depend on sensor mode.
- Photone, feature list: https://growlightmeter.com/features/ — competitor offers many sensing and calibration features; no competitor data or code imported.
- Tabaka and Wtorkiewicz, Analysis of the Spectral Sensitivity of Luxmeters and Light Sensors of Smartphones in Terms of Their Influence on Results of Illuminance Measurements: https://www.mdpi.com/1996-1073/15/16/5847 — spectral sensitivity differences affect measurement accuracy.
- Colorado Cannabis Environmental Best Management Practices Guide (2022): https://sbg.colorado.gov/sites/sbg/files/documents/Cannabis%20Environmental%20Best%20Management%20Practices%20Guide%202022_FINAL_0.pdf — need for appropriate light measurement and setup-dependent fixture placement.
- Fluence, Photobiology Guide: https://fluence.science/wp-content/uploads/2018/11/Fluence-Photobiology-Guide-2019.pdf — industry examples vary by stage; not a universal biological recommendation. The exact stage band values in this app were provided by the user.

## Validation plan and results
- Build signed debug APK offline using Gradle 8.9, JDK 21, Kotlin 1.9.23, SDK 35 (versionCode 5, versionName 0.2.2-dev; existing package and signer).
- 27/27 Python SQLite tests passed, including newest target/profile isolation. JVM tests: 51/51 passed (44 previous + 7 new canopy math tests). Offline build succeeded in 1m 36s.
- Prepared one new Robolectric test for loading saved target and not inventing a PPFD reading; real Android/Robolectric runner not available and test is not executed.
- Verify signature, ZIP alignment, package metadata, permissions, identical database schema and portable whole Git bundle. Logs in evidence/v0.2.2.
- Paid services: $0. Physical sensor and actual Android UI operation are not verified. No fixture connected or controlled.

## Phone acceptance
1. Back up records. Install signed updated APK over old app without uninstalling. Check records remain.
2. Choose light source, observe lux with ALS uncovered at consistent canopy height. Confirm no estimated PPFD appears without independent paired reference.
3. For synthetic input validation only, if a real reference meter is not available, do not label made-up data as measured. Pure unit tests establish arithmetic, not physical accuracy. If a genuine reference is available, pair it and observe estimate in same unchanged setup. Change source, leave app, uncheck setup or save changed fixture settings; verify estimate is cleared. Test sensor range/stability guards.
4. Load optional stage range, adjust bounds, save and switch profiles; verify target scopes and comparison remains unavailable without valid reference.
5. Populate canopy map at nine positions, ensure partial/complete labels, min/mean/max, relative colors and uniformity; reset map and compare to a fresh map manually. Verify backup/restore/export preserve notes.
6. Report device model and sensor behavior; no product accuracy certification until reference-meter field validation.

## Remaining limitations
An independently calibrated phone-camera PPFD measurement pipeline would require a device-specific lab/reference dataset and physical validation. This build uses the ALS only and cannot guarantee PPFD accuracy, assess crop health, control light hardware, or identify actual spectral photon distribution. The PPFD approximation is optional and cleared when the app is backgrounded. All calculations are in Kotlin in the built APK (optional Rust JNI not bundled).
