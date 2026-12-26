package com.shumtugle.skydysh;

import java.util.Arrays;

/**
 * The town's cars as whole bodies: pressed steel over the wheels, a cabin of glass set on it, round
 * wheels. Each kind is drawn out of a few lines, its lengths those of the boxes it stands in for, so
 * whatever is run into is where it was. What is a lamp, a seam or a pane the shader tells by the place.
 *
 * A corner is seven numbers: its place in the car (x right, y up, z ahead), the way its face looks,
 * and what it belongs to: 0 the body, 1 the cabin, 2 a wheel, 3 the dark underneath, 4 a bumper.
 */
final class CarBody {
    static final int SIZE = 7;
    static final int BODY = 0, CABIN = 1, WHEEL = 2, UNDER = 3, BUMPER = 4;

    // half the length, half the width, the belt under the windows, the roof, a wheel's place and radius
    private static final float[][] DIMS = {
            {2.25f, 0.90f, 0.86f, 1.36f, 1.38f, 0.33f},
            {1.98f, 0.88f, 0.87f, 1.40f, 1.22f, 0.32f},
            {1.68f, 0.80f, 0.84f, 1.50f, 1.05f, 0.29f},
            {2.25f, 0.90f, 0.86f, 1.36f, 1.38f, 0.33f},
            {2.42f, 0.95f, 1.08f, 2.06f, 1.60f, 0.34f}};
    // the cabin's foot, back and front, and its roof's, back and front
    private static final float[][] CAB = {
            {-1.42f, 1.02f, -0.88f, 0.36f},
            {-1.86f, 0.98f, -1.52f, 0.34f},
            {-1.52f, 0.86f, -1.18f, 0.30f},
            {-1.42f, 1.02f, -0.88f, 0.36f},
            {-2.38f, 1.78f, -2.34f, 1.16f}};
    // how high the bonnet stands at the nose, and the boot at the tail
    private static final float[][] ENDS = {{0.70f, 0.80f}, {0.70f, 0.80f}, {0.70f, 0.80f}, {0.70f, 0.80f}, {0.88f, 1.06f}};

    float[] v = new float[SIZE * 4096];
    int n;

    static float[] dims(int kind) { return DIMS[kind]; }

    static float[] cab(int kind) { return CAB[kind]; }

    static int kinds() { return DIMS.length; }

    private static float sq(float a, float p) { return Math.signum(a) * (float) Math.pow(Math.abs(a), p); }

    private static float ease(float a, float b, float x) {
        float t = Math.max(0f, Math.min(1f, (x - a) / (b - a)));
        return t * t * (3f - 2f * t);
    }

    /** The body's skin at u along (-1 the tail, 1 the nose) and k round, from the sill on the right over the top to the left's. */
    private static void body(int kind, float u, float k, float[] p) {
        float[] m = DIMS[kind], c = CAB[kind], e = ENDS[kind];
        float L = m[0], z = u * L;
        // the ends drawn in round
        float end = Math.abs(u) < 0.86f ? 0f : (Math.abs(u) - 0.86f) / 0.14f, in = 1f - (float) Math.sqrt(Math.max(0f, 1f - end * end));
        float half = m[1] * (1f - 0.075f * ease(0.45f, 1f, Math.abs(u)) - 0.17f * in);
        float deck = z > c[1] - 0.12f ? m[2] + (e[0] - m[2]) * ease(c[1] - 0.12f, L, z) : z < c[0] ? m[2] + (e[1] - m[2]) * ease(-c[0], L, -z) : m[2];
        deck -= 0.13f * in;
        float low = 0.27f + 0.10f * in, mid = 0.60f, crown = 0.035f;
        // round the section: up the side, over the shoulder, across the top
        float a = k * 2f - 1f, s = Math.signum(a), t = 1f - Math.abs(a);
        float x, y;
        if (t < 0.55f) {
            float w = t / 0.55f;
            y = low + (deck - 0.075f - low) * w;
            float bulge = 1f - 0.055f * sq2((y - mid) / 0.32f) - 0.035f * ease(0.5f, 1f, w);
            x = half * bulge;
        } else if (t < 0.72f) {
            float w = (t - 0.55f) / 0.17f, g = (float) Math.sin(w * Math.PI / 2), h = 1f - (float) Math.cos(w * Math.PI / 2);
            y = deck - 0.075f + 0.075f * g;
            x = half * 0.91f - 0.085f * h;
        } else {
            float w = (t - 0.72f) / 0.28f;
            x = (half * 0.91f - 0.085f) * (1f - w);
            y = deck + crown * (1f - (1f - w) * (1f - w));
        }
        p[0] = -s * x;
        p[1] = y;
        p[2] = z - Math.signum(u) * 0f;
    }

