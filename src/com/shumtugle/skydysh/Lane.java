package com.shumtugle.skydysh;

import java.util.Random;

/**
 * A stone ball over the clouds: rolled down a long way hung high over the island, with its rises,
 * waves and bends and its rails only here and there, and at its end a lane with ten pins. A finger
 * leads the ball left and right; the slopes give it its speed. Over an edge with no rail the ball is
 * lost, and the next one comes where that stretch began. Three balls a game: the ones not lost on
 * the way are thrown again at the pins still standing, from the lane's head. Purple cubes on the way
 * burst when the ball runs into them; a lit pad gives one ball more. A new way each time, from its seed.
 */
final class Lane {
    // the way's samples: one every DS meters along its middle
    static final float DS = 0.5f;
    // the ball's radius; the way's usual half width, its narrow one; the lane's
    static final float R = 0.35f, HALF = 1.6f, NARROW = 1.05f, LANE_HALF = 1.75f;
    // how fast the ball rolls, meters a second: at the start, at least, at most
    static final float V0 = 8f, VMIN = 7f, VMAX = 15f;
    // a rolling ball's pull down a slope (5/7 g), the air's drag, the bends' push outward
    static final float ROLL_G = 7f, DRAG = 0.004f, OUTWARD = 0.32f;
    // a frame pixel of finger drag, in meters across the way; the fastest it leads the ball across
    static final float PX_M = 0.024f, LEAD_MAX = 7f;
    // the lane after the gate: its length; the head pin's distance from its start; the pins' spacing
    static final float LANE_LEN = 16f, HEAD_PIN = 11.5f, SPACING = 0.98f;
    // a pin's half sizes (the physics' box)
    static final float PIN_HX = 0.17f, PIN_HY = 0.62f;
    // the cubes' half size; the pad's
    static final float CUBE = 0.3f, PAD = 0.45f;
    // how long: the hold before a ball rolls, a fall before the next ball, the pins settling
    static final float HOLD = 0.9f, FALL_T = 1.5f, SETTLE = 2.2f, DONE_T = 1.4f;
    static final int MAX_BALLS = 4;
    // how far before the head pin the physics takes the ball; how far into the lane a ball thrown again starts
    static final float HANDOVER = 1.4f, AGAIN_AT = 5f;
    // the stone ball's weight against a stone's of its size: heavy enough to go through the pins
    static final float BALL_HEAVY = 4f;

    // what is going on
    static final int READY = 0, ROLL = 1, FALL = 2, PINS = 3, DONE = 4;

    // the way, sample by sample: where its middle is, which way it runs, how it climbs; its half width;
    // rails on the left and right; blue (the far half) or wood
    private int n;
    private float[] wx = new float[512], wy = new float[512], wz = new float[512], yaw = new float[512], slope = new float[512],
            half = new float[512];
    private boolean[] railL = new boolean[512], railR = new boolean[512], blue = new boolean[512];
    // the stretches: where each begins (a sample), the ball put there again after a fall
    private int[] stretch = new int[32];
    private int stretches;
    /** Where the gate is, and where the lane begins (samples). */
    int gateAt, laneAt;

    // the cubes: where along (s), across (u), whether burst
    private float[] cubeS = new float[64], cubeU = new float[64];
    private boolean[] cubeGone = new boolean[64];
    private int cubes;
    // the pad: where; taken
    private float padS = -1f, padU;
    private boolean padTaken;

    // bits of burst cubes, flying: where, how fast, how long left
    private final float[] bit = new float[48 * 7];
    private int bits;

    // clouds round the way: middle and size
    private final float[] cloud = new float[60 * 4];
    private int clouds;

    // the ball
    int mode = READY;
    float s, u, v, w;
    private float modeT;
    private float bx, by, bz, fvx, fvy, fvz;           // in the world, while it falls
    private final float[] spin = {1f, 0f, 0f, 0f};     // its turn, a quaternion (w, x, y, z)
    private final float[] spinM = new float[9];
    /** Balls in hand, the rolling one with them; balls had in all (three, and one for each pad). */
    int left = 3, had = 3;
    /** Pins down so far; balls fallen off the way. */
    int down, fell;
    /** Whether the game was gone past by its button. */
    boolean skipped;
    /** Whether the game was left by its key or the phone's back. */
    boolean out;
    // the finger: on the frame, where it was last
    private boolean held;
    private float lastX, steer;
    private float rollSound;
    /** For the desktop stand: the ball led by a hand that keeps it near the middle. */
    boolean auto;
    float clock;

    // the pins' physics: the lane's floor its ground, x across, z along, from the lane's start
    private final Physics phys = new Physics();
    private final Body[] pins = new Body[10];
    private final boolean[] pinDown = new boolean[10];
    private Body ball;
    private float pinsT, stillT;
    private boolean touchedPins;

    private final World.Host host;
    private final long seed;
    final int level;

    // the eye, eased after the ball; where it looks
    private final float[] eye = new float[3], look = new float[3];
    private boolean eyeSet;

    Lane(World.Host host, long seed, int level) {
        this.host = host;
        this.seed = seed;
        this.level = level;
        build(new Random(seed));
        start(0);
    }

    // ---- the way ----

    /** Where the way begins over the island: high over the town, running north. */
    static final float OX = 420f, OY = 150f, OZ = 40f;

    private float cx, cy, cz, cyaw;

    private void put(float dyaw, float dy, float h, boolean l, boolean r, boolean b) {
        if (n == wx.length) grow();
        wx[n] = cx;
        wy[n] = cy;
        wz[n] = cz;
        yaw[n] = cyaw;
        slope[n] = dy / DS;
        half[n] = h;
        railL[n] = l;
        railR[n] = r;
        blue[n] = b;
        n++;
        cyaw += dyaw;
        cy += dy;
        cx += (float) Math.sin(cyaw) * DS;
        cz += (float) Math.cos(cyaw) * DS;
    }

