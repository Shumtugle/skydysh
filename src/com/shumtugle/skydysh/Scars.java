package com.shumtugle.skydysh;

import java.util.ArrayList;
import java.util.Random;

/**
 * Where brums went off in the town: a crater, the earth thrown up round a black pit lit violet
 * at its bottom as the jet's light was; the road round it broken into slabs heaved up on their
 * edges, rubble thrown far; cracks running out of it, and round between them; where a crack runs
 * into a house it goes on up its wall, and the front of a house near is torn at its foot, its
 * windows blown in, soot up it, its brick in a heap. They stay: kept between games, so many at most (the
 * oldest goes when a new one comes past that).
 */
final class Scars {
    static final int MOST = 40;
    static final String SAVE = "scars", SAVE_AT = "scar";
    // how far off the eye they are drawn
    static final float SEEN = 150f;
    // the cracks: how many out of a spot, how long, in steps of so long
    static final int RAYS = 8;
    static final float RAY_FROM = 6f, RAY_TO = 13f, STEP_FROM = 1.1f, STEP_TO = 2f;
    // a crack up a wall: how high
    static final float UP_FROM = 3f, UP_TO = 9f;
    static final int DARK = 0x0E0B14, VIOLET = 0xA25BFF, DEEP = 0x5A2AA8, RUBBLE = 0x3A3540;

    private final float[] x = new float[MOST], z = new float[MOST];
    private final int[] packed = new int[MOST];
    private final ArrayList<Piece>[] built;
    private int n;

    @SuppressWarnings("unchecked")
    Scars() {
        built = new ArrayList[MOST];
    }

    /** The kept spots, from the save. */
    void load(World.Host host) {
        n = 0;
        int m = Math.min(MOST, Math.max(0, host.loadInt(SAVE)));
        for (int k = 0; k < m; k++) put(host.loadInt(SAVE_AT + k));
    }

    /** A new spot at (sx, sz), kept; the oldest dropped if there are too many. */
    void add(World.Host host, float sx, float sz) {
        if (Island.off(sx, sz)) return;
        // one close by already: the same spot, torn again
        for (int k = 0; k < n; k++) if ((x[k] - sx) * (x[k] - sx) + (z[k] - sz) * (z[k] - sz) < 9f) return;
        int p = ((Math.round(sx) + 32768) & 0xFFFF) << 16 | (Math.round(sz) + 32768) & 0xFFFF;
        if (n == MOST) {
            System.arraycopy(x, 1, x, 0, MOST - 1);
            System.arraycopy(z, 1, z, 0, MOST - 1);
            System.arraycopy(packed, 1, packed, 0, MOST - 1);
            System.arraycopy(built, 1, built, 0, MOST - 1);
            n--;
        }
        put(p);
        host.saveInt(SAVE, n);
        for (int k = 0; k < n; k++) host.saveInt(SAVE_AT + k, packed[k]);
    }

    /** A spot at (sx, sz) that is a job's own: gone with it, not kept. */
    void place(float sx, float sz) {
        put(((Math.round(sx) + 32768) & 0xFFFF) << 16 | (Math.round(sz) + 32768) & 0xFFFF);
    }

    private void put(int p) {
        packed[n] = p;
        x[n] = ((p >>> 16) & 0xFFFF) - 32768;
        z[n] = (p & 0xFFFF) - 32768;
        built[n] = null;
        n++;
    }

    int count() {
        return n;
    }

    void draw(DrawList d, City city, float ex, float ez) {
        for (int k = 0; k < n; k++) {
            if ((x[k] - ex) * (x[k] - ex) + (z[k] - ez) * (z[k] - ez) > SEEN * SEEN) continue;
            if (built[k] == null) built[k] = build(city, x[k], z[k], packed[k]);
            ArrayList<Piece> b = built[k];
            for (int q = 0; q < b.size(); q++) {
                Piece p = b.get(q);
                d.box(p.x, p.y, p.z, p.hx, p.hy, p.hz, p.t, p.color, p.material);
            }
        }
    }

