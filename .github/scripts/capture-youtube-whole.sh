#!/usr/bin/env bash
set -euo pipefail
mkdir -p audit-output/player-audit
trap 'timeout 15s adb logcat -d -s AndroidRuntime > audit-output/crashes.txt || true' EXIT
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell pm disable-user --user 0 com.google.android.apps.nexuslauncher > audit-output/player-audit/emulator-launcher.txt
adb shell am force-stop com.google.android.apps.nexuslauncher
python3 .github/scripts/capture-youtube-whole.py
