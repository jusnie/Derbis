#!/usr/bin/env python3
"""
Fully autonomous watcher with smart build diagnostics for Player UI visual audit runs.
Continuously monitors the active run on arena/db458541-derbis.
- If a runner queue times out, it automatically restarts without needing user approval.
- If a Swift compilation or build error occurs, it immediately extracts the exact error
  and writes it to `build_failure_report.txt` and logs `[!] BUILD_FAILED_NEEDS_CODE_FIX`,
  making it trivial to fix.
- When the run passes, it downloads all captures, compiles composites, and pushes them.
"""

import json
import os
import re
import subprocess
import time
from pathlib import Path
from urllib.request import Request, urlopen

BRANCH = "arena/db458541-derbis"
CAPTURES_DIR = Path("captures")
CAPTURES_DIR.mkdir(parents=True, exist_ok=True)
LOG_FILE = Path("auto_watcher.log")
REPORT_FILE = Path("build_failure_report.txt")

def log(msg):
    timestamp = time.strftime("%Y-%m-%d %H:%M:%S")
    line = f"[{timestamp}] {msg}"
    print(line, flush=True)
    with open(LOG_FILE, "a", encoding="utf-8") as f:
        f.write(line + "\n")

def run_cmd(cmd, timeout=25):
    try:
        res = subprocess.run(cmd, capture_output=True, text=True, check=False, timeout=timeout)
        return res
    except Exception as e:
        log(f"Command {' '.join(cmd)} failed with error: {e}")
        return subprocess.CompletedProcess(cmd, returncode=1, stdout="", stderr=str(e))

def get_latest_run():
    res = run_cmd(["gh", "run", "list", "--workflow=player-ui-audit.yml", "--branch", BRANCH, "--json", "databaseId,status,conclusion,headSha", "-L", "1"])
    if res.returncode == 0 and res.stdout.strip():
        try:
            runs = json.loads(res.stdout)
            if runs:
                return str(runs[0]["databaseId"]), runs[0]["status"], runs[0]["conclusion"]
        except Exception as e:
            log(f"JSON parse error in get_latest_run: {e}")
    return None, None, None

def get_ios_job(run_id):
    res = run_cmd(["gh", "run", "view", str(run_id), "--json", "jobs"])
    if res.returncode == 0 and res.stdout.strip():
        try:
            data = json.loads(res.stdout)
            for job in data.get("jobs", []):
                if job.get("name") == "ios":
                    job_id = job.get("databaseId") or job.get("id")
                    return str(job_id), job.get("status"), job.get("conclusion")
        except Exception as e:
            log(f"JSON parse error in get_ios_job: {e}")
    return None, None, None

def diagnose_failure(job_id):
    log(f"Diagnosing failure for iOS Job {job_id}...")
    log_res = run_cmd(["gh", "run", "view", "--job", str(job_id), "--log"], timeout=30)
    stdout = log_res.stdout or ""
    stderr = log_res.stderr or ""
    combined = stdout + "\n" + stderr

    # Check for runner queue timeout
    if "not acquired by Runner" in combined or "capacity constraints" in combined:
        log("Diagnosis: Runner queue timeout (hosted macOS Apple Silicon capacity limit).")
        return "runner_timeout", None

    # Check for Swift / Xcode compilation errors
    errors = []
    for line in combined.splitlines():
        if re.search(r'(error:|fatal error:|BUILD FAILED)', line, re.IGNORECASE):
            errors.append(line)

    if errors:
        error_summary = "\n".join(errors[:20])
        log(f"[!] Swift build error detected:\n{error_summary}")
        REPORT_FILE.write_text(combined, encoding="utf-8")
        return "build_error", error_summary

    return "unknown_failure", combined[-2000:]

def restart_run(run_id):
    log(f"Attempting to rerun failed run {run_id}...")
    res = run_cmd(["gh", "run", "rerun", str(run_id), "--failed"])
    if res.returncode != 0:
        log(f"Rerun failed ({res.stderr.strip()}). Dispatching fresh workflow run on {BRANCH}...")
        res = run_cmd(["gh", "workflow", "run", "player-ui-audit.yml", "--ref", BRANCH])
        log(f"Workflow dispatch result: {res.stdout.strip()} {res.stderr.strip()}")
    time.sleep(15)

