package com.shumtugle.skydysh;

import com.shumtugle.freedie.Guest;

/**
 * The arcade's mended machine, played: she strikes its button with her mallet, its screen shows its
 * menu line by line (its name; a person not let play, a brum let; the game begun), and then the
 * game itself comes on in its screen, the whole phone given over to the machine: its frame round
 * the screen, its name lit over it, its panel under it with the way out. The game is a guest (see
 * Guest): its own world and its own renderer, shown in the frame (see GuestScreen); what it keeps
 * is kept under names of its own, so it goes on where it was left, visit after visit.
 */
final class Machine {
    // off; the mallet on its way to the button; the menu coming up; the game on
    static final int OFF = 0, STRIKE = 1, MENU = 2, PLAY = 3;
    /** The swing, seconds, the blow landing at its middle; the menu's lines one after another; held a moment once all are up. */
    static final float SWING = 0.6f, LINE = 0.7f, HOLD = 1.1f;
    static final int LINES = 4;
    /** How much of the phone's frame the machine's screen takes, its own shape the same; how far down its top is. */
    static final float SCALE = 0.84f, TOP = 44f;
    /** The way out, on the panel under the screen: where, how big. */
    static final float OUT_X = 26f, OUT_R = 15f;

    int state = OFF;
    float t;
    /** The game in it, made the first time it is played. */
    Guest game;
    /** The level the game was at when it was put on this time. */
    int levelFrom;
    private final World.Host host;

    Machine(World.Host host) {
        this.host = host;
    }

    boolean on() {
        return state != OFF;
    }

    /** The mallet to the button: the machine comes on. */
    void strike() {
        state = STRIKE;
        t = 0f;
    }

    /** Off: she steps back from it, the game kept where it was. */
    void leave() {
        state = OFF;
    }

    /** The screen's frame over the phone's: x, y (top left), wide, high; into out. */
    void rect(int w, int h, float[] out) {
        out[2] = Math.round(w * SCALE);
        out[3] = Math.round(h * SCALE);
        out[0] = Math.round((w - out[2]) * 0.5f);
        out[1] = TOP;
    }

    // what a frame brought: nothing, the blow landed, a line of the menu came up, the game came on
    static final int NOTHING = 0, BLOW = 1, LINE_UP = 2, GAME_ON = 3;

    int update(float dt, int h) {
        if (state == OFF) return NOTHING;
        float was = t;
        t += dt;
        if (state == STRIKE) {
            if (was < SWING * 0.5f && t >= SWING * 0.5f) return BLOW;
            if (t >= SWING) {
                state = MENU;
                t = 0f;
            }
            return NOTHING;
        }
        if (state == MENU) {
            if ((int) (was / LINE) != (int) (t / LINE) && t / LINE <= LINES) return LINE_UP;
            if (t >= LINES * LINE + HOLD) {
                state = PLAY;
                t = 0f;
                if (game == null) game = new Guest(shell());
                game.resize(Math.round(h * SCALE / SCALE));
                levelFrom = game.level();
                return GAME_ON;
            }
            return NOTHING;
        }
        game.update(dt);
        return NOTHING;
    }

    /** The game's frame drawn, for the renderer to show in the screen. */
    void draw() {
        if (state == PLAY && game != null) game.draw();
    }

    /** A finger on the machine: on the screen, the game's; on the way out, off (true). */
    boolean touch(int type, float x, float y, int w, int h, float[] r) {
        if (type == World.DOWN && Math.hypot(x - OUT_X, y - (h - 26f)) < OUT_R + 6f) {
            leave();
            return true;
        }
        if (state != PLAY || game == null) return false;
        rect(w, h, r);
        float gx = (x - r[0]) / SCALE, gy = (y - r[1]) / SCALE;
        int kind = type == World.DOWN ? Guest.DOWN : type == World.MOVE ? Guest.MOVE : Guest.UP;
        game.touch(kind, gx, gy);
        return false;
    }

    // ---- what the game asks of the phone ----

    private Guest.Shell shell() {
        return new Guest.Shell() {
            @Override
            public void sound(int id, float gain, float rate) {
                int s = ours(id);
                if (s >= 0) host.sound(s, gain, rate);
            }

            @Override
            public void buzz(int ms) {
                host.buzz(ms);
            }

            @Override
            public void saveInt(String key, int value) {
                host.saveInt("freedie." + key, value);
            }

            @Override
            public int loadInt(String key) {
                return host.loadInt("freedie." + key);
            }

            @Override
            public byte[] asset(String name) {
                // her skeleton and motions are the same file as this game's own
                return host.asset(name.equals("moves.bin") ? name : "freedie/" + name);
            }
        };
    }

    /** The game's sound, as this game's synthesizer numbers it (-1: none like it). */
    static int ours(int id) {
        if (id <= Guest.POP) return id;
        if (id == Guest.RING) return Synth.RING;
        if (id == Guest.DOOR) return Synth.DOOR;
        if (id == Guest.CLANG) return Synth.CLANG;
        if (id == Guest.SAND) return Synth.SAND;
        if (id == Guest.RUBBER) return Synth.RUBBER;
        if (id == Guest.LEATHER) return Synth.LEATHER;
        if (id == Guest.LATCH) return Synth.LATCH;
        if (id == Guest.MATTRESS) return Synth.MATTRESS;
        if (id == Guest.TEAR) return Synth.TEAR;
        if (id == Guest.ROLL) return Synth.ROLL;
        if (id == Guest.TV_OFF) return Synth.TV_OFF;
        if (id == Guest.CHIRP) return Synth.CHIRP;
        if (id == Guest.HORN) return Synth.HORN;
        if (id == Guest.WAIL) return Synth.WAIL;
        // the thunder's other rolls, after the first
        if (id > Guest.ROLL && id < Guest.TV_OFF) return Synth.THUNDER;
        return -1;
    }

