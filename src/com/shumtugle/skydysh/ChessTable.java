package com.shumtugle.skydysh;

/**
 * Chess with Jose, at his little table under the market's roof in the old town. There he has
 * problems on the board, one after another: white, Freedie, mates in one, two or three moves, he
 * holds out as long as he can; a move that lets the mate go he takes back, and a touch on the
 * question shows the man to move, one more where to. From home's list it is the whole game, the
 * colours changing hands; he looks further after each game lost and less far after each won.
 *
 * Seen from her chair. A touch takes up a man of hers, another sets it on a square that is lit; a
 * pawn at the board's end is changed for one of four that stand before the board. The rules and
 * his play are Chess's, the problems ChessProblems'.
 */
final class ChessTable extends Tabletop {
    /** The table's middle on the market, its top; a square's side; its half sizes; where the two sit off its middle, the seats' height. */
    static final float X = (City.MARKET_I + 0.5f) * City.CELL, Z = (City.MARKET_J + 0.5f) * City.CELL, HIGH = 0.76f, TOP = City.WALK_TOP + HIGH;
    static final float SQ = 0.075f, HALF_A = 0.4f, HALF_B = 0.46f, HIS_B = 0.76f, HER_B = -0.88f, SEAT = 0.46f;
    /** Jose, of the town's people: silver haired, in light blue. */
    static final int JOSE = 12;
    private static final float RIM = 0.026f, THICK = 0.018f, FACE = TOP + THICK + 0.001f, ROW_B = 0.392f;

    private static final int LIGHT = 0xBDAE8F, TEAL = 0x44706B, WALNUT = 0x5A3D2C, COPPER = 0xC98B51, PALE = 0xDDD0B4, DARK = 0x4A3C38;

    /** What goes on: her turn; a man on its way; Jose thinking, reaching for one, drawing back; her pawn to be changed; a move that will not do, going back; over. */
    static final int HERS = 0, GOING = 1, THINKING = 2, REACHING = 3, BACK = 4, CHOOSING = 5, WRONG_ONE = 6, OVER = 7;
    int state = HERS;
    Chess game = new Chess();
    boolean herWhite = true;
    int made;
    /** The problem on the board, or -1: the whole game; the moves left to mate in. */
    final int problem;
    int leftTo;

    private static final int[][] PLAYS = {{1, 260}, {1, 120}, {2, 110}, {2, 45}, {3, 45}, {3, 12}, {4, 10}, {5, 0}};
    static final int LEVELS = PLAYS.length;

    private long seed;
    private float t;
    private int[] can = {};
    private int up = -1, move, lastFrom = -1, lastTo = -1, asked;
    private float along, wrongAt = -9f;
    private long[] past = new long[256];
    private int pastN;
    // the men off the board, hers taken by him and his by her
    private final int[] offHers = new int[16], offHis = new int[16];
    private int offHersN, offHisN;
    private float offAt = -9f;
    private boolean offByHer;
    private Thread thinker;
    private volatile int thought;
    private volatile boolean fits, ready;

    private static final float GO = 0.32f, HIS_GO = 0.42f, REACH = 0.5f, RETURN = 0.45f, THINK = 0.8f, WAIT = 0.75f, END = 1.5f, OFF = 0.45f;

    ChessTable(long seed, int level, int problem) {
        this.seed = seed;
        this.level = Math.max(0, Math.min(LEVELS - 1, level));
        this.problem = problem;
        fresh(true);
    }

    @Override
    int levels() {
        return LEVELS;
    }

    @Override
    void fresh(boolean white) {
        if (problem >= 0) {
            game = new Chess(ChessProblems.at(problem));
            leftTo = ChessProblems.moves(problem);
            herWhite = true;
        } else {
            game = new Chess();
            herWhite = white;
        }
        made = 0;
        lastFrom = lastTo = -1;
        begin();
    }

    private void begin() {
        up = -1;
        asked = 0;
        pastN = 0;
        past[pastN++] = game.key;
        counted();
        next();
    }

    // which men are off the board, told from those on it (a problem's never stood there)
    private void counted() {
        offHersN = offHisN = 0;
        if (problem >= 0) return;
        int[] all = {0, 8, 2, 2, 2, 1, 1};
        for (int e = -1; e <= 1; e += 2) {
            int[] n = all.clone();
            int more = 0;
            for (int s = 0; s < 120; s++) if ((s & 0x88) == 0 && game.at[s] * e > 0) n[game.at[s] * e]--;
            // a man too many was a pawn
            for (int p = 2; p < 6; p++) if (n[p] < 0) more -= n[p];
            n[1] -= more;
            for (int p = 5; p > 0; p--) for (int k = 0; k < n[p]; k++) off(p * e);
        }
    }

