package com.shumtugle.skydysh;

import java.util.Random;

/**
 * The covered rink: an ice hall in its own block, its glass doors on the street to the south.
 * The ice is marked out as a table for the game of pucks on air: rounded boards, a line and a
 * circle across the middle, a goal in the middle of each end. Freedie plays with her mallet, the
 * head of it down on the ice before her; across from her a black brum of the rink's club plays
 * with his. A big puck, first to seven.
 *
 * As a job, the sixteenth kind, its own story, the morning after the folder: the club is a player
 * short. Won once, the rink's door stays open to her, and a game is to be had from home's list.
 *
 * The game is the table's: the finger drives her from anywhere on the screen. At the first touch
 * she stays where she is and then follows the finger's moves, keeping the distance it started at,
 * so the finger can stay below her and the stroke is seen. She never leaves her own half. The
 * black brum plays by the same laws, a little slow and a little late: he guards his goal, cuts
 * the puck off and now and then attacks, straight or off a board.
 *
 * Table space: x across (to the right as the eye looks), z along the ice toward his goal, the
 * middle of the ice at the origin; in the hall, so many meters to a unit of it (S).
 */
final class Rink {
    /** Whether mission n is the rink: the sixteenth kind. */
    static boolean its(int n) {
        return World.kindOf(n) == 16;
    }

    // the hall: half its width, its depth from the door, its height
    static final float HALF = 10f, DEEP = 27f, HIGH = 21f;
    /** How far in from the door the middle of the ice is. */
    static final float ICE_V = 14.5f;
    /** Meters of hall to a unit of table. */
    static final float S = 7f;
    // the table: half its width and length, the rounded inner corners, the boards' thickness and height (meters)
    static final float B = 0.5f, L = 0.85f, RC = 0.09f, RW = 0.045f, BOARD_HIGH = 1.15f;
    /** Half the width of a goal mouth: a third of the ice's. */
    static final float GOAL = B / 3f;
    // the mallets (a player and the head of her mallet: a brum across) and the puck, a big one
    static final float MR = 0.065f, PR = 0.045f;
    // the boards give back this much of the puck's way, a mallet standing still this much; the
    // fastest puck crosses the ice in about half a second; the air over the ice hardly slows it
    static final float RAIL_E = 0.9f, HIT_E = 0.8f, MAX_V = 2f * L / 0.5f, DRAG = 0.06f;
    /** The way a mallet adds to the puck is counted up to this. */
    static final float MALLET_V = 4.5f;
    // the black brum: how fast he runs, how hard he starts and stops, how late he sees
    static final float RIVAL_SPEED = 2.1f, RIVAL_ACC = 14f, RIVAL_LATE = 0.14f;
    /** Goals to win a game. */
    static final int WIN = 7;
    /** After a goal, so long before the next puck; after a game, so long before the next one (or off the ice). */
    static final float GOAL_T = 1.0f, OVER_T = 2.6f;
    /** Where the players stand at the start, as a share of the half length from the middle. */
    static final float HOME_Z = 0.72f;
    // the eye: so high over the ice, so far back from its middle, looking at a point just past the middle
    static final float EYE_UP = 2.4f, EYE_Z = -1.55f, LOOK_Z = 0.15f;
    /** The ice's top over the floor. */
    static final float ICE = 0.06f;
    // the gate in the near boards: how far across, half its width (table)
    static final float GATE_X = 0.36f, GATE_HALF = 0.07f;

    // the job's steps: to the hall, in it, on the ice, done
    static final int GO = 0, INSIDE = 1, PLAY = 2, DONE = 3;
    // what happened in a frame: nothing, a game won, a game lost, off the ice
    static final int NOTHING = 0, WON = 1, LOST = 2, OFF = 3;

    int step = GO;
    float clock, doneAt = -1f;
    /** Whether this is the job's game (else one played for its own sake). */
    final boolean job;
    private final Random rnd;

    // the puck: where, how fast; whether it is on the ice
    float px, pz, vx, vz;
    private boolean onIce = true;
    // her: where, how fast; the finger holding her, and how far from the finger she is held
    float mx, mz = -HOME_Z * L;
    private float mvx, mvz;
    private boolean held;
    private float grabX, grabZ, lastFx, lastFz;
    // the black brum
    float rx, rz = HOME_Z * L;
    private float rvx, rvz;
    private final Brain rival, stand;
    // the score; the last goal (1 hers, 2 his) and how long ago; a game over
    int mine, theirs;
    private int scored;
    private float goalT = -1f, overT = -1f;
    float lit;
    private float time, railAt = -1f, hitAt = -1f, chargeAt = -99f;
    /** The organ's moments asked for: how many so far, and the last (see Organ). */
    int cues, cue;

    private void organ(int what) {
        cue = what;
        cues++;
    }
    // the organ's charge: the puck past so far toward his goal (of the half length), so fast at it; no oftener than so
    static final float CHARGE_Z = 0.35f, CHARGE_V = 1.6f, CHARGE_GAP = 15f;
    /** The organ's calls to the stands: one about so often (seconds), a little more or less. */
    static final float CALL_GAP = 30f;
    private float callAt = CALL_GAP * 0.6f;
    /** For the desktop stand: she played by a hand like his. */
    boolean auto;
    /** Games won, games lost, in this one. */
    int wins, losses;
    // which way each faces (world yaw, as she runs), turned toward the puck
    private float myYaw, hisYaw;
    private final World.Host host;

    Rink(World.Host host, boolean job, long seed) {
        this.host = host;
        this.job = job;
        rnd = new Random(seed);
        // each game his own: a shade quicker or slower, a shade later or sooner
        float pace = 0.92f + rnd.nextFloat() * 0.14f, late = 0.9f + rnd.nextFloat() * 0.25f;
        rival = new Brain(1, RIVAL_SPEED * pace, RIVAL_LATE * late);
        stand = new Brain(-1, RIVAL_SPEED * 1.15f, RIVAL_LATE);
        restart(-1);
    }

    boolean over() {
        return step == DONE;
    }

    boolean playing() {
        return step == PLAY;
    }

    // ---- the frame of the ice in the hall ----

    /** The middle of the ice in the town (x, z), and the ways across it and along it, set from the hall. */
    private static float cx, cz, rxa, rza, fxa, fza;

    static void frame(Indoors in) {
        cx = in.wx(0f, ICE_V);
        cz = in.wz(0f, ICE_V);
        float yaw = in.heading(0f, 1f);
        fxa = (float) Math.sin(yaw);
        fza = (float) Math.cos(yaw);
        rxa = fza;
        rza = -fxa;
    }

    /** A point of the table in the town: x, z. */
    static float wx(float x, float z) {
        return cx + (rxa * x + fxa * z) * S;
    }

    static float wz(float x, float z) {
        return cz + (rza * x + fza * z) * S;
    }

