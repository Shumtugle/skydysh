package com.shumtugle.skydysh;

import java.util.Random;

/**
 * The town heard: beds of sound made as they play, under the game's own sounds. The world says
 * every moment how much of each there is where she is (see World.listen); each bed eases to it.
 *
 *  - the sea: a low roar always, and the waves: one swells, breaks bright and washes up the sand
 *    hissing; rougher, they come quicker and harder;
 *  - the traffic: a low rumble and the hiss of tyres, as many and as fast as the cars about;
 *  - a fountain: splashing water, drops plinking now and then;
 *  - birds: little phrases of chirps and whistles here and there; gulls over the sea;
 *  - cicadas in the heat, crickets at night;
 *  - music: a busker's guitar, or an electric piano out of a bar's door, playing what the seed
 *    bank writes, piece after piece;
 *  - the café's lounge on the market square (see Lounge), played as it goes;
 *  - the terrace café's own song west of home (a lounge keeping to it, see Lounge);
 *  - the wind, high up;
 *  - and over it all, not of the town but of the game, the beat (see Groove), when the world
 *    wants it: never through the walls, never under a puzzle; at night at the wheel or in the
 *    air, the neon instead (see Neon); on a chase and at the mine, metal (see Iron); about the port, funk-rock (see
 *    Swagger); by day at the wheel, cop-show synth-pop (see Cruise); on the night drive test, its
 *    own night ride (see Ride); on the rink's ice, a rave (see Rave), and the hall's organ over it
 *    now and then, answering the game (see Organ); the rave stands back while the organ plays.
 *
 * Indoors it is all heard muffled, through the walls. Plain Java: the phone streams it with the
 * mixer, the desktop stand writes it to a file.
 */
final class Ambience {
    static final int SEA = 0, ROUGH = 1, TRAFFIC = 2, FOUNTAIN = 3, BIRDS = 4, GULLS = 5, CICADAS = 6,
            CRICKETS = 7, MUSIC = 8, MUSIC_KIND = 9, WIND = 10, MUFFLE = 11, MASTER = 12, GROOVE = 13, DRIVE = 14,
            LOUNGE = 15, NEON = 16, IRON = 17, SWAGGER = 18, CRUISE = 19, RIDE = 20, ENGINE = 21, REVS = 22, ORGAN = 23, CUE = 24, RAVE = 25, TERRACE = 26, COUNT = 27;
    /** CUE: the rink's moments, counted, and the last one (see Organ): so many times eight, and it. */
    static float cue(int count, int what) {
        return (count % 100000) * 8 + what;
    }
    /** The music: a busker's guitar, or an electric piano. */
    static final int GUITAR = 0, PIANO = 1;

    private static final float RATE = Synth.RATE;
    /** How long a bed takes to come to what it is told, seconds: slow, so one comes and another goes, never cut. */
    private static final float EASE = 2.5f;

    private final float[] want = new float[COUNT], now = new float[COUNT];
    private final Random rnd = new Random(0xA4B1E7L);
    private int seed = 0x2545F491;

    /** The town's sounds, its music written from the seed bank (as its file's bytes; null, no music). */
    static Ambience of(byte[] seeds) {
        Composer c = null;
        if (seeds != null)
            try {
                c = new Composer(Seeds.read(new java.io.ByteArrayInputStream(seeds)), new Random(0x57EE7L));
            } catch (java.io.IOException e) {
                c = null;
            }
        return new Ambience(c);
    }