    private void off(int p) {
        boolean hers = p > 0 == herWhite;
        if (hers && offHersN < 16) offHers[offHersN++] = p;
        if (!hers && offHisN < 16) offHis[offHisN++] = p;
    }

    // ---- kept between games ----

    @Override
    int[] kept() {
        int[] k = new int[10];
        if (problem >= 0) return k;
        for (int s = 0; s < 64; s++) k[s >> 3] |= game.at[(s >> 3) * 16 + (s & 7)] + 6 << (s & 7) * 4;
        k[8] = state == OVER ? 0 : 1 | (game.white ? 2 : 0) | (herWhite ? 4 : 0) | game.castle << 3 | game.over + 1 << 7 | Math.min(game.quiet, 127) << 15;
        k[9] = made;
        return k;
    }

    @Override
    boolean take(int[] k) {
        if (problem >= 0 || (k[8] & 1) == 0) return false;
        Chess g = new Chess();
        int kings = 0;
        for (int s = 0; s < 64; s++) {
            int p = (k[s >> 3] >> (s & 7) * 4 & 15) - 6;
            if (p > 6) return false;
            if (p == 6) kings++;
            if (p == -6) kings += 100;
            g.at[(s >> 3) * 16 + (s & 7)] = (byte) p;
        }
        if (kings != 101) return false;
        g.white = (k[8] & 2) != 0;
        g.castle = k[8] >> 3 & 15;
        g.over = (k[8] >> 7 & 255) - 1;
        g.quiet = k[8] >> 15 & 127;
        g.whole();
        if (g.left() || g.moves().length == 0) return false;
        game = g;
        herWhite = (k[8] & 4) != 0;
        made = k[9];
        begin();
        return true;
    }

    // ---- as it goes ----

    private void next() {
        t = 0f;
        can = game.moves();
        boolean hers = game.white == herWhite;
        int same = 0;
        for (int k = 0; k < pastN; k++) if (past[k] == game.key) same++;
        if (can.length == 0) finish(game.check() ? (hers ? -1 : 1) : 0);
        else if (problem < 0 && (same >= 3 || game.quiet >= 100 || game.bare())) finish(0);
        else if (hers) state = HERS;
        else {
            state = THINKING;
            if (problem >= 0) return;
            final Chess now = new Chess(game);
            final int[] play = PLAYS[level];
            final long salt = seed ^ made * 0x9E3779B97F4A7C15L;
            final long[] been = java.util.Arrays.copyOf(past, pastN);
            think(new Runnable() {
                @Override
                public void run() {
                    thought = Chess.choose(now, play[0], play[1], 1100, been, been.length, salt);
                }
            });
        }
    }

    private void think(final Runnable what) {
        ready = false;
        thinker = new Thread(new Runnable() {
            @Override
            public void run() {
                what.run();
                ready = true;
            }
        }, "chess");
        thinker.start();
    }

    private void finish(int how) {
        state = OVER;
        ended = how;
        t = 0f;
    }

    @Override
    boolean done() {
        return state == OVER && t > END;
    }

    @Override
    void update(float dt) {
        clock += dt;
        t += dt;
        switch (state) {
            case THINKING:
                if (!ready || t < THINK + 0.5f * (float) Math.abs(Math.sin(made * 1.7f))) break;
                move = thought;
                state = REACHING;
                t = 0f;
                break;
            case REACHING:
                if (t < REACH) break;
                heard |= UP;
                state = GOING;
                along = 0f;
                break;
            case GOING:
                along = Math.min(1f, along + dt / (game.white == herWhite ? GO : HIS_GO));
                // (her move in a problem looked into meanwhile: it is not down for good till it is known to do)
                if (along >= 1f && (problem < 0 || game.white != herWhite || ready)) down();
                break;
            case WRONG_ONE:
                if (t < WAIT) break;
                along = Math.max(0f, along - dt / GO);
                if (along > 0f) break;
                heard |= UP;
                state = HERS;
                up = -1;
                t = 0f;
                break;
            case BACK:
                if (t >= RETURN) next();
                break;
            default:
                break;
        }
    }

    /** The man set down. */
    private void down() {
        boolean hers = game.white == herWhite;
        heard |= SET;
        if (problem >= 0 && hers && !fits) {
            state = WRONG_ONE;
            t = 0f;
            wrongAt = clock;
            heard |= WRONG;
            return;
        }
        int taken = game.at[move >> 8 & 255];
        if (taken == 0 && Math.abs(game.at[move & 255]) == Chess.PAWN && (move >> 8 & 255) == game.over) taken = game.white ? -Chess.PAWN : Chess.PAWN;
        if (taken != 0) {
            off(taken);
            offAt = clock;
            offByHer = hers;
            heard |= TOOK;
        }
        if (move >> 16 > 0) heard |= CROWNED;
        game.make(move);
        if (pastN == past.length) past = java.util.Arrays.copyOf(past, pastN * 2);
        past[pastN++] = game.key;
        lastFrom = move & 255;
        lastTo = move >> 8 & 255;
        made++;
        up = -1;
        asked = 0;
        if (hers) {
            leftTo--;
            next();
        } else {
            state = BACK;
            t = 0f;
        }
    }

