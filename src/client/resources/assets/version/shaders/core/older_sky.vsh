#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) in vec3 Position;

layout(location = 0) out vec3 fromCamera;

// The planes below the horizon move up and down with the player, so their fog is measured where they are drawn.
void main() {
    vec4 place = ModelViewMat * vec4(Position, 1.0);
    fromCamera = place.xyz;
    gl_Position = ProjMat * place;
}
