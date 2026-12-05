package com.shumtugle.skydysh;

import java.util.Random;

/**
 * A chase: Freedie on fire runs off through the town and the player runs after her. She keeps
 * to the streets, on the right of the road, and runs from the runner: at every crossing she goes
 * on, or turns left or right, as it falls out, but never the way toward the runner; and if the
 * runner comes at her from ahead along her street, she turns round. Near, she bolts; far
 * behind her, she slows and lets the chase come up; left very far behind, she stops, folds her
 * arms and waits. Starting off from waiting, she starts away from the runner.
 *
 * Caught (the runner within reach of her), she is jolted, counted, and breaks loose: for a few
 * seconds she runs faster than anyone can and cannot be caught, and the chase goes on.
 *
 * The cars do not stop for her: she runs in their lane. Struck by one, she is thrown the way it
 * was going, falls on her back and lies a while; then she gets up and runs on. Caught lying
 * there, she is counted all the same, gets up and breaks loose.
 *
 * One of a hunt (see Mission) is caught for good: she goes out on the spot, falls apart, and
 * her blocks lie cooling to stone on the road a while and sink into it.
 *
 * A rival (see Folder) is after something on a roof, and goes up as the runner must: she looks
 * about a while, then runs the streets the shortest way to a way into the yard behind its row (an
 * arch, or a house's hall through to the yard, where she is out of sight a moment), across the
 * yard to the foot of the fire escape, up it, and along the roofs to the thing: up the ladder on
 * the wall where the next roof stands higher, down off the edge where it is lower. She does not
 * run from the runner; caught, she falls apart as one of a hunt does.
 *
 * Beaten to it (the runner has it), a rival gives the race up: where she stands she turns to the
 * runner and nods, once; then she goes back the way she came, over the roofs, down the fire
 * escape, across the yard and out into the street, and walks off along it until she is lost
 * among the town's. On a ladder, she only climbs down; in the air, she lands first.
 */
final class Chase {
    static final float SIZE = 1.3f;
    static final float LANE = 2f;              // right of the road's middle
    static final float RUN = 9.9f, BOLT = 11f, LAG = 7.5f, BREAK = 14.4f;
    static final float NEAR = 10f, FAR = 70f, WAIT = 160f, RESUME = 50f, REACH = 2.2f;
    static final float BREAK_TIME = 3f, JOLT = 0.8f;
    // struck: the fall begun past its first stagger and played faster; lying; getting up again
    static final float FALL_FROM = 0.5f, FALL_PACE = 1.5f, FALL_END = 1.25f, LIE = 1.6f, RISE_PACE = 1.3f;

    static final int FLEE = 0, JOLTED = 1, LOOSE = 2, WAITING = 3, DOWN = 4, RISING = 5, STONE = 6;
    static final int SEEK = 7, CLIMB = 8, ROOF = 9, HALL = 10, YARD = 11;
    // a rival beaten to it: nodding to the runner, back the way she came, walking off, gone
    static final int NOD = 12, BACKWAY = 13, AWAY = 14, GONE = 15;
    // how long the nod takes, turning to the runner first; how fast she walks back and off; how
    // far from the runner (along the ground) she is lost in the town, or after how long at the latest
    static final float NOD_TIME = 1.7f, STROLL = 1.9f, LOST_FAR = 40f, LOST_AFTER = 30f;
    // her way back: a point every so far; a step up she walks rather than climbs; how near the
    // wall she dropped off she climbs it
    static final float TRAIL_STEP = 0.4f, LEDGE = 0.6f, UNDER = 0.45f;
    // a rival through a hall: how long she is in it; how near a place in the yard is reached
    static final float HALL_TIME = 2.6f, YARD_NEAR = 0.5f;
    // a rival: how fast she climbs, and walks on the roof; how near the thing she is after is reached
    static final float CLIMBS = 1.6f, ROOF_WALK = 5f, GOT = 0.9f, OFF_WALL = 0.5f, DROP = 22f;
    static final float SIDE = City.CURB + 1.1f;            // where one of a hunt waits: on the pavement
    static final float COOL = 1.4f, LIES = 7f, SINKS = 2f;

    float x = LANE, z = 34f, y, heading, speed;
    int state = FLEE;
    float stateAt, clock;
    int caught, struck;
    // thrown by a car: sliding along the ground, off it a little
    private float vx, vz, lift, vy;
    private boolean caughtDown;
    // the crossing she runs to, and the way she is going (one of the four, as cell steps)
    private int ti = 0, tj = 1, di = 0, dj = 1;
    private final Random rnd;
    private float stride;
    // caught for good: she falls apart
    private final boolean forGood;
    private float[] bp, bv, bt, bh, axis, spin, turned;
    private int[] bc;
    private int bn;
    private float floor;
    // the plate off her brow: where, how fast, its turn when it came off and as it spins since
    private final float[] plate = new float[3], plateV = new float[3], plateTurn = new float[9], plateAxis = new float[3];
    private float plateSpin, plateRate;
    /** Which of the five slots over the frame her plate goes to, once it is off; -1 until then. */
    int slot = -1;
    private static final float[] turnNow = new float[9];

    /** The chase as it was first tried: she starts down the street ahead, already running. */
    Chase() {
        rnd = new Random(0xF1AEL);
        forGood = false;
    }

    /**
     * One of a hunt: waiting on the pavement half way along the block past crossing (ci, cj) the
     * way dir goes (0 +x, 1 -x, 2 +z, 3 -z), arms folded, until the runner comes near.
     */
    Chase(long seed, int ci, int cj, int dir) {
        rnd = new Random(seed);
        forGood = true;
        di = dir == 0 ? 1 : dir == 1 ? -1 : 0;
        dj = dir == 2 ? 1 : dir == 3 ? -1 : 0;
        float half = City.CELL * 0.5f;
        x = ci * City.CELL + di * half + dj * SIDE;
        z = cj * City.CELL + dj * half - di * SIDE;
        ti = ci + di;
        tj = cj + dj;
        heading = (float) Math.atan2(di, dj);
        state = WAITING;
    }