    /** A point of the town on the table: x, z. */
    static float tx(float x, float z) {
        return ((x - cx) * rxa + (z - cz) * rza) / S;
    }

    static float tz(float x, float z) {
        return ((x - cx) * fxa + (z - cz) * fza) / S;
    }

    /** A yaw in the town (as she runs) from a way on the table. */
    static float yawOf(float dx, float dz) {
        return (float) Math.atan2(rxa * dx + fxa * dz, rza * dx + fza * dz);
    }

    // ---- getting onto the ice ----

    /** Whether she stands on the ice, in the town (x, z). */
    static boolean onIce(float x, float z) {
        float a = tx(x, z), b = tz(x, z);
        return Math.abs(a) < B - 0.02f && b > -L + 0.02f && b < 0f;
    }

    /** Where she is led: through the gate in the near boards, a step on (x, z into out). */
    static void gate(float[] out) {
        out[0] = wx(GATE_X, -L - RW - 0.06f);
        out[1] = wz(GATE_X, -L - RW - 0.06f);
    }

    /** Where she stands off the ice again: before the gate, facing away from it (x, z, yaw into out). */
    static void offIce(float[] out) {
        out[0] = wx(GATE_X, -L - RW - 0.16f);
        out[1] = wz(GATE_X, -L - RW - 0.16f);
        out[2] = yawOf(0f, -1f);
    }

    /** Onto the ice: a game begins, she at her place, he at his, the puck on her half. */
    void start() {
        step = PLAY;
        mine = theirs = 0;
        goalT = overT = -1f;
        held = false;
        restart(-1);
        host.sound(Synth.WHOOSH, 0.35f, 1.4f);
        organ(Organ.FACEOFF);
    }

    /** Gone past, in the job: the game counted as played, the job done with it. */
    void skip() {
        if (!job) return;
        held = false;
        mine = theirs = 0;
        goalT = overT = -1f;
        restart(-1);
        step = DONE;
        doneAt = clock;
    }

    /** Off the ice before the game is over: the game put by. */
    void stop() {
        if (step == PLAY) step = job ? INSIDE : GO;
        held = false;
        mine = theirs = 0;
        goalT = overT = -1f;
        restart(-1);
    }

    // ---- the finger ----

    // the eye as last set, to turn a finger into a point on the ice
    private final float[] eye = {0f, 20f, 0f}, right = {1f, 0f, 0f}, up = {0f, 1f, 0f}, ahead = {0f, 0f, 1f};
    private float focal = 500f;
    private int fw = World.W, fh = 640;
    private final float[] at = new float[2];

    void touch(int type, float x, float y) {
        if (type == World.UP) {
            held = false;
            return;
        }
        onTable(x, y, at);
        lastFx = at[0];
        lastFz = at[1];
        if (type == World.DOWN || !held) {
            // she does not jump to the finger: she keeps her distance from it
            held = true;
            grabX = mx - at[0];
            grabZ = mz - at[1];
        }
    }

    /** The point of the ice under a frame point (table x, z). */
    private void onTable(float sx, float sy, float[] out) {
        float u = (sx - fw * 0.5f) / focal, v = (fh * 0.5f - sy) / focal;
        float dx = ahead[0] + right[0] * u + up[0] * v, dy = ahead[1] + right[1] * u + up[1] * v, dz = ahead[2] + right[2] * u + up[2] * v;
        if (dy > -1e-3f) dy = -1e-3f;
        float t = (Indoors.FLOOR + ICE - eye[1]) / dy;
        float wxp = eye[0] + dx * t, wzp = eye[2] + dz * t;
        out[0] = tx(wxp, wzp);
        out[1] = tz(wxp, wzp);
    }

    /** For the desktop stand: the frame point over a point of the table (x, y into out); false if behind the eye. */
    boolean frameAt(float x, float z, DrawList d, float[] out) {
        return d.project(wx(x, z), Indoors.FLOOR + ICE, wz(x, z), out);
    }

    // ---- the play ----

    /** A frame of the job or the game: what happened (see NOTHING). */
    int update(float dt) {
        clock += dt;
        if (step != PLAY || dt <= 0f) return NOTHING;
        time += dt;
        lit = Math.max(0f, lit - dt);
        rival.see(this, time);
        stand.see(this, time);
        int got = NOTHING;
        if (overT >= 0f && (overT += dt) >= OVER_T) {
            overT = -1f;
            boolean won = mine >= WIN;
            mine = theirs = 0;
            goalT = -1f;
            if (won || job) {
                // won, or the job's one game over whoever won it: off the ice (the job's done with it)
                held = false;
                restart(-1);
                if (job) {
                    step = DONE;
                    doneAt = clock;
                } else step = GO;
                return OFF;
            }
            // lost, on no job: the next game, at once
            restart(-1);
        }
        if (goalT >= 0f && overT < 0f && (goalT += dt) >= GOAL_T) {
            goalT = -1f;
            restart(scored == 1 ? 1 : -1);
        }
        // where they mean to be this frame
        float tx, tz;
        if (auto) {
            stand.plan(this, dt);
            run(mx, mz, stand.tx, stand.tz, stand.speed, dt);
            tx = runOut[0];
            tz = runOut[1];
        } else if (held) {
            tx = lastFx + grabX;
            tz = lastFz + grabZ;
        } else {
            tx = mx;
            tz = mz;
        }
        clampMallet(tx, tz, -1, at);
        tx = at[0];
        tz = at[1];
        rival.plan(this, dt);
        // he runs toward his mark, gathering and losing speed
        float ax = rival.tx - rx, az = rival.tz - rz, ad = (float) Math.sqrt(ax * ax + az * az);
        float want = Math.min(rival.speed, ad * 10f);
        float wvx = ad > 1e-5f ? ax / ad * want : 0f, wvz = ad > 1e-5f ? az / ad * want : 0f;
        float ccx = wvx - rvx, ccz = wvz - rvz, cd = (float) Math.sqrt(ccx * ccx + ccz * ccz), acc = RIVAL_ACC * dt;
        if (cd > acc) {
            ccx *= acc / cd;
            ccz *= acc / cd;
        }
        rvx += ccx;
        rvz += ccz;
        clampMallet(rx + rvx * dt, rz + rvz * dt, 1, at);
        float rtx = at[0], rtz = at[1];
        // in steps small enough that nothing passes through anything
        float myVx = (tx - mx) / dt, myVz = (tz - mz) / dt;
        float far = Math.max((float) Math.hypot(tx - mx, tz - mz), Math.max((float) Math.hypot(rtx - rx, rtz - rz),
                (float) Math.hypot(vx, vz) * dt));
        int n = Math.max(4, Math.min(48, (int) Math.ceil(far / (PR * 0.5f))));
        float h = dt / n, sx = (tx - mx) / n, sz = (tz - mz) / n, ox = (rtx - rx) / n, oz = (rtz - rz) / n;
        float hmvx = cap(myVx, myVz, 0), hmvz = cap(myVx, myVz, 1), hrvx = cap(rvx, rvz, 0), hrvz = cap(rvx, rvz, 1);
        float rx0 = rx, rz0 = rz;
        int before = mine * 16 + theirs;
        for (int i = 0; i < n; i++) {
            mx += sx;
            mz += sz;
            rx += ox;
            rz += oz;
            if (onIce && goalT < 0f && overT < 0f) puckStep(h, hmvx, hmvz, hrvx, hrvz);
        }
        mvx = myVx;
        mvz = myVz;
        rvx = (rx - rx0) / dt;
        rvz = (rz - rz0) / dt;
        if (mine * 16 + theirs != before && overT == 0f) got = mine >= WIN ? WON : LOST;
        // the puck racing at his goal, past the far line: the organ eggs her on (not every time);
        // and now and then, the puck in play, a call to the stands
        if (onIce && goalT < 0f && pz > CHARGE_Z * L && vz > CHARGE_V && time - chargeAt > CHARGE_GAP) {
            chargeAt = time;
            // the sound man not always quick to it
            if (rnd.nextBoolean()) {
                callAt = Math.max(callAt, time + CALL_GAP * 0.5f);
                organ(Organ.CHARGE);
            }
        } else if (onIce && goalT < 0f && overT < 0f && time > callAt) {
            callAt = time + CALL_GAP * (0.7f + 0.8f * rnd.nextFloat());
            if (time > CALL_GAP * 0.5f) organ(Organ.CALL);
        }
        // each turned toward the puck, as a player at the boards would
        myYaw = turnTo(myYaw, yawOf(px - mx, pz - mz), dt * 9f);
        hisYaw = turnTo(hisYaw, yawOf(px - rx, pz - rz), dt * 7f);
        return got;
    }

