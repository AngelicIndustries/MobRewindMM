#version 120

uniform sampler2D sprite;
uniform bool shaderPack;

// Display-space sunlight after the pack has tone mapped the sky.
const vec3 sunlight = vec3(1.0, 0.94, 0.86);
varying vec2 uv;
varying vec4 edge;

void main() {
    if (uv.x < -1.5) {
        // Only soften the outside edge of each 3D shell, in screen pixels.
        vec3 pixels = edge.rgb / max(fwidth(edge.rgb), vec3(0.00001));
        float coverage = smoothstep(0.0, 1.25, min(pixels.x, min(pixels.y, pixels.z)));
        vec3 tint = edge.a > 0.5 ? vec3(1.0) : vec3(1.0, 1.0, 0.4);
        gl_FragColor = vec4(tint, edge.a * coverage);
    } else if (edge.a < 0.5) {
        if (!shaderPack) {
            float a = texture2D(sprite, uv * 0.5 + 0.5).a;
            gl_FragColor = vec4(1.0, 1.0, 0.3, step(0.25, a) * a * (2.0 - a));
            return;
        }
        // Filter the radial falloff of the pinned glow instead of cutting it at the particle alpha threshold.
        float radius = length(uv);
        float index = clamp(radius * 16.0 - 0.5, 0.0, 14.999);
        vec2 sampleUV = vec2(16.5 + floor(index), 16.5) / 32.0;
        float alpha = mix(texture2D(sprite, sampleUV).a, texture2D(sprite, sampleUV + vec2(1.0/32.0, 0.0)).a, fract(index));
        // Combine both glow layers in one pass and let the rim taper into the world.
        alpha *= 2.0 - alpha;
        vec3 halo = mix(vec3(1.0), sunlight, smoothstep(0.05, 0.52, radius));
        gl_FragColor = vec4(halo, 0.82 * alpha * (1.0 - smoothstep(0.6, 1.0, radius)));
    } else {
        float r = length(uv) * 1.125;
        float aa = clamp(fwidth(r) * 0.65, 0.055, 0.25);
        vec3 center = texture2D(sprite, vec2(16.5, 16.5) / 32.0).rgb;
        vec3 inner = texture2D(sprite, vec2(18.5, 16.5) / 32.0).rgb;
        vec3 outer = texture2D(sprite, vec2(19.5, 16.5) / 32.0).rgb;
        vec3 light = mix(center, inner, smoothstep(0.5-aa, 0.5+aa, r));
        light = mix(light, outer, smoothstep(0.75-aa, 0.75+aa, r));
        gl_FragColor = vec4(mix(vec3(1.0), light, 0.08), 1.0 - smoothstep(1.0-aa, 1.0+aa, r));
    }
}
