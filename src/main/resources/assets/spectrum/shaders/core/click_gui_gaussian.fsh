#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;

layout(std140) uniform BlurParams {
    vec4 DirectionAndSigma;
};

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    vec2 stepSize = DirectionAndSigma.xy;
    float sigma = max(0.5, DirectionAndSigma.z);
    float exponent = -0.5 / (sigma * sigma);
    int radius = int(ceil(sigma * 3.0));
    vec3 sum = texture(InSampler, texCoord).rgb;
    float totalWeight = 1.0;
    for (int i = 1; i <= radius; i += 2) {
        float a = float(i);
        float b = a + 1.0;
        float weightA = exp(exponent * a * a);
        float weightB = i < radius ? exp(exponent * b * b) : 0.0;
        float weight = weightA + weightB;
        // A bilinear tap between adjacent texels recovers both Gaussian weights.
        vec2 delta = stepSize * (a + weightB / weight);
        sum += weight * (texture(InSampler, texCoord + delta).rgb + texture(InSampler, texCoord - delta).rgb);
        totalWeight += 2.0 * weight;
    }
    fragColor = vec4(sum / totalWeight, 1.0);
}
