#!/usr/bin/env python3
"""
Generator shader pack "Realistik Super Max" untuk Minecraft 1.7.10
(GLSL Shaders Mod karyonix / ShadersModCore 2.3.x). Semua file GLSL #version 120 (OpenGL 2.1).

Kode bersama (langit, bayangan, ombak) ditulis sekali di sini lalu disalin ke tiap file,
karena ShadersMod 1.7.10 tidak mendukung #include.

    python3 tools/generate_shaderpack.py
    -> shaderpack/RealistikSuperMax/shaders/*.vsh|fsh

Alur render:
  gbuffers_*  : tulis albedo (colortex0), normal (colortex2), lightmap+material (colortex4)
  shadow      : peta bayangan dengan distorsi (resolusi tinggi dekat pemain)
  composite   : pencahayaan deferred (matahari/bulan + bayangan PCF, langit, obor), langit, kabut
  composite1  : pantulan air (screen-space reflection + langit), sinar matahari (god rays)
  final       : bloom, exposure otomatis (gua/luar), tonemap ACES, vignette
"""
import os

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
OUT = os.path.join(ROOT, "shaderpack", "RealistikSuperMax", "shaders")

# material di colortex4.b (kelipatan 0.2 supaya pas di RGBA8)
# 0 padat, 1 daun/tanaman, 2 memancarkan cahaya, 3 air, 4 tangan, 5 tanpa bayangan (awan, garis)

SETTINGS = """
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
"""

TIME = """
float timeSec() {
    // frameTimeCounter tidak ada di semua versi ShadersMod -> jatuh ke worldTime
    return frameTimeCounter > 0.0 ? frameTimeCounter : float(worldTime) * 0.05;
}
"""

SKY = """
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
"""

WAVE = """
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
"""

DISTORT = """
// distorsi peta bayangan: lebih tajam dekat pemain (harus sama di shadow.vsh dan composite)
vec2 distort(vec2 p) {
    float f = length(p) * 0.85 + 0.15;
    return p / f;
}
"""

WAVING = """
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
"""


def gbuf_vsh(entity_attr=False, waving=False, water=False):
    s = "#version 120\n"
    if entity_attr:
        s += "attribute vec4 mc_Entity;\nattribute vec4 mc_midTexCoord;\n"
    s += """
uniform mat4 gbufferModelView;
uniform mat4 gbufferModelViewInverse;
uniform vec3 cameraPosition;
uniform int worldTime;
uniform float frameTimeCounter;
uniform float rainStrength;

varying vec2 texcoord;
varying vec2 lmcoord;
varying vec4 glcolor;
varying vec3 normal;
varying float mat;
varying vec3 worldPos;
"""
    s += TIME
    if waving:
        s += WAVING
    s += """
void main() {
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    lmcoord = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;
    glcolor = gl_Color;
    normal = normalize(gl_NormalMatrix * gl_Normal);
    mat = 0.0;
    vec4 viewPos = gl_ModelViewMatrix * gl_Vertex;
    vec4 wp = gbufferModelViewInverse * viewPos;
    worldPos = wp.xyz + cameraPosition;
"""
    if entity_attr:
        s += """    float id = mc_Entity.x;
    if (id == 18.0 || id == 161.0 || id == 31.0 || id == 32.0 || id == 37.0 || id == 38.0 || id == 59.0
            || id == 83.0 || id == 106.0 || id == 141.0 || id == 142.0 || id == 175.0 || id == 6.0 || id == 111.0)
        mat = 0.2;
    if (id == 10.0 || id == 11.0 || id == 50.0 || id == 51.0 || id == 62.0 || id == 76.0 || id == 89.0
            || id == 91.0 || id == 124.0 || id == 138.0)
        mat = 0.4;
"""
    if water:
        s += "    if (id == 8.0 || id == 9.0) mat = 0.6;\n"
    if waving:
        s += """    // mc_midTexCoord: kalau tidak didukung bernilai 0 -> rumput tidak bergoyang (aman, tidak melayang)
    float top = gl_MultiTexCoord0.t < mc_midTexCoord.t ? 1.0 : 0.0;
    vec3 off = wave(worldPos, id, top);
    if (off != vec3(0.0)) {
        wp.xyz += off;
        viewPos = gbufferModelView * wp;
    }
"""
    s += """    gl_Position = gl_ProjectionMatrix * viewPos;
    gl_FogFragCoord = length(viewPos.xyz);
}
"""
    return s


