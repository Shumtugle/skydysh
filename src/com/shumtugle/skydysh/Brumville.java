package com.shumtugle.skydysh;

/**
 * The village is the brums' own, and the brums of it ride: round the square on scooters and
 * motorcycles (two on the outer ring, a three-wheeler slow on the inner one the other way round),
 * two out along the road in and back, turning at either end, one on a kick scooter to and fro
 * across a corner of the square; a few bikes stood outside the houses with brums by them, talking;
 * more brums walking to and fro along the square's edge. Their brick is their own, each its color.
 *
 * Nothing of it is in her way: they are drawn, not walls. Those riding stop for her, for one of
 * the village's people, or for another of them ahead, and go on when the way is clear.
 */
final class Brumville {
    private Brumville() {}

    /** Seen and kept going only so near. */
    static final float NEAR = 230f;

    // what one rides; the way it goes
    static final int SCOOTER = 0, MOTO = 1, TRIKE = 2, KICK = 3;
    static final int RING = 0, ROAD = 1, CHORD = 2, PARKED = 3;

    // the village brums' own brick colors
    static final int OCHRE = 0xB9823A, TEAL = 0x3E8C88, BLUE = 0x557AA8, SAND = 0xB89C6C, OLIVE = 0x7C7E3C, PLUM = 0x8A4E6E;

    /**
     * Those riding: what, which way, the brick, the paint; then the ring's radius (the chord's,
     * the parked one's distance from the square's middle), the way round (1 clockwise seen from
     * above, -1 the other), how fast, where on the way to begin (the parked: its bearing).
     */
    private static final int[][] KIND = {
        {MOTO, RING, OCHRE, 0x2F6FB0}, {SCOOTER, RING, BLUE, 0}, {TRIKE, RING, OLIVE, 0xB33A2C},
        {MOTO, ROAD, TEAL, 0x2E2E32}, {SCOOTER, ROAD, SAND, 0}, {KICK, CHORD, PLUM, 0x3FAFA6},
        {MOTO, PARKED, 0, 0xC0392B}, {MOTO, PARKED, 0, 0x2E8A5A}, {SCOOTER, PARKED, 0, 0},
    };
    private static final float[][] WAY = {
        {9f, 1f, 6.5f, 0f}, {9f, 1f, 6.5f, 3.14f}, {6f, -1f, 3.6f, 1f},
        {1.7f, 0f, 7.5f, 0f}, {1.7f, 0f, 7.5f, 0.5f}, {12.8f, 0f, 2.8f, 0f},
        {16.2f, 0f, 0f, 1.05f}, {16.2f, 0f, 0f, 2.3f}, {16.2f, 0f, 0f, 4.0f},
    };
    static final int RIDERS = KIND.length;

    /** The kick scooter's chord: between these bearings on its circle; how long it stands at each end. */
    static final float CHORD_A = 0.35f, CHORD_B = 1.22f, CHORD_REST = 1.6f;
    /** The road's loop: from so far into the square down the road so far, its lanes so far either side of the middle. */
    static final float ROAD_IN = 3f, ROAD_LONG = 80f;
    /** So near ahead, so wide, one riding stops; how fast it gathers way and loses it. */
    static final float YIELD = 4.2f, YIELD_WIDE = 1.4f, GATHER = 4f, STOP = 9f;

    /** Those on foot: the brick; standing by a parked bike (the bike, which side of it) or walking an arc (its radius, its bearings). */
    private static final float[][] FOOT = {
        {SAND, 6f, 1f, 0f}, {OCHRE, 7f, 1f, 0f}, {BLUE, 7f, -1f, 0f},
        {TEAL, -1f, 14.6f, 1.75f, 2.55f}, {OLIVE, -1f, 14.6f, 3.55f, 4.35f}, {PLUM, -1f, 14.6f, 5.55f, 6.05f},
    };
    static final int FOOT_N = FOOT.length;
    static final float PACE = 1.2f, FOOT_REST = 2.2f;

