package com.shumtugle.skydysh;

/**
 * The moto club past the village, on the plain to its north-west: a yard of concrete on its south
 * side by the gate (the workshop under its awning, a faded sign on its roof, a van with its ramp
 * down, a rack of tyres, the compressor and its gauge, a long bench facing the track), and north of
 * it a field of worked earth with a motocross track laid on it, earth banks round three sides and a
 * cut of red clay at the far end, floodlight towers on their poles.
 *
 * The start: a mound in the yard's corner, up its back from the yard, a gate with its lights on the
 * top, down its front on pale gravel and into the lap. The lap: a straight, a wide banked turn (its
 * outer side up the berm, sand at its foot), the straight under the clay cut, a high berm, three
 * bumps (a rolling one, a short steep kicker, a table), a turn round with a puddle in its rut,
 * whoops in a row, a hollow between two rises with ruts down it, a kicker to the finish line.
 *
 * What it is made of shows by its colour: pale gravel, chocolate clay down low, hard orange earth
 * on what is raised, sand at the berms' feet, dark water in the puddles; and each slows a scooter
 * its own way (see grip). The ground of it all is worked out once into a grid of heights (see
 * build) and drawn from it in tilted tiles, the floodlights' light kept in each tile.
 */
final class Club {
    private Club() {
    }

    /** The club's middle and half sizes (x, z): across it, u = x - CX; in, v = z - CZ. */
    static final float CX = -170f, CZ = 1330f, HX = 96f, HZ = 92f;
    /** The track's half width; the yard's north edge (v); the yard's west and east ends (u). */
    static final float W = 3.6f, YARD_V = -66f, YARD_U0 = -94f, YARD_U1 = 30f;
    /** The gate in the yard's south fence (u, v), half its width. */
    static final float GATE_U = -20f, GATE_V = -HZ + 1f, GATE_HALF = 4f;

    /** What a place is made of. */
    static final int NONE = 0, GRAVEL = 1, CLAY = 2, HARD = 3, SAND = 4, PUDDLE = 5, YARD = 6, BANK = 7, CUT = 8;

    /** The lap's corners (u, v), in order round it: the finish line at the first. */
    static final float[][] LAP = {
        {-60f, -35f}, {-60f, 15f}, {-48f, 50f}, {-10f, 64f}, {35f, 63f}, {62f, 46f}, {66f, 16f},
        {60f, -42f}, {38f, -56f}, {5f, -56f}, {-30f, -53f}, {-50f, -46f},
    };
    /** The start: up the mound's back from the yard, its top, down its front, into the lap. */
    static final float[][] LEAD = {
        {-82f, -88f}, {-82f, -79f}, {-82f, -72f}, {-82f, -58f}, {-77f, -43f}, {-66f, -26f}, {-60f, -6f},
    };
    // the start mound: how high its top; along the lead, where its top begins and ends, where its front comes down
    static final float MOUND = 2.6f;

    // ---- the ground, worked out once ----
    static final float G = 1f;
    static final int NU = (int) (2 * HX / G) + 1, NV = (int) (2 * HZ / G) + 1;
    private static float[] height;
    private static byte[] made;
    // the lap and the lead in samples a metre apart: u, v, way along (u, v), s, and which leg of LAP
    private static float[] lapU, lapV, lapDU, lapDV, lapS, leadU, leadV, leadDU, leadDV, leadS;
    private static int[] lapSeg;
    private static float[] segS;
    static float lapLength;

    static boolean near(float x, float z, float more) {
        return Math.abs(x - CX) < HX + more && Math.abs(z - CZ) < HZ + more;
    }

    /**
     * The road in: from the village square's edge out between two of the houses round it (the gap
     * at this bearing from the square's middle, sine to x), on to the gate; half its width.
     */
    static final float ROAD_BEARING = 5.105f;

    static float roadAX() {
        return City.villageX() + (float) Math.sin(ROAD_BEARING) * City.SQUARE_HALF;
    }

    static float roadAZ() {
        return City.VILLAGE_Z + (float) Math.cos(ROAD_BEARING) * City.SQUARE_HALF;
    }

    static final float ROAD_HALF = 2.5f;

    /** Whether (x, z) is on the road in from the village, with so much more round it. */
    static boolean onRoad(float x, float z, float more) {
        float ax = roadAX(), az = roadAZ(), bx = CX + GATE_U, bz = CZ - HZ - 1f;
        float dx = bx - ax, dz = bz - az, l2 = dx * dx + dz * dz;
        float t = Math.max(0f, Math.min(1f, ((x - ax) * dx + (z - az) * dz) / l2));
        return (float) Math.hypot(ax + dx * t - x, az + dz * t - z) < ROAD_HALF + more;
    }

    /** The ground at (x, z): the track, its banks, the yard; 0 off it. */
    static float ground(float x, float z) {
        if (!near(x, z, 0f)) return 0f;
        ensure();
        float gu = (x - CX + HX) / G, gv = (z - CZ + HZ) / G;
        int i = Math.min(NU - 2, Math.max(0, (int) gu)), j = Math.min(NV - 2, Math.max(0, (int) gv));
        float fu = Math.max(0f, Math.min(1f, gu - i)), fv = Math.max(0f, Math.min(1f, gv - j));
        float a = height[j * NU + i], b = height[j * NU + i + 1], c = height[(j + 1) * NU + i], d = height[(j + 1) * NU + i + 1];
        return (a * (1f - fu) + b * fu) * (1f - fv) + (c * (1f - fu) + d * fu) * fv;
    }

    /** What (x, z) is made of (see NONE). */
    static int made(float x, float z) {
        if (!near(x, z, 0f)) return NONE;
        ensure();
        int i = Math.round((x - CX + HX) / G), j = Math.round((z - CZ + HZ) / G);
        if (i < 0 || j < 0 || i >= NU || j >= NV) return NONE;
        return made[j * NU + i];
    }

