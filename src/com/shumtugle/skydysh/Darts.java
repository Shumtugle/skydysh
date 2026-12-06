package com.shumtugle.skydysh;

import java.util.Random;

/**
 * Darts in the warehouse's back room: the board on its far wall, the line on the floor before it.
 * Mila, who keeps the warehouse's papers, and a brum of its crew play there between loads, three
 * darts each in turn; Freedie may stand and watch.
 *
 * Or step up to the line between them: the brum stands back to watch, and Mila plays her. Three
 * rounds, three darts a round: Freedie's first, then Mila's. The board seen from the line, as the
 * thrower sees it; a finger drawn over the frame moves the sight on the board, which sways a
 * little as a hand does; let go, and the dart flies to where the sight is. The points as on any
 * board: the number of the slice, twice it in the outer ring, three times in the inner one, 25
 * and 50 the bull. The most points after three rounds wins. Easy: Mila is no great hand at it.
 * The game may be gone past at any time (see stop).
 */
final class Darts {
    // the board: its middle in the room (across, and so high over the floor; it hangs on the far
    // wall, its face so far out from it); the line thrown from, so far before its face
    static final float BU = -2.4f, BY = 1.73f, FACE = 0.05f, OCHE = 2.37f;
    // the rings, from the middle out: the bull, the outer bull, the treble's, the double's, the
    // board's edge (the ring of numbers)
    static final float BULL = 0.00635f, OUTER = 0.0159f, T_IN = 0.099f, T_OUT = 0.107f, D_IN = 0.162f, D_OUT = 0.17f, EDGE = 0.225f;
    /** The numbers round the board, from the top, clockwise as it is faced. */
    static final int[] NUMBERS = {20, 1, 18, 4, 13, 6, 10, 15, 2, 17, 3, 19, 7, 16, 8, 11, 14, 9, 12, 5};

    /** Who throws: Freedie, Mila, the warehouse's brum. */
    static final int HER = 0, MILA = 1, BRUM = 2;
    static final int ROUNDS = 3, PER = 3;
    /** The state: watching the two of them; her sight on the board; her dart in the air; Mila's turn; over. */
    static final int WATCH = 0, AIM = 1, FLY = 2, HERS_SEEN = 3, MILAS = 4, OVER = 5;
    int state = WATCH;

    // what happened in a frame, for the sounds (bits)
    static final int THROWN = 1, HIT = 2, GREAT = 4, WON = 8, LOST = 16, DRAWN = 32, OFF = 64, MISSED = 128;

    // how a dart goes: the aim held so long before the throw, the throw so long, the flight; the
    // next after so long; after the third so long before they are pulled out
    static final float WIND = 1.0f, THROW = 0.14f, FLIGHT = 0.22f, NEXT = 1.7f, PULL = 1.5f;
    // how her sight sways (meters on the board, a figure of eight, so fast); how wide Mila's
    // throws scatter about what she aims at, and the brum's
    static final float SWAY = 0.018f, SWAY_X = 1.7f, SWAY_Y = 2.3f, MILA_SPREAD = 0.05f, BRUM_SPREAD = 0.055f;
    /** The game over: so long before she is off the line again. */
    static final float OVER_TIME = 3.2f;

    private final Random rnd;
    float clock, at;
    // the darts in the board: where (board x right, y up), whose
    final float[] stuckX = new float[PER], stuckY = new float[PER];
    final int[] stuckBy = new int[PER];
    int stuck;
    // the watched game: who throws now; how far into the dart's turn
    int watching = MILA;
    private float turnT;
    // the match: the totals, the round, the darts of this turn and their points
    int hers, milas, round, thrown;
    final int[] points = new int[PER];
    // her sight: where on the board, and the finger's grip on it
    float aimX, aimY;
    private float grabX, grabY;
    boolean held;
    // a dart in the air: whose, from where it was let go (board x, y, and how far before it), to where
    int flyBy = -1;
    float flyT, fromX, fromY, fromD, toX, toY;
    /** The meters on the board a frame pixel is, at the board, as the eye has it (see eye). */
    float perPixel = 0.001f;
    int frameW = World.W, frameH = 640;
    /** Who won the match: HER, MILA, or -1 for neither. */
    int winner = -1;

