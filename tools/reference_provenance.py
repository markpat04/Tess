#!/usr/bin/env python3
"""Record or check the owner-supplied website without modifying its files."""
import argparse
import hashlib
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "android-app" / "repo"
LOCK = ROOT / "docs" / "reference-source-lock.json"


def snapshot():
    return {
        path.relative_to(ROOT).as_posix(): hashlib.sha256(path.read_bytes()).hexdigest()
        for path in sorted(SOURCE.rglob("*"))
        if path.is_file() and "__pycache__" not in path.parts
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--record", action="store_true", help="Explicitly accept a new owner-supplied reference snapshot")
    args = parser.parse_args()
    actual = snapshot()
    if not actual:
        raise SystemExit("Reference folder is missing or empty")
    if args.record:
        LOCK.parent.mkdir(parents=True, exist_ok=True)
        LOCK.write_text(json.dumps({"algorithm": "SHA-256", "source": "android-app/repo", "files": actual}, indent=2) + "\n", encoding="utf-8")
        print(f"Recorded {len(actual)} reference files")
        return
    expected = json.loads(LOCK.read_text(encoding="utf-8"))["files"]
    changed = sorted(name for name in set(actual) | set(expected) if actual.get(name) != expected.get(name))
    if changed:
        raise SystemExit("Reference drift detected:\n" + "\n".join(changed))
    print(f"Verified {len(actual)} reference files")


if __name__ == "__main__":
    main()
