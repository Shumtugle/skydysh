uniform highp sampler3D uNoise;           // chance numbers, 64 each way, over and over
float hash1(uint n) {
    n = (n ^ 61u) ^ (n >> 16u);
    n *= 9u;
    n = n ^ (n >> 4u);
    n *= 0x27d4eb2du;
    n = n ^ (n >> 15u);
    return float(n & 0xffffffu) / 16777215.0;
}
float hash3(ivec3 p) { return hash1(uint(p.x) * 374761393u + uint(p.y) * 668265263u + uint(p.z) * 1442695041u); }
float hash2(ivec2 p) { return hash3(ivec3(p, 17)); }

// smooth noise, 0 to 1: one look into the block, its own smoothing sharpened
float vnoise(highp vec3 p) {
    highp vec3 i = floor(p), f = p - i;
    f = f * f * (3.0 - 2.0 * f);
    return textureLod(uNoise, (i + f + 0.5) / 64.0, 0.0).r;
}
float vnoise2(highp vec2 p) { return vnoise(vec3(p, 0.5)); }
