#!/usr/bin/env python3
"""Capture the unchanged website reference through an isolated Playwright CLI session.

Bootstrap once: npx --yes --package @playwright/cli playwright-cli --help
The script discovers that npm-cache package, serves repo locally, operates real
source controls, and copies raw screenshots from output/playwright to evidence.
It does not modify website code, substitute images, or open a user's browser.
"""
import argparse
from datetime import datetime, timezone
from functools import partial
import hashlib
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import threading
import time

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "android-app/repo"
EVIDENCE = ROOT / "docs/evidence/reference"
STAGING = ROOT / "output/playwright/reference"
SESSION = "tess-source-capture"


def discover_cli(explicit):
    if explicit:
        return [shutil.which("node") or "node", str(Path(explicit).resolve())]
    roots = [Path(os.environ.get("LOCALAPPDATA", "~")).expanduser() / "npm-cache/_npx", Path.home() / ".npm/_npx"]
    candidates = [p for root in roots for p in root.glob("*/node_modules/@playwright/cli/playwright-cli.js")]
    if not candidates:
        raise SystemExit("Run npx --yes --package @playwright/cli playwright-cli --help first, or pass --cli path/to/playwright-cli.js")
    return [shutil.which("node") or "node", str(max(candidates, key=lambda p: p.stat().st_mtime))]


class QuietHandler(SimpleHTTPRequestHandler):
    def log_message(self, *_):
        pass


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--cli", help="Installed @playwright/cli/playwright-cli.js")
    parser.add_argument("--port", type=int, default=8733)
    args = parser.parse_args()
    cli = discover_cli(args.cli)
    EVIDENCE.mkdir(parents=True, exist_ok=True)
    STAGING.mkdir(parents=True, exist_ok=True)
    server = ThreadingHTTPServer(("127.0.0.1", args.port), partial(QuietHandler, directory=str(SOURCE)))
    worker = threading.Thread(target=server.serve_forever, daemon=True)
    worker.start()
    base = f"http://127.0.0.1:{args.port}"
    captures = []
    outputs = []

    def command(*arguments):
        proc = subprocess.run(cli + [f"-s={SESSION}", *map(str, arguments)], cwd=ROOT, text=True, encoding="utf-8", errors="replace", capture_output=True, timeout=90)
        result = proc.stdout + proc.stderr
        outputs.append({"command": list(arguments), "output": result})
        if proc.returncode or "### Error" in result:
            raise RuntimeError(result)
        return result

    def settle(delay=.7):
        command("eval", "async () => { await document.fonts.ready; await Promise.all(Array.from(document.images).map(im => im.decode().catch(() => {}))); return { fonts: document.fonts.status, width: innerWidth, height: innerHeight, mobile: document.body.className }; }")
        time.sleep(delay)

    def snapshot():
        return command("snapshot")

    def click_label(label, role="button"):
        snap = snapshot()
        matches = [line for line in snap.splitlines() if re.search(rf'\b{role} "', line) and label in line]
        if not matches:
            raise RuntimeError(f"No {role} matching {label}: {snap}")
        ref = re.search(r"\[ref=([^]]+)\]", matches[0]).group(1)
        command("click", ref)
        settle()

    def capture(name):
        snapshot()
        staged = STAGING / (name + ".png")
        command("screenshot", "--filename=" + str(staged))
        target = EVIDENCE / staged.name
        shutil.copyfile(staged, target)
        captures.append({"file": target.relative_to(ROOT).as_posix(), "sha256": hashlib.sha256(target.read_bytes()).hexdigest()})
        print("Captured " + name, flush=True)

    def visit(page):
        command("goto", base + "/" + page + ".html")
        settle()

    try:
        command("open", base + "/index.html")
        command("resize", 390, 844)
        for theme in ("mist", "peri", "graphite", "midnight"):
            command("localstorage-set", "hx-theme-mix", theme)
            for page, name in (("index", "home"), ("flow", "flow"), ("graph", "graph"), ("settings", "settings")):
                visit(page)
                if page == "graph":
                    click_label("Spinning")
                    settle(5)
                capture(f"{name}-{theme}")

        command("localstorage-set", "hx-theme-mix", "mist")
        visit("index")
        # These are measured source-scene pointer coordinates, not DOM mutation.
        command("mousemove", 300, 420)
        command("mousedown")
        command("mouseup")
        settle()
        capture("home-fashion-mist")
        visit("index")
        click_label("3 alerts:")
        capture("home-card-limits-mist")
        command("mousemove", 200, 600)
        command("mousewheel", 364, 0)
        settle(1)
        capture("home-budgets-mist")
        visit("settings")
        click_label("Open your cards")
        capture("settings-open-mist")
        click_label("Add a card")
        capture("settings-add-card-mist")

        metadata = {
            "captured_utc": datetime.now(timezone.utc).isoformat(),
            "repository_commit": subprocess.check_output(["git", "rev-parse", "HEAD"], cwd=ROOT, text=True).strip(),
            "source_tree": subprocess.check_output(["git", "rev-parse", "HEAD:android-app/repo"], cwd=ROOT, text=True).strip(),
            "viewport_css_pixels": {"width": 390, "height": 844},
            "capture": "Unmodified website via isolated Chromium Playwright CLI, screenshot scale css",
            "source_data": "Original fixed synthetic demonstration data, not private financial records",
            "graph_note": "Spin paused through its source UI, then five seconds settling. Camera stops at elapsed wall time, so graph coordinates are not a deterministic native parity baseline.",
            "captures": captures,
        }
        (EVIDENCE / "capture.json").write_text(json.dumps(metadata, indent=2) + "\n", encoding="utf-8")
        (STAGING / "cli-log.json").write_text(json.dumps(outputs, indent=2) + "\n", encoding="utf-8")
    finally:
        try:
            command("close")
        finally:
            server.shutdown()
            server.server_close()


if __name__ == "__main__":
    main()
