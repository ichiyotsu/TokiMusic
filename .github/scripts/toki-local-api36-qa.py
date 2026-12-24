#!/usr/bin/env python3
"""Disposable Android 16 UI audit. Fixtures are digital silence, not music or audible generated content."""
import json, pathlib, re, subprocess, sys, time, xml.etree.ElementTree as E
out=pathlib.Path("evidence");out.mkdir(exist_ok=True)
pkg="com.tokimusic.test.next"
report={"sources_off":False,"media_scan":False,"local_playback":False,"media_sidecar_visible":False,"saf_import":False,"saf_sidecar_exact":False,"saf_playback":False,"saf_lyrics_visible":False}
def adb(*args,check=True):
    p=subprocess.run(["adb",*args],stdout=subprocess.PIPE,stderr=subprocess.STDOUT,check=check,timeout=28)
    return p.stdout.decode("utf-8","replace")
def shell(*a,check=True): return adb("shell",*a,check=check)
def log(name,txt): (out/(name+".txt")).write_text(txt)
def snap(name):
    print("UI stage:",name,flush=True)
    report["last_stage"]=name
    (out/"result-progress.json").write_text(json.dumps(report,ensure_ascii=False,indent=2))
    # Capture first, so actual visible evidence remains even if UIAutomation is unavailable.
    for i in range(3):
        dump="";xml=""
        try:
            png=subprocess.check_output(["adb","exec-out","screencap","-p"],timeout=12)
            if png.startswith(b"\x89PNG"): (out/(name+".png")).write_bytes(png)
            shell("rm","-f","/sdcard/tokiqa.xml",check=False)
            dump=shell("timeout","18","uiautomator","dump","--compressed","/sdcard/tokiqa.xml",check=False)
            xml=adb("exec-out","cat","/sdcard/tokiqa.xml",check=False)
            root=E.fromstring(xml)
            if root.tag!="hierarchy" or not list(root.iter("node")):raise ValueError("empty hierarchy")
            (out/(name+".xml")).write_text(xml)
            return root
        except (E.ParseError,ValueError,subprocess.TimeoutExpired,subprocess.CalledProcessError) as e:
            log(name+"-dump-retry-"+str(i),str(e)+"\n"+dump+"\n"+xml)
            time.sleep(2)
    raise RuntimeError("No valid UIAutomator tree for "+name)
def values(n):
    return [v.strip().casefold() for v in (n.get("text",""),n.get("content-desc","")) if v.strip()]
def label(n):return " | ".join(values(n))
def bounds(n):
    p=list(map(int,re.findall(r"\d+",n.get("bounds",""))))
    return p if len(p)==4 and p[2]>p[0] and p[3]>p[1] else None
def candidates(root, labels, contains=False, match=None):
    labels=[x.casefold() for x in labels]
    return [n for n in root.iter("node") if bounds(n) and (match is None or match(n)) and any((k in v if contains else k==v) for k in labels for v in values(n))]
