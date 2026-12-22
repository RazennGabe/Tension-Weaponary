#version 150

// Cosmic particles on 1.21.1 (self-contained: no imports, which modded 1.21.1 shaders can't rely on)

in vec3 Position;
in vec2 UV0;

uniform mat4 ModelViewMat;
uniform mat4 TextureMat;
uniform mat4 ProjMat;

out vec4 texProj0;
out vec2 texCord0;

vec4 projection_from_position(vec4 position) {
    vec4 projection = position * 0.5;
    projection.xy = vec2(projection.x + projection.w, projection.y + projection.w);
    projection.zw = position.zw;
    return projection;
}

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    texProj0 = projection_from_position(gl_Position);
    texCord0 = (TextureMat * vec4(UV0, 0.0, 1.0)).xy;
}