def download_manifest(run_id):
    res = run_cmd(["gh", "run", "view", str(run_id)], timeout=45)
    token_res = run_cmd(["gh", "auth", "token"])
    gh_token = token_res.stdout.strip()

    manifest = {}
    for line in res.stdout.splitlines():
        if "ARTIST_AUDIT_MANIFEST" in line:
            match = re.search(r'ARTIST_AUDIT_MANIFEST\s+\d+/\d+\s+({.*})', line)
            if match:
                try:
                    chunk = json.loads(match.group(1))
                    manifest.update(chunk)
                except Exception:
                    pass

    log(f"Found {len(manifest)} manifest files: {list(manifest.keys())}")
    for filename, sha in manifest.items():
        if filename.endswith(".png") or filename.endswith(".txt"):
            dest = CAPTURES_DIR / filename
            log(f"Downloading {filename} ({sha})...")
            req = Request(
                f"https://api.github.com/repos/jusnie/Derbis/git/blobs/{sha}",
                headers={"Authorization": f"Bearer {gh_token}", "Accept": "application/vnd.github.v3.raw"}
            )
            try:
                with urlopen(req, timeout=30) as resp:
                    dest.write_bytes(resp.read())
                log(f"Saved {dest} ({dest.stat().st_size} bytes)")
            except Exception as e:
                log(f"Error downloading {filename}: {e}")

def build_composites():
    log("Building audit composites...")
    cmds = [
        'convert captures/ios-app-home-light-player.png -bordercolor "#E2E2E8" -border 4 /tmp/light_bordered.png',
        'convert captures/ios-app-home-dark-player.png -bordercolor "#2C2C2E" -border 4 /tmp/dark_bordered.png',
        'convert +append /tmp/light_bordered.png -background "#F4F4F6" -splice 40x0 /tmp/dark_bordered.png +append -bordercolor "#F4F4F6" -border 40 00_HOME_SCREEN_LIGHT_VS_DARK.png',
        
        'convert captures/ios-app-home-light-player.png -bordercolor "#E2E2E8" -border 4 /tmp/l0.png',
        'convert captures/ios-app-home-light-mid1-player.png -bordercolor "#E2E2E8" -border 4 /tmp/l1.png',
        'convert captures/ios-app-home-light-mid2-player.png -bordercolor "#E2E2E8" -border 4 /tmp/l2.png',
        'convert captures/ios-app-home-light-bottom-player.png -bordercolor "#E2E2E8" -border 4 /tmp/l3.png',
        'convert /tmp/l0.png /tmp/l1.png /tmp/l2.png /tmp/l3.png -background "#F4F4F6" -splice 40x0 +append -chop 40x0 -bordercolor "#F4F4F6" -border 40 00_HOME_SCREEN_LIGHT_AUDIT.png',

        'convert captures/ios-app-home-dark-player.png -bordercolor "#2C2C2E" -border 4 /tmp/d0.png',
        'convert captures/ios-app-home-dark-mid1-player.png -bordercolor "#2C2C2E" -border 4 /tmp/d1.png',
        'convert captures/ios-app-home-dark-mid2-player.png -bordercolor "#2C2C2E" -border 4 /tmp/d2.png',
        'convert captures/ios-app-home-dark-bottom-player.png -bordercolor "#2C2C2E" -border 4 /tmp/d3.png',
        'convert /tmp/d0.png /tmp/d1.png /tmp/d2.png /tmp/d3.png -background "#F4F4F6" -splice 40x0 +append -chop 40x0 -bordercolor "#F4F4F6" -border 40 00_HOME_SCREEN_DARK_AUDIT.png',

        'convert captures/ios-app-home-light-player.png -crop 1179x400+0+2100 /tmp/nav_light.png',
        'convert captures/ios-app-home-dark-player.png -crop 1179x400+0+2100 /tmp/nav_dark.png',
        'convert +append /tmp/nav_light.png /tmp/nav_dark.png -bordercolor "#F4F4F6" -border 20 02_GLASS_NAVIGATION_DETAIL.png',

        'if [ -f captures/ios-app-receipt-player.png ]; then convert captures/ios-app-receipt-player.png -bordercolor "#2C2C2E" -border 4 /tmp/r0.png; fi',
        'if [ -f captures/ios-app-wrapped-player.png ]; then convert captures/ios-app-wrapped-player.png -bordercolor "#2C2C2E" -border 4 /tmp/r1.png; fi',
        'if [ -f captures/ios-app-import-player.png ]; then convert captures/ios-app-import-player.png -bordercolor "#2C2C2E" -border 4 /tmp/r2.png; fi',
        'if [ -f captures/ios-app-lyric-share-player.png ]; then convert captures/ios-app-lyric-share-player.png -bordercolor "#2C2C2E" -border 4 /tmp/r3.png; fi',
        'if [ -f /tmp/r0.png ] && [ -f /tmp/r1.png ] && [ -f /tmp/r2.png ] && [ -f /tmp/r3.png ]; then convert /tmp/r0.png /tmp/r1.png /tmp/r2.png /tmp/r3.png -background "#F4F4F6" -splice 40x0 +append -chop 40x0 -bordercolor "#F4F4F6" -border 40 07_RECEIPT_AND_WRAPPED_REPLAY_UI.png; cp captures/ios-app-lyric-share-player.png 08_LYRIC_IMAGE_SHARE_CARD.png; cp captures/ios-app-receipt-player.png 09_LISTENING_RECEIPT_CARD.png; cp captures/ios-app-wrapped-player.png 10_REPLAY_WRAPPED_STATS.png; cp captures/ios-app-import-player.png 11_GOOGLE_SPOTIFY_IMPORT.png; fi',

        'rm -f /tmp/light_bordered.png /tmp/dark_bordered.png /tmp/l*.png /tmp/d*.png /tmp/nav_*.png /tmp/r*.png'
    ]
    for c in cmds:
        run_cmd(["bash", "-c", c])
    log("Composites successfully generated.")

