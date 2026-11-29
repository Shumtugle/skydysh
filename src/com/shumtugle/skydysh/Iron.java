package com.shumtugle.skydysh;

import java.util.Random;

/**
 * The chase's music, and the mine's: metal as the early nineties' sound cards played it, made as
 * it plays; about a hundred and fifty beats a minute. A guitar of frequency modulation, the
 * modulator fed back on itself until it buzzes, then driven into a soft clip: palm-muted
 * sixteenths on the low root, power chords (the root, its fifth, its octave) hit and held between
 * them; a bass of the same kind under it, doubling the root; a kick, a short snare, a ride in
 * eighths, a crash at each section's head.
 *
 * Its riffs are made as it goes, two bars each, from a pedal on the root and a line against it:
 * steps of the minor and the flattened fifth, a chromatic run down to close the second bar. A
 * section is eight bars: the riff, the riff with its close turned, the riff again a key up, or a
 * half-time stretch where the chords ring and the drums lie back; now and then a lead over the
 * riff, the same buzzing voice an octave and more up, bending into its notes. No two sections the
 * same running.
 */
final class Iron {
    private static final float RATE = Synth.RATE;
    private static final float TWO_PI = (float) (Math.PI * 2.0);

    static final float BPM = 150f;
    private final Random rnd;
    private int seed = 0x3C6EF372;
    private final int perStep = (int) (RATE * 60f / BPM / 4f);
    private int inStep, step = -1, bar = -1;

    /** The riff: per sixteenth of two bars, a note over the root (-1: rest), chug (muted) or chord. */
    private final int[] riffNote = new int[32];
    private final boolean[] riffChord = new boolean[32];
    private final float[] riffLen = new float[32];
    /** What the line against the pedal is made of: the minor's steps and the flat fifth. */
    private static final int[] LINE = {3, 5, 6, 7, 10, 12, 1};
    private static final int[] ROOTS = {28, 31, 33, 30};
    private int root = 28, keyUp;
    private static final int RIFF = 0, TURN = 1, LEAD = 2, HALF = 3;
    private int section = RIFF;
    private boolean gallop;
    /** The lead's notes for its section: per sixteenth of two bars, over the root (-1: hold). */
    private final int[] lead = new int[32];
    private static final int[] BLUES = {0, 3, 5, 6, 7, 10, 12, 15};

