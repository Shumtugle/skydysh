package com.shumtugle.skydysh;

/**
 * The quarry past the pass, in the fields east of the road to the village: a hill cut open, its
 * pit worked down in benches. From the fields it is a long low hill of grass gone to sand at its
 * top; through a cut in its west side a road goes in at the level of the pit's floor. Inside, the
 * floor of gravel, ninety meters by sixty-four, and round it five benches, each four meters higher
 * and seven further back than the one under it, faces of banded rock between them.
 *
 * The haul road: up from the floor along the south bench, on round the east, then in three
 * switchbacks up the north wall to the rim, each leg a bench higher than the last.
 *
 * At work in it: a great excavator at the north face, its bucket over a haul truck; another haul
 * truck going down to the floor; a bulldozer pushing broken rock; a loader by the stockpiles; the
 * crusher, its conveyor up to a cone of gravel; the site office by the cut; lamp masts at the
 * floor's corners.
 *
 * Across it, u = x - CX, v = z - CZ.
 */
final class Quarry {
    private Quarry() {
    }

    /** The floor's middle and half sizes; how wide and high each bench; how many. */
    static final float CX = 190f, CZ = 1058f, HX = 45f, HZ = 32f, W = 7f, H = 4f;
    static final int BENCHES = 5;
    /** The ring of benches, how wide in all, the rim's height; the hill outside it, how far it slopes down. */
    static final float RING = W * BENCHES, TOP = H * BENCHES, SLOPE = 36f;
    /** The cut in from the west: half its width (v). The floor's corners rounded so far. */
    static final float CUT = 6f, ROUND = 12f;
    /** Each leg of the haul road: its bench (1 the lowest), its side (south, east, north), from and to along it. */
    static final int SOUTH = 0, EAST = 1, NORTH = 2;
    static final float[][] RAMPS = {
        {1, SOUTH, -30f, 18f}, {2, EAST, -20f, 16f}, {3, NORTH, 33f, -9f}, {4, NORTH, -9f, 33f}, {5, NORTH, 33f, -9f},
    };
    /** Far as the hill reaches from the floor's edge. */
    static final float REACH = RING + SLOPE;

    /** How far past the floor's edge (u, v) is, its corners rounded; under zero, on the floor. */
    private static float out(float u, float v) {
        float qx = Math.abs(u) - (HX - ROUND), qz = Math.abs(v) - (HZ - ROUND);
        if (qx > 0f && qz > 0f) return (float) Math.sqrt(qx * qx + qz * qz) - ROUND;
        return Math.max(qx, qz) - ROUND;
    }

    /** Whether (x, z) is the quarry's or within so far of it. */
    static boolean near(float x, float z, float margin) {
        return out(x - CX, z - CZ) < REACH + margin;
    }

    /** Whether (u, v) is in the cut from the west, at the floor's level. */
    private static boolean inCut(float u, float v) {
        return u < -HX && Math.abs(v) < CUT;
    }

    /** The haul road at (u, v), if it is there: how high; else below zero. */
    private static float ramp(float u, float v) {
        for (float[] r : RAMPS) {
            int k = (int) r[0], side = (int) r[1];
            float across, along;
            if (side == SOUTH) {
                across = -v - HZ;
                along = u;
            } else if (side == EAST) {
                across = u - HX;
                along = v;
            } else {
                across = v - HZ;
                along = u;
            }
            if (across <= (k - 1) * W || across > k * W) continue;
            float t = (along - r[2]) / (r[3] - r[2]);
            if (t < 0f || t > 1f) continue;
            return (k - 1 + t) * H;
        }
        return -1f;
    }

    /** How high the ground is at (x, z): the floor, a bench, the haul road, the hill; zero past it. */
    static float ground(float x, float z) {
        float u = x - CX, v = z - CZ, d = out(u, v);
        if (d <= 0f || d >= REACH || inCut(u, v)) return 0f;
        if (d <= RING) {
            float r = ramp(u, v);
            if (r >= 0f) return r;
            return (float) Math.ceil(d / W) * H;
        }
        return hill(d);
    }

    /** The hill's slope so far past the rim. */
    private static float hill(float d) {
        float t = (d - RING) / SLOPE;
        return TOP * (1f - t) * (1f - 0.35f * t);
    }

    /**
     * Whether a pickup going from (ox, oz) to (x, z) is held back: not up the hill, nor up a bench's
     * face (the haul road it may go up, its rise little a step).
     */
    static boolean holds(float ox, float oz, float x, float z) {
        float u = x - CX, v = z - CZ, d = out(u, v);
        if (d <= 0f || d >= REACH) return false;
        float h = ground(x, z), was = ground(ox, oz);
        if (d > RING && !inCut(u, v)) return h > 0.3f && h > was + 0.02f;
        return h > was + 0.6f;
    }

    // ---- the benches' pieces: their straight sides (the corners are drawn round) ----

    /** Each straight piece of each bench: u0, v0, u1, v1, its bench. */
    private static float[][] pieces;

