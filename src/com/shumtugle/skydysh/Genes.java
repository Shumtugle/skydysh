package com.shumtugle.skydysh;

/**
 * The genes of blocks: the ground plans of real and drawn town blocks, each cut to the size of a
 * block's inside (46 m square), turned to the grid of its streets and laid out in rectangles of
 * a metre's grain, every rectangle a part of one of its buildings, every building its height.
 * The seed picks one for a block and builds it in the town's own way: so the blocks are as many
 * as there are genes, turned and mirrored, and none is a grid cut in four.
 *
 * Three kinds: TALL (towers, for the stacks), MID (five to nine storeys), LOW (two to four).
 * A gene's source is kept: those drawn from the open map of the world carry its credit (see
 * credit), those drawn for the game do not.
 *
 * The file: "GENE", a count; then each gene: its kind, its source, how many buildings, how many
 * rectangles (two bytes each); its buildings' heights in tenths of a metre; its rectangles, x0,
 * z0, x1, z1 in metres from the block's south-west corner and the building's number, a byte each.
 */
final class Genes {
    private Genes() {
    }

    static final int TALL = 0, MID = 1, LOW = 2;
    /** The size of a gene's square, metres. */
    static final int SIZE = 46;
    /** What the open map's genes ask to be credited with, shown where the game names its sources. */
    static final String CREDIT = "© OpenStreetMap contributors";

    static int[] kind = new int[0], source = new int[0];
    static float[][] heights = new float[0][];
    static byte[][] rects = new byte[0][];
    private static int[][] byKind = new int[3][0];
    private static boolean loaded;

    /** The genes read from the host's file, once. */
    static void load(World.Host host) {
        if (loaded) return;
        loaded = true;
        byte[] b = host.asset("genes.bin");
        if (b == null || b.length < 6 || b[0] != 'G' || b[1] != 'E' || b[2] != 'N' || b[3] != 'E') return;
        java.nio.ByteBuffer in = java.nio.ByteBuffer.wrap(b).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        in.position(4);
        int n = in.getShort() & 0xFFFF;
        kind = new int[n];
        source = new int[n];
        heights = new float[n][];
        rects = new byte[n][];
        int[] count = new int[3];
        for (int g = 0; g < n; g++) {
            kind[g] = in.get() & 0xFF;
            source[g] = in.get() & 0xFF;
            int nb = in.getShort() & 0xFFFF, nr = in.getShort() & 0xFFFF;
            heights[g] = new float[nb];
            for (int k = 0; k < nb; k++) heights[g][k] = (in.getShort() & 0xFFFF) / 10f;
            rects[g] = new byte[nr * 5];
            in.get(rects[g]);
            if (kind[g] < 3) count[kind[g]]++;
        }
        for (int k = 0; k < 3; k++) byKind[k] = new int[count[k]];
        int[] at = new int[3];
        for (int g = 0; g < n; g++) if (kind[g] < 3) byKind[kind[g]][at[kind[g]]++] = g;
    }

    /** How many genes of a kind there are. */
    static int count(int k) {
        return byKind[k].length;
    }

    /** The gene picked from a kind by a number (any, as from a hash). */
    static int pick(int k, long h) {
        int[] l = byKind[k];
        return l.length == 0 ? -1 : l[(int) Math.floorMod(h, (long) l.length)];
    }

    /**
     * Gene g's rectangle r laid into a block whose inside runs from (x0, z0), turned a quarter so
     * many times and mirrored or not: into out its x0, z0, x1, z1 in the world, and the building it
     * is part of.
     */
    static int rect(int g, int r, int turns, boolean mirror, float x0, float z0, float[] out) {
        byte[] b = rects[g];
        int o = r * 5;
        float a0 = b[o] & 0xFF, c0 = b[o + 1] & 0xFF, a1 = b[o + 2] & 0xFF, c1 = b[o + 3] & 0xFF;
        if (mirror) {
            float t = SIZE - a1;
            a1 = SIZE - a0;
            a0 = t;
        }
        for (int k = 0; k < (turns & 3); k++) {
            // a quarter turn about the square's middle: (x, z) to (z, SIZE - x)
            float na0 = c0, na1 = c1, nc0 = SIZE - a1, nc1 = SIZE - a0;
            a0 = na0;
            a1 = na1;
            c0 = nc0;
            c1 = nc1;
        }
        float k = (City.CELL - 2f * City.FRONT) / SIZE;
        out[0] = x0 + a0 * k;
        out[1] = z0 + c0 * k;
        out[2] = x0 + a1 * k;
        out[3] = z0 + c1 * k;
        return b[o + 4] & 0xFF;
    }

    /** How many rectangles gene g has. */
    static int rects(int g) {
        return rects[g].length / 5;
    }
}