    // a rival: whether she is one, how long she looks about first, how fast she runs
    private boolean rival;
    private float startIn, pace;
    // the place on the pavement before the way into the yard, then the foot of what she climbs,
    // the way its wall faces, the roof's top, and what she is after
    private float footX, footZ, wallX, wallZ, roofTop, prizeX, prizeZ;
    // where the way into the yard comes out, whether through a hall; the fire escape's foot, the
    // way its wall faces, its top; whether she is past the way in yet
    private float inX, inZ, escX, escZ, escNX, escNZ, escTop;
    private boolean hall, inYard;
    // the stretch of street the foot is on: from crossing (gi, gj) one step along (gdi, gdj)
    private int gi, gj, gdi, gdj;
    /** A rival that has got to what she was after. */
    boolean got;
    // her way over the roofs: before each wall between two houses, where to stand (x, z), the
    // next roof's top, the way across (x, z); how many, and the one she is going to; falling
    private float[] way = new float[0];
    private int ways, wayAt;
    private float fallV;
    // the place on the pavement she turned in from, kept for the way back out
    private float outX, outZ;
    // the way she came, from the street on: for each point x, y, z, her heading, and how she got
    // to it from the one before (TRAIL_WALK, TRAIL_CLIMB, TRAIL_DROP); how many
    static final int TRAIL_WALK = 0, TRAIL_CLIMB = 1, TRAIL_DROP = 2;
    private float[] trail = new float[5 * 64];
    private int trailN;
    // beaten: to give up as soon as she can; going back, the point she makes for and how she gets
    // there, the way she faces on a ladder, how far through a climb she is; walking off, which way
    private boolean yields;
    private int trailAt, leg;
    private float climbHead, climbT, awayX, awayZ;

    /** A rival's way over the roofs, after the front she climbs: n points, as way keeps them. */
    void over(float[] w, int n) {
        way = w;
        ways = n;
        wayAt = 0;
    }

    /** A rival still looking about sets off within so many seconds. */
    void hurry(float in) {
        if (rival && state == WAITING) startIn = Math.min(startIn, in);
    }

    /** Whether she is on the roofs (or up a ladder). */
    boolean above() {
        return state == CLIMB || state == ROOF;
    }

    /** For the desktop stand: her way in and up, told. */
    String standWay() {
        return String.format("in at %.1f %.1f from %.1f %.1f%s, escape foot %.1f %.1f facing %.0f %.0f, top %.1f", inX, inZ, footX, footZ,
                hall ? " through a hall" : " under an arch", escX, escZ, escNX, escNZ, escTop);
    }

    /** Whether she is out of sight: in a hall on her way through, or back out, or lost in the town. */
    boolean hidden() {
        return state == HALL || state == GONE || state == AWAY && hall && clock - stateAt < HALL_TIME;
    }

    /** Beaten to it: she gives the race up, as soon as she can (see the class). */
    void concede() {
        if (rival && state != STONE && state < NOD) yields = true;
    }

    /** Gone at once, as if she had never been about (the job taken up again past the race). */
    void vanish() {
        set(GONE);
        speed = 0f;
    }

    /** Whether she has given the race up and is walking off, or is gone. */
    boolean conceded() {
        return state >= NOD;
    }

    /** One more point of the way she came: (x, y, z) at heading, got to so. */
    private void mark(float px, float py, float pz, float h, int how) {
        if (trailN * 5 + 5 > trail.length) trail = java.util.Arrays.copyOf(trail, trail.length * 2);
        int o = trailN++ * 5;
        trail[o] = px;
        trail[o + 1] = py;
        trail[o + 2] = pz;
        trail[o + 3] = h;
        trail[o + 4] = how;
    }

    /** The way she came, kept as she goes (she was in state was, at (px, py, pz), falling so fast). */
    private void track(int was, float px, float py, float pz, float wasFall) {
        int o = (trailN - 1) * 5;
        float lx = trailN > 0 ? trail[o] : 0f, ly = trailN > 0 ? trail[o + 1] : 0f, lz = trailN > 0 ? trail[o + 2] : 0f;
        float far = (x - lx) * (x - lx) + (z - lz) * (z - lz);
        switch (state) {
            case YARD:
                if (was != YARD || far > TRAIL_STEP * TRAIL_STEP) mark(x, y, z, heading, TRAIL_WALK);
                break;
            case CLIMB:
                if (was != CLIMB) mark(x, y, z, heading, TRAIL_WALK);
                else if (y - ly >= TRAIL_STEP) mark(x, y, z, heading, TRAIL_CLIMB);
                break;
            case ROOF:
                if (was == CLIMB) {
                    // over the top: the ladder's head, then onto the tiles
                    mark(footX, y, footZ, (float) Math.atan2(-wallX, -wallZ), TRAIL_CLIMB);
                    mark(x, y, z, heading, TRAIL_WALK);
                } else if (fallV < 0f) {
                    // off an edge: where she left it
                    if (wasFall == 0f) mark(px, py, pz, heading, TRAIL_WALK);
                } else if (wasFall < 0f) {
                    mark(x, y, z, heading, TRAIL_DROP);
                } else if (far > TRAIL_STEP * TRAIL_STEP) {
                    mark(x, y, z, heading, TRAIL_WALK);
                }
                break;
            default:
                break;
        }
    }

    /** Off back the way she came, if she came any way; else off along the street at once. */
    private void leave() {
        if (trailN == 0) {
            away(false);
            return;
        }
        trailAt = trailN - 1;
        climbT = 0f;
        set(BACKWAY);
    }

    /** Off along the street she is on, away from the runner; first out through the hall, if that was her way in. */
    private void away(boolean throughHall) {
        // back out of the yard: along the street the way in is on; else along the one she is on
        float ax = trailN > 0 ? gdi : di, az = trailN > 0 ? gdj : dj;
        if ((x - runnerX) * ax + (z - runnerZ) * az < 0f) {
            ax = -ax;
            az = -az;
        }
        awayX = ax;
        awayZ = az;
        if (!throughHall) hall = false;
        speed = 0f;
        set(AWAY);
    }

