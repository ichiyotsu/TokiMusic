#!/usr/bin/env python3
"""Compare first-frame cold starts on ONE connected Android test device.

Run this once for each installed APK (baseline and candidate), without changing
device settings or app data. This does not measure recommendation readiness.
"""
import argparse
import re
import statistics
import subprocess


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--serial", help="ADB device serial (omit for one device)")
    parser.add_argument("--package", choices=("com.tokimusic.test", "com.tokimusic.mobile"),
                        default="com.tokimusic.test")
    parser.add_argument("--runs", type=int, default=10)
    args = parser.parse_args()
    if args.runs < 3:
        parser.error("at least three measured runs are required")

    adb = ["adb"] + (["-s", args.serial] if args.serial else [])
    component = f"{args.package}/com.tokimusic.app.MainActivity"

    def shell(*tokens):
        return subprocess.check_output([*adb, "shell", *tokens], text=True, timeout=60)

    device = shell("getprop", "ro.product.model").strip()
    sdk = shell("getprop", "ro.build.version.sdk").strip()
    installed = shell("dumpsys", "package", args.package)
    code = re.search(r"\bversionCode=(\d+)", installed)
    version = re.search(r"\bversionName=(\S+)", installed)
    if not code or not version:
        raise SystemExit(f"{args.package} is not installed")
    print(f"{device}, SDK {sdk}, {args.package} {version[1]} ({code[1]})", flush=True)
    print("Discarding one initial warm-up launch.", flush=True)

    samples = []
    for trial in range(args.runs + 1):
        # -S stops only the target app; it neither uninstalls nor clears data.
        out = shell("am", "start", "-S", "-W", "-n", component)
        duration = re.search(r"^TotalTime:\s*(\d+)\s*$", out, re.MULTILINE)
        if not duration or "LaunchState: COLD" not in out or "Status: ok" not in out:
            raise SystemExit(f"Could not verify a cold launch: {out.strip()}")
        if trial:
            samples.append(int(duration[1]))
            print(f"{trial}: {duration[1]} ms", flush=True)

    print(f"Median: {statistics.median(samples):g} ms "
          f"(min {min(samples)}, max {max(samples)}, n={len(samples)})")


if __name__ == "__main__":
    main()
