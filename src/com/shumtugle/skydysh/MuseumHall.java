package com.shumtugle.skydysh;

import java.util.Random;

/**
 * The museum's hall from within, the night after the blast: two tiers of arches all round it, the
 * dome over its middle, dark blue with gold stars, a hole blown where its lantern was and the real
 * sky in it; the lantern itself lies broken on the floor under it. The door is a heap of stones.
 * No flame anywhere, but the floor smoulders in places: some of them glow, some lie under ash and
 * show only from close to. The watch on her hand shows the heat round her. At the far end, in the
 * middle arch, hangs the painting.
 *
 * Across and in (u, v) from the front, as any room here (see Indoors); no door in or out: she is
 * set down in it by the Portal.
 */
final class MuseumHall {
    static final float HALF = 7.6f, DEEP = 24f, HIGH = 14f;
    /** The line of the columns: so far across, from so far in to so far in; the dome's middle, its radius within. */
    static final float NAVE = 5.2f, V0 = 2.7f, V1 = 21.3f, MID = 12f, DOME_R = 5f, DRUM = 3.9f, DOME = 5.6f, HOLE = 1.45f;
    /** The tiers: the upper one's floor; the arches' springs over their tier's floor; the walls over each tier's arches from. */
    static final float UPPER = 6.2f, SPRING_0 = 3.5f, SPRING_1 = 3.1f, TOP_0 = 5.6f, TOP_1 = 11.6f;
    /** The painting: its middle over the floor, half its width and height without the frame, the frame's width; the wall it is on. */
    static final float ART_Y = 2.62f, ART_W = 0.66f, ART_H = 0.99f, FRAME = 0.15f, ART_V = DEEP - Indoors.WALL - 0.12f;
    /** How much smaller it is drawn on her back, so that she is seen over it. */
    static final float CARRIED = 0.72f;
    /** Where the Portal sets her down, in from the front; the lantern on the floor (across, in), how far round it is in the way. */
    static final float ENTER_V = 4.6f, LANTERN_U = 0.3f, LANTERN_V = 12f, LANTERN_R = 1.15f;
    /** The Portal's cube there: aside of her, clear of the eye behind her. */
    static final float GEM_U = 4.2f, GEM_V = 3.7f;
    /** No faster than this in the smoke. */
    static final float SMOKE_SPEED = 5.2f;

    /** Where the floor smoulders: across, in, how far round, 1 for one under ash. */
    static final float[][] SPOTS = {
        {-4.0f, 7.0f, 1.7f, 0f}, {-0.9f, 7.7f, 1.6f, 0f}, {1.8f, 6.9f, 1.2f, 1f},
        {3.9f, 11.7f, 1.8f, 0f}, {-4.4f, 11.4f, 1.1f, 1f},
        {-3.7f, 15.6f, 1.9f, 0f}, {-0.6f, 15.8f, 1.3f, 1f}, {4.7f, 16.4f, 1.2f, 0f},
        {1.7f, 19.1f, 1.6f, 0f}, {4.3f, 19.6f, 1.2f, 1f}, {-0.9f, 19.7f, 0.9f, 1f},
    };
    /** Fallen beams across the ways behind the columns: across (which side), in. */
    static final float[][] FALLEN = {{-1f, 7.3f}, {1f, 11.6f}, {-1f, 15.4f}, {1f, 18.9f}};

    /** How hot it is where she stands, by how deep in one of them, a second; how fast she cools clear of them. */
    static final float HEATS = 0.55f, HEATS_DEEP = 1.1f, COOLS = 0.3f;
    /** How hot she is, 0 to 1 (then no farther). */
    float heat;
    /** How hot it is where she stands now. */
    float here;

    /** The heat of a place: 1 at the middle of a smouldering patch, 0 at its edge, under 0 past it. */
    static float at(float u, float v, float time) {
        float best = -9f;
        for (int k = 0; k < SPOTS.length; k++) {
            float[] s = SPOTS[k];
            float du = u - s[0], dv = v - s[1], r = s[2] * breath(k, time);
            best = Math.max(best, 1f - (float) Math.sqrt(du * du + dv * dv) / r);
        }
        return best;
    }

    /** Each patch spreading and drawing in a little, slowly, in its own time. */
    private static float breath(int k, float time) {
        return 1f + 0.08f * (float) Math.sin(time * 0.9f + k * 1.7f);
    }

    /** A step of the heat, she at (u, v); true once she can stand no more. */
    boolean update(float dt, float u, float v, float time) {
        here = at(u, v, time);
        if (here > 0f) heat += (HEATS + HEATS_DEEP * here) * dt;
        else heat = Math.max(0f, heat - COOLS * dt);
        if (heat < 1f) return false;
        heat = 0f;
        return true;
    }

    // ---- the watch: a ring of so many marks round its face, each as hot as it is that way ----
    static final int MARKS = 16;
    final float[] ring = new float[MARKS];

    /** The watch read at (u, v): each mark of its ring the hottest within a few steps that way (0 cool, 1 not to be stepped on), turned with the eye. */
    void read(Indoors in, float u, float v, float yaw, float time, float dt) {
        for (int k = 0; k < MARKS; k++) {
            float a = yaw + k * 2f * (float) Math.PI / MARKS, dx = (float) Math.sin(a), dz = (float) Math.cos(a);
            float x = in.wx(u, v), z = in.wz(u, v), hot = 0f;
            for (float r = 0.8f; r <= READS; r += 0.6f) {
                float h = at(in.u(x + dx * r, z + dz * r), in.v(x + dx * r, z + dz * r), time);
                hot = Math.max(hot, Math.min(1f, Math.max(0f, h + 0.35f) * 2f) * Math.min(1f, 1.5f - r / READS));
            }
            ring[k] += (hot - ring[k]) * Math.min(1f, dt * 9f);
        }
    }

    /** How far round her it reads, metres. */
    static final float READS = 4.4f;

    /** Its colours: cool, warm, hot. */
    static int tone(float h) {
        int blue = 0x4FA8F0, green = 0x58D08A, amber = 0xFFC24A, red = 0xFF3A28;
        if (h < 0.3f) return Street.mix(blue, green, h / 0.3f);
        if (h < 0.6f) return Street.mix(green, amber, (h - 0.3f) / 0.3f);
        return Street.mix(amber, red, Math.min(1f, (h - 0.6f) / 0.35f));
    }

