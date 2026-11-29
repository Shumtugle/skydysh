package com.shumtugle.skydysh;

/**
 * The stock behind the factory's gate, seen from above: a floor of six by six cells between walls
 * of racks; she comes in at the foot, the door to the console's room is at the top of her lane;
 * between them crates left standing, each long two or three. A crate slides only along its length,
 * as far as the floor before it is free: a finger on it, drawn along, takes it, and lets it go on
 * the nearest place. She, too, steps along her lane. Once nothing stands between her and the door
 * she walks out through it, and the console is hers. High on the left, the way back (leaves it as
 * it is) and a move back; high on the right, past it all (the floor left as a story for another
 * time, the way given).
 *
 * The floors are a ladder, from the easy to the hard, written beforehand (each solved by a search
 * of every way it can go, so the fewest moves are known): the first time the first, each next time
 * the next, the last over again. They are kept as across and down, her lane a row from the left;
 * drawn turned a quarter, her lane runs up the floor from the foot to the door.
 */
final class Crates {
    static final int N = 6, ROW = 2;
    // the floors: the fewest moves, then each piece as its way (h or v), the row and column of its
    // top left cell, its length; her first, one long in her row at the left
    private static final String[] FLOORS = {
            "6 h201 h002 h423 v152 v122 h302 h513 h023 h322 v352 h132",
            "7 h201 v153 h113 h503 h312 v232 v042 h442 h022 v432",
            "8 h201 v312 h042 v143 h322 h432 v022 v422 v112 v132",
            "9 h201 v132 v042 v013 v152 v332 h342 h442 h532 h402",
            "10 h201 h033 v233 v243 v112 v452 v422 h123 v222 v252",
            "11 h201 v213 h112 h502 h342 v142 h022 v132 v422 h442 h542 h042 v222",
            "12 h201 v012 h502 v343 v212 v222 h132 v353 h413",
            "13 h201 v112 h022 h403 h432 h502 h342 v042 v132 v452 h002",
            "14 h201 v113 v342 h533 h322 h032 h402 v142 h012 v422",
            "15 h201 h133 h413 v112 v222 v352 v243 h512 h042 h012 h542",
            "16 h201 h322 h003 v113 v452 h502 h412 v132 v243 v152 h532 h032",
            "17 h201 v242 h303 v022 v133 h442 h512 v052 h002 h412 v112 h032",
            "18 h201 h003 v232 v053 v212 h522 v412 h542 h432 h102 v123 v142",
            "20 h201 h032 v353 h132 v342 h403 v023 v332 v112 h312",
            "21 h201 v143 h012 v212 v152 v452 h032 h102 v412 h422 v132 h532 v122",
            "24 h201 v452 h032 v052 h522 v113 v243 v232 v322 h402 h003 h502 h132"};

    static int floors() {
        return FLOORS.length;
    }

    private final int n;
    private final boolean[] across;
    private final int[] row, col, len;
    /** Where each piece is along its way (the column of an across one, the row of a down one), and where it is drawn now. */
    private final int[] at;
    private final float[] shown;
    final int fewest;
    int moves;
    /** Out through the door; let go of by the way back; passed by (the way given). */
    boolean done, left, skipped;
    private float t, outT = -1f;
    // the finger: which piece it holds, where it came down, how far the piece may go each way
    private int held = -1;
    private float downAlong, heldFrom, lo, hi;
    // the moves made, to be taken back: the piece and where it was
    private final int[] undoPiece = new int[256], undoAt = new int[256];
    private int undoN;
    // laid out last: the floor's corner and a cell's side; the way back, the arrow back
    private int gx, gy, cell, backX, backY, undoX, undoY, skipX, skipY;