    /** A move of hers, on its way; in a problem, whether it does, and Jose's answer to it. */
    private void go(final int m) {
        move = m;
        along = 0f;
        state = GOING;
        if (problem < 0) return;
        final Chess now = new Chess(game);
        final int more = leftTo - 1;
        final long salt = seed + made;
        think(new Runnable() {
            @Override
            public void run() {
                now.make(m);
                fits = now.lost(more);
                if (fits && more > 0) thought = now.stand(more, salt);
            }
        });
    }

    // ---- her finger ----

    private final float[] seenX = new float[128], seenY = new float[128], pickX = new float[4], pickY = new float[4];
    private float seenSize = 26f;

    @Override
    void touch(float x, float y, int w, int h) {
        if (onLeave(x, y, h)) {
            left = true;
            return;
        }
        if (onFlag(x, y, w, h) && state != OVER) {
            if (problem >= 0) {
                if (state == HERS) ask();
            } else if (sure()) finish(-1);
            else flagAt = clock;
            return;
        }
        flagAt = -9f;
        if (state == CHOOSING) {
            for (int k = 0; k < 4; k++)
                if (Math.abs(pickX[k] - x) < 21f && Math.abs(pickY[k] - y) < 36f) {
                    heard |= UP;
                    go(up | move << 8 | Chess.QUEEN - k << 16);
                    return;
                }
            state = HERS;
            up = -1;
            return;
        }
        if (state != HERS) return;
        int s = -1;
        float near = seenSize * 0.85f;
        for (int k = 0; k < 120; k++) {
            if ((k & 0x88) != 0) continue;
            float dx = seenX[k] - x, dy = (seenY[k] - y) * 1.1f, dd = (float) Math.sqrt(dx * dx + dy * dy);
            if (dd < near) {
                near = dd;
                s = k;
            }
        }
        if (s >= 0) square(s);
    }

    /** The question touched: the man that is to move shown; once more, where to. */
    private void ask() {
        heard |= UP;
        asked = Math.min(2, asked + 1);
        if (asked == 1 || hint == 0) hint = game.mating(leftTo);
    }

    private int hint;

    void square(int s) {
        if (state != HERS) return;
        if (up >= 0)
            for (int m : can)
                if ((m & 255) == up && (m >> 8 & 255) == s) {
                    if (m >> 16 > 0) {
                        // the pawn at the board's end: what it is to be is hers to say
                        move = s;
                        state = CHOOSING;
                    } else go(m);
                    return;
                }
        boolean mine = game.at[s] != 0 && game.at[s] > 0 == herWhite;
        if (!mine || s == up) {
            up = -1;
            return;
        }
        up = s;
        heard |= UP;
    }

    /** For the desktop stand: a man of hers from one square to another, by their names (e2e4, e7e8q). */
    boolean standMove(String m) {
        if (state != HERS && state != CHOOSING) return false;
        state = HERS;
        up = -1;
        square(Chess.square(m));
        square(Chess.square(m.substring(2)));
        if (state == CHOOSING && m.length() > 4) go(up | move << 8 | ".pnbrqk".indexOf(m.charAt(4)) << 16);
        return state == GOING;
    }

    @Override
    boolean standPlay(int good) {
        if (state != HERS) return false;
        int m = problem >= 0 ? game.mating(leftTo) : Chess.choose(game, PLAYS[good][0], PLAYS[good][1], 1000, past, pastN, seed + made);
        return standMove(Chess.write(m));
    }

    @Override
    String stands() {
        return "chess: " + (problem >= 0 ? "problem " + problem + " in " + leftTo + ", " : "") + game.write() + ", made " + made + ", state " + state + ", ended " + ended + ", level " + level;
    }

    @Override
    String[] report() {
        if (problem >= 0) return Lang.lines("report.mates.won", problem % ChessProblems.COUNT + 1, String.valueOf(ChessProblems.COUNT));
        return Lang.lines(ended > 0 ? "report.chess.won" : ended < 0 ? "report.chess.lost" : "report.chess.drawn", (made + 1) / 2, "");
    }

    // ---- as it is seen ----

    @Override
    float eye(Indoors in, float[] e, int w) {
        e[0] = X;
        e[1] = TOP + 1.06f;
        e[2] = Z - 0.64f;
        e[3] = 0f;
        e[4] = -0.86f;
        return w * 1.6f;
    }

