package com.shumtugle.skydysh;

import java.util.Random;

/**
 * The stacks: a quarter of towers in the north-east of the town, the south grown upward. Each
 * block a podium of two storeys over its whole ground, shops along its streets under neon, its
 * roof a terrace; out of it towers of ten to thirty-odd storeys, a few to a block, set back as they
 * rise, crowned with masts and red lights, billboards, water tanks, lines of neon along their tops.
 * Air-conditioners on their walls, a window lit here and there; blade signs standing off the walls
 * over the street in stacked colours; glass bridges between the towers of a block, walked on;
 * wires slung across the streets between the podiums. One tower in the middle of the quarter taller
 * than any, a mast on it, seen from the whole town.
 *
 * The towers are worked out from the cell alone (see towers), so the quarter's skyline is drawn
 * from anywhere in the town, past the reach of the cells themselves, the same as what is built.
 */
final class Stacks {
    private Stacks() {
    }

    /** The quarter's cells: columns I0 to I1, rows J0 to J1. */
    static final int I0 = 6, I1 = 8, J0 = 5, J1 = 8;
    /** The tallest tower's cell, in the quarter's middle. */
    static final int SPIRE_I = 7, SPIRE_J = 7;

    // the podium: how high; a storey of the towers; how far in from the podium's edge they stand;
    // how far a tower steps in where it is set back
    static final float PODIUM = 8.2f, STOREY = 3.3f, INSET = 3f, SETBACK = 2.2f;
    // the towers: fewest and most storeys; the spire's
    static final int LOW = 9, HIGH = 26, SPIRE = 36;

    // the neon's colours: magenta, cyan, amber, lime, violet, red
    static final int[] NEON = {0xFF2E9A, 0x2EE8FF, 0xFFB23A, 0x9CFF3A, 0xA86BFF, 0xFF4A3A};
    // the walls: sooty concrete, grey-teal, a dark ochre, a slate, a rust
    /** The town's awnings. */
    private static final int[] AWNINGS = {0xC8453A, 0x2F7F74, 0xE0A640, 0x3E5E9A, 0x8A4A7A};
    static final int[] WALLS = {0x8E8A84, 0x6F8584, 0x9A7E5E, 0x6C6E78, 0x8A6252, 0x7C7A70};

    /** Whether the cell (i, j) is in the stacks. */
    static boolean in(int i, int j) {
        return i >= I0 && i <= I1 && j >= J0 && j <= J1;
    }

    private static long hash(int i, int j, int salt) {
        long h = 0x5EED5EEDL + i * 0xC2B2AE3D27D4EB4FL + j * 0x165667B19E3779F9L + salt * 0x27D4EB2F165667C5L;
        h ^= h >>> 29;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 32;
        return h;
    }

    /**
     * The towers of the cell (i, j): for each, its middle x, z, half sizes x, z, the top of its
     * lower part, its top, its wall's colour, its crown (0 a mast, 1 a billboard, 2 a water tank,
     * 3 a line of neon), its seed. Nine floats each; how many.
     */
    static int towers(int i, int j, float[] out) {
        Random r = new Random(hash(i, j, 1));
        float x0 = i * City.CELL + City.FRONT + INSET, x1 = (i + 1) * City.CELL - City.FRONT - INSET;
        float z0 = j * City.CELL + City.FRONT + INSET, z1 = (j + 1) * City.CELL - City.FRONT - INSET;
        float w = x1 - x0, mx = (x0 + x1) * 0.5f, mz = (z0 + z1) * 0.5f;
        int n = 0;
        if (i == SPIRE_I && j == SPIRE_J) {
            // the spire: one great tower, a lower slab behind it
            n = tower(out, n, r, mx - 4f, mz - 3f, 10f, 10f, SPIRE, 0);
            n = tower(out, n, r, mx + 9f, mz + 11f, 6f, 6f, 14 + r.nextInt(6), -1);
            return n;
        }
        if (Genes.count(Genes.TALL) > 0) return geneTowers(i, j, out);
        switch (r.nextInt(4)) {
            case 0:
                // one broad tower
                n = tower(out, n, r, mx, mz, 9f + r.nextFloat() * 3f, 9f + r.nextFloat() * 3f, -1, -1);
                break;
            case 1: {
                // two slabs side by side, a street of air between them
                boolean alongX = r.nextBoolean();
                float half = w * 0.5f - 0.5f, gap = 6f + r.nextFloat() * 3f, thin = (w - gap) * 0.25f;
                for (int e = -1; e <= 1; e += 2) {
                    float off = e * (gap * 0.5f + thin);
                    n = tower(out, n, r, alongX ? mx : mx + off, alongX ? mz + off : mz, alongX ? half - 4f : thin, alongX ? thin : half - 4f, -1, -1);
                }
                break;
            }
            case 2: {
                // a tall one in a corner, two lower ones beside it
                int cx = r.nextBoolean() ? 1 : -1, cz = r.nextBoolean() ? 1 : -1;
                float q = w * 0.25f;
                n = tower(out, n, r, mx + cx * q, mz + cz * q, 8f, 8f, HIGH - r.nextInt(4), -1);
                n = tower(out, n, r, mx - cx * q, mz + cz * q, 6f, 6f, LOW + r.nextInt(8), -1);
                n = tower(out, n, r, mx + cx * q, mz - cz * q, 6f, 6f, LOW + r.nextInt(8), -1);
                break;
            }
            default: {
                // four thin towers on the corners, of all heights
                float q = w * 0.25f + 0.5f;
                for (int a = -1; a <= 1; a += 2)
                    for (int b = -1; b <= 1; b += 2)
                        n = tower(out, n, r, mx + a * q, mz + b * q, 5.5f, 5.5f, -1, -1);
            }
        }
        return n;
    }

