package com.shumtugle.skydysh;

import java.util.Random;

/**
 * The town's own beat, made as it plays: dry, mechanical, about a hundred and twenty-two beats a
 * minute, four on the floor; a plucked bass figure two or four bars long whose tail turns a step
 * aside; a rim, hats, a short tick like a relay's click. No pads, no tails of echo, no swells.
 *
 * It never goes round in rings: every two bars one part may be changed a little (a step moved, a
 * figure turned, a note put aside), every so many bars the whole may thin out or fill up, a part
 * drop out or come in; and how busy it is walks by steps, held a while at each, from quiet (a tick,
 * a hat, the bass now and then) to full (all of it, the hats in sixteenths), sometimes falling
 * silent for a while altogether. How much the world wants it busy (DRIVE: at the wheel, flying,
 * on a chase) leans the walk upward.
 *
 * Every voice is a few lines of arithmetic: the kick a sine falling in pitch, the rim a knock of
 * noise and a tone, the hats noise with its lows taken out, the bass a buzz through a closing
 * filter, the tick a quick bell.
 */
final class Groove {
    private static final float RATE = Synth.RATE;
    static final int STEPS = 16;

    private final Random rnd;
    private int seed = 0x1B873593;

    // the time: beats a minute, samples a sixteenth, where in the sixteenth, which step, which bar
    private float bpm = 122f;
    private int perStep, inStep, step, bar;

    // the parts as they stand: which steps sound, how hard, the bass's notes
    private final boolean[] kick = new boolean[STEPS], rim = new boolean[STEPS], hat = new boolean[STEPS], open = new boolean[STEPS], tick = new boolean[STEPS];
    private final float[] hatVel = new float[STEPS], tickVel = new float[STEPS];
    /** The bass: a figure of so many bars, a note (in semitones over the root, or none) and how hard, each step. */
    private int bassBars = 2;
    private final int[] bassNote = new int[STEPS * 4];
    private final float[] bassVel = new float[STEPS * 4];
    /** The root (a MIDI note), and the turn aside on the figure's tail. */
    private int root = 41, tail;
    private final int[] tickNotes = new int[3];

    // how busy: now, what it walks toward, how long it is held there; silent for so many bars
    float busy = 0.5f, busyTo = 0.5f;
    int holdBars = 8, quietBars, sinceChange;
    /** Which parts play now (they come and go with how busy it is, and on their own now and then). */
    private boolean kickOn = true, rimOn, hatOn = true, bassOn = true, tickOn;
    /** How much the world wants it busy, 0 to 1 (eased by the caller). */
    float drive;

    Groove(long seed) {
        rnd = new Random(seed);
        setTempo(120f + rnd.nextInt(5));
        root = 38 + rnd.nextInt(6);
        newKick();
        newRim();
        newHats();
        newBass();
        newTick();
    }

    private void setTempo(float b) {
        bpm = b;
        perStep = Math.round(RATE * 60f / bpm / 4f);
    }

    private float noise() {
        seed ^= seed << 13;
        seed ^= seed >>> 17;
        seed ^= seed << 5;
        return seed * (1f / 2147483648f);
    }

    // ---- the parts written ----

    /** Four on the floor; now and then a ghost on the sixteenth before a beat. */
    private void newKick() {
        for (int s = 0; s < STEPS; s++) kick[s] = s % 4 == 0;
        if (rnd.nextInt(3) == 0) kick[rnd.nextBoolean() ? 15 : 7] = true;
        if (rnd.nextInt(5) == 0) kick[10] = true;
    }

    /** The rim: on two and four, or pushed off them, or a pattern spread evenly over the bar. */
    private void newRim() {
        java.util.Arrays.fill(rim, false);
        switch (rnd.nextInt(4)) {
            case 0: rim[4] = rim[12] = true; break;
            case 1: rim[3] = rim[11] = true; break;
            case 2: rim[4] = rim[11] = rim[14] = true; break;
            default: euclid(rim, 3 + rnd.nextInt(2), rnd.nextInt(STEPS));
        }
    }

    /** The hats: on the off-beats, more of them the busier, a loud and a soft one by turns; an open one now and then. */
    private void newHats() {
        java.util.Arrays.fill(hat, false);
        java.util.Arrays.fill(open, false);
        int n = busy < 0.35f ? 4 : busy < 0.7f ? 6 + rnd.nextInt(3) : 10 + rnd.nextInt(5);
        euclid(hat, n, 2);
        for (int s = 2; s < STEPS; s += 4) hat[s] = true;
        for (int s = 0; s < STEPS; s++) hatVel[s] = s % 4 == 2 ? 0.9f : 0.45f + rnd.nextFloat() * 0.25f;
        if (rnd.nextInt(3) == 0) open[rnd.nextBoolean() ? 14 : 6] = true;
    }

