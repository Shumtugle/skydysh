package com.shumtugle.skydysh;

/**
 * The town's brums at work on foot, round wherever she is: in a cell now and then one up a
 * ladder at a lamp post mending its lamp, sparks at its head; along some blocks one walking the
 * pavement on an errand, a toolbox in his hand; and the town's one painter of zebras, out on some
 * jobs and not on others (see Painter). Their brick of every colour the town's brums have.
 * Which cell has which is the cell's own, the same every time she passes; one already about
 * stays where he is and goes on as he was when she comes into another cell. They are drawn, not
 * walls.
 *
 * Cars stood jammed a while (see Cars.jammedNear): the nearest brum, on foot (not the one up a
 * ladder) or at the wheel of a brums' pickup in the traffic (he stops it and gets out), comes to
 * sort it out, and takes hold of the car that holds the rest: in a knot at a crossing, the first
 * car, pulled back onto its own lane, square along its street and clear of the crossing; at the
 * front of a queue, that car, put aside to the curb a while till the queue has gone by; face to
 * face with one that came round into its lane, that one, put aside to the curb of the lane it
 * stands in. Then the next, if there is one near; then back to his work, or his wheel. Brums are
 * heavy and strong.
 */
final class Crew {
    static final int LAMP = 0, ERRAND = 2;
    /** So many at most at once; the cells looked over round hers, so many each way. */
    static final int MOST = 14, REACH = 2;
    /** The walker's pace and how far along. */
    static final float WALKING = 1.5f, ERRAND_FROM = 12f, ERRAND_TO = 52f;
    /** The ladder: how far out from the post its foot; how high he stands on it. */
    static final float LADDER_OUT = 1.1f, ON_LADDER = 1.9f;

    // (one place more than the most at work: for a brum out of his pickup in the traffic, see DRIVER)
    final int[] job = new int[MOST + 1], brick = new int[MOST + 1];
    final float[] x = new float[MOST + 1], z = new float[MOST + 1], yaw = new float[MOST + 1];
    // each one's own: where his work is (a lamp and the ladder's foot, a pavement from a to b)
    private final float[] ax = new float[MOST], az = new float[MOST], bx = new float[MOST], bz = new float[MOST];
    private final float[] u = new float[MOST], dir = new float[MOST], rest = new float[MOST], walked = new float[MOST + 1];
    int n;
    private int ci = Integer.MIN_VALUE, cj;
    /** Each one's cell, as a key: kept on as he was when the cells round her are looked over again. */
    private final long[] key = new long[MOST];
    private final long[] oldKey = new long[MOST];
    private final float[] oldU = new float[MOST], oldDir = new float[MOST], oldRest = new float[MOST], oldWalked = new float[MOST];
    /** The town's one painter of zebras. */
    final Painter painter = new Painter();

    // the one pulling cars out of a knot: who (-1, none), what he is doing, the car, from where to where
    static final int TO_CAR = 0, PULLING = 1, BACK = 2, HOLDING = 3;
    /** The one who comes is the brum out of his pickup in the traffic: his place. */
    static final int DRIVER = MOST;
    // what is done with the car: pulled onto its lane, or put aside to the curb (to its right or left)
    static final int LANE = 0, ASIDE = 1;
    /** Put aside, it is held there so long, the queue going by. */
    static final float ASIDE_FOR = 7f;
    /** A brums' pickup comes from so far at most. */
    static final float DRIVE_FROM = 70f;
    /** The pickup the one out of it came from (-1, none). */
    private int driverCar = -1;
    private int act;
    private float actSide = 1f;
    /** How far a brum comes to a knot from; how near her the knot is to be seen to; how fast he goes to it; how long a pull. */
    static final float FIX_FROM = 80f, FIX_NEAR = 110f, HURRY = 3.4f, PULL_S = 2.4f;
    int fixer = -1;
    private int fixing, fixCar;
    private float fixT, look;
    private final float[] from = new float[4], to = new float[3], carAt = new float[4];
    private float homeX, homeZ, homeYaw, side;

    /** The brick of the brum whose work is keyed so (its own mix, apart from which work it is). */
    private static int brickOf(int h) {
        int m = h * 0x2C1B3C6D;
        m ^= m >>> 12;
        m *= 0x297A2D39;
        m ^= m >>> 15;
        return Cars.BRUM[(m & 0x7FFFFFFF) % Cars.BRUM.length];
    }

