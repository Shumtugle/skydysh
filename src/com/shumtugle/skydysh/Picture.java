package com.shumtugle.skydysh;

import java.util.HashMap;
import java.util.zip.Inflater;

/**
 * A picture for the dispatcher's screen, four by three: a story told in a frame. Kept as its own
 * small file under pictures/: the letters PIC1, its width and height and the number of its colors
 * (two bytes each, high first), the colors (three bytes each), then each pixel's color by number,
 * a byte each, row after row, deflated.
 */
final class Picture {
    final int w, h;
    /** Its pixels, row after row, 0xAARRGGBB. */
    final int[] px;

    private Picture(int w, int h, int[] px) {
        this.w = w;
        this.h = h;
        this.px = px;
    }

    private static final HashMap<String, Picture> kept = new HashMap<String, Picture>();

    /** The picture of this name (pictures/name.pic), read once; null if there is none. */
    static Picture of(World.Host host, String name) {
        if (kept.containsKey(name)) return kept.get(name);
        Picture p = read(host.asset("pictures/" + name + ".pic"));
        kept.put(name, p);
        return p;
    }

    static Picture read(byte[] b) {
        if (b == null || b.length < 10 || b[0] != 'P' || b[1] != 'I' || b[2] != 'C' || b[3] != '1') return null;
        int w = u16(b, 4), h = u16(b, 6), n = u16(b, 8);
        int[] pal = new int[n];
        int o = 10;
        for (int k = 0; k < n; k++, o += 3) pal[k] = 0xFF000000 | (b[o] & 0xFF) << 16 | (b[o + 1] & 0xFF) << 8 | b[o + 2] & 0xFF;
        byte[] idx = new byte[w * h];
        Inflater in = new Inflater();
        in.setInput(b, o, b.length - o);
        try {
            int got = 0;
            while (got < idx.length && !in.finished()) {
                int m = in.inflate(idx, got, idx.length - got);
                if (m == 0 && (in.needsInput() || in.needsDictionary())) break;
                got += m;
            }
        } catch (java.util.zip.DataFormatException e) {
            return null;
        } finally {
            in.end();
        }
        int[] px = new int[w * h];
        for (int k = 0; k < px.length; k++) px[k] = pal[Math.min(n - 1, idx[k] & 0xFF)];
        return new Picture(w, h, px);
    }

    private static int u16(byte[] b, int o) {
        return (b[o] & 0xFF) << 8 | b[o + 1] & 0xFF;
    }

    /**
     * Onto the frame in the rectangle (x0, y0) to (x1, y1), as much of it as has come on (0 to 1,
     * row by row from the top), every other row a little darker, as a tube's lines are.
     */
    void draw(Px f, int x0, int y0, int x1, int y1, float on) {
        int dw = x1 - x0, dh = y1 - y0;
        if (dw <= 0 || dh <= 0) return;
        int rows = Math.round(dh * Math.max(0f, Math.min(1f, on)));
        for (int y = 0; y < rows; y++) {
            int fy = y0 + y;
            if (fy < 0 || fy >= f.h) continue;
            int sy = Math.min(h - 1, y * h / dh);
            boolean dim = (y & 1) == 1;
            for (int x = 0; x < dw; x++) {
                int fx = x0 + x;
                if (fx < 0 || fx >= f.w) continue;
                int c = px[sy * w + Math.min(w - 1, x * w / dw)];
                if (dim) c = 0xFF000000 | ((c >> 16 & 0xFF) * 7 / 8) << 16 | ((c >> 8 & 0xFF) * 7 / 8) << 8 | (c & 0xFF) * 7 / 8;
                f.a[fy * f.w + fx] = c;
            }
        }
    }
}
