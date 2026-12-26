package com.shumtugle.skydysh;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.TreeMap;

/**
 * For the desktop stand: the roofs as drawn against the roofs as stood on. A plumb line down
 * every so often over the town; where the highest thing drawn is well over what holds her up
 * there, she would sink into it; where it is well under, she would stand in the air. Told by the
 * block, the worst first. Run with the step of the lines and how
 * low a thing still counts, metres.
 */
public class RoofCheck {
    static final float SINK = 0.35f, FLOAT = 0.45f, WIDE = 0.9f;

    public static void main(String[] a) throws Exception {
        float step = a.length > 0 ? Float.parseFloat(a[0]) : 1f, low = a.length > 1 ? Float.parseFloat(a[1]) : 3.2f;
        World.Host host = (World.Host) java.lang.reflect.Proxy.newProxyInstance(RoofCheck.class.getClassLoader(), new Class<?>[] {World.Host.class}, (p, m, v) -> {
            if (m.getName().equals("asset")) return Files.readAllBytes(Paths.get("assets", (String) v[0]));
            Class<?> r = m.getReturnType();
            return r == int.class ? (Object) 0 : r == long.class ? (Object) 0L : r == boolean.class ? (Object) false : r == float.class ? (Object) 0f : null;
        });
        Genes.load(host);
        City city = new City(0x5EE7L);
        TreeMap<Float, String> told = new TreeMap<>();
        int all = 0, bad = 0;
        for (int j = 0; j < City.EDGE_J; j++)
            for (int i = City.WEST_I; i <= City.EAST_I; i++) {
                City.Cell c = city.cell(i, j);
                int sunk = 0, air = 0, n = 0;
                float worst = 0f, wx = 0f, wz = 0f, most = 0f, ax = 0f, az = 0f;
                for (float z = j * City.CELL + 8f; z < (j + 1) * City.CELL - 8f; z += step)
                    for (float x = i * City.CELL + 8f; x < (i + 1) * City.CELL - 8f; x += step) {
                        float on = city.ground(x, z, 1e6f, 0f), seen = top(c.boxes, x, z);
                        // (what goes up for ever only pushes her out: nobody lands on it)
                        if (on >= City.TALL || Math.max(on, seen) < low) continue;
                        n++;
                        if (seen - on > SINK) {
                            sunk++;
                            if (seen - on > worst) {
                                worst = seen - on;
                                wx = x;
                                wz = z;
                            }
                        } else if (on - seen > FLOAT) {
                            air++;
                            if (on - seen > most) {
                                most = on - seen;
                                ax = x;
                                az = z;
                            }
                        }
                    }
                all += n;
                bad += sunk;
                float at = Landmark.at(i, j);
                if (sunk + air > 0) told.put(-(sunk + air * 0.5f) - i * 1e-3f - j * 1e-4f, String.format("block %3d %2d %s roof %5d, sunk %4d (worst %.1f at %.0f %.0f), in the air %4d (most %.1f at %.0f %.0f)",
                        i, j, at > 0 ? "landmark " + (int) at : "           ", n, sunk, worst, wx, wz, air, most, ax, az));
            }
        for (String s : told.values()) System.out.println(s);
        System.out.println(bad + " of " + all + " sunk");
    }

    /** The highest thing drawn over (x, z): wide boxes, and round things, by a line straight down. */
    static float top(DrawList d, float x, float z) {
        float best = 0f;
        for (int k = 0; k < d.count; k++) best = Math.max(best, hit(d.boxes, k * DrawList.STRIDE, x, z, false));
        for (int k = 0; k < d.ballCount; k++) best = Math.max(best, hit(d.balls, k * DrawList.STRIDE, x, z, true));
        return best;
    }

    private static float hit(float[] b, int o, float x, float z, boolean round) {
        float dx = x - b[o], dz = z - b[o + 2], reach = b[o + 3] + b[o + 4] + b[o + 5];
        if (Math.abs(dx) > reach || Math.abs(dz) > reach) return 0f;
        // (thin things, a rail, an aerial, a ladder, are not a roof)
        float hx = b[o + 3], hy = b[o + 4], hz = b[o + 5], thin = Math.min(Math.max(hx, hy), Math.min(Math.max(hy, hz), Math.max(hx, hz)));
        if (thin < WIDE * 0.5f) return 0f;
        boolean rod = round && (int) b[o + 18] == DrawList.ROD;
        float lo = -1e9f, hi = 1e9f;
        float qa = 0f, qb = 0f, qc = -1f;
        for (int k = 0; k < 3; k++) {
            float ux = b[o + 6 + k * 3], uy = b[o + 7 + k * 3], uz = b[o + 8 + k * 3], half = b[o + 3 + k];
            float p = dx * ux + dz * uz, v = uy;
            if (!round || rod && k == 0) {
                if (Math.abs(v) < 1e-5f) {
                    if (Math.abs(p) > half) return 0f;
                } else {
                    float t0 = (-half - p) / v, t1 = (half - p) / v;
                    lo = Math.max(lo, Math.min(t0, t1));
                    hi = Math.min(hi, Math.max(t0, t1));
                }
            } else {
                qa += v * v / (half * half);
                qb += 2f * p * v / (half * half);
                qc += p * p / (half * half);
            }
        }
        if (round) {
            if (qa < 1e-9f) {
                if (qc > 0f) return 0f;
            } else {
                float q = qb * qb - 4f * qa * qc;
                if (q < 0f) return 0f;
                q = (float) Math.sqrt(q);
                lo = Math.max(lo, (-qb - q) / (2f * qa));
                hi = Math.min(hi, (-qb + q) / (2f * qa));
            }
        }
        return hi < lo ? 0f : b[o + 1] + hi;
    }
}
