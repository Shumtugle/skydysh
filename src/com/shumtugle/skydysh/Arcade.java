package com.shumtugle.skydysh;

/**
 * The arcade: a hall of game machines in the podium under the stacks' spire, open all night. At the
 * deep of the night the dispatcher sends her there: one of its machines has gone dark, its screen
 * only hissing in grey bands. It stands out in the middle of the hall, its back to the room; she
 * goes round behind it, and its back cover comes open: inside, the coin chute, a token stuck in it
 * (see Chute).
 *
 * As a job, the fifteenth kind, its own story, the night after the navigator. A story: played once.
 *
 * The hall: a room deeper than it is wide, its door in the middle of the podium's south face. The
 * machines stand along the side walls and the back wall, their screens to the room, and in a row
 * across the middle, each on its own; the broken one the middle one of that row. A carpet the
 * colour of the night with bits of colour strewn over it, neon along the ceiling, a change machine
 * and a counter of prizes by the door.
 */
final class Arcade {
    /** Whether mission n is the arcade: the fifteenth kind. */
    static boolean its(int n) {
        return World.kindOf(n) == 15;
    }

    // the steps: to the hall, in it, the back cover open on the chute, the token dropped (the
    // machine comes on), done
    static final int GO = 0, INSIDE = 1, OPEN = 2, SOLVED = 3, DONE = 4;

    // the hall: half its width, its depth, its height
    static final float HALF = 7.5f, DEEP = 16f, HIGH = 4.4f;
    // a machine: half its width, half its depth, its height
    static final float CAB_HALF = 0.38f, CAB_DEEP = 0.36f, CAB_HIGH = 1.9f;
    // the screen: its middle's height over the floor, its half width and height
    static final float SCREEN_Y = 1.42f, SCREEN_HW = 0.29f, SCREEN_HH = 0.25f;
    // the row across the middle: how deep in, how far apart
    static final float ROW_V = 10.4f, ROW_STEP = 2.2f;
    /** How far back from the broken machine's middle its board is (behind it, the hollow under the cover). */
    static final float BOARD_A = -0.12f;
    /** How near behind the broken machine she comes for its back cover to open; how long she stands there. */
    static final float BACK_NEAR = 1.25f, STAND = 0.3f;

    // every machine: across, in, which way it faces (along u, along v), its colour
    static final float[] CU, CV, FU, FV;
    static final int[] COLOR;
    /** Which of them is the broken one. */
    static final int BROKEN;

    static {
        java.util.ArrayList<float[]> m = new java.util.ArrayList<float[]>();
        float side = HALF - CAB_DEEP - 0.04f;
        // along the side walls, the screens to the room
        for (float v = 3.6f; v < DEEP - 2.4f; v += 2f * CAB_HALF + 0.08f) {
            m.add(new float[] {-side, v, 1f, 0f});
            m.add(new float[] {side, v, -1f, 0f});
        }
        // along the back wall, to the door
        float back = DEEP - Indoors.WALL - CAB_DEEP - 0.04f;
        for (float u = -HALF + 1.6f; u < HALF - 1.5f; u += 2f * CAB_HALF + 0.08f) m.add(new float[] {u, back, 0f, -1f});
        // the row across the middle, each on its own, to the door; the broken one in the middle of it
        int broken = 0;
        for (int k = -2; k <= 2; k++) {
            if (k == 0) broken = m.size();
            m.add(new float[] {k * ROW_STEP, ROW_V, 0f, -1f});
        }
        BROKEN = broken;
        int n = m.size();
        CU = new float[n];
        CV = new float[n];
        FU = new float[n];
        FV = new float[n];
        COLOR = new int[n];
        for (int k = 0; k < n; k++) {
            float[] a = m.get(k);
            CU[k] = a[0];
            CV[k] = a[1];
            FU[k] = a[2];
            FV[k] = a[3];
            COLOR[k] = Stacks.NEON[(k * 7 + 3) % Stacks.NEON.length];
        }
    }

    int step = GO;
    float clock, doneAt = -1f;
    private float stood;
    /** When the machine came on, by the job's clock. */
    float solvedAt = -1f;
    /** The coin chute inside the broken machine. */
    final Chute chute = new Chute(STORY);
    /** The job's chute, laid once and kept (see Chute(String)): seven touches at the fewest, two gear pairs, three touches on gears. */
    static final String STORY = "2 2 03 20 11 21r 22 22 10 12 20d 12 22 20";

