package com.shumtugle.skydysh;

/**
 * A café's terrace in the open court of a block west of home, the court that opens onto the
 * street: twelve little tables under parasols, two or four chairs to each, coffee in cups on saucers before
 * those who sit there, a pastry on a plate here and there; along the court's south wall the bar
 * under a striped awning, its coffee machine, its cups, the barista behind it; at the north end a
 * cart of cakes under glass, its own awning, the woman who sells them behind it.
 *
 * What stands there is built into the block's cell (build); the people are drawn as the eye comes
 * near (people): sitting at the tables with their hands at their cups, turned to one another,
 * now and then one lifting a cup; the barista and the seller standing at their counters, two
 * waiting at each.
 */
final class Terrace {
    private Terrace() {
    }

    /** The block, and its court: from (X0, Z0) to (X1, Z1), open to the street on the east. */
    static final int I = 3, J = 4;
    static final float X0 = 222f, X1 = 247f, Z0 = 272f, Z1 = 307f;
    // the tables: their middles across and along the court
    static final float[] TX = {228f, 234f, 240f}, TZ = {279.6f, 285.6f, 291.6f, 297.6f};
    // a chair from its table's middle; the seat's height; the table's top
    static final float CHAIR_OFF = 0.78f, SEAT = 0.46f, TOP = 0.76f;
    // the bar along the south wall: its middle, half its length, its counter's height
    static final float BAR_X = 229.5f, BAR_Z = 273.6f, BAR_HALF = 4.5f, BAR_HIGH = 1.08f;
    // the cart of cakes at the north end: its middle, half its length
    static final float CART_X = 240.5f, CART_Z = 303.5f, CART_HALF = 1.3f;

    static boolean at(int i, int j) {
        return i == I && j == J;
    }

    static final int CUP = 0xFAF7F0, SAUCER = 0xEFEAE0, COFFEE = 0x3A2418, CREMA = 0xB07A4A;
    private static final int[] CAKES = {0xF2B5C4, 0xF6E3C0, 0x5A3426, 0xE85A6A, 0xF4D27A, 0x9ED2A8, 0xFFF4E8};

    /** What stands in the court, into its cell. */
    static void build(City.Cell c) {
        DrawList d = c.boxes, small = c.detail;
        float y = City.WALK_TOP;
        java.util.Random r = new java.util.Random(0xCAFEL);
        int t = 0;
        for (float tz : TZ)
            for (float tx : TX) {
                table(c, r, tx, tz, t);
                t++;
            }
        bar(c, r);
        cart(c, r);
        // pots of bay trees along the street edge, a gap left in the middle to come in by
        for (float pz = Z0 + 3f; pz < Z1 - 2f; pz += 5f) {
            if (Math.abs(pz - (Z0 + Z1) * 0.5f) < 3f) continue;
            float px = X1 - 0.8f;
            small.box(px, y + 0.3f, pz, 0.32f, 0.3f, 0.32f, null, 0x9A5A3A, DrawList.STONE);
            Garden.bush(small, r, px, y + 0.6f, pz, 0.5f);
            c.wall(px - 0.35f, pz - 0.35f, px + 0.35f, pz + 0.35f, y + 1f);
        }
    }

