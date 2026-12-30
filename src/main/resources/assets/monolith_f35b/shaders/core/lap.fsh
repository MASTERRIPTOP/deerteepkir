#version 330

#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

// a picture of the world as it was: what its own alpha holds means nothing
void main() {
    fragColor = vec4(texture(Sampler0, texCoord0).rgb, 1.0) * vertexColor * ColorModulator;
}
