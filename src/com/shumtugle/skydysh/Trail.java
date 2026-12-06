package com.shumtugle.skydysh;

import java.util.Random;

/**
 * The trail from the moto club back toward the town: out of the club's gate south across the
 * plain, over three earth mounds in a row, up the ridge's slope and over its crest (a scooter may
 * climb it here), down through a grove of trees to the canal's north quay; there a kicker of
 * planks right at the coping, the railing opened for it, and across the water on the south quay a
 * landing ramp down to the fields before the town.
 *
 * A strip of worked earth along it, a few marker posts; the kicker and the landing are ground
 * (see ground), the mounds too. Three lights before the kicker, the middle one green when the
 * speed will carry a scooter over the water.
 */
final class Trail {
    private Trail() {
    }

    /** Its corners (x, z) from the club's gate to the fields past the canal; its half width. */
    static final float[][] WAY = {
        {-190f, 1232f}, {-182f, 1160f}, {-170f, 1080f}, {-160f, 1010f}, {-156f, 960f}, {-154f, 900f},
        {-151f, 856f}, {-150f, 830f}, {-150f, 812f}, {-150f, 789f}, {-150f, 765f}, {-140f, 725f},
        {-128f, 672f}, {-128f, 646f},
    };
    static final float W = 2.6f;

    /** The mounds on the plain: middle (z), half their length, height. */
    static final float[][] MOUNDS = {{1132f, 7f, 2.2f}, {1100f, 6f, 3.0f}, {1066f, 7f, 2.0f}};

    // the jump: the canal's line here (z), the quays' edges either side; the kicker from its foot to
    // its lip at the north coping, how high; the landing from the south coping, how high there, to its foot
    static final float JUMP_X = -150f;
    static final float WATER_Z = Canal.ROAD_Z, NORTH_EDGE = WATER_Z + Canal.HALF + Canal.COPING, SOUTH_EDGE = WATER_Z - Canal.HALF - Canal.COPING;
    static final float KICK_FOOT = NORTH_EDGE + 6.5f, KICK_LIP = NORTH_EDGE + 0.3f, KICK_HIGH = 3.0f;
    static final float LAND_TOP = SOUTH_EDGE - 0.2f, LAND_HIGH = 1.7f, LAND_FOOT = SOUTH_EDGE - 12f;
    static final float RAMP_HALF = 1.9f;
    /** The least speed at the kicker's foot to come down on the landing. */
    static final float JUMP_MIN = 16f;
    /** The lights before the kicker: how far before its foot, how far aside. */
    static final float LIGHTS_BEFORE = 22f, LIGHTS_ASIDE = 3.6f;

    static boolean near(float x, float z, float more) {
        return x > -200f - more && x < -120f + more && z > 640f - more && z < 1240f + more;
    }

    /** Whether (x, z) is on the trail's strip (with so much more round it). */
    static boolean on(float x, float z, float more) {
        if (!near(x, z, more + 4f)) return false;
        for (int k = 0; k + 1 < WAY.length; k++) {
            float ax = WAY[k][0], az = WAY[k][1], dx = WAY[k + 1][0] - ax, dz = WAY[k + 1][1] - az, l2 = dx * dx + dz * dz;
            float t = Math.max(0f, Math.min(1f, ((x - ax) * dx + (z - az) * dz) / l2));
            float ex = ax + dx * t - x, ez = az + dz * t - z;
            if (ex * ex + ez * ez < (W + more) * (W + more)) return true;
        }
        return false;
    }

    /** Whether (x, z) is in the gap opened in the canal's railing for the jump. */
    static boolean gap(float x, float z) {
        return Math.abs(x - JUMP_X) < RAMP_HALF + 0.6f && Math.abs(z - WATER_Z) < Canal.HALF + Canal.COPING + 1f;
    }

