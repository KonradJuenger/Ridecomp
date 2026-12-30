"""Rules of build-oneway-fixes: which parts of the map packs' lines may be ridden another way than they say.

The Protomaps build joins roads end to end without looking at their direction, so a joined line can hold a part that
OpenStreetMap has the other way round (T32.2). A roundabout is one-way in OpenStreetMap also without a tag that says so;
the packs then have a road for both ways (T32.7). Positions are tile units: 4096 to a side at zoom 14, about 0.6 m each.
"""

import gzip
import math
from collections import defaultdict
from typing import NamedTuple, Optional

ZOOM = 14
SIDE = 1 << ZOOM
EXTENT = 4096

# The roads the app never uses; the same lists as RoadTile.kt.
CLOSED_KINDS = {"highway", "rail", "ferry", "aeroway", "aerialway"}
CLOSED_DETAILS = {"motorway", "motorway_link", "steps", "corridor", "sidewalk", "crossing", "raceway"}
CLOSED_ACCESS = {"no", "private"}

CELL = 32
NEAR = 4.0  # a line in the tile lies this close to its road in OpenStreetMap
CLEARER = 1.5  # a road the other way this much farther off does not count
STEP = 2.0
SHORT = 8.0
MIN_LENGTH = 2.0  # shorter: rounding decides the direction
SEAM = 3.0  # roads are joined at their ends
NOISE = 8.0  # a change of direction shorter than this, not at the ends of roads, is not real
AT_CORNER = 1.0

SAME, REVERSED, UNKNOWN, TWO_WAY = 1, -1, 0, 2


class Fix(NamedTuple):
    """The part of a one-way line from corner `start`, `steps` corners on to `end`, must be turned round.

    With `way` it is a part of a two-way line that is one-way: SAME = as the line is drawn, or REVERSED.

    The tiles leave out corners on straight stretches, also where two roads were joined. `first` and `last` put those
    back: the wrong part then starts at `first`, after `start`, or stops at `last`, before `end`.
    """

    start: tuple
    steps: int
    end: tuple
    first: Optional[tuple] = None
    last: Optional[tuple] = None
    way: Optional[int] = None


# --- reading the packs ---


def _varint(data, at):
    shift = value = 0
    while True:
        byte = data[at]
        at += 1
        value |= (byte & 0x7F) << shift
        if byte < 0x80:
            return value, at
        shift += 7


def _fields(data):
    at = 0
    while at < len(data):
        key, at = _varint(data, at)
        kind = key & 7
        if kind == 0:
            value, at = _varint(data, at)
        elif kind == 2:
            size, at = _varint(data, at)
            value = data[at : at + size]
            at += size
        elif kind in (1, 5):
            size = 8 if kind == 1 else 4
            value = data[at : at + size]
            at += size
        else:
            raise ValueError("Unknown field type")
        yield key >> 3, value


def _varints(data):
    at = 0
    while at < len(data):
        value, at = _varint(data, at)
        yield value


def tile_id(x, y):
    """Position on the Hilbert curve after all tiles of the lower zooms (PMTiles v3)."""
    total = ((1 << (2 * ZOOM)) - 1) // 3
    d, s = 0, SIDE >> 1
    while s:
        rx, ry = int(x & s > 0), int(y & s > 0)
        d += s * s * ((3 * rx) ^ ry)
        if ry == 0:
            if rx:
                x, y = s - 1 - x, s - 1 - y
            x, y = y, x
        s >>= 1
    return total + d


def _tile_of_id(number):
    d = number - ((1 << (2 * ZOOM)) - 1) // 3
    x = y = 0
    s = 1
    while s < SIDE:
        rx = 1 & (d >> 1)
        ry = 1 & (d ^ rx)
        if ry == 0:
            if rx:
                x, y = s - 1 - x, s - 1 - y
            x, y = y, x
        x += s * rx
        y += s * ry
        d >>= 2
        s <<= 1
    return x, y


