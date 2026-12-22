import unittest

from battery import current_ma, reading


class BatteryTest(unittest.TestCase):
    battery = "  status: 3\n  Charge counter: 3200000\n  temperature: 381"
    thermal = "Thermal Status: 2"

    def test_discharge(self):
        start = reading(self.battery, self.thermal)
        self.assertEqual(start["battery_C"], 38.1)
        self.assertEqual(current_ma(start, {"uAh": 3100000}, 900), 400)

    def test_unusable_readings(self):
        for report in ("", self.battery.replace("status: 3", "status: 2"),
                       "UPDATES STOPPED\n" + self.battery):
            with self.assertRaises(ValueError):
                reading(report, self.thermal)
        with self.assertRaises(ValueError):
            current_ma({"uAh": 42}, {"uAh": 42}, 60)