    private void grow() {
        int m = wx.length * 2;
        wx = java.util.Arrays.copyOf(wx, m);
        wy = java.util.Arrays.copyOf(wy, m);
        wz = java.util.Arrays.copyOf(wz, m);
        yaw = java.util.Arrays.copyOf(yaw, m);
        slope = java.util.Arrays.copyOf(slope, m);
        half = java.util.Arrays.copyOf(half, m);
        railL = java.util.Arrays.copyOf(railL, m);
        railR = java.util.Arrays.copyOf(railR, m);
        blue = java.util.Arrays.copyOf(blue, m);
    }

    private void mark() {
        if (stretches < stretch.length) stretch[stretches++] = n;
    }

    private void cube(float at, float across) {
        if (cubes == cubeS.length) return;
        cubeS[cubes] = at;
        cubeU[cubes] = across;
        cubes++;
    }

    static final int STRAIGHT = 0, BEND = 1, WAVE = 2, DROP = 3, NARROWS = 4, CHICANE = 5;

    private void build(Random rnd) {
        cx = OX;
        cy = OY;
        cz = OZ;
        cyaw = (rnd.nextFloat() - 0.5f) * 0.6f;
        // the start: flat, rails both sides
        mark();
        for (int k = 0; k < 24; k++) put(0f, 0f, HALF, true, true, false);
        int count = 7 + Math.min(4, level / 2);
        int padIn = 1 + rnd.nextInt(count - 2);
        int last = -1;
        for (int q = 0; q < count; q++) {
            boolean b = q >= count / 2;
            int kind;
            do kind = rnd.nextInt(6);
            while (kind == last || q == 0 && (kind == NARROWS || kind == WAVE));
            last = kind;
            mark();
            int s0 = n;
            if (kind == STRAIGHT) {
                int len = (int) ((10f + rnd.nextFloat() * 8f) / DS);
                boolean rails = rnd.nextFloat() < 0.6f - level * 0.05f;
                for (int k = 0; k < len; k++) put(0f, -0.04f * DS, HALF, rails, rails, b);
                // a row or two of cubes across, a way left between them
                int rows = 1 + rnd.nextInt(2);
                for (int r = 0; r < rows; r++) {
                    float at = (s0 + len * (0.35f + 0.4f * r / Math.max(1, rows))) * DS;
                    int gap = rnd.nextInt(3);
                    for (int c = 0; c < 3; c++) if (c != gap) cube(at, (c - 1) * 0.95f);
                }
                if (q == padIn) {
                    padS = (s0 + len * 0.8f) * DS;
                    padU = (rnd.nextFloat() - 0.5f) * 1.6f;
                }
            } else if (kind == BEND || kind == CHICANE) {
                int turns = kind == BEND ? 1 : 2;
                float sign = rnd.nextBoolean() ? 1f : -1f;
                for (int t = 0; t < turns; t++) {
                    float a = (float) Math.toRadians(kind == BEND ? 40f + rnd.nextFloat() * 45f : 28f + rnd.nextFloat() * 12f) * sign;
                    float rad = kind == BEND ? 12f + rnd.nextFloat() * 8f : 9f + rnd.nextFloat() * 3f;
                    int len = Math.max(8, (int) (Math.abs(a) * rad / DS));
                    // turning right (a > 0) throws the ball left: the rail on the outside; the inside's only early on
                    boolean inside = level < 2;
                    boolean l = a > 0f || inside, r = a < 0f || inside;
                    for (int k = 0; k < len; k++) put(a / len, -0.03f * DS, HALF, l, r, b);
                    sign = -sign;
                    if (turns == 2 && t == 0) for (int k = 0; k < 4; k++) put(0f, -0.03f * DS, HALF, l, r, b);
                }
            } else if (kind == WAVE) {
                int len = (int) ((18f + rnd.nextFloat() * 8f) / DS);
                float amp = 0.7f + rnd.nextFloat() * 0.6f + level * 0.05f;
                int waves = 1 + rnd.nextInt(2);
                float y0 = 0f;
                for (int k = 0; k < len; k++) {
                    float y1 = amp * (float) Math.sin(2.0 * Math.PI * waves * (k + 1) / len) - 0.04f * DS * (k + 1);
                    put(0f, y1 - y0, HALF, false, false, b);
                    y0 = y1;
                }
                if (rnd.nextBoolean()) cube((s0 + len * 0.5f) * DS, (rnd.nextFloat() - 0.5f) * 1.6f);
            } else if (kind == DROP) {
                int len = (int) ((10f + rnd.nextFloat() * 4f) / DS);
                for (int k = 0; k < len; k++) {
                    float e = (float) Math.sin(Math.PI * (k + 0.5f) / len);
                    put(0f, -0.16f * e * DS, HALF, true, true, b);
                }
            } else {
                int len = (int) ((10f + rnd.nextFloat() * 4f) / DS);
                float narrow = Math.max(0.85f, NARROW - level * 0.02f);
                for (int k = 0; k < len; k++) {
                    float e = Math.min(1f, Math.min(k, len - 1 - k) / 4f);
                    put(0f, -0.03f * DS, HALF + (narrow - HALF) * e, false, false, b);
                }
            }
        }
        // straight again before the gate
        mark();
        for (int k = 0; k < 8; k++) put(0f, 0f, HALF, true, true, true);
        gateAt = n;
        for (int k = 0; k < 4; k++) put(0f, 0f, HALF + (LANE_HALF - HALF) * (k + 1) / 4f, true, true, true);
        laneAt = n;
        // the lane: flat and straight, wood again, rails both sides
        int len = (int) (LANE_LEN / DS);
        for (int k = 0; k < len + 2; k++) put(0f, 0f, LANE_HALF, true, true, false);
        // the clouds: under the way, and some far round it at its height
        for (int k = 0; k < cloud.length / 4; k++) {
            int at = rnd.nextInt(n);
            float side = rnd.nextBoolean() ? 1f : -1f;
            boolean low = rnd.nextFloat() < 0.6f;
            float off = low ? (rnd.nextFloat() - 0.5f) * 60f : side * (45f + rnd.nextFloat() * 90f);
            float c = (float) Math.cos(yaw[at]), sn = (float) Math.sin(yaw[at]);
            float r = 7f + rnd.nextFloat() * 14f;
            cloud[clouds * 4] = wx[at] + c * off;
            cloud[clouds * 4 + 1] = wy[at] + (low ? -18f - rnd.nextFloat() * 40f : -12f + rnd.nextFloat() * 18f);
            cloud[clouds * 4 + 2] = wz[at] - sn * off;
            cloud[clouds * 4 + 3] = r;
            clouds++;
        }
    }