    Crates(int floor) {
        String[] p = FLOORS[Math.max(0, Math.min(FLOORS.length - 1, floor))].split(" ");
        fewest = Integer.parseInt(p[0]);
        n = p.length - 1;
        across = new boolean[n];
        row = new int[n];
        col = new int[n];
        len = new int[n];
        at = new int[n];
        shown = new float[n];
        for (int i = 0; i < n; i++) {
            String s = p[i + 1];
            across[i] = s.charAt(0) == 'h';
            row[i] = s.charAt(1) - '0';
            col[i] = s.charAt(2) - '0';
            len[i] = s.charAt(3) - '0';
            at[i] = across[i] ? col[i] : row[i];
            shown[i] = at[i];
        }
    }

    /** The cell (r, c) taken by a piece other than i, as the pieces stand now. */
    private boolean taken(int r, int c, int i) {
        for (int k = 0; k < n; k++) {
            if (k == i) continue;
            if (across[k] ? r == row[k] && c >= at[k] && c < at[k] + len[k] : c == col[k] && r >= at[k] && r < at[k] + len[k]) return true;
        }
        return false;
    }

    /** Whether nothing stands between her and the door. */
    private boolean clear() {
        for (int c = at[0] + 1; c < N; c++) if (taken(ROW, c, 0)) return false;
        return true;
    }

    void update(float dt) {
        t += dt;
        for (int i = 0; i < n; i++) if (i != held) shown[i] += (at[i] - shown[i]) * Math.min(1f, dt * 18f);
        if (outT >= 0f) {
            outT += dt;
            // her walking out through the door
            shown[0] = Math.min(N + 0.6f, at[0] + outT * 4.5f);
            if (outT > (N - at[0]) / 4.5f + 0.5f) done = true;
        }
    }

    // the floor turned a quarter on the glass: a cell (r, c) of the board is drawn in column r,
    // row N - 1 - c (her lane up the middle-left, the door at its top)

    /** A finger: down on a piece takes it, moved slides it, up lets it go on the nearest place. */
    void touch(int type, float x, float y, World.Host host) {
        if (outT >= 0f) return;
        if (type == World.DOWN) {
            if (Math.abs(x - backX) < 18 && Math.abs(y - backY) < 18) {
                left = true;
                return;
            }
            if (Math.abs(x - undoX) < 18 && Math.abs(y - undoY) < 18) {
                undo(host);
                return;
            }
            if (Math.abs(x - skipX) < 18 && Math.abs(y - skipY) < 18) {
                skipped = true;
                done = true;
                return;
            }
            int sc = (int) Math.floor((x - gx) / (float) cell), sr = (int) Math.floor((y - gy) / (float) cell);
            if (sc < 0 || sr < 0 || sc >= N || sr >= N) return;
            int r = sc, c = N - 1 - sr;
            for (int i = 0; i < n; i++) {
                boolean in = across[i] ? r == row[i] && c >= at[i] && c < at[i] + len[i] : c == col[i] && r >= at[i] && r < at[i] + len[i];
                if (!in) continue;
                held = i;
                downAlong = along(i, x, y);
                heldFrom = at[i];
                // as far as it may go each way: to the wall, or the next piece
                int a = at[i];
                while (a > 0 && !(across[i] ? taken(row[i], a - 1, i) : taken(a - 1, col[i], i))) a--;
                int b = at[i];
                while (b + len[i] < N && !(across[i] ? taken(row[i], b + len[i], i) : taken(b + len[i], col[i], i))) b++;
                lo = a;
                hi = b;
                host.buzz(8);
                return;
            }
        } else if (type == World.MOVE && held >= 0) {
            shown[held] = Math.max(lo, Math.min(hi, heldFrom + (along(held, x, y) - downAlong) / cell));
        } else if (type == World.UP && held >= 0) {
            int i = held;
            held = -1;
            int to = Math.round(shown[i]);
            if (to != at[i]) {
                if (undoN < undoPiece.length) {
                    undoPiece[undoN] = i;
                    undoAt[undoN++] = at[i];
                }
                at[i] = to;
                moves++;
                host.sound(i == 0 ? Synth.STEP : Synth.WOOD, i == 0 ? 0.3f : 0.55f, i == 0 ? 1f : 0.7f + 0.1f * len[i]);
                host.buzz(15);
                if (clear()) {
                    outT = 0f;
                    host.sound(Synth.CHIME, 0.45f, 1.3f);
                }
            }
        }
    }

