// The picture as it is shown: the light spilling over, then its brightness brought into what a screen can show, its colours set, a little grain.
in vec2 vUv;
uniform sampler2D uScene;
uniform sampler2D uGlow;
uniform sampler2D uRays;
uniform highp float uTime;
uniform float uExpose;
uniform float uStorm;
uniform vec3 uWarm;
uniform float uAspect;
uniform float uSharp;
uniform vec4 uKeep;                      // the size of a dot of the picture (x, y)
out vec4 o;

// filmic: a soft shoulder, colours going pale as they burn
vec3 film(vec3 c) {
    const mat3 A = mat3(0.59719, 0.07600, 0.02840, 0.35458, 0.90834, 0.13383, 0.04823, 0.01566, 0.83777);
    const mat3 B = mat3(1.60475, -0.10208, -0.00327, -0.53108, 1.10813, -0.07276, -0.07367, -0.00605, 1.07602);
    c = A * c;
    vec3 a = c * (c + 0.0245786) - 0.000090537, b = c * (0.983729 * c + 0.4329510) + 0.238081;
    return clamp(B * (a / b), 0.0, 1.0);
}

void main() {
    vec2 uv = vUv;
    vec4 s = textureLod(uScene, uv, 0.0);
    vec3 c = s.rgb;
    if (uSharp > 0.0) {
        vec2 e = uKeep.xy;
        vec3 a = textureLod(uScene, uv + vec2(e.x, 0.0), 0.0).rgb, b = textureLod(uScene, uv - vec2(e.x, 0.0), 0.0).rgb;
        vec3 d = textureLod(uScene, uv + vec2(0.0, e.y), 0.0).rgb, f = textureLod(uScene, uv - vec2(0.0, e.y), 0.0).rgb;
        vec3 lo = min(min(a, b), min(d, min(f, s.rgb))), hi = max(max(a, b), max(d, max(f, s.rgb)));
        c = clamp(c + (s.rgb * 4.0 - a - b - d - f) * uSharp, lo * 0.9, hi * 1.1);
    }
    c += textureLod(uGlow, uv, 0.0).rgb * 0.045;
    c += textureLod(uRays, uv, 0.0).rgb * 0.10;
    vec2 m = (vUv - 0.5) * vec2(min(uAspect, 1.4), min(1.0 / uAspect, 1.4)) * 1.1;
    c *= 1.0 - 0.36 * smoothstep(0.15, 0.95, dot(m, m));
    c = film(c * uExpose * uWarm);
    // the shadows a little toward the sea's blue-green, the lights toward the sun's gold
    float l = dot(c, vec3(0.25, 0.6, 0.15));
    c = mix(vec3(l), c, mix(1.10, 0.86, uStorm));
    c += (vec3(-0.010, 0.004, 0.012) * (1.0 - smoothstep(0.0, 0.45, l)) + vec3(0.014, 0.004, -0.014) * smoothstep(0.4, 0.9, l)) * (1.0 - 0.6 * uStorm);
    c = pow(max(c, 0.0), vec3(1.0 / 2.2));
    c = mix(c, c * c * (3.0 - 2.0 * c), 0.16);
    float g = hash3(ivec3(ivec2(gl_FragCoord.xy), int(uTime * 24.0))) - 0.5;
    c += g * 0.010 * (1.0 - 0.6 * l);
    o = vec4(c, 1.0);
}
