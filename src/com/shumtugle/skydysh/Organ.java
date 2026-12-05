package com.shumtugle.skydysh;

import java.util.Random;

/**
 * The rink's organ, as a hockey hall has one up under its roof: a drawbar organ through a
 * spinning speaker, made as it plays. Between the plays, and quietly under them, it walks through
 * waltzes of its own, three in a bar: the pedal on the first beat, the chord on the other two, a
 * tune over them; eight bars to a turn of chords, the tune new every turn, the key moving up now
 * and then.
 *
 * The game asks for its moments (see ask), and the organ answers at once, the waltz put by:
 *  - the faceoff: stamp, stamp, the stands clap; stamp, stamp, clap; a run up to a chord;
 *  - a charge (the puck racing at his goal): a run up the scale, the speaker spinning fast;
 *  - her goal: three short notes and a long chord, the stands clapping, a cheer;
 *  - his goal: two notes sagging down, the second bending lower;
 *  - the game won: the run, a fanfare over three chords, a long cheer;
 *  - the game lost: four notes down by half steps, the last one sinking.
 * Every tune is its own; none is anyone else's.
 *
 * The sound: each pipe-stop a sine in one table (the drawbars: the sub-octave, the unison, the
 * fifth, the octave, the twelfth, the fifteenth), a click as a key goes down, the speaker's
 * turning swaying the pitch and the loudness, slow or fast; the hall's echo round it all.
 */
final class Organ {
    private static final int RATE = Synth.RATE;
    private static final float TWO_PI = (float) (Math.PI * 2.0);

    /** What the game asks of it: nothing, the faceoff, a charge, her goal, his, the game won, the game lost. */
    static final int NONE = 0, FACEOFF = 1, CHARGE = 2, HERS = 3, HIS = 4, WON = 5, LOST = 6;
    private int asked = NONE;

    /** The game's moment, played at once, from the next sample. */
    void ask(int what) {
        asked = what;
    }

    // the time: beats a minute, samples to a beat
    static final float BPM = 138f;
    private static final int BEAT = (int) (RATE * 60f / BPM);

    private final Random rnd;
    private int seed = 0x3C6EF372;

    // ---- the stops: one cycle of the sub-octave holding every stop drawn, for the pedal and the hands ----
    private static final int TABLE = 1024;
    // the stops over the sub-octave: harmonic 1 the sub-octave, 2 the unison, 3 the fifth, 4 the
    // octave, 6 the twelfth, 8 the fifteenth; how far each is drawn, for the pedal, the chords, the tune
    private static final int[] HARM = {1, 2, 3, 4, 6, 8};
    private static final float[] PEDAL = {0.9f, 1f, 0.25f, 0.3f, 0f, 0f};
    private static final float[] CHORDS = {0f, 1f, 0.35f, 0.7f, 0.2f, 0.25f};
    private static final float[] TUNE = {0.45f, 1f, 0.6f, 0.8f, 0.4f, 0.6f};
    private static final float[][] TABLES = {table(PEDAL), table(CHORDS), table(TUNE)};
    private static final int T_PEDAL = 0, T_CHORDS = 1, T_TUNE = 2;

    private static float[] table(float[] draw) {
        float[] t = new float[TABLE + 1];
        float peak = 0f;
        for (int i = 0; i < TABLE; i++) {
            float a = TWO_PI * i / TABLE, s = 0f;
            for (int h = 0; h < HARM.length; h++) s += draw[h] * (float) Math.sin(a * HARM[h]);
            t[i] = s;
            peak = Math.max(peak, Math.abs(s));
        }
        for (int i = 0; i < TABLE; i++) t[i] /= peak;
        t[TABLE] = t[0];
        return t;
    }

    // ---- the keys down: up to so many at once ----
    private static final int KEYS = 12;
    private final float[] kPh = new float[KEYS], kStep = new float[KEYS], kBend = new float[KEYS], kLoud = new float[KEYS];
    private final float[] kEnv = new float[KEYS];
    private final int[] kLeft = new int[KEYS], kTable = new int[KEYS], kAge = new int[KEYS];
    private final boolean[] kOn = new boolean[KEYS];

