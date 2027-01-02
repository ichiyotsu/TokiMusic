#!/usr/bin/env bash
# Offline only, on the disposable compatibility emulator, using synthetic rows.
set -euo pipefail
pkg="$1"
dir=evidence/refresh
mkdir -p "$dir"
fixture="$pkg/com.tokimusic.app.ui.theme.CodesignRefreshFixtureActivity"
adb shell am force-stop "$pkg"
timeout 40s adb shell am start -W -n "$fixture" | tee "$dir/start.txt"
grep -F 'Status: ok' "$dir/start.txt"
dump_refresh() {
  timeout 25s adb shell uiautomator dump /sdcard/music-refresh.xml
  adb exec-out cat /sdcard/music-refresh.xml > "$dir/$1.xml"
  adb exec-out screencap -p > "$dir/$1.png"
}
tap_refresh() {
  python3 - "$dir/$1.xml" "$2" <<'PY'
import re,subprocess,sys,xml.etree.ElementTree as E
n=next(n for n in E.parse(sys.argv[1]).iter('node') if n.get('text')==sys.argv[2])
x0,y0,x1,y1=map(int,re.findall(r'\d+',n.get('bounds')))
subprocess.run(['adb','shell','input','tap',str((x0+x1)//2),str((y0+y1)//2)],check=True)
PY
}
pull_refresh() {
  python3 - "$dir/$1.xml" <<'PY'
import re,subprocess,sys,xml.etree.ElementTree as E
n=next(n for n in E.parse(sys.argv[1]).iter('node') if n.get('text')=='Fixture row 1')
x0,y0,x1,y1=map(int,re.findall(r'\d+',n.get('bounds')))
w,h=map(int,re.findall(r'(\d+)x(\d+)',subprocess.check_output(['adb','shell','wm','size'],text=True))[-1])
x=(x0+x1)//2;y=(y0+y1)//2;end=round(h*.91)
assert end-y > h*.35
subprocess.run(['adb','shell','input','swipe',str(x),str(y),str(x),str(end),'900'],check=True)
PY
}
wait_log() {
  local pattern="$1" file="$2"
  for i in $(seq 1 12); do
    adb logcat -d -s CodesignRefreshFixture:I '*:S' > "$dir/$file"
    if grep -Fq "$pattern" "$dir/$file"; then break; fi
    sleep 0.5
  done
  grep -F "$pattern" "$dir/$file"
}
sleep 3
dump_refresh idle
pull_refresh idle
wait_log 'mode=normal request=1' request-log.txt
sleep 1
dump_refresh busy
python3 - "$dir/idle.xml" "$dir/busy.xml" <<'PY'
import re,sys,xml.etree.ElementTree as E
def bounds(path,label):
    for n in E.parse(path).iter('node'):
        if n.get('text')==label or n.get('content-desc')==label:
            return tuple(map(int,re.findall(r'\d+',n.get('bounds'))))
    raise AssertionError(f'Missing "{label}" in {path}')
idle,busy=sys.argv[1:3]
assert bounds(idle,'Fixture fixed chrome')==bounds(busy,'Fixture fixed chrome')
assert bounds(busy,'Fixture row 1')[1]>bounds(idle,'Fixture row 1')[1]
assert bounds(busy,'Fixture refreshing')[1]>bounds(busy,'Fixture fixed chrome')[3]
PY
# Test.47 froze nested scrolling while refreshing. Verify actual list scroll
# while the synthetic operation is still held; then navigate away and back.
python3 - <<'PY'
import re,subprocess
w,h=map(int,re.findall(r'(\d+)x(\d+)',subprocess.check_output(['adb','shell','wm','size'],text=True))[-1])
subprocess.run(['adb','shell','input','swipe',str(w//2),str(round(h*.8)),str(w//2),str(round(h*.38)),'520'],check=True)
PY
sleep 1
dump_refresh busy-scroll
python3 - "$dir/busy.xml" "$dir/busy-scroll.xml" <<'PY'
import re,sys,xml.etree.ElementTree as E
def bounds(path,label):
    for n in E.parse(path).iter('node'):
        if n.get('text')==label or n.get('content-desc')==label:
            return tuple(map(int,re.findall(r'\d+',n.get('bounds'))))
before,after=sys.argv[1:3]
assert bounds(after,'Fixture refreshing'), 'Refresh finished before scroll test'
first=bounds(before,'Fixture row 1'); moved=bounds(after,'Fixture row 1')
assert first and (moved is None or moved[1] < first[1]-30), 'List was frozen during refresh'
assert bounds(before,'Fixture fixed chrome')==bounds(after,'Fixture fixed chrome')
print('Actual list scrolls during refresh.')
PY
tap_refresh busy-scroll 'Fixture switch'
sleep 1
dump_refresh alternate
grep -Fq 'Fixture alternate page' "$dir/alternate.xml"
tap_refresh alternate 'Fixture switch'
sleep 1
dump_refresh returned
grep -Fq 'Fixture refreshing' "$dir/returned.xml"
pull_refresh returned
sleep 1
dump_refresh busy-returned
wait_log 'mode=normal request=1' repeated-log.txt
! grep -Fq 'mode=normal request=2' "$dir/repeated-log.txt"
tap_refresh busy-returned 'Fixture finish'
wait_log 'mode=normal finished=1 outcome=Succeeded' finished-log.txt
test "$(grep -c 'mode=normal request=1' "$dir/finished-log.txt")" = 1
sleep 1
dump_refresh restored
python3 - "$dir/idle.xml" "$dir/restored.xml" <<'PY'
import sys,xml.etree.ElementTree as E
def lookup(path,label):
    return next((n.get('bounds') for n in E.parse(path).iter('node')
                 if n.get('text')==label or n.get('content-desc')==label),None)
idle,restored=sys.argv[1:3]
assert lookup(idle,'Fixture row 1')==lookup(restored,'Fixture row 1')
assert lookup(idle,'Fixture fixed chrome')==lookup(restored,'Fixture fixed chrome')
assert lookup(restored,'Fixture refreshing') is None
print('Restored idle after navigation; one request only.')
PY
pull_refresh restored
wait_log 'mode=normal finished=2 outcome=Failed' failure-log.txt
sleep 1
dump_refresh failure-restored
! grep -Fq 'Fixture refreshing' "$dir/failure-restored.xml"
grep -Fq 'Fixture row 1' "$dir/failure-restored.xml"
# Verify actual rendered caption independently from accessibility.
python3 .github/scripts/check-refresh-caption.py "$dir/idle.xml" "$dir/busy.png" "$dir/caption.pgm"
if ! command -v tesseract >/dev/null; then
  sudo apt-get update -qq
  sudo apt-get install -y --no-install-recommends tesseract-ocr
fi
tesseract "$dir/caption.pgm" stdout --psm 7 2>"$dir/ocr.log" | tee "$dir/caption.txt"
grep -Fx 'Fixture refreshing' "$dir/caption.txt"

# Actual timeout and retry on API36; JVM coordinator tests verify all terminal
# paths in the same production class used by every Android API.
if [[ "${API:-}" = 36 ]]; then
  adb shell am force-stop "$pkg"
  timeout 40s adb shell am start -W -n "$fixture" --ez timeoutFixture true | tee "$dir/timeout-start.txt"
  grep -F 'Status: ok' "$dir/timeout-start.txt"
  sleep 2
  dump_refresh timeout-idle
  pull_refresh timeout-idle
  wait_log 'mode=timeout finished=1 outcome=TimedOut' timeout-log.txt
  grep -F 'mode=timeout invalidated=1' "$dir/timeout-log.txt"
  sleep 1
  dump_refresh timeout-restored
  grep -Fq 'Fixture row 1' "$dir/timeout-restored.xml"
  ! grep -Fq 'Fixture refreshing' "$dir/timeout-restored.xml"
  pull_refresh timeout-restored
  wait_log 'mode=timeout finished=2 outcome=Succeeded' timeout-retry-log.txt
fi
echo 'Native refresh: real scroll, navigation, repeated pull, failure, timeout and idle recovery passed.' | tee "$dir/result.txt"
