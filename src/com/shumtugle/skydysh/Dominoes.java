package com.shumtugle.skydysh;

import java.util.Random;

/**
 * Dominoes for two, drawing from the stock, and one to play against. Twenty-eight bones, nought to
 * six; seven each, the rest the stock, face down. In turn each lays a bone of theirs to either end
 * of the line, number to number; who has none that goes draws from the stock till one does, and
 * passes only when the stock is out. Who lays their last has won. If neither can go, the fewer
 * points left in the hand win; the same, a draw.
 */
final class Dominoes {
    static final int BONES = 28, HAND = 7;
    /** The numbers of each bone, the lower first. */
    static final int[] LOW = new int[BONES], HIGH = new int[BONES];

    static {
        int k = 0;
        for (int a = 0; a <= 6; a++)
            for (int b = a; b <= 6; b++) {
                LOW[k] = a;
                HIGH[k++] = b;
            }
    }

    /** Where a bone is: in the stock, in her hand, in the other's, laid. */
    static final int STOCK = 0, HERS = 1, THEIRS = 2, LAID = 3;
    static final int LEFT = 0, RIGHT = 1;
    final int[] where = new int[BONES];
    /** The stock in the order it is drawn, the next one last. */
    final int[] stock = new int[BONES];
    int stockN;
    /** The line from its left end to its right: the bones; whether one lies with its higher number to the left; which was the first laid. */
    final int[] line = new int[BONES];
    final boolean[] turned = new boolean[BONES];
    int lineN, first;
    boolean hersTurn;
    /** The numbers each is known to have none of, a bit each (by who, HERS or THEIRS): they had to draw or pass. */
    final int[] lacks = new int[3];
    /** So many passes on end. */
    int passes;

    Dominoes(long seed, boolean hersFirst) {
        Random r = new Random(seed);
        for (int k = 0; k < BONES; k++) stock[k] = k;
        for (int k = BONES - 1; k > 0; k--) {
            int j = r.nextInt(k + 1), s = stock[k];
            stock[k] = stock[j];
            stock[j] = s;
        }
        stockN = BONES;
        for (int k = 0; k < HAND; k++) {
            where[stock[--stockN]] = HERS;
            where[stock[--stockN]] = THEIRS;
        }
        hersTurn = hersFirst;
    }

    Dominoes(Dominoes o) {
        System.arraycopy(o.where, 0, where, 0, BONES);
        System.arraycopy(o.stock, 0, stock, 0, BONES);
        System.arraycopy(o.line, 0, line, 0, BONES);
        System.arraycopy(o.turned, 0, turned, 0, BONES);
        System.arraycopy(o.lacks, 0, lacks, 0, 3);
        stockN = o.stockN;
        lineN = o.lineN;
        first = o.first;
        hersTurn = o.hersTurn;
        passes = o.passes;
    }

    int whose() {
        return hersTurn ? HERS : THEIRS;
    }

    /** The number open at an end of the line; -1 with nothing laid. */
    int end(int side) {
        if (lineN == 0) return -1;
        return side == LEFT ? turned[0] ? HIGH[line[0]] : LOW[line[0]] : turned[lineN - 1] ? LOW[line[lineN - 1]] : HIGH[line[lineN - 1]];
    }

    /** Whether a bone goes at an end (the first: on the right, by name only). */
    boolean fits(int bone, int side) {
        if (lineN == 0) return side == RIGHT;
        int e = end(side);
        return LOW[bone] == e || HIGH[bone] == e;
    }

    /** Whether the one whose turn it is has any that goes. */
    boolean canGo() {
        for (int k = 0; k < BONES; k++) if (where[k] == whose() && (fits(k, RIGHT) || fits(k, LEFT))) return true;
        return false;
    }

    int count(int who) {
        int n = 0;
        for (int k = 0; k < BONES; k++) if (where[k] == who) n++;
        return n;
    }

    /** The points left in a hand. */
    int points(int who) {
        int n = 0;
        for (int k = 0; k < BONES; k++) if (where[k] == who) n += LOW[k] + HIGH[k];
        return n;
    }

    /** A bone of the one whose turn it is laid at an end, and the turn the other's. */
    void lay(int bone, int side) {
        if (lineN == 0) {
            line[0] = bone;
            turned[0] = false;
            lineN = 1;
            first = 0;
        } else {
            int e = end(side);
            if (side == RIGHT) {
                line[lineN] = bone;
                turned[lineN++] = LOW[bone] != e;
            } else {
                for (int k = lineN; k > 0; k--) {
                    line[k] = line[k - 1];
                    turned[k] = turned[k - 1];
                }
                line[0] = bone;
                turned[0] = LOW[bone] == e && HIGH[bone] != e;
                lineN++;
                first++;
            }
        }
        where[bone] = LAID;
        passes = 0;
        hersTurn = !hersTurn;
    }

    /** One more from the stock into the hand of the one whose turn it is: which; it tells what they have none of. */
    int draw() {
        lacks[whose()] = 1 << end(LEFT) | 1 << end(RIGHT);
        int b = stock[--stockN];
        where[b] = whose();
        return b;
    }

    /** Nothing goes and nothing to draw: the turn the other's. */
    void pass() {
        lacks[whose()] |= 1 << end(LEFT) | 1 << end(RIGHT);
        passes++;
        hersTurn = !hersTurn;
    }

    boolean over() {
        return count(HERS) == 0 || count(THEIRS) == 0 || passes >= 2;
    }

