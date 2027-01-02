#!/usr/bin/env bash
# Gate for the signed production APK. The active stable lineage starts at 0.2.2.
set -euo pipefail
apk="${1:?Usage: verify-android-stable-apk.sh APK VERSION VERSION_CODE}"
version="${2:?Version name required}"
code="${3:?Version code required}"
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:?Set ANDROID_HOME to Android SDK}}"
tools="${ANDROID_BUILD_TOOLS_DIR:-$sdk/build-tools/37.0.0}"
badging=$("$tools/aapt" dump badging "$apk")
grep -F "package: name='com.tokimusic.mobile' versionCode='$code' versionName='$version'" <<< "$badging"
grep -Fx "application-label:'TokiMusic'" <<< "$badging"
labels=$(grep '^application-label' <<< "$badging")
if grep -vE "^application-label(-[^:]+)?:'TokiMusic'$" <<< "$labels"; then
    echo 'Unexpected Android launcher name in at least one locale' >&2
    exit 1
fi
if grep -Eq '^launchable-activity:.*TokiMusicTest|^application-debuggable' <<< "$badging"; then
    echo 'Refusing a Test-branded or debuggable APK' >&2
    exit 1
fi
grep -Fx "sdkVersion:'31'" <<< "$badging"
grep -Fx "targetSdkVersion:'36'" <<< "$badging"
cert=$("$tools/apksigner" verify --verbose --print-certs "$apk")
printf '%s\n' "$cert" | awk -v expected=35b8557fc6cd6bbea2314826a04b4bd9c9806d75f8f42be077b74c6387873d0d -f .github/scripts/verify-android-signer-report.awk
"$tools/zipalign" -c -P 16 4 "$apk"
printf 'Verified stable Android package, name in all locales, production signer and alignment.\n'