    /** The light close over the board, the same at any hour: by day the brightness under the roof, by night the lamp's. */
    @Override
    void light(DrawList d, Indoors in) {
        d.sun(-0.7f, 1f, -0.3f, X, TOP + 0.1f, Z, 2.6f, 2.6f, 2.2f);
        d.sunColor[0] = 0.62f;
        d.sunColor[1] = 0.56f;
        d.sunColor[2] = 0.47f;
        // the square past the table a little in the dusk of the roof
        d.spot[0] = X;
        d.spot[1] = TOP + 0.2f;
        d.spot[2] = Z + 0.2f;
        d.spot[3] = 2.4f;
        d.spot[4] = 0.42f;
    }

    private float sx(int s) {
        return X + (herWhite ? (s & 7) - 3.5f : 3.5f - (s & 7)) * SQ;
    }

    private float sz(int s) {
        return Z + (herWhite ? (s >> 4) - 3.5f : 3.5f - (s >> 4)) * SQ;
    }

    private static final float[] UPRIGHT = {0f, -1f, 0f, 1f, 0f, 0f, 0f, 0f, 1f};

    // a disc or a rod standing on y0 up to y1
    private static void rod(DrawList d, float x, float y, float z, float s, float y0, float y1, float r, int col) {
        d.ellipsoid(x, y + (y0 + y1) * 0.5f * s, z, (y1 - y0) * 0.5f * s, r * s, r * s, UPRIGHT, col, DrawList.ROD);
    }

    private static void ball(DrawList d, float x, float y, float z, float hx, float hy, int col) {
        d.ellipsoid(x, y, z, hx, hy, hx, null, col, DrawList.PLAIN);
    }

    // a piece of the knight: so far forward (f), up and aside of its middle, looking along (fx, fz), leaning back by a
    private static void side(DrawList d, float x, float y, float z, float s, float fx, float fz, float f, float up, float aside,
            float hw, float hh, float hl, float a, int col, int stuff) {
        float c = (float) Math.cos(a), i = (float) Math.sin(a);
        // its own x across, y up, z forward, leant about x, then turned
        float[] r = {fz, -i * fx, c * fx, 0f, c, i, -fx, -i * fz, c * fz};
        d.box(x + (fx * f + fz * aside) * s, y + up * s, z + (fz * f - fx * aside) * s, hw * s, hh * s, hl * s, r, col, stuff);
    }

    private static final float[] TALL = {0f, 0.064f, 0.072f, 0.09f, 0.059f, 0.093f, 0.116f};

