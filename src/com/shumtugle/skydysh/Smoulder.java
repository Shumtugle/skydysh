package com.shumtugle.skydysh;

import java.util.Random;

/**
 * The museum smouldering: the night the hot heads came down, others of them went off elsewhere in
 * the town, one at the museum's door. The way in is a heap of its own stones, the hall behind it
 * full of heat; so the way is over the roofs: up by the lift in the block north of it, over that
 * block's roofs, over the street onto the museum's, down onto the balcony. The balcony's door is
 * not to be opened: let the air in and the hall goes up. The Portal lets none in: to the old house,
 * up its winding stair (see Winder), and by the Portal into the hall itself, where the floor
 * smoulders and the watch shows where (see MuseumHall), to the painting at its far end. A story,
 * the seventeenth kind; for now it is told as far as the painting, and played only from the trials
 * (see World.DRAFT).
 */
final class Smoulder {
    /** Whether mission n is the museum's: the seventeenth kind. */
    static boolean its(int n) {
        return World.kindOf(n) == KIND;
    }

    static final int KIND = 17;

    // the steps: to the house with the lift; over the roofs to the museum's; down to the
    // balcony; at its door; to the old house and its Portal; in the hall; taking the painting; done
    static final int GO = 0, ROOFS = 1, BALCONY = 2, DOOR = 3, HOUSE = 4, HALL = 5, TAKE = 6, DONE = 7;
    // what a step on brought: the roofs, the museum's roof, the balcony, at the door's handle, away from it, told;
    // the hall looked round, too hot in it, before the painting, it off its wall, it hers
    static final int NONE = 0, UP = 1, ACROSS = 2, CAME = 3, HANDLE = 4, BACK = 5, TOLD = 6, LOOKED = 7, HOT = 8, REACHED = 9, LIFTED = 10, TOOK = 11;

    /** The house with the lift, its street door; how high a roof is, at least; how near the block (its middle, half). */
    static final float LIFT_X = -479.8f, LIFT_Z = 439.3f, HIGH = 9.5f, BLOCK_X = -480f, BLOCK_Z = 416f, BLOCK_HALF = 27f;
    /** The point the way over the street is told by, on the museum's roof. */
    static final float ROOF_X = Museum.DOME_X - 6f, ROOF_Z = Museum.Z + 10f;

    /** At the balcony's door: how long till her hand is at it, till she steps back, till it is told. */
    static final float AT_HANDLE = 1.5f, AT_BACK = 2.5f, AT_TOLD = 4.1f;

    /** In the hall: the look round it first; before the painting: till it comes off the wall, how long it is on its way to her back, till done. */
    static final float LOOK_S = 4.6f, AT_LIFT = 2.3f, LIFT_S = 0.9f, AT_TAKEN = 6f;

    int step = GO;
    /** The hall's heat and her watch. */
    final MuseumHall hall = new MuseumHall();
    /** How long she has been in the hall, of the look round it. */
    float look;
    float clock, doneAt = -1f;
    /** How long at the door. */
    float at;
    private final Scars blasts = new Scars();

    Smoulder() {
        for (float[] b : BLASTS) blasts.place(b[0], b[1]);
    }

    /** Where the others went off, on the pavements along the way west: x, z. */
    static final float[][] BLASTS = {
        {196f, 312.4f}, {92f, 327.6f}, {-42f, 312.4f}, {-146f, 327.6f}, {-232f, 312.4f}, {-352f, 327.6f}, {-404f, 311.8f},
    };

    boolean over() {
        return step == DONE;
    }

    /** Set down in the hall by the Portal; shown round it first, or not (taken up again there). */
    void arrive(boolean shown) {
        step = HALL;
        look = shown ? 0f : LOOK_S;
        hall.heat = 0f;
    }

    /** How far the painting has come off its wall toward her back, 0 to 1. */
    float taken() {
        return step == DONE ? 1f : step == TAKE ? Math.max(0f, Math.min(1f, (at - AT_LIFT) / LIFT_S)) : 0f;
    }

    /** Whether her way is taken out of her hands now: at the balcony's door, looking round the hall, before the painting. */
    boolean scene() {
        return step == DOOR || step == TAKE || step == HALL && look < LOOK_S;
    }

    /** Whether (x, y, z) is on the museum's roofs. */
    static boolean onRoof(float x, float y, float z) {
        return y > HIGH && x > Museum.X - 23f && x < Museum.X + 23f && z > Museum.Z - 13f && z < Museum.Z + 13f;
    }

