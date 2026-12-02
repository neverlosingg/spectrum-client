#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Sampler0;

layout(location = 0) in vec2 texCoord;
layout(location = 1) flat in vec4 effect;
layout(location = 0) out vec4 fragColor;

void main() {
    vec3 color = texture(Sampler0, texCoord).rgb;
    float luma = dot(color, vec3(0.213, 0.715, 0.072));
    fragColor = vec4(mix(vec3(luma), color, effect.r) * effect.g, effect.a);
}
