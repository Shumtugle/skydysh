package com.shumtugle.skydysh;

/**
 * Freedie, as the player is: a giant heaped together from what the town's buildings are
 * made of, and dressed as a maid. Brick feet, shins, body and forearms laid in courses; big
 * stone blocks for shoulders and fists, a brick on each shoulder; iron bands at the ankles,
 * under the shoulders and at the wrists; planks along the upper arms like sinews, a yoke of
 * planks across chest and back. A small head: a brick jaw, a stone face, two eyes like coals,
 * a cap of plank; two stakes up behind it. The dress: a black skirt in tiers over white
 * ruffles, an apron with a pocket, a bib with buttons, a black bow at the collar; at the back
 * the straps cross and the sash ties in a bow.
 *
 * Only boxes, as everything in the game is, each one riding on a bone of a humanoid skeleton
 * (see Moves): the blocks are laid out round the skeleton's rest pose, and each keeps where
 * it sits on its bone as the bone turns, so she walks, runs, rolls, jumps, throws and falls
 * as the skeleton's motions go. She stands at the origin facing -z; she is drawn so many
 * times the skeleton's own size, turned about the upright.
 */
final class Frida {
    static final int BRICK = 0xC9502F, BRICK_DARK = 0xA8402A, STONE = 0xBDB0A6, STONE_DARK = 0x9A8F88,
            FACE = 0xD0C0B6, PLANK = 0x8F6241, YOKE = 0x8A6650, YOKE_DARK = 0x7A5944, CAP = 0xA55E21,
            STAKE = 0x7A4A2A, IRON = 0x5F514C, DRESS = 0x1E1C21, WHITE = 0xEFE9E6, LACE = 0xE8E2DE,
            POCKET = 0xE0D8D4, EYES = 0xFFF0A0, MORTAR = 0x6E5A50, SLAB = 0xC9C1B8;
    // the plate on a brum's brow, and the sign cut in it: hers has none, so these are drawn on fire only
    static final int SHEM = 0x5FE0C4, SIGN = 0x1E3A40;

    /**
     * Drawn as a rival is, not on fire: a brum of violet brick where hers is red, the plate on the
     * brow whole and cool. Set round a draw, and cleared after it.
     */
    /**
     * A turn of the whole figure about a point, over its own (a world turn as rows, and its pivot):
     * a rider going round a loop with her scooter. Null, none.
     */
    static float[] tilt;
    static final float[] tiltAt = new float[3];
    private static final float[] tilted = new float[9];

    static boolean violet;
    static final int VIOLET = 0x7B48B0, VIOLET_DARK = 0x5A3488;

    /** Drawn as a town's brum at work: slate grey brick where hers is red, the plate whole and cool. */
    static boolean slate;
    /** Drawn as the town's pilot: black brick where hers is red, the plate whole and cool. */
    static boolean black;
    static final int BLACK = 0x2A2A2E, BLACK_DARK = 0x1C1C20;
    static final int SLATE = 0x6F8A94, SLATE_DARK = 0x557079;
    /** Drawn as the brum who lives in the old house's flat: green brick where hers is red. */
    static boolean green;
    /** Drawn as a brum of the village: its brick this color where hers is red (0: hers); the plate whole and cool. */
    static int tint;
    static final int GREEN = 0x4E9A4A, GREEN_DARK = 0x3A7A38;
    /**
     * Drawn as a hot brum, smouldering: the brick burnt to coal, the white of the dress gone to
     * ash, the face glowing from within like an ember, the eyes and the plate white hot.
     */
    static boolean hot;
    static final int HOT = 0x2E2220, HOT_DARK = 0x221816, ASH = 0x5E5450, EMBER = 0xF2561E, HOT_GLOW = 0xFFB060;

    /** A block's color on the green brum: the brick green, and whatever else of hers is red or rust (its red and green swapped), the rest as it is. */
    static int greened(int own) {
        int re = rebrick(own, GREEN, GREEN_DARK);
        if (re != own) return re;
        int r = (own >> 16) & 0xFF, g = (own >> 8) & 0xFF, b = own & 0xFF;
        if (r > g + 40 && r > b + 40) return Street.scale((g << 16) | (r << 8) | b, 0.78f);
        return own;
    }

