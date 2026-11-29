package com.shumtugle.skydysh;

/**
 * The mine on the plain east of the village, between it and the volcano's foot: not a cave but
 * buildings, its depth reached by lifts. Above ground, on a gravel yard: two headframes of dark
 * steel, each with its two great wheels on top and its winding house of brick to the south, the
 * ropes running from the drums up to the wheels; the main building, brick, its roof in saw teeth;
 * a bunker on legs over the tracks and a covered gallery climbing to it from the main building's
 * roof; a tall brick chimney (cold: no smoke); a narrow-gauge track with switches through the
 * yard, under the bunker, to the foot of each headframe, ore tubs standing on it, some loaded.
 * A gravel road from the village square. The cages at the headframes' feet are shut for now.
 *
 * Drawn from anywhere near, as one still list; what she runs into is kept as walls in the cells.
 */
final class Mine {
    private Mine() {
    }

    /** The yard's middle, its half sizes (x, z). */
    static final float MX = 420f, MZ = 1330f, HX = 82f, HZ = 62f;
    /** The track: its gauge, how far apart its sleepers. */
    static final float GAUGE = 0.9f, SLEEPER = 0.75f;
    /** How near the yard the trees and stones of the fields keep off. */
    static final float CLEAR = 8f;

    static final int BRICK = 0x9A5038, BRICK_DARK = 0x834433, STEEL = 0x3E4A52, ROOF = 0x5A5550, GRAVEL = 0x8C8273,
            SLEEPERS = 0x5A4632, RAILS = 0x76777A, RUST = 0x8A4B2E, ORE = 0x3A3633, WINDOW = 0x2C3540, TRIM = 0xD9CBB0;

    /** Whether (x, z) is on the mine's yard or its road, with so much more round it. */
    static boolean near(float x, float z, float more) {
        if (Math.abs(x - MX) < HX + more && Math.abs(z - MZ) < HZ + more) return true;
        return roadDist(x, z) < 3.5f + more;
    }

    // the road from the village square's east side to the yard's west gate
    static float roadAX() {
        return City.villageX() + City.SQUARE_HALF;
    }

    static final float ROAD_AZ = City.VILLAGE_Z, ROAD_BX = MX - HX, ROAD_BZ = MZ - 10f;

    private static float roadDist(float x, float z) {
        float ax = roadAX(), az = ROAD_AZ, dx = ROAD_BX - ax, dz = ROAD_BZ - az, l2 = dx * dx + dz * dz;
        float t = Math.max(0f, Math.min(1f, ((x - ax) * dx + (z - az) * dz) / l2));
        float ex = ax + dx * t - x, ez = az + dz * t - z;
        return (float) Math.sqrt(ex * ex + ez * ez);
    }

    // ---- what is built, once: the still list, and the walls ----
    private static DrawList drawn;
    private static float[] walls = new float[5 * 64];
    private static int wallN;

    private static void wall(float x0, float z0, float x1, float z1, float top) {
        if ((wallN + 1) * 5 > walls.length) walls = java.util.Arrays.copyOf(walls, walls.length * 2);
        int o = wallN++ * 5;
        walls[o] = Math.min(x0, x1);
        walls[o + 1] = Math.min(z0, z1);
        walls[o + 2] = Math.max(x0, x1);
        walls[o + 3] = Math.max(z0, z1);
        walls[o + 4] = top;
    }

    private static void ensure() {
        if (drawn != null) return;
        drawn = new DrawList();
        build(drawn);
    }

    /** The mine, when she is within sight of it (it is tall: seen from far over the fields). */
    static void draw(DrawList d, float x, float z) {
        float dx = x - MX, dz = z - MZ;
        if (dx * dx + dz * dz > 1500f * 1500f) return;
        ensure();
        d.append(drawn);
    }

