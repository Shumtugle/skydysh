package com.shumtugle.skydysh;

/**
 * The town's landmarks: buildings that stand each in a block of its own, on a paved court, and are
 * built by recipe rather than as rows of houses: palaces with their porticoes, round halls under
 * domes, churches with domes or with two towers, castles with round towers, a clock tower, a
 * lighthouse, a glass winter garden.
 *
 * A recipe works in the building's own frame: x across its front, y up from the ground, z out of
 * its front; meters, before the building is scaled to fit its block. The building is then turned
 * to face its street (south, toward smaller z) and set down. What is round is drawn round: drums,
 * columns and towers as rods (flat-ended cylinders), domes as balls half sunk; cones as gores of
 * tilted boards; pitched roofs as two tilted boards over a stepped attic.
 */
final class Landmark {
    // ---- what each is, and where ----
    static final int OPERA = 1, ROTUNDA = 2, WINTER_GARDEN = 3, SOUTH_PALACE = 4, MUSEUM = 5, TERRACE_PALACE = 6,
            SANDSTONE_CHURCH = 7, BASILICA = 8, COLOURED_CASTLE = 9, RIDGE_CASTLE = 10, PORT_KEEP = 11, PARK_CASTLE = 12,
            MARINA_BASILICA = 13, CLOCK_TOWER = 14, LIGHTHOUSE = 16, WHITE_CATHEDRAL = 17;

    /** The blocks the town's landmarks stand in: kind, column, row. */
    static final int[][] BLOCKS = {
        {MUSEUM, Museum.I, Museum.J}, {OPERA, 1, 6}, {ROTUNDA, -4, 6}, {WINTER_GARDEN, 2, 6}, {SOUTH_PALACE, 2, 3}, {TERRACE_PALACE, -3, 8},
        {SANDSTONE_CHURCH, -7, 6}, {BASILICA, -4, 2}, {PARK_CASTLE, 8, 2}, {MARINA_BASILICA, 8, 0}, {CLOCK_TOWER, 7, 0},
        {WHITE_CATHEDRAL, -7, 4},
    };

    /** The landmark in block (i, j), or 0. */
    static int at(int i, int j) {
        for (int[] b : BLOCKS) if (b[1] == i && b[2] == j) return b[0];
        return 0;
    }

    // ---- the colours (as the pack names them) and what each is made of ----
    static final int IVORY = 0xE2CA9E, SAND = 0xBB9062, BRICK = 0x9C4F3A, ROSE = 0xCD7866, OCHRE = 0xE0A143, WHITE = 0xE9E2C8,
            SLATE = 0x3C4B5A, COPPER = 0x4E8A72, GLASS = 0x426F7B, DARK = 0x2B292E, GOLD = 0xC9A15A, WOOD = 0x593A2E;

    private static int stuff(int colour) {
        if (colour == GLASS) return DrawList.GLASS;
        if (colour == EMBER) return DrawList.GLOW;
        if (colour == GOLD) return DrawList.GOLD;
        if (colour == WOOD) return DrawList.WOOD;
        if (colour == SLATE || colour == COPPER || colour == ROSE || colour == OCHRE || colour == DARK) return DrawList.PAINT;
        return DrawList.STONE;
    }

    // ---- the frame: where the building's middle is set, how it is turned and scaled ----
    private final DrawList d, small;
    /** What is behind the panes of the windows set now: glass, or the glow of embers. */
    private int pane = GLASS;
    /** Where its walls and roofs go for her; null when only drawn. */
    private final City.Cell cell;
    private float ox, oz, s = 1f;
    // which way it faces: south (-1: its x runs west, its z south) or north (1)
    private float f = -1f;

    private float wx(float x) {
        return ox + f * x * s;
    }

    private float wz(float z) {
        return oz + f * z * s;
    }

    // a height the recipe's ground is raised to (the terraced palace stands on its terraces)
    private float lift;

    /** A height in the recipe, in the town. */
    private float wy(float y) {
        return (y + lift) * s;
    }

    private Landmark(City.Cell c) {
        cell = c;
        d = c.boxes;
        small = c.detail;
    }

    /** Drawn into d (all of it), its walls into c if any. */
    private Landmark(DrawList d, City.Cell c) {
        cell = c;
        this.d = d;
        small = d;
    }

    // ---- the parts ----

    /** A box: its middle across and in, its foot, its whole width, height, depth (the pack's way). */
    private void box(float x, float y, float z, float w, float h, float dd, int col) {
        d.box(wx(x), wy(y + h * 0.5f), wz(z), w * 0.5f * s, h * 0.5f * s, dd * 0.5f * s, null, col, stuff(col));
    }

    private void boxSmall(float x, float y, float z, float w, float h, float dd, int col) {
        small.box(wx(x), wy(y + h * 0.5f), wz(z), w * 0.5f * s, h * 0.5f * s, dd * 0.5f * s, null, col, stuff(col));
    }

    private static final float[] UP = {0f, -1f, 0f, 1f, 0f, 0f, 0f, 0f, 1f};

    /** A drum or a column: round, from foot so high, so wide (radius), drawn out in z so much. */
    private void drum(float x, float y, float z, float h, float r, float deep, int col) {
        d.ellipsoid(wx(x), wy(y + h * 0.5f), wz(z), h * 0.5f * s, r * s, r * deep * s, UP, col, DrawList.ROD);
    }

    private void column(float x, float y, float z, float h, float r, int col) {
        small.ellipsoid(wx(x), wy(y + h * 0.5f), wz(z), h * 0.5f * s, r * s, r * s, UP, col, DrawList.ROD);
    }

    /** A dome: a ball half sunk at y, so wide, so high, drawn out in z so much; a gilt lantern on it. */
    private void dome(float x, float y, float z, float r, float h, int col, float deep) {
        d.ellipsoid(wx(x), wy(y), wz(z), r * s, h * s, r * deep * s, null, col, DrawList.MATTE);
        roof(City.Cell.DOME, x, y, z, r, r * deep, h);
        column(x, y + h * 0.88f, z, h * 0.22f, Math.max(0.2f, r * 0.08f), GOLD);
        small.ball(wx(x), wy(y + h * 1.13f), wz(z), Math.max(0.16f, r * 0.06f) * s, null, GOLD, DrawList.MATTE);
    }

    private final float[] tilt = new float[9];

    /**
     * A board from a line at its foot (fx, fy, fz) to one at its head (hx, hy, hz), as wide either
     * side of them along (ax, az), so thick: the pack's frame, turned and scaled with the rest.
     */
    private void board(DrawList to, float fx, float fy, float fz, float hx, float hy, float hz, float ax, float az, float half, float thick, int col) {
        float sx = f * (hx - fx), sy = hy - fy, sz = f * (hz - fz);
        float len = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
        if (len < 1e-4f) return;
        sx /= len;
        sy /= len;
        sz /= len;
        float bx = f * ax, bz = f * az, bl = (float) Math.sqrt(bx * bx + bz * bz);
        bx /= bl;
        bz /= bl;
        float nx = -bz * sy, ny = bz * sx - bx * sz, nz = bx * sy;
        float nl = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        tilt[0] = bx; tilt[1] = sx; tilt[2] = nx / nl;
        tilt[3] = 0f; tilt[4] = sy; tilt[5] = ny / nl;
        tilt[6] = bz; tilt[7] = sz; tilt[8] = nz / nl;
        to.box(wx((fx + hx) * 0.5f), wy((fy + hy) * 0.5f), wz((fz + hz) * 0.5f), half * s, len * 0.5f * s, thick * 0.5f * s, tilt.clone(), col, stuff(col));
    }

    /** A roof that is not flat, from y up, to be stood on: its kind as the cell keeps it, its half sizes, its rise. */
    private void roof(int kind, float x, float y, float z, float hx, float hz, float rise) {
        if (cell == null || Math.min(hx, hz) * s < 0.8f) return;
        cell.roof(kind, wx(x), wz(z), hx * s, hz * s, wy(y), rise * s);
    }

    /** A pitched roof from y, its ridge along z: so wide, so high, so long; under the two boards an attic in steps too low to show through them. */
    private void gable(float x, float y, float z, float w, float h, float dd, int col) {
        float half = w * 0.5f, thick = 0.22f, over = thick * 0.5f * (float) Math.sqrt(1f + h * h / (half * half));
        int n = Math.max(3, Math.min(24, (int) Math.ceil(h * 0.5f / (over * 0.8f))));
        for (int k = 0; k < n; k++)
            box(x, y + h * k / n, z, w * (1f - (k + 0.5f) / n), h / n, dd - 0.2f, col == GLASS ? IVORY : col);
        for (int e = -1; e <= 1; e += 2)
            board(d, x + e * half, y, z, x, y + h, z, 0f, 1f, dd * 0.5f, thick, col);
        roof(City.Cell.RIDGE_Z, x, y + over, z, half, dd * 0.5f, h);
    }