    /** A block's color as a rival's: the brick violet, the rest as it is. */
    static int rival(int own) {
        return rebrick(own, VIOLET, VIOLET_DARK);
    }

    /** How the courses of a brick are shaded one from the next (see bricks): darker, as it is, lighter. */
    static final float[] SHADES = {0.93f, 1f, 1.07f};

    /**
     * A block's color with the brick (and the dark brick) another, each course keeping its shade;
     * the rest as it is. (Matched only as the brick itself, the darker and lighter courses stayed
     * red on a brum of another color: on the slate brum's arms most of all.)
     */
    static int rebrick(int own, int to, int toDark) {
        for (float k : SHADES) {
            if (own == Street.scale(BRICK, k)) return Street.scale(to, k);
            if (own == Street.scale(BRICK_DARK, k)) return Street.scale(toDark, k);
        }
        return own;
    }

    /** How far her eyes are lit, 0 (dark coals) to 1. */
    static float eyes = 1f;
    /** How much bigger her eyes are drawn than they are: in the dark of the opening they must not be lost. */
    static float eyeSize = 1f;
    /** How hot her eyes burn, 0 (their own pale gold) to 1 (the mallet's orange): in the dark the light on her face would wash them out. */
    static float eyeHeat = 0f;

    private static Moves moves;
    // the parts: bone, place and turn on it (worked out from the rest pose), half sizes, color, material
    private static final int MAX = 200;
    private static int n;
    private static final int[] BONE = new int[MAX], COL = new int[MAX], MAT = new int[MAX];
    private static final float[] LP = new float[MAX * 3], LQ = new float[MAX * 4], HALF = new float[MAX * 3];
    // the pose now: each bone's turn and place
    private static float[] pq, pp;

    private Frida() {
    }

    /** The skeleton and its motions; until they are given she is not drawn. */
    static void use(Moves m) {
        if (m == null || moves == m) return;
        moves = m;
        pq = new float[m.bone.length * 4];
        pp = new float[m.bone.length * 3];
        n = 0;
        build();
    }

    /** The skeleton and its motions, as given; null until then. */
    static Moves moves() {
        return moves;
    }

    static boolean ready() {
        return moves != null;
    }

    // ---- laying the blocks out round the rest pose ----

    private static int bone;

    private static void on(String name) {
        bone = moves.bone(name);
    }

    /** A block at a place of the rest pose, turned about z then about x (radians), on the bone set by on(). */
    private static void part(float x, float y, float z, float hx, float hy, float hz, float az, float ax, int col, int mat) {
        if (bone < 0 || n >= MAX) return;
        float cz = (float) Math.cos(az * 0.5f), sz = (float) Math.sin(az * 0.5f);
        float cx = (float) Math.cos(ax * 0.5f), sx = (float) Math.sin(ax * 0.5f);
        // the part's own turn: about x after about z
        float[] pq0 = {sx * cz, -sx * sz, cx * sz, cx * cz};
        float[] rq = {moves.restQ[bone * 4], moves.restQ[bone * 4 + 1], moves.restQ[bone * 4 + 2], moves.restQ[bone * 4 + 3]};
        float[] inv = {-rq[0], -rq[1], -rq[2], rq[3]};
        float[] d = {x - moves.restP[bone * 3], y - moves.restP[bone * 3 + 1], z - moves.restP[bone * 3 + 2]};
        float[] l = rotate(inv, d);
        float[] q = mul(inv, pq0);
        BONE[n] = bone;
        System.arraycopy(l, 0, LP, n * 3, 3);
        System.arraycopy(q, 0, LQ, n * 4, 4);
        HALF[n * 3] = hx;
        HALF[n * 3 + 1] = hy;
        HALF[n * 3 + 2] = hz;
        COL[n] = col;
        MAT[n] = mat;
        n++;
    }

    private static void part(float x, float y, float z, float hx, float hy, float hz, int col, int mat) {
        part(x, y, z, hx, hy, hz, 0f, 0f, col, mat);
    }

