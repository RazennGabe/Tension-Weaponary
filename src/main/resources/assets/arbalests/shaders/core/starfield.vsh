#version 150

// The whole screen (see include/starfield.glsl): Position is already where it goes on it

in vec3 Position;

out vec2 screen;

void main() {
    gl_Position = vec4(Position.xy, 0.0, 1.0);
    screen = Position.xy * 0.5 + 0.5;
}
