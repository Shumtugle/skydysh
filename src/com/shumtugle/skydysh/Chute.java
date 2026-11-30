package com.shumtugle.skydysh;

/**
 * The coin chute inside the broken game machine: a token has stuck at its slot, and the machine
 * will not come on till it drops to the counter. Under the slot, twelve washers in four rows of
 * three, each with a groove cut across its face: straight through, or bent round a corner, or
 * none. The token rolls along the grooves, down or sideways, never up; when they line up into one
 * way from the slot to the counter, it goes.
 *
 * A touch turns a washer a quarter round, the way of the clock. Some washers are gears, toothed,
 * meshed with a neighbour: turning one turns the other the other way, and so on along the train.
 * The way lit from the slot shows how far the token would roll now.
 *
 * Laid out of a seed: types, turns, the gear trains and where the slot and the counter are, kept
 * only if a solver finds the way in the range of touches asked; the solver gives the way, for the
 * stand. In a job it can be gone past, and left to come back to.
 */
final class Chute {
    static final int COLS = 3, ROWS = 4, N = COLS * ROWS;
    static final int BLANK = 0, STRAIGHT = 1, BEND = 2;
    // the sides of a washer, as bits: up, right, down, left (a quarter turn of the clock moves each to the next)
    static final int UP = 1, RIGHT = 2, DOWN = 4, LEFT = 8;
    /** How many touches the job's chute asks at the fewest, at least and at most. */
    static final int LEAST = 6, MOST = 8;
    static final float TURN_TIME = 0.2f, ROLL = 3.2f, DROP_TIME = 0.7f, SHUT_AFTER = 1.2f;

    final int[] type = new int[N], turn = new int[N];
    /** The gear trains: whether washer k meshes with its right neighbour, with the one under it. */
    final boolean[] meshRight = new boolean[N], meshDown = new boolean[N];
    /** The column the slot is over, the one the counter is under. */
    int slot, counter;
    int moves, fewest;
    /** The way at the fewest: the washers to touch, one after another. */
    int[] way = new int[0];
    private final float[] shown = new float[N];
    private final int[] start = new int[N];
    private float t, doneAt = -1f;
    boolean left, skipped;

    /**
     * A chute laid as written: the slot's column, the counter's, then each washer in its rows, its
     * type and its turn as two digits, an r if it meshes with the one on its right, a d with the
     * one under it ("1 0 23 21r 10d ..."). Solved at once, for the way.
     */
    Chute(String layout) {
        String[] p = layout.trim().split("\\s+");
        slot = Integer.parseInt(p[0]);
        counter = Integer.parseInt(p[1]);
        for (int k = 0; k < N; k++) {
            String w = p[2 + k];
            type[k] = w.charAt(0) - '0';
            turn[k] = w.charAt(1) - '0';
            meshRight[k] = w.indexOf('r') >= 0;
            meshDown[k] = w.indexOf('d') >= 0;
        }
        solve();
        System.arraycopy(turn, 0, start, 0, N);
        for (int k = 0; k < N; k++) shown[k] = turn[k];
    }

    /** The chute written as Chute(String) reads it. */
    String written() {
        StringBuilder b = new StringBuilder().append(slot).append(' ').append(counter);
        for (int k = 0; k < N; k++) b.append(' ').append(type[k]).append(((start[k] % 4) + 4) % 4).append(meshRight[k] ? "r" : "").append(meshDown[k] ? "d" : "");
        return b.toString();
    }

    /** The steps of chutes on their own: the fewest touches each asks, at least and at most. */
    static final int[] STEP_LEAST = {4, 6, 7}, STEP_MOST = {5, 7, 9};
    /** How long a new chute may be sought, milliseconds: past it, the hardest found so far. */
    static final long MAKING = 2500;

    /** A chute on its own for step (0 the easiest), out of seed. */
    static Chute step(long seed, int step) {
        int s = Math.max(0, Math.min(STEP_LEAST.length - 1, step));
        Chute c = new Chute(seed, STEP_LEAST[s], STEP_MOST[s]);
        c.skippable = false;
        return c;
    }

