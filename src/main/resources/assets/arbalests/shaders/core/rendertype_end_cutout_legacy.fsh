#version 150

// Cosmic particles on 1.21.1: the same shader as include/end_cutout.glsl (generated from it), without imports

#define PORTAL_LAYERS 15

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;

uniform float GameTime;

in vec4 texProj0;
in vec2 texCord0;

mat2 mat2_rotate_z(float radians) {
    return mat2(
        cos(radians), -sin(radians),
        sin(radians), cos(radians)
    );
}

// Body of the cosmic particles' fragment shader, shared by every version's shader files: they declare the samplers,
// GameTime, texProj0 and texCord0, then import this.

#ifndef PORTAL_LAYERS
#define PORTAL_LAYERS 15
#endif

/*
const vec3[] COLORS = vec3[](
    vec3(0.022087, 0.098399, 0.110818),
    vec3(0.011892, 0.095924, 0.089485),
    vec3(0.027636, 0.101689, 0.100326),
    vec3(0.046564, 0.109883, 0.114838),
    vec3(0.064901, 0.117696, 0.097189),
    vec3(0.063761, 0.086895, 0.123646),
    vec3(0.084817, 0.111994, 0.166380),
    vec3(0.097489, 0.154120, 0.091064),
    vec3(0.106152, 0.131144, 0.195191),
    vec3(0.097721, 0.110188, 0.187229),
    vec3(0.133516, 0.138278, 0.148582),
    vec3(0.070006, 0.243332, 0.235792),
    vec3(0.196766, 0.142899, 0.214696),
    vec3(0.047281, 0.315338, 0.321970),
    vec3(0.204675, 0.390010, 0.302066),
    vec3(0.080955, 0.314821, 0.661491)
);
*/

const vec3[16] COLORS = vec3[](
vec3(0.022087, 0.098399, 0.110818),
vec3(0.011892, 0.095924, 0.089485),
vec3(0.027636, 0.101689, 0.100326),
vec3(0.046564, 0.109883, 0.114838),
vec3(0.064901, 0.117696, 0.097189),
vec3(0.063761, 0.086895, 0.123646),
vec3(0.084817, 0.111994, 0.166380),
vec3(0.097489, 0.154120, 0.091064),
vec3(0.0, 0.921568, 0.811764), // Water Light Green
vec3(0.106152, 0.131144, 0.195191),
vec3(0.878431, 0.0, 0.690196), // Pink
vec3(0.097721, 0.110188, 0.187229),
vec3(0.572549, 0.039215, 1.0), // Purple
vec3(0.133516, 0.138278, 0.148582),
vec3(0.458823, 0.921568, 0.0), // Light Green
vec3(0.196766, 0.142899, 0.214696)
);

const mat4 SCALE_TRANSLATE = mat4(
    0.5, 0.0, 0.0, 0.25,
    0.0, 0.5, 0.0, 0.25,
    0.0, 0.0, 1.0, 0.0,
    0.0, 0.0, 0.0, 1.0
);

mat4 end_portal_layer(float layer) {
    mat4 translate = mat4(
    1.0, 0.0, 0.0, 17.0 / layer,
    0.0, 1.0, 0.0, (2.0 + layer / 1.5) * (GameTime * 1.5),
    0.0, 0.0, 1.0, 0.0,
    0.0, 0.0, 0.0, 1.0
    );

    mat2 rotate = mat2_rotate_z(radians((layer * layer * 4321.0 + layer * 9.0) * 2.0));

    mat2 scale = mat2((4.5 - layer / 4.0) * 2.0);

    return mat4(scale * rotate) * translate * SCALE_TRANSLATE;
}

out vec4 fragColor;

void main() {
    vec4 maskColor = texture(Sampler0, texCord0);
    if (maskColor.a == 0) {
        discard;
    }

    if (maskColor.r < 0.01 && maskColor.g < 0.01 && maskColor.b < 0.01) {
        vec3 color = textureProj(Sampler1, texProj0).rgb * COLORS[0];
        for (int i = 0; i < PORTAL_LAYERS; i++) {
            color += textureProj(Sampler2, texProj0 * end_portal_layer(float(i + 1))).rgb * COLORS[i];
        }
        fragColor = vec4(color, 1.0);
        fragColor.a = maskColor.a;
    }
    else {
        fragColor = maskColor;
    }

}
