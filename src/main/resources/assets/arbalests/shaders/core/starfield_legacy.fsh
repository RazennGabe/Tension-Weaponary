#version 150

// The starfield of a Cosmic Disc over the world on 1.21.1, for the whole screen at once: where each pixel is in the
// world is worked out from its depth, and it shows the starfield if that is within any band round a disc.

#define PORTAL_LAYERS 15
// How deep the white edges are (blocks), at most this much of how thick their band is
#define EDGE 1.2
#define EDGE_SHARE 0.2
// How near another band an edge has faded all away by, and from how near it starts to (blocks): two edges never meet
#define MERGED 1.0
#define NEARING 3.0

// The world's depth, the end sky, the stars
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;

// From the screen back to the world, round the camera
uniform mat4 Inverse;
// Every stretch of the starfield there is (Count of them), taken as one shape: the middle of each (from the camera), and
// from, to (blocks from its middle) and how white its inner and outer edges are (0 to 1)
#define BANDS 12
uniform vec3 Middle[BANDS];
uniform vec4 Band[BANDS];
uniform float Count;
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

// The white of the edges: a touch blue here, a touch purple there (as the cosmic particles are), across the screen and
// drifting over it (whole turns a day, so it never jumps as the time starts over)
const vec3 BLUE = vec3(0.70, 0.83, 1.0);
const vec3 PURPLE = vec3(0.85, 0.76, 1.0);

vec3 edge_white() {
    float turn = 6.2831853;
    float a = sin(turn * (screen.x * 1.3 + screen.y * 0.7 + GameTime * 300.0));
    float b = sin(turn * (screen.x * -0.6 + screen.y * 1.1 + GameTime * 190.0));
    return mix(BLUE, PURPLE, 0.5 + 0.3 * a + 0.2 * b);
}

void main() {
    float depth = texture(Sampler0, screen).r;
    // (the sky and the void: nothing there)
    if (depth >= 1.0) discard;
    vec4 place = Inverse * vec4(vec3(screen, depth) * 2.0 - 1.0, 1.0);
    place.xyz /= place.w;
    // (about a pixel, there)
    float soft = max(0.01, length(place.xyz) * 0.0015);

    // How far inside each band this is (below 0: outside, that far from it)
    int count = int(Count + 0.5);
    float inside[BANDS];
    float shows = 0.0;
    for (int i = 0; i < count; i++) {
        float d = distance(place.xyz, Middle[i]);
        inside[i] = Band[i].y - d;
        if (Band[i].x > 0.0) inside[i] = min(inside[i], d - Band[i].x);
        if (Band[i].y <= Band[i].x) inside[i] = -1.0e6;
        shows = max(shows, smoothstep(-soft, soft, inside[i]));
    }
    if (shows <= 0.0) discard;

    // The white edges: only round the outside of all of them together
    float white = 0.0;
    for (int i = 0; i < count; i++) {
        if (inside[i] < -soft) continue;
        float d = distance(place.xyz, Middle[i]);
        float thick = Band[i].y - Band[i].x;
        float edge = min(EDGE, thick * EDGE_SHARE);
        float here = Band[i].w * (1.0 - smoothstep(edge * 0.5, edge, Band[i].y - d));
        // (gone before the hole in it closes up)
        if (Band[i].x > 0.0) here = max(here, Band[i].z * smoothstep(0.3, 1.5, Band[i].x) * (1.0 - smoothstep(edge * 0.5, edge, d - Band[i].x)));
        // (and before a thin one's two edges come together)
        here *= smoothstep(max(0.3, soft * 4.0), max(0.9, soft * 12.0), thick);
        for (int j = 0; j < count; j++) {
            if (j != i) here *= smoothstep(max(MERGED, soft * 4.0), max(NEARING, soft * 12.0), -inside[j]);
        }
        white = max(white, here);
    }

    vec4 projected = vec4(screen, 0.0, 1.0);
    vec3 color = textureProj(Sampler1, projected).rgb * COLORS[0];
    for (int i = 0; i < PORTAL_LAYERS; i++) {
        color += textureProj(Sampler2, projected * end_portal_layer(float(i + 1))).rgb * COLORS[i];
    }
    fragColor = vec4(mix(color, edge_white(), white), shows);
}
