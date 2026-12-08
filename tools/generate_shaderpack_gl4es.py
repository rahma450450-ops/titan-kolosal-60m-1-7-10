#!/usr/bin/env python3
"""
Shader pack "Realistik Super Max GL4ES" — versi untuk Android (PojavLauncher / Amethyst) dengan renderer
GL4ES, mis. HP Helio G99 (Mali-G57).

Kenapa versi terpisah: versi biasa memakai deferred rendering (menulis 3 buffer sekaligus: warna, normal,
lightmap). GL4ES berjalan di atas OpenGL ES 2 yang tidak bisa menulis banyak buffer (MRT) -> buffer
normal & lightmap kosong -> semua blok hitam. Versi ini FORWARD: cahaya, bayangan, kabut, air, dan tonemap
dihitung langsung saat blok digambar, hanya memakai 1 buffer warna 8-bit + depth.

Aturan GLSL supaya aman diterjemahkan GL4ES ke GLSL ES 1.00:
- tidak ada konversi int->float otomatis (semua angka pecahan ditulis 1.0, float(i))
- tidak ada array constructor, tidak ada mat3(mat4), loop dengan batas konstan
- semua .fsh dicek juga sebagai GLSL ES 1.00

    python3 tools/generate_shaderpack_gl4es.py
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import generate_shaderpack as base  # noqa: E402

ROOT = base.ROOT
PACK = os.path.join(ROOT, "shaderpack", "RealistikSuperMax-GL4ES")
OUT = os.path.join(PACK, "shaders")

SETTINGS = """
// ===================== PENGATURAN (ubah sesuka hati) =====================
#define SHADOWS                 // bayangan matahari (hapus baris ini kalau FPS rendah)
#define SHADOW_SOFTNESS 1.2
#define SUN_BRIGHTNESS 2.4
#define TORCH_BRIGHTNESS 2.2
#define FOG_DENSITY 1.0
#define EXPOSURE 1.0
"""

LIGHT_COMMON = """
vec3 aces(vec3 x) {
    return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
}

// tonemap langsung di sini karena buffer cuma 8-bit (tidak bisa simpan HDR)
vec3 tonemap(vec3 c, float sunUp) {
    float e = EXPOSURE * mix(6.0, 1.0, smoothstep(-0.25, -0.02, sunUp));
    return pow(aces(c * e), vec3(1.0 / 2.2));
}
"""

# ---------------------------------------------------------------- vertex shader umum (forward)
def vsh(entity_attr=False, waving=False, water=False, shadows=True):
    s = "#version 120\n"
    if entity_attr:
        s += "attribute vec4 mc_Entity;\nattribute vec4 mc_midTexCoord;\n"
    s += """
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
""" + SETTINGS + base.TIME + base.SKY
    if waving:
        s += base.WAVING
    s += """
