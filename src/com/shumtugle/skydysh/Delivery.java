package com.shumtugle.skydysh;

/**
 * The delivery: a load waits at the factory on the shore road, west of home, and is wanted at the
 * store, east of it. A pickup is brought to home's garage for her (see Arrival); she drives it (or any other) to the factory and stands it in the bay
 * before its gate; then she gets out and goes in at the gate: the stock, its console far at the
 * back. A few steps in, the dispatcher: the way is shut by crates. The stock seen from above, the
 * crates to be slid out of the way of the door (see Crates); through it, she is before the console;
 * its sign, the loading: out on the street seen from on high, the crates come down onto the bed one
 * after another, and she is by the pickup. Then to the store: stood in its bay, the crates go up off the bed on a hook's cable, and
 * the job is done. Got out of the pickup with the load on it, it waits where it was left, and the
 * way is to it. The clock runs until the last crate is off: the job is done there, and home is
 * after. The dispatcher speaks on the way: in at the wheel, near the factory's gate, near the
 * store's, once the crates are on, and once it is done (the World hears each as the step's result).
 */
final class Delivery {
    // the steps: a pickup to be found, the factory, the store, done
    static final int PICKUP = 0, FACTORY = 1, STORE = 2, DONE = 4;
    // what a step brought: nothing, in at the wheel, near the factory's gate, near the store's, the load off
    static final int NONE = 0, IN = 1, AT_FACTORY = 2, AT_STORE = 3, DELIVERED = 4;
    /** How near a gate the pickup she drives is when the dispatcher speaks of its bay, meters. */
    static final float NEAR_GATE = 45f;
    /** How long the pickup must stand in a bay before it counts as standing there, seconds. */
    static final float SETTLE = 0.6f;

    /** Whether mission n is a delivery: the third, and every fifth after it. */
    static boolean its(int n) {
        return World.kindOf(n) == 3;
    }

    int step = PICKUP;
    float clock, doneAt = -1f;
    /** The pickup with the load on it, once there is one. */
    Pickup carrying;
    /** Whether the dispatcher has said the stock's way is shut; whether she has cleared it (see Crates). */
    boolean toldShut, cleared;
    /** The pickup standing in the bay of the gate the way is to now, waiting for her to go in; null, none. */
    Pickup docked;
    private float stood;
    private boolean factorySaid, storeSaid;

    boolean over() {
        return step == DONE;
    }

    /** Whether the gate the way is to is the factory's (else the store's). */
    boolean atFactory() {
        return step == FACTORY;
    }

    /** A step on: the duty pickups about, the one she drives (or none), where she is; what it brought. */
    int update(float dt, Duty duty, Pickup driving, Runner r, World.Host host) {
        if (step == DONE) return NONE;
        clock += dt;
        if (step == PICKUP && driving != null) {
            step = FACTORY;
            return IN;
        }
        // at the wheel near a gate, the first time: its bay to be stood in
        if (driving != null && (step == FACTORY && !factorySaid || step == STORE && !storeSaid && driving == carrying)) {
            boolean factory = step == FACTORY;
            float dx = driving.x - City.gateX(factory), dz = driving.z - (City.SHORE * City.CELL + City.BAY_Z);
            if (dx * dx + dz * dz < NEAR_GATE * NEAR_GATE) {
                if (factory) factorySaid = true;
                else storeSaid = true;
                return factory ? AT_FACTORY : AT_STORE;
            }
        }
        if (step == FACTORY || step == STORE) {
            boolean factory = step == FACTORY;
            // the pickup that may stand in the bay: any she drives to the factory, the loaded one to the store
            Pickup p = factory ? driving : carrying;
            if (docked != null && !City.inBay(factory, docked.x, docked.z)) docked = null;
            boolean in = p != null && p == driving && Math.abs(p.speed) < 0.6f && City.inBay(factory, p.x, p.z);
            stood = in ? stood + dt : 0f;
            if (in && stood > SETTLE && docked != p) {
                docked = p;
                host.sound(Synth.TOCK, 0.4f, 0.8f);
            }
        }
        return NONE;
    }

    /** Whether she, on foot, is to go in at the gate now: the pickup stands in its bay, she is out of it. */
    boolean wantsIn(Pickup driving) {
        return step == FACTORY && docked != null && driving == null;
    }

    /** The loading done at the factory: the crates are on, the way to the store. */
    void loaded() {
        carrying = docked;
        docked = null;
        step = STORE;
        stood = 0f;
    }

    /** The unloading done at the store: the job is done. */
    void unloaded() {
        carrying = null;
        docked = null;
        step = DONE;
        doneAt = clock;
        stood = 0f;
    }

    /**
     * Where the way goes now, into out (x, y, z); false if there is nowhere to point (no duty pickup
     * about yet). A pickup to be found: the nearest one. The factory or the store: its bay; but the
     * pickup with the load, when she has got out of it.
     */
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
            case FACTORY:
            case STORE:
                if (docked != null && step == FACTORY) {
                    // the pickup stands in the bay: the gate, on foot
                    set(out, City.gateX(true), 2.6f, City.SHORE * City.CELL + City.FRONT);
                    return true;
                }
                if (docked != null) return false;
                if (step == STORE && carrying != null && carrying != driving) {
                    set(out, carrying.x, carrying.y + 2.2f, carrying.z);
                    return true;
                }
                set(out, City.gateX(step == FACTORY), 1.2f, City.SHORE * City.CELL + City.BAY_Z);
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
    String goalWord(Pickup driving) {
        if (step == FACTORY && docked != null) return driving == docked ? "goal.out" : "goal.gate";
        switch (step) {
            case PICKUP: return "goal.pickup";
            case FACTORY: return "goal.factory";
            case STORE: return "goal.store";
            default: return "goal.home";
        }
    }
}
