// A car's skin, told by the place on it: painted steel under its varnish, the arches cut round the
// wheels, the doors' seams, lamps, grille and plate; the cabin's panes between their pillars; the
// tyres and the rims.
in vec3 vWorld, vLocal, vNormal, vLocalNormal;
in vec4 vLightPos;
flat in vec3 vPaint;
flat in float vPart;
uniform vec3 uEye, uSun, uFog;
uniform float uFogStart, uFogScale, uTime, uNight, uShadowTexel;
uniform sampler2DShadow uShadow;
uniform vec4 uSize;                      // half the length, half the width, the belt, the roof
uniform vec4 uCab;                       // the cabin's foot, back and front, its roof's, back and front
uniform vec4 uMore;                      // the wheels' place along it and radius; its kind; 0
out vec4 outColor;
//LUX
float line(float x, float w) { float a = max(fwidth(x), 1e-4); return 1.0 - smoothstep(w, w + a * 1.2, abs(x)); }
float inside(vec2 p, vec4 r) {
    vec2 a = max(fwidth(p), vec2(1e-4)), e = smoothstep(r.xz - a, r.xz + a, p) * (1.0 - smoothstep(r.yw - a, r.yw + a, p));
    return e.x * e.y;
}
/** What the varnish and the panes throw back: the sky over the roofs, and under it the street, dimmer. */
vec3 mirrored(vec3 rd, float lod) {
    vec3 sky = skyAt(normalize(vec3(rd.x, max(rd.y, 0.03), rd.z)), lod);
    return mix(around(vec3(rd.x, 0.0, rd.z)) * 0.28, sky, smoothstep(0.02, 0.42, rd.y));
}
void main() {
    vec3 p = vLocal, v = normalize(uEye - vWorld), n = normalize(vNormal), ln = normalize(vLocalNormal), a = abs(p);
    if (dot(n, v) < -0.2 && vPart != 2.0) { n = -n; ln = -ln; }
    float far = distance(uEye, vWorld), sun = sunAt(vLightPos), kind = uMore.z;
    float wd = length(vec2(p.y - uMore.y, a.z - uMore.x));
    float side = smoothstep(0.55, 0.75, abs(ln.x)), top = smoothstep(0.55, 0.8, ln.y);
    vec3 b = lin(vPaint), f0 = vec3(0.04), c, glow = vec3(0.0);
    float r = 0.5, coat = 0.0, ao = 0.55 + 0.45 * smoothstep(0.15, 0.8, p.y);
    if (vPart == 0.0) {
        // the arches
        float arch = uMore.y * 1.16;
        if (a.x > uSize.y * 0.55 && wd < arch) discard;
        coat = 1.0;
        bool doors = p.z > uCab.x + 0.30 && p.z < uCab.y - 0.30;
        if (kind == 3.0 && doors && side > 0.5) b = lin(vec3(0.95, 0.76, 0.19));
        float gap = 0.0;
        float mid = kind == 2.0 || kind == 4.0 ? uCab.y - 1.32 : (uCab.x + uCab.y) * 0.5 + 0.10;
        {
            float over = step(0.34, p.y);
            gap = over * max(max(line(p.z - (uCab.y - 0.22), 0.004), line(p.z - mid, 0.004)), kind == 2.0 ? 0.0 : line(p.z - (uCab.x + 0.32), 0.004)) * side;
            gap = max(gap, line(a.x - uSize.y * 0.79, 0.004) * top * step(uCab.y, p.z));
        }
        gap = max(gap, line(p.y - 0.345, 0.004) * side);
        float strip = line(p.y - 0.575, 0.016) * side * step(uMore.y * 1.3, abs(a.z - uMore.x));
        float grip = side * max(inside(vec2(p.z, p.y), vec4(mid - 0.24, mid - 0.09, uSize.z - 0.135, uSize.z - 0.105)), inside(vec2(p.z, p.y), vec4(uCab.y - 0.5, uCab.y - 0.35, uSize.z - 0.135, uSize.z - 0.105)) * 0.0);
        float black = max(max(strip, grip), smoothstep(arch + 0.03, arch + 0.02, wd) * step(uSize.y * 0.55, a.x));
        black = max(black, 1.0 - smoothstep(0.325, 0.335, p.y));
        b = mix(b, vec3(0.012), max(gap * 0.92, black));
        coat *= 1.0 - max(gap, black);
        // the face and the back
        float W = uSize.y, nose = smoothstep(uSize.x - 0.24, uSize.x - 0.20, p.z), tail = smoothstep(uSize.x - 0.24, uSize.x - 0.20, -p.z);
        float y0 = kind == 4.0 ? 0.60 : 0.525, y1 = y0 + 0.135;
        float lampF = inside(vec2(a.x, p.y), vec4(W * 0.50, W * 0.80, y0, y1)) * nose, grille = inside(vec2(a.x, p.y), vec4(-1.0, W * 0.47, y0 + 0.01, y1 - 0.01)) * nose;
        float lampB = inside(vec2(a.x, p.y), vec4(W * 0.52, W * 0.83, y0 + 0.03, y1 + 0.05)) * tail, plate = inside(vec2(a.x, p.y), vec4(-1.0, 0.25, y0 + 0.02, y0 + 0.13)) * tail;
        if (grille > 0.0) { b = mix(b, vec3(0.012) + 0.05 * smoothstep(0.3, 0.7, abs(fract(p.y * 34.0) - 0.5) * 2.0), grille); coat *= 1.0 - grille; }
        if (plate > 0.0) { float t = step(0.35, hash3(ivec3(int(floor(a.x * 42.0)), 3, int(vPaint.r * 200.0)))) * inside(vec2(a.x, p.y), vec4(-1.0, 0.2, y0 + 0.045, y0 + 0.105)); b = mix(b, mix(vec3(0.75), vec3(0.03), t * 0.9), plate); coat *= 1.0 - plate * 0.7; }
        if (lampF > 0.0) {
            vec2 q = vec2((a.x - W * 0.65) / (W * 0.15), (p.y - (y0 + y1) * 0.5) / 0.0675);
            b = mix(b, mix(vec3(0.62), vec3(0.20), smoothstep(0.45, 0.85, length(q * vec2(1.0, 0.8)))) * (0.75 + 0.25 * sin(a.x * 260.0)), lampF);
            glow += vec3(1.0, 0.86, 0.62) * lampF * exp(-dot(q, q) * 1.6) * smoothstep(0.2, 0.5, uNight) * 2.4;
            coat = max(coat, lampF);
        }
        if (lampB > 0.0) {
            float o = step(W * 0.735, a.x);
            b = mix(b, mix(vec3(0.42, 0.010, 0.008), vec3(0.55, 0.16, 0.01), o) * (0.8 + 0.2 * sin(p.y * 330.0)), lampB);
            glow += vec3(1.0, 0.03, 0.02) * lampB * (1.0 - o) * smoothstep(0.2, 0.5, uNight) * 0.9;
        }
        ao *= 1.0 - 0.5 * smoothstep(arch + 0.16, arch, wd) * step(uSize.y * 0.55, a.x);
    } else if (vPart == 1.0) {
        float t = (p.y - uSize.z) / (uSize.w - uSize.z), corner = min(abs(ln.x), abs(ln.z)) / max(max(abs(ln.x), abs(ln.z)), 1e-3);
        float roof = max(smoothstep(0.83, 0.85, t), top), foot = 1.0 - smoothstep(0.075, 0.095, t);
        float post = smoothstep(0.22, 0.26, corner);
        float mid = kind == 2.0 || kind == 4.0 ? uCab.y - 1.32 : (uCab.x + uCab.y) * 0.5 + 0.10;
        post = max(post, line(p.z - mid + 0.10 * t, 0.036) * side);
        if (kind == 4.0) post = max(post, side * step(p.z, mid));                // a van's hold: steel, no panes
        if (kind == 4.0 && p.z < 0.0) post = max(post, 1.0 - inside(vec2(a.x, t), vec4(0.06, 0.62, 0.36, 0.76)));
        float steel = max(roof, max(post, foot));
        float rubber = (1.0 - steel) * max(1.0 - smoothstep(0.095, 0.13, t), max(smoothstep(0.80, 0.83, t), smoothstep(0.15, 0.2, corner)));
        float gutter = line(t - 0.865, 0.012) * (1.0 - top);
        if (steel > 0.5) {
            b *= 1.0;
            b = mix(b, vec3(0.012), gutter);
            coat = 1.0 - gutter;
            ao = 1.0;
        } else {
            // a pane: the dark of the cabin, the backs of the seats in it, and over it the street
            vec3 e = normalize(uEye - vWorld);
            float nv = max(dot(n, v), 0.02), f = 0.055 + 0.945 * pow(1.0 - nv, 5.0);
            float seat = smoothstep(0.55, 0.42, t) * (0.6 + 0.4 * sin(p.x * 7.0 + 1.6));
            c = (vec3(0.018, 0.022, 0.024) + vec3(0.020, 0.017, 0.015) * seat) * around(n) * 1.6;
            c = c * (1.0 - f) + mirrored(reflect(-v, n), 0.8) * f * 1.15;
            c += uSunLux * sun * pow(max(dot(n, normalize(uSun + v)), 0.0), 1100.0) * 16.0;
            c = mix(c, vec3(0.012) * around(n), rubber);
            outColor = vec4(airTo(c + vec3(0.02) * lamps(vWorld, n, v, 1.0), vWorld), far);
            return;
        }
    } else if (vPart == 2.0) {
        float q = wd / uMore.y, g = atan(p.y - uMore.y, a.z - uMore.x);
        if (q > 0.685 || abs(ln.x) < 0.25 && q > 0.66) {
            b = vec3(0.016) * (0.85 + 0.3 * step(0.5, fract(g * 11.0)) * step(0.95, q));
            r = 0.85;
        } else {
            float spoke = smoothstep(0.30, 0.42, abs(fract(g * 5.0 / 6.2831853 + 0.25) - 0.5) + 0.10 * q);
            float hole = spoke * smoothstep(0.24, 0.28, q) * smoothstep(0.60, 0.56, q);
            b = mix(vec3(0.50, 0.50, 0.49), vec3(0.015), hole);
            f0 = mix(vec3(0.45), vec3(0.03), hole);
            r = 0.34;
            ao *= 0.75;
        }
        ao *= 0.7;
    } else if (vPart == 3.0) {
        b = vec3(0.008);
        r = 0.95;
        ao = 0.25;
        sun *= 0.0;
    } else {
        bool chrome = kind == 0.0 || kind == 3.0;
        b = chrome ? vec3(0.40) : vec3(0.028);
        f0 = chrome ? vec3(0.45) : vec3(0.04);
        r = chrome ? 0.24 : 0.55;
        float plate = inside(vec2(a.x, p.y), vec4(-1.0, 0.25, 0.355, 0.465)) * step(0.0, p.z) * step(0.6, ln.z);
        if (plate > 0.0) {
            float t = step(0.35, hash3(ivec3(int(floor(a.x * 42.0)), 3, int(vPaint.r * 200.0)))) * inside(vec2(a.x, p.y), vec4(-1.0, 0.2, 0.38, 0.44));
            b = mix(b, mix(vec3(0.75), vec3(0.03), t * 0.9), plate);
            f0 = vec3(0.04);
            r = 0.5;
        }
        b = mix(b, vec3(0.012), line(p.y - 0.41, 0.014) * (chrome ? 1.0 : 0.0));
    }
    c = shine(b, n, v, r, f0, ao, sun);
    if (coat > 0.0) {
        float nv = max(dot(n, v), 0.02), f = (0.045 + 0.955 * pow(1.0 - nv, 5.0)) * coat;
        c = c * (1.0 - f) + mirrored(reflect(-v, n), 0.6) * f * (0.55 + 0.45 * ao);
        c += uSunLux * sun * coat * pow(max(dot(n, normalize(uSun + v)), 0.0), 700.0) * 9.0;
    }
    c += (b + 0.04 * coat) * lamps(vWorld, n, v, 0.6 * coat) + glow * uLamp;
    outColor = vec4(airTo(c, vWorld), far);
}