    /** The walls of what stands in cell (i, j): kept in the cell its middle falls in. */
    static void solids(City.Cell c, int i, int j) {
        float x0 = i * City.CELL, z0 = j * City.CELL;
        if (MX + HX + 40f < x0 || MX - HX - 40f > x0 + City.CELL || MZ + HZ + 40f < z0 || MZ - HZ - 40f > z0 + City.CELL) return;
        ensure();
        for (int k = 0; k < wallN; k++) {
            int o = k * 5;
            float mx = (walls[o] + walls[o + 2]) * 0.5f, mz = (walls[o + 1] + walls[o + 3]) * 0.5f;
            if (mx < x0 || mx >= x0 + City.CELL || mz < z0 || mz >= z0 + City.CELL) continue;
            c.wall(walls[o], walls[o + 1], walls[o + 2], walls[o + 3], walls[o + 4]);
        }
    }

    private static float[] yaw(float a) {
        float c = (float) Math.cos(a), s = (float) Math.sin(a);
        return new float[]{c, 0f, s, 0f, 1f, 0f, -s, 0f, c};
    }

    private static void build(DrawList d) {
        // the yard: gravel a little over the grass, and the road to it
        d.box(MX, 0.01f, MZ, HX, 0.03f, HZ, null, GRAVEL, DrawList.GRAVEL);
        float ax = roadAX(), az = ROAD_AZ, rdx = ROAD_BX - ax, rdz = ROAD_BZ - az, rl = (float) Math.sqrt(rdx * rdx + rdz * rdz);
        d.box((ax + ROAD_BX) * 0.5f, 0.005f, (az + ROAD_BZ) * 0.5f, 3.2f, 0.03f, rl * 0.5f, yaw((float) Math.atan2(rdx, rdz)), GRAVEL,
                DrawList.GRAVEL);
        headframe(d, MX - 34f, MZ + 22f);
        headframe(d, MX + 28f, MZ + 30f);
        mainBuilding(d, MX + 2f, MZ - 26f);
        bunker(d, MX + 50f, MZ - 4f);
        gallery(d, MX + 19f, MZ - 26f + 8f, 15f, MX + 50f, MZ - 4f - 5f, 15.5f);
        chimney(d, MX - 18f, MZ - 44f);
        // the track: east and west through the yard, under the bunker; a branch north to each headframe's foot
        float ty = MZ - 4f;
        track(d, MX - HX + 4f, ty, MX + HX - 4f, ty);
        track(d, MX - 50f, ty, MX - 34f, MZ + 22f - 8f);
        track(d, MX - 34f, MZ + 22f - 8f, MX - 34f, MZ + 22f - 5f);
        track(d, MX + 10f, ty, MX + 28f, MZ + 30f - 8f);
        track(d, MX + 28f, MZ + 30f - 8f, MX + 28f, MZ + 30f - 5f);
        // a siding by the main building
        track(d, MX - 30f, ty, MX - 22f, ty - 6f);
        track(d, MX - 22f, ty - 6f, MX + 20f, ty - 6f);
        // the switches: a lever by each, its arm up
        for (float sx : new float[]{MX - 50f, MX + 10f, MX - 30f}) lever(d, sx, ty + 1.6f);
        // the tubs on the track, some with ore
        float[][] tubs = {{MX - 62f, ty, 1}, {MX - 58.6f, ty, 1}, {MX - 55.2f, ty, 0}, {MX + 47f, ty, 1}, {MX + 53f, ty, 0},
                {MX - 10f, ty - 6f, 1}, {MX - 6.6f, ty - 6f, 1}, {MX - 3.2f, ty - 6f, 1}, {MX + 66f, ty, 0}};
        for (int k = 0; k < tubs.length; k++) tub(d, tubs[k][0], tubs[k][1], tubs[k][2] > 0.5f, k);
        // two sheds of corrugated iron by the yard's north edge, a stack of sleepers by the west gate
        shed(d, MX - 66f, MZ + 46f, 9f, 6f, 5f);
        shed(d, MX + 66f, MZ + 46f, 12f, 7f, 6f);
        for (int q = 0; q < 6; q++)
            d.box(MX - HX + 10f, 0.15f + q * 0.24f, MZ - 30f, 1.4f, 0.11f, 0.12f + 0.0f, yaw(q % 2 == 0 ? 0f : 1.5708f), SLEEPERS, DrawList.WOOD);
        wall(MX - HX + 8.5f, MZ - 31.5f, MX - HX + 11.5f, MZ - 28.5f, 1.5f);
    }