    /** A key down: note (midi), held so many samples, from which stops, so loud; bending so many half steps over its length. */
    private void key(int note, int len, int table, float loud, float bend) {
        int k = 0;
        for (int i = 0; i < KEYS; i++)
            if (!kOn[i] && kEnv[i] < 1e-4f) {
                k = i;
                break;
            } else if (kAge[i] > kAge[k]) k = i;
        // the stops' table is a cycle of the sub-octave: half the note's own
        kStep[k] = 0.5f * hz(note) / RATE * TABLE;
        kBend[k] = bend == 0f ? 1f : (float) Math.pow(2.0, bend / 12.0 / Math.max(1, len));
        kLeft[k] = len;
        kTable[k] = table;
        kLoud[k] = loud;
        kAge[k] = 0;
        kOn[k] = true;
        click = Math.max(click, 0.5f * loud);
    }

    private static float hz(int midi) {
        return 440f * (float) Math.pow(2.0, (midi - 69) / 12.0);
    }

    // ---- the waltz ----
    private static final int[] MAJOR = {0, 2, 4, 5, 7, 9, 11};
    /** Eight-bar turns of chords, as degrees of the scale (0 the tonic). */
    private static final int[][] TURNS = {
        {0, 0, 3, 3, 4, 4, 0, 0},
        {0, 5, 3, 4, 0, 5, 1, 4},
        {0, 3, 0, 4, 0, 3, 4, 0},
        {0, 0, 1, 4, 4, 4, 0, 0},
        {0, 3, 4, 0, 5, 1, 4, 0},
    };
    /** A bar's rhythm, in eighths that start a note (6 to a bar): a long one, three crotchets, and so on. */
    private static final int[][] RHYTHMS = {{0}, {0, 2, 4}, {0, 4}, {0, 1, 2, 4}, {0, 2}, {0, 3, 4}};
    /** The waltz under the play, in half voice: so loud beside the game's moments. */
    static final float WALTZ = 0.6f;
    private int home = 53;                  // the key's tonic in the middle of the keyboard
    private int turn, bar = -1, eighth = -1, inEighth;
    private final int[] tune = new int[8 * 6];   // the tune of a turn: a note an eighth (0: none)
    private int last = 0;
    /** Samples before the waltz goes on again, after a moment of the game's. */
    private int rest;

    // ---- a moment of the game's: its keys and the stands' claps, at samples from its start ----
    private static final int EVENTS = 64;
    private final int[] eAt = new int[EVENTS], eNote = new int[EVENTS], eLen = new int[EVENTS], eTable = new int[EVENTS];
    private final float[] eLoud = new float[EVENTS], eBend = new float[EVENTS];
    private int events, eNext, moment = -1, momentLen;
    // claps (a note of -1) and a cheer (-2)
    private static final int CLAP = -1, CHEER = -2;

    // ---- the speaker turning: slow, or fast, coming up to it; the claps; the cheer; the hall ----
    private float spin = 0.8f, spinTo = 0.8f, spinPh;
    private float click, clickLow;
    private final float[] clapAge = new float[24];
    {
        java.util.Arrays.fill(clapAge, 1f);
    }
    private final int[] clapIn = new int[24];
    private final float[] clapBand = new float[2];
    private float cheer, cheerTo, cheerLow, cheerLow2, cheerPh;
    private final float[][] comb = {new float[677], new float[797], new float[911], new float[1031]};
    private final int[] combAt = new int[4];
    private final float[] combLow = new float[4];
    private final float[] pass = new float[225];
    private int passAt;

    Organ(long s) {
        rnd = new Random(s);
        home = 50 + rnd.nextInt(8);
        turn = rnd.nextInt(TURNS.length);
        newTune();
    }

    private float noise() {
        seed ^= seed << 13;
        seed ^= seed >>> 17;
        seed ^= seed << 5;
        return seed * (1f / 2147483648f);
    }

    /** The key's note for scale degree d (any, past the octave too) over the tonic at t. */
    private static int degree(int t, int d) {
        int o = d >= 0 ? d / 7 : -((6 - d) / 7);
        return t + 12 * o + MAJOR[d - 7 * o];
    }

