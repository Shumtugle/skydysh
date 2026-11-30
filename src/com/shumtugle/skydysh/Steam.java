package com.shumtugle.skydysh;

import java.util.Random;

/**
 * Steam off the water where something burning steps into it: puffs rising off the surface round
 * it, swelling and thinning as they go up, drifting a little; white going grey.
 */
final class Steam {
    private Steam() {
    }

    static final int MOST = 160;
    // each puff: x, y, z, its drift (x, z), its life left, its life all told
    private static final float[] p = new float[MOST * 7];
    private static int next, n;
    private static final Random rnd = new Random(0x57EA);
    /** How fast a puff rises; how long one lasts. */
    static final float RISE = 1.9f, LIFE = 1.2f;

    /** A puff off the water at (x, z), round so far from it. */
    static void puff(float x, float z, float round) {
        int k = next;
        next = (next + 1) % MOST;
        n = Math.max(n, next == 0 ? MOST : next);
        float a = rnd.nextFloat() * 6.283f, r = round * (0.4f + 0.6f * rnd.nextFloat());
        int o = k * 7;
        p[o] = x + (float) Math.cos(a) * r;
        p[o + 1] = City.WATER + 0.05f;
        p[o + 2] = z + (float) Math.sin(a) * r;
        p[o + 3] = (float) Math.cos(a) * 0.3f;
        p[o + 4] = (float) Math.sin(a) * 0.3f;
        float life = LIFE * (0.7f + 0.6f * rnd.nextFloat());
        p[o + 5] = life;
        p[o + 6] = life;
    }

    static void step(float dt) {
        for (int k = 0; k < n; k++) {
            int o = k * 7;
            if (p[o + 5] <= 0f) continue;
            p[o + 5] -= dt;
            p[o] += p[o + 3] * dt;
            p[o + 1] += RISE * dt;
            p[o + 2] += p[o + 4] * dt;
        }
    }

    static void draw(DrawList d, float ex, float ez) {
        for (int k = 0; k < n; k++) {
            int o = k * 7;
            float life = p[o + 5];
            if (life <= 0f) continue;
            float dx = p[o] - ex, dz = p[o + 2] - ez;
            if (dx * dx + dz * dz > 150f * 150f) continue;
            float u = life / p[o + 6];
            float s = (0.08f + 0.3f * (1f - u)) * Math.min(1f, u * 2.5f);
            d.box(p[o], p[o + 1], p[o + 2], s, s * 0.8f, s, null, Street.mix(0xA9B4BC, 0xE6ECF0, u), DrawList.MATTE);
        }
    }
}