    /**
     * A headframe whose shaft is at (x, z): four legs of dark steel tapering up to a platform 30 m
     * high, braced every few meters; on it the two wheels side by side; two struts raking back
     * south to the ground; at its foot the shaft house round the cage, its gate shut; south of it
     * the winding house of brick, the ropes from its roof up to the wheels.
     */
    private static void headframe(DrawList d, float x, float z) {
        float top = 30f, base = 4.2f, crown = 2.2f;
        for (int a = -1; a <= 1; a += 2)
            for (int b = -1; b <= 1; b += 2) {
                float bx = x + a * base, bz = z + b * base, tx = x + a * crown, tz = z + b * crown;
                leg(d, bx, 0f, bz, tx, top, tz, 0.28f);
            }
        // braces round, every so high, the sides narrowing with the legs
        for (float y = 5f; y < top; y += 5f) {
            float w = base + (crown - base) * y / top;
            d.box(x, y, z - w, w, 0.12f, 0.12f, null, STEEL, DrawList.PAINT);
            d.box(x, y, z + w, w, 0.12f, 0.12f, null, STEEL, DrawList.PAINT);
            d.box(x - w, y, z, 0.12f, 0.12f, w, null, STEEL, DrawList.PAINT);
            d.box(x + w, y, z, 0.12f, 0.12f, w, null, STEEL, DrawList.PAINT);
        }
        // the platform, a rail round it, the wheels (their planes north-south, as the ropes run)
        d.box(x, top + 0.2f, z, crown + 1.2f, 0.2f, crown + 1.2f, null, STEEL, DrawList.PAINT);
        d.box(x, top + 0.95f, z - crown - 1.15f, crown + 1.2f, 0.5f, 0.03f, null, STEEL, DrawList.RAIL);
        d.box(x, top + 0.95f, z + crown + 1.15f, crown + 1.2f, 0.5f, 0.03f, null, STEEL, DrawList.RAIL);
        for (int e = -1; e <= 1; e += 2) {
            float wx = x + e * 1.3f, wy = top + 3.4f;
            d.ellipsoid(wx, wy, z, 0.22f, 3.1f, 3.1f, null, STEEL, DrawList.PAINT);
            d.ellipsoid(wx, wy, z, 0.3f, 0.5f, 0.5f, null, 0x2A3036, DrawList.PAINT);
            for (int s = 0; s < 4; s++) {
                float a = s * (float) Math.PI / 4f, c = (float) Math.cos(a), sn = (float) Math.sin(a);
                d.box(wx, wy, z, 0.08f, 0.08f, 2.9f, new float[]{1f, 0f, 0f, 0f, c, -sn, 0f, sn, c}, STEEL, DrawList.PAINT);
            }
            d.box(wx, top + 1.3f, z, 0.25f, 1.1f, 0.25f, null, STEEL, DrawList.PAINT);
        }
        // the struts raking back to the ground, south
        for (int e = -1; e <= 1; e += 2) leg(d, x + e * 2f, top - 1f, z - crown, x + e * 3.2f, 0f, z - 19f, 0.32f);
        wall(x - 3.6f, z - 19.4f, x - 2.8f, z - 18.6f, 3f);
        wall(x + 2.8f, z - 19.4f, x + 3.6f, z - 18.6f, 3f);
        // the shaft house at its foot, the cage's gate in its south wall, shut
        d.box(x, 3.2f, z, 5f, 3.2f, 5f, null, BRICK, DrawList.STONE);
        d.box(x, 6.55f, z, 5.3f, 0.15f, 5.3f, null, ROOF, DrawList.PLAIN);
        d.box(x, 1.9f, z - 5.02f, 1.6f, 1.9f, 0.06f, null, 0x2B2E31, DrawList.RAIL);
        d.box(x, 3.95f, z - 5.05f, 1.75f, 0.12f, 0.06f, null, TRIM, DrawList.PLAIN);
        wall(x - 5f, z - 5f, x + 5f, z + 5f, 6.7f);
        // the winding house, south, the ropes from its roof to the wheels' tops
        float hz = z - 26f;
        building(d, x, hz, 9f, 6f, 8f, true);
        for (int e = -1; e <= 1; e += 2) {
            float fx = x + e * 1.3f, fy = 9.5f, fz = hz + 4f, tx = fx, ty = top + 6.5f, tz = z;
            leg(d, fx, fy, fz, tx, ty, tz, 0.035f);
        }
    }