    /** A chute out of seed that opens in so many touches, from least to most. */
    Chute(long seed, int least, int most) {
        java.util.Random rnd = new java.util.Random(seed);
        long until = System.nanoTime() + MAKING * 1000000L;
        int[] bt = new int[N], bn = new int[N];
        boolean[] br = new boolean[N], bd = new boolean[N];
        int bs = 0, bc = 0, bestScore = -1;
        for (int tries = 0; tries < 20000; tries++) {
            if ((tries & 15) == 15 && bestScore >= 0 && System.nanoTime() > until) break;
            lay(rnd);
            if (!solve(most)) continue;
            int geared = 0;
            for (int k : way) if (meshed(k)) geared++;
            boolean in = fewest >= least && fewest <= most && geared >= Math.min(2, least / 3) && routeLength() <= 2;
            int off = fewest < least ? least - fewest : fewest > most ? fewest - most : 0;
            int score = in ? 1000 : 100 - off * 10 + Math.min(geared, 2);
            if (score > bestScore) {
                bestScore = score;
                System.arraycopy(type, 0, bt, 0, N);
                System.arraycopy(turn, 0, bn, 0, N);
                System.arraycopy(meshRight, 0, br, 0, N);
                System.arraycopy(meshDown, 0, bd, 0, N);
                bs = slot;
                bc = counter;
            }
            if (in) break;
        }
        System.arraycopy(bt, 0, type, 0, N);
        System.arraycopy(bn, 0, turn, 0, N);
        System.arraycopy(br, 0, meshRight, 0, N);
        System.arraycopy(bd, 0, meshDown, 0, N);
        slot = bs;
        counter = bc;
        solve();
        System.arraycopy(turn, 0, start, 0, N);
        for (int k = 0; k < N; k++) shown[k] = turn[k];
        moves = 0;
    }

    /** A chute laid at random: mostly grooves, two or three pairs of gears. */
    private void lay(java.util.Random rnd) {
        for (int k = 0; k < N; k++) {
            int r = rnd.nextInt(20);
            type[k] = r < 2 ? BLANK : r < 10 ? STRAIGHT : BEND;
            turn[k] = rnd.nextInt(4);
            meshRight[k] = false;
            meshDown[k] = false;
        }
        // the trains: so many meshes, none closing a ring, none joining more than three
        int meshes = 2 + rnd.nextInt(2);
        for (int q = 0, tries = 0; q < meshes && tries < 60; tries++) {
            int k = rnd.nextInt(N), c = k % COLS, r = k / COLS;
            boolean right = rnd.nextBoolean();
            if (right ? c == COLS - 1 : r == ROWS - 1) continue;
            int o = right ? k + 1 : k + COLS;
            if (right ? meshRight[k] : meshDown[k]) continue;
            if (meshed(k) || meshed(o) || sameTrain(k, o)) continue;
            if (right) meshRight[k] = true;
            else meshDown[k] = true;
            q++;
        }
        slot = rnd.nextInt(COLS);
        counter = rnd.nextInt(COLS);
    }

    // ---- the gear trains ----

    /** Whether washer k is a gear (meshed with any neighbour). */
    boolean meshed(int k) {
        int c = k % COLS;
        return meshRight[k] || meshDown[k] || c > 0 && meshRight[k - 1] || k >= COLS && meshDown[k - COLS];
    }

    private final int[] trainK = new int[N], trainS = new int[N];