    /**
     * The bass: a figure of two or four bars on the root, its fifth, its minor third and seventh and
     * octave, mostly the root; short notes on sixteenths, sparser when quiet; its last note or two
     * turned a step aside (up or down), the tail that keeps it from sounding like a ring.
     */
    private void newBass() {
        bassBars = rnd.nextInt(3) == 0 ? 4 : 2;
        int[] near = {0, 0, 0, 0, 7, 12, 3, 10, 5};
        int n = STEPS * bassBars;
        float density = 0.22f + busy * 0.35f;
        for (int s = 0; s < n; s++) {
            boolean on = s % 4 == 2 ? rnd.nextFloat() < density + 0.35f : rnd.nextFloat() < density * (s % 2 == 1 ? 0.6f : 1f);
            bassNote[s] = on ? near[rnd.nextInt(near.length)] : -99;
            bassVel[s] = 0.6f + rnd.nextFloat() * 0.4f;
        }
        tail = rnd.nextBoolean() ? 1 : rnd.nextBoolean() ? -2 : 2;
    }

    /** The tick: a few strokes spread evenly over the bar, turned somewhere, on two or three notes high up. */
    private void newTick() {
        java.util.Arrays.fill(tick, false);
        euclid(tick, 3 + rnd.nextInt(4), rnd.nextInt(STEPS));
        for (int s = 0; s < STEPS; s++) tickVel[s] = 0.5f + rnd.nextFloat() * 0.5f;
        int[] up = {24, 27, 31, 34, 36};
        for (int k = 0; k < tickNotes.length; k++) tickNotes[k] = up[rnd.nextInt(up.length)];
    }

    /** k strokes spread as evenly as can be over the bar's sixteen steps, the whole turned by rot. */
    private static void euclid(boolean[] into, int k, int rot) {
        for (int s = 0; s < STEPS; s++) if ((s * k) % STEPS < k) into[(s + rot) % STEPS] = true;
    }

    // ---- how it goes on, bar by bar ----

    /** A new bar: how busy, which parts, what is changed. */
    private void nextBar() {
        bar++;
        sinceChange++;
        // how busy walks by steps, held a while at each; the world's want leans it up
        if (--holdBars <= 0) {
            float[] levels = {0.2f, 0.45f, 0.7f, 0.95f};
            int k = rnd.nextInt(levels.length);
            busyTo = Math.max(levels[k], drive * 0.85f);
            holdBars = 8 * (1 + rnd.nextInt(4));
            // now and then a rest from it all, a while
            if (drive < 0.3f && rnd.nextInt(5) == 0) quietBars = 8 + rnd.nextInt(17);
        }
        busyTo = Math.max(busyTo, drive * 0.85f);
        busy += (busyTo - busy) * 0.34f;
        if (quietBars > 0) quietBars--;
        // the parts that play, by how busy (and a break of the kick now and then)
        kickOn = busy > 0.3f && !(bar % 16 >= 14 && rnd.nextInt(3) == 0);
        hatOn = busy > 0.15f;
        bassOn = busy > 0.25f || bar % 2 == 0;
        rimOn = busy > 0.55f;
        tickOn = busy < 0.4f || busy > 0.75f || rnd.nextInt(4) == 0;
        // every two bars a small change to one part; every so often a larger one
        if (bar % 2 == 0) {
            switch (rnd.nextInt(6)) {
                case 0: flip(hat, 1 + rnd.nextInt(STEPS - 1)); break;
                case 1: rotate(tick, rnd.nextBoolean() ? 1 : -1); break;
                case 2: {
                    int s = rnd.nextInt(STEPS * bassBars);
                    bassNote[s] = bassNote[s] < -50 ? 0 : rnd.nextInt(3) == 0 ? -99 : bassNote[s] == 0 ? 7 : 0;
                    break;
                }
                case 3: tail = -tail; break;
                case 4: if (rnd.nextInt(3) == 0) newRim(); break;
                default: break;
            }
        }
        if (sinceChange >= 8 && rnd.nextInt(4) == 0) {
            sinceChange = 0;
            switch (rnd.nextInt(5)) {
                case 0: newBass(); break;
                case 1: newHats(); break;
                case 2: newTick(); break;
                case 3: newKick(); break;
                default:
                    // the key moves, rarely: up a fourth or down a fifth, within the low register
                    root += rnd.nextBoolean() ? 5 : -7;
                    if (root < 36) root += 12;
                    if (root > 47) root -= 12;
                    break;
            }
        }
        if (bar % 64 == 0 && rnd.nextInt(3) == 0) setTempo(120f + rnd.nextInt(5));
    }

    private void flip(boolean[] p, int s) {
        p[s] = !p[s];
    }

