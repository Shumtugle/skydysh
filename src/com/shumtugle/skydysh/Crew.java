package com.shumtugle.skydysh;

/**
 * The town's brums at work on foot, round wherever she is: in a cell now and then one up a
 * ladder at a lamp post mending its lamp, sparks at its head; at some crossings one painting the
 * zebra afresh, pushing his little cart of paint across the street between cones, the bars white
 * and new behind him (the cars stop for him and go round); along some blocks one walking the
 * pavement on an errand, a toolbox in his hand. Their brick of every colour the town's brums
 * have. Which cell has which is the cell's own, the same every time she passes. They are drawn,
 * not walls.
 *
 * Cars knotted at a crossing a while (see Cars.jammedNear): the nearest of them on foot (not the
 * one up a ladder) leaves his work, walks to the first car, takes hold of it and pulls it back onto
 * its own lane, square along its street and clear of the crossing; then the next, if there is one
 * near; then back to his work. Brums are heavy and strong.
 */
final class Crew {
    static final int LAMP = 0, LINES = 1, ERRAND = 2;
    /** So many at most at once; the cells looked over round hers, so many each way. */
    static final int MOST = 14, REACH = 2;
    /** The painter's pace across the street; how long he stands at each end; the walker's pace and how far along. */
    static final float PAINTING = 0.55f, REST = 4f, WALKING = 1.5f, ERRAND_FROM = 12f, ERRAND_TO = 52f;
    /** The ladder: how far out from the post its foot; how high he stands on it. */
    static final float LADDER_OUT = 1.1f, ON_LADDER = 1.9f;

    final int[] job = new int[MOST], brick = new int[MOST];
    final float[] x = new float[MOST], z = new float[MOST], yaw = new float[MOST];
    // each one's own: where his work is (a lamp, a zebra's line from a to b, a pavement from a to b)
    private final float[] ax = new float[MOST], az = new float[MOST], bx = new float[MOST], bz = new float[MOST];
    private final float[] u = new float[MOST], dir = new float[MOST], rest = new float[MOST], walked = new float[MOST];
    int n;
    private int ci = Integer.MIN_VALUE, cj;

    // the one pulling cars out of a knot: who (-1, none), what he is doing, the car, from where to where
    static final int TO_CAR = 0, PULLING = 1, BACK = 2;
    /** How far a brum comes to a knot from; how near her the knot is to be seen to; how fast he goes to it; how long a pull. */
    static final float FIX_FROM = 80f, FIX_NEAR = 110f, HURRY = 3.4f, PULL_S = 2.4f;
    int fixer = -1;
    private int fixing, fixCar;
    private float fixT, look;
    private final float[] from = new float[4], to = new float[3], carAt = new float[4];
    private float homeX, homeZ, homeYaw, side;

    /** The brick of the brum whose work is keyed so (its own mix, apart from which work it is). */
    private static int brickOf(int h) {
        int m = h * 0x2C1B3C6D;
        m ^= m >>> 12;
        m *= 0x297A2D39;
        m ^= m >>> 15;
        return Cars.BRUM[(m & 0x7FFFFFFF) % Cars.BRUM.length];
    }

    private static int hash(int i, int j, int salt) {
        int h = i * 73856093 ^ j * 19349663 ^ salt * 83492791;
        h ^= h >>> 13;
        h *= 0x5BD1E995;
        return (h ^ (h >>> 15)) & 0x7FFFFFFF;
    }

