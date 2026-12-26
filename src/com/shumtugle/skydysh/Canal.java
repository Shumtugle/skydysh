package com.shumtugle.skydysh;

/**
 * The canal: a loop of water out of the sea and back into it. From the beach west of the town's
 * middle it goes up a column of the town in place of its blocks, between the two streets either
 * side, its quays paved along them; past the town's last street it turns east through the fields
 * behind the town, under a high bridge on the road out, and at the east woods turns down through
 * them to the wild shore and the sea. Stone quays the whole way, high over the water, a coping
 * along their top, a railing. In the town every street crosses it on a stone bridge at the
 * street's own level, its pavements on it, an arch under it a yacht goes through with its mast
 * laid down; all but one, which stops at the quay either side, a high footbridge over the water
 * between (see FOOT_J).
 *
 * Its line is a few straight pieces; the water is whatever lies within HALF of it.
 */
final class Canal {
    // its line, from the west mouth round to the east mouth: these corners, each bend rounded on
    // an arc so wide, in so many pieces. Its mouths run far out into the sea, its quays going on
    // out as two stone piers either side of the water
    static final float MOUTH_Z = City.SHORE * City.CELL + City.WATERLINE - 105f;
    static final float[] CX = {-288f, -288f, -226f, 690f, 736f, 736f};
    static final float[] CZ = {MOUTH_Z, 730f, 800f, 800f, 754f, MOUTH_Z};
    static final float ROUND = 34f;
    static final int ARC = 4;
    static final float[] PX, PZ;
    static final int N;

    static {
        int n = 2 + (CX.length - 2) * (ARC + 1);
        float[] px = new float[n], pz = new float[n];
        int m = 0;
        px[m] = CX[0];
        pz[m++] = CZ[0];
        for (int k = 1; k + 1 < CX.length; k++) {
            float ix = CX[k] - CX[k - 1], iz = CZ[k] - CZ[k - 1], il = (float) Math.sqrt(ix * ix + iz * iz);
            float ox = CX[k + 1] - CX[k], oz = CZ[k + 1] - CZ[k], ol = (float) Math.sqrt(ox * ox + oz * oz);
            ix /= il;
            iz /= il;
            ox /= ol;
            oz /= ol;
            float turn = (float) Math.acos(Math.max(-1f, Math.min(1f, ix * ox + iz * oz)));
            float back = ROUND * (float) Math.tan(turn * 0.5f);
            // from where the arc leaves the way in to where it joins the way out, along a curve
            float sx = CX[k] - ix * back, sz = CZ[k] - iz * back, ex = CX[k] + ox * back, ez = CZ[k] + oz * back;
            for (int q = 0; q <= ARC; q++) {
                float t = q / (float) ARC, u = 1f - t;
                // a quadratic through the corner: near enough an arc for so small a turn
                px[m] = u * u * sx + 2f * u * t * CX[k] + t * t * ex;
                pz[m++] = u * u * sz + 2f * u * t * CZ[k] + t * t * ez;
            }
        }
        px[m] = CX[CX.length - 1];
        pz[m++] = CZ[CX.length - 1];
        PX = px;
        PZ = pz;
        N = m;
    }
    // the water's half width; its bed; its walls' thickness; the coping's width along their top,
    // its top; the railing, how far in from the coping's outer edge and how high
    static final float HALF = 10f, BED = City.WATER - 2.6f, WALL = 0.4f, COPING = 1.4f, TOP = City.WALK_TOP;
    static final float RAIL_IN = 0.25f, RAIL_HIGH = 1f;
    /** The town's column it runs up in place of the blocks, and its middle there. */
    static final int COLUMN = -5;
    static final float X_W = CX[0];
    /** The one row whose street stops at the canal, the footbridge high over it. */
    static final int FOOT_J = City.SHORE + 3;
    /** The rows whose streets cross it on a bridge for cars: all the town's but the footbridge's. */
    static final int[] DRAW_J = bridgeRows();

    private static int[] bridgeRows() {
        int[] r = new int[City.EDGE_J - City.SHORE];
        int n = 0;
        for (int j = City.SHORE; j <= City.EDGE_J; j++) if (j != FOOT_J) r[n++] = j;
        return r;
    }

    // a bridge's pavements either side of the road, how wide; its parapets, how thick and how
    // high over the pavement; under it the arch: its crown so far under the street, its feet so
    // far over the water at the quays; how many strips it is drawn in
    static final float BRIDGE_WALK = 2.4f, PARAPET_HALF = 0.25f, PARAPET_HIGH = 0.95f, CROWN = -1.1f, SPRING = 0.4f;
    static final int ARCH_STRIPS = 16;
    /** Half the width of a bridge for cars, from its middle to the outside of a parapet. */
    static final float BRIDGE_HALF = City.ROAD + BRIDGE_WALK + 2f * PARAPET_HALF;
    // how far round the water what was built there is taken away: whole, small things; ground cut back to
    static final float CUT_SMALL = HALF + COPING + 1.2f, CUT_GROUND = HALF + 0.7f;

    // the high bridge on the road out: where it crosses, the deck's top, how far its ramps run
    // south and north of the water, how far the deck runs flat past the water either side
    static final float ROAD_Z = 800f, DECK_TOP = Island.YACHT_DECK + Island.MAST + 2.4f;
    static final float FLAT = 4f, RAMP_N = 72f;
    // the south ramp starts where the road leaves the great circle (see Circus)
    static final float RAMP_S = ROAD_Z - HALF - COPING - FLAT - Circus.exitZ(Circus.GREAT) - 0.6f;

    private Canal() {
    }

    /** How far (x, z) is from the canal's line. */
    static float dist(float x, float z) {
        float best = Float.MAX_VALUE;
        for (int k = 0; k + 1 < N; k++) {
            float ax = PX[k], az = PZ[k], dx = PX[k + 1] - ax, dz = PZ[k + 1] - az;
            float l2 = dx * dx + dz * dz;
            float t = Math.max(0f, Math.min(1f, ((x - ax) * dx + (z - az) * dz) / l2));
            float ex = ax + dx * t - x, ez = az + dz * t - z, d = ex * ex + ez * ez;
            if (d < best) best = d;
        }
        return (float) Math.sqrt(best);
    }

    /** (x, z) in p kept within the water, so far in from its walls: moved straight back toward the line if past. */
    static void keepIn(float[] p, float margin) {
        float x = p[0], z = p[1], best = Float.MAX_VALUE, bx = x, bz = z;
        for (int k = 0; k + 1 < N; k++) {
            float ax = PX[k], az = PZ[k], dx = PX[k + 1] - ax, dz = PZ[k + 1] - az;
            float l2 = dx * dx + dz * dz;
            float t = Math.max(0f, Math.min(1f, ((x - ax) * dx + (z - az) * dz) / l2));
            float qx = ax + dx * t, qz = az + dz * t, d = (qx - x) * (qx - x) + (qz - z) * (qz - z);
            if (d < best) {
                best = d;
                bx = qx;
                bz = qz;
            }
        }
        float d = (float) Math.sqrt(best), lim = HALF - margin;
        if (d <= lim || d < 1e-4f) return;
        p[0] = bx + (x - bx) * lim / d;
        p[1] = bz + (z - bz) * lim / d;
    }

