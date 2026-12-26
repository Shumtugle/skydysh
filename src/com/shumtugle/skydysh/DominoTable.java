package com.shumtugle.skydysh;

/**
 * The dominoes on the town hall's upper floor, played with Sofia of the secretariat: a little table
 * of walnut and green felt by the gallery's balustrade, the hall and its chandeliers behind her.
 * Seen from Freedie's place at it. Her bones lie before her, tipped to her eye; those that go have
 * a light under them. A touch on one lays it, or, when it goes at both ends of the line, takes it
 * up, and a touch on one of the two lights says which. With none that goes, a touch on the stock at
 * the side draws one. Sofia's stand on their edges with their backs to Freedie; she thinks, takes
 * one and lays it by hand.
 *
 * The line grows from the middle both ways: to the right and on round toward Freedie, to the left
 * and on round toward Sofia, a double across it; grown too long for the felt, all of it is laid a
 * little smaller. The rules and Sofia's play are Dominoes'; each game won she plays a step better,
 * each lost a step worse.
 */
final class DominoTable extends Tabletop {
    /** The table's middle in the town hall (across, in), its top over the gallery's floor; its half sizes. */
    static final float V = Rooms.GALLERY_V0 + 1.32f, HIGH = 0.76f, HALF_A = 0.5f, HALF_B = 0.42f;
    /** Where the two sit, so far from its middle; the seats' height. */
    static final float SOFIA_B = 0.72f, HER_B = -0.8f, SEAT = 0.46f;
    /** Sofia, of the town's people: grey, in lilac. */
    static final int SOFIA = 13;

    /** The table's place across: on the side of the secretariat. */
    static float u(Indoors in) {
        return -in.side * 6.75f;
    }

    // a bone: its half width, half length, half thickness
    private static final float W = 0.0205f, L = 0.0415f, T = 0.0062f, GAP = 0.0022f;
    private static final int IVORY = 0xD9CDB2, BACK = 0x7A4B30, PIP = 0x24282A, COPPER = 0xC98B51, FELT = 0x2C5148, WALNUT = 0x5A3D2C;
    // the felt the line has: its middle, its half sizes; where the stock lies, where the two hands
    private static final float MID_A = -0.045f, MID_B = 0.02f, ROOM_A = 0.29f, STOCK_A = 0.355f, STOCK_B = 0.26f, FAR_B = 0.335f, NEAR_B = -0.305f;

    /** What goes on: her turn; a bone on its way; a drawn one on its way; Sofia thinking, reaching for one, drawing hers back; a pass told; over. */
    static final int HERS = 0, LAYING = 1, DRAWING = 2, THINKING = 3, REACHING = 4, BACK_ = 5, PASSING = 6, OVER = 7;
    int state = HERS;
    Dominoes game;
    private long seed;
    private float t;
    int made;
    // which of hers is taken up, both ends open to it; -1 none
    private int up = -1;
    // the bone on its way, where to
    private int going = -1, goingTo;
    private volatile int thought = -1;
    private Thread thinker;
    private float wrongAt = -9f;
    private boolean wrongStock;

    private static final float LAY = 0.34f, DRAW = 0.36f, HERS_LAY = 0.6f, THINK = 0.85f, REACH = 0.45f, RETURN = 0.4f, PASS = 1.5f, END = 2f;

    // the bones as they lie now, each easing to its place: the middle (a right, y up, b away), the way
    // its face looks and the way its length goes (from the lower number to the higher), its size
    private static final int P = 10;
    private final float[] now = new float[Dominoes.BONES * P], from = new float[Dominoes.BONES * P], to = new float[P];
    private boolean settled;
    // where in the frame hers are, the two ends' lights, the stock
    private final float[] seenX = new float[Dominoes.BONES], seenY = new float[Dominoes.BONES], endX = new float[2], endY = new float[2];
    private float stockX, stockY, seenW = 20f;
    // the line laid out: for each bone its middle, whether it lies along a, which way its lower number looks; the lights at the ends
    private final float[] lineA = new float[Dominoes.BONES], lineB = new float[Dominoes.BONES], lineDA = new float[Dominoes.BONES], lineDB = new float[Dominoes.BONES];
    private final float[] endA = new float[2], endB = new float[2];
    private float lineSize = 1f;

    DominoTable(long seed, int level) {
        this.seed = seed;
        this.level = Math.max(0, Math.min(Dominoes.LEVELS - 1, level));
        fresh(true);
    }

    @Override
    int levels() {
        return Dominoes.LEVELS;
    }

    @Override
    void fresh(boolean hersFirst) {
        game = new Dominoes(seed, hersFirst);
        made = 0;
        begin();
    }

    private void begin() {
        up = going = -1;
        settled = false;
        next();
    }

