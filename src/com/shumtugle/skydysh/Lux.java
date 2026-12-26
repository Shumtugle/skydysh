package com.shumtugle.skydysh;

import static android.opengl.GLES30.*;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;

/**
 * The street in its true light: the same boxes, balls and people as the renderer has them, under a
 * sky worked out from where the sun stands, in amounts of light no screen can show, brought down to
 * what it can at the end. Only out of doors; a room keeps the light it was drawn for. The sky is
 * made anew when the hour changes, and the hour changes only while no one sees the street.
 */
final class Lux {
    interface Files { String read(String name); }

    private static final int SKY_W = 2048, SKY_H = 1024, SKY_LODS = 9, TILE = 1024, LAYERS = 11;
    private static final float LAMP = 9f;
    private static final float[] DEEP = {9f, 26f, 12f, 11f, 13f, 11f, 9f, 22f, 26f, 14f, 6f};

    private final Gfx g;
    private final HashMap<Long, Integer> at = new HashMap<Long, Integer>();
    final int boxP, ballP, meshP;
    private final int carP, carShadowP;
    private int carVao, carInst;
    // each kind of car, near and far: its first corner and how many; how many of it stand about now, and where in the buffer
    private final int[] carFirst = new int[CarBody.kinds() * 2], carCount = new int[CarBody.kinds() * 2], carHere = new int[CarBody.kinds() * 2];
    private float[] carData = new float[7 * 64];
    private java.nio.FloatBuffer carBuf;
    private final int skyP, backP, paintP, reliefP, rippleP, glowP, raysP, finalP;
    private int tNoise, tStuff, tRelief, tSky, tRipple, fSky, fRipple, vNone;
    private int W, H, fDraw, fScene, tScene, rColor, rDepth, tRays, fRays, samples;
    private final int[] tGlow = new int[6], fGlow = new int[6], gw = new int[6], gh = new int[6];
    private final float[] sunWas = {9f, 9f, 9f}, sunLux = new float[3], ripple = new float[34 * 4];
    private float expose = 0.9f, warm, lamp = 1f;

    Lux(Gfx g, Files f) {
        this.g = g;
        String noise = f.read("lux/noise.glsl"), map = f.read("lux/skymap.glsl"), lux = noise + map + f.read("lux/lux.glsl"), full = f.read("lux/full.vert");
        String bv = f.read("box.vert"), bf = f.read("box.frag").replace("//LUX\n", lux), mf = f.read("mesh.frag").replace("//LUX\n", lux);
        boxP = Gfx.program(word(bv, "LUX"), word(bf, "LUX"));
        ballP = Gfx.program(word(word(bv, "SPHERE"), "LUX"), word(word(bf, "SPHERE"), "LUX"));
        meshP = Gfx.program(f.read("mesh.vert"), word(mf, "LUX"));
        skyP = made(full, noise + map + f.read("lux/sky.frag"));
        backP = made(full, noise + map + f.read("lux/back.frag"));
        paintP = made(full, noise + f.read("lux/paint.frag"));
        reliefP = made(full, f.read("lux/relief.frag"));
        rippleP = made(full, f.read("lux/ripple.frag"));
        glowP = made(full, f.read("lux/glow.frag"));
        raysP = made(full, noise + f.read("lux/rays.frag"));
        finalP = made(full, noise + f.read("lux/final.frag"));
        String cv = "#version 300 es\n" + f.read("lux/car.vert"), cf = "#version 300 es\n" + f.read("lux/car.frag").replace("//LUX\n", lux);
        carP = Gfx.program(word(cv, "LUX"), word(cf, "LUX"));
        carShadowP = Gfx.program(word(cv, "SHADOW"), "#version 300 es\nprecision mediump float;\nvoid main() {}\n");
        vNone = one(4);
        bodies();
        chance();
        for (int p : new int[]{boxP, ballP, meshP, skyP, backP, paintP, raysP, finalP}) {
            glUseProgram(p);
            glUniform1i(u(p, "uNoise"), 9);
        }
        stuff();
        tSky = texture(GL_TEXTURE_2D, GL_RGBA16F, SKY_W, SKY_H, 0, SKY_LODS + 1, true);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        fSky = onto(tSky);
        tRipple = texture(GL_TEXTURE_2D, GL_RGBA16F, 512, 512, 0, 10, true);
        fRipple = onto(tRipple);
        Daylight.trueLight = true;
    }