    /** The way's length, meters. */
    float length() {
        return (n - 1) * DS;
    }

    private int at(float s) {
        return Math.max(0, Math.min(n - 2, (int) (s / DS)));
    }

    /** A point on the way: s along it, u across (to the right), lifted so high; into out (x, y, z). */
    private void point(float s, float u, float lift, float[] out) {
        int i = at(s);
        float f = Math.max(0f, Math.min(1f, s / DS - i));
        float x = wx[i] + (wx[i + 1] - wx[i]) * f, y = wy[i] + (wy[i + 1] - wy[i]) * f, z = wz[i] + (wz[i + 1] - wz[i]) * f;
        float a = yaw[i] + turn(yaw[i], yaw[i + 1]) * f;
        out[0] = x + (float) Math.cos(a) * u;
        out[1] = y + lift;
        out[2] = z - (float) Math.sin(a) * u;
    }

    private static float turn(float a, float b) {
        float d = b - a;
        while (d > Math.PI) d -= 2f * (float) Math.PI;
        while (d < -Math.PI) d += 2f * (float) Math.PI;
        return d;
    }

    private float halfAt(float s) {
        int i = at(s);
        float f = Math.max(0f, Math.min(1f, s / DS - i));
        return half[i] + (half[i + 1] - half[i]) * f;
    }

    // ---- the game ----

    /** A ball put on the way at sample k: held a moment, then rolling. */
    private void start(int k) {
        s = k * DS + R;
        u = 0f;
        v = V0;
        w = 0f;
        mode = READY;
        modeT = 0f;
        held = false;
        steer = 0f;
    }

    /** The finger: down, moved, up (World's types); x in frame pixels. */
    void touch(int type, float x) {
        if (type == World.DOWN) {
            held = true;
            lastX = x;
        } else if (type == World.MOVE && held) {
            steer += x - lastX;
            lastX = x;
        } else if (type == World.UP) held = false;
    }

    void update(float dt) {
        clock += dt;
        modeT += dt;
        bitsStep(dt);
        if (mode == READY) {
            steer = 0f;
            if (modeT >= HOLD) {
                mode = ROLL;
                modeT = 0f;
                host.sound(Synth.TOCK, 0.5f, 0.7f);
                host.sound(Synth.STONE, 0.5f, 0.8f);
            }
        } else if (mode == ROLL) roll(dt);
        else if (mode == FALL) fall(dt);
        else if (mode == PINS) pinsStep(dt);
    }

    private void lead(float dt) {
        float target;
        if (auto) target = Math.max(-LEAD_MAX, Math.min(LEAD_MAX, -u * 2.5f - w * 0.3f + cubeDodge()));
        else target = dt > 0f ? Math.max(-LEAD_MAX, Math.min(LEAD_MAX, steer * PX_M / dt)) : 0f;
        steer = 0f;
        float k = held || auto ? Math.min(1f, dt * 14f) : Math.min(1f, dt * 1.5f);
        w += (target - w) * k;
    }

    /** For the stand's hand: away from a cube ahead. */
    private float cubeDodge() {
        for (int c = 0; c < cubes; c++) {
            if (cubeGone[c]) continue;
            float ds = cubeS[c] - s;
            if (ds > 0f && ds < 6f && Math.abs(cubeU[c] - u) < R + CUBE + 0.2f) return cubeU[c] > u || cubeU[c] == 0f && u < 0f ? -4f : 4f;
        }
        return 0f;
    }

    private void roll(float dt) {
        lead(dt);
        int i = at(s);
        // down the slope faster, up it slower; never to a stop: it is a heavy stone, well pushed
        v += (-ROLL_G * slope[i] - DRAG * v * v) * dt;
        if (v < VMIN) v += (VMIN - v) * Math.min(1f, dt * 1.5f);
        v = Math.min(VMAX, v);
        // the bends throw it outward
        float curve = turn(yaw[i], yaw[i + 1]) / DS;
        w -= v * v * curve * OUTWARD * dt;
        s += v * dt;
        u += w * dt;
        float h = halfAt(s);
        if (u > h - R && railR[at(s)]) {
            u = h - R;
            if (w > 0f) {
                if (w > 1.2f) host.sound(Synth.TOCK, Math.min(0.5f, w * 0.1f), 0.6f);
                w = -w * 0.3f;
                v *= 0.98f;
            }
        } else if (u < -h + R && railL[at(s)]) {
            u = -h + R;
            if (w < 0f) {
                if (w < -1.2f) host.sound(Synth.TOCK, Math.min(0.5f, -w * 0.1f), 0.6f);
                w = -w * 0.3f;
                v *= 0.98f;
            }
        }
        // the cubes burst
        for (int c = 0; c < cubes; c++) {
            if (cubeGone[c] || Math.abs(cubeS[c] - s) > R + CUBE || Math.abs(cubeU[c] - u) > R + CUBE) continue;
            cubeGone[c] = true;
            burst(c);
            v *= 0.9f;
            host.sound(Synth.CRASH, 0.45f, 1.5f);
            host.buzz(25);
        }
        // the pad: one ball more
        if (padS >= 0f && !padTaken && Math.abs(padS - s) < PAD && Math.abs(padU - u) < PAD + R * 0.5f) {
            padTaken = true;
            if (had < MAX_BALLS) {
                had++;
                left++;
            }
            host.sound(Synth.CHIME, 0.6f, 1.4f);
            host.buzz(30);
        }
        rollSound -= dt;
        if (rollSound <= 0f) {
            rollSound = 0.5f;
            host.sound(Synth.ROLL, 0.12f + v * 0.012f, 0.8f + v * 0.03f);
        }
        spinBy(dt);
        // over an edge with nothing to hold it: it falls
        if (Math.abs(u) > h + R * 0.2f) {
            float[] p = tmp;
            point(s, u, R, p);
            bx = p[0];
            by = p[1];
            bz = p[2];
            float a = yaw[i], c = (float) Math.cos(a), sn = (float) Math.sin(a);
            fvx = (float) Math.sin(a) * v + c * w;
            fvz = (float) Math.cos(a) * v - sn * w;
            fvy = slope[i] * v;
            mode = FALL;
            modeT = 0f;
            host.sound(Synth.WHOOSH, 0.4f, 0.7f);
            return;
        }
        // nearly at the pins: their physics from here
        if (s >= laneAt * DS + HEAD_PIN - HANDOVER) toPins();
    }