    /** How fast a scooter may go on what (x, z) is made of, as a share of its top. */
    static float grip(float x, float z) {
        switch (made(x, z)) {
            case CLAY: return 0.82f;
            case SAND: return 0.55f;
            case PUDDLE: return 0.7f;
            case GRAVEL: return 0.92f;
            case BANK: case CUT: return 0.6f;
            default: return 1f;
        }
    }

    private static void ensure() {
        if (height != null) return;
        build();
    }

    /** The samples of a closed (or open) way through corners, smoothed (Catmull-Rom), about a metre apart. */
    private static float[][] samples(float[][] pts, boolean closed) {
        java.util.ArrayList<float[]> out = new java.util.ArrayList<float[]>();
        int n = pts.length, segs = closed ? n : n - 1;
        float s = 0f;
        float[] prev = null;
        for (int k = 0; k < segs; k++) {
            float[] p0 = pts[closed ? (k - 1 + n) % n : Math.max(0, k - 1)], p1 = pts[k], p2 = pts[(k + 1) % n],
                    p3 = pts[closed ? (k + 2) % n : Math.min(n - 1, k + 2)];
            float len = (float) Math.hypot(p2[0] - p1[0], p2[1] - p1[1]);
            int m = Math.max(2, Math.round(len / 0.8f));
            for (int q = 0; q < m; q++) {
                float t = q / (float) m, t2 = t * t, t3 = t2 * t;
                float u = 0.5f * (2 * p1[0] + (-p0[0] + p2[0]) * t + (2 * p0[0] - 5 * p1[0] + 4 * p2[0] - p3[0]) * t2 + (-p0[0] + 3 * p1[0] - 3 * p2[0] + p3[0]) * t3);
                float v = 0.5f * (2 * p1[1] + (-p0[1] + p2[1]) * t + (2 * p0[1] - 5 * p1[1] + 4 * p2[1] - p3[1]) * t2 + (-p0[1] + 3 * p1[1] - 3 * p2[1] + p3[1]) * t3);
                if (prev != null) s += (float) Math.hypot(u - prev[0], v - prev[1]);
                prev = new float[] {u, v, s, k};
                out.add(prev);
            }
        }
        if (!closed) {
            float[] e = pts[n - 1];
            s += (float) Math.hypot(e[0] - prev[0], e[1] - prev[1]);
            out.add(new float[] {e[0], e[1], s, n - 2});
        }
        return out.toArray(new float[0][]);
    }

    // ---- the lap's shape along it: how high at a leg's metre, how far its berm rises, what it is made of ----

    /** How high the lap's middle is at so many metres along its leg k. */
    private static float lapRise(int k, float m, float len) {
        switch (k) {
            case 6: {
                // three bumps: a rolling one, a short steep kicker with a sheer lip, a table
                float h = 0f;
                if (m > 3f && m < 13f) h = 1.2f * (0.5f - 0.5f * (float) Math.cos((m - 3f) / 10f * 2f * Math.PI));
                if (m > 17f && m < 23f) h = 2.0f * (m - 17f) / 6f;
                if (m >= 23f && m < 23.8f) h = 2.0f * (1f - (m - 23f) / 0.8f);
                if (m > 29f && m < 35f) h = 2.2f * smooth((m - 29f) / 6f);
                if (m >= 35f && m <= 45f) h = 2.2f;
                if (m > 45f && m < 52f) h = 2.2f * (1f - smooth((m - 45f) / 7f));
                return h;
            }
            case 8: {
                // whoops: five low waves in a row
                if (m < 6f || m > 6f + 5f * 4.5f) return 0f;
                return 0.55f * (0.5f - 0.5f * (float) Math.cos((m - 6f) / 4.5f * 2f * Math.PI));
            }
            case 9: {
                // the hollow: up a rise, down into it, up the far rise, off it
                if (m < 2f || m > len - 2f) return 0f;
                float a = smooth((m - 2f) / 5f), b = 1f - smooth((m - 11f) / 5f), c = smooth((m - 21f) / 5f), e = 1f - smooth((m - (len - 7f)) / 5f);
                return 1.1f * Math.min(e, Math.max(Math.min(a, b), c));
            }
            case 11: {
                // the last kicker, its lip short of the line
                if (m > 1f && m < 8f) return 1.1f * (m - 1f) / 7f;
                if (m >= 8f && m < 10f) return 1.1f * (1f - (m - 8f) / 2f);
                return 0f;
            }
            default:
                return 0f;
        }
    }

    /** How high the berm on a turn's outer side rises at its leg k. */
    private static float lapBerm(int k) {
        return k == 1 || k == 2 ? 1.6f : k == 4 || k == 5 ? 2.2f : k == 7 ? 0.8f : 0f;
    }

    /** What the lap is made of at a leg's metre (raised parts aside). */
    private static int lapMade(int k, float m) {
        if (k == 0) return m < 24f ? GRAVEL : CLAY;
        if (k == 10 || k == 11) return GRAVEL;
        if (k == 3 || k == 4 || k == 5 || k == 6) return HARD;
        return CLAY;
    }

    // ---- the loop, on the straight under the clay cut ----
    /**
     * Its foot (u, v: the lane's middle under it), its radius to the deck, how far across the way
     * drifts going round (in on the lane's near side, out on its far side), the deck's half width.
     */
    static final float LOOP_U = 14f, LOOP_V = 63.5f, LOOP_R = 6f, LOOP_DRIFT = 3.2f, LOOP_DECK = 1.45f;
    /** The pull round it (lighter than a fall's), and the least speed in at its foot to come round over its top. */
    static final float LOOP_G = 8f;
    static final float LOOP_MIN = (float) Math.sqrt(5.0 * LOOP_G * LOOP_R) + 0.3f;
    /** The three lights before it: how far before its foot, how far aside of the lane. */
    static final float LIGHTS_BEFORE = 24f, LIGHTS_ASIDE = 4.6f;

