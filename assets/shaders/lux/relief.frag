// From a stuff's height: which way its face leans, how sunk each spot is, the height itself.
in vec2 vUv;
uniform sampler2D uH;
uniform float uDeep;
out vec4 o;
void main() {
    float e = 1.0 / float(textureSize(uH, 0).x);
    float h = textureLod(uH, vUv, 0.0).r;
    float l = textureLod(uH, vUv - vec2(e, 0.0), 0.0).r, r = textureLod(uH, vUv + vec2(e, 0.0), 0.0).r;
    float d = textureLod(uH, vUv - vec2(0.0, e), 0.0).r, u = textureLod(uH, vUv + vec2(0.0, e), 0.0).r;
    vec3 n = normalize(vec3((l - r) * uDeep, (d - u) * uDeep, 1.0));
    float ao = 0.0;
    for (int i = 0; i < 16; i++) {
        float a = float(i) * 2.39996, q = (2.0 + float(i) * 1.6) * e;
        ao += max(0.0, textureLod(uH, vUv + vec2(cos(a), sin(a)) * q, 0.0).r - h);
    }
    ao = clamp(1.0 - ao / 16.0 * 5.5, 0.0, 1.0);
    o = vec4(n.xy * 0.5 + 0.5, ao, h);
}
