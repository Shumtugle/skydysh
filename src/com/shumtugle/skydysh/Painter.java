package com.shumtugle.skydysh;

import java.util.Random;

/**
 * The town's one painter of zebras: out on some days, not on others (each job's own throw of
 * the dice), and even out, somewhere in the town she may never pass. He walks the pavements
 * from crossing to crossing, a street or two, and at one paints its zebra afresh, once: cones at
 * its ends, his little cart of paint pushed across before him, the bars white and new behind
 * him, the cars stopping short of him; then the cones up and on to another crossing.
 *
 * Where he is: at a crossing's corner (the crossing's i, j; which corner, qx and qz, each -1 or
 * +1), or on his way from one to the next along a pavement, or across a zebra.
 */
final class Painter {
    /** How likely he is out on a job; how fast he walks, how fast he paints; the pavement's line off the street's middle. */
    static final float OUT = 0.5f, WALK = 1.4f, PAINTING = 0.55f, SIDE = City.CURB + 1.3f;
    /** How long he sets out his cones before, and takes them up after; seen from so far. */
    static final float SET_UP = 3f, FAR = 160f;

    boolean out;
    float x, z, yaw;
    int brick;
    private int ci, cj, qx, qz;
    // his way now: from (ax, az) to (bx, bz), painting it or not; how far along; streets till he paints
    private float ax, az, bx, bz, u, walked, wait;
    private boolean painting, setting;
    private int streets;
    private Random rnd = new Random(1L);
    // the zebra he is painting or has just painted: its line, and the bars new on it so far
    float zx0, zz0, zx1, zz1;
    private boolean zebraOn;

    /** A throw for the job now: out or not; if out, somewhere in the town, his brick of the brums' colours. */
    void roll(City city, long seed) {
        rnd = new Random(seed);
        out = rnd.nextFloat() < OUT;
        zebraOn = false;
        if (!out) return;
        for (int tries = 0; tries < 200; tries++) {
            int i = 1 + rnd.nextInt(14), j = 1 + rnd.nextInt(City.EDGE_J - 1);
            if (!City.block(i, j) || !City.block(i - 1, j - 1) || City.quarter(i, j)) continue;
            ci = i;
            cj = j;
            qx = rnd.nextBoolean() ? 1 : -1;
            qz = rnd.nextBoolean() ? 1 : -1;
            x = corner(ci, qx);
            z = corner(cj, qz);
            brick = Cars.BRUM[rnd.nextInt(Cars.BRUM.length)];
            streets = 1 + rnd.nextInt(3);
            next(city);
            return;
        }
        out = false;
    }

    /** For the desktop stand: out, at the corner of the crossing nearest (px, pz), about to paint its zebra. */
    void standAt(City city, float px, float pz) {
        rnd = new Random(7L);
        out = true;
        ci = Math.round(px / City.CELL);
        cj = Math.round(pz / City.CELL);
        qx = px >= ci * City.CELL ? 1 : -1;
        qz = pz >= cj * City.CELL ? 1 : -1;
        x = corner(ci, qx);
        z = corner(cj, qz);
        brick = Cars.BRUM[0];
        streets = 0;
        next(city);
    }

    private static float corner(int n, int q) {
        return n * City.CELL + q * SIDE;
    }

    /** His next way from the corner he is at: along a street, or (his streets walked) across its zebra, painting. */
    private void next(City city) {
        painting = setting = false;
        u = 0f;
        ax = x;
        az = z;
        if (streets <= 0) {
            // a zebra at this crossing on his side, across one of its two streets
            boolean acrossNorth = rnd.nextBoolean();
            for (int t = 0; t < 2; t++, acrossNorth = !acrossNorth) {
                if (acrossNorth) {
                    // across the street running north and south (x = ci * CELL), at z = cj * CELL + qz * END
                    boolean has = qz > 0 ? Crossings.zebraAt(city, ci, cj, true, Crossings.END) : Crossings.zebraAt(city, ci, cj - 1, true, City.CELL - Crossings.END);
                    if (!has) continue;
                    float zz = cj * City.CELL + qz * Crossings.END;
                    way(corner(ci, qx), zz, corner(ci, -qx), zz, true);
                    qx = -qx;
                } else {
                    boolean has = qx > 0 ? Crossings.zebraAt(city, ci, cj, false, Crossings.END) : Crossings.zebraAt(city, ci - 1, cj, false, City.CELL - Crossings.END);
                    if (!has) continue;
                    float xx = ci * City.CELL + qx * Crossings.END;
                    way(xx, corner(cj, qz), xx, corner(cj, -qz), true);
                    qz = -qz;
                }
                streets = 1 + rnd.nextInt(3);
                return;
            }
            streets = 1;
        }
        // along a street away from this crossing, on his side of it, to the next crossing's corner
        for (int t = 0; t < 4; t++) {
            boolean alongX = rnd.nextBoolean();
            if (alongX) {
                // east or west along the street z = cj * CELL, on its qz side
                boolean has = qx > 0 ? Crossings.street(ci, cj, false) : Crossings.street(ci - 1, cj, false);
                if (!has || !City.block(ci + qx, cj) && !City.block(ci + qx, cj - 1)) continue;
                ci += qx;
                way(x, z, corner(ci, -qx), z, false);
                qx = -qx;
            } else {
                boolean has = qz > 0 ? Crossings.street(ci, cj, true) : Crossings.street(ci, cj - 1, true);
                if (!has || cj + qz < 1 || cj + qz >= City.EDGE_J) continue;
                cj += qz;
                way(x, z, x, corner(cj, -qz), false);
                qz = -qz;
            }
            streets--;
            return;
        }
        // hemmed in: round the corner on his own crossing, across nothing
        qx = -qx;
        way(x, z, corner(ci, qx), z, false);
    }

