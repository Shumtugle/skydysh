package com.shumtugle.skydysh;

/**
 * The winding stair of the old house: from the corner of its flat, by the shelf of books, up to
 * the hall behind the balcony on the fifth storey. Iron, a tread a step, a brass rail; in the flat
 * it goes up into a round opening in the ceiling, in the hall it comes up out of one in the floor,
 * railed round but for the way out. She goes round it by herself (see Runner.wind).
 */
final class Winder {
    private Winder() {
    }

    /** Where it stands: in the flat, in the hall (across, in). */
    static final float FLAT_U = -3.5f, FLAT_V = 7.06f, HALL_U = 3.4f, HALL_V = 1.78f;
    /** How far out its rail, her way round it; the opening's rim. */
    static final float R = 1.04f, WAY = 0.62f, RIM = 1.2f;
    /** The way onto it, as an angle (0 in from the front, a quarter turn across), in the flat and in the hall. */
    static final float FLAT_IN = 2.35f, HALL_OUT = -0.75f;
    /** Once round and a quarter up to the ceiling; so many steps. */
    static final float TURN = 2.5f * (float) Math.PI;
    static final int STEPS = 16;
    /** Seconds up or down through each room; how far under the hall's floor she is first seen. */
    static final float RIDE_S = 2.5f, UNDER = 2.7f;
    /** So near its middle she goes onto it; a step out from it she is set down. */
    static final float NEAR = 2.05f, OUT = 2.2f;

    private static final int IRON = 0x24423F, TREAD = 0x37615C, BRASS = 0xD9A93A, DARK = 0x120E0D;

    /** A box turned a (as the angles here) about the upright, its middle (u, v), lying radially: half out, half up, half round. */
    private static void turned(Indoors in, DrawList d, float u, float y, float v, float hr, float hy, float ht, float a, int color, int mat) {
        float ox = in.wx(0f, 0f), oz = in.wz(0f, 0f), su = (float) Math.sin(a), sv = (float) Math.cos(a);
        float rx = in.wx(su, sv) - ox, rz = in.wz(su, sv) - oz;
        d.box(in.wx(u, v), y, in.wz(u, v), hr, hy, ht, new float[] {rx, 0f, -rz, 0f, 1f, 0f, rz, 0f, rx}, color, mat);
    }

    /** A flat round thing: its middle, its top, its radius, half its height. */
    static void disc(Indoors in, DrawList d, float u, float top, float v, float r, float hh, int color, int mat) {
        int n = 9;
        float t = r * (float) Math.tan(Math.PI / (2 * n));
        for (int k = 0; k < n; k++) turned(in, d, u, top - hh, v, r, hh, t, (float) (k * Math.PI / n), color, mat);
    }

    /** In the flat: up into the ceiling. */
    static void flat(Indoors in, DrawList d) {
        float f = Indoors.FLOOR, high = in.high;
        d.box(in.wx(FLAT_U, FLAT_V), f + high * 0.5f, in.wz(FLAT_U, FLAT_V), 0.08f, high * 0.5f, 0.08f, null, IRON, DrawList.PAINT);
        for (int k = 0; k < STEPS; k++) {
            float a = FLAT_IN + TURN * (k + 0.5f) / STEPS, y = f + high * (k + 1f) / STEPS;
            float su = (float) Math.sin(a), sv = (float) Math.cos(a), mid = (R + 0.08f) * 0.5f;
            turned(in, d, FLAT_U + su * mid, y - 0.03f, FLAT_V + sv * mid, (R - 0.08f) * 0.5f, 0.03f, 0.2f, a, TREAD, DrawList.PAINT);
            turned(in, d, FLAT_U + su * (R - 0.02f), y - 0.03f, FLAT_V + sv * (R - 0.02f), 0.02f, 0.05f, 0.26f, a, BRASS, DrawList.GOLD);
            if (k > STEPS - 4) continue;
            turned(in, d, FLAT_U + su * R, y + 0.44f, FLAT_V + sv * R, 0.02f, 0.46f, 0.02f, a, IRON, DrawList.PAINT);
            // the rail from this post on to the next, a step higher
            float b = a + TURN / STEPS * 0.5f, len = R * TURN / STEPS * 0.5f;
            turned(in, d, FLAT_U + (float) Math.sin(b) * R, y + 0.9f + high / STEPS * 0.5f, FLAT_V + (float) Math.cos(b) * R, 0.03f, high / STEPS * 0.5f + 0.02f, len, b, BRASS, DrawList.GOLD);
        }
        disc(in, d, FLAT_U, f + high - 0.002f, FLAT_V, RIM, 0.03f, BRASS, DrawList.GOLD);
        disc(in, d, FLAT_U, f + high - 0.03f, FLAT_V, RIM - 0.1f, 0.03f, DARK, DrawList.PLAIN);
        in.solid(FLAT_U - R, FLAT_V - R, FLAT_U + R, FLAT_V + R, f + high);
    }

