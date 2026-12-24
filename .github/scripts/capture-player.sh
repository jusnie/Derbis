#!/usr/bin/env bash
set -euo pipefail
package=com.derbis.app.debug
mkdir -p audit-output/player-audit
collect() {
  timeout 15s adb logcat -d -s AndroidRuntime > audit-output/crashes.txt || true
}
trap collect EXIT
adb shell wm size 1080x2340
adb shell wm density 420
adb shell settings put system font_scale 1.0
adb install -r app/build/outputs/apk/debug/app-debug.apk
for skin in default deck-apple13 deck-sheet default-pipeline default-home default-media app-home app-library app-album app-artist app-lyrics app-queue app-queue-menu glass apple; do
  adb shell am force-stop "$package"
  adb logcat -c || true
  adb shell pm grant "$package" android.permission.POST_NOTIFICATIONS || true
  adb shell am start -W -n "$package/com.yasuda.derbis.ui.PlayerAuditActivity" --ez visualAudit true --es skin "$skin"
  status=loading
  for attempt in $(seq 1 70); do
    status=$(timeout 5s adb shell cat "/sdcard/Android/data/$package/files/player-audit-status.txt" 2>/dev/null | tr -d '\r' || true)
    [[ "$status" == ready || "$status" == error:* ]] && break
    if timeout 5s adb logcat -d -s AndroidRuntime | grep -q "FATAL EXCEPTION"; then
      status="error: native process crashed"
      break
    fi
    sleep 2
  done
  sleep 15
  if [[ "$skin" == app-* ]]; then
    # The -menu variants actually tap the overflow (3-dot) button so the sheet it opens is
    # captured as its own UI rather than being inferred from the queue screen.
    if [[ "$skin" == *-menu ]]; then
      sleep 3
      timeout 20s adb shell input tap 930 355 || true
      sleep 5
    fi
    {
      echo "status=$status"
      timeout 20s adb shell top -b -n 1 -m 12 || echo "top failed $?"
      timeout 20s adb shell cat /proc/meminfo | head -5 || true
      timeout 20s adb shell dumpsys gfxinfo "$package" | head -30 || echo "gfxinfo failed $?"
      timeout 20s adb logcat -d -t 400 || echo "logcat failed $?"
    } > "audit-output/player-audit/$skin-diagnostics.txt" 2>&1
    for page in "" -2 -3; do
      for attempt in 1 2 3; do
        timeout 40s adb exec-out screencap -p > "audit-output/player-audit/$skin-player$page.png" || true
        [[ -s "audit-output/player-audit/$skin-player$page.png" ]] && break
        adb kill-server || true
        timeout 40s adb wait-for-device || true
      done
      timeout 20s adb shell input swipe 540 1700 540 500 600 || true
      sleep 3
    done
    if timeout 20s adb logcat -d -s AndroidRuntime | grep -q "FATAL EXCEPTION"; then
      echo "::error::App crashed ($skin)"
      exit 1
    fi
    continue
  fi
  # default-pipeline: tap the quality badge under the seekbar so the audio pipeline sheet is
  # captured as it really opens, then tap the "fix to 100% quality" row inside it.
  if [[ "$skin" == "default-pipeline" ]]; then
    sleep 3
    timeout 20s adb shell input tap 540 1700 || true
    sleep 5
    timeout 15s adb exec-out screencap -p > "audit-output/player-audit/$skin-player.png"
    timeout 20s adb shell input tap 540 1276 || true
    sleep 4
    timeout 15s adb exec-out screencap -p > "audit-output/player-audit/$skin-player-2.png"
    timeout 20s adb pull "/sdcard/Android/data/$package/files/player-audit-source.txt" "audit-output/player-audit/$skin-source.txt" || true
    timeout 15s adb logcat -d -s AndroidRuntime > "audit-output/player-audit/$skin-runtime.txt"
    if [[ "$status" != ready ]]; then
      echo "::error::Native player did not become ready ($skin): $status"
      exit 1
    fi
    continue
  fi
  timeout 15s adb exec-out screencap -p > "audit-output/player-audit/$skin-player.png"
  timeout 15s adb pull "/sdcard/Android/data/$package/files/player-audit-source.txt" "audit-output/player-audit/$skin-source.txt" || true
  timeout 15s adb logcat -d -s AndroidRuntime > "audit-output/player-audit/$skin-runtime.txt"
  if [[ "$status" != ready ]]; then
    echo "::error::Native player did not become ready ($skin): $status"
    exit 1
  fi
  if [[ "$skin" == default-home ]]; then
    for page in 2 3; do
      # These had neither a timeout nor `|| true` under `set -euo pipefail`, so a single emulator
      # hiccup on the swipe aborted the entire run and every remaining skin went uncaptured.
      timeout 20s adb shell input swipe 540 1700 540 500 600 || true
      sleep 3
      timeout 15s adb exec-out screencap -p > "audit-output/player-audit/$skin-player-$page.png" || true
    done
  fi
  [[ "$skin" == default-home ]] && continue
  # deck-sheet shows only the chooser, so the now-playing metadata assertions below do not apply;
  # running them anyway failed the assertion and, under `set -e`, aborted every later skin.
  [[ "$skin" == deck-sheet ]] && continue
  timeout 20s adb shell uiautomator dump /sdcard/player-window.xml >/dev/null
  timeout 5s adb exec-out cat /sdcard/player-window.xml > "audit-output/player-audit/$skin-window.xml"
  python3 - "$skin" <<'PY'
import sys
from pathlib import Path
import xml.etree.ElementTree as ET
skin = sys.argv[1]
path = Path(f'audit-output/player-audit/{skin}-window.xml')
root = ET.parse(path).getroot()
texts = [n.get('text', '') for n in root.iter('node')]
assert any('Blank Space' in text for text in texts), texts
assert any('Taylor Swift' in text for text in texts), texts
assert any(n.get('content-desc') for n in root.iter('node')), 'No accessible controls'
log = Path(f'audit-output/player-audit/{skin}-runtime.txt').read_text()
assert 'FATAL EXCEPTION' not in log and 'VerifyError' not in log, log
print(f'Native {skin} player: real track metadata and accessible controls present; no logged fatal')
PY
  cp "audit-output/player-audit/$skin-window.xml" "audit-output/player-audit/$skin-window.txt"
done
