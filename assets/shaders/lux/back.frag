// The open sky behind everything: the sun or the moon in it, the stars by night.
in vec2 vUv;
uniform sampler2D uSky;
uniform vec3 uRight, uUp, uAhead;
uniform vec2 uHalfFrame;                 // half the frame over how far the eye is from it
uniform vec3 uSun, uSunLux;
uniform float uNight, uDark;
out vec4 o;
void main() {
    vec2 q = (vUv * 2.0 - 1.0) * uHalfFrame;
    vec3 d = normalize(uAhead + uRight * q.x + uUp * q.y);
    vec4 s = textureLod(uSky, skyUv(vec3(d.x, max(d.y, 0.0005), d.z)), 0.0);
    vec3 c = s.rgb;
    float mu = dot(d, uSun);
    c += uSunLux * s.a * mix(smoothstep(0.99986, 0.99993, mu) * 26.0, smoothstep(0.99982, 0.99990, mu) * 5.0, step(0.5, uNight));
    if (uNight > 0.2 && d.y > 0.0) {
        vec3 g = d * 190.0;
        ivec3 i = ivec3(floor(g));
        float h = hash3(i);
        vec3 at = vec3(i) + 0.3 + 0.4 * vec3(hash3(i + 7), hash3(i + 13), hash3(i + 29));
        float star = smoothstep(0.22, 0.0, length(g - at)) * smoothstep(0.985, 1.0, h);
        c += vec3(0.9, 0.95, 1.1) * star * 0.35 * uNight * s.a * smoothstep(0.02, 0.3, d.y);
    }
    o = vec4(c * (1.0 - uDark), 9000.0);
}
