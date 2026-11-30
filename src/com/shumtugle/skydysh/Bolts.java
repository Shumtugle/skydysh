package com.shumtugle.skydysh;

/**
 * The charge's box in a pickup's bed, locked by four bolts: its lid seen from above, six squares by
 * six. Each bolt lies in its own groove across the lid, one from each side, its outer end through
 * an eye on the box's rim, two squares deep. Drawn by a finger along its groove, a bolt slides a
 * square at a time till something stops it: another bolt, a rivet, the turntable. The box opens
 * once all four are out of their eyes, wholly on the lid.
 *
 * The turntable: a brass disc in one square with a groove cut through it, up and down or across.
 * A bolt passes over it only along its groove; a touch turns it a quarter, but not while a bolt
 * lies in it. The layout was searched out by a program: seven moves at the fewest, the turntable
 * turned twice, one bolt across it all the way and one back the way it came.
 */
final class Bolts {
    static final int N = 6, DEEP = 2;
    // each bolt: its side (left, right, top, bottom), its groove (the row or column), its length
    static final int LEFT = 0, RIGHT = 1, TOP = 2, BOTTOM = 3;
    static final int[] SIDE = {LEFT, RIGHT, TOP, BOTTOM}, LINE = {1, 4, 2, 0}, LEN = {3, 5, 4, 5};
    // the turntable's square and the rivet's (column, row); the turntable's groove up and down at first
    static final int TURN_C = 2, TURN_R = 1, RIVET_C = 0, RIVET_R = 0;
    /** After the last bolt is out, the lid opens so long after. */
    static final float OPEN_AFTER = 1.4f, TURN_TIME = 0.22f, SLIDE = 14f;

    /** Each bolt: how far in from its eye (from -DEEP, through its eye, to 0, out of it, and on). */
    final int[] at = new int[4];
    private final float[] shown = new float[4];
    /** The turntable's groove across (left to right), else up and down; drawn turning so far to it. */
    boolean across;
    private float turnT = 1f, t, doneAt = -1f;
    /** Left unopened, by the way back. */
    boolean left;

    Bolts() {
        for (int k = 0; k < 4; k++) {
            at[k] = -DEEP;
            shown[k] = -DEEP;
        }
    }

    void update(float dt) {
        t += dt;
        for (int k = 0; k < 4; k++) {
            float d = at[k] - shown[k], step = SLIDE * dt;
            shown[k] = Math.abs(d) <= step ? at[k] : shown[k] + Math.signum(d) * step;
        }
        turnT = Math.min(1f, turnT + dt / TURN_TIME);
    }

    /** Whether all four bolts are out of their eyes. */
    boolean free() {
        for (int k = 0; k < 4; k++) if (at[k] < 0) return false;
        return true;
    }

    /** Whether the lid has opened (a while after the last bolt came out). */
    boolean open() {
        return doneAt >= 0f && t - doneAt > OPEN_AFTER;
    }

    // ---- what is where ----

    /** The square bolt k covers d squares in from its side: column, row (into cr). */
    private static void square(int k, int d, int[] cr) {
        int line = LINE[k];
        switch (SIDE[k]) {
            case LEFT: cr[0] = d; cr[1] = line; break;
            case RIGHT: cr[0] = N - 1 - d; cr[1] = line; break;
            case TOP: cr[0] = line; cr[1] = d; break;
            default: cr[0] = line; cr[1] = N - 1 - d; break;
        }
    }

    private final int[] sq = new int[2];

    /** Whether bolt k, so far in, covers square (c, r) of the lid. */
    private boolean covers(int k, int in, int c, int r) {
        for (int d = Math.max(0, in); d < in + LEN[k]; d++) {
            square(k, d, sq);
            if (sq[0] == c && sq[1] == r) return true;
        }
        return false;
    }

    private static boolean acrossLid(int k) {
        return SIDE[k] == LEFT || SIDE[k] == RIGHT;
    }

    /** Whether bolt k may lie so far in: within its groove, clear of the rivet, the others, the turntable but along its groove. */
    private boolean fits(int k, int in) {
        if (in < -DEEP || in > N - LEN[k]) return false;
        for (int d = Math.max(0, in); d < in + LEN[k]; d++) {
            square(k, d, sq);
            int c = sq[0], r = sq[1];
            if (c == RIVET_C && r == RIVET_R) return false;
            if (c == TURN_C && r == TURN_R && acrossLid(k) != across) return false;
            for (int o = 0; o < 4; o++) if (o != k && covers(o, at[o], c, r)) return false;
        }
        return true;
    }

    /** Whether a bolt lies in the turntable's groove (it cannot turn). */
    private boolean turnHeld() {
        for (int k = 0; k < 4; k++) if (covers(k, at[k], TURN_C, TURN_R)) return true;
        return false;
    }

