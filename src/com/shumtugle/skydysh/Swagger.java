package com.shumtugle.skydysh;

import java.util.Random;

/**
 * The port's music: cheeky funk-rock as the mid-nineties' sound cards played it, made as it plays,
 * about a hundred and twenty-six beats a minute. A bass of frequency modulation that pops: the
 * root, its octave thumbed up, the flat seventh and the fifth, ghost notes between, a slide into
 * the bar now and then; a crunchy guitar, fed back less than the chase's, hitting power chords
 * off the beat and pushing them ahead of the bar; brass stabs, short and bright, on the chords;
 * a rock kit with ghost notes on the snare and an open hat before the bar.
 *
 * Its figures are made as it goes, a bar or two long, and sections of eight bars turn them about:
 * the groove (bass, drums, guitar); the stabs over it; a break where the bass and drums are left
 * alone; the hook, guitar and bass playing one line together in octaves.
 */
final class Swagger {
    private static final float RATE = Synth.RATE;
    private static final float TWO_PI = (float) (Math.PI * 2.0);

    static final float BPM = 126f;
    private final Random rnd;
    private int seed = 0x5851F42D;
    private final int perStep = (int) (RATE * 60f / BPM / 4f);
    private int inStep, step = -1, bar = -1;

    private static final int GROOVE = 0, STABS = 1, BREAK = 2, HOOK = 3;
    private int section = GROOVE;
    private static final int[] ROOTS = {33, 31, 28, 35, 30};
    private int root = 33;
    /** The chords of the section's two-bar turn: over the root, a bar each. */
    private int chordA, chordB;

    /** The bass's figure over two bars: note over the chord's root (-1: rest), how hard (ghosts soft). */
    private final int[] bassNote = new int[32];
    private final float[] bassVel = new float[32];
    /** The guitar's hits over a bar: on (a power chord) or not, how long. */
    private final boolean[] gtrHit = new boolean[16];
    private final float[] gtrLen = new float[16];
    /** The brass's stabs over two bars. */
    private final boolean[] stab = new boolean[32];
    /** The hook: a line over two bars, played by the guitar and the bass together (-1: rest). */
    private final int[] hook = new int[32];
    private static final int[] FUNK = {0, 3, 5, 7, 10, 12, 0, 12};

    Swagger(long s) {
        rnd = new Random(s);
        root = ROOTS[rnd.nextInt(ROOTS.length)];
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
        int[][] turns = {{0, 0}, {0, 5}, {0, 10}, {0, 3}, {5, 0}, {0, 7}};
        int[] t = turns[rnd.nextInt(turns.length)];
        chordA = t[0];
        chordB = t[1];
        // the bass: the root on one, then a syncopated run of its tones and ghosts
        java.util.Arrays.fill(bassNote, -1);
        for (int k = 0; k < 32; k++) {
            if (k % 16 == 0) { bassNote[k] = 0; bassVel[k] = 1f; continue; }
            int r = rnd.nextInt(10);
            if (r < 4) { bassNote[k] = FUNK[rnd.nextInt(FUNK.length)]; bassVel[k] = 0.85f; }
            else if (r < 6) { bassNote[k] = bassNote[(k + 31) % 32] >= 0 ? bassNote[(k + 31) % 32] : 0; bassVel[k] = 0.3f; }
        }
        // the off-beat octave pop
        bassNote[6] = 12;
        bassVel[6] = 1f;
        // the guitar: off-beat chords, one pushed ahead of the bar
        java.util.Arrays.fill(gtrHit, false);
        int[][] g = {{2, 6, 10, 15}, {3, 7, 11, 14}, {2, 7, 10, 13}, {0, 3, 6, 10, 15}};
        for (int k : g[rnd.nextInt(g.length)]) {
            gtrHit[k] = true;
            gtrLen[k] = 0.08f + rnd.nextInt(3) * 0.08f;
        }
        // the stabs
        java.util.Arrays.fill(stab, false);
        int[][] st = {{3, 6, 14, 19, 22}, {2, 10, 18, 26, 30}, {6, 7, 14, 22, 23, 30}};
        for (int k : st[rnd.nextInt(st.length)]) stab[k] = true;
        // the hook: a cocky line, landing on the root
        java.util.Arrays.fill(hook, -1);
        int at = 0;
        while (at < 28) {
            hook[at] = FUNK[rnd.nextInt(6)];
            at += new int[]{1, 2, 2, 3, 4}[rnd.nextInt(5)];
        }
        hook[28] = 0;
    }

    private void newSection() {
        int was = section;
        do {
            int r = rnd.nextInt(10);
            section = r < 4 ? GROOVE : r < 7 ? STABS : r < 8 ? BREAK : HOOK;
        } while (section == was && section != GROOVE);
        if (bar == 0) section = GROOVE;
        if (rnd.nextInt(2) == 0) newFigures();
        if (rnd.nextInt(5) == 0) root = ROOTS[rnd.nextInt(ROOTS.length)];
    }

    // ---- the voices ----
    private float bPh, bF, bTo, bAge = 9f, bVel, bLow;
    private final float[] gPh = new float[3], gFb = new float[3], gF = new float[3];
    private float gAge = 9f, gHold, gLow;
    private final float[] sPh = new float[3], sF = new float[3];
    private float sAge = 9f;
    private float kPh, kAge = 9f, snAge = 9f, snVel, snPh, hAge = 9f, hVel, oAge = 9f;
    private float nLow, nHi;

    private int chordNow() {
        return (bar % 2 == 0 ? chordA : chordB);
    }

