package com.shumtugle.skydysh;

import java.util.Calendar;

/**
 * The dispatcher's room is her head. She is a brum too, of brick and stone; where the forged
 * brums have a plate on the brow, she has this: a room inside her head, walled in courses of
 * her own brick and stone, a ceiling of planks as her cap is, a floor of slab. In its front wall
 * the screen: her eyes. Through it the street is seen as she sees it, standing still while she
 * is in here; her eyes, two lamps over the screen, lit. Under the screen a shelf of planks with a
 * row of keys, a red one, and a clock with the real time and the date.
 *
 * Coming in, a cut: the room is round her at once, the street only on the screen; going out, a
 * cut again, and the eye is behind her. (The walls used to close in from far out, and on the way
 * they passed through the eye: a moment of nothing but wall over the whole frame.)
 * On the screen, over what she sees, the dispatch is typed out: before a mission what happened and
 * what is to be done, after it what was done and in what time. At a touch (when all is typed;
 * the first touch types the rest at once) her mallet comes up from below on the right, the same
 * mallet and as big, and knocks the red key in; the walls draw back and the street goes on.
 *
 * The room stands in the world where her head is, turned as she is, so the screen looks out the
 * way she looks.
 */
final class Dispatch {
    static final float TYPE = 38f;                      // letters a second
    static final float CLOSE = 0.25f, OPEN = 0f;        // a moment in the room before it types; out at once
    static final float KNOCK = 0.34f, KNOCKED = 0.16f;  // the mallet up and onto the key; resting on it
    static final float WIDE = 4.5f;                     // how far out the walls start, and end, times their size
    static final float HEAD = 2.2f;                     // the room's middle above her feet

    // the screen in the front wall, the eye before it (the room's own frame: x right, y up, z ahead)
    private static final float SX = 0.66f, SY0 = -0.26f, SY1 = 0.78f, FRONT = 0.65f;
    private static final float EYE_Y = 0.26f, EYE_Z = -1.7f;
    private static final float KEY_X = 0.25f, KEY_Y = -0.47f, KEY_Z = 0.42f;
    private static final float CLOCK_X = -0.35f, CLOCK_Y = -0.4f, CLOCK_Z = 0.4f;

    private final World.Host host;
    private String[] lines, next;
    private int[] nextPick;
    private int letters;
    private float t, typed, knockAt = -1f, openAt = -1f;
    private boolean pressed, done;
    private int ticked;
    private final float[] at = new float[3];

    // where the room is: her head, and the way she faces
    private float ox, oy, oz, cs, sn, size = 1f;

    /** The room in her head, its screen showing these lines (the last is the call to go on, blinking once all is typed). */
    Dispatch(World.Host host, String[] lines) {
        this.host = host;
        show(lines);
    }

    private void show(String[] lines) {
        show(lines, null, false);
    }

    private void show(String[] lines, String picture, boolean live) {
        this.lines = lines;
        pic = picture == null ? null : Picture.of(host, picture);
        band = pic != null || live;
        pageAt = t;
        if (live && !liveSet) {
            liveSet = true;
            liveAt = t;
        }
        int n = 0;
        for (String l : lines) n += l.length();
        letters = n;
        typed = 0f;
        ticked = 0;
    }

    // a choice on the screen: for each line, what touching it picks (-1, nothing); what was picked;
    // where each line was drawn last, top and bottom, frame pixels
    private int[] pick;
    private int picked = -1;
    private int[] rowTop = new int[0], rowBottom = new int[0];
    private int rowX0, rowX1;

    // just after the blow into the glass of the opening: the red key smouldering in the mallet's own
    // orange until it is knocked; the screen coming on torn and snowing, the first lines coming in fits
    private boolean ember, glitchHeard;
    static final float GLITCH = 1.1f;

    /** This room is the first after the blow of the opening. */
    Dispatch afterBlow() {
        ember = true;
        return this;
    }

    /** The lines are a choice: touching line k picks picks[k] (none, if it is -1). */
    Dispatch choices(int[] picks) {
        pick = picks;
        return this;
    }

    /** Whether the screen is a choice not yet made. */
    boolean choosing() {
        return pick != null && picked < 0;
    }

    /**
     * A touch on a choice at (x, y): the rest typed at once, if it was not all typed yet; or what
     * the line under it picks, the mallet then coming down on the key. -1 if nothing was picked.
     */
    int pickAt(float x, float y) {
        if (t < CLOSE || knockAt >= 0f) return -1;
        if (typed < letters) {
            typed = letters;
            return -1;
        }
        for (int k = 0; k < rowTop.length && k < pick.length; k++)
            if (pick[k] >= 0 && y >= rowTop[k] - 3 && y < rowBottom[k] + 3 && x >= rowX0 - 10 && x <= rowX1 + 10) {
                picked = pick[k];
                knockAt = t;
                host.buzz(25);
                return picked;
            }
        return -1;
    }

    // ---- the way back out: a floating sign over a choice, the screen let go without a pick ----
    private float backX = -99f, backY = -99f;
    private boolean backShown;

    /** The sign of the way back, high on the left over the screen, while a choice is on it. */
    private void back(DrawList d) {
        backShown = choosing() && t >= CLOSE && d.tube[2] > d.tube[0];
        if (!backShown) return;
        float bob = 2.5f * (float) Math.sin(t * 2.2f + 1.3f);
        backX = d.tube[0] + 20f;
        backY = d.tube[1] - 14f + bob;
        d.badge(backX, backY, HELP_HALF, Badges.LEFT, 0.95f, 0.15f + 0.15f * (float) Math.sin(t * 3f + 1f));
    }

    /** A touch at (x, y) on the sign of the way back: the screen let go with nothing picked; true if it was. */
    boolean leaveAt(float x, float y) {
        if (!backShown || knockAt >= 0f) return false;
        float m = HELP_HALF + 8f;
        if (Math.abs(x - backX) >= m || Math.abs(y - backY) >= m) return false;
        picked = REST;
        knockAt = t;
        host.buzz(25);
        return true;
    }