    /** A cone: from a ring at y so wide up to its point so high, in gores; a gilt finial. */
    private void cone(float x, float y, float z, float r, float h, int col, int n) {
        for (int k = 0; k < n; k++) {
            double a = (k + 0.5) * 2 * Math.PI / n;
            float co = (float) Math.cos(a), si = (float) Math.sin(a);
            for (int band = 0; band < 3; band++) {
                float t0 = band / 3f, t1 = (band + 1) / 3f, r0 = r * (1f - t0), r1 = r * (1f - t1);
                float half = (float) Math.tan(Math.PI / n) * (r0 + r1) * 0.5f * 1.08f;
                board(d, x + co * r0, y + h * t0, z + si * r0, x + co * r1, y + h * t1, z + si * r1, -si, co, half, 0.12f, col);
            }
        }
        roof(City.Cell.CONE, x, y, z, r, r, h);
        column(x, y + h * 0.95f, z, h * 0.18f, Math.max(0.06f, r * 0.05f), GOLD);
    }

    /** A window in a front: its middle across, its sill, its middle in z (the front), so wide, so high; arched on top or not. */
    private void window(float x, float y, float z, float w, float h, int trim, boolean arch) {
        boxSmall(x, y - 0.13f, z, w + 0.27f, h + (arch ? 0.13f : 0.26f), 0.23f, trim);
        boxSmall(x, y, z + 0.13f, w, h, 0.10f, pane);
        boxSmall(x, y, z + 0.2f, 0.065f, h, 0.06f, trim);
        boxSmall(x, y - 0.16f, z + 0.13f, w + 0.40f, 0.14f, 0.38f, trim);
        if (arch) {
            // the round head: stepped glass, a ring of the trim round it
            for (int k = 0; k < 3; k++) {
                float dy = w * 0.5f * k / 3f, open = (float) Math.sqrt(Math.max(0f, w * w * 0.25f - dy * dy));
                boxSmall(x, y + h + dy, z + 0.13f, open * 2f, w * 0.5f / 3f + 0.01f, 0.10f, pane);
            }
            for (int k = 0; k <= 6; k++) {
                double t = Math.PI * k / 6;
                float co = (float) Math.cos(t), si = (float) Math.sin(t), rr = w * 0.5f + 0.07f;
                boxSmall(x + co * rr, y + h + si * rr - 0.08f, z + 0.13f, 0.18f, 0.16f, 0.2f, trim);
            }
        }
    }

    /** A portico of so many columns: so wide, its front at z, from y, so high; a pediment on it. */
    private void portico(float w, float z, float y, float h, int cols, int trim) {
        box(0f, y - 0.2f, z, w + 0.6f, 0.2f, 3.8f, trim);
        plinth(0f, z, w + 0.6f, 3.8f, y);
        box(0f, y + h, z, w, 0.4f, 3.5f, trim);
        if (cell != null) slab(-w * 0.5f, z - 1.75f, w * 0.5f, z + 1.75f, wy(y + h + 0.4f), wy(y + h));
        for (int i = 0; i < cols; i++) {
            float x = (w - 1.1f) * (i / (float) (cols - 1) - 0.5f);
            box(x, y, z + 1.25f, 0.72f, 0.24f, 0.72f, trim);
            column(x, y + 0.24f, z + 1.25f, h - 0.48f, 0.26f, trim);
            box(x, y + h - 0.24f, z + 1.25f, 0.68f, 0.24f, 0.68f, trim);
        }
        gable(0f, y + h + 0.4f, z, w, 1.5f, 3.6f, trim);
    }

    /** Steps up to it: so many, each 0.19 higher and 0.45 back from the one before, from z out. */
    private void stair(float x, float z, float w, int n, int trim) {
        for (int i = 0; i < n; i++) {
            box(x, 0f, z - i * 0.45f, w, (i + 1) * 0.19f, 0.45f, trim);
            float zz = z - i * 0.45f;
            wall(x - w * 0.5f, zz - 0.225f, x + w * 0.5f, zz + 0.225f, (i + 1) * 0.19f);
        }
    }

    /** In her way: a footprint in the building's frame, up to so high. */
    private void wall(float x0, float z0, float x1, float z1, float top) {
        if (cell == null) return;
        float ax = wx(x0), bx = wx(x1), az = wz(z0), bz = wz(z1);
        cell.wall(Math.min(ax, bx), Math.min(az, bz), Math.max(ax, bx), Math.max(az, bz), wy(top) + City.WALK_TOP);
    }

    /** The low base a building stands on, drawn wider than its walls: a step up, not a thing to wade in. */
    private void plinth(float x, float z, float w, float dd, float top) {
        if (cell != null) slab(x - w * 0.5f, z - dd * 0.5f, x + w * 0.5f, z + dd * 0.5f, Math.max(City.WALK_TOP, wy(top)), 0f);
    }

    /** The same, round: a square across it and one turned narrow either way. */
    private void round(float x, float z, float rx, float rz, float top) {
        wall(x - rx * 0.98f, z - rz * 0.42f, x + rx * 0.98f, z + rz * 0.42f, top);
        wall(x - rx * 0.42f, z - rz * 0.98f, x + rx * 0.42f, z + rz * 0.98f, top);
        wall(x - rx * 0.72f, z - rz * 0.72f, x + rx * 0.72f, z + rz * 0.72f, top);
    }

    /** A body she may stand on top of: its footprint and its roof, registered as the town's houses are. */
    private void house(float x, float z, float w, float dd, float top) {
        wall(x - w * 0.5f, z - dd * 0.5f, x + w * 0.5f, z + dd * 0.5f, top);
        if (cell != null) cell.house(wx(x), wz(z), w * 0.5f * s, dd * 0.5f * s, wy(top) + City.WALK_TOP, 0f, -1f, 0f);
    }

    // ---- the recipes ----