    private static final float[] x = new float[RIDERS], z = new float[RIDERS], heading = new float[RIDERS], speed = new float[RIDERS];
    private static final float[] along = new float[RIDERS], rest = new float[RIDERS], lean = new float[RIDERS];
    private static final boolean[] back = new boolean[RIDERS];
    private static final float[] fx = new float[FOOT_N], fz = new float[FOOT_N], fyaw = new float[FOOT_N], fa = new float[FOOT_N];
    private static final float[] fstride = new float[FOOT_N], frest = new float[FOOT_N], fspeed = new float[FOOT_N];
    private static final boolean[] fback = new boolean[FOOT_N];
    private static boolean placed;
    private static final Pickup[] scooters = new Pickup[RIDERS];
    private static final float[] pos = new float[3];

    private static float sx() {
        return City.villageX();
    }

    private static float sz() {
        return City.VILLAGE_Z;
    }

    private static void place() {
        for (int k = 0; k < RIDERS; k++) {
            along[k] = KIND[k][1] == ROAD ? WAY[k][3] * roadLength() : KIND[k][1] == CHORD ? 0f : WAY[k][3];
            speed[k] = WAY[k][2];
            at(k);
        }
        for (int k = 0; k < FOOT_N; k++) {
            fa[k] = FOOT[k][1] < 0f ? FOOT[k][3] + (FOOT[k][4] - FOOT[k][3]) * (0.25f + 0.2f * (k - 3)) : 0f;
            footAt(k);
        }
        placed = true;
    }

    /** The road loop's whole length. */
    private static float roadLength() {
        return 2f * ROAD_LONG + 2f * (float) Math.PI * WAY[3][0];
    }

    /** Rider k put where it is along its way: x, z, heading. */
    private static void at(int k) {
        int way = KIND[k][1];
        float r = WAY[k][0], cx = sx(), cz = sz();
        if (way == RING || way == PARKED) {
            float a = along[k], dir = way == PARKED ? 1f : WAY[k][1];
            x[k] = cx + (float) Math.sin(a) * r;
            z[k] = cz + (float) Math.cos(a) * r;
            heading[k] = a + dir * (float) Math.PI * 0.5f;
        } else if (way == ROAD) {
            float z0 = cz - City.SQUARE_HALF + ROAD_IN, z1 = z0 - ROAD_LONG, len = ROAD_LONG, turn = (float) Math.PI * r;
            float s = along[k] % roadLength();
            if (s < len) {
                z[k] = z0 - s;
                x[k] = City.routeX(z[k]) - r;
                heading[k] = (float) Math.PI;
            } else if (s < len + turn) {
                float a = (s - len) / r, ox = City.routeX(z1);
                x[k] = ox - r * (float) Math.cos(a);
                z[k] = z1 - r * (float) Math.sin(a);
                heading[k] = (float) Math.atan2(Math.sin(a), -Math.cos(a));
            } else if (s < 2f * len + turn) {
                z[k] = z1 + (s - len - turn);
                x[k] = City.routeX(z[k]) + r;
                heading[k] = 0f;
            } else {
                float a = (s - 2f * len - turn) / r, ox = City.routeX(z0);
                x[k] = ox + r * (float) Math.cos(a);
                z[k] = z0 + r * (float) Math.sin(a);
                heading[k] = (float) Math.atan2(-Math.sin(a), Math.cos(a));
            }
        } else {
            // the chord: straight between its two ends, along tells how far from the first
            float ax = cx + (float) Math.sin(CHORD_A) * r, az = cz + (float) Math.cos(CHORD_A) * r;
            float bx = cx + (float) Math.sin(CHORD_B) * r, bz = cz + (float) Math.cos(CHORD_B) * r;
            float l = (float) Math.hypot(bx - ax, bz - az), t = Math.max(0f, Math.min(1f, along[k] / l));
            x[k] = ax + (bx - ax) * t;
            z[k] = az + (bz - az) * t;
            float h = (float) Math.atan2(bx - ax, bz - az);
            heading[k] = back[k] ? h + (float) Math.PI : h;
        }
    }

