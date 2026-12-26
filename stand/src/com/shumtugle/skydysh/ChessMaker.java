package com.shumtugle.skydysh;

import java.io.PrintWriter;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

/**
 * For the desktop stand: chess problems found by the game's own player, none taken from anywhere.
 * It plays itself, not too well; wherever a mate can be forced in one, two or three moves and by one
 * first move only, the board is cleared of all that has no part in it, and the position is written
 * down with what makes it worth a look. ChessMaker FILE SEED SECONDS; then ChessPick chooses.
 */
public class ChessMaker {
    static final int[] WORTH = {0, 1, 3, 3, 5, 9, 0};

    /** The first moves that force mate in n, no more than two of them looked for; the only one, or 0. */
    static int only(Chess c, int n) {
        int found = 0;
        long kw = c.key;
        for (int m : c.moves()) {
            long was = c.make(m);
            boolean won = c.lost(n - 1);
            c.back(m, was, kw);
            if (c.budget == 0) return 0;
            if (won) {
                if (found != 0) return 0;
                found = m;
            }
        }
        return found;
    }

    /** It holds: legal, a mate in n and not sooner, by one first move. */
    static int holds(Chess c, int n, long budget) {
        if (c.left()) return 0;
        c.budget = budget;
        if (n > 1 && c.mates(n - 1) || c.budget == 0) return 0;
        return only(c, n);
    }

    static Chess turned(Chess c) {
        // white to move, always: the ranks and the colours turned over
        Chess t = new Chess(c);
        for (int s = 0; s < 128; s++) if ((s & 0x88) == 0) t.at[s] = c.white ? c.at[s] : (byte) -c.at[s ^ 0x70];
        t.white = true;
        t.castle = 0;
        t.over = -1;
        t.quiet = 0;
        t.whole();
        return t;
    }

    static int men(Chess c) {
        int n = 0;
        for (int s = 0; s < 128; s++) if ((s & 0x88) == 0 && c.at[s] != 0) n++;
        return n;
    }

    /** How much there is to it: a first move that gives no check, or gives a man away; checks that lead nowhere; answers to be met each its own way. */
    static int worth(Chess c, int n, int key) {
        int from = key & 255, to = key >> 8 & 255, v = 0, p = Math.abs(c.at[from]), taken = WORTH[Math.abs(c.at[to])];
        long kw = c.key;
        int decoys = 0;
        for (int m : c.moves()) {
            long was = c.make(m);
            if (c.check()) decoys++;
            c.back(m, was, kw);
        }
        long was = c.make(key);
        boolean quiet = !c.check(), given = c.seen(to, false) && WORTH[p] > taken;
        int answers = c.moves().length;
        c.back(key, was, kw);
        if (n > 1) v += quiet ? 40 : 0;
        if (given) v += 25 + WORTH[p] * 3;
        if (key >> 16 > 0) v += key >> 16 == Chess.QUEEN ? 4 : 60;
        v -= taken * 5;
        v += Math.min(decoys, 6) * 4;
        if (n > 1) v += Math.min(answers, 8) * 2;
        return v;
    }

    public static void main(String[] a) throws Exception {
        Random r = new Random(Long.parseLong(a[1]));
        long end = System.currentTimeMillis() + Long.parseLong(a[2]) * 1000L;
        Set<String> been = new HashSet<>();
        try (PrintWriter out = new PrintWriter(a[0])) {
            while (System.currentTimeMillis() < end) {
                Chess g = new Chess();
                long[] past = new long[400];
                int n = 0, w = 1 + r.nextInt(3), b = 1 + r.nextInt(3);
                for (int q = 0; q < 160; q++) {
                    int[] m = g.moves();
                    if (m.length == 0 || g.bare() || g.quiet > 40) break;
                    if (q > 16) look(g, r, been, out);
                    past[n++] = g.key;
                    int mv = q < 4 ? m[r.nextInt(m.length)] : Chess.choose(g, g.white ? w : b, 90, 300, past, n, r.nextLong());
                    g.make(mv);
                }
                out.flush();
            }
        }
    }

    static void look(Chess g, Random r, Set<String> been, PrintWriter out) {
        Chess c = turned(g);
        for (int n = 1; n <= 3; n++) {
            c.budget = n == 3 ? 400000 : 100000;
            boolean is = c.mates(n);
            if (c.budget == 0) return;
            if (!is) continue;
            int key = holds(c, n, n == 3 ? 6000000 : 1000000);
            if (key == 0) return;
            // what has no part in it, off, while it stays as good
            int v = worth(c, n, key), off = 0;
            for (int pass = 0; pass < 2; pass++)
                for (int k = r.nextInt(120), i = 0; i < 128; i++) {
                    int s = (i * 37 + k) & 127;
                    if ((s & 0x88) != 0 || c.at[s] == 0 || Math.abs(c.at[s]) == Chess.KING || s == (key & 255)) continue;
                    byte p = c.at[s];
                    c.at[s] = 0;
                    c.whole();
                    int key1 = holds(c, n, n == 3 ? 6000000 : 1000000), v1 = key1 == key ? worth(c, n, key) : -1000;
                    if (v1 >= v - 1) {
                        v = Math.max(v, v1);
                        off++;
                        continue;
                    }
                    c.at[s] = p;
                    c.whole();
                }
            String w = c.write();
            if (men(c) >= 5 && been.add(w)) out.println(n + ";" + v + ";" + men(c) + ";" + Chess.write(key) + ";" + w);
            return;
        }
    }
}
