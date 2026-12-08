#version 120
/* DRAWBUFFERS:04 */
varying vec4 glcolor;
void main() {
    bool grey = abs(glcolor.r - glcolor.g) < 0.01 && abs(glcolor.g - glcolor.b) < 0.01;
    if (grey && glcolor.a < 0.99) {
        // bintang (warna abu, alpha = terang bintang, digambar additive)
        gl_FragData[0] = vec4(glcolor.rgb, glcolor.a);
        gl_FragData[1] = vec4(0.0, 0.0, 1.0, glcolor.a);
    } else if (glcolor.a < 0.99) {
        // kipas senja vanilla: dibuang, senja dihitung sendiri
        gl_FragData[0] = vec4(0.0);
        gl_FragData[1] = vec4(0.0);
    } else {
        // kubah langit vanilla: hitam (diganti langit di composite)
        gl_FragData[0] = vec4(0.0, 0.0, 0.0, 1.0);
        gl_FragData[1] = vec4(0.0, 0.0, 1.0, 1.0);
    }
}