    /** How many washers are in k's train (and each one's way of turning against k's, into dir if given). */
    private int train(int k, int[] dir) {
        int n = 0;
        trainK[n] = k;
        trainS[n++] = 1;
        boolean[] seen = new boolean[N];
        seen[k] = true;
        for (int h = 0; h < n; h++) {
            int a = trainK[h], c = a % COLS, s = -trainS[h];
            int[] nb = {c < COLS - 1 && meshRight[a] ? a + 1 : -1, c > 0 && meshRight[a - 1] ? a - 1 : -1, a + COLS < N && meshDown[a] ? a + COLS : -1,
                a >= COLS && meshDown[a - COLS] ? a - COLS : -1};
            for (int b : nb)
                if (b >= 0 && !seen[b]) {
                    seen[b] = true;
                    trainK[n] = b;
                    trainS[n++] = s;
                }
        }
        if (dir != null) {
            java.util.Arrays.fill(dir, 0);
            for (int h = 0; h < n; h++) dir[trainK[h]] = trainS[h];
        }
        return n;
    }

    private boolean sameTrain(int a, int b) {
        int n = train(a, null);
        for (int h = 0; h < n; h++) if (trainK[h] == b) return true;
        return false;
    }

    private final int[] dirs = new int[N];

    /** Washer k touched: it turns a quarter of the clock's way, and its train each the other way from the one it meshes with. */
    boolean tap(int k, World.Host host) {
        if (doneAt >= 0f || k < 0 || k >= N) return false;
        train(k, dirs);
        for (int q = 0; q < N; q++) turn[q] += dirs[q];
        moves++;
        if (host != null) {
            host.sound(meshed(k) ? Synth.LATCH : Synth.TOCK, 0.35f, meshed(k) ? 1.1f : 1.5f);
            host.buzz(12);
        }
        if (open() && doneAt < 0f) {
            doneAt = t;
            if (host != null) {
                host.sound(Synth.CHIME, 0.4f, 1.3f);
                host.buzz(40);
            }
        }
        return true;
    }

    /** Back as it was laid. */
    void again() {
        if (doneAt >= 0f) return;
        System.arraycopy(start, 0, turn, 0, N);
        moves = 0;
    }

    /** Gone past: the washers turned to the way at once. */
    void skip() {
        if (doneAt >= 0f) return;
        System.arraycopy(start, 0, turn, 0, N);
        for (int k : way) {
            train(k, dirs);
            for (int q = 0; q < N; q++) turn[q] += dirs[q];
        }
        skipped = true;
        doneAt = t;
    }

    // ---- the grooves and the way ----

    /** The sides washer k's groove joins, as it is turned now. */
    int sides(int k) {
        return sides(type[k], turn[k]);
    }

    static int sides(int type, int turn) {
        int base = type == STRAIGHT ? UP | DOWN : type == BEND ? UP | RIGHT : 0;
        int q = ((turn % 4) + 4) % 4, s = base;
        for (int i = 0; i < q; i++) s = ((s << 1) | (s >> 3)) & 15;
        return s;
    }

    private final int[] route = new int[N + 1];
    private final int[] routeOut = new int[N + 1];
    private int routeN;
    private boolean routeOpen;

    /** The way from the slot as the washers are turned now: the washers it goes through, whether it gets to the counter. */
    private void route() {
        routeN = 0;
        routeOpen = false;
        int k = slot, from = UP;
        while (routeN <= N) {
            int s = sides(k);
            if ((s & from) == 0) return;
            int out = s & ~from;
            route[routeN] = k;
            routeOut[routeN++] = out;
            int c = k % COLS, r = k / COLS;
            if (out == DOWN) {
                if (r == ROWS - 1) {
                    routeOpen = c == counter;
                    return;
                }
                k += COLS;
                from = UP;
            } else if (out == RIGHT) {
                if (c == COLS - 1) return;
                k += 1;
                from = LEFT;
            } else if (out == LEFT) {
                if (c == 0) return;
                k -= 1;
                from = RIGHT;
            } else return;
        }
    }

    /** Whether the grooves make one way from the slot to the counter. */
    boolean open() {
        route();
        return routeOpen;
    }

    private int routeLength() {
        route();
        return routeN;
    }

    // ---- the solver ----
    private int[] from, move, queue;
    private byte[] depth;

    /** Solves the chute as it is now: true if it opens (fewest and the way then set). */
    boolean solve() {
        return solve(64);
    }