    /** The watch's face over the frame at (cx, cy): the ring of marks, up the way the eye looks; within, how hot she is, filling from below. */
    void watch(Px f, int cx, int cy, float time) {
        int out = 27, in = 20;
        int ink = 0xFF14181C, steel = 0xFF8C98A0, face = 0xFF10202A;
        int body = tone(heat);
        boolean beat = heat > 0.6f && time * 5f % 1f < 0.5f;
        for (int e = -1; e <= 1; e += 2) f.rect(cx - 9, cy + (e > 0 ? out : -out - 8), cx + 9, cy + (e > 0 ? out + 8 : -out), 0xFF3B2A22);
        for (int y = -out - 2; y <= out + 2; y++)
            for (int x = -out - 2; x <= out + 2; x++) {
                float r = (float) Math.sqrt(x * x + y * y);
                if (r > out + 2.4f) continue;
                int c;
                if (r > out + 0.6f) c = ink;
                else if (r > out - 0.9f) c = steel;
                else if (r > in) {
                    double a = Math.atan2(x, -y) / (2 * Math.PI) * MARKS;
                    int k = (int) Math.floor(a + 0.5) & (MARKS - 1);
                    double off = Math.abs(a + 0.5 - Math.floor(a + 0.5) - 0.5);
                    c = off > 0.38 || r < in + 1f ? face : 0xFF000000 | Street.mix(0x1E3440, tone(ring[k]), 0.35f + 0.65f * Math.min(1f, ring[k] * 1.6f));
                } else if (r > in - 1.2f) c = ink;
                else {
                    // her own heat, up from the foot of the face
                    boolean full = (in - y) / (2f * in) < heat;
                    c = full ? 0xFF000000 | (beat ? 0xFFF0E0 : body) : face;
                }
                f.set(cx + x, cy + y, c);
            }
        // she, in the middle, the way the eye looks up
        int cream = 0xFFF4E8D2;
        for (int k = 0; k < 6; k++) f.rect(cx - k / 2 - 1, cy - 5 + k + 1, cx + k / 2 + 1, cy - 5 + k + 2, ink);
        for (int k = 0; k < 6; k++) f.rect(cx - k / 2, cy - 5 + k, cx + k / 2 + 1, cy - 5 + k + 1, cream);
    }

    // ---- built once ----
    private static final int STONE = 0xE2D3B4, SHADE = 0xC9B48F, PLASTER = 0xCDA878, SOOT = 0x5A4638, CHAR = 0x211A17, GOLD = 0xE2B54A, BLUE = 0x23508F, NIGHT = 0x172C66, WINE = 0x7A1F28;

    static Indoors room(float doorX, float doorZ) {
        Indoors in = new Indoors(doorX, doorZ, 0f, -1f, HALF, DEEP, 1, 4f, 1);
        in.backDoor = false;
        in.frontDoor = false;
        in.hasLift = false;
        in.museum = true;
        in.high = HIGH;
        DrawList d = in.still();
        Random rnd = new Random(0x3A17L);
        float f = Indoors.FLOOR, w = Indoors.WALL, tall = f + HIGH + 1f;
        in.box(d, 0f, f - 0.15f, DEEP * 0.5f, HALF + w, 0.15f, DEEP * 0.5f, 0xBFAE90, DrawList.material(DrawList.TILES, 200));
        // the walls: plaster, sooted toward the ceiling, a wine-red dado under a gold line
        for (int e = -1; e <= 1; e += 2) {
            side(in, d, e);
            in.solid(Math.min(e * HALF, e * (HALF + w)), 0f, Math.max(e * HALF, e * (HALF + w)), DEEP, tall);
            float v = e < 0 ? w * 0.5f : DEEP - w * 0.5f, iv = e < 0 ? w : DEEP - w;
            in.box(d, 0f, f + HIGH * 0.5f, v, HALF + w, HIGH * 0.5f, w * 0.5f, PLASTER, DrawList.STONE);
            in.box(d, 0f, f + 0.75f, iv - e * 0.02f, HALF, 0.75f, 0.02f, WINE, DrawList.PAINT);
            in.box(d, 0f, f + 1.54f, iv - e * 0.03f, HALF, 0.04f, 0.03f, GOLD, DrawList.GOLD);
            in.solid(-(HALF + w), Math.min(v - w * 0.5f, v), HALF + w, v + w * 0.5f, tall);
        }
        ceiling(in, d);
        dome(in, d, rnd);
        for (int e = -1; e <= 1; e += 2) {
            arcade(in, d, true, e * NAVE, V0, V1, 5, true);
            arcade(in, d, false, e < 0 ? V0 : V1, -NAVE, NAVE, 3, false);
        }
        // the upper gallery's floor, round the nave
        float fy = f + (TOP_0 + UPPER) * 0.5f, fh = (UPPER - TOP_0) * 0.5f;
        for (int e = -1; e <= 1; e += 2) {
            in.box(d, e * (NAVE + HALF) * 0.5f, fy, DEEP * 0.5f, (HALF - NAVE) * 0.5f, fh, DEEP * 0.5f - w, SHADE, DrawList.STONE);
            in.slab(Math.min(e * NAVE, e * HALF), w, Math.max(e * NAVE, e * HALF), DEEP - w, f + TOP_0, f + UPPER);
            float a = e < 0 ? w : V1, b = e < 0 ? V0 : DEEP - w;
            in.box(d, 0f, fy, (a + b) * 0.5f, NAVE, fh, (b - a) * 0.5f, SHADE, DrawList.STONE);
            in.slab(-NAVE, a, NAVE, b, f + TOP_0, f + UPPER);
        }
        door(in, d, rnd);
        lantern(in, d, rnd);
        for (float[] q : FALLEN) fallen(in, d, q[0], q[1], rnd);
        niche(in, d);
        in.done();
        return in;
    }