    /** What the trail lays on the ground at (x, z): its mounds, its kicker, its landing; 0 off them. */
    static float ground(float x, float z) {
        if (!near(x, z, 2f)) return 0f;
        float h = 0f;
        if (Math.abs(x - JUMP_X) < RAMP_HALF) {
            if (z <= KICK_FOOT && z >= KICK_LIP) h = KICK_HIGH * (KICK_FOOT - z) / (KICK_FOOT - KICK_LIP);
            if (z <= LAND_TOP && z >= LAND_FOOT) h = Math.max(h, LAND_HIGH * (z - LAND_FOOT) / (LAND_TOP - LAND_FOOT));
        }
        if (z > 1050f && z < 1150f && on(x, z, 0f)) {
            for (float[] m : MOUNDS) {
                float t = Math.abs(z - m[0]) / m[1];
                if (t < 1f) h = Math.max(h, m[2] * (0.5f + 0.5f * (float) Math.cos(Math.PI * t)));
            }
        }
        return h;
    }

    /** The trail's way as it goes at (x, z): its heading (sine to x). */
    static float heading(int k) {
        int a = Math.max(0, Math.min(WAY.length - 2, k));
        return (float) Math.atan2(WAY[a + 1][0] - WAY[a][0], WAY[a + 1][1] - WAY[a][1]);
    }

    /** For the stand's rider: a point so far on along the trail from where it is nearest (x, z), into out. */
    static void ahead(float x, float z, float far, float[] out) {
        int best = 0;
        float bt = 0f, bd = 1e9f;
        for (int k = 0; k + 1 < WAY.length; k++) {
            float ax = WAY[k][0], az = WAY[k][1], dx = WAY[k + 1][0] - ax, dz = WAY[k + 1][1] - az, l2 = dx * dx + dz * dz;
            float t = Math.max(0f, Math.min(1f, ((x - ax) * dx + (z - az) * dz) / l2));
            float ex = ax + dx * t - x, ez = az + dz * t - z, dd = ex * ex + ez * ez;
            if (dd < bd) {
                bd = dd;
                best = k;
                bt = t;
            }
        }
        float left = far;
        int k = best;
        float t = bt;
        while (k + 1 < WAY.length) {
            float dx = WAY[k + 1][0] - WAY[k][0], dz = WAY[k + 1][1] - WAY[k][1], l = (float) Math.hypot(dx, dz);
            float rest = (1f - t) * l;
            if (rest >= left) {
                t += left / l;
                out[0] = WAY[k][0] + dx * t;
                out[1] = WAY[k][1] + dz * t;
                return;
            }
            left -= rest;
            k++;
            t = 0f;
        }
        out[0] = WAY[WAY.length - 1][0];
        out[1] = WAY[WAY.length - 1][1];
    }

    // ---- drawn ----
    private static DrawList drawn;

    /** The trail, when she is within sight of it. */
    static void draw(DrawList d, City city, float x, float z) {
        if (x < -800f || x > 500f || z < 300f || z > 1700f) return;
        if (drawn == null) {
            drawn = new DrawList();
            build(drawn, city);
        }
        d.append(drawn);
    }

    // the grove: so many trees, between so near and so far either side of the trail, from z to z
    static final int GROVE = 46;
    static final float GROVE_NEAR = 6f, GROVE_FAR = 34f, GROVE_FROM = 800f, GROVE_TO = 884f;

    /** Where the grove's trees stand (x, z), worked out once. */
    static float[][] trees() {
        Random rnd = new Random(0x7EE5L);
        float[][] t = new float[GROVE][];
        for (int k = 0; k < GROVE; k++) {
            float z = GROVE_FROM + rnd.nextFloat() * (GROVE_TO - GROVE_FROM);
            float side = rnd.nextBoolean() ? 1f : -1f, off = GROVE_NEAR + rnd.nextFloat() * (GROVE_FAR - GROVE_NEAR);
            t[k] = new float[] {-150.5f + side * off, z, 6f + rnd.nextFloat() * 4f};
        }
        return t;
    }