    /** How far a finger at (x, y) is along piece i's way on the glass: across ones go up it, down ones across it. */
    private static float along(boolean acrossPiece, float x, float y) {
        return acrossPiece ? -y : x;
    }

    private float along(int i, float x, float y) {
        return along(across[i], x, y);
    }

    private void undo(World.Host host) {
        if (undoN == 0) return;
        undoN--;
        at[undoPiece[undoN]] = undoAt[undoN];
        moves = Math.max(0, moves - 1);
        host.sound(Synth.TOCK, 0.3f, 0.8f);
    }

    // ---- drawn over the whole frame: a stock seen from above, in warm lamplight ----
    static final int BACK = 0xFF14110F, FLOOR = 0xFF8E8C88, FLOOR_DARK = 0xFF7F7D79, FLOOR_LINE = 0xFF6E6C68;
    static final int FRAME = 0xFF4A3426, FRAME_DARK = 0xFF2C2019, IRON = 0xFF3A3A3E, RIVET = 0xFF8A8A90;
    static final int WOOD = 0xFFE2A24A, WOOD_DARK = 0xFFA8692A, WOOD_LIGHT = 0xFFF2C070, WOOD_LONG = 0xFFD8963E;
    static final int SHELF = 0xFF5A3E2C, SHELF_DARK = 0xFF35261C, LAMP = 0xFFFFD890, LAMP_GLOW = 0xFF6A5236;
    static final int GLASS = 0xFF2E5E86, DOOR = 0xFF2F7F74, INK = 0xFF232A4A, CREAM = 0xFFF4E8D2, AMBER = 0xFFF0B03C;

