package com.shumtugle.skydysh;

import java.util.Random;

/**
 * The box of a set of lights opened up: a board of sockets, and on it pairs of terminals, red,
 * amber and green (on the harder boards blue and violet too). Each pair is to be joined by a wire
 * of its colour, drawn with a finger from one terminal through the sockets to the other; no two
 * wires through one socket. The sockets need not all be used, but on the hardest boards they must,
 * and the box says so under the board; the sockets left empty blink once every wire is joined.
 * Joined, a wire lights its lamp at the top of the box; all of them, and the lights work again.
 *
 * Drawing: down on a terminal starts its wire afresh from there; down on a wire goes on from that
 * socket. Moved into the next socket, the wire goes on into it; back into its own, it is taken back
 * there; into another's, that one is cut where it was gone into. At its other terminal it is done.
 *
 * Each board is new: one path is laid through every socket of the board (a snake, then bent at
 * random many times, keeping it one path through all), and cut into as many pieces as there are
 * colours: the ends of each piece are a pair. So there is always a way, using every socket, and
 * the board does not come twice.
 */
final class Wires {
    /** The first board's side and colours; the largest of each a board may have. */
    static final int N = 5, COLOURS = 3, MOST_N = 7, MOST_COLOURS = 5;
    static final int[] LIVE = {0xFFE8463A, 0xFFF2B43A, 0xFF3FD27A, 0xFF3E9BF0, 0xFFB866F0};
    static final int STEEL = Panel.STEEL, STEEL_DARK = Panel.STEEL_DARK, STEEL_LIGHT = Panel.STEEL_LIGHT, BACK = Panel.BACK,
            INK = Panel.INK, PAPER = Panel.PAPER;
    /** After the last wire is joined, the box is shut so long after. */
    static final float SHUT_AFTER = 2.2f;

    // each colour's two terminals (socket numbers); each colour's wire as it is drawn, socket by socket
    private final int[] endA = new int[MOST_COLOURS], endB = new int[MOST_COLOURS];
    private final int[][] wire = new int[MOST_COLOURS][MOST_N * MOST_N];
    private final int[] len = new int[MOST_COLOURS];
    private final boolean[] joined = new boolean[MOST_COLOURS];
    /** This board's side, its colours; whether every socket must be used. */
    final int n, colours;
    final boolean fill;
    // the path the board was made from, and where it was cut (for the stand to lay it as made)
    private final int[] path, cut;
    // the colour drawn now, by the finger down; -1 if none
    private int drawing = -1;
    private float t, doneAt = -1f;
    /** Left unmended, by the way back. */
    boolean left;

    Wires(long seed) {
        this(seed, N, COLOURS, false);
    }

    Wires(long seed, int side, int colourCount, boolean everySocket) {
        n = Math.max(3, Math.min(MOST_N, side));
        colours = Math.max(2, Math.min(MOST_COLOURS, colourCount));
        fill = everySocket;
        Random rnd = new Random(seed);
        int total = n * n;
        path = new int[total];
        // a snake through every socket, row by row
        for (int r = 0, k = 0; r < n; r++)
            for (int c = 0; c < n; c++) path[k++] = r * n + (r % 2 == 0 ? c : n - 1 - c);
        // bent many times: from one end a step to a neighbour along the path, and the part after it turned back
        for (int it = 0; it < 24 * total; it++) backbite(path, n, rnd);
        // cut into a piece a colour, none shorter than the shortest (five on the first board)
        int least = Math.max(3, total / (colours + 2));
        int[] piece = new int[colours];
        for (int k = 0; k < colours; k++) piece[k] = least;
        for (int more = total - least * colours; more > 0; more--) piece[rnd.nextInt(colours)]++;
        cut = new int[colours + 1];
        for (int k = 0; k < colours; k++) {
            cut[k + 1] = cut[k] + piece[k];
            endA[k] = path[cut[k]];
            endB[k] = path[cut[k + 1] - 1];
        }
    }