    /** The lowest and highest a building of the stacks' genes is let be. */
    static final float GENE_LO = 10f, GENE_HI = 105f;
    /** At most so many towers a cell. */
    static final int MOST = 12;

    /** A gene's building's height h, kept between lo and hi, to whole storeys and a parapet. */
    static float height(float h, float lo, float hi) {
        h = Math.max(lo, Math.min(hi, h));
        return Math.max(lo, Math.round((h - 0.5f) / STOREY) * STOREY + 0.5f);
    }

    /**
     * The towers of a gene cell: the biggest part of each of its buildings of 20 m and more, with
     * the building's height and wall, as build() draws them.
     */
    private static int geneTowers(int i, int j, float[] out) {
        int g = gene(i, j);
        long h = hash(i, j, 4);
        int turns = (int) (h & 3);
        boolean mirror = ((h >>> 2) & 1) == 0;
        Random r = new Random(hash(i, j, 5) ^ g);
        float bx0 = i * City.CELL + City.FRONT, bz0 = j * City.CELL + City.FRONT;
        int nb = Genes.heights[g].length;
        int[] wall = new int[nb];
        for (int b = 0; b < nb; b++) {
            wall[b] = WALLS[r.nextInt(WALLS.length)];
            r.nextInt(1 << 16);
        }
        float[] best = new float[nb], q = new float[4];
        int[] bestR = new int[nb];
        java.util.Arrays.fill(bestR, -1);
        for (int k = 0, n = Genes.rects(g); k < n; k++) {
            int b = Genes.rect(g, k, turns, mirror, bx0, bz0, q);
            float area = (q[2] - q[0]) * (q[3] - q[1]);
            if (area > best[b]) {
                best[b] = area;
                bestR[b] = k;
            }
        }
        int n = 0;
        for (int b = 0; b < nb && n < MOST && (n + 1) * 9 <= out.length; b++) {
            float top = height(Genes.heights[g][b], GENE_LO, GENE_HI);
            if (bestR[b] < 0 || top < 20f) continue;
            Genes.rect(g, bestR[b], turns, mirror, bx0, bz0, q);
            Random tr = new Random(hash(i, j, 6) * 31 + b);
            int o = n * 9;
            out[o] = (q[0] + q[2]) * 0.5f;
            out[o + 1] = (q[1] + q[3]) * 0.5f;
            out[o + 2] = (q[2] - q[0]) * 0.5f;
            out[o + 3] = (q[3] - q[1]) * 0.5f;
            out[o + 4] = top;
            out[o + 5] = top;
            out[o + 6] = wall[b];
            out[o + 7] = tr.nextInt(4);
            out[o + 8] = tr.nextInt(1 << 16);
            n++;
        }
        return n;
    }

    private static int tower(float[] out, int n, Random r, float x, float z, float hx, float hz, int storeys, int crown) {
        if (storeys < 0) storeys = LOW + r.nextInt(HIGH - LOW + 1);
        float top = PODIUM + storeys * STOREY;
        // the taller ones set back once, two-thirds of the way up
        float lower = storeys > 14 ? PODIUM + Math.round(storeys * 0.62f) * STOREY : top;
        int o = n * 9;
        out[o] = x;
        out[o + 1] = z;
        out[o + 2] = hx;
        out[o + 3] = hz;
        out[o + 4] = lower;
        out[o + 5] = top;
        out[o + 6] = WALLS[r.nextInt(WALLS.length)];
        out[o + 7] = crown >= 0 ? crown : r.nextInt(4);
        out[o + 8] = r.nextInt(1 << 16);
        return n + 1;
    }

    // ---- the block ----

    /** The gene of a cell of the stacks (the spire's has none), its quarter turns, whether mirrored. */
    static int gene(int i, int j) {
        if (i == SPIRE_I && j == SPIRE_J) return -1;
        return Genes.pick(Genes.TALL, hash(i, j, 3));
    }

    /** The block of the cell (i, j) in the stacks, into the cell: the spire's own, the rest from genes. */
    static void block(City.Cell c, int i, int j) {
        int g = gene(i, j);
        if (g >= 0) {
            long h = hash(i, j, 4);
            build(c, i, j, g, (int) (h & 3), ((h >>> 2) & 1) == 0, true, GENE_LO, GENE_HI);
            return;
        }
        spire(c, i, j);
    }

