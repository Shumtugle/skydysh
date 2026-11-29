package com.shumtugle.skydysh;

import java.util.Random;

/**
 * The night's music at the wheel and in the air, made as it plays: neon of the eighties' seaside
 * cities, about a hundred and six beats a minute, straight. A bass of saws in eighths through a
 * closing filter, the chord's root and its octave; a wide pad of detuned saws holding the chords;
 * a kick that drops in pitch, on one and three and one step more; a snare with a big room behind it cut off short, as those records'
 * gates cut it; hats in sixteenths, an open one on the off-beats; and now and then a lead, a thin
 * pulse gliding from note to note with an echo a dotted eighth behind, or in the quiet stretches
 * an arpeggio running up the chord through the same echo.
 *
 * The chords are minor-key turns, a chord every two bars, eight bars to a turn. The whole goes by
 * eight-bar sections: a start (the pad and the bass, hats), full (the drums in), full with the
 * lead, a break (the drums and bass out, the arpeggio running); never the same section twice
 * running but full. The lead's phrase is made new for each of its sections from a few notes of
 * the minor pentatonic: two bars asked, two answered, asked again, closed on the key.
 *
 * Every voice is a few lines of arithmetic, as in the town's beat.
 */
final class Neon {
    private static final float RATE = Synth.RATE;
    private static final float TWO_PI = (float) (Math.PI * 2.0);

    static final float BPM = 106f;
    private final Random rnd;
    private int seed = 0x2F6B4A1D;
    private final int perStep = (int) (RATE * 60f / BPM / 4f);
    private int inStep, step = -1, bar = -1;

    // ---- the harmony: turns of four chords, two bars each, as (degree over the key, minor?) ----
    private static final int[][] TURNS = {
        {0, 1, 8, 0, 3, 0, 10, 0},
        {0, 1, 5, 1, 8, 0, 10, 0},
        {0, 1, 10, 0, 8, 0, 10, 0},
        {8, 0, 10, 0, 0, 1, 0, 1},
        {0, 1, 3, 0, 10, 0, 5, 1},
        {5, 1, 0, 1, 8, 0, 7, 0}};
    private static final int[] KEYS = {9, 4, 2, 11, 6, 7};
    private int key, turn;
    private final int[] pad = {57, 60, 64, 67};

    // ---- the sections ----
    private static final int START = 0, FULL = 1, LEAD = 2, BREAK = 3;
    private int section = START, sectionBar;
    private int bassKind;
    /** The lead's phrase for its section: per sixteenth of two bars, a note over the key (-1: rest). */
    private final int[] motif = new int[32], answer = new int[32];
    private static final int[] PENTA = {0, 3, 5, 7, 10, 12, 15};