    /** Where the sign of the way back is, into at (x, y); false while it is not shown (the desktop stand). */
    boolean backAt(float[] at) {
        at[0] = backX;
        at[1] = backY;
        return backShown;
    }

    // ---- the list: a floating sign high on the right over the choice of the next job; at a
    // touch, the screen shows all she has to choose from (the next story, the games she knows) ----
    private float listX = -99f, listY = -99f;
    private boolean listShown, listOffered;
    /** A pick that asks for the list. */
    static final int LIST = 11;

    /** This choice has the sign of the list over it. */
    Dispatch listed() {
        listOffered = true;
        return this;
    }

    /** The choice that comes after these lines (see then) has the sign of the list over it. */
    Dispatch listedNext() {
        nextListed = true;
        return this;
    }

    private boolean nextListed;

    private void list(DrawList d) {
        listShown = listOffered && choosing() && t >= CLOSE && d.tube[2] > d.tube[0];
        if (!listShown) return;
        float bob = 2.5f * (float) Math.sin(t * 2.2f + 2.6f);
        listX = d.tube[2] - 20f;
        listY = d.tube[1] - 14f + bob;
        d.badge(listX, listY, HELP_HALF, Badges.LIST, 0.95f, 0.15f + 0.15f * (float) Math.sin(t * 3f + 2f));
    }

    /** A touch at (x, y) on the sign of the list: the key knocked, the list to come; true if it was. */
    boolean listAt(float x, float y) {
        if (!listShown || knockAt >= 0f) return false;
        float m = HELP_HALF + 8f;
        if (Math.abs(x - listX) >= m || Math.abs(y - listY) >= m) return false;
        picked = LIST;
        knockAt = t;
        host.buzz(25);
        return true;
    }

    /** Where the sign of the list is, into at (x, y); false while it is not shown (the desktop stand). */
    boolean listSignAt(float[] at) {
        at[0] = listX;
        at[1] = listY;
        return listShown;
    }

    /** Where the line that picks c was drawn, its middle (x, y); false if it was not. */
    boolean rowOf(int c, float[] out) {
        for (int k = 0; k < rowTop.length && pick != null && k < pick.length; k++)
            if (pick[k] == c) {
                out[0] = (rowX0 + rowX1) * 0.5f;
                out[1] = (rowTop[k] + rowBottom[k]) * 0.5f;
                return true;
            }
        return false;
    }

    /** A pick that takes the panel on its own, no way to go: it opens over the room. */
    static final int SOLO = 98;
    /** A pick that takes the containers in the port, no way to go: the crane over the field. */
    static final int YARD = 97;

    /** A pick that takes the stock's crates on their own, no way to go: a new floor over the room. */
    static final int STOCK = 93;
    /** A pick that takes the charge's box on its own: a new lid over the room. */
    static final int BOX = 90;
    /** A pick that takes the arcade's coin chute on its own. */
    static final int CHUTE = 89;
    /** Home's list: a game on the rink, once its job is done. */
    static final int HOCKEY = 88;
    /** Home's list: a game of draughts, as on the archive's counter, no way to go. */
    static final int DRAUGHTS = 100;
    /** A pick that opens the stories done, each to be played again. */
    static final int STORIES = 96;
    /** Home's list: the night drive test on her scooter, once she has it. */
    static final int DRIVETEST = 95;
    /** Home's list: a walk (the town hers, nothing picked); a flight in her helicopter from home's roof. */
    static final int WALK = 91, FLIGHT = 92;
    /** The time machine's screen: its places, from this on (one each). */
    static final int JUMP = 80;
    /** A pick that goes back from the stories done to the list. */
    static final int TO_LIST = 94;

    /** A pick that takes no mission: she stays as she is (on the sofa, free). */
    static final int REST = 99;

    static {
        // every pick its own number: two picks sharing one take the same way (a walk once led back to the list)
        int[] all = {SOLO, YARD, STOCK, BOX, CHUTE, HOCKEY, DRAUGHTS, STORIES, DRIVETEST, WALK, FLIGHT, TO_LIST, REST};
        for (int a = 0; a < all.length; a++) {
            if (all[a] < JUMP + 8 || all[a] <= World.KINDS) throw new IllegalStateException("pick " + all[a] + " among the jobs or the places");
            for (int b = a + 1; b < all.length; b++)
                if (all[a] == all[b]) throw new IllegalStateException("two picks share " + all[a]);
        }
    }


    /**
     * A report of a mission won in so many seconds, with the best time before it (0, none): before
     * its last line (the touch to go on), that this is the first best, a new best, or the best.
     */
    static String[] timed(String[] report, float best, float now) {
        String[] more = best <= 0f ? Lang.lines("best.first", 0, null)
                : Math.round(now * 10f) < Math.round(best * 10f) ? Lang.lines("best.new", 0, World.clockOf(best))
                : Lang.lines("best", 0, World.clockOf(best));
        String[] out = new String[report.length + more.length];
        int k = report.length - 1;
        System.arraycopy(report, 0, out, 0, k);
        System.arraycopy(more, 0, out, k, more.length);
        out[out.length - 1] = report[k];
        return out;
    }


    // ---- pages with a picture: a story told in frames before the briefing ----
    /** A page: its lines; its picture (null: none); whether the set's own scene shows through it, its night starting. */
    static final class Page {
        final String[] lines;
        final String picture;
        final boolean live;

        Page(String[] lines, String picture, boolean live) {
            this.lines = lines;
            this.picture = picture;
            this.live = live;
        }
    }

    // the pages still to come before the next lines (see then); the picture now; whether the lines
    // are a band at the foot of the glass, the picture or the scene over the rest of it; when this
    // page came on; when the set's scene began
    private final java.util.ArrayList<Page> queue = new java.util.ArrayList<Page>();
    private Picture pic;
    private boolean band, liveSet;
    private float pageAt, liveAt = CLOSE;
    /** How long a picture takes to come on, row by row. */
    static final float PIC_ON = 0.35f;

