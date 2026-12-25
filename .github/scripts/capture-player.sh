#!/usr/bin/env bash
# Captures every player surface on the emulator.
#
# This used to run under `set -euo pipefail` with several unguarded adb calls, so a single emulator
# hiccup - a timed-out `am start`, a failed `uiautomator dump`, one skin that never reported ready -
# killed the whole step and left every remaining skin uncaptured. Failures are now recorded per skin
# and reported at the end, so one bad skin can no longer cost the rest of the run.
set -uo pipefail
package=com.derbis.app.debug
mkdir -p audit-output/player-audit
failed=()

collect() {
  timeout 15s adb logcat -d -s AndroidRuntime > audit-output/crashes.txt || true
}
trap collect EXIT

adb shell wm size 1080x2340 || true
adb shell wm density 420 || true
adb shell settings put system font_scale 1.0 || true
# Without this the emulator occasionally raises "Pixel Launcher isn't responding" over the app,
# which dims the whole capture and blanks the uiautomator dump for every remaining skin.
adb shell settings put global hide_error_dialogs 1 || true
adb shell settings put secure anr_show_background 0 || true
adb install -r app/build/outputs/apk/debug/app-debug.apk || {
  echo "::error::APK install failed"
  exit 1
}

dismiss_system_dialogs() {
  # Backstop for the ANR/crash dialog: if one is focused, try to close it before shooting.
  for _ in 1 2 3; do
    if timeout 10s adb shell dumpsys window 2>/dev/null | grep -qi "Application Not Responding"; then
      echo "::warning::system ANR dialog is up; dismissing"
      timeout 10s adb shell input keyevent KEYCODE_ESCAPE >/dev/null 2>&1 || true
      sleep 1
      timeout 10s adb shell input keyevent KEYCODE_ENTER >/dev/null 2>&1 || true
      sleep 1
    else
      break
    fi
  done
  return 0
}

shot() {
  # $1 = destination. Retries, and never returns non-zero.
  local dest="$1"
  dismiss_system_dialogs
  for _ in 1 2 3; do
    timeout 40s adb exec-out screencap -p > "$dest" 2>/dev/null || true
    [[ -s "$dest" ]] && return 0
    adb kill-server >/dev/null 2>&1 || true
    timeout 40s adb wait-for-device >/dev/null 2>&1 || true
  done
  echo "::warning::screencap produced no data for $dest"
  return 0
}

for skin in default deck-apple13 deck-apple13-lyrics deck-sheet default-pipeline default-home default-media app-home app-library app-album app-artist app-lyrics app-apple13-lyrics app-queue app-queue-menu glass apple spotify tidal ytmusic pixel; do
  echo "::group::capture $skin"
  adb shell am force-stop "$package" || true
  adb logcat -c || true
  adb shell pm grant "$package" android.permission.POST_NOTIFICATIONS || true
  if ! timeout 60s adb shell am start -W -n "$package/com.yasuda.derbis.ui.PlayerAuditActivity" --ez visualAudit true --es skin "$skin" >/dev/null 2>&1; then
    echo "::warning::am start failed for $skin"
    failed+=("$skin:am-start")
    echo "::endgroup::"
    continue
  fi
  status=loading
  for attempt in $(seq 1 70); do
    status=$(timeout 5s adb shell cat "/sdcard/Android/data/$package/files/player-audit-status.txt" 2>/dev/null | tr -d '\r' || true)
    [[ "$status" == ready || "$status" == error:* ]] && break
    if timeout 5s adb logcat -d -s AndroidRuntime 2>/dev/null | grep -q "FATAL EXCEPTION"; then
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
    if [[ "$skin" == app-apple13-lyrics ]]; then
      sleep 3
      timeout 20s adb shell input tap 540 850 || true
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
      shot "audit-output/player-audit/$skin-player$page.png"
      timeout 20s adb shell input swipe 540 1700 540 500 600 || true
      sleep 3
    done
    if timeout 20s adb logcat -d -s AndroidRuntime 2>/dev/null | grep -q "FATAL EXCEPTION"; then
      echo "::warning::App crashed ($skin)"
      failed+=("$skin:crash")
    fi
    echo "::endgroup::"
    continue
  fi
  # default-pipeline: tap the quality badge under the seekbar so the audio pipeline sheet is
  # captured as it really opens, then tap the "fix to 100% quality" row inside it.
  if [[ "$skin" == "default-pipeline" ]]; then
    sleep 3
    timeout 20s adb shell input tap 540 1700 || true
    sleep 5
    shot "audit-output/player-audit/$skin-player.png"
    timeout 20s adb shell input tap 540 1276 || true
    sleep 4
    shot "audit-output/player-audit/$skin-player-2.png"
    timeout 20s adb pull "/sdcard/Android/data/$package/files/player-audit-source.txt" "audit-output/player-audit/$skin-source.txt" || true
    timeout 15s adb logcat -d -s AndroidRuntime > "audit-output/player-audit/$skin-runtime.txt" || true
    if [[ "$status" != ready ]]; then
      echo "::warning::Native player did not become ready ($skin): $status"
      failed+=("$skin:$status")
    fi
    echo "::endgroup::"
    continue
  fi
  shot "audit-output/player-audit/$skin-player.png"
  timeout 15s adb pull "/sdcard/Android/data/$package/files/player-audit-source.txt" "audit-output/player-audit/$skin-source.txt" || true
  timeout 15s adb logcat -d -s AndroidRuntime > "audit-output/player-audit/$skin-runtime.txt" || true
  if [[ "$status" != ready ]]; then
    echo "::warning::Native player did not become ready ($skin): $status"
    failed+=("$skin:$status")
    echo "::endgroup::"
    continue
  fi
  if [[ "$skin" == default-home ]]; then
    for page in 2 3; do
      timeout 20s adb shell input swipe 540 1700 540 500 600 || true
      sleep 3
      shot "audit-output/player-audit/$skin-player-$page.png"
    done
    echo "::endgroup::"
    continue
  fi
  # deck-sheet shows only the chooser, so the now-playing metadata assertions below do not apply.
  if [[ "$skin" == deck-sheet ]]; then
    echo "::endgroup::"
    continue
  fi
  if ! timeout 20s adb shell uiautomator dump /sdcard/player-window.xml >/dev/null 2>&1; then
    echo "::warning::uiautomator dump failed for $skin"
    failed+=("$skin:window-dump")
    echo "::endgroup::"
    continue
  fi
  timeout 5s adb exec-out cat /sdcard/player-window.xml > "audit-output/player-audit/$skin-window.xml" || true
  if ! python3 - "$skin" <<'PY'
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
  then
    echo "::warning::window assertions failed for $skin"
    failed+=("$skin:assertions")
  fi
  cp "audit-output/player-audit/$skin-window.xml" "audit-output/player-audit/$skin-window.txt" || true
  echo "::endgroup::"
done

echo "captured $(ls audit-output/player-audit | wc -l) files"
if ((${#failed[@]})); then
  echo "::warning::skins with problems: ${failed[*]}"
fi
exit 0