    /** A podium block: over the whole of it a podium, towers out of it (the spire's; any, if there are no genes). */
    private static void spire(City.Cell c, int i, int j) {
        DrawList d = c.boxes, small = c.detail;
        Random r = new Random(hash(i, j, 2));
        float a = City.FRONT, b = City.CELL - City.FRONT;
        float x0 = i * City.CELL + a, x1 = i * City.CELL + b, z0 = j * City.CELL + a, z1 = j * City.CELL + b;
        float mx = (x0 + x1) * 0.5f, mz = (z0 + z1) * 0.5f, hx = (x1 - x0) * 0.5f, hz = (z1 - z0) * 0.5f;
        // the podium, its roof a terrace with a low parapet round it
        int podium = WALLS[r.nextInt(WALLS.length)];
        d.box(mx, PODIUM * 0.5f, mz, hx, PODIUM * 0.5f, hz, null, Street.scale(podium, 0.92f), DrawList.material(DrawList.FACADE, r.nextInt(1 << 16)));
        c.wall(x0, z0, x1, z1, PODIUM + 0.3f);
        for (int s = 0; s < 4; s++) {
            boolean alongX = s < 2;
            float v = s == 0 ? z0 : s == 1 ? z1 : s == 2 ? x0 : x1;
            float in = s == 0 || s == 2 ? 0.2f : -0.2f;
            float u = alongX ? mx : mz, uh = alongX ? hx : hz;
            small.box(alongX ? u : v + in, PODIUM + 0.45f, alongX ? v + in : u, alongX ? uh : 0.2f, 0.45f, alongX ? 0.2f : uh, null, Street.scale(podium, 0.8f), DrawList.STONE);
            c.wall(alongX ? u - uh : v + in - 0.2f, alongX ? v + in - 0.2f : u - uh, alongX ? u + uh : v + in + 0.2f, alongX ? v + in + 0.2f : u + uh, PODIUM + 0.9f, PODIUM);
            shops(d, small, r, alongX, v, alongX ? x0 : z0, alongX ? x1 : z1, s == 0 || s == 2 ? -1 : 1);
        }
        // a ladder up the podium on its south face, near the west end: the way up to the terrace
        City.ladder(c, x0 + 2.4f, z0, City.WALK_TOP, PODIUM + 0.3f, 0f, -1f, false);
        // the terrace's clutter: vents, a stair hut, a water tank
        for (int k = 0; k < 6; k++) {
            float px = x0 + 3f + r.nextFloat() * (x1 - x0 - 6f), pz = z0 + 3f + r.nextFloat() * (z1 - z0 - 6f);
            float s = 0.5f + r.nextFloat() * 0.7f;
            small.box(px, PODIUM + s, pz, s, s, s * (0.6f + r.nextFloat()), null, 0x9A9890, DrawList.PLAIN);
        }
        // the towers
        float[] t = new float[9 * 4];
        int n = towers(i, j, t);
        for (int k = 0; k < n; k++) tower(c, d, small, t, k * 9, i, j);
        // on the spire, high on its four faces, the time of the one who holds the phone, in lit figures
        if (i == SPIRE_I && j == SPIRE_J) {
            float sx = t[0], sz = t[1], up = t[5] > t[4] + 0.1f ? SETBACK : 0f, ux = t[2] - up, uz = t[3] - up, cy = t[5] - 6f;
            c.clock(sx, cy, sz - uz - 0.05f, 0f, -1f, 2.6f, Clocks.FIGURES);
            c.clock(sx, cy, sz + uz + 0.05f, 0f, 1f, 2.6f, Clocks.FIGURES);
            c.clock(sx - ux - 0.05f, cy, sz, -1f, 0f, 2.6f, Clocks.FIGURES);
            c.clock(sx + ux + 0.05f, cy, sz, 1f, 0f, 2.6f, Clocks.FIGURES);
        }
        // glass bridges between the towers, now and then, walked on
        for (int p = 0; p < n; p++)
            for (int q = p + 1; q < n; q++) {
                if (r.nextInt(3) == 0) continue;
                bridge(c, d, small, r, t, p * 9, q * 9);
            }
        // under the spire, in the middle of the podium's south face, the arcade
        if (i == SPIRE_I && j == SPIRE_J) arcade(small, City.arcadeDoorX(), z0);
        // wires slung over the streets east and north, to the next block if it is the stacks' too
        if (in(i + 1, j)) wires(small, r, true, x1, (i + 1) * City.CELL + a, z0, z1);
        if (in(i, j + 1)) wires(small, r, false, z1, (j + 1) * City.CELL + a, x0, x1);
    }

    /** Half the width of the arcade's front. */
    static final float ARCADE_HALF = 3.4f;
    // a little invader in pixels, eleven by eight, for the arcade's sign
    private static final String[] INVADER = {"..#.....#..", "...#...#...", "..#######..", ".##.###.##.", "###########", "#.#######.#", "#.#.....#.#", "...##.##..."};

    /**
     * The arcade's front, over the shops there (at x, on the face at z, facing south): a dark frame,
     * two glass doors lit from within, a window each side with the machines' screens showing
     * through, and over the doors a sign: a little invader in lit squares in a neon frame.
     */
    private static void arcade(DrawList small, float x, float z) {
        float hw = ARCADE_HALF, f = z - 0.17f;
        small.box(x, 2.2f, f, hw + 0.25f, 2.2f, 0.06f, null, 0x15161C, DrawList.PLAIN);
        // the doors: two leaves of glass, the hall's light through them, a steel bar across each
        for (int e = -1; e <= 1; e += 2) {
            small.box(x + e * 0.5f, 1.35f, f - 0.07f, 0.47f, 1.25f, 0.02f, null, 0x7A5AD8, DrawList.GLOW);
            small.box(x + e * 0.5f, 1.2f, f - 0.1f, 0.36f, 0.025f, 0.02f, null, 0xB8BCC4, DrawList.POLISHED);
        }
        small.box(x, 1.35f, f - 0.08f, 0.03f, 1.25f, 0.03f, null, 0x2A2C30, DrawList.PLAIN);
        // the windows: the hall's dark, screens lit in it
        for (int e = -1; e <= 1; e += 2) {
            float wx = x + e * (hw * 0.5f + 0.55f);
            small.box(wx, 1.5f, f - 0.07f, hw * 0.5f - 0.55f, 1.0f, 0.02f, null, 0x1A1630, DrawList.GLASS);
            for (int k = 0; k < 3; k++) {
                float sx = wx + (k - 1) * 0.62f;
                small.box(sx, 1.45f, f - 0.09f, 0.17f, 0.14f, 0.01f, null, NEON[(k * 2 + (e > 0 ? 1 : 0)) % NEON.length], DrawList.GLOW);
            }
        }
        // the sign over the doors: a neon frame, the invader in it
        float sy = 3.55f, px = 0.1f;
        small.box(x, sy, f - 0.08f, 1.0f, 0.55f, 0.03f, null, 0x0C0C12, DrawList.PLAIN);
        small.box(x, sy + 0.55f, f - 0.12f, 1.0f, 0.03f, 0.02f, null, 0xFF2E9A, DrawList.GLOW);
        small.box(x, sy - 0.55f, f - 0.12f, 1.0f, 0.03f, 0.02f, null, 0xFF2E9A, DrawList.GLOW);
        for (int e = -1; e <= 1; e += 2) small.box(x + e * 1.0f, sy, f - 0.12f, 0.03f, 0.55f, 0.02f, null, 0xFF2E9A, DrawList.GLOW);
        for (int row = 0; row < INVADER.length; row++)
            for (int col = 0; col < INVADER[row].length(); col++) {
                if (INVADER[row].charAt(col) != '#') continue;
                small.box(x + (col - 5f) * px, sy + (3.5f - row) * px, f - 0.12f, px * 0.45f, px * 0.45f, 0.015f, null, 0x9CFF3A, DrawList.GLOW);
            }
    }

