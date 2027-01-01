#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>

layout(location = 0) in vec3 fromCamera;

layout(location = 0) out vec4 fragColor;

void main() {
    float away = length(fromCamera);
    fragColor = vec4(mix(ColorModulator.rgb, FogColor.rgb, linear_fog_value(away, 0.0, FogSkyEnd) * FogColor.a), 1.0);
}
