package com.shumtugle.skydysh;

import java.util.Random;

/**
 * The music of the shopping centre the town will have (not built yet; nothing plays it till then),
 * made as it plays: a bossa of its own,
 * light and sunny, 132 beats a minute in straight eighths. It has a tune: a song of thirty-two bars,
 * A A B A, heard on a vibraphone; the next time round the vibraphone plays round the chords instead,
 * picking their notes in little runs and leaving gaps, and then the song again, now and then a tone
 * higher. Under it a nylon-strung guitar plucks the chords in the bossa's push, its thumb on the bass;
 * an upright bass on the root and the fifth; a rim clicking the clave; a shaker in sixteenths.
 *
 * Every voice is a few lines of arithmetic: the vibraphone a sine with a bright partial four times
 * over dying fast, a slow tremolo; the guitar four partials plucked, softened; the bass three
 * partials, darkened; the rim and the shaker noise shaped and filtered.
 */
final class Bistro {
    private static final float RATE = Synth.RATE;
    private static final float TWO_PI = (float) (Math.PI * 2.0);
    static final float BPM = 132f;
    private final float perEighth = RATE * 60f / BPM / 2f;

    private final Random rnd;
    private int seed = 0x1B873593;
    private long sample, barAt;
    private int bar = -1, chorus, shift;

    // ---- the song: thirty-two bars, a chord a bar, as (root over F, kind) ----
    private static final int MAJ = 0, MIN = 1, DOM = 2, MIN6 = 3;
    private static final int[][] SHAPE = {{0, 4, 7, 11}, {0, 3, 7, 10}, {0, 4, 7, 10}, {0, 3, 7, 9}};
    private static final int[][] A = {{0, MAJ}, {9, MIN}, {2, MIN}, {7, DOM}, {4, MIN}, {9, DOM}, {2, MIN}, {7, DOM}};
    private static final int[][] B = {{5, MAJ}, {5, MIN6}, {4, MIN}, {9, DOM}, {2, MIN}, {7, DOM}, {0, MAJ}, {7, DOM}};
    /** The tune of the A part and of the B part: per bar, (eighth it starts on, eighths it lasts, note), in F. */
    private static final int[][] TUNE_A = {
        {1, 2, 69, 3, 1, 67, 4, 2, 69, 6, 2, 72},
        {0, 3, 74, 3, 1, 72, 4, 4, 69},
        {1, 2, 70, 3, 1, 69, 4, 2, 67, 6, 2, 65},
        {0, 4, 64, 4, 2, 67, 6, 2, 70},
        {0, 3, 72, 3, 1, 69, 4, 2, 67, 6, 2, 64},
        {0, 4, 66, 4, 2, 69, 6, 2, 72},
        {0, 3, 70, 3, 1, 69, 4, 4, 67},
        {1, 1, 64, 2, 2, 67, 4, 4, 72}};
    private static final int[][] TUNE_B = {
        {0, 2, 74, 2, 2, 77, 4, 1, 74, 5, 1, 72, 6, 2, 69},
        {0, 4, 73, 4, 2, 70, 6, 2, 67},
        {0, 2, 72, 2, 2, 76, 4, 4, 72},
        {0, 2, 69, 2, 1, 72, 3, 1, 74, 4, 4, 66},
        {0, 2, 70, 2, 2, 74, 4, 2, 77, 6, 2, 74},
        {0, 3, 76, 3, 1, 74, 4, 2, 72, 6, 2, 70},
        {0, 8, 69},
        {4, 2, 67, 6, 2, 70}};
    /** The last A ends at home: its last bar instead of the turn up to the next. */
    private static final int[] HOME = {0, 6, 65, 6, 2, 60};

    // ---- what the bar holds: its events in time order ----
    private static final int EV_VIBE = 0, EV_GUITAR = 1, EV_BASS = 2, EV_RIM = 3;
    private final long[] evAt = new long[64];
    private final int[] evKind = new int[64], evNote = new int[64];
    private final float[] evVel = new float[64], evLen = new float[64];
    private int evN, evNext;

    Bistro(long s) {
        rnd = new Random(s);
    }

    private float noise() {
        seed ^= seed << 13;
        seed ^= seed >>> 17;
        seed ^= seed << 5;
        return seed * (1f / 2147483648f);
    }

    private static float hz(int midi) {
        return 440f * (float) Math.pow(2.0, (midi - 69) / 12.0);
    }

    private long at(float eighth) {
        float loose = (rnd.nextFloat() - 0.5f) * 0.008f * RATE;
        return barAt + (long) Math.max(0f, eighth * perEighth + loose);
    }