    void draw(Px f, String title, String hint) {
        int w = f.w, h = f.h;
        f.rect(0, 0, w, h, BACK);
        int rim = 30;
        cell = (w - 2 * rim) / N;
        int side = cell * N;
        gx = (w - side) / 2;
        gy = Math.max(96, (h - side) / 2);
        int x0 = gx - rim + 4, x1 = gx + side + rim - 4, y0 = gy - rim - 6, y1 = gy + side + rim;
        // the walls: a dark frame of beams, iron at the corners, rivets
        f.rect(x0, y0, x1, y1, FRAME_DARK);
        f.rect(x0 + 3, y0 + 3, x1 - 3, y1 - 3, FRAME);
        for (int[] c : new int[][]{{x0, y0}, {x1 - 10, y0}, {x0, y1 - 10}, {x1 - 10, y1 - 10}}) f.rect(c[0], c[1], c[0] + 10, c[1] + 10, IRON);
        // the floor inside: concrete slabs
        int fx0 = x0 + 12, fx1 = x1 - 12, fy0 = y0 + 22, fy1 = y1 - 12;
        f.rect(fx0, fy0, fx1, fy1, FLOOR);
        for (int y = fy0; y < fy1; y += cell) f.rect(fx0, y, fx1, y + 1, FLOOR_LINE);
        for (int x = gx; x < fx1; x += cell) f.rect(x, fy0, x + 1, fy1, FLOOR_LINE);
        // the top wall: windows on the sea, lamps between, the door at the top of her lane
        int lane = gx + ROW * cell, top = y0 + 3;
        for (int k = 0; k < 2; k++) {
            int wx = k == 0 ? x0 + 12 : x1 - 12 - cell * 2 + 6;
            if (Math.abs(wx + cell - lane - cell / 2) < cell * 2) wx = k == 0 ? x0 + 12 : x1 - 12 - cell * 2;
            f.rect(wx, top + 3, wx + cell * 2 - 6, top + 15, IRON);
            f.rect(wx + 2, top + 5, wx + cell * 2 - 8, top + 13, GLASS);
            for (int m = 1; m < 4; m++) f.rect(wx + 2 + m * (cell * 2 - 10) / 4, top + 5, wx + 3 + m * (cell * 2 - 10) / 4, top + 13, IRON);
        }
        float pulse = clear() ? 1f : 0.55f + 0.2f * (float) Math.sin(t * 3f);
        f.rect(lane + 4, top, lane + cell - 4, fy0, IRON);
        f.rect(lane + 6, top + 2, lane + cell - 6, fy0, DOOR);
        f.rect(lane + cell / 2 - 4, top + 6, lane + cell / 2 + 4, top + 10, 0xFF1E4A44);
        f.rect(lane + 6, fy0 - 2, lane + cell - 6, fy0 + 4, Px.mix(LAMP_GLOW, LAMP, pulse));
        lamp(f, lane - 6, top + 6);
        lamp(f, lane + cell + 6, top + 6);
        lamp(f, (x0 + lane) / 2, top + 6);
        lamp(f, (lane + cell + x1) / 2, top + 6);
        // the bottom wall: the way in at the foot of her lane, lit; lamps along it
        f.rect(lane + 4, fy1, lane + cell - 4, y1, FLOOR);
        f.rect(lane + 2, fy1 - 1, lane + 5, y1, IRON);
        f.rect(lane + cell - 5, fy1 - 1, lane + cell - 2, y1, IRON);
        for (int k = 0; k < 3; k++) lamp(f, x0 + (x1 - x0) * (k + 1) / 4, y1 - 6);
        // the side walls: lamps, and racks of the stock along them
        for (int k = 0; k < 2; k++) {
            lamp(f, x0 + 6, fy0 + (fy1 - fy0) * (k + 1) / 3);
            lamp(f, x1 - 6, fy0 + (fy1 - fy0) * (k + 1) / 3);
        }
        rack(f, fx0, fy0 + 4, gx - 2, fy0 + cell * 2);
        rack(f, gx + side + 2, fy0 + 4, fx1, fy0 + cell * 2);
        rack(f, fx0, fy1 - cell * 2, gx - 2, fy1 - 4);
        rack(f, gx + side + 2, fy1 - cell * 2, fx1, fy1 - 4);
        // the yellow line up her lane to the door
        f.rect(lane + cell / 2, gy, lane + cell / 2 + 1, gy + side, 0xFFC9A030);
        // the crates; her
        for (int i = 1; i < n; i++) crate(f, i);
        runner(f);
        // the buttons, high: the way back and a move back on the left, past it on the right
        backX = x0 + 14;
        backY = y0 - 26;
        undoX = backX + 36;
        undoY = backY;
        skipX = x1 - 14;
        skipY = backY;
        button(f, backX, backY, 0);
        button(f, undoX, undoY, 1);
        button(f, skipX, skipY, 2);
        PixelFont.draw(f, title, w / 2 - PixelFont.width(title, 1) / 2 + 8, backY - 9, 1, CREAM);
        String m = moves + " / " + fewest;
        PixelFont.draw(f, m, w / 2 - PixelFont.width(m, 1) / 2 + 8, backY + 3, 1, 0xFFB8B0A4);
        PixelFont.draw(f, hint, w / 2 - PixelFont.width(hint, 1) / 2, y1 + 10, 1, 0xFFB8B0A4);
    }

    /** A lamp on a wall: a warm bulb in a cage, its glow round it. */
    private static void lamp(Px f, int x, int y) {
        f.disc(x, y, 5f, LAMP_GLOW);
        f.disc(x, y, 2.6f, LAMP);
        f.rect(x - 3, y, x + 3, y + 1, IRON);
        f.rect(x, y - 3, x + 1, y + 3, IRON);
    }

