package com.shumtugle.skydysh;

import java.util.Random;

/**
 * Chess: the rules whole (castling, a pawn taken in passing, a pawn made a queen, a rook, a bishop
 * or a knight, stalemate, fifty moves, three times the same, too little left to mate), whether a
 * mate can be forced in so many moves, and a player of so many strengths.
 *
 * A square is its file and its rank, 0..7 each, as rank * 16 + file, so that a step off the board
 * shows at once (sq & 0x88). A move is from | to << 8 | what a pawn becomes << 16.
 */
final class Chess {
    static final int PAWN = 1, KNIGHT = 2, BISHOP = 3, ROOK = 4, QUEEN = 5, KING = 6;
    /** What stands on each square: more than nothing white's, less black's. */
    final byte[] at = new byte[128];
    /** Whose move it is; who may still castle (1 2 white's short, long; 4 8 black's); the square a pawn has just gone over, or -1; half moves since one was taken or a pawn moved. */
    boolean white = true;
    int castle, over = -1, quiet;
    private final int[] king = new int[2];
    long key;

    private static final int[] KNIGHTS = {33, 31, 18, 14, -33, -31, -18, -14}, ROUND = {1, -1, 16, -16, 17, 15, -17, -15};
    private static final long[] SALT = new long[13 * 128 + 16 + 129];

    static {
        Random r = new Random(0x51AB5L);
        for (int k = 0; k < SALT.length; k++) SALT[k] = r.nextLong();
    }

    Chess() {
        this("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq -");
    }

    /** A position written as is the custom: the ranks from the eighth down, whose move, who may castle, the square gone over. */
    Chess(String s) {
        String[] f = s.split(" ");
        int r = 7, c = 0;
        for (char ch : f[0].toCharArray()) {
            if (ch == '/') {
                r--;
                c = 0;
            } else if (ch <= '8') c += ch - '0';
            else {
                int p = "pnbrqk".indexOf(Character.toLowerCase(ch)) + 1;
                at[r * 16 + c++] = (byte) (ch < 'a' ? p : -p);
            }
        }
        white = f[1].equals("w");
        for (int k = 0; k < 4; k++) if (f[2].indexOf("KQkq".charAt(k)) >= 0) castle |= 1 << k;
        over = f[3].equals("-") ? -1 : square(f[3]);
        whole();
    }

    Chess(Chess o) {
        copy(o);
    }

    void copy(Chess o) {
        System.arraycopy(o.at, 0, at, 0, 128);
        white = o.white;
        castle = o.castle;
        over = o.over;
        quiet = o.quiet;
        king[0] = o.king[0];
        king[1] = o.king[1];
        key = o.key;
    }

    /** The kings found and the key made anew, after the board has been set by hand. */
    void whole() {
        key = white ? 0 : SALT[SALT.length - 1];
        for (int s = 0; s < 128; s++) {
            if ((s & 0x88) != 0 || at[s] == 0) continue;
            if (at[s] == KING) king[0] = s;
            if (at[s] == -KING) king[1] = s;
            key ^= salt(at[s], s);
        }
        key ^= SALT[13 * 128 + castle] ^ (over >= 0 ? SALT[13 * 128 + 16 + over] : 0);
    }

    private static long salt(int p, int s) {
        return SALT[(p + 6) * 128 + s];
    }

    static int square(String s) {
        return (s.charAt(1) - '1') * 16 + s.charAt(0) - 'a';
    }

    static String name(int s) {
        return "" + (char) ('a' + (s & 7)) + (char) ('1' + (s >> 4));
    }

    static String write(int m) {
        return name(m & 255) + name(m >> 8 & 255) + (m >> 16 > 0 ? "" + ".pnbrqk".charAt(m >> 16) : "");
    }

