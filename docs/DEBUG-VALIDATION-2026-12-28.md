# HCGT Gorilla GrowMeter v0.2.5-dev — targeted debugging and regression evidence
**Date:** 2026-12-28 Pacific · **Owner:** Roberto Marquez / HCGT
**Scope:** Existing Android app, free local sandbox; no redesign, paid service, store submission, device upload, or release deployment.

## Baseline and reproduction

Baseline Git checkpoint 56c8929401fea3ede1dbc9927130809b438c4a28, executable tag v0.2.4-dev. Rebuilt from unchanged production code with the installed Android SDK 35/JDK 21/Gradle 8.9 offline build. **71/71 JVM plus 29/29 SQLite tests passed**. Existing suite green did not prove absence of edge bugs.

Reviewed record merge, map query, numerical validation, diagnostics, camera code, APK packaging, and lifecycle source. Three reproducible defects were identified. Tests were added against the unchanged baseline before implementation. The initial SQLite regression test script had a quoting syntax error; that test error was corrected before the valid reproducing run. Both logs preserved (a test syntax error is not an app defect).

| Defect | Baseline evidence / root cause | Targeted fix | Regression |
| --- | --- | --- | --- |
| Historical canopy record can displace newer data | In a real SQLite database with the shipped schema, insert current P1 = 200 lx at time 200 then restore older P1 = 50 lx at time 100 with higher row id. RecordStore.gridPoints ordered by id DESC, so map reported 50 instead of 200. | Sort by measurement timestamp DESC then id DESC for deterministic same-time tie. Reload grid from stored records after saving so live view uses same selection. Preserve all rows and clear-id watermark. | Executed actual SQL WHERE/order extracted from RecordStore against real SQLite, expected P1=200 and P2=300 for same-time tie, all four rows remain. Failed on baseline then passed. Does not constitute Android UI instrumentation. |
| Restore numeric validation accepts nonportable values | JVM accepted hex-float text "0x1.0p0" and float-suffix "1.0f". RecordStore.restore queries SQLite with bound text to find duplicates, then inserts JVM-parsed numeric values. SQLite comparison with these two strings matches zero stored REAL=1 rows, while "1.0" and "1e0" match one. This can bypass idempotent merge for crafted backups. | Require portable decimal syntax (including decimal exponent) before checking finite numeric constraints. Existing app-written decimal backups and schema/format unchanged. Reject malformed number during whole-file validation before DB writes. | Two JVM tests failed at expected rejection on baseline and passed after fix. Decimal scientific notation roundtrip still passes. Local SQLite repro shows actual numeric affinity mismatch; not Android restore instrumentation. |
| Proportionality monotonic flag depends on tie ordering | For raw lux 1000 with references 20 and 30, then 2000→40 and 4000→80, sorting by raw lux preserves input order of tied observations: one order yielded monotonic true, reversed order false. This can conceal disagreement. | Equal raw lux with unequal independent PPFD is conservatively flagged as nonmonotonic/conflicting, regardless of capture order. Exact repeated pairs retain monotonic status. Preserve in-sample fit/residual calculation and sample guards. UI explanatory label clarified. | One JVM assertion failed at baseline and passes after fix, exact-repeat test passes. Synthetic values are not physical calibration. |

Code is confined to RecordStore.kt, RecordBackup.kt, SensorDiagnostics.kt, MainActivity.kt, tests, version config and documentation. No database schema, permission, Rust math, lamp presets, photoperiod or hardware/control changes. Strict decimal backup input is a deliberate interoperability decision; app-generated normal decimal and scientific notation stay valid. Equal raw reading/different reference is deliberately treated as a conflict, not as proof of sensor failure (instrument noise may explain it). Restored records remain saved; prior clear-id watermark is unchanged and an older newly imported row could fill a previously empty grid point. Time-ordering follows recorded timestamps; incorrect phone clocks can affect ordering.

## Actual verification (this turn)

