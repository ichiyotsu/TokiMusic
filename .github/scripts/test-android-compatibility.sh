#!/usr/bin/env bash
# Device-only offline smoke: actual launcher and production SettingsPage from the debug APK.
# No accounts, online music, or private data; Android 37 may lack an emulator image.
set -euo pipefail
mkdir -p evidence
export ANDROID_AVD_HOME="$RUNNER_TEMP/music-compat-avd"
mkdir -p "$ANDROID_AVD_HOME"
image="system-images;android-$API;google_apis;x86_64"
if [[ "$API" = 37 ]]; then
  sdkmanager --list > evidence/sdk-images.txt
  if ! grep -Fq "$image " evidence/sdk-images.txt && ! grep -Fq "$image|" evidence/sdk-images.txt; then
    echo 'API 37 Google APIs x86_64 emulator image was unavailable; no device claim for Android 17.' | tee evidence/unavailable.txt
    echo 'API 37 emulator image unavailable; compile-time support only.' >> "$GITHUB_STEP_SUMMARY"
    exit 0
  fi
fi
test -c /dev/kvm
sudo chmod a+rw /dev/kvm
sdkmanager --install emulator "$image"
echo no | avdmanager create avd --force -n "music-compat-$API" --package "$image"
avd="$ANDROID_AVD_HOME/music-compat-$API.avd"
test -f "$avd/config.ini"
sed -i -E '/^(hw\.lcd\.(width|height|density)|hw\.ramSize)=/d' "$avd/config.ini"
printf '\nhw.lcd.width=720\nhw.lcd.height=1600\nhw.lcd.density=320\nhw.ramSize=2048\n' >> "$avd/config.ini"
nohup "$ANDROID_HOME/emulator/emulator" -avd "music-compat-$API" -no-window -no-audio -no-snapshot -no-boot-anim -gpu software -memory 2048 -cores 2 -partition-size 3072 -no-metrics > evidence/emulator.log 2>&1 &
timeout 100s adb wait-for-device
for i in $(seq 1 60); do
  if [[ "$(timeout 10s adb shell getprop sys.boot_completed | tr -d '\r')" = 1 ]]; then break; fi
  if [[ "$i" = 60 ]]; then exit 1; fi
  sleep 3
done
test "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" = "$API"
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
sha256sum apk/app-debug.apk | tee evidence/apk.sha256
# Test real in-place upgrade from Test.46 on a clean, offline disposable emulator.
# Both APKs were built on the same runner with the same debug signing key.
if [[ "$API" = 36 && "${STABLE_CANDIDATE:-0}" != 1 ]]; then
  test -f prior-debug/app-debug.apk
  serial="$(adb devices | awk '$2=="device" {print $1}')"
  [[ "$serial" =~ ^emulator-[0-9]+$ ]]
  ANDROID_SERIAL="$serial" timeout 180s python3 android/tools/check-test-data-retention.py \
    prior-debug/app-debug.apk apk/app-debug.apk | tee evidence/upgrade-retention.txt
  cat evidence/upgrade-retention.txt >> "$GITHUB_STEP_SUMMARY"
  # The upgrade gate refused any pre-existing install and only installed synthetic data.
  # Remove this disposable fixture so the ordinary cold-launch smoke starts clean.
  adb -s "$serial" uninstall com.tokimusic.test.next | tee evidence/upgrade-fixture-cleanup.txt
  grep -Fx Success evidence/upgrade-fixture-cleanup.txt
fi
timeout 45s adb install apk/app-debug.apk
pkg=$("$ANDROID_HOME/build-tools/37.0.0/aapt" dump badging apk/app-debug.apk | awk -F "\x27" '/^package:/ {print $2}')
test "$pkg" = "${EXPECTED_PACKAGE:-com.tokimusic.test.next}"
if ((API < 33)); then
  adb shell pm grant "$pkg" android.permission.READ_EXTERNAL_STORAGE
else
  adb shell pm grant "$pkg" android.permission.READ_MEDIA_AUDIO
fi
adb shell dumpsys package "$pkg" > evidence/package.txt
# Real launcher startup; this also exercises Application/player initialization.
timeout 40s adb shell am start -W -n "$pkg/com.tokimusic.app.MainActivity" | tee evidence/launcher-start.txt
grep -F 'Status: ok' evidence/launcher-start.txt
sleep 5
adb shell pidof "$pkg" | tee evidence/pid.txt
test -s evidence/pid.txt
adb exec-out screencap -p > evidence/launcher.png