    /**
     * A block of brick: courses laid along one of its axes (0 across, 1 up), each a shade of
     * its own, a hair apart, the mortar showing between them.
     */
    private static void bricks(float x, float y, float z, float hx, float hy, float hz, int axis, int col, int courses) {
        float g = 0.004f;
        part(x, y, z, hx - (axis == 0 ? 0f : g), hy - (axis == 1 ? 0f : g), hz - g, MORTAR, DrawList.PLAIN);
        float len = axis == 0 ? hx : hy, h = len / courses;
        for (int k = 0; k < courses; k++) {
            float o = -len + h * (2 * k + 1);
            float shade = 1f + 0.07f * (((k * 7 + Math.round(Math.abs(x) * 61f + y * 13f)) % 3) - 1);
            int c = Street.scale(col, shade);
            if (axis == 0) part(x + o, y, z, h - g, hy, hz, c, DrawList.GRAIN);
            else part(x, y + o, z, hx, h - g, hz, c, DrawList.GRAIN);
        }
    }

    private static void build() {
        int stone = DrawList.STONE, wood = DrawList.WOOD, plain = DrawList.PLAIN, rail = DrawList.RAIL, glow = DrawList.GLOW;
        float deg = (float) Math.PI / 180f;
        for (int s = -1; s <= 1; s += 2) {
            String side = s < 0 ? "_l" : "_r";
            // feet, the iron-strapped stone at the ankles, the shins and thighs
            on("foot" + side);
            bricks(s * 0.1f, 0.065f, -0.035f, 0.11f, 0.065f, 0.15f, 1, BRICK, 1);
            on("calf" + side);
            part(s * 0.095f, 0.16f, 0f, 0.105f, 0.035f, 0.105f, STONE, stone);
            for (int k = -1; k <= 1; k += 2) part(s * 0.095f + k * 0.065f, 0.16f, -0.106f, 0.012f, 0.038f, 0.003f, IRON, plain);
            bricks(s * 0.095f, 0.36f, 0f, 0.1f, 0.165f, 0.1f, 1, BRICK_DARK, 3);
            on("thigh" + side);
            bricks(s * 0.1f, 0.72f, 0f, 0.115f, 0.19f, 0.115f, 1, BRICK_DARK, 3);
        }
        // the skirt, on the hips: white ruffles under three black tiers; the apron, its lace and pocket
        on("pelvis");
        part(0f, 0.69f, 0f, 0.33f, 0.02f, 0.245f, LACE, rail);
        part(0f, 0.725f, 0f, 0.315f, 0.02f, 0.235f, WHITE, rail);
        part(0f, 0.785f, 0f, 0.3f, 0.045f, 0.22f, DRESS, plain);
        part(0f, 0.87f, 0f, 0.27f, 0.045f, 0.2f, DRESS, plain);
        part(0f, 0.955f, 0f, 0.24f, 0.045f, 0.18f, DRESS, plain);
        part(0f, 0.875f, -0.24f, 0.17f, 0.115f, 0.005f, WHITE, plain);
        part(0f, 0.755f, -0.243f, 0.18f, 0.015f, 0.006f, LACE, rail);
        part(0.09f, 0.89f, -0.247f, 0.04f, 0.04f, 0.002f, POCKET, plain);
        // the waist and the sash; at the back its bow
        on("spine_01");
        bricks(0f, 1.07f, 0.005f, 0.19f, 0.06f, 0.14f, 1, BRICK, 2);
        part(0f, 1.02f, 0.005f, 0.215f, 0.016f, 0.16f, WHITE, plain);
        part(0f, 1.03f, 0.17f, 0.025f, 0.022f, 0.015f, WHITE, plain);
        for (int s = -1; s <= 1; s += 2) {
            part(s * 0.075f, 1.045f, 0.168f, 0.065f, 0.04f, 0.012f, s * 15f * deg, 0f, WHITE, plain);
            part(s * 0.04f, 0.96f, 0.17f, 0.018f, 0.07f, 0.008f, s * 18f * deg, 0f, WHITE, plain);
        }
        // the body: brick in courses, broad at the chest
        on("spine_02");
        bricks(0f, 1.2f, 0.005f, 0.21f, 0.075f, 0.15f, 1, BRICK, 2);
        on("spine_03");
        bricks(0f, 1.37f, 0.005f, 0.25f, 0.1f, 0.165f, 1, BRICK, 3);
        // the yoke of planks across it, front and back, iron rivets at their ends
        for (int k = 0; k < 3; k++) {
            float y = 1.37f + k * 0.045f;
            int c = k == 1 ? YOKE_DARK : YOKE;
            for (int f = -1; f <= 1; f += 2) {
                part(0f, y, f * 0.172f, 0.255f, 0.021f, 0.009f, c, wood);
                for (int e = -1; e <= 1; e += 2) part(e * 0.23f, y, f * 0.182f, 0.008f, 0.008f, 0.002f, IRON, plain);
            }
        }
        // the bib over it, its buttons, lace at its corners, the bow at the collar
        part(0f, 1.3f, -0.185f, 0.11f, 0.1f, 0.005f, WHITE, plain);
        for (int b = 0; b < 3; b++) part(0f, 1.33f - b * 0.04f, -0.191f, 0.011f, 0.011f, 0.002f, DRESS, plain);
        for (int s = -1; s <= 1; s += 2) part(s * 0.125f, 1.4f, -0.186f, 0.03f, 0.038f, 0.009f, LACE, rail);
        part(0f, 1.43f, -0.195f, 0.016f, 0.016f, 0.01f, DRESS, plain);
        for (int s = -1; s <= 1; s += 2) part(s * 0.045f, 1.43f, -0.193f, 0.036f, 0.022f, 0.007f, s * 8f * deg, 0f, DRESS, plain);
        // at the back the straps cross
        for (int s = -1; s <= 1; s += 2) part(0f, 1.27f, 0.175f + s * 0.002f, 0.018f, 0.19f, 0.004f, s * 42f * deg, 0f, WHITE, plain);
        // two stakes up behind the head, leaning out
        for (int s = -1; s <= 1; s += 2) part(s * 0.11f, 1.6f, 0.06f, 0.009f, 0.085f, 0.009f, -s * 15f * deg, 0f, STAKE, wood);
        for (int s = -1; s <= 1; s += 2) {
            String side = s < 0 ? "_l" : "_r";
            // a stone shoulder, the iron band under it, a brick laid on it
            on("clavicle" + side);
            part(s * 0.3f, 1.5f, 0.005f, 0.125f, 0.11f, 0.13f, STONE, stone);
            part(s * 0.3f, 1.385f, 0.005f, 0.128f, 0.011f, 0.133f, IRON, plain);
            bricks(s * 0.26f, 1.64f, 0.035f, 0.085f, 0.03f, 0.08f, 1, BRICK, 1);
            // the upper arm, stone, planks along it like sinews
            on("upperarm" + side);
            part(s * 0.33f, 1.44f, 0.065f, 0.13f, 0.07f, 0.07f, STONE_DARK, stone);
            float[] oy = {0.075f, -0.075f, 0f, 0f}, oz = {0f, 0f, 0.075f, -0.075f};
            for (int k = 0; k < 4; k++)
                part(s * 0.34f, 1.44f + oy[k], 0.065f + oz[k], 0.14f, oy[k] != 0f ? 0.009f : 0.016f, oz[k] != 0f ? 0.009f : 0.016f,
                        k % 2 == 0 ? PLANK : YOKE, wood);
            // the forearm, brick, bigger than the upper arm; the iron cuff at the wrist
            on("lowerarm" + side);
            bricks(s * 0.6f, 1.44f, 0.068f, 0.13f, 0.11f, 0.11f, 0, BRICK, 3);
            part(s * 0.735f, 1.44f, 0.066f, 0.014f, 0.116f, 0.116f, IRON, plain);
            // the fist, stone, the thumb over it
            on("hand" + side);
            part(s * 0.83f, 1.44f, 0.065f, 0.09f, 0.095f, 0.095f, STONE_DARK, stone);
            for (int k = 0; k < 3; k++) part(s * 0.9f, 1.405f + k * 0.035f, 0.0f, 0.03f, 0.016f, 0.03f, STONE, stone);
            part(s * 0.81f, 1.44f, -0.04f, 0.04f, 0.03f, 0.025f, STONE, stone);
        }
        // the head: small, a brick jaw, a stone face, the eyes, a cap of plank with a slab on it
        on("Head");
        bricks(0f, 1.6f, -0.045f, 0.085f, 0.035f, 0.08f, 1, BRICK, 2);
        part(0f, 1.67f, -0.035f, 0.08f, 0.04f, 0.075f, FACE, stone);
        for (int s = -1; s <= 1; s += 2) part(s * 0.037f, 1.68f, -0.111f, 0.019f, 0.009f, 0.003f, EYES, glow);
        part(0f, 1.725f, -0.035f, 0.1f, 0.02f, 0.095f, CAP, wood);
        part(0f, 1.75f, -0.035f, 0.085f, 0.008f, 0.08f, SLAB, stone);
        // a brum's plate, on the brow of the cap
        part(0f, 1.735f, -0.136f, 0.075f, 0.045f, 0.008f, SHEM, glow);
        part(0f, 1.735f, -0.145f, 0.015f, 0.03f, 0.003f, SIGN, plain);
    }