    /** A straight piece of steel from (ax, ay, az) to (bx, by, bz), so thick (half). */
    private static void leg(DrawList d, float ax, float ay, float az, float bx, float by, float bz, float half) {
        float dx = bx - ax, dy = by - ay, dz = bz - az, l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        float[] t = Canal.along(dx, dy, dz);
        d.box((ax + bx) * 0.5f, (ay + by) * 0.5f, (az + bz) * 0.5f, half, half, l * 0.5f, t, STEEL, DrawList.PAINT);
        if (Math.min(ay, by) < 1f) {
            float fx = ay < by ? ax : bx, fz = ay < by ? az : bz;
            wall(fx - half - 0.1f, fz - half - 0.1f, fx + half + 0.1f, fz + half + 0.1f, 3f);
        }
    }

    /**
     * A brick building at (x, z), its half sizes and height: tall windows down each long side,
     * a cornice; a pitched roof (gable) or, if not, a flat one with a parapet.
     */
    private static void building(DrawList d, float x, float z, float hx, float hz, float high, boolean gable) {
        d.box(x, high * 0.5f, z, hx, high * 0.5f, hz, null, BRICK, DrawList.STONE);
        d.box(x, high - 0.25f, z, hx + 0.15f, 0.25f, hz + 0.15f, null, TRIM, DrawList.PLAIN);
        for (float wx = x - hx + 2f; wx < x + hx - 1f; wx += 3f)
            for (int e = -1; e <= 1; e += 2)
                d.box(wx, high * 0.5f, z + e * (hz + 0.03f), 0.6f, high * 0.28f, 0.04f, null, WINDOW, DrawList.GLASS);
        if (gable) {
            float rise = hz * 0.55f, sl = (float) Math.sqrt(hz * hz + rise * rise);
            for (int e = -1; e <= 1; e += 2) {
                float[] t = Canal.along(0f, -rise, e * hz);
                d.box(x, high + rise * 0.5f, z + e * hz * 0.5f, hx + 0.4f, 0.15f, sl * 0.5f + 0.3f, t, ROOF, DrawList.PLAIN);
            }
            // the gable ends, brick
            for (int e = -1; e <= 1; e += 2)
                for (int q = 0; q < 4; q++) {
                    float f = (q + 0.5f) / 4f;
                    d.box(x + e * hx, high + rise * f * 0.5f, z, 0.2f, rise * f * 0.5f, hz * (1f - f) + 0.05f, null, BRICK_DARK, DrawList.STONE);
                }
        }
        wall(x - hx, z - hz, x + hx, z + hz, high + (gable ? hz * 0.55f : 0.5f));
    }

