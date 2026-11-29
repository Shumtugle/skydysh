package com.shumtugle.skydysh;

/**
 * The volcano in the island's north, past the village and its fields: asleep, a great cone more
 * than twice the mountain's height, its flanks steepening as they rise (gentle grass at its foot,
 * dark rock, grey ash higher up, a band of red-brown stone round its rim), and at its top a crater:
 * a ring of rim, the inner walls going down to a dry floor of dark rock, boulders on it. No smoke,
 * no fire: it sleeps.
 *
 * Its height is worked out from a few rings, straight between them, and it is drawn in facets on
 * those same rings, so that what is drawn is what is stood on. Seen from anywhere, as the mountain.
 */
final class Volcano {
    private Volcano() {
    }

    /** Its middle, its foot's reach, its rim's height and how far out the rim is, the crater's floor (how far across, how deep under the rim). */
    static final float VX = 150f, VZ = 2040f, R = 580f, TOP = 360f, RIM = 120f, FLOOR = 58f, DEPTH = 82f;
    /** How the flank steepens: its height so far out of the rim goes as this power of what is left. */
    static final float CURVE = 1.5f;
    /** The rings the flank is worked out on (foot to rim), and the crater's inner wall (rim to floor). */
    static final int OUT_RINGS = 16, IN_RINGS = 4, SECTORS = 72;
    /** How steep a slope holds a pickup back: past the very foot, it does not drive up. */
    static final float CLIMB = 0.3f;

    // the rings from the foot in to the floor's edge: how far out, how high
    private static final float[] RR, RH;

    static {
        int n = OUT_RINGS + IN_RINGS + 1;
        RR = new float[n];
        RH = new float[n];
        for (int g = 0; g <= OUT_RINGS; g++) {
            float t = g / (float) OUT_RINGS;
            // closer together up toward the rim, where the flank bends most
            float r = R - (R - RIM) * (1f - (1f - t) * (1f - t));
            RR[g] = r;
            RH[g] = TOP * (float) Math.pow((R - r) / (R - RIM), CURVE);
        }
        for (int g = 1; g <= IN_RINGS; g++) {
            float t = g / (float) IN_RINGS;
            RR[OUT_RINGS + g] = RIM - (RIM - FLOOR) * t;
            // the inner wall: steep at the rim, easing to the floor
            RH[OUT_RINGS + g] = TOP - DEPTH * (1f - (1f - t) * (1f - t));
        }
    }

    /** Whether (x, z) is within its foot's reach. */
    static boolean near(float x, float z) {
        float dx = x - VX, dz = z - VZ;
        return dx * dx + dz * dz < R * R;
    }

    /** How high the volcano's ground is at (x, z): its flank, its crater; 0 off it. */
    static float ground(float x, float z) {
        float dx = x - VX, dz = z - VZ;
        if (Math.abs(dx) >= R || Math.abs(dz) >= R) return 0f;
        float r = (float) Math.sqrt(dx * dx + dz * dz);
        if (r >= R) return 0f;
        if (r <= FLOOR) return TOP - DEPTH;
        for (int g = 0; g + 1 < RR.length; g++)
            if (r <= RR[g] && r >= RR[g + 1]) {
                float t = (RR[g] - r) / (RR[g] - RR[g + 1]);
                return RH[g] + (RH[g + 1] - RH[g]) * t;
            }
        return TOP - DEPTH;
    }

    /** Whether the slope holds a pickup back going from (ox, oz) to (x, z): up the volcano past its very foot. */
    static boolean holds(float ox, float oz, float x, float z) {
        if (!near(x, z)) return false;
        float h = ground(x, z);
        // any rise at all: its foot is gentle, a frame's climb there is only millimeters
        return h > CLIMB && h > ground(ox, oz);
    }

    // ---- drawn ----
    private static DrawList drawn;

    /** The volcano, from anywhere. */
    static void draw(DrawList d) {
        if (drawn == null) {
            drawn = new DrawList();
            build(drawn);
        }
        d.append(drawn);
    }

    private static float noise(int k, int salt) {
        int h = k * 73856093 ^ salt * 19349663;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        h ^= h >>> 15;
        return (h & 0xFFFF) / 65535f;
    }

