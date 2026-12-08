#version 120
uniform vec3 sunPosition;
uniform vec3 upPosition;
uniform float rainStrength;
varying vec2 texcoord;
varying vec3 sunVec;
varying vec3 upVec;
varying vec3 lightVec;
varying vec3 lightCol;
varying vec3 ambientCol;
varying float sunUp;

// ===================== PENGATURAN (ubah sesuka hati) =====================
#define SHADOW_SOFTNESS 1.4     // [0.5 1.0 1.4 2.0 3.0] kelembutan tepi bayangan
#define SUN_BRIGHTNESS 2.4      // kekuatan cahaya matahari
#define TORCH_BRIGHTNESS 2.2    // kekuatan cahaya obor
#define FOG_DENSITY 1.0         // [0.0 0.5 1.0 2.0] kabut udara
#define GODRAYS                 // sinar matahari menembus celah (hapus baris ini untuk mematikan)
#define WATER_REFLECTION        // pantulan air (hapus untuk mematikan)
#define BLOOM                   // cahaya berpendar
#define EXPOSURE 1.0
#define HDR_SCALE 8.0           // jangan diubah

// Langit: gradasi zenit-horizon, senja oranye ke arah matahari, pendar Mie, malam gelap kebiruan.
vec3 getSky(vec3 v, vec3 sunV, vec3 upV, float rain) {
    float up = dot(v, upV);
    float sunUp = dot(sunV, upV);
    float mu = dot(v, sunV);
    float h = max(up, 0.0);
    float horizon = pow(1.0 - h, 4.0);
    float day = smoothstep(-0.12, 0.30, sunUp);
    float sunset = clamp(1.0 - abs(sunUp - 0.04) * 4.5, 0.0, 1.0);
    vec3 zen = mix(vec3(0.0010, 0.0020, 0.0055), vec3(0.070, 0.200, 0.620), day);
    vec3 hor = mix(vec3(0.0035, 0.0055, 0.0100), vec3(0.520, 0.680, 0.950), day);
    float toward = 0.5 + 0.5 * mu;
    hor = mix(hor, vec3(1.25, 0.42, 0.10), sunset * (0.35 + 0.65 * toward * toward) * 0.95);
    zen = mix(zen, vec3(0.10, 0.11, 0.26), sunset * 0.60);
    vec3 col = mix(zen, hor, horizon);
    float m = max(mu, 0.0);
    float glow = pow(m, 16.0) * 0.22 + pow(m, 140.0) * 1.2;
    col += glow * mix(vec3(1.0, 0.45, 0.16), vec3(1.0, 0.88, 0.72), day) * clamp(day + sunset, 0.0, 1.0);
    // pendar bulan di malam hari
    float mm = max(-mu, 0.0);
    col += pow(mm, 40.0) * vec3(0.05, 0.07, 0.11) * (1.0 - day);
    // di bawah horizon makin gelap (tanah jauh)
    col *= mix(1.0, 0.30, clamp(-up * 3.0, 0.0, 1.0));
    float g = dot(col, vec3(0.30, 0.59, 0.11));
    col = mix(col, vec3(g) * 0.75, rain * 0.85);
    return col;
}

vec3 sunLightColor(float sunUp, float rain) {
    vec3 c = mix(vec3(1.0, 0.40, 0.12), vec3(1.0, 0.92, 0.80), smoothstep(0.0, 0.35, sunUp));
    return c * SUN_BRIGHTNESS * smoothstep(0.0, 0.07, sunUp) * (1.0 - rain * 0.9);
}

vec3 moonLightColor(float sunUp, float rain) {
    return vec3(0.28, 0.36, 0.55) * 0.07 * smoothstep(0.0, 0.07, -sunUp) * (1.0 - rain * 0.8);
}

void main() {
    texcoord = gl_MultiTexCoord0.xy;
    sunVec = normalize(sunPosition);
    upVec = normalize(upPosition);
    sunUp = dot(sunVec, upVec);
    lightVec = sunUp >= 0.0 ? sunVec : -sunVec;
    lightCol = sunLightColor(sunUp, rainStrength) + moonLightColor(sunUp, rainStrength);
    // cahaya langit (ambient) = warna langit di zenit + sedikit horizon
    vec3 a = getSky(upVec, sunVec, upVec, rainStrength) * 0.55
           + getSky(normalize(upVec + sunVec * 0.3), sunVec, upVec, rainStrength) * 0.25;
    // kurangi kebiruan supaya bayangan tidak terlalu biru
    ambientCol = mix(vec3(dot(a, vec3(0.30, 0.59, 0.11))), a, 0.6);
    gl_Position = ftransform();
}