    /** A table: its foot, stem, top; two chairs across it east and west; a parasol over every other one; cups where people sit. */
    private static void table(City.Cell c, java.util.Random r, float tx, float tz, int t) {
        DrawList d = c.boxes, small = c.detail;
        float y = City.WALK_TOP;
        d.box(tx, y + 0.02f, tz, 0.26f, 0.02f, 0.26f, null, 0x2E2B28, DrawList.PLAIN);
        d.box(tx, y + 0.38f, tz, 0.04f, 0.36f, 0.04f, null, 0x2E2B28, DrawList.PLAIN);
        d.box(tx, y + TOP - 0.02f, tz, 0.4f, 0.02f, 0.4f, null, 0xF1ECE2, DrawList.POLISHED);
        for (int k = 0; k < seats(t); k++) {
            float ax = SX[k], az = SZ[k], sx = tx + ax * CHAIR_OFF, sz = tz + az * CHAIR_OFF;
            small.box(sx, y + SEAT, sz, 0.22f, 0.025f, 0.22f, null, 0x2F6E6A, DrawList.PAINT);
            small.box(sx + ax * 0.21f, y + SEAT + 0.27f, sz + az * 0.21f, ax != 0f ? 0.02f : 0.21f, 0.26f, az != 0f ? 0.02f : 0.21f, null, 0x2F6E6A, DrawList.PAINT);
            for (int l = 0; l < 4; l++)
                small.box(sx + (l % 2 == 0 ? -0.18f : 0.18f), y + SEAT * 0.5f, sz + (l < 2 ? -0.18f : 0.18f), 0.015f, SEAT * 0.5f, 0.015f, null, 0x3B3A36, DrawList.PLAIN);
            // the cup on its saucer before the seat, if someone sits there; a cake on a plate now and then
            if (sat(t, k)) {
                float cx = tx + ax * 0.22f - az * 0.08f, cz = tz + az * 0.22f + ax * 0.08f;
                cup(small, cx, y + TOP, cz);
                if (r.nextInt(3) == 0) {
                    float px = tx + ax * 0.13f + az * 0.16f, pz = tz + az * 0.13f - ax * 0.16f;
                    small.box(px, y + TOP + 0.006f, pz, 0.1f, 0.006f, 0.1f, null, 0xFFFFFF, DrawList.POLISHED);
                    cake(small, r, px, y + TOP + 0.012f, pz, 0.045f);
                }
            }
        }
        if (seats(t) == 4) c.wall(tx - 0.45f, tz - 1.05f, tx + 0.45f, tz + 1.05f, y + 0.9f);
        c.wall(tx - 1.05f, tz - 0.45f, tx + 1.05f, tz + 0.45f, y + 0.9f);
        // a parasol over every other table, cream or teal
        if (t % 2 == 0) {
            float top = y + 2.45f;
            d.box(tx, y + 1.6f, tz, 0.03f, 0.85f, 0.03f, null, 0xD8D2C4, DrawList.PLAIN);
            int cloth = t % 4 == 0 ? 0xF2E6CE : 0x3E8E8A;
            for (int e = 0; e < 4; e++) {
                float a = 0.3f, ct = (float) Math.cos(a), st = (float) Math.sin(a);
                float fx = e == 0 ? 1f : e == 1 ? -1f : 0f, fz = e == 2 ? 1f : e == 3 ? -1f : 0f;
                float[] turn = fx != 0f ? new float[]{ct, st * fx, 0f, -st * fx, ct, 0f, 0f, 0f, 1f}
                        : new float[]{1f, 0f, 0f, 0f, ct, -st * fz, 0f, st * fz, ct};
                d.box(tx + fx * 0.72f, top - 0.2f, tz + fz * 0.72f, fx != 0f ? 0.76f : 1.45f, 0.02f, fz != 0f ? 0.76f : 1.45f, turn, cloth, DrawList.MATTE);
            }
            d.box(tx, top + 0.04f, tz, 0.07f, 0.06f, 0.07f, null, 0xD8D2C4, DrawList.PLAIN);
        }
    }

    /** A cup of coffee on its saucer, at (x, top of the table, z): white, the coffee dark with its crema, a little handle. */
    static void cup(DrawList d, float x, float y, float z) {
        d.box(x, y + 0.005f, z, 0.065f, 0.005f, 0.065f, null, SAUCER, DrawList.POLISHED);
        d.ellipsoid(x, y + 0.04f, z, 0.035f, 0.032f, 0.035f, null, CUP, DrawList.MATTE);
        d.box(x, y + 0.068f, z, 0.028f, 0.004f, 0.028f, null, CREMA, DrawList.PLAIN);
        d.box(x + 0.045f, y + 0.045f, z, 0.012f, 0.014f, 0.004f, null, CUP, DrawList.PLAIN);
    }