    private static float[][] pieces() {
        if (pieces != null) return pieces;
        java.util.ArrayList<float[]> l = new java.util.ArrayList<float[]>();
        float su = HX - ROUND, sv = HZ - ROUND;
        for (int k = 1; k <= BENCHES; k++) {
            float a = (k - 1) * W, b = k * W;
            side(l, k, -su, -HZ - b, su, -HZ - a, SOUTH);
            side(l, k, -su, HZ + a, su, HZ + b, NORTH);
            // the west, broken by the cut
            l.add(new float[] {-HX - b, -sv, -HX - a, -CUT, k});
            l.add(new float[] {-HX - b, CUT, -HX - a, sv, k});
            side(l, k, HX + a, -sv, HX + b, sv, EAST);
        }
        pieces = l.toArray(new float[0][]);
        return pieces;
    }

    /** A side of bench k, less where the haul road goes along it. */
    private static void side(java.util.ArrayList<float[]> l, int k, float u0, float v0, float u1, float v1, int side) {
        float lo = 1e9f, hi = -1e9f;
        for (float[] r : RAMPS)
            if ((int) r[0] == k && (int) r[1] == side) {
                lo = Math.min(r[2], r[3]);
                hi = Math.max(r[2], r[3]);
            }
        if (lo > hi) {
            l.add(new float[] {u0, v0, u1, v1, k});
            return;
        }
        if (side == EAST) {
            if (lo > v0) l.add(new float[] {u0, v0, u1, lo, k});
            if (hi < v1) l.add(new float[] {u0, hi, u1, v1, k});
        } else {
            if (lo > u0) l.add(new float[] {u0, v0, lo, v1, k});
            if (hi < u1) l.add(new float[] {hi, v0, u1, v1, k});
        }
    }

    /** What stands solid of it in the cell at (i, j): the machines (the benches and the hill are its ground). */
    static void solids(City.Cell c, int i, int j) {
        float x0 = i * City.CELL, z0 = j * City.CELL;
        if (!near(x0 + City.CELL * 0.5f, z0 + City.CELL * 0.5f, City.CELL * 0.5f)) return;
        for (float[] m : MACHINES) wall(c, CX + m[0], CZ + m[1], CX + m[2], CZ + m[3], m[4], x0, z0);
    }

    /** A wall from (ax, az) to (bx, bz) so high, the part of it in the cell at (x0, z0). */
    private static void wall(City.Cell c, float ax, float az, float bx, float bz, float top, float x0, float z0) {
        float a = Math.max(ax, x0), b = Math.min(bx, x0 + City.CELL), p = Math.max(az, z0), q = Math.min(bz, z0 + City.CELL);
        if (a < b && p < q) c.wall(a, p, b, q, top);
    }

    // where the machines stand, as walls: u0, v0, u1, v1, how high
    private static final float[][] MACHINES = {
        {5f, 19f, 15f, 27f, 4.5f},          // the excavator
        {16f, 12.5f, 22f, 22.5f, 4.2f},     // the haul truck under its bucket
        {-30f, 15f, -22f, 22f, 3.4f},       // the bulldozer
        {-17f, 13f, -12f, 19f, 1.4f},       // the rock it pushes
        {-7f, -24f, 1f, -18f, 3.4f},        // the loader
        {26f, -24f, 34f, -16f, 4.5f},       // the crusher
        {14f, -10f, 26f, 2f, 5f},           // the cone of gravel at the conveyor's end
        {-38f, -24f, -29f, -12f, 3.4f},     // two stockpiles by the loader
        {-26f, -30f, -14f, -21f, 3f},
        {-43f, 8.6f, -35f, 11.4f, 2.9f},    // the site office
        {-44.8f, 11.8f, -42.8f, 15.2f, 2f}, // its fuel tank
    };

    // ---- drawn ----
    private static DrawList drawn;
    private static final int SAND = 0xD2B48A, SAND_DARK = 0xB8976C, ROCK = 0xC4A47C, ROCK_DARK = 0xA88B66, ROCK_BAND = 0x9A7C5A,
            FLOOR = 0xC9B08A, GRASS = 0x7FA052, YELLOW = 0xF2B12C, YELLOW_DARK = 0xC98A1C, STEEL = 0x3A3E44, TYRE = 0x1E2024,
            GLASS = 0x2A3A44;

    /** The quarry, when she is within sight of it. */
    static void draw(DrawList d, float x, float z) {
        float dx = x - CX, dz = z - CZ;
        if (dx * dx + dz * dz > 700f * 700f) return;
        if (drawn == null) {
            drawn = new DrawList();
            build(drawn);
        }
        d.append(drawn);
    }

