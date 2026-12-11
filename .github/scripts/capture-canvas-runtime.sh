#!/usr/bin/env bash
# Native rendering only: generated local assets, never represented as live provider results.
set -euo pipefail
package=com.derbis.app.debug
out=audit-output/player-audit
mkdir -p "$out" "$RUNNER_TEMP/canvas-fixture"
trap 'timeout 15s adb logcat -d -s AndroidRuntime > audit-output/crashes.txt || true' EXIT
ffmpeg -hide_banner -loglevel error -y -f lavfi -i 'testsrc2=size=360x640:rate=24:duration=6' -an -c:v libx264 -preset ultrafast -crf 25 -pix_fmt yuv420p -movflags +faststart "$RUNNER_TEMP/canvas-fixture/portrait.mp4"
ffmpeg -hide_banner -loglevel error -y -f lavfi -i 'testsrc2=size=360x360:rate=24:duration=6' -an -c:v libx264 -preset ultrafast -crf 25 -pix_fmt yuv420p -g 48 -hls_time 2 -hls_list_size 0 -hls_segment_filename "$RUNNER_TEMP/canvas-fixture/square-%02d.ts" "$RUNNER_TEMP/canvas-fixture/square.m3u8"
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell pm clear "$package"
# Scoped-storage directories must be created by their owning app, not shell.
adb shell am start -W -n "$package/com.yasuda.derbis.ui.PlayerAuditActivity" --ez visualAudit true --es skin spotify --es fixture synced
for attempt in $(seq 1 55); do
  bootstrap_status=$(timeout 5s adb shell cat "/sdcard/Android/data/$package/files/player-audit-status.txt" 2>/dev/null | tr -d '\r' || true)
  [[ "$bootstrap_status" == ready ]] && break
  sleep 2
done
[[ "$bootstrap_status" == ready ]] || { echo "::error::Cannot initialize app-owned Canvas fixture directory"; exit 1; }
adb shell am force-stop "$package"
adb push "$RUNNER_TEMP/canvas-fixture/." "/sdcard/Android/data/$package/files/motion-audit/"
adb shell wm size 1080x2340
adb shell wm density 420
adb shell settings put system font_scale 1.0
adb shell settings put global animator_duration_scale 1
adb shell dumpsys connectivity > "$out/canvas-network.txt"

