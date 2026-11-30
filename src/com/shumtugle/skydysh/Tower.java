package com.shumtugle.skydysh;

/**
 * The round building by the tall ones (a gene's drum, some twenty-eight metres across, eight
 * storeys) and its goods lift: an open cage outside on its west face, in a lattice shaft of
 * steel up to over its roof, striped yellow and black along its floor's edges, a grille gate on
 * the street side and another on the roof side, an amber lamp turning on its top. One rides into
 * it from the street; the gate shuts, it climbs the face; at the roof the far gate opens on it.
 *
 * On the roof, a strip of planks across it from the lift to the east edge, a kicker at its end;
 * off it, the parachute (see the glide): over the street east of the building, down the long
 * street south against the moon, round the corner to home's street.
 */
final class Tower {
    private Tower() {
    }

    /** The drum's middle (x, z), its radius, its roof. */
    static final float CX = 217f, CZ = 472.5f, R = 14f, ROOF = 23.6f;
    /** The cage: its inside's west and east ends (x), its middle (z), half its width; its floor's thickness. */
    static final float CAGE_X0 = 199.0f, CAGE_X1 = 203.3f, CAGE_Z = CZ, CAGE_HALF = 1.8f, FLOOR = 0.12f;
    /** How fast it climbs and comes down; how long a gate takes; how long empty at the top before it goes down. */
    static final float CLIMB = 3.6f, GATE_S = 0.7f, EMPTY_S = 6f;
    /** The strip on the roof: from the lift's side to the kicker; the kicker from its foot to its lip, how high; its half width. */
    static final float RUN_X0 = 203.3f, KICK_X0 = 226f, KICK_X1 = 230.6f, KICK_HIGH = 1.5f, RUN_HALF = 1.6f;

    // the cage: its floor's height; what it is doing
    static float floor = City.WALK_TOP;
    static final int DOWN = 0, SHUTTING = 1, UP_GOING = 2, AT_TOP = 3, DOWN_GOING = 4;
    static int state = DOWN;
    static float stateT, emptyT;

    /** Whether (x, z) is inside the cage. */
    static boolean inCage(float x, float z, float more) {
        return x > CAGE_X0 - more && x < CAGE_X1 + more && Math.abs(z - CAGE_Z) < CAGE_HALF + more;
    }

    /** Whether the cage is going (or its gates shutting): who is in it is held. */
    static boolean moving() {
        return state == SHUTTING || state == UP_GOING || state == DOWN_GOING;
    }

    /** What the lift and the roof's strip lay as ground at (x, z) for feet so high (g: the ground otherwise). */
    static float ground(float x, float z, float feet, float reach, float g) {
        if (Math.abs(x - CX) > R + 20f || Math.abs(z - CZ) > R + 6f) return g;
        if (inCage(x, z, 0f) && floor <= feet + reach) g = Math.max(g, floor);
        if (Math.abs(z - CZ) < RUN_HALF && x > KICK_X0 && x < KICK_X1 && ROOF <= feet + reach) {
            float t = (x - KICK_X0) / (KICK_X1 - KICK_X0);
            g = Math.max(g, ROOF + KICK_HIGH * t);
        }
        return g;
    }

    /**
     * A step of the lift: someone (at x, y, z) still inside it at its foot: the gate shuts, up it
     * goes; at the top the roof's gate opens; left there empty a while, down it goes again.
     */
    static int step(float dt, boolean someone, float x, float z) {
        stateT += dt;
        boolean in = someone && inCage(x, z, -0.4f);
        switch (state) {
            case DOWN:
                if (in && x > CAGE_X0 + 1.0f) {
                    state = SHUTTING;
                    stateT = 0f;
                    return SHUTTING;
                }
                break;
            case SHUTTING:
                if (stateT > GATE_S) {
                    state = UP_GOING;
                    stateT = 0f;
                    return UP_GOING;
                }
                break;
            case UP_GOING:
                floor = Math.min(ROOF, floor + CLIMB * dt);
                if (floor >= ROOF) {
                    state = AT_TOP;
                    stateT = 0f;
                    emptyT = 0f;
                    return AT_TOP;
                }
                break;
            case AT_TOP:
                emptyT = in ? 0f : emptyT + dt;
                if (emptyT > EMPTY_S) {
                    state = DOWN_GOING;
                    stateT = 0f;
                }
                break;
            case DOWN_GOING:
                floor = Math.max(City.WALK_TOP, floor - CLIMB * 1.5f * dt);
                if (floor <= City.WALK_TOP) {
                    state = DOWN;
                    stateT = 0f;
                }
                break;
            default:
                break;
        }
        return -1;
    }