    /**
     * The shops along a face of the podium (at v, from u0 to u1, facing side): bays of glass with a
     * neon fascia over each, a shutter down here and there, a frame of dark between them; now and
     * then a blade sign standing off the wall over the pavement, its colours stacked.
     */
    private static void shops(DrawList d, DrawList small, Random r, boolean alongX, float v, float u0, float u1, int side) {
        float bay = 5.6f;
        int bays = Math.max(1, (int) ((u1 - u0 - 2f) / bay));
        float step = (u1 - u0 - 2f) / bays, f = v + side * 0.04f;
        for (int k = 0; k < bays; k++) {
            float u = u0 + 1f + (k + 0.5f) * step, hw = step * 0.5f - 0.35f;
            boolean shut = r.nextInt(5) == 0;
            int neon = NEON[r.nextInt(NEON.length)];
            if (shut) box(small, alongX, u, 1.75f, f, hw, 1.55f, 0.04f, 0x6E7276, DrawList.RAIL);
            else box(small, alongX, u, 1.75f, f, hw, 1.55f, 0.04f, 0x24343E, DrawList.GLASS);
            // the fascia: a dark board, the neon on it
            box(small, alongX, u, 3.95f, f + side * 0.06f, hw + 0.2f, 0.42f, 0.06f, 0x1A1C22, DrawList.PLAIN);
            box(small, alongX, u, 3.95f, f + side * 0.11f, hw - 0.4f, 0.16f, 0.03f, neon, DrawList.GLOW);
            // lit windows of the storey over the shops
            if (r.nextInt(3) == 0) box(small, alongX, u - hw * 0.4f, 6f, f, 0.6f, 0.75f, 0.03f, 0xFFC56A, DrawList.GLOW);
            // a blade sign at the bay's end, standing out over the pavement
            if (r.nextInt(4) == 0) blade(small, r, alongX, u + step * 0.5f, f, side, 4.6f, 3 + r.nextInt(4));
        }
    }

    /** A blade sign off a wall at (u, v), facing side: from y up so many squares of neon, a dark frame and a bracket. */
    private static void blade(DrawList small, Random r, boolean alongX, float u, float v, int side, float y, int squares) {
        float out = 1.1f, sq = 1.1f, c = v + side * out;
        int c1 = NEON[r.nextInt(NEON.length)], c2 = NEON[r.nextInt(NEON.length)];
        float h = squares * sq;
        // the frame, standing out across the wall's face (its long side off the wall)
        box(small, alongX, u, y + h * 0.5f, c, 0.12f, h * 0.5f + 0.1f, out - 0.15f + 0.1f, 0x15161C, DrawList.PLAIN);
        for (int k = 0; k < squares; k++)
            for (int e = -1; e <= 1; e += 2)
                box(small, alongX, u + e * 0.13f, y + (k + 0.5f) * sq, c, 0.02f, sq * 0.4f, out - 0.3f, k % 2 == 0 ? c1 : c2, DrawList.GLOW);
        // the brackets to the wall
        for (int e = -1; e <= 1; e += 2)
            box(small, alongX, u, y + h * 0.5f + e * h * 0.42f, v + side * 0.2f, 0.05f, 0.05f, 0.2f, 0x3A3C40, DrawList.PLAIN);
    }

    /** One tower (t at o): its lower part, the part set back over it, its crown; air-conditioners, lit windows, a blade sign. */
    private static void tower(City.Cell c, DrawList d, DrawList small, float[] t, int o, int i, int j) {
        float x = t[o], z = t[o + 1], hx = t[o + 2], hz = t[o + 3], lower = t[o + 4], top = t[o + 5];
        int wall = (int) t[o + 6], crown = (int) t[o + 7], seed = (int) t[o + 8];
        Random r = new Random(seed * 0x5DEECE66DL + 7L);
        float facade = DrawList.material(DrawList.FACADE, seed);
        d.box(x, (PODIUM + lower) * 0.5f, z, hx, (lower - PODIUM) * 0.5f, hz, null, wall, facade);
        c.wall(x - hx, z - hz, x + hx, z + hz, lower);
        float ux = hx, uz = hz;
        if (top > lower + 0.1f) {
            ux = hx - SETBACK;
            uz = hz - SETBACK;
            d.box(x, (lower + top) * 0.5f, z, ux, (top - lower) * 0.5f, uz, null, Street.scale(wall, 1.05f), facade);
            c.wall(x - ux, z - uz, x + ux, z + uz, top);
            // the ledge where it steps in, a band of neon along its edge
            d.box(x, lower + 0.15f, z, hx + 0.1f, 0.15f, hz + 0.1f, null, Street.scale(wall, 0.85f), DrawList.STONE);
            neonRing(small, x, lower + 0.42f, z, hx + 0.12f, hz + 0.12f, NEON[r.nextInt(NEON.length)]);
        }
        dress(c, small, d, t, o, r, ux, uz, PODIUM);
    }