    /** Whether (x, z) is on the top of one of the mouths' piers, out past the shore road: its coping, walked on. */
    static boolean pier(float x, float z) {
        if (z > City.SHORE * City.CELL - City.CURB || z < PZ[0]) return false;
        if (!near(x, z, COPING)) return false;
        return dist(x, z) >= HALF;
    }

    /** Whether (x, z) is over the canal's water. */
    static boolean water(float x, float z) {
        if (x < CX[0] - HALF - 1f || x > CX[4] + HALF + 1f || z < PZ[0] - 1f || z > ROAD_Z + HALF + 1f) return false;
        return dist(x, z) < HALF;
    }

    /** Whether (x, z) is within m of the water. */
    static boolean near(float x, float z, float m) {
        if (x < CX[0] - HALF - m || x > CX[4] + HALF + m || z < PZ[0] - m || z > ROAD_Z + HALF + m) return false;
        return dist(x, z) < HALF + m;
    }

    /** Whether the canal passes through cell (i, j), or near it. */
    static boolean crosses(int i, int j) {
        float x0 = i * City.CELL, z0 = j * City.CELL, c = City.CELL * 0.5f;
        float r = c * 1.42f + CUT_SMALL + 2f;
        return near(x0 + c, z0 + c, r - HALF);
    }

    /** Whether the street of row j crosses here on a bridge for cars. */
    static boolean drawRow(int j) {
        for (int d : DRAW_J) if (d == j) return true;
        return false;
    }

    /** Whether (x, z) is on a bridge for cars over the canal in the town, its road or its pavements. */
    static boolean deck(float x, float z) {
        return lift(x, z) >= 0;
    }

    /** Which of the bridges for cars lies over (x, z): its place in DRAW_J, or -1. */
    static int lift(float x, float z) {
        if (Math.abs(x - X_W) > HALF + COPING) return -1;
        int j = Math.round(z / City.CELL);
        if (Math.abs(z - j * City.CELL) >= City.ROAD + BRIDGE_WALK) return -1;
        for (int k = 0; k < DRAW_J.length; k++) if (DRAW_J[k] == j) return k;
        return -1;
    }

    /** Whether a bridge for cars is over (x, z): a road to drive and walk on (they stand for good now). */
    static boolean down(float x, float z) {
        return lift(x, z) >= 0;
    }

    /** How high a bridge's top is at (x, z): its road, or its pavements a step up. */
    static float deckTop(float x, float z) {
        int j = Math.round(z / City.CELL);
        return Math.abs(z - j * City.CELL) > City.ROAD ? City.WALK_TOP : 0f;
    }

    // ---- the ways between the water and the quays: iron ladders up the walls, and in the town a
    // slipway on each bank, a car's way down to the water ----

    /** The ladders: one every so far along each side, not nearer a bridge, the slipways or the stairs than so. */
    static final float LADDER_EVERY = 48f, LADDER_CLEAR = 12f;
    /** Each ladder on its wall's face over the water: x, z, then the way off the wall toward the water (x, z). */
    static final float[] LADDERS;
    static final int LADDER_N;
    /** A ladder's bottom (in the water, under her as she swims), and how wide the railing is open over it. */
    static final float LADDER_BOTTOM = City.WATER - 0.6f, LADDER_GAP = 0.9f;

    // the slipways, in the town's stretch: the bank each is on (west -1, east 1), the row of the
    // street south of its block; how wide, the landing at the quay's level at its south end, then
    // the slope down north to its foot so far under the water
    static final int[] SLIP_E = {-1, 1}, SLIP_J = {1, 5};
    static final float SLIP_W = 4.6f, SLIP_LAND = 8f, SLIP_LEN = 36f, SLIP_LOW = City.WATER - 1.2f;
    /** How far north of its street a slipway's landing begins (past the bridge and its pavements). */
    static final float SLIP_FROM = City.ROAD + BRIDGE_WALK + 1.5f;

    static {
        float[] l = new float[4 * 128];
        int n = 0;
        for (int k = 0; k + 1 < N && n < 128; k++) {
            float ax = PX[k], az = PZ[k], dx = PX[k + 1] - ax, dz = PZ[k + 1] - az, len = (float) Math.sqrt(dx * dx + dz * dz);
            if (len < 2f * LADDER_CLEAR) continue;
            float fx = dx / len, fz = dz / len, sx = fz, sz = -fx;
            for (float t = LADDER_EVERY * 0.5f; t < len - LADDER_CLEAR && n < 128; t += LADDER_EVERY) {
                if (t < LADDER_CLEAR) continue;
                for (int e = -1; e <= 1; e += 2) {
                    float x = ax + fx * t + sx * e * HALF, z = az + fz * t + sz * e * HALF;
                    if (!ladderRoom(x, z)) continue;
                    l[n * 4] = x;
                    l[n * 4 + 1] = z;
                    l[n * 4 + 2] = -sx * e;
                    l[n * 4 + 3] = -sz * e;
                    n++;
                }
            }
        }
        // and one either side of the trail's jump on each wall, just clear of the gap in the railing
        for (int e = -1; e <= 1 && n + 4 <= 128; e += 2)
            for (int w = -1; w <= 1; w += 2) {
                l[n * 4] = Trail.JUMP_X + e * (Trail.RAMP_HALF + LADDER_CLEAR + 1f);
                l[n * 4 + 1] = ROAD_Z + w * HALF;
                l[n * 4 + 2] = 0f;
                l[n * 4 + 3] = -w;
                n++;
            }
        LADDERS = l;
        LADDER_N = n;
    }

    /**
     * Whether a ladder may stand on the wall at (x, z): clear of the bridges, the footbridges'
     * stairs, the slipways, the high bridge, and the gap in the railing for the trail's jump.
     */
    private static boolean ladderRoom(float x, float z) {
        // the long reach in the fields: only the high bridge and the jump in the way (once the
        // whole reach was kept clear for the bridge, and one in the water there had no way out)
        if (Math.abs(z - ROAD_Z) < HALF + LADDER_CLEAR + 6f && x > X_W + HALF + 20f) {
            if (Math.abs(x - City.routeX(z)) < City.ROUTE_HALF + 0.6f + LADDER_CLEAR + 6f) return false;
            if (Math.abs(x - Trail.JUMP_X) < Trail.RAMP_HALF + LADDER_CLEAR) return false;
        }
        if (Math.abs(x - X_W) < HALF + 1f) {
            int j = Math.round(z / City.CELL);
            float off = Math.abs(z - j * City.CELL);
            if (j >= City.SHORE && j <= City.EDGE_J && off < City.ROAD + BRIDGE_WALK + LADDER_CLEAR * 0.5f) return false;
            // a footbridge's stair runs along the quay north of its street
            int jb = (int) Math.floor(z / City.CELL);
            if (jb >= City.SHORE && jb <= City.EDGE_J && stairs(jb, z - jb * City.CELL + 4f)) return false;
            for (int k = 0; k < SLIP_E.length; k++) {
                float z0 = SLIP_J[k] * City.CELL + SLIP_FROM;
                if ((x - X_W) * SLIP_E[k] > 0f && z > z0 - LADDER_CLEAR && z < z0 + SLIP_LAND + SLIP_LEN + LADDER_CLEAR) return false;
            }
        }
        return true;
    }