    private static void build(DrawList d) {
        // the floor and the cut's road, gravel; tyre tracks over it
        d.box(CX, 0.02f, CZ, HX, 0.03f, HZ, null, FLOOR, DrawList.material(DrawList.GRAVEL, 90));
        float cu0 = -HX - REACH - 2f, cu1 = -HX;
        d.box(CX + (cu0 + cu1) * 0.5f, 0.02f, CZ, (cu1 - cu0) * 0.5f, 0.03f, CUT, null, FLOOR, DrawList.material(DrawList.GRAVEL, 90));
        for (int e = -1; e <= 1; e += 2)
            d.box(CX + (cu0 + 20f) * 0.5f, 0.055f, CZ + e * 1.3f, (20f - cu0) * 0.5f, 0.01f, 0.4f, null, SAND_DARK, DrawList.DIRT);
        // the benches: rock up to each top, a band darker near it, a skin of sand on top
        for (float[] p : pieces()) {
            float u0 = p[0], v0 = p[1], u1 = p[2], v1 = p[3], top = p[4] * H;
            float cu = (u0 + u1) * 0.5f, cv = (v0 + v1) * 0.5f, hu = (u1 - u0) * 0.5f, hv = (v1 - v0) * 0.5f;
            int k = (int) p[4];
            d.box(CX + cu, top * 0.5f, CZ + cv, hu, top * 0.5f, hv, null, k % 2 == 0 ? ROCK : ROCK_DARK, DrawList.material(DrawList.STONE, 40 + k * 30));
            d.box(CX + cu, top - 0.9f, CZ + cv, hu + 0.02f, 0.35f, hv + 0.02f, null, ROCK_BAND, DrawList.STONE);
            d.box(CX + cu, top + 0.04f, CZ + cv, hu, 0.06f, hv, null, SAND, DrawList.material(DrawList.GRAVEL, 140));
        }
        corners(d);
        // the haul road: each leg a slab tilted up its bench, rock under it
        for (float[] r : RAMPS) ramp(d, r);
        outcrops(d);
        hill(d);
        furnish(d);
    }

    /** The benches round the floor's corners: each a ring of pieces ten degrees apart, turned along it. */
    private static void corners(DrawList d) {
        int n = 9;
        for (int cu = -1; cu <= 1; cu += 2)
            for (int cv = -1; cv <= 1; cv += 2) {
                float ou = cu * (HX - ROUND), ov = cv * (HZ - ROUND);
                for (int k = 1; k <= BENCHES; k++) {
                    float r0 = ROUND + (k - 1) * W, r1 = ROUND + k * W, rm = (r0 + r1) * 0.5f, top = k * H;
                    float half = r1 * (float) Math.tan(Math.PI / 4 / n) + 0.15f;
                    for (int q = 0; q < n; q++) {
                        double t = (q + 0.5f) * Math.PI / 2 / n;
                        float du = cu * (float) Math.cos(t), dv = cv * (float) Math.sin(t);
                        // its z along the ring, its x out from the corner's middle
                        float a = (float) Math.atan2(-dv, du);
                        float u = ou + du * rm, v = ov + dv * rm;
                        at(d, u, top * 0.5f, v, (r1 - r0) * 0.5f, top * 0.5f, half, a, k % 2 == 0 ? ROCK : ROCK_DARK,
                                DrawList.material(DrawList.STONE, 40 + k * 30));
                        at(d, u, top - 0.9f, v, (r1 - r0) * 0.5f + 0.02f, 0.35f, half + 0.02f, a, ROCK_BAND, DrawList.STONE);
                        at(d, u, top + 0.04f, v, (r1 - r0) * 0.5f, 0.06f, half, a, SAND, DrawList.material(DrawList.GRAVEL, 140));
                    }
                }
            }
    }

    /** Rock standing out of the benches' faces here and there, and scree heaped at their feet. */
    private static void outcrops(DrawList d) {
        java.util.Random rnd = new java.util.Random(0x0C80L);
        for (int k = 0; k < 140; k++) {
            int bench = 1 + rnd.nextInt(BENCHES);
            float face = (bench - 1) * W, t = rnd.nextFloat();
            // a place along the floor's rim, so far out: on the straight sides
            float u, v, nu, nv;
            int side = rnd.nextInt(4);
            if (side == 0 || side == 2) {
                u = -(HX - ROUND) + t * 2f * (HX - ROUND);
                v = side == 0 ? -HZ - face : HZ + face;
                nu = 0f;
                nv = side == 0 ? 1f : -1f;
            } else {
                v = -(HZ - ROUND) + t * 2f * (HZ - ROUND);
                u = side == 1 ? HX + face : -HX - face;
                nu = side == 1 ? -1f : 1f;
                nv = 0f;
                if (side == 3 && Math.abs(v) < CUT + 2f) continue;
            }
            if (ramp(u - nu * 0.5f, v - nv * 0.5f) >= 0f) continue;
            float y = (bench - 1) * H + 0.6f + rnd.nextFloat() * (H - 1.2f), r = 0.35f + rnd.nextFloat() * 0.5f;
            at(d, u + nu * r * 0.4f, y, v + nv * r * 0.4f, r * 1.4f, r, r, rnd.nextFloat() * 3f, rnd.nextBoolean() ? ROCK_BAND : 0xB89C78, DrawList.STONE);
            if (rnd.nextInt(3) == 0) {
                // scree under it, at the face's foot
                float sy = (bench - 1) * H, sr = 0.9f + rnd.nextFloat() * 0.8f;
                at(d, u + nu * sr * 0.7f, sy + sr * 0.3f, v + nv * sr * 0.7f, sr, sr * 0.35f, sr * 1.3f, rnd.nextFloat() * 3f, 0xB59A78, DrawList.material(DrawList.GRAVEL, 90));
            }
        }
    }