    /** Their places round (px, pz): looked over again when she comes into another cell. */
    void update(float dt, City city, float px, float pz, Cars cars) {
        int i = City.index(px), j = City.index(pz);
        if (i != ci || j != cj) {
            letGo(cars);
            place(city, i, j);
        }
        if (cars != null) fix(dt, cars, px, pz);
        for (int k = 0; k < n; k++) {
            if (k == fixer) continue;
            switch (job[k]) {
                case LINES: {
                    if (rest[k] > 0f) {
                        rest[k] -= dt;
                        if (rest[k] <= 0f) {
                            dir[k] = -dir[k];
                            u[k] = dir[k] > 0f ? 0f : 1f;
                        }
                        break;
                    }
                    float len = (float) Math.hypot(bx[k] - ax[k], bz[k] - az[k]);
                    u[k] += dir[k] * PAINTING * dt / len;
                    walked[k] += PAINTING * dt;
                    if (u[k] > 1f || u[k] < 0f) {
                        u[k] = Math.max(0f, Math.min(1f, u[k]));
                        rest[k] = REST;
                    }
                    x[k] = ax[k] + (bx[k] - ax[k]) * u[k];
                    z[k] = az[k] + (bz[k] - az[k]) * u[k];
                    yaw[k] = (float) Math.atan2((bx[k] - ax[k]) * dir[k], (bz[k] - az[k]) * dir[k]);
                    break;
                }
                case ERRAND: {
                    if (rest[k] > 0f) {
                        rest[k] -= dt;
                        if (rest[k] <= 0f) dir[k] = -dir[k];
                        break;
                    }
                    float len = (float) Math.hypot(bx[k] - ax[k], bz[k] - az[k]);
                    u[k] += dir[k] * WALKING * dt / len;
                    walked[k] += WALKING * dt;
                    if (u[k] > 1f || u[k] < 0f) {
                        u[k] = Math.max(0f, Math.min(1f, u[k]));
                        rest[k] = 1.5f;
                    }
                    x[k] = ax[k] + (bx[k] - ax[k]) * u[k];
                    z[k] = az[k] + (bz[k] - az[k]) * u[k];
                    yaw[k] = (float) Math.atan2((bx[k] - ax[k]) * dir[k], (bz[k] - az[k]) * dir[k]);
                    break;
                }
                default:
                    break;
            }
        }
    }

    /** The knot's puller let go of his car (she has gone on), and back at his work at once. */
    private void letGo(Cars cars) {
        if (fixer < 0) return;
        if (fixing == PULLING && cars != null) cars.hold(fixCar, false);
        x[fixer] = homeX;
        z[fixer] = homeZ;
        yaw[fixer] = homeYaw;
        fixer = -1;
    }

    /** A step of the knot's puller: a knot looked for now and then; to its car, the pull, the next, back. */
    private void fix(float dt, Cars cars, float px, float pz) {
        if (fixer < 0) {
            if ((look -= dt) > 0f) return;
            look = 1f;
            int c = cars.jammedNear(px, pz, FIX_NEAR);
            if (c < 0) return;
            cars.where(c, carAt);
            int best = -1;
            float bd = FIX_FROM * FIX_FROM;
            for (int k = 0; k < n; k++) {
                if (job[k] == LAMP) continue;
                float dx = x[k] - carAt[0], dz = z[k] - carAt[1], dd = dx * dx + dz * dz;
                if (dd < bd) {
                    bd = dd;
                    best = k;
                }
            }
            if (best < 0) return;
            fixer = best;
            homeX = x[best];
            homeZ = z[best];
            homeYaw = yaw[best];
            fixCar = c;
            fixing = TO_CAR;
            fixT = 0f;
            return;
        }
        int k = fixer;
        fixT += dt;
        // its car gone out of the town round her: back to his work
        if (fixing != BACK && !cars.live(fixCar)) {
            fixing = BACK;
            fixT = 0f;
        }
        switch (fixing) {
            case TO_CAR: {
                cars.where(fixCar, carAt);
                // to its side: whichever side of it he comes from
                float fx = (float) Math.sin(carAt[2]), fz = (float) Math.cos(carAt[2]);
                float sx = fz, sz = -fx;
                side = (x[k] - carAt[0]) * sx + (z[k] - carAt[1]) * sz >= 0f ? 1f : -1f;
                float tx = carAt[0] + sx * side * 1.7f, tz = carAt[1] + sz * side * 1.7f;
                if (walk(k, tx, tz, HURRY * dt) || fixT > 40f) {
                    if (fixT > 40f) {
                        fixer = -1;
                        x[k] = homeX;
                        z[k] = homeZ;
                        return;
                    }
                    cars.hold(fixCar, true);
                    cars.where(fixCar, from);
                    cars.laneOf(fixCar, to);
                    fixing = PULLING;
                    fixT = 0f;
                }
                break;
            }
            case PULLING: {
                float u = Math.min(1f, fixT / PULL_S), e = u * u * (3f - 2f * u);
                float cx = from[0] + (to[0] - from[0]) * e, cz = from[1] + (to[1] - from[1]) * e;
                float h = from[2] + turn(from[2], to[2]) * e;
                cars.putCar(fixCar, cx, cz, h);
                // he at its side, hands on it, walking it along
                float sx = (float) Math.cos(h), sz = -(float) Math.sin(h);
                x[k] = cx + sx * side * 1.5f;
                z[k] = cz + sz * side * 1.5f;
                yaw[k] = (float) Math.atan2(cx - x[k], cz - z[k]);
                walked[k] += (float) Math.hypot(to[0] - from[0], to[1] - from[1]) / PULL_S * dt;
                if (u >= 1f) {
                    cars.hold(fixCar, false);
                    // the next of the knot, if one is near; else back to his work
                    int c = cars.jammedNear(x[k], z[k], 22f);
                    if (c >= 0) {
                        fixCar = c;
                        fixing = TO_CAR;
                    } else fixing = BACK;
                    fixT = 0f;
                }
                break;
            }
            default:
                if (walk(k, homeX, homeZ, HURRY * 0.7f * dt) || fixT > 40f) {
                    x[k] = homeX;
                    z[k] = homeZ;
                    yaw[k] = homeYaw;
                    fixer = -1;
                }
                break;
        }
    }

