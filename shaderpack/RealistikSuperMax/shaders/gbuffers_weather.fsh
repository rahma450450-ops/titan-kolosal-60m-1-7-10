#version 120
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
