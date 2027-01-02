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
sleep 3
dump_refresh idle
# Drag down from the synthetic list's first row, not the fixed chrome.
python3 - "$dir/idle.xml" <<'PY'
import re,subprocess,sys,xml.etree.ElementTree as E
n=next(n for n in E.parse(sys.argv[1]).iter('node') if n.get('text')=='Fixture row 1')
x0,y0,x1,y1=map(int,re.findall(r'\d+',n.get('bounds')))
output=subprocess.check_output(['adb','shell','wm','size'],text=True)
width,height=map(int,re.findall(r'(\d+)x(\d+)',output)[-1])
x=(x0+x1)//2
y=(y0+y1)//2
end=round(height*.91)
assert end-y > height*.40
subprocess.run(['adb','shell','input','swipe',str(x),str(y),str(x),str(end),'900'],check=True)
PY
# The test request is deliberately long-lived, not dependent on network timing.
for i in $(seq 1 8); do
  adb logcat -d -s CodesignRefreshFixture:I '*:S' > "$dir/request-log.txt"
  if grep -Fq 'request=1' "$dir/request-log.txt"; then break; fi
  sleep 0.5
done
grep -F 'request=1' "$dir/request-log.txt"
dump_refresh busy
python3 - "$dir/idle.xml" "$dir/busy.xml" <<'PY'
import re,sys,xml.etree.ElementTree as E
def bounds(path,label):
    matches=[n for n in E.parse(path).iter('node')
             if n.get('text')==label or n.get('content-desc')==label]
    assert matches, f'Missing "{label}" in {path}'
    return tuple(map(int,re.findall(r'\d+',matches[0].get('bounds'))))
idle,busy=sys.argv[1:3]
assert bounds(idle,'Fixture fixed chrome')==bounds(busy,'Fixture fixed chrome'), 'Floating chrome moved with the list'
assert bounds(busy,'Fixture row 1')[1]>bounds(idle,'Fixture row 1')[1], 'Body did not move for refresh header'
assert bounds(busy,'Fixture refreshing')[1]>bounds(busy,'Fixture fixed chrome')[3], 'Refresh caption behind chrome'
print('Threshold gesture invoked the real shared component, fixed chrome stayed put and its live status cleared it.')
PY
# Verify the *rendered* caption independently from the accessibility proxy.
# The pinned Miuix library draws the real text even on APIs where the original
# offset header's descendants are clipped from UIAutomator's accessibility XML.
python3 .github/scripts/check-refresh-caption.py "$dir/idle.xml" "$dir/busy.png" "$dir/caption.pgm"
if ! command -v tesseract >/dev/null; then
  sudo apt-get update -qq
  sudo apt-get install -y --no-install-recommends tesseract-ocr
fi
tesseract "$dir/caption.pgm" stdout --psm 7 2>"$dir/ocr.log" | tee "$dir/caption.txt"
grep -Fx 'Fixture refreshing' "$dir/caption.txt"
for i in $(seq 1 24); do
  adb logcat -d -s CodesignRefreshFixture:I '*:S' > "$dir/finished-log.txt"
  if grep -Fq 'finished=1' "$dir/finished-log.txt"; then break; fi
  sleep 1
done
grep -F 'finished=1' "$dir/finished-log.txt"
test "$(grep -c 'request=1' "$dir/finished-log.txt")" = 1
! grep -Fq 'request=2' "$dir/finished-log.txt"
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
print('Completion restored idle layout; one request only.')
PY
echo 'Shared Canvas pull-refresh gesture and completion smoke passed.' | tee "$dir/result.txt"