    /** A long wall: plaster, the dado, tall windows above grey with smoke, frames along it below, their pictures black. */
    private static void side(Indoors in, DrawList d, int e) {
        float f = Indoors.FLOOR, w = Indoors.WALL, iu = e * (HALF - 0.02f), bay = (V1 - V0) / 5f;
        in.box(d, e * (HALF + w * 0.5f), f + HIGH * 0.5f, DEEP * 0.5f, w * 0.5f, HIGH * 0.5f, DEEP * 0.5f, PLASTER, DrawList.STONE);
        in.box(d, iu, f + 0.75f, DEEP * 0.5f, 0.02f, 0.75f, DEEP * 0.5f - w, WINE, DrawList.PAINT);
        in.box(d, e * (HALF - 0.03f), f + 1.54f, DEEP * 0.5f, 0.03f, 0.04f, DEEP * 0.5f - w, GOLD, DrawList.GOLD);
        for (int k = 0; k < 5; k++) {
            float v = V0 + bay * (k + 0.5f), tone = (k + (e > 0 ? 1 : 0)) % 2;
            float pw = tone > 0 ? 0.95f : 0.68f, ph = tone > 0 ? 0.62f : 0.86f, y = f + 2.9f;
            in.box(d, e * (HALF - 0.05f), y, v, 0.05f, ph + 0.12f, pw + 0.12f, 0xA8823A, DrawList.GOLD);
            in.box(d, e * (HALF - 0.09f), y, v, 0.03f, ph, pw, CHAR, DrawList.PLAIN);
            in.box(d, e * (HALF - 0.11f), y - ph * 0.45f, v, 0.02f, ph * 0.35f, pw * 0.8f, 0x35291F, DrawList.PLAIN);
            // the window over it, on the upper tier
            float wy = f + UPPER + 2.3f;
            in.box(d, e * (HALF - 0.03f), wy, v, 0.03f, 1.75f, 0.85f, STONE, DrawList.STONE);
            in.box(d, e * (HALF - 0.06f), wy, v, 0.02f, 1.6f, 0.7f, 0xA9927A, DrawList.GLOW);
            in.box(d, e * (HALF - 0.08f), wy, v, 0.02f, 1.6f, 0.035f, SOOT, DrawList.PAINT);
            for (int q = -1; q <= 1; q++) in.box(d, e * (HALF - 0.08f), wy + q * 0.8f, v, 0.02f, 0.03f, 0.7f, SOOT, DrawList.PAINT);
        }
    }

    /** The flat ceiling round the dome's opening, its rim a ring of gold and stone. */
    private static void ceiling(Indoors in, DrawList d) {
        float f = Indoors.FLOOR, y = f + HIGH + 0.15f, w = Indoors.WALL;
        in.box(d, 0f, y, (MID - DOME_R) * 0.5f, HALF + w, 0.15f, (MID - DOME_R) * 0.5f, 0x8E7355, DrawList.PLAIN);
        in.box(d, 0f, y, (MID + DOME_R + DEEP) * 0.5f, HALF + w, 0.15f, (DEEP - MID - DOME_R) * 0.5f, 0x8E7355, DrawList.PLAIN);
        int n = 16;
        float step = DOME_R / n;
        for (int k = -n; k < n; k++) {
            float v = (k + 0.5f) * step, near = Math.abs(v) - step * 0.5f, edge = (float) Math.sqrt(DOME_R * DOME_R - near * near);
            for (int e = -1; e <= 1; e += 2) in.box(d, e * (edge + HALF + w) * 0.5f, y, MID + v, (HALF + w - edge) * 0.5f, 0.15f, step * 0.5f, 0x8E7355, DrawList.PLAIN);
        }
        ring(in, d, DOME_R, f + HIGH - 0.02f, 0.2f, 0.16f, STONE, DrawList.STONE);
        ring(in, d, DOME_R - 0.12f, f + HIGH + 0.2f, 0.12f, 0.08f, GOLD, DrawList.GOLD);
        ring(in, d, DOME_R - 0.05f, f + HIGH + DRUM, 0.2f, 0.12f, STONE, DrawList.STONE);
        ring(in, d, DOME_R - 0.18f, f + HIGH + DRUM + 0.18f, 0.12f, 0.06f, GOLD, DrawList.GOLD);
    }

    /** A thin ring lying level round the dome's middle. */
    private static void ring(Indoors in, DrawList d, float r, float y, float thick, float hh, int color, int mat) {
        int n = 32;
        for (int k = 0; k < n; k++) {
            float a = (float) (2 * Math.PI) * (k + 0.5f) / n;
            slab(in, d, (float) Math.sin(a) * r, y, MID + (float) Math.cos(a) * r, a, 0f, r * (float) Math.tan(Math.PI / n) + 0.02f, hh, thick, color, mat);
        }
    }

    /**
     * A plate on the round wall of the drum or the dome: at (u, y, v), facing in along the angle a
     * and leaned back up by phi (0 upright); so wide round, so high, so thick (halves).
     */
    private static void slab(Indoors in, DrawList d, float u, float y, float v, float a, float phi, float round, float high, float thick, int color, float mat) {
        float ox = in.wx(0f, 0f), oz = in.wz(0f, 0f), su = (float) Math.sin(a), sv = (float) Math.cos(a), cp = (float) Math.cos(phi), sp = (float) Math.sin(phi);
        // round: the tangent; up along the slope; out along its normal
        float tx = in.wx(sv, -su) - ox, tz = in.wz(sv, -su) - oz, rx = in.wx(su, sv) - ox, rz = in.wz(su, sv) - oz;
        d.box(in.wx(u, v), y, in.wz(u, v), round, high, thick, new float[] {tx, -rx * sp, rx * cp, 0f, cp, sp, tz, -rz * sp, rz * cp}, color, mat);
    }