    /** A new tune over the turn: chord notes on the strong beats, steps between, home at its end. */
    private void newTune() {
        java.util.Arrays.fill(tune, 0);
        int[] ch = TURNS[turn];
        int at = 7 + 2 * rnd.nextInt(2);         // a degree over the tonic, an octave up or so
        for (int b = 0; b < 8; b++) {
            int[] r = b == 7 ? RHYTHMS[0] : RHYTHMS[rnd.nextInt(RHYTHMS.length)];
            for (int i = 0; i < r.length; i++) {
                if (i == 0) {
                    // the bar's first: the chord's note nearest the last
                    int best = at, far = 99;
                    for (int c = 0; c < 3; c++)
                        for (int o = 7; o <= 14; o += 7) {
                            int d = ch[b] + 2 * c + o - (ch[b] + 2 * c >= 7 ? 7 : 0);
                            if (Math.abs(d - at) < far && d >= 7 && d <= 16) {
                                far = Math.abs(d - at);
                                best = d;
                            }
                        }
                    at = b == 7 ? 7 : best;
                } else {
                    at += new int[]{-2, -1, -1, 1, 1, 2}[rnd.nextInt(6)];
                    at = Math.max(6, Math.min(16, at));
                }
                tune[b * 6 + r[i]] = degree(home, at);
            }
        }
    }

    private void onEighth() {
        eighth = (eighth + 1) % 6;
        if (eighth == 0) {
            bar++;
            if (bar % 8 == 0) {
                if (bar > 0) {
                    if (rnd.nextInt(3) == 0) turn = rnd.nextInt(TURNS.length);
                    // now and then up a step: the hall livened
                    if (rnd.nextInt(5) == 0) home = home >= 57 ? home - 7 : home + 2;
                }
                newTune();
            }
        }
        if (rest > 0) return;
        int chord = TURNS[turn][bar % 8];
        int b = bar % 8;
        // the pedal on the first beat: the chord's root, every other bar its fifth
        if (eighth == 0) key(degree(home - 24, chord + (bar % 2 == 1 ? 4 : 0)), BEAT * 9 / 10, T_PEDAL, WALTZ * 0.55f, 0f);
        // the chord on the other two, short
        if (eighth == 2 || eighth == 4)
            for (int c = 0; c < 3; c++) key(degree(home - 12, chord + 2 * c + (chord + 2 * c < 2 ? 7 : 0)), BEAT * 45 / 100, T_CHORDS, WALTZ * 0.22f, 0f);
        int note = tune[b * 6 + eighth];
        if (note > 0) {
            int len = 1;
            while (eighth + len < 6 && tune[b * 6 + eighth + len] == 0) len++;
            key(note, len * BEAT / 2 - BEAT / 12, T_TUNE, WALTZ * 0.5f, 0f);
            last = note;
        }
    }

    // ---- the game's moments, written out ----

    private void put(float beats, int note, float lenBeats, int table, float loud, float bend) {
        if (events >= EVENTS) return;
        eAt[events] = (int) (beats * BEAT);
        eNote[events] = note;
        eLen[events] = Math.max(1, (int) (lenBeats * BEAT));
        eTable[events] = table;
        eLoud[events] = loud;
        eBend[events] = bend;
        events++;
        momentLen = Math.max(momentLen, eAt[events - 1] + eLen[events - 1]);
    }

    private void chord(float beats, float lenBeats, float loud, int... notes) {
        for (int n : notes) put(beats, n, lenBeats, T_TUNE, loud, 0f);
    }

    private void run(float from, int lowDegree, int steps) {
        for (int i = 0; i < steps; i++) put(from + i * 0.25f, degree(home, lowDegree + i), 0.22f, T_TUNE, 0.55f, 0f);
    }

    private void claps(float from, int n, float every) {
        for (int i = 0; i < n; i++) put(from + i * every, CLAP, 0.1f, 0, 1f, 0f);
    }

