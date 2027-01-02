#!/usr/bin/env bash
# Only disposable offline API36: install real signed public stable then actual signed candidate.
set -euo pipefail
mkdir -p evidence
export ANDROID_AVD_HOME="$RUNNER_TEMP/music-compat-avd"
mkdir -p "$ANDROID_AVD_HOME"
image="system-images;android-36;google_apis;x86_64"
test -c /dev/kvm
sudo chmod a+rw /dev/kvm
sdkmanager --install emulator "$image"
echo no | avdmanager create avd --force -n "music-stable-36" --package "$image"
avd="$ANDROID_AVD_HOME/music-stable-36.avd"
test -f "$avd/config.ini"
sed -i -E '/^(hw\.lcd\.(width|height|density)|hw\.ramSize)=/d' "$avd/config.ini"
printf '\nhw.lcd.width=720\nhw.lcd.height=1600\nhw.lcd.density=320\nhw.ramSize=2048\n' >> "$avd/config.ini"
nohup "$ANDROID_HOME/emulator/emulator" -avd "music-stable-36" -no-window -no-audio -no-snapshot -no-boot-anim -gpu software -memory 2048 -cores 2 -partition-size 3072 -no-metrics > evidence/emulator.log 2>&1 &
timeout 100s adb wait-for-device
for i in $(seq 1 60); do
  if [[ "$(timeout 10s adb shell getprop sys.boot_completed | tr -d '\r')" = 1 ]]; then break; fi
  if [[ "$i" = 60 ]]; then exit 1; fi
  sleep 3
done
test "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" = 36
adb root
timeout 45s adb wait-for-device
test "$(adb shell id -u | tr -d '\r')" = 0
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
# Keep all account and content traffic blocked, including accidental startup requests.
for cmd in iptables ip6tables; do
  adb shell "$cmd -I OUTPUT 1 ! -o lo -j REJECT"
  adb shell "$cmd -C OUTPUT ! -o lo -j REJECT"
done
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb shell settings put system screen_off_timeout 600000
sha256sum prior/TokiMusic-0.2.2.apk signed/TokiMusic-0.2.3.apk | tee evidence/apks.sha256
serial="$(adb devices | awk '$2=="device" {print $1}')"
[[ "$serial" =~ ^emulator-[0-9]+$ ]]
TOKIMUSIC_RETENTION_STABLE=1 ANDROID_SERIAL="$serial" timeout 220s python3 android/tools/check-test-data-retention.py \
  prior/TokiMusic-0.2.2.apk signed/TokiMusic-0.2.3.apk | tee evidence/upgrade-retention.txt
grep -Fx 'Synthetic update retention passed: 36 -> 37' evidence/upgrade-retention.txt
cat evidence/upgrade-retention.txt >> "$GITHUB_STEP_SUMMARY"
adb logcat -d -v threadtime > evidence/stable-full-logcat.txt
python3 - <<'PYLOG'
from pathlib import Path
s=Path('evidence/stable-full-logcat.txt').read_text()
assert not any('FATAL EXCEPTION' in line and 'com.tokimusic.mobile' in '\n'.join(s.splitlines()[i:i+8]) for i,line in enumerate(s.splitlines())), "Stable app crash during real upgrade"
PYLOG
