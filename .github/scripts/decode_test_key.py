#!/usr/bin/env python3
"""Restore the existing Test-next P12 from its standard Base64 Actions secret.

No secret data (including fragments, lengths, decoded bytes, or hashes) is logged.
Only ASCII transport whitespace is stripped; no malformed alphabet/padding is accepted.
"""
import base64
import binascii
import os
import sys


def decode_standard_base64(value: str) -> bytes:
    compact = value.encode("ascii").translate(None, b" \t\r\n\v\f")
    decoded = base64.b64decode(compact, validate=True)
    if not decoded or base64.b64encode(decoded) != compact:
        raise ValueError("non-canonical or empty Base64")
    return decoded


def main() -> None:
    try:
        decoded = decode_standard_base64(os.environ.get("TEST_P12_B64", ""))
    except (UnicodeEncodeError, binascii.Error, ValueError):
        sys.exit(
            "The existing Test-next P12 secret is not valid standard Base64 "
            "(ASCII whitespace is permitted). Restore the verified original key; do not replace the signer."
        )
    if len(sys.argv) != 2:
        sys.exit("Usage: decode_test_key.py OUTPUT_P12")
    fd = os.open(sys.argv[1], os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600)
    with os.fdopen(fd, "wb") as output:
        output.write(decoded)
    print("Existing Test-next key Base64 format validated; original signer still requires verification.")


if __name__ == "__main__":
    main()
