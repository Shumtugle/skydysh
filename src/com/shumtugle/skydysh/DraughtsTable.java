package com.shumtugle.skydysh;

import java.util.ArrayList;

/**
 * The draughts on the archive's counter, played with David, the clerk on duty: a board of teal and
 * cream in a walnut frame, men of pale and of dark clay, a king with two rings of copper let into
 * it. Seen from her place over the board, David across it, who thinks, reaches over and moves his
 * men by hand. A touch takes up a man of hers, another sets it on a square that is lit; taking on
 * and on, square by square, or at once to the last of them. The men that must take have a ring
 * round them.
 *
 * The rules and David's play are Draughts'. He is no match at first; for each game won he looks a
 * little further, for each lost a little less far. White goes first; the colours change hands each
 * game. The game stays on the board when she goes: whenever she comes back to it, there or from
 * home's list, it goes on.
 */
final class DraughtsTable {
    /** The board's middle on the counter (across, in), its top; a square's side; the frame round it. */
    static final float U = 0f, V = Rooms.AR_COUNTER_V, TOP = Indoors.FLOOR + 1.17f, SQ = 0.075f, RIM = 0.032f, THICK = 0.022f;
    private static final float PIECE = 0.0305f, TALL = 0.0165f, FACE = TOP + THICK + 0.001f;
    // David's stool behind the counter, its seat; how far over the board he leans
    static final float SEAT_V = V + 0.84f, SEAT = 0.72f;

    static final int CREAM = 0xCDBD9D, TEAL = 0x2F5755, WALNUT = 0x5A3D2C, COPPER = 0xC98B51, PALE = 0xEFE4CB, DARK = 0x2C3032;

    /** What goes on: her turn; a man on its way; David thinking; his hand on the way to a man, back from it; over. */
    static final int HERS = 0, GOING = 1, THINKING = 2, REACHING = 3, BACK = 4, OVER = 5;
    int state = HERS;
    /** What has happened since asked, for the sounds (bits). */
    static final int SET = 1, TOOK = 2, CROWNED = 4, WRONG = 8, UP = 16;
    private int heard;

    Draughts game = new Draughts();
    boolean herWhite = true;
    /** Each of hers and his made so far, both counted; how the game ended for her: 1 won, -1 lost, 0 a draw. */
    int made, ended;
    /** Gone back from. */
    boolean left;
    /** How good he is: the place in PLAYS. */
    int level;
    // how far he looks and how wide of it he judges, from the first games on
    private static final int[][] PLAYS = {{1, 70}, {2, 60}, {2, 30}, {3, 25}, {4, 16}, {5, 10}, {6, 4}, {8, 0}};
    static final int LEVELS = PLAYS.length;

    private final ArrayList<String> been = new ArrayList<String>();
    private ArrayList<Draughts.Move> can;
    private long seed;
    float clock;
    private float t;

    // hers taken up: the square, or -1; the squares it has been over in this move so far
    private int up = -1;
    private final int[] trail = new int[16];
    private int trailN;
    // the move on its way: which, the leg of it, how far along; the squares its taken men stood on, gone one by one
    private Draughts.Move move;
    private int leg;
    private float along;
    private int carried;
    private float crownAt = -9f;
    private int lastFrom = -1, lastTo = -1;
    // what is taken, on its way off the board: the square, the man, since when, whose
    private final int[] offAt = new int[24], offWhat = new int[24];
    private final float[] offSince = new float[24];
    private int offN;
    private Thread thinker;
    private volatile Draughts.Move thought;
    private float wrongAt = -9f;
    private boolean mustTake;
    // the white flag touched once: again within so long, and the game is given up
    private float flagAt = -9f;
    static final float FLAG_WAIT = 3f;

    private static final float LEG = 0.26f, HIS_LEG = 0.34f, REACH = 0.5f, RETURN = 0.45f, THINK = 0.9f, OFF = 0.5f, END = 1.1f;

    DraughtsTable(long seed, int level) {
        this.seed = seed;
        this.level = Math.max(0, Math.min(LEVELS - 1, level));
        begin();
    }

    // ---- kept between games ----

    /** The position in so many whole numbers: what stands on the board, eight squares to each, then the rest. */
    int[] kept() {
        int[] k = new int[5];
        for (int s = 0; s < 32; s++) k[s >> 3] |= (game.at[s] + 2) << (s & 7) * 3;
        k[4] = state == OVER ? 0 : 1 | (game.white ? 2 : 0) | (herWhite ? 4 : 0) | game.quiet << 3 | Math.min(made, 0xFFFFF) << 9;
        return k;
    }