    // ---- turns as quaternions (x y z w) ----

    private static float[] mul(float[] a, float[] b) {
        return new float[]{
                a[3] * b[0] + a[0] * b[3] + a[1] * b[2] - a[2] * b[1],
                a[3] * b[1] - a[0] * b[2] + a[1] * b[3] + a[2] * b[0],
                a[3] * b[2] + a[0] * b[1] - a[1] * b[0] + a[2] * b[3],
                a[3] * b[3] - a[0] * b[0] - a[1] * b[1] - a[2] * b[2]};
    }

    private static float[] rotate(float[] q, float[] v) {
        float x = q[0], y = q[1], z = q[2], w = q[3];
        // v + 2 u x (u x v + w v)
        float cx = y * v[2] - z * v[1] + w * v[0], cy = z * v[0] - x * v[2] + w * v[1], cz = x * v[1] - y * v[0] + w * v[2];
        return new float[]{v[0] + 2f * (y * cz - z * cy), v[1] + 2f * (z * cx - x * cz), v[2] + 2f * (x * cy - y * cx)};
    }

    private static final float[] rot = new float[9];

    // when set, draw() keeps each block where it is instead of drawing it (see capture)
    private static float[] capPos, capRot, capHalf;
    private static int[] capCol, capMat;
    private static int capN;
    /** Where the plate on a brum's brow was at the last capture, and its turn. */
    static final float[] shemAt = new float[3], shemTurn = new float[9];