GBUF_FSH_HEAD = """#version 120
/* DRAWBUFFERS:024 */
uniform sampler2D texture;
uniform vec4 entityColor;

varying vec2 texcoord;
varying vec2 lmcoord;
varying vec4 glcolor;
varying vec3 normal;
varying float mat;
varying vec3 worldPos;
"""


def gbuf_fsh(mat_override=None, alpha_test=0.1, entity=False, normal_expr="normal", alpha_out=None):
    m = "mat" if mat_override is None else mat_override
    s = GBUF_FSH_HEAD + """
void main() {
    vec4 albedo = texture2D(texture, texcoord) * glcolor;
"""
    if entity:
        s += "    albedo.rgb = mix(albedo.rgb, entityColor.rgb, entityColor.a);\n"
    if alpha_test is not None:
        s += "    if (albedo.a < %s) discard;\n" % repr(alpha_test)
    a = "albedo.a" if alpha_out is None else alpha_out
    s += """    gl_FragData[0] = vec4(albedo.rgb, %s);
    gl_FragData[1] = vec4(normalize(%s) * 0.5 + 0.5, 1.0);
    gl_FragData[2] = vec4(lmcoord, %s, 1.0);
}
""" % (a, normal_expr, m)
    return s


WATER_FSH = GBUF_FSH_HEAD + """
uniform mat4 gbufferModelView;
uniform mat4 gbufferModelViewInverse;
uniform int worldTime;
uniform float frameTimeCounter;
""" + TIME + WAVE + """
void main() {
    vec4 albedo = texture2D(texture, texcoord) * glcolor;
    vec3 n = normal;
    float m = mat;
    if (mat > 0.5) {
        // air: warna laut dalam yang jernih, ombak dari posisi dunia
        vec3 wn = (gbufferModelViewInverse * vec4(normal, 0.0)).xyz;
        if (wn.y > 0.5) {
            vec3 w = waveNormal(worldPos.xz, timeSec());
            n = normalize((gbufferModelView * vec4(w, 0.0)).xyz);
        }
        vec3 tint = albedo.rgb;
        albedo.rgb = mix(tint * 0.35, vec3(0.020, 0.090, 0.120), 0.65);
        albedo.a = 0.62;
    } else if (albedo.a < 0.02) {
        discard;
    }
    gl_FragData[0] = albedo;
    gl_FragData[1] = vec4(normalize(n) * 0.5 + 0.5, 1.0);
    gl_FragData[2] = vec4(lmcoord, m, 1.0);
}
"""

SKYBASIC_VSH = """#version 120
varying vec4 glcolor;
void main() {
    glcolor = gl_Color;
    gl_Position = ftransform();
}
"""

# langit vanilla diganti di composite: di sini hanya bintang yang diloloskan
SKYBASIC_FSH = """#version 120
/* DRAWBUFFERS:04 */
varying vec4 glcolor;
void main() {
    bool grey = abs(glcolor.r - glcolor.g) < 0.01 && abs(glcolor.g - glcolor.b) < 0.01;
    if (grey && glcolor.a < 0.99) {
        // bintang (warna abu, alpha = terang bintang, digambar additive)
        gl_FragData[0] = vec4(glcolor.rgb, glcolor.a);
        gl_FragData[1] = vec4(0.0, 0.0, 1.0, glcolor.a);
    } else if (glcolor.a < 0.99) {
        // kipas senja vanilla: dibuang, senja dihitung sendiri
        gl_FragData[0] = vec4(0.0);
        gl_FragData[1] = vec4(0.0);
    } else {
        // kubah langit vanilla: hitam (diganti langit di composite)
        gl_FragData[0] = vec4(0.0, 0.0, 0.0, 1.0);
        gl_FragData[1] = vec4(0.0, 0.0, 1.0, 1.0);
    }
}
"""

SKYTEX_VSH = """#version 120
varying vec2 texcoord;
varying vec4 glcolor;
varying vec3 viewPos;
void main() {
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    glcolor = gl_Color;
    viewPos = (gl_ModelViewMatrix * gl_Vertex).xyz;
    gl_Position = ftransform();
}
"""

