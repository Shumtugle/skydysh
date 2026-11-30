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
    /** The ring picked (touched while it could not go): the arrows turn it; -1: none. */
    int picked = -1;
    // what moves: each ring on its way off (0 to 1), shuddering (seconds left), turning (seconds
    // left); the knot lifting off the board once the rings are off (0 to 1)
    final float[] leaving = new float[N], shudder = new float[N], turning = new float[N];
    float knot;
    /** Whether anything has been touched yet (the words on how to play shown till then). */
    boolean touched;

    static final float LEAVE = 0.45f, SHUDDER = 0.32f, TURN = 0.2f, KNOT_LIFT = 1.4f;

    Rings() {
        reset();
    }

    /** The board as it was laid. */
    void reset() {
        System.arraycopy(START, 0, way, 0, N);
        java.util.Arrays.fill(off, false);
        java.util.Arrays.fill(leaving, 0f);
        java.util.Arrays.fill(shudder, 0f);
        java.util.Arrays.fill(turning, 0f);
        clicks = CLICKS;
        picked = -1;
        knot = 0f;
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

    /** Whether the knot has lifted off the board and gone. */
    boolean done() {
        return knot >= 1f;
    }

    // what a touch did: nothing, a ring went, a ring shuddered (and is picked now), a ring turned, a
    // turn refused (in a sleeve, or no clicks left), the board laid again
    static final int NONE = 0, WENT = 1, STUCK = 2, TURNED = 3, NO_TURN = 4, AGAIN = 5;

    /** Ring k touched: off it goes if it can; else it shudders, and is picked for the arrows. */
    int tap(int k) {
        if (k < 0 || k == KNOT || off[k] || cleared()) return NONE;
        touched = true;
        if (free(k)) {
            off[k] = true;
            leaving[k] = 0.0001f;
            if (picked == k) picked = -1;
            return WENT;
        }
        shudder[k] = SHUDDER;
        picked = k;
        return STUCK;
    }

    /** The picked ring turned a sixth of the way round, one way (+1: counterclockwise as the board is seen) or the other. */
    int turn(int dir) {
        int k = picked;
        if (k < 0 || off[k]) return NONE;
        if (SLEEVED[k] || clicks <= 0) {
            shudder[k] = SHUDDER;
            return NO_TURN;
        }
        clicks--;
        way[k] = (way[k] + dir + 6) % 6;
        turnDir[k] = dir;
        turning[k] = TURN;
        return TURNED;
    }

    private final int[] turnDir = new int[N];

    /** Gone past: every ring off at once, the knot let go. */
    void skip() {
        for (int k = 0; k < N; k++)
            if (k != KNOT && !off[k]) {
                off[k] = true;
                leaving[k] = 0.0001f;
            }
        picked = -1;
    }

    /** The board laid again as it was. */
    int again() {
        if (cleared()) return NONE;
        reset();
        return AGAIN;
    }

    /** Whether no ring can go and no click is left: only laying it again helps. */
    boolean stuck() {
        if (cleared() || clicks > 0) return false;
        for (int k = 0; k < N; k++) if (free(k)) return false;
        return true;
    }

    /** What moves, a frame on. */
    void update(float dt) {
        for (int k = 0; k < N; k++) {
            if (leaving[k] > 0f && leaving[k] < 1f) leaving[k] = Math.min(1f, leaving[k] + dt / LEAVE);
            if (shudder[k] > 0f) shudder[k] = Math.max(0f, shudder[k] - dt);
            if (turning[k] > 0f) turning[k] = Math.max(0f, turning[k] - dt);
        }
        boolean still = true;
        for (int k = 0; k < N; k++) if (leaving[k] > 0f && leaving[k] < 1f) still = false;
        if (cleared() && still) knot = Math.min(1f, knot + dt / KNOT_LIFT);
    }

    /** How far round ring k's gap is drawn now: where it is, or on its way there. */
    float angle(int k) {
        float to = (float) (Math.PI / 3 * way[k]);
        if (turning[k] <= 0f) return to;
        float t = 1f - turning[k] / TURN, from = to - turnDir[k] * (float) (Math.PI / 3);
        float a = from + (to - from) * t, round = (float) (2 * Math.PI);
        return ((a % round) + round) % round;
    }

    // the board as last drawn: its middle, its across, its step; for where a ring is on the screen
    float bx, by, bz, bax, baz, bstep;

    /** Where ring k's middle is in the town, as the board was last drawn, into out (x, y, z). */
    void centre(int k, float[] out) {
        out[0] = bx + bax * x(k) * bstep;
        out[1] = by + y(k) * bstep;
        out[2] = bz + baz * x(k) * bstep;
    }

    // ---- drawn ----

    // the rings' look: silver, a gap of an eighth; the sleeves brass; the knot gold
    static final int SILVER = 0xE2E6EE, SLEEVE = 0xB08A4A, KNOTTED = 0xD9A93A;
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
        if (now != null) {
            now.bx = x;
            now.by = y;
            now.bz = z;
            now.bax = ax;
            now.baz = az;
            now.bstep = step;
        }
        float rr = step * 0.42f, thick = step * 0.055f;
        for (int k = 0; k < N; k++) {
            float px = x + ax * x(k) * step, py = y + y(k) * step, pz = z + az * x(k) * step;
            if (k == KNOT) {
                // the knot: three small rings round its middle, overlapping; once free, lifting off toward the eye
                float lift = now != null ? now.knot : 0f;
                if (lift >= 1f) continue;
                float out = lift * lift * step * 4f, up = lift * step * 1.5f;
                for (int q = 0; q < 3; q++) {
                    double a = Math.PI / 2 + q * 2 * Math.PI / 3 + lift * 3.0;
                    float ox = (float) Math.cos(a) * rr * 0.32f, oy = (float) Math.sin(a) * rr * 0.32f;
                    ring(d, px + ax * ox, py + oy + up, pz + az * ox, ax, az, rr * 0.5f, thick * 1.1f, -1f, KNOTTED, DrawList.GOLD, q * 0.004f + out);
                }
                continue;
            }
            float gap = (float) (Math.PI / 3 * START[k]), out = 0f;
            if (now != null) {
                if (now.off[k] && now.leaving[k] >= 1f) continue;
                gap = now.angle(k);
                // on its way off: out along its way, a little toward the eye
                if (now.leaving[k] > 0f) {
                    float t = now.leaving[k], go = t * t * step * 4.5f;
                    float wx = (float) Math.cos(Math.PI / 3 * now.way[k]), wy = (float) Math.sin(Math.PI / 3 * now.way[k]);
                    px += ax * wx * go;
                    py += wy * go;
                    pz += az * wx * go;
                    out = t * step * 0.6f;
                }
                // shuddering: a quick shake along its way
                if (now.shudder[k] > 0f) {
                    float sh = (float) Math.sin(now.shudder[k] * 60f) * step * 0.05f * now.shudder[k] / SHUDDER;
                    float wx = (float) Math.cos(Math.PI / 3 * now.way[k]), wy = (float) Math.sin(Math.PI / 3 * now.way[k]);
                    px += ax * wx * sh;
                    py += wy * sh;
                    pz += az * wx * sh;
                }
            }
            ring(d, px, py, pz, ax, az, rr, thick, gap, SILVER, DrawList.POLISHED, out);
            if (SLEEVED[k]) {
                // the sleeve: a short brass cylinder over the ring, across from its gap
                double a = gap + Math.PI;
                float c = (float) Math.cos(a), s = (float) Math.sin(a);
                segment(d, px + ax * c * rr, py + s * rr, pz + az * c * rr, ax, az, c, s, thick * 3.2f, thick * 2.3f, thick * 2.3f, SLEEVE, DrawList.GOLD, out);
            }
        }
    }

    /** One ring: its middle, the board's across, its radius and thickness; open at the angle given (negative: whole). */
    private static void ring(DrawList d, float x, float y, float z, float ax, float az, float rr, float thick, float gap, int color, int mat, float out) {
        double seg = 2 * Math.PI / SEGMENTS;
        boolean open = gap >= 0f;
        float half = rr * (float) Math.sin(seg / 2) * 1.08f;
        for (int q = 0; q < SEGMENTS; q++) {
            double a = (q + 0.5) * seg;
            if (open) {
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
