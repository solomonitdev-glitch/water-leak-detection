import unittest
from simulator import CounterSource


class SimulatorTests(unittest.TestCase):
    def test_seed_reproduces_counts_and_continuity(self):
        a, b = CounterSource('lab', 7), CounterSource('lab', 7)
        previous = None
        for i in range(100):
            s, t = a.sample(1000*(i+1), i > 40), b.sample(1000*(i+1), i > 40)
            self.assertEqual(s, t)
            if previous:
                self.assertEqual(previous['inletEndCount'], s['inletStartCount'])
                self.assertEqual(previous['outletEndCount'], s['outletStartCount'])
                self.assertEqual(previous['intervalEndMs'], s['intervalStartMs'])
            previous = s

    def test_new_boot_resets_identity_not_source(self):
        a, b = CounterSource('lab', 7), CounterSource('lab', 7)
        self.assertNotEqual(a.boot, b.boot)
        self.assertEqual('SIMULATOR', a.batch([])['sourceType'])


if __name__ == '__main__':
    unittest.main()