    /**
     * These pages before the briefing: if the briefing is to come next (see then), between it and
     * the lines on the screen now; if it is on the screen, before it. None, nothing.
     */
    Dispatch pictures(Page[] pages) {
        if (pages == null || pages.length == 0) return this;
        if (next != null) {
            for (Page g : pages) queue.add(g);
            return this;
        }
        queue.add(new Page(lines, null, false));
        for (int k = pages.length - 1; k >= 1; k--) queue.add(0, pages[k]);
        show(pages[0].lines, pages[0].picture, pages[0].live);
        return this;
    }

    /** After these lines, at the key, the next ones on the screen before the walls draw back. */
    Dispatch then(String[] more) {
        next = more;
        return this;
    }

    /** After these lines, at the key, a choice on the screen (see choices), the walls staying where they are. */
    Dispatch then(String[] more, int[] picks) {
        next = more;
        nextPick = picks;
        return this;
    }

    /**
     * The kinds of story already liked, a bit each (1 << kind): a story brings its likes once, the
     * first time it is done; a game brings them every time it is won. Kept by the world.
     */
    static int paidKinds;

    /**
     * The likes each kind of job brings, by kind (1 the hunt … 13 the black cherry): the hunt, the
     * folder, the delivery, the call out, the puppy, the tow, the hall's light, the archive, the
     * skid, the containers, the navigator, the hotheads, the black cherry.
     */
    static final int[] LIKES = { 0, 20000, 200000, 50000, 60000, 70000, 30000, 40000, 50000, 50000, 10000, 80000, 90000, 100000, 30000, 0, 40000, 90000 };
    /** The panel on its own, put right from home's list: every time. */
    static final int PANEL_LIKES = 5000;
    /** Likes for a floor of the stock cleared from home's screen. */
    static final int CRATES_LIKES = 5000;

    /** The likes a job of round's kind brings now: a game's every time, a story's the first time only. */
    static int due(int round) {
        int kind = World.kindOf(round);
        if (kind < 1 || kind >= LIKES.length) return 0;
        if (World.game(kind)) return LIKES[kind];
        return (paidKinds & (1 << kind)) != 0 ? 0 : LIKES[kind];
    }

    /** The line of a briefing with the pay in it: the sum; paid before, the line left out. */
    private static String[] priced(String[] lines, int round) {
        // the job's screen says what the job is, not what it pays: what is paid is told after it
        for (int k = 0; k < lines.length; k++)
            if (lines[k].contains("{reward}")) lines[k] = null;
        return kept(lines);
    }

    /** The lines left out (null) dropped, and an empty line with them, so no two empty lines meet. */
    private static String[] kept(String[] lines) {
        java.util.ArrayList<String> out = new java.util.ArrayList<String>();
        for (int k = 0; k < lines.length; k++) {
            if (lines[k] == null) continue;
            if (lines[k].isEmpty() && !out.isEmpty() && out.get(out.size() - 1).isEmpty()) continue;
            out.add(lines[k]);
        }
        return out.toArray(new String[0]);
    }

    /** What the screen says before a mission. */
    static String[] briefing(int round) {
        if (Folder.its(round)) return priced(Lang.lines("brief.folder", round, null), round);
        if (Delivery.its(round)) return priced(Lang.lines("brief.delivery", round, null), round);
        if (Rescue.its(round)) return priced(Lang.lines("brief.rescue", round, null), round);
        if (Puppy.its(round)) return priced(Lang.lines("brief.puppy", round, null), round);
        if (Tow.its(round)) return Lang.lines("brief.tow", round, null);
        if (Concert.its(round)) return priced(Lang.lines("brief.concert", round, null), round);
        if (Archive.its(round)) return Lang.lines("brief.archive", round, null);
        if (Mend.its(round)) return Lang.lines("brief.mend", round, null);
        if (Port.its(round)) return priced(Lang.lines("brief.port", round, null), round);
        if (Lab.its(round)) return priced(Lang.lines("brief.lab", round, null), round);
        if (Herd.its(round)) return priced(Lang.lines("brief.herd", round, null), round);
        if (Cherry.its(round)) return priced(Lang.lines("brief.cherry", round, null), round);
        if (Arcade.its(round)) return Lang.lines("brief.arcade", round, null);
        if (Rink.its(round)) return Lang.lines("brief.rink", round, null);
        if (Fault.its(round)) return Lang.lines("brief.fault", round, null);
        if (Smoulder.its(round)) return Lang.lines("brief.museum", round, null);
        return Lang.lines(round <= 1 ? "brief.first" : "brief.more", round, null);
    }

    /** Before a mission again: the folder, after the rivals got there first; a hunt, after the time ran out. */
    static String[] again(int round) {
        return priced(Lang.lines(Folder.its(round) ? "brief.again" : Rescue.its(round) ? "brief.rescue.again" : Puppy.its(round) ? "brief.puppy.again" : "brief.late", round, null), round);
    }

    /** The time ran out with some of the five still loose: how many were caught. */
    static String[] late(int round, int caught) {
        String[] lines = Lang.lines("report.late", round, null);
        for (int k = 0; k < lines.length; k++) lines[k] = lines[k].replace("{caught}", String.valueOf(caught));
        return lines;
    }

    /** The folder brought in: the reward, what has been won in all, the time. */
    static String[] paid(int round, String time, int money, int got) {
        return fill(Lang.lines("report.folder", round, time), got, money);
    }

    /** The load brought to the store and her home: the pay, what has been won in all, the time. */
    static String[] delivered(int round, String time, int money, int got) {
        return fill(Lang.lines("report.delivery", round, time), got, money);
    }

    /** The pass cleared and the village got to: the pay, what has been won in all, the time. */
    static String[] rescued(int round, String time, int money, int got) {
        return fill(Lang.lines("report.rescue", round, time), got, money);
    }

    /** The concert hall's lights on: the pay, what has been won in all, the time. */
    static String[] concerted(int round, String time, int money, int got) {
        return fill(Lang.lines("report.concert", round, time), got, money);
    }

    /** The folders brought to the archive: the time. */
    static String[] archived(int round, String time) {
        return Lang.lines("report.archive", round, time);
    }

