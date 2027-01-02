#!/usr/bin/env python3
"""Run on a disposable Android emulator only, with same-signed APKs.
For the real signed stable upgrade use TOKIMUSIC_RETENTION_STABLE=1 on a rooted emulator.
No real credentials, network music, uninstall or existing user device data are used.
Usage: ANDROID_SERIAL=emulator-5554 python3 android/tools/check-test-data-retention.py old.apk new.apk
"""
import json
import os
import pathlib
import re
import sqlite3
import subprocess
import sys
import tempfile
import time
import xml.etree.ElementTree as ET

STABLE = os.environ.get("TOKIMUSIC_RETENTION_STABLE") == "1"
PACKAGE = "com.tokimusic.mobile" if STABLE else "com.tokimusic.test.next"
DATA_DIR = "/data/user/0/" + PACKAGE
SERIAL = os.environ.get("ANDROID_SERIAL")
if len(sys.argv) != 3 or not SERIAL or not SERIAL.startswith("emulator-"):
    sys.exit(__doc__)

def adb(*args, data=None, check=True):
    result = subprocess.run(["adb", "-s", SERIAL, *args], input=data,
                            stdout=subprocess.PIPE, stderr=subprocess.PIPE, check=False)
    if check and result.returncode:
        raise RuntimeError("adb command failed: " + " ".join(args[:3]))
    return result

def shell(command, data=None, check=True):
    return adb("shell", "-T", command, data=data, check=check)

if shell("getprop ro.kernel.qemu").stdout.strip() != b"1":
    sys.exit("Requires a disposable emulator")
if STABLE and shell("id -u").stdout.strip() != b"0":
    sys.exit("Signed stable fixture requires root on the disposable emulator")
if b"package:" in shell("pm path " + PACKAGE, check=False).stdout:
    sys.exit("Refusing to touch an existing installation")

def run_as(command, data=None):
    if STABLE:
        return shell("cd " + DATA_DIR + " && " + command, data=data)
    return shell("run-as " + PACKAGE + " sh -c '" + command + "'", data=data)

def read_data(path):
    if STABLE:
        return adb("exec-out", "cat", DATA_DIR + "/" + path).stdout
    return adb("exec-out", "run-as", PACKAGE, "cat", path).stdout

def prefs_file(name, strings, booleans=None, ints=None, longs=None):
    root = ET.Element("map")
    for key, value in strings.items():
        ET.SubElement(root, "string", name=key).text = value
    for tag, values in (("boolean", booleans or {}), ("int", ints or {}), ("long", longs or {})):
        for key, value in values.items():
            ET.SubElement(root, tag, name=key, value=str(value).lower())
    run_as("cat > shared_prefs/" + name + ".xml", ET.tostring(root, encoding="utf-8", xml_declaration=True))

def read_prefs(name):
    raw = read_data("shared_prefs/" + name + ".xml")
    return {item.attrib["name"]: item.get("value", item.text or "") for item in ET.fromstring(raw)}

def version():
    result = shell("dumpsys package " + PACKAGE).stdout.decode()
    match = re.search(r"versionCode=(\d+)", result)
    if not match:
        raise RuntimeError("Could not verify installed version")
    return int(match.group(1))

def launch_stop():
    shell("am start -W -n " + PACKAGE + "/com.tokimusic.app.MainActivity")
    time.sleep(5)
    if not shell("pidof " + PACKAGE, check=False).stdout.strip():
        raise RuntimeError("Launcher process did not survive")
    shell("am force-stop " + PACKAGE)

settings = {
    "cookie": "MUSIC_U=synthetic-retention-cookie; MUSIC_A=synthetic-anonymous",
    "device_id": "synthetic-local-device-id",
    "qq_music_id": "synthetic-user-id", "qq_music_key": "synthetic-retention-key",
    "qq_access_token": "synthetic-access-token", "qq_refresh_token": "synthetic-refresh-token",
    "qq_refresh_key": "synthetic-refresh-key",
    "profile_display_name": "Synthetic Retention",
    "search_history_v1": "[]",
    "last_queue_json": json.dumps([{"id": 123456, "name": "Synthetic track", "source": "LOCAL",
                                   "sourceId": "file:///data/local/tmp/retention-unavailable.wav"}], separators=(",", ":")),
}
account = {"google_sub": "synthetic-id", "google_name": "Synthetic User",
           "google_email": "retention@example.invalid", "google_avatar": ""}
local = {"tracks": json.dumps([{"originSource": "LOCAL", "originId": "1", "title": "Synthetic local track",
                               "artist": "Synthetic artist", "uri": "file:///data/local/tmp/retention-unavailable.wav"}],
                            separators=(",", ":"))}
level = {"state": json.dumps({"total": 1234, "day": 20270102, "today": 40,
                             "todayMinutes": 34, "todayCompletions": 3, "lastGainMs": 100},
                            separators=(",", ":"))}
playback_millis = {"day:2026-12-31": 3600000, "day:2027-01-01": 120000}
stats_db_name = "tokimusic_play_events.db"