    /** A man, its foot at y, so large; what: white's more than nothing; ahead: the way its side goes (1 or -1 along z). */
    private static void man(DrawList d, int what, float x, float y, float z, float s, float ahead) {
        boolean pale = what > 0;
        int c = pale ? PALE : DARK, edge = Street.scale(c, pale ? 0.8f : 1.5f), low = Street.scale(c, pale ? 0.9f : 1.25f);
        rod(d, x, y, z, s, 0f, 0.007f, 0.0275f, edge);
        rod(d, x, y, z, s, 0.007f, 0.013f, 0.023f, c);
        switch (Math.abs(what)) {
            case Chess.PAWN:
                rod(d, x, y, z, s, 0.013f, 0.028f, 0.015f, low);
                rod(d, x, y, z, s, 0.028f, 0.038f, 0.0105f, low);
                rod(d, x, y, z, s, 0.036f, 0.040f, 0.0165f, edge);
                ball(d, x, y + 0.051f * s, z, 0.0138f * s, 0.0138f * s, c);
                break;
            case Chess.ROOK:
                rod(d, x, y, z, s, 0.013f, 0.042f, 0.0185f, low);
                rod(d, x, y, z, s, 0.042f, 0.051f, 0.0235f, c);
                rod(d, x, y, z, s, 0.051f, 0.0518f, 0.0165f, edge);
                for (int k = 0; k < 4; k++) {
                    float a = (k % 2 == 0 ? -1 : 1) * 0.0148f * s, b = (k < 2 ? -1 : 1) * 0.0148f * s;
                    d.box(x + a, y + 0.055f * s, z + b, 0.0052f * s, 0.0045f * s, 0.0052f * s, null, c, DrawList.PLAIN);
                }
                break;
            case Chess.KNIGHT: {
                rod(d, x, y, z, s, 0.013f, 0.021f, 0.0195f, edge);
                // side on, so that it is known from her chair: the neck back, the head out and down, two ears, a mane of copper
                float fx = -0.94f * ahead, fz = 0.34f * ahead;
                side(d, x, y, z, s, fx, fz, -0.003f, 0.037f, 0f, 0.0098f, 0.021f, 0.0128f, 0.28f, low, DrawList.PLAIN);
                side(d, x, y, z, s, fx, fz, 0.0085f, 0.0555f, 0f, 0.009f, 0.0098f, 0.0185f, -0.72f, c, DrawList.PLAIN);
                side(d, x, y, z, s, fx, fz, 0.0215f, 0.0435f, 0f, 0.0072f, 0.0072f, 0.0066f, -0.72f, edge, DrawList.PLAIN);
                for (int e = -1; e <= 1; e += 2) {
                    side(d, x, y, z, s, fx, fz, -0.004f, 0.0725f, e * 0.0056f, 0.0026f, 0.0078f, 0.0038f, 0.15f, c, DrawList.PLAIN);
                    side(d, x, y, z, s, fx, fz, 0.0075f, 0.0595f, e * 0.0088f, 0.0008f, 0.0022f, 0.0026f, -0.72f, pale ? 0x4A3C38 : 0xD9A45E, DrawList.PLAIN);
                }
                side(d, x, y, z, s, fx, fz, -0.0175f, 0.048f, 0f, 0.0034f, 0.0195f, 0.0034f, 0.28f, COPPER, DrawList.PAINT);
                break;
            }
            case Chess.BISHOP:
                rod(d, x, y, z, s, 0.013f, 0.034f, 0.0155f, low);
                rod(d, x, y, z, s, 0.034f, 0.046f, 0.0105f, low);
                rod(d, x, y, z, s, 0.045f, 0.049f, 0.0175f, edge);
                ball(d, x, y + 0.065f * s, z, 0.0135f * s, 0.0185f * s, c);
                // the cut across it, the bead on top
                d.box(x + 0.0045f * s, y + 0.071f * s, z - 0.0065f * s, 0.011f * s, 0.0017f * s, 0.0085f * s, new float[]{0.8f, -0.6f, 0f, 0.6f, 0.8f, 0f, 0f, 0f, 1f}, pale ? 0x6A5A48 : 0xB9A78C, DrawList.PLAIN);
                ball(d, x, y + 0.0855f * s, z, 0.0048f * s, 0.0048f * s, COPPER);
                break;
            case Chess.QUEEN:
                rod(d, x, y, z, s, 0.013f, 0.038f, 0.0185f, low);
                rod(d, x, y, z, s, 0.038f, 0.060f, 0.0125f, low);
                rod(d, x, y, z, s, 0.058f, 0.063f, 0.0195f, COPPER);
                rod(d, x, y, z, s, 0.063f, 0.077f, 0.0185f, c);
                for (int k = 0; k < 6; k++) {
                    float a = (float) (k * Math.PI / 3);
                    ball(d, x + 0.0155f * s * (float) Math.cos(a), y + 0.0795f * s, z + 0.0155f * s * (float) Math.sin(a), 0.0055f * s, 0.0055f * s, c);
                }
                ball(d, x, y + 0.082f * s, z, 0.0078f * s, 0.0085f * s, COPPER);
                break;
            default:
                rod(d, x, y, z, s, 0.013f, 0.042f, 0.0195f, low);
                rod(d, x, y, z, s, 0.042f, 0.066f, 0.0135f, low);
                rod(d, x, y, z, s, 0.064f, 0.069f, 0.0205f, COPPER);
                rod(d, x, y, z, s, 0.069f, 0.085f, 0.0185f, c);
                rod(d, x, y, z, s, 0.085f, 0.090f, 0.0105f, edge);
                d.box(x, y + 0.103f * s, z, 0.0036f * s, 0.0135f * s, 0.0036f * s, null, COPPER, DrawList.PAINT);
                d.box(x, y + 0.105f * s, z, 0.0105f * s, 0.0036f * s, 0.0036f * s, null, COPPER, DrawList.PAINT);
                break;
        }
    }