    /** The position written down. */
    String write() {
        StringBuilder b = new StringBuilder();
        for (int r = 7; r >= 0; r--) {
            int gap = 0;
            for (int c = 0; c < 8; c++) {
                int p = at[r * 16 + c];
                if (p == 0) {
                    gap++;
                    continue;
                }
                if (gap > 0) b.append(gap);
                gap = 0;
                char ch = ".pnbrqk".charAt(Math.abs(p));
                b.append(p > 0 ? Character.toUpperCase(ch) : ch);
            }
            if (gap > 0) b.append(gap);
            if (r > 0) b.append('/');
        }
        b.append(white ? " w " : " b ");
        if (castle == 0) b.append('-');
        for (int k = 0; k < 4; k++) if ((castle >> k & 1) != 0) b.append("KQkq".charAt(k));
        return b.append(' ').append(over < 0 ? "-" : name(over)).toString();
    }

    // ---- the rules ----

    /** Whether a square is looked at by one side's. */
    boolean seen(int s, boolean byWhite) {
        int e = byWhite ? 1 : -1;
        int p = byWhite ? -16 : 16;
        for (int k = -1; k <= 1; k += 2) {
            int f = s + p + k;
            if ((f & 0x88) == 0 && at[f] == e * PAWN) return true;
        }
        for (int k : KNIGHTS) {
            int f = s + k;
            if ((f & 0x88) == 0 && at[f] == e * KNIGHT) return true;
        }
        for (int k = 0; k < 8; k++) {
            int step = ROUND[k], f = s + step, line = k < 4 ? ROOK : BISHOP;
            if ((f & 0x88) == 0 && at[f] == e * KING) return true;
            while ((f & 0x88) == 0) {
                int q = at[f] * e;
                if (q != 0) {
                    if (q == line || q == QUEEN) return true;
                    break;
                }
                f += step;
            }
        }
        return false;
    }

    int king(boolean ofWhite) {
        return king[ofWhite ? 0 : 1];
    }

    /** The one to move is in check. */
    boolean check() {
        return seen(king(white), !white);
    }

    /** All its men could do, checks to its own king not yet looked at, into m from n on; takes: only what takes, or makes a queen. */
    private int all(int[] m, int n, boolean takes) {
        int e = white ? 1 : -1;
        for (int s = 0; s < 120; s++) {
            if ((s & 0x88) != 0) {
                s += 7;
                continue;
            }
            int p = at[s] * e;
            if (p <= 0) continue;
            if (p == PAWN) {
                int up = 16 * e, last = white ? 7 : 0, first = white ? 1 : 6, t = s + up;
                if (at[t] == 0 && (!takes || t >> 4 == last)) {
                    n = pawn(m, n, s, t, last);
                    if (!takes && s >> 4 == first && at[t + up] == 0) m[n++] = s | t + up << 8;
                }
                for (int k = -1; k <= 1; k += 2) {
                    int f = t + k;
                    if ((f & 0x88) != 0) continue;
                    if (at[f] * e < 0 || f == over) n = pawn(m, n, s, f, last);
                }
            } else if (p == KNIGHT || p == KING) {
                for (int k : p == KNIGHT ? KNIGHTS : ROUND) {
                    int f = s + k;
                    if ((f & 0x88) == 0 && at[f] * e <= 0 && (!takes || at[f] != 0)) m[n++] = s | f << 8;
                }
                if (p == KING && !takes && (castle & (white ? 3 : 12)) != 0 && !seen(s, !white)) {
                    int c = white ? castle : castle >> 2;
                    if ((c & 1) != 0 && at[s + 1] == 0 && at[s + 2] == 0 && !seen(s + 1, !white)) m[n++] = s | s + 2 << 8;
                    if ((c & 2) != 0 && at[s - 1] == 0 && at[s - 2] == 0 && at[s - 3] == 0 && !seen(s - 1, !white)) m[n++] = s | s - 2 << 8;
                }
            } else {
                for (int k = p == BISHOP ? 4 : 0; k < (p == ROOK ? 4 : 8); k++) {
                    for (int f = s + ROUND[k]; (f & 0x88) == 0; f += ROUND[k]) {
                        if (at[f] * e > 0) break;
                        if (at[f] != 0 || !takes) m[n++] = s | f << 8;
                        if (at[f] != 0) break;
                    }
                }
            }
        }
        return n;
    }

