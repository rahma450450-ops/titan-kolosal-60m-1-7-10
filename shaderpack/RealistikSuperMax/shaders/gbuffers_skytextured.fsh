#version 120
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
