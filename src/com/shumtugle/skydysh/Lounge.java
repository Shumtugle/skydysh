package com.shumtugle.skydysh;

import java.util.Random;

/**
 * The café's music, made as it plays: a warm lounge groove, unhurried, about ninety-two beats a
 * minute, swung. An electric piano comps chords with their sevenths and ninths (no root in its
 * hands: the bass has it), moving smoothly from one to the next; an upright bass walks under it,
 * a note a beat, on to each next chord by a step; brushes stir the snare and swish on two and
 * four, a hat closes softly with them, a light tick on the off-beats. No lead over it, no deep
 * sub under it, no drops: it goes on as the talk at the tables does.
 *
 * It never goes round in rings: the chords run through one of a few lounge turns (two-five-ones,
 * a one-six-two-five, a vamp between one and four), a new turn every eight bars or so, a new key
 * now and then; the piano picks how it comps every two bars; now and then the drums thin to the
 * brushes' stir alone for a few bars, and come back.
 *
 * Played as a song (the terrace café west of home has its own, see Terrace), it keeps to one: a
 * tune of sixteen bars, A and B, in E flat, the electric piano singing it over its own chords;
 * the next sixteen bars the chords alone; then the tune again. The turns and keys are the song's.
 *
 * Every voice is a few lines of arithmetic: the piano a sine bent by another of the same pitch,
 * the bend dying quickly (a tine's bark, then the warm tone), a slow tremolo over all; the bass a
 * plucked tone of three partials, darkened; the brushes and the hat noise shaped and filtered.
 */
final class Lounge {
    private static final float RATE = Synth.RATE;
    private static final float TWO_PI = (float) (Math.PI * 2.0);

    private final Random rnd;
    private int seed = 0x6C8E9CF5;

    // the time: beats a minute, samples a beat, how late the swung off-beat falls (of a beat)
    static final float BPM = 92f, SWING = 0.63f;
    private final float perBeat = RATE * 60f / BPM;
    private long sample, barAt;
    private int bar = -1;

    // ---- the harmony: chord kinds as the piano voices them, without the root (semitones over it) ----
    private static final int MAJ = 0, MIN = 1, DOM = 2, HALF = 3;
    private static final int[][] VOICING = {{4, 7, 11, 14}, {3, 7, 10, 14}, {4, 9, 10, 14}, {3, 6, 10, 13}};
    /** What the bass walks through over each kind: its chord tones over the root. */
    private static final int[][] TONES = {{0, 4, 7, 11}, {0, 3, 7, 10}, {0, 4, 7, 10}, {0, 3, 6, 10}};
    /** The turns: eight bars each, a bar a chord, as (degree in semitones over the key, kind). */
    private static final int[][] TURNS = {
        {2, MIN, 7, DOM, 0, MAJ, 0, MAJ, 2, MIN, 7, DOM, 0, MAJ, 9, MIN},
        {0, MAJ, 9, MIN, 2, MIN, 7, DOM, 0, MAJ, 9, MIN, 2, MIN, 7, DOM},
        {0, MAJ, 5, MAJ, 4, MIN, 9, MIN, 2, MIN, 7, DOM, 0, MAJ, 0, MAJ},
        {9, MIN, 2, MIN, 7, DOM, 0, MAJ, 5, MAJ, 4, MIN, 2, MIN, 7, DOM},
        {0, MAJ, 0, MAJ, 5, MAJ, 5, MAJ, 0, MAJ, 0, MAJ, 5, MAJ, 7, DOM},
        {4, HALF, 9, DOM, 2, MIN, 7, DOM, 0, MAJ, 5, MAJ, 2, MIN, 7, DOM}};
    /** The keys it moves among (a pitch class each), all of them warm on the piano. */
    private static final int[] KEYS = {5, 10, 3, 8, 0, 7, 2};
    private int key, turn, turnBar;

    // ---- the piano's ways of comping a bar: hits as (eighth of the bar, how long in beats) ----
    private static final float[][] COMPS = {
        {0, 1.5f, 3, 0.5f, 5, 1f},
        {0, 2.5f, 6, 1f},
        {2, 1f, 5, 0.5f, 7, 0.5f},
        {0, 3.5f},
        {3, 0.5f, 4, 1f, 7, 0.5f},
        {1, 1f, 4, 1.5f}};
    private int comp;
    /** The piano's last chord, as its notes: the next one is put nearest it. */
    private final int[] lastVoice = {57, 60, 64, 67};

