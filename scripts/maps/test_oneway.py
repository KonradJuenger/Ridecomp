"""python3 -m unittest scripts/maps/test_oneway.py"""

import gzip
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))

from oneway import MAGIC, Fix, Roads, _tile_of_id, encode, fixes, tile_id, world  # noqa: E402


class FixesTest(unittest.TestCase):
    # As in front of Unpad, Jatinangor: a road from the west splits at (100, 100).
    WEST = [(0, 100), (100, 100)]
    AHEAD = [(100, 100), (150, 120), (200, 130)]
    TURN = [(100, 100), (120, 160), (60, 200)]

    def test_only_the_reversed_half_of_a_joined_line_is_turned(self):
        joined = self.AHEAD[::-1] + self.TURN[1:]
        roads = Roads([self.WEST, self.AHEAD, self.TURN])
        self.assertEqual([Fix((200, 130), 2, (100, 100))], fixes(joined, roads))

    def test_roads_that_come_together(self):
        a, b = self.AHEAD[::-1], self.TURN[::-1]
        roads = Roads([a, b, self.WEST[::-1]])
        self.assertEqual([Fix((100, 100), 2, (60, 200))], fixes(a + self.TURN[1:], roads))

    def test_a_straight_seam(self):
        roads = Roads([[(100, 0), (0, 0)], [(100, 0), (200, 0)]])
        self.assertEqual([Fix((0, 0), 1, (100, 0))], fixes([(0, 0), (100, 0), (200, 0)], roads))

    def test_a_line_that_is_right_or_wholly_wrong(self):
        roads = Roads([self.AHEAD])
        self.assertEqual([], fixes(self.AHEAD, roads))
        self.assertEqual([Fix((200, 130), 2, (100, 100))], fixes(self.AHEAD[::-1], roads))

    def test_a_short_piece_at_the_seam_goes_to_the_road_it_belongs_to(self):
        # (100, 0)-(101, 0) is too short to judge; the roads meet at (100, 0).
        roads = Roads([[(100, 0), (0, 0)], [(100, 0), (101, 0), (200, 0)]])
        line = [(0, 0), (100, 0), (101, 0), (200, 0)]
        self.assertEqual([Fix((0, 0), 1, (100, 0))], fixes(line, roads))

    def test_a_change_where_no_road_ends_is_left_alone(self):
        # The roads run on for 20 past the place where the line changes.
        roads = Roads([[(120, 40), (100, 0), (0, 0)], [(80, 40), (100, 0), (200, 0)]])
        doubts = []
        line = [(0, 0), (100, 0), (200, 0)]
        self.assertEqual([], fixes(line, roads, doubts))
        self.assertEqual([line], doubts)

    def test_a_seam_the_tile_left_out(self):
        # The roads meet at (60, 0), but the tile only has the ends of the straight line.
        roads = Roads([[(60, 0), (0, 0)], [(60, 0), (200, 0), (200, 90)]])
        self.assertEqual([Fix((0, 0), 1, (200, 0), last=(60, 0))], fixes([(0, 0), (200, 0), (200, 90)], roads))
        self.assertEqual(
            [Fix((200, 0), 1, (0, 0), last=(60, 0))],
            fixes([(200, 90), (200, 0), (0, 0)][1:], roads),
        )
        self.assertEqual([Fix((0, 0), 1, (200, 0), first=(60, 0))], fixes([(0, 0), (200, 0)], Roads(
            [[(0, 0), (60, 0)], [(200, 0), (60, 0)]],
        )))

    def test_without_a_clear_road_nothing_is_said(self):
        line = [(100, 0), (0, 0)]
        self.assertEqual([], fixes(line, Roads([[(0, 0), (100, 0)], [(100, 1), (0, 1)]])))
        self.assertEqual([], fixes(line, Roads([[(0, 9), (100, 9)]])))
        self.assertEqual([], fixes(line, Roads([[(0, 0), (0, 100)]])))

    def test_the_other_carriageway_is_not_taken_for_this_one(self):
        roads = Roads([[(0, 0), (100, 0)], [(100, 4), (0, 4)]])
        self.assertEqual([], fixes([(0, 0), (100, 0)], roads))
        self.assertEqual([Fix((0, 4), 1, (100, 4))], fixes([(0, 4), (100, 4)], roads))


class FormatTest(unittest.TestCase):
    def test_tile_numbers(self):
        for tile in ((0, 0), (13_097, 8_508), (16_383, 16_383)):
            self.assertEqual(tile, _tile_of_id(tile_id(*tile)))

    def test_world_position(self):
        x, y = world(-6.93172, 107.77624)
        self.assertEqual((13_097, 8_508), (int(x // 4096), int(y // 4096)))

    def test_encode(self):
        fix = Fix((200, -3), 2, (100, 100))
        corners = [0x90, 0x03, 5, 2, 0xC7, 0x01, 0xCE, 0x01]
        expected = MAGIC + bytes([1, 0xC1, 0x80, 0x01, 1, *corners, 0])
        self.assertEqual(expected, gzip.decompress(encode({(1, 65): [fix, fix], (3, 3): []})))
        cut = fix._replace(first=(199, -2), last=(202, 0))
        expected = MAGIC + bytes([1, 0xC1, 0x80, 0x01, 1, *corners, 3, 1, 2, 4, 6])
        self.assertEqual(expected, gzip.decompress(encode({(1, 65): [cut]})))


if __name__ == "__main__":
    unittest.main()