    /** The drum with its windows; the dome over it, night blue, darker to the top, gold stars on it; a hole at its head, its edge broken and black. */
    private static void dome(Indoors in, DrawList d, Random rnd) {
        float y0 = Indoors.FLOOR + HIGH + 0.2f;
        int n = 32;
        for (int k = 0; k < n; k++) {
            float a = (float) (2 * Math.PI) * (k + 0.5f) / n, su = (float) Math.sin(a), sv = (float) Math.cos(a), half = DOME_R * (float) Math.tan(Math.PI / n) + 0.03f;
            slab(in, d, su * (DOME_R + 0.15f), y0 + DRUM * 0.5f, MID + sv * (DOME_R + 0.15f), a, 0f, half, DRUM * 0.5f, 0.12f, 0xD9C29A, DrawList.PLAIN);
            if (k % 4 == 1) {
                // a window, between this plate and the next
                float b = (float) (2 * Math.PI) * (k + 1f) / n, bu = (float) Math.sin(b), bv = (float) Math.cos(b);
                slab(in, d, bu * DOME_R, y0 + 1.95f, MID + bv * DOME_R, b, 0f, 0.62f, 1.35f, 0.03f, STONE, DrawList.STONE);
                slab(in, d, bu * (DOME_R - 0.05f), y0 + 1.95f, MID + bv * (DOME_R - 0.05f), b, 0f, 0.48f, 1.2f, 0.03f, 0xD8D2C4, DrawList.GLOW);
                slab(in, d, bu * (DOME_R - 0.09f), y0 + 1.95f, MID + bv * (DOME_R - 0.09f), b, 0f, 0.03f, 1.2f, 0.03f, SOOT, DrawList.PAINT);
            }
            if (k % 4 == 3) {
                float b = (float) (2 * Math.PI) * (k + 1f) / n, bu = (float) Math.sin(b), bv = (float) Math.cos(b);
                slab(in, d, bu * (DOME_R - 0.02f), y0 + 1.95f, MID + bv * (DOME_R - 0.02f), b, 0f, 0.22f, 1.7f, 0.06f, BLUE, DrawList.PAINT);
                slab(in, d, bu * (DOME_R - 0.06f), y0 + 1.95f, MID + bv * (DOME_R - 0.06f), b, 0f, 0.09f, 1.5f, 0.05f, GOLD, DrawList.GOLD);
            }
        }
        float base = y0 + DRUM, top = (float) Math.acos(HOLE / DOME_R);
        int rows = 9;
        for (int j = 0; j < rows; j++) {
            float p0 = top * j / rows, p1 = top * (j + 1f) / rows, p = (p0 + p1) * 0.5f;
            float r = DOME_R * (float) Math.cos(p), y = base + DOME * (float) Math.sin(p);
            float dr = DOME_R * ((float) Math.cos(p0) - (float) Math.cos(p1)), dy = DOME * ((float) Math.sin(p1) - (float) Math.sin(p0));
            float len = (float) Math.sqrt(dr * dr + dy * dy) * 0.5f, lean = (float) Math.atan2(dr, dy);
            for (int k = 0; k < n; k++) {
                // the last rows broken out here and there
                if (j == rows - 1 && rnd.nextFloat() < 0.45f || j == rows - 2 && rnd.nextFloat() < 0.12f) continue;
                float a = (float) (2 * Math.PI) * (k + 0.5f) / n, burn = j < rows - 3 ? 0f : (j - rows + 4) * 0.22f + rnd.nextFloat() * 0.18f;
                int c = Street.mix(Street.mix(BLUE, NIGHT, (j + 0.5f) / rows), CHAR, burn);
                slab(in, d, (float) Math.sin(a) * (r + 0.1f), y, MID + (float) Math.cos(a) * (r + 0.1f), a, lean,
                        DOME_R * (float) Math.cos(p0) * (float) Math.tan(Math.PI / n) + 0.02f, len + 0.04f, 0.1f, c, DrawList.PLAIN);
            }
        }
        // the stars, spread evenly over it, of three sizes; each two small plates crossed
        int stars = 96;
        for (int k = 0; k < stars; k++) {
            float p = (float) Math.asin(0.06f + 0.86f * (k + 0.5f) / stars), a = k * 2.39996f;
            if (p > top * 0.93f) continue;
            float r = DOME_R * (float) Math.cos(p) - 0.04f, y = base + DOME * (float) Math.sin(p);
            float size = k % 7 == 0 ? 0.17f : k % 3 == 0 ? 0.12f : 0.085f;
            float lean = (float) Math.atan2(DOME_R * Math.sin(p), DOME * Math.cos(p));
            star(in, d, (float) Math.sin(a) * r, y, MID + (float) Math.cos(a) * r, a, lean, size);
        }
        // what is left of the hole's edge: broken ribs, black
        for (int k = 0; k < 11; k++) {
            float a = (float) (2 * Math.PI) * (k + rnd.nextFloat() * 0.6f) / 11f, r = HOLE + 0.1f - rnd.nextFloat() * 0.35f;
            slab(in, d, (float) Math.sin(a) * r, base + DOME * 0.955f + rnd.nextFloat() * 0.1f, MID + (float) Math.cos(a) * r, a, 1.25f + rnd.nextFloat() * 0.4f,
                    0.05f + rnd.nextFloat() * 0.06f, 0.25f + rnd.nextFloat() * 0.3f, 0.05f, CHAR, DrawList.PLAIN);
        }
    }

    /** A star on the dome: four long points and four short. */
    private static void star(Indoors in, DrawList d, float u, float y, float v, float a, float lean, float s) {
        slab(in, d, u, y, v, a, lean, s, s * 0.2f, 0.012f, 0xF2C65A, DrawList.GLOW);
        slab(in, d, u, y, v, a, lean, s * 0.2f, s, 0.012f, 0xF2C65A, DrawList.GLOW);
        slab(in, d, u, y, v, a, lean, s * 0.38f, s * 0.38f, 0.016f, 0xFFE08A, DrawList.GLOW);
    }

