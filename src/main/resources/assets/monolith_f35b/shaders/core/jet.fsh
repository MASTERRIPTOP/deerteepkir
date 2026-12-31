#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

// light and thin cloud: the haze does not paint them in its own colour, it only lets less of them through, and nothing is too thin to be drawn
void main() {
    vec4 picture = texture(Sampler0, texCoord0);
#ifdef SOFT
    picture = vec4(1.0, 1.0, 1.0, picture.r * picture.a);
#endif
    vec4 color = picture * vertexColor * ColorModulator;
    float air = linear_fog_value(sphericalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd) * FogColor.a;
    float edge = linear_fog_value(cylindricalVertexDistance, FogRenderDistanceStart, FogRenderDistanceEnd) * FogColor.a;
    fragColor = vec4(color.rgb, color.a * (1.0 - air) * (1.0 - edge * HAZE));
#ifdef CUT
    if (fragColor.a < CUT) {
        discard;
    }
#endif
}
