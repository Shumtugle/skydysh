package com.shumtugle.skydysh;

/**
 * The night motocross of the brums' moto club: an episode of its own, a way across the island at
 * night in legs, the navigator leading from one to the next. From home in the pickup out of the
 * garage, by the road out through the pass to the village, where the club's scooter waits for her
 * on the square with two of its brums; on it, the club (see Club): in at its gate, up onto the
 * start mound, a lap of its track by its turns and the loop to the finish line; down the trail
 * over the ridge and the canal, through the town to the round tower, up in its lift, off its roof
 * on the parachute against the moon, and home into the garage.
 *
 * While it is on (up), what it lays down is ground (see City.ground) and drawn; off, it is gone.
 * Fallen into the canal, she is put back on the way she came.
 */
final class Course {
    private Course() {}

    /** The test is on. */
    static boolean up;

    /** What it lays down: from (x0, y0, z0) to (x1, y1, z1), so wide (half); none yet. */
    static final float[][] BOARDS = {};

    // the footbridge's stairs: their feet, north of the landings over the street's end, either side
    static final float FOOT_Z = Canal.FOOT_J * City.CELL + Canal.LAND + Canal.STEPS * Canal.TREAD + 1.2f;
    static final float FOOT_EAST = Canal.X_W + Canal.STAIR_OFF, FOOT_WEST = Canal.X_W - Canal.STAIR_OFF;
    static final float DECK_Z = Canal.FOOT_J * City.CELL, DECK_Y = Canal.STEPS * Canal.RISE;

    /**
     * The club's scooter waiting for her on the village square: so far in from the square's edge
     * where the road to the club leaves it, facing out along that road; its two brums beside it,
     * so far either side, so far back.
     */
    static final float WAIT_IN = 5f, WAIT_ASIDE = 1.8f, WAIT_BACK = 1.2f;

    static float waitX() {
        return City.villageX() + (float) Math.sin(Club.ROAD_BEARING) * (City.SQUARE_HALF - WAIT_IN);
    }

    static float waitZ() {
        return City.VILLAGE_Z + (float) Math.cos(Club.ROAD_BEARING) * (City.SQUARE_HALF - WAIT_IN);
    }

    /**
     * The legs in order: their places (x, y, z), how near counts, and how (0 on the ground there, 2
     * up on the start mound, 3 anywhere on the track so near, 4 round the loop, 5 over the canal, 6
     * off the roof on the parachute, 7 on the club's scooter, 8 in home's garage).
     */
    static final float[][] LEGS = {
        {waitX(), 0f, waitZ(), 3f, 7f},
        {Club.CX + Club.GATE_U, 0f, Club.CZ - Club.HZ + 1f, 6f, 0f},
        {Club.CX + Club.LEAD[2][0], Club.MOUND, Club.CZ + Club.LEAD[2][1], 3.5f, 2f},
        {Club.CX + Club.LAP[3][0], 0f, Club.CZ + Club.LAP[3][1], Club.W + 2.5f, 3f},
        {Club.CX + Club.LOOP_U, Club.LOOP_R * 2f, Club.CZ + Club.LOOP_V, 0f, 4f},
        {Club.CX + Club.LAP[6][0], 0f, Club.CZ + Club.LAP[6][1], Club.W + 2.5f, 3f},
        {Club.CX + Club.LAP[8][0], 0f, Club.CZ + Club.LAP[8][1], Club.W + 2.5f, 3f},
        {Club.CX + Club.LAP[10][0], 0f, Club.CZ + Club.LAP[10][1], Club.W + 2.5f, 3f},
        {Club.CX + Club.LAP[0][0], 0f, Club.CZ + Club.LAP[0][1], Club.W + 2.5f, 3f},
        {Trail.WAY[1][0], 0f, Trail.WAY[1][1], 9f, 3f},
        {Trail.WAY[4][0], 0f, City.ridgeMid(Trail.WAY[4][0]), 7f, 3f},
        {Trail.WAY[7][0], 0f, Trail.WAY[7][1] + 30f, 8f, 3f},
        {Trail.JUMP_X, 0f, Trail.LAND_FOOT, 6f, 5f},
        {Tower.DOOR_X - 3f, 0f, Tower.CAGE_Z, 6f, 0f},
        {Tower.CX, Tower.ROOF, Tower.CZ, Tower.R, 2f},
        {Tower.KICK_X1, Tower.ROOF + Tower.KICK_HIGH, Tower.CZ, 0f, 6f},
        {City.GARAGE_SCOOTER_X, 0f, City.GARAGE_Z0 + City.GARAGE_DEEP * 0.5f, 0f, 8f},
    };
    /** The legs: the village (on the club's scooter); the club's gate, its start, the lap's turns, the loop, the finish; the trail, the town, home. */
    static final int VILLAGE = 0, CLUB = 1, START = 2, FIRST_TURN = 3, LOOP = 4, FINISH = 8,
            TRAIL = 9, RIDGE = 10, GROVE = 11, OVER_CANAL = 12, TOWER = 13, ROOF = 14, GLIDE = 15, HOME = 16;
    /** Off the roof on the parachute this time, down in home's street. */
    static boolean glided;
    /** Round the loop this time, over its top. */
    static boolean looped;