    /** One leg of the haul road: a slab from its bench's foot to its top, along its side, thick enough to fill under it. */
    private static void ramp(DrawList d, float[] r) {
        int k = (int) r[0], side = (int) r[1];
        float a = (k - 1) * W, b = k * W, mid = (a + b) * 0.5f, len = Math.abs(r[3] - r[2]), along = (r[2] + r[3]) * 0.5f;
        float y0 = (k - 1) * H, y1 = k * H, ym = (y0 + y1) * 0.5f, slope = H / len;
        float dir = Math.signum(r[3] - r[2]);
        // its z along the way up, its y up its normal, its x across
        float wx, wz, cu, cv;
        if (side == EAST) {
            wx = 0f;
            wz = dir;
            cu = HX + mid;
            cv = along;
        } else {
            wx = dir;
            wz = 0f;
            cu = along;
            cv = side == SOUTH ? -HZ - mid : HZ + mid;
        }
        float n = (float) Math.sqrt(1f + slope * slope);
        float zx = wx / n, zy = slope / n, zz = wz / n;
        float yx = -wx * slope / n, yy = 1f / n, yz = -wz * slope / n;
        float xx = yy * zz - yz * zy, xy = yz * zx - yx * zz, xz = yx * zy - yy * zx;
        float[] f = {xx, yx, zx, xy, yy, zy, xz, yz, zz};
        float thick = H * 0.6f, hw = (b - a) * 0.5f;
        d.box(CX + cu - yx * thick, ym - yy * thick, CZ + cv - yz * thick, hw, thick, len * 0.5f * n + 0.3f, f, ROCK_DARK, DrawList.STONE);
        d.box(CX + cu + yx * 0.02f, ym + 0.02f, CZ + cv + yz * 0.02f, hw - 0.4f, 0.03f, len * 0.5f * n, f, SAND_DARK, DrawList.material(DrawList.GRAVEL, 120));
        // under it, the bench below's rock, the length of the leg
        if (k > 1) {
            float hu = side == EAST ? hw : len * 0.5f, hv = side == EAST ? len * 0.5f : hw;
            d.box(CX + cu, y0 * 0.5f, CZ + cv, hu, y0 * 0.5f, hv, null, ROCK, DrawList.STONE);
        }
        // a low berm of rock along its open side, at the bench's edge inward
        int berms = (int) (len / 3f);
        for (int q = 0; q < berms; q++) {
            float t = (q + 0.5f) / berms, at = r[2] + (r[3] - r[2]) * t, y = y0 + (y1 - y0) * t + 0.35f;
            float bu, bv;
            if (side == EAST) {
                bu = HX + a + 0.5f;
                bv = at;
            } else {
                bu = at;
                bv = side == SOUTH ? -HZ - a - 0.5f : HZ + a + 0.5f;
            }
            d.box(CX + bu, y, CZ + bv, 0.5f, 0.4f, 0.5f, null, ROCK_BAND, DrawList.STONE);
        }
    }

    /** The hill outside the rim: tiles four meters across, grass low down, sand near the top. */
    private static void hill(DrawList d) {
        float g = 4f, lim = HX + REACH;
        float limV = HZ + REACH;
        float[] f = new float[9];
        for (float u = -lim; u < lim; u += g)
            for (float v = -limV; v < limV; v += g) {
                float cu = u + g * 0.5f, cv = v + g * 0.5f, dd = out(cu, cv);
                if (dd <= RING - 0.5f || dd >= REACH + g) continue;
                if (inCut(cu, cv) || inCut(cu, cv - g * 0.5f) || inCut(cu, cv + g * 0.5f)) continue;
                float h00 = hillAt(u, v), h10 = hillAt(u + g, v), h01 = hillAt(u, v + g), h11 = hillAt(u + g, v + g);
                float t = Math.max(0f, Math.min(1f, (dd - RING) / SLOPE));
                int col = t < 0.25f ? SAND : t < 0.5f ? Px.mix(SAND, GRASS, (t - 0.25f) * 4f) & 0xFFFFFF : GRASS;
                tile(d, f, u, v, g, h00, h10, h01, h11, col, t < 0.5f ? DrawList.material(DrawList.DIRT, 60) : DrawList.material(DrawList.GRASS, 70));
            }
        // the cut's sides: rock faces down its length, stepped as the hill goes down
        for (float u = -HX - RING; u > -HX - REACH; u -= 3f) {
            float h = hill(-u - HX + 1.5f);
            if (h < 0.3f) continue;
            for (int e = -1; e <= 1; e += 2)
                d.box(CX + u - 1.5f, h * 0.5f, CZ + e * (CUT + 0.6f), 1.55f, h * 0.5f, 0.6f, null, e < 0 ? ROCK_DARK : ROCK, DrawList.STONE);
        }
    }

