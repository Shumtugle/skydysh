package com.shumtugle.skydysh;

/**
 * The tow: out past the town and through the pass, in the fields east of the road to the village,
 * a brum's pickup has gone down into the quarry and sits in the mud at its bottom, and cannot get
 * out. It comes straight after the call out, the pass just open.
 * She takes a duty pickup there and stops by it with her back to his; the brum gets out with
 * his own rope from his bed, ties it to his back bumper and to hers and gets back in at his wheel. She tows it out and back to the brums' workshop at the town's last street, by the road
 * out, and leaves it in the bay painted before the workshop's gate. Then home.
 *
 * The pickup towed follows the one towing on its rope: slack, it stands; taut, it is drawn after
 * it by the end the rope is tied to, turning to the pull.
 */
final class Tow {
    // the steps: a pickup to be found, to the quarry, the tow to the workshop, done; the brum tying the rope
    static final int PICKUP = 0, QUARRY = 1, TOWING = 2, DONE = 3, TYING = 4;
    // the pickup in the quarry: where it sits, the way it faces (in, to the rock face)
    static final float STUCK_X = City.QUARRY_X, STUCK_Z = City.QUARRY_Z + 4f, STUCK_HEADING = 0f;
    // how deep it sits in the mud; how near hers must stand, end to end, for him to tie them
    static final float SUNK = 0.32f, REACH = 10f;
    // the brum: how fast he walks; how long getting out, at his bed for the rope, at each end tying it, getting in
    static final float PACE = 2.2f, OUT_FOR = 0.5f, BED_FOR = 0.7f, TIE_FOR = 0.9f, IN_FOR = 0.4f;
    // the rope's length, end to end
    static final float ROPE = 5f;

    /** Whether mission n is the tow: the sixth kind. */
    static boolean its(int n) {
        return World.kindOf(n) == 6;
    }

    int step = PICKUP;
    float clock, doneAt = -1f;
    /** The brum's pickup. */
    final Pickup stuck = new Pickup(STUCK_X, STUCK_Z, STUCK_HEADING, -1L);
    /** The pickup towing it, once the rope is on. */
    Pickup tug;
    // the ends the rope is tied to: +1 the front, -1 the back; of the tug, and of the one towed
    private int tugEnd, stuckEnd;
    private float stood;
    private final float[] a = new float[2], b = new float[2];

    boolean over() {
        return step == DONE;
    }

    void update(float dt, Duty duty, Pickup driving, Runner r, City city, World.Host host) {
        if (step == DONE) return;
        clock += dt;
        if (step == PICKUP && driving != null) step = QUARRY;
        // at the quarry: a duty pickup of hers stood still by his, end to end; he comes out to tie them
        if (step == QUARRY) {
            Pickup p = driving != null ? driving : null;
            if (p == null)
                for (Pickup q : duty.all) if (q.truck() && q != stuck && endsApart(q) <= REACH) p = q;
            if (p != null && p != stuck && Math.abs(p.speed) < 0.6f && endsApart(p) <= REACH) beginTying(p, host);
        }
        if (step == TYING) {
            float was = tieT;
            tieT += dt;
            // the knots: a pull of the rope each, a click of the hook
            for (int k = 0; k < 2; k++) {
                float at = k == 0 ? tKnot1 : tKnot2;
                if (was < at && tieT >= at) {
                    host.sound(Synth.LEATHER, 0.6f, 0.9f + 0.15f * k);
                    host.buzz(30);
                }
            }
            if (was < tBed && tieT >= tBed) host.sound(Synth.WOOD, 0.35f, 0.8f);
            if (tieT >= tDone) {
                step = TOWING;
                host.sound(Synth.LATCH, 0.4f, 1.2f);
                host.buzz(60);
            }
        }
        if (step == TOWING) {
            follow(dt, city);
            boolean in = driving == tug && Math.abs(tug.speed) < 0.6f && City.inWorkshopBay(tug.x, tug.z);
            if (in) {
                step = DONE;
                doneAt = clock;
                host.sound(Synth.CHIME, 0.5f, 1.3f);
            }
        }
    }

