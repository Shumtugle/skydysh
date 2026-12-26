// The picture made smaller step by step, soft; then larger again, sum upon sum: the light spilling over.
in vec2 vUv;
uniform sampler2D uFrom;
uniform int uStep;                       // 0 the first, bright things only; 1 smaller; 2 larger
uniform float uOver;
out vec4 o;
vec3 at(vec2 d) { return min(textureLod(uFrom, vUv + d / vec2(textureSize(uFrom, 0)), 0.0).rgb, vec3(60.0)); }
float weigh(vec3 c) { return 1.0 / (1.0 + max(c.r, max(c.g, c.b))); }
void main() {
    vec3 c;
    if (uStep < 2) {
        vec3 a = at(vec2(-1.0, -1.0)), b = at(vec2(1.0, -1.0)), d = at(vec2(-1.0, 1.0)), e = at(vec2(1.0, 1.0)), m = at(vec2(0.0));
        if (uStep == 0) {
            float wa = weigh(a), wb = weigh(b), wd = weigh(d), we = weigh(e);
            c = (a * wa + b * wb + d * wd + e * we) / (wa + wb + wd + we);
            float l = max(c.r, max(c.g, c.b));
            c *= smoothstep(uOver * 0.6, uOver * 2.2, l);
        } else c = m * 0.25 + (a + b + d + e) * 0.125 + (at(vec2(-2.0, 0.0)) + at(vec2(2.0, 0.0)) + at(vec2(0.0, -2.0)) + at(vec2(0.0, 2.0))) * 0.0625;
    } else c = (at(vec2(-1.0, -1.0)) + at(vec2(1.0, -1.0)) + at(vec2(-1.0, 1.0)) + at(vec2(1.0, 1.0))) * 0.0833
             + (at(vec2(-1.4, 0.0)) + at(vec2(1.4, 0.0)) + at(vec2(0.0, -1.4)) + at(vec2(0.0, 1.4))) * 0.125 + at(vec2(0.0)) * 0.1667;
    o = vec4(c, 1.0);
}
