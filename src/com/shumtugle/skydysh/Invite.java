package com.shumtugle.skydysh;

/**
 * Sofia asking Freedie up to a game of dominoes, the first time: a word over the folders' little
 * table; out of the secretariat and across the hall; up the grand stair; along the gallery to the
 * table by the balustrade, seen from over the hall past the chandeliers, where the two sit down.
 * Told in four angles, the way between them passed over. May be gone past at any time; after the
 * first time there is only the dark between the one table and the other (see World).
 */
final class Invite {
    // the way, across (toward the secretariat's side), in and up: Sofia's, from behind the little
    // table to her chair; Freedie goes the same way behind her, to the other one
    private static final float G = Rooms.GALLERY, HALF = Rooms.GALLERY * 0.5f;
    private static final float[][] WAY = {{6f, 6.5f, 0f}, {5.95f, 7.25f, 0f}, {4.2f, 7.1f, 0f}, {2f, 8.4f, 0f}, {0.9f, 12.2f, 0f}, {0.9f, 13.5f, 0f}, {0.9f, 18f, HALF},
        {0.9f, 19.4f, HALF}, {4.4f, 19.4f, HALF}, {4.4f, 18f, HALF}, {4.4f, 13.5f, G}, {4.4f, 12.75f, G}, {5.75f, 12.4f, G}, {5.9f, DominoTable.V - DominoTable.SOFIA_B, G}, {6.35f, DominoTable.V - DominoTable.SOFIA_B, G}};
    private static final float[][] HERS = {{4.35f, 6.5f, 0f}, {4.3f, 6.9f, 0f}, {4.2f, 7.1f, 0f}, {2f, 8.4f, 0f}, {0.9f, 12.2f, 0f}, {0.9f, 13.5f, 0f}, {0.9f, 18f, HALF},
        {0.9f, 19.4f, HALF}, {4.4f, 19.4f, HALF}, {4.4f, 18f, HALF}, {4.4f, 13.5f, G}, {4.7f, 13.3f, G}, {5.9f, DominoTable.V - DominoTable.HER_B, G}, {6.3f, DominoTable.V - DominoTable.HER_B, G}};
    private static final float PACE = 1.75f, BEHIND = 1.7f;
    /** The angles: how long each; where on Sofia's way it begins (how far along). */
    private static final float[] LONG = {2f, 3.9f, 3.7f, 5.6f};
    private static final float[] FROM = {0f, along(WAY, 2) - 0.6f, along(WAY, 5) - 0.6f, along(WAY, 9) + 2f};
    /** Sofia's way is so much longer up to the door, where the two become one. */
    private static final float LONGER = along(WAY, 2) - along(HERS, 2);

    private float t;
    private int shot;
    boolean gone;

    /** How far along a way its k-th point is. */
    private static float along(float[][] w, int k) {
        float s = 0f;
        for (int i = 1; i <= k; i++) s += far(w[i - 1], w[i]);
        return s;
    }

    private static float far(float[] a, float[] b) {
        float du = b[0] - a[0], dv = b[1] - a[1];
        return (float) Math.sqrt(du * du + dv * dv);
    }

    void update(float dt) {
        t += dt;
        if (t >= LONG[shot]) {
            t = 0f;
            if (++shot >= LONG.length) {
                shot = LONG.length - 1;
                t = LONG[shot];
                gone = true;
            }
        }
    }

    /** The word said, over the first angle. */
    boolean speaks() {
        return shot == 0;
    }

    /** How near it is brought: the last angle is from over the hall. */
    float lens() {
        return shot == 0 ? 1.15f : shot == 3 ? 1.7f : 1.3f;
    }