    /** The game kept, to go on with; false if there is none, or it makes no sense. */
    boolean take(int[] k) {
        if ((k[4] & 1) == 0) return false;
        Draughts g = new Draughts();
        for (int s = 0; s < 32; s++) {
            int p = (k[s >> 3] >> (s & 7) * 3 & 7) - 2;
            if (p > 2) return false;
            g.at[s] = (byte) p;
        }
        g.white = (k[4] & 2) != 0;
        g.quiet = k[4] >> 3 & 63;
        if (g.moves().isEmpty()) return false;
        game = g;
        herWhite = (k[4] & 4) != 0;
        made = k[4] >>> 9;
        begin();
        return true;
    }

    /** A new game, she white or not. */
    void fresh(boolean white) {
        game = new Draughts();
        herWhite = white;
        made = 0;
        lastFrom = lastTo = -1;
        begin();
    }

    private void begin() {
        been.clear();
        been.add(game.key());
        up = -1;
        trailN = 0;
        offN = 0;
        next();
    }

    /** Whose turn it is now, or the end. */
    private void next() {
        t = 0f;
        can = game.moves();
        int same = 0;
        String k = game.key();
        for (String s : been) if (s.equals(k)) same++;
        boolean hers = game.white == herWhite;
        if (can.isEmpty()) finish(hers ? -1 : 1);
        else if (same >= 3 || game.quiet >= 30) finish(0);
        else if (hers) {
            state = HERS;
            mustTake = can.get(0).taken != 0;
        } else {
            state = THINKING;
            final Draughts now = new Draughts(game);
            final int[] play = PLAYS[level];
            final long salt = seed ^ made * 0x9E3779B97F4A7C15L;
            thought = null;
            thinker = new Thread(new Runnable() {
                @Override
                public void run() {
                    thought = Draughts.choose(now, play[0], play[1], salt);
                }
            }, "draughts");
            thinker.start();
        }
    }

    private void finish(int how) {
        state = OVER;
        ended = how;
    }

    /** The game is over, and has been looked at a moment. */
    boolean done() {
        return state == OVER && t > END;
    }

    // ---- as it goes ----

    /** Time gone by with no one at the board: only David breathes. */
    void idle(float dt) {
        clock += dt;
    }