    /**
     * Two tiers of arches along a line: along in at the place across, or along across at the place
     * in; from b0 to b1, in so many bays. The columns at its ends are the line's own only if ends.
     */
    private static void arcade(Indoors in, DrawList d, boolean alongV, float at, float b0, float b1, int bays, boolean ends) {
        float f = Indoors.FLOOR, bay = (b1 - b0) / bays, thick = 0.24f;
        for (int t = 0; t < 2; t++) {
            float y0 = f + (t == 0 ? 0f : UPPER), spring = y0 + (t == 0 ? SPRING_0 : SPRING_1), top = f + (t == 0 ? TOP_0 : TOP_1), cr = t == 0 ? 0.25f : 0.2f;
            float ra = bay * 0.5f - 0.36f;
            for (int k = 0; k <= bays; k++) {
                if (!ends && (k == 0 || k == bays)) continue;
                float b = b0 + bay * k;
                bar(in, d, alongV, at, y0 + 0.14f, b, 0.36f, 0.14f, 0.36f, STONE);
                bar(in, d, alongV, at, y0 + 0.33f, b, 0.3f, 0.05f, 0.3f, SHADE);
                rod(in, d, alongV ? at : b, (y0 + 0.38f + spring - 0.42f) * 0.5f, alongV ? b : at, cr, (spring - 0.42f - y0 - 0.38f) * 0.5f, t == 0 ? 0xD8C6A4 : 0xE6DABF);
                bar(in, d, alongV, at, spring - 0.34f, b, 0.27f, 0.06f, 0.27f, GOLD);
                bar(in, d, alongV, at, spring - 0.2f, b, 0.33f, 0.08f, 0.33f, STONE);
                bar(in, d, alongV, at, spring - 0.06f, b, 0.38f, 0.06f, 0.38f, STONE);
                // the wall between two arches, and at the line's end
                bar(in, d, alongV, at, (spring + top) * 0.5f, b, thick, (top - spring) * 0.5f, 0.37f, PLASTER);
                if (t == 0) {
                    float u = alongV ? at : b, v = alongV ? b : at;
                    in.solid(u - 0.34f, v - 0.34f, u + 0.34f, v + 0.34f, f + TOP_0);
                }
            }
            for (int k = 0; k < bays; k++) {
                float mid = b0 + bay * (k + 0.5f);
                // the wall over the arch, in strips down to its curve
                int n = 10;
                for (int q = 0; q < n; q++) {
                    float x0 = -ra + 2f * ra * q / n, x1 = x0 + 2f * ra / n, near = Math.min(Math.abs(x0), Math.abs(x1));
                    float low = spring + (float) Math.sqrt(Math.max(0f, ra * ra - near * near));
                    bar(in, d, alongV, at, (low + top) * 0.5f, mid + (x0 + x1) * 0.5f, thick, (top - low) * 0.5f, ra / n, PLASTER);
                }
                // the arch's own stones, every other darker, the keystone gold
                int m = 11;
                for (int q = 0; q < m; q++) {
                    float a = (float) Math.PI * ((q + 0.5f) / m - 0.5f), r = ra + 0.06f, x = (float) Math.sin(a) * r, y = spring + (float) Math.cos(a) * r;
                    tilted(in, d, alongV, at, y, mid + x, 0.29f, 0.12f, r * (float) Math.tan(Math.PI / (2 * m)) + 0.02f, a, q == m / 2 ? GOLD : q % 2 == 0 ? STONE : 0xC98F62, q == m / 2 ? DrawList.GOLD : DrawList.STONE);
                }
            }
            // the band over the tier; on the upper floor, a balustrade
            float mid = (b0 + b1) * 0.5f, half = (b1 - b0) * 0.5f + thick;
            bar(in, d, alongV, at, top + 0.08f, mid, thick + 0.12f, 0.08f, half, GOLD);
            bar(in, d, alongV, at, t == 0 ? f + (TOP_0 + UPPER) * 0.5f + 0.05f : top + 0.35f, mid, thick + 0.07f, t == 0 ? 0.22f : 0.2f, half, STONE);
            if (t == 1) {
                bar(in, d, alongV, at, y0 + 0.95f, mid, 0.13f, 0.06f, half, STONE);
                int n = Math.round((b1 - b0) / 0.46f);
                for (int k = 0; k < n; k++) {
                    float b = b0 + (b1 - b0) * (k + 0.5f) / n;
                    rod(in, d, alongV ? at : b, y0 + 0.45f, alongV ? b : at, 0.065f, 0.45f, STONE);
                }
                // the wall on up to the ceiling, blue with a gold line
                bar(in, d, alongV, at, (top + 0.55f + f + HIGH) * 0.5f, mid, thick, (f + HIGH - top - 0.55f) * 0.5f, half, BLUE);
                bar(in, d, alongV, at, f + HIGH - 0.35f, mid, thick + 0.05f, 0.05f, half, GOLD);
            }
        }
    }

    /** A block of an arcade: at the line, so high, so far along; half through it, half up, half along. */
    private static void bar(Indoors in, DrawList d, boolean alongV, float at, float y, float b, float through, float hy, float along, int color) {
        int mat = color == GOLD ? DrawList.GOLD : color == BLUE || color == PLASTER ? DrawList.PLAIN : DrawList.STONE;
        if (alongV) in.box(d, at, y, b, through, hy, along, color, mat);
        else in.box(d, b, y, at, along, hy, through, color, mat);
    }

    /** The same turned by a in the line's own plane (an arch's stone). */
    private static void tilted(Indoors in, DrawList d, boolean alongV, float at, float y, float b, float through, float hy, float along, float a, int color, int mat) {
        float ox = in.wx(0f, 0f), oz = in.wz(0f, 0f), c = (float) Math.cos(a), s = (float) Math.sin(a);
        float lx = (alongV ? in.wx(0f, 1f) : in.wx(1f, 0f)) - ox, lz = (alongV ? in.wz(0f, 1f) : in.wz(1f, 0f)) - oz;
        float u = alongV ? at : b, v = alongV ? b : at;
        // along the arch; out from its middle; through the wall
        d.box(in.wx(u, v), y, in.wz(u, v), along, hy, through, new float[] {lx * c, lx * s, lz, -s, c, 0f, lz * c, lz * s, -lx}, color, mat);
    }

    private static final float[] UPRIGHT = {0f, 1f, 0f, 1f, 0f, 0f, 0f, 0f, 1f};

    /** An upright round shaft. */
    private static void rod(Indoors in, DrawList d, float u, float y, float v, float r, float hy, int color) {
        d.ellipsoid(in.wx(u, v), y, in.wz(u, v), hy, r, r, UPRIGHT, color, DrawList.ROD);
    }

