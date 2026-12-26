package com.shumtugle.skydysh;

/**
 * The game, apart from the phone: what is where, what moves, what the frame should hold.
 * It never draws: each frame it fills a DrawList, and a renderer draws that. The shell
 * calls, always from one thread: touch() for each queued touch, update(dt), then draw().
 * Coordinates of touches are frame pixels, W across.
 *
 * A southern town by the sea on a summer evening, its streets grown without end as they are
 * come to (see City), its cars going about it (see Cars) and its people out for the evening
 * (see Walkers), and Freedie running through it (see Runner), after her double on fire (see
 * Chase).
 */
final class World {
    static final int W = 274;                // frame units across; the height follows the screen
    static final String VERSION = "1.6.57";    // shown on screen; keep in step with versionName
    static final int DOWN = 0, MOVE = 1, UP = 2, BACK = 3, LEFT = 4;

    /** What the world may ask of the phone. */
    interface Host {
        /** Plays one of the synthesizer's sounds, so loud, at this share of its own pitch. */
        void sound(int id, float gain, float rate);
        /** A short buzz of the phone, so many milliseconds. */
        void buzz(int ms);
        /** A small number kept between games, by name; 0 when never kept. */
        void saveInt(String key, int value);
        int loadInt(String key);
        /** A file shipped with the game, or null. */
        byte[] asset(String name);
        /** The language the game is to speak, by its two-letter code. */
        String language();
        /** A note written down: kept as a plain text by this name, in a folder of its own. */
        void journal(String name, String text);
        /** A piece of music to play now, as a standard MIDI file, through the phone's own synthesizer; null stops it. */
        void music(byte[] midi);
        /** How much of each of the town's sounds there is where she is now (see Ambience). */
        void ambience(float[] levels);
    }

    private final Host host;
    /** The switch on the game's sound (under the pause). */
    private final Hush hush;
    /**
     * The hour the town is lit for, as Daylight counts it: past the sunset, the sky gone violet
     * over a last glow of pink, the first stars out, the lamps, the windows and the neon lit.
     */
    static final float DUSK = 80f;
    /** The morning: the sun up in the east, a fresh blue sky, the lamps out. */
    static final float MORNING = 128f;
    /** The morning on: the sun higher, the shadows shorter (the rink's). */
    static final float LATE_MORNING = 134f;
    /** The night: the moon up, the stars, the town lit. */
    static final float NIGHT = 92f;
    /** The hour the street is lit for now (the desktop stand may set another, and hold it). */
    float hour = DUSK;
    boolean hourHeld;

    /**
     * The hour of the story as far as it has gone: the first day's jobs at dusk, up to the
     * concert; the next day's from the morning after it, up to the chassis; then the night.
     */
    float storyHour() {
        if (museum != null || nextKind() == Smoulder.KIND) return MUSEUM_HOUR;
        int e = storyEpisode();
        return e < EPISODES.length ? EPISODE_HOUR[e] : DUSK;
    }

    /** The story being played: the first with a job not yet won or passed by (all done: past the last). */
    int storyEpisode() {
        for (int e = 0; e < EPISODES.length; e++)
            for (int k : EPISODES[e])
                if (!passed(k)) return e;
        return EPISODES.length;
    }

    /**
     * Where each story's time begins on the town's clocks, minutes of the day, as fits its light;
     * the last, for the town once all are done. From there the clocks run on as it is played.
     */
    static final int[] EPISODE_CLOCK = {20 * 60 + 50, 8 * 60 + 10, 10 * 60 + 40, 12 * 60 + 20, 15 * 60 + 30, 17 * 60 + 40, 23 * 60 + 40,
            2 * 60 + 10, 6 * 60 + 20, 19 * 60 + 25, 20 * 60 + 50};
    /** The story the town's clocks were last set for (-1: not yet). */
    private int clockEpisode = -1;

    /** The town's clocks set to the story's beginning, if the story is another than they were set for. */
    private void setClocks() {
        int e = storyEpisode();
        if (e == clockEpisode) return;
        clockEpisode = e;
        Clocks.town = EPISODE_CLOCK[e];
    }

    /** The town's clocks run on with the game; the real one read from the phone. */
    private void runClocks(float dt) {
        if (!paused) Clocks.town = (Clocks.town + dt / 60f) % 1440f;
        java.util.Calendar c = java.util.Calendar.getInstance();
        Clocks.real = c.get(java.util.Calendar.HOUR_OF_DAY) * 60 + c.get(java.util.Calendar.MINUTE);
        Clocks.colon = c.get(java.util.Calendar.SECOND) % 2 == 0;
    }

    // ---- the town heard: how much of each of its sounds there is where she is (see Ambience) ----

    private final float[] heard = new float[Ambience.COUNT];
    /** Since each car last went by close, seconds; how near is close, how fast it must go, how soon it may again. */
    private final float[] passedAgo = new float[Cars.MOST];
    static final float PASS_NEAR = 6.5f, PASS_SPEED = 4f, PASS_AGAIN = 3f;
    private float heardLast = -1f, stepGone;
    static final float HEAR_EVERY = 0.06f;

    /** How dark it is by the hour, 0 (day) to 1 (night). */
    static float nightness(float hour) {
        if (hour < 75f) return 0f;
        if (hour < 88f) return (hour - 75f) / 13f;
        if (hour < 104f) return 1f;
        if (hour < 118f) return 1f - (hour - 104f) / 14f;
        return 0f;
    }

    // the score: which one accent and which one voice of life are heard now, how loud each would
    // be, since when; the life's turn on or off and how long it lasts
    private int accent = -1, life = -1;
    private float accentSince, lifeSince, lifeTurn, lifeFor = 15f;
    private boolean lifeOn;
    /** How long an accent or a voice of life is kept before another may take its place, seconds. */
    static final float HOLD = 6f;
    /** How much stronger another must be to take the place. */
    static final float OVER = 1.4f;

    /**
     * Every few hundredths of a second, what is heard where she is, as a score rather than a heap:
     * a ground under everything, one accent over it, now and then one voice of life, never more.
     *
     * The ground is the sea or the traffic, whichever is nearer: the sea by how far the water's
     * edge is, rougher at night; the traffic by the cars about, how near and how fast; the other of
     * the two kept low under it. The accent is the strongest of what is in one place: the nearest
     * square's fountain, a busker's guitar at the old town's market (at night, when the café there
     * is shut; by day the café's lounge plays, and the beat gives way to it near it), a piano out of
     * the bars in the stacks, the wind high up and out of town; held a while, and given up only to one clearly
     * stronger. The voice of life comes and goes in turns, a quarter of a minute or so on, longer
     * off, and only while no music plays: gulls by the sea by day, crickets at night, cicadas in the
     * heat of the day away from the stacks, birds otherwise by day. Every change eases over seconds
     * (see Ambience). Indoors all of it through the walls; under a screen over the frame, quieter.
     * And her footsteps, as she walks or runs on the ground.
     */
    /** How dark it is when the café shuts (see nightness). */
    private static final float CAFE_NIGHT = 0.6f;
    /** How dark it is when the night's music takes the wheel from the town's beat. */
    private static final float NEON_NIGHT = 0.5f;
    /** How far past the mine's yard its metal is still heard, metres. */
    private static final float MINE_HEARD = 120f;
    /** Within so far of the port's middle its funk-rock is all there is; over so much more it fades, metres. */
    private static final float PORT_NEAR = 60f, PORT_HEARD = 80f;

    private void listen(float dt) {
        steps(dt);
        if (wall - heardLast < HEAR_EVERY) return;
        float step = heardLast < 0f ? HEAR_EVERY : wall - heardLast;
        heardLast = wall;
        float x = runner.x, z = runner.z, y = runner.y;
        float n = nightness(hour);
        java.util.Arrays.fill(heard, 0f);
        boolean town = z > City.WATERLINE - 60f && z < (City.EDGE_J + 1) * City.CELL;
        int ci = City.index(x), cj = City.index(z);
        boolean stacks = Stacks.in(ci, cj);
        // the ground: the sea or the traffic, the other under it
        float toWater = Math.max(0f, z - City.WATERLINE);
        float sea = runner.swimming() ? 1f : 0.8f / (1f + (toWater / 45f) * (toWater / 45f));
        float cars = 0f;
        for (int c = 0; c < Cars.MOST; c++) {
            if (!this.cars.live(c)) continue;
            float dx = this.cars.x[c] - x, dz = this.cars.z[c] - z;
            cars += (0.06f + Math.abs(this.cars.speed[c]) / 10f) / (1f + (dx * dx + dz * dz) / 300f);
        }
        float traffic = Math.min(0.6f, cars * 0.36f) + (town ? 0.04f : 0f);
        // a car going by close: its own rush of air and tyres
        for (int c = 0; c < Cars.MOST; c++) {
            passedAgo[c] += step;
            if (!this.cars.live(c) || passedAgo[c] < PASS_AGAIN || Math.abs(this.cars.speed[c]) < PASS_SPEED) continue;
            float dx = this.cars.x[c] - x, dz = this.cars.z[c] - z;
            if (dx * dx + dz * dz > PASS_NEAR * PASS_NEAR || indoors != null || driving != null) continue;
            passedAgo[c] = 0f;
            host.sound(Synth.WHOOSH, 0.16f + 0.012f * Math.abs(this.cars.speed[c]), 0.5f + (float) Math.random() * 0.15f);
        }
        if (sea >= traffic) traffic *= 0.3f;
        else sea *= 0.3f;
        heard[Ambience.SEA] = sea;
        heard[Ambience.ROUGH] = 0.25f + 0.4f * n;
        heard[Ambience.TRAFFIC] = traffic;
        // the accents to choose from
        float[] could = new float[Ambience.COUNT];
        float square = 1e9f;
        for (int j = cj - 1; j <= cj + 1; j++)
            for (int i = ci - 1; i <= ci + 1; i++) {
                if (!city.square(i, j)) continue;
                float dx = (i + 0.5f) * City.CELL - x, dz = (j + 0.5f) * City.CELL - z;
                square = Math.min(square, dx * dx + dz * dz);
            }
        could[Ambience.FOUNTAIN] = 0.55f / (1f + square / 81f);
        float mx = (City.MARKET_I + 0.5f) * City.CELL - x, mz = (City.MARKET_J + 0.5f) * City.CELL - z;
        // the café on the square plays by day and into the evening; at night, closed, the busker has the square
        float lz = mz + City.CAFE_DZ;
        float lounge = n < CAFE_NIGHT ? 0.8f / (1f + (mx * mx + lz * lz) / 400f) : 0f;
        if (lounge < 0.03f) lounge = 0f;
        float busker = lounge > 0f ? 0f : 0.7f / (1f + (mx * mx + mz * mz) / 196f);
        // the terrace café west of home plays its own song by day and into the evening
        float tx = (Terrace.X0 + Terrace.X1) * 0.5f - x, tz = (Terrace.Z0 + Terrace.Z1) * 0.5f - z;
        float terrace = n < CAFE_NIGHT ? 0.8f / (1f + (tx * tx + tz * tz) / 350f) : 0f;
        if (terrace < 0.03f) terrace = 0f;
        float bar = 0f;
        for (int j = cj - 1; j <= cj + 1; j++)
            for (int i = ci - 1; i <= ci + 1; i++) {
                if (!Stacks.in(i, j)) continue;
                float dx = (i + 0.5f) * City.CELL - x, dz = (j + 0.5f) * City.CELL - z;
                bar = Math.max(bar, 0.45f / (1f + (dx * dx + dz * dz) / 600f));
            }
        could[Ambience.MUSIC] = Math.max(busker, bar);
        could[Ambience.WIND] = Math.min(0.7f, Math.max(0f, (y - 18f) / 60f) + (town ? 0f : 0.15f) + (piloting() ? 0.2f : 0f));
        accentSince += step;
        int best = -1;
        for (int k : new int[]{Ambience.FOUNTAIN, Ambience.MUSIC, Ambience.WIND})
            if (could[k] > 0.08f && (best < 0 || could[k] > could[best])) best = k;
        if (accent >= 0 && could[accent] < 0.05f) accent = -1;
        if (best >= 0 && best != accent && (accent < 0 || accentSince > HOLD && could[best] > could[accent] * OVER)) {
            accent = best;
            accentSince = 0f;
        }
        if (accent >= 0) heard[accent] = could[accent];
        heard[Ambience.MUSIC_KIND] = busker >= bar ? Ambience.GUITAR : Ambience.PIANO;
        // the voice of life: which, by where and when; on and off in turns, never over music
        int voice = n > 0.6f ? Ambience.CRICKETS : sea > 0.3f ? Ambience.GULLS
                : (hour < 66f || hour > 134f) && !stacks ? Ambience.CICADAS : Ambience.BIRDS;
        lifeSince += step;
        if (voice != life && (life < 0 || lifeSince > HOLD)) {
            life = voice;
            lifeSince = 0f;
        }
        lifeTurn += step;
        if (lifeTurn > lifeFor) {
            lifeTurn = 0f;
            lifeOn = !lifeOn;
            lifeFor = lifeOn ? 12f + (float) Math.random() * 14f : 15f + (float) Math.random() * 30f;
        }
        if (lifeOn && accent != Ambience.MUSIC && !stacks && lounge < 0.2f && terrace < 0.2f) {
            float morning = hour > 112f && hour < 136f ? 1.4f : 1f;
            heard[life] = life == Ambience.CRICKETS ? 0.45f * n : life == Ambience.GULLS ? 0.8f * (1f - 0.8f * n)
                    : life == Ambience.CICADAS ? 0.25f : 0.5f * (1f - n) * morning;
        }
        // the beat (see Groove): when she is free, at the wheel, in the air or on a chase, out of
        // doors; never in a building, never under a puzzle or a screen; busier the faster she goes
        boolean chaseOn = !free && mission != null && (kindOf(mission.round) == 1 || herd != null);
        boolean beat = indoors == null && crates == null && solo == null && !craning && show == null && !paused
                && dispatch == null && story == null && book == null && opening == null
                && (free || driving != null || piloting() || aboard() || chaseOn);
        // near the café its lounge has the air, and the beat gives way to it
        heard[Ambience.LOUNGE] = lounge;
        heard[Ambience.TERRACE] = terrace;
        float beatLevel = beat ? Math.max(0f, 1f - Math.max(lounge, terrace) * 1.6f) : 0f;
        // at night, at the wheel, in the air or aboard (not on a chase), the neon has it instead
        boolean neon = n > NEON_NIGHT && !chaseOn && (driving != null || piloting() || aboard());
        // on a chase, and about the mine's yard, metal (fading out over the ground round it)
        float mdx = Math.max(0f, Math.abs(x - Mine.MX) - Mine.HX), mdz = Math.max(0f, Math.abs(z - Mine.MZ) - Mine.HZ);
        float iron = chaseOn ? 1f : Math.max(0f, 1f - (float) Math.sqrt(mdx * mdx + mdz * mdz) / MINE_HEARD);
        heard[Ambience.IRON] = beatLevel * iron;
        // about the port (not on a chase), funk-rock
        float pdx = x - Quay.CX, pdz = z - Quay.CZ;
        float port = Math.max(0f, Math.min(1f, 1f - ((float) Math.sqrt(pdx * pdx + pdz * pdz) - PORT_NEAR) / PORT_HEARD)) * (1f - iron);
        heard[Ambience.SWAGGER] = beatLevel * port;
        // by day at the wheel of the pickup (not on a chase), cop-show synth-pop
        boolean cruise = !neon && !chaseOn && driving != null;
        heard[neon ? Ambience.NEON : cruise ? Ambience.CRUISE : Ambience.GROOVE] = beatLevel * (1f - iron) * (1f - port);
        // her scooter's engine, its revs with its speed and the throttle; idling on the parachute and in the lift
        if (driving != null && driving.scooter && indoors == null) {
            float sp = Math.abs(driving.speed) / Pickup.S_TOP;
            boolean idle = glideS >= 0f || Tower.moving() && Tower.inCage(driving.x, driving.z, 0.3f);
            heard[Ambience.ENGINE] = idle ? 0.35f : 0.75f;
            heard[Ambience.REVS] = idle ? 0.05f : 0.08f + 0.85f * sp + (wheelFinger >= 0 && pullAxis() > 0.2f ? 0.12f : 0f);
            // round the loop, the ring all round it: louder, a hollow ring to it
            if (loopRound >= 0f) heard[Ambience.ENGINE] = 1f;
        }
        if (testing) {
            // before the loop only the bass and the pads; round it, all of it
            Pickup lp = driving;
            float lu = lp != null ? lp.x - Club.CX - Club.LOOP_U : 999f, lv = lp != null ? lp.z - Club.CZ - Club.LOOP_V : 999f;
            Ride.want = loopRound >= 0f ? 1f : glideS >= 0f ? 0.12f : lu > -45f && lu < 0f && Math.abs(lv) < 8f ? 0.08f : 0.5f;
            // the night drive test has its own music, and nothing else of the beat's
            heard[Ambience.NEON] = heard[Ambience.CRUISE] = heard[Ambience.GROOVE] = heard[Ambience.IRON] = heard[Ambience.SWAGGER] = 0f;
            heard[Ambience.RIDE] = indoors == null ? 0.9f : 0f;
        }
        float fast = driving != null ? Math.min(1f, Math.abs(driving.speed) / Pickup.VMAX) : piloting() || aboard() ? 0.7f : 0f;
        heard[Ambience.DRIVE] = Math.max(chaseOn ? 0.9f : 0f, fast);
        // with the beat on, no busker or bar music to clash with it
        if (beat) heard[Ambience.MUSIC] = 0f;
        // indoors: through the walls; in the hall, the music is the phone's own
        heard[Ambience.MUFFLE] = indoors != null ? 0.9f : 0f;
        // in the rink's hall: on the ice the rave, the organ over it now and then; the town shut out
        heard[Ambience.RAVE] = indoors != null && indoors.rink && rinkOn() ? 0.85f : 0f;
        heard[Ambience.ORGAN] = indoors != null && indoors.rink ? 0.9f : 0f;
        Rink played = rinkNow();
        heard[Ambience.CUE] = played != null ? Ambience.cue(played.cues, played.cue) : 0f;
        if (heard[Ambience.ORGAN] > 0f) heard[Ambience.MUFFLE] = 1f;
        // in the arcade: the neon's music in the room itself, as if from the machines
        if (indoors != null && indoors.arcade) {
            heard[Ambience.NEON] = 0.5f;
            heard[Ambience.MUFFLE] = 0.35f;
        }
        boolean over = paused || dispatch != null || story != null || book != null || opening != null;
        heard[Ambience.MASTER] = (indoors != null && indoors.concert ? 0.3f : 1f) * (over ? 0.5f : 1f);
        host.ambience(heard);
    }

    /** Her footsteps: one each stride as she walks or runs on the ground, softer in the sand. */
    private void steps(float dt) {
        boolean afoot = driving == null && !aboard() && !piloting() && !craning && !seated() && !inChair()
                && !runner.swimming() && !runner.gliding && Math.abs(runner.vy) < 0.5f && runner.speed > 0.4f;
        if (!afoot || paused || dispatch != null) {
            stepGone = 0f;
            return;
        }
        float stride = runner.speed < 4f ? 0.75f : 0.9f + runner.speed * 0.07f;
        stepGone += runner.speed * dt;
        if (stepGone < stride) return;
        stepGone -= stride;
        boolean sand = indoors == null && runner.z < 0f && runner.z > City.WATERLINE;
        // far under the town's sounds: heard only when nothing else is
        float loud = 0.02f + 0.012f * Math.min(1f, runner.speed / 8f);
        host.sound(Synth.STEP, sand ? loud * 0.7f : loud, (sand ? 0.7f : 0.92f) + (float) Math.random() * 0.16f);
    }

    /** The museum's hour: the afternoon after the hot heads' morning. */
    static final float MUSEUM_HOUR = 30f;
    /** Noon, the sun high in the south; the afternoon; the low gold before the sunset; early morning; the sunset. */
    static final float NOON = 140f, AFTERNOON = 20f, GOLDEN = 45f, EARLY = 120f, SUNSET = 64f;
    /** The deep of the night: the arcade's. */
    static final float DEEP = 98f;
    /** The stories, as the book tells them: the kinds of job in each, in the order they come (see ORDER). */
    static final int[][] EPISODES = {{1}, {2}, {16}, {3, 10, 7}, {4, 6, 14}, {5, 8, 9}, {11}, {15}, {12}, {13}};
    /**
     * The hour of each story: the plates at dusk, the folder in the morning, the rink later in it, the glass and the
     * hall at noon, the pass in the afternoon, the puppy in the low gold, the navigator at night, the arcade in the deep of it,
     * the hotheads in the early morning, the black cherry at sunset; after them all, dusk again.
     */
    static final float[] EPISODE_HOUR = {DUSK, MORNING, LATE_MORNING, NOON, AFTERNOON, GOLDEN, NIGHT, DEEP, EARLY, SUNSET};
    /** The sandbox this world is played in, for testing; null when it is the real game. */
    final Trial trial;
    /** The trials' screen, while it is open over the frame. */
    private Trials trials;
    /**
     * Asked of the shell that holds this world: a new one, in a trial of this kind (1 and up),
     * or the real game again (-1); 0, nothing asked.
     */
    int trialWanted;
    /** Touches in a row on the version in the corner, and when the last came (seconds of the wall clock). */
    private int cornerTaps;
    private float cornerLast, wall;
    /** So many touches on the version, none further apart than so long, open the trials' screen. */
    static final int CORNER_TAPS = 7;
    static final float CORNER_GAP = 0.8f;
    int h = 640;
    float time;
    float frameMs;                           // how long the last frame took, set by the shell
    float drawScale;                         // drawn pixels to a frame pixel, set by the shell
    final City city = new City(0x5EE7L);
    final Runner runner = new Runner();
    final Mission mission = new Mission(0x60E3L);
    Chase chase;                             // the nearest of them still loose
    Folder folder;                           // the mission now, when it is the folder's
    Delivery delivery;                       // the mission now, when it is a delivery
    Arrival arrival;                         // the delivery's pickup being brought to home's garage
    final Crew crew = new Crew();            // the town's brums at work on foot
    private final float[] herAt = new float[3];
    Rescue rescue;                           // the mission now, when it is a call out
    /** A call out done with: what its blast left lies in the pass, till she is far off. */
    private Rescue debris;
    /** How far off she goes before what the blast left in the pass is cleared away, meters. */
    static final float DEBRIS_GONE = 400f;
    Puppy puppy;                             // the mission now, when it is the puppy in the sea
    Tow tow;                                 // the mission now, when it is the tow out of the quarry
    Archive archive;                         // the mission now, when it is the papers to the archive
    Mend mend;                               // the mission now, when it is the helicopter mended and flown back
    Port port;                               // the mission now, when it is the port, the first time
    Lab lab;                                 // the mission now, when it is the navigator's trial
    Herd herd;                               // the mission now, when it is the hot brums led off
    Cherry cherry;                           // the mission now, when it is the black hole in the collider hall
    Fault fault;                             // the mission now, when it is the light gone wrong
    private final Smoulder spare = new Smoulder();
    Smoulder museum;                         // the mission now, when it is the museum smouldering
    /** The lights gone wrong about the town between jobs, of themselves, by a car, or by her. */
    final java.util.ArrayList<Fault> strays = new java.util.ArrayList<Fault>();
    /** The nearest of them to her now (the one her screwdriver and its sign are about); null, none. */
    Fault stray;
    private float strayIn = STRAY_FIRST;
    // the lights gone wrong between jobs: the first so long after the light's job, then every so
    // long and up to so much more (of itself, or a car of the town's into its post); left behind
    // farther than this, it comes right of itself
    static final float STRAY_FIRST = 60f, STRAY_EVERY = 90f, STRAY_MORE = 90f, STRAY_LEFT = 700f;
    // a car into a light's post: so far from her, no nearer, no farther
    static final float CRASH_FROM = 30f, CRASH_TO = 170f;
    /** At most one of those at once; and so many more she ran into herself. */
    static final int STRAYS_TIMED = 1, STRAYS_HERS = 2;
    /** How many lights she has mended between jobs: their wires harder the more. */
    static final String SAVE_STRAYS = "strays.mended";
    // the board in the box by how many she has mended: from so many on, side, colours, every socket used; likes
    static final int[] STRAY_FROM = {0, 3, 7, 12}, STRAY_SIDE = {5, 6, 6, 7}, STRAY_COLOURS = {3, 4, 4, 5};
    static final boolean[] STRAY_FILL = {false, false, true, true};
    static final int[] STRAY_LIKES = {3000, 4000, 5000, 6000};
    static final int STRAY_HEARTS = 34;
    /** The marks of lights gone wrong are shown no farther than this; the screwdriver's sign over a box, so near. */
    static final float STRAY_SEEN = 260f;
    private final int[] faultAt = new int[2];
    /** The containers in the port and the crane over them; she at its controls or not. */
    final Quay quay;
    /** She is in the crane's cabin, working it; so from home's list, with no way to go. */
    private boolean craning, craneSolo;
    /** The containers from home's list: the crane once the walls have drawn back. */
    private boolean yardNext;
    /** The town's helicopter left where the archive job left it, leaning on its broken skid; mended, hers. */
    private Copter parked;
    /** She flies it herself, on no job (it is hers). */
    private boolean flying;
    /** Waking at home after the concert: the next story is on the screen at once. */
    private boolean morning;
    private final float[] handsAt = new float[3];
    Concert concert;                         // the mission now, when it is the concert
    Arcade arcade;                           // the mission now, when it is the arcade
    Rink rink;                               // the mission now, when it is the rink
    /** A game on the rink on no job: made as she comes into its hall, gone as she leaves it. */
    private Rink rinkFree;
    /** The rink from home's list: in its hall, on the ice, once the walls have drawn back. */
    private boolean hockeyNext;
    /** The arcade's mended machine, played (see Machine). */
    private Machine machine;
    /** The arcade's hall as it is once its job is done: every machine going (see Arcade). */
    private final Arcade arcadeOpen = Arcade.fixed();
    /** The hall come back to after the job is done (lit, her chair kept), while she stays in it. */
    private Concert stayed;
    /** The panel taken from home's screen on its own, no way to go: open over everything, or null. */
    Panel solo;
    private float soloClock;
    private boolean soloNext;
    /** The stock picked on home's screen: it opens once the walls have drawn back. */
    private boolean stockNext;
    /** The night drive test picked on home's screen: it begins once the walls have drawn back. */
    private boolean testNext;
    /** A flight picked on home's screen: it begins once the walls have drawn back. */
    private boolean flightNext;
    // the drive test going on: the next leg, its clock, how long she has lain fallen; the hour before it
    boolean testing;
    int testGate;
    float testClock, testFallFor, hourBefore;
    /** The drive test won: her scooter is hers, by home's door from then on. */
    boolean testWon;
    static final String SAVE_TEST_WON = "drivetest.won";
    /** The test's hour: deep night, the moon up. */
    static final float TEST_HOUR = 96f;
    /** Likes for the test done (a game's, every time; told in hearts, never in words). */
    static final int TEST_LIKES = 30000;
    /** Fallen and lying still so long, she is put back; off the scooter and so far from the boards, the test is given up. */
    static final float TEST_FALLEN = 1.2f, TEST_GIVEN_UP = 160f;
    static final String SAVE_PANEL_BEST = "best.panel";
    /** After the concert, waking at home: the dark lifting, seconds left. */
    private float dawn;
    static final float DAWN = 2.4f;
    private final float[] chairAt = new float[3];
    /** The brum's pickup left at the workshop after a tow, till she is far from it. */
    private Tow towed;
    /** The crowd at the water's edge while the puppy is out. */
    private Crowd crowd;
    private static final Chase[] NONE = new Chase[0];
    // in a delivery no brum is about: one far off and still, for those who keep an eye on the nearest
    private final Chase nobody = new Chase(1L, 100000, 100000, 0);
    private int beatsWere = Runner.BEATS;    // her beats left, as the last frame left them
    private boolean again;                   // the folder's mission once more, the rivals were first
    final Toss toss = new Toss();            // her hammer
    final Kit kit = new Kit();               // the thing out of a pickup's bed, in her hands or set up
    private Opening opening;                 // what the game opens with, while it plays
    private Dispatch dispatch;               // the dispatcher's room, while she is in it
    private float overFor;                   // how long since the last of the five was caught
    // kept between games, saved when a mission is done
    static final String SAVE_PANELS = "panels";
    static final String SAVE_MISSION = "mission", SAVE_PLATES = "plates", SAVE_LIKES = "likes", SAVE_CONTROLS = "foot";
    /** What a game kept before likes had won, taken over as likes once. */
    static final String SAVE_MONEY = "money";
    int plates, likes;
    /** The hearts up the right side, and the likes they count. */
    final Hearts hearts = new Hearts();
    static final float BACK_TO_ROOM = 3f;
    /** After the concert, the dark down: so long before she wakes at home. */
    static final float AFTER_DUSK = 0.5f;
    private float whiteOut;                  // the white of the opening going off the game, seconds left
    final Cars cars = new Cars();
    final Walkers walkers = new Walkers();
    final Pets pets = new Pets();            // dogs on leads and on their own, cats
    final Duty duty = new Duty();            // the duty pickups at the curbs
    /** The pickup she is driving; null on foot. */
    Pickup driving;
    private int caughtSeen, struckSeen;
    private boolean lateSeen, swimSeen;
    private final float[] at = new float[2];
    private final Fliers fliers = new Fliers();                     // far off in the sky, seldom
    private Px flatPx;

    World(Host host) {
        this.hush = new Hush(host);
        this.host = hush;
        machine = new Machine(hush);
        // the plans the town's blocks are drawn from, before any cell is built
        Genes.load(host);
        trial = host instanceof Trial ? (Trial) host : null;
        cars.duty = duty;
        cars.city = city;
        cars.walkers = walkers;
        cars.crew = crew;
        walkers.cars = cars;
        byte[] moves = host.asset("moves.bin");
        if (moves != null) Frida.use(Moves.read(moves));
        if (FolkPack.town == null) FolkPack.town = FolkPack.read(host.asset("folk.bin"));
        if (Rooms.globe == null) Rooms.globe = host.asset("globe.bin");
        Lang.use(host, langCode());
        // a game kept when there were fewer kinds: its numbers counted again for as many as there are now
        renumber();
        // where the last game left off: the mission to play next, and what has been won
        int next = host.loadInt(SAVE_MISSION);
        if (next > 1) mission.round = next - 1;
        // the kinds won; a game kept before they were counted: those of the missions it had played
        kindsWon = host.loadInt(SAVE_KINDS);
        kindsSkipped = host.loadInt(SAVE_SKIPPED);
        // the stock's next floor grows aside from the start: it is ready by the time it is wanted
        growFloor();
        // no light gone wrong is left from a world before this one
        Crossings.mendAll();
        told = host.loadInt(SAVE_TOLD) != 0;
        if (kindsWon == 0 && kindsSkipped == 0)
            for (int n = 1; n < next; n++) kindsWon |= 1 << kindOf(n);
        Dispatch.paidKinds = host.loadInt(SAVE_PAID);
        loadCopter();
        quay = new Quay(0x9047C0DEL + host.loadInt(SAVE_FIELDS) * 7919L);
        quay.deal(fieldColours());
        // a game kept before pay was counted: the paid kinds it had won taken as paid
        if (Dispatch.paidKinds == 0) Dispatch.paidKinds = kindsWon & (1 << 2 | 1 << 3 | 1 << 4 | 1 << 5);
        // the way to play on foot: one finger, unless two thumbs are offered and were chosen (kept as 2)
        Runner.classic = !TWO_THUMBS_OFFERED || host.loadInt(SAVE_CONTROLS) != 2;
        navShut = host.loadInt(SAVE_NAV) == 1;
        coordsShown = host.loadInt(SAVE_COORDS) == 1;
        huntSalt = host.loadInt(SAVE_HUNT_SALT);
        toss.tool = Math.max(0, Math.min(Toss.TOOLS - 1, host.loadInt(SAVE_TOOL)));
        plates = host.loadInt(SAVE_PLATES);
        likes = host.loadInt(SAVE_LIKES);
        testWon = host.loadInt(SAVE_TEST_WON) > 0;
        Club.open = true;
        jumpsSeen = host.loadInt(SAVE_JUMPS);
        if (likes == 0) likes = host.loadInt(SAVE_MONEY);
        hearts.start(likes);
        // every game begins at home: in its forecourt, a few steps before the door, facing it
        runner.put(City.HOME_DOOR_X, City.WALK_TOP, City.HOME_DOOR_Z - START_BACK, 0f);
        // the game begins with the runaways, straight from the dispatch, till that job is won once;
        // after it the town is hers, and the jobs are at home
        if (!passed(1)) {
            mission.round = 0;
            begin(runner.x, runner.z);
        } else {
            standFree();
            resume();
        }
        opening = new Opening(host, city);
        opening.hour = hour = storyHour();
        setClocks();
        // a trial of any job but the first: straight onto home's sofa, its screen to come on with
        // that job next, as if every one before had just been done
        if (trial != null && passed(1)) {
            skipOpening();
            standSofa();
        }
    }

    /** The next mission, round (x, z): in turn five brums loose, the folder, a delivery, a call out. */
    static final String SAVE_PAINTER = "painter.salt";

    /** The town's painter of zebras: out on this job or not, and where (a count kept with the game, raised each job). */
    private void rollPainter() {
        int salt = host.loadInt(SAVE_PAINTER) + 1;
        host.saveInt(SAVE_PAINTER, salt);
        crew.painter.roll(city, 0x9A1E7L + salt * 7919L);
    }

    private void begin(float x, float z) {
        rollPainter();
        if (driving != null) getOut();
        free = false;
        chainPoint = false;
        lost = false;
        forgetPoint();
        // where it began, for a try again to begin there too
        startX = x;
        startZ = z;
        startHome = indoors != null && indoors.home;
        int n = mission.round + 1;
        delivery = null;
        dropArrival();
        rescue = null;
        puppy = null;
        tow = null;
        archive = null;
        mend = null;
        port = null;
        lab = null;
        labCar = null;
        labSeen = -1;
        herd = null;
        if (towerIn >= 0f) runner.hidden = false;
        towerIn = -1f;
        railOn = -1;
        cherry = null;
        dropArcade();
        dropRink();
        dropFault();
        kit.putBack(city);
        bolts = null;
        flying = false;
        if (concert != null) concert.stop();
        concert = null;
        city.extra = null;
        dropMuseum();
        if (Smoulder.its(n)) {
            mission.round = n;
            folder = null;
            museum = new Smoulder();
            chase = nobody;
        } else if (Fault.its(n)) {
            mission.round = n;
            folder = null;
            // a light near her gone wrong (the job's own: any between jobs put right first)
            dropStrays();
            if (!Fault.pick(runner.x, runner.z, 0xFA17L + n * 31L, faultAt)) {
                faultAt[0] = City.HOME_I;
                faultAt[1] = City.HOME_J;
            }
            fault = new Fault(faultAt[0], faultAt[1], 0xFA17L + host.loadInt(SAVE_PANELS) * 0x9E3779B97F4A7C15L);
            chase = nobody;
        } else if (Rink.its(n)) {
            mission.round = n;
            folder = null;
            rink = new Rink(host, true, 0x81CEL + n * 7919L);
            chase = nobody;
        } else if (Arcade.its(n)) {
            mission.round = n;
            folder = null;
            arcade = new Arcade();
            chase = nobody;
        } else if (Cherry.its(n)) {
            mission.round = n;
            folder = null;
            // played again: the island shut as the hot heads left it, the bridge going up behind the screen
            if ((kindsWon & (1 << 12)) != 0) Island.shut = true;
            cherry = new Cherry();
            cherryAim = -1;
            chase = nobody;
        } else if (Herd.its(n)) {
            mission.round = n;
            folder = null;
            // played again: the island open as it was then
            Island.shut = false;
            herd = new Herd(city);
            chase = nobody;
        } else if (Lab.its(n)) {
            mission.round = n;
            folder = null;
            lab = new Lab();
            chase = nobody;
        } else if (Port.its(n)) {
            mission.round = n;
            folder = null;
            port = new Port();
            chase = nobody;
            if (quay.solved || quay.moves > 0) quay.deal(fieldColours());
        } else if (Mend.its(n)) {
            mission.round = n;
            folder = null;
            // played again: her own helicopter put aside, the broken one in the garden as it was then
            if ((kindsWon & (1 << 9)) != 0 && aside == null) {
                aside = parked;
                parked = brokenAtArchive();
            }
            if (parked == null) parked = brokenAtArchive();
            mend = new Mend(parked);
            chase = nobody;
        } else if (Archive.its(n)) {
            mission.round = n;
            folder = null;
            // played again: whatever helicopter she has put aside; the job's own waits on the roof
            if (parked != null && aside == null) {
                aside = parked;
                parked = null;
            }
            archive = new Archive();
            chase = nobody;
        } else if (Concert.its(n)) {
            mission.round = n;
            folder = null;
            // the panel's wiring new every time: a count of them kept, mixed into its seed
            int panels = host.loadInt(SAVE_PANELS) + 1;
            host.saveInt(SAVE_PANELS, panels);
            concert = new Concert(host, 0xC0C0L + n * 7919L, panels * 0x9E3779B97F4A7C15L + 0xBADC0DEL);
            chase = nobody;
        } else if (Tow.its(n)) {
            mission.round = n;
            folder = null;
            tow = new Tow();
            chase = nobody;
        } else if (Puppy.its(n)) {
            mission.round = n;
            folder = null;
            puppy = new Puppy();
            chase = nobody;
        } else if (Rescue.its(n)) {
            mission.round = n;
            folder = null;
            rescue = new Rescue(0x5A11L + n * 7919L);
            city.extra = rescue;
            chase = nobody;
        } else if (Delivery.its(n)) {
            mission.round = n;
            folder = null;
            delivery = new Delivery();
            chase = nobody;
            // she starts in home's garden before the garage; with no pickup of home's own yet, a
            // violet brum brings one along the street and backs it in
            if (driving != null) getOut();
            Arrival.herPlace(herAt);
            runner.put(herAt[0], City.WALK_TOP, herAt[1], herAt[2]);
            runner.recenter();
            if (arrival != null) arrival.pickup.kept = false;
            arrival = null;
            if (!city.homePickup) {
                arrival = new Arrival(city);
                duty.all.add(arrival.pickup);
            }
        } else if (Folder.its(n)) {
            mission.round = n;
            // the same folder where it was for a try again: the same task
            folder = new Folder(0xF01DL + n * 7919L);
            folder.start(x, z, city);
            chase = folder.rivals[0];
        } else {
            folder = null;
            // a hunt: the game's first one, till it is won, always the five it began with; after it, its own lot each time
            mission.first = (kindsWon & (1 << 1)) == 0;
            if (!mission.first) {
                huntSalt++;
                host.saveInt(SAVE_HUNT_SALT, huntSalt);
            }
            mission.salt = huntSalt;
            mission.start(x, z);
            chase = mission.target(null);
        }
    }

    private int thrownSeen, struckBySeen;
    private final float[] flyingAt = new float[3];

    /**
     * The town minds the mallet: those it flies past, people, dogs and cats, are off at a run, and the
     * cars drive off fast; a blow struck, or one thrown, frightens those about her too.
     */
    private void frighten() {
        if (toss.thrown != thrownSeen || toss.struck != struckBySeen) {
            thrownSeen = toss.thrown;
            struckBySeen = toss.struck;
            walkers.alarm(runner.x, runner.z, 7f);
            pets.alarm(runner.x, runner.z, 8f);
            cars.alarm(runner.x, runner.z, 10f);
        }
        if (toss.flying(flyingAt)) {
            walkers.alarm(flyingAt[0], flyingAt[2], 4.5f);
            pets.alarm(flyingAt[0], flyingAt[2], 5f);
            if (cars.alarm(flyingAt[0], flyingAt[2], 5f) > 0) host.sound(Synth.ALARM, 0.4f, 1f);
        }
    }

    /** Home: in her head the screen asks which mission now; the one now goes on if none is picked. */
    private void atHome() {
        if (driving != null) getOut();
        errand = NO_ERRAND;
        runner.stopLead();
        host.sound(Synth.DOOR, 0.45f, 1f);
        // out again, she stands where every game begins: in the forecourt before the door
        runner.put(City.HOME_DOOR_X, City.WALK_TOP, City.HOME_DOOR_Z - START_BACK, 0f);
        runner.recenter();
        runner.update(0f, city, cars, walkers);
        int[] picks = nextChoice("home.next", "home.list");
        dispatch = new Dispatch(host, keptLines).choices(picks);
        if (!listing) dispatch.listed();
        letGo();
    }

    /**
     * Mission of a kind (the hunt 1, the folder 2, the delivery 3, the call out 4) begun now where she is: the next
     * number of that kind on from the one now, or the one now again, if it is of that kind (free,
     * on from the one last played).
     */
    private void chooseMission(int kind) {
        int n = Math.max(1, free ? mission.round + 1 : mission.round);
        while (kindOf(n) != kind) n++;
        mission.round = n - 1;
        again = false;
        // what was left lying about from the one now: no load waits on any pickup
        for (Pickup p : duty.all) p.load = 0;
        begin(runner.x, runner.z);
        overFor = 0f;
        caughtSeen = 0;
        nextSlot = 0;
        struckSeen = 0;
        host.saveInt(SAVE_MISSION, n);
    }

    /** For the desktop stand: whether the dispatcher's screen is up. */
    boolean standInDispatch() {
        return dispatch != null;
    }

    /** For the desktop stand: a touch on the sign of a question by the briefing; false if it is not shown. */
    boolean standHelp() {
        float[] at = new float[2];
        if (dispatch == null || !dispatch.helpAt(at)) return false;
        touch(DOWN, 0, at[0], at[1]);
        touch(UP, 0, at[0], at[1]);
        return true;
    }

    /** For the desktop stand: a touch on the sign of the way back over a choice; false if it is not shown. */
    boolean standBack() {
        float[] at = new float[2];
        if (dispatch == null || !dispatch.backAt(at)) return false;
        touch(DOWN, 0, at[0], at[1]);
        touch(UP, 0, at[0], at[1]);
        return true;
    }

    /** For the desktop stand: a touch on the story's page where it does not move: it closes. */
    void standStoryTap() {
        touch(DOWN, 0, W * 0.5f, h * 0.5f);
        touch(UP, 0, W * 0.5f, h * 0.5f);
    }

    /** For the desktop stand: in home's room, down on the sofa. */
    void standSofa() {
        if (driving != null) getOut();
        if (indoors != null) leave();
        indoors = homeRoom();
        indoors.enter(runner, false);
        runner.recenter();
        runner.update(0f, city, cars, walkers);
        sitDown();
    }

    /** For the desktop stand: home's choice on the screen, as if she had come in at its door. */
    void standHome() {
        atHome();
    }

    /** For the desktop stand: a touch on the line of home's choice that picks c; false if it is not on the screen. */
    boolean standPick(int c) {
        float[] at = new float[2];
        if (dispatch == null || !dispatch.rowOf(c, at)) return false;
        // a first touch may only type the rest
        for (int k = 0; k < 2 && dispatch.choosing(); k++) {
            touch(DOWN, 0, at[0], at[1]);
            touch(UP, 0, at[0], at[1]);
        }
        return true;
    }

    /**
     * No mission now: the last one done with, the town hers till she goes home for the next. The
     * mission's number is the one last played (one less, if it is to be played again).
     */
    boolean free;
    /** The mission last played was lost: the one offered at home is the same again. */
    private boolean lost;
    /** The report of a mission won, waiting for her at home: read on the sofa, before the next is offered. */
    String[] waiting;
    /** The report on the screen is of a mission lost: it is played again from where it began, after it. */
    private boolean retryAfter;
    /** Where the mission now began: home's room, or out of doors at (x, z). */
    private float startX, startZ;
    private boolean startHome;
    static final String SAVE_BEST = "best.";

    /** How long the mission just done took, seconds. */
    private float doneTime() {
        if (archive != null) return archive.doneAt;
        if (mend != null) return mend.doneAt;
        if (port != null) return port.doneAt;
        if (lab != null) return lab.doneAt;
        if (herd != null) return herd.doneAt;
        if (cherry != null) return cherry.doneAt;
        if (arcade != null) return arcade.doneAt;
        if (rink != null) return rink.doneAt;
        if (fault != null) return fault.doneAt;
        if (museum != null) return museum.doneAt;
        if (concert != null) return concert.doneAt;
        if (tow != null) return tow.doneAt;
        if (puppy != null) return puppy.doneAt;
        if (rescue != null) return rescue.doneAt;
        if (delivery != null) return delivery.doneAt;
        if (folder != null) return folder.doneAt;
        return mission.doneAt;
    }

    /**
     * Mission n done in so many seconds: kept as its best if it is (in tenths of a second); the
     * best before, seconds (0: none before).
     */
    private float record(int n, float seconds) {
        int was = host.loadInt(bestKey(n)), now = Math.max(1, Math.round(seconds * 10f));
        if (was <= 0 || now < was) host.saveInt(bestKey(n), now);
        return was / 10f;
    }

    /**
     * Each kind of mission, as it is made now (the hunt 1, the folder 2, the delivery 3, the call out 4): raised
     * when what one plays changes (its targets, its way, where it begins), so that a time kept
     * before is not set against one that is no longer the same task.
     */
    static final int[] REVISION = {0, 4, 4, 3, 4, 2, 2, 4, 2, 2, 1, 3, 2, 1, 1, 1, 2, 1};
    /** How many kinds of mission there are; they come in turn, round and round. */
    static final int KINDS = 17;
    /** How many kinds there were when the game was kept (none kept: fourteen, as before it was). */
    static final String SAVE_KINDS_N = "kinds.n";

    /**
     * A game kept when there were fewer kinds: a mission's number says its kind by its place in the
     * round, so the numbers kept (the next mission, the point's, the best times) are counted again,
     * each keeping its kind and its round.
     */
    private void renumber() {
        int was = host.loadInt(SAVE_KINDS_N);
        if (was == 0) was = 14;
        if (was == KINDS) return;
        int next = host.loadInt(SAVE_MISSION);
        for (int n = 1; n <= Math.max(next, 1) + 2 * was; n++) {
            int k = (n - 1) % was + 1, m = again(n, was);
            String old = SAVE_BEST + n + ".k" + k + ".r" + REVISION[k];
            int best = host.loadInt(old);
            if (best <= 0) continue;
            int there = host.loadInt(bestKey(m));
            if (there <= 0 || best < there) host.saveInt(bestKey(m), best);
        }
        if (next > 0) host.saveInt(SAVE_MISSION, again(next, was));
        int pr = host.loadInt(SAVE_POINT_ROUND);
        if (pr > 0) host.saveInt(SAVE_POINT_ROUND, again(pr, was));
        host.saveInt(SAVE_KINDS_N, KINDS);
    }

    /** Mission n as counted with so many kinds, counted with as many as there are now: the same kind, the same round. */
    private static int again(int n, int was) {
        return (n - 1) / was * KINDS + (n - 1) % was + 1;
    }

    /** Mission n's kind: the hunt 1, the folder 2, the delivery 3. */
    static int kindOf(int n) {
        return n < 1 ? 1 : (n - 1) % KINDS + 1;
    }

    /** Where mission n's best time is kept, as its kind is made now. */
    static String bestKey(int n) {
        return SAVE_BEST + n + ".k" + kindOf(n) + ".r" + REVISION[kindOf(n)];
    }

    // ---- under the pause: the language, and the best times ----
    static final String SAVE_LANG = "lang";
    /** The language chosen: the phone's own (0), Russian (1), English (2). */
    private int langPick;
    private boolean resultsOpen;

    private String langCode() {
        langPick = host.loadInt(SAVE_LANG);
        return langPick == 1 ? "ru" : langPick == 2 ? "en" : host.language();
    }

    float langRowY() {
        return h * 0.46f + 64f;
    }

    float soundRowY() {
        return langRowY() + 26f;
    }

    float resultsRowY() {
        return soundRowY() + 26f;
    }

    float storyRowY() {
        return resultsRowY() + 26f;
    }

    float skipRowY() {
        return storyRowY() + 26f;
    }

    /** The row for the job taken up again at its last point: under the one to put it by, if that is shown. */
    float pointRowY() {
        return canSkip() ? skipRowY() + 26f : skipRowY();
    }

    /** The last row under the pause, of those shown now. */
    float lastRowY() {
        if (free) return resultsRowY();
        return canGoBack() ? pointRowY() : canSkip() ? skipRowY() : storyRowY();
    }

    /** In a trial, the row under all the others: out of it, back to the game as it was. */
    float trialRowY() {
        return lastRowY() + 26f;
    }

    /** Whether the job now may be taken up again at its last point from under the pause. */
    boolean canGoBack() {
        return !free && !over() && pointSeen > 0 && !aboard() && !piloting() && pointKept();
    }

    /** For the desktop stand: the job now put by, as from under the pause, if it may be. */
    String standSkip() {
        if (!canSkip()) return "not to be put by";
        skip();
        return "put by: kinds put by " + Integer.toBinaryString(kindsSkipped);
    }

    /** A touch under the pause on one of its rows: the language turned to the next, or the best times shown. */
    private boolean pauseRow(float x, float y) {
        if (Math.abs(x - W * 0.5f) > 90f) return false;
        if (Math.abs(y - langRowY()) < 11f) {
            host.saveInt(SAVE_LANG, (langPick + 1) % 3);
            Lang.use(host, langCode());
            host.buzz(20);
            return true;
        }
        if (Math.abs(y - soundRowY()) < 11f) {
            hush.set(!hush.off());
            host.buzz(20);
            return true;
        }
        if (Math.abs(y - resultsRowY()) < 11f) {
            dispatch = new Dispatch(host, results());
            resultsOpen = true;
            host.buzz(20);
            return true;
        }
        if (!free && Math.abs(y - storyRowY()) < 11f) {
            openStory(kindOf(mission.round));
            return true;
        }
        if (canSkip() && Math.abs(y - skipRowY()) < 11f) {
            skip();
            return true;
        }
        if (canGoBack() && Math.abs(y - pointRowY()) < 11f) {
            fromPoint();
            host.buzz(20);
            return true;
        }
        if (trial != null && Math.abs(y - trialRowY()) < 11f) {
            trialWanted = -1;
            host.buzz(20);
            return true;
        }
        return false;
    }

    /** Under the pause, in words: the language, and the way to the best times. */
    private void pauseFlat(Px f) {
        String name = langPick == 1 ? Lang.own(host, "ru") : langPick == 2 ? Lang.own(host, "en") : Lang.lines("lang.system", 0, null)[0];
        String l = Lang.lines("pause.lang", 0, null)[0].replace("{x}", name);
        String r = Lang.lines("pause.results", 0, null)[0];
        int ink = 0xFF232A4A, cream = 0xFFF4E8D2, teal = 0xFF7FE6D2;
        shadowed(f, l, Math.round(W * 0.5f - PixelFont.width(l, 1) * 0.5f), Math.round(langRowY() - 4f), 1, teal, ink);
        String so = Lang.lines(hush.off() ? "pause.sound.off" : "pause.sound.on", 0, null)[0];
        shadowed(f, so, Math.round(W * 0.5f - PixelFont.width(so, 1) * 0.5f), Math.round(soundRowY() - 4f), 1, teal, ink);
        shadowed(f, r, Math.round(W * 0.5f - PixelFont.width(r, 1) * 0.5f), Math.round(resultsRowY() - 4f), 1, cream, ink);
        if (trial != null) {
            String tr = Lang.lines("trials.leave", 0, null)[0];
            shadowed(f, tr, Math.round(W * 0.5f - PixelFont.width(tr, 1) * 0.5f), Math.round(trialRowY() - 4f), 1, 0xFFFFD27F, ink);
        }
        if (free) return;
        String st = Lang.lines("pause.story", 0, null)[0];
        shadowed(f, st, Math.round(W * 0.5f - PixelFont.width(st, 1) * 0.5f), Math.round(storyRowY() - 4f), 1, cream, ink);
        if (canSkip()) {
            String sk = Lang.lines(replaying() ? "pause.leave" : "pause.skip", 0, null)[0];
            shadowed(f, sk, Math.round(W * 0.5f - PixelFont.width(sk, 1) * 0.5f), Math.round(skipRowY() - 4f), 1, 0xFFFFB48A, ink);
        }
        if (canGoBack()) {
            String pt = Lang.lines("pause.point", 0, null)[0];
            shadowed(f, pt, Math.round(W * 0.5f - PixelFont.width(pt, 1) * 0.5f), Math.round(pointRowY() - 4f), 1, teal, ink);
        }
    }

    /** The best times kept, mission by mission, the latest last (as many as the screen holds). */
    private String[] results() {
        java.util.ArrayList<String> rows = new java.util.ArrayList<String>();
        int last = Math.max(host.loadInt(SAVE_MISSION), mission.round + 1) + 3;
        for (int n = 1; n <= last; n++) {
            int best = host.loadInt(bestKey(n));
            if (best <= 0) continue;
            rows.add(n + "  " + Lang.lines("kind." + kindOf(n), 0, null)[0] + "  " + clock(best / 10f));
        }
        while (rows.size() > 8) rows.remove(0);
        // the latest at the top, the first ones at the foot
        java.util.Collections.reverse(rows);
        if (rows.isEmpty()) rows.add(Lang.lines("results.none", 0, null)[0]);
        String[] shell = Lang.lines("results", 0, null);
        java.util.ArrayList<String> out = new java.util.ArrayList<String>();
        for (String line : shell) {
            if (line.equals("{rows}")) out.addAll(rows);
            else out.add(line);
        }
        return out.toArray(new String[0]);
    }

    /**
     * The mission just lost, again: she is put where it began (in home's room, if it began there),
     * and it begins the same, its targets where they were.
     */
    private void retry() {
        if (driving != null) getOut();
        errand = NO_ERRAND;
        runner.stopLead();
        for (Pickup p : duty.all) p.load = 0;
        mission.round--;
        if (startHome) {
            if (indoors != null) leave();
            indoors = homeRoom();
            indoors.enter(runner, false);
        } else {
            if (indoors != null) leave();
            runner.put(startX, City.WALK_TOP, startZ, runner.heading);
        }
        runner.recenter();
        runner.update(0f, city, cars, walkers);
        boolean home = startHome;
        float x = startX, z = startZ;
        begin(x, z);
        startHome = home;
        overFor = 0f;
        caughtSeen = 0;
        nextSlot = 0;
        struckSeen = 0;
        whiteOut = WHITE_OUT;
        letGo();
    }

    /** The brums of the mission now. */
    Chase[] brums() {
        if (free || delivery != null || rescue != null || puppy != null || tow != null || concert != null || archive != null || mend != null || port != null || lab != null || herd != null || cherry != null || fault != null || arcade != null
                || rink != null || museum != null) return NONE;
        return folder != null ? folder.rivals : mission.brums;
    }

    /** Whether the mission now is a hunt. */
    boolean hunt() {
        return !free && folder == null && delivery == null && rescue == null && puppy == null && tow == null && concert == null && archive == null && mend == null && port == null
                && lab == null && herd == null && cherry == null && fault == null && arcade == null && rink == null && museum == null;
    }

    /** Whether the mission now is done with, won or not. */
    boolean over() {
        if (archive != null) return archive.over();
        if (mend != null) return mend.over();
        if (port != null) return port.over();
        if (lab != null) return lab.over();
        if (herd != null) return herd.over();
        if (cherry != null) return cherry.over();
        if (arcade != null) return arcade.over();
        if (rink != null) return rink.over();
        if (fault != null) return fault.over();
        if (museum != null) return museum.over();
        if (concert != null) return concert.over();
        if (tow != null) return tow.over();
        if (puppy != null) return puppy.over();
        if (rescue != null) return rescue.over();
        if (delivery != null) return delivery.over();
        if (folder == null) return mission.over();
        return folder.theirs || folder.delivered();
    }

    /** The briefing for the mission now. */
    /**
     * The story told in pictures before a job's briefing, the first times (till it is won; not on
     * a try again): a picture of what happened, and for the hot heads the night at LAB in three,
     * the middle one the set's own scene of the hall. None for a kind without pictures.
     */
    private Dispatch.Page[] pages(int kind) {
        if (again || standNoPictures || (kindsWon & (1 << kind)) != 0) return null;
        if (kind == 12) return new Dispatch.Page[] {
                page("lab-night", "pic.lab.night", false),
                page(null, "pic.lab.blast", true),
                page("lab-morning", "pic.lab.morning", false)};
        String name = "story-" + kind;
        if (Picture.of(host, name) == null) return null;
        return new Dispatch.Page[] {page(name, "pic." + kind, false)};
    }

    /** For the desktop stand: the eye's focal length, as a part of the frame's width (0: its own). */
    float standLens;

    /** For the desktop stand: briefings without their pictures. */
    boolean standNoPictures;

    private Dispatch.Page page(String picture, String key, boolean live) {
        return new Dispatch.Page(Lang.lines(key, mission.round, null), picture, live);
    }

    private String[] briefing() {
        String[] lines = again ? Dispatch.again(mission.round) : Dispatch.briefing(mission.round);
        return hunted(lines);
    }

    /** For the desktop stand: what the dispatcher would say before the mission now. */
    String[] standBriefing() {
        return briefing();
    }

    /** The hunt's own count and time put into what the dispatcher says of it. */
    private String[] hunted(String[] lines) {
        int n = mission.brums.length;
        for (int k = 0; k < lines.length; k++)
            if (lines[k] != null)
                lines[k] = lines[k].replace("{brums}", Lang.brums(n)).replace("{count}", String.valueOf(n)).replace("{limit}", clock(mission.limit));
        return lines;
    }

    static final String SAVE_HUNT_SALT = "hunt.salt";
    /** Counted up each time a hunt is begun: its lot its own. */
    private int huntSalt;

    static final String SAVE_PAID = "paid";
    /** The likes the mission just done brought (0: none, a story liked before, or lost). */
    private int paidNow;

    // ---- what lies behind a mission: a page over everything, from the briefing's sign or the pause ----
    /** The page of a mission's story now open, or null. */
    Story story;

    /** The night drive test's page (a story of its own, apart from the jobs' kinds). */
    static final int TEST_STORY = 20;

    /** Whether the job (or the drive test) whose page is of the kind is done. */
    private boolean storyDone(int kind) {
        return kind == TEST_STORY ? testWon : kind > 0 && (kindsWon & (1 << kind)) != 0;
    }

    private void openStory(int kind) {
        if (kind < 1) return;
        story = Story.of(kind, storyDone(kind));
        letGo();
        host.buzz(20);
        host.sound(Synth.TOCK, 0.3f, 1.2f);
    }

    /** The green brum's book, when it is open (null: shut). */
    Book book;

    /** The book opened over the frame, at the page it was left at. */
    private void openBook() {
        Book b = Book.open(host, langCode());
        if (b == null) return;
        b.turnTo(host.loadInt(SAVE_BOOK_PAGE));
        book = b;
        letGo();
        host.buzz(20);
        host.sound(Synth.TOCK, 0.3f, 1.2f);
    }

    /** The page of the book it was shut at, kept for the next time. */
    static final String SAVE_BOOK_PAGE = "book.page";

    /** The book over the frame, if it is open: nothing of the frame's own shows through. */
    private void bookFlat(DrawList d, Px f) {
        if (book == null) return;
        book.draw(f, Dispatch.font(host));
        if (host.loadInt(SAVE_BOOK_PAGE) != book.page()) host.saveInt(SAVE_BOOK_PAGE, book.page());
        d.badgeN = 0;
        d.tube[0] = d.tube[2] = 0f;
    }

    /** The page over the frame, if one is open: nothing of the frame's own buttons shows through it. */
    private void storyFlat(DrawList d, Px f) {
        if (story == null) return;
        story.draw(f, Dispatch.font(host));
        d.badgeN = 0;
        d.tube[0] = d.tube[2] = 0f;
    }

    /** Whether the mission just over was lost: the hunt's time out, the folder taken first, the puppy got out by others. */
    private boolean failed() {
        if (puppy != null || tow != null || concert != null || archive != null || mend != null || port != null || lab != null || herd != null || cherry != null || fault != null || arcade != null
                || rink != null || museum != null) return false;
        return hunt() ? mission.late : folder != null && folder.theirs;
    }

    /** The report on the mission just done, with the likes it brought under what was done. */
    private String[] report() {
        return liked(reportLines(), paidNow);
    }

    /** A report as it is: the likes it brought are seen in the hearts' fountain and the sum on the screen, not told in words. */
    private String[] liked(String[] lines, int got) {
        return lines;
    }

    /** The report's own lines, before the likes. */
    private String[] reportLines() {
        if (archive != null) return Dispatch.archived(mission.round, clock(archive.doneAt));
        if (mend != null) return Dispatch.mended(mission.round, clock(mend.doneAt));
        if (port != null) return Dispatch.ported(mission.round, clock(port.doneAt), likes, paidNow);
        if (lab != null) return Dispatch.navigated(mission.round, clock(lab.doneAt), likes, paidNow);
        if (herd != null) return Dispatch.herded(mission.round, clock(herd.doneAt), likes, paidNow);
        if (fault != null) return Dispatch.faulted(mission.round, clock(fault.doneAt));
        if (museum != null) return Dispatch.smouldered(mission.round, clock(museum.doneAt));
        if (cherry != null) return Dispatch.sealed(mission.round, clock(cherry.doneAt), likes, paidNow);
        if (arcade != null) return Dispatch.arcaded(mission.round, clock(arcade.doneAt));
        if (rink != null) return Dispatch.rinked(mission.round, clock(rink.doneAt), rink.wins > 0);
        if (concert != null) return Dispatch.concerted(mission.round, clock(concert.doneAt), likes, paidNow);
        if (tow != null) return Dispatch.towed(mission.round, clock(tow.doneAt));
        if (puppy != null) return Dispatch.puppied(mission.round, clock(puppy.doneAt), likes, paidNow);
        if (rescue != null) return Dispatch.rescued(mission.round, clock(rescue.doneAt), likes, paidNow);
        if (delivery != null) return Dispatch.delivered(mission.round, clock(delivery.doneAt), likes, paidNow);
        if (folder == null && mission.late) return hunted(Dispatch.late(mission.round, mission.caught()));
        if (folder == null) return hunted(Dispatch.report(mission.round, clock(mission.doneAt)));
        if (folder.hers) return Dispatch.paid(mission.round, clock(folder.doneAt), likes, paidNow);
        return Dispatch.lost(mission.round, clock(folder.doneAt));
    }

    /** The version in the corner; in a trial, the word for it over the version. */
    private void cornerFlat(Px f) {
        String corner = VERSION;
        // the preview of the true light tells how fast it goes, and how fine
        if (Daylight.trueLight) corner = Math.round(1000f / Math.max(frameMs, 1f)) + " / " + Math.round(drawScale * 100f) + "  " + VERSION;
        PixelFont.draw(f, corner, W - PixelFont.width(corner, 1) - 3, h - 10, 1, 0x88FFFFFF);
        if (trial == null) return;
        String w = Lang.lines("trials.mark", 0, null)[0];
        shadowed(f, w, W - PixelFont.width(w, 1) - 3, h - 20, 1, 0xFFFFD27F, 0xFF232A4A);
    }

    /** A count with its thousands set apart: 100 000. */
    static String grouped(long m) {
        String s = String.valueOf(m), out = "";
        for (int k = s.length(); k > 0; k -= 3) out = s.substring(Math.max(0, k - 3), k) + (out.isEmpty() ? "" : " " + out);
        return out;
    }

    /** The opening done with at once (the desktop stand, for scenes of the game itself). */
    void skipOpening() {
        opening = null;
        dispatch = null;
        Frida.eyes = 1f;
        Frida.eyeSize = 1f;
        Frida.eyeHeat = 0f;
    }

    /** The mission done: the next one to play and what has been won, kept for the next game. */
    private void save() {
        boolean lost = failed();
        // a story brings its likes once, the first time it is done; a game, every time it is won
        paidNow = lost ? 0 : Dispatch.due(mission.round);
        if (paidNow > 0) {
            like(paidNow, WIN_HEARTS);
            Dispatch.paidKinds |= 1 << kindOf(mission.round);
            host.saveInt(SAVE_PAID, Dispatch.paidKinds);
        }
        waitingLikes = paidNow;
        if (hunt()) plates += mission.caught();
        // lost, the same mission is played again
        host.saveInt(SAVE_MISSION, lost ? mission.round : mission.round + 1);
        host.saveInt(SAVE_PLATES, plates);
        saveLikes();
    }

    /** For the desktop stand: as if the job just done had brought so many likes (for its report). */
    void standPaid(int n) {
        paidNow = n;
    }

    /** The dispatcher's room now, with the briefing or (done) the report (the desktop stand). */
    void standDispatch(boolean done) {
        opening = null;
        Frida.eyes = 1f;
        Frida.eyeSize = 1f;
        Frida.eyeHeat = 0f;
        runner.update(0f, city, cars, walkers);
        dispatch = new Dispatch(host, done ? report() : briefing());
        if (!done) dispatch.story(kindOf(mission.round)).pictures(pages(kindOf(mission.round)));
    }

    /** For the desktop stand: her put down in the room she is in, at (u, v) of its frame, facing in. */
    void standInRoom(float u, float v) {
        if (indoors == null) return;
        runner.put(indoors.wx(u, v), Indoors.FLOOR, indoors.wz(u, v), indoors.heading(0f, 1f));
        runner.recenter();
    }

    /** For the desktop stand: the concert's panel, if open: so many of its pieces mended; or (-1) its switch touched, (-2) the way past. */
    String standPanel(int pieces) {
        Panel p = solo != null ? solo : concert != null && concert.panelOpen ? concert.panel : null;
        if (p == null) return "no panel open";
        if (pieces >= 0) {
            p.standMend(pieces);
            return p.whole ? "the panel mended" : p.lampsOnly() ? "the lamps lit, the panel not whole yet" : "the panel not whole yet";
        }
        if (pieces == -2) p.standSkip(goal);
        else p.standLever(goal);
        touch(DOWN, 0, goal[0], goal[1]);
        touch(UP, 0, goal[0], goal[1]);
        return p.on ? (p.skipped ? "gone past: the lights on" : "the switch thrown") : "the switch not thrown";
    }

    /** No mission now, the town hers till she goes home for the next (a game begun past the first, and the desktop stand). */
    void standFree() {
        free = true;
        folder = null;
        delivery = null;
        dropArrival();
        rescue = null;
        puppy = null;
        crowd = null;
        tow = null;
        if (archive != null) parked = archive.copter;
        archive = null;
        mend = null;
        port = null;
        lab = null;
        herd = null;
        cherry = null;
        dropArcade();
        dropRink();
        dropFault();
        dropMuseum();
        if (concert != null) concert.stop();
        concert = null;
        chase = nobody;
    }

    /** Mission n now, round where she is (the desktop stand). */
    void standMission(int n) {
        mission.round = n - 1;
        begin(runner.x, runner.z);
    }

    /** For the desktop stand: her at the wheel at (x, z), facing so: the pickup she drives moved there, or a duty pickup put there. */
    // ---- the island's yacht: at the helm ----

    /** A frame at the helm: the yacht as the thumb on the wheel has it; aground, a jolt in the hand. */
    private void sail(float dt, Pickup p, boolean go, float wheel) {
        p.drive(dt, go, wheel, brakeIn, false, city, cars, walkers);
        if (p.bumped) {
            host.sound(Synth.WOOD, 0.7f, 0.6f);
            host.buzz(50);
        }
        p.seat(seatAt);
        runner.aboard = true;
        runner.boatLow = p.mast;
        runner.ride(dt, city, p.x, p.y, p.z, p.heading, p.speed, seatAt[0], seatAt[1], seatAt[2], p.steer);
    }

    /**
     * Out of the yacht: onto the pier, if it lies by it; onto the sand, if it is by the shore;
     * else over the side into the water, and she swims. It stays where it is.
     */
    private void ashore(Pickup p) {
        float c = (float) Math.cos(p.heading), s = (float) Math.sin(p.heading);
        float bx = 0f, bz = 0f, by = City.WATER;
        boolean found = false;
        for (int e = -1; e <= 1 && !found; e += 2)
            for (float off = 0.6f; off <= 2.8f && !found; off += 0.55f) {
                float ax = e * (Island.BEAM + off);
                float qx = p.x + c * ax + s * Pickup.HELM_Z, qz = p.z - s * ax + c * Pickup.HELM_Z;
                if (Island.onDeck(qx, qz, 0.35f)) {
                    bx = qx;
                    bz = qz;
                    by = Island.DECK;
                    found = true;
                } else if (city.ground(qx, qz) > City.WATER + 0.05f) {
                    bx = qx;
                    bz = qz;
                    by = city.ground(qx, qz);
                    found = true;
                }
            }
        if (!found) {
            // over the side, the left, into the water
            float ax = -(Island.BEAM + 0.9f);
            bx = p.x + c * ax + s * Pickup.HELM_Z;
            bz = p.z - s * ax + c * Pickup.HELM_Z;
        }
        runner.getOut(bx, by, bz, p.heading);
        host.sound(found ? Synth.WOOD : Synth.SPLASH, 0.4f, found ? 1.2f : 0.9f);
        doorArmed = false;
        runner.recenter();
        buttonHeld = true;
    }

    /** For the desktop stand: the island's yacht put at (x, z), headed so, her at its helm. */
    boolean standBoatAt(float x, float z, float heading) {
        Pickup b = duty.boat();
        if (b == null) return false;
        if (driving == b) getOut();
        b.putAt(x, z, heading);
        // put down in the town's canal: its mast already laid, as it would be coming in from the sea
        b.mast = Canal.mastDown(x, z) ? 1f : 0f;
        return standBoat();
    }

    /** For the desktop stand: her at the helm of the island's yacht, wherever it is. */
    boolean standBoat() {
        Pickup b = duty.boat();
        if (b == null) return false;
        if (driving != b) {
            getOut();
            getIn(b);
        }
        drive(0f);
        runner.recenter();
        return true;
    }

    void standDrive(float x, float z, float heading) {
        Pickup p = driving;
        if (p == null) {
            p = new Pickup(x, z, heading, 0x5747L);
            duty.all.add(p);
        }
        p.x = x;
        p.z = z;
        p.heading = heading;
        p.speed = 0f;
        p.y = city.ground(x, z);
        if (driving == null) getIn(p);
        drive(0f);
        runner.recenter();
    }

    /** The opening from its start (the desktop stand). */
    void startOpening() {
        opening = new Opening(host, city);
        opening.hour = hour = storyHour();
        setClocks();
    }

    void resize(int screenW, int screenH) {
        h = Math.max(1, Math.round(W * (float) screenH / Math.max(1, screenW)));
    }

    /** A touch by the one finger (the desktop stand's scenes): the finger numbered 0. */
    void touch(int type, float x, float y) {
        touch(type, 0, x, y);
    }

    // ---- the fingers: each down is the stick's, the eye's, or a button's till it is lifted ----
    static final int NOBODY = 0, STICK = 1, LOOK = 2, BUTTONED = 3, WHEEL_FINGER = 4, GAS_FINGER = 5, BRAKE_FINGER = 6;
    private static final int FINGERS = 10;
    private final int[] role = new int[FINGERS];
    private final float[] fingerX = new float[FINGERS], fingerY = new float[FINGERS], fingerAt = new float[FINGERS],
            fingerMoved = new float[FINGERS], flickY = new float[FINGERS], flickAt = new float[FINGERS];
    private final boolean[] flicked = new boolean[FINGERS];
    // the stick: where its middle is (it comes down where the thumb does, and follows it out past
    // its rim), and where the thumb is; how far out its rim is, frame pixels
    static final float STICK_R = 34f, KNOB = 15f;
    private float stickCX, stickCY, stickTX, stickTY;
    private int stickFinger = -1;
    // a tap on the eye's side, and a flick there
    static final float TAP_S = 0.22f, TAP_PX = 14f, FLICK_PX = 26f, FLICK_S = 0.16f;
    // a button just pressed, lit a moment: which, and when
    private int pressedButton = -1;
    private float pressedAt = -9f;

    void touch(int type, int id, float x, float y) {
        if (trials != null) {
            // the trials' screen over everything: a row picked, or shut with the way back
            if (type == BACK) trials.closed = true;
            else if (type == DOWN) {
                int p = trials.touch(x, y);
                if (p > 0) trialWanted = p;
                else if (p == Trials.LEAVE) trialWanted = -1;
                else if (p == Trials.SHUT) trials.closed = true;
            }
            if (trials.closed) {
                trials = null;
                host.sound(Synth.TOCK, 0.25f, 0.9f);
            }
            return;
        }
        if (type == DOWN && x > W - 46 && y > h - 26) {
            // the version in the corner: a run of touches on it opens the trials (the touches
            // before the last go on to whatever is under them)
            if (wall - cornerLast > CORNER_GAP) cornerTaps = 0;
            cornerTaps++;
            cornerLast = wall;
            if (cornerTaps >= CORNER_TAPS) {
                cornerTaps = 0;
                openTrials();
                return;
            }
        }
        fingered(type, id, x, y);
        // the leading finger lifted while something over the frame had it (a screen that came on
        // under it): lifted all the same, or every finger after it would be taken for a second one
        if (type == UP && id == leadFinger) {
            leadFinger = -1;
            buttonHeld = false;
            if (classicDown) {
                classicDown = false;
                runner.touch(UP, x, y);
            }
        }
    }

    private void fingered(int type, int id, float x, float y) {
        // the feast being shown: a touch cuts it short, the eye easing back to her
        if (feastT >= 0f && type == DOWN) {
            feastT = Math.max(feastT, Feast.ORBIT_S - Feast.EASE);
            return;
        }
        // the green brum's book open over everything: its leaves turned by the first finger;
        // the way back, or its cross, shuts it
        if (book != null) {
            if (type == BACK) book.closed = true;
            else if (id == 0 && (type == DOWN || type == UP)) book.touch(type, x, y, W, h);
            if (book.closed) {
                book = null;
                letGo();
                host.sound(Synth.TOCK, 0.25f, 0.9f);
            }
            return;
        }
        // a puzzle from home's list won: one more of the same, or out to the list (the way back too)
        if (encore != null) {
            int e = type == BACK ? Encore.HOME : type == DOWN && id == 0 ? encore.touch(x, y) : Encore.NONE;
            if (e == Encore.AGAIN) encoreAgain();
            else if (e == Encore.HOME) encoreHome();
            return;
        }
        // the draughts: the fingers are the board's; the way back, or its key, gets her up from it
        if (tableOn) {
            if (type == BACK) table.left = true;
            else if (type == DOWN && id == 0) table.touch(x, y, W, h);
            return;
        }
        // the crates coming down or going up, seen from on high: nothing to touch till it is done
        if (show != null && type != LEFT && type != BACK) return;
        // the charge carried to the heap and set, seen from up over the pass: nothing to touch till the blast
        if (rescue != null && blastHeld() && type != LEFT && type != BACK) return;
        if (museum != null && museum.scene() && type != LEFT && type != BACK) return;
        // the stock from above: the fingers are its; the way back leaves it
        if (crates != null) {
            if (type == BACK) crates.left = true;
            else if (id == 0 && (type == DOWN || type == MOVE || type == UP)) crates.touch(type, x, y, host);
            return;
        }
        // the arcade's machine played: the fingers are its; the way back, or its way out, steps back from it
        if (machine.on() && indoors != null && indoors.arcade && dispatch == null && !paused) {
            boolean out = type == BACK;
            if (!out && id == 0 && (type == DOWN || type == MOVE || type == UP)) out = machine.touch(type, x, y, W, h, guestR);
            if (out) {
                machine.leave();
                frontArmed = false;
                host.sound(Synth.TV_OFF, 0.35f, 1f);
                host.buzz(20);
                letGo();
            }
            return;
        }
        // on the way up to the dominoes: only the way past it, or the pause
        if (invite != null && dispatch == null && !paused && type != LEFT) {
            if (type == BACK || type == DOWN && id == 0 && Rink.onSkip(x, y, W)) {
                host.sound(Synth.TOCK, 0.3f, 1.1f);
                host.buzz(20);
                upToTable();
            } else if (type == DOWN && onButton(x, y, pauseX(), pauseY())) {
                paused = true;
                letGoAll();
            }
            return;
        }
        // at the line: the fingers are the match's; the way back, or the key past it, off the line
        if (dartsOn() && type != LEFT) {
            if (type == BACK || type == DOWN && id == 0 && Rink.onSkip(x, y, W)) {
                darts.stop();
                offOche();
                host.sound(Synth.TOCK, 0.3f, 1.1f);
                host.buzz(20);
                return;
            }
            if (type == DOWN && onButton(x, y, pauseX(), pauseY())) {
                paused = true;
                letGoAll();
                return;
            }
            if (id == 0 && (type == DOWN || type == MOVE || type == UP)) darts.touch(type, x, y);
            return;
        }
        // on the ice: the fingers are the game's; the way back, or the key in the corner, off the ice
        if (rinkOn() && type != LEFT) {
            if (type == BACK || type == DOWN && id == 0 && Rink.onKey(x, y, h)) {
                leaveIce();
                host.sound(Synth.TOCK, 0.3f, 0.9f);
                return;
            }
            // in the job, the game gone past: counted as played, the job done with it
            if (type == DOWN && id == 0 && rink != null && Rink.onSkip(x, y, W)) {
                rink.skip();
                offIce();
                host.sound(Synth.TOCK, 0.3f, 1.1f);
                host.buzz(20);
                return;
            }
            if (type == DOWN && onButton(x, y, pauseX(), pauseY())) {
                paused = true;
                letGoAll();
                return;
            }
            if (id == 0 && (type == DOWN || type == MOVE || type == UP)) rinkNow().touch(type, x, y);
            return;
        }
        // walked in at the vets' door with the puppy: hers again once the job is done
        if (puppy != null && puppy.entering() && type != LEFT && type != BACK) return;
        // the torch seen close: a touch lets it go
        if (torchShowT >= 0f && opening == null && dispatch == null && story == null) {
            if (type == DOWN) torchShown();
            return;
        }
        // the brum tying the rope: a touch sees it done
        if (tow != null && tow.tying() && type == DOWN && !paused && dispatch == null && story == null) {
            tow.skipTying();
            return;
        }
        // the navigator touched: folded or opened, wherever she is
        if (type == DOWN && !paused && onNav(x, y)) {
            navShut = !navShut;
            host.saveInt(SAVE_NAV, navShut ? 1 : 2);
            host.buzz(12);
            return;
        }
        // the word at the top touched: what to do now, on a page over everything
        if (type == DOWN && !paused && story == null && dispatch == null && onWord(x, y)) {
            openNow();
            return;
        }
        // the compass touched. Till the navigator is hers: where she is shown in numbers, or not.
        // With the navigator folded into it: a short touch opens the map, a long one (felt while
        // still held) shows or hides the numbers
        if (type == DOWN && !paused && onCompass(x, y)) {
            if (navGiven()) {
                compassFinger = id;
                compassDownAt = wall;
                compassLong = false;
            } else {
                coordsShown = !coordsShown;
                host.saveInt(SAVE_COORDS, coordsShown ? 1 : 0);
                host.buzz(12);
            }
            return;
        }
        if (id == compassFinger && type == MOVE) return;
        // Turbo held
        if (type == DOWN && turboShows() && onButton(x, y, pauseX(), turboY())) {
            turboFinger = id;
            host.buzz(15);
            return;
        }
        if (id == turboFinger && type == MOVE) return;
        if (id == turboFinger && type == UP) {
            turboFinger = -1;
            return;
        }
        if (id == compassFinger && type == UP) {
            compassFinger = -1;
            if (!compassLong && compassShows()) {
                navShut = false;
                host.saveInt(SAVE_NAV, 2);
                host.buzz(12);
            }
            return;
        }
        if (type == BACK) return;
        if (type == LEFT) {
            // the game left and come back to: paused, every finger let go
            if (opening == null && dispatch == null) paused = true;
            letGo();
            return;
        }
        if (id < 0 || id >= FINGERS) return;
        if (story != null) {
            // the story of the mission over everything: the first finger turns its page or closes it
            if (id == 0 || type == DOWN) story.touch(type, x, y);
            if (story.closed) {
                story = null;
                letGo();
            }
            return;
        }
        if (concert != null && concert.panelOpen) {
            // the panel over everything: a finger down turns a piece or throws the switch
            if (type == DOWN) concert.panel.touch(x, y, host);
            return;
        }
        if (solo != null) {
            if (type == DOWN) solo.touch(x, y, host);
            return;
        }
        if (faultWires() != null) {
            faultWires().touch(type, x, y, host);
            return;
        }
        if (chuteSolo != null) {
            if (type == BACK) chuteSolo.left = true;
            else if (type == DOWN && id == 0) chuteSolo.touch(x, y, host);
            return;
        }
        if (bolts != null) {
            if (type == BACK) bolts.left = true;
            else if (id == 0) bolts.touch(type, x, y, host);
            return;
        }
        if (chuteOn()) {
            if (type == DOWN) arcade.chute.touch(x, y, host);
            return;
        }
        if (opening != null) {
            if (type == DOWN) opening.skip();
            return;
        }
        if (dispatch != null) {
            if (type == DOWN && dispatch.onHelp(x, y)) {
                openStory(dispatch.storyKind());
                return;
            }
            if (type == DOWN && dispatch.listAt(x, y)) {
                // the list on the screen after the key
                int[] p = listChoice("list");
                dispatch.then(keptLines, p);
                return;
            }
            if (type == DOWN && dispatch.leaveAt(x, y)) {
                // out of her head with nothing picked: up from the sofa, the town hers
                standAfter = true;
                return;
            }
            if (type == DOWN && dispatch.choosing()) {
                int c = dispatch.pickAt(x, y);
                if (c == Dispatch.STORIES) {
                    dispatch.then(storiesChoice(), storyPicks);
                } else if (c == Dispatch.TO_LIST) {
                    int[] p = listChoice("list");
                    dispatch.then(keptLines, p);
                } else if (c == Dispatch.SOLO) {
                    // the panel on its own: it opens once the walls have drawn back
                    soloNext = true;
                } else if (c == Dispatch.CHUTE) {
                    // the coin chute on its own: made meanwhile, over the room once the walls have drawn back
                    chuteNext = true;
                    if (chuteMaker == null && chuteMade == null) makeChute();
                } else if (c == Dispatch.BOX) {
                    // a box on its own: a new lid over the room once the walls have drawn back; made meanwhile
                    boxNext = true;
                    makeBox();
                } else if (c == Dispatch.DRAUGHTS) {
                    // the draughts: the board over the room once the walls have drawn back
                    tableNext = DRAUGHTS;
                } else if (c == Dispatch.DOMINOES) {
                    tableNext = DOMINOES;
                } else if (c == Dispatch.CHESS) {
                    tableNext = CHESS;
                } else if (c == Dispatch.GAMES) {
                    dispatch.then(gamesChoice(), storyPicks);
                } else if (c == Dispatch.STOCK) {
                    // the stock on its own: a new floor over the room once the walls have drawn back
                    stockNext = true;
                } else if (c >= Dispatch.JUMP && c < Dispatch.JUMP + JUMPS.length) {
                    // the time machine set: there once the walls have drawn back, out of its cube
                    jumpNext = c - Dispatch.JUMP;
                } else if (c == Dispatch.WALK) {
                    // a walk: out of her head with nothing picked, the town hers
                    standAfter = true;
                } else if (c == Dispatch.FLIGHT) {
                    // a flight: at the controls on home's roof once the walls have drawn back
                    flightNext = true;
                } else if (c == Dispatch.DRIVETEST) {
                    // the drive test: its briefing the first time; on the scooter by home's door once the walls have drawn back
                    testNext = true;
                    if (!testWon) dispatch.then(Lang.lines("drivetest.brief", 0, null)).story(TEST_STORY);
                } else if (c == Dispatch.YARD) {
                    // the containers, no way to go: at the crane once the walls have drawn back
                    yardNext = true;
                } else if (c == Dispatch.HOCKEY) {
                    // a game on the rink: in its hall, on the ice, once the walls have drawn back
                    hockeyNext = true;
                } else if (c > 0 && c < Dispatch.REST) {
                    chooseMission(c);
                    dispatch.then(briefing()).story(kindOf(mission.round)).pictures(pages(kindOf(mission.round)));
                } else if (c == 0 && free) {
                    // on to the next: a kind not yet won first, while there is one; then in turn.
                    // Lost, the same again, from where it began
                    again = lost;
                    if (lost && !startHome) runner.put(startX, City.WALK_TOP, startZ, runner.heading);
                    begin(runner.x, runner.z);
                    overFor = 0f;
                    caughtSeen = 0;
                    nextSlot = 0;
                    struckSeen = 0;
                    dispatch.then(briefing()).story(kindOf(mission.round)).pictures(pages(kindOf(mission.round)));
                    again = false;
                }
            } else if (type == DOWN) dispatch.touch();
            return;
        }
        if (piloting()) {
            pilotTouch(type, id, x, y);
            return;
        }
        if (craning) {
            craneTouch(type, id, x, y);
            return;
        }
        if (driving != null) {
            leadFinger = -1;
            carTouch(type, id, x, y);
            return;
        }
        if (aboard()) {
            // a passenger: the pause as ever, nothing else to do but look
            if (type == DOWN && paused) {
                if (!pauseRow(x, y)) paused = false;
            } else if (type == DOWN && onButton(x, y, pauseX(), pauseY())) paused = true;
            leadFinger = -1;
            return;
        }
        if (inChair()) {
            // in her chair in the hall: the pause as ever; anywhere else she gets up (not on the
            // job, where the music is heard to its end)
            if (type == DOWN && paused) {
                if (!pauseRow(x, y)) paused = false;
            } else if (type == DOWN && onButton(x, y, pauseX(), pauseY())) {
                paused = true;
            } else if (type == DOWN && hall().open) offChair();
            leadFinger = -1;
            return;
        }
        if (seated()) {
            // sitting: the pause as ever, its rows under it; anywhere else, she gets up
            if (type == DOWN && paused) {
                if (!pauseRow(x, y)) paused = false;
            } else if (type == DOWN && onButton(x, y, pauseX(), pauseY())) {
                paused = true;
            } else if (type == DOWN && sofaAsked) standUp();
            leadFinger = -1;
            return;
        }
        if (Runner.classic) {
            // the first finger down leads; any other only presses what is under it
            if (type == DOWN) {
                if (leadFinger < 0) {
                    leadFinger = id;
                    classicTouch(DOWN, x, y);
                } else otherFinger(x, y);
            } else if (id == leadFinger) {
                classicTouch(type, x, y);
                if (type == UP) leadFinger = -1;
            }
            return;
        }
        if (type == DOWN) down(id, x, y);
        else if (type == MOVE) moved(id, x, y);
        else if (type == UP) lifted(id, x, y);
    }

    private void down(int id, float x, float y) {
        role[id] = BUTTONED;
        fingerX[id] = x;
        fingerY[id] = y;
        fingerAt[id] = time;
        fingerMoved[id] = 0f;
        flickY[id] = y;
        flickAt[id] = time;
        flicked[id] = false;
        // paused: the way to play changed, or a touch anywhere plays on
        if (paused) {
            if (onToggle(x, y)) toggle();
            else if (!pauseRow(x, y)) paused = false;
            role[id] = NOBODY;
            return;
        }
        if (onButton(x, y, pauseX(), pauseY())) {
            paused = true;
            letGoAll();
            return;
        }
        // a sign: she goes where it says by herself
        int sgn = signHere(x, y);
        if (sgn >= 0) {
            errand(sgn);
            return;
        }
        errand = NO_ERRAND;
        boardShow = false;
        if (liftOffer && onLiftButton(x, y)) {
            liftPressed = true;
            return;
        }
        // her own buttons, under the right thumb
        int b = footButton(x, y);
        if (b >= 0) {
            press(b);
            return;
        }
        if (x < W * 0.5f && stickFinger < 0) {
            role[id] = STICK;
            stickFinger = id;
            // never so near the edge that the stick has no room to be pushed that way
            stickCX = Math.max(STICK_R + 4f, Math.min(W * 0.5f - STICK_R * 0.5f, x));
            stickCY = Math.max(h * 0.3f, Math.min(h - STICK_R - 6f, y));
            stickTX = x;
            stickTY = y;
            runner.stick((x - stickCX) / STICK_R, (y - stickCY) / STICK_R, true);
            return;
        }
        role[id] = LOOK;
    }

    private void moved(int id, float x, float y) {
        float dx = x - fingerX[id], dy = y - fingerY[id];
        fingerMoved[id] += Math.abs(dx) + Math.abs(dy);
        switch (role[id]) {
            case STICK: {
                stickTX = x;
                stickTY = y;
                // past its rim, the stick's middle follows the thumb out
                float ox = x - stickCX, oy = y - stickCY, m = (float) Math.sqrt(ox * ox + oy * oy);
                if (m > STICK_R) {
                    stickCX = x - ox / m * STICK_R;
                    stickCY = y - oy / m * STICK_R;
                }
                runner.stick((x - stickCX) / STICK_R, (y - stickCY) / STICK_R, true);
                break;
            }
            case LOOK:
                runner.look(dx);
                // a flick up or down on the eye's side: a jump, a slide
                if (flicked[id]) {
                    if (Math.abs(y - flickY[id]) < 3f) flicked[id] = false;
                    flickY[id] = y;
                    flickAt[id] = time;
                } else if (time - flickAt[id] > FLICK_S) {
                    flickY[id] = y;
                    flickAt[id] = time;
                } else if (flickY[id] - y > FLICK_PX && Math.abs(dx) < Math.abs(dy) * 2f + 2f) {
                    runner.jumpButton();
                    flicked[id] = true;
                    flickY[id] = y;
                } else if (y - flickY[id] > FLICK_PX && Math.abs(dx) < Math.abs(dy) * 2f + 2f) {
                    runner.slideButton();
                    flicked[id] = true;
                    flickY[id] = y;
                }
                break;
            default:
        }
        fingerX[id] = x;
        fingerY[id] = y;
    }

    private void lifted(int id, float x, float y) {
        switch (role[id]) {
            case STICK:
                runner.stick(0f, 0f, false);
                stickFinger = -1;
                break;
            case LOOK:
                if (time - fingerAt[id] < TAP_S && fingerMoved[id] < TAP_PX) runner.tap();
                break;
            default:
        }
        role[id] = NOBODY;
    }

    /** Every finger let go of at once: paused, in or out of a car. */
    private void letGoAll() {
        for (int i = 0; i < FINGERS; i++) role[i] = NOBODY;
        stickFinger = -1;
        runner.stick(0f, 0f, false);
        wheelFinger = -1;
    }

    /**
     * Whatever the fingers were doing, forgotten, those still on the glass heard no more till they
     * are lifted: when she gets into the pickup or out of it, goes into her head, is left. A finger
     * held running does not become the throttle.
     */
    private void letGo() {
        letGoAll();
        leftStick = rightStick = -1;
        wheelIn = brakeIn = 0f;
        if (classicDown) {
            runner.touch(UP, 0f, 0f);
            buttonHeld = true;
            classicDown = false;
        }
    }

    // ---- the way to play, chosen while paused: one finger or two thumbs ----
    /** Two thumbs, offered under the pause or not: for now not, one finger plays, the rest kept for later. */
    static final boolean TWO_THUMBS_OFFERED = false;
    static final float TOGGLE_HALF = 24f;

    float toggleX() {
        return W * 0.5f;
    }

    float toggleY() {
        return h * 0.46f + 86f;
    }

    private boolean onToggle(float x, float y) {
        if (!TWO_THUMBS_OFFERED) return false;
        float m = TOGGLE_HALF + 8f, dx = x - toggleX(), dy = y - toggleY();
        return dx * dx + dy * dy < m * m;
    }

    // ---- the navigator: a map in the corner up on the right, the way on it to the mission's mark ----
    final Nav nav = new Nav();
    static final String SAVE_NAV = "nav";
    private boolean navShut;
    private float navTime = -1f;
    private final float[] navDots = new float[48], testerAt = new float[3];
    /** For the desktop stand: the navigator out, whatever has been played. */
    boolean standNav;

    int navX() {
        return W - Nav.SIDE - 8;
    }

    static final int NAV_Y = 36;

    /** Whether (x, y) is on the navigator, open or folded. */
    private boolean onNav(float x, float y) {
        if (!navShows()) return false;
        if (navShut) return false;
        return x > navX() - 4 && y > NAV_Y - 4 && y < NAV_Y + Nav.TALL + 4;
    }

    /** Whether the navigator is out now: on the street, the eye not elsewhere. */
    private boolean navShows() {
        return navGiven() && indoors == null && dispatch == null && !craning && story == null && opening == null && solo == null;
    }

    /** Whether the navigator is hers: fitted at the laboratory (the trial on, or done once); the stand's own. */
    boolean navGiven() {
        return standNav || (kindsWon & (1 << 11)) != 0 || lab != null && lab.fitted();
    }

    /** The navigator, over the frame: the map and its strip, or folded. */
    private void navFlat(Px f) {
        float dt = navTime < 0f ? 0f : Math.max(0f, Math.min(0.1f, time - navTime));
        navTime = time;
        float x = driving != null ? driving.x : runner.x, z = driving != null ? driving.z : runner.z;
        float heading = driving != null ? driving.heading : runner.heading;
        nav.update(dt, x, z, aboard() || piloting(), heading);
        if (compassShows()) compassFlat(f);
        if (turboShows()) turboFlat(f);
        if (!navShows()) return;
        // folded, the navigator is the compass (drawn with the buttons)
        if (navShut) return;
        float speed = driving != null ? driving.speed : 0f;
        // the other brums trying theirs out: dots on it
        int dots = 0;
        if (lab != null && lab.step == Lab.TRIAL)
            for (int k = 0; k < Lab.testers(); k++) {
                Lab.tester(k, time, testerAt);
                navDots[dots * 2] = testerAt[0];
                navDots[dots * 2 + 1] = testerAt[1];
                dots++;
            }
        // the hot brums after her
        if (herd != null) dots += herd.dots(navDots, dots);
        nav.draw(f, navX(), NAV_Y, x, z, runner.eyeYaw, heading, speed, dt, navDots, dots);
        nav.strip(f, navX(), NAV_Y + Nav.SIDE);
        // the map open: where she is, in numbers, under it
        String at = coords();
        shadowed(f, at, W - 8 - PixelFont.width(at, 1), NAV_Y + Nav.TALL + 5, 1, Nav.TEXT, Nav.INK);
    }

    // ---- the compass: a button across from the pause, north on it. Till the navigator is hers,
    // touched, where she is in numbers under it (to tell a place by), touched again, not. Once it is
    // hers, the folded navigator is this compass: touched, the map opens; held, the numbers ----
    static final String SAVE_COORDS = "coords";
    private boolean coordsShown;

    // a finger held on the compass with the navigator folded into it: which, since when, and
    // whether it has been held long enough to have shown or hidden the numbers already
    static final float COMPASS_HOLD = 0.45f;
    private int compassFinger = -1;
    private float compassDownAt;
    private boolean compassLong;

    /**
     * Whether the compass is out: on the street, the eye not elsewhere, not paused; the navigator
     * not hers yet (and not at the controls), or hers and folded, the compass in its place.
     */
    private boolean compassShows() {
        if (indoors != null || dispatch != null || craning || paused || story != null || opening != null || solo != null) return false;
        return navGiven() ? navShut : !piloting();
    }

    /** A finger held on the folded navigator's compass: long enough, the numbers shown or hidden there and then. */
    private void compassHeld() {
        if (compassFinger < 0) return;
        if (!compassShows()) {
            compassFinger = -1;
            return;
        }
        if (compassLong || wall - compassDownAt < COMPASS_HOLD) return;
        compassLong = true;
        coordsShown = !coordsShown;
        host.saveInt(SAVE_COORDS, coordsShown ? 1 : 0);
        host.buzz(30);
    }

    /** Whether (x, y) is on the compass. */
    private boolean onCompass(float x, float y) {
        return compassShows() && onButton(x, y, compassX(), pauseY());
    }

    /** Where she is (or what she drives), in whole meters: across, along, how high. */
    private String coords() {
        float x = driving != null ? driving.x : runner.x, z = driving != null ? driving.z : runner.z;
        float y = driving != null ? driving.y : runner.y;
        return "X " + Math.round(x) + "  Z " + Math.round(z) + "  H " + Math.round(y);
    }

    /** Under the compass, touched: where she is, in numbers, its right edge under the button's. */
    private void compassFlat(Px f) {
        if (!coordsShown) return;
        String at = coords();
        shadowed(f, at, compassX() + PAUSE_HALF - PixelFont.width(at, 1), pauseY() + PAUSE_HALF + 8, 1, Nav.TEXT, Nav.INK);
    }

    // ---- the rings: a small button floating over her mallet, and one over the bed of a pickup she
    // stands by. Held, what it holds opens in a ring round it, the first straight up and the rest
    // on round clockwise; slid onto one, it is lit; lifted there, it is chosen. Lifted in the middle,
    // nothing. A hand that knows the way slides and lifts before the ring is drawn at all.
    // Her ring: her mallet, her screwdriver, her torch, and, while a thing of a bed is out, back to its bed.
    // A bed's ring: what the bed holds, as the job has it (see Kit) ----
    static final String SAVE_TOOL = "tool";

    // ---- the torch: in a dark room it is in her hand by itself, its light going out ahead of her,
    // a cone; out of the dark, the mallet again. The first time it is seen close, once: the eye
    // beside her, the click, the light ----
    static final String SAVE_TORCH = "torch.seen";
    // the light: how far it reaches, the cosine of half its cone, how dark the rest; without it, how far her glimmer goes
    static final float TORCH_REACH = 26f, TORCH_CONE = 0.9f, TORCH_DARK = 0.93f, GLIMMER = 2.6f, GLIMMER_DARK = 0.95f;
    // seen close: how long; when the click comes; the eye before her: so far ahead, so far to her right, so high; what it
    // looks at, her hand: so far ahead of her, so far to her right, so high
    static final float TORCH_SHOW = 2.4f, TORCH_CLICK = 0.75f, SHOW_AHEAD = 2.1f, SHOW_SIDE = 0.9f, SHOW_UP = 3f,
            SHOW_LOOK = 0.5f, SHOW_LOOK_SIDE = 0.3f, SHOW_LOOK_UP = 1.35f;
    private float torchShowT = -1f;
    private final float[] beam = new float[6], torchEye = new float[5];

    /** Whether the torch's light is on: in her hand, nothing of a bed instead, and (seen close) clicked on. */
    private boolean torchOn() {
        return toss.tool == Toss.TORCH && kit.held == Kit.NONE && toss.state == Toss.HELD && driving == null
                && (torchShowT < 0f || torchShowT >= TORCH_CLICK);
    }

    /** The dark room's one light: her torch's cone, or the glimmer round her. */
    private void torchLight(DrawList d) {
        Runner r = runner;
        if (torchOn()) {
            toss.torchAt(r, beam);
            d.spot[0] = beam[0];
            d.spot[1] = beam[1];
            d.spot[2] = beam[2];
            d.spot[3] = TORCH_REACH;
            d.spot[4] = TORCH_DARK;
            d.spot[5] = beam[3];
            d.spot[6] = beam[4];
            d.spot[7] = beam[5];
            d.spot[8] = TORCH_CONE;
        } else {
            d.spot[0] = r.x;
            d.spot[1] = r.y + 1.6f;
            d.spot[2] = r.z;
            d.spot[3] = GLIMMER;
            d.spot[4] = GLIMMER_DARK;
            d.spot[8] = 0f;
        }
    }

    /** The torch taken up for the first time in the dark: she stands, seen close from beside her. */
    private void torchShow() {
        host.saveInt(SAVE_TORCH, 1);
        torchShowT = 0f;
        errand = NO_ERRAND;
        runner.stopLead();
        letGo();
    }

    /** Seen close a frame on: she still, the eye beside her on her hand and the dark ahead; the click; then hers again. */
    private void torchStep(float dt) {
        if (torchShowT < 0f) return;
        float was = torchShowT;
        torchShowT += dt;
        if (was < TORCH_CLICK && torchShowT >= TORCH_CLICK) {
            host.sound(Synth.LATCH, 0.45f, 1.7f);
            host.buzz(25);
        }
        if (torchShowT >= TORCH_SHOW || indoors == null) {
            torchShown();
            return;
        }
        Runner r = runner;
        r.held = true;
        r.speed = 0f;
        float fx = (float) Math.sin(r.heading), fz = (float) Math.cos(r.heading), sx = fz, sz = -fx;
        torchEye[0] = r.x + fx * SHOW_AHEAD + sx * SHOW_SIDE;
        torchEye[1] = r.y + SHOW_UP;
        torchEye[2] = r.z + fz * SHOW_AHEAD + sz * SHOW_SIDE;
        float lx = r.x + fx * SHOW_LOOK + sx * SHOW_LOOK_SIDE - torchEye[0], lz = r.z + fz * SHOW_LOOK + sz * SHOW_LOOK_SIDE - torchEye[2];
        torchEye[3] = (float) Math.atan2(lx, lz);
        torchEye[4] = (float) Math.atan2(r.y + SHOW_LOOK_UP - torchEye[1], Math.sqrt(lx * lx + lz * lz));
        r.eyeAt(torchEye);
    }

    /** Seen close no more: hers again, the eye behind her. */
    private void torchShown() {
        torchShowT = -1f;
        runner.held = false;
        runner.recenter();
    }

    /** Whether the torch is wanted in her hand: in a dark room, on foot, her hands free, not yet there. */
    private boolean torchWanted() {
        return indoors != null && indoors.dark && toss.tool != Toss.TORCH && kit.held == Kit.NONE && torchShowT < 0f
                && driving == null && toss.state == Toss.HELD && dispatch == null && story == null && opening == null && !paused;
    }

    /** In a dark room: the torch in her hand by itself, its light on (seen close the first time). */
    private void roomTorch() {
        if (torchWanted()) takeTorch();
    }

    /** The torch in her hand, its light on (seen close, the first time in the dark). */
    private void takeTorch() {
        toss.tool = Toss.TORCH;
        host.saveInt(SAVE_TOOL, Toss.TORCH);
        host.sound(Synth.LATCH, 0.4f, 1.6f);
        host.buzz(15);
        if (host.loadInt(SAVE_TORCH) == 0) torchShow();
    }

    /** Whether she is in the tunnel through the island. */
    private boolean inTunnel() {
        return indoors == null && runner.room != null && runner.room == Island.tunnel();
    }

    /** In the tunnel through the island, dark as it is: the torch in her hand by itself, its light on. */
    private void tunnelTorch() {
        if (!inTunnel() || toss.tool == Toss.TORCH || kit.held != Kit.NONE || toss.state != Toss.HELD || driving != null) return;
        toss.tool = Toss.TORCH;
        host.sound(Synth.LATCH, 0.4f, 1.6f);
        host.buzz(15);
    }

    // ---- a pickup's bed: what the job wants out of it, taken by herself at its back. The charge is
    // in a box shut by four bolts (see Bolts): the first time, its lid over the frame; drawn, it opens ----
    /** The charge's box being opened, its lid over the frame; null if none is. */
    Bolts bolts;
    /** The box is one on its own, from home's list (not the call out's); how long it has been up. */
    private boolean boltsSolo, boxNext;
    private float boltsClock;
    /** How many boxes on their own opened so far (each one's seed, and the step: harder every so many). */
    static final String SAVE_BOXES = "boxes";
    static final int BOXES_A_STEP = 3;
    private Pickup boltsOf;
    /** Gone back from the box: not opened again till she has stepped away from the bed. */
    private boolean boltsLeft;

    /** At the back of a pickup's bed, on foot, her hands free: the charge the call out wants, the box first. */
    private void bedStep() {
        boolean charge = rescue != null && rescue.heapSaid && rescue.wanting();
        if (!charge || bolts != null) return;
        Pickup p = null;
        for (Pickup q : duty.all)
            if (q.truck() && behindBed(q)) p = q;
        if (p == null) {
            boltsLeft = false;
            return;
        }
        if (kit.held != Kit.NONE || driving != null || runner.inAir() || toss.state != Toss.HELD || dispatch != null || boltsLeft) return;
        if (kit.boxOpen != p) {
            bolts = new Bolts();
            boltsOf = p;
            errand = NO_ERRAND;
            runner.stopLead();
            letGo();
            host.sound(Synth.LATCH, 0.35f, 0.8f);
            return;
        }
        kit.take(Kit.CHARGE, p);
        host.sound(Synth.WOOD, 0.4f, 1.2f);
        host.buzz(15);
    }

    /**
     * For the desktop stand: step k of the box's way at the fewest (see Bolts.wayBolt) played by a
     * finger on the glass, a bolt drawn along its groove or the turntable touched; k below zero: back.
     * What stands so now.
     */
    String standBolts(int k) {
        if (bolts == null) return "no box open";
        float[] xy = new float[2];
        if (k < 0) {
            touch(BACK, 0, 0f, 0f);
        } else if (k < bolts.wayBolt.length) {
            int b = bolts.wayBolt[k];
            if (b < 0) {
                bolts.turnAt(xy);
                touch(DOWN, 0, xy[0], xy[1]);
                touch(UP, 0, xy[0], xy[1]);
            } else {
                bolts.boltAt(b, xy);
                float[] in = bolts.inward(b);
                int by = bolts.wayTo[k] - bolts.at[b];
                touch(DOWN, 0, xy[0], xy[1]);
                for (int q = 1; q <= Math.abs(by) * 4; q++) {
                    float f = Math.signum(by) * q / 4f;
                    touch(MOVE, 0, xy[0] + in[0] * f, xy[1] + in[1] * f);
                }
                touch(UP, 0, xy[0] + in[0] * by, xy[1] + in[1] * by);
            }
        }
        if (bolts == null) return "box shut";
        return String.format("bolts %d %d %d %d, disc %s, %d moves of %d at the fewest (%d turns)%s", bolts.at[0], bolts.at[1], bolts.at[2],
                bolts.at[3], bolts.across ? "across" : "up-down", bolts.moves, bolts.fewest, bolts.turns, bolts.free() ? ", free" : "");
    }

    /** For the desktop stand: a box on its own opened at once, as if picked on home's list. */
    void standBox() {
        if (encore != null) encoreClear();
        openBox();
    }

    /** Whether she stands behind pickup p's bed, at its back, near: not at its door getting out. */
    private boolean behindBed(Pickup p) {
        float fx = (float) Math.sin(p.heading), fz = (float) Math.cos(p.heading);
        float dx = runner.x - p.x, dz = runner.z - p.z;
        float along = dx * fx + dz * fz, across = dx * fz - dz * fx;
        return along < -2.1f && along > -4.6f && Math.abs(across) < 1.5f;
    }

    /** The box's lid over the frame a step on: opened, the charge in her hands; gone back from, shut. */
    private void boltsStep(float dt) {
        bolts.update(dt);
        if (boltsSolo) {
            boltsClock += dt;
            if (bolts.open()) {
                int moves = bolts.moves, fewest = bolts.fewest;
                host.saveInt(SAVE_BOXES, host.loadInt(SAVE_BOXES) + 1);
                // the next one made meanwhile, while the report is read
                makeBox();
                letGo();
                like(Dispatch.CRATES_LIKES, WIN_HEARTS / 2);
                saveLikes();
                encore = new Encore(Encore.BOX, Dispatch.boxed(moves, fewest, clockOf(boltsClock)));
            } else if (bolts.left) {
                bolts = null;
                boltsSolo = false;
                letGo();
                sofaChoice(null);
            }
            return;
        }
        if (bolts.open()) {
            kit.boxOpen = boltsOf;
            kit.take(Kit.CHARGE, boltsOf);
            host.sound(Synth.WOOD, 0.4f, 1.2f);
            bolts = null;
            letGo();
        } else if (bolts.left) {
            bolts = null;
            boltsLeft = true;
            letGo();
        }
    }

    // near so much to the tunnel, its dark is drawn (the dark is held to it: the day outside as it is)
    static final float TUNNEL_DARK_NEAR = 60f;

    /** The tunnel through the island dark within, if she is near it: lit only by her torch, or the glimmer round her. */
    private void tunnelDark(DrawList d) {
        Tunnel t = Island.tunnel();
        float s = t.along(runner.x, runner.z), c = t.across(runner.x, runner.z);
        if (s < -TUNNEL_DARK_NEAR || s > t.len + TUNNEL_DARK_NEAR || Math.abs(c) > TUNNEL_DARK_NEAR) return;
        torchLight(d);
        d.hold[0] = t.ex;
        d.hold[1] = t.y0;
        d.hold[2] = t.ez;
        d.hold[3] = t.len;
        d.hold[4] = t.ux;
        d.hold[5] = t.uz;
        d.hold[6] = Tunnel.HALF;
        d.hold[7] = t.y1 - t.y0;
    }

    /** Her hand back to the mallet once nothing about her wants anything else: the torch out of the dark. */
    private void toolsBack() {
        boolean dark = indoors != null && indoors.dark || inTunnel();
        if (toss.tool == Toss.TORCH && !dark || toss.tool == Toss.SCREWDRIVER) {
            toss.tool = Toss.MALLET;
            host.saveInt(SAVE_TOOL, Toss.MALLET);
        }
    }

    // a thing of a bed brought up to where it goes: held there so long, it is used as a tap would
    static final float KIT_STAND = 0.5f;
    private float kitStood;

    /** Whether the thing in her hands is where it goes: the charge at the heap. */
    private boolean kitReady() {
        if (kit.held == Kit.CHARGE) {
            chargeAt();
            return rescue != null && rescue.wanting() && rescue.fall.atFace(chargeAt[0], chargeAt[1]);
        }
        return false;
    }

    /** Where a charge in her hands is set: a step before her, on the ground. */
    private void chargeAt() {
        chargeAt[0] = runner.x + (float) Math.sin(runner.heading) * CHARGE_AHEAD;
        chargeAt[1] = runner.z + (float) Math.cos(runner.heading) * CHARGE_AHEAD;
    }

    static final float CHARGE_AHEAD = 1.1f;
    private final float[] chargeAt = new float[2];

    /** A tap with a thing of a bed in her hands (or brought up to its place): the charge set at the heap. */
    private void kitUse() {
        if (kit.held == Kit.CHARGE) {
            chargeAt();
            if (rescue != null && rescue.setCharge(chargeAt[0], city.ground(chargeAt[0], chargeAt[1]), chargeAt[1], runner.heading)) {
                // set against the heap, its fuse lit: it does not go back to the bed
                kit.held = Kit.NONE;
                kit.from = null;
                host.sound(Synth.LATCH, 0.5f, 0.9f);
                host.sound(Synth.WHOOSH, 0.3f, 2f);
                host.buzz(40);
            } else host.sound(Synth.TOCK, 0.3f, 0.6f);
        }
    }

    /** The compass, a button as the pause is, across from it on the right. */
    int compassX() {
        return W - pauseX();
    }

    /** The compass on the frame: a blank pane as the pause's, the needle over it turned to the north as the eye looks. */
    private void compassButton(DrawList d) {
        if (!compassShows()) return;
        // folded, with a way led on the map: the glass turquoise, as the way's line
        boolean led = navGiven() && nav.led();
        d.badge(compassX(), pauseY(), PAUSE_HALF, Badges.BLANK, 0.75f, coordsShown ? 0.25f : led ? 0.2f : 0f,
                led ? DrawList.TINT_TURQUOISE : DrawList.TINT_NONE);
        // the eye's turn, to within half round either way: the needle turned back by it points north
        float yaw = runner.eyeYaw % (2f * (float) Math.PI);
        if (yaw > Math.PI) yaw -= 2f * (float) Math.PI;
        if (yaw < -Math.PI) yaw += 2f * (float) Math.PI;
        d.badge(compassX(), pauseY(), PAUSE_HALF, Badges.NEEDLE, 0.95f, 0f, DrawList.TINT_NONE, yaw == 0f ? 1e-4f : yaw);
    }

    /** At the wheel, up on the left under the pause, out from under the thumb: how fast, in kilometers an hour. */
    private void speedFlat(Px f) {
        if (driving == null || dispatch != null || leapK > 0.3f) return;
        String v = String.valueOf(Math.round(Math.abs(driving.speed) * 3.6f));
        int ink = 0xFF232A4A, y = Math.round(pauseY() + PAUSE_HALF + 12f);
        shadowed(f, v, 12, y, 3, driving.speed > Pickup.VMAX * 0.8f ? 0xFFFFD45A : 0xFFF4E8D2, ink);
        shadowed(f, "KM/H", 14 + PixelFont.width(v, 3), y + 14, 1, 0xFFF4E8D2, ink);
    }

    /** Under the way-to-play button, paused: what it is now, in words. */
    private void toggleFlat(Px f) {
        String w = Lang.lines(Runner.classic ? "controls.one" : "controls.two", mission.round, null)[0];
        shadowed(f, w, Math.round(toggleX() - PixelFont.width(w, 1) * 0.5f), Math.round(toggleY() + TOGGLE_HALF + 6f), 1,
                0xFFF4E8D2, 0xFF232A4A);
    }

    /** One finger to two thumbs, or back; kept for the next game. */
    private void toggle() {
        Runner.classic = !Runner.classic;
        host.saveInt(SAVE_CONTROLS, Runner.classic ? 1 : 2);
        letGo();
        host.buzz(20);
    }

    // ---- at the wheel ----
    private boolean classicDown;

    /** The finger on the steering wheel (-1, none). */
    private int wheelFinger = -1;

    // ---- her own buttons, low on the right: jump, slide, the mallet ----
    static final int JUMP_BUTTON = 0, SLIDE_BUTTON = 1, MALLET_BUTTON = 2;
    static final float JUMP_HALF = 25f, SLIDE_HALF = 17f, MALLET_HALF = 20f;

    /** Whether her buttons are out: on foot, in the town or indoors, nothing taking her anywhere. */
    boolean footButtons() {
        return driving == null && swapT < 0f && !paused;
    }

    float buttonX(int b) {
        return b == JUMP_BUTTON ? W - 40f : b == SLIDE_BUTTON ? W - 36f : W - 98f;
    }

    float buttonY(int b) {
        return b == JUMP_BUTTON ? h - 62f : b == SLIDE_BUTTON ? h - 128f : h - 40f;
    }

    private float buttonHalf(int b) {
        return b == JUMP_BUTTON ? JUMP_HALF : b == SLIDE_BUTTON ? SLIDE_HALF : MALLET_HALF;
    }

    /** Her button under a finger at (x, y), a little wider than it is drawn; -1 if none. */
    private int footButton(float x, float y) {
        if (!footButtons()) return -1;
        int best = -1;
        float bd = 1e9f;
        for (int b = 0; b < 3; b++) {
            float m = buttonHalf(b) + 7f, dx = x - buttonX(b), dy = y - buttonY(b), dd = dx * dx + dy * dy;
            if (dd < m * m && dd < bd) {
                bd = dd;
                best = b;
            }
        }
        return best;
    }

    private void press(int b) {
        pressedButton = b;
        pressedAt = time;
        if (b == JUMP_BUTTON) runner.jumpButton();
        else if (b == SLIDE_BUTTON) runner.slideButton();
        else runner.tap();
    }

    /** The finger that leads, one finger to play: the first down, till it is lifted (-1: none). */
    private int leadFinger = -1;

    /**
     * Another finger down while the first leads: it presses what it comes down on, the pause, the
     * way out of the pickup, the button by a lift, a sign; on foot, on bare glass, the mallet.
     */
    private void otherFinger(float x, float y) {
        if (paused) return;
        if (onButton(x, y, pauseX(), pauseY())) {
            paused = true;
            letGo();
            return;
        }
        if (liftOffer && onLiftButton(x, y)) {
            liftPressed = true;
            return;
        }
        int sgn = signHere(x, y);
        if (sgn >= 0) {
            errand(sgn);
            return;
        }
        runner.tap();
    }

    /** One finger to play (the stand's bots play so too). */
    private void classicTouch(int type, float x, float y) {
        if (type == DOWN) classicDown = true;
        else if (type == UP) classicDown = false;
        // paused: the way to play changed, or a touch anywhere plays on, the finger the button's till it is lifted
        if (paused) {
            if (type == DOWN) {
                if (onToggle(x, y)) toggle();
                else if (!pauseRow(x, y)) paused = false;
                buttonHeld = true;
            }
            return;
        }
        if (type == DOWN && onButton(x, y, pauseX(), pauseY())) {
            paused = true;
            buttonHeld = true;
            runner.touch(UP, x, y);
            return;
        }
        // a sign: she goes where it says by herself
        if (type == DOWN) {
            int sgn = signHere(x, y);
            if (sgn >= 0) {
                errand(sgn);
                buttonHeld = true;
                return;
            }
        }
        if (type == DOWN) {
            errand = NO_ERRAND;
            boardShow = false;
        }
        // the button down by the lift on a roof: pressed, the finger is the button's till it is lifted
        if (type == DOWN && liftOffer && onLiftButton(x, y)) {
            liftPressed = true;
            buttonHeld = true;
            return;
        }
        if (buttonHeld) {
            if (type == UP) buttonHeld = false;
            return;
        }
        runner.touch(type, x, y);
    }

    /** Paused: the game stands still, the buttons say how to play on. */
    boolean paused;

    void update(float dt) {
        wall += dt;
        compassHeld();
        // the leap in the drive test: the world slowed while the moon is behind her; the eye eased aside
        boolean leap = leaping();
        leapK += ((leap ? 1f : 0f) - leapK) * Math.min(1f, dt * (leap ? 6f : 3f));
        dt *= 1f - (1f - LEAP_SLOW) * leapK;
        if (trials != null) {
            trials.update(dt);
            return;
        }
        // the hour moves on with the story, only where the street is not seen: indoors, or in the dark
        if (!hourHeld && (indoors != null || dawn > 0f)) {
            hour = storyHour();
            setClocks();
        }
        runClocks(dt);
        listen(dt);
        hearts.update(dt, W, h);
        if (opening == null && (whereKeptAgo += dt) > WHERE_KEPT_EVERY) keepWhere();
        if (likesDirty && (likesKeptAgo += dt) > LIKES_KEPT_EVERY) saveLikes();
        if (story != null) {
            // the town stands still while its page is read
            story.update(dt);
            return;
        }
        if (book != null) {
            // and while the book is
            book.update(dt);
            return;
        }
        if (stray != null && stray.open()) {
            // a light gone wrong between jobs, its box open: the panel over everything, the town still
            stray.update(dt, runner, true);
            if (stray.over()) strayMended();
            else if (!stray.open()) letGo();
            return;
        }
        if (fault != null && fault.open()) {
            fault.update(dt, runner, true);
            if (!fault.open()) letGo();
            return;
        }
        if (encore != null) {
            // a puzzle from home's list won: its board at rest under the report, the room still
            encore.update(dt);
            if (chuteSolo != null) chuteSolo.update(dt);
            else if (bolts != null) bolts.update(dt);
            else if (tableOn) table.update(dt);
            else if (crates != null) crates.update(dt);
            else if (solo != null) solo.update(dt);
            return;
        }
        if (bolts != null) {
            // the charge's box, its lid over everything; the call out's clock goes on
            boltsStep(dt);
            if (rescue != null) rescue.clock += dt;
            return;
        }
        if (tableOn) {
            // the draughts, over everything; the town stands still
            tableStep(dt);
            return;
        }
        if (chuteSolo != null) {
            // the coin chute from home's screen, over everything; the room stands still
            chuteStep(dt);
            return;
        }
        if (crates != null && crates.solo) {
            // the stock from home's screen, over everything; the room stands still
            stockStep(dt);
            return;
        }
        if (solo != null) {
            // the panel from home's screen, over everything; the room stands still
            solo.update(dt);
            soloClock += dt;
            if (solo.left) {
                solo = null;
                letGo();
                sofaChoice(null);
            } else if (solo.shut()) {
                letGo();
                int was = host.loadInt(SAVE_PANEL_BEST), now = Math.max(1, Math.round(soloClock * 10f));
                if (was <= 0 || now < was) host.saveInt(SAVE_PANEL_BEST, now);
                like(Dispatch.PANEL_LIKES, WIN_HEARTS / 2);
                saveLikes();
                encore = new Encore(Encore.PANEL, liked(Dispatch.timed(Dispatch.panelDone(clockOf(soloClock)), was / 10f, soloClock), Dispatch.PANEL_LIKES));
            }
            return;
        }
        if (paused && opening == null && dispatch == null) return;
        time += dt;
        // the puppy at her chest in both arms, on foot
        runner.cradling = puppy != null && puppy.held() && driving == null && puppy.step != Puppy.DONE;
        // a point kept as a screen came on: its disk waits for the screen to go
        if (dispatch != null && pointKeptAt > time - POINT_SHOWN) pointKeptAt = time;
        if (opening != null) {
            opening.update(dt);
            if (opening.done) {
                // out of the white into the street, and the room in her head closing round it, the
                // first mission on its screen
                opening = null;
                Frida.eyes = 1f;
        Frida.eyeSize = 1f;
        Frida.eyeHeat = 0f;
                whiteOut = WHITE_OUT;
                runner.update(0f, city, cars, walkers);      // the eye put behind her
                if (!free) dispatch = new Dispatch(host, briefing()).afterBlow().story(kindOf(mission.round)).pictures(pages(kindOf(mission.round)));
                letGo();
            }
            return;
        }
        if (dispatch != null) {
            // the street stands still while she is in her head
            whiteOut = Math.max(0f, whiteOut - dt);
            dispatch.update(dt);
            if (dispatch.done()) {
                // the walls drawn back: the street goes on (the next mission, after a report)
                dispatch = null;
                overFor = 0f;
                // the hot brums after her give her the moment she stood in her head
                if (herd != null) herd.hold();
                if (soloNext) {
                    soloNext = false;
                    openSolo();
                } else if (stockNext) {
                    stockNext = false;
                    openStock();
                } else if (boxNext) {
                    boxNext = false;
                    openBox();
                } else if (chuteNext) {
                    chuteNext = false;
                    openChute();
                } else if (tableNext >= 0) {
                    int k = tableNext;
                    tableNext = -1;
                    openTable(k, true);
                } else if (yardNext) {
                    yardNext = false;
                    startCrane(true);
                } else if (hockeyNext) {
                    hockeyNext = false;
                    openHockey();
                } else if (testNext) {
                    testNext = false;
                    openTest();
                } else if (flightNext) {
                    flightNext = false;
                    openFlight();
                } else if (jumpNext >= 0) {
                    jumpTo = jumpNext;
                    jumpNext = -1;
                    // in the circle, the lights come; then she is gone
                    beamT = 0f;
                    host.sound(Synth.HUM, 0.5f, 0.7f);
                    host.sound(Synth.CHIME, 0.5f, 1.2f);

                } else if (resultsOpen) resultsOpen = false;
                else if (standAfter) {
                    standAfter = false;
                    if (seated()) standUp();
                }
                else if (retryAfter) {
                    retryAfter = false;
                    retry();
                } else if (seated() && !free) standUp();
            }
            return;
        }
        if (!free && over() && (overFor += dt) > (concert != null ? AFTER_DUSK : BACK_TO_ROOM)) {
            forgetPoint();
            save();
            String[] said = report();
            boolean failed = failed();
            overFor = 0f;
            letGo();
            if (failed) {
                // lost: the report at once, wherever she is, and the same task again from where it
                // began, the same targets in the same places
                if (indoors != null) {
                    swapTo = TO_STREET;
                    swap();
                    swapT = -1f;
                }
                dispatch = new Dispatch(host, said).then(Dispatch.again(mission.round)).story(kindOf(mission.round));
                retryAfter = true;
                return;
            }
            // won: its time kept against the best; the report waits at home, on the sofa, and the
            // town is hers on the way there
            said = Dispatch.timed(said, record(mission.round, doneTime()), doneTime());
            // a story won before: played again, it leads on to nothing and leaves the world as it was
            boolean replay = replaying();
            int chained = chainedAfter();
            boolean fromCrane = port != null && craning;
            kindsWon |= 1 << kindOf(mission.round);
            host.saveInt(SAVE_KINDS, kindsWon);
            kindsSkipped &= ~(1 << kindOf(mission.round));
            host.saveInt(SAVE_SKIPPED, kindsSkipped);
            lost = false;
            free = true;
            folder = null;
            delivery = null;
            dropArrival();
            // the pass open, a pickup is down in the quarry past it: the tow at once, on one screen;
            // what the blast left lies in the pass a while yet
            boolean chainTow = rescue != null && !replay && !passed(6);
            if (rescue != null) debris = rescue;
            rescue = null;
            puppy = null;
            crowd = null;
            // the brum towed asks her to take his job: the light gone wrong, at once, on one screen
            boolean chainLight = tow != null && !passed(14);
            if (tow != null) towed = tow;
            tow = null;
            // the helicopter stays where the archive job left it; its second half begins at once,
            // at the archive's door, the report and the next on one screen
            boolean chain = archive != null && !replay;
            if (archive != null) parked = archive.copter;
            archive = null;
            if (mend != null) parked = mend.copter;
            putBackAside(mend != null);
            mend = null;
            port = null;
            lab = null;
            herd = null;
            cherry = null;
            dropArcade();
        dropRink();
            fault = null;
            dropMuseum();
            kit.putBack(city);
            bolts = null;
            settleIsland();
            saveCopter();
            // after the concert the dark has come down: she wakes at home, on her sofa, in the morning
            boolean slept = concert != null;
            if (concert != null) concert.stop();
            concert = null;
            city.extra = null;
            chase = nobody;
            waiting = said;
            wonAt = wall;
            if (chain) {
                waiting = null;
                chooseMission(9);
                chainPoint = true;
                dispatch = new Dispatch(host, said).then(briefing()).story(9).pictures(pages(9));
                return;
            }
            if (chained != 0) {
                // down from the crane first, to the foot of its tower: the hall is across the town
                if (fromCrane) leaveCrane();
                waiting = null;
                chooseMission(chained);
                chainPoint = true;
                dispatch = new Dispatch(host, said).then(briefing()).story(chained).pictures(pages(chained));
                return;
            }
            if (chainTow) {
                waiting = null;
                chooseMission(6);
                city.extra = debris;
                dispatch = new Dispatch(host, said).then(briefing()).story(6).pictures(pages(6));
                return;
            }
            if (chainLight) {
                waiting = null;
                chooseMission(14);
                chainPoint = true;
                dispatch = new Dispatch(host, said).then(briefing()).story(14).pictures(pages(14));
                return;
            }
            if (slept) {
                // no report: in the morning the screen has the next story on it at once
                waiting = null;
                wake();
            }
            return;
        }
        whiteOut = Math.max(0f, whiteOut - dt);
        dawn = Math.max(0f, dawn - dt);
        shake = Math.max(0f, shake - dt * SHAKE_DIES);
        if (!shutRead) {
            shutRead = true;
            Island.shut = shutByJobs();
            scars.load(host);
            Island.bridgeUp = Island.bridgeTo = Island.shut ? 1f : 0f;
            Island.bridgeStep(0f);
        }
        if (herd == null) wrecked(Island.shut);
        Island.bridgeTo = Island.shut ? 1f : 0f;
        if (Island.bridgeStep(dt)) {
            float gx = Island.spitX(Island.GAP_Z);
            city.forget(gx - 20f, Island.GAP_Z - 20f, gx + 20f, Island.GAP_Z + 20f);
        }
        // on a chase the eye goes up high over her, those after her seen; once she is safe of them, not
        runner.chaseWant = herd != null && !herd.over() && !herd.safe() && herd.coming() > 0 ? 1f : 0f;
        // straight to the place: through the air from the lighthouse, and anywhere indoors
        nav.air = herd != null && herd.step == Herd.LEAP || indoors != null;
        if (indoors == null) shore.update(dt, runner.x, runner.z);
        if (indoors == null) villagers.update(dt, driving != null ? driving.x : runner.x, driving != null ? driving.z : runner.z);
        if (indoors == null) Brumville.update(dt, driving != null ? driving.x : runner.x, driving != null ? driving.z : runner.z, villagers);
        if (stayed != null) {
            boolean in = indoors != null && indoors.concert;
            stayed.update(dt, in, indoors, runner);
            if (!in) {
                stayed.stop();
                stayed = null;
            }
        }
        listened(dt);
        stunts(dt);
        // the concert hall dark till its panel is mended
        if (indoors != null && indoors.concert) indoors.dark = concert != null && !concert.lit();
        // home's own pickup at its curb, once the delivery is won
        city.homePickup = passed(3);
        if (dutyOut()) duty.update(runner.x, runner.z, city, driving, herd == null, testWon || testing);
        else duty.clear();
        if (driving != null && roadT < 0f) roadCue();
        if (roadT >= 0f) roadStep(dt);
        else if (driving != null) drive(dt);
        if (feastT >= 0f && (feastT += dt) >= Feast.ORBIT_S) feastT = -1f;
        if (testing) testStep(dt);
        clubGate();
        towerStep(dt);
        lobby.update(dt, runner.x, runner.z);
        // the hot heads in the water: a hiss off it now and then
        if (herd != null && herd.wading > 0 && indoors == null) {
            hissDue -= dt;
            if (hissDue < 0f) {
                hissDue = HISS_EVERY;
                host.sound(Synth.WHOOSH, Math.min(0.45f, 0.12f + 0.05f * herd.wading), 1.9f);
            }
        }
        arcadeHall(dt);
        rinkHall(dt);
        storeHall(dt);
        tableHall(dt);
        violetWatch(dt);
        if (violetT >= 0f && (violetT += dt) > VIOLET_FROM + VIOLET_FOR) violetT = -1f;
        // the arcade's broken machine: its screen's hiss, louder the nearer she is
        if (arcade != null && arcade.step < Arcade.DONE && indoors != null && indoors.arcade) {
            float du = indoors.u(runner.x, runner.z) - Arcade.CU[Arcade.BROKEN], dv = indoors.v(runner.x, runner.z) - Arcade.CV[Arcade.BROKEN];
            float near = Math.max(0f, 1f - (float) Math.sqrt(du * du + dv * dv) / 7f);
            hissDue -= dt;
            if (hissDue < 0f && near > 0f) {
                hissDue = 0.11f;
                host.sound(Synth.SAND, 0.05f + 0.16f * near * near, 1.6f + 0.4f * (float) Math.random());
            }
        }
        if (Island.shut && free && herd == null && dispatch == null && !testing) islandBrums(dt);
        // the way out waiting: she gets out once the pickup stands
        if (exitWaiting && (driving == null || Math.abs(driving.speed) <= STOPPED)) {
            if (driving != null) getOut(false);
            exitWaiting = false;
        }
        // a pickup she leapt out of rolls on, slowing, till it stands where it stops
        if (rolling != null) {
            if (rolling == driving) rolling = null;
            else if (Math.abs(rolling.speed) < 0.05f) {
                rolling.speed = 0f;
                duty.settle(rolling);
                rolling = null;
            } else rolling.drive(dt, false, 0f, 0f, false, city, cars, walkers);
        }
        else if (aboard()) ride(dt);
        else if (piloting()) fly(dt);
        else if (craning) crane(dt);
        else {
            ladders(dt);
            doors(dt);
            errands(dt);
            getIn(dt);
            board(dt);
            toCrane();
        }
        if (!craning) quay.update(dt);
        copterHome();
        if (!piloting() && parked != null && archive == null && mend == null) parked.update(dt);
        // a beat of the arms (a flick, between frames): the air through them
        if (runner.beatsLeft() < beatsWere) host.sound(Synth.WHOOSH, 0.5f, 0.8f);
        // in the tunnel through the island: its floor, walls and roof hers
        if (indoors == null) runner.room = Island.tunnel().holds(runner.x, runner.y, runner.z) ? Island.tunnel() : null;
        if (swapT < 0f && driving == null && !seated() && !inChair() && !aboard() && !piloting() && !craning) runner.update(dt, city, cars, walkers);
        stairEye();
        if (swapT < 0f) rail(dt);
        lighthouseIn(dt);
        // into deep water: a splash, and she swims
        boolean swims = runner.swimming();
        if (swims && !swimSeen) host.sound(Synth.SPLASH, 0.8f, 1f);
        swimSeen = swims;
        beatsWere = runner.beatsLeft();
        int round = mission.round;
        // the warehouse's small door, once the glass has been brought to it: open to her on foot,
        // free or on the way to the cranes (see storeHall)
        if (storeOpen() && indoors == null && swapT < 0f && driving == null && storeDoor(dt)) {
            host.sound(Synth.DOOR, 0.45f, 1.0f);
            go(TO_STORE);
        }
        if (free) {
            chase = nobody;
            if (dispatch == null) strayStep(dt);
            // the arcade's job done once: its door is open to her, on foot
            if ((kindsWon & (1 << 15)) != 0 && indoors == null && swapT < 0f && driving == null && arcadeDoor(dt)) {
                host.sound(Synth.DOOR, 0.45f, 1.05f);
                go(TO_ARCADE);
            }
            // the archive, once its job is behind her: its door on the garden is open to her, on foot
            if (passed(8) && indoors == null && swapT < 0f && driving == null && archiveDoor(dt)) {
                host.sound(Synth.DOOR, 0.45f, 0.95f);
                go(TO_ARCHIVE);
            }
            // the rink, once the folder is behind her: its door is open to her, on foot
            if (rinkOpen() && indoors == null && swapT < 0f && driving == null && rinkDoor(dt)) {
                host.sound(Synth.DOOR, 0.45f, 1.1f);
                go(TO_RINK);
            }
            // the job at the concert hall done once: its middle door is open to her, on foot
            if ((kindsWon & (1 << 7)) != 0 && indoors == null && swapT < 0f && driving == null && concertDoor(dt)) {
                host.sound(Synth.DOOR, 0.45f, 0.9f);
                go(TO_CONCERT);
            }
        } else if (rink != null) {
            boolean in = indoors != null && indoors.rink;
            if (rink.step == Rink.GO && in) rink.step = Rink.INSIDE;
            if (rink.step == Rink.INSIDE && !in) rink.step = Rink.GO;
            // the job's clock runs out of the hall too (in it, see rinkHall)
            if (!in) rink.update(dt);
            // at the rink's door, on foot, she goes in
            if (!in && swapT < 0f && driving == null && rinkDoor(dt)) {
                host.sound(Synth.DOOR, 0.45f, 1.1f);
                go(TO_RINK);
            }
        } else if (arcade != null) {
            boolean in = indoors != null && indoors.arcade;
            int got = arcade.update(dt, in, indoors, runner);
            if (got == Arcade.OPENED) {
                // round behind the broken machine: its back cover comes open, the chute over the frame
                errand = NO_ERRAND;
                runner.stopLead();
                letGo();
                host.sound(Synth.LATCH, 0.5f, 1.2f);
                host.buzz(25);
            } else if (got == Arcade.CAME_ON) {
                // the token down into the counter: the cover shut, the machine on
                host.sound(Synth.LATCH, 0.45f, 1.0f);
                host.sound(Synth.CHIME, 0.45f, 1.1f);
                host.buzz(60);
            }
            // the token rolling down the chute, dropping into the counter
            if (arcade.step == Arcade.OPEN && arcade.chute.dropsNow(dt)) {
                host.sound(Synth.CLANG, 0.35f, 2.1f);
                host.sound(Synth.CHIME, 0.35f, 1.6f);
                host.buzz(40);
            }
            // at the chute she stands aside, out of the eye's way
            boolean atChute = in && arcade.step == Arcade.OPEN;
            if (atChute != arcadeHid) {
                runner.hidden = atChute;
                arcadeHid = atChute;
            }
            // at the arcade's door, on foot, she goes in
            if (!in && swapT < 0f && driving == null && arcadeDoor(dt)) {
                host.sound(Synth.DOOR, 0.45f, 1.05f);
                go(TO_ARCADE);
            }
        } else if (concert != null) {
            boolean in = indoors != null && indoors.concert;
            if (concert.update(dt, in, indoors, runner)) {
                // at the door to the wings: the panel opens over everything
                letGo();
                host.sound(Synth.LATCH, 0.5f, 1.3f);
                host.buzz(20);
            }
            if (concert.lit() && concert.litAt == concert.clock) {
                host.sound(Synth.CHIME, 0.4f, 0.9f);
                host.buzz(60);
            }
            // at the hall's middle door, on foot, she goes in
            if (!in && swapT < 0f && driving == null && concert.step == Concert.GO && concertDoor(dt)) {
                host.sound(Synth.DOOR, 0.45f, 0.9f);
                go(TO_CONCERT);
            }
        } else if (archive != null) {
            boolean wasHanding = archive.handing();
            int got = archive.update(dt, runner, indoors, host);
            if (archive.handing()) handOver(wasHanding);
            else if (wasHanding) runner.held = false;
            if (got == Archive.IN) {
                // in beside the pilot: the blades run up
                errand = NO_ERRAND;
                runner.stopLead();
                letGo();
                host.sound(Synth.WHOOSH, 0.5f, 0.6f);
            } else if (got == Archive.ENTER) {
                // in at the door on the garden, into the archive's foyer
                go(TO_ARCHIVE);
            } else if (got == Archive.CRACK) {
                host.sound(Synth.CLANG, 0.9f, 0.55f);
                host.sound(Synth.STONE, 0.7f, 0.7f);
                host.buzz(160);
            }
            if (got == Archive.OUT || got == Archive.CRACK && !archive.aboard()) {
                // out of the right-hand door, onto the garden
                Copter cp = archive.copter;
                cp.door(seatAt);
                runner.getOut(seatAt[0], city.ground(seatAt[0], seatAt[1]), seatAt[1], cp.heading);
                runner.recenter();
                runner.update(0f, city, cars, walkers);
                letGo();
            }
        } else if (mend != null) {
            mendStep(dt);
        } else if (lab != null) {
            labStep(dt);
        } else if (herd != null) {
            herdStep(dt);
        } else if (cherry != null) {
            cherryStep(dt);
        } else if (fault != null) {
            boolean was = fault.open();
            fault.update(dt, runner, driving == null && indoors == null);
            if (fault.open() && !was) {
                letGo();
                host.sound(Synth.LATCH, 0.5f, 1.3f);
                host.buzz(20);
            }
        } else if (museum != null) {
            museumStep(dt);
        } else if (port != null) {
            port.update(dt, craning, quay.solved);
        } else if (tow != null) {
            tow.update(dt, duty, truck(), runner, city, host);
        } else if (puppy != null) {
            boolean had = puppy.held(), was = puppy.entering();
            puppy.update(dt, driving, runner, host);
            if (puppy.held() && !had) host.sound(Synth.SPLASH, 0.5f, 1.6f);
            if (puppy.entering()) clinicStep(dt, !was);
            if (crowd != null) crowd.update(dt, runner.x, runner.z);
        } else if (rescue != null) {
            rescueStep(dt);
        } else if (delivery != null) {
            deliveryStep(dt);
        } else if (folder != null) {
            boolean had = folder.hers;
            folder.update(dt, runner, city, cars);
            if (folder.hers && !had) took();
            if (folder.hers && had) {
                // to the town hall with it, and in the secretariat from her hands into the clerk's
                boolean wasHanding = folder.handing(), wasGiven = folder.delivered();
                folder.back(dt, runner, indoors, host);
                if (folder.handing()) handOver(wasHanding);
                else if (wasHanding) runner.held = false;
                // in the clerk's hands: the dispatcher comes on, the job done, and home now
                if (folder.delivered() && !wasGiven) {
                    host.sound(Synth.CHIME, 0.6f, 1f);
                    dispatch = new Dispatch(host, Lang.lines("folder.done", mission.round, null));
                }
            }
            Chase n = folder.nearest();
            chase = n != null ? n : chase;
        } else {
            mission.update(dt, runner, city, cars);
            chase = mission.target(chase);
        }
        points();
        tunnelTorch();
        roomTorch();
        bedStep();
        toolsBack();
        torchStep(dt);
        debrisStep(dt);
        // in the collider hall the mallet is swung at the magnets there, never thrown
        toss.lent = indoors != null && indoors.collider;
        // a thing out of a pickup's bed in her hands: the tap is its, not the mallet's
        boolean tap = runner.tapped();
        if (kit.held != Kit.NONE && driving != null) kit.held = Kit.NONE;
        if (kit.held != Kit.NONE && tap) {
            kitUse();
            tap = false;
        }
        // or brought right up to where it goes and held there a moment: the same
        if (kit.held != Kit.NONE && driving == null && !runner.inAir() && runner.speed < 1.5f && kitReady()) {
            if ((kitStood += dt) > KIT_STAND) {
                kitStood = 0f;
                kitUse();
            }
        } else kitStood = 0f;
        toss.carrying = kit.held != Kit.NONE;
        toss.update(dt, runner, brums(), city, tap, hunt());
        frighten();
        int rode = riding();
        float rx0 = rode >= 0 ? cars.x[rode] : 0f, rz0 = rode >= 0 ? cars.z[rode] : 0f, rh0 = rode >= 0 ? cars.heading[rode] : 0f;
        cars.driven = driving;
        crew.update(dt, city, driving != null ? driving.x : runner.x, driving != null ? driving.z : runner.z, cars);
        cars.update(dt, runner, brums());
        if (rode >= 0) carried(rode, rx0, rz0, rh0, dt);
        else rideFor = 0f;
        walkers.update(dt, runner, chase, city);
        pets.update(dt, runner, walkers, city);
        int caught = mission.caught(), struck = 0;
        if (!hunt()) caught = 0;
        for (Chase g : brums()) struck += g.struck;
        if (round != mission.round) {
            caughtSeen = 0;
            nextSlot = 0;
            struckSeen = struck;
        }
        if (hunt() && mission.late && !lateSeen) host.buzz(300);
        lateSeen = hunt() && mission.late;
        if (hunt() && caught != caughtSeen) {
            caughtSeen = caught;
            host.buzz(caught == mission.brums.length ? 160 : 60);
        }
        if (struck != struckSeen) {
            if (struck > struckSeen) like(STRUCK_LIKES * (struck - struckSeen), STRUCK_HEARTS);
            struckSeen = struck;
            host.buzz(30);
        }
        fliers.update(dt, true);
        felled.update(dt, runner.x, runner.z, city);
        reparkFar();
        // the mend's scenes are shown from an eye of their own, whatever else has set one
        if (mend != null && mend.scene()) mendEye();
        else if (mend != null && boardShow && mend.step == Mend.BOARD) boardEye();
        if (puppy != null && puppy.entering()) clinicEye();
        if (museum != null && museum.scene()) museumEye(dt);
        if (tow != null && tow.tying()) towEye();
    }

    // the brum tying the rope, seen from beside both pickups: so far out across them, so far along, so high
    static final float TOW_EYE_OUT = 10f, TOW_EYE_ALONG = 9f, TOW_EYE_UP = 5f;
    private final float[] towAt = new float[4];

    /** The eye beside the two pickups while the brum ties them, out on the side she was on, looking down a little at them. */
    private void towEye() {
        tow.tyingMiddle(towAt);
        float tx = towAt[0], tz = towAt[1], ty = 1.1f;
        float sx = towAt[2], sz = towAt[3];
        // on the side of the line between them away from the quarry's north face, so that the face is behind them
        if (sz > 0f) {
            sx = -sx;
            sz = -sz;
        }
        // and a way along the line between them, so that both stand in the tall frame, one behind the other a little
        float ex = tx + sx * TOW_EYE_OUT + sz * TOW_EYE_ALONG, ez = tz + sz * TOW_EYE_OUT - sx * TOW_EYE_ALONG, ey = city.ground(tx, tz) + TOW_EYE_UP;
        float dx = tx - ex, dz = tz - ez;
        sceneEyeNow[0] = ex;
        sceneEyeNow[1] = ey;
        sceneEyeNow[2] = ez;
        sceneEyeNow[3] = (float) Math.atan2(dx, dz);
        sceneEyeNow[4] = (float) Math.atan2(ty - ey + city.ground(tx, tz), Math.sqrt(dx * dx + dz * dz));
        runner.eyeAt(sceneEyeNow);
    }

    /**
     * The folder in her hands: the dispatcher comes on to say it is safe now, and where it goes:
     * down off the roof, and to the town hall's secretariat.
     */
    private void took() {
        host.buzz(120);
        host.sound(Synth.LEATHER, 0.7f, 1.1f);
        host.sound(Synth.CHIME, 0.6f, 1f);
        dispatch = new Dispatch(host, Lang.lines("folder.safe", mission.round, null));
    }

    // ---- doors: in from the street (or the yard), or down from a roof, a place indoors; out again ----
    static final float SWAP = 0.3f;          // the dark coming down at a door, and lifting again
    static final int TO_HALL = 1, TO_CABIN = 2, TO_ROOF = 3, TO_STREET = 4, TO_YARD = 5, TO_HOME = 6, TO_CONCERT = 7, TO_SECRET = 8, TO_LOBBY = 9, TO_TOWER = 10,
            TO_COLLIDER = 11, TO_LOBBY_UP = 12, TO_OLD = 13, TO_ARCHIVE = 14, TO_STOCK = 15, TO_SHOW = 16, TO_JUMP = 17,
            TO_MACHINE = 18, TO_SECRET_BACK = 19, TO_ARCADE = 20, TO_RINK = 21, TO_STORE = 22, TO_STAIR_UP = 23, TO_STAIR_DOWN = 24, TO_DOMINO = 25;
    /** The place indoors she is in; null out of doors. */
    Indoors indoors;
    private float swapT = -1f;
    private int swapTo;
    private boolean liftArmed = true;
    private float liftWait;                  // how long she has stood at a door
    // near a door: so near; standing so long there, or coming at it, it takes her in;
    // running by faster than this, along the front, it does not
    static final float LIFT_NEAR = 1.7f, LIFT_STAND = 0.4f, LIFT_PAST = 5f;
    static final float OUT_STEP = 1.9f;
    /** Out of a door: how far behind her the eye must have open sky over it, and how far farther out she may be put for it. */
    static final float EXIT_EYE_BACK = 3f, EXIT_MOST = 6f;

    /**
     * How much farther out from a door than (x, z), the way (nx, nz), she is to stand so that nothing
     * low hangs over her or over the eye behind her (a porch's roof, a balcony): none if nothing does.
     */
    private float clearOut(float x, float z, float nx, float nz) {
        // as high as the eye may rise with a wall at her back (see Runner), and a little more
        float low = City.WALK_TOP + Runner.HIGH + Runner.RISE * 0.5f + 0.3f;
        for (float extra = 0f; extra <= EXIT_MOST; extra += 0.5f) {
            boolean open = true;
            for (float b = 0f; b <= EXIT_EYE_BACK && open; b += 0.5f) {
                float qx = x + nx * (extra - b), qz = z + nz * (extra - b);
                if (city.ceiling(qx, qz, City.WALK_TOP + 0.5f) < low) open = false;
            }
            if (open) return extra;
        }
        return EXIT_MOST;
    }      // out of a door, she stands so far past the place before it
    private final float[] liftNow = new float[11], houseNow = new float[8];
    private final float[] liftOf = new float[11], houseOf = new float[8], doorAt = new float[11];

    /**
     * The doors: at the door of a house with a lift, or the hut on its roof, coming to it or
     * standing at it, she goes in (not running by); indoors, the place has its say; between, a
     * moment of dark while one is swapped for the other.
     */
    private void doors(float dt) {
        Runner r = runner;
        boolean offered = liftOffer;
        liftOffer = false;
        if (swapT >= 0f) {
            float was = swapT;
            swapT += dt;
            if (was < SWAP && swapT >= SWAP) swap();
            if (swapT >= 2f * SWAP) swapT = -1f;
            return;
        }
        if (indoors != null && indoors.townHall) Rooms.townHallStep(indoors, dt, runner);
        if (indoors != null && indoors.home && sofa(dt)) return;
        if (indoors != null && indoors.concert && chair(dt)) return;
        if (indoors != null && indoors.timeRoom && machine(dt)) return;
        if (indoors != null && (indoors.oldFlat || indoors.secret) && stair()) return;
        if (indoors != null && indoors.secret && !r.inAir() && Rooms.atInner(indoors, r.x, r.z)
                && Math.cos(r.heading - indoors.heading(0f, 1f)) > 0.3f) {
            // through the inner door: the corridor to the time machine
            host.sound(Synth.DOOR, 0.4f, 1.3f);
            go(TO_MACHINE);
            return;
        }
        if (indoors != null) {
            int e = indoors.update(dt, r, host);
            if (e == Indoors.OUT_FRONT && indoors.timeRoom) go(TO_SECRET_BACK);
            else if (e == Indoors.UP) go(indoors.lobby ? TO_COLLIDER : indoors.collider ? TO_LOBBY_UP : TO_ROOF);
            else if ((e == Indoors.OUT_FRONT || e == Indoors.OUT_BACK) && indoors.home) {
                // out of home's door: no dark between, she only steps out
                swapTo = e == Indoors.OUT_FRONT ? TO_STREET : TO_YARD;
                swap();
            } else if (e == Indoors.OUT_FRONT) go(TO_STREET);
            else if (e == Indoors.OUT_BACK) go(TO_YARD);
            return;
        }
        if (r.inAir() || r.climbing() || r.throwing() >= 0f) return;
        float fx = (float) Math.sin(r.heading), fz = (float) Math.cos(r.heading);
        // on home's balcony up on the fifth storey, at its door, going to it: into the hall no one knows of
        if (driving == null && City.atSecretDoor(r.x, r.y, r.z) && fz > 0.3f) {
            host.sound(Synth.DOOR, 0.45f, 0.8f);
            go(TO_SECRET);
            return;
        }
        // on the island's top, at the lighthouse's door, going to it: in at a run, and up to its gallery
        if (driving == null && towerIn < 0f && Island.atDoor(r.x, r.y, r.z, r.heading)) {
            runInto();
            return;
        }
        // up on the mountain, at the laboratory's door, going to it: into its lobby
        if (driving == null && Mountain.atDoor(r.x, r.y, r.z) && fz > 0.3f) {
            host.sound(Synth.DOOR, 0.45f, 1.05f);
            go(TO_LOBBY);
            return;
        }
        // in a hunt the lifts are shut (the streets are hers to learn); the ways in are open
        boolean near = city.liftNear(r.x, r.z, r.y, 3f, liftNow, houseNow, liftsOpen());
        if (!near) {
            liftArmed = true;
            return;
        }
        if (!liftArmed) return;
        float[] l = liftNow;
        boolean street = r.y < 1f;
        float px = street ? l[0] : l[8], pz = street ? l[1] : l[9];
        float wx = street ? -l[2] : l[2], wz = street ? -l[3] : l[3];
        float dx = px - r.x, dz = pz - r.z;
        if (!street) {
            // on a roof the way down is taken by the button only: a lift run into by chance in the
            // race would cost the race
            if (dx * dx + dz * dz > LIFT_OFFER * LIFT_OFFER) {
                liftPressed = false;
                return;
            }
            liftOffer = true;
            if (!offered) liftPressed = false;
            if (!liftPressed) return;
            liftPressed = false;
            System.arraycopy(l, 0, liftOf, 0, 11);
            System.arraycopy(houseNow, 0, houseOf, 0, 8);
            host.sound(Synth.DOOR, 0.45f, 1f);
            go(TO_CABIN);
            return;
        }
        if (dx * dx + dz * dz > LIFT_NEAR * LIFT_NEAR) {
            liftWait = 0f;
            return;
        }
        // at the door: coming at it, or standing there a moment; running past, not
        boolean at = fx * wx + fz * wz > 0.3f && r.speed > 0.5f;
        liftWait = r.speed < 1.5f ? liftWait + dt : 0f;
        if (!(at && r.speed < LIFT_PAST || at && fx * wx + fz * wz > 0.7f || liftWait > LIFT_STAND)) return;
        liftWait = 0f;
        // home's doors, the front one on the street and the back one on the yard: into home's room
        if (City.home(houseNow[0], houseNow[1])) {
            liftArmed = false;
            if (driving != null) getOut();
            System.arraycopy(l, 0, liftOf, 0, 11);
            System.arraycopy(houseNow, 0, houseOf, 0, 8);
            host.sound(Synth.DOOR, 0.45f, 1f);
            // no dark between: home's rooms are there in the town, she only steps in
            swapTo = TO_HOME;
            swap();
            return;
        }
        // the old house's doors: into its flat, where a brum lives now
        if (City.oldHome(houseNow[0], houseNow[1])) {
            liftArmed = false;
            if (driving != null) getOut();
            System.arraycopy(l, 0, liftOf, 0, 11);
            System.arraycopy(houseNow, 0, houseOf, 0, 8);
            host.sound(Synth.DOOR, 0.45f, 1f);
            go(TO_OLD);
            return;
        }
        System.arraycopy(l, 0, liftOf, 0, 11);
        System.arraycopy(houseNow, 0, houseOf, 0, 8);
        host.sound(Synth.DOOR, 0.45f, 1f);
        go(TO_HALL);
    }

    // ---- the button for the lift down from a roof ----
    static final float LIFT_OFFER = 2.6f;    // so near the hut's door, the button is offered
    static final int BUTTON = 22;            // half its size, frame units
    /** Near the door of a lift's hut on a roof: the button for going down is shown. */
    boolean liftOffer;
    private boolean liftPressed, buttonHeld;

    // ---- the way out at the wheel: with the wheel drawn over it, a touch there may be the thumb
    // after the wheel, so it only asks to get out, and waits for the pickup to stand (touched
    // again, not); with the wheel clear of it, the player means it: out on the go, the pickup
    // rolling on by itself ----
    /** Slower than this, meters a second, the pickup stands. */
    static final float STOPPED = 0.4f;
    private boolean exitWaiting;
    /** The pickup she leapt out of on the go, rolling on, or null. */
    private Pickup rolling;

    /** Whether the steering wheel, where it is drawn now (held or at rest), reaches over the way out. */
    private boolean wheelOverExit() {
        float cx = wheelFinger >= 0 ? wheelDrawX(carCX) : wheelDrawX(WHEEL_REST_X);
        float cy = wheelFinger >= 0 ? wheelDrawY(carCY) : wheelDrawY(h - WHEEL_REST_UP);
        float dx = liftButtonX() - cx, dy = liftButtonY() - cy, reach = WHEEL_HALF + BUTTON + 4;
        return dx * dx + dy * dy < reach * reach;
    }

    /** Where the button's middle is: low in the frame, to the right, under the thumb. */
    int liftButtonX() {
        return W - 44;
    }

    int liftButtonY() {
        // on foot it sits over her own buttons; at the wheel, up out of the thumb's way
        return driving != null ? h - 196 : h - 190;
    }

    private boolean onLiftButton(float x, float y) {
        float m = BUTTON + 8;
        return Math.abs(x - liftButtonX()) < m && Math.abs(y - liftButtonY()) < m;
    }

    // the pause button, high on the left under the marks
    static final int PAUSE_HALF = 15;

    int pauseX() {
        return 24;
    }

    int pauseY() {
        return 68;
    }

    private boolean onButton(float x, float y, int cx, int cy) {
        float m = PAUSE_HALF + 6;
        return Math.abs(x - cx) < m && Math.abs(y - cy) < m;
    }

    /**
     * The buttons over the frame: pause (or play, paused, and a large play in the middle), and
     * the lift's by its hut on a roof, breathing, lit while pressed.
     */
    /** For the desktop stand: every button and sign there is, in a grid over the frame. */
    boolean showAll;
    int showFrom;

    private void buttons(DrawList d) {
        if (showAll) {
            d.badgeN = 0;
            for (int k = 0; k < DrawList.BADGE_MAX && k + showFrom < Badges.COUNT; k++)
                d.badge(W * (0.2f + 0.3f * (k % 3)), h * 0.18f + (k / 3) * 70f, 28f, k + showFrom, 1f, 0f);
            return;
        }
        if (paused) {
            d.badge(W * 0.5f, h * 0.46f, 40f, Badges.PLAY, 0.95f, 0.15f + 0.15f * (float) Math.sin(time * 3f));
            if (TWO_THUMBS_OFFERED)
                d.badge(toggleX(), toggleY(), TOGGLE_HALF, Runner.classic ? Badges.ONE_FINGER : Badges.TWO_THUMBS, 0.9f, 0f);
            d.badge(pauseX(), pauseY(), PAUSE_HALF, Badges.PLAY, 0.9f, 0f);
            return;
        }
        d.badge(pauseX(), pauseY(), PAUSE_HALF, Badges.PAUSE, 0.75f, 0f);
        pointBadge(d);
        compassButton(d);
        turboButton(d);
        if (piloting()) {
            sticks(d);
            return;
        }
        if (craning) {
            craneButtons(d);
            return;
        }
        // the drive up or down the mountain shown: no wheel, no way out, nothing to do but watch
        if (driving != null && roadT < 0f) {
            // the way out first, half seen, so the wheel's lines lie over it; waiting for the pickup to stand, aglow
            d.badge(liftButtonX(), liftButtonY(), BUTTON + 4, Badges.EXIT, exitWaiting ? 0.7f : 0.5f,
                    exitWaiting ? 0.55f + 0.4f * (float) Math.sin(time * 6f) : 0f);
            // the steering wheel by the thumb while it is down, turned as the pickup's is, in the
            // mission's colour, green while the throttle is on, coral while the brake is; a faint
            // wheel where it would go. No knob: the thumb covers it, and the wheel's turn says the same
            // drawn turned the way the pickup turns: the thumb right, its top to the right (the badge
            // turns the other way round for a positive angle, so the sign is taken off)
            float turn = -driving.steer * WHEEL_TURNS;
            // the leap against the moon: nothing over the picture; on her scooter the wheel is there
            // under the thumb but not drawn, the street seen whole
            if (leapK > 0.3f || driving.scooter) {
            } else if (wheelFinger >= 0) {
                float pull = pullAxis();
                int tint = pull > 0f ? DrawList.TINT_GREEN : pull < 0f ? DrawList.TINT_CORAL : ringTint();
                d.badge(wheelDrawX(carCX), wheelDrawY(carCY), WHEEL_HALF, Badges.STEER, WHEEL_SEEN, pull != 0f ? 0.6f : 0.1f, tint, turn);
            } else d.badge(wheelDrawX(WHEEL_REST_X), wheelDrawY(h - WHEEL_REST_UP), WHEEL_HALF, Badges.STEER, WHEEL_RESTING, 0f, ringTint(), turn);
        }
        if (footButtons() && !Runner.classic) {
            for (int b = 0; b < 3; b++) {
                float lit = b == pressedButton ? Math.max(0f, 1f - (time - pressedAt) / 0.3f) : 0f;
                int sign = b == JUMP_BUTTON ? Badges.UP : b == SLIDE_BUTTON ? Badges.DOWN : Badges.MALLET;
                // gliding, the jump is a beat of the arms: it says so while there are beats left
                if (b == JUMP_BUTTON && runner.gliding && runner.beatsLeft() > 0) lit = Math.max(lit, 0.25f);
                d.badge(buttonX(b), buttonY(b), buttonHalf(b), sign, 0.8f, lit);
            }
            // the stick: under the thumb while it is down; a faint one where the thumb would go
            if (stickFinger >= 0) {
                float ox = stickTX - stickCX, oy = stickTY - stickCY, m = (float) Math.sqrt(ox * ox + oy * oy);
                if (m > STICK_R) {
                    ox *= STICK_R / m;
                    oy *= STICK_R / m;
                }
                d.badge(stickCX, stickCY, STICK_R + 6f, Badges.BLANK, 0.55f, 0f);
                d.badge(stickCX + ox, stickCY + oy, KNOB, Badges.KNOB, 0.9f, runner.pushed() >= Runner.JOG_TO ? 0.6f : 0f);
            } else {
                d.badge(58f, h - 92f, STICK_R + 6f, Badges.BLANK, 0.22f, 0f);
                d.badge(58f, h - 92f, KNOB, Badges.KNOB, 0.3f, 0f);
            }
        }
        if (liftOffer) {
            float breathe = 0.5f + 0.5f * (float) Math.sin(time * 4f);
            d.badge(liftButtonX(), liftButtonY(), BUTTON + 4, Badges.LIFT, 1f, liftPressed ? 1f : 0.12f * breathe);
        }
    }

    /** Whether the lifts take her: not in a hunt, which is to be run in the streets. */
    boolean liftsOpen() {
        return !hunt();
    }

    // ---- signs at the ways in and up: over a lift's doors, a fire escape's foot, a ladder up a wall ----
    private final float[] marks = new float[6 * 64], markAt = new float[3];
    // the signs found this frame: on screen x, y, size, which, how much shown; and where in the
    // world, the way its wall faces, its kind
    private final float[] signs = new float[10 * 16];
    // the signs drawn last frame, to be touched: the same ten floats each
    private final float[] shown = new float[10 * DrawList.BADGE_MAX];
    private int shownN;
    static final float SIGN_FAR = 34f;       // seen no farther off than this
    /** How far the eye sees: the volcano from the town's shore. */
    static final float FAR = 2800f;

    /**
     * The signs where she can go in or up near her, those that face the eye: the lift's over its
     * doors and its hut's, a ladder's at the foot of a fire escape, an arrow up at a ladder from
     * one roof to the next; only those on her level (the street, or the roofs about her), the
     * nearest few, fading with distance, rocking a little.
     */
    private void signs(DrawList d) {
        Runner r = runner;
        int n = city.marks(r.x, r.z, SIGN_FAR, marks, 64), k = 0;
        for (int i = 0; i < n && k < 16; i++) {
            int o = i * 6;
            float x = marks[o], y = marks[o + 1], z = marks[o + 2], nx = marks[o + 3], nz = marks[o + 4];
            int kind = (int) marks[o + 5];
            if (!liftsOpen() && (kind == City.MARK_STREET_LIFT || kind == City.MARK_HUT || kind == City.MARK_DOOR && City.townHall(x, z))) continue;
            // on her level: a lift's or a fire escape's in the street while she is in the street; a
            // ladder's up, or a hut's, while she is up there near its foot
            float level = kind == City.MARK_WATER_LADDER ? City.WATER : kind == City.MARK_STREET_LIFT || kind == City.MARK_ESCAPE || kind == City.MARK_DOOR || kind == City.MARK_HOME ? City.WALK_TOP : marks[o + 1] - (kind == City.MARK_ROOF_LADDER ? 1.9f : City.HUT_HIGH + 0.8f);
            if (Math.abs(r.y - level) > 2.6f) continue;
            float ox = r.eyeX - x, oz = r.eyeZ - z;
            if (ox * nx + oz * nz <= 0.2f) continue;
            float dist = (float) Math.sqrt(ox * ox + oz * oz + (r.eyeY - y) * (r.eyeY - y));
            float shown = Math.min(1f, (SIGN_FAR - dist) / 10f) * Math.min(1f, Math.max(0f, (dist - 2.5f) / 3f));
            if (shown <= 0.02f) continue;
            float bob = 0.08f * (float) Math.sin(time * 2.2f + x * 0.7f + z * 0.3f);
            if (!d.project(x, y + bob, z, markAt) || markAt[2] < 1f) continue;
            if (markAt[0] < -20f || markAt[0] > W + 20f || markAt[1] < -20f || markAt[1] > h + 20f) continue;
            int s = k * 10;
            signs[s] = markAt[0];
            signs[s + 1] = markAt[1];
            signs[s + 2] = Math.max(7f, Math.min(18f, W * 1.6f * 0.75f / markAt[2]));
            signs[s + 3] = kind == City.MARK_ROOF_LADDER ? Badges.UP : kind == City.MARK_ESCAPE || kind == City.MARK_WATER_LADDER ? Badges.LADDER
                    : kind == City.MARK_DOOR ? Badges.ENTER : kind == City.MARK_HOME ? Badges.HOME : Badges.LIFT;
            signs[s + 4] = shown;
            signs[s + 5] = x;
            signs[s + 6] = z;
            signs[s + 7] = nx;
            signs[s + 8] = nz;
            signs[s + 9] = kind;
            k++;
        }
        // the duty pickups: the wheel over each, from any side (none while the crates come or go,
        // nor while she is out at the heap to set the charge)
        boolean noWheel = show != null || rescue != null && blastStage >= BLAST_TALK && blastStage <= BLAST_AFTER;
        for (int i = 0; i < duty.all.size() && k < 16 && !noWheel; i++) {
            Pickup p = duty.all.get(i);
            if (Math.abs(r.y - p.y) > 2.6f) continue;
            float ox = r.eyeX - p.x, oz = r.eyeZ - p.z;
            float dist = (float) Math.sqrt(ox * ox + oz * oz);
            float shown = Math.min(1f, (SIGN_FAR - dist) / 10f) * Math.min(1f, Math.max(0f, (dist - 2.5f) / 3f));
            if (shown <= 0.02f) continue;
            float bob = 0.08f * (float) Math.sin(time * 2.2f + p.x * 0.7f);
            if (!d.project(p.x, p.y + 2.7f + bob, p.z, markAt) || markAt[2] < 1f) continue;
            if (markAt[0] < -20f || markAt[0] > W + 20f || markAt[1] < -20f || markAt[1] > h + 20f) continue;
            int o = k * 10;
            signs[o] = markAt[0];
            signs[o + 1] = markAt[1];
            signs[o + 2] = Math.max(7f, Math.min(18f, W * 1.6f * 0.75f / markAt[2]));
            signs[o + 3] = Badges.WHEEL;
            signs[o + 4] = shown;
            signs[o + 5] = p.x;
            signs[o + 6] = p.z;
            signs[o + 7] = 0f;
            signs[o + 8] = 0f;
            signs[o + 9] = MARK_PICKUP;
            k++;
        }
        // the helicopter she may get into: the same sign over it, from any side
        Copter hc = heliOffered();
        if (hc != null && k < 16 && Math.abs(r.y - hc.y) < 2.6f) {
            float ox = r.eyeX - hc.x, oz = r.eyeZ - hc.z;
            float dist = (float) Math.sqrt(ox * ox + oz * oz);
            float shown = Math.min(1f, (SIGN_FAR - dist) / 10f) * Math.min(1f, Math.max(0f, (dist - 2.5f) / 3f));
            float bob = 0.08f * (float) Math.sin(time * 2.2f + hc.x * 0.7f);
            if (shown > 0.02f && d.project(hc.x, hc.y + Copter.ROOF + COPTER_SIGN_UP + bob, hc.z, markAt) && markAt[2] >= 1f
                    && markAt[0] >= -20f && markAt[0] <= W + 20f && markAt[1] >= -20f && markAt[1] <= h + 20f) {
                int o = k * 10;
                signs[o] = markAt[0];
                signs[o + 1] = markAt[1];
                signs[o + 2] = Math.max(9f, Math.min(18f, W * 1.6f * 0.75f / markAt[2]));
                signs[o + 3] = Badges.COPTER;
                signs[o + 4] = shown;
                signs[o + 5] = hc.x;
                signs[o + 6] = hc.z;
                signs[o + 7] = 0f;
                signs[o + 8] = 0f;
                signs[o + 9] = MARK_COPTER;
                k++;
            }
        }
        // Jose's table on the market, no job on
        if (free && driving == null && table != null && tableKind == MATES && !tableOn && k < 16 && Math.abs(r.y - City.WALK_TOP) < 1.5f) {
            float ox = r.eyeX - ChessTable.X, oz = r.eyeZ - ChessTable.Z;
            float dist = (float) Math.sqrt(ox * ox + oz * oz);
            float shown = Math.min(1f, (SIGN_FAR - dist) / 10f) * Math.min(1f, Math.max(0f, (dist - 2.5f) / 3f));
            float bob = 0.06f * (float) Math.sin(time * 2.2f);
            if (shown > 0.02f && d.project(ChessTable.X, City.WALK_TOP + 2.15f + bob, ChessTable.Z, markAt) && markAt[2] >= 1f
                    && markAt[0] >= -20f && markAt[0] <= W + 20f && markAt[1] >= -20f && markAt[1] <= h + 20f) {
                int o = k * 10;
                signs[o] = markAt[0];
                signs[o + 1] = markAt[1];
                signs[o + 2] = Math.max(9f, Math.min(18f, W * 1.6f * 0.75f / markAt[2]));
                signs[o + 3] = Badges.CHESS;
                signs[o + 4] = shown;
                signs[o + 5] = ChessTable.X;
                signs[o + 6] = ChessTable.Z;
                signs[o + 7] = 0f;
                signs[o + 8] = 0f;
                signs[o + 9] = MARK_CHESS;
                k++;
            }
        }
        // the helicopter with the pilot in it, on the town hall's roof: a seat beside him
        Copter sc = seatOffered();
        if (sc != null && k < 16 && Math.abs(r.y - sc.y) < 2.6f) {
            float ox = r.eyeX - sc.x, oz = r.eyeZ - sc.z;
            float dist = (float) Math.sqrt(ox * ox + oz * oz);
            float shown = Math.min(1f, (SIGN_FAR - dist) / 10f) * Math.min(1f, Math.max(0f, (dist - 2.5f) / 3f));
            float bob = 0.08f * (float) Math.sin(time * 2.2f + sc.x * 0.7f);
            if (shown > 0.02f && d.project(sc.x, sc.y + Copter.ROOF + COPTER_SIGN_UP + bob, sc.z, markAt) && markAt[2] >= 1f
                    && markAt[0] >= -20f && markAt[0] <= W + 20f && markAt[1] >= -20f && markAt[1] <= h + 20f) {
                int o = k * 10;
                signs[o] = markAt[0];
                signs[o + 1] = markAt[1];
                signs[o + 2] = Math.max(9f, Math.min(18f, W * 1.6f * 0.75f / markAt[2]));
                signs[o + 3] = Badges.SEAT;
                signs[o + 4] = shown;
                signs[o + 5] = sc.x;
                signs[o + 6] = sc.z;
                signs[o + 7] = 0f;
                signs[o + 8] = 0f;
                signs[o + 9] = MARK_PASSENGER;
                k++;
            }
        }
        // a light gone wrong between jobs, she on foot near it: the screwdriver's sign over its box
        if (stray != null && k < 16 && stray.step == Fault.GO && driving == null && indoors == null && !r.inAir()) {
            float bx = stray.boxX(), bz = stray.boxZ(), ox = r.x - bx, oz = r.z - bz, dist = (float) Math.sqrt(ox * ox + oz * oz);
            float shown = Math.min(1f, (SIGN_FAR - dist) / 10f) * Math.min(1f, Math.max(0f, (dist - 1.2f) / 2f));
            float bob = 0.08f * (float) Math.sin(time * 2.4f + bx);
            if (shown > 0.02f && d.project(bx, City.WALK_TOP + STRAY_SIGN_UP + bob, bz, markAt) && markAt[2] >= 0.5f
                    && markAt[0] >= -20f && markAt[0] <= W + 20f && markAt[1] >= -20f && markAt[1] <= h + 20f) {
                int o = k * 10;
                signs[o] = markAt[0];
                signs[o + 1] = markAt[1];
                signs[o + 2] = Math.max(9f, Math.min(18f, W * 1.6f * 0.75f / markAt[2]));
                signs[o + 3] = Badges.LIGHTS;
                signs[o + 4] = shown;
                signs[o + 5] = bx;
                signs[o + 6] = bz;
                signs[o + 7] = 0f;
                signs[o + 8] = 0f;
                signs[o + 9] = MARK_STRAY;
                k++;
            }
        }
        // the folder on its roof, she up there near it: taken by a touch as well as by her feet
        if (folder != null && k < 16 && folder.reachable(r)) {
            float bob = 0.08f * (float) Math.sin(time * 2.6f);
            if (d.project(folder.x, folder.y + FOLDER_SIGN_UP + bob, folder.z, markAt) && markAt[2] >= 0.5f
                    && markAt[0] >= -20f && markAt[0] <= W + 20f && markAt[1] >= -20f && markAt[1] <= h + 20f) {
                int o = k * 10;
                signs[o] = markAt[0];
                signs[o + 1] = markAt[1];
                // the largest of all, so it is drawn first and never left out
                signs[o + 2] = Math.max(13f, Math.min(20f, W * 1.6f * 0.75f / markAt[2]));
                signs[o + 3] = Badges.FOLDER;
                signs[o + 4] = 1f;
                signs[o + 5] = folder.x;
                signs[o + 6] = folder.z;
                signs[o + 7] = 0f;
                signs[o + 8] = 0f;
                signs[o + 9] = MARK_FOLDER;
                k++;
            }
        }
        // the nearest first, as many as there is room for beside the buttons; kept for the finger
        shownN = 0;
        for (int a = 0; a < k && d.badgeN < DrawList.BADGE_MAX - 3; a++) {
            int best = -1;
            float bs = -1f;
            for (int b2 = 0; b2 < k; b2++) if (signs[b2 * 10 + 2] > bs) {
                bs = signs[b2 * 10 + 2];
                best = b2;
            }
            int s = best * 10;
            boolean mine = errand != NO_ERRAND && Math.abs(signs[s + 5] - errandX) < 0.1f && Math.abs(signs[s + 6] - errandZ) < 0.1f;
            d.badge(signs[s], signs[s + 1], signs[s + 2], (int) signs[s + 3], signs[s + 4] * 0.9f,
                    mine ? 0.6f + 0.4f * (float) Math.sin(time * 8f) : 0f);
            System.arraycopy(signs, s, shown, shownN++ * 10, 10);
            signs[s + 2] = -2f;
        }
    }

    // ---- the duty pickups: in, driven, out ----
    // how near its sides or ends she stands to get in, and how long
    static final float BY_IT = 1f, GET_IN_STAND = 0.5f;
    /** So near it, walking at it: she gets in at once. */
    static final float BY_TOUCH = 0.55f;
    // the yacht: so much higher or lower than its deck she may be to get in (from the pier, or
    // swimming); so near the pier the place by it may be to go to the pier's edge instead
    static final float BOARD_UP = 1.6f, BOARD_FROM_PIER = 4f;
    private final float[] pierAt = new float[2];
    private float wheelIn, brakeIn, doorWait;
    private boolean doorArmed = true;         // not got in again until she has been away from the door
    private final Rail rail = new Rail();
    /** The fishermen on the rocks, the shoals in the shallows. */
    private final Shore shore = new Shore();
    /** The village's own people about its square. */
    private final Villagers villagers = new Villagers();
    private final float[] seatAt = new float[3];

    /**
     * Whether the duty pickups are out: not in a hunt, which is run on foot; and not in the streets
     * at all till the delivery, the job that brings them (the folder before it is run on foot too).
     */
    boolean dutyOut() {
        if (hunt()) return false;
        return passed(3) || !free && folder == null;
    }

    // ---- the night drive test on her scooter (see Course) ----

    /**
     * The motocross begins: out in the garden in the dark before the garage, the pickup in it at
     * hand; the club's scooter put on the village square with its two brums, the
     * navigator on to it.
     */
    private void openTest() {
        if (seated()) indoors.seated = false;
        if (indoors != null) leave();
        if (driving != null) getOut();
        testing = true;
        duty.update(runner.x, runner.z, city, null, herd == null, true);
        Pickup sc = duty.scooter();
        if (sc == null) {
            testing = false;
            return;
        }
        hourBefore = hour;
        hour = TEST_HOUR;
        hourHeld = true;
        setClocks();
        Course.up = true;
        // the club's scooter on the village square, facing out along the road to the club
        sc.putAt(Course.waitX(), Course.waitZ(), Club.ROAD_BEARING);
        sc.y = city.ground(sc.x, sc.z);
        // her in the garden before the garage's door, the pickup in it
        runner.put(City.GARAGE_DOOR_X - 1.6f, City.WALK_TOP, City.GARAGE_Z1 + 3f, (float) Math.PI);
        runner.recenter();
        testGate = 0;
        ropeT = -1f;
        turboFinger = -1;
        Course.plan(city);
        feastSeen = false;
        feastT = -1f;
        companions.reset();
        placeT = 0f;
        testClock = 0f;
        testFallFor = 0f;
        Course.looped = false;
        Course.glided = false;
        glideS = -1f;
        loopRound = -1f;
        clubT = 0f;
        letGo();
    }

    /**
     * The trail's jump over the canal, flown for her: a scooter going south on its kicker, or in
     * the gap in the railing beside it, is drawn onto the kicker's line, turned square to the water
     * and kept at a speed to carry it over onto the landing, whatever the throttle or the brake;
     * none comes down in the canal here. True while it holds her so.
     */
    static boolean trailCarry(Pickup p, float dt) {
        if (p.flying() || p.speed <= 0f) return false;
        float ax = p.x - Trail.JUMP_X;
        if (Math.abs(ax) > Trail.RAMP_HALF + 0.7f || p.z > Trail.KICK_FOOT + 1f || p.z < Trail.KICK_LIP - 0.4f) return false;
        if (Math.cos(p.heading) > -0.2f) return false;
        float lim = Trail.RAMP_HALF - CARRY_IN;
        if (Math.abs(ax) > lim) p.x = Trail.JUMP_X + Math.signum(ax) * lim;
        float off = turnTo(p.heading, (float) Math.PI);
        p.heading = p.z < Trail.KICK_LIP + CARRY_SQUARE ? (float) Math.PI : p.heading + off * Math.min(1f, dt * CARRY_TURN);
        if (p.speed < Trail.JUMP_MIN + CARRY_SPARE) p.speed = Trail.JUMP_MIN + CARRY_SPARE;
        return true;
    }

    /**
     * The roof's kicker flown for her, the same: a scooter going east on the strip near it is
     * kept on the strip, turned east and kept at a speed to clear the parapet's gap and catch the
     * parachute, whatever she came at it with. True while it holds her so.
     */
    static boolean kickCarry(Pickup p, float dt) {
        if (p.flying() || p.speed <= 0f || p.y < Tower.ROOF - 0.5f) return false;
        if (Math.abs(p.z - Tower.CZ) > Tower.RUN_HALF + 0.8f || p.x < Tower.KICK_X0 - 3.5f || p.x > Tower.KICK_X1) return false;
        if (Math.sin(p.heading) < 0.3f) return false;
        float lim = Tower.RUN_HALF - CARRY_IN;
        if (Math.abs(p.z - Tower.CZ) > lim) p.z = Tower.CZ + Math.signum(p.z - Tower.CZ) * lim;
        float east = (float) Math.PI * 0.5f, off = turnTo(p.heading, east);
        p.heading = p.x > Tower.KICK_X0 ? east : p.heading + off * Math.min(1f, dt * CARRY_TURN);
        if (p.speed < Tower.KICK_LEAST) p.speed = Tower.KICK_LEAST;
        return true;
    }

    /**
     * The jump flown for her: kept so far in from the kicker's edges, square to the water for
     * the last so far before the lip, turned so fast before, so much over the least speed.
     */
    static final float CARRY_IN = 0.5f, CARRY_SQUARE = 1.2f, CARRY_TURN = 9f, CARRY_SPARE = 2.5f;

    /**
     * A step of the motocross: on the way to the village, anyhow, till she is on the club's
     * scooter; then the legs passed in order; fallen into the canal, put back; off the scooter far,
     * or indoors, over.
     */
    private void testStep(float dt) {
        testClock += dt;
        clubT += dt;
        Pickup p = driving != null && driving.scooter ? driving : null;
        placeT = Math.max(0f, placeT - dt);
        if (ropeT >= 0f) {
            // the two at the ropes: held where the haul has them
        } else if (p != null) companions.update(dt, city, testGate, p.x, p.z, Math.abs(p.speed));
        else companions.update(dt, city, testGate, runner.x, runner.z, 0f);
        // coming into the village in the pickup: the feast shown, once
        if (testGate == Course.VILLAGE && !feastSeen && driving != null && !driving.scooter
                && Math.hypot(driving.x - Feast.cx(), driving.z - Feast.cz()) < Feast.NEAR) {
            feastSeen = true;
            feastT = 0f;
            feastA0 = (float) Math.atan2(driving.x - Feast.cx(), driving.z - Feast.cz());
        }
        if (testGate == Course.VILLAGE) {
            if (p == null) return;
            testGate++;
            host.sound(Synth.TOCK, 0.5f, 1.4f);
            host.buzz(15);
        }
        if (p == null) {
            Pickup sc = duty.scooter();
            // left up where she cannot come to it (not on the round building's platform): down on the ground under it
            if (sc != null && !Tower.inCage(sc.x, sc.z, 0f) && sc.y > city.ground(sc.x, sc.z) + 1.5f) sc.y = city.ground(sc.x, sc.z);
            float dx = sc != null ? runner.x - sc.x : 0f, dz = sc != null ? runner.z - sc.z : 0f;
            if (sc == null || dx * dx + dz * dz > TEST_GIVEN_UP * TEST_GIVEN_UP || indoors != null) endTest(false);
            return;
        }
        if (testGate < Course.LEGS.length && Course.through(testGate, p.x, p.y, p.z)) {
            testGate++;
            host.sound(Synth.TOCK, 0.5f, 1.4f);
            host.buzz(15);
            // a race's end: her place in it, paid in likes, the place said a moment at the top
            if (testGate - 1 == Course.FINISH || testGate - 1 == Course.TOWER) {
                place = companions.place(testGate - 1);
                placeT = PLACE_SHOWN;
                like(PLACE_LIKES[place - 1], PLACE_HEARTS[place - 1]);
                saveLikes();
            }
            if (testGate == Course.LEGS.length) {
                // home: the test won, the scooter hers
                endTest(true);
                return;
            }
        }
        // in the canal: the two of the club haul her out with ropes onto the nearest bank
        if (ropeT < 0f && p.scooter && p.y < City.WATER + 0.4f && City.overWater(p.x, p.z) && startRope(p)) {
            host.sound(Synth.SPLASH, 0.9f, 0.7f);
            testFallFor = 0f;
            return;
        }
        // (nowhere to haul her out to: lying there a moment, put back at the stair's foot on her side)
        if (ropeT < 0f && p.y < City.WATER + 0.4f && City.overWater(p.x, p.z)) {
            if (testFallFor == 0f) host.sound(Synth.SPLASH, 0.9f, 0.7f);
            if ((testFallFor += dt) > TEST_FALLEN) {
                Course.back(testGate, testAt);
                p.putAt(testAt[0], testAt[1], Course.BACK_H);
                p.y = city.ground(p.x, p.z, 0.5f, 0.5f);
                testFallFor = 0f;
                host.sound(Synth.WHOOSH, 0.4f, 0.7f);
            }
        } else testFallFor = 0f;
    }

    /** The moto club open on the night of its races and once they are won; else shut, she and what she drives out of it. */
    private void clubGate() {
        if (testing || testWon) Club.set(true, city);
        else if (Club.open && !Club.near(runner.x, runner.z, Club.SHUT_FROM) && (driving == null || !Club.near(driving.x, driving.z, Club.SHUT_FROM))) Club.set(false, city);
    }

    /** The test over: the hour back; won, the scooter hers, the dispatcher's word and her at home's door. */
    private void endTest(boolean done) {
        testing = false;
        companions.on = false;
        Ride.want = 0.5f;
        Course.up = false;
        hourHeld = false;
        hour = hourBefore;
        setClocks();
        if (!done) {
            // given up before it was hers: the club's scooter gone with the night
            Pickup sc = duty.scooter();
            if (!testWon && sc != null && sc != driving) duty.all.remove(sc);
            return;
        }
        testWon = true;
        host.saveInt(SAVE_TEST_WON, 1);
        like(TEST_LIKES, WIN_HEARTS);
        saveLikes();
        String time = clock(testClock);
        Pickup sc = driving;
        if (sc != null) getOut();
        if (sc != null && sc.scooter) {
            City.scooterPlace(testAt);
            sc.putAt(testAt[0], testAt[1], testAt[2]);
            sc.y = city.ground(sc.x, sc.z);
        }
        // her by it, just in at the garage's door
        runner.put(City.GARAGE_DOOR_X - 1.4f, City.WALK_TOP, City.GARAGE_Z1 - 1.2f, 0f);
        runner.recenter();
        String[] lines = Lang.lines("drivetest.done", 0, null);
        for (int k = 0; k < lines.length; k++) lines[k] = lines[k].replace("{time}", time);
        dispatch = new Dispatch(host, lines);
        letGo();
    }

    private final float[] testAt = new float[3];

    /** Over the frame in the test: its clock, the leg's word at the top, its place's mark (the navigator on to it). */
    private void testFlat(DrawList d, Px f) {
        int ink = 0xFF232A4A, cream = 0xFFF4E8D2, green = 0xFF46D27E;
        // the leap against the moon: nothing over the picture
        if (leapK > 0.3f) return;
        String c = clock(testClock);
        shadowed(f, c, W - PixelFont.width(c, 2) - 8, 14, 2, cream, ink);
        if (driving == null || !driving.scooter) {
            // on the way to the village the club's scooter is the place; after, back to it
            boolean first = testGate == Course.VILLAGE;
            wordAtTop(f, first ? "drivetest.leg.0" : "drivetest.back", 0, green, ink);
            Pickup sc = duty.scooter();
            if (sc != null) placeMark(d, f, sc.x, sc.y + 2.2f, sc.z, first ? Marks.VILLAGE : Marks.TRUCK, Marks.OPEN);
            return;
        }
        if (testGate >= Course.LEGS.length) return;
        // just after a race, her place in it a moment, in the leg's word's stead
        if (placeT > 0f) wordAtTop(f, "drivetest.place." + place, 0, cream, ink);
        else wordAtTop(f, "drivetest.leg." + testGate, 0, green, ink);
        float[] g = Course.LEGS[testGate];
        // on the lap the marks float over the track's next turn, higher, past the bumps
        float y = g[4] == 3f ? Club.ground(g[0], g[2]) + 3f : g[1] + 2f;
        placeMark(d, f, g[0], y, g[2], testGate == Course.VILLAGE ? Marks.VILLAGE : Marks.PASS, Marks.OPEN);
    }

    /** How far the leap's slowing and its eye have come in, 0 to 1; how slow the world goes at its fullest. */
    float leapK;
    static final float LEAP_SLOW = 0.3f, LEAP_CLEAR = 240f;

    /** Her scooter in the air against the moon, the test's last leap (to come with the parachute). */
    private boolean leaping() {
        return glideS >= Tower.MOON_FROM && glideS <= Tower.MOON_TO && driving != null;
    }

    /**
     * The brums left on the island after the hot heads: asleep on its sand till she sets foot on its
     * ground again; then after her. Off it (into the sea, up in the air) they stop where they are;
     * far off, they go back to their places. Caught: the blast, and the hot heads from the start.
     */
    private void islandBrums(float dt) {
        Runner r = runner;
        float x = driving != null ? driving.x : r.x, z = driving != null ? driving.z : r.z;
        float ix = x - Island.IX, iz = z - Island.IZ, far = (float) Math.sqrt(ix * ix + iz * iz);
        boolean onIt = far < ISLAND_WAKE && driving == null && !piloting() && !aboard() && !r.swimming() && indoors == null
                && r.y > City.WATER + 0.3f;
        if (far > ISLAND_FORGET) {
            if (Island.awake) Island.keptHome();
            return;
        }
        if (onIt && !Island.awake) {
            Island.awake = true;
            host.sound(Synth.ALARM, 0.5f, 0.7f);
            host.buzz(60);
        }
        if (!Island.awake || !onIt) return;
        if (Island.keptChase(dt, r.x, r.y, r.z)) {
            // caught: the blast; the hot heads from the start, from home
            shake = 1f;
            whiteOut = WHITE_OUT;
            host.sound(Synth.THUNDER, 1f, 0.6f);
            host.buzz(300);
            Island.keptHome();
            runner.put(City.HOME_DOOR_X, City.WALK_TOP, City.HOME_DOOR_Z - START_BACK, 0f);
            runner.recenter();
            chooseMission(12);
            dispatch = new Dispatch(host, Lang.lines("herd.again", 0, null)).then(briefing()).story(12).pictures(pages(12));
            letGo();
        }
    }

    /** She is on the island's ground so near its middle; so far off, its brums go back to their places. */
    static final float ISLAND_WAKE = 135f, ISLAND_FORGET = 420f;

    // ---- the time machine past the secret hall: its room, its console, the places it sets her down ----

    /**
     * The places, as (x, y, z, heading, how): how 0, out of doors, on the ground there; 1, LAB
     * inc.'s hall, in at its door; 2, the archive, at its far end; 3, the town hall's upper floor; 4,
     * the museum's hall. Their names in "jump.N".
     */
    static final float[][] JUMPS = {
        {0f, 0f, 0f, 0f, 1f},
        {0f, 0f, 0f, 0f, 2f},
        {City.HOME_DOOR_X, 0f, City.HOME_DOOR_Z - 3.5f, 0f, 0f},
        {City.OLD_DOOR_X, 0f, -9f, 0f, 0f},
        {-301f, 9.6f, 191.6f, (float) (Math.PI / 2), 0f},
        {Mine.MX - Mine.HX + 14f, 0f, Mine.MZ - 10f, (float) (Math.PI / 2), 0f},
        {0f, 0f, 0f, 0f, 3f},
        {0f, 0f, 0f, 0f, 4f},
    };
    /** The museum's hall among them: only while its job waits for her there. */
    static final int JUMP_MUSEUM = 7;
    /** The places it has set her down, a bit each, kept: their cubes stand there from then on. */
    int jumpsSeen;
    static final String SAVE_JUMPS = "jumps.seen";
    private int jumpNext = -1, jumpTo;
    /** At the console: how long she has stood still there; the blow's moment (the screen after it). */
    private float consoleStood, consoleBlow = -1f;
    /** The cube she came out of, and when (its flash). */
    private int jumpCube = -1;
    private float jumpAt = -9f;
    static final float CONSOLE_STAND = 1.1f, BLOW_TO_SCREEN = 0.7f;
    /** The going: since the place was picked (negative, none); so long, then the dark. */
    private float beamT = -1f;
    static final float BEAM_S = 1.6f;
    private final float[] knobAt = new float[3];

    /**
     * In the secret hall: at the console, a tap (or standing still a moment) brings the mallet down on
     * its knob; a moment on, its screen: where to. True while the blow takes the frame.
     */
    private boolean machine(float dt) {
        Runner r = runner;
        if (beamT >= 0f) {
            // held in the circle while the lights go round her
            float was = beamT;
            beamT += dt;
            r.held = true;
            if (Math.floor(was * 5f) != Math.floor(beamT * 5f)) host.sound(Synth.TOCK, 0.2f, 1.4f + beamT * 0.5f);
            if (beamT >= BEAM_S) {
                beamT = -1f;
                r.held = false;
                host.sound(Synth.WHOOSH, 0.7f, 0.5f);
                go(TO_JUMP);
            }
            return true;
        }
        if (consoleBlow >= 0f) {
            consoleBlow += dt;
            if (consoleBlow >= BLOW_TO_SCREEN) {
                consoleBlow = -1f;
                consoleStood = 0f;
                jumpScreen();
            }
            return false;
        }
        if (!Rooms.atConsole(indoors, r.x, r.z) || r.inAir()) {
            consoleStood = 0f;
            r.tapped();
            return false;
        }
        boolean tap = r.tapped();
        if (r.speed < 0.6f) consoleStood += dt;
        if (tap || consoleStood > CONSOLE_STAND) {
            Rooms.knob(indoors, knobAt);
            r.lock(Toss.STRIKE_LOCK, knobAt[0], knobAt[2]);
            host.sound(Synth.CLANG, 0.8f, 0.6f);
            host.sound(Synth.CHIME, 0.4f, 1.6f);
            host.buzz(60);
            shake = 0.25f;
            consoleBlow = 0f;
        }
        return false;
    }

    /** The console's screen: the places, each a line; nothing picked, she stays. */
    private void jumpScreen() {
        String[] head = Lang.lines("jump.head", 0, null);
        // (the museum's hall first, while its job leads there; else not among them)
        boolean hall = museum != null && museum.step == Smoulder.HOUSE;
        int n = JUMPS.length - (hall ? 0 : 1);
        String[] l = new String[head.length + 1 + n];
        int[] p = new int[l.length];
        java.util.Arrays.fill(p, -1);
        System.arraycopy(head, 0, l, 0, head.length);
        l[head.length] = "";
        for (int k = 0; k < n; k++) {
            int j = !hall ? k : k == 0 ? JUMP_MUSEUM : k - 1;
            l[head.length + 1 + k] = Lang.lines("jump." + j, 0, null)[0];
            p[head.length + 1 + k] = Dispatch.JUMP + j;
        }
        dispatch = new Dispatch(host, l).choices(p);
        letGo();
    }

    /** In the dark: out of the secret hall and down at the place set, out of its cube. */
    private void jumpArrive(Runner r) {
        leave();
        float[] j = JUMPS[jumpTo];
        int how = (int) j[4];
        if (how == 1) {
            indoors = Rooms.lobby(Mountain.MX, Mountain.DOOR_Z, colliderOpen());
            indoors.enter(r, false);
        } else if (how == 4) {
            intoMuseum(true);
        } else if (how == 3) {
            // the town hall's upper floor: on the gallery by the top of the grand stair, looking down the hall
            float dx = (City.TOWNHALL_I + 0.5f) * City.CELL, dz = City.TOWNHALL_J * City.CELL + City.FRONT - 1.5f;
            if (city.liftNear(dx, dz, 0f, 10f, liftOf, houseOf, true) && City.townHall(houseOf[0], houseOf[1])) {
                indoors = Rooms.townHall(houseOf);
                indoors.enter(r, false);
                float u = Rooms.TH_GALLERY_U, v = Rooms.STAIR_V0 + 2.6f;
                r.put(indoors.wx(u, v), Indoors.FLOOR + Rooms.GALLERY, indoors.wz(u, v), indoors.heading(0f, -1f));
            } else {
                r.put(dx, City.WALK_TOP, dz - 3f, (float) Math.PI);
            }
        } else if (how == 2) {
            indoors = Rooms.archive(City.archiveDoorX(), City.archiveWallZ());
            indoors.enter(r, false);
            float v = indoors.deep - JUMP_FAR_END;
            r.put(indoors.wx(0f, v), Indoors.FLOOR, indoors.wz(0f, v), r.heading + (float) Math.PI);
        } else {
            float y = j[1] > 0f ? city.ground(j[0], j[2], j[1] + 0.5f, 1f) : city.ground(j[0], j[2], 0.5f, 1f);
            r.put(j[0], y, j[2], j[3]);
        }
        r.recenter();
        if (how != 4) {
            jumpsSeen |= 1 << jumpTo;
            host.saveInt(SAVE_JUMPS, jumpsSeen);
        }
        jumpCube = jumpTo;
        jumpAt = time;
        host.sound(Synth.CHIME, 0.6f, 0.8f);
        host.buzz(40);
    }

    /**
     * The lights of the going: round the circle, upright lines of light in turn, red, yellow, green,
     * blue, rising and closing in on her; over her, flashes.
     */
    private void beam(DrawList d) {
        Indoors in = indoors;
        float k = beamT / BEAM_S, top = Indoors.FLOOR + Rooms.PLAT_STEP;
        int[] colors = {0xFF4A5A, 0xFFD54A, 0x5AF08A, 0x5AA8FF, 0xC88AFF};
        int n = 18;
        float rr = (Rooms.PLAT_R - 0.15f) * (1f - 0.55f * k);
        for (int i = 0; i < n; i++) {
            float a = (float) (i * 2 * Math.PI / n) + beamT * 3f;
            float u = Rooms.PLAT_U + (float) Math.sin(a) * rr, v = Rooms.CIRCLE_V + (float) Math.cos(a) * rr;
            float h = 0.3f + 2.2f * Math.min(1f, k * 2.5f) * (0.6f + 0.4f * (float) Math.sin(beamT * 13f + i));
            int c = colors[(i + (int) (beamT * 9f)) % colors.length];
            d.box(in.wx(u, v), top + h * 0.5f, in.wz(u, v), 0.025f, h * 0.5f, 0.025f, null, c, DrawList.GLOW);
        }
        if (((int) (beamT * 12f)) % 3 == 0) {
            int c = colors[((int) (beamT * 7f)) % colors.length];
            d.box(in.wx(Rooms.PLAT_U, Rooms.CIRCLE_V), top + 2.6f, in.wz(Rooms.PLAT_U, Rooms.CIRCLE_V), 0.9f * (1f - k * 0.5f), 0.02f, 0.9f * (1f - k * 0.5f), null, c, DrawList.GLOW);
        }
    }

    /** In the archive, put so far in from its far wall. */
    static final float JUMP_FAR_END = 2.2f;
    // a cube: so high over the ground, so big; seen from so far
    static final float CUBE_UP = 1.9f, CUBE_HALF = 0.55f, CUBE_FAR = 140f, CUBE_BACK = 2.2f;

    /**
     * The cubes at the places out of doors it has set her down: a gem of two cubes turned across each
     * other, glowing, turning slowly over the ground; flaring as she comes out of it.
     */
    private void cubes(DrawList d) {
        for (int k = 0; k < JUMPS.length; k++) {
            if ((jumpsSeen & (1 << k)) == 0 || JUMPS[k][4] != 0f || indoors != null) continue;
            // a couple of steps behind where she is set down: she comes out of it, facing away
            float x = JUMPS[k][0] - (float) Math.sin(JUMPS[k][3]) * CUBE_BACK, z = JUMPS[k][2] - (float) Math.cos(JUMPS[k][3]) * CUBE_BACK;
            float dx = x - runner.x, dz = z - runner.z;
            if (dx * dx + dz * dz > CUBE_FAR * CUBE_FAR) continue;
            float y = (JUMPS[k][1] > 0f ? city.ground(x, z, JUMPS[k][1] + 0.5f, 1f) : city.ground(x, z, 0.5f, 1f)) + CUBE_UP;
            float flare = k == jumpCube ? Math.max(0f, 1f - (time - jumpAt) / 1.2f) : 0f;
            gem(d, x, y, z, k, flare);
        }
    }

    /** One of them. */
    private void gem(DrawList d, float x, float y, float z, int k, float flare) {
        float s = CUBE_HALF * (1f + 1.5f * flare), a = time * 0.6f + k;
        for (int e = 0; e < 2; e++) {
            float t = a + e * 0.785f, ct = (float) Math.cos(t), st = (float) Math.sin(t), tilt = 0.6155f;
            float cp = (float) Math.cos(tilt), sp = (float) Math.sin(tilt);
            float[] rot = {ct, -st * sp, st * cp, 0f, cp, sp, -st, -ct * sp, ct * cp};
            d.box(x, y + 0.12f * (float) Math.sin(time * 1.7f + k), z, s, s, s, rot, e == 0 ? 0x8FE8FF : 0xC9A4FF, DrawList.GLOW);
        }
    }

    /** For the stand: in the secret hall at once (at the hall's door), or in the time machine's room, in its circle at the console. */
    void standSecret(boolean atConsole) {
        swapTo = atConsole ? TO_MACHINE : TO_SECRET;
        swap();
        swapT = -1f;
        if (atConsole) {
            float u = Rooms.PLAT_U, v = Rooms.CIRCLE_V - 0.3f;
            runner.put(indoors.wx(u, v), Indoors.FLOOR + Rooms.PLAT_STEP, indoors.wz(u, v), runner.heading);
            Rooms.knob(indoors, knobAt);
            runner.heading = (float) Math.atan2(knobAt[0] - runner.x, knobAt[2] - runner.z);
            runner.recenter();
        }
    }

    /** For the desktop stand: her in the old flat, in at its door. */
    void standOldFlat() {
        city.liftNear(City.OLD_DOOR_X, City.OLD_DOOR_Z - 1f, 0f, 8f, liftOf, houseOf, true);
        swapTo = TO_OLD;
        swap();
        swapT = -1f;
    }

    /** For the desktop stand: the museum's job on to the old house, or into the hall. */
    String standMuseum(boolean hall) {
        if (museum == null) return "no museum's job now";
        museum.step = Smoulder.HOUSE;
        if (hall) {
            jumpTo = JUMP_MUSEUM;
            swapTo = TO_JUMP;
            swap();
            swapT = -1f;
        }
        return hall ? "in the museum's hall" : "to the old house";
    }

    /** For the stand: the time machine's screen, a place picked (as a touch on its line would). */
    boolean standJump(int k) {
        return standPick(Dispatch.JUMP + k);
    }

    /** For the stand: a rider of its own in the drive test, so hard on the throttle. */
    boolean standAuto;
    private boolean inPuddle;
    private float standStuck;
    float standAutoPull = 1f;

    private float hissDue;
    static final float HISS_EVERY = 0.35f;

    // ---- the round building's goods lift; off its roof on the parachute ----
    /** How far along the glide (metres; negative, not gliding); how long since it began. */
    float glideS = -1f;
    private float glideT;
    private final float[] glideAt = new float[4];
    static final int GLIDE_LIKES = 3000;

    /** The people in the round building's foyer. */
    private final Lobby lobby = new Lobby();

    /** The lift, whoever is on it: its settling, its climb, its sounds; her scooter left on it carried with it. */
    private void towerStep(float dt) {
        Pickup p = driving;
        float x = p != null ? p.x : runner.x, y = p != null ? p.y : runner.y, z = p != null ? p.z : runner.z;
        boolean near = Math.abs(x - Tower.CX) < 60f && Math.abs(z - Tower.CZ) < 60f;
        Pickup sc = duty.scooter();
        boolean left = sc != null && sc != p && Tower.inCage(sc.x, sc.z, 0f) && Math.abs(sc.y - Tower.floor) < 1.2f;
        if (!near && Tower.state == Tower.DOWN) return;
        int was = Tower.state;
        int e = Tower.step(dt, near, x, y, z, left);
        if (left) sc.y = Tower.floor;
        if (e == Tower.SHUTTING) host.sound(Synth.CLANG, 0.5f, 0.8f);
        if (e == Tower.UP_GOING) host.sound(Synth.HUM, 0.5f, 0.6f);
        if (e == Tower.AT_TOP) {
            host.sound(Synth.CLANG, 0.5f, 1.1f);
            host.buzz(30);
        }
        // going: kept on the platform
        if (p != null && Tower.moving() && Tower.inCage(p.x, p.z, 0.3f)) {
            p.x = Math.max(Tower.CAGE_X0 + 1f, Math.min(Tower.CAGE_X1 - 1f, p.x));
            p.z = Math.max(Tower.CAGE_Z - Tower.CAGE_HALF + 1f, Math.min(Tower.CAGE_Z + Tower.CAGE_HALF - 1f, p.z));
        }
        if (was != Tower.state && Tower.state == Tower.DOWN_GOING) host.sound(Synth.HUM, 0.3f, 0.5f);
    }

    private final float[] liftLook = new float[5];
    /** The eye in the shaft: in its corner farthest from her, so far in from its walls, so high over the deck. */
    static final float LIFT_EYE_IN = 0.6f, LIFT_EYE_UP = 3.4f;

    /** Whether she is on the platform within the shaft (over the foyer's ceiling, under the roof): the eye there, into e. */
    private boolean liftEye(float[] e) {
        float x = driving != null ? driving.x : runner.x, y = driving != null ? driving.y : runner.y, z = driving != null ? driving.z : runner.z;
        if (!Tower.inCage(x, z, 0f) || Tower.floor < 0.6f || Tower.floor > Tower.ROOF - 0.05f || Math.abs(y - Tower.floor) > 1.5f) return false;
        if (Tower.state != Tower.UP_GOING && Tower.state != Tower.DOWN_GOING) return false;
        float mx = (Tower.CAGE_X0 + Tower.CAGE_X1) * 0.5f;
        e[0] = x < mx ? Tower.CAGE_X1 - LIFT_EYE_IN : Tower.CAGE_X0 + LIFT_EYE_IN;
        e[1] = Tower.floor + LIFT_EYE_UP;
        e[2] = z < Tower.CAGE_Z ? Tower.CAGE_Z + Tower.CAGE_HALF - LIFT_EYE_IN : Tower.CAGE_Z - Tower.CAGE_HALF + LIFT_EYE_IN;
        float ty = y + 1.4f, dx = x - e[0], dz = z - e[2];
        e[3] = (float) Math.atan2(dx, dz);
        e[4] = (float) Math.atan2(ty - e[1], Math.sqrt(dx * dx + dz * dz));
        return true;
    }

    /** Off the kicker: the parachute; the eye for the moon set across her way, the moon behind her. */
    private void startGlide(Pickup p) {
        glideS = 0f;
        glideT = 0f;
        host.sound(Synth.WHOOSH, 0.7f, 0.5f);
        // the eye low by the long street, looking up at where she will be mid-way along the moon's leg
        Tower.glideAt((Tower.MOON_FROM + Tower.MOON_TO) * 0.5f, glideAt);
        float tx = glideAt[0], ty = glideAt[1] + 1.2f, tz = glideAt[2];
        // in the middle of the cross street south-west of her, clear of the palms on the pavements
        float ex = 226f, ey = 3f, ez = 384f;
        Course.LEAP_EYE_X = ex;
        Course.LEAP_EYE_Y = ey;
        Course.LEAP_EYE_Z = ez;
        Course.LEAP_EYE_YAW = (float) Math.atan2(tx - ex, tz - ez);
        Course.LEAP_EYE_PITCH = (float) Math.atan2(ty - ey, Math.hypot(tx - ex, tz - ez));
    }

    /** A step of the glide: along its way at its speed; down in home's street, the scooter on the ground again. */
    private void glideStep(float dt, Pickup p) {
        glideT += dt;
        glideS += Tower.GLIDE_SPEED * dt;
        if (glideS >= Tower.glideLength) {
            Tower.glideAt(Tower.glideLength - 0.01f, glideAt);
            glideS = -1f;
            p.putAt(glideAt[0], glideAt[2], glideAt[3]);
            p.y = city.ground(p.x, p.z);
            p.speed = 4f;
            if (testing) Course.glided = true;
            like(GLIDE_LIKES, WIN_HEARTS);
            host.sound(Synth.GROUND, 0.6f, 0.8f);
            host.buzz(40);
            return;
        }
        Tower.glideAt(glideS, glideAt);
        p.x = glideAt[0];
        p.y = glideAt[1];
        p.z = glideAt[2];
        float turn = glideAt[3] - p.heading;
        while (turn > Math.PI) turn -= 2f * (float) Math.PI;
        while (turn < -Math.PI) turn += 2f * (float) Math.PI;
        p.heading += turn * Math.min(1f, dt * 2.5f);
        p.speed = Tower.GLIDE_SPEED;
    }

    // ---- the club's loop ----
    /** How far round the loop (radians; negative, not on it); the speed in at its foot; going back down; how far she can come up. */
    float loopRound = -1f;
    private float loopIn, loopTop;
    private boolean loopBack;
    private final float[] loopAt = new float[3], loopTurn = new float[9];
    static final int LOOP_LIKES = 1500;

    /** At the loop's foot on the way in: on it, the speed in kept; too slow, how far up she will come. */
    private void startLoop(Pickup p) {
        loopRound = 0f;
        loopIn = p.speed;
        loopBack = false;
        float g = Club.LOOP_G, r = Club.LOOP_R;
        if (loopIn >= Club.LOOP_MIN) loopTop = 9f;
        else loopTop = Math.min(1.9f, (float) Math.acos(Math.max(-1f, 1f - loopIn * loopIn / (2f * g * r))));
        p.heading = (float) Math.PI * 0.5f;
        p.steer = 0f;
        host.sound(Synth.WHOOSH, 0.5f, 0.6f);
    }

    /** A step round the loop: up, over, down and out on; too slow, back down it and rolled back off. */
    private void loopStep(float dt, Pickup p) {
        float g = Club.LOOP_G, r = Club.LOOP_R;
        float v2 = loopIn * loopIn - 2f * g * r * (1f - (float) Math.cos(loopRound));
        float v = Math.max(1.4f, (float) Math.sqrt(Math.max(0f, v2)));
        if (!loopBack && loopRound >= loopTop) {
            loopBack = true;
            host.sound(Synth.SAND, 0.4f, 0.7f);
        }
        loopRound += (loopBack ? -1f : 1f) * v / r * dt;
        float two = 2f * (float) Math.PI;
        if (!loopBack && loopRound >= two) {
            // round and out on the lane's far side, on along the straight
            Club.onLoop(two, loopAt);
            loopRound = -1f;
            p.tilt = 0f;
            p.putAt(loopAt[0] + 0.3f, loopAt[2], (float) Math.PI * 0.5f);
            p.y = city.ground(p.x, p.z, 0.5f, 0.5f);
            p.speed = loopIn * 0.95f;
            if (testing) Course.looped = true;
            like(LOOP_LIKES, WIN_HEARTS);
            host.sound(Synth.CHIME, 0.6f, 1.2f);
            host.buzz(40);
            return;
        }
        if (loopBack && loopRound <= 0f) {
            // back down to its foot, rolling back off it the way she came
            Club.onLoop(0f, loopAt);
            loopRound = -1f;
            p.tilt = 0f;
            p.putAt(loopAt[0] - 0.8f, loopAt[2], (float) Math.PI * 0.5f);
            p.y = city.ground(p.x, p.z, 0.5f, 0.5f);
            p.speed = -loopIn * 0.45f;
            host.sound(Synth.GROUND, 0.5f, 0.7f);
            return;
        }
        Club.onLoop(loopRound, loopAt);
        p.x = loopAt[0];
        p.y = loopAt[1];
        p.z = loopAt[2];
        p.tilt = loopRound;
        p.speed = loopBack ? -v : v;
    }

    /** The eye round the loop: behind her on the ring's inside, up with her, eased in and out of the chase. */
    private void loopEye(float[] e) {
        float a = loopRound, r = Club.LOOP_R;
        Club.loopMiddle(loopAt);
        float cx = loopAt[0], cy = loopAt[1];
        // a little behind her round the ring, near its middle, out past the deck's near edge
        float back = loopBack ? -0.7f : 0.7f, rc = r * 0.35f;
        float ex = cx + rc * (float) Math.sin(a - back), ey = cy - rc * (float) Math.cos(a - back), ez = Club.CZ + Club.loopV(a) - LOOP_EYE_ASIDE;
        Club.onLoop(a, loopAt);
        // looking at her, a little in from the deck
        float tx = loopAt[0] - (float) Math.sin(a) * 0.9f, ty = loopAt[1] + (float) Math.cos(a) * 0.9f, tz = loopAt[2];
        e[0] = ex; e[1] = ey; e[2] = ez;
        e[3] = tx - ex; e[4] = ty - ey; e[5] = tz - ez;
        e[6] = -(float) Math.sin(a); e[7] = (float) Math.cos(a); e[8] = 0f;
    }

    static final float LOOP_EYE_ASIDE = 4.5f;

    private final float[] loopEyeAt = new float[9];

    // the club's rider showing the loop before her start: on its lane at this speed, round, on; so long between
    private Pickup clubBike;
    private float clubT;
    static final float CLUB_RIDE_SPEED = 19f, CLUB_RIDE_FROM = 34f, CLUB_RIDE_ON = 30f, CLUB_RIDE_REST = 3f;
    private final float[] clubAt = new float[3], clubTurn = new float[9];
    private final float[] glowAt = new float[3];

    // ---- the motocross's scooter as a steel ball under the finger: the finger's way from where it
    // came down (across the frame and up it, as the eye looks) pushes it so hard; it rolls on,
    // losing a little all the time and more with no finger on it, downhill of itself; its nose
    // turned along the way it rolls. Turbo, held: a push along that way, and a higher top ----
    static final float BALL_PUSH = 14f, BALL_SIDE = 1.5f, BALL_ROLL = 0.12f, BALL_IDLE = 0.5f, BALL_SLOPE = 7f, TURBO_PUSH = 10f, TURBO_TOP = 31f;
    /** The finger on Turbo (-1, none). */
    private int turboFinger = -1;

    /**
     * Whether the scooter p is rolled as a ball now: hers in the motocross, along the fireflies'
     * way (from the square to over the canal), not carried by a script.
     */
    private boolean ballOn(Pickup p) {
        return testing && p.scooter && testGate >= Course.CLUB && testGate <= Course.OVER_CANAL && glideS < 0f && loopRound < 0f && ropeT < 0f;
    }

    /** A step of the ball: pushed across (side) and on (push) as the eye looks, Turbo, the slope, rolling; at most so fast. */
    private void ballStep(float dt, Pickup p, float side, float push, float top) {
        float vx = (float) Math.sin(p.heading) * p.speed, vz = (float) Math.cos(p.heading) * p.speed;
        if (!p.flying()) {
            float yaw = runner.eyeYaw, fx = (float) Math.sin(yaw), fz = (float) Math.cos(yaw), rx = fz, rz = -fx;
            float ax = (rx * side * BALL_SIDE + fx * push) * BALL_PUSH, az = (rz * side * BALL_SIDE + fz * push) * BALL_PUSH;
            boolean turbo = turboFinger >= 0;
            float v = (float) Math.hypot(vx, vz);
            if (turbo) {
                ax += (v > 0.5f ? vx / v : fx) * TURBO_PUSH;
                az += (v > 0.5f ? vz / v : fz) * TURBO_PUSH;
            }
            // downhill of itself
            float gx = city.ground(p.x + 0.5f, p.z) - city.ground(p.x - 0.5f, p.z), gz = city.ground(p.x, p.z + 0.5f) - city.ground(p.x, p.z - 0.5f);
            ax -= gx * BALL_SLOPE;
            az -= gz * BALL_SLOPE;
            float roll = BALL_ROLL + (Math.abs(side) < 0.05f && Math.abs(push) < 0.05f && !turbo ? BALL_IDLE : 0f);
            ax -= vx * roll;
            az -= vz * roll;
            vx += ax * dt;
            vz += az * dt;
            float most = turbo ? TURBO_TOP : top;
            v = (float) Math.hypot(vx, vz);
            if (v > most) {
                float k = Math.max(most / v, 1f - dt * 2f);
                vx *= k;
                vz *= k;
            }
        }
        float v = (float) Math.hypot(vx, vz), was = p.heading;
        if (v > 0.6f) p.heading = (float) Math.atan2(vx, vz);
        p.ballTurn = turnTo(was, p.heading) / Math.max(dt, 1e-4f);
        p.speed = v;
    }

    /** Whether Turbo is out: on the club's scooter in the motocross, rolling it as a ball, nothing over the frame. */
    private boolean turboShows() {
        return driving != null && ballOn(driving) && !paused && dispatch == null && feastT < 0f && story == null && solo == null;
    }

    int turboY() {
        return Math.round(h * 0.5f);
    }

    /** Turbo: a glass button on the left, halfway down, lit while held. */
    private void turboButton(DrawList d) {
        if (!turboShows()) return;
        boolean on = turboFinger >= 0;
        d.badge(pauseX(), turboY(), PAUSE_HALF + 3, Badges.GAS, 0.8f, on ? 0.55f + 0.2f * (float) Math.sin(time * 14f) : 0f,
                on ? DrawList.TINT_CORAL : DrawList.TINT_NONE);
    }

    private void turboFlat(Px f) {
        String t = "TURBO";
        shadowed(f, t, pauseX() - PixelFont.width(t, 1) / 2, turboY() + PAUSE_HALF + 8, 1, turboFinger >= 0 ? 0xFFFF9A7A : Nav.TEXT, Nav.INK);
    }

    // ---- fallen into the canal in the motocross: a moment lying in the water; the two of the club
    // come to the nearest bank, throw down ropes and haul the scooter up the wall with her on it,
    // and set it down on the coping, facing away from the water ----
    static final float ROPE_LIE = 1f, ROPE_COME = 0.6f, ROPE_UP = 2.6f;
    /** The haul (seconds in; negative, none); where it began (x, y, z), where it ends (x, y, z), the way out of the water (x, z). */
    float ropeT = -1f;
    private final float[] ropeAt = new float[8];

    /** The haul begun for p in the water: the nearest bank found; false if there is none near. */
    private boolean startRope(Pickup p) {
        float best = 1e9f, bx = 0f, bz = 0f;
        for (int q = 0; q < 24; q++) {
            float a = q * 2f * (float) Math.PI / 24f, dx = (float) Math.sin(a), dz = (float) Math.cos(a);
            for (float r = 0.5f; r < 24f && r < best; r += 0.25f)
                if (!City.overWater(p.x + dx * r, p.z + dz * r)) {
                    best = r;
                    bx = dx;
                    bz = dz;
                    break;
                }
        }
        if (best > 23f) return false;
        float in = best + 2.4f;
        ropeAt[0] = p.x;
        ropeAt[1] = p.y;
        ropeAt[2] = p.z;
        ropeAt[3] = p.x + bx * in;
        ropeAt[5] = p.z + bz * in;
        ropeAt[4] = city.ground(ropeAt[3], ropeAt[5], 100f, 0f);
        ropeAt[6] = bx;
        ropeAt[7] = bz;
        ropeT = 0f;
        p.speed = 0f;
        return true;
    }

    /** A step of the haul: the scooter where it is now, the two at the ropes; at its end on the coping, rolling on from rest. */
    private void ropeStep(float dt, Pickup p) {
        ropeT += dt;
        float bx = ropeAt[6], bz = ropeAt[7], out = (float) Math.atan2(bx, bz);
        // the two on the bank either side, facing the water, a little back from its edge
        for (int k = 0; k < Companions.N; k++) {
            float side = k == 0 ? 1.7f : -1.7f, cx = ropeAt[3] - bx * 0.6f + bz * side, cz = ropeAt[5] - bz * 0.6f - bx * side;
            if (ropeT > ROPE_LIE - 0.3f) companions.hold(k, cx + bx * 1.8f, city.ground(cx + bx * 1.8f, cz + bz * 1.8f, 100f, 0f), cz + bz * 1.8f, out + (float) Math.PI);
        }
        p.speed = 0f;
        float t = ropeT - ROPE_LIE - ROPE_COME;
        if (t <= 0f) {
            // in the water, bobbing
            p.y = ropeAt[1] + 0.06f * (float) Math.sin(ropeT * 5f);
            return;
        }
        float u = Math.min(1f, t / ROPE_UP);
        float up = smooth(Math.min(1f, u / 0.8f)), over = smooth(Math.max(0f, (u - 0.55f) / 0.45f));
        p.x = ropeAt[0] + (ropeAt[3] - ropeAt[0]) * over;
        p.z = ropeAt[2] + (ropeAt[5] - ropeAt[2]) * over;
        p.y = ropeAt[1] + (ropeAt[4] + 0.35f * (1f - over) - ropeAt[1]) * up;
        p.heading += turnTo(p.heading, out) * Math.min(1f, dt * 2f);
        if (u >= 1f) {
            p.putAt(ropeAt[3], ropeAt[5], out);
            p.y = ropeAt[4];
            ropeT = -1f;
            host.sound(Synth.GROUND, 0.6f, 0.8f);
            host.buzz(30);
        }
    }

    private static float smooth(float u) {
        return u * u * (3f - 2f * u);
    }

    /** The ropes from the two's hands down to the scooter being hauled. */
    private void ropes(DrawList d) {
        if (ropeT < ROPE_LIE || driving == null) return;
        for (int k = 0; k < Companions.N; k++) {
            float hx = companions.x[k], hy = companions.y[k] + 1.4f, hz = companions.z[k];
            float lx = driving.x - hx, ly = driving.y + 0.7f - hy, lz = driving.z - hz, l = (float) Math.sqrt(lx * lx + ly * ly + lz * lz);
            if (l < 0.1f) continue;
            // let down over the first moment, then taut
            float k0 = Math.min(1f, (ropeT - ROPE_LIE) / ROPE_COME);
            float[] fr = Tower.lineFrame(lx / l, ly / l, lz / l);
            d.box(hx + lx * 0.5f * k0, hy + ly * 0.5f * k0, hz + lz * 0.5f * k0, 0.03f, l * 0.5f * k0, 0.03f, fr, 0xC8A870, DrawList.PAINT);
        }
    }

    /** The village's feast being shown (seconds in; negative, not), once a motocross; where round it began; the eye on it. */
    float feastT = -1f;
    private boolean feastSeen;
    private float feastA0;
    private final float[] feastEye = new float[5];

    /** The club's two riding the motocross with her. */
    final Companions companions = new Companions();
    /** Her place in the race just ended (1, 2, 3), how long it is still said. */
    int place;
    private float placeT;
    static final float PLACE_SHOWN = 3.5f;
    /** What each place in a race brings: likes, hearts. */
    static final int[] PLACE_LIKES = {30000, 15000, 6000}, PLACE_HEARTS = {40, 24, 12};

    /**
     * What lives at the club: the loop's lights (the middle one green for her when her speed will
     * take her round); while she is on her way to the start in the test, the club's rider going
     * round the loop again and again, to be watched first.
     */
    private void clubLive(DrawList d) {
        Pickup p = driving != null && driving.scooter ? driving : null;
        boolean coming = false;
        if (p != null && loopRound < 0f) {
            float u = p.x - Club.CX - Club.LOOP_U, v = p.z - Club.CZ - Club.loopV(0f);
            coming = u > -Club.LIGHTS_BEFORE - 25f && u < 0f && Math.abs(v) < 6f && Math.sin(p.heading) > 0.5f;
        }
        Club.lights(d, p != null ? p.speed : 0f, coming);
        if (!testing || testGate < Course.CLUB || testGate > Course.START) return;
        if (clubBike == null) clubBike = new Pickup(0f, 0f, (float) Math.PI * 0.5f, 0L, false, true);
        // the run: up the lane, round, on, out of sight a moment; again
        float g = Club.LOOP_G, r = Club.LOOP_R, v0 = CLUB_RIDE_SPEED;
        float tIn = CLUB_RIDE_FROM / v0, tOn = CLUB_RIDE_ON / v0;
        // the time round the loop, worked out by steps once
        if (clubRound <= 0f) {
            float a = 0f;
            while (a < 2f * Math.PI) {
                float vv = (float) Math.sqrt(Math.max(1f, v0 * v0 - 2f * g * r * (1f - (float) Math.cos(a))));
                a += vv / r * 0.01f;
                clubRound += 0.01f;
            }
        }
        float all = tIn + clubRound + tOn + CLUB_RIDE_REST, t = clubT % all;
        Pickup b = clubBike;
        b.tilt = 0f;
        if (t < tIn) {
            Club.onLoop(0f, clubAt);
            b.x = clubAt[0] - CLUB_RIDE_FROM + t * v0;
            b.z = clubAt[2];
            b.y = Club.ground(b.x, b.z);
        } else if (t < tIn + clubRound) {
            // round: how far, found from the time by the same steps
            float a = 0f, left = t - tIn;
            while (left > 0f && a < 2f * Math.PI) {
                float vv = (float) Math.sqrt(Math.max(1f, v0 * v0 - 2f * g * r * (1f - (float) Math.cos(a))));
                a += vv / r * Math.min(0.01f, left);
                left -= 0.01f;
            }
            Club.onLoop(a, clubAt);
            b.x = clubAt[0];
            b.y = clubAt[1];
            b.z = clubAt[2];
            b.tilt = a;
        } else if (t < tIn + clubRound + tOn) {
            Club.onLoop(2f * (float) Math.PI, clubAt);
            b.x = clubAt[0] + (t - tIn - clubRound) * v0;
            b.z = clubAt[2];
            b.y = Club.ground(b.x, b.z);
        } else return;
        b.heading = (float) Math.PI * 0.5f;
        b.draw(d, time);
        b.seat(clubAt);
        if (b.tilt != 0f) {
            b.tiltTurn(clubTurn);
            Frida.tilt = clubTurn;
            Frida.tiltAt[0] = b.x;
            Frida.tiltAt[1] = b.y;
            Frida.tiltAt[2] = b.z;
        }
        Frida.black = true;
        Frida.draw(d, clubAt[0], clubAt[1] - Runner.SEAT_DROP, clubAt[2], b.heading + (float) Math.PI, Runner.SIZE, Frida.SIT, 0f);
        Frida.black = false;
        Frida.tilt = null;
    }

    private float clubRound;

    /** For the stand: the drive test on its leg k, her scooter put at (x, z) heading h. */
    void standTestAt(int k, float x, float z, float h) {
        testGate = k;
        Pickup p = driving;
        if (p == null) {
            p = duty.scooter();
            if (p == null) return;
            getIn(p);
        }
        p.putAt(x, z, h);
        p.y = city.ground(x, z, 0.5f, 0.5f);
        runner.put(p.x, p.y, p.z, h);
        runner.recenter();
    }

    /** For the stand: the drive test begun at once, as if picked on home's screen. */
    void standTest() {
        openTest();
    }

    /** For the desktop stand: the drive test's briefing on home's screen, its sign of a question over it. */
    void standTestBrief() {
        dispatch = new Dispatch(host, Lang.lines("drivetest.brief", 0, null)).story(TEST_STORY);
    }

    /** The pickup she drives, if it is a duty pickup (what the jobs go by): not the yacht, not her scooter. */
    private Pickup truck() {
        return driving != null && driving.truck() ? driving : null;
    }

    private Pickup pickupAt(float x, float z) {
        Pickup best = null;
        float bd = 4f;
        for (Pickup p : duty.all) {
            float dd = (p.x - x) * (p.x - x) + (p.z - z) * (p.z - z);
            if (dd < bd) {
                bd = dd;
                best = p;
            }
        }
        return best;
    }

    /** Standing by a pickup a moment, on any side of it, she gets in. */
    private void getIn(float dt) {
        Runner r = runner;
        // with the box in her hands, or unpacking it, she does not get in: it goes in first;
        // nor on her way to a light's box, nor at it (her pickup is often left against the post)
        if (!dutyOut() || indoors != null || swapT >= 0f || show != null || r.inAir() || r.climbing() || lab != null && (lab.carrying() || lab.unpacking())
                || errand == ERRAND_BOX || stray != null && stray.atBox(r)) {
            doorWait = 0f;
            return;
        }
        for (Pickup p : duty.all) {
            if (p.apart(r.x, r.z) < p.reach(BY_IT) && Math.abs(r.y - p.y) < (p.boat ? BOARD_UP : 1f)) {
                // walked up against it, from any side or end: in at once; standing by it a moment: in
                float tx = p.x - r.x, tz = p.z - r.z, tm = (float) Math.sqrt(tx * tx + tz * tz);
                boolean into = r.speed > 0.4f && p.apart(r.x, r.z) < BY_TOUCH
                        && ((float) Math.sin(r.heading) * tx + (float) Math.cos(r.heading) * tz) > 0.45f * tm;
                // at the bed's back, or with a thing of a bed in her hands: only walked into, not stood by
                boolean bed = kit.held != Kit.NONE || behindBed(p);
                if (doorArmed && (into && !behindBed(p) || !bed && r.speed <= 1f && (doorWait += dt) > GET_IN_STAND)) getIn(p);
                return;
            }
        }
        doorWait = 0f;
        doorArmed = true;
    }

    private void getIn(Pickup p) {
        if (p == null || driving != null || lab != null && (lab.carrying() || lab.unpacking())) return;
        // at the heap, out to set the charge: not back in till it has gone off
        if (rescue != null && blastStage >= BLAST_TALK && blastStage <= BLAST_AFTER) return;
        // at the vets', taking the puppy in: not back in on her way to the door
        if (puppy != null && puppy.entering()) return;
        letGo();
        rail.reset();
        driving = p;
        p.driven = true;
        p.speed = 0f;
        duty.driven(p);
        wheelIn = brakeIn = 0f;
        doorWait = 0f;
        errand = NO_ERRAND;
        runner.stopLead();
        host.sound(Synth.DOOR, 0.5f, 0.9f);
        host.buzz(30);
        drive(0f);
    }

    /** Out of the pickup, by its door, or the other one if that side is shut in; it stays where it is. */
    private void getOut() {
        getOut(false);
    }

    /** Out of the pickup at its door; leapt out on the go (roll), it rolls on by itself till it stands. */
    private void getOut(boolean roll) {
        Pickup p = driving;
        if (p == null) return;
        letGo();
        exitWaiting = false;
        p.cap = -1f;
        driving = null;
        p.driven = false;
        if (roll) rolling = p;
        else p.speed = 0f;
        p.steer = 0f;
        if (p.boat) {
            ashore(p);
            return;
        }
        float[] q = {0f, 0f};
        p.door(0.9f, q);
        float ox = q[0], oz = q[1];
        if (city.push(q, 0.5f, p.y) || Math.abs(q[0] - ox) > 0.05f) {
            // the far side: as far out on the right
            float c = (float) Math.cos(p.heading), s = (float) Math.sin(p.heading);
            q[0] = p.x + c * (Pickup.HALF_WIDE + 0.9f) + s * Pickup.SEAT_Z;
            q[1] = p.z - s * (Pickup.HALF_WIDE + 0.9f) + c * Pickup.SEAT_Z;
        }
        runner.getOut(q[0], city.ground(q[0], q[1]), q[1], p.heading);
        if (!roll) duty.settle(p);
        doorArmed = false;
        runner.recenter();
        buttonHeld = true;
        host.sound(Synth.DOOR, 0.5f, 1.05f);
    }

    /**
     * A frame at the wheel: the pickup driven as the thumb on the steering wheel has it. Aside, the
     * wheel turns, gently near the middle, full over at the edge, the less the faster it goes; up,
     * the throttle, the higher the faster; down, the brake, the lower the harder, and held so
     * standing, it backs. In the middle, or let go: it rolls on and slows, the wheel coming back
     * straight. No hand of its own on the wheel: where it goes is the driver's.
     */
    private void drive(float dt) {
        Pickup p = driving;
        // off the round building's roof: on the parachute, carried down
        if (p.scooter && glideS < 0f && p.flying() && p.x > Tower.KICK_X1 - 0.5f && p.x < Tower.KICK_X1 + 6f
                && Math.abs(p.z - Tower.CZ) < 3f && p.y > Tower.ROOF) startGlide(p);
        // fallen into the canal in the motocross: lying there, the two come, the ropes, hauled up
        if (p.scooter && ropeT >= 0f) {
            ropeStep(dt, p);
            p.seat(seatAt);
            runner.ride(dt, city, p.x, p.y, p.z, p.heading, 0f, seatAt[0], seatAt[1], seatAt[2], 0f);
            return;
        }
        if (p.scooter && glideS >= 0f) {
            glideStep(dt, p);
            p.seat(seatAt);
            runner.ride(dt, city, p.x, p.y, p.z, p.heading, p.speed, seatAt[0], seatAt[1], seatAt[2], 0f);
            return;
        }
        // in the goods lift while it goes: held on its floor
        if (Tower.moving() && Tower.inCage(p.x, p.z, 0.3f)) {
            p.putAt(p.x, p.z, p.heading);
            p.speed = 0f;
            p.y = Tower.floor;
            p.seat(seatAt);
            runner.ride(dt, city, p.x, p.y, p.z, p.heading, 0f, seatAt[0], seatAt[1], seatAt[2], 0f);
            return;
        }
        // round the club's loop: carried round it, not driven
        if (p.scooter && loopRound < 0f && !p.flying() && p.speed > 2f && Club.near(p.x, p.z, 0f) && Club.atLoop(p.x, p.z, p.heading)) startLoop(p);
        if (p.scooter && loopRound >= 0f) {
            loopStep(dt, p);
            p.seat(seatAt);
            runner.ride(dt, city, p.x, p.y, p.z, p.heading, p.speed, seatAt[0], seatAt[1], seatAt[2], 0f);
            return;
        }
        boolean held = wheelFinger >= 0;
        float wheel = held ? wheelAxis() : 0f, pull = held ? pullAxis() : 0f;
        if (standAuto && testing && testGate == Course.VILLAGE && !p.scooter) {
            Pickup sc = duty.scooter();
            if (sc != null && Math.hypot(sc.x - p.x, sc.z - p.z) < 9f && Math.abs(p.speed) < 3f) {
                getOut();
                getIn(sc);
                return;
            }
        }
        if (standAuto && testing) {
            // the stand's rider: so much throttle, the wheel toward the navigator's next point (or the leg's place)
            Course.steer(testGate, p.x, p.y, p.z, testAt);
            float tx = testAt[0], tz = testAt[1];
            float lx = tx - p.x, lz = tz - p.z;
            if ((testGate < Course.CLUB || testGate == Course.TOWER && p.z < City.EDGE_J * City.CELL + 8f || testGate == Course.HOME) && lx * lx + lz * lz > 40f * 40f && nav.ahead(p.x, p.z, 7f, testAt)) {
                tx = testAt[0];
                tz = testAt[1];
            }
            float a = (float) Math.atan2(tx - p.x, tz - p.z) - p.heading;
            while (a > Math.PI) a -= 2f * (float) Math.PI;
            while (a < -Math.PI) a += 2f * (float) Math.PI;
            wheel = Math.max(-1f, Math.min(1f, a * 2.5f));
            pull = standAutoPull * testAt[2];
            // rolled as a ball: the finger pushes toward the way it should be rolling (the place at
            // so much of the top speed), as the eye looks
            if (ballOn(p)) {
                float l = (float) Math.hypot(lx, lz), want = Pickup.S_TOP * standAutoPull * testAt[2];
                float ux = (tx - p.x) / Math.max(l, 0.01f), uz = (tz - p.z) / Math.max(l, 0.01f);
                float ex = ux * want - (float) Math.sin(p.heading) * p.speed, ez = uz * want - (float) Math.cos(p.heading) * p.speed;
                float yaw = runner.eyeYaw, fx = (float) Math.sin(yaw), fz = (float) Math.cos(yaw);
                float m = Math.max(1f, (float) Math.hypot(ex, ez) / 4f);
                wheel = Math.max(-1f, Math.min(1f, (ex * fz - ez * fx) / 4f / m * 2f));
                pull = Math.max(-1f, Math.min(1f, (ex * fx + ez * fz) / 4f / m * 2f));
            }
            // stuck against something: back off a moment, the wheel the other way
            standStuck = Math.abs(p.speed) < 0.5f ? standStuck + 1f / 60f : Math.max(0f, standStuck - 1f / 60f);
            if (standStuck > 1f) {
                pull = -1f;
                wheel = -wheel;
                if (standStuck > 2f) standStuck = 0f;
            }
        }
        // coming up to the heap in the pass: the hands off, the wheel kept on the road, slowed to stand short of it
        if (rescue != null && blastStage == BLAST_STOP && p == blastOf) {
            float face = rescue.fall.pz - Rockfall.WALL_DEEP, d = Math.max(0.5f, face - (p.z + Pickup.HALF_LONG) - BLAST_GAP);
            float need = p.speed * p.speed / (2f * d);
            pull = p.speed > 0.2f ? -Math.min(1f, Math.max(0.15f, need / Pickup.BRAKE)) : 0f;
            float a = (float) Math.atan2(City.routeX(p.z + 8f) - p.x, 8f) - p.heading;
            while (a > Math.PI) a -= 2f * (float) Math.PI;
            while (a < -Math.PI) a += 2f * (float) Math.PI;
            wheel = Math.max(-1f, Math.min(1f, a * 2.5f));
            standStuck = 0f;
        }
        // the village's feast being shown: the hands off, the brake on
        if (feastT >= 0f) {
            wheel = 0f;
            pull = p.speed > 0.3f ? -1f : 0f;
            standStuck = 0f;
        }
        brakeIn = Math.max(0f, -pull);
        boolean go = pull > 0f;
        // in the town no faster than its streets take; out on the road, all it has
        boolean town = p.z < City.EDGE_J * City.CELL + City.CURB;
        float top = p.boat ? Pickup.SEA_TOP : town ? TOWN_TOP : Pickup.VMAX;
        if (p.scooter) top = Math.min(top, Pickup.S_TOP);
        // the club's track: clay, sand, a puddle slow it each its way; a puddle splashes
        if (p.scooter && Club.near(p.x, p.z, 0f)) {
            top *= Club.grip(p.x, p.z);
            boolean wet = Club.made(p.x, p.z) == Club.PUDDLE && !p.flying();
            if (wet && !inPuddle) host.sound(Synth.SPLASH, 0.5f, 1.2f);
            inPuddle = wet;
        }
        p.cap = go ? top * (CAR_CRAWL + (1f - CAR_CRAWL) * pull) : top;
        wheelIn = wheel;
        runner.aboard = false;
        if (p.boat) {
            sail(dt, p, go, wheel);
            return;
        }
        // a street lamp in the way, going fast enough: down it goes, the pickup hardly slowed (not by a scooter)
        if (p.truck() && Math.abs(p.speed) > Cars.RAM_FROM) {
            float fx = (float) Math.sin(p.heading), fz = (float) Math.cos(p.heading), sg = Math.signum(p.speed);
            float reach = Pickup.ENDS + Pickup.END_R * 0.6f + Math.abs(p.speed) * dt;
            if (city.fell(p.x + fx * sg * reach, p.z + fz * sg * reach, Pickup.END_R + 0.25f, fellAt)) {
                felled.fell(fellAt[0], fellAt[1], fx * sg, fz * sg, city);
                p.speed *= 0.93f;
                host.sound(Synth.CLANG, 0.8f, 0.8f);
                host.sound(Synth.GLASS, 0.4f, 1.2f);
                host.buzz(40);
                walkers.alarm(fellAt[0], fellAt[1], 8f);
                pets.alarm(fellAt[0], fellAt[1], 8f);
            }
            // a light's post: it stands, but its lights go wrong (between jobs, once the light's job is behind her)
            if (free && fault == null && passed(14) && strays(Fault.HERS) < STRAYS_HERS
                    && Crossings.postAt(p.x + fx * sg * reach, p.z + fz * sg * reach, Pickup.END_R + 0.3f, postHit)) {
                addStray((int) postHit[0], (int) postHit[1], Fault.HERS);
                host.sound(Synth.CLANG, 0.9f, 0.7f);
                host.sound(Synth.GLASS, 0.4f, 1.1f);
                host.buzz(50);
                walkers.alarm(postHit[2], postHit[3], 8f);
                pets.alarm(postHit[2], postHit[3], 8f);
            }
        }
        // a car parked at the curb in the way: off it goes, as one in the traffic does (not for a scooter)
        if (p.truck() && Math.abs(p.speed) > Cars.RAM_FROM) {
            float fx = (float) Math.sin(p.heading), fz = (float) Math.cos(p.heading), sg = Math.signum(p.speed);
            float reach = Pickup.ENDS + Pickup.END_R * 0.6f + Math.abs(p.speed) * dt;
            float hx = p.x + fx * sg * reach, hz = p.z + fz * sg * reach;
            if (city.unpark(hx, hz, Pickup.END_R * 0.5f, parkedAt)) {
                cars.unparked(parkedAt[0], parkedAt[1], parkedAt[2], (int) parkedAt[3], Float.floatToIntBits(parkedAt[4]),
                        fx * sg, fz * sg, Math.abs(p.speed), hx, hz);
                unparkedHere(parkedAt[0], parkedAt[1]);
            }
        }
        if (rescue != null) rescue.ram(p, dt);
        else if (debris != null) debris.ram(p, dt);
        int ramsWere = cars.rams;
        // the skid being put in its bed at the workshop: it stands
        boolean kept = mend != null && mend.holdsVan() || tow != null && tow.holds(p);
        if (kept) p.speed = 0f;
        // the motocross on the scooter: rolled under the finger as a steel ball; the canal's kicker
        // not flown for her then (she may fall in: the two pull her out)
        boolean ball = ballOn(p) && !kept;
        if (ball) ballStep(dt, p, wheel, pull, top);
        boolean carried = p.scooter && (!ball && trailCarry(p, dt) || kickCarry(p, dt));
        p.ball = ball && !carried;
        p.drive(dt, go && !kept || carried, kept ? 0f : wheel, kept ? 1f : carried ? 0f : brakeIn, false, city, cars, walkers);
        p.ball = false;
        if (carried && (ball || !trailCarry(p, 0f))) kickCarry(p, 0f);
        // a scooter down again after flying: the jolt, and for a long enough flight, likes
        if (p.landed > 0f) {
            float t = p.landed;
            p.landed = 0f;
            host.sound(Synth.GROUND, Math.min(1f, 0.3f + t * 0.5f), 0.8f);
            host.buzz(20 + Math.round(Math.min(60f, t * 60f)));
            if (t >= SCOOTER_AIR) like(Math.min(STUNT_MOST, Math.round(SCOOTER_STUNT_LIKES * t * t)), Math.min(STUNT_HEARTS_MOST, 3 + Math.round(5f * t)));
        }
        if (cars.rams != ramsWere) {
            // a car rammed: a jolt in the hand, the people off, as far as the blow was hard (a
            // knock in passing startles only those beside it, and those on the benches sit on);
            // the pickup, not a scratch
            p.speed *= 0.9f;
            host.buzz(60 + Math.round(60f * cars.ramHard));
            walkers.alarm(cars.ramX, cars.ramZ, RAM_SCARE_NEAR + (RAM_SCARE_FAR - RAM_SCARE_NEAR) * cars.ramHard,
                    cars.ramHard >= RAM_SCARE_SEATED);
            pets.alarm(cars.ramX, cars.ramZ, 10f);
            cars.alarm(cars.ramX, cars.ramZ, 14f);
        }
        // the wheel straight (let go, or held in its middle): a car a little off the street's way
        // finds it, as a car's wheels do; anything more is the driver's
        float let = 1f - Math.min(1f, Math.abs(p.steer) / SETTLE_WHEEL);
        if (let > 0f && Math.abs(p.speed) > 3f) {
            float d;
            if (p.z > City.EDGE_J * City.CELL + City.CURB) {
                // out of the town: along the road out, if it is on it or near, the way it runs here
                d = 9f;
                float round = Circus.round(p.x, p.z);
                if (!Float.isNaN(round) || Math.abs(p.x - City.routeX(p.z)) < City.ROUTE_HALF + 6f && p.z < City.VILLAGE_Z - City.SQUARE_HALF
                        && p.z > Circus.exitZ(Circus.GREAT)) {
                    // round a ring, its way round; on the road out, the way it runs
                    float run = !Float.isNaN(round) ? round : (float) Math.atan2(City.routeX(p.z + 1f) - City.routeX(p.z - 1f), 2f);
                    for (int back = 0; back < 2; back++) {
                        float to = run + back * (float) Math.PI, e = to - p.heading;
                        while (e > Math.PI) e -= 2f * (float) Math.PI;
                        while (e < -Math.PI) e += 2f * (float) Math.PI;
                        if (Math.abs(e) < Math.abs(d)) d = e;
                    }
                }
            } else {
                float q = (float) Math.PI * 0.5f;
                d = Math.round(p.heading / q) * q - p.heading;
            }
            if (Math.abs(d) < SETTLE_WITHIN) p.heading += d * Math.min(1f, dt * SETTLE_RATE * let);
        }
        p.seat(seatAt);
        runner.ride(dt, city, p.x, p.y, p.z, p.heading, p.speed, seatAt[0], seatAt[1], seatAt[2], p.steer);
        if (Cockpit.ON) cockpit.follow(dt, p);
    }

    /** Her own eyes at the wheel (see Cockpit). */
    final Cockpit cockpit = new Cockpit();

    /** The eye is in her head at the wheel now: a pickup, not the yacht, and no dispatch's screen over it. */
    boolean fromSeat() {
        return Cockpit.ON && dispatch == null && driving != null && driving.truck() && standEye == null && roadT < 0f && !(tow != null && tow.tying());
    }

    // ---- the mountain road by car, shown as a scene: the road so long, seconds; the pickup rolls
    // on out of it so fast ----
    static final float ROAD_S = 6.5f, ROAD_ROLL = 8f;
    /** The share of the road's time the eye takes going out of the cab (and back into it); how fast the pickup turns with the bends. */
    static final float ROAD_EYE_EASE = 0.3f, ROAD_HEAD = 10f;
    /** Past the road's end at the start no further than so much (meters). */
    static final float ROAD_FROM = 20f;

    /** The way round from one heading to another, the short way: -pi to pi. */
    static float turnTo(float from, float to) {
        float d = to - from;
        while (d > Math.PI) d -= 2f * (float) Math.PI;
        while (d < -Math.PI) d += 2f * (float) Math.PI;
        return d;
    }
    /** The scene: seconds into it (less than nothing: none); up the mountain or down it. */
    float roadT = -1f;
    private boolean roadUp;
    private float roadWasX, roadWasZ, roadHead, roadFrom, roadW;
    private final float[] roadAt = new float[4], roadEye = new float[5];
    /** The eye the last frame was shot from: x, y, z, yaw, pitch. */
    final float[] eyeShot = new float[5];

    /**
     * At the wheel: through the arch at the road's foot, going up it, or off the deck into the
     * road's top end, going down it: the scene of the drive starts.
     */
    private void roadCue() {
        Pickup p = driving;
        float wx = roadWasX, wz = roadWasZ;
        roadWasX = p.x;
        roadWasZ = p.z;
        float fx = (float) Math.sin(p.heading), fz = (float) Math.cos(p.heading);
        if (Math.abs(p.x - Mountain.MX) < Mountain.HALF + 3f && wz < Mountain.ARCH_Z && p.z >= Mountain.ARCH_Z && fz > 0.3f && p.speed > 1f) {
            roadUp = true;
            roadT = 0f;
        } else if (Math.abs(p.z - Mountain.AISLE_Z) < Mountain.HALF + 1.5f && wx < Mountain.DECK_X1 - 2f && p.x >= Mountain.DECK_X1 - 2f && fx > 0.3f
                && p.speed > 1f && Math.abs(p.y - Mountain.TOP) < 3f) {
            roadUp = false;
            roadT = 0f;
        }
        if (roadT >= 0f) host.sound(Synth.CHIME, 0.25f, 0.7f);
    }

    // the eye on the drive, from the side: so far out from the mountain past the pickup, so high
    // over it; up on the deck, where it watches the pickup backed into its space from (across from
    // the space, up, back along the aisle toward the road)
    static final float ARC_OUT = 42f, ARC_UP = 22f, PARK_EYE_X = 7f, PARK_EYE_Y = 7.5f, PARK_EYE_Z = -10.5f;
    /** On the deck, a breath standing, then so long backing into the space; so fast at most (m/s). */
    static final float PARK_WAIT = 0.4f, PARK_S = 3.4f, PARK_ROLL = 4.5f;
    /** Parked, so long seen standing before the eye goes back; how long it takes going back into her head. */
    static final float PARK_HOLD = 0.7f, ROAD_BACK = 1.3f;
    /** Before the road's end, so long for the eye to come round onto the deck. */
    static final float PARK_EYE_IN = 1.4f;
    /** The space she backs into at the top (-1: none free, the drive ends in the aisle), and where she backs from. */
    private int roadSpace = -1;
    private float parkX0, parkZ0;

    /** How long the scene is, all of it: the road, and up on the deck the parking. */
    private float roadLength() {
        return ROAD_S + (roadUp && roadSpace >= 0 ? PARK_WAIT + PARK_S + PARK_HOLD + ROAD_BACK : 0f);
    }

    /** A free space on the deck with no pickup standing in it, or -1. */
    private int parkSpace() {
        for (int k = 0; k < Mountain.SPACES; k++) {
            if (Mountain.taken(k)) continue;
            float x = Mountain.spaceX(k), z = Mountain.spaceZ(k);
            boolean clear = true;
            for (Pickup q : duty.all) {
                if (q == driving) continue;
                float dx = q.x - x, dz = q.z - z;
                if (dx * dx + dz * dz < 3.5f * 3.5f) clear = false;
            }
            if (clear) return k;
        }
        return -1;
    }

    /**
     * The scene on: the pickup carried along the road, up or down, eased in and out; going up, on
     * the deck it stops, then backs round into a free space, nose to the aisle; then it is hers.
     */
    private void roadStep(float dt) {
        Pickup p = driving;
        if (p == null) {
            roadT = -1f;
            return;
        }
        boolean first = roadT <= 0f;
        float len = Mountain.wayLength();
        if (first) {
            // already a little way past the road's end: from there on, no step back to it
            Mountain.wayAt(roadUp ? 0f : len, roadAt);
            float dx = p.x - roadAt[0], dz = p.z - roadAt[2];
            roadFrom = Math.min(ROAD_FROM, (float) Math.sqrt(dx * dx + dz * dz));
            roadHead = p.heading;
            roadSpace = roadUp ? parkSpace() : -1;
        }
        roadT += dt;
        float total = roadLength(), ease = ROAD_EYE_EASE * ROAD_S;
        // the eye: out of the cab and round to the side at first, back into it at the very end
        float a = Math.min(1f, Math.min(roadT / ease, (total - roadT) / (roadUp && roadSpace >= 0 ? ROAD_BACK : ease)));
        a = Math.max(0f, a);
        roadW = a * a * (3f - 2f * a);
        if (roadT <= ROAD_S) {
            float u = Math.min(1f, roadT / ROAD_S), e = u * u * (3f - 2f * u), on = roadFrom + e * (len - roadFrom);
            Mountain.wayAt(roadUp ? on : len - on, roadAt);
            p.x = roadAt[0];
            p.y = roadAt[1];
            p.z = roadAt[2];
            float along = roadUp ? roadAt[3] : roadAt[3] + (float) Math.PI;
            // the pickup turns with the road's bends, eased
            roadHead += turnTo(roadHead, along) * Math.min(1f, dt * ROAD_HEAD);
            roadHead = turnTo(0f, roadHead);
            p.heading = roadHead;
            p.speed = ROAD_ROLL;
            parkX0 = p.x;
            parkZ0 = p.z;
        } else {
            // on the deck: a breath standing, then back round into the space
            float pt = roadT - ROAD_S, sx = Mountain.spaceX(roadSpace), sz = Mountain.spaceZ(roadSpace);
            float side = sz > Mountain.AISLE_Z ? 1f : -1f;
            p.y = Mountain.TOP;
            if (pt < PARK_WAIT) {
                p.speed = 0f;
            } else {
                float v = Math.min(1f, (pt - PARK_WAIT) / PARK_S), e = v * v * (3f - 2f * v);
                // a curve from where it stopped to the space: first along the aisle, last straight into it
                float x0 = parkX0, z0 = parkZ0, x1 = parkX0 + 6f, z1 = parkZ0;
                float x2 = sx, z2 = sz - side * 4.5f, x3 = sx, z3 = sz;
                float m = 1f - e;
                p.x = m * m * m * x0 + 3f * m * m * e * x1 + 3f * m * e * e * x2 + e * e * e * x3;
                p.z = m * m * m * z0 + 3f * m * m * e * z1 + 3f * m * e * e * z2 + e * e * e * z3;
                float tx = 3f * m * m * (x1 - x0) + 6f * m * e * (x2 - x1) + 3f * e * e * (x3 - x2);
                float tz = 3f * m * m * (z1 - z0) + 6f * m * e * (z2 - z1) + 3f * e * e * (z3 - z2);
                // backing: the nose the other way from where it goes
                if (tx * tx + tz * tz > 1e-6f) p.heading = (float) Math.atan2(-tx, -tz);
                p.speed = -PARK_ROLL * (float) Math.sin(Math.PI * v);
            }
        }
        p.steer = 0f;
        p.seat(seatAt);
        runner.ride(dt, city, p.x, p.y, p.z, p.heading, p.speed, seatAt[0], seatAt[1], seatAt[2], 0f);
        if (roadT >= total) {
            // hers again, the eye back in her head; standing, if it was parked
            if (roadSpace >= 0 && roadUp) p.speed = 0f;
            roadT = -1f;
            roadWasX = p.x;
            roadWasZ = p.z;
            cockpit.reset();
        }
    }

    /**
     * The eye on the drive: hers at the wheel at first, then out and up to the side of the pickup,
     * out from the mountain over the slope, so the road is seen going round with the pickup on it,
     * the eye swinging round the mountain after it; on the deck round to where the space is seen,
     * the pickup backing into it; at the end into her head again, so it comes out of the scene
     * without a cut.
     */
    private void roadEye(Runner r) {
        Pickup p = driving;
        float w = roadW;
        // from the side: out from the mountain's middle past the pickup
        float ox = p.x - Mountain.MX, oz = p.z - Mountain.MZ, ol = (float) Math.sqrt(ox * ox + oz * oz);
        if (ol < 1f) {
            ox = 0f;
            oz = -1f;
        } else {
            ox /= ol;
            oz /= ol;
        }
        float hx = p.x + ox * ARC_OUT, hy = p.y + ARC_UP, hz = p.z + oz * ARC_OUT;
        if (roadUp && roadSpace >= 0) {
            // round onto the deck, the space before the eye
            float k = Math.max(0f, Math.min(1f, (roadT - (ROAD_S - PARK_EYE_IN)) / (PARK_EYE_IN + PARK_WAIT + PARK_S * 0.3f)));
            k = k * k * (3f - 2f * k);
            float sx = Mountain.spaceX(roadSpace), sz = Mountain.spaceZ(roadSpace);
            float side = sz > Mountain.AISLE_Z ? 1f : -1f;
            float px = sx + PARK_EYE_X, py = Mountain.TOP + PARK_EYE_Y, pz = Mountain.AISLE_Z + side * PARK_EYE_Z;
            hx += (px - hx) * k;
            hy += (py - hy) * k;
            hz += (pz - hz) * k;
        }
        // low: her own eyes in the cab
        cockpit.place(p);
        float[] c = cockpit.eye;
        // up out of the cab first, then out to the side (and the other way round coming back), so
        // the eye goes over the pickup, not through it
        float wy = roadRise(), wh = w * w;
        float ex = c[0] + (hx - c[0]) * wh, ey = c[1] + (hy - c[1]) * wy, ez = c[2] + (hz - c[2]) * wh;
        // what it looks at: the pickup, out of the cab; in it, the way ahead as she sees it
        float cp = (float) Math.cos(c[4]);
        float ax = c[0] + (float) Math.sin(c[3]) * cp * 30f, ay = c[1] + (float) Math.sin(c[4]) * 30f, az = c[2] + (float) Math.cos(c[3]) * cp * 30f;
        float tx = ax + (p.x - ax) * w, ty = ay + (p.y + 1.2f - ay) * w, tz = az + (p.z - az) * w;
        float lx = tx - ex, ly = ty - ey, lz = tz - ez;
        roadEye[0] = ex;
        roadEye[1] = ey;
        roadEye[2] = ez;
        roadEye[3] = (float) Math.atan2(lx, lz);
        roadEye[4] = (float) Math.atan2(ly, Math.sqrt(lx * lx + lz * lz));
    }

    /** How far up out of the cab the drive's eye is: ahead of the rest of its way out. */
    private float roadRise() {
        float k = Math.min(1f, roadW * 2.5f);
        return k * k * (3f - 2f * k);
    }

    /** Whether the eye of the drive's scene is still in her head (the pickup drawn as from inside). */
    private boolean roadInCab() {
        return roadT >= 0f && roadRise() < 0.03f;
    }

    /** The ring at the wheel, coloured for what she is about: the hunt coral, the folder turquoise, a delivery amber, free cream. */
    private int ringTint() {
        if (free) return DrawList.TINT_CREAM;
        if (rescue != null) return DrawList.TINT_GREEN;
        if (puppy != null) return DrawList.TINT_TURQUOISE;
        if (tow != null) return DrawList.TINT_AMBER;
        if (archive != null || mend != null || port != null || lab != null || cherry != null || arcade != null || rink != null) return DrawList.TINT_TURQUOISE;
        if (fault != null) return DrawList.TINT_AMBER;
        if (museum != null) return DrawList.TINT_CORAL;
        if (concert != null) return DrawList.TINT_CREAM;
        if (delivery != null) return DrawList.TINT_AMBER;
        if (folder != null) return DrawList.TINT_TURQUOISE;
        return DrawList.TINT_CORAL;
    }

    // the thumb on the steering wheel, as parts of so far aside from where it came down: no turn
    // within so far, then more and more (so steep a curve) to full over at the edge
    static final float CAR_DEAD = 0.08f, CAR_CURVE = 1.4f, CAR_R = 50f;
    /** Up or down, nothing within so far; the throttle barely touched, so much of the top (a crawl). */
    static final float CAR_PULL_DEAD = 0.2f, CAR_CRAWL = 0.2f;
    /** In the town, the fastest it goes (meters a second); out on the road, its top. */
    static final float TOWN_TOP = 22f;
    /** The steering wheel at rest, where the left thumb would come down: across, up from the bottom. */
    static final float WHEEL_REST_X = 78f, WHEEL_REST_UP = 96f;

    /** The steering wheel as the thumb has it aside: -1 (full left) to 1. */
    private float wheelAxis() {
        float v = Math.max(-1f, Math.min(1f, (carTX - carCX) / CAR_R)), a = Math.abs(v);
        return a < CAR_DEAD ? 0f : Math.signum(v) * (float) Math.pow((a - CAR_DEAD) / (1f - CAR_DEAD), CAR_CURVE);
    }

    /**
     * The same thumb up or down: 1 (the throttle full) to -1 (the brake full), nothing within its
     * own middle, wider than the wheel's, so a thumb turning the wheel does not touch the throttle.
     */
    private float pullAxis() {
        float v = Math.max(-1f, Math.min(1f, (carCY - carTY) / CAR_R)), a = Math.abs(v);
        return a < CAR_PULL_DEAD ? 0f : Math.signum(v) * (a - CAR_PULL_DEAD) / (1f - CAR_PULL_DEAD);
    }

    // the steering wheel drawn by the finger: half its size, frame pixels; turned so far at full lock (radians)
    static final float WHEEL_HALF = 132f, WHEEL_TURNS = 2.2f;           // the ring at the wheel, its radius: wider than her stick on foot
    /** The thumb's middle (what the wheel turns from) kept so far in from the frame's edges, room for its reach. */
    static final float STEER_MARGIN = 56f;
    /** How strongly the wheel shows at rest, the thumb off it. */
    static final float WHEEL_RESTING = 0.25f;
    /** How strongly the wheel shows while the thumb is on it: the pickup under it seen through. */
    static final float WHEEL_SEEN = 0.45f;

    /** Where the wheel is drawn, across: by the thumb's middle, kept in from the sides so most of it shows. */
    private float wheelDrawX(float x) {
        float m = WHEEL_HALF * 0.85f;
        return Math.max(Math.min(m, W * 0.5f), Math.min(Math.max(W - m, W * 0.5f), x));
    }

    /** Where the wheel is drawn, down: by the thumb's middle, kept up from the bottom so most of it shows. */
    private float wheelDrawY(float y) {
        return Math.max(h * 0.3f, Math.min(h - WHEEL_HALF * 0.85f, y));
    }
    static final float SETTLE_RATE = 3.5f;     // how fast it settles along the street, the wheel let be
    final Felled felled = new Felled();
    private final float[] postHit = new float[4];
    private boolean swungSeen;
    private int rescueHits;
    // parked cars rammed off their curbs: where each stood, put back once she is far off
    private final float[] parkedAt = new float[5], unparkedX = new float[24], unparkedZ = new float[24];
    private int unparkedN;

    private void unparkedHere(float x, float z) {
        if (unparkedN == unparkedX.length) {
            city.repark(unparkedX[0], unparkedZ[0]);
            System.arraycopy(unparkedX, 1, unparkedX, 0, unparkedN - 1);
            System.arraycopy(unparkedZ, 1, unparkedZ, 0, unparkedN - 1);
            unparkedN--;
        }
        unparkedX[unparkedN] = x;
        unparkedZ[unparkedN] = z;
        unparkedN++;
    }

    /** The parked cars rammed off put back at their curbs once she is far from where they stood. */
    private void reparkFar() {
        for (int k = unparkedN - 1; k >= 0; k--) {
            float dx = unparkedX[k] - runner.x, dz = unparkedZ[k] - runner.z;
            if (dx * dx + dz * dz < 230f * 230f) continue;
            city.repark(unparkedX[k], unparkedZ[k]);
            unparkedN--;
            unparkedX[k] = unparkedX[unparkedN];
            unparkedZ[k] = unparkedZ[unparkedN];
        }
    }
    private final float[] fellAt = new float[2];
    static final float SETTLE_WITHIN = 0.2f;   // radians off a street's way, at most, for the pickup to settle along it
    static final float SETTLE_WHEEL = 0.05f;   // turned so far or more, it is let go its own way
    private float carCX, carCY, carTX, carTY;

    /**
     * The thumb at the wheel: the steering wheel, its middle where the thumb came down, anywhere
     * but on a button; the pause; the way out.
     */
    private void carTouch(int type, int id, float x, float y) {
        if (type == DOWN && paused) {
            if (!pauseRow(x, y)) paused = false;
            return;
        }
        if (type == DOWN && onButton(x, y, pauseX(), pauseY())) {
            paused = true;
            letGo();
            return;
        }
        if (type == DOWN && onLiftButton(x, y)) {
            boolean going = Math.abs(driving.speed) > STOPPED;
            if (exitWaiting) {
                // touched again while it waits: not after all
                exitWaiting = false;
                host.buzz(10);
                return;
            }
            if (going && wheelOverExit()) {
                // the wheel over the way out: a thumb there may be after the wheel; out once it stands
                exitWaiting = true;
                host.buzz(12);
                return;
            }
            // the wheel clear of it: out now, on the go if it goes, the pickup rolling on
            getOut(going);
            // one finger to play: this one is the lead now, so its lifting is the button's
            if (Runner.classic) leadFinger = id;
            return;
        }
        if (type == DOWN) {
            if (wheelFinger >= 0) return;
            wheelFinger = id;
            float m = STEER_MARGIN;
            carCX = Math.max(m, Math.min(W - m, x));
            carCY = Math.max(h * 0.3f, Math.min(h - m, y));
            carTX = x;
            carTY = y;
        } else if (type == MOVE) {
            if (id == wheelFinger) {
                carTX = x;
                carTY = y;
            }
        } else if (type == UP) {
            if (id == wheelFinger) wheelFinger = -1;
        }
    }

    // ---- errands: a sign touched, she goes where it says by herself ----
    static final int NO_ERRAND = 0, ERRAND_CLIMB = 1, ERRAND_UP = 2, ERRAND_DOWN = 3, ERRAND_DRIVE = 4, ERRAND_THROUGH = 5, ERRAND_SOFA = 6,
            ERRAND_FLY = 8, ERRAND_SEAT = 9, ERRAND_PASSENGER = 10, ERRAND_BOX = 11, ERRAND_STAIR = 12, ERRAND_BOARD = 13, ERRAND_SOFIA = 14, ERRAND_CHESS = 15;
    private boolean errandIn;                  // through a house: she has been inside
    static final int MARK_PICKUP = 4;          // a sign's kind beside the town's (see City.marks)
    static final int MARK_SOFA = 7;            // the sign over home's sofa
    static final int MARK_COPTER = 8;          // the sign over a helicopter she may get into
    /** The folder's sign floats so high over it. */
    static final float FOLDER_SIGN_UP = 1.3f;
    /** The helicopter's sign hangs so high over its roof (over the blade's sweep). */
    static final float COPTER_SIGN_UP = 1.4f;
    private Pickup errandPickup;
    private int errand;
    private float errandX, errandZ, errandFor;
    private final float[] errandLadder = new float[6], way = new float[2];
    /** On the way to the garage's door first, for one inside it. */
    private boolean errandGarage;

    /** For the desktop stand: where on the glass the nearest sign of a kind was drawn (x, y); false if none was. */
    boolean signOnGlass(int which, float[] out) {
        for (int i = 0; i < shownN; i++)
            if ((int) shown[i * 10 + 3] == which) {
                out[0] = shown[i * 10];
                out[1] = shown[i * 10 + 1];
                return true;
            }
        return false;
    }

    /** Whether she is on an errand a sign sent her on. */
    boolean onErrand() {
        return errand != NO_ERRAND;
    }

    // ---- the sign over home's sofa ----
    static final float SOFA_SIGN_Y = 2.4f;   // over the floor

    /**
     * The sign over home's sofa, the game kept, drawn and kept for the finger (the only sign
     * indoors), while nothing is going on that sitting down would cut short.
     */
    private void sofaSign(DrawList d) {
        shownN = 0;
        if (!sofaOffered() || d.badgeN >= DrawList.BADGE_MAX - 3) return;
        Indoors in = indoors;
        float sx = in.wx(in.sofaU, in.sofaV), sz = in.wz(in.sofaU, in.sofaV);
        float bob = 0.08f * (float) Math.sin(time * 2.2f);
        if (!d.project(sx, Indoors.FLOOR + SOFA_SIGN_Y + bob, sz, markAt) || markAt[2] < 0.5f) return;
        if (markAt[0] < -20f || markAt[0] > W + 20f || markAt[1] < -20f || markAt[1] > h + 20f) return;
        float size = Math.max(9f, Math.min(18f, W * 1.6f * 0.75f / markAt[2]));
        boolean mine = errand == ERRAND_SOFA;
        d.badge(markAt[0], markAt[1], size, Badges.SAVE, 0.9f, mine ? 0.6f + 0.4f * (float) Math.sin(time * 8f) : 0f);
        float[] o = shown;
        o[0] = markAt[0];
        o[1] = markAt[1];
        o[2] = size;
        o[3] = Badges.SAVE;
        o[4] = 1f;
        o[5] = sx;
        o[6] = sz;
        o[7] = 0f;
        o[8] = 0f;
        o[9] = MARK_SOFA;
        shownN = 1;
    }

    /** Over the green brum's book, in the old flat: its sign, after the sofa's (none there). */
    private void bookSign(DrawList d) {
        Indoors in = indoors;
        if (in == null || !in.oldFlat || dispatch != null || swapT >= 0f || paused || book != null) return;
        if (d.badgeN >= DrawList.BADGE_MAX - 3 || shownN >= 16) return;
        float bob = 0.08f * (float) Math.sin(time * 2.2f + 1f);
        if (!d.project(bookAt[0], bookAt[1] + BOOK_SIGN_UP + bob, bookAt[2], markAt) || markAt[2] < 0.5f) return;
        if (markAt[0] < -20f || markAt[0] > W + 20f || markAt[1] < -20f || markAt[1] > h + 20f) return;
        float size = Math.max(9f, Math.min(18f, W * 1.6f * 0.75f / markAt[2]));
        d.badge(markAt[0], markAt[1], size, Badges.BOOK, 0.9f, 0f);
        int o = shownN * 10;
        shown[o] = markAt[0];
        shown[o + 1] = markAt[1];
        shown[o + 2] = size;
        shown[o + 3] = Badges.BOOK;
        shown[o + 4] = 1f;
        shown[o + 5] = bookAt[0];
        shown[o + 6] = bookAt[2];
        shown[o + 7] = 0f;
        shown[o + 8] = 0f;
        shown[o + 9] = MARK_BOOK;
        shownN++;
    }

    static final int MARK_BOOK = 9;            // the sign over the green brum's book
    static final int MARK_CHAIR = 10;          // the sign over her chair in the concert hall
    static final int MARK_STAIR = 16;          // the sign at the winding stair in the old flat and the hall over it
    static final int MARK_CHESS = 19;          // the sign over Jose's table on the market
    static final int MARK_SOFIA = 18;          // the sign over Sofia's little table, or the dominoes', no job on
    static final int MARK_BOARD = 17;          // the sign over the draughts on the archive's counter
    static final int MARK_HALL_LIFT = 11;      // the sign over the lift's doors in the town hall's hall
    static final int MARK_PASSENGER = 12;      // the sign over a helicopter someone else flies: a seat beside him
    static final int MARK_FOLDER = 13;         // the sign over the folder on its roof, she near it there
    static final int MARK_CONSOLE = 14;        // the sign over the stock's console, the way to it cleared: the loading
    static final int MARK_STRAY = 15;          // the screwdriver's sign over the box of a light gone wrong between jobs
    /** How high over the pavement the screwdriver's sign hangs over a light's box. */
    static final float STRAY_SIGN_UP = 2.9f;
    /** Where she stands to open a light's box: so far out from it, toward the pavement. */
    static final float BOX_STAND = 1.0f;
    /** Those two indoor signs hang so high over the floor. */
    static final float ROOM_SIGN_Y = 2.6f;

    /**
     * The one more sign a room may have, after the sofa's and the book's: over her chair in the
     * concert hall while it waits for her, lit; over the lift's doors in the town hall's hall (the
     * street door there is only a door: the lift is inside).
     */
    private void roomSign(DrawList d) {
        Indoors in = indoors;
        if (in == null || swapT >= 0f || paused || d.badgeN >= DrawList.BADGE_MAX - 3 || shownN >= 16) return;
        float sx, sz;
        int pic, kind;
        if (in.concert) {
            Concert co = hall();
            if (co == null || co.seated || !co.lit() || co.step == Concert.DONE) return;
            sx = in.wx(Concert.CHAIR_U, Concert.CHAIR_V);
            sz = in.wz(Concert.CHAIR_U, Concert.CHAIR_V);
            pic = Badges.SEAT;
            kind = MARK_CHAIR;
        } else if (in.stock) {
            // the console's, once the way to it is cleared, while the load waits for it
            if (!in.stockCleared || delivery == null || delivery.docked == null || show != null || crates != null) return;
            sx = in.wx(in.consoleU, in.consoleV);
            sz = in.wz(in.consoleU, in.consoleV);
            pic = Badges.LOAD;
            kind = MARK_CONSOLE;
        } else if (in.townHall && in.hasLift) {
            float u = in.side * (in.half - 0.6f);
            sx = in.wx(u, in.liftV);
            sz = in.wz(u, in.liftV);
            pic = Badges.LIFT;
            kind = MARK_HALL_LIFT;
        } else if ((in.oldFlat || in.secret) && stairOpen() && !runner.winding()) {
            Winder.before(in, in.oldFlat, 0.9f, stairAt);
            sx = stairAt[0];
            sz = stairAt[1];
            pic = in.oldFlat ? Badges.UP : Badges.DOWN;
            kind = MARK_STAIR;
        } else return;
        roomSign(d, sx, Indoors.FLOOR + ROOM_SIGN_Y, sz, pic, kind);
    }

    /** The sign of the room's table game: over the archive's board; over Sofia's little table, or, she up there, over the dominoes. */
    private void tableSign(DrawList d) {
        Indoors in = indoors;
        if (in == null || table == null || tableOn || invite != null || swapT >= 0f || paused || d.badgeN >= DrawList.BADGE_MAX - 3 || shownN >= 16) return;
        if (tableKind == DRAUGHTS) roomSign(d, in.wx(DraughtsTable.U, DraughtsTable.V), Indoors.FLOOR + ROOM_SIGN_Y, in.wz(DraughtsTable.U, DraughtsTable.V), Badges.BOARD, MARK_BOARD);
        else if (sofiaUp) {
            // (up there with it, not seen through the floor)
            if (runner.y > Indoors.FLOOR + Rooms.GALLERY - 0.5f)
                roomSign(d, in.wx(DominoTable.u(in), DominoTable.V), Indoors.FLOOR + Rooms.GALLERY + 1.9f, in.wz(DominoTable.u(in), DominoTable.V), Badges.DOMINOES, MARK_SOFIA);
        } else if (runner.y < Indoors.FLOOR + 1f)
            roomSign(d, in.wx(-in.side * Rooms.TABLE_U, in.deskV), Indoors.FLOOR + 2.1f, in.wz(-in.side * Rooms.TABLE_U, in.deskV), Badges.DOMINOES, MARK_SOFIA);
    }

    /** A sign in a room at (sx, sy, sz), and where it is kept for the finger. */
    private void roomSign(DrawList d, float sx, float sy, float sz, int pic, int kind) {
        float bob = 0.08f * (float) Math.sin(time * 2.2f + 2f);
        if (!d.project(sx, sy + bob, sz, markAt) || markAt[2] < 0.5f) return;
        if (markAt[0] < -20f || markAt[0] > W + 20f || markAt[1] < -20f || markAt[1] > h + 20f) return;
        float size = Math.max(9f, Math.min(18f, W * 1.6f * 0.75f / markAt[2]));
        boolean mine = errand != NO_ERRAND && Math.abs(errandX - sx) < 0.1f && Math.abs(errandZ - sz) < 0.1f;
        d.badge(markAt[0], markAt[1], size, pic, 0.9f, mine ? 0.6f + 0.4f * (float) Math.sin(time * 8f) : 0f);
        int o = shownN * 10;
        shown[o] = markAt[0];
        shown[o + 1] = markAt[1];
        shown[o + 2] = size;
        shown[o + 3] = pic;
        shown[o + 4] = 1f;
        shown[o + 5] = sx;
        shown[o + 6] = sz;
        shown[o + 7] = 0f;
        shown[o + 8] = 0f;
        shown[o + 9] = kind;
        shownN++;
    }

    /** The helicopter with someone else at its controls she may take the seat beside him in: the archive's, on the roof. */
    private Copter seatOffered() {
        if (driving != null || indoors != null || swapT >= 0f || dispatch != null || piloting()) return null;
        return archive != null && archive.step == Archive.ROOF ? archive.copter : null;
    }
    /** The book's sign floats so high over it: over his head. */
    static final float BOOK_SIGN_UP = 2.1f;

    /** Whether the sign over home's sofa is shown: at home, up, no mission on, nothing on the screen. */
    private boolean sofaOffered() {
        Indoors in = indoors;
        return in != null && in.home && !in.seated && free && dispatch == null && swapT < 0f && !paused;
    }

    /** The sign under a finger that can be touched where she is: any out of doors, indoors only the sofa's. */
    private int signHere(float x, float y) {
        int sgn = signAt(x, y);
        if (sgn < 0 || indoors == null) return sgn;
        int kind = (int) shown[sgn * 10 + 9];
        return kind == MARK_SOFA || kind == MARK_BOOK || kind == MARK_CHAIR || kind == MARK_HALL_LIFT || kind == MARK_CONSOLE || kind == MARK_STAIR || kind == MARK_BOARD || kind == MARK_SOFIA ? sgn : -1;
    }

    /** For the desktop stand: a touch on the sign of a kind (see MARK_...), if it is there. */
    boolean standSign(int kind) {
        for (int i = 0; i < shownN; i++) if ((int) shown[i * 10 + 9] == kind) {
            float x = shown[i * 10], y = shown[i * 10 + 1];
            touch(DOWN, 0, x, y);
            touch(UP, 0, x, y);
            return true;
        }
        return false;
    }

    /** For the desktop stand: the stock from above, told; solved at once with its fewest moves, if asked. */
    String standCrates(boolean solve) {
        if (crates == null) return "no stock open";
        if (solve) crates.standSolve();
        return "stock: " + crates.moves + " moves of " + crates.fewest + (crates.done ? ", out" : "");
    }

    /** For the desktop stand: her at the wheel of the delivery's loaded pickup, where it stands. */
    void standGetInLoaded() {
        if (delivery != null && delivery.carrying != null && driving == null) getIn(delivery.carrying);
    }

    /** For the desktop stand: a touch on the sign over home's sofa, if it is there. */
    boolean standSofaSign() {
        for (int i = 0; i < shownN; i++) if ((int) shown[i * 10 + 9] == MARK_SOFA) {
            float x = shown[i * 10], y = shown[i * 10 + 1];
            touch(DOWN, 0, x, y);
            touch(UP, 0, x, y);
            return true;
        }
        return false;
    }

    /** The sign drawn last frame under a finger at (x, y), as its place in shown; -1 if none. */
    private int signAt(float x, float y) {
        int best = -1;
        float bd = 1e9f;
        for (int i = 0; i < shownN; i++) {
            int o = i * 10;
            float reach = Math.max(shown[o + 2], 14f) + 4f, dx = x - shown[o], dy = y - shown[o + 1], dd = dx * dx + dy * dy;
            if (dd < reach * reach && dd < bd) {
                bd = dd;
                best = i;
            }
        }
        return best;
    }

    /**
     * A sign touched: up a ladder (to its foot and up it), up by a lift (to its door, in, across
     * the hall into the cabin, and up), down by a lift (to the hut's door, in, down, across the
     * hall and out at the front).
     */
    private void errand(int i) {
        Runner r = runner;
        int o = i * 10;
        float mx = shown[o + 5], mz = shown[o + 6], nx = shown[o + 7], nz = shown[o + 8];
        int kind = (int) shown[o + 9];
        float facing = (float) Math.atan2(-nx, -nz);
        errandX = mx;
        errandZ = mz;
        errandFor = 0f;
        if (kind == MARK_BOOK) {
            // opened where it is: she need not go to it
            openBook();
            return;
        }
        if (kind == MARK_CONSOLE) {
            // the loading: out to the street, the crates coming down onto the pickup
            if (delivery != null && delivery.docked != null && show == null && swapT < 0f) {
                host.sound(Synth.DTMF + 5, 0.4f, 1f);
                host.buzz(20);
                go(TO_SHOW);
            }
            return;
        }
        if (kind == MARK_STRAY) {
            // she to the box: it opens once she stands at it
            if (stray == null || stray.step != Fault.GO) return;
            host.sound(Synth.TOCK, 0.4f, 1.6f);
            host.buzz(15);
            r.lead(stray.boxX() + BOX_STAND, stray.boxZ(), (float) -Math.PI * 0.5f);
            errand = ERRAND_BOX;
            return;
        }
        if (kind == MARK_FOLDER) {
            // taken from where she stands, near it on its roof
            if (folder != null && folder.reachable(runner)) {
                folder.take();
                took();
            }
            return;
        }
        if (kind == MARK_SOFA) {
            if (indoors == null || !indoors.home) return;
            // up to it, as from the door: she sits once she is there
            indoors.sofaArmed = true;
            indoors.goal(r, way);
            r.lead(way[0], way[1], (float) Math.atan2(mx - way[0], mz - way[1]));
            errand = ERRAND_SOFA;
        } else if (kind == MARK_CHAIR) {
            Concert co = hall();
            if (co == null || indoors == null || !indoors.concert) return;
            // to behind it, where she gets up to: she sits once she is there
            co.offChair(indoors, way);
            co.arm();
            r.lead(way[0], way[1], indoors.heading(0f, 1f));
            errand = ERRAND_SEAT;
        } else if (kind == MARK_HALL_LIFT) {
            if (indoors == null || !indoors.townHall) return;
            // across the hall into the cabin, and up to the roof
            indoors.goal(r, way);
            r.lead(way[0], way[1], (float) Math.atan2(way[0] - r.x, way[1] - r.z));
            errand = ERRAND_UP;
        } else if (kind == MARK_STAIR) {
            if (indoors == null || !indoors.oldFlat && !indoors.secret) return;
            // up to it: it takes her on from there
            Winder.before(indoors, indoors.oldFlat, 1.75f, stairAt);
            r.lead(stairAt[0], stairAt[1], stairAt[2]);
            errand = ERRAND_STAIR;
        } else if (kind == MARK_CHESS) {
            if (tableHere() != MATES || table == null) return;
            r.lead(ChessTable.X, ChessTable.Z - JOSE_STAND, 0f);
            errand = ERRAND_CHESS;
        } else if (kind == MARK_SOFIA) {
            Indoors in = indoors;
            if (in == null || tableHere() != DOMINOES) return;
            // up to the folders' table before Sofia, or, she up there, to the chair across from her
            if (sofiaUp) r.lead(in.wx(DominoTable.u(in), DominoTable.V - DominoTable.HER_B + 0.7f), in.wz(DominoTable.u(in), DominoTable.V - DominoTable.HER_B + 0.7f), in.heading(0f, -1f));
            else r.lead(in.wx(in.deskU + in.side * SOFIA_STAND, in.deskV), in.wz(in.deskU + in.side * SOFIA_STAND, in.deskV), in.heading(-in.side, 0f));
            errand = ERRAND_SOFIA;
        } else if (kind == MARK_BOARD) {
            if (indoors == null || !indoors.archive || table == null) return;
            // up to the counter, before the board: the game begins once she is there
            r.lead(indoors.wx(DraughtsTable.U, DraughtsTable.V - TABLE_STAND), indoors.wz(DraughtsTable.U, DraughtsTable.V - TABLE_STAND), indoors.heading(0f, 1f));
            errand = ERRAND_BOARD;
        } else if (kind == MARK_PASSENGER) {
            Copter cp = seatOffered();
            if (cp == null) return;
            // to its door: the pilot lets her in there
            cp.door(signDoor);
            r.lead(signDoor[0], signDoor[1], (float) Math.atan2(cp.x - signDoor[0], cp.z - signDoor[1]));
            errand = ERRAND_PASSENGER;
        } else if (kind == MARK_PICKUP) {
            Pickup p = pickupAt(mx, mz);
            if (p == null) return;
            // to the nearest of it, whichever side or corner: she gets in wherever she comes up to it
            p.beside(r.x, r.z, 0.7f, way);
            // the yacht from the pier: to the pier's edge by it, not off it into the water
            if (p.boat && !r.swimming() && Island.toPier(way[0], way[1], pierAt) < BOARD_FROM_PIER) {
                way[0] = pierAt[0];
                way[1] = pierAt[1];
            }
            // one in home's garage from outside it: round to its door first
            if (City.inGarage(p.x, p.z, 0f) && !City.inGarage(r.x, r.z, 0.2f) && City.garageFront(r.x, r.z, way)) {
                errandGarage = true;
                r.lead(way[0], way[1], (float) Math.atan2(way[0] - r.x, way[1] - r.z));
            } else {
                errandGarage = false;
                r.lead(way[0], way[1], (float) Math.atan2(p.x - way[0], p.z - way[1]));
            }
            errandPickup = p;
            errand = ERRAND_DRIVE;
        } else if (kind == MARK_COPTER) {
            Copter cp = heliOffered();
            if (cp == null) return;
            // to its door: she gets in there (see boarding)
            cp.door(signDoor);
            r.lead(signDoor[0], signDoor[1], (float) Math.atan2(cp.x - signDoor[0], cp.z - signDoor[1]));
            errand = ERRAND_FLY;
        } else if (kind == City.MARK_ESCAPE || kind == City.MARK_ROOF_LADDER || kind == City.MARK_WATER_LADDER) {
            // the sign hangs 0.6 off the wall, the foot is 0.55 off it
            float fx = mx - nx * 0.05f, fz = mz - nz * 0.05f;
            if (!city.ladderNear(fx, fz, r.y, 1f, errandLadder)) return;
            r.lead(errandLadder[0], errandLadder[1], facing);
            errand = ERRAND_CLIMB;
        } else if (kind == City.MARK_STREET_LIFT || kind == City.MARK_DOOR || kind == City.MARK_HOME) {
            liftArmed = true;
            r.lead(mx + nx * 0.45f, mz + nz * 0.45f, facing);
            errand = kind == City.MARK_STREET_LIFT ? ERRAND_UP : ERRAND_THROUGH;
            errandIn = false;
        } else {
            liftArmed = true;
            r.lead(mx + nx * 0.45f, mz + nz * 0.45f, facing);
            errand = ERRAND_DOWN;
        }
        host.buzz(20);
    }

    /** The errand going on: led on indoors, the ladder taken at its foot, the button pressed at the hut; done or given up, none. */
    private void errands(float dt) {
        if (errand == NO_ERRAND) return;
        Runner r = runner;
        errandFor += dt;
        boolean arrived = r.arrived();
        if (errandFor > 45f || swapT >= 0f) {
            if (errandFor > 45f) errand = NO_ERRAND;
            return;
        }
        switch (errand) {
            case ERRAND_CLIMB:
                if (r.climbing()) {
                    errand = NO_ERRAND;
                    r.stopLead();
                }
                else if (arrived) {
                    float[] l = errandLadder;
                    r.climb(l[0], l[1], l[2], l[3], l[4], l[5]);
                    host.sound(Synth.CLANG, 0.25f, 1.5f);
                    errand = NO_ERRAND;
                } else if (!r.led()) errand = NO_ERRAND;
                break;
            case ERRAND_SEAT: {
                Concert co = hall();
                if (co == null || co.seated || indoors == null || !indoors.concert) {
                    errand = NO_ERRAND;
                    r.stopLead();
                } else if (!r.led() && !arrived) errand = NO_ERRAND;
                break;
            }
            case ERRAND_BOX:
                // to a light's box: done once it is open (or gone, or she let go)
                if (stray == null || stray.step != Fault.GO || !r.led() && !arrived) {
                    errand = NO_ERRAND;
                    r.stopLead();
                }
                break;
            case ERRAND_BOARD:
                if (indoors == null || !indoors.archive || table == null) {
                    errand = NO_ERRAND;
                    r.stopLead();
                } else if (arrived) {
                    errand = NO_ERRAND;
                    r.stopLead();
                    openTable(DRAUGHTS, false);
                } else if (!r.led()) errand = NO_ERRAND;
                break;
            case ERRAND_CHESS:
                if (tableHere() != MATES || table == null) {
                    errand = NO_ERRAND;
                    r.stopLead();
                } else if (arrived) {
                    errand = NO_ERRAND;
                    r.stopLead();
                    host.saveInt(SAVE_CHESS, 1);
                    openTable(MATES, false);
                } else if (!r.led()) errand = NO_ERRAND;
                break;
            case ERRAND_SOFIA:
                if (tableHere() != DOMINOES) {
                    errand = NO_ERRAND;
                    r.stopLead();
                } else if (arrived) {
                    errand = NO_ERRAND;
                    r.stopLead();
                    letGo();
                    // up there already, or having been asked once: only the dark between; else asked, and up together
                    if (sofiaUp || host.loadInt(SAVE_ASKED) > 0) go(TO_DOMINO);
                    else invite = new Invite();
                } else if (!r.led()) errand = NO_ERRAND;
                break;
            case ERRAND_STAIR:
                if (indoors == null || r.winding() || !r.led()) {
                    errand = NO_ERRAND;
                    r.stopLead();
                }
                break;
            case ERRAND_PASSENGER:
                if (seatOffered() == null || !r.led()) {
                    errand = NO_ERRAND;
                    r.stopLead();
                }
                break;
            case ERRAND_SOFA:
                if (indoors == null || !indoors.home || indoors.seated) {
                    errand = NO_ERRAND;
                    r.stopLead();
                } else if (!r.led() && !arrived) errand = NO_ERRAND;
                break;
            case ERRAND_FLY: {
                // in at the door (see boarding); the helicopter no longer hers to get into, or she
                // stopped short of it: given up
                Copter cp = heliOffered();
                if (cp == null) errand = NO_ERRAND;
                else if (!r.led()) {
                    cp.door(signDoor);
                    float dx = r.x - signDoor[0], dz = r.z - signDoor[1];
                    if (dx * dx + dz * dz > BOARD_NEAR * BOARD_NEAR) errand = NO_ERRAND;
                }
                break;
            }
            case ERRAND_DRIVE:
                if (errandGarage && errandPickup != null && (arrived || City.inGarage(r.x, r.z, 0.2f))) {
                    // round the garage's corner, then before its door, then in to it
                    if (!City.inGarage(r.x, r.z, 0.2f) && City.garageFront(r.x, r.z, way)) {
                        r.lead(way[0], way[1], (float) Math.atan2(way[0] - r.x, way[1] - r.z));
                        break;
                    }
                    errandGarage = false;
                    errandPickup.beside(r.x, r.z, 0.7f, way);
                    r.lead(way[0], way[1], (float) Math.atan2(errandPickup.x - way[0], errandPickup.z - way[1]));
                    break;
                }
                if (!errandGarage && (arrived || errandPickup != null && errandPickup.apart(r.x, r.z) < errandPickup.reach(BY_IT) && !r.inAir())) {
                    getIn(errandPickup);
                    errand = NO_ERRAND;
                } else if (!r.led()) errand = NO_ERRAND;
                break;
            case ERRAND_THROUGH:
                if (indoors != null && indoors.townHall) {
                    // the town hall's door: only in, to its hall; the lift and the counter are hers to choose
                    errand = NO_ERRAND;
                    r.stopLead();
                } else if (indoors != null) {
                    errandIn = true;
                    indoors.goal(r, way);
                    r.lead(way[0], way[1], (float) Math.atan2(way[0] - r.x, way[1] - r.z));
                } else if (errandIn) {
                    errand = NO_ERRAND;
                    r.stopLead();
                } else if (!r.led() && !arrived && errandFor > 1f && liftWait <= 0f) errand = NO_ERRAND;
                break;
            case ERRAND_UP:
                if (indoors != null) {
                    if (!r.held) {
                        indoors.goal(r, way);
                        r.lead(way[0], way[1], (float) Math.atan2(way[0] - r.x, way[1] - r.z));
                    }
                } else if (r.y > 2f) {
                    errand = NO_ERRAND;
                    r.stopLead();
                } else if (!r.led() && !arrived && errandFor > 1f && liftWait <= 0f) errand = NO_ERRAND;
                break;
            default:
                if (indoors != null) {
                    if (!r.held) {
                        indoors.goal(r, way);
                        r.lead(way[0], way[1], (float) Math.atan2(way[0] - r.x, way[1] - r.z));
                    }
                } else if (r.y < 1f) {
                    errand = NO_ERRAND;
                    r.stopLead();
                } else if (liftOffer && !r.led()) liftPressed = true;
                else if (!r.led() && !liftOffer) errand = NO_ERRAND;
        }
    }

    // ---- ladders: up a fire escape from the street, or from one roof up onto a taller one ----
    private final float[] ladderNow = new float[6];
    private float ladderWait;
    static final float LADDER_NEAR = 1.1f, LADDER_STAND = 0.35f, LADDER_GRAB = 1.3f;

    /**
     * At the foot of a ladder, coming at its wall or standing there a moment, she climbs it; in
     * the air (gliding down, falling, leaping at it), coming at its wall near enough, she takes
     * hold of it where she is and climbs on.
     */
    private void ladders(float dt) {
        Runner r = runner;
        if (indoors != null || swapT >= 0f || r.climbing() || r.throwing() >= 0f) return;
        float[] l = ladderNow;
        if (r.inAir()) {
            if (r.sinceLetGo() < 0.8f || !city.ladderAt(r.x, r.z, r.y, LADDER_GRAB, l)) return;
            float into = -((float) Math.sin(r.heading) * l[4] + (float) Math.cos(r.heading) * l[5]);
            if (into < 0.3f) return;
            r.climb(l[0], l[1], l[2], l[3], l[4], l[5]);
            host.sound(Synth.CLANG, 0.3f, 1.3f);
            return;
        }
        if (!city.ladderNear(r.x, r.z, r.y, LADDER_NEAR, l)) {
            ladderWait = 0f;
            return;
        }
        float into = -((float) Math.sin(r.heading) * l[4] + (float) Math.cos(r.heading) * l[5]);
        boolean at = into > 0.5f && r.speed > 0.5f;
        ladderWait = r.speed < 1.2f ? ladderWait + dt : 0f;
        if (!at && ladderWait < LADDER_STAND) return;
        ladderWait = 0f;
        r.climb(l[0], l[1], l[2], l[3], l[4], l[5]);
        host.sound(Synth.CLANG, 0.25f, 1.5f);
    }

    // ---- the winding stair between the old flat and the hall behind the balcony (see Winder) ----
    private boolean windUp;
    private final float[] stairAt = new float[3], stairEyeNow = new float[5];
    private int stairStep;

    /** Whether the stair is hers to take: the hall found, or the museum's job on; not while the hot heads are after her. */
    private boolean stairOpen() {
        return herd == null && (museum != null || host.loadInt(SAVE_SECRET) != 0);
    }

    /** At the stair, going to it: onto it; on it, round it by herself, through to the other room. True while it has her. */
    private boolean stair() {
        Runner r = runner;
        boolean flat = indoors.oldFlat;
        if (r.winding()) {
            int s = (int) (r.wound() * 13f);
            if (s != stairStep) host.sound(Synth.TOCK, 0.14f, 0.8f + 0.1f * (s % 2));
            stairStep = s;
            if (windUp == flat) {
                if (r.wound() > 0.85f) go(windUp ? TO_STAIR_UP : TO_STAIR_DOWN);
            } else if (r.wound() >= 1f) {
                r.unwind();
                Winder.before(indoors, flat, Winder.OUT, stairAt);
                // (in the flat turned to the front door, so that the eye has the room's length behind her, not the stair)
                r.put(stairAt[0], Indoors.FLOOR, stairAt[1], flat ? indoors.heading(0.25f, -1f) : stairAt[2] + (float) Math.PI);
                r.recenter();
            }
            return true;
        }
        if (!stairOpen() || r.inAir() || !Winder.at(indoors, r.x, r.z, r.heading, flat)) return false;
        errand = NO_ERRAND;
        r.stopLead();
        letGo();
        windUp = flat;
        Winder.ride(indoors, r, flat, windUp);
        return true;
    }

    /** She is on the stair: the eye on her from across the room. */
    private void stairEye() {
        if (indoors == null || !runner.winding()) return;
        Winder.eye(indoors, runner, indoors.oldFlat, stairEyeNow);
        runner.eyeAt(stairEyeNow);
    }

    /** The hall behind the balcony found the first time: the stream goes wild. */
    private void foundSecret() {
        if (host.loadInt(SAVE_SECRET) != 0) return;
        host.saveInt(SAVE_SECRET, 1);
        like(SECRET_LIKES, SECRET_HEARTS);
        saveLikes();
    }

    private void go(int to) {
        swapTo = to;
        swapT = 0f;
    }

    /** In the dark: the town for a place indoors, or the other way. */
    private void swap() {
        Runner r = runner;
        float[] l = liftOf;
        long seed = ((long) Math.floor(houseOf[0] * 4f) * 73856093L) ^ ((long) Math.floor(houseOf[1] * 4f) * 19349663L);
        switch (swapTo) {
            case TO_HALL:
                indoors = City.townHall(houseOf[0], houseOf[1]) ? Rooms.townHall(houseOf)
                        : Rooms.hall(houseOf, seed, city.backClear(houseOf, 0), houseOf[7] == City.LIFT);
                indoors.enter(r, l[10] > 0.5f);
                break;
            case TO_CABIN:
                // down from the roof into the house's own hall: the town hall's, if it is the town hall
                indoors = City.townHall(houseOf[0], houseOf[1]) ? Rooms.townHall(houseOf)
                        : Rooms.hall(houseOf, seed, city.backClear(houseOf, 0), true);
                indoors.comeDown(r);
                break;
            case TO_ARCHIVE:
                indoors = Rooms.archive(City.archiveDoorX(), City.archiveWallZ());
                indoors.enter(r, false);
                break;
            case TO_STOCK:
                indoors = Rooms.stock(City.gateX(true), City.SHORE * City.CELL + City.FRONT, true);
                indoors.enter(r, false);
                // the way already cleared on this job: straight to the console
                if (delivery != null && delivery.cleared) toConsole();
                break;
            case TO_SHOW:
                leave();
                beginShow();
                break;
            case TO_ARCADE:
                indoors = Rooms.arcade(City.arcadeDoorX(), City.arcadeDoorZ());
                indoors.enter(r, false);
                break;
            case TO_RINK:
                indoors = Rooms.rink(City.rinkDoorX(), City.rinkDoorZ());
                indoors.enter(r, false);
                if (rink == null) rinkFree = new Rink(host, false, 0x81CEL + (long) (time * 1000f));
                break;
            case TO_STORE:
                indoors = Rooms.store(City.storeDoorX(), City.storeDoorZ());
                indoors.enter(r, false);
                break;
            case TO_CONCERT:
                indoors = Rooms.concert(City.concertDoorX(), City.concertDoorZ());
                indoors.enter(r, false);
                // no job here now: the hall as she left it, lit, full, her chair waiting
                if (concert == null) stayed = Concert.open(host, 0xC0C0L + (long) (time * 1000f));
                break;
            case TO_HOME:
                indoors = homeRoom();
                indoors.enter(r, l[10] > 0.5f);
                break;
            case TO_OLD:
                indoors = Rooms.oldFlat(City.OLD_DOOR_X, City.OLD_DOOR_Z);
                indoors.enter(r, l[10] > 0.5f);
                break;
            case TO_JUMP:
                jumpArrive(r);
                break;
            case TO_MACHINE:
                // through the secret hall's inner door: in at the corridor's end, facing along it
                indoors = Rooms.timeRoom(City.OLD_DOOR_X, City.OLD_DOOR_Z);
                indoors.enter(r, false);
                break;
            case TO_SECRET_BACK:
                // back out of the corridor: in the secret hall before its inner door, facing the hall
                indoors = Rooms.secret(City.OLD_DOOR_X, City.OLD_DOOR_Z);
                Rooms.outOfInner(indoors, r);
                r.recenter();
                host.sound(Synth.DOOR, 0.35f, 1.2f);
                break;
            case TO_LOBBY:
                indoors = Rooms.lobby(Mountain.MX, Mountain.DOOR_Z, colliderOpen());
                indoors.enter(r, false);
                break;
            case TO_COLLIDER:
                // down the lobby's lift: out of it into the collider hall
                indoors = Rooms.collider(cherry == null && (kindsWon & (1 << 13)) != 0);
                indoors.comeDown(r);
                break;
            case TO_LOBBY_UP:
                // up the hall's lift: out of it into the lobby
                indoors = Rooms.lobby(Mountain.MX, Mountain.DOOR_Z, true);
                indoors.comeDown(r);
                break;
            case TO_TOWER: {
                // up the lighthouse's stairs in the dark: out on its gallery, on the side to the
                // secret balcony, facing it
                float bx = City.OLD_DOOR_X - Island.IX, bz = City.OLD_DOOR_Z - Island.IZ, bl = (float) Math.sqrt(bx * bx + bz * bz);
                float out = Island.TOWER_TOP + 0.65f;
                r.hidden = false;
                r.put(Island.IX + bx / bl * out, Island.GALLERY_Y, Island.IZ + bz / bl * out, (float) Math.atan2(bx, bz));
                r.recenter();
                // safe up here: the eye down from on high at once, in the dark
                r.chase = 0f;
                towerIn = -1f;
                host.sound(Synth.DOOR, 0.35f, 1.1f);
                if (herd != null && (herd.step == Herd.LIGHT || herd.step == Herd.LEAP && !towerTold)) {
                    herd.onTower();
                    towerSay = true;
                    towerTold = true;
                }
                break;
            }
            case TO_SECRET:
                indoors = Rooms.secret(City.OLD_DOOR_X, City.OLD_DOOR_Z);
                indoors.enter(r, false);
                if (herd != null) herd.inHall();
                foundSecret();
                break;
            case TO_DOMINO:
                upToTable();
                break;
            case TO_STAIR_UP:
                // up out of the flat: out of the hall's floor
                indoors = Rooms.secret(City.OLD_DOOR_X, City.OLD_DOOR_Z);
                r.room = indoors;
                Winder.ride(indoors, r, false, true);
                foundSecret();
                break;
            case TO_STAIR_DOWN:
                // down out of the hall: into the flat, its doors the old house's
                city.liftNear(City.OLD_DOOR_X, City.OLD_DOOR_Z - 1f, 0f, 8f, liftOf, houseOf, true);
                indoors = Rooms.oldFlat(City.OLD_DOOR_X, City.OLD_DOOR_Z);
                r.room = indoors;
                Winder.ride(indoors, r, true, false);
                break;
            case TO_ROOF: {
                leave();
                // a helicopter on this roof: out of the hut turned to it, not to the roof's edge
                float h = l[7];
                Copter cp = archive != null ? archive.copter : heli();
                if (cp != null && Math.abs(cp.y - l[5]) < 3f && Math.hypot(cp.x - l[4], cp.z - l[6]) < 40f)
                    h = (float) Math.atan2(cp.x - l[4], cp.z - l[6]);
                r.put(l[4], l[5], l[6], h);
                host.sound(Synth.DOOR, 0.35f, 1.2f);
                break;
            }
            default: {
                if (indoors != null && indoors.arcade) {
                    // out of the arcade's door onto the pavement, facing the street (turned back to
                    // the door, a thumb still on the stick would take her straight in again); the
                    // night of its job, the flash over the mountain waits till she is down the
                    // street with the mountain before her (see violetWatch)
                    leave();
                    float az = City.arcadeDoorZ() - 2.2f;
                    az -= clearOut(City.arcadeDoorX(), az, 0f, -1f);
                    r.put(City.arcadeDoorX(), City.WALK_TOP, az, (float) Math.PI);
                    arcadeOutAt = time;
                    liftArmed = false;
                    host.sound(Synth.DOOR, 0.35f, 1.15f);
                    break;
                }
                if (indoors != null && indoors.museum) {
                    // out of the museum's hall (the job put by): on the pavement before it, facing the square
                    leave();
                    r.put(Museum.DOME_X, City.WALK_TOP, MUSEUM_OUT_Z, (float) Math.PI);
                    r.recenter();
                    break;
                }
                if (indoors != null && indoors.store) {
                    // out of the warehouse's small door onto the pavement, facing the street
                    leave();
                    float sz = City.storeDoorZ() - 2.2f;
                    sz -= clearOut(City.storeDoorX(), sz, 0f, -1f);
                    r.put(City.storeDoorX(), City.WALK_TOP, sz, (float) Math.PI);
                    r.recenter();
                    storeOutAt = time;
                    liftArmed = false;
                    host.sound(Synth.DOOR, 0.35f, 1.0f);
                    break;
                }
                if (indoors != null && indoors.rink) {
                    // out of the rink's doors, through its porch onto the pavement, facing the street, the
                    // eye behind her clear of the porch (the glass over its doorway a roof for clearOut to find)
                    leave();
                    float rz = City.rinkDoorZ() - RINK_OUT;
                    rz -= clearOut(City.rinkDoorX(), rz, 0f, -1f);
                    r.put(City.rinkDoorX(), City.WALK_TOP, rz, (float) Math.PI);
                    // the eye at once behind her, looking out to the street, not left turned to the doors
                    r.recenter();
                    rinkOutAt = time;
                    liftArmed = false;
                    host.sound(Synth.DOOR, 0.35f, 1.1f);
                    break;
                }
                if (indoors != null && indoors.concert) {
                    // out of the hall's door, down off its portico onto the pavement, facing the street
                    leave();
                    float cz = City.CONCERT_J * City.CELL + City.FRONT - 1.2f;
                    cz -= clearOut(City.concertDoorX(), cz, 0f, -1f);
                    r.put(City.concertDoorX(), City.WALK_TOP, cz, (float) Math.PI);
                    liftArmed = false;
                    host.sound(Synth.DOOR, 0.35f, 1.1f);
                    break;
                }
                if (indoors != null && (indoors.lobby || indoors.collider)) {
                    // out of the laboratory's door onto the podium, facing the deck and the town
                    // (from the hall under it too: the job put by, or played again)
                    leave();
                    r.put(Mountain.MX, Mountain.TOP + Mountain.PODIUM_HIGH, Mountain.DOOR_Z - OUT_STEP - 0.8f, (float) Math.PI);
                    host.sound(Synth.DOOR, 0.35f, 1.05f);
                    break;
                }
                if (indoors != null && indoors.stock) {
                    // out of the gate onto the pavement, facing the road
                    leave();
                    r.put(City.gateX(true), City.WALK_TOP, City.SHORE * City.CELL + City.FRONT - 1.6f, (float) Math.PI);
                    host.sound(Synth.DOOR, 0.35f, 0.75f);
                    break;
                }
                if (indoors != null && indoors.archive) {
                    // out of the archive's door onto the garden, facing it
                    leave();
                    r.put(City.archiveDoorX(), City.WALK_TOP, City.archiveWallZ() + OUT_STEP + 1.2f, 0f);
                    archiveOutAt = time;
                    host.sound(Synth.DOOR, 0.35f, 0.95f);
                    break;
                }
                if (indoors != null && indoors.secret) {
                    // out of the hall's door onto the balcony, facing the sea
                    leave();
                    r.put(City.OLD_DOOR_X, City.SECRET_Y, City.OLD_DOOR_Z - City.SECRET_DEEP + 0.6f, (float) Math.PI);
                    host.sound(Synth.DOOR, 0.35f, 0.9f);
                    break;
                }
                if (indoors != null && indoors.home && swapTo == TO_YARD) {
                    // out of home's back door into the yard, facing away from it
                    leave();
                    city.homeHouse(houseOf);
                    City.lift(houseOf, 0, doorAt);
                    float nx = doorAt[2], nz = doorAt[3];
                    float half = Math.abs(nx) * houseOf[2] + Math.abs(nz) * houseOf[3];
                    float px = doorAt[0] - nx * (2f * half + 1.4f + OUT_STEP), pz = doorAt[1] - nz * (2f * half + 1.4f + OUT_STEP);
                    r.put(px, city.ground(px, pz), pz, (float) Math.atan2(-nx, -nz));
                    liftArmed = true;
                    host.sound(Synth.DOOR, 0.35f, 1.1f);
                    break;
                }
                if (indoors != null && indoors.home) {
                    // out of home's door onto its forecourt, facing the street and the shop
                    leave();
                    r.put(City.HOME_DOOR_X, City.WALK_TOP, City.HOME_DOOR_Z - OUT_STEP - 0.6f, (float) Math.PI);
                    liftArmed = false;
                    host.sound(Synth.DOOR, 0.35f, 1.1f);
                    break;
                }
                // out at the front onto the pavement, or at the back into the yard, facing away from the door
                leave();
                City.lift(houseOf, 0, doorAt);
                float nx = doorAt[2], nz = doorAt[3], px = doorAt[0], pz = doorAt[1];
                if (swapTo == TO_YARD) {
                    float half = Math.abs(nx) * houseOf[2] + Math.abs(nz) * houseOf[3];
                    px -= nx * (2f * half + 1.4f);
                    pz -= nz * (2f * half + 1.4f);
                    nx = -nx;
                    nz = -nz;
                }
                // a couple of steps clear of the door, so the way back in is open at once; farther
                // out from under a porch or a balcony over the door, so the eye behind her has the
                // street in view and not the underside of the porch
                float out = OUT_STEP + clearOut(px + nx * OUT_STEP, pz + nz * OUT_STEP, nx, nz);
                px += nx * out;
                pz += nz * out;
                r.put(px, swapTo == TO_YARD ? city.ground(px, pz) : City.WALK_TOP, pz, (float) Math.atan2(nx, nz));
                liftArmed = true;
                host.sound(Synth.DOOR, 0.35f, 1.1f);
            }
        }
        r.recenter();
        // the eye put where it is to be at once, behind her in the new place
        r.update(0f, city, cars, walkers);
    }

    // ---- home's sofa: come up to it, she sits; it is kept, and the screen asks which mission ----
    private float seatedFor;
    private boolean sofaAsked;
    private final float[] sofaAt = new float[3];
    static final float SIT_FOR = 1.3f;       // sat so long, the screen comes on

    /** Seated, a frame of it (true); or come up to it, down she sits (true); or not near it (false). */
    private boolean sofa(float dt) {
        Indoors in = indoors;
        Runner r = runner;
        if (!in.seated) {
            // up from it, she sits again only once she has gone from it
            if (!in.atSofa(r)) in.sofaArmed = true;
            if (!in.sofaArmed || r.inAir() || r.led() && errand != ERRAND_THROUGH && errand != ERRAND_SOFA || !in.atSofa(r)) return false;
            sitDown();
        }
        seatedFor += dt;
        r.lounging = true;
        in.seat(sofaAt);
        r.ride(dt, in, sofaAt[0], sofaAt[1], sofaAt[2], in.seatHeading(), 0f, sofaAt[0], sofaAt[1] - 0.03f, sofaAt[2], 0f);
        // the eye where the room is seen from while she sits (the screen in her head comes on from there)
        if (in.shot(eyeNow)) r.eyeAt(eyeNow);
        if (!sofaAsked && seatedFor > SIT_FOR && morning) {
            // the morning after the concert: the next story on the screen at once
            sofaAsked = true;
            morning = false;
            chooseMission(8);
            dispatch = new Dispatch(host, briefing()).story(8).pictures(pages(8));
            letGo();
            return true;
        }
        if (!sofaAsked && seatedFor > SIT_FOR) {
            sofaAsked = true;
            sofaChoice(waiting);
            if (waiting != null && waitingLikes > 0) hearts.pour(REPORT_HEARTS);
            if (waiting != null) {
                // the way home has been told once in this game: from now on she knows it
                host.saveInt(SAVE_TOLD, 1);
                told = true;
            }
            waiting = null;
        }
        return true;
    }

    // ---- in the town's helicopter, beside its pilot ----
    /** Whether she sits in the helicopter now. */
    boolean aboard() {
        return archive != null && archive.aboard();
    }

    private float flyYaw = Float.NaN;

    /** A frame of it: in the seat beside the pilot, the eye behind and over the helicopter. */
    private void ride(float dt) {
        Copter cp = archive.copter;
        Runner r = runner;
        cp.seat(false, seatAt);
        r.lounging = false;
        r.ride(dt, city, seatAt[0], seatAt[1], seatAt[2], cp.heading, 0f, seatAt[0], seatAt[1], seatAt[2], 0f);
        copterEye(cp, dt, false);
    }

    /**
     * The eye on the helicopter, following it round a little late: behind it and off to the right
     * as a passenger sees it fly (where its open side shows who sits in it); nearly straight behind,
     * looking further ahead, while she flies it herself.
     */
    private void copterEye(Copter cp, float dt, boolean hands) {
        Runner r = runner;
        if (Float.isNaN(flyYaw)) flyYaw = cp.heading;
        float d = cp.heading - flyYaw;
        while (d > Math.PI) d -= 2f * (float) Math.PI;
        while (d < -Math.PI) d += 2f * (float) Math.PI;
        flyYaw += d * Math.min(1f, dt * 1.6f);
        float fx = (float) Math.sin(flyYaw), fz = (float) Math.cos(flyYaw), rx = fz, rz = -fx;
        // behind it and off to the right, where its open side shows who sits in it; nearer and
        // higher as it comes down among the houses, so the eye stays out of them
        float low = Math.max(0f, Math.min(1f, (cp.y - City.WALK_TOP) / 20f));
        float back = FLY_BACK * (0.45f + 0.55f * low), aside = FLY_ASIDE * (0.5f + 0.5f * low), up = FLY_UP + 4f * (1f - low);
        if (hands) {
            back = FLY_BACK + 3f;
            aside = 1.5f;
            up = FLY_UP + 1.5f;
        }
        // out from it toward where the eye would be, as far as nothing stands in the way at the
        // eye's height: a wall, a roof, a slope, a tree's crown; with little room the eye rises
        // over it and looks down on it instead, so that it is never lost behind a house
        float wx = -fx * back + rx * aside, wz = -fz * back + rz * aside, ey = cp.y + up;
        float len = (float) Math.sqrt(wx * wx + wz * wz), free = len;
        float cy = cp.y + 1.5f;
        if (len > 0.01f) {
            free = 0f;
            for (float t = FLY_STEP; ; t += FLY_STEP) {
                float tt = Math.min(t, len), qx = cp.x + wx * tt / len, qz = cp.z + wz * tt / len;
                // the roofs and slopes as they stand; the walls only below the highest roof in
                // town (a house's walls block a body however high, though the house ends at its
                // roof: higher up they would stop the eye in the open air, and shake it so)
                if (city.ground(qx, qz, ey - EYE_CLEAR, EYE_CLEAR) > ey - EYE_CLEAR) break;
                if (ey - EYE_CLEAR < WALLS_UP) {
                    eyeTry[0] = qx;
                    eyeTry[1] = qz;
                    city.push(eyeTry, 0.5f, ey - EYE_CLEAR);
                    float mx = eyeTry[0] - qx, mz = eyeTry[1] - qz;
                    if (mx * mx + mz * mz > 0.04f * 0.04f) break;
                }
                free = tt;
                if (tt >= len) break;
            }
            float leaves = city.leavesOn(cp.x, cy, cp.z, cp.x + wx, ey, cp.z + wz, leafLow);
            if (leaves < 1f) free = Math.min(free, len * leaves * 0.85f);
        }
        float keep = len > 0.01f ? free / len : 1f;
        if (Float.isNaN(flyKeep)) flyKeep = keep;
        // in quickly when something comes between, back out slowly
        flyKeep += (keep - flyKeep) * Math.min(1f, dt * (keep < flyKeep ? 6f : 1.2f));
        float room = len * flyKeep, short_ = Math.max(0f, Math.min(len, FLY_ROOM) - room) / FLY_ROOM;
        eyeNow[0] = cp.x + wx * flyKeep;
        eyeNow[1] = ey + short_ * FLY_RISE;
        eyeNow[2] = cp.z + wz * flyKeep;
        float ahead = hands ? 10f : 3f;
        float lx = cp.x + fx * ahead - eyeNow[0], lz = cp.z + fz * ahead - eyeNow[2];
        eyeNow[3] = (float) Math.atan2(lx, lz);
        eyeNow[4] = (float) Math.atan2(cp.y + 1.5f - eyeNow[1], Math.sqrt(lx * lx + lz * lz));
        r.eyeAt(eyeNow);
    }

    // the eye on the helicopter: so far behind it, so far to its right, so high over it
    static final float FLY_BACK = 12f, FLY_ASIDE = 8f, FLY_UP = 4.5f;
    // kept clear of what stands round it: looked for every so far out from it, so high under the
    // eye counting; with less room behind it than so much, the eye rises up to so much more
    static final float FLY_STEP = 0.4f, EYE_CLEAR = 1.2f, FLY_ROOM = 9f, FLY_RISE = 9f;
    /** No roof in town is higher than so much: the walls count for the eye below it only. */
    static final float WALLS_UP = 34f;
    private float flyKeep = Float.NaN;
    private final float[] eyeTry = new float[2], leafLow = new float[1];

    // ---- the helicopter in her own hands: the mend's flight home, and after it whenever she likes ----
    static final String SAVE_COPTER = "copter";
    // the sticks: their rim's radius, frame pixels; no answer within so much of it; where each
    // sits, faint, when no thumb is on it (parts of the frame's width, frame pixels up from the foot)
    static final float HELI_R = 40f, HELI_DEAD = 0.15f, HELI_LEFT = 0.24f, HELI_RIGHT = 0.76f, HELI_UP = 110f;
    /** Standing so near its door a moment, she gets in. */
    static final float BOARD_NEAR = 2.8f, BOARD_AWAY = 3.6f;
    // the thumbs on the sticks (-1: none), where each came down and where it is
    private int leftStick = -1, rightStick = -1;
    private float lCX, lCY, lTX, lTY, rCX, rCY, rTX, rTY;
    private float copterWait;
    private boolean copterArmed = true;
    private final float[] copterDoor = new float[3];

    /**
     * The helicopter she may get into now, on foot: the mend's once it is mended, or her own,
     * whole, set down; none while a job has it (the archive's) or she is at a wheel or indoors.
     */
    private Copter heliOffered() {
        if (driving != null || indoors != null || swapT >= 0f || dispatch != null || piloting()) return null;
        if (mend != null) return mend.step == Mend.BOARD ? mend.copter : null;
        if (archive != null) return null;
        Copter cp = parked;
        return cp != null && !cp.broken && (kindsWon & (1 << 9)) != 0 ? cp : null;
    }

    private final float[] signDoor = new float[2];

    /** The helicopter she can be at the controls of now: the mend's, or her own. */
    /** For the stand: the helicopter there is now (see heli). */
    Copter heliForStand() {
        return archive != null ? archive.copter : heli();
    }

    private Copter heli() {
        return mend != null ? mend.copter : parked;
    }

    /** Whether she flies the helicopter now, at its controls. */
    boolean piloting() {
        return flying || mend != null && mend.aboard();
    }

    /** The helicopter as the archive job leaves it: in the archive's garden on its pad, leaning on a broken skid. */
    private static Copter brokenAtArchive() {
        Copter c = new Copter(City.archivePadX(), City.WALK_TOP, City.archivePadZ(), 0f);
        c.standAt(City.archivePadX(), City.WALK_TOP, City.archivePadZ(), (float) Math.PI * 0.5f, true);
        return c;
    }

    /** The helicopter where it was left, kept with the game: broken (1) or whole (2), its place and way. */
    private void saveCopter() {
        Copter c = parked;
        if (c == null) return;
        host.saveInt(SAVE_COPTER, c.broken ? 1 : 2);
        host.saveInt(SAVE_COPTER + ".x", Math.round(c.x * 100f));
        host.saveInt(SAVE_COPTER + ".y", Math.round(c.y * 100f));
        host.saveInt(SAVE_COPTER + ".z", Math.round(c.z * 100f));
        host.saveInt(SAVE_COPTER + ".h", Math.round(c.heading * 1000f));
    }

    /** The helicopter as the game kept it; a game kept before it was: where the jobs done left it. */
    private void loadCopter() {
        int kept = host.loadInt(SAVE_COPTER);
        if (kept == 0) {
            if ((kindsWon & (1 << 9)) != 0) {
                parked = new Copter(City.townPadX(), City.townRoof(), City.townPadZ(), 0f);
                parked.standAt(City.townPadX(), City.townRoof(), City.townPadZ(), (float) Math.PI * 0.5f, false);
            } else if ((kindsWon & (1 << 8)) != 0) parked = brokenAtArchive();
            return;
        }
        float x = host.loadInt(SAVE_COPTER + ".x") / 100f, y = host.loadInt(SAVE_COPTER + ".y") / 100f;
        float z = host.loadInt(SAVE_COPTER + ".z") / 100f, hd = host.loadInt(SAVE_COPTER + ".h") / 1000f;
        parked = new Copter(x, y, z, hd);
        parked.standAt(x, y, z, hd, kept == 1);
    }

    private final float[] mendAt = new float[3], sceneEyeNow = new float[5];

    /**
     * The eye of the mend's scenes: the skid put in the bed, from across the road, the gate and the
     * pickup both in sight; the mending, from beside the helicopter, the skid and her in sight.
     */
    // ---- in at the vets' door with the puppy ----
    // out on the pavement before the door, where she is led; so far in past it, where she goes;
    // how long she is led before she is walked in straight whatever is in the way; how long the
    // doors stand shut behind her before the job is done; how quick they slide
    static final float CLINIC_BEFORE = 1.3f, CLINIC_IN = 1.2f, CLINIC_LED_FOR = 6f, CLINIC_SHUT_FOR = 0.6f, CLINIC_SLIDE = 2.2f;
    // out again after: so far out on the pavement, clear of the awning
    static final float CLINIC_OUT = 2.3f;
    // the eye on it: so far across, out into the street, so high
    static final float CLINIC_EYE_ACROSS = 4.5f, CLINIC_EYE_OUT = 9.5f, CLINIC_EYE_UP = 2.8f;
    private int clinicPart;
    private float clinicT, clinicOpen;
    private final float[] clinicEyeNow = new float[5];

    /**
     * A frame at the vets' with the puppy: out of the pickup, led to the door, the doors sliding
     * open, in through them, and shut behind her; then the dispatcher: the job done, home now. Out
     * on the pavement again as the screen comes on: the way home is hers.
     */
    private void clinicStep(float dt, boolean begun) {
        Runner r = runner;
        float doorX = City.clinicDoorX(), doorZ = City.clinicDoorZ();
        if (begun) {
            letGo();
            errand = NO_ERRAND;
            if (driving != null) getOut();
            clinicPart = 0;
            clinicT = 0f;
            clinicOpen = 0f;
            r.lead(doorX, doorZ - CLINIC_BEFORE, 0f);
        }
        // (got back in somehow on the way: out again, and on to the door)
        if (driving != null) {
            getOut();
            if (clinicPart == 0) r.lead(doorX, doorZ - CLINIC_BEFORE, 0f);
        }
        clinicT += dt;
        float dx = r.x - doorX, dz = r.z - (doorZ - CLINIC_BEFORE);
        if (clinicPart == 0 && (r.arrived() || dx * dx + dz * dz < 0.3f * 0.3f || clinicT > CLINIC_LED_FOR)) {
            // at the door: in through it, straight
            clinicPart = 1;
            clinicT = 0f;
            r.stopLead();
            r.walkIn(doorX, doorZ + CLINIC_IN);
        }
        // the doors open as she comes up, and shut once she is in
        boolean open = clinicPart == 1 || clinicPart == 0 && dx * dx + dz * dz < 2.5f * 2.5f;
        clinicOpen = Math.max(0f, Math.min(1f, clinicOpen + (open ? dt : -dt) * CLINIC_SLIDE));
        if (clinicPart == 1 && r.z > doorZ + 0.45f) {
            clinicPart = 2;
            clinicT = 0f;
            r.hidden = true;
        }
        if (clinicPart == 2 && clinicOpen <= 0f && clinicT > CLINIC_SHUT_FOR) {
            // in: the job done. She is out on the pavement again, turned along it the way home is
            puppy.step = Puppy.DONE;
            r.hidden = false;
            float home = City.HOME_DOOR_X < doorX ? -1f : 1f, outZ = doorZ - CLINIC_OUT;
            r.put(doorX + home * 1.5f, city.ground(doorX, outZ), outZ, home * (float) Math.PI * 0.5f);
            r.recenter();
            host.sound(Synth.CHIME, 0.6f, 1f);
            if (chainedAfter() == 0) dispatch = new Dispatch(host, Lang.lines("puppy.done", mission.round, null));
        }
    }

    /** The vets' glass doors, slid apart so far, the dark of the hall between them. */
    private void clinicDoors(DrawList d) {
        float cx = City.clinicDoorX(), fz = City.clinicDoorZ(), o = clinicOpen;
        float leaf = 0.875f, slide = 0.85f * o;
        if (o > 0.01f) d.box(cx, 1.4f, fz - 0.115f, slide, 1.3f, 0.01f, null, 0x0E1418, DrawList.PLAIN);
        for (int e = -1; e <= 1; e += 2) {
            float lx = cx + e * (leaf * 0.5f + slide);
            d.box(lx, 1.4f, fz - 0.135f, leaf * 0.5f, 1.3f, 0.012f, null, 0x2A3E48, DrawList.GLASS);
            d.box(lx - e * leaf * 0.5f, 1.4f, fz - 0.15f, 0.035f, 1.3f, 0.015f, null, 0x1E2428, DrawList.PLAIN);
        }
    }

    /** The eye on the vets' door from across the pavement, a little aside, out toward the street. */
    private void clinicEye() {
        float tx = City.clinicDoorX(), tz = City.clinicDoorZ() - 0.8f, ty = 1.2f;
        float ex = tx + CLINIC_EYE_ACROSS, ez = tz - CLINIC_EYE_OUT, ey = CLINIC_EYE_UP;
        float dx = tx - ex, dz = tz - ez;
        clinicEyeNow[0] = ex;
        clinicEyeNow[1] = ey;
        clinicEyeNow[2] = ez;
        clinicEyeNow[3] = (float) Math.atan2(dx, dz);
        clinicEyeNow[4] = (float) Math.atan2(ty - ey, Math.sqrt(dx * dx + dz * dz));
        runner.eyeAt(clinicEyeNow);
    }

    private void mendEye() {
        Mend m = mend;
        float tx, ty, tz, ex, ey, ez;
        if (m.step == Mend.LOADING) {
            Pickup v = m.van;
            tx = (v.x + Mend.gateX()) * 0.5f;
            tz = (v.z + Mend.gateZ()) * 0.5f - 1.5f;
            ty = 1.4f;
            ex = tx + MEND_EYE_ACROSS;
            ez = tz - MEND_EYE_BACK;
            ey = MEND_EYE_UP;
        } else {
            Copter cp = m.copter;
            m.fit(mendAt);
            float c = (float) Math.cos(cp.heading), s = (float) Math.sin(cp.heading);
            tx = mendAt[0];
            ty = mendAt[1] + 0.8f;
            tz = mendAt[2];
            // out from its right side and ahead of it, low
            ex = tx + c * MEND_EYE_ACROSS * 0.7f + s * MEND_EYE_BACK * 0.5f;
            ez = tz - s * MEND_EYE_ACROSS * 0.7f + c * MEND_EYE_BACK * 0.5f;
            ey = MEND_EYE_UP * 0.75f;
        }
        float dx = tx - ex, dz = tz - ez;
        sceneEyeNow[0] = ex;
        sceneEyeNow[1] = ey;
        sceneEyeNow[2] = ez;
        sceneEyeNow[3] = (float) Math.atan2(dx, dz);
        sceneEyeNow[4] = (float) Math.atan2(ty - ey, Math.sqrt(dx * dx + dz * dz));
        runner.eyeAt(sceneEyeNow);
    }

    /**
     * The helicopter mended, she by its side to get in: the eye behind her, a little off, so that
     * she, it and the sign over it are all in the frame.
     */
    private void boardEye() {
        Copter cp = mend.copter;
        Runner r = runner;
        float ox = boardSpot[0] - cp.x, oz = boardSpot[2] - cp.z, ol = (float) Math.sqrt(ox * ox + oz * oz);
        if (ol < 0.01f) return;
        ox /= ol;
        oz /= ol;
        // along her way out from it, and a little toward its tail, so that its length shows
        float tx = -(float) Math.sin(cp.heading), tz = -(float) Math.cos(cp.heading);
        float ex = r.x + ox * BOARD_EYE_BACK + tx * BOARD_EYE_ASIDE, ez = r.z + oz * BOARD_EYE_BACK + tz * BOARD_EYE_ASIDE;
        float ey = cp.y + BOARD_EYE_UP;
        float lx = r.x + (cp.x - r.x) * 0.45f, lz = r.z + (cp.z - r.z) * 0.45f, ly = cp.y + BOARD_LOOK_UP;
        float dx = lx - ex, dz = lz - ez;
        sceneEyeNow[0] = ex;
        sceneEyeNow[1] = ey;
        sceneEyeNow[2] = ez;
        sceneEyeNow[3] = (float) Math.atan2(dx, dz);
        sceneEyeNow[4] = (float) Math.atan2(ly - ey, Math.sqrt(dx * dx + dz * dz));
        r.eyeAt(sceneEyeNow);
    }

    // mended: she steps so far out from its side (3 m past its door, clear of the blades); the eye so far behind her, so far toward its
    // tail, so high; it looks so high, between her and it
    static final float BOARD_STAND = 4.6f, BOARD_EYE_BACK = 6.5f, BOARD_EYE_ASIDE = 2.5f, BOARD_EYE_UP = 3.4f, BOARD_LOOK_UP = 2.1f;
    /** Mended, the board eye on till she is touched off it. */
    private boolean boardShow;
    private final float[] boardSpot = new float[3];

    // the mend's scenes: the eye so far across, so far back, so high
    static final float MEND_EYE_ACROSS = 11f, MEND_EYE_BACK = 7f, MEND_EYE_UP = 4f;

    /** A frame of the mend: what its step brought, heard and done. */
    private void mendStep(float dt) {
        Mend m = mend;
        int got = m.update(dt, driving, runner, host, boarding(dt, m.copter, m.step == Mend.BOARD));
        if (m.van != null) m.van.kept = true;
        // mending: she stands at the helicopter's side, facing where the skid goes
        if (m.step == Mend.MENDING) {
            m.fit(mendAt);
            runner.held = true;
            runner.speed = 0f;
            if (m.work() < Mend.FIT_FOR) runner.heading = (float) Math.atan2(mendAt[0] - runner.x, mendAt[2] - runner.z);
        }
        switch (got) {
            case Mend.LOADED:
                // the skid put in the bed by the workshop's brums
                host.sound(Synth.CLANG, 0.6f, 0.7f);
                host.sound(Synth.WOOD, 0.5f, 0.8f);
                host.buzz(60);
                break;
            case Mend.TAKEN:
                host.sound(Synth.CLANG, 0.4f, 0.9f);
                host.buzz(30);
                break;
            case Mend.BLOW: {
                // the mallet swung at the skid where it goes
                m.fit(mendAt);
                runner.lock(Toss.STRIKE_LOCK, mendAt[0], mendAt[2]);
                host.sound(Synth.CLANG, 0.55f, 1.1f + 0.1f * (float) Math.sin(time * 7f));
                host.buzz(25);
                break;
            }
            case Mend.BAY:
                // in the bay: the workshop's brum comes out with the skid
                host.sound(Synth.DOOR, 0.4f, 0.8f);
                break;
            case Mend.MENDED: {
                runner.held = false;
                host.sound(Synth.CHIME, 0.5f, 1.2f);
                host.buzz(60);
                // not in by herself: she steps back from its side and faces it, seen from behind,
                // it and the sign over it in sight; in when the sign is touched (or she comes back to
                // its door from farther off)
                copterArmed = false;
                Copter cp = m.copter;
                cp.point(Copter.HALF_W + BOARD_STAND, 0f, 0.6f, boardSpot);
                runner.lead(boardSpot[0], boardSpot[2], (float) Math.atan2(cp.x - boardSpot[0], cp.z - boardSpot[2]));
                boardShow = true;
                break;
            }
            case Mend.PILOT_GONE:
                // the pilot off in the pickup with the old skid, to the workshop: the pickup there,
                // in its bay; the sticks told now (not again at the controls)
                if (m.van != null) {
                    Pickup v = m.van;
                    v.kept = false;
                    v.putAt(City.WORKSHOP_BAY_X, City.workshopZ(), (float) Math.PI);
                    v.y = city.ground(v.x, v.z);
                    v.speed = 0f;
                    m.van = null;
                }
                host.saveInt(SAVE_TOLD_HELI, 1);
                letGo();
                dispatch = new Dispatch(host, Lang.lines("mend.fly", mission.round, null));
                break;
            case Mend.IN:
                takeSeat();
                break;
            case Mend.OUT:
                outOf(m.copter);
                break;
            default:
                break;
        }
    }

    /**
     * Whether she has come to the helicopter's door to get in, on foot, standing there a moment
     * (once she has been away from it since she last got out); allowed: whether getting in is open now.
     */
    private boolean boarding(float dt, Copter cp, boolean allowed) {
        Runner r = runner;
        if (cp == null || !allowed || driving != null || indoors != null || swapT >= 0f || r.climbing()) {
            copterWait = 0f;
            return false;
        }
        cp.door(copterDoor);
        float dx = r.x - copterDoor[0], dz = r.z - copterDoor[1], dd = dx * dx + dz * dz;
        // sent to it by its sign: in as soon as she is at its door
        if (errand == ERRAND_FLY && dd < BOARD_NEAR * BOARD_NEAR && !r.inAir() && Math.abs(r.y - cp.y) < 1.6f) return true;
        if (dd > BOARD_AWAY * BOARD_AWAY) copterArmed = true;
        if (dd > BOARD_NEAR * BOARD_NEAR || r.inAir() || Math.abs(r.y - cp.y) > 1.6f || !copterArmed) {
            copterWait = 0f;
            return false;
        }
        return (copterWait += dt) > GET_IN_STAND;
    }

    /** On foot by her own helicopter's door: in at the controls. */
    private void board(float dt) {
        Copter cp = parked;
        // on a job with the helicopter in it, the job has the getting in (see mendStep)
        if (archive != null || mend != null) return;
        boolean hers = cp != null && !cp.broken && (kindsWon & (1 << 9)) != 0;
        if (!boarding(dt, cp, hers)) return;
        flying = true;
        cp.takeControls();
        takeSeat();
    }

    /**
     * In at the controls: the blades run up. The first time in the game, the dispatcher says how
     * the sticks go; every time, once nothing is over the glass, a moment of words by the sticks.
     */
    private void takeSeat() {
        boardShow = false;
        heliHint = HELI_HINT;
        if (host.loadInt(SAVE_TOLD_HELI) == 0) {
            host.saveInt(SAVE_TOLD_HELI, 1);
            dispatch = new Dispatch(host, Lang.lines("heli.sticks", mission != null ? mission.round : 0, null));
        }
        errand = NO_ERRAND;
        runner.stopLead();
        letGo();
        copterWait = 0f;
        flyYaw = Float.NaN;
        flyKeep = Float.NaN;
        host.sound(Synth.DOOR, 0.4f, 1.4f);
        host.sound(Synth.WHOOSH, 0.5f, 0.6f);
        host.buzz(30);
    }

    /** Out of the helicopter by its door, onto whatever it stands on. */
    private void outOf(Copter cp) {
        cp.door(copterDoor);
        float x = copterDoor[0], z = copterDoor[1];
        float y = Math.max(city.ground(x, z), city.ground(x, z, cp.y, 0.6f));
        runner.getOut(x, y, z, cp.heading);
        runner.recenter();
        runner.update(0f, city, cars, walkers);
        letGo();
        copterArmed = false;
        host.sound(Synth.DOOR, 0.4f, 1.3f);
    }

    /** Out of her own helicopter, set down: it stays where it stands, kept with the game. */
    private void leaveCopter() {
        Copter cp = parked;
        flying = false;
        cp.leave();
        outOf(cp);
        saveCopter();
    }

    // ---- the crane in the port ----
    static final String SAVE_FIELDS = "port.fields";
    // a stack touched within so far of its middle on the frame, frame pixels
    static final float BAY_REACH = 46f;
    // the eye over the field: so high, so far back toward the shore, looking down at it
    static final float CRANE_EYE_UP = 50f, CRANE_EYE_BACK = 28f, CRANE_LENS = 2.6f, CRANE_LOOK_Z = -1f;
    private final float[] bayAt = new float[Quay.SLOTS * 2];
    private boolean baysSeen;

    /** How many colours the next field has: one more for every field done, to the most. */
    private int fieldColours() {
        return Quay.FEWEST + Math.min(Quay.MOST - Quay.FEWEST, host.loadInt(SAVE_FIELDS));
    }

    /** On foot at the top of the crane's tower: into its cabin, on the port's job or on none. */
    private void toCrane() {
        Runner r = runner;
        if (!(free || port != null) || indoors != null || r.climbing() || r.inAir()) return;
        if (r.y < Quay.TOWER_TOP - 0.6f || Math.abs(r.x - Quay.TOWER_X) > 1.6f || Math.abs(r.z - Quay.TOWER_Z) > 1.6f) return;
        startCrane(false);
    }

    /** Into the crane's cabin: the eye over the field; a field done is dealt anew. From home's list: no way to go. */
    private void startCrane(boolean solo) {
        if (solo) {
            if (driving != null) getOut();
            runner.getOut(runner.x, runner.y, runner.z, runner.heading);
            if (indoors != null) {
                indoors = null;
                swapT = -1f;
            }
        }
        craning = true;
        craneSolo = solo;
        baysSeen = false;
        errand = NO_ERRAND;
        runner.stopLead();
        letGo();
        if (quay.solved) quay.deal(fieldColours());
        crane(0f);
        host.sound(Synth.LATCH, 0.5f, 1.1f);
        host.buzz(20);
    }

    /** Out of the cabin: down the tower to its foot; from home's list, back on her sofa. */
    private void leaveCrane() {
        craning = false;
        quay.putBack();
        letGo();
        if (craneSolo) {
            craneSolo = false;
            runner.getOut(runner.x, runner.y, runner.z, runner.heading);
            indoors = homeRoom();
            indoors.enter(runner, false);
            runner.recenter();
            runner.update(0f, city, cars, walkers);
            sitDown();
            sofaChoice(null);
            return;
        }
        runner.getOut(Quay.TOWER_X - 1.2f, City.WALK_TOP, Quay.TOWER_Z - 4.2f, (float) Math.PI);
        runner.recenter();
        runner.update(0f, city, cars, walkers);
        host.sound(Synth.DOOR, 0.4f, 1.2f);
    }

    /** A frame at the crane: it on its way, what it brought heard; she in the cabin; the eye over the field. */
    private void crane(float dt) {
        Quay q = quay;
        boolean was = q.solved;
        int got = q.update(dt);
        if (got == 1) {
            host.sound(Synth.CLANG, 0.5f, 0.75f);
            host.buzz(25);
        } else if (got == 2) host.sound(Synth.CLANG, 0.3f, 1.3f);
        if (q.lastWaited == Quay.NO) {
            host.buzz(50);
            host.sound(Synth.TOCK, 0.5f, 0.6f);
        }
        q.lastWaited = Quay.NONE;
        if (q.solved && !was) {
            host.sound(Synth.CHIME, 0.6f, 1.1f);
            host.buzz(80);
            host.saveInt(SAVE_FIELDS, host.loadInt(SAVE_FIELDS) + 1);
        }
        q.seat(seatAt);
        Runner r = runner;
        r.lounging = false;
        r.ride(dt, city, seatAt[0], seatAt[1], seatAt[2], (float) Math.PI, 0f, seatAt[0], seatAt[1], seatAt[2], 0f);
        eyeNow[0] = Quay.CX;
        eyeNow[1] = City.WALK_TOP + CRANE_EYE_UP;
        eyeNow[2] = Quay.CZ + CRANE_LOOK_Z - CRANE_EYE_BACK;
        eyeNow[3] = 0f;
        eyeNow[4] = -(float) Math.atan2(CRANE_EYE_UP - 5f, CRANE_EYE_BACK);
        r.eyeAt(eyeNow);
    }

    /** Where on the frame the buttons at the crane sit: out (left), back a move (middle), a new field (right). */
    private int craneButtonY() {
        return h - 70;
    }

    /** The thumb at the crane: a stack touched; the pause; out; a move back; a new field once one is done. */
    private void craneTouch(int type, int id, float x, float y) {
        if (type != DOWN) return;
        if (paused) {
            if (!pauseRow(x, y)) paused = false;
            return;
        }
        if (onButton(x, y, pauseX(), pauseY())) {
            paused = true;
            return;
        }
        int by = craneButtonY();
        if (onButton(x, y, 44, by)) {
            leaveCrane();
            return;
        }
        if (!quay.solved && quay.canUndo() && onButton(x, y, W / 2, by)) {
            quay.undo();
            host.sound(Synth.WOOD, 0.4f, 1.1f);
            host.buzz(15);
            return;
        }
        if (quay.solved && onButton(x, y, W - 44, by)) {
            // a new field brought in
            quay.deal(fieldColours());
            baysSeen = false;
            host.sound(Synth.WHOOSH, 0.5f, 0.8f);
            host.buzz(30);
            return;
        }
        if (!baysSeen) return;
        int best = -1;
        float bd = BAY_REACH * BAY_REACH;
        for (int b = 0; b < quay.bays; b++) {
            float dx = x - bayAt[b * 2], dy = y - bayAt[b * 2 + 1], dd = dx * dx + dy * dy;
            if (dd < bd) {
                bd = dd;
                best = b;
            }
        }
        if (best < 0) return;
        int did = quay.touch(best);
        if (did == Quay.NO) {
            host.buzz(50);
            host.sound(Synth.TOCK, 0.5f, 0.6f);
        } else if (did != Quay.NONE) host.buzz(12);
    }

    /** At the crane: the pause; out; a move back, while one can be; a new field, once this one is done. */
    private void craneButtons(DrawList d) {
        float by = craneButtonY();
        d.badge(44f, by, BUTTON + 4, Badges.DOWN, 0.95f, 0f);
        if (!quay.solved && quay.canUndo()) d.badge(W * 0.5f, by, BUTTON + 2, Badges.LEFT, 0.85f, 0f);
        if (quay.solved) d.badge(W - 44f, by, BUTTON + 4, Badges.PICK_UP, 0.95f, 0f);
    }

    /** Over the frame at the crane: where each stack is on it (for the thumb); the moves made; done, the word. */
    private void craneFlat(DrawList d, Px f) {
        int ink = 0xFF232A4A, cream = 0xFFF4E8D2, green = 0xFF46D27E;
        float[] b3 = new float[3], at2 = new float[2];
        baysSeen = true;
        for (int b = 0; b < quay.bays; b++) {
            quay.bay(b, at2);
            float y = City.WALK_TOP + Math.max(1, quay.high[b]) * Quay.HIGH_EACH * 0.5f;
            if (d.project(at2[0], y, at2[1], b3)) {
                bayAt[b * 2] = b3[0];
                bayAt[b * 2 + 1] = b3[1];
            } else baysSeen = false;
        }
        String m = String.valueOf(quay.moves);
        shadowed(f, m, W - PixelFont.width(m, 2) - 8, 14, 2, cream, ink);
        if (quay.solved) wordAtTop(f, "crane.done", 0, green, ink);
    }

    /** Over the frame, the port the first time: the clock; on the way, the word and the mark for the crane. */
    private void portFlat(DrawList d, Px f) {
        int ink = 0xFF232A4A, cream = 0xFFF4E8D2, green = 0xFF46D27E;
        Port pt = port;
        if (craning) return;
        String clock = clock(pt.over() ? pt.doneAt : pt.clock);
        shadowed(f, clock, W - PixelFont.width(clock, 2) - 8, 14, 2, cream, ink);
        if (!pt.goal(goal)) return;
        wordAtTop(f, "goal.crane", mission.round, green, ink);
        placeMark(d, f, goal[0], goal[1], goal[2], Marks.CRANE, Marks.OPEN);
    }

    /** For the desktop stand: the crane and its field, told. */
    String standCrane() {
        Quay q = quay;
        StringBuilder sb = new StringBuilder(String.format("crane at %.1f %.1f %.1f, %s; %d colours, %d moves%s; held %d:", q.hx, q.hy, q.hz,
                craning ? "she works it" : "no one in it", q.colors, q.moves, q.solved ? ", done" : "", q.held));
        for (int b = 0; b < q.bays; b++) {
            sb.append(' ');
            for (int k = 0; k < q.high[b]; k++) sb.append((char) ('a' + q.stack[b][k]));
            if (q.high[b] == 0) sb.append('-');
        }
        return sb.toString();
    }

    /** For the desktop stand: bay b touched at the crane (its place on the frame as last drawn); or a button (out, back, load). */
    void standBay(String what) {
        float by = craneButtonY();
        float x, y;
        if (what.equals("out")) {
            x = 44f;
            y = by;
        } else if (what.equals("back")) {
            x = W * 0.5f;
            y = by;
        } else if (what.equals("load")) {
            x = W - 44f;
            y = by;
        } else {
            int b = Integer.parseInt(what);
            x = bayAt[b * 2];
            y = bayAt[b * 2 + 1];
        }
        touch(DOWN, 0, x, y);
        touch(UP, 0, x, y);
    }

    /** For the desktop stand: the field solved but for its last move, as if played so far. */
    void standNearlySolved() {
        quay.standNearly();
    }

    private float porticoWait;

    /**
     * Whether she goes in at the concert hall's doors now: on its portico anywhere, its steps or its
     * floor, walking toward the doors, or standing there a moment; through any of the three.
     */
    private boolean concertDoor(float dt) {
        Runner r = runner;
        if (r.inAir() || r.climbing() || !City.onPortico(r.x, r.z)) {
            porticoWait = 0f;
            return false;
        }
        boolean toward = r.speed > 0.3f && (float) Math.cos(r.heading) > 0.3f;
        porticoWait = r.speed < 1f ? porticoWait + dt : 0f;
        if (!toward && porticoWait < LIFT_STAND) return false;
        porticoWait = 0f;
        return true;
    }

    // ---- the rink ----
    /** When she last came out of the rink's doors; not in again so soon after. */
    private float rinkOutAt = -100f, rinkWait;
    /** How far before the rink's doors she stands, out of them, at least (see clearOut). */
    static final float RINK_OUT = 2.4f;
    /** Whether she is hidden while she plays (she is drawn as the game's player). */
    private boolean rinkHid;
    /** Likes for a game won on the rink on no job. */
    static final int HOCKEY_LIKES = 3000;

    /** Whether the rink's doors let her in on no job: once the folder is behind her (won or put by), as the crane's tower does. */
    private boolean rinkOpen() {
        return passed(2) || passed(16);
    }

    /** The game on the rink now: the job's, or one on no job while she is in its hall. */
    private Rink rinkNow() {
        return rink != null ? rink : rinkFree;
    }

    /** Whether she plays on the ice now, the fingers the game's. */
    // ---- the warehouse, and darts in its back room ----

    /** The warehouse's darts, while she is in it (see Darts). */
    Darts darts;
    private boolean dartsHid, dartsAway = true;
    private float storeOutAt = -100f, storeWait;
    static final int DARTS_LIKES = 2000;

    /** Whether the warehouse's small door opens to her: the glass brought to it once; free, or on the way to the cranes. */
    private boolean storeOpen() {
        return passed(3) && (free || port != null && !craning);
    }

    /** Whether, on foot at the warehouse's small door, she goes in: walking into it, or standing at it a moment. */
    private boolean storeDoor(float dt) {
        Runner r = runner;
        if (r.inAir() || r.climbing() || !City.atStore(r.x, r.z) || time - storeOutAt < ARCADE_AGAIN) {
            storeWait = 0f;
            return false;
        }
        boolean toward = r.speed > 0.3f && (float) Math.cos(r.heading) > 0.3f;
        storeWait = r.speed < 1f ? storeWait + dt : 0f;
        if (!toward && storeWait < LIFT_STAND) return false;
        storeWait = 0f;
        return true;
    }

    private float archiveOutAt = -100f, archiveWait;

    /** Whether, on foot at the archive's door on its garden, she goes in: walking into it, or standing at it a moment. */
    private boolean archiveDoor(float dt) {
        Runner r = runner;
        float wall = City.archiveWallZ();
        if (r.inAir() || r.climbing() || Math.abs(r.x - City.archiveDoorX()) > 1.2f || r.z < wall - 0.2f || r.z > wall + 1.6f || r.y > 1f
                || time - archiveOutAt < ARCADE_AGAIN) {
            archiveWait = 0f;
            return false;
        }
        boolean toward = r.speed > 0.3f && (float) Math.cos(r.heading) < -0.3f;
        archiveWait = r.speed < 1f ? archiveWait + dt : 0f;
        if (!toward && archiveWait < LIFT_STAND) return false;
        archiveWait = 0f;
        return true;
    }

    // ---- the table games: the draughts on the archive's counter, the dominoes on the town hall's
    // upper floor, played there or from home's list, the same game in both; Jose's chess problems on
    // the old town's market, the whole game of chess from home's list (see Tabletop) ----
    static final int DRAUGHTS = 0, DOMINOES = 1, MATES = 2, CHESS = 3;
    /** Each one's name among what is kept, and in the words. */
    private static final String[] TABLES = {"draughts", "dominoes", "mates", "chess"};

    /** The game on the table before her: while she is in its room, or plays from home; which; whether she is at it. */
    Tabletop table;
    int tableKind;
    boolean tableOn;
    private boolean tableSolo;
    private int tableNext = -1;
    private Indoors tableRoom;
    /** Where she stands to the archive's board, so far before its middle; to the folders' table, so far before Sofia. */
    private static final float TABLE_STAND = 0.78f, SOFIA_STAND = 1.65f, JOSE_STAND = 1.75f;
    /** So near the market Jose is at his table; that she has sat down to it once. */
    private static final float MARKET_SEEN = 44f;
    static final String SAVE_CHESS = "chess.met";
    /** Sofia has asked her up once; Sofia is up there still, till she goes out of the hall; on their way up. */
    static final String SAVE_ASKED = "dominoes.asked";
    private boolean sofiaUp;
    Invite invite;

    /** A game as it was left: to go on with, or a new one. */
    private Tabletop laidTable(int kind) {
        String name = TABLES[kind];
        int games = host.loadInt(name + "games"), level = host.loadInt(name + "level");
        long seed = 0xD4A6L + kind * 977L + games * 0x9E3779B97F4A7C15L;
        Tabletop t = kind >= MATES ? new ChessTable(seed, level, kind == MATES ? games : -1) : kind == DOMINOES ? new DominoTable(seed, level) : new DraughtsTable(seed, level);
        int[] k = new int[t.kept().length];
        for (int q = 0; q < k.length; q++) k[q] = host.loadInt(name + q);
        if (!t.take(k)) t.fresh(games % 2 == 0);
        return t;
    }

    private void saveTable() {
        int[] k = table.kept();
        for (int q = 0; q < k.length; q++) host.saveInt(TABLES[tableKind] + q, k[q]);
    }

    /** Which game the room she is in has for her now, no job there: -1 none. */
    private int tableHere() {
        Indoors in = indoors;
        // (once there, till she is a little further off than where he came)
        if (in == null) return Math.hypot(runner.x - ChessTable.X, runner.z - ChessTable.Z) < MARKET_SEEN + (table != null ? 6f : 0f) ? MATES : -1;
        if (in.archive && archive == null) return DRAUGHTS;
        return in.townHall && free && passed(2) ? DOMINOES : -1;
    }

    /** A frame in a room with a table game: it on its table; Sofia and she on their way up to theirs. */
    private void tableHall(float dt) {
        int here = tableHere();
        if (indoors == null || !indoors.townHall) {
            sofiaUp = false;
            invite = null;
        }
        if (here >= 0 && (table == null || !tableOn && tableKind != here)) {
            tableKind = here;
            table = laidTable(here);
        } else if (here < 0 && table != null && !tableOn) table = null;
        if (table != null && !tableOn && !paused && dispatch == null) table.idle(dt);
        if (invite != null) {
            runner.held = runner.hidden = true;
            if (!paused && dispatch == null) invite.update(dt);
            if (invite.gone) upToTable();
        }
    }

    /** At the dominoes, she and Sofia, however they came: the game. */
    private void upToTable() {
        invite = null;
        runner.held = runner.hidden = false;
        sofiaUp = true;
        host.saveInt(SAVE_ASKED, 1);
        Indoors in = indoors;
        float u = DominoTable.u(in), v = DominoTable.V - DominoTable.HER_B + 0.75f;
        runner.put(in.wx(u, v), Indoors.FLOOR + Rooms.GALLERY, in.wz(u, v), in.heading(0f, -1f));
        openTable(DOMINOES, false);
    }

    /** She is at the table: in its room, or (solo) from home's list, the same table before her all the same. */
    private void openTable(int kind, boolean solo) {
        tableSolo = solo;
        if (table == null || tableKind != kind) {
            tableKind = kind;
            table = laidTable(kind);
        }
        table.left = false;
        tableRoom = kind >= MATES ? null : !solo ? indoors : kind == DOMINOES ? townHallRoom() : Rooms.archive(City.archiveDoorX(), City.archiveWallZ());
        tableOn = true;
        swapT = -1f;
        letGo();
        host.sound(Synth.TOCK, 0.35f, 0.9f);
        host.buzz(20);
    }

    /** The town hall's hall, she not in it. */
    private Indoors townHallRoom() {
        float dx = (City.TOWNHALL_I + 0.5f) * City.CELL, dz = City.TOWNHALL_J * City.CELL + City.FRONT - 1.5f;
        float[] lift = new float[liftOf.length], house = new float[houseOf.length];
        city.liftNear(dx, dz, 0f, 10f, lift, house, true);
        return Rooms.townHall(house);
    }

    /** The game a step on: its sounds; over, the report; gone back from, kept as it stands. */
    private void tableStep(float dt) {
        Tabletop t = table;
        t.update(dt);
        if (tableRoom != null && tableRoom.townHall) Rooms.townHallStep(tableRoom, dt, runner);
        int heard = t.heard();
        if ((heard & Tabletop.UP) != 0) host.sound(Synth.TOCK, 0.14f, 1.9f);
        if ((heard & Tabletop.SET) != 0) {
            host.sound(Synth.TOCK, 0.5f, tableKind == DOMINOES ? 1.6f : 1.25f);
            host.buzz(12);
        }
        if ((heard & (Tabletop.SET | Tabletop.UP)) != 0) saveTable();
        if ((heard & Tabletop.TOOK) != 0) host.sound(Synth.TOCK, 0.4f, 0.75f);
        if ((heard & Tabletop.CROWNED) != 0) host.sound(Synth.CHIME, 0.35f, 1.5f);
        if ((heard & Tabletop.WRONG) != 0) {
            host.sound(Synth.TOCK, 0.3f, 0.5f);
            host.buzz(30);
        }
        if (t.done()) {
            saveTable();
            String name = TABLES[tableKind];
            host.saveInt(name + "games", host.loadInt(name + "games") + 1);
            host.saveInt(name + "level", Math.max(0, Math.min(t.levels() - 1, t.level + t.ended)));
            letGo();
            host.sound(Synth.CHIME, 0.4f, t.ended > 0 ? 1.2f : 0.75f);
            if (t.ended > 0) {
                like(Dispatch.CRATES_LIKES, WIN_HEARTS / 2);
                saveLikes();
            }
            encore = new Encore(tableKind == DOMINOES ? Encore.DOMINOES : tableKind == MATES ? Encore.MATES : tableKind == CHESS ? Encore.CHESS : Encore.DRAUGHTS, t.report());
        } else if (t.left) {
            saveTable();
            boolean solo = tableSolo;
            closeTable();
            host.sound(Synth.TOCK, 0.3f, 0.9f);
            if (solo) sofaChoice(null);
        }
    }

    private void closeTable() {
        tableOn = false;
        tableSolo = false;
        tableRoom = null;
        table = null;
        letGo();
    }

    /** The frame while she is at the table, the one she plays across it. */
    private void drawTable(DrawList d) {
        java.util.Arrays.fill(d.flat, 0);
        if (flatPx == null || flatPx.a != d.flat) flatPx = new Px(d.w, d.h, d.flat);
        Px f = flatPx;
        d.hudRows = 0;
        Indoors in = tableRoom;
        if (in == null) {
            d.fogStart = 8f;
            d.fogScale = 150f;
            Daylight.light(d, hour);
        } else in.light(d);
        table.light(d, in);
        d.outdoors = false;
        float focal = table.eye(in, eyeNow, W);
        camIn(d, eyeNow, focal, false);
        if (in == null) {
            // the market round it, the town going by as it stood
            city.draw(d, eyeNow[0], eyeNow[2], 0f, 1f);
            if (!tableSolo) walkers.draw(d, eyeNow[0], eyeNow[2], 0f, 1f);
        } else in.draw(d);
        if (in != null && in.townHall) Rooms.townHallFolk(d, in, time + table.clock, false, false, handsAt);
        table.draw(d, in, true);
        table.other(d, in, true);
        table.flat(f, W, h, host.loadInt(TABLES[tableKind] + "games") == 0);
        if (encore != null) encore.draw(f, Lang.lines("encore.again", 0, null)[0], Lang.lines("encore.home", 0, null)[0]);
        hearts.draw(f, W, h, false);
        nightFlat(f);
        cornerFlat(f);
        meter(f);
        d.badgeN = 0;
        d.tube[0] = d.tube[2] = 0f;
    }

    /** For the desktop stand: a table game on its own opened at once (level: the other so good; less than nothing, as kept). */
    void standTable(int kind, int level) {
        if (encore != null) encoreClear();
        if (level >= 0) host.saveInt(TABLES[kind] + "level", level);
        dispatch = null;
        openTable(kind, true);
    }

    /** For the desktop stand: a move of hers, as one who plays so well would make it; how the game stands. */
    String standTablePlay(int good) {
        if (table == null) return "no table";
        boolean went = tableOn && table.standPlay(good);
        return (went ? "moved; " : "") + table.stands();
    }

    /** Whether a match of darts is on, she at the line. */
    private boolean dartsOn() {
        return darts != null && darts.playing() && indoors != null && indoors.store && dispatch == null && !paused;
    }

    /** Whether she stands on the line's mark before the board. */
    private boolean atOche() {
        Indoors in = indoors;
        float u = in.u(runner.x, runner.z), v = in.v(runner.x, runner.z), o = Darts.ocheV(in);
        return Math.abs(u - Darts.BU) < 0.4f && v > o - 0.75f && v < o + 0.15f;
    }

    /**
     * A frame in the warehouse: Anna and the brum at darts while she watches; she steps onto the
     * mark at the line, and Anna plays her; the match over or gone past, she steps back from the line.
     */
    private void storeHall(float dt) {
        boolean in = indoors != null && indoors.store;
        if (!in) {
            darts = null;
            if (dartsHid) {
                runner.hidden = false;
                dartsHid = false;
            }
            return;
        }
        if (darts == null) darts = new Darts(0xDA2751L + (long) (time * 1000f));
        boolean was = darts.playing();
        int got = darts.update(paused || dispatch != null ? 0f : dt);
        float loud = was ? 1f : 0.55f;
        if ((got & Darts.THROWN) != 0) host.sound(Synth.WHOOSH, 0.18f * loud, 1.8f);
        if ((got & Darts.HIT) != 0) host.sound(Synth.TOCK, 0.45f * loud, 1.5f);
        if ((got & (Darts.WALL | Darts.BOUNCED)) != 0) {
            host.sound(Synth.TOCK, 0.35f * loud, 0.75f);
            host.sound(Synth.PLASTIC, 0.25f * loud, 1.3f);
        }
        if ((got & Darts.GREAT) != 0 && was) {
            host.sound(Synth.CHIME, 0.35f, (got & Darts.ROBIN) != 0 ? 1.9f : 1.5f);
            host.buzz(25);
        }
        if ((got & Darts.WON) != 0) {
            host.sound(Synth.CHIME, 0.6f, 1f);
            host.buzz(60);
            like(DARTS_LIKES, 3);
            saveLikes();
        }
        if ((got & (Darts.LOST | Darts.DRAWN)) != 0) host.sound(Synth.CHIME, 0.35f, 0.75f);
        if ((got & Darts.OFF) != 0) offOche();
        if (darts.playing()) return;
        boolean at = atOche();
        if (!at) dartsAway = true;
        if (at && dartsAway && dispatch == null && !paused && swapT < 0f && !runner.inAir()) {
            dartsAway = false;
            darts.start();
            runner.hidden = true;
            dartsHid = true;
            errand = NO_ERRAND;
            runner.stopLead();
            letGo();
        }
    }

    /** For the desktop stand: her in the warehouse, just in at its small door. */
    void standStore() {
        if (indoors != null) leave();
        if (driving != null) getOut();
        indoors = Rooms.store(City.storeDoorX(), City.storeDoorZ());
        indoors.enter(runner, false);
        runner.recenter();
    }

    /** For the desktop stand: the match, told. */
    String standDarts() {
        Darts g = darts;
        if (g == null) return "no darts";
        return String.format("state %d, practice %d, round %d, thrown %d, her %d, Anna %d, winner %d, watching %d, stuck %d, last %d (%d)",
                g.state, g.practice, g.round, g.thrown, g.hers, g.annas, g.winner, g.watching, g.stuck, g.popPoints, g.popWhat);
    }

    /** She back from the line, a step before it, facing the board; seen again. */
    private void offOche() {
        Indoors in = indoors;
        if (in == null) return;
        float v = Darts.ocheV(in) - 1.1f;
        runner.put(in.wx(Darts.BU, v), Indoors.FLOOR, in.wz(Darts.BU, v), in.heading(0f, 1f));
        runner.recenter();
        runner.hidden = false;
        dartsHid = false;
        letGo();
    }

    private boolean rinkOn() {
        Rink g = rinkNow();
        return g != null && g.playing() && indoors != null && indoors.rink && dispatch == null && !paused;
    }

    /** The rink's job let go of: she seen again. */
    private void dropRink() {
        rink = null;
        if (rinkHid) {
            runner.hidden = false;
            rinkHid = false;
        }
    }

    /** Whether she goes in at the rink's doors now: in the porch before them, walking toward them, or standing there a moment. */
    private boolean rinkDoor(float dt) {
        Runner r = runner;
        if (r.inAir() || r.climbing() || !City.atRink(r.x, r.z) || time - rinkOutAt < ARCADE_AGAIN) {
            rinkWait = 0f;
            return false;
        }
        boolean toward = r.speed > 0.3f && (float) Math.cos(r.heading) > 0.3f;
        rinkWait = r.speed < 1f ? rinkWait + dt : 0f;
        if (!toward && rinkWait < LIFT_STAND) return false;
        rinkWait = 0f;
        return true;
    }

    /**
     * A frame in the rink's hall: off the ice, on foot, she walks onto it through the gate and the
     * game begins (the job's once she is in for it, or one on no job); on it, the game goes on; a
     * game won, she is off the ice again.
     */
    private void rinkHall(float dt) {
        boolean in = indoors != null && indoors.rink;
        if (!in) {
            rinkFree = null;
            if (rinkHid) {
                runner.hidden = false;
                rinkHid = false;
            }
            return;
        }
        Rink g = rinkNow();
        if (g == null) return;
        if (rink != null && g.update(paused || dispatch != null ? 0f : dt) == Rink.OFF && rinkHid) offIce();
        if (!g.playing()) {
            boolean may = rink != null ? g.step == Rink.INSIDE : g.step == Rink.GO;
            if (may && dispatch == null && !paused && swapT < 0f && !runner.inAir() && Rink.onIce(runner.x, runner.z)) {
                g.start();
                runner.hidden = true;
                rinkHid = true;
                errand = NO_ERRAND;
                runner.stopLead();
                letGo();
            }
            return;
        }
        if (rink == null) {
            int got = g.update(paused || dispatch != null ? 0f : dt);
            if (got == Rink.WON) {
                // a game won on no job: likes for it, the hearts up the side
                like(HOCKEY_LIKES, 3);
                saveLikes();
            }
            if (got == Rink.OFF) offIce();
            return;
        }
    }

    /** A game on the rink from home's list: she in its hall, on the ice, the black brum across from her. */
    private void openHockey() {
        if (seated()) indoors.seated = false;
        if (indoors != null) leave();
        if (driving != null) getOut();
        indoors = Rooms.rink(City.rinkDoorX(), City.rinkDoorZ());
        indoors.enter(runner, false);
        rinkFree = new Rink(host, false, 0x81CEL + (long) (time * 1000f));
        runner.put(Rink.wx(0f, -Rink.HOME_Z * Rink.L), Indoors.FLOOR, Rink.wz(0f, -Rink.HOME_Z * Rink.L), Rink.yawOf(0f, 1f));
        runner.recenter();
        rinkFree.start();
        runner.hidden = true;
        rinkHid = true;
        letGo();
    }

    /** Off the ice: she on her own feet before the gate again, the game put by. */
    private void leaveIce() {
        Rink g = rinkNow();
        if (g != null) g.stop();
        offIce();
    }

    private final float[] offAt = new float[3];

    private void offIce() {
        Rink.offIce(offAt);
        runner.put(offAt[0], Indoors.FLOOR, offAt[1], offAt[2]);
        runner.recenter();
        runner.hidden = false;
        rinkHid = false;
        letGo();
    }

    /**
     * Over the frame, the rink: the clock in the corner; out of the hall, its name at the top and
     * its mark over the doors; in it, the gate onto the ice; on the ice, the score (drawn with the hall).
     */
    private void rinkFlat(DrawList d, Px f) {
        int ink = 0xFF1E2A36, cream = 0xFFF4E8D2, green = 0xFF46D27E;
        Rink g = rink;
        if (g.playing()) return;
        String clock = clock(g.doneAt >= 0f ? g.doneAt : g.clock);
        shadowed(f, clock, W - PixelFont.width(clock, 2) - 8, 14, 2, cream, ink);
        boolean in = indoors != null && indoors.rink;
        if (!in) {
            wordAtTop(f, "goal.rink", mission.round, green, ink);
            placeMark(d, f, City.rinkDoorX(), City.WALK_TOP + 3.2f, City.rinkDoorZ() - 0.9f, Marks.RINK, Marks.OPEN);
            return;
        }
        if (g.step == Rink.INSIDE) {
            wordAtTop(f, "goal.rink.ice", mission.round, green, ink);
            Rink.gate(goal);
            placeMark(d, f, goal[0], Indoors.FLOOR + 2.4f, goal[1], Marks.RINK, Marks.OPEN);
        } else if (g.step == Rink.DONE) hallWayHome(d, f);
    }

    /** In one of the town's halls, its game over or none: the way home, out of its doors, green, its word at the top. */
    private void hallWayHome(DrawList d, Px f) {
        wordAtTop(f, waiting != null || rink != null ? "goal.done" : "goal.home", mission.round, 0xFF46D27E, 0xFF232A4A);
        placeMark(d, f, indoors.wx(0f, 0.4f), Indoors.FLOOR + 2.8f, indoors.wz(0f, 0.4f), Marks.HOUSE, Marks.OPEN);
    }

    /** For the desktop stand: the rink's game now; with a word, its player played by a hand, or a game begun. */
    String standRink(String what) {
        Rink g = rinkNow();
        if (g == null) return "no rink now";
        if (what.equals("auto")) g.auto = true;
        else if (what.equals("hand")) g.auto = false;
        else if (what.equals("off")) leaveIce();
        else if (what.equals("shot") && g.playing()) g.standShot();
        else if (what.equals("against") && g.playing()) g.standAgainst();
        else if (what.equals("on") && !g.playing() && indoors != null && indoors.rink) {
            runner.put(Rink.wx(Rink.GATE_X, -Rink.L + 0.12f), Indoors.FLOOR, Rink.wz(Rink.GATE_X, -Rink.L + 0.12f), Rink.yawOf(0f, 1f));
            runner.recenter();
        }
        return g.state() + ", hidden " + runner.hidden;
    }

    private float arcadeWait;
    /** Whether she is hidden while the chute is open. */
    private boolean arcadeHid;

    /** The arcade's job let go of: she seen again, if she was hidden at the chute. */
    private void dropArcade() {
        arcade = null;
        if (arcadeHid) {
            runner.hidden = false;
            arcadeHid = false;
        }
    }

    /** For the desktop stand: a finger on washer k of the chute where it is on the screen (-1: the way past, -2: back, -3: laid again); how it stands. */
    String standChute(int k) {
        if (!chuteOn()) return "no chute now";
        Chute ch = arcade.chute;
        float[] xy = new float[2];
        if (k >= 0) ch.at(k, xy);
        if (k == -1) ch.skip();
        else if (k == -2) ch.left = true;
        else if (k == -3) ch.again();
        else touch(DOWN, xy[0], xy[1]);
        touch(UP, xy[0], xy[1]);
        return "chute: " + ch.moves + " touches of " + ch.fewest + " at the fewest, way " + java.util.Arrays.toString(ch.way) + (ch.open() ? ", open" : "");
    }

    private final float[] guestR = new float[4];
    /** The flash over the mountain: due once she leaves the arcade after its job; seconds since it began (-1: none). */
    /**
     * People about a car she rams run off within so far of the blow for the lightest knock, so far
     * for the hardest (20 m/s); those sitting get up from so hard a blow on (10 m/s).
     */
    static final float RAM_SCARE_NEAR = 3.5f, RAM_SCARE_FAR = 10f, RAM_SCARE_SEATED = 0.5f;
    private boolean violetDue;
    private float violetT = -1f;
    static final float VIOLET_FROM = 0.4f, VIOLET_FOR = 1.6f;
    /**
     * When the due flash comes: out of doors, so far from the arcade's door at least, and the
     * mountain's top within so much of the middle of the frame (the lens shows about 0.3 either
     * side); not looked toward it, it comes anyway once she has been that far off so long.
     */
    static final float VIOLET_AWAY = 14f, VIOLET_IN_VIEW = 0.24f, VIOLET_LATEST = 12f;
    private float violetAwayFor;

    /** Each frame: the due flash begun when she can see the mountain from out in the street. */
    private void violetWatch(float dt) {
        if (!violetDue || indoors != null || dispatch != null || paused) {
            if (!violetDue) violetAwayFor = 0f;
            return;
        }
        Runner r = runner;
        float dx = r.x - City.arcadeDoorX(), dz = r.z - City.arcadeDoorZ();
        if (dx * dx + dz * dz < VIOLET_AWAY * VIOLET_AWAY) return;
        violetAwayFor += dt;
        float off = turnTo(eyeShot[3], (float) Math.atan2(Mountain.MX - eyeShot[0], Mountain.MZ - eyeShot[2]));
        if (Math.abs(off) > VIOLET_IN_VIEW && violetAwayFor < VIOLET_LATEST) return;
        violetDue = false;
        violetT = 0f;
    }

    /** The flash seen in the sky wherever she looks: the top of the frame washed violet a moment, under all else over the frame. */
    private void violetSky(Px f) {
        float a = violetNow();
        if (a <= 0.01f) return;
        int deep = (int) (h * 0.6f);
        for (int y = 0; y < deep; y++) {
            int al = Math.round(a * 185f * (1f - y / (float) deep));
            if (al <= 0) continue;
            int c = al << 24 | 0x9A5CFF;
            for (int x = 0; x < W; x++) f.set(x, y, c);
        }
    }

    /** How bright the flash is now, 0 to 1. */
    private float violetNow() {
        if (violetT < 0f) return 0f;
        float t = (violetT - VIOLET_FROM) / VIOLET_FOR;
        if (t <= 0f || t >= 1f) return 0f;
        float a = t < 0.15f ? t / 0.15f : (1f - t) / 0.85f;
        return a * a * (0.8f + 0.2f * (float) Math.sin(violetT * 40f));
    }

    /**
     * Over the mountain, a moment after she comes out of the arcade on its night: a thin violet
     * beam straight up from its top and a glow round its foot, flaring and gone, without a sound.
     */
    private void violet(DrawList d) {
        float a = violetNow();
        if (a <= 0.01f) return;
        int beam = Street.scale(0xC69AFF, a), glow = Street.scale(0x8A4AE8, a);
        float top = Mountain.TOP + 12f;
        d.box(Mountain.MX, top + 420f, Mountain.MZ, 2.2f, 420f, 2.2f, null, beam, DrawList.GLOW);
        d.box(Mountain.MX, top + 420f, Mountain.MZ, 6f, 420f, 6f, null, Street.scale(0x6A2AC8, a * 0.6f), DrawList.GLOW);
        d.box(Mountain.MX, top + 4f, Mountain.MZ, 26f * a + 4f, 4f, 26f * a + 4f, null, glow, DrawList.GLOW);
    }
    // in front of the mended machine: how long she has stood there; whether she may strike it (not
    // till she has left its front, once she has stepped back from it)
    private float frontStood;
    private boolean frontArmed = true;

    /** Where the game in the arcade's machine is shown, while it is played: x, y (top left), wide, high in the frame's pixels; else null. */
    float[] guestRect() {
        if (machine.state != Machine.PLAY || indoors == null || !indoors.arcade || dispatch != null || paused) return null;
        machine.rect(W, h, guestR);
        return guestR;
    }

    /** The game in the arcade's machine (for the renderer). */
    com.shumtugle.freedie.Guest guest() {
        return machine.game;
    }

    /** Whether the machine in the middle of the arcade is mended now: its job's chute cleared, or the job done before. */
    private boolean machineMended() {
        return arcade != null ? arcade.step >= Arcade.SOLVED : (kindsWon & (1 << 15)) != 0;
    }

    /**
     * A frame in the arcade: the machine played, or not; in front of the mended machine a moment
     * on foot, she strikes its button with her mallet and it comes on; its game's first level
     * passed on the job, the job done.
     */
    private void arcadeHall(float dt) {
        if (indoors == null || !indoors.arcade) {
            if (machine.on()) machine.leave();
            frontStood = 0f;
            return;
        }
        int got = machine.update(dt, h);
        if (got == Machine.BLOW) {
            host.sound(Synth.CLANG, 0.4f, 1.5f);
            host.sound(Synth.TOCK, 0.4f, 1.1f);
            host.buzz(35);
        } else if (got == Machine.LINE_UP) host.sound(Synth.TOCK, 0.25f, 1.9f);
        else if (got == Machine.GAME_ON) {
            host.sound(Synth.CHIME, 0.4f, 1.3f);
            host.buzz(30);
        }
        if (arcade != null && arcade.step == Arcade.SOLVED && machine.state == Machine.PLAY && machine.game != null
                && machine.game.level() > machine.levelFrom) {
            // the first level passed: the machine works, the job done; out of the hall the first
            // time, a flash over the mountain
            arcade.step = Arcade.DONE;
            arcade.doneAt = arcade.clock;
            if (!replaying()) violetDue = true;
            host.sound(Synth.CHIME, 0.5f, 0.9f);
        }
        if (machine.on() || !machineMended() || dispatch != null || paused) {
            frontStood = 0f;
            return;
        }
        Runner r = runner;
        float u = indoors.u(r.x, r.z) - Arcade.CU[Arcade.BROKEN], v = indoors.v(r.x, r.z) - Arcade.CV[Arcade.BROKEN];
        // the machine faces the door (its front toward -v)
        boolean front = !r.inAir() && v < -Arcade.CAB_DEEP - 0.1f && v > -Arcade.CAB_DEEP - 1.3f && Math.abs(u) < 0.6f && r.speed < 1.5f;
        // stepped back from it after playing: she has to go off and come up to it again
        if (!front) frontArmed = true;
        frontStood = front && frontArmed ? frontStood + dt : 0f;
        if (frontStood < 0.35f) return;
        frontStood = 0f;
        Arcade.button(indoors, handTo);
        r.lock(Toss.STRIKE_LOCK, handTo[0], handTo[2]);
        machine.strike();
        errand = NO_ERRAND;
        r.stopLead();
        letGo();
    }

    /** For the desktop stand: the arcade's machine now: off or on, the level of its game. */
    String standMachine() {
        return "machine " + machine.state + (machine.game != null ? ", level " + machine.game.level() : "") + (arcade != null ? ", job step " + arcade.step : "") + ", violet " + violetDue + " " + violetT;
    }

    /** Whether the chute in the broken machine is open over the frame, and the touches its. */
    private boolean chuteOn() {
        return arcade != null && arcade.step == Arcade.OPEN && indoors != null && indoors.arcade && dispatch == null && !paused;
    }

    /** When she last came out of the arcade's door; not in again so soon after. */
    private float arcadeOutAt = -100f;
    static final float ARCADE_AGAIN = 2f;

    /** Whether she goes in at the arcade's door now: on the pavement before it, walking toward it, or standing there a moment. */
    private boolean arcadeDoor(float dt) {
        Runner r = runner;
        if (r.inAir() || r.climbing() || !City.atArcade(r.x, r.z) || time - arcadeOutAt < ARCADE_AGAIN) {
            arcadeWait = 0f;
            return false;
        }
        // toward the door: north, up the town's z
        boolean toward = r.speed > 0.3f && (float) Math.cos(r.heading) > 0.3f;
        arcadeWait = r.speed < 1f ? arcadeWait + dt : 0f;
        if (!toward && arcadeWait < LIFT_STAND) return false;
        arcadeWait = 0f;
        return true;
    }

    /**
     * Over the frame, the arcade: the clock in the corner; out of the hall, its name at the top and
     * its mark over the door; in it, the back of the broken machine; its cover open, the chute (see panelFlat).
     */
    private void arcadeFlat(DrawList d, Px f) {
        int ink = 0xFF232A4A, cream = 0xFFF4E8D2, green = 0xFF46D27E;
        Arcade ar = arcade;
        String clock = clock(ar.doneAt >= 0f ? ar.doneAt : ar.clock);
        shadowed(f, clock, W - PixelFont.width(clock, 2) - 8, 14, 2, cream, ink);
        boolean in = indoors != null && indoors.arcade;
        if (!in) {
            wordAtTop(f, "goal.arcade", mission.round, green, ink);
            placeMark(d, f, City.arcadeDoorX(), City.WALK_TOP + 3.2f, City.arcadeDoorZ() - 0.6f, Marks.ARCADE, Marks.OPEN);
            return;
        }
        if (ar.step == Arcade.INSIDE) {
            wordAtTop(f, "goal.arcade.back", mission.round, green, ink);
            Arcade.goal(indoors, goal);
            placeMark(d, f, goal[0], Indoors.FLOOR + 2.4f, goal[1], Marks.ARCADE, Marks.OPEN);
            return;
        }
        if (ar.step == Arcade.SOLVED && !machine.on()) {
            // mended: to its front, its button
            wordAtTop(f, "goal.arcade.button", mission.round, green, ink);
            Arcade.button(indoors, goal);
            placeMark(d, f, goal[0], goal[1] + 1.1f, goal[2], Marks.ARCADE, Marks.OPEN);
        }
    }

    /** A stick's answer along one way: -1 to 1, nothing near its middle. */
    private static float stickAxis(float t, float c) {
        float v = Math.max(-1f, Math.min(1f, (t - c) / HELI_R)), a = Math.abs(v);
        return a < HELI_DEAD ? 0f : Math.signum(v) * (a - HELI_DEAD) / (1f - HELI_DEAD);
    }

    /** A frame at the controls: the sticks to the helicopter, she in the pilot's seat, the eye behind. */
    private void fly(float dt) {
        if (dispatch == null && !paused) heliHint = Math.max(0f, heliHint - dt);
        Copter cp = heli();
        float turn = leftStick >= 0 ? stickAxis(lTX, lCX) : 0f, lift = leftStick >= 0 ? -stickAxis(lTY, lCY) : 0f;
        float aside = rightStick >= 0 ? stickAxis(rTX, rCX) : 0f, ahead = rightStick >= 0 ? -stickAxis(rTY, rCY) : 0f;
        cp.pilot(dt, lift, turn, ahead, aside, city);
        cp.seat(true, seatAt);
        Runner r = runner;
        r.lounging = false;
        r.ride(dt, city, seatAt[0], seatAt[1], seatAt[2], cp.heading, 0f, seatAt[0], seatAt[1], seatAt[2], 0f);
        copterEye(cp, dt, true);
    }

    /** The thumbs at the controls: the left half of the glass the left stick, the right half the right; the pause; out, once down. */
    private void pilotTouch(int type, int id, float x, float y) {
        if (type == DOWN && paused) {
            if (!pauseRow(x, y)) paused = false;
            return;
        }
        if (type == DOWN && onButton(x, y, pauseX(), pauseY())) {
            paused = true;
            letGo();
            return;
        }
        if (type == DOWN && flying && heli().grounded && onLiftButton(x, y)) {
            leaveCopter();
            return;
        }
        float m = HELI_R + 4f;
        if (type == DOWN) {
            if (x < W * 0.5f && leftStick < 0) {
                leftStick = id;
                lCX = Math.max(m, Math.min(W * 0.5f - HELI_R * 0.5f, x));
                lCY = Math.max(h * 0.3f, Math.min(h - m, y));
                lTX = x;
                lTY = y;
            } else if (x >= W * 0.5f && rightStick < 0) {
                rightStick = id;
                rCX = Math.max(W * 0.5f + HELI_R * 0.5f, Math.min(W - m, x));
                rCY = Math.max(h * 0.3f, Math.min(h - m, y));
                rTX = x;
                rTY = y;
            }
        } else if (type == MOVE) {
            if (id == leftStick) {
                lTX = x;
                lTY = y;
            } else if (id == rightStick) {
                rTX = x;
                rTY = y;
            }
        } else if (type == UP) {
            if (id == leftStick) leftStick = -1;
            if (id == rightStick) rightStick = -1;
        }
    }

    static final String SAVE_TOLD_HELI = "told.heli";
    /** At the controls: the words by the sticks so long, the last part of it fading. */
    static final float HELI_HINT = 2.2f, HELI_HINT_FADE = 0.6f;
    private float heliHint;

    /** What each stick does, in a word or two over each, a moment after she takes the controls. */
    private void stickHints(Px f) {
        if (heliHint <= 0f) return;
        float a = Math.min(1f, heliHint / HELI_HINT_FADE);
        int ink = ((int) (a * 0xCC) << 24) | 0x232A4A, cream = ((int) (a * 255) << 24) | 0xF4E8D2;
        for (int k = 0; k < 2; k++) {
            String[] ls = Lang.lines(k == 0 ? "heli.left" : "heli.right", 0, null);
            float cx = W * (k == 0 ? HELI_LEFT : HELI_RIGHT);
            int y = (int) (h - HELI_UP - HELI_R - 12 - 11 * ls.length);
            for (int l = 0; l < ls.length; l++) {
                int w = PixelFont.width(ls[l], 1);
                shadowed(f, ls[l], (int) (cx - w * 0.5f), y + 11 * l, 1, cream, ink);
            }
        }
    }

    /** The two sticks: under the thumbs while they are down, faint where they would go; out, once it is down. */
    private void sticks(DrawList d) {
        for (int k = 0; k < 2; k++) {
            int f = k == 0 ? leftStick : rightStick;
            if (f < 0) {
                d.badge(W * (k == 0 ? HELI_LEFT : HELI_RIGHT), h - HELI_UP, HELI_R + 6f, Badges.BLANK, 0.3f, 0f);
                continue;
            }
            float cx = k == 0 ? lCX : rCX, cy = k == 0 ? lCY : rCY;
            float ox = (k == 0 ? lTX : rTX) - cx, oy = (k == 0 ? lTY : rTY) - cy, m = (float) Math.sqrt(ox * ox + oy * oy);
            if (m > HELI_R) {
                ox *= HELI_R / m;
                oy *= HELI_R / m;
            }
            d.badge(cx, cy, HELI_R + 6f, Badges.BLANK, 0.55f, 0f);
            d.badge(cx + ox, cy + oy, KNOB, Badges.KNOB, 0.9f, 0f);
        }
        if (flying && heli().grounded) d.badge(liftButtonX(), liftButtonY(), BUTTON + 4, Badges.EXIT, 0.95f, 0f);
    }

    /** For the desktop stand: the helicopter she flies put at (x, y, z) in the air, facing so, still. */
    void standCopterAt(float x, float y, float z, float heading) {
        Copter c = heli();
        if (c == null) return;
        c.x = x;
        c.y = y;
        c.z = z;
        c.heading = heading;
        c.vx = c.vz = c.vy = 0f;
        c.grounded = false;
        flyYaw = Float.NaN;
        flyKeep = Float.NaN;
    }

    /** For the desktop stand: out of the pickup, or of her own helicopter once it is down. */
    void standGetOut() {
        if (driving != null) getOut();
        else if (flying && parked.grounded) leaveCopter();
    }

    /** For the desktop stand: the helicopter, told. */
    String standCopter() {
        Copter c = heli();
        if (c == null) return "no helicopter";
        return String.format("helicopter at %.1f %.1f %.1f heading %.2f, %s%s%s, going %.1f %.1f up %.1f", c.x, c.y, c.z, c.heading,
                c.broken ? "broken" : "whole", c.grounded ? ", down" : ", in the air", piloting() ? ", she flies it" : "", c.vx, c.vz, c.vy)
                + (mend != null ? ", mend step " + mend.step : "") + String.format(", door %.1f %.1f, wait %.2f%s%s%s", copterDoor[0], copterDoor[1], copterWait,
                copterArmed ? ", armed" : "", runner.inAir() ? ", her in the air" : "", runner.climbing() ? ", climbing" : "") + ", swap " + swapT;
    }

    /** Over the frame, the mend: the clock in the corner; where the way goes now, in a word and a mark. */
    private void mendFlat(DrawList d, Px f) {
        int ink = 0xFF232A4A, cream = 0xFFF4E8D2, green = 0xFF46D27E;
        Mend m = mend;
        String clock = clock(m.over() ? m.doneAt : m.clock);
        shadowed(f, clock, W - PixelFont.width(clock, 2) - 8, 14, 2, cream, ink);
        String w = m.goalWord(truck());
        if (w == null || !m.goal(duty, truck(), runner, goal)) return;
        wordAtTop(f, w, mission.round, green, ink);
        placeMark(d, f, goal[0], goal[1], goal[2], m.mark(driving), Marks.OPEN);
    }

    // ---- her own chair in the concert hall: come up to it with the lights on, she sits ----
    /** The hall she is in, on the job or come back to (null: neither). */
    private Concert hall() {
        return concert != null ? concert : stayed;
    }

    /** Whether she sits in her chair in the hall. */
    boolean inChair() {
        Concert co = hall();
        return co != null && co.seated && indoors != null && indoors.concert;
    }

    /** Seated, a frame of it (true); or come up to it, down she sits (true); or not near it (false). */
    private boolean chair(float dt) {
        Concert co = hall();
        Runner r = runner;
        if (co == null) return false;
        if (!co.seated) {
            if (!co.atChair(indoors, r) || r.led() || r.throwing() >= 0f) return false;
            co.sit();
            errand = NO_ERRAND;
            r.stopLead();
            letGo();
            host.sound(Synth.WOOD, 0.5f, 0.6f);
            host.buzz(40);
        }
        r.lounging = true;
        co.chair(indoors, chairAt);
        r.ride(dt, indoors, chairAt[0], chairAt[1], chairAt[2], indoors.heading(0f, 1f), 0f, chairAt[0], chairAt[1] - 0.03f, chairAt[2], 0f);
        co.shot(indoors, eyeNow);
        r.eyeAt(eyeNow);
        return true;
    }

    /** Up from her chair, behind it, facing the stage: the music plays on. */
    private void offChair() {
        Concert co = hall();
        if (co == null || !co.seated) return;
        co.rise();
        co.offChair(indoors, chairAt);
        runner.getOut(chairAt[0], Indoors.FLOOR, chairAt[1], indoors.heading(0f, 1f));
        runner.recenter();
        runner.update(0f, city, cars, walkers);
        letGo();
    }

    /** In the dark after the concert: home, down on her sofa, the morning; the report when the dark has lifted. */
    private void wake() {
        if (driving != null) getOut();
        runner.getOut(runner.x, runner.y, runner.z, runner.heading);
        if (indoors != null) leave();
        swapT = -1f;
        indoors = homeRoom();
        indoors.enter(runner, false);
        runner.recenter();
        runner.update(0f, city, cars, walkers);
        sitDown();
        // the screen comes on once the dark has lifted and she has sat a moment
        seatedFor = -DAWN;
        dawn = DAWN;
        morning = (kindsWon & (1 << 8)) == 0;
    }

    /** The panel on its own, from home's screen: new wiring each time, as on a call out. */
    private void openSolo() {
        int panels = host.loadInt(SAVE_PANELS) + 1;
        host.saveInt(SAVE_PANELS, panels);
        solo = new Panel(Concert.GRID, panels * 0x9E3779B97F4A7C15L + 0x50105EEDL);
        soloClock = 0f;
        letGo();
        host.sound(Synth.LATCH, 0.5f, 1.3f);
        host.buzz(20);
    }

    /**
     * On the sofa, home's screen: the next job (the sign of the list over it), or the list, if no
     * story is left to come; first, if given, these lines (a report), the choice after them.
     */
    private void sofaChoice(String[] first) {
        int[] picks = nextChoice("sofa.next", "sofa.list");
        String[] lines = keptLines;
        if (first != null) {
            dispatch = new Dispatch(host, first).then(lines, picks);
            if (!listing) dispatch.listedNext();
        } else {
            dispatch = new Dispatch(host, lines).choices(picks);
            if (!listing) dispatch.listed();
        }
        letGo();
    }

    /**
     * The drive test is due: likes past the mark, not won yet, and no run of jobs that go on one
     * into the next broken off midway. It comes before any job left.
     */
    private boolean testDue() {
        return !testWon && likes >= SCOOTER_LIKES && !midRun();
    }

    /**
     * The runs of jobs that go on one into the next, a story of their own each (the glass, the
     * port, the concert hall; the puppy, the archive, the landing gear; the tow, the light): for
     * each that is not the first of its run, the one it goes on from (0, none).
     */
    private static int goesOnFrom(int k) {
        switch (k) {
            case 10: return 3;
            case 7: return 10;
            case 8: return 5;
            case 9: return 8;
            case 14: return 6;
            default: return 0;
        }
    }

    /**
     * Whether a run is broken off midway: the next job in its turn goes on from one already done
     * (or put by). Nothing is put in between (the drive test waits) till the run is through, even
     * if the game was left and come back to between them.
     */
    private boolean midRun() {
        int next = nextKind(), from = goesOnFrom(next);
        return from != 0 && passed(from);
    }

    /** Down on the sofa: the game kept, the screen to come on in a moment. */
    private void sitDown() {
        Indoors in = indoors;
        in.seated = true;
        seatedFor = 0f;
        sofaAsked = false;
        errand = NO_ERRAND;
        runner.stopLead();
        letGo();
        // kept: the mission to play next, what has been won
        host.saveInt(SAVE_MISSION, free ? mission.round + 1 : mission.round);
        host.saveInt(SAVE_PLATES, plates);
        saveLikes();
        host.sound(Synth.WOOD, 0.5f, 0.7f);
        host.buzz(40);
    }

    // ---- the jobs she knows: the next one to come, and what she can choose ----
    static final String SAVE_KINDS = "kinds";
    /** The kinds of mission won at least once, a bit each (1 << kind). */
    private int kindsWon;
    /** A choice's lines, as the last one was made. */
    private String[] keptLines;
    /** The last choice made is the list (no next job over it). */
    private boolean listing;
    /** The kinds that are games, played again and again; the rest are stories, played once, in their order. */
    static boolean game(int kind) {
        return kind == 1 || kind == 2 || kind == 10;
    }

    /**
     * The kinds in the order they come: the hunt, the folder, the rink; the glass, then at once the port and
     * the concert hall; the pass, the quarry, the light; the puppy, then at once the archive and the
     * landing gear; the navigator, the hot heads, the black cherry.
     */
    static final int[] ORDER = {1, 2, 16, 3, 10, 7, 4, 6, 14, 5, 8, 9, 11, 15, 12, 13};
    /** The order with what is still in the making in its place in it: the trials' (a job only they have comes next only in its own). */
    static final int[] DRAFT = {1, 2, 16, 3, 10, 7, 4, 6, 14, 5, 8, 9, 11, 15, 12, 17, 13};

    /** The order the jobs come in here: the game's, or, in a trial of one still in the making, with it in its place. */
    private int[] order() {
        if (trial != null) {
            for (int k : ORDER) if (k == trial.kind) return ORDER;
            return DRAFT;
        }
        return ORDER;
    }

    /** The next job to come: the first kind, in order, not yet done (0: none left). */
    int nextKind() {
        for (int k : order()) if (open(k)) return k;
        return 0;
    }

    /**
     * The job that follows the one now at once, on the dispatcher's screen where it ends, with no
     * way home between (0: none): the port after the glass, the concert hall after the port, the
     * archive after the puppy. Not after one played again, nor to one done or put by.
     */
    private int chainedAfter() {
        if (replaying()) return 0;
        int next = delivery != null ? 10 : port != null ? 7 : puppy != null ? 8 : 0;
        return next != 0 && !passed(next) ? next : 0;
    }

    /** Whether a kind is still to be played in its turn: neither won nor put by; the landing gear only after the archive. */
    private boolean open(int k) {
        if (passed(k)) return false;
        // the landing gear only after the archive; the light gone wrong only after the tow
        if (k == 9) return (kindsWon & (1 << 8)) != 0;
        return k != 14 || (kindsWon & (1 << 6)) != 0;
    }

    /** Whether a kind is behind her: won, or put by to be played when she likes. */
    boolean passed(int k) {
        return ((kindsWon | kindsSkipped) & (1 << k)) != 0;
    }

    // ---- the points of a job: where it has come to that need not be played again. Each job says
    // which it has come to; on a new one the game keeps it (the job, the point, its clock, where to
    // stand, a number of the job's own), and the disk shows a moment by the pause. A game closed in
    // the job opens there; under the pause the job can be taken up there again ----
    static final String SAVE_POINT = "point", SAVE_POINT_ROUND = "point.round", SAVE_POINT_CLOCK = "point.clock",
            SAVE_POINT_X = "point.x", SAVE_POINT_Y = "point.y", SAVE_POINT_Z = "point.z", SAVE_POINT_H = "point.h",
            SAVE_POINT_DATA = "point.data";
    /** How long the disk shows by the pause once a point is kept, seconds; how far right of the pause. */
    static final float POINT_SHOWN = 1.8f, POINT_RIGHT = 36f;
    /** The point of the job now kept last (0: none yet), and when. */
    private int pointSeen;
    private float pointKeptAt = -9f;
    private final float[] pointPlace = new float[3];

    /** The point the job now has come to (0: none); each job with points says its own. */
    private int pointNow() {
        if (free || over()) return 0;
        if (folder != null) return folder.point();
        if (museum != null) return museum.step >= Smoulder.HALL ? POINT_HALL : museum.step == Smoulder.HOUSE ? POINT_DOOR : museum.step >= Smoulder.BALCONY ? POINT_ROOF : 0;
        return chainPoint ? POINT_CHAINED : 0;
    }

    /**
     * A job begun at once where the one before it ended (no way home between) is taken up again
     * from where it began: that is its point. Its own clock from nothing, the job as new.
     */
    static final int POINT_CHAINED = 1;
    /** The museum's: up on its roof; at the balcony's door, it left shut; in the hall. */
    static final int POINT_ROOF = 2, POINT_DOOR = 3, POINT_HALL = 4;
    private boolean chainPoint;

    /** Where the job is taken up again from at its point now, into out (x, z, heading): the job's own place, or where she stands. */
    private void pointWhere(float[] out) {
        if (folder != null) {
            folder.pointAt(out);
            return;
        }
        if (museum != null && museum.step >= Smoulder.HALL) {
            // (indoors: out of doors, before it)
            out[0] = Museum.DOME_X;
            out[1] = MUSEUM_OUT_Z;
            out[2] = (float) Math.PI;
            return;
        }
        out[0] = runner.x;
        out[1] = runner.z;
        out[2] = runner.heading;
    }

    /** The job's clock at its point now: what its time is taken up again from. */
    private float pointClock() {
        if (folder != null) return folder.doneAt;
        if (museum != null) return museum.clock;
        return 0f;
    }

    /** A number of the job's own, kept with its point: whatever else it needs to be taken up again. */
    private int pointData() {
        return 0;
    }

    /** A new point come to: kept. */
    private void points() {
        int p = pointNow();
        if (p <= pointSeen) return;
        pointSeen = p;
        pointKeptAt = time;
        pointWhere(pointPlace);
        host.saveInt(SAVE_POINT, p);
        host.saveInt(SAVE_POINT_ROUND, mission.round);
        host.saveInt(SAVE_MISSION, mission.round);
        host.saveInt(SAVE_POINT_CLOCK, Float.floatToIntBits(pointClock()));
        host.saveInt(SAVE_POINT_X, Float.floatToIntBits(pointPlace[0]));
        host.saveInt(SAVE_POINT_Y, Float.floatToIntBits(museum != null && indoors == null ? runner.y : City.WALK_TOP));
        host.saveInt(SAVE_POINT_Z, Float.floatToIntBits(pointPlace[1]));
        host.saveInt(SAVE_POINT_H, Float.floatToIntBits(pointPlace[2]));
        host.saveInt(SAVE_POINT_DATA, pointData());
    }

    /** No point kept for the job now: it begun, done with or put by. */
    private void forgetPoint() {
        pointSeen = 0;
        pointKeptAt = -9f;
        if (host.loadInt(SAVE_POINT) != 0) host.saveInt(SAVE_POINT, 0);
    }

    /** Whether the job now (or, between jobs, the one to play next) has a point kept. */
    boolean pointKept() {
        int n = free ? mission.round + 1 : mission.round;
        return host.loadInt(SAVE_POINT) > 0 && host.loadInt(SAVE_POINT_ROUND) == n;
    }

    /** The game opened again in a job with a point kept: taken up there; false if it has none. */
    private boolean fromKept() {
        if (!pointKept()) return false;
        fromPoint();
        return true;
    }

    /** The job now (or the one to play next) begun again at its point kept: she where it is, its clock as it was. */
    private void fromPoint() {
        int n = free ? mission.round + 1 : mission.round;
        int p = host.loadInt(SAVE_POINT);
        float clock = Float.intBitsToFloat(host.loadInt(SAVE_POINT_CLOCK));
        float x = Float.intBitsToFloat(host.loadInt(SAVE_POINT_X)), y = Float.intBitsToFloat(host.loadInt(SAVE_POINT_Y));
        float z = Float.intBitsToFloat(host.loadInt(SAVE_POINT_Z)), hd = Float.intBitsToFloat(host.loadInt(SAVE_POINT_H));
        if (!sane(x) || !sane(y) || !sane(z) || !sane(hd) || !sane(clock)) {
            forgetPoint();
            return;
        }
        paused = false;
        if (driving != null) getOut();
        if (indoors != null) leave();
        errand = NO_ERRAND;
        runner.stopLead();
        letGo();
        for (Pickup q : duty.all) q.load = 0;
        mission.round = n - 1;
        again = false;
        begin(x, z);
        overFor = 0f;
        caughtSeen = 0;
        nextSlot = 0;
        struckSeen = 0;
        host.saveInt(SAVE_MISSION, n);
        boolean taken = folder != null ? folder.fromPoint(p, clock) : museum != null ? p >= POINT_ROOF && p <= POINT_HALL : p == POINT_CHAINED;
        if (!taken) return;
        chainPoint = folder == null && museum == null;
        if (museum != null) {
            museum.step = p == POINT_ROOF ? Smoulder.BALCONY : Smoulder.HOUSE;
            museum.clock = clock;
        }
        runner.put(x, Math.max(y, city.ground(x, z, y + 0.5f, 0f)), z, hd);
        if (museum != null && p == POINT_HALL) intoMuseum(false);
        runner.recenter();
        runner.update(0f, city, cars, walkers);
        // kept still: shown again, as it was when it was come to
        pointSeen = p;
        pointKeptAt = time;
        host.saveInt(SAVE_POINT, p);
        host.saveInt(SAVE_POINT_ROUND, n);
    }

    /** The disk by the pause a moment, a point just kept. */
    private void pointBadge(DrawList d) {
        float t = time - pointKeptAt;
        if (t < 0f || t > POINT_SHOWN) return;
        float shown = Math.min(1f, Math.min(t / 0.2f, (POINT_SHOWN - t) / 0.5f));
        d.badge(pauseX() + POINT_RIGHT, pauseY(), PAUSE_HALF, Badges.SAVE, 0.85f * shown, 0.5f + 0.5f * (float) Math.sin(t * 9f));
    }

    // ---- where she was: kept now and then, so that a game the system closed opens there again.
    // Between jobs on foot or at the wheel, just there; in a job, indoors, in the air or at the
    // crane, at home on the sofa, the job's screen to come (a job is not taken up halfway) ----
    static final String SAVE_WHERE = "where", SAVE_WX = "where.x", SAVE_WY = "where.y", SAVE_WZ = "where.z", SAVE_WH = "where.h";
    static final int WHERE_NONE = 0, WHERE_FOOT = 1, WHERE_WHEEL = 2, WHERE_SOFA = 3;
    /** How often it is kept, seconds. */
    static final float WHERE_KEPT_EVERY = 2f;
    private float whereKeptAgo;

    private void keepWhere() {
        whereKeptAgo = 0f;
        if (!passed(1)) return;
        int how = !free || indoors != null || aboard() || piloting() || craning ? WHERE_SOFA : driving != null ? WHERE_WHEEL : WHERE_FOOT;
        host.saveInt(SAVE_WHERE, how);
        if (how == WHERE_SOFA) return;
        boolean wheel = driving != null;
        host.saveInt(SAVE_WX, Float.floatToIntBits(wheel ? driving.x : runner.x));
        host.saveInt(SAVE_WY, Float.floatToIntBits(wheel ? driving.y : runner.y));
        host.saveInt(SAVE_WZ, Float.floatToIntBits(wheel ? driving.z : runner.z));
        host.saveInt(SAVE_WH, Float.floatToIntBits(wheel ? driving.heading : runner.heading));
    }

    /** The game opened again: where she was kept, if she was anywhere but at home's door. */
    private void resume() {
        int how = host.loadInt(SAVE_WHERE);
        if (how == WHERE_SOFA && fromKept()) return;
        if (how == WHERE_SOFA) {
            standSofa();
            return;
        }
        float x = Float.intBitsToFloat(host.loadInt(SAVE_WX)), y = Float.intBitsToFloat(host.loadInt(SAVE_WY));
        float z = Float.intBitsToFloat(host.loadInt(SAVE_WZ)), hd = Float.intBitsToFloat(host.loadInt(SAVE_WH));
        if (!sane(x) || !sane(y) || !sane(z) || !sane(hd)) return;
        if (how == WHERE_FOOT) {
            runner.put(x, Math.max(y, city.ground(x, z, y + 0.5f, 0f)), z, hd);
            runner.recenter();
        } else if (how == WHERE_WHEEL) standDrive(x, z, hd);
    }

    private static boolean sane(float v) {
        return !Float.isNaN(v) && !Float.isInfinite(v) && Math.abs(v) < 20000f;
    }

    // ---- a ride on a car's roof: the car carries her along and round with it, and the stream
    // gives its likes all the while ----
    /** Likes a second riding, and hearts a second drifting up; how long a ride is before they come. */
    static final float RIDE_LIKES = 30f, RIDE_HEARTS = 2.5f, RIDE_FROM = 1f;
    private float rideFor, rideOwed;

    /** The car she rode last step, or -1. */
    private int rodeLast = -1;

    /**
     * The car that carries her now, on foot over its roof: she stands on it, or comes down onto
     * it, or has leapt up off it (and goes on with it, as she would, till she lands); -1 for none.
     */
    private int riding() {
        int c = driving != null || indoors != null || aboard() || piloting() || craning ? -1 : cars.over(runner.x, runner.z);
        if (c >= 0) {
            float above = runner.y - cars.roofOf(c);
            boolean air = runner.state == Runner.AIR;
            boolean on = !air && runner.state == Runner.RUN && Math.abs(above) < Cars.RIDE_SLACK;
            boolean landing = air && runner.vy <= 0f && above > -Cars.RIDE_SLACK && above < 0.6f;
            boolean leapt = air && c == rodeLast && above > -Cars.RIDE_SLACK;
            if (!on && !landing && !leapt) c = -1;
        }
        rodeLast = c;
        return c;
    }

    /** The car c moved from (x0, z0) turned h0: she goes with it, where she stood on it, turned as it turned. */
    private void carried(int c, float x0, float z0, float h0, float dt) {
        float dh = cars.heading[c] - h0, cs = (float) Math.cos(dh), sn = (float) Math.sin(dh);
        float ox = runner.x - x0, oz = runner.z - z0;
        // turned about the up axis as its heading is (0 along +z, growing toward +x)
        float nx = ox * cs + oz * sn, nz = -ox * sn + oz * cs;
        runner.x = cars.x[c] + nx;
        runner.z = cars.z[c] + nz;
        runner.heading += dh;
        runner.eyeYaw += dh;
        float moved = Math.abs(cars.speed[c]);
        if (moved < 0.5f) return;
        rideFor += dt;
        if (rideFor < RIDE_FROM) return;
        hearts.drift(RIDE_HEARTS);
        rideOwed += RIDE_LIKES * dt;
        int n = (int) rideOwed;
        if (n > 0) {
            rideOwed -= n;
            like(n, 0);
        }
    }

    // ---- the hall no one knows of: found the first time, likes as never ----
    static final String SAVE_SECRET = "secret";
    static final int SECRET_LIKES = 100000, SECRET_HEARTS = 160;

    // ---- likes: what a job brings, a moment worth it, music listened to, a long flight in the town ----
    /** Hearts poured for a job won, and again over its report read at home. */
    static final int WIN_HEARTS = 70, REPORT_HEARTS = 90;
    /** A plate struck (or a rival's): so many likes, so many hearts. */
    static final int STRUCK_LIKES = 1000, STRUCK_HEARTS = 14;
    /** The road through the pass open. */
    static final int OPEN_LIKES = 5000, OPEN_HEARTS = 40;
    /** Music in the hall, listened to: likes a second, hearts a second drifting up. */
    static final float LISTEN_LIKES = 40f, LISTEN_HEARTS = 3f;
    /**
     * In the town, on foot: a flight at least so long (a leap off a roof, a long glide) brings
     * likes, more the longer, up to so many; hearts with them. Nothing for what she knocks down.
     */
    static final float STUNT_AIR = 1.8f, STUNT_LIKES = 150f;
    /** So many likes, all told, and her own scooter stands by home's door; a flight on it so long or more is paid, so much by its square. */
    static final int SCOOTER_LIKES = 2000000;
    static final float SCOOTER_AIR = 0.6f, SCOOTER_STUNT_LIKES = 400f;
    static final int STUNT_MOST = 5000, STUNT_HEARTS_MOST = 30;
    /** Likes come in a little at a time are kept at most so often, seconds. */
    static final float LIKES_KEPT_EVERY = 5f;
    /** What the job just won brought, for its report read at home. */
    private int waitingLikes;
    private boolean likesDirty;
    private float likesKeptAgo, listenOwed, airFor;

    /** Likes come in: so many more, and so many hearts poured up the side for them. */
    void like(int n, int pour) {
        if (trial != null) return;
        if (n <= 0 && pour <= 0) return;
        likes += Math.max(0, n);
        hearts.add(Math.max(0, n), pour);
        if (n > 0) likesDirty = true;
    }

    private void saveLikes() {
        host.saveInt(SAVE_LIKES, likes);
        likesDirty = false;
        likesKeptAgo = 0f;
    }

    /** In the concert hall while the music plays: likes a little at a time, a few hearts drifting up. */
    private void listened(float dt) {
        boolean music = indoors != null && indoors.concert
                && (concert != null && concert.playing() || stayed != null && stayed.playing());
        if (!music) {
            listenOwed = 0f;
            return;
        }
        hearts.drift(LISTEN_HEARTS);
        listenOwed += LISTEN_LIKES * dt;
        int n = (int) listenOwed;
        if (n > 0) {
            listenOwed -= n;
            like(n, 0);
        }
    }

    /** In the town on foot, between jobs: a long flight landed (on ground, a roof or in the sea) brings likes. */
    private void stunts(float dt) {
        if (!free || driving != null || piloting() || craning || indoors != null) {
            airFor = 0f;
            return;
        }
        if (runner.state == Runner.AIR) {
            airFor += dt;
            return;
        }
        float t = airFor;
        airFor = 0f;
        if (t < STUNT_AIR) return;
        int n = Math.min(STUNT_MOST, Math.round(STUNT_LIKES * t * t));
        like(n, Math.min(STUNT_HEARTS_MOST, 4 + Math.round(4f * t)));
    }

    // ---- a job put by: any job not won, at any time but in the air; on home's list, not done ----
    static final String SAVE_SKIPPED = "skipped";
    /** The kinds put by, not done, a bit each (1 << kind); one won later is taken off. */
    private int kindsSkipped;

    /** Whether the job now may be put by: any not won before, from its first moment; not in the air. */
    boolean canSkip() {
        if (free || aboard() || piloting()) return false;
        int k = kindOf(mission.round);
        return ((kindsWon & (1 << k)) == 0 || !game(k)) && !over();
    }

    /** Whether the job now is a story won before, played again from home's list. */
    boolean replaying() {
        int k = kindOf(mission.round);
        return !free && !game(k) && (kindsWon & (1 << k)) != 0;
    }

    /** The helicopter she had before a story played again, kept aside while it lasts (null: none). */
    private Copter aside;

    /** The helicopter put aside given back (unless the one just flown home is to stay hers). */
    private void putBackAside(boolean keepNew) {
        if (aside == null) return;
        if (!keepNew) parked = aside;
        aside = null;
    }

    /** The island as the jobs won leave it, once a story played again is over. */
    private void settleIsland() {
        boolean s = shutByJobs();
        if (s == Island.shut) return;
        if (s) shutIsland();
        else openIsland();
    }

    /** The job now put by: on home's list as not done, no pay; the town hers where she is. */
    private void skip() {
        int k = kindOf(mission.round);
        paused = false;
        if (craning) {
            craning = false;
            craneSolo = false;
            quay.putBack();
            runner.getOut(Quay.TOWER_X - 1.2f, City.WALK_TOP, Quay.TOWER_Z - 4.2f, (float) Math.PI);
        }
        if (solo != null) solo = null;
        if (encore != null) encoreClear();
        if (indoors != null && !indoors.home) {
            swapTo = TO_STREET;
            swap();
            swapT = -1f;
        }
        // a story played again and left: nothing put by, the world as it was
        boolean replay = replaying();
        if (!replay) {
            kindsSkipped |= 1 << k;
            host.saveInt(SAVE_SKIPPED, kindsSkipped);
        }
        host.saveInt(SAVE_MISSION, mission.round + 1);
        forgetPoint();
        String[] said = Lang.lines(replay ? "report.leave" : "report.skip", mission.round, null);
        lost = false;
        free = true;
        folder = null;
        delivery = null;
        dropArrival();
        rescue = null;
        puppy = null;
        crowd = null;
        tow = null;
        if (archive != null && archive.copter != null && parked == null) parked = archive.copter;
        archive = null;
        mend = null;
        port = null;
        lab = null;
        herd = null;
        cherry = null;
        dropArcade();
        dropRink();
        putBackAside(false);
        settleIsland();
        saveCopter();
        dropFault();
        dropMuseum();
        if (concert != null) concert.stop();
        concert = null;
        city.extra = null;
        chase = nobody;
        errand = NO_ERRAND;
        runner.stopLead();
        runner.held = false;
        overFor = 0f;
        retryAfter = false;
        letGo();
        dispatch = new Dispatch(host, said);
        host.buzz(30);
    }

    /**
     * Home's screen: under its head (head, from Lang), the next job and nothing else; or, if none
     * is left to come, the list (under listHead). Its lines are left in keptLines; what each picks
     * is given back.
     */
    /** Home's head with what has been won in all under its first line, once there is anything. */
    private String[] balanced(String[] h) {
        if (likes <= 0 || h.length == 0) return h;
        String sum = Lang.lines("home.sum", 0, null)[0].replace("{sum}", grouped(likes));
        // a head of one line (what the list is): the sum over it
        if (h.length == 1) return new String[] {sum, h[0]};
        boolean gap = h.length > 1 && h[1].isEmpty();
        String[] out = new String[h.length + (gap ? 2 : 1)];
        int at = gap ? 2 : 1;
        System.arraycopy(h, 0, out, 0, at);
        out[at] = sum;
        if (gap) out[at + 1] = "";
        System.arraycopy(h, at, out, at + (gap ? 2 : 1), h.length - at);
        return out;
    }

    private int[] nextChoice(String head, String listHead) {
        int k = nextKind();
        if (testDue()) {
            // the drive test, out of turn: the next job is it
            listing = false;
            String[] h = balanced(Lang.lines(head, 0, null));
            keptLines = new String[h.length + 2];
            System.arraycopy(h, 0, keptLines, 0, h.length);
            keptLines[h.length] = "";
            keptLines[h.length + 1] = Lang.lines("kind.drivetest", 0, null)[0];
            int[] picks = new int[keptLines.length];
            java.util.Arrays.fill(picks, -1);
            picks[h.length + 1] = Dispatch.DRIVETEST;
            return picks;
        }
        if (k == 0) return listChoice(listHead);
        listing = false;
        String[] h = balanced(Lang.lines(head, 0, null));
        keptLines = new String[h.length + 2];
        System.arraycopy(h, 0, keptLines, 0, h.length);
        keptLines[h.length] = "";
        keptLines[h.length + 1] = Lang.lines("kind." + k, 0, null)[0];
        int[] picks = new int[keptLines.length];
        java.util.Arrays.fill(picks, -1);
        picks[h.length + 1] = k;
        return picks;
    }

    /**
     * The list, under its head: only what is hers to choose, the newest at the top and the first
     * at the bottom: the next story, if one is left; the panel on its own, once the concert hall
     * is done; the stock's crates and the charge's box on their own, once their jobs are; the games she has played (the folder, the hunt). Nothing of what is still to come
     * after the next.
     */
    private int[] listChoice(String head) {
        listing = true;
        String[] h = balanced(Lang.lines(head, 0, null));
        java.util.ArrayList<String> l = new java.util.ArrayList<String>(java.util.Arrays.asList(h));
        java.util.ArrayList<Integer> p = new java.util.ArrayList<Integer>();
        for (int k = 0; k < h.length; k++) p.add(-1);
        l.add("");
        p.add(-1);
        int next = nextKind();
        // the drive test, due: first of all
        if (testDue()) {
            l.add(Lang.lines("kind.drivetest", 0, null)[0]);
            p.add(Dispatch.DRIVETEST);
        }
        if (next > 0 && !game(next)) {
            l.add(Lang.lines("kind." + next, 0, null)[0]);
            p.add(next);
        }
        // the stories put by, not done: to be played when she likes
        for (int k = KINDS; k >= 1; k--) {
            if (game(k) || (kindsSkipped & (1 << k)) == 0 || k == 9 && (kindsWon & (1 << 8)) == 0) continue;
            l.add(Lang.lines("list.undone", 0, null)[0].replace("{job}", Lang.lines("kind." + k, 0, null)[0]));
            p.add(k);
        }
        // the stories won, each to be played again from its beginning: by name in the list while
        // the list has room for them all, the newest at the top; past that, on a screen of their own
        java.util.ArrayList<String> played = new java.util.ArrayList<String>();
        games(played, new java.util.ArrayList<Integer>(), true);
        int won = 0, rest = played.size();
        for (int k = 1; k <= KINDS; k++) {
            if (!game(k) && (kindsWon & (1 << k)) != 0) won++;
            if (game(k) && ((kindsWon & (1 << k)) != 0 || k == next || (kindsSkipped & (1 << k)) != 0)) rest++;
        }
        if (won > 0 && p.size() - h.length - 1 + won + rest <= LIST_ROOM) {
            for (int k = KINDS; k >= 1; k--)
                if (!game(k) && (kindsWon & (1 << k)) != 0) {
                    l.add(Lang.lines("kind." + k, 0, null)[0]);
                    p.add(k);
                }
        } else if (won > 0) {
            l.add(Lang.lines("list.stories", 0, null)[0]);
            p.add(Dispatch.STORIES);
        }
        games(l, p, true);
        for (int k = KINDS; k >= 1; k--) {
            boolean by = (kindsSkipped & (1 << k)) != 0;
            if (!game(k) || (kindsWon & (1 << k)) == 0 && k != next && !by) continue;
            l.add(by ? Lang.lines("list.undone", 0, null)[0].replace("{job}", Lang.lines("kind." + k, 0, null)[0])
                    : Lang.lines("kind." + k, 0, null)[0]);
            // the containers once done: at the crane from here, no way to go
            p.add(k == 10 && (kindsWon & (1 << 10)) != 0 ? Dispatch.YARD : k);
        }
        keptLines = l.toArray(new String[0]);
        int[] out = new int[p.size()];
        for (int k = 0; k < out.length; k++) out[k] = p.get(k);
        return withFree(out);
    }

    /**
     * The games there are no way to go to, each once it has been met with in the town: added to the
     * list by name while they are few (short), or as one line, the games, with a screen of their own.
     */
    private void games(java.util.ArrayList<String> l, java.util.ArrayList<Integer> p, boolean small) {
        java.util.ArrayList<String> name = new java.util.ArrayList<String>();
        java.util.ArrayList<Integer> pick = new java.util.ArrayList<Integer>();
        game(name, pick, (kindsWon & (1 << 7)) != 0, "kind.panel", Dispatch.SOLO);
        // the night drive test again, once won
        game(name, pick, testWon, "kind.drivetest", Dispatch.DRIVETEST);
        // the stock's crates, once the delivery is done; the charge's box, once the pass is open; the
        // arcade's coin chute, once its machine is mended: a new one each time
        game(name, pick, (kindsWon & (1 << 3)) != 0, "kind.crates", Dispatch.STOCK);
        game(name, pick, (kindsWon & (1 << 4)) != 0, "kind.box", Dispatch.BOX);
        game(name, pick, (kindsWon & (1 << 15)) != 0, "kind.chute", Dispatch.CHUTE);
        // the dominoes with Sofia, once the folder is back at the town hall; the draughts with David, once the archive's job is done
        game(name, pick, (kindsWon & (1 << 2)) != 0, "kind.dominoes", Dispatch.DOMINOES);
        game(name, pick, (kindsWon & (1 << 8)) != 0, "kind.draughts", Dispatch.DRAUGHTS);
        // the whole game of chess, once she has sat down to a problem of Jose's
        game(name, pick, host.loadInt(SAVE_CHESS) > 0, "kind.chess", Dispatch.CHESS);
        // a game on the rink, once its job is done or put by: the black brum a little other each time
        game(name, pick, passed(16), "kind.hockey", Dispatch.HOCKEY);
        if (small && name.size() > GAMES_SHOWN) {
            l.add(Lang.lines("list.games", 0, null)[0]);
            p.add(Dispatch.GAMES);
            return;
        }
        l.addAll(name);
        p.addAll(pick);
    }

    /** So many games stand in the list by name; more have a screen of their own. */
    private static final int GAMES_SHOWN = 2;

    private static void game(java.util.ArrayList<String> name, java.util.ArrayList<Integer> pick, boolean met, String key, int which) {
        if (!met) return;
        name.add(Lang.lines(key, 0, null)[0]);
        pick.add(which);
    }

    /** The games on a screen of their own, and the way back to the list; the picks as the stories' are. */
    private String[] gamesChoice() {
        java.util.ArrayList<String> l = new java.util.ArrayList<String>(java.util.Arrays.asList(Lang.lines("games.head", 0, null)));
        java.util.ArrayList<Integer> p = new java.util.ArrayList<Integer>();
        for (int k = 0; k < l.size(); k++) p.add(-1);
        l.add("");
        p.add(-1);
        games(l, p, false);
        l.add("");
        p.add(-1);
        l.add(Lang.lines("list.back", 0, null)[0]);
        p.add(Dispatch.TO_LIST);
        storyPicks = new int[p.size()];
        for (int k = 0; k < storyPicks.length; k++) storyPicks[k] = p.get(k);
        return l.toArray(new String[0]);
    }

    /**
     * Under the list, after a gap: a walk (the town hers, nothing picked), and, once her
     * helicopter is hers and whole, a flight in it from home's roof. Added to keptLines; the picks with them.
     */
    private int[] withFree(int[] picks) {
        boolean fly = flightOffered();
        int more = fly ? 3 : 2;
        String[] l = java.util.Arrays.copyOf(keptLines, keptLines.length + more);
        int[] p = java.util.Arrays.copyOf(picks, picks.length + more);
        int at = keptLines.length;
        l[at] = "";
        p[at] = -1;
        l[at + 1] = Lang.lines("kind.walk", 0, null)[0];
        p[at + 1] = Dispatch.WALK;
        if (fly) {
            l[at + 2] = Lang.lines("kind.flight", 0, null)[0];
            p[at + 2] = Dispatch.FLIGHT;
        }
        keptLines = l;
        return p;
    }

    /** Her own helicopter, whole, to be had for a flight from home's roof. */
    private boolean flightOffered() {
        return parked != null && !parked.broken && (kindsWon & (1 << 9)) != 0 && archive == null && mend == null;
    }

    /**
     * Her helicopter keeps watch on home's roof: once it is hers (flown the first time), whole, and
     * no job is on, left anywhere else it is back on the pad as soon as she is far from both it
     * and home (never before her eyes), and saved there.
     */
    private void copterHome() {
        Copter c = parked;
        if (c == null || c.broken || !free || piloting() || (kindsWon & (1 << 9)) == 0 || archive != null || mend != null) return;
        float px = City.HOME_DOOR_X, pz = City.HOME_DOOR_Z + City.HOME_HZ;
        float dx = c.x - px, dz = c.z - pz;
        if (dx * dx + dz * dz < 1f && c.y > City.HOME_HIGH - 1f) return;
        float rx = runner.x - c.x, rz = runner.z - c.z, hx = runner.x - px, hz = runner.z - pz;
        if (rx * rx + rz * rz < HOME_SEEN * HOME_SEEN || hx * hx + hz * hz < HOME_SEEN * HOME_SEEN) return;
        c.standAt(px, City.HOME_HIGH, pz, 0f, false);
        saveCopter();
    }

    /** A flight from home: her helicopter brought onto home's roof, her at its controls. */
    private void openFlight() {
        if (!flightOffered()) return;
        if (seated()) indoors.seated = false;
        if (indoors != null) leave();
        if (driving != null) getOut();
        parked.standAt(City.HOME_DOOR_X, City.HOME_HIGH, City.HOME_DOOR_Z + City.HOME_HZ, 0f, false);
        runner.put(City.HOME_DOOR_X - 1.5f, City.HOME_HIGH, City.HOME_DOOR_Z + City.HOME_HZ, 0f);
        runner.recenter();
        flying = true;
        parked.takeControls();
        takeSeat();
        saveCopter();
        letGo();
    }

    /** How many jobs home's list shows by name before the stories won go onto a screen of their own. */
    static final int LIST_ROOM = 10;

    /** What each line of the stories done picks, as the screen was last made. */
    private int[] storyPicks;

    /**
     * The stories won, the newest at the top, each to be played again from its beginning (the world
     * left as it is after it); under them the way back to the list. Its picks left in storyPicks.
     */
    private String[] storiesChoice() {
        String[] h = Lang.lines("stories.head", 0, null);
        java.util.ArrayList<String> l = new java.util.ArrayList<String>(java.util.Arrays.asList(h));
        java.util.ArrayList<Integer> p = new java.util.ArrayList<Integer>();
        for (int k = 0; k < h.length; k++) p.add(-1);
        l.add("");
        p.add(-1);
        for (int k = KINDS; k >= 1; k--) {
            if (game(k) || (kindsWon & (1 << k)) == 0) continue;
            l.add(Lang.lines("kind." + k, 0, null)[0]);
            p.add(k);
        }
        l.add("");
        p.add(-1);
        l.add(Lang.lines("list.back", 0, null)[0]);
        p.add(Dispatch.TO_LIST);
        storyPicks = new int[p.size()];
        for (int k = 0; k < storyPicks.length; k++) storyPicks[k] = p.get(k);
        return l.toArray(new String[0]);
    }

    /** For the desktop stand: a touch on the sign of the list over home's choice; false if it is not shown. */
    boolean standList() {
        float[] at = new float[2];
        if (dispatch == null || !dispatch.listSignAt(at)) return false;
        touch(DOWN, 0, at[0], at[1]);
        touch(UP, 0, at[0], at[1]);
        return true;
    }

    // ---- the way home told after a job: once in a game ----
    static final String SAVE_TOLD = "told.home";
    private boolean told;
    /** When (by the wall clock) the last job was won; how long "done" is said under the way home. */
    private float wonAt = -99f;
    static final float WON_SAID = 6f;

    /** The screen let go by the sign of the way back: she gets up once the walls have drawn back. */
    private boolean standAfter;

    /** Up from the sofa, a step before it, facing the room. */
    private void standUp() {
        Indoors in = indoors;
        if (in == null || !in.seated) return;
        in.seated = false;
        in.sofaArmed = false;
        in.beforeSofa(sofaAt);
        runner.getOut(sofaAt[0], Indoors.FLOOR, sofaAt[1], in.seatHeading());
        runner.recenter();
        runner.update(0f, city, cars, walkers);
        letGo();
    }

    /** Whether she sits on home's sofa. */
    boolean seated() {
        return indoors != null && indoors.seated;
    }

    /** Out of doors again. */
    private void leave() {
        indoors = null;
        runner.room = null;
        runner.held = false;
        liftArmed = false;
    }

    /** The dark of a door over the frame, coming down and lifting. */
    private void swapFlat(Px f) {
        if (swapT < 0f) return;
        darken(f, swapT < SWAP ? swapT / SWAP : Math.max(0f, 1f - (swapT - SWAP) / SWAP));
    }

    /** The dark coming down at the end of the concert, and lifting at home in the morning. */
    private void nightFlat(Px f) {
        float dark = Math.max(concert != null ? concert.dusk() : 0f, dawn / DAWN);
        if (dark > 0f) darken(f, dark * dark * (3f - 2f * dark));
    }

    /** The frame gone so far into the dark, 0 to 1. */
    private static void darken(Px f, float dark) {
        int a = Math.round(255f * Math.min(1f, dark));
        for (int i = 0; i < f.a.length; i++) {
            int old = f.a[i], oa = old >>> 24;
            if (oa == 0) f.a[i] = (a << 24) | 0x0B0A0E;
            else f.a[i] = Px.mix(old, 0xFF0B0A0E, dark);
        }
    }

    /** Whether the back key means something here, rather than leaving the game. */
    boolean wantsBack() {
        return trials != null;
    }

    /** The trials' screen over the frame; every finger let go under it. */
    void openTrials() {
        trials = new Trials(trial != null ? trial.kind : 0);
        letGo();
        host.buzz(30);
    }

    /** For the desktop stand: a row of the trials' screen picked as if touched (a kind, Trials.LEAVE or SHUT). */
    void standTrialPick(int p) {
        if (trials == null) openTrials();
        trials.update(1f);
        if (p > 0) trialWanted = p;
        else if (p == Trials.LEAVE) trialWanted = -1;
        else trials = null;
    }

    /** For the desktop stand: a flock in the sky now (1), or a plane that has flown so many seconds. */
    void standFliers(int what, float seconds) {
        if (what == 1) fliers.standFlock();
        else fliers.standPlane(seconds);
    }

    /**
     * Over the frame: the five plates, alight as each is knocked off, in the corner; the clock in the other;
     * how far off the nearest one still loose is, in meters, at the top; and for every one out
     * of sight a burning mark at the edge the way it is, smaller the further. When the last is
     * caught, the count and the time large in the middle.
     */
    private void chaseFlat(DrawList d, Px f) {
        int fire = 0xFFF0581C, ink = 0xFF232A4A, cream = 0xFFF4E8D2;
        int got = mission.caught();
        String c = got + "/" + mission.brums.length;
        // the plates knocked off, alight in their slots once they have flown there; the empty slots dark
        int slots = 0;
        for (Chase g : mission.brums) {
            if (g.done() && g.slot < 0) g.slot = nextSlot++;
            if (g.slot >= 0 && g.sinceTaken() >= PLATE_POP + PLATE_FLY) slots |= 1 << g.slot;
        }
        for (int k = 0; k < mission.brums.length; k++) {
            boolean lit = (slots & (1 << k)) != 0;
            // one just lit swells a moment as the plate lands in it
            float pop = 1f;
            for (Chase g : mission.brums)
                if (g.slot == k) {
                    float since = g.sinceTaken() - PLATE_POP - PLATE_FLY;
                    if (since >= 0f && since < STAR_POP) pop = 1f + 0.35f * (float) Math.sin(Math.PI * since / STAR_POP);
                }
            star(f, STAR_X + k * STAR_STEP, 18, STAR_R * pop, STAR_TILT[k], lit, ink);
        }
        // a plate just knocked off: up off the brow, then across the frame into its slot
        for (Chase g : mission.brums) {
            float t = g.sinceTaken();
            if (t < 0f || t >= PLATE_POP + PLATE_FLY || g.slot < 0) continue;
            g.plateAt(at3);
            float sx = W * 0.5f, sy = h * 0.3f;
            if (d.project(at3[0], at3[1], at3[2], at)) {
                sx = at[0];
                sy = at[1];
            }
            float u = Math.max(0f, (t - PLATE_POP) / PLATE_FLY);
            float e = u * u * (3f - 2f * u);
            float tx = STAR_X + g.slot * STAR_STEP, ty = 18;
            float px = sx + (tx - sx) * e, py = sy + (ty - sy) * e - (float) Math.sin(Math.PI * e) * 30f;
            // big as it leaves her, small as it lands; turning over as it flies
            float size = (t < PLATE_POP ? 4f + 14f * t / PLATE_POP : 18f) * (1f - e) + 5f * e;
            float flip = Math.abs((float) Math.cos(g.plateSpin() * 0.5f)) * (1f - e) + e;
            plate(f, px, py, size, Math.max(0.15f, flip), 0xFF8FF5DF, 0xFF1E3A40, ink);
        }
        // the time the hunt still has, in the corner: in fire for its last minute, blinking for its last seconds
        float left = mission.left();
        String rest = clock(left);
        boolean blink = left > 0f && left < 10f && (time * 2f) % 1f > 0.5f;
        if (!blink) shadowed(f, rest, W - PixelFont.width(rest, 2) - 8, 14, 2, left < 60f ? fire : cream, ink);
        String clock = clock(mission.doneAt);
        if (mission.late) {
            String w = Lang.lines("late.short", mission.round, null)[0];
            shadowed(f, w, (W - PixelFont.width(w, 3)) / 2, h / 2 - 60, 3, fire, ink);
            String cc = got + "/" + mission.brums.length;
            shadowed(f, cc, (W - PixelFont.width(cc, 4)) / 2, h / 2 - 10, 4, cream, ink);
            return;
        }
        if (mission.over()) {
            int tw = PixelFont.width(c, 6);
            shadowed(f, c, (W - tw) / 2, h / 2 - 60, 6, fire, ink);
            tw = PixelFont.width(clock, 4);
            shadowed(f, clock, (W - tw) / 2, h / 2, 4, cream, ink);
            return;
        }
        String m = String.valueOf(Math.round(chase.apart));
        int tw = PixelFont.width(m, 3);
        shadowed(f, m, (W - tw) / 2, 14, 3, cream, ink);
        for (Chase g : mission.brums) {
            if (g.done()) continue;
            boolean seen = d.project(g.x, g.y + 1.5f, g.z, at)
                    && at[0] > 6 && at[0] < W - 6 && at[1] > 30 && at[1] < h - 6;
            if (seen) continue;
            // the way to it, from the middle of the frame, cut at its edge
            float ax = (float) Math.sin(runner.eyeYaw), az = (float) Math.cos(runner.eyeYaw);
            float vx = g.x - runner.x, vz = g.z - runner.z;
            float across = vx * az - vz * ax, along = vx * ax + vz * az;
            float ang = (float) Math.atan2(across, along);
            float ex = (float) Math.sin(ang), ey = -(float) Math.cos(ang);
            float cx = W * 0.5f, cy = h * 0.5f, k = Math.min((W * 0.5f - 12f) / Math.max(1e-3f, Math.abs(ex)),
                    (h * 0.5f - 34f) / Math.max(1e-3f, Math.abs(ey)));
            float px = cx + ex * k, py = cy + ey * k;
            float rr = 3.5f + 2.5f * Math.max(0f, Math.min(1f, 1f - (g.apart - 40f) / 360f));
            f.disc(px, py, rr + 1.5f, ink);
            f.disc(px, py, rr, fire);
            f.disc(px + ex * rr * 0.33f, py + ey * rr * 0.33f, rr * 0.42f, 0xFFFFD45A);
        }
    }

    /**
     * Over the frame, the folder's mission: how far off it is, in meters, at the top; a green ring
     * round it when it is in sight, and at the edge of the frame a green mark the way it is while
     * it is not; the reward and the
     * clock in one corner; in the other, for each rival, a burning mark and how far it still has
     * to go, rising as it climbs. Taken, the reward large in the middle; lost, a word for it.
     */
    private void folderFlat(DrawList d, Px f) {
        int fire = 0xFFF0581C, ink = 0xFF232A4A, cream = 0xFFF4E8D2, gold = 0xFFFFD45A, green = 0xFF46D27E;
        Folder fo = folder;
        String clock = clock(fo.over() ? fo.doneAt : fo.clock);
        shadowed(f, clock, W - PixelFont.width(clock, 2) - 8, 14, 2, cream, ink);
        // the rivals: a mark each, alight while it is about, and what it has still to go (till it is hers)
        for (int k = 0; k < Folder.RIVALS && !fo.hers; k++) {
            Chase g = fo.rivals[k];
            int y = 12 + k * 13;
            boolean about = !g.done();
            f.disc(14, y + 3, 4.5f, ink);
            f.disc(14, y + 3, 3.5f, about ? 0xFF000000 | Frida.VIOLET : 0xFF3A4660);
            if (!about) continue;
            String m = Math.round(fo.toGo(g)) + "";
            shadowed(f, m, 22, y, 1, g.y > 1f ? gold : cream, ink);
        }
        if (fo.hers) {
            // the clerk's words as she takes it; else where it goes now
            if (fo.handing()) {
                caption(f, "folder.hand");
                return;
            }
            if (fo.delivered() || !fo.goal(indoors, goal)) return;
            wordAtTop(f, fo.goalWord(indoors), mission.round, green, ink);
            placeMark(d, f, goal[0], goal[1], goal[2], fo.mark(indoors), Marks.OPEN);
            return;
        }
        if (fo.theirs) {
            String w = Lang.lines("lost.short", mission.round, null)[0];
            shadowed(f, w, (W - PixelFont.width(w, 3)) / 2, h / 2 - 40, 3, fire, ink);
            return;
        }
        if (fo.hers) return;
        String m = String.valueOf(Math.round(fo.apart(runner)));
        shadowed(f, m, (W - PixelFont.width(m, 3)) / 2, 14, 3, cream, ink);
        // where it is: a green ring round it in sight, a green mark at the edge out of sight
        boolean seen = d.project(fo.x, fo.y + 0.3f, fo.z, at) && at[0] > 6 && at[0] < W - 6 && at[1] > 30 && at[1] < h - 6;
        if (seen) {
            // the ring breathes a little, so the eye finds it
            float rr = 6.5f + 1.2f * (float) Math.sin(time * 5f);
            ring(f, at[0], at[1], rr + 1f, rr - 3f, ink);
            ring(f, at[0], at[1], rr, rr - 2f, green);
            return;
        }
        float ax = (float) Math.sin(runner.eyeYaw), az = (float) Math.cos(runner.eyeYaw);
        float vx = fo.x - runner.x, vz = fo.z - runner.z;
        float ang = (float) Math.atan2(vx * az - vz * ax, vx * ax + vz * az);
        float ex = (float) Math.sin(ang), ey = -(float) Math.cos(ang);
        // kept clear of the rivals' marks in the corner above
        float k = Math.min((W * 0.5f - 12f) / Math.max(1e-3f, Math.abs(ex)), (h * 0.5f - 60f) / Math.max(1e-3f, Math.abs(ey)));
        float px = W * 0.5f + ex * k, py = h * 0.5f + ey * k;
        f.disc(px, py, 6.5f, ink);
        f.disc(px, py, 5.5f, green);
        f.disc(px, py, 2.2f, 0xFFD9FFE6);
    }

    private final float[] goal = new float[3];

    /**
     * Over the frame, a delivery: how far off where the way goes now is, in meters, at the top, and
     * under it what it is (a pickup, the factory, the store, home); a green ring round it in sight,
     * a green mark at the edge of the frame the way it is while it is not; over a bay she is to
     * stand in, its sign (a crate taken up at the factory, put down at the store); the pay and the
     * clock in the corner, and the crates on the pickup she drives. Done, the pay large.
     */
    /** Whether the dispatcher has told how a pickup is driven: once in a game, the first time she is at a wheel. */
    static final String SAVE_TOLD_CAR = "told.car";

    /** A frame of the delivery: the dispatcher at the wheel the first time, near each gate, and once it is done. */
    private void deliveryStep(float dt) {
        if (show != null) {
            showStep(dt);
            return;
        }
        if (crates != null) {
            cratesStep(dt);
            return;
        }
        // the pickup brought: he waits at the doorway, the dispatcher says take the wheel; off in it, he goes
        if (arrival != null) {
            boolean waiting = arrival.update(dt, city, driving);
            arrival.face(runner.x, runner.z);
            if (waiting && !arrival.told && dispatch == null) {
                arrival.told = true;
                letGo();
                host.sound(Synth.CHIME, 0.4f, 1f);
                dispatch = new Dispatch(host, Lang.lines("delivery.given", mission.round, null));
            }
            if (arrival.state == Arrival.GONE) arrival = null;
        }
        int got = delivery.update(dt, duty, truck(), runner, host);
        // the pickup in the factory's bay, she out of it at the gate: in
        if (delivery.wantsIn(truck()) && indoors == null && swapT < 0f && crates == null && atGate(dt, true)) {
            host.sound(Synth.DOOR, 0.45f, 0.7f);
            go(TO_STOCK);
        }
        // in the stock, a few steps on toward the console: the dispatcher says the way is shut by
        // crates; once he is done, the stock from above
        Indoors in = indoors;
        if (in != null && in.stock && !in.stockCleared && !delivery.toldShut && swapT < 0f && dispatch == null
                && in.v(runner.x, runner.z) > STOCK_TOLD_V) {
            delivery.toldShut = true;
            cratesNext = true;
            letGo();
            dispatch = new Dispatch(host, Lang.lines("delivery.shut", mission.round, null));
        }
        if (in != null && in.stock && !in.stockCleared && delivery.toldShut && crates == null && !cratesNext
                && in.v(runner.x, runner.z) > cratesNextAt) {
            cratesNext = true;
            cratesNextAt = 1e9f;
        }
        if (cratesNext && dispatch == null && in != null && in.stock) {
            cratesNext = false;
            letGo();
            crates = new Crates(grownFloor(), false);
        }
        // the loaded pickup in the store's bay: the crates go up off it, the job done
        if (!delivery.atFactory() && delivery.docked != null && swapT < 0f && crates == null) go(TO_SHOW);
        String say = null;
        if (got == Delivery.IN && host.loadInt(SAVE_TOLD_CAR) == 0) {
            host.saveInt(SAVE_TOLD_CAR, 1);
            say = "delivery.car";
        } else if (got == Delivery.AT_FACTORY) say = "delivery.factory";
        else if (got == Delivery.AT_STORE) say = "delivery.store";
        else if (got == Delivery.DELIVERED && chainedAfter() == 0) say = "delivery.done";
        if (say == null) return;
        if (got == Delivery.DELIVERED) host.sound(Synth.CHIME, 0.6f, 1f);
        letGo();
        dispatch = new Dispatch(host, Lang.lines(say, mission.round, null));
    }

    // ---- the loading and the unloading, seen from on high ----

    /** How far into the stock she walks before the dispatcher says the way is shut. */
    static final float STOCK_TOLD_V = 7.5f;
    /** The stock from above to open as soon as the dispatcher is done; left, how far in she must walk to open it again. */
    private boolean cratesNext;
    private float cratesNextAt = 1e9f;

    /** Her in the stock's console room, before the console, facing it; the way to it cleared. */
    private void toConsole() {
        Indoors in = indoors;
        if (in == null || !in.stock) return;
        in.stockCleared = true;
        float v = Rooms.ST_CONSOLE_V - 2.2f;
        runner.put(in.wx(0f, v), Indoors.FLOOR, in.wz(0f, v), in.heading(0f, 1f));
        runner.recenter();
        host.sound(Synth.DOOR, 0.35f, 1.1f);
    }

    /** The stock behind the factory's gate seen from above, while she is in it (see Crates); null, not. */
    Crates crates;
    /** Which of the stock's floors comes next (see Crates): each won, the next. */
    static final String SAVE_CRATES = "crates.floor";
    /** How many of the stock's floors have been done, cleared or passed by: each next one is new. */
    static final String SAVE_CRATES_MADE = "crates.made";

    // the next floor, grown aside while she plays (a hard one can take seconds): which it is, the
    // thread at it, and where it leaves the floor
    private long floorFor = -1L;
    private Thread floorGrowing;
    private String[] floorBox;

    /** Starts growing the floor that comes next, unless it is already grown or growing. */
    private void growFloor() {
        final int k = Math.max(0, host.loadInt(SAVE_CRATES));
        int made = Math.max(0, host.loadInt(SAVE_CRATES_MADE));
        long key = (long) k << 32 | made;
        if (key == floorFor && floorGrowing != null) return;
        floorFor = key;
        final long seed = (made + 1L) * 0x9E3779B97F4A7C15L ^ 0x5707C0DEL;
        final String[] box = new String[1];
        Thread t = new Thread(new Runnable() {
            public void run() {
                box[0] = CrateFloors.grow(seed, CrateFloors.wanted(k, seed));
            }
        });
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        floorBox = box;
        floorGrowing = t;
        t.start();
    }

    /** The floor that comes next, waited for if it is still growing. */
    private String grownFloor() {
        growFloor();
        try {
            floorGrowing.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return floorBox[0] != null ? floorBox[0] : "1 h201";
    }

    /** A floor done: cleared, the next is harder; cleared or passed by, the next is new, and starts growing. */
    private void floorDone(boolean cleared) {
        if (cleared) host.saveInt(SAVE_CRATES, host.loadInt(SAVE_CRATES) + 1);
        host.saveInt(SAVE_CRATES_MADE, host.loadInt(SAVE_CRATES_MADE) + 1);
        growFloor();
    }

    /** The next box on its own, being made apart from the frames while the walls draw back; what it made. */
    private Thread boxMaker;
    private volatile Bolts boxMade;

    /** A box on its own picked: its making begun apart, so that the frames do not wait for it. */
    private void makeBox() {
        int done = host.loadInt(SAVE_BOXES);
        final long seed = 0xB017L + done * 0x9E3779B97F4A7C15L;
        final int step = done / BOXES_A_STEP;
        boxMade = null;
        boxMaker = new Thread(new Runnable() {
            @Override
            public void run() {
                boxMade = new Bolts(seed, step);
                boxMade.skippable = false;
            }
        }, "box");
        boxMaker.start();
    }

    /** A box on its own from home's screen: a new one each time, harder every few opened. */
    private void openBox() {
        if (boxMaker == null) makeBox();
        try {
            boxMaker.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        boxMaker = null;
        bolts = boxMade;
        if (bolts == null) return;
        boltsSolo = true;
        boltsClock = 0f;
        letGo();
        host.sound(Synth.LATCH, 0.5f, 1.1f);
        host.buzz(20);
    }

    // ---- the coin chute on its own, from home's screen: a new one each time, made apart from the
    // frames while the walls draw back; harder every few cleared ----
    private Chute chuteSolo;
    /** A puzzle from home's list won: its report over its board, one more or out (see Encore). */
    private Encore encore;
    private Thread chuteMaker;
    private volatile Chute chuteMade;
    private boolean chuteNext;
    private float chuteClock;
    static final String SAVE_CHUTES = "chutes";
    static final int CHUTES_A_STEP = 3;

    private void makeChute() {
        int done = host.loadInt(SAVE_CHUTES);
        final long seed = 0xC0175L + done * 0x9E3779B97F4A7C15L;
        final int step = done / CHUTES_A_STEP;
        chuteMade = null;
        chuteMaker = new Thread(new Runnable() {
            @Override
            public void run() {
                chuteMade = Chute.step(seed, step);
            }
        }, "chute");
        chuteMaker.start();
    }

    private void openChute() {
        if (chuteMaker == null && chuteMade == null) makeChute();
        if (chuteMaker != null) {
            try {
                chuteMaker.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            chuteMaker = null;
        }
        chuteSolo = chuteMade;
        chuteMade = null;
        if (chuteSolo == null) return;
        chuteClock = 0f;
        letGo();
        host.sound(Synth.LATCH, 0.5f, 1.2f);
        host.buzz(20);
    }

    /** The chute on its own a step on: the token dropped, the report; gone back from, the list again. */
    private void chuteStep(float dt) {
        Chute c = chuteSolo;
        c.update(dt);
        chuteClock += dt;
        if (c.dropsNow(dt)) {
            host.sound(Synth.CLANG, 0.35f, 2.1f);
            host.sound(Synth.CHIME, 0.35f, 1.6f);
            host.buzz(40);
        }
        if (c.done()) {
            host.saveInt(SAVE_CHUTES, host.loadInt(SAVE_CHUTES) + 1);
            // the next one made meanwhile, while the report is read
            makeChute();
            letGo();
            like(Dispatch.CRATES_LIKES, WIN_HEARTS / 2);
            saveLikes();
            encore = new Encore(Encore.CHUTE, Dispatch.chuted(c.moves, c.fewest, clockOf(chuteClock)));
        } else if (c.left) {
            chuteSolo = null;
            letGo();
            sofaChoice(null);
        }
    }

    /** The won puzzle put away. */
    private void encoreClear() {
        encore = null;
        chuteSolo = null;
        if (boltsSolo) {
            bolts = null;
            boltsSolo = false;
        }
        if (crates != null && crates.solo) crates = null;
        solo = null;
        if (tableOn) closeTable();
        letGo();
    }

    /** One more of the same, at once: made meanwhile, while the report was read. */
    private void encoreAgain() {
        int k = encore.kind;
        boolean away = tableSolo;
        encoreClear();
        host.sound(Synth.TOCK, 0.3f, 1.2f);
        if (k == Encore.CHUTE) openChute();
        else if (k == Encore.BOX) openBox();
        else if (k == Encore.STOCK) openStock();
        else if (k == Encore.PANEL) openSolo();
        else if (k == Encore.DRAUGHTS) openTable(DRAUGHTS, away);
        else if (k == Encore.DOMINOES) openTable(DOMINOES, away);
        else if (k == Encore.MATES) openTable(MATES, away);
        else if (k == Encore.CHESS) openTable(CHESS, away);
    }

    /** Enough: the screen in her head, the list on it. */
    private void encoreHome() {
        // (at the counter in the archive, only up from the board)
        boolean there = tableOn && !tableSolo;
        encoreClear();
        if (!there) sofaChoice(null);
    }

    /** For the desktop stand: the won puzzle's buttons, one more (true) or out; what stands so now. */
    String standEncore(boolean again) {
        if (encore == null) return "no report up";
        encore.update(Encore.WAIT);
        float[] xy = new float[2];
        if (again) encore.againAt(xy);
        else encore.homeAt(xy);
        touch(DOWN, 0, xy[0], xy[1]);
        touch(UP, 0, xy[0], xy[1]);
        return encore != null ? "report still up" : chuteSolo != null ? "next chute, fewest " + chuteSolo.fewest
                : bolts != null ? "next box, fewest " + bolts.fewest : crates != null ? "next stock" : solo != null ? "next panel" : dispatch != null ? "the list" : "none";
    }

    /** For the desktop stand: a chute on its own opened at once, as if picked on home's list; how it stands. */
    String standChuteSolo() {
        if (encore != null) encoreClear();
        chuteMade = null;
        chuteMaker = null;
        openChute();
        return chuteSolo == null ? "no chute" : "chute on its own: fewest " + chuteSolo.fewest + ", way " + java.util.Arrays.toString(chuteSolo.way);
    }

    /** For the desktop stand: the chute on its own played along its way, a touch a step (k), or all of it (-1). */
    String standChuteSoloTouch(int k) {
        Chute c = chuteSolo;
        if (c == null) return "no chute";
        float[] xy = new float[2];
        if (k >= 0 && k < c.way.length) {
            c.at(c.way[k], xy);
            touch(DOWN, 0, xy[0], xy[1]);
            touch(UP, 0, xy[0], xy[1]);
        }
        return "chute on its own: " + c.moves + " touches, " + (c.open() ? "open" : "shut");
    }

    /** The stock from home's screen, no way to go: the next floor over the room. */
    private void openStock() {
        crates = new Crates(grownFloor(), true);
        letGo();
        host.sound(Synth.LATCH, 0.5f, 1.3f);
        host.buzz(20);
    }

    /** A step of the stock from home's screen: left, back to the screen; cleared, the report. */
    private void stockStep(float dt) {
        crates.update(dt);
        if (crates.left) {
            crates = null;
            letGo();
            sofaChoice(null);
        } else if (crates.done) {
            int moves = crates.moves, fewest = crates.fewest;
            floorDone(true);
            letGo();
            like(Dispatch.CRATES_LIKES, WIN_HEARTS / 2);
            saveLikes();
            encore = new Encore(Encore.STOCK, Dispatch.stocked(moves, fewest));
        }
    }

    /** A step of the stock: done, out to the street and the loading; left, back at the gate as she was. */
    private void cratesStep(float dt) {
        crates.update(dt);
        if (crates.left) {
            // back in the stock where she stood; a touch on the way shut, or a few steps more, opens it again
            crates = null;
            letGo();
            if (indoors != null && indoors.stock) cratesNextAt = indoors.v(runner.x, runner.z) + 1.5f;
        } else if (crates.done) {
            // the way cleared (or given): her in the console's room, before it
            floorDone(!crates.skipped);
            crates = null;
            letGo();
            delivery.cleared = true;
            toConsole();
        }
    }

    /** The pickup the crates come down onto, or go up off; null when no such show is on. */
    private Pickup show;
    private boolean showLoads;
    private float showT;
    private int showNext;
    private boolean showLanded;
    private final float[] showEye = new float[5];
    /** How high the crates fall from over the bed; gravity; how long between one and the next. */
    static final float SHOW_HIGH = 10f, SHOW_G = 22f, SHOW_EVERY = 1.25f, SHOW_FIRST = 0.8f;
    /** A crate lifted off: how fast the hook's cable takes it up, how long it holds first, how high it goes before it is gone. */
    static final float SHOW_PULL = 12f, SHOW_HOLD = 0.35f, SHOW_GONE = 13f, SHOW_AFTER = 1.1f;
    /** How far from the pickup's middle she stands while the crates come: out of reach of its door, so she does not get in by herself. */
    static final float SHOW_ASIDE = 3.6f;
    /** How near the gate's middle she must be to go in, across it and before it. */
    static final float GATE_HALF = 2.6f, GATE_BEFORE = 1.8f;
    private float gateWait;

    /** Whether she, on foot, goes in at the gate now: before it and walking into it, or stood there a moment. */
    private boolean atGate(float dt, boolean factory) {
        Runner r = runner;
        float fz = City.SHORE * City.CELL + City.FRONT;
        if (driving != null || r.inAir() || Math.abs(r.x - City.gateX(factory)) > GATE_HALF || r.z < fz - GATE_BEFORE || r.z > fz + 0.3f) {
            gateWait = 0f;
            return false;
        }
        boolean toward = r.speed > 0.3f && (float) Math.cos(r.heading) > 0.3f;
        gateWait = r.speed < 1f ? gateWait + dt : 0f;
        if (!toward && gateWait < LIFT_STAND) return false;
        gateWait = 0f;
        return true;
    }

    /** Out on the street by the pickup in the bay, the eye on high: the crates begin. */
    private void beginShow() {
        Pickup p = delivery.docked;
        if (driving != null) getOut();
        show = p;
        showLoads = delivery.atFactory();
        showT = 0f;
        showNext = 0;
        showLanded = false;
        p.lift = 0f;
        p.hooked = false;
        if (showLoads) p.load = 0;
        // her on the road beside it, on the side to the sea, facing it
        float sx = (float) Math.cos(p.heading), sz = -(float) Math.sin(p.heading);
        if (sz > 0f) {
            sx = -sx;
            sz = -sz;
        }
        float hx = p.x + sx * SHOW_ASIDE, hz = p.z + sz * SHOW_ASIDE;
        runner.put(hx, city.ground(hx, hz), hz, (float) Math.atan2(-sx, -sz));
        runner.recenter();
        runner.held = true;
    }

    /** A step of the show: the next crate falling and landing, or hooked and going up; done, the dispatcher. */
    private void showStep(float dt) {
        Pickup p = show;
        showT += dt;
        runner.held = true;
        if (showLoads) {
            if (showNext < Pickup.CRATES) {
                float t = showT - SHOW_FIRST - showNext * SHOW_EVERY;
                if (t >= 0f) {
                    p.load = showNext + 1;
                    float land = (float) Math.sqrt(2f * SHOW_HIGH / SHOW_G);
                    if (t < land) p.lift = SHOW_HIGH - 0.5f * SHOW_G * t * t;
                    else {
                        if (!showLanded) {
                            showLanded = true;
                            host.sound(Synth.WOOD, 0.8f, 0.85f + 0.08f * showNext);
                            host.buzz(30);
                        }
                        // a little bounce, then still
                        float u = t - land, up = SHOW_G * land * 0.16f;
                        p.lift = Math.max(0f, up * u - 0.5f * SHOW_G * u * u);
                        if (u > 2f * up / SHOW_G) {
                            p.lift = 0f;
                            showNext++;
                            showLanded = false;
                        }
                    }
                }
                return;
            }
        } else {
            if (p.load > 0) {
                float t = showT - SHOW_FIRST - showNext * (SHOW_HOLD + (float) Math.sqrt(2f * SHOW_GONE / SHOW_PULL));
                if (t >= 0f) {
                    if (!p.hooked) {
                        p.hooked = true;
                        host.sound(Synth.CLANG, 0.35f, 1.4f);
                    }
                    float u = Math.max(0f, t - SHOW_HOLD);
                    p.lift = 0.5f * SHOW_PULL * u * u;
                    if (p.lift > SHOW_GONE) {
                        p.load--;
                        p.lift = 0f;
                        p.hooked = false;
                        showNext++;
                        host.sound(Synth.WHOOSH, 0.25f, 1.3f);
                    }
                }
                return;
            }
        }
        // all on (or off): a moment to see it, then her again, and the dispatcher
        if (showT < SHOW_FIRST + Pickup.CRATES * (showLoads ? SHOW_EVERY : SHOW_HOLD + (float) Math.sqrt(2f * SHOW_GONE / SHOW_PULL)) + SHOW_AFTER) return;
        show = null;
        p.lift = 0f;
        p.hooked = false;
        runner.held = false;
        host.sound(Synth.CHIME, 0.5f, 1.3f);
        letGo();
        if (showLoads) {
            delivery.loaded();
            dispatch = new Dispatch(host, Lang.lines("delivery.loaded", mission.round, null));
        } else {
            delivery.unloaded();
            // her turned toward the port next door: the crane's tower is where the way goes next
            runner.put(runner.x, runner.y, runner.z, (float) Math.atan2(Quay.TOWER_X - runner.x, Quay.TOWER_Z - 2.2f - runner.z));
            runner.recenter();
            if (chainedAfter() == 0) dispatch = new Dispatch(host, Lang.lines("delivery.done", mission.round, null));
        }
    }

    /** The eye on high over the pickup in the bay, on the sea's side, sliding slowly along it. */
    private void showEye() {
        Pickup p = show;
        float fx = (float) Math.sin(p.heading), fz = (float) Math.cos(p.heading);
        float sx = fz, sz = -fx;
        if (sz > 0f) {
            sx = -sx;
            sz = -sz;
        }
        // the bed's middle, a little over it
        float bx = p.x - fx * 1.4f, bz = p.z - fz * 1.4f, by = p.y + 1.6f;
        float slide = -3f + 6f * Math.min(1f, showT / 8f);
        float ex = bx + sx * 8.5f + fx * slide, ez = bz + sz * 8.5f + fz * slide, ey = by + 8.5f;
        float dx = bx - ex, dz = bz - ez, dy = by - ey;
        showEye[0] = ex;
        showEye[1] = ey;
        showEye[2] = ez;
        showEye[3] = (float) Math.atan2(dx, dz);
        showEye[4] = (float) Math.atan2(dy, (float) Math.sqrt(dx * dx + dz * dz));
    }

    /** The crates lit as stars so far, and when each was lit (by the wall clock). */
    private int crateWas;
    private final float[] crateLit = new float[Pickup.CRATES];

    private void deliveryFlat(DrawList d, Px f) {
        int ink = 0xFF232A4A, cream = 0xFFF4E8D2, gold = 0xFFFFD45A, green = 0xFF46D27E;
        Delivery dv = delivery;
        String clock = clock(dv.over() ? dv.doneAt : dv.clock);
        shadowed(f, clock, W - PixelFont.width(clock, 2) - 8, 14, 2, cream, ink);
        // the crates on the pickup she drives, as stars like the hunt's: each lit as it goes on,
        // swelling a moment
        Pickup p = show != null ? show : driving != null ? driving : dv.carrying;
        int load = p != null ? Math.min(p.load, Pickup.CRATES) : 0;
        // a crate still falling is not on yet
        if (show != null && showLoads && p.lift > 0.05f && !showLanded) load = Math.max(0, load - 1);
        for (int k = crateWas; k < load; k++) crateLit[k] = wall;
        crateWas = load;
        for (int k = 0; k < Pickup.CRATES; k++) {
            float since = wall - crateLit[k], pop = 1f;
            if (k < load && since >= 0f && since < STAR_POP) pop = 1f + 0.35f * (float) Math.sin(Math.PI * since / STAR_POP);
            star(f, STAR_X + k * STAR_STEP, 18, STAR_R * pop, STAR_TILT[k % STAR_TILT.length], k < load, ink);
        }
        if (dv.over() || show != null || crates != null) {
            return;
        }
        if (indoors != null && indoors.stock) {
            // in the stock: the loading's word, the green mark over the console
            Indoors in = indoors;
            wordAtTop(f, "goal.console", mission.round, green, ink);
            if (!in.stockCleared || in.v(runner.x, runner.z) < Rooms.ST_ROOM)
                placeMark(d, f, in.wx(in.consoleU, in.consoleV), Indoors.FLOOR + 2.6f, in.wz(in.consoleU, in.consoleV), Marks.PANEL, Marks.OPEN);
            return;
        }
        if (!dv.goal(duty, truck(), runner, goal)) return;
        float gx = goal[0] - runner.x, gz = goal[2] - runner.z;
        // where the way goes, in a word: no meters, the mark shows the way
        wordAtTop(f, dv.goalWord(truck()), mission.round, green, ink);
        boolean bay = dv.docked == null && (dv.step == Delivery.FACTORY || dv.step == Delivery.STORE && (dv.carrying == null || dv.carrying == driving));
        if (bay && d.project(goal[0], City.WALK_TOP + 2.6f, goal[2], at) && at[0] > 0 && at[0] < W && at[1] > 30 && at[1] < h) {
            // the bay's sign: what is done there
            float near = (float) Math.sqrt(gx * gx + gz * gz);
            float shown = Math.min(1f, Math.max(0f, (60f - near) / 15f));
            d.badge(at[0], at[1], Math.max(8f, Math.min(16f, 300f / Math.max(1f, near))),
                    dv.step == Delivery.FACTORY ? Badges.LOAD : Badges.UNLOAD, shown, 0.5f + 0.5f * (float) Math.sin(time * 4f));
        }
        int pic = dv.step == Delivery.PICKUP ? Marks.TRUCK : dv.docked != null ? (dv.step == Delivery.FACTORY ? Marks.FACTORY : Marks.WAREHOUSE)
                : dv.step == Delivery.FACTORY ? Marks.FACTORY
                : dv.step == Delivery.STORE ? (dv.carrying != null && dv.carrying != driving ? Marks.TRUCK : Marks.WAREHOUSE) : Marks.HOUSE;
        placeMark(d, f, goal[0], goal[1], goal[2], pic, Marks.OPEN);
    }

    /** Free: where home is (the next mission is taken there), quietly; the likes are at the hearts' foot. */
    private void freeFlat(DrawList d, Px f) {
        int ink = 0xFF232A4A, cream = 0xFFF4E8D2;
        if (indoors != null) {
            if (indoors.rink || indoors.arcade || indoors.concert) hallWayHome(d, f);
            return;
        }
        if (testing) {
            testFlat(d, f);
            return;
        }
        strayMarks(d, f);
        float gx = City.HOME_DOOR_X - runner.x, gz = City.HOME_DOOR_Z - runner.z;
        float far = (float) Math.sqrt(gx * gx + gz * gz);
        if (far < 12f) return;
        // a job won, its report waiting at home: the way home is the goal now, said at the top like
        // any other (a touch on it says why), the job said done under it a few seconds first
        if (waiting != null) {
            wordAtTop(f, "goal.done", mission.round, 0xFF46D27E, ink);
            if (wall - wonAt < WON_SAID) {
                String w = Lang.lines("goal.won", mission.round, null)[0];
                shadowed(f, w, (W - PixelFont.width(w, 1)) / 2, 40, 1, cream, ink);
            }
        }
        // at the door its own sign is there to touch: no mark over it as well
        if (far > 30f) placeMark(d, f, City.HOME_DOOR_X, City.WALK_TOP + 3.5f, City.HOME_DOOR_Z, Marks.HOUSE, Marks.OPEN);
    }

    /**
     * Over the frame, the puppy: the clock in the corner; where the way goes now, in a word and a
     * mark (the puppy, the vets'); over the vets' bay, its sign.
     */
    private void puppyFlat(DrawList d, Px f) {
        int ink = 0xFF232A4A, cream = 0xFFF4E8D2, gold = 0xFFFFD45A, green = 0xFF46D27E, fire = 0xFFF0581C;
        Puppy pu = puppy;
        String clock = clock(pu.over() ? pu.doneAt : pu.clock);
        shadowed(f, clock, W - PixelFont.width(clock, 2) - 8, 14, 2, cream, ink);
        if (pu.over()) {
            return;
        }
        if (!pu.goal(goal)) return;
        float gx = goal[0] - runner.x, gz = goal[2] - runner.z;
        float near = (float) Math.sqrt(gx * gx + gz * gz);
        wordAtTop(f, pu.goalWord(), mission.round, green, ink);
        if (pu.held() && d.project(goal[0], City.WALK_TOP + 2.6f, goal[2], at) && at[0] > 0 && at[0] < W && at[1] > 30 && at[1] < h) {
            // the bay's sign: what is done there
            float shown = Math.min(1f, Math.max(0f, (60f - near) / 15f));
            d.badge(at[0], at[1], Math.max(8f, Math.min(16f, 300f / Math.max(1f, near))), Badges.DOWN, shown, 0.5f + 0.5f * (float) Math.sin(time * 4f));
        }
        placeMark(d, f, goal[0], goal[1], goal[2], pu.held() ? Marks.CLINIC : Marks.PAW, Marks.OPEN);
    }

    /**
     * Over the frame, the concert hall: the clock and the pay in the corner; out of the hall, its name
     * and its mark; in it, in the dark, the way to the door to the wings.
     */
    private void concertFlat(DrawList d, Px f) {
        int ink = 0xFF232A4A, cream = 0xFFF4E8D2, gold = 0xFFFFD45A, green = 0xFF46D27E;
        Concert co = concert;
        String clock = clock(co.doneAt >= 0f ? co.doneAt : co.clock);
        shadowed(f, clock, W - PixelFont.width(clock, 2) - 8, 14, 2, cream, ink);
        if (co.step >= Concert.SEATED) {
            // the pay, big, a moment after she sits; then only the music
            return;
        }
        boolean in = indoors != null && indoors.concert;
        if (!in) {
            wordAtTop(f, "goal.concert", mission.round, green, ink);
            placeMark(d, f, City.concertDoorX(), City.WALK_TOP + 3.5f, City.concertDoorZ(), Marks.CONCERT, Marks.OPEN);
            return;
        }
        if (co.step == Concert.LIT) {
            // the lights on: to her chair at the front
            wordAtTop(f, "goal.chair", mission.round, green, ink);
            co.chair(indoors, goal);
            goal[1] += 2.6f;
            placeMark(d, f, goal[0], goal[1], goal[2], Marks.CHAIR, Marks.OPEN);
            return;
        }
        if (co.step != Concert.INSIDE || co.panelOpen) return;
        // in the dark: to the door to the wings
        wordAtTop(f, "goal.wings", mission.round, green, ink);
        co.wings(indoors, goal);
        placeMark(d, f, goal[0], goal[1], goal[2], Marks.PANEL, Marks.OPEN);
    }

    /** The panel over the frame, while it is open: nothing of the frame's own buttons shows through it. */
    private void panelFlat(DrawList d, Px f) {
        panelUnder(d, f);
        if (encore != null) encore.draw(f, Lang.lines("encore.again", 0, null)[0], Lang.lines("encore.home", 0, null)[0]);
    }

    private void panelUnder(DrawList d, Px f) {
        if (chuteSolo != null) {
            chuteSolo.draw(f, Lang.lines("chute.plate", 0, null)[0] + " " + (host.loadInt(SAVE_CHUTES) + (encore != null ? 0 : 1)), Lang.lines("chute.how", 0, null)[0],
                    Lang.lines("chute.how", 0, null)[1]);
            d.badgeN = 0;
            d.tube[0] = d.tube[2] = 0f;
            return;
        }
        if (chuteOn()) {
            arcade.chute.draw(f, Lang.lines("chute.plate", 0, null)[0], Lang.lines("chute.how", 0, null)[0], Lang.lines("chute.how", 0, null)[1]);
            d.badgeN = 0;
            d.tube[0] = d.tube[2] = 0f;
            return;
        }
        if (bolts != null) {
            bolts.draw(f, Lang.lines("box.lid", 0, null)[0] + (boltsSolo ? " " + (host.loadInt(SAVE_BOXES) + (encore != null ? 0 : 1)) : ""), Lang.lines("box.open", 0, null)[0], Lang.lines("box.hint", 0, null)[0]);
            d.badgeN = 0;
            d.tube[0] = d.tube[2] = 0f;
            return;
        }
        Wires wires = faultWires();
        if (wires != null) {
            wires.draw(f, Lang.lines("fault.plate", 0, null)[0], Lang.lines("fault.works", 0, null)[0], Lang.lines("fault.fill", 0, null)[0]);
            d.badgeN = 0;
            d.tube[0] = d.tube[2] = 0f;
            return;
        }
        if (crates != null) {
            crates.draw(f, Lang.lines("crates.title", 0, null)[0], Lang.lines("crates.hint", 0, null)[0]);
            d.badgeN = 0;
            d.tube[0] = d.tube[2] = 0f;
            return;
        }
        Panel p = solo != null ? solo : concert != null && concert.panelOpen ? concert.panel : null;
        if (p == null) return;
        p.draw(f, Lang.lines("panel.plate", 0, null)[0]);
        d.badgeN = 0;
        d.tube[0] = d.tube[2] = 0f;
    }

    /** Over the frame, the archive: the clock in the corner; where the way goes now, in a word and a mark. */
    private void archiveFlat(DrawList d, Px f) {
        int ink = 0xFF232A4A, cream = 0xFFF4E8D2, green = 0xFF46D27E;
        Archive ar = archive;
        String clock = clock(ar.over() ? ar.doneAt : ar.clock);
        shadowed(f, clock, W - PixelFont.width(clock, 2) - 8, 14, 2, cream, ink);
        if (ar.handing()) {
            // what the clerk says, handing it over (over the archive's counter, nothing is said)
            if (ar.step == Archive.HAND) caption(f, "archive.hand");
            return;
        }
        String w = ar.goalWord(indoors, runner);
        if (w == null) return;
        boolean at = ar.goal(indoors, runner, goal);
        // up on the roof no mark: the seat's sign over the helicopter is it
        if (!at && ar.step != Archive.ROOF) return;
        wordAtTop(f, w, mission.round, green, ink);
        if (at) placeMark(d, f, goal[0], goal[1], goal[2], ar.mark(indoors, runner), Marks.OPEN);
    }

    /**
     * The folder handed over in the secretariat: she stands still, turned to the clerk, the
     * finger not heard; the eye off to the side, low, on the two of them, from toward the hall's back.
     * First, a stop to whatever led her.
     */
    private void handOver(boolean already) {
        Runner r = runner;
        Indoors in = indoors;
        if (in == null) return;
        if (!already) {
            errand = NO_ERRAND;
            r.stopLead();
            letGo();
        }
        r.held = true;
        r.speed = 0f;
        float gx = in.wx(in.deskU, in.deskV), gz = in.wz(in.deskU, in.deskV);
        r.heading = (float) Math.atan2(gx - r.x, gz - r.z);
        // between them, and off to the front of the hall and back toward its middle
        float mu = (in.u(r.x, r.z) + in.deskU) * 0.5f, mv = (in.v(r.x, r.z) + in.deskV) * 0.5f;
        float eu = mu - Math.signum(in.deskU) * HAND_EYE_IN, ev = mv - HAND_EYE_SIDE;
        // in the secretariat: from inside, off along the wall before the table, her coming through
        // the door on one hand, the clerk behind her table on the other
        if (in.townHall) {
            eu = Math.signum(in.deskU) * (Rooms.TABLE_U - 0.1f);
            ev = in.deskV - 2.9f;
        }
        // over the archive's counter: from the side, a little toward the corridor
        if (in.archive) {
            eu = mu + HAND_EYE_IN * 1.5f;
            ev = mv - 1f;
        }
        handEye[0] = in.wx(eu, ev);
        handEye[1] = Indoors.FLOOR + HAND_EYE_UP;
        handEye[2] = in.wz(eu, ev);
        float tx = in.wx(mu, mv) - handEye[0], tz = in.wz(mu, mv) - handEye[2];
        handEye[3] = (float) Math.atan2(tx, tz);
        handEye[4] = (float) Math.atan2(Indoors.FLOOR + 1.6f - handEye[1], Math.sqrt(tx * tx + tz * tz));
        // halfway through, a cut: the next angle in nearer on the hands that have it now
        int cut = handCut();
        if (cut != 0) {
            float hx, hy, hz;
            if (cut == CUT_TO_HER) {
                r.bone("hand_l", handTo);
                hx = handTo[0];
                hy = handTo[1];
                hz = handTo[2];
            } else {
                hx = handsAt[0];
                hy = handsAt[1];
                hz = handsAt[2];
            }
            // in on her less: she is big, and nearer the eye would be in her
            float gain = cut == CUT_TO_HER ? HAND_CUT_IN_HER : HAND_CUT_IN;
            handEye[0] += (hx - handEye[0]) * gain;
            handEye[2] += (hz - handEye[2]) * gain;
            handEye[1] = Math.max(hy + (cut == CUT_TO_HER ? 1.1f : 0.5f), Indoors.FLOOR + HAND_CUT_UP);
            float cx = hx - handEye[0], cz = hz - handEye[2];
            handEye[3] = (float) Math.atan2(cx, cz);
            handEye[4] = (float) Math.atan2(hy - 0.15f - handEye[1], Math.sqrt(cx * cx + cz * cz));
        }
        r.eyeAt(handEye);
    }

    /**
     * A hand-over is shown as two shots, not a flight across: up to so far through it (0 to 1)
     * the thing is in the giver's hands; from there, from the next angle, in the taker's.
     */
    static final float HAND_CUT = 0.5f;
    // the second shot: so much of the way in from the first toward the hands, at least so high
    static final float HAND_CUT_IN = 0.42f, HAND_CUT_IN_HER = 0.12f, HAND_CUT_UP = 1.9f;
    static final int CUT_TO_DESK = 1, CUT_TO_HER = 2;

    /** Whose hands the eye has cut to in the hand-over going on: none yet (0), the desk's, hers. */
    private int handCut() {
        if (folder != null && folder.handing()) return folder.passing() >= HAND_CUT ? CUT_TO_DESK : 0;
        if (archive != null && archive.handing()) return archive.cutTo();
        if (lab != null && lab.handing()) return lab.giving() >= HAND_CUT ? CUT_TO_HER : 0;
        return 0;
    }

    /** The red folder held out in her hand, to be given or just taken. */
    private void heldOut(DrawList d, Runner r) {
        r.bone("hand_l", handTo);
        Archive.folder(d, handTo[0], handTo[1] - 0.05f, handTo[2], r.heading + (float) Math.PI * 0.5f);
    }

    // the eye on the handing over: so far toward the hall's middle from the two, so far toward its front (less than none: its back, on the side of the hand she takes it in), so high
    static final float HAND_EYE_IN = 2.2f, HAND_EYE_SIDE = -2.2f, HAND_EYE_UP = 2.4f;
    private final float[] handEye = new float[5], handTo = new float[3];

    /** For the desktop stand: an eye of its own (x, y, z, yaw, pitch) for the street; null, hers. */
    float[] standEye;
    /** For the desktop stand: her alone for the icon, an eye (x, y, z, yaw, pitch, focal) and how far into her throw; or none. */
    float[] standPortrait;

    /** Words said, low on the frame, each line over a dark band. */
    private void caption(Px f, String key) {
        caption(f, key, 0.66f);
    }

    /** The same, so far down the frame. */
    private void caption(Px f, String key, float down) {
        caption(f, Lang.lines(key, mission.round, null), down);
    }

    /** Lines said over the frame, so far down it, each on a dark band. */
    private void caption(Px f, String[] say, float down) {
        int ink = 0xFF232A4A, cream = 0xFFF4E8D2;
        int y = (int) (h * down);
        for (int k = 0; k < say.length; k++) {
            int wd = PixelFont.width(say[k], 1);
            for (int py = y - 3; py < y + 10; py++)
                for (int px = (W - wd) / 2 - 5; px < (W + wd) / 2 + 5; px++) f.set(px, py, 0xB0141A24);
            shadowed(f, say[k], (W - wd) / 2, y, 1, cream, ink);
            y += 13;
        }
    }

    // ---- the hot brums led off (see Herd) ----
    private float herdTick, herdUntil;
    private String[] herdSay;
    private final float[] herdAgain = new float[4];

    /**
     * A step of it: the knots that see her come after her (the first and the last told on the
     * screen, the rest over the frame); one that comes up to her goes off, and it is tried again
     * from a little before the last knot came; near them, their ticking; the town runs from them.
     */
    private void herdStep(float dt) {
        Herd hd = herd;
        // up on the gallery, the swap over: the dispatcher says what now
        if (towerSay && swapT < 0f) {
            towerSay = false;
            host.sound(Synth.CHIME, 0.6f, 1f);
            dispatch = new Dispatch(host, Lang.lines("herd.tower", mission.round, null));
            return;
        }
        // in the secret hall, at the switch: thrown, the bridge goes up; done
        if (hd.step == Herd.LEVER && indoors != null && indoors.secret && leverAt < 0f && Rooms.atLever(indoors, runner.x, runner.z)) {
            leverAt = 0f;
            host.sound(Synth.CLANG, 0.6f, 0.7f);
            host.buzz(80);
        }
        if (leverAt >= 0f && hd.step == Herd.LEVER) {
            leverAt += dt;
            if (leverAt >= LEVER_S) {
                hd.thrown();
                shutIsland();
                host.sound(Synth.CHIME, 0.6f, 1f);
                host.buzz(60);
                return;
            }
        }
        float x = driving != null ? driving.x : runner.x, y = driving != null ? driving.y : runner.y, z = driving != null ? driving.z : runner.z;
        int got = hd.update(dt, x, y, z, indoors == null, city);
        wrecked(hd.wrecked() || Island.shut);
        if (got == Herd.PIER) {
            host.sound(Synth.CHIME, 0.6f, 1f);
            host.buzz(60);
            dispatch = new Dispatch(host, Lang.lines("herd.yacht", mission.round, null));
            return;
        } else if (got == Herd.BOOM) {
            host.sound(Synth.THUNDER, 1f, 0.9f);
            host.sound(Synth.CRASH, 0.9f, 0.6f);
            host.sound(Synth.SPLASH, 0.7f, 0.7f);
            host.buzz(320);
            whiteOut = WHITE_OUT;
            shake = 1f;
        } else if (got == Herd.WRECKED) {
            dispatch = new Dispatch(host, Lang.lines("herd.wreck", mission.round, null));
            return;
        }

        if (got == Herd.CAME) {
            host.sound(Synth.CHIME, 0.45f, 1.5f);
            host.buzz(30);
            if (hd.knots() == 1) dispatch = new Dispatch(host, Lang.lines("herd.first", mission.round, null));
            else herdSaid(Lang.lines("herd.came", mission.round, null), hd.knots());
        } else if (got == Herd.ALL_CAME) {
            host.sound(Synth.CHIME, 0.55f, 1.2f);
            host.buzz(40);
            dispatch = new Dispatch(host, Lang.lines("herd.all", mission.round, null));
        } else if (got == Herd.LOST) {
            host.sound(Synth.TOCK, 0.4f, 0.7f);
            herdSaid(Lang.lines("herd.lost", mission.round, null), hd.knots());
        } else if (got == Herd.BLAST) {
            if (hd.step < Herd.LIGHT) scars.add(host, x, z);
            herdBlast(hd.step >= Herd.LIGHT ? "herd.again" : "herd.blast");
            return;
        } else if (got == Herd.WON) {
            host.sound(Synth.CHIME, 0.6f, 1f);
            host.buzz(60);
        }
        // near them, their ticking: quicker the nearer
        float near = hd.nearest(x, z);
        herdTick -= dt;
        if (near < 25f && herdTick <= 0f) {
            herdTick = 0.25f + near * 0.03f;
            host.sound(Synth.TOCK, 0.1f + 0.25f * (1f - near / 25f), 1.7f);
        }
        // the town runs from them: one of those after her at a time
        int k = (int) (time * 4f) % Herd.ALL;
        if (hd.state[k] == Herd.COMES) {
            walkers.alarm(hd.x[k], hd.z[k], 7f);
            pets.alarm(hd.x[k], hd.z[k], 8f);
        }
    }

    /** Gone off: the flash, the bang; out of the car; she put back where it is tried again from, the dispatcher saying so. */
    private void herdBlast(String say) {
        Herd hd = herd;
        host.sound(Synth.THUNDER, 0.9f, 1.3f);
        host.sound(Synth.CRASH, 0.8f, 0.8f);
        host.buzz(240);
        whiteOut = WHITE_OUT;
        shake = 1f;
        if (driving != null) getOut();
        hd.again(city, herdAgain);
        runner.put(herdAgain[0], herdAgain[1], herdAgain[2], herdAgain[3]);
        runner.recenter();
        runner.update(0f, city, cars, walkers);
        herdUntil = 0f;
        dispatch = new Dispatch(host, Lang.lines(say, mission.round, null));
    }

    private final float[] herdSpots = new float[2 * Herd.KNOTS];
    private final Scars scars = new Scars();

    /** For the desktop stand: a blast's spot torn at (x, z). */
    void standScar(float x, float z) {
        scars.add(host, x, z);
    }

    private final float[] colliderView = new float[4], towerView = new float[4];
    /** Whether the set's scene is the collider hall (else the town, seen from a place of its own). */
    private boolean hallScene;

    /**
     * Where the room in her head is put to show its scene, if anywhere: in the collider hall, for
     * the hot heads' briefing and the black cherry's; up on the lighthouse's gallery, out in the air
     * off it, facing the town and the balcony (round her there the lantern would stand in the room).
     */
    private float[] sceneView() {
        hallScene = prologue();
        if (hallScene) return colliderView;
        Runner r = runner;
        float gx = r.x - Island.IX, gz = r.z - Island.IZ;
        if (herd != null && herd.step == Herd.LEAP && Math.abs(r.y - Island.GALLERY_Y) < 1.5f && gx * gx + gz * gz < 36f) {
            float bx = City.OLD_DOOR_X - Island.IX, bz = City.OLD_DOOR_Z - Island.IZ, bl = (float) Math.sqrt(bx * bx + bz * bz);
            float out = Island.GALLERY_R + 3.5f;
            towerView[0] = Island.IX + bx / bl * out;
            towerView[1] = Island.GALLERY_Y;
            towerView[2] = Island.IZ + bz / bl * out;
            towerView[3] = (float) Math.atan2(bx, bz);
            return towerView;
        }
        return null;
    }

    /** Whether the set shows the night at LAB: the hotheads' briefing, before it has begun. */
    private boolean prologue() {
        if (cherry != null && cherry.clock <= 0f) {
            // the black cherry's briefing: the hall as it is now
            cherry.idle(time);
            Collider.view(colliderView);
            return true;
        }
        if (herd == null || herd.clock > 0f || herd.over()) return false;
        Collider.view(colliderView);
        return true;
    }

    // the eye shaken by a blast: how far at most, how fast it dies away, how fast it shakes
    static final float SHAKE_FAR = 0.9f, SHAKE_DIES = 0.9f, SHAKE_FAST = 31f;
    /** How hard the eye shakes now, 1 at a blast, dying to nothing. */
    private float shake;
    private final float[] yachtAim = new float[3];

    // ---- from the tunnel to the lighthouse: on the way, and in at its door ----
    /** Which of the two ways up she keeps to (see Island.rail); -1 none. */
    private int railOn = -1;
    private boolean railBack;
    private final float[] railAt = new float[6], railOther = new float[6];
    // how near the way she is taken onto it; how fast she is drawn back onto it, turned along it
    static final float RAIL_CATCH = 3.5f, RAIL_PULL = 9f, RAIL_TURN = 7f;

    /**
     * Run from the tunnel to the lighthouse, while those after her are to be got away from: she
     * keeps to the way, up the stairs and across the top, forward or back along it and no other
     * way; turned past the side, she turns about. Eased onto it, so she runs smooth.
     */
    private void rail(float dt) {
        Runner r = runner;
        boolean on = herd != null && herd.step == Herd.LIGHT && indoors == null && driving == null && towerIn < 0f
                && !r.climbing() && !r.swimming() && r.room == null;
        if (!on) {
            railOn = -1;
            return;
        }
        Island.nearest(Island.rail(0), r.x, r.z, railAt);
        Island.nearest(Island.rail(1), r.x, r.z, railOther);
        float fx = (float) Math.sin(r.heading), fz = (float) Math.cos(r.heading);
        int f = railAt[5] <= railOther[5] ? 0 : 1;
        // at the foot, where the two ways part: the one she is facing up
        if (railAt[2] < 12f && railOther[2] < 12f) {
            float a = fx * railAt[3] + fz * railAt[4], b = fx * railOther[3] + fz * railOther[4];
            f = Math.abs(a - b) < 0.05f ? (railOn >= 0 ? railOn : 0) : a >= b ? 0 : 1;
        }
        float[] w = f == 0 ? railAt : railOther;
        if (railOn < 0 && w[5] > RAIL_CATCH) return;
        if (w[5] > RAIL_CATCH * 3f) {
            railOn = -1;
            return;
        }
        railOn = f;
        // drawn back onto it
        float k = Math.min(1f, dt * RAIL_PULL);
        r.x += (w[0] - r.x) * k;
        r.z += (w[1] - r.z) * k;
        // turned along it, up or back, whichever she faces more; past the side, about
        float dot = fx * w[3] + fz * w[4];
        if (railBack ? dot > 0.15f : dot < -0.15f) railBack = !railBack;
        float want = (float) Math.atan2(railBack ? -w[3] : w[3], railBack ? -w[4] : w[4]), turn = want - r.heading;
        while (turn > Math.PI) turn -= 2f * (float) Math.PI;
        while (turn < -Math.PI) turn += 2f * (float) Math.PI;
        r.heading += turn * Math.min(1f, dt * RAIL_TURN);
    }

    /** Whether she is up on the lighthouse's gallery, the balcony to be flown to from it. */
    private boolean onGallery() {
        Runner r = runner;
        if (herd == null || herd.step != Herd.LEAP || indoors != null || dispatch != null) return false;
        float dx = r.x - Island.IX, dz = r.z - Island.IZ;
        return Math.abs(r.y - Island.GALLERY_Y) < 1f && dx * dx + dz * dz < (Island.GALLERY_R + 0.6f) * (Island.GALLERY_R + 0.6f);
    }

    // the way to fly, shown off the gallery: so many marks, so far apart, the first so far out
    static final int GLIDE_MARKS = 14;
    static final float GLIDE_EVERY = 6f, GLIDE_FROM = 5f;

    /**
     * The way to fly from the gallery to the secret balcony: marks in the air, each an arrowhead
     * pointing on, going down the way a glide goes; a light running out along them.
     */
    private void glideWay(DrawList d) {
        float bx = City.OLD_DOOR_X, by = City.SECRET_Y + 1f, bz = City.OLD_DOOR_Z - 0.3f;
        float sx = Island.IX, sy = Island.GALLERY_Y + 1.2f, sz = Island.IZ;
        float dx = bx - sx, dz = bz - sz, l = (float) Math.sqrt(dx * dx + dz * dz);
        float ux = dx / l, uz = dz / l, drop = (sy - by) / l;
        for (int k = 0; k < GLIDE_MARKS; k++) {
            float f = GLIDE_FROM + Island.GALLERY_R + k * GLIDE_EVERY;
            float x = sx + ux * f, y = sy - drop * f, z = sz + uz * f;
            // the light running out: each lit in turn, the far ones fainter
            float wave = 0.5f + 0.5f * (float) Math.sin(time * 5f - k * 0.7f);
            float size = (0.55f + 0.25f * wave) * (1f - k * 0.03f);
            for (int e = -1; e <= 1; e += 2) {
                // an arm of the arrowhead, back from its point and out to the side
                float a = (float) Math.atan2(ux, uz) + e * 2.5f, ax = (float) Math.sin(a), az = (float) Math.cos(a);
                float cx = x + ax * size * 0.9f, cz = z + az * size * 0.9f;
                glideTurn(a);
                d.box(cx, y, cz, 0.09f, 0.09f, size, glideRot, wave > 0.6f ? 0xC8FFD8 : 0x46D27E, DrawList.GLOW);
            }
        }
    }

    private final float[] glideRot = new float[9];

    private void glideTurn(float a) {
        float c = (float) Math.cos(a), s = (float) Math.sin(a);
        glideRot[0] = c; glideRot[1] = 0f; glideRot[2] = s;
        glideRot[3] = 0f; glideRot[4] = 1f; glideRot[5] = 0f;
        glideRot[6] = -s; glideRot[7] = 0f; glideRot[8] = c;
    }

    /** Running in at the lighthouse's door: since when, seconds (less than nothing: not). */
    private float towerIn = -1f;
    private boolean towerTold;
    private final float[] towerEye = new float[5];
    // how far into the tower she runs before she is gone; how long at most it takes
    static final float TOWER_GONE = 1.2f, TOWER_RUN = 2.5f;

    /** At the lighthouse's door: she runs in by herself, the eye behind her; safe of them from now. */
    private void runInto() {
        Runner r = runner;
        host.sound(Synth.DOOR, 0.45f, 0.95f);
        letGo();
        r.stopLead();
        r.runIn(Island.IX, Island.IZ);
        towerIn = 0f;
        // the eye stays where it is, on the door: she runs in out of it
        towerEye[0] = r.eyeX;
        towerEye[1] = r.eyeY;
        towerEye[2] = r.eyeZ;
        towerEye[3] = r.eyeYaw;
        towerEye[4] = r.eyePitch;
        if (herd != null && herd.step == Herd.LIGHT) {
            herd.onTower();
            towerTold = false;
        }
    }

    /** On her way in at the lighthouse's door: through it, gone; then up, out on the gallery. */
    private void lighthouseIn(float dt) {
        if (towerIn < 0f || swapT >= 0f) return;
        towerIn += dt;
        Runner r = runner;
        float dx = r.x - Island.IX, dz = r.z - Island.IZ;
        if ((float) Math.sqrt(dx * dx + dz * dz) < Island.PLINTH - TOWER_GONE || towerIn > TOWER_RUN) {
            r.hidden = true;
            r.stopIn();
            go(TO_TOWER);
        }
    }

    // the switch in the secret hall: how long it takes to throw; since it was taken hold of (less than nothing: not yet)
    static final float LEVER_S = 0.7f;
    private float leverAt = -1f;
    private boolean towerSay, shutRead;
    /** The island shut: the bridge goes up, the yachts stay wrecked, the brums stay on it. */
    private void shutIsland() {
        Island.shut = true;
        wrecked(true);
    }

    /** Whether the jobs won leave the island shut: the hot heads done, the black cherry not yet. */
    private boolean shutByJobs() {
        return (kindsWon & (1 << 12)) != 0 && (kindsWon & (1 << 13)) == 0;
    }

    /** The yachts wrecked or whole, as the job says; the pier's cells built again when that changes. */
    private void wrecked(boolean now) {
        if (now == Island.wrecked) return;
        Island.wrecked = now;
        Herd.target(yachtAim);
        city.forget(yachtAim[0] - 40f, yachtAim[2] - 40f, yachtAim[0] + 40f, yachtAim[2] + 40f);
    }

    /** Lines over the frame for a while: how many knots are after her put in. */
    private void herdSaid(String[] lines, int knots) {
        for (int k = 0; k < lines.length; k++) lines[k] = lines[k].replace("{knots}", String.valueOf(knots));
        herdSay = lines;
        herdUntil = time + 3.5f;
    }

    /**
     * Over the frame: the clock in the corner, under it how many are after her; what was said
     * a moment ago; where the way goes now, in a word and a mark.
     */
    private void herdFlat(DrawList d, Px f) {
        int ink = 0xFF232A4A, cream = 0xFFF4E8D2, green = 0xFF46D27E, orange = 0xFFFF8A3A;
        Herd hd = herd;
        String c = clock(hd.over() ? hd.doneAt : hd.clock);
        shadowed(f, c, W - PixelFont.width(c, 2) - 8, 14, 2, cream, ink);
        // how many after her: on the left, under the pause, clear of the navigator
        String n = hd.coming() + "/" + Herd.ALL;
        shadowed(f, n, 8, (int) (pauseY() + 22f), 2, orange, ink);
        if (herdSay != null && time < herdUntil) caption(f, herdSay, 0.66f);
        // up on the gallery: what now, over the frame
        else if (onGallery()) caption(f, Lang.lines("herd.jump", mission.round, null), 0.66f);
        // the knots not yet after her: orange balls, over each where it stands, or at the frame's
        // edge toward it (as the runaways of the first story)
        if (hd.step == Herd.GATHER) knotBalls(d, f, hd);
        boolean aimed = hd.goal(goal);
        // in the secret hall, to the switch: its place on the wall
        if (hd.step == Herd.LEVER && indoors != null && indoors.secret) {
            float v = indoors.deep - Indoors.WALL - 0.8f;
            goal[0] = indoors.wx(Rooms.LEVER_U, v);
            goal[1] = Indoors.FLOOR + Rooms.LEVER_Y + 0.8f;
            goal[2] = indoors.wz(Rooms.LEVER_U, v);
            aimed = true;
        }
        if (!aimed) return;
        wordAtTop(f, hd.goalWord(), mission.round, green, ink);
        // the knots are shown by their balls; the places after them by their marks; the navigator's
        // line leads to the next either way (a help, not a rule: any knot may be taken first)
        if (hd.step != Herd.GATHER) placeMark(d, f, goal[0], goal[1], goal[2], hd.mark(), Marks.OPEN);
        else nav.aim(goal[0], goal[2]);
    }

    // a knot's ball: so high over its heads, how big near and far
    static final float BALL_UP = 3.4f, BALL_NEAR = 9f, BALL_FAR = 4f;

    /**
     * An orange ball for each knot not yet after her: over its three where it stands, if that is
     * in the frame; else at the frame's edge toward it. Nearer, bigger; a glint of gold in each.
     */
    private void knotBalls(DrawList d, Px f, Herd hd) {
        int fire = 0xFFF0581C, gold = 0xFFFFD45A, ink = 0xFF232A4A;
        Runner r = runner;
        for (int g = 0; g < Herd.KNOTS; g++) {
            if ((hd.after & (1 << g)) != 0) continue;
            float cx = 0f, cy = 0f, cz = 0f;
            int m = 0;
            for (int e = 0; e < Herd.EACH; e++) {
                int k = g * Herd.EACH + e;
                if (hd.state[k] != Herd.WAITS) continue;
                cx += hd.x[k];
                cy += hd.y[k];
                cz += hd.z[k];
                m++;
            }
            if (m == 0) continue;
            cx /= m;
            cy /= m;
            cz /= m;
            float vx = cx - r.x, vz = cz - r.z, far = (float) Math.sqrt(vx * vx + vz * vz);
            float near = Math.max(0f, Math.min(1f, 1f - (far - 30f) / 400f));
            float bob = 2f * (float) Math.sin(time * 2.4f + g);
            boolean seen = d.project(cx, cy + BALL_UP, cz, at) && at[0] > 8 && at[0] < W - 8 && at[1] > 30 && at[1] < h - 8;
            float px, py, rr = BALL_FAR + (BALL_NEAR - BALL_FAR) * near, ex = 0f, ey = -1f;
            if (seen) {
                px = at[0];
                py = at[1] + bob;
            } else {
                // the way to it, from the middle of the frame, cut at its edge
                float ax = (float) Math.sin(r.eyeYaw), az = (float) Math.cos(r.eyeYaw);
                float across = vx * az - vz * ax, along = vx * ax + vz * az;
                float ang = (float) Math.atan2(across, along);
                ex = (float) Math.sin(ang);
                ey = -(float) Math.cos(ang);
                float mx = W * 0.5f, my = h * 0.5f, k = Math.min((W * 0.5f - 12f) / Math.max(1e-3f, Math.abs(ex)),
                        (h * 0.5f - 34f) / Math.max(1e-3f, Math.abs(ey)));
                px = mx + ex * k;
                py = my + ey * k;
                rr *= 0.75f;
            }
            f.disc(px, py, rr + 1.5f, ink);
            f.disc(px, py, rr, fire);
            f.disc(px + ex * rr * 0.33f, py + ey * rr * 0.33f - (seen ? rr * 0.3f : 0f), rr * 0.42f, gold);
        }
    }

    // ---- the black cherry: the hole in the collider hall (see Cherry) ----
    /**
     * Home's rooms, built once: they are the house itself, standing in the town (their walls its
     * walls, its windows open on the street), drawn with the town while she is near, and the room
     * she is in when she is inside.
     */
    private Indoors homeRoom;

    Indoors homeRoom() {
        if (homeRoom == null) homeRoom = Rooms.home(City.HOME_DOOR_X, City.HOME_DOOR_Z);
        return homeRoom;
    }

    /** Whether home stands near enough (x, z) to be drawn with the town. */
    private static boolean nearHome(float x, float z) {
        float dx = x - City.HOME_DOOR_X, dz = z - City.HOME_DOOR_Z - City.HOME_HZ;
        return dx * dx + dz * dz < HOME_SEEN * HOME_SEEN;
    }

    static final float HOME_SEEN = 260f;

    /** Where every game begins: so far before home's door, in its forecourt. */
    static final float START_BACK = 4.5f;

    /** Where the old flat's sofa seats its brum (x, y, z). */
    private final float[] lodger = new float[3], bookAt = new float[3];
    static final float LODGER_LATE = 3.7f;   // his breath out of step with hers

    /** The magnet a blow is on its way to (of Cherry.KNOCKED), or -1. */
    private int cherryAim = -1;
    private final float[] volleyAt = new float[2];
    private float cherryUntil;
    private String[] cherrySay;
    private final float[] cherryEye = new float[5];

    /** Whether the lobby's lift goes down to the collider hall: on the job, and once it is done. */
    private boolean colliderOpen() {
        return cherry != null || (kindsWon & (1 << 13)) != 0;
    }

    /** The set's picture of the hall: the black cherry's briefing, the hall as it is; else the night it went wrong. */
    private void setDrawn(DrawList d) {
        if (cherry != null) Collider.live(d, Collider.FLOOR, time, cherry, true, false);
        else Collider.draw(d, time, dispatch.sceneTime());
    }

    /**
     * A step of it: in the hall, the dispatcher's word the first time; the jet's touch and the heat
     * (too hot: the flash, back at the lift's doors); a blow at a knocked magnet sets it; the ring
     * taking the hole, the eye held on the trap; done, the island opened.
     */
    private void cherryStep(float dt) {
        Cherry ch = cherry;
        Runner r = runner;
        Indoors in = indoors;
        boolean inHall = in != null && in.collider && swapT < 0f && in.holds(r.x, r.z);
        int was = ch.step;
        int got = ch.update(dt, inHall, r.x, r.y - Indoors.FLOOR, r.z);
        // a tap, a blow of the mallet: at the knocked magnet in reach, she turning to it (the mallet
        // swung here, not thrown); it lands at the height of the swing
        // at the plate: a tap swings the mallet as a racket at the nearest particle coming at her
        if (inHall && ch.step == Cherry.MEND && driving == null && !r.held && !r.inAir() && r.tapped()) {
            float tx = r.x + (float) Math.sin(r.heading) * 2f, tz = r.z + (float) Math.cos(r.heading) * 2f;
            if (ch.volley.nearest(r.x, r.z, volleyAt)) {
                tx = volleyAt[0];
                tz = volleyAt[1];
            }
            int hit = ch.volley.swing(r.x, r.z);
            r.lock(Toss.STRIKE_LOCK * 0.6f, tx, tz);
            if (hit >= 0) {
                host.sound(Synth.CLANG, 0.7f, 1.4f);
                host.buzz(40);
            } else host.sound(Synth.WHOOSH, 0.3f, 1.3f);
        }
        if (cherryAim >= 0 && r.throwing() >= Toss.RELEASE) {
            ch.setOne(cherryAim);
            cherryAim = -1;
            host.sound(Synth.CLANG, 0.8f, 0.9f);
            host.sound(Synth.STONE, 0.5f, 0.6f);
            host.buzz(70);
            if (ch.step == Cherry.MEND) {
                String[] w = Lang.lines("cherry.set", mission.round, null);
                for (int q = 0; q < w.length; q++) w[q] = w[q].replace("{left}", String.valueOf(Cherry.KNOCKED.length - ch.setCount()));
                cherrySay = w;
                cherryUntil = time + 2.5f;
            }
        }
        if (r.throwing() < 0f) cherryAim = -1;
        if (got == Cherry.HALL) {
            host.sound(Synth.CHIME, 0.5f, 1f);
            dispatch = new Dispatch(host, Lang.lines("cherry.hall", mission.round, null));
            return;
        } else if (got == Cherry.COOLED) {
            host.sound(Synth.GLASS, 0.6f, 1.6f);
            host.sound(Synth.CHIME, 0.3f, 1.8f);
            host.buzz(30);
        } else if (got == Cherry.PASSED) {
            host.sound(Synth.HUM, 0.5f, 0.8f);
            host.buzz(90);
        } else if (got == Cherry.SWALLOWED) {
            host.sound(Synth.WHOOSH, 0.5f, 0.4f);
        } else if (got == Cherry.ROUND) {
            host.sound(Synth.CHIME, 0.7f, 1f);
            host.buzz(80);
            if (ch.step == Cherry.MEND) {
                cherrySay = Lang.lines("cherry.round." + ch.volley.round, mission.round, null);
                cherryUntil = time + 3.5f;
            }
        } else if (got == Cherry.OVERHEAT) {
            host.sound(Synth.THUNDER, 0.6f, 1.2f);
            host.buzz(200);
            cherrySay = Lang.lines("cherry.overheat", mission.round, null);
            cherryUntil = time + 3f;
        } else if (got == Cherry.TOUCH) {
            host.sound(Synth.HUM, 0.6f, 1.6f);
            host.buzz(140);
        } else if (got == Cherry.HOT) {
            // too hot: the flash, and she is at the lift's doors again, the magnets set as they were
            host.sound(Synth.THUNDER, 0.8f, 1.4f);
            host.buzz(260);
            whiteOut = WHITE_OUT;
            ch.again();
            float u = in.side * (in.half - 1.6f);
            r.put(in.wx(u, in.liftV), Indoors.FLOOR, in.wz(u, in.liftV), in.heading(-in.side, 0f));
            r.recenter();
            cherrySay = null;
            dispatch = new Dispatch(host, Lang.lines("cherry.hot", mission.round, null));
            return;
        } else if (got == Cherry.FLASH) {
            host.sound(Synth.thunder(2), 0.9f, 0.8f);
            host.sound(Synth.CHIME, 0.6f, 0.7f);
            host.buzz(220);
            whiteOut = WHITE_OUT;
        } else if (got == Cherry.WON) {
            openIsland();
            host.sound(Synth.CHIME, 0.6f, 1f);
            host.buzz(60);
            // the reactor cool: she goes home
            if (indoors != null) leave();
            r.held = false;
            r.put(City.HOME_DOOR_X, City.WALK_TOP, City.HOME_DOOR_Z - START_BACK, 0f);
            r.recenter();
        }
        if (ch.step == Cherry.SEAL && was == Cherry.MEND) {
            host.sound(Synth.WHOOSH, 0.6f, 0.5f);
            cherrySay = null;
        }
        // the ring taking the hole: she stands, the eye on the trap from before it and to one side
        if (ch.step == Cherry.SEAL && in != null && in.collider) {
            if (was != Cherry.SEAL) {
                errand = NO_ERRAND;
                r.stopLead();
                letGo();
            }
            r.held = true;
            r.speed = 0f;
            cherryEye[0] = Collider.HX - 7f;
            cherryEye[1] = Indoors.FLOOR + 3.2f;
            cherryEye[2] = Collider.DET_Z - 11f;
            float tx = Collider.HX - cherryEye[0], tz = Collider.DET_Z - cherryEye[2];
            cherryEye[3] = (float) Math.atan2(tx, tz);
            cherryEye[4] = (float) Math.atan2(Indoors.FLOOR + Collider.HOLE_Y - 1.2f - cherryEye[1], Math.sqrt(tx * tx + tz * tz));
            r.eyeAt(cherryEye);
        } else if (was == Cherry.SEAL) {
            r.held = false;
            r.recenter();
        }
    }

    /** The island opened: the bridge down, the yachts whole again, the brums on it taken off to be mended. */
    private void openIsland() {
        Island.shut = false;
        wrecked(false);
    }

    /**
     * Over the frame: the clock in the corner, under the pause how many magnets are set; what was
     * said a moment ago, or how hot she is; where the way goes now, in a word and a mark: up to the
     * laboratory, to the lift in its lobby, in the hall the nearest magnet still off.
     */
    private void cherryFlat(DrawList d, Px f) {
        int ink = 0xFF232A4A, cream = 0xFFF4E8D2, green = 0xFF46D27E, orange = 0xFFFF8A3A;
        Cherry ch = cherry;
        String c = clock(ch.over() ? ch.doneAt : ch.clock);
        shadowed(f, c, W - PixelFont.width(c, 2) - 8, 14, 2, cream, ink);
        Indoors in = indoors;
        boolean inHall = in != null && in.collider;
        if (inHall && ch.step == Cherry.MEND) {
            // the round, and the plate's heat under it
            String n = (ch.volley.round + 1) + "/" + Volley.ROUNDS;
            shadowed(f, n, 8, (int) (pauseY() + 22f), 2, orange, ink);
            String hot = Math.round(ch.volley.heat) + "%";
            int hc = ch.volley.heat > Volley.HEAT_FROM ? 0xFFFF5A3A : ch.volley.heat > 40f ? orange : 0xFF6AB8FF;
            shadowed(f, hot, 8, (int) (pauseY() + 46f), 2, hc, ink);
        }
        if (ch.step != Cherry.MEND && ch.step != Cherry.UP) return;
        if (inHall && ch.heat > 0f) {
            String[] w = Lang.lines("cherry.burn", mission.round, null);
            String p = String.valueOf(Math.round(ch.heat * 100f));
            for (int k = 0; k < w.length; k++) w[k] = w[k].replace("{p}", p);
            caption(f, w, 0.66f);
        } else if (cherrySay != null && time < cherryUntil) caption(f, cherrySay, 0.66f);
        else if (in == null && driving != null && Mountain.deck(driving.x, driving.z)) caption(f, "lab.leave");
        String word;
        int pic;
        if (inHall) {
            // the plate's word: the round's; no mark (the particles are the marks)
            wordAtTop(f, "cherry.word." + ch.volley.round, mission.round, green, ink);
            return;
        } else if (in != null && in.lobby) {
            float u = in.side * (in.half - 0.4f);
            goal[0] = in.wx(u, in.liftV);
            goal[1] = Indoors.FLOOR + 2.4f;
            goal[2] = in.wz(u, in.liftV);
            word = "cherry.lift";
            pic = Marks.LIFT;
        } else if (in == null) {
            boolean wheel = driving != null;
            int k = Mountain.freeSpace();
            goal[0] = wheel ? Mountain.spaceX(k) : Mountain.MX;
            goal[1] = Mountain.TOP + 4f;
            goal[2] = wheel ? Mountain.spaceZ(k) : Mountain.DOOR_Z - 1f;
            word = wheel ? "lab.parking" : "goal.lab";
            pic = Marks.LAB;
        } else return;
        wordAtTop(f, word, mission.round, green, ink);
        placeMark(d, f, goal[0], goal[1], goal[2], pic, Marks.OPEN);
    }

    /** For the desktop stand: her down the lift into the collider hall at once, out of the cabin; or, with n of 0 or more, so many magnets set. */
    String standCherry(int n) {
        if (n >= 0) {
            if (cherry == null) return "no black cherry now";
            cherry.standSet(n);
            return "set " + cherry.setCount() + " step " + cherry.step;
        }
        indoors = Rooms.collider(cherry == null && (kindsWon & (1 << 13)) != 0);
        float u = indoors.side * (indoors.half - 1.6f);
        runner.put(indoors.wx(u, indoors.liftV), Indoors.FLOOR, indoors.wz(u, indoors.liftV), indoors.heading(-indoors.side, 0f));
        runner.room = indoors;
        runner.recenter();
        runner.update(0f, city, cars, walkers);
        return "in the collider hall";
    }

    /** For the desktop stand: how the black cherry stands. */
    String standCherryState() {
        if (cherry == null) return "no black cherry now; island shut " + Island.shut;
        return String.format(java.util.Locale.ROOT, "step %d set %d heat %.2f jet %.2f reach %.1f clock %.1f", cherry.step, cherry.setCount(), cherry.heat,
                cherry.jet, cherry.reach, cherry.clock) + ", island shut " + Island.shut;
    }

    // ---- the navigator's trial ----

    /** The pickup the box goes to, and the eye on the unpacking. */
    Pickup labCar;
    private final float[] labEye = new float[5];
    private int labSeen = -1;
    private float labUntil;
    private String labSay;

    /**
     * A step of the job: up to the laboratory and in, the box handed over at the counter (the eye
     * on the two of them), out to the pickup with it and unpacked there (the eye on her and the
     * pickup), the navigator on, the places one after another.
     */
    private void labStep(float dt) {
        Lab lb = lab;
        float x = driving != null ? driving.x : runner.x, z = driving != null ? driving.z : runner.z;
        if (lb.step >= Lab.CARRY && labCar == null) labCar = labPickup();
        // carrying the box: it goes into whichever duty pickup she comes to, the laboratory's or
        // another (flown off with it, she may come back to the town on foot); one taken in, it is not hers
        if (lb.step == Lab.CARRY) {
            Pickup near = nearestTruck(runner.x, runner.z);
            if (near != null) labCar = near;
        }
        if (labCar != null && !duty.all.contains(labCar) && lb.step >= Lab.UNPACK) labCar = null;
        float cx = labCar != null ? labCar.x : 1e9f, cz = labCar != null ? labCar.z : 1e9f;
        boolean wasHanding = lb.handing(), wasUnpacking = lb.unpacking();
        int got = lb.update(dt, x, z, driving != null, nav.led() ? nav.left : -1f, indoors, cx, cz);
        if (lb.handing()) handOver(wasHanding);
        else if (wasHanding) runner.held = false;
        if (indoors != null && indoors.lobby) indoors.given = lb.step >= Lab.CARRY;
        if (lb.unpacking()) unpackAt(wasUnpacking);
        else if (wasUnpacking) {
            runner.held = false;
            runner.recenter();
        }
        if (lb.step != labSeen) {
            labSeen = lb.step;
            labSay = lb.step == Lab.CARRY ? "lab.carry" : lb.step == Lab.TRIAL ? "lab.fit" : null;
            labUntil = time + 3.5f;
        }
        if (got == Lab.ON) {
            // the navigator comes on, open
            navShut = false;
            host.sound(Synth.CHIME, 0.5f, 1.2f);
            host.buzz(40);
        } else if (got == Lab.REACHED) {
            host.sound(Synth.CHIME, 0.45f, 1.5f);
            host.buzz(30);
        } else if (got == Lab.WON) {
            host.sound(Synth.CHIME, 0.6f, 1f);
            host.buzz(60);
        } else if (got == Lab.HANDING) {
            host.sound(Synth.CHIME, 0.25f, 1.8f);
        } else if (got == Lab.GIVEN) {
            host.sound(Synth.WOOD, 0.4f, 1.3f);
            host.buzz(30);
        } else if (got == Lab.OPENING) {
            host.sound(Synth.TEAR, 0.45f, 1.1f);
        }
    }

    /** The duty pickup nearest (x, z), a truck (not the yacht, not her scooter); none if there is none out. */
    private Pickup nearestTruck(float x, float z) {
        Pickup best = null;
        float bd = Float.MAX_VALUE;
        for (Pickup p : duty.all) {
            if (!p.truck()) continue;
            float dx = p.x - x, dz = p.z - z, dd = dx * dx + dz * dz;
            if (dd < bd) {
                bd = dd;
                best = p;
            }
        }
        return best;
    }

    /** The pickup for the box: the one nearest the deck, if she left one there or near; else one of the laboratory's, put in a free space. */
    private Pickup labPickup() {
        float ox = Mountain.MX - 10f, oz = Mountain.AISLE_Z;
        Pickup best = null;
        float bd = 90f * 90f;
        for (Pickup p : duty.all) {
            if (!p.truck()) continue;
            float dx = p.x - ox, dz = p.z - oz, dd = dx * dx + dz * dz;
            if (dd < bd) {
                bd = dd;
                best = p;
            }
        }
        if (best != null) return best;
        // backed into it, nose to the aisle: she drives straight out
        int k = Mountain.freeSpace();
        Pickup p = new Pickup(Mountain.spaceX(k), Mountain.spaceZ(k), Mountain.spaceHeading(k) + (float) Math.PI, 0x1AB5L);
        p.y = Mountain.TOP;
        duty.all.add(p);
        return p;
    }

    // where she stands at the pickup to unpack (across from its middle, along it), where the box
    // goes in its bed (across, along, how high over the pickup), where the eye is (across, up,
    // along) and what it looks at (across, up, along); all in the pickup's own terms (x across,
    // to its left less than nothing)
    static final float UNPACK_U = -Pickup.HALF_WIDE - 0.75f, UNPACK_V = -0.7f, BED_U = -0.45f, BED_V = -1.3f, BED_Y = 1.0f;
    static final float UNPACK_EYE_U = -5.2f, UNPACK_EYE_Y = 3.6f, UNPACK_EYE_V = -5.4f, UNPACK_LOOK_U = -0.3f, UNPACK_LOOK_Y = 1.1f, UNPACK_LOOK_V = -0.6f;

    /** A point in the pickup's own terms (across, along) in the town's, into out (x, z). */
    private static void onCar(Pickup p, float u, float v, float[] out) {
        float c = (float) Math.cos(p.heading), s = (float) Math.sin(p.heading);
        out[0] = p.x + c * u + s * v;
        out[1] = p.z - s * u + c * v;
    }

    private final float[] carAt = new float[2];

    /** Unpacking: she stands by the pickup's side facing it, the eye off to the side and before it. */
    private void unpackAt(boolean already) {
        Runner r = runner;
        Pickup p = labCar;
        if (p == null) return;
        if (!already) {
            errand = NO_ERRAND;
            r.stopLead();
            letGo();
            onCar(p, UNPACK_U, UNPACK_V, carAt);
            float c = (float) Math.cos(p.heading), s = (float) Math.sin(p.heading);
            r.put(carAt[0], city.ground(carAt[0], carAt[1]), carAt[1], (float) Math.atan2(c, -s));
        }
        r.held = true;
        r.speed = 0f;
        onCar(p, UNPACK_EYE_U, UNPACK_EYE_V, carAt);
        labEye[0] = carAt[0];
        labEye[1] = p.y + UNPACK_EYE_Y;
        labEye[2] = carAt[1];
        onCar(p, UNPACK_LOOK_U, UNPACK_LOOK_V, carAt);
        float tx = carAt[0] - labEye[0], tz = carAt[1] - labEye[2];
        labEye[3] = (float) Math.atan2(tx, tz);
        labEye[4] = (float) Math.atan2(p.y + UNPACK_LOOK_Y - labEye[1], Math.sqrt(tx * tx + tz * tz));
        r.eyeAt(labEye);
    }

    private final float[] devAt = new float[3];

    /**
     * The box and the navigator out of doors: in her hand while she carries it; at the pickup set
     * down in its bed, opened, the navigator lifted out and over into the cab by the wheel; the box
     * left open in the bed. And in any pickup she drives (or the one it went into) once it is hers,
     * the navigator by the wheel.
     */
    private void labDrawn(DrawList d, Runner r) {
        Lab lb = lab;
        Pickup p = labCar;
        if (lb != null && p != null && lb.step >= Lab.UNPACK) {
            float t = lb.step == Lab.UNPACK ? lb.unpackT : Lab.UNPACK_TIME;
            onCar(p, BED_U, BED_V, carAt);
            float bx = carAt[0], by = p.y + BED_Y + LabTop.BOX_Y, bz = carAt[1];
            if (t < Lab.SET_END) {
                // from her hand down into the bed
                r.bone("hand_l", handTo);
                float a = t / Lab.SET_END, e = a * a * (3f - 2f * a);
                bx = handTo[0] + (bx - handTo[0]) * e;
                bz = handTo[2] + (bz - handTo[2]) * e;
                by = handTo[1] - LabTop.BOX_Y + (by - handTo[1] + LabTop.BOX_Y) * e + 0.25f * (float) Math.sin(Math.PI * a);
            }
            float open = Math.max(0f, Math.min(1f, (t - Lab.SET_END) / (Lab.OPEN_END - Lab.SET_END)));
            LabTop.box(d, bx, by, bz, p.heading, open);
            if (t >= Lab.OPEN_END && t < Lab.IN_END) {
                // up out of the box and over the cab's side to the wheel
                dash(p, devAt);
                float a = (t - Lab.OPEN_END) / (Lab.IN_END - Lab.OPEN_END), e = a * a * (3f - 2f * a);
                float x = bx + (devAt[0] - bx) * e, z = bz + (devAt[2] - bz) * e;
                float y = by + 0.1f + (devAt[1] - by - 0.1f) * e + 0.9f * (float) Math.sin(Math.PI * Math.min(1f, a * 1.2f));
                LabTop.device(d, x, y, z, p.heading + (float) Math.PI * (1f - e));
            }
        }
        if (lb != null && lb.carrying() && lb.step != Lab.UNPACK) {
            r.bone("hand_l", handTo);
            LabTop.box(d, handTo[0], handTo[1] - LabTop.BOX_Y - 0.03f, handTo[2], r.heading, 0f);
        }
        boolean inCab = lb != null && (lb.step > Lab.UNPACK || lb.step == Lab.UNPACK && lb.unpackT >= Lab.IN_END);
        Pickup q = driving != null ? driving : inCab ? labCar : null;
        if (q != null && navGiven()) {
            dash(q, devAt);
            LabTop.device(d, devAt[0], devAt[1], devAt[2], q.heading);
        }
    }

    /** Where the navigator sits by the wheel of pickup p: before the seat, a little toward the middle, up on the dash. */
    private static void dash(Pickup p, float[] out) {
        p.seat(out);
        float c = (float) Math.cos(p.heading), s = (float) Math.sin(p.heading), fx = (float) Math.sin(p.heading), fz = (float) Math.cos(p.heading);
        out[0] += fx * 0.72f + c * 0.3f;
        out[1] += 0.42f;
        out[2] += fz * 0.72f - s * 0.3f;
    }

    /**
     * Over the frame, the job: the clock (in the trial, the time it has still to run, green while it
     * runs, pale while it waits); what is said when a step begins, a moment; where the way goes now,
     * in a word and a mark.
     */
    private void labFlat(DrawList d, Px f) {
        int ink = 0xFF232A4A, cream = 0xFFF4E8D2, green = 0xFF46D27E, pale = 0xFFB8B0A0;
        Lab lb = lab;
        if (lb.step >= Lab.TRIAL) {
            String c = clock(Lab.TRIAL_TIME - lb.counted);
            shadowed(f, c, W - PixelFont.width(c, 2) - 8, 14, 2, lb.counting() || lb.over() ? green : pale, ink);
        } else {
            String c = clock(lb.clock);
            shadowed(f, c, W - PixelFont.width(c, 2) - 8, 14, 2, cream, ink);
        }
        // at the wheel on the deck: leave it and go in
        if (lb.step == Lab.GO && driving != null && Mountain.deck(driving.x, driving.z)) caption(f, "lab.leave");
        else if (labSay != null && time < labUntil) caption(f, labSay);
        boolean wheel = driving != null;
        float cx = labCar != null ? labCar.x : 0f, cz = labCar != null ? labCar.z : 0f;
        if (!lb.goal(wheel, indoors, cx, cz, goal)) return;
        String w = lb.goalWord(wheel);
        if (w != null) wordAtTop(f, w, mission.round, green, ink);
        placeMark(d, f, goal[0], goal[1], goal[2], lb.mark(), Marks.OPEN);
    }

    // ---- the lights gone wrong (see Fault): the job, and now and then one of itself between jobs ----

    /** The panel of a light's box, if one is open now. */
    private Wires faultWires() {
        if (fault != null && fault.open()) return fault.panel;
        if (stray != null && stray.open()) return stray.panel;
        return null;
    }

    /** The job's light no more (the job put by, played again, or over): if it is still wrong, right again. */
    private void dropFault() {
        if (fault != null && !fault.over()) Crossings.mended(fault.ci, fault.cj);
        fault = null;
    }

    /** Every light gone wrong between jobs right again. */
    private void dropStrays() {
        for (Fault f : strays) Crossings.mended(f.ci, f.cj);
        strays.clear();
        stray = null;
    }

    /**
     * Between jobs, once the light's job is behind her: now and then a light near her goes wrong;
     * left far behind, it comes right of itself; at its box on foot, the box opens.
     */
    private void strayStep(float dt) {
        if (!passed(14) || fault != null) return;
        strayIn -= dt;
        if (strayIn <= 0f && indoors == null) {
            strayIn = STRAY_EVERY + (float) Math.random() * STRAY_MORE;
            if (strays(Fault.SELF) + strays(Fault.CAR) < STRAYS_TIMED) {
                // a car of the town's into a light's post near her, if one is coming into one; else one of itself
                float fx = (float) Math.sin(runner.eyeYaw), fz = (float) Math.cos(runner.eyeYaw);
                if (cars.crashIntoLight(runner.x, runner.z, fx, fz, CRASH_FROM, CRASH_TO, faultAt)) {
                    addStray(faultAt[0], faultAt[1], Fault.CAR);
                    crashHeard(faultAt[0], faultAt[1]);
                } else if (Fault.pick(runner.x, runner.z, (long) (time * 1000f), Fault.STRAY_FROM, Fault.STRAY_TO, faultAt))
                    addStray(faultAt[0], faultAt[1], Fault.SELF);
            }
        }
        // left far behind, right again of itself
        for (int k = strays.size() - 1; k >= 0; k--) {
            Fault f = strays.get(k);
            float dx = f.boxX() - runner.x, dz = f.boxZ() - runner.z;
            if (!f.open() && dx * dx + dz * dz > STRAY_LEFT * STRAY_LEFT) {
                Crossings.mended(f.ci, f.cj);
                strays.remove(k);
                if (f == stray) stray = null;
            }
        }
        // the one about her now: the open box, or the nearest
        if (stray == null || !stray.open()) {
            stray = null;
            float best = 1e18f;
            for (Fault f : strays) {
                float dx = f.boxX() - runner.x, dz = f.boxZ() - runner.z, dd = dx * dx + dz * dz;
                if (dd < best) {
                    best = dd;
                    stray = f;
                }
            }
        }
        if (stray == null) return;
        boolean was = stray.open();
        stray.update(dt, runner, driving == null && indoors == null && dispatch == null);
        if (stray.over()) {
            strayMended();
            return;
        }
        if (stray.open() && !was) {
            letGo();
            host.sound(Synth.LATCH, 0.5f, 1.3f);
            host.buzz(20);
        }
    }

    /** For the desktop stand: the next light to go wrong between jobs, now (a car's, if one comes, or of itself). */
    void standStrayNow() {
        strayIn = 0f;
    }

    /** For the desktop stand: the lights gone wrong between jobs, each with its cause, its board, how far. */
    String standStrays() {
        StringBuilder b = new StringBuilder(strays.size() + " wrong, " + host.loadInt(SAVE_STRAYS) + " mended, tool " + toss.tool
                + (errand == ERRAND_BOX ? ", going to the box" : "") + ":");
        String[] why = {"of itself", "a car", "hers"};
        for (Fault f : strays) {
            float dx = f.boxX() - runner.x, dz = f.boxZ() - runner.z;
            b.append(String.format(" [%d %d %s, %dx%d %d colours%s, %.0f m%s%s]", f.ci, f.cj, why[f.cause], f.boardN, f.boardN, f.colours,
                    f.fill ? " every socket" : "", (float) Math.sqrt(dx * dx + dz * dz), f == stray ? ", nearest" : "", f.open() ? ", open" : ""));
        }
        return b.toString();
    }

    /**
     * For the desktop stand: at the wheel, the pickup put on the pavement's edge short of the post of
     * the nearest working light the cars coming north pass, going at it at speed. False if none.
     */
    boolean standRamLight(float back, float speed) {
        Pickup p = driving;
        if (p == null) return false;
        int ci = Math.round(runner.x / City.CELL), cj = Math.round(runner.z / City.CELL);
        float[] post = new float[2];
        float best = 1e18f;
        for (int j = cj - 3; j <= cj + 3; j++)
            for (int i = ci - 3; i <= ci + 3; i++) {
                if (!Crossings.lit(i, j) || Crossings.wrong(i, j) || !City.road(i, j, 0, -1)) continue;
                Crossings.postFor(i, j, 0, 1, faultAt2);
                float dx = faultAt2[0] - runner.x, dz = faultAt2[1] - runner.z;
                if (dx * dx + dz * dz < best) {
                    best = dx * dx + dz * dz;
                    post[0] = faultAt2[0];
                    post[1] = faultAt2[1];
                }
            }
        if (best > 1e17f) return false;
        p.x = post[0];
        p.z = post[1] - back;
        p.heading = 0f;
        p.speed = speed;
        return true;
    }

    private final float[] faultAt2 = new float[2];

    /** How many lights are wrong between jobs now for that cause. */
    private int strays(int cause) {
        int n = 0;
        for (Fault f : strays) if (f.cause == cause) n++;
        return n;
    }

    /** Which step of the boards a light mended between jobs is on now, by how many she has mended. */
    private int strayStepNow() {
        int m = host.loadInt(SAVE_STRAYS), k = 0;
        while (k + 1 < STRAY_FROM.length && m >= STRAY_FROM[k + 1]) k++;
        return k;
    }

    /** A light gone wrong between jobs at crossing (i, j), for that cause: its box's board as she has come to. */
    private void addStray(int i, int j, int cause) {
        Fault f = new Fault(i, j, (long) (time * 977f) + 0x57A7L + strays.size() * 0x9E37L);
        f.cause = cause;
        int k = strayStepNow();
        f.boardN = STRAY_SIDE[k];
        f.colours = STRAY_COLOURS[k];
        f.fill = STRAY_FILL[k];
        strays.add(f);
    }

    /** A car of the town's run into a light's post: heard by her as far as it carries, the people about it startled. */
    private void crashHeard(int i, int j) {
        float x = i * City.CELL, z = j * City.CELL, dx = x - runner.x, dz = z - runner.z;
        float loud = Math.max(0f, 1f - (float) Math.sqrt(dx * dx + dz * dz) / CRASH_TO);
        if (loud > 0.05f) {
            host.sound(Synth.CLANG, 0.7f * loud, 0.75f);
            host.sound(Synth.GLASS, 0.35f * loud, 1.1f);
        }
        walkers.alarm(x, z, 10f);
        pets.alarm(x, z, 10f);
    }

    /** A light gone wrong between jobs mended: its likes, every time, more for the harder boards. */
    private void strayMended() {
        int k = strayStepNow();
        strays.remove(stray);
        stray = null;
        host.saveInt(SAVE_STRAYS, host.loadInt(SAVE_STRAYS) + 1);
        letGo();
        host.sound(Synth.CHIME, 0.45f, 1.1f);
        host.buzz(60);
        like(STRAY_LIKES[k], STRAY_HEARTS);
        saveLikes();
    }

    /** Over the frame, between jobs: a small green mark over each light gone wrong that is in sight. */
    private void strayMarks(DrawList d, Px f) {
        float half = Marks.SIDE * Marks.SCALE * 0.5f + 2f, bob = 1.5f * (float) Math.sin(time * 2.4f);
        for (Fault fl : strays) {
            if (fl.open()) continue;
            float dx = fl.boxX() - runner.x, dz = fl.boxZ() - runner.z;
            if (dx * dx + dz * dz > STRAY_SEEN * STRAY_SEEN) continue;
            fl.goal(goal);
            if (d.project(goal[0], goal[1] + 1.2f, goal[2], markAt) && markAt[2] > 0.5f && markAt[0] > half && markAt[0] < W - half
                    && markAt[1] > 60 && markAt[1] < h - half)
                Marks.draw(f, Marks.PANEL, markAt[0], markAt[1] + bob, Marks.OPEN, 0.75f);
        }
    }

    // ---- the museum smouldering (see Smoulder, Museum) ----

    /** The museum's job done with or put by: the museum whole again. */
    private void dropMuseum() {
        museum = null;
        Museum.set(false, city);
    }

    /** Out of its hall without a door: before it on the pavement, clear of the stones. */
    static final float MUSEUM_OUT_Z = Museum.Z - Museum.HALL_DEEP - 6.5f;

    /** Set down in the museum's hall by the Portal, facing down it; shown round it first, or not. */
    private void intoMuseum(boolean shown) {
        indoors = MuseumHall.room(Museum.DOME_X, Museum.Z - Museum.HALL_DEEP);
        runner.put(indoors.wx(0f, MuseumHall.ENTER_V), Indoors.FLOOR, indoors.wz(0f, MuseumHall.ENTER_V), indoors.heading(0f, 1f));
        runner.room = indoors;
        runner.recenter();
        if (museum != null) museum.arrive(shown);
    }

    /** A step of the museum's job in its hall: the heat, the watch; too hot, set down by the Portal's cube again. */
    private void museumInside(float dt) {
        Runner r = runner;
        Indoors in = indoors;
        Smoulder m = museum;
        float u = in.u(r.x, r.z), v = in.v(r.x, r.z);
        r.speed = Math.min(r.speed, MuseumHall.SMOKE_SPEED);
        m.hall.read(in, u, v, r.eyeYaw, time, dt);
        boolean cool = m.hall.here <= 0f;
        int got = m.inside(dt, u, v, time);
        if (cool && m.hall.here > 0f && m.look >= Smoulder.LOOK_S) {
            // a foot on it: the tiles hiss
            host.sound(Synth.SAND, 0.4f, 0.7f);
            host.buzz(60);
        }
        if (m.hall.heat > 0.55f && (museumBeep -= dt) <= 0f) {
            museumBeep = 0.42f - 0.25f * m.hall.heat;
            host.sound(Synth.DTMF + 9, 0.22f, 1.5f);
            host.buzz(25);
        }
        if (got == Smoulder.LOOKED) {
            r.recenter();
            dispatch = new Dispatch(host, Lang.lines("museum.hall", mission.round, null)).story(Smoulder.KIND);
        } else if (got == Smoulder.HOT) {
            host.sound(Synth.ROAR, 0.5f, 0.8f);
            host.buzz(240);
            whiteOut = WHITE_OUT;
            errand = NO_ERRAND;
            r.stopLead();
            letGo();
            r.put(in.wx(0f, MuseumHall.ENTER_V), Indoors.FLOOR, in.wz(0f, MuseumHall.ENTER_V), in.heading(0f, 1f));
            r.recenter();
            dispatch = new Dispatch(host, Lang.lines("museum.hot", mission.round, null));
        } else if (got == Smoulder.REACHED) {
            letGo();
            host.sound(Synth.CHIME, 0.35f, 1.1f);
            r.lead(in.wx(0f, MuseumHall.ART_V - 1.55f), in.wz(0f, MuseumHall.ART_V - 1.55f), in.heading(0f, 1f));
        }
    }

    private float museumBeep;

    /** A step of the museum's job: over the roofs, and at the balcony's door, her way there her own no more. */
    private void museumStep(float dt) {
        Museum.set(true, city);
        Smoulder m = museum;
        if (m.step == Smoulder.BALCONY && driving == null && indoors == null) Smoulder.catchHer(runner);
        int got = m.update(dt, runner, driving == null && indoors == null && !aboard() && !piloting());
        if (indoors != null && indoors.museum && swapT < 0f) museumInside(dt);
        float dx = Museum.balconyX(), dz = Museum.balconyZ() + Museum.BALCONY_OUT * 0.5f;
        if (got == Smoulder.UP || got == Smoulder.ACROSS) {
            host.sound(Synth.CHIME, 0.35f, got == Smoulder.UP ? 1f : 1.2f);
            host.buzz(20);
        } else if (got == Smoulder.CAME) {
            errand = NO_ERRAND;
            letGo();
            runner.lead(dx, dz - DOOR_CLOSE, 0f);
            runner.recenter();
        } else if (got == Smoulder.HANDLE) {
            host.sound(Synth.LATCH, 0.5f, 0.9f);
            host.sound(Synth.ROAR, 0.3f, 0.6f);
            host.buzz(60);
        } else if (got == Smoulder.BACK) {
            runner.lead(dx, dz - DOOR_BACK, 0f);
        } else if (got == Smoulder.TOLD) {
            runner.stopLead();
            letGo();
            dispatch = new Dispatch(host, Lang.lines("museum.door", mission.round, null)).story(Smoulder.KIND);
        } else if (got == Smoulder.LIFTED) {
            host.sound(Synth.LATCH, 0.6f, 0.8f);
            host.sound(Synth.WOOD, 0.5f, 0.9f);
            host.buzz(70);
        } else if (got == Smoulder.TOOK) {
            // for now the way on from here is not told: she is at home with it
            host.sound(Synth.CHIME, 0.6f, 1f);
            host.buzz(60);
            if (indoors != null) leave();
            runner.stopLead();
            runner.put(City.HOME_DOOR_X, City.WALK_TOP, City.HOME_DOOR_Z - START_BACK, 0f);
            runner.recenter();
        }
    }

    /** How far off the balcony's door she comes, and steps back to; the eye of it: how far aside, out and up. */
    static final float DOOR_CLOSE = 0.75f, DOOR_BACK = 1.75f, DOOR_EYE_ASIDE = 4.4f, DOOR_EYE_OUT = 5.2f, DOOR_EYE_UP = 2.6f;
    private final float[] museumEyeNow = new float[5];

    /** At the balcony's door: the eye from the air off the balcony's end, on her and the door. */
    private void museumEye(float dt) {
        if (indoors != null && indoors.museum) {
            hallEye();
            return;
        }
        float tx = Museum.balconyX(), tz = Museum.balconyZ() + 0.6f, ty = Museum.BALCONY_Y + 1.7f;
        float near = 1f - 0.12f * Math.min(1f, museum.at / Smoulder.AT_HANDLE);
        float ex = tx + DOOR_EYE_ASIDE * near, ez = tz - DOOR_EYE_OUT * near, ey = Museum.BALCONY_Y + DOOR_EYE_UP;
        float dx = tx - ex, dz = tz - ez;
        museumEyeNow[0] = ex;
        museumEyeNow[1] = ey;
        museumEyeNow[2] = ez;
        museumEyeNow[3] = (float) Math.atan2(dx, dz);
        museumEyeNow[4] = (float) Math.atan2(ty - ey, Math.sqrt(dx * dx + dz * dz));
        runner.eyeAt(museumEyeNow);
    }

    /**
     * In the museum's hall: first the dome, its stars and the hole in it, the eye coming down off it
     * to her; before the painting, on it over her shoulder, then, it on her back, back from her.
     */
    private void hallEye() {
        Runner r = runner;
        Indoors in = indoors;
        float f = Indoors.FLOOR;
        float[] e = museumEyeNow;
        if (museum.step == Smoulder.HALL) {
            float t = Math.max(0f, (museum.look - 1.7f) / (Smoulder.LOOK_S - 1.7f)), k = t * t * (3f - 2f * t);
            float yaw = in.heading(0f, 1f), sway = 0.05f * (float) Math.sin(museum.look * 0.8f);
            e[0] = in.wx(0.4f, 9.6f - museum.look * 0.12f);
            e[1] = f + 2.4f;
            e[2] = in.wz(0.4f, 9.6f - museum.look * 0.12f);
            e[0] += (r.eyeX - e[0]) * k;
            e[1] += (r.eyeY - e[1]) * k;
            e[2] += (r.eyeZ - e[2]) * k;
            e[3] = yaw + sway * (1f - k) + turnTo(yaw, r.eyeYaw) * k;
            e[4] = 1.27f + (r.eyePitch - 1.27f) * k;
        } else {
            float t = Math.max(0f, Math.min(1f, (museum.at - Smoulder.AT_LIFT - 0.5f) / 1.4f)), k = t * t * (3f - 2f * t), near = Math.min(1f, museum.at / 2.3f) * 0.7f;
            float eu = 0.75f + 0.55f * k, ev = 19.5f + near - 1.5f * k, ey = f + 3.5f + 0.6f * k;
            float tu = 0f, tv = MuseumHall.ART_V, ty = f + MuseumHall.ART_Y - 0.1f - 1.5f * k;
            e[0] = in.wx(eu, ev);
            e[1] = ey;
            e[2] = in.wz(eu, ev);
            float dx = in.wx(tu, tv) - e[0], dz = in.wz(tu, tv) - e[2];
            e[3] = (float) Math.atan2(dx, dz);
            e[4] = (float) Math.atan2(ty - ey, Math.sqrt(dx * dx + dz * dz));
        }
        r.eyeAt(e);
    }

    /** The watch's place over the frame: under the clock, clear of it. */
    static final int WATCH_X = 38, WATCH_Y = 78;

    /** Over the frame, the museum's job: the clock in the corner; the way over the roofs, in a word and a mark. */
    private void museumFlat(DrawList d, Px f) {
        int ink = 0xFF232A4A, cream = 0xFFF4E8D2, green = 0xFF46D27E;
        Smoulder m = museum;
        String clock = clock(m.over() ? m.doneAt : m.clock);
        shadowed(f, clock, W - PixelFont.width(clock, 2) - 8, 14, 2, cream, ink);
        if (m.over() || m.scene()) return;
        m.goal(goal);
        String word = m.word();
        int mark = m.mark();
        Indoors in = indoors;
        if (m.step == Smoulder.HALL && in != null && in.museum) {
            m.hall.watch(f, W - WATCH_X, WATCH_Y, time);
            goal[0] = in.wx(0f, MuseumHall.ART_V - 0.3f);
            goal[1] = Indoors.FLOOR + 5.2f;
            goal[2] = in.wz(0f, MuseumHall.ART_V - 0.3f);
        } else if (m.step == Smoulder.HOUSE && in != null) {
            // in the old house: the stair, the door to the Portal, its console
            if (runner.winding() || beamT >= 0f) return;
            if (in.oldFlat) {
                Winder.before(in, true, 0f, stairAt);
                goal[0] = stairAt[0];
                goal[1] = Indoors.FLOOR + 4.5f;
                goal[2] = stairAt[1];
                word = "goal.museum.stair";
                mark = Marks.STAIR;
            } else if (in.secret) {
                goal[0] = in.wx(Rooms.INNER_U, in.deep - 0.5f);
                goal[1] = Indoors.FLOOR + 2.2f;
                goal[2] = in.wz(Rooms.INNER_U, in.deep - 0.5f);
                word = "goal.museum.portal";
                mark = Marks.PORTAL;
            } else if (in.timeRoom) {
                goal[0] = in.wx(Rooms.PLAT_U, Rooms.CIRCLE_V);
                goal[1] = Indoors.FLOOR + 2f;
                goal[2] = in.wz(Rooms.PLAT_U, Rooms.CIRCLE_V);
                word = "goal.museum.portal";
                mark = Marks.PORTAL;
            }
        }
        wordAtTop(f, word, mission.round, green, ink);
        placeMark(d, f, goal[0], goal[1], goal[2], mark, Marks.OPEN);
    }

    /** Over the frame, the light gone wrong: the clock in the corner; the way to its box, in a word and a mark. */
    private void faultFlat(DrawList d, Px f) {
        int ink = 0xFF232A4A, cream = 0xFFF4E8D2, green = 0xFF46D27E;
        Fault fl = fault;
        String clock = clock(fl.over() ? fl.doneAt : fl.clock);
        shadowed(f, clock, W - PixelFont.width(clock, 2) - 8, 14, 2, cream, ink);
        if (fl.over() || fl.open()) return;
        fl.goal(goal);
        wordAtTop(f, "goal.light", mission.round, green, ink);
        placeMark(d, f, goal[0], goal[1], goal[2], Marks.PANEL, Marks.OPEN);
    }

    /** Over the frame, the tow: the clock in the corner; where the way goes now, in a word and a mark. */
    private void towFlat(DrawList d, Px f) {
        int ink = 0xFF232A4A, cream = 0xFFF4E8D2, green = 0xFF46D27E;
        Tow tw = tow;
        String clock = clock(tw.over() ? tw.doneAt : tw.clock);
        shadowed(f, clock, W - PixelFont.width(clock, 2) - 8, 14, 2, cream, ink);
        if (tw.over() || !tw.goal(duty, truck(), runner, goal)) return;
        if (tw.tying()) {
            wordAtTop(f, "goal.tying", mission.round, green, ink);
            return;
        }
        wordAtTop(f, tw.goalWord(truck(), runner), mission.round, green, ink);
        placeMark(d, f, goal[0], goal[1], goal[2], tw.mark(driving), Marks.OPEN);
    }

    // ---- the heap in the pass (see Rockfall) ----

    // ---- the charge at the heap, its way taken out of her hands: coming up to the heap at the wheel
    // the pickup is stopped short of it; told what it takes, she gets out and goes to the bed's back
    // by herself, and cannot get back in till the charge has gone off; the box opened, the eye goes up
    // over the pass: she carries the charge to the heap, sets it, the eye close on it lit, she goes
    // back to the pickup's side, turned to the heap, and the blast is seen from up there before the
    // eye comes back to her ----
    static final int BLAST_NONE = 0, BLAST_STOP = 1, BLAST_TALK = 2, BLAST_BED = 3, BLAST_CARRY = 4, BLAST_CLOSE = 5,
            BLAST_BACK = 6, BLAST_AFTER = 7;
    // where the pickup is stopped (its front so far short of the heap's face), how hard it is slowed
    // at most; the eye close on the charge so long; the blast watched from up there so long; the eye
    // going up or coming back so long; how long the carry may take at most before the charge is set
    static final float BLAST_GAP = 22f, BLAST_EASE = 12f, BLAST_CLOSE_S = 2.4f, BLAST_AFTER_S = 1.8f, BLAST_EYE_IN = 0.9f,
            BLAST_CARRY_MOST = 15f;
    // the eye over the pass: so high, so far back from the middle between the pickup and the heap,
    // looking down so steeply; close on the charge: so far back, up, aside
    static final float BLAST_UP = 30f, BLAST_BACK_OFF = 16f, BLAST_PITCH = -1.0f, CLOSE_BACK = 0.8f, CLOSE_UP = 1.0f, CLOSE_ASIDE = 2.6f;
    private int blastStage;
    private float blastT, blastW, blastClose;
    private Pickup blastOf;
    private final float[] blastEye = new float[5], blastSpot = new float[3];

    /** Whether her way at the heap is taken out of her hands: she cannot get in, and the fingers wait. */
    boolean blastHeld() {
        return blastStage >= BLAST_CARRY && blastStage <= BLAST_AFTER;
    }

    /** Where she stands at the back of pickup p's bed, into out (x, z). */
    private static void bedBack(Pickup p, float[] out) {
        out[0] = p.x - (float) Math.sin(p.heading) * (Pickup.HALF_LONG + 0.9f);
        out[1] = p.z - (float) Math.cos(p.heading) * (Pickup.HALF_LONG + 0.9f);
    }

    /** The heap's scene a step on (see above); got is what the call out's step brought. */
    private void blastStep(float dt, int got) {
        Rescue rs = rescue;
        blastT += dt;
        float[] q = new float[2];
        switch (blastStage) {
            case BLAST_NONE: {
                Pickup p = truck();
                if (p == null || rs.step != Rescue.PASS || !rs.fall.sealed || rs.chargeSet || kit.held != Kit.NONE) break;
                float face = rs.fall.pz - Rockfall.WALL_DEEP, d = face - (p.z + Pickup.HALF_LONG);
                if (p.z < rs.fall.pz && d > 0f && (float) Math.cos(p.heading) > 0.3f
                        && d < BLAST_GAP + p.speed * p.speed / (2f * BLAST_EASE) + 10f) {
                    blastStage = BLAST_STOP;
                    blastOf = p;
                    blastT = 0f;
                    rs.heapSaid = true;
                    letGo();
                    errand = NO_ERRAND;
                }
                break;
            }
            case BLAST_STOP:
                // (the brake is in drive); stood, or got out of on the way: told what it takes
                if (driving == null || Math.abs(blastOf.speed) < 0.2f) {
                    blastStage = BLAST_TALK;
                    blastT = 0f;
                    letGo();
                    dispatch = new Dispatch(host, Lang.lines("rescue.heap", mission.round, null));
                }
                break;
            case BLAST_TALK:
                if (dispatch != null) break;
                if (driving != null) getOut();
                bedBack(blastOf, q);
                runner.lead(q[0], q[1], blastOf.heading);
                blastStage = BLAST_BED;
                blastT = 0f;
                break;
            case BLAST_BED:
                if (kit.held == Kit.CHARGE) {
                    // the charge in her hands: the eye goes up, she carries it to the heap
                    rs.face(runner.x, runner.z, blastSpot);
                    float sz = blastSpot[2] - CHARGE_AHEAD, sx = City.routeX(sz);
                    runner.lead(sx, sz, (float) Math.atan2(blastSpot[0] - sx, blastSpot[2] - sz));
                    blastStage = BLAST_CARRY;
                    blastT = 0f;
                    letGo();
                }
                break;
            case BLAST_CARRY: {
                float sz = blastSpot[2] - CHARGE_AHEAD, sx = City.routeX(sz);
                float dx = runner.x - sx, dz = runner.z - sz;
                if (dx * dx + dz * dz < 0.6f * 0.6f && Math.abs(runner.speed) < 1.2f || blastT > BLAST_CARRY_MOST) {
                    runner.stopLead();
                    rs.forceCharge(blastSpot[0], city.ground(blastSpot[0], sz + CHARGE_AHEAD * 0.9f), sz + CHARGE_AHEAD * 0.9f,
                            (float) Math.atan2(blastSpot[0] - sx, blastSpot[2] - sz));
                    kit.held = Kit.NONE;
                    kit.from = null;
                    host.sound(Synth.LATCH, 0.5f, 0.9f);
                    host.sound(Synth.WHOOSH, 0.3f, 2f);
                    host.buzz(40);
                    blastStage = BLAST_CLOSE;
                    blastT = 0f;
                }
                break;
            }
            case BLAST_CLOSE:
                if (blastT > BLAST_CLOSE_S) {
                    // back by the pickup's side, by its bed, turned to the heap to see it go
                    Pickup p = blastOf;
                    float fx = (float) Math.sin(p.heading), fz = (float) Math.cos(p.heading);
                    float wx = p.x + fz * (Pickup.HALF_WIDE + 1.3f) - fx * 1.2f, wz = p.z - fx * (Pickup.HALF_WIDE + 1.3f) - fz * 1.2f;
                    runner.lead(wx, wz, (float) Math.atan2(blastSpot[0] - wx, blastSpot[2] - wz));
                    blastStage = BLAST_BACK;
                    blastT = 0f;
                }
                break;
            case BLAST_BACK:
                if (got == Rescue.BLAST || !rs.fall.sealed) {
                    blastStage = BLAST_AFTER;
                    blastT = 0f;
                }
                break;
            case BLAST_AFTER:
                if (blastT > BLAST_AFTER_S) {
                    runner.stopLead();
                    blastStage = BLAST_NONE;
                    blastOf = null;
                }
                break;
            default:
                break;
        }
        // the eye up over the pass while she carries and sets it and goes back, and the blast; close on the charge
        boolean up = blastStage >= BLAST_CARRY && blastStage <= BLAST_AFTER && !(blastStage == BLAST_AFTER && blastT > BLAST_AFTER_S - BLAST_EYE_IN);
        blastW = Math.max(0f, Math.min(1f, blastW + (up ? dt : -dt) / BLAST_EYE_IN));
        boolean close = blastStage == BLAST_CLOSE && blastT < BLAST_CLOSE_S - 0.4f;
        blastClose = Math.max(0f, Math.min(1f, blastClose + (close ? dt : -dt) / 0.45f));
    }

    /** The eye of the heap's scene: up over the pass, or close on the charge, into blastEye. */
    private void blastEyeAt() {
        Rescue rs = rescue;
        Pickup p = blastOf;
        float hz = rs.fall.pz - Rockfall.WALL_DEEP, hx = City.routeX(hz);
        float px = p != null ? p.x : runner.x, pz = p != null ? p.z : runner.z;
        float mx = (hx + px) * 0.5f, mz = (hz + pz) * 0.5f;
        float ux = hx - px, uz = hz - pz, ul = (float) Math.max(0.01, Math.hypot(ux, uz));
        ux /= ul;
        uz /= ul;
        float ex = mx - ux * BLAST_BACK_OFF, ey = city.ground(mx, mz) + BLAST_UP, ez = mz - uz * BLAST_BACK_OFF;
        float yaw = (float) Math.atan2(ux, uz), pitch = BLAST_PITCH;
        if (blastClose > 0f && rs.chargeSet) {
            // close on the charge: from aside it (she stands before it, on her side), a little back and up
            float ax = (float) Math.cos(yaw), az = -(float) Math.sin(yaw);
            float cx = rs.cx - ux * CLOSE_BACK + ax * CLOSE_ASIDE, cy = rs.cy + CLOSE_UP, cz = rs.cz - uz * CLOSE_BACK + az * CLOSE_ASIDE;
            float lx = rs.cx - cx, ly = rs.cy + 0.45f - cy, lz = rs.cz - cz;
            float k = blastClose * blastClose * (3f - 2f * blastClose);
            ex += (cx - ex) * k;
            ey += (cy - ey) * k;
            ez += (cz - ez) * k;
            yaw += turnTo(yaw, (float) Math.atan2(lx, lz)) * k;
            pitch += ((float) Math.atan2(ly, Math.sqrt(lx * lx + lz * lz)) - pitch) * k;
        }
        blastEye[0] = ex;
        blastEye[1] = ey;
        blastEye[2] = ez;
        blastEye[3] = yaw;
        blastEye[4] = pitch;
    }

    /** The call out a step on: the heap, and the mallet in hand at what lies in the pass. */
    private void rescueStep(float dt) {
        int got = rescue.update(dt, duty, truck(), runner, city, host);
        blastStep(dt, got);
        if (got == Rescue.AT_HEAP) {
            letGo();
            dispatch = new Dispatch(host, Lang.lines("rescue.heap", mission.round, null));
        } else if (got == Rescue.BLAST) {
            shake = 1f;
            whiteOut = Math.max(whiteOut, 0.25f);
            host.buzz(220);
        }
        if (rescue.openedAt >= 0f && rescue.openedAt == rescue.clock) {
            letGo();
            like(OPEN_LIKES, OPEN_HEARTS);
        }
        // a blow of the mallet on foot, at what lies in the pass
        boolean swings = driving == null && runner.throwing() >= 0f;
        if (swings && !swungSeen) rescue.strike(runner.x, runner.z, (float) Math.sin(runner.heading), (float) Math.cos(runner.heading));
        swungSeen = swings;
        if (rescue.hit() != rescueHits) {
            rescueHits = rescue.hit();
            host.sound(Synth.STONE, 0.6f, 0.8f);
            host.buzz(40);
        }
    }

    /** What a blast left in the pass: still lying there, in the way, till she is far off or a call out begins anew. */
    private void debrisStep(float dt) {
        if (debris == null) return;
        float x = driving != null ? driving.x : runner.x, z = driving != null ? driving.z : runner.z;
        float dx = x - debris.fall.px, dz = z - debris.fall.pz;
        if (rescue != null || dx * dx + dz * dz > DEBRIS_GONE * DEBRIS_GONE) {
            if (city.extra == debris) city.extra = null;
            debris = null;
            return;
        }
        if (city.extra == null) city.extra = debris;
        if (city.extra == debris) debris.fall.update(dt, driving, runner, host);
    }

    /** Over the frame, a call out: the clock and the pay, how far off where the way goes is, and what it is. */
    private void rescueFlat(DrawList d, Px f) {
        int ink = 0xFF232A4A, cream = 0xFFF4E8D2, gold = 0xFFFFD45A, green = 0xFF46D27E;
        Rescue rs = rescue;
        String clock = clock(rs.over() ? rs.doneAt : rs.clock);
        shadowed(f, clock, W - PixelFont.width(clock, 2) - 8, 14, 2, cream, ink);
        if (rs.over()) {
            // the way through just opened: said while the job's last moments go
            caption(f, "rescue.open", 0.3f);
            return;
        }
        // at the heap on foot, wedged fast: the charge out of the bed, to the heap, then away from it
        if (rs.heapSaid && rs.fall.sealed && driving == null) {
            if (rs.chargeSet) {
                wordAtTop(f, "goal.away", mission.round, green, ink);
                return;
            }
            if (kit.held == Kit.CHARGE) {
                rs.face(runner.x, runner.z, goal);
                wordAtTop(f, "goal.heap", mission.round, green, ink);
                placeMark(d, f, goal[0], goal[1], goal[2], Marks.PASS, Marks.OPEN);
                return;
            }
            Pickup p = nearestPickup(runner.x, runner.z);
            if (p != null) {
                goal[0] = p.x - (float) Math.sin(p.heading) * 2.4f;
                goal[1] = p.y + 2.2f;
                goal[2] = p.z - (float) Math.cos(p.heading) * 2.4f;
                wordAtTop(f, "goal.charge", mission.round, green, ink);
                placeMark(d, f, goal[0], goal[1], goal[2], Marks.TRUCK, Marks.OPEN);
                return;
            }
        }
        if (!rs.goal(duty, truck(), runner, goal)) return;
        wordAtTop(f, rs.goalWord(), mission.round, green, ink);
        placeMark(d, f, goal[0], goal[1], goal[2], rs.step == Rescue.PICKUP ? Marks.TRUCK : Marks.PASS, Marks.OPEN);
    }

    /** The duty pickup on land nearest (x, z), or none. */
    private Pickup nearestPickup(float x, float z) {
        Pickup best = null;
        float bd = 1e18f;
        for (Pickup p : duty.all) {
            if (!p.truck() || bringing(p)) continue;
            float dd = (p.x - x) * (p.x - x) + (p.z - z) * (p.z - z);
            if (dd < bd) {
                bd = dd;
                best = p;
            }
        }
        return best;
    }

    /** The brum bringing the pickup gone with the job: the pickup, if still on its way in, with him. */
    private void dropArrival() {
        if (arrival == null) return;
        arrival.pickup.kept = false;
        if (arrival.state == Arrival.DRIVING) duty.all.remove(arrival.pickup);
        arrival = null;
    }

    /** Whether p is the pickup being driven in by the brum who brings it (not to be got into yet). */
    private boolean bringing(Pickup p) {
        return arrival != null && p == arrival.pickup && arrival.state == Arrival.DRIVING;
    }

    /** Where the way goes, in a word at the top: large, unless it is too long to clear the corners. */
    private void wordAtTop(Px f, String key, int round, int color, int ink) {
        String w = Lang.lines(key, round, null)[0];
        int scale = PixelFont.width(w, 2) > W - 120 ? 1 : 2;
        int x = (W - PixelFont.width(w, scale)) / 2, y = scale == 2 ? 16 : 20;
        shadowed(f, w, x, y, scale, color, ink);
        // kept, so a touch on it opens what to do now
        wordKey = key;
        wordShown = wall;
        wordX0 = x - 14;
        wordX1 = W - x + 14;
    }

    /** The word at the top drawn last: its key, when (by the wall clock), how far across a touch takes it. */
    private String wordKey;
    private float wordShown = -9f, wordX0, wordX1;
    static final float WORD_Y0 = 4f, WORD_Y1 = 46f;

    /** Whether a touch at (x, y) is on the word at the top, while it is shown. */
    private boolean onWord(float x, float y) {
        return wordKey != null && wall - wordShown < 0.3f && x >= wordX0 && x <= wordX1 && y >= WORD_Y0 && y <= WORD_Y1;
    }

    /**
     * The page of what to do now: the word as its title, what it asks this moment (for the job's
     * kind, or any), then the job's story, if it has one.
     */
    private void openNow() {
        int kind = testing ? TEST_STORY : free ? 0 : kindOf(mission.round);
        String[] now = Lang.has("now." + kind + "." + wordKey) ? Lang.lines("now." + kind + "." + wordKey, mission.round, null)
                : Lang.has("now." + wordKey) ? Lang.lines("now." + wordKey, mission.round, null) : new String[0];
        story = Story.now(Lang.lines(wordKey, mission.round, null)[0], now, kind, storyDone(kind));
        letGo();
        host.buzz(20);
        host.sound(Synth.TOCK, 0.3f, 1.2f);
    }

    /**
     * Where the way goes, as a place: its picture (see Marks), half see-through, over the place
     * while it is in sight, floating a little; out of sight, at the edge of the frame the way it is.
     * Green, open to her; red, shut for now.
     */
    private void placeMark(DrawList d, Px f, float x, float y, float z, int pic, int color) {
        nav.aim(x, z);
        float bob = 1.5f * (float) Math.sin(time * 2.4f);
        float half = Marks.SIDE * Marks.SCALE * 0.5f + 2f;
        boolean seen = d.project(x, y, z, at) && at[0] > half && at[0] < W - half && at[1] > 60 && at[1] < h - half;
        if (seen) {
            Marks.draw(f, pic, at[0], at[1] + bob, color, 1f);
            return;
        }
        float ax = (float) Math.sin(runner.eyeYaw), az = (float) Math.cos(runner.eyeYaw);
        float vx = x - runner.x, vz = z - runner.z;
        float ang = (float) Math.atan2(vx * az - vz * ax, vx * ax + vz * az);
        float ex = (float) Math.sin(ang), ey = -(float) Math.cos(ang);
        float k = Math.min((W * 0.5f - half - 10f) / Math.max(1e-3f, Math.abs(ex)), (h * 0.5f - 76f) / Math.max(1e-3f, Math.abs(ey)));
        float mx = W * 0.5f + ex * k, my = h * 0.5f + ey * k + bob;
        Marks.draw(f, pic, mx, my, color, 0.85f);
        // off the frame: a sharp point beside it, out toward the way it lies
        chevron(f, mx + ex * (half + 2f), my + ey * (half + 2f), ex, ey, color);
    }

    // the point beside a mark off the frame: how far out its tip is, how wide (half) its base
    static final float CHEV_LONG = 7f, CHEV_WIDE = 5f;

    /** A small sharp point over the frame at (cx, cy), its tip out along (ex, ey): a dark edge, the colour within. */
    private static void chevron(Px f, float cx, float cy, float ex, float ey, int color) {
        float m = (float) Math.sqrt(ex * ex + ey * ey);
        ex /= m;
        ey /= m;
        for (int pass = 0; pass < 2; pass++) {
            float grow = pass == 0 ? 1.2f : 0f;
            int c = pass == 0 ? 0xD0232A4A : color;
            float len = CHEV_LONG + grow * 1.6f, wide = CHEV_WIDE + grow * 1.6f, back = grow * 0.8f;
            int r0 = (int) Math.ceil(len + wide);
            for (int y = -r0; y <= r0; y++)
                for (int x = -r0; x <= r0; x++) {
                    float px = x + 0.5f, py = y + 0.5f;
                    float a = px * ex + py * ey + back, b = Math.abs(-px * ey + py * ex);
                    if (a < 0f || a > len + back) continue;
                    if (b > wide * (1f - a / (len + back))) continue;
                    f.rect(Math.round(cx) + x, Math.round(cy) + y, Math.round(cx) + x + 1, Math.round(cy) + y + 1, c);
                }
        }
    }

    /** A ring over the frame round (cx, cy): between radii in and out, in one colour. */
    private static void ring(Px f, float cx, float cy, float out, float in, int c) {
        int r0 = (int) Math.ceil(out);
        float oo = out * out + out * 0.6f, ii = in * in + in * 0.6f;
        for (int y = -r0; y <= r0; y++)
            for (int x = -r0; x <= r0; x++) {
                int q = x * x + y * y;
                if (q <= oo && q > ii) f.rect(Math.round(cx) + x, Math.round(cy) + y, Math.round(cx) + x + 1, Math.round(cy) + y + 1, c);
            }
    }

    /** Gliding: the beats of the arms left in this flight, as small wings low in the middle of the frame. */
    private void beatsFlat(Px f) {
        Runner r = runner;
        if (!r.inAir() || !r.gliding) return;
        int ink = 0xFF232A4A, lit = 0xFFF4E8D2, spent = 0xFF5A6070;
        int n = Runner.BEATS, left = r.beatsLeft(), y = h - 34, x0 = W / 2 - (n * 14) / 2 + 2;
        for (int k = 0; k < n; k++) {
            int c = k < left ? lit : spent, x = x0 + k * 14;
            // a wing: three feathers, longer to the outside
            for (int s = 0; s < 3; s++) {
                f.rect(x + s * 3 - 1, y - s - 1, x + s * 3 + 3, y + 3, ink);
                f.rect(x + s * 3, y - s, x + s * 3 + 2, y + 2, c);
            }
        }
    }

    static final float PLATE_POP = 0.45f, PLATE_FLY = 0.75f;
    private int nextSlot;
    private final float[] at3 = new float[3];

    /** A plate over the frame: so wide either side of (x, y), squeezed to flip across, its sign down the middle. */
    // the hunt's five stars in the corner: where the first stands, how far apart, how big; how long
    // one swells as its plate lands; how each leans, a little, as if drawn by hand
    static final int STAR_X = 14, STAR_STEP = 15;
    static final float STAR_R = 6.6f, STAR_POP = 0.35f;
    static final float[] STAR_TILT = {-0.08f, 0.05f, -0.03f, 0.09f, -0.06f, 0.04f, -0.07f};
    // a lit star: its gold, the light on its upper side, the shade on its lower, its rim; an empty one's rim
    static final int STAR_GOLD = 0xFFF2C23C, STAR_LIGHT = 0xFFFFE586, STAR_SHADE = 0xFFC98B1A, STAR_RIM = 0xFF7A5210,
            STAR_EMPTY = 0xFFF1DFA6;

    /**
     * A five-pointed star at (x, y), so far to its points, leaning so: lit, gold, lighter at the top
     * and darker below, a dark rim; or empty, a pale rim only. A shadow under it in ink.
     */
    private static void star(Px f, float x, float y, float r, float tilt, boolean lit, int ink) {
        int x0 = (int) Math.floor(x - r - 2), x1 = (int) Math.ceil(x + r + 2), y0 = (int) Math.floor(y - r - 2), y1 = (int) Math.ceil(y + r + 2);
        int w = x1 - x0 + 1, hh = y1 - y0 + 1;
        boolean[] in = new boolean[w * hh], edge = new boolean[w * hh];
        for (int py = 0; py < hh; py++)
            for (int px = 0; px < w; px++) in[py * w + px] = inStar(x0 + px + 0.5f - x, y0 + py + 0.5f - y, r, tilt);
        for (int py = 0; py < hh; py++)
            for (int px = 0; px < w; px++)
                edge[py * w + px] = in[py * w + px] && (px == 0 || py == 0 || px == w - 1 || py == hh - 1 || !in[py * w + px - 1]
                        || !in[py * w + px + 1] || !in[(py - 1) * w + px] || !in[(py + 1) * w + px]);
        // the shadow first, a pixel down and to the right: of all of a lit one, of an empty one's rim
        for (int k = 0; k < w * hh; k++)
            if (lit ? in[k] : edge[k]) f.set(x0 + k % w + 1, y0 + k / w + 1, ink);
        for (int k = 0; k < w * hh; k++) {
            if (!in[k]) continue;
            int sx = x0 + k % w, sy = y0 + k / w;
            if (lit) {
                float v = (sy - (y - r)) / (2f * r);
                f.set(sx, sy, edge[k] ? STAR_RIM : v < 0.38f ? STAR_LIGHT : v > 0.72f ? STAR_SHADE : STAR_GOLD);
            } else if (edge[k]) f.set(sx, sy, STAR_EMPTY);
        }
    }

    /** Whether (dx, dy) from a star's middle is within it: ten corners, out to r and in to under half of it. */
    private static boolean inStar(float dx, float dy, float r, float tilt) {
        boolean inside = false;
        float px = 0, py = 0;
        for (int k = 0; k <= 10; k++) {
            double a = -Math.PI / 2 + tilt + k * Math.PI / 5;
            float rr = k % 2 == 0 ? r : r * 0.46f;
            float cx = (float) Math.cos(a) * rr, cy = (float) Math.sin(a) * rr;
            if (k > 0 && ((py > dy) != (cy > dy)) && dx < (cx - px) * (dy - py) / (cy - py) + px) inside = !inside;
            px = cx;
            py = cy;
        }
        return inside;
    }

    private static void plate(Px f, float x, float y, float half, float flip, int face, int sign, int ink) {
        float hw = half * flip, hh = half * 0.62f;
        int x0 = Math.round(x - hw), x1 = Math.round(x + hw), y0 = Math.round(y - hh), y1 = Math.round(y + hh);
        f.rect(x0 - 1, y0 - 1, x1 + 1, y1 + 1, ink);
        f.rect(x0, y0, x1, y1, face);
        int sw = Math.max(1, Math.round(hw * 0.2f));
        f.rect(Math.round(x) - sw, y0 + 1, Math.round(x) + sw, y1 - 1, sign);
    }

    private static void shadowed(Px f, String s, int x, int y, int scale, int color, int shadow) {
        PixelFont.draw(f, s, x + 1, y + 1, scale, shadow);
        PixelFont.draw(f, s, x, y, scale, color);
    }

    /** Seconds as minutes and seconds, m:ss. */
    /** Seconds as minutes and seconds (the screen's words). */
    static String clockOf(float seconds) {
        return clock(seconds);
    }

    private static String clock(float seconds) {
        int s = (int) seconds;
        return (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60);
    }

    /** A frame indoors: the place and her in it, the eye behind her or held across the hall; over it, the mission's marks. */
    private void drawIndoors(DrawList d) {
        Runner r = runner;
        machine.draw();
        indoors.light(d);
        if (indoors.dark) torchLight(d);
        if (indoors.museum) MuseumHall.light(d, indoors);
        boolean inHome = indoors.home;
        if (inHome) {
            // home stands in the town: the light from overhead over a wider ground, the town through
            // its windows as far off as it goes, nothing of the room's dark round its lamps
            d.sun(0.12f, 1f, 0.18f, indoors.wx(0f, indoors.deep * 0.5f), Indoors.FLOOR + 1.6f, indoors.wz(0f, indoors.deep * 0.5f), 48f, 48f, 4.6f);
            d.fogStart = 40f;
            d.fogScale = 260f;
            d.spot[3] = 2000f;
        }
        java.util.Arrays.fill(d.flat, 0);
        if (flatPx == null || flatPx.a != d.flat) flatPx = new Px(d.w, d.h, d.flat);
        Px f = flatPx;
        d.hudRows = 0;
        if (dispatch != null) {
            // the room in her head, or the eye on its way there
            dispatch.sceneAt = sceneView();
            dispatch.eye(r, eyeNow);
            d.camera(eyeNow[0], eyeNow[1], eyeNow[2], eyeNow[3], eyeNow[4], dispatch.focal(W * 1.25f, W), 0.03f, 80f);
        }
        // the set showing the night at LAB: the hall, nothing of home
        boolean scene = dispatch != null && dispatch.inScene() && hallScene;
        // (with the dispatcher on, the eye is his, set above; else the lift's shot, or behind her)
        if (scene) setDrawn(d);
        else if (dispatch != null) {
        } else if (standEye != null) camIn(d, standEye, W * 1.2f, inHome);
        else if (chuteOn()) {
            Arcade.eye(indoors, eyeNow);
            camIn(d, eyeNow, W * 1.2f, false);
        } else if (invite != null) {
            invite.eye(indoors, eyeNow);
            camIn(d, eyeNow, W * invite.lens(), false);
        } else if (dartsOn()) {
            camIn(d, eyeNow, darts.eye(indoors, eyeNow, W, h), false);
        } else if (rinkOn()) {
            float focal = Rink.eye(eyeNow, W);
            camIn(d, eyeNow, focal, false);
            rinkNow().saw(d);
        } else if (indoors.shot(eyeNow)) camIn(d, eyeNow, W * 1.25f, inHome);
        else {
            eyeHere[0] = r.eyeX;
            eyeHere[1] = r.eyeY;
            eyeHere[2] = r.eyeZ;
            eyeHere[3] = r.eyeYaw;
            eyeHere[4] = r.eyePitch;
            camIn(d, eyeHere, W * 1.2f, inHome);
        }
        // in home, the town round it, seen through its windows and its doors
        if (inHome && !scene && dispatch == null) {
            float ex = (float) Math.sin(camAt[3]), ez = (float) Math.cos(camAt[3]);
            city.draw(d, camAt[0], camAt[2], ex, ez);
            cars.draw(d, camAt[0], camAt[2], ex, ez);
            Crossings.lamps(d, camAt[0], camAt[2], ex, ez);
            duty.draw(d, camAt[0], camAt[2], ex, ez, time, null);
            walkers.draw(d, camAt[0], camAt[2], ex, ez);
            pets.draw(d, camAt[0], camAt[2], ex, ez, walkers);
        }
        // in home's bathroom, with the eye there too: behind the mirror the room turned about, and
        // she in it; else a plain wall's back over the mirror's hole
        boolean mirror = inHome && !scene && dispatch == null && Rooms.inBath(indoors, camAt[0], camAt[2]);
        if (inHome) d.append(mirror ? indoors.mirrored : indoors.cover);
        if (!scene) {
        // the room, unless the eye has gone back into her head past its walls (she sits against one)
        if (dispatch == null || indoors.holds(eyeNow[0], eyeNow[2])) {
            indoors.draw(d);
            Concert on = concert != null ? concert : stayed;
            if (indoors.concert && on != null) on.draw(d, indoors);
            if (indoors.arcade) (arcade != null ? arcade : arcadeOpen).draw(d, indoors, time);
            if (indoors.rink && rinkNow() != null) rinkNow().draw(d, time, rinkNow().playing());
            if (indoors.store && darts != null) darts.draw(d, indoors);
            if (indoors.townHall) {
                // the hall's people; the red folder lies on the little table till she takes it up,
                // and the one she brings is laid there; never in the people's hands
                Rooms.townHallFolk(d, indoors, time, false, !sofiaUp && invite == null, handsAt);
                if (table != null) table.draw(d, indoors, false);
                if (table != null && sofiaUp) table.other(d, indoors, false);
                if (invite != null) invite.draw(d, indoors, time);
                float face = indoors.heading(indoors.side, 0f) + (float) Math.PI;
                if (archive != null && archive.waiting()) Archive.folderFlat(d, handsAt[0], handsAt[1], handsAt[2], face);
                else if (folder != null && folder.passing() >= 0f) {
                    // the folder found on the roofs: held out in her hand, then, from the next
                    // angle, lying on the table
                    if (folder.passing() < HAND_CUT) heldOut(d, r);
                    else Archive.folderFlat(d, handsAt[0], handsAt[1], handsAt[2], face);
                }
                else if (folder != null && folder.delivered()) Archive.folderFlat(d, handsAt[0], handsAt[1], handsAt[2], face);
                else if (archive != null && archive.giving() >= 0f) {
                    if (archive.giving() < HAND_CUT) Archive.folderFlat(d, handsAt[0], handsAt[1], handsAt[2], face);
                    else heldOut(d, r);
                }
            }
        }
        // the archive: its clerks, and the folders laid on the counter before the one on duty
        if (indoors.archive) {
            Rooms.archiveFolk(d, indoors, time, archive != null && archive.dutyUp(), table == null, handsAt);
            if (table != null) {
                table.draw(d, indoors, false);
                table.other(d, indoors, false);
            }
            float pass = archive != null ? archive.passing() : -1f;
            if (pass >= 0f) {
                float face = indoors.heading(0f, -1f) + (float) Math.PI;
                // in her hand, then, cut to, on the counter
                if (pass >= HAND_CUT) Archive.folderFlat(d, handsAt[0], handsAt[1], handsAt[2], face);
                else heldOut(d, r);
            }
        }
        // the switch in the secret hall: down once the island is shut, going down as she throws it
        if (indoors.timeRoom && beamT >= 0f) beam(d);
        if (indoors.secret) Rooms.lever(d, indoors, Island.shut ? 1f : leverAt >= 0f ? Math.min(1f, leverAt / LEVER_S) : 0f);
        // the museum's hall: the heat in its floor, the smoke, the painting; the cube she came out of
        if (indoors.museum) {
            Smoulder m = museum != null ? museum : spare;
            m.hall.draw(d, indoors, indoors.u(r.x, r.z), indoors.v(r.x, r.z), time, m.taken());
            // (not right by the eye)
            if (Math.hypot(indoors.u(d.eye[0], d.eye[2]) - MuseumHall.GEM_U, indoors.v(d.eye[0], d.eye[2]) - MuseumHall.GEM_V) > 2.6f)
                gem(d, indoors.wx(MuseumHall.GEM_U, MuseumHall.GEM_V), Indoors.FLOOR + CUBE_UP, indoors.wz(MuseumHall.GEM_U, MuseumHall.GEM_V), JUMP_MUSEUM,
                    jumpCube == JUMP_MUSEUM ? Math.max(0f, 1f - (time - jumpAt) / 1.2f) : 0f);
        }
        if (indoors.oldFlat && !stairOpen()) Winder.chain(indoors, d);
        // the old flat: the brum who lives there, on the sofa, looking at the room
        if (indoors.oldFlat) {
            indoors.seat(lodger);
            float yaw = indoors.seatHeading() + (float) Math.PI, ly = lodger[1] - Runner.SEAT_DROP;
            Frida.green = true;
            Frida.draw(d, lodger[0], ly, lodger[2], yaw, Runner.SIZE, Frida.READ, time + LODGER_LATE);
            Frida.green = false;
            // the book he reads, open in his hands
            Frida.book(lodger[0], ly, lodger[2], yaw, Runner.SIZE, time + LODGER_LATE, bookAt);
            Book.held(d, bookAt[0], bookAt[1], bookAt[2], yaw);
        }
        // the collider hall: its ring, the hole and its jet, the chargers
        if (indoors.collider) Collider.live(d, Indoors.FLOOR, time, cherry, false, indoors.shiftBack);
        if (indoors.collider && cherry != null && cherry.step == Cherry.MEND) cherry.volley.draw(d, Indoors.FLOOR, time);
        if (indoors.lobby && (dispatch == null || indoors.holds(eyeNow[0], eyeNow[2]))) {
            // the lobby's brums; the box in the counter's hands while it is for her, then on its
            // way from them to hers, up a little on the way
            boolean forHer = lab != null && lab.step <= Lab.HAND;
            LabTop.lobby(d, indoors, time, forHer && lab.giving() < HAND_CUT, handsAt);
            float face = LabTop.clerkYaw(indoors);
            // in the counter's hands, then, cut to, in hers
            if (forHer && lab.giving() < HAND_CUT) LabTop.box(d, handsAt[0], handsAt[1], handsAt[2], face, 0f);
            else if (forHer && lab.giving() < 1f) {
                r.bone("hand_l", handTo);
                LabTop.box(d, handTo[0], handTo[1] - LabTop.BOX_Y - 0.03f, handTo[2], r.heading, 0f);
            }
        }
        if (!r.hidden && !inChair() && (dispatch == null || dispatch.showsHer())) {
            // heated by the jet: her face like coal
            boolean glows = cherry != null && cherry.heat > 0.3f && !Frida.hot;
            if (glows) Frida.hot = true;
            r.draw(d);
            if (glows) Frida.hot = false;
            toss.draw(d, r);
            kit.draw(d, r);
            if (mirror) {
                // and in the mirror: she as the glass shows her, turned about its plane
                Rooms.reflected(indoors, r.x, r.z, mirrorAt);
                float ox = r.x, oz = r.z, oh = r.heading;
                r.x = mirrorAt[0];
                r.z = mirrorAt[1];
                r.heading = mirrorHeading(oh);
                r.draw(d);
                toss.draw(d, r);
            kit.draw(d, r);
                r.x = ox;
                r.z = oz;
                r.heading = oh;
            }
            if (archive != null && archive.carrying()) archive.carried(d, r);
            if (folder != null && folder.carried()) folder.inHand(d, r);
            if (indoors.museum && museum != null) {
                museum.hall.worn(d, r);
                if (museum.taken() >= 1f) MuseumHall.carried(d, r);
            }
            if (lab != null && lab.carrying()) {
                r.bone("hand_l", handTo);
                LabTop.box(d, handTo[0], handTo[1] - LabTop.BOX_Y - 0.03f, handTo[2], r.heading, 0f);
            }
        }

        }
        if (dispatch != null) dispatch.draw(d, f, h);
        else if (dartsOn()) {
            // at the line: the match over the frame, nothing of the job's
        } else if (free) freeFlat(d, f);
        else if (concert != null) concertFlat(d, f);
        else if (arcade != null) arcadeFlat(d, f);
        else if (rink != null) rinkFlat(d, f);
        else if (archive != null) archiveFlat(d, f);
        else if (mend != null) mendFlat(d, f);
        else if (port != null) portFlat(d, f);
        else if (lab != null) labFlat(d, f);
        else if (herd != null) herdFlat(d, f);
        else if (cherry != null) cherryFlat(d, f);
        else if (fault != null) faultFlat(d, f);
        else if (museum != null) museumFlat(d, f);
        else if (tow != null) towFlat(d, f);
        else if (puppy != null) puppyFlat(d, f);
        else if (rescue != null) rescueFlat(d, f);
        else if (delivery != null) deliveryFlat(d, f);
        else if (folder != null) folderFlat(d, f);
        else chaseFlat(d, f);
        beatsFlat(f);
        speedFlat(f);
        hearts.draw(f, W, h, free && dispatch == null);
        // asked up to the dominoes: the word, the way past it
        if (dispatch == null && invite != null) {
            if (invite.speaks()) caption(f, "dominoes.ask");
            Rink.skipKey(f, W);
        }
        // at the warehouse's line: the match's score, her sight, the way past it
        if (dispatch == null && dartsOn()) {
            String end = darts.winner == Darts.HER ? "darts.won" : darts.winner == Darts.ANNA ? "darts.lost" : "darts.drawn";
            darts.flat(f, W, h, indoors, Lang.lines("darts.her", 0, null)[0], Lang.lines("darts.anna", 0, null)[0],
                    String.join("|", Lang.lines("darts.how", 0, null)), Lang.lines(end, 0, null)[0],
                    Lang.lines("darts.trial", 0, null)[0], Lang.lines("darts.what", 0, null));
            Rink.skipKey(f, W);
        }
        // on the ice: the score at the top, the key off it in the corner
        if (dispatch == null && rinkOn()) {
            rinkNow().score(f, W);
            Rink.key(f, h);
            if (rink != null) Rink.skipKey(f, W);
        }
        if (dispatch == null) {
            sofaSign(d);
            bookSign(d);
            roomSign(d);
            tableSign(d);
            buttons(d);
        }
        // the arcade's machine played: the whole frame its, over everything of the game's own
        if (machine.on() && indoors.arcade && dispatch == null) {
            d.badgeN = 0;
            machine.flat(d, f, W, h, time, waiting != null ? Lang.lines("machine.done", 0, null)[0] : null);
        }
        if (dispatch == null && paused) pauseFlat(f);
        swapFlat(f);
        nightFlat(f);
        panelFlat(d, f);
        storyFlat(d, f);
        bookFlat(d, f);
        cornerFlat(f);
        // the white of the hall's flash, going off
        if (indoors.collider && whiteOut > 0f) Opening.wash(f, whiteOut / WHITE_OUT);
        meter(f);
        if (trials != null) {
            // nothing of the game's buttons and signs over the trials' screen
            d.badgeN = 0;
            trials.draw(f, Dispatch.font(host));
        }
    }

    private final float[] eyeHere = new float[5], camAt = new float[5], mirrorAt = new float[2];

    /** A heading as the mirror shows it: turned about its plane (across in the room's frame). */
    private float mirrorHeading(float h) {
        // the frame's across in the town's terms; turning about the plane across it flips that part
        float ax = indoors.wx(1f, 0f) - indoors.wx(0f, 0f), az = indoors.wz(1f, 0f) - indoors.wz(0f, 0f);
        float hx = (float) Math.sin(h), hz = (float) Math.cos(h), along = hx * ax + hz * az;
        return (float) Math.atan2(hx - 2f * along * ax, hz - 2f * along * az);
    }

    /** The eye in a room (in home, far enough to see the town through its windows), kept as camAt. */
    private void camIn(DrawList d, float[] e, float focal, boolean wide) {
        System.arraycopy(e, 0, camAt, 0, 5);
        d.camera(e[0], e[1], e[2], e[3], e[4], focal, wide ? 0.05f : 0.03f, wide ? 600f : 80f);
    }

    /** While the engine is young: how long a frame takes, in milliseconds, and how finely it is drawn. */
    private void meter(Px f) {
        if (frameMs <= 0f) return;
        int qs = Math.round(drawScale * 100f);
        String m = Math.round(frameMs) + " " + (qs / 100) + "." + (qs % 100 < 10 ? "0" : "") + (qs % 100);
        PixelFont.draw(f, m, 3, h - 10, 1, 0x88FFFFFF);
    }

    static final float WHITE_OUT = 0.35f;
    private final float[] eyeNow = new float[5];

    void draw(DrawList d) {
        d.begin(W, h);
        d.time = time;
        if (standPortrait != null) {
            // the desktop stand: her alone, for the icon
            java.util.Arrays.fill(d.flat, 0);
            d.hudRows = 0;
            new Opening(host, city).portrait(d, standPortrait[6], standPortrait);
            return;
        }
        if (opening != null) {
            java.util.Arrays.fill(d.flat, 0);
            if (flatPx == null || flatPx.a != d.flat) flatPx = new Px(d.w, d.h, d.flat);
            d.hudRows = 0;
            opening.draw(d, flatPx, h);
            return;
        }
        if (tableOn && dispatch == null) {
            drawTable(d);
            return;
        }
        Runner r = runner;
        if (indoors != null) {
            drawIndoors(d);
            return;
        }
        d.fogStart = 8f;
        d.fogScale = 150f;
        // the leap: the night air cleared, the moon full bright behind her
        if (leapK > 0.01f) d.fogStart += LEAP_CLEAR * leapK;
        tunnelDark(d);
        // the sun's depth map laid round the ground she is heading into
        float fx = (float) Math.sin(r.heading), fz = (float) Math.cos(r.heading);
        Daylight.light(d, hour);
        // the town is open on every side: the sun higher than over the old street, from the left
        // and behind, so a street running away from it is lit down its length
        double e = Math.toRadians(40), t = Math.toRadians(-140);
        // in the true light it stands where the hour has it, its shadows as long as they come
        // (the room in her head keeps the light it was drawn for: a cut each way)
        if (dispatch != null) d.outdoors = false;
        if (Daylight.trueLight && d.outdoors) d.sun(d.sun[0], d.sun[1], d.sun[2], r.x + fx * 30f, 6f, r.z + fz * 30f, 120f, 60f, 260f);
        else d.sun((float) (Math.cos(e) * Math.sin(t)), (float) Math.sin(e), (float) (Math.cos(e) * Math.cos(t)),
                r.x + fx * 30f, 6f, r.z + fz * 30f, 110f, 70f, 170f);
        java.util.Arrays.fill(d.flat, 0);
        if (flatPx == null || flatPx.a != d.flat) flatPx = new Px(d.w, d.h, d.flat);
        Px f = flatPx;
        d.hudRows = 0;
        violetSky(f);
        // the eye: behind her, or in the room in her head, or on its way between
        float eyeX = r.eyeX, eyeY = r.eyeY, eyeZ = r.eyeZ, eyeYaw = r.eyeYaw, eyePitch = r.eyePitch;
        if (dispatch != null) {
            dispatch.sceneAt = sceneView();
            dispatch.eye(r, eyeNow);
            eyeX = eyeNow[0];
            eyeY = eyeNow[1];
            eyeZ = eyeNow[2];
            eyeYaw = eyeNow[3];
            eyePitch = eyeNow[4];
        }
        // the drive up or down the mountain: the eye over it
        if (roadT >= 0f && driving != null) {
            roadEye(r);
            eyeX = roadEye[0];
            eyeY = roadEye[1];
            eyeZ = roadEye[2];
            eyeYaw = roadEye[3];
            eyePitch = roadEye[4];
        }
        // the crates coming down onto the bed, or going up off it: the eye on high
        if (show != null) {
            showEye();
            eyeX = showEye[0];
            eyeY = showEye[1];
            eyeZ = showEye[2];
            eyeYaw = showEye[3];
            eyePitch = showEye[4];
        }
        // the charge at the heap: the eye up over the pass, or close on the charge, eased in and out
        if (rescue != null && blastW > 0f) {
            blastEyeAt();
            float k = blastW * blastW * (3f - 2f * blastW);
            eyeX += (blastEye[0] - eyeX) * k;
            eyeY += (blastEye[1] - eyeY) * k;
            eyeZ += (blastEye[2] - eyeZ) * k;
            eyeYaw += turnTo(eyeYaw, blastEye[3]) * k;
            eyePitch += (blastEye[4] - eyePitch) * k;
        }
        // at the wheel, from her own eyes
        boolean seat = fromSeat();
        // (the feast being shown: the eye out of the cab, the cab not drawn round it)
        boolean cab = (seat || Cockpit.ON && driving != null && driving.truck() && roadInCab()) && feastT < 0f;
        if (seat) {
            cockpit.place(driving);
            eyeX = cockpit.eye[0];
            eyeY = cockpit.eye[1];
            eyeZ = cockpit.eye[2];
            eyeYaw = cockpit.eye[3];
            eyePitch = cockpit.eye[4];
        } else if (driving == null) cockpit.reset();
        Pickup.inside = cab ? driving : null;
        // shaken by a blast
        if (shake > 0f) {
            float a = shake * shake * SHAKE_FAR;
            eyeX += a * (float) Math.sin(time * SHAKE_FAST);
            eyeY += a * (float) Math.sin(time * SHAKE_FAST * 1.37f + 1f);
            eyeZ += a * (float) Math.sin(time * SHAKE_FAST * 0.83f + 2f);
            eyePitch += a * 0.03f * (float) Math.sin(time * SHAKE_FAST * 1.11f);
        }
        // up or down the round building's shaft on its platform: the eye in the shaft with her, at
        // its corner a few metres over the deck, looking across at her
        if (liftEye(liftLook)) {
            eyeX = liftLook[0];
            eyeY = liftLook[1];
            eyeZ = liftLook[2];
            eyeYaw = liftLook[3];
            eyePitch = liftLook[4];
        }
        // the village's feast shown: the eye once round the square, eased away from her and back
        if (feastT >= 0f) {
            Feast.eye(feastT, feastA0, feastEye);
            float u = Math.min(1f, Math.min(feastT, Feast.ORBIT_S - feastT) / Feast.EASE), k = u * u * (3f - 2f * u);
            eyeX += (feastEye[0] - eyeX) * k;
            eyeY += (feastEye[1] - eyeY) * k;
            eyeZ += (feastEye[2] - eyeZ) * k;
            eyeYaw += turnTo(eyeYaw, feastEye[3]) * k;
            eyePitch += (feastEye[4] - eyePitch) * k;
        }
        // running in at the lighthouse's door: the eye held where it was, on the door
        if (towerIn >= 0f) {
            eyeX = towerEye[0];
            eyeY = towerEye[1];
            eyeZ = towerEye[2];
            eyeYaw = towerEye[3];
            eyePitch = towerEye[4];
        }
        // the leap in the drive test: the eye aside, across the courtyard, the moon behind her
        if (leapK > 0.01f) {
            float k = leapK * leapK * (3f - 2f * leapK);
            eyeX += (Course.LEAP_EYE_X - eyeX) * k;
            eyeY += (Course.LEAP_EYE_Y - eyeY) * k;
            eyeZ += (Course.LEAP_EYE_Z - eyeZ) * k;
            float turn = Course.LEAP_EYE_YAW - eyeYaw;
            while (turn > Math.PI) turn -= 2f * (float) Math.PI;
            while (turn < -Math.PI) turn += 2f * (float) Math.PI;
            eyeYaw += turn * k;
            eyePitch += (Course.LEAP_EYE_PITCH - eyePitch) * k;
        }
        // the desktop stand's own eye, put where a shot wants it
        if (standEye != null) {
            eyeX = standEye[0];
            eyeY = standEye[1];
            eyeZ = standEye[2];
            eyeYaw = standEye[3];
            eyePitch = standEye[4];
        }
        // at the crane, a long lens from far off: the field nearly as drawn on a plan, the stacks' sides showing
        float focal = craning && dispatch == null ? W * CRANE_LENS : seat ? W * Cockpit.LENS : W * 1.6f;
        if (standLens > 0f) focal = W * standLens;
        // the leap: a longer lens, her and the moon brought close
        if (leapK > 0.01f) focal += (W * Course.LEAP_LENS - focal) * leapK * leapK * (3f - 2f * leapK);
        // the drive's scene: her lens in the cab, the wider one out of it, eased between
        if (Cockpit.ON && roadT >= 0f && driving != null && driving.truck()) focal = W * (Cockpit.LENS + (1.6f - Cockpit.LENS) * roadW);
        // far enough for the mountain over the town
        eyeShot[0] = eyeX; eyeShot[1] = eyeY; eyeShot[2] = eyeZ; eyeShot[3] = eyeYaw; eyeShot[4] = eyePitch;
        // round the club's loop: the eye eased in behind her on the ring's inside, up with her
        boolean looping = driving != null && driving.scooter && loopRound >= 0f && standEye == null;
        float loopK = 0f, cp0 = (float) Math.cos(eyePitch);
        float f0x = (float) Math.sin(eyeYaw) * cp0, f0y = (float) Math.sin(eyePitch), f0z = (float) Math.cos(eyeYaw) * cp0;
        if (looping) {
            loopEye(loopEyeAt);
            float edge = Math.min(loopRound, 2f * (float) Math.PI - loopRound), lt = Math.min(1f, edge / 0.7f);
            loopK = lt * lt * (3f - 2f * lt);
            eyeX += (loopEyeAt[0] - eyeX) * loopK;
            eyeY += (loopEyeAt[1] - eyeY) * loopK;
            eyeZ += (loopEyeAt[2] - eyeZ) * loopK;
        }
        // far enough to see the volcano in the island's north from the town's shore
        d.camera(eyeX, eyeY, eyeZ, eyeYaw, eyePitch, dispatch != null ? dispatch.focal(W * 1.6f, W) : focal, 0.05f, FAR);
        if (looping) {
            float al = (float) Math.sqrt(loopEyeAt[3] * loopEyeAt[3] + loopEyeAt[4] * loopEyeAt[4] + loopEyeAt[5] * loopEyeAt[5]);
            float lfx = f0x + (loopEyeAt[3] / al - f0x) * loopK, lfy = f0y + (loopEyeAt[4] / al - f0y) * loopK, lfz = f0z + (loopEyeAt[5] / al - f0z) * loopK;
            float ux = loopEyeAt[6] * loopK, uy = 1f + (loopEyeAt[7] - 1f) * loopK, uz = 0f;
            if (ux * ux + uy * uy < 0.01f) uy = 0.1f;
            d.cameraLook(eyeX, eyeY, eyeZ, lfx, lfy, lfz, ux, uy, uz, focal, 0.05f, FAR);
            // what is drawn is chosen by where the eye looks across the ground
            if (lfx * lfx + lfz * lfz > 0.04f) eyeYaw = (float) Math.atan2(lfx, lfz);
        }
        fliers.strokes(d);
        float ex = (float) Math.sin(eyeYaw), ez = (float) Math.cos(eyeYaw);
        city.draw(d, eyeX, eyeZ, ex, ez);
        violet(d);
        // home: its rooms are its walls
        if (nearHome(eyeX, eyeZ)) {
            homeRoom().draw(d);
            d.append(homeRoom().cover);
        }
        Mountain.cabins(d, time);
        LabTop.deck(d, time, eyeX, eyeZ);
        labDrawn(d, r);
        Island.yachts(d, time);
        Island.bridge(d);
        // the way the pickup went on the drive, lit
        if (roadT >= 0f && driving != null) {
            float ru = Math.min(1f, roadT / ROAD_S), re = ru * ru * (3f - 2f * ru), len = Mountain.wayLength();
            if (roadUp) Mountain.wayLit(d, 0f, re * len);
            else Mountain.wayLit(d, (1f - re) * len, len);
        }
        Island.kept(d, time, eyeX, eyeZ);
        scars.draw(d, city, eyeX, eyeZ);
        if (museum != null) museum.draw(d, city, eyeX, eyeZ, time);
        // the set showing the night at LAB: its hall, deep in the mountain
        if (dispatch != null && dispatch.inScene() && hallScene) setDrawn(d);
        if (lab != null) lab.draw(d, time, eyeX, eyeZ);
        if (herd != null) herd.draw(d, time, eyeX, eyeZ);
        if (onGallery()) glideWay(d);
        cars.draw(d, eyeX, eyeZ, ex, ez);
        crew.draw(d, time, eyeX, eyeZ, ex, ez);
        Crossings.lamps(d, eyeX, eyeZ, ex, ez);
        felled.draw(d, eyeX, eyeZ, ex, ez);
        villagers.draw(d, city, eyeX, eyeZ);
        if (table != null && tableKind == MATES && indoors == null) {
            table.draw(d, null, false);
            table.other(d, null, false);
        }
        Brumville.draw(d, city, eyeX, eyeZ, time);
        if (rescue != null) {
            rescue.draw(d, r, eyeX, eyeZ);
        } else if (debris != null) debris.draw(d, r, eyeX, eyeZ);
        if (tow != null) tow.draw(d, time);
        if (arrival != null) arrival.draw(d, time, city);
        // what the beds of the pickups near her hold
        if (duty != null) for (Pickup p : duty.all) {
            float dx = p.x - runner.x, dz = p.z - runner.z;
            if (p.truck() && dx * dx + dz * dz < 45f * 45f) kit.inBed(d, p, rescue != null && rescue.wanting());
        }
        shore.draw(d, city, eyeX, eyeZ, time);
        if (indoors == null) Terrace.people(d, eyeX, eyeZ, time);
        if (archive != null) archive.draw(d, r);
        else if (mend != null) mend.draw(d, r, time);
        else if (parked != null) Archive.drawCopter(d, parked, parked.broken ? Archive.OUTSIDE : Archive.NOBODY);
        quay.draw(d, craning);
        if (towed != null) {
            // the brum's pickup left at the workshop, till she is well away from it
            float tx = towed.stuck.x - r.x, tz = towed.stuck.z - r.z;
            if (tx * tx + tz * tz > 150f * 150f) towed = null;
            else towed.draw(d, time);
        }
        if (puppy != null) {
            if (puppy.entering()) clinicDoors(d);
            puppy.draw(d, r, driving);
            // the crowd at the water's edge, as long as the job goes on
            if (!puppy.over()) {
                if (crowd == null) crowd = new Crowd(city, Puppy.AT_X, Puppy.AT_X, Puppy.AT_Z);
                crowd.draw(d, eyeX, eyeZ);
            }
        }
        // in her head, the pickup she sits in is not seen (its lamp would be in the room)
        duty.draw(d, eyeX, eyeZ, ex, ez, time, dispatch != null && !dispatch.showsHer() ? driving : null);
        Course.draw(d, city);
        Feast.draw(d, time, eyeX, eyeZ);
        if (testing) {
            // the club's scooter waiting for her lit from within; the fireflies along the way ahead
            Pickup sc = duty.scooter();
            if (sc != null && sc != driving && Math.hypot(sc.x - eyeX, sc.z - eyeZ) < 150f) Course.glow(d, sc, time, glowAt);
            float hx = driving != null ? driving.x : runner.x, hz = driving != null ? driving.z : runner.z;
            Course.flies(d, time, testGate, hx, hz);
            ropes(d);
        }
        Tower.draw(d, time, eyeX, eyeZ);
        lobby.draw(d, eyeX, eyeZ);
        // the round building's foyer lit by its lamps
        if (Math.abs(eyeX - Tower.CX) < 400f && Math.abs(eyeZ - Tower.CZ) < 400f) {
            d.hall[0] = Tower.CX;
            d.hall[1] = Tower.CZ;
            d.hall[2] = Tower.R - 0.25f;
            d.hall[3] = Tower.FOYER_H;
        }
        if (driving != null && glideS >= 0f) Tower.canopy(d, driving.x, driving.y, driving.z, driving.heading, Math.min(1f, glideT / Tower.CANOPY_S));
        if (Club.near(eyeX, eyeZ, 400f)) clubLive(d);
        // the club's two riding it with her
        if (testing) companions.draw(d, eyeX, eyeZ, time);
        if (Trail.near(eyeX, eyeZ, 300f)) {
            // the lights before the kicker: green for her when her speed will carry her over the water
            Pickup tp = driving != null && driving.scooter ? driving : null;
            boolean coming = tp != null && Math.abs(tp.x - Trail.JUMP_X) < 6f && tp.z > Trail.KICK_FOOT && tp.z < Trail.KICK_FOOT + Trail.LIGHTS_BEFORE + 40f
                    && Math.cos(tp.heading) < -0.6f;
            Trail.lights(d, city, tp != null ? tp.speed : 0f, coming);
        }
        cubes(d);
        if (leapK > 0.01f) Course.moon(d, leapK);
        walkers.draw(d, eyeX, eyeZ, ex, ez);
        pets.draw(d, eyeX, eyeZ, ex, ez, walkers);
        if (cab) Cockpit.draw(d, driving);
        else if ((dispatch == null || dispatch.showsHer()) && !r.hidden) {
            // round the loop, turned with her scooter
            if (driving != null && driving.tilt != 0f) {
                driving.tiltTurn(loopTurn);
                Frida.tilt = loopTurn;
                Frida.tiltAt[0] = driving.x;
                Frida.tiltAt[1] = driving.y;
                Frida.tiltAt[2] = driving.z;
            }
            r.draw(d);
            Frida.tilt = null;
            toss.draw(d, r);
            kit.draw(d, r);
        }
        if (folder != null) folder.draw(d, r);
        // the one nearest that still burns gives off light and glow; the others only burn
        Chase lit = null;
        Chase[] brums = brums();
        for (Chase g : brums) if (g.burning() && (lit == null || g.apart < lit.apart)) lit = g;
        for (Chase g : brums) {
            float gx = g.x - eyeX, gz = g.z - eyeZ;
            if (gx * ex + gz * ez < -6f || gx * gx + gz * gz > 200f * 200f) continue;
            g.draw(d, g == lit);
        }
        if (dispatch != null) dispatch.draw(d, f, h);
        else if (craning) craneFlat(d, f);
        else if (free) freeFlat(d, f);
        else if (concert != null) concertFlat(d, f);
        else if (arcade != null) arcadeFlat(d, f);
        else if (rink != null) rinkFlat(d, f);
        else if (archive != null) archiveFlat(d, f);
        else if (mend != null) mendFlat(d, f);
        else if (port != null) portFlat(d, f);
        else if (lab != null) labFlat(d, f);
        else if (herd != null) herdFlat(d, f);
        else if (cherry != null) cherryFlat(d, f);
        else if (fault != null) faultFlat(d, f);
        else if (museum != null) museumFlat(d, f);
        else if (tow != null) towFlat(d, f);
        else if (puppy != null) puppyFlat(d, f);
        else if (rescue != null) rescueFlat(d, f);
        else if (delivery != null) deliveryFlat(d, f);
        else if (folder != null) folderFlat(d, f);
        else chaseFlat(d, f);
        beatsFlat(f);
        speedFlat(f);
        navFlat(f);
        hearts.draw(f, W, h, free && dispatch == null);
        if (dispatch == null) {
            if (driving == null) signs(d);
            buttons(d);
            if (!paused && piloting()) stickHints(f);
            if (paused && TWO_THUMBS_OFFERED) toggleFlat(f);
            if (paused) pauseFlat(f);
        }
        swapFlat(f);
        nightFlat(f);
        panelFlat(d, f);
        storyFlat(d, f);
        bookFlat(d, f);
        cornerFlat(f);
        // the white the opening ended on, going off
        if (whiteOut > 0f) Opening.wash(f, whiteOut / WHITE_OUT);
        meter(f);
        if (trials != null) {
            // nothing of the game's buttons and signs over the trials' screen
            d.badgeN = 0;
            trials.draw(f, Dispatch.font(host));
        }
    }
}
