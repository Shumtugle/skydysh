package com.shumtugle.skydysh;

import java.util.Random;

/**
 * The black cherry's work in the collider hall: the detector's plate, run hot, firing back what
 * the ring throws at it, particles as big as tangerines, glowing; she strikes them back at the
 * plate with her mallet, as a racket, and every one that hits it cools it; every one that gets
 * past her heats it. Cooled right down, the round is hers.
 *
 * Between her and the plate, in the ring's middle, something bends their paths, a round each, as
 * the tables of the other game do: the black hole, drifting, pulling them toward it harder the
 * nearer they pass and keeping what crosses its horizon (the grid of light on the floor falls
 * toward it like a funnel); the cloud chamber's field, turning the red ones one way and the blue
 * the other, their trails of mist showing the curve (its coils either side); the nucleus, pushing
 * them away, a straight one thrown back the way it came (the grid pressed up into a knot under
 * it). Three rounds; the reactor is cool then.
 *
 * Everything moves in one level plane at a strike's height over the floor.
 */
final class Volley {
    static final int HOLE = 0, CHAMBER = 1, NUCLEUS = 2, ROUNDS = 3;
    // the plate: its middle along, how wide (half), how high; where she stands to play; how far
    // past her a particle is lost
    // (laid across the hall's front, clear of the ring and its detector: she plays from its left,
    // the plate stands by its right-hand wall; "along" is the hall's x, "across" its z; px is a
    // particle's place across, pz along)
    static final float ACROSS = Collider.HZ - 14f, MID = Collider.HX + 3f;
    static final float PLATE_Z = Collider.HX + 14f, PLATE_HALF = 4.5f, PLATE_TOP = 4.2f;
    static final float BASE_Z = Collider.HX - 9f, PAST = 3f, SIDE = 7f;
    // the plane they fly in, over the floor; their radius
    static final float UP = 1.15f, R = 0.13f;
    // fired: so fast (more each round), one every so often, at most so many at once; struck back so fast
    static final float FIRE_SPEED = 9f, FIRE_MORE = 1.2f, FIRE_EVERY = 1.9f, BACK_SPEED = 15f;
    static final int MOST = 2;
    // the plate's heat: at the start, a hit cools it by, one past her heats it by, too hot at
    static final float HEAT_FROM = 100f, COOLS = 14f, HEATS = 10f, TOO_HOT = 150f;
    // a strike reaches so far
    static final float REACH = 2.6f;
    // the hole: how hard it pulls, softened near its middle, no pull beyond, its horizon
    static final float HOLE_PULL = 70f, HOLE_SOFT = 1.2f, HOLE_REACH = 13f, HORIZON = 0.55f;
    // the chamber's field: turning so fast at its middle, so wide along
    static final float FIELD = 0.5f, FIELD_WIDE = 5.5f;
    // the nucleus: how hard it pushes, softened, no push beyond
    static final float PUSH = 95f, PUSH_SOFT = 0.6f, PUSH_REACH = 11f;
    /** A particle flying so long is spent (one caught circling in a field). */
    static final float LIFE = 7f;
    // each trail: so many points kept
    static final int TRAIL = 14;
    /** The floor's grid of light hangs so high over it. */
    static final float GRID_UP = 0.6f;

    int round;
    float heat = HEAT_FROM, clock, roundClock;
    private float fireIn = 1.2f;
    private final Random rnd = new Random(0xC0FFEEL);
    // the particles: where, how fast, its charge (in the chamber), struck back (going to the plate), alive
    final float[] px = new float[MOST + 2], pz = new float[MOST + 2], vx = new float[MOST + 2], vz = new float[MOST + 2], charge = new float[MOST + 2];
    final boolean[] back = new boolean[MOST + 2], live = new boolean[MOST + 2];
    private final float[] age = new float[MOST + 2];
    /** How many she has struck back, all told. */
    int struck;
    private final float[][] tx = new float[MOST + 2][TRAIL], tz = new float[MOST + 2][TRAIL];
    private final int[] tn = new int[MOST + 2];
    /** The plate's last flash (a hit) and its colour's share of blue (cooled). */
    float flash;

    // what happened in a step: nothing; one struck the plate; one got past her; one swallowed; the
    // round won; the plate too hot (the round again)
    static final int NONE = 0, COOLED = 1, PASSED = 2, GONE = 3, ROUND_WON = 4, OVERHEAT = 5;

    /** Where the thing in the middle is at time t: x. */
    float midX(float t) {
        if (round == HOLE) return ACROSS + 4.5f * (float) Math.sin(t * 0.45f);
        if (round == NUCLEUS) return ACROSS + 3.2f * (float) Math.sin(t * 0.33f + 0.7f);
        return ACROSS;
    }

