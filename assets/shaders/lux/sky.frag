// The sky, painted once for each weather onto a picture of all the ways one can look: the sun's
// light scattered in the air, clouds with the light going through them, the sea's haze below.
in vec2 vUv;
uniform vec3 uSun;
uniform float uCover;        // how much of it the clouds take, 0 to 1
uniform float uStorm;
uniform float uSeed;
uniform float uHand;          // how far the sky is the one the hour was given by hand: the dusk's, the night's
uniform vec3 uTop, uHorizon, uGlowing;
out vec4 o;

const float RE = 6371e3, RA = 6451e3;
const vec3 BR = vec3(5.8e-6, 13.0e-6, 31.0e-6);
const float BM = 7e-6;
const vec3 BO = vec3(2.0e-6, 5.6e-6, 0.26e-6);   // what the air's ozone takes, as if thinning like the rest

float exitAt(vec3 p, vec3 d, float r) {
    float b = dot(p, d), c = dot(p, p) - r * r;
    return -b + sqrt(max(b * b - c, 0.0));
}
vec3 through(vec3 p, vec3 d) {
    float l = exitAt(p, d, RA) / 6.0;
    vec2 s = vec2(0.0);
    for (int i = 0; i < 6; i++) {
        float h = length(p + d * l * (float(i) + 0.5)) - RE;
        s += exp(-max(h, 0.0) / vec2(8000.0, 1300.0)) * l;
    }
    return exp(-((BR + BO) * s.x + BM * 1.1 * s.y));
}
vec3 air(vec3 d, out vec3 tr) {
    vec3 p = vec3(0.0, RE + 30.0, 0.0);
    float l = exitAt(p, d, RA), far = 0.0;
    float mu = dot(d, uSun);
    float pr = 3.0 / (16.0 * PI) * (1.0 + mu * mu), g = 0.78;
    float pm = 3.0 / (8.0 * PI) * ((1.0 - g * g) * (1.0 + mu * mu)) / ((2.0 + g * g) * pow(1.0 + g * g - 2.0 * g * mu, 1.5));
    vec3 sr = vec3(0.0), sm = vec3(0.0);
    vec2 s = vec2(0.0);
    const int N = 20;
    float was = 0.0;
    for (int i = 0; i < N; i++) {
        float t = float(i + 1) / float(N);
        float to = l * t * t, dt = to - was;
        vec3 q = p + d * (was + dt * 0.5);
        was = to;
        vec2 den = exp(-max(length(q) - RE, 0.0) / vec2(8000.0, 1300.0)) * dt;
        s += den;
        vec3 a = exp(-((BR + BO) * s.x + BM * 1.1 * s.y)) * through(q, uSun);
        sr += a * den.x;
        sm += a * den.y;
    }
    tr = exp(-((BR + BO) * s.x + BM * 1.1 * s.y));
    // a little of what is scattered again and again
    return 20.0 * (sr * BR * (pr + 0.018) + sm * BM * (pm + 0.01));
}

float fbm(vec3 p, int n) {
    float v = 0.0, a = 0.5;
    for (int i = 0; i < n; i++) {
        v += a * vnoise(p);
        p = mat3(0.0, 1.6, 1.2, -1.6, 0.72, -0.96, -1.2, -0.96, 1.28) * p + 1.7;
        a *= 0.5;
    }
    return v;
}
const float LOW = 1100.0;
float high() { return mix(2700.0, 3200.0, uStorm); }
float cloud(vec3 p, int n) {
    float h = (p.y - LOW) / (high() - LOW);
    if (h < 0.0 || h > 1.0) return 0.0;
    vec3 q = p / 2300.0 + uSeed;
    float base = fbm(q * vec3(1.0, 1.7, 1.0), n);
    float field = fbm(vec3(q.x * 0.22, 3.1, q.z * 0.22), 3);
    float want = mix(0.80, 0.36, uCover) - (field - 0.45) * 0.55;
    float shape = smoothstep(0.0, 0.12, h) * smoothstep(1.0, 0.35, h);
    float d = base * 1.16 - want - (1.0 - shape) * 0.26;
    if (n > 3 && d > -0.06 && d < 0.22) d -= (fbm(q * 7.3 + 5.0, 3) - 0.40) * 0.20;
    return clamp(d * 6.0, 0.0, 1.0);
}
float hg(float mu, float g) { return (1.0 - g * g) / (4.0 * PI * pow(1.0 + g * g - 2.0 * g * mu, 1.5)); }

