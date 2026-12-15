# Android production release gate

Since 0.2.1 the stable Android application ID is `com.tokimusic.mobile`.
Use the same production signer and a strictly higher version code than the
previous public stable APK. The test signer and `com.tokimusic.test` must
never be used for a stable release.

Before publishing, verify the previous public APK and candidate with
`apksigner verify --print-certs` and compare the signer certificate SHA-256
digests. The production signer certificate SHA-256 established by 0.2.1 is:
`ea9080351caa69b965a75f515c824654b8947e0d57574950e0e5516d8186ffec`.

Use `aapt dump badging` to check the ID, version code, version name, and
localized launcher label TokiMusic. Verify that an encrypted backup of
the original private key can be restored and used to sign before releasing
under any new stable identity. Do not commit or transmit private keys or
passphrases. If the identity or signer does not match, stop publication.
