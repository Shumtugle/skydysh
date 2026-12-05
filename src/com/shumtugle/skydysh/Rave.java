package com.shumtugle.skydysh;

import java.util.Random;

/**
 * The rink's rave, under the game on the ice: made as it plays, a hundred and forty beats a
 * minute, four on the floor. A kick with a click and a little grit; an open hat on every off-beat,
 * ticking hats between; a clap on two and four; an acid bass running sixteenths through a
 * squelching resonant filter, accents opening it, slides between some notes; stabs of a detuned
 * minor chord on the off-beats; all but the kick pumping with it.
 *
 * Eight bars to a section: the kick and the hats; the acid over them; all of it; and the break,
 * no kick, the bass shut down low, noise rising through eight bars and a snare roll into the drop.
 * The acid's figure changes now and then, the key every so often. While the organ plays one of
 * its moments the rave stands back (see Ambience).
 */
final class Rave {
    private static final float RATE = Synth.RATE;
    private static final float TWO_PI = (float) (Math.PI * 2.0);

    static final float BPM = 140f;
    private final Random rnd;
    private int seed = 0x7F4A7C15;
    private final int perStep = (int) (RATE * 60f / BPM / 4f);
    private int inStep, step = -1, bar = -1;

    private static final int BEATS = 0, ACID = 1, FULL = 2, BREAK = 3;
    /** The sections in turn, eight bars each, round and round (the first only at the start). */
    private static final int[] ORDER = {BEATS, ACID, FULL, FULL, BREAK, FULL, ACID, FULL, BREAK, FULL};
    private int at, section = BEATS;
    private static final int[] KEYS = {45, 43, 41, 46};
    private int key;
    // the acid's figure: a note a sixteenth (degrees of the minor scale; -1 rest), accented, sliding
    private static final int[] MINOR = {0, 3, 5, 7, 10, 12, 15};
    private final int[] acid = new int[16];
    private final boolean[] accent = new boolean[16], slide = new boolean[16];
    // where the stabs fall in a bar
    private final boolean[] stab = new boolean[16];

