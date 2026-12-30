"""Short road connections that OpenStreetMap has and the map packs lack (T32.6).

The makers of the tiles cut roads at their junctions and drop pieces shorter than about 5 m: mostly small bridges and
the last meters before a junction. The app then takes the road for broken. Used by build-road-links; the file is read
by RoadLinks.kt.
"""

import gzip
import math
from collections import defaultdict
from typing import NamedTuple

from oneway import CLOSED_ACCESS, SIDE, _write_varint, _write_zigzag

CLOSED = {
    "motorway", "motorway_link", "steps", "corridor", "raceway", "construction", "proposed", "platform", "abandoned",
    "razed", "elevator", "bus_stop", "rest_area", "services", "planned", "disused", "bridleway", "busway", "bus_guideway",
}  # fmt: skip
CLOSED_FOOTWAYS = {"sidewalk", "crossing"}

# In tile units, about 0.6 m.
CELL = 16
NEAR = 2.5  # a line in the tile lies this close to its road in OpenStreetMap; as JOIN_END_M in WayBackConfig.kt
ALONG = 0.85  # a line that covers a road goes this part of its length with it


class Link(NamedTuple):
    """A road between two corners in tile units; only a meeting place when they are the same."""

    start: tuple
    end: tuple
    one_way: bool


def ways_of(tags):
    """(with the line, against the line); None when the app does not ride it."""
    kind = tags.get("highway")
    if kind in CLOSED or tags.get("footway") in CLOSED_FOOTWAYS or tags.get("access") in CLOSED_ACCESS:
        return None
    if tags.get("area") == "yes":
        return None
    circle = tags.get("junction") in ("roundabout", "circular")
    one_way = tags.get("oneway", "yes" if circle else "no")
    return one_way not in ("-1", "reverse"), one_way not in ("yes", "true", "1")


def level_of_way(tags):
    return (tags.get("bridge", "no") != "no") - (tags.get("tunnel", "no") != "no")


def level_of_line(tags):
    return ("is_bridge" in tags) - ("is_tunnel" in tags)


class Lines:
    """The rideable lines of one tile around the places in [spots]."""

    def __init__(self, lines, spots):
        self.lines = lines
        self.cells = {cell: [] for x, y in spots for cell in _cells(x, y, x, y)}
        for number, (_, line) in enumerate(lines):
            for i, (a, b) in enumerate(zip(line, line[1:])):
                left, right = sorted((a[0], b[0]))
                top, bottom = sorted((a[1], b[1]))
                for cell in _cells(left, top, right, bottom):
                    if cell in self.cells:
                        self.cells[cell].append((number, i))

    def _around(self, spot):
        """{line: [its pieces near the spot]}"""
        found = defaultdict(set)
        for number, i in self.cells.get((int(spot[0] // CELL), int(spot[1] // CELL)), ()):
            found[number].add(i)
        return found

    def _place(self, number, pieces, spot):
        """(how far off, how far along the line)"""
        line = self.lines[number][1]
        off, part, i = min((*_nearest(spot, line[i], line[i + 1]), i) for i in pieces)
        before = sum(math.dist(a, b) for a, b in zip(line[:i], line[1 : i + 1]))
        return off, before + part * math.dist(line[i], line[i + 1])

    def draw(self, start, end, one_way):
        """True when one line goes from start to end; a one-way line does not draw a road for both ways."""
        first, last = self._around(start), self._around(end)
        length = math.dist(start, end)
        for number in first.keys() & last.keys():
            off_start, at_start = self._place(number, first[number], start)
            off_end, at_end = self._place(number, last[number], end)
            # One-way roads that run the wrong way in the map are put right by oneway-fixes.bin.
            is_both_ways = self.lines[number][0].get("oneway") != "yes"
            if (
                max(off_start, off_end) <= NEAR
                and abs(at_end - at_start) >= ALONG * length
                and (one_way or is_both_ways)
            ):
                return True
        return False

    def join_levels(self, spot):
        """True when the app joins the bridge and the road that meet here, or when one of them is not drawn."""
        near = [n for n, pieces in self._around(spot).items() if self._place(n, pieces, spot)[0] <= NEAR]
        levels = {level_of_line(self.lines[n][0]) for n in near}
        if len(levels) < 2:
            return True
        for one in near:
            for end in (self.lines[one][1][0], self.lines[one][1][-1]):
                if math.dist(end, spot) > NEAR:
                    continue
                for other in near:
                    if level_of_line(self.lines[other][0]) != level_of_line(self.lines[one][0]) and any(
                        math.dist(end, corner) <= NEAR for corner in self.lines[other][1]
                    ):
                        return True
        return False


def _cells(left, top, right, bottom):
    for x in range(int((left - NEAR) // CELL), int((right + NEAR) // CELL) + 1):
        for y in range(int((top - NEAR) // CELL), int((bottom + NEAR) // CELL) + 1):
            yield x, y


def _nearest(spot, a, b):
    """(distance, part of the piece from a to b)"""
    dx, dy = b[0] - a[0], b[1] - a[1]
    squared = dx * dx + dy * dy
    part = 0.0 if squared == 0 else ((spot[0] - a[0]) * dx + (spot[1] - a[1]) * dy) / squared
    part = min(1.0, max(0.0, part))
    return math.hypot(a[0] + part * dx - spot[0], a[1] + part * dy - spot[1]), part


def missing(lines, roads, meetings):
    """The links a tile needs. lines: rideable_lines; roads: [(start, end, one_way)]; meetings: where levels change."""
    if not lines:
        return []
    drawn = Lines(lines, [spot for start, end, _ in roads for spot in (start, end)] + meetings)
    links = [Link(_corner(a), _corner(b), one_way) for a, b, one_way in roads if not drawn.draw(a, b, one_way)]
    links += [Link(_corner(spot), _corner(spot), False) for spot in meetings if not drawn.join_levels(spot)]
    return links


def _corner(spot):
    return round(spot[0]), round(spot[1])


MAGIC = b"RCRL\x01"


def encode(by_tile):
    """by_tile: {(x, y): [Link]}. The same input always gives the same bytes."""
    out = bytearray(MAGIC)
    tiles = sorted((x * SIDE + y, sorted(set(links))) for (x, y), links in by_tile.items() if links)
    _write_varint(out, len(tiles))
    last = 0
    for number, links in tiles:
        _write_varint(out, number - last)
        last = number
        _write_varint(out, len(links))
        x = y = 0
        for start, end, one_way in links:
            _write_zigzag(out, start[0] - x)
            _write_zigzag(out, start[1] - y)
            x, y = start
            east = end[0] - x
            _write_varint(out, (east << 1 if east >= 0 else (-east << 1) - 1) << 1 | one_way)
            _write_zigzag(out, end[1] - y)
    return gzip.compress(bytes(out), 9, mtime=0)