    /** Back the way she came, point by point: walking, down a ladder, up onto a roof she dropped off. */
    private void retrace(float dt, City city) {
        if (trailAt < 0) {
            away(hall);
            return;
        }
        int o = trailAt * 5;
        float tx = trail[o], ty = trail[o + 1], tz = trail[o + 2];
        float ex = tx - x, ez = tz - z, e = (float) Math.sqrt(ex * ex + ez * ez);
        if (leg == TRAIL_CLIMB || leg == TRAIL_DROP && ty - y > LEDGE && e < UNDER) {
            // on a ladder, or up a wall: facing it, down or up to the point, then on
            speed = 0f;
            heading = leg == TRAIL_CLIMB ? climbHead : (float) Math.atan2(ex, ez);
            climbT += dt;
            float dy = ty - y, step = CLIMBS * dt;
            if (Math.abs(dy) <= step) {
                x = tx;
                y = ty;
                z = tz;
                next();
            } else {
                y += Math.signum(dy) * step;
                if (leg == TRAIL_CLIMB) {
                    x = tx;
                    z = tz;
                }
            }
            return;
        }
        speed = STROLL;
        if (leg == TRAIL_DROP && ty - y > LEDGE) {
            // under the edge she dropped off: up to the foot of its wall first, on the roof below
            float go = Math.min(e - UNDER * 0.9f, speed * dt);
            if (go > 0f) {
                heading = (float) Math.atan2(ex, ez);
                x += ex / e * go;
                z += ez / e * go;
            }
            stride += dt * speed / 3.3f;
            return;
        }
        if (e < 1e-3f) {
            y = ty;
            next();
            return;
        }
        float go = Math.min(e, speed * dt);
        heading = (float) Math.atan2(ex, ez);
        x += ex / e * go;
        z += ez / e * go;
        y += (ty - y) * (go / e);
        stride += dt * speed / 3.3f;
        if (go >= e) next();
    }

    /** At a point of her way back: on to the one before it, as she came to this one from it. */
    private void next() {
        int o = trailAt * 5;
        leg = (int) trail[o + 4];
        climbHead = trail[o + 3];
        climbT = 0f;
        trailAt--;
    }

    /** Walking off along the street, out through the hall first if that was her way; lost far off. */
    private void off(float dt, City city) {
        float t = clock - stateAt;
        if (hall && t < HALL_TIME) {
            speed = 0f;
            return;
        }
        if (hall) {
            // out of the hall's front door onto the pavement
            hall = false;
            x = outX;
            z = outZ;
            y = city.ground(x, z);
            heading = (float) Math.atan2(awayX, awayZ);
        }
        float fx = x - runnerX, fz = z - runnerZ;
        if (fx * fx + fz * fz > LOST_FAR * LOST_FAR || t > LOST_AFTER) {
            set(GONE);
            speed = 0f;
            return;
        }
        speed += (STROLL - speed) * Math.min(1f, dt * 3f);
        float aim = (float) Math.atan2(awayX, awayZ), d = aim - heading;
        while (d > Math.PI) d -= 2f * (float) Math.PI;
        while (d < -Math.PI) d += 2f * (float) Math.PI;
        heading += Math.max(-4f * dt, Math.min(4f * dt, d));
        float go = speed * dt, ux = (float) Math.sin(heading), uz = (float) Math.cos(heading);
        float[] p = {x + ux * go, z + uz * go};
        city.push(p, 0.45f, 1.2f);
        for (int side = 1; side >= -1 && go > 1e-4f && (p[0] - x) * ux + (p[1] - z) * uz < go * 0.3f; side -= 2) {
            p[0] = x - uz * side * go;
            p[1] = z + ux * side * go;
            city.push(p, 0.45f, 1.2f);
        }
        x = p[0];
        z = p[1];
        y += (city.ground(x, z) - y) * Math.min(1f, dt * 18f);
        stride += dt * speed / 3.3f;
    }

    /** Beaten, and the way she gives up, a frame of it: true if that is all she does now. */
    private boolean conceding(float dt, Runner r, City city) {
        if (yields) {
            if (state == CLIMB) {
                // on a ladder: only down it, back the way she came
                yields = false;
                leg = TRAIL_CLIMB;
                climbHead = heading;
                leave();
            } else if (state == WAITING || state == SEEK || state == YARD || state == ROOF && fallV == 0f) {
                yields = false;
                speed = 0f;
                set(NOD);
            }
        }
        switch (state) {
            case NOD: {
                speed = 0f;
                float aim = (float) Math.atan2(r.x - x, r.z - z), d = aim - heading;
                while (d > Math.PI) d -= 2f * (float) Math.PI;
                while (d < -Math.PI) d += 2f * (float) Math.PI;
                heading += Math.max(-5f * dt, Math.min(5f * dt, d));
                if (clock - stateAt > NOD_TIME) {
                    leg = TRAIL_WALK;
                    leave();
                }
                return true;
            }
            case BACKWAY:
                retrace(dt, city);
                return true;
            case AWAY:
                off(dt, city);
                return true;
            case GONE:
                return true;
            default:
                return false;
        }
    }

    /**
     * Made a rival, after (px, pz) on the roof: into the yard by the way at way[o..o+6] (as
     * City.yardWays keeps it: the pavement before it, where it comes out, through a hall or not,
     * the way its front faces), then up the fire escape whose foot is (ex, ez), its wall facing
     * (enx, enz), to the roof at top; she sets off so many seconds from now, running so fast.
     */
    void rival(float[] way, int o, float ex, float ez, float enx, float enz, float top, float px, float pz, float delay, float runs) {
        rival = true;
        startIn = delay;
        pace = runs;
        float fx = way[o], fz = way[o + 1], nx = way[o + 5], nz = way[o + 6];
        footX = outX = fx;
        footZ = outZ = fz;
        inX = way[o + 2];
        inZ = way[o + 3];
        hall = way[o + 4] > 0.5f;
        escX = ex;
        escZ = ez;
        escNX = enx;
        escNZ = enz;
        escTop = top;
        wallX = enx;
        wallZ = enz;
        roofTop = top;
        prizeX = px;
        prizeZ = pz;
        // the street before the front runs along x when the front faces along z, and the other way
        if (Math.abs(nz) > 0.5f) {
            gj = Math.round(fz / City.CELL);
            gi = (int) Math.floor(fx / City.CELL);
            gdi = 1;
            gdj = 0;
        } else {
            gi = Math.round(fx / City.CELL);
            gj = (int) Math.floor(fz / City.CELL);
            gdi = 0;
            gdj = 1;
        }
    }