    /** Whether (x, z) is within reach of a ladder up a wall (along the railing over it). */
    static boolean nearLadder(float x, float z, float reach) {
        for (int k = 0; k < LADDER_N; k++) {
            float dx = LADDERS[k * 4] - x, dz = LADDERS[k * 4 + 1] - z;
            if (dx * dx + dz * dz < reach * reach) return true;
        }
        return false;
    }

    /** The top of a slipway at (x, z) (its landing, its slope; under the water at its foot), or NaN if none is there. */
    static float slip(float x, float z) {
        for (int k = 0; k < SLIP_E.length; k++) {
            int e = SLIP_E[k];
            float off = (x - X_W) * e;
            if (off < HALF - SLIP_W || off > HALF + 0.01f) continue;
            float t = z - (SLIP_J[k] * City.CELL + SLIP_FROM);
            if (t < 0f || t > SLIP_LAND + SLIP_LEN) continue;
            if (t <= SLIP_LAND) return TOP;
            return TOP + (SLIP_LOW - TOP) * (t - SLIP_LAND) / SLIP_LEN;
        }
        return Float.NaN;
    }

    /** Whether (x, z) is on a slipway clear of the water (a wheel's height over it): dry ground in the canal's bounds. */
    static boolean dry(float x, float z) {
        float s = slip(x, z);
        return !Float.isNaN(s) && s >= City.WATER + DRY_OVER;
    }

    /** How high over the water a slipway is still dry: lower, a car stops there, she wades. */
    static final float DRY_OVER = 0.5f;

    /** Whether (x, z) is by a slipway's landing on its quay (the railing open there, nothing standing). */
    static boolean slipGap(float x, float z, float out) {
        for (int k = 0; k < SLIP_E.length; k++) {
            int e = SLIP_E[k];
            float off = (x - X_W) * e;
            if (off < HALF || off > HALF + COPING + out) continue;
            float t = z - (SLIP_J[k] * City.CELL + SLIP_FROM);
            if (t > -0.5f && t < SLIP_LAND + 0.5f) return true;
        }
        return false;
    }

    /** A slipway whose landing is in cell (i, j): its stone, stepped in short lengths down to the bed, the landing's edge. */
    private static void slipways(City.Cell c, DrawList d, DrawList small, float cx0, float cz0, float cx1, float cz1) {
        for (int k = 0; k < SLIP_E.length; k++) {
            int e = SLIP_E[k];
            float z0 = SLIP_J[k] * City.CELL + SLIP_FROM, xin = X_W + e * (HALF - SLIP_W), xm = X_W + e * (HALF - SLIP_W * 0.5f);
            if (xm < cx0 || xm >= cx1 || z0 < cz0 || z0 >= cz1) continue;
            float total = SLIP_LAND + SLIP_LEN;
            // the body: short lengths from the bed up to just under the top
            for (float t = 0f; t < total; t += 2f) {
                float b = Math.min(total, t + 2f), top = Math.min(slip(xm, z0 + t + 0.01f), slip(xm, z0 + b - 0.01f)) - 0.3f;
                if (top <= BED) continue;
                d.box(xm, (BED + top) * 0.5f, z0 + (t + b) * 0.5f, SLIP_W * 0.5f, (top - BED) * 0.5f, (b - t) * 0.5f, null, STONE, DrawList.STONE);
            }
            // the landing, flat at the quay's level
            d.box(xm, TOP - 0.15f, z0 + SLIP_LAND * 0.5f, SLIP_W * 0.5f, 0.15f, SLIP_LAND * 0.5f, null, 0xCDBFA6, DrawList.PAVING);
            // the slope, one slab tilted down to its foot
            float drop = TOP - SLIP_LOW, sl = (float) Math.sqrt(SLIP_LEN * SLIP_LEN + drop * drop);
            float[] t = along(0f, -drop, SLIP_LEN);
            d.box(xm, (TOP + SLIP_LOW) * 0.5f - 0.15f, z0 + SLIP_LAND + SLIP_LEN * 0.5f, SLIP_W * 0.5f, 0.15f, sl * 0.5f, t, 0xCDBFA6, DrawList.PAVING);
            // a stone kerb along the water's side, low, painted white at the landing
            float[] kt = along(0f, -drop, SLIP_LEN);
            small.box(xin + e * 0.12f, TOP + 0.06f, z0 + SLIP_LAND * 0.5f, 0.12f, 0.08f, SLIP_LAND * 0.5f, null, 0xEDE6D6, DrawList.PAINT);
            small.box(xin + e * 0.12f, (TOP + SLIP_LOW) * 0.5f - 0.02f, z0 + SLIP_LAND + SLIP_LEN * 0.5f, 0.12f, 0.08f, sl * 0.5f, kt, CAP, DrawList.PLAIN);
        }
    }

    // ---- a yacht in the town lays its mast down for the bridges: from so far out at sea before
    // the mouth, up to so far past the town's last street; how long the mast takes to go down or up ----
    static final float MAST_FROM = 70f, MAST_PAST = 40f, MAST_S = 3f;

    /** Whether a yacht at (x, z) goes with its mast down: in the town's stretch of the canal, or coming up to its mouth. */
    static boolean mastDown(float x, float z) {
        if (Math.abs(x - X_W) > HALF + 6f) return false;
        return z > PZ[0] - MAST_FROM && z < City.EDGE_J * City.CELL + MAST_PAST;
    }


    /** Whether a street from crossing (i, j) a step along di (east-west) crosses the canal. */
    static boolean over(int i, int di) {
        return Math.min(i, i + di) == COLUMN && Math.max(i, i + di) == COLUMN + 1;
    }

    // ---- the road out's high bridge ----

    /** How high the road out stands at z, over the fields: its ramps up to the bridge and down. */
    static float rise(float z) {
        float s0 = ROAD_Z - HALF - COPING - FLAT, n0 = ROAD_Z + HALF + COPING + FLAT;
        if (z <= s0 - RAMP_S || z >= n0 + RAMP_N) return 0f;
        if (z < s0) return DECK_TOP * smooth((z - (s0 - RAMP_S)) / RAMP_S);
        if (z > n0) return DECK_TOP * smooth(1f - (z - n0) / RAMP_N);
        return DECK_TOP;
    }

    private static float smooth(float t) {
        // a little eased at its foot and at its top, straight between
        t = Math.max(0f, Math.min(1f, t));
        float e = 0.12f;
        if (t < e) return t * t / (2f * e) / (1f - e);
        if (t > 1f - e) return 1f - (1f - t) * (1f - t) / (2f * e) / (1f - e);
        return (t - e * 0.5f) / (1f - e);
    }

