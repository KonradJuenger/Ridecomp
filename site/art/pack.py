#!/usr/bin/env python3
"""Turns the renders into the pictures of the opening: python3 site/art/pack.py <work folder> <img folder of the gh-pages checkout>

Needs Pillow. Prints the RIG line of site/opening.js: size of each part, its joint, and its angle in the render.
"""
import json
import math
import pathlib
import sys

from PIL import Image, ImageChops

work, out = map(pathlib.Path, sys.argv[1:3])
jobs = json.loads((work / "jobs.json").read_text())
pose = jobs["rider"]["torso"]["pose"]
RIDER = .64  # pixels in the page picture per pixel in the render
SIDE = 1000  # bike renders: pixels per metre
BB, FRONT, WHEEL = (404, 270), (990, 340), 352  # crank and front hub from the rear contact point, wheel radius, in mm
rig = {}


def load(name):
    return Image.open(work / f"{name}.png").convert("RGBA")


def save(im, name, quality, alpha=80):
    im.save(out / f"{name}.webp", quality=quality, method=6, alpha_quality=alpha)


def spot(mm):  # position in a bike render: the rear contact point is at 200, 560 of 900 x 580, drawn twice as large
    return 400 + mm[0], 1120 - mm[1]


def cut(im, centre, r):
    x, y = centre
    return im.crop((x - r, y - r, x + r, y + r))


def feather(im, box, a, b, lo, hi):
    """fades the start of a limb, so the joint has no seam"""
    w, h = im.size
    length = math.hypot(b[0] - a[0], b[1] - a[1])
    ux, uy = (b[0] - a[0]) / length, (b[1] - a[1]) / length
    fade = [round(255 * t * t * (3 - 2 * t)) for t in (i / 1000 for i in range(1001))]
    mask = Image.new("L", (w, h))
    mask.putdata([fade[max(0, min(1000, int(((box[0] + (x + .5) / 1000 - a[0]) * ux + (box[3] - (y + .5) / 1000 - a[1]) * uy - lo) / (hi - lo) * 1000)))]
                  for y in range(h) for x in range(w)])
    im.putalpha(ImageChops.multiply(im.getchannel("A"), mask))
    return im


def angle(a, b):
    return math.atan2(pose[b][1] - pose[a][1], pose[b][0] - pose[a][0])


bike = load("bike")
save(bike.resize((round(bike.width * .56 / 6) * 6, round(bike.height * .56 / 4) * 4), Image.LANCZOS), "bike-s", 80, 70)
for name, quality, alpha in (("wheel-sharp", 74, 70), ("wheel-blur", 45, 35)):
    wheel = cut(load(name), spot(FRONT), WHEEL)
    save(wheel.resize((round(wheel.width * .56 / 6) * 6, round(wheel.height * .56 / 4) * 4), Image.LANCZOS), name + "-s", quality, alpha)

# part: joint it turns around, angle in the render, and where it fades in (from, towards, start, end in metres)
parts = {
    "torso": ("H", 0, None), "head": ("S", 0, None), "foot": ("A", math.atan2(pose["F"][1], pose["F"][0]), None),
    "upper": ("S", angle("S", "E"), ("S", "E", -.06, 0)), "fore": ("E", angle("E", "W"), ("E", "W", -.03, .022)),
    "thigh": ("H", angle("H", "K"), ("H", "K", -.096, -.074)), "shin": ("K", angle("K", "A"), ("K", "A", -.032, .024)),
}
for name, (joint, turn, fade) in parts.items():
    im, box = load(name), jobs["rider"][name]["box"]
    if fade:
        im = feather(im, box, pose[fade[0]], pose[fade[1]], *fade[2:])
    edge = im.getchannel("A").point(lambda v: 255 if v > 4 else 0).getbbox()
    im = im.crop(edge)
    w, h = im.width / 1000, im.height / 1000
    save(im.resize((round(w * 1000 * RIDER), round(h * 1000 * RIDER)), Image.LANCZOS), "r-" + name, 82)
    rig[name] = [round(v, 4) for v in (w, h, pose[joint][0] - box[0] - edge[0] / 1000, box[3] - edge[1] / 1000 - pose[joint][1], turn)]

# the near arm with the rings, the far arm, one pedal
r = round(.2 * SIDE)
crank = cut(load("crank"), spot(BB), r)
for name, keep in (("k-crank", lambda x, y: math.hypot(x, y) <= 107 or y >= 0), ("k-arm", lambda x, y: y <= -106)):
    mask = Image.new("L", crank.size)
    mask.putdata([255 if keep(x - r, y - r) else 0 for y in range(2 * r) for x in range(2 * r)])
    arm = crank.copy()
    arm.putalpha(ImageChops.multiply(crank.getchannel("A"), mask))
    save(arm.resize((round(2 * r * RIDER),) * 2, Image.LANCZOS), name, 76)
pedal = load("pedal")
edge = pedal.getbbox()
pedal = pedal.crop(edge)
save(pedal.resize((round(pedal.width * RIDER), round(pedal.height * RIDER)), Image.LANCZOS), "k-pedal", 82)
rig["pedal"] = [pedal.width / 1000, pedal.height / 1000, (spot(BB)[0] - edge[0]) / 1000, (spot(BB)[1] - edge[1]) / 1000, 0]
print("RIG=" + json.dumps(rig, separators=(",", ":")))

if (work / "still.png").exists():  # from still.mjs
    still = load("still")
    still = still.crop(still.getchannel("A").point(lambda v: 255 if v > 12 else 0).getbbox())
    still = still.resize((360, round(still.height * 360 / still.width)), Image.LANCZOS)
    still.putalpha(still.getchannel("A").point(lambda v: 0 if v < 10 else 255 if v > 245 else v))
    save(still, "rider-s", 66, 60)