    /** One on foot put where it is: by its bike, or along its arc. */
    private static void footAt(int k) {
        float[] f = FOOT[k];
        if (f[1] >= 0f) {
            int b = (int) f[1];
            float hx = (float) Math.sin(heading[b]), hz = (float) Math.cos(heading[b]);
            // beside the bike, a step out and a little toward its front, turned to it
            float side = f[2], out = 1.25f, fwd = k == 2 ? -0.5f : 0.4f;
            fx[k] = x[b] + hz * side * out + hx * fwd;
            fz[k] = z[b] - hx * side * out + hz * fwd;
            fyaw[k] = (float) Math.atan2(x[b] - fx[k], z[b] - fz[k]);
            if (k == 2) fyaw[k] = (float) Math.atan2(fx[1] - fx[k], fz[1] - fz[k]);
            if (k == 1) fyaw[k] = (float) Math.atan2(fx[2] - fx[k], fz[2] - fz[k]);
            return;
        }
        float r = f[2], a = fa[k];
        fx[k] = sx() + (float) Math.sin(a) * r;
        fz[k] = sz() + (float) Math.cos(a) * r;
        fyaw[k] = a + (fback[k] ? -1f : 1f) * (float) Math.PI * 0.5f;
    }

    /** Whether something at (px, pz) is in the way of rider k: ahead of it, so near, within so wide. */
    private static boolean ahead(int k, float px, float pz) {
        float hx = (float) Math.sin(heading[k]), hz = (float) Math.cos(heading[k]);
        float dx = px - x[k], dz = pz - z[k], fwd = dx * hx + dz * hz, side = Math.abs(dx * hz - dz * hx);
        return fwd > 0.3f && fwd < YIELD && side < YIELD_WIDE;
    }

    /** A step: those riding on along their ways, stopping for her (at (hx, hz)), the people, one another; those walking along their arcs. */
    static void update(float dt, float hx, float hz, Villagers people) {
        float dx = hx - sx(), dz = hz - sz();
        if (dx * dx + dz * dz > NEAR * NEAR) return;
        if (!placed) place();
        for (int k = 0; k < RIDERS; k++) {
            int way = KIND[k][1];
            if (way == PARKED) continue;
            boolean blocked = ahead(k, hx, hz) || people.inWay(x[k], z[k], heading[k], YIELD, YIELD_WIDE);
            for (int o = 0; o < RIDERS && !blocked; o++)
                if (o != k && KIND[o][1] != PARKED && ahead(k, x[o], z[o])) blocked = true;
            if (way == CHORD && rest[k] > 0f) {
                rest[k] -= dt;
                speed[k] = 0f;
                continue;
            }
            float want = blocked ? 0f : WAY[k][2];
            speed[k] = speed[k] < want ? Math.min(want, speed[k] + GATHER * dt) : Math.max(want, speed[k] - STOP * dt);
            float step = speed[k] * dt;
            if (way == RING) {
                along[k] += WAY[k][1] * step / WAY[k][0];
                lean[k] = -WAY[k][1] * Math.min(0.35f, speed[k] * speed[k] / (WAY[k][0] * 9.8f));
            } else if (way == ROAD) {
                along[k] += step;
            } else {
                float r = WAY[k][0];
                float l = 2f * r * (float) Math.sin((CHORD_B - CHORD_A) * 0.5f);
                along[k] += back[k] ? -step : step;
                if (along[k] >= l || along[k] <= 0f) {
                    along[k] = Math.max(0f, Math.min(l, along[k]));
                    back[k] = !back[k];
                    rest[k] = CHORD_REST;
                }
            }
            at(k);
        }
        for (int k = 0; k < FOOT_N; k++) {
            float[] f = FOOT[k];
            if (f[1] >= 0f) {
                footAt(k);
                continue;
            }
            if (frest[k] > 0f) {
                frest[k] -= dt;
                fspeed[k] = 0f;
                continue;
            }
            fspeed[k] = PACE;
            fa[k] += (fback[k] ? -1f : 1f) * PACE * dt / f[2];
            fstride[k] += dt * PACE / 3.3f;
            if (fa[k] > f[4] || fa[k] < f[3]) {
                fa[k] = Math.max(f[3], Math.min(f[4], fa[k]));
                fback[k] = !fback[k];
                frest[k] = FOOT_REST + k * 0.4f;
            }
            footAt(k);
        }
    }