    /** Across the way at so far round the loop (radians): in on the near side, out on the far. */
    static float loopV(float round) {
        return LOOP_V - LOOP_DRIFT * 0.5f + LOOP_DRIFT * round / (2f * (float) Math.PI);
    }

    /** Whether one at (x, z) heading h is at the loop's foot on its way in. */
    static boolean atLoop(float x, float z, float h) {
        float u = x - CX, v = z - CZ;
        if (u < LOOP_U - 1.2f || u > LOOP_U + 0.3f || Math.abs(v - loopV(0f)) > 1.3f) return false;
        return Math.sin(h) > 0.8f;
    }

    /** Where one is so far round the loop, in the world (x, y, z) into out. */
    static void onLoop(float round, float[] out) {
        out[0] = CX + LOOP_U + LOOP_R * (float) Math.sin(round);
        out[1] = LOOP_R * (1f - (float) Math.cos(round));
        out[2] = CZ + loopV(round);
    }

    /** The loop's middle in the world (x, y, z) into out (on the lane's middle across). */
    static void loopMiddle(float[] out) {
        out[0] = CX + LOOP_U;
        out[1] = LOOP_R;
        out[2] = CZ + LOOP_V;
    }

    /**
     * The loop's three lights before it, drawn as they are now: red above and below; the middle
     * green when the one coming has speed enough to come round, dark when not, none coming.
     */
    static void lights(DrawList d, float speed, boolean coming) {
        float x = CX + LOOP_U - LIGHTS_BEFORE, z = CZ + loopV(0f) - LIGHTS_ASIDE;
        d.box(x, 1.4f, z, 0.08f, 1.4f, 0.08f, null, 0x2A2F33, DrawList.PAINT);
        d.box(x, 2.6f, z, 0.22f, 0.55f, 0.12f, null, 0x1E2226, DrawList.PAINT);
        boolean go = coming && speed >= LOOP_MIN;
        d.box(x - 0.13f, 3.0f, z, 0.02f, 0.11f, 0.08f, null, coming ? 0xFF3A2E : 0x4A1A16, coming ? DrawList.GLOW : DrawList.PAINT);
        d.box(x - 0.13f, 2.6f, z, 0.02f, 0.11f, 0.08f, null, go ? 0x4AFF7A : 0x1E3A26, go ? DrawList.GLOW : DrawList.PAINT);
        d.box(x - 0.13f, 2.2f, z, 0.02f, 0.11f, 0.08f, null, coming ? 0xFF3A2E : 0x4A1A16, coming ? DrawList.GLOW : DrawList.PAINT);
    }

    /** The puddles: leg, metre along, how far across (outward +), radius. */
    static final float[][] PUDDLES = {{0f, 38f, -1.5f, 1.4f}, {2f, 8f, -1.8f, 1.3f}, {7f, 9f, 0.3f, 1.6f}, {9f, 16f, -1f, 1.2f}};

    private static float smooth(float t) {
        t = Math.max(0f, Math.min(1f, t));
        return t * t * (3f - 2f * t);
    }

    /** The lead's middle, how high at so many metres along it. */
    private static float leadRise(float s, float[] corner) {
        // the corners' metres along the lead: its back's foot, its top's start, its top's end (the gate), its front's foot
        if (s <= corner[0]) return 0f;
        if (s < corner[1]) return MOUND * (s - corner[0]) / (corner[1] - corner[0]);
        if (s <= corner[2]) return MOUND;
        if (s < corner[3]) return MOUND * (1f - smooth((s - corner[2]) / (corner[3] - corner[2])));
        return 0f;
    }

    private static final float[] leadCorner = new float[4];
    /** Where the start gate stands, (u, v), and the lap's finish line's (u, v), and the way the lap goes there. */
    static float gateU, gateV, finishU, finishV;