    /** The hall as it is once its job is done: every machine going, every back shut. */
    static Arcade fixed() {
        Arcade a = new Arcade();
        a.step = DONE;
        return a;
    }

    boolean over() {
        return step == DONE;
    }

    /** Whether the back cover is open. */
    boolean open() {
        return step >= OPEN;
    }

    // what happened in a frame: nothing, the cover came open, the knot out and the machine on
    static final int NOTHING = 0, OPENED = 1, CAME_ON = 2;

    /** A frame of the job: in the hall or not; behind the broken machine long enough, its cover opens. */
    int update(float dt, boolean inHall, Indoors in, Runner r) {
        clock += dt;
        if (step == GO && inHall) step = INSIDE;
        if (step == INSIDE && !inHall) step = GO;
        if (step == INSIDE && behind(in, r)) {
            stood += dt;
            if (stood >= STAND) {
                step = OPEN;
                return OPENED;
            }
        } else stood = 0f;
        if (step == OPEN) {
            chute.update(dt);
            if (chute.left) {
                // gone back from it unopened: the cover shut again, to be opened again from behind
                chute.left = false;
                step = INSIDE;
                stood = -1.5f;
                return NOTHING;
            }
            if (chute.done()) {
                step = SOLVED;
                solvedAt = clock;
                return CAME_ON;
            }
        }
        return NOTHING;
    }

    /** Whether she stands on foot behind the broken machine, near its back. */
    static boolean behind(Indoors in, Runner r) {
        if (in == null || r.inAir()) return false;
        float u = in.u(r.x, r.z), v = in.v(r.x, r.z);
        float du = u - CU[BROKEN], dv = v - CV[BROKEN];
        return dv > CAB_DEEP && dv < CAB_DEEP + BACK_NEAR && Math.abs(du) < CAB_HALF + 0.35f;
    }

    /** Where she is led in the hall: round behind the broken machine. */
    static void goal(Indoors in, float[] out) {
        out[0] = in.wx(CU[BROKEN], CV[BROKEN] + CAB_DEEP + 0.7f);
        out[1] = in.wz(CU[BROKEN], CV[BROKEN] + CAB_DEEP + 0.7f);
    }

    // ---- the hall, built once ----