    private static void rotate(boolean[] p, int by) {
        boolean[] q = p.clone();
        for (int s = 0; s < STEPS; s++) p[(s + by + STEPS) % STEPS] = q[s];
    }

    // ---- the voices ----

    private float kT = 9f, kAmp, kPh;
    private float rT = 9f, rAmp, rPh, rLp, rLp2;
    private float hT = 9f, hAmp, hLen, hLp;
    private float bT = 9f, bAmp, bPh, bF, bF2, bLp, bCut;
    private float tT = 9f, tAmp, tPh, tF;

    private void trigger() {
        int s = step;
        if (quietBars > 0) return;
        float b = busy;
        if (kickOn && kick[s]) {
            kT = 0f;
            kAmp = s % 4 == 0 ? 1f : 0.55f;
            kPh = 0f;
        }
        if (rimOn && rim[s]) {
            rT = 0f;
            rAmp = 0.55f + 0.3f * b;
            rPh = 0f;
        }
        if (hatOn && (hat[s] || open[s])) {
            hT = 0f;
            hAmp = hatVel[s] * (0.45f + 0.55f * b);
            hLen = open[s] ? 0.16f : 0.03f + 0.02f * b;
        }
        int bs = (bar % bassBars) * STEPS + s;
        if (bassOn && bassNote[bs] > -50) {
            int note = root + bassNote[bs];
            // the figure's tail turned aside: its last half bar
            if (bar % bassBars == bassBars - 1 && s >= 12) note += tail;
            bT = 0f;
            bAmp = bassVel[bs];
            bF = 440f * (float) Math.pow(2, (note - 69) / 12.0);
            bF2 = bF;
            // a note on the tail bends a little at its end, as if the figure leaned over
            if (bar % bassBars == bassBars - 1 && s == 14) bF2 = bF * (tail > 0 ? 1.06f : 0.94f);
            bCut = 0.35f + 0.25f * b + rnd.nextFloat() * 0.1f;
        }
        if (tickOn && tick[s]) {
            tT = 0f;
            tAmp = tickVel[s] * (busy < 0.4f ? 0.8f : 0.55f);
            tF = 440f * (float) Math.pow(2, (root + tickNotes[s % tickNotes.length] - 69) / 12.0);
        }
    }

    /** One sample of the beat, as it is. */
    float next() {
        if (inStep == 0) {
            trigger();
        }
        if (++inStep >= perStep) {
            inStep = 0;
            step = (step + 1) % STEPS;
            if (step == 0) nextBar();
        }
        float dt = 1f / RATE, out = 0f;
        // the kick: a sine falling from a knock to a low thump, short
        if (kT < 0.3f) {
            float f = 46f + 110f * (float) Math.exp(-kT * 38f);
            kPh += f * dt;
            float env = (float) Math.exp(-kT * 13f);
            out += (float) Math.sin(2 * Math.PI * kPh) * env * kAmp * 0.9f + (kT < 0.004f ? noise() * 0.3f * kAmp : 0f);
            kT += dt;
        }
        // the rim: a knock of noise round two kilohertz, a short tone under it
        if (rT < 0.08f) {
            float n = noise();
            rLp += (n - rLp) * 0.5f;
            rLp2 += (rLp - rLp2) * 0.15f;
            rPh += 380f * dt;
            float env = (float) Math.exp(-rT * 60f);
            out += ((rLp - rLp2) * 1.3f + 0.35f * (float) Math.sin(2 * Math.PI * rPh)) * env * rAmp * 0.55f;
            rT += dt;
        }
        // the hats: noise with its lows taken out
        if (hT < hLen + 0.02f) {
            float n = noise();
            hLp += (n - hLp) * 0.35f;
            float env = (float) Math.exp(-hT * (3.5f / hLen));
            out += (n - hLp) * env * hAmp * 0.22f;
            hT += dt;
        }
        // the bass: a buzz through a filter closing fast, the note short
        if (bT < 0.25f) {
            float f = bF + (bF2 - bF) * Math.min(1f, bT / 0.12f);
            bPh += f * dt;
            if (bPh > 1f) bPh -= 1f;
            float saw = bPh * 2f - 1f;
            float cut = bCut * (float) Math.exp(-bT * 22f) + 0.03f;
            bLp += (saw - bLp) * cut;
            float env = Math.min(1f, bT * 400f) * (float) Math.exp(-bT * 14f);
            out += bLp * env * bAmp * 0.6f;
            bT += dt;
        }
        // the tick: a quick bell, high, like a relay closing
        if (tT < 0.06f) {
            tPh += tF * dt;
            float env = (float) Math.exp(-tT * 90f);
            float ph = (float) (2 * Math.PI * tPh);
            out += (float) Math.sin(ph + 2.2f * env * (float) Math.sin(ph * 3.5f)) * env * tAmp * 0.22f;
            tT += dt;
        }
        return out;
    }
}
