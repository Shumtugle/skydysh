package com.shumtugle.skydysh;

/**
 * The town's ways out: where a road leaves the town, a roundabout a short way up from its last
 * street, roads into it from the street's crossings, each straight at its middle so that it comes
 * in square, the road out leaving it north. Two of them:
 *
 *  - the great circle, where the road north leaves: a square more than a crossing, a ring of road
 *    round a wide island paved round a fountain, a tall column in the fountain's middle with three
 *    lesser ones round it, gilt on their tops, jets of water arching in; lamps round the island and
 *    round the ring; three roads in from the street (from the crossing under it and the one either
 *    side); and where the road goes on north out of it, a tall tower of brick either side of it,
 *    well off it, square, with a belfry and a spire, a gate to the country;
 *  - the laboratory's ring, where the road up its mountain leaves: smaller, plain, grass on its
 *    island and a dark pylon in the middle lit with the laboratory's colour; two roads in, from
 *    the crossings either side.
 *
 * Each ring is as wide as a street (two lanes), its island raised a kerb's height; one goes round
 * it keeping it on the left, the way the traffic goes.
 */
final class Circus {
    private Circus() {
    }

    static final int GREAT = 0, LAB = 1, COUNT = 2;
    /** The ring's width: a street's. Its island stands so high. */
    static final float LANE = 2f * City.ROAD, ISLAND_TOP = 0.2f;
    /** Where the last street's far side is: the roads into the rings start there. */
    static final float STREET = City.EDGE_J * City.CELL + City.ROAD;
    /** Each ring's middle (x, z) and its outer edge's radius: off the last street, a short way up from it. */
    static final float[] X = {City.ROUTE_X, Mountain.MX};
    static final float[] OUT = {28f, 20f};
    static final float[] Z = {STREET + 8f + 28f, STREET + 14f + 20f};
    /**
     * The roads into each ring from the last street: from these crossings (x each, on the street's
     * far side), straight at the ring's middle, so that each comes into it square. The great
     * circle's from the crossing it stands over and the one either side; the laboratory's from the
     * two either side of the road up its mountain.
     */
    static final float[][] ARMS = {{City.ROUTE_X - City.CELL, City.ROUTE_X, City.ROUTE_X + City.CELL}, {-8f * City.CELL, -7f * City.CELL}};

    static float midZ(int k) {
        return Z[k];
    }

    /** Where the road out of ring k leaves it, north (z). */
    static float exitZ(int k) {
        return Z[k] + OUT[k];
    }

    /** Ring k's island's radius. */
    static float in(int k) {
        return OUT[k] - LANE;
    }

    static float dist(int k, float x, float z) {
        float dx = x - X[k], dz = z - Z[k];
        return (float) Math.sqrt(dx * dx + dz * dz);
    }

    /** The ring (x, z) is within (its outer edge and so much more), or -1. */
    static int ring(float x, float z, float more) {
        for (int k = 0; k < COUNT; k++) if (dist(k, x, z) < OUT[k] + more) return k;
        return -1;
    }

    /** Whether (x, z) is on a ring's island. */
    static boolean island(float x, float z) {
        int k = ring(x, z, 0f);
        return k >= 0 && dist(k, x, z) < in(k);
    }

    /** Whether (x, z) is on a ring's road (so much wider either side). */
    static boolean lane(float x, float z, float more) {
        int k = ring(x, z, more);
        return k >= 0 && dist(k, x, z) > in(k) - more;
    }

    /** Where arm a of ring k meets the ring's outer edge, into out (x, z). */
    static void armEnd(int k, int a, float[] out) {
        float dx = ARMS[k][a] - X[k], dz = STREET - Z[k], l = (float) Math.sqrt(dx * dx + dz * dz);
        out[0] = X[k] + dx / l * OUT[k];
        out[1] = Z[k] + dz / l * OUT[k];
    }

