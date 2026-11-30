package com.shumtugle.skydysh;

/**
 * What a pickup carries in its bed for a job, and the one thing of it in her hands. A thing belongs
 * to its pickup, not to her: standing at the bed's back she takes out what the job wants, by
 * herself, and does the work with it; not used (she takes the wheel, the job is over), it goes back
 * of itself.
 *
 * The rope: carried coiled in her hand; a tap by the pickup to be towed ties it, from the pickup it
 * came out of to that one (see Tow).
 * The charge: on a call out, for the heap in the pass, in a box locked by four bolts in the bed
 * (see Bolts); carried in her hand, set against the heap (see Rescue), it does not come back.
 */
final class Kit {
    static final int NONE = 0, ROPE = 2, CHARGE = 3;

    /** What is in her hands, and the pickup it came out of. */
    int held = NONE;
    Pickup from;
    /** The rope tied between two pickups, for the tow (put back once the tow is over). */
    boolean tied;
    Pickup tiedFrom;
    /** The charge's box in the bed opened (its bolts drawn) this job, and the pickup it is in. */
    Pickup boxOpen;

    /** Whether thing k of pickup p is out of its bed now. */
    boolean outOf(Pickup p, int k) {
        return held == k && from == p || k == ROPE && tied && tiedFrom == p;
    }

    /** Thing k out of pickup p's bed into her hands (anything else she held back first). */
    void take(int k, Pickup p) {
        held = k;
        from = p;
    }

    /** What she holds back in its bed; the rope, while it tows, left on. */
    void putBackHands(City city) {
        held = NONE;
        from = null;
    }

    /** Everything out back in its bed: what she holds, the rope untied, the box shut. */
    void putBack(City city) {
        held = NONE;
        from = null;
        tied = false;
        tiedFrom = null;
        boxOpen = null;
    }

    // ---- drawn ----
    static final int HEMP = 0xC9A86A, HEMP_DARK = 0x9A7E48;

    private final float[] hand = new float[3];

    /** What she holds, in her hands. */
    void draw(DrawList d, Runner r) {
        if (held == ROPE) {
            r.bone("hand_l", hand);
            coil(d, hand[0], hand[1] - 0.25f, hand[2], r.heading);
        } else if (held == CHARGE) {
            r.bone("hand_l", hand);
            charge(d, hand[0], hand[1] - 0.2f, hand[2], r.heading, -1f);
        }
    }

    // the charge: red sticks, a black band round them, the fuse
    static final int STICK = 0xC8322A, BAND = 0x1B1B20, FUSE = 0xD9C9A6;

    /**
     * A charge at (x, y, z), upright, turned the way a: three red sticks bound with a black band, a
     * pale fuse out of its top; lit, (0 to 1 the time left) a spark at the fuse's end.
     */
    static void charge(DrawList d, float x, float y, float z, float a, float lit) {
        float sx = (float) Math.cos(a), sz = -(float) Math.sin(a), fx = (float) Math.sin(a), fz = (float) Math.cos(a);
        for (int k = -1; k <= 1; k++)
            d.box(x + sx * k * 0.11f, y, z + sz * k * 0.11f, 0.055f, 0.28f, 0.055f, null, STICK, DrawList.PAINT);
        d.box(x, y + 0.1f, z, Math.abs(sx) * 0.18f + Math.abs(fx) * 0.07f, 0.04f, Math.abs(sz) * 0.18f + Math.abs(fz) * 0.07f, null, BAND, DrawList.PLAIN);
        float fl = lit >= 0f ? 0.08f + 0.22f * lit : 0.3f;
        d.box(x, y + 0.28f + fl * 0.5f, z, 0.015f, fl * 0.5f, 0.015f, null, FUSE, DrawList.PLAIN);
        if (lit >= 0f) d.box(x, y + 0.28f + fl + 0.03f, z, 0.05f, 0.05f, 0.05f, null, 0xFFD45A, DrawList.GLOW);
    }