    private final float[] tmp = new float[3];

    private void fall(float dt) {
        fvy -= 9.81f * dt;
        bx += fvx * dt;
        by += fvy * dt;
        bz += fvz * dt;
        if (modeT >= FALL_T) {
            left--;
            fell++;
            if (left <= 0) finish();
            else {
                // the next ball where this stretch began, out of a beam of light
                int k = 0;
                for (int q = 0; q < stretches; q++) if (stretch[q] * DS <= s) k = stretch[q];
                start(k);
                host.sound(Synth.CHIME, 0.4f, 0.9f);
            }
        }
    }

    // ---- the pins ----

    private void setPins() {
        phys.clear();
        // the lane's sides and its back: still walls
        phys.add(wall(LANE_HALF + 0.15f, 0.4f, LANE_LEN * 0.5f, 0.15f, 0.4f, LANE_LEN * 0.5f + 1f));
        phys.add(wall(-LANE_HALF - 0.15f, 0.4f, LANE_LEN * 0.5f, 0.15f, 0.4f, LANE_LEN * 0.5f + 1f));
        phys.add(wall(0f, 0.6f, LANE_LEN + 0.3f, LANE_HALF + 0.3f, 0.6f, 0.3f));
        int k = 0;
        for (int row = 0; row < 4; row++)
            for (int c = 0; c <= row; c++) {
                float x = (c - row * 0.5f) * SPACING, z = HEAD_PIN + row * SPACING * 0.866f;
                Body p = new Body(PIN_HX, PIN_HY, PIN_HX, Body.WOOD, 0xF2EEE6);
                p.setPose(x, PIN_HY, z, 1f, 0f, 0f, 0f);
                // a pin tips as easily as it should, not held up like a block in a stack
                p.trueInertia();
                p.homeX = x;
                p.homeZ = z;
                pins[k] = p;
                pinDown[k] = false;
                phys.add(p);
                k++;
            }
    }

    private static Body wall(float x, float y, float z, float hx, float hy, float hz) {
        Body b = new Body(hx, hy, hz, Body.PLINTH, 0);
        b.setPose(x, y, z, 1f, 0f, 0f, 0f);
        return b;
    }

    private void toPins() {
        if (pins[0] == null) setPins();
        float z = s - laneAt * DS;
        ball = Body.ball(R, 0x8E8A82);
        ball.material = Body.STONE;
        ball.mass = Body.DENSITY[Body.STONE] * 4.18879f * R * R * R * BALL_HEAVY;
        ball.invMass = 1f / ball.mass;
        ball.setPose(u, R, z, 1f, 0f, 0f, 0f);
        ball.vx = w;
        ball.vz = v;
        ball.wx = v / R;
        phys.add(ball);
        for (Body p : pins) if (p != null && !p.gone) p.asleep = false;
        mode = PINS;
        modeT = 0f;
        pinsT = -1f;
        stillT = 0f;
        touchedPins = false;
    }

    private void pinsStep(float dt) {
        float vz0 = ball.vz;
        phys.step(Math.min(dt, 1f / 30f));
        if (!touchedPins && ball.pz > HEAD_PIN - R - PIN_HX - 0.05f) {
            touchedPins = true;
            host.sound(Synth.CRASH, 0.7f, 1.1f);
            host.sound(Synth.WOOD, 0.6f, 1.3f);
            host.buzz(40);
        }
        if (touchedPins && vz0 - ball.vz > 1.5f) host.sound(Synth.WOOD, 0.4f, 1.2f + (clock % 0.3f));
        spinFromBody();
        if (pinsT < 0f) {
            // its throw over: in the pit, or stopped, or back off the pins
            stillT = ball.vz < 0.5f ? stillT + dt : 0f;
            if (ball.pz > LANE_LEN - 0.2f || stillT > 0.5f || modeT > 5f) pinsT = 0f;
        } else if ((pinsT += dt) >= SETTLE) {
            // what fell is counted and swept away; what stands, stands where it is
            for (int k = 0; k < 10; k++) {
                Body p = pins[k];
                if (pinDown[k] || p == null) continue;
                if (p.r11 < 0.8f || p.py < PIN_HY * 0.8f) {
                    pinDown[k] = true;
                    down++;
                    phys.remove(p);
                    p.gone = true;
                }
            }
            phys.remove(ball);
            ball = null;
            left--;
            if (down >= 10 || left <= 0) finish();
            else {
                host.sound(Synth.LATCH, 0.4f, 1.1f);
                start(laneAt + (int) (AGAIN_AT / DS));
            }
        }
    }

    private void finish() {
        mode = DONE;
        modeT = 0f;
        if (down >= 10) host.sound(Synth.BEAT, 0.8f, 1.2f);
        host.sound(Synth.CHIME, 0.5f, down >= 10 ? 1.5f : 1f);
    }