    private static void build(DrawList d, City city) {
        int earth = 0x7A5236, post = 0xE8E4DA, plank = 0xA67C52, steel = 0x3C444A;
        // the strip along it, in short pieces lying on the ground as it goes, tilted to it
        for (int k = 0; k + 1 < WAY.length; k++) {
            float ax = WAY[k][0], az = WAY[k][1], bx = WAY[k + 1][0], bz = WAY[k + 1][1];
            float l = (float) Math.hypot(bx - ax, bz - az);
            int n = Math.max(1, Math.round(l / 1.5f));
            float fx = (bx - ax) / l, fz = (bz - az) / l;
            for (int q = 0; q < n; q++) {
                float t0 = q / (float) n, t1 = (q + 1) / (float) n;
                float x0 = ax + (bx - ax) * t0, z0 = az + (bz - az) * t0, x1 = ax + (bx - ax) * t1, z1 = az + (bz - az) * t1;
                // no strip over the water, nor on the ramps (they are drawn as planks)
                if (Math.abs(((z0 + z1) * 0.5f) - WATER_Z) < Canal.HALF + Canal.COPING + 0.5f) continue;
                if ((z0 + z1) * 0.5f < KICK_FOOT && (z0 + z1) * 0.5f > LAND_FOOT) continue;
                float g0 = city.ground(x0, z0), g1 = city.ground(x1, z1);
                float mx = (x0 + x1) * 0.5f, mz = (z0 + z1) * 0.5f, gm = (g0 + g1) * 0.5f;
                float gl = city.ground(mx - fz * W, mz + fx * W), gr = city.ground(mx + fz * W, mz - fx * W);
                strip(d, mx, gm + 0.1f, mz, fx, fz, (g1 - g0) / (l / n), (gl - gr) / (2f * W), l / n * 0.55f, earth);
            }
        }
        // white marker posts now and then along its east side
        for (int k = 0; k + 1 < WAY.length; k++) {
            float ax = WAY[k][0], az = WAY[k][1], bx = WAY[k + 1][0], bz = WAY[k + 1][1];
            float l = (float) Math.hypot(bx - ax, bz - az), fx = (bx - ax) / l, fz = (bz - az) / l;
            for (float s = 6f; s < l; s += 14f) {
                float px = ax + fx * s - fz * (W + 0.7f), pz = az + fz * s + fx * (W + 0.7f);
                if (Math.abs(pz - WATER_Z) < Canal.HALF + Canal.COPING + 1f) continue;
                float g = city.ground(px, pz);
                d.box(px, g + 0.45f, pz, 0.05f, 0.45f, 0.05f, null, post, DrawList.PAINT);
                d.box(px, g + 0.8f, pz, 0.07f, 0.06f, 0.07f, null, 0xFFFFFF, DrawList.GLOW);
            }
        }
        // the kicker: planks on a frame, up to its lip at the coping
        ramp(d, KICK_FOOT, 0f, KICK_LIP, KICK_HIGH, plank, steel);
        // the landing: from the south coping down to the fields
        ramp(d, LAND_TOP, LAND_HIGH, LAND_FOOT, 0f, plank, steel);
        // the grove
        Random rnd = new Random(0x6A0E7L);
        for (float[] t : trees()) Garden.tree(d, rnd, t[0], city.ground(t[0], t[1]), t[1], t[2]);
    }

    private static final float[] frame = new float[9];

    /** A piece of the strip: its middle, which way it runs (fx, fz), its slope along and across, half its length. */
    private static void strip(DrawList d, float x, float y, float z, float fx, float fz, float along, float across, float half, int color) {
        // its x across (right of the way), y up tilted, z along tilted
        float zx = fx, zy = along, zz = fz, zl = (float) Math.sqrt(zx * zx + zy * zy + zz * zz);
        zx /= zl; zy /= zl; zz /= zl;
        float xx = fz, xy = -across, xz = -fx, xl = (float) Math.sqrt(xx * xx + xy * xy + xz * xz);
        xx /= xl; xy /= xl; xz /= xl;
        // y = z cross x
        float yx = zy * xz - zz * xy, yy = zz * xx - zx * xz, yz = zx * xy - zy * xx;
        float yl = (float) Math.sqrt(yx * yx + yy * yy + yz * yz);
        yx /= yl; yy /= yl; yz /= yl;
        if (yy < 0f) {
            yx = -yx; yy = -yy; yz = -yz;
            xx = -xx; xy = -xy; xz = -xz;
        }
        float[] f = {xx, yx, zx, xy, yy, zy, xz, yz, zz};
        d.box(x - yx * 0.12f, y - yy * 0.12f, z - yz * 0.12f, W, 0.12f, half * 1.08f, f, color, DrawList.material(DrawList.DIRT, 30));
    }

