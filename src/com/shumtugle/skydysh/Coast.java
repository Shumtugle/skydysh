package com.shumtugle.skydysh;

/**
 * The island's coast: the world is an island, the sea all round it out to the haze. Its south
 * side is the town's own shore, straight, its beach under the quay and the wild shore past the
 * town's ends as they were; west, east and north the coast runs wandering round the woods, the
 * country, the mountain and the village, far enough out to leave room in the north for what is
 * still to come, its corners rounded wide. Along it now a beach as the wild shore's, now a cliff:
 * the ground rising to a headland and falling sheer to deep water (none along the south).
 *
 * How far (x, z) is inland of the water's edge is what all of it is made from (see inland): the
 * ground of the shore and the bed of the sea by it, what swims and floats, how far out one may go.
 */
final class Coast {
    /** The town's waterline along the south shore: the straight side of the island. */
    static final float SOUTH = City.SHORE * City.CELL + City.WATERLINE;
    /** The coast's middle lines west, east and north; how far it wanders off them, how long its bays and capes; its corners' round. */
    static final float WEST = -1250f, EAST = 1350f, NORTH = 2900f, AMP = 190f, WAVE = 520f, ROUND = 340f;
    /** And a slower swell along each side, its capes and bays: how far, how long. */
    static final float SWELL = 0.45f, SWELL_WAVE = 1400f;
    /** The box the island lies in, the coast's wanders and all: past it, nothing but the open sea. */
    static final float X0 = WEST - AMP - 2f, X1 = EAST + AMP + 2f, Z1 = NORTH + AMP + 2f;
    /** How far inland the shore reaches: past it the land's own ground, the shore's work done. */
    static final float BAND = 80f;
    /** The beach as the wild shore's: grass down to here, the bank of sand to here, wet sand from here (inland of the water). */
    static final float GRASS_TO = City.BANK_TOP - City.WATERLINE, SAND_TO = City.BANK_FOOT - City.WATERLINE, WET_TO = City.WET_FROM - City.WATERLINE;
    /** A cliff: how high its top, how far inland it begins to rise, how far in from its edge its top is flat. */
    static final float CLIFF_H = 10f, CLIFF_IN = 70f, CLIFF_TOP = 14f;
    /** The bed of the sea: shelving from the edge (as the town's), then going down so steeply to so deep. */
    static final float SLOPE = 0.1f, DEEP = City.WATER - 22f, CLIFF_FOOT = City.WATER - City.BED - 2f;
    /** How far out from the water's edge one may swim or sail: past that the open sea has an end. */
    static final float OPEN = -185f;

    private Coast() {
    }

    // ---- a smooth noise along a line: the coast's wanders, its cliffs ----
    private static float hash(int i, int seed) {
        int h = i * 374761393 + seed * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (float) 0xFFFFFF * 2f - 1f;
    }

    private static float value(float t, int seed) {
        int i = (int) Math.floor(t);
        float f = t - i, u = f * f * (3f - 2f * f), a = hash(i, seed);
        return a + (hash(i + 1, seed) - a) * u;
    }

    /** Smooth noise, -1 to 1, three octaves. */
    static float noise(float t, int seed) {
        return (value(t, seed) + 0.5f * value(t * 2f + 13.7f, seed + 101) + 0.25f * value(t * 4f + 27.1f, seed + 202)) / 1.75f;
    }

    private static float smooth(float t) {
        t = Math.max(0f, Math.min(1f, t));
        return t * t * (3f - 2f * t);
    }

    /** Where the west coast runs at z, the east coast at z, the north coast at x. */
    static float westAt(float z) {
        return WEST + AMP * wander(z, 1);
    }

    static float eastAt(float z) {
        return EAST + AMP * wander(z, 2);
    }

    static float northAt(float x) {
        return NORTH + AMP * wander(x, 3);
    }

    /** How a side wanders at t along it, -1 to 1: its bays and capes on its slow swell. */
    private static float wander(float t, int seed) {
        return (noise(t / WAVE, seed) + SWELL * noise(t / SWELL_WAVE + 3.3f, seed + 40)) / (1f + SWELL);
    }