    // ---- the brum tying the rope: out of his cab, to his bed for the coil, to his pickup's end, to
    // hers, back in. Where he goes, worked out once both stand; when each part ends ----
    float tieT;
    private float tBed, tKnot1, tKnot2, tDone;
    private final float[] door = new float[2], bedBack = new float[2], knotHis = new float[2], knotHers = new float[2];
    private float d1, d2, d3, d4, w1, w2, w3, w4;

    /**
     * How far apart the backs of p and his pickup are, if p stands with its back to his (its back
     * the nearer end to his); otherwise past any reach. The rope goes on back to back: his is drawn
     * out of the mud backward, the way it went in, hers pulls going forward.
     */
    float endsApart(Pickup p) {
        if (nearerEnd(p, stuck.x, stuck.z) != BACK) return Float.MAX_VALUE;
        end(p, BACK, a);
        end(stuck, BACK, b);
        return (float) Math.hypot(a[0] - b[0], a[1] - b[1]);
    }

    /** The end of each the rope is tied to: the back bumper. */
    static final int BACK = -1;

    /** Hers stood with her back to his: he gets out to tie them, back bumper to back bumper. */
    private void beginTying(Pickup p, World.Host host) {
        tug = p;
        tugEnd = BACK;
        stuckEnd = BACK;
        step = TYING;
        tieT = 0f;
        // his door: out from his seat's side; his bed's back; a step out from each end to be tied
        float c = (float) Math.cos(stuck.heading), s = (float) Math.sin(stuck.heading), fx = s, fz = c;
        stuck.seat(seat);
        float side = Math.signum((seat[0] - stuck.x) * c - (seat[2] - stuck.z) * s);
        if (side == 0f) side = -1f;
        door[0] = stuck.x + c * side * (Pickup.HALF_WIDE + 0.9f) + fx * 0.6f;
        door[1] = stuck.z - s * side * (Pickup.HALF_WIDE + 0.9f) + fz * 0.6f;
        bedBack[0] = stuck.x - fx * (Pickup.HALF_LONG + 0.7f);
        bedBack[1] = stuck.z - fz * (Pickup.HALF_LONG + 0.7f);
        end(stuck, stuckEnd, knotHis);
        knotHis[0] += fx * stuckEnd * 0.7f;
        knotHis[1] += fz * stuckEnd * 0.7f;
        end(p, tugEnd, knotHers);
        float tx = (float) Math.sin(p.heading) * tugEnd, tz = (float) Math.cos(p.heading) * tugEnd;
        knotHers[0] += tx * 0.7f;
        knotHers[1] += tz * 0.7f;
        // the walks and the waits between them
        d1 = dist(door, bedBack);
        d2 = dist(bedBack, knotHis);
        d3 = dist(knotHis, knotHers);
        d4 = dist(knotHers, door);
        w1 = OUT_FOR + d1 / PACE;
        tBed = w1 + BED_FOR * 0.5f;
        w2 = w1 + BED_FOR + d2 / PACE;
        tKnot1 = w2 + TIE_FOR * 0.6f;
        w3 = w2 + TIE_FOR + d3 / PACE;
        tKnot2 = w3 + TIE_FOR * 0.6f;
        w4 = w3 + TIE_FOR + d4 / PACE;
        tDone = w4 + IN_FOR;
        host.sound(Synth.LATCH, 0.35f, 0.9f);
    }

    private static float dist(float[] p, float[] q) {
        return (float) Math.hypot(p[0] - q[0], p[1] - q[1]);
    }

    /** Whether the brum is out tying the rope (her pickup kept standing, the eye on it). */
    boolean tying() {
        return step == TYING;
    }

    /** The tying seen to its end at once (a touch): the rope on, him back at his wheel. */
    void skipTying() {
        if (step == TYING) tieT = Math.max(tieT, tDone - 0.01f);
    }

    /** Whether pickup p is kept standing: hers, while he ties the rope to it. */
    boolean holds(Pickup p) {
        return step == TYING && p == tug;
    }

