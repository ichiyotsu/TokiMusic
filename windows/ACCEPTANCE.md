# Windows candidate acceptance

This checklist is for a Windows build under test, not permission to tag or publish a release.
Compare against the Android 0.2.0 landscape tablet at equivalent logical window width and font scaling.

- Fresh launch and second launch: the separate centered rounded splash is the only visible window for about two seconds, then closes before the main window opens. Check its 75 physical-pixel radius at 100%, 125%, and 150% display scaling. Finish first-run setup, choose a download directory, and relaunch.
- Sources: in Search, open Music Sources; verify the no-source, NetEase-only, QQ-only, and both-enabled states. Sign into each provider with an authorized test account; search for a track, artist, and playlist; play an available full track; pause, seek, switch tracks, and switch sources during a slow search.
- Offline: import an MP3/FLAC folder; confirm queue/play/pause/seek and useful feedback when a removable source is absent. Download a playable track, cancel another, then relaunch with networking off and play the completed track from Library → Local → Downloaded.
- Layout: compare phone-sized portrait and wide landscape. Check pane insets, detail cover/top crop/fade, two-column reading order, dark/light modes, panel placement and dismissals. Queue reveal should leave transport controls in place; only the cover shrinks. Full queue and lyrics use compact top controls. Enable Windows reduced motion and repeat.
- Updates: standard and Test only see their own ready Windows installer. APK-only and partial uploads do not trigger offers. Check the download action opens the official asset; it must not auto-run it.
- If the Listen Together control is enabled, test create/join on two authorized NetEase accounts, validate queue and playback following, then leave and make sure stale room responses cannot change local playback.

Run all Windows JVM tests with `gradle -p windows test`. On a Windows desktop session, package an app image with `gradle -p windows createReleaseDistributable` and run `windows/scripts/smoke-startup.ps1 -Launcher <path-to-TokiMusic.exe>`. The smoke test verifies separate window handles, not corner pixels or live provider behavior.