    /** A ramp of planks from (z0, so high) to (z1, so high) at the jump, on legs. */
    private static void ramp(DrawList d, float z0, float h0, float z1, float h1, int plank, int steel) {
        float len = Math.abs(z1 - z0), mz = (z0 + z1) * 0.5f, mh = (h0 + h1) * 0.5f;
        float slope = (h1 - h0) / (z1 - z0), a = (float) Math.atan(slope);
        float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
        // its z along the way (world z), tipped up by the slope
        float[] f = {1f, 0f, 0f, 0f, ca, sa, 0f, -sa, ca};
        float t = 0.08f;
        d.box(JUMP_X, mh - ca * t, mz + sa * t, RAMP_HALF, t, len * 0.5f / ca, f, plank, DrawList.WOOD);
        for (int e = -1; e <= 1; e += 2)
            d.box(JUMP_X + e * (RAMP_HALF + 0.05f), mh + 0.05f, mz, 0.05f, 0.1f, len * 0.5f / ca, f, steel, DrawList.PAINT);
        // legs under it, from the ground up
        for (int q = 1; q <= 3; q++) {
            float zz = z0 + (z1 - z0) * q / 4f, hh = h0 + (h1 - h0) * q / 4f;
            for (int e = -1; e <= 1; e += 2) d.box(JUMP_X + e * (RAMP_HALF - 0.2f), hh * 0.5f, zz, 0.07f, hh * 0.5f, 0.07f, null, steel, DrawList.PAINT);
        }
    }

    /**
     * The lights before the kicker, drawn as they are now: red above and below; the middle green
     * when the one coming has speed enough, dark when not, none coming.
     */
    static void lights(DrawList d, City city, float speed, boolean coming) {
        float x = JUMP_X - LIGHTS_ASIDE, z = KICK_FOOT + LIGHTS_BEFORE, g = city.ground(x, z);
        d.box(x, g + 1.4f, z, 0.08f, 1.4f, 0.08f, null, 0x2A2F33, DrawList.PAINT);
        d.box(x, g + 2.6f, z, 0.12f, 0.55f, 0.22f, null, 0x1E2226, DrawList.PAINT);
        boolean go = coming && speed >= JUMP_MIN;
        d.box(x + 0.13f, g + 3.0f, z, 0.02f, 0.11f, 0.08f, null, coming ? 0xFF3A2E : 0x4A1A16, coming ? DrawList.GLOW : DrawList.PAINT);
        d.box(x + 0.13f, g + 2.6f, z, 0.02f, 0.11f, 0.08f, null, go ? 0x4AFF7A : 0x1E3A26, go ? DrawList.GLOW : DrawList.PAINT);
        d.box(x + 0.13f, g + 2.2f, z, 0.02f, 0.11f, 0.08f, null, coming ? 0xFF3A2E : 0x4A1A16, coming ? DrawList.GLOW : DrawList.PAINT);
    }

    /** The grove's trunks as walls in cell (i, j): kept in the cell each stands in. */
    static void solids(City.Cell c, int i, int j) {
        float x0 = i * City.CELL, z0 = j * City.CELL, x1 = x0 + City.CELL, z1 = z0 + City.CELL;
        if (x1 < -200f || x0 > -100f || z1 < GROVE_FROM || z0 > GROVE_TO) return;
        for (float[] t : trees()) {
            if (t[0] < x0 || t[0] >= x1 || t[1] < z0 || t[1] >= z1) continue;
            c.wall(t[0] - 0.25f, t[1] - 0.25f, t[0] + 0.25f, t[1] + 0.25f, 3f);
        }
    }
}
