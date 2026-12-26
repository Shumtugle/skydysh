// The true light: what every surface out of doors is lit by, the same for the boxes, the balls
// and the people. All of it in plain amounts of light; the last pass brings it to the screen.
uniform sampler2D uSky;                  // all the sky on one picture; its smaller sizes, softer
uniform float uSkyLod;
uniform vec3 uSunLux;
uniform float uLamp;                     // how much light a lamp is, to an eye used to the hour
uniform mediump sampler2DArray uStuff;   // painted stuffs: colour, how rough
uniform mediump sampler2DArray uRelief;  // how they lean, how sunk, how high
uniform sampler2D uRipple;

vec3 lin(vec3 c) { return c * (c * (c * 0.305306 + 0.682171) + 0.012522); }
vec3 skyAt(vec3 d, float lod) { return textureLod(uSky, skyUv(d), lod).rgb; }

float sunAt(vec4 lp) {
    vec3 p = lp.xyz * 0.5 + 0.5;
    if (p.x < 0.0 || p.x > 1.0 || p.y < 0.0 || p.y > 1.0 || p.z > 1.0) return 1.0;
    p.z -= 0.0012;
    float s = 0.0;
    for (int i = 0; i < 8; i++) {
        float a = float(i) * 2.39996, q = sqrt((float(i) + 0.5) / 8.0) * 1.7;
        s += texture(uShadow, vec3(p.xy + vec2(cos(a), sin(a)) * q * uShadowTexel, p.z));
    }
    // out at the map's edge, no shadow rather than a hard end to it
    vec2 e = min(p.xy, 1.0 - p.xy);
    return mix(1.0, s * 0.125, smoothstep(0.0, 0.06, min(e.x, e.y)));
}
float ggx(float nh, float a) {
    float a2 = a * a, d = nh * nh * (a2 - 1.0) + 1.0;
    return a2 / (3.14159 * d * d);
}
/** The light from all over the sky on a face; by night the town's own glow in it, which has no side. */
vec3 around(vec3 n) {
    vec3 c = skyAt(normalize(n * vec3(1.0, 0.8, 1.0) + vec3(0.0, 0.25, 0.0)), uSkyLod - 2.0);
    float dusk = smoothstep(0.1, 0.45, uNight);
    return mix(c, vec3(dot(c, vec3(0.3, 0.6, 0.1))), 0.45 * dusk) * (1.0 + 2.2 * dusk * (1.0 - smoothstep(0.5, 0.9, uNight)) + 0.5 * dusk) + mix(vec3(0.135, 0.112, 0.098), vec3(0.060, 0.045, 0.033), smoothstep(0.5, 0.9, uNight)) * dusk;
}