    // ---- what the bar holds, worked out when it begins: its events in time order ----
    private static final int EV_PIANO = 0, EV_BASS = 1, EV_BRUSH = 2, EV_HAT = 3, EV_TICK = 4;
    private final long[] evAt = new long[64];
    private final int[] evKind = new int[64], evNote = new int[64];
    private final float[] evVel = new float[64], evLen = new float[64];
    private int evN, evNext;
    /** How many bars more the drums rest (the brushes only stir). */
    private int thinBars;
    private int nextRoot = -1;

    // ---- the song: sixteen bars, a chord a bar, as (degree, kind); its tune, per bar, as
    // (eighth it starts on, eighths it lasts, note), in E flat ----
    private final boolean song;
    private static final int SONG_KEY = 3;
    private static final int[][] SONG = {{0, MAJ}, {5, MAJ}, {4, MIN}, {9, DOM}, {2, MIN}, {7, DOM}, {0, MAJ}, {7, DOM},
            {5, MAJ}, {7, DOM}, {4, MIN}, {9, MIN}, {2, MIN}, {7, DOM}, {0, MAJ}, {0, MAJ}};
    private static final int[][] TUNE = {
        {0, 3, 67, 3, 1, 70, 4, 4, 74}, {0, 2, 72, 2, 2, 75, 4, 4, 67}, {0, 3, 70, 3, 1, 65, 4, 2, 74, 6, 2, 70},
        {0, 4, 64, 4, 2, 67, 6, 2, 70}, {0, 3, 68, 3, 1, 72, 4, 4, 75}, {0, 2, 74, 2, 1, 72, 3, 1, 70, 4, 4, 68},
        {0, 8, 67}, {4, 2, 65, 6, 2, 68},
        {0, 2, 72, 2, 2, 75, 4, 2, 79, 6, 2, 75}, {0, 4, 74, 4, 4, 77}, {0, 3, 74, 3, 1, 70, 4, 4, 67},
        {0, 2, 75, 2, 2, 74, 4, 4, 72}, {0, 2, 68, 2, 2, 72, 4, 2, 75, 6, 2, 74}, {0, 3, 74, 3, 1, 72, 4, 2, 70, 6, 2, 68},
        {0, 8, 67}, {6, 2, 70}};

    Lounge(long s) {
        this(s, false);
    }