    /** The table and the two chairs, the town's for good; what stands in her way into walls. */
    static void furnish(City.Cell c) {
        DrawList d = c.boxes;
        float y = City.WALK_TOP;
        d.box(X, TOP - 0.02f, Z, HALF_A, 0.02f, HALF_B, null, WALNUT, DrawList.WOOD);
        for (int e = -1; e <= 1; e += 2) {
            c.detail.box(X + e * (HALF_A + 0.002f), TOP - 0.02f, Z, 0.004f, 0.007f, HALF_B, null, COPPER, DrawList.PAINT);
            // (none on her edge: words lie over it)
            if (e > 0) c.detail.box(X, TOP - 0.02f, Z + HALF_B + 0.002f, HALF_A, 0.007f, 0.004f, null, COPPER, DrawList.PAINT);
            for (int g = -1; g <= 1; g += 2)
                d.box(X + e * (HALF_A - 0.05f), y + (HIGH - 0.04f) * 0.5f, Z + g * (HALF_B - 0.05f), 0.025f, (HIGH - 0.04f) * 0.5f, 0.025f, null, WALNUT, DrawList.WOOD);
            // the chairs: a rush seat, a back of two slats
            float cz = Z + (e > 0 ? HIS_B + 0.02f : HER_B - 0.02f);
            d.box(X, y + SEAT - 0.02f, cz, 0.21f, 0.02f, 0.2f, null, 0xD8B878, DrawList.GRAIN);
            for (int g = -1; g <= 1; g += 2) {
                d.box(X + g * 0.195f, y + 0.46f, cz + e * 0.19f, 0.016f, 0.46f, 0.016f, null, 0x8A5E3C, DrawList.WOOD);
                d.box(X + g * 0.195f, y + (SEAT - 0.02f) * 0.5f, cz - e * 0.18f, 0.016f, (SEAT - 0.02f) * 0.5f, 0.016f, null, 0x8A5E3C, DrawList.WOOD);
                c.detail.box(X, y + SEAT + 0.27f + g * 0.1f, cz + e * 0.19f, 0.18f, 0.035f, 0.01f, null, 0x8A5E3C, DrawList.WOOD);
            }
            c.wall(X - 0.23f, cz - 0.22f, X + 0.23f, cz + 0.22f, y + (e > 0 ? 1.3f : 0.92f));
        }
        // a woven rug under them, two lines round it
        c.detail.box(X, y + 0.028f, Z - 0.05f, 1.1f, 0.006f, 1.75f, null, 0x6E3430, DrawList.MATTE);
        c.detail.box(X, y + 0.031f, Z - 0.05f, 1.0f, 0.006f, 1.65f, null, 0xC9A06A, DrawList.MATTE);
        c.detail.box(X, y + 0.034f, Z - 0.05f, 0.95f, 0.006f, 1.6f, null, 0x6E3430, DrawList.MATTE);
        // the board let into it: a frame of walnut, a line of copper, the squares
        float half = SQ * 4f, m = TOP + THICK * 0.5f;
        for (int e = -1; e <= 1; e += 2) {
            c.detail.box(X, m, Z + e * (half + RIM * 0.5f), half + RIM, THICK * 0.5f + 0.002f, RIM * 0.5f, null, Street.scale(WALNUT, 0.8f), DrawList.WOOD);
            c.detail.box(X + e * (half + RIM * 0.5f), m, Z, RIM * 0.5f, THICK * 0.5f + 0.002f, half, null, Street.scale(WALNUT, 0.8f), DrawList.WOOD);
            c.detail.box(X, m + 0.002f, Z + e * (half + 0.004f), half + 0.006f, THICK * 0.5f + 0.001f, 0.0022f, null, COPPER, DrawList.PAINT);
            c.detail.box(X + e * (half + 0.004f), m + 0.002f, Z, 0.0022f, THICK * 0.5f + 0.001f, half + 0.006f, null, COPPER, DrawList.PAINT);
        }
        c.detail.box(X, m - 0.001f, Z, half, THICK * 0.5f, half, null, LIGHT, DrawList.PAINT);
        for (int s = 0; s < 64; s++)
            if (((s >> 3) + s & 1) == 0)
                c.detail.box(X + ((s & 7) - 3.5f) * SQ, m, Z + ((s >> 3) - 3.5f) * SQ, SQ * 0.5f, THICK * 0.5f, SQ * 0.5f, null, Street.scale(TEAL, 0.95f + 0.1f * ((s * 7 + 3) % 5) / 4f), DrawList.PAINT);
        c.wall(X - HALF_A, Z - HALF_B, X + HALF_A, Z + HALF_B, TOP);
    }

    private static final float[] AT = new float[3];

    private void lamp(DrawList d, int s, float r, int col) {
        d.ellipsoid(sx(s), FACE + 0.0008f, sz(s), 0.0013f, r, r, UPRIGHT, col, DrawList.GLOW);
    }

    private void plate(DrawList d, int s, int col, float k) {
        int c = ((s >> 4) + s & 1) == 0 ? TEAL : LIGHT;
        d.box(sx(s), TOP + THICK + 0.0002f, sz(s), SQ * 0.5f, 0.0007f, SQ * 0.5f, null, Street.mix(c, col, k), DrawList.PAINT);
    }

