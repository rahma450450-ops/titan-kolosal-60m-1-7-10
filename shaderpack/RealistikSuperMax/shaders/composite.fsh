#version 120
/*
const int gcolorFormat = RGBA16;
const int gnormalFormat = RGB16;
const int gaux1Format = RGBA8;
*/
/* DRAWBUFFERS:0 */
const int shadowMapResolution = 2048;   // [1024 2048 3072 4096]
const float shadowDistance = 128.0;     // [64.0 96.0 128.0 160.0 192.0]
const float sunPathRotation = -35.0;
const bool shadowHardwareFiltering = false;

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
uniform sampler2D gnormal;
uniform sampler2D gaux1;
uniform sampler2D gdepthtex;
uniform mat4 gbufferProjection;
uniform mat4 gbufferProjectionInverse;
uniform mat4 gbufferModelView;
uniform mat4 gbufferModelViewInverse;
uniform vec3 cameraPosition;
uniform float rainStrength;
uniform float far;
uniform float viewWidth;
uniform float viewHeight;
uniform int isEyeInWater;
uniform int worldTime;
uniform float frameTimeCounter;

varying vec2 texcoord;
varying vec3 sunVec;
varying vec3 upVec;
varying vec3 lightVec;
varying vec3 lightCol;
varying vec3 ambientCol;
varying float sunUp;

vec3 toView(vec2 uv, float d) {
    vec4 p = gbufferProjectionInverse * vec4(vec3(uv, d) * 2.0 - 1.0, 1.0);
    return p.xyz / p.w;
}

vec3 toScreen(vec3 vp) {
    vec4 c = gbufferProjection * vec4(vp, 1.0);
    return (c.xyz / c.w) * 0.5 + 0.5;
}

vec3 toLinear(vec3 c) { return pow(c, vec3(2.2)); }

float matId(float b) { return floor(b * 5.0 + 0.5); }

uniform sampler2D shadow;
uniform mat4 shadowModelView;
uniform mat4 shadowProjection;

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

// distorsi peta bayangan: lebih tajam dekat pemain (harus sama di shadow.vsh dan composite)
vec2 distort(vec2 p) {
    float f = length(p) * 0.85 + 0.15;
    return p / f;
}

// 12 sampel Poisson: bayangan lembut tanpa garis bergerigi
const vec2 poisson[12] = vec2[12](
    vec2(-0.326, -0.406), vec2(-0.840, -0.074), vec2(-0.696, 0.457), vec2(-0.203, 0.621),
    vec2(0.962, -0.195), vec2(0.473, -0.480), vec2(0.519, 0.767), vec2(0.185, -0.893),
    vec2(0.507, 0.064), vec2(0.896, 0.412), vec2(-0.322, -0.933), vec2(-0.792, -0.598));

float getShadow(vec3 worldRel, vec3 worldN, float NdotL, vec2 fragCoord) {
    float dist = length(worldRel);
    if (dist > shadowDistance * 0.98) return 1.0;
    // geser sedikit sepanjang normal: hilangkan "shadow acne" (garis-garis) tanpa peter-panning
    vec3 p = worldRel + worldN * (0.04 + dist * 0.0025);
    vec4 sp = shadowProjection * shadowModelView * vec4(p, 1.0);
    float df = length(sp.xy) * 0.85 + 0.15;
    sp.xy = distort(sp.xy);
    sp.z *= 0.2;
    sp.xyz = sp.xyz * 0.5 + 0.5;
    if (sp.x <= 0.0 || sp.x >= 1.0 || sp.y <= 0.0 || sp.y >= 1.0 || sp.z >= 1.0) return 1.0;
    float bias = (0.00010 + 0.00060 * df * df) * (1.0 + 2.0 * (1.0 - NdotL));
    // rotasi acak per piksel supaya PCF tidak berpola
    float ang = fract(sin(dot(fragCoord, vec2(12.9898, 78.233))) * 43758.5453) * 6.2832;
    mat2 rot = mat2(cos(ang), -sin(ang), sin(ang), cos(ang));
    float radius = SHADOW_SOFTNESS / float(shadowMapResolution) * (0.6 + df * 1.2);
    float lit = 0.0;
    for (int i = 0; i < 12; i++) {
        vec2 o = rot * poisson[i] * radius;
        float d = texture2D(shadow, sp.xy + o).r;
        lit += step(sp.z - bias, d);
    }
    lit /= 12.0;
    // memudar ke terang di tepi jarak bayangan
    return mix(lit, 1.0, smoothstep(shadowDistance * 0.80, shadowDistance * 0.98, dist));
}