    /** The hill's height at (u, v), for its tiles: up to the rim's height inside it. */
    private static float hillAt(float u, float v) {
        float dd = out(u, v);
        if (dd <= RING) return TOP;
        if (dd >= REACH) return 0f;
        return hill(dd);
    }

    /** A tile from (u, v) so big, its corners so high, tilted to them, thick enough to close the seams. */
    private static void tile(DrawList d, float[] f0, float u, float v, float size, float h00, float h10, float h01, float h11, int color, float mat) {
        float gx = (h10 + h11 - h00 - h01) * 0.5f / size, gz = (h01 + h11 - h00 - h10) * 0.5f / size;
        float hm = (h00 + h10 + h01 + h11) * 0.25f;
        float ny = 1f / (float) Math.sqrt(1f + gx * gx + gz * gz), nx = -gx * ny, nz = -gz * ny;
        float el = (float) Math.sqrt(1f + gx * gx), ex = 1f / el, ey = gx / el, ez = 0f;
        float zx = ey * nz - ez * ny, zy = ez * nx - ex * nz, zz = ex * ny - ey * nx;
        float zl = (float) Math.sqrt(zx * zx + zy * zy + zz * zz);
        zx /= zl;
        zy /= zl;
        zz /= zl;
        if (zz < 0f) {
            zx = -zx;
            zy = -zy;
            zz = -zz;
        }
        float[] f = {ex, nx, zx, ey, ny, zy, ez, nz, zz};
        float thick = 0.6f, half = size * 0.5f * 1.08f;
        d.box(CX + u + size * 0.5f - nx * thick, hm - ny * thick, CZ + v + size * 0.5f - nz * thick, half, thick, half, f, color, mat);
    }

    // ---- the machines and what is about them ----

    /** A box turned about the up by a (its z toward (sin a, cos a)), at (u, y, v) of the quarry. */
    private static void at(DrawList d, float u, float y, float v, float hx, float hy, float hz, float a, int col, float mat) {
        float c = (float) Math.cos(a), s = (float) Math.sin(a);
        d.box(CX + u, y, CZ + v, hx, hy, hz, new float[] {c, 0f, s, 0f, 1f, 0f, -s, 0f, c}, col, mat);
    }

    /** A point so far across (x) and along (z) from (u, v), facing a: into p (u, v). */
    private static void local(float u, float v, float a, float across, float along, float[] p) {
        float c = (float) Math.cos(a), s = (float) Math.sin(a);
        p[0] = u + c * across + s * along;
        p[1] = v - s * across + c * along;
    }

    /** A beam from (u0, y0, v0) to (u1, y1, v1) of the quarry, so thick each way (across, up from it). */
    private static void beam(DrawList d, float u0, float y0, float v0, float u1, float y1, float v1, float tx, float ty, int col, float mat) {
        float dx = u1 - u0, dy = y1 - y0, dz = v1 - v0, l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        float zx = dx / l, zy = dy / l, zz = dz / l;
        // across: level, square to it
        float ax = zz, az = -zx, al = (float) Math.sqrt(ax * ax + az * az);
        if (al < 1e-4f) {
            ax = 1f;
            az = 0f;
            al = 1f;
        }
        ax /= al;
        az /= al;
        float yx = zy * az, yy = zz * ax - zx * az, yz = -zy * ax;
        d.box(CX + (u0 + u1) * 0.5f, (y0 + y1) * 0.5f, CZ + (v0 + v1) * 0.5f, tx, ty, l * 0.5f, new float[] {ax, yx, zx, 0f, yy, zy, az, yz, zz}, col, mat);
    }

    private static final float[] p = new float[2], q = new float[2];