    private static void build() {
        float[][] lap = samples(LAP, true), lead = samples(LEAD, false);
        int nl = lap.length, nd = lead.length;
        lapU = new float[nl]; lapV = new float[nl]; lapDU = new float[nl]; lapDV = new float[nl]; lapS = new float[nl]; lapSeg = new int[nl];
        segS = new float[LAP.length + 1];
        java.util.Arrays.fill(segS, -1f);
        for (int k = 0; k < nl; k++) {
            lapU[k] = lap[k][0];
            lapV[k] = lap[k][1];
            lapS[k] = lap[k][2];
            lapSeg[k] = (int) lap[k][3];
            if (segS[lapSeg[k]] < 0f) segS[lapSeg[k]] = lapS[k];
        }
        lapLength = lapS[nl - 1] + (float) Math.hypot(lapU[0] - lapU[nl - 1], lapV[0] - lapV[nl - 1]);
        segS[LAP.length] = lapLength;
        for (int k = 0; k < nl; k++) {
            int a = (k + nl - 1) % nl, b = (k + 1) % nl;
            float du = lapU[b] - lapU[a], dv = lapV[b] - lapV[a], l = (float) Math.hypot(du, dv);
            lapDU[k] = du / l;
            lapDV[k] = dv / l;
        }
        leadU = new float[nd]; leadV = new float[nd]; leadDU = new float[nd]; leadDV = new float[nd]; leadS = new float[nd];
        for (int k = 0; k < nd; k++) {
            leadU[k] = lead[k][0];
            leadV[k] = lead[k][1];
            leadS[k] = lead[k][2];
            int a = Math.max(0, k - 1), b = Math.min(nd - 1, k + 1);
            float du = leadU[b] - leadU[a], dv = leadV[b] - leadV[a], l = (float) Math.hypot(du, dv);
            leadDU[k] = du / l;
            leadDV[k] = dv / l;
        }
        // the lead's corners' metres: at LEAD[1], [2], [3]
        for (int c = 0; c < 4; c++) {
            float best = 1e9f;
            for (int k = 0; k < nd; k++) {
                float d = (float) Math.hypot(leadU[k] - LEAD[c][0], leadV[k] - LEAD[c][1]);
                if (d < best) {
                    best = d;
                    leadCorner[c] = leadS[k];
                }
            }
        }
        gateU = LEAD[2][0];
        gateV = LEAD[2][1];
        finishU = LAP[0][0];
        finishV = LAP[0][1];
        // which way each leg of the lap turns: its outer side, +1 left of the way, -1 right
        float[] outer = new float[LAP.length];
        for (int k = 0; k < LAP.length; k++) {
            float[] p0 = LAP[(k + LAP.length - 1) % LAP.length], p1 = LAP[k], p2 = LAP[(k + 1) % LAP.length], p3 = LAP[(k + 2) % LAP.length];
            float ax = p2[0] - p0[0], az = p2[1] - p0[1], bx = p3[0] - p1[0], bz = p3[1] - p1[1];
            float cross = ax * bz - az * bx;
            // turning left (cross > 0; u east, v north): its outer side is the right (side > 0)
            outer[k] = cross > 0f ? 1f : -1f;
        }

        height = new float[NU * NV];
        made = new byte[NU * NV];
        for (int j = 0; j < NV; j++)
            for (int i = 0; i < NU; i++) {
                float u = -HX + i * G, v = -HZ + j * G;
                float h = 0f;
                int what = NONE;
                // the yard
                if (v < YARD_V && u > YARD_U0 && u < YARD_U1) {
                    h = 0.12f;
                    what = YARD;
                }
                // the banks round the field: east, west, and the clay cut at the north end
                float east = u - (HX - 10f), west = -(HX - 10f) - u, north = v - (HZ - 12f);
                if (v > YARD_V + 4f || u > YARD_U1) {
                    float bank = Math.max(Math.max(east, west), -100f);
                    if (bank > 0f) {
                        float bh = 3.2f * smooth(bank / 6f);
                        if (bh > h) {
                            h = bh;
                            what = BANK;
                        }
                    }
                }
                if (north > 0f) {
                    float ch = 8f * smooth(north / 5f);
                    if (ch > h) {
                        h = ch;
                        what = CUT;
                    }
                }
                // the lap: the nearest of its samples
                int best = -1;
                float bd = 1e9f;
                for (int k = 0; k < nl; k++) {
                    float du = u - lapU[k], dv = v - lapV[k], dd = du * du + dv * dv;
                    if (dd < bd) {
                        bd = dd;
                        best = k;
                    }
                }
                if (bd < 15f * 15f) {
                    int seg = lapSeg[best];
                    float m = lapS[best] - segS[seg], len = segS[seg + 1] - segS[seg];
                    float side = (u - lapU[best]) * lapDV[best] - (v - lapV[best]) * lapDU[best];
                    // across: positive to the right of the way; outward on the turn's outer side
                    float out = side * outer[seg];
                    float mid = lapRise(seg, m, len), berm = lapBerm(seg);
                    float d = Math.abs(side), th;
                    int tw;
                    if (d <= W) {
                        float b = berm > 0f ? berm * (float) Math.pow(Math.max(0f, Math.min(1f, (out + W) / (2f * W))), 2.0) : 0f;
                        th = mid + b;
                        tw = mid > 0.9f ? HARD : lapMade(seg, m);
                        if (berm > 0f && out > W - 1.3f) tw = SAND;
                        for (float[] p : PUDDLES)
                            if ((int) p[0] == seg && Math.abs(m - p[1]) < p[3] * 1.4f && Math.abs(out - p[2]) < p[3]) {
                                float pd = (float) Math.hypot((m - p[1]) / 1.4f, out - p[2]);
                                if (pd < p[3]) {
                                    tw = PUDDLE;
                                    th -= 0.06f;
                                }
                            }
                    } else if (berm > 0f && out > 0f) {
                        // the berm's crest past the outer edge, and its back down to the field
                        float crest = mid + berm + 0.35f, x = d - W;
                        th = x < 1.2f ? crest : crest * Math.max(0f, 1f - (x - 1.2f) / 3.5f);
                        tw = HARD;
                    } else {
                        // the shoulders down to the field
                        float edge = mid + (berm > 0f ? 0f : 0f), x = d - W;
                        th = edge * Math.max(0f, 1f - x / Math.max(1.6f, 1.4f * edge)) + 0.05f * Math.max(0f, 1f - x / 1.2f);
                        tw = th > 0.9f ? HARD : CLAY;
                    }
                    if (th > h - 0.01f && (d <= W || th > 0.02f)) {
                        h = Math.max(h, th);
                        what = tw;
                    } else if (d <= W && what == NONE) what = tw;
                }
                // the lead: the start mound and its way down into the lap
                int lb = -1;
                float ld = 1e9f;
                for (int k = 0; k < nd; k++) {
                    float du = u - leadU[k], dv = v - leadV[k], dd = du * du + dv * dv;
                    if (dd < ld) {
                        ld = dd;
                        lb = k;
                    }
                }
                if (ld < 10f * 10f) {
                    float side = (u - leadU[lb]) * leadDV[lb] - (v - leadV[lb]) * leadDU[lb], d = Math.abs(side);
                    float mid = leadRise(leadS[lb], leadCorner), th;
                    int tw = leadS[lb] < leadCorner[1] ? YARD : GRAVEL;
                    if (d <= W) th = mid;
                    else th = mid * Math.max(0f, 1f - (d - W) / Math.max(1.6f, 1.4f * mid));
                    if (d <= W || th > 0.02f) {
                        if (th > h - 0.01f) {
                            h = Math.max(h, th);
                            what = d <= W ? tw : (th > 0.9f ? HARD : what == NONE ? CLAY : what);
                        }
                    }
                }
                height[j * NU + i] = h;
                made[j * NU + i] = (byte) what;
            }
    }