void main() {
    coords.xy = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    coords.zw = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;
    glcolor = gl_Color;
    normal = normalize(gl_NormalMatrix * gl_Normal);
    float matv = 0.0;
    vec4 vp = gl_ModelViewMatrix * gl_Vertex;
    vec4 wp = gbufferModelViewInverse * vp;
    vec3 worldPos = wp.xyz + cameraPosition;
"""
    if entity_attr:
        s += """    float id = mc_Entity.x;
    if (id == 18.0 || id == 161.0 || id == 31.0 || id == 32.0 || id == 37.0 || id == 38.0 || id == 59.0
            || id == 83.0 || id == 106.0 || id == 141.0 || id == 142.0 || id == 175.0 || id == 6.0 || id == 111.0)
        matv = 1.0;
    if (id == 10.0 || id == 11.0 || id == 50.0 || id == 51.0 || id == 62.0 || id == 76.0 || id == 89.0
            || id == 91.0 || id == 124.0 || id == 138.0)
        matv = 2.0;
"""
    if water:
        s += "    if (id == 8.0 || id == 9.0) matv = 3.0;\n"
    if waving:
        s += """    float top = gl_MultiTexCoord0.t < mc_midTexCoord.t ? 1.0 : 0.0;
    vec3 off = wave(worldPos, id, top);
    if (off != vec3(0.0)) {
        wp.xyz += off;
        vp = gbufferModelView * wp;
    }
"""
    s += """    viewPos = vp.xyz;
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
"""
    return s


FSH_HEAD = """#version 120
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
""" + SETTINGS + base.TIME + base.SKY + LIGHT_COMMON + """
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
"""


def fsh(kind):
    """kind: solid | entity | hand | particle | clouds | water"""
    s = FSH_HEAD
    if kind == "water":
        s += base.WAVE
    s += "\nvoid main() {\n    vec4 albedo = texture2D(texture, coords.xy) * glcolor;\n"
    if kind == "entity":
        s += "    albedo.rgb = mix(albedo.rgb, entityColor.rgb, entityColor.a);\n"
    if kind == "water":
        s += """    float m = misc.y;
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
"""
        return s
    if kind in ("solid", "entity", "hand"):
        s += "    if (albedo.a < 0.1) discard;\n"
    else:
        s += "    if (albedo.a < 0.02) discard;\n"
    if kind == "clouds":
        s += """    vec3 a = pow(albedo.rgb, vec3(2.2));
    vec3 c = a * (ambientCol * 0.9 + lightCol * 0.35 + 0.05);
"""
    else:
        use_shadow = "true" if kind in ("solid", "entity") else "false"
        s += "    vec3 c = lightAt(pow(albedo.rgb, vec3(2.2)), normalize(normal), misc.y, %s);\n" % use_shadow
    s += """    c = applyFog(c);
    gl_FragData[0] = vec4(tonemap(c, misc.x), albedo.a);
}
"""
    return s


SKYBASIC_VSH = """#version 120
uniform vec3 sunPosition;
uniform vec3 upPosition;
varying vec4 glcolor;
varying vec3 viewPos;
varying vec3 sunVec;
varying vec3 upVec;
void main() {
    glcolor = gl_Color;
    viewPos = (gl_ModelViewMatrix * gl_Vertex).xyz;
    sunVec = normalize(sunPosition);
    upVec = normalize(upPosition);
    gl_Position = ftransform();
}
"""

SKYBASIC_FSH = """#version 120
/* DRAWBUFFERS:0 */
uniform float rainStrength;
varying vec4 glcolor;
varying vec3 viewPos;
varying vec3 sunVec;
varying vec3 upVec;
""" + SETTINGS + base.SKY + LIGHT_COMMON + """
void main() {
    bool grey = abs(glcolor.r - glcolor.g) < 0.01 && abs(glcolor.g - glcolor.b) < 0.01;
    float sunUp = dot(sunVec, upVec);
    if (grey && glcolor.a < 0.99) {
        // bintang
        gl_FragData[0] = vec4(glcolor.rgb, glcolor.a * (1.0 - rainStrength));
    } else if (glcolor.a < 0.99) {
        // kipas senja vanilla dibuang
        gl_FragData[0] = vec4(0.0);
    } else {
        vec3 v = normalize(viewPos);
        vec3 c = getSky(v, sunVec, upVec, rainStrength);
        c += smoothstep(0.99935, 0.99965, dot(v, sunVec)) * sunLightColor(sunUp, rainStrength) * 18.0;
        gl_FragData[0] = vec4(tonemap(c, sunUp), 1.0);
    }
}
"""

SKYTEX_FSH = base.SKYTEX_FSH.replace("/* DRAWBUFFERS:04 */", "/* DRAWBUFFERS:0 */").replace(
    "    gl_FragData[1] = vec4(0.0, 0.0, 1.0, c.a);\n", "")

BASIC_FSH = """#version 120
/* DRAWBUFFERS:0 */
varying vec4 glcolor;
void main() {
    gl_FragData[0] = glcolor;
}
"""

BASIC_VSH = """#version 120
varying vec4 glcolor;
void main() {
    glcolor = gl_Color;
    gl_Position = ftransform();
}
"""

WEATHER_FSH = """#version 120
/* DRAWBUFFERS:0 */
uniform sampler2D texture;
varying vec4 coords;
varying vec4 glcolor;
varying vec3 ambientCol;
void main() {
    vec4 c = texture2D(texture, coords.xy) * glcolor;
    if (c.a < 0.02) discard;
    gl_FragData[0] = vec4(c.rgb * clamp(ambientCol * 1.6 + 0.25, 0.0, 1.0), c.a * 0.45);
}
"""

FINAL_VSH = base.FINAL_VSH

FINAL_FSH = """#version 120
uniform sampler2D gcolor;
varying vec2 texcoord;
void main() {
    vec3 col = texture2D(gcolor, texcoord).rgb;
    // saturasi sedikit + vignette lembut (tonemap sudah dikerjakan di gbuffers)
    float l = dot(col, vec3(0.299, 0.587, 0.114));
    col = mix(vec3(l), col, 1.06);
    vec2 c = texcoord - 0.5;
    col *= 1.0 - dot(c, c) * 0.40;
    gl_FragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
}
"""

SHADOW_FSH = base.SHADOW_FSH.replace("const int shadowMapResolution = 2048;   // [1024 2048 3072 4096]",
                                     "const int shadowMapResolution = 1024;   // [512 1024 2048]").replace(
    "const float shadowDistance = 128.0;     // [64.0 96.0 128.0 160.0 192.0]",
    "const float shadowDistance = 96.0;      // [48.0 64.0 96.0 128.0]")

README = """REALISTIK SUPER MAX - GL4ES (Android: PojavLauncher / Amethyst, renderer GL4ES, mis. Helio G99)