    /**
     * A tall building's dressing (t at o: its middle, half sizes, its lower part's top and its own
     * top, wall, crown, seed; ux, uz the half sizes of its part over the setback, base where its
     * walls come out of the street or the podium): the roof's edge, the crown, air-conditioners
     * and lit windows up its faces, a blade sign up a corner now and then.
     */
    private static void dress(City.Cell c, DrawList small, DrawList d, float[] t, int o, Random r, float ux, float uz, float base) {
        float x = t[o], z = t[o + 1], hx = t[o + 2], hz = t[o + 3], lower = t[o + 4], top = t[o + 5];
        int wall = (int) t[o + 6], crown = (int) t[o + 7];
        // the roof's edge, a slab over the whole of it: that is what is stood on
        c.raise(x - ux, z - uz, x + ux, z + uz, top, 0.5f);
        d.box(x, top + 0.25f, z, ux + 0.15f, 0.25f, uz + 0.15f, null, Street.scale(wall, 0.8f), DrawList.STONE);
        // the crown
        int neon = NEON[r.nextInt(NEON.length)];
        switch (crown) {
            case 0: {
                // a mast, red lights on it
                float h = top > 90f ? 22f : 9f + r.nextFloat() * 6f;
                d.box(x, top + h * 0.5f, z, 0.25f, h * 0.5f, 0.25f, null, 0x4A4C52, DrawList.POLISHED);
                for (float y = top + h * 0.33f; y < top + h + 0.1f; y += h * 0.33f)
                    small.box(x, y, z, 0.3f, 0.3f, 0.3f, null, 0xFF2A1E, DrawList.GLOW);
                d.box(x, top + h, z, 0.45f, 0.45f, 0.45f, null, 0xFF2A1E, DrawList.GLOW);
                if (top > 90f) neonRing(small, x, top + 0.55f, z, ux + 0.2f, uz + 0.2f, neon);
                break;
            }
            case 1: {
                // a billboard on legs, lit
                boolean alongX = ux >= uz;
                float bw = Math.min(alongX ? ux : uz, 7f), bh = 3.2f, by = top + 2.2f + bh * 0.5f;
                for (int e = -1; e <= 1; e += 2)
                    box(d, alongX, (alongX ? x : z) + e * (bw - 0.6f), top + (by - top) * 0.5f, alongX ? z : x, 0.12f, (by - top) * 0.5f, 0.12f, 0x3A3C40, DrawList.PLAIN);
                box(d, alongX, alongX ? x : z, by, alongX ? z : x, bw, bh * 0.5f, 0.18f, 0x15161C, DrawList.PLAIN);
                for (int e = -1; e <= 1; e += 2)
                    box(small, alongX, alongX ? x : z, by, (alongX ? z : x) + e * 0.2f, bw - 0.25f, bh * 0.5f - 0.25f, 0.02f, neon, DrawList.GLOW);
                break;
            }
            case 2: {
                // a water tank on legs, a hut beside it
                float tx = x + ux * 0.35f, tz = z - uz * 0.3f;
                for (int a = -1; a <= 1; a += 2)
                    for (int b = -1; b <= 1; b += 2)
                        d.box(tx + a * 1.1f, top + 1.1f, tz + b * 1.1f, 0.1f, 1.1f, 0.1f, null, 0x3A3C40, DrawList.PLAIN);
                d.box(tx, top + 3.6f, tz, 1.5f, 1.4f, 1.5f, null, 0x7A6A58, DrawList.WOOD);
                d.box(x - ux * 0.4f, top + 1.3f, z + uz * 0.35f, 1.6f, 1.3f, 1.3f, null, Street.scale(wall, 0.9f), DrawList.PLAIN);
                break;
            }
            default:
                // a crown of neon: a lit line round the top, a second a storey down
                neonRing(small, x, top + 0.55f, z, ux + 0.2f, uz + 0.2f, neon);
                neonRing(small, x, top - STOREY + 0.2f, z, ux + 0.05f, uz + 0.05f, neon);
        }
        // air-conditioners on its south and west walls, and windows lit at random up its faces
        for (int k = 0; k < 18; k++) {
            boolean south = r.nextBoolean();
            float y = base + 2.2f + r.nextInt(Math.max(1, (int) ((lower - base - 3f) / STOREY))) * STOREY;
            float u = (south ? x : z) + (r.nextFloat() * 2f - 1f) * ((south ? hx : hz) - 1f);
            if (south) small.box(u, y, z - hz - 0.3f, 0.45f, 0.35f, 0.3f, null, 0xB8B8B0, DrawList.PLAIN);
            else small.box(x - hx - 0.3f, y, u, 0.3f, 0.35f, 0.45f, null, 0xB8B8B0, DrawList.PLAIN);
        }
        for (int k = 0; k < 26; k++) {
            int face = r.nextInt(4);
            float fy = r.nextFloat() < 0.75f || top <= lower + 0.1f ? base + 1.6f + r.nextInt(Math.max(1, (int) ((lower - base - 2f) / STOREY))) * STOREY
                    : lower + 1.6f + r.nextInt(Math.max(1, (int) ((top - lower - 2f) / STOREY))) * STOREY;
            boolean up = fy > lower;
            float fx = up ? ux : hx, fz = up ? uz : hz;
            int lit = r.nextInt(5) == 0 ? 0x9FE8FF : 0xFFC56A;
            float u = (r.nextFloat() * 2f - 1f) * ((face < 2 ? fx : fz) - 1.2f);
            if (face == 0) small.box(x + u, fy, z - fz - 0.03f, 0.55f, 0.7f, 0.02f, null, lit, DrawList.GLOW);
            else if (face == 1) small.box(x + u, fy, z + fz + 0.03f, 0.55f, 0.7f, 0.02f, null, lit, DrawList.GLOW);
            else if (face == 2) small.box(x - fx - 0.03f, fy, z + u, 0.02f, 0.7f, 0.55f, null, lit, DrawList.GLOW);
            else small.box(x + fx + 0.03f, fy, z + u, 0.02f, 0.7f, 0.55f, null, lit, DrawList.GLOW);
        }
        // a tall blade sign up the tower's south-west corner, now and then
        if (r.nextInt(3) == 0) blade(small, r, true, x - hx + 1.4f, z - hz, -1, base + 1.5f, 5 + r.nextInt(8));
    }

