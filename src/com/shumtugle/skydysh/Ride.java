package com.shumtugle.skydysh;

import java.util.Random;

/**
 * The music of the night drive test: a night ride in synths, made as it plays, a hundred and
 * eighteen beats a minute, straight. Under it all a bass in running sixteenths, root and octave,
 * chugging like the engine, its filter opening and closing over eight bars; long pads of detuned
 * saws over the minor's turn, pumping with the kick; a kick on the beat, a snare on two and four
 * with a long echo; closed hats; and now and then a lead, a held saw with a slow vibrato, gliding
 * from note to note, and a bell arpeggio high over it.
 *
 * Sections of eight bars: the bass and the pads alone, the drums come in, the lead over them, the
 * bell lifting it. How hard it goes can be asked (see lift): at none, the bass and the pads only;
 * at full, all of it, the bell always.
 */
final class Ride {
    private static final float RATE = Synth.RATE;
    private static final float TWO_PI = (float) (Math.PI * 2.0);

    static final float BPM = 118f;
    private final Random rnd;
    private int seed = 0x6C8E9CF5;
    private final int perStep = (int) (RATE * 60f / BPM / 4f);
    private int inStep, step = -1, bar = -1;

    private static final int OPEN = 0, DRIVE = 1, LEAD = 2, BELL = 3;
    private int section = OPEN;
    /** How hard it goes now, coming to what is asked (want): 0 to 1. */
    float lift = 0.5f;
    /** How hard it is asked to go: low before the loop, all of it round it. */
    static volatile float want = 0.5f;
    private static final int[] KEYS = {9, 4, 2, 7};
    private int key;
    /** Four-bar turns as degrees over the key (minor: i, VI, III, VII and the like). */
    private static final int[][] TURNS = {{0, 8, 3, 10}, {0, 10, 8, 7}, {0, 5, 8, 10}, {0, 8, 10, 10}};
    private int turn;
    private static final int[] MINOR = {0, 2, 3, 5, 7, 8, 10, 12, 14, 15, 17};
    /** The lead's line over four bars: a note a half bar (-1: held on). */
    private final int[] line = new int[8];
    /** The bell's figure over a bar: degrees per sixteenth. */
    private final int[] bell = new int[16];

    Ride(long s) {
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
        int idx = 4 + rnd.nextInt(3);
        for (int k = 0; k < line.length; k++) {
            if (k > 0 && rnd.nextInt(3) == 0) {
                line[k] = -1;
                continue;
            }
            line[k] = MINOR[idx];
            idx = Math.max(2, Math.min(MINOR.length - 1, idx + new int[]{-2, -1, -1, 1, 1, 2, 3}[rnd.nextInt(7)]));
        }
        int[] up = {0, 7, 12, 15, 19, 15, 12, 7};
        int shape = rnd.nextInt(3);
        for (int k = 0; k < 16; k++) bell[k] = shape == 0 ? up[k % 8] : shape == 1 ? up[(k * 3) % 8] : up[7 - k % 8];
    }

    private void newSection() {
        int was = section;
        if (bar == 0) section = OPEN;
        else {
            int r = rnd.nextInt(10);
            section = r < 1 ? OPEN : r < 4 ? DRIVE : r < 8 ? LEAD : BELL;
            if (section == was && rnd.nextBoolean()) section = (section + 1) % 4;
        }
        if (rnd.nextInt(2) == 0) newFigures();
        if (rnd.nextInt(3) == 0) turn = rnd.nextInt(TURNS.length);
        if (rnd.nextInt(8) == 0) key = KEYS[rnd.nextInt(KEYS.length)];
    }

    // ---- the voices ----
    private float bPh, bF, bAge = 9f, bLow, bBand;
    private final float[] pPh = new float[9], pF = new float[3], pTo = new float[3];
    private float pLow, pLow2;
    private float lPh, lF, lTo, lOn, vib;
    private float gPh, gF, gAge = 9f;
    private float kPh, kAge = 9f, sAge = 9f, sPh, hAge = 9f, pump = 1f;
    private float nLow, nHi, nBand;
    private final float[] echo = new float[(int) (RATE * 0.7f)];
    private int echoAt;
    private final int echoLen = (int) (RATE * 60f / BPM * 0.75f);

    private int root() {
        return TURNS[turn][bar % 4];
    }

    private boolean drums() {
        return section != OPEN && lift > 0.25f || lift > 0.8f;
    }