    /** A box of one: where, its half sizes, how turned, its color and stuff. */
    private static final class Piece {
        float x, y, z, hx, hy, hz;
        float[] t;
        int color, material;
    }

    // ---- the making of one ----

    private final float[] wall = new float[5];

    private ArrayList<Piece> build(City city, float cx, float cz, int seed) {
        ArrayList<Piece> out = new ArrayList<>();
        Random r = new Random(seed * 2654435761L);
        float cy = city.ground(cx, cz);
        crater(out, r, cx, cy, cz);
        slabs(out, city, r, cx, cy, cz);
        // rubble thrown round it: lumps of the road and of what was under it, the bigger nearer
        for (int k = 0; k < RUBBLE_N; k++) {
            float a = r.nextFloat() * 6.2832f, f = PIT + 0.4f + r.nextFloat() * r.nextFloat() * RUBBLE_FAR;
            float s = (0.07f + r.nextFloat() * 0.2f) * (1.4f - f / (PIT + RUBBLE_FAR));
            float px = cx + (float) Math.sin(a) * f, pz = cz + (float) Math.cos(a) * f;
            if (city.wallAt(px, pz, cy, wall)) continue;
            int c = k % 3 == 0 ? SOIL : k % 3 == 1 ? ROAD : RUBBLE;
            add(out, px, city.ground(px, pz) + s * 0.8f, pz, s * (1f + r.nextFloat()), s, s * (0.8f + r.nextFloat() * 0.6f),
                    tilt(r.nextFloat() * 6.2832f, (r.nextFloat() - 0.5f) * 0.9f), c, DrawList.STONE);
        }
        // the cracks out of it, and the road between them broken into plates
        float a0 = r.nextFloat() * 6.2832f;
        for (int k = 0; k < RAYS; k++) {
            float a = a0 + k * 6.2832f / RAYS + (r.nextFloat() - 0.5f) * 0.5f;
            float far = RAY_FROM + r.nextFloat() * (RAY_TO - RAY_FROM);
            crack(out, city, r, cx + (float) Math.sin(a) * RIM, cy, cz + (float) Math.cos(a) * RIM, a, far, 0.34f, true);
            // a ring crack across to the next ray, part of the way out: the plates
            float ring = RIM + 1.2f + r.nextFloat() * 2.4f;
            ring(out, city, r, cx, cy, cz, a, a0 + (k + 1) * 6.2832f / RAYS, ring);
        }
        // a house near: its front torn where the blast met it
        breach(out, city, r, cx, cy, cz);
        return out;
    }

    // the crater: the pit's radius, its rim's, how high the rim is thrown up; the slabs of road
    // round it, how many; the rubble, how much, how far
    static final float PIT = 1.5f, RIM = 2.9f, RIM_UP = 0.55f, RUBBLE_FAR = 7f;
    static final int SLABS = 11, RUBBLE_N = 34;
    // what it is made of: the earth under the road, the road, the brick of a house
    static final int SOIL = 0x6E5038, SOIL_DARK = 0x3A2A1E, ROAD = 0x55545A, BRICK = 0xA0523A, SOOT = 0x1A1614;

