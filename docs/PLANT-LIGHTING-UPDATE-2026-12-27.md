# HCGT Gorilla GrowMeter v0.2.0-dev — Plant lighting and photoperiod
**December 27, 2026 (user's Pacific date) · Android sandbox · $0 paid services**

## User direction
The app must help cannabis growers with plant-relevant light, particularly red and blue light, vegetative/flowering context, and the 12-hour light/dark interval. It must not be another generic lux-only tool. Preserve the existing app, avoid paid services, and document changes with Git history.

## Implemented and why
- **Cannabis photoperiod:** stored per grow profile and space; an editable planned ON/OFF schedule and one-tap 12-hour plan generated from the user-entered ON time. Displays planned light/dark duration, current planned phase, next transition and approximate countdown based on phone local time. Midnight supported. The foreground clock updates every 15 seconds; no background monitoring, alarms, claims of actual darkness or light control. Manual observed ON/OFF and timestamp remain distinct from scheduled state.
- **Plant light spectrum:** introductory blue (400–500 nm), green (500–600 nm), red (600–700 nm) bands; stage and fixture selection; optional reference data. These are general plant photobiology concepts, not strain-specific recommendations or hardcoded target ratios.
- **Reference provenance:** external instrument or fixture specification is selected by the user. Optional red/green/blue photon percentages must be compatible 400–700 nm band data and total 100% within 0.1 percentage point (rounding allowance). Optional canopy PPFD must be independently instrument-measured, not a marketing fixture specification, lux, Kelvin or camera RGB. User inputs are not verified by the app. An input ceiling of 100000 is a software validation limit, not a biological target.
- **Projected daily light integral:** DLI = external PPFD × planned light minutes × 60 / 1,000,000, in mol/m²/day. Constant external canopy PPFD is assumed across the plan. This is a projection, not an actual integrated daily measurement; sunlight and variable fixtures can invalidate that assumption.
- **Existing functionality maintained:** live ALS lux/fc, hold, pause, optional calibration, 9-point map, camera visual RGB sample, external Kelvin, notes, CSV, portable record backups. Phone ambient sensor and processed camera data do not identify the full photon distribution or reliable wavelength percentages. No lux-to-PPFD or RGB-to-wavelength converter.
- **Data compatibility:** no schema or backup format change. Schedules already use typed database fields. New structured reference is saved as a validated, versioned note (Plant light reference v1), so record backup/export keep it and prior app versions can still read it as a journal note. Latest record ordered by timestamp then row ID; scoped to profile and space. Malformed reference notes are skipped. Restoring a backup reloads the latest saved plan/reference for the active profile.
- No Internet permission, paid APIs, cloud deployment, new device permissions, or remote Git publishing. The app remains Kotlin Android with previous optional Rust engine source; APK uses Kotlin fallback (Rust JNI not bundled). New plant math is pure Kotlin and tested in the offline JVM.

## Evidence and scientific rationale
- Ahrens et al., *Is Twelve Hours Really the Optimum Photoperiod for Promoting Flowering in Indoor-Grown Cultivars of Cannabis sativa?* Plants (2023), https://pmc.ncbi.nlm.nih.gov/articles/PMC10386198/ — flowering responses depend on cultivar, 12 hours is a common schedule but not a universal optimum.
- Michigan State University, Yujin Park and Erik Runkle, *Far-Red & Light Intensity Interaction*, indoor lighting guide, https://www.canr.msu.edu/floriculture/uploads/files/Indoor%20lighting%20guide-mid.pdf — red and blue bands and spectral effects on plant morphology and photosynthesis.
- Michigan State University, *A Closer Look at the Effect of White LEDs on Plant Performance*, https://www.canr.msu.edu/floriculture/uploads/files/White%20LED%20study.pdf — blue, green and red photosynthetic bands; green also contributes.
- Purdue Extension, Torres, Currey, Lopez and Faust, *Measuring Daily Light Integral*, https://www.extension.purdue.edu/extmedia/HO/HO-238-B-W.pdf — DLI as accumulated photosynthetic light, measured with quantum sensors. Constant-light projection is dimensional arithmetic, not an actual reading.

## Verification performed in free sandbox
- Offline Gradle 8.9/JDK 21/Kotlin 1.9.23, Android SDK 35/build tools 35.0.0: `assembleAndTestDebug` succeeded; APK versionCode 3, versionName 0.2.0-dev, package tech.hcgt.growmeter, minSdk 26, targetSdk 35.
- Pure JVM JUnit: 38/38 passed (27 previous + 11 new plant-light tests).
- Python SQLite: 25/25 passed (22 previous + 3 new scoping and ordering checks).
- Added two Robolectric tests for actual Activity preset/reopen and reference/plan backup restoration; **not executed** because normal AGP/Robolectric dependencies remain unavailable locally.
- APK signature/zip alignment/integrity and package metadata checked. Existing certificate reused; compare evidence/v0.2.0/apk-verification.log. Database schema unchanged.
- No Android device or working emulator was available. No actual sensor, camera, interface rendering, device upgrade or darkness detection claim. Phone field test remains necessary.
- Logs: evidence/v0.2.0/final-build.log, sqlite-tests.log, apk-verification.log.

## Phone acceptance checklist
1. Back up saved records in existing app if desired. Install the new signed debug APK over the installed version; do not uninstall. Confirm Android accepts the update and previous profile records remain visible.
2. Open Cannabis photoperiod. Enter 18:00 and tap Set 12h light / 12h dark. Confirm saved OFF is 06:00, both durations are 12 hours, and planned phase/next time are reasonable. Close/reopen and switch profiles; verify saved and independent data.
3. Manually log ON or OFF, verify latest observed timestamp and planned clock remain separately labeled.
4. Open Plant light spectrum. Set stage and fixture; choose No external data and leave all numeric fields blank. Save; confirms app works without purchasing a sensor.
5. For a synthetic calculation check only, choose Independent instrument, input PPFD 500 and optional percentages 20/30/50, save with a 12h plan. Expected projected DLI = 21.60 mol/m²/day. This is an arithmetic test, not a grow target. Reject partial bands, totals outside allowed rounding, and PPFD from a fixture label. Clear test values or replace them with actual reference entries.
6. Confirm live lux/fc and camera RGB remain labeled; backup and restore reference/history and verify profile isolation.
7. Report device model, Android version, screenshots and any issues before treating it as release-ready.

## Known limits and decisions
We chose stage/fixture/reference capture, an explicit editable 12h preset and clock, and independent-measurement-only DLI rather than making up spectrum ratios. The user did not specify a cultivar, fixture, reference instrument or exact light targets. No claim is made that the phone can measure wavelength distribution, actual PPFD, photoperiod adherence, or crop outcomes. Offline app compile and JVM/SQLite validation do not substitute for physical device testing. This is a debug build, not a Google Play release.
