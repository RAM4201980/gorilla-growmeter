# HCGT Gorilla GrowMeter v0.2.4-dev — spectrum-dependent lux conversion
**2026-12-28 · Humboldt County Gorilla Tech · Free Android sandbox**

## What and why
Lux is photopic illuminance (human visual sensitivity); PPFD is photon flux density in the 400–700 nm band. For a *known, unchanged spectrum* and appropriate illuminance measurement, PPFD ≈ lux × CF, where CF has units (µmol/m²/s)/lx. CF is the reciprocal of lux per unit PPFD, not the same numerical value. The user's example of 30,000 lx × 0.0185 is 555, not 540. A custom 0.0140 example produces 420. These are conversions, not evidence of phone accuracy.

## Implemented
- New independent "Lux → PPFD · lamp-factor estimate" section. Twelve explicit representative or named lamp spectra; no selected default.
- Preset factors are visible with source: Apogee examples (sunlight 0.0185; cool-white fluorescent 0.0135; mogul HPS 0.0122; double-ended ePapillion 1000 W HPS 0.0130; MH 0.0141; CMH942 0.0154; CMH930-Agro 0.0170). White LED examples (Philips Luxeon Rebel spectra as documented by AGi32: 2700 K 0.0181; 3000 K 0.0171; 3500 K 0.0146; 4000 K 0.0143; 5000 K 0.0146). The LED factors are not valid universally for lights with equal CCT. Numerical factual conversion factors stored, not copied interface or calculator.
- Custom/red-blue/mixed/other requires positive finite CF and source description supplied by the user. No generic red-blue, mixed, full-spectrum, or unknown fixture factor. Actual spectrum, channel settings, diffuser and sensor spectral response matter. Custom basis is explicitly user-supplied, not verified.
- Calculate from manual lux or snapshot current phone lux (under existing ALS adjustment, when reading positive, active, not held, not near reported range limit or recently variable). The phone sensor may still be inaccurate or stale, and the last event may not be recent on on-change hardware. No automatic reference pairing or source detection. Entered zero mathematically yields zero, never proof of darkness.
- Last calculation explicitly says approximate, not measured PPFD. Display rounded to whole units (nonzero values below one labeled less than one); journal retains the full numerical calculation and factor, lamp, source and lux-input provenance. Editing controls invalidates last calculation; switching grow profile clears inputs/result. Save as existing profile-scoped note; not a new calibration profile. No schema or backup-format change.
- Does not replace the paired reference estimator, target comparison, independent PPFD record, projected DLI or experimental RAW lab. They remain separate. No factor automatically applied to an already PPFD-calibrated curve. No new permissions, Bluetooth, networking, payment, or hardware control.
- Kotlin arithmetic is executable in Android; added explicit Rust multiplier function and synthetic unit test alongside existing divisor form. Rust module uses distinct function names to avoid unit confusion. Rust Android JNI still not built; current APK is Kotlin. No local Rust compiler/NDK available, so this newly added Rust test was not run. Previous 8 isolated Rust calibration test passes are historical, not counted as new tests. No new code submitted externally.

## Deriving a factor from real spectral data (future research)
For spectral irradiance E(lambda) in W m^-2 nm^-1 and wavelength in meters in the photon expression:
- Illuminance = 683 × integral E(lambda) V(lambda) d(lambda), using the full relevant photopic spectral range, not arbitrarily truncating to PAR.
- PPFD = 10^6/(N_A h c) × integral from 400 to 700 nm of E(lambda) × wavelength_in_meters d(lambda).
- CF = PPFD / illuminance. A consistent relative SPD scale cancels in the ratio. Integrals require wavelength grid, units, interpolated photopic response, proper integration range, and positive illuminance denominator.
The presets are source examples, not a measured lamp SPD library; no genuine measured spectral arrays or model-specific raw-to-lux calibration exist in this build. SPD integration, camera spectral sensitivity curves, and real matched reference validation remain research tasks. A phone lux sensor or three RAW/RGB channels cannot ordinarily recover the full SPD uniquely. Use the direct RAW-to-PPFD calibration path separately if actual reference training supports it.

## Source references
- https://www.apogeeinstruments.com/conversion-ppfd-to-lux/ — representative and named discharge, fluorescent and sunlight conversion factors.
- https://docs.agi32.com/AGi32/Content/adding_calculation_points/PPFD_Concepts.htm — photon-energy/SPD relationship and specific white LED example factors per kilolux, divided by 1000 for per-lux units.
- https://files.cie.co.at/756_CIE_TN_002-2014.pdf — photopic spectral weighting and SI photometric relationship.
- User's custom 0.0140 example was tested as a supplied custom value, not a universal preset.

## On-phone acceptance to perform
1. Back up the existing profile records. Install the same-signer debug update; confirm records and previous functions.
2. Open Lux → PPFD; enter 30000 lx; select sunlight, then calculate 555. Switch to conventional HPS (366), 3500 K example (438), then custom 0.0140 with fixture/source text (420). No factor selected or empty/invalid custom provenance must reject.
3. Try manual zero, and invalid values. Confirm approximate label and no automatic feeding into DLI or target comparison.
4. Try phone snapshot in stable light; pause, hold, cover/zero, variable or range-limit sensor cases should not produce a new phone estimate. Verify actual numerical reading and source.
5. Save an estimate, switch profile and check input/result reset and notes remain scoped. Export and restore a backup.
6. Repeat comparison against independent calibrated lux and quantum meters for actual fixture/dimmer/channel settings. Quantify spectral mismatch and actual error before making any comparative accuracy claim.

## Actual verification
- Offline Android SDK 35 / JDK 21 / Gradle 8.9 / bundled Kotlin 1.9.23: `gradle --offline --no-daemon --console=plain -p offline assembleAndTestDebug` succeeded in 54 seconds. **71/71 JVM tests**, including 9 new factor tests. Existing Kotlin warnings (deprecated Android API, redundant null check and ambiguous RAW callback return label) remain, not new converter errors.
- `python3 -m unittest discover -s tests -v`: **29/29 SQLite tests**, including new profile/record-source separation test. Existing schema unchanged.
- Total **100 passing tests run in this release**, JVM and SQLite, not Android instrumentation or physical sensor validation. No new Rust test run.
- APK version 0.2.4-dev / versionCode 7, package tech.hcgt.growmeter, min API 26, target 35. Signature schemes v2/v3 and zip alignment verified; signing certificate SHA-256 matches v0.2.3-dev (ab8d4a25aabbafc9216833cce6d2e2e6d8e656ad3227beb34a45ce32b3e0ca91). APK SHA-256 a09edf7b60e0ab454293ea9d8d74b6677046c3f2f06b9d144c5719dceb54fb11. Camera only, optional feature; no INTERNET or Bluetooth permission. No Rust native library included.
- No device/emulator available and no real quantum-meter/SPD dataset, so runtime, accuracy and competitor comparisons still unverified.
- No paid services or remote deployment. Source, debug APK and evidence committed to local Git; complete offline history bundle, no signing secrets included.
