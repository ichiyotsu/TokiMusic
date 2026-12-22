#!/usr/bin/env bash
set -euo pipefail
parser="$(dirname "$0")/verify-android-signer-report.awk"
expected=35b8557fc6cd6bbea2314826a04b4bd9c9806d75f8f42be077b74c6387873d0d
other=aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa
report_ok() { printf '%s\n' "$@" | awk -v expected="$expected" -f "$parser"; }
report_bad() {
    if printf '%s\n' "$@" | awk -v expected="$expected" -f "$parser" 2>/dev/null; then
        echo "Unexpectedly accepted an invalid signer report" >&2
        exit 1
    fi
}
report_ok "Verifies" "Number of signers: 1" "Signer #1 certificate SHA-256 digest: $expected"
report_ok "Verifies" "Number of signers: 1" "V3.0 Signer: certificate SHA-256 digest: $expected"
report_ok "Verifies" "Number of signers: 1" "V2.0 Signer: certificate SHA-256 digest: $expected" "V3.0 Signer: certificate SHA-256 digest: $expected"
report_bad "Verifies" "Number of signers: 1" "V2.0 Signer: certificate SHA-256 digest: $expected" "V3.0 Signer: certificate SHA-256 digest: $other"
report_bad "Verifies" "Number of signers: 2" "Signer #1 certificate SHA-256 digest: $expected" "Signer #2 certificate SHA-256 digest: $expected"
report_bad "Verifies" "Number of signers: 1" "Signer #2 certificate SHA-256 digest: $expected"
report_bad "Verifies" "Number of signers: 1" "V3.0 Signer: certificate SHA-256 digest: $other"
report_bad "Verifies" "Number of signers: 1"
report_bad "Number of signers: 1" "V3.0 Signer: certificate SHA-256 digest: $expected"
report_bad "Verifies" "V3.0 Signer: certificate SHA-256 digest: $expected"
echo "APK signer report regression checks passed."