void main() {
    float depth = texture2D(gdepthtex, texcoord).r;
    vec3 vp = toView(texcoord, depth);
    vec3 v = normalize(vp);
    vec3 col;
    if (depth >= 1.0) {
        // langit + cakram matahari + bintang/bulan dari gbuffers_sky*
        col = getSky(v, sunVec, upVec, rainStrength);
        float mu = dot(v, sunVec);
        col += smoothstep(0.99935, 0.99965, mu) * sunLightColor(sunUp, rainStrength) * 18.0;
        vec4 aux = texture2D(gaux1, texcoord);
        if (aux.b > 0.9) col += toLinear(texture2D(gcolor, texcoord).rgb) * 3.0 * (1.0 - rainStrength);
    } else {
        vec3 albedo = toLinear(texture2D(gcolor, texcoord).rgb);
        vec3 n = normalize(texture2D(gnormal, texcoord).rgb * 2.0 - 1.0);
        vec4 aux = texture2D(gaux1, texcoord);
        float m = matId(aux.b);
        vec2 lm = clamp((aux.rg - 1.0 / 32.0) * (16.0 / 15.0), 0.0, 1.0);
        float skyL = lm.y;
        float blockL = lm.x;
        vec3 worldRel = (gbufferModelViewInverse * vec4(vp, 1.0)).xyz;
        vec3 worldN = (gbufferModelViewInverse * vec4(n, 0.0)).xyz;

        float NdotL = dot(n, lightVec);
        if (m == 1.0) NdotL = 0.35 + 0.65 * abs(NdotL);   // daun tembus cahaya (subsurface)
        NdotL = max(NdotL, 0.0);

        float sh = 1.0;
        if (m != 4.0 && m != 5.0 && NdotL > 0.0) sh = getShadow(worldRel, worldN, NdotL, gl_FragCoord.xy);
        // di gua tanpa cahaya langit tidak ada sinar matahari (cegah bocor di luar jarak bayangan)
        float skyGate = smoothstep(0.05, 0.35, skyL);
        if (m == 4.0) sh = skyGate;

        vec3 direct = lightCol * NdotL * sh * skyGate;
        float hemi = 0.65 + 0.35 * dot(worldN, vec3(0.0, 1.0, 0.0));
        vec3 ambient = ambientCol * skyL * skyL * hemi + vec3(0.014, 0.015, 0.019);
        vec3 torch = vec3(1.0, 0.58, 0.28) * TORCH_BRIGHTNESS * pow(blockL, 4.0)
                   + vec3(1.0, 0.62, 0.32) * 0.25 * pow(blockL, 1.5) * blockL;
        col = albedo * (direct + ambient + torch);
        if (m == 2.0) col += albedo * 2.2;                 // lava, obor, glowstone menyala
        if (m == 5.0) col = albedo * (ambientCol * 0.9 + lightCol * 0.35 + 0.05);  // awan & garis

        if (m == 3.0) {
            // kilau matahari di permukaan air (spekular tajam, ikut bayangan)
            vec3 hv = normalize(lightVec - v);
            float spec = pow(max(dot(n, hv), 0.0), 900.0) * 60.0 + pow(max(dot(n, hv), 0.0), 120.0) * 0.6;
            col += lightCol * spec * sh * skyGate;
        }

        // kabut udara + kabut tepi dunia (sembunyikan ujung chunk)
        float dist = length(vp);
        float dens = (0.0011 + rainStrength * 0.010) * FOG_DENSITY;
        float fog = 1.0 - exp(-dist * dens);
        fog = max(fog, smoothstep(far * 0.72, far * 1.0, dist));
        vec3 fogCol = getSky(v, sunVec, upVec, rainStrength);
        col = mix(col, fogCol, clamp(fog, 0.0, 1.0));
    }
    if (isEyeInWater == 1) {
        float dist = depth >= 1.0 ? 64.0 : length(vp);
        float f = 1.0 - exp(-dist * 0.07);
        vec3 uw = vec3(0.012, 0.055, 0.075) * (ambientCol.b * 2.0 + 0.05);
        col = mix(col * vec3(0.55, 0.85, 1.0), uw, f);
    }
    gl_FragData[0] = vec4(col / HDR_SCALE, 1.0);
}