    /** The front door: a heap of its own stones, two burnt beams across it, a dull glow between them. */
    private static void door(Indoors in, DrawList d, Random rnd) {
        float f = Indoors.FLOOR;
        in.box(d, 0f, f + 2.1f, Indoors.WALL + 0.02f, 1.9f, 2.1f, 0.02f, 0x160F0D, DrawList.PLAIN);
        for (int k = 0; k < 46; k++) {
            float s = 0.16f + rnd.nextFloat() * 0.34f, u = (rnd.nextFloat() + rnd.nextFloat() - 1f) * 2.9f, near = rnd.nextFloat();
            float y = f + (1f - near) * (3.6f - Math.abs(u) * 0.9f) * rnd.nextFloat() + s * 0.5f, v = Indoors.WALL + 0.3f + near * 1.7f;
            rubble(in, d, u, y, v, s, rnd, k % 4 == 0 ? SOOT : k % 3 == 0 ? SHADE : 0xB8A078);
        }
        beam(in, d, -0.6f, f + 1.7f, 1.3f, 2.4f, 0.5f, 0.35f);
        beam(in, d, 0.9f, f + 1.2f, 1.7f, 2.0f, -0.62f, -0.2f);
        in.solid(-3.2f, 0f, 3.2f, 2.3f, f + 4f);
    }

    /** The dome's lantern on the floor where it came down: its cap of tiles on its side, its columns about it, tiles and stars broken round it. */
    private static void lantern(Indoors in, DrawList d, Random rnd) {
        float f = Indoors.FLOOR, u = LANTERN_U, v = LANTERN_V;
        for (int k = 0; k < 30; k++) {
            float a = rnd.nextFloat() * 6.283f, r = 0.4f + rnd.nextFloat() * 1.5f, s = 0.05f + rnd.nextFloat() * 0.2f;
            rubble(in, d, u + (float) Math.sin(a) * r, f + s * 0.5f, v + (float) Math.cos(a) * r, s, rnd, k % 3 == 0 ? BLUE : k % 5 == 0 ? GOLD : SHADE);
        }
        // the cap, eight ribs of a small dome lying over
        for (int j = 0; j < 4; j++) {
            float r = 0.95f * (float) Math.cos(j * 0.36f), up = j * 0.3f;
            for (int k = 0; k < 8; k++) {
                float a = k * (float) (Math.PI / 4);
                slab(in, d, u + (float) Math.sin(a) * r, f + 0.45f + up, v + (float) Math.cos(a) * r * 0.9f, a, 0.25f + j * 0.33f, r * 0.42f, 0.2f, 0.05f,
                        Street.mix(k % 2 == 0 ? BLUE : 0x3D78BC, CHAR, 0.15f + rnd.nextFloat() * 0.35f), DrawList.PLAIN);
            }
        }
        rubble(in, d, u, f + 0.3f, v, 0.75f, rnd, SHADE);
        in.box(d, u + 0.1f, f + 1.72f, v, 0.035f, 0.42f, 0.035f, GOLD, DrawList.GOLD);
        in.ball(d, u + 0.1f, f + 1.75f, v, 0.14f, GOLD, DrawList.RUBBER);
        in.solid(u - LANTERN_R * 0.85f, v - LANTERN_R * 0.85f, u + LANTERN_R * 0.85f, v + LANTERN_R * 0.85f, f + 1.6f);
    }

    /** Across the way behind the columns: burnt beams down from the gallery, stones under them. */
    private static void fallen(Indoors in, DrawList d, float e, float v, Random rnd) {
        float f = Indoors.FLOOR, u = e * (NAVE + HALF) * 0.5f;
        for (int k = 0; k < 16; k++) {
            float s = 0.12f + rnd.nextFloat() * 0.3f;
            rubble(in, d, u + (rnd.nextFloat() - 0.5f) * 1.9f, f + rnd.nextFloat() * 0.8f + s * 0.4f, v + (rnd.nextFloat() - 0.5f) * 1.5f, s, rnd, k % 3 == 0 ? SOOT : SHADE);
        }
        beam(in, d, u, f + 1.25f, v - 0.2f, 1.7f, e * 0.75f, 0.2f);
        beam(in, d, u + e * 0.2f, f + 1.0f, v + 0.35f, 1.4f, -e * 0.55f, -0.15f);
        in.solid(e > 0 ? NAVE + 0.1f : -HALF, v - 0.8f, e > 0 ? HALF : -NAVE - 0.1f, v + 0.8f, f + 3f);
    }

    /** A burnt beam: its middle, half as long as so, leaned and turned, its ends still red. */
    private static void beam(Indoors in, DrawList d, float u, float y, float v, float half, float lean, float turn) {
        float ox = in.wx(0f, 0f), oz = in.wz(0f, 0f), cl = (float) Math.cos(lean), sl = (float) Math.sin(lean), ct = (float) Math.cos(turn), st = (float) Math.sin(turn);
        float lx = in.wx(ct, st) - ox, lz = in.wz(ct, st) - oz;
        float[] rot = {lx * cl, -lx * sl, -lz, sl, cl, 0f, lz * cl, -lz * sl, lx};
        d.box(in.wx(u, v), y, in.wz(u, v), half, 0.13f, 0.15f, rot, CHAR, DrawList.WOOD);
        for (int k = 0; k < 4; k++) {
            float s = (k - 1.5f) * half * 0.42f;
            d.box(in.wx(u, v) + lx * cl * s, y + sl * s, in.wz(u, v) + lz * cl * s, 0.13f + 0.05f * (k % 2), 0.135f, 0.155f, rot, 0xC2401A, DrawList.material(DrawList.FIRE, 70 + k * 18));
        }
    }

    private static void rubble(Indoors in, DrawList d, float u, float y, float v, float s, Random rnd, int color) {
        float a = rnd.nextFloat() * 3.14f, p = (rnd.nextFloat() - 0.5f) * 1.2f;
        slab(in, d, u, y, v, a, p, s * (0.7f + rnd.nextFloat() * 0.6f), s * (0.35f + rnd.nextFloat() * 0.4f), s * (0.5f + rnd.nextFloat() * 0.4f), color,
                color == GOLD ? DrawList.GOLD : DrawList.STONE);
    }