Versi ini dibuat khusus untuk renderer GL4ES (OpenGL 2.1 di atas OpenGL ES 2).
Kalau pakai renderer Vulkan (Zink) atau PC, pakai RealistikSuperMax-1.7.10.zip (lebih lengkap).

Isi: bayangan matahari/bulan, air berombak + pantulan langit + kilau matahari, langit siang/senja/malam
dengan cakram matahari, bintang & bulan, daun bergoyang, kabut, tonemap ACES.

CARA PASANG
1. Forge 1.7.10 + GLSL Shaders Mod 1.7.10 (ShadersModCore 2.3.x karyonix) di folder mods.
2. Taruh RealistikSuperMax-GL4ES-1.7.10.zip (JANGAN diekstrak) di folder .minecraft/shaderpacks.
3. Options > Shaders > pilih RealistikSuperMax-GL4ES.

FPS RENDAH?
Buka zip, di file shaders/*.fsh hapus baris "#define SHADOWS" (bayangan mati, FPS naik banyak),
atau ganti shadowMapResolution = 512 dan shadowDistance = 64.0 di shadow.fsh dan file gbuffers_*.fsh.
"""


def files():
    f = {}
    f["gbuffers_terrain.vsh"] = vsh(entity_attr=True, waving=True)
    f["gbuffers_terrain.fsh"] = fsh("solid")
    f["gbuffers_water.vsh"] = vsh(entity_attr=True, water=True)
    f["gbuffers_water.fsh"] = fsh("water")
    plain = vsh()
    for name in ("entities", "hand", "textured", "textured_lit", "clouds", "weather"):
        f["gbuffers_%s.vsh" % name] = plain
    f["gbuffers_entities.fsh"] = fsh("entity")
    f["gbuffers_hand.fsh"] = fsh("hand")
    f["gbuffers_textured.fsh"] = fsh("particle")
    f["gbuffers_textured_lit.fsh"] = fsh("particle")
    f["gbuffers_clouds.fsh"] = fsh("clouds")
    f["gbuffers_weather.fsh"] = WEATHER_FSH
    f["gbuffers_basic.vsh"] = BASIC_VSH
    f["gbuffers_basic.fsh"] = BASIC_FSH
    f["gbuffers_skybasic.vsh"] = SKYBASIC_VSH
    f["gbuffers_skybasic.fsh"] = SKYBASIC_FSH
    f["gbuffers_skytextured.vsh"] = base.SKYTEX_VSH
    f["gbuffers_skytextured.fsh"] = SKYTEX_FSH
    f["shadow.vsh"] = base.SHADOW_VSH
    f["shadow.fsh"] = SHADOW_FSH
    f["final.vsh"] = FINAL_VSH
    f["final.fsh"] = FINAL_FSH
    return f


def main():
    os.makedirs(OUT, exist_ok=True)
    for name in os.listdir(OUT):
        os.remove(os.path.join(OUT, name))
    for name, src in files().items():
        with open(os.path.join(OUT, name), "w", newline="\n") as fh:
            fh.write(src)
    with open(os.path.join(PACK, "BACA-SAYA.txt"), "w") as fh:
        fh.write(README)
    print("shader pack GL4ES ditulis ke", os.path.normpath(OUT))


if __name__ == "__main__":
    main()