    /** A little cake: a round of sponge or a tart, cream on it, a berry on top. */
    private static void cake(DrawList d, java.util.Random r, float x, float y, float z, float s) {
        int col = CAKES[r.nextInt(CAKES.length)];
        d.ellipsoid(x, y + s * 0.6f, z, s, s * 0.7f, s, null, col, DrawList.MATTE);
        d.ellipsoid(x, y + s * 1.2f, z, s * 0.75f, s * 0.35f, s * 0.75f, null, 0xFFF8EE, DrawList.MATTE);
        d.ball(x, y + s * 1.55f, z, s * 0.28f, null, r.nextBoolean() ? 0xD8203A : 0x3A1E5A, DrawList.MATTE);
    }

    /** The bar along the court's south wall: a counter of wood under a marble top, the machine, cups, an awning. */
    private static void bar(City.Cell c, java.util.Random r) {
        DrawList d = c.boxes, small = c.detail;
        float y = City.WALK_TOP;
        d.box(BAR_X, y + BAR_HIGH * 0.5f, BAR_Z, BAR_HALF, BAR_HIGH * 0.5f, 0.35f, null, 0x6A4630, DrawList.WOOD);
        d.box(BAR_X, y + BAR_HIGH + 0.03f, BAR_Z, BAR_HALF + 0.05f, 0.03f, 0.42f, null, 0xEDE8E0, DrawList.POLISHED);
        // the machine: steel, two groups, a cup warmer of cups on top
        float mx = BAR_X - 1.6f;
        small.box(mx, y + BAR_HIGH + 0.26f, BAR_Z - 0.12f, 0.42f, 0.23f, 0.22f, null, 0xB9BEC2, DrawList.POLISHED);
        small.box(mx, y + BAR_HIGH + 0.52f, BAR_Z - 0.12f, 0.4f, 0.03f, 0.2f, null, 0x8E9498, DrawList.PLAIN);
        for (int e = -1; e <= 1; e += 2) small.box(mx + e * 0.18f, y + BAR_HIGH + 0.18f, BAR_Z + 0.12f, 0.05f, 0.03f, 0.05f, null, 0x2A2A2C, DrawList.PLAIN);
        for (int k = 0; k < 6; k++)
            small.ellipsoid(mx - 0.3f + k * 0.12f, y + BAR_HIGH + 0.58f, BAR_Z - 0.12f, 0.035f, 0.032f, 0.035f, null, CUP, DrawList.MATTE);
        // cups waiting on the counter, a jar of biscuits, the till
        for (int k = 0; k < 3; k++) cup(small, BAR_X + 0.4f + k * 0.3f, y + BAR_HIGH + 0.06f, BAR_Z + 0.2f);
        small.box(BAR_X + 2.4f, y + BAR_HIGH + 0.17f, BAR_Z - 0.05f, 0.12f, 0.11f, 0.12f, null, 0xBFD6DE, DrawList.GLASS);
        small.box(BAR_X + 3.4f, y + BAR_HIGH + 0.12f, BAR_Z - 0.1f, 0.2f, 0.09f, 0.16f, null, 0x2C2E33, DrawList.PLAIN);
        // the awning over it, striped teal and cream, out from the wall
        for (int k = 0; k < 10; k++) {
            float sx = BAR_X - BAR_HALF + 0.45f + k * 0.9f;
            float a = 0.35f, ct = (float) Math.cos(a), st = (float) Math.sin(a);
            float[] turn = {1f, 0f, 0f, 0f, ct, -st, 0f, st, ct};
            d.box(sx, y + 2.7f, Z0 + 0.8f, 0.45f, 0.02f, 0.85f, turn, k % 2 == 0 ? 0x2F7E78 : 0xF2E6CE, DrawList.AWNING);
        }
        // its board on the wall over the awning, lit letters of no word: a cup drawn in light
        small.box(BAR_X, y + 3.55f, Z0 + 0.06f, 1.2f, 0.32f, 0.04f, null, 0x2C302C, DrawList.PLAIN);
        small.ellipsoid(BAR_X, y + 3.52f, Z0 + 0.1f, 0.16f, 0.13f, 0.02f, null, 0xFFD27A, DrawList.GLOW);
        small.box(BAR_X + 0.21f, y + 3.55f, Z0 + 0.1f, 0.05f, 0.06f, 0.02f, null, 0xFFD27A, DrawList.GLOW);
        c.wall(BAR_X - BAR_HALF, BAR_Z - 0.45f, BAR_X + BAR_HALF, BAR_Z + 0.45f, y + BAR_HIGH + 0.1f);
    }