    /** Whether (x, z) is on a road into a ring (so much wider either side). */
    static boolean arm(float x, float z, float more) {
        if (z < STREET - City.ROAD || z > STREET + 60f) return false;
        float[] e = new float[2];
        for (int k = 0; k < COUNT; k++)
            for (int a = 0; a < ARMS[k].length; a++) {
                armEnd(k, a, e);
                float ax = ARMS[k][a], az = STREET - City.ROAD, bx = e[0], bz = e[1];
                float vx = bx - ax, vz = bz - az, t = ((x - ax) * vx + (z - az) * vz) / (vx * vx + vz * vz);
                t = Math.max(0f, Math.min(1f, t));
                float px = ax + vx * t - x, pz = az + vz * t - z;
                if (px * px + pz * pz < (City.ROAD + more) * (City.ROAD + more)) return true;
            }
        return false;
    }

    /** Whether (x, z) is within so much of a ring, of a road into one, or of the great one's towers: kept clear of trees. */
    static boolean near(float x, float z, float more) {
        if (ring(x, z, more) >= 0 || arm(x, z, more)) return true;
        float tz = towerZ(), half = TOWER_W * 0.7f + more;
        return Math.abs(z - tz) < half && Math.abs(Math.abs(x - City.routeX(tz)) - TOWER_GAP) < half;
    }

    /**
     * Going north through the great circle, where the way runs at z: up the road into it from the
     * crossing, round its east lane; NaN past it, and before the last street's middle.
     */
    static float eastX(float z) {
        float mid = OUT[GREAT] - LANE * 0.5f, dz = z - Z[GREAT];
        if (z < City.EDGE_J * City.CELL || dz > mid) return Float.NaN;
        if (dz < -mid) return X[GREAT];
        return X[GREAT] + (float) Math.sqrt(Math.max(0f, mid * mid - dz * dz));
    }

    /**
     * Points round ring k's lane middle (x, z each) into out from n on, from heading a0 to a1 (a
     * heading as the town's: 0 toward +z, a quarter turn toward +x), as many as fit; the new count.
     */
    static int arc(int k, float a0, float a1, float[] out, int n) {
        float mid = OUT[k] - LANE * 0.5f;
        int steps = Math.max(2, (int) (Math.abs(a1 - a0) * mid / 6f));
        for (int q = 0; q <= steps && n * 2 + 2 <= out.length; q++) {
            float a = a0 + (a1 - a0) * q / steps;
            out[n * 2] = X[k] + mid * (float) Math.sin(a);
            out[n * 2 + 1] = Z[k] + mid * (float) Math.cos(a);
            n++;
        }
        return n;
    }

    /** The heading from ring k's middle out along its arm a. */
    static float armHeading(int k, int a) {
        return (float) Math.atan2(ARMS[k][a] - X[k], STREET - Z[k]);
    }

    /** The way round ring k at (x, z), the traffic's (keeping the island on the left), as a heading; NaN off it. */
    static float round(float x, float z) {
        int k = ring(x, z, 1f);
        if (k < 0 || dist(k, x, z) < in(k) - 1f) return Float.NaN;
        float dx = x - X[k], dz = z - Z[k];
        // round it the other way to a clock seen from above, north up: east of it northward
        return (float) Math.atan2(-dz, dx);
    }

    // ---- the great circle's towers: where they stand off the road out, how wide, how high ----
    static final float TOWER_GAP = 14.5f, TOWER_W = 4.6f, TOWER_H = 28f, TOWER_IN = 8f;

    static float towerZ() {
        return exitZ(GREAT) + TOWER_IN;
    }

    // ---- what they are made of ----
    static final int ASPHALT = 0x5E4844, KERB = 0xC9BFAE, GRASS = 0x6F9A4A, PAVE = 0xD9CDB4, STONE = 0xE2D4BA,
            IVORY = 0xE8DCC2, WATER = 0x2D6990, SPRAY = 0xD8F0F2, GILT = 0xC9A15A, DARK = 0x2B292E, LAB_GLOW = 0x8A4AF0;
    private static final float[] UP = {0f, -1f, 0f, 1f, 0f, 0f, 0f, 0f, 1f};

