"""Shell build orchestration regressions using fake tools, not Android builds."""
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import unittest
import zipfile

ROOT = Path(__file__).resolve().parents[1]
# Fake only the external tool actions, so these tests catch real shell path,
# exit-code and artifact-promotion regressions without requiring the Android SDK.
TOOL = r'''#!/usr/bin/env python3
import os, pathlib, shutil, sys, zipfile
name = pathlib.Path(sys.argv[0]).name
args = sys.argv[1:]
if name == 'java':
    if 'org.jetbrains.kotlin.cli.jvm.K2JVMCompiler' in args:
        target = pathlib.Path(args[args.index('-d')+1]); target.mkdir(parents=True, exist_ok=True)
        (target/'Example.class').write_bytes(b'fake class')
    elif 'jdk.jartool/sun.tools.jar.Main' in args:
        pathlib.Path(args[args.index('cf')+1]).write_bytes(b'fake jar')
    elif 'org.junit.runner.JUnitCore' in args:
        sys.exit(int(os.environ.get('FAKE_JUNIT_EXIT', '0')))
    else:
        sys.exit(1)
elif name == 'jar':
    pathlib.Path(args[1]).write_bytes(b'fake jar')
elif name == 'aapt2':
    if args[0] in ('compile', 'link'):
        with zipfile.ZipFile(args[args.index('-o')+1], 'w') as out:
            out.writestr('AndroidManifest.xml', 'fake manifest')
elif name == 'd8':
    (pathlib.Path(args[args.index('--output')+1])/'classes.dex').write_bytes(b'fake dex')
elif name == 'zipalign':
    if args[0] == '-f': shutil.copyfile(args[-2], args[-1])
elif name == 'keytool':
    pathlib.Path(args[args.index('-keystore')+1]).touch()
elif name == 'apksigner':
    if args[0] == 'sign': shutil.copyfile(args[-1], args[args.index('--out')+1])
else:
    sys.exit(1)
'''

@unittest.skipUnless(os.name == 'posix' and shutil.which('bash') and shutil.which('zip') and shutil.which('unzip'), 'requires Bash and zip')
class OfflineBuildTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory(prefix='growmeter-build-')
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        # Include a space to exercise shell quoting as well as relative paths.
        self.project = self.root / 'project space'
        for folder in ('app/src/main/res', 'app/src/main/assets', 'offline'):
            (self.project / folder).mkdir(parents=True)
        shutil.copyfile(ROOT/'offline/build-android.sh', self.project/'offline/build-android.sh')
        shutil.copyfile(ROOT/'app/src/main/AndroidManifest.xml', self.project/'app/src/main/AndroidManifest.xml')
        java_bin = self.root/'jdk/bin'
        build_tools = self.root/'sdk/build-tools/35.0.0'
        for folder, names in [(java_bin, ['java', 'jar', 'keytool']), (build_tools, ['aapt2','d8','zipalign','apksigner'])]:
            folder.mkdir(parents=True)
            for name in names:
                p = folder/name; p.write_text(TOOL); p.chmod(0o755)
        android_jar = self.root/'sdk/platforms/android-35/android.jar'
        android_jar.parent.mkdir(parents=True)
        android_jar.touch()
        lib = self.root/'gradle/lib'; lib.mkdir(parents=True)
        for name in ('kotlin-stdlib-1.9.23.jar', 'kotlin-compiler-embeddable-1.9.23.jar', 'junit-4.13.2.jar', 'hamcrest-core-1.3.jar'):
            (lib/name).touch()
        self.env = dict(os.environ, JAVA_HOME=str(java_bin.parent), GRADLE_HOME=str(lib.parent),
                        ANDROID_HOME=str(self.root/'sdk'), SIDE_BY_SIDE='1')
        self.env.pop('DEBUG_KEYSTORE', None)
        self.env.pop('FAKE_JUNIT_EXIT', None)

    def build(self, **overrides):
        return subprocess.run(['bash', 'offline/build-android.sh'], cwd=self.project,
                              env=dict(self.env, **overrides), capture_output=True, text=True, timeout=30)

    def test_relative_build_directory_with_spaces(self):
        result = self.build(BUILD_DIR='offline/build relative')
        self.assertEqual(result.returncode, 0, result.stdout+result.stderr)
        apk = self.project/'offline/build relative/Gorilla-GrowMeter-debug.apk'
        with zipfile.ZipFile(apk) as package:
            self.assertEqual(package.read('classes.dex'), b'fake dex')

    def test_failed_junit_does_not_publish_candidate(self):
        build_dir = self.project/'offline/build'
        build_dir.mkdir(parents=True)
        previous = build_dir/'Gorilla-GrowMeter-debug.apk'
        previous.write_bytes(b'previous successful artifact')
        result = self.build(BUILD_DIR=str(build_dir), FAKE_JUNIT_EXIT='1')
        self.assertNotEqual(result.returncode, 0)
        self.assertEqual(previous.read_bytes(), b'previous successful artifact')

    def test_missing_jar_launcher_uses_java_module(self):
        (self.root/'jdk/bin/jar').unlink()
        result = self.build()
        self.assertEqual(result.returncode, 0, result.stdout+result.stderr)
        self.assertTrue((self.project/'offline/build/Gorilla-GrowMeter-debug.apk').is_file())

    def test_missing_requested_key_fails_before_creating_candidate(self):
        result = self.build(DEBUG_KEYSTORE=str(self.root/'missing.keystore'))
        self.assertNotEqual(result.returncode, 0)
        self.assertIn('Requested existing debug keystore is missing', result.stderr)
        self.assertFalse((self.project/'offline/build/Gorilla-GrowMeter-debug.apk').exists())
        self.assertEqual(list((self.project/'offline/build').glob('.work.*')), [])

    def test_success_cleans_staging_and_preserves_debug_key(self):
        result = self.build()
        self.assertEqual(result.returncode, 0, result.stdout+result.stderr)
        out = self.project/'offline/build'
        key = out/'debug.keystore'
        self.assertTrue(key.exists())
        key.write_bytes(b'fixture key')
        result = self.build()
        self.assertEqual(result.returncode, 0, result.stdout+result.stderr)
        self.assertEqual(key.read_bytes(), b'fixture key')
        self.assertEqual(list(out.glob('.work.*')), [])
