# Gorilla GrowMeter 0.2.7-dev • HCGT
Android test build 10 • tech.hcgt.growmeter.preview • December 28, 2026

## Install and try it
Export a portable record backup first. The preview is designed to update 0.2.6 Test and coexist with the older original app. Keep earlier installations and records. If Android reports a signature conflict, stop and compare the installed package and certificate before proceeding. No private key is distributed.

Find **Field tools** under Live illuminance. The bubble is visible immediately. Tap **Light leaks · Noise · Power cost** to reveal the other tools. No old-phone monitoring station, background service, network permission, Bluetooth or fixture control was added.

### Level
The bubble uses gravity when available and falls back to the accelerometer. It checks the angle between the face-up screen normal and gravity-based vertical. Hold still. The 3° target and 8.5–11.2 m/s² motion filter are beta choices. Motion can fool the indicator. Leveling is guidance only and does not correct lux. Check face up, tilt, face down and screen rotation on a phone.

### Light leaks
Release Hold and resume live lux. Enter a positive raw lux threshold below the sensor range. Start the check during the dark interval you want to examine. The default 1 lx is an editable example. The current sample counts immediately if bright. Subsequent sensor events count as a new episode only after dropping below 90% of the threshold and crossing it again. This reduces duplicate counts from small fluctuations. The report retains first detection time, episode count, peak and invalid events. A range-limited peak is a lower bound. Readings use the phone's raw ambient lux, independent of its saved adjustment. Display reflections, sensor resolution and infrequent events can cause misleading results. Zero detections cannot rule out a leak.
Keep the app open and screen awake during the check. Closing the tools, pausing the meter or leaving the app stops the session. Save the stopped report before switching profiles or rotating. Test a repeatable light change manually and check the first timestamp and peak.

### Equipment noise
Grant optional microphone permission, then tap again to take a sample. Set a numeric baseline under normal conditions. Compare at the same distance, orientation and microphone route. A new baseline replaces the prior value for that device/sensor and space profile. The 3-second target uses mono PCM at 44.1 kHz. The app computes RMS relative to digital full scale (dBFS) and the signed difference. Silent, incomplete or clipped samples produce no new reading. Processing uses memory, with no audio files or upload. Baselines persist in local preferences. Only explicitly saved result notes travel with backups. Cancel, hide the tools or leave the app to interrupt sampling.
Automatic gain and nearby sounds affect results. This is a relative indicator, unsuitable for acoustic safety or fault diagnosis. Test permission denial, cancellation, a busy mic and repeated measurements with the same equipment.

### Electricity
Enter combined actual watts, decimal hours per day (0–24), and USD/kWh. Use a decimal point or decimal comma without thousands separators. kWh/day = W × hours / 1000. Multiply by flat rate and by 30 or 365 for projected periods. Example inputs 500 W, 12 hours and USD 0.25/kWh give 6 kWh/day, USD 1.50/day, USD 45 per 30 days and USD 547.50/year. No local tariffs, fixed charges, time-of-use or automatic power measurement. Editing a field clears the previous estimate.
Save reports as notes in the selected space and use the existing CSV export. Test export and recovery with synthetic records before relying on it.

## Sandbox and debugging
The original v0.2.6 local tree c03b3839019df4123997539843714e572b32aeec matches the private GitHub import 6637a6e. Baseline passed 92 JVM and 33 Python checks. The first v0.2.7 build passed 109 JVM checks. Review found stale cost output after text edits, saturation reported as an exact peak, and the possibility of sampling while the tools panel was collapsed. Changes clear stale results, label clipping as a lower bound and stop tool sessions on collapse. An additional JVM regression checks saturation. No failed JVM assertion is claimed for these review findings.

Run from project root with JAVA_HOME, ANDROID_HOME, GRADLE_HOME and PATH set as described in the v0.2.6 guide. Uses JDK 21, Gradle 8.9 and SDK 35/build-tools 35.0.0 with the existing sandbox jar launcher. No signing material is tracked. Rebuilding without the matching preview key creates a different signer.

    SIDE_BY_SIDE=1 gradle --offline --no-daemon --console=plain -p offline assembleAndTestDebug
    python3 -m unittest discover -s tests -v
    apksigner verify --verbose --print-certs apk/GrowMeter-v0.2.7-Test.apk
    zipalign -c 4 apk/GrowMeter-v0.2.7-Test.apk
    unzip -tq apk/GrowMeter-v0.2.7-Test.apk

See evidence/v0.2.7 for logs. This offline build uses Kotlin. The Rust engine is unchanged and is not linked. No physical phone, emulator, hardware acceptance, sensor calibration, microphone fidelity or live install verified. Android API deprecation warnings remain. No paid cloud device sessions, production deployment, store submission or changes to the SQLite schema.

## Final results
110 JVM tests plus 37 Python tests (SQLite, manifest and source checks) passed, 147 total. Preview package tech.hcgt.growmeter.preview, versionCode 10. The v2/v3 signature, alignment, archive integrity and same preview signing certificate as v0.2.6 were verified. Phone installation is still pending.

    26cb45e0a4e35e00246b9f63977155b6c629569ce4ad90876edd90103d3f8021  apk/GrowMeter-v0.2.7-Test.apk
