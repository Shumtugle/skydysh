package com.shumtugle.skydysh;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

import javax.imageio.ImageIO;

/**
 * The desktop stand: plays a scene file against the world on an ordinary JVM, and for each
 * shot writes the frame's draw list (name.json) and its flat layer (name.flat.png). The
 * page in stand/web draws them with the game's own shaders.
 *
 * Scene commands, one a line: screen W H · wait SECONDS · down X Y · move X Y · up X Y ·
 * drag X0 Y0 X1 Y1 SECONDS · shot NAME · skip (kept for old scenes: there is no opening) ·
 * sounds (every sound of the synthesizer in turn, each after the last has died away) ·
 * keep KEY VALUE (as kept by an earlier game) · back (the phone's back key) · restart (the
 * game started again, with what it kept) · deck VERDICT (the room between rounds at once).
 * Coordinates are frame pixels. # starts a comment. Every sound the world asks for is
 * mixed, as the phone would mix it, into sound.wav.
 */
public final class Stand implements World.Host {
    private static final float DT = 1f / 60f;
    private final java.util.ArrayList<float[]> sounds = new java.util.ArrayList<float[]>();
    private final java.util.HashMap<String, Integer> kept = new java.util.HashMap<String, Integer>();
    private World world = fresh();

    // the scenes and their bots were written for the one finger: it stays theirs unless a scene
    // asks for the sticks (controls sticks)
    static {
        Runner.classic = true;
    }

    /** A new game, the opening skipped: the scenes are of the game itself unless they ask for it. */
    private World fresh() {
        // the scenes and their bots are the one finger's on foot (the game's own default is the stick)
        if (Runner.classic) kept.put(World.SAVE_CONTROLS, 1);
        World w = new World(this);
        w.skipOpening();
        return w;
    }
    private final DrawList list = new DrawList();
    private final File out;
    private float time;
    private String shotDown;
    // the stick's thumb, when a scene holds it down
    private float stickX, stickY;
    private boolean stickHeld;

    private Stand(File out) {
        this.out = out;
        world.resize(1096, 2560);
    }

