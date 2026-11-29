package com.shumtugle.skydysh;

import java.util.Random;

/**
 * The music of a sunny day at the wheel: mid-eighties cop-show synth-pop, made as it plays, about
 * a hundred and seventeen beats a minute, straight. A drum machine, dry and exact (a kick, a
 * snare with a clap on it, sixteenth hats, a shaker); a synth bass in staccato sixteenths and
 * eighths, jumping octaves, as much rest as note; short polysynth chords off the beat; and over
 * it a lead, a bright square cut short on every note, its phrase full of air: the gaps between
 * the notes carry it.
 *
 * Its figures are made as it goes from the minor's notes; sections of eight bars: the drums and
 * the bass alone, the lead with them, the chords answering the lead, a break with claps and the
 * bass. The lead's phrase is new each time, two bars asked and two answered.
 */
final class Cruise {
    private static final float RATE = Synth.RATE;
    private static final float TWO_PI = (float) (Math.PI * 2.0);

    static final float BPM = 117f;
    private final Random rnd;
    private int seed = 0x7F4A7C15;
    private final int perStep = (int) (RATE * 60f / BPM / 4f);
    private int inStep, step = -1, bar = -1;

    private static final int BEAT = 0, LEAD = 1, ANSWER = 2, BREAK = 3;
    private int section = BEAT;
    private static final int[] KEYS = {5, 7, 2, 0, 9};
    private int key;
    /** Two-bar turns as degrees over the key, a bar each pair (minor feel). */
    private static final int[][] TURNS = {{0, 0, 8, 10}, {0, 10, 8, 10}, {0, 5, 8, 7}, {0, 3, 10, 8}};
    private int turn;

    /** The bass's figure over a bar: semitones over the chord (-1: rest), octave up or not. */
    private final int[] bass = new int[16];
    /** The lead's phrases: per sixteenth of two bars, over the key (-1: rest). */
    private final int[] ask = new int[32], reply = new int[32];
    private static final int[] MINOR = {0, 2, 3, 5, 7, 8, 10, 12, 14, 15};
    private final boolean[] chordHits = new boolean[16];