    // ---- kept between games ----

    @Override
    int[] kept() {
        int[] k = new int[10];
        for (int b = 0; b < Dominoes.BONES; b++) {
            if (game.where[b] == Dominoes.HERS) k[1] |= 1 << b;
            if (game.where[b] == Dominoes.THEIRS) k[2] |= 1 << b;
        }
        for (int i = 0; i < game.lineN; i++) k[3 + i / 5] |= (game.line[i] | (game.turned[i] ? 32 : 0)) << i % 5 * 6;
        k[9] = game.lacks[Dominoes.HERS] | game.lacks[Dominoes.THEIRS] << 7;
        k[0] = state == OVER || game.over() ? 0 : 1 | (game.hersTurn ? 2 : 0) | game.lineN << 2 | game.first << 8 | Math.min(made, 255) << 14 | game.passes << 22;
        return k;
    }

    @Override
    boolean take(int[] k) {
        if ((k[0] & 1) == 0) return false;
        Dominoes g = new Dominoes(seed, (k[0] & 2) != 0);
        g.lineN = k[0] >> 2 & 63;
        g.first = k[0] >> 8 & 63;
        g.passes = k[0] >> 22 & 3;
        if (g.lineN > Dominoes.BONES || g.first > g.lineN) return false;
        int laid = 0;
        for (int i = 0; i < g.lineN; i++) {
            int c = k[3 + i / 5] >> i % 5 * 6 & 63;
            g.line[i] = c & 31;
            g.turned[i] = (c & 32) != 0;
            if (g.line[i] >= Dominoes.BONES || (laid >> g.line[i] & 1) != 0) return false;
            laid |= 1 << g.line[i];
        }
        if ((k[1] & k[2]) != 0 || (laid & (k[1] | k[2])) != 0) return false;
        // the stock in the order this game's shuffle left it, of what is not elsewhere
        int[] order = g.stock.clone();
        g.stockN = 0;
        for (int b : order) if (((k[1] | k[2] | laid) >> b & 1) == 0) g.stock[g.stockN++] = b;
        for (int b = 0; b < Dominoes.BONES; b++)
            g.where[b] = (k[1] >> b & 1) != 0 ? Dominoes.HERS : (k[2] >> b & 1) != 0 ? Dominoes.THEIRS : (laid >> b & 1) != 0 ? Dominoes.LAID : Dominoes.STOCK;
        g.lacks[Dominoes.HERS] = k[9] & 127;
        g.lacks[Dominoes.THEIRS] = k[9] >> 7 & 127;
        if (g.over()) return false;
        game = g;
        made = k[0] >> 14 & 255;
        begin();
        return true;
    }

    // ---- as it goes ----

    private void next() {
        t = 0f;
        going = -1;
        if (game.over()) {
            state = OVER;
            ended = game.ended();
            return;
        }
        if (!game.canGo() && game.stockN == 0) {
            state = PASSING;
            return;
        }
        if (game.hersTurn) {
            state = HERS;
            return;
        }
        state = THINKING;
        if (!game.canGo()) return;
        final Dominoes g = new Dominoes(game);
        final int good = level;
        final long salt = seed ^ (made + 1) * 0x9E3779B97F4A7C15L;
        thought = -1;
        thinker = new Thread(new Runnable() {
            @Override
            public void run() {
                thought = Dominoes.choose(g, good, salt);
            }
        }, "dominoes");
        thinker.start();
    }

    @Override
    boolean done() {
        return state == OVER && t > END;
    }

