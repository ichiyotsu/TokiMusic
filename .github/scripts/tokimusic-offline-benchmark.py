#!/usr/bin/env python3
"""Same-emulator offline debug startup and idle-PSS microbenchmark.

No account, media/audio, external source, or network activity.  A launch is
process-cold (not OS/cache-cold); am start -W measures the Android-reported
activity launch time, not time to complete content retrieval or rendering FPS.
"""
import argparse
import json
import re
import statistics
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

PKG = "com.tokimusic.test.next"
ACTIVITY = PKG + "/com.tokimusic.app.MainActivity"
BATCHES = ("baseline", "candidate", "candidate", "baseline")
WARMUP = 2
SAMPLES = 4
IDLE_SECONDS = 4


def run(*args, data=None, timeout=45, check=True):
    result = subprocess.run(args, input=data, capture_output=True, text=True,
                            timeout=timeout, check=False)
    if check and result.returncode:
        raise RuntimeError(f"{args!r} failed ({result.returncode}): "
                           f"{result.stdout}\n{result.stderr}")
    return result


def adb(*args, **kwargs):
    return run("adb", *args, **kwargs).stdout.replace("\r", "")


def require_offline_guest():
    assert adb("shell", "id -u").strip() == "0", "Not a rootable disposable guest"
    for firewall in ("iptables", "ip6tables"):
        adb("shell", f"{firewall} -C OUTPUT ! -o lo -j REJECT")
    assert adb("shell", "getprop", "ro.build.version.sdk").strip() == "36"
    assert adb("shell", "getprop", "ro.product.cpu.abi").strip() == "x86_64"


def seed(apk, evidence, batch):
    # A clean app sandbox per batch. Never transfer existing user data.
    adb("uninstall", PKG, check=False)
    assert not adb("shell", "pm", "path", PKG, check=False).strip()
    installed = adb("install", "-g", str(apk.resolve()), timeout=120)
    assert "Success" in installed, installed
    dump = adb("shell", "dumpsys", "package", PKG)
    code = re.search(r"\bversionCode=(\d+)\b", dump)
    assert code, "Unable to read installed versionCode"
    xml = """<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
    <boolean name="netease_enabled" value="false" />
    <boolean name="qq_enabled" value="false" />
    <boolean name="check_update_on_launch" value="false" />
    <boolean name="scrobble_enabled" value="false" />
    <boolean name="algorithm_recommend_enabled" value="false" />
    <boolean name="legacy_migration_notice_dismissed" value="true" />
    <boolean name="home_source_used" value="true" />
    <boolean name="reduce_motion" value="false" />
    <string name="appearance_mode">dark</string>
    <int name="onboarding_shown_version" value="CODE" />
    <int name="onboarding_started_version" value="0" />
    <int name="last_launched_version_code" value="CODE" />
</map>
""".replace("CODE", code.group(1))
    adb("shell", "am", "force-stop", PKG)
    adb("shell", f"run-as {PKG} mkdir -p shared_prefs")
    adb("shell", "-T",
        f"run-as {PKG} sh -c 'cat > shared_prefs/tokimusic_settings.xml'",
        data=xml)
    (evidence / f"batch{batch}-synthetic-settings.xml").write_text(xml)
    # Compile the installed debug APK's dex with the same filter in each batch.
    # This avoids differing first-run JIT history between variants.
    compiled = adb("shell", "cmd", "package", "compile", "-m", "speed", "-f", PKG,
                   timeout=110)
    (evidence / f"batch{batch}-dexopt.txt").write_text(compiled)
    assert "Success" in compiled, compiled


def launch_and_sample(evidence, prefix, measured):
    adb("shell", "am", "force-stop", PKG)
    assert not adb("shell", "pidof", PKG, check=False).strip(), "process survived force-stop"
    time.sleep(1.0)
    launch = adb("shell", "am", "start", "-W", "-n", ACTIVITY, timeout=50)
    (evidence / f"{prefix}-launch.txt").write_text(launch)
    assert re.search(r"^Status:\s*ok\s*$", launch, re.M), launch
    state = re.search(r"^LaunchState:\s*(\S+)", launch, re.M)
    if state is not None:
        assert state.group(1) == "COLD", launch
    total = re.search(r"^TotalTime:\s*(\d+)\s*$", launch, re.M)
    assert total and int(total.group(1)) > 0, launch
    if not measured:
        time.sleep(IDLE_SECONDS)
        assert adb("shell", "pidof", PKG, check=False).strip(), "warmup crashed"
        return None
    time.sleep(IDLE_SECONDS)
    pid = adb("shell", "pidof", PKG, check=False).strip()
    assert re.fullmatch(r"\d+", pid), f"missing or multiple main PID: {pid!r}"
    focus = adb("shell", "dumpsys", "activity", "activities")
    (evidence / f"{prefix}-activities.txt").write_text(focus)
    assert any(PKG in line and ("topResumedActivity" in line or "mResumedActivity" in line)
               for line in focus.splitlines()), "TokiMusic is not foreground"
    mem = adb("shell", "dumpsys", "meminfo", pid, timeout=25)
    (evidence / f"{prefix}-meminfo.txt").write_text(mem)
    pss = re.search(r"\bTOTAL PSS:\s*(\d+)", mem)
    assert pss and int(pss.group(1)) > 0, "TOTAL PSS unavailable"
    return {"launch_ms": int(total.group(1)), "idle_pss_kib": int(pss.group(1)),
            "launch_state": state.group(1) if state else "process absent verified"}