    /** Where the tying is, for the eye: the middle between the two pickups, into out (x, z); the way across them, into out (x, z) too. */
    void tyingMiddle(float[] out) {
        end(tug, tugEnd, a);
        end(stuck, stuckEnd, b);
        out[0] = (tug.x + stuck.x) * 0.5f;
        out[1] = (tug.z + stuck.z) * 0.5f;
        float dx = tug.x - stuck.x, dz = tug.z - stuck.z, l = (float) Math.max(0.01, Math.hypot(dx, dz));
        out[2] = -dz / l;
        out[3] = dx / l;
    }

    /** Which end of p (+1 the front, -1 the back) is nearer (x, z). */
    private static int nearerEnd(Pickup p, float x, float z) {
        float fx = (float) Math.sin(p.heading), fz = (float) Math.cos(p.heading);
        return (x - p.x) * fx + (z - p.z) * fz >= 0f ? 1 : -1;
    }

    /** Where an end of p is (x, z into out). */
    private static void end(Pickup p, int e, float[] out) {
        float fx = (float) Math.sin(p.heading), fz = (float) Math.cos(p.heading);
        out[0] = p.x + fx * e * Pickup.HALF_LONG;
        out[1] = p.z + fz * e * Pickup.HALF_LONG;
    }

    /** The towed pickup drawn after the tug: its tied end kept within the rope's length of the tug's. */
    private void follow(float dt, City city) {
        end(tug, tugEnd, a);
        end(stuck, stuckEnd, b);
        float dx = a[0] - b[0], dz = a[1] - b[1], d = (float) Math.sqrt(dx * dx + dz * dz);
        if (d > ROPE) {
            // taut: its tied end along the rope, toward the tug, and it turns to the pull
            float ux = dx / d, uz = dz / d;
            float want = (float) Math.atan2(ux * stuckEnd, uz * stuckEnd);
            float turn = want - stuck.heading;
            while (turn > Math.PI) turn -= 2f * (float) Math.PI;
            while (turn < -Math.PI) turn += 2f * (float) Math.PI;
            stuck.heading += turn * Math.min(1f, dt * 2.5f);
            float fx = (float) Math.sin(stuck.heading), fz = (float) Math.cos(stuck.heading);
            float ex = a[0] - ux * ROPE, ez = a[1] - uz * ROPE;
            stuck.x = ex - fx * stuckEnd * Pickup.HALF_LONG;
            stuck.z = ez - fz * stuckEnd * Pickup.HALF_LONG;
        }
        stuck.y = city.ground(stuck.x, stuck.z);
    }

    /** Where the way goes now, into out (x, y, z): a pickup, the brum's in the quarry, the workshop's bay, or the tug she left. */
    boolean goal(Duty duty, Pickup driving, Runner r, float[] out) {
        switch (step) {
            case PICKUP: {
                Pickup best = null;
                float bd = 1e18f;
                for (Pickup p : duty.all) {
                    if (!p.truck()) continue;
                    float dd = (p.x - r.x) * (p.x - r.x) + (p.z - r.z) * (p.z - r.z);
                    if (dd < bd) {
                        bd = dd;
                        best = p;
                    }
                }
                if (best == null) return false;
                set(out, best.x, best.y + 2.2f, best.z);
                return true;
            }
            case QUARRY:
                set(out, stuck.x, 2.4f, stuck.z);
                return true;
            case TYING:
                return false;
            case TOWING:
                if (driving != tug) {
                    set(out, tug.x, tug.y + 2.2f, tug.z);
                    return true;
                }
                set(out, City.WORKSHOP_BAY_X, 1.2f, City.workshopZ());
                return true;
            default:
                return false;
        }
    }

    private static void set(float[] out, float x, float y, float z) {
        out[0] = x;
        out[1] = y;
        out[2] = z;
    }

    /** The word for where the way goes now, as Lang keeps it. */
    String goalWord(Pickup driving, Runner r) {
        if (step == PICKUP || step == TOWING && driving != tug) return "goal.pickup";
        if (step == TYING) return "goal.tying";
        if (step == QUARRY) {
            // there: up to his pickup, end to end, and stand
            float dx = r.x - stuck.x, dz = r.z - stuck.z;
            if (dx * dx + dz * dz < 30f * 30f) return "goal.near";
            return "goal.quarry";
        }
        return "goal.workshop";
    }