    // ---- the touch ----
    private int gx, gy, cell, backX, backY, held = -1, heldFrom;
    private float heldX, heldY;

    /** A finger down, moved or lifted at (x, y) over the frame: World.DOWN, MOVE or UP. */
    void touch(int type, float x, float y, World.Host host) {
        if (doneAt >= 0f || cell == 0) return;
        if (type == World.DOWN && Math.abs(x - backX) < 18 && Math.abs(y - backY) < 18) {
            left = true;
            return;
        }
        if (type == World.UP) {
            held = -1;
            return;
        }
        if (type == World.DOWN) {
            // on the turntable, no bolt in it: a quarter turn (one in it is the bolt's touch)
            float tx = gx + (TURN_C + 0.5f) * cell, ty = gy + (TURN_R + 0.5f) * cell;
            if (Math.abs(x - tx) < cell * 0.5f && Math.abs(y - ty) < cell * 0.5f && !turnHeld()) {
                across = !across;
                turnT = 0f;
                host.sound(Synth.LATCH, 0.4f, 1.3f);
                host.buzz(15);
                return;
            }
            held = held(x, y);
            if (held >= 0) {
                heldFrom = at[held];
                heldX = x;
                heldY = y;
                host.sound(Synth.TOCK, 0.25f, 1.4f);
            }
            return;
        }
        if (held < 0) return;
        // along the groove, inward: so many squares, as far as it goes
        int k = held;
        float d = SIDE[k] == LEFT ? x - heldX : SIDE[k] == RIGHT ? heldX - x : SIDE[k] == TOP ? y - heldY : heldY - y;
        int want = heldFrom + Math.round(d / cell);
        int was = at[k];
        while (at[k] != want) {
            int next = at[k] + (want > at[k] ? 1 : -1);
            if (!fits(k, next)) break;
            at[k] = next;
        }
        if (at[k] != was) {
            host.sound(Synth.TOCK, 0.3f, at[k] >= 0 ? 1.9f : 1.6f);
            if (was < 0 && at[k] >= 0) host.sound(Synth.LATCH, 0.3f, 1.8f);
            if (free() && doneAt < 0f) {
                doneAt = t;
                held = -1;
                host.sound(Synth.CHIME, 0.45f, 1.2f);
                host.sound(Synth.LATCH, 0.5f, 0.9f);
                host.buzz(80);
            }
        }
    }

    /** Which bolt is drawn under (x, y), in its groove or its eye; -1 if none. */
    private int held(float x, float y) {
        for (int k = 0; k < 4; k++) {
            for (int d = at[k]; d < at[k] + LEN[k]; d++) {
                float cx = gx + (col(k, d) + 0.5f) * cell, cy = gy + (row(k, d) + 0.5f) * cell;
                if (Math.abs(x - cx) < cell * 0.55f && Math.abs(y - cy) < cell * 0.55f) return k;
            }
        }
        return -1;
    }

    /** The column and row (unbounded: in the eye beyond the lid's edge) bolt k covers d squares in. */
    private static float col(int k, float d) {
        return SIDE[k] == LEFT ? d : SIDE[k] == RIGHT ? N - 1 - d : LINE[k];
    }

    private static float row(int k, float d) {
        return SIDE[k] == TOP ? d : SIDE[k] == BOTTOM ? N - 1 - d : LINE[k];
    }

    // ---- for the desktop stand: the bolts drawn by finger, the turntable touched ----
    // the way at the fewest: each step a bolt (0 to 3) to so far in, or the turntable (-1)
    static final int[] WAY_BOLT = {2, -1, 0, 3, -1, 2, 1}, WAY_TO = {2, 0, 3, 0, 0, 0, 0};

    /** The screen point of bolt k's middle square now (into xy); for the stand. */
    void boltAt(int k, float[] xy) {
        float d = at[k] + (LEN[k] - 1) * 0.5f;
        xy[0] = gx + (col(k, d) + 0.5f) * cell;
        xy[1] = gy + (row(k, d) + 0.5f) * cell;
    }

    /** The screen offset of one square inward along bolt k's groove; for the stand. */
    float[] inward(int k) {
        return new float[] {SIDE[k] == LEFT ? cell : SIDE[k] == RIGHT ? -cell : 0, SIDE[k] == TOP ? cell : SIDE[k] == BOTTOM ? -cell : 0};
    }

    /** The turntable's middle on the screen; for the stand. */
    void turnAt(float[] xy) {
        xy[0] = gx + (TURN_C + 0.5f) * cell;
        xy[1] = gy + (TURN_R + 0.5f) * cell;
    }

