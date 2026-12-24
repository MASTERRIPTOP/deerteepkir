#version 330

#moj_import <minecraft:globals.glsl>

// What a sight makes of the picture. Look: 0 glass, 1 day screen, 2 night tube, 3 heat.
uniform sampler2D InSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

// the four of the tint come last: after a vector of three the game and the driver count the bytes differently
layout(std140) uniform OpticConfig {
    float Look;
    float Grain;
    vec4 Tone;
};
#define Tint Tone.rgb

in vec2 texCoord;
out vec4 fragColor;

const vec3 LUMA = vec3(0.30, 0.59, 0.11);

float hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}
vec3 at(vec2 uv) { return texture(InSampler, clamp(uv, vec2(0.001), vec2(0.999))).rgb; }

// warm things are drawn without any green in them; the haze of the distance puts a little of it back
float warmth(vec3 c) {
    float m = min(c.r, c.b), d = m - c.g;
    return smoothstep(0.015, 0.075, d) * smoothstep(0.66, 0.46, c.g / max(m, 0.002));
}
// how hot a warm thing is: blue says so
float heatOf(vec3 c) {
    float w = warmth(c);
    float hot = clamp((c.b / max(c.r, 0.01) - 0.45) * 1.6, 0.0, 1.0), shape = clamp(c.r * 1.7, 0.0, 1.0);
    float fire = smoothstep(0.30, 0.62, c.r - c.b) * smoothstep(0.55, 0.9, c.r);       // flames, lava, lamps
    return max(w * (0.60 + 0.26 * hot + 0.20 * shape), fire);
}

void main() {
    vec2 px = 1.0 / InSize, d = texCoord - 0.5;
    float aspect = InSize.x / InSize.y, r2 = dot(d * vec2(aspect, 1.0), d * vec2(aspect, 1.0)), t = floor(GameTime * 24000.0 * 1.5);
    vec3 c;
    if (Look < 0.5) {
        // old glass: colours part towards the rim, the edge is soft, the coating is warm
        vec2 o = d * r2 * 0.012;
        float soft = r2 * 7.0;
        c = vec3(0.0);
        for (int i = 0; i < 5; i++) {
            vec2 s = (i == 0 ? vec2(0.0) : i == 1 ? vec2(1.0, 0.4) : i == 2 ? vec2(-0.4, 1.0) : i == 3 ? vec2(-1.0, -0.4) : vec2(0.4, -1.0)) * px * soft;
            c += vec3(at(texCoord + s + o).r, at(texCoord + s).g, at(texCoord + s - o).b);
        }
        c /= 5.0;
        float l = dot(c, LUMA);
        c = mix(vec3(l), c, 0.86) * Tint;
        c = c * 0.93 + 0.022;
        c *= 1.0 - 0.9 * smoothstep(0.08, 0.26, r2);
    } else if (Look < 1.5) {
        // a television camera: sharpened, a little pale, with lines
        c = at(texCoord);
        vec3 b = (at(texCoord + vec2(px.x, 0.0)) + at(texCoord - vec2(px.x, 0.0)) + at(texCoord + vec2(0.0, px.y)) + at(texCoord - vec2(0.0, px.y))) * 0.25;
        c += (c - b) * 0.75;
        float l = dot(c, LUMA);
        c = mix(vec3(l), c, 0.84) * Tint;
        c *= 0.965 + 0.035 * sin(gl_FragCoord.y * 2.2);
        c += (hash(gl_FragCoord.xy + t * 17.0) - 0.5) * Grain;
    } else if (Look < 2.5) {
        // the green tube: every bright point blooms, the dark crawls
        float l = 0.0, w = 0.0;
        for (int y = -2; y <= 2; y++) for (int x = -2; x <= 2; x++) {
            float k = exp(-float(x * x + y * y) * 0.35);
            l += dot(at(texCoord + vec2(x, y) * px * 1.6), LUMA) * k; w += k;
        }
        l /= w;
        float s = dot(at(texCoord), LUMA);
        l = mix(l, s, 0.72) + max(0.0, l - 0.55) * 0.9;
        l = 1.22 * l / (l * 0.95 + 0.40);                                                 // the tube does not go blind in daylight
        l += (hash(floor(gl_FragCoord.xy / 1.5) + t * 13.0) - 0.5) * Grain * (1.4 - clamp(l, 0.0, 1.0));
        l *= 1.0 - 0.8 * smoothstep(0.10, 0.42, r2);
        c = Tint * l + vec3(1.0) * max(0.0, l - 0.85) * 0.7;
    } else {
        // heat: the ground is grey and flat, the sky is cold, what is warm shines
        float h = 0.0, g = 0.0, w = 0.0, halo = 0.0;
        for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) {
            float k = x == 0 && y == 0 ? 2.0 : 1.0;
            vec3 q = at(texCoord + vec2(x, y) * px);
            h += heatOf(q) * k; g += dot(q, LUMA) * k * (1.0 - warmth(q)); w += k;
        }
        for (int i = 0; i < 12; i++) { float a = float(i) * 0.5236; halo += heatOf(at(texCoord + vec2(cos(a), sin(a)) * px * (i % 2 == 0 ? 5.0 : 10.0))); }
        h /= w; g /= w; halo /= 12.0;
        vec3 q = at(texCoord);
        float sky = smoothstep(1.12, 1.38, q.b / max(q.r, 0.02)) * smoothstep(0.01, 0.05, q.b - q.g) * smoothstep(0.35, 0.7, q.b) * (1.0 - warmth(q));
        float ground = mix(0.10 + pow(g, 0.8) * 0.40, 0.05, sky);
        float v = mix(ground, 1.0, 0.0) * (1.0 - clamp(h, 0.0, 1.0)) + h * 0.98 + halo * 0.10 * (1.0 - h);
        v += (hash(floor(gl_FragCoord.xy / 1.5) + t * 11.0) - 0.5) * Grain;
        v += (hash(vec2(floor(gl_FragCoord.y / 2.0), t)) - 0.5) * 0.012;
        v = clamp(v, 0.0, 1.0);
        c = Tint * v * (Tint.r < 0.9 ? 1.0 : 1.0) + (Tint.r < 0.9 ? vec3(0.75, 0.6, 0.55) * smoothstep(0.8, 1.0, v) : vec3(0.0));
    }
    fragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}