    private static String word(String src, String w) {
        int eol = src.indexOf('\n');
        return src.substring(0, eol + 1) + "#define " + w + "\nprecision highp float;\nprecision highp int;\nprecision highp sampler2D;\nprecision highp sampler3D;\nprecision mediump sampler2DArray;\nprecision highp sampler2DShadow;\n" + src.substring(eol + 1);
    }

    private static int made(String vs, String fs) { return Gfx.program(word("#version 300 es\n" + vs, "PASS"), word("#version 300 es\n" + fs, "PASS")); }

    private int u(int p, String name) {
        long key = ((long) p << 32) | (name.hashCode() & 0xFFFFFFFFL);
        Integer i = at.get(key);
        if (i == null) {
            i = glGetUniformLocation(p, name);
            at.put(key, i);
        }
        return i;
    }

    private static int one(int kind) {
        int[] a = new int[1];
        if (kind == 0) glGenTextures(1, a, 0);
        else if (kind == 1) glGenFramebuffers(1, a, 0);
        else if (kind == 2) glGenRenderbuffers(1, a, 0);
        else glGenVertexArrays(1, a, 0);
        return a[0];
    }

    private static void bind(int unit, int target, int t) {
        glActiveTexture(GL_TEXTURE0 + unit);
        glBindTexture(target, t);
    }

    private static int texture(int target, int format, int w, int h, int deep, int levels, boolean repeat) {
        int t = one(0);
        bind(10, target, t);
        if (target == GL_TEXTURE_2D_ARRAY) glTexStorage3D(target, levels, format, w, h, deep);
        else glTexStorage2D(target, levels, format, w, h);
        glTexParameteri(target, GL_TEXTURE_MIN_FILTER, levels > 1 ? GL_LINEAR_MIPMAP_LINEAR : GL_LINEAR);
        glTexParameteri(target, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glTexParameteri(target, GL_TEXTURE_WRAP_S, repeat ? GL_REPEAT : GL_CLAMP_TO_EDGE);
        glTexParameteri(target, GL_TEXTURE_WRAP_T, repeat ? GL_REPEAT : GL_CLAMP_TO_EDGE);
        return t;
    }

    private static int onto(int t) {
        int f = one(1);
        glBindFramebuffer(GL_FRAMEBUFFER, f);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, t, 0);
        return f;
    }

    private void full() {
        glBindVertexArray(vNone);
        glDrawArrays(GL_TRIANGLES, 0, 3);
    }