    private static float turnTo(float now, float to, float most) {
        float d = to - now;
        while (d > Math.PI) d -= 2f * (float) Math.PI;
        while (d < -Math.PI) d += 2f * (float) Math.PI;
        return now + Math.max(-most, Math.min(most, d));
    }

    private final float[] runOut = new float[2];

    /** One step toward a mark, no faster than so, into runOut. */
    private void run(float x, float z, float tx, float tz, float speed, float dt) {
        float dx = tx - x, dz = tz - z, d = (float) Math.sqrt(dx * dx + dz * dz), most = speed * dt;
        if (d > most) {
            dx *= most / d;
            dz *= most / d;
        }
        runOut[0] = x + dx;
        runOut[1] = z + dz;
    }

    /** A mallet's way, as the puck feels it: no more than MALLET_V. */
    private static float cap(float x, float z, int which) {
        float s = (float) Math.sqrt(x * x + z * z), k = s > MALLET_V ? MALLET_V / s : 1f;
        return (which == 0 ? x : z) * k;
    }

    /** A player kept on his own half (side -1 hers), inside the boards and the rounded corners. */
    static void clampMallet(float x, float z, int side, float[] out) {
        x = Math.max(-B + MR, Math.min(B - MR, x));
        if (side < 0) z = Math.max(-L + MR, Math.min(-MR, z));
        else z = Math.max(MR, Math.min(L - MR, z));
        float ox = B - RC, oz = L - RC;
        if (Math.abs(x) > ox && Math.abs(z) > oz) {
            float qx = Math.signum(x) * ox, qz = Math.signum(z) * oz;
            float dx = x - qx, dz = z - qz, d = (float) Math.sqrt(dx * dx + dz * dz), r = RC - MR;
            if (d > r) {
                x = qx + dx / d * r;
                z = qz + dz / d * r;
            }
        }
        out[0] = x;
        out[1] = z;
    }

    /** Both back to their places, the puck down on one half (-1 hers), still. */
    private void restart(int side) {
        mx = 0f;
        mz = -HOME_Z * L;
        rx = 0f;
        rz = HOME_Z * L;
        mvx = mvz = rvx = rvz = 0f;
        // a finger still down goes on holding her where she now is
        grabX = mx - lastFx;
        grabZ = mz - lastFz;
        myYaw = yawOf(0f, 1f);
        hisYaw = yawOf(0f, -1f);
        px = 0f;
        pz = side * 0.4f * L;
        vx = 0f;
        vz = 0f;
        onIce = true;
        rival.forget();
        stand.forget();
    }

    private void puckStep(float h, float mvx, float mvz, float rvx, float rvz) {
        float k = (float) Math.exp(-DRAG * h);
        vx *= k;
        vz *= k;
        px += vx * h;
        pz += vz * h;
        walls();
        knock(mx, mz, mvx, mvz, true);
        knock(rx, rz, rvx, rvz, false);
        // a puck caught between a player and the boards: the boards hold, the player gives way
        walls();
        unpin(true);
        unpin(false);
        float s = (float) Math.sqrt(vx * vx + vz * vz);
        if (s > MAX_V) {
            vx *= MAX_V / s;
            vz *= MAX_V / s;
        }
        if (pz > L + PR) goal(1);
        else if (pz < -L - PR) goal(2);
    }

    /** The boards: straight along the sides and ends, round in the corners; the goal mouths open, their posts hard. */
    private void walls() {
        float ox = B - RC, oz = L - RC;
        float ax = Math.abs(px), az = Math.abs(pz);
        if (ax > ox && az > oz && az < L + PR) {
            // a rounded corner: it turns the puck by its own curve
            float qx = Math.signum(px) * ox, qz = Math.signum(pz) * oz;
            float dx = px - qx, dz = pz - qz, d = (float) Math.sqrt(dx * dx + dz * dz), r = RC - PR;
            if (d > r) {
                float nx = dx / d, nz = dz / d;
                px = qx + nx * r;
                pz = qz + nz * r;
                reflect(nx, nz);
            }
            return;
        }
        if (px > B - PR) {
            px = B - PR;
            reflect(1f, 0f);
        } else if (px < -B + PR) {
            px = -B + PR;
            reflect(-1f, 0f);
        }
        if (Math.abs(px) >= GOAL) {
            if (pz > L - PR) {
                pz = L - PR;
                reflect(0f, 1f);
            } else if (pz < -L + PR) {
                pz = -L + PR;
                reflect(0f, -1f);
            }
        } else if (az > L) {
            // in the mouth: its sides hold it on the way in
            if (px > GOAL - PR) {
                px = GOAL - PR;
                if (vx > 0f) vx = -vx * RAIL_E;
            } else if (px < -GOAL + PR) {
                px = -GOAL + PR;
                if (vx < 0f) vx = -vx * RAIL_E;
            }
        }
        // the posts at the corners of each mouth
        for (int e = -1; e <= 1; e += 2)
            for (int s = -1; s <= 1; s += 2) {
                float dx = px - e * GOAL, dz = pz - s * L, d2 = dx * dx + dz * dz;
                if (d2 < PR * PR && d2 > 1e-12f) {
                    float d = (float) Math.sqrt(d2), nx = dx / d, nz = dz / d;
                    px = e * GOAL + nx * PR;
                    pz = s * L + nz * PR;
                    reflect(-nx, -nz);
                }
            }
    }

