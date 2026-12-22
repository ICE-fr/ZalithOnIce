"""Measure whole-device discharge over a fixed scene using wireless adb.

Run python3 tools/benchmark/battery.py 900 after warmup. Match brightness,
world, renderer and initial temperature across runs. Compare frame_intervals.py
results alongside current. No app attribution or USB charging simulation.
"""
import argparse
import json
import re
import subprocess
import time


def reading(battery, thermal):
    def number(report, key):
        match = re.search(rf"^\s*{key}:\s*(-?\d+)\s*$", report, re.M)
        if not match:
            raise ValueError(f"Missing {key}")
        return int(match[1])

    if number(battery, "status") != 3 or "UPDATES STOPPED" in battery.upper():
        raise ValueError("Require real battery discharge with wireless adb")
    charge = number(battery, "Charge counter")
    if charge <= 0:
        raise ValueError("No usable charge counter")
    return dict(uAh=charge, battery_C=number(battery, "temperature") / 10,
                thermal_status=number(thermal, "Thermal Status"))


def sample():
    def dump(service):
        return subprocess.check_output(["adb", "shell", "dumpsys", service], text=True, timeout=15)
    return reading(dump("battery"), dump("thermalservice"))


def current_ma(start, end, seconds):
    used = start["uAh"] - end["uAh"]
    if seconds <= 0 or used <= 0:
        raise ValueError("No measurable discharge")
    return used * 3.6 / seconds


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("seconds", type=int)
    args = parser.parse_args()
    if args.seconds <= 0:
        parser.error("positive duration required")
    start = sample()
    t0 = time.monotonic()
    time.sleep(args.seconds)
    end = sample()
    duration = time.monotonic() - t0
    print(json.dumps(dict(start=start, end=end, seconds=duration,
                          mean_device_mA=current_ma(start, end, duration))))