    private void event(long t, int kind, int note, float vel, float len) {
        if (evN == evAt.length) return;
        evAt[evN] = t;
        evKind[evN] = kind;
        evNote[evN] = note;
        evVel[evN] = vel;
        evLen[evN] = len;
        evN++;
    }

    /** A new bar: its chord, the tune or the vibraphone's own run, the guitar's push, the bass, the clave. */
    private void newBar() {
        bar++;
        barAt = sample;
        int b = bar % 32;
        if (b == 0 && bar > 0) {
            chorus++;
            // the song again after the vibraphone's own chorus, a tone higher now and then
            if (chorus % 2 == 0) shift = rnd.nextInt(3) == 0 ? 2 : 0;
        }
        boolean head = chorus % 2 == 0;
        int part = b / 8, inPart = b % 8;
        int[] chord = part == 2 ? B[inPart] : A[inPart];
        int root = (chord[0] + shift) % 12, kind = chord[1];
        evN = 0;
        evNext = 0;
        // the tune, or a run round the chord
        if (head) {
            int[] line = part == 2 ? TUNE_B[inPart] : part == 3 && inPart == 7 ? HOME : TUNE_A[inPart];
            for (int k = 0; k + 2 < line.length; k += 3)
                event(at(line[k]), EV_VIBE, line[k + 2] + shift, 0.75f + rnd.nextFloat() * 0.15f, line[k + 1]);
        } else {
            int[] sh = SHAPE[kind];
            int e = rnd.nextInt(2);
            int last = 65 + root;
            while (e < 8) {
                if (rnd.nextInt(5) == 0) {
                    e += 1 + rnd.nextInt(2);
                    continue;
                }
                int len = rnd.nextInt(3) == 0 ? 2 : 1;
                // the chord's note nearest a step from the last, up or down
                int want = last + (rnd.nextBoolean() ? 2 : -2), best = last, bestD = 99;
                for (int o = 60; o <= 81; o++) {
                    int pc = (o - 53 - root + 120) % 12;
                    boolean in = false;
                    for (int t : sh) if (t == pc) in = true;
                    if (in && Math.abs(o - want) < bestD) {
                        bestD = Math.abs(o - want);
                        best = o;
                    }
                }
                last = best;
                event(at(e), EV_VIBE, best, 0.6f + rnd.nextFloat() * 0.2f, len);
                e += len;
            }
        }
        // the guitar: the chord in the middle of the neck, plucked in the bossa's push, the thumb on the bass
        int[] sh = SHAPE[kind];
        int base = 53 + root;
        if (base > 58) base -= 12;
        int[] pushes = bar % 2 == 0 ? new int[]{0, 3, 6} : new int[]{2, 5};
        for (int e : pushes)
            for (int k = 1; k < 4; k++)
                event(at(e) + k * (long) (0.006f * RATE), EV_GUITAR, base + 12 + sh[k], 0.5f + rnd.nextFloat() * 0.15f, 1.5f);
        for (int e = 0; e < 8; e += 4) event(at(e), EV_GUITAR, base + (e == 0 ? 0 : 7), 0.55f, 2.5f);
        // the bass: the root held, the fifth, the fifth again, back to the root
        int r = 41 + root;
        if (r > 47) r -= 12;
        event(at(0), EV_BASS, r, 0.9f, 3f);
        event(at(3), EV_BASS, r + 7, 0.7f, 1f);
        event(at(4), EV_BASS, r + 7, 0.8f, 3f);
        event(at(7), EV_BASS, r, 0.65f, 1f);
        // the clave on the rim, over two bars
        int[] clave = bar % 2 == 0 ? new int[]{0, 3, 6} : new int[]{2, 5};
        for (int e : clave) event(at(e), EV_RIM, 0, 0.7f + rnd.nextFloat() * 0.2f, 0f);
        for (int a = 1; a < evN; a++)
            for (int c = a; c > 0 && evAt[c] < evAt[c - 1]; c--) swap(c, c - 1);
    }

    private void swap(int a, int b) {
        long t = evAt[a];
        evAt[a] = evAt[b];
        evAt[b] = t;
        int k = evKind[a];
        evKind[a] = evKind[b];
        evKind[b] = k;
        k = evNote[a];
        evNote[a] = evNote[b];
        evNote[b] = k;
        float f = evVel[a];
        evVel[a] = evVel[b];
        evVel[b] = f;
        f = evLen[a];
        evLen[a] = evLen[b];
        evLen[b] = f;
    }

    // ---- the voices: a few of each, the oldest given up for a new note ----
    private static final int V = 10;
    private final float[][] ph = new float[3][V], freq = new float[3][V], age = new float[3][V], hold = new float[3][V], vel = new float[3][V];
    private final boolean[][] on = new boolean[3][V];
    private float trem, bassLow, guitarSoft;
    private float rimAge = 9f, rimVel, shaker, nLow, nLow2;

