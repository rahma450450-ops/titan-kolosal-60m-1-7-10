#version 120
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