    /**
     * Off the long roof's edge over the balcony, she comes down on it and not past it, however fast
     * she ran: kept over its floor, its ends too, on the way down. So far over its floor at most.
     */
    static void catchHer(Runner r) {
        float dx = r.x - Museum.balconyX(), half = (Museum.BALCONY_X1 - Museum.BALCONY_X0) * 0.5f, over = r.y - Museum.BALCONY_Y - City.WALK_TOP;
        if (!r.inAir() || over < 0.05f || over > CATCH || Math.abs(dx) > half + 0.8f) return;
        float z = Museum.balconyZ();
        if (r.z > z + Museum.BALCONY_OUT * 0.5f || r.z < z - CATCH_OUT) return;
        r.z += (Math.max(r.z, z - 0.1f) - r.z) * 0.5f;
        if (Math.abs(dx) > half - 0.6f) r.x = Museum.balconyX() + Math.signum(dx) * (half - 0.6f);
        r.speed = Math.min(r.speed, 1.5f);
    }

    /** How high over the balcony she is caught, how far out past its middle. */
    static final float CATCH = 9f, CATCH_OUT = 4.5f;

    /** A step on: her place, whether she is on foot and out of doors, on her feet or not. What it brought. */
    int update(float dt, Runner r, boolean onFoot) {
        if (step == DONE) return NONE;
        clock += dt;
        if (step == DOOR) {
            float was = at;
            at += dt;
            if (was < AT_HANDLE && at >= AT_HANDLE) return HANDLE;
            if (was < AT_BACK && at >= AT_BACK) return BACK;
            if (at >= AT_TOLD) {
                step = HOUSE;
                return TOLD;
            }
            return NONE;
        }
        if (step == TAKE) {
            float was = at;
            at += dt;
            if (was < AT_LIFT && at >= AT_LIFT) return LIFTED;
            if (at >= AT_TAKEN) {
                step = DONE;
                doneAt = clock;
                return TOOK;
            }
            return NONE;
        }
        if (step == HOUSE || step == HALL || !onFoot) return NONE;
        if (Museum.onBalcony(r.x, r.y, r.z) && !r.inAir()) {
            step = DOOR;
            at = 0f;
            return CAME;
        }
        boolean roof = onRoof(r.x, r.y, r.z) && !r.inAir();
        if (step != BALCONY && roof) {
            step = BALCONY;
            return ACROSS;
        }
        if (step == GO && r.y > HIGH && Math.abs(r.x - BLOCK_X) < BLOCK_HALF && Math.abs(r.z - BLOCK_Z) < BLOCK_HALF) {
            step = ROOFS;
            return UP;
        }
        // down in the street again: up once more
        if (step != GO && r.y < 2.5f && !r.inAir()) step = GO;
        return NONE;
    }

    /** A step on in the hall, she at (u, v) in it, on her feet or not. */
    int inside(float dt, float u, float v, float time) {
        if (step != HALL) return NONE;
        if (look < LOOK_S) {
            look += dt;
            return look >= LOOK_S ? LOOKED : NONE;
        }
        if (hall.update(dt, u, v, time)) return HOT;
        if (v > REACH_V && Math.abs(u) < 1.5f) {
            step = TAKE;
            at = 0f;
            return REACHED;
        }
        return NONE;
    }

    /** So far in, she is before the painting. */
    static final float REACH_V = 21.7f;

    /** Where the way goes now, into out (x, y, z). */
    void goal(float[] out) {
        if (step == GO) {
            out[0] = LIFT_X;
            out[1] = City.WALK_TOP + 3.4f;
            out[2] = LIFT_Z;
        } else if (step == ROOFS) {
            out[0] = ROOF_X;
            out[1] = Museum.HALL_HIGH + 2f;
            out[2] = ROOF_Z;
        } else if (step >= HOUSE) {
            out[0] = City.OLD_DOOR_X;
            out[1] = City.WALK_TOP + 3.4f;
            out[2] = City.OLD_DOOR_Z - 0.6f;
        } else {
            out[0] = Museum.balconyX();
            out[1] = Museum.BALCONY_Y + 2.4f;
            out[2] = Museum.balconyZ();
        }
    }

    String word() {
        return step == GO ? "goal.museum.up" : step == ROOFS ? "goal.museum.roof" : step == HOUSE ? "goal.museum.house" : step >= HALL ? "goal.museum.painting" : "goal.museum.balcony";
    }

    int mark() {
        return step == GO ? Marks.LIFT : step == HOUSE ? Marks.HOUSE : step >= HALL ? Marks.PAINTING : Marks.MUSEUM;
    }