    /** How shut the street gate is (0 open, 1 shut), and the roof gate. */
    static float streetGate() {
        if (state == DOWN) return 0f;
        if (state == SHUTTING) return Math.min(1f, stateT / GATE_S);
        return 1f;
    }

    static float roofGate() {
        if (state == AT_TOP) return 1f - Math.min(1f, stateT / GATE_S);
        return 1f;
    }

    // ---- drawn ----

    /** The shaft and the cage as they are now; the roof's strip and kicker. */
    static void draw(DrawList d, float time, float x, float z) {
        float dx = x - CX, dz = z - CZ;
        if (dx * dx + dz * dz > 500f * 500f) return;
        int steel = 0x3A4248, yellow = 0xF2C230, black = 0x1E1E1E, grille = 0x5A646C, plank = 0xA67C52;
        float top = ROOF + 3.2f, sx0 = CAGE_X0 - 0.25f, sx1 = CAGE_X1 + 0.15f;
        // the shaft: four corner posts, cross braces up it
        for (int a = 0; a < 2; a++)
            for (int b = -1; b <= 1; b += 2) {
                float px = a == 0 ? sx0 : sx1, pz = CAGE_Z + b * (CAGE_HALF + 0.2f);
                d.box(px, top * 0.5f, pz, 0.11f, top * 0.5f, 0.11f, null, steel, DrawList.PAINT);
            }
        for (float y = 2.5f; y < top; y += 2.5f)
            for (int b = -1; b <= 1; b += 2)
                d.box((sx0 + sx1) * 0.5f, y, CAGE_Z + b * (CAGE_HALF + 0.2f), (sx1 - sx0) * 0.5f, 0.05f, 0.05f, null, steel, DrawList.PAINT);
        d.box((sx0 + sx1) * 0.5f, top, CAGE_Z, (sx1 - sx0) * 0.5f + 0.15f, 0.15f, CAGE_HALF + 0.35f, null, steel, DrawList.PAINT);
        // the winding head on top, its lamp turning
        d.box((sx0 + sx1) * 0.5f, top + 0.6f, CAGE_Z, 0.8f, 0.45f, 0.8f, null, 0x2A3036, DrawList.PAINT);
        float beam = 0.6f + 0.4f * (float) Math.sin(time * 7f);
        d.box((sx0 + sx1) * 0.5f, top + 1.2f, CAGE_Z, 0.18f, 0.14f, 0.18f, null, Street.mix(0xB86A20, 0xFFB24A, beam), DrawList.GLOW);
        // the cage: its floor, the stripes along its edges, its sides of grille, its roof
        float f = floor, cx = (CAGE_X0 + CAGE_X1) * 0.5f, hx = (CAGE_X1 - CAGE_X0) * 0.5f;
        d.box(cx, f - FLOOR * 0.5f, CAGE_Z, hx, FLOOR * 0.5f, CAGE_HALF, null, 0x6A6E70, DrawList.PAINT);
        for (int k = 0; k < 8; k++) {
            float u = CAGE_X0 + (k + 0.5f) * (CAGE_X1 - CAGE_X0) / 8f;
            for (int b = -1; b <= 1; b += 2)
                d.box(u, f + 0.01f, CAGE_Z + b * (CAGE_HALF - 0.08f), hx / 8f, 0.012f, 0.08f, null, (k & 1) == 0 ? yellow : black, DrawList.PAINT);
        }
        for (int b = -1; b <= 1; b += 2) {
            d.box(cx, f + 1.2f, CAGE_Z + b * CAGE_HALF, hx, 1.2f, 0.03f, null, grille, DrawList.PAINT);
            for (int k = 0; k <= 4; k++)
                d.box(CAGE_X0 + k * (CAGE_X1 - CAGE_X0) / 4f, f + 1.2f, CAGE_Z + b * CAGE_HALF, 0.04f, 1.2f, 0.05f, null, steel, DrawList.PAINT);
        }
        d.box(cx, f + 2.45f, CAGE_Z, hx + 0.05f, 0.05f, CAGE_HALF + 0.05f, null, steel, DrawList.PAINT);
        d.box(cx, f + 2.42f, CAGE_Z, 0.5f, 0.02f, 0.2f, null, 0xFFF0C8, DrawList.GLOW);
        // the gates: grilles that slide across, the street's on the west, the roof's on the east
        gate(d, CAGE_X0, f, streetGate(), grille, steel);
        gate(d, CAGE_X1, f, roofGate(), grille, steel);
        // the roof's strip of planks to the kicker; the kicker on its frame
        float run = (KICK_X0 - RUN_X0) * 0.5f;
        d.box(RUN_X0 + run, ROOF + 0.03f, CZ, run, 0.03f, RUN_HALF, null, plank, DrawList.WOOD);
        for (int b = -1; b <= 1; b += 2)
            for (float u = RUN_X0 + 1f; u < KICK_X0; u += 3f)
                d.box(u, ROOF + 0.06f, CZ + b * (RUN_HALF + 0.05f), 0.3f, 0.03f, 0.04f, null, yellow, DrawList.PAINT);
        float len = KICK_X1 - KICK_X0, a = (float) Math.atan(KICK_HIGH / len), ca = (float) Math.cos(a), sa = (float) Math.sin(a);
        float[] fr = {ca, -sa, 0f, sa, ca, 0f, 0f, 0f, 1f};
        d.box((KICK_X0 + KICK_X1) * 0.5f + sa * 0.06f, ROOF + KICK_HIGH * 0.5f - ca * 0.06f, CZ, len * 0.5f / ca, 0.06f, RUN_HALF, fr, plank, DrawList.WOOD);
        for (int b = -1; b <= 1; b += 2) d.box(KICK_X1 - 0.2f, ROOF + KICK_HIGH * 0.5f, CZ + b * (RUN_HALF - 0.2f), 0.06f, KICK_HIGH * 0.5f, 0.06f, null, steel, DrawList.PAINT);
    }