    /** The road out's surface at (x, z) if (x, z) is on its ramps or its bridge; NaN if not. */
    static float onRoad(float x, float z) {
        float r = rise(z);
        if (r <= 0f) return Float.NaN;
        if (Math.abs(x - City.routeX(z)) > City.ROUTE_HALF + 0.7f) return Float.NaN;
        return r;
    }

    /** A frame whose own z runs along (dx, dy, dz), its x level across it (row by row, a fresh array). */
    static float[] along(float dx, float dy, float dz) {
        float l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        float zx = dx / l, zy = dy / l, zz = dz / l;
        float h = (float) Math.sqrt(zz * zz + zx * zx);
        float xx = zz / h, xy = 0f, xz = -zx / h;
        // y = z cross x
        float yx = zy * xz - zz * xy, yy = zz * xx - zx * xz, yz = zx * xy - zy * xx;
        return new float[]{xx, yx, zx, xy, yy, zy, xz, yz, zz};
    }

    // ---- taking away what was built where the water goes ----

    /**
     * Out of a cell just built, what stands where the canal goes: the ground cut back from the
     * water in strips; small things (a tree, a lamp, a bench, a sunshade) taken away whole if
     * they stand by it; walls likewise; the crowns, lamps, benches and loungers kept for others.
     */
    static void carve(City.Cell c) {
        carve(c.boxes);
        carve(c.detail);
        carve(c.parked);
        if (c.parked.carsApart() != null) carve(c.parked.carsApart());
        int m = 0;
        for (int k = 0; k < c.parked.modelN; k++) {
            int o = k * DrawList.MODEL;
            if (near(c.parked.models[o], c.parked.models[o + 2], CUT_SMALL - HALF + 1f)) continue;
            System.arraycopy(c.parked.models, o, c.parked.models, m++ * DrawList.MODEL, DrawList.MODEL);
        }
        c.parked.modelN = m;
        carveWalls(c);
        c.crownN = keepAway(c.crowns, c.crownN, 4);
        c.benchN = keepAway(c.benches, c.benchN, 3);
        c.loungerN = keepAway(c.loungers, c.loungerN, 2);
        c.lampN = keepAway(c.lamps, c.lampN, 2);
        c.parkedN = keepAway(c.parkedCars, c.parkedN, 5);
    }

    private static int keepAway(float[] a, int n, int size) {
        int m = 0;
        for (int k = 0; k < n; k++) {
            int o = k * size;
            if (near(a[o], a[o + 1], CUT_SMALL - HALF)) continue;
            if (m != k) System.arraycopy(a, o, a, m * size, size);
            m++;
        }
        return m;
    }

    private static final DrawList KEEP = new DrawList();

    /**
     * A stretch of street by the water, cut back from it. Its paint is worked out from where a
     * pixel lies in its box (the middle line, the edge lines), so it is not cut in strips across
     * its width as other ground is: each strip would paint a street of its own, a line down each.
     * Along its length, where all of its width is out of the water, it stays whole; only where the
     * water takes a bite of its side is it kept in strips, plain asphalt there.
     */
    private static void road(float[] b, int o) {
        float x = b[o], y = b[o + 1], z = b[o + 2], hx = b[o + 3], hy = b[o + 4], hz = b[o + 5];
        boolean alongX = hx >= hz;
        float len = alongX ? hx : hz, wide = alongX ? hz : hx;
        int strips = Math.max(1, (int) Math.ceil(wide * 2f / 1f));
        float sw = wide / strips;
        int steps = Math.max(2, (int) Math.ceil(len * 2f / 0.5f));
        float step = len * 2f / steps;
        boolean[][] out = new boolean[strips][steps + 1];
        boolean[] whole = new boolean[steps + 1];
        for (int q = 0; q <= steps; q++) {
            float t = -len + q * step;
            boolean all = q < steps;
            for (int s = 0; s < strips; s++) {
                float mid = -wide + (s * 2 + 1) * sw;
                float px = alongX ? x + t : x + mid, pz = alongX ? z + mid : z + t;
                out[s][q] = q < steps && !near(px, pz, CUT_GROUND - HALF);
                all &= out[s][q];
            }
            whole[q] = all;
        }
        int color = rgb(b, o);
        // the whole width, painted as one street
        float from = Float.NaN;
        for (int q = 0; q <= steps; q++) {
            float t = -len + q * step;
            if (whole[q] && Float.isNaN(from)) from = t;
            if (!whole[q] && !Float.isNaN(from)) {
                float cx = (from + t) * 0.5f, ch = (t - from) * 0.5f;
                if (alongX) KEEP.box(x + cx, y, z, ch, hy, wide, null, color, DrawList.ROAD);
                else KEEP.box(x, y, z + cx, wide, hy, ch, null, color, DrawList.ROAD);
                from = Float.NaN;
            }
        }
        // the bitten edge, in strips of bare asphalt
        for (int s = 0; s < strips; s++) {
            float mid = -wide + (s * 2 + 1) * sw;
            from = Float.NaN;
            for (int q = 0; q <= steps; q++) {
                float t = -len + q * step;
                boolean keep = out[s][q] && !whole[q];
                if (keep && Float.isNaN(from)) from = t;
                if (!keep && !Float.isNaN(from)) {
                    float cx = (from + t) * 0.5f, ch = (t - from) * 0.5f;
                    if (alongX) KEEP.box(x + cx, y, z + mid, ch, hy, sw, null, color, DrawList.ASPHALT);
                    else KEEP.box(x + mid, y, z + cx, sw, hy, ch, null, color, DrawList.ASPHALT);
                    from = Float.NaN;
                }
            }
        }
    }