    private static int hash(int i, int j, int salt) {
        int h = i * 73856093 ^ j * 19349663 ^ salt * 83492791;
        h ^= h >>> 13;
        h *= 0x5BD1E995;
        return (h ^ (h >>> 15)) & 0x7FFFFFFF;
    }

    /** Their places round (px, pz): looked over again when she comes into another cell. */
    void update(float dt, City city, float px, float pz, Cars cars) {
        int i = City.index(px), j = City.index(pz);
        if (i != ci || j != cj) {
            letGo(cars);
            place(city, i, j);
        }
        if (cars != null) fix(dt, cars, px, pz);
        painter.update(dt, city);
        for (int k = 0; k < n; k++) {
            if (k == fixer) continue;
            switch (job[k]) {
                case ERRAND: {
                    if (rest[k] > 0f) {
                        rest[k] -= dt;
                        if (rest[k] <= 0f) dir[k] = -dir[k];
                        break;
                    }
                    float len = (float) Math.hypot(bx[k] - ax[k], bz[k] - az[k]);
                    u[k] += dir[k] * WALKING * dt / len;
                    walked[k] += WALKING * dt;
                    if (u[k] > 1f || u[k] < 0f) {
                        u[k] = Math.max(0f, Math.min(1f, u[k]));
                        rest[k] = 1.5f;
                    }
                    x[k] = ax[k] + (bx[k] - ax[k]) * u[k];
                    z[k] = az[k] + (bz[k] - az[k]) * u[k];
                    yaw[k] = (float) Math.atan2((bx[k] - ax[k]) * dir[k], (bz[k] - az[k]) * dir[k]);
                    break;
                }
                default:
                    break;
            }
        }
    }

    /** The knot's puller let go of his car (she has gone on), and back at his work (or his wheel) at once. */
    private void letGo(Cars cars) {
        if (fixer < 0) return;
        if ((fixing == PULLING || fixing == HOLDING) && cars != null) cars.hold(fixCar, false);
        x[fixer] = homeX;
        z[fixer] = homeZ;
        yaw[fixer] = homeYaw;
        done(cars);
    }

    /** He is done: back at his work; or in at his wheel, his pickup let go on its way. */
    private void done(Cars cars) {
        if (fixer == DRIVER && driverCar >= 0 && cars != null && cars.live(driverCar)) cars.hold(driverCar, false);
        driverCar = -1;
        fixer = -1;
    }

    /** What holds the jam car c stands in, and what is done with it: into fixCar, act, actSide. */
    private void target(Cars cars, int c) {
        int head = cars.headOf(c);
        int o = cars.whyOf(head) == Cars.HEAD ? cars.headOnOf(head) : -1;
        if (o >= 0) {
            // the one that came round into the queue's lane: aside to the curb on its left, out of it
            fixCar = o;
            act = ASIDE;
            actSide = -1f;
        } else if (cars.atCrossing(head)) {
            fixCar = head;
            act = LANE;
        } else {
            // the front of a queue held by something before it: aside to its curb, the queue round it
            fixCar = head;
            act = ASIDE;
            actSide = 1f;
        }
    }

