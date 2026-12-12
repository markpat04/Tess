#!/usr/bin/env python3
"""Fail if Gradle did not execute any instrumentation or reported failures."""
import sys
from pathlib import Path
import xml.etree.ElementTree as ET

root = Path(sys.argv[1]) if len(sys.argv) > 1 else Path("android-app/app/build/outputs/androidTest-results")
reports = list(root.rglob("TEST-*.xml"))
totals = {key: 0 for key in ("tests", "failures", "errors", "skipped")}
for path in reports:
    node = ET.parse(path).getroot()
    suites = [node] if node.tag == "testsuite" else list(node.iter("testsuite"))
    for suite in suites:
        for key in totals:
            totals[key] += int(suite.get(key, "0"))
print(totals)
if not reports or totals["tests"] - totals["skipped"] <= 0:
    raise SystemExit("No executed Android instrumentation tests found")
if totals["failures"] or totals["errors"]:
    raise SystemExit("Android instrumentation reported failures")
