#version 120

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

uniform sampler2D gcolor;
uniform ivec2 eyeBrightnessSmooth;
uniform vec3 sunPosition;
uniform vec3 upPosition;
uniform float viewWidth;
uniform float viewHeight;
varying vec2 texcoord;

vec3 aces(vec3 x) {
    return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
}

void main() {
    vec3 col = texture2D(gcolor, texcoord).rgb * HDR_SCALE;
#ifdef BLOOM
    // bloom murah: 16 sampel dua cincin, hanya bagian yang sangat terang
    vec2 px = vec2(1.0 / viewWidth, 1.0 / viewHeight);
    vec3 b = vec3(0.0);
    for (int i = 0; i < 8; i++) {
        float a = float(i) * 0.785398;
        vec2 d = vec2(cos(a), sin(a));
        vec3 s1 = texture2D(gcolor, texcoord + d * px * 6.0).rgb * HDR_SCALE;
        vec3 s2 = texture2D(gcolor, texcoord + d * px * 16.0).rgb * HDR_SCALE;
        b += max(s1 - 1.2, 0.0) * 0.6 + max(s2 - 1.2, 0.0) * 0.4;
    }
    col += b / 8.0 * 0.35;
#endif
    // exposure: di gua/dalam ruangan mata menyesuaikan (lebih terang)
    float eb = float(eyeBrightnessSmooth.y) / 240.0;
    float exposure = mix(3.2, 1.0, smoothstep(0.0, 0.8, eb)) * EXPOSURE;
    // malam: mata beradaptasi (tetap gelap kebiruan tapi masih kelihatan)
    float sunUp = dot(normalize(sunPosition), normalize(upPosition));
    exposure *= mix(6.0, 1.0, smoothstep(-0.25, -0.02, sunUp)) / mix(1.0, 2.2, 1.0 - smoothstep(0.0, 0.8, eb));
    col = aces(col * exposure);
    col = pow(col, vec3(1.0 / 2.2));
    // saturasi sedikit dinaikkan + vignette lembut
    float l = dot(col, vec3(0.299, 0.587, 0.114));
    col = mix(vec3(l), col, 1.08);
    vec2 c = texcoord - 0.5;
    col *= 1.0 - dot(c, c) * 0.45;
    gl_FragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
}
