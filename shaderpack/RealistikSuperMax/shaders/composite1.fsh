#version 120
/* DRAWBUFFERS:0 */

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

uniform vec3 sunPosition;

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