    /** One a step of so far toward (tx, tz); true when he is there. */
    private boolean walk(int k, float tx, float tz, float step) {
        float dx = tx - x[k], dz = tz - z[k], l = (float) Math.hypot(dx, dz);
        if (l < 0.3f) return true;
        float s = Math.min(l, step);
        x[k] += dx / l * s;
        z[k] += dz / l * s;
        yaw[k] = (float) Math.atan2(dx, dz);
        walked[k] += s;
        return false;
    }

    private static float turn(float a, float b) {
        float d = b - a;
        while (d > Math.PI) d -= 2f * (float) Math.PI;
        while (d < -Math.PI) d += 2f * (float) Math.PI;
        return d;
    }

    /** Who works where round cell (i, j): each cell's own work, if any. */
    private void place(City city, int i, int j) {
        ci = i;
        cj = j;
        n = 0;
        for (int b = j - REACH; b <= j + REACH && n < MOST; b++)
            for (int a = i - REACH; a <= i + REACH && n < MOST; a++) {
                if (!City.block(a, b) || City.quarter(a, b)) continue;
                int h = hash(a, b, 0xC4E3);
                int what = (h >>> 3) % 6;
                if (what == 0) lamp(city, a, b, h);
                else if (what == 1 && Crossings.street(a, b, true) && Crossings.zebraAt(city, a, b, true, Crossings.END)) lines(a, b, h);
                else if ((what == 2 || what == 3) && n < MOST) errand(a, b, h);
            }
    }

    private void lamp(City city, int a, int b, int h) {
        City.Cell c = city.cell(a, b);
        if (c == null || c.lampN == 0) return;
        int q = (h >>> 4) % c.lampN;
        float lx = c.lamps[q * 2], lz = c.lamps[q * 2 + 1];
        int k = n++;
        job[k] = LAMP;
        brick[k] = brickOf(h);
        ax[k] = lx;
        az[k] = lz;
        // the ladder's foot on the pavement side of the post (away from the road: into the block)
        float fx = lx - (a * City.CELL + City.CELL * 0.5f), fz = lz - (b * City.CELL + City.CELL * 0.5f), l = (float) Math.hypot(fx, fz);
        bx[k] = lx - fx / l * LADDER_OUT;
        bz[k] = lz - fz / l * LADDER_OUT;
        x[k] = bx[k] + (lx - bx[k]) * 0.35f;
        z[k] = bz[k] + (lz - bz[k]) * 0.35f;
        yaw[k] = (float) Math.atan2(lx - bx[k], lz - bz[k]);
    }

    private void lines(int a, int b, int h) {
        int k = n++;
        job[k] = LINES;
        brick[k] = brickOf(h);
        // the zebra on the street along the cell's west edge, at its south end: across it
        float sx = a * City.CELL, zz = b * City.CELL + Crossings.END;
        ax[k] = sx - City.ROAD + 0.8f;
        bx[k] = sx + City.ROAD - 0.8f;
        az[k] = bz[k] = zz;
        u[k] = (h >>> 5 & 0xFF) / 255f;
        dir[k] = (h & 1) == 0 ? 1f : -1f;
        rest[k] = 0f;
        x[k] = ax[k] + (bx[k] - ax[k]) * u[k];
        z[k] = zz;
    }