    /** The navigator's trial through: the pay, what has been won in all, the time. */
    static String[] navigated(int round, String time, int money, int got) {
        return fill(Lang.lines("report.lab", round, time), got, money);
    }

    /** The hot brums led out to the island: the pay, what has been won in all, the time. */
    static String[] herded(int round, String time, int money, int got) {
        return fill(Lang.lines("report.herd", round, time), got, money);
    }

    /** The black hole taken by the ring, the island opened: the pay, what has been won in all, the time. */
    static String[] sealed(int round, String time, int money, int got) {
        return fill(Lang.lines("report.cherry", round, time), got, money);
    }

    /** The field in the port put in order: the pay, what has been won in all, the time. */
    static String[] ported(int round, String time, int money, int got) {
        return fill(Lang.lines("report.port", round, time), got, money);
    }

    /** The helicopter mended and flown back to the town hall's roof: the time. */
    static String[] mended(int round, String time) {
        return Lang.lines("report.mend", round, time);
    }

    /** The panel on its own put right: the time. */
    static String[] panelDone(String time) {
        return Lang.lines("report.panel", 0, time);
    }

    /** A chute cleared from home's screen: in how many touches, the fewest it could take, how long. */
    static String[] chuted(int moves, int fewest, String time) {
        String[] r = Lang.lines(moves <= fewest ? "report.chute.clean" : "report.chute", moves, String.valueOf(fewest));
        for (int k = 0; k < r.length; k++) r[k] = r[k].replace("{clock}", time);
        return r;
    }

    /** A box opened from home's screen: in how many moves, the fewest it could take, how long. */
    static String[] boxed(int moves, int fewest, String time) {
        String[] r = Lang.lines(moves <= fewest ? "report.box.clean" : "report.box", moves, String.valueOf(fewest));
        for (int k = 0; k < r.length; k++) r[k] = r[k].replace("{clock}", time);
        return r;
    }

    /** A game of draughts over: how it ended for her (1 won, -1 lost, 0 a draw), in how many moves of hers. */
    static String[] draughted(int how, int moves) {
        return Lang.lines(how > 0 ? "report.draughts.won" : how < 0 ? "report.draughts.lost" : "report.draughts.drawn", moves, "");
    }

    /** The stock cleared from home's screen: in how many moves, and the fewest it could take. */
    static String[] stocked(int moves, int fewest) {
        return Lang.lines(moves <= fewest ? "report.crates.clean" : "report.crates", moves, String.valueOf(fewest));
    }

    /** The brum's pickup brought to the workshop: the time. */
    static String[] towed(int round, String time) {
        return Lang.lines("report.tow", round, time);
    }

    /** The light gone wrong mended: the time. */
    static String[] faulted(int round, String time) {
        return Lang.lines("report.fault", round, time);
    }

    /** The museum's balcony come to: the time. */
    static String[] smouldered(int round, String time) {
        return Lang.lines("report.museum", round, time);
    }

    /** The arcade's broken machine mended and tried: the time. */
    static String[] arcaded(int round, String time) {
        return Lang.lines("report.arcade", round, time);
    }


    /** The rink's game played, won or not: the time. */
    static String[] rinked(int round, String time, boolean won) {
        return Lang.lines(won ? "report.rink" : "report.rink.lost", round, time);
    }

    /** The puppy brought to the vets': the pay, what has been won in all, the time. */
    static String[] puppied(int round, String time, int money, int got) {
        return fill(Lang.lines("report.puppy", round, time), got, money);
    }

    /** The rivals got there first. */
    static String[] lost(int round, String time) {
        return Lang.lines("report.lost", round, time);
    }

    /** The pay and the balance put in; paid before, the line of the pay left out. */
    private static String[] fill(String[] lines, int reward, int money) {
        for (int k = 0; k < lines.length; k++)
            lines[k] = lines[k].contains("{reward}") && reward <= 0 ? null
                    : lines[k].replace("{reward}", World.grouped(reward)).replace("{sum}", World.grouped(money));
        return kept(lines);
    }

    /** What the screen says when a mission is done. */
    static String[] report(int round, String time) {
        return Lang.lines("report", round, time);
    }

    /** A touch: the rest typed at once, or, all typed, the mallet onto the key. */
    void touch() {
        if (t < CLOSE || knockAt >= 0f) return;
        if (typed < letters) {
            typed = letters;
            return;
        }
        knockAt = t;
    }

    /** Whether the walls have drawn back: the street goes on. */
    boolean done() {
        return done;
    }

    void update(float dt) {
        t += dt;
        if (ember && !glitchHeard && t >= CLOSE) {
            // the screen comes on hard after the blow: a crackle, the glass ringing
            glitchHeard = true;
            host.sound(Synth.TV_OFF, 0.6f, 0.6f);
            host.sound(Synth.GLASS, 0.25f, 1.5f);
        }
        boolean glitching = ember && t - CLOSE < GLITCH;
        if (t >= CLOSE && knockAt < 0f && !glitching) {
            // after the blow the first lines come in fits: a run, a catch, a run
            float rate = ember && typed < letters * 0.5f ? ((int) (t * 6f) % 3 == 0 ? 0f : 1.7f) : 1f;
            typed = Math.min(letters, typed + dt * TYPE * rate);
            int k = (int) typed / 3;
            if (k > ticked && typed < letters) {
                ticked = k;
                host.sound(Synth.TOCK, 0.12f, 1.9f);
            }
        }
        if (knockAt >= 0f && !pressed && t - knockAt >= KNOCK) {
            pressed = true;
            host.sound(Synth.WOOD, 0.9f, 0.75f);
            host.sound(Synth.TOCK, 0.5f, 1.3f);
        }
        if (pressed && openAt < 0f && t - knockAt >= KNOCK + KNOCKED && !queue.isEmpty()) {
            // the next page of the story
            Page g = queue.remove(0);
            show(g.lines, g.picture, g.live);
            pick = null;
            picked = -1;
            knockAt = -1f;
            pressed = false;
            host.sound(Synth.TV_OFF, 0.3f, 1.6f);
        } else if (pressed && openAt < 0f && t - knockAt >= KNOCK + KNOCKED && next != null) {
            // the screen wiped, the next dispatch typed on it
            show(next);
            next = null;
            // the next lines are a choice of their own, or none: the last one's lines no longer picked
            pick = nextPick;
            nextPick = null;
            picked = -1;
            listOffered = nextListed;
            nextListed = false;
            knockAt = -1f;
            pressed = false;
            host.sound(Synth.TV_OFF, 0.3f, 1.6f);
        } else if (pressed && openAt < 0f && t - knockAt >= KNOCK + KNOCKED) {
            openAt = t;
            host.sound(Synth.WHOOSH, 0.45f, 1.2f);
        }
        if (openAt >= 0f && t - openAt >= OPEN) done = true;

    }

