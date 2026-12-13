#!/usr/bin/env bash
set -euo pipefail
package=com.derbis.app.debug
mkdir -p audit-output/player-audit
trap 'timeout 15s adb logcat -d -s AndroidRuntime > audit-output/crashes.txt || true' EXIT
capture() {
  local name=$1 width=$2 height=$3 scale=$4 fixture=$5
  adb shell wm size "${width}x${height}"
  adb shell wm density 420
  adb shell settings put system font_scale "$scale"
  adb shell am force-stop "$package"
  adb logcat -c
  adb shell am start -W -n "$package/com.yasuda.derbis.ui.PlayerAuditActivity" --ez visualAudit true --es skin tidal --es fixture "$fixture"
  local status=loading
  for attempt in $(seq 1 55); do
    status=$(timeout 5s adb shell cat "/sdcard/Android/data/$package/files/player-audit-status.txt" 2>/dev/null | tr -d '\r' || true)
    [[ "$status" == ready || "$status" == error:* ]] && break
    sleep 2
  done
  [[ "$status" == ready ]] || { echo "::error::Tidal native fixture failed: $status"; exit 1; }
  sleep 5
  timeout 15s adb exec-out screencap -p > "audit-output/player-audit/$name-top.png"
  timeout 10s adb pull "/sdcard/Android/data/$package/files/player-audit-source.txt" "audit-output/player-audit/$name-source.txt"
  # Verify actual Compose identity; source.txt alone is a declared intent, not proof.
  for attempt in 1 2 3 4; do
    adb shell rm -f /sdcard/tidal-identity.xml
    timeout 20s adb shell uiautomator dump /sdcard/tidal-identity.xml >/dev/null 2>&1 || true
    timeout 5s adb exec-out cat /sdcard/tidal-identity.xml > "audit-output/player-audit/$name-identity.txt" 2>/dev/null || true
    if python3 -c 'import sys,xml.etree.ElementTree as E; E.parse(sys.argv[1])' "audit-output/player-audit/$name-identity.txt" 2>/dev/null; then break; fi
    sleep 1
  done
  python3 - "$name" "$fixture" <<'PYIDENTITY'
from pathlib import Path
import sys,xml.etree.ElementTree as ET
name,fixture=sys.argv[1:]
root=ET.parse(Path('audit-output/player-audit')/f'{name}-identity.txt').getroot()
marker={'home':'tidal-home-header','collection':'tidal-collection-overview','explore':'tidal-explore','playlist':'tidal-media-hero'}.get(fixture,'tidal-player-scene')
assert any(n.get('resource-id','').endswith(marker) for n in root.iter('node')), f'Wrong scene actually rendered: missing {marker}'
if fixture == 'home':
    assert any(n.get('resource-id','').endswith('tidal-bottom-chrome') for n in root.iter('node')), 'Missing real combined dock'
PYIDENTITY
  # Scroll only the page gutter, not artwork gestures or the seekbar.
  adb shell input swipe "$((width - 8))" "$((height * 85 / 100))" "$((width - 8))" "$((height * 30 / 100))" 600
  sleep 2
  timeout 15s adb exec-out screencap -p > "audit-output/player-audit/$name-bottom.png"
  timeout 15s adb logcat -d -s AndroidRuntime > "audit-output/player-audit/$name-runtime.txt"
  for attempt in 1 2 3 4; do
    adb shell rm -f /sdcard/tidal-window.xml
    timeout 20s adb shell uiautomator dump /sdcard/tidal-window.xml > "audit-output/player-audit/$name-dump.txt" 2>&1 || true
    timeout 5s adb exec-out cat /sdcard/tidal-window.xml > "audit-output/player-audit/$name-window.txt" 2>/dev/null || true
    if python3 -c 'import sys,xml.etree.ElementTree as E; E.parse(sys.argv[1])' "audit-output/player-audit/$name-window.txt" 2>/dev/null; then break; fi
    sleep 1
  done
  python3 - "$name" "$fixture" <<'PY'
from pathlib import Path
import sys,xml.etree.ElementTree as ET
name,fixture=sys.argv[1:];base=Path('audit-output/player-audit')
assert ({'home':'TidalHome production components','collection':'Tidal destinations production controllers','explore':'Tidal destinations production controllers','playlist':'Tidal destinations production controllers'}.get(fixture,'TidalMusicPlayerScene')) in (base/f'{name}-source.txt').read_text()
logs=(base/f'{name}-runtime.txt').read_text()
assert 'FATAL EXCEPTION' not in logs and 'VerifyError' not in logs, logs
root=ET.parse(base/f'{name}-window.txt').getroot()
assert any(n.get('content-desc') for n in root.iter('node')), 'No accessible native controls'
text=' '.join(n.get('text','')+' '+n.get('content-desc','') for n in root.iter('node'))
if fixture == 'home':
    assert 'Original fixture' in text or 'Original collection' in text, 'Home shelves not reachable'
elif fixture not in ('collection','explore','playlist'):
    assert 'Queue' in text and 'Lyrics' in text, 'Bottom actions not reachable'
print(f'::notice::TIDAL_CAPTURE {name}: native fixture ready, accessible actions, no logged fatal. Visual review still required.')
PY
  if [[ "$fixture" == home ]]; then
    python3 .github/scripts/probe-tidal-home.py "$name"
  elif [[ "$fixture" == collection || "$fixture" == explore ]]; then
    python3 .github/scripts/probe-tidal-destinations.py "$name" "$fixture"
  fi
  timeout 15s adb logcat -d -s AndroidRuntime > "audit-output/player-audit/$name-runtime-after.txt"
  if grep -Eq 'FATAL EXCEPTION|VerifyError' "audit-output/player-audit/$name-runtime-after.txt"; then
    echo "::error::Fatal error after native interaction: $name"
    return 1
  fi
}
# Each scene has an independent process so one failed assertion cannot hide the
# remaining captures. Child failures are accumulated, never suppressed as success.
if [[ "${1:-}" == --capture ]]; then
  shift
  capture "$@"
  exit 0
