#version 120
attribute vec4 mc_Entity;
attribute vec4 mc_midTexCoord;

uniform mat4 gbufferModelView;
uniform mat4 gbufferModelViewInverse;
uniform mat4 shadowModelView;
uniform mat4 shadowProjection;
uniform vec3 cameraPosition;
uniform vec3 sunPosition;
uniform vec3 upPosition;
uniform int worldTime;
uniform float frameTimeCounter;
uniform float rainStrength;

varying vec4 coords;      // xy = tekstur, zw = lightmap
varying vec4 glcolor;
varying vec3 normal;
varying vec3 viewPos;
varying vec3 shadowPos;
varying vec3 sunVec;
varying vec3 upVec;
varying vec3 lightCol;
varying vec3 ambientCol;
varying vec4 misc;        // x = sunUp, y = material, zw = posisi dunia xz (untuk ombak)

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

// daun & rumput bergoyang ditiup angin (harus sama di gbuffers_terrain dan shadow)
vec3 wave(vec3 worldPos, float id, float top) {
    float t = timeSec();
    float rain = rainStrength;
    float str = 1.0 + rain * 1.5;
    if (id == 18.0 || id == 161.0) {
        float a = sin(t * 1.7 + worldPos.x * 0.6 + worldPos.z * 0.4) * 0.03
                + sin(t * 2.9 + worldPos.y * 1.3 + worldPos.x) * 0.02;
        return vec3(a, a * 0.4, -a * 0.7) * str;
    }
    if (top > 0.5 && (id == 31.0 || id == 37.0 || id == 38.0 || id == 59.0 || id == 141.0
            || id == 142.0 || id == 6.0 || id == 175.0)) {
        float a = sin(t * 2.2 + worldPos.x * 0.7 + worldPos.z * 0.5) * 0.07
                + sin(t * 3.3 + worldPos.z * 1.1) * 0.03;
        return vec3(a, 0.0, a * 0.6) * str;
    }
    return vec3(0.0);
}

void main() {
    coords.xy = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    coords.zw = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;
    glcolor = gl_Color;
    normal = normalize(gl_NormalMatrix * gl_Normal);
    float matv = 0.0;
    vec4 vp = gl_ModelViewMatrix * gl_Vertex;
    vec4 wp = gbufferModelViewInverse * vp;
    vec3 worldPos = wp.xyz + cameraPosition;
    float id = mc_Entity.x;
    if (id == 18.0 || id == 161.0 || id == 31.0 || id == 32.0 || id == 37.0 || id == 38.0 || id == 59.0
            || id == 83.0 || id == 106.0 || id == 141.0 || id == 142.0 || id == 175.0 || id == 6.0 || id == 111.0)
        matv = 1.0;
    if (id == 10.0 || id == 11.0 || id == 50.0 || id == 51.0 || id == 62.0 || id == 76.0 || id == 89.0
            || id == 91.0 || id == 124.0 || id == 138.0)
        matv = 2.0;
    float top = gl_MultiTexCoord0.t < mc_midTexCoord.t ? 1.0 : 0.0;
    vec3 off = wave(worldPos, id, top);
    if (off != vec3(0.0)) {
        wp.xyz += off;
        vp = gbufferModelView * wp;
    }
    viewPos = vp.xyz;
    vec3 wn = (gbufferModelViewInverse * vec4(normal, 0.0)).xyz;
    float dist = length(vp.xyz);
    // posisi di peta bayangan (distorsi dikerjakan per piksel di fragment shader)
    shadowPos = (shadowProjection * shadowModelView * vec4(wp.xyz + wn * (0.05 + dist * 0.003), 1.0)).xyz;

    sunVec = normalize(sunPosition);
    upVec = normalize(upPosition);
    float su = dot(sunVec, upVec);
    lightCol = sunLightColor(su, rainStrength) + moonLightColor(su, rainStrength);
    vec3 a = getSky(upVec, sunVec, upVec, rainStrength) * 0.55
           + getSky(normalize(upVec + sunVec * 0.3), sunVec, upVec, rainStrength) * 0.25;
    ambientCol = mix(vec3(dot(a, vec3(0.30, 0.59, 0.11))), a, 0.6);
    misc = vec4(su, matv, worldPos.xz);
    gl_Position = gl_ProjectionMatrix * vp;
}
