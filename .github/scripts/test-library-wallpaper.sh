#!/usr/bin/env bash
# Sourced by test-android-compatibility.sh on API 36 only, after adb offline
# lockdown and installation of its disposable debug APK. Reuse dump/assert_label.
library_fixture="$pkg/com.tokimusic.app.ui.library.LibraryWallpaperFixtureActivity"
adb shell am force-stop "$pkg"
timeout 40s adb shell am start -W -n "$library_fixture" | tee evidence/library-wallpaper-start.txt
grep -F 'Status: ok' evidence/library-wallpaper-start.txt
sleep 5
dump library-wallpaper
assert_label evidence/library-wallpaper.xml "Playlists" 歌单 歌單 プレイリスト
adb logcat -d -s LibraryWallpaperFixture:I | grep -F 'Private copy and library preferences verified; reuse=false' | tee evidence/library-wallpaper-import.txt
adb shell am force-stop "$pkg"
timeout 40s adb shell am start -W -n "$library_fixture" --ez reuse_wallpaper true
sleep 4
dump library-wallpaper-persisted
assert_label evidence/library-wallpaper-persisted.xml "Playlists" 歌单 歌單 プレイリスト
adb logcat -d -s LibraryWallpaperFixture:I | grep -F 'Private copy and library preferences verified; reuse=true' | tee evidence/library-wallpaper-persistence.txt
