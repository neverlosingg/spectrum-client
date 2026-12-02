#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    vec2 texel = 1.0 / vec2(textureSize(InSampler, 0));
    // Four bilinear taps prefilter a 4x4 footprint as the scene is downsampled.
    vec3 color = texture(InSampler, texCoord + texel * vec2(-1.0, -1.0)).rgb;
    color += texture(InSampler, texCoord + texel * vec2(1.0, -1.0)).rgb;
    color += texture(InSampler, texCoord + texel * vec2(-1.0, 1.0)).rgb;
    color += texture(InSampler, texCoord + texel * vec2(1.0, 1.0)).rgb;
    fragColor = vec4(color * 0.25, 1.0);
}
