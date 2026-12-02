package com.shumtugle.skydysh;

/**
 * The two of the moto club who ride the night motocross with her, one slate, one black. On the
 * village square they wait either side of the club's scooter for her; once she is on it they ride
 * with her (the first a little ahead, showing the way, the other a little behind; she stopped,
 * they stop) to the club and up onto the start mound, and wait there. As she comes over its top,
 * the lap is raced: round the track and its loop to the finish. Then on with her again, down the
 * trail, over the ridge and the canal; once she is down on the far bank, the race through the town
 * to the round tower's lift. There they stop and stay: up in the lift and off the roof she goes
 * alone.
 *
 * Each goes the legs of the course as she does (see Course: steered as the stand's rider is,
 * passed as hers are), with its own count; round the loop and over the canal they are flown by
 * script, as she is; through the town each follows its own way found once by a navigator of its
 * own. In a race each has its pace, eased off a little far ahead of her and pressed a little far
 * behind, so a race is one to be won or lost. They are drawn, not walls.
 */
final class Companions {
    static final int N = 2;

    // the pace: escorting her, how far ahead of her each keeps (along the way), how it closes; racing, each one's own
    static final float[] ESCORT_GAP = {9f, -7f}, RACE_PACE = {15.6f, 14.8f}, TOWN_PACE = {17.2f, 16.4f};
    static final float ESCORT_K = 0.9f, ESCORT_TOP = 21f;
    /** Far ahead of her (along the way) a racer eases to so much of its pace; far behind, presses to so much. */
    static final float EASE_FROM = 30f, EASE = 0.82f, PRESS = 1.14f;
    /** How hard they gather way and lose it; how tight they can turn (the least radius); how far ahead they look. */
    static final float GATHER = 6f, BRAKE = 12f, TURN_R = 4.5f, LOOK = 7f;
    /** So far aside of the way each keeps (the first right, the other left). */
    static final float ASIDE = 1.3f;
    /** A fall's pull, as the scooter's. */
    static final float G = 13f;

    final float[] x = new float[N], y = new float[N], z = new float[N], heading = new float[N], speed = new float[N];
    private final float[] vy = new float[N];
    final int[] gate = new int[N];
    /** Where they waited, where each finished the lap and the town (the order: 1, 2, 3 with her). */
    final int[] lapPlace = new int[N], townPlace = new int[N];
    private int finishedLap, finishedTown;
    private final boolean[] parked = new boolean[N];
    // round the loop: how far round (-1, not on it), how fast in
    private final float[] round = new float[N], roundV = new float[N];
    // over the canal: in the air off the kicker
    private final boolean[] flying = new boolean[N];
    // through the town: each one's way
    private final float[][] town = new float[N][];
    private final int[] townN = new int[N], townSeg = new int[N];
    private final Nav plan = new Nav();
    private final float[] out = new float[3], at = new float[3], turnM = new float[9];
    private final Pickup[] bike = new Pickup[N];
    boolean on;

    /** On the square either side of the club's scooter, facing out along the road to the club. */
    void reset() {
        on = true;
        float h = Club.ROAD_BEARING, fx = (float) Math.sin(h), fz = (float) Math.cos(h);
        for (int k = 0; k < N; k++) {
            float side = k == 0 ? -Course.WAIT_ASIDE : Course.WAIT_ASIDE;
            x[k] = Course.waitX() + fz * side - fx * Course.WAIT_BACK;
            z[k] = Course.waitZ() - fx * side - fz * Course.WAIT_BACK;
            y[k] = 0f;
            heading[k] = h;
            speed[k] = 0f;
            vy[k] = 0f;
            gate[k] = Course.VILLAGE;
            round[k] = -1f;
            flying[k] = false;
            parked[k] = false;
            with[k] = false;
            townN[k] = 0;
            townSeg[k] = 0;
            lapPlace[k] = 0;
            townPlace[k] = 0;
        }
        finishedLap = 0;
        finishedTown = 0;
    }

    /** How far on the way one is at (px, pz) on leg g: its legs passed, less how far it is from the next. */
    static float progress(int g, float px, float pz) {
        if (g >= Course.LEGS.length) return g * 10000f;
        float[] l = Course.LEGS[g];
        return g * 10000f - (float) Math.hypot(px - l[0], pz - l[2]);
    }

    /** Whether leg g is raced: the lap, or the town to the tower. */
    static boolean racing(int g) {
        return g >= Course.FIRST_TURN && g <= Course.FINISH || g == Course.TOWER;
    }