    Darts(long seed) {
        rnd = new Random(seed);
        turnT = 0.4f;
    }

    /** Whether a match is on (she at the line, or its end shown). */
    boolean playing() {
        return state != WATCH;
    }

    // ---- the board ----

    /** The points for a dart at board (x right, y up), meters from the middle; the ring's times into out[0] (1, 2, 3; 0 off; 25 or 50 the bull). */
    static int points(float x, float y, int[] times) {
        float r = (float) Math.sqrt(x * x + y * y);
        int t;
        if (r < BULL) {
            if (times != null) times[0] = 50;
            return 50;
        }
        if (r < OUTER) {
            if (times != null) times[0] = 25;
            return 25;
        }
        if (r > D_OUT) {
            if (times != null) times[0] = 0;
            return 0;
        }
        t = r >= T_IN && r <= T_OUT ? 3 : r >= D_IN ? 2 : 1;
        if (times != null) times[0] = t;
        return t * number(x, y);
    }

    /** The number of the slice at board (x, y). */
    static int number(float x, float y) {
        // the angle clockwise from the top, the slices 18 degrees each, 20's centred on the top
        double a = Math.atan2(x, y);
        if (a < 0) a += Math.PI * 2;
        int k = (int) Math.floor((a + Math.PI / 20) / (Math.PI / 10)) % 20;
        return NUMBERS[k];
    }

    /** The board's middle on its face, in the town (x, y, z into out); and which way it faces is the room's -v. */
    static void middle(Indoors in, float[] out) {
        float v = faceV(in);
        out[0] = in.wx(BU, v);
        out[1] = Indoors.FLOOR + BY;
        out[2] = in.wz(BU, v);
    }

    /** How far into the room the board's face is. */
    static float faceV(Indoors in) {
        return in.deep - Indoors.WALL - FACE;
    }

    /** How far into the room the line is. */
    static float ocheV(Indoors in) {
        return faceV(in) - OCHE;
    }

    /** The town point of board (x, y), so far out before the face (x, y, z into out). */
    static void onBoard(Indoors in, float x, float y, float out, float[] o) {
        float v = faceV(in);
        // facing the board (+v), its right is the eye's right: across the room's way in, turned
        float fx = in.wx(0f, 1f) - in.wx(0f, 0f), fz = in.wz(0f, 1f) - in.wz(0f, 0f);
        float rx = fz, rz = -fx;
        o[0] = in.wx(BU, v) + rx * x - fx * out;
        o[1] = Indoors.FLOOR + BY + y;
        o[2] = in.wz(BU, v) + rz * x - fz * out;
    }

    // ---- the eye at the line ----

    /** How far behind the line the eye is: as a brum's, over her shoulders. */
    static final float EYE_BACK = 0.1f;

    /** The eye at the line, square to the board (x, y, z, yaw, pitch into e); the focal length, frame pixels. */
    float eye(Indoors in, float[] e, int w, int h) {
        float v = ocheV(in) - EYE_BACK, dist = faceV(in) - v;
        e[0] = in.wx(BU, v);
        e[1] = Indoors.FLOOR + BY;
        e[2] = in.wz(BU, v);
        e[3] = in.heading(0f, 1f);
        e[4] = 0f;
        // the board across most of the frame's width
        float focal = 0.43f * w * dist / EDGE;
        perPixel = dist / focal;
        frameW = w;
        frameH = h;
        return focal;
    }

    // ---- the play ----

    /** She at the line: the match begins, her darts first. */
    void start() {
        state = AIM;
        hers = milas = round = thrown = 0;
        stuck = 0;
        winner = -1;
        aimX = 0f;
        aimY = (T_IN + T_OUT) * 0.5f;
        held = false;
        at = clock;
    }

