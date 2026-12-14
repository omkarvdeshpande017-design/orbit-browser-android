#!/usr/bin/env bash
set -euo pipefail
# This script is for disposable GitHub runners only.
test "$GITHUB_ACTIONS" = true
mkdir -p shots
export PATH="$ANDROID_HOME/emulator:$ANDROID_HOME/platform-tools:$PATH"
image="system-images;android-34;google_apis;x86_64"
sdkmanager "emulator" "platform-tools" "$image" >/dev/null
sudo chown "$USER" /dev/kvm
# Point avdmanager and emulator at one runner-local AVD registry.
export ANDROID_USER_HOME="$RUNNER_TEMP/orbit-android"
export ANDROID_EMULATOR_HOME="$ANDROID_USER_HOME"
export ANDROID_AVD_HOME="$ANDROID_USER_HOME/avd"
mkdir -p "$ANDROID_AVD_HOME"
avd="$ANDROID_AVD_HOME/orbit.avd"
echo no | avdmanager create avd -n orbit -k "$image" -p "$avd" -d pixel_5 --force
test -s "$avd/config.ini"
if [ ! -f "$ANDROID_AVD_HOME/orbit.ini" ]; then
  printf 'avd.ini.encoding=UTF-8\npath=%s\ntarget=android-34\n' "$avd" > "$ANDROID_AVD_HOME/orbit.ini"
fi
emulator -list-avds | grep -x orbit
adb start-server
emulator -avd orbit -no-snapshot -no-window -no-audio -no-boot-anim -no-metrics -gpu swiftshader_indirect -camera-back none -camera-front none > build/emulator.log 2>&1 &
pid=$!
trap 'tail -5 build/emulator.log; kill "$pid" 2>/dev/null || true' EXIT
for attempt in {1..75}; do
  kill -0 "$pid" || exit 1
  if adb get-state 2>/dev/null | grep -q device; then break; fi
  sleep 2
done
adb get-state
timeout 240 bash -c 'until adb shell getprop sys.boot_completed | grep -q 1; do sleep 2; done'
adb shell input keyevent 82
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0
adb install --no-incremental build/Orbit-test.apk
adb shell wm dismiss-keyguard
sleep 5
python3 tests/smoke.py
