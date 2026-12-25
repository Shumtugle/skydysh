#version 300 es
// The faces of the boxes: each material its own worked surface (plaster, asphalt, stone, wood,
// tiles, painted metal), a little worn; lit by a low warm sun and the open sky, the sun's shadows
// soft at their edges; far things go into the sea haze. The alpha carries what the face belongs
// to (its colour, its material, which way it faces).
// A material may carry a number of its own in its fraction (a house's seed, a flag).
precision highp float;
precision highp int;
precision highp sampler2DShadow;

in vec3 vWorld;
in vec3 vLocal;
in vec3 vNormal;
in vec3 vColor;
in vec4 vLightPos;
flat in vec3 vHalf;
flat in vec3 vFace;
flat in float vMaterial;

uniform sampler2DShadow uShadow;
uniform float uShadowTexel;
uniform vec3 uSun;
uniform vec3 uSunColor;
uniform vec3 uAmbSky;
uniform vec3 uAmbGround;
uniform vec3 uEye;
uniform vec3 uFog;
uniform float uFogStart;
uniform float uFogScale;
uniform float uTime;          // seconds, for what moves on its own
uniform float uNight;         // how far into the night: windows lit
uniform float uClear;         // the see-through pass: only clear plastic is drawn, over what is there
uniform vec4 uSpot;           // the one light left in the dark: where, and how far it reaches
uniform float uDark;          // how far the rest has gone into the dark (0, not at all)
uniform vec4 uBeam;           // a torch's light: its way, and the cosine of half its cone (0: none, the light all round)
uniform vec4 uHold0;          // the dark held to a tunnel: the middle of its mouth, its floor there; how long (0: the dark everywhere)
uniform vec4 uHold1;          // the tunnel's way in (x, z), half its width, how far its floor rises over its length
uniform sampler2D uCars;      // the cars' painted skins, side by side (see DrawList.skin)
uniform vec4 uCarMap[42];     // for each of the seven skins and its five views, where it lies; then each one's own paint
uniform vec4 uFire;           // something burning: where, and how bright its light on what is near (0, none)
uniform vec4 uHall;           // a hall lit from within: its middle (x, z), radius (0: none), ceiling

out vec4 outColor;

const float PLAIN = 0.0, GRAIN = 1.0, STONE = 2.0, ASPHALT = 3.0, WOOD = 4.0, PAVING = 5.0, PAINT = 6.0, GOLD = 7.0;
const float FACADE = 8.0, FROND = 9.0, TRUNK = 10.0, ROAD = 11.0, GLASS = 12.0, GLOW = 13.0, SEA = 14.0, RAIL = 15.0;
const float PROMENADE = 16.0, AWNING = 17.0, SQUARE = 18.0, LANE = 19.0;
const float POLISHED = 20.0, RUBBER = 21.0, LEAVES = 22.0, GRASS = 23.0, GRAVEL = 24.0, MATTE = 26.0, CLEAR = 27.0;
const float ROD = 28.0, HEAD = 29.0, FIRE = 30.0, TILES = 31.0, CAR = 32.0, TYRE = 25.0, DIRT = 33.0, OLD_FRONT = 34.0, CANVAS = 35.0;

const vec3 INK = vec3(0.137, 0.165, 0.290);

float hash(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.x + p.y) * p.z);
}

// smooth value noise, and a few octaves of it
float vnoise(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash(i), b = hash(i + vec3(1.0, 0.0, 0.0)), c = hash(i + vec3(0.0, 1.0, 0.0)), d = hash(i + vec3(1.0, 1.0, 0.0));
    float e = hash(i + vec3(0.0, 0.0, 1.0)), g = hash(i + vec3(1.0, 0.0, 1.0)), h = hash(i + vec3(0.0, 1.0, 1.0)), k = hash(i + vec3(1.0));
    return mix(mix(mix(a, b, f.x), mix(c, d, f.x), f.y), mix(mix(e, g, f.x), mix(h, k, f.x), f.y), f.z);
}

float fbm(vec3 p) {
    return vnoise(p) * 0.55 + vnoise(p * 2.03 + 7.1) * 0.3 + vnoise(p * 4.1 + 3.3) * 0.15;
}

// the integer hash the world uses too, so both agree on which window is shut
int nz(int a, int b, int seed) {
    uint h = uint(a) * 374761393u + uint(b) * 668265263u + uint(seed) * 1442695041u;
    h = (h ^ (h >> 13u)) * 1274126177u;
    return int((h ^ (h >> 16u)) & 255u);
}

vec3 rgb(int c) {
    return vec3(float((c >> 16) & 255), float((c >> 8) & 255), float(c & 255)) / 255.0;
}

// what a face belongs to, as a number for the alpha: never 0, which is the sky
float ident(vec3 col, float mat, vec3 face) {
    // (the colour comes in interpolated, so a hair's difference across a face is rounded away first)
    vec3 c = floor(col * 255.0 + 0.5);
    float h = hash(c + vec3(mat * 7.31, mat * 3.17, mat * 1.93) + floor(face + 0.5) * 41.7);
    return (1.0 + floor(h * 254.0)) / 255.0;
}

