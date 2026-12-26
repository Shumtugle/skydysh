package com.shumtugle.skydysh;

import java.util.Random;

/**
 * Places indoors, made from a seed as the town is: the same house always has the same hall.
 * One plan so far, a house's hall (see Indoors): its shell, the lift and its cabin, and what
 * stands along the walls, chosen and laid out by the seed. Other plans for other missions go
 * here beside it, made of the same parts.
 */
final class Rooms {
    private Rooms() {
    }

    // what a hall may be made of: the tiles' light tone, the walls, the panelling below the rail
    private static final int[] TILE = {0xEDE3CF, 0xE6D3B3, 0xDCD6C6, 0xD4DDD2, 0xEAD8C8};
    private static final int[] WALL = {0xE9DCC4, 0xD9E1D3, 0xEBD3BC, 0xF0E7D2, 0xD3DAE0, 0xE8CFC0};
    private static final int[] LOW = {0x6A4A33, 0x6F7E66, 0x8A5A44, 0x56656E, 0x7A3E34};
    // what may stand along a wall
    private static final int MAILBOXES = 0, BENCH = 1, PLANT = 2, RADIATOR = 3, PICTURE = 4, BOARD = 5;

    /**
     * The hall of a house (as City keeps it: middle x, z; half sizes x, z; roof top; the way its
     * front faces, x, z; whether it has a lift), from the front door through to the yard (or,
     * when the back looks on no yard, shut at the back), with its lift in one side wall; or, in a
     * house with only a way in, no lift, the side wall whole.
     */
    /** The secretariat's counter in the town hall: its top over the floor. */
    static final float DESK_TOP = 1.05f;
    // the town hall's hall: half its width, its depth, its height; the gallery round it, its floor
    static final float TH_HALF = 8f, TH_DEEP = 24f, TH_HIGH = 11f, GALLERY = 5.2f;
    // the secretariat, a room of its own at the front on the left: its wall's place across, its
    // front and back, the doorway in its wall (from, to, in), where the clerk who gives out the
    // folders stands
    static final float SEC_U = 4.2f, SEC_FRONT = 2f, SEC_BACK = 10.5f, DOOR_V0 = 5.4f, DOOR_V1 = 7.6f, CLERK_U = 6.0f, CLERK_V = 6.5f;
    /** The secretariat's little table before the one who gives out the folders (across: its middle, half; along, half; its top). */
    static final float TABLE_U = 5.2f, TABLE_HU = 0.3f, TABLE_HV = 0.5f, TABLE_TOP = 0.78f;
    // the stairs: the foot of the middle flight, its top and the landing's back; the side
    // flights' inner and outer edges; the galleries' inner edge across, and where they begin
    // how thick the galleries' floors are; under them, the way along the hall's side
    static final float SLAB = 0.4f;
    // how much higher than her feet a step may be and still be stepped onto (two of the grand stair's)
    static final float STAIR_STEP_UP = 0.5f;
    static final float STAIR_V0 = 13.5f, STAIR_V1 = 18f, LANDING_V = 21f, MID_HALF = 1.8f, SIDE_IN = 3.4f, SIDE_OUT = 5.4f, GALLERY_V0 = 11.5f;
    /** Across, the middle of the gallery's side away from the lift (where the time machine sets her down). */
    static final float TH_GALLERY_U = (SIDE_OUT + TH_HALF) * 0.5f;

    /**
     * The town hall's hall, behind its middle door: two storeys high, its walls cream over a
     * marble skirting, a floor of marble laid on the diagonal, a red carpet from the door to the
     * stairs. Columns of pale marble with gilt heads along the way in; two chandeliers of crystal.
     * At the far end the grand stair: one wide flight up the middle to a landing, and from it two
     * flights turning back up either side to the gallery that runs round the hall at the upper
     * floor, its balustrade gilt; over the stair a skylight of coloured glass. The upper floor has
     * no open edge: balustrades wherever it looks down, a wall between the stair and the way along
     * the hall's side under each gallery, which is walked along. The lift on the
     * right; on the left at the front the secretariat, a room of its own behind a doorway in a
     * gilt frame, a counter along its far wall and shelves of folders.
     */
    static Indoors townHall(float[] house) {
        float cx = house[0], cz = house[1], hx = house[2], hz = house[3], nx = house[5], nz = house[6];
        float halfN = Math.abs(nx) * hx + Math.abs(nz) * hz;
        float half = TH_HALF, deep = TH_DEEP;
        // the lift on her right as she comes in, the secretariat on her left
        int side = -1;
        float l = -side;
        Indoors in = new Indoors(cx + nx * halfN, cz + nz * halfN, nx, nz, half, deep, side, 8.5f, 5);
        in.backDoor = false;
        in.hasLift = true;
        in.townHall = true;
        // its stair's steps are shallow and short: two of them under her at once are walked up, not run into
        in.stepUp = STAIR_STEP_UP;
        in.high = TH_HIGH;
        in.frameColor = 0xC9A15A;
        in.frameMat = DrawList.GOLD;
        in.cabColor = 0x7A5236;
        int cream = 0xEFE3CC, marble = 0xE9E2D6, rose = 0xB8988A, gold = 0xC9A15A, wood = 0x4A3226, red = 0x9A2A2E;
        shell(in, 0xE6DCCB, true, cream, rose, DrawList.STONE);
        cabin(in);
        DrawList d = in.still();
        float f = Indoors.FLOOR, h = in.high, tall = f + h + 1f, g = f + GALLERY;
        // the floor of pale marble, a band of rose round it and a star of it in the middle of the way in
        in.box(d, 0f, f + 0.003f, deep * 0.5f, half, 0.003f, deep * 0.5f, 0xEAE2D4, DrawList.STONE);
        for (int e = -1; e <= 1; e += 2) {
            in.box(d, e * (half - 0.7f), f + 0.005f, deep * 0.5f, 0.18f, 0.003f, deep * 0.5f - 0.7f, rose, DrawList.STONE);
            in.box(d, 0f, f + 0.005f, e < 0 ? 0.7f : deep - 0.7f, half - 0.7f, 0.003f, 0.18f, rose, DrawList.STONE);
        }
        for (float v = 2.5f; v < STAIR_V0 - 1f; v += 3.5f)
            for (int e = -1; e <= 1; e += 2) {
                float[] turn = {0.7071f, 0f, 0.7071f, 0f, 1f, 0f, -0.7071f, 0f, 0.7071f};
                // a rose diamond on either side of the carpet
                float u = e * 1.9f;
                d.box(in.wx(u, v), f + 0.005f, in.wz(u, v), 0.35f, 0.003f, 0.35f, turn, rose, DrawList.STONE);
            }
        // the carpet from the door to the stairs
        in.box(d, 0f, f + 0.006f, STAIR_V0 * 0.5f, 1.2f, 0.006f, STAIR_V0 * 0.5f - 0.3f, red, DrawList.GRAIN);
        in.box(d, 0f, f + 0.008f, STAIR_V0 * 0.5f, 1.25f, 0.004f, STAIR_V0 * 0.5f - 0.25f, gold, DrawList.GRAIN);
        in.box(d, 0f, f + 0.01f, STAIR_V0 * 0.5f, 1.1f, 0.006f, STAIR_V0 * 0.5f - 0.35f, red, DrawList.GRAIN);
        // pilasters along the walls, gilt, up to the cornice
        for (float v = 2f; v < deep - 1f; v += 3.5f)
            for (int e = -1; e <= 1; e += 2) {
                if (e == side && Math.abs(v - in.liftV) < 1.8f) continue;
                in.box(d, e * (half - 0.07f), f + h * 0.5f, v, 0.08f, h * 0.5f, 0.28f, 0xE2D6BE, DrawList.STONE);
                in.box(d, e * (half - 0.12f), f + h - 0.4f, v, 0.12f, 0.2f, 0.36f, gold, DrawList.GOLD);
            }
        for (int e = -1; e <= 1; e += 2)
            in.box(d, e * (half - 0.1f), f + h - 0.15f, deep * 0.5f, 0.15f, 0.15f, deep * 0.5f, gold, DrawList.GOLD);
        // the columns along the way in: marble shafts, gilt heads and feet; none across from the
        // secretariat's door
        for (float v = 3.5f; v < 11f; v += 3.5f)
            for (int e = -1; e <= 1; e += 2) {
                if (v > DOOR_V0 - 1f && v < DOOR_V1 + 1f) continue;
                float u = e * 3f;
                column(in, d, u, v, f, g - 0.3f, marble, gold);
                in.solid(u - 0.4f, v - 0.4f, u + 0.4f, v + 0.4f, tall);
            }
        // the grand stair: the middle flight
        int steps = 12;
        float rise = (GALLERY * 0.5f) / steps, run = (STAIR_V1 - STAIR_V0) / steps;
        for (int k = 0; k < steps; k++) {
            float top = f + rise * (k + 1), v = STAIR_V0 + run * (k + 0.5f);
            in.box(d, 0f, (f + top) * 0.5f, v, MID_HALF, (top - f) * 0.5f, run * 0.5f + 0.01f, marble, DrawList.STONE);
            in.box(d, 0f, top + 0.006f, v, MID_HALF - 0.35f, 0.006f, run * 0.5f, red, DrawList.GRAIN);
        }
        // the landing, the full width of the stair, against the back of it
        float land = f + GALLERY * 0.5f;
        in.box(d, 0f, (f + land) * 0.5f, (STAIR_V1 + LANDING_V) * 0.5f, SIDE_OUT, (land - f) * 0.5f, (LANDING_V - STAIR_V1) * 0.5f, marble, DrawList.STONE);
        in.box(d, 0f, land + 0.006f, (STAIR_V1 + LANDING_V) * 0.5f, SIDE_OUT - 0.4f, 0.006f, (LANDING_V - STAIR_V1) * 0.5f - 0.3f, red, DrawList.GRAIN);
        // the two side flights, back toward the door up to the gallery
        for (int e = -1; e <= 1; e += 2) {
            float u = e * (SIDE_IN + SIDE_OUT) * 0.5f, hu = (SIDE_OUT - SIDE_IN) * 0.5f;
            for (int k = 0; k < steps; k++) {
                float top = land + rise * (k + 1), v = STAIR_V1 - run * (k + 0.5f);
                in.box(d, u, (f + top) * 0.5f, v, hu, (top - f) * 0.5f, run * 0.5f + 0.01f, marble, DrawList.STONE);
                in.box(d, u, top + 0.006f, v, hu - 0.3f, 0.006f, run * 0.5f, red, DrawList.GRAIN);
            }
            // the balustrade up the inner edge of the side flight, and along the middle flight
            rail(in, d, e * SIDE_IN, STAIR_V1, land, STAIR_V0, g, gold, marble);
            rail(in, d, e * MID_HALF, STAIR_V0, f, STAIR_V1, land, gold, marble);
            // a lamp on a post at the foot of the middle flight
            float pu = e * (MID_HALF + 0.15f);
            in.box(d, pu, f + 0.6f, STAIR_V0 + 0.15f, 0.18f, 0.6f, 0.18f, marble, DrawList.STONE);
            in.box(d, pu, f + 1.5f, STAIR_V0 + 0.15f, 0.04f, 0.3f, 0.04f, gold, DrawList.GOLD);
            in.box(d, pu, f + 1.9f, STAIR_V0 + 0.15f, 0.2f, 0.2f, 0.2f, 0xFFE9BE, DrawList.GLOW);
        }
        // the stair to be climbed: its steps, its landing, the side flights' steps; the galleries' floors
        for (int k = 0; k < steps; k++)
            in.solid(-MID_HALF, STAIR_V0 + run * k, MID_HALF, STAIR_V0 + run * (k + 1), f + rise * (k + 1));
        in.solid(-SIDE_OUT, STAIR_V1, SIDE_OUT, LANDING_V, land);
        for (int e = -1; e <= 1; e += 2)
            for (int k = 0; k < steps; k++)
                in.solid(Math.min(e * SIDE_IN, e * SIDE_OUT), STAIR_V1 - run * (k + 1), Math.max(e * SIDE_IN, e * SIDE_OUT), STAIR_V1 - run * k, land + rise * (k + 1));
        // the upper floor: at the back, over the landing, solid down to the floor; at either side
        // a gallery held up over the hall, room to walk under it; the head of each side flight
        // joining it. Balustrades wherever it looks down: along its front, the head's inner side,
        // over the landing; between the stair and the way under the gallery, a wall up to one
        float under = g - SLAB;
        in.solid(-SIDE_OUT, LANDING_V, SIDE_OUT, deep, g);
        in.solid(-SIDE_OUT, LANDING_V, SIDE_OUT, LANDING_V + 0.25f, g + 1f);
        for (int e = -1; e <= 1; e += 2) {
            in.slab(Math.min(e * SIDE_OUT, e * half), GALLERY_V0, Math.max(e * SIDE_OUT, e * half), deep, under, g);
            in.slab(Math.min(e * SIDE_IN, e * SIDE_OUT), GALLERY_V0, Math.max(e * SIDE_IN, e * SIDE_OUT), STAIR_V0, under, g);
            in.slab(Math.min(e * SIDE_IN, e * half), GALLERY_V0, Math.max(e * SIDE_IN, e * half), GALLERY_V0 + 0.25f, under, g + 1f);
            in.slab(Math.min(e * (SIDE_IN - 0.05f), e * (SIDE_IN + 0.2f)), GALLERY_V0, Math.max(e * (SIDE_IN - 0.05f), e * (SIDE_IN + 0.2f)), STAIR_V0, under, g + 1f);
            in.solid(Math.min(e * (SIDE_OUT - 0.05f), e * (SIDE_OUT + 0.12f)), STAIR_V0, Math.max(e * (SIDE_OUT - 0.05f), e * (SIDE_OUT + 0.12f)), LANDING_V, g + 1f);
            // the flights' open sides, step by step: the middle one's, the side one's inner side;
            // the landing's front over the well between them
            for (int k = 0; k < steps; k++) {
                in.solid(Math.min(e * MID_HALF, e * (MID_HALF + 0.15f)), STAIR_V0 + run * k, Math.max(e * MID_HALF, e * (MID_HALF + 0.15f)), STAIR_V0 + run * (k + 1), f + rise * (k + 1) + 1f);
                in.solid(Math.min(e * (SIDE_IN - 0.15f), e * SIDE_IN), STAIR_V1 - run * (k + 1), Math.max(e * (SIDE_IN - 0.15f), e * SIDE_IN), STAIR_V1 - run * k, land + rise * (k + 1) + 1f);
            }
            in.solid(Math.min(e * MID_HALF, e * SIDE_IN), STAIR_V1 - 0.15f, Math.max(e * MID_HALF, e * SIDE_IN), STAIR_V1, land + 1f);
        }
        in.solid(-MID_HALF - 0.4f, STAIR_V0 - 0.4f, -MID_HALF + 0.1f, STAIR_V0 + 0.1f, tall);
        in.solid(MID_HALF - 0.1f, STAIR_V0 - 0.4f, MID_HALF + 0.4f, STAIR_V0 + 0.1f, tall);
        // the gallery round the upper floor: its floor at either side and at the back, its front
        // faced in marble, a gilt rail on balusters, columns under its edge
        for (int e = -1; e <= 1; e += 2) {
            float u = e * (SIDE_OUT + half) * 0.5f, hu = (half - SIDE_OUT) * 0.5f;
            in.box(d, u, g - SLAB * 0.5f, (GALLERY_V0 + deep) * 0.5f, hu, SLAB * 0.5f, (deep - GALLERY_V0) * 0.5f, marble, DrawList.STONE);
            in.box(d, u, g + 0.006f, (GALLERY_V0 + deep) * 0.5f, hu - 0.2f, 0.006f, (deep - GALLERY_V0) * 0.5f, red, DrawList.GRAIN);
            // the head of the side flight, its carpet on into the gallery's
            float hm = e * (SIDE_IN + SIDE_OUT) * 0.5f, hh = (SIDE_OUT - SIDE_IN) * 0.5f, hv = (GALLERY_V0 + STAIR_V0) * 0.5f, hvh = (STAIR_V0 - GALLERY_V0) * 0.5f;
            in.box(d, hm, g - SLAB * 0.5f, hv, hh, SLAB * 0.5f, hvh, marble, DrawList.STONE);
            in.box(d, hm, g + 0.006f, hv, hh - 0.3f, 0.006f, hvh - 0.2f, red, DrawList.GRAIN);
            in.box(d, e * (SIDE_OUT + 0.6f), g + 0.007f, hv, 0.8f, 0.006f, hvh - 0.2f, red, DrawList.GRAIN);
            // balustrades: along the front, down the head's inner side, along the top of the wall by the stair
            across(in, d, GALLERY_V0 + 0.12f, e * SIDE_IN, e * (half - 0.1f), g, gold, marble);
            rail(in, d, e * (SIDE_IN + 0.08f), GALLERY_V0 + 0.12f, g, STAIR_V0, g, gold, marble);
            rail(in, d, e * (SIDE_OUT + 0.04f), STAIR_V0, g, LANDING_V, g, gold, marble);
            // that wall, from the floor up to the gallery: cream over a rose skirting on the way under
            // the gallery's side; on round the back floor's side too
            float wm = (STAIR_V0 + deep) * 0.5f, wh = (deep - STAIR_V0) * 0.5f;
            in.box(d, e * (SIDE_OUT + 0.035f), (f + g) * 0.5f, wm, 0.085f, (g - f) * 0.5f, wh, cream, DrawList.STONE);
            in.box(d, e * (SIDE_OUT + 0.13f), f + 0.3f, wm, 0.02f, 0.3f, wh, rose, DrawList.STONE);
            // the landing's front over the well between the flights
            across(in, d, STAIR_V1 - 0.07f, e * MID_HALF, e * SIDE_IN, land, gold, marble);
            for (float v = 12f; v < deep - 1f; v += 4f) {
                if (v > STAIR_V0 - 0.5f && v < LANDING_V + 0.5f) continue;
                column(in, d, e * (SIDE_OUT + 0.3f), v, f, g - SLAB, marble, gold);
                // up to the gallery's floor, not through it
                in.solid(e * (SIDE_OUT + 0.3f) - 0.4f, v - 0.4f, e * (SIDE_OUT + 0.3f) + 0.4f, v + 0.4f, g - SLAB);
            }
            // its gilt edge, where it looks down on the hall: the front, the head's inner side
            in.box(d, e * (SIDE_IN + half) * 0.5f, g - 0.2f, GALLERY_V0 + 0.1f, (half - SIDE_IN) * 0.5f, 0.25f, 0.12f, gold, DrawList.GOLD);
            in.box(d, e * (SIDE_IN + 0.1f), g - 0.2f, hv, 0.12f, 0.25f, hvh, gold, DrawList.GOLD);
            // doors of dark wood along the gallery's wall, a gilt frame each
            for (float v = 13f; v < deep - 1f; v += 4f) {
                in.box(d, e * (half - 0.05f), g + 1.3f, v, 0.05f, 1.3f, 0.7f, wood, DrawList.WOOD);
                in.box(d, e * (half - 0.08f), g + 2.7f, v, 0.05f, 0.1f, 0.85f, gold, DrawList.GOLD);
            }
        }
        in.box(d, 0f, g - 0.2f, (LANDING_V + deep) * 0.5f, SIDE_OUT, 0.2f, (deep - LANDING_V) * 0.5f, marble, DrawList.STONE);
        // the back floor's front, from the landing up, and its balustrade over the landing
        in.box(d, 0f, (land + g) * 0.5f, LANDING_V + 0.05f, SIDE_OUT, (g - land) * 0.5f, 0.05f, marble, DrawList.STONE);
        in.box(d, 0f, g - 0.2f, LANDING_V + 0.02f, SIDE_OUT, 0.25f, 0.05f, gold, DrawList.GOLD);
        across(in, d, LANDING_V + 0.12f, -SIDE_OUT, SIDE_OUT, g, gold, marble);
        in.box(d, 0f, g + 0.006f, (LANDING_V + deep) * 0.5f, SIDE_OUT, 0.006f, (deep - LANDING_V) * 0.5f - 0.2f, red, DrawList.GRAIN);
        // the back wall over the landing: a great window of pale glass in a gilt arch, the town's shield in it
        in.box(d, 0f, g + 2.4f, deep - 0.06f, 3f, 2.2f, 0.04f, 0xF4EEDC, DrawList.GLOW);
        in.box(d, 0f, g + 4.7f, deep - 0.1f, 3.2f, 0.15f, 0.06f, gold, DrawList.GOLD);
        for (int e = -1; e <= 1; e += 2) in.box(d, e * 3.1f, g + 2.4f, deep - 0.1f, 0.12f, 2.3f, 0.06f, gold, DrawList.GOLD);
        in.box(d, 0f, g + 2.4f, deep - 0.12f, 0.9f, 1.1f, 0.03f, 0x2E6A64, DrawList.PAINT);
        in.box(d, 0f, g + 2.2f, deep - 0.14f, 0.75f, 0.85f, 0.03f, 0xE6DCC6, DrawList.PAINT);
        // the skylight over the stair: pale amber glass in fine leading, a border of colour round it
        // and a round medallion in its middle
        float sv0 = STAIR_V0 - 0.5f, sv1 = deep - 1f, su = 4.5f;
        int nu = 9, nv = 11;
        float pu = 2f * su / nu, pv = (sv1 - sv0) / nv, mu = 0f, mv = (sv0 + sv1) * 0.5f;
        for (int a = 0; a < nu; a++)
            for (int b = 0; b < nv; b++) {
                float u = -su + (a + 0.5f) * pu, v = sv0 + (b + 0.5f) * pv;
                boolean rim = a == 0 || b == 0 || a == nu - 1 || b == nv - 1;
                float r = (float) Math.hypot((u - mu) / pu, (v - mv) / pv);
                int c = rim ? ((a + b) % 2 == 0 ? 0x9AB4D8 : 0xE0A8A8) : r < 1.2f ? 0xF0C878 : r < 2.2f ? ((a + b) % 2 == 0 ? 0xA8C8A0 : 0xE0A8A8) : 0xF4E6C4;
                in.box(d, u, f + h - 0.04f, v, pu * 0.5f - 0.04f, 0.02f, pv * 0.5f - 0.04f, c, DrawList.GLOW);
            }
        in.box(d, 0f, f + h - 0.02f, (sv0 + sv1) * 0.5f, su + 0.25f, 0.015f, (sv1 - sv0) * 0.5f + 0.25f, 0x5A4A32, DrawList.PLAIN);
        in.box(d, 0f, f + h - 0.06f, (sv0 + sv1) * 0.5f, su + 0.4f, 0.03f, (sv1 - sv0) * 0.5f + 0.4f, gold, DrawList.GOLD);
        // two chandeliers of crystal over the way in
        for (int k = 0; k < 2; k++) chandelier(in, d, 0f, 4.5f + k * 5f, f + h - 3.2f, gold);
        // the secretariat: its wall along the hall, dark wood panelling low and over it windows
        // open onto the hall (posts between the panes, a gilt sill and head), so the room and who
        // is in it are seen from the hall; the doorway between them; its front; its ceiling
        float wu = l * SEC_U, t = 0.12f, sh = 4.2f, sill = 1.05f, head = 2.9f;
        for (int k = 0; k < 2; k++) {
            float v0 = k == 0 ? SEC_FRONT : DOOR_V1, v1 = k == 0 ? DOOR_V0 : SEC_BACK, vm = (v0 + v1) * 0.5f, vh = (v1 - v0) * 0.5f;
            in.box(d, wu, f + sill * 0.5f, vm, t, sill * 0.5f, vh, wood, DrawList.WOOD);
            in.box(d, wu, f + (head + sh) * 0.5f, vm, t, (sh - head) * 0.5f, vh, cream, DrawList.PLAIN);
            in.box(d, wu, f + sill + 0.04f, vm, t + 0.08f, 0.04f, vh, gold, DrawList.GOLD);
            in.box(d, wu, f + head - 0.05f, vm, t + 0.04f, 0.06f, vh, gold, DrawList.GOLD);
            int panes = Math.max(2, Math.round((v1 - v0) / 1.2f));
            for (int q = 0; q <= panes; q++)
                in.box(d, wu, f + (sill + head) * 0.5f, v0 + (v1 - v0) * q / panes, t, (head - sill) * 0.5f, 0.07f, wood, DrawList.WOOD);
            in.solid(Math.min(wu - t, wu + t), v0, Math.max(wu - t, wu + t), v1, tall);
        }
        in.box(d, wu, f + 3f + (sh - 3f) * 0.5f, (DOOR_V0 + DOOR_V1) * 0.5f, t, (sh - 3f) * 0.5f, (DOOR_V1 - DOOR_V0) * 0.5f, cream, DrawList.PLAIN);
        float mid = (SEC_U + half) * 0.5f, hw = (half - SEC_U) * 0.5f;
        for (int k = 0; k < 2; k++) {
            float v = k == 0 ? SEC_FRONT : SEC_BACK;
            in.box(d, l * mid, f + sh * 0.5f, v, hw, sh * 0.5f, t, cream, DrawList.PLAIN);
            in.solid(Math.min(l * SEC_U, l * half), v - t, Math.max(l * SEC_U, l * half), v + t, tall);
        }
        in.box(d, l * mid, f + sh + 0.1f, (SEC_FRONT + SEC_BACK) * 0.5f, hw, 0.1f, (SEC_BACK - SEC_FRONT) * 0.5f, 0xF4EEDC, DrawList.PLAIN);
        in.box(d, l * mid, f + sh + 0.25f, (SEC_FRONT + SEC_BACK) * 0.5f, hw + 0.05f, 0.06f, (SEC_BACK - SEC_FRONT) * 0.5f + 0.05f, gold, DrawList.GOLD);
        // a lamp hung in its middle: a chain, a shade of warm glass
        float lv = (SEC_FRONT + SEC_BACK) * 0.5f;
        in.box(d, l * mid, f + sh - 0.35f, lv, 0.02f, 0.35f, 0.02f, gold, DrawList.GOLD);
        in.box(d, l * mid, f + sh - 0.8f, lv, 0.42f, 0.12f, 0.42f, 0xFFE2B0, DrawList.GLOW);
        in.box(d, l * mid, f + sh - 0.66f, lv, 0.46f, 0.03f, 0.46f, gold, DrawList.GOLD);
        // its own look: a parquet floor and a rug on it; its walls green over dark wood panelling
        float su0 = SEC_U + t, su1 = half, smu = l * (su0 + su1) * 0.5f, shu = (su1 - su0) * 0.5f;
        float rv0 = SEC_FRONT + t, rv1 = SEC_BACK - t, smv = (rv0 + rv1) * 0.5f, shv = (rv1 - rv0) * 0.5f;
        int green = 0x3F5E4E, panel = 0x5A3B28;
        in.box(d, smu, f + 0.012f, smv, shu, 0.004f, shv, 0x8A5A3A, DrawList.GRAIN);
        in.box(d, l * (SEC_U + 1.5f), f + 0.02f, smv, 0.9f, 0.004f, 2.6f, 0x7A2A30, DrawList.GRAIN);
        in.box(d, l * (SEC_U + 1.5f), f + 0.022f, smv, 0.75f, 0.004f, 2.45f, 0xB08A4A, DrawList.GRAIN);
        in.box(d, l * (SEC_U + 1.5f), f + 0.024f, smv, 0.68f, 0.004f, 2.38f, 0x7A2A30, DrawList.GRAIN);
        for (int k = 0; k < 2; k++) {
            float v = k == 0 ? rv0 + 0.01f : rv1 - 0.01f;
            in.box(d, smu, f + 0.55f, v, shu, 0.55f, 0.01f, panel, DrawList.WOOD);
            in.box(d, smu, f + (1.1f + sh) * 0.5f, v, shu, (sh - 1.1f) * 0.5f, 0.01f, green, DrawList.PAINT);
            in.box(d, smu, f + 1.12f, v, shu, 0.03f, 0.02f, gold, DrawList.GOLD);
        }
        in.box(d, l * (half - 0.02f), f + 0.55f, smv, 0.01f, 0.55f, shv, panel, DrawList.WOOD);
        in.box(d, l * (half - 0.02f), f + (1.1f + sh) * 0.5f, smv, 0.01f, (sh - 1.1f) * 0.5f, shv, green, DrawList.PAINT);
        // a clock on its front wall; a palm in a pot in the corner; two chairs for callers
        in.box(d, l * (SEC_U + 1.9f), f + 3.1f, rv0 + 0.04f, 0.32f, 0.32f, 0.03f, 0xF4EEDC, DrawList.PLAIN);
        in.box(d, l * (SEC_U + 1.9f), f + 3.1f, rv0 + 0.03f, 0.37f, 0.37f, 0.02f, gold, DrawList.GOLD);
        in.box(d, l * (SEC_U + 1.9f), f + 3.2f, rv0 + 0.08f, 0.02f, 0.13f, 0.01f, 0x23262C, DrawList.PLAIN);
        in.box(d, l * (SEC_U + 1.98f), f + 3.1f, rv0 + 0.08f, 0.09f, 0.02f, 0.01f, 0x23262C, DrawList.PLAIN);
        float plu = l * (half - 0.55f), plv = rv0 + 0.55f;
        in.box(d, plu, f + 0.3f, plv, 0.28f, 0.3f, 0.28f, 0x9A5A3A, DrawList.STONE);
        for (int k = 0; k < 5; k++) {
            float a = k * 1.256f;
            in.box(d, plu + (float) Math.sin(a) * 0.35f, f + 1.15f + (k % 2) * 0.2f, plv + (float) Math.cos(a) * 0.35f,
                    0.28f, 0.05f, 0.12f, 0x3E7A3A, DrawList.PAINT);
        }
        in.box(d, plu, f + 0.85f, plv, 0.05f, 0.35f, 0.05f, 0x5A4030, DrawList.WOOD);
        in.solid(Math.min(plu - 0.35f, plu + 0.35f), plv - 0.35f, Math.max(plu - 0.35f, plu + 0.35f), plv + 0.35f, f + 1.4f);
        for (int k = 0; k < 2; k++) {
            float cu = l * (half - 1.9f), cv = k == 0 ? 4.4f : 8.4f;
            in.box(d, cu, f + 0.48f, cv, 0.26f, 0.04f, 0.26f, 0x7A2A30, DrawList.GRAIN);
            in.box(d, cu - l * 0.24f, f + 0.85f, cv, 0.03f, 0.35f, 0.26f, wood, DrawList.WOOD);
            for (int a = -1; a <= 1; a += 2)
                for (int b = -1; b <= 1; b += 2)
                    in.box(d, cu + a * 0.22f, f + 0.22f, cv + b * 0.22f, 0.025f, 0.22f, 0.025f, wood, DrawList.WOOD);
        }
        // the doorway's gilt frame and the plate over it
        for (int e = 0; e < 2; e++)
            in.box(d, wu - l * 0.14f, f + 1.5f, e == 0 ? DOOR_V0 : DOOR_V1, 0.05f, 1.5f, 0.07f, gold, DrawList.GOLD);
        in.box(d, wu - l * 0.14f, f + 3.05f, (DOOR_V0 + DOOR_V1) * 0.5f, 0.05f, 0.07f, (DOOR_V1 - DOOR_V0) * 0.5f + 0.07f, gold, DrawList.GOLD);
        in.box(d, wu - l * 0.13f, f + 3.5f, (DOOR_V0 + DOOR_V1) * 0.5f, 0.02f, 0.25f, 0.78f, gold, DrawList.GOLD);
        in.box(d, wu - l * 0.15f, f + 3.5f, (DOOR_V0 + DOOR_V1) * 0.5f, 0.02f, 0.2f, 0.7f, 0x2B3A52, DrawList.PAINT);
        // in it: the counter along its far wall, shelves of folders over it
        float cu = l * (half - 0.9f), cv = (SEC_FRONT + SEC_BACK) * 0.5f, len = 2.6f;
        in.box(d, cu, f + DESK_TOP * 0.5f, cv, 0.35f, DESK_TOP * 0.5f, len, wood, DrawList.WOOD);
        in.box(d, cu - l * 0.05f, f + DESK_TOP + 0.03f, cv, 0.45f, 0.03f, len + 0.08f, 0x6A4A36, DrawList.WOOD);
        in.solid(Math.min(cu - 0.4f, cu + 0.4f), cv - len - 0.1f, Math.max(cu - 0.4f, cu + 0.4f), cv + len + 0.1f, f + 1.2f);
        // on it, a lamp of green glass, a stack of papers, an inkstand
        in.box(d, cu, f + DESK_TOP + 0.2f, cv - 1.4f, 0.02f, 0.14f, 0.02f, gold, DrawList.GOLD);
        in.box(d, cu, f + DESK_TOP + 0.36f, cv - 1.4f, 0.12f, 0.06f, 0.2f, 0x2E7A4E, DrawList.GLASS);
        in.box(d, cu, f + DESK_TOP + 0.3f, cv - 1.4f, 0.09f, 0.02f, 0.16f, 0xFFE9BE, DrawList.GLOW);
        in.box(d, cu, f + DESK_TOP + 0.1f, cv + 0.9f, 0.18f, 0.04f, 0.24f, 0xEFE6D2, DrawList.PLAIN);
        in.box(d, cu, f + DESK_TOP + 0.09f, cv + 1.6f, 0.08f, 0.03f, 0.12f, 0x23262C, DrawList.POLISHED);
        int[] card = {0x5C7088, 0x8A6A4A, 0x6E7F92, 0x7A5A3A, 0x56687C, 0xB0302A};
        float wallU = l * half;
        for (int r = 0; r < 3; r++) {
            float sy = f + 1.4f + r * 0.55f;
            in.box(d, wallU - l * 0.2f, sy, cv, 0.2f, 0.025f, len + 0.4f, wood, DrawList.WOOD);
            for (int k = 0; k < 16; k++)
                in.box(d, wallU - l * 0.2f, sy + 0.22f, cv - len - 0.2f + k * 0.33f, 0.16f, 0.2f, 0.06f, card[(k + r * 2) % card.length], DrawList.PAINT);
        }
        // a bench by the right wall at the front; the town's flag by the door
        float bu = side * (half - 0.45f);
        in.box(d, bu, f + 0.45f, 3.6f, 0.25f, 0.04f, 1.1f, wood, DrawList.WOOD);
        in.box(d, bu + side * 0.22f, f + 0.75f, 3.6f, 0.03f, 0.3f, 1.1f, wood, DrawList.WOOD);
        for (int e = -1; e <= 1; e += 2) in.box(d, bu, f + 0.21f, 3.6f + e * 0.95f, 0.22f, 0.21f, 0.05f, 0x2A2622, DrawList.PLAIN);
        in.solid(Math.min(bu - 0.3f, bu + 0.3f), 2.5f, Math.max(bu - 0.3f, bu + 0.3f), 4.7f, f + 0.9f);
        in.box(d, side * (half - 0.4f), f + 1.6f, 1.1f, 0.04f, 1.6f, 0.04f, gold, DrawList.GOLD);
        in.box(d, side * (half - 0.4f), f + 2.6f, 1.55f, 0.02f, 0.5f, 0.42f, 0x3E5872, DrawList.PAINT);
        in.deskU = l * CLERK_U;
        in.deskV = CLERK_V;
        // before her a little table, the folder to go lying on it
        float tu = l * TABLE_U;
        in.box(d, tu, f + TABLE_TOP - 0.02f, CLERK_V, TABLE_HU + 0.03f, 0.02f, TABLE_HV + 0.03f, 0x6A4A36, DrawList.WOOD);
        for (int a = -1; a <= 1; a += 2)
            for (int b = -1; b <= 1; b += 2)
                in.box(d, tu + a * TABLE_HU, f + (TABLE_TOP - 0.04f) * 0.5f, CLERK_V + b * TABLE_HV, 0.025f, (TABLE_TOP - 0.04f) * 0.5f, 0.025f, wood, DrawList.WOOD);
        in.solid(Math.min(tu - TABLE_HU, tu + TABLE_HU) - 0.05f, CLERK_V - TABLE_HV - 0.05f, Math.max(tu - TABLE_HU, tu + TABLE_HU) + 0.05f, CLERK_V + TABLE_HV + 0.05f, f + TABLE_TOP);
        // the dominoes' table on the gallery by the balustrade, on the secretariat's side
        DominoTable.furnish(in, d);
        in.folkAt = new float[WALKS.length];
        in.folkGo = new float[WALKS.length];
        java.util.Arrays.fill(in.folkGo, 1f);
        in.done();
        return in;
    }

