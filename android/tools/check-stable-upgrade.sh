#!/usr/bin/env bash
# Fail closed before upload. This does not replace an on-device retention test.
set -euo pipefail

if [[ $# -ne 2 ]]; then
  echo "Usage: ANDROID_HOME=... $0 public-stable.apk candidate.apk" >&2
  exit 2
fi
export LC_ALL=C
sdk_bin="${ANDROID_BUILD_TOOLS:-${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}/build-tools/37.0.0}"
aapt="$sdk_bin/aapt"
signer="$sdk_bin/apksigner"
app_id=com.tokimusic.mobile
expected_cert=ea9080351caa69b965a75f515c824654b8947e0d57574950e0e5516d8186ffec
die() { printf 'BLOCKED: %s\n' "$*" >&2; exit 1; }

[[ -x "$aapt" && -x "$signer" ]] || die "Android build-tools unavailable: $sdk_bin"
inspect_apk() {
  local apk="$1" identity cert meta id code
  [[ -f "$apk" ]] || die "APK not found: $apk"
  identity=$("$signer" verify --print-certs "$apk") || die "signature verification failed: $apk"
  cert=$(sed -nE 's/^(Signer #[0-9]+|V[0-9.]+ Signer( #[0-9]+)?:?) certificate SHA-256 digest: ([0-9a-fA-F]+)$/\3/p' <<<"$identity" | sort -u)
  [[ "${cert,,}" == "$expected_cert" ]] || die "APK does not have exactly the pinned production signer: $apk"
  meta=$("$aapt" dump badging "$apk") || die "cannot read APK manifest: $apk"
  id=$(sed -n "s/^package: name='\([^']*\)'.*/\1/p" <<<"$meta")
  [[ "$id" == "$app_id" ]] || die "application ID must be $app_id: $apk"
  code=$(sed -nE "s/^package: .*versionCode='([0-9]+)'.*/\1/p" <<<"$meta")
  [[ "$code" =~ ^[1-9][0-9]{0,9}$ ]] || die "invalid versionCode: $apk"
  grep -qxF "application-label:'TokiMusic'" <<<"$meta" || die "default app label must be TokiMusic: $apk"
  # aapt reports one line per localized label.
  awk -F"'" '/^application-label-/ && $2 != "TokiMusic" { bad=1 } END { exit bad }' <<<"$meta" ||
    die "all localized labels must be TokiMusic: $apk"
  printf '%s\n' "$code"
}

before=$(inspect_apk "$1")
after=$(inspect_apk "$2")
(( after > before )) || die "candidate versionCode $after must be greater than public versionCode $before"
echo "Static upgrade checks passed ($before -> $after). Confirm retention on a test device before uploading."