    /** The same, looking no further than so many touches. */
    boolean solve(int limit) {
        // each washer counts only so far round: a groove straight through twice, a bend four times, none once
        int[] period = new int[N], mul = new int[N];
        int size = 1;
        for (int k = 0; k < N; k++) {
            period[k] = type[k] == BEND ? 4 : type[k] == STRAIGHT ? 2 : 1;
            mul[k] = size;
            size *= period[k];
        }
        if (size > 1 << 18) return false;
        int[] base = turn.clone();
        if (from == null) {
            from = new int[1 << 18];
            move = new int[1 << 18];
            queue = new int[1 << 18];
            depth = new byte[1 << 18];
        }
        java.util.Arrays.fill(from, 0, size, -2);
        int startC = 0;
        for (int k = 0; k < N; k++) startC += (((turn[k] % period[k]) + period[k]) % period[k]) * mul[k];
        int[][] trains = new int[N][];
        for (int k = 0; k < N; k++) {
            train(k, dirs);
            trains[k] = dirs.clone();
        }
        from[startC] = -1;
        depth[startC] = 0;
        int head = 0, tail = 0, goal = -1;
        queue[tail++] = startC;
        while (head < tail) {
            int c = queue[head++];
            for (int k = 0; k < N; k++) turn[k] = c / mul[k] % period[k];
            if (open()) {
                goal = c;
                break;
            }
            if (depth[c] >= limit) continue;
            for (int k = 0; k < N; k++) {
                int[] d = trains[k];
                int n = 0;
                for (int q = 0; q < N; q++) {
                    int v = (((c / mul[q] % period[q]) + d[q]) % period[q] + period[q]) % period[q];
                    n += v * mul[q];
                }
                if (from[n] == -2) {
                    from[n] = c;
                    move[n] = k;
                    depth[n] = (byte) (depth[c] + 1);
                    queue[tail++] = n;
                }
            }
        }
        System.arraycopy(base, 0, turn, 0, N);
        if (goal < 0) return false;
        int n = 0;
        for (int c = goal; from[c] >= 0; c = from[c]) n++;
        way = new int[n];
        for (int c = goal, q = n - 1; from[c] >= 0; c = from[c], q--) way[q] = move[c];
        fewest = n;
        return n > 0;
    }

    // ---- going on ----

    void update(float dt) {
        t += dt;
        for (int k = 0; k < N; k++) {
            float d = turn[k] - shown[k], step = dt / TURN_TIME;
            shown[k] = Math.abs(d) <= step ? turn[k] : shown[k] + Math.signum(d) * step;
        }
    }

    /** Whether the token has rolled down and dropped into the counter, and a moment after. */
    boolean done() {
        return doneAt >= 0f && t - doneAt > rollTime() + DROP_TIME + SHUT_AFTER;
    }

    private float rollTime() {
        route();
        return (routeN + 1) / ROLL + TURN_TIME;
    }

    // ---- the touch ----
    private int gx, gy, cell, backX, backY, skipX = -100, skipY, againX, againY;
    /** Whether it may be gone past (in a job). */
    boolean skippable = true;

    /** A finger down at (x, y) over the frame. */
    void touch(float x, float y, World.Host host) {
        if (cell == 0 || doneAt >= 0f) return;
        if (Math.abs(x - backX) < 18 && Math.abs(y - backY) < 18) {
            left = true;
            return;
        }
        if (skippable && Math.abs(x - skipX) < Panel.SKIP_NEAR && Math.abs(y - skipY) < Panel.SKIP_NEAR) {
            skip();
            if (host != null) host.sound(Synth.WHOOSH, 0.35f, 1.4f);
            return;
        }
        if (Math.abs(x - againX) < 18 && Math.abs(y - againY) < 18) {
            again();
            if (host != null) host.sound(Synth.WOOD, 0.35f, 1.3f);
            return;
        }
        int c = (int) Math.floor((x - gx) / (float) cell), r = (int) Math.floor((y - gy) / (float) cell);
        if (c < 0 || r < 0 || c >= COLS || r >= ROWS) return;
        float cx = gx + (c + 0.5f) * cell, cy = gy + (r + 0.5f) * cell;
        if (Math.hypot(x - cx, y - cy) > cell * 0.5f) return;
        tap(r * COLS + c, host);
    }

