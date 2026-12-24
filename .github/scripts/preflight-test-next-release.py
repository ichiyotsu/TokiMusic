#!/usr/bin/env python3
"""Verify Test Next update discoverability from GitHub Releases REST JSON.

Usage: gh api repos/OWNER/REPO/releases?per_page=30 |
       python3 .github/scripts/preflight-test-next-release.py 35 261238

Run after making the plain tag public and before deleting the previous release.
VersionCode must be the APK manifest code, checked before publishing by CI.
"""
import json
import re
import sys

def check(releases, number, code):
    tag = f"preview-Test.{number}"
    asset_name = f"TokiMusicTest.{number}.apk"
    candidates = [r for r in releases if r.get("tag_name") == tag and
                  r.get("prerelease") is True and r.get("draft") is False]
    if len(candidates) != 1:
        raise ValueError(f"Expected one published plain Test tag: {tag}")
    release = candidates[0]
    markers = [line.strip() for line in (release.get("body") or "").splitlines()
               if line.lstrip().startswith("TokiMusic-VersionCode:")]
    if markers != [f"TokiMusic-VersionCode: {code}"]:
        raise ValueError("Missing, ambiguous or incorrect release versionCode")
    assets = [a for a in release.get("assets", []) if a.get("name") == asset_name and
              a.get("state") == "uploaded" and a.get("size", 0) > 0 and
              a.get("browser_download_url", "").startswith("https://")]
    if len(assets) != 1:
        raise ValueError("Missing or unready matching APK")
    return assets[0]["browser_download_url"]

if __name__ == "__main__":
    try:
        number, code = map(int, sys.argv[1:])
        if number <= 0 or not 1 <= code <= 2_100_000_000:
            raise ValueError("Incorrect version or code")
        print(check(json.load(sys.stdin), number, code))
    except (ValueError, TypeError, KeyError) as exc:
        sys.exit(f"Release discovery preflight failed: {exc}")
