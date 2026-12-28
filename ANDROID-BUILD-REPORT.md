# HCGT Gorilla GrowMeter v0.1.0-dev — Android build checkpoint
Date: 2026-12-27

## Result
Signed, aligned Android debug APK produced using Gradle 8.9's offline Exec task, official SDK 35 platform, Android Build Tools 35.0.0, JDK 21 and Gradle-bundled Kotlin 1.9.23. Default AGP 8.7.3 / Kotlin plugin 2.0.21 build remains unverified; Maven plugin resolution failed in this sandbox. The separate offline Gradle task compiles all main Kotlin source, resources, manifest and DEX and signs a debuggable APK; it does not depend on external Gradle plugins. The APK is Kotlin fallback only (no Android Rust JNI binary); prior Rust source checks are not Android ABI verification.

## Fixes
- MainActivity.kt lines 268 and 275: separated Kotlin string literals from else keyword; compiler originally returned unsupported literal prefixes/suffixes.
- Added six JUnit pure Kotlin tests and five planned Robolectric activity tests. Only six JUnit tests executed; Robolectric dependencies unavailable.
- Explicit Android build tools version and AndroidX setting for the standard Android build.
- Added reproducible fallback task in offline/ with build-android.sh.
- Original project archive preserved. No external repository publishing, deployment, metered testing, or payments initiated.

## Evidence and limits
- Offline Gradle build: BUILD SUCCESSFUL; six JUnit tests passed.
- SQLite schema against Python sqlite3: 17 tests passed.
- APK ZIP integrity, Android v2/v3 signature, alignment, metadata, permissions and DEX checks: see evidence/android-build/apk-validation.log.
- APK version 0.1.0-dev, package tech.hcgt.growmeter, min SDK 26 (Android 8.0), target SDK 35.
- APK is debug-signed with a locally generated development key, intentionally not included. A new debug key on another machine cannot update an existing APK signed with this key; uninstall first only after exporting any data to preserve it.
- Prior evidence (Rust Playground 14 tests and Kotlin Playground 20 checks) is historical and not a fresh test of this APK.
- No device or hardware-accelerated emulator was available. Installation, Activity launch, Android lifecycle, actual sensor/camera, storage picker, UI and real meter accuracy are unverified. No claim of spectrometer or automatic Kelvin accuracy.
- Kotlin compiler warnings about deprecated Android window inset getters remain; no compilation errors after fixes. This is not a release APK and does not have a custom launcher icon.

## Rebuild locally on Linux, using free tools
Install SDK platform android-35, build-tools 35.0.0 and platform-tools using official Android SDK, JDK 21 and Gradle 8.9 from official sites. Set ANDROID_HOME, JAVA_HOME, GRADLE_HOME to their installation locations. From this project's root:
```sh
"$GRADLE_HOME/bin/gradle" --offline --no-daemon -p offline assembleAndTestDebug
python3 -m unittest discover -s tests -v
```
APK: offline/build/Gorilla-GrowMeter-debug.apk.
Normal Android Studio build still uses original settings.gradle.kts and app/build.gradle.kts; with official Maven access use Gradle 8.9 :app:assembleDebug :app:testDebugUnitTest. Not tested here. Test Activity via Android Studio or an Android device, then verify sensor accuracy against a reference meter.
