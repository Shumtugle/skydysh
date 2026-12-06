package com.shumtugle.skydysh;

import java.util.Random;

/**
 * Darts in the warehouse's back room: the board on its far wall, the line on the floor before it.
 * Anna, who keeps the warehouse's papers, and a brum of its crew play there between loads, three
 * darts each in turn; Freedie may stand and watch.
 *
 * Or step up to the line between them: the brum stands back to watch, and Anna plays her. The
 * board seen from the line, a dart in her hand at the foot of the frame. A finger laid on the
 * frame takes the dart; drawn down, it is drawn back; flicked up, it is thrown: the quicker the
 * flick, the higher it flies (too slow, it drops short and low), the flick's slant sends it left
 * or right, and where the finger lets go moves the hand across. Three darts first to get the
 * hand in, for nothing; then three rounds of three, hers first, then Anna's, watched from beside
 * her. The most points wins. Easy: the board itself is easy to hit, the treble is the skill; and
 * Anna is no great hand at it. The game may be gone past at any time (see stop).
 *
 * A dart flies as one does: its point a ball through the air, falling as it goes, the dart along
 * its way, nodding a little and less; the board met on the way the point went in a step, not only
 * where the step ends. Into the board it sticks as it came, nose up if it was lobbed, and shivers;
 * the points rise over it. A good one (a treble, the bull) is seen slowed, the eye following the
 * dart in close. On a wire, now and then, it bounces out; off the board's surround into the wall,
 * it falls to the floor; and once in a long while a dart goes into the one before it, tail and all.
 *
 * The board is laid out as any: the slices numbered round from the top, the double ring outside,
 * the treble ring inside, 25 and 50 the bull.
 */
final class Darts {
    // the board: its middle in the room (across, and so high over the floor; it hangs on the far
    // wall, its face so far out from it); the line thrown from, so far before its face
    static final float BU = -2.4f, BY = 1.73f, FACE = 0.05f, OCHE = 2.37f;
    // the rings, from the middle out: the bull, the outer bull, the treble's, the double's, the
    // board's edge (the ring of numbers); the dark surround round the board, half its side
    static final float BULL = 0.00635f, OUTER = 0.0159f, T_IN = 0.099f, T_OUT = 0.107f, D_IN = 0.162f, D_OUT = 0.17f, EDGE = 0.225f, SURROUND = 0.5f;
    /** The numbers round the board, from the top, clockwise as it is faced. */
    static final int[] NUMBERS = {20, 1, 18, 4, 13, 6, 10, 15, 2, 17, 3, 19, 7, 16, 8, 11, 14, 9, 12, 5};

    /** Who throws: Freedie, Anna, the warehouse's brum. */
    static final int HER = 0, ANNA = 1, BRUM = 2;
    static final int ROUNDS = 3, PER = 3;
    /**
     * The state: watching the two of them; her dart in hand; her dart in the air; her three seen;
     * Anna's turn; over; her three for nothing seen.
     */
    static final int WATCH = 0, AIM = 1, FLY = 2, HERS_SEEN = 3, ANNAS = 4, OVER = 5, PRACTICE_SEEN = 6;
    int state = WATCH;
    /** Her first darts, for nothing: how many of them are left. */
    int practice;

    // what happened in a frame, for the sounds (bits)
    static final int THROWN = 1, HIT = 2, GREAT = 4, WON = 8, LOST = 16, DRAWN = 32, OFF = 64, WALL = 128, ROBIN = 256, BOUNCED = 512;

    // ---- the flight ----
    static final float G = 9.81f, STEP = 1f / 240f;
    // the dart: its length (point to flights' end), how far the point goes in
    static final float LENGTH = 0.15f, SINK = 0.012f;
    /** A dart drawn so much larger than life, to be read at the board's distance. */
    static final float SHOW = 1.35f;
    // its nod in the air: the wave's length along the way (meters), how big at first, how quick to die
    static final float NOD_WAVE = 2.16f, NOD_SIZE = 0.09f, NOD_DIE = 7f;
    // the speed a throw of hers is right at, and how far a flick may move it either way (a flick
    // far too slow or too quick tells less and less)
    static final float SPEED = 7.2f, SPEED_GIVE = 0.08f;
    // her flick: so quick (frame pixels a second, up) for the right speed; how wide a give round it;
    // the least that throws (slower, the dart stays in the hand); how much of its slant goes into the
    // dart's way; how far across the hand moves over the frame's width
    static final float FLICK = 3200f, FLICK_SOFT = 0.65f, FLICK_LEAST = 700f, SLANT = 0.09f, ACROSS = 0.16f;
    // where her hand lets go, from the eye at the line (board terms: across, up, toward it)
    static final float HAND_X = 0.05f, HAND_Y = -0.075f, HAND_IN = 0.42f;
    /** The eye at the line: so far behind the line, so high over the floor. */
    static final float EYE_BACK = 0.1f, EYE_H = 1.62f;
    /** The rise a throw leaves the hand at: so that hers at the right speed meets the treble twenty. */
    static final float RISE = riseFor(SPEED, OCHE + EYE_BACK - HAND_IN, (T_IN + T_OUT) * 0.5f - (EYE_H - BY + HAND_Y));
    // Anna's throws and the brum's: their speed off by about so much, their slant (radians)
    static final float ANNA_SPEED = 0.06f, ANNA_SLANT = 0.026f, BRUM_SPEED = 0.05f, BRUM_SLANT = 0.016f;
    // a hit near a wire bounces out so often; so near a dart already in, it goes into its tail
    static final float WIRE = 0.0012f, BOUNCE = 0.12f, TAIL = 0.0025f;