    /** The puck meets a board whose outward normal is (nx, nz): mirrored, a little slower. */
    private void reflect(float nx, float nz) {
        float vn = vx * nx + vz * nz;
        if (vn <= 0f) return;
        vx -= (1f + RAIL_E) * vn * nx;
        vz -= (1f + RAIL_E) * vn * nz;
        if (vn > 0.15f && time - railAt > 0.05f) {
            railAt = time;
            host.sound(Synth.WOOD, Math.min(0.85f, 0.25f + vn * 0.2f), 1.3f);
        }
    }

    /** A player meets the puck: put out of it, and off it, with the player's own way added; once. */
    private void knock(float hx, float hz, float hvx, float hvz, boolean her) {
        float dx = px - hx, dz = pz - hz, d2 = dx * dx + dz * dz, r = PR + MR;
        if (d2 >= r * r || d2 < 1e-12f) return;
        float d = (float) Math.sqrt(d2), nx = dx / d, nz = dz / d;
        px = hx + nx * r;
        pz = hz + nz * r;
        float rvn = (vx - hvx) * nx + (vz - hvz) * nz;
        if (rvn >= 0f) return;
        vx -= (1f + HIT_E) * rvn * nx;
        vz -= (1f + HIT_E) * rvn * nz;
        float s = -rvn;
        if (time - hitAt > 0.06f) {
            hitAt = time;
            host.sound(Synth.TOCK, Math.min(1f, 0.35f + s * 0.18f), her ? 1.0f : 0.85f);
            if (her) host.buzz(Math.min(25, 6 + (int) (s * 5f)));
        }
    }

    /** If the boards have pushed the puck back into a player, the player steps back from it. */
    private void unpin(boolean her) {
        float hx = her ? mx : rx, hz = her ? mz : rz;
        float dx = hx - px, dz = hz - pz, d2 = dx * dx + dz * dz, r = PR + MR;
        if (d2 >= r * r || d2 < 1e-12f) return;
        float d = (float) Math.sqrt(d2);
        if (her) {
            mx = px + dx / d * r;
            mz = pz + dz / d * r;
        } else {
            rx = px + dx / d * r;
            rz = pz + dz / d * r;
        }
    }

    /** A goal: 1 hers, through his end; 2 his, through hers. */
    private void goal(int who) {
        onIce = false;
        scored = who;
        goalT = 0f;
        lit = 1.2f;
        // no call to the stands on the heels of a goal
        callAt = Math.max(callAt, time + CALL_GAP * 0.4f);
        if (who == 1) {
            mine++;
            organ(mine >= WIN ? Organ.WON : Organ.HERS);
            host.sound(Synth.CHIME, 0.8f, 1.25f);
            host.buzz(30);
        } else {
            theirs++;
            organ(theirs >= WIN ? Organ.LOST : Organ.HIS);
            host.sound(Synth.CHIME, 0.45f, 0.8f);
        }
        if (mine >= WIN || theirs >= WIN) {
            overT = 0f;
            lit = OVER_T;
            if (mine >= WIN) {
                wins++;
                host.sound(Synth.BEAT, 0.8f, 1.2f);
            } else losses++;
        }
    }

    /** For the desktop stand: one goal from the game lost, the puck sent at her goal, she out of its way. */
    void standAgainst() {
        theirs = WIN - 1;
        held = false;
        mx = -(B - MR);
        mz = -(L - MR);
        mvx = mvz = 0f;
        px = 0f;
        pz = -0.3f;
        vx = 0f;
        vz = -MAX_V;
    }

    /** For the desktop stand: one goal from the game, the puck sent at his goal. */
    void standShot() {
        mine = WIN - 1;
        rx = B - MR;
        rz = L - MR;
        rvx = rvz = 0f;
        px = 0f;
        pz = 0.3f;
        vx = 0f;
        vz = MAX_V;
    }

    /** For the desktop stand: how it stands. */
    String state() {
        return "rink step " + step + ", " + mine + ":" + theirs + ", won " + wins + ", lost " + losses + (auto ? ", auto" : "")
                + String.format(java.util.Locale.ROOT, ", puck %.2f %.2f, her %.2f %.2f, his %.2f %.2f", px, pz, mx, mz, rx, rz);
    }

    // ---- a hand on the ice ----

    /**
     * A player's mind: it sees the puck a little late, picks a mark a few times a second and
     * makes small mistakes. Its goal is the end its side points to (1 the far end).
     */
    private final class Brain {
        final int side;
        final float speed, late;
        float tx, tz;
        private float think, err, aimX;
        private boolean bank;
        // what it has seen of the puck, one entry a frame
        private static final int N = 64;
        private final float[] hx = new float[N], hz = new float[N], hvx = new float[N], hvz = new float[N], ht = new float[N];
        private int head;

        Brain(int side, float speed, float late) {
            this.side = side;
            this.speed = speed;
            this.late = late;
            tz = side * HOME_Z * L;
        }

        void forget() {
            for (int i = 0; i < N; i++) ht[i] = -99f;
            think = 0f;
            newAim();
        }

        void newAim() {
            aimX = (rnd.nextFloat() - 0.5f) * GOAL * 1.2f;
            bank = rnd.nextFloat() < 0.3f;
            err = (rnd.nextFloat() - 0.5f) * 0.08f;
        }

        void see(Rink y, float now) {
            head = (head + 1) % N;
            hx[head] = y.px;
            hz[head] = y.pz;
            hvx[head] = y.vx;
            hvz[head] = y.vz;
            ht[head] = y.onIce && y.goalT < 0f ? now : -99f;
        }