    private static void furnish(DrawList d) {
        excavator(d, 10f, 23f, 0f, 2.12f);
        haulTruck(d, 19f, 17.5f, (float) Math.PI, true, 0f);
        // the other haul truck on its way down the east leg, empty
        float tv = -HZ + 30f, ty = H + H * 30f / 48f;
        haulTruck(d, HX + W * 1.5f, tv, (float) Math.PI, false, ty);
        bulldozer(d, -26f, 18.5f, (float) Math.PI * 0.5f);
        // the broken rock before its blade
        for (int k = 0; k < 7; k++) {
            float r = 0.6f + (k % 3) * 0.25f;
            at(d, -16f + (k % 3) * 1.3f, r * 0.5f, 14.5f + (k / 3) * 1.4f, r, r * 0.55f, r * 0.8f, k * 1.3f, 0xB09A7C, DrawList.STONE);
        }
        loader(d, -3f, -21f, -0.6f);
        crusher(d, 30f, -20f);
        // the stockpiles: cones of gravel, a step a ring
        cone(d, 20f, -4f, 6f, 5f, 0xA89C88);
        cone(d, -33.5f, -18f, 5.5f, 3.4f, 0xC9B08A);
        cone(d, -20f, -25.5f, 6f, 3f, 0x8E8678);
        office(d, -39f, 10f);
        // the lamp masts at the floor's corners
        for (int k = 0; k < 4; k++) {
            float u = (k % 2 == 0 ? -1f : 1f) * (HX - 3f), v = (k < 2 ? -1f : 1f) * (HZ - 3f);
            at(d, u, 7f, v, 0.18f, 7f, 0.18f, 0f, 0x8A8E92, DrawList.RAIL);
            at(d, u, 14.1f, v, 1.4f, 0.12f, 0.25f, k * 0.8f, 0x55585C, DrawList.RAIL);
            for (int e = -1; e <= 1; e += 2) at(d, u + e * 0.8f, 13.85f, v, 0.32f, 0.16f, 0.22f, 0f, 0xFFF1C8, DrawList.GLOW);
        }
        // boulders lying about the benches' feet
        java.util.Random rnd = new java.util.Random(0x0A11L);
        for (int k = 0; k < 26; k++) {
            float t = rnd.nextFloat();
            int side = rnd.nextInt(3);
            float u = side == 1 ? HX - 1.5f - rnd.nextFloat() * 2f : -HX + 6f + t * (2f * HX - 12f);
            float v = side == 0 ? -HZ + 1.5f + rnd.nextFloat() * 2f : side == 2 ? HZ - 1.5f - rnd.nextFloat() * 2f : -HZ + 6f + t * (2f * HZ - 12f);
            if (side == 2 && Math.abs(u - 10f) < 9f) continue;
            float r = 0.4f + rnd.nextFloat() * 0.9f;
            at(d, u, r * 0.5f, v, r, r * 0.6f, r * 0.85f, rnd.nextFloat() * 3f, rnd.nextBoolean() ? 0xB09A7C : 0x9C8A70, DrawList.STONE);
        }
    }

    /**
     * The excavator, the biggest thing in the quarry: tracks, the turning house on them, the cab at
     * its front left, the counterweight at its back; the boom up and out, the stick down from it,
     * the bucket at its end. Its tracks at (u, v) facing a, its house turned so far from them.
     */
    private static void excavator(DrawList d, float u, float v, float a, float turn) {
        for (int e = -1; e <= 1; e += 2) {
            local(u, v, a, e * 2.1f, 0f, p);
            at(d, p[0], 0.65f, p[1], 0.6f, 0.65f, 3.4f, a, TYRE, DrawList.RUBBER);
            at(d, p[0], 0.65f, p[1], 0.62f, 0.3f, 2.6f, a, 0x4A4E54, DrawList.RAIL);
        }
        at(d, u, 1.45f, v, 1.6f, 0.25f, 2.2f, a, STEEL, DrawList.RAIL);
        float h = a + turn;
        at(d, u, 2.6f, v, 2.2f, 0.95f, 2.6f, h, YELLOW, DrawList.PAINT);
        local(u, v, h, 0f, -2.8f, p);
        at(d, p[0], 2.5f, p[1], 2.1f, 0.85f, 0.5f, h, 0x2E3236, DrawList.PAINT);
        local(u, v, h, -1.3f, 1.7f, p);
        at(d, p[0], 4.25f, p[1], 0.85f, 0.75f, 0.9f, h, YELLOW, DrawList.PAINT);
        local(u, v, h, -1.3f, 2.62f, p);
        at(d, p[0], 4.3f, p[1], 0.75f, 0.55f, 0.03f, h, GLASS, DrawList.GLASS);
        // the boom: from the house's front up and out, the stick down from its tip, the bucket
        local(u, v, h, 0.4f, 2.2f, p);
        float bu0 = p[0], bv0 = p[1];
        local(u, v, h, 0.4f, 8.2f, q);
        float bu1 = q[0], bv1 = q[1];
        beam(d, bu0, 3.2f, bv0, bu1, 8.4f, bv1, 0.45f, 0.6f, YELLOW, DrawList.PAINT);
        local(u, v, h, 0.4f, 10.6f, p);
        beam(d, bu1, 8.4f, bv1, p[0], 4.6f, p[1], 0.35f, 0.42f, YELLOW_DARK, DrawList.PAINT);
        // the hydraulic rams along them
        local(u, v, h, 0.4f, 3.2f, q);
        beam(d, q[0], 2.6f, q[1], (bu0 + bu1) * 0.5f, 5.6f, (bv0 + bv1) * 0.5f, 0.12f, 0.12f, 0xC9CED2, DrawList.POLISHED);
        // the bucket, open over the truck, a heap of rock in it
        at(d, p[0], 3.9f, p[1], 0.95f, 0.65f, 0.75f, h, 0x6E6A62, DrawList.RAIL);
        at(d, p[0], 4.45f, p[1], 0.8f, 0.25f, 0.6f, h + 0.4f, 0xA8927A, DrawList.STONE);
    }

