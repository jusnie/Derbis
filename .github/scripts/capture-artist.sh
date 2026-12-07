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
# Capture even on failure, but never report a populated-screen pass on failure.
sleep 8
timeout 15s adb exec-out screencap -p > audit-output/artist-audit/01-artist-top.png
if [[ "$status" != ready ]]; then
  echo "::error::Artist page not ready: $status"
  exit 1
fi
adb shell input swipe 540 1850 540 600 500
sleep 2
timeout 15s adb exec-out screencap -p > audit-output/artist-audit/02-artist-tracks.png