    /** For the desktop stand: a rival already at the foot of the fire escape, so far up it. */
    void standClimb(float up) {
        x = footX = escX;
        z = footZ = escZ;
        wallX = escNX;
        wallZ = escNZ;
        roofTop = escTop;
        y = City.WALK_TOP + up;
        startIn = 0f;
        set(CLIMB);
    }

    /** Whether she is on the stretch of street the front she is to climb is on. */
    private boolean onGoal() {
        int pi = ti - di, pj = tj - dj;
        return Math.min(pi, ti) == gi && Math.min(pj, tj) == gj && Math.abs(di) == gdi && Math.abs(dj) == gdj
                && (gdi == 0 ? pi == ti : pj == tj);
    }

    /** At a crossing, a rival: the way that brings her nearest the stretch she is after. */
    private void steer() {
        int ai = gi, aj = gj, bi = gi + gdi, bj = gj + gdj;
        int ni = di, nj = dj, best = Integer.MAX_VALUE;
        if (ti == ai && tj == aj) {
            ni = gdi;
            nj = gdj;
        } else if (ti == bi && tj == bj) {
            ni = -gdi;
            nj = -gdj;
        } else {
            int[][] ways = {{di, dj}, {-dj, di}, {dj, -di}, {-di, -dj}};
            for (int[] w : ways) {
                if (!City.road(ti, tj, w[0], w[1])) continue;
                int ci = ti + w[0], cj = tj + w[1];
                int far = Math.min(Math.abs(ci - ai) + Math.abs(cj - aj), Math.abs(ci - bi) + Math.abs(cj - bj));
                // turning back only if nothing else will do
                if (w[0] == -di && w[1] == -dj) far += 2;
                if (far < best) {
                    best = far;
                    ni = w[0];
                    nj = w[1];
                }
            }
        }
        di = ni;
        dj = nj;
        ti += di;
        tj += dj;
    }

    /**
     * A rival on her way in: in a hall, out of sight a moment, out at its back door into the yard;
     * across the yard (under the arch first, if that is the way) to the fire escape's foot.
     */
    private void yard(float dt, City city) {
        if (state == HALL) {
            speed = 0f;
            if (clock - stateAt > HALL_TIME) {
                x = inX;
                z = inZ;
                y = city.ground(x, z);
                inYard = true;
                heading = (float) Math.atan2(escX - x, escZ - z);
                set(YARD);
            }
            return;
        }
        float tx = inYard ? escX : inX, tz = inYard ? escZ : inZ;
        float ex = tx - x, ez = tz - z, e = (float) Math.sqrt(ex * ex + ez * ez);
        if (e < YARD_NEAR) {
            if (!inYard) {
                inYard = true;
                return;
            }
            // at the foot of the fire escape: up it
            x = footX = escX;
            z = footZ = escZ;
            wallX = escNX;
            wallZ = escNZ;
            roofTop = escTop;
            speed = 0f;
            set(CLIMB);
            return;
        }
        speed += (pace - speed) * Math.min(1f, dt * 3f);
        float aim = (float) Math.atan2(ex, ez), d = aim - heading;
        while (d > Math.PI) d -= 2f * (float) Math.PI;
        while (d < -Math.PI) d += 2f * (float) Math.PI;
        heading += Math.max(-8f * dt, Math.min(8f * dt, d));
        float go = Math.min(e, speed * dt), ux = (float) Math.sin(heading), uz = (float) Math.cos(heading);
        float[] p = {x + ux * go, z + uz * go};
        city.push(p, 0.45f, 1.2f);
        // straight into a tree or a table: round it, along its side
        for (int side = 1; side >= -1 && go > 1e-4f && (p[0] - x) * ux + (p[1] - z) * uz < go * 0.3f; side -= 2) {
            p[0] = x - uz * side * go;
            p[1] = z + ux * side * go;
            city.push(p, 0.45f, 1.2f);
        }
        x = p[0];
        z = p[1];
        y += (city.ground(x, z) - y) * Math.min(1f, dt * 18f);
        stride += dt * Math.max(0.3f, speed) / (speed > 6f ? 7f : 3.3f);
    }