with tempfile.TemporaryDirectory(prefix="test-upgrade-") as td:
    path = pathlib.Path(td, stats_db_name)
    with sqlite3.connect(path) as db:
        db.executescript("""
            CREATE TABLE play_events (id INTEGER PRIMARY KEY AUTOINCREMENT, song_id INTEGER NOT NULL,
                source TEXT NOT NULL,artists TEXT NOT NULL,played_seconds INTEGER NOT NULL,played_at INTEGER NOT NULL);
            CREATE TABLE monthly_song_counts (month_key INTEGER NOT NULL,song_id INTEGER NOT NULL,
                source TEXT NOT NULL,plays INTEGER NOT NULL,seconds INTEGER NOT NULL, PRIMARY KEY(month_key,song_id,source));
            CREATE TABLE monthly_artist_counts (month_key INTEGER NOT NULL,artist TEXT NOT NULL,
                plays INTEGER NOT NULL,seconds INTEGER NOT NULL, PRIMARY KEY(month_key,artist));
            PRAGMA user_version=2;
        """)
        db.execute("INSERT INTO play_events(song_id,source,artists,played_seconds,played_at) VALUES(123456,'LOCAL','Synthetic artist',42,?)",
                   (int(time.time()*1000),))
    adb("install", sys.argv[1])
    before = version()
    if STABLE:
        assert before == 36, "Expected actual 0.2.2 stable base"
        shell("pm grant " + PACKAGE + " android.permission.READ_MEDIA_AUDIO")
        launch_stop()
    shell("am force-stop " + PACKAGE)
    run_as("mkdir -p shared_prefs databases")
    prefs_file("tokimusic_settings", settings,
               {"netease_enabled": False, "qq_enabled": False, "check_update_on_launch": False},
               {"last_queue_index": 0, "onboarding_shown_version": before, "last_launched_version_code": before},
               {"first_login_ms": 100, "play_log_last_compact_ms": int(time.time()*1000)})
    prefs_file("tokimusic_toki_account", account, {"drive_granted": True, "auto_sync": False})
    prefs_file("tokimusic_local_library", local)
    prefs_file("tokimusic_music_level", level)
    prefs_file("tokimusic_playback_stats", {}, longs=playback_millis)
    if STABLE:
        # Drop stale SQLite sidecars only for this synthetic DB in a fresh emulator.
        run_as("rm -f databases/" + stats_db_name + "-wal databases/" + stats_db_name + "-shm databases/" + stats_db_name + "-journal")
    run_as("cat > databases/" + stats_db_name, path.read_bytes())
    if STABLE:
        # We own this fresh disposable emulator and just installed/launched the
        # old signed APK. Restore its UID and SELinux context on synthetic files.
        uid = shell("stat -c %u " + DATA_DIR).stdout.decode().strip()
        assert uid.isdigit() and int(uid) >= 10000
        shell("chown -R " + uid + ":" + uid + " " + DATA_DIR + "/shared_prefs " + DATA_DIR + "/databases")
        shell("restorecon -RF " + DATA_DIR + "/shared_prefs " + DATA_DIR + "/databases")


    def verify():
        for name, values in (("tokimusic_settings", settings), ("tokimusic_toki_account", account),
                             ("tokimusic_local_library", local), ("tokimusic_music_level", level)):
            current = read_prefs(name)
            for key, expected in values.items():
                if current.get(key) != expected:
                    raise AssertionError("Synthetic fixture not retained: " + name + "/" + key)
        current = read_prefs("tokimusic_settings")
        assert current.get("netease_enabled") == "false"
        assert current.get("qq_enabled") == "false"
        assert current.get("first_login_ms") == "100"
        assert current.get("last_queue_index") == "0"
        assert read_prefs("tokimusic_toki_account").get("drive_granted") == "true"
        earned = json.loads(read_prefs("tokimusic_music_level")["state"])
        assert earned["total"] == 1234
        # Level 4 requires 960; level 5 requires 1500. No reconstructed XP.
        assert 60 * 4 * 4 <= earned["total"] < 60 * 5 * 5
        retained_times = read_prefs("tokimusic_playback_stats")
        assert all(int(retained_times[day]) == ms for day, ms in playback_millis.items())
        assert sum(int(retained_times[day]) for day in playback_millis) // 60000 == 62
        check_path = pathlib.Path(td, "check.db")
        check_path.write_bytes(read_data("databases/" + stats_db_name))
        with sqlite3.connect(check_path) as db:
            assert db.execute("SELECT COUNT(*) FROM play_events WHERE song_id=123456 AND played_seconds=42").fetchone()[0] == 1
        check_path.unlink()
    if not STABLE:
        launch_stop()
    verify()
    adb("install", "-r", sys.argv[2])
    after = version()
    if STABLE:
        assert after == 37, "Expected actual 0.2.3 signed candidate"
    if after <= before:
        raise RuntimeError("Test requires candidate versionCode > baseline")
    launch_stop()
    verify()
    print("Synthetic update retention passed:", before, "->", after)