    /** The flank and the crater's wall in facets ring on ring, the floor, boulders on it. */
    private static void build(DrawList d) {
        for (int a = 0; a < SECTORS; a++) {
            float t = (a + 0.5f) * 2f * (float) Math.PI / SECTORS, s = (float) Math.sin(t), c = (float) Math.cos(t);
            // where the grass gives way to rock, the rock to ash, wandering a little round the cone
            float grassTo = 55f + noise(a, 3) * 30f + (float) Math.sin(t * 3f) * 10f;
            float ashFrom = 170f + noise(a, 4) * 40f;
            for (int g = 0; g + 1 < RR.length; g++) {
                float r0 = RR[g], r1 = RR[g + 1], h0 = RH[g], h1 = RH[g + 1], rm = (r0 + r1) * 0.5f, hm = (h0 + h1) * 0.5f;
                // rise per meter going in (down, inside the crater)
                float k = (h1 - h0) / (r0 - r1), norm = (float) Math.sqrt(1f + k * k);
                float wide = (float) Math.PI * Math.max(r0, r1) / SECTORS * 1.1f, longHalf = (r0 - r1) * 0.5f * norm * 1.03f, thick = 0.8f;
                // its own x along the ring, its z down the slope (out), its y out of it
                float zx = s / norm, zy = -k / norm, zz = c / norm;
                float yx = k * s / norm, yy = 1f / norm, yz = k * c / norm;
                float[] turn = {c, yx, zx, 0f, yy, zy, -s, yz, zz};
                float cx = VX + rm * s - yx * thick, cy = hm - yy * thick, cz = VZ + rm * c - yz * thick;
                boolean inner = g >= OUT_RINGS;
                int color;
                float mat;
                if (inner) {
                    color = Street.mix(0x4A4440, 0x5A524B, noise(a * 11 + g, 9));
                    mat = DrawList.STONE;
                } else if (hm > TOP - 26f) {
                    color = Street.mix(0x8A6A55, 0x7A5A48, noise(a * 13 + g, 5));
                    mat = DrawList.STONE;
                } else if (hm > ashFrom) {
                    color = Street.mix(0x7D746A, 0x8C8378, noise(a * 7 + g, 6));
                    mat = DrawList.GRAIN;
                } else if (hm > grassTo) {
                    color = Street.mix(0x55504A, 0x655D55, noise(a * 5 + g, 8));
                    mat = DrawList.STONE;
                } else {
                    color = Street.mix(0x6E9447, 0x7E9E52, noise(a * 5 + g, 7));
                    mat = DrawList.GRASS;
                }
                d.box(cx, cy, cz, wide, thick, longHalf, turn, color, mat);
            }
        }
        // the crater's floor: dark rock, flat, eight boxes turned round so that it is near round
        float fy = TOP - DEPTH;
        for (int q = 0; q < 4; q++) {
            float a = q * (float) Math.PI / 8f, cs = (float) Math.cos(a), sn = (float) Math.sin(a);
            float[] turn = {cs, 0f, sn, 0f, 1f, 0f, -sn, 0f, cs};
            d.box(VX, fy - 0.5f, VZ, FLOOR * 0.93f, 0.5f, FLOOR * 0.39f, turn, 0x4E4844, DrawList.STONE);
            d.box(VX, fy - 0.5f, VZ, FLOOR * 0.39f, 0.5f, FLOOR * 0.93f, turn, 0x4E4844, DrawList.STONE);
        }
        // boulders on it, fallen from the walls
        for (int q = 0; q < 14; q++) {
            float a = noise(q, 21) * 6.283f, r = 8f + noise(q, 22) * (FLOOR - 12f), sz = 1.2f + noise(q, 23) * 2.6f;
            float bx = VX + r * (float) Math.sin(a), bz = VZ + r * (float) Math.cos(a), turn = noise(q, 24) * 3f;
            float cs = (float) Math.cos(turn), sn = (float) Math.sin(turn);
            d.box(bx, fy + sz * 0.45f, bz, sz, sz * 0.6f, sz * 0.8f, new float[]{cs, 0f, sn, 0f, 1f, 0f, -sn, 0f, cs},
                    Street.mix(0x3E3936, 0x5A534D, noise(q, 25)), DrawList.STONE);
        }
    }
}
