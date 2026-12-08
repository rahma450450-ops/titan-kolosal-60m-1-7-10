#version 120
/* DRAWBUFFERS:0 */
varying vec4 glcolor;
void main() {
    gl_FragData[0] = glcolor;
}
