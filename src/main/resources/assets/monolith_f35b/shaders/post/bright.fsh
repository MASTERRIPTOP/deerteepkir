#version 330

// What shines in the picture, and nothing else. Snow and clouds shine less than fire and lamps do.
uniform sampler2D InSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};
layout(std140) uniform BrightConfig {
    float Knee;
};

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec2 o = 0.25 / OutSize;
    vec3 c = (texture(InSampler, texCoord + o).rgb + texture(InSampler, texCoord - o).rgb + texture(InSampler, texCoord + vec2(o.x, -o.y)).rgb + texture(InSampler, texCoord + vec2(-o.x, o.y)).rgb) * 0.25;
    float m = max(c.r, max(c.g, c.b)), warm = clamp((c.r - c.b) * 2.4 + 0.34, 0.22, 1.0);
    fragColor = vec4(c * smoothstep(Knee, 1.0, m) * warm, 1.0);
}
