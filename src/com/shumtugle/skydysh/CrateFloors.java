package com.shumtugle.skydysh;

/**
 * The stock's floors, grown here and not written beforehand: crates laid at random on the six by
 * six floor, then changed a crate at a time (one more, one fewer, one slid, one put elsewhere) while
 * the floor's fewest moves come nearer to the wanted, each floor measured by a search of every way
 * it can go. A floor that cannot be cleared is never kept, so none is ever given.
 *
 * A floor comes out as the stock reads it: the fewest moves, then each piece as its way (h across,
 * v down), the row and column of its top left cell, its length; her first, one long, in her row at
 * the left. The same seed and the same wish give the same floor.
 */
final class CrateFloors {
    static final int N = Crates.N, ROW = Crates.ROW;
    /** The most pieces on a floor (her among them), the fewest crates, the most. */
    static final int MOST = 14, FEW_CRATES = 7, MANY_CRATES = 13;
    /** How many floors are measured, at most, while one is grown; how many ways a search may look at. */
    static final int TRIES = 700, SEARCH_MOST = 120000;

    /** The fewest moves wanted of the floors in turn, from the easy to the hard; past the last, between these two. */
    static final int[] LADDER = {6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 20, 22, 24};
    static final int HIGH_FROM = 16, HIGH_TO = 24;

    /** How many moves the k-th floor (from 0) wants; past the ladder, chosen by the seed among the hard ones. */
    static int wanted(int k, long seed) {
        if (k < LADDER.length) return LADDER[Math.max(0, k)];
        return HIGH_FROM + (int) Math.floorMod(seed * 0x9E3779B97F4A7C15L >>> 17, (long) (HIGH_TO - HIGH_FROM + 1));
    }

    // a floor being grown: n pieces, each across or down, its row (across) or column (down), its
    // length, and where it stands along its way
    private final boolean[] across = new boolean[MOST];
    private final int[] line = new int[MOST], len = new int[MOST], at = new int[MOST];
    private int n;

    private CrateFloors() {
    }

    private CrateFloors copy() {
        CrateFloors c = new CrateFloors();
        c.n = n;
        System.arraycopy(across, 0, c.across, 0, MOST);
        System.arraycopy(line, 0, c.line, 0, MOST);
        System.arraycopy(len, 0, c.len, 0, MOST);
        System.arraycopy(at, 0, c.at, 0, MOST);
        return c;
    }

    /** The cells piece i covers standing at p, as bits r*N + c. */
    private long mask(int i, int p) {
        long m = 0L;
        for (int k = 0; k < len[i]; k++) m |= 1L << (across[i] ? line[i] * N + p + k : (p + k) * N + line[i]);
        return m;
    }

    private long taken(int but) {
        long m = 0L;
        for (int i = 0; i < n; i++) if (i != but) m |= mask(i, at[i]);
        return m;
    }

    /** A crate long L, across or down, at random where the floor is free; false if none fitted. */
    private boolean addCrate(java.util.Random rnd) {
        if (n >= MOST) return false;
        long used = taken(-1);
        for (int t = 0; t < 60; t++) {
            int L = rnd.nextFloat() < 0.3f ? 3 : 2;
            boolean a = rnd.nextBoolean();
            int ln, p;
            if (a) {
                ln = rnd.nextInt(N);
                if (ln == ROW) continue;              // nothing lies along her lane
                p = rnd.nextInt(N - L + 1);
            } else {
                ln = 1 + rnd.nextInt(N - 1);          // not across her first cell
                p = rnd.nextInt(N - L + 1);
            }
            across[n] = a;
            line[n] = ln;
            len[n] = L;
            at[n] = p;
            if ((mask(n, p) & used) != 0L) continue;
            n++;
            return true;
        }
        return false;
    }

    private void remove(int i) {
        for (int k = i; k < n - 1; k++) {
            across[k] = across[k + 1];
            line[k] = line[k + 1];
            len[k] = len[k + 1];
            at[k] = at[k + 1];
        }
        n--;
    }

    /** A floor at random, as many crates as the seed says. */
    private static CrateFloors random(java.util.Random rnd) {
        CrateFloors f = new CrateFloors();
        f.across[0] = true;
        f.line[0] = ROW;
        f.len[0] = 1;
        f.at[0] = 0;
        f.n = 1;
        int want = 1 + FEW_CRATES + 2 + rnd.nextInt(MANY_CRATES - FEW_CRATES - 1);
        for (int t = 0; t < 400 && f.n < want; t++) f.addCrate(rnd);
        return f;
    }

    /** One crate changed: one more, one fewer, one slid along its way, or one put elsewhere. */
    private CrateFloors changed(java.util.Random rnd) {
        CrateFloors f = copy();
        int what = rnd.nextInt(4);
        if (what == 0 && f.n < MOST) {
            f.addCrate(rnd);
        } else if (what == 1 && f.n > FEW_CRATES + 1) {
            f.remove(1 + rnd.nextInt(f.n - 1));
        } else if (what == 2 && f.n > 1) {
            int i = 1 + rnd.nextInt(f.n - 1);
            long used = f.taken(i);
            int p = rnd.nextInt(N - f.len[i] + 1);
            if ((f.mask(i, p) & used) == 0L) f.at[i] = p;
        } else if (f.n > 1) {
            f.remove(1 + rnd.nextInt(f.n - 1));
            f.addCrate(rnd);
        }
        return f;
    }