    /** A gate across the cage's end at x: its grille slid across so far (1 shut). */
    private static void gate(DrawList d, float x, float f, float shut, int grille, int steel) {
        if (shut <= 0.02f) return;
        float w = CAGE_HALF * shut;
        float z0 = CAGE_Z - CAGE_HALF, mid = z0 + w * 0.5f;
        d.box(x, f + 1.1f, mid, 0.03f, 1.1f, w * 0.5f, null, grille, DrawList.PAINT);
        d.box(x, f + 1.1f, CAGE_Z + CAGE_HALF - w * 0.5f, 0.03f, 1.1f, w * 0.5f, null, grille, DrawList.PAINT);
        for (int k = 0; k < 6; k++)
            d.box(x, f + 0.2f + k * 0.4f, CAGE_Z, 0.04f, 0.02f, CAGE_HALF * shut, null, steel, DrawList.PAINT);
    }

    // ---- the glide: off the kicker, the parachute; over the street east, down the long street south, round to home's ----
    /** The glide's way: corners (x, y, z), from just past the kicker to the ground in home's street. */
    static final float[][] GLIDE = {
        {KICK_X1 + 2f, ROOF + KICK_HIGH + 1.5f, CZ}, {251f, ROOF + 2.5f, CZ - 6f}, {256f, ROOF - 1f, 420f},
        {256f, 15f, 340f}, {258f, 8f, 290f}, {268f, 2.5f, 262f}, {282f, City.WALK_TOP, 257f},
    };
    /** How fast along it; how long before the canopy is full. */
    static final float GLIDE_SPEED = 13f, CANOPY_S = 0.6f;
    private static float[] glideS;
    static float glideLength;

