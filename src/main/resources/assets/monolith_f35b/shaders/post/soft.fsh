#version 330

// Nine points along one line: first across, then down.
uniform sampler2D InSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};
layout(std140) uniform SoftConfig {
    vec2 Way;
};

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec2 s = Way / InSize;
    vec3 c = texture(InSampler, texCoord).rgb * 0.2042;
    c += (texture(InSampler, texCoord + s * 1.4).rgb + texture(InSampler, texCoord - s * 1.4).rgb) * 0.2950;
    c += (texture(InSampler, texCoord + s * 3.3).rgb + texture(InSampler, texCoord - s * 3.3).rgb) * 0.0870;
    c += (texture(InSampler, texCoord + s * 5.2).rgb + texture(InSampler, texCoord - s * 5.2).rgb) * 0.0159;
    fragColor = vec4(c, 1.0);
}