    @Override
    void draw(DrawList d, Indoors in, boolean playing) {
        float w = herWhite ? 1f : -1f;
        boolean going = state == GOING || state == WRONG_ONE;
        int from = going ? move & 255 : state == CHOOSING ? up : -1, to = going ? move >> 8 & 255 : state == CHOOSING ? move : -1;
        float k = state == CHOOSING ? 1f : along * along * (3f - 2f * along);
        if (playing) {
            if (lastFrom >= 0) {
                plate(d, lastFrom, 0xD9A45E, 0.35f);
                plate(d, lastTo, 0xD9A45E, 0.45f);
            }
            if (state != GOING && game.check()) plate(d, game.king(game.white), 0xD8492E, 0.75f);
        }
        for (int s = 0; s < 120; s++) {
            if ((s & 0x88) != 0 || game.at[s] == 0 || s == from) continue;
            // the one to be taken: there till the other is nearly down on it
            if (s == to && k > 0.8f) continue;
            if (going && to == game.over && Math.abs(game.at[from]) == Chess.PAWN && s == to - (game.white ? 16 : -16) && k > 0.8f) continue;
            float x = sx(s), z = sz(s);
            // the rook goes with its king
            if (going && Math.abs(game.at[from]) == Chess.KING && Math.abs(to - from) == 2 && (s == from + 3 && to > from || s == from - 4 && to < from)) {
                int rt = (from + to) / 2;
                x += (sx(rt) - x) * k;
                z += (sz(rt) - z) * k;
            }
            float lift = playing && s == up ? 0.014f + 0.003f * (float) Math.sin(clock * 5f) : 0f;
            man(d, game.at[s], x, FACE + lift, z, 1f, game.at[s] > 0 ? w : -w);
        }
        if (from >= 0) {
            int p = game.at[from];
            if (move >> 16 > 0 && state != CHOOSING && k > 0.97f) p = (move >> 16) * (p > 0 ? 1 : -1);
            float high = (Math.abs(p) == Chess.KNIGHT ? 0.1f : 0.02f) * 4f * k * (1f - k) + (game.at[to] != 0 ? 0.05f * k * (1f - k) * 4f : 0f);
            man(d, p, sx(from) + (sx(to) - sx(from)) * k, FACE + high, sz(from) + (sz(to) - sz(from)) * k, 1f, p > 0 ? w : -w);
        }
        // the taken, in a row each, small, on the side of the one who took them
        for (int e = 0; e < 2; e++) {
            int n = e == 0 ? offHisN : offHersN;
            int[] what = e == 0 ? offHis : offHers;
            if (e == 0 && state == CHOOSING) continue;
            for (int i = 0; i < n; i++) {
                float q = i == n - 1 && offByHer == (e == 0) ? Math.min(1f, (clock - offAt) / OFF) : 1f;
                q = q * q * (3f - 2f * q);
                float side = e == 0 ? 1f : -1f, x = X + side * (-0.25f + i * 0.0345f), z = Z - side * ROW_B;
                if (q < 1f && lastTo >= 0) {
                    x = sx(lastTo) + (x - sx(lastTo)) * q;
                    z = sz(lastTo) + (z - sz(lastTo)) * q;
                }
                man(d, what[i], x, TOP + 0.12f * 4f * q * (1f - q), z, 1f - 0.5f * q, what[i] > 0 ? w : -w);
            }
        }
        if (!playing) return;
        float beat = 0.5f + 0.5f * (float) Math.sin(clock * 4.2f);
        if (state == HERS) {
            if (up >= 0) {
                lamp(d, up, 0.031f, 0xFFB45A);
                for (int m : can) {
                    if ((m & 255) != up || m >> 16 > 0 && m >> 16 != Chess.QUEEN) continue;
                    int s = m >> 8 & 255;
                    lamp(d, s, game.at[s] != 0 ? 0.0325f + 0.0015f * beat : 0.0115f + 0.002f * beat, game.at[s] != 0 ? 0xE5703A : 0xFFC877);
                }
            } else if (asked > 0 && hint != 0) {
                lamp(d, hint & 255, 0.031f + 0.002f * beat, 0x7FE0C0);
                if (asked > 1) lamp(d, hint >> 8 & 255, 0.02f + 0.003f * beat, 0x7FE0C0);
            }
        } else if (state == CHOOSING) {
            for (int i = 0; i < 4; i++) {
                float x = X + (i - 1.5f) * 0.12f, z = Z - ROW_B + 0.004f;
                d.ellipsoid(x, TOP + 0.001f, z, 0.0015f, 0.034f + 0.002f * beat, 0.034f + 0.002f * beat, UPRIGHT, 0xFFC877, DrawList.GLOW);
                man(d, (Chess.QUEEN - i) * (herWhite ? 1 : -1), x, TOP + 0.002f, z, 1.1f, 1f);
                if (d.project(x, TOP + 0.045f, z, AT)) {
                    pickX[i] = AT[0];
                    pickY[i] = AT[1];
                }
            }
        }
        for (int s = 0; s < 120; s++) {
            if ((s & 0x88) != 0) continue;
            // a man of hers is touched where it is seen, half way up; a square on the board
            boolean mine = game.at[s] != 0 && game.at[s] > 0 == herWhite;
            if (d.project(sx(s), FACE + (game.at[s] != 0 ? TALL[Math.abs(game.at[s])] * (mine ? 0.4f : 0.25f) : 0f), sz(s), AT)) {
                seenX[s] = AT[0];
                seenY[s] = AT[1];
            }
        }
        seenSize = Math.abs(seenX[Chess.square("e4")] - seenX[Chess.square("d4")]);
    }

