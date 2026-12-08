#version 120
/* DRAWBUFFERS:024 */
uniform sampler2D texture;
uniform vec4 entityColor;

varying vec2 texcoord;
varying vec2 lmcoord;
varying vec4 glcolor;
varying vec3 normal;
varying float mat;
varying vec3 worldPos;

uniform mat4 gbufferModelView;
uniform mat4 gbufferModelViewInverse;
uniform int worldTime;
uniform float frameTimeCounter;

float timeSec() {
    // frameTimeCounter tidak ada di semua versi ShadersMod -> jatuh ke worldTime
    return frameTimeCounter > 0.0 ? frameTimeCounter : float(worldTime) * 0.05;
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