    /** The match let go of: back to watching. */
    void stop() {
        state = WATCH;
        stuck = 0;
        flyBy = -1;
        held = false;
        turnT = 0.4f;
    }

    /** A finger on the frame, in her turn: it moves the sight; let go, she throws. */
    void touch(int type, float x, float y) {
        if (state != AIM) return;
        float bx = (x - frameW * 0.5f) * perPixel, by = (frameH * 0.5f - y) * perPixel;
        if (type == World.DOWN || !held) {
            held = true;
            grabX = aimX - bx;
            grabY = aimY - by;
            return;
        }
        if (type == World.MOVE) {
            aimX = grabX + bx;
            aimY = grabY + by;
            float r = (float) Math.sqrt(aimX * aimX + aimY * aimY);
            if (r > EDGE) {
                aimX *= EDGE / r;
                aimY *= EDGE / r;
            }
        } else if (type == World.UP) {
            held = false;
            throwHers();
        }
    }

    /** For the desktop stand: her dart thrown at board (x, y), as if the sight were there now (it still sways). */
    void standThrow(float x, float y) {
        if (state != AIM) return;
        aimX = x;
        aimY = y;
        throwHers();
    }

    /** Where her sight is now, swaying: (x, y into out). */
    void sight(float[] out) {
        float t = clock - at;
        out[0] = aimX + SWAY * (float) Math.sin(t * SWAY_X * Math.PI * 2);
        out[1] = aimY + SWAY * (float) Math.sin(t * SWAY_Y * Math.PI * 2 + 1.1f);
    }

    private final float[] sw = new float[2];

    private void throwHers() {
        sight(sw);
        fly(HER, sw[0] + (rnd.nextFloat() - 0.5f) * 0.006f, sw[1] + (rnd.nextFloat() - 0.5f) * 0.006f, -0.12f, -0.3f, OCHE);
        state = FLY;
    }

    /** A dart off from (fx, fy) before the board, to (tx, ty) on it. */
    private void fly(int by, float tx, float ty, float fx, float fy, float fd) {
        flyBy = by;
        flyT = 0f;
        fromX = fx;
        fromY = fy;
        fromD = fd;
        toX = tx;
        toY = ty;
    }

    /** Someone's throw aimed at the treble twenty, or now and then at the bull, scattered so wide; from beside the line at board x fx. */
    private void aimed(int by, float spread, float fx) {
        boolean bull = rnd.nextInt(5) == 0;
        float ay = bull ? 0f : (T_IN + T_OUT) * 0.5f;
        float tx = (float) rnd.nextGaussian() * spread, ty = ay + (float) rnd.nextGaussian() * spread;
        fly(by, tx, ty, fx, 0.1f, OCHE);
    }

    /** When dart n of a turn leaves the hand, the turn's clock (see turnT). */
    private static float leaves(int n) {
        return WIND + THROW + n * NEXT;
    }