    /** The eye now, into e. */
    void eye(Indoors in, float[] e) {
        float l = -in.side, f = Indoors.FLOOR, k = t / LONG[shot];
        float u, v, y, tu, tv, ty;
        switch (shot) {
            case 0:
                u = 5.15f; v = 2.5f; y = 1.7f; tu = 5.05f; tv = 6.5f; ty = 1.2f;
                break;
            case 1:
                u = -1.6f; v = 11.4f; y = 1.5f; tu = 3.4f - 1.2f * k; tv = 7.2f + 0.6f * k; ty = 1.25f;
                break;
            case 2:
                u = -0.9f; v = 20.4f; y = G + 1.5f; tu = 0.75f; tv = 13.6f + 2.6f * k; ty = 1f + 1.6f * k;
                break;
            default:
                u = 1.7f + 0.9f * k; v = 8.2f + 0.8f * k; y = G + 2.3f; tu = 5.3f + 0.75f * k; tv = 13.4f - 0.5f * k; ty = G + 0.75f;
                break;
        }
        e[0] = in.wx(l * u, v);
        e[1] = f + y;
        e[2] = in.wz(l * u, v);
        float dx = in.wx(l * tu, tv) - e[0], dz = in.wz(l * tu, tv) - e[2];
        e[3] = (float) Math.atan2(dx, dz);
        e[4] = (float) Math.atan2(f + ty - e[1], Math.sqrt(dx * dx + dz * dz));
    }

    private final float[] at = new float[4];

    /** Where on a way one is, so far along: across, in, up, the way it goes; false past its end. */
    private boolean on(float[][] w, float s) {
        for (int i = 1; i < w.length; i++) {
            float len = far(w[i - 1], w[i]);
            if (s <= len || i == w.length - 1) {
                float k = Math.max(0f, Math.min(1f, s / len));
                for (int c = 0; c < 3; c++) at[c] = w[i - 1][c] + (w[i][c] - w[i - 1][c]) * k;
                at[3] = (float) Math.atan2(w[i][0] - w[i - 1][0], w[i][1] - w[i - 1][1]);
                return s <= len;
            }
            s -= len;
        }
        return false;
    }

    private float turnS = Float.NaN, turnH = Float.NaN;

    // a corner turned as one turns, not at a stroke
    private static float turned(float was, float h, float k) {
        if (Float.isNaN(was)) return h;
        float d = h - was;
        while (d > Math.PI) d -= 2f * (float) Math.PI;
        while (d < -Math.PI) d += 2f * (float) Math.PI;
        return was + d * k;
    }

    /** The two of them where they are now. */
    void draw(DrawList d, Indoors in, float time) {
        if (FolkPack.town == null || !Frida.ready()) return;
        float l = -in.side, f = Indoors.FLOOR;
        boolean walking = shot > 0;
        if (t < 0.02f) turnS = turnH = Float.NaN;
        float s = FROM[shot] + (walking ? t * PACE : 0f);
        Stroll.Way way = Stroll.way(0x5EC1L, true);
        boolean more = on(WAY, s);
        float h = in.heading(l * (float) Math.sin(at[3]), (float) Math.cos(at[3]));
        if (more) {
            turnS = turned(turnS, walking ? h : in.heading(-l, 0f), 0.16f);
            FolkPack.walker(d, DominoTable.SOFIA, in.wx(l * at[0], at[1]), f + at[2], in.wz(l * at[0], at[1]), turnS + (float) Math.PI, 1f, way, s, walking ? 1f : 0f);
        } else {
            float size = FolkPack.town.size[DominoTable.SOFIA], v = DominoTable.V - DominoTable.SOFIA_B, u = DominoTable.u(in);
            FolkPack.sitter(d, DominoTable.SOFIA, in.wx(u, v), f + G + DominoTable.SEAT - Walkers.HIPS * size, in.wz(u, v), in.heading(0f, 1f) + (float) Math.PI, 1f, 0f, 0f);
        }
        s -= BEHIND + LONGER;
        more = on(HERS, Math.max(0f, s)) ;
        h = in.heading(l * (float) Math.sin(at[3]), (float) Math.cos(at[3]));
        boolean goes = walking && s > 0f;
        if (more || s <= 0f) {
            turnH = turned(turnH, goes ? h : in.heading(l, 0f), 0.16f);
            Frida.draw(d, in.wx(l * at[0], at[1]), f + at[2], in.wz(l * at[0], at[1]), turnH + (float) Math.PI, Runner.SIZE, goes ? "walk" : "idle", goes ? s * 0.76f : time);
        } else {
            // (a little back from the table: her knees want the room)
            float v = DominoTable.V - DominoTable.HER_B + 0.3f, u = DominoTable.u(in);
            Frida.draw(d, in.wx(u, v), f + G + DominoTable.SEAT + 0.12f - Runner.SEAT_DROP, in.wz(u, v), in.heading(0f, -1f) + (float) Math.PI, Runner.SIZE, Frida.SIT, 0f);
        }
    }
}
