#!/usr/bin/env bash
# Builds without downloading AGP. Requires installed SDK 35, JDK, and Gradle 8.9 (bundled Kotlin).
set -euo pipefail
P="$(cd "$(dirname "$0")/.." && pwd)"
: "${ANDROID_HOME:?Set ANDROID_HOME to installed Android SDK}"
: "${JAVA_HOME:?Set JAVA_HOME to installed JDK}"
: "${GRADLE_HOME:?Set GRADLE_HOME to Gradle 8.9 directory}"
export PATH="$JAVA_HOME/bin:$PATH"
OUT="${BUILD_DIR:-$P/offline/build}"
LIB="$GRADLE_HOME/lib"; BT="$ANDROID_HOME/build-tools/35.0.0"
AJ="$ANDROID_HOME/platforms/android-35/android.jar"; STD="$LIB/kotlin-stdlib-1.9.23.jar"
# Validate configuration before compiling or signing. BUILD_DIR may be relative
# to the invoking directory (including paths with spaces).
for tool in "$JAVA_HOME/bin/java" "$JAVA_HOME/bin/keytool" "$BT/aapt2" "$BT/d8" "$BT/zipalign" "$BT/apksigner"; do
    if [ ! -x "$tool" ]; then echo "Required executable missing: $tool" >&2; exit 1; fi
done
for dependency in "$AJ" "$STD" "$LIB/kotlin-compiler-embeddable-1.9.23.jar" "$LIB/junit-4.13.2.jar" "$LIB/hamcrest-core-1.3.jar"; do
    if [ ! -f "$dependency" ]; then echo "Required dependency missing: $dependency" >&2; exit 1; fi
done
for tool in zip unzip; do
    if ! command -v "$tool" >/dev/null; then echo "Required command missing: $tool" >&2; exit 1; fi
done
case "${SIDE_BY_SIDE:-0}" in 0|1) ;; *) echo "SIDE_BY_SIDE must be 0 or 1" >&2; exit 1;; esac
mkdir -p "$OUT"
OUT="$(cd "$OUT" && pwd -P)"
KEYSTORE="${DEBUG_KEYSTORE:-$OUT/debug.keystore}"
if [ -n "${DEBUG_KEYSTORE:-}" ] && [ ! -f "$KEYSTORE" ]; then
    echo "Requested existing debug keystore is missing" >&2; exit 1