    /** A rack of the stock against a wall, seen from above: its frame, shelves, boxes and drums on them. */
    private void rack(Px f, int x0, int y0, int x1, int y1) {
        if (x1 - x0 < 8 || y1 - y0 < 8) return;
        f.rect(x0, y0, x1, y1, SHELF_DARK);
        f.rect(x0 + 1, y0 + 1, x1 - 1, y1 - 1, SHELF);
        java.util.Random r = new java.util.Random(x0 * 31 + y0);
        for (int y = y0 + 3; y < y1 - 6; y += 8) {
            int x = x0 + 2;
            while (x < x1 - 6) {
                int k = r.nextInt(3), s = 4 + r.nextInt(3);
                if (k == 0) f.disc(x + s / 2f, y + s / 2f, s / 2f, 0xFF8A8E94);
                else f.rect(x, y, x + s, y + s, k == 1 ? WOOD_DARK : 0xFF6E7A5A);
                x += s + 1;
            }
            f.rect(x0 + 1, y + 6, x1 - 1, y + 7, SHELF_DARK);
        }
    }

    /** Where piece i lies on the glass, as it is drawn now: x0, y0, x1, y1. */
    private void rectOf(int i, int[] o) {
        float a = shown[i];
        if (across[i]) {
            o[0] = gx + row[i] * cell;
            o[2] = o[0] + cell;
            o[1] = gy + Math.round((N - a - len[i]) * cell);
            o[3] = gy + Math.round((N - a) * cell);
        } else {
            o[0] = gx + Math.round(a * cell);
            o[2] = gx + Math.round((a + len[i]) * cell);
            o[1] = gy + (N - 1 - col[i]) * cell;
            o[3] = o[1] + cell;
        }
    }

    private final int[] r4 = new int[4];

    private void crate(Px f, int i) {
        rectOf(i, r4);
        int x0 = r4[0] + 2, y0 = r4[1] + 2, x1 = r4[2] - 2, y1 = r4[3] - 2;
        boolean lifted = i == held, tall = y1 - y0 > x1 - x0;
        int body = len[i] == 3 ? WOOD_LONG : WOOD;
        int sh = lifted ? 4 : 2;
        f.rect(x0 + sh, y0 + sh, x1 + sh, y1 + sh, 0xFF55534F);
        f.rect(x0, y0, x1, y1, WOOD_DARK);
        f.rect(x0 + 2, y0 + 2, x1 - 2, y1 - 2, body);
        // the planks along it, a seam across between cells
        if (tall) {
            for (int x = x0 + 6; x < x1 - 3; x += 6) f.rect(x, y0 + 2, x + 1, y1 - 2, WOOD_DARK);
            for (int k = 1; k < len[i]; k++) f.rect(x0 + 2, y0 + k * cell - 2, x1 - 2, y0 + k * cell - 1, WOOD_DARK);
        } else {
            for (int y = y0 + 6; y < y1 - 3; y += 6) f.rect(x0 + 2, y, x1 - 2, y + 1, WOOD_DARK);
            for (int k = 1; k < len[i]; k++) f.rect(x0 + k * cell - 2, y0 + 2, x0 + k * cell - 1, y1 - 2, WOOD_DARK);
        }
        f.rect(x0 + 2, y0 + 2, x1 - 2, y0 + 3, WOOD_LIGHT);
        // the iron at its corners
        for (int[] c : new int[][]{{x0, y0}, {x1 - 5, y0}, {x0, y1 - 5}, {x1 - 5, y1 - 5}}) {
            f.rect(c[0], c[1], c[0] + 5, c[1] + 5, IRON);
            f.rect(c[0] + 2, c[1] + 2, c[0] + 3, c[1] + 3, RIVET);
        }
        if (lifted) {
            // the way it may go: amber arrows either end
            int cx = (x0 + x1) / 2, cy = (y0 + y1) / 2;
            if (tall) {
                f.rect(cx - 1, y0 - 7, cx + 1, y0 - 2, AMBER);
                f.rect(cx - 1, y1 + 2, cx + 1, y1 + 7, AMBER);
            } else {
                f.rect(x0 - 7, cy - 1, x0 - 2, cy + 1, AMBER);
                f.rect(x1 + 2, cy - 1, x1 + 7, cy + 1, AMBER);
            }
        }
    }