    /** Whether (x, y, z) is through leg k. */
    static boolean through(int k, float x, float y, float z) {
        float[] g = LEGS[k];
        // on the club's scooter: seen to by the world, which knows what she rides
        if (g[4] == 7f) return false;
        // into home's garage
        if (g[4] == 8f) return x > City.GARAGE_X0 && x < City.GARAGE_X1 && z > City.GARAGE_Z0 && z < City.GARAGE_Z1 - 0.5f && y < 3f;
        float dx = x - g[0], dz = z - g[2];
        if (g[4] == 2f) return dx * dx + dz * dz < g[3] * g[3] && y > g[1] - 0.8f;
        if (g[4] == 3f) return dx * dx + dz * dz < g[3] * g[3];
        if (g[4] == 4f) return looped;
        if (g[4] == 6f) return glided;
        // over the canal: down on the landing or past it, on the south side
        if (g[4] == 5f) return Math.abs(x - g[0]) < g[3] && z < Trail.LAND_TOP - 1f && z > Trail.LAND_FOOT - 25f && y < Trail.LAND_HIGH + 0.3f;
        return dx * dx + dz * dz < g[3] * g[3] && y < 3f;
    }

    /**
     * For the stand's rider: where to steer now on leg k from (x, y, z), into out (x, z), and how
     * much throttle: the leg's place, or the way to it.
     */
    static void steer(int k, float x, float y, float z, float[] out) {
        out[0] = LEGS[Math.min(k, LEGS.length - 1)][0];
        out[1] = LEGS[Math.min(k, LEGS.length - 1)][2];
        out[2] = 1f;
        if (k == VILLAGE) {
            // to the club's scooter, slowing near it
            if (Math.hypot(x - out[0], z - out[1]) < 25f) out[2] = 0.3f;
        } else if (k == CLUB) {
            // out of the square on its west side, down the road to the gate
            float ax = Club.roadAX(), az = Club.roadAZ();
            if (!Club.onRoad(x, z, 1f) && Math.hypot(x - ax, z - az) > 4f) {
                out[0] = ax;
                out[1] = az;
            }
        } else if (k == START) {
            // in at the gate and clear of its post, then round to the mound's back, up it and over its top along the lead
            float bu = Club.CX + Club.LEAD[0][0], bv = Club.CZ + Club.LEAD[0][1], gx = Club.CX + Club.GATE_U, gz = Club.CZ + Club.FENCE_V;
            boolean on = Math.abs(x - bu) < Club.W && z > bv - 1f;
            if (z < gz + 4f && x > gx - Club.GATE_HALF - 2f) {
                out[0] = gx;
                out[1] = gz + 7f;
            } else if (!on && Math.hypot(x - bu, z - (bv - 1.5f)) > 2.5f) {
                out[0] = bu;
                out[1] = bv - 1.5f;
            } else Club.leadAhead(x, z, 6f, out);
            out[2] = 0.6f;
        } else if (k == LOOP) {
            // down the lane's near side to the loop's foot, flat out
            float lu = Club.CX + Club.LOOP_U, lv = Club.CZ + Club.loopV(0f);
            if (x < lu - 30f || x > lu + 1f) Club.ahead(x, z, 9f, out);
            else {
                out[0] = lu + 6f;
                out[1] = lv;
            }
            out[2] = 1f;
        } else if (k == TOWER && z > City.EDGE_J * City.CELL + 8f) {
            // off the landing down the rest of the trail to the town's street
            Trail.ahead(x, z, 9f, out);
            out[2] = 0.8f;
        } else if (k == TOWER || k == ROOF && y < Tower.ROOF - 1f) {
            // along the street to the doorway, then straight in, east, along the carpet onto the platform
            float mx = Tower.DOOR_X - 7f;
            if (Math.abs(z - Tower.CAGE_Z) > 1f && x < Tower.DOOR_X && Math.hypot(x - mx, z - Tower.CAGE_Z) > 2f) {
                out[0] = mx;
                out[1] = Tower.CAGE_Z;
                out[2] = 0.5f;
            } else {
                out[0] = Tower.CAGE_X1;
                out[1] = Tower.CAGE_Z;
                out[2] = 0.35f;
            }
        } else if (k == ROOF || k == GLIDE) {
            // across the roof to the kicker, flat out
            out[0] = Tower.KICK_X1 + 5f;
            out[1] = Tower.CZ;
            out[2] = y > Tower.ROOF - 1f ? 1f : 0f;
        } else if (k == HOME) {
            // the way into the garage: the forecourt's gap, the path east of the house, round
            // into the garage's door from the garden; the point after the nearest one
            float[][] w = HOME_WAY;
            int near = 0;
            float best = Float.MAX_VALUE;
            for (int a = 0; a < w.length; a++) {
                float d = (float) Math.hypot(x - w[a][0], z - w[a][1]);
                if (d < best) {
                    best = d;
                    near = a;
                }
            }
            int next = Math.min(w.length - 1, best < 3f || near == 0 ? near + 1 : near);
            out[0] = w[Math.min(w.length - 1, next)][0];
            out[1] = w[Math.min(w.length - 1, next)][1];
            out[2] = 0.35f;
        } else if (k >= TRAIL) {
            // out of the club's field into the yard and through its gate, then down the trail
            float gx = Club.CX + Club.GATE_U, gz = Club.CZ - Club.HZ + 1f;
            if (Club.near(x, z, 0f) && z > gz + 2f) {
                if (z > Club.CZ + Club.YARD_V - 2f) {
                    out[0] = gx;
                    out[1] = Club.CZ + Club.YARD_V - 8f;
                } else {
                    out[0] = gx;
                    out[1] = gz - 6f;
                }
                out[2] = 0.6f;
            } else {
                Trail.ahead(x, z, 9f, out);
                out[2] = 1f;
            }
        } else if (k >= FIRST_TURN && k <= FINISH) {
            // down the lead first, then along the lap
            float lu = Club.CX + Club.LEAD[3][0], lv = Club.CZ + Club.LEAD[3][1];
            if (k == FIRST_TURN && z < Club.CZ + Club.LEAD[5][1] && x < Club.CX + Club.LEAD[5][0] + 3f && z > lv - 30f) Club.leadAhead(x, z, 7f, out);
            else Club.ahead(x, z, 9f, out);
            out[2] = 0.85f;
        }
    }