    /** Jose on his chair: his arms on the table's edge, his head over the board; his hand out to a man of his and back. */
    @Override
    void other(DrawList d, Indoors in, boolean playing) {
        if (FolkPack.town == null || !Frida.ready()) return;
        float breath = 0.011f * (float) Math.sin(clock * 1.35f), k = 0f, hx = 0f, hy = 0f, hz = 0f;
        boolean his = game.white != herWhite;
        if (playing && (state == REACHING || state == GOING && his || state == BACK)) {
            int a = state == BACK ? lastTo : move & 255, b = state == GOING ? move >> 8 & 255 : a;
            float q = state == GOING ? along * along * (3f - 2f * along) : 0f;
            hx = sx(a) + (sx(b) - sx(a)) * q;
            hz = sz(a) + (sz(b) - sz(a)) * q;
            hy = TALL[Math.abs(game.at[a])] + (state == GOING ? (Math.abs(game.at[a]) == Chess.KNIGHT ? 0.1f : 0.03f) * 4f * q * (1f - q) : 0f);
            k = state == REACHING ? Math.min(1f, t / REACH) : state == BACK ? 1f - Math.min(1f, t / RETURN) : 1f;
            k = k * k * (3f - 2f * k);
        }
        boolean rightOne = hx >= X;
        float[] right = new float[3], left = new float[3];
        for (int e = -1; e <= 1; e += 2) {
            float q = e > 0 == rightOne ? k : 0f, ox = X + e * 0.27f, oz = Z + HALF_B + 0.02f;
            float[] p = e > 0 ? right : left;
            p[0] = ox + (hx - ox) * q;
            p[1] = TOP + 0.05f + (hy + 0.045f) * q + 0.05f * 4f * q * (1f - q);
            p[2] = oz + (hz + 0.085f - oz) * q;
        }
        float far = Math.max(0f, Math.min(1f, (Z + 0.28f - hz) / 0.5f)) * k;
        float glance = playing && state != HERS ? 0f : Math.max(0f, (float) Math.sin(clock * 0.47f) - 0.5f) * 1.5f;
        float size = FolkPack.town.size[JOSE], y = City.WALK_TOP + SEAT - Walkers.HIPS * size;
        FolkPack.player(d, JOSE, X, y, Z + HIS_B, (float) Math.PI + (float) Math.PI, 1f, 0.14f + 0.13f * k + 0.55f * far + breath, 0.44f - 0.38f * glance - 0.32f * far,
                0.11f * (float) Math.sin(clock * 0.58f), left, right);
    }

    // ---- over the frame ----

    @Override
    void flat(Px f, int w, int h, boolean first) {
        boolean hers = state != OVER && game.white == herWhite;
        name(f, words("chess.jose")[0], 14, 16, state != OVER && !hers);
        if (state != CHOOSING) name(f, words("darts.her")[0], 14, h - 78, hers);
        if (problem >= 0) {
            String n = Lang.lines("mates.number", problem % ChessProblems.COUNT + 1, "")[0];
            PixelFont.draw(f, n, w - 13 - PixelFont.width(n, 1), 21, 1, INK);
            PixelFont.draw(f, n, w - 14 - PixelFont.width(n, 1), 20, 1, CREAM);
        }
        if (sure() && state != OVER) say(f, w, h, words("draughts.sure"));
        else if (state == OVER) say(f, w, h, words(ended == 0 ? game.check() ? "chess.mate" : can.length == 0 ? "chess.stale" : "chess.draw" : game.check() && can.length == 0 ? "chess.mate" : "chess.up"));
        else if (state == CHOOSING) say(f, w, h, words("chess.choose"));
        else if (problem >= 0 && clock - wrongAt < 2.4f) say(f, w, h, words("mates.wrong"));
        else if (problem >= 0 && state != GOING) say(f, w, h, words("mates." + Math.max(1, Math.min(3, leftTo))));
        else if (state == HERS && game.check()) say(f, w, h, words("chess.check"));
        else if (first && made < 4 && state == HERS) say(f, w, h, words("chess.how"));
        if (problem < 0) keys(f, w, h);
        else asks(f, w, h);
    }

    // in a problem there is no flag to raise: a question in its place
    private void asks(Px f, int w, int h) {
        leaveKey(f, h);
        int x = w - KEY_IN - KEY, y = h - KEY_UP;
        plate(f, x, y);
        int c = asked > 0 ? COPPER_INK : CREAM;
        PixelFont.draw(f, "?", x + KEY / 2 - PixelFont.width("?", 3) / 2, y + 6, 3, c);
    }
}
