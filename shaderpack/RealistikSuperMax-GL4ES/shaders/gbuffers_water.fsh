#version 120
/* DRAWBUFFERS:0 */
const int shadowMapResolution = 1024;   // [512 1024 2048]
const float shadowDistance = 96.0;      // [48.0 64.0 96.0 128.0]
const float sunPathRotation = -35.0;
const bool shadowHardwareFiltering = false;

uniform sampler2D texture;
uniform sampler2D shadow;
uniform vec4 entityColor;
uniform float rainStrength;
uniform float far;
uniform int isEyeInWater;
uniform int worldTime;
uniform float frameTimeCounter;
uniform mat4 gbufferModelView;

varying vec4 coords;
varying vec4 glcolor;
varying vec3 normal;
varying vec3 viewPos;
varying vec3 shadowPos;
varying vec3 sunVec;
varying vec3 upVec;
varying vec3 lightCol;
varying vec3 ambientCol;
varying vec4 misc;

// ===================== PENGATURAN (ubah sesuka hati) =====================
#define SHADOWS                 // bayangan matahari (hapus baris ini kalau FPS rendah)
#define SHADOW_SOFTNESS 1.2
#define SUN_BRIGHTNESS 2.4
#define TORCH_BRIGHTNESS 2.2
#define FOG_DENSITY 1.0
#define EXPOSURE 1.0

float timeSec() {
    // frameTimeCounter tidak ada di semua versi ShadersMod -> jatuh ke worldTime
    return frameTimeCounter > 0.0 ? frameTimeCounter : float(worldTime) * 0.05;
}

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

vec3 aces(vec3 x) {
    return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
}

// tonemap langsung di sini karena buffer cuma 8-bit (tidak bisa simpan HDR)
vec3 tonemap(vec3 c, float sunUp) {
    float e = EXPOSURE * mix(6.0, 1.0, smoothstep(-0.25, -0.02, sunUp));
    return pow(aces(c * e), vec3(1.0 / 2.2));
}

float getShadow(float NdotL) {
#ifdef SHADOWS
    float dist = length(viewPos);
    if (dist > shadowDistance * 0.97) return 1.0;
    vec3 sp = shadowPos;
    float df = length(sp.xy) * 0.85 + 0.15;
    sp.xy = sp.xy / df;
    sp.z = sp.z * 0.2;
    sp = sp * 0.5 + 0.5;
    if (sp.x <= 0.0 || sp.x >= 1.0 || sp.y <= 0.0 || sp.y >= 1.0 || sp.z >= 1.0) return 1.0;
    float bias = (0.00015 + 0.0009 * df * df) * (1.0 + 2.0 * (1.0 - NdotL));
    float r = SHADOW_SOFTNESS / float(shadowMapResolution) * (0.7 + df);
    float ang = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453) * 6.2832;
    vec2 a = vec2(cos(ang), sin(ang)) * r;
    vec2 b = vec2(-a.y, a.x);
    float z = sp.z - bias;
    float lit = step(z, texture2D(shadow, sp.xy + a).r)
              + step(z, texture2D(shadow, sp.xy - a).r)
              + step(z, texture2D(shadow, sp.xy + b * 0.7).r)
              + step(z, texture2D(shadow, sp.xy - b * 0.7).r);
    lit *= 0.25;
    return mix(lit, 1.0, smoothstep(shadowDistance * 0.75, shadowDistance * 0.97, dist));
#else
    return 1.0;
#endif
}

vec3 lightAt(vec3 albedo, vec3 n, float m, bool useShadow) {
    vec2 lm = clamp((coords.zw - 1.0 / 32.0) * (16.0 / 15.0), 0.0, 1.0);
    float sunUp = misc.x;
    vec3 lightVec = sunUp >= 0.0 ? sunVec : -sunVec;
    float NdotL = dot(n, lightVec);
    if (m > 0.5 && m < 1.5) NdotL = 0.35 + 0.65 * abs(NdotL);
    NdotL = max(NdotL, 0.0);
    float skyGate = smoothstep(0.05, 0.35, lm.y);
    float sh = (useShadow && NdotL > 0.0) ? getShadow(NdotL) : skyGate;
    vec3 wn = (vec4(n, 0.0) * gbufferModelView).xyz;
    float hemi = 0.65 + 0.35 * wn.y;
    vec3 direct = lightCol * NdotL * sh * skyGate;
    vec3 ambient = ambientCol * lm.y * lm.y * hemi + vec3(0.030, 0.032, 0.040);
    vec3 torch = vec3(1.0, 0.58, 0.28) * TORCH_BRIGHTNESS * pow(lm.x, 4.0)
               + vec3(1.0, 0.62, 0.32) * 0.25 * pow(lm.x, 2.5);
    vec3 c = albedo * (direct + ambient + torch);
    if (m > 1.5 && m < 2.5) c += albedo * 2.2;
    return c;
}