    /**
     * The crater: from the rim the earth goes down every way to the pit, brown, darker as it goes;
     * the pit black, the jet's violet glowing at its bottom.
     */
    private void crater(ArrayList<Piece> out, Random r, float cx, float cy, float cz) {
        int n = 18;
        for (int k = 0; k < n; k++) {
            float a = (k + r.nextFloat() * 0.4f) * 6.2832f / n;
            float mid = (PIT + RIM) * 0.5f, up = RIM_UP * (0.7f + r.nextFloat() * 0.6f);
            float px = cx + (float) Math.sin(a) * mid, pz = cz + (float) Math.cos(a) * mid;
            // a slope from the pit's edge up to the rim: leaning in toward the middle
            float run = RIM - PIT, len = (float) Math.sqrt(run * run + up * up), lean = (float) Math.atan2(up, run);
            add(out, px, cy + up * 0.5f, pz, 0.62f + r.nextFloat() * 0.2f, 0.06f, len * 0.5f + 0.05f,
                    pitch(a, lean), k % 2 == 0 ? SOIL : Street.mix(SOIL, SOIL_DARK, 0.4f), DrawList.STONE);
        }
        // the pit
        for (int k = 0; k < 3; k++) {
            float s = PIT * (1f - k * 0.18f) + 0.15f;
            flat(out, cx + (r.nextFloat() - 0.5f) * 0.3f, cy + 0.03f + k * 0.006f, cz + (r.nextFloat() - 0.5f) * 0.3f, s, s * (0.85f + r.nextFloat() * 0.15f),
                    r.nextFloat() * 3.1416f, k == 0 ? SOIL_DARK : DARK, DrawList.PAINT);
        }
        flat(out, cx, cy + 0.05f, cz, 0.4f, 0.32f, r.nextFloat() * 3.1416f, VIOLET, DrawList.GLOW);
        flat(out, cx, cy + 0.055f, cz, 0.16f, 0.14f, r.nextFloat() * 3.1416f, 0xF1E0FF, DrawList.GLOW);
    }

    /** The road round the crater broken up: slabs of it heaved up on their inner edge, leaning out. */
    private void slabs(ArrayList<Piece> out, City city, Random r, float cx, float cy, float cz) {
        for (int k = 0; k < SLABS; k++) {
            float a = (k + r.nextFloat() * 0.6f) * 6.2832f / SLABS;
            float f = RIM + 0.3f + r.nextFloat() * 1.1f, w = 0.55f + r.nextFloat() * 0.45f, l = 0.5f + r.nextFloat() * 0.5f;
            float px = cx + (float) Math.sin(a) * f, pz = cz + (float) Math.cos(a) * f;
            if (city.wallAt(px, pz, cy, wall)) continue;
            float g = city.ground(px, pz), lift = 0.25f + r.nextFloat() * 0.55f;
            add(out, px, g + lift * 0.5f + 0.06f, pz, w, 0.11f, l, pitch(a + (r.nextFloat() - 0.5f) * 0.5f, -lift / l * 0.9f),
                    k % 4 == 0 ? Street.mix(ROAD, 0x2A2A2E, 0.5f) : ROAD, DrawList.ASPHALT);
            // under its raised edge, the earth showing
            add(out, cx + (float) Math.sin(a) * (f - l * 0.8f), g + 0.05f, cz + (float) Math.cos(a) * (f - l * 0.8f), w * 0.8f, 0.05f, 0.25f, yaw(a), SOIL_DARK, DrawList.STONE);
        }
    }

    /** A crack round the crater from ray a to ray b at so far out: the road between broken into plates. */
    private void ring(ArrayList<Piece> out, City city, Random r, float cx, float cy, float cz, float a, float b, float far) {
        int steps = 3;
        float px = cx + (float) Math.sin(a) * far, pz = cz + (float) Math.cos(a) * far, py = city.ground(px, pz);
        for (int k = 1; k <= steps; k++) {
            float t = a + (b - a) * k / steps, f = far + (r.nextFloat() - 0.5f) * 0.8f;
            float qx = cx + (float) Math.sin(t) * f, qz = cz + (float) Math.cos(t) * f;
            if (city.wallAt(qx, qz, cy, wall)) return;
            float qy = city.ground(qx, qz);
            if (Math.abs(qy - py) > 0.6f) return;
            seg(out, px, py + 0.035f, pz, qx, qy + 0.035f, qz, 0f, 1f, 0f, 0.12f, DARK, DrawList.PAINT);
            px = qx;
            py = qy;
            pz = qz;
        }
    }

    // the front of a house torn: met within so far; the hole how wide, how high
    static final float BREACH_FAR = 11f, HOLE_W = 1.3f, HOLE_H = 1.6f;