    /**
     * A haul truck: two axles of big wheels, the cab up on the left of its front deck, the bed
     * sloping up to a canopy over the cab; loaded, a heap of rock in it. At (u, v) facing a, so high.
     */
    private static void haulTruck(DrawList d, float u, float v, float a, boolean loaded, float y) {
        for (int e = -1; e <= 1; e += 2)
            for (int f = -1; f <= 1; f += 2) {
                local(u, v, a, e * 1.75f, f * 2.6f, p);
                at(d, p[0], y + 1.25f, p[1], 0.55f, 1.25f, 1.25f, a, TYRE, DrawList.RUBBER);
                at(d, p[0] + 0f, y + 1.25f, p[1], 0.58f, 0.55f, 0.55f, a, YELLOW_DARK, DrawList.PAINT);
            }
        at(d, u, y + 2.2f, v, 1.5f, 0.35f, 3.9f, a, STEEL, DrawList.RAIL);
        local(u, v, a, 0f, 3.4f, p);
        at(d, p[0], y + 2.9f, p[1], 2f, 0.35f, 0.7f, a, YELLOW, DrawList.PAINT);
        local(u, v, a, -1.1f, 3.4f, p);
        at(d, p[0], y + 3.8f, p[1], 0.75f, 0.6f, 0.6f, a, YELLOW, DrawList.PAINT);
        local(u, v, a, -1.1f, 4.02f, p);
        at(d, p[0], y + 3.85f, p[1], 0.6f, 0.4f, 0.03f, a, GLASS, DrawList.GLASS);
        // the bed: its floor, its sides, its front up into the canopy
        local(u, v, a, 0f, -0.9f, p);
        at(d, p[0], y + 3.3f, p[1], 2.1f, 0.2f, 3.2f, a, YELLOW, DrawList.PAINT);
        for (int e = -1; e <= 1; e += 2) {
            local(u, v, a, e * 2.05f, -0.9f, q);
            at(d, q[0], y + 4f, q[1], 0.1f, 0.75f, 3.2f, a, YELLOW, DrawList.PAINT);
        }
        local(u, v, a, 0f, 2.35f, q);
        at(d, q[0], y + 4.4f, q[1], 2.1f, 1.1f, 0.12f, a, YELLOW, DrawList.PAINT);
        local(u, v, a, 0f, 3.2f, q);
        at(d, q[0], y + 5.4f, q[1], 2.1f, 0.1f, 1f, a, YELLOW_DARK, DrawList.PAINT);
        if (loaded)
            for (int k = 0; k < 5; k++) {
                local(u, v, a, (k % 2 - 0.5f) * 1.4f, -2.4f + k * 0.8f, q);
                at(d, q[0], y + 4.3f, q[1], 0.9f, 0.55f, 0.8f, a + k, 0xA8927A, DrawList.STONE);
            }
    }

    /** A bulldozer: tracks, the body over them, the cab behind, the blade before, the ripper at its back. */
    private static void bulldozer(DrawList d, float u, float v, float a) {
        for (int e = -1; e <= 1; e += 2) {
            local(u, v, a, e * 1.5f, 0f, p);
            at(d, p[0], 0.55f, p[1], 0.45f, 0.55f, 2.4f, a, TYRE, DrawList.RUBBER);
        }
        at(d, u, 1.6f, v, 1.1f, 0.6f, 2.1f, a, YELLOW, DrawList.PAINT);
        local(u, v, a, 0f, -0.9f, p);
        at(d, p[0], 2.7f, p[1], 0.95f, 0.75f, 0.9f, a, YELLOW, DrawList.PAINT);
        local(u, v, a, 0f, -0.0f, q);
        at(d, q[0], 2.7f, q[1], 0.85f, 0.55f, 0.03f, a, GLASS, DrawList.GLASS);
        local(u, v, a, 0f, 3.1f, p);
        at(d, p[0], 0.85f, p[1], 2.1f, 0.85f, 0.2f, a, YELLOW_DARK, DrawList.PAINT);
        for (int e = -1; e <= 1; e += 2) {
            local(u, v, a, e * 1.2f, 2.4f, p);
            at(d, p[0], 1.1f, p[1], 0.12f, 0.12f, 0.8f, a, STEEL, DrawList.RAIL);
        }
        local(u, v, a, 0f, -3f, p);
        at(d, p[0], 0.9f, p[1], 0.15f, 0.9f, 0.15f, a, STEEL, DrawList.RAIL);
        local(u, v, a, 0f, -2.5f, p);
        at(d, p[0], 1.4f, p[1], 0.7f, 0.15f, 0.6f, a, STEEL, DrawList.RAIL);
    }