    /** A round slab or post standing up: from foot to top, so wide (radius). */
    private static void drum(DrawList d, float x, float z, float foot, float top, float r, int col) {
        d.ellipsoid(x, (foot + top) * 0.5f, z, (top - foot) * 0.5f, r, r, UP, col, DrawList.ROD);
    }

    /** Whether ring k is drawn into cell (i, j): the cell its middle is in. */
    static boolean home(int k, int i, int j) {
        return (int) Math.floor(X[k] / City.CELL) == i && (int) Math.floor(midZ(k) / City.CELL) == j;
    }

    /** The rings whose middle is in cell (i, j), drawn into it, their walls kept in it; where its lamps go into lamps (x, z each), how many. */
    static int build(City.Cell c, int i, int j, float[] lamps) {
        int n = 0;
        for (int k = 0; k < COUNT; k++) {
            if (!home(k, i, j)) continue;
            road(c, k);
            for (int a = 0; a < ARMS[k].length; a++) arm(c, k, a);
            float cx = X[k], cz = midZ(k), r = in(k);
            DrawList d = c.boxes;
            // the island: its kerb, grass on it
            drum(d, cx, cz, -0.05f, ISLAND_TOP, r, KERB);
            drum(d, cx, cz, 0f, ISLAND_TOP + 0.02f, r - 0.35f, GRASS);
            if (k == GREAT) great(c, cx, cz);
            else lab(c, cx, cz);
            // lamps round the island's edge, and round the ring's outer edge but where roads come into it
            float step = (float) Math.PI / 4f, isle = k == GREAT ? step : step * 2f;
            for (float a = isle * 0.5f; a < 2f * Math.PI; a += isle) {
                if (n * 2 + 2 > lamps.length) break;
                lamps[n * 2] = cx + (r - 1f) * (float) Math.sin(a);
                lamps[n * 2 + 1] = cz + (r - 1f) * (float) Math.cos(a);
                n++;
            }
            float ro = OUT[k] + 1.6f;
            for (float a = 0f; a < 2f * Math.PI; a += step * 0.5f) {
                float lx = cx + ro * (float) Math.sin(a), lz = cz + ro * (float) Math.cos(a);
                if (lz > cz && Math.abs(lx - cx) < City.ROAD + 3f || arm(lx, lz, 2f)) continue;
                if (n * 2 + 2 > lamps.length) break;
                lamps[n * 2] = lx;
                lamps[n * 2 + 1] = lz;
                n++;
            }
        }
        return n;
    }

    /** Ring k's road: asphalt in pieces round it (but where the street already is), a dashed line between its lanes. */
    private static void road(City.Cell c, int k) {
        float cx = X[k], cz = midZ(k), mid = OUT[k] - LANE * 0.5f;
        int pieces = Math.max(32, (int) (OUT[k] * 2.3f));
        float halfLen = OUT[k] * (float) Math.tan(Math.PI / pieces) + 0.06f;
        float street = STREET;
        for (int q = 0; q < pieces; q++) {
            float a = (q + 0.5f) * 2f * (float) Math.PI / pieces, sa = (float) Math.sin(a), ca = (float) Math.cos(a);
            float px = cx + sa * mid, pz = cz + ca * mid;
            if (pz + LANE * 0.5f < street) continue;
            float[] f = City.yawFrame(a + (float) Math.PI * 0.5f);
            c.boxes.box(px, -0.13f, pz, LANE * 0.5f, 0.126f, halfLen, f, ASPHALT, DrawList.ASPHALT);
            if (q % 2 == 0 && pz > street + 0.5f)
                c.detail.box(px, 0.004f, pz, 0.07f, 0.01f, halfLen * 0.55f, f, 0xF2EEDF, DrawList.PAINT);
        }
    }

