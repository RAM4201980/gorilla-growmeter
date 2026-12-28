# HCGT Gorilla GrowMeter — GitHub Copilot handoff

**Owner:** Roberto Marquez, Humboldt County Gorilla Tech (HCGT)
**Checkpoint:** December 28, 2026 (Pacific time)
**Project:** Gorilla GrowMeter, private Android development beta
**Baseline:** v0.2.5-dev, versionCode 8, application ID `tech.hcgt.growmeter`
**Exact Git commit:** `fe501caac1c9595a0bbe9f4e4df607b595756b07` (tag `v0.2.5-dev`, branch `main`)

## Instructions to Copilot

Continue the existing project, not a replacement or redesign. Read this file, the actual source, the latest debug report, and test logs before editing. If earlier README or launch documents conflict with the latest v0.2.5 report or code, use the later evidence. Do not claim undocumented progress.

- Keep the project free to develop and test. Prefer installed, free, appropriately licensed tooling; ask Roberto before any cost, paid API, account signup, remote upload, push, deployment, publication, or store submission. Do not publish proprietary source, records, credentials or signing keys. Use local sandbox testing first.
- Preserve all original Git history, evidence, APKs and source. Create a new branch for work, keep commits small, add regression tests, record the problem, reproduction, root cause, fix, exact commands/results, remaining risks and checkpoint. Do not discard older work. Preserve the on-device SQLite data and backup format; any future schema migration requires compatibility tests and owner review.
- Kotlin is the present Android UI, platform adapter and executable math path. Rust is the intended deterministic numerical core. Preserve the Rust engine; do not claim native integration unless a real NDK build, ABI packaging and device runtime JNI verification pass.
- Keep offline-first and privacy-first. Existing app has optional camera permission, no INTERNET permission and no Bluetooth. Do not reintroduce Bluetooth or create fictional fixture control. Physical control is a separate future integration only after the actual fixture/protocol and safety requirements are identified and authorized.
- Distinguish actual sensor lux, user-entered independent measurements, estimates, simulated controls and planned schedules. Never market unverified accuracy, actual spectrum, Kelvin or measured PPFD from RGB/ALS alone. No universal conversion factor. Never invent sensor spectral curves or calibration datasets.
- Do not report a skipped check as passing. Clearly distinguish local JVM/SQLite tests, APK compile/signature verification, emulator/device tests, and physical calibration.

## Product and existing functionality

The product is an inexpensive phone-based horticultural light meter for small grow spaces, tents, closets, rooms and greenhouses, including the owner's intended cannabis-growing audience. The goal is a dependable, transparent instrument that improves on generic lux apps, not a camera gimmick.

- Ambient light sensor (ALS) measurements in lux/foot-candles, reference adjustment, hold and measurement-quality warnings.
- Optional independently paired PPFD reference data and bounded estimates. Spectrum-specific lux-to-PPFD estimator with 12 illustrative presets and a user-supplied factor/source. Formula: PPFD estimate = lux × CF (CF in micromoles per square meter per second per lux). Factors are not interchangeable; see actual SpectrumFactor.kt and its source notes.
- Relative canopy mapping and uniformity; optional reference measurements, editable targets and capture workflow. Keep measured versus estimated data identifiable.
- Adjustable local fixture plans, including intensity, channel settings and light/dark times; these are simulations, not real hardware commands. Configurable 12/12 and other schedules, planned photoperiod and recorded observations; do not represent plans as automatic monitoring.
- DLI projection based on an explicitly selected PPFD input and planned duration, not continuous measured DLI.
- Camera color observations and Camera2 RAW/manual research lab with capability checks; RGB/RAW is not a calibrated spectrometer. Device-specific spectral characterization, diffuser response and reference calibration remain unfinished.
- On-device profiles/records, SQLite, CSV and portable backup/restore. No account or cloud dependency in the existing build.
- Owner proposed a one-time $0.99 price and zero-upfront-fee marketplace. This is not an approved pricing decision, implemented billing, store listing or verified payout arrangement. Keep store work separate until approved.

## Architecture / files

Open the actual files before making assumptions.

