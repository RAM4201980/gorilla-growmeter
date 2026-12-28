# HCGT Gorilla GrowMeter — master development and commercial-launch checkpoint

**Date:** December 28, 2026 (Pacific time)
**Owner:** Roberto Marquez / Humboldt County Gorilla Tech
**Latest executable:** v0.2.4-dev (versionCode 7, package tech.hcgt.growmeter)
**Source/APK release commit:** 99f3cb39524a262f467f351dbaae64fc9f3f46ee (tag v0.2.4-dev)
**Status:** private debug beta; no public store submission, no commercial release, no new spending.

## Owner direction and product intent

- Build an inexpensive, useful Android horticultural light meter for small growers: closets, tents, rooms, greenhouses and other grow spaces.
- Measure actual lux when supported; enable color-related observations, photoperiod tracking, light distribution mapping, reference-calibrated estimation and light-specific conversion. Red/blue spectral claims require actual reference data; RGB is not a spectrometer.
- Provide adjustable controls for planned light intensity and channels and light/dark timing. User requested real control plus local adjustment, then removed Bluetooth. Current local simulator only; no confirmed Wi-Fi fixture protocol or physical actuation. Avoid unsafe or fictitious hardware commands.
- Preserve all code, development decisions, prior APKs, reproducible evidence, and data compatibility. Keep free, sandboxed, offline-first. Do not spend money, publish, deploy, or claim a test result without evidence. Use applicable free tools. No Bluetooth, no INTERNET permission.
- Keep Rust source for deterministic numerical logic. Android shell is Kotlin. Do not claim Rust native linkage until an NDK/compiler build and Android runtime verify it.
- Measurements must remain honest: separate lux, approximate lamp-factor PPFD, paired-reference estimates, independently entered PPFD, RAW research observations, relative maps, planned photoperiod, and projected DLI. A phone's raw camera RGB or ALS cannot determine spectrum uniquely; no universal CF.
- Recent direction (after v0.2.4): assess newer phones by actual sensor support, then consider a one-time $0.99 selling price and a marketplace with zero upfront registration fees. These are development/business proposals, not a confirmed retail listing or approved payment integration.

## Complete release history (reported sandbox tests are not physical-device accuracy tests)

| Release | What changed | JVM | SQLite | Other actual evidence |
| --- | --- | ---: | ---: | --- |
| v0.1.0-dev | Android meter, profiles, SQLite, map, schedules, RGB sample; free SDK setup and offline signed build | 6 | 17 | Owner reported app working; isolated early Rust core 14 tests and Kotlin browser checks, historical, not Android JNI or instrument calibration |
| v0.1.1-dev | Review-driven usability, calibration guidance, safeguards, backups, storage improvements | 27 | 22 | See review-update final-build and sqlite reports |
| v0.2.0-dev | Plant-light references, adjustable photoperiod, projected DLI | 38 | 25 | See v0.2.0 build and schema tests |
| v0.2.1-dev | Saved adjustable fixture control plans and simulator, custom timing, no Bluetooth | 44 | 26 | See v0.2.1 evidence |
| v0.2.2-dev | Canopy guide, relative 9-point uniformity, optional paired PPFD and editable targets | 51 | 27 | See v0.2.2 evidence |
| v0.2.3-dev | ALS quality checks, Camera2 RAW/manual lab, numeric research observations; isolated Rust calibration math | 62 | 28 | Eight isolated Rust Playground tests passed, with prior explicit permission; no actual camera/sensor tests |
| v0.2.4-dev | Twelve source-specific CF examples plus custom factor, live/manual lux estimates with provenance, saved notes | 71 | 29 | 100 executed tests in this release; updated Rust multiplier/test added but not compiled or linked. No new remote submission. |

Counts refer to final successful test runs per release, not cumulative unique test counts. See committed evidence directories and logs. Latest offline build succeeded in 54 seconds; SDK 35, JDK 21, Gradle 8.9, bundled Kotlin 1.9.23. Standard AGP dependency resolution remains unverified; offline task uses installed SDK directly. Current APK is debug-signed and not a production/store-ready artifact. Manifest allows optional camera permission, no network; Android API 26 minimum and target 35. All earlier APKs and their release notes are preserved under Git.