    /** Arm a of ring k: from the crossing straight into the ring, two lanes, a dashed line between, gravel verges. */
    private static void arm(City.Cell c, int k, int a) {
        float[] e = new float[2];
        armEnd(k, a, e);
        float ax = ARMS[k][a], az = City.EDGE_J * City.CELL, dx = e[0] - ax, dz = e[1] - az;
        float len = (float) Math.sqrt(dx * dx + dz * dz) + 1.5f, h = (float) Math.atan2(dx, dz);
        float ux = dx / (len - 1.5f), uz = dz / (len - 1.5f), mx = ax + ux * len * 0.5f, mz = az + uz * len * 0.5f;
        float[] f = City.yawFrame(h);
        c.boxes.box(mx, -0.13f, mz, City.ROAD, 0.126f, len * 0.5f, f, ASPHALT, DrawList.ASPHALT);
        // the dashes, from the street's far side on
        for (float t = (STREET - az) / Math.max(0.3f, uz) + 1f; t < len - 3f; t += 4f) {
            float px = ax + ux * (t + 1f), pz = az + uz * (t + 1f);
            c.detail.box(px, 0.004f, pz, 0.07f, 0.01f, 1f, f, 0xF2EEDF, DrawList.PAINT);
        }
        // the verges, past the street
        float ox = uz, oz = -ux, from = (STREET + 0.5f - az) / Math.max(0.3f, uz) + City.ROAD * Math.abs(ux) / Math.max(0.3f, uz);
        float vlen = len - 1.5f - from;
        if (vlen > 0.5f)
            for (int side = -1; side <= 1; side += 2) {
                float vx = ax + ux * (from + vlen * 0.5f) + ox * side * (City.ROAD + 0.6f), vz = az + uz * (from + vlen * 0.5f) + oz * side * (City.ROAD + 0.6f);
                c.boxes.box(vx, -0.11f, vz, 0.6f, 0.1f, vlen * 0.5f, f, 0xCDBB98, DrawList.GRAVEL);
            }
    }

    /** The great circle's island: paving round a fountain, the column in it, the jets; the towers by the road out. */
    private static void great(City.Cell c, float cx, float cz) {
        DrawList d = c.boxes, s = c.detail;
        float basin = 9f, rim = 0.9f, top = ISLAND_TOP + 0.05f;
        drum(d, cx, cz, 0f, top, basin + 2.6f, PAVE);
        // the basin: its rim of pale stone, the water in it
        drum(d, cx, cz, top - 0.05f, rim, basin, STONE);
        drum(d, cx, cz, top, rim - 0.12f, basin - 0.45f, WATER);
        float[][] boxes = {{0.92f, 0.45f}, {0.45f, 0.92f}, {0.76f, 0.76f}};
        for (float[] b : boxes) c.wall(cx - basin * b[0], cz - basin * b[1], cx + basin * b[0], cz + basin * b[1], rim);
        // the column on its stepped plinth, gilt on top; three lesser ones round it on the lower step
        float w = rim - 0.12f;
        drum(d, cx, cz, w - 0.1f, w + 1.2f, 3.6f, STONE);
        drum(d, cx, cz, w + 1.2f, w + 2.6f, 2.5f, IVORY);
        drum(d, cx, cz, w + 2.6f, w + 3.1f, 1.4f, STONE);
        float shaft = w + 3.1f, head = shaft + 13f;
        drum(d, cx, cz, shaft, head, 0.72f, IVORY);
        for (int b = 0; b < 3; b++) drum(s, cx, cz, shaft + 2f + b * 4f, shaft + 2.3f + b * 4f, 0.8f, STONE);
        d.box(cx, head + 0.35f, cz, 1.05f, 0.35f, 1.05f, null, STONE, DrawList.STONE);
        drum(s, cx, cz, head + 0.7f, head + 1.5f, 0.45f, GILT);
        s.ball(cx, head + 2.1f, cz, 0.75f, null, GILT, DrawList.MATTE);
        s.box(cx, head + 3.3f, cz, 0.07f, 0.6f, 0.07f, null, GILT, DrawList.GOLD);
        c.wall(cx - 3.6f, cz - 3.6f, cx + 3.6f, cz + 3.6f, head + 4f);
        for (int b = 0; b < 3; b++) {
            float a = b * 2f * (float) Math.PI / 3f + (float) Math.PI, x = cx + 3f * (float) Math.sin(a), z = cz + 3f * (float) Math.cos(a);
            drum(s, x, z, w + 1.2f, w + 7.5f, 0.32f, IVORY);
            drum(s, x, z, w + 7.5f, w + 7.8f, 0.48f, STONE);
            s.ball(x, w + 8.25f, z, 0.42f, null, GILT, DrawList.MATTE);
        }
        // the jets: from round the basin's inner edge, arching in toward the plinth, and three up
        // from the plinth's foot
        for (int q = 0; q < 16; q++) {
            float a = q * (float) Math.PI / 8f, sa = (float) Math.sin(a), ca = (float) Math.cos(a);
            float r0 = basin - 0.9f, r1 = 4.4f, peak = 3.1f;
            float px = 0f, py = w, pr = r0;
            for (int p = 1; p <= 5; p++) {
                float t = p / 5f, rr = r0 + (r1 - r0) * t, yy = w + 4f * peak * t * (1f - t);
                float mx = cx + sa * (pr + rr) * 0.5f, mz = cz + ca * (pr + rr) * 0.5f, my = (py + yy) * 0.5f;
                float run = pr - rr, rise = yy - py, len = (float) Math.sqrt(run * run + rise * rise);
                // a thin rod of spray along the arc's piece: in the plane through the middle
                float ux = -sa * run / len, uz = -ca * run / len, uy = rise / len;
                s.box(mx, my, mz, 0.045f, 0.045f, len * 0.5f + 0.04f, Canal.along(ux, uy, uz), SPRAY, DrawList.GLOW);
                pr = rr;
                py = yy;
            }
        }
        for (int b = 0; b < 3; b++) {
            float a = b * 2f * (float) Math.PI / 3f, x = cx + 4.1f * (float) Math.sin(a), z = cz + 4.1f * (float) Math.cos(a);
            s.box(x, w + 1.6f, z, 0.06f, 1.6f, 0.06f, null, SPRAY, DrawList.GLOW);
            s.box(x, w + 3.2f, z, 0.2f, 0.06f, 0.2f, City.yawFrame(a), SPRAY, DrawList.GLOW);
        }
        Landmark.gateTowers(c, City.routeX(towerZ()), towerZ(), TOWER_GAP, TOWER_H, TOWER_W);
    }