# matahari digambar sendiri (cakram HDR) -> tekstur matahari vanilla dibuang, bulan dipertahankan
SKYTEX_FSH = """#version 120
/* DRAWBUFFERS:04 */
uniform sampler2D texture;
uniform vec3 sunPosition;
varying vec2 texcoord;
varying vec4 glcolor;
varying vec3 viewPos;
void main() {
    if (dot(normalize(viewPos), normalize(sunPosition)) > 0.0) discard;
    vec4 c = texture2D(texture, texcoord) * glcolor;
    gl_FragData[0] = c;
    gl_FragData[1] = vec4(0.0, 0.0, 1.0, c.a);
}
"""

WEATHER_FSH = """#version 120
/* DRAWBUFFERS:024 */
uniform sampler2D texture;
varying vec2 texcoord;
varying vec2 lmcoord;
varying vec4 glcolor;
varying vec3 normal;
varying float mat;
varying vec3 worldPos;
void main() {
    vec4 c = texture2D(texture, texcoord) * glcolor;
    if (c.a < 0.02) discard;
    gl_FragData[0] = vec4(c.rgb, c.a * 0.45);
    // normal & lightmap tidak diubah (alpha 0)
    gl_FragData[1] = vec4(0.0);
    gl_FragData[2] = vec4(0.0);
}
"""

SHADOW_VSH = """#version 120
attribute vec4 mc_Entity;
attribute vec4 mc_midTexCoord;
uniform mat4 shadowModelView;
uniform mat4 shadowModelViewInverse;
uniform vec3 cameraPosition;
uniform int worldTime;
uniform float frameTimeCounter;
uniform float rainStrength;
varying vec2 texcoord;
varying vec4 glcolor;
""" + TIME + WAVING + DISTORT + """
void main() {
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    glcolor = gl_Color;
    float id = mc_Entity.x;
    vec4 vp = gl_ModelViewMatrix * gl_Vertex;
    if (id == 8.0 || id == 9.0) {
        // air tidak membuat bayangan
        gl_Position = vec4(10.0, 10.0, 10.0, 1.0);
        return;
    }
    vec4 wp = shadowModelViewInverse * vp;
    vec3 worldPos = wp.xyz + cameraPosition;
    float top = gl_MultiTexCoord0.t < mc_midTexCoord.t ? 1.0 : 0.0;
    vec3 off = wave(worldPos, id, top);
    if (off != vec3(0.0)) {
        wp.xyz += off;
        vp = shadowModelView * wp;
    }
    gl_Position = gl_ProjectionMatrix * vp;
    gl_Position.xy = distort(gl_Position.xy);
    gl_Position.z *= 0.2;
}
"""

SHADOW_FSH = """#version 120
const int shadowMapResolution = 2048;   // [1024 2048 3072 4096]
const float shadowDistance = 128.0;     // [64.0 96.0 128.0 160.0 192.0]
const float sunPathRotation = -35.0;
const bool shadowHardwareFiltering = false;
uniform sampler2D tex;
varying vec2 texcoord;
varying vec4 glcolor;
void main() {
    vec4 c = texture2D(tex, texcoord) * glcolor;
    if (c.a < 0.1) discard;
    gl_FragData[0] = c;
}
"""

COMP_VSH = """#version 120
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
""" + SETTINGS + SKY + """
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
"""

COMP_COMMON_UNI = """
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
"""

COMPOSITE_FSH = """#version 120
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
""" + SETTINGS + COMP_COMMON_UNI + """
uniform sampler2D shadow;
uniform mat4 shadowModelView;
uniform mat4 shadowProjection;
""" + SKY + DISTORT + """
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
"""