    /** A rival up a ladder and on the roof: climbing, then walking to what she is after. */
    private void above(float dt, City city) {
        if (state == CLIMB) {
            heading = (float) Math.atan2(-wallX, -wallZ);
            x = footX;
            z = footZ;
            y += CLIMBS * dt;
            if (y >= roofTop) {
                // over the cornice and onto the tiles
                y = roofTop;
                x -= wallX * (OFF_WALL + 0.9f);
                z -= wallZ * (OFF_WALL + 0.9f);
                fallV = 0f;
                set(ROOF);
            }
            return;
        }
        if (got) {
            speed = 0f;
            return;
        }
        boolean edge = wayAt < ways;
        float tx = edge ? way[wayAt * 5] : prizeX, tz = edge ? way[wayAt * 5 + 1] : prizeZ;
        float ex = tx - x, ez = tz - z, e = (float) Math.sqrt(ex * ex + ez * ez);
        if (edge && e < 0.3f && fallV == 0f) {
            // at a wall between two houses: up it, if the next roof stands higher; else on, and off the edge
            float next = way[wayAt * 5 + 2], ax = way[wayAt * 5 + 3], az = way[wayAt * 5 + 4];
            wayAt++;
            if (next > y + City.STEP) {
                footX = x;
                footZ = z;
                wallX = -ax;
                wallZ = -az;
                roofTop = next;
                speed = 0f;
                set(CLIMB);
                return;
            }
            roofTop = next;
            edge = wayAt < ways;
            tx = edge ? way[wayAt * 5] : prizeX;
            tz = edge ? way[wayAt * 5 + 1] : prizeZ;
            ex = tx - x;
            ez = tz - z;
            e = (float) Math.sqrt(ex * ex + ez * ez);
        }
        if (!edge && e < GOT) {
            got = true;
            speed = 0f;
            return;
        }
        heading = (float) Math.atan2(ex, ez);
        speed = ROOF_WALK;
        float go = Math.min(e, speed * dt), ux = ex / e, uz = ez / e;
        float[] p = {x + ux * go, z + uz * go};
        city.push(p, 0.4f, y);
        // straight into a chimney: round it, along its side
        for (int side = 1; side >= -1 && go > 1e-4f && (p[0] - x) * ux + (p[1] - z) * uz < go * 0.3f; side -= 2) {
            p[0] = x - uz * side * go;
            p[1] = z + ux * side * go;
            city.push(p, 0.4f, y);
        }
        x = p[0];
        z = p[1];
        float g = city.ground(x, z, y, City.STEP);
        if (g < y - 0.05f) {
            // off the edge, down onto the roof below
            fallV -= DROP * dt;
            y = Math.max(g, y + fallV * dt);
            if (y <= g) fallV = 0f;
        } else {
            y = g;
            fallV = 0f;
        }
        stride += dt * speed / 3.3f;
    }

    /** Out of it: caught for good and fallen apart, or beaten and giving up (not to be struck at). */
    boolean done() {
        return state == STONE || state >= NOD;
    }

    /** For the desktop stand: as the chase first was, running down the street ahead of the start. */
    void standAhead() {
        x = LANE;
        z = 34f;
        ti = 0;
        tj = 1;
        di = 0;
        dj = 1;
        heading = 0f;
        speed = RUN;
        state = FLEE;
    }

    /** The distance to the runner, as last worked out. */
    float apart;

    void update(float dt, Runner r, City city, Cars cars) {
        clock += dt;
        runnerX = r.x;
        runnerZ = r.z;
        float dx = r.x - x, dz = r.z - z, dy = rival ? r.y - y : 0f;
        apart = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (state == STONE) {
            rubble(dt);
            return;
        }
        if (rival && conceding(dt, r, city)) return;
        float want;
        switch (state) {
            case JOLTED:
                want = 0f;
                if (clock - stateAt > JOLT) set(LOOSE);
                break;
            case LOOSE:
                want = BREAK;
                if (clock - stateAt > BREAK_TIME) set(FLEE);
                break;
            case WAITING:
                want = 0f;
                if (rival) {
                    // looking about, until it is time, or the runner comes by
                    if ((startIn -= dt) <= 0f || apart < NEAR) set(SEEK);
                } else if (apart < RESUME) {
                    set(FLEE);
                    // off away from the runner, not at her
                    if (ahead(r) > 0f) back();
                }
                break;
            case SEEK:
                want = pace;
                break;
            case CLIMB:
            case ROOF:
            case HALL:
            case YARD: {
                int was = state;
                float px = x, py = y, pz = z, pf = fallV;
                if (state == CLIMB || state == ROOF) above(dt, city);
                else yard(dt, city);
                track(was, px, py, pz, pf);
                return;
            }
            case DOWN:
                want = 0f;
                if (!forGood && apart < REACH && !caughtDown) {
                    caught++;
                    caughtDown = true;
                }
                if (caughtDown || clock - stateAt > (FALL_END - FALL_FROM) / FALL_PACE + LIE) set(RISING);
                break;
            case RISING:
                want = 0f;
                if (clock - stateAt > FALL_END / RISE_PACE) {
                    set(rival ? SEEK : caughtDown ? LOOSE : FLEE);
                    onWay();
                }
                break;
            default:
                if (!forGood && apart < REACH) {
                    caught++;
                    set(JOLTED);
                    want = 0f;
                } else if (apart > WAIT) {
                    set(WAITING);
                    want = 0f;
                } else {
                    // near, she bolts; far ahead, she lets the chase come up
                    float k = Math.max(0f, Math.min(1f, (apart - NEAR) / (FAR - NEAR)));
                    want = apart < NEAR ? BOLT : RUN + (LAG - RUN) * k;
                    // the runner ahead of her on her street, coming at her: round she turns
                    if (!rival && clock - turnedAt > TURN_WAIT && apart < HEAD_ON && ahead(r) > 0.7f * apart) back();
                }
        }
        if (state != DOWN && state != RISING && state != JOLTED) {
            int c = cars.striking(x, z, 0.55f);
            if (c >= 0) strike(cars, c);
        }
        if (state == DOWN || state == RISING) {
            lying(dt, city, cars);
            return;
        }
        speed += (want - speed) * Math.min(1f, dt * 3f);
        // toward the next crossing, kept on her side of the road
        float rx = (float) dj, rz = (float) -di;
        float tx = ti * City.CELL + rx * LANE, tz = tj * City.CELL + rz * LANE;
        float ex = tx - x, ez = tz - z;
        if (rival && onGoal()) {
            // on the stretch the way into the yard is on: across to it, and in
            float fx = footX - x, fz = footZ - z;
            float along = fx * di + fz * dj;
            if (along < 12f) {
                tx = footX;
                tz = footZ;
                ex = fx;
                ez = fz;
                if (fx * fx + fz * fz < 0.6f * 0.6f) {
                    inYard = false;
                    set(hall ? HALL : YARD);
                    return;
                }
            }
        }
        if (ex * ex + ez * ez < 2.5f * 2.5f) {
            if (rival) steer();
            else turn();
            rx = dj;
            rz = -di;
            tx = ti * City.CELL + rx * LANE;
            tz = tj * City.CELL + rz * LANE;
            ex = tx - x;
            ez = tz - z;
        }
        float aim = (float) Math.atan2(ex, ez);
        float d = aim - heading;
        while (d > Math.PI) d -= 2f * (float) Math.PI;
        while (d < -Math.PI) d += 2f * (float) Math.PI;
        float most = 5f * dt;
        heading += Math.max(-most, Math.min(most, d));
        x += (float) Math.sin(heading) * speed * dt;
        z += (float) Math.cos(heading) * speed * dt;
        float[] p = {x, z};
        // a rival hops what is lower than a car on her way
        city.push(p, 0.55f, rival ? 1.2f : 0f);
        if (!rival) cars.push(p, 0.55f);
        x = p[0];
        z = p[1];
        y += (city.ground(x, z) - y) * Math.min(1f, dt * 18f);
        stride += dt * Math.max(0.3f, speed) / (speed > 6f ? 7f : 3.3f);
    }