def capture_visible_tree(evidence, prefix):
    adb("shell", "rm", "-f", "/sdcard/toki-benchmark-ui.xml")
    dump = adb("shell", "uiautomator", "dump", "/sdcard/toki-benchmark-ui.xml", timeout=15)
    (evidence / f"{prefix}-ui-dump.txt").write_text(dump)
    xml = adb("shell", "cat", "/sdcard/toki-benchmark-ui.xml", timeout=10)
    root = ET.fromstring(xml)
    assert any(n.get("package") == PKG for n in root.iter("node")), "no visible app nodes"
    (evidence / f"{prefix}-ui.xml").write_text(xml)
    return root


def app_nodes(root):
    return [n for n in root.iter("node") if n.get("package") == PKG]


def matching_nodes(root, labels):
    return [n for n in app_nodes(root) if
            n.get("text", "") in labels or n.get("content-desc", "") in labels]


def tap_labeled(root, labels):
    nodes = matching_nodes(root, labels)
    # Resolve a single observed current UI target; don't guess coordinates.
    assert len(nodes) == 1, f"ambiguous or absent target: {labels}"
    text_bounds = nodes[0].get("bounds", "")
    coords = re.fullmatch(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", text_bounds)
    assert coords and nodes[0].get("enabled") == "true", "target is not actionable"
    x1, y1, x2, y2 = map(int, coords.groups())
    assert x2 > x1 and y2 > y1, "target has empty bounds"
    adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))


def optional_visible_tree(evidence, batch):
    # A best-effort launch tree is not evidence that every UI path works.
    try:
        root = capture_visible_tree(evidence, f"batch{batch}")
        return {"status": "visible app hierarchy", "node_count": len(app_nodes(root))}
    except (RuntimeError, AssertionError, ET.ParseError, subprocess.TimeoutExpired) as exc:
        return {"status": "unverified", "reason": str(exc)[:300]}


def optional_candidate_navigation(apk, evidence):
    # Separate reinstall after EVERY sample is finished, so navigation never
    # changes the ABBA timing/memory sample conditions. In local-only mode
    # the Explore route is intentionally hidden; don't enable external sources.
    checks = {"Library": {"status": "unverified"},
              "My/settings": {"status": "unverified"},
              "Explore": {"status": "not applicable (local-only)"}}
    try:
        seed(apk, evidence, "navigation")
        launch_and_sample(evidence, "navigation-launch", False)
        root = capture_visible_tree(evidence, "navigation-home")
    except (RuntimeError, AssertionError, ET.ParseError, subprocess.TimeoutExpired) as exc:
        for entry in ("Library", "My/settings"):
            checks[entry]["reason"] = str(exc)[:300]
        return checks
    library_labels = {"Media Library", "媒体库", "媒體庫", "メディアライブラリ"}
    try:
        tap_labeled(root, library_labels)
        time.sleep(2)
        root = capture_visible_tree(evidence, "navigation-library")
        selected = any(n.get("selected") == "true"
                       for n in matching_nodes(root, library_labels))
        body_labels = {"Music level", "音乐等级", "音樂等級", "Local", "本地"}
        assert selected and matching_nodes(root, body_labels), "Library selection/body not verified"
        checks["Library"] = {"status": "verified by selected tab and local/library body"}
    except (RuntimeError, AssertionError, ET.ParseError, subprocess.TimeoutExpired) as exc:
        checks["Library"]["reason"] = str(exc)[:300]
        # Never reuse a possibly stale Home tree after a failed tab action.
    try:
        root = capture_visible_tree(evidence, "navigation-before-my")
        tap_labeled(root, {"Avatar", "头像", "頭像", "アバター"})
        time.sleep(2)
        root = capture_visible_tree(evidence, "navigation-my")
        assert (matching_nodes(root, {"Design", "设计", "設計", "デザイン"}) and
                matching_nodes(root, {"Music sources", "音源"})), "My/settings body not verified"
        checks["My/settings"] = {"status": "verified by Design and Music sources rows"}
    except (RuntimeError, AssertionError, ET.ParseError, subprocess.TimeoutExpired) as exc:
        checks["My/settings"]["reason"] = str(exc)[:300]
    return checks