    /** The hall's own things, into its still list: the carpet, the neon, the machines, the change machine and the prizes. */
    static void furnish(Indoors in) {
        DrawList d = in.still();
        float f = Indoors.FLOOR, half = in.half, deep = in.deep, top = f + in.high, w = Indoors.WALL;
        // the carpet: the night's blue, bits of colour strewn over it
        in.box(d, 0f, f + 0.004f, deep * 0.5f, half, 0.004f, deep * 0.5f - w, 0x1A1E3E, DrawList.GRAIN);
        java.util.Random r = new java.util.Random(0xA4CADEL);
        for (int k = 0; k < 140; k++) {
            float u = (r.nextFloat() * 2f - 1f) * (half - 0.2f), v = w + 0.2f + r.nextFloat() * (deep - 2f * w - 0.4f);
            int c = Stacks.NEON[r.nextInt(Stacks.NEON.length)];
            boolean along = r.nextBoolean();
            in.box(d, u, f + 0.009f, v, along ? 0.09f : 0.025f, 0.002f, along ? 0.025f : 0.09f, Street.scale(c, 0.7f), DrawList.PLAIN);
        }
        // neon along the ceiling: two lines down the hall, one across over the door and the back row
        for (int e = -1; e <= 1; e += 2)
            in.box(d, e * (half * 0.45f), top - 0.08f, deep * 0.5f, 0.03f, 0.03f, deep * 0.5f - 1.2f, e < 0 ? 0xFF2E9A : 0x2EE8FF, DrawList.GLOW);
        in.box(d, 0f, top - 0.08f, 1.2f, half * 0.45f, 0.03f, 0.03f, 0xA86BFF, DrawList.GLOW);
        in.box(d, 0f, top - 0.08f, deep - 1.2f, half * 0.45f, 0.03f, 0.03f, 0xA86BFF, DrawList.GLOW);
        // a strip of neon round the walls at the height of the machines' tops
        for (int e = -1; e <= 1; e += 2)
            in.box(d, e * (half - 0.02f), f + 2.35f, deep * 0.5f, 0.02f, 0.025f, deep * 0.5f - w - 0.4f, 0xFFB23A, DrawList.GLOW);
        in.box(d, 0f, f + 2.35f, deep - w - 0.02f, half - 0.4f, 0.025f, 0.02f, 0xFFB23A, DrawList.GLOW);
        // the machines
        for (int k = 0; k < CU.length; k++) {
            cabinet(d, in, k);
            float hu = Math.abs(FU[k]) * CAB_DEEP + Math.abs(FV[k]) * CAB_HALF, hv = Math.abs(FV[k]) * CAB_DEEP + Math.abs(FU[k]) * CAB_HALF;
            in.solid(CU[k] - hu - 0.05f, CV[k] - hv - 0.05f, CU[k] + hu + 0.05f, CV[k] + hv + 0.05f, f + CAB_HIGH);
        }
        // by the door on the left, the change machine; on the right, the counter of prizes, its glass lit
        float cu = -half + 0.45f, cv = 1.6f;
        in.box(d, cu, f + 0.9f, cv, 0.35f, 0.9f, 0.4f, 0x8A8E96, DrawList.POLISHED);
        in.box(d, cu + 0.36f, f + 1.3f, cv, 0.01f, 0.25f, 0.28f, 0x2EE8FF, DrawList.GLOW);
        in.box(d, cu + 0.37f, f + 0.8f, cv, 0.02f, 0.08f, 0.16f, 0x2A2C30, DrawList.PLAIN);
        in.solid(cu - 0.4f, cv - 0.45f, cu + 0.4f, cv + 0.45f, f + 1.8f);
        float pu = half - 0.9f, pv = 2.2f;
        in.box(d, pu, f + 0.45f, pv, 0.45f, 0.45f, 1.2f, 0x3A2A4A, DrawList.WOOD);
        in.box(d, pu, f + 1.05f, pv, 0.42f, 0.15f, 1.15f, 0x9AD8FF, DrawList.GLASS);
        for (int k = 0; k < 8; k++)
            in.box(d, pu + ((k & 1) == 0 ? -0.18f : 0.16f), f + 0.98f, pv - 0.9f + k * 0.26f, 0.08f, 0.07f, 0.08f, Stacks.NEON[(k * 5) % Stacks.NEON.length], DrawList.PAINT);
        in.box(d, pu, f + 1.22f, pv, 0.42f, 0.02f, 1.15f, 0xFF2E9A, DrawList.GLOW);
        in.solid(pu - 0.5f, pv - 1.25f, pu + 0.5f, pv + 1.25f, f + 1.25f);
    }

    /** A box of machine k: so far along the way it faces (out from its middle) and across it, so high; so big each way. */
    private static void part(DrawList d, Indoors in, int k, float along, float across, float y, float ha, float hp, float hy, int color, float mat) {
        float fu = FU[k], fv = FV[k], pu = fv, pv = -fu;
        in.box(d, CU[k] + fu * along + pu * across, y, CV[k] + fv * along + pv * across,
                Math.abs(fu) * ha + Math.abs(pu) * hp, hy, Math.abs(fv) * ha + Math.abs(pv) * hp, color, mat);
    }