    private static float sq2(float a) { return a * a; }

    /** The cabin's skin at k round it (0 to 1) and h up it: to 0.8 the sides, on over the roof to its middle. */
    private static void cabin(int kind, float k, float h, float[] p) {
        float[] m = DIMS[kind], c = CAB[kind];
        float up = Math.min(1f, h / 0.8f), over = Math.max(0f, (h - 0.8f) / 0.2f);
        float y0 = m[2] - 0.03f, y1 = m[3] - 0.055f;
        float r = (float) Math.sin(Math.min(1f, up) * Math.PI / 2 * 0.96f);
        float back = c[0] + (c[2] - c[0]) * up, front = c[1] + (c[3] - c[1]) * up;
        float wide = m[1] * (0.905f - (kind == 4 ? 0.06f : 0.17f) * up - 0.02f * r);
        float mz = (back + front) * 0.5f, hz = (front - back) * 0.5f;
        float a = (float) (k * 2 * Math.PI), ca = sq((float) Math.cos(a), 0.30f), sa = sq((float) Math.sin(a), 0.30f);
        float shut = 1f - over;
        float edge = over > 0f ? (float) Math.sqrt(Math.max(0f, 1f - (1f - over) * (1f - over))) : 0f;
        p[0] = wide * sa * (over > 0f ? shut * 0.999f : 1f);
        p[2] = mz + hz * ca * (over > 0f ? shut * 0.999f : 1f);
        p[1] = over > 0f ? y1 + 0.055f * Math.min(1f, edge * 1.05f) : y0 + (y1 - y0) * up;
        // the panes a little bowed
        if (over == 0f) p[2] += Math.signum(ca) * 0.05f * (1f - sa * sa) * (Math.abs(ca) > 0.98f ? 1f : 0f);
    }

    private void put(float[] a, float nx, float ny, float nz, float part) {
        if ((n + 1) * SIZE > v.length) v = Arrays.copyOf(v, v.length * 2);
        int o = n++ * SIZE;
        v[o] = a[0];
        v[o + 1] = a[1];
        v[o + 2] = a[2];
        v[o + 3] = nx;
        v[o + 4] = ny;
        v[o + 5] = nz;
        v[o + 6] = part;
    }

    private interface Skin { void at(float u, float v, float[] p); }

    /** A skin in so many patches each way, its corners' faces looking the way the skin itself turns there. */
    private void skin(Skin s, float u0, float u1, int nu, float v0, float v1, int nv, float part, float cx, float cy, float cz) {
        float[] p = new float[3], a = new float[3], b = new float[3], c = new float[3], d = new float[3];
        float[][] at = new float[(nu + 1) * (nv + 1)][6];
        float e = 0.004f;
        for (int i = 0; i <= nu; i++) for (int j = 0; j <= nv; j++) {
            float u = u0 + (u1 - u0) * i / nu, w = v0 + (v1 - v0) * j / nv;
            s.at(u, w, p);
            s.at(Math.min(u1, u + e), w, a);
            s.at(Math.max(u0, u - e), w, b);
            s.at(u, Math.min(v1, w + e), c);
            s.at(u, Math.max(v0, w - e), d);
            float ax = a[0] - b[0], ay = a[1] - b[1], az = a[2] - b[2], bx = c[0] - d[0], by = c[1] - d[1], bz = c[2] - d[2];
            float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx, l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (l < 1e-9f) {
                nx = 0f;
                ny = 1f;
                nz = 0f;
                l = 1f;
            }
            if (nx * (p[0] - cx) + ny * (p[1] - cy) + nz * (p[2] - cz) < 0f) l = -l;
            float[] q = at[i * (nv + 1) + j];
            System.arraycopy(p, 0, q, 0, 3);
            q[3] = nx / l;
            q[4] = ny / l;
            q[5] = nz / l;
        }
        for (int i = 0; i < nu; i++) for (int j = 0; j < nv; j++) {
            float[] q = at[i * (nv + 1) + j], r = at[(i + 1) * (nv + 1) + j], t = at[(i + 1) * (nv + 1) + j + 1], w = at[i * (nv + 1) + j + 1];
            for (float[] f : new float[][]{q, r, t, q, t, w}) put(f, f[3], f[4], f[5], part);
        }
    }