        void plan(Rink y, float dt) {
            think -= dt;
            if (think > 0f) return;
            think = 0.07f + rnd.nextFloat() * 0.05f;
            // the puck as it was a moment ago
            int k = head;
            for (int i = 0; i < N; i++) {
                int j = (head - i + N) % N;
                if (ht[j] < 0f) break;
                k = j;
                if (y.time - ht[j] >= late) break;
            }
            if (ht[k] < 0f) {
                home(y);
                return;
            }
            // its own space: z toward its own goal
            float qx = hx[k], qz = hz[k] * side, qvx = hvx[k], qvz = hvz[k] * side;
            float me = side > 0 ? y.rx : y.mx, mez = (side > 0 ? y.rz : y.mz) * side;
            float sp = (float) Math.sqrt(qvx * qvx + qvz * qvz);
            float gx, gz;
            if (qz > 0f && (sp < 0.9f || qvz < -0.2f)) {
                // on its own half and slow, or going away: get behind it and strike at the other goal
                float ax = bank ? (qx > 0f ? -1f : 1f) * 2f * (B - PR) - aimX : aimX;
                float ux = qx - ax, uz = qz + L, ul = (float) Math.sqrt(ux * ux + uz * uz);
                ux /= ul;
                uz /= ul;
                float behind = (me - qx) * ux + (mez - qz) * uz, off = Math.abs((me - qx) * uz - (mez - qz) * ux);
                if (behind > 0f && off < MR * 0.7f) {
                    gx = qx - ux * 0.14f;
                    gz = qz - uz * 0.14f;
                } else if (behind < 0f && off < PR + MR + 0.01f) {
                    gx = qx + (me > qx ? 1f : -1f) * (PR + MR + 0.04f);
                    gz = qz + 0.04f;
                } else {
                    gx = qx + ux * (PR + MR + 0.03f);
                    gz = qz + uz * (PR + MR + 0.03f);
                }
            } else if (qvz > 0.05f) {
                // coming at it: where it will cross the line before its goal, off the side boards
                float zd = L - 0.2f, t = (zd - qz) / qvz;
                gx = fold(qx + qvx * Math.max(0f, t)) + err;
                gz = zd;
                if (qz > 0f && t < 0.25f) {
                    // close already: meet it
                    gx = qx + err;
                    gz = Math.max(qz + 0.02f, MR);
                }
            } else {
                home(y);
                if (qvz < -0.05f && qz < 0f) newAim();
                return;
            }
            set(gx, gz);
        }

        private void home(Rink y) {
            set(y.px * 0.35f, L - 0.2f);
        }

        private void set(float gx, float gz) {
            tx = gx;
            tz = gz * side;
        }
    }

    /** A point across the ice, folded back off the side boards as the puck would be. */
    private static float fold(float x) {
        float lim = B - PR, span = 4f * lim;
        float u = ((x + lim) % span + span) % span;
        return u < 2f * lim ? u - lim : 3f * lim - u;
    }

    // ---- the eye ----

    /** The eye over the near end, looking down the ice at a slant (x, y, z, yaw, pitch into e); the focal length, frame pixels. */
    static float eye(float[] e, int w) {
        float y = Indoors.FLOOR + ICE + EYE_UP * S, pitch = -(float) Math.atan2(EYE_UP, LOOK_Z - EYE_Z);
        e[0] = wx(0f, EYE_Z);
        e[1] = y;
        e[2] = wz(0f, EYE_Z);
        e[3] = yawOf(0f, 1f);
        e[4] = pitch;
        float cp = (float) Math.cos(pitch), sp = (float) Math.sin(pitch);
        float near = (-L - RW - EYE_Z) * cp + (-EYE_UP) * sp;
        return 0.95f * w * near / (2f * (B + RW + 0.03f));
    }

    /** The eye as the frame was drawn: kept, to turn a finger into a point on the ice. */
    void saw(DrawList d) {
        for (int k = 0; k < 3; k++) {
            eye[k] = d.eye[k];
            right[k] = d.right[k];
            up[k] = d.up[k];
            ahead[k] = d.ahead[k];
        }
        focal = d.focal;
        fw = d.w;
        fh = d.h;
    }

    // ---- what moves, drawn each frame ----

    /** How big the players are drawn on the ice: a little over a brum in the street, so the eye from on high finds them. */
    static final float ON_ICE = Chase.SIZE * 1.2f;
    private final float[] hands = new float[3];
    private static final float[] TURN = new float[9];

    /**
     * The puck, she (unless she is on her own feet off the ice) and the black brum, each with a
     * mallet, its head down on the ice before them.
     */
    void draw(DrawList d, float t, boolean her) {
        float y = Indoors.FLOOR + ICE;
        if (onIce) puck(d, px, pz, 1f);
        else if (goalT >= 0f && goalT < 0.3f) puck(d, px, pz + (scored == 1 ? 1f : -1f) * 0.05f * goalT / 0.3f, 1f - goalT / 0.3f);
        if (her) player(d, mx, mz, myYaw, t, false);
        Frida.black = true;
        player(d, rx, rz, hisYaw, t + 0.4f, true);
        Frida.black = false;
    }

    /** A player at (x, z) of the table, facing yaw, the mallet's head before them on the ice. */
    private void player(DrawList d, float x, float z, float yaw, float t, boolean his) {
        float y = Indoors.FLOOR + ICE;
        float bx = wx(x, z), bz = wz(x, z);
        float fx = (float) Math.sin(yaw), fz = (float) Math.cos(yaw);
        // standing back from the head, the head where the table's player is
        float back = 0.3f;
        float sx = bx - fx * back, sz = bz - fz * back;
        Frida.draw(d, sx, y, sz, yaw + (float) Math.PI, ON_ICE, Frida.HOLD, t);
        Frida.hands(sx, y, sz, yaw + (float) Math.PI, ON_ICE, hands);
        // the head on the ice before her, across her way
        float size = 2.4f, hy = y + Mallet.HEAD_HALF_Y * size;
        float hx = bx + fx * 0.22f, hz = bz + fz * 0.22f;
        for (int k = 0; k < 2; k++) {
            float dx = hx - hands[0], dy = hy - hands[1], dz = hz - hands[2], l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            size = l / Mallet.HEAD_MIDDLE;
            hy = y + Mallet.HEAD_HALF_Y * size;
        }
        float ax = hx - hands[0], ay = hy - hands[1], az = hz - hands[2], al = (float) Math.sqrt(ax * ax + ay * ay + az * az);
        ax /= al;
        ay /= al;
        az /= al;
        // its own z across her way, level, square to the handle; its own y = z x x
        float zx = fz, zy = 0f, zz = -fx, dot = zx * ax + zz * az;
        zx -= dot * ax;
        zy -= dot * ay;
        zz -= dot * az;
        float zl = (float) Math.sqrt(zx * zx + zy * zy + zz * zz);
        zx /= zl;
        zy /= zl;
        zz /= zl;
        float yx = zy * az - zz * ay, yy = zz * ax - zx * az, yz = zx * ay - zy * ax;
        TURN[0] = ax; TURN[1] = yx; TURN[2] = zx;
        TURN[3] = ay; TURN[4] = yy; TURN[5] = zy;
        TURN[6] = az; TURN[7] = yz; TURN[8] = zz;
        Mallet.draw(d, TURN, hands[0], hands[1], hands[2], size, 0f);
    }

    private static void puck(DrawList d, float x, float z, float k) {
        if (k <= 0.02f) return;
        float y = Indoors.FLOOR + ICE, r = PR * S * k;
        disc(d, wx(x, z), y + 0.1f, wz(x, z), r, 0.1f, 0x1E1D22, DrawList.RUBBER);
        disc(d, wx(x, z), y + 0.205f, wz(x, z), r * 0.72f, 0.008f, 0x3C3A42, DrawList.PLAIN);
    }

    private static final float[] SPOKE = new float[9];