    private static void carve(DrawList d) {
        int n = d.count;
        float[] b = d.boxes;
        boolean any = false;
        for (int k = 0; k < n && !any; k++) {
            int o = k * DrawList.STRIDE;
            float r = (float) Math.sqrt(b[o + 3] * b[o + 3] + b[o + 5] * b[o + 5]);
            if (near(b[o], b[o + 2], CUT_SMALL - HALF + r)) any = true;
        }
        if (!any) return;
        KEEP.count = 0;
        for (int k = 0; k < n; k++) {
            int o = k * DrawList.STRIDE;
            float x = b[o], y = b[o + 1], z = b[o + 2], hx = b[o + 3], hy = b[o + 4], hz = b[o + 5];
            float r = (float) Math.sqrt(hx * hx + hz * hz);
            if (!near(x, z, CUT_SMALL - HALF + r)) {
                copy(b, o);
                continue;
            }
            boolean plain = b[o + 6] == 1f && b[o + 10] == 1f && b[o + 14] == 1f;
            if (plain && b[o + 18] == DrawList.ROAD && (hx > 1.6f || hz > 1.6f)) {
                road(b, o);
                continue;
            }
            if (plain && (hx > 1.6f || hz > 1.6f)) {
                // ground or a long thing on it: cut back from the water in strips, along its length
                boolean alongX = hx >= hz;
                float len = alongX ? hx : hz, wide = alongX ? hz : hx;
                int strips = Math.max(1, (int) Math.ceil(wide * 2f / 1f));
                float sw = wide / strips;
                for (int s = 0; s < strips; s++) {
                    float mid = -wide + (s * 2 + 1) * sw;
                    int steps = Math.max(2, (int) Math.ceil(len * 2f / 0.5f));
                    float step = len * 2f / steps;
                    float from = Float.NaN;
                    for (int q = 0; q <= steps; q++) {
                        float t = -len + q * step;
                        float px = alongX ? x + t : x + mid, pz = alongX ? z + mid : z + t;
                        boolean out = q < steps && !near(px, pz, CUT_GROUND - HALF);
                        if (out && Float.isNaN(from)) from = t;
                        if (!out && !Float.isNaN(from)) {
                            float a = from, e = t;
                            float cx = (a + e) * 0.5f, ch = (e - a) * 0.5f;
                            if (alongX) KEEP.box(x + cx, y, z + mid, ch, hy, sw, null, rgb(b, o), b[o + 18]);
                            else KEEP.box(x + mid, y, z + cx, sw, hy, ch, null, rgb(b, o), b[o + 18]);
                            from = Float.NaN;
                        }
                    }
                }
                continue;
            }
            // a small thing, or a turned one: gone if it stands by the water
            if (near(x, z, CUT_SMALL - HALF)) continue;
            copy(b, o);
        }
        float[] kb = KEEP.boxes;
        if (d.boxes.length < kb.length) d.boxes = new float[kb.length];
        System.arraycopy(kb, 0, d.boxes, 0, KEEP.count * DrawList.STRIDE);
        d.count = KEEP.count;
    }

    private static void copy(float[] b, int o) {
        KEEP.box(b[o], b[o + 1], b[o + 2], b[o + 3], b[o + 4], b[o + 5], null, 0, 0);
        System.arraycopy(b, o, KEEP.boxes, (KEEP.count - 1) * DrawList.STRIDE, DrawList.STRIDE);
    }

    private static int rgb(float[] b, int o) {
        return Math.round(b[o + 15] * 255f) << 16 | Math.round(b[o + 16] * 255f) << 8 | Math.round(b[o + 17] * 255f);
    }

    private static void carveWalls(City.Cell c) {
        float[] w = c.walls;
        int n = c.wallN, m = 0;
        float[] out = new float[Math.max(w.length, (n + 64) * City.Cell.WALL * 3)];
        for (int k = 0; k < n; k++) {
            int o = k * City.Cell.WALL;
            float x0 = w[o], z0 = w[o + 1], x1 = w[o + 2], z1 = w[o + 3];
            float cx = (x0 + x1) * 0.5f, cz = (z0 + z1) * 0.5f, hx = (x1 - x0) * 0.5f, hz = (z1 - z0) * 0.5f;
            float r = (float) Math.sqrt(hx * hx + hz * hz);
            if (!near(cx, cz, CUT_SMALL - HALF + r)) {
                System.arraycopy(w, o, out, m++ * City.Cell.WALL, City.Cell.WALL);
                continue;
            }
            if (hx > 1.6f || hz > 1.6f) {
                // a long wall: cut where it goes over the water, the rest kept
                boolean alongX = hx >= hz;
                float len = alongX ? hx : hz;
                int steps = Math.max(2, (int) Math.ceil(len * 2f / 0.5f));
                float step = len * 2f / steps, from = Float.NaN;
                for (int q = 0; q <= steps; q++) {
                    float t = -len + q * step;
                    float px = alongX ? cx + t : cx, pz = alongX ? cz : cz + t;
                    boolean keep = q < steps && !near(px, pz, COPING + 0.4f);
                    if (keep && Float.isNaN(from)) from = t;
                    if (!keep && !Float.isNaN(from)) {
                        int p = m++ * City.Cell.WALL;
                        if (p + City.Cell.WALL > out.length) break;
                        out[p] = alongX ? cx + from : x0;
                        out[p + 1] = alongX ? z0 : cz + from;
                        out[p + 2] = alongX ? cx + t : x1;
                        out[p + 3] = alongX ? z1 : cz + t;
                        out[p + 4] = w[o + 4];
                        out[p + 5] = w[o + 5];
                        from = Float.NaN;
                    }
                }
                continue;
            }
            if (near(cx, cz, CUT_SMALL - HALF)) continue;
            System.arraycopy(w, o, out, m++ * City.Cell.WALL, City.Cell.WALL);
        }
        c.walls = out;
        c.wallN = m;
    }

    // ---- the canal itself ----
    static final float PIECE = 8f;
    static final int STONE = 0xB9AC94, CAP = 0xDCD2BE, BEDC = 0x4F5A48, IRON = 0x2C2B2E;

