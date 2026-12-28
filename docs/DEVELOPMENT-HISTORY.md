# HCGT Gorilla GrowMeter — development record
**Checkpoint:** December 27, 2026 · v0.1.0-dev · private development

## Product and goals
Roberto requested an HCGT phone light meter for small indoor growing spaces (closets, tents), rooms, greenhouses and other horticultural spaces. The requested scope includes light intensity, visual color sampling, and light-cycle records. The project's contract is to report only observed values and always distinguish planned schedules from actual observations. A phone sensor is not a calibrated spectrometer. Wi-Fi, paid subscriptions, accounts and cloud storage must not be needed for the basic application.

## Timeline and reasoning

| Stage | What was done | Why / how |
| --- | --- | --- |
| Prototype | Native Android Kotlin Activity and SQLite records; Rust math core source with optional JNI loading | Android exposes the ambient light sensor directly; local storage keeps records available offline; Rust math is optional until Android ABI support is verified. |
| Prototype verification | Rust Playground initially reported two unsafe export-attribute errors. Fixed attributes, pinned Rust >=1.82, then 14 tests passed. Kotlin Playground 20 checks passed, SQLite 17 tests passed. | Tested computational logic separately while Android SDK was unavailable. These logs are historical, not device results. |
| SDK setup | Installed Gradle 8.9, Android command-line tools 12.0, platform API 35 revision 2, build-tools 35.0.0, platform-tools 37.0.3, Adoptium JDK 21.0.13.1+2 into a local sandbox. | SDK Manager could not retrieve source manifests. Downloaded official archives via the working download path, checked archive integrity and matched the official manifest checksums for Android platform, build-tools and platform-tools. JDK checksum matched Adoptium metadata. See toolchain inventory and original logs. |
| Standard build attempt | Gradle could start but AGP 8.7.3 could not resolve; a temporary local cache using curl and official Maven paths was attempted, also failed. | Keep existing standard project settings intact for future builds with Maven access. Do not describe fallback as an AGP build. |
| Compile and debug | Kotlin compiler identified two unsupported literal-prefix/suffix errors in MainActivity.kt; added whitespace before else. | Real compiler errors reproduced; smallest source fix, no UI redesign. |
| Offline Gradle build | Added standalone offline Gradle Exec task. It compiles Kotlin 1.9.23 from installed Gradle, packages resources with AAPT2, converts bytecode to DEX with D8, zipaligns and debug-signs with apksigner; validates package and runs six JUnit tests. | Avoid unavailable external plugin downloads while still using Gradle and official Android SDK build tools. |
| Artifact verification | APK signed (v2/v3), ZIP integrity and alignment verified, manifest metadata and DEX classes checked. Kotlin JUnit 6/6 and SQLite 17/17 passed in the Android-build sandbox. | Confirm package integrity and tested logic, not sensor accuracy. |
| Owner device confirmation | Roberto reported in chat: “its working we all know your smart dude lolololo”. | Evidence of owner-reported successful use on a real phone, not an independently observed lab test. No screenshot, model, Android version, readings or accuracy results supplied. |
| Git checkpoint | Imported the original source archive, then imported the corrected APK/build snapshot, then recorded this development history and verification. | Reconstruct transparent, reviewable Git history from actual retained snapshots. Commit times are current checkpoint times, not invented earlier commit times. |

## Architectural decisions
- No INTERNET permission; application backups disabled; SQLite on-device.
- Phone's ambient light sensor used when present; absence/invalid samples must not produce fabricated readings.
- Optional user calibration against an independent meter. Session statistics are per delivered event (not time-weighted).
- Profile-specific records for different spaces. Nine-point map is in memory; individual observations are persisted.
- Camera thumbnail RGB is only a visual sample. Do not convert it into a claim of true spectral composition, automatic Kelvin or PPFD. Independent Kelvin entries are user-provided values.
- Planned on/off schedule handles midnight; it is not an automatic detector of elapsed photoperiod. Manual observations are separate.
- CSV export through Android document picker. No background light monitoring, alarms, network service, or AI required.
- Kotlin fallback is the only math implementation packaged in this APK; Rust source is preserved, native Android binaries are not included.
- Debug development build only, no public release, no paid tools, no production changes. This turn uses a local Git bundle rather than public upload.