    /** A round flat thing: six bars turned about the upright, their union a disc of radius r. */
    static void disc(DrawList d, float x, float y, float z, float r, float hy, int rgb, int mat) {
        for (int k = 0; k < 6; k++) {
            float a = k * (float) (Math.PI / 6), c = (float) Math.cos(a), s = (float) Math.sin(a);
            SPOKE[0] = c; SPOKE[1] = 0f; SPOKE[2] = s;
            SPOKE[3] = 0f; SPOKE[4] = 1f; SPOKE[5] = 0f;
            SPOKE[6] = -s; SPOKE[7] = 0f; SPOKE[8] = c;
            d.box(x, y, z, r, hy, r * 0.27f, SPOKE, rgb, mat);
        }
    }

    // ---- the hall, built once ----

    /**
     * The hall's own things, into its still list: the ice and its marks, the boards and the
     * goals, the stands along the sides with the town's brums in them, the club's colours on the
     * far wall, the roof's trusses and the lamps under them, the dark mats from the door to the gate.
     */
    static void furnish(Indoors in) {
        frame(in);
        DrawList d = in.still();
        float f = Indoors.FLOOR, top = f + in.high, w = Indoors.WALL, half = in.half, deep = in.deep;
        float y = f + ICE;
        // the floor round the ice: rubber, dark; a path of it to the gate
        in.box(d, 0f, f + 0.01f, deep * 0.5f, half, 0.01f, deep * 0.5f - w, 0x2E3238, DrawList.RUBBER);
        // the ice: a slab a little over the floor, out to the boards
        float ex = (B + RW) * S, ez = (L + RW) * S;
        d.box(cx, f + ICE * 0.5f, cz, ex, ICE * 0.5f, ez, null, 0xE9F3F8, DrawList.POLISHED);
        // the marks on it: the line across the middle and its circle, the arcs before the goals, all red;
        // two blue lines, a dot at each end's middle
        float lh = 0.004f;
        line(d, -B, 0f, B, 0f, 0.012f, y + lh, 0xC8363A);
        arc(d, 0f, 0f, 0.15f, 0.012f, 0f, (float) (Math.PI * 2), 48, y + lh, 0xC8363A);
        for (int s = -1; s <= 1; s += 2) {
            float a0 = s > 0 ? (float) Math.PI : 0f;
            arc(d, 0f, s * L, GOAL + 0.04f, 0.01f, a0, a0 + (float) Math.PI, 26, y + lh, 0xC8363A);
            line(d, -B, s * L * 0.42f, B, s * L * 0.42f, 0.014f, y + lh, 0x2F5FB8);
            arc(d, 0f, s * L * 0.66f, 0.018f, 0.03f, 0f, (float) (Math.PI * 2), 10, y + lh, 0xC8363A);
        }
        boards(d, in, y);
        goals(d, y);
        stands(d, in);
        // the far wall: the club's colours, black and brick, in long banners; a board for the score
        for (int k = -3; k <= 3; k++) {
            float u = k * 2.2f;
            boolean dark = (k & 1) == 0;
            in.box(d, u, f + 8.5f, deep - w - 0.05f, 0.75f, 3.6f, 0.03f, dark ? 0x1E1C22 : 0xB5553A, DrawList.GRAIN);
            in.box(d, u, f + 4.75f, deep - w - 0.06f, 0.75f, 0.15f, 0.03f, dark ? 0xB5553A : 0x1E1C22, DrawList.GRAIN);
        }
        in.box(d, 0f, f + 14f, deep - w - 0.1f, 3.6f, 1.3f, 0.08f, 0x14161A, DrawList.PLAIN);
        in.box(d, -1.8f, f + 14f, deep - w - 0.16f, 1.3f, 0.9f, 0.02f, 0x3A6A2A, DrawList.GLOW);
        in.box(d, 1.8f, f + 14f, deep - w - 0.16f, 1.3f, 0.9f, 0.02f, 0x8A3226, DrawList.GLOW);
        // the roof: trusses across, steel, and the lamps hung under them
        for (float v = 4f; v < deep - 1f; v += 4.6f) {
            in.box(d, 0f, top - 0.6f, v, half, 0.12f, 0.12f, 0x4A4E54, DrawList.PLAIN);
            in.box(d, 0f, top - 2.2f, v, half, 0.1f, 0.1f, 0x4A4E54, DrawList.PLAIN);
            for (float u = -half + 1f; u < half; u += 2.6f)
                in.box(d, u, top - 1.4f, v, 0.06f, 0.8f, 0.06f, 0x5A5E64, DrawList.PLAIN);
            for (int k = -2; k <= 2; k++) {
                float u = k * 3f;
                in.box(d, u, top - 2.6f, v, 0.35f, 0.08f, 0.35f, 0x2A2C30, DrawList.PLAIN);
                in.box(d, u, top - 2.7f, v, 0.28f, 0.02f, 0.28f, 0xF4F2E8, DrawList.GLOW);
            }
        }
        // along the walls under the roof, a band of light
        for (int e = -1; e <= 1; e += 2)
            in.box(d, e * (half - 0.03f), top - 4f, deep * 0.5f, 0.02f, 0.06f, deep * 0.5f - w - 0.3f, 0x9AD8FF, DrawList.GLOW);
    }

    /** A straight painted line on the ice, from (x0, z0) to (x1, z1) of the table, so wide (table). */
    private static void line(DrawList d, float x0, float z0, float x1, float z1, float wide, float y, int rgb) {
        float mxp = wx((x0 + x1) * 0.5f, (z0 + z1) * 0.5f), mzp = wz((x0 + x1) * 0.5f, (z0 + z1) * 0.5f);
        float len = (float) Math.hypot(x1 - x0, z1 - z0) * S * 0.5f;
        boolean across = Math.abs(x1 - x0) > Math.abs(z1 - z0);
        float wx0 = across ? rxa : fxa, wz0 = across ? rza : fza;
        boolean alongX = Math.abs(wx0) > 0.5f;
        d.box(mxp, y, mzp, alongX ? len : wide * S * 0.5f, 0.004f, alongX ? wide * S * 0.5f : len, null, rgb, DrawList.PLAIN);
    }

    private static final float[] T = new float[9];

    /** A thin painted line round part of a circle on the ice, from angle a0 to a1 (x = cos, z = sin, table). */
    private static void arc(DrawList d, float ox, float oz, float r, float wide, float a0, float a1, int segs, float y, int rgb) {
        float step = (a1 - a0) / segs, along = r * Math.abs(step) * 0.5f * S + 0.02f;
        for (int i = 0; i < segs; i++) {
            float a = a0 + (i + 0.5f) * step;
            float c = (float) Math.cos(a), s = (float) Math.sin(a);
            float px = ox + c * r, pz = oz + s * r;
            // the tangent, in the town
            float tx = -s, tz = c, wtx = rxa * tx + fxa * tz, wtz = rza * tx + fza * tz;
            T[0] = wtz; T[1] = 0f; T[2] = wtx;
            T[3] = 0f; T[4] = 1f; T[5] = 0f;
            T[6] = -wtx; T[7] = 0f; T[8] = wtz;
            d.box(wx(px, pz), y, wz(px, pz), wide * S * 0.5f, 0.004f, along, T, rgb, DrawList.PLAIN);
        }
    }

