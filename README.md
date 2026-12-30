**Build reliability review (2026-12-30):** [current validation and known blockers](docs/DEBUG-BUILD-2026-12-30.md). The 2026-12-27 Android report is a historical v0.1.0 checkpoint, not the v0.2.7 test count.

**Current Android beta [v0.2.7 Field tools](docs/FIELD-TOOLS-v0.2.7.md)** · [Test APK](apk/GrowMeter-v0.2.7-Test.apk) · [Sandbox evidence](evidence/v0.2.7)

**Previous beta [v0.2.6 test guide](docs/TRANSPARENCY-v0.2.6.md)** · The older milestones below describe previous builds.

> **Historical checkpoint v0.2.5-dev (debug regression fixes).** See [debug validation](docs/DEBUG-VALIDATION-2026-12-28.md) for reproduced map, backup and sensor-diagnostic defects, 106 passed JVM/SQLite tests, and remaining phone-validation limits.

> **Current development: v0.2.4-dev (source-specific lux to PPFD).** See [spectrum-factor update](docs/SPECTRUM-CONVERSION-2026-12-28.md) for the approximate conversion calculator, provenance, custom factor, and validation limitations. No universal multiplier or measured-spectrum claim.

> **Latest development: v0.2.3-dev (RAW sensor lab and validation).** See [RAW sensor update](docs/RAW-SENSOR-VALIDATION-2026-12-28.md): optional experimental Camera2 RAW capture, numerical observation journal, ALS repeatability/proportional-response tests, isolated Rust calibration math and synthetic tests. Real device and reference-meter validation, per-model curves, and Rust JNI are pending.

> **Latest development: v0.2.2-dev (canopy measurement workflow).** See [canopy update](docs/CANOPY-MEASUREMENT-2026-12-28.md): sensor-specific measurement instructions, optional session paired-reference PPFD estimate, editable user target bands, and relative 9-point uniformity. No phone-model calibration or device accuracy certification.

> **Latest development: v0.2.1-dev (adjustable lighting controls).** See [adjustable controls](docs/ADJUSTABLE-CONTROLS-2026-12-28.md) for independent channel sliders, per-space stage presets, adjustable time controls and the local simulator. Bluetooth excluded; real hardware integration is not implemented.

> **Latest development: v0.2.0-dev (plant lighting and photoperiod).** See [plant lighting update](docs/PLANT-LIGHTING-UPDATE-2026-12-27.md) for spectrum references, 12-hour schedule and countdown, projected DLI, test evidence and device acceptance. Earlier sections below are retained as historical development notes.

> **Latest development: v0.1.1-dev (review-driven update).** See [competitor review update](docs/COMPETITOR-REVIEW-UPDATE-2026-12-27.md) for the changes, evidence, limits and device test plan. The previous v0.1.0 source and APK remain in Git history.

> **2026-12-27 Android build checkpoint:** a debug APK was compiled and signed in the sandbox using the offline Gradle task. Six JUnit and 17 SQLite tests passed. Standard AGP dependency resolution, real Android device runtime and Rust JNI remain unverified. See ANDROID-BUILD-REPORT.md for current status; the source-only prototype evidence below is historical.

# Gorilla GrowMeter — HCGT Android prototype 0.1.0-dev
**Humboldt County Gorilla Tech | December 27, 2026**

Native Android source project. No paid services or deployment were used.
No APK is included: the local sandbox lacked Android SDK and Gradle.
The calculation and storage components were tested separately; actual
Android sensor, camera, JNI linkage, UI and export workflows remain unverified.

## Implemented in the source
- Android ambient light sensor (TYPE_LIGHT), no synthetic readings. Detect
  missing sensors and reject invalid/saturated samples; foreground only.
- Calibration to an independent lux reference, session min/mean/max.
  Average is per delivered sensor event, not time-weighted.
- Profile separation: closet, tent sizes, room, greenhouse, outdoor and custom.
- A nine-point relative light map; current map is in memory, individual
  readings are saved to profile history.
- Camera-app thumbnail center RGB sample. The app stores only numeric RGB,
  not the image; the external camera app may retain its own image. Camera
  auto white balance, exposure and tone processing make RGB a visual sample,
  not spectral composition, and **not a valid automatic Kelvin measurement**.
  There is a separate entry field for an independent meter's Kelvin reading.
- Planned light and dark times (24-hour time, midnight crossing supported);
  manual observed ON/OFF events and notes. No automatic background sensing
  or alerts, stage recommendations or claims of actual elapsed photoperiod.
- SQLite on-device records, profile-filtered history and CSV export via
  Android document picker. Spreadsheet formula prefixes are neutralized.