    /** Them drawn, seen from (ex, ez). */
    static void draw(DrawList d, City city, float ex, float ez, float time) {
        float dx = ex - sx(), dz = ez - sz();
        if (dx * dx + dz * dz > NEAR * NEAR || !Frida.ready()) return;
        if (!placed) place();
        for (int k = 0; k < RIDERS; k++) {
            float y = city.ground(x[k], z[k]);
            int kind = KIND[k][0], paint = KIND[k][3];
            float h = heading[k], ln = KIND[k][1] == RING ? lean[k] : 0f;
            float seatY, seatZ;
            if (kind == SCOOTER) {
                if (scooters[k] == null) scooters[k] = new Pickup(0f, 0f, 0f, 0L, false, true);
                Pickup p = scooters[k];
                p.x = x[k];
                p.y = y;
                p.z = z[k];
                p.heading = h;
                p.tilt = 0f;
                p.setLean(ln);
                p.draw(d, time);
                seatY = Pickup.S_SEAT_Y;
                seatZ = Pickup.S_SEAT_Z;
            } else if (kind == MOTO) {
                moto(d, x[k], y, z[k], h, ln, paint);
                seatY = MOTO_SEAT_Y;
                seatZ = MOTO_SEAT_Z;
            } else if (kind == TRIKE) {
                trike(d, x[k], y, z[k], h, paint);
                seatY = TRIKE_SEAT_Y;
                seatZ = TRIKE_SEAT_Z;
            } else {
                kick(d, x[k], y, z[k], h, paint);
                seatY = 0f;
                seatZ = 0f;
            }
            if (KIND[k][1] == PARKED) continue;
            float hx = (float) Math.sin(h), hz = (float) Math.cos(h);
            Frida.tint = KIND[k][2];
            if (kind == KICK) Frida.draw(d, x[k], y + KICK_DECK, z[k], h + (float) Math.PI, Runner.SIZE, "idle", time + k);
            else Frida.draw(d, x[k] + hx * seatZ, y + seatY - Runner.SEAT_DROP, z[k] + hz * seatZ, h + (float) Math.PI, Runner.SIZE, Frida.SIT, 0f);
            Frida.tint = 0;
        }
        for (int k = 0; k < FOOT_N; k++) {
            float y = city.ground(fx[k], fz[k]);
            Frida.tint = (int) FOOT[k][0];
            boolean walking = fspeed[k] > 0.1f;
            Frida.draw(d, fx[k], y, fz[k], fyaw[k] + (float) Math.PI, Runner.SIZE, walking ? "walk" : "idle",
                    walking ? fstride[k] * 1.3333f : time + k * 1.7f);
            Frida.tint = 0;
        }
    }

    // ---- what they ride, each in its own frame (x across, y up, z forward) ----

    /** The seat of a motorcycle, a three-wheeler; the deck of a kick scooter: how high, how far forward. */
    static final float MOTO_SEAT_Y = 0.9f, MOTO_SEAT_Z = -0.2f, TRIKE_SEAT_Y = 0.94f, TRIKE_SEAT_Z = -0.05f, KICK_DECK = 0.13f;