def tiles_of_pack(path):
    """Yields (x, y, unpacked tile) for every zoom 14 tile of a PMTiles v3 file."""
    first = ((1 << (2 * ZOOM)) - 1) // 3
    with open(path, "rb") as file:
        header = file.read(127)
        if header[:8] != b"PMTiles\x03" or header[97] != 2 or header[98] != 2:
            raise ValueError(f"{path}: not a gzipped PMTiles v3 file")
        number = lambda at: int.from_bytes(header[at : at + 8], "little")  # noqa: E731
        root, root_size, leaves, data = number(8), number(16), number(40), number(56)

        def part(offset, size):
            file.seek(offset)
            return gzip.decompress(file.read(size))

        def walk(offset, size):
            values = list(_varints(part(offset, size)))
            count = values[0]
            ids, runs, sizes, offsets = (values[1 + count * i : 1 + count * (i + 1)] for i in range(4))
            tile = at = 0
            for i in range(count):
                tile += ids[i]
                at = at + sizes[i - 1] if offsets[i] == 0 and i else offsets[i] - 1
                if runs[i] == 0:
                    yield from walk(leaves + at, sizes[i])
                elif tile + runs[i] > first:
                    content = part(data + at, sizes[i])
                    for same in range(max(tile, first), tile + runs[i]):
                        yield (*_tile_of_id(same), content)

        yield from walk(root, root_size)


def rideable_lines(tile):
    """The lines of a tile that the app may use: (tags, corners)."""
    lines = []
    for field, layer in _fields(tile):
        if field != 3:
            continue
        name, extent, features, keys, values = b"", EXTENT, [], [], []
        for part, content in _fields(layer):
            if part == 1:
                name = content
            elif part == 2:
                features.append(content)
            elif part == 3:
                keys.append(content.decode())
            elif part == 4:
                values.append(next((v.decode() for f, v in _fields(content) if f == 1), ""))
            elif part == 5:
                extent = content
        if name != b"roads":
            continue
        if extent != EXTENT:
            raise ValueError("Unexpected tile size")
        for feature in features:
            parts = dict(_fields(feature))
            numbers = list(_varints(parts.get(2, b"")))
            tags = {keys[k]: values[v] for k, v in zip(numbers[::2], numbers[1::2])}
            if (
                parts.get(3) == 2
                and tags.get("kind") not in CLOSED_KINDS
                and tags.get("kind_detail") not in CLOSED_DETAILS
                and tags.get("access") not in CLOSED_ACCESS
            ):
                lines += [(tags, line) for line in _geometry(parts[4])]
    return lines


def _geometry(data):
    numbers = _varints(data)
    lines, x, y = [], 0, 0
    for command in numbers:
        for _ in range(command >> 3):
            dx, dy = next(numbers), next(numbers)
            x += (dx >> 1) ^ -(dx & 1)
            y += (dy >> 1) ^ -(dy & 1)
            if command & 7 == 1:
                lines.append([])
            lines[-1].append((x, y))
    return lines


# --- comparing with OpenStreetMap ---


def world(lat, lon):
    """Tile units from the north-west corner of the world."""
    size = SIDE * EXTENT
    return (lon + 180) / 360 * size, (1 - math.asinh(math.tan(math.radians(lat))) / math.pi) / 2 * size