    private void begin(int what) {
        events = eNext = 0;
        momentLen = 0;
        int h = home, t = degree(h, 7);
        switch (what) {
            case FACEOFF:
                for (int k = 0; k < 2; k++) {
                    put(k * 4f, h - 24, 0.4f, T_PEDAL, 0.8f, 0f);
                    put(k * 4f + 1f, h - 24, 0.4f, T_PEDAL, 0.8f, 0f);
                    claps(k * 4f + 2f, 1, 1f);
                }
                run(7f, 7, 5);
                chord(8.25f, 1.2f, 0.45f, degree(h, 11), degree(h, 9), t, h - 12);
                spinTo = 6.5f;
                break;
            case CHARGE:
                run(0f, 7, 8);
                chord(2f, 1.5f, 0.45f, degree(h, 14), degree(h, 11), degree(h, 9), degree(h, 7), h - 12);
                spinTo = 6.5f;
                break;
            case HERS:
                for (int k = 0; k < 3; k++) put(k * 0.5f, degree(h, 11), 0.35f, T_TUNE, 0.6f, 0f);
                chord(1.5f, 2.5f, 0.5f, degree(h, 14), degree(h, 11), degree(h, 9), t, h - 24);
                claps(2f, 4, 1f);
                put(1.6f, CHEER, 3f, 0, 0.8f, 0f);
                spinTo = 6.5f;
                break;
            case HIS:
                put(0f, degree(h, 9), 1f, T_TUNE, 0.45f, 0f);
                put(1f, degree(h, 9) - 1, 2f, T_TUNE, 0.45f, -1.5f);
                put(1f, h - 13, 2f, T_PEDAL, 0.4f, -1f);
                spinTo = 0.8f;
                break;
            case WON:
                run(0f, 7, 8);
                // the fourth's chord, the fifth's, home
                chord(2f, 1f, 0.45f, degree(h, 10), degree(h, 8), degree(h, 5), degree(h, -11));
                chord(3f, 1f, 0.45f, degree(h, 11), degree(h, 8), degree(h, 6), degree(h, -10));
                chord(4f, 3f, 0.5f, degree(h, 14), degree(h, 11), degree(h, 9), t, h - 24);
                claps(4.5f, 8, 1f);
                put(4f, CHEER, 5f, 0, 1f, 0f);
                spinTo = 6.5f;
                break;
            case LOST:
                for (int k = 0; k < 4; k++)
                    put(k, degree(h, 11) - k, k == 3 ? 2.5f : 0.95f, T_TUNE, 0.45f, k == 3 ? -2f : 0f);
                put(3f, h - 25, 2.5f, T_PEDAL, 0.4f, -1f);
                spinTo = 0.8f;
                break;
            default:
                return;
        }
        // the waltz put by: what is held let go, and after the moment a beat's rest
        for (int i = 0; i < KEYS; i++) kOn[i] = false;
        moment = 0;
        rest = Integer.MAX_VALUE;
    }

