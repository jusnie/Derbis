#!/usr/bin/env bash
# Explicit, logged emulator lifecycle so bootstrap failures remain retrievable via the API.
set -euo pipefail
mkdir -p audit-output
exec > >(tee audit-output/emulator-bootstrap.log) 2>&1
export ANDROID_AVD_HOME="$RUNNER_TEMP/derbis-audio-avd"
mkdir -p "$ANDROID_AVD_HOME"
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
emulator_pid=
finish() {
  status=$?
  trap - EXIT
  if [[ -n "$emulator_pid" ]]; then
    timeout 10s adb emu kill || true
    kill "$emulator_pid" 2>/dev/null || true
    # The emulator can acknowledge shutdown but hang in host renderer teardown.
    # Never let an unbounded wait prevent completed native evidence from exporting.
    if ! timeout 15s tail --pid="$emulator_pid" -f /dev/null; then
      echo "::warning::Host emulator shutdown exceeded 15s; terminating the disposable emulator"
      kill -KILL "$emulator_pid" 2>/dev/null || true
    fi
  fi
  if [[ "$status" -ne 0 ]]; then
    echo "::error::Native audit bootstrap/runtime failed (exit=$status); inspect emulator-bootstrap.log"
    tail -n 35 audit-output/emulator-engine.log 2>/dev/null || true
  fi
  exit "$status"
}
trap finish EXIT
free -m
df -h "$RUNNER_TEMP" "$GITHUB_WORKSPACE"
timeout 300s sdkmanager "emulator" "system-images;android-35;google_apis;x86_64"
# Optional pinned renderer is confined to the requesting audit workflow.
if [[ -n "${DERBIS_AUDIT_EMULATOR_BUILD:-}" ]]; then
  [[ "$DERBIS_AUDIT_EMULATOR_BUILD" =~ ^[0-9]+$ ]]
  curl --fail --location --retry 3 "https://dl.google.com/android/repository/emulator-linux_x64-${DERBIS_AUDIT_EMULATOR_BUILD}.zip" -o "$RUNNER_TEMP/derbis-emulator.zip"
  mkdir -p "$RUNNER_TEMP/derbis-pinned-emulator"
  unzip -q -o "$RUNNER_TEMP/derbis-emulator.zip" -d "$RUNNER_TEMP/derbis-pinned-emulator"
  export PATH="$RUNNER_TEMP/derbis-pinned-emulator/emulator:$PATH"
  emulator -version
fi
timeout 60s avdmanager create avd --force --name derbis_audio_audit \
  --package 'system-images;android-35;google_apis;x86_64' --device pixel_2 <<< no
emulator_features=()
if [[ "${DERBIS_AUDIT_DISABLE_VULKAN:-false}" == "true" ]]; then
  emulator_features=(-feature -Vulkan)
fi
emulator -avd derbis_audio_audit -no-window -gpu "${DERBIS_AUDIT_GPU:-swiftshader_indirect}" "${emulator_features[@]}" \
  -no-boot-anim -camera-back none -memory 2048 -cores 2 -no-snapshot \
  > audit-output/emulator-engine.log 2>&1 &
emulator_pid=$!
timeout 180s adb wait-for-device
timeout 180s bash -c 'until [[ $(adb shell getprop sys.boot_completed 2>/dev/null | tr -d "\r") == 1 ]]; do sleep 2; done'
adb shell input keyevent 82
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0
bash "${DERBIS_AUDIT_SCRIPT:-.github/scripts/run-background-playback-audit.sh}"
