package com.shumtugle.skydysh;

import java.util.Random;

/**
 * The people in the round building's foyer: some crossing it along its curve, from one side of
 * the door's way to the far side of the platform and back, now and then stopping a moment; some
 * standing in twos, talking. None crosses the carpet from the door to the platform: that way is
 * kept for whoever rides in. They are drawn, not walls.
 */
final class Lobby {
    static final int WALKING = 8, TALKING = 4, MANY = WALKING + TALKING;
    /** How far out from the middle they walk; how fast; seen and minded only so near. */
    static final float RING = 11.2f, PACE = 1.1f, NEAR = 90f;
    /** The arcs they walk: north of the door's way and south of it, from so far round to so far (radians from the east). */
    static final float NORTH_FROM = 0.25f, NORTH_TO = 2.75f, SOUTH_FROM = 3.55f, SOUTH_TO = 6.05f;

    private final float[] at = new float[MANY], dir = new float[MANY], ring = new float[MANY], from = new float[MANY], to = new float[MANY];
    private final float[] wait = new float[MANY], walked = new float[MANY], walking = new float[MANY], yaw = new float[MANY];
    private final float[] x = new float[MANY], z = new float[MANY];
    private final int[] model = new int[MANY];
    private final Stroll.Way[] way = new Stroll.Way[MANY];
    private final Random rnd = new Random(0x10BBL);
    private boolean dressed;
    private final Walkers people = new Walkers();

    Lobby() {
        for (int i = 0; i < WALKING; i++) {
            boolean north = (i & 1) == 0;
            from[i] = north ? NORTH_FROM : SOUTH_FROM;
            to[i] = north ? NORTH_TO : SOUTH_TO;
            at[i] = from[i] + rnd.nextFloat() * (to[i] - from[i]);
            dir[i] = rnd.nextBoolean() ? 1f : -1f;
            ring[i] = RING - 0.3f + rnd.nextFloat() * 0.6f;
            wait[i] = rnd.nextFloat() * 2f;
            model[i] = rnd.nextInt(1 << 16);
        }
        // the talkers: two by the desk, two by a column on the south side
        float[][] spots = {{1.95f, 9.2f, -0.6f}, {1.95f, 9.2f, 0.6f}, {4.45f, 8.4f, -0.6f}, {4.45f, 8.4f, 0.6f}};
        for (int k = 0; k < TALKING; k++) {
            int i = WALKING + k;
            float a = spots[k][0], r = spots[k][1], side = spots[k][2];
            float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
            x[i] = Tower.CX + ca * r - sa * side;
            z[i] = Tower.CZ + sa * r + ca * side;
            model[i] = rnd.nextInt(1 << 16);
        }
        for (int k = 0; k < TALKING; k += 2) {
            int i = WALKING + k, m = i + 1;
            yaw[i] = (float) Math.atan2(x[m] - x[i], z[m] - z[i]);
            yaw[m] = (float) Math.atan2(x[i] - x[m], z[i] - z[m]);
        }
        place();
    }

    private void dress() {
        if (dressed || FolkPack.town == null) return;
        dressed = true;
        Random r = new Random(0x10BB5L);
        for (int i = 0; i < MANY; i++) {
            model[i] = model[i] % FolkPack.town.count;
            way[i] = Stroll.way(r.nextLong(), FolkPack.town.woman(model[i]));
        }
    }

    /** The walkers where they are along their arcs, facing the way they go. */
    private void place() {
        for (int i = 0; i < WALKING; i++) {
            float ca = (float) Math.cos(at[i]), sa = (float) Math.sin(at[i]);
            x[i] = Tower.CX + ca * ring[i];
            z[i] = Tower.CZ + sa * ring[i];
            // along the curve: the tangent, turned by the way they go
            yaw[i] = (float) Math.atan2(-sa * dir[i], ca * dir[i]);
        }
    }

    /** A step on, the eye at (ex, ez). */
    void update(float dt, float ex, float ez) {
        float dx = ex - Tower.CX, dz = ez - Tower.CZ;
        if (dx * dx + dz * dz > NEAR * NEAR) return;
        dress();
        for (int i = 0; i < WALKING; i++) {
            if (wait[i] > 0f) {
                wait[i] -= dt;
                walking[i] = Math.max(0f, walking[i] - dt * 3f);
                continue;
            }
            walking[i] = Math.min(1f, walking[i] + dt * 3f);
            float step = PACE * dt * walking[i];
            walked[i] += step;
            at[i] += dir[i] * step / ring[i];
            if (at[i] > to[i] || at[i] < from[i]) {
                at[i] = Math.max(from[i], Math.min(to[i], at[i]));
                dir[i] = -dir[i];
                wait[i] = 0.6f + rnd.nextFloat() * 2.4f;
            } else if (rnd.nextFloat() < dt * 0.05f) wait[i] = 1f + rnd.nextFloat() * 2f;
        }
        place();
    }

    void draw(DrawList d, float ex, float ez) {
        float dx = ex - Tower.CX, dz = ez - Tower.CZ;
        if (dx * dx + dz * dz > NEAR * NEAR) return;
        boolean folk = dressed && Frida.ready();
        float gy = City.WALK_TOP + 0.01f;
        for (int i = 0; i < MANY; i++) {
            if (!folk) {
                people.standing(d, model[i] % Walkers.MOST, x[i], gy, z[i], yaw[i]);
                continue;
            }
            // the skeleton faces -z at no turn: turned half round, they face the way they go
            FolkPack.walker(d, model[i], x[i], gy, z[i], yaw[i] + (float) Math.PI, 1f, way[i], walked[i], i < WALKING ? walking[i] : 0f);
        }
    }
}
