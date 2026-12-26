// The sun's rays through the haze: from each place, the way to the sun looked along for open sky.
in vec2 vUv;
uniform sampler2D uFrom;
uniform vec2 uSunUv;
uniform float uOver;
out vec4 o;
void main() {
    vec2 d = (uSunUv - vUv) / 20.0, p = vUv + d * hash2(ivec2(gl_FragCoord.xy));
    vec3 c = vec3(0.0);
    float w = 1.0, t = 0.0;
    for (int i = 0; i < 20; i++) {
        vec4 s = textureLod(uFrom, clamp(p, 0.001, 0.999), 0.0);
        c += min(s.rgb, vec3(4.0)) * step(4000.0, s.a) * smoothstep(uOver * 0.5, uOver * 1.6, max(s.r, s.g)) * w;
        t += w;
        w *= 0.955;
        p += d;
    }
    o = vec4(c / t, 1.0);
}