    /**
     * Struck by car c: thrown off her feet the way it goes and off to the side she was on (the
     * curb side, if she was dead ahead), turned so that she falls on her back.
     */
    private void strike(Cars cars, int c) {
        float h = cars.heading[c], v = cars.speed[c];
        float fx = (float) Math.sin(h), fz = (float) Math.cos(h), rx = fz, rz = -fx;
        float off = (x - cars.x[c]) * rx + (z - cars.z[c]) * rz;
        float side = off < -0.3f ? -1f : 1f;
        float tx = fx * 0.8f + rx * side * 0.6f, tz = fz * 0.8f + rz * side * 0.6f;
        heading = (float) Math.atan2(tx, tz) + (float) Math.PI;
        float flung = v * 0.8f + 1.5f;
        vx = tx * flung;
        vz = tz * flung;
        vy = 2.5f + v * 0.18f;
        speed = 0f;
        caughtDown = false;
        struck++;
        cars.struck(c);
        set(DOWN);
    }

    /** Thrown and down: she slides to a stop on the ground, kept out of the houses and the cars. */
    private void lying(float dt, City city, Cars cars) {
        float drag = Math.max(0f, 1f - dt * (lift > 0f ? 0.6f : 5f));
        vx *= drag;
        vz *= drag;
        x += vx * dt;
        z += vz * dt;
        vy -= 22f * dt;
        lift = Math.max(0f, lift + vy * dt);
        if (lift == 0f) vy = 0f;
        float[] p = {x, z};
        city.push(p, 0.55f);
        cars.push(p, 0.55f);
        x = p[0];
        z = p[1];
        y += (city.ground(x, z) - y) * Math.min(1f, dt * 18f);
    }

    /** Up again: if she was thrown past the crossing she was running to, she runs on from it. */
    private void onWay() {
        float tx = ti * City.CELL, tz = tj * City.CELL;
        if ((tx - x) * di + (tz - z) * dj < 0f) turn();
    }

    /** Whether she is on the ground or getting up, or stands still: the cars stop for her then. */
    boolean down() {
        return state == DOWN || state == RISING || state == JOLTED || (state != STONE && speed < 1.5f);
    }

    /**
     * Caught for good: she goes out where she is, every block flying off her a little, the
     * runner's push in it, and turning as it goes.
     */
    /**
     * Struck on the head (by the runner's hammer) coming from the way (bx, bz): the plate is
     * knocked off her brow and she is caught for good. False if she already was.
     */
    boolean take(Runner r, City city, float bx, float bz) {
        if (state == STONE) return false;
        caught++;
        crumble(r, city, bx, bz);
        return true;
    }

    /** Where one of her bones is now, into out (x, y, z). */
    void bone(String name, float[] out) {
        Frida.place(name, x, y + lift, z, heading + (float) Math.PI, SIZE, motion(), motionTime(), out);
    }

    /** Where her head is now, into out (x, y, z). */
    void head(float[] out) {
        Frida.place("Head", x, y + lift, z, heading + (float) Math.PI, SIZE, motion(), motionTime(), out);
        out[1] += 0.1f * SIZE;
    }

    private void crumble(Runner r, City city, float bx, float bz) {
        int most = Frida.blocks();
        if (bp == null || bp.length < most * 3) {
            bp = new float[most * 3];
            bv = new float[most * 3];
            bh = new float[most * 3];
            bt = new float[most * 9];
            turned = new float[most * 9];
            axis = new float[most * 3];
            spin = new float[most * 2];
            bc = new int[most];
        }
        bn = Frida.capture(x, y + lift, z, heading + (float) Math.PI, SIZE, motion(), motionTime(), bp, bt, bh, bc);
        float px = bx, pz = bz, pl = Math.max(0.1f, (float) Math.sqrt(px * px + pz * pz));
        px /= pl;
        pz /= pl;
        for (int i = 0; i < bn; i++) {
            float ox = bp[i * 3] - x, oz = bp[i * 3 + 2] - z, ol = Math.max(0.1f, (float) Math.sqrt(ox * ox + oz * oz));
            float out = 0.8f + rnd.nextFloat() * 1.6f;
            bv[i * 3] = ox / ol * out + px * 1.6f + (rnd.nextFloat() - 0.5f);
            bv[i * 3 + 1] = 0.8f + rnd.nextFloat() * 2.6f;
            bv[i * 3 + 2] = oz / ol * out + pz * 1.6f + (rnd.nextFloat() - 0.5f);
            float ax = rnd.nextFloat() - 0.5f, ay = rnd.nextFloat() - 0.5f, az = rnd.nextFloat() - 0.5f;
            float al = Math.max(1e-3f, (float) Math.sqrt(ax * ax + ay * ay + az * az));
            axis[i * 3] = ax / al;
            axis[i * 3 + 1] = ay / al;
            axis[i * 3 + 2] = az / al;
            spin[i * 2] = 0f;
            spin[i * 2 + 1] = 2f + rnd.nextFloat() * 6f;
        }
        // the plate flies high off her brow, the way the blow went, spinning
        System.arraycopy(Frida.shemAt, 0, plate, 0, 3);
        System.arraycopy(Frida.shemTurn, 0, plateTurn, 0, 9);
        plateV[0] = px * 2.2f + (rnd.nextFloat() - 0.5f);
        plateV[1] = 7.5f;
        plateV[2] = pz * 2.2f + (rnd.nextFloat() - 0.5f);
        plateAxis[0] = pz;
        plateAxis[1] = 0.3f;
        plateAxis[2] = -px;
        float al = (float) Math.sqrt(pz * pz + 0.09f + px * px);
        for (int k = 0; k < 3; k++) plateAxis[k] /= al;
        plateSpin = 0f;
        plateRate = 14f;
        floor = city.ground(x, z, y + lift + 0.1f, 0.6f);
        speed = 0f;
        set(STONE);
    }

