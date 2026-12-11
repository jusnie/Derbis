#!/usr/bin/env bash
set -euo pipefail
package=com.derbis.app.debug
mkdir -p audit-output/player-audit
trap 'timeout 15s adb logcat -d -s AndroidRuntime > audit-output/crashes.txt || true' EXIT
adb install -r app/build/outputs/apk/debug/app-debug.apk
capture() {
  local name=$1 fixture=$2 width=$3 height=$4 scale=$5
  adb shell wm size "${width}x${height}"
  adb shell wm density 420
  adb shell settings put system font_scale "$scale"
  adb shell am force-stop "$package"
  adb logcat -c
  adb shell am start -W -n "$package/com.yasuda.derbis.ui.PlayerAuditActivity" --ez visualAudit true --es skin spotify --es fixture "$fixture"
  local status=loading
  for attempt in $(seq 1 55); do
    status=$(timeout 5s adb shell cat "/sdcard/Android/data/$package/files/player-audit-status.txt" 2>/dev/null | tr -d '\r' || true)
    [[ "$status" == ready || "$status" == error:* ]] && break
    sleep 2
  done
  # The host signals setContent, not first-frame/image readiness. Allow Coil, insets and
  # measured artwork gaps to settle before inspecting pixels or sending gestures.
  sleep 5
  timeout 15s adb exec-out screencap -p > "audit-output/player-audit/$name-top.png"
  timeout 10s adb pull "/sdcard/Android/data/$package/files/player-audit-source.txt" "audit-output/player-audit/$name-source.txt" || true
  timeout 15s adb logcat -d -s AndroidRuntime > "audit-output/player-audit/$name-runtime.txt"
  if [[ "$status" != ready ]]; then
    echo "::error::Classic native fixture not ready: $name / $status"
    exit 1
  fi
  if [[ "$fixture" != fullscreen* ]]; then
  # Swipe along the page gutter, not over the nested lyrics list.
  local x=$((width - 24)) y1=$((height * 83 / 100)) y2=$((height * 24 / 100))
  adb shell input swipe "$x" "$y1" "$x" "$y2" 700
  # The landscape viewport is shorter than the 300dp lyrics list: a second full
  # swipe would push the card heading offscreen, not improve coverage.
  if ((height > width)); then
    sleep 1
    adb shell input swipe "$x" "$y1" "$x" "$y2" 700
  fi
  sleep 2
  else
    # Top is the upstream four-second auto-hidden state; reveal the transport for
    # a second actual native capture (do not manufacture the visible controls).
    adb shell input tap "$((width - 16))" "$((height / 2))"
    sleep 0.8
  fi
  if [[ "$fixture" == artist ]]; then
    # Artist is below the lyrics, not a second generic action dock.
    adb shell input swipe "$((width - 24))" "$((height * 83 / 100))" "$((width - 24))" "$((height * 24 / 100))" 700
    sleep 2
  fi
  timeout 15s adb exec-out screencap -p > "audit-output/player-audit/$name-lyrics.png"
  # A modal-window focus/auto-hide transition can return a null active root.
  # Retry a fresh XML dump, never accept a stale file from the previous fixture.
  for xml_attempt in 1 2 3 4; do
    adb shell rm -f /sdcard/classic-window.xml
    timeout 20s adb shell uiautomator dump /sdcard/classic-window.xml > "audit-output/player-audit/$name-dump.txt" 2>&1 || true
    timeout 5s adb exec-out cat /sdcard/classic-window.xml > "audit-output/player-audit/$name-window.txt" 2>/dev/null || true
    if python3 -c 'import sys,xml.etree.ElementTree as E; E.parse(sys.argv[1])' "audit-output/player-audit/$name-window.txt" 2>/dev/null; then
      break
    fi
    sleep 1
  done
  python3 - "$name" "$fixture" <<'PY'
import sys
from pathlib import Path
import xml.etree.ElementTree as ET
name, fixture = sys.argv[1:]
base = Path('audit-output/player-audit')
text = (base / f'{name}-runtime.txt').read_text()
assert 'FATAL EXCEPTION' not in text and 'VerifyError' not in text, text
root = ET.fromstring((base / f'{name}-window.txt').read_text())
assert any(n.get('content-desc') for n in root.iter('node')), 'No accessible native controls'
if fixture.startswith('fullscreen'):
    # Word-timed renderer exposes separate Text nodes/merged fragments, not one line string.
    visible_text = ' '.join(n.get('text', '') for n in root.iter('node'))
    assert 'After the Rain' in visible_text, 'Expanded header not visible'
    if fixture.endswith('loading'):
        assert 'Searching for lyrics' in visible_text, 'Expanded loading state missing'
    elif fixture.endswith('empty'):
        assert 'No lyrics for this track' in visible_text, 'Expanded unavailable state missing'
    else:
        assert ('المطر' if fixture.endswith('rich-rtl') else 'morning') in visible_text, 'Expanded lyrics not visible'
        if 'rich' in fixture:
            assert 'Original translation fixture' in visible_text, 'Classic rich translation missing'
elif fixture == 'artist':
    visible_text = ' '.join(n.get('text', '') for n in root.iter('node'))
    assert 'Artists' in visible_text and 'Derbis Studio' in visible_text, 'Classic artist area missing'
    assert 'Original artist fixture' in visible_text, 'Artist metadata panel missing'
else:
    assert any(n.get('text') == 'Lyrics' for n in root.iter('node')), 'Bottom lyrics card not actually visible after scrolling'
print(f'::notice::CLASSIC_CAPTURE {name}: native fixture ready, accessible controls, no logged fatal. Screenshot review still required.')
PY
}
capture spotify-classic-expanded fullscreen 1080 2340 1.0
capture spotify-classic-expanded-rich fullscreen-rich 1080 2340 1.0
capture spotify-classic-expanded-rich-rtl fullscreen-rich-rtl 1080 2340 1.0
capture spotify-classic-expanded-loading fullscreen-loading 1080 2340 1.0
capture spotify-classic-expanded-empty fullscreen-empty 1080 2340 1.0
capture spotify-classic-expanded-unsynced fullscreen-unsynced 1080 2340 1.0
capture spotify-classic-expanded-large fullscreen-long 840 1800 1.5
capture spotify-classic-expanded-wide fullscreen 2340 1080 1.0
capture spotify-classic synced 1080 2340 1.0
capture spotify-classic-loading loading 1080 2340 1.0
capture spotify-classic-empty empty 1080 2340 1.0
capture spotify-classic-unsynced unsynced 1080 2340 1.0
capture spotify-classic-large long 840 1800 1.5
capture spotify-classic-wide synced 2340 1080 1.0

capture spotify-classic-artist artist 1080 2340 1.0
