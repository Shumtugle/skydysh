package com.shumtugle.skydysh;

/**
 * Where the museum's things are: the block it stands in, right under the cable way's ropes, its
 * front on the square south of it; the dome over its hall on the ropes' line; the door under the
 * dome; the balcony along its gallery's upper floor; the hatch in the base of the square's
 * fountain. The building is a landmark's recipe (see Landmark.museum), in meters as they are here.
 */
final class Museum {
    private Museum() {
    }

    /** Its block, and the square before it. */
    static final int I = -8, J = 5, SQUARE_J = J - 1;
    /** The building's middle; its own frame runs x to the west, z to the south (the square). */
    static final float X = (I + 0.5f) * City.CELL, Z = J * City.CELL + City.FRONT + 18f;
    /** The dome's middle, on the cable way's line; the hall under it: half across, half deep, how high its walls. */
    static final float DOME_X = Mountain.CABLE_X, HALL_HALF = 8f, HALL_DEEP = 12f, HALL_HIGH = 14f;
    static final float DRUM_R = 6.4f, DRUM_HIGH = 4.2f, DOME_R = 6.25f, DOME_HIGH = 6.2f;
    /** The gallery, west of the hall: across from the hall's wall, its middle and half in depth (in its own frame), how high. */
    static final float WING_X0 = -6f, WING_X1 = 22f, WING_Z0 = -7f, WING_Z1 = 9f, WING_HIGH = 11f;
    /** The balcony (in its own frame): along the gallery's front, its floor, how far out. */
    static final float BALCONY_X0 = -2f, BALCONY_X1 = 13f, BALCONY_Y = 5.2f, BALCONY_OUT = 2.4f;
    /** The door under the dome: half its width, how high to the spring of its arch, the landing before it. */
    static final float DOOR_HALF = 1.6f, DOOR_HIGH = 3.6f, LANDING = 0.76f;

    /** The fountain's base in the square: how high, how far out; the hatch on its side toward the museum: half its width, how far out it slopes. */
    static final float BASE = 1.25f, BASE_R = 5f, HATCH_HALF = 1.15f, HATCH_OUT = 1.9f;

    /**
     * The blast at its door: the door and the lantern gone, embers behind the glass. The town's
     * cell of it is built again when this changes.
     */
    static boolean burnt;

    static void set(boolean b, City city) {
        if (burnt == b) return;
        burnt = b;
        float x0 = I * City.CELL + 1f, z0 = J * City.CELL + 1f;
        city.forget(x0, z0, x0 + 1f, z0 + 1f);
    }

    /** The balcony's middle, in the town. */
    static float balconyX() {
        return X - (BALCONY_X0 + BALCONY_X1) * 0.5f;
    }

    static float balconyZ() {
        return Z - WING_Z1 - BALCONY_OUT * 0.5f;
    }

    /** Whether (x, y, z) is on the balcony's floor. */
    static boolean onBalcony(float x, float y, float z) {
        return Math.abs(x - balconyX()) < (BALCONY_X1 - BALCONY_X0) * 0.5f && Math.abs(z - balconyZ()) < BALCONY_OUT * 0.5f + 0.2f
                && Math.abs(y - BALCONY_Y - City.WALK_TOP) < 0.5f;
    }

    /** Whether the square whose cell begins at (x0, z0) is the one before the museum. */
    static boolean square(float x0, float z0) {
        return City.index(x0 + 1f) == I && City.index(z0 + 1f) == SQUARE_J;
    }

    private static final int STONE = 0xD9CBB0, JOINT = 0xBFAF92, IRON = 0x33393E, EDGE = 0x59636A, BRASS = 0xC9A15A;

