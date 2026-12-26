package com.shumtugle.skydysh;

/**
 * A game for two on a table or a counter somewhere in the town, seen from her place at it, the one
 * she plays across it: what all of them have alike. Each keeps its own rules and its own look; the
 * world opens it, gives it the fingers and the frames, keeps it between games and reads out how it
 * ended (see World.openTable).
 */
abstract class Tabletop {
    /** Gone back from. */
    boolean left;
    /** How good the other is, a step of so many. */
    int level;
    /** How it ended for her: 1 won, -1 lost, 0 a draw. */
    int ended;
    float clock;

    /** What has happened since asked, for the sounds (bits). */
    static final int SET = 1, TOOK = 2, CROWNED = 4, WRONG = 8, UP = 16;
    int heard;

    int heard() {
        int h = heard;
        heard = 0;
        return h;
    }

    abstract int levels();

    /** The game as it stands in so many whole numbers, and taken up again from them (false: there is none there). */
    abstract int[] kept();

    abstract boolean take(int[] k);

    /** A new game, she to begin or not. */
    abstract void fresh(boolean hersFirst);

    abstract void update(float dt);

    /** Time gone by with no one at it: only the other breathes. */
    void idle(float dt) {
        clock += dt;
    }

    /** Over, and looked at a moment. */
    abstract boolean done();

    /** The report of it. */
    abstract String[] report();

    abstract void touch(float x, float y, int w, int h);

    /** Her eye over it, into e (where, the way it looks, how steep); gives the lens. */
    abstract float eye(Indoors in, float[] e, int w);

    /** The light over it, once the room's is set. */
    abstract void light(DrawList d, Indoors in);

    /** The board and what is on it; the one across it (playing or not). */
    abstract void draw(DrawList d, Indoors in, boolean playing);

    abstract void other(DrawList d, Indoors in, boolean playing);

    /** Over the frame: whose turn, a word when one is wanted (hint: the first game's), the keys. */
    abstract void flat(Px f, int w, int h, boolean hint);

    /** For the desktop stand: a move of hers as one who plays so well would make it, by touches; how the game stands. */
    abstract boolean standPlay(int good);

    abstract String stands();

    // ---- the keys at the frame's foot: off, and the white flag ----
    static final int KEY = 34, KEY_IN = 10, KEY_UP = 56;
    static final int CREAM = 0xFFF4E8D2, INK = 0xFF1C1A20, DIM = 0xFF9A9284, COPPER_INK = 0xFFE0A060;
    // the white flag touched once: again within so long, and the game is given up
    float flagAt = -9f;
    static final float FLAG_WAIT = 3f;

    static boolean onLeave(float x, float y, int h) {
        return x < KEY_IN + KEY + 8 && y > h - KEY_UP - 8 && y < h - KEY_UP + KEY + 8;
    }

    static boolean onFlag(float x, float y, int w, int h) {
        return x > w - KEY_IN - KEY - 8 && y > h - KEY_UP - 8 && y < h - KEY_UP + KEY + 8;
    }

    boolean sure() {
        return clock - flagAt < FLAG_WAIT;
    }

    void keys(Px f, int w, int h) {
        leaveKey(f, h);
        int ky = h - KEY_UP;
        int fx = w - KEY_IN - KEY;
        plate(f, fx, ky);
        int c = sure() ? COPPER_INK : CREAM;
        f.rect(fx + 10, ky + 8, fx + 12, ky + KEY - 7, c);
        f.rect(fx + 13, ky + 9, fx + 19, ky + 18, c);
        f.rect(fx + 19, ky + 10, fx + 25, ky + 19, c);
    }

    static void leaveKey(Px f, int h) {
        int kx = KEY_IN, ky = h - KEY_UP, cy = ky + KEY / 2;
        plate(f, kx, ky);
        f.rect(kx + 11, cy - 1, kx + KEY - 9, cy + 2, CREAM);
        for (int k = 0; k < 8; k++) {
            f.rect(kx + 9 + k, cy - k, kx + 12 + k, cy + 1 - k, CREAM);
            f.rect(kx + 9 + k, cy + k, kx + 12 + k, cy + 1 + k, CREAM);
        }
    }

    static void plate(Px f, int x, int y) {
        f.rect(x + 1, y + 2, x + KEY + 1, y + KEY + 2, 0x66000000);
        f.rect(x + 1, y, x + KEY - 1, y + KEY, 0xC0262A30);
        f.rect(x, y + 1, x + KEY, y + KEY - 1, 0xC0262A30);
        f.rect(x + 1, y, x + KEY - 1, y + 1, 0xE0C98B51);
    }

    /** A name, lit with a mark before it while it is that one's turn. */
    static void name(Px f, String s, int x, int y, boolean on) {
        PixelFont.draw(f, s, x + 13, y + 1, 2, INK);
        PixelFont.draw(f, s, x + 12, y, 2, on ? CREAM : DIM);
        if (on) {
            f.rect(x, y + 5, x + 7, y + 10, INK);
            f.rect(x, y + 4, x + 6, y + 9, COPPER_INK);
        }
    }

    /** Lines said between the two keys. */
    static void say(Px f, int w, int h, String[] say) {
        int lh = 12, y0 = h - 50 - lh * (say.length - 1) / 2;
        for (int k = 0; k < say.length; k++) {
            int x = w / 2 - PixelFont.width(say[k], 1) / 2;
            PixelFont.draw(f, say[k], x + 1, y0 + k * lh + 1, 1, INK);
            PixelFont.draw(f, say[k], x, y0 + k * lh, 1, CREAM);
        }
    }

    static String[] words(String key) {
        return Lang.lines(key, 0, null);
    }
}
