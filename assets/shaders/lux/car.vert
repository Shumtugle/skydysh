// A whole car, stood in the town: its place and turn, its paint. Built with SHADOW, only the place
// seen from the sun.
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in float aPart;
layout(location = 3) in vec4 iPlace;
layout(location = 4) in vec3 iPaint;
uniform mat4 uViewProj;
uniform mat4 uLight;
out vec3 vWorld, vLocal, vNormal, vLocalNormal;
out vec4 vLightPos;
flat out vec3 vPaint;
flat out float vPart;
void main() {
    float c = cos(iPlace.w), s = sin(iPlace.w);
    vec3 world = vec3(iPlace.x + c * aPos.x + s * aPos.z, iPlace.y + aPos.y, iPlace.z - s * aPos.x + c * aPos.z);
#ifdef SHADOW
    gl_Position = uLight * vec4(world, 1.0);
#else
    vWorld = world;
    vLocal = aPos;
    vLocalNormal = aNormal;
    vNormal = vec3(c * aNormal.x + s * aNormal.z, aNormal.y, -s * aNormal.x + c * aNormal.z);
    vLightPos = uLight * vec4(world + vNormal * 0.05, 1.0);
    vPaint = iPaint;
    vPart = aPart;
    gl_Position = uViewProj * vec4(world, 1.0);
#endif
}