    void update(float dt) {
        clock += dt;
        t += dt;
        for (int k = 0; k < offN; k++) if (clock - offSince[k] > OFF) {
            offN--;
            offAt[k] = offAt[offN];
            offWhat[k] = offWhat[offN];
            offSince[k] = offSince[offN];
            k--;
        }
        switch (state) {
            case THINKING:
                if (t < THINK + 0.5f * (float) Math.abs(Math.sin(made * 1.7f))) break;
                try {
                    thinker.join();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                if (thought == null) break;
                move = thought;
                t = 0f;
                state = REACHING;
                break;
            case REACHING:
                if (t >= REACH) {
                    heard |= UP;
                    set(move, 0);
                }
                break;
            case GOING:
                along += dt / (game.white == herWhite ? LEG : HIS_LEG);
                if (along >= 1f) legDone();
                break;
            case BACK:
                if (t >= RETURN) next();
                break;
            default:
                break;
        }
    }

    /** A man set going from the leg-th square of its way (from the first, as it stands on the board; on from a later one, as it has become). */
    private void set(Draughts.Move m, int from) {
        move = m;
        leg = from;
        along = 0f;
        if (from == 0) carried = game.at[m.from()];
        state = GOING;
    }

    private void legDone() {
        leg++;
        along = 0f;
        int at = move.way[leg];
        heard |= SET;
        // over whom it came: gone from the board's look now, from the game when the move is over
        int over = over(move.way[leg - 1], at);
        if (over >= 0 && (move.taken >> over & 1) != 0) {
            offAt[offN] = over;
            offWhat[offN] = game.at[over];
            offSince[offN] = clock;
            offN = Math.min(offN + 1, offAt.length - 1);
            heard |= TOOK;
        }
        if (Math.abs(carried) == Draughts.MAN && Draughts.row(at) == (carried > 0 ? 7 : 0)) {
            carried *= 2;
            crownAt = clock;
            heard |= CROWNED;
        }
        boolean hers = game.white == herWhite;
        if (leg < move.way.length - 1) {
            if (hers && leg >= trailN - 1) {
                // set down between one and the next: where on to is hers to say
                state = HERS;
                t = 0f;
            }
            return;
        }
        game.make(move);
        lastFrom = move.from();
        lastTo = move.to();
        made++;
        been.add(game.key());
        up = -1;
        trailN = 0;
        if (hers) next();
        else {
            state = BACK;
            t = 0f;
        }
    }

    /** The square with a man on it between two on a line; -1 if none. */
    private int over(int a, int b) {
        int r = Draughts.row(a), c = Draughts.col(a), dr = Draughts.row(b) > r ? 1 : -1, dc = Draughts.col(b) > c ? 1 : -1;
        for (r += dr, c += dc; r != Draughts.row(b); r += dr, c += dc) {
            int s = Draughts.square(r, c);
            if (game.at[s] != 0 && s != move.from()) return s;
        }
        return -1;
    }

    /** The bits of what has happened since the last time asked. */
    int heard() {
        int h = heard;
        heard = 0;
        return h;
    }

    // ---- her finger ----

    /** Where the squares were in the last frame (x, y), and how near one a finger counts. */
    private final float[] seenX = new float[32], seenY = new float[32];
    private float seenSize = 26f;

    /** A finger down on the frame. */
    void touch(float x, float y, int w, int h) {
        if (onLeave(x, y, h)) {
            left = true;
            return;
        }
        if (onFlag(x, y, w, h) && state != OVER) {
            if (clock - flagAt < FLAG_WAIT) {
                finish(-1);
                t = 0f;
            } else flagAt = clock;
            return;
        }
        flagAt = -9f;
        if (state != HERS) return;
        int s = -1;
        float near = seenSize * 0.8f;
        for (int k = 0; k < 32; k++) {
            // (squares are lower than they are wide)
            float dx = seenX[k] - x, dy = (seenY[k] - y) * 1.15f, dd = (float) Math.sqrt(dx * dx + dy * dy);
            if (dd < near) {
                near = dd;
                s = k;
            }
        }
        if (s >= 0) square(s);
    }

    /** A square touched, on her turn. */
    void square(int s) {
        if (state != HERS) return;
        if (up >= 0) {
            Draughts.Move whole = null;
            for (Draughts.Move m : can) {
                if (!along(m)) continue;
                // the next square of a way; or the last one, all the way at once
                if (m.way[trailN] == s) {
                    whole = m;
                    trail[trailN++] = s;
                    set(m, trailN - 2);
                    // the way there is the same for all that begin so; which, the next touches say
                    return;
                }
                if (m.to() == s && whole == null) whole = m;
            }
            if (whole != null) {
                int from = trailN - 1;
                for (int k = trailN; k < whole.way.length; k++) trail[k] = whole.way[k];
                trailN = whole.way.length;
                set(whole, from);
                return;
            }
        }
        // in the middle of taking there is no other man to take up
        if (trailN > 1) {
            wrong();
            return;
        }
        boolean mine = game.at[s] != 0 && game.at[s] > 0 == herWhite;
        if (!mine) {
            up = -1;
            trailN = 0;
            return;
        }
        if (s == up) {
            up = -1;
            trailN = 0;
            return;
        }
        for (Draughts.Move m : can)
            if (m.from() == s) {
                up = s;
                trail[0] = s;
                trailN = 1;
                heard |= UP;
                return;
            }
        up = -1;
        trailN = 0;
        wrong();
    }

    private void wrong() {
        wrongAt = clock;
        heard |= WRONG;
    }

    /** Whether a move begins by the squares she has been over so far. */
    private boolean along(Draughts.Move m) {
        if (m.way.length <= trailN) return false;
        for (int k = 0; k < trailN; k++) if (m.way[k] != trail[k]) return false;
        return true;
    }

    /** For the desktop stand: a move of hers as one who looks so far would play it, made by touches; false if it is not her turn. */
    boolean standPlay(int ahead) {
        if (state != HERS) return false;
        if (trailN > 1) {
            for (Draughts.Move m : can)
                if (along(m)) {
                    square(m.way[trailN]);
                    return true;
                }
            return false;
        }
        Draughts.Move m = Draughts.choose(game, ahead, 0, 7L);
        square(m.from());
        square(m.way[1]);
        return true;
    }

    /** For the desktop stand: where a square is in the frame, by its name (a letter across, a number up from white's side). */
    boolean standWhere(String name, float[] out) {
        int s = Draughts.square(name.charAt(1) - '1', name.charAt(0) - 'a');
        if (s < 0) return false;
        out[0] = seenX[s];
        out[1] = seenY[s];
        return true;
    }

    // ---- the keys at the frame's foot: off, and the white flag ----
    private static final int KEY = 34, KEY_IN = 10, KEY_UP = 56;

    static boolean onLeave(float x, float y, int h) {
        return x < KEY_IN + KEY + 8 && y > h - KEY_UP - 8 && y < h - KEY_UP + KEY + 8;
    }

    static boolean onFlag(float x, float y, int w, int h) {
        return x > w - KEY_IN - KEY - 8 && y > h - KEY_UP - 8 && y < h - KEY_UP + KEY + 8;
    }

    // ---- as it is seen ----

    /** Her eye over the board: where, the way it looks, how steep, into e; gives the lens. */
    static float eye(Indoors in, float[] e, int w) {
        float v = V - 0.60f;
        e[0] = in.wx(U, v);
        e[1] = TOP + 1.06f;
        e[2] = in.wz(U, v);
        e[3] = in.heading(0f, 1f);
        e[4] = -0.88f;
        return w * 1.62f;
    }

    /** The light close over the board: a lamp's, its shadows fine enough for the men. */
    static void light(DrawList d, Indoors in) {
        float x = in.wx(U, V), z = in.wz(U, V);
        float ax = in.wx(1f, 0f) - in.wx(0f, 0f), az = in.wz(1f, 0f) - in.wz(0f, 0f), bx = in.wx(0f, 1f) - in.wx(0f, 0f), bz = in.wz(0f, 1f) - in.wz(0f, 0f);
        d.sun(-0.45f * ax - 0.35f * bx, 1f, -0.45f * az - 0.35f * bz, x, TOP + 0.1f, z, 2.8f, 2.8f, 2.2f);
        d.sunColor[0] = 0.5f;
        d.sunColor[1] = 0.45f;
        d.sunColor[2] = 0.375f;
        d.spot[0] = in.wx(U, V + 0.1f);
        d.spot[1] = TOP + 0.3f;
        d.spot[2] = in.wz(U, V + 0.1f);
        d.spot[3] = 2.2f;
        d.spot[4] = 0.4f;
    }

    // which way across is right for one looking in from the counter's front
    private static float right(Indoors in) {
        float h = in.heading(0f, 1f), rx = (float) Math.cos(h), rz = -(float) Math.sin(h);
        return (in.wx(1f, 0f) - in.wx(0f, 0f)) * rx + (in.wz(1f, 0f) - in.wz(0f, 0f)) * rz > 0f ? 1f : -1f;
    }

    private float side = 1f;

    /** The middle of a square, across and in. */
    private float su(int s) {
        int c = herWhite ? Draughts.col(s) : 7 - Draughts.col(s);
        return U + side * (c - 3.5f) * SQ;
    }

    private float sv(int s) {
        int r = herWhite ? Draughts.row(s) : 7 - Draughts.row(s);
        return V + (r - 3.5f) * SQ;
    }

    private static final float[] UPRIGHT = {0f, -1f, 0f, 1f, 0f, 0f, 0f, 0f, 1f};

    private static void disc(DrawList d, Indoors in, float u, float y, float v, float r, float high, int col, int stuff) {
        d.ellipsoid(in.wx(u, v), y + high * 0.5f, in.wz(u, v), high * 0.5f, r, r, UPRIGHT, col, stuff);
    }

    /** A man, or a king with its rings, its foot at y. */
    private static void man(DrawList d, Indoors in, int what, float u, float y, float v, float size) {
        int col = what > 0 ? PALE : DARK, edge = Street.scale(col, what > 0 ? 0.86f : 1.35f), low = Street.scale(col, what > 0 ? 0.88f : 1.45f);
        float r = PIECE * size, h = TALL * size;
        disc(d, in, u, y, v, r, h * 0.8f, edge, DrawList.ROD);
        disc(d, in, u, y, v, r * 0.88f, h, col, DrawList.ROD);
        if (Math.abs(what) == Draughts.KING) {
            disc(d, in, u, y, v, r * 0.76f, h * 1.22f, COPPER, DrawList.ROD);
            disc(d, in, u, y, v, r * 0.6f, h * 1.44f, col, DrawList.ROD);
            disc(d, in, u, y, v, r * 0.4f, h * 1.66f, COPPER, DrawList.ROD);
            disc(d, in, u, y, v, r * 0.22f, h * 1.88f, col, DrawList.ROD);
        } else {
            disc(d, in, u, y, v, r * 0.66f, h * 1.16f, low, DrawList.ROD);
            disc(d, in, u, y, v, r * 0.5f, h * 1.34f, col, DrawList.ROD);
        }
    }

    private static final float[] ALL = new float[3], REST = new float[3];

    /** The board and all on it; playing, what is lit on it too, and where the squares are in the frame. */
    void draw(DrawList d, Indoors in, boolean playing) {
        side = right(in);
        float half = SQ * 4f, y = TOP + THICK * 0.5f;
        // the frame, a line of copper let in round the squares
        for (int e = -1; e <= 1; e += 2) {
            in.box(d, U, y, V + e * (half + RIM * 0.5f), half + RIM, THICK * 0.5f + 0.002f, RIM * 0.5f, WALNUT, DrawList.WOOD);
            in.box(d, U + e * (half + RIM * 0.5f), y, V, RIM * 0.5f, THICK * 0.5f + 0.002f, half, WALNUT, DrawList.WOOD);
            in.box(d, U, y + 0.002f, V + e * (half + 0.004f), half + 0.006f, THICK * 0.5f + 0.001f, 0.0022f, COPPER, DrawList.PAINT);
            in.box(d, U + e * (half + 0.004f), y + 0.002f, V, 0.0022f, THICK * 0.5f + 0.001f, half + 0.006f, COPPER, DrawList.PAINT);
        }
        in.box(d, U, y - 0.001f, V, half, THICK * 0.5f, half, CREAM, DrawList.STONE);
        for (int s = 0; s < 32; s++) {
            boolean last = playing && (s == lastFrom || s == lastTo);
            int c = last ? Street.mix(TEAL, 0x7FB0A4, 0.42f) : Street.scale(TEAL, 0.95f + 0.1f * ((s * 7 + 3) % 5) / 4f);
            in.box(d, su(s), y, sv(s), SQ * 0.5f, THICK * 0.5f, SQ * 0.5f, c, DrawList.PAINT);
        }
        boolean going = state == GOING;
        int from = going || trailN > 1 ? move.from() : -1;
        for (int s = 0; s < 32; s++) {
            int p = game.at[s];
            if (p == 0 || s == from) continue;
            boolean off = false;
            if (from >= 0) for (int k = 0; k < leg; k++) off |= over(move.way[k], move.way[k + 1]) == s && (move.taken >> s & 1) != 0;
            if (off) continue;
            float lift = s == up ? 0.012f + 0.003f * (float) Math.sin(clock * 5f) : 0f;
            man(d, in, p, su(s), FACE + lift, sv(s), 1f);
        }
        if (from >= 0) {
            // the man on its way, over what it takes in a leap; between two legs, set down
            int a = move.way[Math.min(leg, move.way.length - 1)], b = going ? move.way[leg + 1] : a;
            float k = going ? along * along * (3f - 2f * along) : 0f;
            float up1 = going ? (move.taken != 0 ? 0.05f : 0.014f) * 4f * along * (1f - along) : 0.012f;
            float u = su(a) + (su(b) - su(a)) * k, v = sv(a) + (sv(b) - sv(a)) * k;
            man(d, in, carried, u, FACE + up1, v, 1f);
        }
        // the taken ones off the board, to the side of the one who took them
        for (int k = 0; k < offN; k++) {
            float q = Math.min(1f, (clock - offSince[k]) / OFF), g = q * q;
            boolean his = offWhat[k] > 0 != herWhite;
            float tu = U + side * (his ? 0.5f : -0.5f), tv = V + (his ? -0.42f : 0.42f);
            man(d, in, offWhat[k], su(offAt[k]) + (tu - su(offAt[k])) * g, FACE + 0.22f * q * (1.1f - q) + 0.004f, sv(offAt[k]) + (tv - sv(offAt[k])) * g, 1f - 0.45f * g);
        }
        if (!playing) return;
        if (state == HERS) {
            float beat = 0.5f + 0.5f * (float) Math.sin(clock * 4.2f);
            if (up >= 0 && trailN > 0) {
                int at = trail[trailN - 1];
                disc(d, in, su(at), FACE - 0.0006f, sv(at), PIECE * 1.17f, 0.0022f, 0xFFB45A, DrawList.GLOW);
                for (Draughts.Move m : can) {
                    if (!along(m)) continue;
                    int to = m.way[trailN];
                    disc(d, in, su(to), FACE - 0.0006f, sv(to), 0.0125f + 0.002f * beat, 0.0026f, 0xFFC877, DrawList.GLOW);
                    // where the whole way of it ends, a smaller light
                    if (m.way.length > trailN + 1) disc(d, in, su(m.to()), FACE - 0.0006f, sv(m.to()), 0.007f, 0.0026f, 0xC98B51, DrawList.GLOW);
                }
            } else if (mustTake) {
                for (Draughts.Move m : can) disc(d, in, su(m.from()), FACE - 0.0006f, sv(m.from()), PIECE * (1.1f + 0.07f * beat), 0.0022f, 0xE58A45, DrawList.GLOW);
            }
        }
        for (int s = 0; s < 32; s++) if (d.project(in.wx(su(s), sv(s)), FACE + TALL * 0.5f, in.wz(su(s), sv(s)), ALL)) {
            seenX[s] = ALL[0];
            seenY[s] = ALL[1];
        }
        seenSize = Math.abs(seenX[1] - seenX[0]) * 0.5f;
    }

    /**
     * David on his stool behind the counter: his arms on its edge, his head over the board; his hand
     * out to a man of his, over the board with it, and back. Not playing, he sits a little further off.
     */
    void david(DrawList d, Indoors in, boolean playing) {
        if (FolkPack.town == null || !Frida.ready()) return;
        side = right(in);
        int m = Rooms.DAVID;
        float breath = 0.012f * (float) Math.sin(clock * 1.4f);
        // his hand: at rest on the counter's edge at his right, or at the man it moves (over it, a little his side)
        REST[0] = 0.24f;
        REST[1] = 0.05f;
        REST[2] = 0.47f;
        float k = 0f, hu = 0f, hv = 0f, hy = 0f;
        if (playing && move != null && (state == REACHING || state == BACK || state == GOING && game.white != herWhite)) {
            int a = move.way[state == REACHING ? 0 : state == BACK ? move.way.length - 1 : leg], b = state == GOING ? move.way[leg + 1] : a;
            float q = state == GOING ? along * along * (3f - 2f * along) : 0f;
            hu = su(a) + (su(b) - su(a)) * q;
            hv = sv(a) + (sv(b) - sv(a)) * q;
            hy = state == GOING ? (move.taken != 0 ? 0.05f : 0.014f) * 4f * along * (1f - along) : 0f;
            k = state == REACHING ? Math.min(1f, t / REACH) : state == BACK ? 1f - Math.min(1f, t / RETURN) : 1f;
            k = k * k * (3f - 2f * k);
        }
        float lift = 0.1f * 4f * k * (1f - k);
        // the hand on that side of the board does it; the other rests
        // (as the figure is built, its right hand is on the right of one who faces it)
        boolean rightOne = side * (hu - U) >= 0f;
        float[] right = new float[3], left = new float[3];
        for (int e = -1; e <= 1; e += 2) {
            float q = k > 0f && e > 0 == rightOne ? k : 0f, ou = U + side * e * REST[0];
            float gu = ou + (hu - ou) * q, gv = V + REST[2] + (hv + 0.085f - V - REST[2]) * q;
            float[] to = e > 0 ? right : left;
            to[0] = in.wx(gu, gv);
            to[1] = TOP + REST[1] + (hy + 0.085f - REST[1]) * q + (q > 0f ? lift : 0f);
            to[2] = in.wz(gu, gv);
        }
        // the further off the man, the further he leans out over the board
        float far = Math.max(0f, Math.min(1f, (V + 0.3f - hv) / 0.56f)) * k;
        float size = FolkPack.town.size[m], y = Indoors.FLOOR + SEAT - Walkers.HIPS * size;
        // his eyes: on the board while he thinks, up at her now and then while she does
        float glance = playing && state != HERS ? 0f : Math.max(0f, (float) Math.sin(clock * 0.45f) - 0.55f) * 1.6f;
        float bend = 0.5f - 0.42f * glance, look = 0.12f * (float) Math.sin(clock * 0.6f);
        FolkPack.player(d, m, in.wx(U, SEAT_V), y, in.wz(U, SEAT_V), in.heading(0f, -1f) + (float) Math.PI, 1f, 0.16f + 0.14f * k + 0.62f * far + breath, bend - 0.4f * far, look, left, right);
    }

    // ---- over the frame ----

    /** Whose turn it is, what each has taken, a word when one is wanted; the keys. */
    void flat(Px f, int w, int h, String her, String his, String[] how, String must, String sure, boolean hint) {
        int cream = 0xFFF4E8D2, ink = 0xFF1C1A20, dim = 0xFF9A9284, copper = 0xFFE0A060;
        int hisY = 16, herY = h - 92;
        boolean hers = state != OVER && game.white == herWhite;
        name(f, his, 14, hisY, state != OVER && !hers, cream, dim, ink, copper);
        name(f, her, 14, herY, hers, cream, dim, ink, copper);
        tally(f, w - 14, hisY + 6, 12 - game.count(herWhite), herWhite);
        tally(f, w - 14, herY + 6, 12 - game.count(!herWhite), !herWhite);
        String[] say = null;
        if (clock - flagAt < FLAG_WAIT && state != OVER) say = new String[] {sure};
        else if (clock - wrongAt < 2.2f && mustTake) say = new String[] {must};
        else if (hint && state == HERS) say = how;
        if (say != null) {
            int lh = 12, y0 = h - 50 - lh * (say.length - 1) / 2;
            for (int k = 0; k < say.length; k++) {
                int x = w / 2 - PixelFont.width(say[k], 1) / 2;
                PixelFont.draw(f, say[k], x + 1, y0 + k * lh + 1, 1, ink);
                PixelFont.draw(f, say[k], x, y0 + k * lh, 1, cream);
            }
        }
        // off: an arrow back; the flag: white, on its staff
        int kx = KEY_IN, ky = h - KEY_UP, cy = ky + KEY / 2;
        plate(f, kx, ky);
        f.rect(kx + 11, cy - 1, kx + KEY - 9, cy + 2, cream);
        for (int k = 0; k < 8; k++) {
            f.rect(kx + 9 + k, cy - k, kx + 12 + k, cy + 1 - k, cream);
            f.rect(kx + 9 + k, cy + k, kx + 12 + k, cy + 1 + k, cream);
        }
        int fx = w - KEY_IN - KEY;
        plate(f, fx, ky);
        int c = clock - flagAt < FLAG_WAIT ? copper : cream;
        f.rect(fx + 10, ky + 8, fx + 12, ky + KEY - 7, c);
        f.rect(fx + 13, ky + 9, fx + 19, ky + 18, c);
        f.rect(fx + 19, ky + 10, fx + 25, ky + 19, c);
    }

    private static void plate(Px f, int x, int y) {
        f.rect(x + 1, y + 2, x + KEY + 1, y + KEY + 2, 0x66000000);
        f.rect(x + 1, y, x + KEY - 1, y + KEY, 0xC0262A30);
        f.rect(x, y + 1, x + KEY, y + KEY - 1, 0xC0262A30);
        f.rect(x + 1, y, x + KEY - 1, y + 1, 0xE0C98B51);
    }

    private static void name(Px f, String s, int x, int y, boolean on, int cream, int dim, int ink, int copper) {
        PixelFont.draw(f, s, x + 13, y + 1, 2, ink);
        PixelFont.draw(f, s, x + 12, y, 2, on ? cream : dim);
        if (on) {
            f.rect(x, y + 5, x + 7, y + 10, ink);
            f.rect(x, y + 4, x + 6, y + 9, copper);
        }
    }

    /** What one has taken: a row of small men from the right, those of the other's colour. */
    private static void tally(Px f, int x1, int y, int n, boolean ofWhite) {
        for (int k = 0; k < Math.min(12, n); k++) {
            int x = x1 - 5 - k * 7;
            int c = ofWhite ? 0xFFEFE4CB : 0xFF3A4044, e = ofWhite ? 0xFF8E8268 : 0xFF9AA0A2;
            f.rect(x - 2, y - 3, x + 3, y + 4, e);
            f.rect(x - 3, y - 2, x + 4, y + 3, e);
            f.rect(x - 2, y - 2, x + 3, y + 3, c);
        }
    }
}