    // how a dart goes, for the two of them: the aim held so long, the throw so long; the next after
    // so long; after the third so long before they are pulled out
    static final float WIND = 1.0f, THROW = 0.14f, NEXT = 1.9f, PULL = 1.6f;
    /** The game over: so long before she is off the line again. */
    static final float OVER_TIME = 3.4f;
    // slowed: how slow; the eye in so close (meters before the board), held so long after, back so quickly
    static final float SLOW = 0.22f, CLOSE = 0.5f, HOLD = 0.8f, BACK = 0.45f;

    /** The rise (radians) at which a throw so fast meets a point so much higher, so far away: flown in the flight's own steps. */
    static float riseFor(float speed, float far, float higher) {
        float best = 0f, miss = 1e9f;
        for (float r = 0f; r < 0.9f; r += 0.0005f) {
            float z = far, y = 0f, vy = speed * (float) Math.sin(r), vz = speed * (float) Math.cos(r);
            while (z > 0f) {
                vy -= G * STEP;
                float ny = y + vy * STEP, nz = z - vz * STEP;
                if (nz <= 0f) {
                    y += (ny - y) * z / (z - nz);
                    break;
                }
                y = ny;
                z = nz;
            }
            if (Math.abs(y - higher) < miss) {
                miss = Math.abs(y - higher);
                best = r;
            }
        }
        return best;
    }

    private final Random rnd;
    float clock, at;

    // the darts in the board (or on the floor): the point (board x, y, z), the way it points (unit,
    // from the point to the flights), whose, its shiver's start, whether lying on the floor; how many
    private static final int MAX = 4;
    final float[] stX = new float[MAX], stY = new float[MAX], stZ = new float[MAX], stAX = new float[MAX], stAY = new float[MAX], stAZ = new float[MAX], stAt = new float[MAX];
    final int[] stBy = new int[MAX];
    final boolean[] stDown = new boolean[MAX];
    int stuck;

    // the watched game: who throws now; how far into the turn
    int watching = ANNA;
    private float turnT;
    // the match: the totals, the round, the darts of this turn and their points
    int hers, annas, round, thrown;
    final int[] points = new int[PER];
    int winner = -1;

    // the dart in the air: whose; its point (board x, y, z), its speed; how far it has come and how
    // long; where and when it meets the board, worked out at the throw, and what it is then; slowed
    int flyBy = -1;
    float fx, fy, fz, vx, vy, vz, flown, flyT;
    private float hitX, hitY, hitT, hitAX, hitAY, hitAZ;
    private int hitWhat, hitPoints, hitTimes, hitInto = -1;
    boolean slowed;
    private float simLeft;
    // what a hit is: on the board, in its number ring or surround (no points), on a wire and out, off the wall, into a dart
    static final int BOARD = 0, DEAD = 1, OUT = 2, OFF_WALL = 3, INTO = 4;
    // what the last dart scored, shown over it: points, the ring's times, where, since when, what it was
    int popPoints, popTimes, popWhat;
    float popX, popY, popAt = -9f;
    // the slowed eye: when the dart met the board, and where (board x, y)
    private float closeAt = -9f, closeX, closeY;

    // her finger: down, and where; where now; the last moments' track
    boolean held;
    private float downY, nowX, nowY;
    private final float[] trackX = new float[16], trackY = new float[16];
    private final long[] trackT = new long[16];
    private int track;
    /** The frame the eye was last worked out for: its width and height, the focal length; the eye. */
    int frameW = World.W, frameH = 2000;
    float focal = 1000f;
    private float[] eyeNow;

    private final int[] times = new int[1];

    Darts(long seed) {
        rnd = new Random(seed);
        turnT = 0.4f;
    }

    /** Whether a match is on (she at the line, or its end shown). */
    boolean playing() {
        return state != WATCH;
    }

    // ---- the board ----

    /** The points for a dart at board (x right, y up), meters from the middle; the ring's times into times[0] (1, 2, 3; 0 off; 25 or 50 the bull). */
    static int points(float x, float y, int[] times) {
        float r = (float) Math.sqrt(x * x + y * y);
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
        int t = r >= T_IN && r <= T_OUT ? 3 : r >= D_IN ? 2 : 1;
        if (times != null) times[0] = t;
        return t * number(x, y);
    }

    /** The number of the slice at board (x, y). */
    static int number(float x, float y) {
        double a = Math.atan2(x, y);
        if (a < 0) a += Math.PI * 2;
        int k = (int) Math.floor((a + Math.PI / 20) / (Math.PI / 10)) % 20;
        return NUMBERS[k];
    }

    /** Whether board (x, y) is on a wire: a ring's edge, or a slice's, within so much. */
    static boolean onWire(float x, float y) {
        float r = (float) Math.sqrt(x * x + y * y);
        float[] rings = {BULL, OUTER, T_IN, T_OUT, D_IN, D_OUT};
        for (float w : rings) if (Math.abs(r - w) < WIRE) return true;
        if (r < OUTER || r > D_OUT) return false;
        double a = Math.atan2(x, y) + Math.PI / 20, slice = Math.PI / 10;
        double off = ((a % slice) + slice) % slice;
        return Math.min(off, slice - off) * r < WIRE;
    }

