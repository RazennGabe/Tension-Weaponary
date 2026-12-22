#version 330

// Cosmic particles on 1.21.11 to 26.2 (GLSL 330 includes)
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec2 UV0;

out vec4 texProj0;
out vec2 texCord0;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    texProj0 = projection_from_position(gl_Position);
    texCord0 = (TextureMat * vec4(UV0, 0.0, 1.0)).xy;
}
