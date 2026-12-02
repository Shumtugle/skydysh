package com.shumtugle.skydysh;

/**
 * The round building by the tall ones (a drum some twenty-eight metres across, eight storeys)
 * and its great lift inside. On its west face, from the street, a doorway as wide as a lorry
 * under a canopy, gold round it; in, the foyer: two storeys high, a floor of pale stone, a red
 * carpet from the door to the lift, columns round it, a desk, palms, lamps hanging; people
 * crossing it. In its middle the lift: a platform eight metres square on four steel guides, its
 * edges striped yellow and black, rails along its sides, an amber lamp turning on each guide.
 * Ridden onto, it settles a moment and climbs through the ceiling, up its shaft, out of a hatch
 * in the roof, flush with it. Left at the roof a while with nobody on it, it goes down again;
 * with her scooter left on it, it waits, and comes for her when she stands below it (or above).
 *
 * On the roof, a strip of planks from the hatch to the east edge, a kicker at its end, a gap in
 * the parapet for it; off it, the parachute (see the glide): over the street east of the
 * building, down the long street south against the moon, round the corner to home's street.
 */
final class Tower {
    private Tower() {
    }

    /** The drum's middle (x, z), its radius, its roof. */
    static final float CX = 217f, CZ = 472.5f, R = 14f, ROOF = 23.6f;
    /** The drum's block (its cell). */
    static final int I = (int) (CX / City.CELL), J = (int) (CZ / City.CELL);
    /** The foyer's ceiling; the doorway: its west face (x), half its width, its height. */
    static final float FOYER_H = 9f, DOOR_X = CX - R, DOOR_HALF = 3.6f, DOOR_H = 6.4f;
    /** The platform: its west and east ends (x), its middle (z), half its width; its deck's thickness. */
    static final float CAGE_X0 = 211f, CAGE_X1 = 219f, CAGE_Z = CZ, CAGE_HALF = 4f, FLOOR = 0.25f;
    /** How fast it climbs and comes down; how long it settles before it goes; how long empty at the top before it goes down. */
    static final float CLIMB = 3.6f, GATE_S = 0.7f, EMPTY_S = 6f;
    /** Ridden so far onto the platform from its west end, it is taken. */
    static final float TAKEN_IN = 2.2f;
    /** The strip on the roof: from the hatch to the kicker; the kicker from its foot to its lip, how high; its half width. */
    static final float RUN_X0 = CAGE_X1, KICK_X0 = 226f, KICK_X1 = 230.6f, KICK_HIGH = 1.5f, RUN_HALF = 1.6f;
    /** Off the kicker at least so fast: flown for her, whatever she came at it with. */
    static final float KICK_LEAST = 11f;
    /** The drum's wall in so many pieces round; the parapet so high. */
    static final int SIDES = 36;
    /** The desk: so far round from the east, degrees. */
    static final float DESK_AT = 112f;
    static final float PARAPET = 0.9f;

    // the platform: its deck's height; what it is doing
    static float floor = City.WALK_TOP;
    static final int DOWN = 0, SHUTTING = 1, UP_GOING = 2, AT_TOP = 3, DOWN_GOING = 4;
    static int state = DOWN;
    static float stateT, emptyT, callT;

    /** Whether cell (i, j) is the drum's. */
    static boolean in(int i, int j) {
        return i == I && j == J;
    }

    /** Whether (x, z) is on the platform. */
    static boolean inCage(float x, float z, float more) {
        return x > CAGE_X0 - more && x < CAGE_X1 + more && Math.abs(z - CAGE_Z) < CAGE_HALF + more;
    }

    /** Whether (x, z) is within the drum's wall, so far in. */
    static boolean inside(float x, float z, float in) {
        float dx = x - CX, dz = z - CZ;
        return dx * dx + dz * dz < (R - in) * (R - in);
    }

    /** Whether the platform is going (or settling to go): who is on it is held. */
    static boolean moving() {
        return state == SHUTTING || state == UP_GOING || state == DOWN_GOING;
    }

