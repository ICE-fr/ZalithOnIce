"""Emit JUnit failure locations without publishing test output or request data."""
from pathlib import Path
import re
import xml.etree.ElementTree as ET


def safe(text):
    return re.sub(r"[^a-zA-Z0-9_.() -]", "_", text)[:150]


reports = sorted(Path(".").glob("*/build/test-results/testDebugUnitTest/TEST-*.xml"))
for report in reports:
    for case in ET.parse(report).iter("testcase"):
        for failure in case:
            if failure.tag not in ("error", "failure"):
                continue
            suite = case.get("classname", "")
            name = safe(suite + "." + case.get("name", ""))
            kind = safe(failure.get("type", "failure"))
            location = re.findall(r"\(([\w-]+\.(?:kt|java):\d+)\)", failure.text or "")
            frames = [f for f in location if f.startswith(suite.split(".")[-1] + ".")]
            print(f"::error::{name} {kind} {' '.join((frames or location)[:3])}")
if not reports:
    print("::warning::No JUnit reports found. Check dependency resolution and compilation.")