    private void runner(Px f) {
        float a = shown[0];
        float cx = gx + (ROW + 0.5f) * cell, cy = gy + (N - 0.5f - a) * cell;
        float r = cell * 0.3f;
        f.disc(cx + 2, cy + 2, r * 1.1f, 0xFF55534F);
        // from above: her shoulders and arms, the pack on her back, her head; the mallet at her side
        f.ellipse(cx, cy + r * 0.1f, r * 1.05f, r * 0.75f, 0xFFD9623E);
        f.rect((int) (cx - r * 0.45f), (int) (cy + r * 0.2f), (int) (cx + r * 0.45f), (int) (cy + r * 0.85f), 0xFF8A6A42);
        f.disc(cx, cy - r * 0.15f, r * 0.5f, 0xFF3A3A3E);
        f.disc(cx - r * 0.12f, cy - r * 0.3f, r * 0.18f, 0xFF6A6A72);
        f.rect((int) (cx + r * 0.95f), (int) (cy - r * 0.2f), (int) (cx + r * 1.35f), (int) (cy + r * 0.6f), WOOD);
        if (held == 0) f.disc(cx, cy - r - 4, 1.5f, CREAM);
    }

    /** A round button: the way back (an arrow to the left), a move back (an arrow round), past it (two arrows on). */
    private static void button(Px f, int x, int y, int kind) {
        f.disc(x, y, 14f, 0xFF4FE8EE);
        f.disc(x, y, 12.5f, 0xFF16242E);
        if (kind == 0) {
            f.rect(x - 6, y - 1, x + 6, y + 1, CREAM);
            for (int k = 0; k < 5; k++) f.rect(x - 6 + k, y - k, x - 4 + k, y + k + 1, CREAM);
        } else if (kind == 1) {
            for (int k = 0; k < 24; k++) {
                double ang = Math.PI * 0.25 + k * Math.PI * 1.5 / 24;
                f.disc(x + (float) Math.cos(ang) * 6f, y - (float) Math.sin(ang) * 6f, 1.1f, CREAM);
            }
            f.rect(x + 3, y - 7, x + 7, y - 3, CREAM);
        } else {
            for (int e = 0; e < 2; e++)
                for (int k = 0; k < 5; k++) f.rect(x - 6 + e * 6 + k, y - 5 + k, x - 4 + e * 6 + k, y + 5 - k, CREAM);
        }
    }

    // ---- for the desktop stand ----

    /** The fewest moves played at once: a search of every way the floor can go, then each step of the way found. */
    void standSolve() {
        java.util.HashMap<String, String> from = new java.util.HashMap<String, String>();
        java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<int[]>();
        int[] s0 = at.clone();
        from.put(java.util.Arrays.toString(s0), "");
        q.add(s0);
        int[] goal = null;
        while (!q.isEmpty()) {
            int[] s = q.poll();
            System.arraycopy(s, 0, at, 0, n);
            if (clear()) {
                goal = s;
                break;
            }
            for (int i = 0; i < n; i++)
                for (int d = -1; d <= 1; d += 2)
                    for (int p = s[i] + d; p >= 0 && p + len[i] <= N; p += d) {
                        int head = d < 0 ? p : p + len[i] - 1;
                        if (across[i] ? taken(row[i], head, i) : taken(head, col[i], i)) break;
                        int[] u = s.clone();
                        u[i] = p;
                        String key = java.util.Arrays.toString(u);
                        if (from.containsKey(key)) continue;
                        from.put(key, java.util.Arrays.toString(s));
                        q.add(u);
                    }
        }
        if (goal == null) {
            System.arraycopy(s0, 0, at, 0, n);
            return;
        }
        int steps = 0;
        for (String k = java.util.Arrays.toString(goal); !from.get(k).isEmpty(); k = from.get(k)) steps++;
        System.arraycopy(goal, 0, at, 0, n);
        for (int i = 0; i < n; i++) shown[i] = at[i];
        moves = steps;
        outT = 0f;
    }
}