    /** For the stand's rider: the way from home's street into the garage. */
    static final float[][] HOME_WAY = {
        {City.HOME_DOOR_X, City.HOME_J * City.CELL - 3f},
        {City.HOME_DOOR_X, City.HOME_DOOR_Z - 2.5f},
        {City.GARAGE_X1 + 3.6f, City.HOME_DOOR_Z - 2f},
        {City.GARAGE_X1 + 3.6f, City.GARAGE_Z1 + 3.8f},
        {City.GARAGE_SCOOTER_X, City.GARAGE_Z1 + 3.8f},
        {City.GARAGE_SCOOTER_X, City.GARAGE_Z0 + 3f},
    };

    /** Where she is put back after a fall into the canal, (x, z): on the way she came. */
    static void back(int leg, float[] out) {
        // short of the canal on the trail: back up it, before the lights, to come at the kicker again
        if (leg >= GROVE && leg <= OVER_CANAL) {
            out[0] = Trail.JUMP_X;
            out[1] = Trail.KICK_FOOT + Trail.LIGHTS_BEFORE + 30f;
            return;
        }
        // on the way home from the parachute: in home's street
        if (leg >= GLIDE) {
            out[0] = City.HOME_DOOR_X;
            out[1] = City.HOME_DOOR_Z - 9f;
            return;
        }
        // else at the last place passed
        float[] g = LEGS[Math.max(0, Math.min(LEGS.length - 1, leg - 1))];
        out[0] = g[0];
        out[1] = g[2];
    }

