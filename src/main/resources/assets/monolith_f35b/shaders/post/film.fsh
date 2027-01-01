#version 330

// The finished picture of the world, as a film would show it: lights bleed a little, the middle tones have more body, shadows are cool and lights warm.
uniform sampler2D InSampler;
uniform sampler2D NearSampler;
uniform sampler2D WideSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
    vec2 NearSize;
    vec2 WideSize;
};
layout(std140) uniform FilmConfig {
    float Glow;
    float Curve;
    float Colour;
    float Edge;
    float Sharp;
};

in vec2 texCoord;
out vec4 fragColor;

const vec3 LUMA = vec3(0.2126, 0.7152, 0.0722);

void main() {
    vec2 px = 1.0 / InSize;
    vec3 c = texture(InSampler, texCoord).rgb;
    vec3 b = (texture(InSampler, texCoord + vec2(px.x, 0.0)).rgb + texture(InSampler, texCoord - vec2(px.x, 0.0)).rgb + texture(InSampler, texCoord + vec2(0.0, px.y)).rgb + texture(InSampler, texCoord - vec2(0.0, px.y)).rgb) * 0.25;
    c = clamp(c + (c - b) * Sharp * (1.0 - smoothstep(0.06, 0.26, dot(abs(c - b), LUMA))), 0.0, 1.0);
    vec3 g = texture(NearSampler, texCoord).rgb * 0.70 + texture(WideSampler, texCoord).rgb * 0.75;
    c = 1.0 - (1.0 - c) * (1.0 - clamp(g * Glow, 0.0, 1.0));
    float l = dot(c, LUMA);
    vec3 s = c * c * (3.0 - 2.0 * c);
    c = mix(c, s, Curve * smoothstep(0.06, 0.34, l));                     // the dark stays as light as it was: one has to see at night
    l = dot(c, LUMA);
    float sat = max(c.r, max(c.g, c.b)) - min(c.r, min(c.g, c.b));
    c = mix(vec3(l), c, 1.0 + Colour * 0.42 * (1.0 - sat));
    c += Colour * (1.0 - 0.7 * abs(l * 2.0 - 1.0)) * mix(vec3(-0.018, 0.004, 0.032), vec3(0.028, 0.011, -0.024), smoothstep(0.12, 0.78, l));
    vec2 d = texCoord - 0.5;
    c *= 1.0 - Edge * smoothstep(0.16, 0.56, dot(d, d) * 1.15);
    float grain = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453) - 0.5;
    fragColor = vec4(clamp(c + grain / 255.0, 0.0, 1.0), 1.0);
}
