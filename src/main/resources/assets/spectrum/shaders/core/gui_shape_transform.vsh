#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 3) in ivec2 UV1;
layout(location = 4) in vec2 UV3;
layout(location = 5) in float LineWidth;

layout(location = 0) out vec2 localPosition;
layout(location = 1) flat out vec4 vertexColor;
layout(location = 2) flat out vec4 dimensions;
layout(location = 3) flat out ivec2 shape;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position.xy, 0.0, 1.0);
    localPosition = UV0;
    vertexColor = Color;
    dimensions = vec4(UV3, Position.z, LineWidth);
    shape = UV1;
}