    // ---- over the frame ----

    private final float[] r = new float[4];

    /**
     * The machine over the whole frame: its dark body round the screen, its name lit over it, its
     * panel under it (two buttons, the stick, the way out); in the screen the menu, or nothing (the
     * game is drawn there after, by its own renderer).
     */
    void flat(DrawList d, Px f, int w, int h, float time, String done) {
        rect(w, h, r);
        int x0 = (int) r[0], y0 = (int) r[1], x1 = x0 + (int) r[2], y1 = y0 + (int) r[3];
        int body = 0xFF15131C, rim = 0xFF2A2638;
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                boolean in = x >= x0 && x < x1 && y >= y0 && y < y1;
                if (in) continue;
                boolean edge = x >= x0 - 3 && x < x1 + 3 && y >= y0 - 3 && y < y1 + 3;
                f.set(x, y, edge ? rim : body);
            }
        // the marquee: the name, lit, a line of neon under it
        String name = "FREEDIE";
        int nw = PixelFont.width(name, 2);
        float pulse = 0.85f + 0.15f * (float) Math.sin(time * 3f);
        int lime = mix(0xFF9CFF3A, pulse);
        PixelFont.draw(f, name, (w - nw) / 2 + 1, 13, 2, 0xFF0A0A0E);
        PixelFont.draw(f, name, (w - nw) / 2, 12, 2, lime);
        for (int x = x0; x < x1; x++) f.set(x, 34, 0xFFFF2E9A);
        // the panel: the stick and two buttons, the way out on the left
        int py = h - 26;
        disc(f, w * 0.5f - 30f, py, 6f, 0xFF2A2A30);
        disc(f, w * 0.5f - 30f, py - 7f, 4f, 0xFFE02A2A);
        disc(f, w * 0.5f + 12f, py, 6f, 0xFFFF3A3A);
        disc(f, w * 0.5f + 32f, py, 6f, 0xFFFFD23A);
        d.badge(OUT_X, py, OUT_R, Badges.EXIT, 0.9f, 0f);
        if (done != null) {
            int dw = PixelFont.width(done, 1);
            PixelFont.draw(f, done, w - dw - 8, h - 52, 1, 0xFF46D27E);
        }
        if (state == PLAY) return;
        // the screen: dark, its menu coming up line by line
        for (int y = y0; y < y1; y++)
            for (int x = x0; x < x1; x++) f.set(x, y, 0xFF06080A);
        if (state != MENU) return;
        int shown = Math.min(LINES, (int) (t / LINE) + 1);
        int lx = x0 + 18, ly = y0 + (int) (r[3] * 0.32f);
        for (int k = 0; k < shown; k++) {
            String line = Lang.lines("machine.menu." + k, 0, null)[0];
            PixelFont.draw(f, line, lx, ly, 1, 0xFF46D27E);
            int mx = x0 + (int) r[2] - 34, my = ly + 3;
            if (k == 1) no(f, mx, my);
            if (k == 2) yes(f, mx, my);
            if (k == 3 && (t > LINES * LINE || ((int) (time * 4f) & 1) == 0)) yes(f, mx, my);
            ly += 26;
        }
        // a cursor blinking after the last line
        if (((int) (time * 3f) & 1) == 0) f.rect(lx, ly, lx + 6, ly + 8, 0xFF46D27E);
    }

    private static int mix(int argb, float k) {
        int r = Math.round(((argb >> 16) & 0xFF) * k), g = Math.round(((argb >> 8) & 0xFF) * k), b = Math.round((argb & 0xFF) * k);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static void disc(Px f, float cx, float cy, float rad, int c) {
        int r0 = (int) Math.ceil(rad);
        for (int y = -r0; y <= r0; y++)
            for (int x = -r0; x <= r0; x++)
                if (x * x + y * y <= rad * rad + rad * 0.5f) f.set(Math.round(cx) + x, Math.round(cy) + y, c);
    }

    // a green tick and a red ring struck through, eleven pixels each, their middle at (x, y)
    private static final String[] TICK = {"..........#", ".........##", "........##.", ".......##..", "#.....##...", "##...##....",
        ".##.##.....", "..###......", "...#.......", "...........", "..........."};
    private static final String[] NOT = {"...#####...", ".##.....##.", ".#.......##", "#.......#.#", "#......#..#", "#.....#...#",
        "#....#....#", "#...#.....#", ".##.......#", ".##.....##.", "...#####..."};

    private static void yes(Px f, int x, int y) {
        pic(f, TICK, x, y, 0xFF46D27E);
    }

    private static void no(Px f, int x, int y) {
        pic(f, NOT, x, y, 0xFFF0583C);
    }

    private static void pic(Px f, String[] rows, int cx, int cy, int c) {
        for (int j = 0; j < rows.length; j++)
            for (int i = 0; i < rows[j].length(); i++)
                if (rows[j].charAt(i) == '#') f.rect(cx - 5 + i * 1, cy - 5 + j, cx - 4 + i, cy - 4 + j, c);
    }
}