    /** For the stand's rider and the lap's legs: the lap's sample nearest (x, z), its index. */
    static int nearestLap(float x, float z) {
        ensure();
        float u = x - CX, v = z - CZ, bd = 1e9f;
        int best = 0;
        for (int k = 0; k < lapU.length; k++) {
            float du = u - lapU[k], dv = v - lapV[k], dd = du * du + dv * dv;
            if (dd < bd) {
                bd = dd;
                best = k;
            }
        }
        return best;
    }

    /** For the stand's rider: a point so far on along the lap from the one nearest (x, z), in the world, into out. */
    static void ahead(float x, float z, float far, float[] out) {
        int k = nearestLap(x, z), n = lapU.length;
        int q = (k + Math.max(1, Math.round(far / 0.8f))) % n;
        out[0] = CX + lapU[q];
        out[1] = CZ + lapV[q];
    }

    /** For the stand's rider: on the lead, a point so far on along it, in the world; past its end, the lap's. */
    static void leadAhead(float x, float z, float far, float[] out) {
        ensure();
        float u = x - CX, v = z - CZ, bd = 1e9f;
        int best = 0;
        for (int k = 0; k < leadU.length; k++) {
            float du = u - leadU[k], dv = v - leadV[k], dd = du * du + dv * dv;
            if (dd < bd) {
                bd = dd;
                best = k;
            }
        }
        int q = Math.min(leadU.length - 1, best + Math.max(1, Math.round(far / 0.8f)));
        out[0] = CX + leadU[q];
        out[1] = CZ + leadV[q];
    }

    /** A place on the lap in the world: its leg k's start, into out (x, z). */
    static void legStart(int k, float[] out) {
        ensure();
        out[0] = CX + LAP[k % LAP.length][0];
        out[1] = CZ + LAP[k % LAP.length][1];
    }

    /** Where the start gate is in the world, (x, y, z). */
    static void gate(float[] out) {
        ensure();
        out[0] = CX + gateU;
        out[1] = MOUND;
        out[2] = CZ + gateV;
    }

    // ---- drawn ----
    private static DrawList drawn;

    /** The club, when she is within sight of it. */
    static void draw(DrawList d, float x, float z) {
        float dx = x - CX, dz = z - CZ;
        if (dx * dx + dz * dz > 700f * 700f) return;
        if (drawn == null) {
            ensure();
            drawn = new DrawList();
            build(drawn);
        }
        d.append(drawn);
    }

    // the floodlight towers (u, v): their light on the ground, how far it reaches
    static final float[][] TOWERS = {{-80f, -20f}, {-75f, 40f}, {-20f, 76f}, {40f, 76f}, {80f, 30f}, {80f, -30f}, {20f, -40f}, {-30f, 0f}};
    static final float TOWER_HIGH = 13f, TOWER_REACH = 62f;

    private static int colour(int what) {
        switch (what) {
            case GRAVEL: return 0xC9BB9C;
            case CLAY: return 0x6E4732;
            case HARD: return 0xC27A42;
            case SAND: return 0xD9C28E;
            case PUDDLE: return 0x3B5262;
            case YARD: return 0xA8A49C;
            case BANK: return 0x9A6A44;
            case CUT: return 0xA2492E;
            default: return 0x5E4030;
        }
    }

    private static int lit(float u, float v) {
        float best = 0f;
        for (float[] t : TOWERS) {
            float d = (float) Math.hypot(u - t[0], v - t[1]);
            best = Math.max(best, 1f - d / TOWER_REACH);
        }
        return 70 + Math.round(Math.max(0f, best) * 185f);
    }

    private static float h(int i, int j) {
        return height[Math.min(NV - 1, Math.max(0, j)) * NU + Math.min(NU - 1, Math.max(0, i))];
    }

    private static void build(DrawList d) {
        // the field under it all, worked earth, level; the yard's concrete over it
        d.box(CX, -0.02f, CZ, HX, 0.03f, HZ, null, colour(NONE), DrawList.material(DrawList.DIRT, 40));
        d.box(CX + (YARD_U0 + YARD_U1) * 0.5f, 0.06f, CZ + (-HZ + YARD_V) * 0.5f, (YARD_U1 - YARD_U0) * 0.5f, 0.06f, (YARD_V + HZ) * 0.5f, null, colour(YARD), DrawList.PAVING);
        // the road in from the village square's west side to the gate, pale gravel
        float ax = roadAX(), az = roadAZ(), bx = CX + GATE_U, bz = CZ - HZ - 1f;
        float len = (float) Math.hypot(bx - ax, bz - az);
        float yaw = (float) Math.atan2(bx - ax, bz - az), cy = (float) Math.cos(yaw), sy = (float) Math.sin(yaw);
        d.box((ax + bx) * 0.5f, 0.02f, (az + bz) * 0.5f, ROAD_HALF, 0.03f, len * 0.5f, new float[] {cy, 0f, sy, 0f, 1f, 0f, -sy, 0f, cy}, 0xCDBB98, DrawList.GRAVEL);
        // tiles where the ground is not the field's: two metres across, or one on the track
        boolean[] done = new boolean[NU * NV];
        for (int j = 0; j < NV - 1; j++)
            for (int i = 0; i < NU - 1; i++) {
                int what = made[j * NU + i];
                float h00 = h(i, j), h10 = h(i + 1, j), h01 = h(i, j + 1), h11 = h(i + 1, j + 1);
                if (what == NONE && Math.max(Math.max(h00, h10), Math.max(h01, h11)) < 0.03f) continue;
                if (what == YARD) continue;
                boolean fine = what != BANK && what != CUT;
                if (!fine) {
                    // a coarser tile: two cells, every other one
                    if ((i & 1) == 1 || (j & 1) == 1) continue;
                    h10 = h(i + 2, j);
                    h01 = h(i, j + 2);
                    h11 = h(i + 2, j + 2);
                }
                float size = fine ? G : 2f * G;
                tile(d, -HX + i * G, -HZ + j * G, size, h00, h10, h01, h11, colour(what), what == PUDDLE ? DrawList.GLASS
                        : DrawList.material(DrawList.DIRT, lit(-HX + i * G, -HZ + j * G)));
            }
        furnish(d);
    }