// how much of the sun reaches a point, seen from the sun as lp
float shadowAt(vec4 lp) {
    vec3 p = lp.xyz * 0.5 + 0.5;
    if (p.x < 0.0 || p.x > 1.0 || p.y < 0.0 || p.y > 1.0 || p.z > 1.0) return 1.0;
    p.z -= 0.0012;
    float s = 0.0;
    s += texture(uShadow, vec3(p.xy + vec2(-0.5, -0.5) * uShadowTexel, p.z));
    s += texture(uShadow, vec3(p.xy + vec2(0.5, -0.5) * uShadowTexel, p.z));
    s += texture(uShadow, vec3(p.xy + vec2(-0.5, 0.5) * uShadowTexel, p.z));
    s += texture(uShadow, vec3(p.xy + vec2(0.5, 0.5) * uShadowTexel, p.z));
    return s * 0.25;
}

// the light on a face: the open sky from above, the warm ground from below, the low sun where
// it reaches; a little light wraps round past the edge of the lit side
vec3 toon(vec3 base, vec3 n, float light) {
    float up = n.y * 0.5 + 0.5;
    vec3 amb = mix(vec3(0.46, 0.38, 0.34) + uAmbGround * 0.25, vec3(0.38, 0.45, 0.52) + uAmbSky * 0.33, up);
    vec3 sun = (vec3(0.5, 0.41, 0.29) + uSunColor * 0.36) * light;
    return base * (amb + sun);
}

/** In the dark, only what the light left on falls on keeps its light. */
vec3 darken(vec3 c, vec3 world) {
    if (uDark <= 0.0) return c;
    float dark = uDark;
    if (uHold0.w > 0.0) {
        // only in the tunnel: out past its walls, its roof or its mouths, the day as it is; the
        // dark coming on over the first few meters in from each mouth
        vec2 p = world.xz - uHold0.xz;
        float s = dot(p, uHold1.xy), across = p.x * uHold1.y - p.y * uHold1.x;
        float floorY = uHold0.y + uHold1.w * clamp(s / uHold0.w, 0.0, 1.0);
        if (abs(across) > uHold1.z + 0.7 || world.y > floorY + 6.0 || world.y < floorY - 1.0) return c;
        dark *= smoothstep(-0.5, 6.0, s) * smoothstep(-0.5, 6.0, uHold0.w - s);
        if (dark <= 0.0) return c;
    }
    vec3 v = world - uSpot.xyz;
    float dist = length(v);
    float lit = 1.0 - smoothstep(0.55, 1.0, dist / max(uSpot.w, 1e-3));
    if (uBeam.w > 0.0) {
        // a torch: a cone of light along its way, softer at its rim; a little light round the hand that holds it
        float k = dot(v, uBeam.xyz) / max(dist, 1e-3);
        float cone = smoothstep(uBeam.w, uBeam.w + (1.0 - uBeam.w) * 0.45, k);
        lit = max(lit * cone * 1.25, 0.6 * (1.0 - smoothstep(0.6, 4.2, dist)));
    }
    return c * mix(1.0, lit * 1.15, dark);
}

vec3 haze(vec3 c, vec3 world) {
    float dist = length(world - uEye);
    float h = 1.0 - exp(-max(dist - uFogStart, 0.0) / uFogScale);
    // the haze lies low: what stands high over it (a mountain's top) shows through from far off
    h *= 1.0 - 0.72 * smoothstep(25.0, 140.0, world.y);
    return mix(c, uFog, h);
}

// a frond: leaflets slanting from a spine toward the tip, gaps between them (as in shadow.frag)
bool frondHole(vec3 l, vec3 hf) {
    float across = (l.z / hf.z + 1.0) * 0.5;
    if (across < 0.1) return false;
    if (across > 0.96) return true;
    return across > 0.5 && fract((l.x - (l.z + hf.z) * 0.8) / 0.16) > 0.62 - (across - 0.5) * 0.5;
}

// a railing: a rail along the top and the bottom, bars between (as in shadow.frag)
bool railHole(vec3 l, vec3 hf) {
    float v = l.y + hf.y;
    if (v < 0.05 || v > 2.0 * hf.y - 0.06) return false;
    float a = hf.x > hf.z ? l.x : l.z;
    return fract(a / 0.13) > 0.3;
}

/**
 * A street front in a seaside quarter at (u along the wall, v up), meters: a stone base with
 * shops at street level, above them tall windows in pale frames with shutters beside them, here
 * and there a balcony rail under one, floor after floor, a band of moulding at every floor; the
 * plaster blotched and weathered, darker toward the street and streaked under the sills. glass
 * is set where the pane is (2 when lit at night). An old front (old) is a house by the river in
 * an old town: its shutters olive, faded, an iron rail under most of its windows.
 */