- No INTERNET permission, automatic Android backup disabled, no account.
- Kotlin UI/data adapter and Rust calibration/time engine source. The app
  attempts the Rust JNI load and known-value self-check; uses a clearly
  labeled Kotlin fallback if unavailable.

## Verified evidence
- SQLite actual schema: 17/17 Python sqlite3 tests passed.
- Rust core: initial free Rust Playground compile showed two unsafe export
  attribute errors with its toolchain. Replaced no_mangle with
  unsafe(no_mangle), pinned minimum Rust 1.82, reran; 14/14 tests passed.
  Includes direct FFI entrypoint tests with null unused pointers; this does
  NOT establish Android JNI linking or NDK ABI behavior.
- Kotlin pure JVM core and checks: 20/20 passed in Kotlin Playground,
  Kotlin fallback used. Kotlin Playground reported 2.5.0; the project
  pins Kotlin Gradle plugin 2.0.21 and therefore must be compiled separately.
- XML parsing and source-level no-network/JNI symbol checks passed.
- No final APK, Android instrumentation, emulator/device or calibration
  accuracy testing occurred. Browser tests used newly written generic
  math/fixture code only, no personal sensor records; no share links made.
- Raw browser output and exact sqlite3 test logs in evidence/.

## Build on Windows (free tools)
1. Extract the whole project. Install Android Studio from
   https://developer.android.com/studio (if not already installed).
2. Open this directory as an existing project. Use JDK 17 or compatible
   Android Studio JDK, Android SDK 35, AGP 8.7.3 and Gradle 8.9.
   The Gradle distribution/wrapper JAR is **not bundled**. If necessary
   install the official Gradle 8.9 distribution and run
   `gradle wrapper --gradle-version 8.9` in the project directory, then
   sync Android Studio.
3. Build the debug APK: `.\gradlew.bat :app:assembleDebug`.
   Run on a physical Android device with an ambient light sensor. The
   first build can use Kotlin fallback without native libraries. SDK/tool
   installation and first dependency resolution require internet, not
   paid services.
4. For optional native Rust integration, install the Android NDK via
   Android Studio, Rust stable >=1.82 and cargo-ndk. From engine/ build
   the JNI library for arm64-v8a (phone) and x86_64 (emulator) into
   app/src/main/jniLibs/ using cargo-ndk, then rebuild the APK.
   Verify both Kotlin fallback and loaded Rust paths on-device.
5. Independently reproduce SQLite checks with Python:
   `python -m unittest discover -s tests -v`.
   Run Rust checks from engine/ with `cargo test --offline`.
   The standard JVM math checks are in tests/MeterMathChecks.kt,
   in the same package as MeterMath.kt.

## Phone acceptance required
1. Install debug APK; confirm first-launch screen, no fabricated lux,
   normal sensor updates, missing-sensor handling, saturation behavior,
   and foreground pause/resume.
2. Compare lux readings against a trusted independent meter across
   several light levels and phone orientations. Do not advertise accuracy
   until each relevant device has physical validation.
3. Change profiles and ensure prior histories don't appear in the new
   profile. Capture grid points; test resets and CSV export.
4. Use neutral target for camera test; ensure cancellation/no thumbnail
   is handled and no spectral/Kelvin claim is displayed for RGB sample.
5. Record a manually chosen schedule crossing midnight and observed ON/OFF
   events; verify planned durations and saved timestamps.
6. Rotate or recreate activity while camera/file picker open; test
   no permission/sensor, denied output, process recreation.
7. Test JNI with loaded ABI and fallback; compare results; package
   all required native ABIs if releasing the native variant.

## Future work, not implemented
Independent color/spectral calibration, reliable external sensor support,
PPFD/DLI (only with validated sensor/source models), automatic monitoring,
persistent/reloadable heatmap sessions, PDF reports, PhenoLock/Cloudflare
sync, iOS, Play Store publication. No publishing or paid resource is authorized.

## Official sources used
- https://developer.android.com/develop/sensors-and-location/sensors/sensors_environment
- https://developer.android.com/reference/android/hardware/Sensor
- https://developer.android.com/guide/components/intents-common
- https://developer.android.com/build/releases/about-agp

## Git checkpoint (December 27, 2026)
The app owner reported that the development app is working on a real phone. This is a self-reported smoke check rather than instrumented acceptance or calibration. The historical source-only notes above are intentionally preserved; refer to [development history](docs/DEVELOPMENT-HISTORY.md), [device test log](docs/DEVICE-TEST-LOG.md), and [Android build report](ANDROID-BUILD-REPORT.md) for the current evidence and limitations. The exact distributed APK is in apk/.