    /** How far into the room the board's face is. */
    static float faceV(Indoors in) {
        return in.deep - Indoors.WALL - FACE;
    }

    /** How far into the room the line is. */
    static float ocheV(Indoors in) {
        return faceV(in) - OCHE;
    }

    /** The town point of board (x, y), so far out before the face (x, y, z into o). */
    static void onBoard(Indoors in, float x, float y, float out, float[] o) {
        float v = faceV(in);
        float fx = in.wx(0f, 1f) - in.wx(0f, 0f), fz = in.wz(0f, 1f) - in.wz(0f, 0f);
        float rx = fz, rz = -fx;
        o[0] = in.wx(BU, v) + rx * x - fx * out;
        o[1] = Indoors.FLOOR + BY + y;
        o[2] = in.wz(BU, v) + rz * x - fz * out;
    }

    /** A way in board terms (x right, y up, z out toward the line) as a town way (x, y, z into o). */
    static void wayOf(Indoors in, float x, float y, float z, float[] o) {
        float fx = in.wx(0f, 1f) - in.wx(0f, 0f), fz = in.wz(0f, 1f) - in.wz(0f, 0f);
        o[0] = fz * x - fx * z;
        o[1] = y;
        o[2] = -fx * x - fz * z;
    }

    // ---- where each stands ----

    // the board x of where Anna and the brum stand at the line (see spot)
    private float annaX = 0.55f, brumX = -0.55f;

    /** Where each stands at the line: Anna to one side, the brum to the other, she between; the brum, in a match, back to watch (u, v into out). */
    void spot(Indoors in, int who, float[] out) {
        float o = ocheV(in);
        float fx = in.wx(0f, 1f) - in.wx(0f, 0f), fz = in.wz(0f, 1f) - in.wz(0f, 0f);
        float side = (in.wx(1f, 0f) - in.wx(0f, 0f)) * fz - (in.wz(1f, 0f) - in.wz(0f, 0f)) * fx;
        annaX = 0.55f * side;
        brumX = -0.55f * side;
        if (who == ANNA) {
            out[0] = BU + 0.55f;
            out[1] = o;
        } else if (who == HER) {
            // at the line; in Anna's turn, a step back from it, out of her way and the eye's
            out[0] = state == ANNAS || state == OVER ? BU - 0.5f : BU;
            out[1] = state == ANNAS || state == OVER ? o - 0.9f : o;
        } else if (state != WATCH) {
            out[0] = BU - 1.7f;
            out[1] = o - 1.3f;
        } else {
            out[0] = BU - 0.55f;
            out[1] = o;
        }
    }

    private float boardX(int who) {
        return who == ANNA ? annaX : who == BRUM ? brumX : 0f;
    }

    // ---- the eye ----

    private final float[] e1 = new float[3], e2 = new float[3];

    /** The eye (x, y, z, yaw, pitch into e): at the line; on a good dart, in close after it; in Anna's turn, beside her. The focal length, frame pixels. */
    float eye(Indoors in, float[] e, int w, int h) {
        frameW = w;
        frameH = h;
        eyeNow = e;
        // at the line, square to the board, a little under its middle
        float ex = 0f, ey = EYE_H - BY, ez = OCHE + EYE_BACK, tx = 0f, ty = -0.02f, tz = 0f;
        if (state == ANNAS || state == OVER) {
            // beside Anna and behind her, the board past her shoulder
            float s = annaX >= 0f ? 1f : -1f;
            ex = annaX + s * 1.0f;
            ey = 0.05f;
            ez = OCHE + 1.9f;
            tx = annaX * 0.1f;
            ty = -0.12f;
            tz = 0f;
        }
        float k = closeness();
        if (k > 0f) {
            // in close after a good dart: before where it goes in, looking at it
            float s = k * k * (3f - 2f * k);
            ex += (closeX + 0.12f - ex) * s;
            ey += (closeY + 0.06f - ey) * s;
            ez += (CLOSE - ez) * s;
            tx += (closeX - tx) * s;
            ty += (closeY - ty) * s;
            tz += (0f - tz) * s;
        }
        onBoard(in, ex, ey, ez, e1);
        onBoard(in, tx, ty, tz, e2);
        e[0] = e1[0];
        e[1] = e1[1];
        e[2] = e1[2];
        float dx = e2[0] - e1[0], dy = e2[1] - e1[1], dz = e2[2] - e1[2];
        e[3] = (float) Math.atan2(dx, dz);
        e[4] = (float) Math.atan2(dy, Math.sqrt(dx * dx + dz * dz));
        focal = 2.0f * w;
        return focal;
    }

    /** How far in close the eye is: 0 at the line, 1 right before the dart. */
    private float closeness() {
        if (flyBy >= 0 && slowed) {
            float k = (flyT / Math.max(1e-3f, hitT) - 0.35f) / 0.65f;
            return Math.max(0f, Math.min(1f, k));
        }
        float since = clock - closeAt;
        if (since < 0f || closeAt < 0f) return 0f;
        if (since < HOLD) return 1f;
        return Math.max(0f, 1f - (since - HOLD) / BACK);
    }

    /** Whether the eye is still away, in close or coming back. */
    private boolean away() {
        return flyBy >= 0 && slowed || closeAt >= 0f && clock - closeAt < HOLD + BACK;
    }

    // ---- the play ----

