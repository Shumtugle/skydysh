package com.shumtugle.skydysh;

/**
 * The night drive test on her scooter: boards laid on trestles up over home's block. One from
 * the street up onto home's roof; across the roof; a long one up over the street behind to the
 * high roof in the next block's row; on that roof a low kicker at its far edge, and past it,
 * nothing but the courtyard far below and a lower roof on its other side to come down on.
 *
 * While the test is on (up), the boards are ground (see City.ground) and drawn; off, they are
 * gone. The checkpoints are where she must pass, in order; the last is the roof across the
 * courtyard. Fallen (to the street, into the courtyard), she is put back where the run is made
 * from: the bottom of the board she fell from, or home's roof for the long one and the leap.
 */
final class Course {
    private Course() {}

    /** The test is on: the boards stand. */
    static boolean up;

    /** The boards: from (x0, y0, z0) to (x1, y1, z1), so wide (half); laid straight, no turn in them. */
    static final float[][] BOARDS = {
        // from the street up onto home's roof, past the door, under the eaves' line
        {288f, 0.0f, 250.5f, 288f, 8.5f, 270.9f, 1.3f},
        // from home's roof's back over the street to the high roof in the next row
        {288f, 7.65f, 289.0f, 288f, 24.35f, 329.0f, 1.3f},
        // the kicker at the high roof's far edge
        {288f, 24.35f, 333.6f, 288f, 25.05f, 340.4f, 1.3f},
    };

    /** The checkpoints in order: (x, y, z), and the one she is put back at if she falls after it. */
    static final float[][] GATES = {
        {288f, 8.5f, 272f},
        {288f, 7.65f, 286f},
        {288f, 24.35f, 331f},
    };
    static final int[] BACK_TO = {0, 1, 1};
    /** Where the test begins: at the first board's foot, facing up it. */
    static final float START_X = 288f, START_Z = 247f, START_H = 0f;
    /** The landing: the roof across the courtyard (x0, z0, x1, z1), no lower than so. */
    static final float LAND_X0 = 285.6f, LAND_Z0 = 363.4f, LAND_X1 = 297.4f, LAND_Z1 = 375.6f, LAND_Y = 13.5f;
    /** The leap: from so far along to so far, the world slowed (see World). */
    static final float LEAP_FROM = 338f, LEAP_TO = 366f;
    /**
     * The eye for the leap: aside of her way, on the east, a little under her, looking west across
     * her path and up a little; the moon behind her, low over the roofs, filling half the sky.
     */
    static final float LEAP_EYE_X = 322f, LEAP_EYE_Y = 17f, LEAP_EYE_Z = 355f, LEAP_EYE_YAW = (float) (-Math.PI / 2), LEAP_EYE_PITCH = 0.17f;
    static final float MOON_FAR = 140f, MOON_R = 22f, LEAP_LENS = 2.4f;
    static final int MOON = 0xF6F8FF;
    private static final float[] ROUND = {1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f};

    /**
     * The moon for the leap: a great pale disc behind her path as the eye sees it, clean, so that
     * she crosses it as a shape; coming in as the leap does (k), so it is not there before or after.
     */
    static void moon(DrawList d, float k) {
        // along the leap eye's line through her path's middle, far off
        float dx = (float) Math.sin(LEAP_EYE_YAW) * (float) Math.cos(LEAP_EYE_PITCH), dy = (float) Math.sin(LEAP_EYE_PITCH),
                dz = (float) Math.cos(LEAP_EYE_YAW) * (float) Math.cos(LEAP_EYE_PITCH);
        float cx = LEAP_EYE_X + dx * MOON_FAR, cy = LEAP_EYE_Y + dy * MOON_FAR, cz = LEAP_EYE_Z + dz * MOON_FAR;
        float r = MOON_R * (0.6f + 0.4f * k);
        d.ellipsoid(cx, cy, cz, r * 0.05f, r, r, ROUND, Street.mix(0x1C2638, MOON, k), DrawList.GLOW);
    }