    /** A machine: its dark body, the art on its sides, its marquee lit, the control panel, the screen's frame, the coin door. */
    private static void cabinet(DrawList d, Indoors in, int k) {
        float f = Indoors.FLOOR;
        int c = COLOR[k];
        if (k != BROKEN) part(d, in, k, 0f, 0f, f + CAB_HIGH * 0.5f, CAB_DEEP, CAB_HALF, CAB_HIGH * 0.5f, 0x1C1A24, DrawList.PAINT);
        else {
            // the broken one hollow behind: its front solid down to the board, a shell round the board behind it
            part(d, in, k, (CAB_DEEP + BOARD_A) * 0.5f, 0f, f + CAB_HIGH * 0.5f, (CAB_DEEP - BOARD_A) * 0.5f, CAB_HALF, CAB_HIGH * 0.5f, 0x1C1A24, DrawList.PAINT);
            float sh = (CAB_DEEP + BOARD_A) * 0.5f, sa = BOARD_A - sh;
            for (int e = -1; e <= 1; e += 2)
                part(d, in, k, sa, e * (CAB_HALF - 0.015f), f + CAB_HIGH * 0.5f, sh, 0.015f, CAB_HIGH * 0.5f, 0x1C1A24, DrawList.PAINT);
            part(d, in, k, sa, 0f, f + CAB_HIGH - 0.02f, sh, CAB_HALF, 0.02f, 0x1C1A24, DrawList.PAINT);
            part(d, in, k, sa, 0f, f + 0.15f, sh, CAB_HALF, 0.15f, 0x1C1A24, DrawList.PAINT);
        }
        for (int e = -1; e <= 1; e += 2)
            part(d, in, k, -0.02f, e * (CAB_HALF + 0.008f), f + 0.95f, CAB_DEEP - 0.04f, 0.008f, 0.78f, Street.scale(c, 0.55f), DrawList.PAINT);
        // the kick panel and the coin door with its slot lit
        part(d, in, k, CAB_DEEP + 0.006f, 0f, f + 0.42f, 0.006f, CAB_HALF - 0.04f, 0.38f, Street.scale(c, 0.35f), DrawList.PAINT);
        part(d, in, k, CAB_DEEP + 0.014f, 0f, f + 0.52f, 0.008f, 0.1f, 0.13f, 0x8A8A90, DrawList.POLISHED);
        part(d, in, k, CAB_DEEP + 0.024f, 0f, f + 0.58f, 0.006f, 0.012f, 0.03f, 0xFF3A3A, DrawList.GLOW);
        // the control panel: a ledge out from the front, two buttons, a stick
        part(d, in, k, CAB_DEEP + 0.15f, 0f, f + 1.0f, 0.15f, CAB_HALF, 0.05f, Street.scale(c, 0.75f), DrawList.PAINT);
        part(d, in, k, CAB_DEEP + 0.17f, 0.06f, f + 1.065f, 0.035f, 0.035f, 0.015f, 0xFF3A3A, DrawList.GLOW);
        part(d, in, k, CAB_DEEP + 0.17f, 0.18f, f + 1.065f, 0.035f, 0.035f, 0.015f, 0xFFD23A, DrawList.GLOW);
        part(d, in, k, CAB_DEEP + 0.17f, -0.16f, f + 1.11f, 0.012f, 0.012f, 0.06f, 0x2A2A30, DrawList.PLAIN);
        part(d, in, k, CAB_DEEP + 0.17f, -0.16f, f + 1.18f, 0.03f, 0.03f, 0.03f, 0xE02A2A, DrawList.PAINT);
        // the screen's black frame; the marquee over it, lit in the machine's colour
        part(d, in, k, CAB_DEEP + 0.004f, 0f, f + SCREEN_Y, 0.004f, SCREEN_HW + 0.05f, SCREEN_HH + 0.06f, 0x0A0A0E, DrawList.PLAIN);
        part(d, in, k, CAB_DEEP - 0.04f, 0f, f + CAB_HIGH - 0.1f, 0.05f, CAB_HALF - 0.02f, 0.09f, c, DrawList.GLOW);
        // the back: a cover with four screws (the broken one's is drawn as it opens: see draw)
        if (k != BROKEN) part(d, in, k, -CAB_DEEP - 0.006f, 0f, f + 1.0f, 0.006f, CAB_HALF - 0.06f, 0.7f, 0x26242E, DrawList.PAINT);
    }

    // ---- what moves, drawn each frame ----