/** The light a face gives back: base its colour, r how rough, f0 its shine head on, ao how open it is. */
vec3 shine(vec3 base, vec3 n, vec3 v, float r, vec3 f0, float ao, float sun) {
    float nl = max(dot(n, uSun), 0.0), nv = max(dot(n, v), 0.02);
    vec3 h = normalize(uSun + v);
    float nh = max(dot(n, h), 0.0), vh = max(dot(v, h), 0.0), a = max(r * r, 0.015);
    vec3 f = f0 + (1.0 - f0) * pow(1.0 - vh, 5.0);
    float k = (r + 1.0) * (r + 1.0) * 0.125;
    float g = 0.25 / ((nl * (1.0 - k) + k) * (nv * (1.0 - k) + k));
    vec3 direct = (base + min(f * ggx(nh, a) * g * 3.14159, vec3(30.0))) * nl * sun * uSunLux;
    vec3 fe = f0 + (max(vec3(1.0 - r), f0) - f0) * pow(1.0 - nv, 5.0);
    vec3 rd = reflect(-v, n);
    float hor = clamp(1.0 + rd.y * 1.4, 0.0, 1.0);
    vec3 env = skyAt(rd, r * (uSkyLod - 2.5)) * mix(0.35, 1.0, hor * hor);
    return direct + base * around(n) * ao + env * fe * ao * (1.0 - 0.55 * r) * (0.25 + 0.75 * max(sun, 1.0 - r));
}
/** A leaf: lit through as well as on it. */
vec3 leafy(vec3 base, vec3 n, vec3 v, float ao, float sun) {
    float front = clamp(dot(n, uSun) * 0.6 + 0.4, 0.0, 1.0), glow = pow(max(dot(-v, uSun), 0.0), 4.0);
    vec3 c = base * (uSunLux * sun * front + around(normalize(n * 0.7 + vec3(0.0, 0.6, 0.0))) * ao);
    return c + base * vec3(1.25, 1.2, 0.45) * uSunLux * sun * (0.18 + 0.8 * glow) * (0.4 + 0.6 * ao);
}
/** The air between: as thick as the game's own haze, so what comes into being far off does so unseen; its colour the sky's there. */
vec3 airTo(vec3 c, vec3 p) {
    vec3 d = p - uEye;
    float l = length(d);
    d /= l;
    float h = 1.0 - exp(-max(l - uFogStart, 0.0) / uFogScale * 0.8 - l * 0.0007);
    h *= (1.0 - 0.72 * smoothstep(25.0, 140.0, p.y)) * (1.0 - 0.35 * smoothstep(0.1, 0.45, uNight));
    vec3 s = skyAt(normalize(vec3(d.x, max(d.y, 0.0) * 0.5 + 0.025, d.z)), 3.0), own = lin(uFog);
    // the haze's colour the sky's, leaning to the one the hour was given by hand
    return mix(c, mix(s, own * dot(s, vec3(0.3, 0.6, 0.1)) / max(dot(own, vec3(0.3, 0.6, 0.1)), 0.01), 0.55), h);
}
vec3 leaned(vec3 n, vec3 t, vec3 b, vec2 xy) { return normalize(n * sqrt(max(1.0 - dot(xy, xy), 0.05)) + t * xy.x + b * xy.y); }

// the lamps, the signs and the neon nearest the eye: where, how strong; and their colours
uniform vec4 uLampAt[12];
uniform vec3 uLampHue[12];
uniform int uLamps;
/** What the lamps throw on a face. */
vec3 lamps(vec3 p, vec3 n, vec3 v, float gloss) {
    vec3 sum = vec3(0.0);
    for (int i = 0; i < uLamps; i++) {
        vec3 d = uLampAt[i].xyz - p;
        float r2 = dot(d, d), w = max(1.0 - r2 / 196.0, 0.0);
        if (w <= 0.0) continue;
        d *= inversesqrt(r2 + 1e-4);
        float face = max(dot(n, d) * 0.85 + 0.15, 0.0), shine = gloss * pow(max(dot(n, normalize(d + v)), 0.0), 24.0) * 1.2;
        sum += uLampHue[i] * uLampAt[i].w * w * w * (face + shine) / (r2 + 2.6);
    }
    return sum * uLamp;
}