    /** A frame: what happened (bits, see THROWN). */
    int update(float dt) {
        clock += dt;
        int got = 0;
        // a dart in the air: into the board, or past it into the wall
        if (flyBy >= 0) {
            flyT += dt / FLIGHT;
            if (flyT >= 1f) {
                int by = flyBy;
                flyBy = -1;
                int p = points(toX, toY, times);
                if (stuck < PER) {
                    stuckX[stuck] = toX;
                    stuckY[stuck] = toY;
                    stuckBy[stuck] = by;
                    stuck++;
                }
                got |= p > 0 ? HIT : MISSED;
                if (times[0] >= 3 || times[0] == 25 || times[0] == 50) got |= GREAT;
                if (by == HER && state == FLY) {
                    points[thrown++] = p;
                    hers += p;
                    at = clock;
                    state = thrown < PER ? AIM : HERS_SEEN;
                } else if (by == MILA && state == MILAS) {
                    points[thrown++] = p;
                    milas += p;
                }
            }
        }
        switch (state) {
            case WATCH:
                got |= watch(dt);
                break;
            case HERS_SEEN:
                // her three in the board a moment, then pulled out: Mila's turn
                if (clock - at > PULL) {
                    stuck = 0;
                    thrown = 0;
                    state = MILAS;
                    turnT = 0f;
                    java.util.Arrays.fill(points, 0);
                }
                break;
            case MILAS:
                turnT += dt;
                if (flyBy < 0 && thrown < PER && turnT >= leaves(thrown)) {
                    aimed(MILA, MILA_SPREAD, boardX(MILA));
                    got |= THROWN;
                }
                if (thrown >= PER && flyBy < 0 && turnT > leaves(PER - 1) + FLIGHT + PULL) {
                    stuck = 0;
                    thrown = 0;
                    round++;
                    java.util.Arrays.fill(points, 0);
                    if (round >= ROUNDS) {
                        state = OVER;
                        at = clock;
                        winner = hers > milas ? HER : milas > hers ? MILA : -1;
                        got |= winner == HER ? WON : winner == MILA ? LOST : DRAWN;
                    } else {
                        state = AIM;
                        at = clock;
                        aimX = 0f;
                        aimY = (T_IN + T_OUT) * 0.5f;
                    }
                }
                break;
            case OVER:
                if (clock - at > OVER_TIME) {
                    stop();
                    got |= OFF;
                }
                break;
            default:
                break;
        }
        return got;
    }

    private final int[] times = new int[1];
    // the board x of where Mila and the brum stand at the line (see spot): which side is which
    private float milaX = 0.55f, brumX = -0.55f;

    private float boardX(int who) {
        return who == MILA ? milaX : brumX;
    }

    /** The two of them at it, she watching: three darts each in turn. */
    private int watch(float dt) {
        turnT += dt;
        if (flyBy < 0 && stuck < PER && turnT >= leaves(stuck)) {
            aimed(watching, watching == MILA ? MILA_SPREAD : BRUM_SPREAD, boardX(watching));
            return THROWN;
        }
        if (stuck >= PER && flyBy < 0 && turnT > leaves(PER - 1) + FLIGHT + PULL) {
            stuck = 0;
            watching = watching == MILA ? BRUM : MILA;
            turnT = 0f;
        }
        return 0;
    }

    /** How far into a throw the one throwing now is: 0 aiming, 1 thrown and following through (for the pose). */
    float arm(int who) {
        boolean throwing = state == WATCH ? who == watching : state == MILAS && who == MILA;
        if (!throwing) return 0f;
        int n = state == WATCH ? stuck + (flyBy >= 0 ? 1 : 0) : thrown + (flyBy >= 0 ? 1 : 0);
        if (n > 0 && turnT - leaves(n - 1) < 0.4f) return 1f;
        if (n >= PER) return 0f;
        float t = turnT - n * NEXT;
        if (t < WIND) return 0f;
        return Math.min(1f, (t - WIND) / THROW);
    }

    // ---- drawn ----

    /** Where each stands at the line: Mila to its left, the brum to its right; the brum, in a match, back to watch (u, v into out). */
    void spot(Indoors in, int who, float[] out) {
        float o = ocheV(in);
        // which way the room's across runs on the board, as she faces it
        float fx = in.wx(0f, 1f) - in.wx(0f, 0f), fz = in.wz(0f, 1f) - in.wz(0f, 0f);
        float side = (in.wx(1f, 0f) - in.wx(0f, 0f)) * fz - (in.wz(1f, 0f) - in.wz(0f, 0f)) * fx;
        milaX = 0.55f * side;
        brumX = -0.55f * side;
        if (who == MILA) {
            out[0] = BU + 0.55f;
            out[1] = o;
        } else if (state != WATCH) {
            out[0] = BU - 1.7f;
            out[1] = o - 1.3f;
        } else {
            out[0] = BU - 0.55f;
            out[1] = o;
        }
    }

    private final float[] p = new float[3], q = new float[3], uv = new float[2];