    /**
     * The screens: each machine's game going round by itself, a dim field of its colour with a few
     * bright figures crossing it; the broken one's grey bands hissing, rolling, never the same; its
     * back cover shut, or swung open on its hinge with the chute inside.
     */
    void draw(DrawList d, Indoors in, float time) {
        float f = Indoors.FLOOR, sa = CAB_DEEP + 0.009f, fa = CAB_DEEP + 0.013f;
        for (int k = 0; k < CU.length; k++) {
            if (k == BROKEN && step < SOLVED) continue;
            int c = COLOR[k];
            part(d, in, k, sa, 0f, f + SCREEN_Y, 0.003f, SCREEN_HW, SCREEN_HH, Street.scale(c, 0.22f), DrawList.GLOW);
            // three figures: each across and up and down at its own pace
            for (int q = 0; q < 3; q++) {
                float t = time * (0.35f + 0.13f * ((k * 3 + q) % 5)) + k * 1.7f + q * 2.1f;
                float x = SCREEN_HW * 0.85f * (float) Math.sin(t), y = SCREEN_HH * 0.7f * (float) Math.sin(t * 1.618f + q);
                int col = q == 0 ? 0xFFFFFF : Stacks.NEON[(k + q * 2) % Stacks.NEON.length];
                part(d, in, k, fa, x, f + SCREEN_Y + y, 0.002f, 0.028f, 0.028f, col, DrawList.GLOW);
            }
            // the score along the top: a row of little lit bars
            part(d, in, k, fa, -SCREEN_HW * 0.45f, f + SCREEN_Y + SCREEN_HH * 0.85f, 0.002f, SCREEN_HW * 0.4f, 0.012f, Street.scale(c, 0.9f), DrawList.GLOW);
        }
        if (step < SOLVED) {
            // the broken one: grey bands, rolling, flickering
            int bands = 7;
            float hh = SCREEN_HH / bands, roll = (time * 1.7f) % 1f;
            long frame = (long) (time * 24f);
            for (int b = 0; b < bands; b++) {
                long hsh = (frame * 0x9E3779B97F4A7C15L + b * 0xBF58476D1CE4E5B9L) >>> 40;
                float g = 0.25f + 0.75f * (hsh & 0xFF) / 255f;
                if (b == (int) (roll * bands)) g = 1f;
                int grey = Math.round(g * 0xE8);
                part(d, in, BROKEN, sa, 0f, f + SCREEN_Y - SCREEN_HH + (2f * b + 1f) * hh, 0.003f, SCREEN_HW, hh * 0.92f, grey << 16 | grey << 8 | grey, DrawList.GLOW);
            }
        }
        // the back cover: shut, or open on its hinge (the right edge seen from behind), out square to the back
        float hw = CAB_HALF - 0.03f, cy = f + 1.08f, chh = 0.78f;
        if (step != OPEN) {
            part(d, in, BROKEN, -CAB_DEEP + 0.006f, 0f, cy, 0.006f, hw, chh, 0x26242E, DrawList.PAINT);
            for (int s = 0; s < 4; s++)
                part(d, in, BROKEN, -CAB_DEEP - 0.002f, (s & 1) == 0 ? -hw + 0.05f : hw - 0.05f, cy + ((s & 2) == 0 ? -chh + 0.06f : chh - 0.06f), 0.004f, 0.015f, 0.015f, 0x9A9CA4, DrawList.POLISHED);
        } else {
            // swung open on its hinge at one side, out square to the back
            part(d, in, BROKEN, -CAB_DEEP - hw, -hw - 0.01f, cy, hw, 0.006f, chh, 0x26242E, DrawList.PAINT);
            // inside: the chute's plate, the washers on it in their rows
            part(d, in, BROKEN, BOARD_A - 0.004f, 0f, cy, 0.004f, hw, chh, 0x3A3F46, DrawList.PAINT);
            for (int k = 0; k < Chute.N; k++) {
                float x = ((k % Chute.COLS) - 1f) * 0.17f, y = cy + 0.3f - (k / Chute.COLS) * 0.17f;
                part(d, in, BROKEN, BOARD_A - 0.014f, x, y, 0.008f, 0.07f, 0.07f, chute.meshed(k) ? 0xD9B45A : 0xB9C0C6, DrawList.POLISHED);
            }
        }
    }

    /** Where the broken machine's red button is, in the town: x, y, z into out. */
    static void button(Indoors in, float[] out) {
        int k = BROKEN;
        float along = CAB_DEEP + 0.17f, across = 0.06f, pu = FV[k], pv = -FU[k];
        float u = CU[k] + FU[k] * along + pu * across, v = CV[k] + FV[k] * along + pv * across;
        out[0] = in.wx(u, v);
        out[1] = Indoors.FLOOR + 1.07f;
        out[2] = in.wz(u, v);
    }

    /** How far back from the board the eye is while the chute is open; how much above its middle. */
    static final float EYE_BACK = 0.92f, EYE_UP = 0.05f;

    /** The eye behind the open machine, square to its board (x, y, z, yaw, pitch into e). */
    static void eye(Indoors in, float[] e) {
        float along = BOARD_A - EYE_BACK, bu = CU[BROKEN] + FU[BROKEN] * along, bv = CV[BROKEN] + FV[BROKEN] * along;
        e[0] = in.wx(bu, bv);
        e[1] = Indoors.FLOOR + 1.12f + EYE_UP;
        e[2] = in.wz(bu, bv);
        // looking along the way the machine faces
        e[3] = in.heading(FU[BROKEN], FV[BROKEN]);
        e[4] = 0f;
    }
}
