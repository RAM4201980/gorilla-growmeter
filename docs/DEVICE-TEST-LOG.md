# Device test record — first beta tester
Date: December 27, 2026
Build: version 0.1.0-dev, tech.hcgt.growmeter, debug-signed.
Tester: Roberto (owner).
Evidence: owner says app is working after installation instructions in chat.
Classification: self-reported initial smoke check; no device logs or screenshot supplied.

| Check | Status |
|---|---|
| Installed/opened app | Owner reports working |
| Device model, OS | Not reported |
| Actual lux response and accuracy | Not independently verified |
| Camera/RGB | Not reported |
| Profile/history | Not reported |
| Schedule/CSV export | Not reported |
| Rotate/pause/resume | Not reported |
| Native Rust | Not packaged |

Record future checks here with device, Android version, reference instrument, observed value, expected value, and pass/fail. Record problems before fixing them, and record the commit containing the remedy.

### v0.1.1-dev
No owner phone test of the new build has been reported yet. Use the acceptance checklist in COMPETITOR-REVIEW-UPDATE-2026-12-27.md. Do not confuse the owner-reported v0.1.0 smoke check with a successful update or v0.1.1 acceptance.

### v0.2.0-dev through v0.2.4-dev — December 28, 2026
No new owner/device model or physical-device test results were supplied for these updates. Automated sandbox tests and package checks are not phone acceptance. Current v0.2.4-dev: 71 JVM and 29 SQLite tests passed previously; physical sensor/camera/accuracy and complete on-device workflow remain pending. Follow on-phone acceptance in SPECTRUM-CONVERSION-2026-12-28.md and the master PROJECT-LAUNCH-CHECKPOINT-2026-12-28.md. The proposed device compatibility tiers are not live test results.

### v0.2.5-dev
ADB device list empty; no local Android device/emulator test. New debug APK compiled and 106 JVM/SQLite checks passed. Follow actual phone acceptance checklist in DEBUG-VALIDATION-2026-12-28.md.