    // ---- the lid over the frame ----
    static final int BACK = Panel.BACK, INK = Panel.INK, LID = 0xFF4E5A3A, LID_LIGHT = 0xFF66744C, LID_DARK = 0xFF333C27,
            GROOVE = 0xFF1E2418, RIM = 0xFF2A2F22, RIM_LIGHT = 0xFF434A36, STEEL = 0xFFB9C0C6, STEEL_LIGHT = 0xFFE4E8EA,
            STEEL_DARK = 0xFF6E767C, BRASS = 0xFFD9C79C, BRASS_DARK = 0xFF8E7A50, KNOB = 0xFFC9A55A, KNOB_LIGHT = 0xFFF2DDA0,
            CREAM = 0xFFF0E6CC, OPEN = 0xFF46D27E, BRONZE = 0xFF5A4A36, EYE = 0xFF8A949B, EYE_DARK = 0xFF3C4349;

    /** The lid over the whole frame: the box's rim, the eyes, the grooves, the rivet, the turntable, the bolts. */
    void draw(Px f, String label, String opened, String hint) {
        int w = f.w, h = f.h;
        f.rect(0, 0, w, h, BACK);
        int margin = 8;
        // room for the eyes beyond the lid on either side: the lid six squares, two more each way
        cell = (w - 2 * margin) / (N + 2 * DEEP);
        int side = cell * N;
        gx = (w - side) / 2;
        gy = Math.max(150, (h - side) / 2);
        boolean done = doneAt >= 0f;
        // the box's rim round the lid, the eyes on it where the bolts go through
        int ox = gx - cell * DEEP + 2, oy = gy - cell * DEEP + 2, ex = gx + side + cell * DEEP - 2, ey = gy + side + cell * DEEP - 2;
        f.rect(ox, oy, ex, ey, RIM);
        f.rect(ox + 2, oy + 2, ex - 2, oy + 3, RIM_LIGHT);
        // the lid: its face, a lighter edge top and left, a darker foot; opened, it lifts a little (drawn lighter)
        float lift = done ? Math.min(1f, (t - doneAt) / OPEN_AFTER) : 0f;
        int lx0 = gx - 6, ly0 = gy - 6, lx1 = gx + side + 6, ly1 = gy + side + 6;
        f.rect(lx0 - 2, ly0 - 2, lx1 + 2, ly1 + 2, 0xFF15190F);
        f.rect(lx0, ly0, lx1, ly1, Px.mix(LID, LID_LIGHT, lift * 0.6f));
        f.rect(lx0, ly0, lx1, ly0 + 2, LID_LIGHT);
        f.rect(lx0, ly0, lx0 + 2, ly1, LID_LIGHT);
        f.rect(lx0, ly1 - 2, lx1, ly1, LID_DARK);
        // the grooves: each bolt's, the length of the lid and out to its eye
        int gw = Math.max(5, cell * 2 / 5);
        for (int k = 0; k < 4; k++) {
            float c0 = col(k, -DEEP), r0 = row(k, -DEEP), c1 = col(k, N - 1), r1 = row(k, N - 1);
            int x0 = (int) (gx + (Math.min(c0, c1) + 0.5f) * cell) - gw / 2, x1 = (int) (gx + (Math.max(c0, c1) + 0.5f) * cell) + gw / 2;
            int y0 = (int) (gy + (Math.min(r0, r1) + 0.5f) * cell) - gw / 2, y1 = (int) (gy + (Math.max(r0, r1) + 0.5f) * cell) + gw / 2;
            f.rect(x0, y0, x1, y1, GROOVE);
        }
        // the rivet: a domed head
        int rx = gx + RIVET_C * cell + cell / 2, ry = gy + RIVET_R * cell + cell / 2;
        f.disc(rx, ry, cell * 0.34f, 0xFF15190F);
        f.disc(rx, ry, cell * 0.3f, STEEL_DARK);
        f.disc(rx - cell * 0.06f, ry - cell * 0.07f, cell * 0.2f, STEEL);
        f.disc(rx - cell * 0.1f, ry - cell * 0.11f, cell * 0.07f, STEEL_LIGHT);
        // the turntable: a brass disc, its groove through it, turning
        float tx = gx + (TURN_C + 0.5f) * cell + 0f, ty = gy + (TURN_R + 0.5f) * cell;
        f.disc(tx, ty, cell * 0.52f, 0xFF15190F);
        f.disc(tx, ty, cell * 0.48f, BRASS_DARK);
        f.disc(tx, ty, cell * 0.44f, BRASS);
        float ease = turnT * turnT * (3f - 2f * turnT);
        double a = (across ? 0.0 : Math.PI / 2) + (1f - ease) * Math.PI / 2 * (across ? 1 : -1);
        float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
        for (float s = -0.48f; s <= 0.48f; s += 0.04f) f.disc(tx + ca * s * cell, ty + sa * s * cell, gw * 0.5f, GROOVE);
        // the bolts: a steel bar, a light edge along it, a dark foot, a brass knob on its middle
        for (int k = 0; k < 4; k++) {
            float d0 = shown[k], d1 = shown[k] + LEN[k] - 1;
            float c0 = col(k, d0), c1 = col(k, d1), r0 = row(k, d0), r1 = row(k, d1);
            int bh = Math.max(8, cell * 3 / 5);
            int x0 = (int) (gx + (Math.min(c0, c1) + 0.5f) * cell) - (acrossLid(k) ? cell / 2 - 2 : bh / 2);
            int x1 = (int) (gx + (Math.max(c0, c1) + 0.5f) * cell) + (acrossLid(k) ? cell / 2 - 2 : bh / 2);
            int y0 = (int) (gy + (Math.min(r0, r1) + 0.5f) * cell) - (acrossLid(k) ? bh / 2 : cell / 2 - 2);
            int y1 = (int) (gy + (Math.max(r0, r1) + 0.5f) * cell) + (acrossLid(k) ? bh / 2 : cell / 2 - 2);
            boolean out = at[k] >= 0;
            f.rect(x0 - 1, y0 - 1, x1 + 1, y1 + 1, 0xFF15190F);
            f.rect(x0, y0, x1, y1, k == held ? STEEL_LIGHT : STEEL);
            if (acrossLid(k)) {
                f.rect(x0, y0, x1, y0 + 2, STEEL_LIGHT);
                f.rect(x0, y1 - 2, x1, y1, STEEL_DARK);
            } else {
                f.rect(x0, y0, x0 + 2, y1, STEEL_LIGHT);
                f.rect(x1 - 2, y0, x1, y1, STEEL_DARK);
            }
            float mx = (x0 + x1) * 0.5f, my = (y0 + y1) * 0.5f;
            f.disc(mx, my, cell * 0.24f, BRASS_DARK);
            f.disc(mx, my, cell * 0.2f, out ? OPEN : KNOB);
            f.disc(mx - cell * 0.05f, my - cell * 0.06f, cell * 0.07f, out ? 0xFFB8F0CC : KNOB_LIGHT);
        }
        // the eyes: a steel staple over each groove on the rim, a square or so out from the lid
        for (int k = 0; k < 4; k++) {
            float c = col(k, -1.1f), r = row(k, -1.1f);
            int cx = (int) (gx + (c + 0.5f) * cell), cy = (int) (gy + (r + 0.5f) * cell);
            int along = cell / 5, wide = Math.max(10, cell * 9 / 20);
            int hx = acrossLid(k) ? along : wide, hy = acrossLid(k) ? wide : along;
            f.rect(cx - hx - 1, cy - hy - 1, cx + hx + 1, cy + hy + 1, EYE_DARK);
            f.rect(cx - hx, cy - hy, cx + hx, cy + hy, EYE);
            if (acrossLid(k)) f.rect(cx - hx, cy - hy, cx + hx, cy - hy + 2, STEEL_LIGHT);
            else f.rect(cx - hx, cy - hy, cx - hx + 2, cy + hy, STEEL_LIGHT);
        }
        // the plate over it: the box's name; opened, what it says now
        String plate = done ? opened : label;
        int pw = Math.max(110, PixelFont.width(plate, 2) + 30), py0 = oy - 44, py1 = oy - 26;
        f.rect(w / 2 - pw / 2 - 1, py0 - 1, w / 2 + pw / 2 + 1, py1 + 1, BRASS_DARK);
        f.rect(w / 2 - pw / 2, py0, w / 2 + pw / 2, py1, done ? OPEN : BRASS);
        f.disc(w / 2 - pw / 2 + 6, (py0 + py1) / 2, 1.8f, BRASS_DARK);
        f.disc(w / 2 + pw / 2 - 6, (py0 + py1) / 2, 1.8f, BRASS_DARK);
        PixelFont.draw(f, plate, w / 2 - PixelFont.width(plate, 2) / 2, py0 + 2, 2, INK);
        // what is to be done, under the box
        if (hint != null && !done) PixelFont.draw(f, hint, w / 2 - PixelFont.width(hint, 1) / 2, ey + 12, 1, CREAM);
        // the way back, high on the left: a dark button in a bronze ring, a cream arrow
        backX = margin + 12;
        backY = Math.max(12, py0 - 30);
        f.disc(backX, backY, 12f, BRONZE);
        f.disc(backX, backY, 10f, 0xFF1E2024);
        f.rect(backX - 5, backY - 1, backX + 6, backY + 1, CREAM);
        for (int q = 0; q < 4; q++) {
            f.rect(backX - 5 + q, backY - 1 - q, backX - 3 + q, backY - q, CREAM);
            f.rect(backX - 5 + q, backY + q, backX - 3 + q, backY + 1 + q, CREAM);
        }
    }
}