    /** The cars' bodies into a buffer, once. */
    private void bodies() {
        CarBody b = new CarBody();
        for (int k = 0; k < carFirst.length; k++) {
            carFirst[k] = b.n;
            b.build(k / 2, k % 2 == 0);
            carCount[k] = b.n - carFirst[k];
        }
        int n = b.n * CarBody.SIZE;
        java.nio.FloatBuffer fb = ByteBuffer.allocateDirect(n * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        fb.put(b.v, 0, n).position(0);
        int[] ids = new int[2];
        glGenBuffers(2, ids, 0);
        carInst = ids[1];
        carVao = one(4);
        glBindVertexArray(carVao);
        glBindBuffer(GL_ARRAY_BUFFER, ids[0]);
        glBufferData(GL_ARRAY_BUFFER, n * 4, fb, GL_STATIC_DRAW);
        for (int a = 0; a < 3; a++) {
            glEnableVertexAttribArray(a);
            glVertexAttribPointer(a, a == 2 ? 1 : 3, GL_FLOAT, false, CarBody.SIZE * 4, a * 12);
        }
        for (int a = 3; a < 5; a++) {
            glEnableVertexAttribArray(a);
            glVertexAttribDivisor(a, 1);
        }
        glBindVertexArray(0);
    }

    /** The cars standing about now, sorted by kind and by how near they are, into the buffer. */
    private void sortCars(DrawList d) {
        java.util.Arrays.fill(carHere, 0);
        if (d.modelN == 0) return;
        if (carData.length < d.modelN * 7) carData = new float[d.modelN * 14];
        int o = 0;
        for (int k = 0; k < carHere.length; k++) for (int i = 0, m = 0; i < d.modelN; i++, m += DrawList.MODEL) {
            float x = d.models[m] - d.eye[0], z = d.models[m + 2] - d.eye[2], r = x * x + z * z;
            if ((int) d.models[m + 4] * 2 + (r > 26f * 26f ? 1 : 0) != k || r > 260f * 260f) continue;
            System.arraycopy(d.models, m, carData, o, 4);
            int c = (int) d.models[m + 5];
            carData[o + 4] = (c >> 16 & 255) / 255f;
            carData[o + 5] = (c >> 8 & 255) / 255f;
            carData[o + 6] = (c & 255) / 255f;
            o += 7;
            carHere[k]++;
        }
        if (carBuf == null || carBuf.capacity() < o) carBuf = ByteBuffer.allocateDirect(Math.max(o, 7 * 64) * 8).order(ByteOrder.nativeOrder()).asFloatBuffer();
        carBuf.clear();
        carBuf.put(carData, 0, o).position(0);
        glBindBuffer(GL_ARRAY_BUFFER, carInst);
        glBufferData(GL_ARRAY_BUFFER, o * 4, carBuf, GL_DYNAMIC_DRAW);
    }

    private void cars(int p, boolean plain) {
        glBindVertexArray(carVao);
        glBindBuffer(GL_ARRAY_BUFFER, carInst);
        for (int k = 0, at = 0; k < carHere.length; at += carHere[k++]) {
            if (carHere[k] == 0) continue;
            glVertexAttribPointer(3, 4, GL_FLOAT, false, 28, at * 28);
            glVertexAttribPointer(4, 3, GL_FLOAT, false, 28, at * 28 + 16);
            if (!plain) {
                float[] m = CarBody.dims(k / 2), c = CarBody.cab(k / 2);
                glUniform4f(u(p, "uSize"), m[0], m[1], m[2], m[3]);
                glUniform4f(u(p, "uCab"), c[0], c[1], c[2], c[3]);
                glUniform4f(u(p, "uMore"), m[4], m[5], k / 2, 0f);
            }
            int g = plain ? k | 1 : k;
            glDrawArraysInstanced(GL_TRIANGLES, carFirst[g], carCount[g], carHere[k]);
        }
        glBindVertexArray(0);
    }

    /** What stands here whole, into the sun's depth map (bound, and the rest in it already). */
    void shadows(DrawList d) {
        sortCars(d);
        if (d.modelN == 0) return;
        glUseProgram(carShadowP);
        glUniformMatrix4fv(u(carShadowP, "uLight"), 1, false, d.lightProj, 0);
        cars(carShadowP, true);
    }

    /** A block of chance numbers, once. */
    private void chance() {
        int n = 64;
        ByteBuffer b = ByteBuffer.allocateDirect(n * n * n);
        byte[] a = new byte[n * n * n];
        new java.util.Random(12).nextBytes(a);
        b.put(a).position(0);
        tNoise = one(0);
        bind(9, GL_TEXTURE_3D, tNoise);
        glPixelStorei(GL_UNPACK_ALIGNMENT, 4);
        glTexStorage3D(GL_TEXTURE_3D, 1, GL_R8, n, n, n);
        glTexSubImage3D(GL_TEXTURE_3D, 0, 0, 0, 0, n, n, n, GL_RED, GL_UNSIGNED_BYTE, b);
        glTexParameteri(GL_TEXTURE_3D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_3D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_3D, GL_TEXTURE_WRAP_S, GL_REPEAT);
        glTexParameteri(GL_TEXTURE_3D, GL_TEXTURE_WRAP_T, GL_REPEAT);
        glTexParameteri(GL_TEXTURE_3D, GL_TEXTURE_WRAP_R, GL_REPEAT);
    }

    /** The painted stuffs, once: stone, plaster, tar, slabs, sand, grass, wood, clay, bark, granite, foam. */
    private void stuff() {
        tStuff = texture(GL_TEXTURE_2D_ARRAY, GL_RGBA8, TILE, TILE, LAYERS, 11, true);
        tRelief = texture(GL_TEXTURE_2D_ARRAY, GL_RGBA8, TILE, TILE, LAYERS, 11, true);
        String ext = glGetString(GL_EXTENSIONS);
        if (ext != null && ext.contains("texture_filter_anisotropic")) {
            glBindTexture(GL_TEXTURE_2D_ARRAY, tStuff);
            glTexParameterf(GL_TEXTURE_2D_ARRAY, 0x84FE, 8f);
            glBindTexture(GL_TEXTURE_2D_ARRAY, tRelief);
            glTexParameterf(GL_TEXTURE_2D_ARRAY, 0x84FE, 4f);
        }
        int tH = texture(GL_TEXTURE_2D, GL_RGBA16F, TILE, TILE, 0, 1, true), f = one(1), r = one(1);
        glDisable(GL_DEPTH_TEST);
        glDisable(GL_BLEND);
        glDisable(GL_CULL_FACE);
        glViewport(0, 0, TILE, TILE);
        for (int k = 0; k < LAYERS; k++) {
            glBindFramebuffer(GL_FRAMEBUFFER, f);
            glFramebufferTextureLayer(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, tStuff, 0, k);
            glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT1, GL_TEXTURE_2D, tH, 0);
            glDrawBuffers(2, new int[]{GL_COLOR_ATTACHMENT0, GL_COLOR_ATTACHMENT1}, 0);
            glUseProgram(paintP);
            glUniform1i(u(paintP, "uLayer"), k);
            full();
            glBindFramebuffer(GL_FRAMEBUFFER, r);
            glFramebufferTextureLayer(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, tRelief, 0, k);
            bind(0, GL_TEXTURE_2D, tH);
            glUseProgram(reliefP);
            glUniform1i(u(reliefP, "uH"), 0);
            glUniform1f(u(reliefP, "uDeep"), DEEP[k]);
            full();
        }
        bind(10, GL_TEXTURE_2D_ARRAY, tStuff);
        glGenerateMipmap(GL_TEXTURE_2D_ARRAY);
        glBindTexture(GL_TEXTURE_2D_ARRAY, tRelief);
        glGenerateMipmap(GL_TEXTURE_2D_ARRAY);
        glDeleteTextures(1, new int[]{tH}, 0);
        glDeleteFramebuffers(2, new int[]{f, r}, 0);
    }

