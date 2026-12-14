#!/usr/bin/env bash
set -euo pipefail
package=com.derbis.app.debug
mkdir -p audit-output/player-audit
trap 'timeout 15s adb logcat -d -s AndroidRuntime > audit-output/crashes.txt || true' EXIT
adb install -r app/build/outputs/apk/debug/app-debug.apk
# Disposable fixture AVD, not production behavior; do not suppress Derbis ANRs.
adb shell pm disable-user --user 0 com.google.android.apps.nexuslauncher > audit-output/player-audit/emulator-launcher.txt
adb shell am force-stop com.google.android.apps.nexuslauncher
capture() {
  local name=$1 width=$2 height=$3 scale=$4 fixture=$5
  adb shell wm size "${width}x${height}"
  adb shell wm density 420
  adb shell settings put system font_scale "$scale"
  adb shell am force-stop "$package"
  adb logcat -c
  adb shell am start -W -n "$package/com.yasuda.derbis.ui.PlayerAuditActivity" --ez visualAudit true --ez localFixture true --es skin apple --es fixture "$fixture"
  local status=loading
  for attempt in $(seq 1 55); do
    status=$(timeout 5s adb shell cat "/sdcard/Android/data/$package/files/player-audit-status.txt" 2>/dev/null | tr -d '\r' || true)
    [[ "$status" == ready || "$status" == error:* ]] && break
    sleep 2
  done
  [[ "$status" == ready ]] || { echo "::error::Apple fixture failed: $status"; return 1; }
  sleep 6
  timeout 15s adb exec-out screencap -p > "audit-output/player-audit/$name-top.png"
  timeout 10s adb pull "/sdcard/Android/data/$package/files/player-audit-source.txt" "audit-output/player-audit/$name-source.txt"
  # Scroll vertically along the controls gutter, away from artwork and seek gestures.
  adb shell input swipe "$((width - 90))" "$((height * 85 / 100))" "$((width - 90))" "$((height * 35 / 100))" 700
  sleep 2
  timeout 15s adb exec-out screencap -p > "audit-output/player-audit/$name-bottom.png"
  timeout 20s adb shell uiautomator dump /sdcard/apple-window.xml >/dev/null
  timeout 5s adb exec-out cat /sdcard/apple-window.xml > "audit-output/player-audit/$name-window.txt"
  timeout 15s adb logcat -d -s AndroidRuntime > "audit-output/player-audit/$name-runtime.txt"
  python3 - "$name" "$fixture" <<'PY'
from pathlib import Path
import sys,xml.etree.ElementTree as ET
name,fixture=sys.argv[1:];base=Path('audit-output/player-audit')
assert 'AppleMusicPlayerScene' in (base/f'{name}-source.txt').read_text()
logs=(base/f'{name}-runtime.txt').read_text()
assert 'FATAL EXCEPTION' not in logs and 'VerifyError' not in logs, logs
root=ET.parse(base/f'{name}-window.txt').getroot()
assert any(n.get('package') == 'com.derbis.app.debug' for n in root.iter('node')), 'App window absent or covered by system dialog'
assert any(n.get('content-desc') for n in root.iter('node')), 'No accessible controls'
if not fixture.startswith('fullscreen'):
    assert any(n.get('class','').endswith('SeekBar') for n in root.iter('node')), 'Seek control unreachable'
    for label in ['Queue', 'Lyrics']:
        assert any(n.get('content-desc') == label for n in root.iter('node')), f'{label} unreachable'
print(f'::notice::APPLE_CAPTURE_PASS {name}: production UI fixture, accessible controls, no logged fatal; visual review still required')
PY
}
capture apple-portrait 1080 2340 1.0 synced
capture apple-compact-long 756 1500 1.0 long
capture apple-large-type 840 1680 1.8 long
capture apple-landscape 1920 1080 1.0 synced
capture apple-lyrics 1080 2340 1.0 fullscreen-rich
python3 .github/scripts/probe-apple-progress.py
