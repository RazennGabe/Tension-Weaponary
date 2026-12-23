#version 150

// The starfield of a Cosmic Disc over the world on 1.21.1, for the whole screen at once: where each pixel is in the
// world is worked out from its depth, and it shows the starfield if that is within the band round the disc.

#define PORTAL_LAYERS 15
// How deep the white edges are (blocks)
#define EDGE 1.2

// The world's depth, the end sky, the stars
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;

// From the screen back to the world, round the camera
uniform mat4 Inverse;
// The middle of the band (from the camera)
uniform vec3 Centre;
// From, to (blocks from the middle), and how white its inner and outer edges are (0 to 1)
uniform vec4 Band;
// Rings running out besides it (blocks from the middle; below 0: none), and how far they reach either side
uniform vec4 Fronts;
uniform float FrontWidth;
uniform float GameTime;

in vec2 screen;

out vec4 fragColor;

mat2 mat2_rotate_z(float radians) {
    return mat2(
        cos(radians), -sin(radians),
        sin(radians), cos(radians)
    );
}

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

// How much of the starfield shows d blocks out, for a stretch of it (its edges as soft as a pixel there)
float within(float d, float from, float to, float soft) {
    float inner = from <= 0.0 ? 1.0 : smoothstep(from - soft, from + soft, d);
    return inner * (1.0 - smoothstep(to - soft, to + soft, d));
}

void main() {
    float depth = texture(Sampler0, screen).r;
    // (the sky and the void: nothing there)
    if (depth >= 1.0) discard;
    vec4 place = Inverse * vec4(vec3(screen, depth) * 2.0 - 1.0, 1.0);
    place.xyz /= place.w;
    float d = distance(place.xyz, Centre);
    float soft = max(0.01, length(place.xyz) * 0.0015);

    float shows = Band.y > Band.x ? within(d, Band.x, Band.y, soft) : 0.0;
    for (int i = 0; i < 4; i++) {
        if (Fronts[i] >= 0.0) shows = max(shows, within(d, Fronts[i] - FrontWidth, Fronts[i] + FrontWidth, soft));
    }
    if (shows <= 0.0) discard;

    vec4 projected = vec4(screen, 0.0, 1.0);
    vec3 color = textureProj(Sampler1, projected).rgb * COLORS[0];
    for (int i = 0; i < PORTAL_LAYERS; i++) {
        color += textureProj(Sampler2, projected * end_portal_layer(float(i + 1))).rgb * COLORS[i];
    }
    float white = Band.w * (1.0 - smoothstep(EDGE * 0.5, EDGE, Band.y - d));
    if (Band.x > 0.0) white = max(white, Band.z * (1.0 - smoothstep(EDGE * 0.5, EDGE, d - Band.x)));
    fragColor = vec4(mix(color, vec3(1.0), white), shows);
}