    /**
     * What of the canal stands in cell (i, j): each stretch of it whose middle is in the cell —
     * its bed, its water, its walls and their coping, the railing along them (and the walls kept
     * for it); the bridge for cars, the barrier where a street stops at it; the road out's bridge.
     */
    static void build(City city, City.Cell c, int i, int j) {
        DrawList d = c.boxes, small = c.detail;
        float cx0 = i * City.CELL, cz0 = j * City.CELL, cx1 = cx0 + City.CELL, cz1 = cz0 + City.CELL;
        for (int k = 0; k + 1 < N; k++) {
            float ax = PX[k], az = PZ[k], dx = PX[k + 1] - ax, dz = PZ[k + 1] - az;
            float len = (float) Math.sqrt(dx * dx + dz * dz);
            float fx = dx / len, fz = dz / len, sx = fz, sz = -fx;
            float[] t = along(dx, 0f, dz);
            int pieces = Math.max(1, Math.round(len / PIECE));
            float pl = len / pieces;
            // past the ends of a bend the pieces run on a little, so that the bend has no gap
            float overLo = k > 0 ? joint(k) : 0f, overHi = k + 2 < N ? joint(k + 1) : 0f;
            // at a bend the outer side runs on past the joint and the inner side stops short of it
            int outLo = 0, outHi = 0;
            if (k > 0) {
                float px0 = PX[k] - PX[k - 1], pz0 = PZ[k] - PZ[k - 1], pl0 = (float) Math.sqrt(px0 * px0 + pz0 * pz0);
                outLo = (fx * pz0 / pl0 - fz * px0 / pl0) > 0f ? -1 : 1;
            }
            if (k + 2 < N) {
                float nx = PX[k + 2] - PX[k + 1], nz = PZ[k + 2] - PZ[k + 1], nl = (float) Math.sqrt(nx * nx + nz * nz);
                outHi = (nx / nl * sx + nz / nl * sz) > 0f ? -1 : 1;
            }
            for (int p = 0; p < pieces; p++) {
                float m = (p + 0.5f) * pl, mx = ax + fx * m, mz = az + fz * m;
                if (mx < cx0 || mx >= cx1 || mz < cz0 || mz >= cz1) continue;
                boolean first = p == 0 && k > 0, last = p == pieces - 1 && k + 2 < N;
                // the water and its bed run on past a joint on both sides (the ground hides them)
                float lo = first ? overLo : 0f, hi = last ? overHi : 0f;
                float hl = pl * 0.5f + (lo + hi) * 0.5f, sh = (hi - lo) * 0.5f;
                float px = mx + fx * sh, pz = mz + fz * sh;
                d.box(px, BED - 0.3f, pz, HALF + WALL, 0.3f, hl, t, BEDC, DrawList.STONE);
                d.box(px, City.WATER - 0.25f, pz, HALF, 0.25f, hl, t, 0x2D6990, DrawList.SEA);
                for (int e = -1; e <= 1; e += 2) {
                    float elo = first ? (e == outLo ? overLo : -overLo) : 0f, ehi = last ? (e == outHi ? overHi : -overHi) : 0f;
                    float wl = pl * 0.5f + (elo + ehi) * 0.5f, ws = (ehi - elo) * 0.5f;
                    float qx0 = mx + fx * ws, qz0 = mz + fz * ws;
                    float wx = qx0 + sx * e * (HALF + WALL * 0.5f), wz = qz0 + sz * e * (HALF + WALL * 0.5f);
                    d.box(wx, (BED + TOP) * 0.5f, wz, WALL * 0.5f, (TOP - BED) * 0.5f, wl, t, STONE, DrawList.STONE);
                    float qx = qx0 + sx * e * (HALF + COPING * 0.5f), qz = qz0 + sz * e * (HALF + COPING * 0.5f);
                    d.box(qx, TOP - 0.02f, qz, COPING * 0.5f, 0.06f, wl, t, CAP, DrawList.PLAIN);
                    rail(city, c, small, qx0, qz0, fx, fz, sx * e, sz * e, wl);
                }
            }
        }
        // the ladders up its walls, the slipways down to it
        for (int k = 0; k < LADDER_N; k++) {
            float lx = LADDERS[k * 4], lz = LADDERS[k * 4 + 1];
            if (lx < cx0 || lx >= cx1 || lz < cz0 || lz >= cz1) continue;
            City.ladder(c, lx, lz, LADDER_BOTTOM, TOP, LADDERS[k * 4 + 2], LADDERS[k * 4 + 3], false);
        }
        slipways(c, d, small, cx0, cz0, cx1, cz1);
        // where the town's streets come to it
        if (i == COLUMN && j >= City.SHORE && j <= City.EDGE_J) street(c, d, small, j);
        // the road out's bridge
        float rx = City.routeX(ROAD_Z);
        if (rx >= cx0 && rx < cx1 && ROAD_Z >= cz0 && ROAD_Z < cz1) highBridge(c, d, small);
    }

    /** How far past joint k (between pieces k-1 and k of the line) a side runs on, or stops short: half the width times the tangent of half the turn. */
    private static float joint(int k) {
        float ix = PX[k] - PX[k - 1], iz = PZ[k] - PZ[k - 1], ox = PX[k + 1] - PX[k], oz = PZ[k + 1] - PZ[k];
        float c = (ix * ox + iz * oz) / (float) Math.sqrt((ix * ix + iz * iz) * (ox * ox + oz * oz));
        float turn = (float) Math.acos(Math.max(-1f, Math.min(1f, c)));
        return (HALF + COPING) * (float) Math.tan(turn * 0.5f);
    }

    /** The railing along one side of a stretch, its posts and rail; kept as walls in short lengths. */
    private static void rail(City city, City.Cell c, DrawList small, float px, float pz, float fx, float fz, float ox, float oz, float hl) {
        float off = HALF + COPING - RAIL_IN;
        float[] t = along(fx, 0f, fz);
        for (float s = -hl; s < hl - 0.01f; s += 1f) {
            float a = s, b = Math.min(hl, s + 1f), m = (a + b) * 0.5f;
            float x = px + fx * m + ox * off, z = pz + fz * m + oz * off;
            // none on a bridge for cars, nor where the beach is lower than the quay (the mouths' piers keep
            // theirs); open over a ladder and along a slipway's landing
            if (deck(x, z) || nearLadder(x, z, (float) Math.hypot(COPING - RAIL_IN, LADDER_GAP)) || slipGap(x, z, 0.2f) || Trail.gap(x, z)) continue;
            float hb = (b - a) * 0.5f;
            small.box(x, TOP + RAIL_HIGH - 0.04f, z, 0.04f, 0.04f, hb, t, IRON, DrawList.PAINT);
            small.box(x, TOP + RAIL_HIGH * 0.5f, z, 0.025f, 0.025f, hb, t, IRON, DrawList.PAINT);
            if (((int) Math.floor(s + 1000f)) % 2 == 0)
                small.box(x - fx * hb, TOP + RAIL_HIGH * 0.5f, z - fz * hb, 0.04f, RAIL_HIGH * 0.5f, 0.04f, null, IRON, DrawList.PAINT);
            float ex = Math.abs(fx) * hb + 0.06f, ez = Math.abs(fz) * hb + 0.06f;
            // from its rail down to half way: the quay's walk is fenced, the water under it is not
            c.wall(x - ex, z - ez, x + ex, z + ez, TOP + RAIL_HIGH, TOP + RAIL_HIGH * 0.45f);
        }
    }

    /**
     * Where the street of row j meets the canal in the town: on all rows but one, the bridge for
     * cars (see bridge); on that one, the street stopping at the quay on either side, a red and
     * white barrier across it, and the footbridge high over the water.
     */
    private static void street(City.Cell c, DrawList d, DrawList small, int j) {
        float z = j * City.CELL;
        if (drawRow(j)) {
            bridge(c, d, small, z);
            return;
        }
        for (int e = -1; e <= 1; e += 2) {
            float bx = X_W + e * (HALF + COPING + 0.6f);
            // two posts, the boom between them in red and white
            for (int q = -1; q <= 1; q += 2)
                small.box(bx, 0.55f, z + q * (City.ROAD - 0.3f), 0.08f, 0.55f, 0.08f, null, 0xEDE2CC, DrawList.PAINT);
            for (int q = 0; q < 6; q++) {
                float zz = z - City.ROAD + 0.3f + (q + 0.5f) * (2f * City.ROAD - 0.6f) / 6f;
                small.box(bx, 0.9f, zz, 0.06f, 0.09f, (City.ROAD - 0.3f) / 6f, null, q % 2 == 0 ? 0xD8402E : 0xF2EEDF, DrawList.PAINT);
            }
            c.wall(bx - 0.15f, z - City.ROAD, bx + 0.15f, z + City.ROAD, 1f);
        }
        footbridge(c, d, small, z);
    }

    /** How high the underside of a bridge's arch is so far across the water from the canal's line. */
    static float archUnder(float off) {
        float u = Math.min(1f, Math.abs(off) / HALF), foot = City.WATER + SPRING;
        return foot + (CROWN - foot) * (float) Math.sqrt(1f - u * u);
    }