    /**
     * A step with her on leg herGate at (hx, hz), her speed hs; the place the race leg she has
     * just passed gave her is told by place().
     */
    void update(float dt, City city, int herGate, float hx, float hz, float hs) {
        if (!on) return;
        float her = progress(herGate, hx, hz);
        // off the way the fireflies show: they leave it with her, and come back to it with her
        boolean off = herGate > Course.VILLAGE && Course.offWay(herGate, hx, hz);
        for (int k = 0; k < N; k++) {
            if (off && !parked[k] && round[k] < 0f && !flying[k]) {
                follow(k, dt, city, hx, hz, hs);
                with[k] = true;
                continue;
            }
            // back on it: on the leg she is on, if they were behind it
            if (with[k]) {
                with[k] = false;
                if (gate[k] < herGate && herGate <= Course.OVER_CANAL) gate[k] = herGate;
            }
            step(k, dt, city, herGate, her, hs);
        }
    }

    /** One put by script at (px, py, pz) facing h, standing (the ropes at the canal). */
    void hold(int k, float px, float py, float pz, float h) {
        x[k] = px;
        y[k] = py;
        z[k] = pz;
        heading[k] = h;
        speed[k] = 0f;
        vy[k] = 0f;
        round[k] = -1f;
        flying[k] = false;
    }

    /** Whether each is off the way with her now. */
    private final boolean[] with = new boolean[N];
    /** Off the way with her: so far from her each keeps (the first a little ahead of the other), so far aside. */
    static final float WITH_NEAR = 5f, WITH_ASIDE = 2.6f;

    /** One off the way with her (at hx, hz, going hs): to its place by her side, as fast as it takes to keep it. */
    private void follow(int k, float dt, City city, float hx, float hz, float hs) {
        float dx = hx - x[k], dz = hz - z[k], l = (float) Math.hypot(dx, dz);
        if (l < 0.01f) l = 0.01f;
        float side = k == 0 ? WITH_ASIDE : -WITH_ASIDE;
        float tx = hx - dx / l * WITH_NEAR + dz / l * side, tz = hz - dz / l * WITH_NEAR - dx / l * side;
        float gap = (float) Math.hypot(tx - x[k], tz - z[k]);
        float want = gap < 1.5f ? Math.min(hs, 3f) : Math.min(ESCORT_TOP, Math.max(hs, 4f) + gap * ESCORT_K);
        drive(k, dt, city, tx, tz, want);
    }