    private final Groove groove = new Groove(System.nanoTime());
    private final Cruise cruise = new Cruise(System.nanoTime() ^ 0x27D4EB2F165667C5L);
    private final Swagger swagger = new Swagger(System.nanoTime() ^ 0x165667B19E3779F9L);
    private final Iron iron = new Iron(System.nanoTime() ^ 0xC2B2AE3D27D4EB4FL);
    private final Neon neon = new Neon(System.nanoTime() ^ 0x9E3779B97F4A7C15L);
    private final Lounge lounge = new Lounge(System.nanoTime() ^ 0x5DEECE66DL);
    private final Lounge terrace = new Lounge(System.nanoTime() ^ 0x2127599BF4325C37L, true);
    private final Ride ride = new Ride(System.nanoTime() ^ 0x94D049BB133111EBL);
    private final Organ organ = new Organ(System.nanoTime() ^ 0xD6E8FEB86659FD93L);
    private float cueWas = -1f, duck = 1f;
    private final Rave rave = new Rave(System.nanoTime() ^ 0x8CB92BA72F3D8DD7L);

    Ambience(Composer composer) {
        this.composer = composer;
        want[MASTER] = now[MASTER] = 1f;
    }

    /** How much of each bed there is to be, as World.listen says (COUNT floats). */
    synchronized void set(float[] levels) {
        System.arraycopy(levels, 0, want, 0, COUNT);
    }

    private float noise() {
        seed ^= seed << 13;
        seed ^= seed >>> 17;
        seed ^= seed << 5;
        return seed * (1f / 2147483648f);
    }

    /** One sample of the whole town, as heard now. */
    float next() {
        float k = 1f / (EASE * RATE);
        for (int i = 0; i < COUNT; i++) now[i] += (want[i] - now[i]) * k;
        // a new moment of the rink's: the organ answers it (the first heard is only noted)
        float c = want[CUE];
        if (c != cueWas) {
            if (cueWas >= 0f) organ.ask(Math.round(c) % 8);
            cueWas = c;
        }
        float s = 0f;
        // each bed brought to its own loudness at full: the sea and the traffic the floor of it all,
        // the birds and the music over them, the insects thin
        if (now[SEA] > 0.002f) s += sea() * now[SEA] * 0.43f;
        if (now[TRAFFIC] > 0.002f) s += traffic() * now[TRAFFIC] * 0.28f;
        if (now[FOUNTAIN] > 0.002f) s += fountain() * now[FOUNTAIN] * 0.14f;
        if (now[BIRDS] > 0.002f || now[GULLS] > 0.002f) s += birds();
        if (now[CICADAS] > 0.002f) s += cicadas() * now[CICADAS] * 0.05f;
        if (now[CRICKETS] > 0.002f) s += crickets() * now[CRICKETS];
        if (now[MUSIC] > 0.002f && composer != null) s += music() * now[MUSIC] * (now[MUSIC_KIND] < 0.5f ? 1.7f : 0.75f);
        if (now[LOUNGE] > 0.002f) s += lounge.next() * now[LOUNGE] * 0.55f;
        if (now[TERRACE] > 0.002f) s += terrace.next() * now[TERRACE] * 0.55f;
        if (now[WIND] > 0.002f) s += wind() * now[WIND] * 0.3f;
        // through the walls: the highs gone, the rest low
        float m = now[MUFFLE];
        muffled += (s - muffled) * 0.06f;
        s = s * (1f - m) + muffled * m * 0.35f;
        // the beat, over it all: it goes on only while it is heard
        if (now[GROOVE] > 0.002f) {
            groove.drive = now[DRIVE];
            s += groove.next() * now[GROOVE] * 0.22f;
        }
        if (now[NEON] > 0.002f) s += neon.next() * now[NEON] * 0.24f;
        if (now[IRON] > 0.002f) s += iron.next() * now[IRON] * 0.22f;
        if (now[SWAGGER] > 0.002f) s += swagger.next() * now[SWAGGER] * 0.24f;
        if (now[CRUISE] > 0.002f) s += cruise.next() * now[CRUISE] * 0.24f;
        if (now[RIDE] > 0.002f) s += ride.next() * now[RIDE] * 0.26f;
        if (now[RAVE] > 0.002f) {
            duck += ((organ.busy() ? 0.4f : 1f) - duck) * 0.0004f;
            s += rave.next() * now[RAVE] * duck * 0.3f;
        }
        if (now[ORGAN] > 0.002f) {
            organ.home(rave.key() + 12);
            s += organ.next() * now[ORGAN] * 0.3f;
        }
        if (now[ENGINE] > 0.002f) s += engine() * now[ENGINE] * 0.2f;
        return s * now[MASTER] * 1.3f;
    }