    private void errand(int a, int b, int h) {
        int k = n++;
        job[k] = ERRAND;
        brick[k] = brickOf(h);
        // the pavement along the cell's west edge, inside the curb
        float px = a * City.CELL + City.CURB + 1.3f;
        ax[k] = bx[k] = px;
        az[k] = b * City.CELL + ERRAND_FROM;
        bz[k] = b * City.CELL + ERRAND_TO;
        u[k] = (h >>> 6 & 0xFF) / 255f;
        dir[k] = (h & 2) == 0 ? 1f : -1f;
        x[k] = px;
        z[k] = az[k] + (bz[k] - az[k]) * u[k];
    }

    /** Whether one is in the road at (px, pz) or near: the cars stop short of him. The nearest such into out (x, z); false if none. */
    boolean inRoad(float px, float pz, float[] out) {
        float best = 30f * 30f;
        boolean any = false;
        for (int k = 0; k < n; k++) {
            if (job[k] != LINES && k != fixer) continue;
            float dx = x[k] - px, dz = z[k] - pz, dd = dx * dx + dz * dz;
            if (dd < best) {
                best = dd;
                out[0] = x[k];
                out[1] = z[k];
                any = true;
            }
        }
        return any;
    }

    void draw(DrawList d, float time, float ex, float ez, float fx, float fz) {
        for (int k = 0; k < n; k++) {
            float dx = x[k] - ex, dz = z[k] - ez;
            if (dx * fx + dz * fz < -6f || dx * dx + dz * dz > 150f * 150f) continue;
            int b = brick[k];
            if (b == Frida.BLACK) Frida.black = true;
            else if (b == Frida.VIOLET) Frida.violet = true;
            else Frida.tint = b;
            float g = City.WALK_TOP;
            if (k == fixer) {
                // pulling a car out of a knot, or on his way to it or back: in the road
                if (job[k] == LINES) zebraLeft(d, k);
                boolean pulling = fixing == PULLING;
                Frida.draw(d, x[k], 0.01f, z[k], yaw[k] + (float) Math.PI, Chase.SIZE, pulling ? Frida.HOLD : "walk", pulling ? time : walked[k] * 1.1f);
                Frida.black = Frida.violet = false;
                Frida.tint = 0;
                continue;
            }
            switch (job[k]) {
                case LAMP:
                    ladder(d, k);
                    Frida.draw(d, x[k], g + ON_LADDER, z[k], yaw[k] + (float) Math.PI, Chase.SIZE, Frida.HOLD, time);
                    // sparks at the lamp's head now and then
                    if ((time * 3.7f + k) % 2.2f < 0.35f)
                        for (int s = 0; s < 4; s++) {
                            float a = time * 23f + s * 1.7f + k;
                            d.box(ax[k] + (float) Math.sin(a) * 0.25f, g + 4.3f - s * 0.12f, az[k] + (float) Math.cos(a) * 0.25f, 0.03f, 0.03f, 0.03f, null,
                                    s % 2 == 0 ? 0xFFF2A0 : 0xFFB040, DrawList.GLOW);
                        }
                    break;
                case LINES:
                    zebra(d, k, time);
                    Frida.draw(d, x[k], 0.01f, z[k], yaw[k] + (float) Math.PI, Chase.SIZE, rest[k] > 0f ? "idle" : "walk", rest[k] > 0f ? time : walked[k] * 0.9f);
                    break;
                default: {
                    Frida.draw(d, x[k], g, z[k], yaw[k] + (float) Math.PI, Chase.SIZE, rest[k] > 0f ? "idle" : "walk", rest[k] > 0f ? time : walked[k] * 1.33f);
                    // a toolbox at his side
                    float sx = (float) Math.cos(yaw[k]), sz = -(float) Math.sin(yaw[k]);
                    d.box(x[k] + sx * 0.75f, g + 0.75f, z[k] + sz * 0.75f, 0.12f, 0.14f, 0.3f, new float[] {(float) Math.cos(yaw[k]), 0f, (float) Math.sin(yaw[k]), 0f, 1f, 0f,
                            -(float) Math.sin(yaw[k]), 0f, (float) Math.cos(yaw[k])}, 0xC0392B, DrawList.PAINT);
                    break;
                }
            }
            Frida.black = Frida.violet = false;
            Frida.tint = 0;
        }
    }