    /** Gone past by its button: done with the pins as they stand. */
    void skip() {
        if (mode == DONE) return;
        skipped = true;
        finish();
    }

    /** Whether the game is over and its report may come. */
    boolean done() {
        return mode == DONE && modeT >= DONE_T;
    }

    // ---- the ball's turn ----

    private void spinBy(float dt) {
        int i = at(s);
        float a = yaw[i], ang = v * dt / R;
        // about its own right, and a little about the way's direction as it slides across
        rotate((float) Math.cos(a), 0f, -(float) Math.sin(a), ang);
        rotate((float) Math.sin(a), 0f, (float) Math.cos(a), -w * dt / R);
    }

    private void rotate(float ax, float ay, float az, float ang) {
        if (Math.abs(ang) < 1e-6f) return;
        float h = ang * 0.5f, sn = (float) Math.sin(h);
        float qw = (float) Math.cos(h), qx = ax * sn, qy = ay * sn, qz = az * sn;
        float w0 = spin[0], x0 = spin[1], y0 = spin[2], z0 = spin[3];
        spin[0] = qw * w0 - qx * x0 - qy * y0 - qz * z0;
        spin[1] = qw * x0 + qx * w0 + qy * z0 - qz * y0;
        spin[2] = qw * y0 - qx * z0 + qy * w0 + qz * x0;
        spin[3] = qw * z0 + qx * y0 - qy * x0 + qz * w0;
        float l = (float) Math.sqrt(spin[0] * spin[0] + spin[1] * spin[1] + spin[2] * spin[2] + spin[3] * spin[3]);
        for (int k = 0; k < 4; k++) spin[k] /= l;
    }

    private void spinFromBody() {
        // the physics' own turn, carried into the lane's frame when drawn
        spin[0] = ball.qw;
        spin[1] = ball.qx;
        spin[2] = ball.qy;
        spin[3] = ball.qz;
    }

    private void spinMatrix(float[] m) {
        float w0 = spin[0], x = spin[1], y = spin[2], z = spin[3];
        m[0] = 1 - 2 * (y * y + z * z);
        m[1] = 2 * (x * y - w0 * z);
        m[2] = 2 * (x * z + w0 * y);
        m[3] = 2 * (x * y + w0 * z);
        m[4] = 1 - 2 * (x * x + z * z);
        m[5] = 2 * (y * z - w0 * x);
        m[6] = 2 * (x * z - w0 * y);
        m[7] = 2 * (y * z + w0 * x);
        m[8] = 1 - 2 * (x * x + y * y);
    }

    // ---- bits ----

    private void burst(int c) {
        float[] p = tmp;
        point(cubeS[c], cubeU[c], CUBE, p);
        Random r = new Random(seed + c * 31L);
        int i = at(cubeS[c]);
        float a = yaw[i];
        for (int k = 0; k < 6 && bits < bit.length / 7; k++) {
            int o = bits * 7;
            float side = (r.nextFloat() - 0.5f) * 6f;
            bit[o] = p[0];
            bit[o + 1] = p[1];
            bit[o + 2] = p[2];
            bit[o + 3] = (float) Math.sin(a) * (v * 0.7f + r.nextFloat() * 2f) + (float) Math.cos(a) * side;
            bit[o + 4] = 2f + r.nextFloat() * 4f;
            bit[o + 5] = (float) Math.cos(a) * (v * 0.7f + r.nextFloat() * 2f) - (float) Math.sin(a) * side;
            bit[o + 6] = 1.6f;
            bits++;
        }
    }

    private void bitsStep(float dt) {
        int k = 0;
        while (k < bits) {
            int o = k * 7;
            bit[o + 4] -= 9.81f * dt;
            bit[o] += bit[o + 3] * dt;
            bit[o + 1] += bit[o + 4] * dt;
            bit[o + 2] += bit[o + 5] * dt;
            bit[o + 6] -= dt;
            if (bit[o + 6] <= 0f) {
                System.arraycopy(bit, (bits - 1) * 7, bit, o, 7);
                bits--;
            } else k++;
        }
    }

    // ---- drawing ----

    static final int WOOD_C = 0xB98E5E, BLUE_C = 0x2F66D0, CHEVRON = 0xBFD8FF, YELLOW = 0xF2C230, BLACK = 0x23252A, POST = 0x8A9098,
            PURPLE = 0x7442C8, STAR = 0xF8F4EA, PIN = 0xF2EEE6, PIN_BAND = 0xC8352E, PAD_LIT = 0x3FE0E8, PAD_DARK = 0x2A4A5A,
            CLOUD = 0xF2F4F6, GATE_RED = 0xD8342C, GATE_BLUE = 0x2F5BD8, STONE_C = 0x8E8A82;

    private final float[] rot = new float[9], m2 = new float[9];

    /** A turn for a piece of the way at sample i: across, up and along. */
    private void wayRot(int i, float[] m) {
        float a = yaw[i], th = (float) Math.atan(slope[i]);
        float ca = (float) Math.cos(a), sa = (float) Math.sin(a), ct = (float) Math.cos(th), st = (float) Math.sin(th);
        // along f = (sa ct, st, ca ct); across r = (ca, 0, -sa); up = f x r
        float fx = sa * ct, fy = st, fz = ca * ct, rx = ca, ry = 0f, rz = -sa;
        float ux = fy * rz - fz * ry, uy = fz * rx - fx * rz, uz = fx * ry - fy * rx;
        m[0] = rx; m[1] = ux; m[2] = fx;
        m[3] = ry; m[4] = uy; m[5] = fy;
        m[6] = rz; m[7] = uz; m[8] = fz;
    }