vec3 facade(float u, float v, vec3 base, int seed, bool old, out float glass) {
    glass = 0.0;
    const float fh = 3.3, bw = 2.9;
    int storey = int(floor(v / fh));
    float fv = v - float(storey) * fh;
    int bay = int(floor(u / bw));
    float fu = u - float(bay) * bw;
    int h = nz(bay, storey, seed);
    vec3 sp = vec3(u, v, float(seed));
    // the plaster: blotched, sun-faded, grimier near the street
    float blot = fbm(sp * vec3(0.55, 0.55, 1.0));
    vec3 wall = base * (0.9 + blot * 0.2);
    wall *= 1.0 - 0.18 * (1.0 - smoothstep(0.0, 2.2, v));
    vec3 frame = vec3(0.93, 0.9, 0.84), sill = vec3(0.86, 0.82, 0.76);
    if (storey > 0 && fv < 0.1) return wall * 0.72;                     // the shadow under the moulding
    if (storey > 0 && fv < 0.26) return mix(base, vec3(0.95, 0.92, 0.86), 0.45) * (0.95 + blot * 0.08);
    if (storey == 0) {
        // the base: dressed stone, a darker course at the foot
        vec3 stone = mix(base, vec3(0.78, 0.74, 0.68), 0.55) * (0.88 + vnoise(sp * vec3(1.6, 3.0, 1.0)) * 0.16);
        if (fv < 0.35) stone *= 0.78;
        if (fu > 0.3 && fu < 2.6 && fv < 2.75) {
            if (fu < 0.42 || fu > 2.48 || fv > 2.62 || fv < 0.14) return vec3(0.25, 0.22, 0.2);
            glass = 1.0;
            if (uNight > 0.0 && float(nz(bay, 77, seed)) < 255.0 * 0.7 * uNight) glass = 2.0;
            // a striped blind half down over some of the shop windows
            if (nz(bay, 99, seed) > 150 && fv > 1.7) {
                vec3 st = mod(floor(fu * 3.0), 2.0) == 0.0 ? rgb(0xD9503A) : rgb(0xF3E9D6);
                return st * (fv > 2.5 ? 0.85 : 1.0);
            }
            float refl = smoothstep(0.0, 2.6, fv);
            return mix(rgb(0x1E2A36), rgb(0x5E8A96), refl * 0.7 + 0.1 * vnoise(vec3(fu * 3.0, fv * 0.5, 2.0)));
        }
        return stone;
    }
    bool closed = (h & 7) == 0;
    vec3 shutter = (h & 16) != 0 ? rgb(0x3E8C84) : (h & 32) != 0 ? rgb(0x5B86A0) : rgb(0xC9775E);
    if (old) shutter = (h & 16) != 0 ? rgb(0x66743A) : (h & 32) != 0 ? rgb(0x7A8648) : rgb(0x56632F);
    // a balcony rail across the bay under some windows (most of them, in an old front)
    bool rail = old ? (h & 3) != 0 : (h & 96) == 96;
    if (rail && fv > 0.3 && fv < 1.25 && fu > 0.55 && fu < 2.35) {
        if (fv > 1.15 || fv < 0.38 || fract(fu / 0.12) < 0.28) return vec3(0.17, 0.17, 0.18);
    }
    if (fv > 0.3 && fv < 0.4 && fu > 0.88 && fu < 2.02) return sill;               // the sill
    // a streak of grime run down from the sill
    if (fv < 0.3 && fu > 1.05 && fu < 1.85) wall *= 0.9 + 0.1 * smoothstep(0.0, 0.3, fv);
    if (fv > 0.36 && fv < 2.7) {
        if (fu > 0.95 && fu < 1.95) {
            if (fu < 1.04 || fu > 1.86 || fv < 0.45 || fv > 2.61) return frame;   // the frame
            if (closed) return shutter * (fract(fv / 0.12) < 0.2 ? 0.8 : 1.0);
            glass = 1.0;
            if (uNight > 0.0 && float(nz(bay, storey + 50, seed)) < 255.0 * 0.38 * uNight) glass = 2.0;
            if (abs(fu - 1.45) < 0.03 || abs(fv - 1.9) < 0.03) return frame;      // the bars of the window
            // the pane: the sky in it, brighter toward the top, a soft sheen across
            float s = fu - 1.04 + (2.61 - fv) * 0.6;
            vec3 pane = mix(rgb(0x26414C), rgb(0x8CB8C0), smoothstep(0.45, 2.6, fv) * 0.75);
            return pane + vec3(0.12) * (1.0 - smoothstep(0.0, 0.1, abs(s - 0.25)));
        }
        if ((fu > 0.62 && fu < 0.95) || (fu > 1.95 && fu < 2.28)) {
            if (closed) return wall;
            return shutter * (fract(fv / 0.12) < 0.2 ? 0.8 : 1.0) * (0.92 + blot * 0.1);   // open shutters, slatted
        }
    }
    return wall;
}

/**
 * A stretch of asphalt with its paint, in the stretch's own frame: across it (0 the middle,
 * half its width at the curbs) and along it; the middle dashes, the lines along the edges.
 */
