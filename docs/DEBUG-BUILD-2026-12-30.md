# GrowMeter v0.2.7 build reliability review — 2026-12-30

Base: GitHub main `df7e869333ab65d6bd79cf6d84fb4e408ccf0030` (v0.2.7, versionCode 10). The December 27 `ANDROID-BUILD-REPORT.md` describes v0.1.0. The actual current source has 110 pure JVM tests, 11 Android/Robolectric test methods, and 37 baseline Python checks. The December 28 evidence reports 110 + 37 passed; those historical numbers are not a new run.

## Confirmed defects and fixes

- The offline shell script accepted relative `BUILD_DIR` values but changed into the DEX directory while assembling ZIP contents. Real stock-script build with `BUILD_DIR=offline/build-relative` failed during ZIP assembly (exit 15); regression also reproduces relative paths with spaces. Resolve the output directory once to an absolute path.
- On a slim JDK 21 runtime the Kotlin compilation succeeded but the original script failed at `jar` (exit 127); use the installed JDK jar launcher when available and the present `jdk.jartool` module otherwise. A full JDK remains recommended for normal Android Studio builds.
- A simulated failing JUnit process caused the stock script to overwrite the previous APK with a new unvalidated candidate. Use temporary staging, verify signing/alignment/ZIP, run JUnit, then move the new APK into place only on success. The earlier verified artifact and debug keystore are retained on failure; temporary build files are cleaned. This is an orchestration regression test, not a real APK with a failed Kotlin assertion.
- Fail early with specific diagnostics for missing SDK tools, libraries or an explicitly requested absent signing key. Validate `SIDE_BY_SIDE`; do not change the app ID, version, SQLite schema, Kotlin or Rust application logic.

## Standard build limitation

The repository already declares AGP 8.7.3, Kotlin 2.0.21, Google, Maven Central and Gradle Plugin Portal. The standard command `gradle --no-daemon --console=plain --max-workers=2 :app:assembleDebug :app:testDebugUnitTest` failed at plugin resolution. Retrying using a temporary Java trust store with the environment-provided CA also failed; Gradle's Java networking logged `Network is unreachable` connecting to the configured proxy, including Google and Maven Central. HTTPS downloads of official Gradle and SDK distributions through the sandbox's download tooling succeeded; this does not mean Java/Gradle dependency resolution is fixed. No TLS validation was disabled, no untrusted mirrors or version downgrades were introduced. The standard build and 11 Robolectric tests remain unverified in this sandbox. JDK 21 is installed but its ordinary `javac` launcher is absent, another reason to use a full JDK on developer machines.

## Reproduction

Using verified official Gradle 8.9, SDK 35 revision 2, build-tools 35.0.0, JDK 21:

```sh
# Set JAVA_HOME, GRADLE_HOME, ANDROID_HOME, and include the Gradle bin dir in PATH.
SIDE_BY_SIDE=1 BUILD_DIR='build/preview relative' gradle --offline --no-daemon --console=plain -p offline assembleAndTestDebug
python3 -m unittest discover -s tests -v
```

The `BUILD_DIR` above is relative to the Gradle Exec working directory (`offline`). A direct script invocation resolves it relative to the caller. Output: `offline/build/preview relative/Gorilla-GrowMeter-debug.apk`. For a safe in-place preview update, specify `DEBUG_KEYSTORE` pointing to the original preview key. A fresh local key cannot update a different signer. Never uninstall an existing app to work around a conflict without preserving data first.

## Tests

- Baseline 37 Python checks passed (SQLite, manifest, source wiring).
- Two build-orchestration regressions failed on the unmodified script; all five new build-workflow checks and all 37 existing checks passed after the fix (42 total).
- `bash -n offline/build-android.sh` and `git diff --check` pass.

## Open acceptance items

Actual phone/emulator install, lifecycle, RAW camera, microphone, ambient sensor, storage picker, measurement/calibration accuracy, Rust JNI, standard AGP/Robolectric and release signing are not claimed. Existing deprecated API warnings and launcher icon remain. No paid resources, release, production deployment, changes to main, or signing-material uploads.

## Fresh offline build result

`BUILD SUCCESSFUL in 55s` with the fixed script and relative output directory containing a space; 110 of 110 pure Kotlin/JUnit tests passed. Together with the 42 Python checks, 152 checks passed in this sandbox (including 5 mocked build-orchestration checks). All main Kotlin files compiled, DEX and resources were packaged, and the resulting preview debug APK independently verified with `apksigner verify --verbose --print-certs`, `zipalign -c 4`, `unzip -tq` and `aapt2 dump badging`. The APK is Kotlin-only; no Rust JNI or on-device runtime is validated.

- APK SHA-256: `457c627f6257a9b0e03b05ab7bc1a7d6112cd9fdc03084f79ee4d5582ac633cb`.
- APK ID: `tech.hcgt.growmeter.preview`; versionName `0.2.7-dev`, versionCode 10, minSDK 26, targetSDK 35.
- Verified v2 and v3 APK signatures. New sandbox certificate SHA-256 `cc17543721733a41431b6f226e0dfb643edefa7bf9e1d6b8791a5521511f3bd3`; prior preview certificate SHA-256 `30f8ca658f0d0c0ccf1a95f23bf4d78908bbb4ab5263c32586d1c3dc609bbada`. They differ. The existing public APK has not been replaced. Do not try this new-signer build as an update to the existing preview.
- The new APK and its signing key are not committed or published. The original app logic is unchanged; the fixes are to build tooling. Existing v0.2.7 APK, prior source checkpoints and private signing materials are preserved.

See `evidence/debug-build-2026-12-30/` for the successful offline/JUnit and Python logs, APK checks and the two standard-build resolution failures.
