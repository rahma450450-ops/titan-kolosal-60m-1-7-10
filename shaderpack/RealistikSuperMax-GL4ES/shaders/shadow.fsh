#version 120
const int shadowMapResolution = 1024;   // [512 1024 2048]
const float shadowDistance = 96.0;      // [48.0 64.0 96.0 128.0]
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