    /** A palace: a plinth, a body with bands of the trim, two rows of windows front and back, a pitched roof; a portico or a balcony. */
    private void palace(float w, float dd, float h, int wall, int trim, int roof, int bays, boolean porch, boolean balcony) {
        box(0f, 0f, 0f, w + 0.8f, 0.55f, dd + 0.8f, trim);
        plinth(0f, 0f, w + 0.8f, dd + 0.8f, 0.55f);
        box(0f, 0.55f, 0f, w, h - 0.55f, dd, wall);
        for (float y : new float[]{h * 0.39f, h * 0.69f, h})
            box(0f, y, 0f, w + 0.42f, 0.26f, dd + 0.42f, trim);
        float ww = w < 25f ? 0.95f : 1.24f;
        for (int row = 0; row < 2; row++)
            for (int i = 0; i < bays; i++) {
                float x = w * 0.86f * (i / (float) (bays - 1) - 0.5f);
                if (Math.abs(x) < 1.4f && row == 0) continue;
                window(x, h * (0.45f + 0.3f * row), dd * 0.5f, ww, h * 0.135f, trim, row == 1);
            }
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 3; i++) box(side * (w * 0.5f + 0.05f), h * 0.51f, (i - 1) * dd * 0.28f, 0.16f, h * 0.17f, 1f, GLASS);
            box(side * w * 0.43f, h + 0.2f, -dd * 0.2f, 1.3f, 1.55f, 1.4f, trim);
        }
        gable(0f, h + 0.25f, 0f, w + 0.35f, h * 0.24f, dd + 0.45f, roof);
        window(0f, 0.52f, dd * 0.5f, 2f, h * 0.3f, trim, true);
        boxSmall(0f, 0.52f, dd * 0.5f + 0.16f, 1.9f, h * 0.3f - 0.05f, 0.06f, WOOD);
        if (porch) {
            portico(w * 0.51f, dd * 0.5f + 0.85f, 0.75f, h * 0.51f, 6, trim);
            stair(0f, dd * 0.5f + 3.1f, w * 0.54f, 4, trim);
        }
        if (balcony) {
            float z = dd * 0.5f + 1.25f;
            box(0f, h * 0.37f, z, w * 0.55f, 0.36f, 2.5f, trim);
            box(0f, h * 0.37f + 0.98f, z + 1.2f, w * 0.55f, 0.17f, 0.17f, trim);
            for (int i = 0; i < 13; i++) boxSmall((i - 6) * w * 0.043f, h * 0.37f + 0.35f, z + 1.2f, 0.13f, 0.63f, 0.18f, trim);
        }
        house(0f, 0f, w, dd, h + 0.25f);
    }

    /** The museum's own colours: its walls, its dome's glazed tiles, light and dark, its roofs. */
    private static final int HONEY = 0xDDB57C, TILE = 0x2C5FA6, TILE_LIGHT = 0x6FA0D8, TILE_DARK = 0x1E4583, ROOF = 0xB5573A,
            EMBER = 0x7E2812, CHAR = 0x1B1614, SOOT = 0x4A3A30;

    /**
     * The museum: a tall hall under a dome of blue glazed tiles, its door in a stone front of two
     * tiers up a few steps; west of it a long gallery, a balcony along its upper floor on the
     * square, and at its far corner a tower with a tiled cap. Its roofs are flat, behind a parapet.
     */
    private void museum() {
        boolean burnt = Museum.burnt;
        float hx = -(Museum.DOME_X - Museum.X), hw = Museum.HALL_HALF * 2f, hd = Museum.HALL_DEEP * 2f, hh = Museum.HALL_HIGH, hz = Museum.HALL_DEEP;
        float w0 = Museum.WING_X0, w1 = Museum.WING_X1, z0 = Museum.WING_Z0, z1 = Museum.WING_Z1, wh = Museum.WING_HIGH;
        float wx = (w0 + w1) * 0.5f, ww = w1 - w0, wz = (z0 + z1) * 0.5f, wd = z1 - z0;
        // the gallery: plinth, body, the floor's band and the cornice, a parapet round its flat roof
        box(wx, 0f, wz, ww + 0.5f, 0.7f, wd + 0.5f, IVORY);
        box(wx, 0.7f, wz, ww, wh - 0.7f, wd, HONEY);
        box(wx, Museum.BALCONY_Y - 0.55f, wz, ww + 0.3f, 0.3f, wd + 0.3f, IVORY);
        box(wx, wh - 0.35f, wz, ww + 0.7f, 0.35f, wd + 0.7f, IVORY);
        box(wx, wh, wz, ww + 0.1f, 0.06f, wd + 0.1f, ROOF);
        parapet(w0, w1, z0, z1, wh);
        // the hall
        box(hx, 0f, 0f, hw + 0.6f, 0.9f, hd + 0.6f, IVORY);
        box(hx, 0.9f, 0f, hw, hh - 0.9f, hd, HONEY);
        box(hx, wh - 0.35f, 0f, hw + 0.35f, 0.3f, hd + 0.35f, IVORY);
        box(hx, hh - 0.4f, 0f, hw + 0.8f, 0.4f, hd + 0.8f, IVORY);
        box(hx, hh, 0f, hw + 0.1f, 0.06f, hd + 0.1f, ROOF);
        parapet(hx - hw * 0.5f, hx + hw * 0.5f, -hd * 0.5f, hd * 0.5f, hh);
        for (int e = -1; e <= 1; e += 2)
            for (int q = -1; q <= 1; q += 2) {
                box(hx + e * (hw * 0.5f - 0.35f), 0.9f, q * (hd * 0.5f - 0.35f), 1.1f, hh - 1.3f, 1.1f, IVORY);
                urn(hx + e * (hw * 0.5f - 0.4f), hh + 0.95f, q * (hd * 0.5f - 0.4f));
            }
        // the tower at the gallery's far corner
        float tx = w1 - 2.6f, tz = z1 - 2.4f, th = 15f;
        box(tx, 0f, tz, 6.2f, 0.7f, 6.2f, IVORY);
        box(tx, 0.7f, tz, 5.6f, th - 0.7f, 5.6f, HONEY);
        box(tx, wh - 0.35f, tz, 6.1f, 0.35f, 6.1f, IVORY);
        box(tx, th - 0.3f, tz, 6.4f, 0.35f, 6.4f, IVORY);
        drum(tx, th + 0.05f, tz, 0.9f, 2.45f, 1f, IVORY);
        dome(tx, th + 0.9f, tz, 2.3f, 2.4f, TILE, 1f);
        for (int e = -1; e <= 1; e += 2) for (int q = -1; q <= 1; q += 2) urn(tx + e * 2.6f, th + 0.55f, tz + q * 2.6f);
        window(tx, wh + 0.9f, tz + 2.8f, 1.1f, 1.6f, IVORY, true);
        window(tx, 1.7f, tz + 2.8f, 1.2f, 2f, IVORY, false);
        window(tx, Museum.BALCONY_Y + 0.7f, tz + 2.8f, 1.2f, 2.4f, IVORY, true);
        // the gallery's front: a row of windows below, tall arched ones above, the middle one the balcony's door
        float bm = (Museum.BALCONY_X0 + Museum.BALCONY_X1) * 0.5f;
        for (int k = -3; k <= 3; k++) {
            float x = bm + k * 2.75f;
            window(x, 1.7f, z1, 1.2f, 2f, IVORY, false);
            // (embers behind the upper glass, nearest the hall the most)
            pane = burnt && k < 2 ? EMBER : GLASS;
            window(x, Museum.BALCONY_Y + (k == 0 ? 0.06f : 0.7f), z1, k == 0 ? 1.7f : 1.25f, k == 0 ? 3.1f : 2.6f, IVORY, true);
        }
        pane = GLASS;
        for (int e = -1; e <= 1; e += 2) boxSmall(bm + e * 0.42f, Museum.BALCONY_Y + 0.05f, z1 + 0.2f, 0.78f, 1.1f, 0.07f, WOOD);
        // the balcony on its corbels, a balustrade round it
        float b0 = Museum.BALCONY_X0, b1 = Museum.BALCONY_X1, by = Museum.BALCONY_Y, bo = Museum.BALCONY_OUT, bw = b1 - b0;
        box(bm, by - 0.32f, z1 + bo * 0.5f, bw, 0.32f, bo, IVORY);
        for (int k = 0; k <= 5; k++) {
            float x = b0 + 0.5f + (bw - 1f) * k / 5f;
            box(x, by - 0.75f, z1 + 0.8f, 0.36f, 0.45f, 1.6f, IVORY);
            box(x, by - 1.25f, z1 + 0.4f, 0.36f, 0.55f, 0.8f, IVORY);
        }
        rail(b0, b1, z1 + bo - 0.14f, by);
        for (int e = 0; e < 2; e++) {
            float x = e == 0 ? b0 + 0.12f : b1 - 0.12f;
            box(x, by + 0.86f, z1 + bo * 0.5f, 0.2f, 0.14f, bo, IVORY);
            for (int k = 0; k < 4; k++) column(x, by, z1 + 0.3f + k * 0.5f, 0.88f, 0.07f, IVORY);
        }
        // the sides and the back: plain windows in stone
        for (int k = 0; k < 6; k++) {
            float x = w0 + 3f + k * 4.4f;
            for (int row = 0; row < 2; row++) pane(x, row == 0 ? 1.7f : by + 0.7f, z0, 1.2f, row == 0 ? 2f : 2.8f, 0);
        }
        for (int k = 0; k < 3; k++)
            for (int row = 0; row < 2; row++) pane(w1, row == 0 ? 1.7f : by + 0.7f, z0 + 2.2f + k * 3.4f, 1.2f, row == 0 ? 2f : 2.8f, 1);
        if (burnt) pane = EMBER;
        for (int k = -1; k <= 1; k++) {
            pane(hx - hw * 0.5f, 3f, k * 6.5f, 1.4f, 5f, -1);
            pane(hx + k * 4.6f, 3f, -hd * 0.5f, 1.4f, 5f, 0);
        }
        if (burnt) blownDoor(hx, hz);
        else door(hx, hz);
        drumAndDome(hx, hh, burnt);
        pane = GLASS;
        // where she may stand and what is in her way
        house(wx, wz, ww, wd, wh + 0.06f);
        house(hx, 0f, hw, hd, hh + 0.06f);
        house(tx, tz, 5.6f, 5.6f, th);
        round(hx, 0f, Museum.DRUM_R, Museum.DRUM_R, hh + Museum.DRUM_HIGH);
        roof(City.Cell.DOME, hx, hh + Museum.DRUM_HIGH, 0f, Museum.DOME_R, Museum.DOME_R, Museum.DOME_HIGH);
        if (cell != null) {
            float up = City.WALK_TOP;
            slab(b0, z1, b1, z1 + bo, by + up, by - 0.4f + up);
            slab(b0, z1 + bo - 0.25f, b1, z1 + bo, by + 1f + up, by + up);
            slab(b0, z1, b0 + 0.2f, z1 + bo, by + 1f + up, by + up);
            slab(b1 - 0.2f, z1, b1, z1 + bo, by + 1f + up, by + up);
            // two trees in the court behind
            java.util.Random r = new java.util.Random(71L);
            for (int e = -1; e <= 1; e += 2) {
                float x = Museum.X + e * 17f, z = Museum.J * City.CELL + City.CELL - 13f;
                Garden.tree(cell.detail, r, x, City.WALK_TOP, z, 5f + r.nextFloat());
                cell.wall(x - 0.3f, z - 0.3f, x + 0.3f, z + 0.3f, City.WALK_TOP + 3f);
            }
        }
    }

    /** A thing of a floor's thickness in her way: its footprint in the building's frame, its top and its foot in the town. */
    private void slab(float x0, float z0, float x1, float z1, float top, float bottom) {
        float ax = wx(x0), bx = wx(x1), az = wz(z0), bz = wz(z1);
        cell.wall(Math.min(ax, bx), Math.min(az, bz), Math.max(ax, bx), Math.max(az, bz), top, bottom);
    }

    /** A low parapet round a flat roof. */
    private void parapet(float x0, float x1, float z0, float z1, float y) {
        float mx = (x0 + x1) * 0.5f, mz = (z0 + z1) * 0.5f, w = x1 - x0, dd = z1 - z0;
        for (int e = -1; e <= 1; e += 2) {
            box(mx, y, mz + e * (dd * 0.5f - 0.1f), w + 0.3f, 0.5f, 0.3f, IVORY);
            box(mx + e * (w * 0.5f - 0.1f), y, mz, 0.3f, 0.5f, dd + 0.3f, IVORY);
        }
    }

    /** A stone urn on its foot. */
    private void urn(float x, float y, float z) {
        boxSmall(x, y - 0.5f, z, 0.7f, 0.5f, 0.7f, IVORY);
        column(x, y, z, 0.3f, 0.14f, IVORY);
        small.ellipsoid(wx(x), wy(y + 0.6f), wz(z), 0.32f * s, 0.4f * s, 0.32f * s, null, IVORY, DrawList.MATTE);
    }

    /** A balustrade along x at z, its foot at y. */
    private void rail(float x0, float x1, float z, float y) {
        box((x0 + x1) * 0.5f, y + 0.86f, z, x1 - x0, 0.14f, 0.24f, IVORY);
        box((x0 + x1) * 0.5f, y, z, x1 - x0, 0.1f, 0.24f, IVORY);
        int n = Math.round((x1 - x0) / 0.42f);
        for (int k = 0; k <= n; k++) {
            float x = x0 + 0.12f + (x1 - x0 - 0.24f) * k / n;
            if (k % 6 == 0) boxSmall(x, y + 0.1f, z, 0.26f, 0.76f, 0.26f, IVORY);
            else column(x, y + 0.1f, z, 0.76f, 0.07f, IVORY);
        }
    }

    /** A window in the back (side 0) or in a side (1 to the west, -1 to the east): its middle, its sill, so wide, so high. */
    private void pane(float x, float y, float z, float w, float h, int side) {
        if (side == 0) {
            boxSmall(x, y - 0.15f, z - 0.03f, w + 0.36f, h + 0.3f, 0.2f, IVORY);
            boxSmall(x, y, z - 0.12f, w, h, 0.08f, pane);
            boxSmall(x, y, z - 0.17f, 0.07f, h, 0.05f, IVORY);
        } else {
            boxSmall(x + side * 0.03f, y - 0.15f, z, 0.2f, h + 0.3f, w + 0.36f, IVORY);
            boxSmall(x + side * 0.12f, y, z, 0.08f, h, w, pane);
            boxSmall(x + side * 0.17f, y, z, 0.05f, h, 0.07f, IVORY);
        }
    }

    /** The museum's door in its stone front: steps, a landing, pairs of columns either side of an arched door, a second tier with a round window under a gable. */
    private void door(float x, float z) {
        float y = Museum.LANDING, half = Museum.DOOR_HALF, high = Museum.DOOR_HIGH;
        stair(x, z + 2.75f, 8.4f, 3, IVORY);
        box(x, 0f, z + 0.72f, 8.4f, y, 1.7f, IVORY);
        wall(x - 4.2f, z - 0.1f, x + 4.2f, z + 1.6f, y);
        // the wall of the front, proud of the hall's
        box(x, y, z + 0.1f, 9.4f, 7.4f, 0.5f, IVORY);
        wall(x - 4.7f, z - 0.15f, x + 4.7f, z + 0.35f, y + 7.4f);
        // the door: two leaves of studded wood under a fan, a ring of stones round the arch
        for (int e = -1; e <= 1; e += 2) {
            box(x + e * half * 0.5f, y, z + 0.4f, half - 0.03f, high, 0.12f, WOOD);
            for (int r = 0; r < 3; r++) boxSmall(x + e * half * 0.5f, y + 0.3f + r * 1.1f, z + 0.47f, half - 0.4f, 0.8f, 0.05f, 0x6E4A36);
            boxSmall(x + e * 0.16f, y + 1.55f, z + 0.52f, 0.1f, 0.3f, 0.08f, GOLD);
        }
        for (int k = 0; k < 5; k++) {
            float dy = half * k / 5f, open = (float) Math.sqrt(half * half - dy * dy);
            box(x, y + high + dy, z + 0.4f, open * 2f, half / 5f + 0.01f, 0.1f, DARK);
        }
        for (int k = 1; k < 6; k++) {
            double t = Math.PI * k / 6;
            board(small, x, y + high, z + 0.47f, x + (float) Math.cos(t) * half, y + high + (float) Math.sin(t) * half, z + 0.47f, 0f, 1f, 0.03f, 0.07f, GOLD);
        }
        for (int k = 0; k <= 12; k++) {
            double t = Math.PI * k / 12;
            float rr = half + 0.2f;
            box(x + (float) Math.cos(t) * rr, y + high + (float) Math.sin(t) * rr - 0.2f, z + 0.42f, 0.42f, 0.42f, k == 6 ? 0.5f : 0.32f, SAND);
        }
        // the columns in pairs on their feet, the beam over them
        for (int e = -1; e <= 1; e += 2) {
            box(x + e * 3.15f, y, z + 1f, 2f, 1f, 1.1f, IVORY);
            for (int q = -1; q <= 1; q += 2) {
                column(x + e * 3.15f + q * 0.52f, y + 1f, z + 1.05f, 4.9f, 0.3f, SAND);
                box(x + e * 3.15f + q * 0.52f, y + 5.9f, z + 1.05f, 0.76f, 0.26f, 0.76f, IVORY);
            }
            wall(x + e * 3.15f - 1f, z, x + e * 3.15f + 1f, z + 1.55f, y + 6.2f);
        }
        box(x, y + 6.16f, z + 0.8f, 9f, 0.7f, 1.7f, IVORY);
        box(x, y + 6.86f, z + 0.9f, 9.5f, 0.24f, 2f, IVORY);
        // the second tier: a round window between two columns, a gable over it
        float ty = y + 7.1f;
        box(x, ty, z + 0.25f, 4.6f, 3.6f, 0.6f, IVORY);
        for (int k = 0; k < 12; k++) {
            double t = 2 * Math.PI * k / 12;
            boxSmall(x + (float) Math.cos(t) * 1.05f, ty + 1.75f + (float) Math.sin(t) * 1.05f - 0.17f, z + 0.6f, 0.42f, 0.34f, 0.2f, SAND);
        }
        for (int k = -3; k <= 3; k++) {
            float dy = k * 0.27f, open = (float) Math.sqrt(1f - dy * dy);
            boxSmall(x, ty + 1.75f + dy - 0.14f, z + 0.57f, open * 2f, 0.28f, 0.1f, TILE);
        }
        for (int e = -1; e <= 1; e += 2) {
            column(x + e * 1.9f, ty + 0.1f, z + 0.85f, 3.2f, 0.2f, SAND);
            urn(x + e * 3.9f, ty + 0.5f, z + 0.9f);
        }
        box(x, ty + 3.4f, z + 0.55f, 5.2f, 0.3f, 1.3f, IVORY);
        gable(x, ty + 3.7f, z + 0.5f, 5f, 1.2f, 1.2f, IVORY);
    }

    /**
     * The door as the blast left it: the wall of the front torn open round a black hole, embers deep
     * in it, two columns down, the others standing scorched, the stones of it all in a heap over the
     * steps.
     */
    private void blownDoor(float x, float z) {
        float y = Museum.LANDING;
        java.util.Random q = new java.util.Random(41L);
        stair(x, z + 2.75f, 8.4f, 3, IVORY);
        box(x, 0f, z + 0.72f, 8.4f, y, 1.7f, IVORY);
        wall(x - 4.2f, z - 0.1f, x + 4.2f, z + 1.6f, y);
        // what is left of the front's wall, either side; the hall's wall over it black with soot
        box(x - 3.6f, y, z + 0.1f, 2.2f, 5.6f, 0.5f, IVORY);
        box(x + 3.9f, y, z + 0.1f, 1.6f, 3.4f, 0.5f, IVORY);
        for (int k = 0; k < 9; k++) {
            float w = 1.2f + q.nextFloat() * 1.8f, up = y + 4.4f + k * 0.62f;
            box(x + (q.nextFloat() - 0.5f) * 3.4f, up, z + 0.03f + k * 0.004f, w, 1.3f, 0.06f, k % 2 == 0 ? CHAR : SOOT);
        }
        // the hole: black, wider at its foot, its edge of broken stones; embers in it
        for (int k = 0; k < 7; k++) {
            float half = 2.55f - k * k * 0.045f;
            box(x + 0.15f, y + k * 0.75f, z + 0.12f, half * 2f, 0.77f, 0.5f, CHAR);
            for (int e = -1; e <= 1; e += 2)
                box(x + 0.15f + e * (half + q.nextFloat() * 0.25f), y + k * 0.75f, z + 0.3f, 0.5f + q.nextFloat() * 0.5f, 0.6f + q.nextFloat() * 0.2f, 0.45f, k % 2 == 0 ? HONEY : IVORY);
        }
        for (int k = 0; k < 6; k++) box(x - 1.7f + k * 0.65f, y + 5.1f + q.nextFloat() * 0.4f, z + 0.3f, 0.7f, 0.5f, 0.45f, k % 2 == 0 ? HONEY : IVORY);
        for (int k = 0; k < 11; k++)
            box(x + (q.nextFloat() - 0.5f) * 3.8f, y + 0.3f + q.nextFloat() * 2.6f, z + 0.37f, 0.18f + q.nextFloat() * 0.4f, 0.09f + q.nextFloat() * 0.12f, 0.03f, EMBER);
        // the pair on one side stands, scorched, a piece of its beam on it; of the other, stumps
        box(x - 3.15f, y, z + 1f, 2f, 1f, 1.1f, IVORY);
        box(x + 3.15f, y, z + 1f, 2f, 1f, 1.1f, IVORY);
        for (int e = -1; e <= 1; e += 2) {
            column(x - 3.15f + e * 0.52f, y + 1f, z + 1.05f, 4.9f, 0.3f, e < 0 ? SAND : SOOT);
            column(x + 3.15f + e * 0.52f, y + 1f, z + 1.05f, e < 0 ? 0.9f : 1.9f, 0.3f, SOOT);
        }
        box(x - 3.2f, y + 5.9f, z + 0.9f, 2.3f, 0.8f, 1.6f, IVORY);
        wall(x - 4.2f, z, x - 2.1f, z + 1.55f, y + 6.2f);
        wall(x + 2.1f, z, x + 4.2f, z + 1.55f, y + 2.4f);
        // the round window over it, blown in
        for (int k = -3; k <= 3; k++) {
            float dy = k * 0.27f, open = (float) Math.sqrt(1f - dy * dy);
            boxSmall(x, y + 8.85f + dy - 0.14f, z + 0.12f, open * 2f, 0.28f, 0.1f, k < 0 ? EMBER : CHAR);
        }
        // the heap over the steps and out on the court: blocks, drums of the columns, a leaf of the door
        for (int k = 0; k < 46; k++) {
            float out = q.nextFloat() * q.nextFloat() * 5.2f, side = (q.nextFloat() - 0.5f) * (7.5f - out * 0.5f), s = (0.55f - out * 0.06f) * (0.5f + q.nextFloat());
            float foot = Math.max(0f, 1.5f - out * 0.55f) * q.nextFloat() + (out < 1.7f ? y : 0f);
            float a = q.nextFloat() * 3.14f, lx = (float) Math.cos(a), lz = (float) Math.sin(a), px = x + side, pz = z + 0.6f + out;
            board(d, px - lx * s, foot + s * 0.4f, pz - lz * s, px + lx * s, foot + s * (0.3f + q.nextFloat() * 0.6f), pz + lz * s, -lz, lx, s * 0.55f, s * 0.8f,
                    k % 5 == 0 ? SAND : k % 5 == 1 ? SOOT : k % 5 == 2 ? HONEY : IVORY);
        }
        board(d, x - 1.2f, 0.5f, z + 4.4f, x + 1.9f, 1.3f, z + 3.4f, 0.3f, 1f, 0.75f, 0.13f, WOOD);
        wall(x - 3f, z + 0.4f, x + 3f, z + 2.6f, y + 1.3f);
    }

    /** The museum's drum with its windows, the dome of blue tiles with its ribs, and the lantern on it. */
    private void drumAndDome(float x, float y, boolean burnt) {
        float r = Museum.DRUM_R, h = Museum.DRUM_HIGH, dr = Museum.DOME_R, dh = Museum.DOME_HIGH;
        drum(x, y, 0f, h, r, 1f, HONEY);
        drum(x, y, 0f, 0.4f, r + 0.35f, 1f, IVORY);
        drum(x, y + h - 0.45f, 0f, 0.5f, r + 0.3f, 1f, IVORY);
        for (int k = 0; k < 16; k++) {
            float a = k * (float) (Math.PI / 8), ca = (float) Math.cos(a), sa = (float) Math.sin(a);
            if ((k & 1) == 0) {
                // a window, its glass dark, in stone
                board(d, x + ca * (r + 0.02f), y + 0.7f, sa * (r + 0.02f), x + ca * (r + 0.02f), y + 3.5f, sa * (r + 0.02f), -sa, ca, 0.85f, 0.24f, IVORY);
                board(d, x + ca * (r + 0.1f), y + 0.95f, sa * (r + 0.1f), x + ca * (r + 0.1f), y + 3.2f, sa * (r + 0.1f), -sa, ca, 0.58f, 0.2f, pane);
            } else {
                float cx = x + ca * (r + 0.15f), cz = sa * (r + 0.15f);
                d.ellipsoid(wx(cx), wy(y + 0.4f + (h - 0.9f) * 0.5f), wz(cz), (h - 0.9f) * 0.5f * s, 0.3f * s, 0.3f * s, UP, IVORY, DrawList.ROD);
            }
        }
        float dy = y + h;
        d.ellipsoid(wx(x), wy(dy), wz(0f), dr * s, dh * s, dr * s, null, TILE, DrawList.MATTE);
        // the ribs from the drum to the lantern; between them glazed tiles, lighter and darker, in rings
        for (int k = 0; k < 8; k++) {
            float a = (k + 0.5f) * (float) (Math.PI / 4), ca = (float) Math.cos(a), sa = (float) Math.sin(a);
            for (int q = 0; q < 6; q++) {
                double p0 = q * 1.42 / 6, p1 = (q + 1) * 1.42 / 6;
                float r0 = dr * (float) Math.cos(p0), r1 = dr * (float) Math.cos(p1), y0 = dh * (float) Math.sin(p0), y1 = dh * (float) Math.sin(p1);
                board(d, x + ca * r0, dy + y0, sa * r0, x + ca * r1, dy + y1, sa * r1, -sa, ca, 0.17f, 0.24f, IVORY);
            }
        }
        for (int ring = 0; ring < 5; ring++) {
            double p = 0.16 + ring * 0.235;
            int n = 40 - ring * 7;
            float rr = dr * (float) Math.cos(p), ry = dh * (float) Math.sin(p), r1 = dr * (float) Math.cos(p + 0.1), y1 = dh * (float) Math.sin(p + 0.1);
            for (int k = 0; k < n; k++) {
                float a = (k + (ring & 1) * 0.5f) * 2f * (float) Math.PI / n, ca = (float) Math.cos(a), sa = (float) Math.sin(a);
                board(ring < 3 ? d : small, x + ca * rr, dy + ry, sa * rr, x + ca * r1, dy + y1, sa * r1, -sa, ca, 0.26f, 0.12f, (k & 1) == 0 ? TILE_LIGHT : TILE_DARK);
            }
        }
        // the lantern: glass between small columns, a cap of its own, a gilt point
        float ly = dy + dh - 0.25f;
        if (burnt) {
            // blown out: a black hole in the crown, its rim broken, soot down between the ribs
            drum(x, dy + dh - 0.75f, 0f, 0.85f, 2.05f, 1f, CHAR);
            drum(x, dy + dh + 0.1f, 0f, 0.03f, 1.1f, 1f, EMBER);
            java.util.Random q = new java.util.Random(9L);
            for (int k = 0; k < 15; k++) {
                float a = k * 2f * (float) Math.PI / 15f, ca = (float) Math.cos(a), sa = (float) Math.sin(a), up = 0.55f + q.nextFloat() * 0.8f;
                board(d, x + ca * 2.1f, dy + dh - 0.85f, sa * 2.1f, x + ca * (1.95f + q.nextFloat() * 0.35f), dy + dh - 0.35f + up, sa * (1.95f + q.nextFloat() * 0.35f),
                        -sa, ca, 0.3f + q.nextFloat() * 0.14f, 0.2f, k % 3 == 0 ? IVORY : k % 3 == 1 ? TILE_DARK : CHAR);
            }
            for (int k = 0; k < 9; k++) {
                float a = k * 0.7f + 0.2f, ca = (float) Math.cos(a), sa = (float) Math.sin(a);
                double p0 = 1.2, p1 = 0.95 - q.nextFloat() * 0.4;
                float e = 0.1f, r0 = (dr + e) * (float) Math.cos(p0), r1 = (dr + e) * (float) Math.cos(p1);
                board(d, x + ca * r1, dy + (dh + e) * (float) Math.sin(p1), sa * r1, x + ca * r0, dy + (dh + e) * (float) Math.sin(p0), sa * r0, -sa, ca, 0.22f + q.nextFloat() * 0.2f, 0.16f, SOOT);
            }
            return;
        }
        drum(x, ly, 0f, 0.35f, 1.5f, 1f, IVORY);
        drum(x, ly + 0.35f, 0f, 1.8f, 0.95f, 1f, GLASS);
        for (int k = 0; k < 8; k++) {
            float a = k * (float) (Math.PI / 4);
            column(x + (float) Math.cos(a) * 1.15f, ly + 0.35f, (float) Math.sin(a) * 1.15f, 1.8f, 0.12f, IVORY);
        }
        drum(x, ly + 2.15f, 0f, 0.22f, 1.45f, 1f, IVORY);
        dome(x, ly + 2.35f, 0f, 1.25f, 1.1f, TILE, 1f);
        round(x, 0f, 1.45f, 1.45f, ly + 2.35f);
    }

    /** A hall: round under a dome with a portico, or a palace with a dome and two pavilions. */
    private void hall(float r, float h, int wall, int trim, int roof, boolean round) {
        if (round) {
            float deep = 0.78f;
            drum(0f, 0f, 0f, 0.47f, r + 0.55f, deep, trim);
            drum(0f, 0.47f, 0f, h - 0.47f, r, deep, wall);
            for (float y : new float[]{0.55f, h * 0.44f, h - 0.1f}) drum(0f, y, 0f, 0.2f, r + 0.19f, deep, trim);
            dome(0f, h, 0f, r * 0.98f, h * 0.48f, roof, deep);
            for (int i = 0; i < 24; i++) {
                double a = 2 * Math.PI * i / 24;
                float x = r * (float) Math.cos(a), z = deep * r * (float) Math.sin(a);
                for (float y : new float[]{h * 0.25f, h * 0.57f}) {
                    float nx = (float) Math.cos(a), nz = (float) Math.sin(a) / deep, nl = (float) Math.hypot(nx, nz);
                    small.box(wx(x + nx / nl * 0.05f), wy(y + h * 0.075f), wz(z + nz / nl * 0.05f), 0.36f * s, h * 0.075f * s, 0.36f * s, null, GLASS, DrawList.GLASS);
                }
                column(x * 1.03f, h * 0.2f, z * 1.03f, h * 0.57f, 0.14f, trim);
            }
            portico(r * 0.98f, r * 0.76f, 0.6f, h * 0.5f, 4, trim);
            round(0f, 0f, r, r * deep, h);
            if (cell != null) cell.house(wx(0f), wz(0f), r * 0.8f * s, r * deep * 0.8f * s, wy(h) + City.WALK_TOP, 0f, -1f, 0f);
        } else {
            palace(2f * r, 1.34f * r, h, wall, trim, roof, 9, true, true);
            dome(0f, h * 0.94f, -r * 0.1f, r * 0.57f, h * 0.65f, roof, 0.84f);
            for (float x : new float[]{-r * 0.76f, r * 0.76f}) {
                box(x, 0f, r * 0.42f, r * 0.35f, h * 0.74f, r * 0.43f, wall);
                wall(x - r * 0.175f, r * 0.42f - r * 0.215f, x + r * 0.175f, r * 0.42f + r * 0.215f, h * 0.74f);
                gable(x, h * 0.74f, r * 0.42f, r * 0.38f, h * 0.19f, r * 0.46f, roof);
            }
        }
    }

    /** A glass hall: walls of tall arched windows, a glass roof with a lantern ridge, ribs along it. */
    private void winterGarden(float w, float dd, int wall, int trim, int roof) {
        box(0f, 0f, 0f, w + 0.35f, 0.35f, dd + 0.35f, trim);
        plinth(0f, 0f, w + 0.35f, dd + 0.35f, 0.35f);
        box(0f, 0.35f, 0f, w, 5.7f, dd, wall);
        for (int i = 0; i < 7; i++) window(w * 0.83f * (i / 6f - 0.5f), 0.63f, dd * 0.5f, w * 0.105f, 4f, trim, true);
        gable(0f, 6.05f, 0f, w + 0.5f, 3.25f, dd + 0.45f, GLASS);
        box(0f, 8.35f, 0f, w * 0.32f, 0.75f, dd + 0.52f, trim);
        wall(-w * 0.16f, -dd * 0.5f, w * 0.16f, dd * 0.5f, 9.1f);
        gable(0f, 9.1f, 0f, w * 0.35f, 1f, dd + 0.55f, roof);
        for (int i = 0; i < 9; i++) {
            float z = dd * 0.9f * (i / 8f - 0.5f);
            for (int e = -1; e <= 1; e += 2) {
                boxSmall(e * (w * 0.5f + 0.065f), 0.62f, z, 0.15f, 4.75f, 0.19f, trim);
                boxSmall(e * (w * 0.5f + 0.06f), 1.2f, z + 0.43f, 0.12f, 3.18f, Math.max(0.7f, dd * 0.08f), GLASS);
                board(small, e * (w * 0.5f + 0.25f), 6.08f, z, 0f, 9.4f, z, 0f, 1f, 0.09f, 0.16f, trim);
            }
        }
        house(0f, 0f, w, dd, 6.05f);
    }

    /** A church: a nave under a pitched roof, a transept across it; a great dome and four small ones, or two towers at the front. */
    private void church(float w, float dd, int wall, int trim, int roof, boolean domes) {
        float h = w * 0.49f;
        box(0f, 0f, 0f, w + 0.8f, 0.6f, dd + 0.8f, trim);
        plinth(0f, 0f, w + 0.8f, dd + 0.8f, 0.6f);
        box(0f, 0.6f, -dd * 0.08f, w * 0.68f, h, dd, wall);
        gable(0f, h + 0.6f, -dd * 0.08f, w * 0.72f, w * 0.18f, dd + 0.4f, roof);
        box(0f, 0.6f, -dd * 0.17f, w, h * 0.75f, dd * 0.37f, wall);
        board(d, -w * 0.5f - 0.15f, h * 0.75f + 0.6f, -dd * 0.17f, w * 0.5f + 0.15f, h * 0.75f + 0.6f, -dd * 0.17f, 0f, 1f, dd * 0.2f, 0.2f, roof);
        if (domes) {
            drum(0f, h * 0.94f, -dd * 0.11f, 0.19f * w, w * 0.265f, 1f, trim);
            round(0f, -dd * 0.11f, w * 0.265f, w * 0.265f, h * 0.94f + 0.19f * w);
            dome(0f, h * 0.94f + w * 0.19f, -dd * 0.11f, w * 0.27f, w * 0.27f, roof, 1f);
            for (float x : new float[]{-w * 0.34f, w * 0.34f})
                for (float z : new float[]{-dd * 0.29f, dd * 0.16f}) {
                    drum(x, h * 0.7f, z, 0.22f * w, w * 0.09f, 1f, wall);
                    round(x, z, w * 0.09f, w * 0.09f, h * 0.7f + 0.22f * w);
                    dome(x, h * 0.7f + w * 0.22f, z, w * 0.104f, w * 0.12f, roof, 1f);
                }
            for (int i = -2; i <= 2; i++) if (i != 0) window(i * w * 0.12f, h * 0.35f, dd * 0.42f - dd * 0.08f + dd * 0.5f - dd * 0.42f, 1.1f, h * 0.3f, trim, true);
        } else {
            for (float x : new float[]{-w * 0.28f, w * 0.28f}) {
                float z = dd * 0.3f;
                box(x, 0.6f, z, w * 0.19f, w * 0.81f, w * 0.19f, wall);
                wall(x - w * 0.095f, z - w * 0.095f, x + w * 0.095f, z + w * 0.095f, w * 0.81f + 0.6f);
                box(x, w * 0.72f, z, w * 0.213f, 0.28f, w * 0.213f, trim);
                cone(x, w * 0.81f + 0.6f, z, w * 0.135f, w * 0.24f, roof, 8);
                window(x, w * 0.61f, z + w * 0.097f, w * 0.095f, w * 0.105f, trim, true);
            }
        }
        portico(w * 0.69f, dd * 0.44f, 0.65f, h * 0.6f, 4, trim);
        stair(0f, dd * 0.64f, w * 0.73f, 4, trim);
        window(0f, 1f, dd * 0.42f, 1.65f, h * 0.29f, trim, true);
        house(0f, -dd * 0.08f, w * 0.68f, dd, h + 0.6f);
        wall(-w * 0.5f, -dd * 0.17f - dd * 0.185f, w * 0.5f, -dd * 0.17f + dd * 0.185f, h * 0.75f + 0.6f);
    }

    /** A castle: a hall under a pitched roof, four round towers at its corners (crenellated or capped), a gatehouse at the front. */
    private void castle(float w, float dd, float h, int wall, int accent, int roof, boolean crenels) {
        box(0f, 0f, 0f, w, 0.62f, dd, SAND);
        plinth(0f, 0f, w, dd, 0.62f);
        box(0f, 0.62f, 0f, w * 0.82f, h * 0.65f, dd * 0.76f, wall);
        gable(0f, h * 0.65f + 0.62f, 0f, w * 0.86f, h * 0.24f, dd * 0.8f, roof);
        float[][] at = {{-0.38f, 0.34f}, {0.38f, 0.34f}, {-0.38f, -0.34f}, {0.38f, -0.34f}};
        for (int i = 0; i < 4; i++) {
            float x = at[i][0] * w, z = at[i][1] * dd, r = w * (i != 1 ? 0.107f : 0.131f), top = h * (0.78f + i * 0.06f);
            int col = i % 2 == 1 ? accent : wall;
            drum(x, 0f, z, 0.5f, r * 1.11f, 1f, col);
            drum(x, 0.5f, z, top - 0.5f, r, 1f, col);
            drum(x, top - 0.24f, z, 0.3f, r * 1.08f, 1f, SAND);
            if (crenels && i % 2 == 1) {
                for (int j = 0; j < 10; j++) {
                    double a = 2 * Math.PI * j / 10;
                    box(x + r * 0.86f * (float) Math.cos(a), top, z + r * 0.86f * (float) Math.sin(a), 0.56f, 0.84f, 0.56f, col);
                }
            } else {
                drum(x, top, z, h * 0.05f, r * 1.09f, 1f, roof);
                cone(x, top + h * 0.05f, z, r * 1.05f, h * 0.3f, roof, 10);
            }
            for (float dy : new float[]{0.37f, 0.65f}) window(x, top * dy, z + r * 0.98f, 0.57f, 1.18f, IVORY, true);
            round(x, z, r, r, top);
        }
        box(0f, 0f, dd * 0.21f, w * 0.23f, h * 0.71f, dd * 0.35f, accent);
        gable(0f, h * 0.71f, dd * 0.21f, w * 0.25f, h * 0.23f, dd * 0.37f, roof);
        for (int i : new int[]{-2, -1, 1, 2}) window(i * w * 0.107f, h * 0.33f, dd * 0.386f, 0.66f, 1.2f, IVORY, true);
        window(0f, 0.55f, dd * 0.4f, w * 0.11f, h * 0.3f, IVORY, true);
        boxSmall(0f, 0.55f, dd * 0.4f + 0.16f, w * 0.1f, h * 0.3f - 0.05f, 0.06f, WOOD);
        house(0f, 0f, w * 0.82f, dd * 0.76f, h * 0.65f + 0.62f);
        wall(-w * 0.115f, dd * 0.21f - dd * 0.175f, w * 0.115f, dd * 0.21f + dd * 0.175f, h * 0.71f);
    }

    /** A clock tower: square, banded, windows up its faces, four corner pinnacles, a clock each side under a pointed cap. */
    private void clockTower(float h, float w, int wall, int trim, int roof) {
        box(0f, 0f, 0f, w * 1.28f, 0.6f, w * 1.28f, trim);
        box(0f, 0.6f, 0f, w, h * 0.74f, w, wall);
        for (float y : new float[]{h * 0.17f, h * 0.43f, h * 0.6f, h * 0.74f}) {
            box(0f, y, 0f, w * 1.08f, 0.24f, w * 1.08f, trim);
            if (y < h * 0.6f) for (int side = 0; side < 4; side++) sideWindow(side, w, y + 0.34f, w * 0.23f, h * 0.085f, trim);
        }
        for (float x : new float[]{-0.43f, 0.43f})
            for (float z : new float[]{-0.43f, 0.43f}) {
                box(w * x, 0.64f, w * z, w * 0.13f, h * 0.81f, w * 0.13f, trim);
                cone(w * x, h * 0.81f + 0.64f, w * z, w * 0.105f, h * 0.08f, roof, 6);
            }
        box(0f, h * 0.73f, 0f, w * 0.78f, h * 0.09f, w * 0.78f, wall);
        cone(0f, h * 0.82f, 0f, w * 0.61f, h * 0.16f, roof, 8);
        // the four clocks, lit faces with the town's hands on them
        float cy = h * 0.667f, rr = w * 0.3f;
        for (int side = 0; side < 4; side++) {
            float fx = side == 0 ? 0f : side == 1 ? 1f : side == 2 ? 0f : -1f, fz = side == 0 ? 1f : side == 1 ? 0f : side == 2 ? -1f : 0f;
            float px = fx * (w * 0.5f + 0.03f), pz = fz * (w * 0.5f + 0.03f);
            small.box(wx(px), wy(cy), wz(pz), (fz != 0f ? rr : 0.03f) * s, rr * s, (fx != 0f ? rr : 0.03f) * s, null, 0xFFF4D6, DrawList.GLOW);
            small.box(wx(px * 1.002f), wy(cy), wz(pz * 1.002f), (fz != 0f ? rr * 1.13f : 0.02f) * s, rr * 1.13f * s, (fx != 0f ? rr * 1.13f : 0.02f) * s, null, GOLD, DrawList.GOLD);
            if (cell != null) cell.clock(wx(px * 1.02f), wy(cy), wz(pz * 1.02f), f * fx, f * fz, rr * s, Clocks.HANDS);
        }
        wall(-w * 0.64f, -w * 0.64f, w * 0.64f, w * 0.64f, 0.6f);
        wall(-w * 0.54f, -w * 0.54f, w * 0.54f, w * 0.54f, h * 0.74f + 0.24f);
        wall(-w * 0.39f, -w * 0.39f, w * 0.39f, w * 0.39f, h * 0.82f);
    }

    /** A window on one of a square tower's four faces (0 front, 1 its right, 2 back, 3 its left). */
    private void sideWindow(int side, float w, float y, float ww, float hh, int trim) {
        float fx = side == 1 ? 1f : side == 3 ? -1f : 0f, fz = side == 0 ? 1f : side == 2 ? -1f : 0f;
        float px = fx * w * 0.5f, pz = fz * w * 0.5f;
        float ax = fz != 0f ? ww * 0.5f + 0.1f : 0.08f, az = fx != 0f ? ww * 0.5f + 0.1f : 0.08f;
        boxSmall(px, y - 0.1f, pz, ax * 2f, hh + 0.2f, az * 2f, trim);
        boxSmall(px + fx * 0.05f, y, pz + fz * 0.05f, fz != 0f ? ww : 0.1f, hh, fx != 0f ? ww : 0.1f, GLASS);
    }

    /**
     * A gate tower: square, of brick, tall; a plinth and bands of pale stone up it, slits of
     * windows; a belfry with two arched openings each side under a cornice, a spire of copper.
     */
    private void gateTower(float h, float w) {
        box(0f, 0f, 0f, w * 1.2f, 1.1f, w * 1.2f, IVORY);
        box(0f, 1.1f, 0f, w, h * 0.7f - 1.1f, w, BRICK);
        for (float y : new float[]{h * 0.24f, h * 0.47f, h * 0.7f - 0.35f}) box(0f, y, 0f, w * 1.06f, 0.35f, w * 1.06f, IVORY);
        for (int side = 0; side < 4; side++)
            for (float y : new float[]{h * 0.3f, h * 0.53f}) sideWindow(side, w, y, w * 0.12f, h * 0.09f, IVORY);
        // the belfry: a little narrower, its corners pale, two openings a side
        float b0 = h * 0.7f, b1 = h * 0.84f;
        box(0f, b0, 0f, w * 0.94f, b1 - b0, w * 0.94f, BRICK);
        for (float x : new float[]{-0.42f, 0.42f})
            for (float z : new float[]{-0.42f, 0.42f}) box(w * x, b0, w * z, w * 0.14f, b1 - b0, w * 0.14f, IVORY);
        for (int side = 0; side < 4; side++) {
            float fx = side == 1 ? 1f : side == 3 ? -1f : 0f, fz = side == 0 ? 1f : side == 2 ? -1f : 0f;
            for (float o : new float[]{-0.2f, 0.2f}) {
                float px = fx * w * 0.47f + fz * o * w, pz = fz * w * 0.47f + fx * o * w;
                float ow = w * 0.15f, oh = (b1 - b0) * 0.62f;
                boxSmall(px, b0 + (b1 - b0) * 0.18f, pz, fz != 0f ? ow : 0.12f, oh, fx != 0f ? ow : 0.12f, DARK);
                boxSmall(px, b0 + (b1 - b0) * 0.18f + oh, pz, fz != 0f ? ow * 0.7f : 0.12f, ow * 0.35f, fx != 0f ? ow * 0.7f : 0.12f, DARK);
            }
        }
        box(0f, b1, 0f, w * 1.1f, 0.45f, w * 1.1f, IVORY);
        cone(0f, b1 + 0.45f, 0f, w * 0.6f, h - b1 - 0.45f, COPPER, 8);
        wall(-w * 0.62f, -w * 0.62f, w * 0.62f, w * 0.62f, h);
    }

    /** The two gate towers either side of a road going north from (x, z), so far out each side of its middle. */
    static void gateTowers(City.Cell c, float x, float z, float gap, float h, float w) {
        for (int e = -1; e <= 1; e += 2) {
            Landmark l = new Landmark(c);
            l.ox = x + e * gap;
            l.oz = z;
            l.gateTower(h, w);
        }
    }

    // ---- setting one down ----

    /** The landmark of the block from (x0, z0) built into the cell: the court paved, the building on it. */
    static void build(City.Cell c, int kind, float x0, float z0) {
        Landmark l = new Landmark(c);
        float a = City.FRONT, b = City.CELL - City.FRONT, mid = City.CELL * 0.5f;
        // the court: pale paving the whole of the block inside its pavements, a kerb of stone round it
        c.boxes.box(x0 + mid, City.WALK_TOP + 0.008f, z0 + mid, (b - a) * 0.5f, 0.008f, (b - a) * 0.5f, null, 0xDCCDB2, DrawList.PROMENADE);
        // the building's size before it is scaled: across, in (with what stands before it)
        float across, deep, front;
        switch (kind) {
            case OPERA: across = 31f; deep = 24f; front = 10f; break;
            case ROTUNDA: across = 27f; deep = 23f; front = 15f; break;
            case WINTER_GARDEN: across = 20f; deep = 32f; front = 16f; break;
            case SOUTH_PALACE: across = 47f; deep = 31f; front = 18f; break;
            case MUSEUM: across = 42f; deep = 30f; front = 14f; break;
            case SANDSTONE_CHURCH: across = 17f; deep = 23f; front = 13f; break;
            case BASILICA: across = 24f; deep = 45f; front = 25f; break;
            case PARK_CASTLE: across = 30f; deep = 26f; front = 13f; break;
            case MARINA_BASILICA: across = 19f; deep = 37f; front = 21f; break;
            case CLOCK_TOWER: across = 8f; deep = 8f; front = 20f; break;
            case WHITE_CATHEDRAL: across = 21f; deep = 30f; front = 19f; break;
            default: across = 35f; deep = 20f; front = 13f; break;
        }
        float room = (b - a) - 4f;
        l.s = Math.min(1f, room / Math.max(across, deep));
        l.ox = x0 + mid;
        // the front a few meters in from the court's south edge
        l.oz = z0 + a + 4f + front * l.s;
        switch (kind) {
            case OPERA: l.hall(15f, 13f, IVORY, SAND, COPPER, false); break;
            case ROTUNDA: l.hall(13f, 10f, BRICK, IVORY, SLATE, true); break;
            case WINTER_GARDEN: l.winterGarden(19f, 31f, COPPER, IVORY, COPPER); break;
            case SOUTH_PALACE: l.palace(46f, 27f, 15f, IVORY, SAND, SLATE, 13, true, false); break;
            case MUSEUM: l.museum(); return;
            case TERRACE_PALACE: l.terracePalace(); break;
            case SANDSTONE_CHURCH: l.church(16f, 18f, SAND, IVORY, SLATE, true); break;
            case BASILICA: l.church(23f, 36f, WHITE, IVORY, COPPER, true); break;
            case PARK_CASTLE: l.castle(29f, 25f, 11f, IVORY, ROSE, COPPER, false); break;
            case MARINA_BASILICA: l.church(18f, 30f, IVORY, WHITE, SLATE, false); break;
            case CLOCK_TOWER: l.clockTower(29f, 5.5f, SAND, IVORY, SLATE); break;
            case WHITE_CATHEDRAL: l.church(20f, 21f, WHITE, WHITE, COPPER, true); l.stair(0f, 21f * 0.64f + 1.8f, 20f * 0.95f, 8, WHITE); break;
            default: break;
        }
        l.trees(x0, z0);
    }

    // ---- out of the town ----

    /** The castle of the white ridge: on the ridge's crest east of the pass, over the road, on a rock of its own. */
    static final float RIDGE_X = 46f;

    static float ridgeZ() {
        return City.ridgeMid(RIDGE_X);
    }

    /** Whether (x, z) is under the ridge castle or its rock, give or take so much. */
    static boolean onRidge(float x, float z, float more) {
        return Math.abs(x - RIDGE_X) < 18f + more && Math.abs(z - ridgeZ()) < 11f + more;
    }

    /** The ridge castle, into the cell of the ridge it stands in. */
    static void ridgeCastle(City.Cell c) {
        Landmark l = new Landmark(c);
        float z = ridgeZ(), top = City.ridge(RIDGE_X, z);
        l.ox = RIDGE_X;
        l.oz = z;
        // the rock it stands on, from the slopes up to its floor
        c.boxes.box(RIDGE_X, top - 5f, z, 18f, 5.4f, 10.5f, null, 0x9A8F80, DrawList.STONE);
        c.boxes.box(RIDGE_X, top - 9f, z, 15f, 4f, 8.5f, null, 0x8E8476, DrawList.STONE);
        c.wall(RIDGE_X - 18f, z - 10.5f, RIDGE_X + 18f, z + 10.5f, top + 0.4f);
        l.lift = top;
        l.castle(34f, 19f, 18f, WHITE, SAND, SLATE, false);
    }

    /**
     * A lighthouse: a plinth, a tower narrowing up in bands of the wall and the trim by turns, a
     * gallery with its rail round the lantern, the glass lit from within, a dome on it.
     */
    private void lighthouse(float h, float w, int wall, int trim, int roof) {
        drum(0f, 0f, 0f, 0.5f, w * 0.69f, 1f, trim);
        for (int i = 0; i < 5; i++) {
            float r1 = w * (0.52f - 0.046f * i), r2 = r1 - w * 0.046f;
            // each band a little narrower up it: two drums, the upper one the narrower
            drum(0f, 0.5f + i * h * 0.138f, 0f, h * 0.069f, r1, 1f, i % 2 == 0 ? wall : trim);
            drum(0f, 0.5f + i * h * 0.138f + h * 0.069f, 0f, h * 0.069f, (r1 + r2) * 0.5f, 1f, i % 2 == 0 ? wall : trim);
        }
        float g = 0.5f + h * 0.69f;
        drum(0f, g, 0f, 0.56f, w * 0.43f, 1f, trim);
        for (int i = 0; i < 16; i++) {
            double a = 2 * Math.PI * i / 16;
            column(w * 0.41f * (float) Math.cos(a), g + 0.56f, w * 0.41f * (float) Math.sin(a), 1f, 0.04f, DARK);
        }
        drum(0f, g + 0.56f, 0f, h * 0.11f, w * 0.29f, 1f, GLASS);
        d.box(wx(0f), wy(g + 0.56f + h * 0.055f), wz(0f), w * 0.16f * s, h * 0.045f * s, w * 0.16f * s, null, 0xFFD45A, DrawList.GLOW);
        for (int i = 0; i < 12; i++) {
            double a = 2 * Math.PI * i / 12;
            column(w * 0.28f * (float) Math.cos(a), g + 0.56f, w * 0.28f * (float) Math.sin(a), h * 0.11f, 0.06f, trim);
        }
        dome(0f, g + 0.56f + h * 0.11f, 0f, w * 0.34f, h * 0.1f, roof, 1f);
        window(0f, 0.6f, w * 0.5f, 0.84f, 1.9f, trim, true);
        wall(-w * 0.5f, -w * 0.5f, w * 0.5f, w * 0.5f, g + 0.56f);
    }

    // the second lighthouse: on the big island's far side, south, on the rocks over the sand
    static final float SOUTH_LIGHT_A = (float) Math.PI, SOUTH_LIGHT_R = 104f;

    private static float[] southLight() {
        float w = Island.wob(SOUTH_LIGHT_A), x = Island.IX + (float) Math.sin(SOUTH_LIGHT_A) * SOUTH_LIGHT_R * w;
        float z = Island.IZ + (float) Math.cos(SOUTH_LIGHT_A) * SOUTH_LIGHT_R * w;
        return new float[]{x, Math.max(City.WATER, Island.height(x, z)) + 1.6f, z};
    }

    // the castles on the hill island: the coloured castle west, the port keep east, both facing the town
    static final float COLOURED_X = Island.HX - 26f, KEEP_X = Island.HX + 25f, CASTLES_Z = Island.HZ + 3f;

    /** What stands out at sea, drawn (into the island's picture); or its walls only, into the cell of the town c. */
    static void atSea(DrawList d, City.Cell c) {
        float[] p = southLight();
        Landmark l = new Landmark(d, c);
        l.ox = p[0];
        l.oz = p[2];
        l.lift = p[1];
        if (c == null) {
            // the rock it stands on, from the sea bed up
            d.box(p[0], (p[1] + City.WATER - 6f) * 0.5f, p[2], 5f, (p[1] - City.WATER + 6f) * 0.5f, 5f, null, 0x8E8476, DrawList.STONE);
        } else {
            c.wall(p[0] - 5f, p[2] - 5f, p[0] + 5f, p[2] + 5f, p[1]);
        }
        l.lighthouse(27f, 5.4f, WHITE, BRICK, SLATE);
        for (int k = 0; k < 2; k++) {
            Landmark m = new Landmark(d, c);
            m.f = 1f;
            m.ox = k == 0 ? COLOURED_X : KEEP_X;
            m.oz = CASTLES_Z;
            m.lift = Island.height(m.ox, m.oz) - 0.2f;
            if (k == 0) m.castle(27f, 20f, 14f, OCHRE, ROSE, BRICK, true);
            else m.castle(23f, 16f, 17f, SAND, BRICK, SLATE, true);
        }
    }

    /** The terraced palace: the palace on two broad terraces of the trim, steps up their middle. */
    private void terracePalace() {
        float w = 34f, dd = 16f;
        for (int k = 0; k < 2; k++) {
            float tw = w + 6f + (1 - k) * 4f, tz = 2f + (1 - k) * 1.5f;
            box(0f, k * 0.6f, tz * 0.5f, tw, 0.6f, dd + 4f + tz + (1 - k) * 3f, WHITE);
            plinth(0f, tz * 0.5f, tw, dd + 4f + tz + (1 - k) * 3f, (k + 1) * 0.6f);
        }
        lift = 1.2f;
        palace(w, dd, 11f, IVORY, WHITE, COPPER, 11, true, false);
        lift = 0f;
    }

    /** Four trees at the court's corners, in round beds. */
    private void trees(float x0, float z0) {
        java.util.Random r = new java.util.Random((long) (x0 * 31 + z0));
        for (int k = 0; k < 4; k++) {
            float tx = x0 + (k % 2 == 0 ? 13f : City.CELL - 13f), tz = z0 + (k < 2 ? 13f : City.CELL - 13f);
            Garden.tree(cell.detail, r, tx, City.WALK_TOP, tz, 4.5f + r.nextFloat());
            cell.wall(tx - 0.3f, tz - 0.3f, tx + 0.3f, tz + 0.3f, City.WALK_TOP + 3f);
        }
    }
}