    /** She at the line: three darts for nothing, then the match, her darts first. */
    void start() {
        state = AIM;
        practice = PER;
        hers = annas = round = thrown = 0;
        stuck = 0;
        winner = -1;
        held = false;
        flyBy = -1;
        closeAt = -9f;
        at = clock;
        java.util.Arrays.fill(points, 0);
    }

    /** The match let go of: back to watching. */
    void stop() {
        state = WATCH;
        stuck = 0;
        flyBy = -1;
        held = false;
        closeAt = -9f;
        turnT = 0.4f;
    }

    /** A finger on the frame, her dart in hand: down takes it, moving draws it, flicked up and let go throws it. */
    void touch(int type, float x, float y) {
        if (state != AIM || flyBy >= 0) return;
        long now = System.nanoTime();
        if (type == World.DOWN) {
            held = true;
            downY = y;
            track = 0;
        }
        if (!held) return;
        nowX = x;
        nowY = y;
        int k = track % trackX.length;
        trackX[k] = x;
        trackY[k] = y;
        trackT[k] = now;
        track++;
        if (type != World.UP) return;
        held = false;
        // the flick: how fast the finger went over its last tenth of a second
        int n = Math.min(track, trackX.length), last = (track - 1) % trackX.length, first = last;
        for (int i = 1; i < n; i++) {
            int j = ((track - 1 - i) % trackX.length + trackX.length) % trackX.length;
            if (now - trackT[j] > 100_000_000L) break;
            first = j;
        }
        float secs = Math.max(0.008f, (trackT[last] - trackT[first]) / 1e9f);
        flick((trackX[last] - trackX[first]) / secs, (trackY[first] - trackY[last]) / secs, x);
    }

    /** Her dart thrown by a flick so fast across and up (frame pixels a second), let go at frame x. */
    void flick(float across, float up, float x) {
        if (state != AIM || flyBy >= 0 || up < FLICK_LEAST) return;
        float give = (float) Math.tanh((up - FLICK) / (FLICK * FLICK_SOFT));
        float speed = SPEED * (1f + SPEED_GIVE * give);
        float hx = HAND_X + (x / frameW - 0.5f) * ACROSS, hz = OCHE + EYE_BACK - HAND_IN;
        // a flick straight up sends it at the board's middle line, from wherever the hand is
        float slant = (float) Math.atan2(-hx, hz) + (float) Math.atan2(across, up) * SLANT;
        launch(HER, hx, EYE_H - BY + HAND_Y, hz, speed, slant);
    }

    /** A dart off from board (x, y, z), so fast, slanting so far across, at the usual rise. */
    private void launch(int by, float x, float y, float z, float speed, float slant) {
        flyBy = by;
        fx = x;
        fy = y;
        fz = z;
        float c = (float) Math.cos(RISE);
        vx = speed * (float) Math.sin(slant) * c;
        vy = speed * (float) Math.sin(RISE);
        vz = -speed * (float) Math.cos(slant) * c;
        flown = 0f;
        flyT = 0f;
        simLeft = 0f;
        foresee();
        if (by == HER && state == AIM) state = FLY;
    }

    /** The flight worked out ahead: where and when it meets the board, and what it is then. */
    private void foresee() {
        float x = fx, y = fy, z = fz, sx = vx, sy = vy, sz = vz, t = 0f;
        hitX = x;
        hitY = y;
        hitT = 3f;
        while (t < 3f) {
            sy -= G * STEP;
            float nx = x + sx * STEP, ny = y + sy * STEP, nz = z + sz * STEP;
            if (nz <= 0f) {
                // where between the two steps the point met the face
                float k = z / (z - nz);
                hitX = x + (nx - x) * k;
                hitY = y + (ny - y) * k;
                hitT = t + STEP * k;
                float sp = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
                hitAX = -sx / sp;
                hitAY = -sy / sp;
                hitAZ = -sz / sp;
                break;
            }
            if (ny < -BY) {
                // short of the board, onto the floor
                hitX = nx;
                hitY = -BY;
                hitT = t + STEP;
                break;
            }
            x = nx;
            y = ny;
            z = nz;
            t += STEP;
        }
        float r = (float) Math.sqrt(hitX * hitX + hitY * hitY);
        hitPoints = 0;
        hitTimes = 0;
        hitInto = -1;
        for (int k = 0; k < stuck; k++)
            if (!stDown[k] && stZ[k] == 0f && dist(hitX, hitY, stX[k], stY[k]) < TAIL) {
                hitInto = k;
                break;
            }
        if (hitInto >= 0) {
            hitWhat = INTO;
            hitPoints = points(stX[hitInto], stY[hitInto], times);
            hitTimes = times[0];
        } else if (hitY <= -BY + 1e-3f || Math.abs(hitX) > SURROUND || Math.abs(hitY) > SURROUND) {
            hitWhat = OFF_WALL;
        } else if (r > D_OUT) {
            hitWhat = DEAD;
        } else if (onWire(hitX, hitY) && rnd.nextFloat() < BOUNCE) {
            hitWhat = OUT;
        } else {
            hitWhat = BOARD;
            hitPoints = points(hitX, hitY, times);
            hitTimes = times[0];
        }
        boolean great = hitWhat == INTO || hitWhat == BOARD && (hitTimes == 3 || hitTimes >= 25);
        slowed = great && (flyBy == HER || flyBy == ANNA && state == ANNAS);
        if (slowed) {
            closeX = hitInto >= 0 ? stX[hitInto] : hitX;
            closeY = hitInto >= 0 ? stY[hitInto] : hitY;
        }
    }