    /** The two of them, and the darts: in the board, and in the air. */
    void draw(DrawList d, Indoors in) {
        float face = in.heading(0f, 1f) + (float) Math.PI;
        if (FolkPack.town != null && Frida.ready()) {
            spot(in, MILA, uv);
            FolkPack.thrower(d, mila(), in.wx(uv[0], uv[1]), Indoors.FLOOR, in.wz(uv[0], uv[1]), face, 1f, arm(MILA));
        }
        spot(in, BRUM, uv);
        float look = state == WATCH ? face : in.heading(BU - uv[0], faceV(in) - uv[1]) + (float) Math.PI;
        if (state == WATCH) Frida.draw(d, in.wx(uv[0], uv[1]), Indoors.FLOOR, in.wz(uv[0], uv[1]), look, Chase.SIZE, Frida.DART, arm(BRUM));
        else Frida.draw(d, in.wx(uv[0], uv[1]), Indoors.FLOOR, in.wz(uv[0], uv[1]), look, Chase.SIZE, "idle", clock);
        for (int k = 0; k < stuck; k++) dart(d, in, stuckX[k], stuckY[k], 0f, stuckBy[k]);
        if (flyBy >= 0) {
            float t = flyT;
            float x = fromX + (toX - fromX) * t, y = fromY + (toY - fromY) * t + 0.12f * (float) Math.sin(t * Math.PI);
            dart(d, in, x, y, fromD * (1f - t), flyBy);
        }
    }

    /** Mila: a woman of the town's people. */
    static int mila() {
        return FolkPack.womanFrom(14);
    }

    private static final int[] FLIGHTS = {0xC9502F, 0x3FAFA6, 0xE8B830};

    /** A dart at board (x, y), so far out before the face (0: stuck in it): its point in, its barrel and flights out toward the line. */
    private void dart(DrawList d, Indoors in, float x, float y, float out, int by) {
        float fx = in.wx(0f, 1f) - in.wx(0f, 0f), fz = in.wz(0f, 1f) - in.wz(0f, 0f);
        boolean alongX = Math.abs(fx) > 0.5f;
        onBoard(in, x, y, out + 0.035f, p);
        // the barrel
        d.box(p[0], p[1], p[2], alongX ? 0.035f : 0.004f, 0.004f, alongX ? 0.004f : 0.035f, null, 0x8A8E94, DrawList.GOLD);
        onBoard(in, x, y, out + 0.085f, q);
        // the flights, a cross
        int c = FLIGHTS[by];
        d.box(q[0], q[1], q[2], alongX ? 0.018f : 0.013f, 0.0012f, alongX ? 0.013f : 0.018f, null, c, DrawList.PAINT);
        d.box(q[0], q[1], q[2], alongX ? 0.018f : 0.0012f, 0.013f, alongX ? 0.0012f : 0.018f, null, c, DrawList.PAINT);
    }

    // ---- over the frame ----

