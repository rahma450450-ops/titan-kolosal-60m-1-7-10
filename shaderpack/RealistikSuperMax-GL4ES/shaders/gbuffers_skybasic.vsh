#version 120
uniform vec3 sunPosition;
uniform vec3 upPosition;
varying vec4 glcolor;
varying vec3 viewPos;
varying vec3 sunVec;
varying vec3 upVec;
void main() {
    glcolor = gl_Color;
    viewPos = (gl_ModelViewMatrix * gl_Vertex).xyz;
    sunVec = normalize(sunPosition);
    upVec = normalize(upPosition);
    gl_Position = ftransform();
}
