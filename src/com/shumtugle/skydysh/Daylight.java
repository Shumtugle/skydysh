package com.shumtugle.skydysh;

/**
 * The time of day on the street, which runs with the game: one long summer evening from the
 * first level to the last. At the start the sun is already low and the shadows long; as the
 * levels go by it sinks, the light grows warmer, the colours deeper and the contrast harder,
 * to a red sunset; then the sun is gone, an afterglow, the lamps and the windows come on, the
 * blue hour; and the last levels are played at night under the moon and the stars. On past
 * the night, the dawn: the moon down, the sun coming up in the east over a pink haze, the lamps
 * going out; the morning, the sun up in the east, a fresh blue sky; and noon, the sun high
 * in the south, the shadows short.
 *
 * Kept as a few moments, by the level's number, and eased between them; the world asks for
 * the light of the level being played.
 */
final class Daylight {
    private Daylight() {
    }

    /** The street is drawn in its true light (see Lux): the sun is then left where the hour has it. */
    static boolean trueLight;

    // the moments, by the number on the level's plate
    private static final float[] AT = {1f, 40f, 60f, 75f, 88f, 101f, 114f, 128f, 140f};
    // the sun (then the moon): height over the horizon and the turn from straight ahead, degrees; its strength
    private static final float[] ELEV = {24f, 16f, 7f, 1f, 28f, 38f, 3f, 20f, 58f};
    private static final float[] TURN = {-128f, -122f, -115f, -110f, 62f, 55f, 98f, 110f, 172f};
    private static final float[] LIGHT = {1f, 1f, 0.92f, 0f, 0.7f, 0.8f, 0.75f, 1f, 1f};
    // the light's colour
    private static final int[] SUN = {0xFFE8CE, 0xFFD39A, 0xFFA060, 0xFF8050, 0x9FB0D8, 0x9AAEE0, 0xFFB27A, 0xFFF0D8, 0xFFF8EC};
    private static final float[] SUN_K = {1.6f, 1.65f, 1.7f, 1.2f, 0.55f, 0.6f, 1.45f, 1.6f, 1.7f};
    // the sky: overhead, at the horizon, toward the sun; the haze
    private static final int[] TOP = {0x3E7E96, 0x3A6F8E, 0x34557E, 0x1E2E5C, 0x111E44, 0x070C22, 0x48689A, 0x4E8AB8, 0x3F86C6};
    private static final int[] HORIZON = {0xF2CFA4, 0xF4C79C, 0xF2AE82, 0xC47A78, 0x46507E, 0x1E2848, 0xF6C6A6, 0xDCE7EC, 0xD6E6F0};
    private static final int[] GLOW = {0xF4B88C, 0xF6A472, 0xF3854E, 0xD86A50, 0x5E5A86, 0x2C3058, 0xFFB58A, 0xF6E2C0, 0xF4EEDC};
    private static final int[] FOG = {0xEDD2B0, 0xEDC7A0, 0xE6AE8A, 0x8A6E86, 0x343E62, 0x161C34, 0xD9C0B6, 0xD6E0E4, 0xD8E2E8};
    // the light from the sky and from the ground
    private static final int[] AMB_SKY = {0x59637D, 0x5A6078, 0x5A5470, 0x4E4C76, 0x46527E, 0x3E4C7A, 0x5A6084, 0x66738E, 0x6C7C96};
    private static final int[] AMB_GROUND = {0x423830, 0x463628, 0x4A3226, 0x30262E, 0x1E1E2C, 0x161824, 0x3A3030, 0x44403A, 0x4A4640};
    // the grade: contrast, saturation, warmth
    private static final float[] CONTRAST = {1f, 1.07f, 1.14f, 1.06f, 1.04f, 1.08f, 1.04f, 1.02f, 1.03f};
    private static final float[] SATURATION = {1f, 1.1f, 1.24f, 1.08f, 0.92f, 0.82f, 1.05f, 1.02f, 1.04f};
    private static final float[] WARMTH = {0f, 0.35f, 0.75f, 0.35f, -0.15f, -0.3f, 0.3f, 0.05f, 0.02f};
    // the night: lamps and windows lit, stars out
    private static final float[] NIGHT = {0f, 0f, 0f, 0.3f, 0.85f, 1f, 0.35f, 0f, 0f};

    /** The light of the street for the level with this number on its plate. */
    static void light(DrawList d, float plate) {
        light(d, plate, -1f, 42f);
    }

    /** The same, the sun's depth map laid round (cx, cz) on the ground. */
    static void light(DrawList d, float plate, float cx, float cz) {
        int i = 0;
        while (i < AT.length - 2 && plate >= AT[i + 1]) i++;
        float u = Math.max(0f, Math.min(1f, (plate - AT[i]) / (AT[i + 1] - AT[i])));
        u = u * u * (3f - 2f * u);
        // the sun goes down on the left and the moon comes up on the right: they meet at nothing,
        // so the light turns round unseen
        float elev = lerp(ELEV, i, u), turn = lerp(TURN, i, u), k = lerp(LIGHT, i, u);
        if (i == 3) {
            // the sun has set: nothing but the afterglow, and then the moon rising
            elev = u < 0.5f ? ELEV[3] : ELEV[4];
            turn = u < 0.5f ? TURN[3] : TURN[4];
            k = u < 0.5f ? 0f : LIGHT[4] * (u - 0.5f) * 2f;
        }
        if (i == 5) {
            // the moon goes down on the right and the sun comes up in the east: the same, the other way
            elev = u < 0.5f ? ELEV[5] : ELEV[6];
            turn = u < 0.5f ? TURN[5] : TURN[6];
            k = u < 0.5f ? LIGHT[5] * (1f - 2f * u) : LIGHT[6] * (u - 0.5f) * 2f;
        }
        double e = Math.toRadians(elev), t = Math.toRadians(turn);
        float dx = (float) (Math.cos(e) * Math.sin(t)), dy = (float) Math.sin(e), dz = (float) (Math.cos(e) * Math.cos(t));
        d.sun(dx, dy, dz, cx, 4f, cz, 100f, 36f, 140f);
        float[] sc = new float[3];
        DrawList.rgb(sc, mix(SUN, i, u));
        float sk = lerp(SUN_K, i, u) * k;
        d.sunColor[0] = sc[0] * sk;
        d.sunColor[1] = sc[1] * sk;
        d.sunColor[2] = sc[2] * sk;
        DrawList.rgb(d.skyTop, mix(TOP, i, u));
        DrawList.rgb(d.skyHorizon, mix(HORIZON, i, u));
        DrawList.rgb(d.skyGlow, mix(GLOW, i, u));
        DrawList.rgb(d.fog, mix(FOG, i, u));
        DrawList.rgb(d.ambientSky, mix(AMB_SKY, i, u));
        DrawList.rgb(d.ambientGround, mix(AMB_GROUND, i, u));
        d.grade[0] = lerp(CONTRAST, i, u);
        d.grade[1] = lerp(SATURATION, i, u);
        d.grade[2] = lerp(WARMTH, i, u);
        d.night = lerp(NIGHT, i, u);
        d.outdoors = true;
    }

    private static float lerp(float[] a, int i, float u) {
        return a[i] + (a[i + 1] - a[i]) * u;
    }

    private static int mix(int[] a, int i, float u) {
        return Street.mix(a[i], a[i + 1], u);
    }
}