COMPOSITE1_FSH = """#version 120
/* DRAWBUFFERS:0 */
""" + SETTINGS + COMP_COMMON_UNI + """
uniform vec3 sunPosition;
""" + SKY + """
vec3 hdr(vec2 uv) { return texture2D(gcolor, uv).rgb * HDR_SCALE; }

// pantulan layar: sinar dipantulkan lalu dilangkahkan di ruang pandang sampai menabrak geometri
vec4 ssr(vec3 vp, vec3 n) {
    vec3 dir = normalize(reflect(normalize(vp), n));
    float stepLen = 0.35 + length(vp) * 0.035;
    vec3 stepV = dir * stepLen;
    vec3 pos = vp + stepV;
    for (int i = 0; i < 30; i++) {
        vec3 sc = toScreen(pos);
        if (sc.x < 0.0 || sc.x > 1.0 || sc.y < 0.0 || sc.y > 1.0 || sc.z > 1.0) break;
        float sd = texture2D(gdepthtex, sc.xy).r;
        if (sd < 1.0) {
            vec3 sv = toView(sc.xy, sd);
            float diff = sv.z - pos.z;
            if (diff > 0.0 && diff < length(stepV) * 2.0 + 0.3) {
                // haluskan titik tabrakan
                vec3 s = stepV;
                for (int j = 0; j < 5; j++) {
                    s *= 0.5;
                    sc = toScreen(pos);
                    sv = toView(sc.xy, texture2D(gdepthtex, sc.xy).r);
                    pos += (sv.z - pos.z > 0.0) ? -s : s;
                }
                sc = toScreen(pos);
                vec2 e = min(sc.xy, 1.0 - sc.xy);
                float fade = clamp(min(e.x, e.y) * 8.0, 0.0, 1.0) * (1.0 - float(i) / 30.0);
                return vec4(hdr(sc.xy), fade);
            }
        }
        stepV *= 1.30;
        pos += stepV;
    }
    return vec4(0.0);
}

void main() {
    vec3 col = hdr(texcoord);
    float depth = texture2D(gdepthtex, texcoord).r;

#ifdef WATER_REFLECTION
    if (depth < 1.0 && isEyeInWater == 0) {
        vec4 aux = texture2D(gaux1, texcoord);
        if (matId(aux.b) == 3.0) {
            vec3 vp = toView(texcoord, depth);
            vec3 v = normalize(vp);
            vec3 n = normalize(texture2D(gnormal, texcoord).rgb * 2.0 - 1.0);
            float cosT = clamp(dot(-v, n), 0.0, 1.0);
            float fres = 0.02 + 0.98 * pow(1.0 - cosT, 5.0);
            vec3 rd = reflect(v, n);
            float skyL = clamp((aux.g - 1.0 / 32.0) * (16.0 / 15.0), 0.0, 1.0);
            vec3 skyRef = getSky(normalize(rd), sunVec, upVec, rainStrength) * smoothstep(0.2, 0.9, skyL);
            vec4 r = ssr(vp, n);
            vec3 refl = mix(skyRef, r.rgb, r.a);
            col = mix(col, refl, clamp(fres, 0.0, 1.0));
        }
    }
#endif

#ifdef GODRAYS
    // sinar matahari: blur radial dari posisi matahari di layar, hanya dari piksel langit
    vec3 lp = sunUp >= 0.0 ? sunPosition : -sunPosition;
    if (lp.z < 0.0) {
        vec4 c = gbufferProjection * vec4(lp, 1.0);
        vec2 sunUV = (c.xy / c.w) * 0.5 + 0.5;
        vec2 delta = (sunUV - texcoord) / 28.0;
        vec2 uv = texcoord;
        float acc = 0.0;
        float w = 1.0;
        float dither = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453);
        uv += delta * dither;
        for (int i = 0; i < 28; i++) {
            uv += delta;
            if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) break;
            acc += step(1.0, texture2D(gdepthtex, uv).r) * w;
            w *= 0.96;
        }
        acc /= 16.0;
        vec2 asp = vec2(viewWidth / viewHeight, 1.0);
        float onScreen = 1.0 - smoothstep(0.4, 1.2, length((sunUV - 0.5) * asp));
        float facing = clamp(dot(normalize(toView(texcoord, 1.0)), normalize(lp)), 0.0, 1.0);
        vec3 rc = lightCol * (0.10 + 0.25 * (1.0 - smoothstep(0.0, 0.4, sunUp)));
        col += rc * acc * onScreen * pow(facing, 3.0) * (1.0 - rainStrength);
    }
#endif
    gl_FragData[0] = vec4(col / HDR_SCALE, 1.0);
}
"""

FINAL_VSH = """#version 120
varying vec2 texcoord;
void main() {
    texcoord = gl_MultiTexCoord0.xy;
    gl_Position = ftransform();
}
"""

FINAL_FSH = """#version 120
""" + SETTINGS + """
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
"""