    /** A column of marble from y0 to y1 at (u, v): a square foot and a gilt ring over it, the shaft, a gilt head. */
    private static void column(Indoors in, DrawList d, float u, float v, float y0, float y1, int marble, int gold) {
        in.box(d, u, y0 + 0.2f, v, 0.42f, 0.2f, 0.42f, marble, DrawList.STONE);
        in.box(d, u, y0 + 0.43f, v, 0.36f, 0.03f, 0.36f, gold, DrawList.GOLD);
        in.box(d, u, (y0 + y1) * 0.5f, v, 0.3f, (y1 - y0) * 0.5f - 0.4f, 0.3f, marble, DrawList.STONE);
        in.box(d, u, y1 - 0.25f, v, 0.4f, 0.12f, 0.4f, gold, DrawList.GOLD);
        in.box(d, u, y1 - 0.08f, v, 0.46f, 0.08f, 0.46f, marble, DrawList.STONE);
    }

    /** A balustrade at u from (v0, y0) to (v1, y1): balusters of marble, a gilt rail on them. */
    private static void rail(Indoors in, DrawList d, float u, float v0, float y0, float v1, float y1, int gold, int marble) {
        int n = Math.max(2, Math.round(Math.abs(v1 - v0) / 0.45f));
        for (int k = 0; k <= n; k++) {
            float a = k / (float) n, v = v0 + (v1 - v0) * a, y = y0 + (y1 - y0) * a;
            in.box(d, u, y + 0.45f, v, 0.06f, 0.45f, 0.06f, marble, DrawList.STONE);
        }
        // the rail as short pieces, stepping with the flight
        for (int k = 0; k < n; k++) {
            float a = (k + 0.5f) / n, v = v0 + (v1 - v0) * a, y = y0 + (y1 - y0) * a;
            in.box(d, u, y + 0.95f, v, 0.08f, 0.05f, Math.abs(v1 - v0) / n * 0.5f + 0.02f, gold, DrawList.GOLD);
        }
    }

    /** A balustrade across the hall at v, from u0 to u1, level at y: balusters of marble, a gilt rail on them. */
    private static void across(Indoors in, DrawList d, float v, float u0, float u1, float y, int gold, int marble) {
        int n = Math.max(2, Math.round(Math.abs(u1 - u0) / 0.45f));
        for (int k = 0; k <= n; k++) {
            float u = u0 + (u1 - u0) * k / n;
            in.box(d, u, y + 0.45f, v, 0.06f, 0.45f, 0.06f, marble, DrawList.STONE);
        }
        in.box(d, (u0 + u1) * 0.5f, y + 0.95f, v, Math.abs(u1 - u0) * 0.5f + 0.04f, 0.05f, 0.08f, gold, DrawList.GOLD);
    }

    /** A chandelier of crystal hung at (u, v), its middle at y: a chain, gilt rings, lights and drops. */
    private static void chandelier(Indoors in, DrawList d, float u, float v, float y, int gold) {
        float top = Indoors.FLOOR + in.high;
        in.box(d, u, (y + top) * 0.5f, v, 0.03f, (top - y) * 0.5f, 0.03f, gold, DrawList.GOLD);
        for (int r = 0; r < 3; r++) {
            float rr = 1.3f - r * 0.4f, ry = y - 0.4f + r * 0.45f;
            int n = 10 - r * 2;
            for (int k = 0; k < n; k++) {
                double a = k * 2 * Math.PI / n + r * 0.3f;
                float px = u + (float) Math.sin(a) * rr, pv = v + (float) Math.cos(a) * rr;
                in.box(d, px, ry, pv, 0.06f, 0.02f, 0.06f, gold, DrawList.GOLD);
                in.box(d, px, ry + 0.1f, pv, 0.05f, 0.08f, 0.05f, 0xFFF1D0, DrawList.GLOW);
                in.box(d, px, ry - 0.2f, pv, 0.025f, 0.12f, 0.025f, 0xDDE8F0, DrawList.GLASS);
            }
            in.box(d, u, ry, v, rr, 0.02f, 0.03f, gold, DrawList.GOLD);
            in.box(d, u, ry, v, 0.03f, 0.02f, rr, gold, DrawList.GOLD);
        }
        in.box(d, u, y - 0.75f, v, 0.12f, 0.3f, 0.12f, 0xDDE8F0, DrawList.GLASS);
    }

    // the people walking about the town hall's hall: each a loop of points (across, in), the
    // floor they walk on (0 the hall's, 1 the gallery's), so far along it at first, their pace
    private static final float[][] WALKS = {
        {-2f, 1.8f, -2f, 12f, 2f, 12f, 2f, 1.8f},
        {2f, 12f, 2f, 1.8f, -2f, 1.8f, -2f, 12f},
        {-4.4f, 2.4f, -4.4f, 12.6f, -6.6f, 12.6f, -6.6f, 5.8f},
        {-1.4f, 12.6f, 2.4f, 12.6f, 2.4f, 10.6f, -1.4f, 10.6f},
        {-6.6f, 22.6f, 6.6f, 22.6f},
        {6.7f, 15f, 6.7f, 22.6f},
        {-6.7f, 22f, -6.7f, 12.2f},
    };
    private static final float[] WALK_LEVEL = {0f, 0f, 0f, 0f, 1f, 1f, 1f};
    private static final float[] WALK_FROM = {0f, 9f, 3f, 1f, 4f, 2f, 6f};
    private static final float[] WALK_PACE = {1.15f, 1.0f, 1.25f, 0.8f, 0.9f, 1.05f, 0.95f};
    private static Stroll.Way[] ways;
    // on the bench, a little way along it
    private static final float[] ON_BENCH = {3.1f, 4.1f};

    /**
     * A step of the town hall's people: each walks on round their loop, but stands a moment when
     * she is near (where the runner is, across and in, and whether up on the gallery).
     */
    static void townHallStep(Indoors in, float dt, Runner r) {
        if (in.folkAt == null) return;
        float ru = in.u(r.x, r.z), rv = in.v(r.x, r.z);
        for (int k = 0; k < WALKS.length; k++) {
            walkAt(k, in.folkAt[k] + WALK_FROM[k], pt);
            boolean near = WALK_LEVEL[k] == 0f && (pt[0] - ru) * (pt[0] - ru) + (pt[1] - rv) * (pt[1] - rv) < 2.2f * 2.2f;
            float want = near ? 0f : 1f;
            in.folkGo[k] += (want - in.folkGo[k]) * Math.min(1f, dt * 4f);
            in.folkAt[k] += dt * WALK_PACE[k] * in.folkGo[k];
        }
    }

    private static final float[] pt = new float[3];