    /** A step of the knot's puller: a knot looked for now and then; to its car, the pull, the next, back. */
    private void fix(float dt, Cars cars, float px, float pz) {
        if (fixer < 0) {
            if ((look -= dt) > 0f) return;
            look = 1f;
            int c = cars.jammedNear(px, pz, FIX_NEAR);
            if (c < 0) return;
            target(cars, c);
            cars.where(fixCar, carAt);
            int best = -1;
            float bd = FIX_FROM * FIX_FROM;
            for (int k = 0; k < n; k++) {
                if (job[k] == LAMP) continue;
                float dx = x[k] - carAt[0], dz = z[k] - carAt[1], dd = dx * dx + dz * dz;
                if (dd < bd) {
                    bd = dd;
                    best = k;
                }
            }
            // a brums' pickup in the traffic nearer (in the queue itself, often): he stops it and gets out
            int car = -1;
            float cd = Math.min(bd, DRIVE_FROM * DRIVE_FROM);
            for (int q = 0; q < Cars.MOST; q++) {
                if (q == fixCar || !cars.brums(q)) continue;
                cars.where(q, from);
                float dx = from[0] - carAt[0], dz = from[1] - carAt[1], dd = dx * dx + dz * dz;
                if (dd < cd) {
                    cd = dd;
                    car = q;
                }
            }
            if (car >= 0) {
                driverCar = car;
                cars.hold(car, true);
                cars.where(car, from);
                // out at his door, on the left
                float h = from[2], lx = -(float) Math.cos(h), lz = (float) Math.sin(h);
                best = DRIVER;
                x[best] = from[0] + lx * 1.5f;
                z[best] = from[1] + lz * 1.5f;
                yaw[best] = (float) Math.atan2(lx, lz);
                brick[best] = cars.paintOf(car);
                walked[best] = 0f;
            }
            if (best < 0) return;
            fixer = best;
            homeX = x[best];
            homeZ = z[best];
            homeYaw = yaw[best];
            fixing = TO_CAR;
            fixT = 0f;
            return;
        }
        int k = fixer;
        fixT += dt;
        // its car gone out of the town round her: back to his work
        if (fixing != BACK && !cars.live(fixCar)) {
            fixing = BACK;
            fixT = 0f;
        }
        switch (fixing) {
            case TO_CAR: {
                cars.where(fixCar, carAt);
                // to its side: whichever side of it he comes from
                float fx = (float) Math.sin(carAt[2]), fz = (float) Math.cos(carAt[2]);
                float sx = fz, sz = -fx;
                side = (x[k] - carAt[0]) * sx + (z[k] - carAt[1]) * sz >= 0f ? 1f : -1f;
                float tx = carAt[0] + sx * side * 1.7f, tz = carAt[1] + sz * side * 1.7f;
                if (walk(k, tx, tz, HURRY * dt) || fixT > 40f) {
                    if (fixT > 40f) {
                        x[k] = homeX;
                        z[k] = homeZ;
                        done(cars);
                        return;
                    }
                    cars.hold(fixCar, true);
                    cars.where(fixCar, from);
                    if (act == ASIDE) cars.asideOf(fixCar, actSide, to);
                    else cars.laneOf(fixCar, to);
                    fixing = PULLING;
                    fixT = 0f;
                }
                break;
            }
            case HOLDING:
                // put aside: he stands by it, a hand on it, while the queue goes by; then lets it go
                if (fixT > ASIDE_FOR) {
                    cars.hold(fixCar, false);
                    next(cars, k);
                }
                break;
            case PULLING: {
                float u = Math.min(1f, fixT / PULL_S), e = u * u * (3f - 2f * u);
                float cx = from[0] + (to[0] - from[0]) * e, cz = from[1] + (to[1] - from[1]) * e;
                float h = from[2] + turn(from[2], to[2]) * e;
                cars.putCar(fixCar, cx, cz, h);
                // he at its side, hands on it, walking it along
                float sx = (float) Math.cos(h), sz = -(float) Math.sin(h);
                x[k] = cx + sx * side * 1.5f;
                z[k] = cz + sz * side * 1.5f;
                yaw[k] = (float) Math.atan2(cx - x[k], cz - z[k]);
                walked[k] += (float) Math.hypot(to[0] - from[0], to[1] - from[1]) / PULL_S * dt;
                if (u >= 1f) {
                    if (act == ASIDE) {
                        fixing = HOLDING;
                        fixT = 0f;
                        break;
                    }
                    cars.hold(fixCar, false);
                    next(cars, k);
                }
                break;
            }
            default:
                if (walk(k, homeX, homeZ, HURRY * 0.7f * dt) || fixT > 40f) {
                    x[k] = homeX;
                    z[k] = homeZ;
                    yaw[k] = homeYaw;
                    done(cars);
                }
                break;
        }
    }

    /** The car done with: the next of the jam, if one is near; else back to his work (or his wheel). */
    private void next(Cars cars, int k) {
        int c = cars.jammedNear(x[k], z[k], 22f);
        if (c >= 0) {
            target(cars, c);
            fixing = TO_CAR;
        } else fixing = BACK;
        fixT = 0f;
    }

    /** One a step of so far toward (tx, tz); true when he is there. */
    private boolean walk(int k, float tx, float tz, float step) {
        float dx = tx - x[k], dz = tz - z[k], l = (float) Math.hypot(dx, dz);
        if (l < 0.3f) return true;
        float s = Math.min(l, step);
        x[k] += dx / l * s;
        z[k] += dz / l * s;
        yaw[k] = (float) Math.atan2(dx, dz);
        walked[k] += s;
        return false;
    }

    private static float turn(float a, float b) {
        float d = b - a;
        while (d > Math.PI) d -= 2f * (float) Math.PI;
        while (d < -Math.PI) d += 2f * (float) Math.PI;
        return d;
    }