    // ---- the search: every way the floor can go, a move being one piece slid any way, any distance ----
    private long[] seen = new long[1 << 12];
    private int seenN;
    private long[] queue = new long[1 << 12];

    /** Whether the way s was seen already; if not, it is now. */
    private boolean saw(long s) {
        if (seenN * 2 >= seen.length) {
            long[] old = seen;
            seen = new long[old.length * 2];
            seenN = 0;
            for (long o : old) if (o != 0L) keep(o);
        }
        return !keep(s + 1L);                         // kept one up: 0 is the empty slot
    }

    /** Puts k (a way, one up) in the table; false if it was there. */
    private boolean keep(long k) {
        int m = seen.length - 1, h = (int) ((k * 0x9E3779B97F4A7C15L) >>> 40) & m;
        while (seen[h] != 0L) {
            if (seen[h] == k) return false;
            h = (h + 1) & m;
        }
        seen[h] = k;
        seenN++;
        return true;
    }

    /** The fewest moves that clear her way to the door; -1 if it cannot be cleared (or the search ran too long). */
    int fewest() {
        // each piece's cells at each place along its way
        long[][] masks = new long[n][N];
        for (int i = 0; i < n; i++) for (int p = 0; p + len[i] <= N; p++) masks[i][p] = mask(i, p);
        long[] lane = new long[N];
        for (int a = 0; a < N; a++) for (int c = a + 1; c < N; c++) lane[a] |= 1L << (ROW * N + c);
        java.util.Arrays.fill(seen, 0L);
        seenN = 0;
        long s0 = 0L;
        for (int i = 0; i < n; i++) s0 |= (long) at[i] << (3 * i);
        int head = 0, tail = 0;
        queue[tail++] = s0;
        saw(s0);
        int depth = 0, levelEnd = tail;
        int[] pos = new int[n];
        while (head < tail) {
            if (head == levelEnd) {
                depth++;
                levelEnd = tail;
            }
            long s = queue[head++];
            long occ = 0L;
            for (int i = 0; i < n; i++) {
                pos[i] = (int) (s >>> (3 * i)) & 7;
                occ |= masks[i][pos[i]];
            }
            if ((lane[pos[0]] & (occ & ~masks[0][pos[0]])) == 0L) return depth;
            if (seenN > SEARCH_MOST) return -1;
            for (int i = 0; i < n; i++) {
                long rest = occ & ~masks[i][pos[i]];
                for (int d = -1; d <= 1; d += 2)
                    for (int p = pos[i] + d; p >= 0 && p + len[i] <= N; p += d) {
                        if ((masks[i][p] & rest) != 0L) break;
                        long u = (s & ~(7L << (3 * i))) | (long) p << (3 * i);
                        if (saw(u)) continue;
                        if (tail == queue.length) queue = java.util.Arrays.copyOf(queue, queue.length * 2);
                        queue[tail++] = u;
                    }
            }
        }
        return -1;
    }

    /** The floor in the stock's words. */
    private String spec(int moves) {
        StringBuilder b = new StringBuilder().append(moves);
        for (int i = 0; i < n; i++)
            b.append(' ').append(across[i] ? 'h' : 'v')
                    .append(across[i] ? line[i] : at[i]).append(across[i] ? at[i] : line[i]).append(len[i]);
        return b.toString();
    }

    /**
     * A floor grown from the seed toward want fewest moves: the nearest found within the tries (one
     * that takes as many is kept as soon as it is found; of two as near, the harder).
     */
    static String grow(long seed, int want) {
        java.util.Random rnd = new java.util.Random(seed);
        CrateFloors best = null;
        int bestMoves = -1, tries = 0;
        while (best == null && tries < TRIES) {
            CrateFloors f = random(rnd);
            tries++;
            int m = f.fewest();
            if (m >= 1) {
                best = f;
                bestMoves = m;
            }
        }
        if (best == null) return "1 h201";
        CrateFloors at = best;
        int atMoves = bestMoves;
        while (tries < TRIES && bestMoves != want) {
            CrateFloors f = at.changed(rnd);
            tries++;
            int m = f.fewest();
            if (m < 1) continue;
            // walk on while no farther than where it stands; now and then from the best again
            if (Math.abs(m - want) <= Math.abs(atMoves - want)) {
                at = f;
                atMoves = m;
            }
            if (Math.abs(m - want) < Math.abs(bestMoves - want) || Math.abs(m - want) == Math.abs(bestMoves - want) && m > bestMoves) {
                best = f;
                bestMoves = m;
            }
            if (tries % 120 == 0) {
                at = best;
                atMoves = bestMoves;
            }
        }
        return best.spec(bestMoves);
    }
}