    /**
     * Each of her blocks as draw() would put it, kept: its middle into pos (3 a block), its turn
     * into turn (9), its half sizes into half (3), its own color into color. The count kept.
     */
    static int capture(float x, float y, float z, float yaw, float size, String motion, float t,
                       float[] pos, float[] turn, float[] half, int[] color) {
        return capture(x, y, z, yaw, size, motion, t, pos, turn, half, color, null);
    }

    /** The same, each block's material too, into material (when given). */
    static int capture(float x, float y, float z, float yaw, float size, String motion, float t,
                       float[] pos, float[] turn, float[] half, int[] color, int[] material) {
        capMat = material;
        capPos = pos;
        capRot = turn;
        capHalf = half;
        capCol = color;
        capN = 0;
        draw(null, x, y, z, yaw, size, motion, t, true);
        capPos = null;
        return capN;
    }

    /** How hot one of her blocks burns, by its own color: the dark ones low, the light ones high. */
    static float hot(int own) {
        float lum = (0.3f * ((own >> 16) & 0xFF) + 0.59f * ((own >> 8) & 0xFF) + 0.11f * (own & 0xFF)) / 255f;
        return lum < 0.25f ? 0.4f + lum * 0.4f : 0.56f + (lum - 0.25f) * 0.5f;
    }