    private void step(int k, float dt, City city, int herGate, float her, float hs) {
        int g = gate[k];
        // waiting: on the square till she is on the scooter; on the mound's top till she is there; on the far bank till she is down
        if (g == Course.VILLAGE) {
            if (herGate == Course.VILLAGE) return;
            gate[k] = g = Course.CLUB;
        }
        if (parked[k]) {
            // at the tower: to its place beside the doorway, one either side of her way in, and stop
            float px = Tower.DOOR_X - 3.5f, pz = Tower.CAGE_Z + (k == 0 ? -1f : 1f) * (Tower.DOOR_HALF + 2.6f);
            if (Math.hypot(px - x[k], pz - z[k]) > 3f) {
                drive(k, dt, city, px, pz, 4f);
                return;
            }
            // there: stopped, turned to the doorway
            speed[k] = Math.max(0f, speed[k] - BRAKE * dt);
            x[k] += (float) Math.sin(heading[k]) * speed[k] * dt;
            z[k] += (float) Math.cos(heading[k]) * speed[k] * dt;
            heading[k] += World.turnTo(heading[k], (float) Math.PI * 0.5f) * Math.min(1f, dt * 2f);
            y[k] = city.ground(x[k], z[k]);
            return;
        }
        if (g == Course.FIRST_TURN && herGate < Course.FIRST_TURN || g == Course.TOWER && herGate < Course.TOWER) {
            speed[k] = Math.max(0f, speed[k] - BRAKE * dt);
            return;
        }
        // round the loop, flown
        if (round[k] >= 0f) {
            loopStep(k, dt);
            return;
        }
        if (g == Course.LOOP && Club.near(x[k], z[k], 0f)) {
            float u = x[k] - Club.CX, v = z[k] - Club.CZ;
            if (u > Club.LOOP_U - 1.5f && u < Club.LOOP_U + 1f && Math.abs(v - Club.LOOP_V) < 5f && Math.sin(heading[k]) > 0.5f) {
                round[k] = 0f;
                roundV[k] = Math.max(speed[k], Club.LOOP_MIN + 1f);
                loopStep(k, dt);
                return;
            }
        }
        // what way, how fast
        float want;
        float mine = progress(g, x[k], z[k]);
        if (racing(g)) {
            float pace = g == Course.TOWER ? TOWN_PACE[k] : RACE_PACE[k];
            float ahead = mine - her;
            want = ahead > EASE_FROM ? pace * EASE : ahead < -EASE_FROM ? Math.min(ESCORT_TOP, pace * PRESS) : pace;
        } else {
            float gap = mine - her - ESCORT_GAP[k];
            want = Math.max(0f, Math.min(ESCORT_TOP, Math.max(hs, 2f) - gap * ESCORT_K));
            if (hs < 0.5f && gap > -3f) want = 0f;
        }
        // the kicker over the canal: square to it, fast enough, and off
        if (g == Course.OVER_CANAL || g == Course.GROVE) {
            if (Math.abs(x[k] - Trail.JUMP_X) < Trail.RAMP_HALF + 1f && z[k] < Trail.KICK_FOOT + 1f && z[k] > Trail.KICK_LIP - 0.4f
                    && Math.cos(heading[k]) < -0.2f && !flying[k]) {
                x[k] = Trail.JUMP_X + (k == 0 ? 0.6f : -0.6f);
                heading[k] = (float) Math.PI;
                want = speed[k] = Math.max(speed[k], Trail.JUMP_MIN + 2.5f);
            }
        }
        // through the town: its own way, found once
        if (g == Course.TOWER && z[k] < City.EDGE_J * City.CELL + 8f) {
            if (townN[k] == 0) findTown(k);
            townAhead(k, out);
        } else Course.steer(g, x[k], y[k], z[k], out);
        // a little aside of the way, each its side
        float tx = out[0], tz = out[1], dx = tx - x[k], dz = tz - z[k], l = (float) Math.hypot(dx, dz);
        if (l > 0.5f && !flying[k]) {
            float s = k == 0 ? ASIDE : -ASIDE;
            tx += dz / l * s;
            tz -= dx / l * s;
        }
        drive(k, dt, city, tx, tz, want);
        // a leg passed
        if (Course.LEGS[g][4] != 4f && Course.through(g, x[k], y[k], z[k])) {
            if (g == Course.FINISH) lapPlace[k] = ++finishedLap;
            if (g == Course.TOWER) {
                townPlace[k] = ++finishedTown;
                parked[k] = true;
            }
            if (g < Course.TOWER) gate[k] = g + 1;
        }
    }

    /** On toward (tx, tz) at most so fast: turned no tighter than it can, the ground under it, in the air off a crest. */
    private void drive(int k, float dt, City city, float tx, float tz, float want) {
        float v = speed[k];
        v = v < want ? Math.min(want, v + GATHER * dt) : Math.max(want, v - BRAKE * dt);
        speed[k] = v;
        if (!flying[k]) {
            float a = (float) Math.atan2(tx - x[k], tz - z[k]), d = World.turnTo(heading[k], a), most = Math.max(1.2f, v / TURN_R) * dt;
            heading[k] += Math.max(-most, Math.min(most, d));
        }
        x[k] += (float) Math.sin(heading[k]) * v * dt;
        z[k] += (float) Math.cos(heading[k]) * v * dt;
        float gy = city.ground(x[k], z[k]);
        if (flying[k] || y[k] > gy + 0.05f) {
            // in the air: falling, till the ground comes up under it
            vy[k] -= G * dt;
            y[k] += vy[k] * dt;
            if (y[k] <= gy) {
                y[k] = gy;
                vy[k] = 0f;
                flying[k] = false;
            }
        } else {
            // on the ground: up with it; off a crest or the kicker's lip with what it had going up
            float rise = (gy - y[k]) / Math.max(1e-3f, dt);
            vy[k] = Math.max(0f, rise) * 0.88f;
            y[k] = gy;
            float ahead = city.ground(x[k] + (float) Math.sin(heading[k]) * v * dt, z[k] + (float) Math.cos(heading[k]) * v * dt);
            if (vy[k] > 2f && ahead < gy - 0.02f) flying[k] = true;
        }
    }