    Rave(long s) {
        rnd = new Random(s);
        key = KEYS[rnd.nextInt(KEYS.length)];
        newFigure();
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

    /** Its tonic now (midi). */
    int key() {
        return key;
    }

    private void newFigure() {
        for (int k = 0; k < 16; k++) {
            boolean rest = k % 4 != 0 && rnd.nextInt(4) == 0;
            acid[k] = rest ? -1 : k % 8 == 0 ? 0 : MINOR[rnd.nextInt(MINOR.length)];
            accent[k] = rnd.nextInt(3) == 0;
            slide[k] = rnd.nextInt(5) == 0;
        }
        int shape = rnd.nextInt(3);
        for (int k = 0; k < 16; k++)
            stab[k] = shape == 0 ? k % 4 == 2 : shape == 1 ? k == 2 || k == 6 || k == 10 || k == 13 : k == 3 || k == 6 || k == 11 || k == 14;
    }

    private void onStep() {
        step = (step + 1) % 16;
        if (step == 0) {
            bar++;
            if (bar > 0 && bar % 8 == 0) {
                at = at + 1 < ORDER.length ? at + 1 : 1;
                section = ORDER[at];
                if (rnd.nextInt(2) == 0) newFigure();
                if (rnd.nextInt(6) == 0) key = KEYS[rnd.nextInt(KEYS.length)];
            }
        }
        boolean breaking = section == BREAK;
        // the drums
        if (!breaking && step % 4 == 0) {
            kAge = kPh = 0f;
            pump = 0f;
        }
        if (!breaking || bar % 8 < 4) {
            if (step % 4 == 2) {
                hAge = 0f;
                hOpen = true;
            } else if (step % 2 == 1 && section != BEATS) {
                hAge = 0f;
                hOpen = false;
            }
        }
        if (section == FULL && (step == 4 || step == 12)) cAge = 0f;
        // the break's last bar: a snare roll, sixteenths, then thirty-seconds in its last beat
        if (breaking && bar % 8 == 7) {
            sAge = 0f;
            roll = true;
            sLoud = 0.25f + 0.75f * step / 15f;
        }
        // the acid, but over the beats alone
        if (section != BEATS) {
            int n = acid[step];
            if (n >= 0) {
                float f = hz(key - 12 + n);
                boolean glide = slide[(step + 15) % 16] && aGate;
                aTo = f;
                if (!glide) {
                    aF = f;
                    aAge = 0f;
                }
                aAcc = accent[step] ? 1f : 0.45f;
                aGate = true;
            } else aGate = false;
        }
        // the stabs
        if (section == FULL && stab[step]) {
            int r = key + 12;
            stF[0] = hz(r);
            stF[1] = hz(r + 3);
            stF[2] = hz(r + 7);
            stAge = 0f;
        }
    }

    // ---- the voices ----
    private float kPh, kAge = 9f, pump = 1f;
    private float hAge = 9f, cAge = 9f, sAge = 9f, sLoud;
    private boolean hOpen, roll;
    private float nLow, nHi, nBand, nB2;
    private float aPh, aF = 55f, aTo = 55f, aAge = 9f, aAcc, aLow, aBand;
    private boolean aGate;
    private final float[] stF = new float[3], stPh = new float[9];
    private float stAge = 9f, stLow, stLow2;
    private float rLow, rBand;

    /** One sample of the rave. */
    float next() {
        if (step < 0 || ++inStep >= perStep) {
            inStep = 0;
            onStep();
        }
        // in the roll's last beat, a stroke on each half of the step too
        if (roll && sAge > 0f && step >= 12 && inStep == perStep / 2) sAge = 0f;
        float dt = 1f / RATE, out = 0f, under = 0f;
        float n = noise();
        nLow += (n - nLow) * 0.35f;
        nHi = n - nLow;
        nBand += (nHi - nBand) * 0.4f;
        pump += (1f - pump) * 0.0003f;
        boolean breaking = section == BREAK;
        float into = breaking ? ((bar % 8) * 16 + step + inStep / (float) perStep) / 128f : 0f;
        // the acid: a saw through a resonant low-pass, its envelope opening it, an accent more
        if (section != BEATS) {
            aAge += dt;
            aF += (aTo - aF) * 0.004f;
            aPh += aF * dt;
            if (aPh > 1f) aPh -= 1f;
            float saw = aPh * 2f - 1f;
            float sweep = 0.5f - 0.5f * (float) Math.cos(TWO_PI * ((bar % 16) * 16 + step) / 256f);
            float env = (float) Math.exp(-aAge / (0.08f + 0.08f * aAcc));
            float cut = breaking ? 220f + 900f * into * into : 260f + 1400f * sweep * aAcc + 2200f * env * aAcc;
            float f = Math.min(0.85f, 2f * (float) Math.sin(Math.PI * cut / RATE));
            aLow += f * aBand;
            aBand += f * (saw - aLow - 0.22f * aBand);
            float gate = aGate ? 1f : (float) Math.exp(-aAge / 0.02f);
            float x = aLow * 0.9f;
            under += (x / (1f + Math.abs(x))) * gate * (0.55f + 0.45f * aAcc) * 0.32f;
        }
        // the stabs: three detuned saws a note, the chord's notes, quick to die
        if (stAge < 0.3f) {
            stAge += dt;
            float s = 0f;
            for (int k = 0; k < 9; k++) {
                stPh[k] += stF[k / 3] * (1f + (k % 3 - 1) * 0.008f) * dt;
                if (stPh[k] > 1f) stPh[k] -= 1f;
                s += stPh[k] * 2f - 1f;
            }
            stLow += (s - stLow) * 0.3f;
            stLow2 += (stLow - stLow2) * 0.3f;
            under += stLow2 * (float) Math.exp(-stAge / 0.09f) * 0.05f;
        }
        // the hats and the clap
        if (hAge < 0.2f) {
            hAge += dt;
            out += nHi * (float) Math.exp(-hAge / (hOpen ? 0.06f : 0.012f)) * (hOpen ? 0.11f : 0.05f);
        }
        if (cAge < 0.25f) {
            cAge += dt;
            // three quick slaps and a tail
            float t = cAge, burst = t < 0.03f ? (float) Math.exp(-(t % 0.01f) / 0.003f) : (float) Math.exp(-(t - 0.03f) / 0.06f);
            nB2 += (nBand - nB2) * 0.5f;
            out += (nBand - nB2) * burst * 0.5f;
        }
        if (sAge < 0.2f) {
            sAge += dt;
            out += nBand * (float) Math.exp(-sAge / 0.05f) * 0.22f * sLoud;
        }
        if (!breaking) roll = false;
        // the break: noise rising through a band climbing up
        if (breaking) {
            float c = 300f + 5000f * into * into;
            float f = Math.min(0.85f, 2f * (float) Math.sin(Math.PI * c / RATE));
            rLow += f * rBand;
            rBand += f * (n - rLow - 0.6f * rBand);
            out += rBand * into * into * 0.12f;
        }
        // all but the kick pumped by it
        out += under * (breaking ? 1f : 0.3f + 0.7f * pump);
        if (kAge < 0.4f) {
            kAge += dt;
            float f = 46f + 120f * (float) Math.exp(-kAge / 0.025f);
            kPh += f * dt;
            float k = (float) Math.sin(kPh * TWO_PI) * (float) Math.exp(-kAge / 0.18f) * 1.4f;
            out += (k / (1f + Math.abs(k))) * 0.55f + nHi * (float) Math.exp(-kAge / 0.002f) * 0.12f;
        }
        return out;
    }
}
