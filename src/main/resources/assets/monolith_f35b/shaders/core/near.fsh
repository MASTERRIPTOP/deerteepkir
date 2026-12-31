#version 330

uniform sampler2D Sampler0;

in vec2 texCoord0;

out vec4 fragColor;

// paints nothing: it only says that these walls stand before everything that is still to be drawn, water, rain and smoke
void main() {
    if (texture(Sampler0, texCoord0).a < 0.1) {
        discard;
    }
    gl_FragDepth = 0.0;
    fragColor = vec4(0.0);
}