    private static float ease(float u) {
        u = Math.max(0f, Math.min(1f, u));
        return u * u * (3f - 2f * u);
    }

    /**
     * Where the eye is, into eye (x, y, z, yaw, pitch): in the room before the screen, or on its way
     * between there and behind her, where the street is seen from.
     */
    /**
     * What the set shows instead of what is before her, once the room is round her: the room put
     * there (x, y, z, the heading it faces); none, if null.
     */
    float[] sceneAt;
    private boolean inScene;

    /** Whether the set shows the scene now; and how long it has shown it, seconds. */
    boolean inScene() {
        return inScene;
    }

    float sceneTime() {
        return t - liveAt;
    }

    void eye(Runner r, float[] eye) {
        // in the room from the first moment to the last: a cut each way, no walls through the eye
        float k = 1f;
        // the scene only while the room is all round her: a cut, as a set changes its channel
        inScene = sceneAt != null && k >= 0.999f;
        if (inScene) placeAt(sceneAt);
        else place(r);
        // the room's eye
        float ix = ox + sn * EYE_Z, iy = oy + EYE_Y, iz = oz + cs * EYE_Z;
        float ipitch = -0.04f;
        eye[0] = r.eyeX + (ix - r.eyeX) * k;
        eye[1] = r.eyeY + (iy - r.eyeY) * k;
        eye[2] = r.eyeZ + (iz - r.eyeZ) * k;
        // the way the room faces: hers, or, with the room put in a scene, the scene's own (her
        // heading there would look at a side wall)
        float face = inScene ? sceneAt[3] : r.heading;
        float dy = face - r.eyeYaw;
        while (dy > Math.PI) dy -= 2f * (float) Math.PI;
        while (dy < -Math.PI) dy += 2f * (float) Math.PI;
        eye[3] = r.eyeYaw + dy * k;
        eye[4] = r.eyePitch + (ipitch - r.eyePitch) * k;
        // the walls far out while the eye is out, round it when it is in
        size = 1f + (WIDE - 1f) * (1f - k);
        inShare = k;
    }

    /** How far in the eye is, 0 (behind her) to 1 (before the screen). */
    private float inShare;
    /** The eye's focal length before the screen, as a part of the frame's width: the same indoors and out. */
    static final float FOCAL = 1.6f;

    /** The focal length now, frame pixels: from the one the eye had behind her (from) to the room's own. */
    float focal(float from, float width) {
        return from + (FOCAL * width - from) * inShare;
    }

    /** Whether she is to be drawn: not while the eye is in her head. */
    boolean showsHer() {
        return size > 3.9f;
    }

    private void placeAt(float[] a) {
        ox = a[0];
        oy = a[1] + HEAD;
        oz = a[2];
        cs = (float) Math.cos(a[3]);
        sn = (float) Math.sin(a[3]);
    }

    private void place(Runner r) {
        ox = r.x;
        oy = r.y + HEAD;
        oz = r.z;
        cs = (float) Math.cos(r.heading);
        sn = (float) Math.sin(r.heading);
    }

    // ---- drawing ----

    private final float[] rot = new float[9];

    /** A box of the room, in its own frame, scaled about its middle as far as the walls are out. */
    private void box(DrawList d, float x, float y, float z, float hx, float hy, float hz, int color, int material) {
        float s = size;
        rot[0] = cs; rot[1] = 0f; rot[2] = sn;
        rot[3] = 0f; rot[4] = 1f; rot[5] = 0f;
        rot[6] = -sn; rot[7] = 0f; rot[8] = cs;
        d.box(ox + (cs * x + sn * z) * s, oy + y * s, oz + (-sn * x + cs * z) * s, hx * s, hy * s, hz * s, rot, color, material);
    }

    /** The room round the eye, and over the frame what the screen says. */
    void draw(DrawList d, Px f, int h) {
        walls(d);
        if (knockAt >= 0f && openAt < 0f) mallet(d);
        // a warm light inside
        d.fire[0] = ox + sn * -0.6f;
        d.fire[1] = oy + 0.9f * size;
        d.fire[2] = oz + cs * -0.6f;
        d.fire[3] = 0.55f;
        if (size < 1.05f) {
            screen(d, f);
            clock(d, f);
            help(d);
            back(d);
            list(d);
        }
    }

    // ---- the sign of a question by the screen, over a briefing: what lies behind the mission ----
    /** The kind of mission whose story the sign opens (0: no sign). */
    private int storyKind;
    private float helpX = -99f, helpY = -99f;
    private boolean helpShown;
    static final float HELP_HALF = 15f;

    /** Over the last of these lines (a briefing), the sign that opens the story of a mission of the kind. */
    Dispatch story(int kind) {
        storyKind = kind;
        return this;
    }

    /** The sign of a question by the top right of the screen, floating, once the briefing is on it. */
    private void help(DrawList d) {
        helpShown = storyKind > 0 && next == null && queue.isEmpty() && pick == null && t >= CLOSE && knockAt < 0f && d.tube[2] > d.tube[0];
        if (!helpShown) return;
        float bob = 2.5f * (float) Math.sin(t * 2.2f);
        helpX = d.tube[2] - 20f;
        helpY = d.tube[1] - 14f + bob;
        float lit = 0.15f + 0.15f * (float) Math.sin(t * 3f);
        d.badge(helpX, helpY, HELP_HALF, Badges.HELP, 0.95f, lit);
    }