    private static final float[] frame = new float[9], tilted = new float[9];
    private static float ox, oy, oz;

    private static void frame(float x, float y, float z, float heading, float lean) {
        float cy = (float) Math.cos(heading), sy = (float) Math.sin(heading), cl = (float) Math.cos(lean), sl = (float) Math.sin(lean);
        ox = x;
        oy = y;
        oz = z;
        frame[0] = cy * cl; frame[1] = -cy * sl; frame[2] = sy;
        frame[3] = sl; frame[4] = cl; frame[5] = 0f;
        frame[6] = -sy * cl; frame[7] = sy * sl; frame[8] = cy;
    }

    /** A box of it at (lx, ly, lz) in its frame, so big (half), tipped about its own x so much. */
    private static void part(DrawList d, float lx, float ly, float lz, float hx, float hy, float hz, float tip, int color, float mat) {
        float ct = (float) Math.cos(tip), st = (float) Math.sin(tip);
        float[] f = frame, t = tilted;
        for (int r = 0; r < 3; r++) {
            t[r * 3] = f[r * 3];
            t[r * 3 + 1] = f[r * 3 + 1] * ct + f[r * 3 + 2] * st;
            t[r * 3 + 2] = -f[r * 3 + 1] * st + f[r * 3 + 2] * ct;
        }
        d.box(ox + f[0] * lx + f[1] * ly + f[2] * lz, oy + f[3] * lx + f[4] * ly + f[5] * lz, oz + f[6] * lx + f[7] * ly + f[8] * lz,
                hx, hy, hz, t, color, mat);
    }

    static final int STEEL = 0x9AA0A8, DARK = 0x2E2F34, SEAT = 0x3A2C26;

    /** A motorcycle: two big wheels, the engine between, a tank in its paint, the seat behind, forks up to the bars and the lamp. */
    static void moto(DrawList d, float x, float y, float z, float heading, float lean, int paint) {
        frame(x, y, z, heading, lean);
        float plain = DrawList.PLAIN;
        Cars.wheel(d, ox, oy, oz, frame, 0f, 0.32f, 0.74f, 0.07f, 0.32f);
        Cars.wheel(d, ox, oy, oz, frame, 0f, 0.32f, -0.7f, 0.09f, 0.32f);
        part(d, 0f, 0.56f, 0f, 0.05f, 0.05f, 0.5f, 0f, DARK, plain);
        part(d, 0f, 0.42f, 0.05f, 0.16f, 0.15f, 0.24f, 0f, STEEL, DrawList.POLISHED);
        part(d, 0f, 0.8f, 0.24f, 0.16f, 0.1f, 0.28f, -0.12f, paint, DrawList.CAR);
        part(d, 0f, 0.84f, -0.26f, 0.15f, 0.05f, 0.3f, 0f, SEAT, plain);
        part(d, 0f, 0.7f, -0.62f, 0.1f, 0.03f, 0.22f, 0.25f, paint, DrawList.CAR);
        part(d, 0f, 0.74f, -0.82f, 0.06f, 0.03f, 0.01f, 0f, 0xD43A2E, DrawList.GLOW);
        part(d, 0.17f, 0.34f, -0.38f, 0.04f, 0.04f, 0.34f, 0f, STEEL, DrawList.POLISHED);
        for (int e = -1; e <= 1; e += 2) part(d, e * 0.09f, 0.68f, 0.62f, 0.025f, 0.38f, 0.025f, -0.32f, STEEL, DrawList.POLISHED);
        part(d, 0f, 1.06f, 0.5f, 0.36f, 0.02f, 0.02f, 0f, DARK, plain);
        part(d, 0f, 0.96f, 0.6f, 0.09f, 0.08f, 0.06f, 0f, paint, DrawList.CAR);
        part(d, 0f, 0.96f, 0.665f, 0.06f, 0.055f, 0.01f, 0f, 0xFFF0C2, DrawList.GLOW);
        part(d, 0f, 0.68f, 0.74f, 0.08f, 0.025f, 0.2f, 0.2f, paint, DrawList.CAR);
    }