    private static int pawn(int[] m, int n, int s, int t, int last) {
        if (t >> 4 != last) m[n++] = s | t << 8;
        else for (int p = QUEEN; p >= KNIGHT; p--) m[n++] = s | t << 8 | p << 16;
        return n;
    }

    /** What of the past a move back needs: what was taken, the rest of the state. */
    private long past(int taken) {
        return taken + 8 | castle << 4 | (long) (over + 1) << 8 | (long) quiet << 16;
    }

    /** A move made; gives what is needed to take it back. */
    long make(int m) {
        int s = m & 255, t = m >> 8 & 255, p = at[s], taken = at[t], e = white ? 1 : -1;
        long was = past(taken);
        key ^= salt(p, s) ^ SALT[13 * 128 + castle] ^ (over >= 0 ? SALT[13 * 128 + 16 + over] : 0) ^ SALT[SALT.length - 1];
        if (taken != 0) key ^= salt(taken, t);
        at[s] = 0;
        quiet = taken != 0 || p == e ? 0 : quiet + 1;
        if (p == e && t == over) {
            key ^= salt(-e, t - 16 * e);
            at[t - 16 * e] = 0;
        }
        over = p == e && t - s == 32 * e && beside(t, -e) ? s + 16 * e : -1;
        if (m >> 16 > 0) p = (m >> 16) * e;
        at[t] = (byte) p;
        key ^= salt(p, t);
        if (p == KING * e) {
            king[white ? 0 : 1] = t;
            if (t - s == 2) rook(t + 1, t - 1, e);
            else if (s - t == 2) rook(t - 2, t + 1, e);
        }
        castle &= keeps(s) & keeps(t);
        white = !white;
        key ^= SALT[13 * 128 + castle] ^ (over >= 0 ? SALT[13 * 128 + 16 + over] : 0);
        return was;
    }

    // a pawn gone two is taken in passing only by one that stands beside it
    private boolean beside(int t, int other) {
        return (t + 1 & 0x88) == 0 && at[t + 1] == other || (t - 1 & 0x88) == 0 && at[t - 1] == other;
    }

    private void rook(int from, int to, int e) {
        at[from] = 0;
        at[to] = (byte) (ROOK * e);
        key ^= salt(ROOK * e, from) ^ salt(ROOK * e, to);
    }

    private static int keeps(int s) {
        return s == 4 ? ~3 : s == 7 ? ~1 : s == 0 ? ~2 : s == 116 ? ~12 : s == 119 ? ~4 : s == 112 ? ~8 : ~0;
    }

    void back(int m, long was, long keyWas) {
        white = !white;
        int s = m & 255, t = m >> 8 & 255, p = at[t], e = white ? 1 : -1;
        over = (int) (was >> 8 & 255) - 1;
        castle = (int) (was >> 4 & 15);
        quiet = (int) (was >> 16);
        if (m >> 16 > 0) p = e;
        at[s] = (byte) p;
        at[t] = (byte) ((was & 15) - 8);
        if (p == e && t == over) at[t - 16 * e] = (byte) -e;
        if (p == KING * e) {
            king[white ? 0 : 1] = s;
            if (t - s == 2) {
                at[t - 1] = 0;
                at[t + 1] = (byte) (ROOK * e);
            } else if (s - t == 2) {
                at[t + 1] = 0;
                at[t - 2] = (byte) (ROOK * e);
            }
        }
        key = keyWas;
    }

    /** The one who has just moved has left its king to be taken. */
    boolean left() {
        return seen(king(!white), white);
    }

    /** All the moves there are now. */
    int[] moves() {
        int[] m = new int[256];
        int n = all(m, 0, false), k = 0;
        long kw = key;
        for (int i = 0; i < n; i++) {
            long was = make(m[i]);
            if (!left()) m[k++] = m[i];
            back(m[i], was, kw);
        }
        return java.util.Arrays.copyOf(m, k);
    }