    /** Whether a touch at (x, y) is on the sign of a question. */
    boolean onHelp(float x, float y) {
        if (!helpShown) return false;
        float m = HELP_HALF + 8f;
        return Math.abs(x - helpX) < m && Math.abs(y - helpY) < m;
    }

    /** Where the sign of a question is on the frame, into at (x, y); false while it is not shown (the desktop stand). */
    boolean helpAt(float[] at) {
        at[0] = helpX;
        at[1] = helpY;
        return helpShown;
    }

    /** The kind of mission the sign opens the story of. */
    int storyKind() {
        return storyKind;
    }

    /** The dispatch's letters, read the first time they are wanted. */
    static TubeFont font(World.Host host) {
        if (font == null) font = TubeFont.read(host.asset("tube.bin"));
        return font;
    }

    private static final int BRICK = Frida.BRICK, BRICK_DARK = Frida.BRICK_DARK, STONE = Frida.STONE,
            STONE_DARK = Frida.STONE_DARK, PLANK = Frida.CAP, SLAB = Frida.SLAB, IRON = Frida.IRON;

    /** Her head from inside: courses of brick and stone, the cap of planks, the slab floor, the screen, the shelf. */
    private void walls(DrawList d) {
        float back = -1.7f, top = 1.3f, bottom = -1.05f, side = 1.2f, course = 0.22f;
        // the front wall, round the screen
        int row = 0;
        for (float y = bottom; y < top; y += course, row++) {
            float y1 = Math.min(top, y + course), cy = (y + y1) * 0.5f, hy = (y1 - y) * 0.5f;
            int c = (row & 1) == 0 ? BRICK : BRICK_DARK;
            boolean beside = y1 > SY0 && y < SY1;
            if (beside) {
                for (int s = -1; s <= 1; s += 2) {
                    float x0 = SX + 0.06f, x1 = side;
                    box(d, s * (x0 + x1) * 0.5f, cy, FRONT + 0.08f, (x1 - x0) * 0.5f, hy, 0.08f, (row % 3 == 1) ? STONE : c, DrawList.STONE);
                }
            } else {
                box(d, 0f, cy, FRONT + 0.08f, side, hy, 0.08f, c, DrawList.STONE);
            }
            // the side walls, in the same courses, a stone block now and then
            for (int s = -1; s <= 1; s += 2) {
                box(d, s * side, cy, (back + FRONT) * 0.5f, 0.08f, hy, (FRONT - back) * 0.5f, c, DrawList.STONE);
                if ((row + (s > 0 ? 1 : 0)) % 3 == 0)
                    box(d, s * (side - 0.09f), cy, -0.4f + 0.3f * s, 0.02f, hy * 0.92f, 0.32f, (row & 2) == 0 ? STONE : STONE_DARK, DrawList.STONE);
            }
        }
        // between the screen's sides and the bricks, above and below it
        box(d, 0f, (SY1 + 0.06f + Math.min(top, SY1 + 0.3f)) * 0.5f, FRONT + 0.08f, SX + 0.06f, (0.3f - 0.06f) * 0.5f, 0.08f, IRON, DrawList.PLAIN);
        // the screen's frame, dark, and her eyes over it, lit
        box(d, 0f, SY1 + 0.03f, FRONT, SX + 0.06f, 0.03f, 0.03f, 0x26241F, DrawList.PLAIN);
        box(d, 0f, SY0 - 0.03f, FRONT, SX + 0.06f, 0.03f, 0.03f, 0x26241F, DrawList.PLAIN);
        for (int s = -1; s <= 1; s += 2) {
            box(d, s * (SX + 0.03f), (SY0 + SY1) * 0.5f, FRONT, 0.03f, (SY1 - SY0) * 0.5f + 0.06f, 0.03f, 0x26241F, DrawList.PLAIN);
            box(d, s * 0.36f, SY1 + 0.19f, FRONT - 0.01f, 0.07f, 0.035f, 0.01f, Frida.EYES, DrawList.GLOW);
        }
        // the cap: planks across overhead, a slab over them
        for (int k = 0; k < 7; k++) {
            float x = -side + (k + 0.5f) * (2f * side / 7f);
            box(d, x, top + 0.05f, (back + FRONT) * 0.5f, side / 7f - 0.01f, 0.05f, (FRONT - back) * 0.5f + 0.1f,
                    (k & 1) == 0 ? PLANK : 0x8F5220, DrawList.WOOD);
        }
        box(d, 0f, bottom - 0.05f, (back + FRONT) * 0.5f, side, 0.05f, (FRONT - back) * 0.5f, SLAB, DrawList.STONE);
        box(d, 0f, top * 0.5f + bottom * 0.5f, back - 0.08f, side, (top - bottom) * 0.5f, 0.08f, BRICK_DARK, DrawList.STONE);
        // the shelf under the screen: planks, keys, the red key, the clock
        box(d, 0f, KEY_Y - 0.04f, 0.4f, 0.75f, 0.03f, 0.24f, 0x8A6650, DrawList.WOOD);
        for (int k = 0; k < 4; k++)
            box(d, 0.13f - k * 0.09f, KEY_Y, KEY_Z, 0.033f, 0.015f, 0.05f, 0xEDE6D6, DrawList.PLAIN);
        if (pressed) box(d, KEY_X, KEY_Y - 0.008f, KEY_Z, 0.07f, 0.012f, 0.08f, 0xFF5A3C, DrawList.GLOW);
        else if (ember) {
            // the mallet's own orange, smouldering in the key till it is knocked
            float glow = 0.55f + 0.45f * (float) Math.sin(t * 5f);
            box(d, KEY_X, KEY_Y + 0.006f, KEY_Z, 0.07f, 0.018f, 0.08f, Street.mix(0xA8401A, 0xFF9A3A, glow), DrawList.GLOW);
        } else box(d, KEY_X, KEY_Y + 0.006f, KEY_Z, 0.07f, 0.018f, 0.08f, 0xC5372B, DrawList.PLAIN);
        box(d, CLOCK_X, CLOCK_Y, CLOCK_Z + 0.06f, 0.14f, 0.06f, 0.06f, 0x2C2A28, DrawList.PLAIN);
        box(d, CLOCK_X, CLOCK_Y, CLOCK_Z - 0.002f, 0.11f, 0.04f, 0.004f, 0x120C0A, DrawList.GLASS);
    }