    /** In the hall: out of the floor, its first steps down lost in the dark; a rail round it but for the way out. */
    static void hall(Indoors in, DrawList d) {
        float f = Indoors.FLOOR + 0.02f;
        disc(in, d, HALL_U, f + 0.035f, HALL_V, RIM, 0.03f, BRASS, DrawList.GOLD);
        disc(in, d, HALL_U, f + 0.045f, HALL_V, RIM - 0.09f, 0.03f, DARK, DrawList.PLAIN);
        for (int k = 0; k < 7; k++) {
            float a = HALL_OUT - TURN * (k + 0.5f) / STEPS, mid = (R + 0.08f) * 0.5f;
            turned(in, d, HALL_U + (float) Math.sin(a) * mid, f + 0.05f - k * 0.001f, HALL_V + (float) Math.cos(a) * mid, (R - 0.1f) * 0.5f, 0.004f, 0.19f, a,
                    Street.mix(TREAD, DARK, Math.min(1f, 0.12f + k * 0.15f)), DrawList.PLAIN);
        }
        d.box(in.wx(HALL_U, HALL_V), f + 0.55f, in.wz(HALL_U, HALL_V), 0.07f, 0.55f, 0.07f, null, IRON, DrawList.PAINT);
        in.ball(d, HALL_U, f + 1.18f, HALL_V, 0.12f, BRASS, DrawList.RUBBER);
        int n = 18;
        for (int k = 0; k < n; k++) {
            float a = HALL_OUT + 0.62f + ((float) (2 * Math.PI) - 1.24f) * k / (n - 1f), rr = RIM - 0.04f;
            float su = (float) Math.sin(a) * rr, sv = (float) Math.cos(a) * rr;
            turned(in, d, HALL_U + su, f + 0.5f, HALL_V + sv, 0.018f, 0.5f, 0.018f, a, IRON, DrawList.PAINT);
            if (k == n - 1) break;
            float b = a + ((float) (2 * Math.PI) - 1.24f) / (n - 1f) * 0.5f;
            turned(in, d, HALL_U + (float) Math.sin(b) * rr, f + 1.02f, HALL_V + (float) Math.cos(b) * rr, 0.035f, 0.03f, rr * 0.17f, b, BRASS, DrawList.GOLD);
        }
        in.solid(HALL_U - R, HALL_V - R, HALL_U + R, HALL_V + R, f + 1.05f);
    }

    /** A brass chain across the way onto it, while it is not hers to take. */
    static void chain(Indoors in, DrawList d) {
        float f = Indoors.FLOOR;
        int n = 11;
        for (int k = 0; k <= n; k++) {
            float s = k / (float) n * 2f - 1f, a = FLAT_IN + s * 0.75f, y = f + 0.95f - 0.22f * (1f - s * s), rr = R + 0.08f;
            float u = FLAT_U + (float) Math.sin(a) * rr, v = FLAT_V + (float) Math.cos(a) * rr;
            turned(in, d, u, y, v, k % 2 == 0 ? 0.02f : 0.045f, 0.03f, 0.07f, a, BRASS, DrawList.GOLD);
            if (k == 0 || k == n) turned(in, d, u, f + 0.5f, v, 0.04f, 0.5f, 0.04f, a, IRON, DrawList.PAINT);
        }
    }

    /** Whether one at (x, z), headed so, is at the way onto it, going to it. */
    static boolean at(Indoors in, float x, float z, float heading, boolean flat) {
        float cu = flat ? FLAT_U : HALL_U, cv = flat ? FLAT_V : HALL_V, way = flat ? FLAT_IN : HALL_OUT;
        float du = in.u(x, z) - cu, dv = in.v(x, z) - cv, l = (float) Math.sqrt(du * du + dv * dv);
        if (l > NEAR || l < 1e-3f) return false;
        if ((du * Math.sin(way) + dv * Math.cos(way)) / l < 0.6f) return false;
        return Math.cos(heading - in.heading(-du, -dv)) > 0.35f;
    }

    /** Where she stands before it, so far out from its middle (x, z), and the way she faces there, toward it, into out. */
    static void before(Indoors in, boolean flat, float out, float[] at) {
        float cu = flat ? FLAT_U : HALL_U, cv = flat ? FLAT_V : HALL_V, way = flat ? FLAT_IN : HALL_OUT;
        float su = (float) Math.sin(way), sv = (float) Math.cos(way);
        at[0] = in.wx(cu + su * out, cv + sv * out);
        at[1] = in.wz(cu + su * out, cv + sv * out);
        at[2] = in.heading(-su, -sv);
    }

    /** Her onto it: up or down, in the flat or in the hall, from the way onto it or to it. */
    static void ride(Indoors in, Runner r, boolean flat, boolean up) {
        float cu = flat ? FLAT_U : HALL_U, cv = flat ? FLAT_V : HALL_V, f = Indoors.FLOOR;
        // up is on round the way the angles grow
        float a0, a1, y0, y1;
        if (flat) {
            a0 = FLAT_IN;
            a1 = FLAT_IN + TURN * 0.8f;
            y0 = f;
            y1 = f + in.high * 0.8f;
        } else {
            a0 = HALL_OUT - TURN * 0.7f;
            a1 = HALL_OUT;
            y0 = f - UNDER;
            y1 = f;
        }
        r.wind(in, cu, cv, WAY, up ? a0 : a1, up ? a1 : a0, up ? y0 : y1, up ? y1 : y0, RIDE_S);
    }

    /** The eye on her on it, from across the room: x, y, z, yaw, pitch. */
    static void eye(Indoors in, Runner r, boolean flat, float[] eye) {
        float eu = flat ? 1.7f : -2.9f, ev = flat ? 2.6f : 3.3f, ey = Indoors.FLOOR + (flat ? 1.9f : 2.9f);
        float tx = in.wx(flat ? FLAT_U : HALL_U, flat ? FLAT_V : HALL_V), tz = in.wz(flat ? FLAT_U : HALL_U, flat ? FLAT_V : HALL_V);
        eye[0] = in.wx(eu, ev);
        eye[1] = ey;
        eye[2] = in.wz(eu, ev);
        float dx = tx - eye[0], dz = tz - eye[2];
        eye[3] = (float) Math.atan2(dx, dz);
        float ty = Math.max(Indoors.FLOOR + 0.9f, Math.min(r.y + 1.3f, Indoors.FLOOR + 2.9f));
        eye[4] = (float) Math.atan2(ty - ey, Math.sqrt(dx * dx + dz * dz));
    }
}