    /** The main building: long, brick, tall windows, its roof in saw teeth, glazed on their steep sides. */
    private static void mainBuilding(DrawList d, float x, float z) {
        float hx = 18f, hz = 9f, high = 14f;
        building(d, x, z, hx, hz, high, false);
        int teeth = 4;
        float tw = hx * 2f / teeth, rise = 3.2f;
        for (int k = 0; k < teeth; k++) {
            float x0 = x - hx + k * tw, sl = (float) Math.sqrt(tw * tw + rise * rise);
            // the frame's z runs up the tooth's slope, its x level across the building
            float[] t = Canal.along(tw, rise, 0f);
            d.box(x0 + tw * 0.5f, high + rise * 0.5f, z, hz, 0.12f, sl * 0.5f, t, ROOF, DrawList.PLAIN);
            d.box(x0 + tw - 0.05f, high + rise * 0.5f, z, 0.08f, rise * 0.5f, hz, null, 0x8FB3C0, DrawList.GLASS);
        }
        // its big doors to the track, east
        d.box(x + hx + 0.04f, 2.6f, z, 0.05f, 2.6f, 2.6f, null, 0x4A3A30, DrawList.WOOD);
    }

    /** The bunker over the track at (x, z): a box of steel high on four legs, a chute under it. */
    private static void bunker(DrawList d, float x, float z) {
        float h = 8f, half = 5f;
        for (int a = -1; a <= 1; a += 2)
            for (int b = -1; b <= 1; b += 2) {
                d.box(x + a * (half - 0.4f), h * 0.5f, z + b * (half - 0.4f), 0.35f, h * 0.5f, 0.35f, null, STEEL, DrawList.PAINT);
                wall(x + a * (half - 0.4f) - 0.4f, z + b * (half - 0.4f) - 0.4f, x + a * (half - 0.4f) + 0.4f, z + b * (half - 0.4f) + 0.4f, h);
            }
        d.box(x, h + 4f, z, half, 4f, half, null, RUST, DrawList.PAINT);
        d.box(x, h - 0.8f, z, 1.6f, 0.8f, 1.6f, null, STEEL, DrawList.PAINT);
        d.box(x, h + 8.1f, z, half + 0.2f, 0.1f, half + 0.2f, null, ROOF, DrawList.PLAIN);
    }

    /** The covered gallery climbing from (ax, ay, az) to (bx, by, bz): a long box of corrugated iron on two trestles. */
    private static void gallery(DrawList d, float ax, float az, float ay, float bx, float bz, float by) {
        float dx = bx - ax, dy = by - ay, dz = bz - az, l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        float[] t = Canal.along(dx, dy, dz);
        d.box((ax + bx) * 0.5f, (ay + by) * 0.5f, (az + bz) * 0.5f, 1.4f, 1.3f, l * 0.5f, t, 0x9A9690, DrawList.PAINT);
        for (float f : new float[]{0.35f, 0.7f}) {
            float px = ax + dx * f, pz = az + dz * f, py = ay + dy * f - 1.3f;
            d.box(px, py * 0.5f, pz, 0.3f, py * 0.5f, 0.3f, null, STEEL, DrawList.PAINT);
            wall(px - 0.35f, pz - 0.35f, px + 0.35f, pz + 0.35f, py);
        }
    }

    /** The chimney: brick, round in eight sides, narrowing up to 40 m; a dark band at its top. Cold. */
    private static void chimney(DrawList d, float x, float z) {
        float high = 40f;
        for (int k = 0; k < 8; k++) {
            float y0 = k * high / 8f, y1 = (k + 1) * high / 8f, r = 2.4f - k * 0.13f;
            for (int q = 0; q < 2; q++)
                d.box(x, (y0 + y1) * 0.5f, z, r, (y1 - y0) * 0.5f, r * 0.42f, yaw(q * 0.785f), k == 7 ? 0x3A302C : BRICK, DrawList.STONE);
            for (int q = 0; q < 2; q++)
                d.box(x, (y0 + y1) * 0.5f, z, r * 0.42f, (y1 - y0) * 0.5f, r, yaw(q * 0.785f), k == 7 ? 0x3A302C : BRICK, DrawList.STONE);
        }
        d.box(x, high + 0.3f, z, 1.5f, 0.3f, 1.5f, null, 0x1E1A18, DrawList.STONE);
        wall(x - 2.4f, z - 2.4f, x + 2.4f, z + 2.4f, City.TALL);
    }

