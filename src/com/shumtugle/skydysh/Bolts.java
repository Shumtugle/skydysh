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
 * lies in it.
 *
 * The call out's box is always the same one (seven moves at the fewest, the turntable turned
 * twice). Played on its own from home's list, each box is new: grooves, lengths, rivets and the
 * turntable laid at random, kept only if the box can be opened and the fewest moves (a bolt drawn
 * as far as it goes in one go, or a turn) fall in the step's range; the solver that tells it also
 * gives the way, for the stand.
 */
final class Bolts {
    static final int N = 6, DEEP = 2;
    // each bolt: its side (left, right, top, bottom), its groove (the row or column), its length
    static final int LEFT = 0, RIGHT = 1, TOP = 2, BOTTOM = 3;
    static final int[] SIDE = {LEFT, RIGHT, TOP, BOTTOM};
    /** The steps of boxes on their own: the fewest moves each asks, at least and at most; how many turns at least. */
    static final int[] STEP_LEAST = {4, 6, 7}, STEP_MOST = {5, 6, 9}, STEP_TURNS = {1, 1, 2};
    static final int RIVETS = 3;
    /** Each bolt's groove (its row or column) and length; the turntable's square; the rivets' squares. */
    final int[] line = new int[4], len = new int[4];
    int turnC, turnR, rivN;
    final int[] rivC = new int[RIVETS], rivR = new int[RIVETS];
    /** The fewest moves that open it, and the turns among them. */
    int fewest, turns;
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
    /** The moves made so far: bolts drawn (each finger's draw that moved one) and turns. */
    int moves;

    /** The call out's box: always this one. */
    Bolts() {
        lay(new int[] {1, 4, 2, 0}, new int[] {3, 5, 4, 5}, 2, 1, false, new int[] {0}, new int[] {0});
        solve();
    }

    /**
     * A new box for step (0 the easiest) out of seed: laid at random till one opens in the step's
     * range of moves with its turns; failing that in so many tries, the hardest of those found.
     */
    Bolts(long seed, int step) {
        this(seed, step, MAKING);
    }

    /** How long a new box may be sought, milliseconds: past it, the hardest found so far is taken. */
    static final long MAKING = 1500;
    /** For the stand: how many boxes were laid and how many of them solved, making the last one. */
    static int laidLast, solvedLast;

    /**
     * A new box for step (0 the easiest) out of seed: laid at random, or, half the time once a
     * hard one is in hand, the hardest so far with one thing of it changed; kept once one opens in
     * the step's range of moves with its turns. Past so many milliseconds, the hardest found.
     */
    Bolts(long seed, int step, long millis) {
        int s = Math.max(0, Math.min(STEP_LEAST.length - 1, step));
        java.util.Random rnd = new java.util.Random(seed);
        long until = System.nanoTime() + millis * 1000000L;
        int[] cur = new int[12 + 2 * RIVETS], best = new int[12 + 2 * RIVETS];
        int bestScore = -1;
        laidLast = 0;
        solvedLast = 0;
        for (int tries = 0; tries < 400000; tries++) {
            if ((tries & 63) == 63 && System.nanoTime() > until && bestScore >= 0) break;
            if (bestScore >= 40 && rnd.nextBoolean()) {
                System.arraycopy(best, 0, cur, 0, cur.length);
                change(cur, rnd);
            } else fresh(cur, rnd);
            laidOut(cur);
            laidLast++;
            if (rivetOnTurn() || !fitsAll(at, across) || !solve()) continue;
            solvedLast++;
            boolean in = fewest >= STEP_LEAST[s] && fewest <= STEP_MOST[s] && turns >= STEP_TURNS[s];
            int score = in ? 1000 : Math.min(fewest, STEP_MOST[s]) * 10 + Math.min(turns, STEP_TURNS[s]) - (fewest > STEP_MOST[s] ? 5 : 0);
            if (score > bestScore) {
                bestScore = score;
                System.arraycopy(cur, 0, best, 0, cur.length);
            }
            if (in) break;
        }
        laidOut(best);
        solve();
    }

