"""Packaging and wiring checks. Does not execute Android UI or hardware."""
from pathlib import Path
import unittest, sqlite3
from xml.etree import ElementTree as ET
ROOT = Path(__file__).resolve().parents[1]
MAIN = ROOT / "app/src/main"
MANIFEST = ET.parse(MAIN / "AndroidManifest.xml").getroot()
ANDROID = "{http://schemas.android.com/apk/res/android}"
CODE = MAIN / "java/tech/hcgt/growmeter"

class FieldToolsTests(unittest.TestCase):
    def test_optional_hardware(self):
        features = {f.get(ANDROID+'name'):f.get(ANDROID+'required') for f in MANIFEST.findall("uses-feature")}
        for device in ("microphone","sensor.light","sensor.accelerometer"):
            self.assertEqual(features["android.hardware."+device],"false")

    def test_permission_scope(self):
        self.assertEqual({f.get(ANDROID+'name') for f in MANIFEST.findall("uses-permission")},
                         {"android.permission.CAMERA","android.permission.RECORD_AUDIO"})
        self.assertFalse(MANIFEST.findall(".//service"))

    def test_foreground_cleanup_wiring(self):
        code = (CODE / 'MainActivity.kt').read_text()
        self.assertRegex(code,r'override fun onPause\(\)\{stopTools\(')
        cleanup = code.split('private fun stopTools(){')[1].split('private fun reportLeak')[0]
        for method in ('bubble.stop()', 'noise.cancel()', 'finishLeak()'):
            self.assertIn(method, cleanup)
        sensor = (CODE / 'FieldSensors.kt').read_text()
        self.assertIn('mic?.release()',sensor)
        self.assertNotIn('FileOutputStream',sensor)

    def test_numeric_reports_in_existing_schema(self):
        db = sqlite3.connect(':memory:')
        self.addCleanup(db.close)
        db.executescript((MAIN/'assets/schema.sql').read_text())
        notes = ["Noise -31.2 dBFS · baseline -37.2 · change +6.0 dB",
                 "Power estimate · 500 W × 12 h/day at USD 0.25/kWh\nUSD 45.00 per 30 days",
                 "Checked raw lux\nThreshold 1.0 lx · peak 2.0 lx"]
        for note in notes:
            db.execute("INSERT INTO records(profile,space,kind,created_ms,note) VALUES ('A','Room','note',1,?)",(note,))
        self.assertEqual([r[0] for r in db.execute("SELECT note FROM records ORDER BY id")], notes)