## Latest APK integrity and data compatibility

- SHA-256: a09edf7b60e0ab454293ea9d8d74b6677046c3f2f06b9d144c5719dceb54fb11
- Debug signing certificate SHA-256: ab8d4a25aabbafc9216833cce6d2e2e6d8e656ad3227beb34a45ce32b3e0ca91
- v2/v3 signing and zip alignment verified; prior debug signer reused. Existing database schema/portable backup format unchanged. Records are on-device. Export/backup before reinstalling; private keys are not included in Git or archive.
- User's phone is not connected to this sandbox. No copy of phone measurements or personal records was made. Earlier owner statement confirms only initial beta use, not all current functionality. No physical-phone or emulator validation of v0.2.4 was observed.
- Current app uses Kotlin. Rust code, source and tests retained; new Rust multiplier test not run in latest release, no native Android library. The earlier isolated Rust results are preserved and not added to the 100 latest tests.

## Proposed device compatibility capability tiers (not yet a unified UI)

| Capability | Planned mode | Why |
| --- | --- | --- |
| RAW capture and manual sensor controls supported | Advanced research | Access to less-processed values, repeatable settings; still needs diffuser characterization, real calibration and validation. Existing RAW lab probes capabilities but does not provide calibrated RAW PPFD. |
| Ambient light sensor present | Standard | Live lux, optional adjustment and estimates; check reported limit, unstable samples, sensor mismatch. |
| No suitable light sensor/camera | Basic | Manual lux input and calculator, notes, planning. |

Newer phones may expose better hardware, but age is not proof of accuracy. An older calibrated flagship may be more reliable than a new budget phone. Test supported capabilities and real measurements, not brand reputation. Proposed UI is not yet implemented. No claim of cross-phone consistency or superiority to Photone.

## Business/pricing research — discussion record, not a launch authorization

Candidate one-time price: $0.99. Proposed approach: no ads or subscription, useful free baseline (lux, transparent approximate PPFD conversion, light-source selection, device compatibility) and optional premium features such as advanced calibrated profiles, more spaces/maps/history/export. No paid feature gate or billing exists in the APK; final free/premium allocation and price require owner confirmation. Do not paywall truthful error labels or sensor limitations. Confirm pricing availability in store dashboard before listing. The goal is income without upfront cost.

| Distribution | Publicly documented publishing cost | Monetization | Consideration |
| --- | --- | --- | --- |
| Samsung Galaxy Store | No signup or annual publishing fee | Paid apps / supported in-app items; standard developer share 80% of net proceeds | Proposed first store. Samsung account, commercial seller approval, identity/business verification, payout setup, app review and device compatibility required. Only Galaxy audience. |
| itch.io | Free account/project uploading | Paid or pay-what-you-want downloadable projects | Not a mainstream Android app store; verify appropriate project category/terms and payment fees before relying on it. Buyers install APK manually. |
| Google Play | US$25 one-time developer registration | Paid app / IAP via applicable rules | Defer because owner has no upfront capital; new developer verification/testing requirements apply. |
| Aptoide Connect | US$69/year for manually submitted Android app review under documented subscription policy | Free apps, optional approved IAP; paid app downloads not supported | Not free for this app's new manual submission. Free automatic distribution for eligible existing free Google Play apps is not applicable here. |

Sources consulted in prior conversation:
- Samsung fee/revenue share: https://developer.samsung.com/galaxy-store/faq.html
- Samsung registration/verification: https://developer.samsung.com/galaxy-store/prepare.html
- Seller portal: https://seller.samsungapps.com/
- Google Play registration: https://support.google.com/googleplay/android-developer/answer/6112435
- Aptoide FAQs and subscription: https://docs.connect.aptoide.com/docs/app-submission-faqs and https://docs.connect.aptoide.com/docs/subscription
- itch.io FAQ/pricing: https://itch.io/docs/creators/faq and https://itch.io/docs/creators/pricing