    /** The heading back: up the stair, south; on the trail, south too. */
    static final float BACK_H = (float) Math.PI;

    /**
     * The eye for the leap against the moon (for the parachute to come): aside of her way, a
     * little under her, looking across her path and up a little; the moon behind her, filling half
     * the sky.
     */
    static float LEAP_EYE_X = 322f, LEAP_EYE_Y = 17f, LEAP_EYE_Z = 355f, LEAP_EYE_YAW = (float) (-Math.PI / 2), LEAP_EYE_PITCH = 0.17f;
    static final float MOON_FAR = 140f, MOON_R = 22f, LEAP_LENS = 2.4f;
    static final int MOON = 0xF6F8FF;
    private static final float[] ROUND = {1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f};

    /**
     * The moon for the leap: a great pale disc behind her path as the eye sees it, clean, so that
     * she crosses it as a shape; coming in as the leap does (k), so it is not there before or after.
     */
    static void moon(DrawList d, float k) {
        float dx = (float) Math.sin(LEAP_EYE_YAW) * (float) Math.cos(LEAP_EYE_PITCH), dy = (float) Math.sin(LEAP_EYE_PITCH),
                dz = (float) Math.cos(LEAP_EYE_YAW) * (float) Math.cos(LEAP_EYE_PITCH);
        float cx = LEAP_EYE_X + dx * MOON_FAR, cy = LEAP_EYE_Y + dy * MOON_FAR, cz = LEAP_EYE_Z + dz * MOON_FAR;
        float r = MOON_R * (0.6f + 0.4f * k);
        // its thin side toward the eye
        float sy = (float) Math.sin(LEAP_EYE_YAW), cyw = (float) Math.cos(LEAP_EYE_YAW);
        float[] face = {sy, 0f, -cyw, 0f, 1f, 0f, cyw, 0f, sy};
        d.ellipsoid(cx, cy, cz, r * 0.05f, r, r, face, Street.mix(0x1C2638, MOON, k), DrawList.GLOW);
    }

    /** The highest board under (x, z) no higher than feet + reach, or below (none: below). */
    static float ground(float x, float z, float feet, float reach, float below) {
        float g = below;
        for (float[] b : BOARDS) {
            float dx = b[3] - b[0], dz = b[5] - b[2], len2 = dx * dx + dz * dz;
            float t = ((x - b[0]) * dx + (z - b[2]) * dz) / len2;
            if (t < 0f || t > 1f) continue;
            float px = b[0] + dx * t - x, pz = b[2] + dz * t - z;
            if (px * px + pz * pz > b[6] * b[6]) continue;
            float y = b[1] + (b[4] - b[1]) * t + 0.08f;
            if (y > g && y <= feet + reach) g = y;
        }
        return g;
    }

    private static final float[] frame = new float[9];

    /**
     * The boards: planks of pale wood, a line of amber lights along each edge (at night they show
     * the way), trestles of dark timber down to whatever is under them every few meters.
     */
    // ---- the fireflies: the way from the village square to the canal's kicker shown by little
    // lights hovering over it, a stretch of it ahead of her ----

    /** A firefly every so far along the way; so many shown ahead of her; she so far off the way is off it. */
    static final float FLY_EVERY = 3.4f, OFF_WAY = 14f;
    static final int FLY_AHEAD = 22;
    /** The way's fireflies (x, y, z each) and the leg each is on; how many. */
    static float[] fly = new float[0];
    static int[] flyLeg = new int[0];
    static int flyN;