vec3 applyFog(vec3 c) {
    float dist = length(viewPos);
    vec3 v = viewPos / max(dist, 0.0001);
    float dens = (0.0011 + rainStrength * 0.010) * FOG_DENSITY;
    float fog = 1.0 - exp(-dist * dens);
    fog = max(fog, smoothstep(far * 0.72, far * 1.0, dist));
    c = mix(c, getSky(v, sunVec, upVec, rainStrength), clamp(fog, 0.0, 1.0));
    if (isEyeInWater == 1) {
        float f = 1.0 - exp(-dist * 0.07);
        c = mix(c * vec3(0.55, 0.85, 1.0), vec3(0.012, 0.055, 0.075) * (ambientCol.b * 2.0 + 0.05), f);
    }
    return c;
}

// Ombak: jumlah gelombang sinus dengan arah dan panjang berbeda (tanpa tekstur, jadi tidak ada bug sampler)
float waveH(vec2 p, float t) {
    float h = 0.0;
    h += sin(dot(p, vec2( 0.80,  0.60)) * 0.90 + t * 1.10) * 0.060;
    h += sin(dot(p, vec2(-0.55,  0.83)) * 1.55 + t * 1.45) * 0.040;
    h += sin(dot(p, vec2( 0.96, -0.28)) * 2.70 + t * 2.10) * 0.022;
    h += sin(dot(p, vec2(-0.20, -0.98)) * 4.30 + t * 2.70) * 0.012;
    h += sin(dot(p, vec2( 0.62, -0.78)) * 6.90 + t * 3.60) * 0.007;
    h += sin(dot(p, vec2(-0.93,  0.37)) * 10.3 + t * 4.40) * 0.004;
    return h;
}

vec3 waveNormal(vec2 p, float t) {
    float e = 0.06;
    float h0 = waveH(p, t);
    float hx = waveH(p + vec2(e, 0.0), t);
    float hz = waveH(p + vec2(0.0, e), t);
    return normalize(vec3(-(hx - h0) / e, 1.0, -(hz - h0) / e));
}

void main() {
    vec4 albedo = texture2D(texture, coords.xy) * glcolor;
    float m = misc.y;
    vec3 n = normalize(normal);
    if (m > 2.5) {
        // air: ombak + pantulan langit (fresnel) + kilau matahari
        vec3 wn = (vec4(n, 0.0) * gbufferModelView).xyz;
        if (wn.y > 0.5) n = normalize((gbufferModelView * vec4(waveNormal(misc.zw, timeSec()), 0.0)).xyz);
        vec3 v = normalize(viewPos);
        float cosT = clamp(dot(-v, n), 0.0, 1.0);
        float fres = 0.02 + 0.98 * pow(1.0 - cosT, 5.0);
        vec3 body = mix(albedo.rgb * 0.35, vec3(0.020, 0.090, 0.120), 0.65);
        body = pow(body, vec3(2.2));
        vec3 base = lightAt(body, n, 0.0, true);
        vec2 lm = clamp((coords.zw - 1.0 / 32.0) * (16.0 / 15.0), 0.0, 1.0);
        vec3 refl = getSky(reflect(v, n), sunVec, upVec, rainStrength) * smoothstep(0.2, 0.9, lm.y);
        vec3 lightVec = misc.x >= 0.0 ? sunVec : -sunVec;
        vec3 hv = normalize(lightVec - v);
        float nh = max(dot(n, hv), 0.0);
        float spec = pow(nh, 900.0) * 60.0 + pow(nh, 120.0) * 0.6;
        float sh = getShadow(1.0) * smoothstep(0.05, 0.35, lm.y);
        vec3 c = mix(base, refl, fres) + lightCol * spec * sh;
        c = applyFog(c);
        gl_FragData[0] = vec4(tonemap(c, misc.x), mix(0.62, 0.95, fres));
        return;
    }
    if (albedo.a < 0.02) discard;
    vec3 c = lightAt(pow(albedo.rgb, vec3(2.2)), n, 0.0, true);
    gl_FragData[0] = vec4(tonemap(applyFog(c), misc.x), albedo.a);
}