    /** Who works where round cell (i, j): each cell's own work, if any. */
    private void place(City city, int i, int j) {
        ci = i;
        cj = j;
        int was = n;
        for (int k = 0; k < was; k++) {
            oldKey[k] = key[k];
            oldU[k] = u[k];
            oldDir[k] = dir[k];
            oldRest[k] = rest[k];
            oldWalked[k] = walked[k];
        }
        n = 0;
        for (int b = j - REACH; b <= j + REACH && n < MOST; b++)
            for (int a = i - REACH; a <= i + REACH && n < MOST; a++) {
                if (!City.block(a, b) || City.quarter(a, b)) continue;
                int h = hash(a, b, 0xC4E3);
                int what = (h >>> 3) % 6;
                int before = n;
                if (what == 0) lamp(city, a, b, h);
                else if ((what == 2 || what == 3) && n < MOST) errand(a, b, h);
                if (n > before) key[n - 1] = ((long) a << 32) ^ (b & 0xFFFFFFFFL);
            }
        // those already about go on as they were
        for (int k = 0; k < n; k++)
            for (int o = 0; o < was; o++)
                if (oldKey[o] == key[k] && job[k] == ERRAND) {
                    u[k] = oldU[o];
                    dir[k] = oldDir[o];
                    rest[k] = oldRest[o];
                    walked[k] = oldWalked[o];
                    x[k] = ax[k] + (bx[k] - ax[k]) * u[k];
                    z[k] = az[k] + (bz[k] - az[k]) * u[k];
                    yaw[k] = (float) Math.atan2((bx[k] - ax[k]) * dir[k], (bz[k] - az[k]) * dir[k]);
                }
    }

    private void lamp(City city, int a, int b, int h) {
        City.Cell c = city.cell(a, b);
        if (c == null || c.lampN == 0) return;
        int q = (h >>> 4) % c.lampN;
        float lx = c.lamps[q * 2], lz = c.lamps[q * 2 + 1];
        int k = n++;
        job[k] = LAMP;
        brick[k] = brickOf(h);
        ax[k] = lx;
        az[k] = lz;
        // the ladder's foot on the pavement side of the post (away from the road: into the block)
        float fx = lx - (a * City.CELL + City.CELL * 0.5f), fz = lz - (b * City.CELL + City.CELL * 0.5f), l = (float) Math.hypot(fx, fz);
        bx[k] = lx - fx / l * LADDER_OUT;
        bz[k] = lz - fz / l * LADDER_OUT;
        x[k] = bx[k] + (lx - bx[k]) * 0.35f;
        z[k] = bz[k] + (lz - bz[k]) * 0.35f;
        yaw[k] = (float) Math.atan2(lx - bx[k], lz - bz[k]);
    }

    private void errand(int a, int b, int h) {
        int k = n++;
        job[k] = ERRAND;
        brick[k] = brickOf(h);
        // the pavement along the cell's west edge, inside the curb
        float px = a * City.CELL + City.CURB + 1.3f;
        ax[k] = bx[k] = px;
        az[k] = b * City.CELL + ERRAND_FROM;
        bz[k] = b * City.CELL + ERRAND_TO;
        u[k] = (h >>> 6 & 0xFF) / 255f;
        dir[k] = (h & 2) == 0 ? 1f : -1f;
        x[k] = px;
        z[k] = az[k] + (bz[k] - az[k]) * u[k];
    }

    /** Whether one is in the road at (px, pz) or near: the cars stop short of him. The nearest such into out (x, z); false if none. */
    private final float[] road = new float[2];

    boolean inRoad(float px, float pz, float[] out) {
        float best = 30f * 30f;
        boolean any = false;
        if (painter.inRoad(road)) {
            float dx = road[0] - px, dz = road[1] - pz, dd = dx * dx + dz * dz;
            if (dd < best) {
                best = dd;
                out[0] = road[0];
                out[1] = road[1];
                any = true;
            }
        }
        // the one pulling a knot apart, out in the road
        if (fixer >= 0) {
            float dx = x[fixer] - px, dz = z[fixer] - pz, dd = dx * dx + dz * dz;
            if (dd < best) {
                out[0] = x[fixer];
                out[1] = z[fixer];
                any = true;
            }
        }
        return any;
    }

