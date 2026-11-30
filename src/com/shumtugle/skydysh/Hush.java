package com.shumtugle.skydysh;

/**
 * The game's sound with a switch on it: the host passed through, but while the sound is off no
 * sound is played, the music is stopped (and taken up again from its start when the sound comes
 * back), and the town's sounds are all at nothing. The switch is kept between games.
 */
final class Hush implements World.Host {
    static final String SAVE_OFF = "sound.off";

    private final World.Host host;
    private boolean off;
    /** The piece the game would be playing now, were the sound on; null for none. */
    private byte[] piece;
    /** Nothing of each of the town's sounds, as many as the game last asked for. */
    private float[] none;

    Hush(World.Host host) {
        this.host = host;
        off = host.loadInt(SAVE_OFF) == 1;
    }

    boolean off() {
        return off;
    }

    /** The sound off or on again, and kept so. */
    void set(boolean off) {
        if (off == this.off) return;
        this.off = off;
        host.saveInt(SAVE_OFF, off ? 1 : 0);
        host.music(off ? null : piece);
        if (off && none != null) host.ambience(none);
    }

    @Override
    public void sound(int id, float gain, float rate) {
        if (!off) host.sound(id, gain, rate);
    }

    @Override
    public void buzz(int ms) {
        host.buzz(ms);
    }

    @Override
    public void saveInt(String key, int value) {
        host.saveInt(key, value);
    }

    @Override
    public int loadInt(String key) {
        return host.loadInt(key);
    }

    @Override
    public byte[] asset(String name) {
        return host.asset(name);
    }

    @Override
    public String language() {
        return host.language();
    }

    @Override
    public void journal(String name, String text) {
        host.journal(name, text);
    }

    @Override
    public void music(byte[] midi) {
        piece = midi;
        if (!off) host.music(midi);
    }

    @Override
    public void ambience(float[] levels) {
        if (none == null || none.length != levels.length) none = new float[levels.length];
        host.ambience(off ? none : levels);
    }
}