    /**
     * The boards: white, a yellow strip along their foot, a blue rail along their top, rounded in
     * the corners; open at each goal's mouth and at the gate in the near end. In her way.
     */
    private static void boards(DrawList d, Indoors in, float y) {
        float bh = BOARD_HIGH, by = y + bh * 0.5f, t = RW * S * 0.5f;
        int white = 0xF2F2EE, yellow = 0xE8C23A, blue = 0x2F5FB8;
        // the sides
        for (int e = -1; e <= 1; e += 2) {
            board(d, in, e * (B + RW * 0.5f), -(L - RC), e * (B + RW * 0.5f), L - RC, by, bh, t, white, yellow, blue);
        }
        // the ends, either side of the mouth; the near end's gate left open
        for (int s = -1; s <= 1; s += 2)
            for (int e = -1; e <= 1; e += 2) {
                float x0 = GOAL, x1 = B - RC, ez = s * (L + RW * 0.5f);
                if (s < 0 && e > 0) {
                    // the gate in it
                    board(d, in, x0, ez, GATE_X - GATE_HALF, ez, by, bh, t, white, yellow, blue);
                    board(d, in, GATE_X + GATE_HALF, ez, x1, ez, by, bh, t, white, yellow, blue);
                } else board(d, in, e * x0, ez, e * x1, ez, by, bh, t, white, yellow, blue);
            }
        // the corners, round
        for (int e = -1; e <= 1; e += 2)
            for (int s = -1; s <= 1; s += 2) {
                float ox = e * (B - RC), oz = s * (L - RC);
                int segs = 8;
                for (int i = 0; i < segs; i++) {
                    float a0 = (float) (i / (float) segs * Math.PI / 2), a1 = (float) ((i + 1) / (float) segs * Math.PI / 2);
                    float r = RC + RW * 0.5f;
                    float x0 = ox + e * (float) Math.cos(a0) * r, z0 = oz + s * (float) Math.sin(a0) * r;
                    float x1 = ox + e * (float) Math.cos(a1) * r, z1 = oz + s * (float) Math.sin(a1) * r;
                    board(d, in, x0, z0, x1, z1, by, bh, t, white, yellow, blue);
                }
            }
        // the glass over the far end, behind his goal
        float gz = L + RW;
        d.box(wx(0f, gz), y + bh + 1.2f, wz(0f, gz), Math.abs(rxa) > 0.5f ? (B + RW) * S : 0.04f, 1.2f, Math.abs(rxa) > 0.5f ? 0.04f : (B + RW) * S,
                null, 0x9EC4D8, DrawList.GLASS);
    }

    /** A length of board from (x0, z0) to (x1, z1) of the table, its middle line; in her way. */
    private static void board(DrawList d, Indoors in, float x0, float z0, float x1, float z1, float by, float bh, float t,
                              int white, int yellow, int blue) {
        float ax = wx(x0, z0), az = wz(x0, z0), bx = wx(x1, z1), bz = wz(x1, z1);
        float mxp = (ax + bx) * 0.5f, mzp = (az + bz) * 0.5f, dx = bx - ax, dz = bz - az, len = (float) Math.sqrt(dx * dx + dz * dz) * 0.5f + t * 0.6f;
        float c = dx / (2f * len - t * 1.2f + 1e-6f), s = dz / (2f * len - t * 1.2f + 1e-6f);
        T[0] = c; T[1] = 0f; T[2] = -s;
        T[3] = 0f; T[4] = 1f; T[5] = 0f;
        T[6] = s; T[7] = 0f; T[8] = c;
        d.box(mxp, by, mzp, len, bh * 0.5f, t, T, white, DrawList.PAINT);
        d.box(mxp, by - bh * 0.5f + 0.12f, mzp, len + 0.005f, 0.12f, t + 0.01f, T, yellow, DrawList.PAINT);
        d.box(mxp, by + bh * 0.5f + 0.04f, mzp, len + 0.01f, 0.05f, t + 0.06f, T, blue, DrawList.PAINT);
        in.solid(in.u(Math.min(ax, bx) - t, Math.min(az, bz) - t), in.v(Math.min(ax, bx) - t, Math.min(az, bz) - t),
                in.u(Math.max(ax, bx) + t, Math.max(az, bz) + t), in.v(Math.max(ax, bx) + t, Math.max(az, bz) + t), by + bh * 0.5f);
    }

    /** The two goals behind the mouths: a red frame, a white net, dark inside. */
    private static void goals(DrawList d, float y) {
        float gd = 0.06f, gh = 1.1f;
        for (int s = -1; s <= 1; s += 2) {
            float back = s * (L + RW + gd);
            d.box(wx(0f, back), y + 0.02f, wz(0f, back), Math.abs(rxa) > 0.5f ? GOAL * S : gd * S, 0.02f, Math.abs(rxa) > 0.5f ? gd * S : GOAL * S,
                    null, 0x15161A, DrawList.PLAIN);
            for (int e = -1; e <= 1; e += 2) {
                float px = e * (GOAL + 0.008f), pz = s * (L + RW * 0.5f);
                d.box(wx(px, pz), y + gh * 0.5f, wz(px, pz), 0.09f, gh * 0.5f, 0.09f, null, 0xD02A2A, DrawList.PAINT);
                float sx = e * (GOAL + 0.008f), sz = s * (L + RW + gd * 0.5f);
                d.box(wx(sx, sz), y + gh * 0.5f, wz(sx, sz), Math.abs(rxa) > 0.5f ? 0.03f : gd * S * 0.5f, gh * 0.5f,
                        Math.abs(rxa) > 0.5f ? gd * S * 0.5f : 0.03f, null, 0xEDEDED, DrawList.GRAIN);
            }
            d.box(wx(0f, s * (L + RW * 0.5f)), y + gh, wz(0f, s * (L + RW * 0.5f)), Math.abs(rxa) > 0.5f ? GOAL * S + 0.09f : 0.09f, 0.07f,
                    Math.abs(rxa) > 0.5f ? 0.09f : GOAL * S + 0.09f, null, 0xD02A2A, DrawList.PAINT);
            d.box(wx(0f, back + s * gd * 0.5f), y + gh * 0.5f, wz(0f, back + s * gd * 0.5f), Math.abs(rxa) > 0.5f ? GOAL * S : 0.03f, gh * 0.5f,
                    Math.abs(rxa) > 0.5f ? 0.03f : GOAL * S, null, 0xEDEDED, DrawList.GRAIN);
            d.box(wx(0f, s * (L + RW + gd * 0.5f)), y + gh, wz(0f, s * (L + RW + gd * 0.5f)), Math.abs(rxa) > 0.5f ? GOAL * S : gd * S * 0.5f, 0.02f,
                    Math.abs(rxa) > 0.5f ? gd * S * 0.5f : GOAL * S, null, 0xEDEDED, DrawList.GRAIN);
        }
    }