float foamWeb(vec2 q) {
    return texture(uStuff, vec3(q / 5.0, 10.0)).r * 0.6 + texture(uStuff, vec3(mat2(0.8, 0.6, -0.6, 0.8) * q / 1.9 + uTime * 0.006, 10.0)).r * 0.4;
}
/** Water, its top flat: out how far from the shore it is (meters; far off, 99), deep how deep. */
vec3 water(vec3 p, vec3 v, float off, float deep, float sun) {
    float far = distance(p, uEye);
    vec2 q = p.xz;
    float calm = mix(0.35, 1.0, smoothstep(0.1, 2.0, deep)), gust = 0.55 + 0.7 * vnoise(vec3(q * 0.03, uTime * 0.05));
    vec4 r1 = texture(uRipple, q / 17.0), r2 = texture(uRipple, mat2(0.8, 0.6, -0.6, 0.8) * q / 5.3 + 0.3), r3 = texture(uRipple, mat2(0.6, -0.8, 0.8, 0.6) * q / 61.0);
    vec2 lean = (r1.xy + mat2(0.8, -0.6, 0.6, 0.8) * r2.xy * 0.75 + mat2(0.6, 0.8, -0.8, 0.6) * r3.xy * 0.8) * gust * calm;
    vec3 n = normalize(vec3(-lean.x, 1.0, -lean.y));
    float nv = dot(n, v);
    if (nv < 0.02) { n = normalize(n + v * (0.02 - nv)); nv = 0.02; }
    float f = 0.02 + 0.98 * pow(1.0 - nv, 5.0);
    f *= smoothstep(0.0, 0.12, deep) * 0.85 + 0.15;
    vec3 rd = reflect(-v, n);
    rd.y = abs(rd.y) + 0.01;
    vec3 back = skyAt(normalize(rd), clamp(log2(1.0 + far * 0.012), 0.0, 3.5));
    vec3 way = refract(-v, n, 0.75), dim = vec3(0.52, 0.105, 0.085), amb = around(vec3(0.0, 1.0, 0.0));
    float path = deep / max(-way.y, 0.25);
    vec2 on = q + way.xz * path;
    vec3 sand = lin(texture(uStuff, vec3(on / 2.4, 0.0)).rgb) * vec3(0.52, 0.47, 0.40);
    float c1 = texture(uRipple, on / 6.1 + 0.2).z, c2 = texture(uRipple, on.yx / 4.3).z;
    float dance = pow(clamp(1.0 - abs(c1 + c2) * 12.0, 0.0, 1.0), 3.0) * smoothstep(0.1, 0.8, deep) * exp(-deep * 0.25);
    vec3 sc = exp(-dim * (path + deep)), body = vec3(0.012, 0.10, 0.11) * (amb * 1.1 + uSunLux * max(uSun.y, 0.05) * 0.35);
    vec3 below = sand * (amb + uSunLux * sun * max(uSun.y, 0.12) * (0.8 + 2.6 * dance)) * sc + body * (1.0 - sc);
    below += vec3(0.02, 0.16, 0.13) * uSunLux * sun * (0.02 + 0.10 * pow(max(dot(-v, uSun), 0.0), 3.0)) * smoothstep(0.2, 1.5, deep);
    vec3 c = below * (1.0 - f) + back * f;
    vec3 h = normalize(uSun + v);
    float gl = ggx(max(dot(n, h), 0.0), 0.06 + min(far * 0.0007, 0.12)) * (0.02 + 0.98 * pow(1.0 - max(dot(v, h), 0.0), 5.0)) * 0.25 / max(nv, 0.12);
    c += uSunLux * min(gl * 3.0, 55.0) * sun * calm;
    if (off < 40.0) {
        // the waves coming in: a line of foam, its lace left behind it, the edge running up the sand
        float ph = off / 8.5 + uTime * 0.135 + 0.9 * vnoise(vec3(q * 0.05, 1.0)) + 0.2 * vnoise(vec3(q * 0.21, 2.0)), t = fract(ph);
        float tall = (0.45 + 0.75 * hash3(ivec3(int(floor(ph)), 7, 3))) * exp(-max(off - 5.0, 0.0) / 11.0);
        float white = smoothstep(0.0, 0.05, t) * exp(-t * 4.2) * smoothstep(0.10, 0.42, tall) * 1.1;
        white = max(white, smoothstep(6.0, 0.0, off) * (0.28 + 0.4 * exp(-t * 2.0)));
        float web = foamWeb(q + lean * 0.4), foam = clamp(smoothstep(1.0 - white, 1.42 - white, web) * smoothstep(0.0, 0.12, white), 0.0, 1.0) * 0.94;
        c = mix(c, vec3(0.86, 0.90, 0.91) * (amb * 0.95 + uSunLux * sun * (0.2 + 0.7 * max(uSun.y, 0.0))) * (0.72 + 0.4 * web), foam);
    }
    return c;
}