    /** How near a checkpoint counts as through it. */
    static final float GATE_R = 3.2f, GATE_UP = 2.5f;

    /** The highest board under (x, z) no higher than feet + reach, or below (none: below). */
    static float ground(float x, float z, float feet, float reach, float below) {
        float g = below;
        for (float[] b : BOARDS) {
            float dx = b[3] - b[0], dz = b[5] - b[2], len2 = dx * dx + dz * dz;
            float t = ((x - b[0]) * dx + (z - b[2]) * dz) / len2;
            if (t < 0f || t > 1f) continue;
            float px = b[0] + dx * t - x, pz = b[2] + dz * t - z;
            if (px * px + pz * pz > b[6] * b[6]) continue;
            float y = b[1] + (b[4] - b[1]) * t + 0.08f;
            if (y > g && y <= feet + reach) g = y;
        }
        return g;
    }

    /** Whether (x, y, z) is on the landing roof. */
    static boolean landed(float x, float y, float z) {
        return x > LAND_X0 && x < LAND_X1 && z > LAND_Z0 && z < LAND_Z1 && y > LAND_Y;
    }

    private static final float[] frame = new float[9];

    /**
     * The boards: planks of pale wood, a line of amber lights along each edge (at night they show
     * the way), trestles of dark timber down to whatever is under them every few meters.
     */
    static void draw(DrawList d, City city) {
        if (!up) return;
        for (float[] b : BOARDS) {
            float dx = b[3] - b[0], dy = b[4] - b[1], dz = b[5] - b[2];
            float flat = (float) Math.sqrt(dx * dx + dz * dz), len = (float) Math.sqrt(flat * flat + dy * dy);
            float yaw = (float) Math.atan2(dx, dz), pitch = (float) Math.atan2(dy, flat);
            float cy = (float) Math.cos(yaw), sy = (float) Math.sin(yaw), cp = (float) Math.cos(pitch), sp = (float) Math.sin(pitch);
            // x across, y up the board's face, z along it uphill (rows: world from local)
            frame[0] = cy; frame[1] = -sy * sp; frame[2] = sy * cp;
            frame[3] = 0f; frame[4] = cp; frame[5] = sp;
            frame[6] = -sy; frame[7] = -cy * sp; frame[8] = cy * cp;
            float mx = (b[0] + b[3]) * 0.5f, my = (b[1] + b[4]) * 0.5f, mz = (b[2] + b[5]) * 0.5f;
            d.box(mx, my, mz, b[6], 0.06f, len * 0.5f, frame, 0xC8A878, DrawList.WOOD);
            for (int e = -1; e <= 1; e += 2) {
                float ox = cy * e * (b[6] - 0.08f), oz = -sy * e * (b[6] - 0.08f);
                d.box(mx + ox, my + 0.09f, mz + oz, 0.04f, 0.03f, len * 0.5f, frame, 0xF6B54A, DrawList.GLOW);
            }
            // the trestles: a pair of legs every so far, from under the board to the ground
            int n = Math.max(1, (int) (flat / 5f));
            for (int k = 1; k <= n; k++) {
                float t = k / (n + 1f);
                float px = b[0] + dx * t, py = b[1] + dy * t, pz = b[2] + dz * t;
                float gy = city.ground(px, pz, py - 0.3f, 0f);
                if (py - gy < 0.6f) continue;
                for (int e = -1; e <= 1; e += 2) {
                    float lx = px + cy * e * (b[6] - 0.15f), lz = pz - sy * e * (b[6] - 0.15f);
                    d.box(lx, (py + gy) * 0.5f, lz, 0.08f, (py - gy) * 0.5f, 0.08f, null, 0x4A3A2C, DrawList.WOOD);
                }
                d.box(px, py - 0.12f, pz, b[6], 0.05f, 0.08f, null, 0x4A3A2C, DrawList.WOOD);
            }
        }
    }
}