    // the least ground a building of a plan stands on to be built at all; how tall it may be for its width
    static final float SHED = 40f, SHED_HIGH = 3.6f, SLENDER = 2.6f, THIN = 4f;

    /** A building's height kept to its ground: no more than SLENDER times its width. */
    static float slender(float h, float area) {
        if (area < SHED) return Math.min(h, SHED_HIGH);
        return Math.min(h, Math.max(SHED_HIGH, SLENDER * (float) Math.sqrt(area)));
    }

    /**
     * A block built from gene g into the cell (i, j), turned and mirrored so: every rectangle a
     * box of its building's height (kept between lo and hi), the building's own wall and facade;
     * along the streets the ground floor's shops, under neon in the stacks (tall), under warm light
     * and awnings in the town; up the tall ones lit windows, air-conditioners, a crown on each
     * building's tallest part; a ladder up a low one's street face, if there is one; in the stacks,
     * wires over the streets to the next block.
     */
    static void build(City.Cell c, int i, int j, int g, int turns, boolean mirror, boolean tall, float lo, float hi) {
        DrawList d = c.boxes, small = c.detail;
        Random r = new Random(hash(i, j, 5) ^ g);
        float bx0 = i * City.CELL + City.FRONT, bz0 = j * City.CELL + City.FRONT;
        float bx1 = (i + 1) * City.CELL - City.FRONT, bz1 = (j + 1) * City.CELL - City.FRONT;
        int nb = Genes.heights[g].length;
        int[] wall = new int[nb];
        float[] facade = new float[nb], height = new float[nb];
        for (int b = 0; b < nb; b++) {
            height[b] = height(Genes.heights[g][b], lo, hi);
            wall[b] = tall ? WALLS[r.nextInt(WALLS.length)] : Street.WALLS[r.nextInt(Street.WALLS.length)];
            facade[b] = DrawList.material(DrawList.FACADE, r.nextInt(1 << 16));
        }
        float[] q = new float[4];
        boolean laddered = false;
        int n = Genes.rects(g);
        // a building of a real plan as small as a kiosk or a shed is left out: in the town's way of
        // building it is a box with a shop window on it, standing alone; a little bigger, no taller
        // than so many times its own width
        float[] area = new float[nb];
        for (int k = 0; k < n; k++) {
            int b = Genes.rect(g, k, turns, mirror, bx0, bz0, q);
            area[b] += (q[2] - q[0]) * (q[3] - q[1]);
        }
        // (in the stacks the towers stand as they are: their crowns are worked out from the plan alone)
        if (!tall) for (int b = 0; b < nb; b++) height[b] = slender(height[b], area[b]);
        else java.util.Arrays.fill(area, SHED);
        // the round building's block: its drum left out, built by itself with its foyer and lift
        int drum = -1;
        if (Tower.in(i, j))
            for (int k = 0; k < n && drum < 0; k++) {
                int b = Genes.rect(g, k, turns, mirror, bx0, bz0, q);
                if (Tower.CX > q[0] && Tower.CX < q[2] && Tower.CZ > q[1] && Tower.CZ < q[3]) drum = b;
            }
        for (int k = 0; k < n; k++) {
            int b = Genes.rect(g, k, turns, mirror, bx0, bz0, q);
            if (b == drum || area[b] < SHED) continue;
            float x0 = q[0], z0 = q[1], x1 = q[2], z1 = q[3], h = height[b];
            // a sliver of a plan (a wall, a passage between two houses) is left out in the town:
            // built as a house it stands up as a thin slab
            if (!tall && Math.min(x1 - x0, z1 - z0) < THIN) continue;
            float cx = (x0 + x1) * 0.5f, cz = (z0 + z1) * 0.5f, hx = (x1 - x0) * 0.5f, hz = (z1 - z0) * 0.5f;
            d.box(cx, h * 0.5f, cz, hx, h * 0.5f, hz, null, wall[b], facade[b]);
            c.wall(x0, z0, x1, z1, h);
            // on the roofs of the town's: a vent or a stair hut now and then, a water tank
            if (!tall && hx > 2f && hz > 2f && r.nextInt(3) == 0) {
                float px = cx + (r.nextFloat() - 0.5f) * (hx - 1.5f), pz = cz + (r.nextFloat() - 0.5f) * (hz - 1.5f), sz = 0.6f + r.nextFloat() * 0.9f;
                small.box(px, h + sz, pz, sz, sz, sz * (0.7f + r.nextFloat() * 0.6f), null, r.nextBoolean() ? 0x9A9890 : Street.scale(wall[b], 0.85f), DrawList.PLAIN);
            }
            // the shops along whichever of its sides are on a street
            float edge = 0.6f;
            if (z0 < bz0 + edge && x1 - x0 > 4f) front(small, r, true, z0, x0, x1, -1, tall);
            if (z1 > bz1 - edge && x1 - x0 > 4f) front(small, r, true, z1, x0, x1, 1, tall);
            if (x0 < bx0 + edge && z1 - z0 > 4f) front(small, r, false, x0, z0, z1, -1, tall);
            if (x1 > bx1 - edge && z1 - z0 > 4f) front(small, r, false, x1, z0, z1, 1, tall);
            // a ladder up the first low one on the south street
            if (!laddered && z0 < bz0 + edge && h <= 18.5f && x1 - x0 > 3f) {
                City.ladder(c, cx, z0, City.WALK_TOP, h, 0f, -1f, false);
                laddered = true;
            }
        }
        if (Tower.in(i, j)) Tower.hall(c, drum >= 0 ? wall[drum] : Street.WALLS[0], drum >= 0 ? facade[drum] : DrawList.material(DrawList.FACADE, 7));
        // up the tall ones: windows lit, air-conditioners, a crown on the biggest part of each
        if (!tall) return;
        float[] t = new float[9 * MOST];
        for (int k = 0, m = geneTowers(i, j, t); k < m; k++)
            dress(c, small, d, t, k * 9, new Random((long) t[k * 9 + 8]), t[k * 9 + 2], t[k * 9 + 3], 4.5f);
        if (in(i + 1, j)) wires(small, r, true, bx1, (i + 1) * City.CELL + City.FRONT, bz0, bz1);
        if (in(i, j + 1)) wires(small, r, false, bz1, (j + 1) * City.CELL + City.FRONT, bx0, bx1);
    }