    private static final float[] frame = new float[9];

    /** A tile from (u, v) so big, its corners so high, tilted to them, thick enough to close the seams. */
    private static void tile(DrawList d, float u, float v, float size, float h00, float h10, float h01, float h11, int color, float mat) {
        float gx = (h10 + h11 - h00 - h01) * 0.5f / size, gz = (h01 + h11 - h00 - h10) * 0.5f / size;
        float hm = (h00 + h10 + h01 + h11) * 0.25f;
        // its y up its slope's normal, its x along u tilted, its z along v
        float ny = 1f / (float) Math.sqrt(1f + gx * gx + gz * gz), nx = -gx * ny, nz = -gz * ny;
        float ex = 1f, ey = gx, ez = 0f, el = (float) Math.sqrt(1f + gx * gx);
        ex /= el;
        ey /= el;
        // z = x cross y... as columns: x, y, z of the box in the world
        float zx = ey * nz - ez * ny, zy = ez * nx - ex * nz, zz = ex * ny - ey * nx;
        float zl = (float) Math.sqrt(zx * zx + zy * zy + zz * zz);
        zx /= zl;
        zy /= zl;
        zz /= zl;
        if (zz < 0f) {
            zx = -zx;
            zy = -zy;
            zz = -zz;
        }
        float[] f = {ex, nx, zx, ey, ny, zy, ez, nz, zz};
        float thick = 0.35f, half = size * 0.5f * 1.06f;
        float cu = u + size * 0.5f, cv = v + size * 0.5f;
        d.box(CX + cu - nx * thick, hm - ny * thick, CZ + cv - nz * thick, half, thick, half, f, color, mat);
    }

    /**
     * The loop: a ring of worn panels, grainy, polished in a band down the middle where the tyres
     * go; dark steel ribs outside it, rails along its edges, legs down to the ground on both
     * sides; amber lamps low on its legs, a drain under it.
     */
    private static void loop(DrawList d) {
        int n = 56, steel = 0x2E3438, panel = 0x8C8A84, worn = 0xB4B0A6, amber = 0xFFB24A;
        float[] at = new float[3], f = new float[9];
        float lx = CX + LOOP_U;
        for (int k = 0; k < n; k++) {
            float a = (k + 0.5f) * 2f * (float) Math.PI / n;
            float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
            float v = CZ + loopV(a);
            // the panel's frame: its x across (world z), its y toward the middle, its z along the ring
            f[0] = 0f; f[1] = -sa; f[2] = ca;
            f[3] = 0f; f[4] = ca; f[5] = sa;
            f[6] = -1f; f[7] = 0f; f[8] = 0f;
            float half = LOOP_R * (float) Math.PI / n * 1.08f;
            float r = LOOP_R + 0.12f;
            float px = lx + r * sa, py = LOOP_R - r * ca;
            d.box(px, py, v, LOOP_DECK, 0.12f, half, f, panel, DrawList.material(DrawList.DIRT, 150));
            float rr = LOOP_R + 0.005f;
            d.box(lx + rr * sa, LOOP_R - rr * ca, v, 0.5f, 0.01f, half, f, worn, DrawList.PAINT);
            for (int e = -1; e <= 1; e += 2) {
                float rail = LOOP_R - 0.25f;
                d.box(lx + rail * sa, LOOP_R - rail * ca, v + e * (LOOP_DECK + 0.03f), 0.04f, 0.25f, half, f, steel, DrawList.PAINT);
            }
            if ((k & 1) == 0) {
                float rib = LOOP_R + 0.45f;
                d.box(lx + rib * sa, LOOP_R - rib * ca, v, LOOP_DECK + 0.1f, 0.3f, 0.07f, f, steel, DrawList.PAINT);
            }
        }
        // the legs from the ring's sides down to the ground, either side, two each
        for (int e = -1; e <= 1; e += 2)
            for (int q = -1; q <= 1; q += 2) {
                float a = (float) Math.PI * (q < 0 ? 0.6f : 1.4f);
                onLoop(a, at);
                float side = at[2] + e * (LOOP_DECK + 0.6f), top = at[1] + 0.4f;
                float x = at[0] + (float) Math.sin(a) * 0.6f;
                d.box(x, top * 0.5f, side, 0.14f, top * 0.5f, 0.14f, null, steel, DrawList.PAINT);
                d.box(x, 0.9f, side + e * 0.16f, 0.07f, 0.12f, 0.03f, null, amber, DrawList.GLOW);
            }
        // the drain under it, a dark slot with water in it
        d.box(lx, 0.01f, CZ + LOOP_V, 0.5f, 0.02f, LOOP_DECK + 1.5f, null, 0x23303A, DrawList.GLASS);
    }