vec3 road(float across, float along, float hw, vec3 base) {
    float ax = abs(across);
    vec2 w = vec2(along, across);
    // asphalt: grained, patched, darker in the two tracks of each lane
    float g = fbm(vec3(w * 0.35, 4.0));
    vec3 c = base * vec3(1.18, 1.12, 1.06) * (0.86 + g * 0.26);
    float track = exp(-pow((ax - hw * 0.37) / 0.45, 2.0)) + exp(-pow((ax - hw * 0.8) / 0.4, 2.0)) * 0.6;
    c *= 1.0 - 0.07 * track;
    if (vnoise(vec3(w * 0.08, 9.0)) > 0.72) c *= 0.9;
    float paint = 0.82 + 0.18 * vnoise(vec3(w * 2.0, 1.0));      // the paint worn thin in places
    if (ax < 0.09 && mod(along, 6.0) < 2.6) c = mix(c, rgb(0xEFE6D2), paint);
    if (ax > hw - 0.3 && ax < hw - 0.17) c = mix(c, rgb(0xE9DCC2), paint);
    else if (ax >= hw - 0.17) c = base * 0.82;
    return c;
}

/**
 * A car's skin, painted on its five flat views (from the left, the right, the front, the back,
 * above): the face looks it up in the view it faces. Where the skin is the car's paint, the
 * paint of this car is laid on in its place, as light or dark as the skin is there. A face
 * turned inward (an open cab's insides) or downward keeps the colour the box brought.
 */
vec3 carSkin(int kind) {
    vec3 packed = floor(vColor + 0.5);
    vec3 cm = floor(packed / 256.0);
    vec3 tone = (packed - cm * 256.0) / 255.0;
    vec3 mid = (cm - 400.0) * 0.01;
    vec3 p = mid + vLocal;
    vec3 n = vFace;
    if (n.y < -0.5) return tone * 0.35;
    if (n.y < 0.5 && dot(mid + n * vHalf, n) < 0.05) return tone * 0.8;
    int view = n.x < -0.5 ? 0 : n.x > 0.5 ? 1 : n.z > 0.5 ? 2 : n.z < -0.5 ? 3 : 4;
    vec2 st = view == 0 ? p.zy : view == 1 ? vec2(-p.z, p.y) : view == 2 ? p.xy : view == 3 ? vec2(-p.x, p.y) : p.xz;
    vec4 m = uCarMap[kind * 5 + view];
    vec4 t = texture(uCars, vec2(m.x * st.x + m.y, m.z * st.y + m.w));
    if (t.a < 0.9) return t.rgb;
    const vec3 L = vec3(0.3, 0.59, 0.11);
    return tone * clamp(dot(t.rgb, L) / max(dot(uCarMap[35 + kind].rgb, L), 0.05), 0.0, 2.4);
}

/** The warm light thrown by what burns on what is near it, falling off within some nine meters. */
vec3 fireLight(vec3 p, vec3 n) {
    if (uFire.w <= 0.0) return vec3(0.0);
    vec3 d = uFire.xyz - p;
    float r = length(d);
    float fall = max(0.0, 1.0 - r / 9.0);
    float face = 0.25 + 0.75 * max(dot(n, d / max(r, 1e-3)), 0.0);
    return vec3(1.0, 0.42, 0.1) * uFire.w * fall * fall * face;
}

/** The warm light of a hall's lamps on what is inside it and under its ceiling, the floor most. */
vec3 hallLight(vec3 p, vec3 n) {
    if (uHall.z <= 0.0 || p.y > uHall.w + 0.05) return vec3(0.0);
    vec2 d = p.xz - uHall.xy;
    if (dot(d, d) > uHall.z * uHall.z) return vec3(0.0);
    return vec3(1.0, 0.86, 0.64) * (0.2 + 0.16 * max(n.y, 0.0));
}

/** Heat as colour: black-red crust, red, orange, gold, white. */
vec3 heat(float h) {
    h = clamp(h, 0.0, 1.0);
    vec3 c0 = vec3(0.24, 0.02, 0.01), c1 = vec3(0.82, 0.08, 0.02), c2 = vec3(1.0, 0.36, 0.03),
         c3 = vec3(1.0, 0.66, 0.06), c4 = vec3(1.0, 0.9, 0.5);
    if (h < 0.3) return mix(c0, c1, h / 0.3);
    if (h < 0.55) return mix(c1, c2, (h - 0.3) / 0.25);
    if (h < 0.8) return mix(c2, c3, (h - 0.55) / 0.25);
    return mix(c3, c4, (h - 0.8) / 0.2);
}

#ifdef SPHERE
flat in vec3 vCenter;
flat in vec3 vTurn0, vTurn1, vTurn2;          // the ball's turn, column after column
uniform mat4 uViewProj;
uniform mat4 uLight;

// a water bottle's outline, in its own frame squeezed to -1..1 every way
float bottleR(float y) {
    if (y < -0.92) return 0.9 + (y + 1.0) * 1.25;
    if (y < 0.42) return 1.0;
    if (y < 0.74) return mix(1.0, 0.38, (y - 0.42) / 0.32);
    return 0.38;
}

bool inBottle(vec3 p) {
    return p.y > -1.0 && p.y < 0.86 && length(p.xz) < bottleR(p.y);
}