    /**
     * The stands along the two sides: rows of blue seats rising to the walls, the town's brums
     * sitting here and there in them, of every colour the town's brums are.
     */
    private static void stands(DrawList d, Indoors in) {
        float f = Indoors.FLOOR, half = in.half;
        float from = (B + RW) * S + 1.3f;
        float v0 = ICE_V - (L - 0.1f) * S, v1 = ICE_V + (L - 0.1f) * S;
        int rows = 6;
        float step = (half - from) / rows, rise = 0.55f;
        Random r = new Random(0x1CE5L);
        int[] skins = Cars.BRUM;
        for (int e = -1; e <= 1; e += 2) {
            for (int k = 0; k < rows; k++) {
                float u = e * (from + (k + 0.5f) * step), hy = (k + 1) * rise;
                in.box(d, u, f + hy * 0.5f, (v0 + v1) * 0.5f, step * 0.5f, hy * 0.5f, (v1 - v0) * 0.5f, k % 2 == 0 ? 0x5E636B : 0x565B63, DrawList.STONE);
                // the seats along the row's front
                for (float v = v0 + 0.5f; v < v1 - 0.3f; v += 0.95f)
                    in.box(d, u + e * (step * 0.5f - 0.32f), f + hy + 0.22f, v, 0.25f, 0.22f, 0.36f, 0x2F5FB8, DrawList.PAINT);
                // brums here and there in them, looking at the ice
                for (float v = v0 + 1.4f; v < v1 - 1f; v += 1.9f) {
                    if (r.nextInt(3) != 0) continue;
                    int skin = skins[r.nextInt(skins.length)];
                    if (skin == 0x2A2A2E) Frida.black = true;
                    else Frida.tint = skin;
                    float face = in.heading(-e, 0f);
                    Frida.draw(d, in.wx(u + e * (step * 0.5f - 0.38f), v), f + hy + 0.05f, in.wz(u + e * (step * 0.5f - 0.38f), v), face + (float) Math.PI,
                            Chase.SIZE * 0.82f, Frida.SIT, r.nextFloat() * 2f - 1f);
                    Frida.black = false;
                    Frida.tint = 0;
                }
            }
            // a rail between the walk round the ice and the first row
            in.box(d, e * (from - 0.1f), f + 0.55f, (v0 + v1) * 0.5f, 0.04f, 0.04f, (v1 - v0) * 0.5f, 0x8A8E94, DrawList.POLISHED);
            in.solid(e > 0 ? from - 0.2f : -half, v0, e > 0 ? half : -(from - 0.2f), v1, f + rows * rise);
        }
    }

    // ---- over the frame: the score ----

    /** The score at the top: hers on the left in her brick, his on the right in black; lit after a goal. */
    void score(Px f, int w) {
        String a = String.valueOf(mine), b = String.valueOf(theirs);
        int sc = 4, aw = PixelFont.width(a, sc), bw = PixelFont.width(b, sc);
        int cy = 56, gap = 34, plate = 40;
        boolean gold = overT >= 0f && mine >= WIN;
        int her = gold ? 0xFFFFC840 : 0xFFC9502F, his = 0xFF1E1C22;
        float flash = scored == 1 && lit > 0f ? lit : 0f, dim = scored == 2 && lit > 0f ? lit : 0f;
        int lx = w / 2 - gap - plate, rxp = w / 2 + gap;
        f.rect(lx + 2, cy + 3, lx + plate + 2, cy + plate + 3, 0x55000000);
        f.rect(rxp + 2, cy + 3, rxp + plate + 2, cy + plate + 3, 0x55000000);
        f.rect(lx, cy, lx + plate, cy + plate, flash > 0f ? 0xFFF0A070 : her);
        f.rect(rxp, cy, rxp + plate, cy + plate, dim > 0f ? 0xFF4A4650 : his);
        f.rect(rxp, cy, rxp + plate, cy + 3, 0xFFB5553A);
        PixelFont.draw(f, a, lx + (plate - aw) / 2, cy + (plate - 7 * sc) / 2, sc, 0xFFFFFFFF);
        PixelFont.draw(f, b, rxp + (plate - bw) / 2, cy + (plate - 7 * sc) / 2, sc, 0xFFF2F0EA);
        // between them, the seven to win as small marks: hers filled from the left
        for (int k = 0; k < WIN; k++) {
            int x = w / 2 - 3, y = cy + 2 + k * 5;
            f.rect(x, y, x + 6, y + 3, k < mine ? 0xFFC9502F : 0x66FFFFFF);
        }
    }

    // ---- the way off the ice: a key in the corner ----
    static final int KEY = 44, KEY_X = 10, KEY_Y_UP = 64;

    /** The key off the ice, bottom left: a dark plate, an arrow back. */
    static void key(Px f, int h) {
        int x0 = KEY_X, y0 = h - KEY_Y_UP, x1 = x0 + KEY, y1 = y0 + KEY;
        f.rect(x0 + 2, y0 + 3, x1 + 2, y1 + 3, 0x66000000);
        f.rect(x0, y0, x1, y1, 0xE02A2E36);
        f.rect(x0, y0, x1, y0 + 2, 0xE04A5060);
        int cyk = (y0 + y1) / 2;
        // the arrow: a shaft and a head pointing left
        f.rect(x0 + 12, cyk - 2, x1 - 10, cyk + 2, 0xFFF2F0EA);
        for (int k = 0; k < 10; k++) {
            f.rect(x0 + 10 + k, cyk - 1 - k, x0 + 14 + k, cyk + 1 - k, 0xFFF2F0EA);
            f.rect(x0 + 10 + k, cyk - 1 + k, x0 + 14 + k, cyk + 1 + k, 0xFFF2F0EA);
        }
    }

    /** The button to go past the game, in the job: high on the right, under the compass. */
    static final int SKIP_X_IN = 24, SKIP_Y = 116;

    static void skipKey(Px f, int w) {
        Panel.skipButton(f, w - SKIP_X_IN, SKIP_Y);
    }

    static boolean onSkip(float x, float y, int w) {
        return Math.abs(x - (w - SKIP_X_IN)) < Panel.SKIP_NEAR && Math.abs(y - SKIP_Y) < Panel.SKIP_NEAR;
    }

    /** Whether a frame point is on the key off the ice. */
    static boolean onKey(float x, float y, int h) {
        return x >= KEY_X - 6 && x <= KEY_X + KEY + 6 && y >= h - KEY_Y_UP - 6 && y <= h - KEY_Y_UP + KEY + 6;
    }
}