    /** One sample of the organ. */
    float next() {
        int a = asked;
        if (a != NONE) {
            asked = NONE;
            begin(a);
        }
        if (moment >= 0) {
            while (eNext < events && eAt[eNext] <= moment) {
                int n = eNote[eNext];
                if (n == CLAP) clap();
                else if (n == CHEER) {
                    cheerTo = eLoud[eNext];
                    cheerOff = moment + eLen[eNext];
                } else key(n, eLen[eNext], eTable[eNext], eLoud[eNext], eBend[eNext]);
                eNext++;
            }
            if (moment >= cheerOff) cheerTo = 0f;
            if (++moment > momentLen) {
                moment = -1;
                cheerTo = 0f;
                // a bar's rest, then the waltz from a bar's start
                rest = BEAT * 3 - BEAT / 4;
                spinTo = 0.8f;
                // back in at a bar's start
                eighth = -1;
                inEighth = 0;
            }
        } else if (rest > 0) {
            rest--;
        }
        if (eighth < 0 || ++inEighth >= BEAT / 2) {
            inEighth = 0;
            onEighth();
        }
        // the speaker: coming up to its speed (quicker up than down), its sway on the pitch and the loudness
        spin += (spinTo - spin) * (spinTo > spin ? 0.00012f : 0.00004f);
        spinPh += spin / RATE;
        if (spinPh > 1f) spinPh -= 1f;
        float sway = (float) Math.sin(TWO_PI * spinPh);
        float pitch = 1f + 0.0025f * sway, loud = 0.85f + 0.15f * sway;
        float out = 0f;
        for (int i = 0; i < KEYS; i++) {
            if (kOn[i]) {
                if (--kLeft[i] <= 0) kOn[i] = false;
                kEnv[i] += (1f - kEnv[i]) * 0.02f;
            } else {
                if (kEnv[i] < 1e-4f) continue;
                kEnv[i] *= 0.9985f;
            }
            kAge[i]++;
            if (kBend[i] != 1f && kOn[i]) kStep[i] *= kBend[i];
            kPh[i] += kStep[i] * pitch;
            if (kPh[i] >= TABLE) kPh[i] -= TABLE;
            int j = (int) kPh[i];
            float f = kPh[i] - j, t[] = TABLES[kTable[i]];
            out += (t[j] + (t[j + 1] - t[j]) * f) * kEnv[i] * kLoud[i];
        }
        out *= loud;
        // the key's click: a breath of noise, its lows taken off
        if (click > 1e-3f) {
            float n = noise();
            clickLow += (n - clickLow) * 0.4f;
            out += (n - clickLow) * click * 0.25f;
            click *= 0.995f;
        }
        out += claps() + cheer();
        // the hall: four echoes fed back, softened, through a smear
        float wet = 0f;
        for (int c = 0; c < 4; c++) {
            float[] line = comb[c];
            float y = line[combAt[c]];
            combLow[c] += (y - combLow[c]) * 0.55f;
            line[combAt[c]] = out + combLow[c] * 0.78f;
            if (++combAt[c] >= line.length) combAt[c] = 0;
            wet += y;
        }
        wet *= 0.25f;
        float p = pass[passAt];
        float o = -0.5f * wet + p;
        pass[passAt] = wet + 0.5f * p;
        if (++passAt >= pass.length) passAt = 0;
        return out * 0.8f + o * 0.35f;
    }

    // ---- the stands ----

    private int cheerOff;

    /** The stands clap once: many hands, each a little apart. */
    private void clap() {
        for (int i = 0, put = 0; i < clapAge.length && put < 10; i++)
            if (clapIn[i] <= 0 && clapAge[i] > 0.05f) {
                clapIn[i] = 1 + (int) ((rnd.nextFloat() * rnd.nextFloat()) * 0.045f * RATE);
                clapAge[i] = 0f;
                put++;
            }
    }

    private float claps() {
        float s = 0f;
        for (int i = 0; i < clapAge.length; i++) {
            if (clapIn[i] > 0) {
                if (--clapIn[i] == 0) clapAge[i] = 1e-6f;
                continue;
            }
            if (clapAge[i] <= 0f || clapAge[i] > 0.05f) continue;
            clapAge[i] += 1f / RATE;
            s += noise() * (float) Math.exp(-clapAge[i] / 0.009f);
        }
        if (s == 0f) return 0f;
        // a hand's crack: a band round a thousand and some
        float g = 2f * (float) Math.sin(Math.PI * 1300f / RATE);
        float hi = s - clapBand[0] - clapBand[1] / 1.4f;
        clapBand[1] += g * hi;
        clapBand[0] += g * clapBand[1];
        return clapBand[1] * 0.35f;
    }

    /** The stands cheering: a roar of voices, swelling up and dying away. */
    private float cheer() {
        cheer += (cheerTo - cheer) * (cheerTo > cheer ? 0.0003f : 0.00008f);
        if (cheer < 1e-4f) return 0f;
        float n = noise();
        cheerLow += (n - cheerLow) * 0.25f;
        cheerLow2 += (cheerLow - cheerLow2) * 0.08f;
        cheerPh += 1f / RATE;
        // the voices' vowel, wavering
        float waver = 0.8f + 0.2f * (float) Math.sin(cheerPh * 5.3f) * (float) Math.sin(cheerPh * 1.7f + 1f);
        return (cheerLow - cheerLow2) * cheer * waver * 0.55f;
    }
}
