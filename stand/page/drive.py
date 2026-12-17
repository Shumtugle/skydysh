#!/usr/bin/env python3
"""
The project page's live drive, written out from the game on the desktop stand.

The way: up the road out of the town (along the last street's column, round the great circle,
between its towers, over the high bridge), a point a meter, with the ground's height under each.
The town along it: the stand shoots it from points along the way, four ways round, twice a moment
apart; every box and ball found the same in both shots of a pair stood still, and the union of
those is the town (the traffic and the people, moving, are left out). Her fists on the wheel are
what the seat adds over the bare street, in the pickup's own frame. The hours' light is taken from
a shot at each of them.

Writes, next to the page's live drive, the town as one binary file (the boxes, then the balls,
19 floats each, grouped by 64 m cells) and the rest as one JSON file (the cells, the way, the
fists, the hours, the seat's eye). Run from anywhere; needs numpy.
"""
import json
import math
import os
import shutil
import subprocess
import sys
import tempfile

import numpy as np

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
OUT = os.path.join(ROOT, 'docs', 'drive')
# the great circle's middle and the radius driven round it; the lane off the road's middle
RING_X, RING_Z, RING_R, LANE = 0.0, 682.0, 22.0, 2.2
# where the shots are taken: every so many meters along the way, so high over it
SHOT_EVERY, SHOT_UP = 25, 3.0
# where the pickup is put to see her fists: on the street, heading north
SEAT_X, SEAT_Z = 3.0, 560.0
HOURS = (1, 40, 55, 68, 80, 92, 110, 120, 128, 140)
LIGHT = ('sun', 'sunColor', 'skyTop', 'skyHorizon', 'skyGlow', 'ambientSky', 'ambientGround', 'fog',
         'fogStart', 'fogScale', 'night', 'grade')


def smooth(t):
    t = max(0.0, min(1.0, t))
    return t * t * (3 - 2 * t)


def route_x(z):
    """The road out's middle (as City.routeX)."""
    t = max(0.0, z - 640.0)
    k = min(1.0, t / 40.0)
    out = smooth((z - 710.0) / 44.0)
    return 18.0 * k * out * math.sin(t / 70.0)


def way():
    """The way, a point a meter (x, z)."""
    pts = [(LANE, 470.0), (LANE, 540.0), (LANE, 610.0), (2.6, 640.0)]
    for a in (-70, -40, -10, 20, 50, 72):
        r = math.radians(a)
        pts.append((RING_X + RING_R * math.cos(r), RING_Z + RING_R * math.sin(r)))
    for z in range(718, 1000, 16):
        pts.append((route_x(z) + LANE, float(z)))

    def cr(p0, p1, p2, p3, t):
        return tuple(0.5 * (2 * p1[i] + (-p0[i] + p2[i]) * t + (2 * p0[i] - 5 * p1[i] + 4 * p2[i] - p3[i]) * t * t
                            + (-p0[i] + 3 * p1[i] - 3 * p2[i] + p3[i]) * t ** 3) for i in range(2))
    dense = []
    for i in range(1, len(pts) - 2):
        for k in range(40):
            dense.append(cr(pts[i - 1], pts[i], pts[i + 1], pts[i + 2], k / 40))
    out, acc = [dense[0]], 0.0
    for a, b in zip(dense, dense[1:]):
        d = math.dist(a, b)
        acc += d
        while acc >= 1.0:
            acc -= 1.0
            t = 1 - acc / d if d else 0
            out.append((a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t))
    return out


def stand(lines, out):
    """Plays a scene on the stand; its log."""
    os.makedirs(out, exist_ok=True)
    scene = os.path.join(out, 'scene.txt')
    with open(scene, 'w') as f:
        f.write('\n'.join(['screen 1096 2560', 'wait 0.4', 'free'] + lines) + '\n')
    r = subprocess.run(['sh', 'stand/run.sh', scene, out], cwd=ROOT, capture_output=True, text=True)
    if r.returncode:
        sys.exit(r.stdout + r.stderr)
    return r.stdout


def load(path, key):
    with open(path) as f:
        j = json.load(f)
    return j, np.array(j[key], dtype=np.float64).reshape(-1, 19)


def still(a, b):
    """What is the same in both."""
    kb = set(tuple(np.round(r, 3)) for r in b)
    return {tuple(np.round(r, 3)): r for r in a if tuple(np.round(r, 3)) in kb}


def cells(arr):
    """The boxes grouped by 64 m cells, the very big ones first, always drawn: [x, z, first, count, always]."""
    big = np.abs(arr[:, 3:6]).max(1) > 30
    cx = np.floor(arr[:, 0] / 64).astype(np.int64)
    cz = np.floor(arr[:, 2] / 64).astype(np.int64)
    order = np.lexsort((cz, cx, ~big))
    arr, big, cx, cz = arr[order], big[order], cx[order], cz[order]
    out, i, n = [], 0, len(arr)
    while i < n:
        j = i
        while j < n and big[j] == big[i] and (big[i] or (cx[j] == cx[i] and cz[j] == cz[i])):
            j += 1
        out.append([0, 0, i, j - i, 1] if big[i] else [int(cx[i]) * 64 + 32, int(cz[i]) * 64 + 32, i, j - i, 0])
        i = j
    return arr, out