    /** Where the eye is now and where it looks: into out (eye x y z, ahead x y z). */
    void eye(float dt, float[] out) {
        float[] p = tmp;
        float tx, ty, tz, lx, ly, lz;
        if (mode == FALL || mode == DONE && ball == null && eyeSet) {
            tx = eye[0];
            ty = eye[1];
            tz = eye[2];
            if (mode == FALL) {
                look[0] = bx;
                look[1] = by;
                look[2] = bz;
            }
            lx = look[0];
            ly = look[1];
            lz = look[2];
        } else {
            float bs = mode == PINS && ball != null ? Math.min(ball.pz, HEAD_PIN - HANDOVER) + laneAt * DS : mode == PINS || mode == DONE ? (laneAt * DS + HEAD_PIN - HANDOVER) : s;
            float bu = mode == PINS && ball != null ? ball.px : u;
            point(Math.max(0f, bs - 6f), bu * 0.5f, 2.7f, p);
            tx = p[0];
            ty = p[1];
            tz = p[2];
            point(bs + 6f, bu * 0.4f, 0.2f, p);
            lx = look[0] = p[0];
            ly = look[1] = p[1];
            lz = look[2] = p[2];
        }
        if (!eyeSet || mode == READY && modeT < 0.05f) {
            eye[0] = tx;
            eye[1] = ty;
            eye[2] = tz;
            eyeSet = true;
        } else {
            float k = Math.min(1f, dt * 5f);
            eye[0] += (tx - eye[0]) * k;
            eye[1] += (ty - eye[1]) * k;
            eye[2] += (tz - eye[2]) * k;
        }
        out[0] = eye[0];
        out[1] = eye[1];
        out[2] = eye[2];
        out[3] = lx - eye[0];
        out[4] = ly - eye[1];
        out[5] = lz - eye[2];
    }

    /** Where the ball is in the world: into out. */
    void ballAt(float[] out) {
        if (mode == FALL) {
            out[0] = bx;
            out[1] = by;
            out[2] = bz;
        } else if (ball != null) laneToWorld(ball.px, ball.py, ball.pz, out);
        else point(s, u, R, out);
    }

    private void laneToWorld(float x, float y, float z, float[] out) {
        int i = laneAt;
        float a = yaw[i], c = (float) Math.cos(a), sn = (float) Math.sin(a);
        out[0] = wx[i] + c * x + sn * z;
        out[1] = wy[i] + y;
        out[2] = wz[i] - sn * x + c * z;
    }

    /** The lane's turn times a body's (row by row) into m. */
    private void laneRot(Body b, float[] m) {
        float a = yaw[laneAt], c = (float) Math.cos(a), sn = (float) Math.sin(a);
        float[] r = m2;
        r[0] = b.r00; r[1] = b.r01; r[2] = b.r02;
        r[3] = b.r10; r[4] = b.r11; r[5] = b.r12;
        r[6] = b.r20; r[7] = b.r21; r[8] = b.r22;
        for (int j = 0; j < 3; j++) {
            m[j] = c * r[j] + sn * r[6 + j];
            m[3 + j] = r[3 + j];
            m[6 + j] = -sn * r[j] + c * r[6 + j];
        }
    }

    void draw(DrawList d, float eyeS) {
        float from = Math.max(0f, eyeS - 12f), to = eyeS + 140f;
        int i0 = at(from), i1 = Math.min(n - 1, at(to) + 1);
        float[] p = tmp;
        for (int i = i0; i < i1; i++) {
            wayRot(i, rot);
            float mx = (wx[i] + wx[i + 1]) * 0.5f, my = (wy[i] + wy[i + 1]) * 0.5f, mz = (wz[i] + wz[i + 1]) * 0.5f;
            float hl = DS * 0.5f + 0.03f, h = half[i];
            // the deck, its top on the way
            int col = blue[i] ? BLUE_C : WOOD_C;
            d.box(mx - rot[1] * 0.12f, my - rot[4] * 0.12f, mz - rot[7] * 0.12f, h, 0.12f, hl, rot, col, blue[i] ? DrawList.PAINT : DrawList.WOOD);
            // the rails, yellow and black a meter each
            int stripe = (i / 2) % 2 == 0 ? YELLOW : BLACK;
            if (railL[i]) d.box(mx - rot[0] * (h + 0.07f) + rot[1] * 0.11f, my - rot[3] * (h + 0.07f) + rot[4] * 0.11f,
                    mz - rot[6] * (h + 0.07f) + rot[7] * 0.11f, 0.07f, 0.13f, hl, rot, stripe, DrawList.PAINT);
            if (railR[i]) d.box(mx + rot[0] * (h + 0.07f) + rot[1] * 0.11f, my + rot[3] * (h + 0.07f) + rot[4] * 0.11f,
                    mz + rot[6] * (h + 0.07f) + rot[7] * 0.11f, 0.07f, 0.13f, hl, rot, stripe, DrawList.PAINT);
            // chevrons on the blue, every three meters, pointing on
            if (blue[i] && i % 6 == 0) chevron(d, i);
            // posts down into the clouds, every sixteen meters
            if (i % 32 == 0) d.box(mx, my - 40f, mz, 0.22f, 39.8f, 0.22f, POST, DrawList.PAINT);
        }
        // the gate: its posts, its beam, the checkered line
        if (gateAt >= i0 && gateAt < i1) gate(d);
        // the lane's back and sides
        if (laneAt + 4 < i1) laneWalls(d);
        // the cubes
        for (int c = 0; c < cubes; c++) {
            if (cubeGone[c] || cubeS[c] < from || cubeS[c] > to) continue;
            point(cubeS[c], cubeU[c], CUBE, p);
            wayRot(at(cubeS[c]), rot);
            cubeAt(d, p[0], p[1], p[2], CUBE, rot);
        }
        for (int k = 0; k < bits; k++) {
            int o = k * 7;
            float sz = 0.14f * Math.min(1f, bit[o + 6] * 2f);
            d.box(bit[o], bit[o + 1], bit[o + 2], sz, sz, sz, k % 3 == 0 ? STAR : PURPLE, DrawList.PAINT);
        }
        // the pad
        if (padS >= 0f && padS > from && padS < to) {
            point(padS, padU, 0.015f, p);
            wayRot(at(padS), rot);
            d.box(p[0], p[1], p[2], PAD, 0.02f, PAD, rot, padTaken ? PAD_DARK : PAD_LIT, padTaken ? DrawList.PAINT : DrawList.GLOW);
            if (!padTaken) {
                float glow = 0.5f + 0.5f * (float) Math.sin(clock * 4f);
                d.box(p[0], p[1] + 0.6f + glow * 0.2f, p[2], 0.05f, 0.6f, 0.05f, PAD_LIT, DrawList.GLOW);
            }
        }
        // a new ball out of a beam of light
        if (mode == READY && s > R + 0.1f) {
            point(s, 0f, 1.6f, p);
            float k = 1f - modeT / HOLD;
            d.box(p[0], p[1], p[2], 0.4f * k, 1.6f, 0.4f * k, PAD_LIT, DrawList.GLOW);
        }
        // the ball
        if (mode != DONE) {
            ballAt(p);
            if (ball != null) {
                laneRot(ball, rot);
                d.ball(p[0], p[1], p[2], R, rot, STONE_C, DrawList.STONE);
            } else {
                spinMatrix(rot);
                if (!(mode == FALL && by < wy[at(s)] - 60f)) d.ball(p[0], p[1], p[2], R, rot, STONE_C, DrawList.STONE);
            }
        }
        // the pins
        if (i1 >= laneAt) pinsDraw(d);
        // the clouds
        for (int k = 0; k < clouds; k++) {
            int o = k * 4;
            float r = cloud[o + 3];
            d.ellipsoid(cloud[o], cloud[o + 1], cloud[o + 2], r, r * 0.42f, r * 0.8f, null, CLOUD, DrawList.MATTE);
            d.ellipsoid(cloud[o] + r * 0.5f, cloud[o + 1] + r * 0.15f, cloud[o + 2] - r * 0.2f, r * 0.6f, r * 0.35f, r * 0.55f, null, CLOUD, DrawList.MATTE);
        }
    }