    /** The mark of where the way goes now (see Marks). */
    int mark(Pickup driving) {
        if (step == PICKUP || step == TOWING && driving != tug) return Marks.TRUCK;
        return step == QUARRY || step == TYING ? Marks.QUARRY : Marks.WORKSHOP;
    }

    // ---- drawing ----
    private final float[] seat = new float[3];
    private static final float[] turn = new float[9];

    /**
     * The brum's pickup, the mud it sat in, his rope coiled in its bed till he takes it; the brum at
     * its wheel, or out tying; and the rope, while it is on or going on.
     */
    void draw(DrawList d, float time) {
        float sink = step == QUARRY || step == PICKUP || step == TYING ? SUNK : 0f;
        float y0 = stuck.y;
        stuck.y = y0 - sink;
        stuck.draw(d, time);
        boolean out = step == TYING && tieT > OUT_FOR * 0.5f && tieT < tDone - IN_FOR * 0.5f;
        if (!out) {
            // the brum at its wheel, slate grey where she is brick
            stuck.seat(seat);
            Frida.slate = true;
            Frida.draw(d, seat[0], seat[1] - Runner.SEAT_DROP, seat[2], stuck.heading + (float) Math.PI, Chase.SIZE, Frida.SIT, 0f);
            Frida.slate = false;
        }
        // his rope, coiled at the back of his bed, till he has it
        if (step == QUARRY || step == PICKUP || step == TYING && tieT < tBed) {
            float fx = (float) Math.sin(stuck.heading), fz = (float) Math.cos(stuck.heading);
            float cx = stuck.x - fx * 1.9f, cz = stuck.z - fz * 1.9f, cy = stuck.y + 0.95f;
            for (int k = 0; k < 10; k++) {
                float u = k * (float) Math.PI / 5f, cu = (float) Math.cos(u) * 0.3f, su = (float) Math.sin(u) * 0.3f;
                d.box(cx + fx * cu + fz * su, cy, cz + fz * cu - fx * su, 0.07f, 0.06f, 0.07f, null, k % 2 == 0 ? Kit.HEMP : Kit.HEMP_DARK, DrawList.PAINT);
            }
        }
        stuck.y = y0;
        if (sink > 0f)
            d.ellipsoid(stuck.x, y0 + 0.02f, stuck.z, 2.2f, 0.04f, 3.4f, null, 0x5A4632, DrawList.MATTE);
        if (out) brum(d, time, y0);
        if (step == TOWING && tug != null || step == TYING && tieT >= tKnot2) rope(d);
    }

    private final float[] hand = new float[3];