    private void onStep() {
        step = (step + 1) % 16;
        if (step == 0) {
            bar++;
            if (bar % 8 == 0) newSection();
            // the pads to the bar's chord
            int c = key + root();
            boolean minor = root() == 0 || root() == 5;
            int low = 52 + c % 12;
            if (low > 58) low -= 12;
            pTo[0] = hz(low);
            pTo[1] = hz(low + (minor ? 3 : 4));
            pTo[2] = hz(low + 7);
            if (pF[0] == 0f) System.arraycopy(pTo, 0, pF, 0, 3);
        }
        int c = key + root();
        // the bass: every sixteenth, root and root, the octave on the off sixteenths now and then
        int r = 33 + c % 12;
        if (r > 40) r -= 12;
        bF = hz(r + (step % 4 == 3 || step % 8 == 6 ? 12 : 0));
        bAge = 0f;
        // the lead: a note a half bar, held, gliding
        boolean lead = section == LEAD || section == BELL || lift > 0.9f;
        if (step % 8 == 0) {
            int note = line[(bar % 4) * 2 + step / 8];
            if (lead && note >= 0) {
                lTo = hz(69 + key + note - (key > 4 ? 12 : 0));
                if (lF == 0f) lF = lTo;
            }
        }
        lOn = lead ? 1f : 0f;
        // the bell, high over it
        if ((section == BELL || lift > 0.95f) && step % 2 == 0) {
            gF = hz(81 + key % 12 + bell[step] - 12);
            gAge = 0f;
        }
        // the drums
        if (drums()) {
            if (step % 4 == 0) {
                kAge = kPh = 0f;
                pump = 0f;
            }
            if (step == 4 || step == 12) sAge = 0f;
            if (step % 2 == 0) hAge = 0f;
        }
    }

    /** One sample of the night ride. */
    float next() {
        lift += (want - lift) * 0.00004f;
        if (step < 0 || ++inStep >= perStep) {
            inStep = 0;
            onStep();
        }
        float dt = 1f / RATE, out = 0f;
        float n = noise();
        nLow += (n - nLow) * 0.3f;
        nHi = n - nLow;
        nBand += (nHi - nBand) * 0.35f;
        pump += (1f - pump) * 0.00016f;
        // the bass: a saw through a resonant low-pass that opens and shuts over eight bars
        if (bAge < 0.2f) {
            bAge += dt;
            bPh += bF * dt;
            if (bPh > 1f) bPh -= 1f;
            float saw = bPh * 2f - 1f;
            float sweep = 0.5f - 0.5f * (float) Math.cos(TWO_PI * ((bar % 8) * 16 + Math.max(0, step)) / 128f);
            float cut = 180f + (500f + 900f * lift) * sweep + 700f * (float) Math.exp(-bAge / 0.02f);
            float f = Math.min(0.9f, 2f * (float) Math.sin(Math.PI * cut / RATE));
            bLow += f * bBand;
            bBand += f * (saw - bLow - 0.5f * bBand);
            float env = Math.min(1f, bAge / 0.002f) * (float) Math.exp(-bAge / 0.07f);
            out += bLow * env * 0.24f;
        }
        // the pads: three saws a note, detuned, sliding to the bar's chord, pumping with the kick
        float s = 0f;
        for (int k = 0; k < 3; k++) pF[k] += (pTo[k] - pF[k]) * 0.0004f;
        for (int k = 0; k < 9; k++) {
            pPh[k] += pF[k / 3] * (1f + (k % 3 - 1) * 0.006f) * dt;
            if (pPh[k] > 1f) pPh[k] -= 1f;
            s += pPh[k] * 2f - 1f;
        }
        pLow += (s - pLow) * 0.05f;
        pLow2 += (pLow - pLow2) * 0.05f;
        float pumped = drums() ? 0.35f + 0.65f * pump : 1f;
        out += pLow2 * 0.022f * pumped;
        // the lead: a held saw, gliding, a slow vibrato, into the echo
        float send = 0f;
        vib += dt * 5.2f;
        if (lOn > 0f && lTo > 0f) {
            lF += (lTo - lF) * 0.0015f;
            lPh += lF * (1f + 0.006f * (float) Math.sin(vib * TWO_PI * 0.2f)) * dt;
            if (lPh > 1f) lPh -= 1f;
            float saw = lPh * 2f - 1f;
            send += saw * 0.035f;
        }
        // the bell: a sine and its fifth partial, quick to die
        if (gAge < 0.5f) {
            gAge += dt;
            gPh += gF * dt;
            if (gPh > 1f) gPh -= 1f;
            float b = (float) Math.sin(gPh * TWO_PI) + 0.3f * (float) Math.sin(gPh * TWO_PI * 3.01f);
            send += b * (float) Math.exp(-gAge / 0.12f) * 0.05f;
        }
        // the snare's tail rides the same echo
        float snare = 0f;
        if (sAge < 0.25f) {
            sAge += dt;
            sPh += 190f * dt;
            snare = (float) Math.sin(sPh * TWO_PI) * (float) Math.exp(-sAge / 0.03f) * 0.12f + nBand * (float) Math.exp(-sAge / 0.08f) * 0.2f;
            send += snare * 0.4f;
            out += snare;
        }
        int from = echoAt - echoLen;
        if (from < 0) from += echo.length;
        float back = echo[from];
        echo[echoAt] = send + back * 0.42f;
        if (++echoAt == echo.length) echoAt = 0;
        out += send + back * 0.4f;
        // the kick, the hats
        if (kAge < 0.35f) {
            kAge += dt;
            float f = 48f + 110f * (float) Math.exp(-kAge / 0.03f);
            kPh += f * dt;
            out += (float) Math.sin(kPh * TWO_PI) * (float) Math.exp(-kAge / 0.15f) * 0.4f;
        }
        if (hAge < 0.06f) {
            hAge += dt;
            out += nHi * (float) Math.exp(-hAge / 0.012f) * (step % 4 == 2 ? 0.06f : 0.035f);
        }
        return out;
    }
}