    /**
     * A bridge for cars where the street at z crosses: at the street's own level, quay to quay;
     * its road painted as the street's, a curb and a pavement either side, a stone parapet with a
     * pale cap along each, a lamp on each at the middle. Under it a stone arch from quay to quay,
     * its face and its underside drawn in strips; a yacht goes through under it with its mast down.
     */
    private static void bridge(City.Cell c, DrawList d, DrawList small, float z) {
        float inner = HALF + COPING, span = inner + 0.3f;
        int asphalt = 0x5E4844, curb = 0xC9BFAE, walk = 0xCDBFA6, face = 0xC7B79A;
        // the road, the curbs, the pavements
        d.box(X_W, -0.25f, z, span, 0.25f, City.ROAD, null, asphalt, DrawList.ROAD);
        for (int q = -1; q <= 1; q += 2) {
            float cz = z + q * (City.ROAD + 0.125f);
            d.box(X_W, (City.CURB_TOP - 0.25f) * 0.5f, cz, span, (City.CURB_TOP + 0.25f) * 0.5f, 0.125f, null, curb, DrawList.STONE);
            float w0 = City.ROAD + 0.25f, w1 = City.ROAD + BRIDGE_WALK, wz = z + q * (w0 + w1) * 0.5f;
            d.box(X_W, (City.WALK_TOP - 0.25f) * 0.5f, wz, span, (City.WALK_TOP + 0.25f) * 0.5f, (w1 - w0) * 0.5f, null, walk, DrawList.PAVING);
            // the parapet and its cap; kept as a wall from its foot over the arch up past its cap (a
            // yacht goes under it)
            float pz = z + q * (City.ROAD + BRIDGE_WALK + PARAPET_HALF), high = City.WALK_TOP + PARAPET_HIGH;
            d.box(X_W, (high + CROWN) * 0.5f, pz, span + 0.4f, (high - CROWN) * 0.5f, PARAPET_HALF, null, face, DrawList.STONE);
            d.box(X_W, high + 0.06f, pz, span + 0.5f, 0.06f, PARAPET_HALF + 0.07f, null, CAP, DrawList.PLAIN);
            c.wall(X_W - span - 0.5f, pz - PARAPET_HALF, X_W + span + 0.5f, pz + PARAPET_HALF, high + 0.12f, CROWN - 0.4f);
            // a lamp on the pavement by the parapet, at the middle
            Garden.lamp(small, X_W, City.WALK_TOP, pz - q * (PARAPET_HALF + 0.35f), 0f);
        }
        // the slab under the road, from parapet to parapet
        float out = City.ROAD + BRIDGE_WALK + 2f * PARAPET_HALF;
        d.box(X_W, (-0.25f + CROWN) * 0.5f, z, span, (-0.25f - CROWN) * 0.5f, out, null, face, DrawList.STONE);
        // the arch: in strips across the water, each its face either side down to the arch's line,
        // and its underside, the barrel, across the bridge's width
        float sw = HALF / ARCH_STRIPS;
        for (int k = 0; k < 2 * ARCH_STRIPS; k++) {
            float a = -HALF + k * sw, b = a + sw, m = (a + b) * 0.5f;
            float under = archUnder(m);
            for (int q = -1; q <= 1; q += 2) {
                float fz = z + q * (out - PARAPET_HALF);
                d.box(X_W + m, (CROWN + under) * 0.5f, fz, sw * 0.5f, (CROWN - under) * 0.5f, PARAPET_HALF, null, face, DrawList.STONE);
                // the ring of the arch, a paler stone along its line
                d.box(X_W + m, under + 0.18f, fz + q * 0.02f, sw * 0.5f + 0.02f, 0.2f, PARAPET_HALF, null, CAP, DrawList.PLAIN);
            }
            d.box(X_W + m, under + 0.1f, z, sw * 0.5f, 0.1f, out - 2f * PARAPET_HALF, null, 0xA89A82, DrawList.STONE);
        }
    }

    // ---- the high footbridges, where a street stops at the canal ----
    // the deck's top (a yacht's mast goes under), its half width; each stair's half width and its
    // middle out from the canal's line; a step's rise and tread; the landing at the stair's top,
    // how far it runs from the street's middle; the steel
    static final float FOOT_TOP = Island.YACHT_DECK + Island.MAST + 1.45f, FOOT_HALF = 1.6f, STAIR_HALF = 1.2f;
    static final float STAIR_OFF = HALF + COPING + 0.4f + STAIR_HALF, RISE = 0.3f, TREAD = 0.6f, LAND = 2.4f;
    static final int STEPS = Math.round(FOOT_TOP / RISE);
    static final int STEEL = 0x355F63, TREADS = 0x6E6A64;

    /** Whether the stairs of a footbridge stand on the quay of the canal's cell in row j, so far along from its south street. */
    static boolean stairs(int j, float t) {
        return j > City.SHORE && !drawRow(j) && t < LAND + STEPS * TREAD + 3f;
    }

