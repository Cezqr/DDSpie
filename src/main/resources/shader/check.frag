#version 410 core
in vec2 vUV;
out vec4 color;

uniform vec2  origin;
uniform float checkSize;
uniform vec2  uvScale;
uniform vec2  uvOffset;

void main() {
    vec2 uv = uvScale * vUV + uvOffset;
    if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) discard;

    vec2 p = floor((gl_FragCoord.xy - origin) / checkSize);
    float v = mod(p.x + p.y, 2.0);
    vec3 col = mix(vec3(0.62), vec3(0.82), v);
    color = vec4(col, 1.0);
}