    private static float dist(float ax, float ay, float bx, float by) {
        return (float) Math.sqrt((ax - bx) * (ax - bx) + (ay - by) * (ay - by));
    }

    /**
     * Someone's throw aimed at the treble twenty, or now and then at the bull: the speed that would
     * meet it at the usual rise worked out, then it and the slant each off by a little, as a hand is.
     */
    private void aimed(int by, float spreadSpeed, float spreadSlant) {
        boolean bull = rnd.nextInt(5) == 0;
        float ty = bull ? 0f : (T_IN + T_OUT) * 0.5f;
        float x = boardX(by) * 0.8f, y = -0.1f, z = OCHE - 0.3f;
        float c = (float) Math.cos(RISE), dy = ty - y;
        float v2 = G * z * z / (2f * c * c * Math.max(0.05f, z * (float) Math.tan(RISE) - dy));
        float speed = (float) Math.sqrt(v2) * (1f + (float) rnd.nextGaussian() * spreadSpeed);
        float slant = (float) Math.atan2(-x, z) + (float) rnd.nextGaussian() * spreadSlant;
        launch(by, x, y, z, speed, slant);
    }

    /** When dart n of a turn leaves the hand, the turn's clock (see turnT). */
    private static float leaves(int n) {
        return WIND + THROW + n * NEXT;
    }