    // a box as numbers: the grooves (4), the lengths (4), the turntable (2), across (1), the rivets' count (1), their squares
    private static void fresh(int[] b, java.util.Random rnd) {
        for (int k = 0; k < 4; k++) {
            b[k] = rnd.nextInt(N);
            b[4 + k] = 3 + rnd.nextInt(3);
        }
        b[8] = 1 + rnd.nextInt(N - 2);
        b[9] = 1 + rnd.nextInt(N - 2);
        b[10] = rnd.nextInt(2);
        b[11] = rnd.nextInt(RIVETS + 1);
        for (int q = 0; q < RIVETS; q++) {
            b[12 + q] = rnd.nextInt(N);
            b[12 + RIVETS + q] = rnd.nextInt(N);
        }
    }

    /** One thing of a box changed: a groove, a length, the turntable, its first way, a rivet. */
    private static void change(int[] b, java.util.Random rnd) {
        int k = rnd.nextInt(4);
        switch (rnd.nextInt(6)) {
            case 0: b[k] = rnd.nextInt(N); break;
            case 1: b[4 + k] = 3 + rnd.nextInt(3); break;
            case 2: b[8] = 1 + rnd.nextInt(N - 2); b[9] = 1 + rnd.nextInt(N - 2); break;
            case 3: b[10] = 1 - b[10]; break;
            case 4: b[11] = rnd.nextInt(RIVETS + 1); break;
            default: {
                int q = rnd.nextInt(RIVETS);
                b[12 + q] = rnd.nextInt(N);
                b[12 + RIVETS + q] = rnd.nextInt(N);
            }
        }
    }

    /** Whether a rivet was laid on the turntable. */
    private boolean rivetOnTurn() {
        for (int q = 0; q < rivN; q++) if (rivC[q] == turnC && rivR[q] == turnR) return true;
        return false;
    }

    private void laidOut(int[] b) {
        int rn = b[11];
        int[] rc = new int[rn], rr = new int[rn];
        for (int q = 0; q < rn; q++) {
            rc[q] = b[12 + q];
            rr[q] = b[12 + RIVETS + q];
        }
        lay(java.util.Arrays.copyOfRange(b, 0, 4), java.util.Arrays.copyOfRange(b, 4, 8), b[8], b[9], b[10] == 1, rc, rr);
    }