    /** z. */
    float midZ(float t) {
        if (round == HOLE) return MID + 2.2f * (float) Math.sin(t * 0.31f + 1f);
        return MID;
    }

    /** A step: the particles moved by the round's law, fired, lost, struck home. */
    int update(float dt) {
        clock += dt;
        roundClock += dt;
        flash = Math.max(0f, flash - dt * 2f);
        int out = NONE;
        fireIn -= dt;
        if (fireIn <= 0f && count() < MOST) {
            fire();
            fireIn = FIRE_EVERY * (0.8f + 0.4f * rnd.nextFloat()) - round * 0.15f;
        }
        float mx = midX(roundClock), mz = midZ(roundClock);
        for (int k = 0; k < live.length; k++) {
            if (!live[k]) continue;
            if ((age[k] += dt) > LIFE) {
                live[k] = false;
                continue;
            }
            // the law of the round, in small steps
            int n = 4;
            float h = dt / n;
            for (int s = 0; s < n && live[k]; s++) {
                if (round == HOLE) {
                    float dx = mx - px[k], dz = mz - pz[k], r2 = dx * dx + dz * dz;
                    if (r2 < HORIZON * HORIZON) {
                        live[k] = false;
                        out = GONE;
                        break;
                    }
                    if (r2 < HOLE_REACH * HOLE_REACH) {
                        float a = HOLE_PULL / (r2 + HOLE_SOFT) * h / (float) Math.sqrt(r2 + 1e-4f);
                        vx[k] += dx * a;
                        vz[k] += dz * a;
                    }
                } else if (round == CHAMBER) {
                    float d = (pz[k] - MID) / FIELD_WIDE;
                    float kk = FIELD * (float) Math.exp(-d * d) * charge[k] * h;
                    float ox = vx[k], oz = vz[k];
                    vx[k] = ox - kk * oz;
                    vz[k] = oz + kk * ox;
                } else {
                    float dx = px[k] - mx, dz = pz[k] - mz, r2 = dx * dx + dz * dz;
                    if (r2 < PUSH_REACH * PUSH_REACH) {
                        float a = PUSH / (r2 + PUSH_SOFT) * h / (float) Math.sqrt(r2 + 1e-4f);
                        vx[k] += dx * a;
                        vz[k] += dz * a;
                    }
                }
                px[k] += vx[k] * h;
                pz[k] += vz[k] * h;
            }
            if (!live[k]) continue;
            // the trail
            int t = tn[k] % TRAIL;
            tx[k][t] = px[k];
            tz[k][t] = pz[k];
            tn[k]++;
            // out by the hall's sides: gone
            if (Math.abs(px[k] - ACROSS) > SIDE) {
                live[k] = false;
                continue;
            }
            // at the plate: struck back ones cool it; any other turned back there is gone
            if (pz[k] > PLATE_Z - 0.3f) {
                live[k] = false;
                if (Math.abs(px[k] - ACROSS) < PLATE_HALF && back[k]) {
                    heat -= COOLS;
                    flash = 1f;
                    out = COOLED;
                }
                continue;
            }
            // past her: it heats the plate
            if (pz[k] < BASE_Z - PAST) {
                live[k] = false;
                heat += HEATS;
                out = PASSED;
            }
        }
        if (heat <= 0f) {
            heat = 0f;
            clearAll();
            return ROUND_WON;
        }
        if (heat >= TOO_HOT) {
            heat = HEAT_FROM;
            clearAll();
            fireIn = 2.5f;
            return OVERHEAT;
        }
        return out;
    }

    /** The next round: the plate hot again, a new law between. */
    void next() {
        round++;
        heat = HEAT_FROM;
        roundClock = 0f;
        fireIn = 2.5f;
        clearAll();
    }

    private void clearAll() {
        for (int k = 0; k < live.length; k++) live[k] = false;
    }

    int count() {
        int n = 0;
        for (boolean b : live) if (b) n++;
        return n;
    }

    /** One fired from the plate at her side of the hall. */
    private void fire() {
        int k = 0;
        while (k < live.length && live[k]) k++;
        if (k == live.length) return;
        float sx = ACROSS + (rnd.nextFloat() - 0.5f) * 7f, sz = PLATE_Z - 0.5f;
        float ax = ACROSS + (rnd.nextFloat() - 0.5f) * 8f, az = BASE_Z;
        float dx = ax - sx, dz = az - sz, d = (float) Math.sqrt(dx * dx + dz * dz), v = FIRE_SPEED + FIRE_MORE * round;
        px[k] = sx;
        pz[k] = sz;
        vx[k] = dx / d * v;
        vz[k] = dz / d * v;
        charge[k] = round == CHAMBER ? (rnd.nextBoolean() ? 1f : -1f) : 0f;
        back[k] = false;
        live[k] = true;
        age[k] = 0f;
        tn[k] = 0;
    }