# Restrict diagnostics to the app; a full system dump on a just-booted emulator
# can overflow/disconnect while Play Services floods its buffers.
app_log() {
  local destination=$1 pid
  pid=$(timeout 5s adb shell pidof -s "$package" | tr -d '\r')
  [[ -n "$pid" ]] || { echo "::error::Canvas app process missing"; return 1; }
  for log_attempt in 1 2 3; do
    if timeout 15s adb logcat -d --pid="$pid" > "$destination" 2> "$out/canvas-logcat-error.txt"; then return 0; fi
    sleep 1
  done
  echo "::error::Cannot retrieve Canvas runtime log"
  return 1
}
# Reject app ANRs; only dismiss a known emulator launcher ANR, saving its evidence.
# A launcher dialog can dim/freeze our surface even after Media3 decoded a frame.
guard_system_dialogs() {
  local mode=$1 action
  for dialog_attempt in 1 2 3; do
    timeout 15s adb shell uiautomator dump /sdcard/canvas-audit-window.xml >/dev/null
    timeout 5s adb exec-out cat /sdcard/canvas-audit-window.xml > "$out/$mode-window.txt"
    action=$(python3 - "$out/$mode-window.txt" <<'PYDIALOG'
import sys,re,xml.etree.ElementTree as E
root=E.parse(sys.argv[1]).getroot()
texts=' '.join(n.get('text','') for n in root.iter('node'))
if 'responding' in texts or 'keeps stopping' in texts:
    assert 'Pixel Launcher' in texts, 'Application error dialog: '+texts
    close=next(n for n in root.iter('node') if n.get('text')=='Close app')
    x1,y1,x2,y2=map(int,re.findall(r'\d+',close.get('bounds')))
    print((x1+x2)//2,(y1+y2)//2)
PYDIALOG
)
    if [[ -z "$action" ]]; then return 0; fi
    cp "$out/$mode-window.txt" "$out/$mode-launcher-anr.txt"
    echo "Known emulator Pixel Launcher ANR: close launcher, never suppress an app ANR"
    adb shell input tap $action
    sleep 3
  done
  echo "::error::Persistent emulator dialog"
  return 1
}
capture() {
  local mode=$1
  adb shell am force-stop "$package"
  adb logcat -c
  adb shell am start -W -n "$package/com.yasuda.derbis.ui.PlayerAuditActivity" --ez visualAudit true --es skin spotify --es fixture "$mode"
  local status=loading
  for attempt in $(seq 1 55); do
    status=$(timeout 5s adb shell cat "/sdcard/Android/data/$package/files/player-audit-status.txt" 2>/dev/null | tr -d '\r' || true)
    [[ "$status" == ready || "$status" == error:* ]] && break
    sleep 2
  done
  [[ "$status" == ready ]] || { echo "::error::Canvas fixture failed: $mode $status"; exit 1; }
  sleep 3
  timeout 10s adb pull "/sdcard/Android/data/$package/files/player-audit-source.txt" "$out/$mode-source.txt"
  if [[ "$mode" == canvas || "$mode" == canvas-hls ]]; then
    for attempt in $(seq 1 20); do
      app_log "$out/$mode-runtime.txt"
      grep -q 'Canvas player FIRST_FRAME' "$out/$mode-runtime.txt" && break
      sleep 1
    done
    grep -q 'Canvas player FIRST_FRAME' "$out/$mode-runtime.txt" || { echo "::error::No native first frame: $mode"; exit 1; }
  elif [[ "$mode" == canvas-invalid ]]; then
    sleep 12
  fi
  guard_system_dialogs "$mode"
  # Avoid measuring the initial cover/video crossfade as evidence of continued animation.
  sleep 3
  timeout 15s adb exec-out screencap -p > "$out/$mode-frame-a.png"
  sleep 1.3
  timeout 15s adb exec-out screencap -p > "$out/$mode-frame-b.png"
  app_log "$out/$mode-runtime.txt"
  timeout 10s adb pull "/sdcard/Android/data/$package/files/player-audit-source.txt" "$out/$mode-source.txt"
  python3 - "$mode" <<'PY'
import sys
from pathlib import Path
from PIL import Image, ImageChops, ImageStat
mode = sys.argv[1]
p = Path('audit-output/player-audit')
log = (p / f'{mode}-runtime.txt').read_text(errors='replace')
assert 'FATAL EXCEPTION' not in log and 'VerifyError' not in log, f'Native crash in {mode}'
source = (p / f'{mode}-source.txt').read_text()
assert 'NOT a live provider match' in source
# Center of portrait Canvas / square hero, excluding status bar, lyric text and controls.
a = Image.open(p / f'{mode}-frame-a.png').convert('RGB').crop((220, 380, 860, 780))
b = Image.open(p / f'{mode}-frame-b.png').convert('RGB').crop((220, 380, 860, 780))
delta = sum(ImageStat.Stat(ImageChops.difference(a, b)).mean) / 3
variation = sum(ImageStat.Stat(a).stddev) / 3
if mode in ('canvas', 'canvas-hls'):
    assert 'Canvas player FIRST_FRAME' in log, 'No first decoded native frame'
    assert 'Canvas player ERROR' not in log, 'Decoder/player error'
    assert delta > 2.0, f'Video surface static: mean pixel delta={delta}'
    assert variation > 12.0, f'Video appears blank: stddev={variation}'
    strong_colours = sum(max(rgb)-min(rgb) > 70 for rgb in a.getdata()) / (a.width*a.height)
    assert strong_colours > 0.05, f'Generated video pattern not actually visible: ratio={strong_colours}'
elif mode == 'canvas-invalid':
    assert 'Canvas player ERROR' in log, 'Invalid asset did not exercise error callback'
    assert 'Canvas player FIRST_FRAME' not in log, 'Invalid asset unexpectedly rendered'
    assert delta < 1.0, f'Fallback not static: {delta}'
else:
    assert 'Canvas player PREPARE' not in log, f'Decoder started despite {mode} gate'
    assert delta < 1.0, f'Static fallback unexpectedly moving: {delta}'
assert variation > 2.0, f'Blank artwork/fallback: {variation}'
result = f'{mode}: PASS firstFrame={"Canvas player FIRST_FRAME" in log} meanFrameDelta={delta:.3f} surfaceStddev={variation:.3f}\n'
(p / f'{mode}-result.txt').write_text(result)
print('::notice::CANVAS_RUNTIME ' + result.strip())
PY
  if [[ "$mode" == canvas ]]; then
    # Record actual native frames, not an interpolated/generated mock animation.
    timeout 15s adb shell screenrecord --bit-rate 1000000 --time-limit 6 /sdcard/canvas-runtime.mp4
    timeout 10s adb pull /sdcard/canvas-runtime.mp4 "$out/canvas-runtime.mp4"
    adb shell input keyevent KEYCODE_HOME
    sleep 3
    app_log "$out/canvas-background.txt"
    # Reuse the activity instance after Home, testing its real lifecycle observer.
    adb shell am start -W --activity-single-top -n "$package/com.yasuda.derbis.ui.PlayerAuditActivity"
    sleep 5
    app_log "$out/canvas-resumed.txt"
    python3 - <<'PY'
from pathlib import Path
p = Path('audit-output/player-audit')
bg = (p / 'canvas-background.txt').read_text(errors='replace')
after = (p / 'canvas-resumed.txt').read_text(errors='replace')
assert 'lifecycle=false' in bg, 'Canvas did not close lifecycle gate in background'
assert after.count('Canvas player FIRST_FRAME') > bg.count('Canvas player FIRST_FRAME'), 'No fresh decoded frame on resume'
assert 'FATAL EXCEPTION' not in after
(p / 'canvas-lifecycle-result.txt').write_text('PASS: background gate closes and resume renders a fresh first frame.\n')
print('::notice::CANVAS_RUNTIME lifecycle: background gate closed, fresh native frame after resume')
PY
  fi
}
capture canvas
capture canvas-hls
capture canvas-disabled
capture canvas-lite
capture canvas-missing
capture canvas-invalid
cat "$out/"canvas*-result.txt > "$out/canvas-summary.txt"
cat "$out/canvas-summary.txt"