    /** The cart of cakes: a painted cart on wheels, a glass case on it, the cakes on two shelves in it, an awning on four posts. */
    private static void cart(City.Cell c, java.util.Random r) {
        DrawList d = c.boxes, small = c.detail;
        float y = City.WALK_TOP, x = CART_X, z = CART_Z;
        d.box(x, y + 0.55f, z, CART_HALF, 0.42f, 0.45f, null, 0xF0C8C8, DrawList.PAINT);
        d.box(x, y + 0.98f, z, CART_HALF + 0.04f, 0.02f, 0.49f, null, 0xFFFFFF, DrawList.POLISHED);
        for (int e = -1; e <= 1; e += 2) {
            small.ellipsoid(x + e * (CART_HALF - 0.3f), y + 0.2f, z - 0.47f, 0.2f, 0.2f, 0.03f, null, 0x3A3A3E, DrawList.MATTE);
            small.ellipsoid(x + e * (CART_HALF - 0.3f), y + 0.2f, z - 0.5f, 0.07f, 0.07f, 0.02f, null, 0xC9A15A, DrawList.MATTE);
        }
        // the glass case: panes at its back, its ends and over it, the front left clear to see in;
        // a gilt edge round its top; a shelf across its middle; the cakes in rows on both
        float g0 = y + 0.99f, gh = 0.46f, gd = 0.36f, gw = CART_HALF - 0.1f;
        small.box(x, g0 + gh, z, gw, 0.008f, gd, null, 0xCFE4EA, DrawList.GLASS);
        small.box(x, g0 + gh * 0.5f, z + gd, gw, gh * 0.5f, 0.008f, null, 0xCFE4EA, DrawList.GLASS);
        for (int e = -1; e <= 1; e += 2)
            small.box(x + e * gw, g0 + gh * 0.5f, z, 0.008f, gh * 0.5f, gd, null, 0xCFE4EA, DrawList.GLASS);
        for (int e = -1; e <= 1; e += 2)
            small.box(x + e * gw, g0 + gh * 0.5f, z - gd, 0.015f, gh * 0.5f, 0.015f, null, 0xC9A15A, DrawList.GOLD);
        small.box(x, g0 + gh + 0.01f, z - gd, gw, 0.012f, 0.012f, null, 0xC9A15A, DrawList.GOLD);
        small.box(x, g0 + gh * 0.5f, z + gd * 0.25f, gw - 0.02f, 0.006f, gd * 0.75f, null, 0xF4F0E8, DrawList.POLISHED);
        for (int shelf = 0; shelf < 2; shelf++)
            for (int k = 0; k < 8; k++)
                for (int row = 0; row < 2; row++) {
                    float cx = x - CART_HALF + 0.3f + k * 0.3f, cz = z - 0.16f + row * 0.26f + shelf * 0.1f;
                    cake(small, r, cx, shelf == 0 ? g0 : g0 + gh * 0.5f + 0.006f, cz, 0.055f);
                }
        // the awning: four posts, a roof of pink and cream stripes, a frill along its front
        for (int e = 0; e < 4; e++)
            small.box(x + (e % 2 == 0 ? -1f : 1f) * (CART_HALF + 0.1f), y + 1.15f, z + (e < 2 ? -0.55f : 0.55f), 0.025f, 1.15f, 0.025f, null, 0xFFFFFF, DrawList.PAINT);
        for (int k = 0; k < 6; k++) {
            float sx = x - CART_HALF + 0.22f + k * 0.47f;
            d.box(sx, y + 2.33f, z, 0.235f, 0.03f, 0.7f, null, k % 2 == 0 ? 0xF2A6B8 : 0xFFF6EC, DrawList.AWNING);
            small.box(sx, y + 2.2f, z - 0.7f, 0.2f, 0.1f, 0.01f, null, k % 2 == 0 ? 0xFFF6EC : 0xF2A6B8, DrawList.MATTE);
        }
        c.wall(x - CART_HALF - 0.15f, z - 0.6f, x + CART_HALF + 0.15f, z + 0.6f, y + 1.7f);
    }