| Path | Responsibility |
|---|---|
| `app/src/main/java/tech/hcgt/growmeter/MainActivity.kt` | Android UI and lifecycle |
| `.../LiveMeter.kt`, `.../MeterMath.kt` | Live samples, quality and meter math |
| `.../PlantLight.kt`, `.../SpectrumFactor.kt` | Light calculations, factor provenance |
| `.../CanopyMath.kt`, `.../FixtureControls.kt` | Canopy map calculations and adjustable simulated controls |
| `.../SensorDiagnostics.kt`, `.../RawCameraLab.kt`, `.../RawFrameMath.kt` | Sensor diagnostics, RAW camera, RAW sample math |
| `.../RecordStore.kt`, `.../RecordBackup.kt` | Local SQLite records and portable backups |
| `app/src/main/assets/schema.sql` | Database schema |
| `app/src/main/AndroidManifest.xml` | Permissions, camera optional; no network or Bluetooth |
| `app/src/test/java/tech/hcgt/growmeter/` | Kotlin JUnit regression suite |
| `tests/test_storage.py` | Real SQLite schema and storage tests |
| `engine/Cargo.toml`, `engine/src/lib.rs`, `engine/src/raw_calibration.rs` | Dependency-free Rust source, Rust tests and JNI exports |
| `offline/build.gradle`, `offline/build-android.sh` | Previously validated offline Android build and JVM test entrypoint |
| `app/build.gradle.kts`, root Gradle files | Standard Android Gradle project; dependency resolution remains unverified |
| `docs/`, `evidence/`, `apk/` | Development records, exact historical logs and all eight APKs |

## Last verified release (v0.2.5)

The prior free sandbox run rebuilt the v0.2.4 baseline: 71 JVM and 29 SQLite tests passed. Added focused regression cases and reproduced three confirmed defects with four failing assertions before changing production code:

1. Restoring an old canopy reading with a higher database row ID could incorrectly replace a newer observation on the map. Fix: order by measurement timestamp descending then row ID descending, reload from stored records; preserve all history and clear watermark.
2. JVM accepted nonportable hex floats and float suffixes (`0x1.0p0`, `1.0f`), bypassing SQLite duplicate matching in crafted backups. Fix: require portable decimal syntax with optional decimal exponent before numeric validation and DB writes.
3. Equal raw lux readings with different independent reference PPFD values could produce different monotonic diagnostic results depending on capture order. Fix: report conflicting equal-raw observations consistently while accepting exact repeated pairs.

Final prior run: **76/76 JVM tests + 30/30 SQLite tests = 106 passing tests**. Build successful, APK v2/v3 signature and zip alignment verified. Actual SQL tested against SQLite, not Android instrumentation. No schema or permissions change. Existing source warnings of deprecated APIs, redundant checks and ambiguous RAW callback label remain. Latest APK is Kotlin with no native Rust library. Older isolated Rust tests do not prove Android linkage; no new Rust tests ran for v0.2.5.

Authoritative source: `docs/DEBUG-VALIDATION-2026-12-28.md`; exact evidence under `evidence/v0.2.5/` including baseline, red, final, SQLite, APK, device inventory and tool availability logs. Earlier documentation remains for history.

APK: `apk/HCGT-Gorilla-GrowMeter-v0.2.5-debug.apk`
- SHA-256: `bf50f2607076469bbed8594c06a6c03a46d686dbd0411a1cd4ce96ba10c3c40f`
- Debug signer certificate SHA-256: `ab8d4a25aabbafc9216833cce6d2e2e6d8e656ad3227beb34a45ce32b3e0ca91`
- minSdk 26, targetSdk 35, compileSdk 35, build tools 35.0.0. Debug APK, not production/store ready.

This handoff was prepared by restoring the saved Git bundle and checking package integrity. No new compilation, Rust test, Android-device test, sensor validation or calibration is claimed for the handoff itself. The owner's initial report that the app worked is an early smoke check, not validation of v0.2.5.

## Reproduce with free tools

First verify the restored baseline:
```bash
git status --short
git log -1 --oneline
git fsck --full
git switch -c fix/next-verified-regression
python3 -m unittest discover -s tests -v
```