    /** A three-wheeler: one wheel before under the forks, two behind either side of a box in its paint, the seat between. */
    static void trike(DrawList d, float x, float y, float z, float heading, int paint) {
        frame(x, y, z, heading, 0f);
        float plain = DrawList.PLAIN;
        Cars.wheel(d, ox, oy, oz, frame, 0f, 0.3f, 0.88f, 0.07f, 0.3f);
        for (int e = -1; e <= 1; e += 2) Cars.wheel(d, ox, oy, oz, frame, e * 0.56f, 0.3f, -0.55f, 0.1f, 0.3f);
        part(d, 0f, 0.5f, 0.25f, 0.05f, 0.05f, 0.55f, 0f, DARK, plain);
        part(d, 0f, 0.48f, -0.55f, 0.5f, 0.04f, 0.04f, 0f, DARK, plain);
        part(d, 0f, 0.42f, 0.05f, 0.15f, 0.14f, 0.2f, 0f, STEEL, DrawList.POLISHED);
        part(d, 0f, 0.82f, 0.38f, 0.15f, 0.09f, 0.24f, -0.12f, paint, DrawList.CAR);
        part(d, 0f, 0.88f, -0.1f, 0.17f, 0.05f, 0.24f, 0f, SEAT, plain);
        part(d, 0f, 0.66f, -0.62f, 0.4f, 0.16f, 0.3f, 0f, paint, DrawList.CAR);
        part(d, 0f, 0.84f, -0.62f, 0.38f, 0.02f, 0.28f, 0f, Street.scale(paint, 0.75f), plain);
        for (int e = -1; e <= 1; e += 2) {
            part(d, e * 0.56f, 0.64f, -0.55f, 0.12f, 0.03f, 0.34f, 0f, paint, DrawList.CAR);
            part(d, e * 0.3f, 0.7f, -0.93f, 0.05f, 0.03f, 0.01f, 0f, 0xD43A2E, DrawList.GLOW);
            part(d, e * 0.09f, 0.72f, 0.78f, 0.025f, 0.38f, 0.025f, -0.3f, STEEL, DrawList.POLISHED);
        }
        part(d, 0f, 1.1f, 0.64f, 0.36f, 0.02f, 0.02f, 0f, DARK, plain);
        part(d, 0f, 1.0f, 0.74f, 0.08f, 0.07f, 0.06f, 0f, paint, DrawList.CAR);
        part(d, 0f, 1.0f, 0.805f, 0.055f, 0.05f, 0.01f, 0f, 0xFFF0C2, DrawList.GLOW);
    }

    /** A kick scooter: a low deck on two small wheels, the stem up from its front to the bars. */
    static void kick(DrawList d, float x, float y, float z, float heading, int paint) {
        frame(x, y, z, heading, 0f);
        float plain = DrawList.PLAIN;
        Cars.wheel(d, ox, oy, oz, frame, 0f, 0.09f, 0.36f, 0.025f, 0.09f);
        Cars.wheel(d, ox, oy, oz, frame, 0f, 0.09f, -0.36f, 0.025f, 0.09f);
        part(d, 0f, 0.11f, 0f, 0.08f, 0.02f, 0.36f, 0f, DARK, plain);
        part(d, 0f, 0.6f, 0.38f, 0.022f, 0.5f, 0.022f, -0.1f, paint, DrawList.CAR);
        part(d, 0f, 1.08f, 0.42f, 0.25f, 0.018f, 0.018f, 0f, DARK, plain);
        part(d, 0f, 0.16f, -0.38f, 0.07f, 0.015f, 0.09f, 0f, paint, DrawList.CAR);
    }
}