void main() {
    vec3 d = skyDir(vUv);
    vec3 up = normalize(vec3(d.x, max(d.y, 0.004), d.z)), tr;
    vec3 c = air(up, tr);
    vec3 sun = 20.0 * through(vec3(0.0, RE + 1500.0, 0.0), uSun);
    vec3 zen, t2;
    zen = air(normalize(vec3(uSun.x * 0.2, 1.0, uSun.z * 0.2)), t2);
    float mu = dot(up, uSun);
    if (uHand > 0.0) {
        float side = max(dot(normalize(vec2(up.x, up.z)), normalize(uSun.xz)), 0.0) * step(0.3, uGlowing.r - uGlowing.b + 0.3);
        vec3 h = mix(uHorizon, uTop, pow(up.y, 0.42));
        h = mix(h, uGlowing * 1.5, exp(-up.y * 7.0) * (0.25 + 0.75 * side * side));
        c = mix(c, h, uHand);
        zen = mix(zen, uTop * mix(0.9, 1.6, smoothstep(0.1, 0.4, uGlowing.r)), uHand);
        sun = mix(sun, uGlowing * mix(1.1, 2.6, smoothstep(0.1, 0.4, uGlowing.r)), uHand);
        tr = mix(tr, vec3(1.0), uHand);
    }

    // under a storm the open sky is hidden by a sheet of grey
    float clear = 1.0 - uStorm;
    vec3 grey = (zen * 0.55 + sun * 0.018) * vec3(0.92, 0.98, 1.06);
    c = mix(c, mix(grey * 1.15, c * 0.5 + grey, exp(-up.y * 9.0) * 0.9), uStorm * 0.93);

    // high thin cloud, combed by the wind
    if (up.y > 0.01) {
        vec2 q = up.xz / (up.y + 0.09) * 1.5;
        q = mat2(0.8, 0.6, -0.6, 0.8) * q;
        float w = fbm(vec3(q * vec2(0.9, 3.8) + fbm(vec3(q * 1.3, 4.0), 3) * 1.6, uSeed), 6);
        float a = smoothstep(0.47, 0.82, w) * 0.55 * smoothstep(0.01, 0.16, up.y) * (1.0 - uStorm);
        vec3 lit = sun * (0.045 + 0.30 * hg(mu, 0.72)) + zen * 0.9;
        c = mix(c, lit * mix(vec3(1.0), tr, 0.6), a);
        clear *= 1.0 - 0.8 * a;
    }

    // the great clouds: the way through them walked in steps
    if (up.y > 0.012) {
        float t0 = LOW / up.y, t1 = min(high() / up.y, t0 + 16000.0);
        const int N = 56;
        float dt = (t1 - t0) / float(N), t = t0 + dt * hash2(ivec2(gl_FragCoord.xy));
        float left = 1.0;
        vec3 got = vec3(0.0);
        float ph = min(mix(hg(mu, 0.70), hg(mu, -0.12), 0.5), 0.34) + 0.02, reach = 0.0;
        for (int i = 0; i < N && left > 0.02; i++) {
            vec3 p = up * t;
            float den = cloud(p, 5);
            if (den > 0.01) {
                float shade = 0.0, ls = 90.0;
                vec3 q = p;
                for (int k = 0; k < 5; k++) {
                    q += uSun * ls;
                    shade += cloud(q, 3) * ls;
                    ls *= 1.75;
                }
                float ex = mix(0.0042, 0.0055, uStorm);
                float lit = exp(-shade * ex) + 0.28 * exp(-shade * ex * 0.22) + 0.03;
                float h = (p.y - LOW) / (high() - LOW);
                vec3 amb = zen * (0.55 + 0.95 * h) + sun * 0.010;
                vec3 col = sun * ph * lit * 1.5 * (1.0 - 0.75 * uStorm) + amb * mix(1.0, 0.62, uStorm);
                float a = 1.0 - exp(-den * ex * dt);
                got += left * a * col;
                reach += left * a * t;
                left *= 1.0 - a;
            }
            t += dt;
        }
        // far off, they go into the air's own colour
        float fade = exp(-(reach / max(1.0 - left, 1e-3)) / 26000.0);
        fade *= smoothstep(0.012, 0.05, up.y);
        c = mix(c, got + c * left, fade);
        clear *= mix(1.0, left * left, fade);
    }
    // below the horizon: the haze at it, darkening down to the ground's own light thrown back
    if (d.y < 0.0) {
        vec3 floor2 = (zen * 0.5 + sun * max(uSun.y, 0.0) * 0.10) * vec3(0.55, 0.52, 0.45);
        c = mix(c, floor2, smoothstep(0.0, 0.35, -d.y));
    }
    o = vec4(min(c, vec3(40.0)), clear);
}