    /** A kind of car, near (fine) or far off. */
    void build(final int kind, boolean fine) {
        final float[] m = DIMS[kind];
        int nz = fine ? 34 : 14, nk = fine ? 28 : 12;
        // the body, its stations closer toward the ends
        skin(new Skin() {
            public void at(float u, float w, float[] p) {
                float g = Math.signum(u) * (1f - (float) Math.pow(1f - Math.abs(u), 1.7));
                body(kind, g, w, p);
            }
        }, -1f, 1f, nz, 0f, 1f, nk, BODY, 0f, 0.5f, 0f);
        // its two ends shut
        for (int s = -1; s <= 1; s += 2) {
            final int g = s;
            skin(new Skin() {
                final float[] q = new float[3];
                public void at(float u, float w, float[] p) {
                    body(kind, g, w, q);
                    float k = 1f - u;
                    p[0] = q[0] * (k + (1f - k) * 0.0f);
                    p[1] = 0.37f + (q[1] - 0.37f) * k;
                    p[2] = q[2] + g * 0.03f * (1f - k * k);
                }
            }, 0f, 1f, 4, 0f, 1f, nk, BODY, 0f, 0.55f, 0f);
            // the bumper: a bar bent round the corners
            skin(new Skin() {
                public void at(float u, float w, float[] p) {
                    float a = u * 1.25f, co = (float) Math.cos(a), si = (float) Math.sin(a), b = (float) (w * 2 * Math.PI);
                    float out = 0.045f * (float) Math.cos(b);
                    float x = (m[1] - 0.02f) * sq(si / 0.949f, 0.62f), z = m[0] - 0.13f + 0.16f * sq((co - 0.315f) / 0.685f, 0.55f);
                    p[0] = x + out * si;
                    p[1] = 0.41f + 0.085f * (float) Math.sin(b);
                    p[2] = g * (z + out * co);
                }
            }, -1f, 1f, fine ? 18 : 8, 0f, 1f, fine ? 10 : 6, BUMPER, 0f, 0.41f, s * (m[0] - 0.4f));
        }
        skin(new Skin() {
            public void at(float u, float w, float[] p) { cabin(kind, u, w, p); }
        }, 0f, 1f, fine ? 48 : 20, 0f, 1f, fine ? 14 : 7, CABIN, 0f, m[2], (CAB[kind][0] + CAB[kind][1]) * 0.5f);
        // the dark underneath, seen through the arches
        float x = m[1] * 0.70f, z = m[0] * 0.93f;
        slab(-x, 0.24f, -z, x, 0.80f, z);
        for (int s = -1; s <= 1; s += 2) for (int e = -1; e <= 1; e += 2) wheel(s, e * m[4], m, fine);
    }

    private void slab(float x0, float y0, float z0, float x1, float y1, float z1) {
        float[][] c = {{x0, y0, z0}, {x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0}, {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}};
        int[][] f = {{0, 1, 2, 3, 0, 0, -1}, {4, 5, 6, 7, 0, 0, 1}, {0, 3, 7, 4, -1, 0, 0}, {1, 2, 6, 5, 1, 0, 0}, {0, 1, 5, 4, 0, -1, 0}, {3, 2, 6, 7, 0, 1, 0}};
        for (int[] q : f) for (int k : new int[]{0, 1, 2, 0, 2, 3}) put(c[q[k]], q[4], q[5], q[6], UNDER);
    }

    /** A wheel turned out of one line: the tyre's tread, its shoulder, the rim's lip, the disc in it. */
    private void wheel(final int side, final float at, float[] m, boolean fine) {
        final float r = m[5], out = m[1] - 0.015f;
        final float[][] line = {{0.17f, 0.80f}, {0.165f, 0.97f}, {0.13f, 1f}, {0.05f, 1f}, {0.012f, 0.965f}, {0f, 0.86f}, {0.004f, 0.70f}, {0.018f, 0.66f}, {0.045f, 0.62f}, {0.035f, 0.30f}, {0.022f, 0.16f}, {0.018f, 0f}};
        final int n = line.length - 1;
        skin(new Skin() {
            public void at(float u, float w, float[] p) {
                float q = Math.min(w * n, n - 1e-4f);
                int i = (int) q;
                float f = q - i, in = line[i][0] + (line[i + 1][0] - line[i][0]) * f, rr = r * (line[i][1] + (line[i + 1][1] - line[i][1]) * f);
                float a = (float) (u * 2 * Math.PI);
                p[0] = side * (out - in);
                p[1] = r + rr * (float) Math.cos(a);
                p[2] = at + rr * (float) Math.sin(a);
            }
        }, 0f, 1f, fine ? 24 : 10, 0f, 1f, fine ? n * 2 : n, WHEEL, side * (out - 0.12f), r, at);
    }
}
