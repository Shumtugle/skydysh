const float PI = 3.14159265;
// the whole sky and what is under it on one picture, finer toward the horizon
vec2 skyUv(vec3 d) {
    float e = asin(clamp(d.y, -1.0, 1.0)) / (0.5 * PI);
    return vec2(atan(d.z, d.x) / (2.0 * PI) + 0.5, 0.5 + 0.5 * sign(e) * sqrt(abs(e)));
}
vec3 skyDir(vec2 uv) {
    float t = uv.y * 2.0 - 1.0, e = sign(t) * t * t * 0.5 * PI, a = (uv.x - 0.5) * 2.0 * PI;
    return vec3(cos(a) * cos(e), sin(e), sin(a) * cos(e));
}