    private void chevron(DrawList d, int i) {
        float a = yaw[i];
        float[] p = tmp;
        for (int side = -1; side <= 1; side += 2) {
            point(i * DS + 0.3f, side * 0.32f, 0.006f, p);
            float b = a + side * 0.75f;
            yawRot(b, rot);
            d.box(p[0], p[1], p[2], 0.06f, 0.006f, 0.42f, rot, CHEVRON, DrawList.PAINT);
        }
    }

    private static void yawRot(float a, float[] m) {
        float c = (float) Math.cos(a), sn = (float) Math.sin(a);
        m[0] = c; m[1] = 0f; m[2] = sn;
        m[3] = 0f; m[4] = 1f; m[5] = 0f;
        m[6] = -sn; m[7] = 0f; m[8] = c;
    }

    private void cubeAt(DrawList d, float x, float y, float z, float hs, float[] m) {
        // gold at the edges, purple on the faces, a white mark in each face's middle
        d.box(x, y, z, hs, hs, hs, m, 0xE2B23A, DrawList.GOLD);
        float in = hs * 0.86f, out = hs * 1.03f;
        d.box(x, y, z, out, in, in, m, PURPLE, DrawList.PAINT);
        d.box(x, y, z, in, out, in, m, PURPLE, DrawList.PAINT);
        d.box(x, y, z, in, in, out, m, PURPLE, DrawList.PAINT);
        float st = hs * 0.26f, far = hs * 1.06f;
        d.box(x, y, z, far, st, st, m, STAR, DrawList.PAINT);
        d.box(x, y, z, st, far, st, m, STAR, DrawList.PAINT);
        d.box(x, y, z, st, st, far, m, STAR, DrawList.PAINT);
    }

    private void gate(DrawList d) {
        float[] p = tmp;
        float gs = gateAt * DS, h = half[gateAt];
        yawRot(yaw[gateAt], rot);
        for (int side = -1; side <= 1; side += 2) {
            point(gs, side * (h + 0.45f), 1.8f, p);
            d.box(p[0], p[1], p[2], 0.22f, 1.8f, 0.22f, rot, side < 0 ? GATE_RED : GATE_BLUE, DrawList.PAINT);
        }
        for (int k = 0; k < 8; k++) {
            float uu = -(h + 0.45f) + (k + 0.5f) * (2f * h + 0.9f) / 8f;
            point(gs, uu, 3.75f, p);
            d.box(p[0], p[1], p[2], (h + 0.45f) / 8f, 0.18f, 0.2f, rot, k % 2 == 0 ? GATE_RED : GATE_BLUE, DrawList.PAINT);
        }
        // the checkered line across the deck
        int cols = 10;
        for (int r = 0; r < 2; r++)
            for (int k = 0; k < cols; k++) {
                float uu = -h + (k + 0.5f) * 2f * h / cols;
                point(gs + (r - 0.5f) * 0.3f, uu, 0.008f, p);
                d.box(p[0], p[1], p[2], h / cols, 0.008f, 0.15f, rot, (k + r) % 2 == 0 ? 0xF4F2EC : BLACK, DrawList.PAINT);
            }
    }

    private void laneWalls(DrawList d) {
        float[] p = tmp;
        yawRot(yaw[laneAt], rot);
        // the pit's back wall, dark wood
        laneToWorld(0f, 0.6f, LANE_LEN + 0.3f, p);
        d.box(p[0], p[1], p[2], LANE_HALF + 0.3f, 0.6f, 0.3f, rot, 0x4A3A2C, DrawList.WOOD);
        // the pin deck's lighter boards
        laneToWorld(0f, 0.004f, HEAD_PIN + 1.6f, p);
        d.box(p[0], p[1], p[2], LANE_HALF, 0.004f, 2.4f, rot, 0xE2C08E, DrawList.WOOD);
        // a dot where each pin stands
        for (int row = 0; row < 4; row++)
            for (int c = 0; c <= row; c++) {
                laneToWorld((c - row * 0.5f) * SPACING, 0.01f, HEAD_PIN + row * SPACING * 0.866f, p);
                d.box(p[0], p[1], p[2], 0.08f, 0.006f, 0.08f, rot, PIN_BAND, DrawList.PAINT);
            }
    }

