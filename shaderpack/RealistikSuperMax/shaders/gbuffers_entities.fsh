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

void main() {
    vec4 albedo = texture2D(texture, texcoord) * glcolor;
    albedo.rgb = mix(albedo.rgb, entityColor.rgb, entityColor.a);
    if (albedo.a < 0.1) discard;
    gl_FragData[0] = vec4(albedo.rgb, albedo.a);
    gl_FragData[1] = vec4(normalize(normal) * 0.5 + 0.5, 1.0);
    gl_FragData[2] = vec4(lmcoord, mat, 1.0);
}