    /** One bend of the path through every socket: one end goes over to a neighbour of it, and the loop so made is undone. */
    private static void backbite(int[] path, int side, Random rnd) {
        int n = path.length;
        if (rnd.nextBoolean()) reverse(path, 0, n - 1);
        int end = path[n - 1], r = end / side, c = end % side;
        int[][] steps = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};
        int[] s = steps[rnd.nextInt(4)];
        int nr = r + s[0], nc = c + s[1];
        if (nr < 0 || nc < 0 || nr >= side || nc >= side) return;
        int to = nr * side + nc, at = -1;
        for (int k = 0; k < n; k++) if (path[k] == to) at = k;
        if (at < 0 || at >= n - 2) return;
        // the end joined to the neighbour: the part after the neighbour turned back
        reverse(path, at + 1, n - 1);
    }

    private static void reverse(int[] a, int i, int j) {
        while (i < j) {
            int x = a[i];
            a[i++] = a[j];
            a[j--] = x;
        }
    }

    void update(float dt) {
        t += dt;
    }

    /** Whether every wire is joined (and, where the board asks it, every socket used). */
    boolean whole() {
        return joinedAll() && (!fill || used() == n * n);
    }

    private boolean joinedAll() {
        for (int k = 0; k < colours; k++)
            if (!joined[k]) return false;
        return true;
    }

    /** How many sockets the wires go through now. */
    private int used() {
        int u = 0;
        for (int k = 0; k < colours; k++) u += len[k];
        return u;
    }

    /** Whether the lights have come on long enough for the box to be shut. */
    boolean shut() {
        return doneAt >= 0f && t - doneAt > SHUT_AFTER;
    }

    // ---- what is where ----

    /** Which colour's terminal socket i is, or -1. */
    private int terminal(int i) {
        for (int k = 0; k < colours; k++) if (endA[k] == i || endB[k] == i) return k;
        return -1;
    }

    /** Which colour's wire goes through socket i, and where along it (into at[0], at[1]); false if none. */
    private boolean onWire(int i, int[] at) {
        for (int k = 0; k < colours; k++)
            for (int q = 0; q < len[k]; q++)
                if (wire[k][q] == i) {
                    at[0] = k;
                    at[1] = q;
                    return true;
                }
        return false;
    }

    private final int[] found = new int[2];

    // ---- the touch ----
    private int gx, gy, cell, backX, backY, skipX = -100, skipY;
    /** Gone past, not mended by hand. */
    boolean skipped;

    /** A finger down, moved or lifted at (x, y) over the frame: World.DOWN, MOVE or UP. */
    void touch(int type, float x, float y, World.Host host) {
        if (doneAt >= 0f) return;
        if (type == World.DOWN && Math.abs(x - backX) < 18 && Math.abs(y - backY) < 18) {
            left = true;
            return;
        }
        if (type == World.DOWN && Math.abs(x - skipX) < Panel.SKIP_NEAR && Math.abs(y - skipY) < Panel.SKIP_NEAR) {
            skipped = true;
            doneAt = t;
            host.sound(Synth.LATCH, 0.4f, 1.2f);
            return;
        }
        if (type == World.UP) {
            drawing = -1;
            return;
        }
        int c = (int) Math.floor((x - gx) / (float) cell), r = (int) Math.floor((y - gy) / (float) cell);
        if (c < 0 || r < 0 || c >= n || r >= n) return;
        int i = r * n + c;
        if (type == World.DOWN) {
            int term = terminal(i);
            if (term >= 0) {
                // from a terminal: its wire afresh from there
                len[term] = 1;
                wire[term][0] = i;
                joined[term] = false;
                drawing = term;
                host.sound(Synth.TOCK, 0.35f, 1.2f);
            } else if (onWire(i, found)) {
                // from a wire: on from that socket
                len[found[0]] = found[1] + 1;
                joined[found[0]] = false;
                drawing = found[0];
            }
            return;
        }
        if (drawing < 0 || joined[drawing]) return;
        int k = drawing, head = wire[k][len[k] - 1];
        if (i == head) return;
        // only into the next socket over, up, down or across
        int hr = head / n, hc = head % n;
        if (Math.abs(hr - r) + Math.abs(hc - c) != 1) return;
        // back into its own: taken back there
        for (int q = 0; q < len[k] - 1; q++)
            if (wire[k][q] == i) {
                len[k] = q + 1;
                return;
            }
        int term = terminal(i);
        if (term >= 0 && term != k) return;
        // into another's wire: that one cut where it was gone into
        if (onWire(i, found) && found[0] != k) {
            len[found[0]] = found[1];
            joined[found[0]] = false;
        }
        wire[k][len[k]++] = i;
        host.sound(Synth.TOCK, 0.2f, 1.5f + 0.05f * len[k]);
        if (term == k) {
            // at its other terminal: joined, its lamp lit
            joined[k] = true;
            drawing = -1;
            host.sound(Synth.CHIME, 0.35f, 1.1f + 0.2f * k);
            host.buzz(20);
        }
        if (whole() && doneAt < 0f) {
            doneAt = t;
            host.sound(Synth.HUM, 0.4f, 1f);
            host.buzz(80);
        }
    }

    /** For the desktop stand: every wire laid as the board was made, and done. */
    void standSolve() {
        standLay(colours);
    }

    /** For the desktop stand: the first k colours' wires laid as the board was made, the rest only at their terminal. */
    void standLay(int k) {
        for (int c = 0; c < colours; c++) {
            if (c < k) {
                len[c] = cut[c + 1] - cut[c];
                System.arraycopy(path, cut[c], wire[c], 0, len[c]);
            } else {
                len[c] = 1;
                wire[c][0] = endA[c];
            }
            joined[c] = c < k;
        }
        if (whole()) doneAt = t;
    }

    // ---- the box over the frame ----
    // the box's own look: a steel frame gone rusty at its edges, screwed at its corners; a brass plate
    // with its name; a recess with three lenses in bronze rings; the board of dark tiles; wires as
    // rounded tubes; the terminals, a ring of the colour round a brass knob
    static final int FRAME = 0xFF34363A, FRAME_EDGE = 0xFF24262A, FRAME_LIGHT = 0xFF4A4D52, RUST = 0xFF8A4E2C,
            BRASS = 0xFFD9C79C, BRASS_DARK = 0xFF8E7A50, BRONZE = 0xFF5A4A36, BRONZE_LIGHT = 0xFF8A7454, TILE = 0xFF202226,
            TILE_LIGHT = 0xFF2C2F33, TILE_DARK = 0xFF15171A, KNOB = 0xFFC9A55A, KNOB_LIGHT = 0xFFF2DDA0, CREAM = 0xFFF0E6CC,
            WORKS = 0xFF46D27E;
    // the lenses: unlit, dark glass with a breath of its colour; lit, the colour bright, a pale heart
    static final int[] LENS_OFF = {0xFF2A1513, 0xFF2A2212, 0xFF102419, 0xFF111D2C, 0xFF22132C};
    /** Once done, the lamps go round as a set of lights does: so long each. */
    static final float CYCLE = 0.28f;

    /** The open box over the whole frame: its steel, the three lamps at its top, the board with its wires. */
    void draw(Px f, String label, String works) {
        draw(f, label, works, null);
    }

    /** The same, with the board's rule under it when every socket must be used. */
    void draw(Px f, String label, String works, String rule) {
        int w = f.w, h = f.h;
        f.rect(0, 0, w, h, BACK);
        int margin = 14, side = w - 2 * margin;
        int boxY = Math.max(110, (h - side) / 2 + 30);
        int x0 = margin - 8, x1 = w - margin + 8, y0 = boxY - 88, y1 = boxY + side + 22;
        // the frame: its edge, its face, a lighter bevel along the top and left, rust worn in at the edges
        f.rect(x0, y0, x1, y1, FRAME_EDGE);
        f.rect(x0 + 2, y0 + 2, x1 - 2, y1 - 2, FRAME);
        f.rect(x0 + 2, y0 + 2, x1 - 2, y0 + 3, FRAME_LIGHT);
        f.rect(x0 + 2, y0 + 2, x0 + 3, y1 - 2, FRAME_LIGHT);
        for (int k = 0; k < 22; k++) {
            int a = (k * 37 + 11) % 97, e = k % 4;
            int rx = e == 0 ? x0 + 2 + a % 3 : e == 1 ? x1 - 4 - a % 3 : x0 + 6 + (a * 7) % (x1 - x0 - 12);
            int ry = e == 2 ? y0 + 2 + a % 3 : e == 3 ? y1 - 4 - a % 3 : y0 + 6 + (a * 11) % (y1 - y0 - 12);
            f.rect(rx, ry, rx + 2 + a % 3, ry + 1 + a % 2, RUST);
        }
        // the screws at its corners: a head with a cross cut in it
        for (int k = 0; k < 4; k++) {
            int sx = k % 2 == 0 ? x0 + 10 : x1 - 10, sy = k < 2 ? y0 + 10 : y1 - 10;
            f.disc(sx, sy, 4.2f, FRAME_EDGE);
            f.disc(sx, sy, 3.4f, BRONZE_LIGHT);
            f.rect(sx - 2, sy, sx + 3, sy + 1, FRAME_EDGE);
            f.rect(sx, sy - 2, sx + 1, sy + 3, FRAME_EDGE);
        }
        // the plate: brass, two rivets, the name; once all is joined, what it says now
        boolean done = doneAt >= 0f;
        String plate = done ? works : label;
        int pw = Math.max(110, PixelFont.width(plate, 2) + 30), py0 = boxY - 80, py1 = boxY - 62;
        f.rect(w / 2 - pw / 2 - 1, py0 - 1, w / 2 + pw / 2 + 1, py1 + 1, BRASS_DARK);
        f.rect(w / 2 - pw / 2, py0, w / 2 + pw / 2, py1, done ? WORKS : BRASS);
        f.disc(w / 2 - pw / 2 + 6, (py0 + py1) / 2, 1.8f, BRASS_DARK);
        f.disc(w / 2 + pw / 2 - 6, (py0 + py1) / 2, 1.8f, BRASS_DARK);
        PixelFont.draw(f, plate, w / 2 - PixelFont.width(plate, 2) / 2, py0 + 2, 2, INK);
        // the lamps in their recess: each lit as its wire is joined; once done, round as a set of lights goes
        // more lamps, closer and smaller
        float rs = colours <= 3 ? 1f : 0.74f;
        int sp = colours <= 3 ? 36 : 27, hy = boxY - 32, reach = sp * (colours - 1) / 2 + Math.round(28 * rs);
        f.rect(w / 2 - reach - 2, hy - 20, w / 2 + reach + 2, hy + 20, FRAME_EDGE);
        f.rect(w / 2 - reach, hy - 18, w / 2 + reach, hy + 18, 0xFF1A1B1E);
        int lit = done ? ((int) ((t - doneAt) / CYCLE)) % colours : -1;
        for (int k = 0; k < colours; k++) {
            float lx = w / 2 - sp * (colours - 1) / 2f + k * sp;
            boolean on = done ? k == lit || t - doneAt < CYCLE * 0.5f : joined[k];
            if (on) {
                f.disc(lx, hy, 18f * rs, Px.mix(LIVE[k], 0xFF1A1B1E, 0.72f));
                f.disc(lx, hy, 16f * rs, Px.mix(LIVE[k], 0xFF1A1B1E, 0.5f));
            }
            f.disc(lx, hy, 14f * rs, BRONZE);
            f.disc(lx, hy, 12.5f * rs, BRONZE_LIGHT);
            for (int q = 0; q < 4; q++) {
                double a = Math.PI / 4 + q * Math.PI / 2;
                f.disc(lx + (float) Math.cos(a) * 13.2f * rs, hy + (float) Math.sin(a) * 13.2f * rs, 1.2f, FRAME_EDGE);
            }
            f.disc(lx, hy, 11f * rs, 0xFF0C0E10);
            f.disc(lx, hy, 10f * rs, on ? LIVE[k] : LENS_OFF[k]);
            if (on) {
                f.disc(lx, hy, 5.5f * rs, Px.mix(LIVE[k], 0xFFFFFFFF, 0.45f));
                f.disc(lx - 3 * rs, hy - 4 * rs, 2f * rs, 0xFFFFFFFF);
            } else f.disc(lx - 3 * rs, hy - 4 * rs, 1.5f * rs, Px.mix(LENS_OFF[k], 0xFFFFFFFF, 0.15f));
        }
        // the board: an inset frame, tiles with a lighter top edge and a darker foot, a dot in each
        cell = side / n;
        gx = (w - cell * n) / 2;
        gy = boxY;
        f.rect(gx - 4, gy - 4, gx + cell * n + 4, gy + cell * n + 4, FRAME_EDGE);
        f.rect(gx - 2, gy - 2, gx + cell * n + 2, gy + cell * n + 2, TILE_DARK);
        // every wire joined but sockets left empty, where all must be used: the empty ones blink
        boolean blink = fill && !done && joinedAll() && (t % 0.8f) < 0.4f;
        for (int r = 0; r < n; r++)
            for (int c = 0; c < n; c++) {
                int tx = gx + c * cell, ty = gy + r * cell;
                f.rect(tx + 1, ty + 1, tx + cell - 1, ty + cell - 1, TILE);
                f.rect(tx + 1, ty + 1, tx + cell - 1, ty + 2, TILE_LIGHT);
                f.rect(tx + 1, ty + cell - 2, tx + cell - 1, ty + cell - 1, TILE_DARK);
                boolean empty = blink && !onWire(r * n + c, found);
                f.disc(tx + cell / 2, ty + cell / 2, empty ? 3.2f : 1.8f, empty ? LIVE[1] : 0xFF3A3E44);
            }
        // the wires: a dark edge, the colour, a light stripe along it; dimmer till joined
        int thick = Math.max(4, cell / 6);
        for (int pass = 0; pass < 3; pass++)
            for (int k = 0; k < colours; k++) {
                int base = joined[k] ? LIVE[k] : Px.mix(LIVE[k], TILE, 0.4f);
                int col = pass == 0 ? Px.mix(base, 0xFF000000, 0.55f) : pass == 1 ? base : Px.mix(base, 0xFFFFFFFF, 0.35f);
                int tk = pass == 0 ? thick + 1 : pass == 1 ? thick : Math.max(1, thick / 3);
                int off = pass == 2 ? -thick / 2 : 0;
                for (int q = 0; q < len[k]; q++) {
                    int i = wire[k][q], cx = gx + (i % n) * cell + cell / 2, cy = gy + (i / n) * cell + cell / 2;
                    f.disc(cx + off, cy + off, tk, col);
                    if (q > 0) {
                        int j = wire[k][q - 1], px = gx + (j % n) * cell + cell / 2, py = gy + (j / n) * cell + cell / 2;
                        f.rect(Math.min(cx, px) - tk + off, Math.min(cy, py) - tk + off, Math.max(cx, px) + tk + off, Math.max(cy, py) + tk + off, col);
                    }
                }
            }
        // the terminals: a dark ring, a ring of the colour, a brass knob with a light on it
        for (int k = 0; k < colours; k++)
            for (int e = 0; e < 2; e++) {
                int i = e == 0 ? endA[k] : endB[k], cx = gx + (i % n) * cell + cell / 2, cy = gy + (i / n) * cell + cell / 2;
                f.disc(cx, cy, cell * 0.32f, FRAME_EDGE);
                f.disc(cx, cy, cell * 0.28f, LIVE[k]);
                f.disc(cx, cy, cell * 0.17f, BRASS_DARK);
                f.disc(cx, cy, cell * 0.15f, KNOB);
                f.disc(cx - cell * 0.04f, cy - cell * 0.05f, cell * 0.06f, KNOB_LIGHT);
            }
        // the rule, where every socket must be used: under the board, in the frame's foot
        if (fill && rule != null) PixelFont.draw(f, rule, w / 2 - PixelFont.width(rule, 1) / 2, gy + cell * n + 9, 1, done ? WORKS : CREAM);
        // the way back, high on the left: a dark button in a bronze ring, a cream arrow
        backX = margin + 10;
        backY = Math.max(12, boxY - 108);
        skipX = w - margin - 14;
        skipY = backY;
        Panel.skipButton(f, skipX, skipY);
        f.disc(backX, backY, 12f, BRONZE);
        f.disc(backX, backY, 10f, 0xFF1E2024);
        f.rect(backX - 5, backY - 1, backX + 6, backY + 1, CREAM);
        for (int q = 0; q < 4; q++) {
            f.rect(backX - 5 + q, backY - 1 - q, backX - 3 + q, backY - q, CREAM);
            f.rect(backX - 5 + q, backY + q, backX - 3 + q, backY + 1 + q, CREAM);
        }
    }
}
