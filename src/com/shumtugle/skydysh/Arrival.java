package com.shumtugle.skydysh;

/**
 * The delivery's pickup brought to her: at the job's start she stands in home's garden before the
 * garage, looking out at the street; a violet brum drives a pickup along it from the west, stops
 * past the gap in the hedge, backs in across the garden into the garage and stands it in its
 * place, nose to the door. He gets out and comes out to the doorway and waits there; the
 * dispatcher tells her to take the wheel. When she drives off in it he goes: out to the street and
 * away east along it, out of sight. The pickup is home's own from then on.
 */
final class Arrival {
    // what it is doing: driving in, getting out, coming out to the doorway, waiting, going, gone
    static final int DRIVING = 0, OUT = 1, TO_DOOR = 2, WAITING = 3, LEAVING = 4, GONE = 5;
    /** The street behind home's garden: the eastbound lane's line. */
    static final float LANE_Z = (City.HOME_J + 1) * City.CELL - Cars.LANE;
    /** Where the pickup comes from along it, how far past the drive it stops before backing in. */
    static final float FROM = 48f, PAST = 8.5f;
    /** How fast along the street, how fast backing in (metres a second); how long getting out. */
    static final float ALONG = 9f, BACK = 2.6f, OUT_FOR = 0.8f;
    /** How fast he walks; how long he walks away before he is out of sight. */
    static final float PACE = 2.2f, AWAY = 26f;
    /** Where she stands at the start: so far west of the drive and north of the garage's door, looking out over the drive to the street. */
    static final float HER_WEST = 7f, HER_OUT = 3f, HER_LOOK = 1.6f;

    final Pickup pickup;
    int state = DRIVING;
    float t;
    /** Whether the dispatcher has spoken (the World sets it). */
    boolean told;
    private float stateT;
    private final float driveX = City.GARAGE_PICKUP_X, parkZ = City.GARAGE_Z0 + City.GARAGE_DEEP * 0.5f + 0.4f;
    private final float[] seat = new float[3], at = new float[3];
    // his way: from the driver's door to the doorway, and away
    private float bx, bz, byaw;
    private final float waitX = City.GARAGE_PICKUP_X + 3.3f, waitZ = City.GARAGE_Z1 + 1.6f;
    // the legs of the drive in: along the street (length), the back in round the corner (length)
    private final float along, round;

    Arrival(City city) {
        float x0 = driveX - FROM, x1 = driveX + PAST;
        along = x1 - x0;
        // the back in: along the lane, a quarter round onto the drive's line, then straight down it
        float r = Math.min(PAST - 0.5f, LANE_Z - City.GARAGE_Z1 - 2f);
        round = (PAST - r) + (float) (Math.PI * 0.5) * r + (LANE_Z - r - parkZ);
        pickup = new Pickup(x0, LANE_Z, (float) Math.PI * 0.5f, ((long) City.HOME_I << 32) ^ (City.HOME_J & 0xFFFFFFFFL));
        pickup.kept = true;
        pickup.y = city.ground(pickup.x, pickup.z);
    }

    /** Where she is put at the start: x, z, heading. */
    static void herPlace(float[] out) {
        out[0] = City.GARAGE_PICKUP_X - HER_WEST;
        out[1] = City.GARAGE_Z1 + HER_OUT;
        out[2] = HER_LOOK;
    }

    /**
     * A step on: the pickup along its way while he drives it; once she drives it (driving), he
     * goes. True the moment he is waiting at the doorway (the dispatcher's moment).
     */
    boolean update(float dt, City city, Pickup driving) {
        t += dt;
        stateT += dt;
        switch (state) {
            case DRIVING:
                drive(city);
                break;
            case OUT:
                if (stateT > OUT_FOR) next(TO_DOOR);
                break;
            case TO_DOOR: {
                // up the pickup's west side to the doorway, then across to his place beside it
                boolean before = bz < City.GARAGE_Z1 + 0.9f;
                float tx = before ? bx : waitX, tz = before ? City.GARAGE_Z1 + 1f : waitZ;
                float dx = tx - bx, dz = tz - bz, l = (float) Math.hypot(dx, dz);
                if (!before && l < 0.1f) {
                    next(WAITING);
                    return true;
                }
                float s = Math.min(l, PACE * dt);
                bx += dx / l * s;
                bz += dz / l * s;
                byaw = (float) Math.atan2(dx, dz);
                break;
            }
            case WAITING:
                // facing her, till she is in and off
                if (driving == pickup && Math.hypot(pickup.x - driveX, pickup.z - parkZ) > 4f) next(LEAVING);
                break;
            case LEAVING: {
                // out through the gap to the street's pavement, then east along it
                boolean out = bz > LANE_Z - 4.8f;
                float tx = out ? bx + 10f : waitX, tz = LANE_Z - 4.5f;
                float dx = tx - bx, dz = tz - bz, l = (float) Math.hypot(dx, dz);
                if (l > 0.05f) {
                    float s = Math.min(l, PACE * dt);
                    bx += dx / l * s;
                    bz += dz / l * s;
                    byaw = (float) Math.atan2(dx, dz);
                }
                if (stateT > AWAY) next(GONE);
                break;
            }
            default:
                break;
        }
        return false;
    }

