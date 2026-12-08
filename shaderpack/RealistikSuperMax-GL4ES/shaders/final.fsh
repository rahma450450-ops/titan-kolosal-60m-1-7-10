#version 120
uniform sampler2D gcolor;
varying vec2 texcoord;
void main() {
    vec3 col = texture2D(gcolor, texcoord).rgb;
    // saturasi sedikit + vignette lembut (tonemap sudah dikerjakan di gbuffers)
    float l = dot(col, vec3(0.299, 0.587, 0.114));
    col = mix(vec3(l), col, 1.06);
    vec2 c = texcoord - 0.5;
    col *= 1.0 - dot(c, c) * 0.40;
    gl_FragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
}