    // ---- her scooter's engine: a little two-stroke, its firing a narrow pulse through the
    // exhaust's ring, a thump under it, ragged at idle; its revs as asked, quick to follow ----
    private float enPh, enRevs, enBand, enLow, enThump, enJit = 1f;

    private float engine() {
        enRevs += (want[REVS] - enRevs) * (1f / (0.12f * RATE));
        float r = Math.max(0f, Math.min(1.2f, enRevs));
        float f = (30f + 112f * r) * enJit;
        enPh += f / RATE;
        if (enPh >= 1f) {
            enPh -= 1f;
            // each firing a little off the last, more so at idle
            enJit = 1f + (noise() * 0.5f) * (0.09f - 0.06f * Math.min(1f, r));
        }
        float pulse = enPh < 0.16f ? 1f - enPh / 0.16f : 0f;
        float x = pulse * 2f - 0.3f + noise() * 0.05f;
        // the exhaust's ring: a band round so high, the higher the faster
        float c = 380f + 820f * r, q = 0.32f;
        float fc = Math.min(0.9f, 2f * (float) Math.sin(Math.PI * c / RATE));
        enLow += fc * enBand;
        enBand += fc * (x - enLow - q * enBand);
        enThump += (pulse - enThump) * 0.02f;
        return enBand * 0.55f + enThump * 0.9f;
    }

    // ---- the sea ----

    private float seaLow, seaLow2, seaHi, seaHi2, seaSoft, waveT = 3f, waveLen = 8f, waveBig = 1f;

    private float sea() {
        float rough = now[ROUGH];
        float n = noise();
        seaLow += (n - seaLow) * 0.012f;
        seaLow2 += (seaLow - seaLow2) * 0.03f;
        seaHi += (n - seaHi) * (0.25f + 0.2f * rough);
        seaHi2 += (seaHi - seaHi2) * 0.08f;
        // the hiss of the broken water, its sharpest edge taken off
        seaSoft += ((seaHi - seaHi2) - seaSoft) * 0.45f;
        float bright = seaSoft;
        waveT += 1f / RATE;
        if (waveT > waveLen) {
            waveT = 0f;
            waveLen = (9f - 4f * rough) + rnd.nextFloat() * 3.5f;
            waveBig = 0.55f + rnd.nextFloat() * 0.6f + rough * 0.5f;
        }
        // the swell, then the break at 2.4 s, then the wash dying away
        float t = waveT, br = 2.4f;
        float swell = t < br ? t / br : (float) Math.exp(-(t - br) * 0.9f);
        float into = t - br, rise = Math.min(1f, into / 0.35f);
        float crash = t < br ? 0f : (float) Math.exp(-into * 1.8f) * rise * rise;
        float wash = t < br + 0.3f ? 0f : (float) Math.exp(-(t - br - 0.3f) * 0.75f) * Math.min(1f, (t - br - 0.3f) * 3f);
        float fizz = 0.6f + 0.4f * noise();
        float roar = seaLow2 * (5f + 3f * rough) * (0.55f + 0.45f * swell);
        return roar + bright * waveBig * (crash * 1.5f + wash * 0.55f * fizz) * (0.8f + rough);
    }

    // ---- the traffic ----

    private float trLow, trLow2, trHi, trHi2, trWob;