    /** A wheel loader: front and back halves on four wheels, the cab at the back, the arms up, the bucket raised. */
    private static void loader(DrawList d, float u, float v, float a) {
        for (int e = -1; e <= 1; e += 2)
            for (int f = -1; f <= 1; f += 2) {
                local(u, v, a, e * 1.35f, f * 1.6f, p);
                at(d, p[0], 0.9f, p[1], 0.4f, 0.9f, 0.9f, a, TYRE, DrawList.RUBBER);
            }
        local(u, v, a, 0f, -1.4f, p);
        at(d, p[0], 1.7f, p[1], 1f, 0.7f, 1.5f, a, YELLOW, DrawList.PAINT);
        local(u, v, a, 0f, -0.8f, p);
        at(d, p[0], 3f, p[1], 0.85f, 0.65f, 0.75f, a, YELLOW, DrawList.PAINT);
        local(u, v, a, 0f, -0.04f, q);
        at(d, q[0], 3.05f, q[1], 0.75f, 0.5f, 0.03f, a, GLASS, DrawList.GLASS);
        local(u, v, a, 0f, 1.4f, p);
        at(d, p[0], 1.4f, p[1], 0.9f, 0.5f, 0.9f, a, YELLOW, DrawList.PAINT);
        for (int e = -1; e <= 1; e += 2) {
            local(u, v, a, e * 0.7f, 1.6f, p);
            local(u, v, a, e * 0.7f, 3.8f, q);
            beam(d, p[0], 1.8f, p[1], q[0], 3.2f, q[1], 0.15f, 0.25f, YELLOW_DARK, DrawList.PAINT);
        }
        local(u, v, a, 0f, 4.1f, p);
        at(d, p[0], 3f, p[1], 1.6f, 0.55f, 0.55f, a, 0x6E6A62, DrawList.RAIL);
        at(d, p[0], 3.4f, p[1], 1.3f, 0.3f, 0.4f, a + 0.3f, 0xC9B08A, DrawList.GRAVEL);
    }

    /** The crusher: a hopper on legs, the crusher's box under it, the conveyor up from it to the cone. */
    private static void crusher(DrawList d, float u, float v) {
        at(d, u, 1.6f, v, 2.4f, 1.6f, 2.4f, 0f, 0x5E6A72, DrawList.RAIL);
        at(d, u, 3.9f, v, 3f, 0.8f, 3f, 0f, YELLOW_DARK, DrawList.PAINT);
        at(d, u, 4.75f, v, 2.6f, 0.1f, 2.6f, 0f, 0xA8927A, DrawList.STONE);
        for (int e = -1; e <= 1; e += 2)
            for (int f = -1; f <= 1; f += 2) at(d, u + e * 2.6f, 1.6f, v + f * 2.6f, 0.15f, 1.6f, 0.15f, 0f, STEEL, DrawList.RAIL);
        // the conveyor: from the crusher's foot up over the cone, on its trestles
        float bu0 = u - 2.4f, bv0 = v + 2f, bu1 = 20f, bv1 = -4f;
        beam(d, bu0, 1f, bv0, bu1, 9f, bv1, 0.55f, 0.12f, 0x3A3E44, DrawList.RAIL);
        beam(d, bu0, 1.12f, bv0, bu1, 9.12f, bv1, 0.42f, 0.03f, 0x8A8070, DrawList.RUBBER);
        for (int k = 1; k <= 3; k++) {
            float t = k / 4f, tu = bu0 + (bu1 - bu0) * t, tv = bv0 + (bv1 - bv0) * t, ty = 1f + 8f * t;
            at(d, tu, ty * 0.5f, tv, 0.12f, ty * 0.5f, 0.12f, 0f, STEEL, DrawList.RAIL);
        }
    }

    /** A cone of gravel at (u, v): so wide at its foot, so high, a ring a step. */
    private static void cone(DrawList d, float u, float v, float r, float h, int col) {
        int steps = 6;
        for (int k = 0; k < steps; k++) {
            float t = k / (float) steps, rr = r * (1f - t), hy = h / steps;
            at(d, u, hy * (k + 0.5f), v, rr, hy * 0.5f, rr, k * 0.39f, col, DrawList.material(DrawList.GRAVEL, 60 + k * 20));
        }
    }

    /** The site office: a white cabin on blocks, blue band, a door and windows; a fuel tank beside it. */
    private static void office(DrawList d, float u, float v) {
        at(d, u, 1.6f, v, 3.8f, 1.3f, 1.25f, 0f, 0xEDEDE6, DrawList.PAINT);
        at(d, u, 0.15f, v, 3.6f, 0.15f, 1.1f, 0f, 0x6E6A62, DrawList.STONE);
        at(d, u, 2.6f, v, 3.85f, 0.18f, 1.3f, 0f, 0x2F5D8A, DrawList.PAINT);
        at(d, u + 2.6f, 1.45f, v - 1.27f, 0.45f, 1f, 0.03f, 0f, 0x3A4A5A, DrawList.PAINT);
        for (int k = 0; k < 2; k++) at(d, u - 2.4f + k * 2.2f, 1.9f, v - 1.27f, 0.6f, 0.4f, 0.03f, 0f, GLASS, DrawList.GLASS);
        at(d, u - 4.8f, 1f, v + 3.5f, 0.9f, 1f, 1.6f, 0f, 0xC8322A, DrawList.PAINT);
    }
}