fixture="$pkg/com.tokimusic.app.ui.theme.CodesignRendererFixtureActivity"
dump() {
  timeout 25s adb shell uiautomator dump /sdcard/music-compat.xml
  adb exec-out cat /sdcard/music-compat.xml > "evidence/$1.xml"
  adb exec-out screencap -p > "evidence/$1.png"
}
tap_label() {
  python3 - "$@" <<'PY'
import re, subprocess, sys, xml.etree.ElementTree as E
path, *labels = sys.argv[1:]
nodes = list(E.parse(path).iter('node'))
for node in nodes:
    label = node.get('text', '').strip()
    if any(label == x or label.startswith(x+',') for x in labels):
        x0,y0,x1,y1=map(int,re.findall(r'\d+',node.get('bounds')))
        subprocess.run(['adb','shell','input','tap',str((x0+x1)//2),str((y0+y1)//2)],check=True)
        break
else:
    raise AssertionError('Label not found: ' + ', '.join(labels))
PY
}
assert_label() {
  python3 - "$@" <<'PY'
import sys, xml.etree.ElementTree as E
path, *labels = sys.argv[1:]
text=' '.join(n.get('text','') for n in E.parse(path).iter('node'))
print(text)
assert any(x in text for x in labels), 'Missing one of: ' + ', '.join(labels)
PY
}
adb shell am force-stop "$pkg"
timeout 40s adb shell am start -W -n "$fixture" --ez settings true | tee evidence/settings-start.txt
grep -F 'Status: ok' evidence/settings-start.txt
sleep 4
dump settings
assert_label evidence/settings.xml Playback 播放 再生
tap_label evidence/settings.xml Design 设计 設計 デザイン
sleep 3
dump design
assert_label evidence/design.xml Appearance 外观模式 外觀模式 表示モード
adb shell input keyevent KEYCODE_BACK
sleep 3
dump settings-return
assert_label evidence/settings-return.xml Playback 播放 再生
tap_label evidence/settings-return.xml General 通用 一般
sleep 3
dump general
assert_label evidence/general.xml Language 语言 語言 言語

if ((API < 33)); then
  # Exercise the real app language selection and the API 31 legacy Activity context.
  tap_label evidence/general.xml Language 语言 語言 言語
  sleep 2
  dump language-menu
  tap_label evidence/language-menu.xml 日本語
  sleep 4
  dump localized
  assert_label evidence/localized.xml マイページ デザイン 一般
  adb shell am force-stop "$pkg"
  timeout 40s adb shell am start -W -n "$fixture" --ez settings true
  sleep 4
  dump locale-persisted
  assert_label evidence/locale-persisted.xml マイページ デザイン 一般
fi
adb shell am force-stop "$pkg"
timeout 40s adb shell am start -W -n "$fixture" --ei preset 50 | tee evidence/blur-start.txt
grep -F 'Status: ok' evidence/blur-start.txt
sleep 4
dump renderer
# Synthetic red/blue stripes give a real pixel check that the top RenderEffect
# fallback and newer native shader both blur; outside the bottom capsules remains sharp.
python3 - <<'PY'
from pathlib import Path
from statistics import pstdev
from struct import unpack
import zlib
# adb screencap emits a non-interlaced, 8-bit RGB/RGBA PNG. Decode only
# the three needed rows, using the standard library instead of assuming Pillow.
png=Path('evidence/renderer.png').read_bytes()
assert png[:8]==b'\x89PNG\r\n\x1a\n'
i=8; chunks=[]
while i+12<=len(png):
    n,kind=unpack('>I4s',png[i:i+8]); data=png[i+8:i+8+n]; i+=n+12
    if kind==b'IHDR':
        w,h,bits,color,compression,filtering,interlace=unpack('>IIBBBBB',data)
        assert bits==8 and color in (2,6) and interlace==0 and compression==filtering==0
    elif kind==b'IDAT':
        chunks.append(data)
    elif kind==b'IEND':
        break
channels=3 if color==2 else 4
stride=w*channels
raw=zlib.decompress(b''.join(chunks))
assert len(raw)==h*(stride+1)
targets={int(h*.40),int(h*.06),int(h*.93)}
rows={}; prev=bytearray(stride)
def paeth(a,b,c):
    p=a+b-c
    pa,pb,pc=abs(p-a),abs(p-b),abs(p-c)
    return a if pa<=pb and pa<=pc else b if pb<=pc else c
for y in range(max(targets)+1):
    start=y*(stride+1); f=raw[start]; row=bytearray(raw[start+1:start+1+stride])
    assert f in (0,1,2,3,4)
    if f:
        for x in range(stride):
            a=row[x-channels] if x>=channels else 0
            b=prev[x]
            c=prev[x-channels] if x>=channels else 0
            r=a if f==1 else b if f==2 else (a+b)//2 if f==3 else paeth(a,b,c)
            row[x]=(row[x]+r)&255
    if y in targets:
        rows[y]=row
    prev=row
def contrast(y,x0,x1):
    row=rows[y]
    return pstdev(row[x*channels]-row[x*channels+2] for x in range(x0,x1))
base=contrast(int(h*.40),int(w*.15),int(w*.85))
top=contrast(int(h*.06),int(w*.15),int(w*.85))
outside=(contrast(int(h*.93),8,int(w*.08))+contrast(int(h*.93),int(w*.92),w-8))/2
print(f'base={base:.2f} top={top:.2f} outside={outside:.2f}')
assert base>100, 'Missing synthetic stripes'
assert top<base*.8, 'Top chrome did not sufficiently blur'
assert outside>base*.60, 'Unexpected full-width bottom veil'
PY
# Exercise real Miuix pull/refresh/completion through the production adapter.
bash .github/scripts/test-refresh-gesture.sh "$pkg"
# Production library wallpaper smoke uses a synthetic image only.
if [[ "$API" = 36 ]]; then
  source .github/scripts/test-library-wallpaper.sh
fi
adb logcat -d -v threadtime > evidence/full-logcat.txt
# Fatal java errors from this package (including missing API methods/classes) are a failure.
python3 - <<'PY'
from pathlib import Path
import re
s=Path('evidence/full-logcat.txt').read_text(errors='replace')
assert not re.search(r'FATAL EXCEPTION:[^\n]*\n[^\n]*Process: com\.tokimusic\.test\.next(?:,|\s)', s), 'App fatal exception in offline smoke'
PY
echo "API $API launcher, settings, detail navigation, media permission and synthetic renderer smoke passed." | tee evidence/result.txt
cat evidence/result.txt >> "$GITHUB_STEP_SUMMARY"
