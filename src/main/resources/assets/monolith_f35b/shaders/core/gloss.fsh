#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:light.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

in float away;
in float aside;
in vec4 tint;
in vec4 lamp;
in vec4 hurt;
in vec2 uv;
in vec3 look;
in vec3 side;

out vec4 fragColor;

const vec3 LUMA = vec3(0.30, 0.59, 0.11);

// Painted steel, bare metal and glass. The picture of the machine gives the relief of its rivets and seams, the sky and the land are mirrored in it,
// the sun and the moon leave a glint. In the matrix of the texture come: the sun and how strong it is, its colour and how wet everything is.
void main() {
    vec4 skin = texture(Sampler0, uv);
    float h = dot(skin.rgb, LUMA);
    vec3 v = normalize(look), dx = dFdx(look), dy = dFdy(look);
    float hx = dFdx(h), hy = dFdy(h), seam = smoothstep(0.02, 0.09, length(vec2(hx, hy)));          // the grain of the picture is no relief, its seams are
    if (skin.a < 0.1) {
        discard;
    }
    vec3 Sun = TextureMat[0].xyz, glow = TextureMat[1].xyz;
    float power = TextureMat[0].w, wet = TextureMat[1].w;
    vec3 n = normalize(side);
    if (!gl_FrontFacing) {
        n = -n;
    }
    // the relief: what is darker in the picture lies deeper
    vec3 a = cross(dy, n), b = cross(n, dx);
    float det = dot(dx, a), close = clamp(1.0 - away / 30.0, 0.0, 1.0);
    vec3 m = abs(det) * n - sign(det) * (hx * a + hy * b) * (RELIEF * close * close * seam);
    m = dot(m, m) > 1e-20 ? normalize(m) : n;

    float lit = min(1.0, (max(0.0, dot(Light0_Direction, m)) + max(0.0, dot(Light1_Direction, m))) * 0.6 + 0.4);
    float sunny = dot(Sun, m);
    lit = mix(lit, 0.46 + 0.80 * max(0.0, sunny) + 0.10 * max(0.0, 0.3 - sunny) * m.y, 0.62 * power);
    vec3 base = skin.rgb * tint.rgb * ColorModulator.rgb * lit;
    base = mix(hurt.rgb, base, hurt.a);

    vec3 q = dot(m, v) > 0.0 ? -m : m, r = reflect(v, q);
    float c = clamp(-dot(q, v), 0.0, 1.0), f = pow(1.0 - c, 5.0);
    vec3 air = FogColor.rgb, top = air * vec3(0.52, 0.71, 1.02), land = air * vec3(0.32, 0.31, 0.27);
    vec3 env = mix(land, mix(air * 1.05, top, smoothstep(0.03, 0.75, r.y)), smoothstep(-0.05, 0.05, r.y));
    float s = max(0.0, dot(r, Sun));
    vec3 color;
    float alpha = skin.a * tint.a * ColorModulator.a;
#ifdef GLASS
    float mirror = 0.07 + 0.93 * f;
    vec3 glint = glow * (power * (pow(s, 60.0) * 0.35 + pow(s, 900.0) * 2.2));
    color = mix(base, env, min(1.0, mirror * 0.9)) + glint;
    alpha = clamp(alpha + (1.0 - alpha) * mirror * 0.75 + dot(glint, LUMA), 0.0, 1.0);
#else
    float sat = max(skin.r, max(skin.g, skin.b)) - min(skin.r, min(skin.g, skin.b));
    float metal = smoothstep(0.22, 0.60, h) * (1.0 - smoothstep(0.04, 0.16, sat)), dull = smoothstep(0.03, 0.15, h);          // rubber and soot give nothing back
    float shine = (mix(0.50, 0.95, metal) + wet * 0.55) * mix(0.15, 1.0, dull), back = mix(0.10, 0.30, metal) + 0.14 * wet;
#ifdef SOFTEN
    shine *= SOFTEN;                                            // cloth and webbing between the plates
#endif
#ifdef INDOORS
    shine *= smoothstep(1.2, 3.0, away);                       // no sky over one's head in a cabin; the bonnet beyond the glass keeps its own
#endif
    vec3 glint = glow * (power * (pow(s, 9.0) * 0.20 + pow(s, 70.0) * mix(0.50, 0.95, metal)));
    color = base * (1.0 - 0.20 * wet) * (1.0 - 0.45 * back * shine) + (env * (back + (1.0 - back) * f) + glint) * shine;
#endif
    color *= lamp.rgb;
    float fog = max(linear_fog_value(away, FogEnvironmentalStart, FogEnvironmentalEnd), linear_fog_value(aside, FogRenderDistanceStart, FogRenderDistanceEnd)) * FogColor.a;
    fragColor = vec4(mix(color, FogColor.rgb, fog), alpha);
}