    /** A straight piece of narrow-gauge track from (ax, az) to (bx, bz): two rails on sleepers. */
    private static void track(DrawList d, float ax, float az, float bx, float bz) {
        float dx = bx - ax, dz = bz - az, l = (float) Math.sqrt(dx * dx + dz * dz);
        float fx = dx / l, fz = dz / l;
        float[] t = yaw((float) Math.atan2(dx, dz));
        for (int e = -1; e <= 1; e += 2)
            d.box((ax + bx) * 0.5f + fz * e * GAUGE * 0.5f, 0.17f, (az + bz) * 0.5f - fx * e * GAUGE * 0.5f, 0.035f, 0.05f, l * 0.5f, t, RAILS,
                    DrawList.POLISHED);
        for (float s = SLEEPER * 0.5f; s < l; s += SLEEPER)
            d.box(ax + fx * s, 0.08f, az + fz * s, 0.75f, 0.05f, 0.11f, t, SLEEPERS, DrawList.WOOD);
    }

    /** A switch's lever beside the track at (x, z): a post and its arm, the weight on it painted white. */
    private static void lever(DrawList d, float x, float z) {
        d.box(x, 0.35f, z, 0.12f, 0.3f, 0.12f, null, STEEL, DrawList.PAINT);
        d.box(x, 0.85f, z, 0.04f, 0.5f, 0.04f, Canal.along(0.3f, 1f, 0f), STEEL, DrawList.PAINT);
        d.box(x + 0.15f, 1.32f, z, 0.1f, 0.1f, 0.1f, null, 0xEDE6D6, DrawList.PAINT);
    }

    /** An ore tub on the track at (x, z), along x: an open box of rusty iron on four wheels; ore heaped in it, or not. */
    private static void tub(DrawList d, float x, float z, boolean ore, int k) {
        float y = 0.55f, hx = 0.75f, hz = 0.5f, hh = 0.42f;
        d.box(x, y - hh + 0.04f, z, hx, 0.04f, hz, null, RUST, DrawList.PAINT);
        d.box(x - hx, y, z, 0.04f, hh, hz, null, RUST, DrawList.PAINT);
        d.box(x + hx, y, z, 0.04f, hh, hz, null, RUST, DrawList.PAINT);
        d.box(x, y, z - hz, hx, hh, 0.04f, null, RUST, DrawList.PAINT);
        d.box(x, y, z + hz, hx, hh, 0.04f, null, RUST, DrawList.PAINT);
        for (int a = -1; a <= 1; a += 2)
            for (int b = -1; b <= 1; b += 2)
                d.box(x + a * 0.45f, 0.2f, z + b * GAUGE * 0.5f, 0.15f, 0.15f, 0.04f, null, 0x2A2A2C, DrawList.PAINT);
        if (ore)
            for (int q = 0; q < 5; q++) {
                float ox = ((q * 37 + k * 11) % 9 - 4) * 0.12f, oz = ((q * 23 + k * 7) % 7 - 3) * 0.1f;
                d.ball(x + ox, y + hh - 0.05f + (q % 2) * 0.1f, z + oz, 0.28f, null, ORE, DrawList.STONE);
            }
        wall(x - hx - 0.05f, z - hz - 0.05f, x + hx + 0.05f, z + hz + 0.05f, y + hh);
    }

    /** A shed of corrugated iron: grey, a lean-to roof. */
    private static void shed(DrawList d, float x, float z, float hx, float hz, float high) {
        d.box(x, high * 0.5f, z, hx, high * 0.5f, hz, null, 0x8E8E8A, DrawList.PAINT);
        d.box(x, high + 0.2f, z, hx + 0.3f, 0.12f, hz + 0.4f, null, ROOF, DrawList.PLAIN);
        d.box(x, 1.6f, z - hz - 0.03f, 1.8f, 1.6f, 0.04f, null, 0x5E5E5A, DrawList.PAINT);
        wall(x - hx, z - hz, x + hx, z + hz, high + 0.3f);
    }
}