    private float traffic() {
        float n = noise();
        trLow += (n - trLow) * 0.01f;
        trLow2 += (trLow - trLow2) * 0.02f;
        trHi += (n - trHi) * 0.3f;
        trHi2 += (trHi - trHi2) * 0.05f;
        trWob += 1f / RATE;
        float swell = 0.75f + 0.25f * (float) Math.sin(trWob * 0.7f) * (float) Math.sin(trWob * 0.23f + 1f);
        return (trLow2 * 9f + (trHi - trHi2) * 0.35f) * swell;
    }

    /** A state-variable filter's coefficient for a band at f. */
    private static float coef(float f) {
        return 2f * (float) Math.sin(Math.PI * Math.min(f, RATE * 0.2f) / RATE);
    }

    /** A state-variable band-pass of coefficient g (see coef), of quality q: st keeps its two states. */
    private static float bp(float[] st, float in, float g, float q) {
        float hi = in - st[0] - st[1] / q;
        st[1] += g * hi;
        st[0] += g * st[1];
        return st[1];
    }

    // ---- a fountain ----

    private float fLp, fLp2, fMod, fDrop, fDropF, fDropT = 1f;

    private float fountain() {
        float n = noise();
        fLp += (n - fLp) * 0.55f;
        fLp2 += (fLp - fLp2) * 0.12f;
        fMod += ((0.6f + 0.4f * noise()) - fMod) * 0.0015f;
        float water = (fLp - fLp2) * (0.7f + 0.6f * fMod);
        // now and then a drop plinks
        fDropT += 1f / RATE;
        if (rnd.nextInt((int) (RATE * 0.08f)) == 0) {
            fDropT = 0f;
            fDropF = 1100f + rnd.nextFloat() * 1900f;
        }
        fDrop = fDropT < 0.06f ? (float) Math.sin(2 * Math.PI * fDropF * (1f + fDropT * 3f) * fDropT) * (float) Math.exp(-fDropT * 70f) : 0f;
        return water * 0.9f + fDrop * 0.12f;
    }

    // ---- birds and gulls ----

    private float bT = 1f, bWait = 1f, bF0, bF1, bLen, bGap, bPh, bAmp;
    private int bLeft, bKind;
    private float gT = 5f, gWait = 6f, gPh, gF;
    private int gLeft;

    private float birds() {
        float out = 0f;
        // a little bird's phrase: so many notes, each a quick sweep
        if (now[BIRDS] > 0.002f) {
            bT += 1f / RATE;
            if (bLeft == 0 && bT > bWait) {
                bKind = rnd.nextInt(3);
                bLeft = bKind == 0 ? 3 + rnd.nextInt(5) : bKind == 1 ? 2 + rnd.nextInt(2) : 1 + rnd.nextInt(3);
                bF0 = bKind == 1 ? 1500f + rnd.nextFloat() * 900f : 3000f + rnd.nextFloat() * 2500f;
                bF1 = bKind == 0 ? bF0 * 0.7f : bKind == 1 ? bF0 * (rnd.nextBoolean() ? 1.25f : 0.85f) : bF0 * 1.3f;
                bLen = bKind == 0 ? 0.05f : bKind == 1 ? 0.22f : 0.09f;
                bGap = bKind == 0 ? 0.03f : 0.12f;
                bAmp = 0.3f + rnd.nextFloat() * 0.7f;
                bT = 0f;
            }
            if (bLeft > 0) {
                float u = bT / bLen;
                if (u <= 1f) {
                    float f = bF0 + (bF1 - bF0) * u;
                    bPh += f / RATE;
                    float env = (float) Math.sin(Math.PI * u);
                    out += (float) Math.sin(2 * Math.PI * bPh) * env * env * bAmp * 0.26f * now[BIRDS];
                } else if (bT > bLen + bGap) {
                    bT = 0f;
                    bLeft--;
                    if (bLeft == 0) bWait = (0.4f + rnd.nextFloat() * 2.5f) / (0.3f + now[BIRDS]);
                }
            }
        }
        // a gull: a cry falling away, two or three times
        if (now[GULLS] > 0.002f) {
            gT += 1f / RATE;
            if (gLeft == 0 && gT > gWait) {
                gLeft = 1 + rnd.nextInt(3);
                gT = 0f;
                gF = 950f + rnd.nextFloat() * 450f;
            }
            if (gLeft > 0) {
                float len = 0.38f;
                if (gT < len) {
                    float u = gT / len, f = gF * (1.15f - 0.35f * u);
                    gPh += f / RATE;
                    float env = Math.min(1f, u * 12f) * (1f - u);
                    float v = (float) Math.sin(2 * Math.PI * gPh) + 0.45f * (float) Math.sin(4 * Math.PI * gPh) + 0.25f * (float) Math.sin(6 * Math.PI * gPh);
                    out += v * env * 0.12f * now[GULLS];
                } else if (gT > len + 0.16f) {
                    gT = 0f;
                    gLeft--;
                    if (gLeft == 0) gWait = 4f + rnd.nextFloat() * 9f;
                }
            }
        }
        return out;
    }