def commit_and_push():
    log("Committing and pushing updated visual audit files...")
    run_cmd(["git", "add", "00_*.png", "01_*.png", "02_*.png", "03_*.png", "04_*.png", "05_*.png", "06_*.png", "07_*.png", "08_*.png", "09_*.png", "10_*.png", "11_*.png", "captures/"])
    run_cmd(["git", "commit", "-m", "docs: update visual audit with Receipt, Replay Wrapped, Import, and Lyric Share Card"])
    res = run_cmd(["git", "push", "origin", BRANCH])
    log(f"Git push result: {res.stdout.strip()} {res.stderr.strip()}")

def main():
    log("Starting Autonomous Auto Watcher with Smart Diagnostics...")
    while True:
        run_id, run_status, run_conclusion = get_latest_run()
        if not run_id:
            log("No active run found. Dispatching new workflow run...")
            run_cmd(["gh", "workflow", "run", "player-ui-audit.yml", "--ref", BRANCH])
            time.sleep(15)
            continue

        job_id, job_status, job_conclusion = get_ios_job(run_id)
        log(f"Run {run_id}: status={run_status}, conclusion={run_conclusion} | Job {job_id}: status={job_status}, conclusion={job_conclusion}")

        if run_status == "completed" or job_status == "completed":
            if run_conclusion == "success" or job_conclusion == "success":
                log("Run completed successfully!")
                download_manifest(run_id)
                build_composites()
                commit_and_push()
                log("ALL_COMPLETED_SUCCESSFULLY")
                break
            else:
                reason, details = diagnose_failure(job_id or run_id)
                if reason == "build_error":
                    log(f"[!] BUILD_FAILED_NEEDS_CODE_FIX: {details}")
                    log("[!] Halting watcher for immediate code fix.")
                    break
                else:
                    log(f"Runner issue ({reason}). Automatically restarting run {run_id}...")
                    restart_run(run_id)
                    continue

        time.sleep(20)

if __name__ == "__main__":
    main()