    void draw(DrawList d, float time, float ex, float ez, float fx, float fz) {
        painter.draw(d, time, ex, ez, fx, fz);
        if (fixer == DRIVER) {
            // out of his pickup, in the road: to the car, pulling it, holding it aside, back
            int b = brick[DRIVER];
            if (b == Frida.BLACK) Frida.black = true;
            else if (b == Frida.VIOLET) Frida.violet = true;
            else Frida.tint = b;
            boolean pulling = fixing == PULLING || fixing == HOLDING;
            Frida.draw(d, x[DRIVER], 0.01f, z[DRIVER], yaw[DRIVER] + (float) Math.PI, Chase.SIZE, pulling ? Frida.HOLD : "walk", pulling ? time : walked[DRIVER] * 1.1f);
            Frida.black = Frida.violet = false;
            Frida.tint = 0;
        }
        for (int k = 0; k < n; k++) {
            float dx = x[k] - ex, dz = z[k] - ez;
            if (dx * fx + dz * fz < -6f || dx * dx + dz * dz > 150f * 150f) continue;
            int b = brick[k];
            if (b == Frida.BLACK) Frida.black = true;
            else if (b == Frida.VIOLET) Frida.violet = true;
            else Frida.tint = b;
            float g = City.WALK_TOP;
            if (k == fixer) {
                // pulling a car out of a knot, or on his way to it or back: in the road
                boolean pulling = fixing == PULLING || fixing == HOLDING;
                Frida.draw(d, x[k], 0.01f, z[k], yaw[k] + (float) Math.PI, Chase.SIZE, pulling ? Frida.HOLD : "walk", pulling ? time : walked[k] * 1.1f);
                Frida.black = Frida.violet = false;
                Frida.tint = 0;
                continue;
            }
            switch (job[k]) {
                case LAMP:
                    ladder(d, k);
                    Frida.draw(d, x[k], g + ON_LADDER, z[k], yaw[k] + (float) Math.PI, Chase.SIZE, Frida.HOLD, time);
                    // sparks at the lamp's head now and then
                    if ((time * 3.7f + k) % 2.2f < 0.35f)
                        for (int s = 0; s < 4; s++) {
                            float a = time * 23f + s * 1.7f + k;
                            d.box(ax[k] + (float) Math.sin(a) * 0.25f, g + 4.3f - s * 0.12f, az[k] + (float) Math.cos(a) * 0.25f, 0.03f, 0.03f, 0.03f, null,
                                    s % 2 == 0 ? 0xFFF2A0 : 0xFFB040, DrawList.GLOW);
                        }
                    break;
                default: {
                    Frida.draw(d, x[k], g, z[k], yaw[k] + (float) Math.PI, Chase.SIZE, rest[k] > 0f ? "idle" : "walk", rest[k] > 0f ? time : walked[k] * 1.33f);
                    // a toolbox at his side
                    float sx = (float) Math.cos(yaw[k]), sz = -(float) Math.sin(yaw[k]);
                    d.box(x[k] + sx * 0.75f, g + 0.75f, z[k] + sz * 0.75f, 0.12f, 0.14f, 0.3f, new float[] {(float) Math.cos(yaw[k]), 0f, (float) Math.sin(yaw[k]), 0f, 1f, 0f,
                            -(float) Math.sin(yaw[k]), 0f, (float) Math.cos(yaw[k])}, 0xC0392B, DrawList.PAINT);
                    break;
                }
            }
            Frida.black = Frida.violet = false;
            Frida.tint = 0;
        }
    }

    /** The ladder leant from its foot on the pavement to the lamp post, under its head. */
    private void ladder(DrawList d, int k) {
        float lx = ax[k], lz = az[k], fx = bx[k], fz = bz[k], g = City.WALK_TOP, top = 3.9f;
        float dx = lx - fx, dz = lz - fz, l = (float) Math.hypot(dx, dz);
        float len = (float) Math.sqrt(l * l + top * top);
        float[] fr = Tower.lineFrame(dx / len, top / len, dz / len);
        float sx = -dz / l * 0.28f, sz = dx / l * 0.28f;
        for (int e = -1; e <= 1; e += 2)
            d.box((lx + fx) * 0.5f + sx * e, g + top * 0.5f, (lz + fz) * 0.5f + sz * e, 0.035f, len * 0.5f, 0.035f, fr, 0xB8B4AA, DrawList.PAINT);
        for (float t = 0.3f; t < len - 0.1f; t += 0.32f) {
            float q = t / len;
            d.box(fx + dx * q, g + top * q, fz + dz * q, Math.abs(sx) + 0.02f, 0.02f, Math.abs(sz) + 0.02f, null, 0xB8B4AA, DrawList.PAINT);
        }
    }

}