    /**
     * A footbridge high over the canal where the street at z stops at it: a steel deck from quay
     * to quay, trussed sides, its railing; on each quay a stair running up along the water, from
     * the north, to a landing over the street's end. Walked on, the steps and the deck kept as
     * walls she stands on; under them people and a yacht go by.
     */
    private static void footbridge(City.Cell c, DrawList d, DrawList small, float z) {
        float top = STEPS * RISE, inner = HALF + COPING;
        float x0 = X_W - inner, x1 = X_W + inner;
        // the deck, and its walk kept, its railings
        d.box(X_W, top - 0.08f, z, inner, 0.08f, FOOT_HALF, null, TREADS, DrawList.PLAIN);
        c.wall(x0, z - FOOT_HALF, x1, z + FOOT_HALF, top, top - 0.4f);
        for (int q = -1; q <= 1; q += 2) {
            float rz = z + q * FOOT_HALF;
            // the truss along this side: a chord under the deck, the rail over it, the posts and braces between
            d.box(X_W, top - 0.5f, rz, inner, 0.12f, 0.1f, null, STEEL, DrawList.PAINT);
            d.box(X_W, top + 1.05f, rz, inner + 0.1f, 0.06f, 0.08f, null, STEEL, DrawList.PAINT);
            int bays = 10;
            float bay = 2f * inner / bays;
            for (int b = 0; b <= bays; b++) {
                float bx = x0 + b * bay;
                small.box(bx, top + 0.25f, rz, 0.06f, 0.8f, 0.06f, null, STEEL, DrawList.PAINT);
                if (b < bays) {
                    float[] t = along(bay, b % 2 == 0 ? 1.5f : -1.5f, 0f);
                    small.box(bx + bay * 0.5f, top + 0.3f, rz, 0.04f, 0.04f, (float) Math.hypot(bay, 1.5f) * 0.5f, t, STEEL, DrawList.PAINT);
                }
            }
            // the south one runs on along the landings, the north one stops at them (the stairs come in there)
            float over = q < 0 ? STAIR_OFF + STAIR_HALF - inner : 0f;
            c.wall(x0 - over, rz - 0.1f, x1 + over, rz + 0.1f, top + 1.1f, top - 0.2f);
        }
        for (int e = -1; e <= 1; e += 2) {
            float cx = X_W + e * STAIR_OFF;
            // the landing over the street's end, from the stair's outer side to the deck
            float lx0 = Math.min(cx - STAIR_HALF, X_W + e * inner), lx1 = Math.max(cx + STAIR_HALF, X_W + e * inner);
            float lz0 = z - FOOT_HALF, lz1 = z + LAND;
            d.box((lx0 + lx1) * 0.5f, top - 0.08f, (lz0 + lz1) * 0.5f, (lx1 - lx0) * 0.5f, 0.08f, (lz1 - lz0) * 0.5f, null, TREADS, DrawList.PLAIN);
            d.box((lx0 + lx1) * 0.5f, top - 0.32f, (lz0 + lz1) * 0.5f, (lx1 - lx0) * 0.5f, 0.16f, (lz1 - lz0) * 0.5f, null, STEEL, DrawList.PAINT);
            c.wall(lx0, lz0, lx1, lz1, top, top - 0.4f);
            float ox = cx + e * STAIR_HALF;
            c.wall(ox - 0.1f, lz0, ox + 0.1f, lz1, top + 1.1f, top - 0.2f);
            // the landing's north edge, between the stair's top and the deck
            float ix = cx - e * STAIR_HALF, dx0 = Math.min(ix, X_W + e * inner), dx1 = Math.max(ix, X_W + e * inner);
            c.wall(dx0 - 0.1f, lz1 - 0.1f, dx1 + 0.1f, lz1 + 0.1f, top + 1.1f, top - 0.2f);
            d.box(ox, top + 1.05f, (lz0 + lz1) * 0.5f, 0.06f, 0.06f, (lz1 - lz0) * 0.5f, null, STEEL, DrawList.PAINT);
            for (int q = 0; q < 2; q++) {
                float pz = q == 0 ? lz0 + 0.3f : lz1 - 0.3f;
                d.box(ox, top * 0.5f, pz, 0.14f, top * 0.5f, 0.14f, null, STEEL, DrawList.PAINT);
            }
            // the steps, from the top at the landing down to the north; each kept as a wall
            for (int k = 1; k <= STEPS; k++) {
                float h = k * RISE, sz = z + LAND + (STEPS - k) * TREAD;
                small.box(cx, h - 0.04f, sz + TREAD * 0.5f, STAIR_HALF, 0.04f, TREAD * 0.5f, null, TREADS, DrawList.PLAIN);
                c.wall(cx - STAIR_HALF, sz, cx + STAIR_HALF, sz + TREAD, h, h - 0.6f);
            }
            // its two stringers along the slope, the handrails over them, posts under it
            float run = STEPS * TREAD, zb = z + LAND + run, zt = z + LAND;
            float[] t = along(0f, top, zt - zb);
            float len = (float) Math.hypot(run, top);
            for (int q = -1; q <= 1; q += 2) {
                float sx = cx + q * STAIR_HALF;
                d.box(sx, top * 0.5f - 0.1f, (zb + zt) * 0.5f, 0.07f, 0.22f, len * 0.5f, t, STEEL, DrawList.PAINT);
                small.box(sx, top * 0.5f + 1f, (zb + zt) * 0.5f, 0.04f, 0.04f, len * 0.5f, t, STEEL, DrawList.PAINT);
            }
            for (int k = STEPS / 3; k <= STEPS; k += STEPS / 3) {
                float h = k * RISE, sz = z + LAND + (STEPS - k) * TREAD + TREAD * 0.5f;
                for (int q = -1; q <= 1; q += 2)
                    d.box(cx + q * (STAIR_HALF - 0.1f), h * 0.5f, sz, 0.1f, h * 0.5f, 0.1f, null, STEEL, DrawList.PAINT);
            }
        }
    }

    /** The road out's bridge over the canal: its deck, the girders under it, railings, its abutments on the banks. */
    private static void highBridge(City.Cell c, DrawList d, DrawList small) {
        float z0 = ROAD_Z - HALF - COPING - FLAT, z1 = ROAD_Z + HALF + COPING + FLAT;
        float x0 = City.routeX(z0), x1 = City.routeX(z1);
        float mx = (x0 + x1) * 0.5f, mz = (z0 + z1) * 0.5f, hl = (z1 - z0) * 0.5f + 0.2f;
        float[] t = along(x1 - x0, 0f, z1 - z0);
        float w = City.ROUTE_HALF + 0.6f;
        d.box(mx, DECK_TOP - 0.12f, mz, City.ROUTE_HALF, 0.12f, hl, t, 0x5E4844, DrawList.ASPHALT);
        d.box(mx, DECK_TOP - 0.6f, mz, w, 0.36f, hl, t, 0x8A8378, DrawList.STONE);
        // two girders under it, steel, deep in the middle
        float ax = (float) Math.cos(Math.atan2(x1 - x0, z1 - z0)), az = -(float) Math.sin(Math.atan2(x1 - x0, z1 - z0));
        for (int e = -1; e <= 1; e += 2)
            d.box(mx + ax * e * (w - 1f), DECK_TOP - 1.5f, mz + az * e * (w - 1f), 0.25f, 0.6f, hl, t, 0x4A5A60, DrawList.PAINT);
        // its railings
        for (int e = -1; e <= 1; e += 2) {
            float rx = mx + ax * e * (w - 0.1f), rz = mz + az * e * (w - 0.1f);
            small.box(rx, DECK_TOP + 0.95f, rz, 0.05f, 0.05f, hl, t, IRON, DrawList.PAINT);
            small.box(rx, DECK_TOP + 0.45f, rz, 0.1f, 0.45f, hl, t, 0x9A9286, DrawList.STONE);
            // kept as walls in short pieces, so that, the bridge lying aslant, no piece reaches over the deck
            int pieces = 16;
            for (int q = 0; q < pieces; q++) {
                float za = z0 - 0.2f + (z1 - z0 + 0.4f) * q / pieces, zb = z0 - 0.2f + (z1 - z0 + 0.4f) * (q + 1) / pieces;
                float xa = x0 + (x1 - x0) * (za - z0) / (z1 - z0) + ax * e * (w - 0.1f), xb = x0 + (x1 - x0) * (zb - z0) / (z1 - z0) + ax * e * (w - 0.1f);
                c.wall(Math.min(xa, xb) - 0.3f, za, Math.max(xa, xb) + 0.3f, zb, DECK_TOP + 0.95f, DECK_TOP - 0.6f);
            }
        }
        // the abutments: stone, from the bank up under the deck's ends
        for (int e = -1; e <= 1; e += 2) {
            float bz = ROAD_Z + e * (HALF + COPING + FLAT * 0.5f), bx = City.routeX(bz);
            d.box(bx, (TOP + DECK_TOP - 0.9f) * 0.5f, bz, w + 0.4f, (DECK_TOP - 0.9f - TOP) * 0.5f, FLAT * 0.5f + 0.4f, t, STONE, DrawList.STONE);
        }
    }
}