    /** How much of each colour comes through the air from so high up the sky. */
    private static float through(float up, float thick, float dust) {
        double p = 6371030.0, b = p * up, l = -b + Math.sqrt(b * b - p * p + 6451000.0 * 6451000.0), s = 0, m = 0;
        for (int i = 0; i < 24; i++) {
            double t = (i + 0.5) / 24, w = l * t * t, dt = l * 2 * t / 24, h = Math.sqrt(p * p + w * w + 2 * p * w * up) - 6371000.0;
            s += Math.exp(-h / 8000) * dt;
            m += Math.exp(-h / 1300) * dt;
        }
        return (float) Math.exp(-(thick * s + dust * m));
    }

    private static void hand(int at, float[] c) { glUniform3f(at, (float) Math.pow(c[0], 2.2), (float) Math.pow(c[1], 2.2), (float) Math.pow(c[2], 2.2)); }

    private static float hue(float c) { return (float) Math.pow(Math.max(c, 0f), 1.6); }

    /** The sky of the hour, when the sun has moved. */
    private void hour(DrawList d) {
        if (Math.abs(d.sun[0] - sunWas[0]) + Math.abs(d.sun[1] - sunWas[1]) + Math.abs(d.sun[2] - sunWas[2]) < 0.004f) return;
        System.arraycopy(d.sun, 0, sunWas, 0, 3);
        // the moon, on the other side of the sky; or the sun, risen, or just set
        boolean moon = d.night > 0.6f;
        float bright = Math.max(d.sunColor[0], Math.max(d.sunColor[1], d.sunColor[2]));
        float up = Math.max(d.sun[1], 0.012f), k = Math.min(1f, bright / 1.2f), set = moon ? 0f : Math.min(1f, d.night / 0.35f), hand = moon ? 1f : set;
        if (moon) {
            sunLux[0] = 0.050f;
            sunLux[1] = 0.062f;
            sunLux[2] = 0.082f;
        } else {
            // the air's own reddening, and the colour the hour was given by hand
            float top = Math.max(bright, 0.01f);
            sunLux[0] = 3.9f * k * through(up, 4.4e-6f, 4e-6f) * hue(d.sunColor[0] / top);
            sunLux[1] = 3.7f * k * through(up, 9.5e-6f, 4.5e-6f) * hue(d.sunColor[1] / top);
            sunLux[2] = 3.4f * k * through(up, 18e-6f, 5e-6f) * hue(d.sunColor[2] / top);
        }
        float high = Math.min(1f, up / 0.7f);
        expose = moon ? 1.75f : (1.75f - 1.18f * (float) Math.pow(high, 0.45)) * (1f + 1.7f * set);
        lamp = (moon ? 0.75f : 0.9f + 0.9f * set) / expose;
        warm = moon ? -0.05f : 0.02f;
        expose = moon ? 9f : 1.35f - 0.78f * (float) Math.pow(high, 0.45);
        warm = moon ? -0.05f : 0.02f;
        glBindFramebuffer(GL_FRAMEBUFFER, fSky);
        glViewport(0, 0, SKY_W, SKY_H);
        glUseProgram(skyP);
        glUniform3f(u(skyP, "uSun"), d.sun[0], up, d.sun[2]);
        glUniform1f(u(skyP, "uCover"), 0.26f);
        glUniform1f(u(skyP, "uStorm"), 0f);
        glUniform1f(u(skyP, "uSeed"), 3.7f + (float) Math.floor(up * 9f));
        glUniform1f(u(skyP, "uHand"), hand);
        hand(u(skyP, "uTop"), d.skyTop);
        hand(u(skyP, "uHorizon"), d.skyHorizon);
        hand(u(skyP, "uGlowing"), d.skyGlow);
        glEnable(GL_SCISSOR_TEST);
        for (int j = 0; j < 8; j++) for (int i = 0; i < 8; i++) {
            glScissor(i * SKY_W / 8, j * SKY_H / 8, SKY_W / 8, SKY_H / 8);
            full();
            if (i == 7) glFinish();
        }
        glDisable(GL_SCISSOR_TEST);
        bind(5, GL_TEXTURE_2D, tSky);
        glGenerateMipmap(GL_TEXTURE_2D);
    }

