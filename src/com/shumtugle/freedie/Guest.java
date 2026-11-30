package com.shumtugle.freedie;

/**
 * The game played as a guest inside another: its world on its own, its draw list filled each
 * frame for the other's renderer to show in a part of the screen (see GuestScreen); what it asks of
 * the phone passed on to the other's shell. Starts at the street, the opening left out.
 */
public final class Guest {
    /** What the game asks of the phone, as the game it is a guest in answers it. */
    public interface Shell {
        void sound(int id, float gain, float rate);

        void buzz(int ms);

        void saveInt(String key, int value);

        int loadInt(String key);

        byte[] asset(String name);
    }

    /** Frame pixels across, as the game draws. */
    public static final int W = World.W;
    // the game's own sounds, by their number, for a shell to match with its own
    public static final int WOOD = Synth.WOOD, STONE = Synth.STONE, GROUND = Synth.GROUND, WHOOSH = Synth.WHOOSH,
            THUNDER = Synth.THUNDER, CATCH = Synth.CATCH, TOCK = Synth.TOCK, GLASS = Synth.GLASS, SPLASH = Synth.SPLASH,
            PLASTIC = Synth.PLASTIC, CRASH = Synth.CRASH, ALARM = Synth.ALARM, POP = Synth.POP, RING = Synth.RING,
            DOOR = Synth.DOOR, CLANG = Synth.CLANG, SAND = Synth.SAND, RUBBER = Synth.RUBBER, LEATHER = Synth.LEATHER,
            LATCH = Synth.LATCH, MATTRESS = Synth.MATTRESS, TEAR = Synth.TEAR, ROLL = Synth.ROLL, TV_OFF = Synth.TV_OFF,
            CHIRP = Synth.CHIRP, HORN = Synth.HORN, WAIL = Synth.WAIL;
    public static final int DOWN = World.DOWN, MOVE = World.MOVE, UP = World.UP;

    private final World world;
    final DrawList list = new DrawList();
    private int frameH = 640;

    public Guest(final Shell shell) {
        world = new World(new World.Host() {
            @Override
            public void sound(int id, float gain, float rate) {
                shell.sound(id, gain, rate);
            }

            @Override
            public void buzz(int ms) {
                shell.buzz(ms);
            }

            @Override
            public void saveInt(String key, int value) {
                shell.saveInt(key, value);
            }

            @Override
            public int loadInt(String key) {
                return shell.loadInt(key);
            }

            @Override
            public byte[] asset(String name) {
                return shell.asset(name);
            }

            @Override
            public void journal(String name, String text) {
                // a guest writes no rounds down
            }
        });
        world.standIntro(false);
    }

    /** The frame the game draws into: W across, so many high (the part of the screen it is shown in, scaled). */
    public void resize(int high) {
        frameH = Math.max(1, high);
        world.resize(W, frameH);
    }

    public void touch(int type, float x, float y) {
        world.touch(type, x, y);
    }

    public void update(float dt) {
        world.update(dt);
    }

    /** The frame drawn into its list, for the renderer. */
    public void draw() {
        world.draw(list);
    }

    /** The level being played, from 0: the first one passed, 1. */
    public int level() {
        return world.level;
    }

    /** For the desktop stand: the last frame's list as text, for the game's own renderer there. */
    public String standJson() {
        return list.json();
    }

    /** For the desktop stand: the last frame's flat layer (ARGB), so wide and high. */
    public int[] standFlat() {
        return list.flat;
    }

    public int standW() {
        return list.w;
    }

    public int standH() {
        return list.h;
    }

    /** Whether the frame has been drawn yet. */
    public boolean drawn() {
        return list.w > 0;
    }
}