    /** How far (x, z) is inland of the water's edge (out at sea, less than 0): a box of wandering sides, its corners rounded. */
    static float inland(float x, float z) {
        float a = Math.min(x - westAt(z), eastAt(z) - x), b = Math.min(z - SOUTH, northAt(x) - z);
        if (a < ROUND && b < ROUND) {
            float qa = ROUND - a, qb = ROUND - b;
            return ROUND - (float) Math.sqrt(qa * qa + qb * qb);
        }
        return Math.min(a, b);
    }

    /** How much of a cliff the coast near (x, z) is, 0 a beach, 1 a cliff: none along the town's south. */
    static float cliff(float x, float z) {
        float north = smooth((z - 220f) / 260f);
        if (north <= 0f) return 0f;
        float n = 0.6f * noise((x * 0.8f - z * 0.6f) / 300f, 7) + 0.4f * noise((x * 0.6f + z * 0.8f) / 210f, 8);
        return north * smooth((n + 0.1f) / 0.2f);
    }

    /** A beach's ground so far inland of the water (out to sea, the bed): the wild shore's, then deeper. */
    static float beach(float s) {
        if (s >= GRASS_TO) return 0f;
        if (s >= SAND_TO) return City.SAND * (GRASS_TO - s) / (GRASS_TO - SAND_TO);
        if (s >= 0f) return s > WET_TO ? City.SAND : City.WET;
        return bed(-s);
    }

    /** The sea's bed so far out from the water's edge: shelving, then down to the deep. */
    static float bed(float out) {
        if (out < City.SHELF) return City.WET + (City.WATER - City.BED - City.WET) * out / City.SHELF;
        return Math.max(DEEP, City.WATER - City.BED - (out - City.SHELF) * SLOPE);
    }

    /** A cliff's ground so far inland of its edge: rising from the land's level to its top, sheer down to deep water. */
    static float cliffGround(float s) {
        if (s < 0f) return Math.min(CLIFF_FOOT, bed(-s) - 2f);
        if (s <= CLIFF_TOP) return CLIFF_H;
        if (s >= CLIFF_IN) return 0f;
        return CLIFF_H * smooth((CLIFF_IN - s) / (CLIFF_IN - CLIFF_TOP));
    }

    /**
     * The ground at (x, z), so far inland (s): the beach or the cliff, the land's own ground
     * (its ridge, its hills) faded in from the shore's top, the spit and the island over the sea.
     */
    static float ground(float x, float z, float s, float land) {
        float c = cliff(x, z);
        float shore = c <= 0f ? beach(s) : c >= 1f ? cliffGround(s) : beach(s) + (cliffGround(s) - beach(s)) * c;
        float h = s <= GRASS_TO ? shore : shore + land * smooth((s - GRASS_TO) / (BAND - GRASS_TO));
        return Math.max(h, Island.height(x, z));
    }

    /** Whether (x, z) is out at sea round the island (the town's own sea to the south as well). */
    static boolean sea(float x, float z) {
        return inland(x, z) < 0f;
    }

    // ---- the island seen from far, past the cells in reach: rows of flat ground under the near ones ----
    /** The rows the far island is drawn in, how deep each; how far under the ground they lie. */
    static final float ROW = 40f, FAR_LOW = 0.45f, FAR_SAND = 26f;
    static final int ROWS = (int) Math.ceil((Z1 - SOUTH) / ROW);
    /** Each row: where its land begins and ends (x), NaN if none. */
    private static final float[] ROW_A = new float[ROWS], ROW_B = new float[ROWS];

    static {
        for (int r = 0; r < ROWS; r++) {
            float z = SOUTH + (r + 0.5f) * ROW, a = Float.NaN, b = Float.NaN;
            for (float x = X0; x <= X1; x += 8f)
                if (inland(x, z) >= 0f) {
                    if (Float.isNaN(a)) a = x;
                    b = x;
                }
            ROW_A[r] = a;
            ROW_B[r] = b;
        }
    }

