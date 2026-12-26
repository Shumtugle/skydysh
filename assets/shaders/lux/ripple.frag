// The small waves, a square of water that meets itself at its edges: how it leans two ways, how
// high it stands. Sums of plain waves that each go round a whole number of times.
in vec2 vUv;
uniform vec4 uWave[34];                  // how many times round, each way; its height; where it is on its way
out vec4 o;
void main() {
    vec2 lean = vec2(0.0);
    float h = 0.0;
    for (int i = 0; i < 34; i++) {
        vec4 k = uWave[i];
        float ph = 6.2831853 * dot(k.xy, vUv) + k.w, s = sin(ph), c = cos(ph);
        // crests a little sharper than the hollows
        h += k.z * (s - 0.25 * (1.0 - 2.0 * s * s));
        lean += k.z * 0.369599 * k.xy * (c + s * c);
    }
    o = vec4(lean, h, dot(lean, lean));
}