    /**
     * The nearest house front the blast met, if near: a hole torn in it at the foot, black within,
     * its edges broken back to the brick; the windows over it blown in; soot up the wall; the bricks
     * and the stone of it in a heap at its foot.
     */
    private void breach(ArrayList<Piece> out, City city, Random r, float cx, float cy, float cz) {
        float best = Float.MAX_VALUE, bx = 0f, bz = 0f, nx = 0f, nz = 0f, top = 0f;
        for (int k = 0; k < 16; k++) {
            float a = k * 6.2832f / 16f, sa = (float) Math.sin(a), ca = (float) Math.cos(a);
            for (float f = 1f; f < BREACH_FAR; f += 0.5f) {
                float qx = cx + sa * f, qz = cz + ca * f;
                if (!city.wallAt(qx, qz, cy, wall)) continue;
                if (f < best && face(cx + sa * (f - 0.5f), cz + ca * (f - 0.5f), qx, qz)) {
                    best = f;
                    bx = faceX;
                    bz = faceZ;
                    nx = faceNX;
                    nz = faceNZ;
                    top = wall[4];
                }
                break;
            }
        }
        if (best == Float.MAX_VALUE) return;
        float g = city.ground(bx + nx * 0.6f, bz + nz * 0.6f);
        float sx = -nz, sz = nx;
        float near = 1f - best / BREACH_FAR, w = HOLE_W * (0.7f + 0.6f * near), h = HOLE_H * (0.7f + 0.6f * near);
        // soot round it and up the wall
        for (int k = 0; k < 5; k++) {
            float side = (r.nextFloat() - 0.5f) * w * 2.2f, hy = g + h * (0.6f + k * 0.45f);
            if (hy > top - 0.3f) break;
            face(out, bx, hy, bz, nx, nz, sx, sz, side, 0.07f + k * 0.012f, w * (1.3f - k * 0.18f), h * 0.5f, SOOT, DrawList.PAINT);
        }
        // the hole, black within, and its edges broken back to the brick
        face(out, bx, g + h * 0.5f, bz, nx, nz, sx, sz, 0f, 0.15f, w, h * 0.5f, 0x0A0808, DrawList.PAINT);
        for (int k = 0; k < 12; k++) {
            float t = k / 12f * 6.2832f, ex = (float) Math.cos(t) * (w + 0.12f), ey = (float) Math.sin(t) * (h * 0.5f + 0.1f);
            if (g + h * 0.5f + ey < g + 0.05f) continue;
            float s = 0.12f + r.nextFloat() * 0.16f;
            face(out, bx, g + h * 0.5f + ey, bz, nx, nz, sx, sz, ex, 0.17f, s * 1.4f, s, BRICK, DrawList.STONE);
        }
        // the windows over it blown in: black panes, a shard or two left
        for (int k = 0; k < 2; k++) {
            float side = (k == 0 ? -1f : 1f) * (w * 0.6f + 0.5f + r.nextFloat() * 0.6f), hy = g + h + 1.4f + r.nextFloat() * 0.6f;
            if (hy > top - 0.5f) break;
            face(out, bx, hy, bz, nx, nz, sx, sz, side, 0.14f, 0.45f, 0.65f, 0x141218, DrawList.PAINT);
            face(out, bx, hy - 0.45f, bz, nx, nz, sx, sz, side - 0.2f, 0.16f, 0.1f, 0.18f, 0xBFD6DE, DrawList.GLASS);
        }
        // the heap at its foot: brick and stone out over the pavement
        for (int k = 0; k < 18; k++) {
            float side = (r.nextFloat() - 0.5f) * w * 3f, off = 0.3f + r.nextFloat() * r.nextFloat() * 2.6f;
            float px = bx + sx * side + nx * off, pz = bz + sz * side + nz * off;
            float s = (0.08f + r.nextFloat() * 0.17f) * (1.2f - off / 3f);
            add(out, px, city.ground(px, pz) + s * 0.8f, pz, s * 1.5f, s, s, tilt(r.nextFloat() * 6.2832f, (r.nextFloat() - 0.5f) * 0.8f),
                    k % 3 == 0 ? STONE_GREY : BRICK, DrawList.STONE);
        }
    }

    static final int STONE_GREY = 0x9A9088;

