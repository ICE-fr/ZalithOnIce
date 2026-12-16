"""Summarize one uninterrupted stream of actual display presentation times in ns."""

import argparse
import json
import math
import sys
from itertools import pairwise


def summarize(timestamps, target_hz):
    if not math.isfinite(target_hz) or not 0 < target_hz <= 1000:
        raise ValueError("provide the target frame rate in Hz (0, 1000]")
    if len(timestamps) < 2:
        raise ValueError("need at least two actual presents")
    if any(t <= 0 or t >= 2**63 - 1 for t in timestamps):
        raise ValueError("invalid or pending present timestamp")
    intervals = [b - a for a, b in pairwise(timestamps)]
    if min(intervals) <= 0:
        raise ValueError("timestamps must increase strictly within one layer and run")
    intervals.sort()
    count = len(intervals)
    elapsed = timestamps[-1] - timestamps[0]
    budget = 1e9 / target_hz

    def percentile(p):
        return intervals[math.ceil(p * count / 100) - 1] / 1e6

    return {
        "intervals": count,
        "elapsed_s": elapsed / 1e9,
        "presentations_per_second": count * 1e9 / elapsed,
        "target_hz": target_hz,
        "p50_ms": percentile(50),
        "p95_ms": percentile(95),
        "p99_ms": percentile(99),
        "max_ms": intervals[-1] / 1e6,
        "intervals_over_1_5_budgets": sum(gap > 1.5 * budget for gap in intervals),
    }


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--target-hz", type=float, required=True)
    args = parser.parse_args()
    try:
        samples = [int(line) for line in sys.stdin if line.strip()]
        print(json.dumps(summarize(samples, args.target_hz), indent=2))
    except ValueError as error:
        parser.error(str(error))