    /** The score at the top, this turn's darts under it, her sight on the board in her turn, the end said. */
    void flat(Px f, int w, int h, String herName, String milaName, String how, String end) {
        int sc = 4, cy = 56, gap = 34, plate = 58;
        int her = 0xFFC9502F, his = 0xFF1E1C22;
        int lx = w / 2 - gap - plate, rx = w / 2 + gap;
        f.rect(lx + 2, cy + 3, lx + plate + 2, cy + plate * 2 / 3 + 3, 0x55000000);
        f.rect(rx + 2, cy + 3, rx + plate + 2, cy + plate * 2 / 3 + 3, 0x55000000);
        f.rect(lx, cy, lx + plate, cy + plate * 2 / 3, winner == HER && state == OVER ? 0xFFFFC840 : her);
        f.rect(rx, cy, rx + plate, cy + plate * 2 / 3, his);
        f.rect(rx, cy, rx + plate, cy + 3, 0xFF3FAFA6);
        String a = String.valueOf(hers), b = String.valueOf(milas);
        int ph = plate * 2 / 3;
        PixelFont.draw(f, a, lx + (plate - PixelFont.width(a, 3)) / 2, cy + (ph - 21) / 2, 3, 0xFFFFFFFF);
        PixelFont.draw(f, b, rx + (plate - PixelFont.width(b, 3)) / 2, cy + (ph - 21) / 2, 3, 0xFFF2F0EA);
        label(f, herName, lx + plate / 2, cy + ph + 8);
        label(f, milaName, rx + plate / 2, cy + ph + 8);
        // between them, the rounds: filled as they are played
        for (int k = 0; k < ROUNDS; k++) {
            int x = w / 2 - 4, y = cy + 4 + k * 10;
            f.rect(x, y, x + 8, y + 6, k < round ? 0xFFF2F0EA : 0x55FFFFFF);
        }
        // this turn's darts, their points
        if (state == AIM || state == FLY || state == HERS_SEEN || state == MILAS) {
            int cw = 44, x0 = w / 2 - (cw * PER + 8 * (PER - 1)) / 2, y0 = cy + ph + 30;
            boolean mine = state != MILAS;
            for (int k = 0; k < PER; k++) {
                int x = x0 + k * (cw + 8);
                f.rect(x, y0, x + cw, y0 + 26, 0xB0000000);
                f.rect(x, y0, x + cw, y0 + 2, mine ? 0xFFC9502F : 0xFF3FAFA6);
                if (k < thrown) {
                    String s = String.valueOf(points[k]);
                    PixelFont.draw(f, s, x + (cw - PixelFont.width(s, 2)) / 2, y0 + 6, 2, 0xFFFFFFFF);
                }
            }
        }
        // her sight: a ring and a cross, dark round the light
        if (state == AIM) {
            sight(sw);
            int sx = Math.round(w * 0.5f + sw[0] / perPixel), sy = Math.round(h * 0.5f - sw[1] / perPixel);
            for (int pass = 0; pass < 2; pass++) {
                int c = pass == 0 ? 0xC0000000 : 0xFFFFFFFF, o = pass == 0 ? 1 : 0;
                ring(f, sx, sy, 9 + o, c);
                f.rect(sx - 15 - o, sy - o, sx - 5 + o, sy + 1 + o, c);
                f.rect(sx + 5 - o, sy - o, sx + 15 + o, sy + 1 + o, c);
                f.rect(sx - o, sy - 15 - o, sx + 1 + o, sy - 5 + o, c);
                f.rect(sx - o, sy + 5 - o, sx + 1 + o, sy + 15 + o, c);
            }
            if (round == 0 && thrown == 0 && how != null) {
                // how it is played, the first time a match begins: a line or two at the foot
                String[] ls = how.split("\\|");
                for (int i = 0; i < ls.length; i++) {
                    int tw = PixelFont.width(ls[i], 2), y = h - 170 + i * 26;
                    f.rect((w - tw) / 2 - 8, y - 6, (w + tw) / 2 + 8, y + 20, 0xB0000000);
                    PixelFont.draw(f, ls[i], (w - tw) / 2, y, 2, 0xFFF2F0EA);
                }
            }
        }
        if (state == OVER && end != null) {
            int tw = PixelFont.width(end, 3);
            f.rect((w - tw) / 2 - 12, h / 2 - 60, (w + tw) / 2 + 12, h / 2 - 20, 0xC0000000);
            PixelFont.draw(f, end, (w - tw) / 2, h / 2 - 50, 3, winner == HER ? 0xFFFFC840 : 0xFFF2F0EA);
        }
    }

    private static void label(Px f, String s, int cx, int y) {
        int tw = PixelFont.width(s, 2);
        f.rect(cx - tw / 2 - 4, y - 3, cx + tw / 2 + 4, y + 17, 0x90000000);
        PixelFont.draw(f, s, cx - tw / 2, y, 2, 0xFFF2F0EA);
    }

    private static void ring(Px f, int cx, int cy, int r, int c) {
        for (int k = 0; k < 48; k++) {
            double a = k * Math.PI * 2 / 48;
            int x = cx + (int) Math.round(Math.cos(a) * r), y = cy + (int) Math.round(Math.sin(a) * r);
            f.rect(x - 1, y - 1, x + 1, y + 1, c);
        }
    }
}