    public static void main(String[] args) throws IOException {
        File scene = new File(args.length > 0 ? args[0] : "stand/scene.txt");
        File out = new File(args.length > 1 ? args[1] : "out/stand");
        out.mkdirs();
        Stand s = new Stand(out);
        List<String> lines = Files.readAllLines(scene.toPath(), StandardCharsets.UTF_8);
        for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            s.exec(line.split("\\s+"));
        }
        s.writeSound();
        System.out.println("done: " + String.format("%.1f", s.time) + "s of game time, " + s.sounds.size() + " sounds");
    }

    @Override
    public void sound(int id, float gain, float rate) {
        sounds.add(new float[]{time, id, gain, rate});
    }


    @Override
    public void buzz(int ms) {
    }

    @Override
    public void saveInt(String key, int value) {
        kept.put(key, value);
        System.out.println(String.format("%7.2fs  kept %s = %d", time, key, value));
    }

    @Override
    public int loadInt(String key) {
        Integer v = kept.get(key);
        return v == null ? 0 : v;
    }

    @Override
    public void ambience(float[] levels) {
        float[] e = new float[levels.length + 1];
        e[0] = time;
        System.arraycopy(levels, 0, e, 1, levels.length);
        heard.add(e);
    }

    /** The town's sounds as the world said them, each with its time first. */
    private final java.util.ArrayList<float[]> heard = new java.util.ArrayList<float[]>();

    @Override
    public void music(byte[] midi) {
        System.out.println(String.format("%7.2fs  music %s", time, midi == null ? "stopped" : midi.length + " bytes"));
    }

    @Override
    public void journal(String name, String text) {
        try {
            Files.write(new File(out, name).toPath(), text.getBytes(StandardCharsets.UTF_8));
            System.out.println(String.format("%7.2fs  journal %s", time, name));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private String lang = "en";

    @Override
    public String language() {
        return lang;
    }

    @Override
    public byte[] asset(String name) {
        try {
            return Files.readAllBytes(new File("assets", name).toPath());
        } catch (IOException e) {
            return null;
        }
    }

    /** All the sounds of the scene, mixed as the phone would, into sound.wav. */
    private void writeSound() throws IOException {
        Synth syn = new Synth();
        if (!heard.isEmpty()) syn.ambience = Ambience.of(asset("seeds.bin"));
        float[] lv = new float[Ambience.COUNT];
        int hi = 0;
        int total = (int) ((time + 2.5f) * Synth.RATE);
        short[] pcm = new short[total];
        short[] chunk = new short[256];
        int si = 0;
        for (int pos = 0; pos < total; pos += chunk.length) {
            float t = pos / (float) Synth.RATE;
            while (si < sounds.size() && sounds.get(si)[0] <= t) {
                float[] e = sounds.get(si++);
                syn.play((int) e[1], e[2], e[3]);
            }
            while (hi < heard.size() && heard.get(hi)[0] <= t) {
                System.arraycopy(heard.get(hi++), 1, lv, 0, Ambience.COUNT);
                syn.ambience.set(lv);
            }
            int n = Math.min(chunk.length, total - pos);
            syn.mix(chunk, n);
            System.arraycopy(chunk, 0, pcm, pos, n);
        }
        java.io.DataOutputStream o = new java.io.DataOutputStream(new java.io.FileOutputStream(new File(out, "sound.wav")));
        int bytes = total * 2;
        o.writeBytes("RIFF");
        o.writeInt(Integer.reverseBytes(36 + bytes));
        o.writeBytes("WAVEfmt ");
        o.writeInt(Integer.reverseBytes(16));
        o.writeShort(Short.reverseBytes((short) 1));
        o.writeShort(Short.reverseBytes((short) 1));
        o.writeInt(Integer.reverseBytes(Synth.RATE));
        o.writeInt(Integer.reverseBytes(Synth.RATE * 2));
        o.writeShort(Short.reverseBytes((short) 2));
        o.writeShort(Short.reverseBytes((short) 16));
        o.writeBytes("data");
        o.writeInt(Integer.reverseBytes(bytes));
        for (short v : pcm) o.writeShort(Short.reverseBytes(v));
        o.close();
    }

    private void step() {
        world.update(DT);
        // a trial asked for, as the phone's shell does it: a new world in a sandbox, or the real one again
        if (world.trialWanted != 0) {
            int k = world.trialWanted;
            world = k > 0 ? new World(new Trial(this, k)) : new World(this);
            // back in the real game: where she was, no opening again
            if (k < 0) world.skipOpening();
            world.resize(1096, 2560);
            System.out.println(String.format("%7.2fs  %s", time, k > 0 ? "trial of kind " + k + ", won before it " + Integer.toBinaryString(Trial.before(k)) : "out of the trial"));
        }
        // drawn every step, as the phone does: the world learns from it where things are on screen
        world.draw(list);
        time += DT;
    }

    private void run(float seconds) {
        int n = Math.round(seconds / DT);
        for (int i = 0; i < n; i++) step();
    }

    private static float f(String s) {
        return Float.parseFloat(s);
    }

    private void exec(String[] p) throws IOException {
        String c = p[0];
        if (c.equals("screen")) {
            world.resize(Integer.parseInt(p[1]), Integer.parseInt(p[2]));
        } else if (c.equals("wait")) {
            run(f(p[1]));
        } else if (c.equals("trace")) {
            // trace SECONDS EVERY: time run on, the pickup she drives told so often (place, heading, speed, wheel)
            float secs = f(p[1]), every = f(p[2]);
            for (float t = 0f; t < secs - 1e-4f; t += every) {
                run(every);
                Pickup q = world.driving;
                if (q == null) System.out.println(String.format("%7.2fs  not at the wheel", time));
                else System.out.println(String.format("%7.2fs  at %.1f %.1f heading %.2f, %.1f m/s, wheel %.2f", time, q.x, q.z, q.heading, q.speed, q.steer));
            }
        } else if (c.equals("ftrace")) {
            // ftrace SECONDS EVERY: time run on, the helicopter flown and the eye told so often
            float secs = f(p[1]), every = f(p[2]);
            for (float t = 0f; t < secs - 1e-4f; t += every) {
                run(every);
                Copter q = world.heliForStand();
                Runner r = world.runner;
                if (q == null) System.out.println(String.format("%7.3fs  no helicopter", time));
                else System.out.println(String.format("%7.3fs  copter %.3f %.3f %.3f h %.4f roll %.4f pitch %.4f  eye %.3f %.3f %.3f yaw %.4f pitch %.4f",
                        time, q.x, q.y, q.z, q.heading, q.roll, q.pitch, world.eyeShot[0], world.eyeShot[1], world.eyeShot[2], world.eyeShot[3], world.eyeShot[4]));
            }
        } else if (c.equals("etrace")) {
            // etrace SECONDS EVERY: time run on (no finger), the pickup she drives (or she) and the eye told so often
            float secs = f(p[1]), every = f(p[2]);
            // with SIDEWAYS after: the throttle held up full, the wheel held so far aside, as pedal
            boolean gas = p.length > 3;
            float wx = World.W * 0.4f, wy = 520f;
            if (gas) {
                world.touch(World.DOWN, 0, wx, wy);
                step();
                world.touch(World.MOVE, 0, wx + f(p[3]), wy - World.CAR_R);
            }
            for (float t = 0f; t < secs - 1e-4f; t += every) {
                run(every);
                Pickup q = world.driving;
                Runner r = world.runner;
                float bx = q != null ? q.x : r.x, by = q != null ? q.y : r.y, bz = q != null ? q.z : r.z, bh = q != null ? q.heading : r.heading;
                System.out.println(String.format("%7.3fs  body %.3f %.3f %.3f h %.4f  eye %.3f %.3f %.3f yaw %.4f pitch %.4f",
                        time, bx, by, bz, bh, world.eyeShot[0], world.eyeShot[1], world.eyeShot[2], world.eyeShot[3], world.eyeShot[4]));
            }
            if (gas) world.touch(World.UP, 0, wx, wy);
        } else if (c.equals("down")) {
            world.touch(World.DOWN, f(p[1]), f(p[2]));
            step();
        } else if (c.equals("move")) {
            world.touch(World.MOVE, f(p[1]), f(p[2]));
            step();
        } else if (c.equals("up")) {
            world.touch(World.UP, f(p[1]), f(p[2]));
            step();
        } else if (c.equals("drag")) {
            float x0 = f(p[1]), y0 = f(p[2]), x1 = f(p[3]), y1 = f(p[4]);
            int n = Math.max(2, Math.round(f(p[5]) / DT));
            world.touch(World.DOWN, x0, y0);
            step();
            for (int i = 1; i <= n; i++) {
                world.touch(World.MOVE, x0 + (x1 - x0) * i / n, y0 + (y1 - y0) * i / n);
                step();
            }
            world.touch(World.UP, x1, y1);
            step();
        } else if (c.equals("controls")) {
            // controls sticks|classic: the stick and the buttons, or the old one finger
            Runner.classic = !p[1].equals("sticks");
        } else if (c.equals("stick")) {
            // stick DX DY: the left thumb down where the stick rests and held pushed so far (frame
            // pixels from there); stick off: lifted
            if (p[1].equals("off")) {
                world.touch(World.UP, 1, stickX, stickY);
                stickHeld = false;
            } else {
                float x = 58f + f(p[1]), y = world.h - 92f + f(p[2]);
                if (!stickHeld) {
                    stickX = 58f;
                    stickY = world.h - 92f;
                    world.touch(World.DOWN, 1, stickX, stickY);
                    stickHeld = true;
                }
                stickX = x;
                stickY = y;
                world.touch(World.MOVE, 1, x, y);
            }
            step();
        } else if (c.equals("look")) {
            // look DX SECONDS: the right thumb drawn across the eye's side so far, over so long
            float dx = f(p[1]);
            int n = Math.max(2, Math.round(f(p[2]) / DT));
            float x0 = World.W * 0.75f, y0 = world.h * 0.5f;
            world.touch(World.DOWN, 2, x0, y0);
            step();
            for (int i = 1; i <= n; i++) {
                world.touch(World.MOVE, 2, x0 + dx * i / n, y0);
                step();
            }
            world.touch(World.UP, 2, x0 + dx, y0);
            step();
        } else if (c.equals("press")) {
            // press jump|slide|mallet: her button, down and up
            int b = p[1].equals("jump") ? World.JUMP_BUTTON : p[1].equals("slide") ? World.SLIDE_BUTTON : World.MALLET_BUTTON;
            world.touch(World.DOWN, 3, world.buttonX(b), world.buttonY(b));
            step();
            world.touch(World.UP, 3, world.buttonX(b), world.buttonY(b));
            step();
        } else if (c.equals("sounds")) {
            Synth syn = new Synth();
            for (int id = 0; id < syn.bank.length; id++) {
                if (syn.bank[id] == null) continue;
                sound(id, 0.9f, 1f);
                System.out.println(String.format("%7.2fs  sound %d", time, id));
                run(syn.bank[id].length / (float) Synth.RATE + 0.45f);
            }
        } else if (c.equals("keep")) {
            // keep KEY VALUE: as if a game before had kept it
            saveInt(p[1], Integer.parseInt(p[2]));
        } else if (c.equals("kept")) {
            // kept KEY...: what the game keeps under these names now
            StringBuilder b = new StringBuilder();
            for (int k = 1; k < p.length; k++) b.append(' ').append(p[k]).append('=').append(loadInt(p[k]));
            System.out.println(String.format("%7.2fs  kept%s", time, b));
        } else if (c.equals("trial")) {
            // trial K: the trials' screen, the job K picked there (0: the screen only; -1: out of the trial)
            int k = Integer.parseInt(p[1]);
            if (k == 0) world.openTrials();
            else world.standTrialPick(k);
            step();
        } else if (c.equals("restart")) {
            // the game started again, with what it kept
            world = new World(this);
            world.skipOpening();
            System.out.println(String.format("%7.2fs  started again at mission %d", time, world.mission.round));
            world.resize(1096, 2560);
        } else if (c.equals("back")) {
            world.touch(World.BACK, 0f, 0f);
            step();
        } else if (c.equals("tap")) {
            // tap X Y: a finger down and up again at once
            world.touch(World.DOWN, f(p[1]), f(p[2]));
            step();
            world.touch(World.UP, f(p[1]), f(p[2]));
            step();
        } else if (c.equals("swipe")) {
            // swipe X Y: a finger down, flicked up quickly, and lifted
            flick(f(p[1]), f(p[2]));
        } else if (c.equals("carahead")) {
            // carahead METERS: a car standing across her way so far ahead
            world.cars.standAcross(world.runner, f(p[1]));
        } else if (c.equals("carshow")) {
            // carshow METERS YAW: the five kinds of car standing in a row across her way so far
            // ahead, three meters apart, each turned YAW from her way; the other cars gone
            Runner r = world.runner;
            float fx = (float) Math.sin(r.heading), fz = (float) Math.cos(r.heading), ahead = f(p[1]);
            int[] paints = {0x3E6FB0, 0xB5352C, 0xE8C547, Cars.TAXI_BLACK, 0x2F6B4A};
            for (int k = 0; k < Cars.MOST; k++) world.cars.stand(k, 1e5f + k * 50f, 1e5f, 0f, 0, 0);
            for (int k = 0; k < 5; k++) {
                float side = (k - 2) * 3f;
                world.cars.stand(k, r.x + fx * ahead + fz * side, r.z + fz * ahead - fx * side,
                        r.heading + (float) Math.PI + f(p[2]), k, paints[k]);
            }
        } else if (c.equals("roof")) {
            // roof: her put on the roof of the house nearest, at its middle, facing along its long side
            float[] at = new float[3], half = new float[2];
            Runner r = world.runner;
            if (world.city.roofNear(r.x, r.z, at, half))
                r.put(at[0], at[1] + 0.5f, at[2], half[0] > half[1] ? (float) Math.PI * 0.5f : 0f);
            step();
        } else if (c.equals("face")) {
            // face RADIANS: her turned so
            Runner r = world.runner;
            r.put(r.x, r.y, r.z, f(p[1]));
            r.recenter();
            step();
        } else if (c.equals("finger")) {
            // finger down|move|up ID X Y: one finger of several, by its number
            int t = p[1].equals("down") ? World.DOWN : p[1].equals("move") ? World.MOVE : World.UP;
            world.touch(t, Integer.parseInt(p[2]), f(p[3]), f(p[4]));
            step();
        } else if (c.equals("copter")) {
            // copter: the helicopter, told
            System.out.println(String.format("%7.2fs  %s", time, world.standCopter()));
        } else if (c.equals("copterat")) {
            // copterat X Y Z RADIANS: the helicopter she flies put there in the air, still
            world.standCopterAt(f(p[1]), f(p[2]), f(p[3]), f(p[4]));
            step();
        } else if (c.equals("navon")) {
            // navon: the navigator out, as if it had been fitted
            world.standNav = true;
            step();
        } else if (c.equals("labtime")) {
            // labtime SECONDS: the navigator's trial counted so far; the place now told
            if (world.lab != null) {
                world.lab.counted = f(p[1]);
                System.out.println(String.format("%7.2fs  trial %d, %.0fs counted, place %d", time, world.lab.step, world.lab.counted, world.lab.place));
                float[] t = new float[3];
                for (int k = 0; k < Lab.testers(); k++) {
                    Lab.tester(k, world.time, t);
                    System.out.println(String.format("           tester %d at %.1f %.1f heading %.2f", k, t[0], t[1], t[2]));
                }
            }
            step();
        } else if (c.equals("portrait")) {
            // portrait X Y Z YAW PITCH FOCAL T: her alone for the icon, so far into her throw; portrait off: the game again
            // with T below zero: at rest, the mallet over her shoulder, its head so far off the shoulder (DX DY DZ), so far past it (MORE)
            float[] q = new float[11];
            for (int i = 1; i < p.length && i <= 11; i++) q[i - 1] = f(p[i]);
            world.standPortrait = p[1].equals("off") ? null : q;
            step();
        } else if (c.equals("hour")) {
            // hour H: the street lit as at that point of the evening (see Daylight)
            world.hour = f(p[1]);
            world.hourHeld = true;
            step();
        } else if (c.equals("lookat")) {
            // lookat X Y Z DIST UP YAW: the eye so far off (X, Y, Z) and so high over it, looking at
            // it along YAW (0: toward +z)
            float tx = f(p[1]), ty = f(p[2]), tz = f(p[3]), dist = f(p[4]), up = f(p[5]), yaw = f(p[6]);
            world.standEye = new float[]{tx - (float) Math.sin(yaw) * dist, ty + up, tz - (float) Math.cos(yaw) * dist, yaw,
                    (float) -Math.atan2(up, dist)};
            step();
        } else if (c.equals("lookbrum")) {
            // lookbrum K DIST UP TURN: the eye on hunt brum K from so far, so high, from ahead of
            // it turned so much (0: face on), looking at it
            Chase g = world.mission.brums[Integer.parseInt(p[1])];
            float dist = f(p[2]), up = f(p[3]), yaw = g.heading + (float) Math.PI + f(p[4]);
            world.standEye = new float[]{g.x - (float) Math.sin(yaw) * dist, g.y + 1.2f + up, g.z - (float) Math.cos(yaw) * dist, yaw,
                    (float) -Math.atan2(up, dist)};
            System.out.println(String.format("%7.2fs  brum %s at %.1f %.1f %.1f heading %.2f", time, p[1], g.x, g.y, g.z, g.heading));
            step();
        } else if (c.equals("lookthing")) {
            // lookthing NAME DIST UP YAW: as lookat, at a thing of a job or a place: folder, puppy,
            // heap, stuck, fault, concert, archive, factory, store, port, lab, townhall, old, island
            String n = p[1];
            float tx = 0f, ty = 0f, tz = 0f;
            if (n.equals("folder")) { tx = world.folder.x; ty = world.folder.y; tz = world.folder.z; }
            else if (n.equals("puppy")) { tx = world.puppy.x; ty = City.WATER; tz = world.puppy.z; }
            else if (n.equals("heap")) { tx = City.routeX(City.PASS_Z); tz = City.PASS_Z; ty = world.city.ground(tx, tz) + 2f; }
            else if (n.equals("stuck")) { tx = world.tow.stuck.x; ty = world.tow.stuck.y; tz = world.tow.stuck.z; }
            else if (n.equals("fault")) { Fault fl = world.fault != null ? world.fault : world.stray; tx = fl.boxX(); tz = fl.boxZ(); ty = world.city.ground(tx, tz) + 2f; }
            else if (n.equals("concert")) { tx = City.concertDoorX(); tz = City.concertDoorZ(); ty = 4f; }
            else if (n.equals("archive")) { tx = City.archivePadX(); tz = City.archivePadZ(); ty = 2f; }
            else if (n.equals("factory") || n.equals("store")) { tx = City.gateX(n.equals("factory")); tz = City.SHORE * City.CELL + City.FRONT; ty = 4f; }
            else if (n.equals("port")) { tx = Quay.CX; tz = Quay.CZ; ty = 6f; }
            else if (n.equals("lab")) { tx = Mountain.MX; tz = Mountain.DOOR_Z; ty = Mountain.TOP + 8f; }
            else if (n.equals("townhall")) { tx = City.townPadX(); tz = City.townPadZ(); ty = 14f; }
            else if (n.equals("old")) { tx = City.OLD_DOOR_X; tz = City.OLD_DOOR_Z; ty = 6f; }
            else if (n.equals("island")) { tx = Island.IX; tz = Island.IZ; ty = 84f; }
            else if (n.startsWith("knot")) {
                int g = Integer.parseInt(n.substring(4));
                for (int e = 0; e < Herd.EACH; e++) {
                    tx += world.herd.x[g * Herd.EACH + e] / Herd.EACH;
                    ty += world.herd.y[g * Herd.EACH + e] / Herd.EACH;
                    tz += world.herd.z[g * Herd.EACH + e] / Herd.EACH;
                }
                ty += 1.2f;
            }
            float dist = f(p[2]), up = f(p[3]), yaw = f(p[4]);
            world.standEye = new float[]{tx - (float) Math.sin(yaw) * dist, ty + up, tz - (float) Math.cos(yaw) * dist, yaw,
                    (float) -Math.atan2(up, dist)};
            System.out.println(String.format("%7.2fs  %s at %.1f %.1f %.1f", time, n, tx, ty, tz));
            step();
        } else if (c.equals("herdstep")) {
            // herdstep N: the hot heads' job at step N (5: up to the lighthouse, 6: on its gallery)
            world.herd.step = Integer.parseInt(p[1]);
        } else if (c.equals("lens")) {
            // lens F: the eye's focal length so many frame widths (0: its own)
            world.standLens = f(p[1]);
        } else if (c.equals("nopictures")) {
            // nopictures: briefings without their pictures before them
            world.standNoPictures = true;
        } else if (c.equals("eye")) {
            // eye X Y Z YAW PITCH: the eye put there for the shots that follow; eye off: hers again
            world.standEye = p[1].equals("off") ? null : new float[]{f(p[1]), f(p[2]), f(p[3]), f(p[4]), f(p[5])};
            step();
        } else if (c.equals("roomeye")) {
            // roomeye U V Y TU TV TY: the eye put at (u, v) of the room she is in, so high over its floor, looking at (tu, tv, ty)
            Indoors in = world.indoors;
            float ex = in.wx(f(p[1]), f(p[2])), ez = in.wz(f(p[1]), f(p[2])), ey = Indoors.FLOOR + f(p[3]);
            float tx = in.wx(f(p[4]), f(p[5])), tz = in.wz(f(p[4]), f(p[5])), ty = Indoors.FLOOR + f(p[6]);
            float dx = tx - ex, dz = tz - ez, dy = ty - ey;
            world.standEye = new float[]{ex, ey, ez, (float) Math.atan2(dx, dz), (float) Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))};
            step();
        } else if (c.equals("sign")) {
            // sign KIND: the sign of that kind touched, if it is shown (see World.MARK_...)
            boolean ok = world.standSign(Integer.parseInt(p[1]));
            System.out.println(String.format("%7.2fs  sign %s %s", time, p[1], ok ? "touched" : "not shown"));
            step();
        } else if (c.equals("crates")) {
            // crates [solve]: the stock from above, told; solved at once, with its fewest moves
            System.out.println(String.format("%7.2fs  %s", time, world.standCrates(p.length > 1 && p[1].equals("solve"))));
            step();
        } else if (c.equals("getinload")) {
            // getinload: her at the wheel of the delivery's loaded pickup
            world.standGetInLoaded();
            step();
        } else if (c.equals("getout")) {
            // getout: out of the pickup, or of the helicopter set down
            world.standGetOut();
            step();
        } else if (c.equals("lift")) {
            // lift: the round building's platform (state, deck), her scooter and her
            Pickup sc = world.duty.scooter();
            System.out.println(String.format("%7.2fs  lift %d at %.1f | scooter %s | her %.1f %.1f %.1f%s", time, Tower.state, Tower.floor,
                    sc == null ? "none" : String.format("%.1f %.1f %.1f", sc.x, sc.y, sc.z), world.runner.x, world.runner.y, world.runner.z,
                    world.driving != null ? " riding" : ""));
        } else if (c.equals("brief")) {
            // brief: the briefing for the mission now, and the hunt's lot (how many, how long)
            System.out.println(String.join(" / ", world.standBriefing()).replace("||", " / "));
            System.out.println(String.format("hunt: %d brums, %.0f s", world.mission.brums.length, world.mission.limit));
        } else if (c.equals("arrival")) {
            // arrival: the brum bringing the delivery's pickup, his state, the pickup, her
            Arrival a = world.arrival;
            System.out.println(a == null ? "arrival none" : String.format("%7.2fs  arrival %d t %.1f pickup %.1f %.1f %.1f h %.2f in duty %b | her %.1f %.1f",
                    time, a.state, a.t, a.pickup.x, a.pickup.y, a.pickup.z, a.pickup.heading, world.duty.all.contains(a.pickup), world.runner.x, world.runner.z));
        } else if (c.equals("painter")) {
            // painter X Z: the town's painter of zebras out at the corner of the crossing nearest, about to paint its zebra
            world.crew.painter.standAt(world.city, f(p[1]), f(p[2]));
        } else if (c.equals("standoff")) {
            // standoff X Z: a queue going east face to face with one come round into its lane (see Cars.standStandoff)
            world.cars.standStandoff(f(p[1]), f(p[2]));
            step();
        } else if (c.equals("jam")) {
            // jam X Z: three cars knotted in the crossing nearest (x, z), jammed a while already
            float cx = Math.round(f(p[1]) / City.CELL) * City.CELL, cz = Math.round(f(p[2]) / City.CELL) * City.CELL;
            world.cars.standJam(cx, cz);
            System.out.println(String.format("%7.2fs  jam at %.0f %.0f", time, cx, cz));
        } else if (c.equals("crew")) {
            // crew: the town's brums at work round her, each: what, where
            Crew w = world.crew;
            StringBuilder b = new StringBuilder(String.format("%7.2fs  crew %d (fixer %d) painter %s:", time, w.n, w.fixer,
                    w.painter.out ? String.format("%.0f %.0f", w.painter.x, w.painter.z) : "off"));
            for (int k = 0; k < w.n; k++) b.append(String.format(" [%s %.0f %.0f]", w.job[k] == Crew.LAMP ? "lamp" : "errand", w.x[k], w.z[k]));
            for (int k = 0; k < Cars.MOST; k++)
                if (world.cars.live(k) && world.cars.kindOf(k) == Cars.BRUMS) b.append(String.format(" {pickup %.0f %.0f}", world.cars.x[k], world.cars.z[k]));
            System.out.println(b);
        } else if (c.equals("flies")) {
            // flies: the fireflies' way, how many, where each leg begins along it
            StringBuilder b = new StringBuilder(String.format("fireflies %d:", Course.flyN));
            for (int i = 0; i < Course.flyN; i++)
                if (i == 0 || Course.flyLeg[i] != Course.flyLeg[i - 1])
                    b.append(String.format(" leg %d at #%d (%.0f %.1f %.0f)", Course.flyLeg[i], i, Course.fly[i * 3], Course.fly[i * 3 + 1], Course.fly[i * 3 + 2]));
            System.out.println(b);
        } else if (c.equals("atlow")) {
            // atlow X Z [RADIANS]: her put down at (x, z) on the street's level, under whatever is over it
            Runner r = world.runner;
            float x = f(p[1]), z = f(p[2]);
            r.put(x, world.city.ground(x, z, City.WALK_TOP, 0.5f), z, p.length > 3 ? f(p[3]) : r.heading);
            r.recenter();
            step();
        } else if (c.equals("at")) {
            // at X Z [RADIANS]: her put down at (x, z) on whatever is there, facing so, the eye behind her
            Runner r = world.runner;
            float x = f(p[1]), z = f(p[2]);
            r.put(x, world.city.ground(x, z, 100f, 0f), z, p.length > 3 ? f(p[3]) : r.heading);
            r.recenter();
            step();
        } else if (c.equals("carat")) {
            // carat X Z RADIANS: the pickup she drives put down there, still, as it is (what it tows comes after it)
            Pickup q = world.driving;
            if (q != null) {
                q.x = f(p[1]);
                q.z = f(p[2]);
                q.heading = f(p[3]);
                q.speed = 0f;
            }
            step();
        } else if (c.equals("topass")) {
            // topass [METERS]: at the wheel on the road out, so far short of the heap in the pass
            float back = p.length > 1 ? f(p[1]) : 40f;
            float z = City.PASS_Z - back;
            float h = (float) Math.atan2(City.routeX(z + 1f) - City.routeX(z - 1f), 2f);
            world.standDrive(City.routeX(z), z, h);
            step();
            System.out.println(String.format("%7.2fs  at the wheel at %.1f %.1f, the heap at %.1f %.1f", time, City.routeX(z), z, City.routeX(City.PASS_Z), City.PASS_Z));
        } else if (c.equals("tapon")) {
            // tapon: a tap on the button that takes her on (the pickup's, or on foot)
            world.touch(World.DOWN, 0, world.liftButtonX(), world.liftButtonY());
            world.touch(World.UP, 0, world.liftButtonX(), world.liftButtonY());
            step();
        } else if (c.equals("putby")) {
            // putby: the job now put by, as from under the pause
            System.out.println(String.format("%7.2fs  %s", time, world.standSkip()));
            step();
        } else if (c.equals("heap")) {
            // heap: the heap in the pass, told: its pieces, whether the way through is open, the call out's step
            Rescue rs = world.rescue;
            if (rs == null) System.out.println(String.format("%7.2fs  no heap", time));
            else System.out.println(String.format("%7.2fs  heap: %d pieces, %s (widest %.1f m, %d in the road), step %d, clock %.1f; her at %.1f %.1f", time,
                    rs.fall.count(), rs.fall.open() ? "open" : "blocked", rs.fall.gap, rs.fall.standing, rs.step, rs.clock, world.runner.x, world.runner.z));
        } else if (c.equals("drivein")) {
            // drivein X Z RADIANS: her at the wheel at (x, z), facing so (the pickup she drives, or a duty pickup put there)
            world.standDrive(f(p[1]), f(p[2]), f(p[3]));
            step();
            Pickup q = world.driving;
            if (q == null) System.out.println(String.format("%7.2fs  out of the wheel at once, at %.1f %.1f", time, world.runner.x, world.runner.z));
            else System.out.println(String.format("%7.2fs  at the wheel at %.1f %.1f, %d crates on", time, q.x, q.z, q.load));
        } else if (c.equals("draughts")) {
            // draughts [LEVEL]: the board from home's list, David so good
            world.standTable(World.DRAUGHTS, p.length > 1 ? Integer.parseInt(p[1]) : -1);
            step();
        } else if (c.equals("dominoes")) {
            // dominoes [LEVEL]: the dominoes from home's list, Sofia so good
            world.standTable(World.DOMINOES, p.length > 1 ? Integer.parseInt(p[1]) : -1);
            step();
        } else if (c.equals("chess") || c.equals("mates")) {
            // chess [LEVEL]: the whole game, Jose so good; mates [K]: his K-th problem at once
            if (c.equals("mates") && p.length > 1) kept.put("matesgames", Integer.parseInt(p[1]));
            world.standTable(c.equals("chess") ? World.CHESS : World.MATES, c.equals("chess") && p.length > 1 ? Integer.parseInt(p[1]) : -1);
            step();
        } else if (c.equals("chessmove")) {
            // chessmove M...: moves of hers by the squares' names, each once it is her turn
            for (int k = 1; k < p.length; k++) {
                int guard = 0;
                while (world.table instanceof ChessTable && !((ChessTable) world.table).standMove(p[k]) && guard++ < 600) step();
                System.out.println(String.format("%7.2fs  %s", time, world.table == null ? "no table" : world.table.stands()));
            }
        } else if (c.equals("dominoesat")) {
            // dominoesat both|none: played on till one of hers goes at both ends (and is taken up), or none does
            int guard = 0;
            while (world.table instanceof DominoTable && !world.table.done() && guard++ < 40000) {
                if (((DominoTable) world.table).standAt(p[1].equals("both"), list.w, list.h)) break;
                world.table.standPlay(0);
                step();
            }
            System.out.println(String.format("%7.2fs  %s", time, world.table.stands()));
        } else if (c.equals("draughtsmove")) {
            // draughtsmove AHEAD: a move of hers, as one who looks so far would make it, by touches
            System.out.println(String.format("%7.2fs  %s", time, world.standTablePlay(Integer.parseInt(p[1]))));
            step();
        } else if (c.equals("draughtsgame")) {
            // draughtsgame AHEAD: the game played out so to its end
            int guard = 0;
            while (world.table != null && world.tableOn && !world.table.done() && guard++ < 40000) {
                world.table.standPlay(Integer.parseInt(p[1]));
                step();
            }
            System.out.println(String.format("%7.2fs  %s", time, world.standTablePlay(0)));
        } else if (c.equals("draughtssquare")) {
            // draughtssquare NAME...: her finger on squares by their names (c3), each touched where it is in the frame
            for (int k = 1; k < p.length; k++) {
                float[] xy = new float[2];
                if (world.table != null && ((DraughtsTable) world.table).standWhere(p[k], xy)) {
                    world.touch(World.DOWN, 0, xy[0], xy[1]);
                    world.touch(World.UP, 0, xy[0], xy[1]);
                }
                step();
            }
        } else if (c.equals("inroom")) {
            // inroom U V: her put down in the room she is in, at (u, v) of its frame (across, in from its door)
            world.standInRoom(f(p[1]), f(p[2]));
            step();
        } else if (c.equals("store")) {
            // store: her in the warehouse, in at its small door
            world.standStore();
            step();
        } else if (c.equals("dartsflick")) {
            // dartsflick UP SLANT: her dart flicked so fast up (frame pixels a second), the flick slanting so (degrees)
            if (world.darts != null) world.darts.standFlick(f(p[1]), (float) Math.toRadians(f(p[2])));
            step();
        } else if (c.equals("darts")) {
            // darts: the match, told
            System.out.println(String.format("%7.2fs  %s", time, world.standDarts()));
        } else if (c.equals("roomat")) {
            // roomat U V Y FU FV: her put in the room she is in at (u, v), so high, facing the way (fu, fv) of its frame
            Indoors in = world.indoors;
            world.runner.put(in.wx(f(p[1]), f(p[2])), f(p[3]), in.wz(f(p[1]), f(p[2])), in.heading(f(p[4]), f(p[5])));
            world.runner.recenter();
            step();
        } else if (c.equals("roomprobe")) {
            // roomprobe U V FEET: what the room says at (u, v) for feet so high: the ground, pushed out to, the ceiling
            Indoors in = world.indoors;
            float x = in.wx(f(p[1]), f(p[2])), z = in.wz(f(p[1]), f(p[2])), feet = f(p[3]);
            float[] q = {x, z};
            boolean hit = in.push(q, 0.4f, feet);
            System.out.println(String.format("probe %s %s at %s: ground %.2f, push %s to %.2f %.2f, ceiling %.2f", p[1], p[2], p[3], in.ground(x, z, feet, 0.6f), hit, in.u(q[0], q[1]), in.v(q[0], q[1]), in.ceiling(x, z, feet)));
        } else if (c.equals("roomtrace")) {
            // roomtrace SECONDS: where she is in the room's frame every tenth of a second
            Indoors in = world.indoors;
            Runner r = world.runner;
            for (int i = 0, n = Math.round(f(p[1]) / DT); i < n; i++) {
                step();
                if (i % 6 == 0) System.out.println(String.format("%7.2fs  %.2f %.2f feet %.2f state %d speed %.1f", time, in.u(r.x, r.z), in.v(r.x, r.z), r.y, r.state, r.speed));
            }
        } else if (c.equals("roomwhere")) {
            // roomwhere: where she is in the room's frame, and how high
            Indoors in = world.indoors;
            Runner r = world.runner;
            System.out.println(String.format("%7.2fs  in the room at %.2f %.2f, feet %.2f", time, in.u(r.x, r.z), in.v(r.x, r.z), r.y));
        } else if (c.equals("panel")) {
            // panel N: the open panel's first N pieces mended; panel switch: its main switch touched; panel skip: the way past
            System.out.println(String.format("%7.2fs  %s", time, world.standPanel(p[1].equals("switch") ? -1 : p[1].equals("skip") ? -2 : Integer.parseInt(p[1]))));
            step();
        } else if (c.equals("help")) {
            // help: a touch on the sign of a question by the briefing, if it is there, told
            System.out.println(String.format("%7.2fs  %s", time, world.standHelp() ? "the story opened" : "no sign of a question"));
            step();
        } else if (c.equals("backsign")) {
            // backsign: a touch on the sign of the way back over a choice, if it is there, told
            System.out.println(String.format("%7.2fs  %s", time, world.standBack() ? "the screen let go" : "no sign of the way back"));
            step();
        } else if (c.equals("storytap")) {
            // storytap: a touch on the open story's page: it closes
            world.standStoryTap();
            step();
            System.out.println(String.format("%7.2fs  story %s", time, world.story == null ? "closed" : "still open"));
        } else if (c.equals("sofa")) {
            // sofa: in home's room, down on the sofa, as if she had come in at the door and up to it
            world.standSofa();
            step();
        } else if (c.equals("home")) {
            // home: in her head, home's choice on the screen
            world.standHome();
            step();
        } else if (c.equals("pick")) {
            // pick K: a touch on the line of home's choice that picks K (1 the hunt, 2 the folder, 3 the delivery, 0 on)
            if (world.standPick(Integer.parseInt(p[1]))) System.out.println(String.format("%7.2fs  picked %s", time, p[1]));
            else System.out.println(String.format("%7.2fs  no such line on the screen", time));
            step();
        } else if (c.equals("boatat")) {
            // boatat X Z RADIANS: the island's yacht put there, her at its helm
            boolean ok = world.standBoatAt(f(p[1]), f(p[2]), f(p[3]));
            step();
            Pickup q = world.driving;
            System.out.println(String.format("%7.2fs  %s", time, ok && q != null
                    ? String.format("at the helm at %.1f %.1f, heading %.2f, afloat %b", q.x, q.z, q.heading, Pickup.floats(q.x, q.z, q.heading, world.city))
                    : "no yacht out"));
        } else if (c.equals("boat")) {
            // boat: her at the helm of the island's yacht, wherever it lies
            boolean ok = world.standBoat();
            step();
            Pickup q = world.driving;
            System.out.println(String.format("%7.2fs  %s", time, ok && q != null
                    ? String.format("at the helm at %.1f %.1f, heading %.2f, afloat %b", q.x, q.z, q.heading, Pickup.floats(q.x, q.z, q.heading, world.city))
                    : "no yacht out"));
        } else if (c.equals("sofasign")) {
            // sofasign: a touch on the sign over home's sofa, if it is there
            System.out.println(String.format("%7.2fs  %s", time, world.standSofaSign() ? "the sofa's sign touched" : "no sign over the sofa"));
            step();
        } else if (c.equals("listsign")) {
            // listsign: a touch on the sign of the list over home's choice
            System.out.println(String.format("%7.2fs  %s", time, world.standList() ? "the list asked for" : "no sign of the list"));
            step();
        } else if (c.equals("turn")) {
            // turn RADIANS: her turned so much from where she faces
            Runner r = world.runner;
            r.put(r.x, r.y, r.z, r.heading + f(p[1]));
            step();
        } else if (c.equals("lang")) {
            // lang CODE: the game speaks this language from now on
            lang = p[1];
            Lang.use(this, lang);
        } else if (c.equals("dispatch")) {
            // dispatch [done]: the dispatcher's room now, with the briefing, or the report
            world.standDispatch(p.length > 1 && p[1].equals("done"));
        } else if (c.equals("opening")) {
            // the opening played from its start
            world.startOpening();
        } else if (c.equals("close")) {
            // close: the screen in her head gone at once, the street on
            world.skipOpening();
            step();
        } else if (c.equals("skip")) {
            // the opening skipped, as a touch does
            world.touch(World.DOWN, 1f, 1f);
            world.touch(World.UP, 1f, 1f);
        } else if (c.equals("birds")) {
            // a flock across the far end of the street now
            world.standFliers(1, 0f);
            step();
        } else if (c.equals("plane")) {
            // plane SECONDS: a plane high up that has flown so long, its trail behind it
            world.standFliers(2, f(p[1]));
            step();
        } else if (c.equals("chasebot")) {
            // chasebot SECONDS [SHOTEVERY PREFIX [once]]: a finger that runs after the nearest brum as a player
            // would, turning toward her by sideways moves of its own, never more than a hand's
            // width a frame
            float secs = f(p[1]), every = p.length > 2 ? f(p[2]) : 0f;
            String prefix = p.length > 3 ? p[3] : "b";
            float fx = World.W * 0.5f, fy = 600f, next = every;
            world.touch(World.DOWN, fx, fy);
            int n = Math.round(secs / DT), k = 0;
            // the way she went, dropped behind her as she runs; the finger follows it, crumb by crumb
            java.util.ArrayDeque<float[]> crumbs = new java.util.ArrayDeque<float[]>();
            float dropAt = 0f;
            Chase after = null;
            int caughtWas = world.mission.caught();
            int wi = 0, wj = 0;
            boolean routing = false;
            float stuck = 0f, dodge = 0f, firstAt = -1f, lastAt = -1f, dodgeSide = 1f;
            int dodges = 0;
            int nextAfter = 0, nextThrow = 0;
            float thrownAt = -1f;
            int thrownSeen = world.toss.thrown;
            // chasebot ... once: the finger lifted as soon as one is caught; notap: never a tap,
            // the mallet left to throw itself at one run down
            boolean once = false, notap = false;
            for (int a = 4; a < p.length; a++) {
                if (p[a].equals("once")) once = true;
                if (p[a].equals("notap")) notap = true;
            }
            boolean endShot = false;
            for (int i = 0; i < n; i++) {
                Runner r = world.runner;
                Chase ch = world.chase;
                if (ch != after) {
                    // another one to go after: its trail, not the last one's
                    crumbs.clear();
                    after = ch;
                    routing = false;
                }
                if (i * DT >= dropAt) {
                    crumbs.add(new float[]{ch.x, ch.z});
                    dropAt += 0.25f;
                }
                while (crumbs.size() > 1) {
                    float[] c0 = crumbs.peek();
                    float ddx = c0[0] - r.x, ddz = c0[1] - r.z;
                    if (ddx * ddx + ddz * ddz < 16f) crumbs.poll();
                    else break;
                }
                float[] goal;
                // one waiting is gone to along the streets until it is down the same street as her
                boolean sameStreet = Math.abs(r.x - ch.x) < 8f || Math.abs(r.z - ch.z) < 8f;
                if (!ch.done() && (ch.apart > 60f || (ch.state == Chase.WAITING && !sameStreet))) {
                    // far off: along the streets, crossing to crossing, the longer way first
                    if (!routing) {
                        wi = Math.round(r.x / City.CELL);
                        wj = Math.round(r.z / City.CELL);
                        routing = true;
                    }
                    float gx = wi * City.CELL, gz = wj * City.CELL;
                    if ((gx - r.x) * (gx - r.x) + (gz - r.z) * (gz - r.z) < 36f) {
                        int ti = Math.round(ch.x / City.CELL), tj = Math.round(ch.z / City.CELL);
                        if (Math.abs(ti - wi) >= Math.abs(tj - wj)) wi += Integer.signum(ti - wi);
                        else wj += Integer.signum(tj - wj);
                    }
                    // down its own side of the street, as the traffic goes, clear of the parked cars
                    gx = wi * City.CELL;
                    gz = wj * City.CELL;
                    if (Math.abs(gx - r.x) > Math.abs(gz - r.z)) {
                        float sx = Math.signum(gx - r.x);
                        goal = new float[]{r.x + Math.max(-10f, Math.min(10f, gx - r.x)), gz - sx * 1.6f};
                    } else {
                        float sz = Math.signum(gz - r.z);
                        goal = new float[]{gx + sz * 1.6f, r.z + Math.max(-10f, Math.min(10f, gz - r.z))};
                    }
                    crumbs.clear();
                } else {
                    routing = false;
                    goal = ch.apart < 12f || crumbs.isEmpty() ? new float[]{ch.x, ch.z} : crumbs.peek();
                }
                // held up (a car, a lamp post): a step aside to the right for a moment
                stuck = r.speed < 1f ? stuck + DT : 0f;
                if (stuck > 0.6f) {
                    // a step aside, to the right and the left by turns, longer each time it fails
                    dodge = 1.2f + 0.4f * (dodges % 4);
                    dodgeSide = (dodges++ % 2 == 0) ? 1f : -1f;
                    stuck = 0f;
                }
                if (dodge > 0f) {
                    dodge -= DT;
                    goal = new float[]{r.x + dodgeSide * (float) Math.cos(r.heading) * 4f + (float) Math.sin(r.heading),
                            r.z - dodgeSide * (float) Math.sin(r.heading) * 4f + (float) Math.cos(r.heading)};
                } else if (r.speed > 5f) dodges = 0;
                float want = (float) Math.atan2(goal[0] - r.x, goal[1] - r.z);
                float dd = want - r.heading;
                while (dd > Math.PI) dd -= 2f * (float) Math.PI;
                while (dd < -Math.PI) dd += 2f * (float) Math.PI;
                float px = Math.max(-6f, Math.min(6f, dd / (float) (Math.PI / 2) * Runner.QUARTER));
                fx += px;
                if (fx < 20f || fx > World.W - 20f) {
                    // the edge of the glass: lift and put the finger back in the middle
                    world.touch(World.UP, fx, fy);
                    fx = World.W * 0.5f;
                    world.touch(World.DOWN, fx, fy);
                }
                world.touch(World.MOVE, fx, fy);
                int was = world.chase.struck;
                step();
                int got = world.mission.caught();
                if (world.chase.struck != was)
                    System.out.println(String.format("%7.2fs  struck by a car, %.0f m off", time, world.chase.apart));
                if (world.toss.thrown != thrownSeen) {
                    thrownSeen = world.toss.thrown;
                    System.out.println(String.format("%7.2fs  hammer flies, %.1f m", time, world.chase.apart));
                }
                if (!notap && world.toss.state == Toss.HELD && !r.inAir() && Toss.pick(r, world.brums()) == ch
                        && ch.apart < THROW_AT && !ch.done()) {
                    // near enough and ahead: a tap, and the finger back down
                    world.touch(World.UP, fx, fy);
                    step();
                    world.touch(World.DOWN, fx, fy);
                    step();
                    world.touch(World.UP, fx, fy);
                    step();
                    world.touch(World.DOWN, fx, fy);
                    System.out.println(String.format("%7.2fs  tap: the mallet, %.1f m off", time, ch.apart));
                    // shots from the moment of the tap: the stop, the swing, the mallet out
                    if (thrownAt < 0f) thrownAt = time + 0.33f;
                }
                if (notap && thrownAt < 0f && world.toss.state == Toss.WINDUP) thrownAt = time + 0.33f;
                float[] afterThrow = {-0.3f, -0.12f, 0.06f};
                if (thrownAt >= 0f && nextThrow < afterThrow.length && time - thrownAt >= afterThrow[nextThrow])
                    shot(prefix + "t" + nextThrow++);
                if (once && got > 0 && nextThrow >= afterThrow.length) {
                    caughtWas = got;
                    break;
                }
                if (got != caughtWas) {
                    System.out.println(String.format("%7.2fs  caught %d of %d (clock %.1f)", time, got, world.mission.brums.length, world.mission.clock));
                    if (got == 1) firstAt = time;
                    if (got == world.mission.brums.length) lastAt = time;
                }
                // the first one caught looked at as it falls apart, and the end of the hunt
                float[] after1 = {0.1f, 0.4f, 1.0f, 2.2f, 5f};
                if (firstAt >= 0f && nextAfter < after1.length && time - firstAt >= after1[nextAfter])
                    shot(prefix + "c" + nextAfter++);
                if (lastAt >= 0f && !endShot && time - lastAt >= 1.5f) {
                    shot(prefix + "end");
                    endShot = true;
                }
                caughtWas = got;
                if (System.getenv("HUNTLOG") != null && i % 300 == 0)
                    System.out.println(String.format("%7.2fs  target %.0f m, state %d, speed %.1f, runner %.1f %s at %.1f %.1f y %.1f wp %d %d h %.2f",
                            time, world.chase.apart, world.chase.state, world.chase.speed, world.runner.speed, routing ? "routing" : "trail", world.runner.x, world.runner.z, world.runner.y, wi, wj, world.runner.heading));
                if (every > 0f && i * DT >= next) {
                    shot(prefix + (k++));
                    next += every;
                }
            }
            world.touch(World.UP, fx, fy);
        } else if (c.equals("atrival")) {
            // atrival K METERS: her put so far from rival K of the folder, on the ground, facing her
            Chase g = world.folder.rivals[Integer.parseInt(p[1])];
            float m = f(p[2]), x = g.x - m, z = g.z;
            // along the street she waits by: the way that is open, on the ground
            float[][] ways = {{-1f, 0f}, {1f, 0f}, {0f, -1f}, {0f, 1f}};
            for (float[] w : ways) {
                float wx = g.x + w[0] * m, wz = g.z + w[1] * m;
                if (Math.abs(world.city.ground(wx, wz, 100f, 0f) - g.y) < 0.3f) {
                    x = wx;
                    z = wz;
                    break;
                }
            }
            Runner r = world.runner;
            r.put(x, g.y, z, (float) Math.atan2(g.x - x, g.z - z));
            r.recenter();
            step();
        } else if (c.equals("brumahead")) {
            // the nearest brum put running down the street ahead of the start, as the chase once began
            world.chase.standAhead();
            step();
        } else if (c.equals("carbehind")) {
            // carbehind METERS SPEED SECONDS EVERY PREFIX: a car put behind her in her lane and
            // driven on at SPEED until it strikes her; the scene run on so long, shot so often
            world.cars.standBehind(world.chase, f(p[1]));
            float rush = f(p[2]), secs = f(p[3]), every = f(p[4]), next = 0f;
            int was = world.chase.struck, n = Math.round(secs / DT), k = 0;
            for (int i = 0; i < n; i++) {
                if (world.chase.struck == was) world.cars.speed[0] = rush;
                step();
                if (world.chase.struck != was && next == 0f) {
                    System.out.println(String.format("%7.2fs  struck by a car, %.0f m off", time, world.chase.apart));
                    next = 0.001f;
                }
                if (next > 0f && (next += DT) >= every) {
                    shot(p[5] + (k++));
                    next = 0.001f;
                }
            }
        } else if (c.equals("mission")) {
            // mission N: mission N now, round where she is
            world.standMission(Integer.parseInt(p[1]));
            Folder fo = world.folder;
            if (fo != null)
                System.out.println(String.format("%7.2fs  mission %d: the folder at %.0f %.1f %.0f, %.0f m off", time,
                        world.mission.round, fo.x, fo.y, fo.z, fo.apart(world.runner)));
        } else if (c.equals("nearfolder")) {
            // nearfolder [METERS [RADIANS]]: her put on the street before the lift nearest the folder,
            // so far out (6 m), facing its door, or turned so much from it
            float[] l = doorNearFolder();
            float out = p.length > 1 ? f(p[1]) : 6f, turn = p.length > 2 ? f(p[2]) : 0f;
            world.runner.put(l[0] + l[2] * out, City.WALK_TOP, l[1] + l[3] * out, (float) Math.atan2(-l[2], -l[3]) + turn);
            step();
        } else if (c.equals("fuzz")) {
            // fuzz SECONDS SEED: a careless finger: down, about, up, taps and flicks at random
            java.util.Random fr = new java.util.Random(Long.parseLong(p[2]));
            int n = Math.round(f(p[1]) / DT);
            float fx = World.W * 0.5f, fy = 500f;
            boolean down = false;
            for (int i = 0; i < n; i++) {
                int what = fr.nextInt(40);
                if (!down && what < 3) {
                    fx = 20f + fr.nextFloat() * (World.W - 40f);
                    fy = 100f + fr.nextFloat() * 500f;
                    world.touch(World.DOWN, fx, fy);
                    down = true;
                } else if (down && what < 2) {
                    world.touch(World.UP, fx, fy);
                    down = false;
                } else if (down && what < 14) {
                    fx += (fr.nextFloat() - 0.5f) * 30f;
                    fy += (fr.nextFloat() - 0.6f) * 40f;
                    world.touch(World.MOVE, fx, fy);
                }
                step();
            }
            if (down) world.touch(World.UP, fx, fy);
            System.out.println(String.format("%7.2fs  fuzz done, mission %d, her %.0f %.1f %.0f", time, world.mission.round,
                    world.runner.x, world.runner.y, world.runner.z));
        } else if (c.equals("doorlog")) {
            // doorlog SECONDS: the lift door nearest her told every tenth of a second (how far, which)
            int n = Math.round(f(p[1]) / DT);
            float[] l = new float[11], h = new float[8];
            for (int i = 0; i < n; i++) {
                step();
                if (i % 6 != 0) continue;
                Runner r = world.runner;
                boolean near = world.city.liftNear(r.x, r.z, r.y, 3f, l, h);
                System.out.println(String.format("%7.2fs  her %.2f %.2f %.2f h %.2f v %.2f air %b near %b door %.2f %.2f back %.0f face %.0f %.0f %s",
                        time, r.x, r.y, r.z, r.heading, r.speed, r.inAir(), near, l[0], l[1], l[10], l[2], l[3], world.indoors != null ? "IN" : ""));
            }
        } else if (c.equals("yardhouse")) {
            // yardhouse: her standing at the front door of the nearest house with a lift whose back looks on its yard
            Runner r = world.runner;
            float[] h = new float[8], l = new float[10], best = null;
            float bd = 1e9f;
            int ci = City.index(r.x), cj = City.index(r.z);
            for (int j = cj - 2; j <= cj + 2; j++)
                for (int i = ci - 2; i <= ci + 2; i++)
                    for (int k = 0; k < world.city.houses(i, j); k++) {
                        world.city.house(i, j, k, h);
                        if (h[7] != City.LIFT || !world.city.backClear(h, 0)) continue;
                        City.lift(h, 0, l);
                        float dd = (l[0] - r.x) * (l[0] - r.x) + (l[1] - r.z) * (l[1] - r.z);
                        if (dd < bd) {
                            bd = dd;
                            best = l.clone();
                        }
                    }
            r.put(best[0] + best[2] * 0.6f, City.WALK_TOP, best[1] + best[3] * 0.6f, (float) Math.atan2(-best[2], -best[3]) + 1.5708f);
            step();
        } else if (c.equals("folkrow")) {
            if (p[1].equals("off")) rowFirst = -1;
            else {
                rowFirst = Integer.parseInt(p[1]);
                rowMotion = p.length > 2 ? p[2] : "idle";
                rowT = p.length > 3 ? f(p[3]) : 0f;
                rowYaw = p.length > 4 ? f(p[4]) : (float) Math.PI * 0.5f - 0.35f;
            }
        } else if (c.equals("ladder")) {
            // ladder street|roof METERS: her put so far back from the nearest ladder whose foot is
            // on the pavement (a fire escape) or on a roof (up to the next roof), facing it
            Runner r = world.runner;
            float[] l = new float[6], best = null;
            float bd = 1e9f;
            boolean street = p[1].equals("street");
            for (float feet = street ? City.WALK_TOP : 5f; feet <= (street ? City.WALK_TOP : 40f); feet += 0.5f)
                if (world.city.ladderNear(r.x, r.z, feet, 120f, l)) {
                    float dd = (l[0] - r.x) * (l[0] - r.x) + (l[1] - r.z) * (l[1] - r.z);
                    if (dd < bd) {
                        bd = dd;
                        best = l.clone();
                    }
                }
            float back = f(p[2]);
            r.put(best[0] + best[4] * back, best[2], best[1] + best[5] * back, (float) Math.atan2(-best[4], -best[5]));
            System.out.println(String.format("%7.2fs  a ladder at %.1f %.1f, from %.1f to %.1f m, facing %.0f %.0f", time,
                    best[0], best[1], best[2], best[3], best[4], best[5]));
            step();
        } else if (c.equals("roofbot")) {
            // roofbot SECONDS EVERY PREFIX: a player after the folder over the roofs: put before the
            // fire escape of its row, runs at it and climbs, then along the middle of the row's roofs
            // to it, up the ladders where a roof stands higher, off the edges where it is lower
            Folder fo = world.folder;
            float[] w = new float[5];
            if (!fo.wayUp(world.city, w)) {
                System.out.println("no fire escape in the folder's row");
                return;
            }
            boolean alongX = Math.abs(fo.frontZ) > 0.5f;
            world.runner.put(w[0] + w[2] * 0.9f, City.WALK_TOP, w[1] + w[3] * 0.9f, (float) Math.atan2(-w[2], -w[3]));
            world.runner.recenter();
            float secs = f(p[1]), every = f(p[2]), next = 0f, upAt = -1f;
            int n = Math.round(secs / DT), k = 0;
            for (int i = 0; i < n; i++) {
                Runner r = world.runner;
                if (fo.hers || fo.theirs) break;
                if (r.climbing()) {
                    if (bdown) {
                        world.touch(World.UP, bx, by);
                        bdown = false;
                    }
                } else if (r.y < 2f) lead(w[0], w[1], 10f);
                else {
                    if (upAt < 0f) {
                        upAt = time;
                        System.out.println(String.format("%7.2fs  up on the roofs, %.0f m from the folder", time, (float) Math.hypot(fo.x - r.x, fo.z - r.z)));
                    }
                    // onto the middle of the row first, then along it to the folder
                    float off = alongX ? Math.abs(r.z - w[4]) : Math.abs(r.x - w[4]);
                    float gx = alongX ? (off > 0.8f ? r.x : fo.x) : (off > 0.8f ? w[4] : fo.x);
                    float gz = alongX ? (off > 0.8f ? w[4] : fo.z) : (off > 0.8f ? r.z : fo.z);
                    if (off > 0.8f) {
                        gx = alongX ? r.x + Math.signum(fo.x - r.x) * 1f : w[4];
                        gz = alongX ? w[4] : r.z + Math.signum(fo.z - r.z) * 1f;
                    }
                    // near it, the finger off: she slows to it rather than running past and off the roof
                    if (Math.hypot(fo.x - r.x, fo.z - r.z) < 4.5f && !r.inAir()) {
                        if (bdown) {
                            world.touch(World.UP, bx, by);
                            bdown = false;
                        }
                        if (r.speed < 1.5f) lead(fo.x, fo.z, 30f);
                    } else lead(gx, gz, 10f);
                }
                step();
                if (every > 0f && i * DT >= next) {
                    shot(p[3] + (k++));
                    next += every;
                }
            }
            if (bdown) world.touch(World.UP, bx, by);
            bdown = false;
            Runner r = world.runner;
            System.out.println(String.format("%7.2fs  %s, her %.1f %.1f %.1f, the folder %.0f m off", time,
                    fo.hers ? "she has the folder" : fo.theirs ? "a rival got it" : "not yet", r.x, r.y, r.z,
                    (float) Math.hypot(fo.x - r.x, fo.z - r.z)));
        } else if (c.equals("traffic")) {
            // traffic SECONDS: the town left to itself so long, the cars counted every ten seconds:
            // how many are about, and how many have stood still a while
            float secs = f(p[1]);
            int n = Math.round(secs / DT);
            float[] still = new float[Cars.MOST];
            int worst = 0;
            for (int i = 0; i < n; i++) {
                step();
                int stuck = 0, about = 0;
                for (int k = 0; k < Cars.MOST; k++) {
                    if (!world.cars.live(k)) continue;
                    about++;
                    still[k] = world.cars.speed[k] < 0.3f ? still[k] + DT : 0f;
                    if (still[k] > 6f) stuck++;
                }
                worst = Math.max(worst, stuck);
                if (i % Math.round(10f / DT) == 0)
                    System.out.println(String.format("%7.2fs  cars about %d, standing six seconds and more %d", time, about, stuck));
            }
            System.out.println(String.format("%7.2fs  the most standing at once: %d", time, worst));
        } else if (c.equals("athouse")) {
            // athouse arch|door|shut METERS: her in the street so far out from the front of the
            // nearest house with an arch, a way in (a hall with no lift), or before the house
            // nearest the middle of the nearest yard shut in (no arch), facing it
            String what = p[1];
            float back = f(p[2]);
            City city = world.city;
            float[] h = new float[8], best = null;
            float bd = 1e18f;
            int ri = City.index(world.runner.x), rj = City.index(world.runner.z);
            for (int j = rj - 3; j <= rj + 3; j++)
                for (int i = ri - 3; i <= ri + 3; i++) {
                    if (city.square(i, j)) continue;
                    if (what.equals("shut") && city.arched(i, j)) continue;
                    for (int k = 0; k < city.houses(i, j); k++) {
                        city.house(i, j, k, h);
                        if (what.equals("arch") && h[7] != City.ARCH) continue;
                        if (what.equals("door") && h[7] != City.DOOR) continue;
                        // not home: its door takes her into her head
                        if (City.home(h[0], h[1])) continue;
                        float dd = (h[0] - world.runner.x) * (h[0] - world.runner.x) + (h[1] - world.runner.z) * (h[1] - world.runner.z);
                        if (dd < bd) {
                            bd = dd;
                            best = h.clone();
                        }
                    }
                }
            if (best == null) {
                System.out.println("no such house about");
                return;
            }
            float half = Math.abs(best[5]) * best[2] + Math.abs(best[6]) * best[3];
            float x = best[0] + best[5] * (half + back), z = best[1] + best[6] * (half + back);
            world.runner.put(x, world.city.ground(x, z), z, (float) Math.atan2(-best[5], -best[6]));
            world.runner.recenter();
            System.out.println(String.format("%7.2fs  before a house (%s) at %.1f %.1f", time, what, best[0], best[1]));
            step();
        } else if (c.equals("inyard")) {
            // inyard: her in the middle of the yard of the block she is by, facing north
            float mx = (City.index(world.runner.x) + 0.5f) * City.CELL, mz = (City.index(world.runner.z) + 0.5f) * City.CELL;
            world.runner.put(mx, world.city.ground(mx, mz), mz, 0f);
            world.runner.recenter();
            step();
        } else if (c.equals("duty")) {
            // duty METERS: her put so far out from the driver's door of the nearest duty pickup, facing it
            Pickup best = null;
            float bd = 1e18f;
            for (Pickup q : world.duty.all) {
                float dd = (q.x - world.runner.x) * (q.x - world.runner.x) + (q.z - world.runner.z) * (q.z - world.runner.z);
                if (dd < bd) {
                    bd = dd;
                    best = q;
                }
            }
            if (best == null) {
                System.out.println("no duty pickup about");
                return;
            }
            float[] at = new float[2];
            best.door(f(p[1]), at);
            world.runner.put(at[0], world.city.ground(at[0], at[1]), at[1], (float) Math.atan2(best.x - at[0], best.z - at[1]));
            world.runner.recenter();
            System.out.println(String.format("%7.2fs  by a duty pickup at %.1f %.1f", time, best.x, best.z));
            step();
        } else if (c.equals("pedal")) {
            // pedal SECONDS SIDEWAYS DOWNWARD EVERY PREFIX: at the wheel, the thumb on the steering
            // wheel held so far aside, and up full on the throttle (or, DOWNWARD past 20, so far down
            // on the brake), shot so often; the speed told
            float secs = f(p[1]), sx = f(p[2]), sy = f(p[3]), every = f(p[4]), next = 0f;
            float wx = World.W * 0.4f, wy = 520f, dy = sy > 20f ? sy : -World.CAR_R;
            world.touch(World.DOWN, 0, wx, wy);
            step();
            world.touch(World.MOVE, 0, wx + sx, wy + dy);
            int n = Math.round(secs / DT), k = 0;
            for (int i = 0; i < n; i++) {
                step();
                if (every > 0f && i * DT >= next) {
                    shot(p[5] + (k++));
                    next += every;
                }
            }
            world.touch(World.UP, 0, wx + sx, wy + dy);
            Pickup q = world.driving;
            System.out.println(q == null ? String.format("%7.2fs  not at the wheel", time)
                    : String.format("%7.2fs  at the wheel: %.1f m/s, gear %d, at %.1f %.1f heading %.2f", time, q.speed, q.gear, q.x, q.z, q.heading));
        } else if (c.equals("rescue")) {
            // rescue: the call out's step, whether the pass is clear, its clock
            Rescue rs = world.rescue;
            System.out.println(rs == null ? String.format("%7.2fs  no call out", time)
                    : String.format("%7.2fs  call out: step %d, pass %s, clock %.1f", time, rs.step, rs.cleared() ? "clear" : "blocked", rs.clock));
        } else if (c.equals("like")) {
            // like N HEARTS: so many likes come in, so many hearts poured for them
            world.like(Integer.parseInt(p[1]), Integer.parseInt(p[2]));
            System.out.println(String.format("%7.2fs  liked %s: likes %d", time, p[1], world.likes));
        } else if (c.equals("paid")) {
            // paid N: as if the job just done had brought so many likes (for "dispatch done")
            world.standPaid(Integer.parseInt(p[1]));
        } else if (c.equals("onroof")) {
            // onroof: her put on the roof of the nearest car going along, facing as it goes
            Cars k = world.cars;
            int best = k.nearestGoing(world.runner.x, world.runner.z, 3f);
            if (best < 0) System.out.println("no car going along");
            else {
                world.runner.put(k.x[best], k.roofOf(best), k.z[best], k.heading[best]);
                world.runner.recenter();
                step();
                System.out.println(String.format("%7.2fs  on the roof of car %d at %.1f %.1f, going %.1f", time, best, k.x[best], k.z[best], k.speed[best]));
            }
        } else if (c.equals("wheel")) {
            // wheel: at the wheel or not, how fast, where the pickup she drives (or last left) is
            Pickup q = world.driving;
            System.out.println(String.format("%7.2fs  %s", time, q != null
                    ? String.format("at the wheel, %.1f m/s, at %.1f %.1f", q.speed, q.x, q.z)
                    : String.format("on foot at %.1f %.1f", world.runner.x, world.runner.z)));
        } else if (c.equals("cars")) {
            // cars [METERS]: the cars round her, each told; the people waiting at zebras and crossing on them
            float far = p.length > 1 ? f(p[1]) : 60f;
            Runner r = world.runner;
            System.out.println(String.format("%7.2fs  traffic: waiting %d, crossing %d;%s", time, world.walkers.crossingNow(false),
                    world.walkers.crossingNow(true), world.cars.told(r.x, r.z, far)));
            System.out.println(String.format("%7.2fs  at zebras:%s", time, world.walkers.toldCrossing()));
        } else if (c.equals("lights")) {
            // lights I J: how the lights of crossing (I, J) stand for the cars along x and along z
            int li = Math.round(f(p[1])), lj = Math.round(f(p[2]));
            String[] says = {"green", "amber", "red"};
            System.out.println(String.format("%7.2fs  crossing %d %d: %s; along x %s, along z %s", time, li, lj,
                    Crossings.lit(li, lj) ? "lights" : "no lights", says[Crossings.light(li, lj, true)], says[Crossings.light(li, lj, false)]));
        } else if (c.equals("box")) {
            // box: a box on its own opened at once, as from home's list (keep boxes N first for its step)
            long t0 = System.nanoTime();
            world.standBox();
            System.out.println(String.format("%7.2fs  a box made in %.0f ms (%d laid, %d solved): %s", time, (System.nanoTime() - t0) / 1e6,
                    Bolts.laidLast, Bolts.solvedLast, world.standBolts(Integer.MAX_VALUE)));
            step();
        } else if (c.equals("bolts")) {
            // bolts K: step K of the charge's box's way played by a finger; bolts back: the way back; bolts: how it stands
            if (p.length > 1 && p[1].equals("all")) {
                // bolts all: the whole way at the fewest, a move every few frames
                for (int q = 0; world.bolts != null && q < 40 && !world.standBolts(Integer.MAX_VALUE).contains("free"); q++) {
                    System.out.println(String.format("%7.2fs  %s", time, world.standBolts(q)));
                    for (int fr = 0; fr < 6; fr++) step();
                }
                return;
            }
            int k = p.length < 2 ? Integer.MAX_VALUE : p[1].equals("back") ? -1 : Integer.parseInt(p[1]);
            System.out.println(String.format("%7.2fs  %s, in hand %d", time, world.standBolts(k), world.kit.held));
            step();
        } else if (c.equals("tool")) {
            // tool N: in her hand the mallet (0) or the screwdriver (1)
            world.toss.tool = Math.round(f(p[1]));
        } else if (c.equals("wiresome")) {
            // wiresome K: the light's box open, its first K wires laid (all three: done)
            Fault fl = world.fault != null ? world.fault : world.stray;
            if (fl != null && fl.panel != null) fl.panel.standLay(Math.round(f(p[1])));
            step();
        } else if (c.equals("wires")) {
            // wires: the light's box open, every wire in it laid
            Fault fl = world.fault != null ? world.fault : world.stray;
            if (fl != null && fl.panel != null) fl.panel.standSolve();
            System.out.println(String.format("%7.2fs  %s", time, fl == null || fl.panel == null ? "no box open" : "the wires laid"));
            step();
        } else if (c.equals("straynow")) {
            // straynow: the next light to go wrong between jobs goes wrong now (a car into its post, if one comes; else of itself)
            world.standStrayNow();
            step();
        } else if (c.equals("strays")) {
            // strays: the lights gone wrong between jobs, their causes and boards
            System.out.println(String.format("%7.2fs  %s", time, world.standStrays()));
        } else if (c.equals("ramlight")) {
            // ramlight BACK SPEED: at the wheel, at the post of the nearest light so far short of it, going so fast
            boolean ok = world.standRamLight(f(p[1]), f(p[2]));
            System.out.println(String.format("%7.2fs  %s", time, ok ? "at a light's post" : "no light near, or not at the wheel"));
        } else if (c.equals("atfault")) {
            // atfault: her on foot at the box of the light gone wrong now, facing it
            Fault fl = world.fault != null ? world.fault : world.stray;
            if (fl != null) {
                world.runner.put(fl.boxX(), City.WALK_TOP, fl.boxZ() + 1.1f, (float) Math.PI);
                world.runner.recenter();
            }
            step();
        } else if (c.equals("fault")) {
            // fault: the light gone wrong now (the job's, or one of itself between jobs), its box, its panel
            Fault fl = world.fault != null ? world.fault : world.stray;
            System.out.println(fl == null ? String.format("%7.2fs  no light gone wrong", time)
                    : String.format("%7.2fs  %s light gone wrong at crossing %d %d, box %.1f %.1f, step %d%s", time, fl == world.fault ? "the job's" : "a stray",
                    fl.ci, fl.cj, fl.boxX(), fl.boxZ(), fl.step, fl.open() ? ", panel open" : ""));
        } else if (c.equals("wreck")) {
            // wreck X Z YAW: car 0 a wreck lying there, just come to rest
            world.cars.standWreck(0, f(p[1]), f(p[2]), f(p[3]));
        } else if (c.equals("oncoming")) {
            // oncoming METERS: at the wheel, car 0 coming at the pickup head on down the street, so far ahead
            if (world.driving != null) world.cars.standComing(world.driving, f(p[1]));
        } else if (c.equals("bedback")) {
            // bedback: her at the back of the nearest duty pickup's bed, facing it
            Pickup best = null;
            Runner r = world.runner;
            for (Pickup q : world.duty.all)
                if (q.truck() && (best == null || Math.hypot(q.x - r.x, q.z - r.z) < Math.hypot(best.x - r.x, best.z - r.z))) best = q;
            if (best != null) {
                float fx = (float) Math.sin(best.heading), fz = (float) Math.cos(best.heading);
                r.put(best.x - fx * 3.1f, world.city.ground(best.x - fx * 3.1f, best.z - fz * 3.1f), best.z - fz * 3.1f, best.heading);
                r.recenter();
            }
            step();
        } else if (c.equals("pickups")) {
            // pickups: the duty pickups out now, where each stands
            StringBuilder b = new StringBuilder();
            for (Pickup q : world.duty.all) b.append(String.format(" (%.0f %.0f)", q.x, q.z));
            System.out.println(String.format("%7.2fs  %d pickups out:%s", time, world.duty.all.size(), b));
        } else if (c.equals("where2")) {
            // where2: on foot, at the wheel, or at home, and the mission
            System.out.println(String.format("%7.2fs  %s, free %b, mission %d", time,
                    world.indoors != null ? "indoors" + (world.indoors.home ? " at home" : "") : world.driving != null ? "at the wheel" : "on foot",
                    world.free, world.mission.round) + (world.archive != null ? ", archive step " + world.archive.step : "") + (world.mend != null ? ", mend step " + world.mend.step : "") + (world.tow != null ? ", tow step " + world.tow.step : ""));
        } else if (c.equals("likes")) {
            // likes: how many in all, and whether hearts are in the air
            System.out.println(String.format("%7.2fs  likes %d%s", time, world.likes, world.hearts.busy() ? ", hearts up" : ""));
        } else if (c.equals("free")) {
            // free: no mission now, the town hers till she goes home for the next
            world.standFree();
            System.out.println(String.format("%7.2fs  free", time));
        } else if (c.equals("tremble")) {
            // tremble SECONDS AMPLITUDE [SIDEWAYS DOWNWARD]: at the wheel, a finger held where it came
            // down (or so far from there), shaking aside and up and down by up to so many pixels, as a
            // thumb does; how far the heading strays told
            float secs = f(p[1]), amp = f(p[2]), bx = p.length > 4 ? f(p[3]) : 0f, by = p.length > 4 ? f(p[4]) : 0f;
            float fx = World.W * 0.5f, fy = 480f;
            java.util.Random shake = new java.util.Random(7);
            world.touch(World.DOWN, fx, fy);
            step();
            Pickup q = world.driving;
            float h0 = q == null ? 0f : q.heading, x0 = q == null ? 0f : q.x, z0 = q == null ? 0f : q.z, most = 0f, sum = 0f;
            int n = Math.round(secs / DT);
            for (int i = 0; i < n; i++) {
                if (i % 3 == 0) world.touch(World.MOVE, fx + bx + (shake.nextFloat() * 2f - 1f) * amp, fy + by + (shake.nextFloat() * 2f - 1f) * amp);
                step();
                if (q != null) {
                    float d = Math.abs(q.heading - h0);
                    most = Math.max(most, d);
                    sum += d * d;
                }
            }
            world.touch(World.UP, fx, fy);
            if (q != null) {
                float side = Math.abs((q.x - x0) * (float) Math.cos(h0) - (q.z - z0) * (float) Math.sin(h0));
                System.out.println(String.format("%7.2fs  trembling: %.1f m/s, heading strays %.3f at most, %.3f on the whole, %.1f m aside",
                        time, q.speed, most, (float) Math.sqrt(sum / n), side));
            }
        } else if (c.equals("leadbench")) {
            // leadbench N SEED [noplan]: N times her put on clear ground in the town and led to clear
            // ground 6 to 20 m off; how many got there, in what time on average
            Runner.standNoPlan = p.length > 3 && p[3].equals("noplan");
            java.util.Random rr = new java.util.Random(Long.parseLong(p[2]));
            Runner r = world.runner;
            float[] q = new float[2];
            int tries = Integer.parseInt(p[1]), got = 0, done = 0;
            float spent = 0f;
            while (done < tries) {
                float sx = -200f + rr.nextFloat() * 500f, sz = 20f + rr.nextFloat() * 300f;
                float a = rr.nextFloat() * 6.283f, dist = 6f + rr.nextFloat() * (p.length > 4 ? f(p[4]) : 14f);
                float tx = sx + (float) Math.sin(a) * dist, tz = sz + (float) Math.cos(a) * dist;
                float sy = world.city.ground(sx, sz, 100f, 0f), ty = world.city.ground(tx, tz, 100f, 0f);
                if (Math.abs(sy - ty) > 0.3f || sy > 1f) continue;
                q[0] = sx; q[1] = sz;
                if (world.city.push(q, 0.5f, sy)) continue;
                q[0] = tx; q[1] = tz;
                if (world.city.push(q, 0.5f, ty)) continue;
                // something in the way on the straight line: only those count
                boolean blocked = false;
                for (float t = 1f; t < dist - 1f; t += 0.4f) {
                    q[0] = sx + (tx - sx) * t / dist; q[1] = sz + (tz - sz) * t / dist;
                    if (world.city.push(q, 0.4f, sy)) blocked = true;
                }
                if (!blocked) continue;
                done++;
                r.put(sx, sy, sz, a);
                r.recenter();
                r.lead(tx, tz, a);
                float tm = 0f;
                boolean ok = false;
                while (tm < 20f) {
                    step();
                    tm += DT;
                    if (r.arrived()) { ok = true; break; }
                    if (!r.led()) break;
                }
                if (ok) { got++; spent += tm; }
                else System.out.println(String.format("   missed: from %.1f %.1f to %.1f %.1f, ended at %.1f %.1f%s%s%s", sx, sz, tx, tz, r.x, r.z,
                        world.indoors != null ? ", indoors" : "", r.climbing() ? ", climbing" : "", world.driving != null ? ", driving" : ""));
                if (world.indoors != null || world.driving != null) { System.out.println("   (taken off the street: the bench stops)"); break; }
            }
            r.stopLead();
            System.out.println(String.format("%7.2fs  leadbench%s: %d of %d got there, %.1f s on average; planning %.1f ms all told, %.2f ms the longest", time,
                    Runner.standNoPlan ? " (no plan)" : "", got, tries, got > 0 ? spent / got : 0f, Runner.standPlanNanos / 1e6, Runner.standPlanWorst / 1e6));
            Runner.standPlanNanos = Runner.standPlanWorst = 0;
            Runner.standNoPlan = false;
        } else if (c.equals("testbrief")) {
            // testbrief: the drive test's briefing on home's screen, its sign of a question over it
            world.standTestBrief();
            step();
        } else if (c.equals("drivetest")) {
            // drivetest [auto PULL]: the night drive test begun at once; with auto, a rider of the stand's own
            world.standTest();
            world.standAuto = p.length > 1 && p[1].equals("auto");
            if (world.standAuto && p.length > 2) world.standAutoPull = f(p[2]);
            step();
            System.out.println(String.format("%7.2fs  drive test on: %s", time, world.testing ? "on the scooter by home's door" : "not begun"));
        } else if (c.equals("groundline")) {
            // groundline X0 Z0 X1 Z1 N FEET: the town's ground along the line at so many points, from so high
            float x0 = f(p[1]), z0 = f(p[2]), x1 = f(p[3]), z1 = f(p[4]), ft = f(p[6]);
            int n = Integer.parseInt(p[5]);
            StringBuilder b = new StringBuilder();
            for (int i = 0; i <= n; i++) {
                float x = x0 + (x1 - x0) * i / n, z = z0 + (z1 - z0) * i / n;
                b.append(String.format(" %.1f,%.1f:%.2f", x, z, world.city.ground(x, z, ft, 0.5f)));
            }
            System.out.println(b);
        } else if (c.equals("wallsnear")) {
            // wallsnear X Z R FEET: the town's walls within R of (x, z) that stand in the way of feet so high
            float x = f(p[1]), z = f(p[2]), r = f(p[3]), ft = f(p[4]);
            System.out.println(world.city.standWalls(x, z, r, ft));
        } else if (c.equals("testat")) {
            // testat LEG X Z HEADING: the drive test on that leg, her scooter put there
            world.standTestAt(Integer.parseInt(p[1]), f(p[2]), f(p[3]), f(p[4]));
            step();
        } else if (c.equals("testwhere")) {
            // testwhere SECONDS EVERY PREFIX: the test let run, her place and the checkpoint told so often, shot so often
            float secs = f(p[1]), every = f(p[2]), next = 0f;
            int n = Math.round(secs / DT), k = 0;
            for (int i = 0; i < n && world.testing; i++) {
                step();
                if (every > 0f && i * DT >= next) {
                    Pickup q = world.driving;
                    Companions cm = world.companions;
                    System.out.println(String.format("%7.2fs  gate %d%s, %s | club: %s", time, world.testGate, world.feastT >= 0f ? String.format(" (feast %.1f)", world.feastT) : "",
                            q == null ? "on foot" : String.format("at %.1f %.1f %.1f, %.1f m/s%s", q.x, q.y, q.z, q.speed, q.flying() ? ", flying" : ""),
                            String.format("g%d %.0f %.1f %.0f %.1f, g%d %.0f %.1f %.0f %.1f", cm.gate[0], cm.x[0], cm.y[0], cm.z[0], cm.speed[0],
                                    cm.gate[1], cm.x[1], cm.y[1], cm.z[1], cm.speed[1])));
                    if (p.length > 3) shot(p[3] + (k++));
                    next += every;
                }
            }
            System.out.println(String.format("%7.2fs  test %s", time, world.testing ? "still on" : "over"));
        } else if (c.equals("herdnear")) {
            // herdnear SECONDS EVERY: the game let run, her place and the nearest hot brum told so often
            float secs = f(p[1]), every = f(p[2]), next = 0f;
            int n = Math.round(secs / DT);
            for (int i = 0; i < n; i++) {
                step();
                if (i * DT >= next && world.herd != null) {
                    Runner r = world.runner;
                    System.out.println(String.format("%7.2fs  her %.1f %.1f %.1f%s; nearest of them %.1f m, after her %d, in the water %d",
                            time, r.x, r.y, r.z, r.swimming() ? " swimming" : "", world.herd.nearest(r.x, r.z), world.herd.coming(), world.herd.wading));
                    next += every;
                }
            }
        } else if (c.equals("roomlead")) {
            // roomlead U V [U V ...]: she goes by herself, one place after another in the room she is in; what came of each
            for (int k = 1; k + 1 < p.length; k += 2) {
                Indoors in = world.indoors;
                if (in == null) break;
                float u = f(p[k]), v = f(p[k + 1]), x = in.wx(u, v), z = in.wz(u, v), most = 0f;
                Runner r = world.runner;
                r.lead(x, z, (float) Math.atan2(x - r.x, z - r.z));
                int i = 0;
                for (; i < 420 && Math.hypot(r.x - x, r.z - z) > 0.5 && world.indoors == in; i++) {
                    step();
                    if (world.museum != null) most = Math.max(most, world.museum.hall.heat);
                }
                System.out.println(String.format("%7.2fs  to %.1f %.1f: at %.1f %.1f after %.1f s, hottest %.2f", time, u, v, in.u(r.x, r.z), in.v(r.x, r.z), i * DT, most));
            }
        } else if (c.equals("museumhall")) {
            // museumhall: whether a cool way leads through the museum's hall; what its job stands at
            Smoulder m = world.museum;
            System.out.println(String.format("%7.2fs  hall: way %d steps; step %d, heat %.2f, here %.2f, taken %.2f; still boxes %d balls %d", time,
                    world.indoors != null && world.indoors.museum ? MuseumHall.way(world.indoors) : -2, m == null ? -1 : m.step, m == null ? 0f : m.hall.heat,
                    m == null ? 0f : m.hall.here, m == null ? 0f : m.taken(), world.indoors == null ? 0 : world.indoors.still().count, world.indoors == null ? 0 : world.indoors.still().ballCount));
        } else if (c.equals("oldflat")) {
            // oldflat: her in the old house's flat, in at its door
            world.standOldFlat();
            step();
        } else if (c.equals("museumat")) {
            // museumat house|hall: the museum's job on to the old house, or into the hall with the look round it
            System.out.println(String.format("%7.2fs  %s", time, world.standMuseum(p[1].equals("hall"))));
            step();
        } else if (c.equals("secrethall")) {
            // secrethall [console]: in the secret hall at once (at the time machine's console)
            world.standSecret(p.length > 1 && p[1].equals("console"));
            step();
            System.out.println(String.format("%7.2fs  in the secret hall%s", time, p.length > 1 ? ", at the console" : ""));
        } else if (c.equals("navline")) {
            // navline: whether the navigator has a way drawn to a place now
            System.out.println(String.format("%7.2fs  navigator %s", time, world.nav.led() ? "leads (a line to the place)" : "has no line"));
        } else if (c.equals("tapsign")) {
            // tapsign lift|ladder|up|wheel|copter|book|enter|home|seat: a tap on the nearest sign of the kind on the glass, told
            int which = p[1].equals("ladder") ? Badges.LADDER : p[1].equals("up") ? Badges.UP : p[1].equals("wheel") ? Badges.WHEEL
                    : p[1].equals("copter") ? Badges.COPTER : p[1].equals("book") ? Badges.BOOK : p[1].equals("enter") ? Badges.ENTER : p[1].equals("home") ? Badges.HOME : p[1].equals("seat") ? Badges.SEAT : p[1].equals("screwdriver") ? Badges.SCREWDRIVER : Badges.LIFT;
            float[] at = new float[2];
            if (world.signOnGlass(which, at)) {
                System.out.println(String.format("%7.2fs  tap on the %s sign at %.0f %.0f", time, p[1], at[0], at[1]));
                world.touch(World.DOWN, at[0], at[1]);
                step();
                world.touch(World.UP, at[0], at[1]);
                step();
            } else System.out.println(String.format("%7.2fs  no %s sign on the glass", time, p[1]));
        } else if (c.equals("errand")) {
            // errand SECONDS EVERY PREFIX: no finger while she goes by herself, shot so often, her place told
            float secs = f(p[1]), every = f(p[2]), next = 0f;
            int n = Math.round(secs / DT), k = 0;
            for (int i = 0; i < n; i++) {
                step();
                if (every > 0f && i * DT >= next) {
                    shot(p[3] + (k++));
                    next += every;
                }
            }
            Runner r = world.runner;
            System.out.println(String.format("%7.2fs  her %.1f %.1f %.1f, %s, %s%s", time, r.x, r.y, r.z,
                    world.indoors != null ? "indoors" : "out of doors", world.onErrand() ? "on her errand" : "errand done",
                    r.climbing() ? ", climbing" : ""));
        } else if (c.equals("badges")) {
            // badges FROM|off: the buttons and signs from so far in the sheet, a dozen in a grid; off, as in play
            world.showAll = !p[1].equals("off");
            if (world.showAll) world.showFrom = Integer.parseInt(p[1]);
            step();
        } else if (c.equals("pet")) {
            // pet dog|cat|led METERS: her put so far out from the nearest stray dog (a led one, a
            // cat) toward the road, looking at it past her shoulder
            Pets pets = world.pets;
            boolean led = p[1].equals("led");
            int of = p[1].equals("cat") ? Pets.CAT : Pets.DOG, k = -1;
            float best = 1e18f;
            for (int q = 0; q < Pets.MOST; q++) {
                if (!pets.alive(q) || pets.kindOf(q) != of || led != pets.led(q)) continue;
                float dx = pets.x[q] - world.runner.x, dz = pets.z[q] - world.runner.z, dd = dx * dx + dz * dz;
                if (dd < best) {
                    best = dd;
                    k = q;
                }
            }
            if (k >= 0) {
                float mx = (City.index(pets.x[k]) + 0.5f) * City.CELL, mz = (City.index(pets.z[k]) + 0.5f) * City.CELL;
                float ox = pets.x[k] - mx, oz = pets.z[k] - mz, ol = (float) Math.sqrt(ox * ox + oz * oz);
                // out to the road: along whichever way is the nearer street
                if (Math.abs(ox) > Math.abs(oz)) {
                    ox = Math.signum(ox);
                    oz = 0f;
                } else {
                    oz = Math.signum(oz);
                    ox = 0f;
                }
                float back = f(p[2]), hx = pets.x[k] + ox * back, hz = pets.z[k] + oz * back;
                world.runner.put(hx, world.city.ground(hx, hz), hz, (float) Math.atan2(-ox, -oz) + 0.45f);
                System.out.println(String.format("%7.2fs  by the %s at %.1f %.1f", time, p[1], pets.x[k], pets.z[k]));
            } else System.out.println("no " + p[1] + " about");
            step();
        } else if (c.equals("square")) {
            // square garden|fountain BACK: her on the pavement south of the nearest square of the
            // kind, so far back from its middle, looking north into it
            boolean want = p[1].equals("garden");
            City city = world.city;
            float best = 1e9f, bx = 0f, bz = 0f;
            for (int j = -8; j <= 8; j++)
                for (int i = -8; i <= 8; i++) {
                    if (!city.square(i, j) || city.garden(i, j) != want) continue;
                    float mx = (i + 0.5f) * City.CELL, mz = (j + 0.5f) * City.CELL, dd = mx * mx + mz * mz;
                    if (dd < best) {
                        best = dd;
                        bx = mx;
                        bz = mz;
                    }
                }
            world.runner.put(bx, City.WALK_TOP, bz - f(p[2]), 0f);
            step();
        } else if (c.equals("delivery")) {
            // delivery: how the delivery goes, told
            Delivery dv = world.delivery;
            if (dv == null) System.out.println(String.format("%7.2fs  no delivery", time));
            else System.out.println(String.format("%7.2fs  delivery: step %d, clock %.1f, %s", time, dv.step, dv.clock,
                    world.driving != null ? world.driving.load + " crates on the pickup she drives" : "on foot"));
        } else if (c.equals("where")) {
            // where: her place, the eye's, and whether she is indoors, told
            Runner r = world.runner;
            System.out.println(String.format("%7.2fs  her %.1f %.1f %.1f, eye %.1f %.1f %.1f, %s", time, r.x, r.y, r.z,
                    r.eyeX, r.eyeY, r.eyeZ, world.indoors != null ? "indoors" : world.driving != null ? "at the wheel" : "out of doors") + (r.inAir() ? ", beats left " + r.beatsLeft() + (r.gliding ? ", gliding" : "") : "")
                    + (r.swimming() ? ", swimming" : "") + (r.climbing() ? ", on a ladder" : ""));
        } else if (c.equals("canalways")) {
            // canalways: the ladders up the canal's walls within 150 m of her, and the slipways' landings
            Runner r = world.runner;
            StringBuilder b = new StringBuilder(Canal.LADDER_N + " ladders; near:");
            for (int k = 0; k < Canal.LADDER_N; k++) {
                float lx = Canal.LADDERS[k * 4], lz = Canal.LADDERS[k * 4 + 1];
                if (Math.hypot(lx - r.x, lz - r.z) < 150f)
                    b.append(String.format(" [%.1f %.1f off %.0f %.0f]", lx, lz, Canal.LADDERS[k * 4 + 2], Canal.LADDERS[k * 4 + 3]));
            }
            for (int k = 0; k < Canal.SLIP_E.length; k++)
                b.append(String.format("; slipway %s bank, landing from z %.1f, x %.1f to %.1f", Canal.SLIP_E[k] < 0 ? "west" : "east",
                        Canal.SLIP_J[k] * City.CELL + Canal.SLIP_FROM, Canal.X_W + Canal.SLIP_E[k] * (Canal.HALF - Canal.SLIP_W), Canal.X_W + Canal.SLIP_E[k] * Canal.HALF));
            System.out.println(String.format("%7.2fs  %s", time, b));
        } else if (c.equals("onhut")) {
            // onhut [METERS]: her on the roof of the lift's house nearest the folder, standing at its
            // hut's door, or so far back from it, facing it
            float[] l = doorNearFolder();
            float back = p.length > 1 ? f(p[1]) : 0f;
            world.runner.put(l[8] - l[2] * back, l[5], l[9] - l[3] * back, (float) Math.atan2(l[2], l[3]));
            world.runner.recenter();
            step();
        } else if (c.equals("encore")) {
            // encore again / encore home: a puzzle from home's list won, its report up: one more, or out to the list
            System.out.println(String.format("%7.2fs  %s", time, world.standEncore(p.length > 1 && p[1].equals("again"))));
            step();
        } else if (c.equals("chutesolo")) {
            // chutesolo: a chute on its own opened at once (keep chutes N first for its step); chutesolo all: its way played, a touch every few frames
            if (p.length < 2) {
                long t0 = System.nanoTime();
                String st = world.standChuteSolo();
                System.out.println(String.format("%7.2fs  made in %.0f ms: %s", time, (System.nanoTime() - t0) / 1e6, st));
                step();
                return;
            }
            for (int k = 0; k < 20; k++) {
                String st = world.standChuteSoloTouch(k);
                System.out.println(String.format("%7.2fs  %s", time, st));
                for (int q = 0; q < 8; q++) step();
                if (st.endsWith("open") || st.startsWith("no")) break;
            }
        } else if (c.equals("chute")) {
            // chute K: a finger on washer K of the arcade's chute; chute skip / back / again; chute way: the whole way, a touch at a time
            if (p[1].equals("way")) {
                int[] way = world.arcade != null ? world.arcade.chute.way.clone() : new int[0];
                for (int k : way) {
                    System.out.println(String.format("%7.2fs  %s", time, world.standChute(k)));
                    for (int q = 0; q < 8; q++) step();
                }
                return;
            }
            int k = p[1].equals("skip") ? -1 : p[1].equals("back") ? -2 : p[1].equals("again") ? -3 : Integer.parseInt(p[1]);
            System.out.println(String.format("%7.2fs  %s", time, world.standChute(k)));
            step();
        } else if (c.equals("rink")) {
            // rink [auto|hand|off|on]: the rink's game now; its player by a hand or the finger, off the ice, put on it
            System.out.println(String.format("%7.2fs  %s", time, world.standRink(p.length > 1 ? p[1] : "")));
            step();
        } else if (c.equals("machine")) {
            // machine: what the arcade's machine is doing now
            System.out.println(String.format("%7.2fs  %s", time, world.standMachine()));
        } else if (c.equals("onhallhut")) {
            // onhallhut [METERS]: her on the town hall's roof, at its hut's door or so far back, facing it
            float dx = (City.TOWNHALL_I + 0.5f) * City.CELL, dz = City.TOWNHALL_J * City.CELL + City.FRONT - 1.5f;
            float[] l = new float[11], h = new float[8];
            if (!world.city.liftNear(dx, dz, 0f, 10f, l, h, true)) throw new IllegalStateException("no town hall lift");
            float back = p.length > 1 ? f(p[1]) : 0f;
            world.runner.put(l[8] - l[2] * back, l[5], l[9] - l[3] * back, (float) Math.atan2(l[2], l[3]));
            world.runner.recenter();
            step();
        } else if (c.equals("atlift")) {
            // atlift METERS: her in the street so far out from the door of the lift's house nearest the folder, facing it
            float[] l = doorNearFolder();
            float back = f(p[1]);
            world.runner.put(l[0] + l[2] * back, City.WALK_TOP, l[1] + l[3] * back, (float) Math.atan2(-l[2], -l[3]));
            world.runner.recenter();
            step();
        } else if (c.equals("wallsnear")) {
            // wallsnear X Z METERS: the walls of the town within so far of (x, z), told
            float x = f(p[1]), z = f(p[2]), m = f(p[3]);
            int ci = (int) Math.floor(x / City.CELL), cj = (int) Math.floor(z / City.CELL);
            for (int j = cj - 1; j <= cj + 1; j++)
                for (int i = ci - 1; i <= ci + 1; i++) {
                    City.Cell cl = world.city.cell(i, j);
                    for (int k = 0; k < cl.wallN; k++) {
                        int o = k * City.Cell.WALL;
                        float nx = Math.max(cl.walls[o], Math.min(x, cl.walls[o + 2])), nz = Math.max(cl.walls[o + 1], Math.min(z, cl.walls[o + 3]));
                        if ((nx - x) * (nx - x) + (nz - z) * (nz - z) > m * m) continue;
                        System.out.println(String.format("           wall %.1f %.1f - %.1f %.1f, top %.1f bottom %.1f (cell %d %d)", cl.walls[o], cl.walls[o + 1], cl.walls[o + 2], cl.walls[o + 3], cl.walls[o + 4], cl.walls[o + 5], i, j));
                    }
                }
            System.out.println(String.format("           ground %.2f, road %.2f, cone %.2f", world.city.ground(x, z), Mountain.road(x, z), Mountain.cone(x, z)));
        } else if (c.equals("roadscan")) {
            // roadscan: along the middle of the mountain's road, every meter, what stands in a pickup's way
            int hits = 0;
            float[] q = new float[2];
            for (float t = Mountain.A0 + 0.02f; t < Mountain.A0 + Mountain.SPAN; t += 1f / Mountain.roadR(t)) {
                float rr = Mountain.roadR(t), x = Mountain.MX + rr * (float) Math.sin(t), z = Mountain.MZ + rr * (float) Math.cos(t);
                for (float side = -2.5f; side <= 2.5f; side += 2.5f) {
                    q[0] = x + side * (float) Math.sin(t);
                    q[1] = z + side * (float) Math.cos(t);
                    float qx = q[0], qz = q[1];
                    if (world.city.push(q, 0.9f, Mountain.rise(t))) {
                        if (hits++ < 20) System.out.println(String.format("           in the way at %.1f %.1f (round %.2f, side %.1f)", qx, qz, (t - Mountain.A0) / 6.2832f, side));
                    }
                }
            }
            System.out.println("           road scanned: " + hits + " in the way");
        } else if (c.equals("navrun")) {
            // navrun SECONDS EVERY PREFIX: on foot, a finger that keeps her on the navigator's line,
            // a few meters on along it; shot so often (EVERY 0: none); where she is told at each
            float secs = f(p[1]), every = f(p[2]), next = 0f;
            int n = Math.round(secs / DT), k = 0;
            float[] way = new float[2];
            float screen = 0f;
            for (int i = 0; i < n; i++) {
                if (world.standInDispatch()) {
                    // the dispatcher's screen: shot once it has typed, then touched away
                    if (bdown) world.touch(World.UP, bx, by);
                    bdown = false;
                    if (screen == 0f && world.herd != null && world.herd.blastBy >= 0) {
                        Herd hd = world.herd;
                        int b = hd.blastBy;
                        System.out.println(String.format("%7.2fs  went off: %d, %s, lag %.1f", time, b, hd.blastAt, hd.blastLag));
                        hd.blastBy = -1;
                    }
                    screen += DT;
                    if (screen >= 2.5f) {
                        if (every > 0f) shot(p[3] + "s" + (k++));
                        for (int q = 0; q < 2 && world.standInDispatch(); q++) {
                            world.touch(World.DOWN, World.W * 0.5f, 320f);
                            step();
                            world.touch(World.UP, World.W * 0.5f, 320f);
                            step();
                        }
                        screen = 0f;
                    }
                    step();
                    continue;
                }
                if (world.nav.ahead(6f, way)) {
                    // a finger held still, and her turned toward the line straight (as a quick thumb would)
                    Runner r = world.runner;
                    if (!bdown) {
                        bx = World.W * 0.5f;
                        world.touch(World.DOWN, bx, by);
                        bdown = true;
                    }
                    float want = (float) Math.atan2(way[0] - r.x, way[1] - r.z), dd = want - r.heading;
                    while (dd > Math.PI) dd -= 2f * (float) Math.PI;
                    while (dd < -Math.PI) dd += 2f * (float) Math.PI;
                    r.heading += Math.max(-4f * DT, Math.min(4f * DT, dd));
                }
                step();
                if (every > 0f && i * DT >= next) {
                    Runner rr = world.runner;
                    System.out.println(String.format("%7.2fs  her %.1f %.1f %.1f speed %.1f%s", time, rr.x, rr.y, rr.z, rr.speed,
                            world.herd != null ? String.format(", knots %d, after her %d, step %d", world.herd.knots(), world.herd.coming(), world.herd.step) : ""));
                    shot(p[3] + (k++));
                    next += every;
                }
            }
            if (bdown) world.touch(World.UP, bx, by);
            bdown = false;
        } else if (c.equals("herdwhere")) {
            // herdwhere: each of the hot brums, where it is, its state, how long it lies yet; the one throwing
            Herd hd = world.herd;
            for (int k = 0; k < Herd.ALL; k++)
                System.out.println(String.format("%7.2fs  brum %d: %.1f %.1f %.1f state %d down %.1f%s", time, k, hd.x[k], hd.y[k], hd.z[k], hd.state[k], hd.down[k],
                        k == hd.thrower ? " throws" : ""));
        } else if (c.equals("scar")) {
            // scar X Z: a blast's spot torn there
            world.standScar(f(p[1]), f(p[2]));
        } else if (c.equals("cherry")) {
            // cherry: how the black cherry stands; cherry in: her down in the collider hall at the
            // lift's doors; cherry set N: its first N magnets set
            String said = p.length < 2 ? world.standCherryState() : p[1].equals("in") ? world.standCherry(-1) : world.standCherry(Integer.parseInt(p[2]));
            System.out.println(String.format("%7.2fs  %s", time, said));
            step();
        } else if (c.equals("lookwading")) {
            // lookwading DIST UP YAW: the eye on the first of the hot heads standing in the water
            float[] w = new float[3];
            if (world.herd != null && world.herd.firstWading(w, world.city)) {
                System.out.println(String.format("wading at %.1f %.1f %.1f", w[0], w[1], w[2]));
                float dd = f(p[1]), up = f(p[2]), yaw = f(p[3]);
                float ex = w[0] - (float) Math.sin(yaw) * dd, ez = w[2] - (float) Math.cos(yaw) * dd, ey = w[1] + up;
                world.standEye = new float[] {ex, ey, ez, yaw, (float) -Math.atan2(up - 1f, dd)};
            }
            step();
        } else if (c.equals("housenear")) {
            // housenear X Z R: the house (or lift) found near (x, z) within r, told
            float[] l = new float[11], h = new float[8];
            boolean got = world.city.liftNear(f(p[1]), f(p[2]), 0f, f(p[3]), l, h, true);
            System.out.println("house " + got + " " + java.util.Arrays.toString(h) + " townhall " + City.townHall(h[0], h[1]));
            step();
        } else if (c.equals("genebox")) {
            // genebox I J: the buildings of the gene laid in cell (i, j): each one's bounds and height
            int i = Integer.parseInt(p[1]), j = Integer.parseInt(p[2]), g = world.city.gene(i, j);
            long h = world.city.hash(i, j, 13);
            int turns = (int) (h & 3);
            boolean mirror = ((h >>> 2) & 1) == 0;
            float bx0 = i * City.CELL + City.FRONT, bz0 = j * City.CELL + City.FRONT;
            int nb = Genes.heights[g].length;
            float[][] box = new float[nb][];
            float[] q = new float[4];
            for (int k = 0; k < Genes.rects(g); k++) {
                int b = Genes.rect(g, k, turns, mirror, bx0, bz0, q);
                if (box[b] == null) box[b] = new float[] {q[0], q[1], q[2], q[3]};
                else box[b] = new float[] {Math.min(box[b][0], q[0]), Math.min(box[b][1], q[1]), Math.max(box[b][2], q[2]), Math.max(box[b][3], q[3])};
            }
            for (int b = 0; b < nb; b++)
                if (box[b] != null) System.out.println(String.format("gene %d building %d: x %.1f..%.1f z %.1f..%.1f high %.1f", g, b, box[b][0], box[b][2], box[b][1], box[b][3], Stacks.height(Genes.heights[g][b], City.GENE_LO, City.GENE_HI)));
            step();
        } else if (c.equals("genecells")) {
            // genecells G: the town's cells built from gene G, and the middle of each
            int g = Integer.parseInt(p[1]);
            for (int i = -14; i <= 16; i++)
                for (int j = -2; j <= 14; j++)
                    if (world.city.gene(i, j) == g)
                        System.out.println(String.format("cell %d %d, middle %.0f %.0f", i, j, (i + 0.5f) * City.CELL, (j + 0.5f) * City.CELL));
            step();
        } else if (c.equals("volleyround")) {
            // volleyround N: the plate's round N at once (0 the hole, 1 the chamber, 2 the nucleus)
            Volley v = world.cherry.volley;
            v.round = Integer.parseInt(p[1]) - 1;
            v.next();
            step();
        } else if (c.equals("volley")) {
            // volley SECONDS EVERY auto|idle [PREFIX]: the plate played so long; auto, the stand's own
            // player keeping under the nearest particle and striking it when in reach; round and heat told so often
            Volley v = world.cherry == null ? null : world.cherry.volley;
            float secs = f(p[1]), every = f(p[2]), next = 0f;
            boolean auto = p[3].equals("auto");
            int n = Math.round(secs / DT), k = 0;
            float[] at = new float[2];
            int hits = 0;
            boolean tapDown = false;
            for (int i = 0; i < n && v != null && world.cherry.step == Cherry.MEND; i++) {
                Runner r = world.runner;
                if (auto && v.nearest(r.x, r.z, at)) {
                    // across the court (the hall's z), at her line (the hall's x), facing the plate
                    float tz = Math.max(Volley.ACROSS - 6f, Math.min(Volley.ACROSS + 6f, at[1]));
                    float mz = Math.max(-7f * DT, Math.min(7f * DT, tz - r.z));
                    r.put(Volley.BASE_Z, Indoors.FLOOR, r.z + mz, (float) (Math.PI / 2));
                    float dx = at[0] - r.x, dz = at[1] - r.z;
                    // a tap on the glass, as the finger would: down this step, up the next
                    if (dx * dx + dz * dz < 2.2f * 2.2f && !tapDown) {
                        world.touch(World.DOWN, 0, World.W * 0.5f, 900f);
                        tapDown = true;
                    } else if (tapDown) {
                        world.touch(World.UP, 0, World.W * 0.5f, 900f);
                        tapDown = false;
                    }
                }
                step();
                hits = v.struck;
                if (every > 0f && i * DT >= next) {
                    System.out.println(String.format("%7.2fs  round %d heat %.0f in flight %d, struck %d, her %.1f %.1f", time, v.round, v.heat, v.count(), hits, r.x, r.z));
                    if (p.length > 4) shot(p[4] + (k++));
                    next += every;
                }
            }
            System.out.println(String.format("%7.2fs  volley: %s", time, world.cherry == null ? "no cherry" : "step " + world.cherry.step + ", round " + (v == null ? -1 : v.round)));
        } else if (c.equals("herd")) {
            // herd KNOTS [BACK]: the first so many knots of the hot brums after her, a little (or so far) behind her
            Herd hd = world.herd;
            int knots = Integer.parseInt(p[1]);
            Runner r = world.runner;
            float back = p.length > 2 ? f(p[2]) : 32f;
            for (int g = 0; g < knots; g++) hd.standAfter(g, r.x - (float) Math.sin(r.heading) * back, r.y, r.z - (float) Math.cos(r.heading) * back, r.x, r.y, r.z);
            step();
        } else if (c.equals("walk")) {
            // walk SECONDS EVERY PREFIX: indoors, a finger that goes where the place says to (to the
            // lift and in; come down, out at the front), shot so often
            float secs = f(p[1]), every = f(p[2]), next = 0f;
            int n = Math.round(secs / DT), k = 0;
            float[] way = new float[2];
            for (int i = 0; i < n; i++) {
                Runner r = world.runner;
                if (r.held || world.indoors == null) {
                    if (bdown) {
                        world.touch(World.UP, bx, by);
                        bdown = false;
                    }
                } else {
                    world.indoors.goal(r, way);
                    lead(way[0], way[1], 10f);
                }
                step();
                if (System.getenv("WALKLOG") != null && i % 15 == 0) {
                    Runner rr = world.runner;
                    System.out.println(String.format("%7.2fs  her %.1f %.1f %.1f h %.2f speed %.1f eye %.1f %.1f %.1f yaw %.2f %s",
                            time, rr.x, rr.y, rr.z, rr.heading, rr.speed, rr.eyeX, rr.eyeY, rr.eyeZ, rr.eyeYaw, world.indoors != null ? "in" : "out"));
                }
                if (every > 0f && i * DT >= next) {
                    shot(p[3] + (k++));
                    next += every;
                }
            }
            if (bdown) world.touch(World.UP, bx, by);
            bdown = false;
        } else if (c.equals("onfolder")) {
            // onfolder METERS RADIANS: her put on the folder's roof so far from it, the way given round it, facing it
            Folder fo = world.folder;
            float d = f(p[1]), a = f(p[2]);
            float x = fo.x + (float) Math.sin(a) * d, z = fo.z + (float) Math.cos(a) * d;
            world.runner.put(x, world.city.ground(x, z, fo.y + 1f, 2f), z, a + (float) Math.PI);
            step();
        } else if (c.equals("climbing")) {
            // climbing METERS: the first rival so far up the front of the folder's house, she across the street watching
            Folder fo = world.folder;
            Chase g = fo.rivals[1];
            g.standClimb(f(p[1]));
            float nx = fo.frontX, nz = fo.frontZ;
            float px = g.x + nx * 5f + nz * 16f, pz = g.z + nz * 5f - nx * 16f;
            world.runner.put(px, City.WALK_TOP, pz, (float) Math.atan2(g.x - px, g.z - pz));
            step();
        } else if (c.equals("rivalwatch")) {
            // rivalwatch K: her put a way off rival K of the folder, on the ground, behind and up a little, facing her
            Chase g = world.folder.rivals[Integer.parseInt(p[1])];
            float a = g.heading + (float) Math.PI, px = g.x + (float) Math.sin(a) * 9f, pz = g.z + (float) Math.cos(a) * 9f;
            world.runner.put(px, world.city.ground(px, pz), pz, (float) Math.atan2(g.x - px, g.z - pz));
            System.out.println(String.format("%7.2fs  watching rival %s at %.1f %.1f %.1f, state %d", time, p[1], g.x, g.y, g.z, g.state));
            step();
        } else if (c.equals("crane")) {
            // crane: the crane and its field, told
            System.out.println(String.format("%7.2fs  %s", time, world.standCrane()));
        } else if (c.equals("bay")) {
            // bay N|out|back|load: a stack of the field touched at the crane, or one of its buttons
            world.standBay(p[1]);
            step();
        } else if (c.equals("nearly")) {
            // nearly: the field in order but for its last move
            world.standNearlySolved();
            step();
        } else if (c.equals("escapes")) {
            // escapes I J: the cell's houses with a fire escape, where its foot is taken to be, and the fire escapes' signs about
            int ci = Integer.parseInt(p[1]), cj = Integer.parseInt(p[2]);
            float[] hh = new float[8], ft = new float[2];
            for (int k = 0, n = world.city.houses(ci, cj); k < n; k++) {
                world.city.house(ci, cj, k, hh);
                if (hh[7] != City.ESCAPE) continue;
                world.city.escapeFoot(hh, ft);
                System.out.println(String.format("house at %.1f %.1f half %.1f %.1f facing %.0f %.0f: escape foot %.1f %.1f", hh[0], hh[1], hh[2], hh[3], hh[5], hh[6], ft[0], ft[1]));
            }
            if (world.folder != null) {
                float[] wu = new float[5];
                System.out.println(world.folder.wayUp(world.city, wu) ? String.format("the folder's row: its fire escape's foot %.1f %.1f facing %.0f %.0f", wu[0], wu[1], wu[2], wu[3])
                        : "the folder's row: no fire escape");
                System.out.println(String.format("the folder at %.1f %.1f %.1f, the front facing %.0f %.0f", world.folder.x, world.folder.y, world.folder.z, world.folder.frontX, world.folder.frontZ));
            }
            float[] m = new float[6 * 80];
            int n = world.city.marks(ci * City.CELL + 32f, cj * City.CELL + 32f, 40f, m, 80);
            for (int k = 0; k < n; k++)
                if (m[k * 6 + 5] == City.MARK_ESCAPE)
                    System.out.println(String.format("fire escape sign at %.1f %.1f facing %.0f %.0f", m[k * 6], m[k * 6 + 2], m[k * 6 + 3], m[k * 6 + 4]));
        } else if (c.equals("catchall")) {
            // catchall: every brum of the hunt knocked down at once, as if the mallet had got them all
            for (Chase g : world.mission.brums) g.take(world.runner, world.city, 1f, 0f);
            step();
        } else if (c.equals("idle")) {
            // idle SECONDS EVERY PREFIX: no one playing; the rivals' ways told, shot so often, till the folder is got
            float secs = f(p[1]), every = f(p[2]), next = every;
            Folder fo = world.folder;
            int n = Math.round(secs / DT), k = 0;
            int[] was = new int[Folder.RIVALS];
            for (int i = 0; i < n && !fo.over(); i++) {
                step();
                for (int g = 0; g < Folder.RIVALS; g++)
                    if (fo.rivals[g].state != was[g]) {
                        was[g] = fo.rivals[g].state;
                        System.out.println(String.format("%7.2fs  rival %d: state %d, %.0f m to go", time, g, was[g], fo.toGo(fo.rivals[g]))
                                + (was[g] == Chase.HALL || was[g] == Chase.YARD ? "; " + fo.rivals[g].standWay() : ""));
                    }
                if (System.getenv("FOLDERLOG") != null && i % 120 == 0)
                    for (int g = 0; g < Folder.RIVALS; g++) {
                        Chase r = fo.rivals[g];
                        if (r.above() || r.state == Chase.YARD) System.out.println(String.format("%7.2fs  rival %d at %.1f %.1f %.1f speed %.1f", time, g, r.x, r.y, r.z, r.speed));
                    }
                if (every > 0f && i * DT >= next) {
                    shot(p[3] + (k++));
                    next += every;
                }
            }
            if (fo.theirs) System.out.println(String.format("%7.2fs  a rival got it (clock %.1f)", time, fo.clock));
        } else if (c.equals("beaten")) {
            // beaten METERS: no one playing till a rival on the roofs is so near the folder; then her put on it, facing that rival, and it hers
            float near = f(p[1]);
            Folder fo = world.folder;
            Chase best = null;
            for (int i = 0; i < 400 * 60 && best == null && !fo.over(); i++) {
                step();
                for (Chase g : fo.rivals)
                    if (g.above() && !g.done() && fo.toGo(g) < near) best = g;
            }
            if (best == null) throw new IllegalStateException("no rival came so near");
            float a = (float) Math.atan2(best.x - fo.x, best.z - fo.z);
            world.runner.put(fo.x, world.city.ground(fo.x, fo.z, fo.y + 1f, 2f), fo.z, a);
            System.out.println(String.format("%7.2fs  hers, a rival %.1f m off at %.1f %.1f %.1f", time, fo.toGo(best), best.x, best.y, best.z));
            step();
        } else if (c.equals("yieldwatch")) {
            // yieldwatch SECONDS EVERY PREFIX: the rivals giving it up, told as their states change, shot so often
            float secs = f(p[1]), every = f(p[2]), next = 0f;
            Folder fo = world.folder;
            int[] was = new int[Folder.RIVALS];
            for (int g = 0; g < Folder.RIVALS; g++) was[g] = -1;
            int k = 0;
            for (int i = 0, n = Math.round(secs / DT); i < n; i++) {
                step();
                for (int g = 0; g < Folder.RIVALS; g++) {
                    Chase r = fo.rivals[g];
                    if (r.state != was[g]) {
                        was[g] = r.state;
                        System.out.println(String.format("%7.2fs  rival %d: state %d at %.1f %.1f %.1f", time, g, r.state, r.x, r.y, r.z));
                    }
                }
                if (every > 0f && i * DT >= next) {
                    shot(p[3] + (k++));
                    next += every;
                }
            }
        } else if (c.equals("folderbot")) {
            folderBot(f(p[1]), f(p[2]), p[3]);
        } else if (c.equals("shot")) {
            shot(p[1]);
        } else {
            throw new IllegalArgumentException("unknown command: " + c);
        }
    }

    /** The lift in the folder's block whose door is nearest the folder, as City.liftAt() tells it. */
    private float[] doorNearFolder() {
        Folder fo = world.folder;
        int ci0 = City.index(fo.x), cj0 = City.index(fo.z);
        float[] h = new float[8], l = new float[10], best = null;
        float bd = 1e9f;
        // lifts are rare: the cells round about too
        for (int cj = cj0 - 2; cj <= cj0 + 2; cj++)
            for (int ci = ci0 - 2; ci <= ci0 + 2; ci++)
                for (int k = 0; k < world.city.houses(ci, cj); k++) {
                    world.city.house(ci, cj, k, h);
                    if (h[7] != City.LIFT) continue;
                    City.lift(h, 0, l);
                    float dd = (l[4] - fo.x) * (l[4] - fo.x) + (l[6] - fo.z) * (l[6] - fo.z);
                    if (dd < bd) {
                        bd = dd;
                        best = l.clone();
                    }
                }
        return best;
    }

    /** A brum this near and ahead, the hunting finger taps for the mallet. */
    static final float THROW_AT = 12f;

    /** A finger put down at (x, y), flicked up quickly and lifted, a step a frame. */
    private void flick(float x, float y) {
        world.touch(World.DOWN, x, y);
        step();
        for (int t = 1; t <= 4; t++) {
            world.touch(World.MOVE, x, y - t * 12f);
            step();
        }
        world.touch(World.UP, x, y - 48f);
        step();
    }

    // the bot's finger: where it is on the glass, and whether it is down
    private float bx = World.W * 0.5f, by = 600f;
    private boolean bdown;

    /** The finger turned toward (gx, gz), a little a frame, as a player's would. */
    private void lead(float gx, float gz, float most) {
        Runner r = world.runner;
        if (!bdown) {
            bx = World.W * 0.5f;
            world.touch(World.DOWN, bx, by);
            bdown = true;
        }
        float want = (float) Math.atan2(gx - r.x, gz - r.z), dd = want - r.heading;
        while (dd > Math.PI) dd -= 2f * (float) Math.PI;
        while (dd < -Math.PI) dd += 2f * (float) Math.PI;
        bx += Math.max(-most, Math.min(most, dd / (float) (Math.PI / 2) * Runner.QUARTER));
        if (bx < 20f || bx > World.W - 20f) {
            world.touch(World.UP, bx, by);
            bx = World.W * 0.5f;
            world.touch(World.DOWN, bx, by);
        }
        world.touch(World.MOVE, bx, by);
    }

    /**
     * folderbot SECONDS EVERY PREFIX: a player after the folder: along the streets to the lift
     * nearest it, in and up, across the roofs to it (leaping when a roof stands higher ahead,
     * gliding when it falls away), then down as she goes by herself; shot so often.
     */
    private void folderBot(float secs, float every, String prefix) throws IOException {
        Folder fo = world.folder;
        float[] door = doorNearFolder();
        System.out.println(String.format("%7.2fs  the lift: door %.1f %.1f facing %.0f %.0f, roof %.1f", time, door[0], door[1], door[2], door[3], door[5]));
        int wi = Math.round(world.runner.x / City.CELL), wj = Math.round(world.runner.z / City.CELL);
        int n = Math.round(secs / DT), k = 0;
        float next = every, stuck = 0f, leapAt = -9f;
        boolean wasUp = false, wasHers = false, wasHidden = false, wasGliding = false, wasHeld = false;
        float[] way = new float[2];
        int phase = 0;
        for (int i = 0; i < n; i++) {
            Runner r = world.runner;
            if (fo.over() || fo.hers) {
                if (bdown) {
                    world.touch(World.UP, bx, by);
                    bdown = false;
                }
            } else if (r.held) {
                // in the lift on its way: the finger off the glass
                if (bdown) {
                    world.touch(World.UP, bx, by);
                    bdown = false;
                }
            } else if (r.room != null) {
                // indoors: to the lift, and in; come down, out of the front door
                world.indoors.goal(r, way);
                lead(way[0], way[1], 10f);
            } else if (r.y < 1f) {
                // the street: crossing to crossing to the crossing by the door, then to the door
                float dx = door[0] - r.x, dz = door[1] - r.z;
                // near: in the street before its front, not round the corner
                float out = -(dx * door[2] + dz * door[3]), side = Math.abs(dx * door[3] - dz * door[2]);
                boolean near = out > -1f && out < 9f && side < 30f;
                float gx, gz;
                if (near) {
                    // to the door: straight before it, then in
                    float ax = door[0] + door[2] * 2.5f, az = door[1] + door[3] * 2.5f;
                    boolean before = (r.x - door[0]) * door[2] + (r.z - door[1]) * door[3] < 3f
                            && Math.abs((r.x - door[0]) * door[3] - (r.z - door[1]) * door[2]) < 0.8f;
                    gx = before ? door[0] - door[2] : ax;
                    gz = before ? door[1] - door[3] : az;
                } else {
                    float cx = wi * City.CELL, cz = wj * City.CELL;
                    if ((cx - r.x) * (cx - r.x) + (cz - r.z) * (cz - r.z) < 36f) {
                        int ti = Math.round(door[0] / City.CELL), tj = Math.round(door[1] / City.CELL);
                        if (ti != wi && (Math.abs(ti - wi) >= Math.abs(tj - wj) || tj == wj)) wi += Integer.signum(ti - wi);
                        else if (tj != wj) wj += Integer.signum(tj - wj);
                    }
                    cx = wi * City.CELL;
                    cz = wj * City.CELL;
                    if (Math.abs(cx - r.x) > Math.abs(cz - r.z)) {
                        gx = r.x + Math.max(-10f, Math.min(10f, cx - r.x));
                        gz = cz - Math.signum(cx - r.x) * 1.6f;
                    } else {
                        gx = cx + Math.signum(cz - r.z) * 1.6f;
                        gz = r.z + Math.max(-10f, Math.min(10f, cz - r.z));
                    }
                    if (Math.abs(cx - r.x) < 8f && Math.abs(cz - r.z) < 8f) {
                        gx = cx;
                        gz = cz;
                    }
                }
                lead(gx, gz, 6f);
            } else {
                // the roofs: to the folder; a roof higher ahead, a leap; falling, arms out
                lead(fo.x, fo.z, 8f);
                stuck = r.speed < 2f && !r.inAir() ? stuck + DT : 0f;
                float ax = r.x + (float) Math.sin(r.heading) * 1.6f, az = r.z + (float) Math.cos(r.heading) * 1.6f;
                float ahead = world.city.ground(ax, az, r.y, 5f);
                if (!r.inAir() && (stuck > 0.25f || ahead > r.y + 0.6f) && time - leapAt > 0.8f) {
                    // two flicks up: a jump, and on up from it
                    world.touch(World.UP, bx, by);
                    flick(bx, by);
                    flick(bx, by);
                    world.touch(World.DOWN, bx, by);
                    leapAt = time;
                    stuck = 0f;
                    System.out.println(String.format("%7.2fs  leap, %.1f m up ahead", time, ahead - r.y));
                }
                if (r.inAir() && r.gliding && !wasGliding)
                    System.out.println(String.format("%7.2fs  gliding, %.1f m up", time, r.y));
                wasGliding = r.inAir() && r.gliding;
            }
            step();
            boolean inside = r.room != null;
            if (inside != wasHidden) {
                wasHidden = inside;
                System.out.println(String.format("%7.2fs  %s", time, inside ? "indoors" : "out of doors"));
            }
            if (r.held != wasHeld) {
                wasHeld = r.held;
                System.out.println(String.format("%7.2fs  %s", time, r.held ? "in the lift" : "out of the lift"));
            }
            boolean up = r.y > 3f;
            if (up != wasUp) {
                wasUp = up;
                System.out.println(String.format("%7.2fs  %s at %.1f m", time, up ? "on the roofs" : "in the street", r.y));
            }
            if (fo.hers != wasHers) {
                wasHers = true;
                System.out.println(String.format("%7.2fs  she has the folder (clock %.1f)", time, fo.clock));
            }
            if (System.getenv("FOLDERLOG") != null && i % 120 == 0) {
                StringBuilder b = new StringBuilder();
                for (Chase g : fo.rivals) b.append(String.format(" [%d %.0f]", g.state, fo.toGo(g)));
                System.out.println(String.format("%7.2fs  her %.0f %.1f %.0f speed %.1f, folder %.0f m;%s", time, r.x, r.y, r.z, r.speed, fo.apart(r), b));
            }
            if (every > 0f && i * DT >= next) {
                shot(prefix + (k++));
                next += every;
            }
            if (world.over() && fo.theirs) {
                System.out.println(String.format("%7.2fs  a rival got it first (clock %.1f)", time, fo.clock));
                break;
            }
            if (r.landed) {
                System.out.println(String.format("%7.2fs  down in the street with it", time));
                shot(prefix + "end");
                break;
            }
        }
        if (bdown) world.touch(World.UP, bx, by);
        bdown = false;
    }

    // folkrow FIRST MOTION T [YAW]: the shots from now on look at four of the town's people in a
    // row on the pavement beside the start (models FIRST on), in a motion at a time (stroll: their
    // own walk, T meters along), turned so; folkrow off
    private int rowFirst = -1;
    private String rowMotion = "idle";
    private float rowT, rowYaw = (float) Math.PI * 0.5f - 0.35f;

    private void folkRow(DrawList d) {
        float px = 5.6f, z0 = 20f, step = 0.95f;
        int n = 4;
        for (int k = 0; k < n; k++) {
            int m = (rowFirst + k) % Math.max(1, FolkPack.town == null ? 1 : FolkPack.town.count);
            if (rowMotion.equals("stroll")) {
                Stroll.Way w = Stroll.way(1000L + m, FolkPack.town.woman(m));
                FolkPack.walker(d, m, px, City.WALK_TOP, z0 + k * step, rowYaw, 1f, w, rowT + k * 0.37f, 1f);
            } else FolkPack.person(d, m, px, City.WALK_TOP, z0 + k * step, rowYaw, 1f, rowMotion, rowT + k * 0.2f);
        }
        d.camera(px - 4.2f, 1.35f, z0 + (n - 1) * step * 0.5f, (float) Math.PI * 0.5f, -0.06f, World.W * 1.25f, 0.03f, 300f);
    }

    private void shot(String name) throws IOException {
        world.draw(list);
        if (rowFirst >= 0) folkRow(list);
        Files.write(new File(out, name + ".json").toPath(), list.json().getBytes(StandardCharsets.UTF_8));
        BufferedImage img = new BufferedImage(list.w, list.h, BufferedImage.TYPE_INT_ARGB);
        img.setRGB(0, 0, list.w, list.h, list.flat, 0, list.w);
        ImageIO.write(img, "png", new File(out, name + ".flat.png"));
        if (list.badgeN > 0 && !new File(out, "badges.png").exists()) {
            // the sheet of buttons and signs, once, as the phone sends it to the screen
            int side = Badges.CELLS * Badges.SIZE;
            BufferedImage bi = new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB);
            bi.setRGB(0, 0, side, side, Badges.sheet(), 0, side);
            ImageIO.write(bi, "png", new File(out, "badges.png"));
        }
        // the fine layer over the top (the crest), when the frame has one: its pixels as they are, premultiplied
        if (list.hudRows > 0 && list.hud != null) {
            BufferedImage hi = new BufferedImage(list.hudW, list.hudH, BufferedImage.TYPE_INT_ARGB);
            hi.setRGB(0, 0, list.hudW, list.hudH, list.hud, 0, list.hudW);
            ImageIO.write(hi, "png", new File(out, name + ".hud.png"));
        }
        // the arcade's machine played: its game's own frame beside, for its own renderer (OUT-guest)
        float[] gr = world.guestRect();
        if (gr != null && world.guest() != null && world.guest().drawn()) {
            com.shumtugle.freedie.Guest g = world.guest();
            File go = new File(out.getPath() + "-guest");
            go.mkdirs();
            Files.write(new File(go, name + ".json").toPath(), g.standJson().getBytes(StandardCharsets.UTF_8));
            BufferedImage gi = new BufferedImage(g.standW(), g.standH(), BufferedImage.TYPE_INT_ARGB);
            gi.setRGB(0, 0, g.standW(), g.standH(), g.standFlat(), 0, g.standW());
            ImageIO.write(gi, "png", new File(go, name + ".flat.png"));
            Files.write(new File(go, name + ".rect").toPath(), (gr[0] + " " + gr[1] + " " + gr[2] + " " + gr[3]).getBytes(StandardCharsets.UTF_8));
        }
        System.out.println(String.format("%7.2fs  %s (%d boxes)", time, name, list.count));
    }
}