    private final float[] head = new float[3], turn = new float[9];

    /**
     * Her mallet, the same and as big as in the street: up from below the frame on the right, and
     * down onto the red key, where it rests a moment.
     */
    private void mallet(DrawList d) {
        float u = Math.min(1f, (t - knockAt) / KNOCK);
        // in the room's frame: from below, up beside the shelf, down onto the key
        float[] from = {0.85f, -1.4f, 0.1f}, top = {0.42f, -0.3f, 0.32f}, key = {KEY_X, KEY_Y + 0.17f, KEY_Z};
        float lx, ly, lz;
        if (u < 0.6f) {
            float v = u / 0.6f;
            v = 1f - (1f - v) * (1f - v);
            lx = from[0] + (top[0] - from[0]) * v;
            ly = from[1] + (top[1] - from[1]) * v;
            lz = from[2] + (top[2] - from[2]) * v;
        } else {
            float v = (u - 0.6f) / 0.4f;
            v = v * v;
            lx = top[0] + (key[0] - top[0]) * v;
            ly = top[1] + (key[1] - top[1]) * v;
            lz = top[2] + (key[2] - top[2]) * v;
        }
        // the handle back toward her right shoulder, off the frame below and to the right
        float hx = lx - 1.1f, hy = ly + 1.2f, hz = lz + 0.5f;
        float l = (float) Math.sqrt(hx * hx + hy * hy + hz * hz);
        hx /= l;
        hy /= l;
        hz /= l;
        // into the world
        float wx = cs * hx + sn * hz, wz = -sn * hx + cs * hz;
        head[0] = ox + cs * lx + sn * lz;
        head[1] = oy + ly;
        head[2] = oz - sn * lx + cs * lz;
        float bx = -wz, bz = wx, bl = Math.max(1e-3f, (float) Math.sqrt(bx * bx + bz * bz));
        bx /= bl;
        bz /= bl;
        float ux = -bz * hy, uy = bz * wx - bx * wz, uz = bx * hy;
        turn[0] = wx; turn[1] = ux; turn[2] = bx;
        turn[3] = hy; turn[4] = uy; turn[5] = 0f;
        turn[6] = wz; turn[7] = uz; turn[8] = bz;
        Mallet.draw(d, turn, head[0], head[1], head[2], Toss.SCALE, Mallet.HEAD_MIDDLE);
    }

    /** A point of the room's frame onto the frame of the picture. */
    private boolean onFrame(DrawList d, float x, float y, float z) {
        return d.project(ox + cs * x + sn * z, oy + y, oz - sn * x + cs * z, at);
    }

    /** Over what she sees: the lines of a tube, a dark veil where the dispatch is typed, the dispatch. */
    private void screen(DrawList d, Px f) {
        float x0 = 1e9f, y0 = 1e9f, x1 = -1e9f, y1 = -1e9f;
        for (int c = 0; c < 4; c++) {
            if (!onFrame(d, (c & 1) == 0 ? -SX : SX, (c & 2) == 0 ? SY0 : SY1, FRONT)) return;
            x0 = Math.min(x0, at[0]);
            x1 = Math.max(x1, at[0]);
            y0 = Math.min(y0, at[1]);
            y1 = Math.max(y1, at[1]);
        }
        int ix0 = Math.max(0, Math.round(x0)), iy0 = Math.max(0, Math.round(y0));
        int ix1 = Math.min(f.w, Math.round(x1)), iy1 = Math.min(f.h, Math.round(y1));
        float typedShare = Math.min(1f, (t - CLOSE) / 0.25f);
        // a dark veil over the street, so the words read; the tube draws its rows over it (over a
        // picture or the set's scene, only under the band of the words, at the glass's foot)
        int a = Math.round(185 * Math.max(0f, typedShare));
        if (!band)
            for (int y = iy0; y < iy1; y++)
                for (int x = ix0; x < ix1; x++) f.a[y * f.w + x] = (a << 24) | 0x0E0A07;
        else if (pic != null && t >= CLOSE) {
            // the picture: as wide as the glass, four by three, from its top
            int pw = ix1 - ix0, ph = pw * 3 / 4;
            if (ph > iy1 - iy0) {
                ph = iy1 - iy0;
                pw = ph * 4 / 3;
            }
            int px0 = (ix0 + ix1 - pw) / 2;
            pic.draw(f, px0, iy0, px0 + pw, iy0 + ph, (t - Math.max(CLOSE, pageAt)) / PIC_ON);
        }
        d.tube[0] = ix0;
        d.tube[1] = iy0;
        d.tube[2] = ix1;
        d.tube[3] = iy1;
        if (t < CLOSE) return;
        if (ember && t - CLOSE < GLITCH) {
            snow(f, ix0, iy0, ix1, iy1);
            return;
        }
        if (font == null) font = TubeFont.read(host.asset("tube.bin"));
        if (font == null) {
            pixelLines(f, ix0, iy0, iy1);
            return;
        }
        // a line a row of letters; an empty line half that
        int lineH = font.rows - 1, half = lineH / 2, total = 0, empty = 0;
        for (String l : lines) {
            total += l.isEmpty() ? half : lineH;
            if (l.isEmpty()) empty++;
        }
        // a long text closes up to fit the glass, the call to go on with it: the empty lines first,
        // then the rows a little
        int room = iy1 - iy0 - 6;
        while (total > room && half > 2) {
            half--;
            total -= empty;
        }
        while (total > room && lineH > font.rows - 3) {
            lineH--;
            total -= lines.length - empty;
        }
        int top = iy0 + Math.max(3, Math.round((iy1 - iy0 - total) * 0.5f)), left = Math.max(ix0 + 7, 12);
        if (band) {
            // the words in a band at the foot of the glass, on their veil
            top = iy1 - total - 4;
            for (int y = Math.max(iy0, top - 4); y < iy1; y++)
                for (int x = ix0; x < ix1; x++) f.a[y * f.w + x] = (Math.round(205 * typedShare) << 24) | 0x0E0A07;
        }
        if (rowTop.length != lines.length) {
            rowTop = new int[lines.length];
            rowBottom = new int[lines.length];
        }
        rowX0 = ix0;
        rowX1 = ix1;
        for (int i = 0, yy = top; i < lines.length; i++) {
            int lh = lines[i].isEmpty() ? half : lineH;
            rowTop[i] = yy;
            rowBottom[i] = yy + lh;
            yy += lh;
        }
        // the beam: a band a little brighter running down the glass now and then
        float sweep = (t * 0.55f) % 2.2f, beamY = iy0 + sweep * (iy1 - iy0);
        int shown = (int) typed, y = top;
        for (int i = 0; i < lines.length; i++) {
            String s = lines[i];
            if (shown <= 0) break;
            String part = s.length() <= shown ? s : s.substring(0, shown);
            shown -= s.length();
            int lh = s.isEmpty() ? half : lineH;
            // the last line is the call to go on, blinking: not in a choice, where every line is one to pick
            boolean last = i == lines.length - 1 && pick == null;
            if (y + lh > iy1 - 2) break;
            if (!(last && typed >= letters && (int) (t * 2.2f) % 2 == 1)) {
                int col = last ? 0xFFF2C46A : 0xFFE9DDB0;
                // a choice's lines in turquoise, the one picked white
                if (pick != null && i < pick.length && pick[i] >= 0) col = picked == pick[i] ? 0xFFFFFFFF : last ? 0xFFF2C46A : 0xFF7FE6D2;
                // each line its own: drifting a little brighter and weaker, and now and then
                // dimmed a moment, as an uneven beam leaves it
                float own = 0.84f + 0.1f * (float) Math.sin(t * (1.3f + i * 0.37f) + i * 2.1f)
                        + 0.06f * (float) Math.sin(t * (4.1f + i * 0.9f) + i);
                int tick = (int) (t * 7f);
                if (((tick * 7919 + i * 104729) ^ (tick >>> 3) * 31) % 41 == 0) own *= 0.62f;
                for (int r = 0; r < font.rows; r++) {
                    float off = (y + r - beamY) / 7f;
                    light[r] = own * (1f + 0.28f * (float) Math.exp(-off * off));
                }
                font.draw(f, part, left, y, col, light);
                if (shown < 0 && typed < letters) {
                    int cx = left + font.width(part) + 1;
                    f.rect(cx, y + 2, cx + 3, y + font.base, col);
                }
            }
            y += lh;
        }
    }

