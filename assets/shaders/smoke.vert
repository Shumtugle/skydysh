#version 300 es
// A puff of smoke: a flat square always facing the eye, turned in its own plane, its two shapes
// taken from the sheet of sixteen.
layout(location = 0) in vec2 aPos;
layout(location = 1) in vec4 iPlace;   // its middle, half its side
layout(location = 2) in vec4 iShape;   // its turn, how thick, the shape it is born as, the one it goes to
layout(location = 3) in vec4 iAge;     // how far from the one to the other, dark to pale, lit from the embers, its own number
layout(location = 4) in vec4 iFoot;    // the height it comes out at (thin at it), nothing more

uniform mat4 uViewProj;
uniform vec3 uRight;
uniform vec3 uUp;
uniform vec3 uAhead;
uniform vec3 uEye;

out vec2 vAt;
out vec3 vWorld;
out vec3 vOff;
flat out vec4 vShape;
flat out vec4 vAge;
flat out float vFoot;

void main() {
    float c = cos(iShape.x), s = sin(iShape.x);
    vec2 p = vec2(aPos.x * c - aPos.y * s, aPos.x * s + aPos.y * c);
    vOff = uRight * p.x + uUp * p.y;
    vWorld = iPlace.xyz + vOff * iPlace.w;
    vAt = vec2(aPos.x, -aPos.y) * 0.5 + 0.5;
    vShape = iShape;
    // thin right by the eye, so that none ever fills the frame
    float off = dot(iPlace.xyz - uEye, uAhead);
    vShape.y *= smoothstep(0.5, 1.2 + iPlace.w * 1.6, off);
    vAge = iAge;
    vFoot = iFoot.x;
    gl_Position = uViewProj * vec4(vWorld, 1.0);
}