    /** The laboratory's ring's island: a planter of dark stone, bushes in it, the pylon lit up its faces. */
    private static void lab(City.Cell c, float cx, float cz) {
        DrawList d = c.boxes, s = c.detail;
        drum(d, cx, cz, 0f, ISLAND_TOP + 0.55f, 3.2f, 0x6E6A66);
        drum(d, cx, cz, ISLAND_TOP + 0.4f, ISLAND_TOP + 0.6f, 2.9f, 0x5A4636);
        for (int q = 0; q < 7; q++) {
            float a = q * 0.9f, r = 2.2f, x = cx + r * (float) Math.sin(a), z = cz + r * (float) Math.cos(a);
            s.ball(x, ISLAND_TOP + 0.9f, z, 0.55f + (q % 3) * 0.08f, null, 0x3F6B35, DrawList.MATTE);
        }
        float h = 7.5f, w = 0.55f;
        d.box(cx, ISLAND_TOP + 0.5f + h * 0.5f, cz, w, h * 0.5f, w, null, DARK, DrawList.PAINT);
        d.box(cx, ISLAND_TOP + 0.6f + h, cz, w + 0.12f, 0.1f, w + 0.12f, null, 0x6E7378, DrawList.POLISHED);
        for (int side = 0; side < 4; side++) {
            float fx = side == 1 ? 1f : side == 3 ? -1f : 0f, fz = side == 0 ? 1f : side == 2 ? -1f : 0f;
            s.box(cx + fx * (w + 0.01f), ISLAND_TOP + 0.5f + h * 0.55f, cz + fz * (w + 0.01f), fz != 0f ? 0.09f : 0.02f, h * 0.4f,
                    fx != 0f ? 0.09f : 0.02f, null, LAB_GLOW, DrawList.GLOW);
        }
        c.wall(cx - 1.2f, cz - 1.2f, cx + 1.2f, cz + 1.2f, ISLAND_TOP + h + 0.8f);
    }
}