    long count(int deep) {
        if (deep == 0) return 1;
        long n = 0, kw = key;
        for (int m : moves()) {
            long was = make(m);
            n += count(deep - 1);
            back(m, was, kw);
        }
        return n;
    }

    /** Neither has enough left to mate with: kings alone, or one knight or bishop between them, or bishops all on squares of one colour. */
    boolean bare() {
        int small = 0, light = 0, dark = 0;
        for (int s = 0; s < 120; s++) {
            if ((s & 0x88) != 0) continue;
            int p = Math.abs(at[s]);
            if (p == PAWN || p == ROOK || p == QUEEN) return false;
            if (p == KNIGHT) small++;
            if (p == BISHOP) {
                if (((s >> 4) + s & 1) == 0) dark++;
                else light++;
            }
        }
        return small + light + dark <= 1 || small == 0 && (light == 0 || dark == 0);
    }

    // ---- mates ----

    /** Nodes left to look at (less than nothing: no end). */
    long budget = -1;

    /** The one to move can force a mate in n of its own moves, or fewer. */
    boolean mates(int n) {
        return mating(n) != 0;
    }

    /** The first move found that forces it; 0 if there is none. */
    int mating(int n) {
        int[] m = new int[256];
        int c = all(m, 0, false);
        long kw = key;
        // those that give check first; for the last move only they will do
        for (int pass = 0; pass < (n > 1 ? 2 : 1); pass++)
            for (int i = 0; i < c; i++) {
                if (m[i] < 0) continue;
                long was = make(m[i]);
                boolean ok = !left(), ch = ok && check();
                boolean won = ok && (pass == 0 ? ch : true) && lost(n - 1);
                back(m[i], was, kw);
                if (won) return m[i];
                if (!ok || pass == 0 && ch) m[i] = -1;
                if (budget == 0) return 0;
            }
        return 0;
    }

    /** The one to move is mated now, or will be in n moves of the other's whatever it does. */
    boolean lost(int n) {
        if (budget > 0) budget--;
        if (budget == 0) return false;
        int[] m = new int[256];
        int c = all(m, 0, false), any = 0;
        if (n == 0 && !check()) return false;
        long kw = key;
        for (int i = 0; i < c; i++) {
            long was = make(m[i]);
            boolean ok = !left(), holds = ok && (n == 0 || !mates(n));
            back(m[i], was, kw);
            if (holds) return false;
            if (ok) any++;
        }
        return any > 0 || check();
    }

    /** The answer that holds out longest when mate is coming in n; among those alike, one that takes, then by salt. */
    int stand(int n, long salt) {
        int best = 0;
        long most = -1, kw = key;
        Random r = new Random(salt);
        for (int m : moves()) {
            int hold = n + 1;
            boolean takes = at[m >> 8 & 255] != 0;
            long was = make(m);
            for (int k = 1; k <= n; k++) if (mates(k)) {
                hold = k;
                break;
            }
            int away = moves().length;
            back(m, was, kw);
            // (few ways to go on the same way: the harder to see)
            long v = hold * 1000000L + (takes ? 1000 : 0) + away * 4 + r.nextInt(4);
            if (v > most) {
                most = v;
                best = m;
            }
        }
        return best;
    }

    // ---- a player ----

    private static final int[] WORTH = {0, 100, 320, 332, 500, 940, 0};
    private static final int MATE = 100000;
    private static final int[] FILES = {0, 1, 2, 3, 3, 2, 1, 0};

