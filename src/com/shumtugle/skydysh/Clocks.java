package com.shumtugle.skydysh;

/**
 * The town's clocks, their hands drawn anew every frame. Two times are kept: the town's, which
 * is the story's (each story begins at an hour of its own and runs on as it is played), and the
 * time of the one who holds the phone. The town's old clocks, the town hall's and the old town's
 * tower, show the town's on a face with hands; the spire of the stacks shows the other in lit
 * figures, as the dispatch's screen does: hands for the story, figures for the world outside it.
 */
final class Clocks {
    /** A face with hands; a face of lit figures. */
    static final int HANDS = 0, FIGURES = 1;
    /** Each clock: where its face's middle is (x, y, z), the way it faces (x, z), its radius (half its height), its kind. */
    static final int CLOCK = 7;

    /** The town's time and the real one, as minutes of the day; whether the figures' colon is lit. */
    static float town = 20 * 60 + 50, real;
    static boolean colon;

    private static final float[] ROT = new float[9];

    /** The hands (or the figures) of clock k of the list, at its time. */
    static void draw(DrawList d, float[] c, int k) {
        int o = k * CLOCK;
        float x = c[o], y = c[o + 1], z = c[o + 2], nx = c[o + 3], nz = c[o + 4], r = c[o + 5];
        if (c[o + 6] == HANDS) hands(d, x, y, z, nx, nz, r, town);
        else figures(d, x, y, z, nx, nz, r, real);
    }

    /** Two hands on a face, at minutes of the day: the hour's short and broad, the minute's long. */
    static void hands(DrawList d, float x, float y, float z, float nx, float nz, float r, float minutes) {
        float m = ((minutes % 1440f) + 1440f) % 1440f;
        float hourTurn = (m / 60f % 12f) / 12f, minuteTurn = (m % 60f) / 60f;
        hand(d, x, y, z, nx, nz, hourTurn, r * 0.55f, r * 0.1f, 0.03f);
        hand(d, x, y, z, nx, nz, minuteTurn, r * 0.85f, r * 0.06f, 0.055f);
        // the boss the hands turn on
        d.box(x + nx * 0.08f, y, z + nz * 0.08f, r * 0.07f, r * 0.07f, r * 0.07f, null, 0x23262C, DrawList.PLAIN);
    }

    /** One hand, turned so far round from twelve (0 to 1, clockwise as seen), so long, so broad, so far off the face. */
    private static void hand(DrawList d, float x, float y, float z, float nx, float nz, float turn, float len, float broad, float off) {
        double a = turn * 2 * Math.PI;
        float s = (float) Math.sin(a), co = (float) Math.cos(a);
        // as seen from before the face: its right
        float rx = -nz, rz = nx;
        // the hand's own axes: across it (to its left, so the three make a right-handed turn),
        // along it (up the face at twelve), out of the face
        float ax = -rx * co, ay = s, az = -rz * co;
        float bx = rx * s, by = co, bz = rz * s;
        ROT[0] = ax; ROT[1] = bx; ROT[2] = nx;
        ROT[3] = ay; ROT[4] = by; ROT[5] = 0f;
        ROT[6] = az; ROT[7] = bz; ROT[8] = nz;
        float h = len * 0.5f - broad;
        d.box(x + bx * h + nx * off, y + by * h, z + bz * h + nz * off, broad, len * 0.5f + broad, 0.02f, ROT, 0x23262C, DrawList.PLAIN);
    }

    // the seven strokes of a figure, as which of them each figure lights: a top, b top right,
    // c bottom right, d bottom, e bottom left, f top left, g middle
    private static final int[] SEGMENTS = {0x3F, 0x06, 0x5B, 0x4F, 0x66, 0x6D, 0x7D, 0x07, 0x7F, 0x6F};
    private static final int LIT = 0x5CF2FF, DIM = 0x163A44;

    /** Four lit figures and a colon, hours and minutes, across a face r high (half), on a dark board. */
    static void figures(DrawList d, float x, float y, float z, float nx, float nz, float r, float minutes) {
        int m = (int) (((minutes % 1440f) + 1440f) % 1440f);
        int[] f = {m / 600, m / 60 % 10, m % 60 / 10, m % 10};
        float rx = -nz, rz = nx;
        float fh = r * 0.8f, fw = fh * 0.55f, th = fh * 0.1f, gap = fw * 0.45f;
        float width = 4 * fw * 2f + 3 * gap + gap * 1.2f;
        // the board behind
        panel(d, x - nx * 0.02f, y, z - nz * 0.02f, rx, rz, nx, nz, width * 0.5f + r * 0.25f, r, 0.04f, 0x0C0E14, DrawList.PLAIN);
        float u = -width * 0.5f + fw;
        for (int k = 0; k < 4; k++) {
            figure(d, x + rx * u, y, z + rz * u, rx, rz, nx, nz, fw, fh, th, SEGMENTS[f[k]]);
            u += fw * 2f + gap;
            if (k == 1) {
                // the colon, lit every other second
                int col = colon ? LIT : DIM;
                for (int e = -1; e <= 1; e += 2)
                    panel(d, x + rx * (u - gap * 0.4f) + nx * 0.03f, y + e * fh * 0.35f, z + rz * (u - gap * 0.4f) + nz * 0.03f, rx, rz, nx, nz, th, th, 0.02f, col, DrawList.GLOW);
                u += gap * 1.2f;
            }
        }
    }

    private static void figure(DrawList d, float x, float y, float z, float rx, float rz, float nx, float nz, float fw, float fh, float th, int lit) {
        // each stroke: its middle (across, up), whether it lies across, then lit or dim
        float[][] at = {{0, fh}, {fw, fh * 0.5f}, {fw, -fh * 0.5f}, {0, -fh}, {-fw, -fh * 0.5f}, {-fw, fh * 0.5f}, {0, 0}};
        boolean[] across = {true, false, false, true, false, false, true};
        for (int s = 0; s < 7; s++) {
            boolean on = (lit & (1 << s)) != 0;
            float u = at[s][0], v = at[s][1];
            float hu = across[s] ? fw - th : th, hv = across[s] ? th : fh * 0.5f - th;
            panel(d, x + rx * u + nx * 0.03f, y + v, z + rz * u + nz * 0.03f, rx, rz, nx, nz, hu, hv, 0.02f, on ? LIT : DIM, on ? DrawList.GLOW : DrawList.PLAIN);
        }
    }

    /** A flat box on a face: so wide across it (hu), so high (hv), so thick out of it. */
    private static void panel(DrawList d, float x, float y, float z, float rx, float rz, float nx, float nz, float hu, float hv, float hn, int color, int material) {
        float hx = Math.abs(rx) * hu + Math.abs(nx) * hn, hz = Math.abs(rz) * hu + Math.abs(nz) * hn;
        d.box(x, y, z, hx, hv, hz, null, color, material);
    }
}