    /**
     * The way laid out once: a rider of its own let go from the club's scooter on the square,
     * steered leg by leg as the stand's rider is a metre at a time (the loop taken as gone round),
     * a firefly left every so far, till it is over the canal's kicker.
     */
    static void plan(City city) {
        float[] pts = new float[3 * 1200], out = new float[3];
        int[] legs = new int[1200];
        int n = 0, k = CLUB;
        float x = waitX(), z = waitZ(), y = city.ground(x, z), since = 0f;
        for (int i = 0; i < 9000 && n < legs.length; i++) {
            // the start: up the mound's back along the lead, over its top, down its front into the lap
            if (k == START) {
                for (int q = 1; q < Club.LEAD.length && n < legs.length; q++) {
                    float ax = Club.CX + Club.LEAD[q - 1][0], az = Club.CZ + Club.LEAD[q - 1][1];
                    float bx = Club.CX + Club.LEAD[q][0], bz = Club.CZ + Club.LEAD[q][1], len = (float) Math.hypot(bx - ax, bz - az);
                    for (float t = 0f; t < len && n < legs.length; t += 1f) {
                        x = ax + (bx - ax) * t / len;
                        z = az + (bz - az) * t / len;
                        if ((since += 1f) >= FLY_EVERY) {
                            since = 0f;
                            pts[n * 3] = x;
                            pts[n * 3 + 1] = city.ground(x, z);
                            pts[n * 3 + 2] = z;
                            legs[n++] = q <= 2 ? START : FIRST_TURN;
                        }
                    }
                }
                x = Club.CX + Club.LEAD[Club.LEAD.length - 1][0];
                z = Club.CZ + Club.LEAD[Club.LEAD.length - 1][1];
                y = city.ground(x, z);
                k = FIRST_TURN;
                continue;
            }
            steer(k, x, y, z, out);
            float dx = out[0] - x, dz = out[1] - z, l = (float) Math.hypot(dx, dz);
            if (l < 0.05f) {
                k++;
                continue;
            }
            float st = Math.min(1f, l);
            x += dx / l * st;
            z += dz / l * st;
            y = city.ground(x, z);
            since += st;
            // the loop: past its foot, taken as gone round
            if (k == LOOP) {
                if (x > Club.CX + Club.LOOP_U - 1f && Math.abs(z - (Club.CZ + Club.loopV(0f))) < 4f) k++;
            } else if (through(k, x, y, z)) k++;
            // over the canal's kicker: the way shown so far
            if (k >= OVER_CANAL && Math.abs(x - Trail.JUMP_X) < Trail.RAMP_HALF + 2f && z < Trail.KICK_LIP + 0.5f) break;
            if (k > OVER_CANAL) break;
            if (since >= FLY_EVERY) {
                since = 0f;
                pts[n * 3] = x;
                pts[n * 3 + 1] = y;
                pts[n * 3 + 2] = z;
                legs[n++] = k;
            }
        }
        fly = pts;
        flyLeg = legs;
        flyN = n;
    }

    /** The firefly nearest (x, z) on leg g or the next one; -1 if none. */
    static int nearestFly(int g, float x, float z) {
        int best = -1;
        float bd = Float.MAX_VALUE;
        for (int i = 0; i < flyN; i++) {
            if (flyLeg[i] < g - 1 || flyLeg[i] > g + 1) continue;
            float dx = fly[i * 3] - x, dz = fly[i * 3 + 2] - z, d2 = dx * dx + dz * dz;
            if (d2 < bd) {
                bd = d2;
                best = i;
            }
        }
        return best;
    }

    /** Whether (x, z) on leg g is off the way the fireflies show (only on the legs they show). */
    static boolean offWay(int g, float x, float z) {
        if (!up || g < CLUB || g > OVER_CANAL || flyN == 0) return false;
        int i = nearestFly(g, x, z);
        if (i < 0) return true;
        return Math.hypot(fly[i * 3] - x, fly[i * 3 + 2] - z) > OFF_WAY;
    }

    /** The fireflies ahead of her on leg g at (x, z): hovering, drifting, blinking, fainter farther on. */
    static void flies(DrawList d, float time, int g, float x, float z) {
        if (!up || g < CLUB || g > OVER_CANAL || flyN == 0) return;
        int near = nearestFly(g, x, z);
        if (near < 0) return;
        for (int i = Math.max(0, near - 1); i < Math.min(flyN, near + FLY_AHEAD); i++) {
            if (flyLeg[i] < g - 1) continue;
            float ph = i * 1.7f;
            float px = fly[i * 3] + 0.35f * (float) Math.sin(time * 0.9f + ph), pz = fly[i * 3 + 2] + 0.35f * (float) Math.cos(time * 0.7f + ph * 1.3f);
            float py = fly[i * 3 + 1] + 0.85f + 0.25f * (float) Math.sin(time * 1.6f + ph);
            float blink = 0.5f + 0.5f * (float) Math.sin(time * 3f + ph * 2.3f), far = 1f - 0.6f * Math.max(0, i - near) / (float) FLY_AHEAD;
            float s = 0.075f + 0.045f * blink;
            d.box(px, py, pz, s, s, s, null, Street.mix(0x2A3A10, 0xEAFF8C, (0.35f + 0.65f * blink) * far), DrawList.GLOW);
        }
    }