    /** The yard and what stands about the field. */
    private static void furnish(DrawList d) {
        int steel = 0x3C444A, white = 0xE8E4DA, timber = 0x6A4A33;
        loop(d);
        // the floodlight towers: a lattice pole, a head of lamps aglow, angled down to the track
        for (float[] t : TOWERS) {
            float x = CX + t[0], z = CZ + t[1], g = ground(x, z);
            d.box(x, g + TOWER_HIGH * 0.5f, z, 0.22f, TOWER_HIGH * 0.5f, 0.22f, null, steel, DrawList.PAINT);
            for (int k = 1; k < 6; k++) d.box(x, g + k * TOWER_HIGH / 6f, z, 0.32f, 0.05f, 0.32f, null, steel, DrawList.PAINT);
            d.box(x, g + TOWER_HIGH + 0.4f, z, 1.4f, 0.55f, 0.25f, null, 0x2A2F33, DrawList.PAINT);
            for (int k = -2; k <= 2; k++) d.box(x + k * 0.5f, g + TOWER_HIGH + 0.4f, z, 0.2f, 0.4f, 0.28f, null, 0xFFF3D6, DrawList.GLOW);
        }
        // the white reflectors along both edges of the lap, now and then
        for (int k = 0; k < lapU.length; k += 10) {
            for (int e = -1; e <= 1; e += 2) {
                float u = lapU[k] + lapDV[k] * e * (W + 0.5f), v = lapV[k] - lapDU[k] * e * (W + 0.5f);
                float x = CX + u, z = CZ + v, g = ground(x, z);
                d.box(x, g + 0.35f, z, 0.05f, 0.35f, 0.05f, null, white, DrawList.PAINT);
                d.box(x, g + 0.62f, z, 0.07f, 0.06f, 0.07f, null, 0xFFFFFF, DrawList.GLOW);
            }
        }
        // the finish line across the lap: a chequered strip, two posts and a banner over it
        float fu = finishU, fv = finishV, du = lapDU[0], dv = lapDV[0];
        for (int q = -4; q < 4; q++)
            for (int r = 0; r < 2; r++) {
                float a = (q + 0.5f) * 0.9f, b = (r - 0.5f) * 0.9f;
                float x = CX + fu + dv * a + du * b, z = CZ + fv - du * a + dv * b;
                d.box(x, ground(x, z) + 0.02f, z, 0.45f, 0.02f, 0.45f, null, ((q + r) & 1) == 0 ? 0xF2F2F2 : 0x1C1C1C, DrawList.PAINT);
            }
        for (int e = -1; e <= 1; e += 2) {
            float x = CX + fu + dv * e * (W + 0.8f), z = CZ + fv - du * e * (W + 0.8f);
            d.box(x, 2.2f, z, 0.12f, 2.2f, 0.12f, null, white, DrawList.PAINT);
        }
        d.box(CX + fu, 4.5f, CZ + fv, Math.abs(dv) * (W + 0.9f) + 0.1f, 0.35f, Math.abs(du) * (W + 0.9f) + 0.1f, null, 0xD84A3A, DrawList.PAINT);
        // the start gate on the mound's top: a frame, its three lights
        float gx = CX + gateU, gz = CZ + gateV;
        for (int e = -1; e <= 1; e += 2) d.box(gx + e * (W + 0.3f), MOUND + 1.6f, gz, 0.12f, 1.6f, 0.12f, null, white, DrawList.PAINT);
        d.box(gx, MOUND + 3.3f, gz, W + 0.5f, 0.25f, 0.2f, null, 0x2A2F33, DrawList.PAINT);
        // the yard: the fence along its south side, broken by the gate; the gate's posts and sign
        float fz = CZ - HZ + 0.6f;
        for (float u = YARD_U0; u < YARD_U1; u += 2.5f) {
            if (Math.abs(u + 1.25f - GATE_U) < GATE_HALF + 0.6f) continue;
            d.box(CX + u + 1.25f, 0.75f, fz, 1.25f, 0.04f, 0.04f, null, 0x8E9498, DrawList.PAINT);
            d.box(CX + u, 0.7f, fz, 0.05f, 0.7f, 0.05f, null, 0x8E9498, DrawList.PAINT);
        }
        for (int e = -1; e <= 1; e += 2) d.box(CX + GATE_U + e * GATE_HALF, 2.2f, fz, 0.18f, 2.2f, 0.18f, null, steel, DrawList.PAINT);
        d.box(CX + GATE_U, 4.6f, fz, GATE_HALF + 0.4f, 0.55f, 0.08f, null, 0xD9A066, DrawList.PAINT);
        d.box(CX + GATE_U, 4.6f, fz - 0.05f, GATE_HALF - 0.2f, 0.32f, 0.04f, null, 0xE8C9A0, DrawList.PAINT);
        // the workshop: a low block, its door open on the yard under an awning, a faded sign on its roof
        float wx = CX - 56f, wz = CZ - 80f;
        d.box(wx, 2.1f, wz, 9f, 2.1f, 4.5f, null, 0xC8BFAE, DrawList.PLAIN);
        d.box(wx, 4.3f, wz, 9.3f, 0.12f, 4.8f, null, 0x5A5550, DrawList.PAINT);
        d.box(wx + 2f, 1.5f, wz + 4.52f, 2.4f, 1.5f, 0.04f, null, 0x2A2420, DrawList.PAINT);
        d.box(wx + 2f, 1.5f, wz + 4.54f, 2.2f, 1.4f, 0.02f, null, 0xFFC97A, DrawList.GLOW);
        d.box(wx, 3.6f, wz + 6.2f, 9f, 0.08f, 1.8f, null, 0xB8442E, DrawList.AWNING);
        for (int e = -1; e <= 1; e += 2) d.box(wx + e * 8.6f, 1.8f, wz + 7.8f, 0.08f, 1.8f, 0.08f, null, steel, DrawList.PAINT);
        d.box(wx, 5.3f, wz + 3.6f, 6.5f, 0.9f, 0.1f, null, 0xD9A87A, DrawList.PAINT);
        d.box(wx - 1.5f, 5.3f, wz + 3.53f, 3.6f, 0.45f, 0.04f, null, 0xE6D3B8, DrawList.PAINT);
        d.box(wx, 3.55f, wz + 6.5f, 2f, 0.05f, 0.4f, null, 0xFFE3B0, DrawList.GLOW);
        // the van, its back ramp down onto the yard
        float vx = CX - 30f, vz = CZ - 79f;
        d.box(vx, 1.45f, vz, 1.1f, 1.15f, 2.9f, null, 0xE9ECEC, DrawList.PAINT);
        d.box(vx, 1.1f, vz + 3.6f, 1.05f, 0.8f, 0.75f, null, 0xE9ECEC, DrawList.PAINT);
        d.box(vx, 1.6f, vz + 4.2f, 0.95f, 0.35f, 0.1f, null, 0x2E3A44, DrawList.GLASS);
        for (int e = -1; e <= 1; e += 2)
            for (int q = -1; q <= 1; q += 2) d.box(vx + e * 1.12f, 0.35f, vz + q * 2.2f, 0.12f, 0.35f, 0.35f, null, 0x1E1E1E, DrawList.PLAIN);
        d.box(vx, 0.45f, vz - 4.1f, 1f, 0.06f, 1.3f, new float[] {1f, 0f, 0f, 0f, 0.93f, 0.37f, 0f, -0.37f, 0.93f}, 0x8E9498, DrawList.PAINT);
        // the tyres on their rack, the compressor and its gauge, the long bench facing the track
        float tx = CX - 42f, tz = CZ - 73f;
        d.box(tx, 1.1f, tz, 2.2f, 0.05f, 0.4f, null, steel, DrawList.PAINT);
        for (int k = 0; k < 6; k++) d.box(tx - 1.8f + k * 0.72f, 1.5f, tz, 0.12f, 0.36f, 0.36f, null, 0x1E1E1E, DrawList.PLAIN);
        for (int k = 0; k < 6; k++) d.box(tx - 1.8f + k * 0.72f, 0.45f, tz, 0.12f, 0.36f, 0.36f, null, 0x1E1E1E, DrawList.PLAIN);
        d.box(CX - 66f, 0.55f, CZ - 74f, 0.5f, 0.45f, 0.35f, null, 0xC23A2E, DrawList.PAINT);
        d.box(CX - 66f, 1.15f, CZ - 74f, 0.12f, 0.12f, 0.03f, null, 0xF2F2F2, DrawList.PAINT);
        float bx = CX - 10f, bz = CZ - 68f;
        d.box(bx, 0.45f, bz, 7f, 0.06f, 0.3f, null, timber, DrawList.WOOD);
        d.box(bx, 0.75f, bz - 0.3f, 7f, 0.3f, 0.05f, null, timber, DrawList.WOOD);
        for (int e = -3; e <= 3; e += 2) d.box(bx + e * 2.1f, 0.22f, bz, 0.06f, 0.22f, 0.25f, null, steel, DrawList.PAINT);
        d.box(bx, 2.6f, bz - 0.2f, 7.4f, 0.06f, 1.2f, null, 0x5A5550, DrawList.PAINT);
        for (int e = -1; e <= 1; e += 2) d.box(bx + e * 7.2f, 1.3f, bz - 1f, 0.06f, 1.3f, 0.06f, null, steel, DrawList.PAINT);
    }