    /**
     * A blow of the mallet from (x, z): the nearest coming at her within reach is struck back at the
     * plate, the more to the side the further out of her line it was struck. Its number, or -1.
     */
    int swing(float wx, float wz) {
        float x = wz, z = wx;
        int best = -1;
        float bd = REACH * REACH;
        for (int k = 0; k < live.length; k++) {
            if (!live[k] || back[k]) continue;
            float dx = px[k] - x, dz = pz[k] - z, dd = dx * dx + dz * dz;
            if (dd < bd) {
                bd = dd;
                best = k;
            }
        }
        if (best < 0) return -1;
        float aim = ACROSS + Math.max(-PLATE_HALF, Math.min(PLATE_HALF, (px[best] - x) * 2.5f + (px[best] - ACROSS) * 0.3f));
        float dx = aim - px[best], dz = PLATE_Z - pz[best], d = (float) Math.sqrt(dx * dx + dz * dz);
        vx[best] = dx / d * BACK_SPEED;
        vz[best] = dz / d * BACK_SPEED;
        back[best] = true;
        age[best] = 0f;
        struck++;
        return best;
    }

    /** The nearest one coming at her: its place into out (x, z); false if none. */
    boolean nearest(float wx, float wz, float[] out) {
        float x = wz, z = wx;
        int best = -1;
        float bd = Float.MAX_VALUE;
        for (int k = 0; k < live.length; k++) {
            if (!live[k] || back[k]) continue;
            float dx = px[k] - x, dz = pz[k] - z, dd = dx * dx + dz * dz;
            if (dd < bd) {
                bd = dd;
                best = k;
            }
        }
        if (best < 0) return false;
        out[0] = pz[best];
        out[1] = px[best];
        return true;
    }

    // ---- the look ----

    private static final float[] ROUND_FRAME = {1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f};

    // drawn in the court's own terms (across, up, along) and laid into the hall's (along is its x, across its z)
    private static void box(DrawList d, float c, float y, float a, float hc, float hy, float ha, float[] rot, int color, int mat) {
        d.box(a, y, c, ha, hy, hc, rot, color, mat);
    }

    private static void ball(DrawList d, float c, float y, float a, float hc, float hy, float ha, float[] rot, int color, int mat) {
        d.ellipsoid(a, y, c, ha, hy, hc, rot, color, mat);
    }

    /** All of it, the floor at f. */
    void draw(DrawList d, float f, float time) {
        float y = f + UP;
        // the plate: steel round a face hot orange cooling to blue, a grid on it, a flash at a hit
        float cool = 1f - Math.max(0f, Math.min(1f, heat / HEAT_FROM));
        int face = Street.mix(Street.mix(0xFF5A1E, 0x3A9CFF, cool), 0xFFFFFF, flash * 0.6f);
        box(d, ACROSS, f + PLATE_TOP * 0.5f, PLATE_Z + 0.25f, PLATE_HALF + 0.3f, PLATE_TOP * 0.5f + 0.15f, 0.2f, null, 0x4A5058, DrawList.POLISHED);
        box(d, ACROSS, f + PLATE_TOP * 0.5f + 0.1f, PLATE_Z, PLATE_HALF, PLATE_TOP * 0.5f, 0.06f, null, face, DrawList.GLOW);
        for (int k = -4; k <= 4; k++)
            box(d, ACROSS + k * PLATE_HALF / 4.5f, f + PLATE_TOP * 0.5f + 0.1f, PLATE_Z - 0.07f, 0.02f, PLATE_TOP * 0.5f, 0.01f, null, 0x2A2E34, DrawList.PLAIN);
        for (int k = 1; k < 5; k++)
            box(d, ACROSS, f + 0.1f + k * PLATE_TOP / 5f, PLATE_Z - 0.07f, PLATE_HALF, 0.02f, 0.01f, null, 0x2A2E34, DrawList.PLAIN);
        // the floor's grid of light: falling into a funnel under the hole, pressed up into a knot under the nucleus
        float mx = midX(roundClock), mz = midZ(roundClock);
        for (int i = -9; i <= 9; i++)
            for (int j = -10; j <= 10; j++) {
                float gx = ACROSS + i * 1.3f, gz = MID + j * 1.3f;
                float dx = gx - mx, dz = gz - mz, r2 = dx * dx + dz * dz;
                // the grid hangs a little over the floor: room for the funnel to fall, the knot to rise
                float lift = round == HOLE ? -GRID_UP * 0.95f / (1f + r2 / 6f) : round == NUCLEUS ? 1.1f / (1f + r2 / 3f) : 0f;
                int col = round == CHAMBER ? 0x3A6A8A : 0x2FB8C8;
                box(d, gx, f + GRID_UP + lift, gz, 0.05f, 0.02f, 0.05f, null, col, DrawList.GLOW);
            }
        if (round == HOLE) hole(d, mx, y, mz, time);
        else if (round == CHAMBER) coils(d, f, time);
        else nucleus(d, mx, y, mz, time);
        // the particles and their trails
        for (int k = 0; k < live.length; k++) {
            if (!live[k]) continue;
            int col = charge[k] > 0f ? 0xFF5A48 : charge[k] < 0f ? 0x4A9AFF : 0xFFA02A;
            ball(d, px[k], y, pz[k], R, R, R, ROUND_FRAME, back[k] ? Street.mix(col, 0xFFFFFF, 0.35f) : col, DrawList.GLOW);
            int n = Math.min(tn[k], TRAIL);
            for (int q = 1; q < n; q++) {
                int t = (tn[k] - 1 - q) % TRAIL;
                float s = R * (1f - q / (float) TRAIL) * (round == CHAMBER ? 0.9f : 0.6f);
                int tc = round == CHAMBER ? 0xDDE6F0 : col;
                box(d, tx[k][t], y, tz[k][t], s, s, s, null, tc, DrawList.GLOW);
            }
        }
    }