    private void voice(int kind, int note, float v, float lenEighths) {
        int pick = 0;
        float oldest = -1f;
        for (int k = 0; k < V; k++) {
            if (!on[kind][k]) {
                pick = k;
                break;
            }
            if (age[kind][k] > oldest) {
                oldest = age[kind][k];
                pick = k;
            }
        }
        on[kind][pick] = true;
        ph[kind][pick] = 0f;
        freq[kind][pick] = hz(note);
        age[kind][pick] = 0f;
        hold[kind][pick] = lenEighths * perEighth / RATE;
        vel[kind][pick] = v;
    }

    /** One sample of the terrace's music. */
    float next() {
        if (bar < 0 || sample - barAt >= (long) (perEighth * 8f)) newBar();
        while (evNext < evN && evAt[evNext] <= sample) {
            int k = evNext++;
            if (evKind[k] == EV_RIM) {
                rimAge = 0f;
                rimVel = evVel[k];
            } else voice(evKind[k], evNote[k], evVel[k], evLen[k]);
        }
        sample++;
        float dt = 1f / RATE, out = 0f;
        trem += dt * 5.2f * TWO_PI;
        if (trem > TWO_PI) trem -= TWO_PI;
        float tremolo = 1f + 0.22f * (float) Math.sin(trem);
        for (int kind = 0; kind < 3; kind++) {
            float sum = 0f;
            for (int k = 0; k < V; k++) {
                if (!on[kind][k]) continue;
                float a = (age[kind][k] += dt);
                ph[kind][k] += freq[kind][k] * dt;
                if (ph[kind][k] > 1f) ph[kind][k] -= 1f;
                float p = ph[kind][k] * TWO_PI, env, tone;
                if (kind == EV_VIBE) {
                    env = Math.min(1f, a / 0.003f) * (float) Math.exp(-a / 1.5f);
                    if (a > hold[kind][k]) env *= (float) Math.exp(-(a - hold[kind][k]) / 0.18f);
                    tone = (float) Math.sin(p) + 0.35f * (float) Math.sin(4f * p) * (float) Math.exp(-a / 0.08f);
                } else if (kind == EV_GUITAR) {
                    env = Math.min(1f, a / 0.002f) * (float) Math.exp(-a / 0.55f);
                    if (a > hold[kind][k]) env *= (float) Math.exp(-(a - hold[kind][k]) / 0.12f);
                    float bright = (float) Math.exp(-a / 0.15f);
                    tone = (float) Math.sin(p) + (0.35f + 0.3f * bright) * (float) Math.sin(2f * p) + 0.2f * bright * (float) Math.sin(3f * p)
                            + 0.08f * bright * (float) Math.sin(4f * p);
                } else {
                    env = Math.min(1f, a / 0.004f) * (float) Math.exp(-a / 0.5f);
                    if (a > hold[kind][k]) env *= (float) Math.exp(-(a - hold[kind][k]) / 0.04f);
                    tone = (float) Math.sin(p) + 0.4f * (float) Math.sin(2f * p) + 0.1f * (float) Math.sin(3f * p);
                }
                if (a > 4f || env < 1e-4f && a > 0.05f) on[kind][k] = false;
                sum += tone * env * vel[kind][k];
            }
            if (kind == EV_VIBE) out += sum * tremolo * 0.13f;
            else if (kind == EV_GUITAR) {
                guitarSoft += (sum - guitarSoft) * 0.4f;
                out += guitarSoft * 0.09f;
            } else {
                bassLow += (sum - bassLow) * 0.3f;
                out += bassLow * 0.2f;
            }
        }
        // the rim: a short knock; the shaker: sixteenths of bright noise, the off ones stronger
        float n = noise();
        nLow += (n - nLow) * 0.3f;
        nLow2 += (nLow - nLow2) * 0.25f;
        float hi = n - nLow, band = nLow - nLow2;
        if (rimAge < 0.15f) {
            rimAge += dt;
            float knock = (float) Math.sin(rimAge * 1800f * TWO_PI) * (float) Math.exp(-rimAge / 0.012f);
            out += (knock * 0.5f + band * 0.6f * (float) Math.exp(-rimAge / 0.008f)) * rimVel * 0.1f;
        }
        float sixteenth = (sample - barAt) / (perEighth * 0.5f);
        int s16 = (int) sixteenth;
        float in16 = sixteenth - s16;
        float accent = s16 % 2 == 1 ? 1f : 0.55f;
        shaker = (float) Math.exp(-in16 * 6f) * accent;
        out += hi * shaker * 0.035f;
        return out;
    }
}