    /** Where the painting hangs: a red cloth on the wall in a stone surround with a gable, two brass lamps, a rope before it. */
    private static void niche(Indoors in, DrawList d) {
        float f = Indoors.FLOOR, v = DEEP - Indoors.WALL;
        in.box(d, 0f, f + 2.5f, v - 0.03f, 1.45f, 1.75f, 0.03f, 0x9A2430, DrawList.GRAIN);
        for (int e = -1; e <= 1; e += 2) {
            in.box(d, e * 1.52f, f + 0.35f, v - 0.16f, 0.2f, 0.35f, 0.16f, STONE, DrawList.STONE);
            rod(in, d, e * 1.52f, f + 2.4f, v - 0.17f, 0.12f, 1.7f, 0x2C5FA6);
            in.box(d, e * 1.52f, f + 4.18f, v - 0.16f, 0.2f, 0.09f, 0.16f, GOLD, DrawList.GOLD);
            in.box(d, e * 1.08f, f + 3.98f, v - 0.2f, 0.07f, 0.05f, 0.14f, GOLD, DrawList.GOLD);
            in.ball(d, e * 1.08f, f + 3.86f, v - 0.32f, 0.09f, 0xFFE2A0, DrawList.MATTE);
        }
        in.box(d, 0f, f + 4.36f, v - 0.17f, 1.8f, 0.1f, 0.17f, STONE, DrawList.STONE);
        for (int k = 0; k < 4; k++) in.box(d, 0f, f + 4.52f + k * 0.13f, v - 0.14f, 1.6f - k * 0.42f, 0.07f, 0.13f, k % 2 == 0 ? STONE : SHADE, DrawList.STONE);
        // the cloth a little paler where it has hung
        in.box(d, 0f, f + ART_Y, v - 0.07f, ART_W + FRAME * 0.6f, ART_H + FRAME * 0.6f, 0.008f, 0xB8404A, DrawList.GRAIN);
    }

    // ---- as it goes on ----

    /** The heat in the floor, the smoke, the painting on its wall till she has it; she at (u, v). */
    void draw(DrawList d, Indoors in, float u, float v, float time, float taken) {
        float f = Indoors.FLOOR;
        float hottest = 0f;
        int near = -1;
        for (int k = 0; k < SPOTS.length; k++) {
            float[] s = SPOTS[k];
            float du = u - s[0], dv = v - s[1], far = (float) Math.sqrt(du * du + dv * dv) - s[2];
            boolean ash = s[3] > 0.5f;
            // one under ash shows as she comes right up to it
            float shows = ash ? Math.max(0f, Math.min(1f, (1.1f - far) / 1.1f)) : 1f;
            patch(d, in, k, s, breath(k, time), shows, time);
            float lit = shows / (1f + Math.max(0f, far) * 0.6f);
            if (lit > hottest) {
                hottest = lit;
                near = k;
            }
            if (!ash) wisp(d, in, s[0], s[1], time, k);
        }
        if (near >= 0) {
            float[] s = SPOTS[near];
            d.fire[0] = in.wx(s[0], s[1]);
            d.fire[1] = f + 1.1f;
            d.fire[2] = in.wz(s[0], s[1]);
            d.fire[3] = (0.75f + 0.12f * (float) Math.sin(time * 7f) + 0.08f * (float) Math.sin(time * 17f)) * Math.min(1f, 0.3f + hottest);
        }
        if (taken < 1f) onWall(d, in, taken);
    }

    /** A thread of smoke up off one of them: small puffs close after one another, swaying, thinning out over her head; none right by the eye. */
    private static void wisp(DrawList d, Indoors in, float u, float v, float time, int salt) {
        float x = in.wx(u, v), z = in.wz(u, v), high = 4.6f;
        int n = 22;
        for (int k = 0; k < n; k++) {
            float q = (time * 0.13f + k / (float) n + salt * 0.37f) % 1f;
            float up = high * q, sway = 0.05f + 0.34f * q, r = (0.035f + 0.075f * q) * Math.min(1f, q * 8f) * Math.min(1f, (1f - q) * 1.8f);
            float px = x + sway * (float) Math.sin(up * 1.2f - time * 0.7f + salt), pz = z + sway * (float) Math.cos(up * 1f - time * 0.55f + salt * 2f), py = Indoors.FLOOR + 0.1f + up;
            float ex = px - d.eye[0], ez = pz - d.eye[2];
            if (r < 0.015f || ex * ex + ez * ez < 2.2f * 2.2f) continue;
            d.ellipsoid(px, py, pz, r, 0.2f + r, r, null, Street.mix(0x4A4240, 0xA59A92, q), DrawList.MATTE);
        }
    }

    /** One of the places the floor smoulders: flags of it burning through, darker to the edge; under ash, a grey crust. */
    private static void patch(DrawList d, Indoors in, int k, float[] s, float breath, float shows, float time) {
        float f = Indoors.FLOOR, r = s[2] * breath;
        boolean ash = s[3] > 0.5f;
        int n = Math.round(9f + r * 9f);
        // the floor charred round it
        if (!ash || shows > 0.05f)
            for (int q = 0; q < 5; q++) {
                float a = q * 1.2566f + k, off = q == 0 ? 0f : r * 0.42f;
                slabFlat(d, in, s[0] + (float) Math.sin(a) * off, f - 0.004f + q * 0.0016f, s[1] + (float) Math.cos(a) * off, r * (q == 0 ? 0.8f : 0.52f) * (ash ? shows : 1f), a * 0.7f + 0.3f, 0x1E1613, DrawList.STONE);
            }
        for (int q = 0; q < n; q++) {
            float a = q * 2.39996f + k, out = q == 0 ? 0f : r * (float) Math.sqrt(q / (float) n) * 0.95f, own = ((q * 7 + k * 5) % 11) / 10f;
            // (of one under ash, from afar, only a dark flag or two)
            if (ash && shows < 0.05f && q % 7 != 3) continue;
            float pu = s[0] + (float) Math.sin(a) * out, pv = s[1] + (float) Math.cos(a) * out, size = (0.17f + 0.15f * own) * (1.15f - 0.4f * out / r);
            float pulse = 0.5f + 0.5f * (float) Math.sin(time * 1.7f + q * 1.3f + k);
            float hot = (0.8f - 0.4f * out / r + 0.16f * pulse - 0.12f * own) * shows;
            // (each a hair higher than the last, so no two lie in one plane)
            float y = f + 0.012f + (q % 9) * 0.0022f;
            slabFlat(d, in, pu, y, pv, size, a * 1.3f + own, ash ? 0x7A6F62 : 0x3A322E, hot < 0.12f ? DrawList.STONE : DrawList.material(DrawList.FIRE, Math.round(250f * Math.min(1f, hot * 0.86f))));
        }
    }