- Baseline offline Gradle build: BUILD SUCCESSFUL in 53 seconds, 71 passing JVM tests. Baseline SQLite 29/29.
- Red focused JVM: compiled only new test classes against unchanged baseline compiled production/JUnit test classes. 21 tests, 3 expected assertion failures: rejectsHexadecimalFloatInPortableRecords, rejectsJavaFloatSuffixInPortableRecords, conflictingReferencesAtEqualRawReadingsCannotDependOnCaptureOrder. Red SQLite after test syntax correction: 30 tests, 1 expected assertion failure test_restoring_old_grid_record_does_not_replace_newer_measurement, map observed P1=50, expected 200.
- Corrected offline Gradle build: BUILD SUCCESSFUL in 54 seconds, **76/76 JVM tests passed** (five new tests including controls). Corrected SQLite: **30/30 passed** (one new regression). Total **106 tests passed this release**. No new Rust tests executed. The APK compiles Kotlin and includes no native Rust library.
- Exact commands (using existing installed toolchain paths):
  - `gradle --offline --no-daemon --console=plain -p offline assembleAndTestDebug` (environment JAVA_HOME, ANDROID_HOME, GRADLE_HOME, and existing DEBUG_KEYSTORE set; no private key contents recorded).
  - `python3 -m unittest discover -s tests -v`.
  - Focused red JUnit invocation: `java -cp "offline/build/red-tests:offline/build/tests:$CP" org.junit.runner.JUnitCore tech.hcgt.growmeter.RecordBackupTest tech.hcgt.growmeter.SensorDiagnosticsTest`, with CP containing existing Kotlin stdlib/JUnit/Hamcrest.
  - `apksigner verify --verbose --print-certs apk/HCGT-Gorilla-GrowMeter-v0.2.5-debug.apk`; `aapt2 dump badging`; `zipalign -c -v 4`; `unzip -t`; SHA-256; manifest/schema/Rust diff against v0.2.4-dev.
- APK package tech.hcgt.growmeter versionCode 8 versionName 0.2.5-dev, min API 26, target 35. SHA-256 bf50f2607076469bbed8594c06a6c03a46d686dbd0411a1cd4ce96ba10c3c40f. Same debug signer cert SHA-256 ab8d4a25aabbafc9216833cce6d2e2e6d8e656ad3227beb34a45ce32b3e0ca91, v2/v3 verified, alignment and archive integrity verified.
- Camera-only permission (optional camera hardware), no INTERNET or Bluetooth permission. No tracked key/credential filename found by limited filename check. This is not a full security audit or dependency CVE scan.
- Source/documentation confirmed with Context7 SQLite affinity references, actual local reproduce proof; read-only BrowserStack capability inventory, GitHub/GitLab lookup (zero connected named projects), Library persistence. See tool-availability.md. No cloud device session opened or external APK uploaded. No paid service used.
- Saved exact logs in evidence/v0.2.5. Prior release artifacts/notes and prior tests are kept in Git. Work performed on fix/debug-validation-v0.2.5 and verified before local integration.

## Outstanding issues / limits

- No ADB device attached; local emulator image/hardware acceleration unavailable. No Android instrumentation, real phone acceptance, actual lux/RAW camera, reference-meter accuracy, cosine response, or Photone comparison test. Do not infer accuracy or full device reliability from the 106 synthetic/JVM/SQLite tests.
- Prior warnings still appear (deprecated Android APIs, redundant safe calls/null check and ambiguous RAW camera callback return label). They are not new failures and weren't declared fixed; callback/lifecycle behavior requires real Android validation. Standard AGP and unavailable Robolectric dependencies still not tested.
- Rust compiler/NDK unavailable; no new Rust build or JNI verification. Current executable remains Kotlin.
- No production signing, app-store approval or seller account changes. $0.99 proposed, no payment implementation. Package remains debug build, not a commercial release.
- No external remote configured or found by connected GitHub/GitLab GrowMeter searches. No remote push; local full Git bundle intended for recovery. Secure signing-key backup is deliberately separate. Phone records are not accessible here.

## Owner phone acceptance checks
1. Use portable record backup before updating existing same-signer v0.2.4 debug APK to v0.2.5. Do not uninstall to upgrade unless records have been exported. Confirm records, tools and profile controls remain.
2. Save newer canopy reading, restore a backup containing an older reading for the same point, check that the newer timestamp remains on map while both are in history. Check a same-timestamp tie and profile/filter isolation.
3. Restore a legitimate previous backup and repeat it; verify matching records skipped and no records lost. Malformed number backups should fail validation before import. Do not edit your real data for testing; use synthetic copies.
4. Try repeatability/proportionality checks using real independent meter where available. Conflicting references at equal raw lux should display monotonic=false independent of ordering; residual report remains in-sample diagnostic, not device proof.
5. Check phone model/OS, sensor and RAW support, proper pause/background/permission behavior, approximate spectral factor calculator and export. Report actual observations, not guessed values.
