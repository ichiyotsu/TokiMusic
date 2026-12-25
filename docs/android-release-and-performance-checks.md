# Android upgrade and performance checks

## Stable release: block before upload

**0.2.2 signing migration (one time only):** with the author’s explicit approval, retain
`com.tokimusic.mobile` and use the existing, verified Test.38 signing key for both
channels. The old 0.2.1 certificate differs, so upgrading it in place is not
possible. Back up all local data before uninstalling 0.2.1. Both package IDs and
update feeds remain separate. Never uninstall anyone’s existing app automatically.
The stable release workflow validates the old published APK, the Test.38 signer,
and the encrypted Drive backup checksum before signing and publishing 0.2.2.

**From 0.2.2 onward**, download the last public stable APK directly from Releases.
Verify both APKs before any upload:

```sh
android/tools/check-stable-upgrade.sh previous.apk candidate.apk
```

This checks a valid signature matching the pinned unified 0.2.2 certificate, package
`com.tokimusic.mobile`, a higher version code, and exact visible name `TokiMusic`.
A certificate extracted from an APK is **not** a recoverable private signing key.
Do not bypass the check by changing package IDs, using an unrelated signer,
or uninstalling the production app. The unified signer is now intentionally
shared with Test, but the stable package and update feed remain independent.

Separately, on a dedicated test device, install the public APK and create a
favorite, change a setting, and play a song so listening history is populated.
Install the candidate with `adb install -r candidate.apk` (never clear data).
Relaunch and verify those same records and check for no repeat onboarding.
Confirm the original key can be restored from a fresh environment before
release; keep the unlock material separately in an approved secret store.

## Compare two Android Test builds on the same device

1. Use release APKs, the same device/account/refresh-rate setting, comparable
   thermal conditions, and the same screen and network state. Don't use a
   personal device with unsaved playback; the script stops the app each run.
2. With each build installed in turn, run
   `python3 android/tools/android-cold-start.py --runs 10`. It discards the first
   launch and reports median time to initial display. Compare medians and give
   both results, not just a percentage.
3. Measure Home content readiness separately, from launcher tap to the first
   usable recommendation; compare cold-cache and warm-cache sessions separately
   and keep the same network/account. A first frame is not a loaded Home feed.
4. For each build, trace the same actions: open MiniPlayer from a playlist
   then drag it closed, enter that playlist from Home, scroll lyrics and return
   to playback. Repeat with warm artwork at the same refresh rate; use Android
   Studio System Trace / Perfetto Frame Timeline to compare missed frame
   deadlines per interaction, not a screen recording's apparent FPS.

Only report a speedup or smoother frame timing after measuring both builds.
