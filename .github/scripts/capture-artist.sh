#!/usr/bin/env bash
# No test APK, AndroidJUnitRunner, or shared test/runtime ABI. Launch the opt-in
# debug activity directly and capture actual emulator pixels through adb.
set -euo pipefail
package=com.derbis.app.debug
mkdir -p audit-output/artist-audit
collect() {
  timeout 15s adb pull /sdcard/Android/data/$package/files/artist-audit-source.txt audit-output/ || true
  timeout 15s adb logcat -d -s AndroidRuntime > audit-output/crashes.txt || true
  timeout 15s adb logcat -d -s ArtistPortrait > audit-output/portrait.txt || true
}
trap collect EXIT
adb shell wm size 1080x2340
adb shell wm density 420
adb shell settings put system font_scale 1.0
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am force-stop "$package"
adb shell am start -W -n "$package/com.yasuda.derbis.ui.ArtistAuditActivity" --ez visualAudit true
status=loading
for attempt in $(seq 1 90); do
  status=$(timeout 5s adb shell run-as "$package" cat files/artist-audit-status.txt 2>/dev/null | tr -d '\r' || true)
  [[ "$status" == ready || "$status" == error:* ]] && break
  sleep 2
done
printf '%s\n' "Direct adb launch, production artist composable, live catalog." "Status: $status" > audit-output/direct-capture.txt
# Wait for bounded catalog portrait lookup as well as album data; a decoded
# YouTube header can be a completely black banner, not a real portrait.
if [[ "$status" == ready ]]; then
  for attempt in $(seq 1 25); do
    if timeout 5s adb logcat -d -s ArtistPortrait | grep -q 'Portrait resolution complete'; then break; fi
    sleep 2
  done
fi
# Capture even on failure, but never report a populated-screen pass on failure.
sleep 8
timeout 15s adb exec-out screencap -p > audit-output/artist-audit/01-artist-top.png
if [[ "$status" != ready ]]; then
  echo "::error::Artist page not ready: $status"
  exit 1
fi
timeout 20s adb shell uiautomator dump /sdcard/artist-chrome.xml >/dev/null
timeout 5s adb exec-out cat /sdcard/artist-chrome.xml > audit-output/chrome-before.xml
adb shell input tap 790 1350
sleep 2
for attempt in $(seq 1 60); do
  selected_status=$(timeout 5s adb shell run-as "$package" cat files/artist-audit-status.txt 2>/dev/null | tr -d '\r' || true)
  [[ "$selected_status" == ready || "$selected_status" == error:* ]] && break
  sleep 2
done
sleep 3
timeout 15s adb exec-out screencap -p > audit-output/artist-audit/03-artist-carousel.png
if [[ "$selected_status" != ready ]]; then
  echo "::error::Selected release not ready: $selected_status"
  exit 1
fi
adb shell input swipe 540 1850 540 600 500
sleep 2
timeout 15s adb exec-out screencap -p > audit-output/artist-audit/02-artist-tracks.png
# The close/options circles must remain at identical screen coordinates after scrolling.
timeout 20s adb shell uiautomator dump /sdcard/artist-chrome.xml >/dev/null
timeout 5s adb exec-out cat /sdcard/artist-chrome.xml > audit-output/chrome-after.xml
python3 .github/scripts/assert-artist-chrome.py audit-output/chrome-before.xml audit-output/chrome-after.xml > audit-output/chrome-bounds.json
# Verify the replacement section on the real screen, not a recreated preview.
ai_visible=false
for attempt in $(seq 1 8); do
  timeout 15s adb shell uiautomator dump /sdcard/artist-window.xml >/dev/null 2>&1 || true
  ui=$(timeout 5s adb shell cat /sdcard/artist-window.xml 2>/dev/null || true)
  if [[ "$ui" == *'text="Derbis AI"'* ]]; then ai_visible=true; break; fi
  adb shell input swipe 540 1850 540 500 650
  sleep 1
done
timeout 15s adb exec-out screencap -p > audit-output/artist-audit/04-derbis-ai.png
if [[ "$ai_visible" != true ]]; then
  echo "::error::Derbis AI replacement was not found in the native screen"
  exit 1
fi
