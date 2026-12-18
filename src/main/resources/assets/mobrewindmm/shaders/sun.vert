#version 120

varying vec2 uv;
varying vec4 edge;

void main() {
    uv = gl_MultiTexCoord0.xy;
    edge = gl_Color;
    gl_Position = gl_ProjectionMatrix * gl_Vertex;
}