    /** The craters along the way; the smoke of each, thin, and the museum's, thick, out of its dome and its door. */
    void draw(DrawList d, City city, float ex, float ez, float time) {
        blasts.draw(d, city, ex, ez);
        for (int k = 0; k < BLASTS.length; k++) {
            float dx = BLASTS[k][0] - ex, dz = BLASTS[k][1] - ez;
            if (dx * dx + dz * dz < 260f * 260f) smoke(d, time + k * 3.1f, BLASTS[k][0], 0.3f, BLASTS[k][1], 0.35f, 1.5f, 13f, 8, k + 3);
        }
        smoke(d, time, Museum.DOME_X, Museum.HALL_HIGH + Museum.DRUM_HIGH + Museum.DOME_HIGH - 1f, Museum.Z, 1.1f, 6.5f, 62f, 26, 1);
        float mx = Museum.DOME_X - ex, mz = Museum.Z - ez;
        if (mx * mx + mz * mz > 260f * 260f) return;
        smoke(d, time + 5f, Museum.DOME_X, 4.9f, Museum.Z - Museum.HALL_DEEP - 0.6f, 0.4f, 1.9f, 15f, 12, 2);
        // the balcony's door: the glow behind its glass coming and going, a thread of smoke from under it
        float beat = 0.5f + 0.3f * (float) Math.sin(time * 2.3f) + 0.2f * (float) Math.sin(time * 5.9f + 1f);
        float hot = step == DOOR ? Math.min(1f, at / AT_HANDLE) : 0f;
        float bx = Museum.balconyX(), fz = Museum.balconyZ() + Museum.BALCONY_OUT * 0.5f;
        // (in the panes, behind the bar between them: brighter toward the middle and the foot)
        for (int k = 0; k < 4; k++) {
            float in = k / 4f;
            int glow = Street.mix(0x7E2812, Street.mix(0xC24A1C, 0xF59A3C, hot), in * (0.55f + 0.45f * beat) + hot * 0.25f);
            d.box(bx, Museum.BALCONY_Y + 2.15f - in * 0.45f, fz - 0.185f - k * 0.003f, 0.82f - in * 0.42f, 0.98f - in * 0.5f, 0.001f, null, glow, DrawList.GLOW);
        }
        smoke(d, time * 1.3f, bx, Museum.BALCONY_Y + 0.1f, fz - 0.35f, 0.12f, 0.45f, 3.2f, 9, 5);
    }

    // three turns for the puffs' lumps, so no two together catch the light alike
    private static final float[][] LUMP = {{0.8f, 0f, 0.6f, 0f, 1f, 0f, -0.6f, 0f, 0.8f}, {0.6f, -0.8f, 0f, 0.8f, 0.6f, 0f, 0f, 0f, 1f}, {1f, 0f, 0f, 0f, 0.8f, -0.6f, 0f, 0.6f, 0.8f}};

    /**
     * A column of smoke from (x, y, z): so many puffs one after another up it, each three lumps
     * tumbling round one another, spreading from r0 to r1 as it climbs so high, leaning off with the
     * wind from the sea, dark at its foot, paler and thinner at its head. Worked out from the time
     * alone.
     */
    static void smoke(DrawList d, float time, float x, float y, float z, float r0, float r1, float high, int n, int salt) {
        float life = 3f + high * 0.16f;
        for (int k = 0; k < n; k++) {
            float u = (time / life + k / (float) n) % 1f;
            float up = high * (0.65f * u + 0.35f * u * (2f - u)), wide = r0 + (r1 - r0) * (float) Math.sqrt(u);
            float shown = Math.min(1f, u * 9f) * Math.min(1f, (1f - u) * 2.6f);
            float cx = x + high * 0.30f * u * u + (float) Math.sin(k * 2.399f + salt) * wide * 0.3f, cz = z + high * 0.22f * u * u + (float) Math.cos(k * 2.399f + salt) * wide * 0.3f;
            for (int q = 0; q < 3; q++) {
                // (a lump of its own size and place, the same each time it comes round, turning slowly)
                float own = ((k * 7 + q * 5 + salt) % 11) / 10f, a = q * 2.094f + k * 1.7f + time * (0.25f + 0.2f * own) * (k % 2 == 0 ? 1f : -1f);
                float r = wide * (0.42f + 0.26f * own) * shown;
                if (r < 0.03f) continue;
                float off = wide * (0.55f - 0.15f * own);
                d.ellipsoid(cx + (float) Math.sin(a) * off, y + up + ((k + q * 2) % 5 - 2) * wide * 0.13f, cz + (float) Math.cos(a) * off, r, r * 0.86f, r, LUMP[q],
                        Street.mix(0x322D2F, 0x94908E, Math.min(1f, u * 1.15f + own * 0.12f)), DrawList.MATTE);
            }
        }
    }
}