    /** Her blocks falling, bouncing a little and coming to rest on the ground; the plate too. */
    private void rubble(float dt) {
        plateV[1] -= 14f * dt;
        for (int k = 0; k < 3; k++) plate[k] += plateV[k] * dt;
        plateSpin += plateRate * dt;
        if (plate[1] < floor + 0.03f) {
            plate[1] = floor + 0.03f;
            if (plateV[1] < 0f) plateV[1] *= -0.3f;
            plateV[0] *= 0.5f;
            plateV[2] *= 0.5f;
            plateRate *= 0.4f;
        }
        for (int i = 0; i < bn; i++) {
            float h = Math.min(bh[i * 3], Math.min(bh[i * 3 + 1], bh[i * 3 + 2]));
            bv[i * 3 + 1] -= 20f * dt;
            for (int k = 0; k < 3; k++) bp[i * 3 + k] += bv[i * 3 + k] * dt;
            spin[i * 2] += spin[i * 2 + 1] * dt;
            if (bp[i * 3 + 1] - h < floor) {
                bp[i * 3 + 1] = floor + h;
                if (bv[i * 3 + 1] < 0f) bv[i * 3 + 1] *= -0.25f;
                bv[i * 3] *= 0.55f;
                bv[i * 3 + 2] *= 0.55f;
                spin[i * 2 + 1] *= 0.45f;
            }
        }
    }

    /** How long since she was caught for good, seconds; negative while she is loose. */
    float sinceTaken() {
        return state == STONE ? clock - stateAt : -1f;
    }

    /** Where the plate knocked off her brow is now, into out (x, y, z). */
    void plateAt(float[] out) {
        System.arraycopy(plate, 0, out, 0, 3);
    }

    /** How far the plate has spun since it came off, radians. */
    float plateSpin() {
        return plateSpin;
    }

    /** Whether she still burns: loose, or caught a moment ago and not yet gone out. */
    boolean burning() {
        if (rival) return false;
        return state != STONE || clock - stateAt < COOL;
    }

    /** Whether her stones are still to be seen. */
    private boolean lying() {
        return clock - stateAt < LIES + SINKS;
    }

    private void set(int s) {
        state = s;
        stateAt = clock;
    }

    // the runner coming at her head on: within so far; she turns round no oftener than so often, seconds
    static final float HEAD_ON = 40f, TURN_WAIT = 2.5f;
    /** How much nearer the runner the next crossing may be than this one, and the way still taken (meters). */
    static final float SLACK = 6f;
    private float turnedAt = -9f, runnerX, runnerZ;

    /** How far ahead of her, along her way, the runner is (less than 0: behind). */
    private float ahead(Runner r) {
        runnerX = r.x;
        runnerZ = r.z;
        return (r.x - x) * di + (r.z - z) * dj;
    }

    /** Round about: back the way she came, to the crossing behind her. */
    private void back() {
        di = -di;
        dj = -dj;
        ti += di;
        tj += dj;
        turnedAt = clock;
    }

    /**
     * At a crossing: on, left or right, as it falls out, but never a way that brings her nearer
     * the runner than the crossing she stands at; if every way does, the one that leaves the
     * runner farthest. Never out to sea, never back while there is another way. Then on to the
     * next crossing that way.
     */
    private void turn() {
        int[][] ways = {{di, dj}, {-dj, di}, {dj, -di}};
        float hx = ti * City.CELL - runnerX, hz = tj * City.CELL - runnerZ;
        float here = (float) Math.sqrt(hx * hx + hz * hz);
        int[] ok = new int[3];
        int n = 0, far = -1;
        float best = -1f;
        for (int k = 0; k < 3; k++) {
            int[] w = ways[k];
            if (!City.road(ti, tj, w[0], w[1])) continue;
            float cx = (ti + w[0]) * City.CELL - runnerX, cz = (tj + w[1]) * City.CELL - runnerZ;
            float there = (float) Math.sqrt(cx * cx + cz * cz);
            if (there > here - SLACK) ok[n++] = k;
            if (there > best) {
                best = there;
                far = k;
            }
        }
        int ni = -di, nj = -dj;
        if (n > 0 || far >= 0) {
            int[] w = ways[n > 0 ? ok[rnd.nextInt(n)] : far];
            ni = w[0];
            nj = w[1];
        }
        di = ni;
        dj = nj;
        ti += di;
        tj += dj;
    }

    private String motion() {
        if (state == NOD) return Frida.NOD;
        if (state == BACKWAY && speed == 0f) return "climb";
        if (state == CLIMB) return "climb";
        if (state == ROOF) return got ? "crouch" : fallV < -1f ? "leap_air" : "jog";
        if (state == DOWN || state == RISING) return "fall";
        if (state == JOLTED) return "knockback";
        if (state == WAITING) return speed < 0.4f ? "arms_folded" : "walk";
        if (speed > 6f) return "sprint";
        if (speed > 2.4f) return "jog";
        if (speed > 0.4f) return "walk";
        return "idle";
    }