    private void next(int s) {
        state = s;
        stateT = 0f;
    }

    /** The radius of the back in round the corner. */
    private float r() {
        return Math.min(PAST - 0.5f, LANE_Z - City.GARAGE_Z1 - 2f);
    }

    /**
     * The pickup where the drive in has it t seconds in: along the street, stopped past the drive;
     * backed along the lane, round a quarter circle onto the drive's line (the nose turning from
     * east to north), and straight back down it into the garage.
     */
    private void drive(City city) {
        float r = r(), tAlong = along / ALONG, stop = 0.7f, tBack = round / BACK;
        float x, z, h, v;
        if (t < tAlong) {
            // full on, eased off over the last fifth to its stop
            float u = t / tAlong, e = u < 0.8f ? u : 0.8f + 0.2f * (1f - (1f - (u - 0.8f) / 0.2f) * (1f - (u - 0.8f) / 0.2f));
            x = driveX - FROM + along * e;
            z = LANE_Z;
            h = (float) Math.PI * 0.5f;
            v = u < 0.8f ? ALONG : ALONG * (1f - (u - 0.8f) / 0.2f);
        } else if (t < tAlong + stop) {
            x = driveX + PAST;
            z = LANE_Z;
            h = (float) Math.PI * 0.5f;
            v = 0f;
        } else if (t < tAlong + stop + tBack) {
            float s = (t - tAlong - stop) * BACK, flat = PAST - r, arc = (float) (Math.PI * 0.5) * r;
            if (s < flat) {
                x = driveX + PAST - s;
                z = LANE_Z;
                h = (float) Math.PI * 0.5f;
            } else if (s < flat + arc) {
                float a = (s - flat) / r;
                x = driveX + r - (float) Math.sin(a) * r;
                z = LANE_Z - r + (float) Math.cos(a) * r;
                h = (float) Math.PI * 0.5f - a;
            } else {
                x = driveX;
                z = Math.max(parkZ, LANE_Z - r - (s - flat - arc));
                h = 0f;
            }
            v = -BACK;
        } else {
            // stood in its place: he gets out at his door (the left, west)
            pickup.putAt(driveX, parkZ, 0f);
            pickup.y = city.ground(driveX, parkZ);
            bx = driveX - 1.5f;
            bz = parkZ + 0.4f;
            byaw = -(float) Math.PI * 0.5f;
            pickup.kept = false;
            next(OUT);
            return;
        }
        pickup.putAt(x, z, h);
        pickup.speed = v;
        pickup.y = city.ground(x, z);
    }

    /** Him: at the wheel while he drives, then on foot; violet brick. */
    void draw(DrawList d, float time, City city) {
        if (state == GONE) return;
        Frida.violet = true;
        if (state == DRIVING) {
            pickup.seat(seat);
            Frida.draw(d, seat[0], seat[1] - Runner.SEAT_DROP, seat[2], pickup.heading + (float) Math.PI, Chase.SIZE, Frida.SIT, 0f);
        } else {
            boolean walking = state == TO_DOOR || state == LEAVING;
            float y = city.ground(bx, bz);
            Frida.draw(d, bx, y, bz, byaw + (float) Math.PI, Chase.SIZE, walking ? "walk" : "idle", walking ? t * 1.33f : time);
        }
        Frida.violet = false;
    }

    /** Where he is (x, z), while he is about; the eye may look for him. */
    boolean where(float[] out) {
        if (state == GONE) return false;
        out[0] = state == DRIVING ? pickup.x : bx;
        out[1] = state == DRIVING ? pickup.z : bz;
        return true;
    }

    /** Facing her while he waits: turned to (x, z). */
    void face(float x, float z) {
        if (state == WAITING || state == OUT) byaw = (float) Math.atan2(x - bx, z - bz);
    }
}
