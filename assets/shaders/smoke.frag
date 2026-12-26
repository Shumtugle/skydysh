#version 300 es
// A puff of smoke, laid over the scene: its shape swirling a little, going over from the thick one
// it is born as to the torn one it ends as, eaten away from its thin parts first; shaded by the
// sky, the sun's side of it lighter, the foot of it warm where there are embers. Premultiplied.
precision highp float;

in vec2 vAt;
in vec3 vWorld;
in vec3 vOff;
flat in vec4 vShape;
flat in vec4 vAge;
flat in float vFoot;

uniform sampler2D uSmoke;     // sixteen shapes, four by four, premultiplied
uniform vec3 uSun;
uniform vec3 uSunColor;
uniform vec3 uAmbSky;
uniform vec3 uAmbGround;
uniform vec3 uEye;
uniform vec3 uFog;
uniform float uFogStart;
uniform float uFogScale;
uniform float uTime;
uniform float uTrue;          // in the true light, how much light the screen's white is; 0, plain colours

out vec4 outColor;

vec4 shape(float n, vec2 at, vec2 dx, vec2 dy) {
    vec2 cell = vec2(mod(n, 4.0), floor(n / 4.0));
    return textureGrad(uSmoke, (cell + clamp(at, 0.02, 0.98)) * 0.25, dx * 0.25, dy * 0.25);
}

void main() {
    // the shape swirls on slowly, each puff its own way
    float t = uTime * 0.55 + vAge.w * 17.0;
    vec2 q = vAt - 0.5;
    vec2 w = vec2(sin(q.y * 7.0 + t) + 0.5 * sin(q.y * 13.0 - t * 1.4 + q.x * 5.0), cos(q.x * 6.0 - t * 0.9) + 0.5 * sin(q.x * 11.0 + t * 1.2));
    vec2 at = vAt + w * 0.022 * (0.4 + vAge.x);
    vec2 dx = dFdx(vAt), dy = dFdy(vAt);
    vec4 a = shape(vShape.z, at, dx, dy), b = shape(vShape.w, at, dx, dy);
    vec4 s = mix(a, b, smoothstep(0.15, 0.85, vAge.x));
    if (s.a < 0.004) discard;
    float grey = s.r / s.a;
    // old smoke is eaten away from its thin parts
    float thick = smoothstep(0.0, 0.62, s.a - 0.10 * vAge.x) * vShape.y;
    thick *= smoothstep(vFoot - 0.05, vFoot + 0.6, vWorld.y);
    if (thick < 0.004) discard;
    float high = clamp(vOff.y * 0.5 + 0.5, 0.0, 1.0), side = clamp(dot(vOff, uSun) * 0.6 + 0.45, 0.0, 1.0);
    vec3 light = mix(uAmbGround, uAmbSky, high) * 0.95 + uSunColor * side * side * 0.22;
    vec3 base = mix(vec3(0.13, 0.12, 0.125), vec3(0.50, 0.49, 0.49), vAge.y * vAge.y) * (0.55 + grey * 1.45);
    vec3 c = base * light + vec3(1.0, 0.34, 0.08) * vAge.z * (0.25 + grey);
    float far = length(vWorld - uEye);
    float h = (1.0 - exp(-max(far - uFogStart, 0.0) / uFogScale)) * (1.0 - 0.72 * smoothstep(25.0, 140.0, vWorld.y));
    c = mix(c, uFog, h);
    c = clamp(c, 0.0, 1.0);
    if (uTrue > 0.0) c = c * (c * (c * 0.305306 + 0.682171) + 0.012522) * uTrue;
    outColor = vec4(c * thick, thick);
}