The successful offline Android build used JDK 21, Android SDK platform 35, SDK build-tools 35.0.0, Gradle 8.9 and its bundled Kotlin 1.9.23/JUnit. SDK, JDK, Gradle, NDK, and signing keys are NOT bundled. Use already installed tools or official free downloads when necessary. No assumption that the Windows machine has WSL, Bash or tools installed. The direct SDK script is Bash and should use a compatible Linux/WSL environment with matching Linux tools. Standard Android Studio/AGP resolution is another path but not yet independently verified.

```bash
# Substitute actual local paths, after checking versions and availability.
export JAVA_HOME=/actual/path/to/jdk21
export ANDROID_HOME=/actual/path/to/android-sdk
export GRADLE_HOME=/actual/path/to/gradle-8.9
# Only use if the owner securely has the original key:
# export DEBUG_KEYSTORE=/secure/local/path/to/existing-debug.keystore
"$GRADLE_HOME/bin/gradle" --offline --no-daemon --console=plain -p offline assembleAndTestDebug
python3 -m unittest discover -s tests -v
"$ANDROID_HOME/build-tools/35.0.0/apksigner" verify --verbose --print-certs offline/build/Gorilla-GrowMeter-debug.apk
"$ANDROID_HOME/build-tools/35.0.0/zipalign" -c -v 4 offline/build/Gorilla-GrowMeter-debug.apk
```

The build script will generate a new debug key if the original is not provided. This means a newly built APK may **not** update the installed app signed by the previous key. Before installing anything, export/backup phone records and verify package and signer match. Do not uninstall the existing app or expose the old signing key. The original saved APK can be used to avoid introducing a new signer. The signing key and physical phone records are not in this archive.

When a free Rust compiler (>=1.82) is available, run separately:
```bash
cd engine
cargo fmt --check
cargo test --offline
cargo clippy --offline --all-targets -- -D warnings
```
These are next-run checks, not newly passing results. Inspect installed tools first. Native Rust Android integration needs an NDK project build and runtime/ABI checks, including fallback, no native load crash, parity between Kotlin and Rust, and packaged native library verification.

## Next priorities, in order

1. Verify the baseline in the new environment. Read preserved logs and reproduce current builds/tests; report unavailable tooling rather than pretending. Review RAW camera permission/lifecycle warnings and untested Android behavior.
2. Run physical-phone acceptance with Roberto's authorized device: launch, missing/denied sensor/camera support, hold/unhold, profile switching, pause/resume, rotation, file picker, backup/export/restore, schedule crossing midnight, mapping and saved point selection. Use a sample backup, not private records. Record phone/Android version, exact APK hash and observed results. Older phones and newer phones must be judged by sensor capability and verification rather than age alone.
3. Build a device capability report: ALS range/resolution, Camera2 hardware capabilities, RAW/manual support, exposure metadata, clipping, saturation, stability. Make unsupported or uncalibrated modes explicit. Check lifecycle and camera data flow before adding features.
4. Plan actual reference calibration as research: independent quantum/lux meter, consistent identified lamp/diffuser and device, recorded sensor data, held-out validation, residual error, repeatability and cosine response. No fabricated spectral matrices, no claims of accuracy without measurements or universal PPFD conversion. No instrument purchases without approval.
5. Once tooling is available, verify isolated Rust math and native linkage on a separate branch. Keep the tested Kotlin path while proving parity and behavior. Never drop sensor/measurement uncertainty.
6. Only after device reliability and evidence: review current zero-upfront-cost marketplace requirements; prepare privacy policy, honest listing, paid download decision, production signing plan and release acceptance. Ask before any expenditure or public release.

## Working agreement and required report

For each new task, give Roberto a concise report with:
- Start commit and branch; defect/reproduction or explicit request.
- Files examined/changed, root cause and reason for each fix.
- Exact commands, actual observed pass/fail/skip counts, and raw logs in an evidence directory.
- APK location, package/version/hash/signer (if newly built), schema compatibility and known risks.
- Local commit/checkpoint, outstanding device/reference tests and anything requiring approval.
- Preserve earlier artifacts; do not push, deploy or spend money.

**First prompt for Copilot:** Read this handoff and the v0.2.5 debug report. Inspect the repository and its Git history, verify the exact baseline, inventory installed free tools, rerun the available tests, and report confirmed gaps and reproducible defects before making changes. Keep it free, local, offline-first and honest. Do not redesign, upload, publish or spend money.