fi
# Stage every intermediate in the output filesystem. A failed build/test
# never replaces the last verified APK, and stale DEX files cannot leak in.
B="$(mktemp -d "$OUT/.work.XXXXXX")"
trap 'status=$?; rm -rf -- "$B"; if [ "$status" -ne 0 ]; then echo "Build failed; no new verified APK was published." >&2; fi' EXIT
mkdir -p "$B/classes" "$B/dex" "$B/tests"
java -cp "$LIB/*" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -jvm-target 17 -classpath "$AJ:$STD" -d "$B/classes" "$P"/app/src/main/java/tech/hcgt/growmeter/*.kt
if [ -x "$JAVA_HOME/bin/jar" ]; then
    "$JAVA_HOME/bin/jar" cf "$B/app-classes.jar" -C "$B/classes" .
else
    # Some slim Java 21 installations retain jdk.jartool but omit its launcher.
    java -m jdk.jartool/sun.tools.jar.Main cf "$B/app-classes.jar" -C "$B/classes" .
fi
sed 's/<manifest /<manifest package="tech.hcgt.growmeter" /' "$P/app/src/main/AndroidManifest.xml" > "$B/AndroidManifest.xml"
if [ "${SIDE_BY_SIDE:-0}" = 1 ]; then
 sed -i 's/package="tech.hcgt.growmeter"/package="tech.hcgt.growmeter.preview"/;s/android:name=".MainActivity"/android:name="tech.hcgt.growmeter.MainActivity"/;s/android:label="Gorilla GrowMeter"/android:label="GrowMeter 0.2.7 Test"/' "$B/AndroidManifest.xml"
fi
"$BT/aapt2" compile --dir "$P/app/src/main/res" -o "$B/resources.zip"
"$BT/aapt2" link --debug-mode -I "$AJ" --manifest "$B/AndroidManifest.xml" --min-sdk-version 26 --target-sdk-version 35 --version-code 10 --version-name 0.2.7-dev -A "$P/app/src/main/assets" -o "$B/unsigned-resource.apk" "$B/resources.zip"
"$BT/d8" --lib "$AJ" --min-api 26 --debug --output "$B/dex" "$B/app-classes.jar" "$STD"
cp "$B/unsigned-resource.apk" "$B/unsigned.apk"
(cd "$B/dex"; zip -q "$B/unsigned.apk" classes*.dex)
"$BT/zipalign" -f 4 "$B/unsigned.apk" "$B/aligned.apk"
if [ ! -f "$KEYSTORE" ]; then
 keytool -genkeypair -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 3650 -keystore "$KEYSTORE" -storepass android -keypass android -dname 'CN=Android Debug,O=Android,C=US'
fi
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass pass:android --key-pass pass:android --out "$B/Gorilla-GrowMeter-debug.apk" "$B/aligned.apk"
"$BT/apksigner" verify --verbose "$B/Gorilla-GrowMeter-debug.apk"
"$BT/zipalign" -c -v 4 "$B/Gorilla-GrowMeter-debug.apk" | tail -1
"$BT/aapt2" dump badging "$B/Gorilla-GrowMeter-debug.apk"
unzip -tq "$B/Gorilla-GrowMeter-debug.apk"
CP="$STD:$LIB/junit-4.13.2.jar:$LIB/hamcrest-core-1.3.jar"
java -cp "$LIB/*" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -jvm-target 17 -classpath "$CP" -d "$B/tests" "$P/app/src/main/java/tech/hcgt/growmeter/Tools.kt" "$P/app/src/main/java/tech/hcgt/growmeter/Transparency.kt" "$P/app/src/main/java/tech/hcgt/growmeter/SpectrumFactor.kt" "$P/app/src/test/java/tech/hcgt/growmeter/ToolsTest.kt" "$P/app/src/test/java/tech/hcgt/growmeter/TransparencyTest.kt" "$P/app/src/test/java/tech/hcgt/growmeter/SpectrumFactorTest.kt" "$P/app/src/main/java/tech/hcgt/growmeter/RawFrameMath.kt" "$P/app/src/main/java/tech/hcgt/growmeter/SensorDiagnostics.kt" "$P/app/src/main/java/tech/hcgt/growmeter/CanopyMath.kt" "$P/app/src/main/java/tech/hcgt/growmeter/FixtureControls.kt" "$P/app/src/main/java/tech/hcgt/growmeter/PlantLight.kt" "$P/app/src/main/java/tech/hcgt/growmeter/MeterMath.kt" "$P/app/src/main/java/tech/hcgt/growmeter/LiveMeter.kt" "$P/app/src/main/java/tech/hcgt/growmeter/RecordBackup.kt" "$P/app/src/test/java/tech/hcgt/growmeter/RawFrameMathTest.kt" "$P/app/src/test/java/tech/hcgt/growmeter/SensorDiagnosticsTest.kt" "$P/app/src/test/java/tech/hcgt/growmeter/CanopyMathTest.kt" "$P/app/src/test/java/tech/hcgt/growmeter/FixtureControlsTest.kt" "$P/app/src/test/java/tech/hcgt/growmeter/PlantLightTest.kt" "$P/app/src/test/java/tech/hcgt/growmeter/MeterMathTest.kt" "$P/app/src/test/java/tech/hcgt/growmeter/LiveMeterTest.kt" "$P/app/src/test/java/tech/hcgt/growmeter/RecordBackupTest.kt"
java -cp "$B/tests:$CP" org.junit.runner.JUnitCore tech.hcgt.growmeter.ToolsTest tech.hcgt.growmeter.TransparencyTest tech.hcgt.growmeter.SpectrumFactorTest tech.hcgt.growmeter.RawFrameMathTest tech.hcgt.growmeter.SensorDiagnosticsTest tech.hcgt.growmeter.CanopyMathTest tech.hcgt.growmeter.FixtureControlsTest tech.hcgt.growmeter.PlantLightTest tech.hcgt.growmeter.MeterMathTest tech.hcgt.growmeter.LiveMeterTest tech.hcgt.growmeter.RecordBackupTest

# Only publish a candidate after signature, alignment, archive, and JUnit checks pass.
mv -f -- "$B/Gorilla-GrowMeter-debug.apk" "$OUT/Gorilla-GrowMeter-debug.apk"
echo "Verified debug APK: $OUT/Gorilla-GrowMeter-debug.apk"
