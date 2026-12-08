#version 120
attribute vec4 mc_Entity;
attribute vec4 mc_midTexCoord;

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

float timeSec() {
    // frameTimeCounter tidak ada di semua versi ShadersMod -> jatuh ke worldTime
    return frameTimeCounter > 0.0 ? frameTimeCounter : float(worldTime) * 0.05;
}

void main() {
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    lmcoord = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;
    glcolor = gl_Color;
    normal = normalize(gl_NormalMatrix * gl_Normal);
    mat = 0.0;
    vec4 viewPos = gl_ModelViewMatrix * gl_Vertex;
    vec4 wp = gbufferModelViewInverse * viewPos;
    worldPos = wp.xyz + cameraPosition;
    float id = mc_Entity.x;
    if (id == 18.0 || id == 161.0 || id == 31.0 || id == 32.0 || id == 37.0 || id == 38.0 || id == 59.0
            || id == 83.0 || id == 106.0 || id == 141.0 || id == 142.0 || id == 175.0 || id == 6.0 || id == 111.0)
        mat = 0.2;
    if (id == 10.0 || id == 11.0 || id == 50.0 || id == 51.0 || id == 62.0 || id == 76.0 || id == 89.0
            || id == 91.0 || id == 124.0 || id == 138.0)
        mat = 0.4;
    if (id == 8.0 || id == 9.0) mat = 0.6;
    gl_Position = gl_ProjectionMatrix * viewPos;
    gl_FogFragCoord = length(viewPos.xyz);
}