    private static void slabFlat(DrawList d, Indoors in, float u, float y, float v, float s, float a, int color, float mat) {
        float c = (float) Math.cos(a), q = (float) Math.sin(a);
        d.box(in.wx(u, v), y, in.wz(u, v), s, 0.012f, s * 0.82f, new float[] {c, 0f, q, 0f, 1f, 0f, -q, 0f, c}, color, mat);
    }

    /** The painting in its frame at (x, y, z), the look of it the way yaw, leaned back so. */
    static void painting(DrawList d, float x, float y, float z, float yaw, float lean, float size) {
        // its own -z looks along yaw
        float s = (float) Math.sin(yaw + (float) Math.PI), c = (float) Math.cos(yaw + (float) Math.PI), cl = (float) Math.cos(lean), sl = (float) Math.sin(lean);
        float[] t = {c, s * sl, s * cl, 0f, cl, -sl, -s, c * sl, c * cl};
        float w = ART_W * size, h = ART_H * size, m = FRAME * size;
        d.box(x, y, z, w, h, 0.03f, t, 0xCDB58C, DrawList.CANVAS);
        for (int e = -1; e <= 1; e += 2) {
            part(d, x, y, z, t, e * (w + m * 0.5f), 0f, -0.02f, m * 0.5f, h + m, 0.06f, GOLD);
            part(d, x, y, z, t, 0f, e * (h + m * 0.5f), -0.02f, w, m * 0.5f, 0.06f, GOLD);
            part(d, x, y, z, t, e * (w + 0.015f), 0f, -0.05f, 0.018f, h + 0.02f, 0.035f, 0x8A5E1C);
            part(d, x, y, z, t, 0f, e * (h + 0.015f), -0.05f, w + 0.02f, 0.018f, 0.035f, 0x8A5E1C);
            for (int q = -1; q <= 1; q += 2) part(d, x, y, z, t, e * (w + m * 0.5f), q * (h + m * 0.5f), -0.05f, m * 0.62f, m * 0.62f, 0.06f, 0xF0CC6A);
        }
    }

    private static void part(DrawList d, float x, float y, float z, float[] t, float lx, float ly, float lz, float hx, float hy, float hz, int color) {
        d.box(x + t[0] * lx + t[1] * ly + t[2] * lz, y + t[3] * lx + t[4] * ly + t[5] * lz, z + t[6] * lx + t[7] * ly + t[8] * lz, hx, hy, hz, t, color, DrawList.GOLD);
    }

    /** On its wall; taken down (0 to 1), out off it and down. */
    private static void onWall(DrawList d, Indoors in, float taken) {
        float k = taken * taken * (3f - 2f * taken), v = ART_V - 0.95f * k;
        painting(d, in.wx(0f, v), Indoors.FLOOR + ART_Y - 0.75f * k, in.wz(0f, v), in.heading(0f, -1f), 0.06f * k, 1f - (1f - CARRIED) * k);
    }

    /** The watch on her left hand: a dark strap, its face lit as hot as she is. */
    void worn(DrawList d, Runner r) {
        r.bone("hand_l", wrist);
        float s = (float) Math.sin(r.heading), c = (float) Math.cos(r.heading);
        float[] t = {c, 0f, s, 0f, 1f, 0f, -s, 0f, c};
        // (out to her left of the hand)
        float x = wrist[0] - c * 0.13f, y = wrist[1] + 0.16f, z = wrist[2] + s * 0.13f;
        d.box(x, y, z, 0.05f, 0.1f, 0.12f, t, 0x1B2126, DrawList.PAINT);
        d.box(x - c * 0.045f, y, z + s * 0.045f, 0.015f, 0.075f, 0.09f, t, tone(heat), DrawList.GLOW);
    }

    private final float[] wrist = new float[3];

    /** On her back, held by its frame. */
    static void carried(DrawList d, Runner r) {
        float back = 0.62f, sway = 0.03f * (float) Math.sin(r.stride * 6.28f);
        painting(d, r.x - (float) Math.sin(r.heading) * back, r.y + 1.3f + sway, r.z - (float) Math.cos(r.heading) * back, r.heading + (float) Math.PI, 0.14f, CARRIED);
    }

    /** The light in the hall: the day down through the hole in a pool in the middle, the corners in the smoke. */
    static void light(DrawList d, Indoors in) {
        d.sunColor[0] = 0.34f;
        d.sunColor[1] = 0.33f;
        d.sunColor[2] = 0.36f;
        DrawList.rgb(d.fog, 0x8A6E5C);
        d.fogStart = 5f;
        d.fogScale = 46f;
        d.spot[0] = in.wx(0f, MID);
        d.spot[1] = Indoors.FLOOR + 6f;
        d.spot[2] = in.wz(0f, MID);
        d.spot[3] = 24f;
        d.spot[4] = 0.42f;
    }

    /** For the desktop stand: whether there is a way from where she is set down to the painting clear of all heat; its length, or -1. */
    static int way(Indoors in) {
        float g = 0.2f;
        int w = (int) (2f * HALF / g), h = (int) (DEEP / g);
        int[] far = new int[w * h];
        java.util.Arrays.fill(far, -1);
        java.util.ArrayDeque<Integer> q = new java.util.ArrayDeque<Integer>();
        int s = (int) (ENTER_V / g) * w + (int) (HALF / g);
        far[s] = 0;
        q.add(s);
        float[] p = new float[2];
        while (!q.isEmpty()) {
            int c = q.poll(), cu = c % w, cv = c / w;
            float u = cu * g - HALF, v = cv * g;
            if (v > 22.2f && Math.abs(u) < 0.6f) return far[c];
            int[] next = {c - 1, c + 1, c - w, c + w};
            for (int o : next) {
                if (o < 0 || o >= w * h || far[o] >= 0 || Math.abs(o % w - cu) > 1) continue;
                float ou = (o % w) * g - HALF, ov = (o / w) * g, hot = -9f;
                for (float t = 0f; t < 7f; t += 0.5f) hot = Math.max(hot, at(ou, ov, t));
                if (hot > -0.08f) continue;
                p[0] = in.wx(ou, ov);
                p[1] = in.wz(ou, ov);
                if (in.push(p, Runner.RADIUS + 0.05f, Indoors.FLOOR)) continue;
                far[o] = far[c] + 1;
                q.add(o);
            }
        }
        return -1;
    }
}