class Roads:
    """OpenStreetMap's one-way roads around one tile, each a list of positions in riding order.

    With `two_way`, the roads for both ways that meet them, it judges two-way lines: what is not on a one-way road is
    TWO_WAY.
    """

    def __init__(self, ways, two_way=None):
        self._cells = self._by_cell(ways)
        self._two_way = self._by_cell(two_way or ())
        # Where a line can be cut: at the ends of one-way roads, and where a road for both ways meets one.
        met = {spot for way in ways for spot in way}
        cuts = [end for way in ways for end in (way[0], way[-1])]
        cuts += [spot for way in two_way or () for spot in way if spot in met]
        self._ends = defaultdict(list)
        for spot in cuts:
            self._ends[self._cell(spot)].append(spot)
        self.right = SAME if two_way is None else TWO_WAY  # what a line is that needs no fix

    def _by_cell(self, ways):
        cells = defaultdict(list)
        for way in ways:
            for a, b in zip(way, way[1:]):
                length = math.dist(a, b)
                if length < 0.01:
                    continue
                road = (a[0], a[1], (b[0] - a[0]) / length, (b[1] - a[1]) / length, length)
                left, right = sorted((a[0], b[0]))
                top, bottom = sorted((a[1], b[1]))
                for cx in range(int((left - NEAR) // CELL), int((right + NEAR) // CELL) + 1):
                    for cy in range(int((top - NEAR) // CELL), int((bottom + NEAR) // CELL) + 1):
                        cells[cx, cy].append(road)
        return cells

    @staticmethod
    def _cell(spot):
        return int(spot[0] // CELL), int(spot[1] // CELL)

    def ends_near(self, a, b):
        """Places to cut around the stretch from a to b."""
        left, right = sorted((a[0], b[0]))
        top, bottom = sorted((a[1], b[1]))
        for cx in range(int((left - SEAM) // CELL), int((right + SEAM) // CELL) + 1):
            for cy in range(int((top - SEAM) // CELL), int((bottom + SEAM) // CELL) + 1):
                yield from self._ends.get((cx, cy), ())

    def directions(self, a, b):
        """[(distance from a, SAME or REVERSED)] on the way from a to b; places without a clear road are left out."""
        length = math.dist(a, b)
        if length < MIN_LENGTH:
            return []
        ux, uy = (b[0] - a[0]) / length, (b[1] - a[1]) / length
        straight = 0.9 if length >= SHORT else 0.7
        count = int(length // STEP) + 1
        samples = ((part, self._sample(a, b, part, ux, uy, straight)) for part in ((i + 0.5) / count for i in range(count)))
        return [(part * length, verdict) for part, verdict in samples if verdict != UNKNOWN]

    def _sample(self, a, b, part, ux, uy, straight):
        x, y = a[0] + part * (b[0] - a[0]), a[1] + part * (b[1] - a[1])

        def nearest(cells):
            """How far the nearest roads that go the same way and the other way are."""
            same = against = math.inf
            for rx, ry, dx, dy, length in cells.get(self._cell((x, y)), ()):
                along = min(max((x - rx) * dx + (y - ry) * dy, 0), length)
                away = math.hypot(rx + along * dx - x, ry + along * dy - y)
                turn = dx * ux + dy * uy
                if away > NEAR or abs(turn) < straight:
                    continue
                if turn > 0:
                    same = min(same, away)
                else:
                    against = min(against, away)
            return same, against

        same, against = nearest(self._cells)
        both = min(nearest(self._two_way)) if self._two_way else math.inf
        if min(same, against) == math.inf:
            return TWO_WAY if self.right == TWO_WAY else UNKNOWN
        if both + CLEARER <= min(same, against):
            return TWO_WAY
        if same + CLEARER <= min(against, both):
            return SAME
        return REVERSED if against + CLEARER <= min(same, both) else UNKNOWN


class _Cut(NamedTuple):
    """A place on a line, `at` from its start: on the stretch after corner `corner`, or on that corner."""

    at: float
    corner: int
    seam: Optional[tuple]  # None = on the corner


def _cut_between(line, starts, roads, low, high):
    """Where two joined roads meet, between `low` and `high` from the line's start; None when no road ends there."""
    best, best_away = None, SEAM
    for i, (a, b) in enumerate(zip(line, line[1:])):
        length = starts[i + 1] - starts[i]
        if starts[i + 1] < low - NEAR or starts[i] > high + NEAR or length == 0:
            continue
        for end in roads.ends_near(a, b):
            along = ((end[0] - a[0]) * (b[0] - a[0]) + (end[1] - a[1]) * (b[1] - a[1])) / length
            along = min(max(along, 0), length)
            at = starts[i] + along
            spot = (a[0] + (b[0] - a[0]) * along / length, a[1] + (b[1] - a[1]) * along / length)
            away = math.dist(end, spot) + max(low - at, at - high, 0)
            if away >= best_away:
                continue
            best_away = away
            if along <= AT_CORNER:
                best = _Cut(starts[i], i, None)
            elif length - along <= AT_CORNER:
                best = _Cut(starts[i + 1], i + 1, None)
            else:
                best = _Cut(at, i, (round(spot[0]), round(spot[1])))
    return best


def _crossing_between(line, starts, low, high):
    """A corner that the line passes twice, between `low` and `high` from its start: roads were joined there too."""
    return next(
        (_Cut(at, i, None) for i, at in enumerate(starts) if low <= at <= high and line.count(line[i]) > 1),
        None,
    )


def _spans(line, start, end, others):
    """The part from corner `start` to `end`, split until it fits no other part of `others`: the app finds a part by its
    first and last corner and the number of steps, and the two sides of a small ring can have those in common."""
    part, steps = line[start : end + 1], end - start
    looks_like = (
        other[i : i + steps + 1]
        for other in others
        for i in range(len(other) - steps)
        if other[i] == part[0] and other[i + steps] == part[-1]
    )
    if steps == 1 or all(found == part for found in looks_like):
        return [(start, end)]
    middle = (start + end) // 2
    return _spans(line, start, middle, others) + _spans(line, middle, end, others)


def fixes(line, roads, doubts=None, others=()):
    """The parts of a line to change. A change of direction where no road ends and the line does not cross itself goes
    to `doubts`. `others` are the lines of the tile that the app would try the same fixes on."""
    starts = [0.0]
    for a, b in zip(line, line[1:]):
        starts.append(starts[-1] + math.dist(a, b))
    runs = []  # [verdict, from, to]
    for i, (a, b) in enumerate(zip(line, line[1:])):
        for at, verdict in roads.directions(a, b):
            if runs and runs[-1][0] == verdict:
                runs[-1][2] = starts[i] + at
            else:
                runs.append([verdict, starts[i] + at, starts[i] + at])
    if all(verdict == roads.right for verdict, _, _ in runs):
        return []

    # Drop short changes that are not at the ends of roads, then look at what is left again.
    while True:
        cuts = [_cut_between(line, starts, roads, p[2], q[1]) for p, q in zip(runs, runs[1:])]
        noise = next(
            (
                i
                for i, (_, low, high) in enumerate(runs)
                if len(runs) > 1 and high - low < NOISE and None in cuts[max(i - 1, 0) : i + 1]
            ),
            None,
        )
        if noise is None:
            break
        del runs[noise]
        if 0 < noise < len(runs):  # its neighbours say the same
            runs[noise - 1 : noise + 1] = [[runs[noise][0], runs[noise - 1][1], runs[noise][2]]]

    if roads.right == SAME:  # a path for both ways can cross a ring and go round outside it
        cuts = [cut or _crossing_between(line, starts, p[2], q[1]) for cut, p, q in zip(cuts, runs, runs[1:])]
    last = len(line) - 1
    edges = [_Cut(0.0, 0, None), *cuts, _Cut(starts[-1], last, None)]
    result = []
    for (verdict, _, _), start, stop in zip(runs, edges, edges[1:]):
        if verdict == roads.right:
            continue
        if start is None or stop is None or start.at >= stop.at:
            if doubts is not None:
                doubts.append(line)
            continue
        end = stop.corner + (stop.seam is not None)
        way = verdict if roads.right == TWO_WAY else None
        for a, b in _spans(line, start.corner, end, others):
            first = start.seam if a == start.corner else None
            result.append(Fix(line[a], b - a, line[b], first, stop.seam if b == end else None, way))
    return result


# --- the file the app reads ---

MAGIC = b"RCOW\x01"


def _write_varint(out, value):
    while value > 0x7F:
        out.append(value & 0x7F | 0x80)
        value >>= 7
    out.append(value)


def _write_zigzag(out, value):
    _write_varint(out, value << 1 if value >= 0 else (-value << 1) - 1)


def _order(fix):
    return fix.start, fix.steps, fix.end, fix.first or (), fix.last or (), fix.way or 0


def encode(by_tile):
    """by_tile: {(x, y): [Fix]}; read by DirectionFixes.kt. The same input always gives the same bytes."""
    out = bytearray(MAGIC)
    tiles = sorted((x * SIDE + y, sorted(set(items), key=_order)) for (x, y), items in by_tile.items() if items)
    _write_varint(out, len(tiles))
    last = 0
    for number, items in tiles:
        _write_varint(out, number - last)
        last = number
        _write_varint(out, len(items))
        for start, steps, end, first, last_seam, way in items:
            _write_zigzag(out, start[0])
            _write_zigzag(out, start[1])
            _write_varint(out, steps)
            _write_zigzag(out, end[0] - start[0])
            _write_zigzag(out, end[1] - start[1])
            flags = (first is not None) + 2 * (last_seam is not None) + 4 * (way is not None) + 8 * (way == SAME)
            _write_varint(out, flags)
            for seam in (first, last_seam):
                if seam is not None:
                    _write_zigzag(out, seam[0] - start[0])
                    _write_zigzag(out, seam[1] - start[1])
    return gzip.compress(bytes(out), 9, mtime=0)