    /** The middle of washer k on the screen (into xy); for the stand. */
    void at(int k, float[] xy) {
        xy[0] = gx + (k % COLS + 0.5f) * cell;
        xy[1] = gy + (k / COLS + 0.5f) * cell;
    }

    // ---- drawn ----
    /** The gear pairs' metals: brass, copper, a blued steel. */
    static final int[] METALS = {0xFFD9B45A, 0xFFC97A4A, 0xFF6E8FB8};
    static final int BACK = Panel.BACK, PLATE = 0xFF3A3F46, PLATE_LIGHT = 0xFF555B63, PLATE_DARK = 0xFF24282D, STEEL = 0xFFB9C0C6,
            STEEL_LIGHT = 0xFFE4E8EA, STEEL_DARK = 0xFF6E767C, BRASS = 0xFFD9B45A, BRASS_LIGHT = 0xFFF6DE94, BRASS_DARK = 0xFF8E7238,
            GROOVE = 0xFF1A1D22, LIT = 0xFFF2C84B, CREAM = 0xFFF0E6CC, INK = Panel.INK, BRONZE = 0xFF5A4A36, DIGIT = 0xFF46D27E;

    /** The chute over the whole frame: its plate, the slot with the token, the washers, the counter, the buttons, the words. */
    void draw(Px f, String label, String hint1, String hint2) {
        int w = f.w, h = f.h;
        f.rect(0, 0, w, h, BACK);
        cell = Math.min((w - 40) / COLS, 78);
        int bw = cell * COLS, bh = cell * ROWS;
        gx = (w - bw) / 2;
        gy = Math.max(150, (h - bh) / 2);
        // the plate the washers turn on, screwed at its corners
        int px0 = gx - 12, py0 = gy - 46, px1 = gx + bw + 12, py1 = gy + bh + 62;
        f.rect(px0 - 2, py0 - 2, px1 + 2, py1 + 2, 0xFF111316);
        f.rect(px0, py0, px1, py1, PLATE);
        f.rect(px0, py0, px1, py0 + 2, PLATE_LIGHT);
        f.rect(px0, py1 - 2, px1, py1, PLATE_DARK);
        for (int s = 0; s < 4; s++) {
            int sx = (s & 1) == 0 ? px0 + 7 : px1 - 7, sy = (s & 2) == 0 ? py0 + 7 : py1 - 7;
            f.disc(sx, sy, 3.2f, STEEL_DARK);
            f.rect(sx - 2, sy, sx + 3, sy + 1, PLATE_DARK);
        }
        route();
        boolean done = doneAt >= 0f;
        float since = done ? t - doneAt : 0f;
        // the slot, over its column: a dark mouth in a steel frame; the counter under its column
        int sx = gx + slot * cell + cell / 2, sy = gy - 22;
        f.rect(sx - 22, sy - 9, sx + 22, sy + 9, STEEL_DARK);
        f.rect(sx - 19, sy - 6, sx + 19, sy + 6, GROOVE);
        int cx = gx + counter * cell + cell / 2, cy = gy + bh + 30;
        f.rect(cx - 30, cy - 18, cx + 30, cy + 20, STEEL_DARK);
        f.rect(cx - 27, cy - 15, cx + 27, cy + 17, 0xFF0E1A12);
        f.rect(cx - 10, cy - 22, cx + 10, cy - 16, GROOVE);
        boolean dropped = done && since > rollTime() + DROP_TIME * 0.6f;
        String count = dropped ? "0001" : "0000";
        PixelFont.draw(f, count, cx - PixelFont.width(count, 2) / 2, cy - 6, 2, DIGIT);
        // the gear pairs: each its own metal, its teeth meeting across the gap between the two
        int[] pair = new int[N];
        java.util.Arrays.fill(pair, -1);
        int pairs = 0;
        for (int k = 0; k < N; k++) {
            int o = meshRight[k] ? k + 1 : meshDown[k] ? k + COLS : -1;
            if (o < 0) continue;
            pair[k] = pair[o] = pairs % METALS.length;
            float ax = gx + (k % COLS + 0.5f) * cell, ay = gy + (k / COLS + 0.5f) * cell, bx = gx + (o % COLS + 0.5f) * cell, by = gy + (o / COLS + 0.5f) * cell;
            float mx = (ax + bx) * 0.5f, my = (ay + by) * 0.5f;
            boolean across = meshRight[k];
            int metal = METALS[pairs % METALS.length];
            for (int q = -2; q <= 2; q++) {
                // teeth from each side, interleaved
                float o1 = q * cell * 0.08f;
                int side = (q & 1) == 0 ? -1 : 1;
                float tx0 = across ? mx + side * cell * 0.04f : mx + o1, ty0 = across ? my + o1 : my + side * cell * 0.04f;
                f.disc(tx0, ty0, cell * 0.045f, Px.mix(metal, 0xFF000000, 0.35f));
                f.disc(tx0, ty0, cell * 0.032f, metal);
            }
            pairs++;
        }
        // the washers: a steel disc, toothed if it is a gear (in its pair's metal); the groove across it, lit along the way
        float rr = cell * 0.43f;
        for (int k = 0; k < N; k++) {
            float x = gx + (k % COLS + 0.5f) * cell, y = gy + (k / COLS + 0.5f) * cell;
            double a = shown[k] * Math.PI / 2;
            boolean gear = pair[k] >= 0;
            int metal = gear ? METALS[pair[k]] : STEEL, dark = Px.mix(metal, 0xFF000000, 0.4f), light = Px.mix(metal, 0xFFFFFFFF, 0.45f);
            if (gear) {
                // teeth round the rim, turning with it
                for (int q = 0; q < 16; q++) {
                    double ta = a + q * Math.PI * 2 / 16;
                    f.disc(x + (float) Math.sin(ta) * (rr + 2.5f), y - (float) Math.cos(ta) * (rr + 2.5f), 3.4f, dark);
                }
            }
            f.disc(x, y, rr + 1f, 0xFF15171A);
            f.disc(x, y, rr, dark);
            f.disc(x, y, rr - 2f, metal);
            f.disc(x - rr * 0.25f, y - rr * 0.3f, rr * 0.35f, light);
            f.disc(x, y, rr - 6f, metal);
            int lit = -1;
            for (int q = 0; q < routeN; q++) if (route[q] == k) lit = q;
            int base = type[k] == STRAIGHT ? UP | DOWN : type[k] == BEND ? UP | RIGHT : 0;
            for (int side = 0; side < 4; side++) {
                if ((base & (1 << side)) == 0) continue;
                double sa = a + side * Math.PI / 2;
                float ex = (float) Math.sin(sa), ey = -(float) Math.cos(sa);
                for (float s = 0f; s <= rr + 0.5f; s += 1.5f) f.disc(x + ex * s, y + ey * s, 5.2f, lit >= 0 ? LIT : GROOVE);
            }
            if (type[k] != BLANK) f.disc(x, y, 5.2f, lit >= 0 ? LIT : GROOVE);
            // the axle
            f.disc(x, y, 2.4f, dark);
        }
        // the token: in the slot; once the way is open, rolling along it and down into the counter
        float tx = sx, ty = sy;
        if (done) {
            float roll = Math.max(0f, since - TURN_TIME) * ROLL;
            if (roll < routeN + 0.5f) {
                // from the slot into the first washer, then from middle to middle, then out at the bottom
                float pxs[] = new float[routeN + 2], pys[] = new float[routeN + 2];
                pxs[0] = sx;
                pys[0] = sy;
                for (int q = 0; q < routeN; q++) {
                    pxs[q + 1] = gx + (route[q] % COLS + 0.5f) * cell;
                    pys[q + 1] = gy + (route[q] / COLS + 0.5f) * cell;
                }
                pxs[routeN + 1] = cx;
                pys[routeN + 1] = cy - 20;
                int i = Math.min(routeN, (int) roll);
                float u = Math.min(1f, roll - i);
                tx = pxs[i] + (pxs[i + 1] - pxs[i]) * u;
                ty = pys[i] + (pys[i + 1] - pys[i]) * u;
            } else {
                float d = Math.min(1f, (roll - routeN - 0.5f) / (DROP_TIME * ROLL));
                tx = cx;
                ty = cy - 20 + 22 * d;
            }
        }
        if (!dropped) {
            f.disc(tx, ty, 7.5f, BRASS_DARK);
            f.disc(tx, ty, 6.5f, BRASS);
            f.disc(tx - 1.5f, ty - 2f, 2.4f, BRASS_LIGHT);
        }
        // the plate's name, the touches made
        String plate = label;
        int pw = Math.max(130, PixelFont.width(plate, 2) + 30), ty0 = py0 - 34, ty1 = py0 - 16;
        f.rect(w / 2 - pw / 2 - 1, ty0 - 1, w / 2 + pw / 2 + 1, ty1 + 1, BRASS_DARK);
        f.rect(w / 2 - pw / 2, ty0, w / 2 + pw / 2, ty1, done ? 0xFF46D27E : 0xFFD9C79C);
        PixelFont.draw(f, plate, w / 2 - PixelFont.width(plate, 2) / 2, ty0 + 2, 2, INK);
        // the words on how, under the plate
        if (!done) {
            PixelFont.draw(f, hint1, w / 2 - PixelFont.width(hint1, 1) / 2, py1 + 14, 1, CREAM);
            PixelFont.draw(f, hint2, w / 2 - PixelFont.width(hint2, 1) / 2, py1 + 26, 1, CREAM);
        }
        // the buttons: back on the left, past it on the right, laying it again under the counter
        backX = 22;
        backY = Math.max(16, ty0 - 30);
        f.disc(backX, backY, 12f, BRONZE);
        f.disc(backX, backY, 10f, 0xFF1E2024);
        f.rect(backX - 5, backY - 1, backX + 6, backY + 1, CREAM);
        for (int q = 0; q < 4; q++) {
            f.rect(backX - 5 + q, backY - 1 - q, backX - 3 + q, backY - q, CREAM);
            f.rect(backX - 5 + q, backY + q, backX - 3 + q, backY + 1 + q, CREAM);
        }
        if (skippable && !done) {
            skipX = w - 22;
            skipY = backY;
            Panel.skipButton(f, skipX, skipY);
        } else skipX = -100;
        againX = w / 2;
        againY = py1 + 52;
        if (!done) {
            f.disc(againX, againY, 14f, 0xFF4FE8EE);
            f.disc(againX, againY, 12.5f, 0xFF16242E);
            for (int k = 0; k < 24; k++) {
                double ang = Math.PI * 0.25 + k * Math.PI * 1.5 / 24;
                f.disc(againX + (float) Math.cos(ang) * 6f, againY - (float) Math.sin(ang) * 6f, 1.1f, CREAM);
            }
            f.rect(againX + 3, againY - 7, againX + 7, againY - 3, CREAM);
        }
    }

    /** Whether the token is rolling now (for the sounds of its going). */
    boolean rolling() {
        return doneAt >= 0f && t - doneAt < rollTime() + DROP_TIME;
    }

    /** Whether the token is dropping into the counter this moment (since the last frame by dt). */
    boolean dropsNow(float dt) {
        float at = doneAt + rollTime() + DROP_TIME * 0.6f;
        return doneAt >= 0f && t >= at && t - dt < at;
    }
}