    /** A frame: what happened (bits, see THROWN). */
    int update(float dt) {
        clock += dt;
        int got = 0;
        if (flyBy >= 0) {
            // the flight in steady steps; slowed, from its middle on, they come slower
            simLeft += dt * (slowed && flyT > hitT * 0.35f ? SLOW : 1f);
            while (simLeft >= STEP && flyBy >= 0) {
                simLeft -= STEP;
                if (flyT + STEP >= hitT) {
                    got |= land();
                    break;
                }
                vy -= G * STEP;
                fx += vx * STEP;
                fy += vy * STEP;
                fz += vz * STEP;
                flyT += STEP;
                flown += (float) Math.sqrt(vx * vx + vy * vy + vz * vz) * STEP;
            }
        }
        switch (state) {
            case WATCH:
                got |= watch(dt);
                break;
            case PRACTICE_SEEN:
                // her three for nothing a moment in the board, then pulled out: the match, hers first
                if (clock - at > PULL && !away()) {
                    stuck = 0;
                    state = AIM;
                    at = clock;
                }
                break;
            case HERS_SEEN:
                // her three a moment in the board, then pulled out: Anna's turn
                if (clock - at > PULL && !away()) {
                    stuck = 0;
                    thrown = 0;
                    state = ANNAS;
                    turnT = 0f;
                    java.util.Arrays.fill(points, 0);
                }
                break;
            case ANNAS:
                if (!away()) turnT += dt;
                if (flyBy < 0 && thrown < PER && turnT >= leaves(thrown)) {
                    aimed(ANNA, ANNA_SPEED, ANNA_SLANT);
                    got |= THROWN;
                }
                if (thrown >= PER && flyBy < 0 && turnT > leaves(PER - 1) + 0.5f + PULL) {
                    stuck = 0;
                    thrown = 0;
                    round++;
                    java.util.Arrays.fill(points, 0);
                    if (round >= ROUNDS) {
                        state = OVER;
                        at = clock;
                        winner = hers > annas ? HER : annas > hers ? ANNA : -1;
                        got |= winner == HER ? WON : winner == ANNA ? LOST : DRAWN;
                    } else {
                        state = AIM;
                        at = clock;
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

    /** The dart meets the board (or what is round it): stuck, bounced out, or off the wall to the floor. */
    private int land() {
        int by = flyBy, got = 0;
        flyBy = -1;
        int k = stuck < MAX ? stuck++ : MAX - 1;
        stBy[k] = by;
        stAt[k] = clock;
        stDown[k] = false;
        stAX[k] = hitAX;
        stAY[k] = hitAY;
        stAZ[k] = hitAZ;
        stX[k] = hitX;
        stY[k] = hitY;
        stZ[k] = 0f;
        popX = hitX;
        popY = hitY;
        popAt = clock;
        popWhat = hitWhat;
        popPoints = hitPoints;
        popTimes = hitTimes;
        switch (hitWhat) {
            case INTO: {
                // into the tail of the one before: out where its flights are
                int j = hitInto;
                float a = (LENGTH - SINK) * 0.85f;
                stX[k] = stX[j] + stAX[j] * a;
                stY[k] = stY[j] + stAY[j] * a;
                stZ[k] = stAZ[j] * a;
                popX = stX[k];
                popY = stY[k];
                got |= ROBIN | GREAT | HIT;
                break;
            }
            case BOARD:
                got |= HIT;
                if (hitTimes == 3 || hitTimes >= 25) got |= GREAT;
                break;
            case DEAD:
                got |= HIT;
                break;
            case OUT:
                stDown[k] = true;
                got |= BOUNCED;
                break;
            default:
                stDown[k] = true;
                got |= WALL;
                break;
        }
        if (stDown[k]) {
            // on the floor below, lying across
            stX[k] = Math.max(-0.6f, Math.min(0.6f, hitX));
            stY[k] = -BY + 0.006f;
            stZ[k] = 0.25f + rnd.nextFloat() * 0.3f;
            float a = rnd.nextFloat() * 6.28f;
            stAX[k] = (float) Math.cos(a);
            stAY[k] = 0.02f;
            stAZ[k] = (float) Math.sin(a);
        }
        if (slowed) closeAt = clock;
        if (by == HER && state == FLY) {
            at = clock;
            if (practice > 0) {
                practice--;
                state = practice == 0 ? PRACTICE_SEEN : AIM;
            } else {
                points[thrown++] = hitPoints;
                hers += hitPoints;
                state = thrown < PER ? AIM : HERS_SEEN;
            }
        } else if (by == ANNA && state == ANNAS) {
            points[thrown++] = hitPoints;
            annas += hitPoints;
        }
        return got;
    }

    /** The two of them at it, she watching: three darts each in turn. */
    private int watch(float dt) {
        turnT += dt;
        if (flyBy < 0 && stuck < PER && turnT >= leaves(stuck)) {
            aimed(watching, watching == ANNA ? ANNA_SPEED : BRUM_SPEED, watching == ANNA ? ANNA_SLANT : BRUM_SLANT);
            return THROWN;
        }
        if (stuck >= PER && flyBy < 0 && turnT > leaves(PER - 1) + 0.5f + PULL) {
            stuck = 0;
            watching = watching == ANNA ? BRUM : ANNA;
            turnT = 0f;
        }
        return 0;
    }

    /** How far into a throw the one throwing now is: 0 aiming, 1 thrown and following through (for the pose). */
    float arm(int who) {
        boolean throwing = state == WATCH ? who == watching : state == ANNAS && who == ANNA;
        if (!throwing) return 0f;
        int n = state == WATCH ? stuck + (flyBy >= 0 ? 1 : 0) : thrown + (flyBy >= 0 ? 1 : 0);
        if (n > 0 && turnT - leaves(n - 1) < 0.4f) return 1f;
        if (n >= PER) return 0f;
        float t = turnT - n * NEXT;
        if (t < WIND) return 0f;
        return Math.min(1f, (t - WIND) / THROW);
    }

    // ---- drawn ----

    private final float[] p = new float[3], uv = new float[2];
    private final float[] way = new float[3], side = new float[3], up = new float[3], rot = new float[9];

    /** The two of them (and she, seen from beside Anna), and the darts: in the board, on the floor, in the air, in her hand. */
    void draw(DrawList d, Indoors in) {
        float face = in.heading(0f, 1f) + (float) Math.PI;
        if (FolkPack.town != null && Frida.ready()) {
            spot(in, ANNA, uv);
            FolkPack.thrower(d, anna(), in.wx(uv[0], uv[1]), Indoors.FLOOR, in.wz(uv[0], uv[1]), face, 1f, arm(ANNA));
        }
        spot(in, BRUM, uv);
        float look = state == WATCH ? face : in.heading(BU - uv[0], faceV(in) - uv[1]) + (float) Math.PI;
        if (state == WATCH) Frida.draw(d, in.wx(uv[0], uv[1]), Indoors.FLOOR, in.wz(uv[0], uv[1]), look, Chase.SIZE, Frida.DART, arm(BRUM));
        else Frida.draw(d, in.wx(uv[0], uv[1]), Indoors.FLOOR, in.wz(uv[0], uv[1]), look, Chase.SIZE, "idle", clock);
        if (state == ANNAS || state == OVER) {
            spot(in, HER, uv);
            Frida.draw(d, in.wx(uv[0], uv[1]), Indoors.FLOOR, in.wz(uv[0], uv[1]), face, Chase.SIZE, "idle", clock);
        }
        for (int k = 0; k < stuck; k++) {
            float since = clock - stAt[k], shiver = 0f;
            if (!stDown[k] && since < 0.6f) shiver = 0.08f * (float) Math.exp(-since * 8f) * (float) Math.sin(since * 2 * Math.PI * 16f);
            dart(d, in, stX[k], stY[k], stZ[k], stAX[k], stAY[k] + shiver, stAZ[k], stBy[k], !stDown[k]);
        }
        if (flyBy >= 0) {
            // in the air: along its way, nodding less and less
            float sp = (float) Math.sqrt(vx * vx + vy * vy + vz * vz);
            float nod = NOD_SIZE * (float) Math.exp(-NOD_DIE * flyT) * (float) Math.sin(2 * Math.PI * flown / NOD_WAVE);
            dart(d, in, fx, fy, fz, -vx / sp, -vy / sp + nod, -vz / sp, flyBy, false);
        }
        if (state == AIM && flyBy < 0) {
            // in her hand at the foot of the frame: across with the finger, drawn back as it draws down
            float hx = HAND_X + (held ? (nowX / frameW - 0.5f) * ACROSS : 0f);
            float back = held ? Math.max(0f, Math.min(0.1f, (nowY - downY) / frameH * 0.5f)) : 0f;
            float hy = EYE_H - BY + HAND_Y - back * 0.3f, hz = OCHE + EYE_BACK - HAND_IN + back;
            dart(d, in, hx, hy, hz, 0.03f, -(float) Math.sin(RISE), (float) Math.cos(RISE), HER, false);
        }
    }

    /** Anna: a woman of the town's people. */
    static int anna() {
        return FolkPack.womanFrom(14);
    }

    // the flights' colours, whose: hers, Anna's, the brum's; their stripe
    private static final int[] FLIGHTS = {0xE0562F, 0x2FA6A0, 0xE8B830};
    private static final int[] STRIPES = {0xFFF1D0, 0x1E2E3A, 0x2A2226};

    /**
     * A dart, its point at board (x, y, z), pointing from the point back to its flights along (ax, ay,
     * az) (board terms): a steel point, a knurled barrel, a shaft, four flights; sunk a little if in.
     */
    private void dart(DrawList d, Indoors in, float x, float y, float z, float ax, float ay, float az, int by, boolean sunk) {
        float n = (float) Math.sqrt(ax * ax + ay * ay + az * az);
        ax /= n;
        ay /= n;
        az /= n;
        wayOf(in, ax, ay, az, way);
        // a frame round it: across (level), and up from both
        float sx = way[2], sz = -way[0], sl = (float) Math.sqrt(sx * sx + sz * sz);
        if (sl < 1e-4f) {
            sx = 1f;
            sz = 0f;
            sl = 1f;
        }
        side[0] = sx / sl;
        side[1] = 0f;
        side[2] = sz / sl;
        up[0] = way[1] * side[2] - way[2] * side[1];
        up[1] = way[2] * side[0] - way[0] * side[2];
        up[2] = way[0] * side[1] - way[1] * side[0];
        rot[0] = side[0];
        rot[1] = up[0];
        rot[2] = way[0];
        rot[3] = side[1];
        rot[4] = up[1];
        rot[5] = way[1];
        rot[6] = side[2];
        rot[7] = up[2];
        rot[8] = way[2];
        float s = sunk ? -SINK : 0f;
        int fl = FLIGHTS[by], st = STRIPES[by];
        part(d, in, x, y, z, ax, ay, az, s, s + 0.032f, 0.0011f, 0.0011f, 0xD8DCE2, DrawList.GOLD);
        part(d, in, x, y, z, ax, ay, az, s + 0.032f, s + 0.078f, 0.0034f, 0.0034f, 0x9AA2AC, DrawList.GOLD);
        for (int r = 0; r < 4; r++) {
            float a = s + 0.04f + r * 0.009f;
            part(d, in, x, y, z, ax, ay, az, a, a + 0.003f, 0.0037f, 0.0037f, 0x5E646C, DrawList.PLAIN);
        }
        part(d, in, x, y, z, ax, ay, az, s + 0.078f, s + 0.112f, 0.0017f, 0.0017f, Street.scale(fl, 0.55f), DrawList.PAINT);
        part(d, in, x, y, z, ax, ay, az, s + 0.104f, s + LENGTH, 0.016f, 0.0006f, fl, DrawList.PAINT);
        part(d, in, x, y, z, ax, ay, az, s + 0.104f, s + LENGTH, 0.0006f, 0.016f, fl, DrawList.PAINT);
        part(d, in, x, y, z, ax, ay, az, s + 0.135f, s + 0.142f, 0.0162f, 0.0008f, st, DrawList.PAINT);
        part(d, in, x, y, z, ax, ay, az, s + 0.135f, s + 0.142f, 0.0008f, 0.0162f, st, DrawList.PAINT);
    }

    /** A piece of a dart: from so far along it to so far, so wide across and so high (half sizes). */
    private void part(DrawList d, Indoors in, float x, float y, float z, float ax, float ay, float az, float a0, float a1, float hw, float hh, int c, int mat) {
        float m = (a0 + a1) * 0.5f * SHOW;
        onBoard(in, x + ax * m, y + ay * m, z + az * m, p);
        d.box(p[0], p[1], p[2], hw * SHOW, hh * SHOW, (a1 - a0) * 0.5f * SHOW, rot, c, mat);
    }

    // ---- over the frame ----

    /**
     * The score at the top; under it this turn's darts, or how many of her darts for nothing are
     * left; the points rising over a dart just in; how to throw, at first; the end said. Words:
     * hers and Anna's names, how to throw, the end, "for nothing", and for a dart off the wall, out
     * off a wire, in the dead ring, into another's tail, in the bull.
     */
    void flat(Px f, int w, int h, Indoors in, String herName, String annaName, String how, String end, String trial, String[] whats) {
        int cy = 56, gap = 34, plate = 58;
        int her = 0xFFE0562F, his = 0xFF1E1C22;
        int lx = w / 2 - gap - plate, rx = w / 2 + gap;
        int ph = plate * 2 / 3;
        f.rect(lx + 2, cy + 3, lx + plate + 2, cy + ph + 3, 0x55000000);
        f.rect(rx + 2, cy + 3, rx + plate + 2, cy + ph + 3, 0x55000000);
        f.rect(lx, cy, lx + plate, cy + ph, winner == HER && state == OVER ? 0xFFFFC840 : her);
        f.rect(rx, cy, rx + plate, cy + ph, his);
        f.rect(rx, cy, rx + plate, cy + 3, 0xFF2FA6A0);
        String a = String.valueOf(hers), b = String.valueOf(annas);
        PixelFont.draw(f, a, lx + (plate - PixelFont.width(a, 3)) / 2, cy + (ph - 21) / 2, 3, 0xFFFFFFFF);
        PixelFont.draw(f, b, rx + (plate - PixelFont.width(b, 3)) / 2, cy + (ph - 21) / 2, 3, 0xFFF2F0EA);
        label(f, herName, lx + plate / 2, cy + ph + 8);
        label(f, annaName, rx + plate / 2, cy + ph + 8);
        for (int k = 0; k < ROUNDS; k++) {
            int x = w / 2 - 4, y = cy + 4 + k * 10;
            f.rect(x, y, x + 8, y + 6, k < round ? 0xFFF2F0EA : 0x55FFFFFF);
        }
        int y0 = cy + ph + 34;
        if (practice > 0 || state == PRACTICE_SEEN) {
            label(f, trial + " " + (PER - practice) + "/" + PER, w / 2, y0 + 4);
        } else if (state == AIM || state == FLY || state == HERS_SEEN || state == ANNAS) {
            int cw = 44, x0 = w / 2 - (cw * PER + 8 * (PER - 1)) / 2;
            boolean mine = state != ANNAS;
            for (int k = 0; k < PER; k++) {
                int x = x0 + k * (cw + 8);
                f.rect(x, y0, x + cw, y0 + 26, 0xB0000000);
                f.rect(x, y0, x + cw, y0 + 2, mine ? her : 0xFF2FA6A0);
                if (k < thrown) {
                    String s = String.valueOf(points[k]);
                    PixelFont.draw(f, s, x + (cw - PixelFont.width(s, 2)) / 2, y0 + 6, 2, 0xFFFFFFFF);
                }
            }
        }
        // the points rising over a dart just in, a moment
        float since = clock - popAt;
        if (since >= 0f && since < 1.5f && flyBy < 0) {
            onBoard(in, popX, popY, 0f, p);
            int[] s = project(p);
            if (s != null) {
                int rise = (int) (since * 40f);
                int alpha = since < 1.1f ? 0xFF : (int) (0xFF * (1.5f - since) / 0.4f);
                boolean great = popWhat == INTO || popWhat == BOARD && (popTimes == 3 || popTimes >= 25);
                String big, small = null;
                if (popWhat == BOARD || popWhat == INTO) {
                    big = String.valueOf(popPoints);
                    if (popWhat == INTO) small = whats[3];
                    else if (popTimes == 50) small = whats[4];
                    else if (popTimes == 3) small = whats[5];
                    else if (popTimes == 2) small = whats[6];
                } else big = whats[popWhat == OUT ? 1 : popWhat == DEAD ? 2 : 0];
                int sc = great ? 4 : 3;
                int bw = PixelFont.width(big, sc), x = Math.max(8, Math.min(w - bw - 8, s[0] - bw / 2)), y = s[1] - 80 - rise;
                int col = (alpha << 24) | (great ? 0xFFC840 : 0xFFFFFF);
                PixelFont.draw(f, big, x + 2, y + 3, sc, (alpha * 3 / 5) << 24);
                PixelFont.draw(f, big, x, y, sc, col);
                if (small != null) {
                    int tw = PixelFont.width(small, 2), sx = Math.max(8, Math.min(w - tw - 8, s[0] - tw / 2));
                    PixelFont.draw(f, small, sx + 1, y - 26 + 2, 2, (alpha * 3 / 5) << 24);
                    PixelFont.draw(f, small, sx, y - 26, 2, (alpha << 24) | 0xF2F0EA);
                }
            }
        }
        if (state == AIM && practice == PER && how != null) {
            String[] ls = how.split("\\|");
            for (int i = 0; i < ls.length; i++) {
                int tw = PixelFont.width(ls[i], 1), y = h / 2 + 120 + i * 14;
                f.rect((w - tw) / 2 - 5, y - 3, (w + tw) / 2 + 5, y + 11, 0xB0000000);
                PixelFont.draw(f, ls[i], (w - tw) / 2, y, 1, 0xFFF2F0EA);
            }
        }
        if (state == OVER && end != null) {
            int tw = PixelFont.width(end, 3);
            f.rect((w - tw) / 2 - 12, h / 2 - 60, (w + tw) / 2 + 12, h / 2 - 20, 0xC0000000);
            PixelFont.draw(f, end, (w - tw) / 2, h / 2 - 50, 3, winner == HER ? 0xFFFFC840 : 0xFFF2F0EA);
        }
    }

    /** A town point on the frame (x, y), as the eye last worked out sees it; null behind it. */
    private int[] project(float[] o) {
        if (eyeNow == null) return null;
        float dx = o[0] - eyeNow[0], dy = o[1] - eyeNow[1], dz = o[2] - eyeNow[2];
        float cy = (float) Math.cos(eyeNow[3]), sy = (float) Math.sin(eyeNow[3]);
        float cp = (float) Math.cos(eyeNow[4]), sp = (float) Math.sin(eyeNow[4]);
        float ahead = dx * sy * cp + dy * sp + dz * cy * cp;
        if (ahead < 0.05f) return null;
        float right = dx * cy - dz * sy, upv = -dx * sy * sp + dy * cp - dz * cy * sp;
        return new int[]{Math.round(frameW * 0.5f + right / ahead * focal), Math.round(frameH * 0.5f - upv / ahead * focal)};
    }

    private static void label(Px f, String s, int cx, int y) {
        int tw = PixelFont.width(s, 2);
        f.rect(cx - tw / 2 - 4, y - 3, cx + tw / 2 + 4, y + 17, 0x90000000);
        PixelFont.draw(f, s, cx - tw / 2, y, 2, 0xFFF2F0EA);
    }

    // ---- for the desktop stand ----

    /** Her dart thrown by a flick so fast up (frame pixels a second), slanting so (radians), let go at the frame's middle. */
    void standFlick(float up, float slant) {
        flick(up * (float) Math.tan(slant), up, frameW * 0.5f);
    }
}