    private static void glideEnsure() {
        if (glideS != null) return;
        glideS = new float[GLIDE.length];
        for (int k = 1; k < GLIDE.length; k++) {
            float dx = GLIDE[k][0] - GLIDE[k - 1][0], dy = GLIDE[k][1] - GLIDE[k - 1][1], dz = GLIDE[k][2] - GLIDE[k - 1][2];
            glideS[k] = glideS[k - 1] + (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        }
        glideLength = glideS[GLIDE.length - 1];
    }

    /** Where she is so far along the glide (metres): (x, y, z) and its heading into out. */
    static void glideAt(float s, float[] out) {
        glideEnsure();
        s = Math.max(0f, Math.min(glideLength - 0.001f, s));
        int k = 1;
        while (k < GLIDE.length - 1 && glideS[k] < s) k++;
        float t = (s - glideS[k - 1]) / (glideS[k] - glideS[k - 1]);
        float[] a = GLIDE[Math.max(0, k - 2)], b = GLIDE[k - 1], c = GLIDE[k], e = GLIDE[Math.min(GLIDE.length - 1, k + 1)];
        float t2 = t * t, t3 = t2 * t;
        for (int q = 0; q < 3; q++)
            out[q] = 0.5f * (2 * b[q] + (-a[q] + c[q]) * t + (2 * a[q] - 5 * b[q] + 4 * c[q] - e[q]) * t2 + (-a[q] + 3 * b[q] - 3 * c[q] + e[q]) * t3);
        out[3] = (float) Math.atan2(c[0] - b[0], c[2] - b[2]);
    }

    /** The moon's leg of the glide: from so far along to so far (where she crosses it as the eye sees it). */
    static final float MOON_FROM = 52f, MOON_TO = 86f;

    /**
     * The parachute over her, its canopy drawn out as it fills (k): a ram-air wing of cells in her
     * colours, arched, its lines down to her scooter at (x, y, z), heading h.
     */
    static void canopy(DrawList d, float x, float y, float z, float h, float k) {
        if (k <= 0.01f) return;
        float ch = (float) Math.cos(h), sh = (float) Math.sin(h);
        // across the way (right of it) and along it
        float ax = ch, az = -sh, fx = sh, fz = ch;
        float up = 1.6f + 3.6f * k, span = 3.6f * k;
        float cy = y + up, back = -0.4f;
        int n = 9;
        for (int q = 0; q < n; q++) {
            float t = (q + 0.5f) / n * 2f - 1f, arc = (float) Math.cos(t * 1.1f);
            float px = x + ax * t * span + fx * back, pz = z + az * t * span + fz * back, py = cy + arc * 0.9f * k;
            float tilt = (float) Math.atan(Math.sin(t * 1.1f) * 0.9f);
            float ct = (float) Math.cos(tilt), st = (float) Math.sin(tilt);
            // the cell's frame: its x across, tipped by the arc; y up; z along
            float[] fr = {ax * ct, -ax * st, fx, st, ct, 0f, az * ct, -az * st, fz};
            d.box(px, py, pz, span / n * 1.05f, 0.14f * k, 1.1f * k, fr, (q & 1) == 0 ? 0xD8574A : 0xF2E6D0, DrawList.PAINT);
            // its lines down to her
            if ((q & 1) == 0) {
                float lx = px - x, ly = py - (y + 1.3f), lz = pz - z, l = (float) Math.sqrt(lx * lx + ly * ly + lz * lz);
                float[] lf = lineFrame(lx / l, ly / l, lz / l);
                d.box(x + lx * 0.5f, y + 1.3f + ly * 0.5f, z + lz * 0.5f, 0.008f, l * 0.5f, 0.008f, lf, 0x2A2A2C, DrawList.PAINT);
            }
        }
    }

    /** A frame whose y runs along (dx, dy, dz). */
    private static float[] lineFrame(float dx, float dy, float dz) {
        // x: any square to y; z = x cross y
        float xx = dy, xy = -dx, xz = 0f, xl = (float) Math.sqrt(xx * xx + xy * xy);
        if (xl < 1e-3f) {
            xx = 1f;
            xy = 0f;
            xl = 1f;
        }
        xx /= xl;
        xy /= xl;
        float zx = xy * dz - xz * dy, zy = xz * dx - xx * dz, zz = xx * dy - xy * dx;
        return new float[] {xx, dx, zx, xy, dy, zy, xz, dz, zz};
    }
}