    /**
     * The street front of a building's part along v (from u0 to u1, facing side): shop windows on
     * its ground floor in bays, a fascia over each, under neon (tall) or a warm light and a striped
     * awning now and then (the town); a blade sign off the wall in the stacks, now and then.
     */
    private static void front(DrawList small, Random r, boolean alongX, float v, float u0, float u1, int side, boolean tall) {
        if (tall) {
            shops(small, small, r, alongX, v, u0, u1, side);
            return;
        }
        float bay = 4.8f;
        int bays = Math.max(1, (int) ((u1 - u0 - 1f) / bay));
        float step = (u1 - u0 - 1f) / bays, f = v + side * 0.04f;
        for (int k = 0; k < bays; k++) {
            float u = u0 + 0.5f + (k + 0.5f) * step, hw = step * 0.5f - 0.35f;
            if (r.nextInt(3) == 0) continue;
            box(small, alongX, u, 1.6f, f, hw, 1.4f, 0.04f, 0x2A3640, DrawList.GLASS);
            box(small, alongX, u, 3.25f, f + side * 0.05f, hw, 0.12f, 0.05f, 0xFFC56A, DrawList.GLOW);
            if (r.nextInt(3) == 0) {
                // an awning over it, sloping out, in a stripe of the town's colours
                int c = AWNINGS[r.nextInt(AWNINGS.length)];
                if (alongX) small.box(u, 3.55f, f + side * 0.7f, hw + 0.1f, 0.06f, 0.7f, null, c, DrawList.material(DrawList.AWNING, 1));
                else small.box(f + side * 0.7f, 3.55f, u, 0.7f, 0.06f, hw + 0.1f, null, c, DrawList.material(DrawList.AWNING, 1));
            }
        }
    }

    /** A line of neon round a rectangle (middle x, z, half sizes) at y. */
    private static void neonRing(DrawList small, float x, float y, float z, float hx, float hz, int color) {
        small.box(x, y, z - hz, hx, 0.07f, 0.05f, null, color, DrawList.GLOW);
        small.box(x, y, z + hz, hx, 0.07f, 0.05f, null, color, DrawList.GLOW);
        small.box(x - hx, y, z, 0.05f, 0.07f, hz, null, color, DrawList.GLOW);
        small.box(x + hx, y, z, 0.05f, 0.07f, hz, null, color, DrawList.GLOW);
    }

    /**
     * A glass bridge between two towers of a block (p and q), at a storey both reach, if they face
     * each other across a gap: a floor, glass sides, a roof walked on, a band of neon under it.
     */
    private static void bridge(City.Cell c, DrawList d, DrawList small, Random r, float[] t, int p, int q) {
        float px = t[p], pz = t[p + 1], phx = t[p + 2], phz = t[p + 3];
        float qx = t[q], qz = t[q + 1], qhx = t[q + 2], qhz = t[q + 3];
        float low = Math.min(t[p + 4], t[q + 4]);
        if (low < PODIUM + 4f * STOREY) return;
        float y = PODIUM + (2 + r.nextInt((int) ((low - PODIUM) / STOREY) - 3)) * STOREY;
        float ox0 = Math.max(px - phx, qx - qhx), ox1 = Math.min(px + phx, qx + qhx);
        float oz0 = Math.max(pz - phz, qz - qhz), oz1 = Math.min(pz + phz, qz + qhz);
        float half = 1.6f, hh = 1.5f;
        int neon = NEON[r.nextInt(NEON.length)];
        if (ox1 - ox0 > 2f * half + 1f) {
            // they overlap along x: the bridge runs along z between them
            float bx = (ox0 + ox1) * 0.5f, a = Math.min(pz + phz, qz + qhz), b = Math.max(pz - phz, qz - qhz);
            if (b - a < 1f) return;
            float bz = (a + b) * 0.5f, len = (b - a) * 0.5f;
            d.box(bx, y + hh, bz, half, hh, len, null, 0x2C4A58, DrawList.GLASS);
            d.box(bx, y - 0.15f, bz, half + 0.15f, 0.15f, len, null, 0x4A4C52, DrawList.PLAIN);
            d.box(bx, y + 2f * hh + 0.12f, bz, half + 0.15f, 0.12f, len, null, 0x4A4C52, DrawList.PLAIN);
            small.box(bx, y - 0.34f, bz, 0.05f, 0.05f, len, null, neon, DrawList.GLOW);
            c.wall(bx - half - 0.15f, a, bx + half + 0.15f, b, y + 2f * hh + 0.24f, y - 0.3f);
        } else if (oz1 - oz0 > 2f * half + 1f) {
            float bz = (oz0 + oz1) * 0.5f, a = Math.min(px + phx, qx + qhx), b = Math.max(px - phx, qx - qhx);
            if (b - a < 1f) return;
            float bx = (a + b) * 0.5f, len = (b - a) * 0.5f;
            d.box(bx, y + hh, bz, len, hh, half, null, 0x2C4A58, DrawList.GLASS);
            d.box(bx, y - 0.15f, bz, len, 0.15f, half + 0.15f, null, 0x4A4C52, DrawList.PLAIN);
            d.box(bx, y + 2f * hh + 0.12f, bz, len, 0.12f, half + 0.15f, null, 0x4A4C52, DrawList.PLAIN);
            small.box(bx, y - 0.34f, bz, len, 0.05f, 0.05f, null, neon, DrawList.GLOW);
            c.wall(a, bz - half - 0.15f, b, bz + half + 0.15f, y + 2f * hh + 0.24f, y - 0.3f);
        }
    }

