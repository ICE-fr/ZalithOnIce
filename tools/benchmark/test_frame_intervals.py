import unittest

from frame_intervals import summarize


class FrameIntervalsTest(unittest.TestCase):
    def test_preserves_stalls_and_uses_elapsed_time(self):
        samples = [1 + i * 10_000_000 for i in range(100)]
        samples.append(samples[-1] + 110_000_000)
        result = summarize(samples, 100)
        self.assertEqual(100, result["intervals"])
        self.assertAlmostEqual(100 / 1.1, result["presentations_per_second"])
        self.assertEqual(10, result["p99_ms"])
        self.assertEqual(110, result["max_ms"])
        self.assertEqual(1, result["intervals_over_1_5_budgets"])

    def test_rejects_pending_duplicate_and_reversed_samples(self):
        for samples in ([], [1], [0, 1], [1, 2**63 - 1], [1, 1], [2, 1]):
            with self.assertRaises(ValueError):
                summarize(samples, 60)

    def test_rejects_invalid_targets(self):
        for rate in (0, -1, float("nan"), float("inf")):
            with self.assertRaises(ValueError):
                summarize([1, 2], rate)