    private void onStep() {
        step = (step + 1) % 32;
        if (step % 16 == 0) {
            bar++;
            if (bar % 8 == 0 && step == 0) newSection();
        }
        int s16 = step % 16, c = root + chordNow();
        boolean hookOn = section == HOOK;
        // the bass
        int bn = hookOn ? hook[step] : bassNote[step];
        if (bn >= 0) {
            bTo = hz(c + bn);
            // a slide up into the bar now and then; otherwise straight to the note
            bF = s16 == 0 && rnd.nextInt(4) == 0 ? bTo * 0.84f : bTo;
            bAge = 0f;
            bVel = hookOn ? 0.9f : bassVel[step];
        }
        // the guitar: off the beat, or the hook with the bass
        if (section != BREAK) {
            if (hookOn) {
                if (hook[step] >= 0) guitar(c + 12 + hook[step], false, 0.12f);
            } else if (gtrHit[s16]) guitar(c + 12, true, gtrLen[s16]);
        }
        // the brass
        if (section == STABS && stab[step]) {
            int top = c + 36;
            sF[0] = hz(top);
            sF[1] = hz(top + (chordNow() == 0 ? 3 : 4));
            sF[2] = hz(top + 10);
            sAge = 0f;
        }
        // the drums: kick on one and the and of two, more now and then; snare on two and four, ghosts
        if (s16 == 0 || s16 == 6 || s16 == 10 && rnd.nextInt(2) == 0) kAge = kPh = 0f;
        if (s16 == 4 || s16 == 12) { snAge = 0f; snVel = 1f; }
        else if ((s16 == 7 || s16 == 9 || s16 == 15) && rnd.nextInt(3) == 0) { snAge = 0f; snVel = 0.25f; }
        if (s16 % 2 == 0) { hAge = 0f; hVel = s16 % 4 == 0 ? 0.9f : 0.6f; }
        if (s16 == 14) oAge = 0f;
        if (bar % 8 == 7 && s16 >= 12) { snAge = 0f; snVel = 0.8f; }
    }

    private void guitar(int note, boolean chord, float len) {
        gF[0] = hz(note);
        gF[1] = chord ? hz(note + 7) : 0f;
        gF[2] = chord ? hz(note + 12) : 0f;
        gAge = 0f;
        gHold = len;
    }

    /** One sample of the port. */
    float next() {
        if (step < 0 || ++inStep >= perStep) {
            inStep = 0;
            onStep();
        }
        float dt = 1f / RATE, out = 0f;
        float n = noise();
        nLow += (n - nLow) * 0.3f;
        nHi = n - nLow;
        // the bass: FM, its index jumping at the pluck (the pop), a slide to the note
        if (bAge < 0.6f) {
            bAge += dt;
            bF += (bTo - bF) * 0.004f;
            bPh += bF * dt;
            if (bPh > 1f) bPh -= 1f;
            float idx = 0.4f + 2.2f * bVel * (float) Math.exp(-bAge / 0.025f);
            float v = (float) Math.sin(bPh * TWO_PI + idx * (float) Math.sin(bPh * TWO_PI * 2f));
            float env = Math.min(1f, bAge / 0.002f) * (float) Math.exp(-bAge / (bVel < 0.5f ? 0.04f : 0.22f));
            bLow += (v - bLow) * 0.5f;
            out += bLow * env * bVel * 0.24f;
        }
        // the guitar: crunch, not the chase's buzz
        if (gAge < 0.8f) {
            gAge += dt;
            float s = 0f;
            for (int k = 0; k < 3; k++) {
                if (gF[k] == 0f) continue;
                gPh[k] += gF[k] * dt;
                if (gPh[k] > 1f) gPh[k] -= 1f;
                float v = (float) Math.sin(gPh[k] * TWO_PI + gFb[k] * 0.9f);
                gFb[k] = v;
                s += v;
            }
            float env = Math.min(1f, gAge / 0.002f) * (gAge < gHold ? 1f : (float) Math.exp(-(gAge - gHold) / 0.03f));
            float d = s * 1.8f;
            gLow += (d / (1f + Math.abs(d)) - gLow) * 0.45f;
            out += gLow * env * 0.15f;
        }
        // the brass: FM, its brightness swelling in and falling off, short
        if (sAge < 0.35f) {
            sAge += dt;
            float env = Math.min(1f, sAge / 0.015f) * (float) Math.exp(-Math.max(0f, sAge - 0.08f) / 0.05f);
            float idx = 0.5f + 2.5f * env;
            float b = 0f;
            for (int k = 0; k < 3; k++) {
                sPh[k] += sF[k] * dt;
                if (sPh[k] > 1f) sPh[k] -= 1f;
                b += (float) Math.sin(sPh[k] * TWO_PI + idx * (float) Math.sin(sPh[k] * TWO_PI));
            }
            out += b * env * 0.05f;
        }
        // the kit
        if (kAge < 0.3f) {
            kAge += dt;
            float f = 48f + 120f * (float) Math.exp(-kAge / 0.02f);
            kPh += f * dt;
            out += (float) Math.sin(kPh * TWO_PI) * (float) Math.exp(-kAge / 0.1f) * 0.36f;
        }
        if (snAge < 0.25f) {
            snAge += dt;
            snPh += 195f * dt;
            out += ((float) Math.sin(snPh * TWO_PI) * (float) Math.exp(-snAge / 0.035f) * 0.18f
                    + nHi * (float) Math.exp(-snAge / 0.08f) * 0.24f) * snVel;
        }
        if (hAge < 0.1f) {
            hAge += dt;
            out += nHi * (float) Math.exp(-hAge / 0.02f) * hVel * 0.05f;
        }
        if (oAge < 0.4f) {
            oAge += dt;
            out += nHi * (float) Math.exp(-oAge / 0.12f) * 0.04f;
        }
        return out;
    }
}