    /** Round the loop: on by the speed it has left at that height, its place and its turn; out at its foot again. */
    private void loopStep(int k, float dt) {
        float r = Club.LOOP_R, g = Club.LOOP_G, v0 = roundV[k];
        float vv = (float) Math.sqrt(Math.max(1f, v0 * v0 - 2f * g * r * (1f - (float) Math.cos(round[k]))));
        round[k] += vv / r * dt;
        speed[k] = vv;
        if (round[k] >= 2f * (float) Math.PI) {
            Club.onLoop(2f * (float) Math.PI, at);
            x[k] = at[0];
            y[k] = Club.ground(at[0], at[2]);
            z[k] = at[2];
            heading[k] = (float) Math.PI * 0.5f;
            speed[k] = v0;
            round[k] = -1f;
            gate[k] = Course.LOOP + 1;
            return;
        }
        Club.onLoop(round[k], at);
        x[k] = at[0];
        y[k] = at[1];
        z[k] = at[2];
        heading[k] = (float) Math.PI * 0.5f;
    }

    /** One's way through the town from where it is to the doorway, found by its own navigator. */
    private void findTown(int k) {
        plan.aim(Tower.DOOR_X - 4f, Tower.CAGE_Z);
        plan.update(0f, x[k], z[k], false, heading[k]);
        if (town[k] == null) town[k] = new float[512];
        townN[k] = plan.way(town[k]);
        if (townN[k] < 2) {
            town[k][0] = x[k];
            town[k][1] = z[k];
            town[k][2] = Tower.DOOR_X - 4f;
            town[k][3] = Tower.CAGE_Z;
            townN[k] = 2;
        }
    }

    /**
     * The point of one's way through the town so far on (it looks) from where it is along it, into
     * o (x, z): from its nearest stretch (never one behind the last it was on), on along the way.
     */
    private void townAhead(int k, float[] o) {
        float[] w = town[k];
        int n = townN[k], best = townSeg[k];
        float bd = Float.MAX_VALUE, bt = 0f;
        for (int a = townSeg[k]; a + 1 < n; a++) {
            float ax = w[a * 2], az = w[a * 2 + 1], dx = w[a * 2 + 2] - ax, dz = w[a * 2 + 3] - az, l2 = dx * dx + dz * dz;
            float t = l2 < 1e-4f ? 0f : Math.max(0f, Math.min(1f, ((x[k] - ax) * dx + (z[k] - az) * dz) / l2));
            float d = (float) Math.hypot(ax + dx * t - x[k], az + dz * t - z[k]);
            if (d < bd) {
                bd = d;
                best = a;
                bt = t;
            }
        }
        townSeg[k] = best;
        // on from the nearest point along the way, so far
        float left = LOOK;
        float px = w[best * 2] + (w[best * 2 + 2] - w[best * 2]) * bt, pz = w[best * 2 + 1] + (w[best * 2 + 3] - w[best * 2 + 1]) * bt;
        for (int a = best; a + 1 < n; a++) {
            float ex = w[a * 2 + 2], ez = w[a * 2 + 3], l = (float) Math.hypot(ex - px, ez - pz);
            if (l >= left) {
                o[0] = px + (ex - px) * left / l;
                o[1] = pz + (ez - pz) * left / l;
                return;
            }
            left -= l;
            px = ex;
            pz = ez;
        }
        o[0] = w[n * 2 - 2];
        o[1] = w[n * 2 - 1];
    }

    /** Her place in the race just won or lost on leg g (the lap's finish, the tower): one more than those in before her. */
    int place(int g) {
        return 1 + (g == Course.FINISH ? finishedLap : finishedTown);
    }

    /** Them drawn on their scooters, near the eye (ex, ez). */
    void draw(DrawList d, float ex, float ez, float time) {
        if (!on) return;
        for (int k = 0; k < N; k++) {
            float dx = x[k] - ex, dz = z[k] - ez;
            if (dx * dx + dz * dz > 300f * 300f) continue;
            if (bike[k] == null) bike[k] = new Pickup(0f, 0f, 0f, 0L, false, true);
            Pickup b = bike[k];
            b.x = x[k];
            b.y = y[k];
            b.z = z[k];
            b.heading = heading[k];
            b.tilt = round[k] >= 0f ? round[k] : 0f;
            b.setLean(0f);
            b.draw(d, time);
            b.seat(at);
            if (b.tilt != 0f) {
                b.tiltTurn(turnM);
                Frida.tilt = turnM;
                Frida.tiltAt[0] = b.x;
                Frida.tiltAt[1] = b.y;
                Frida.tiltAt[2] = b.z;
            }
            if (k == 0) Frida.slate = true;
            else Frida.black = true;
            Frida.draw(d, at[0], at[1] - Runner.SEAT_DROP, at[2], heading[k] + (float) Math.PI, Runner.SIZE, Frida.SIT, 0f);
            Frida.slate = false;
            Frida.black = false;
            Frida.tilt = null;
        }
    }
}