At $0.99 retail, a simplified calculation using 80% of the full price would be $0.792 per sale (100 ≈ $79.20; 1,000 ≈ $792; 10,000 ≈ $7,920). These are hypothetical, not earned revenue; Samsung's share is based on net proceeds, so actual payouts may be lower owing to taxes, refunds and other adjustments. No price tier or payout confirmed. Check exact current content, app and payment policies (including the app's cannabis-specific marketing and regional rules), accepted package/signing requirements, eligibility and listing instructions before submission. Describe actual functionality truthfully; do not disguise features or bypass rules. No marketplace account application, app submission, listing, product creation, payment, or purchase was made.

## Release gates / next actions in order

1. Owner backs up on-phone records using portable record backup and reports exact phone model / Android version. Install existing same-signer beta update and test live lux acceptance, current calculator, profile switching, record/export, schedule and map. Probe optional Camera2 RAW/manual support. Report unsupported devices accurately. Confirm permissions, app pause/background, denial, sensor saturation/zero and range-limit paths on hardware.
2. Add a unified compatibility/quality check for advanced, standard or basic mode; preserve existing functioning features. Continue free offline sandbox builds, test with real hardware, and retain logs/commit/tag/archive after each change.
3. Quantify real reference-meter agreement, repeated points, different light fixtures and diffuser/exposure configurations. Gather legitimate measured SPD/phone data before claiming direct spectrum or calibrated RAW PPFD; do not claim superiority to competing apps. An independent quantum/PAR and lux reference may need to be borrowed. The existing lamp-factor converter is an estimate only.
4. Prepare production signing and keep owner-managed signing key securely backed up separately. Never put private key, passwords, personal measurements or credentials in Git or public archives. Production-signed app may not upgrade the debug-signed version; export records before changing keys. Confirm current store target Android/package format, developer eligibility, content rules and commercial seller verification. Prepare truthful listing, screenshots, privacy policy, support contact, permissions disclosures and store review tests. No spending or publication without owner approval.
5. Discuss final pricing and entitlements. Monetization can be a paid store download or free base with one-time upgrade if marketplace supports the desired option. Keep everything offline where possible and avoid subscription costs. Confirm real payout conditions and tax/account requirements. Do not create a store or payment product until owner approves.
6. Release only a verified production artifact after approval. Preserve source, evidence, exact artifact, checksums and rollback/recovery instructions. Initial testing evidence is not equivalent to market readiness.

## Recovery and project file index

Current Git project is local, with no configured remote. Complete history is stored in its verified Git bundle; earlier tags/releases and APKs are included. This checkpoint updates **documentation only**; app version, executable and tests remain v0.2.4-dev (no new compile/test claimed in checkpoint turn). The private debug signing key is excluded intentionally and requires separately authorized secure backup. Source-only recovery can build a newly signed APK but cannot reproduce the original signer without the key.

- README.md, ANDROID-BUILD-REPORT.md, docs/DEVELOPMENT-HISTORY.md and docs/DEVICE-TEST-LOG.md
- docs/COMPETITOR-REVIEW-UPDATE-2026-12-27.md
- docs/PLANT-LIGHTING-UPDATE-2026-12-27.md
- docs/ADJUSTABLE-CONTROLS-2026-12-28.md
- docs/CANOPY-MEASUREMENT-2026-12-28.md
- docs/RAW-SENSOR-VALIDATION-2026-12-28.md
- docs/SPECTRUM-CONVERSION-2026-12-28.md
- evidence/ — initial Android build, Rust/Kotlin test evidence, release-by-release APK and JVM/SQLite logs.
- apk/ — exact debug APKs from v0.1.0 through v0.2.4.
- app/, engine/, offline/, tests/ — complete Android source, Rust source, offline build task and tests.

Restore with `git clone -b main HCGT-GrowMeter.bundle HCGT-GrowMeter` after extracting backup, then `git -C HCGT-GrowMeter fsck --full`. To get exact executable release source use tag v0.2.4-dev. For toolchain/build directions and exact commands, consult development and current release reports. Use a fresh checkout to avoid damaging existing work.

**Checkpoint policy:** retain previous versions and evidence; new changes get a dated note with user request, why/how, exact test evidence, unpaid/paid status, known gaps, commit, tag and backup. Never turn planned work into asserted completed work. No store account, cloud service or remote repository changed during this record-saving task.
