#!/usr/bin/env bash
set -euo pipefail
package=com.derbis.app.debug
mkdir -p audit-output/background-playback-audit
capture_pid=
logcat_pid=
collect() {
  if [[ -n "$capture_pid" ]]; then
    kill -INT "$capture_pid" 2>/dev/null || true
    wait "$capture_pid" 2>/dev/null || true
  fi
  if [[ -n "$logcat_pid" ]]; then
    kill "$logcat_pid" 2>/dev/null || true
    wait "$logcat_pid" 2>/dev/null || true
    logcat_pid=
  fi
  timeout 20s adb pull "/sdcard/Android/data/$package/files/background-playback-audit/." audit-output/background-playback-audit/ || true
  timeout 15s adb logcat -d -s AndroidRuntime > audit-output/crashes.txt || true
  timeout 10s adb get-state > audit-output/device-state.txt 2>&1 || true
  free -m >> audit-output/device-state.txt
}
trap collect EXIT
adb shell wm size 720x1560
adb shell wm density 280
adb shell settings put system sound_effects_enabled 0
adb shell settings put system screen_off_timeout 600000
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell pm grant "$package" android.permission.POST_NOTIFICATIONS
adb shell cmd media_session volume --stream 3 --set 10 || true
adb logcat -c
# Stream evidence before starting instrumentation, so it survives a device/ADB disconnect.
adb logcat -v threadtime -s AndroidRuntime ExoPlayerImplInternal ExoPlayerImpl AudioTrack AudioFlinger MediaFocusControl > audit-output/audio-system.log 2>&1 &
logcat_pid=$!
# Estimate device/host wall-clock offset around one adb round trip; do not change device time.
python3 - <<'PYTIME' > audit-output/capture-start-ms.txt
import subprocess, time
before = time.time() * 1000
device = float(subprocess.check_output(['adb', 'shell', 'date', '+%s%3N'], text=True).strip())
after = time.time() * 1000
print(time.time() * 1000 + device - (before + after) / 2)
PYTIME
parec --device=derbis_audit.monitor --format=s16le --rate=48000 --channels=2 --file-format=wav audit-output/emulator-output.wav &
capture_pid=$!
set +e
timeout 360s adb shell am instrument -w -r \
  -e class com.yasuda.derbis.player.BackgroundPlaybackAuditTest \
  "$package.test/androidx.test.runner.AndroidJUnitRunner" > audit-output/background-audit.txt 2>&1
instrument_status=$?
set -e
cat audit-output/background-audit.txt
collect
capture_pid=
# Always analyze completed phases, including when a subsequent source/focus assertion fails.
set +e
python3 .github/scripts/analyze-background-audio.py audit-output
audio_status=$?
set -e
if [[ "$instrument_status" -ne 0 ]]; then
  echo "::error::Native playback audit command failed or timed out (exit=$instrument_status)"
  exit "$instrument_status"
fi
if ! grep -Eq 'OK \(1 test\)' audit-output/background-audit.txt; then
  echo '::error::Native background playback instrumentation did not pass'
  tail -c 5000 audit-output/background-audit.txt | sed 's/^/::error::/'
  exit 1
fi
exit "$audio_status"