def summarize(records, batch_info, navigation=None):
    variants = {}
    for name in ("baseline", "candidate"):
        rows = records[name]
        assert len(rows) == 2 * SAMPLES, f"incomplete samples for {name}"
        variants[name] = {key: {"median": statistics.median(r[key] for r in rows),
                                "min": min(r[key] for r in rows),
                                "max": max(r[key] for r in rows)}
                          for key in ("launch_ms", "idle_pss_kib")}
    base, new = variants["baseline"], variants["candidate"]
    reduction = {key: (base[key]["median"] - new[key]["median"]) /
                 base[key]["median"] * 100 for key in base}
    report = [
        "## Offline debug A/B benchmark",
        "",
        "Same API 36 x86_64 emulator, ABBA order, clean synthetic local-only settings",
        "and equal dex compilation: two warm-up launches per batch discarded,",
        "four measured process-cold launches per batch (8 samples per APK).",
        f"PSS measured {IDLE_SECONDS}s after each measured launch.",
        "",
        "| Metric | Test.35 median (range) | Candidate median (range) | Median reduction |",
        "|---|---:|---:|---:|",
    ]
    for key, label in (("launch_ms", "Android activity launch TotalTime (ms)"),
                       ("idle_pss_kib", "Main-process idle PSS (KiB)")):
        def fmt(stats):
            return f"{stats['median']:,.1f} ({stats['min']:,}–{stats['max']:,})"
        report.append(f"| {label} | {fmt(base[key])} | {fmt(new[key])} | {reduction[key]:+.1f}% |")
    report += ["", "Positive reduction = lower elapsed time / memory. Negative = regression.",
               "Cold means process absent, not a cold OS page cache. Debug emulator numbers",
               "do not represent real-device, online, playback, scrolling FPS, or overall speed.",
               "No media was fetched or played. No accounts were used.",
               "", "Visible hierarchy smoke (optional):",
               *[f"- Batch {n}: {info['status']}" for n, info in enumerate(batch_info, 1)]]
    if navigation is not None:
        report += ["", "Candidate local-only navigation (post-measurement separate install):",
                   *[f"- {name}: {info['status']}" for name, info in navigation.items()]]
    results = {"samples": records, "variants": variants, "median_reduction_pct": reduction,
               "batch_order": list(BATCHES), "ui_smoke": batch_info,
               "candidate_navigation": navigation}
    return results, "\n".join(report) + "\n"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--baseline", type=Path, required=True)
    parser.add_argument("--candidate", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    apks = {k: getattr(args, k) for k in ("baseline", "candidate")}
    records = {"baseline": [], "candidate": []}
    batch_info = []
    try:
        require_offline_guest()
        for batch, variant in enumerate(BATCHES, 1):
            print(f"Batch {batch}: {variant}", flush=True)
            seed(apks[variant], args.output, batch)
            for i in range(WARMUP + SAMPLES):
                measured = i >= WARMUP
                row = launch_and_sample(args.output, f"batch{batch}-run{i+1}", measured)
                if measured:
                    records[variant].append(row)
                    print(variant, row, flush=True)
            batch_info.append(optional_visible_tree(args.output, batch))
        navigation = optional_candidate_navigation(apks["candidate"], args.output)
        result, summary = summarize(records, batch_info, navigation)
        (args.output / "benchmark.json").write_text(json.dumps(result, indent=2) + "\n")
        (args.output / "summary.md").write_text(summary)
        print(summary)
    except Exception as exc:
        # Partial data are evidence only; never publish a comparison from them.
        (args.output / "benchmark-incomplete.json").write_text(json.dumps(
            {"samples": records, "ui_smoke": batch_info, "error": str(exc)}, indent=2) + "\n")
        (args.output / "summary.md").write_text(f"## Benchmark incomplete\n\nNo verified comparison: {exc}\n")
        print(f"Benchmark incomplete: {exc}", file=sys.stderr)
        raise
    finally:
        adb("shell", "am", "force-stop", PKG, check=False)


if __name__ == "__main__":
    main()