fi
adb install -r app/build/outputs/apk/debug/app-debug.apk
# Disposable audit AVD only: fixtures are launched directly, never via HOME.
# Pixel Launcher's boot/resizing ANR otherwise leaves a system dialog over every
# app window. Do not dismiss/suppress any Derbis ANR or weaken scene assertions.
adb shell pm disable-user --user 0 com.google.android.apps.nexuslauncher > audit-output/player-audit/emulator-launcher.txt
adb shell am force-stop com.google.android.apps.nexuslauncher
failures=0
run_capture() {
  if bash "$0" --capture "$@"; then
    echo "::notice::TIDAL_SCENE_PASS $1"
  else
    failures=$((failures + 1))
    echo "::error::TIDAL_SCENE_FAIL $1"
  fi
}
# Home is the current target: retain its evidence even if a later player check fails.
run_capture tidal-home 1080 2340 1.0 home
run_capture tidal-home-large-type 840 1680 1.8 home
run_capture tidal-collection 1080 2340 1.0 collection
run_capture tidal-explore 1080 2340 1.0 explore
run_capture tidal-collection-large-type 840 1680 1.8 collection
run_capture tidal-explore-large-type 840 1680 1.8 explore
run_capture tidal-playlist 1080 2340 1.0 playlist
run_capture tidal-playlist-large-type 840 1680 1.8 playlist
run_capture tidal-portrait 1080 2340 1.0 synced
run_capture tidal-landscape 1920 1080 1.0 synced
run_capture tidal-large-type 840 1680 1.8 long
run_capture tidal-compact-long 756 1800 1.0 long
run_capture tidal-palette 1080 2340 1.0 palette

if python3 .github/scripts/probe-tidal-player-audit.py; then
  echo "::notice::TIDAL_SCENE_PASS tidal-player-audit-pointer"
else
  failures=$((failures + 1))
  echo "::error::TIDAL_SCENE_FAIL tidal-player-audit-pointer"
fi

if python3 .github/scripts/probe-tidal-progress.py; then
  echo "::notice::TIDAL_SCENE_PASS tidal-progress-pointer"
else
  failures=$((failures + 1))
  echo "::error::TIDAL_SCENE_FAIL tidal-progress-pointer"
fi

if python3 .github/scripts/probe-tidal-liquid.py; then
  echo "::notice::TIDAL_SCENE_PASS tidal-liquid-pointer"
else
  failures=$((failures + 1))
  echo "::error::TIDAL_SCENE_FAIL tidal-liquid-pointer"
fi
[[ "$failures" == 0 ]]