    // where a man is of more use: so much for it there, seen from its own side
    private static int place(int p, int rank, int file, boolean late) {
        int mid = FILES[file], up = Math.min(rank, 7 - rank);
        switch (p) {
            case PAWN:
                if (late) return rank * rank * 3;
                return rank * 3 + (mid == 3 ? (rank == 3 ? 24 : rank == 1 ? -14 : 8) : mid == 2 && rank > 1 ? 4 : 0);
            case KNIGHT:
                return (mid + Math.min(up, 3)) * 9 - 32;
            case BISHOP:
                return (mid + Math.min(up, 3)) * 5 - 10 - (rank == 0 ? 10 : 0);
            case ROOK:
                return (rank == 6 ? 18 : 0) + mid * 2;
            case QUEEN:
                return (mid + Math.min(up, 3)) * 2 - (rank == 0 ? 4 : 0);
            default:
                if (late) return (mid + up) * 10 - 30;
                return rank == 0 ? (mid == 1 ? 32 : mid == 0 ? 20 : mid == 2 ? 6 : -6) : -26 * Math.min(rank, 3);
        }
    }

    /** How it stands for the one to move, by what is on the board alone. */
    private int worth() {
        int heavy = 0, sum = 0;
        for (int s = 0; s < 120; s++) {
            if ((s & 0x88) != 0) continue;
            int p = Math.abs(at[s]);
            if (p > PAWN && p < KING) heavy += p == QUEEN ? 9 : p == ROOK ? 5 : 3;
        }
        boolean late = heavy <= 24;
        int whites = 0, blacks = 0;
        for (int s = 0; s < 120; s++) {
            if ((s & 0x88) != 0) {
                s += 7;
                continue;
            }
            int p = at[s];
            if (p == 0) continue;
            int q = Math.abs(p), rank = p > 0 ? s >> 4 : 7 - (s >> 4), file = s & 7, v = WORTH[q] + place(q, rank, file, late);
            int e = p > 0 ? 1 : -1;
            if (q == PAWN) {
                boolean twin = false, free = true, alone = true;
                for (int f = s + 16 * e; (f & 0x88) == 0; f += 16 * e) {
                    if (at[f] == p) twin = true;
                    for (int k = -1; k <= 1; k++) if ((f + k & 0x88) == 0 && at[f + k] == -p) free = false;
                }
                for (int r = 1; r < 7; r++)
                    for (int k = -1; k <= 1; k += 2) if ((r * 16 + file + k & 0x88) == 0 && at[r * 16 + file + k] == p) alone = false;
                v += (twin ? -14 : 0) + (free ? 8 + rank * rank * (late ? 5 : 2) : 0) + (alone ? -12 : 0);
            } else if (q == BISHOP) {
                if (p > 0) whites++;
                else blacks++;
            } else if (q == ROOK) {
                boolean open = true;
                for (int r = 1; r < 7; r++) if (at[r * 16 + file] == e) open = false;
                if (open) v += 14;
            } else if (q == KING && !late && rank < 2) {
                for (int k = -1; k <= 1; k++) if ((s + 16 * e + k & 0x88) == 0 && at[s + 16 * e + k] == e) v += 11;
            }
            if (q == BISHOP || q == ROOK || q == QUEEN) {
                int go = 0;
                for (int k = q == BISHOP ? 4 : 0; k < (q == ROOK ? 4 : 8); k++)
                    for (int f = s + ROUND[k]; (f & 0x88) == 0 && at[f] * e <= 0; f += ROUND[k]) {
                        go++;
                        if (at[f] != 0) break;
                    }
                v += go * (q == QUEEN ? 1 : q == ROOK ? 2 : 4);
            }
            sum += v * e;
        }
        if (whites >= 2) sum += 30;
        if (blacks >= 2) sum -= 30;
        // won with nothing but kings against it: the lone king driven to the edge, the other after it
        if (late && Math.abs(sum) > 350) {
            boolean w = sum > 0;
            int lone = king(!w), mine = king(w);
            int edge = 6 - FILES[lone & 7] - FILES[lone >> 4], near = 14 - Math.abs((lone & 7) - (mine & 7)) - Math.abs((lone >> 4) - (mine >> 4));
            sum += (w ? 1 : -1) * (edge * 8 + near * 4);
        }
        return (white ? sum : -sum) + 8;
    }