    Neon(long s) {
        rnd = new Random(s);
        key = KEYS[rnd.nextInt(KEYS.length)];
        turn = rnd.nextInt(TURNS.length);
        bassKind = rnd.nextInt(3);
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

    private int chordRoot() {
        return (key + TURNS[turn][((bar % 8) / 2) * 2]) % 12;
    }

    private boolean chordMinor() {
        return TURNS[turn][((bar % 8) / 2) * 2 + 1] == 1;
    }

    /** A new section: what plays in it; for the lead, its phrase. */
    private void newSection() {
        int was = section;
        if (bar == 0) section = START;
        else {
            do {
                int r = rnd.nextInt(10);
                section = r < 3 ? FULL : r < 7 ? LEAD : r < 9 ? BREAK : START;
            } while (section == was && section != FULL);
        }
        if (rnd.nextInt(3) > 0) turn = rnd.nextInt(TURNS.length);
        if (rnd.nextInt(6) == 0) key = KEYS[rnd.nextInt(KEYS.length)];
        bassKind = rnd.nextInt(3);
        if (section == LEAD) {
            java.util.Arrays.fill(motif, -1);
            int at = rnd.nextInt(2), n = 0;
            int note = PENTA[2 + rnd.nextInt(3)];
            while (at < 28 && n < 8) {
                motif[at] = note;
                n++;
                at += new int[]{2, 2, 3, 4, 1, 6}[rnd.nextInt(6)];
                int move = rnd.nextInt(5) - 2;
                int idx = 0;
                for (int k = 0; k < PENTA.length; k++) if (PENTA[k] == note) idx = k;
                note = PENTA[Math.max(0, Math.min(PENTA.length - 1, idx + move))];
            }
            System.arraycopy(motif, 0, answer, 0, 32);
            // the answer: its last notes turned, the first bar the same
            for (int k = 31; k >= 16; k--)
                if (answer[k] >= 0) {
                    answer[k] = PENTA[rnd.nextInt(PENTA.length)];
                    break;
                }
            for (int k = 16; k < 32; k++) if (answer[k] >= 0 && rnd.nextInt(3) == 0) answer[k] = PENTA[rnd.nextInt(5)];
        }
    }

    /** A new bar: the pad put nearest its last chord. */
    private void newBar() {
        bar++;
        sectionBar = bar % 8;
        if (sectionBar == 0) newSection();
        if (bar % 2 != 0) return;
        int root = chordRoot();
        int[] v = chordMinor() ? new int[]{0, 3, 7, 14} : new int[]{0, 4, 7, 14};
        int lastMid = (pad[0] + pad[3]) / 2, best = 48, bestD = 999;
        for (int base = 45; base <= 62; base++) {
            if ((base - root + 120) % 12 != 0 || base + v[3] > 79) continue;
            int d = Math.abs(base + 7 - lastMid);
            if (d < bestD) {
                bestD = d;
                best = base;
            }
        }
        for (int k = 0; k < 4; k++) pad[k] = best + v[k];
        for (int k = 0; k < 4; k++) padTo[k] = hz(pad[k]);
    }

    // ---- the voices' state ----
    private final float[] padTo = new float[4], padF = new float[4];
    private final float[] padPh = new float[12];
    private float padLevel, padLp, padLp2;
    private float bassPh, bassF, bassEnv, bassCut, bassLow, bassBand;
    private float kickPh, kickAge = 9f, snareAge = 9f, snarePh, hatAge = 9f, hatVel, openAge = 9f;
    private float leadPh, leadF, leadTo, leadEnv, leadAge = 9f, leadOn, leadLp, vib;
    private float arpPh, arpF, arpAge = 9f, arpLp;
    private final float[] echo = new float[(int) (RATE * 0.5f)];
    private int echoAt;
    private final int echoLen = (int) (RATE * 60f / BPM * 0.75f);
    private float nLow, nHi;
    /** The kick's one step besides one and three, this bar (or none). */
    private int kickExtra = -1;

    private void onStep() {
        step = (step + 1) % 16;
        if (step == 0) {
            newBar();
            kickExtra = new int[]{-1, 10, 11, 6, 14}[rnd.nextInt(5)];
        }
        boolean drums = section == FULL || section == LEAD;
        boolean bass = section != BREAK;
        // the kick on the beats, the snare on two and four, gated
        if (drums && (step == 0 || step == 8 || step == kickExtra)) { kickAge = 0f; kickPh = 0f; }
        if (drums && (step == 4 || step == 12)) snareAge = 0f;
        if (drums && sectionBar == 7 && step >= 12 && step % 2 == 0 && rnd.nextInt(2) == 0) snareAge = 0f;
        // the hats: sixteenths, the off-beats harder; an open one on the off-beat eighths
        if (section != BREAK || step % 2 == 0) {
            hatAge = 0f;
            hatVel = step % 4 == 2 ? 1f : step % 2 == 0 ? 0.55f : 0.35f;
        }
        if (drums && step % 4 == 2 && section == LEAD) openAge = 0f;
        // the bass: eighths, the root and its octave by the figure
        if (bass && step % 2 == 0) {
            int r = 33 + chordRoot();
            if (r > 40) r -= 12;
            int e = step / 2;
            boolean up = bassKind == 1 ? e % 2 == 1 : bassKind == 2 ? (e % 4 == 3 || e == 6) : false;
            if (bassKind == 0 && e == 7) r += 7;
            bassF = hz(r + (up ? 12 : 0));
            bassEnv = 1f;
            bassCut = 1f;
        }
        if (bass && bassKind == 2 && step % 4 == 3) {
            bassEnv = 0.7f;
            bassCut = 0.8f;
        }
        // the lead: its phrase, asked and answered, closed on the key in the last bar
        if (section == LEAD) {
            int at = (sectionBar % 2) * 16 + step;
            int[] ph = sectionBar % 4 < 2 ? motif : answer;
            int note = ph[at];
            if (sectionBar == 7 && step == 8) note = 12;
            if (sectionBar == 7 && step > 8) note = -1;
            if (note >= 0) {
                leadTo = hz(69 + key % 12 + note - (key % 12 > 6 ? 12 : 0));
                if (leadAge > 1.5f) leadF = leadTo;
                leadAge = 0f;
                leadOn = 1f;
            } else if (ph[at] < 0 && step % 4 == 3 && rnd.nextInt(3) == 0) leadOn = 0f;
        } else leadOn = 0f;
        // the arpeggio in the break: up the chord in sixteenths, an octave over the pad
        if (section == BREAK || section == START && sectionBar >= 4) {
            int k = step % 4;
            arpF = hz(pad[k] + 12);
            arpAge = 0f;
        }
    }

    /** One sample of the night's music. */
    float next() {
        if (step < 0 || ++inStep >= perStep) {
            inStep = 0;
            onStep();
        }
        float dt = 1f / RATE, out = 0f;
        float n = noise();
        nLow += (n - nLow) * 0.25f;
        nHi = n - nLow;
        // the pad: three detuned saws a note, gliding to the chord, through a soft low-pass
        padLevel += ((section == BREAK ? 1f : 0.8f) - padLevel) * 0.0002f;
        float pad = 0f;
        for (int k = 0; k < 4; k++) {
            if (padF[k] == 0f) padF[k] = padTo[k];
            padF[k] += (padTo[k] - padF[k]) * 0.002f;
            for (int d = 0; d < 3; d++) {
                int i = k * 3 + d;
                padPh[i] += padF[k] * (1f + (d - 1) * 0.0045f) * dt;
                if (padPh[i] > 1f) padPh[i] -= 1f;
                pad += padPh[i] * 2f - 1f;
            }
        }
        padLp += (pad - padLp) * 0.09f;
        padLp2 += (padLp - padLp2) * 0.09f;
        out += padLp2 * padLevel * 0.028f;
        // the bass: a saw through a resonant low-pass closing after each note
        if (bassEnv > 0.001f) {
            bassPh += bassF * dt;
            if (bassPh > 1f) bassPh -= 1f;
            float saw = bassPh * 2f - 1f;
            bassEnv *= 0.99985f;
            bassCut *= 0.9994f;
            float f = Math.min(0.9f, 2f * (float) Math.sin(Math.PI * (90f + 1400f * bassCut) / RATE));
            bassLow += f * bassBand;
            bassBand += f * (saw - bassLow - 0.55f * bassBand);
            out += bassLow * bassEnv * 0.2f;
        }
        // the kick: a sine falling from a thump to a hum
        if (kickAge < 0.35f) {
            kickAge += dt;
            float f = 45f + 110f * (float) Math.exp(-kickAge / 0.03f);
            kickPh += f * dt;
            out += (float) Math.sin(kickPh * TWO_PI) * (float) Math.exp(-kickAge / 0.16f) * 0.42f;
        }
        // the snare: a body and a crack, then the room, held, and cut
        if (snareAge < 0.3f) {
            snareAge += dt;
            snarePh += 185f * dt;
            float body = (float) Math.sin(snarePh * TWO_PI) * (float) Math.exp(-snareAge / 0.04f);
            float crack = nHi * (float) Math.exp(-snareAge / 0.05f);
            float gate = snareAge < 0.19f ? 1f : (float) Math.exp(-(snareAge - 0.19f) / 0.008f);
            float room = (nLow * 1.6f + nHi * 0.5f) * Math.min(1f, snareAge / 0.012f) * (1f - snareAge * 2f) * gate;
            out += (body * 0.25f + crack * 0.22f + room * 0.18f);
        }
        if (hatAge < 0.1f) {
            hatAge += dt;
            out += nHi * (float) Math.exp(-hatAge / 0.018f) * hatVel * 0.05f;
        }
        if (openAge < 0.3f) {
            openAge += dt;
            out += nHi * (float) Math.exp(-openAge / 0.09f) * 0.035f;
        }
        // the lead and the arpeggio, into the echo
        float send = 0f;
        leadEnv += ((leadOn > 0f ? 1f : 0f) - leadEnv) * (leadOn > 0f ? 0.02f : 0.0015f);
        if (leadEnv > 0.001f) {
            leadAge += dt;
            leadF += (leadTo - leadF) * 0.0025f;
            vib += dt * 5.5f * TWO_PI;
            if (vib > TWO_PI) vib -= TWO_PI;
            float v = 1f + 0.004f * Math.min(1f, leadAge / 0.4f) * (float) Math.sin(vib);
            leadPh += leadF * v * dt;
            if (leadPh > 1f) leadPh -= 1f;
            float pulse = leadPh < 0.3f ? 1f : -0.43f;
            leadLp += (pulse - leadLp) * 0.3f;
            send += leadLp * leadEnv * 0.08f;
        }
        if (arpAge < 0.25f) {
            arpAge += dt;
            arpPh += arpF * dt;
            if (arpPh > 1f) arpPh -= 1f;
            float sq = arpPh < 0.5f ? 1f : -1f;
            arpLp += (sq - arpLp) * 0.2f;
            send += arpLp * (float) Math.exp(-arpAge / 0.07f) * 0.045f;
        }
        int from = echoAt - echoLen;
        if (from < 0) from += echo.length;
        float back = echo[from];
        echo[echoAt] = send + back * 0.38f;
        if (++echoAt == echo.length) echoAt = 0;
        out += send + back * 0.5f;
        return out;
    }
}