/** Clear plastic: only the bottle's near skin, pale blue, whiter at the rims, laid over what is behind. */
void clearShell() {
    vec3 hs = vHalf;
    mat3 vTurn = mat3(vTurn0, vTurn1, vTurn2);
    mat3 back = transpose(vTurn);
    vec3 ro = back * (uEye - vCenter) / hs;
    vec3 rd = normalize(back * (vWorld - uEye) / hs);
    vec3 inv = 1.0 / rd;
    vec3 ta = (-1.0 - ro) * inv, tb = (1.0 - ro) * inv;
    vec3 tn = min(ta, tb), tf = max(ta, tb);
    float t0 = max(max(tn.x, tn.y), max(tn.z, 0.0)), t1 = min(min(tf.x, tf.y), tf.z);
    if (t1 <= t0) discard;
    float dt = (t1 - t0) / 40.0, t = t0;
    bool hit = false;
    for (int i = 0; i < 40; i++) {
        if (inBottle(ro + rd * t)) { hit = true; break; }
        t += dt;
    }
    if (!hit) discard;
    float lo = t - dt, hi = t;
    for (int i = 0; i < 6; i++) {
        float m = (lo + hi) * 0.5;
        if (inBottle(ro + rd * m)) hi = m; else lo = m;
    }
    vec3 l = ro + rd * hi;
    vec3 nl;
    if (l.y < -0.985) nl = vec3(0.0, -1.0, 0.0);
    else {
        float slope = (l.y > 0.42 && l.y < 0.74) ? 0.62 / 0.32 : 0.0;
        vec2 r = normalize(l.xz);
        nl = vec3(r.x, slope * bottleR(l.y), r.y);
    }
    vec3 world = vCenter + vTurn * (l * hs);
    vec4 clip = uViewProj * vec4(world, 1.0);
    gl_FragDepth = clip.z / clip.w * 0.5 + 0.5;
    vec3 n = normalize(vTurn * (nl / hs));
    vec3 v = normalize(uEye - world);
    float rim = 1.0 - max(dot(n, v), 0.0);
    vec3 c = rim > 0.72 ? vec3(0.93, 0.97, 1.0) : rgb(0xA8D6F2);
    float a = rim > 0.72 ? 0.85 : 0.3;
    // a hard white streak down the lit side
    float sp = dot(n, normalize(uSun + v));
    if (sp > 0.93) { c = vec3(1.0); a = 0.95; }
    c = haze(c, world);
    outColor = vec4(c * a, a);
}

/** The point where the eye's ray meets a rod along the ball's own x, in its squeezed frame; false if it misses. */
bool rod(vec3 ro, vec3 rd, out vec3 l, out vec3 nl) {
    // the side: y*y + z*z = 1
    float a = dot(rd.yz, rd.yz), b = dot(ro.yz, rd.yz), c = dot(ro.yz, ro.yz) - 1.0;
    float t = 1e9;
    if (a > 1e-6) {
        float h = b * b - a * c;
        if (h >= 0.0) {
            float s = (-b - sqrt(h)) / a;
            if (s > 0.0 && abs(ro.x + rd.x * s) <= 1.0) {
                t = s;
                l = ro + rd * s;
                nl = vec3(0.0, l.y, l.z);
            }
        }
    }
    // the ends
    for (int i = 0; i < 2; i++) {
        float e = i == 0 ? -1.0 : 1.0;
        if (abs(rd.x) < 1e-6) continue;
        float s = (e - ro.x) / rd.x;
        vec3 p = ro + rd * s;
        if (s > 0.0 && s < t && dot(p.yz, p.yz) <= 1.0) {
            t = s;
            l = p;
            nl = vec3(e, 0.0, 0.0);
        }
    }
    return t < 1e8;
}

