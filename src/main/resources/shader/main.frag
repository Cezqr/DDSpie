#version 410 core
in vec2 vUV;

out vec4 color;

uniform sampler2D inTexture;
uniform int channelMode;      // 0=RGBA 1=RGB 2=R 3=G 4=B 5=A
uniform int channelColorMode; // 0=grayscale 1=tint
uniform vec2 uvScale;
uniform vec2 uvOffset;

void main() {
    vec2 uv = uvScale * vUV + uvOffset;
    if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) discard;

    vec4 t = texture(inTexture, uv);

    if (channelMode == 0) { color = t;             return; }
    if (channelMode == 1) { color = vec4(t.rgb, 1.0); return; }

    float v;
    if      (channelMode == 2) v = t.r;
    else if (channelMode == 3) v = t.g;
    else if (channelMode == 4) v = t.b;
    else                       v = t.a;

    if (channelColorMode == 0) {
        color = vec4(v, v, v, 1.0);
    } else {
        if      (channelMode == 2) color = vec4(v,   0.0, 0.0, 1.0);
        else if (channelMode == 3) color = vec4(0.0, v,   0.0, 1.0);
        else if (channelMode == 4) color = vec4(0.0, 0.0, v,   1.0);
        else                        color = vec4(1.0, 1.0, 1.0, v);
    }
}