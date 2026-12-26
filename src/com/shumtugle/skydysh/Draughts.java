package com.shumtugle.skydysh;

import java.util.ArrayList;
import java.util.Random;

/**
 * Russian draughts, the rules and one to play against. Eight by eight, on the dark squares;
 * twelve men a side, white first. A man steps forward and takes forward and back; one that
 * reaches the far row is a king, in the middle of taking too, and goes on taking as one. A king
 * goes and takes any way along its lines. To take is a must, and to the end of the line of it,
 * though any of the ways may be chosen, not the longest only; what is taken stays on the board
 * till the move is over, and is not leapt twice. A king that may go on taking from some of the
 * squares behind the one it took stops on one of those. Who cannot move has lost. A draw: the same
 * position a third time, or fifteen moves of each with kings only and nothing taken.
 *
 * The dark squares are numbered from white's left near corner along the rows, four to a row.
 */
final class Draughts {
    static final int MAN = 1, KING = 2;
    /** White's are above nought, black's below. */
    final byte[] at = new byte[32];
    boolean white = true;
    /** The moves on end with kings only and nothing taken, both sides' counted. */
    int quiet;

    // from a square, one step: up left, up right, down left, down right (up is away from white); -1 off the board
    private static final int[][] STEP = new int[32][4];

    static {
        for (int s = 0; s < 32; s++)
            for (int k = 0; k < 4; k++) {
                int r = row(s) + (k < 2 ? 1 : -1), c = col(s) + (k % 2 == 0 ? -1 : 1);
                STEP[s][k] = r < 0 || r > 7 || c < 0 || c > 7 ? -1 : square(r, c);
            }
    }

    /** The row of a square, from white's side, and its column, from white's left. */
    static int row(int s) {
        return s >> 2;
    }

    static int col(int s) {
        return (s & 3) * 2 + (s >> 2 & 1);
    }

    /** The dark square at a row and a column; -1 for a light one. */
    static int square(int r, int c) {
        return (r + c) % 2 != 0 ? -1 : r * 4 + c / 2;
    }

    /** One move: the squares it goes by, from the first to the last; what it takes, a bit to a square. */
    static final class Move {
        final int[] way;
        final int taken;

        Move(int[] way, int taken) {
            this.way = way;
            this.taken = taken;
        }

        int from() {
            return way[0];
        }

        int to() {
            return way[way.length - 1];
        }
    }

    Draughts() {
        for (int s = 0; s < 12; s++) {
            at[s] = MAN;
            at[31 - s] = -MAN;
        }
    }

    Draughts(Draughts o) {
        System.arraycopy(o.at, 0, at, 0, 32);
        white = o.white;
        quiet = o.quiet;
    }

    // ---- the moves ----

    /** Every move there is for the side whose turn it is; the taking ones only, if there are any. */
    ArrayList<Move> moves() {
        ArrayList<Move> out = new ArrayList<Move>();
        int side = white ? 1 : -1;
        int[] way = new int[16];
        for (int s = 0; s < 32; s++) {
            int p = at[s] * side;
            if (p <= 0) continue;
            byte was = at[s];
            at[s] = 0;
            way[0] = s;
            take(out, way, 1, 0, p == KING, side);
            at[s] = was;
        }
        if (!out.isEmpty()) return out;
        for (int s = 0; s < 32; s++) {
            int p = at[s] * side;
            if (p <= 0) continue;
            for (int k = 0; k < 4; k++) {
                if (p == MAN && k < 2 != white) continue;
                for (int t = STEP[s][k]; t >= 0 && at[t] == 0; t = p == KING ? STEP[t][k] : -1) out.add(new Move(new int[] {s, t}, 0));
            }
        }
        return out;
    }

    /** On from where the way has come to, all that can be taken; a way with nothing more to take is a move. */
    private boolean take(ArrayList<Move> out, int[] way, int n, int taken, boolean king, int side) {
        boolean any = false;
        int s = way[n - 1];
        for (int k = 0; k < 4; k++) {
            int e = STEP[s][k];
            if (king) while (e >= 0 && at[e] == 0) e = STEP[e][k];
            if (e < 0 || at[e] * side >= 0 || (taken >> e & 1) != 0) continue;
            int t = STEP[e][k];
            if (t < 0 || at[t] != 0) continue;
            any = true;
            if (out == null) return true;
            int now = taken | 1 << e;
            if (!king) {
                way[n] = t;
                boolean crowned = row(t) == (side > 0 ? 7 : 0);
                if (!take(out, way, n + 1, now, crowned, side)) add(out, way, n + 1, now);
                continue;
            }
            // behind what it took, a king stops where it can go on taking, if it can from any
            boolean on = false;
            for (int q = t; q >= 0 && at[q] == 0; q = STEP[q][k]) {
                way[n] = q;
                on |= take(null, way, n + 1, now, true, side);
            }
            for (int q = t; q >= 0 && at[q] == 0; q = STEP[q][k]) {
                way[n] = q;
                if (on) take(out, way, n + 1, now, true, side);
                else add(out, way, n + 1, now);
            }
        }
        return any;
    }