    // the seats round a table: west, east, south, north (which way from its middle)
    static final float[] SX = {-1f, 1f, 0f, 0f}, SZ = {0f, 0f, -1f, 1f};

    /** How many chairs table t has: four at every third, two at the rest. */
    static int seats(int t) {
        return t % 3 == 1 ? 4 : 2;
    }

    /** Whether seat k of table t has someone in it: most of them. */
    static boolean sat(int t, int k) {
        return (t * 7 + k * 3 + 1) % 10 < 8;
    }

    /** The people: at the tables, at the bar, at the cart; drawn while the eye is near. */
    static void people(DrawList d, float ex, float ez, float time) {
        if (FolkPack.town == null || !Frida.ready()) return;
        float mx = (X0 + X1) * 0.5f, mz = (Z0 + Z1) * 0.5f;
        if ((ex - mx) * (ex - mx) + (ez - mz) * (ez - mz) > 140f * 140f) return;
        int n = FolkPack.town.count;
        float y0 = City.WALK_TOP;
        int t = 0;
        for (float tz : TZ)
            for (float tx : TX) {
                for (int k = 0; k < seats(t); k++) {
                    if (!sat(t, k)) continue;
                    int m = (t * 11 + k * 5 + 3) % n;
                    float sx = tx + SX[k] * CHAIR_OFF, sz = tz + SZ[k] * CHAIR_OFF, y = y0 + SEAT - Walkers.HIPS * FolkPack.town.size[m];
                    // facing the table
                    float face = (float) Math.atan2(-SX[k], -SZ[k]) + (float) Math.PI;
                    // now and then a cup lifted; turned a little to whoever sits across, as they talk
                    float phase = time * 0.23f + t * 1.7f + k;
                    float lift = Math.max(0f, (float) Math.sin(phase) - 0.86f) * 2.4f;
                    float talk = 0.12f * (float) Math.sin(time * 0.7f + t * 2.1f + k * 0.9f);
                    FolkPack.pianist(d, m, sx, y, sz, face, 1f, -0.06f, talk, 0.04f + 0.03f * (float) Math.sin(time * 1.3f + t),
                            -0.08f, 0.1f, 0.01f, 0.01f + lift);
                }
                t++;
            }
        // the barista behind the bar, the cake seller behind her cart
        int s = FolkPack.womanFrom(14 % n);
        int bm = 2 % n;
        FolkPack.walker(d, bm, BAR_X + 0.6f, y0, BAR_Z - 0.75f, (float) Math.atan2(0f, 1f) + (float) Math.PI, 1f,
                Stroll.way(0xBA51L, FolkPack.town.woman(bm)), time * 0.2f, 0f);
        FolkPack.walker(d, s, CART_X, y0, CART_Z + 0.85f, (float) Math.atan2(0f, -1f) + (float) Math.PI, 1f,
                Stroll.way(0xCA4EL, FolkPack.town.woman(s)), time * 0.2f, 0f);
        // two waiting at the cart, two at the bar, facing them
        for (int q = 0; q < 4; q++) {
            int m = (q * 13 + 21) % n;
            boolean cart = q < 2;
            float qx = cart ? CART_X - 0.4f + q * 1.1f : BAR_X + 1.6f + (q - 2) * 1.3f;
            float qz = cart ? CART_Z - 1.25f - q * 0.25f : BAR_Z + 1f;
            float face = (float) Math.atan2(0f, cart ? 1f : -1f) + (float) Math.PI;
            FolkPack.walker(d, m, qx, y0, qz, face + (q % 2 == 0 ? 0.15f : -0.2f), 1f, Stroll.way(0x9E37L + q, FolkPack.town.woman(m)), time * 0.2f, 0f);
        }
    }
}
