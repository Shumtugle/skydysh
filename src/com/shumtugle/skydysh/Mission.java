package com.shumtugle.skydysh;

import java.util.Random;

/**
 * A hunt: three to seven brums that should not be are loose in the town, each waiting somewhere
 * on a pavement of its own, far apart, round where the runner starts. Come near one and it runs;
 * caught, it is done with for good. The clock runs until the last of them is caught, for as long
 * as the way round them all takes (see limit): then those still loose are away and the hunt is
 * lost. Either way the dispatcher's room has the say (see Dispatch). How many, and where, are new
 * every time a hunt is begun, a try again too.
 */
final class Mission {
    static final int FEWEST = 3, MOST = 7;
    static final float NEAREST = 150f, STEP = 55f, SPREAD = 50f;
    /**
     * The time: the way round them all from where she starts (each time to the nearest left, from
     * cell to cell) at so many metres a second, so long more for each to be caught; rounded up to
     * ten seconds, kept between the least and the most.
     */
    static final float PACE = 7.5f, EACH = 12f, LEAST = 120f, LONGEST = 480f;

    Chase[] brums = new Chase[0];
    float clock, doneAt = -1f, limit = 300f;
    int round;
    /** What makes the next hunt's lot its own (counted up by the world each time one is begun). */
    int salt;
    /** The game's first hunt, not yet won: always the same five, as the game began with them, five minutes for them. */
    boolean first;
    static final int FIRST_FIVE = 5;
    static final float FIRST_LIMIT = 300f, FIRST_NEAREST = 150f, FIRST_STEP = 55f, FIRST_SPREAD = 50f;
    /** Whether the time ran out with some still loose. */
    boolean late;
    private final long seed;

    Mission(long seed) {
        this.seed = seed;
    }

    /**
     * Three to seven let loose round (x, z): one a way round the compass each, further and further
     * off; the time worked out from how far they are (see limit).
     */
    void start(float x, float z) {
        round++;
        clock = 0f;
        doneAt = -1f;
        late = false;
        if (first) {
            startFirst(x, z);
            return;
        }
        Random rnd = new Random(seed + round * 7919L + salt * 104729L);
        int n = FEWEST + rnd.nextInt(MOST - FEWEST + 1);
        brums = new Chase[n];
        float[] cx = new float[n], cz = new float[n];
        float turn = rnd.nextFloat() * 6.2832f;
        for (int k = 0; k < n; k++) {
            float a = turn + (k + 0.3f + rnd.nextFloat() * 0.4f) * 6.2832f / n;
            float d = NEAREST + (n > 1 ? k * 4f / (n - 1) : 0f) * STEP + rnd.nextFloat() * SPREAD;
            int ci = Math.round((x + (float) Math.sin(a) * d) / City.CELL);
            int cj = Math.round((z + (float) Math.cos(a) * d) / City.CELL);
            // none out at sea: the other way, inland
            if (cj < City.SHORE) cj = 2 * City.SHORE - cj;
            // nor out past the town's end: back in from it
            if (cj >= City.EDGE_J) cj = Math.max(City.SHORE, 2 * (City.EDGE_J - 1) - cj);
            // nor in the woods past its ends along the shore
            ci = Math.max(City.WEST_I, Math.min(City.EAST_I, ci));
            brums[k] = new Chase(rnd.nextLong(), ci, cj, City.way(ci, cj, rnd.nextInt(4)));
            cx[k] = (ci + 0.5f) * City.CELL;
            cz[k] = (cj + 0.5f) * City.CELL;
        }
        limit = limit(x, z, cx, cz);
    }

    /** The first hunt, as the game began with it: five, one a way round the compass each, further and further off; five minutes. */
    private void startFirst(float x, float z) {
        Random rnd = new Random(seed + round * 7919L);
        brums = new Chase[FIRST_FIVE];
        float turn = rnd.nextFloat() * 6.2832f;
        for (int k = 0; k < FIRST_FIVE; k++) {
            float a = turn + (k + 0.3f + rnd.nextFloat() * 0.4f) * 6.2832f / FIRST_FIVE;
            float d = FIRST_NEAREST + k * FIRST_STEP + rnd.nextFloat() * FIRST_SPREAD;
            int ci = Math.round((x + (float) Math.sin(a) * d) / City.CELL);
            int cj = Math.round((z + (float) Math.cos(a) * d) / City.CELL);
            if (cj < City.SHORE) cj = 2 * City.SHORE - cj;
            if (cj >= City.EDGE_J) cj = Math.max(City.SHORE, 2 * (City.EDGE_J - 1) - cj);
            ci = Math.max(City.WEST_I, Math.min(City.EAST_I, ci));
            brums[k] = new Chase(rnd.nextLong(), ci, cj, City.way(ci, cj, rnd.nextInt(4)));
        }
        limit = FIRST_LIMIT;
    }

    /** The time for a hunt from (x, z) round the cells at (cx, cz): see PACE. */
    static float limit(float x, float z, float[] cx, float[] cz) {
        int n = cx.length;
        boolean[] got = new boolean[n];
        float way = 0f, px = x, pz = z;
        for (int step = 0; step < n; step++) {
            int best = -1;
            float bd = Float.MAX_VALUE;
            for (int k = 0; k < n; k++) {
                if (got[k]) continue;
                float d = Math.abs(cx[k] - px) + Math.abs(cz[k] - pz);
                if (d < bd) {
                    bd = d;
                    best = k;
                }
            }
            got[best] = true;
            way += bd;
            px = cx[best];
            pz = cz[best];
        }
        float t = way / PACE + n * EACH;
        return Math.max(LEAST, Math.min(LONGEST, (float) Math.ceil(t / 10f) * 10f));
    }

    void update(float dt, Runner r, City city, Cars cars) {
        if (doneAt < 0f) clock += dt;
        for (Chase g : brums) g.update(dt, r, city, cars);
        if (doneAt < 0f && brums.length > 0 && caught() == brums.length) doneAt = clock;
        if (doneAt < 0f && clock >= limit) {
            doneAt = limit;
            late = true;
        }
    }

    /** The time a hunt still has, in seconds. */
    float left() {
        return Math.max(0f, limit - (doneAt >= 0f ? doneAt : clock));
    }

    /** How many are caught; none before the first hunt (a game may begin with the folder). */
    int caught() {
        int n = 0;
        for (Chase g : brums) if (g != null && g.done()) n++;
        return n;
    }

    boolean over() {
        return doneAt >= 0f;
    }

    /** The nearest of them still loose; the last caught when none is. */
    Chase target(Chase last) {
        Chase best = null;
        for (Chase g : brums) if (g != null && !g.done() && (best == null || g.apart < best.apart)) best = g;
        return best != null ? best : last != null ? last : brums.length > 0 ? brums[0] : null;
    }
}
