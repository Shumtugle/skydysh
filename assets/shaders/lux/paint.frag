// Paints the stuffs things are made of, one square tile each, every one meeting itself at its
// edges: its colour and how rough it is; its height goes to a second picture (see relief.frag).
in vec2 vUv;
uniform int uLayer;
layout(location = 0) out vec4 outA;
layout(location = 1) out vec4 outH;

ivec2 wrap(ivec2 i, int n) { return ivec2(((i.x % n) + n) % n, ((i.y % n) + n) % n); }
float n2(vec2 uv, int n, int s) {
    vec2 p = uv * float(n), f = fract(p);
    ivec2 i = ivec2(floor(p));
    f = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);
    return mix(mix(hash3(ivec3(wrap(i, n), s)), hash3(ivec3(wrap(i + ivec2(1, 0), n), s)), f.x),
               mix(hash3(ivec3(wrap(i + ivec2(0, 1), n), s)), hash3(ivec3(wrap(i + ivec2(1, 1), n), s)), f.x), f.y);
}
float n2x(vec2 uv, ivec2 n, int s) {
    vec2 p = uv * vec2(n), f = fract(p);
    ivec2 i = ivec2(floor(p)), m = n;
    f = f * f * (3.0 - 2.0 * f);
    ivec2 a = ((i % m) + m) % m, b = (((i + ivec2(1)) % m) + m) % m;
    return mix(mix(hash3(ivec3(a, s)), hash3(ivec3(b.x, a.y, s)), f.x), mix(hash3(ivec3(a.x, b.y, s)), hash3(ivec3(b, s)), f.x), f.y);
}
float sum(vec2 uv, int n, int oct, int s) {
    float v = 0.0, a = 0.5, t = 0.0;
    for (int i = 0; i < oct; i++) {
        v += a * n2(uv, n, s + i);
        t += a;
        a *= 0.55;
        n *= 2;
    }
    return v / t;
}
// cells: how far to the nearest point and the next, and whose it is
vec3 cells(vec2 uv, int n, int s) {
    vec2 p = uv * float(n), f = fract(p);
    ivec2 i = ivec2(floor(p));
    float d1 = 9.0, d2 = 9.0, id = 0.0;
    for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) {
        ivec2 c = wrap(i + ivec2(x, y), n);
        vec2 q = vec2(float(x), float(y)) + vec2(hash3(ivec3(c, s)), hash3(ivec3(c, s + 7))) - f;
        float d = dot(q, q);
        if (d < d1) { d2 = d1; d1 = d; id = hash3(ivec3(c, s + 13)); } else if (d < d2) d2 = d;
    }
    return vec3(sqrt(d1), sqrt(d2), id);
}