    /** The walls of the yard's things in cell (i, j): kept in the cell its middle falls in. */
    static void solids(City.Cell c, int i, int j) {
        float x0 = i * City.CELL, z0 = j * City.CELL, x1 = x0 + City.CELL, z1 = z0 + City.CELL;
        float[][] w = {
            {CX - 65f, CZ - 84.5f, CX - 47f, CZ - 75.5f, 4.4f},
            {CX - 31.2f, CZ - 82f, CX - 28.8f, CZ - 75f, 2.6f},
            {CX - 44.3f, CZ - 73.5f, CX - 39.7f, CZ - 72.5f, 1.9f},
            {CX - 17f, CZ - 68.4f, CX - 3f, CZ - 67.6f, 0.5f},
        };
        for (float[] q : w) {
            float mx = (q[0] + q[2]) * 0.5f, mz = (q[1] + q[3]) * 0.5f;
            if (mx >= x0 && mx < x1 && mz >= z0 && mz < z1) c.wall(q[0], q[1], q[2], q[3], q[4]);
        }
        // the loop where its ring rises off the ground on either side of its foot: not to be passed under
        float[] at = new float[3];
        for (int q = 0; q < 2; q++) {
            float a0 = q == 0 ? 0.45f : 2f * (float) Math.PI - 1.3f, a1 = a0 + 0.85f;
            onLoop(a0, at);
            float ua = at[0], va = at[2];
            onLoop(a1, at);
            float ub = at[0], vb = at[2];
            float mx = (ua + ub) * 0.5f, mz = (va + vb) * 0.5f;
            if (mx >= x0 && mx < x1 && mz >= z0 && mz < z1)
                c.wall(Math.min(ua, ub), Math.min(va, vb) - LOOP_DECK, Math.max(ua, ub), Math.max(va, vb) + LOOP_DECK, LOOP_R * 2f);
        }
    }
}