    // ---- cicadas, crickets ----

    private float cPh, cSwell, cSwellT = 0f, cSwellLen = 6f, cPulse, cRest;
    private final float[] cSvf = new float[2];
    private static final float CICADA_G = coef(4600f);

    /**
     * Cicadas: a buzz at one pitch (noise through a narrow band, beaten a hundred and twenty times a
     * second), in pulses of about a sixth of a second, a phrase of them swelling and dying, then a
     * rest; never a steady hiss.
     */
    private float cicadas() {
        cSwellT += 1f / RATE;
        if (cSwellT > cSwellLen) {
            cSwellT = 0f;
            cSwellLen = 3f + rnd.nextFloat() * 4f;
            cRest = 1.5f + rnd.nextFloat() * 4f;
        }
        if (cSwellT > cSwellLen - cRest) return 0f;
        float u = cSwellT / (cSwellLen - cRest);
        cSwell = (float) Math.sin(Math.PI * u);
        cPh += 120f / RATE;
        if (cPh > 1f) cPh -= 1f;
        cPulse += 6f / RATE;
        if (cPulse > 1f) cPulse -= 1f;
        float pulse = cPulse < 0.7f ? (float) Math.sin(Math.PI * cPulse / 0.7f) : 0f;
        float buzz = cPh < 0.4f ? 1f : 0.1f;
        return bp(cSvf, noise(), CICADA_G, 12f) * buzz * pulse * cSwell * 0.9f;
    }

    private static final int CRICKET_N = 3;
    private final float[] kT = new float[CRICKET_N], kF = {4300f, 4650f, 3950f}, kEvery = {0.62f, 0.71f, 0.55f}, kPh = new float[CRICKET_N];

    private float crickets() {
        float out = 0f;
        for (int i = 0; i < CRICKET_N; i++) {
            kT[i] += 1f / RATE;
            if (kT[i] > kEvery[i]) kT[i] -= kEvery[i];
            float t = kT[i];
            // three pulses to a chirp
            if (t < 0.075f) {
                float p = t % 0.025f;
                float env = p < 0.018f ? (float) Math.sin(Math.PI * p / 0.018f) : 0f;
                kPh[i] += kF[i] / RATE;
                out += (float) Math.sin(2 * Math.PI * kPh[i]) * env * (i == 0 ? 0.07f : 0.04f);
            }
        }
        return out;
    }

    // ---- music ----

    private final Composer composer;
    private Piece piece;
    private float pieceT, tickRate;
    private int noteAt;
    private static final int STRINGS = 6;
    private final float[][] string = new float[STRINGS][];
    private final int[] sPos = new int[STRINGS], sLen = new int[STRINGS];
    private final float[] sGain = new float[STRINGS], sDecay = new float[STRINGS], sLast = new float[STRINGS];
    private final float[] epPh = new float[STRINGS], epF = new float[STRINGS], epT = new float[STRINGS], epAmp = new float[STRINGS];
    private int nextString;
    private float musicLp, between;