def main():
    tmp = tempfile.mkdtemp()
    try:
        pts = way()
        # the ground under the way
        log = stand(['groundline %.3f %.3f %.3f %.3f 1 1' % (x, z, x, z) for x, z in pts], os.path.join(tmp, 'g'))
        ys = [float(l.split()[0].split(':')[1]) for l in log.splitlines() if l.startswith(' ') and ':' in l.split()[0]]
        assert len(ys) == len(pts), 'ground: %d of %d' % (len(ys), len(pts))
        # the town along it
        lines, idx = [], list(range(0, len(pts), SHOT_EVERY)) + [len(pts) - 1]
        for n, i in enumerate(idx):
            x, z = pts[i]
            for ab in 'ab':
                for k, yaw in enumerate((0, 1.5708, 3.1416, -1.5708)):
                    lines += ['eye %.2f %.2f %.2f %s 0' % (x, ys[i] + SHOT_UP, z, yaw), 'shot p%02d%s%d' % (n, ab, k)]
                if ab == 'a':
                    lines.append('wait 0.6')
        cap = os.path.join(tmp, 'c')
        stand(['hour 45'] + lines, cap)
        boxes, balls = {}, {}
        for n in range(len(idx)):
            for k in range(4):
                for key, store in (('boxes', boxes), ('balls', balls)):
                    _, a = load(os.path.join(cap, 'p%02da%d.json' % (n, k)), key)
                    _, b = load(os.path.join(cap, 'p%02db%d.json' % (n, k)), key)
                    store.update(still(a, b))
        shutil.rmtree(cap)
        # her fists on the wheel: what the seat adds over the bare street, in the pickup's frame
        seat = os.path.join(tmp, 's')
        stand(['hour 45', 'eye %s 1.8 %s 0 -0.1' % (SEAT_X, SEAT_Z), 'shot bare', 'drivein %s %s 0' % (SEAT_X, SEAT_Z),
               'eye off', 'shot seat'], seat)
        _, bare = load(os.path.join(seat, 'bare.json'), 'boxes')
        sj, sat = load(os.path.join(seat, 'seat.json'), 'boxes')
        kb = set(tuple(np.round(r, 3)) for r in bare)
        new = np.array([r for r in sat if tuple(np.round(r, 3)) not in kb]).reshape(-1, 19)
        near = (np.hypot(new[:, 0] - SEAT_X, new[:, 2] - SEAT_Z) < 4.5) & (new[:, 1] < 4)
        fists = new[near].astype(np.float32)
        fists[:, 0] -= SEAT_X
        fists[:, 2] -= SEAT_Z
        eye = [round(sj['eye'][0] - SEAT_X, 3), round(sj['eye'][1], 3), round(sj['eye'][2] - SEAT_Z, 3)]
        pitch = round(math.asin(sj['ahead'][1]), 4)
        focal = round(sj['focal'] / sj['w'], 5)
        # the hours' light
        hl = []
        for h in HOURS:
            hl += ['hour %d' % h, 'eye %s 3 600 0 0' % LANE, 'shot h%03d' % h]
        hd = os.path.join(tmp, 'h')
        stand(hl, hd)
        hours = {}
        for h in HOURS:
            j, _ = load(os.path.join(hd, 'h%03d.json' % h), 'boxes')
            hours[h] = {k: j[k] for k in LIGHT}

        bx, cb = cells(np.array(list(boxes.values()), dtype=np.float32))
        bl, cl = cells(np.array(list(balls.values()), dtype=np.float32).reshape(-1, 19))
        os.makedirs(OUT, exist_ok=True)
        with open(os.path.join(OUT, 'town.bin'), 'wb') as f:
            f.write(bx.tobytes() + bl.tobytes())
        path = np.column_stack([[p[0] for p in pts], ys, [p[1] for p in pts]]).round(3).ravel().tolist()
        meta = {'boxes': len(bx), 'balls': len(bl), 'cells': cb, 'ballCells': cl, 'path': path,
                'hands': fists.ravel().round(5).tolist(), 'hours': hours, 'eye': eye, 'pitch': pitch, 'focalPerW': focal}
        with open(os.path.join(OUT, 'drive.json'), 'w') as f:
            json.dump(meta, f, separators=(',', ':'))
        print('%d m of way, %d boxes, %d balls, %d cells, %d fist boxes' % (len(pts), len(bx), len(bl), len(cb), len(fists)))
    finally:
        shutil.rmtree(tmp, ignore_errors=True)


if __name__ == '__main__':
    main()