    private void way(float x0, float z0, float x1, float z1, boolean paint) {
        ax = x0;
        az = z0;
        bx = x1;
        bz = z1;
        u = 0f;
        painting = paint;
        if (paint) {
            // to the zebra's end from the corner first, then the cones set out
            setting = true;
            wait = SET_UP;
            zx0 = x0;
            zz0 = z0;
            zx1 = x1;
            zz1 = z1;
            zebraOn = true;
            x = x0;
            z = z0;
        }
    }

    void update(float dt, City city) {
        if (!out) return;
        if (wait > 0f) {
            wait -= dt;
            if (wait <= 0f && !setting) {
                zebraOn = false;
                next(city);
            }
            if (wait <= 0f) setting = false;
            return;
        }
        float len = Math.max(0.1f, (float) Math.hypot(bx - ax, bz - az));
        float pace = painting ? PAINTING : WALK;
        u += pace * dt / len;
        walked += pace * dt;
        float k = Math.min(1f, u);
        x = ax + (bx - ax) * k;
        z = az + (bz - az) * k;
        yaw = (float) Math.atan2(bx - ax, bz - az);
        if (u >= 1f) {
            if (painting) {
                // the zebra done: the cones up, then on
                painting = false;
                wait = SET_UP;
            } else next(city);
        }
    }

    /** Whether he is in the road (painting a zebra, or setting up at one): there, into out. */
    boolean inRoad(float[] out) {
        if (!this.out || !zebraOn) return false;
        out[0] = x;
        out[1] = z;
        return true;
    }

    void draw(DrawList d, float time, float ex, float ez, float fx, float fz) {
        if (!out) return;
        float dx = x - ex, dz = z - ez;
        if (dx * fx + dz * fz < -8f || dx * dx + dz * dz > FAR * FAR) return;
        if (zebraOn) zebra(d);
        if (brick == Frida.BLACK) Frida.black = true;
        else if (brick == Frida.VIOLET) Frida.violet = true;
        else Frida.tint = brick;
        boolean still = wait > 0f;
        float y = zebraOn ? 0.01f : City.WALK_TOP;
        Frida.draw(d, x, y, z, yaw + (float) Math.PI, Chase.SIZE, still ? "idle" : "walk", still ? time : walked * (painting ? 0.9f : 1.33f));
        Frida.black = Frida.violet = false;
        Frida.tint = 0;
        // his cart before him, wherever he goes
        float cx = x + (float) Math.sin(yaw) * 1.1f, cz = z + (float) Math.cos(yaw) * 1.1f;
        d.box(cx, y + 0.35f, cz, 0.3f, 0.22f, 0.3f, null, 0xEDEBE4, DrawList.PAINT);
        d.box(cx, y + 0.1f, cz, 0.32f, 0.08f, 0.32f, null, 0x2A2A2E, DrawList.PAINT);
        d.box(cx, y + 0.62f, cz, 0.18f, 0.05f, 0.18f, null, 0xD84A2A, DrawList.PAINT);
    }

    /** The zebra he is at: cones at its ends; the bars he has painted so far, white and new. */
    private void zebra(DrawList d) {
        boolean acrossX = Math.abs(zx1 - zx0) > Math.abs(zz1 - zz0);
        for (int e = 0; e < 2; e++) {
            float px = e == 0 ? zx0 : zx1, pz = e == 0 ? zz0 : zz1;
            for (int s = -1; s <= 1; s += 2)
                cone(d, px + (acrossX ? 0f : s * (Crossings.HALF + 0.5f)), pz + (acrossX ? s * (Crossings.HALF + 0.5f) : 0f));
        }
        float done = painting ? Math.min(1f, u) : setting ? 0f : 1f;
        float len = (float) Math.hypot(zx1 - zx0, zz1 - zz0);
        for (float t = 0.55f; t < len * done; t += Crossings.PITCH) {
            float q = t / len, px = zx0 + (zx1 - zx0) * q, pz = zz0 + (zz1 - zz0) * q;
            if (Math.abs(px - Math.round(px / City.CELL) * City.CELL) > City.ROAD - 0.4f && acrossX) continue;
            if (Math.abs(pz - Math.round(pz / City.CELL) * City.CELL) > City.ROAD - 0.4f && !acrossX) continue;
            d.box(px, 0.032f, pz, acrossX ? Crossings.BAR : Crossings.HALF, 0.006f, acrossX ? Crossings.HALF : Crossings.BAR, null, 0xFFFFFF, DrawList.PAINT);
        }
    }

    private static void cone(DrawList d, float x, float z) {
        d.box(x, 0.06f, z, 0.2f, 0.04f, 0.2f, null, 0x2A2A2E, DrawList.PAINT);
        d.box(x, 0.3f, z, 0.11f, 0.22f, 0.11f, null, 0xF06A1E, DrawList.PAINT);
        d.box(x, 0.33f, z, 0.12f, 0.04f, 0.12f, null, 0xF4F2EC, DrawList.PAINT);
    }
}