void sphere(float mat) {
    if ((mat == CLEAR) != (uClear > 0.5)) discard;
    if (mat == CLEAR) {
        clearShell();
        return;
    }
    vec3 hs = vHalf;
    mat3 vTurn = mat3(vTurn0, vTurn1, vTurn2);
    mat3 back = transpose(vTurn);
    vec3 ro = back * (uEye - vCenter) / hs;
    vec3 rd = normalize(back * (vWorld - uEye) / hs);
    vec3 l, nl;
    vec3 base = vColor;
    if (mat == ROD || mat == HEAD || mat == TYRE) {
        if (!rod(ro, rd, l, nl)) discard;
        if (mat == TYRE) {
            float rr = length(l.yz);
            if (nl.x != 0.0) {
                // the wheel's face: a pale rim, its middle brighter, holes round it, the tyre's wall outside
                float a = fract(atan(l.z, l.y) * 0.95493);          // six about the axle
                if (rr < 0.6) base = rr < 0.2 ? rgb(0xD2CEC6) : (rr > 0.27 && rr < 0.48 && a < 0.42) ? rgb(0x3A3A3E) : rgb(0xACA8A0);
                else if (rr < 0.66) base = rgb(0x45444A);
            } else {
                // the tread, in ribs across
                base *= 0.85 + 0.2 * step(0.5, fract(atan(l.z, l.y) * 3.8197));
            }
        }
        if (mat == HEAD && nl.x == 0.0) {
            // the head's own paint: a band of scallops round its lower half, in the dark of the caps
            // (the band runs along the barrel; the scallops rise out of the dark half into the paint)
            // (its local z runs back toward the handle: the dark half is the one nearer the hand)
            float wave = 0.3 * abs(sin(l.x * 3.14159 * 2.5));
            if (l.z > 0.25 - wave) base = rgb(0x26304F);
        }
    } else {
        float b = dot(ro, rd);
        float h = b * b - dot(ro, ro) + 1.0;
        if (h < 0.0) discard;
        l = ro + rd * (-b - sqrt(h));
        nl = l;
    }
    vec3 world = vCenter + vTurn * (l * hs);
    vec4 clip = uViewProj * vec4(world, 1.0);
    gl_FragDepth = clip.z / clip.w * 0.5 + 0.5;
    vec3 n = normalize(vTurn * (nl / hs));
    vec3 v = normalize(uEye - world);
    bool polished = mat == POLISHED;
    bool hole = false;
    if (polished) {
        const vec3 H0 = vec3(0.0, 0.96, 0.28), H1 = vec3(-0.24, 0.95, -0.2), H2 = vec3(0.24, 0.95, -0.2);
        hole = max(max(dot(l, H0), dot(l, H1)), dot(l, H2)) > 0.988;
        if (hole) base = INK;
    }
    float sh = shadowAt(uLight * vec4(world + n * 0.04, 1.0));
    vec3 c = toon(base, n, max(dot(n, uSun), 0.0) * sh);
    c += base * (fireLight(world, n) + hallLight(world, n));
    // a flat spot of shine, cut clean, where the sun glances off it
    if (!hole && mat != MATTE) {
        float sp = dot(n, normalize(uSun + v));
        float cut = polished ? 0.975 : mat == RUBBER || mat == TYRE ? 0.95 : 0.985;
        if (sp > cut && sh > 0.5) c = mix(c, vec3(1.0, 0.98, 0.92), 0.85);
    }
    c = haze(c, world);
    c = darken(c, world);
    // a ball is one thing whichever way it faces; a rod's ends are faces of their own
    outColor = vec4(c, ident(vColor, mat, mat == ROD || mat == HEAD || mat == TYRE ? abs(nl.x) * vec3(1.0, 0.0, 0.0) : vec3(0.0)));
}
#endif