    private static TubeFont font;
    private final float[] light = new float[32];

    /** The screen coming on torn: snow, and bands of it slipped sideways, rolling. */
    private void snow(Px f, int x0, int y0, int x1, int y1) {
        int frame = (int) (t * 30f);
        long seed = frame * 0x9E3779B97F4A7C15L;
        for (int y = y0; y < y1; y++) {
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            int band = (int) ((seed >>> 40) & 7);
            boolean torn = band == 0;
            for (int x = x0; x < x1; x++) {
                seed = seed * 6364136223846793005L + 1442695040888963407L;
                int v = (int) ((seed >>> 33) & 0xFF);
                if (torn) v = Math.min(255, v + 90);
                else if (v < 150) continue;
                int c = (int) (v * 0.75f);
                f.a[y * f.w + x] = 0xFF000000 | (c << 16) | (c << 8) | Math.min(255, c + 12);
            }
        }
        // a bright line rolling down
        int roll = y0 + (int) (((t - CLOSE) / GLITCH) * (y1 - y0) * 1.7f) % Math.max(1, y1 - y0);
        if (roll >= y0 && roll + 1 < y1) f.rect(x0, roll, x1, roll + 2, 0xFFE9DDB0);
    }

    /** The dispatch in the small capitals of the frame, when the tube's own font is not to be had. */
    private void pixelLines(Px f, int left, int iy0, int iy1) {
        int lineH = 9, top = iy0 + Math.max(4, Math.round((iy1 - iy0 - lines.length * lineH) * 0.5f));
        int shown = (int) typed;
        for (int i = 0; i < lines.length && shown > 0; i++) {
            String s = lines[i].toUpperCase();
            String part = s.length() <= shown ? s : s.substring(0, shown);
            shown -= s.length();
            int y = top + i * lineH;
            if (y + 7 > iy1 - 2) break;
            PixelFont.draw(f, part, left + 7, y, 1, 0xFFE9DDB0);
        }
    }

    /** The clock on the shelf: the real time and the date, in orange. */
    private void clock(DrawList d, Px f) {
        if (!onFrame(d, CLOCK_X, CLOCK_Y, CLOCK_Z - 0.01f)) return;
        Calendar c = Calendar.getInstance();
        int hh = c.get(Calendar.HOUR_OF_DAY), mm = c.get(Calendar.MINUTE);
        String s = (hh < 10 ? "0" : "") + hh + (c.get(Calendar.SECOND) % 2 == 0 ? ":" : " ") + (mm < 10 ? "0" : "") + mm;
        int dd = c.get(Calendar.DAY_OF_MONTH), mo = c.get(Calendar.MONTH) + 1;
        String date = (dd < 10 ? "0" : "") + dd + "." + (mo < 10 ? "0" : "") + mo;
        int w = PixelFont.width(s, 1), wd = PixelFont.width(date, 1);
        PixelFont.draw(f, s, Math.round(at[0] - w * 0.5f), Math.round(at[1] - 8f), 1, 0xFFFF8A3C);
        PixelFont.draw(f, date, Math.round(at[0] - wd * 0.5f), Math.round(at[1] + 1f), 1, 0xFFC9622A);
    }
}
