package com.shumtugle.skydysh;

/**
 * A puzzle from home's list won: its report on a plate over the board as it was left, and two
 * buttons under it, one more of the same, or out to the list. The puzzles go on one after another
 * till she has had enough; the screen in her head only when she says so.
 */
final class Encore {
    /** Which puzzle it was, so that the next of the same is opened. */
    static final int PANEL = 1, STOCK = 2, BOX = 3, CHUTE = 4, DRAUGHTS = 5, DOMINOES = 6, MATES = 7, CHESS = 8;
    /** What a touch did: nothing, one more, out to the list. */
    static final int NONE = 0, AGAIN = 1, HOME = 2;
    /** How long the plate takes to come up, and how long before a touch counts (not the last tap of the win). */
    static final float RISE = 0.3f, WAIT = 0.6f;

    final int kind;
    private final String[] lines;
    private float t;
    private int againX0, againY0, againX1, againY1, homeX0, homeY0, homeX1, homeY1;

    private static final int PLATE = 0xFF1B2430, PLATE_EDGE = 0xFF4FE8EE, CREAM = 0xFFF4E8D2, INK = 0xFF16242E, GREEN = 0xFF46D27E,
            DARK_BUTTON = 0xFF2C3846;

    /** The report's lines, the last "touch to go on" and the empty ones at its ends left out. */
    Encore(int kind, String[] report) {
        this.kind = kind;
        int end = report.length;
        while (end > 0 && (report[end - 1].trim().length() == 0)) end--;
        // the last line tells to touch: here the buttons say it
        if (end > 1) end--;
        while (end > 0 && report[end - 1].trim().length() == 0) end--;
        lines = new String[end];
        System.arraycopy(report, 0, lines, 0, end);
    }

    void update(float dt) {
        t += dt;
    }

    /** The board under it dimmed, the plate rising up over its lower half, the two buttons on it. */
    void draw(Px f, String again, String home) {
        int w = f.w, h = f.h;
        float k = Math.min(1f, t / RISE);
        // over a scene drawn under the flat layer (its clear pixels), a clear shade; over a board, darker paint
        int shade = Math.round(0x73 * k) << 24;
        for (int q = 0; q < f.a.length; q++) f.a[q] = (f.a[q] >>> 24) == 0 ? shade : Px.mix(f.a[q], 0xFF000000, 0.45f * k);
        int lh = 13, pad = 14;
        int ph = pad * 2 + 20 + Math.max(0, lines.length - 1) * lh + 16 + 34;
        int pw = w - 36, px0 = (w - pw) / 2, px1 = px0 + pw;
        float ease = 1f - (1f - k) * (1f - k);
        int py0 = Math.round(h * 0.55f - ph / 2f + (1f - ease) * h * 0.5f), py1 = py0 + ph;
        f.rect(px0 - 2, py0 - 2, px1 + 2, py1 + 2, PLATE_EDGE);
        f.rect(px0, py0, px1, py1, PLATE);
        int y = py0 + pad;
        for (int q = 0; q < lines.length; q++) {
            String s = lines[q];
            if (q == 0) {
                // the name big, unless it would run off the plate
                int sc = PixelFont.width(s, 2) <= pw - 16 ? 2 : 1;
                PixelFont.draw(f, s, w / 2 - PixelFont.width(s, sc) / 2, y + (2 - sc) * 4, sc, GREEN);
                y += 20;
            } else {
                PixelFont.draw(f, s, w / 2 - PixelFont.width(s, 1) / 2, y, 1, CREAM);
                y += lh;
            }
        }
        y += 16;
        int gap = 10, bw = (pw - pad * 2 - gap) / 2, bh = 30;
        againX0 = px0 + pad;
        againX1 = againX0 + bw;
        homeX0 = againX1 + gap;
        homeX1 = homeX0 + bw;
        againY0 = homeY0 = y;
        againY1 = homeY1 = y + bh;
        button(f, againX0, againY0, againX1, againY1, GREEN, INK, again);
        button(f, homeX0, homeY0, homeX1, homeY1, DARK_BUTTON, CREAM, home);
    }

    private static void button(Px f, int x0, int y0, int x1, int y1, int fill, int ink, String word) {
        f.rect(x0 + 2, y0, x1 - 2, y1, fill);
        f.rect(x0, y0 + 2, x1, y1 - 2, fill);
        f.rect(x0 + 1, y0 + 1, x1 - 1, y1 - 1, fill);
        PixelFont.draw(f, word, (x0 + x1) / 2 - PixelFont.width(word, 2) / 2, (y0 + y1) / 2 - 6, 2, ink);
    }

    /** A finger down: which of the buttons it is on, if the plate is up and has stood a moment. */
    int touch(float x, float y) {
        if (t < WAIT) return NONE;
        int m = 6;
        if (x >= againX0 - m && x < againX1 + m && y >= againY0 - m && y < againY1 + m) return AGAIN;
        if (x >= homeX0 - m && x < homeX1 + m && y >= homeY0 - m && y < homeY1 + m) return HOME;
        return NONE;
    }

    /** For the desktop stand: where the one-more button is (its middle). */
    void againAt(float[] xy) {
        xy[0] = (againX0 + againX1) * 0.5f;
        xy[1] = (againY0 + againY1) * 0.5f;
    }

    /** For the desktop stand: where the out button is (its middle). */
    void homeAt(float[] xy) {
        xy[0] = (homeX0 + homeX1) * 0.5f;
        xy[1] = (homeY0 + homeY1) * 0.5f;
    }
}