    /**
     * The island past the cells in reach of (x, z) (so many cells round): its rows of ground, a
     * little under the near cells' so that those cover them, sand at their ends; the town's stone
     * where the town is. And the open sea all round it, out to the haze, in four sheets.
     */
    static void drawFar(DrawList d, float x, float z, int reach) {
        int ci = City.index(x), cj = City.index(z);
        float nearA = (ci - reach - 1) * City.CELL, nearB = (ci + reach + 2) * City.CELL;
        float nearZ0 = (cj - reach - 1) * City.CELL, nearZ1 = (cj + reach + 2) * City.CELL;
        float y = -FAR_LOW;
        for (int r = 0; r < ROWS; r++) {
            float a = ROW_A[r], b = ROW_B[r];
            if (Float.isNaN(a)) continue;
            float z0 = SOUTH + r * ROW, z1 = z0 + ROW, zm = (z0 + z1) * 0.5f;
            boolean cut = z1 > nearZ0 && z0 < nearZ1;
            farPiece(d, a, Math.min(b, a + FAR_SAND), zm, y, cut, nearA, nearB, 0xD8BC8A, DrawList.GRAIN);
            farPiece(d, Math.max(a, b - FAR_SAND), b, zm, y, cut, nearA, nearB, 0xD8BC8A, DrawList.GRAIN);
            if (b - a <= 2f * FAR_SAND) continue;
            // the land between: the town's stone where the town is, grass elsewhere
            float ta = City.WEST_I * City.CELL, tb = (City.EAST_I + 1) * City.CELL;
            boolean town = zm > 0f && zm < City.EDGE_J * City.CELL;
            float ga = a + FAR_SAND, gb = b - FAR_SAND;
            if (town && ta > ga && tb < gb) {
                farPiece(d, ga, ta, zm, y, cut, nearA, nearB, 0x6F9447, DrawList.GRASS);
                farPiece(d, ta, tb, zm, y, cut, nearA, nearB, 0xB8AFA2, DrawList.PAVING);
                farPiece(d, tb, gb, zm, y, cut, nearA, nearB, 0x6F9447, DrawList.GRASS);
            } else farPiece(d, ga, gb, zm, y, cut, nearA, nearB, zm < 0f ? 0xD8BC8A : 0x6F9447, zm < 0f ? DrawList.GRAIN : DrawList.GRASS);
        }
        // the open sea round it, past the box it lies in; the south sheet from the town's waterline
        // out, clear in its shallows (the shader knows that edge); the others the plain sea's
        float far = 6000f, top = City.WATER;
        float open = DrawList.material(DrawList.SEA, 0), south = DrawList.material(DrawList.SEA, 1);
        sheet(d, X0 - far, X0, SOUTH - far, Z1 + far, top, open);
        sheet(d, X1, X1 + far, SOUTH - far, Z1 + far, top, open);
        sheet(d, X0, X1, Z1, Z1 + far, top, open);
        sheet(d, X0, X1, SOUTH - far, SOUTH, top, south);
    }

    /** A piece of a far row from a to b, but for what lies in the near cells' reach (the row cut there). */
    private static void farPiece(DrawList d, float a, float b, float zm, float y, boolean cut, float nearA, float nearB, int rgb, int mat) {
        if (b - a < 0.5f) return;
        if (cut && b > nearA && a < nearB) {
            farPiece(d, a, Math.min(b, nearA), zm, y, false, 0f, 0f, rgb, mat);
            farPiece(d, Math.max(a, nearB), b, zm, y, false, 0f, 0f, rgb, mat);
            return;
        }
        d.box((a + b) * 0.5f, y - 0.2f, zm, (b - a) * 0.5f, 0.2f, ROW * 0.5f, null, rgb, mat);
    }

    private static void sheet(DrawList d, float x0, float x1, float z0, float z1, float top, float mat) {
        d.box((x0 + x1) * 0.5f, top - 0.25f, (z0 + z1) * 0.5f, (x1 - x0) * 0.5f, 0.25f, (z1 - z0) * 0.5f, null, 0x2D6990, mat);
    }
}