    private float music() {
        if (piece == null || noteAt >= piece.size() && pieceT * tickRate > piece.end + Piece.TPQ * 2) {
            // a rest between pieces, then the next
            if (between > 0f) between -= 1f / RATE;
            else {
                piece = composer.compose();
                int bpm = 84 + rnd.nextInt(5) * 6;
                tickRate = bpm * Piece.TPQ / 60f;
                pieceT = 0f;
                noteAt = 0;
                between = 2.5f + rnd.nextFloat() * 3f;
            }
        }
        if (piece != null) {
            pieceT += 1f / RATE;
            float tick = pieceT * tickRate;
            while (noteAt < piece.size() && piece.at[noteAt] <= tick) {
                pluck(piece.pitch[noteAt] + (piece.low[noteAt] ? 0 : 12), piece.velocity[noteAt] / 127f * (piece.low[noteAt] ? 0.7f : 1f));
                noteAt++;
            }
        }
        boolean guitar = now[MUSIC_KIND] < 0.5f;
        float out = 0f;
        for (int i = 0; i < STRINGS; i++) {
            if (guitar) {
                float[] b = string[i];
                if (b == null || sGain[i] < 1e-4f) continue;
                // the string: its loop, averaged as it goes round, dying
                int p = sPos[i], q = (p + 1) % sLen[i];
                float v = b[p];
                b[p] = (v + b[q]) * 0.5f * sDecay[i];
                sPos[i] = q;
                out += v * sGain[i];
            } else {
                if (epAmp[i] < 1e-4f) continue;
                epT[i] += 1f / RATE;
                epPh[i] += epF[i] / RATE;
                float a = epAmp[i] * (float) Math.exp(-epT[i] * 2.2f);
                float ph = (float) (2 * Math.PI * epPh[i]);
                // a sine with a bell of the second partial at its start, a slow tremolo
                float v = (float) Math.sin(ph + 1.2f * (float) Math.exp(-epT[i] * 9f) * (float) Math.sin(2 * ph));
                out += v * a * (0.85f + 0.15f * (float) Math.sin(pieceT * 6f));
                if (a < 1e-4f) epAmp[i] = 0f;
            }
        }
        musicLp += (out - musicLp) * (guitar ? 0.5f : 0.3f);
        return musicLp * 0.35f;
    }

    private void pluck(int midi, float vel) {
        float f = 440f * (float) Math.pow(2, (midi - 69) / 12.0);
        int i = nextString;
        nextString = (nextString + 1) % STRINGS;
        if (now[MUSIC_KIND] < 0.5f) {
            int len = Math.max(8, (int) (RATE / f));
            if (string[i] == null || string[i].length < len) string[i] = new float[Math.max(len, 1024)];
            float[] b = string[i];
            float lp = 0f;
            for (int k = 0; k < len; k++) {
                lp += (noise() - lp) * 0.6f;
                b[k] = lp;
            }
            sLen[i] = len;
            sPos[i] = 0;
            sGain[i] = vel;
            sDecay[i] = 0.996f;
        } else {
            epF[i] = f;
            epT[i] = 0f;
            epPh[i] = 0f;
            epAmp[i] = vel * 0.5f;
        }
    }

    // ---- the wind ----

    private float wLp, wLp2, wGust = 0.5f, wGustTo = 0.5f;

    private float wind() {
        if (rnd.nextInt((int) RATE) == 0) wGustTo = 0.3f + rnd.nextFloat() * 0.9f;
        wGust += (wGustTo - wGust) * 0.00004f;
        float n = noise();
        wLp += (n - wLp) * (0.02f + 0.04f * wGust);
        wLp2 += (wLp - wLp2) * 0.05f;
        return (wLp - wLp2 * 0.5f) * wGust * 3f;
    }

    private float muffled;
}