    private void size(int w, int h) {
        if (w == W && h == H) return;
        if (W != 0) {
            glDeleteFramebuffers(3, new int[]{fDraw, fScene, fRays}, 0);
            glDeleteRenderbuffers(2, new int[]{rColor, rDepth}, 0);
            glDeleteTextures(2, new int[]{tScene, tRays}, 0);
            glDeleteFramebuffers(6, fGlow, 0);
            glDeleteTextures(6, tGlow, 0);
        }
        W = w;
        H = h;
        tScene = texture(GL_TEXTURE_2D, GL_RGBA16F, w, h, 0, 1, false);
        fScene = onto(tScene);
        fDraw = one(1);
        glBindFramebuffer(GL_FRAMEBUFFER, fDraw);
        rColor = one(2);
        rDepth = one(2);
        for (samples = 2; ; samples = 0) {
            glBindRenderbuffer(GL_RENDERBUFFER, rColor);
            glRenderbufferStorageMultisample(GL_RENDERBUFFER, samples, GL_RGBA16F, w, h);
            glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_RENDERBUFFER, rColor);
            glBindRenderbuffer(GL_RENDERBUFFER, rDepth);
            glRenderbufferStorageMultisample(GL_RENDERBUFFER, samples, GL_DEPTH_COMPONENT24, w, h);
            glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, rDepth);
            if (samples == 0 || glCheckFramebufferStatus(GL_FRAMEBUFFER) == GL_FRAMEBUFFER_COMPLETE) break;
        }
        int x = w, y = h;
        for (int k = 0; k < 6; k++) {
            x = Math.max(2, x / 2);
            y = Math.max(2, y / 2);
            gw[k] = x;
            gh[k] = y;
            tGlow[k] = texture(GL_TEXTURE_2D, GL_R11F_G11F_B10F, x, y, 0, 1, false);
            fGlow[k] = onto(tGlow[k]);
        }
        tRays = texture(GL_TEXTURE_2D, GL_R11F_G11F_B10F, gw[1], gh[1], 0, 1, false);
        fRays = onto(tRays);
    }

    /** The small waves' numbers now. */
    private void ripples(float t) {
        java.util.Random r = new java.util.Random(5);
        for (int i = 0; i < 34; i++) {
            float len = 3f + i * 0.92f + 5f * r.nextFloat(), a = 1.82f + (r.nextFloat() - 0.5f) * 2.9f;
            float kx = Math.round(Math.cos(a) * len), kz = Math.round(Math.sin(a) * len), kk = (float) Math.sqrt(kx * kx + kz * kz);
            double k = kk * 2 * Math.PI / 17, pace = Math.sqrt(9.81 * k + 0.000074 * k * k * k);
            ripple[i * 4] = kx;
            ripple[i * 4 + 1] = kz;
            ripple[i * 4 + 2] = kk < 0.5f ? 0f : 0.034f * (float) Math.pow(3f / kk, 1.25) * (0.6f + 0.8f * r.nextFloat());
            ripple[i * 4 + 3] = (float) ((6.2831853 * r.nextFloat() - pace * t) % (2 * Math.PI));
        }
        glBindFramebuffer(GL_FRAMEBUFFER, fRipple);
        glViewport(0, 0, 512, 512);
        glUseProgram(rippleP);
        glUniform4fv(u(rippleP, "uWave"), 34, ripple, 0);
        full();
        bind(8, GL_TEXTURE_2D, tRipple);
        glGenerateMipmap(GL_TEXTURE_2D);
    }

    private final float[] lampAt = new float[48], lampHue = new float[36], lampFar = new float[12];
    private int lamps;

    /** The lamps burning nearest the eye, out of what the world has listed: those that are lit, by how near and how big. */
    private void lamps(DrawList d) {
        lamps = 0;
        if (d.night < 0.12f) return;
        float[] b = d.boxes;
        for (int i = 0, o = 0; i < d.count; i++, o += DrawList.STRIDE) {
            if ((int) b[o + 18] != DrawList.GLOW) continue;
            float x = b[o], y = b[o + 1], z = b[o + 2], a = 4f * (b[o + 3] * b[o + 4] + b[o + 4] * b[o + 5] + b[o + 3] * b[o + 5]);
            if (a < 0.03f) continue;
            float ex = x - d.eye[0], ey = y - d.eye[1], ez = z - d.eye[2], ahead = ex * d.ahead[0] + ez * d.ahead[2];
            float far = (ex * ex + ey * ey + ez * ez) * (ahead < -4f ? 4f : 1f) / Math.min(2f, 0.6f + a);
            if (far > 3600f) continue;
            int k = lamps < 12 ? lamps++ : 11;
            if (k == 11 && lamps == 12 && lampFar[11] <= far && lampFar[11] > 0f) continue;
            while (k > 0 && lampFar[k - 1] > far) {
                lampFar[k] = lampFar[k - 1];
                System.arraycopy(lampAt, k * 4 - 4, lampAt, k * 4, 4);
                System.arraycopy(lampHue, k * 3 - 3, lampHue, k * 3, 3);
                k--;
            }
            lampFar[k] = far;
            lampAt[k * 4] = x;
            lampAt[k * 4 + 1] = y;
            lampAt[k * 4 + 2] = z;
            lampAt[k * 4 + 3] = LAMP * (d.night < 0.6f ? 1.9f : 1f) * Math.min(1.6f, 0.75f + 0.5f * a) * Math.min(1f, d.night / 0.45f) * Math.max(0f, 1f - far / 3600f);
            // the paler a lamp's own glass, the warmer the light that is thought of
            lampHue[k * 3] = hue(b[o + 15]);
            lampHue[k * 3 + 1] = hue(b[o + 16]) * 0.82f;
            lampHue[k * 3 + 2] = hue(b[o + 17]) * 0.62f;
        }
        for (int k = lamps; k < 12; k++) lampFar[k] = 0f;
    }

    /** What every program out of doors asks besides what the renderer has told it. */
    private void lit(int p, DrawList d) {
        g.lit(p, d);
        glUniform3f(u(p, "uSunLux"), sunLux[0], sunLux[1], sunLux[2]);
        glUniform1f(u(p, "uSkyLod"), SKY_LODS);
        glUniform1f(u(p, "uLamp"), lamp);
        glUniform1i(u(p, "uLamps"), lamps);
        if (lamps > 0) {
            glUniform4fv(u(p, "uLampAt[0]"), 12, lampAt, 0);
            glUniform3fv(u(p, "uLampHue[0]"), 12, lampHue, 0);
        }
        glUniform1i(u(p, "uSky"), 5);
        glUniform1i(u(p, "uStuff"), 6);
        glUniform1i(u(p, "uRelief"), 7);
        glUniform1i(u(p, "uRipple"), 8);
    }

    /** The scene at w by h dots, finished, onto the renderer's print; the sun's depth map is drawn already. */
    void draw(DrawList d, int w, int h, float scale, int boxes, int balls) {
        size(w, h);
        glDisable(GL_DEPTH_TEST);
        glDisable(GL_CULL_FACE);
        glDisable(GL_BLEND);
        bind(9, GL_TEXTURE_3D, tNoise);
        hour(d);
        ripples(d.time);
        lamps(d);
        bind(5, GL_TEXTURE_2D, tSky);
        bind(6, GL_TEXTURE_2D_ARRAY, tStuff);
        bind(7, GL_TEXTURE_2D_ARRAY, tRelief);
        bind(8, GL_TEXTURE_2D, tRipple);
        glBindFramebuffer(GL_FRAMEBUFFER, fDraw);
        glViewport(0, 0, w, h);
        glClearColor(0f, 0f, 0f, 0f);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        glEnable(GL_DEPTH_TEST);
        glDepthFunc(GL_LEQUAL);
        lit(boxP, d);
        glBindVertexArray(g.vao);
        glDrawArraysInstanced(GL_TRIANGLES, 0, 36, boxes);
        if (d.modelN > 0) {
            lit(carP, d);
            glUniform1i(u(carP, "uNoise"), 9);
            cars(carP, false);
        }
        if (g.meshFirst != null && d.folkN > 0) {
            lit(meshP, d);
            bind(1, GL_TEXTURE_2D, g.pictureTex);
            glUniform1i(u(meshP, "uPicture"), 1);
            g.people(meshP, d);
        }
        if (balls > 0) {
            lit(ballP, d);
            glUniform1f(u(ballP, "uClear"), 0f);
            glBindVertexArray(g.ballVao);
            glDrawArraysInstanced(GL_TRIANGLES, 0, 36, balls);
        }
        float hx = d.w * 0.5f / d.focal, hy = d.h * 0.5f / d.focal;
        glUseProgram(backP);
        glUniform1i(u(backP, "uSky"), 5);
        glUniform3fv(u(backP, "uRight"), 1, d.right, 0);
        glUniform3fv(u(backP, "uUp"), 1, d.up, 0);
        glUniform3fv(u(backP, "uAhead"), 1, d.ahead, 0);
        glUniform2f(u(backP, "uHalfFrame"), hx, hy);
        glUniform3fv(u(backP, "uSun"), 1, d.sun, 0);
        glUniform3f(u(backP, "uSunLux"), sunLux[0], sunLux[1], sunLux[2]);
        glUniform1f(u(backP, "uNight"), d.night);
        glUniform1f(u(backP, "uDark"), d.hold[3] > 0f ? 0f : d.spot[4]);
        full();
        g.puffs(d, 1.25f / expose);
        glDisable(GL_DEPTH_TEST);
        glDisable(GL_BLEND);
        glBindFramebuffer(GL_READ_FRAMEBUFFER, fDraw);
        glBindFramebuffer(GL_DRAW_FRAMEBUFFER, fScene);
        glBlitFramebuffer(0, 0, w, h, 0, 0, w, h, GL_COLOR_BUFFER_BIT, GL_NEAREST);
        glInvalidateFramebuffer(GL_READ_FRAMEBUFFER, 2, new int[]{GL_COLOR_ATTACHMENT0, GL_DEPTH_ATTACHMENT}, 0);

        glUseProgram(glowP);
        glUniform1i(u(glowP, "uFrom"), 0);
        glUniform1f(u(glowP, "uOver"), 1.5f / expose);
        for (int k = 0; k < 6; k++) {
            glBindFramebuffer(GL_FRAMEBUFFER, fGlow[k]);
            glViewport(0, 0, gw[k], gh[k]);
            bind(0, GL_TEXTURE_2D, k == 0 ? tScene : tGlow[k - 1]);
            glUniform1i(u(glowP, "uStep"), k == 0 ? 0 : 1);
            full();
        }
        glUniform1i(u(glowP, "uStep"), 2);
        glEnable(GL_BLEND);
        glBlendFunc(GL_ONE, GL_ONE);
        for (int k = 4; k >= 0; k--) {
            glBindFramebuffer(GL_FRAMEBUFFER, fGlow[k]);
            glViewport(0, 0, gw[k], gh[k]);
            bind(0, GL_TEXTURE_2D, tGlow[k + 1]);
            full();
        }
        glDisable(GL_BLEND);
        glBindFramebuffer(GL_FRAMEBUFFER, fRays);
        glViewport(0, 0, gw[1], gh[1]);
        float ahead = d.sun[0] * d.ahead[0] + d.sun[1] * d.ahead[1] + d.sun[2] * d.ahead[2];
        if (ahead > 0.15f && d.night < 0.5f) {
            float sx = (d.sun[0] * d.right[0] + d.sun[1] * d.right[1] + d.sun[2] * d.right[2]) / ahead / hx;
            float sy = (d.sun[0] * d.up[0] + d.sun[1] * d.up[1] + d.sun[2] * d.up[2]) / ahead / hy;
            bind(0, GL_TEXTURE_2D, tScene);
            glUseProgram(raysP);
            glUniform1i(u(raysP, "uFrom"), 0);
            glUniform2f(u(raysP, "uSunUv"), sx * 0.5f + 0.5f, sy * 0.5f + 0.5f);
            glUniform1f(u(raysP, "uOver"), 0.9f / expose);
            full();
        } else {
            glClear(GL_COLOR_BUFFER_BIT);
        }

        glBindFramebuffer(GL_FRAMEBUFFER, g.printFb);
        glViewport(0, 0, w, h);
        bind(0, GL_TEXTURE_2D, tScene);
        bind(1, GL_TEXTURE_2D, tGlow[0]);
        bind(2, GL_TEXTURE_2D, tRays);
        glUseProgram(finalP);
        glUniform1i(u(finalP, "uScene"), 0);
        glUniform1i(u(finalP, "uGlow"), 1);
        glUniform1i(u(finalP, "uRays"), 2);
        glUniform1f(u(finalP, "uTime"), d.time);
        glUniform1f(u(finalP, "uExpose"), expose);
        glUniform1f(u(finalP, "uStorm"), 0f);
        glUniform3f(u(finalP, "uWarm"), 1f + warm, 1f, 1f - warm);
        glUniform1f(u(finalP, "uAspect"), w / (float) h);
        glUniform1f(u(finalP, "uSharp"), 0.10f);
        glUniform4f(u(finalP, "uKeep"), 1f / w, 1f / h, 0f, 0f);
        full();
        glActiveTexture(GL_TEXTURE0);
    }
}