    /** The ladder leant from its foot on the pavement to the lamp post, under its head. */
    private void ladder(DrawList d, int k) {
        float lx = ax[k], lz = az[k], fx = bx[k], fz = bz[k], g = City.WALK_TOP, top = 3.9f;
        float dx = lx - fx, dz = lz - fz, l = (float) Math.hypot(dx, dz);
        float len = (float) Math.sqrt(l * l + top * top);
        float[] fr = Tower.lineFrame(dx / len, top / len, dz / len);
        float sx = -dz / l * 0.28f, sz = dx / l * 0.28f;
        for (int e = -1; e <= 1; e += 2)
            d.box((lx + fx) * 0.5f + sx * e, g + top * 0.5f, (lz + fz) * 0.5f + sz * e, 0.035f, len * 0.5f, 0.035f, fr, 0xB8B4AA, DrawList.PAINT);
        for (float t = 0.3f; t < len - 0.1f; t += 0.32f) {
            float q = t / len;
            d.box(fx + dx * q, g + top * q, fz + dz * q, Math.abs(sx) + 0.02f, 0.02f, Math.abs(sz) + 0.02f, null, 0xB8B4AA, DrawList.PAINT);
        }
    }

    /** The painter's work: cones at the zebra's ends, his cart before him, the bars behind him white and new. */
    private void zebra(DrawList d, int k, float time) {
        float y = 0.02f;
        for (int e = 0; e < 2; e++) {
            float cx = e == 0 ? ax[k] - 0.6f : bx[k] + 0.6f;
            for (int s = -1; s <= 1; s += 2) cone(d, cx, az[k] + s * (Crossings.HALF + 0.6f));
        }
        // the bars from where he began this way to where he is: fresh
        float from = dir[k] > 0f ? 0f : 1f;
        float lo = Math.min(from, u[k]), hi = Math.max(from, u[k]);
        float len = bx[k] - ax[k];
        for (float t = ax[k] + 0.55f; t < bx[k]; t += Crossings.PITCH) {
            float q = (t - ax[k]) / len;
            if (q < lo || q > hi) continue;
            d.box(t, y + 0.012f, az[k], Crossings.BAR, 0.006f, Crossings.HALF, null, 0xFFFFFF, DrawList.PAINT);
        }
        // the cart: a little white box on wheels, its handle to him
        float fx = (float) Math.sin(yaw[k]), fz = (float) Math.cos(yaw[k]);
        float cx = x[k] + fx * 1.1f, cz = z[k] + fz * 1.1f;
        d.box(cx, 0.35f, cz, 0.3f, 0.22f, 0.3f, null, 0xEDEBE4, DrawList.PAINT);
        d.box(cx, 0.1f, cz, 0.32f, 0.08f, 0.32f, null, 0x2A2A2E, DrawList.PAINT);
        d.box(cx + fx * 0.05f, 0.62f, cz + fz * 0.05f, 0.18f, 0.05f, 0.18f, null, 0xD84A2A, DrawList.PAINT);
    }

    /** The painter's work left while he is off at a knot: the cones, and his cart where he left it. */
    private void zebraLeft(DrawList d, int k) {
        for (int e = 0; e < 2; e++) {
            float cx = e == 0 ? ax[k] - 0.6f : bx[k] + 0.6f;
            for (int s = -1; s <= 1; s += 2) cone(d, cx, az[k] + s * (Crossings.HALF + 0.6f));
        }
        float fx = (float) Math.sin(homeYaw), fz = (float) Math.cos(homeYaw), cx = homeX + fx * 1.1f, cz = homeZ + fz * 1.1f;
        d.box(cx, 0.35f, cz, 0.3f, 0.22f, 0.3f, null, 0xEDEBE4, DrawList.PAINT);
        d.box(cx, 0.1f, cz, 0.32f, 0.08f, 0.32f, null, 0x2A2A2E, DrawList.PAINT);
    }

    private static void cone(DrawList d, float x, float z) {
        d.box(x, 0.06f, z, 0.2f, 0.04f, 0.2f, null, 0x2A2A2E, DrawList.PAINT);
        d.box(x, 0.3f, z, 0.11f, 0.22f, 0.11f, null, 0xF06A1E, DrawList.PAINT);
        d.box(x, 0.33f, z, 0.12f, 0.04f, 0.12f, null, 0xF4F2EC, DrawList.PAINT);
    }
}
