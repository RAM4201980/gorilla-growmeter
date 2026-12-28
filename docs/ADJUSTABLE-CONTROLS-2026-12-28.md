# HCGT Gorilla GrowMeter v0.2.1-dev — Adjustable lighting controls
**2026-12-28 · Humboldt County Gorilla Tech · Free sandbox**

## User direction
Allow all lighting controls to be adjustable; user confirmed interest in both setting plans and controlling a physical device, then said to remove the "bloth" option. Interpreted as removing Bluetooth from scope. No actual fixture/controller model or verified protocol was supplied. We did not invent one, add network permissions, connect to hardware, or spend money.

## Changes and rationale
- Planned ON/OFF remain editable in 24-hour HH:mm fields, now also with native time pickers. A duration slider (1 minute to 23 hours 59 minutes) updates the draft OFF time from a valid start, with wrap at midnight. The draft is separate from the saved planned countdown until saved. The editable 12h/12h quick preset remains.
- Independent optional 0–100% sliders for master dimmer, red, blue, white, green, and far-red channels. Unset is different from 0%; use only channels physically supported by the user's fixture. These are intended controller percentages, never spectral photon percentages or measured output.
- Per-profile/space vegetative, flowering and custom fixture plans can be saved and loaded. A versioned validated note reuses existing SQLite/backup format. Changes to preset or workspace restore the latest saved values and discard unsaved edits; displayed status identifies saved values. User must explicitly save to retain changes.
- Explicit simulator applies valid draft settings and reports accepted command or rejection, with no physical actuation. It can reset; invalid/empty commands do not replace simulator state. A controller interface separates settings from future device-specific drivers, but there is no real Wi-Fi driver. This is not a fixture pairing or control feature yet.
- No Bluetooth pairing, permissions or control; no Internet permission. A possible future Wi-Fi integration must be specifically implemented against the verified device's documented protocol, including supported channels and command acknowledgements, before claiming real control.
- The spectrum guide, manual external photon reference inputs, projected DLI, lux meter, camera RGB, profile history, calibration, backups and export remain. New PPFD must be entered if fixture settings change; no calculation converts dimmer settings into optical values.

## Validation
- Offline Android SDK 35/JDK 21/Gradle 8.9/Kotlin 1.9.23: versionCode 4, versionName 0.2.1-dev (same app ID, min SDK 26).
- JVM tests: 44/44 passed (38 previous, 6 new). Build succeeded in 43 seconds; see evidence/v0.2.1/final-build.log.
- SQLite: 26/26 passed, including added stage/profile/space scope check. Unchanged schema and record backup format.
- One new Robolectric test for preset backup/restore is authored, but not run due unavailable dependencies; remaining Android UI runtime and sensor test still pending physical phone.
- APK certificate, archive, permissions and schema verification in evidence/v0.2.1/apk-verification.log. No actual light fixture, Android emulator or physical device was connected. No paid service used.

## Phone acceptance
1. Back up records; install the new same-signer APK over the older version. Keep prior app data.
2. Open Cannabis photoperiod, choose ON/OFF times then move duration slider. Check the draft wraps correctly and save; displayed planned countdown must update only after saving.
3. Open Adjust fixture settings. Pick Vegetative, enable a channel, move its slider, save. Switch to Flowering and confirm it is independent. Return to Vegetative and verify saved values; switch grow profiles and verify isolation. Unset a supported channel and save; verify unset differs from 0.
4. Tap Apply to simulator, observe explicit simulated acknowledgement; reset. No actual device or network is contacted.
5. Reopen app and restore/export records if desired; verify existing meter, history, references and plans still work. Report actual phone UI issues.
6. For a live Wi-Fi integration later, supply fixture/controller manufacturer, model, documented API and access to test hardware. Validate capability detection, authentication, conservative failure handling and acknowledgement; never claim fixture state from draft values.

## Decisions not explicitly specified
Named independent stage presets and six optional channels were chosen to accommodate variable fixture designs. Schedule supports distinct on/off times only; continuous 24h/0h modes are not implemented. Simulator is local and transient; saved settings persist. No real actuation and no measured optical output claim. The Kotlin implementation does not bundle the previous experimental Rust JNI library.
