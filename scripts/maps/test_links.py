"""python3 -m unittest scripts/maps/test_links.py"""

import gzip
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))

from links import MAGIC, Link, encode, missing, ways_of  # noqa: E402

BRIDGE = {"is_bridge": "1"}


class MissingTest(unittest.TestCase):
    # Two roads that pass each other, 7 units (4 m) apart.
    UPPER = ({}, [(0, 100), (200, 100)])
    LOWER = ({}, [(0, 107), (200, 107)])

    def test_a_short_road_between_two_others_is_missing(self):
        road = ((100, 100), (100, 107), False)
        self.assertEqual([Link(*road)], missing([self.UPPER, self.LOWER], [road], []))

    def test_a_very_short_road_beside_a_slanting_one_is_missing(self):
        # Seen in Bengkulu: 2 m from the end of a bridge to the road, both ends close to that road.
        road = ((102.1, 102.4), (100, 100), False)
        self.assertEqual(1, len(missing([self.UPPER], [road], [])))

    def test_a_road_that_the_tile_has_is_not_missing(self):
        road = ((100, 100), (100, 107), False)
        lines = [self.UPPER, self.LOWER, ({}, [(100, 60), (101, 150)])]
        self.assertEqual([], missing(lines, [road], []))
        self.assertEqual([], missing([self.UPPER], [((60, 101), (67, 101), True)], []))

    def test_a_road_for_both_ways_beside_a_one_way_road_is_missing(self):
        one_way = ({"oneway": "yes"}, [(0, 100), (200, 100)])
        there, both = ((60, 101), (67, 101), True), ((60, 101), (67, 101), False)
        self.assertEqual([Link(*both)], missing([one_way], [there, both], []))

    def test_a_gap_in_a_straight_road_is_missing(self):
        lines = [({}, [(0, 100), (100, 100)]), ({}, [(107, 100), (200, 100)])]
        road = ((100, 100), (107, 100), True)
        self.assertEqual([Link(*road)], missing(lines, [road], []))

    def test_a_bridge_that_ends_halfway_a_straight_road_needs_a_link(self):
        bridge = (BRIDGE, [(100, 20), (100, 100)])
        self.assertEqual([Link((100, 100), (100, 100), False)], missing([self.UPPER, bridge], [], [(100.2, 99.8)]))

    def test_a_bridge_that_ends_at_a_corner_or_an_end_needs_none(self):
        bridge = (BRIDGE, [(100, 20), (100, 100)])
        corner = ({}, [(0, 100), (102, 101), (200, 140)])
        self.assertEqual([], missing([corner, bridge], [], [(100, 100)]))
        self.assertEqual([], missing([({}, [(101, 101), (100, 200)]), bridge], [], [(100, 100)]))

    def test_no_link_where_only_one_of_the_two_is_drawn(self):
        self.assertEqual([], missing([self.UPPER], [], [(100, 100)]))
        self.assertEqual([], missing([], [((1, 1), (5, 5), False)], [(9, 9)]))


class WaysTest(unittest.TestCase):
    def test_direction_and_closed_roads(self):
        self.assertEqual((True, True), ways_of({"highway": "residential"}))
        self.assertEqual((True, False), ways_of({"highway": "primary", "oneway": "yes"}))
        self.assertEqual((False, True), ways_of({"highway": "primary", "oneway": "-1"}))
        self.assertEqual((True, False), ways_of({"highway": "primary", "junction": "roundabout"}))
        for closed in ({"highway": "steps"}, {"highway": "service", "access": "private"}, {"highway": "footway", "footway": "crossing"}):
            self.assertIsNone(ways_of(closed))


class EncodeTest(unittest.TestCase):
    def test_the_bytes_the_app_reads(self):
        links = [Link((900, 20), (907, 20), True), Link((10, 4000), (3, 4006), False)]
        content = encode({(1, 65): links, (2, 2): []})
        self.assertEqual(content, encode({(1, 65): links[::-1]}))
        #                      1 tile, 1 * 16384 + 65, 2 links
        expected = MAGIC + bytes([1, 0xC1, 0x80, 0x01, 2])
        # +10, +4000, west 7 both ways, south 6; +890, -3980, east 7 one way, 0
        expected += bytes([20, 0xC0, 0x3E, 26, 12]) + bytes([0xF4, 0x0D, 0x97, 0x3E, 29, 0])
        self.assertEqual(expected, gzip.decompress(content))


if __name__ == "__main__":
    unittest.main()