    /** How it ended for her: 1 won, -1 lost, 0 a draw. */
    int ended() {
        if (count(HERS) == 0) return 1;
        if (count(THEIRS) == 0) return -1;
        return Integer.signum(points(THEIRS) - points(HERS));
    }

    // ---- one to play against ----

    /** How good one plays: any that goes; the heaviest first; with a thought to the numbers; by trying the hands the other may have. */
    static final int ANY = 0, HEAVY = 1, CAREFUL = 2, TRYING = 3, KEEN = 4, LEVELS = 5;

    /**
     * What the one whose turn it is lays (the bone, and the end times BONES), knowing only their own
     * hand, the line, how many the other has and what the other is known to have none of. They can go.
     */
    static int choose(Dominoes now, int level, long seed) {
        Random r = new Random(seed);
        int[] can = new int[BONES * 2];
        int n = 0;
        for (int k = 0; k < BONES; k++)
            if (now.where[k] == now.whose())
                for (int s = 1; s >= 0; s--) if (now.fits(k, s) && (s == RIGHT || now.end(LEFT) != now.end(RIGHT))) can[n++] = k + s * BONES;
        if (n == 1) return can[0];
        if (level <= ANY || level == HEAVY && r.nextInt(3) == 0) return can[r.nextInt(n)];
        if (level < TRYING) {
            int best = 0;
            float top = -1e9f;
            for (int k = 0; k < n; k++) {
                float v = now.worth(can[k], level == CAREFUL) + r.nextFloat() * 0.5f;
                if (v > top) {
                    top = v;
                    best = can[k];
                }
            }
            return best;
        }
        // the hands the other may have, tried out: each of what goes played on to the end in each
        float[] sum = new float[n];
        int tries = level == TRYING ? 24 : 160, me = now.whose();
        for (int t = 0; t < tries; t++) {
            Dominoes g = now.guess(r);
            for (int k = 0; k < n; k++) {
                Dominoes p = new Dominoes(g);
                p.lay(can[k] % BONES, can[k] / BONES);
                p.playOut(r);
                int e = p.ended() * (me == HERS ? 1 : -1);
                sum[k] += e * 30f + (p.points(HERS) - p.points(THEIRS)) * (me == HERS ? -0.2f : 0.2f);
            }
        }
        int best = 0;
        for (int k = 1; k < n; k++) if (sum[k] > sum[best]) best = k;
        return can[best];
    }

    /** The same game as it may be: what the one whose turn it is cannot see dealt out anew, as far as it goes with what they know. */
    private Dominoes guess(Random r) {
        Dominoes g = new Dominoes(this);
        int me = whose(), other = me == HERS ? THEIRS : HERS, want = count(other);
        int[] hid = new int[BONES];
        int n = 0;
        for (int k = 0; k < BONES; k++) if (where[k] == other || where[k] == STOCK) hid[n++] = k;
        for (int k = n - 1; k > 0; k--) {
            int j = r.nextInt(k + 1), s = hid[k];
            hid[k] = hid[j];
            hid[j] = s;
        }
        // first those it may have; those with a number it has none of go to the stock while there is room there
        int given = 0;
        g.stockN = 0;
        for (int turn = 0; turn < 2; turn++)
            for (int k = 0; k < n; k++) {
                if (hid[k] < 0) continue;
                boolean may = (lacks[other] >> LOW[hid[k]] & 1) == 0 && (lacks[other] >> HIGH[hid[k]] & 1) == 0;
                if (turn == 0 && !may) continue;
                if (given < want) {
                    g.where[hid[k]] = other;
                    given++;
                } else {
                    g.where[hid[k]] = STOCK;
                    g.stock[g.stockN++] = hid[k];
                }
                hid[k] = -1;
            }
        return g;
    }

    /** On to the end, each laying as one who is careful would. */
    private void playOut(Random r) {
        while (!over()) {
            int best = -1;
            float top = -1e9f;
            for (int k = 0; k < BONES; k++)
                if (where[k] == whose())
                    for (int s = 0; s < 2; s++)
                        if (fits(k, s)) {
                            float v = worth(k + s * BONES, false) + r.nextFloat() * 6f;
                            if (v > top) {
                                top = v;
                                best = k + s * BONES;
                            }
                        }
            if (best >= 0) lay(best % BONES, best / BONES);
            else if (stockN > 0) draw();
            else pass();
        }
    }

    /** How good it is to lay a bone at an end, at a glance: heavy ones and doubles gone early; with a thought (careful), many numbers kept, and an end the other has none of. */
    private float worth(int move, boolean careful) {
        int k = move % BONES, s = move / BONES, me = whose(), other = me == HERS ? THEIRS : HERS;
        float v = LOW[k] + HIGH[k] + (LOW[k] == HIGH[k] ? 3f : 0f);
        if (!careful) return v;
        int e = end(s), open = LOW[k] == e ? HIGH[k] : LOW[k];
        int kept = 0, mine = 0;
        for (int b = 0; b < BONES; b++)
            if (b != k && where[b] == me) {
                kept |= 1 << LOW[b] | 1 << HIGH[b];
                if (LOW[b] == open || HIGH[b] == open) mine++;
            }
        v += Integer.bitCount(kept) * 1.2f + mine * 1.5f;
        if ((lacks[other] >> open & 1) != 0) v += 7f;
        return v;
    }
}
