#!/usr/bin/env bash
set -euo pipefail
# This script is for disposable GitHub runners only.
test "$GITHUB_ACTIONS" = true
mkdir -p shots
export PATH="$ANDROID_HOME/emulator:$ANDROID_HOME/platform-tools:$PATH"
image="system-images;android-34;google_apis;x86_64"
sdkmanager "emulator" "platform-tools" "$image" >/dev/null
sudo chown "$USER" /dev/kvm
echo no | avdmanager create avd -n orbit -k "$image" -d pixel_5 --force
emulator -avd orbit -no-snapshot -no-window -no-audio -no-boot-anim -no-metrics -gpu swiftshader_indirect -camera-back none -camera-front none > build/emulator.log 2>&1 &
pid=$!
trap 'tail -40 build/emulator.log; kill "$pid" 2>/dev/null || true' EXIT
timeout 150 adb wait-for-device
timeout 240 bash -c 'until adb shell getprop sys.boot_completed | grep -q 1; do sleep 2; done'
adb shell input keyevent 82
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0
adb install build/Orbit-test.apk
python3 tests/smoke.py