    /** Where on loop k one is, so far along it: (across, in, the heading's across and in, as the way goes) into out. */
    private static void walkAt(int k, float s, float[] out) {
        float[] w = WALKS[k];
        int n = w.length / 2;
        boolean back = n == 2;
        float total = 0f;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            if (back && i == 1) j = 0;
            total += (float) Math.hypot(w[j * 2] - w[i * 2], w[j * 2 + 1] - w[i * 2 + 1]);
        }
        s = s % total;
        if (s < 0f) s += total;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            float dx = w[j * 2] - w[i * 2], dz = w[j * 2 + 1] - w[i * 2 + 1], len = (float) Math.hypot(dx, dz);
            if (s <= len || i == n - 1) {
                float a = Math.min(1f, s / Math.max(len, 1e-3f));
                out[0] = w[i * 2] + dx * a;
                out[1] = w[i * 2 + 1] + dz * a;
                out[2] = (float) Math.atan2(dx, dz);
                return;
            }
            s -= len;
        }
    }

    /**
     * The town hall's people: walking about the hall and the gallery, two on the bench, a clerk
     * sitting behind the secretariat's counter, and inside its door the one who gives out the
     * folders, Sofia, behind her little table, unless she is away from it (sofia: she is there);
     * where a folder lies on the table into hands (holding: not used, the folders are never in the
     * people's hands).
     */
    static void townHallFolk(DrawList d, Indoors in, float time, boolean holding, boolean sofia, float[] hands) {
        if (FolkPack.town == null || !Frida.ready() || in.folkAt == null) return;
        int n = FolkPack.town.count;
        float f = Indoors.FLOOR, l = -in.side;
        if (ways == null) {
            ways = new Stroll.Way[WALKS.length];
            for (int k = 0; k < WALKS.length; k++) ways[k] = Stroll.way(0x7A11L + k * 31L, FolkPack.town.woman((k * 5 + 2) % n));
        }
        for (int k = 0; k < WALKS.length; k++) {
            float s = in.folkAt[k] + WALK_FROM[k];
            walkAt(k, s, pt);
            int m = (k * 5 + 2) % n;
            float y = f + WALK_LEVEL[k] * GALLERY;
            float yaw = (float) Math.atan2(in.wx(pt[0] + (float) Math.sin(pt[2]), pt[1] + (float) Math.cos(pt[2])) - in.wx(pt[0], pt[1]),
                    in.wz(pt[0] + (float) Math.sin(pt[2]), pt[1] + (float) Math.cos(pt[2])) - in.wz(pt[0], pt[1]));
            FolkPack.walker(d, m, in.wx(pt[0], pt[1]), y, in.wz(pt[0], pt[1]), yaw + (float) Math.PI, 1f, ways[k], s, in.folkGo[k]);
        }
        float bu = in.side * (in.half - 0.55f);
        for (int k = 0; k < ON_BENCH.length; k++) {
            int m = (k * 7 + 4) % n;
            float y = f + 0.5f - Walkers.HIPS * FolkPack.town.size[m];
            // talking: the heads turning to each other and away now and then
            float look = (k == 0 ? 0.35f : -0.35f) + 0.25f * (float) Math.sin(time * (0.6f + k * 0.17f) + k * 2f);
            FolkPack.sitter(d, m, in.wx(bu, ON_BENCH[k]), y, in.wz(bu, ON_BENCH[k]), in.heading(-in.side, 0f) + (float) Math.PI, 1f,
                    0.05f + 0.03f * (float) Math.sin(time * 0.8f + k), look);
        }
        // the clerk behind the counter, sitting, facing the room, looking up and down at her papers
        int c = 11 % n;
        float cu = l * (in.half - 0.35f), cv = (SEC_FRONT + SEC_BACK) * 0.5f;
        float y = f + 0.5f - Walkers.HIPS * FolkPack.town.size[c];
        FolkPack.sitter(d, c, in.wx(cu, cv), y, in.wz(cu, cv), in.heading(-l, 0f) + (float) Math.PI, 1f, 0.02f, 0.3f * (float) Math.sin(time * 0.5f));
        // the one who gives out the folders, inside the door behind her little table, facing it;
        // the folders lie on the table, not in her hands (where one lies into hands)
        if (sofia) {
            float a = in.heading(-l, 0f) + (float) Math.PI;
            float wx = in.wx(in.deskU, in.deskV), wz = in.wz(in.deskU, in.deskV);
            FolkPack.walker(d, DominoTable.SOFIA, wx, f, wz, a, 1f, Stroll.way(0x5EC1L, true), 0f, 0f);
        }
        tableFolder(in, hands);
    }

    /** Where a folder lies on the secretariat's little table, in the town (x, y, z), into out. */
    static void tableFolder(Indoors in, float[] out) {
        float tu = -in.side * TABLE_U;
        out[0] = in.wx(tu, CLERK_V);
        out[1] = Indoors.FLOOR + TABLE_TOP + 0.04f;
        out[2] = in.wz(tu, CLERK_V);
    }

    /** Where folders lie on the archive's counter, before the clerk on duty, into out. */
    static void counterFolder(Indoors in, float[] out) {
        out[0] = in.wx(0.3f, AR_COUNTER_V - 0.05f);
        out[1] = Indoors.FLOOR + 1.17f + 0.04f;
        out[2] = in.wz(0.3f, AR_COUNTER_V - 0.05f);
    }

    static Indoors hall(float[] house, long seed, boolean backDoor, boolean lift) {
        Random rnd = new Random(seed);
        float cx = house[0], cz = house[1], hx = house[2], hz = house[3], top = house[4], nx = house[5], nz = house[6];
        float halfN = Math.abs(nx) * hx + Math.abs(nz) * hz;
        float deep = 2f * halfN;
        float half = 2.3f + rnd.nextFloat() * 0.8f;
        int side = rnd.nextBoolean() ? 1 : -1;
        float liftV = deep * 0.5f + (rnd.nextFloat() - 0.5f) * 1.6f;
        int floors = Math.max(2, Math.round((top - 0.5f) / 3.3f) - 1);
        Indoors in = new Indoors(cx + nx * halfN, cz + nz * halfN, nx, nz, half, deep, side, liftV, floors);
        in.backDoor = backDoor;
        in.hasLift = lift;
        boolean chrome = rnd.nextInt(3) == 0;
        if (chrome) {
            in.frameColor = 0xAEB4B6;
            in.frameMat = DrawList.PLAIN;
        }
        in.cabColor = rnd.nextBoolean() ? 0x7A5236 : 0x5E4030;
        int tile = TILE[rnd.nextInt(TILE.length)], wall = WALL[rnd.nextInt(WALL.length)], low = LOW[rnd.nextInt(LOW.length)];
        float lowMat = rnd.nextInt(3) == 0 ? DrawList.PAINT : DrawList.WOOD;
        shell(in, tile, rnd.nextBoolean(), wall, low, lowMat);
        if (lift) cabin(in);
        lamps(in, 2 + rnd.nextInt(2));
        if (rnd.nextBoolean()) {
            // a runner of carpet along the hall
            in.box(in.still(), 0f, Indoors.FLOOR + 0.006f, deep * 0.5f, 0.75f, 0.006f, deep * 0.5f - 2.2f,
                    rnd.nextBoolean() ? 0x8A2E2A : 0x2E4A5A, DrawList.GRAIN);
        }
        furnish(in, rnd, low);
        in.done();
        return in;
    }

    /**
     * The concert hall's room, behind its doors on the street: a long hall under a high ceiling,
     * cream walls with gilt pilasters, a carpet of wine red, three lamps hung from the ceiling;
     * rows of seats in three blocks with an aisle between each, a narrow aisle along each wall; at the
     * far end a stage of boards a step high, red curtains behind it, a grand piano on it, black,
     * its lid up, and the bench before its keys. The seats' rows and the stage stand in her way.
     */
    /** The arcade's hall: its door in the podium's south face, the room in behind it (see Arcade). */
    static Indoors arcade(float doorX, float doorZ) {
        Indoors in = new Indoors(doorX, doorZ, 0f, -1f, Arcade.HALF, Arcade.DEEP, 1, 4f, 1);
        in.backDoor = false;
        in.hasLift = false;
        in.arcade = true;
        in.high = Arcade.HIGH;
        in.frameColor = 0x2EE8FF;
        in.frameMat = DrawList.GLOW;
        shell(in, 0x1A1E3E, false, 0x2A2446, 0x1E1A30, DrawList.PAINT);
        Arcade.furnish(in);
        in.done();
        return in;
    }

    static Indoors rink(float doorX, float doorZ) {
        Indoors in = new Indoors(doorX, doorZ, 0f, -1f, Rink.HALF, Rink.DEEP, 1, 4f, 1);
        in.backDoor = false;
        in.hasLift = false;
        in.rink = true;
        in.high = Rink.HIGH;
        in.frameColor = 0x9AE4FF;
        in.frameMat = DrawList.GLOW;
        shell(in, 0x2E3238, false, 0xC9D2D8, 0x8C969E, DrawList.PLAIN);
        Rink.furnish(in);
        in.done();
        return in;
    }

    static Indoors concert(float doorX, float doorZ) {
        Indoors in = new Indoors(doorX, doorZ, 0f, -1f, Concert.HALF, Concert.DEEP, 1, 4f, 1);
        in.backDoor = false;
        in.hasLift = false;
        in.concert = true;
        in.high = Concert.HIGH;
        in.frameColor = 0xC9A15A;
        in.frameMat = DrawList.GOLD;
        int cream = 0xEFE3CC, wine = 0x7E2A2A;
        shell(in, wine, false, cream, 0x5E1E22, DrawList.PAINT);
        DrawList d = in.still();
        float f = Indoors.FLOOR, w = Indoors.WALL, half = in.half, deep = in.deep, top = f + in.high;
        // the carpet over the tiles; down each of the two aisles a lighter runner edged with gilt,
        // and one across behind the back row, from the door
        in.box(d, 0f, f + 0.004f, deep * 0.5f, half, 0.004f, deep * 0.5f - w, wine, DrawList.GRAIN);
        float rv0 = Concert.ROW0 - 1.2f, rv1 = Concert.STAGE;
        for (int e = -1; e <= 1; e += 2) {
            float au = e * Concert.AISLE_U;
            in.box(d, au, f + 0.008f, (rv0 + rv1) * 0.5f, 0.62f, 0.004f, (rv1 - rv0) * 0.5f, 0xA8423E, DrawList.GRAIN);
            for (int g = -1; g <= 1; g += 2)
                in.box(d, au + g * 0.64f, f + 0.01f, (rv0 + rv1) * 0.5f, 0.03f, 0.004f, (rv1 - rv0) * 0.5f, 0xC9A15A, DrawList.GOLD);
        }
        in.box(d, 0f, f + 0.008f, rv0 - 0.6f, Concert.AISLE_U + 0.62f, 0.004f, 0.6f, 0xA8423E, DrawList.GRAIN);
        // gilt pilasters along the walls, a cornice under the ceiling
        for (float v = 3f; v < deep - 1f; v += 4f)
            for (int e = -1; e <= 1; e += 2)
                in.box(d, e * (half - 0.06f), f + in.high * 0.5f, v, 0.08f, in.high * 0.5f, 0.25f, 0xC9A15A, DrawList.GOLD);
        for (int e = -1; e <= 1; e += 2)
            in.box(d, e * (half - 0.1f), top - 0.3f, deep * 0.5f, 0.12f, 0.15f, deep * 0.5f - w, 0xC9A15A, DrawList.GOLD);
        // the lamps hung from the ceiling, their glass out (it glows once the lights are on: see Concert)
        for (int k = 0; k < Concert.LAMPS; k++) {
            float v = Concert.LAMP0 + k * Concert.LAMP_STEP;
            in.box(d, 0f, top - 1.1f, v, 0.03f, 1.1f, 0.03f, 0xC9A15A, DrawList.GOLD);
            in.box(d, 0f, top - 2.3f, v, 0.75f, 0.12f, 0.75f, 0xC9A15A, DrawList.GOLD);
            in.box(d, 0f, top - 2.16f, v, 0.6f, 0.1f, 0.6f, 0x6E6A60, DrawList.PLAIN);
        }
        // the lights out, every one: the hall wholly dark till they come on
        float rs = Concert.RIGHT, wallU = rs * (half - 0.06f);
        in.dark = true;
        // the door to the wings, in the same wall before the stage: plain boards, a steel handle, a plate
        float wv = Concert.WINGS_V, wh = Concert.WINGS_HIGH;
        in.box(d, wallU - rs * 0.02f, f + wh * 0.5f + 0.06f, wv, 0.04f, wh * 0.5f + 0.06f, Concert.WINGS_HALF + 0.08f, 0x2A1E18, DrawList.WOOD);
        in.box(d, wallU - rs * 0.05f, f + wh * 0.5f, wv, 0.04f, wh * 0.5f, Concert.WINGS_HALF, 0x5A4232, DrawList.WOOD);
        in.box(d, wallU - rs * 0.1f, f + 1.05f, wv - Concert.WINGS_HALF + 0.12f, 0.04f, 0.03f, 0.1f, 0x9AA3A8, DrawList.POLISHED);
        in.box(d, wallU - rs * 0.1f, f + 1.75f, wv, 0.02f, 0.08f, 0.2f, 0xE8E1CC, DrawList.PLAIN);
        // the seats: rows in three blocks, the middle and one by each wall, an aisle between each;
        // each seat a red cushion and a back, gilt on its arms; each block's row stands in her way
        for (int r = 0; r < Concert.ROWS; r++) {
            float v = Concert.rowV(r);
            float[] lo = {1e9f, 1e9f, 1e9f}, hi = {-1e9f, -1e9f, -1e9f};
            for (int k = 0; k < Concert.SEATS; k++) {
                if (Concert.underChair(r, k)) continue;
                float u = Concert.seatU(k);
                in.box(d, u, f + 0.22f, v, 0.38f, 0.22f, 0.36f, 0x3A2A24, DrawList.WOOD);
                in.box(d, u, f + 0.47f, v, 0.36f, 0.05f, 0.34f, 0xA8323A, DrawList.GRAIN);
                // the back on the side of the doors, the stage before whoever sits there
                in.box(d, u, f + 0.75f, v - 0.33f, 0.36f, 0.32f, 0.05f, 0xA8323A, DrawList.GRAIN);
                in.box(d, u + 0.42f, f + 0.6f, v, 0.04f, 0.03f, 0.3f, 0xC9A15A, DrawList.GOLD);
                int b = Math.abs(u) < Concert.MID_HALF ? 1 : u > 0f ? 2 : 0;
                lo[b] = Math.min(lo[b], u - 0.45f);
                hi[b] = Math.max(hi[b], u + 0.45f);
            }
            for (int b = 0; b < 3; b++) if (hi[b] > lo[b]) in.solid(lo[b], v - 0.45f, hi[b], v + 0.45f, f + 1.1f);
        }
        // her chair, in the back row at its left end, in her way as the rows are
        Concert.drawChair(d, in);
        in.solid(Concert.CHAIR_U - Concert.CHAIR_HALF, Concert.CHAIR_V - Concert.CHAIR_DEEP, Concert.CHAIR_U + Concert.CHAIR_HALF,
                Concert.CHAIR_V + Concert.CHAIR_DEEP, f + 1.2f);
        // the stage: boards a step high the width of the hall, its edge gilt; the curtains behind
        float st = Concert.STAGE, sy = f + Concert.STAGE_HIGH;
        in.box(d, 0f, (f + sy) * 0.5f, (st + deep - w) * 0.5f, half, (sy - f) * 0.5f, (deep - w - st) * 0.5f, 0x8A5A34, DrawList.WOOD);
        in.box(d, 0f, sy - 0.04f, st + 0.03f, half, 0.04f, 0.04f, 0xC9A15A, DrawList.GOLD);
        in.solid(-half, st, half, deep, sy);
        for (float u = -half + 0.6f; u < half; u += 1.2f)
            in.box(d, u, (sy + top) * 0.5f, deep - w - 0.25f, 0.55f, (top - sy) * 0.5f, 0.12f, (Math.round(u) & 1) == 0 ? 0x8E1E24 : 0x7A1A20, DrawList.GRAIN);
        // the grand piano side on to the hall, its keys stage left: its body, black, the curve of
        // its tail, its legs; the keys; the lid up on the hall's side; the bench before the keys
        float pu = Concert.PIANO_U, pv = Concert.PIANO_V, py = sy + Concert.BODY_UP;
        in.box(d, pu, py, pv, 1.1f, 0.17f, 0.75f, 0x111114, DrawList.POLISHED);
        in.box(d, pu + 1.25f, py, pv + 0.25f, 0.3f, 0.17f, 0.5f, 0x111114, DrawList.POLISHED);
        for (int k = 0; k < 3; k++)
            in.box(d, pu + (k == 2 ? 1.2f : -0.9f), (sy + py) * 0.5f, pv + (k == 2 ? 0.3f : (k == 0 ? -0.6f : 0.6f)), 0.05f, (py - sy) * 0.5f, 0.05f, 0x111114, DrawList.POLISHED);
        in.box(d, pu - Concert.KEYS_IN, py + 0.02f, pv, 0.1f, 0.05f, 0.72f, 0xF2EEE4, DrawList.PLAIN);
        for (float v = -0.66f; v < 0.7f; v += 0.13f)
            in.box(d, pu - Concert.KEYS_IN + 0.03f, py + 0.08f, pv + v, 0.06f, 0.02f, 0.025f, 0x111114, DrawList.PLAIN);
        Concert.lid(d, in, pu, py, pv);
        in.box(d, Concert.BENCH_U, sy + 0.24f, pv, 0.2f, 0.24f, 0.28f, 0x111114, DrawList.POLISHED);
        // the piano and the pianist on her bench, her gown round it, in her way
        in.solid(pu - Concert.KEYS_IN - 0.12f, pv - 0.78f, pu + 1.58f, pv + 0.78f, sy + 1.05f);
        in.solid(Concert.BENCH_U - 0.75f, pv - 0.62f, pu - Concert.KEYS_IN - 0.12f, pv + 0.62f, sy + 1.4f);
        in.done();
        return in;
    }

    // home: half across, deep, high; the hall in the middle, half as wide; on its left the
    // wardrobe (so deep) and the bedroom behind it, on its right the dining room and the kitchen
    // (from so far in); the hearth on the hall's left wall, its middle so far in, half as wide;
    // the walls between, half as thick, their doorways so high
    static final float HOME_HALF = 16f, HOME_DEEP = 24f, HOME_HIGH = 7f, HOME_HALL = 8f, HOME_WARDROBE = 10f, HOME_KITCHEN = 12f;
    static final float HEARTH_V = 13f, HEARTH_HALF = 5f, PART = 0.15f, DOORWAY_HIGH = 3.6f;
    // the four walls round, for a window on one
    static final int ON_FRONT = 0, ON_BACK = 1, ON_LEFT = 2, ON_RIGHT = 3;
    /**
     * Home's windows, open holes in its walls (the town seen through them, and from the town the
     * rooms): which wall; where along it (across for the front and the back, in from the front for
     * the sides); half as wide; from how high over the floor to how high. The house outside has
     * its frames and shutters at the same places (see City).
     */
    static final float[][] HOME_WINDOWS = {
        {ON_FRONT, -4.6f, 1.1f, 1.2f, 4.4f}, {ON_FRONT, 4.6f, 1.1f, 1.2f, 4.4f}, {ON_FRONT, -12f, 1.0f, 1.2f, 4.4f},
        {ON_FRONT, 10f, 1.0f, 1.2f, 4.4f}, {ON_FRONT, 14f, 1.0f, 1.2f, 4.4f},
        {ON_BACK, -4.6f, 1.1f, 1.2f, 4.4f}, {ON_BACK, 4.6f, 1.1f, 1.2f, 4.4f}, {ON_BACK, -9.5f, 1.0f, 1.2f, 4.4f}, {ON_BACK, 12f, 1.0f, 1.5f, 3.7f},
        {ON_LEFT, 12.4f, 1.0f, 1.2f, 4.4f},
        {ON_RIGHT, 3f, 1.0f, 1.2f, 4.4f}, {ON_RIGHT, 9f, 1.0f, 1.2f, 4.4f}, {ON_RIGHT, 21.4f, 0.9f, 1.5f, 3.7f},
    };

    /**
     * Home's shell: its ceiling (the roof's underside), and its four walls, which are the house's
     * own (from the town their outer faces are its front, its back, its sides): each in pieces
     * round its holes, the doorways in the middle of the front and the back, the windows (see
     * HOME_WINDOWS); the panelling low on their inner faces; the doorways' stone frames inside.
     */
    private static void homeShell(Indoors in, DrawList d, int wall, int low) {
        float f = Indoors.FLOOR, h = in.high, w = Indoors.WALL, half = in.half, deep = in.deep, dh = Indoors.DOOR_HALF;
        in.box(d, 0f, f + h + 0.15f, deep * 0.5f, half + w, 0.15f, deep * 0.5f, Street.scale(wall, 1.04f), DrawList.PLAIN);
        for (int on = ON_FRONT; on <= ON_RIGHT; on++) {
            boolean across = on == ON_FRONT || on == ON_BACK;
            // the holes in this wall: along it, half as wide, from and to over the floor (a doorway from the floor)
            java.util.ArrayList<float[]> holes = new java.util.ArrayList<>();
            if (across) holes.add(new float[] {0f, dh, 0f, Indoors.DOOR_HIGH});
            for (float[] k : HOME_WINDOWS) if ((int) k[0] == on) holes.add(new float[] {k[1], k[2], k[3], k[4]});
            // and the bathroom's mirror, a hole too: behind it the room turned about (see bath)
            if (on == ON_LEFT) holes.add(new float[] {MIRROR_V, MIRROR_HALF, MIRROR_Y0, MIRROR_Y1});
            // in order along the wall (a few: picked one by one)
            for (int x = 0; x < holes.size(); x++)
                for (int y = x + 1; y < holes.size(); y++)
                    if (holes.get(y)[0] < holes.get(x)[0]) {
                        float[] t = holes.get(x);
                        holes.set(x, holes.get(y));
                        holes.set(y, t);
                    }
            float lo = across ? -(half + w) : 0f, hi = across ? half + w : deep;
            // where the wall stands across its thickness (v for the front and the back, u for the sides), the inner face
            float t0 = on == ON_FRONT ? 0f : on == ON_BACK ? deep - w : on == ON_LEFT ? -(half + w) : half;
            float inner = on == ON_FRONT ? w : on == ON_BACK ? deep - w : on == ON_LEFT ? -half : half, into = on == ON_FRONT || on == ON_LEFT ? 1f : -1f;
            float from = lo;
            for (int k = 0; k <= holes.size(); k++) {
                float to = k < holes.size() ? holes.get(k)[0] - holes.get(k)[1] : hi;
                if (to > from) piece(in, d, across, t0, w, from, to, f, f + h, wall, true);
                if (k == holes.size()) break;
                float[] o = holes.get(k);
                float a = o[0] - o[1], b = o[0] + o[1];
                if (o[2] > 0f) piece(in, d, across, t0, w, a, b, f, f + o[2], wall, true);
                piece(in, d, across, t0, w, a, b, f + o[3], f + h, wall, false);
                // a window stands shut to her (she cannot climb out of one); a doorway is left to the doors
                if (o[2] > 0f) piece(in, null, across, t0, w, a, b, f, f + h + 1f, wall, true);
                from = b;
            }
            // the panelling low on the inner face, broken by the doorway
            float rail = 1.15f, ph = rail * 0.5f, n = inner + into * 0.015f;
            float[] cuts = across ? new float[] {lo + w, -dh, dh, hi - w} : new float[] {w, deep - w};
            for (int k = 0; k < cuts.length; k += 2) {
                float a = cuts[k], b = cuts[k + 1];
                if (across) in.box(d, (a + b) * 0.5f, f + ph, n, (b - a) * 0.5f, ph, 0.015f, low, DrawList.PAINT);
                else in.box(d, n, f + ph, (a + b) * 0.5f, 0.015f, ph, (b - a) * 0.5f, low, DrawList.PAINT);
            }
        }
        // the doorways' stone frames, inside
        for (int k = 0; k < 2; k++) {
            float iv = k == 0 ? w + 0.03f : deep - w - 0.03f;
            for (int e = -1; e <= 1; e += 2)
                in.box(d, e * (dh + 0.07f), f + Indoors.DOOR_HIGH * 0.5f, iv, 0.07f, Indoors.DOOR_HIGH * 0.5f + 0.07f, 0.03f, 0xD8CDB8, DrawList.STONE);
            in.box(d, 0f, f + Indoors.DOOR_HIGH + 0.07f, iv, dh + 0.14f, 0.07f, 0.03f, 0xD8CDB8, DrawList.STONE);
        }
    }

    /**
     * A piece of one of home's walls: along it from a to b, from y0 to y1, the wall standing at
     * t0 across, w thick; drawn (unless d is null), and, if solid, a thing in her way.
     */
    private static void piece(Indoors in, DrawList d, boolean across, float t0, float w, float a, float b, float y0, float y1, int color, boolean solid) {
        float m = (a + b) * 0.5f, hl = (b - a) * 0.5f, ym = (y0 + y1) * 0.5f, hy = (y1 - y0) * 0.5f, tm = t0 + w * 0.5f;
        if (d != null) {
            if (across) in.box(d, m, ym, tm, hl, hy, w * 0.5f, color, DrawList.PLAIN);
            else in.box(d, tm, ym, m, w * 0.5f, hy, hl, color, DrawList.PLAIN);
        }
        if (!solid || d != null && y0 > Indoors.FLOOR + 0.01f) return;
        if (across) in.solid(a, t0, b, t0 + w, Indoors.FLOOR + in.high + 1f);
        else in.solid(t0, a, t0 + w, b, Indoors.FLOOR + in.high + 1f);
    }

    /**
     * Home, behind its front door: wide as the house is not, for her. A hall down the middle from
     * the front door to the glass door on the yard, warm walls over teal panelling, a floor of
     * boards; on its left wall a great hearth of pale stone, cold, logs laid in it, a marble
     * mantel, candlesticks and a clock on it, the sea in a great frame over it; before it the teal
     * sofa, a low table, two armchairs, a coral rug. Through the doorways on the left the wardrobe
     * (rails of her dresses, black with white aprons, a few in colour; boots; a tall press) and
     * the bedroom behind it (a great bed, its head to the outer wall), the bathroom in its back
     * corner with the mirror that shows her (see bath); on the right, open to the
     * hall, the dining room (a long table, its chairs, a chandelier) and the kitchen behind it
     * (counters along two walls, the stove, the sink under a window, a tall fridge, an island).
     * Windows all round the outer walls, a plant under or beside each, herbs on the sills.
     */
    static Indoors home(float doorX, float doorZ) {
        Indoors in = new Indoors(doorX, doorZ, 0f, -1f, HOME_HALF, HOME_DEEP, 1, 4f, 2);
        in.backDoor = true;
        in.hasLift = false;
        in.home = true;
        in.high = HOME_HIGH;
        in.frameColor = 0xC9A15A;
        in.frameMat = DrawList.GOLD;
        int wall = 0xF1E2C8, low = 0x2F8A86, white = 0xF4EEE2, wood = 0x7A5236, teal = 0x2F8A86, cream = 0xF1E8D4, coral = 0xE0644A;
        DrawList d = in.still();
        homeShell(in, d, wall, low);
        Random rnd = new Random(0x40AEL);
        float f = Indoors.FLOOR, w = Indoors.WALL, half = in.half, deep = in.deep, hall = HOME_HALL, top = f + in.high;
        // the windows, open on the town: frames, bars, sills (see homeShell for the holes in the walls)
        for (float[] k : HOME_WINDOWS) window(in, d, (int) k[0], k[1], k[3], k[4], k[2], white);
        // the floor in parts side by side, none over another (far off they would flicker): boards
        // across the left and the hall, boards in the dining room, tiles in the kitchen
        float fl = 0.15f, kv = HOME_KITCHEN;
        // (the bathroom's corner left out of the boards: it has its tiles, see bath)
        in.box(d, (-half - w + BATH_U1) * 0.5f, f - fl, BATH_V0 * 0.5f, (BATH_U1 + half + w) * 0.5f, fl, BATH_V0 * 0.5f, 0xA8754A, DrawList.WOOD);
        in.box(d, (BATH_U1 + hall) * 0.5f, f - fl, deep * 0.5f, (hall - BATH_U1) * 0.5f, fl, deep * 0.5f, 0xA8754A, DrawList.WOOD);
        in.box(d, (hall + half + w) * 0.5f, f - fl, kv * 0.5f, (half + w - hall) * 0.5f, fl, kv * 0.5f, 0xA8754A, DrawList.WOOD);
        in.box(d, (hall + half + w) * 0.5f, f - fl, (kv + deep) * 0.5f, (half + w - hall) * 0.5f, fl, (deep - kv) * 0.5f, 0xE9E1D2, DrawList.material(DrawList.TILES, 120));
        // the walls between: the hall's left, its two doorways (the wardrobe, the bedroom); the
        // wardrobe's back, a doorway to the bedroom; the kitchen's side on the hall, wide open in
        // the middle; its front on the dining room, a doorway
        float wardDoor = HOME_WARDROBE * 0.5f, bedDoor = deep - 3f, dh = 1.2f;
        partAlongV(in, d, -hall, 0f, deep, new float[] {wardDoor - dh, wardDoor + dh, bedDoor - dh, bedDoor + dh}, wall, low);
        partAlongU(in, d, HOME_WARDROBE, -half, -hall, new float[] {-12f - dh, -12f + dh}, wall, low);
        partAlongV(in, d, hall, HOME_KITCHEN, deep, new float[] {15f, 21f}, wall, low);
        partAlongU(in, d, HOME_KITCHEN, hall, half, new float[] {12f - dh, 12f + dh}, wall, low);
        // lamps under the ceiling: two down the hall, one in each room
        float[][] lamps = {{0f, 6f}, {0f, 18f}, {-12f, 5f}, {-12f, 17f}, {12f, 6f}, {12f, 18f}};
        for (float[] l : lamps) {
            in.box(d, l[0], top - 0.05f, l[1], 0.5f, 0.03f, 0.5f, in.frameColor, in.frameMat);
            in.box(d, l[0], top - 0.1f, l[1], 0.42f, 0.03f, 0.42f, 0xFFE9BE, DrawList.GLOW);
        }

        // ---- the hall: the hearth, the sofa before it ----
        float hv = HEARTH_V, hh = HEARTH_HALF, fu = -hall + PART, bu = fu + 1.5f, open = 3f, openHigh = 3.8f;
        int stone = 0xD8CBB4, soot = 0x221A17;
        // its breast up to the ceiling: the jambs either side of the opening, the block over it;
        // inside, the sooty back and floor, logs laid on irons, cold
        for (int e = -1; e <= 1; e += 2)
            in.box(d, (fu + bu) * 0.5f, f + openHigh * 0.5f, hv + e * (open + hh) * 0.5f, (bu - fu) * 0.5f, openHigh * 0.5f, (hh - open) * 0.5f, stone, DrawList.STONE);
        in.box(d, (fu + bu) * 0.5f, (f + openHigh + top) * 0.5f, hv, (bu - fu) * 0.5f, (top - f - openHigh) * 0.5f, hh, stone, DrawList.STONE);
        in.box(d, fu + 0.12f, f + openHigh * 0.5f, hv, 0.12f, openHigh * 0.5f, open, soot, DrawList.PLAIN);
        in.box(d, (fu + bu) * 0.5f, f + 0.05f, hv, (bu - fu) * 0.5f, 0.02f, open, soot, DrawList.PLAIN);
        for (int e = -1; e <= 1; e += 2)
            in.box(d, bu - 0.4f, f + 0.3f, hv + e * 1.9f, 0.06f, 0.3f, 0.06f, 0x18181A, DrawList.POLISHED);
        for (int k = 0; k < 4; k++)
            in.box(d, fu + 0.85f - (k % 2) * 0.35f, f + 0.3f + (k / 2) * 0.4f, hv + (k % 2 - 0.5f) * 0.5f, 0.2f, 0.18f, 1.8f - (k / 2) * 0.4f, k == 1 ? 0x6A4A30 : 0x5A3A24, DrawList.WOOD);
        // the hearthstone before it; the marble mantel, its candlesticks (unlit), its clock, vases
        in.box(d, bu + 0.6f, f + 0.06f, hv, 0.6f, 0.06f, hh + 0.4f, 0x6A625A, DrawList.STONE);
        float my = f + openHigh + 0.25f, mu = bu + 0.18f;
        in.box(d, mu, my, hv, 0.32f, 0.1f, hh + 0.3f, 0xEDE6DA, DrawList.POLISHED);
        for (int e = -1; e <= 1; e += 2) {
            in.box(d, mu, my + 0.3f, hv + e * 3.4f, 0.06f, 0.2f, 0.06f, in.frameColor, DrawList.GOLD);
            in.box(d, mu, my + 0.65f, hv + e * 3.4f, 0.04f, 0.15f, 0.04f, 0xFAF3E6, DrawList.PLAIN);
            in.box(d, mu, my + 0.3f, hv + e * 4.3f, 0.1f, 0.2f, 0.1f, e < 0 ? 0x2F8A86 : coral, DrawList.POLISHED);
        }
        in.box(d, mu, my + 0.35f, hv, 0.12f, 0.25f, 0.3f, 0x4A3220, DrawList.WOOD);
        in.box(d, mu + 0.13f, my + 0.38f, hv, 0.01f, 0.15f, 0.15f, 0xF4EEE2, DrawList.PLAIN);
        // over it the sea in a great frame: sky, water, a sail
        float pu = bu + 0.03f, py = my + 1.3f;
        in.box(d, pu, py, hv, 0.03f, 0.9f, 2.4f, 0xC9A15A, DrawList.GOLD);
        in.box(d, pu + 0.02f, py + 0.26f, hv, 0.01f, 0.52f, 2.25f, 0xF2C79A, DrawList.PLAIN);
        in.box(d, pu + 0.02f, py - 0.48f, hv, 0.01f, 0.3f, 2.25f, 0x3F7F94, DrawList.PLAIN);
        in.box(d, pu + 0.03f, py - 0.1f, hv - 0.6f, 0.01f, 0.36f, 0.16f, 0xFAF3E6, DrawList.PLAIN);
        in.solid(-hall, hv - hh, bu, hv + hh, top);
        // the rug, the sofa facing the hearth across it, the low table, two armchairs
        float sv = hv, su = 3.2f, sh = Indoors.SOFA_HALF;
        rug(in, d, -1.4f, sv, 4.2f, 4.6f, 0.4f, coral, 0xF1C6A0);
        in.sofaU = su;
        in.sofaV = sv;
        in.sofaFaceU = -1f;
        in.sofaFaceV = 0f;
        in.sofaEyeU = bu + 1.6f;
        in.sofaEyeV = sv - 3.4f;
        in.box(d, su, f + 0.22f, sv, 0.55f, 0.22f, sh, teal, DrawList.GRAIN);
        for (int k = -1; k <= 1; k++)
            in.box(d, su - 0.05f, f + 0.5f, sv + k * sh * 0.66f, 0.48f, 0.07f, sh * 0.32f, cream, DrawList.GRAIN);
        in.box(d, su + 0.48f, f + 0.85f, sv, 0.14f, 0.42f, sh, teal, DrawList.GRAIN);
        for (int k = -1; k <= 1; k += 2)
            in.box(d, su, f + 0.4f, sv + k * (sh + 0.14f), 0.6f, 0.4f, 0.14f, Street.scale(teal, 0.85f), DrawList.GRAIN);
        in.box(d, su + 0.28f, f + 0.82f, sv - sh * 0.6f, 0.07f, 0.22f, 0.28f, coral, DrawList.GRAIN);
        in.box(d, su + 0.28f, f + 0.8f, sv + sh * 0.55f, 0.07f, 0.2f, 0.26f, 0xF6B54A, DrawList.GRAIN);
        in.solid(su - 0.58f, sv - sh - 0.3f, su + 0.62f, sv + sh + 0.3f, f + 0.62f);
        in.box(d, -1.8f, f + 0.42f, sv, 0.7f, 0.05f, 1.1f, wood, DrawList.WOOD);
        for (int a = -1; a <= 1; a += 2)
            for (int b = -1; b <= 1; b += 2) in.box(d, -1.8f + a * 0.6f, f + 0.2f, sv + b * 1.0f, 0.05f, 0.2f, 0.05f, wood, DrawList.WOOD);
        in.box(d, -1.8f, f + 0.6f, sv + 0.4f, 0.1f, 0.14f, 0.1f, 0x2F8A86, DrawList.POLISHED);
        in.solid(-2.5f, sv - 1.1f, -1.1f, sv + 1.1f, f + 0.47f);
        for (int e = -1; e <= 1; e += 2) {
            float av = sv + e * 3.6f, au = -2.2f;
            in.box(d, au, f + 0.25f, av, 0.6f, 0.25f, 0.6f, coral, DrawList.GRAIN);
            in.box(d, au, f + 0.85f, av + e * 0.48f, 0.6f, 0.35f, 0.12f, coral, DrawList.GRAIN);
            in.box(d, au, f + 0.53f, av - e * 0.05f, 0.52f, 0.06f, 0.5f, cream, DrawList.GRAIN);
            in.solid(au - 0.6f, av - 0.6f, au + 0.6f, av + 0.6f, f + 0.6f);
        }
        // the hall's windows either side of each door, a plant under each; palms by the doors
        for (int e = -1; e <= 1; e += 2) {
            plant(in, d, rnd, e * 4.6f, w + 0.75f, 0);
            plant(in, d, rnd, e * 4.6f, deep - w - 0.75f, 0);
            plant(in, d, rnd, e * 2.0f, deep - w - 0.7f, 1);
        }
        // a case of books on the hall's right wall, by the kitchen
        float cu = hall - PART - 0.22f, cv = 22.5f;
        in.box(d, cu, f + 1.6f, cv, 0.2f, 1.6f, 1.2f, 0x6A4A33, DrawList.WOOD);
        int[] spines = {0xE0644A, 0x2F8A86, 0xF6B54A, 0xF1E8D4, 0x3A4660, 0x8A2E2A};
        for (int r = 0; r < 5; r++)
            for (int k = 0; k < 10; k++)
                in.box(d, cu - 0.05f, f + 0.42f + r * 0.6f, cv - 0.95f + k * 0.21f, 0.15f, 0.2f + (k * 7 + r * 3) % 4 * 0.02f, 0.08f,
                        spines[(k + r * 2) % spines.length], DrawList.PLAIN);
        in.solid(cu - 0.22f, cv - 1.25f, hall, cv + 1.25f, top);

        // ---- the wardrobe: rails of dresses along the outer wall, boots, a tall press ----
        float ru = -half + 0.6f, ry = f + 3.1f;
        in.box(d, ru, ry, HOME_WARDROBE * 0.5f, 0.03f, 0.03f, HOME_WARDROBE * 0.5f - 1f, in.frameColor, DrawList.GOLD);
        in.box(d, ru - 0.1f, ry + 0.75f, HOME_WARDROBE * 0.5f, 0.45f, 0.04f, HOME_WARDROBE * 0.5f - 0.8f, wood, DrawList.WOOD);
        int[] dresses = {0x1A1A22, 0x1A1A22, 0x1A1A22, 0x1A1A22, 0x2F8A86, 0x1A1A22, 0x1A1A22, coral, 0x1A1A22, 0x1A1A22, 0xF1E8D4, 0x1A1A22, 0x1A1A22, 0x3A4660};
        int nd = dresses.length;
        for (int k = 0; k < nd; k++) {
            float v = 1.3f + k * (HOME_WARDROBE - 2.6f) / (nd - 1f);
            int c = dresses[k];
            in.box(d, ru, ry - 0.12f, v, 0.02f, 0.1f, 0.2f, 0x8A6A40, DrawList.WOOD);
            in.box(d, ru, ry - 1.0f, v, 0.13f, 0.78f, 0.25f, c, DrawList.GRAIN);
            in.box(d, ru, ry - 1.95f, v, 0.17f, 0.2f, 0.3f, c, DrawList.GRAIN);
            if (c == 0x1A1A22) {
                // the maid's dress: the white apron at its front, the collar
                in.box(d, ru + 0.14f, ry - 1.25f, v, 0.01f, 0.6f, 0.18f, 0xF4EEE2, DrawList.PLAIN);
                in.box(d, ru + 0.12f, ry - 0.28f, v, 0.02f, 0.05f, 0.16f, 0xF4EEE2, DrawList.PLAIN);
            }
        }
        for (int k = 0; k < 4; k++) in.box(d, ru + 0.2f, ry + 0.95f, 1.6f + k * 2.2f, 0.3f, 0.16f, 0.4f, k % 2 == 0 ? coral : cream, DrawList.GRAIN);
        in.solid(-half, 0.8f, -half + 1.0f, HOME_WARDROBE - 0.8f, top);
        // boots in pairs on low shelves along the front wall, either side of its window
        for (int e = -1; e <= 1; e += 2) {
            float c0 = -12f + e * 2.6f;
            in.box(d, c0, f + 0.25f, w + 0.35f, 1.1f, 0.25f, 0.3f, wood, DrawList.WOOD);
            for (int k = 0; k < 3; k++)
                for (int q = 0; q < 2; q++)
                    in.box(d, c0 - 0.75f + k * 0.75f + q * 0.24f, f + 0.7f, w + 0.35f, 0.1f, 0.2f, 0.16f, k == 1 ? 0x8A2E2A : 0x18181A, DrawList.POLISHED);
            in.solid(c0 - 1.1f, w, c0 + 1.1f, w + 0.7f, f + 0.9f);
        }
        plant(in, d, rnd, -14.6f, w + 1.6f, 0);
        // a tall press for hats and gloves on the wall to the bedroom (the mirror that shows her is
        // the bathroom's: behind this wall is the bedroom, no room for a world behind a glass);
        // a round seat in the middle
        float mv = HOME_WARDROBE - PART - 0.35f;
        in.box(d, -9.6f, f + 1.4f, mv, 0.75f, 1.4f, 0.32f, wood, DrawList.WOOD);
        in.box(d, -9.6f, f + 2.86f, mv, 0.82f, 0.06f, 0.36f, in.frameColor, DrawList.GOLD);
        in.box(d, -9.6f, f + 1.4f, mv - 0.33f, 0.01f, 1.3f, 0.01f, 0x4A3020, DrawList.PLAIN);
        for (int e = -1; e <= 1; e += 2) in.box(d, -9.6f + e * 0.1f, f + 1.5f, mv - 0.34f, 0.025f, 0.12f, 0.025f, in.frameColor, DrawList.GOLD);
        in.solid(-10.35f, mv - 0.32f, -8.85f, mv + 0.32f, f + 2.9f);
        in.box(d, -12.6f, f + 0.25f, 5.2f, 0.7f, 0.25f, 0.7f, teal, DrawList.GRAIN);
        in.solid(-13.3f, 4.5f, -11.9f, 5.9f, f + 0.5f);

        // ---- the bedroom: the great bed, its head to the outer wall ----
        float bv = 15.6f, bu0 = -half, bl = 3.8f, bw = 1.6f;
        in.box(d, bu0 + 0.12f, f + 1.05f, bv, 0.12f, 1.05f, bw + 0.25f, teal, DrawList.GRAIN);
        in.box(d, bu0 + bl * 0.5f, f + 0.25f, bv, bl * 0.5f, 0.25f, bw, wood, DrawList.WOOD);
        in.box(d, bu0 + bl * 0.5f + 0.05f, f + 0.6f, bv, bl * 0.5f - 0.1f, 0.12f, bw - 0.08f, cream, DrawList.GRAIN);
        in.box(d, bu0 + bl * 0.62f, f + 0.74f, bv, bl * 0.38f, 0.05f, bw - 0.02f, coral, DrawList.GRAIN);
        for (int e = -1; e <= 1; e += 2) in.box(d, bu0 + 0.65f, f + 0.82f, bv + e * 0.75f, 0.32f, 0.12f, 0.6f, 0xFAF3E6, DrawList.GRAIN);
        in.solid(bu0, bv - bw, bu0 + bl, bv + bw, f + 0.8f);
        for (int e = -1; e <= 1; e += 2) {
            float tv = bv + e * (bw + 0.7f);
            in.box(d, bu0 + 0.55f, f + 0.35f, tv, 0.4f, 0.35f, 0.4f, wood, DrawList.WOOD);
            in.box(d, bu0 + 0.55f, f + 0.85f, tv, 0.04f, 0.15f, 0.04f, in.frameColor, DrawList.GOLD);
            in.box(d, bu0 + 0.55f, f + 1.15f, tv, 0.24f, 0.17f, 0.24f, 0xFFE2B0, DrawList.GLOW);
            in.solid(bu0 + 0.1f, tv - 0.42f, bu0 + 1.0f, tv + 0.42f, f + 0.72f);
        }
        in.box(d, bu0 + bl + 0.55f, f + 0.25f, bv, 0.3f, 0.25f, bw - 0.1f, teal, DrawList.GRAIN);
        in.solid(bu0 + bl + 0.2f, bv - bw, bu0 + bl + 0.9f, bv + bw, f + 0.5f);
        rug(in, d, bu0 + bl * 0.6f, bv, bl * 0.5f + 1.4f, bw + 1.4f, 0.3f, 0x2F8A86, 0x3A4660);
        plant(in, d, rnd, -half + 0.8f, 11.0f, 0);
        plant(in, d, rnd, -9.5f, deep - w - 0.75f, 1);
        plant(in, d, rnd, -9.2f, 11.0f, 0);

        // ---- the dining room: the long table, its chairs, a chandelier ----
        float tu = 12f, tvv = 6f, tl = 2.4f;
        in.box(d, tu, f + 0.85f, tvv, 0.65f, 0.05f, tl, wood, DrawList.WOOD);
        for (int a = -1; a <= 1; a += 2)
            for (int b = -1; b <= 1; b += 2) in.box(d, tu + a * 0.55f, f + 0.42f, tvv + b * (tl - 0.15f), 0.06f, 0.42f, 0.06f, wood, DrawList.WOOD);
        in.solid(tu - 0.65f, tvv - tl, tu + 0.65f, tvv + tl, f + 0.9f);
        for (int a = -1; a <= 1; a += 2)
            for (int k = -1; k <= 1; k++) {
                float cu2 = tu + a * 1.05f, cv2 = tvv + k * 1.5f;
                in.box(d, cu2, f + 0.48f, cv2, 0.26f, 0.04f, 0.26f, wood, DrawList.WOOD);
                in.box(d, cu2 + a * 0.24f, f + 0.95f, cv2, 0.03f, 0.45f, 0.25f, wood, DrawList.WOOD);
                in.box(d, cu2, f + 0.24f, cv2, 0.22f, 0.24f, 0.22f, Street.scale(wood, 0.8f), DrawList.WOOD);
                in.box(d, cu2, f + 0.53f, cv2, 0.24f, 0.02f, 0.24f, teal, DrawList.GRAIN);
            }
        in.box(d, tu, f + 1.0f, tvv, 0.12f, 0.1f, 0.12f, 0xF6B54A, DrawList.POLISHED);
        in.box(d, tu, top - 0.5f, tvv, 0.02f, 0.5f, 0.02f, in.frameColor, DrawList.GOLD);
        in.box(d, tu, top - 1.05f, tvv, 0.7f, 0.04f, 0.7f, in.frameColor, DrawList.GOLD);
        for (int k = 0; k < 6; k++) {
            float a = k * 1.0472f;
            in.box(d, tu + (float) Math.sin(a) * 0.62f, top - 0.9f, tvv + (float) Math.cos(a) * 0.62f, 0.07f, 0.12f, 0.07f, 0xFFE9BE, DrawList.GLOW);
        }
        plant(in, d, rnd, 12f, w + 0.75f, 0);
        plant(in, d, rnd, half - 0.75f, 6f, 1);
        plant(in, d, rnd, half - 0.8f, w + 0.8f, 0);
        plant(in, d, rnd, hall + 0.9f, HOME_KITCHEN - 0.9f, 1);

        // ---- the kitchen: counters along the back and the outer wall, the sink under the window,
        // the stove, the fridge, the island ----
        float ct = f + 1.0f, kd = 0.7f, kb = deep - w - kd, ko = half - kd;
        int front = 0x2F8A86, worktop = 0xEDE6DA, steel = 0xB2BAC0;
        in.box(d, (hall + PART + half) * 0.5f, (f + ct) * 0.5f, kb + kd * 0.5f, (half - hall - PART) * 0.5f, (ct - f) * 0.5f, kd * 0.5f, front, DrawList.PAINT);
        in.box(d, ko + kd * 0.5f, (f + ct) * 0.5f, (HOME_KITCHEN + PART + kb) * 0.5f, kd * 0.5f, (ct - f) * 0.5f, (kb - HOME_KITCHEN - PART) * 0.5f, front, DrawList.PAINT);
        in.box(d, (hall + PART + half) * 0.5f, ct + 0.03f, kb + kd * 0.5f, (half - hall - PART) * 0.5f, 0.03f, kd * 0.5f + 0.03f, worktop, DrawList.POLISHED);
        in.box(d, ko + kd * 0.5f, ct + 0.03f, (HOME_KITCHEN + PART + kb) * 0.5f, kd * 0.5f + 0.03f, 0.03f, (kb - HOME_KITCHEN - PART) * 0.5f, worktop, DrawList.POLISHED);
        for (float u = hall + 0.9f; u < half - 0.5f; u += 0.9f)
            in.box(d, u, f + 0.55f, kb - 0.01f, 0.4f, 0.4f, 0.01f, Street.scale(front, 1.15f), DrawList.PAINT);
        in.solid(hall + PART, kb, half, deep, ct + 0.06f);
        in.solid(ko, HOME_KITCHEN + PART, half, kb, ct + 0.06f);
        // upper cupboards along the back, clear of the window over the sink
        for (int e = -1; e <= 1; e += 2) {
            float uc = 12f + e * 2.6f;
            in.box(d, uc, f + 2.9f, deep - w - 0.22f, 1.3f, 0.5f, 0.22f, cream, DrawList.PAINT);
        }
        in.box(d, 12f, ct + 0.02f, kb + kd * 0.5f, 0.55f, 0.03f, 0.25f, 0x5A6066, DrawList.POLISHED);
        in.box(d, 12f, ct + 0.3f, deep - w - 0.12f, 0.03f, 0.25f, 0.03f, in.frameColor, DrawList.GOLD);
        in.box(d, 12f, ct + 0.52f, deep - w - 0.25f, 0.03f, 0.03f, 0.14f, in.frameColor, DrawList.GOLD);
        for (int k = -1; k <= 1; k += 2) sillPot(in, d, rnd, 12f + k * 0.75f, deep - w - 0.32f, ct + 0.06f);
        // the stove on the outer wall: black top, four rings (cold), the oven's dark glass, a hood over it
        float sv2 = 18f;
        in.box(d, ko + kd * 0.5f, ct + 0.04f, sv2, kd * 0.5f, 0.02f, 0.6f, 0x18181A, DrawList.POLISHED);
        for (int a = -1; a <= 1; a += 2)
            for (int b = -1; b <= 1; b += 2) in.box(d, ko + kd * 0.5f + a * 0.17f, ct + 0.065f, sv2 + b * 0.28f, 0.11f, 0.008f, 0.11f, 0x3A3A3E, DrawList.POLISHED);
        in.box(d, ko - 0.01f, f + 0.5f, sv2, 0.01f, 0.32f, 0.5f, 0x1D2730, DrawList.GLASS);
        in.box(d, ko + 0.3f, f + 3.0f, sv2, 0.4f, 0.4f, 0.7f, steel, DrawList.POLISHED);
        in.box(d, half - 0.15f, f + 4.4f, sv2, 0.15f, 1.0f, 0.3f, steel, DrawList.POLISHED);
        sillPot(in, d, rnd, ko + kd * 0.5f, 21.0f, ct + 0.06f);
        sillPot(in, d, rnd, ko + kd * 0.5f, 21.8f, ct + 0.06f);
        // the tall fridge by the kitchen's door
        in.box(d, half - 0.55f, f + 1.4f, HOME_KITCHEN + PART + 0.75f, 0.55f, 1.4f, 0.72f, 0xEDEFF0, DrawList.POLISHED);
        in.box(d, half - 1.11f, f + 1.6f, HOME_KITCHEN + PART + 0.25f, 0.02f, 0.5f, 0.03f, steel, DrawList.POLISHED);
        in.solid(half - 1.1f, HOME_KITCHEN + PART, half, HOME_KITCHEN + PART + 1.5f, f + 2.8f);
        // the island, its stools on the hall side
        float iu = 11.6f, iv = 18f;
        in.box(d, iu, (f + ct) * 0.5f, iv, 0.6f, (ct - f) * 0.5f, 1.5f, 0x6A4A33, DrawList.WOOD);
        in.box(d, iu, ct + 0.03f, iv, 0.7f, 0.03f, 1.6f, worktop, DrawList.POLISHED);
        in.solid(iu - 0.7f, iv - 1.6f, iu + 0.7f, iv + 1.6f, ct + 0.06f);
        for (int k = -1; k <= 1; k++) {
            in.box(d, iu - 1.15f, f + 0.4f, iv + k * 1.0f, 0.04f, 0.4f, 0.04f, in.frameColor, DrawList.GOLD);
            in.box(d, iu - 1.15f, f + 0.82f, iv + k * 1.0f, 0.22f, 0.04f, 0.22f, coral, DrawList.GRAIN);
        }
        in.box(d, iu, ct + 0.18f, iv - 0.6f, 0.22f, 0.12f, 0.22f, 0xF6B54A, DrawList.POLISHED);
        // ---- the bathroom, and the same turned about its mirror: the world behind the glass ----
        bath(in, d, false, wall, low);
        bath(in, in.mirrored, true, wall, low);
        // outside, over the mirror's back, a panel of the wall's own (drawn while the eye is not in the bathroom)
        in.box(in.cover, -half - w - 0.02f, f + (MIRROR_Y0 + MIRROR_Y1) * 0.5f, MIRROR_V, 0.03f, (MIRROR_Y1 - MIRROR_Y0) * 0.5f + 0.02f, MIRROR_HALF + 0.02f, 0xF1E6CF,
                DrawList.PLAIN);
        in.box(in.cover, -half + 0.02f, f + (MIRROR_Y0 + MIRROR_Y1) * 0.5f, MIRROR_V, 0.02f, (MIRROR_Y1 - MIRROR_Y0) * 0.5f, MIRROR_HALF, 0xBFD6DE, DrawList.GLASS);
        in.done();
        return in;
    }

    // the bathroom, in the bedroom's back corner on the outer wall: across from the outer wall to
    // its wall on the bedroom, in from its wall on the bedroom to the back; its doorway from the
    // bedroom, its middle across, half as wide
    static final float BATH_U1 = -11f, BATH_V0 = 19f, BATH_DOOR_U = -13.3f, BATH_DOOR_HALF = 0.95f;
    // the mirror over the basin, in the outer wall (its inner face the mirror's plane, across):
    // so far in, half as wide, from and to over the floor
    static final float MIRROR_U = -HOME_HALF, MIRROR_V = 20.4f, MIRROR_HALF = 0.75f, MIRROR_Y0 = 1.45f, MIRROR_Y1 = 3.7f;

    /** Whether the eye at (x, z) is in home's bathroom (then the mirror shows the room turned about). */
    static boolean inBath(Indoors in, float x, float z) {
        float u = in.u(x, z), v = in.v(x, z);
        return u > MIRROR_U && u < BATH_U1 - PART && v > BATH_V0 + PART && v < in.deep - Indoors.WALL;
    }

    /** Where her reflection stands for her at (x, z) (x, z into out), turned about the mirror's plane. */
    static void reflected(Indoors in, float x, float z, float[] out) {
        float u = in.u(x, z), v = in.v(x, z), mu = 2f * MIRROR_U - u;
        out[0] = in.wx(mu, v);
        out[1] = in.wz(mu, v);
    }

    // building the bathroom again, turned about the mirror's plane (across): see bath
    private static boolean turned;

    private static float mu(float u) {
        return turned ? 2f * MIRROR_U - u : u;
    }

    /** A box of the bathroom: as it is, or turned about the mirror. */
    private static void bbox(Indoors in, DrawList d, float u, float y, float v, float hu, float hy, float hv, int color, float material) {
        in.box(d, mu(u), y, v, hu, hy, hv, color, material);
    }

    /** A thing in her way in the bathroom: only as it is (the turned one is behind the glass). */
    private static void bsolid(Indoors in, float u0, float v0, float u1, float v1, float top) {
        if (!turned) in.solid(u0, v0, u1, v1, top);
    }

    /**
     * Home's bathroom, into d: turned (the world in the mirror) or as it is. Its walls on the
     * bedroom (a doorway in the one across), white tiles low on them and on the outer wall; its
     * floor of small tiles; the bath along the back wall, water in it, its gold tap; the toilet in
     * the corner; the basin on the outer wall under the mirror, its gold tap; a towel on its rail,
     * a mat, a small plant, a lamp. Turned, it has as well what the room has round it and the
     * mirror would show: the back wall, the ceiling, the wall it stands on (the outer one, turned,
     * is beyond), and through its doorway a glimpse of the bedroom.
     */
    private static void bath(Indoors in, DrawList d, boolean turn, int wall, int low) {
        turned = turn;
        float f = Indoors.FLOOR, w = Indoors.WALL, h = in.high, deep = in.deep, u0 = MIRROR_U, u1 = BATH_U1, v0 = BATH_V0, top = f + h;
        int white = 0xF4F2EC, tile = 0xE6EEF0, gold = 0xC9A15A, water = 0x6FC2CC, coral = 0xE0644A, teal = 0x2F8A86;
        // the floor of small tiles
        // (turned, all starts at the mirror's plane: past it the turned would lie over what is)
        float us = turn ? u0 : u0 - w;
        bbox(in, d, (us + u1) * 0.5f, f - 0.15f, (v0 + deep) * 0.5f, (u1 - us) * 0.5f, 0.15f, (deep - v0) * 0.5f, 0xDCE6E8, DrawList.material(DrawList.TILES, 60));
        // the wall on the bedroom along the bathroom's side (across at u1), and the one across (in at v0) with its doorway
        bbox(in, d, u1, (f + top) * 0.5f, (v0 + deep) * 0.5f, PART, h * 0.5f, (deep - v0) * 0.5f, wall, DrawList.PAINT);
        bsolid(in, u1 - PART, v0, u1 + PART, deep, top + 1f);
        float da = BATH_DOOR_U - BATH_DOOR_HALF, db = BATH_DOOR_U + BATH_DOOR_HALF;
        float[][] runs = {{us, da}, {db, u1 + PART}};
        for (float[] r : runs) {
            bbox(in, d, (r[0] + r[1]) * 0.5f, (f + top) * 0.5f, v0, (r[1] - r[0]) * 0.5f, h * 0.5f, PART, wall, DrawList.PAINT);
            bsolid(in, r[0], v0 - PART, r[1], v0 + PART, top + 1f);
        }
        bbox(in, d, BATH_DOOR_U, (f + DOORWAY_HIGH + top) * 0.5f, v0, BATH_DOOR_HALF, (top - f - DOORWAY_HIGH) * 0.5f, PART, wall, DrawList.PAINT);
        bbox(in, d, BATH_DOOR_U, f + DOORWAY_HIGH, v0, BATH_DOOR_HALF + 0.06f, 0.06f, PART + 0.03f, 0xF4EEE2, DrawList.PLAIN);
        for (float e : new float[] {da, db}) bbox(in, d, e, f + DOORWAY_HIGH * 0.5f, v0, 0.06f, DOORWAY_HIGH * 0.5f, PART + 0.03f, 0xF4EEE2, DrawList.PLAIN);
        // pale glazed panels low on its walls, inside, a teal line over them: the side, the
        // doorway's wall, the back, the outer (round the basin)
        float th = 0.7f, ty = f + th;
        float lineY = f + th * 2f + 0.03f;
        bbox(in, d, u1 - PART - 0.025f, lineY, (v0 + deep - w) * 0.5f, 0.025f, 0.03f, (deep - w - v0 - PART) * 0.5f, teal, DrawList.PAINT);
        for (float[] r : new float[][] {{u0, da}, {db, u1 - PART}})
            bbox(in, d, (r[0] + r[1]) * 0.5f, lineY, v0 + PART + 0.025f, (r[1] - r[0]) * 0.5f, 0.03f, 0.025f, teal, DrawList.PAINT);
        bbox(in, d, (u0 + u1 - PART) * 0.5f, lineY, deep - w - 0.025f, (u1 - PART - u0) * 0.5f, 0.03f, 0.025f, teal, DrawList.PAINT);
        bbox(in, d, u0 + 0.04f, lineY, (v0 + PART + deep - w) * 0.5f, 0.025f, 0.03f, (deep - w - v0 - PART) * 0.5f, teal, DrawList.PAINT);
        bbox(in, d, u1 - PART - 0.02f, ty, (v0 + deep - w) * 0.5f, 0.02f, th, (deep - w - v0 - PART) * 0.5f, tile, DrawList.POLISHED);
        for (float[] r : new float[][] {{u0, da}, {db, u1 - PART}})
            bbox(in, d, (r[0] + r[1]) * 0.5f, ty, v0 + PART + 0.02f, (r[1] - r[0]) * 0.5f, th, 0.02f, tile, DrawList.POLISHED);
        bbox(in, d, (u0 + u1 - PART) * 0.5f, ty, deep - w - 0.02f, (u1 - PART - u0) * 0.5f, th, 0.02f, tile, DrawList.POLISHED);
        bbox(in, d, u0 + 0.035f, ty, (v0 + PART + deep - w) * 0.5f, 0.02f, th, (deep - w - v0 - PART) * 0.5f, tile, DrawList.POLISHED);
        // the bath along the back wall, water in it, its tap
        float bu = -12.6f, bvv = deep - w - 0.5f;
        bbox(in, d, bu, f + 0.33f, bvv, 1.25f, 0.33f, 0.48f, white, DrawList.POLISHED);
        bbox(in, d, bu, f + 0.6f, bvv, 1.1f, 0.04f, 0.36f, water, DrawList.POLISHED);
        bbox(in, d, bu + 0.9f, f + 0.85f, bvv + 0.4f, 0.04f, 0.18f, 0.04f, gold, DrawList.GOLD);
        bbox(in, d, bu + 0.9f, f + 1.0f, bvv + 0.28f, 0.04f, 0.04f, 0.14f, gold, DrawList.GOLD);
        bsolid(in, bu - 1.25f, bvv - 0.48f, bu + 1.25f, bvv + 0.48f, f + 0.66f);
        // the toilet in the corner by the outer wall, facing across
        float tu = u0 + 0.55f, tv = deep - w - 0.6f;
        bbox(in, d, tu, f + 0.22f, tv, 0.26f, 0.22f, 0.2f, white, DrawList.POLISHED);
        bbox(in, d, tu + 0.08f, f + 0.47f, tv, 0.34f, 0.04f, 0.26f, white, DrawList.POLISHED);
        bbox(in, d, u0 + 0.16f, f + 0.75f, tv, 0.13f, 0.3f, 0.3f, white, DrawList.POLISHED);
        bsolid(in, u0, tv - 0.32f, tu + 0.42f, tv + 0.32f, f + 0.55f);
        // the basin on the outer wall under the mirror: its cupboard, its top, the bowl, the tap
        float sv = MIRROR_V, su = u0 + 0.3f;
        bbox(in, d, su, f + 0.42f, sv, 0.3f, 0.42f, 0.65f, teal, DrawList.PAINT);
        bbox(in, d, su + 0.02f, f + 0.87f, sv, 0.32f, 0.03f, 0.68f, white, DrawList.POLISHED);
        bbox(in, d, su + 0.04f, f + 0.88f, sv, 0.2f, 0.025f, 0.3f, 0xB8C8CC, DrawList.POLISHED);
        bbox(in, d, u0 + 0.08f, f + 1.02f, sv, 0.04f, 0.12f, 0.04f, gold, DrawList.GOLD);
        bbox(in, d, u0 + 0.16f, f + 1.12f, sv, 0.1f, 0.03f, 0.03f, gold, DrawList.GOLD);
        bsolid(in, u0, sv - 0.68f, u0 + 0.62f, sv + 0.68f, f + 0.9f);
        // the mirror's frame round the hole in the outer wall, inside
        float my = f + (MIRROR_Y0 + MIRROR_Y1) * 0.5f, mh = (MIRROR_Y1 - MIRROR_Y0) * 0.5f;
        if (!turn) {
            for (int e = -1; e <= 1; e += 2) bbox(in, d, u0 + 0.03f, my, sv + e * (MIRROR_HALF + 0.06f), 0.03f, mh + 0.12f, 0.06f, gold, DrawList.GOLD);
            for (int e = -1; e <= 1; e += 2) bbox(in, d, u0 + 0.03f, my + e * (mh + 0.06f), sv, 0.03f, 0.06f, MIRROR_HALF + 0.12f, gold, DrawList.GOLD);
        }
        // a towel on its rail on the side wall, the mat before the bath, a small plant, the lamp
        bbox(in, d, u1 - PART - 0.08f, f + 1.6f, 20.6f, 0.03f, 0.03f, 0.55f, gold, DrawList.GOLD);
        bbox(in, d, u1 - PART - 0.1f, f + 1.25f, 20.6f, 0.04f, 0.38f, 0.45f, coral, DrawList.GRAIN);
        bbox(in, d, bu, f + 0.02f, bvv - 1.05f, 0.9f, 0.02f, 0.45f, coral, DrawList.GRAIN);
        bbox(in, d, u1 - PART - 0.45f, f + 0.25f, v0 + PART + 0.5f, 0.25f, 0.25f, 0.25f, 0xB0613E, DrawList.STONE);
        in.ball(d, mu(u1 - PART - 0.45f), f + 0.8f, v0 + PART + 0.5f, 0.38f, 0x4F7A3A, DrawList.MATTE);
        bsolid(in, u1 - PART - 0.75f, v0 + PART + 0.2f, u1 - PART - 0.15f, v0 + PART + 0.8f, f + 1.1f);
        float lu = (u0 + u1) * 0.5f, lv = (v0 + deep) * 0.5f;
        bbox(in, d, lu, top - 0.05f, lv, 0.36f, 0.03f, 0.36f, gold, DrawList.GOLD);
        bbox(in, d, lu, top - 0.1f, lv, 0.3f, 0.03f, 0.3f, 0xFFE9BE, DrawList.GLOW);
        if (turn) {
            // what the room has round the bathroom that the mirror shows: the back wall, the ceiling,
            // the outer wall turned (beyond), and through the doorway the bedroom's boards and its wall
            // (the bedroom so far across as it shows through the doorway at a slant, its far wall)
            float ue = -10f, gv = v0 - 4f, ce = u1 + PART;
            bbox(in, d, (u0 + ce) * 0.5f, (f + top) * 0.5f, deep - w * 0.5f, (ce - u0) * 0.5f, h * 0.5f, w * 0.5f, wall, DrawList.PLAIN);
            bbox(in, d, (u0 + ce) * 0.5f, top + 0.15f, (v0 + deep) * 0.5f, (ce - u0) * 0.5f, 0.15f, (deep - v0) * 0.5f, Street.scale(wall, 1.04f), DrawList.PLAIN);
            bbox(in, d, (u0 + ue) * 0.5f, top + 0.15f, (gv + v0) * 0.5f, (ue - u0) * 0.5f, 0.15f, (v0 - gv) * 0.5f, Street.scale(wall, 1.04f), DrawList.PLAIN);
            bbox(in, d, (u0 + ue) * 0.5f, f - 0.15f, (gv + v0) * 0.5f, (ue - u0) * 0.5f, 0.15f, (v0 - gv) * 0.5f - PART, 0xA8754A, DrawList.WOOD);
            bbox(in, d, (u0 + ue) * 0.5f, (f + top) * 0.5f, gv, (ue - u0) * 0.5f, h * 0.5f, 0.1f, wall, DrawList.PAINT);
            bbox(in, d, (u0 + ue) * 0.5f, f + 0.55f, gv + 0.12f, (ue - u0) * 0.5f, 0.55f, 0.02f, low, DrawList.PAINT);
            bbox(in, d, ue, (f + top) * 0.5f, (gv + v0) * 0.5f, 0.1f, h * 0.5f, (v0 - gv) * 0.5f, wall, DrawList.PAINT);
        }
        turned = false;
    }

    /**
     * A wall between rooms in home, along the room at u, from v0 to v1, with doorways (pairs of
     * from and to along it): its lengths, the panelling low on both its faces, a lintel over each
     * doorway up to the ceiling, the doorways' frames.
     */
    private static void partAlongV(Indoors in, DrawList d, float u, float v0, float v1, float[] gaps, int wall, int low) {
        float f = Indoors.FLOOR, top = f + in.high, from = v0;
        for (int k = 0; k <= gaps.length; k += 2) {
            float to = k < gaps.length ? gaps[k] : v1;
            if (to > from) {
                in.box(d, u, (f + top) * 0.5f, (from + to) * 0.5f, PART, in.high * 0.5f, (to - from) * 0.5f, wall, DrawList.PAINT);
                in.box(d, u, f + 0.55f, (from + to) * 0.5f, PART + 0.015f, 0.55f, (to - from) * 0.5f, low, DrawList.PAINT);
                in.solid(u - PART, from, u + PART, to, top + 1f);
            }
            if (k < gaps.length) {
                float a = gaps[k], b = gaps[k + 1];
                in.box(d, u, (f + DOORWAY_HIGH + top) * 0.5f, (a + b) * 0.5f, PART, (top - f - DOORWAY_HIGH) * 0.5f, (b - a) * 0.5f, wall, DrawList.PAINT);
                in.box(d, u, f + DOORWAY_HIGH, (a + b) * 0.5f, PART + 0.03f, 0.06f, (b - a) * 0.5f + 0.06f, 0xF4EEE2, DrawList.PLAIN);
                for (float e : new float[] {a, b}) in.box(d, u, f + DOORWAY_HIGH * 0.5f, e, PART + 0.03f, DOORWAY_HIGH * 0.5f, 0.06f, 0xF4EEE2, DrawList.PLAIN);
                from = b;
            }
        }
    }

    /** The same, a wall across the room at v, from u0 to u1. */
    private static void partAlongU(Indoors in, DrawList d, float v, float u0, float u1, float[] gaps, int wall, int low) {
        float f = Indoors.FLOOR, top = f + in.high, from = u0;
        for (int k = 0; k <= gaps.length; k += 2) {
            float to = k < gaps.length ? gaps[k] : u1;
            if (to > from) {
                in.box(d, (from + to) * 0.5f, (f + top) * 0.5f, v, (to - from) * 0.5f, in.high * 0.5f, PART, wall, DrawList.PAINT);
                in.box(d, (from + to) * 0.5f, f + 0.55f, v, (to - from) * 0.5f, 0.55f, PART + 0.015f, low, DrawList.PAINT);
                in.solid(from, v - PART, to, v + PART, top + 1f);
            }
            if (k < gaps.length) {
                float a = gaps[k], b = gaps[k + 1];
                in.box(d, (a + b) * 0.5f, (f + DOORWAY_HIGH + top) * 0.5f, v, (b - a) * 0.5f, (top - f - DOORWAY_HIGH) * 0.5f, PART, wall, DrawList.PAINT);
                in.box(d, (a + b) * 0.5f, f + DOORWAY_HIGH, v, (b - a) * 0.5f + 0.06f, 0.06f, PART + 0.03f, 0xF4EEE2, DrawList.PLAIN);
                for (float e : new float[] {a, b}) in.box(d, e, f + DOORWAY_HIGH * 0.5f, v, 0.06f, DOORWAY_HIGH * 0.5f, PART + 0.03f, 0xF4EEE2, DrawList.PLAIN);
                from = b;
            }
        }
    }

    /**
     * A window on one of home's walls, open on the town, its middle so far along the wall, from y0
     * to y1 over the floor, half as wide: its white frame round the hole on the inner face, the
     * bars across it in the middle of the wall, the sill.
     */
    private static void window(Indoors in, DrawList d, int on, float at, float y0, float y1, float hw, int frame) {
        float f = Indoors.FLOOR, w = Indoors.WALL, yc = f + (y0 + y1) * 0.5f, hy = (y1 - y0) * 0.5f;
        boolean across = on == ON_FRONT || on == ON_BACK;
        float face = on == ON_FRONT ? w : on == ON_BACK ? in.deep - w : on == ON_LEFT ? -in.half : in.half;
        float into = on == ON_FRONT || on == ON_LEFT ? 1f : -1f, mid = face - into * w * 0.5f;
        float[][] parts = {
            // across the wall (offset into the room from its inner face), half thick, along, half along, y, half high
            {0.03f, 0.03f, at - hw - 0.06f, 0.06f, yc, hy + 0.12f},
            {0.03f, 0.03f, at + hw + 0.06f, 0.06f, yc, hy + 0.12f},
            {0.03f, 0.03f, at, hw + 0.12f, f + y1 + 0.06f, 0.06f},
            {0.16f, 0.16f, at, hw + 0.2f, f + y0 - 0.04f, 0.04f},
        };
        for (float[] p : parts) {
            float n = face + into * p[0];
            if (across) in.box(d, p[2], p[4], n, p[3], p[5], p[1], frame, DrawList.PLAIN);
            else in.box(d, n, p[4], p[2], p[1], p[5], p[3], frame, DrawList.PLAIN);
        }
        // the bars: one up the middle, one across a little over it
        if (across) {
            in.box(d, at, yc, mid, 0.04f, hy, 0.03f, frame, DrawList.PLAIN);
            in.box(d, at, yc + hy * 0.2f, mid, hw, 0.04f, 0.03f, frame, DrawList.PLAIN);
        } else {
            in.box(d, mid, yc, at, 0.03f, hy, 0.04f, frame, DrawList.PLAIN);
            in.box(d, mid, yc + hy * 0.2f, at, 0.03f, 0.04f, hw, frame, DrawList.PLAIN);
        }
    }

    /** A plant in a clay pot on the floor at (u, v): a round bush (0), or a tall one in tiers (1). */
    private static void plant(Indoors in, DrawList d, Random rnd, float u, float v, int kind) {
        float f = Indoors.FLOOR;
        int green = rnd.nextBoolean() ? 0x4F7A3A : 0x3E6B48;
        in.box(d, u, f + 0.32f, v, 0.32f, 0.32f, 0.32f, 0xB0613E, DrawList.STONE);
        in.box(d, u, f + 0.66f, v, 0.35f, 0.03f, 0.35f, 0x9A5234, DrawList.STONE);
        if (kind == 0) in.ball(d, u, f + 1.25f, v, 0.6f + rnd.nextFloat() * 0.15f, green, DrawList.MATTE);
        else {
            in.box(d, u, f + 1.5f, v, 0.05f, 0.85f, 0.05f, 0x6A4A30, DrawList.WOOD);
            for (int k = 0; k < 3; k++)
                in.ball(d, u + (k - 1) * 0.12f, f + 1.4f + k * 0.65f, v + (k % 2) * 0.1f, 0.55f - k * 0.1f, green, DrawList.MATTE);
        }
        in.solid(u - 0.36f, v - 0.36f, u + 0.36f, v + 0.36f, f + 1.6f);
    }

    /**
     * A rug on the floor at (u, v), half as long and wide, its border so wide round its middle: in
     * pieces side by side, a little thick, so that far off it does not flicker against the floor.
     */
    private static void rug(Indoors in, DrawList d, float u, float v, float hu, float hv, float b, int edge, int middle) {
        float y = Indoors.FLOOR + 0.04f, t = 0.04f;
        in.box(d, u, y, v, hu - b, t, hv - b, middle, DrawList.GRAIN);
        for (int e = -1; e <= 1; e += 2) {
            in.box(d, u, y, v + e * (hv - b * 0.5f), hu, t, b * 0.5f, edge, DrawList.GRAIN);
            in.box(d, u + e * (hu - b * 0.5f), y, v, b * 0.5f, t, hv - b, edge, DrawList.GRAIN);
        }
    }

    /** Herbs in a little pot on a sill or a worktop at (u, v), its foot at y. */
    private static void sillPot(Indoors in, DrawList d, Random rnd, float u, float v, float y) {
        in.box(d, u, y + 0.1f, v, 0.1f, 0.1f, 0.1f, 0xB0613E, DrawList.STONE);
        in.ball(d, u, y + 0.3f, v, 0.17f + rnd.nextFloat() * 0.05f, rnd.nextBoolean() ? 0x5E9A44 : 0x4F7A3A, DrawList.MATTE);
    }

    /**
     * The old house's flat, home's room before home moved, behind its front door; a brum lives in
     * it now, on the sofa (drawn as the room goes on, see World). Its room: warm walls over teal panelling, a floor of boards, a
     * coral rug; a back door of glass on the yard, so the room is a way through from the street
     * to the yard as the house is from outside; against one side wall, wide enough for her, a
     * teal sofa with cream cushions, a lamp on a little table at either end, a picture of the sea
     * over it; a shelf of books on the other side wall, past it the winding stair up to the hall
     * behind the balcony; a plant in the other corner by the back door.
     */
    static Indoors oldFlat(float doorX, float doorZ) {
        Indoors in = new Indoors(doorX, doorZ, 0f, -1f, 4.8f, 8.6f, 1, 4f, 2);
        in.backDoor = true;
        in.hasLift = false;
        in.oldFlat = true;
        in.frameColor = 0xC9A15A;
        in.frameMat = DrawList.GOLD;
        int wall = 0xF1E2C8, low = 0x2F8A86;
        shell(in, 0xD9B48A, false, wall, low, DrawList.PAINT);
        DrawList d = in.still();
        float f = Indoors.FLOOR, w = Indoors.WALL, half = in.half, deep = in.deep;
        // boards over the tiles, and the rug
        in.box(d, 0f, f + 0.004f, deep * 0.5f, half, 0.004f, deep * 0.5f - w, 0xA8754A, DrawList.WOOD);
        in.box(d, 0f, f + 0.01f, deep * 0.5f, 2.4f, 0.006f, 1.9f, 0xE0644A, DrawList.GRAIN);
        in.box(d, 0f, f + 0.012f, deep * 0.5f, 2.0f, 0.006f, 1.5f, 0xF1C6A0, DrawList.GRAIN);
        lamps(in, 2);
        // the sofa, against the side wall across (+u), facing the shelf of books: its base, the
        // seat cushions, the back, the arms
        float sv = deep * 0.5f, su = half - 0.62f, sh = Indoors.SOFA_HALF;
        in.sofaU = su;
        in.sofaV = sv;
        in.sofaFaceU = -1f;
        in.sofaFaceV = 0f;
        in.sofaEyeU = -(half - 1.3f);
        in.sofaEyeV = sv - 2.0f;
        int teal = 0x2F8A86, cream = 0xF1E8D4;
        in.box(d, su, f + 0.22f, sv, 0.55f, 0.22f, sh, teal, DrawList.GRAIN);
        for (int k = -1; k <= 1; k++)
            in.box(d, su - 0.05f, f + 0.5f, sv + k * sh * 0.66f, 0.48f, 0.07f, sh * 0.32f, cream, DrawList.GRAIN);
        in.box(d, half - 0.14f, f + 0.85f, sv, 0.14f, 0.42f, sh, teal, DrawList.GRAIN);
        for (int k = -1; k <= 1; k += 2)
            in.box(d, su, f + 0.4f, sv + k * (sh + 0.14f), 0.6f, 0.4f, 0.14f, Street.scale(teal, 0.85f), DrawList.GRAIN);
        in.box(d, half - 0.34f, f + 0.82f, sv - sh * 0.6f, 0.07f, 0.22f, 0.28f, 0xE0644A, DrawList.GRAIN);
        in.box(d, half - 0.34f, f + 0.8f, sv + sh * 0.55f, 0.07f, 0.2f, 0.26f, 0xF6B54A, DrawList.GRAIN);
        in.solid(half - 1.2f, sv - sh - 0.3f, half, sv + sh + 0.3f, f + 0.62f);
        // the little tables and their lamps
        for (int k = -1; k <= 1; k += 2) {
            float tv = sv + k * (sh + 0.75f);
            in.box(d, su, f + 0.3f, tv, 0.3f, 0.3f, 0.3f, 0x7A5236, DrawList.WOOD);
            in.box(d, su, f + 0.72f, tv, 0.04f, 0.12f, 0.04f, 0xC9A15A, DrawList.GOLD);
            in.box(d, su, f + 0.98f, tv, 0.2f, 0.14f, 0.2f, 0xFFE2B0, DrawList.GLOW);
            in.solid(su - 0.32f, tv - 0.32f, su + 0.32f, tv + 0.32f, f + 0.62f);
        }
        // over the sofa, the sea in a frame: sky, water, a sail
        float pu = half - 0.03f, py = f + 2.45f;
        in.box(d, pu, py, sv, 0.02f, 0.6f, 1.1f, 0x4A3220, DrawList.WOOD);
        in.box(d, pu - 0.02f, py + 0.18f, sv, 0.01f, 0.34f, 1.0f, 0xF2C79A, DrawList.PLAIN);
        in.box(d, pu - 0.02f, py - 0.3f, sv, 0.01f, 0.2f, 1.0f, 0x3F7F94, DrawList.PLAIN);
        in.box(d, pu - 0.03f, py - 0.05f, sv - 0.3f, 0.01f, 0.24f, 0.1f, 0xFAF3E6, DrawList.PLAIN);
        // a shelf of books along the other side wall
        float bu = -(half - 0.22f), bv = deep * 0.5f;
        in.box(d, bu, f + 1.1f, bv, 0.2f, 1.1f, 1.1f, 0x6A4A33, DrawList.WOOD);
        int[] spines = {0xE0644A, 0x2F8A86, 0xF6B54A, 0xF1E8D4, 0x3A4660, 0x8A2E2A};
        for (int r = 0; r < 3; r++)
            for (int k = 0; k < 9; k++)
                in.box(d, bu + 0.05f, f + 0.42f + r * 0.62f, bv - 0.85f + k * 0.21f, 0.15f, 0.2f + (k * 7 + r * 3) % 4 * 0.02f, 0.08f,
                        spines[(k + r * 2) % spines.length], DrawList.PLAIN);
        in.solid(-half, bv - 1.15f, -(half - 0.45f), bv + 1.15f, f + 4f);
        Random rnd = new Random(0x40AEL);
        // a plant in the corner by the back door
        // (but for the winding stair's corner)
        piece(in, rnd, PLANT, 1, deep - w - 0.6f, low);
        Winder.flat(in, d);
        in.done();
        return in;
    }

    /**
     * The hall no one knows of, behind the door of home's balcony on the fifth storey: dark green
     * walls railed in gold, a dark floor, a red runner to the end wall; on that wall, on a dark
     * board under lamps, the golden mallet; along each side, shelves of golden things won (little
     * gold figures on stands, cups), and over them gold discs in frames.
     */
    // the lobby: half across, deep, high; where its counter stands (along, half across); where
    // she stands at it to be given the box
    /** The lobby's lift down to the collider hall: so far in from its door. */
    static final float LOBBY_LIFT_V = 13f;
    static final float LOBBY_HALF = 11f, LOBBY_DEEP = 22f, LOBBY_HIGH = 7f, COUNTER_V = 15f, COUNTER_HALF = 4.2f, AT_COUNTER = 1.3f;

    /**
     * The laboratory's lobby, behind its door at the stem's foot: a floor of pale stone, a
     * turquoise runner from the door to the long white counter across the hall, a band of light
     * along the counter's front; behind it, on the end wall, the name lit large and a wall of dark
     * glass with the town's streets in light on it; round pillars, benches along the side walls, a
     * glass case with the navigator in it, plants. Its people (brums at work, waiting, coming and
     * going, the one at the counter) are drawn as it goes on (see LabTop). With a lift, in the
     * left-hand wall between the benches and the glass case: down to the collider hall.
     */
    static Indoors lobby(float doorX, float doorZ, boolean lift) {
        Indoors in = new Indoors(doorX, doorZ, 0f, -1f, LOBBY_HALF, LOBBY_DEEP, -1, LOBBY_LIFT_V, 1);
        in.backDoor = false;
        in.hasLift = lift;
        in.lobby = true;
        in.high = LOBBY_HIGH;
        in.frameColor = 0x7FB8B0;
        in.frameMat = DrawList.POLISHED;
        int stone = 0xDCD8CE, wall = 0xE9E6DE, low = 0x2F6E6A, teal = 0x2E9C9A, neon = 0x7FF6E8, white = 0xF4F2EC;
        shell(in, stone, true, wall, low, DrawList.PAINT);
        DrawList d = in.still();
        float f = Indoors.FLOOR, w = Indoors.WALL, half = in.half, deep = in.deep, top = f + in.high;
        // the runner from the door to the counter
        in.box(d, 0f, f + 0.006f, (COUNTER_V - 1f) * 0.5f + 0.4f, 1.3f, 0.006f, (COUNTER_V - 1f) * 0.5f - 0.4f, teal, DrawList.GRAIN);
        // round pillars, two rows
        for (int e = -1; e <= 1; e += 2)
            for (float v = 6f; v < 15f; v += 8f) {
                in.box(d, e * 6.5f, f + in.high * 0.5f, v, 0.5f, in.high * 0.5f, 0.5f, white, DrawList.STONE);
                in.box(d, e * 6.5f, f + in.high * 0.5f, v, 0.35f, in.high * 0.5f, 0.6f, white, DrawList.STONE);
                in.box(d, e * 6.5f, f + in.high * 0.5f, v, 0.6f, in.high * 0.5f, 0.35f, white, DrawList.STONE);
                in.solid(e * 6.5f - 0.6f, v - 0.6f, e * 6.5f + 0.6f, v + 0.6f, f + in.high);
            }
        // the counter across the hall: white, its top pale, a band of light down its front
        float cv = COUNTER_V, ch = 1.1f;
        in.box(d, 0f, f + ch * 0.5f, cv, COUNTER_HALF, ch * 0.5f, 0.45f, white, DrawList.PLAIN);
        in.box(d, 0f, f + ch + 0.03f, cv, COUNTER_HALF + 0.1f, 0.03f, 0.55f, 0xC9C3B6, DrawList.POLISHED);
        in.box(d, 0f, f + 0.55f, cv - 0.47f, COUNTER_HALF - 0.2f, 0.06f, 0.02f, neon, DrawList.GLOW);
        in.solid(-COUNTER_HALF, cv - 0.5f, COUNTER_HALF, cv + 0.5f, f + ch + 0.1f);
        // a screen on the counter, toward the clerk
        in.box(d, 2.2f, f + ch + 0.3f, cv + 0.15f, 0.45f, 0.28f, 0.03f, 0x1D2730, DrawList.GLASS);
        // the end wall: the name lit, large; under it a wall of dark glass, the town's streets lit on it
        float ev = deep - w - 0.05f;
        in.box(d, 0f, f + 2.6f, ev, 7f, 2.1f, 0.04f, 0x16232A, DrawList.GLASS);
        for (int k = -6; k <= 6; k++) in.box(d, k * 1.05f, f + 2.6f, ev - 0.03f, 0.025f, 2f, 0.01f, 0x3F8FB0, DrawList.GLOW);
        for (int k = -3; k <= 3; k++) in.box(d, 0f, f + 2.6f + k * 0.62f, ev - 0.03f, 6.9f, 0.025f, 0.01f, 0x3F8FB0, DrawList.GLOW);
        in.box(d, -1.2f, f + 2.3f, ev - 0.04f, 3.2f, 0.05f, 0.01f, 0x4FD3F2, DrawList.GLOW);
        in.box(d, 2f, f + 3.2f, ev - 0.04f, 0.05f, 0.95f, 0.01f, 0x4FD3F2, DrawList.GLOW);
        String word = "LAB INC.";
        float dot = 0.16f, across = word.length() * 6f * dot - dot;
        for (int k = 0; k < word.length(); k++) {
            int g = Mountain.glyph(word.charAt(k));
            for (int row = 0; row < 7; row++)
                for (int col = 0; col < 5; col++)
                    if (Mountain.lit(g, row, col))
                        in.box(d, across * 0.5f - (k * 6 + col) * dot - dot * 0.5f, top - 1.2f - row * dot, ev - 0.03f, dot * 0.42f, dot * 0.42f, 0.03f, neon, DrawList.GLOW);
        }
        // benches along the side walls
        for (int e = -1; e <= 1; e += 2)
            for (float v = 4f; v < 11f; v += 5f) {
                float bu = e * (half - 0.6f);
                in.box(d, bu, f + 0.45f, v, 0.4f, 0.06f, 1.6f, 0x7A5236, DrawList.WOOD);
                in.box(d, bu, f + 0.2f, v, 0.32f, 0.2f, 1.4f, 0x4A4E54, DrawList.POLISHED);
                in.solid(bu - 0.45f, v - 1.65f, bu + 0.45f, v + 1.65f, f + 0.5f);
            }
        // the glass case with the navigator in it, by the left of the counter
        float gu = -8f, gv = 17f;
        in.box(d, gu, f + 0.5f, gv, 0.7f, 0.5f, 0.7f, white, DrawList.PLAIN);
        in.box(d, gu, f + 1.45f, gv, 0.66f, 0.45f, 0.66f, 0x9FD8E0, DrawList.GLASS);
        in.box(d, gu, f + 1.2f, gv, 0.22f, 0.14f, 0.03f, 0x23282E, DrawList.PLAIN);
        in.box(d, gu, f + 1.2f, gv - 0.035f, 0.18f, 0.11f, 0.01f, 0x4FD3F2, DrawList.GLOW);
        in.solid(gu - 0.75f, gv - 0.75f, gu + 0.75f, gv + 0.75f, f + 2f);
        // plants by the door and by the end wall
        Random rnd = new Random(0x10BBL);
        piece(in, rnd, PLANT, -1, 1.4f, low);
        piece(in, rnd, PLANT, 1, 1.4f, low);
        piece(in, rnd, PLANT, -1, deep - w - 0.8f, low);
        piece(in, rnd, PLANT, 1, deep - w - 0.8f, low);
        lamps(in, 4);
        if (lift) cabin(in);
        in.deskU = 0f;
        in.deskV = cv - 0.5f - AT_COUNTER;
        in.done();
        return in;
    }

    // ---- the archive: in at its door on the garden, a foyer the width of the house, a corridor
    // straight on with rooms off it either side, and at its end the duty room: a counter across it,
    // the clerk on duty behind it who takes in what is brought, shelves of boxes to the ceiling ----
    static final float AR_HALF = 10f, AR_DEEP = 42f, AR_HIGH = 4.4f;
    // the foyer's depth; the corridor's half width, where it ends; the rooms off it, each so long
    // along it, its door in the middle, so wide
    static final float AR_FOYER = 12f, AR_HALL = 2.2f, AR_HALL_END = 34f, AR_ROOM = 5.5f, AR_DOOR = 0.75f;
    // the duty room: half its width; the counter across it, its half width; where the clerk sits
    static final float AR_DUTY_HALF = 6f, AR_COUNTER_V = 37.6f, AR_COUNTER_HALF = 3.2f, AR_CLERK_V = 39f;
    // which rooms have someone at the desk (left side, then right), and which way their doors are
    private static final boolean[] AR_MANNED = {true, false, true, true, false, true, true, false};
    /** Who they are, of the town's people: none of them anyone with a name of their own elsewhere. */
    private static final int[] AR_WHO = {2, 0, 19, 21, 0, 26, 33, 0};
    /** David, the clerk on duty: grey at the temples, a moustache. */
    static final int DAVID = 31;

    // the stock: half its width, its depth, its height; the racks across it, how far in, how thick;
    // where the console's room begins, half its doorway; the console, so far in
    static final float ST_HALF = 9f, ST_DEEP = 30f, ST_HIGH = 6f, ST_ROW = 1.6f, ST_ROOM = 23.5f, ST_ROOM_DOOR = 1.4f, ST_CONSOLE_V = 27.6f;
    static final float[] ST_ROWS = {10f, 15.2f, 20.4f};
    /** How wide the way round the end of each rack is, and how high the racks are kept against her. */
    static final float ST_GAP = 3.4f, ST_KEEP = 3.6f;

    /**
     * The stock behind the factory's gate, its front on the street at (doorX, doorZ) facing south:
     * concrete under hanging lamps, yellow lines down the ways; three racks across it from alternate
     * walls, built up of what a stock holds (cardboard boxes in stacks, crates of planks, metal drums
     * on pallets, sheets of glass), the way round the end of each shut by crates left standing in it;
     * at the back a room behind a wall of glass over a low wall, its doorway in the middle, and in it
     * the console: a desk of buttons under two screens, a chair before it.
     */
    static Indoors stock(float doorX, float doorZ, boolean factory) {
        Indoors in = new Indoors(doorX, doorZ, 0f, -1f, ST_HALF, ST_DEEP, 1, 4f, 1);
        in.backDoor = false;
        in.hasLift = false;
        in.stock = true;
        in.stockFactory = factory;
        in.high = ST_HIGH;
        in.frameColor = 0x2A2C30;
        in.frameMat = DrawList.PLAIN;
        in.consoleU = 0f;
        in.consoleV = ST_CONSOLE_V;
        int wall = factory ? 0xB9A894 : 0xB6BEC0, low = 0x5E6064, concrete = 0x8C8A84;
        noFloor = true;
        shell(in, concrete, false, wall, low, DrawList.PAINT);
        noFloor = false;
        DrawList d = in.still();
        float f = Indoors.FLOOR, half = in.half, top = f + ST_HIGH;
        // the floor: plain concrete, not tiles
        in.box(d, 0f, f - 0.15f, ST_DEEP * 0.5f, half + Indoors.WALL, 0.15f, ST_DEEP * 0.5f, concrete, DrawList.PAVING);
        Random rnd = new Random(factory ? 0x57A0CL : 0x57B0EL);
        // the lines down the ways, yellow, and the lamps over them
        for (int k = 0; k <= ST_ROWS.length; k++) {
            float v0 = k == 0 ? 1.2f : ST_ROWS[k - 1] + ST_ROW, v1 = k < ST_ROWS.length ? ST_ROWS[k] : ST_ROOM;
            float vm = (v0 + v1) * 0.5f;
            for (int e = -1; e <= 1; e += 2) in.box(d, 0f, f + 0.006f, vm + e * 1.3f, half - 0.8f, 0.004f, 0.06f, 0xE8B830, DrawList.PAINT);
            in.box(d, 0f, top - 0.6f, vm, half - 2f, 0.05f, 0.18f, 0xFFF1D0, DrawList.GLOW);
            for (int e = -1; e <= 1; e += 2) in.box(d, e * (half - 2f), top - 0.3f, vm, 0.02f, 0.3f, 0.02f, 0x2A2C30, DrawList.PLAIN);
        }
        // the racks, from alternate walls: what is on them, in units along them
        for (int k = 0; k < ST_ROWS.length; k++) {
            float v0 = ST_ROWS[k], v1 = v0 + ST_ROW, vm = (v0 + v1) * 0.5f;
            int from = k % 2 == 0 ? -1 : 1;
            float u0 = from < 0 ? -half : -half + ST_GAP, u1 = from < 0 ? half - ST_GAP : half;
            for (float u = u0 + 0.8f; u < u1 - 0.4f; u += 1.6f) stockUnit(in, d, rnd, u, vm, factory);
            in.solid(Math.min(u0, u1), v0, Math.max(u0, u1), v1, f + ST_KEEP);
            // the way round its end shut by crates left standing in it: the console out of reach
            // till they are moved (see Crates)
            float gu = from < 0 ? half - ST_GAP * 0.5f : -half + ST_GAP * 0.5f;
            for (int e = -1; e <= 1; e += 2) {
                float cu = gu + e * ST_GAP * 0.25f, ch = 0.6f + rnd.nextFloat() * 0.3f;
                in.box(d, cu, f + ch, vm + e * 0.15f, ST_GAP * 0.24f, ch, 0.78f, 0xD9A050, DrawList.material(DrawList.WOOD, 50 + k * 2 + e));
                for (int b = -1; b <= 1; b += 2)
                    in.box(d, cu + b * (ST_GAP * 0.24f - 0.06f), f + ch, vm + e * 0.15f, 0.07f, ch + 0.01f, 0.8f, 0x3A3230, DrawList.PLAIN);
            }
            in.solid(gu - ST_GAP * 0.5f, v0 - 0.3f, gu + ST_GAP * 0.5f, v1 + 0.3f, f + ST_KEEP);
        }
        // the console's room: a low wall, glass over it, a doorway in its middle
        float rv = ST_ROOM;
        for (int e = -1; e <= 1; e += 2) {
            float a = e * ST_ROOM_DOOR, b = e * half, cu = (a + b) * 0.5f, hu = Math.abs(b - a) * 0.5f;
            in.box(d, cu, f + 0.55f, rv, hu, 0.55f, 0.12f, low, DrawList.PAINT);
            in.box(d, cu, f + 1.1f + (ST_HIGH - 1.1f) * 0.5f, rv, hu, (ST_HIGH - 1.1f) * 0.5f, 0.03f, 0x9FC4CF, DrawList.GLASS);
            for (float u = Math.min(a, b) + 1.5f; u < Math.max(a, b); u += 2.5f) in.box(d, u, f + ST_HIGH * 0.5f, rv, 0.06f, ST_HIGH * 0.5f, 0.07f, 0x2A2C30, DrawList.PLAIN);
            in.solid(Math.min(a, b), rv - 0.15f, Math.max(a, b), rv + 0.15f, top + 1f);
        }
        in.box(d, 0f, f + 2.6f + (ST_HIGH - 2.6f) * 0.5f, rv, ST_ROOM_DOOR, (ST_HIGH - 2.6f) * 0.5f, 0.12f, low, DrawList.PAINT);
        // the room's floor, darker; a lamp over the console
        in.box(d, 0f, f + 0.007f, (rv + ST_DEEP) * 0.5f, half - 0.1f, 0.004f, (ST_DEEP - rv) * 0.5f - 0.3f, 0x5E5C58, DrawList.PAINT);
        in.box(d, 0f, top - 0.5f, ST_CONSOLE_V - 0.8f, 1.6f, 0.05f, 0.3f, 0xFFF1D0, DrawList.GLOW);
        // the console: a desk, its sloping top with buttons in rows, two screens over it, a chair
        float cv = ST_CONSOLE_V;
        in.box(d, 0f, f + 0.45f, cv + 0.4f, 2f, 0.45f, 0.5f, 0x3A3C44, DrawList.PAINT);
        in.box(d, 0f, f + 0.98f, cv + 0.2f, 2f, 0.08f, 0.45f, 0x2C2E34, DrawList.PLAIN);
        int[] lit = {0xFF5A3C, 0x46D27E, 0xFFC23C, 0x4FC8FF};
        for (int r = 0; r < 2; r++)
            for (int k = 0; k < 9; k++)
                in.box(d, -1.6f + k * 0.4f, f + 1.08f, cv + 0.05f + r * 0.3f, 0.09f, 0.03f, 0.08f, lit[(k + r * 3) % lit.length], DrawList.GLOW);
        for (int e = -1; e <= 1; e += 2) {
            in.box(d, e * 0.95f, f + 1.75f, cv + 0.75f, 0.8f, 0.5f, 0.06f, 0x1A1C22, DrawList.PLAIN);
            in.box(d, e * 0.95f, f + 1.75f, cv + 0.68f, 0.7f, 0.42f, 0.02f, factory ? 0x3C8C5A : 0x3C7A8C, DrawList.GLOW);
            in.box(d, e * 0.95f, f + 1.15f, cv + 0.75f, 0.06f, 0.2f, 0.06f, 0x1A1C22, DrawList.PLAIN);
        }
        in.solid(-2f, cv - 0.1f, 2f, cv + 0.9f, f + 1.1f);
        in.box(d, 0.3f, f + 0.5f, cv - 0.9f, 0.3f, 0.05f, 0.3f, 0x2A2C30, DrawList.PLAIN);
        in.box(d, 0.3f, f + 0.85f, cv - 1.18f, 0.3f, 0.35f, 0.04f, 0x2A2C30, DrawList.PLAIN);
        in.box(d, 0.3f, f + 0.25f, cv - 0.9f, 0.04f, 0.25f, 0.04f, 0x55585E, DrawList.PLAIN);
        // in the room's corners, more of the stock: drums along the side walls
        for (int e = -1; e <= 1; e += 2)
            for (int k = 0; k < 3; k++) drum(in, d, e * (half - 0.8f), rv + 1.6f + k * 1.4f, rnd);
        in.done();
        return in;
    }

    // the warehouse: half its width, its depth, its height; the wall across before its back room,
    // the doorway in it (across, half its width); the racks along the walls, from and to
    static final float SR_HALF = 8f, SR_DEEP = 21f, SR_HIGH = 6.5f, SR_OFFICE = 14.5f, SR_DOOR_U = 5.4f, SR_DOOR_HALF = 0.8f;
    static final float SR_RACK0 = 2.5f, SR_RACK1 = 12.5f, SR_RACK = 1.4f;

    /**
     * The warehouse, in at the small door in its east gate: concrete under hanging lamps, tall
     * racks along both walls, steel uprights and orange beams, boxes and crates on three shelves;
     * the four crates of glass for the lamps just come off the pickup on their pallets by the way
     * in; a yellow forklift parked in the aisle. At the back a wall across with windows and a
     * doorway: the back room, the warehouse's office and its rest. Brown lino; a desk of papers
     * and a chair, lockers, a little table with a kettle and mugs, a calendar; and on the far wall
     * a dartboard in its dark surround, a lamp over it, a chalk board beside it for the scores,
     * the line painted on the floor before it (see Darts).
     */
    static Indoors store(float doorX, float doorZ) {
        Indoors in = new Indoors(doorX, doorZ, 0f, -1f, SR_HALF, SR_DEEP, 1, 4f, 1);
        in.backDoor = false;
        in.hasLift = false;
        in.store = true;
        // the light pooled brightest over the back room and its board
        in.poolU = -1.5f;
        in.poolV = 17f;
        in.poolR = 15f;
        in.high = SR_HIGH;
        in.frameColor = 0x2A2C30;
        in.frameMat = DrawList.PLAIN;
        int wall = 0xB9C3C4, low = 0x5E6064, concrete = 0x8C8A84, steel = 0x4A5058, orange = 0xE07A2C;
        noFloor = true;
        shell(in, concrete, false, wall, low, DrawList.PAINT);
        noFloor = false;
        DrawList d = in.still();
        float f = Indoors.FLOOR, half = in.half, top = f + SR_HIGH, ov = SR_OFFICE;
        Random rnd = new Random(0x5701EL);
        in.box(d, 0f, f - 0.15f, ov * 0.5f, half + Indoors.WALL, 0.15f, ov * 0.5f, concrete, DrawList.PAVING);
        // the aisle's lines and the lamps over it
        for (int e = -1; e <= 1; e += 2) in.box(d, e * (half - SR_RACK - 0.5f), f + 0.006f, (SR_RACK0 + SR_RACK1) * 0.5f, 0.06f, 0.004f, (SR_RACK1 - SR_RACK0) * 0.5f, 0xE8B830, DrawList.PAINT);
        for (float v = 3f; v < ov - 1f; v += 4f) {
            in.box(d, 0f, top - 0.7f, v, 2.4f, 0.05f, 0.2f, 0xFFF1D0, DrawList.GLOW);
            for (int e = -1; e <= 1; e += 2) in.box(d, e * 2.2f, top - 0.35f, v, 0.02f, 0.35f, 0.02f, 0x2A2C30, DrawList.PLAIN);
        }
        // the racks along both walls: uprights, beams, three shelves of boxes and crates
        for (int e = -1; e <= 1; e += 2) {
            float ru = e * (half - SR_RACK * 0.5f);
            for (float v = SR_RACK0; v <= SR_RACK1 + 0.01f; v += 2.5f)
                for (int k = -1; k <= 1; k += 2) in.box(d, ru + k * (SR_RACK * 0.5f - 0.05f), f + 2.4f, v, 0.05f, 2.4f, 0.05f, steel, DrawList.PAINT);
            for (int level = 0; level < 3; level++) {
                float y = f + 0.15f + level * 1.6f;
                for (int k = -1; k <= 1; k += 2)
                    in.box(d, ru + k * (SR_RACK * 0.5f - 0.05f), y, (SR_RACK0 + SR_RACK1) * 0.5f, 0.05f, 0.07f, (SR_RACK1 - SR_RACK0) * 0.5f, orange, DrawList.PAINT);
                if (level > 0) in.box(d, ru, y + 0.08f, (SR_RACK0 + SR_RACK1) * 0.5f, SR_RACK * 0.5f - 0.08f, 0.02f, (SR_RACK1 - SR_RACK0) * 0.5f, 0x7A6A52, DrawList.WOOD);
                for (float v = SR_RACK0 + 0.7f; v < SR_RACK1 - 0.4f; v += 1.25f) {
                    if (rnd.nextInt(6) == 0) continue;
                    float bh = 0.3f + rnd.nextFloat() * 0.25f, bw = 0.45f + rnd.nextFloat() * 0.12f;
                    boolean crate = rnd.nextInt(3) == 0;
                    int c = crate ? 0xB88A52 : Street.mix(0xC79B5E, 0xB08850, rnd.nextFloat());
                    in.box(d, ru, y + 0.1f + bh, v, SR_RACK * 0.5f - 0.15f, bh, bw, c, crate ? DrawList.material(DrawList.WOOD, 30 + level) : DrawList.PLAIN);
                    if (!crate) in.box(d, ru, y + 0.1f + bh * 2f + 0.002f, v, SR_RACK * 0.5f - 0.16f, 0.002f, 0.07f, 0xD8C49A, DrawList.PLAIN);
                }
            }
            in.solid(Math.min(e * half, e * (half - SR_RACK)), SR_RACK0 - 0.1f, Math.max(e * half, e * (half - SR_RACK)), SR_RACK1 + 0.1f, top + 1f);
        }
        // the crates of glass for the lamps, just come in: four on their pallets by the way in
        for (int k = 0; k < 4; k++) {
            float cu = -3.4f + (k % 2) * 1.5f, cv = 3.2f + (k / 2) * 1.5f;
            in.box(d, cu, f + 0.08f, cv, 0.7f, 0.08f, 0.62f, 0x9A7A52, DrawList.WOOD);
            in.box(d, cu, f + 0.16f + 0.45f, cv, 0.6f, 0.45f, 0.55f, 0xD9A050, DrawList.material(DrawList.WOOD, 60 + k));
            for (int b = -1; b <= 1; b += 2) in.box(d, cu + b * 0.4f, f + 0.61f, cv, 0.05f, 0.46f, 0.56f, 0x6E5434, DrawList.WOOD);
            in.box(d, cu, f + 1.07f, cv, 0.35f, 0.004f, 0.3f, 0xBFE6D8, DrawList.PAINT);
        }
        in.solid(-4.2f, 2.5f, -1.2f, 5.4f, f + 1.1f);
        // the forklift, parked in the aisle: yellow, its mast and forks before it, a seat, black wheels
        float lu = 2.3f, lv = 8.2f;
        int yellow = 0xE8B830, black = 0x1E2024;
        in.box(d, lu, f + 0.75f, lv, 0.55f, 0.45f, 0.9f, yellow, DrawList.PAINT);
        in.box(d, lu, f + 0.65f, lv + 0.85f, 0.56f, 0.4f, 0.2f, 0x3A3C40, DrawList.PAINT);
        in.box(d, lu, f + 1.3f, lv + 0.1f, 0.25f, 0.08f, 0.25f, black, DrawList.PLAIN);
        in.box(d, lu, f + 1.55f, lv + 0.35f, 0.25f, 0.25f, 0.05f, black, DrawList.PLAIN);
        for (int e = -1; e <= 1; e += 2) {
            in.box(d, lu + e * 0.5f, f + 2f, lv - 0.15f, 0.03f, 0.9f, 0.03f, 0x2A2C30, DrawList.PLAIN);
            in.box(d, lu + e * 0.5f, f + 2f, lv + 0.6f, 0.03f, 0.9f, 0.03f, 0x2A2C30, DrawList.PLAIN);
            in.box(d, lu + e * 0.38f, f + 0.55f, lv - 1.1f, 0.06f, 1.25f, 0.04f, 0x3A3C40, DrawList.PAINT);
            in.box(d, lu + e * 0.3f, f + 0.06f, lv - 1.65f, 0.06f, 0.03f, 0.55f, 0x3A3C40, DrawList.PAINT);
            for (int k = -1; k <= 1; k += 2) in.box(d, lu + e * 0.58f, f + 0.25f, lv + k * 0.6f, 0.1f, 0.25f, 0.25f, black, DrawList.PLAIN);
        }
        in.box(d, lu, f + 2.9f, lv + 0.22f, 0.55f, 0.03f, 0.38f, 0x2A2C30, DrawList.PLAIN);
        in.solid(lu - 0.7f, lv - 2.2f, lu + 0.7f, lv + 1.1f, f + 3f);
        // the wall across before the back room: windows in it, a doorway
        float du = SR_DOOR_U, dh = SR_DOOR_HALF;
        for (int e = -1; e <= 1; e += 2) {
            float a = e < 0 ? -half : du + dh, b = e < 0 ? du - dh : half, cu = (a + b) * 0.5f, hu = (b - a) * 0.5f;
            in.box(d, cu, f + 0.55f, ov, hu, 0.55f, 0.1f, low, DrawList.PAINT);
            in.box(d, cu, f + 1.75f, ov, hu, 0.65f, 0.03f, 0x9FC4CF, DrawList.GLASS);
            in.box(d, cu, (f + 2.4f + top) * 0.5f, ov, hu, (top - f - 2.4f) * 0.5f, 0.1f, wall, DrawList.PAINT);
            for (float u = a + 1.4f; u < b - 0.2f; u += 2.4f) in.box(d, u, f + 1.75f, ov, 0.05f, 0.65f, 0.06f, 0x2A2C30, DrawList.PLAIN);
            in.solid(a, ov - 0.12f, b, ov + 0.12f, top + 1f);
        }
        in.box(d, du, (f + 2.3f + top) * 0.5f, ov, dh, (top - f - 2.3f) * 0.5f, 0.1f, wall, DrawList.PAINT);
        for (int e = -1; e <= 1; e += 2) in.box(d, du + e * dh, f + 1.15f, ov, 0.05f, 1.15f, 0.12f, 0x2A2C30, DrawList.PLAIN);
        // the back room: brown lino, a lamp
        float bv0 = ov + 0.1f, bv1 = SR_DEEP - Indoors.WALL;
        in.box(d, 0f, f + 0.004f, (bv0 + bv1) * 0.5f, half, 0.004f, (bv1 - bv0) * 0.5f, 0x8A6E52, DrawList.PAINT);
        in.box(d, 0f, f + 3.4f, (bv0 + bv1) * 0.5f, half, 0.05f, (bv1 - bv0) * 0.5f, 0xD8D2C4, DrawList.PLAIN);
        in.box(d, 1f, f + 3.33f, (bv0 + bv1) * 0.5f, 1.2f, 0.03f, 0.25f, 0xFFF1D0, DrawList.GLOW);
        // the desk of papers and its chair, by the doorway's side
        float kv = 18.2f, ku = half - 0.6f;
        in.box(d, ku, f + 0.74f, kv, 0.55f, 0.03f, 1.1f, 0x7A5A3C, DrawList.WOOD);
        for (int a = -1; a <= 1; a += 2)
            for (int b = -1; b <= 1; b += 2) in.box(d, ku + a * 0.48f, f + 0.36f, kv + b * 1.02f, 0.03f, 0.36f, 0.03f, 0x3A2C22, DrawList.PLAIN);
        for (int k = 0; k < 3; k++) in.box(d, ku + (rnd.nextFloat() - 0.5f) * 0.3f, f + 0.78f + k * 0.006f, kv - 0.5f + k * 0.35f, 0.15f, 0.003f, 0.2f, 0xF2EEE2, DrawList.PLAIN);
        in.box(d, ku - 0.1f, f + 0.8f, kv + 0.6f, 0.12f, 0.03f, 0.18f, 0x3A6E9A, DrawList.PAINT);
        in.box(d, ku - 0.85f, f + 0.45f, kv, 0.22f, 0.03f, 0.22f, 0x2A2C30, DrawList.PLAIN);
        in.box(d, ku - 1.05f, f + 0.75f, kv, 0.03f, 0.3f, 0.22f, 0x2A2C30, DrawList.PLAIN);
        in.solid(ku - 0.6f, kv - 1.15f, half, kv + 1.15f, f + 0.8f);
        // a calendar on the wall over it
        in.box(d, half - 0.02f, f + 1.7f, kv, 0.02f, 0.3f, 0.22f, 0xF2EEE2, DrawList.PLAIN);
        in.box(d, half - 0.03f, f + 1.88f, kv, 0.02f, 0.08f, 0.22f, 0xC9502F, DrawList.PAINT);
        // the lockers along the other wall
        for (int k = 0; k < 3; k++) {
            float lv2 = 17.2f + k * 0.62f;
            in.box(d, -half + 0.3f, f + 0.95f, lv2, 0.3f, 0.95f, 0.3f, 0x5E7A8A, DrawList.PAINT);
            in.box(d, -half + 0.61f, f + 1.4f, lv2 + 0.18f, 0.01f, 0.08f, 0.02f, 0x2A2C30, DrawList.PLAIN);
            for (int s2 = 0; s2 < 3; s2++) in.box(d, -half + 0.61f, f + 1.7f + s2 * 0.06f, lv2, 0.01f, 0.01f, 0.15f, 0x2A2C30, DrawList.PLAIN);
        }
        in.solid(-half, 16.8f, -half + 0.65f, 19.0f, f + 2f);
        // the little table, the kettle, two mugs
        float tu = -half + 0.5f, tv = 15.6f;
        in.box(d, tu, f + 0.7f, tv, 0.4f, 0.03f, 0.4f, 0x7A5A3C, DrawList.WOOD);
        in.box(d, tu, f + 0.35f, tv, 0.04f, 0.35f, 0.04f, 0x3A2C22, DrawList.PLAIN);
        in.box(d, tu, f + 0.86f, tv - 0.1f, 0.09f, 0.13f, 0.09f, 0xEDE6D8, DrawList.PAINT);
        in.box(d, tu, f + 1.0f, tv - 0.1f, 0.03f, 0.02f, 0.03f, 0x2A2C30, DrawList.PLAIN);
        in.box(d, tu + 0.15f, f + 0.78f, tv + 0.18f, 0.04f, 0.05f, 0.04f, 0xC9502F, DrawList.PAINT);
        in.box(d, tu - 0.12f, f + 0.78f, tv + 0.2f, 0.04f, 0.05f, 0.04f, 0x3FAFA6, DrawList.PAINT);
        in.solid(tu - 0.42f, tv - 0.42f, tu + 0.42f, tv + 0.42f, f + 0.75f);
        // the dartboard: its dark surround, the board, a lamp over it, the chalk board beside it, the line
        dartboard(in, d);
        int amber = 0xF0B03C;
        float ov2 = Darts.ocheV(in);
        in.box(d, Darts.BU, f + 0.02f, ov2, 0.7f, 0.02f, 0.03f, 0xE8B830, DrawList.PAINT);
        for (int e = -1; e <= 1; e += 2) {
            in.box(d, Darts.BU + e * 0.32f, f + 0.006f, ov2 - 0.35f, 0.04f, 0.004f, 0.35f, amber, DrawList.PAINT);
            in.box(d, Darts.BU, f + 0.006f, ov2 - 0.35f + e * 0.35f, 0.32f, 0.004f, 0.04f, amber, DrawList.PAINT);
        }
        in.done();
        return in;
    }

    /** The board on the back room's far wall, and what is round it (see Darts): built of slices of rings. */
    private static void dartboard(Indoors in, DrawList d) {
        float[] c = new float[3];
        float fv = Darts.faceV(in), f = Indoors.FLOOR;
        // its cabinet: a wooden back round the board, the doors open flat to either side, chalk
        // boards inside them with the last game's sums; a lamp over it all
        float back = fv + Darts.FACE * 0.5f + 0.02f, cy = f + Darts.BY;
        int wood = 0x7A5234, rim = 0x4E3220, slate = 0x2E3A34, chalk = 0xE8E4DA;
        in.box(d, Darts.BU, cy, back, 0.52f, 0.52f, 0.02f, wood, DrawList.material(DrawList.WOOD, 71));
        in.box(d, Darts.BU, cy, back - 0.025f, 0.52f, 0.52f, 0.012f, rim, DrawList.WOOD);
        in.box(d, Darts.BU, cy, back - 0.03f, 0.47f, 0.47f, 0.012f, 0x5E3E26, DrawList.material(DrawList.WOOD, 72));
        for (int e = -1; e <= 1; e += 2) {
            float du = Darts.BU + e * 0.8f;
            in.box(d, du, cy, back - 0.01f, 0.27f, 0.52f, 0.02f, rim, DrawList.WOOD);
            in.box(d, du, cy, back - 0.035f, 0.22f, 0.45f, 0.01f, slate, DrawList.PLAIN);
            // the sums in chalk: a line across under each name, columns of marks
            in.box(d, du, cy + 0.36f, back - 0.042f, 0.17f, 0.006f, 0.002f, chalk, DrawList.PLAIN);
            for (int k = 0; k < 6; k++) in.box(d, du - 0.08f + (k % 2) * 0.12f, cy + 0.26f - (k / 2) * 0.12f, back - 0.042f, 0.04f + ((k * 7) % 3) * 0.01f, 0.012f, 0.002f, chalk, DrawList.PLAIN);
        }
        in.box(d, Darts.BU, cy + 0.62f, back - 0.12f, 0.3f, 0.04f, 0.14f, 0x2A2C30, DrawList.PLAIN);
        in.box(d, Darts.BU, cy + 0.575f, back - 0.12f, 0.25f, 0.01f, 0.1f, 0xFFF1D0, DrawList.GLOW);
        // the back room's walls: warm paper over a wooden wainscot, lighter than the hall's
        float wv = fv + Darts.FACE + 0.01f;
        in.box(d, 0f, f + 0.55f, wv - 0.01f, SR_HALF, 0.55f, 0.01f, 0x8A6A4A, DrawList.WOOD);
        in.box(d, 0f, f + 1.1f + 1.15f, wv - 0.01f, SR_HALF, 1.15f, 0.008f, 0xD9C9A8, DrawList.PAINT);
        in.box(d, 0f, f + 1.12f, wv - 0.02f, SR_HALF, 0.03f, 0.015f, 0x5E4430, DrawList.WOOD);
        for (int e = -1; e <= 1; e += 2) {
            float su = e * (SR_HALF - 0.005f), sv = (SR_OFFICE + wv) * 0.5f, sh = (wv - SR_OFFICE) * 0.5f;
            in.box(d, su, f + 0.55f, sv, 0.004f, 0.55f, sh, 0x8A6A4A, DrawList.WOOD);
            in.box(d, su, f + 2.25f, sv, 0.004f, 1.15f, sh, 0xD9C9A8, DrawList.PAINT);
        }
        // the board: dark ring of the numbers, then slices
        float fx = in.wx(0f, 1f) - in.wx(0f, 0f), fz = in.wz(0f, 1f) - in.wz(0f, 0f);
        float rx = fz, rz = -fx, nx = -fx, nz = -fz;
        Darts.onBoard(in, 0f, 0f, 0f, c);
        float[] flat = {rx, 0f, nx, 0f, 1f, 0f, rz, 0f, nz};
        d.ellipsoid(c[0] - nx * 0.008f, c[1], c[2] - nz * 0.008f, Darts.EDGE, Darts.EDGE, 0.004f, flat, 0x1A1A1C, DrawList.PAINT);
        // the numbers round it: small light marks, the twenty's longer
        for (int k = 0; k < 20; k++) {
            double a = k * Math.PI / 10;
            float sx = (float) Math.sin(a), sy = (float) Math.cos(a), r = (Darts.D_OUT + Darts.EDGE) * 0.5f;
            Darts.onBoard(in, sx * r, sy * r, 0.012f, c);
            float tx = (float) Math.cos(a), ty = (float) -Math.sin(a);
            float[] rot = {tx * rx, sx * rx, nx, ty, sy, 0f, tx * rz, sx * rz, nz};
            d.box(c[0], c[1], c[2], k == 0 ? 0.016f : 0.01f, 0.012f, 0.002f, rot, 0xE8E4DA, DrawList.PLAIN);
        }
        float[] edges = {Darts.OUTER, 0.033f, 0.05f, 0.067f, 0.083f, Darts.T_IN, Darts.T_OUT, 0.125f, 0.144f, Darts.D_IN, Darts.D_OUT};
        float tan = (float) Math.tan(Math.PI / 20);
        for (int k = 0; k < 20; k++) {
            double a = k * Math.PI / 10;
            float sx = (float) Math.sin(a), sy = (float) Math.cos(a), tx = (float) Math.cos(a), ty = (float) -Math.sin(a);
            float[] rot = {tx * rx, sx * rx, nx, ty, sy, 0f, tx * rz, sx * rz, nz};
            boolean dark = k % 2 == 0;
            for (int i = 0; i + 1 < edges.length; i++) {
                float r0 = edges[i], r1 = edges[i + 1], rm = (r0 + r1) * 0.5f;
                boolean ring = r0 == Darts.T_IN || r0 == Darts.D_IN;
                int col = ring ? (dark ? 0xC23A2E : 0x2F8A4A) : (dark ? 0x1C1C1E : 0xEFE3C4);
                Darts.onBoard(in, sx * rm, sy * rm, 0.004f + (k % 2) * 0.0008f, c);
                d.box(c[0], c[1], c[2], tan * rm * 0.96f, (r1 - r0) * 0.5f, 0.003f, rot, col, DrawList.PLAIN);
            }
        }
        // the bull: green, red at its heart
        Darts.onBoard(in, 0f, 0f, 0.006f, c);
        d.ellipsoid(c[0], c[1], c[2], Darts.OUTER, Darts.OUTER, 0.003f, flat, 0x2F8A4A, DrawList.PLAIN);
        Darts.onBoard(in, 0f, 0f, 0.008f, c);
        d.ellipsoid(c[0], c[1], c[2], Darts.BULL, Darts.BULL, 0.003f, flat, 0xC23A2E, DrawList.PLAIN);
    }

    /** One unit of a rack, 1.6 m along it, at (u, v): boxes stacked, a crate or two, drums on a pallet, or glass. */
    private static void stockUnit(Indoors in, DrawList d, Random rnd, float u, float v, boolean factory) {
        float f = Indoors.FLOOR;
        int kind = rnd.nextInt(factory ? 4 : 3);
        // a pallet under each
        in.box(d, u, f + 0.08f, v, 0.75f, 0.08f, 0.72f, 0x9A7A52, DrawList.WOOD);
        float y = f + 0.16f;
        if (kind == 0) {
            // cardboard boxes, two or three high, sizes about the same, a little askew
            int high = 2 + rnd.nextInt(3);
            for (int k = 0; k < high; k++) {
                float bh = 0.3f + rnd.nextFloat() * 0.15f, bw = 0.6f + rnd.nextFloat() * 0.12f;
                int c = Street.mix(0xC79B5E, 0xB08850, rnd.nextFloat());
                in.box(d, u + (rnd.nextFloat() - 0.5f) * 0.1f, y + bh, v + (rnd.nextFloat() - 0.5f) * 0.1f, bw, bh, 0.62f, c, DrawList.PLAIN);
                in.box(d, u, y + bh * 2f + 0.002f, v, 0.08f, 0.002f, 0.63f, 0xD8C49A, DrawList.PLAIN);
                y += bh * 2f;
            }
        } else if (kind == 1) {
            // crates of planks, banded, one on another
            int high = 1 + rnd.nextInt(2);
            for (int k = 0; k < high; k++) {
                in.box(d, u, y + 0.5f, v, 0.7f, 0.5f, 0.66f, 0xB88A52, DrawList.material(DrawList.WOOD, 30 + k));
                for (int e = -1; e <= 1; e += 2) in.box(d, u + e * 0.45f, y + 0.5f, v, 0.05f, 0.51f, 0.67f, 0x6E5434, DrawList.WOOD);
                y += 1f;
            }
        } else if (kind == 2) {
            // drums on the pallet, four, standing
            for (int a = -1; a <= 1; a += 2)
                for (int b = -1; b <= 1; b += 2) drum(in, d, u + a * 0.36f, v + b * 0.34f, rnd);
        } else {
            // glass for the lamps: sheets leaning in a frame, pale green at their edges
            in.box(d, u, f + 1.1f, v, 0.72f, 0.95f, 0.08f, 0x3A3C40, DrawList.PLAIN);
            for (int k = 0; k < 4; k++) in.box(d, u, f + 1.05f, v - 0.3f + k * 0.12f, 0.68f, 0.88f, 0.012f, 0xBFE6D8, DrawList.GLASS);
        }
    }

    /** A metal drum standing at (u, v): its body an eight-sided column of two squares turned, two rims round it. */
    private static void drum(Indoors in, DrawList d, float u, float v, Random rnd) {
        int[] paint = {0x3E6E9A, 0xB5352C, 0x5E7A4A, 0x8A8E94, 0xE0A640};
        int c = paint[rnd.nextInt(paint.length)];
        float f = Indoors.FLOOR + 0.16f, r = 0.3f, h = 0.46f;
        float x = in.wx(u, v), z = in.wz(u, v);
        float s = 0.7071f;
        float[] turned = {s, 0f, s, 0f, 1f, 0f, -s, 0f, s};
        d.box(x, f + h, z, r * 0.92f, h, r * 0.92f, null, c, DrawList.PAINT);
        d.box(x, f + h, z, r * 0.92f, h, r * 0.92f, turned, c, DrawList.PAINT);
        for (int e = 0; e < 2; e++) d.box(x, f + 0.25f + e * 0.42f, z, r, 0.025f, r, null, Street.scale(c, 0.7f), DrawList.PLAIN);
        d.box(x, f + 2f * h + 0.01f, z, r * 0.85f, 0.01f, r * 0.85f, null, Street.scale(c, 0.85f), DrawList.PLAIN);
    }

    /**
     * The archive, in at its back door from the garden: grey stone and dark wood, a floor of grey
     * and cream stone. The foyer: four square pillars, benches along the walls, a board with the
     * rooms' numbers, palms in tubs, lamps. Straight on, a corridor with four rooms either side,
     * each a desk, a chair, a lamp, shelves of folders along its far wall, and in most a clerk at
     * work. At its end the duty room: a counter across it, the clerk on duty behind it, and behind
     * him shelves of grey boxes up to the ceiling, a ladder against them.
     */
    static Indoors archive(float doorX, float doorZ) {
        Indoors in = new Indoors(doorX, doorZ, 0f, 1f, AR_HALF, AR_DEEP, 1, 4f, 2);
        in.backDoor = false;
        in.hasLift = false;
        in.archive = true;
        in.high = AR_HIGH;
        in.frameColor = 0x3A2A20;
        in.frameMat = DrawList.WOOD;
        int wall = 0xD8D4C8, low = 0x5E5A52, wood = 0x4A3226, dark = 0x2E2A26, paper = 0xEFE8D6, stone = 0x9A9890;
        shell(in, 0x8E8C86, false, wall, low, DrawList.PAINT);
        DrawList d = in.still();
        float f = Indoors.FLOOR, w = Indoors.WALL, half = in.half, deep = in.deep, h = in.high, top = f + h + 1f;
        Random rnd = new Random(0xA2C1L);
        // the floor: cream stone down the middle from the door to the counter, a grey band each side
        in.box(d, 0f, f + 0.004f, AR_COUNTER_V * 0.5f, AR_HALL - 0.3f, 0.004f, AR_COUNTER_V * 0.5f - w, 0xE6DFCC, DrawList.STONE);
        for (int e = -1; e <= 1; e += 2)
            in.box(d, e * (AR_HALL - 0.15f), f + 0.005f, AR_COUNTER_V * 0.5f, 0.15f, 0.004f, AR_COUNTER_V * 0.5f - w, dark, DrawList.STONE);
        // the foyer: pillars, benches along the side walls, palms in tubs by the pillars, the board
        for (int a = -1; a <= 1; a += 2)
            for (int b = 0; b < 2; b++) {
                float u = a * 4.6f, v = 4f + b * 4.6f;
                in.box(d, u, f + h * 0.5f, v, 0.42f, h * 0.5f, 0.42f, stone, DrawList.STONE);
                in.box(d, u, f + h - 0.2f, v, 0.55f, 0.2f, 0.55f, low, DrawList.STONE);
                in.box(d, u, f + 0.15f, v, 0.55f, 0.15f, 0.55f, low, DrawList.STONE);
                in.solid(u - 0.45f, v - 0.45f, u + 0.45f, v + 0.45f, top);
            }
        for (int e = -1; e <= 1; e += 2) {
            float bu = e * (half - 0.45f);
            for (int k = 0; k < 2; k++) {
                float bv = 3.4f + k * 5f;
                in.box(d, bu, f + 0.45f, bv, 0.25f, 0.04f, 1.2f, wood, DrawList.WOOD);
                in.box(d, bu + e * 0.22f, f + 0.78f, bv, 0.03f, 0.32f, 1.2f, wood, DrawList.WOOD);
                for (int g = -1; g <= 1; g += 2) in.box(d, bu, f + 0.21f, bv + g * 1.05f, 0.22f, 0.21f, 0.05f, dark, DrawList.PLAIN);
                in.solid(Math.min(bu - 0.3f, bu + 0.3f), bv - 1.25f, Math.max(bu - 0.3f, bu + 0.3f), bv + 1.25f, f + 0.9f);
            }
            plant(in, d, rnd, e * 3.4f, AR_FOYER - 1.2f, 0);
        }
        // the board on the wall by the corridor's mouth: dark, rows of white names on it
        float pv = AR_FOYER - w - 0.05f;
        in.box(d, -6.5f, f + 2.1f, pv + 0.2f, 1.6f, 1f, 0.04f, dark, DrawList.PAINT);
        for (int k = 0; k < 6; k++) in.box(d, -6.5f, f + 2.75f - k * 0.26f, pv + 0.16f, 1.2f - (k % 3) * 0.15f, 0.04f, 0.01f, paper, DrawList.PLAIN);
        // the wall across the foyer's end, the corridor's mouth in it; the corridor's walls with a door to each room
        partAlongU(in, d, AR_FOYER, -half, half, new float[] {-AR_HALL, AR_HALL}, wall, low);
        float[] doors = new float[8];
        for (int k = 0; k < 4; k++) {
            float m = AR_FOYER + AR_ROOM * (k + 0.5f);
            doors[k * 2] = m - AR_DOOR;
            doors[k * 2 + 1] = m + AR_DOOR;
        }
        for (int e = -1; e <= 1; e += 2) partAlongV(in, d, e * AR_HALL, AR_FOYER, AR_HALL_END, doors, wall, low);
        // the rooms: walls between them, and in each a desk, a chair, a lamp, shelves along the far wall
        for (int e = -1; e <= 1; e += 2) {
            for (int k = 1; k < 4; k++) partAlongU(in, d, AR_FOYER + AR_ROOM * k, Math.min(e * AR_HALL, e * half), Math.max(e * AR_HALL, e * half), new float[0], wall, low);
            for (int k = 0; k < 4; k++) {
                float m = AR_FOYER + AR_ROOM * (k + 0.5f), du = e * 5.6f;
                // the desk, its top and legs; papers and a lamp on it
                in.box(d, du, f + 0.76f, m, 0.55f, 0.04f, 1.1f, wood, DrawList.WOOD);
                in.box(d, du, f + 0.37f, m, 0.5f, 0.37f, 1.0f, Street.scale(wood, 0.85f), DrawList.WOOD);
                in.solid(du - 0.6f, m - 1.15f, du + 0.6f, m + 1.15f, f + 0.8f);
                in.box(d, du, f + 0.81f, m - 0.3f, 0.21f, 0.01f, 0.3f, paper, DrawList.PLAIN);
                in.box(d, du - e * 0.1f, f + 0.84f, m + 0.55f, 0.07f, 0.04f, 0.07f, dark, DrawList.PLAIN);
                in.box(d, du - e * 0.1f, f + 1.1f, m + 0.55f, 0.02f, 0.22f, 0.02f, dark, DrawList.PLAIN);
                in.box(d, du - e * 0.1f, f + 1.32f, m + 0.55f, 0.1f, 0.07f, 0.1f, 0xFFE2A8, DrawList.GLOW);
                // the chair, on the side away from the corridor
                float cu = du + e * 1.05f;
                in.box(d, cu, f + 0.47f, m, 0.25f, 0.04f, 0.25f, dark, DrawList.WOOD);
                in.box(d, cu + e * 0.24f, f + 0.8f, m, 0.03f, 0.32f, 0.25f, dark, DrawList.WOOD);
                // the shelves along the outer wall: boards, folders in many colours on them
                float su = e * (half - 0.25f);
                for (int r = 0; r < 4; r++) {
                    float sy = f + 0.5f + r * 0.75f;
                    in.box(d, su, sy, m, 0.22f, 0.02f, AR_ROOM * 0.5f - 0.4f, wood, DrawList.WOOD);
                    for (int q = 0; q < 9; q++) {
                        int[] card = {0xB5352C, 0x2D3A57, 0xE9B63A, 0x5E8A44, 0xE6DCC6, 0x6E9DB0};
                        in.box(d, su, sy + 0.2f, m - AR_ROOM * 0.5f + 0.8f + q * 0.47f, 0.16f, 0.18f, 0.12f, card[(q + r + k) % card.length], DrawList.PAINT);
                    }
                }
                in.solid(Math.min(su - 0.3f, su + 0.3f), m - AR_ROOM * 0.5f, Math.max(su - 0.3f, su + 0.3f), m + AR_ROOM * 0.5f, top);
            }
        }
        // the corridor's lamps, a row of them down the ceiling
        for (float v = AR_FOYER + 2f; v < AR_HALL_END; v += 5.5f) in.box(d, 0f, f + h - 0.1f, v, 0.35f, 0.06f, 0.35f, 0xFFE9C0, DrawList.GLOW);
        for (int e = -1; e <= 1; e += 2) in.box(d, e * 4.6f, f + h - 0.1f, 6.3f, 0.5f, 0.06f, 0.5f, 0xFFE9C0, DrawList.GLOW);
        // the duty room: its side walls in from the house's to its own width, the counter across it
        partAlongU(in, d, AR_HALL_END, -half, half, new float[] {-AR_HALL, AR_HALL}, wall, low);
        for (int e = -1; e <= 1; e += 2) {
            partAlongV(in, d, e * AR_DUTY_HALF, AR_HALL_END, deep, new float[0], wall, low);
            // in the dead corners behind the duty room's walls: nothing, closed off
            in.solid(Math.min(e * AR_DUTY_HALF, e * half), AR_HALL_END, Math.max(e * AR_DUTY_HALF, e * half), deep, top);
        }
        in.box(d, 0f, f + 0.55f, AR_COUNTER_V, AR_COUNTER_HALF, 0.55f, 0.3f, wood, DrawList.WOOD);
        in.box(d, 0f, f + 1.13f, AR_COUNTER_V, AR_COUNTER_HALF + 0.08f, 0.04f, 0.4f, Street.scale(wood, 1.2f), DrawList.WOOD);
        in.solid(-AR_COUNTER_HALF, AR_COUNTER_V - 0.32f, AR_COUNTER_HALF, AR_COUNTER_V + 0.32f, f + 1.2f);
        // the ends of the counter against the walls: a flap of it shut
        for (int e = -1; e <= 1; e += 2) {
            float a = e * AR_COUNTER_HALF, b = e * AR_DUTY_HALF;
            in.box(d, (a + b) * 0.5f, f + 0.55f, AR_COUNTER_V, Math.abs(b - a) * 0.5f, 0.55f, 0.06f, Street.scale(wood, 0.9f), DrawList.WOOD);
            in.solid(Math.min(a, b), AR_COUNTER_V - 0.1f, Math.max(a, b), AR_COUNTER_V + 0.1f, f + 1.2f);
        }
        // a bell and a ledger on the counter; a lamp over it
        in.box(d, 1.4f, f + 1.22f, AR_COUNTER_V - 0.1f, 0.09f, 0.05f, 0.09f, 0xC9A15A, DrawList.GOLD);
        in.box(d, -1.2f, f + 1.19f, AR_COUNTER_V, 0.38f, 0.02f, 0.26f, 0x7A2A24, DrawList.PAINT);
        in.box(d, 0f, f + h - 0.6f, AR_COUNTER_V + 0.5f, 0.45f, 0.08f, 0.3f, 0xFFE2A8, DrawList.GLOW);
        in.box(d, 0f, f + h - 0.3f, AR_COUNTER_V + 0.5f, 0.02f, 0.3f, 0.02f, dark, DrawList.PLAIN);
        // behind the clerk: shelves of grey boxes to the ceiling, the whole back wall; a ladder on them
        float bv = deep - w - 0.3f;
        for (int r = 0; r < 5; r++) {
            float sy = f + 0.3f + r * 0.85f;
            in.box(d, 0f, sy, bv, AR_DUTY_HALF - 0.2f, 0.02f, 0.3f, wood, DrawList.WOOD);
            for (float u = -AR_DUTY_HALF + 0.6f; u < AR_DUTY_HALF - 0.4f; u += 0.62f)
                in.box(d, u, sy + 0.28f, bv, 0.26f, 0.26f, 0.24f, Street.scale(0x8A8C88, 0.9f + 0.1f * ((int) (u * 3f + r) & 1)), DrawList.PAINT);
        }
        in.solid(-AR_DUTY_HALF, bv - 0.35f, AR_DUTY_HALF, deep, top);
        for (int e = -1; e <= 1; e += 2) in.box(d, 3.6f + e * 0.25f, f + 2.1f, bv - 0.45f, 0.03f, 2.1f, 0.03f, wood, DrawList.WOOD);
        for (int k = 0; k < 8; k++) in.box(d, 3.6f, f + 0.35f + k * 0.5f, bv - 0.45f, 0.25f, 0.02f, 0.02f, wood, DrawList.WOOD);
        // the clerk's chair behind the counter
        // (a high one, so that he sits over the counter)
        float sv = DraughtsTable.SEAT_V + 0.06f, seat = DraughtsTable.SEAT;
        in.box(d, 0f, f + seat - 0.03f, sv, 0.22f, 0.03f, 0.2f, dark, DrawList.WOOD);
        in.box(d, 0f, f + seat + 0.3f, sv + 0.21f, 0.22f, 0.16f, 0.02f, dark, DrawList.WOOD);
        for (int e = -1; e <= 1; e += 2) {
            for (int g = -1; g <= 1; g += 2) in.box(d, e * 0.18f, f + seat * 0.5f, sv + g * 0.17f, 0.02f, seat * 0.5f, 0.02f, dark, DrawList.WOOD);
            in.box(d, e * 0.18f, f + seat + 0.1f, sv + 0.21f, 0.02f, 0.2f, 0.02f, dark, DrawList.WOOD);
            in.box(d, 0f, f + 0.24f, sv + e * 0.17f, 0.18f, 0.015f, 0.015f, dark, DrawList.WOOD);
        }
        in.deskU = 0f;
        in.deskV = AR_CLERK_V;
        in.done();
        return in;
    }

    /**
     * The archive's people: a clerk at work at the desk of most rooms, and the clerk on duty behind
     * the counter at his ledger (duty; up: she is at the counter, his head going quicker), unless he
     * is at the board (see DraughtsTable); where what she brings is laid on the counter into hands.
     */
    static void archiveFolk(DrawList d, Indoors in, float time, boolean up, boolean duty, float[] hands) {
        if (FolkPack.town == null || !Frida.ready()) return;
        int n = FolkPack.town.count;
        float f = Indoors.FLOOR;
        for (int e = -1, q = 0; e <= 1; e += 2)
            for (int k = 0; k < 4; k++, q++) {
                if (!AR_MANNED[q]) continue;
                int m = AR_WHO[q] % n;
                float m0 = AR_FOYER + AR_ROOM * (k + 0.5f), cu = e * (5.6f + 1.05f);
                float y = f + 0.5f - Walkers.HIPS * FolkPack.town.size[m];
                FolkPack.sitter(d, m, in.wx(cu, m0), y, in.wz(cu, m0), in.heading(-e, 0f) + (float) Math.PI, 1f, 0.12f,
                        0.25f * (float) Math.sin(time * (0.4f + q * 0.07f) + q));
            }
        if (duty) {
            // at his ledger; what is handed over is laid on the counter before him, not in his hands
            float a = in.heading(0f, -1f) + (float) Math.PI, size = FolkPack.town.size[DAVID];
            FolkPack.sitter(d, DAVID, in.wx(0f, DraughtsTable.SEAT_V), f + DraughtsTable.SEAT - Walkers.HIPS * size, in.wz(0f, DraughtsTable.SEAT_V), a, 1f, 0.05f,
                    0.3f * (float) Math.sin(time * (up ? 0.9f : 0.5f)));
        }
        counterFolder(in, hands);
    }

    /**
     * The collider hall deep under the laboratory (see Collider), as a room: no door but the lift
     * up to the lobby, in its left-hand wall near the front, its doors in a frame of steel; the
     * shell and the detector built once; the night shift on its chargers, if back.
     */
    static Indoors collider(boolean back) {
        float half = Collider.HALF_W, deep = 2f * Collider.HALF_D;
        Indoors in = new Indoors(Collider.HX, Collider.HZ - Collider.HALF_D, 0f, -1f, half, deep, 1, Collider.LIFT_V, 1);
        in.backDoor = false;
        in.frontDoor = false;
        in.collider = true;
        in.shiftBack = back;
        in.high = Collider.HIGH;
        in.frameColor = 0xB2BAC0;
        in.frameMat = DrawList.POLISHED;
        in.cabColor = 0x5E7F82;
        in.lampLit = 0x7FF6E8;
        DrawList d = in.still();
        Collider.shell(d, Indoors.FLOOR, true);
        Collider.detector(d, Indoors.FLOOR);
        Collider.solids(in);
        // the lift's doors in their frame, the button's plate beside them, the plate of the floor lamps
        float f = Indoors.FLOOR, lh = Indoors.LIFT_HALF, s = in.side, fu = s * (half - 0.03f);
        for (int e = -1; e <= 1; e += 2)
            in.box(d, fu, f + Indoors.LIFT_HIGH * 0.5f, in.liftV + e * (lh + 0.07f), 0.03f, Indoors.LIFT_HIGH * 0.5f + 0.07f, 0.07f, in.frameColor, in.frameMat);
        in.box(d, fu, f + Indoors.LIFT_HIGH + 0.07f, in.liftV, 0.03f, 0.07f, lh + 0.14f, in.frameColor, in.frameMat);
        in.box(d, s * (half - 0.015f), f + 1.3f, in.liftV + lh + 0.42f, 0.015f, 0.14f, 0.09f, in.frameColor, in.frameMat);
        in.box(d, s * (half - 0.015f), f + Indoors.LIFT_HIGH + 0.42f, in.liftV, 0.015f, 0.1f, in.floors * 0.1f + 0.12f, 0x2A2420, DrawList.PLAIN);
        cabin(in);
        in.done();
        return in;
    }

    static Indoors secret(float doorX, float doorZ) {
        Indoors in = new Indoors(doorX, doorZ, 0f, -1f, 5.4f, 11f, 1, 4f, 2);
        in.backDoor = false;
        in.hasLift = false;
        in.secret = true;
        in.high = 5f;
        in.frameColor = 0xD9A93A;
        in.frameMat = DrawList.GOLD;
        int wall = 0x1F4A45, low = 0x163632, gold = 0xE2B54A, deep_ = 0xC8962E, dark = 0x1B1F22;
        shell(in, 0x3A2A20, false, wall, low, DrawList.PAINT);
        DrawList d = in.still();
        float f = Indoors.FLOOR, w = Indoors.WALL, half = in.half, deep = in.deep;
        // the floor, the runner up the middle, a gold rail round the walls at hand's height
        in.box(d, 0f, f + 0.004f, deep * 0.5f, half, 0.004f, deep * 0.5f - w, 0x3B2416, DrawList.WOOD);
        in.box(d, 0f, f + 0.01f, deep * 0.5f + 0.4f, 1.1f, 0.006f, deep * 0.5f - w - 0.6f, 0x8E1F2A, DrawList.GRAIN);
        in.box(d, 0f, f + 0.011f, deep * 0.5f + 0.4f, 0.95f, 0.006f, deep * 0.5f - w - 0.75f, 0xA82A33, DrawList.GRAIN);
        for (int e = -1; e <= 1; e += 2)
            in.box(d, e * (half - 0.03f), f + 1.0f, deep * 0.5f, 0.03f, 0.04f, deep * 0.5f - w, gold, DrawList.GOLD);
        // the rail along the end wall, broken by the inner door
        float r0 = INNER_U - INNER_HALF - 0.2f, r1 = INNER_U + INNER_HALF + 0.2f;
        in.box(d, (-half + r0) * 0.5f, f + 1.0f, deep - w - 0.03f, (r0 + half) * 0.5f, 0.04f, 0.03f, gold, DrawList.GOLD);
        in.box(d, (r1 + half) * 0.5f, f + 1.0f, deep - w - 0.03f, (half - r1) * 0.5f, 0.04f, 0.03f, gold, DrawList.GOLD);
        lamps(in, 3);
        // the end wall: a dark board, the mallet on it, head across, handle down; lamps over it
        float bv = deep - w - 0.05f, by = f + 2.8f;
        in.box(d, 0f, by, bv, 1.9f, 1.5f, 0.05f, dark, DrawList.PAINT);
        in.box(d, 0f, by, bv - 0.02f, 1.98f, 1.58f, 0.04f, deep_, DrawList.GOLD);
        in.box(d, 0f, by, bv - 0.03f, 1.9f, 1.5f, 0.04f, dark, DrawList.PAINT);
        float hv = bv - 0.4f;
        in.box(d, 0f, by + 0.55f, hv, 0.95f, 0.42f, 0.36f, gold, DrawList.GOLD);
        for (int e = -1; e <= 1; e += 2)
            in.box(d, e * 0.62f, by + 0.55f, hv, 0.08f, 0.45f, 0.39f, deep_, DrawList.GOLD);
        in.box(d, 0f, by - 0.55f, hv, 0.11f, 0.75f, 0.11f, gold, DrawList.GOLD);
        in.box(d, 0f, by - 1.32f, hv, 0.14f, 0.06f, 0.14f, deep_, DrawList.GOLD);
        for (int e = -1; e <= 1; e += 2) {
            in.box(d, e * 1.5f, f + in.high - 0.2f, bv - 0.5f, 0.12f, 0.1f, 0.18f, dark, DrawList.PAINT);
            in.box(d, e * 1.5f, f + in.high - 0.32f, bv - 0.5f, 0.09f, 0.03f, 0.13f, 0xFFF0C8, DrawList.GLOW);
        }
        // along each side: shelves of things won, gold discs in frames over them
        for (int e = -1; e <= 1; e += 2) {
            float su = e * (half - 0.32f);
            for (int r = 0; r < 3; r++) {
                float sy = f + 0.55f + r * 0.75f;
                in.box(d, su, sy, deep * 0.5f, 0.3f, 0.025f, deep * 0.5f - w - 1.2f, 0x2A1A12, DrawList.WOOD);
                for (int k = 0; k < 7; k++) {
                    float sv = 1.7f + k * ((deep - 3.4f) / 6f);
                    if ((k + r + (e > 0 ? 1 : 0)) % 2 == 0) figure(in, d, su, sy + 0.025f, sv, gold);
                    else cup(in, d, su, sy + 0.025f, sv, gold, deep_);
                }
            }
            in.solid(e > 0 ? half - 0.65f : -half, w, e > 0 ? half : -(half - 0.65f), deep - w, f + 2.4f);
            for (int k = 0; k < 4; k++) {
                float dv = 1.9f + k * ((deep - 3.8f) / 3f), dy = f + 3.35f, du = e * (half - 0.04f);
                in.box(d, du, dy, dv, 0.03f, 0.48f, 0.48f, 0x2A1A12, DrawList.WOOD);
                in.box(d, du - e * 0.02f, dy, dv, 0.02f, 0.42f, 0.42f, 0xEDE6D6, DrawList.PLAIN);
                in.box(d, du - e * 0.04f, dy + 0.02f, dv, 0.012f, 0.32f, 0.32f, gold, DrawList.ROD);
                in.box(d, du - e * 0.055f, dy + 0.02f, dv, 0.008f, 0.07f, 0.07f, 0x2B2A2C, DrawList.ROD);
                in.box(d, du - e * 0.03f, dy - 0.36f, dv, 0.012f, 0.03f, 0.2f, deep_, DrawList.GOLD);
            }
        }
        globe(in, d, 0f, f, deep * 0.52f, 0.55f, gold, deep_);
        innerDoor(in, d);
        Winder.hall(in, d);
        in.done();
        return in;
    }

    // the door in the secret hall's end wall, left of the mallet's board, to the time machine's
    // corridor: so far across, half its width, its height; so near it she goes through
    static final float INNER_U = -3.5f, INNER_HALF = 0.7f, INNER_HIGH = 2.6f, INNER_NEAR = 0.75f;

    /** The secret hall's inner door: a white frame, the door ajar on white light, a band of the key pattern over it. */
    private static void innerDoor(Indoors in, DrawList d) {
        float f = Indoors.FLOOR, v = in.deep - Indoors.WALL - 0.03f, u = INNER_U, h = INNER_HIGH, e = INNER_HALF;
        in.box(d, u, f + h * 0.5f, v + 0.02f, e, h * 0.5f, 0.02f, 0xF4F8FA, DrawList.GLOW);
        for (int k = -1; k <= 1; k += 2)
            in.box(d, u + k * (e + 0.07f), f + h * 0.5f, v, 0.07f, h * 0.5f + 0.07f, 0.04f, 0xE8ECEE, DrawList.POLISHED);
        in.box(d, u, f + h + 0.07f, v, e + 0.14f, 0.07f, 0.04f, 0xE8ECEE, DrawList.POLISHED);
        in.box(d, u - e * 0.55f, f + h * 0.5f, v - 0.05f, e * 0.45f, h * 0.5f - 0.02f, 0.025f, 0xDDE2E5, DrawList.POLISHED);
        keyBand(in, d, u, f + h + 0.36f, v - 0.01f, 1.2f, 0.18f, false, -1f);
    }

    /** Whether one at (x, z) in the secret hall has come into its inner door. */
    static boolean atInner(Indoors in, float x, float z) {
        float u = in.u(x, z), v = in.v(x, z);
        return Math.abs(u - INNER_U) < INNER_HALF * 0.8f && v > in.deep - Indoors.WALL - INNER_NEAR;
    }

    /** In the secret hall again, through its inner door from the corridor: before it, facing the hall. */
    static void outOfInner(Indoors in, Runner r) {
        float v = in.deep - Indoors.WALL - 1.3f;
        r.put(in.wx(INNER_U, v), Indoors.FLOOR, in.wz(INNER_U, v), in.heading(0f, -1f));
        r.room = in;
    }

    // the time machine's room: half its width, its depth, its height; the corridor's ceiling, and
    // where the corridor gives onto the room; the ways through (across and in): in from the door,
    // a turn to the right, in again to the room
    static final float TR_HALF = 5f, TR_DEEP = 24f, TR_HIGH = 6f, TR_LANE_HIGH = 3.4f, TR_ROOM_V = 15f;
    static final float LANE_A0 = -1.3f, LANE_A1 = 1.4f, LANE_A_END = 8f, LANE_B1 = 4f, LANE_B0V = 5.4f;
    // the machine: its platform's middle (across, in), its radius, its step; the stand behind it,
    // the console out from it, so high over the platform
    static final float PLAT_U = 0f, PLAT_V = 19.8f, PLAT_R = 1.35f, PLAT_STEP = 0.16f;
    static final float STAND_V = PLAT_V + PLAT_R - 0.15f, CONSOLE_V = STAND_V - 0.52f, CONSOLE_UP = 1.08f;

    /**
     * The time machine's room, through the secret hall's inner door: a corridor of white walls,
     * its openings set with glass panels of a blue angular key pattern, matte light boxes over it,
     * in, a turn, in again; then a white room so brightly lit its walls go soft, and in its middle
     * the machine: a low round platform with a light rim and a red circle, a stand of white and red
     * behind it, its console out from the stand, tight groups of small square buttons in colours,
     * rails either side to hold.
     */
    static Indoors timeRoom(float doorX, float doorZ) {
        Indoors in = new Indoors(doorX, doorZ, 0f, -1f, TR_HALF, TR_DEEP, 1, 4f, 2);
        in.backDoor = false;
        in.hasLift = false;
        in.timeRoom = true;
        in.high = TR_HIGH;
        in.laneHigh = TR_LANE_HIGH;
        in.laneEnd = TR_ROOM_V;
        float w = Indoors.WALL, f = Indoors.FLOOR, half = TR_HALF, deep = TR_DEEP, rv = TR_ROOM_V, lh = TR_LANE_HIGH;
        in.lanes = new float[] {LANE_A0, 0f, LANE_A1, LANE_A_END, LANE_A1, LANE_B0V, LANE_B1, rv + 0.6f, -half, rv, half, deep - w};
        int white = 0xEEF1F2, soft = 0xF6F9FB, floor = 0xD6DBDE;
        in.frameColor = 0xE8ECEE;
        in.frameMat = DrawList.POLISHED;
        shell(in, floor, false, white, 0xE2E6E8, DrawList.PAINT);
        DrawList d = in.still();
        in.box(d, 0f, f + 0.004f, deep * 0.5f, half, 0.004f, deep * 0.5f - w, floor, DrawList.POLISHED);
        // the walls that make the corridor, and its ceiling; over the way into the room, the wall up to the room's ceiling
        float[][] blocks = {
            {-half, w, LANE_A0, rv},
            {LANE_A1, w, half, LANE_B0V},
            {LANE_A0, LANE_A_END, LANE_A1, rv},
            {LANE_B1, LANE_B0V, half, rv},
        };
        for (float[] b : blocks) {
            in.box(d, (b[0] + b[2]) * 0.5f, f + lh * 0.5f, (b[1] + b[3]) * 0.5f, (b[2] - b[0]) * 0.5f, lh * 0.5f, (b[3] - b[1]) * 0.5f, white, DrawList.PLAIN);
            in.solid(b[0], b[1], b[2], b[3], f + TR_HIGH + 1f);
        }
        in.box(d, 0f, f + lh + 0.1f, (w + rv) * 0.5f, half, 0.1f, (rv - w) * 0.5f, 0xD9DEE1, DrawList.GLOW);
        in.box(d, 0f, (f + lh + f + TR_HIGH) * 0.5f, rv - 0.1f, half, (TR_HIGH - lh) * 0.5f, 0.1f, soft, DrawList.GLOW);
        // the corridor's matte light boxes
        float[][] lights = {{0.05f, 2f}, {0.05f, 4.4f}, {0.05f, 6.7f}, {2.7f, 6.7f}, {2.7f, 9.2f}, {2.7f, 11.6f}, {2.7f, 14f}};
        for (float[] l : lights) {
            in.box(d, l[0], f + lh - 0.03f, l[1], 0.5f, 0.03f, 0.42f, 0xC9CED1, DrawList.PLAIN);
            in.box(d, l[0], f + lh - 0.06f, l[1], 0.44f, 0.02f, 0.36f, 0xF4F8FC, DrawList.GLOW);
        }
        // the openings with their glass: on a wall across (at u, facing e) along in at v; or at the end of the first way
        float[][] panes = {
            {LANE_A0, 2.4f, 1f}, {LANE_A0, 5.2f, 1f}, {LANE_A1, 2.4f, -1f},
            {LANE_A1, 10.2f, 1f}, {LANE_A1, 12.8f, 1f}, {LANE_B1, 7.4f, -1f}, {LANE_B1, 10.2f, -1f}, {LANE_B1, 12.8f, -1f},
        };
        for (float[] g : panes) pane(in, d, g[0] + g[2] * 0.02f, g[1], true, g[2]);
        pane(in, d, (LANE_A0 + LANE_A1) * 0.5f - 0.2f, LANE_A_END - 0.02f, false, -1f);
        // the room: its walls lit through, the light panels over it
        for (int e = -1; e <= 1; e += 2)
            in.box(d, e * (half - 0.08f), f + TR_HIGH * 0.5f, (rv + deep - w) * 0.5f, 0.02f, TR_HIGH * 0.5f, (deep - w - rv) * 0.5f, soft, DrawList.GLOW);
        in.box(d, 0f, f + TR_HIGH * 0.5f, deep - w - 0.08f, half, TR_HIGH * 0.5f, 0.02f, soft, DrawList.GLOW);
        in.box(d, 0f, f + TR_HIGH - 0.02f, (rv + deep - w) * 0.5f, half, 0.02f, (deep - w - rv) * 0.5f, 0xE6EBEE, DrawList.GLOW);
        for (int i = -1; i <= 1; i++)
            for (int j = 0; j < 2; j++)
                in.box(d, i * 3f, f + TR_HIGH - 0.06f, rv + 2.6f + j * 4f, 1.2f, 0.03f, 1.4f, 0xFFFFFF, DrawList.GLOW);
        machine(in, d);
        in.done();
        return in;
    }

    /**
     * A glass panel in an opening: on a wall across at a (along in, round b) facing e, if alongV;
     * else on a wall in at b (along across, round a), facing e. A white frame, pale glass, the blue
     * key pattern up its middle.
     */
    private static void pane(Indoors in, DrawList d, float a, float b, boolean alongV, float e) {
        float f = Indoors.FLOOR, w = 0.48f, h = 1.05f, y = f + 1.5f;
        if (alongV) {
            in.box(d, a, y, b, 0.03f, h + 0.08f, w + 0.08f, 0xE1E5E7, DrawList.POLISHED);
            in.box(d, a + e * 0.025f, y, b, 0.01f, h, w, 0xDCE8F0, DrawList.GLOW);
        } else {
            in.box(d, b, y, a, w + 0.08f, h + 0.08f, 0.03f, 0xE1E5E7, DrawList.POLISHED);
            in.box(d, b, y, a + e * 0.025f, w, h, 0.01f, 0xDCE8F0, DrawList.GLOW);
        }
        keyBand(in, d, alongV ? a + e * 0.035f : b, y, alongV ? b : a + e * 0.035f, w * 0.85f, h * 0.95f, alongV, e);
    }

    // the key pattern, a unit of it in cells (across, then down), repeated
    private static final String[] KEY = {
        "######",
        "#....#",
        "#.##.#",
        "#..#.#",
        "####.#",
        ".....#",
    };

    /**
     * The blue angular key pattern on glass, flat on a wall: its middle (u, y, v), half its width
     * and its height; along in if alongV (on a wall across), else along across.
     */
    private static void keyBand(Indoors in, DrawList d, float u, float y, float v, float hw, float hh, boolean alongV, float e) {
        int cols = 6, rows = Math.max(1, Math.round(hh / hw * cols));
        float cw = hw / cols, ch = hh / rows;
        float c = Math.min(cw, ch);
        for (int j = 0; j < rows; j++)
            for (int i = 0; i < cols; i++) {
                if (KEY[j % KEY.length].charAt(i % 6) != '#') continue;
                float a = -hw + (2 * i + 1) * cw, yy = y + hh - (2 * j + 1) * ch;
                if (alongV) in.box(d, u, yy, v + a, 0.006f, c * 0.92f, c * 0.92f, 0x2C5BB0, DrawList.GLOW);
                else in.box(d, u + a, yy, v, c * 0.92f, c * 0.92f, 0.006f, 0x2C5BB0, DrawList.GLOW);
            }
    }

    /** A round thing standing upright in the frame: its middle (u, v), its top so high, its radius, half its height. */
    private static void disc(Indoors in, DrawList d, float u, float top, float v, float r, float hh, int color, float mat) {
        int n = 8;
        float t = (float) Math.tan(Math.PI / (2 * n));
        for (int k = 0; k < n; k++) {
            float a = (float) (k * Math.PI / n), ca = (float) Math.cos(a), sa = (float) Math.sin(a);
            float[] rot = {ca, 0f, sa, 0f, 1f, 0f, -sa, 0f, ca};
            d.box(in.wx(u, v), top - hh, in.wz(u, v), r, hh, r * t, rot, color, mat);
        }
    }

    /** The machine: the platform, its rim, the red circle; the stand, its console and buttons; the rails. */
    private static void machine(Indoors in, DrawList d) {
        float f = Indoors.FLOOR, pu = PLAT_U, pv = PLAT_V, top = f + PLAT_STEP;
        disc(in, d, pu, top, pv, PLAT_R, PLAT_STEP * 0.5f, 0xE9EDEF, DrawList.POLISHED);
        disc(in, d, pu, top + 0.006f, pv, PLAT_R - 0.12f, 0.004f, 0xF7F9FA, DrawList.GLOW);
        disc(in, d, pu, top + 0.012f, pv, PLAT_R - 0.3f, 0.004f, 0xD3242B, DrawList.PAINT);
        in.solid(pu - PLAT_R * 0.92f, pv - PLAT_R * 0.92f, pu + PLAT_R * 0.92f, pv + PLAT_R * 0.92f, top);
        // the stand: white below, red above, a white cap
        float sv = STAND_V;
        in.box(d, pu, top + 0.5f, sv, 0.26f, 0.5f, 0.2f, 0xEEF0F1, DrawList.POLISHED);
        in.box(d, pu, top + 1.2f, sv, 0.26f, 0.2f, 0.2f, 0xC8262C, DrawList.PAINT);
        in.box(d, pu, top + 1.45f, sv, 0.28f, 0.05f, 0.22f, 0xEEF0F1, DrawList.POLISHED);
        in.solid(pu - 0.3f, sv - 0.22f, pu + 0.3f, sv + 0.22f, top + 1.5f);
        // the console, out from it toward her, its face of buttons
        float cv = CONSOLE_V, cy = top + CONSOLE_UP;
        in.box(d, pu, cy - 0.06f, cv + 0.18f, 0.44f, 0.06f, 0.36f, 0xE4E8EA, DrawList.POLISHED);
        in.box(d, pu, cy - 0.15f, cv + 0.18f, 0.4f, 0.04f, 0.32f, 0xC8262C, DrawList.PAINT);
        in.solid(pu - 0.46f, cv - 0.2f, pu + 0.46f, sv, cy);
        int[] colors = {0xC41E3A, 0xFF5800, 0xFFD500, 0x009E60, 0x0051BA, 0xF4F4F4};
        float cell = 0.052f;
        for (int g = 0; g < 3; g++) {
            float gu = pu + (g - 1) * 0.27f;
            for (int j = 0; j < 3; j++)
                for (int i = 0; i < 3; i++) {
                    int c = colors[(g * 5 + j * 3 + i * 2 + i * j) % colors.length];
                    in.box(d, gu + (i - 1) * cell, cy + 0.008f, cv + 0.04f + j * cell, cell * 0.42f, 0.008f, cell * 0.42f, c, DrawList.PAINT);
                }
        }
        // the rails either side, on two posts each
        for (int e = -1; e <= 1; e += 2) {
            float ru = pu + e * 0.78f;
            in.box(d, ru, top + 0.95f, pv + 0.35f, 0.03f, 0.03f, 0.48f, 0xD8DDE0, DrawList.POLISHED);
            for (int k = -1; k <= 1; k += 2)
                in.box(d, ru, top + 0.47f, pv + 0.35f + k * 0.42f, 0.025f, 0.47f, 0.025f, 0xD8DDE0, DrawList.POLISHED);
        }
    }

    /** Whether one at (x, z) in the time machine's room stands in its circle, at its console. */
    static boolean atConsole(Indoors in, float x, float z) {
        float u = in.u(x, z) - PLAT_U, v = in.v(x, z);
        return Math.abs(u) < 0.7f && v > PLAT_V - 0.75f && v < CONSOLE_V;
    }

    /** Where the console's buttons are, in the world (x, y, z into out). */
    static void knob(Indoors in, float[] out) {
        float v = CONSOLE_V + 0.09f;
        out[0] = in.wx(PLAT_U, v);
        out[1] = Indoors.FLOOR + PLAT_STEP + CONSOLE_UP;
        out[2] = in.wz(PLAT_U, v);
    }

    /** Where one stands in the circle, facing the console (across, in). */
    static final float CIRCLE_V = PLAT_V + 0.1f;

    // the switch in the secret hall, on the end wall right of the mallet's board: so far across,
    // its middle so high; how far it travels down; so near it she throws it
    static final float LEVER_U = 3.6f, LEVER_Y = 1.6f, LEVER_TRAVEL = 0.6f, LEVER_NEAR = 1.6f;

    /** Whether one at (x, z) in the secret hall is at its switch. */
    static boolean atLever(Indoors in, float x, float z) {
        float u = in.u(x, z), v = in.v(x, z);
        return Math.abs(u - LEVER_U) < 1.1f && v > in.deep - Indoors.WALL - LEVER_NEAR;
    }

    /**
     * The switch: an iron plate on the wall, a slot down it, the handle red, so far down (0 up,
     * 1 down); a lamp over it, amber, red once it is down: the island shut.
     */
    static void lever(DrawList d, Indoors in, float down) {
        float f = Indoors.FLOOR, v = in.deep - Indoors.WALL - 0.03f, y = f + LEVER_Y;
        in.box(d, LEVER_U, y, v, 0.36f, 0.6f, 0.03f, 0x2B2E33, DrawList.POLISHED);
        in.box(d, LEVER_U, y, v - 0.035f, 0.05f, 0.42f, 0.01f, 0x0E0F11, DrawList.PAINT);
        float hy = y + LEVER_TRAVEL * 0.5f - down * LEVER_TRAVEL;
        in.box(d, LEVER_U, hy, v - 0.12f, 0.05f, 0.05f, 0.1f, 0x55585C, DrawList.POLISHED);
        in.box(d, LEVER_U, hy, v - 0.25f, 0.26f, 0.06f, 0.06f, 0xC0392B, DrawList.PAINT);
        in.box(d, LEVER_U, y + 0.8f, v - 0.03f, 0.08f, 0.08f, 0.03f, down >= 1f ? 0xFF3A2A : 0xFFB347, DrawList.GLOW);
    }

    /** The globe's picture, when the game has it: one byte N, then N by N cells of red, green, blue, rows down. */
    static byte[] globe;

    /**
     * A glass globe on a gold stand in the middle of the floor: its picture laid on the sphere's front
     * as columns of little cells running through to the back; a gold ring round it. Nothing without the picture.
     */
    private static void globe(Indoors in, DrawList d, float u, float f, float v, float r, int gold, int deep) {
        byte[] g = globe;
        if (g == null || g.length < 1) return;
        int n = g[0] & 0xFF;
        if (n < 2 || g.length < 1 + n * n * 3) return;
        float stand = 0.95f, cy = f + stand + 0.06f + r, cell = 2f * r / n;
        in.box(d, u, f + 0.04f, v, 0.32f, 0.04f, 0.32f, 0x1B1F22, DrawList.POLISHED);
        in.box(d, u, f + 0.1f, v, 0.24f, 0.02f, 0.24f, deep, DrawList.GOLD);
        in.box(d, u, f + 0.5f, v, 0.06f, 0.4f, 0.06f, gold, DrawList.GOLD);
        in.box(d, u, f + stand, v, 0.16f, 0.03f, 0.16f, gold, DrawList.GOLD);
        in.box(d, u, f + stand + 0.05f, v, 0.1f, 0.03f, 0.1f, deep, DrawList.GOLD);
        for (int j = 0; j < n; j++) {
            float y = r - (j + 0.5f) * cell;
            for (int i = 0; i < n; i++) {
                float x = (i + 0.5f) * cell - r, q = r * r - x * x - y * y;
                if (q <= 0f) continue;
                int o = 1 + (j * n + i) * 3;
                int c = ((g[o] & 0xFF) << 16) | ((g[o + 1] & 0xFF) << 8) | (g[o + 2] & 0xFF);
                float z = (float) Math.sqrt(q);
                in.box(d, u + x, cy + y, v, cell * 0.5f, cell * 0.5f, z, c, DrawList.GLOW);
            }
        }
        // the ring, upright round the sphere as one sees it from the door
        int k = 48;
        float rr = r + 0.05f;
        for (int e = 0; e < k; e++) {
            double a = (e + 0.5) * 2 * Math.PI / k;
            float ex = (float) Math.sin(a) * rr, ey = (float) Math.cos(a) * rr;
            if (ey < -r * 0.9f) continue;
            in.box(d, u + ex, cy + ey, v, 0.025f + Math.abs(ey) / rr * 0.02f, 0.025f + Math.abs(ex) / rr * 0.02f, 0.025f, gold, DrawList.GOLD);
        }
        in.solid(u - 0.4f, v - 0.4f, u + 0.4f, v + 0.4f, cy + r);
    }

    /** A little gold figure on a black stand, won for something. */
    private static void figure(Indoors in, DrawList d, float u, float y, float v, int gold) {
        in.box(d, u, y + 0.06f, v, 0.07f, 0.06f, 0.07f, 0x1B1F22, DrawList.POLISHED);
        in.box(d, u, y + 0.13f, v, 0.045f, 0.012f, 0.045f, gold, DrawList.GOLD);
        in.box(d, u, y + 0.26f, v, 0.028f, 0.12f, 0.022f, gold, DrawList.GOLD);
        in.box(d, u, y + 0.41f, v, 0.025f, 0.03f, 0.025f, gold, DrawList.GOLD);
    }

    /** A cup on a stand, its two handles. */
    private static void cup(Indoors in, DrawList d, float u, float y, float v, int gold, int deep) {
        in.box(d, u, y + 0.04f, v, 0.09f, 0.04f, 0.09f, 0x2A1A12, DrawList.WOOD);
        in.box(d, u, y + 0.12f, v, 0.05f, 0.012f, 0.05f, deep, DrawList.GOLD);
        in.box(d, u, y + 0.18f, v, 0.016f, 0.05f, 0.016f, gold, DrawList.GOLD);
        in.box(d, u, y + 0.32f, v, 0.085f, 0.09f, 0.085f, gold, DrawList.GOLD);
        in.box(d, u, y + 0.42f, v, 0.095f, 0.012f, 0.095f, deep, DrawList.GOLD);
        in.box(d, u, y + 0.33f, v - 0.12f, 0.015f, 0.06f, 0.025f, gold, DrawList.GOLD);
        in.box(d, u, y + 0.33f, v + 0.12f, 0.015f, 0.06f, 0.025f, gold, DrawList.GOLD);
    }

    /** Floor, ceiling and walls, the glass doors' openings front and back and the lift's in one side. */
    /** Whether the next shell is built without its floor (the room lays its own, in parts that do not overlap). */
    private static boolean noFloor;

    private static void shell(Indoors in, int tile, boolean diagonal, int wall, int low, float lowMat) {
        DrawList d = in.still();
        float f = Indoors.FLOOR, h = in.high, w = Indoors.WALL, half = in.half, deep = in.deep;
        float tall = f + h + 1f, mid = f + h * 0.5f, dh = Indoors.DOOR_HALF, lh = Indoors.LIFT_HALF;
        int s = in.side;
        if (!noFloor) in.box(d, 0f, f - 0.15f, deep * 0.5f, half + w, 0.15f, deep * 0.5f, tile, DrawList.material(DrawList.TILES, diagonal ? 200 : 40));
        in.box(d, 0f, f + h + 0.15f, deep * 0.5f, half + w, 0.15f, deep * 0.5f, Street.scale(wall, 1.04f), DrawList.PLAIN);
        // the wall across from the lift
        in.box(d, -s * (half + w * 0.5f), mid, deep * 0.5f, w * 0.5f, h * 0.5f, deep * 0.5f, wall, DrawList.PLAIN);
        in.solid(Math.min(-s * half, -s * (half + w)), 0f, Math.max(-s * half, -s * (half + w)), deep, tall);
        // the lift's wall, in two, and over the lift's doors (whole, without a lift)
        float u0 = s * half, u1 = s * (half + w), uc = s * (half + w * 0.5f);
        float a = in.liftV - lh, b = in.liftV + lh;
        if (!in.hasLift) {
            in.box(d, uc, mid, deep * 0.5f, w * 0.5f, h * 0.5f, deep * 0.5f, wall, DrawList.PLAIN);
            in.solid(Math.min(u0, u1), 0f, Math.max(u0, u1), deep, tall);
            a = b = deep * 0.5f;
        } else {
            in.box(d, uc, mid, a * 0.5f, w * 0.5f, h * 0.5f, a * 0.5f, wall, DrawList.PLAIN);
            in.box(d, uc, mid, (b + deep) * 0.5f, w * 0.5f, h * 0.5f, (deep - b) * 0.5f, wall, DrawList.PLAIN);
            float over = f + Indoors.LIFT_HIGH;
            in.box(d, uc, (over + f + h) * 0.5f, in.liftV, w * 0.5f, (f + h - over) * 0.5f, lh, wall, DrawList.PLAIN);
            in.solid(Math.min(u0, u1), 0f, Math.max(u0, u1), a, tall);
            in.solid(Math.min(u0, u1), b, Math.max(u0, u1), deep, tall);
        }
        // the front and the back, each with its doorway in the middle (the back walled up when it has none)
        if (!in.backDoor) {
            in.box(d, 0f, mid, deep - w * 0.5f, half + w, h * 0.5f, w * 0.5f, wall, DrawList.PLAIN);
            in.solid(-(half + w), deep - w, half + w, deep, tall);
        }
        for (int k = 0; k < (in.backDoor ? 2 : 1); k++) {
            float v = k == 0 ? w * 0.5f : deep - w * 0.5f;
            float hw = (half + w - dh) * 0.5f, cu = dh + hw;
            for (int e = -1; e <= 1; e += 2) {
                in.box(d, e * cu, mid, v, hw, h * 0.5f, w * 0.5f, wall, DrawList.PLAIN);
                in.solid(Math.min(e * dh, e * (half + w)), v - w * 0.5f, Math.max(e * dh, e * (half + w)), v + w * 0.5f, tall);
            }
            float dtop = f + Indoors.DOOR_HIGH;
            in.box(d, 0f, (dtop + f + h) * 0.5f, v, dh, (f + h - dtop) * 0.5f, w * 0.5f, wall, DrawList.PLAIN);
            // the doorway's stone frame, inside
            float iv = k == 0 ? w + 0.03f : deep - w - 0.03f;
            for (int e = -1; e <= 1; e += 2)
                in.box(d, e * (dh + 0.07f), f + Indoors.DOOR_HIGH * 0.5f, iv, 0.07f, Indoors.DOOR_HIGH * 0.5f + 0.07f, 0.03f, 0xD8CDB8, DrawList.STONE);
            in.box(d, 0f, dtop + 0.07f, iv, dh + 0.14f, 0.07f, 0.03f, 0xD8CDB8, DrawList.STONE);
            // outside: the light of the street, or of the yard, soft (not a white blaze in the doorway)
            float ov = k == 0 ? -0.35f : deep + 0.35f;
            in.box(d, 0f, f + Indoors.DOOR_HIGH * 0.5f, ov, dh + 0.4f, Indoors.DOOR_HIGH * 0.5f + 0.3f, 0.05f,
                    k == 0 ? 0xA8977C : 0x8E9FA6, DrawList.GLOW);
        }
        // the panelling below a rail, round the hall, broken by the doorways
        float rail = 1.15f, ph = rail * 0.5f;
        panel(in, -s * (half - 0.02f), w, deep - w, true, f, ph, low, lowMat);
        panel(in, s * (half - 0.02f), w, a, true, f, ph, low, lowMat);
        panel(in, s * (half - 0.02f), b, deep - w, true, f, ph, low, lowMat);
        for (int e = -1; e <= 1; e += 2) {
            panel(in, w + 0.02f, e * dh, e * half, false, f, ph, low, lowMat);
            if (in.backDoor) panel(in, deep - w - 0.02f, e * dh, e * half, false, f, ph, low, lowMat);
        }
        if (!in.backDoor) panel(in, deep - w - 0.02f, -half, half, false, f, ph, low, lowMat);
        if (!in.hasLift) {
            in.box(d, 0f, f + 0.006f, w + 0.75f, 0.85f, 0.006f, 0.45f, 0x4A3628, DrawList.GRAIN);
            return;
        }
        // the lift's doors in a frame of brass (or steel)
        float fu = s * (half - 0.03f);
        for (int e = -1; e <= 1; e += 2)
            in.box(d, fu, f + Indoors.LIFT_HIGH * 0.5f, in.liftV + e * (lh + 0.07f), 0.03f, Indoors.LIFT_HIGH * 0.5f + 0.07f, 0.07f, in.frameColor, in.frameMat);
        in.box(d, fu, f + Indoors.LIFT_HIGH + 0.07f, in.liftV, 0.03f, 0.07f, lh + 0.14f, in.frameColor, in.frameMat);
        // the button's plate beside them, and the plate the floor lamps sit on
        in.box(d, s * (half - 0.015f), f + 1.3f, in.liftV + lh + 0.42f, 0.015f, 0.14f, 0.09f, in.frameColor, in.frameMat);
        in.box(d, s * (half - 0.015f), f + Indoors.LIFT_HIGH + 0.42f, in.liftV, 0.015f, 0.1f, in.floors * 0.1f + 0.12f, 0x2A2420, DrawList.PLAIN);
        // a mat inside the front door
        in.box(d, 0f, f + 0.006f, w + 0.75f, 0.85f, 0.006f, 0.45f, 0x4A3628, DrawList.GRAIN);
    }

    /** Panelling up to the rail on a wall at a (across if alongV, else in), from b0 to b1 along it. */
    private static void panel(Indoors in, float at, float b0, float b1, boolean alongV, float f, float ph, int low, float mat) {
        float lo = Math.min(b0, b1), hi = Math.max(b0, b1), mid = (lo + hi) * 0.5f, len = (hi - lo) * 0.5f;
        if (len < 0.05f) return;
        DrawList d = in.still();
        if (alongV) {
            in.box(d, at, f + ph, mid, 0.02f, ph, len, low, mat);
            in.box(d, at, f + ph * 2f + 0.02f, mid, 0.04f, 0.025f, len, Street.scale(low, 0.8f), DrawList.WOOD);
        } else {
            in.box(d, mid, f + ph, at, len, ph, 0.02f, low, mat);
            in.box(d, mid, f + ph * 2f + 0.02f, at, len, 0.025f, 0.04f, Street.scale(low, 0.8f), DrawList.WOOD);
        }
    }

    /** The cabin past the lift's doors: panelled walls, a mirror and a rail at the back, a lamp, the button plate. */
    private static void cabin(Indoors in) {
        DrawList d = in.still();
        float f = Indoors.FLOOR, w = Indoors.WALL, ch = Indoors.CAB_HIGH, cd = Indoors.CAB_DEEP, chf = Indoors.CAB_HALF;
        int s = in.side;
        float door = in.half + w, mid = door + cd * 0.5f, backU = door + cd;
        float tall = f + in.high + 1f;
        in.box(d, s * mid, f - 0.15f, in.liftV, cd * 0.5f + w, 0.15f, chf + w, 0x4A3A2E, DrawList.WOOD);
        in.box(d, s * mid, f + ch + 0.12f, in.liftV, cd * 0.5f + w, 0.12f, chf + w, 0x3A302A, DrawList.PLAIN);
        in.box(d, s * (backU + w * 0.5f), f + ch * 0.5f, in.liftV, w * 0.5f, ch * 0.5f, chf + w, in.cabColor, DrawList.WOOD);
        for (int e = -1; e <= 1; e += 2)
            in.box(d, s * (mid - 0.2f), f + ch * 0.5f, in.liftV + e * (chf + w * 0.5f), cd * 0.5f + 0.2f + w, ch * 0.5f, w * 0.5f, in.cabColor, DrawList.WOOD);
        // what she cannot go through: the back and the two sides
        in.solid(Math.min(s * backU, s * (backU + w)), in.liftV - chf - w, Math.max(s * backU, s * (backU + w)), in.liftV + chf + w, tall);
        for (int e = -1; e <= 1; e += 2) {
            float v0 = in.liftV + e * chf, v1 = in.liftV + e * (chf + w);
            in.solid(Math.min(s * in.half, s * backU), Math.min(v0, v1), Math.max(s * in.half, s * backU), Math.max(v0, v1), tall);
        }
        // the mirror and the rail on the back wall, the lamp overhead
        in.box(d, s * (backU - 0.02f), f + 1.65f, in.liftV, 0.02f, 0.75f, chf * 0.7f, 0x9FB4BC, DrawList.GLASS);
        in.box(d, s * (backU - 0.09f), f + 0.95f, in.liftV, 0.03f, 0.03f, chf * 0.85f, in.frameColor, in.frameMat);
        in.box(d, s * mid, f + ch - 0.03f, in.liftV, cd * 0.3f, 0.03f, chf * 0.55f, 0xFFF1D6, DrawList.GLOW);
        // the plate for the buttons, on the side wall by the doors
        in.box(d, s * (door + 0.35f), f + 1.05f + in.floors * 0.055f, in.liftV + chf - 0.02f, 0.11f, in.floors * 0.055f + 0.12f, 0.015f, 0x2A2622, DrawList.PLAIN);
    }

    /** So many lamps down the middle of the ceiling. */
    private static void lamps(Indoors in, int n) {
        DrawList d = in.still();
        float top = Indoors.FLOOR + in.high;
        for (int k = 0; k < n; k++) {
            float v = in.deep * (k + 1f) / (n + 1f);
            in.box(d, 0f, top - 0.05f, v, 0.36f, 0.03f, 0.36f, in.frameColor, in.frameMat);
            in.box(d, 0f, top - 0.1f, v, 0.3f, 0.03f, 0.3f, 0xFFE9BE, DrawList.GLOW);
        }
    }

    /**
     * What stands along the walls: laid along the wall across from the lift, and beside the lift
     * clear of its doors, a little apart, none in the way of the doorways.
     */
    private static void furnish(Indoors in, Random rnd, int low) {
        int[] kinds = {MAILBOXES, BENCH, PLANT, RADIATOR, PICTURE, BOARD};
        for (int k = kinds.length - 1; k > 0; k--) {
            int j = rnd.nextInt(k + 1), t = kinds[k];
            kinds[k] = kinds[j];
            kinds[j] = t;
        }
        // across from the lift: as many as fit
        float v = 1.9f + rnd.nextFloat() * 0.6f, end = in.deep - 1.9f;
        int s = -in.side;
        for (int kind : kinds) {
            float len = length(kind);
            if (v + len > end) break;
            piece(in, rnd, kind, s, v + len * 0.5f, low);
            v += len + 0.5f + rnd.nextFloat() * 0.8f;
        }
        // beside the lift: a plant on one side of it, a picture on the other, if there is room
        float a = in.liftV - Indoors.LIFT_HALF - 1.1f, b = in.liftV + Indoors.LIFT_HALF + 1.2f;
        if (a > 2.2f) piece(in, rnd, PLANT, in.side, a - 0.4f, low);
        if (b < in.deep - 2.2f) piece(in, rnd, rnd.nextBoolean() ? PICTURE : RADIATOR, in.side, b + 0.6f, low);
    }

    private static float length(int kind) {
        switch (kind) {
            case MAILBOXES: return 1.75f;
            case BENCH: return 1.6f;
            case PLANT: return 0.8f;
            case RADIATOR: return 1.1f;
            case PICTURE: return 1f;
            default: return 1.2f;
        }
    }

    /** One thing against the wall on side s (across), its middle so far in. */
    private static void piece(Indoors in, Random rnd, int kind, int s, float v, int low) {
        DrawList d = in.still();
        float f = Indoors.FLOOR, wallU = s * in.half;
        switch (kind) {
            case MAILBOXES: {
                // a bank of letter boxes, three rows, a slot and a name card each
                int cols = 5;
                float cw = 0.34f, rh = 0.24f, u = wallU - s * 0.08f;
                in.box(d, u - s * 0.0f, f + 1.62f, v, 0.08f, rh * 1.5f + 0.04f, cols * cw * 0.5f + 0.04f, 0x5A4032, DrawList.WOOD);
                for (int r = 0; r < 3; r++)
                    for (int c = 0; c < cols; c++) {
                        float bv = v + (c - (cols - 1) * 0.5f) * cw, by = f + 1.62f + (r - 1) * rh;
                        in.box(d, u - s * 0.07f, by, bv, 0.02f, rh * 0.5f - 0.02f, cw * 0.5f - 0.02f, in.frameColor, in.frameMat);
                        in.box(d, u - s * 0.09f, by + 0.05f, bv, 0.01f, 0.012f, cw * 0.3f, 0x1E1A16, DrawList.PLAIN);
                        in.box(d, u - s * 0.09f, by - 0.05f, bv, 0.01f, 0.025f, cw * 0.22f, 0xF2EBDA, DrawList.PLAIN);
                    }
                in.solid(Math.min(wallU, wallU - s * 0.2f), v - 0.9f, Math.max(wallU, wallU - s * 0.2f), v + 0.9f, f + 4f);
                break;
            }
            case BENCH: {
                float u = wallU - s * 0.28f;
                in.box(d, u, f + 0.48f, v, 0.24f, 0.04f, 0.78f, 0x8A5E3C, DrawList.WOOD);
                for (int e = -1; e <= 1; e += 2)
                    in.box(d, u, f + 0.22f, v + e * 0.66f, 0.2f, 0.22f, 0.04f, 0x3A2E26, DrawList.PLAIN);
                in.box(d, wallU - s * 0.05f, f + 0.85f, v, 0.03f, 0.2f, 0.78f, 0x8A5E3C, DrawList.WOOD);
                in.solid(Math.min(wallU, wallU - s * 0.52f), v - 0.8f, Math.max(wallU, wallU - s * 0.52f), v + 0.8f, f + 0.52f);
                break;
            }
            case PLANT: {
                // a clay pot, and a round bush in it
                float u = wallU - s * 0.42f;
                in.box(d, u, f + 0.3f, v, 0.28f, 0.3f, 0.28f, 0xB0613E, DrawList.STONE);
                in.box(d, u, f + 0.62f, v, 0.31f, 0.03f, 0.31f, 0x9A5234, DrawList.STONE);
                in.ball(d, u, f + 1.12f, v, 0.5f + rnd.nextFloat() * 0.12f, rnd.nextBoolean() ? 0x4F7A3A : 0x3E6B48, DrawList.MATTE);
                in.solid(Math.min(wallU, u - s * 0.4f), v - 0.4f, Math.max(wallU, u - s * 0.4f), v + 0.4f, f + 4f);
                break;
            }
            case RADIATOR: {
                float u = wallU - s * 0.08f;
                for (int k = 0; k < 9; k++)
                    in.box(d, u, f + 0.5f, v + (k - 4) * 0.11f, 0.05f, 0.34f, 0.04f, 0xEDE6D6, DrawList.PAINT);
                in.solid(Math.min(wallU, wallU - s * 0.16f), v - 0.5f, Math.max(wallU, wallU - s * 0.16f), v + 0.5f, f + 0.86f);
                break;
            }
            case PICTURE: {
                // a framed picture over the rail: a sea, a sky and a sail, in a few blocks
                float u = wallU - s * 0.03f, y = f + 2.15f;
                in.box(d, u, y, v, 0.02f, 0.42f, 0.5f, 0x4A3220, DrawList.WOOD);
                in.box(d, u - s * 0.02f, y + 0.12f, v, 0.01f, 0.24f, 0.42f, 0xF2C79A, DrawList.PLAIN);
                in.box(d, u - s * 0.02f, y - 0.2f, v, 0.01f, 0.14f, 0.42f, 0x3F7F94, DrawList.PLAIN);
                in.box(d, u - s * 0.025f, y - 0.03f, v + 0.1f, 0.01f, 0.16f, 0.07f, 0xFAF3E6, DrawList.PLAIN);
                break;
            }
            default: {
                // a notice board of cork with papers pinned to it
                float u = wallU - s * 0.03f, y = f + 1.75f;
                in.box(d, u, y, v, 0.02f, 0.38f, 0.55f, 0xB98B5A, DrawList.GRAIN);
                for (int k = 0; k < 4; k++)
                    in.box(d, u - s * 0.02f, y + (rnd.nextFloat() - 0.5f) * 0.36f, v + (k - 1.5f) * 0.26f, 0.008f,
                            0.1f + rnd.nextFloat() * 0.05f, 0.08f, k % 2 == 0 ? 0xF4EEDF : 0xF6E6A8, DrawList.PLAIN);
                break;
            }
        }
    }
}