    private static final class Think {
        static final int SIZE = 1 << 17;
        final long[] keys = new long[SIZE];
        final int[] move = new int[SIZE], value = new int[SIZE];
        final byte[] deep = new byte[SIZE], kind = new byte[SIZE];
        final int[][] lists = new int[64][256], order = new int[64][256];
        final int[][] killer = new int[64][2];
        final long[] line = new long[600];
        int lineN;
        long until, nodes;
        boolean out;
    }

    private int sort(Think k, int[] m, int[] v, int n, int first, int ply) {
        for (int i = 0; i < n; i++) {
            int t = Math.abs(at[m[i] >> 8 & 255]), p = Math.abs(at[m[i] & 255]);
            v[i] = m[i] == first ? 1 << 20 : t > 0 ? 10000 + WORTH[t] * 8 - WORTH[p] / 8 : m[i] >> 16 == QUEEN ? 9000 : m[i] == k.killer[ply][0] ? 5000 : m[i] == k.killer[ply][1] ? 4000 : 0;
        }
        return n;
    }

    private static void pick(int[] m, int[] v, int i, int n) {
        int b = i;
        for (int j = i + 1; j < n; j++) if (v[j] > v[b]) b = j;
        int a = m[i];
        m[i] = m[b];
        m[b] = a;
        a = v[i];
        v[i] = v[b];
        v[b] = a;
    }

    // what is taken played out to its end
    private int calm(Think k, int lo, int hi, int ply) {
        k.nodes++;
        int v = worth();
        if (v >= hi || ply >= 60) return v;
        if (v > lo) lo = v;
        int[] m = k.lists[ply], o = k.order[ply];
        int n = sort(k, m, o, all(m, 0, true), 0, ply);
        long kw = key;
        for (int i = 0; i < n; i++) {
            pick(m, o, i, n);
            if (m[i] >> 16 > 0 && m[i] >> 16 != QUEEN) continue;
            if (v + WORTH[Math.abs(at[m[i] >> 8 & 255])] + (m[i] >> 16 > 0 ? 850 : 0) + 160 < lo) continue;
            long was = make(m[i]);
            int q = left() ? -MATE * 2 : -calm(k, -hi, -lo, ply + 1);
            back(m[i], was, kw);
            if (q == -MATE * 2) continue;
            if (q >= hi) return q;
            if (q > lo) lo = q;
        }
        return lo;
    }