    /** The lounge as it goes, or (song) keeping to its song. */
    Lounge(long s, boolean song) {
        this.song = song;
        rnd = new Random(s);
        if (song) turnBar = -1;
        key = KEYS[rnd.nextInt(KEYS.length)];
        turn = rnd.nextInt(TURNS.length);
        comp = rnd.nextInt(COMPS.length);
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

    /** The chord of bar b of the turn: its root (a pitch class) and kind. */
    private int rootOf(int b) {
        if (song) return (SONG_KEY + SONG[b % 16][0]) % 12;
        return (key + TURNS[turn][(b % 8) * 2]) % 12;
    }

    private int kindOf(int b) {
        if (song) return SONG[b % 16][1];
        return TURNS[turn][(b % 8) * 2 + 1];
    }

    /** When eighth e of the bar falls (swung), in samples from the bar's start, a little loose. */
    private long at(float e) {
        int whole = (int) Math.floor(e);
        float beat = whole / 2, off = (whole % 2 == 1 ? SWING : 0f) + (e - whole) * 0.5f;
        float loose = (rnd.nextFloat() - 0.5f) * 0.012f * RATE;
        return barAt + (long) Math.max(0f, (beat + off) * perBeat + loose);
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

    /** A new bar: its chord, the piano's hits, the bass's walk, the drums. */
    private void newBar() {
        bar++;
        barAt = sample;
        turnBar++;
        if (!song && turnBar % 8 == 0 && turnBar > 0) {
            // a new turn now and then, a new key more seldom
            if (rnd.nextInt(3) > 0) turn = rnd.nextInt(TURNS.length);
            if (rnd.nextInt(5) == 0) key = KEYS[rnd.nextInt(KEYS.length)];
        }
        if (bar % 2 == 0 && rnd.nextInt(3) > 0) comp = rnd.nextInt(COMPS.length);
        if (thinBars > 0) thinBars--;
        else if (bar % 16 == 12 && rnd.nextInt(3) == 0) thinBars = 2 + rnd.nextInt(3);
        evN = 0;
        evNext = 0;
        int root = rootOf(turnBar), kind = kindOf(turnBar), next = rootOf(turnBar + 1);
        // the piano: the voicing put nearest the last chord, each hit a little softer or harder
        int[] v = VOICING[kind];
        int lastMid = (lastVoice[0] + lastVoice[3]) / 2, best = 0, bestD = 999;
        for (int base = 48; base <= 62; base++) {
            if ((base - root + 120) % 12 != 0) continue;
            int mid = base + (v[0] + v[3]) / 2, d = Math.abs(mid - lastMid);
            if (base + v[0] < 51 || base + v[3] > 76) continue;
            if (d < bestD) {
                bestD = d;
                best = base;
            }
        }
        for (int k = 0; k < 4; k++) lastVoice[k] = best + v[k];
        float[] hits = COMPS[comp];
        for (int h = 0; h + 1 < hits.length; h += 2) {
            long t = at(hits[h]);
            float vel = 0.5f + rnd.nextFloat() * 0.3f;
            for (int k = 0; k < 4; k++) {
                // now and then the top note left out, the chord lighter
                if (k == 3 && rnd.nextInt(4) == 0) continue;
                event(t + k * (long) (0.004f * RATE), EV_PIANO, lastVoice[k], vel * (k == 3 ? 1.05f : 0.92f), hits[h + 1]);
            }
        }
        // the song's tune, every other time round, sung by the piano over its chords
        if (song && (turnBar / 16) % 2 == 0) {
            int[] line = TUNE[turnBar % 16];
            for (int k = 0; k + 2 < line.length; k += 3)
                event(at(line[k]), EV_PIANO, line[k + 2], 0.82f + rnd.nextFloat() * 0.08f, line[k + 1] * 0.5f);
        }
        // the bass: walking, a note a beat; or, at the turn's start, two to the bar
        int r = 36 + (root + 12 - 0) % 12;
        if (r > 45) r -= 12;
        int[] tones = TONES[kind];
        boolean two = turnBar % 8 < 2 && rnd.nextInt(2) == 0;
        int target = 36 + next % 12;
        if (target > 45) target -= 12;
        int[] walk = new int[4];
        walk[0] = r;
        walk[1] = r + tones[1 + rnd.nextInt(2)];
        walk[2] = r + tones[rnd.nextInt(2) == 0 ? 2 : 3];
        if (walk[2] > 52) walk[2] -= 12;
        // the last beat leads into the next root by a half step, from above or below
        walk[3] = target + (rnd.nextBoolean() ? 1 : -1);
        if (walk[3] < 33) walk[3] += 12;
        for (int b = 0; b < 4; b++) {
            if (two && (b == 1 || b == 3)) continue;
            int note = two && b == 2 ? r + 7 : walk[b];
            event(at(b * 2f), EV_BASS, note, (b == 0 ? 0.95f : 0.78f) + rnd.nextFloat() * 0.1f, two ? 1.9f : 0.92f);
        }
        nextRoot = target;
        // the drums: the brushes swish on two and four (stirring always), the hat closing with them,
        // a light tick on the off-beats; resting a few bars now and then, the stir alone
        if (thinBars == 0) {
            for (int b = 1; b < 4; b += 2) {
                event(at(b * 2f), EV_BRUSH, 0, 0.75f + rnd.nextFloat() * 0.2f, 0f);
                event(at(b * 2f), EV_HAT, 0, 0.55f, 0f);
            }
            for (int e = 1; e < 8; e += 2)
                if (rnd.nextInt(4) > 0) event(at(e), EV_TICK, 0, 0.3f + rnd.nextFloat() * 0.25f, 0f);
        }
        // in time order (they were put in by part)
        for (int a = 1; a < evN; a++)
            for (int b = a; b > 0 && evAt[b] < evAt[b - 1]; b--) swap(b, b - 1);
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

    // ---- the voices ----
    private static final int PIANO_VOICES = 12;
    private final float[] pPhase = new float[PIANO_VOICES], pFreq = new float[PIANO_VOICES], pAge = new float[PIANO_VOICES],
            pHold = new float[PIANO_VOICES], pVel = new float[PIANO_VOICES], pGone = new float[PIANO_VOICES];
    private final boolean[] pOn = new boolean[PIANO_VOICES];
    private float trem;

    private void piano(int note, float vel, float lenBeats) {
        int v = 0;
        float oldest = -1f;
        for (int k = 0; k < PIANO_VOICES; k++) {
            if (!pOn[k]) {
                v = k;
                oldest = 1e9f;
                break;
            }
            if (pAge[k] > oldest) {
                oldest = pAge[k];
                v = k;
            }
        }
        pOn[v] = true;
        pPhase[v] = 0f;
        pFreq[v] = hz(note);
        pAge[v] = 0f;
        pHold[v] = lenBeats * 60f / BPM;
        pVel[v] = vel;
        pGone[v] = 0f;
    }

    private float bPhase, bFreq, bAge = 9f, bHold, bVel, bLow;

    private void bass(int note, float vel, float lenBeats) {
        bFreq = hz(note);
        bAge = 0f;
        bHold = lenBeats * 60f / BPM;
        bVel = vel;
    }

    private float brushAge = 9f, brushVel, hatAge = 9f, hatVel, tickAge = 9f, tickVel;
    private float nLow, nLow2, nHi, stir;

    /** One sample of the café's music. */
    float next() {
        if (bar < 0 || sample - barAt >= (long) (perBeat * 4f)) newBar();
        while (evNext < evN && evAt[evNext] <= sample) {
            int k = evNext++;
            switch (evKind[k]) {
                case EV_PIANO: piano(evNote[k], evVel[k], evLen[k]); break;
                case EV_BASS: bass(evNote[k], evVel[k], evLen[k]); break;
                case EV_BRUSH: brushAge = 0f; brushVel = evVel[k]; break;
                case EV_HAT: hatAge = 0f; hatVel = evVel[k]; break;
                default: tickAge = 0f; tickVel = evVel[k]; break;
            }
        }
        sample++;
        float dt = 1f / RATE, out = 0f;
        // the piano: a sine bent by its twin, the bend dying fast; a slow tremolo over all
        trem += dt * 4.6f * TWO_PI;
        if (trem > TWO_PI) trem -= TWO_PI;
        float tremolo = 1f + 0.1f * (float) Math.sin(trem);
        float piano = 0f;
        for (int k = 0; k < PIANO_VOICES; k++) {
            if (!pOn[k]) continue;
            pAge[k] += dt;
            pPhase[k] += pFreq[k] * dt;
            if (pPhase[k] > 1f) pPhase[k] -= 1f;
            float a = pAge[k], env = Math.min(1f, a / 0.003f) * (float) Math.exp(-a / 1.6f);
            if (a > pHold[k]) {
                pGone[k] += dt;
                env *= (float) Math.exp(-pGone[k] / 0.07f);
                if (pGone[k] > 0.5f) pOn[k] = false;
            }
            float index = (1.6f * pVel[k]) * (float) Math.exp(-a / 0.22f) + 0.35f;
            float ph = pPhase[k] * TWO_PI;
            piano += (float) Math.sin(ph + index * (float) Math.sin(ph)) * env * pVel[k];
        }
        out += piano * tremolo * 0.16f;
        // the bass: three partials, plucked, darkened
        if (bAge < 4f) {
            bAge += dt;
            bPhase += bFreq * dt;
            if (bPhase > 1f) bPhase -= 1f;
            float ph = bPhase * TWO_PI;
            float tone = (float) Math.sin(ph) + 0.4f * (float) Math.sin(2f * ph) + 0.12f * (float) Math.sin(3f * ph);
            float env = Math.min(1f, bAge / 0.005f) * (float) Math.exp(-bAge / 0.45f);
            if (bAge > bHold) env *= (float) Math.exp(-(bAge - bHold) / 0.03f);
            bLow += (tone * env * bVel - bLow) * 0.35f;
            out += bLow * 0.22f;
        }
        // the drums' noise: lows and highs of one stream
        float n = noise();
        nLow += (n - nLow) * 0.35f;
        nLow2 += (nLow - nLow2) * 0.2f;
        nHi = n - nLow;
        float band = nLow - nLow2;
        // the brushes' stir: a soft circling hiss, swelling and falling with each beat
        float beatPos = ((sample - barAt) % (long) perBeat) / perBeat;
        stir += ((0.25f + 0.2f * (float) Math.sin(beatPos * TWO_PI)) - stir) * 0.001f;
        out += band * stir * 0.05f;
        if (brushAge < 0.5f) {
            brushAge += dt;
            float env = Math.min(1f, brushAge / 0.018f) * (float) Math.exp(-brushAge / 0.11f);
            out += band * env * brushVel * 0.3f;
        }
        if (hatAge < 0.2f) {
            hatAge += dt;
            out += nHi * (float) Math.exp(-hatAge / 0.025f) * hatVel * 0.08f;
        }
        if (tickAge < 0.2f) {
            tickAge += dt;
            out += nHi * (float) Math.exp(-tickAge / 0.012f) * tickVel * 0.045f;
        }
        return out;
    }
}