    @Override
    void update(float dt) {
        clock += dt;
        t += dt;
        ease(dt);
        switch (state) {
            case LAYING:
                if (t >= (game.hersTurn ? LAY : HERS_LAY)) {
                    boolean hers = game.hersTurn;
                    game.lay(going, goingTo);
                    made++;
                    heard |= SET;
                    if (hers || game.over()) next();
                    else {
                        state = BACK_;
                        t = 0f;
                    }
                }
                break;
            case DRAWING:
                if (t >= DRAW) {
                    heard |= UP;
                    next();
                }
                break;
            case THINKING:
                if (!game.canGo()) {
                    // from the stock, one and another, till one goes
                    if (t >= 0.45f) drawOne();
                    break;
                }
                if (t < THINK + 0.6f * (float) Math.abs(Math.sin(made * 2.3f))) break;
                try {
                    thinker.join();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                if (thought < 0) break;
                going = thought % Dominoes.BONES;
                goingTo = thought / Dominoes.BONES;
                state = REACHING;
                t = 0f;
                break;
            case REACHING:
                if (t >= REACH) {
                    heard |= UP;
                    start();
                }
                break;
            case BACK_:
                if (t >= RETURN) next();
                break;
            case PASSING:
                if (t >= PASS) {
                    game.pass();
                    next();
                }
                break;
            default:
                break;
        }
    }

    /** The bone that is to go, on its way from where it lies. */
    private void start() {
        System.arraycopy(now, going * P, from, going * P, P);
        state = LAYING;
        t = 0f;
        up = -1;
    }

    private void drawOne() {
        going = game.draw();
        System.arraycopy(now, going * P, from, going * P, P);
        state = DRAWING;
        t = 0f;
        up = -1;
    }

    // ---- her finger ----

    @Override
    void touch(float x, float y, int w, int h) {
        if (onLeave(x, y, h)) {
            left = true;
            return;
        }
        if (onFlag(x, y, w, h) && state != OVER) {
            if (sure()) {
                state = OVER;
                ended = -1;
                t = 0f;
            } else flagAt = clock;
            return;
        }
        flagAt = -9f;
        if (state != HERS) return;
        if (up >= 0)
            for (int s = 0; s < 2; s++)
                if (Math.hypot(endX[s] - x, endY[s] - y) < 24f) {
                    lay(up, s);
                    return;
                }
        int best = -1;
        float near = 1e9f;
        for (int b = 0; b < Dominoes.BONES; b++) {
            if (game.where[b] != Dominoes.HERS) continue;
            float dx = Math.abs(seenX[b] - x), dy = Math.abs(seenY[b] - y);
            if (dy > 34f || dx > Math.max(14f, seenW * 1.2f) || dx >= near) continue;
            near = dx;
            best = b;
        }
        if (best >= 0) bone(best);
        else if (Math.abs(x - stockX) < 34f && Math.abs(y - stockY) < 70f) stock();
        else up = -1;
    }

    /** One of hers touched. */
    void bone(int b) {
        if (state != HERS || game.where[b] != Dominoes.HERS) return;
        boolean r = game.fits(b, Dominoes.RIGHT), l = game.fits(b, Dominoes.LEFT);
        if (!r && !l) {
            up = -1;
            wrong(false);
        } else if (r && l) {
            // which end: hers to say; touched again, put down
            heard |= UP;
            up = up == b ? -1 : b;
        } else lay(b, r ? Dominoes.RIGHT : Dominoes.LEFT);
    }

    void lay(int b, int side) {
        if (state != HERS || !game.fits(b, side)) return;
        going = b;
        goingTo = side;
        start();
    }

    /** The stock touched: one of it hers, if none of hers goes. */
    void stock() {
        if (state != HERS) return;
        if (game.canGo() || game.stockN == 0) wrong(true);
        else {
            heard |= UP;
            drawOne();
        }
    }

    private void wrong(boolean atStock) {
        wrongAt = clock;
        wrongStock = atStock;
        heard |= WRONG;
    }

    @Override
    boolean standPlay(int good) {
        if (state != HERS) return false;
        if (!game.canGo()) {
            stock();
            return true;
        }
        int m = Dominoes.choose(game, good, seed + made);
        bone(m % Dominoes.BONES);
        if (up >= 0) lay(up, m / Dominoes.BONES);
        return true;
    }

    /** For the desktop stand: hers to go, and a bone that goes at both ends (taken up by a touch where it is seen), or none that goes. */
    boolean standAt(boolean both, int w, int h) {
        if (state != HERS || game.lineN == 0) return false;
        if (!both) return !game.canGo() && game.stockN > 0;
        for (int b = 0; b < Dominoes.BONES; b++)
            if (game.where[b] == Dominoes.HERS && game.fits(b, 0) && game.fits(b, 1)) {
                touch(seenX[b], seenY[b], w, h);
                return up == b;
            }
        return false;
    }

    @Override
    String stands() {
        return "dominoes: laid " + game.lineN + ", state " + state + ", hers " + game.count(Dominoes.HERS) + " Sofia's " + game.count(Dominoes.THEIRS) + " stock " + game.stockN
                + ", ended " + ended + ", level " + level;
    }

    @Override
    String[] report() {
        String[] r = Lang.lines(ended > 0 ? "report.dominoes.won" : ended < 0 ? "report.dominoes.lost" : "report.dominoes.drawn", game.points(Dominoes.HERS),
                String.valueOf(game.points(Dominoes.THEIRS)));
        return r;
    }

    // ---- the line laid out ----

    /** Where each bone of the line lies, at the largest size it all goes on the felt at; and one more (b at end side; -1 none), as it would lie. */
    private void lay() {
        float[] sizes = {1.25f, 1.1f, 0.96f, 0.84f, 0.74f, 0.65f};
        for (float s : sizes) {
            lineSize = s;
            if (arm(1, s) & arm(-1, s)) return;
        }
    }

    // one arm of the line, from the first bone on: to the right and round toward her (1), or to the left and round toward Sofia (-1)
    private boolean arm(int way, float s) {
        int n = game.lineN;
        float w = W * s, l = L * s, gap = GAP * s;
        if (n == 0) {
            endA[0] = endA[1] = MID_A;
            endB[0] = endB[1] = MID_B;
            return true;
        }
        int f = game.first, b0 = game.line[f];
        boolean dbl = Dominoes.LOW[b0] == Dominoes.HIGH[b0];
        lineA[f] = MID_A;
        lineB[f] = MID_B;
        // (from its lower number to its higher)
        lineDA[f] = dbl ? 0f : 1f;
        lineDB[f] = dbl ? 1f : 0f;
        float a = MID_A + way * ((dbl ? w : l) + gap), b = MID_B;
        int dir = way, down = -way;
        boolean fits = true, corner = false;
        for (int i = f + way; ; i += way) {
            boolean last = i < 0 || i >= n;
            int k = last ? -1 : game.line[i];
            boolean two = !last && Dominoes.LOW[k] == Dominoes.HIGH[k] && !corner;
            float need = (two ? w : l) * 2f + w * 2f + gap;
            boolean turn = dir > 0 ? a + need > MID_A + ROOM_A : a - need < MID_A - ROOM_A;
            // which way it goes on from the end it joins by
            float da, db;
            if (turn && !corner) {
                // down the side: its joined half in the row, the other out of it; the next row under that
                float ca = a + dir * w, cb = b + down * (l - w);
                da = 0f;
                db = down;
                if (last) {
                    end(way, ca, b + down * w * 0.4f);
                    break;
                }
                put(i, ca, cb, da, db, way);
                a = ca + dir * w;
                b = b + down * (l * 2f + gap);
                dir = -dir;
                corner = true;
            } else {
                float ca = a + dir * (two ? w : l);
                da = two ? 0f : dir;
                db = two ? 1f : 0f;
                if (last) {
                    end(way, a + dir * w, b);
                    break;
                }
                put(i, ca, b, da, db, way);
                a = ca + dir * ((two ? w : l) + gap);
                corner = false;
            }
            if (b < NEAR_B + L + W + 0.05f || b > FAR_B - 0.1f) fits = false;
        }
        return fits;
    }

    private void end(int way, float a, float b) {
        int s = way > 0 ? Dominoes.RIGHT : Dominoes.LEFT;
        endA[s] = a;
        endB[s] = b;
    }

    // the bone i of the line, going on along (da, db) from the end it joins by: turned so that number meets number
    private void put(int i, float a, float b, float da, float db, int way) {
        lineA[i] = a;
        lineB[i] = b;
        // along the line from left to right a bone not turned goes from its lower number to its higher
        float s = (game.turned[i] ? -1f : 1f) * way;
        lineDA[i] = da * s;
        lineDB[i] = db * s;
    }

    // ---- as it lies ----

    /** Where a bone is to lie, into to. */
    private void place(int b) {
        int who = game.where[b];
        float a, y, z, na = 0f, ny = 1f, nb = 0f, la = 0f, ly = 0f, lb = 1f, size = 1f;
        if (who == Dominoes.LAID) {
            int i = 0;
            while (game.line[i] != b) i++;
            a = lineA[i];
            z = lineB[i];
            y = T;
            la = lineDA[i];
            lb = lineDB[i];
            size = lineSize;
        } else if (who == Dominoes.HERS) {
            // before her, tipped up to her eye: in the order of their numbers
            int n = game.count(who), i = 0;
            for (int k = 0; k < b; k++) if (game.where[k] == who) i++;
            size = Math.min(1.22f, 0.66f / (n * (W * 2f + 0.007f)));
            a = (i - (n - 1) * 0.5f) * (W * 2f + 0.007f) * size;
            float tip = 0.42f;
            nb = -(float) Math.sin(tip);
            ny = (float) Math.cos(tip);
            lb = (float) Math.cos(tip);
            ly = (float) Math.sin(tip);
            y = L * size * ly + T;
            z = NEAR_B;
            // those that go stand a little forward of the rest
            if (state == HERS && game.lineN > 0 && (game.fits(b, 0) || game.fits(b, 1))) z += 0.013f;
            if (b == up) {
                y += 0.02f;
                z += 0.012f;
            }
        } else if (who == Dominoes.THEIRS) {
            // on their edges before Sofia, their backs to Freedie; the game over, laid down for both to see
            int n = game.count(who), i = 0;
            for (int k = 0; k < b; k++) if (game.where[k] == who) i++;
            size = Math.min(1f, 0.56f / (n * (W * 2f + 0.006f)));
            a = -(i - (n - 1) * 0.5f) * (W * 2f + 0.006f) * size;
            z = FAR_B - 0.05f * (1f - 4f * a * a / 0.3f);
            if (state == OVER) {
                y = T;
                z -= 0.01f;
            } else {
                ny = 0f;
                nb = 1f;
                ly = 1f;
                lb = 0f;
                y = L * size;
            }
        } else {
            // the stock, face down at the side, two and two
            int i = 0;
            while (game.stock[i] != b) i++;
            int row = i / 2;
            a = STOCK_A;
            z = STOCK_B - row * (W * 2f + 0.005f);
            y = T + (i % 2) * (T * 2f + 0.0006f);
            ny = -1f;
            la = 1f;
            lb = 0f;
        }
        to[0] = a;
        to[1] = y;
        to[2] = z;
        to[3] = na;
        to[4] = ny;
        to[5] = nb;
        to[6] = la;
        to[7] = ly;
        to[8] = lb;
        to[9] = size;
    }

    /** All of them on toward their places; the one on its way in an arc of its own. */
    private void ease(float dt) {
        // the line with the one on its way in it, so that it goes to where it will lie
        Dominoes real = game;
        if (state == LAYING) {
            game = new Dominoes(real);
            game.lay(going, goingTo);
        }
        lay();
        float k = settled ? 1f - (float) Math.exp(-dt * 11f) : 1f;
        for (int b = 0; b < Dominoes.BONES; b++) {
            place(b);
            int o = b * P;
            if (b == going && (state == LAYING || state == DRAWING)) {
                float q = Math.min(1f, t / (state == DRAWING ? DRAW : real.hersTurn ? LAY : HERS_LAY));
                q = q * q * (3f - 2f * q);
                for (int c = 0; c < P; c++) now[o + c] = from[o + c] + (to[c] - from[o + c]) * q;
                now[o + 1] += 0.07f * 4f * q * (1f - q);
                // turned over, it goes round on its edge, not through itself
                float over = from[o + 3] * to[3] + from[o + 4] * to[4] + from[o + 5] * to[5];
                if (over < 0f) now[o + 5] += (game.where[b] == Dominoes.THEIRS ? 1f : -1f) * 2f * q * (1f - q);
                float back = from[o + 6] * to[6] + from[o + 7] * to[7] + from[o + 8] * to[8];
                if (back < -0.5f) now[o + 6] += 2f * q * (1f - q) * (Math.abs(to[8]) > 0.5f ? 1f : 0f);
                if (back < -0.5f && Math.abs(to[6]) > 0.5f) now[o + 8] += 2f * q * (1f - q);
            } else for (int c = 0; c < P; c++) now[o + c] += (to[c] - now[o + c]) * k;
        }
        settled = true;
        game = real;
    }

    // ---- as it is seen ----

    // the table's own frame: its middle in the town, the way right for her and the way across to Sofia
    private float ox, oy, oz, rx, rz, fx, fz;

    private void stand(Indoors in) {
        float h = in.heading(0f, -1f);
        ox = in.wx(u(in), V);
        oz = in.wz(u(in), V);
        oy = Indoors.FLOOR + Rooms.GALLERY + HIGH;
        fx = (float) Math.sin(h);
        fz = (float) Math.cos(h);
        rx = fz;
        rz = -fx;
    }

    private float wx(float a, float b) {
        return ox + rx * a + fx * b;
    }

    private float wz(float a, float b) {
        return oz + rz * a + fz * b;
    }

    @Override
    float eye(Indoors in, float[] e, int w) {
        stand(in);
        e[0] = wx(0f, -0.68f);
        e[1] = oy + 1.12f;
        e[2] = wz(0f, -0.68f);
        e[3] = in.heading(0f, -1f);
        e[4] = -0.86f;
        return w * 1.55f;
    }

    @Override
    void light(DrawList d, Indoors in) {
        stand(in);
        // (well from the side, so that no bone, flat or tipped, throws it back to her eye)
        d.sun(-0.95f * rx + 0.1f * fx, 1f, -0.95f * rz + 0.1f * fz, wx(0f, 0.1f), oy + 0.1f, wz(0f, 0.1f), 3f, 3f, 2.4f);
        d.sunColor[0] = 0.56f;
        d.sunColor[1] = 0.5f;
        d.sunColor[2] = 0.41f;
        // a pool of light over the table; the hall below in the dusk behind her
        d.spot[0] = ox;
        d.spot[1] = oy;
        d.spot[2] = oz;
        d.spot[3] = 4.6f;
        d.spot[4] = 0.36f;
    }

    private final float[] rot = new float[9], disc = new float[9];

    /** A bone as it lies now. */
    private void bone(DrawList d, int b) {
        int o = b * P;
        float na = now[o + 3], ny = now[o + 4], nb = now[o + 5], la = now[o + 6], ly = now[o + 7], lb = now[o + 8], s = now[o + 9];
        float n = (float) Math.sqrt(na * na + ny * ny + nb * nb);
        na /= n;
        ny /= n;
        nb /= n;
        float dot = la * na + ly * ny + lb * nb;
        la -= na * dot;
        ly -= ny * dot;
        lb -= nb * dot;
        n = Math.max(1e-4f, (float) Math.sqrt(la * la + ly * ly + lb * lb));
        la /= n;
        ly /= n;
        lb /= n;
        // the face and the length in the town's terms, and across them the width
        float nx = rx * na + fx * nb, nz = rz * na + fz * nb, lx = rx * la + fx * lb, lz = rz * la + fz * lb;
        float cx = ny * lz - nz * ly, cy = nz * lx - nx * lz, cz = nx * ly - ny * lx;
        float x = wx(now[o], now[o + 2]), y = oy + now[o + 1], z = wz(now[o], now[o + 2]);
        turn(rot, cx, cy, cz, nx, ny, nz, lx, ly, lz);
        turn(disc, nx, ny, nz, cx, cy, cz, lx, ly, lz);
        float w = W * s, l = L * s, h = T * s;
        // its back of dark wood, its face of ivory let into it, a line of copper across the middle
        d.box(x - nx * h * 0.45f, y - ny * h * 0.45f, z - nz * h * 0.45f, w, h * 0.55f, l, rot.clone(), BACK, DrawList.WOOD);
        d.box(x + nx * h * 0.55f, y + ny * h * 0.55f, z + nz * h * 0.55f, w * 0.985f, h * 0.45f, l * 0.99f, rot.clone(), IVORY, DrawList.PLAIN);
        if (ny < -0.6f) return;
        float up = h * 1.02f;
        d.box(x + nx * up, y + ny * up, z + nz * up, w * 0.8f, h * 0.06f, w * 0.05f, rot.clone(), COPPER, DrawList.PAINT);
        for (int half = -1; half <= 1; half += 2) {
            int p = half < 0 ? Dominoes.LOW[b] : Dominoes.HIGH[b];
            float mid = half * l * 0.5f, g = w * 0.52f, r = w * 0.17f;
            for (int k = 0; k < 7; k++) {
                if ((PIPS[p] >> k & 1) == 0) continue;
                float pa = (k == 6 ? 0 : k % 2 == 0 ? -1 : 1) * g, pl = mid + (k == 6 ? 0f : (k / 2 - 1) * g);
                d.ellipsoid(x + nx * up + cx * pa + lx * pl, y + ny * up + cy * pa + ly * pl, z + nz * up + cz * pa + lz * pl, h * 0.1f, r, r, disc.clone(), PIP, DrawList.ROD);
            }
        }
    }

    // which of the seven places of a half have a pip, for each number: two by two along it (0 1, 2 3, 4 5), the middle (6)
    private static final int[] PIPS = {0, 64, 1 | 32, 1 | 32 | 64, 1 | 2 | 16 | 32, 1 | 2 | 16 | 32 | 64, 63};

    // a turn whose own x, y, z go along these three
    private static void turn(float[] m, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz) {
        m[0] = ax;
        m[3] = ay;
        m[6] = az;
        m[1] = bx;
        m[4] = by;
        m[7] = bz;
        m[2] = cx;
        m[5] = cy;
        m[8] = cz;
    }

    private static final float[] FLAT = {0f, -1f, 0f, 1f, 0f, 0f, 0f, 0f, 1f};
    private static final float[] AT = new float[3];

    private void lamp(DrawList d, float a, float b, float r, int col) {
        d.ellipsoid(wx(a, b), oy + 0.002f, wz(a, b), 0.002f, r, r, FLAT, col, DrawList.GLOW);
    }

    /** The table and its two chairs, in the hall for good (the bones are laid on it as the game stands). */
    static void furnish(Indoors in, DrawList d) {
        float u = u(in), y = Indoors.FLOOR + Rooms.GALLERY, top = y + HIGH;
        in.box(d, u, top - 0.026f, V, HALF_A, 0.024f, HALF_B, WALNUT, DrawList.WOOD);
        in.box(d, u, top - 0.002f, V, HALF_A - 0.045f, 0.002f, HALF_B - 0.03f, FELT, DrawList.GRAIN);
        for (int e = -1; e <= 1; e += 2) {
            in.box(d, u + e * (HALF_A - 0.022f), top, V, 0.022f, 0.006f, HALF_B, WALNUT, DrawList.WOOD);
            in.box(d, u, top, V + e * (HALF_B - 0.014f), HALF_A, 0.006f, 0.014f, WALNUT, DrawList.WOOD);
            in.box(d, u + e * (HALF_A - 0.045f), top + 0.001f, V, 0.0018f, 0.006f, HALF_B - 0.028f, COPPER, DrawList.PAINT);
            in.box(d, u, top + 0.001f, V + e * (HALF_B - 0.029f), HALF_A - 0.045f, 0.006f, 0.0018f, COPPER, DrawList.PAINT);
            for (int g = -1; g <= 1; g += 2)
                in.box(d, u + e * (HALF_A - 0.05f), y + (HIGH - 0.05f) * 0.5f, V + g * (HALF_B - 0.05f), 0.024f, (HIGH - 0.05f) * 0.5f, 0.024f, WALNUT, DrawList.WOOD);
            // the chairs: a red seat, a gilt back, turned to the table
            float cv = V + (e < 0 ? -SOFIA_B - 0.02f : -HER_B + 0.02f), out = e;
            in.box(d, u, y + SEAT - 0.03f, cv, 0.22f, 0.03f, 0.21f, 0x9A2A2E, DrawList.GRAIN);
            in.box(d, u, y + SEAT - 0.07f, cv, 0.225f, 0.012f, 0.215f, 0xC9A15A, DrawList.GOLD);
            in.box(d, u, y + SEAT + 0.3f, cv + out * 0.21f, 0.2f, 0.17f, 0.015f, 0x9A2A2E, DrawList.GRAIN);
            in.box(d, u, y + SEAT + 0.48f, cv + out * 0.21f, 0.225f, 0.015f, 0.02f, 0xC9A15A, DrawList.GOLD);
            for (int g = -1; g <= 1; g += 2) {
                in.box(d, u + g * 0.21f, y + SEAT + 0.2f, cv + out * 0.21f, 0.014f, 0.28f, 0.018f, 0xC9A15A, DrawList.GOLD);
                for (int q = -1; q <= 1; q += 2) in.box(d, u + g * 0.2f, y + (SEAT - 0.08f) * 0.5f, cv + q * 0.19f, 0.014f, (SEAT - 0.08f) * 0.5f, 0.014f, 0xC9A15A, DrawList.GOLD);
            }
            in.slab(u - 0.25f, cv - 0.24f, u + 0.25f, cv + 0.24f, y, y + SEAT + (e < 0 ? 0.75f : 0.5f));
        }
        in.slab(u - HALF_A, V - HALF_B, u + HALF_A, V + HALF_B, y, top);
    }

    @Override
    void draw(DrawList d, Indoors in, boolean playing) {
        stand(in);
        if (!settled) ease(0f);
        for (int b = 0; b < Dominoes.BONES; b++) bone(d, b);
        if (!playing) return;
        float beat = 0.5f + 0.5f * (float) Math.sin(clock * 4.2f);
        if (state == HERS) {
            boolean can = game.canGo();
            for (int b = 0; b < Dominoes.BONES; b++) {
                if (game.where[b] != Dominoes.HERS) continue;
                int o = b * P;
                // a light under those that go
                if (up < 0 && game.lineN > 0 && (game.fits(b, 0) || game.fits(b, 1)))
                    d.box(wx(now[o], NEAR_B - 0.05f), oy + 0.007f, wz(now[o], NEAR_B - 0.05f), Math.abs(rx) * W * now[o + 9] * 0.8f + Math.abs(fx) * 0.004f, 0.002f,
                            Math.abs(rz) * W * now[o + 9] * 0.8f + Math.abs(fz) * 0.004f, null, Street.mix(0xE58A45, 0xFFC877, beat), DrawList.GLOW);
            }
            if (up >= 0)
                for (int s = 0; s < 2; s++) if (game.lineN > 0 || s == 1) lamp(d, endA[s], endB[s], 0.013f + 0.003f * beat, 0xFFC877);
            if (!can && game.stockN > 0) {
                int next = game.stock[game.stockN - 1] * P;
                // a light along the stock, and its next one lifted
                float half = 3.5f * (W * 2f + 0.005f), side = STOCK_A - L - 0.012f, r = 0.003f + 0.0015f * beat;
                d.box(wx(side, STOCK_B - 6f * (W + 0.0025f)), oy + 0.003f, wz(side, STOCK_B - 6f * (W + 0.0025f)), Math.abs(rx) * r + Math.abs(fx) * half, 0.002f,
                        Math.abs(rz) * r + Math.abs(fz) * half, null, Street.mix(0xE58A45, 0xFFC877, beat), DrawList.GLOW);
                now[next + 1] += (T * 5f + 0.004f * beat - now[next + 1]) * 0.12f;
            }
        }
        for (int b = 0; b < Dominoes.BONES; b++) {
            int o = b * P;
            if (d.project(wx(now[o], now[o + 2]), oy + now[o + 1], wz(now[o], now[o + 2]), AT)) {
                seenX[b] = AT[0];
                seenY[b] = AT[1];
            }
            if (game.where[b] == Dominoes.HERS && d.project(wx(now[o] + W * now[o + 9], now[o + 2]), oy + now[o + 1], wz(now[o] + W * now[o + 9], now[o + 2]), AT))
                seenW = Math.abs(AT[0] - seenX[b]);
        }
        for (int s = 0; s < 2; s++)
            if (d.project(wx(endA[s], endB[s]), oy, wz(endA[s], endB[s]), AT)) {
                endX[s] = AT[0];
                endY[s] = AT[1];
            }
        float mid = STOCK_B - 3f * (W * 2f + 0.005f);
        if (d.project(wx(STOCK_A, mid), oy, wz(STOCK_A, mid), AT)) {
            stockX = AT[0];
            stockY = AT[1];
        }
    }

    @Override
    void other(DrawList d, Indoors in, boolean playing) {
        if (FolkPack.town == null || !Frida.ready()) return;
        stand(in);
        float size = FolkPack.town.size[SOFIA], y = oy - HIGH + SEAT - Walkers.HIPS * size, breath = 0.01f * (float) Math.sin(clock * 1.3f);
        // the bone her hand is at, and how far it is there
        float k = 0f, ha = 0f, hb = 0f, hy = 0f;
        if (playing && going >= 0 && !game.hersTurn && (state == REACHING || state == LAYING || state == DRAWING) || playing && state == BACK_) {
            int o = (state == BACK_ ? game.line[goingTo == Dominoes.LEFT ? 0 : game.lineN - 1] : going) * P;
            ha = now[o];
            hy = now[o + 1];
            hb = now[o + 2];
            k = state == REACHING ? Math.min(1f, t / REACH) : state == BACK_ ? 1f - Math.min(1f, t / RETURN) : state == DRAWING ? (float) Math.sin(Math.PI * Math.min(1f, t / DRAW)) : 1f;
            k = k * k * (3f - 2f * k);
        }
        boolean rightOne = ha >= 0f;
        float[] right = new float[3], left = new float[3];
        for (int e = -1; e <= 1; e += 2) {
            float q = e > 0 == rightOne ? k : 0f, oa = e * 0.27f, ob = HALF_B + 0.02f;
            float ga = oa + (ha - oa) * q, gb = ob + (hb + 0.085f - ob) * q;
            float[] p = e > 0 ? right : left;
            p[0] = wx(ga, gb);
            p[1] = oy + 0.05f + (hy + 0.035f) * q + 0.05f * 4f * q * (1f - q);
            p[2] = wz(ga, gb);
        }
        float far = Math.max(0f, Math.min(1f, (0.28f - hb) / 0.5f)) * k;
        float glance = playing && state != HERS ? 0f : Math.max(0f, (float) Math.sin(clock * 0.5f) - 0.45f) * 1.4f;
        FolkPack.player(d, SOFIA, wx(0f, SOFIA_B), y, wz(0f, SOFIA_B), in.heading(0f, 1f) + (float) Math.PI, 1f, 0.12f + 0.12f * k + 0.55f * far + breath,
                0.42f - 0.35f * glance - 0.3f * far, 0.1f * (float) Math.sin(clock * 0.55f), left, right);
    }

    // ---- over the frame ----

    @Override
    void flat(Px f, int w, int h, boolean hint) {
        int herY = h - 78;
        boolean hers = state != OVER && game.hersTurn;
        name(f, words("dominoes.sofia")[0], 14, 16, state != OVER && !hers);
        name(f, words("darts.her")[0], 14, herY, hers);
        String stock = words("dominoes.stock")[0] + " " + game.stockN;
        PixelFont.draw(f, stock, w - 13 - PixelFont.width(stock, 1), 21, 1, INK);
        PixelFont.draw(f, stock, w - 14 - PixelFont.width(stock, 1), 20, 1, CREAM);
        if (sure() && state != OVER) say(f, w, h, words("draughts.sure"));
        else if (state == PASSING) say(f, w, h, words("dominoes.pass"));
        else if (state == OVER && game.passes >= 2) say(f, w, h, words("dominoes.fish"));
        else if (state == HERS && !game.canGo()) say(f, w, h, words("dominoes.draw"));
        else if (clock - wrongAt < 2.2f) say(f, w, h, words(wrongStock ? "dominoes.can" : "dominoes.wrong"));
        else if (state == HERS && up >= 0) say(f, w, h, words("dominoes.which"));
        else if (hint && made < 5 && state == HERS) say(f, w, h, words("dominoes.how"));
        keys(f, w, h);
    }
}