    Iron(long s) {
        rnd = new Random(s);
        root = ROOTS[rnd.nextInt(2)];
        newRiff();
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

    /** A new riff: the pedal chugging, hits of the line between, a run down to close. */
    private void newRiff() {
        java.util.Arrays.fill(riffChord, false);
        for (int k = 0; k < 32; k++) {
            riffNote[k] = 0;
            riffLen[k] = 0.09f;
        }
        // where the line's hits fall in a bar, a few ways
        int[][] HITS = {{3, 6, 10, 13}, {4, 7, 12}, {2, 6, 9, 14}, {6, 11, 14}, {3, 8, 11}};
        for (int half = 0; half < 2; half++) {
            int[] h = HITS[rnd.nextInt(HITS.length)];
            for (int t : h) {
                int k = half * 16 + t;
                riffNote[k] = LINE[rnd.nextInt(LINE.length)];
                riffChord[k] = true;
                riffLen[k] = 0.18f + rnd.nextInt(3) * 0.09f;
                // the chugs right after a held chord rest under it
                if (k + 1 < 32 && riffLen[k] > 0.2f) riffNote[k + 1] = -1;
            }
        }
        // the close: a run down, four sixteenths, from the octave or the fifth
        int top = rnd.nextBoolean() ? 12 : 7;
        for (int k = 0; k < 4; k++) {
            riffNote[28 + k] = top - k;
            riffChord[28 + k] = top == 7;
            riffLen[28 + k] = 0.1f;
        }
        // some sixteenths of the pedal left out, for air
        for (int k = 0; k < 28; k++) if (!riffChord[k] && riffNote[k] == 0 && k % 4 == 1 && rnd.nextInt(3) == 0) riffNote[k] = -1;
        riffNote[0] = 0;
        riffChord[0] = true;
        riffLen[0] = 0.2f;
    }

    private void turnClose() {
        int[] runs = {7, 6, 5, 3, 12, 10, 8, 7, 3, 2, 1, 0, 6, 5, 3, 1};
        int r = rnd.nextInt(4) * 4;
        for (int k = 0; k < 4; k++) {
            riffNote[28 + k] = runs[r + k];
            riffChord[28 + k] = rnd.nextBoolean();
        }
    }

    private void newSection() {
        int was = section;
        do {
            int r = rnd.nextInt(10);
            section = r < 3 ? RIFF : r < 5 ? TURN : r < 8 ? LEAD : HALF;
        } while (section == was);
        if (bar == 0) section = RIFF;
        if (rnd.nextInt(3) == 0 || section == RIFF) newRiff();
        else if (section == TURN) turnClose();
        keyUp = section == TURN && rnd.nextBoolean() ? 2 : 0;
        if (rnd.nextInt(5) == 0) root = ROOTS[rnd.nextInt(ROOTS.length)];
        gallop = section != HALF && rnd.nextInt(3) == 0;
        if (section == LEAD) {
            java.util.Arrays.fill(lead, -1);
            int at = 0, note = BLUES[3 + rnd.nextInt(4)];
            while (at < 32) {
                lead[at] = note;
                at += new int[]{2, 2, 1, 3, 4, 6}[rnd.nextInt(6)];
                int idx = 0;
                for (int k = 0; k < BLUES.length; k++) if (BLUES[k] == note) idx = k;
                idx = Math.max(0, Math.min(BLUES.length - 1, idx + rnd.nextInt(5) - 2));
                note = BLUES[idx];
            }
        }
        crashAge = 0f;
    }

    // ---- the voices ----
    private static final int GTR = 3;
    private final float[] gPh = new float[GTR], gFb = new float[GTR], gF = new float[GTR];
    private float gAge = 9f, gHold, gMute, gLow, gOn;
    private float bPh, bF, bAge = 9f, bHold;
    private float kPh, kAge = 9f, sAge = 9f, sPh, rideAge = 9f, rideVel, crashAge = 9f;
    private float lPh, lFb, lF, lTo, lEnv, lOn, lAge, lLow;
    private float nLow, nHi, nHi2;

    private void hit(int note, boolean chord, float len) {
        int r = root + keyUp + note;
        gF[0] = hz(r + 12);
        gF[1] = chord ? hz(r + 19) : 0f;
        gF[2] = chord ? hz(r + 24) : 0f;
        gAge = 0f;
        gHold = len;
        gMute = chord ? 0f : 1f;
        gOn = chord ? 1f : 0.8f;
        bF = hz(r);
        bAge = 0f;
        bHold = len;
    }

    private void onStep() {
        step = (step + 1) % 32;
        if (step % 16 == 0) {
            bar++;
            if (bar % 8 == 0 && step == 0) newSection();
        }
        int barInSection = bar % 8;
        boolean half = section == HALF;
        // the guitar and the bass: the riff; in the half-time stretch only its chords, ringing
        int note = riffNote[step];
        if (half) {
            if (riffChord[step] || step % 8 == 0) hit(riffNote[step] < 0 ? 0 : riffNote[step], true, 0.6f);
        } else if (note >= 0) hit(note, riffChord[step], riffLen[step]);
        // the drums
        if (half) {
            if (step % 16 == 0) kAge = kPh = 0f;
            if (step % 16 == 8) sAge = 0f;
            if (step % 4 == 0) { rideAge = 0f; rideVel = 0.8f; }
        } else {
            if (gallop ? step % 2 == 0 || step % 4 == 3 : step % 8 == 0 || step % 8 == 3 || step % 8 == 6) kAge = kPh = 0f;
            if (step % 8 == 4) sAge = 0f;
            if (barInSection == 7 && step >= 24 && step % 2 == 0) sAge = 0f;
            if (step % 2 == 0) { rideAge = 0f; rideVel = step % 4 == 0 ? 1f : 0.6f; }
        }
        // the lead, over the riff
        if (section == LEAD && barInSection >= 2) {
            int l = lead[step];
            if (l >= 0) {
                lTo = hz(root + keyUp + 36 + l);
                if (lOn == 0f) lF = lTo * 0.94f;
                lOn = 1f;
                lAge = 0f;
            }
            if (barInSection == 7 && step == 24) lOn = 0f;
        } else lOn = 0f;
    }

    /** A buzzing voice: a sine whose phase a fed-back twin bends. */
    private static float fm(float ph, float fb) {
        return (float) Math.sin(ph * TWO_PI + fb);
    }

    /** One sample of the chase. */
    float next() {
        if (step < 0 || ++inStep >= perStep) {
            inStep = 0;
            onStep();
        }
        float dt = 1f / RATE, out = 0f;
        float n = noise();
        nLow += (n - nLow) * 0.3f;
        nHi = n - nLow;
        nHi2 += (nHi - nHi2) * 0.5f;
        // the guitar: three fed-back FM voices, summed, driven, darkened when muted
        if (gAge < 1.2f) {
            gAge += dt;
            float s = 0f;
            for (int k = 0; k < GTR; k++) {
                if (gF[k] == 0f) continue;
                gPh[k] += gF[k] * dt;
                if (gPh[k] > 1f) gPh[k] -= 1f;
                float v = fm(gPh[k], gFb[k] * 1.4f);
                gFb[k] = v;
                s += v;
            }
            float env = Math.min(1f, gAge / 0.002f);
            env *= gMute > 0f ? (float) Math.exp(-gAge / 0.05f) : gAge < gHold ? 1f - gAge * 0.4f : (float) Math.exp(-(gAge - gHold) / 0.04f);
            float drive = s * 2.6f;
            float clip = drive / (1f + Math.abs(drive));
            gLow += (clip - gLow) * (gMute > 0f ? 0.18f : 0.5f);
            out += gLow * env * gOn * 0.21f;
        }
        // the bass: FM, plucked, the root an octave under
        if (bAge < 1f) {
            bAge += dt;
            bPh += bF * dt;
            if (bPh > 1f) bPh -= 1f;
            float idx = 1.2f * (float) Math.exp(-bAge / 0.06f);
            float v = (float) Math.sin(bPh * TWO_PI + idx * (float) Math.sin(bPh * TWO_PI));
            float env = Math.min(1f, bAge / 0.003f) * (bAge < bHold + 0.05f ? (float) Math.exp(-bAge / 0.5f) : (float) Math.exp(-(bAge - bHold) / 0.03f));
            out += v * env * 0.16f;
        }
        // the kick: short and hard
        if (kAge < 0.2f) {
            kAge += dt;
            float f = 50f + 140f * (float) Math.exp(-kAge / 0.015f);
            kPh += f * dt;
            out += (float) Math.sin(kPh * TWO_PI) * (float) Math.exp(-kAge / 0.07f) * 0.34f;
        }
        // the snare: a tone and a burst, no room
        if (sAge < 0.25f) {
            sAge += dt;
            sPh += 210f * dt;
            out += (float) Math.sin(sPh * TWO_PI) * (float) Math.exp(-sAge / 0.03f) * 0.18f
                    + nHi * (float) Math.exp(-sAge / 0.07f) * 0.26f;
        }
        // the ride and the crash: the highest of the noise
        if (rideAge < 0.3f) {
            rideAge += dt;
            out += nHi2 * (float) Math.exp(-rideAge / 0.06f) * rideVel * 0.04f;
        }
        if (crashAge < 1.6f) {
            crashAge += dt;
            out += nHi * (float) Math.exp(-crashAge / 0.45f) * 0.09f;
        }
        // the lead: one fed-back voice, bending up into its note, a wide vibrato once held
        lEnv += (lOn - lEnv) * (lOn > 0f ? 0.01f : 0.002f);
        if (lEnv > 0.001f) {
            lAge += dt;
            lF += (lTo - lF) * 0.0015f;
            float vib = 1f + 0.012f * Math.min(1f, Math.max(0f, lAge - 0.15f) / 0.3f) * (float) Math.sin(lAge * 6f * TWO_PI);
            lPh += lF * vib * dt;
            if (lPh > 1f) lPh -= 1f;
            float v = fm(lPh, lFb * 1.2f);
            lFb = v;
            float d = v * 3f;
            lLow += (d / (1f + Math.abs(d)) - lLow) * 0.35f;
            out += lLow * lEnv * 0.09f;
        }
        return out;
    }
}