    // the face last found (see face): a point on it, its normal out
    private float faceX, faceZ, faceNX, faceNZ;

    /** The face of the wall in wall[] that the way from (px, pz) to (qx, qz) came at; false if none. */
    private boolean face(float px, float pz, float qx, float qz) {
        float out0 = wall[0] - px, out1 = px - wall[2], out2 = wall[1] - pz, out3 = pz - wall[3];
        float most = Math.max(Math.max(out0, out1), Math.max(out2, out3));
        if (most <= 0f) return false;
        faceNX = 0f;
        faceNZ = 0f;
        if (most == out0) { faceNX = -1f; faceX = wall[0]; faceZ = clamp(pz + (qz - pz) * 0.5f, wall[1], wall[3]); }
        else if (most == out1) { faceNX = 1f; faceX = wall[2]; faceZ = clamp(pz + (qz - pz) * 0.5f, wall[1], wall[3]); }
        else if (most == out2) { faceNZ = -1f; faceZ = wall[1]; faceX = clamp(px + (qx - px) * 0.5f, wall[0], wall[2]); }
        else { faceNZ = 1f; faceZ = wall[3]; faceX = clamp(px + (qx - px) * 0.5f, wall[0], wall[2]); }
        return true;
    }

    /** A flat piece on a wall's face: at (x, y, z) on it, so far along it and out off it, its half width and height. */
    private static void face(ArrayList<Piece> out, float x, float y, float z, float nx, float nz, float sx, float sz,
            float along, float off, float hw, float hh, int color, int material) {
        float px = x + sx * along + nx * off, pz = z + sz * along + nz * off;
        // its columns: along the face, up, out of it (right-handed)
        float[] t = {sx, 0f, nx, 0f, 1f, 0f, sz, 0f, nz};
        if (sx * nz - sz * nx < 0f) {
            t[0] = -sx;
            t[6] = -sz;
        }
        add(out, px, y, pz, hw, hh, 0.012f, t, color, material);
    }

    /** A turn about the upright by a, then leaning by p about its own across (its far end up for p above 0). */
    private static float[] pitch(float a, float p) {
        float c = (float) Math.cos(a), s = (float) Math.sin(a), cp = (float) Math.cos(p), sp = (float) Math.sin(p);
        // columns: across (c, 0, -s), up leaned, along leaned (s cp, sp, c cp)
        float ux = -s * sp, uy = cp, uz = -c * sp;
        return new float[] {c, ux, s * cp, 0f, uy, sp, -s, uz, c * cp};
    }

    /** A lump turned every way: about the upright by a, then tipped by p. */
    private static float[] tilt(float a, float p) {
        return pitch(a, p);
    }

    /** A crack over the ground from (px, pz) heading a so far, narrowing; branching once maybe; up a wall it meets. */
    private void crack(ArrayList<Piece> out, City city, Random r, float px, float feet, float pz, float a, float far, float wide, boolean branch) {
        float py = city.ground(px, pz);
        float went = 0f;
        boolean forked = !branch;
        while (went < far) {
            float step = STEP_FROM + r.nextFloat() * (STEP_TO - STEP_FROM);
            a += (r.nextFloat() - 0.5f) * 0.9f;
            float qx = px + (float) Math.sin(a) * step, qz = pz + (float) Math.cos(a) * step;
            // the sea: no further
            if (qz < City.SHORE * City.CELL + City.WATERLINE) return;
            if (city.wallAt(qx, qz, feet, wall)) {
                up(out, r, px, py, pz, qx, qz, wide);
                return;
            }
            float qy = city.ground(qx, qz);
            if (Math.abs(qy - py) > 0.6f) return;
            float w = wide * (1f - went / far * 0.75f);
            seg(out, px, py + 0.035f, pz, qx, qy + 0.035f, qz, 0f, 1f, 0f, w, DARK, DrawList.PAINT);
            seg(out, px, py + 0.05f, pz, qx, qy + 0.05f, qz, 0f, 1f, 0f, w * 0.35f, went < far * 0.5f ? VIOLET : DEEP, DrawList.GLOW);
            px = qx;
            py = qy;
            pz = qz;
            went += step;
            if (!forked && went > far * 0.35f && r.nextFloat() < 0.5f) {
                forked = true;
                crack(out, city, r, px, feet, pz, a + (r.nextBoolean() ? 0.7f : -0.7f), (far - went) * 0.7f, w * 0.7f, false);
            }
        }
    }