    /** What the platform and the roof's kicker lay as ground at (x, z) for feet so high (g: the ground otherwise). */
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
     * A step of the lift: whoever is about (at x, y, z; none if not someone), and whether her
     * scooter stands on the platform without her. Taken at the foot, it settles and climbs; at
     * the roof it waits while anyone is on it, while the scooter is, and a while more empty; then
     * down. Called: at the top, her standing below in the shaft's foot; at the foot, her at the
     * hatch on the roof.
     */
    static int step(float dt, boolean someone, float x, float y, float z, boolean scooterOn) {
        stateT += dt;
        boolean on = someone && inCage(x, z, -0.4f) && Math.abs(y - floor) < 1.2f;
        boolean below = someone && inCage(x, z, 0.5f) && y < FOYER_H - 1f;
        boolean above = someone && inCage(x, z, 2.5f) && y > ROOF - 1f;
        switch (state) {
            case DOWN:
                callT = above ? callT + dt : 0f;
                if (on && x > CAGE_X0 + TAKEN_IN || callT > 0.8f) {
                    state = SHUTTING;
                    stateT = 0f;
                    callT = 0f;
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
                    callT = 0f;
                    return AT_TOP;
                }
                break;
            case AT_TOP:
                emptyT = on || scooterOn ? 0f : emptyT + dt;
                callT = below ? callT + dt : 0f;
                if (emptyT > EMPTY_S || callT > 0.8f) {
                    state = DOWN_GOING;
                    stateT = 0f;
                    callT = 0f;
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

    // ---- built: the drum with its doorway, the foyer, the shaft, the roof ----

    /** A frame for a piece of the wall at angle a round the middle: its x along the wall, its z inward. */
    private static float[] round(float a) {
        float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
        return new float[] {-sa, 0f, -ca, 0f, 1f, 0f, ca, 0f, -sa};
    }

    /** The angle of the wall's piece k (0 the west, the doorway's middle). */
    private static float side(int k) {
        return (float) Math.PI + k * 2f * (float) Math.PI / SIDES;
    }

    /** Whether the wall's piece k is over the doorway; whether it is where the parapet opens for the kicker. */
    private static boolean doorPiece(int k) {
        return k == 0 || k == 1 || k == SIDES - 1;
    }

    private static boolean gapPiece(int k) {
        return Math.abs(k - SIDES / 2) <= 1;
    }

    /**
     * The drum built into its block's cell: its shell (facade outside, stone inside the foyer),
     * the doorway, the ceiling and the roof over the foyer with the shaft's square open through
     * them, the parapet; walls for what stands in the way; inside, the foyer's floor, carpet,
     * columns, desk, palms, lamps, the guides and the shaft's lining.
     */
    static void hall(City.Cell c, int wall, float facade) {
        DrawList d = c.boxes, small = c.detail;
        float piece = 2f * (float) Math.PI * R / SIDES * 0.5f + 0.06f;
        int stone = 0xE6D9C3, cornice = 0xD8C6A2, gold = 0xC9A24A, roof = Street.scale(wall, 0.78f);
        for (int k = 0; k < SIDES; k++) {
            float a = side(k), ca = (float) Math.cos(a), sa = (float) Math.sin(a);
            float[] fr = round(a);
            boolean door = doorPiece(k);
            float lo = door ? DOOR_H : 0f;
            // the shell: its facade outside; over the doorway, a bay of dressed stone, a tall window in it
            if (!door) d.box(CX + ca * (R - 0.2f), ROOF * 0.5f, CZ + sa * (R - 0.2f), piece, ROOF * 0.5f, 0.2f, fr, wall, facade);
            else {
                d.box(CX + ca * (R - 0.2f), (lo + ROOF) * 0.5f, CZ + sa * (R - 0.2f), piece, (ROOF - lo) * 0.5f, 0.2f, fr, Street.scale(wall, 0.93f), DrawList.STONE);
                float wy0 = DOOR_H + 2.6f, wy1 = ROOF - 2.4f;
                d.box(CX + ca * (R + 0.02f), (wy0 + wy1) * 0.5f, CZ + sa * (R + 0.02f), piece - 0.35f, (wy1 - wy0) * 0.5f, 0.03f, fr, 0x2A3640, DrawList.GLASS);
                for (float y = wy0; y <= wy1 + 0.01f; y += (wy1 - wy0) / 4f)
                    d.box(CX + ca * (R + 0.05f), y, CZ + sa * (R + 0.05f), piece - 0.3f, 0.06f, 0.04f, fr, gold, DrawList.GOLD);
            }
            // the parapet, open where the kicker goes off
            if (!gapPiece(k)) d.box(CX + ca * (R - 0.15f), ROOF + PARAPET * 0.5f, CZ + sa * (R - 0.15f), piece, PARAPET * 0.5f, 0.15f, fr, Street.scale(wall, 0.9f), DrawList.PLAIN);
            // inside, stone up to the foyer's ceiling, a cornice under it
            small.box(CX + ca * (R - 0.55f), (lo + FOYER_H) * 0.5f, CZ + sa * (R - 0.55f), piece, (FOYER_H - lo) * 0.5f, 0.15f, fr, stone, DrawList.STONE);
            small.box(CX + ca * (R - 1.1f), FOYER_H - 0.35f, CZ + sa * (R - 1.1f), piece, 0.35f, 0.45f, fr, cornice, DrawList.PLAIN);
        }
        // the walls in the way: round the drum in short pieces, over the doorway only above it
        for (int q = 0; q < 120; q++) {
            float a = q * 2f * (float) Math.PI / 120f, wx = CX + (float) Math.cos(a) * (R - 0.35f), wz = CZ + (float) Math.sin(a) * (R - 0.35f);
            boolean overDoor = wx < CX && Math.abs(wz - CZ) < DOOR_HALF;
            boolean gap = wx > CX && Math.abs(wz - CZ) < DOOR_HALF;
            float top = gap ? ROOF : ROOF + PARAPET;
            c.wall(wx - 0.42f, wz - 0.42f, wx + 0.42f, wz + 0.42f, top, overDoor ? DOOR_H : 0f);
        }
        // the ceiling over the foyer and the roof over it, in strips, the shaft's square left open
        for (float x0 = CX - R; x0 < CX + R - 0.01f; x0 += 1f) {
            float x1 = x0 + 1f, far = Math.max(Math.abs(x0 - CX), Math.abs(x1 - CX)), mid = Math.abs(x0 + 0.5f - CX);
            float lookIn = (float) Math.sqrt(Math.max(0f, (R - 0.6f) * (R - 0.6f) - far * far));
            float reach = (float) Math.sqrt(Math.max(0f, R * R - mid * mid));
            boolean shaft = x1 > CAGE_X0 + 0.01f && x0 < CAGE_X1 - 0.01f;
            for (int part = 0; part < (shaft ? 2 : 1); part++) {
                float za, zb, wa, wb;
                if (!shaft) {
                    za = CZ - lookIn;
                    zb = CZ + lookIn;
                    wa = CZ - reach;
                    wb = CZ + reach;
                } else if (part == 0) {
                    za = CZ - lookIn;
                    zb = CZ - CAGE_HALF;
                    wa = CZ - reach;
                    wb = CZ - CAGE_HALF;
                } else {
                    za = CZ + CAGE_HALF;
                    zb = CZ + lookIn;
                    wa = CZ + CAGE_HALF;
                    wb = CZ + reach;
                }
                if (zb - za > 0.05f) {
                    float xm = (x0 + x1) * 0.5f, zm = (za + zb) * 0.5f;
                    small.box(xm, FOYER_H + 0.1f, zm, 0.5f, 0.1f, (zb - za) * 0.5f, 0xEFE7D8, DrawList.PLAIN);
                    d.box(xm, ROOF - 0.1f, zm, 0.5f, 0.1f, (zb - za) * 0.5f, roof, DrawList.PLAIN);
                }
                if (wb - wa > 0.05f) c.wall(x0, wa, x1, wb, ROOF, FOYER_H);
            }
        }
        // the shaft's lining from the foyer's ceiling to the roof, lamps up it
        float sx = (CAGE_X0 + CAGE_X1) * 0.5f, sh = (ROOF - FOYER_H) * 0.5f, sy = FOYER_H + sh;
        int concrete = 0x8C8984;
        for (int b = -1; b <= 1; b += 2) {
            small.box(sx, sy, CZ + b * (CAGE_HALF + 0.1f), CAGE_HALF + 0.2f, sh, 0.1f, concrete, DrawList.PLAIN);
            small.box(b < 0 ? CAGE_X0 - 0.1f : CAGE_X1 + 0.1f, sy, CZ, 0.1f, sh, CAGE_HALF + 0.2f, concrete, DrawList.PLAIN);
            for (float y = FOYER_H + 2f; y < ROOF - 1f; y += 3.5f) {
                small.box(sx, y, CZ + b * (CAGE_HALF - 0.02f), 1.2f, 0.06f, 0.03f, 0xFFE9B8, DrawList.GLOW);
                small.box(b < 0 ? CAGE_X0 + 0.02f : CAGE_X1 - 0.02f, y, CZ, 0.03f, 0.06f, 1.2f, 0xFFE9B8, DrawList.GLOW);
            }
        }
        // the hatch's rim on the roof, striped
        hatchRim(small, ROOF + 0.03f);
        // the roof's strip of planks to the kicker; the kicker on its frame
        int plank = 0xA67C52, steel = 0x3A4248, yellow = 0xF2C230;
        float run = (KICK_X0 - RUN_X0) * 0.5f;
        small.box(RUN_X0 + run, ROOF + 0.03f, CZ, run, 0.03f, RUN_HALF, plank, DrawList.WOOD);
        for (int b = -1; b <= 1; b += 2)
            for (float u = RUN_X0 + 1f; u < KICK_X0; u += 3f)
                small.box(u, ROOF + 0.06f, CZ + b * (RUN_HALF + 0.05f), 0.3f, 0.03f, 0.04f, yellow, DrawList.PAINT);
        float len = KICK_X1 - KICK_X0, ka = (float) Math.atan(KICK_HIGH / len), kc = (float) Math.cos(ka), ks = (float) Math.sin(ka);
        float[] kf = {kc, -ks, 0f, ks, kc, 0f, 0f, 0f, 1f};
        small.box((KICK_X0 + KICK_X1) * 0.5f + ks * 0.06f, ROOF + KICK_HIGH * 0.5f - kc * 0.06f, CZ, len * 0.5f / kc, 0.06f, RUN_HALF, kf, plank, DrawList.WOOD);
        for (int b = -1; b <= 1; b += 2) small.box(KICK_X1 - 0.2f, ROOF + KICK_HIGH * 0.5f, CZ + b * (RUN_HALF - 0.2f), 0.06f, KICK_HIGH * 0.5f, 0.06f, steel, DrawList.PAINT);
        doorway(c, d, small, gold);
        foyer(c, small, gold);
    }

    /** A rim of yellow and black round the shaft's square at y. */
    private static void hatchRim(DrawList d, float y) {
        int yellow = 0xF2C230, black = 0x1E1E1E;
        for (int k = 0; k < 10; k++) {
            float u = CAGE_X0 + (k + 0.5f) * (CAGE_X1 - CAGE_X0) / 10f, w = (CAGE_X1 - CAGE_X0) / 20f;
            for (int b = -1; b <= 1; b += 2) d.box(u, y, CZ + b * (CAGE_HALF + 0.15f), w, 0.03f, 0.15f, (k & 1) == 0 ? yellow : black, DrawList.PAINT);
            float v = CZ - CAGE_HALF + (k + 0.5f) * CAGE_HALF * 2f / 10f;
            d.box(CAGE_X0 - 0.15f, y, v, 0.15f, 0.03f, CAGE_HALF / 10f, (k & 1) == 0 ? black : yellow, DrawList.PAINT);
        }
    }

    /** The doorway on the west: a frame of gold, a canopy over it with lights under its edge, a step of stone. */
    private static void doorway(City.Cell c, DrawList d, DrawList small, int gold) {
        float fx = CX - (float) Math.sqrt(R * R - DOOR_HALF * DOOR_HALF);
        for (int b = -1; b <= 1; b += 2) d.box(fx - 0.1f, DOOR_H * 0.5f, CZ + b * (DOOR_HALF + 0.15f), 0.3f, DOOR_H * 0.5f, 0.18f, gold, DrawList.GOLD);
        d.box(fx - 0.1f, DOOR_H + 0.2f, CZ, 0.3f, 0.22f, DOOR_HALF + 0.33f, gold, DrawList.GOLD);
        // the canopy out over the walk, dark, a line of light under its edge
        float out = 3.2f;
        d.box(fx - out * 0.5f, DOOR_H + 0.75f, CZ, out * 0.5f, 0.12f, DOOR_HALF + 0.9f, 0x2A2C34, DrawList.PAINT);
        small.box(fx - out + 0.05f, DOOR_H + 0.6f, CZ, 0.05f, 0.04f, DOOR_HALF + 0.8f, 0xFFE2A8, DrawList.GLOW);
        for (int b = -1; b <= 1; b += 2) small.box(fx - out * 0.5f, DOOR_H + 0.6f, CZ + b * (DOOR_HALF + 0.85f), out * 0.5f, 0.04f, 0.05f, 0xFFE2A8, DrawList.GLOW);
        // the threshold, flush with the walk
        small.box(fx, City.WALK_TOP + 0.005f, CZ, 0.6f, 0.012f, DOOR_HALF, 0xB9AE9A, DrawList.STONE);
    }

    /** The foyer: floor and carpet, columns, the desk, palms, lamps hanging, the platform's guides. */
    private static void foyer(City.Cell c, DrawList d, int gold) {
        float fy = City.WALK_TOP + 0.01f;
        // the floor of pale stone in strips, inside the wall
        for (float x0 = CX - R + 0.5f; x0 < CX + R - 0.5f; x0 += 1f) {
            float far = Math.max(Math.abs(x0 - CX), Math.abs(x0 + 1f - CX)), h = (float) Math.sqrt(Math.max(0f, (R - 0.7f) * (R - 0.7f) - far * far));
            if (h > 0.05f) d.box(x0 + 0.5f, fy - 0.02f, CZ, 0.5f, 0.02f, h, 0xDCD3C4, DrawList.STONE);
        }
        // the red carpet from the door to the platform, a gold edge to it
        float c0 = DOOR_X + 0.3f, c1 = CAGE_X0 - 0.2f;
        d.box((c0 + c1) * 0.5f, fy + 0.012f, CZ, (c1 - c0) * 0.5f, 0.012f, 2.2f, 0x8E1F26, DrawList.PLAIN);
        for (int b = -1; b <= 1; b += 2) d.box((c0 + c1) * 0.5f, fy + 0.014f, CZ + b * 2.25f, (c1 - c0) * 0.5f, 0.012f, 0.06f, gold, DrawList.GOLD);
        // columns round it, clear of the door's way and the platform
        float[] at = {0f, 45f, 90f, 135f, 225f, 270f, 315f};
        for (float deg : at) {
            float a = (float) Math.toRadians(deg), px = CX + (float) Math.cos(a) * 10f, pz = CZ + (float) Math.sin(a) * 10f;
            d.box(px, FOYER_H * 0.5f, pz, 0.5f, FOYER_H * 0.5f, 0.5f, 0xEDE4D3, DrawList.STONE);
            d.box(px, 0.25f, pz, 0.68f, 0.25f, 0.68f, gold, DrawList.GOLD);
            d.box(px, FOYER_H - 0.3f, pz, 0.68f, 0.3f, 0.68f, gold, DrawList.GOLD);
            c.wall(px - 0.55f, pz - 0.55f, px + 0.55f, pz + 0.55f, FOYER_H);
        }
        // the desk against the wall on the north side, between two columns, curved, a lamp on it
        for (int q = -2; q <= 2; q++) {
            float a = (float) Math.toRadians(DESK_AT + q * 6.5f), r = 12.3f, px = CX + (float) Math.cos(a) * r, pz = CZ + (float) Math.sin(a) * r;
            d.box(px, 0.55f, pz, 0.92f, 0.55f, 0.35f, round(a), 0x5A3A26, DrawList.WOOD);
            d.box(px, 1.12f, pz, 0.95f, 0.04f, 0.42f, round(a), 0xE9E1D2, DrawList.STONE);
            c.wall(px - 0.6f, pz - 0.6f, px + 0.6f, pz + 0.6f, 1.2f);
        }
        float la = (float) Math.toRadians(DESK_AT + 4f);
        d.box(CX + (float) Math.cos(la) * 12.3f, 1.35f, CZ + (float) Math.sin(la) * 12.3f, 0.12f, 0.2f, 0.12f, 0xFFD890, DrawList.GLOW);
        // palms in tubs by the wall
        float[] palms = {150f, 210f, 60f, 300f};
        for (float deg : palms) {
            float a = (float) Math.toRadians(deg), px = CX + (float) Math.cos(a) * 12.2f, pz = CZ + (float) Math.sin(a) * 12.2f;
            d.box(px, 0.4f, pz, 0.45f, 0.4f, 0.45f, 0x3C3A38, DrawList.PLAIN);
            d.box(px, 1.5f, pz, 0.08f, 0.8f, 0.08f, 0x6A5034, DrawList.TRUNK);
            d.box(px, 2.5f, pz, 0.9f, 0.45f, 0.9f, 0x3E7A3A, DrawList.LEAVES);
            c.wall(px - 0.5f, pz - 0.5f, px + 0.5f, pz + 0.5f, 0.8f);
        }
        // lamps hung from the ceiling on rods: rings of light
        float[][] lamps = {{CX + 7f, CZ - 6f}, {CX + 7f, CZ + 6f}, {CX - 7.5f, CZ - 6.5f}, {CX - 7.5f, CZ + 6.5f}};
        for (float[] l : lamps) {
            d.box(l[0], FOYER_H - 1f, l[1], 0.02f, 1f, 0.02f, gold, DrawList.GOLD);
            for (int q = 0; q < 6; q++) {
                float a = q * (float) Math.PI / 3f;
                d.box(l[0] + (float) Math.cos(a) * 0.7f, FOYER_H - 2.1f, l[1] + (float) Math.sin(a) * 0.7f, 0.12f, 0.16f, 0.12f, 0xFFE6B0, DrawList.GLOW);
            }
            d.box(l[0], FOYER_H - 2.25f, l[1], 0.8f, 0.03f, 0.8f, gold, DrawList.GOLD);
        }
        // the platform's four guides up to the ceiling, striped near the floor; the ceiling's frame round the shaft
        for (int a = 0; a < 2; a++)
            for (int b = -1; b <= 1; b += 2) {
                float px = a == 0 ? CAGE_X0 - 0.3f : CAGE_X1 + 0.3f, pz = CZ + b * (CAGE_HALF + 0.3f);
                d.box(px, FOYER_H * 0.5f, pz, 0.18f, FOYER_H * 0.5f, 0.18f, 0x3A4248, DrawList.PAINT);
                for (int s = 0; s < 4; s++) d.box(px, 0.3f + s * 0.4f, pz, 0.2f, 0.1f, 0.2f, (s & 1) == 0 ? 0xF2C230 : 0x1E1E1E, DrawList.PAINT);
                c.wall(px - 0.25f, pz - 0.25f, px + 0.25f, pz + 0.25f, FOYER_H);
            }
        hatchRim(d, FOYER_H - 0.02f);
    }

    // ---- drawn as it is now: the platform and its lamps ----

    /** The platform where it is now, its rails, its lamps turning. */
    static void draw(DrawList d, float time, float x, float z) {
        float dx = x - CX, dz = z - CZ;
        if (dx * dx + dz * dz > 500f * 500f) return;
        int steel = 0x3A4248, yellow = 0xF2C230, black = 0x1E1E1E;
        float f = floor, cx = (CAGE_X0 + CAGE_X1) * 0.5f, hx = (CAGE_X1 - CAGE_X0) * 0.5f;
        d.box(cx, f - FLOOR * 0.5f, CAGE_Z, hx, FLOOR * 0.5f, CAGE_HALF, null, 0x6A6E70, DrawList.PAINT);
        for (int k = 0; k < 12; k++) {
            float u = CAGE_X0 + (k + 0.5f) * (CAGE_X1 - CAGE_X0) / 12f;
            for (int b = -1; b <= 1; b += 2)
                d.box(u, f + 0.01f, CAGE_Z + b * (CAGE_HALF - 0.1f), hx / 12f, 0.012f, 0.1f, null, (k & 1) == 0 ? yellow : black, DrawList.PAINT);
        }
        // rails along its north and south sides
        for (int b = -1; b <= 1; b += 2) {
            d.box(cx, f + 1.05f, CAGE_Z + b * (CAGE_HALF - 0.05f), hx, 0.04f, 0.04f, null, yellow, DrawList.PAINT);
            for (int k = 0; k <= 4; k++)
                d.box(CAGE_X0 + 0.1f + k * (CAGE_X1 - CAGE_X0 - 0.2f) / 4f, f + 0.52f, CAGE_Z + b * (CAGE_HALF - 0.05f), 0.04f, 0.52f, 0.04f, null, steel, DrawList.PAINT);
        }
        // an amber lamp on each corner of the deck, turning while it goes
        boolean going = moving();
        float beam = going ? 0.6f + 0.4f * (float) Math.sin(time * 7f) : 0.25f;
        for (int a = 0; a < 2; a++)
            for (int b = -1; b <= 1; b += 2)
                d.box(a == 0 ? CAGE_X0 + 0.15f : CAGE_X1 - 0.15f, f + 1.25f, CAGE_Z + b * (CAGE_HALF - 0.05f), 0.12f, 0.12f, 0.12f, null,
                        Street.mix(0x6A3A12, 0xFFB24A, beam), DrawList.GLOW);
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
