package com.shumtugle.skydysh;

/**
 * The rings inside the broken arcade machine: nine open rings on a board, laid in a triangle on a
 * lattice of six ways, a knot in the triangle's middle where the tenth would be. The knot is what
 * has jammed the machine; it comes free once every ring is off the board.
 *
 * Each ring is open on one side, the way it can slide. Touched, a ring slides off the board that
 * way, if the line from it to the board's edge that way is clear: no ring left on it and not the
 * knot; else it only shudders. A ring can be turned a sixth of the way round, at a click of the
 * screwdriver, and there are only so many clicks; the rings in a sleeve do not turn at all. Out
 * of clicks with rings still on: the board as it was, to try again.
 *
 * The lattice: rows from the top, the first of one place, the last of four; a place (row, col).
 * The six ways, a sixth of the way round each, counterclockwise from the right as the board is
 * seen: right, up right, up left, left, down left, down right.
 */
final class Rings {
    static final int N = 10, ROWS = 4;
    /** The places: row and column of each, in reading order. */
    static final int[] ROW = new int[N], COL = new int[N];
    /** The knot's place, in the triangle's middle. */
    static final int KNOT;
    // the six ways in rows and columns
    static final int[] DR = {0, -1, -1, 0, 1, 1}, DC = {1, 0, -1, -1, 0, 1};

    static {
        int k = 0;
        for (int r = 0; r < ROWS; r++)
            for (int c = 0; c <= r; c++) {
                ROW[k] = r;
                COL[k] = c;
                k++;
            }
        KNOT = at(2, 1);
    }

    /** The place at (row, col), or -1 off the board. */
    static int at(int r, int c) {
        if (r < 0 || r >= ROWS || c < 0 || c > r) return -1;
        return r * (r + 1) / 2 + c;
    }

    /** A place's position on the board, in steps of the lattice: across (right), up. */
    static float x(int k) {
        return COL[k] - ROW[k] * 0.5f - (ROWS - 1) * 0.0f;
    }

    static float y(int k) {
        return -(ROW[k] - (ROWS - 1) * 2f / 3f) * 0.8660254f;
    }

    // the board as it is laid: each ring's way out, the ones in a sleeve, how many clicks
    static final int[] START = {4, 5, 4, 5, 0, 2, 2, 2, 3, 3};
    static final boolean[] SLEEVED = {false, false, false, false, false, false, false, true, true, true};
    static final int CLICKS = 3;

    final int[] way = new int[N];
    final boolean[] off = new boolean[N];
    int clicks;

    Rings() {
        reset();
    }

    /** The board as it was laid. */
    void reset() {
        System.arraycopy(START, 0, way, 0, N);
        java.util.Arrays.fill(off, false);
        clicks = CLICKS;
    }

    /** Whether ring k can slide off now: the line its way to the edge clear. */
    boolean free(int k) {
        if (k == KNOT || off[k]) return false;
        int r = ROW[k], c = COL[k];
        while (true) {
            r += DR[way[k]];
            c += DC[way[k]];
            int q = at(r, c);
            if (q < 0) return true;
            if (q == KNOT || !off[q]) return false;
        }
    }

    /** Whether every ring is off: the knot free. */
    boolean cleared() {
        for (int k = 0; k < N; k++) if (k != KNOT && !off[k]) return false;
        return true;
    }

    // ---- drawn ----

    // the rings' look: silver, a gap of an eighth; the sleeves grey; the knot gold
    static final int SILVER = 0xC8CCD4, SLEEVE = 0x7C7F88, KNOTTED = 0xD9A93A;
    static final int SEGMENTS = 16;
    private static final float[] frame = new float[9];

    /**
     * The board's rings drawn upright, facing whoever looks at it: its middle at (x, y, z), its
     * across (ax, az) level, the lattice so many metres a step; the rings as they lie now (or as
     * laid, if none).
     */
    static void drawOn(DrawList d, float x, float y, float z, float ax, float az, float step, Rings now, float time) {
        float al = (float) Math.sqrt(ax * ax + az * az);
        ax /= al;
        az /= al;
        float rr = step * 0.42f, thick = step * 0.055f;
        for (int k = 0; k < N; k++) {
            float px = x + ax * x(k) * step, py = y + y(k) * step, pz = z + az * x(k) * step;
            if (k == KNOT) {
                // the knot: three small rings round its middle, overlapping
                for (int q = 0; q < 3; q++) {
                    double a = Math.PI / 2 + q * 2 * Math.PI / 3;
                    float ox = (float) Math.cos(a) * rr * 0.32f, oy = (float) Math.sin(a) * rr * 0.32f;
                    ring(d, px + ax * ox, py + oy, pz + az * ox, ax, az, rr * 0.5f, thick * 1.1f, -1, KNOTTED, DrawList.GOLD, q * 0.004f);
                }
                continue;
            }
            if (now != null && now.off[k]) continue;
            int way = now != null ? now.way[k] : START[k];
            ring(d, px, py, pz, ax, az, rr, thick, way, SILVER, DrawList.POLISHED, 0f);
            if (SLEEVED[k]) {
                // the sleeve: a short grey cylinder over the ring, across from its gap
                double a = Math.PI / 3 * ((way + 3) % 6);
                float c = (float) Math.cos(a), s = (float) Math.sin(a);
                segment(d, px + ax * c * rr, py + s * rr, pz + az * c * rr, ax, az, c, s, thick * 2.2f, thick * 1.9f, thick * 1.9f, SLEEVE, DrawList.POLISHED, 0f);
            }
        }
    }

    /** One ring: its middle, the board's across, its radius and thickness; open the way given (-1: whole). */
    private static void ring(DrawList d, float x, float y, float z, float ax, float az, float rr, float thick, int way, int color, int mat, float out) {
        double gap = Math.PI / 3 * way, seg = 2 * Math.PI / SEGMENTS;
        float half = rr * (float) Math.sin(seg / 2) * 1.08f;
        for (int q = 0; q < SEGMENTS; q++) {
            double a = (q + 0.5) * seg;
            if (way >= 0) {
                double dd = Math.abs(Math.IEEEremainder(a - gap, 2 * Math.PI));
                if (dd < seg * 0.75) continue;
            }
            float c = (float) Math.cos(a), s = (float) Math.sin(a);
            segment(d, x + ax * c * rr, y + s * rr, z + az * c * rr, ax, az, c, s, half, thick, thick, color, mat, out);
        }
    }

    /**
     * A piece of a ring at (x, y, z), at the angle (c, s) round it on the board: along the ring
     * (tangent) so long, out from its middle so thick, off the board so deep; a little nearer the eye by out.
     */
    private static void segment(DrawList d, float x, float y, float z, float ax, float az, float c, float s,
                                float along, float radial, float deep, int color, int mat, float out) {
        // the board's normal toward whoever looks at it: across cross up, turned
        float nx = az, nz = -ax;
        // x: along the ring; y: out from its middle; z = x cross y
        float tx = -s * ax, ty = c, tz = -s * az;
        float rx = c * ax, ry = s, rz = c * az;
        float zx = ty * rz - tz * ry, zy = tz * rx - tx * rz, zz = tx * ry - ty * rx;
        float[] f = frame;
        f[0] = tx; f[1] = rx; f[2] = zx;
        f[3] = ty; f[4] = ry; f[5] = zy;
        f[6] = tz; f[7] = rz; f[8] = zz;
        d.box(x + nx * out, y, z + nz * out, along, radial, deep, f, color, mat);
    }
}