    Cruise(long s) {
        rnd = new Random(s);
        key = KEYS[rnd.nextInt(KEYS.length)];
        turn = rnd.nextInt(TURNS.length);
        newFigures();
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

    private void newFigures() {
        // the bass: the root on one, staccato, octave jumps, rests between
        java.util.Arrays.fill(bass, -1);
        int[][] shapes = {{0, 3, 6, 8, 10, 14}, {0, 2, 3, 7, 10, 11, 14}, {0, 4, 6, 8, 12, 13}, {0, 3, 4, 8, 11, 14, 15}};
        for (int k : shapes[rnd.nextInt(shapes.length)]) bass[k] = k == 0 ? 0 : rnd.nextInt(3) == 0 ? 12 : rnd.nextInt(4) == 0 ? 7 : 0;
        // the chords off the beat
        java.util.Arrays.fill(chordHits, false);
        int[][] ch = {{2, 6, 10, 14}, {3, 6, 11, 14}, {2, 7, 10}};
        for (int k : ch[rnd.nextInt(ch.length)]) chordHits[k] = true;
        // the lead: few notes, short, syncopated; the answer turns its tail
        java.util.Arrays.fill(ask, -1);
        int at = rnd.nextInt(2) * 2, idx = 2 + rnd.nextInt(3), n = 0;
        while (at < 26 && n < 9) {
            ask[at] = MINOR[idx];
            n++;
            at += new int[]{1, 2, 2, 3, 3, 4, 5}[rnd.nextInt(7)];
            idx = Math.max(0, Math.min(MINOR.length - 1, idx + new int[]{-3, -2, -1, 1, 2, 3, 5}[rnd.nextInt(7)]));
        }
        System.arraycopy(ask, 0, reply, 0, 32);
        int turned = 0;
        for (int k = 31; k >= 0 && turned < 3; k--)
            if (reply[k] >= 0) {
                reply[k] = MINOR[rnd.nextInt(MINOR.length)];
                turned++;
            }
        for (int k = 31; k >= 0; k--) if (reply[k] >= 0) { reply[k] = 0; break; }
    }

    private void newSection() {
        int was = section;
        do {
            int r = rnd.nextInt(10);
            section = r < 2 ? BEAT : r < 6 ? LEAD : r < 9 ? ANSWER : BREAK;
        } while (section == was && section != LEAD);
        if (bar == 0) section = BEAT;
        if (rnd.nextInt(2) == 0) newFigures();
        if (rnd.nextInt(3) == 0) turn = rnd.nextInt(TURNS.length);
        if (rnd.nextInt(6) == 0) key = KEYS[rnd.nextInt(KEYS.length)];
    }

    // ---- the voices ----
    private float bPh, bF, bAge = 9f, bLow, bBand;
    private float lPh, lF, lAge = 9f, lLow;
    private final float[] cPh = new float[9], cF = new float[3];
    private float cAge = 9f, cLow, cLow2;
    private float kPh, kAge = 9f, sAge = 9f, sPh, clapAge = 9f, hAge = 9f, hVel, shAge = 9f;
    private float nLow, nHi, nBand;
    private final float[] echo = new float[(int) (RATE * 0.6f)];
    private int echoAt;
    private final int echoLen = (int) (RATE * 60f / BPM * 0.75f);

    private int chordRoot() {
        return TURNS[turn][bar % 4];
    }

    private void onStep() {
        step = (step + 1) % 32;
        if (step % 16 == 0) {
            bar++;
            if (bar % 8 == 0 && step == 0) newSection();
        }
        int s16 = step % 16, inSec = bar % 8;
        int c = key + chordRoot();
        // the bass
        if (bass[s16] >= 0) {
            int r = 31 + c % 12;
            if (r > 38) r -= 12;
            bF = hz(r + 12 + bass[s16]);
            bAge = 0f;
        }
        // the chords, short, off the beat
        if (section == ANSWER && chordHits[s16]) {
            boolean minor = chordRoot() == 0 || chordRoot() == 5;
            int top = 57 + c % 12;
            if (top > 64) top -= 12;
            cF[0] = hz(top);
            cF[1] = hz(top + (minor ? 3 : 4));
            cF[2] = hz(top + 7);
            cAge = 0f;
        }
        // the lead
        if (section == LEAD || section == ANSWER) {
            int[] ph = inSec % 4 < 2 ? ask : reply;
            int note = ph[step];
            if (section == ANSWER && inSec % 2 == 1) note = -1;
            if (note >= 0) {
                lF = hz(65 + key + note - (key > 5 ? 12 : 0));
                lAge = 0f;
            }
        }
        // the drum machine
        if (s16 == 0 || s16 == 8 || s16 == 10 && inSec % 2 == 1 || s16 == 3 && section == BREAK) kAge = kPh = 0f;
        if (s16 == 4 || s16 == 12) { sAge = 0f; clapAge = 0f; }
        if (section == BREAK && (s16 == 7 || s16 == 14)) clapAge = 0f;
        if (section != BREAK || s16 % 2 == 0) { hAge = 0f; hVel = s16 % 4 == 2 ? 1f : s16 % 2 == 0 ? 0.6f : 0.4f; }
        if (s16 % 2 == 1) shAge = 0f;
        if (inSec == 7 && s16 >= 12) sAge = 0f;
    }

    /** One sample of the day's drive. */
    float next() {
        if (step < 0 || ++inStep >= perStep) {
            inStep = 0;
            onStep();
        }
        float dt = 1f / RATE, out = 0f;
        float n = noise();
        nLow += (n - nLow) * 0.3f;
        nHi = n - nLow;
        nBand += (nHi - nBand) * 0.35f;
        // the bass: a square through a resonant low-pass snapping shut, staccato
        if (bAge < 0.25f) {
            bAge += dt;
            bPh += bF * dt;
            if (bPh > 1f) bPh -= 1f;
            float sq = bPh < 0.5f ? 1f : -1f;
            float cut = 120f + 1800f * (float) Math.exp(-bAge / 0.04f);
            float f = Math.min(0.9f, 2f * (float) Math.sin(Math.PI * cut / RATE));
            bLow += f * bBand;
            bBand += f * (sq - bLow - 0.6f * bBand);
            float env = Math.min(1f, bAge / 0.002f) * (bAge < 0.09f ? 1f : (float) Math.exp(-(bAge - 0.09f) / 0.015f));
            out += bLow * env * 0.22f;
        }
        // the chords: three saws a note, detuned, brassy, cut short
        if (cAge < 0.3f) {
            cAge += dt;
            float s = 0f;
            for (int k = 0; k < 9; k++) {
                cPh[k] += cF[k / 3] * (1f + (k % 3 - 1) * 0.005f) * dt;
                if (cPh[k] > 1f) cPh[k] -= 1f;
                s += cPh[k] * 2f - 1f;
            }
            float env = Math.min(1f, cAge / 0.004f) * (cAge < 0.11f ? 1f : (float) Math.exp(-(cAge - 0.11f) / 0.03f));
            float k = 0.12f + 0.3f * (float) Math.exp(-cAge / 0.06f);
            cLow += (s - cLow) * k;
            cLow2 += (cLow - cLow2) * k;
            out += cLow2 * env * 0.035f;
        }
        // the lead: a bright square, short, into the echo
        float send = 0f;
        if (lAge < 0.3f) {
            lAge += dt;
            lPh += lF * dt;
            if (lPh > 1f) lPh -= 1f;
            float sq = lPh < 0.5f ? 1f : -1f;
            lLow += (sq - lLow) * 0.5f;
            float env = Math.min(1f, lAge / 0.003f) * (lAge < 0.1f ? 1f : (float) Math.exp(-(lAge - 0.1f) / 0.02f));
            send = lLow * env * 0.085f;
        }
        int from = echoAt - echoLen;
        if (from < 0) from += echo.length;
        float back = echo[from];
        echo[echoAt] = send + back * 0.3f;
        if (++echoAt == echo.length) echoAt = 0;
        out += send + back * 0.35f;
        // the drum machine
        if (kAge < 0.3f) {
            kAge += dt;
            float f = 52f + 100f * (float) Math.exp(-kAge / 0.025f);
            kPh += f * dt;
            out += (float) Math.sin(kPh * TWO_PI) * (float) Math.exp(-kAge / 0.12f) * 0.38f;
        }
        if (sAge < 0.2f) {
            sAge += dt;
            sPh += 220f * dt;
            out += (float) Math.sin(sPh * TWO_PI) * (float) Math.exp(-sAge / 0.03f) * 0.14f + nHi * (float) Math.exp(-sAge / 0.06f) * 0.17f;
        }
        if (clapAge < 0.15f) {
            clapAge += dt;
            // three quick slaps and a tail, the clap of the drum machine
            float t = clapAge, e = t < 0.03f ? ((int) (t / 0.01f) % 2 == 0 ? 1f : 0.3f) : (float) Math.exp(-(t - 0.03f) / 0.04f);
            out += nBand * e * 0.2f;
        }
        if (hAge < 0.08f) {
            hAge += dt;
            out += nHi * (float) Math.exp(-hAge / 0.015f) * hVel * 0.05f;
        }
        if (shAge < 0.08f) {
            shAge += dt;
            out += nBand * Math.min(1f, shAge / 0.01f) * (float) Math.exp(-shAge / 0.025f) * 0.025f;
        }
        return out;
    }
}
