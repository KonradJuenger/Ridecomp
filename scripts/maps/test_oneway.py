"""python3 -m unittest scripts/maps/test_oneway.py"""

import gzip
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))

from oneway import MAGIC, REVERSED, SAME, Fix, Roads, _tile_of_id, encode, fixes, tile_id, world  # noqa: E402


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

    def test_a_change_where_the_line_crosses_itself(self):
        # As in Pangkalpinang: round a ring the wrong way and on along a road, and neither ends where they meet.
        ring = [(100, 100), (0, 100), (0, 0), (100, 0), (100, 100)]
        roads = Roads([ring, [(30, -90), (0, 0), (-60, -80)]])
        doubts = []
        line = [(0, 0), (0, 100), (100, 100), (100, 0), (0, 0), (-60, -80)]
        self.assertEqual([Fix((0, 0), 4, (0, 0))], fixes(line, roads, doubts, [line]))
        self.assertEqual([Fix((0, 0), 4, (0, 0))], fixes([(-90, 0), *line], Roads([ring, [(-90, 0), (0, 0), (-60, -80)]])))
        self.assertEqual([], doubts)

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

    def test_a_part_that_looks_like_another_line_is_split(self):
        # Two ways round from (0, 0) to (100, 0) with as many corners; the app only looks at the ends and the number.
        north, south = [(0, 0), (30, -40), (70, -40), (100, 0)], [(0, 0), (30, 40), (70, 40), (100, 0)]
        roads = Roads([north[::-1], south])
        lines = [north, south]
        self.assertEqual([Fix((0, 0), 1, (30, -40)), Fix((30, -40), 2, (100, 0))], fixes(north, roads, others=lines))
        self.assertEqual([], fixes(south, roads, others=lines))
        self.assertEqual([Fix((0, 0), 3, (100, 0))], fixes(north, roads, others=[north, north]))

    def test_a_split_part_keeps_the_seams_at_its_ends(self):
        line = [(0, 0), (100, 0), (200, 40), (300, 40)]
        other = [(0, 0), (100, 90), (200, 90), (300, 40)]
        roads = Roads([[(0, 0), (60, 0)], [(240, 40), (200, 40), (100, 0), (60, 0)], [(240, 40), (300, 40)]])
        self.assertEqual([Fix((0, 0), 3, (300, 40), (60, 0), (240, 40))], fixes(line, roads))
        self.assertEqual(
            [Fix((0, 0), 1, (100, 0), first=(60, 0)), Fix((100, 0), 2, (300, 40), last=(240, 40))],
            fixes(line, roads, others=[line, other]),
        )


class RoundaboutTest(unittest.TestCase):
    """Roundabouts that the packs draw as roads for both ways."""

    RING = [(140, 100), (128, 128), (100, 140), (72, 128), (60, 100), (72, 72), (100, 60), (128, 72), (140, 100)]
    EAST = [(300, 100), (140, 100)]
    WEST = [(60, 100), (-100, 110)]

    def test_a_ring_becomes_one_way(self):
        roads = Roads([self.RING], two_way=[self.EAST, self.WEST])
        self.assertEqual([Fix((140, 100), 8, (140, 100), way=SAME)], fixes(self.RING, roads))
        self.assertEqual([Fix((140, 100), 8, (140, 100), way=REVERSED)], fixes(self.RING[::-1], roads))

    def test_only_the_ring_of_a_line_that_goes_on_along_a_road(self):
        roads = Roads([self.RING], two_way=[self.EAST, self.WEST])
        line = self.EAST + self.RING[1:5] + self.WEST[1:]
        self.assertEqual([Fix((140, 100), 4, (60, 100), way=SAME)], fixes(line, roads))
        self.assertEqual([Fix((60, 100), 4, (140, 100), way=REVERSED)], fixes(line[::-1], roads))

    def test_a_road_that_runs_on_past_the_ring(self):
        # In OpenStreetMap it does not end at the ring; the map's line turns off there.
        past = [(50, -100), (60, 100), (50, 300)]
        roads = Roads([self.RING], two_way=[past])
        self.assertEqual([Fix((60, 100), 2, (100, 60), way=SAME)], fixes([past[0], *self.RING[4:7]], roads))

    def test_roads_at_a_ring_stay_as_they_are(self):
        roads = Roads([self.RING], two_way=[self.EAST, self.WEST])
        for line in (self.EAST, self.WEST, [(300, 300), (400, 300)], [(100, 0), (100, 60)]):
            self.assertEqual([], fixes(line, roads))

    def test_a_road_that_leaves_along_the_ring(self):
        # It runs beside the ring for a while; the ring's own line is still found.
        leaving = [(100, 140), (72, 134), (0, 130)]
        roads = Roads([self.RING], two_way=[leaving])
        self.assertEqual([], fixes(leaving, roads))
        self.assertEqual([Fix((100, 140), 2, (60, 100), way=SAME)], fixes(self.RING[2:5], roads))

    def test_a_path_that_goes_round_outside_the_ring(self):
        # The path in front of it ends beside the ring, not on it: no place to cut.
        ahead = [(300, 100), (143, 100)]
        around = [(round(100 + (x - 100) * 1.075), round(100 + (y - 100) * 1.075)) for x, y in self.RING]
        doubts = []
        ring = self.RING[4:] + self.RING[1:5]  # so that its own ends are on the other side
        self.assertEqual([], fixes(ahead + around[1:], Roads([ring], two_way=[ahead]), doubts))
        self.assertEqual([ahead + around[1:]], doubts)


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
        for way, flags in ((SAME, 12), (REVERSED, 4)):
            expected = MAGIC + bytes([1, 0xC1, 0x80, 0x01, 1, *corners, flags])
            self.assertEqual(expected, gzip.decompress(encode({(1, 65): [fix._replace(way=way)]})))


if __name__ == "__main__":
    unittest.main()
