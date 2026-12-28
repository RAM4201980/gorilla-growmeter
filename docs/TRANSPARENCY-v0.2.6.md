# Gorilla GrowMeter 0.2.6-dev • HCGT
Private Android beta, versionCode 9. Based on v0.2.5-dev at fe501caac1c9595a0bbe9f4e4df607b595756b07.

## Phone walkthrough
Keep the original GrowMeter installed. Back up its records through its portable backup button. Open the separate “GrowMeter 0.2.6 Test” build. Its application ID is tech.hcgt.growmeter.preview. The original debug signing key was unavailable. The preview has its own storage and a new sandbox debug signature. To try historical data, restore a copy of your backup into the preview. Device calibration preferences stay local. Do not rely on retaining the sandbox signing key after this session.

1. Tap **Why this reading? · Diagnostics** for source and limitations. The meter shows raw ambient lux, active adjustment and sensor range. PPFD and RAW research remain separate from the lux confidence label.
2. Hold a stable sample and enter independent reference lux in Diagnostics. Green applies only to the held sample within 5% of the user-entered value. This beta threshold is a design choice. It cannot establish independent measurement quality, general accuracy, or PAR calibration. Amber indicates an estimate. Red flags disagreement, instability, near-limit values, clipping, zero or invalid input. Gray indicates unsupported, inactive or waiting. Releasing or pausing clears the check.
3. **Check phone compatibility** lists available light sensors, range, resolution and reported Camera2 RAW/manual capabilities. Hardware operation still needs confirmation.
4. Use **Your space** to switch profiles. Give separate lighting conditions distinct names. Calibrate with an independent lux meter under **Optional reference calibration**. Factor, date and reference lux are stored per device/sensor and named space. A same-package upgrade assigns the prior shared adjustment only to the initially active profile with date unknown. Other profiles start at 1.0. Calibration settings do not travel with record backups.
5. Capture nine points and save a named snapshot. Saving clears the active grid and retains history. Repeat for the second light at the same positions. Select A and B from up to 100 recent snapshots in this profile. Compare mean, minimum, uniformity and changes at each point. Different factors block comparison. Verify phone, orientation and geometry yourself, especially after importing data. Lux differences across spectra may misrepresent plant light.
6. LOW marks cells below 80% of the current map mean, a relative display rule chosen for this beta. Partial maps can change as points are filled. No crop health inference. Unstable and near-limit samples are blocked from new grid captures.
7. Save at least two lux readings. The history section shows up to 12 recent saved values for this profile, space, sensor name and factor, in time order, with first-to-last changes. Save trend and comparison reports as notes, then export the profile CSV. Snapshot notes use Map6 with a label, adjustment and nine values. The existing schema and backup format are unchanged.

## Debugging and reproduction
Run from project root with JDK 21, Gradle 8.9, SDK 35 and build tools 35.0.0 installed. Set JAVA_HOME, ANDROID_HOME, GRADLE_HOME and PATH. The sandbox JRE included jdk.jartool but lacked a jar launcher, so an external wrapper invoked java -m jdk.jartool/sun.tools.jar.Main with its original arguments. No SDK or key in Git.

    SIDE_BY_SIDE=1 gradle --offline --no-daemon --console=plain -p offline assembleAndTestDebug
    python3 -m unittest discover -s tests -v

The optional SIDE_BY_SIDE flag changes the generated manifest only. Default build retains the original application ID and requires the original signer for an in-place update. Offline Gradle uses the SDK directly. Standard Android Gradle Plugin resolution was not tested.

See evidence/v0.2.6 for the pre-edit build and SQLite run, first failing JVM run, corrected preview, final run and APK checks. Initial Comparison tests reproduced two failures from user labels and percentage strings being interpreted as formatting directives. Fixed with constant format strings and separate arguments. The RAW callback now uses an explicit label to remove ambiguity. Added coverage for invalid calibrated samples, stale checks, zero baselines, malformed maps, factor mismatch, profile isolation, ordering and limits. Existing deprecated Android API warnings remain.

Physical acceptance remains pending. Check startup and rotation, denied permissions, missing sensors, background and resume, two profiles with different factors, live and held status, restored map selection and report export using synthetic data first. No actual sensor accuracy, native Rust integration, hardware control, store submission or release signing claimed. No cloud device session or paid service used.

## Recorded sandbox outcomes
Baseline passed 76 JVM and 30 Python/SQLite tests. First feature run failed 2 of 90 JVM cases. The corrected preview passed 90. Final preview passed 92 JVM and 33 SQLite tests, 125 total, including two additional held-reading and inactive-state tests. APK passed apksigner v2/v3 verification, zipalign -c 4 and unzip -tq. APK SHA-256 follows.

    4ee80a6060fa3498769b658308d780f38382871dc829762bad917438c7a75d93  apk/GrowMeter-v0.2.6-Test.apk

GitHub owner search and GitLab membership search returned no matching GrowMeter repository. Local Git history is packaged in the bundle. No remote push.