    /** One of her blocks gone cold: a stone grey as dark as the block was. */
    static int cold(int own) {
        float lum = (0.3f * ((own >> 16) & 0xFF) + 0.59f * ((own >> 8) & 0xFF) + 0.11f * (own & 0xFF)) / 255f;
        return Street.mix(0x34302D, 0x8E877F, Math.min(1f, lum * 1.15f));
    }

    static int blocks() {
        return n;
    }

    /** A motion worked out here rather than played: up a ladder by the arms alone (t in pulls, see Stroll). */
    static final String PULL = "pull";
    /** Another: sitting at a wheel (t, how far it is turned, -1 to 1). */
    static final String SIT = "sit";
    /** Another: swimming, the head up (t in strokes). */
    static final String SWIM = "swim";
    static final String LOUNGE = "lounge";
    /** Another: standing, a thing held in both hands before the chest (see Stroll.hold). */
    static final String HOLD = "hold";
    /** Another: a small thing cradled at the chest in both arms, standing (see Stroll.cradle). */
    static final String CRADLE = "cradle";
    /** Another: the same, walking (t, the stride's point, radians). */
    static final String CRADLE_WALK = "cradle_walk";
    /** Another: on a sofa, a book open in both hands, the head bent over it (see Stroll.read). */
    static final String READ = "read";
    /** Another: standing, the arms down, nodding once to someone (t, seconds; see Stroll.nod). */
    static final String NOD = "nod";
    /** Another: at the line with a dart, aiming (t 0) to thrown (t 1; see Stroll.dart). */
    static final String DART = "dart";

    /** Where the book is, sitting at (x, y, z) turned by yaw, size times, reading (see READ), at a time: into out. */
    static void book(float x, float y, float z, float yaw, float size, float t, float[] out) {
        if (moves == null) return;
        Stroll.read(moves, t, pq, pp);
        float cy = (float) Math.cos(yaw), sy = (float) Math.sin(yaw);
        float px = Stroll.readAt[0] * size, py = Stroll.readAt[1] * size, pz = Stroll.readAt[2] * size;
        out[0] = x + cy * px + sy * pz;
        out[1] = y + py;
        out[2] = z - sy * px + cy * pz;
    }

    /**
     * Where the hands are, standing at (x, y, z) turned by yaw, size times, holding a thing before
     * her (see HOLD): into out (x, y, z).
     */
    static void hands(float x, float y, float z, float yaw, float size, float[] out) {
        if (moves == null) return;
        Stroll.hold(moves, pq, pp);
        Stroll.held(out);
        float cy = (float) Math.cos(yaw), sy = (float) Math.sin(yaw);
        float px = out[0] * size, py = out[1] * size, pz = out[2] * size;
        out[0] = x + cy * px + sy * pz;
        out[1] = y + py;
        out[2] = z - sy * px + cy * pz;
    }

    /** The pose of a motion at a time, into pq and pp; false if there is no such motion. */
    private static boolean pose(String motion, float t) {
        if (motion.equals(PULL)) {
            Stroll.pull(moves, t, pq, pp);
            return true;
        }
        if (motion.equals(SIT)) {
            Stroll.sit(moves, t, pq, pp);
            return true;
        }
        if (motion.equals(SWIM)) {
            Stroll.swim(moves, t, pq, pp);
            return true;
        }
        if (motion.equals(HOLD)) {
            Stroll.hold(moves, pq, pp);
            return true;
        }
        if (motion.equals(CRADLE)) {
            Stroll.cradle(moves, 0f, 0f, pq, pp);
            return true;
        }
        if (motion.equals(CRADLE_WALK)) {
            Stroll.cradle(moves, t, 1f, pq, pp);
            return true;
        }
        if (motion.equals(LOUNGE)) {
            Stroll.lounge(moves, t, pq, pp);
            return true;
        }
        if (motion.equals(DART)) {
            Stroll.dart(moves, Math.max(0f, Math.min(1f, t)), pq, pp);
            return true;
        }
        if (motion.equals(NOD)) {
            Stroll.nod(moves, t, pq, pp);
            return true;
        }
        if (motion.equals(READ)) {
            Stroll.read(moves, t, pq, pp);
            return true;
        }
        int c = moves.motion(motion);
        if (c < 0) return false;
        moves.pose(c, t, pq, pp);
        return true;
    }

