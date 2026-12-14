#!/usr/bin/env bash
# Gate for public Android production release uploads. Uses the final signed APK.
set -euo pipefail
apk="${1:?Usage: verify-android-stable-apk.sh APK VERSION VERSION_CODE}"
version="${2:?Version name required}"
code="${3:?Version code required}"
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:?Set ANDROID_HOME to Android SDK}}"
tools="${ANDROID_BUILD_TOOLS_DIR:-$sdk/build-tools/36.0.0}"
badging=$("$tools/aapt" dump badging "$apk")
grep -F "package: name='com.tokimusic.android' versionCode='$code' versionName='$version'" <<< "$badging"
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
cert=$("$tools/apksigner" verify --min-sdk-version 36 --print-certs "$apk")
digest=$(sed -n 's/^Signer #[0-9]* certificate SHA-256 digest: //p' <<< "$cert")
[[ "$digest" == bce005a1535b77bb10009f6fcf4768c7e8cde92a4d5ede59fb8dd7ae1674fea7 ]]
"$tools/zipalign" -c -P 16 4 "$apk"
printf 'Verified stable Android package, name in all locales, production signer and alignment.\n'