## Reproduction
Use free official Android SDK and JDK downloads plus Gradle 8.9. Install SDK platform Android 35, build-tools 35.0.0, and optional platform-tools. Set the environment variables to actual local installations and use a Linux shell:
```bash
export JAVA_HOME=/path/to/jdk21
export ANDROID_HOME=/path/to/android-sdk
export GRADLE_HOME=/path/to/gradle-8.9
"$GRADLE_HOME/bin/gradle" --offline --no-daemon --console=plain -p offline assembleAndTestDebug
python3 -m unittest discover -s tests -v
"$ANDROID_HOME/build-tools/35.0.0/apksigner" verify --verbose apk/HCGT-Gorilla-GrowMeter-debug.apk
"$ANDROID_HOME/build-tools/35.0.0/zipalign" -c 4 apk/HCGT-Gorilla-GrowMeter-debug.apk
```
The new build goes in offline/build/; the original APK is kept in apk/. Actual offline build command, output and initial dependency failures are in evidence/android-build/. Standard Android Studio build is still intended for Windows/Mac/Linux once Maven access is available; it has not been confirmed. See ANDROID-BUILD-REPORT.md and README.md for additional instructions.

## What is not verified
- Independent device installation/launch observation; user reported success only.
- Lux reference accuracy, sensor range/saturation, camera/RGB, Android lifecycle and UI, profile switching, export/storage picker, background behavior.
- Five Robolectric Activity tests are included but were not run; dependencies could not resolve.
- Standard Android Gradle Plugin build; Kotlin plugin build version 2.0.21 vs fallback compiler 1.9.23.
- Native Rust Android NDK/JNI integration and APK architecture packaging.
- Commercial release signing, accessibility, Play distribution, device coverage or product-market fit.

## Signing and recovery
The exact distributed APK, SHA-256 and public certificate fingerprints are tracked. A locally generated debug signing keystore exists in the build sandbox but is deliberately excluded from Git and this backup: private signing keys must not be committed. Before replacing the installed APK, arrange a private signing-key backup or migration with the owner; an APK built with another key cannot normally update the existing installation. Do not uninstall until records are exported if their preservation matters. No credentials or SDK binary archives are tracked. The ABI/native Rust integration is separate from this app's debug signing.

## Next controlled milestone
Record phone model and Android version, test live lux response, compare several measured light levels against a reference meter, test missing/saturated sensor handling, profile/history isolation, manual schedule and CSV export; then verify standard build and Rust native path, improve UI and verify accessibility. Do not claim accuracy or production readiness without measured results.

## Evidence provenance
- Original source checkpoint: HCGT-Gorilla-GrowMeter-Android-Prototype.zip (previous Library save, unchanged).
- Android compiled checkpoint: HCGT-Gorilla-GrowMeter-Android-Build-and-Evidence.zip (previous Library save, unchanged).
- Exact distributed file: apk/HCGT-Gorilla-GrowMeter-debug.apk.
- Date and owner-reported confirmation from conversation; no personal measurements included.
- No remote GitHub/GitLab repository named GrowMeter was returned by connected searches at checkpoint time. Local Git was initialized and has no external remote; no remote push/publish claimed.

## December 27, 2026 — review-driven v0.1.1-dev
Owner requested reviewing the negative competitor reviews and applying improvements at no cost. See COMPETITOR-REVIEW-UPDATE-2026-12-27.md for scope, public source links, complaint-to-change matrix, architecture/testing decisions and device acceptance. Preserved the original milestone and created a dedicated feature branch.

## December 28, 2026 — consolidated checkpoint through v0.2.4-dev

See PROJECT-LAUNCH-CHECKPOINT-2026-12-28.md for the complete release timeline, actual test totals, latest APK fingerprint, device capability proposal, $0.99 pricing discussion, free marketplace research (Samsung Galaxy Store recommended, approval not guaranteed), remaining gaps and recovery instructions. All version-specific reports and evidence remain intact. This checkpoint is documentation only: the latest APK is unchanged and no publishing/payment action has been taken.

## December 28, 2026 — v0.2.5-dev debugging

See DEBUG-VALIDATION-2026-12-28.md. Baseline 100 JVM/SQLite tests passed; three real edge defects reproduced with four assertions failing; corrected build 76 JVM and 30 SQLite tests passed. APK versionCode 8 and same debug signer verified. No physical phone test, Rust JNI or public distribution.