    private float motionTime() {
        if (state == NOD) return clock - stateAt;
        // the climb is one reach up, over and over; climbing down, played back
        if (state == CLIMB) return ((clock - stateAt) * 1.15f) % 0.62f;
        if (state == BACKWAY && speed == 0f) return 0.62f - (climbT * 1.15f) % 0.62f;
        if (state == ROOF) return got ? Math.min(0.9f, clock - stateAt) : fallV < -1f ? 0.3f : stride * 0.9333f;
        if (state == DOWN) return FALL_FROM + (clock - stateAt) * FALL_PACE;
        // getting up: the fall played back
        if (state == RISING) return Math.max(0f, FALL_END - (clock - stateAt) * RISE_PACE);
        if (state == JOLTED) return clock - stateAt;
        if (state == WAITING || speed <= 0.4f) return clock - stateAt;
        return stride * (speed > 6f ? 0.6667f : speed > 2.4f ? 0.9333f : 1.3333f);
    }

    private final float[] at = new float[3];

    /**
     * She burns: her light on the street and the houses round her, and, where the eye can see
     * her, a glow printed round her over the frame.
     */
    void draw(DrawList d) {
        draw(d, true);
    }

    /** The same; lit, her light and glow on all round her (only one of a hunt is, the nearest). */
    void draw(DrawList d, boolean lit) {
        if (state == STONE) {
            if (lying()) stones(d, lit);
            return;
        }
        if (rival) {
            if (hidden()) return;
            // a rival is no runaway: her plate is a true one, cool; she does not burn
            Frida.violet = true;
            Frida.draw(d, x, y + lift, z, heading + (float) Math.PI, SIZE, motion(), motionTime(), false);
            Frida.violet = false;
            return;
        }
        Frida.draw(d, x, y + lift, z, heading + (float) Math.PI, SIZE, motion(), motionTime(), true);
        if (!lit) return;
        float flick = 0.92f + 0.08f * (float) Math.sin(clock * 11f) * (float) Math.sin(clock * 4.3f + 1f);
        d.fire[0] = x;
        d.fire[1] = y + 1.6f;
        d.fire[2] = z;
        d.fire[3] = 1.3f * flick;
        if (d.project(x, y + 1.45f, z, at)) {
            d.halo[0] = at[0];
            d.halo[1] = at[1];
            d.halo[2] = d.focal * 1.0f / Math.max(1f, at[2]);
            d.halo[4] = at[2];
            // fainter far off, as the haze takes her
            d.halo[3] = flick * Math.max(0f, Math.min(1f, 1.2f - at[2] / 120f));
        }
    }

    /**
     * Her blocks where they fell: still burning for a moment, going out to a dark crust, then
     * cold stone; at the last sinking into the ground.
     */
    private void stones(DrawList d, boolean lit) {
        float k = clock - stateAt, cool = rival ? 0f : Math.max(0f, 1f - k / COOL);
        float sink = Math.max(0f, k - LIES) / SINKS;
        for (int i = 0; i < bn; i++) {
            // the block's turn as it fell: about its own axis, so far
            spun(axis, i * 3, spin[i * 2], bt, i * 9, turnNow);
            float hy = bh[i * 3 + 1];
            float py = bp[i * 3 + 1] - sink * (hy * 2f + 0.3f);
            int own = bc[i];
            if (cool > 0f) {
                float hot = Frida.hot(own) * cool - (1f - cool) * 0.35f;
                d.box(bp[i * 3], py, bp[i * 3 + 2], bh[i * 3], hy, bh[i * 3 + 2], turnNow, own,
                        DrawList.material(DrawList.FIRE, Math.round(Math.max(0f, Math.min(0.99f, hot)) * 250f)));
            } else {
                d.box(bp[i * 3], py, bp[i * 3 + 2], bh[i * 3], hy, bh[i * 3 + 2], turnNow, rival ? Frida.rival(own) : Frida.cold(own), DrawList.STONE);
            }
        }
        // the plate, still alight, the sign cut in it, as long as her stones lie
        spun(plateAxis, plateSpin, plateTurn, turnNow);
        float py = plate[1] - sink * 0.2f;
        float sz = SIZE;
        d.box(plate[0], py, plate[2], 0.075f * sz, 0.045f * sz, 0.008f * sz, turnNow, Frida.SHEM, rival ? DrawList.PLAIN : DrawList.GLOW);
        float nx = turnNow[2], ny = turnNow[5], nz = turnNow[8];
        for (int side = -1; side <= 1; side += 2)
            d.box(plate[0] + nx * side * 0.01f * sz, py + ny * side * 0.01f * sz, plate[2] + nz * side * 0.01f * sz,
                    0.015f * sz, 0.03f * sz, 0.003f * sz, turnNow, Frida.SIGN, DrawList.PLAIN);
        if (lit && cool > 0f) {
            d.fire[0] = x;
            d.fire[1] = y + 0.8f;
            d.fire[2] = z;
            d.fire[3] = 1.3f * cool;
        }
    }

    private static void spun(float[] axis, float angle, float[] turn, float[] out) {
        spun(axis, 0, angle, turn, 0, out);
    }

    /** A turn (rows, at to) turned further about a unit axis (at ao) by an angle, into out. */
    static void spun(float[] axis, int ao, float angle, float[] turn, int to, float[] out) {
        float c = (float) Math.cos(angle), s = (float) Math.sin(angle), t = 1f - c;
        float ux = axis[ao], uy = axis[ao + 1], uz = axis[ao + 2];
        float r00 = t * ux * ux + c, r01 = t * ux * uy - s * uz, r02 = t * ux * uz + s * uy;
        float r10 = t * ux * uy + s * uz, r11 = t * uy * uy + c, r12 = t * uy * uz - s * ux;
        float r20 = t * ux * uz - s * uy, r21 = t * uy * uz + s * ux, r22 = t * uz * uz + c;
        for (int col = 0; col < 3; col++) {
            float m0 = turn[to + col], m1 = turn[to + 3 + col], m2 = turn[to + 6 + col];
            out[col] = r00 * m0 + r01 * m1 + r02 * m2;
            out[3 + col] = r10 * m0 + r11 * m1 + r12 * m2;
            out[6 + col] = r20 * m0 + r21 * m1 + r22 * m2;
        }
    }
}
