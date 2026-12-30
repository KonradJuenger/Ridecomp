#!/usr/bin/env python3
"""Writes jobs.json for render.mjs: python3 site/art/jobs.py <work folder>

bike: parts of the 3D bike seen from the side, 500 px per metre. rider: one body part per picture, in a neutral pose;
the page turns every part around its joint later.
"""
import json
import math
import pathlib
import sys

side = dict(W=900, H=580, D=2, tg=[0, .52, .5], yaw=math.pi / 2, el=0, d=16, ppm=500, px=450, py=300)
bike = {
    "bike": {**side, "parts": ["frame", "phone", "screen", "cassette"]},
    "wheel-sharp": {**side, "parts": ["rear", "front"], "a": .4, "noshadow": True},
    "wheel-blur": {**side, "parts": ["rear", "front"], "avg": 90, "noshadow": True},
    "crank": {**side, "parts": ["crank"], "noshadow": True},
    "pedal": {**side, "parts": ["pedal"], "noshadow": True},
}


def along(angle, length, start):
    return [start[0] + length * math.cos(angle), start[1] + length * math.sin(angle)]


# joints in metres from the rear axle: hip, shoulder, elbow, wrist, knee, ankle, head; F is the direction of the foot
H = [.222, 1.062]
S = [H[0] + .392, H[1] + .302]
E, K = along(-1.25, .292, S), along(-.35, .437, H)
W, A = along(-.36, .268, E), along(-1.9, .428, K)
C = [S[0] + .15, S[1] + .172]
pose = dict(H=H, S=S, E=E, W=W, K=K, A=A, F=[math.cos(-.2), math.sin(-.2)], C=C)


def box(points, margin):
    xs, ys = zip(*points)
    return [round(v, 3) for v in (min(xs) - margin, min(ys) - margin, max(xs) + margin, max(ys) + margin)]


boxes = {
    "torso": [.06, .93, .76, 1.53],
    "upper": box([S, E], .095),
    "fore": [E[0] - .06, W[1] - .1, W[0] + .13, E[1] + .07],
    "head": [S[0] - .09, S[1] - .07, C[0] + .15, C[1] + .17],
    "thigh": box([H, K], .125),
    "shin": box([K, A], .08),
    "foot": [A[0] - .11, A[1] - .14, A[0] + .21, A[1] + .05],
}
rider = {n: dict(part=i, box=b, ppm=1000, aa=3, pose=pose) for i, (n, b) in enumerate(boxes.items())}
(pathlib.Path(sys.argv[1]) / "jobs.json").write_text(json.dumps(dict(bike=bike, rider=rider)))