    /** Where the crack from (px, pz) toward (qx, qz) meets the wall: up its face, zigzag. */
    private void up(ArrayList<Piece> out, Random r, float px, float py, float pz, float qx, float qz, float wide) {
        // the face it came at: whichever side of the box (px, pz) is out past
        if (!face(px, pz, qx, qz)) return;
        float nx = faceNX, nz = faceNZ, fx = faceX, fz = faceZ;
        fx += nx * 0.04f;
        fz += nz * 0.04f;
        // along the face, sideways: the one across its normal
        float sx = -nz, sz = nx;
        float high = Math.min(wall[4] - py - 0.5f, UP_FROM + r.nextFloat() * (UP_TO - UP_FROM));
        float y = py, h = 0f;
        float w = wide;
        while (h < high) {
            float step = 0.8f + r.nextFloat() * 1.1f, side = (r.nextFloat() - 0.5f) * 1.2f;
            float gx = fx + sx * side, gz = fz + sz * side, gy = y + step;
            seg(out, fx, y, fz, gx, gy, gz, nx, 0f, nz, w, DARK, DrawList.PAINT);
            seg(out, fx + nx * 0.02f, y, fz + nz * 0.02f, gx + nx * 0.02f, gy, gz + nz * 0.02f, nx, 0f, nz, w * 0.35f, VIOLET, DrawList.GLOW);
            fx = gx;
            fz = gz;
            y = gy;
            h += step;
            w *= 0.85f;
        }
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : v > hi ? hi : v;
    }

    /** A flat plate on the ground: half sizes across and along, turned a. */
    private static void flat(ArrayList<Piece> out, float x, float y, float z, float across, float along, float a, int color, int material) {
        add(out, x, y, z, across, 0.015f, along, yaw(a), color, material);
    }

    /** A strip from a to b, so wide, lying on the face whose normal is n. */
    private static void seg(ArrayList<Piece> out, float ax, float ay, float az, float bx, float by, float bz, float nx, float ny, float nz, float wide, int color, int material) {
        float zx = bx - ax, zy = by - ay, zz = bz - az, len = (float) Math.sqrt(zx * zx + zy * zy + zz * zz);
        if (len < 1e-3f) return;
        zx /= len;
        zy /= len;
        zz /= len;
        // the normal made square to the strip
        float dn = nx * zx + ny * zy + nz * zz;
        float yx = nx - dn * zx, yy = ny - dn * zy, yz = nz - dn * zz, yl = (float) Math.sqrt(yx * yx + yy * yy + yz * yz);
        if (yl < 1e-3f) return;
        yx /= yl;
        yy /= yl;
        yz /= yl;
        float xx = yy * zz - yz * zy, xy = yz * zx - yx * zz, xz = yx * zy - yy * zx;
        float[] t = {xx, yx, zx, xy, yy, zy, xz, yz, zz};
        add(out, (ax + bx) * 0.5f, (ay + by) * 0.5f, (az + bz) * 0.5f, wide * 0.5f, 0.015f, len * 0.5f + wide * 0.3f, t, color, material);
    }

    private static void add(ArrayList<Piece> out, float x, float y, float z, float hx, float hy, float hz, float[] t, int color, int material) {
        Piece p = new Piece();
        p.x = x;
        p.y = y;
        p.z = z;
        p.hx = hx;
        p.hy = hy;
        p.hz = hz;
        p.t = t;
        p.color = color;
        p.material = material;
        out.add(p);
    }

    private static float[] yaw(float a) {
        float c = (float) Math.cos(a), s = (float) Math.sin(a);
        return new float[] {c, 0f, s, 0f, 1f, 0f, -s, 0f, c};
    }
}
