#!/usr/bin/env bash
# One shell is intentional: emulator-runner executes separate input lines in
# separate shells. Always collect before it shuts down the emulator.
set -euo pipefail
mkdir -p audit-output
collect() {
  timeout 20s adb pull /sdcard/Android/data/com.derbis.app.debug/files/artist-audit audit-output/ || true
  timeout 20s adb pull /sdcard/Android/data/com.derbis.app.debug/files/artist-audit-source.txt audit-output/ || true
  timeout 15s adb logcat -d -s AndroidRuntime > audit-output/crashes.txt || true
}
trap collect EXIT
adb shell wm size 1080x2340
adb shell wm density 420
adb shell settings put system font_scale 1.0
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
set +e
timeout 300s adb shell am instrument -w -e class com.yasuda.derbis.ui.ArtistVisualAuditTest \
  com.derbis.app.debug.test/androidx.test.runner.AndroidJUnitRunner 2>&1 | tee audit-output/instrumentation.txt
status=${PIPESTATUS[0]}
set -e
if [[ "$status" -ne 0 ]] || ! grep -q '^OK (' audit-output/instrumentation.txt; then
  python3 - <<'PYERROR'
from pathlib import Path
text = '\n'.join(Path('audit-output/instrumentation.txt').read_text(errors='replace').splitlines()[-45:])
print('::error::' + text.replace('%', '%25').replace('\r', '%0D').replace('\n', '%0A')[:6000])
PYERROR
  exit 1
fi