    /**
     * The base of the square's fountain: eight sides of dressed blocks in two courses with a ledge
     * on top, the basin standing on it; on the side toward the museum a sloping hatch between two
     * cheeks of stone, two leaves of iron with their rings. How high its top is.
     */
    static float base(City.Cell c, float x, float y, float z) {
        DrawList d = c.boxes;
        float side = BASE_R * 0.4142f;
        for (int k = 0; k < 4; k++) {
            float a = k * (float) (Math.PI / 4), ca = (float) Math.cos(a), sa = (float) Math.sin(a);
            float[] t = {ca, 0f, sa, 0f, 1f, 0f, -sa, 0f, ca};
            d.box(x, y + 0.3f, z, BASE_R, 0.3f, side, t, STONE, DrawList.STONE);
            d.box(x, y + 0.615f, z, BASE_R - 0.05f, 0.025f, side - 0.03f, t, JOINT, DrawList.STONE);
            d.box(x, y + 0.86f, z, BASE_R - 0.02f, 0.23f, side - 0.01f, t, STONE, DrawList.STONE);
            d.box(x, y + BASE - 0.08f, z, BASE_R + 0.14f, 0.08f, side + 0.07f, t, 0xE9E2C8, DrawList.STONE);
        }
        // upright joints of the blocks, on the sides one sees across the square
        for (int k = 0; k < 8; k++) {
            float a = k * (float) (Math.PI / 4), ca = (float) Math.cos(a), sa = (float) Math.sin(a);
            if (k == 2) continue;
            float[] t = {ca, 0f, sa, 0f, 1f, 0f, -sa, 0f, ca};
            for (int e = -1; e <= 1; e++) {
                float s = e * side * 0.62f;
                c.detail.box(x + ca * BASE_R + -sa * s, y + 0.3f, z + sa * BASE_R + ca * s, 0.015f, 0.28f, 0.02f, new float[] {ca, 0f, -sa, 0f, 1f, 0f, sa, 0f, ca}, JOINT, DrawList.STONE);
            }
        }
        // the hatch: its foot out toward the museum, its head at the base's side
        float z0 = z + BASE_R - 0.1f, z1 = z0 + HATCH_OUT, top = BASE - 0.2f, foot = 0.16f;
        for (int e = -1; e <= 1; e += 2) {
            float cx = x + e * (HATCH_HALF + 0.22f);
            // a cheek in three steps down
            for (int k = 0; k < 3; k++) {
                float h = top + 0.08f - (top - foot) * k / 3f, a = z0 + HATCH_OUT * k / 3f, b = z0 + HATCH_OUT * (k + 1) / 3f;
                d.box(cx, y + h * 0.5f, (a + b) * 0.5f, 0.22f, h * 0.5f, (b - a) * 0.5f, null, 0xE2D6BD, DrawList.STONE);
            }
        }
        d.box(x, y + 0.08f, z1 + 0.12f, HATCH_HALF + 0.44f, 0.08f, 0.16f, null, 0xE2D6BD, DrawList.STONE);
        float rise = top - foot, len = (float) Math.sqrt(rise * rise + HATCH_OUT * HATCH_OUT), co = HATCH_OUT / len, si = rise / len;
        // across x; up its slope's normal; along down the slope
        float[] slope = {1f, 0f, 0f, 0f, co, -si, 0f, si, co};
        float my = y + (top + foot) * 0.5f, mz = (z0 + z1) * 0.5f;
        d.box(x, my - 0.08f, mz, HATCH_HALF, 0.05f, len * 0.5f, slope, 0x15181A, DrawList.PAINT);
        for (int e = -1; e <= 1; e += 2) {
            float lx = x + e * HATCH_HALF * 0.5f, half = HATCH_HALF * 0.5f - 0.03f;
            leaf(d, lx, my, mz, half, len * 0.5f - 0.04f, slope, 0f, IRON, 0.04f);
            for (int q = -1; q <= 1; q++) leaf(d, lx, my, mz, half - 0.04f, 0.06f, slope, q * len * 0.34f, EDGE, 0.065f);
            // its ring, by the edge it opens at
            leaf(c.detail, x + e * 0.2f, my, mz, 0.09f, 0.13f, slope, len * 0.17f, BRASS, 0.09f);
        }
        return y + BASE;
    }

    /** A plate lying on the slope, so far down it from its middle, so far proud of it. */
    private static void leaf(DrawList d, float x, float y, float z, float hx, float hz, float[] slope, float down, int color, float proud) {
        d.box(x, y + slope[4] * proud * 0.5f + slope[5] * down, z + slope[7] * proud * 0.5f + slope[8] * down, hx, proud * 0.5f, hz, slope, color, DrawList.PAINT);
    }

    /** What stands in her way of the base and its hatch. */
    static void walls(City.Cell c, float x, float y, float z) {
        c.wall(x - BASE_R, z - BASE_R * 0.45f, x + BASE_R, z + BASE_R * 0.45f, y + BASE);
        c.wall(x - BASE_R * 0.45f, z - BASE_R, x + BASE_R * 0.45f, z + BASE_R, y + BASE);
        c.wall(x - BASE_R * 0.76f, z - BASE_R * 0.76f, x + BASE_R * 0.76f, z + BASE_R * 0.76f, y + BASE);
        // the hatch in three steps, each low enough to be walked up
        for (int k = 0; k < 3; k++)
            c.wall(x - HATCH_HALF - 0.44f, z + BASE_R - 0.1f, x + HATCH_HALF + 0.44f, z + BASE_R - 0.1f + HATCH_OUT * (3 - k) / 3f + (k == 0 ? 0.25f : 0f), y + 0.3f + 0.32f * k);
    }
}
