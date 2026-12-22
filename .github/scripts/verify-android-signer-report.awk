# Parse the public report from a successful apksigner verify --verbose --print-certs.
# Caller must use pipefail / verify apksigner's exit status before invoking this.
# SDK 37 emits "V3.0 Signer:", SDK 36 and earlier use "Signer #1".
# Every reported signing-certificate digest must match the pinned SHA-256.
$0 == "Verifies" { verified++ }
/^Number of signers: / { counts++; if ($NF != "1") bad = 1 }
/certificate SHA-256 digest:/ {
    digests++
    if ($0 !~ /^(Signer #1 |V[0-9]+(\.[0-9]+)? Signer: )certificate SHA-256 digest: [[:xdigit:]]+$/ || tolower($NF) != expected) bad = 1
}
END {
    if (verified != 1 || counts != 1 || digests < 1 || bad) {
        print "Signing certificate verification failed: expected exactly one signer with the pinned SHA-256." > "/dev/stderr"
        exit 1
    }
}