    /** The brum out tying: where he is along his way and what he does there; the coil, the rope from his knot to his hands. */
    private void brum(DrawList d, float time, float y) {
        float t = tieT, x, z, yaw;
        String motion;
        float phase;
        if (t < w1) {
            float a0 = Math.max(0f, (t - OUT_FOR) / (w1 - OUT_FOR));
            x = door[0] + (bedBack[0] - door[0]) * a0;
            z = door[1] + (bedBack[1] - door[1]) * a0;
            yaw = (float) Math.atan2(bedBack[0] - door[0], bedBack[1] - door[1]);
            motion = t < OUT_FOR ? "idle" : "walk";
            phase = t * 1.33f;
        } else if (t < w1 + BED_FOR) {
            x = bedBack[0];
            z = bedBack[1];
            yaw = stuck.heading;
            motion = Frida.HOLD;
            phase = time;
        } else if (t < w2) {
            float a0 = (t - w1 - BED_FOR) / Math.max(0.01f, w2 - w1 - BED_FOR);
            x = bedBack[0] + (knotHis[0] - bedBack[0]) * a0;
            z = bedBack[1] + (knotHis[1] - bedBack[1]) * a0;
            yaw = (float) Math.atan2(knotHis[0] - bedBack[0], knotHis[1] - bedBack[1]);
            motion = "walk";
            phase = t * 1.33f;
        } else if (t < w2 + TIE_FOR) {
            x = knotHis[0];
            z = knotHis[1];
            yaw = (float) Math.atan2(stuck.x - x, stuck.z - z);
            motion = "crouch";
            phase = Math.min(0.9f, (t - w2) * 2f);
        } else if (t < w3) {
            float a0 = (t - w2 - TIE_FOR) / Math.max(0.01f, w3 - w2 - TIE_FOR);
            x = knotHis[0] + (knotHers[0] - knotHis[0]) * a0;
            z = knotHis[1] + (knotHers[1] - knotHis[1]) * a0;
            yaw = (float) Math.atan2(knotHers[0] - knotHis[0], knotHers[1] - knotHis[1]);
            motion = "walk";
            phase = t * 1.33f;
        } else if (t < w3 + TIE_FOR) {
            x = knotHers[0];
            z = knotHers[1];
            yaw = (float) Math.atan2(tug.x - x, tug.z - z);
            motion = "crouch";
            phase = Math.min(0.9f, (t - w3) * 2f);
        } else {
            float a0 = Math.min(1f, (t - w3 - TIE_FOR) / Math.max(0.01f, w4 - w3 - TIE_FOR));
            x = knotHers[0] + (door[0] - knotHers[0]) * a0;
            z = knotHers[1] + (door[1] - knotHers[1]) * a0;
            yaw = (float) Math.atan2(door[0] - knotHers[0], door[1] - knotHers[1]);
            motion = t < w4 ? "walk" : "idle";
            phase = t * 1.33f;
        }
        Frida.slate = true;
        Frida.draw(d, x, y, z, yaw + (float) Math.PI, Chase.SIZE, motion, phase);
        Frida.slate = false;
        // the coil in his hands from his bed till the second knot; the rope from the first knot to them
        if (t >= tBed && t < tKnot2) {
            Frida.hands(x, y, z, yaw + (float) Math.PI, Chase.SIZE, hand);
            Kit.coil(d, hand[0], hand[1] - 0.1f, hand[2], yaw);
            if (t >= tKnot1) {
                end(stuck, stuckEnd, b);
                line(d, b[0], stuck.y + 0.65f, b[1], hand[0], hand[1] - 0.1f, hand[2]);
            }
        }
    }

    /** A rope straight from one point to another. */
    private static void line(DrawList d, float ax, float ay, float az, float bx, float by, float bz) {
        float dx = bx - ax, dy = by - ay, dz = bz - az, len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 0.05f) return;
        int n = Math.max(2, (int) (len / 0.6f));
        float yaw = (float) Math.atan2(dx, dz), c = (float) Math.cos(yaw), s = (float) Math.sin(yaw);
        turn[0] = c; turn[1] = 0f; turn[2] = s;
        turn[3] = 0f; turn[4] = 1f; turn[5] = 0f;
        turn[6] = -s; turn[7] = 0f; turn[8] = c;
        for (int k = 0; k < n; k++) {
            float u = (k + 0.5f) / n;
            d.box(ax + dx * u, ay + dy * u - 0.25f * 4f * u * (1f - u), az + dz * u, 0.035f, 0.035f, len / n * 0.55f, turn, 0xC9A86A, DrawList.PLAIN);
        }
    }

    /** The rope from end to end, a little low in the middle while it is slack. */
    private void rope(DrawList d) {
        end(tug, tugEnd, a);
        end(stuck, stuckEnd, b);
        float ay = tug.y + 0.65f, by = stuck.y + 0.65f;
        float dx = b[0] - a[0], dz = b[1] - a[1], len = (float) Math.sqrt(dx * dx + dz * dz);
        float slack = Math.max(0f, ROPE - len) * 0.35f;
        int n = 8;
        float yaw = (float) Math.atan2(dx, dz), c = (float) Math.cos(yaw), s = (float) Math.sin(yaw);
        turn[0] = c; turn[1] = 0f; turn[2] = s;
        turn[3] = 0f; turn[4] = 1f; turn[5] = 0f;
        turn[6] = -s; turn[7] = 0f; turn[8] = c;
        for (int k = 0; k < n; k++) {
            float u = (k + 0.5f) / n;
            float x = a[0] + dx * u, z = a[1] + dz * u;
            float y = ay + (by - ay) * u - slack * 4f * u * (1f - u);
            d.box(x, y, z, 0.035f, 0.035f, len / n * 0.55f, turn, 0xC9A86A, DrawList.PLAIN);
        }
    }
}