    private void pinsDraw(DrawList d) {
        if (pins[0] == null) setPins();
        float[] p = tmp;
        for (int k = 0; k < 10; k++) {
            Body b = pins[k];
            if (b == null || b.gone) continue;
            laneRot(b, rot);
            // the pin's own up, in the world
            float ux = rot[1], uy = rot[4], uz = rot[7];
            laneToWorld(b.px, b.py, b.pz, p);
            float hy = PIN_HY, hx = PIN_HX;
            d.ellipsoid(p[0] - ux * hy * 0.32f, p[1] - uy * hy * 0.32f, p[2] - uz * hy * 0.32f, hx * 1.05f, hy * 0.62f, hx * 1.05f, rot, PIN, DrawList.MATTE);
            d.ellipsoid(p[0] + ux * hy * 0.32f, p[1] + uy * hy * 0.32f, p[2] + uz * hy * 0.32f, hx * 0.62f, hy * 0.2f, hx * 0.62f, rot, PIN_BAND, DrawList.MATTE);
            d.ellipsoid(p[0] + ux * hy * 0.66f, p[1] + uy * hy * 0.66f, p[2] + uz * hy * 0.66f, hx * 0.8f, hy * 0.3f, hx * 0.8f, rot, PIN, DrawList.MATTE);
        }
    }

    /** How far along the eye's ball is, for what is drawn round it. */
    float eyeS() {
        if (mode == PINS || mode == DONE && s >= laneAt * DS) return laneAt * DS;
        return s;
    }

    // ---- the flat layer ----

    static final int GOLD_BAR = 0xFFF2C230, BAR_BACK = 0xC0202630, CREAM = 0xFFF4E8D2, DIM = 0x80F4E8D2, RED_X = 0xFFE0453A;

    /** Over the scene: how far along, the pins, the balls, the skip button, the key back; at first, how to lead the ball. */
    void flat(Px f, int w, int h, String how) {
        if (clock < HOW_T && how != null) {
            int a = Math.round(255 * Math.min(1f, (HOW_T - clock) / 0.5f));
            int tw = PixelFont.width(how, 1), tx = w / 2 - tw / 2, ty = Math.round(h * 0.66f);
            f.rect(tx - 8, ty - 6, tx + tw + 8, ty + 13, (a * 0xA0 / 255) << 24 | 0x202630);
            PixelFont.draw(f, how, tx, ty, 1, a << 24 | 0xF4E8D2);
        }
        int cx0 = w / 2;
        // how far along the way: a gold bar
        float along = Math.min(1f, s / (laneAt * DS));
        if (mode == PINS || mode == DONE && ball == null && s >= laneAt * DS) along = 1f;
        int bx0 = cx0 - 64, bx1 = cx0 + 64, by0 = 24, by1 = 31;
        f.rect(bx0 - 2, by0 - 2, bx1 + 2, by1 + 2, BAR_BACK);
        f.rect(bx0, by0, bx0 + Math.round((bx1 - bx0) * along), by1, GOLD_BAR);
        // the pins, as seen from above: standing bright, fallen dim
        int k = 0;
        for (int row = 0; row < 4; row++)
            for (int c = 0; c <= row; c++) {
                float x = cx0 + (c - row * 0.5f) * 9f, y = 62f - row * 7.8f + 0f;
                f.disc(x, y + 0f, 3.2f, 0x90202630);
                f.disc(x, y, 2.4f, pinDown[k] ? DIM & 0x50FFFFFF : CREAM);
                k++;
            }
        // the balls: in hand, a stone; fallen off the way, a cross; thrown, an empty place
        Panel.skipButton(f, w - SKIP_IN, SKIP_Y);
        for (int q = 0; q < had; q++) {
            float x = w - SKIP_IN, y = SKIP_Y + 40 + q * 28;
            f.disc(x, y, 11f, 0xC0202630);
            if (q < left) {
                f.disc(x, y, 8.5f, 0xFF8E8A82);
                f.disc(x - 2.5f, y - 2.5f, 3f, 0xFFB8B3AA);
            } else if (q >= left + fell) {
                // thrown at the pins: an empty place
                f.disc(x, y, 8.5f, 0xFF3A3F48);
            } else {
                f.disc(x, y, 8.5f, 0xFF4A4E56);
                for (int e = -5; e <= 5; e++) {
                    f.rect((int) x + e, (int) y + e - 1, (int) x + e + 2, (int) y + e + 1, RED_X);
                    f.rect((int) x + e, (int) y - e - 1, (int) x + e + 2, (int) y - e + 1, RED_X);
                }
            }
        }
        Rink.key(f, h);
    }

    static final int SKIP_IN = 24, SKIP_Y = 30;
    /** How long the line on how to lead the ball stays, at the start. */
    static final float HOW_T = 4f;

    boolean onSkip(float x, float y, int w) {
        return Math.abs(x - (w - SKIP_IN)) < Panel.SKIP_NEAR && Math.abs(y - SKIP_Y) < Panel.SKIP_NEAR;
    }

    /** For the desktop stand: how it stands. */
    String state() {
        return "lane " + new String[]{"ready", "roll", "fall", "pins", "done"}[mode] + ", s " + String.format("%.1f", s) + "/" + String.format("%.1f", laneAt * DS)
                + ", u " + String.format("%.2f", u) + ", v " + String.format("%.1f", v) + ", balls " + left + "/" + had + ", down " + down
                + (auto ? ", auto" : "") + (padTaken ? ", pad" : "")
                + (ball != null ? String.format(", ball %.2f %.2f %.2f v %.2f %.2f w %.1f", ball.px, ball.py, ball.pz, ball.vx, ball.vz, ball.wx) : "");
    }
}
