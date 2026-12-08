#version 120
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

float timeSec() {
    // frameTimeCounter tidak ada di semua versi ShadersMod -> jatuh ke worldTime
    return frameTimeCounter > 0.0 ? frameTimeCounter : float(worldTime) * 0.05;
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

// distorsi peta bayangan: lebih tajam dekat pemain (harus sama di shadow.vsh dan composite)
vec2 distort(vec2 p) {
    float f = length(p) * 0.85 + 0.15;
    return p / f;
}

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