    /**
     * Wires over a street (running along x if alongX, else along z), from the podium's edge at v0
     * to the next one's at v1, between u0 and u1: a few, each sagging in four pieces, a lantern of
     * neon hung from one now and then.
     */
    private static void wires(DrawList small, Random r, boolean alongX, float v0, float v1, float u0, float u1) {
        int n = 3 + r.nextInt(4);
        for (int k = 0; k < n; k++) {
            float u = u0 + 2f + r.nextFloat() * (u1 - u0 - 4f), y = 6.2f + r.nextFloat() * 1.8f, sag = 0.8f + r.nextFloat() * 0.9f;
            float prevV = v0, prevY = y;
            for (int s = 1; s <= 4; s++) {
                float t = s / 4f, v = v0 + (v1 - v0) * t, wy = y - sag * 4f * t * (1f - t);
                float dv = v - prevV, dy = wy - prevY, mv = (v + prevV) * 0.5f, my = (wy + prevY) * 0.5f;
                float len = (float) Math.sqrt(dv * dv + dy * dy) * 0.5f;
                float[] f = alongX ? Canal.along(dv, dy, 0f) : Canal.along(0f, dy, dv);
                small.box(alongX ? mv : u, my, alongX ? u : mv, 0.025f, 0.025f, len, f, 0x1A1A1E, DrawList.PLAIN);
                prevV = v;
                prevY = wy;
            }
            if (r.nextInt(3) == 0) {
                float lv = (v0 + v1) * 0.5f, ly = y - sag - 0.5f;
                small.box(alongX ? lv : u, ly, alongX ? u : lv, 0.22f, 0.3f, 0.22f, null, NEON[r.nextInt(NEON.length)], DrawList.GLOW);
            }
        }
    }

    /** A box along a face: u along it, v across, as alongX says which is x. */
    private static void box(DrawList d, boolean alongX, float u, float y, float v, float hu, float hy, float hv, int color, int material) {
        if (alongX) d.box(u, y, v, hu, hy, hv, null, color, material);
        else d.box(v, y, u, hv, hy, hu, null, color, material);
    }

    // ---- the skyline, past the cells' reach ----

    private static float[] sky;

    /**
     * The quarter's towers as plain shafts, with the lights on their masts, for the cells out of
     * the reach of the eye at (x, z) (reach cells about it): so the skyline stands over the town
     * from anywhere.
     */
    static void skyline(DrawList d, float x, float z, int reach) {
        if (sky == null) {
            float[] all = new float[9 * MOST * (I1 - I0 + 1) * (J1 - J0 + 1)];
            float[] t = new float[9 * MOST];
            int m = 0;
            for (int j = J0; j <= J1; j++)
                for (int i = I0; i <= I1; i++) {
                    int n = towers(i, j, t);
                    for (int k = 0; k < n; k++) {
                        System.arraycopy(t, k * 9, all, m * 9, 9);
                        all[m * 9 + 7] = i * 1000 + j;   // its cell, kept where the crown was
                        m++;
                    }
                }
            sky = java.util.Arrays.copyOf(all, m * 9);
        }
        int ci = (int) Math.floor(x / City.CELL), cj = (int) Math.floor(z / City.CELL);
        for (int o = 0; o < sky.length; o += 9) {
            int cell = (int) sky[o + 7], i = cell / 1000, j = cell % 1000;
            float dx = (i + 0.5f) * City.CELL - x, dz = (j + 0.5f) * City.CELL - z;
            // drawn by the cell itself when it is in reach (see City.draw)
            if (Math.abs(i - ci) <= reach && Math.abs(j - cj) <= reach && dx * dx + dz * dz <= (reach + 0.5f) * (reach + 0.5f) * City.CELL * City.CELL)
                continue;
            float tx = sky[o], tz = sky[o + 1], hx = sky[o + 2], hz = sky[o + 3], lower = sky[o + 4], top = sky[o + 5];
            int wall = (int) sky[o + 6];
            d.box(tx, lower * 0.5f, tz, hx, lower * 0.5f, hz, null, Street.scale(wall, 0.8f), DrawList.PLAIN);
            if (top > lower + 0.1f)
                d.box(tx, (lower + top) * 0.5f, tz, hx - SETBACK, (top - lower) * 0.5f, hz - SETBACK, null, Street.scale(wall, 0.85f), DrawList.PLAIN);
            d.box(tx, top + 0.4f, tz, 0.4f, 0.4f, 0.4f, null, 0xFF2A1E, DrawList.GLOW);
        }
    }
}