PROPS = """REALISTIK SUPER MAX - shader pack Minecraft 1.7.10 (GLSL 1.20 / OpenGL 2.1)

Isi: bayangan matahari & bulan (lembut, 2048px), air dengan ombak + pantulan layar + kilau matahari,
langit realistis (siang biru, senja oranye-ungu, malam gelap berbintang), sinar matahari (god rays),
daun & rumput bergoyang, kabut udara, bloom, exposure otomatis (gua lebih terang), tonemap ACES.

CARA PASANG
1. Pasang Forge 1.7.10.
2. Pasang "GLSL Shaders Mod" untuk 1.7.10 (ShadersModCore-v2.3.31-mc1.7.10-f.jar, buatan karyonix)
   ke folder .minecraft/mods. (OptiFine 1.7.10 TIDAK punya fitur shader; boleh dipasang bersama.)
3. Taruh file RealistikSuperMax-1.7.10.zip (JANGAN diekstrak) ke folder .minecraft/shaderpacks.
4. Di game: Options > Shaders... > pilih RealistikSuperMax-1.7.10.zip.

PENGATURAN
Buka zip, edit bagian "PENGATURAN" di atas file shaders/composite.fsh, composite1.fsh, final.fsh:
SUN_BRIGHTNESS, TORCH_BRIGHTNESS, FOG_DENSITY, SHADOW_SOFTNESS, EXPOSURE;
hapus baris #define GODRAYS / WATER_REFLECTION / BLOOM untuk mematikan efek (FPS naik).
Resolusi & jarak bayangan: shadowMapResolution / shadowDistance di shadow.fsh DAN composite.fsh.
Kalau FPS rendah: shadowMapResolution = 1024 dan shadowDistance = 80.0.
"""


def files():
    f = {}
    f["gbuffers_terrain.vsh"] = gbuf_vsh(entity_attr=True, waving=True)
    f["gbuffers_terrain.fsh"] = gbuf_fsh()
    f["gbuffers_water.vsh"] = gbuf_vsh(entity_attr=True, water=True)
    f["gbuffers_water.fsh"] = WATER_FSH
    plain = gbuf_vsh()
    for name in ("entities", "hand", "textured", "textured_lit", "basic", "clouds", "weather"):
        f["gbuffers_%s.vsh" % name] = plain
    f["gbuffers_entities.fsh"] = gbuf_fsh(entity=True)
    f["gbuffers_hand.fsh"] = gbuf_fsh(mat_override="0.8")
    f["gbuffers_textured.fsh"] = gbuf_fsh(alpha_test=0.02)
    f["gbuffers_textured_lit.fsh"] = gbuf_fsh(alpha_test=0.02)
    f["gbuffers_basic.fsh"] = gbuf_fsh(mat_override="1.0", alpha_test=None).replace(
        "texture2D(texture, texcoord) * glcolor", "glcolor")
    f["gbuffers_clouds.fsh"] = gbuf_fsh(mat_override="1.0", alpha_test=0.02)
    f["gbuffers_weather.fsh"] = WEATHER_FSH
    f["gbuffers_skybasic.vsh"] = SKYBASIC_VSH
    f["gbuffers_skybasic.fsh"] = SKYBASIC_FSH
    f["gbuffers_skytextured.vsh"] = SKYTEX_VSH
    f["gbuffers_skytextured.fsh"] = SKYTEX_FSH
    f["shadow.vsh"] = SHADOW_VSH
    f["shadow.fsh"] = SHADOW_FSH
    f["composite.vsh"] = COMP_VSH
    f["composite.fsh"] = COMPOSITE_FSH
    f["composite1.vsh"] = COMP_VSH
    f["composite1.fsh"] = COMPOSITE1_FSH
    f["final.vsh"] = FINAL_VSH
    f["final.fsh"] = FINAL_FSH
    return f


def main():
    os.makedirs(OUT, exist_ok=True)
    for name, src in files().items():
        with open(os.path.join(OUT, name), "w", newline="\n") as fh:
            fh.write(src)
    with open(os.path.join(OUT, "..", "BACA-SAYA.txt"), "w") as fh:
        fh.write(PROPS)
    print("shader pack ditulis ke", os.path.normpath(OUT))


if __name__ == "__main__":
    main()