def click(node):
    x,y,X,Y=bounds(node);shell("input","tap",str((x+X)//2),str((y+Y)//2));time.sleep(1.6)
def tap(root,labels,contains=False,last=False,match=None):
    xs=candidates(root,labels,contains,match)
    if not xs:return False
    click(xs[-1] if last else xs[0]);return True
def require_tap(root,labels,where,contains=False,last=False):
    if not tap(root,labels,contains,last):raise RuntimeError("Missing "+where+"; labels="+str(labels))
def swipe(root,down=True):
    size=shell("wm","size")
    w,h=map(int,re.findall(r"(\d+)x(\d+)",size)[-1])
    a,b=(int(h*.80),int(h*.32)) if down else (int(h*.32),int(h*.80))
    shell("input","swipe",str(w//2),str(a),str(w//2),str(b),"450");time.sleep(1.3)
def locate(root,labels,name,contains=False,tries=4):
    for i in range(tries+1):
        if candidates(root,labels,contains):return root
        if i<tries:swipe(root);root=snap(name+"-scroll-"+str(i))
    return root
def back():shell("input","keyevent","4");time.sleep(1.4)
def prefs(file):
    raw=shell("run-as",pkg,"cat","shared_prefs/"+file+".xml",check=False)
    try:return E.fromstring(raw)
    except E.ParseError:return None
def source_flags():
    root=prefs("tokimusic_settings")
    if root is None: return {}
    d={n.get("name"):n.get("value") for n in root if n.tag=="boolean" and n.get("name") in ("netease_enabled","qq_enabled")}
    return {"netease_enabled":d.get("netease_enabled","true"),"qq_enabled":d.get("qq_enabled","false")}
def tracks():
    r=prefs("tokimusic_local_library")
    if r is None:return []
    try:arr=json.loads(next(n.text for n in r if n.get("name")=="tracks"))
    except Exception:return []
    # Only our generated test names/whitelisted fields, no account/prefs dump.
    return [{k:t.get(k) for k in ("title","uri","durationMs","format","lyric","originSource")} for t in arr if "TokiLocalQA-" in str(t.get("title","")) or "TokiLocalQA-" in str(t.get("uri",""))]
def capture_tracks():
    ts=tracks()
    (out/"local-qa-tracks.json").write_text(json.dumps(ts,ensure_ascii=False,indent=2))
    return ts
def find_track(ts,name,saf=False):
    for t in ts:
        if name.casefold() not in (str(t.get("title",""))+" "+str(t.get("uri",""))).casefold():continue
        if saf and "com.android.externalstorage.documents" not in str(t.get("uri","")):continue
        return t
    return None
def go_library(root,name):
    if not tap(root,["Library","媒体库","资料库","Music library"]):
        back();root=snap(name+"-back")
        require_tap(root,["Library","媒体库","资料库","Music library"],"Library")
    return snap(name+"-library")
def go_local(root,name):
    root=go_library(root,name)
    root=locate(root,["Local","本地"],name+"-local")
    require_tap(root,["Local","本地"],"local Library")
    return snap(name+"-local-page")
def open_player(root,title,name):
    # Mini-player title is in the bottom strip. Do not claim expansion on tapping a list row.
    size=shell("wm","size")
    h=int(re.findall(r"(\d+)x(\d+)",size)[-1][1])
    xs=candidates(root,[title],True,lambda n:bounds(n)[1]>=h*.63)
    if xs:click(max(xs,key=lambda n:bounds(n)[1]));return snap(name+"-player")
    if tap(root,["打开播放器","Open player","展开播放器","Expand player"]):return snap(name+"-player")
    return root
def media_session(name,title):
    text=shell("dumpsys","media_session",check=False)
    log(name+"-media-session",text)
    # Only a state=3 (playing) within the actual app package session counts.
    chunks=re.split(r"(?m)^\s*Session #\d+:|(?m:^\s*SessionRecord\{)",text)
    candidates=[c for c in chunks if pkg in c and title.casefold() in c.casefold()]
    play=any(re.search(r"state=PlaybackState\s*\{state=3\b|state=3,\s*position=",c) for c in candidates)
    return play,text
def show_lyrics(root,name):
    if tap(root,["Lyrics","歌词"]):return snap(name+"-lyrics")
    if tap(root,["More","更多"]):
        root=snap(name+"-more")
        if tap(root,["Lyrics","歌词"]):return snap(name+"-lyrics")
    return root
def has_line(root,prefix):
    return any(prefix.casefold() in v for n in root.iter("node") for v in values(n))
def play_fixture(root,title,prefix,saf=False):
    root=locate(root,[title],prefix,True)
    if not tap(root,[title],True):raise RuntimeError("Track not visible "+title)
    root=snap(prefix+"-selected")
    p1,_=media_session(prefix+"-p1",title)
    time.sleep(3)
    root=open_player(root,title,prefix)
    p2,_=media_session(prefix+"-p2",title)
    # PlaybackButton's localized pause affordance is direct UI corroboration.
    pause=bool(candidates(root,["Pause","暂停"],False))
    report["saf_playback" if saf else "local_playback"]=p1 and p2
    print("Playback fixture:",title,"session states",p1,p2,"pause control",pause,flush=True)
    report[prefix+"_playing_session_first"]=p1;report[prefix+"_playing_session_second"]=p2;report[prefix+"_pause_control"]=pause
    root=show_lyrics(root,prefix)
    time.sleep(3);root=snap(prefix+"-lyrics-later")
    report["saf_lyrics_visible" if saf else "media_sidecar_visible"]=has_line(root,"Test line one") or has_line(root,"Test line two") or has_line(root,"Test line three")
    media_session(prefix+"-lyrics-session",title)
    return root
def select_saf(root):
    # Source card and its own adjacent download-folder row must be Device, not QQ/NetEase.
    root=locate(root,["Device"],"saf-device")
    dev=candidates(root,["Device"])
    ds=candidates(root,["Download folder: not selected, tap to choose","下载目录：未选择，点此选择","Download folder: selected, tap to change","下载目录：已选择，点此更换"],True)
    if not dev or not ds:raise RuntimeError("Device folder selector not visible")
    dy=min(bounds(n)[1] for n in dev)
    below=[n for n in ds if bounds(n)[1]>=dy]
    if not below:raise RuntimeError("No directory selector after Device")
    click(min(below,key=lambda n:bounds(n)[1]))
    root=snap("saf-picker")
    # The only valid path is exactly Music/TokiLocalQA-Lyrics, never storage root.
    for i in range(8):
        if candidates(root,["TokiLocalQA-Lyrics"]):
            require_tap(root,["TokiLocalQA-Lyrics"],"QA folder");root=snap("saf-qa-folder");break
        if tap(root,["Music"]):root=snap("saf-music-folder");continue
        if tap(root,["Show roots","Open navigation drawer","Show navigation drawer","显示根目录"]):root=snap("saf-roots");continue
        if tap(root,["Internal storage","Internal shared storage","Pixel 8 Pro","sdk_gphone64_x86_64","内部存储空间"]):root=snap("saf-storage");continue
        swipe(root);root=snap("saf-browse-"+str(i))
    else:raise RuntimeError("Cannot locate the isolated QA folder")
    if not has_line(root,"TokiLocalQA-Lyrics"):raise RuntimeError("Picker not visibly in exact QA directory")
    require_tap(root,["Use this folder","使用此文件夹"],"Use this folder")
    root=snap("saf-confirm")
    if tap(root,["Allow","允许"]):root=snap("saf-authorized")
    time.sleep(5);return snap("saf-import-result")
try:
    root=snap("01-launch")
    # Only standard test-emulator permission dialog, when shown.
    if tap(root,["Allow","允许","While using the app","仅在使用此应用时允许"]):root=snap("01-permission")
    if not tap(root,["Avatar","头像","My","我的","Login","登录"]):
        root=go_library(root,"01")
        require_tap(root,["Avatar","头像","My","我的","Login","登录"],"My avatar")
    root=snap("02-my")
    root=locate(root,["Music sources","音源","Sources"],"02-source-setting")
    require_tap(root,["Music sources","音源","Sources"],"Music sources")
    root=snap("03-sources-before")
    for name,key in [("NeteaseMusic","netease_enabled"),("QQMusic","qq_enabled")]:
        if source_flags().get(key)!="false":
            xs=candidates(root,[name],False,lambda n:n.get("checkable")=="true" or "switch" in n.get("class","").lower())
            if not xs:raise RuntimeError("No accessible source switch for "+name)
            click(xs[0]);root=snap("03-confirm-"+key)
            require_tap(root,["Confirm","确认","Disable","停用","关闭"],"disable "+name);root=snap("03-after-"+key)
    flags=source_flags();report["source_flags"]=flags;report["sources_off"]=all(flags.get(k)=="false" for k in ("netease_enabled","qq_enabled"))
    if not report["sources_off"]:raise RuntimeError("Source flags did not become both off")
    back();back();root=snap("04-local-home")
    if tap(root,["Rescan","重新扫描","Allow access to local music","允许访问本地音乐"]):root=snap("04-refreshed-home")
    root=go_local(root,"05")
    root=locate(root,["Device"],"05-device")
    require_tap(root,["Device"],"Device scan");time.sleep(5);root=snap("06-device-scan-result")
    ts=capture_tracks();scan_track=find_track(ts,"TokiLocalQA-Scan")
    report["media_track"]=scan_track
    report["media_scan"]=bool(scan_track and str(scan_track.get("uri","")).startswith("content://media/") and int(scan_track.get("durationMs") or 0)>=30000)
    if not report["media_scan"]:raise RuntimeError("No verified MediaStore registration of 75s fixture")
    root=play_fixture(root,"TokiLocalQA-Scan","07")
    # Stop local playback using the accessible control if present; return to app's own local page.
    if tap(root,["Pause","暂停"]):root=snap("07-paused")
    for i in range(3):
        if candidates(root,["Device"]) and candidates(root,["Download folder: not selected, tap to choose","下载目录：未选择，点此选择"],True):break
        back();root=snap("08-back-"+str(i))
    if not candidates(root,["Device"]):root=go_local(root,"08")
    root=select_saf(root)
    ts=capture_tracks();side=find_track(ts,"TokiLocalQA-Lyrics",saf=True);report["saf_track"]=side
    report["saf_import"]=bool(side)
    if not side:raise RuntimeError("SAF track not registered")
    lyric=str(side.get("lyric") or "")
    if lyric:
        actual=shell("run-as",pkg,"cat",lyric,check=False)
        expected="[00:01.00]Test line one\n[00:15.00]Test line two\n[00:30.00]Test line three"
        report["saf_sidecar_exact"]=actual.strip()==expected
        if report["saf_sidecar_exact"]:log("sidecar-verified",actual)
    root=play_fixture(root,"TokiLocalQA-Lyrics","09",saf=True)
except Exception as err:
    report["blocker"]=str(err)
finally:
    (out/"result.json").write_text(json.dumps(report,ensure_ascii=False,indent=2))
    try: log("android-runtime",adb("logcat","-d","-s","AndroidRuntime:E",check=False))
    except Exception as e: log("runtime-log-error",str(e))
    try: log("app-network-block-after",shell("iptables","-L","OUTPUT","-n","-v",check=False))
    except Exception as e: log("network-log-error",str(e))
    print(json.dumps(report,ensure_ascii=False,indent=2))
    # Multi-dimensional gate: source state, actual MediaStore, real player, authorized SAF and visible timed test text.
    ok=all(report.get(k) for k in ("sources_off","media_scan","local_playback","saf_import","saf_sidecar_exact","saf_playback","saf_lyrics_visible"))
    sys.exit(0 if ok else 1)