void main() {
    vec2 uv = vUv;
    vec2 wob = vec2(sum(uv, 5, 4, 91), sum(uv, 5, 4, 97)) - 0.5;
    vec3 c = vec3(0.7);
    float h = 0.5, r = 0.9;
    if (uLayer == 0) {
        // dry sand: soft ridges of wind, grains, bits of shell and small stones
        float w = sin(6.2831853 * (uv.y * 11.0 + uv.x * 2.0 + wob.x * 2.4 + 0.6 * sin(6.2831853 * uv.x * 2.0) * wob.y));
        float rip = 0.5 + 0.5 * w;
        float g = sum(uv, 128, 3, 3), big = sum(uv, 4, 5, 5);
        h = 0.4 + 0.10 * rip * smoothstep(0.35, 0.65, big) + 0.10 * big + 0.09 * g;
        c = mix(vec3(0.80, 0.69, 0.53), vec3(0.93, 0.83, 0.67), big) * (0.82 + 0.28 * g) * (0.95 + 0.07 * rip);
        vec3 k = cells(uv, 22, 21);
        if (k.z > 0.86 && k.x < 0.17) {
            float e = 1.0 - k.x / 0.17;
            h += 0.17 * sqrt(e);
            c = mix(vec3(0.55, 0.5, 0.46), vec3(0.96, 0.92, 0.86), fract(k.z * 37.0));
            r = 0.6;
        }
        vec3 s = cells(uv, 90, 23);
        if (s.z > 0.93) c *= mix(0.55, 1.15, step(0.965, s.z));
    } else if (uLayer == 1) {
        // weathered limestone: broken faces, cracks, pits
        vec2 q = uv + wob * 0.10;
        float a = sum(q, 6, 7, 31), rg = 1.0 - abs(2.0 * sum(q + 0.13, 8, 5, 41) - 1.0);
        vec3 k = cells(q, 7, 51), k2 = cells(q + wob.yx * 0.06, 17, 57);
        float crack = smoothstep(0.0, 0.10, k.y - k.x), crack2 = smoothstep(0.0, 0.13, k2.y - k2.x);
        float layers = n2x(uv + wob * 0.05, ivec2(3, 26), 63);
        h = 0.34 * a + 0.22 * rg + 0.12 * k.z + 0.08 * crack + 0.05 * crack2 + 0.13 * layers;
        float pit = smoothstep(0.62, 0.8, sum(uv, 40, 3, 71));
        h -= 0.09 * pit;
        c = vec3(0.93, 0.90, 0.86) * (0.60 + 0.55 * a) * (0.85 + 0.15 * crack) * (0.88 + 0.12 * crack2) * (1.0 - 0.22 * pit);
        c = mix(c, c * vec3(1.05, 0.9, 0.74), smoothstep(0.5, 0.75, sum(uv, 5, 4, 81)));
        r = 0.93;
    } else if (uLayer == 2) {
        // slabs of pale stone, laid in rows
        float rows = 4.0;
        float row = floor(uv.y * rows);
        float x = uv.x * 3.0 + 0.5 * mod(row, 2.0);
        vec2 f = vec2(fract(x), fract(uv.y * rows));
        float id = hash3(ivec3(int(mod(floor(x), 3.0)), int(row), 5));
        vec2 e = min(f, 1.0 - f) * vec2(0.8, 0.6);
        float d = min(e.x, e.y) + (sum(uv, 48, 3, 9) - 0.5) * 0.012;
        float joint = smoothstep(0.004, 0.016, d);
        float g = sum(uv, 24, 5, 11), pits = smoothstep(0.7, 0.85, sum(uv, 60, 2, 15));
        h = 0.45 * joint + 0.18 * id * 0.5 + 0.05 * g - 0.012 * pits * joint + 0.2;
        c = mix(vec3(0.42, 0.37, 0.31), mix(vec3(0.80, 0.74, 0.65), vec3(0.95, 0.90, 0.82), id) * (0.88 + 0.17 * g), joint);
        c *= 1.0 - 0.06 * pits;
        r = mix(0.95, 0.62 + 0.25 * g, joint);
    } else if (uLayer == 3) {
        // old plaster: trowelled, blotched, here and there cracked
        float a = sum(uv, 4, 6, 13), f = sum(uv, 70, 3, 17);
        float cr = abs(sum(uv + wob * 0.05, 5, 5, 19) - 0.5);
        float crack = smoothstep(0.0, 0.006, cr) + smoothstep(0.55, 0.45, a);
        crack = min(crack, 1.0);
        h = 0.5 + 0.13 * a + 0.07 * f - 0.02 * (1.0 - crack);
        c = vec3(0.98) * (0.90 + 0.12 * a) * (0.96 + 0.06 * f) * (0.97 + 0.03 * crack);
        r = 0.9;
    } else if (uLayer == 4) {
        // asphalt: small stones in tar
        vec3 k = cells(uv, 90, 25), k2 = cells(uv + 0.37, 46, 29);
        float a = sum(uv, 5, 5, 27);
        float st = smoothstep(0.5, 0.1, k.x), st2 = smoothstep(0.42, 0.1, k2.x) * step(0.55, k2.z);
        h = 0.3 + 0.25 * st + 0.2 * st2 + 0.15 * a;
        c = vec3(0.50, 0.49, 0.48) * (0.62 + 0.4 * a) + vec3(0.17) * st * k.z + vec3(0.2, 0.18, 0.15) * st2 * k2.z;
        r = 0.84 - 0.12 * st;
    } else if (uLayer == 5) {
        // dry grass on thin earth
        float a = sum(uv, 6, 6, 33), b = n2x(uv + wob * 0.10, ivec2(150, 24), 35), d = n2x(uv + wob.yx * 0.12, ivec2(40, 170), 37);
        float bl = max(b, d);
        h = 0.3 + 0.35 * a + 0.35 * bl;
        c = mix(mix(vec3(0.42, 0.35, 0.22), vec3(0.45, 0.50, 0.24), smoothstep(0.35, 0.6, a)), vec3(0.76, 0.70, 0.42), smoothstep(0.6, 0.95, bl) * 0.7);
        c *= 0.55 + 0.6 * bl;
        r = 0.95;
    } else if (uLayer == 6) {
        // timber, its grain along the first way
        float a = n2x(uv + vec2(0.0, wob.x * 0.03), ivec2(3, 60), 39), b = n2x(uv + vec2(0.0, wob.y * 0.02), ivec2(9, 240), 43);
        float cr = smoothstep(0.75, 0.9, n2x(uv + vec2(0.0, wob.x * 0.02), ivec2(5, 110), 47));
        h = 0.5 + 0.2 * a + 0.2 * b - 0.4 * cr;
        c = vec3(0.95, 0.92, 0.88) * (0.62 + 0.26 * a + 0.24 * b) * (1.0 - 0.45 * cr);
        r = 0.8;
    } else if (uLayer == 7) {
        // clay tiles, half round, row lapping over row
        vec2 p = vec2(uv.x * 10.0, uv.y * 6.0);
        ivec2 i = ivec2(floor(p));
        vec2 f = fract(p);
        float id = hash3(ivec3(i.x % 10, i.y % 6, 3));
        float arc = sqrt(max(0.0, 1.0 - pow(abs(f.x * 2.0 - 1.0) / 0.93, 2.0)));
        float lap = 1.0 - f.y;
        h = 0.10 + 0.55 * arc + 0.28 * lap * step(0.12, arc);
        float g = sum(uv, 30, 4, 49);
        c = mix(vec3(0.72, 0.62, 0.55), vec3(1.0, 0.96, 0.92), id) * (0.65 + 0.45 * g);
        c *= 0.42 + 0.58 * smoothstep(0.0, 0.35, arc);
        c *= 0.72 + 0.28 * smoothstep(0.0, 0.10, f.y);
        c = mix(c, vec3(0.62, 0.62, 0.5), smoothstep(0.62, 0.8, sum(uv, 9, 4, 53)) * 0.5);
        r = 0.86;
    } else if (uLayer == 8) {
        // a palm's trunk: ring over ring of old scars, fibres up it
        float v = uv.y * 9.0 + (wob.x * 0.9);
        float f = fract(v);
        float fib = n2x(uv, ivec2(70, 8), 55), a = sum(uv, 8, 4, 59);
        h = 0.25 + 0.5 * pow(f, 0.7) * (1.0 - smoothstep(0.88, 1.0, f)) + 0.2 * fib;
        c = vec3(0.95, 0.90, 0.84) * (0.42 + 0.35 * f + 0.25 * fib) * (0.75 + 0.4 * a);
        r = 0.95;
    } else if (uLayer == 9) {
        // granite: grains of three stones, small chips out of it
        vec3 k = cells(uv, 46, 61), k2 = cells(uv + 0.21, 90, 67);
        float a = sum(uv, 4, 6, 69);
        vec3 g = k.z < 0.22 ? vec3(0.50, 0.47, 0.46) : k.z < 0.6 ? vec3(0.86, 0.83, 0.80) : vec3(0.99, 0.95, 0.91);
        g = mix(g, vec3(0.32), step(0.90, k2.z) * smoothstep(0.5, 0.3, k2.x));
        c = g * (0.72 + 0.36 * a);
        float chip = smoothstep(0.62, 0.75, sum(uv, 12, 4, 73));
        h = 0.5 + 0.2 * a + 0.05 * k.z - 0.28 * chip;
        r = 0.8 - 0.25 * step(0.6, k.z) * 0.5;
    } else {
        // foam: froth, its bubbles torn into a net
        float v = 0.0, t = 0.0;
        vec2 q = uv + wob * 0.11;
        for (int i = 0; i < 4; i++) {
            int n = i == 0 ? 6 : i == 1 ? 13 : i == 2 ? 27 : 56;
            vec3 k = cells(q, n, 81 + i * 3);
            float w = i == 0 ? 0.32 : i == 1 ? 0.3 : i == 2 ? 0.23 : 0.15;
            v += w * (1.0 - smoothstep(0.02, 0.34, k.y - k.x));
            t += w;
        }
        v = v / t;
        float a = sum(uv, 5, 5, 87);
        h = clamp(v * 0.75 + (a - 0.5) * 1.1 + 0.22, 0.0, 1.0);
        c = vec3(h);
        r = v;
    }
    outA = vec4(clamp(c, 0.0, 1.0), r);
    outH = vec4(h, 0.0, 0.0, 1.0);
}
