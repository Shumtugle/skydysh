package com.shumtugle.skydysh;

/**
 * The village's feast on the night of the motocross: a mast in the square's middle, a lamp like
 * a star on its top and ribbons down it; from it garlands of coloured bulbs out to posts round the
 * square, paper lanterns on the posts, little flags strung under every other garland, all of it
 * swaying a little. Up only while the motocross is on.
 *
 * And the way she is shown it, coming into the village in the pickup: the eye leaves her, goes
 * once round the square near its edge, low at first (a brum's waist) and rising as it goes (to
 * a brum's shoulder), looking in at the feast, and comes back to her. A touch cuts it short.
 */
final class Feast {
    private Feast() {}

    /** The mast: how high; the posts round the square: how far out, how high, at which bearings (clear of the roads). */
    static final float MAST = 10.5f, POST_R = 14.6f, POST = 6.6f;
    static final float[] POSTS = {0.6f, 1.3f, 2.0f, 2.7f, 3.6f, 4.3f, 5.8f};
    /** How far a garland sags; a bulb every so far along it. */
    static final float SAG = 0.9f, BULB = 0.85f;
    /** The bulbs' colours, in turn along a garland. */
    static final int[] BULBS = {0xFFD25A, 0xFF5A5A, 0x6AD8FF, 0x9CFF6A, 0xFF8AD8};
    static final int[] FLAGS = {0xD94A3A, 0xF2C230, 0x3E8CC8, 0x4FA35A, 0xF0E6D2};

    /** The round: how long; how far out from the middle; the eye's height at its start and its end; how long it eases in and out. */
    static final float ORBIT_S = 8f, ORBIT_R = 13.2f, LOW = 1.1f, HIGH = 2.1f, EASE = 0.9f;
    /** Begun when she comes so near the square's middle in the pickup. */
    static final float NEAR = 48f;

    static float cx() {
        return City.villageX();
    }

    static float cz() {
        return City.VILLAGE_Z;
    }

    /** The feast drawn: the mast, the garlands, the lanterns, the flags. */
    static void draw(DrawList d, float time, float ex, float ez) {
        if (!Course.up) return;
        float x0 = cx(), z0 = cz(), dx = ex - x0, dz = ez - z0;
        if (dx * dx + dz * dz > 400f * 400f) return;
        float g = City.WALK_TOP;
        int wood = 0x6A4A30, iron = 0x2B2F3A;
        // the mast, ribbons wound down it, the star on top
        d.box(x0, g + MAST * 0.5f, z0, 0.16f, MAST * 0.5f, 0.16f, null, wood, DrawList.WOOD);
        d.box(x0, g + 0.3f, z0, 0.5f, 0.3f, 0.5f, null, 0x8A3A2C, DrawList.PAINT);
        for (int k = 0; k < 14; k++) {
            float y = g + 1f + k * 0.6f, a = k * 0.9f + time * 0.4f;
            d.box(x0 + (float) Math.sin(a) * 0.17f, y, z0 + (float) Math.cos(a) * 0.17f, 0.04f, 0.22f, 0.04f, null, FLAGS[k % FLAGS.length], DrawList.PAINT);
        }
        float tw = 0.75f + 0.25f * (float) Math.sin(time * 3.1f);
        d.box(x0, g + MAST + 0.35f, z0, 0.32f, 0.32f, 0.32f, null, Street.mix(0xB88A30, 0xFFE9A0, tw), DrawList.GLOW);
        for (int k = 0; k < 4; k++) {
            float a = k * (float) Math.PI * 0.25f;
            d.box(x0 + (float) Math.sin(a) * 0.45f, g + MAST + 0.35f, z0 + (float) Math.cos(a) * 0.45f, 0.08f, 0.08f, 0.08f, null, 0xFFE9A0, DrawList.GLOW);
        }
        // the posts, a lantern on each, a garland from each to the mast
        for (int p = 0; p < POSTS.length; p++) {
            float b = POSTS[p], px = x0 + (float) Math.sin(b) * POST_R, pz = z0 + (float) Math.cos(b) * POST_R;
            d.box(px, g + POST * 0.5f, pz, 0.09f, POST * 0.5f, 0.09f, null, iron, DrawList.PAINT);
            float sway = 0.05f * (float) Math.sin(time * 1.7f + p);
            d.box(px + sway, g + POST - 0.45f, pz, 0.26f, 0.32f, 0.26f, null, p % 2 == 0 ? 0xFF7A3A : 0xFFC85A, DrawList.GLOW);
            d.box(px + sway, g + POST - 0.05f, pz, 0.2f, 0.04f, 0.2f, null, iron, DrawList.PAINT);
            garland(d, time, p, px, g + POST, pz, x0, g + MAST - 0.6f, z0, p % 2 == 0);
        }
    }

    /** A garland from (ax, ay, az) to (bx, by, bz), sagging, swaying, its bulbs lit in turn; little flags under it if flagged. */
    private static void garland(DrawList d, float time, int p, float ax, float ay, float az, float bx, float by, float bz, boolean flagged) {
        float dx = bx - ax, dz = bz - az, len = (float) Math.sqrt(dx * dx + dz * dz);
        int n = Math.max(2, (int) (len / BULB));
        float sway = 0.12f * (float) Math.sin(time * 1.3f + p * 0.8f);
        for (int k = 1; k < n; k++) {
            float t = k / (float) n, sag = SAG * 4f * t * (1f - t);
            float x = ax + dx * t + (-dz / len) * sway * 4f * t * (1f - t), z = az + dz * t + (dx / len) * sway * 4f * t * (1f - t);
            float y = ay + (by - ay) * t - sag;
            // the bulbs breathe in a wave running along the garland
            float lit = 0.55f + 0.45f * (float) Math.sin(time * 2.4f - k * 0.7f + p);
            int c = BULBS[(k + p) % BULBS.length];
            d.box(x, y - 0.1f, z, 0.07f, 0.09f, 0.07f, null, Street.mix(Street.scale(c, 0.35f), c, lit), DrawList.GLOW);
            if (flagged && (k & 1) == 0) {
                float[] fr = {dx / len, 0f, -dz / len, 0f, 1f, 0f, dz / len, 0f, dx / len};
                d.box(x, y - 0.32f, z, 0.22f, 0.2f, 0.012f, fr, FLAGS[(k / 2 + p) % FLAGS.length], DrawList.PAINT);
            }
        }
    }

    /**
     * The eye going round the square t seconds in, starting at the bearing a0 (from the middle),
     * into out (x, y, z, yaw, pitch).
     */
    static void eye(float t, float a0, float[] out) {
        float u = Math.max(0f, Math.min(1f, t / ORBIT_S)), e = u * u * (3f - 2f * u);
        float a = a0 + e * 2f * (float) Math.PI, x0 = cx(), z0 = cz();
        float x = x0 + (float) Math.sin(a) * ORBIT_R, z = z0 + (float) Math.cos(a) * ORBIT_R;
        float y = City.WALK_TOP + LOW + (HIGH - LOW) * u;
        // looking in across the square, at the garlands' middle height, a little ahead round the way
        float la = a + 0.35f, tx = x0 + (float) Math.sin(la) * 2f, tz = z0 + (float) Math.cos(la) * 2f, ty = City.WALK_TOP + 3.2f;
        out[0] = x;
        out[1] = y;
        out[2] = z;
        out[3] = (float) Math.atan2(tx - x, tz - z);
        out[4] = (float) Math.atan2(ty - y, Math.hypot(tx - x, tz - z));
    }
}