    private int search(Think k, int deep, int lo, int hi, int ply, boolean rest) {
        if ((k.nodes & 1023) == 0 && System.nanoTime() > k.until || k.out) {
            k.out = true;
            return 0;
        }
        boolean ch = check();
        if (ch) deep++;
        if (deep <= 0 || ply >= 50) return calm(k, lo, hi, ply);
        k.nodes++;
        if (quiet >= 100) return 0;
        for (int i = k.lineN - 2; i >= 0 && i >= k.lineN - quiet - 1; i--) if (k.line[i] == key) return 0;
        int slot = (int) (key & Think.SIZE - 1), first = 0;
        if (k.keys[slot] == key) {
            first = k.move[slot];
            if (k.deep[slot] >= deep && Math.abs(k.value[slot]) < MATE - 200) {
                int v = k.value[slot], b = k.kind[slot];
                if (b == 0 || b == 1 && v >= hi || b == 2 && v <= lo) return v;
            }
        }
        long kw = key;
        if (rest && !ch && deep >= 3 && worth() >= hi && pieces()) {
            // to pass and still be well off: enough
            int ow = over;
            key ^= SALT[SALT.length - 1] ^ (over >= 0 ? SALT[13 * 128 + 16 + over] : 0);
            over = -1;
            white = !white;
            k.line[k.lineN++] = key;
            int v = -search(k, deep - 3, -hi, -hi + 1, ply + 1, false);
            k.lineN--;
            white = !white;
            over = ow;
            key = kw;
            if (v >= hi && v < MATE - 200) return v;
        }
        int[] m = k.lists[ply], o = k.order[ply];
        int n = sort(k, m, o, all(m, 0, false), first, ply), best = -MATE * 2, chosen = 0, was0 = lo, done = 0;
        for (int i = 0; i < n; i++) {
            pick(m, o, i, n);
            boolean plain = o[i] < 4000;
            int mv = m[i];
            long was = make(mv);
            if (left()) {
                back(mv, was, kw);
                continue;
            }
            k.line[k.lineN++] = key;
            int v;
            if (done == 0) v = -search(k, deep - 1, -hi, -lo, ply + 1, true);
            else {
                int less = plain && done > 5 && deep >= 3 && !ch ? 1 : 0;
                v = -search(k, deep - 1 - less, -lo - 1, -lo, ply + 1, true);
                if (v > lo && (less > 0 || v < hi)) v = -search(k, deep - 1, -hi, -lo, ply + 1, true);
            }
            k.lineN--;
            back(mv, was, kw);
            done++;
            if (k.out) return 0;
            if (v > best) {
                best = v;
                chosen = mv;
            }
            if (v > lo) lo = v;
            if (lo >= hi) {
                if (plain && k.killer[ply][0] != mv) {
                    k.killer[ply][1] = k.killer[ply][0];
                    k.killer[ply][0] = mv;
                }
                break;
            }
        }
        if (done == 0) return ch ? -MATE + ply : 0;
        k.keys[slot] = key;
        k.move[slot] = chosen;
        k.value[slot] = best;
        k.deep[slot] = (byte) deep;
        k.kind[slot] = (byte) (best >= hi ? 1 : best <= was0 ? 2 : 0);
        return best;
    }

    private boolean pieces() {
        int e = white ? 1 : -1;
        for (int s = 0; s < 120; s++) if ((s & 0x88) == 0 && at[s] * e > PAWN && at[s] * e < KING) return true;
        return false;
    }

    /**
     * A move for the one whose turn it is: so many moves looked ahead (more when it takes less than
     * millis), each judged so much wide of what it is worth. past: the positions the game has been in.
     */
    static int choose(Chess now, int deep, int wide, int millis, long[] past, int pastN, long salt) {
        Chess g = new Chess(now);
        Think k = new Think();
        for (int i = Math.max(0, pastN - 120); i < pastN; i++) k.line[k.lineN++] = past[i];
        k.until = Long.MAX_VALUE;
        long end = System.nanoTime() + millis * 1000000L;
        Random r = new Random(salt);
        int[] m = g.moves();
        if (m.length == 0) return 0;
        int[] off = new int[m.length], v = new int[m.length];
        for (int i = 0; i < m.length; i++) off[i] = wide > 0 ? (int) (r.nextGaussian() * wide) : r.nextInt(5);
        int best = m[0];
        long kw = g.key;
        for (int d = 1; d <= deep; d++) {
            int lo = -MATE * 2, chosen = 0;
            for (int i = 0; i < m.length; i++) {
                long was = g.make(m[i]);
                k.line[k.lineN++] = g.key;
                int q = -g.search(k, d - 1, -MATE * 2, -(lo - off[i]), 1, true);
                k.lineN--;
                g.back(m[i], was, kw);
                if (k.out) break;
                // (a mate seen is not misjudged)
                q = Math.abs(q) > MATE - 200 ? q : q + off[i];
                v[i] = q;
                if (q > lo) {
                    lo = q;
                    chosen = i;
                }
            }
            if (k.out) {
                // the best so far was looked at first: what beat it counts
                if (lo > -MATE * 2 && chosen > 0) best = m[chosen];
                break;
            }
            best = m[chosen];
            int a = m[chosen], b = off[chosen];
            for (int i = chosen; i > 0; i--) {
                m[i] = m[i - 1];
                off[i] = off[i - 1];
            }
            m[0] = a;
            off[0] = b;
            if (lo > MATE - 200 || System.nanoTime() > end) break;
            k.until = end;
        }
        return best;
    }
}