    private static void add(ArrayList<Move> out, int[] way, int n, int taken) {
        int[] w = new int[n];
        System.arraycopy(way, 0, w, 0, n);
        out.add(new Move(w, taken));
    }

    /** The move made, the turn the other side's. */
    void make(Move m) {
        byte p = at[m.from()];
        at[m.from()] = 0;
        boolean man = p == MAN || p == -MAN;
        for (int q : m.way) if (row(q) == (p > 0 ? 7 : 0)) p = (byte) (p > 0 ? KING : -KING);
        at[m.to()] = p;
        for (int s = 0; s < 32; s++) if ((m.taken >> s & 1) != 0) at[s] = 0;
        quiet = man || m.taken != 0 ? 0 : quiet + 1;
        white = !white;
    }

    /** The position in three numbers' worth of digits: told from any other, whose turn it is too. */
    String key() {
        StringBuilder b = new StringBuilder(33);
        for (int s = 0; s < 32; s++) b.append((char) ('c' + at[s]));
        return b.append(white ? 'w' : 'b').toString();
    }

    /** How many of a side's are on the board. */
    int count(boolean ofWhite) {
        int n = 0;
        for (int s = 0; s < 32; s++) if (ofWhite ? at[s] > 0 : at[s] < 0) n++;
        return n;
    }

    // ---- one to play against ----

    private static final int WIN = 100000;
    private static final int TOO_LONG = 400000;
    private int seen;

    /**
     * The move one who looks so many moves ahead would make, and who misjudges what comes by up to
     * so much (a man is worth a hundred): more ahead and less wide of it, the better the player.
     */
    static Move choose(Draughts now, int ahead, int wide, long seed) {
        Draughts g = new Draughts(now);
        ArrayList<Move> all = g.moves();
        if (all.isEmpty()) return null;
        if (all.size() == 1) return all.get(0);
        Random rnd = new Random(seed);
        // in no order of its own, so that of two as good either may be played
        java.util.Collections.shuffle(all, rnd);
        Move best = all.get(0);
        for (int deep = Math.min(2, ahead); deep <= ahead && g.seen < TOO_LONG; deep++) {
            int top = -WIN * 2;
            Move now1 = null;
            Random off = new Random(seed ^ 0x5DEECE66DL);
            for (Move m : all) {
                int err = wide > 0 ? off.nextInt(2 * wide + 1) - wide : 0;
                Draughts n = new Draughts(g);
                n.make(m);
                int v = err - n.search(deep - 1, -WIN * 2, wide > 0 ? WIN * 2 : -top, g);
                if (v > top) {
                    top = v;
                    now1 = m;
                }
                if (g.seen >= TOO_LONG) break;
            }
            if (now1 != null && (g.seen < TOO_LONG || deep <= 2)) {
                best = now1;
                // the best so far looked at first the next time
                all.remove(now1);
                all.add(0, now1);
            }
        }
        return best;
    }

    /** What the position is worth to the side whose turn it is, so many moves on; never stopped while there is taking to be done. */
    private int search(int deep, int low, int high, Draughts root) {
        root.seen++;
        if (quiet >= 30) return 0;
        ArrayList<Move> all = moves();
        if (all.isEmpty()) return -WIN - deep;
        if (deep <= 0 && all.get(0).taken == 0 || root.seen >= TOO_LONG) return worth();
        int best = -WIN * 2;
        for (Move m : all) {
            Draughts n = new Draughts(this);
            n.make(m);
            int v = -n.search(deep - 1, -high, -Math.max(low, best), root);
            if (v > best) best = v;
            if (best >= high) break;
        }
        return best;
    }

    /** The men and kings, how far on the men are, who holds the middle, the back row kept. */
    private int worth() {
        int v = 0, men = 0;
        for (int s = 0; s < 32; s++) {
            int p = at[s];
            if (p == 0) continue;
            men++;
            int side = p > 0 ? 1 : -1, r = side > 0 ? row(s) : 7 - row(s), c = col(s);
            if (p == KING || p == -KING) {
                v += side * (300 + (row(s) == c ? 20 : 0));
                continue;
            }
            int m = 100 + r * 3 + (r >= 5 ? (r - 4) * 6 : 0);
            if (c >= 2 && c <= 5 && r >= 2 && r <= 5) m += 6;
            if (r == 0) m += 8;
            if (c == 0 || c == 7) m -= 3;
            v += side * m;
        }
        return white ? v : -v;
    }

    /** For the desktop stand: how many positions so many moves on. */
    long perft(int deep) {
        ArrayList<Move> all = moves();
        java.util.HashSet<String> told = new java.util.HashSet<String>();
        long n = 0;
        for (Move m : all) {
            // two ways round to the same end are one move
            if (!told.add(m.from() + " " + m.to() + " " + m.taken)) continue;
            if (deep == 1) {
                n++;
                continue;
            }
            Draughts g = new Draughts(this);
            g.make(m);
            n += g.perft(deep - 1);
        }
        return n;
    }
}