    /** Where one of her bones is in the world, in a motion at a time, standing and turned as draw() puts her. */
    static void place(String boneName, float x, float y, float z, float yaw, float size, String motion, float t, float[] out) {
        if (moves == null) return;
        int b = moves.bone(boneName);
        if (b < 0 || !pose(motion, t)) return;
        float cy = (float) Math.cos(yaw), sy = (float) Math.sin(yaw);
        float px = pp[b * 3] * size, py = pp[b * 3 + 1] * size, pz = pp[b * 3 + 2] * size;
        out[0] = x + cy * px + sy * pz;
        out[1] = y + py;
        out[2] = z - sy * px + cy * pz;
    }

    /** Draws her standing as at rest, the first motion she knows still (the opening). */
    static void draw(DrawList d, float x, float y, float z, float yaw, float size) {
        draw(d, x, y, z, yaw, size, "idle", 0f);
    }

    /** Draws her at (x, y, z), turned about the upright by yaw (0: facing -z), size times the skeleton, in a motion at a time. */
    static void draw(DrawList d, float x, float y, float z, float yaw, float size, String motion, float t) {
        draw(d, x, y, z, yaw, size, motion, t, false);
    }

    /**
     * The same; on fire, every block burns through as it is: the dark ones low, red at heart,
     * the light ones hot, gold to white at heart, every one crusted dark at its edges; the eyes
     * white hot.
     */
    static void draw(DrawList d, float x, float y, float z, float yaw, float size, String motion, float t, boolean fire) {
        if (moves == null) return;
        if (!pose(motion, t)) moves.pose(0, t, pq, pp);
        float cy = (float) Math.cos(yaw), sy = (float) Math.sin(yaw);
        float[] bq = new float[4], lq = new float[4], lp = new float[3];
        for (int i = 0; i < n; i++) {
            int b = BONE[i];
            System.arraycopy(pq, b * 4, bq, 0, 4);
            System.arraycopy(LQ, i * 4, lq, 0, 4);
            System.arraycopy(LP, i * 3, lp, 0, 3);
            float[] off = rotate(bq, lp);
            float px = (pp[b * 3] + off[0]) * size, py = (pp[b * 3 + 1] + off[1]) * size, pz = (pp[b * 3 + 2] + off[2]) * size;
            float[] q = mul(bq, lq);
            // the part's turn as rows, then the turn about the upright before it
            float qx = q[0], qy = q[1], qz = q[2], qw = q[3];
            float r00 = 1 - 2 * (qy * qy + qz * qz), r01 = 2 * (qx * qy - qz * qw), r02 = 2 * (qx * qz + qy * qw);
            float r10 = 2 * (qx * qy + qz * qw), r11 = 1 - 2 * (qx * qx + qz * qz), r12 = 2 * (qy * qz - qx * qw);
            float r20 = 2 * (qx * qz - qy * qw), r21 = 2 * (qy * qz + qx * qw), r22 = 1 - 2 * (qx * qx + qy * qy);
            rot[0] = cy * r00 + sy * r20; rot[1] = cy * r01 + sy * r21; rot[2] = cy * r02 + sy * r22;
            rot[3] = r10; rot[4] = r11; rot[5] = r12;
            rot[6] = -sy * r00 + cy * r20; rot[7] = -sy * r01 + cy * r21; rot[8] = -sy * r02 + cy * r22;
            float wx = x + cy * px + sy * pz, wz = z - sy * px + cy * pz;
            if (tilt != null) {
                // turned with the scooter about its pivot: the place, and the part's own turn
                float[] tm = tilt;
                float ox = wx - tiltAt[0], oy = y + py - tiltAt[1], oz = wz - tiltAt[2];
                wx = tiltAt[0] + tm[0] * ox + tm[1] * oy + tm[2] * oz;
                py = tiltAt[1] + tm[3] * ox + tm[4] * oy + tm[5] * oz - y;
                wz = tiltAt[2] + tm[6] * ox + tm[7] * oy + tm[8] * oz;
                for (int r = 0; r < 3; r++)
                    for (int c = 0; c < 3; c++) tilted[r * 3 + c] = tm[r * 3] * rot[c] + tm[r * 3 + 1] * rot[3 + c] + tm[r * 3 + 2] * rot[6 + c];
                System.arraycopy(tilted, 0, rot, 0, 9);
            }
            boolean plate = COL[i] == SHEM || COL[i] == SIGN;
            if (plate && !fire && !violet && !slate && !black && !hot && tint == 0) continue;
            if (capPos != null) {
                if (plate) {
                    if (COL[i] == SHEM) {
                        shemAt[0] = wx;
                        shemAt[1] = y + py;
                        shemAt[2] = wz;
                        System.arraycopy(rot, 0, shemTurn, 0, 9);
                    }
                    continue;
                }
                capPos[capN * 3] = wx;
                capPos[capN * 3 + 1] = y + py;
                capPos[capN * 3 + 2] = wz;
                System.arraycopy(rot, 0, capRot, capN * 9, 9);
                capHalf[capN * 3] = HALF[i * 3] * size;
                capHalf[capN * 3 + 1] = HALF[i * 3 + 1] * size;
                capHalf[capN * 3 + 2] = HALF[i * 3 + 2] * size;
                if (capMat != null) capMat[capN] = MAT[i];
                capCol[capN++] = COL[i];
                continue;
            }
            int col = COL[i] == EYES ? Street.mix(0x2A1C14, Street.mix(EYES, 0xFF6A12, eyeHeat), eyes) : COL[i];
            int mat = MAT[i];
            if (hot && !fire) {
                int own = COL[i];
                col = own == EYES || own == SHEM ? HOT_GLOW : own == SIGN ? 0x2A1208
                        : own == WHITE || own == LACE || own == POCKET ? ASH : own == FACE ? EMBER : rebrick(own, HOT, HOT_DARK);
                if (own == EYES || own == SHEM || own == FACE) mat = DrawList.GLOW;
            } else if ((violet || slate || black || green || tint != 0) && !fire) {
                int own = COL[i];
                col = own == EYES ? EYES : tint != 0 ? rebrick(own, tint, Street.scale(tint, 0.8f)) : slate ? rebrick(own, SLATE, SLATE_DARK)
                        : green ? greened(own)
                        : black ? rebrick(own, BLACK, BLACK_DARK) : rival(own);
                if (plate) mat = DrawList.PLAIN;
            }
            if (fire) {
                int own = COL[i];
                // how hot the block burns: the dark ones low, the light ones high, each flickering on its own
                float hot = hot(own);
                hot += 0.06f * (float) Math.sin(t * 13f + i * 2.3f);
                if (plate) {
                    d.box(wx, y + py, wz, HALF[i * 3] * size, HALF[i * 3 + 1] * size, HALF[i * 3 + 2] * size, rot, own,
                            own == SHEM ? DrawList.GLOW : DrawList.PLAIN);
                    continue;
                }
                if (own == EYES) {
                    col = 0xFFFBE8;
                    mat = DrawList.GLOW;
                    d.box(wx, y + py, wz, HALF[i * 3] * size, HALF[i * 3 + 1] * size, HALF[i * 3 + 2] * size, rot, col, mat);
                    continue;
                }
                d.box(wx, y + py, wz, HALF[i * 3] * size, HALF[i * 3 + 1] * size, HALF[i * 3 + 2] * size, rot, own,
                        DrawList.material(DrawList.FIRE, Math.round(Math.max(0f, Math.min(0.99f, hot)) * 250f)));
                continue;
            }
            float e = COL[i] == EYES ? eyeSize : 1f;
            d.box(wx, y + py, wz, HALF[i * 3] * size * e, HALF[i * 3 + 1] * size * e, HALF[i * 3 + 2] * size, rot, col, mat);
        }
    }
}