    /** A coil of rope hanging upright at (x, y, z), facing the way a. */
    static void coil(DrawList d, float x, float y, float z, float a) {
        float sx = (float) Math.cos(a), sz = -(float) Math.sin(a);
        for (int k = 0; k < 12; k++) {
            float u = k * (float) Math.PI / 6f, rr = 0.26f;
            float px = x + sx * (float) Math.cos(u) * rr, py = y + (float) Math.sin(u) * rr, pz = z + sz * (float) Math.cos(u) * rr;
            d.box(px, py, pz, 0.06f, 0.06f, 0.06f, null, k % 2 == 0 ? HEMP : HEMP_DARK, DrawList.PAINT);
        }
    }

    // the charge's box: olive steel, its bolts bright steel
    static final int BOX = 0x6E7D48, BOX_DARK = 0x56633A, BOLT = 0xC9CED2;
    private static final float[] lidTurn = new float[9];

    /**
     * The things in a pickup's bed: on a call out, the charge's box by the bed's front, shut by its
     * bolts or, opened, its lid up and the charge in it till taken; the rope coiled at its back.
     */
    void inBed(DrawList d, Pickup p, boolean towing, boolean blasting) {
        float fx = (float) Math.sin(p.heading), fz = (float) Math.cos(p.heading), sx = fz, sz = -fx;
        float bx = p.x - fx * 1.55f, by = p.y + 0.95f, bz = p.z - fz * 1.55f;
        if (blasting) {
            // across the bed by its front, a box a little over half a meter long
            float cx = bx + fx * 0.75f, cz = bz + fz * 0.75f, hy = 0.2f;
            d.box(cx, by + hy - 0.05f, cz, Math.abs(sx) * 0.42f + Math.abs(fx) * 0.24f, hy, Math.abs(sz) * 0.42f + Math.abs(fz) * 0.24f, null, BOX,
                    DrawList.POLISHED);
            boolean open = boxOpen == p;
            float top = by + hy * 2f - 0.05f;
            if (!open) {
                d.box(cx, top + 0.02f, cz, Math.abs(sx) * 0.44f + Math.abs(fx) * 0.26f, 0.025f, Math.abs(sz) * 0.44f + Math.abs(fz) * 0.26f, null,
                        BOX_DARK, DrawList.POLISHED);
                // the four bolts' heads, one at each side of the lid
                for (int k = 0; k < 4; k++) {
                    float u = k == 0 ? -0.3f : k == 1 ? 0.3f : k == 2 ? -0.1f : 0.1f, v = k < 2 ? 0f : k == 2 ? 0.2f : -0.2f;
                    d.box(cx + sx * u + fx * v, top + 0.06f, cz + sz * u + fz * v, 0.04f, 0.025f, 0.04f, null, BOLT, DrawList.POLISHED);
                }
            } else {
                // the lid up on its hinge at the box's front edge, standing
                float hx = cx + fx * 0.26f, hz = cz + fz * 0.26f;
                d.box(hx, top + 0.26f, hz, Math.abs(sx) * 0.44f + Math.abs(fx) * 0.025f, 0.26f, Math.abs(sz) * 0.44f + Math.abs(fz) * 0.025f, null,
                        BOX_DARK, DrawList.POLISHED);
                if (!outOf(p, CHARGE) && held != CHARGE)
                    charge(d, cx, by + 0.18f, cz, p.heading + 1.5708f, -1f);
            }
        }
        if (towing && !outOf(p, ROPE)) {
            // a ring lying flat at the bed's back corner
            float cx = bx - sx * 0.45f - fx * 0.8f, cz = bz - sz * 0.45f - fz * 0.8f;
            for (int k = 0; k < 10; k++) {
                float u = k * (float) Math.PI / 5f, cu = (float) Math.cos(u) * 0.3f, su = (float) Math.sin(u) * 0.3f;
                d.box(cx + fx * cu + sx * su, by - 0.1f, cz + fz * cu + sz * su, 0.07f, 0.06f, 0.07f, null, k % 2 == 0 ? HEMP : HEMP_DARK,
                        DrawList.PAINT);
            }
        }
    }
}