void main() {
    float mat = floor(vMaterial + 0.001);
#ifdef SPHERE
    sphere(mat);
    return;
#endif
    int seed = int(floor(fract(vMaterial + 0.001) * 256.0));
    if (mat == FROND && frondHole(vLocal, vHalf)) discard;
    if (mat == RAIL && railHole(vLocal, vHalf)) discard;

    // the face's own two directions, in meters, and how far each runs from the middle
    vec2 uv, ext;
    if (abs(vFace.x) > 0.5) { uv = vLocal.zy; ext = vHalf.zy; }
    else if (abs(vFace.y) > 0.5) { uv = vLocal.xz; ext = vHalf.xz; }
    else { uv = vLocal.xy; ext = vHalf.xy; }
    vec3 base = vColor;
    float k = 1.0;
    float glass = 0.0, leaf = 0.0, gloss = 0.0;
    vec3 emit = vec3(0.0);
    vec3 v = normalize(uEye - vWorld);
    vec3 face = vFace;

    if (mat == GLOW) {
        // lit from inside: no sun, no shade, only the haze
        outColor = vec4(haze(min(base * 1.25, vec3(1.0)), vWorld), ident(vColor, mat, face));
        return;
    }
    if (mat == FIRE) {
        // burning through: each block hot at its heart, crusted dark at its edges, the heat
        // running up it in waves; the seed is how hot the block is
        float h = float(seed) / 250.0;
        vec2 e = abs(uv) / max(ext, vec2(1e-3));
        float rim = max(e.x, e.y);
        float core = 1.0 - smoothstep(0.35, 0.92, rim);
        float wave = sin(vWorld.y * 6.0 - uTime * 9.0 + sin(vWorld.x * 2.3 + vWorld.z * 1.9) * 2.0);
        float tip = vFace.y > 0.5 ? 0.12 : 0.0;
        float t = h - 0.42 + core * 0.48 + wave * 0.08 + tip;
        outColor = vec4(haze(heat(t), vWorld), ident(vColor, mat, face));
        return;
    }
    if (mat == CAR) {
        base = carSkin(seed);
    } else if (mat == CANVAS) {
        // the museum's painting, on the box's near face (its own -z); its back and its edges bare cloth
        if (vFace.z < -0.5) {
            base = texture(uCars, vec2(0.7421875, 0.5909091) + vec2(0.25, 0.3490909) * vec2(uv.x / ext.x * 0.5 + 0.5, 0.5 - uv.y / ext.y * 0.5)).rgb;
            emit = base * 0.3;
        }
    } else if (mat == ROAD) {
        // the long way of the stretch is the way it runs; dashes counted from the world, so stretches meet in step
        base = vHalf.x > vHalf.z ? road(vLocal.z, vWorld.x, vHalf.z, vColor) : road(vLocal.x, vWorld.z, vHalf.x, vColor);
    } else if (mat == WOOD) {
        // planks along the longer way, every other a shade apart, the grain running along them
        bool longX = ext.x > ext.y;
        float across = longX ? uv.y : uv.x, along = longX ? uv.x : uv.y;
        float plank = floor(across / 0.09);
        k = (mod(plank, 2.0) == 0.0 ? 1.0 : 0.93) * (0.9 + 0.16 * vnoise(vec3(along * 1.5, across * 30.0, plank)));
    } else if (mat == STONE) {
        k = 0.88 + 0.2 * fbm(vWorld * 3.0);
    } else if (mat == PAVING) {
        vec2 cell = floor(vWorld.xz / 0.9), f = fract(vWorld.xz / 0.9);
        k = (f.x < 0.04 || f.y < 0.04) ? 0.8 : 0.9 + 0.12 * hash(vec3(cell, 3.0));
        k *= 0.93 + 0.1 * vnoise(vec3(vWorld.xz * 0.6, 5.0));
    } else if (mat == TILES) {
        // a floor of tiles in two tones, square to the walls or (seed past half) set on the
        // diagonal; a fine joint between them
        vec2 p = vWorld.xz / 0.45;
        if (seed > 127) p = vec2(p.x + p.y, p.x - p.y) * 0.7071;
        vec2 cell = floor(p), f = fract(p);
        bool dark = mod(cell.x + cell.y, 2.0) == 1.0;
        k = (f.x < 0.03 || f.y < 0.03) ? 0.7 : (dark ? 0.3 : 1.0) * (0.95 + 0.07 * hash(vec3(cell, 4.0)));
        gloss = 0.5;
    } else if (mat == PROMENADE) {
        vec2 cell = floor(vWorld.xz / 1.4), f = fract(vWorld.xz / 1.4);
        k = (f.x < 0.03 || f.y < 0.03) ? 0.82 : 0.92 + 0.1 * hash(vec3(cell, 6.0));
    } else if (mat == SQUARE) {
        // setts laid in rings round the middle of the square
        float rr = length(vec2(vLocal.x, vLocal.z * 1.18));
        float ring = floor(rr / 0.6), ang = atan(vLocal.z, vLocal.x) * (ring + 1.0) * 1.6;
        bool joint = mod(rr, 0.6) < 0.05 || fract(ang) < 0.06;
        k = joint ? 0.78 : 0.9 + 0.14 * hash(vec3(ring, floor(ang), 2.0));
    } else if (mat == LANE) {
        bool alongX = vHalf.x > vHalf.z;
        float across = alongX ? vLocal.z : vLocal.x, along = alongX ? vWorld.x : vWorld.z;
        if (abs(across) < 0.08 && mod(along, 6.0) < 2.6) base = rgb(0xF0E6D2);
    } else if (mat == FACADE || mat == OLD_FRONT) {
        if (abs(vFace.y) < 0.5) {
            base = facade(uv.x + ext.x, uv.y + ext.y, vColor, seed, mat == OLD_FRONT, glass);
            if (glass > 1.5) emit = rgb(0xFFC56A) * uNight;
        } else {
            base *= 0.78;                                 // the roof
        }
    } else if (mat == AWNING) {
        if (seed == 1 && mod(floor(vLocal.x * 4.0), 2.0) == 0.0) base = rgb(0xF4EEE2);
    } else if (mat == TRUNK) {
        float r = fract((vLocal.y + float(seed) * 0.07) / 0.3);
        k = r < 0.2 ? 0.82 : 1.0;
    } else if (mat == FROND) {
        leaf = 1.0;
    } else if (mat == LEAVES) {
        // a mass of leaves (a hedge, a bush, a crown, ivy): clumps, darker in the hollows between
        // them; a seed sets flowers among them, of a color of its own
        float clump = fbm(vWorld * 4.5), fine = vnoise(vWorld * 17.0);
        k = 0.6 + 0.5 * clump + 0.14 * fine;
        base *= mix(vec3(0.9, 1.0, 0.84), vec3(1.06, 1.0, 1.1), vnoise(vWorld * 0.7));
        if (seed > 0 && seed < 252 && hash(floor(vWorld * 9.0)) > 0.84 && fine > 0.42) {
            int f = seed % 6;
            base = f == 0 ? rgb(0xE0484A) : f == 1 ? rgb(0xF3A0C0) : f == 2 ? rgb(0xF4D25A)
                 : f == 3 ? rgb(0xF6F1E6) : f == 4 ? rgb(0x9C6AD8) : rgb(0xF08A3A);
            k = 1.0;
        }
        leaf = 1.0;
    } else if (mat == GRASS) {
        // a lawn, mown in stripes, a little uneven
        float along = vHalf.x > vHalf.z ? vWorld.z : vWorld.x;
        k = (mod(floor(along / 1.2), 2.0) == 0.0 ? 0.93 : 1.04) * (0.86 + 0.2 * fbm(vWorld * 1.5))
            * (0.94 + 0.1 * vnoise(vWorld * 23.0));
    } else if (mat == DIRT) {
        // worked earth: clods and tyre marks, a little uneven; its seed how much floodlight it has at night
        k = 0.82 + 0.16 * fbm(vWorld * 0.9) + 0.1 * hash(floor(vWorld * 9.0)) - 0.06 * step(0.8, vnoise(vWorld * 3.1));
        emit = base * k * (float(seed) / 255.0) * 1.05 * uNight;
    } else if (mat == GRAVEL) {
        // a gravel path: fine stones, light and dark
        k = 0.84 + 0.2 * hash(floor(vWorld * 22.0)) + 0.08 * vnoise(vWorld * 2.0);
    } else if (mat == GLASS) {
        glass = 1.0;
    } else if (mat == PLAIN || mat == GRAIN) {
        // painted things: a faint unevenness, a little dulled by dust
        k = 0.95 + 0.07 * vnoise(vWorld * 2.2);
    } else if (mat == SEA) {
        // the sea: deep teal near, paler far, long soft swells, a scatter of light toward the sun
        float far = clamp(1.0 - v.y * 9.0, 0.0, 1.0);
        base = mix(rgb(0x2C7486), rgb(0x8FC0BE), smoothstep(0.55, 1.0, far));
        vec2 w = vWorld.xz;
        float swell = fbm(vec3(w.x * 0.05, w.y * 0.22 + uTime * 0.15, 1.0));
        base *= 0.86 + 0.24 * swell;
        float glint = vnoise(vec3(w.x * 0.9, w.y * 2.6 + uTime * 0.6, 4.0));
        float toSun = max(dot(normalize(vec3(uSun.x, 0.0, uSun.z)), normalize(vec3(vWorld.x - uEye.x, 0.0, vWorld.z - uEye.z))), 0.0);
        base = mix(base, rgb(0xFBE7C8), smoothstep(0.8, 0.95, glint) * (0.25 + 0.5 * toSun) * 0.8);
        if (seed == 1) {
            // the sea off the beach (its own sheet): clear in the shallows. The sand of the bed seen
            // through it, the light rippling over it, giving way to the teal as it deepens; a line of
            // foam coming and going at the water's edge. The edge is 35 m south of the shore road,
            // the bed shelving to its depth over 16 m (see City)
            float off = -35.0 - vWorld.z;
            float deep = clamp(off / 16.0, 0.0, 1.0);
            vec2 q = vWorld.xz * 0.9;
            float rip = vnoise(vec3(q.x + uTime * 0.35, q.y - uTime * 0.25, 7.0)) + vnoise(vec3(q.x * 1.7 - uTime * 0.3, q.y * 1.7 + uTime * 0.2, 9.0));
            float caustic = smoothstep(1.05, 1.35, rip);
            vec3 bed = mix(rgb(0xC9AE84), rgb(0x6FB3AA), 0.38 + 0.5 * deep);
            bed += vec3(0.95, 0.92, 0.8) * caustic * 0.22 * (1.0 - deep);
            base = mix(bed, base, smoothstep(0.08, 0.95, deep));
            float foam = (1.0 - smoothstep(0.0, 1.3, off)) * (0.55 + 0.45 * sin(uTime * 1.3 + vWorld.x * 0.21));
            base = mix(base, rgb(0xF4F1E6), clamp(foam, 0.0, 1.0) * 0.8);
        }
    } else if (mat == GOLD) {
        gloss = 1.0;
    }
    vec3 albedo = base * k;
    vec3 n = normalize(vNormal);
    float sh = shadowAt(vLightPos);
    float ndl = dot(n, uSun);
    // leaves let the light through: lit from either side
    float light = leaf > 0.0 ? (0.4 + 0.6 * abs(ndl)) * sh : max(ndl, 0.0) * sh;
    vec3 c = toon(albedo, n, light);
    c += albedo * (fireLight(vWorld, n) + hallLight(vWorld, n));
    if (glass > 0.0 && glass < 1.5 && mat == GLASS) {
        // glass: the sky in it, lighter toward the top, a soft sheen across
        float s = uv.x + uv.y * 0.7;
        c = mix(rgb(0x2E5664), rgb(0x9CC6CC), 0.35 + 0.35 * n.y + 0.25 * smoothstep(0.55, 0.9, fract(s * 1.3)));
    }
    // a soft sheen where the low sun glances off painted metal and glass
    if (mat == PLAIN || mat == GLASS || mat == CAR) {
        float sp = pow(max(dot(n, normalize(uSun + v)), 0.0), mat == GLASS ? 60.0 : 24.0);
        c += vec3(1.0, 0.86, 0.66) * sp * sh * (mat == GLASS ? 0.5 : 0.22);
    }
    if (gloss > 0.0) {
        // gold: a band of pale light across each face
        float s = (uv.x / max(ext.x, 1e-3) + uv.y / max(ext.y, 1e-3)) * 0.5;
        if (abs(s - 0.25) < 0.12) c = mix(c, vec3(1.0, 0.96, 0.78), 0.6);
    }
    c += emit;
    c = haze(c, vWorld);
    c = darken(c, vWorld);
    // a few things are drawn as part of what they stand on, without a line between
    if (seed == 252) face = vec3(0.0);
    outColor = vec4(c, ident(vColor, mat, face));
}