    /**
     * The club's scooter waiting for her, lit from within: a light breathing in it and round it,
     * a pool of it on the ground under it.
     */
    static void glow(DrawList d, Pickup sc, float time, float[] at) {
        float k = 0.6f + 0.4f * (float) Math.sin(time * 2.6f);
        int pale = 0xBFF4FF, deep = 0x1E5A68;
        for (int q = 0; q < 14; q++) {
            float a = q * 2f * (float) Math.PI / 14f, r = 1.35f + 0.08f * (float) Math.sin(time * 2.6f + q);
            d.box(sc.x + (float) Math.sin(a) * r, sc.y + 0.02f, sc.z + (float) Math.cos(a) * r, 0.22f, 0.01f, 0.22f, null, Street.mix(deep, pale, k * 0.8f), DrawList.GLOW);
        }
        d.box(sc.x, sc.y + 0.03f, sc.z, 0.35f, 0.01f, 0.35f, null, Street.mix(deep, pale, k), DrawList.GLOW);
        if (d.project(sc.x, sc.y + 0.7f, sc.z, at)) {
            d.halo[0] = at[0];
            d.halo[1] = at[1];
            d.halo[2] = d.focal * 1.1f / Math.max(1f, at[2]);
            d.halo[4] = at[2];
            d.halo[3] = (0.55f + 0.45f * k) * Math.max(0f, Math.min(1f, 1.3f - at[2] / 90f));
            d.halo[5] = 0.55f;
            d.halo[6] = 0.95f;
            d.halo[7] = 1f;
        }
    }

    static void draw(DrawList d, City city) {
        if (!up) return;
        for (float[] b : BOARDS) {
            float dx = b[3] - b[0], dy = b[4] - b[1], dz = b[5] - b[2];
            float flat = (float) Math.sqrt(dx * dx + dz * dz), len = (float) Math.sqrt(flat * flat + dy * dy);
            float yaw = (float) Math.atan2(dx, dz), pitch = (float) Math.atan2(dy, flat);
            float cy = (float) Math.cos(yaw), sy = (float) Math.sin(yaw), cp = (float) Math.cos(pitch), sp = (float) Math.sin(pitch);
            // x across, y up the board's face, z along it uphill (rows: world from local)
            frame[0] = cy; frame[1] = -sy * sp; frame[2] = sy * cp;
            frame[3] = 0f; frame[4] = cp; frame[5] = sp;
            frame[6] = -sy; frame[7] = -cy * sp; frame[8] = cy * cp;
            float mx = (b[0] + b[3]) * 0.5f, my = (b[1] + b[4]) * 0.5f, mz = (b[2] + b[5]) * 0.5f;
            d.box(mx, my, mz, b[6], 0.06f, len * 0.5f, frame, 0xC8A878, DrawList.WOOD);
            for (int e = -1; e <= 1; e += 2) {
                float ox = cy * e * (b[6] - 0.08f), oz = -sy * e * (b[6] - 0.08f);
                d.box(mx + ox, my + 0.09f, mz + oz, 0.04f, 0.03f, len * 0.5f, frame, 0xF6B54A, DrawList.GLOW);
            }
            // the trestles: a pair of legs every so far, from under the board to the ground
            int n = Math.max(1, (int) (flat / 5f));
            for (int k = 1; k <= n; k++) {
                float t = k / (n + 1f);
                float px = b[0] + dx * t, py = b[1] + dy * t, pz = b[2] + dz * t;
                float gy = city.ground(px, pz, py - 0.3f, 0f);
                if (py - gy < 0.6f) continue;
                for (int e = -1; e <= 1; e += 2) {
                    float lx = px + cy * e * (b[6] - 0.15f), lz = pz - sy * e * (b[6] - 0.15f);
                    d.box(lx, (py + gy) * 0.5f, lz, 0.08f, (py - gy) * 0.5f, 0.08f, null, 0x4A3A2C, DrawList.WOOD);
                }
                d.box(px, py - 0.12f, pz, b[6], 0.05f, 0.08f, null, 0x4A3A2C, DrawList.WOOD);
            }
        }
    }
}