    /** The box laid so: every bolt in its eye. */
    private void lay(int[] lines, int[] lengths, int tc, int tr, boolean acr, int[] rc, int[] rr) {
        System.arraycopy(lines, 0, line, 0, 4);
        System.arraycopy(lengths, 0, len, 0, 4);
        turnC = tc;
        turnR = tr;
        across = acr;
        rivN = rc.length;
        System.arraycopy(rc, 0, rivC, 0, rivN);
        System.arraycopy(rr, 0, rivR, 0, rivN);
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
    private void square(int k, int d, int[] cr) {
        int line = this.line[k];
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
        for (int d = Math.max(0, in); d < in + len[k]; d++) {
            square(k, d, sq);
            if (sq[0] == c && sq[1] == r) return true;
        }
        return false;
    }

    private static boolean acrossLid(int k) {
        return SIDE[k] == LEFT || SIDE[k] == RIGHT;
    }

    /** Whether bolt k may lie so far in: within its groove, clear of the rivets, the others, the turntable but along its groove. */
    private boolean fits(int k, int in) {
        return fits(k, in, at, across);
    }

    /** The same with the bolts at ats and the turntable so. */
    private boolean fits(int k, int in, int[] ats, boolean acr) {
        if (in < -DEEP || in > N - len[k]) return false;
        for (int d = Math.max(0, in); d < in + len[k]; d++) {
            square(k, d, sq);
            int c = sq[0], r = sq[1];
            for (int q = 0; q < rivN; q++) if (c == rivC[q] && r == rivR[q]) return false;
            if (c == turnC && r == turnR && acrossLid(k) != acr) return false;
            for (int o = 0; o < 4; o++) if (o != k && covers(o, ats[o], c, r)) return false;
        }
        return true;
    }

    /** Whether every bolt fits where it lies (a box laid at random may not). */
    private boolean fitsAll(int[] ats, boolean acr) {
        for (int k = 0; k < 4; k++) if (!fits(k, ats[k], ats, acr)) return false;
        return true;
    }

    /** Whether a bolt of ats lies in the turntable's groove (it cannot turn). */
    private boolean turnHeld(int[] ats) {
        for (int k = 0; k < 4; k++) if (covers(k, ats[k], turnC, turnR)) return true;
        return false;
    }

    private boolean turnHeld() {
        return turnHeld(at);
    }

    // ---- the solver: every place the bolts and the turntable can come to, a move at a time from
    // the first, till all are out; the way back from there is the way at the fewest ----
    private static final int SPAN = N + DEEP;
    private int[] from, move, queue;
    /** The way at the fewest, a move each: the bolt (or -1, the turntable) and how far in it is drawn. */
    int[] wayBolt = new int[0], wayTo = new int[0];

    private int code(int[] ats, boolean acr) {
        int c = acr ? 1 : 0;
        for (int k = 0; k < 4; k++) c = c * SPAN + ats[k] + DEEP;
        return c;
    }

    private void decode(int c, int[] ats) {
        for (int k = 3; k >= 0; k--) {
            ats[k] = c % SPAN - DEEP;
            c /= SPAN;
        }
    }

    /** Solves the box as laid now: true if it opens (fewest, turns and the way then set). */
    boolean solve() {
        int size = 2 * SPAN * SPAN * SPAN * SPAN;
        if (from == null) {
            from = new int[size];
            move = new int[size];
            queue = new int[size];
        }
        java.util.Arrays.fill(from, -2);
        int[] ats = new int[4], nx = new int[4];
        int start = code(at, across), head = 0, tail = 0, goal = -1;
        from[start] = -1;
        queue[tail++] = start;
        while (head < tail && goal < 0) {
            int c = queue[head++];
            decode(c, ats);
            boolean acr = c >= SPAN * SPAN * SPAN * SPAN;
            if (ats[0] >= 0 && ats[1] >= 0 && ats[2] >= 0 && ats[3] >= 0) {
                goal = c;
                break;
            }
            for (int k = 0; k < 4; k++)
                for (int dir = -1; dir <= 1; dir += 2) {
                    System.arraycopy(ats, 0, nx, 0, 4);
                    while (true) {
                        nx[k] += dir;
                        if (!fits(k, nx[k], nx, acr)) break;
                        int n = code(nx, acr);
                        if (from[n] == -2) {
                            from[n] = c;
                            move[n] = k * 16 + nx[k] + DEEP;
                            queue[tail++] = n;
                        }
                    }
                }
            if (!turnHeld(ats)) {
                int n = code(ats, !acr);
                if (from[n] == -2) {
                    from[n] = c;
                    move[n] = -1;
                    queue[tail++] = n;
                }
            }
        }
        if (goal < 0) return false;
        int n = 0;
        for (int c = goal; from[c] >= 0; c = from[c]) n++;
        wayBolt = new int[n];
        wayTo = new int[n];
        turns = 0;
        for (int c = goal, q = n - 1; from[c] >= 0; c = from[c], q--) {
            wayBolt[q] = move[c] < 0 ? -1 : move[c] / 16;
            wayTo[q] = move[c] < 0 ? 0 : move[c] % 16 - DEEP;
            if (move[c] < 0) turns++;
        }
        fewest = n;
        return true;
    }

    // ---- the touch ----
    private int gx, gy, cell, backX, backY, skipX = -100, skipY, held = -1, heldFrom;
    /** Whether it may be gone past (in a job, not on its own); gone past. */
    boolean skippable = true, skipped;
    private float heldX, heldY;

    /** A finger down, moved or lifted at (x, y) over the frame: World.DOWN, MOVE or UP. */
    void touch(int type, float x, float y, World.Host host) {
        if (doneAt >= 0f || cell == 0) return;
        if (type == World.DOWN && Math.abs(x - backX) < 18 && Math.abs(y - backY) < 18) {
            left = true;
            return;
        }
        if (type == World.DOWN && skippable && Math.abs(x - skipX) < Panel.SKIP_NEAR && Math.abs(y - skipY) < Panel.SKIP_NEAR) {
            skipped = true;
            doneAt = t;
            held = -1;
            host.sound(Synth.LATCH, 0.5f, 0.9f);
            return;
        }
        if (type == World.UP) {
            if (held >= 0 && at[held] != heldFrom) moves++;
            held = -1;
            return;
        }
        if (type == World.DOWN) {
            // on the turntable, no bolt in it: a quarter turn (one in it is the bolt's touch)
            float tx = gx + (turnC + 0.5f) * cell, ty = gy + (turnR + 0.5f) * cell;
            if (Math.abs(x - tx) < cell * 0.5f && Math.abs(y - ty) < cell * 0.5f && !turnHeld()) {
                across = !across;
                turnT = 0f;
                moves++;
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
                moves++;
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
            for (int d = at[k]; d < at[k] + len[k]; d++) {
                float cx = gx + (col(k, d) + 0.5f) * cell, cy = gy + (row(k, d) + 0.5f) * cell;
                if (Math.abs(x - cx) < cell * 0.55f && Math.abs(y - cy) < cell * 0.55f) return k;
            }
        }
        return -1;
    }

    /** The column and row (unbounded: in the eye beyond the lid's edge) bolt k covers d squares in. */
    private float col(int k, float d) {
        return SIDE[k] == LEFT ? d : SIDE[k] == RIGHT ? N - 1 - d : line[k];
    }

    private float row(int k, float d) {
        return SIDE[k] == TOP ? d : SIDE[k] == BOTTOM ? N - 1 - d : line[k];
    }

    // ---- for the desktop stand: the bolts drawn by finger, the turntable touched ----

    /** The screen point of bolt k's middle square now (into xy); for the stand. */
    void boltAt(int k, float[] xy) {
        float d = at[k] + (len[k] - 1) * 0.5f;
        xy[0] = gx + (col(k, d) + 0.5f) * cell;
        xy[1] = gy + (row(k, d) + 0.5f) * cell;
    }

    /** The screen offset of one square inward along bolt k's groove; for the stand. */
    float[] inward(int k) {
        return new float[] {SIDE[k] == LEFT ? cell : SIDE[k] == RIGHT ? -cell : 0, SIDE[k] == TOP ? cell : SIDE[k] == BOTTOM ? -cell : 0};
    }

    /** The turntable's middle on the screen; for the stand. */
    void turnAt(float[] xy) {
        xy[0] = gx + (turnC + 0.5f) * cell;
        xy[1] = gy + (turnR + 0.5f) * cell;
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
        // the rivets: a domed head each
        for (int q = 0; q < rivN; q++) {
            int rx = gx + rivC[q] * cell + cell / 2, ry = gy + rivR[q] * cell + cell / 2;
            f.disc(rx, ry, cell * 0.34f, 0xFF15190F);
            f.disc(rx, ry, cell * 0.3f, STEEL_DARK);
            f.disc(rx - cell * 0.06f, ry - cell * 0.07f, cell * 0.2f, STEEL);
            f.disc(rx - cell * 0.1f, ry - cell * 0.11f, cell * 0.07f, STEEL_LIGHT);
        }
        // the turntable: a brass disc, its groove through it, turning
        float tx = gx + (turnC + 0.5f) * cell, ty = gy + (turnR + 0.5f) * cell;
        f.disc(tx, ty, cell * 0.52f, 0xFF15190F);
        f.disc(tx, ty, cell * 0.48f, BRASS_DARK);
        f.disc(tx, ty, cell * 0.44f, BRASS);
        float ease = turnT * turnT * (3f - 2f * turnT);
        double a = (across ? 0.0 : Math.PI / 2) + (1f - ease) * Math.PI / 2 * (across ? 1 : -1);
        float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
        for (float s = -0.48f; s <= 0.48f; s += 0.04f) f.disc(tx + ca * s * cell, ty + sa * s * cell, gw * 0.5f, GROOVE);
        // the bolts: a steel bar, a light edge along it, a dark foot, a brass knob on its middle
        for (int k = 0; k < 4; k++) {
            float d0 = shown[k], d1 = shown[k] + len[k] - 1;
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
        if (skippable && !done) {
            skipX = w - margin - 14;
            skipY = backY;
            Panel.skipButton(f, skipX, skipY);
        }
        f.disc(backX, backY, 12f, BRONZE);
        f.disc(backX, backY, 10f, 0xFF1E2024);
        f.rect(backX - 5, backY - 1, backX + 6, backY + 1, CREAM);
        for (int q = 0; q < 4; q++) {
            f.rect(backX - 5 + q, backY - 1 - q, backX - 3 + q, backY - q, CREAM);
            f.rect(backX - 5 + q, backY + q, backX - 3 + q, backY + 1 + q, CREAM);
        }
    }
}