    /** The hole: black, a disc of light round it turning, a thin ring of light close round its edge. */
    private static void hole(DrawList d, float x, float y, float z, float time) {
        ball(d, x, y, z, 0.5f, 0.5f, 0.5f, ROUND_FRAME, 0x050507, DrawList.PLAIN);
        for (int k = 0; k < 28; k++) {
            float a = k * 6.2832f / 28f + time * 1.4f, r = 0.95f + 0.25f * (k % 2);
            float tilt = 0.35f;
            float bx = x + (float) Math.cos(a) * r, bz = z + (float) Math.sin(a) * r, by = y + (float) Math.sin(a) * r * tilt * 0.4f;
            int col = Street.mix(0xFFD27A, 0xFF6A2A, (k % 4) / 3f);
            box(d, bx, by, bz, 0.13f, 0.03f, 0.13f, null, col, DrawList.GLOW);
        }
        for (int k = 0; k < 20; k++) {
            float a = k * 6.2832f / 20f;
            box(d, x + (float) Math.cos(a) * 0.56f, y + (float) Math.sin(a) * 0.56f, z, 0.04f, 0.04f, 0.02f, null, 0xFFF0D0, DrawList.GLOW);
        }
    }

    /** The chamber's coils: a great ring either side of the field, copper, lit at its rim. */
    private static void coils(DrawList d, float f, float time) {
        for (int e = -1; e <= 1; e += 2) {
            float cx = ACROSS + e * 7.4f, cz = MID, cy = f + 2.6f;
            for (int k = 0; k < 24; k++) {
                float a = k * 6.2832f / 24f;
                box(d, cx, cy + (float) Math.sin(a) * 2.2f, cz + (float) Math.cos(a) * 2.2f, 0.25f, 0.3f, 0.3f, null, 0xB8743A, DrawList.POLISHED);
            }
            box(d, cx, cy, cz, 0.05f, 1.6f, 1.6f, null, 0x7FD8FF, DrawList.GLASS);
        }
    }

    /** The nucleus: a knot of red and grey balls, pulsing. */
    private static void nucleus(DrawList d, float x, float y, float z, float time) {
        float s = 1f + 0.06f * (float) Math.sin(time * 5f);
        for (int k = 0; k < 9; k++) {
            float a = k * 2.39996f, r = 0.32f * (float) Math.sqrt(k / 9f) * s;
            float bx = x + (float) Math.cos(a) * r, bz = z + (float) Math.sin(a) * r, by = y + ((k % 3) - 1) * 0.2f * s;
            ball(d, bx, by, bz, 0.2f, 0.2f, 0.2f, ROUND_FRAME, k % 2 == 0 ? 0xE0503A : 0xB8BEC4, k % 2 == 0 ? DrawList.GLOW : DrawList.POLISHED);
        }
    }
}
