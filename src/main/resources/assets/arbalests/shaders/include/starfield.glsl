// The starfield of a Cosmic Disc over the world from 1.21.6 on (uniform blocks), for the whole screen at once: the same
// shader as core/starfield_legacy.fsh (generated from it, but for where its numbers come from).

#define PORTAL_LAYERS 15
// How near each other two bands run together (blocks): they are one once half this apart, so no two edges ever lie side
// by side, and the corners where they cross are rounded off
#define JOIN 0.4
// Pixels a block's side is across
#define PIXELS 16.0
// Thinner than this many of those pixels a band has no edges (one each side, and starfield between them); and in blocks
#define MIN_PIXELS 3.0
#define THIN (1.0 / PIXELS * MIN_PIXELS)

// The world's depth, the end sky, the stars, how far off the grid what shows is lifted (red: a pixel's share, green: whole
// ones) and up to which of its pixels a side of it shows the starfield anyway (blue)
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
uniform sampler2D Sampler3;
// The middle of the pixel of its own texture each pixel of the screen shows (from the camera) and how big that is (blocks; 0:
// not known), as the terrain's shader drew it (see TerrainPixels). As big as the depth, or it isn't there at all
uniform sampler2D Sampler4;

#define BANDS 12
// Inverse: from the screen back to the world, round the camera; Forward: and from there to the screen
// EyeCount: where the camera is in its block, and how many bands there are
// Middle, Band: every stretch of the starfield, taken as one shape: the middle of each (from the camera), and from, to
// (blocks from its middle) and how white its inner and outer edges are (0 to 1)
// Lines: The white lines along blocks' edges (the player's settings): which (0: none, 1: only where a block turns away from the
// camera, 2: every one, 3: only those between two sides turned to it), and how wide (blocks; 0: one whole pixel of the
// block's, on its own grid; below 0: that many pixels of the screen, from any distance)
layout(std140) uniform Starfield {
    mat4 Inverse;
    mat4 Forward;
    vec4 EyeCount;
    vec4 Lines;
    vec4 Middle[BANDS];
    vec4 Band[BANDS];
};
#define Eye EyeCount.xyz
#define Count EyeCount.w
#define Edges Lines.xy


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

vec3 edge_white(vec2 screen) {
    float turn = 6.2831853;
    float a = sin(turn * (screen.x * 1.3 + screen.y * 0.7 + GameTime * 300.0));
    float b = sin(turn * (screen.x * -0.6 + screen.y * 1.1 + GameTime * 190.0));
    return mix(BLUE, PURPLE, 0.5 + 0.3 * a + 0.2 * b);
}

// Where a pixel of the screen is in the world, from the camera.
vec3 world(ivec2 pixel, float depth) {
    vec2 at = (vec2(pixel) + 0.5) / vec2(textureSize(Sampler0, 0));
    vec4 place = Inverse * vec4(vec3(at, depth) * 2.0 - 1.0, 1.0);
    return place.xyz / place.w;
}

// From here to the pixel beside it that is on the same side of a block: the one nearer in depth.
vec3 along(ivec2 pixel, float depth, vec3 here, ivec2 step) {
    ivec2 last = textureSize(Sampler0, 0) - 1;
    float next = texelFetch(Sampler0, min(pixel + step, last), 0).r, before = texelFetch(Sampler0, max(pixel - step, ivec2(0)), 0).r;
    bool ahead = pixel + step == min(pixel + step, last) && (pixel - step != max(pixel - step, ivec2(0)) || abs(next - depth) < abs(before - depth));
    return ahead ? world(pixel + step, next) - here : here - world(pixel - step, before);
}

// The middle of the pixel of a block's texture this is in: all of it is then in the starfield, or on its edge, or not.
// (and which ways along the side of the block its pixels go: 1, or 0 for the way the side faces)
vec3 snapped(ivec2 pixel, vec3 here, vec3 across, vec3 up, out vec3 ways) {
    vec3 facing = abs(cross(across, up));
    vec3 lift = vec3(0.0, texelFetch(Sampler3, pixel, 0).r / PIXELS, 0.0);
    vec3 grid = (here + Eye - lift) * PIXELS;
    vec3 middle = floor(grid) + 0.5;
    // (flat on a side of a block: right on it, not in the pixel before or after)
    float most = max(facing.x, max(facing.y, facing.z));
    vec3 flat_on = step(vec3(most * 0.999), facing) * step(0.9 * length(facing), most);
    middle = mix(middle, floor(grid + 0.5), flat_on);
    ways = 1.0 - flat_on;
    return middle / PIXELS - Eye + lift;
}

// The same by the block's own texture, wherever the block is, however it is tilted and however fine its texture (size: how big
// its pixels are, blocks). A plain block on the grid keeps to the grid: that is the same, and exact.
vec3 own_pixel(ivec2 pixel, vec3 here, vec3 by_grid, out float size) {
    size = 1.0 / PIXELS;
    if (textureSize(Sampler4, 0) != textureSize(Sampler0, 0)) return by_grid;
    vec4 own = texelFetch(Sampler4, pixel, 0);
    // (not known there, or of something else that has been drawn over since)
    if (!(own.w > 0.0) || distance(own.xyz, here) > own.w + 0.002 + dot(here, here) * 3.0e-6) return by_grid;
    if (abs(own.w * PIXELS - 1.0) < 0.1 && distance(own.xyz, by_grid) < own.w * 0.1) return by_grid;
    size = own.w;
    return own.xyz;
}

// How far inside the starfield a place is, all its bands as one shape (below 0: outside, about that far from it), and how
// white the edge nearest it is.
vec2 inside(vec3 place, float join) {
    int count = int(Count + 0.5);
    float all = -1.0e6, nearest = -1.0e6, white = 0.0;
    for (int i = 0; i < count; i++) {
        float from = Band[i].x, to = Band[i].y;
        if (to <= from) continue;
        float d = distance(place, Middle[i].xyz);
        float here = to - d, edge = Band[i].w;
        // (a hole too small for an edge round it is closed)
        if (from > join * 0.25 && d - from < here) {
            here = d - from;
            edge = Band[i].z;
        }
        if (here > nearest) {
            nearest = here;
            white = to - from < max(THIN, join * 0.45) ? 0.0 : edge;
        }
        float both = max(join - abs(all - here), 0.0) / join;
        all = max(all, here) + both * both * join * 0.25;
    }
    return vec2(all, white);
}

// Whether a block's edge pokes out here: past this pixel, along the side of the block it is on, the side ends and what
// shows there is further back (not flat ground going on, nor another block standing up against it). As wide as Edges says
// (raw: exactly where this is; place: the middle of its block's pixel); of the two sides that meet at an edge, only the one
// turned more to the camera has it.
bool pokes(ivec2 pixel, vec3 raw, vec3 place, vec3 ways) {
    // (only on the flat sides of blocks)
    if (Edges.x < 0.5 || ways.x + ways.y + ways.z != 2.0) return false;
    bool lines = Edges.y != 0.0;
    float across = max(1.0, -Edges.y);
    vec3 out_of = (1.0 - ways) * -sign(place), base = lines ? raw : place;
    vec2 size = vec2(textureSize(Sampler0, 0));
    float lift = texelFetch(Sampler3, pixel, 0).r;
    lift += floor(texelFetch(Sampler3, pixel, 0).g * 255.0 + 0.5);
    // (in halves of blocks)
    vec3 grid = (base + Eye - vec3(0.0, lift / PIXELS, 0.0)) * 2.0;
    float plane = abs(dot(place, out_of)), error = 0.002 + dot(place, place) * 3.0e-6;
    // (not quite on that side after all: a corner, where which way it faces can't be told)
    if (abs(dot(raw - place, out_of)) > 0.004 + error) return false;
    vec4 from = Forward * vec4(base, 1.0);
    if (from.w < 0.01) return false;
    vec2 at = (from.xy / from.w * 0.5 + 0.5) * size;
    // (close by, the middle of its block's pixel not on that side but past it: the very edge of another side)
    if (!lines && length(raw) * 0.0015 < 0.5 / PIXELS && at.x >= 0.0 && at.y >= 0.0 && at.x < size.x && at.y < size.y
            && dot(world(ivec2(at), texelFetch(Sampler0, ivec2(at), 0).r) - raw, out_of) < -0.01 - error) return false;
    // (two pixels beside it nearer than the side it seems to be on: a corner between others, not a side at all)
    int nearer = 0;
    for (int k = 0; k < 4; k++) {
        ivec2 by = clamp(pixel + ivec2[](ivec2(1, 0), ivec2(-1, 0), ivec2(0, 1), ivec2(0, -1))[k], ivec2(0), ivec2(size) - 1);
        if (dot(world(by, texelFetch(Sampler0, by, 0).r) - raw, out_of) > error) nearer++;
    }
    if (nearer > 1) return false;
    for (int k = 0; k < 3; k++) {
        if (ways[k] < 0.5) continue;
        for (float side = -1.0; side < 2.0; side += 2.0) {
            vec3 beside = vec3(0.0);
            beside[k] = side / PIXELS;
            vec4 to = Forward * vec4(base + beside, 1.0);
            if (to.w < 0.01) continue;
            vec2 next = (to.xy / to.w * 0.5 + 0.5) * size;
            // (how far that is across the edge, as it runs on the screen)
            vec3 run = (1.0 - abs(out_of)) * (1.0 - abs(sign(beside))) / PIXELS;
            vec4 on = Forward * vec4(base + run, 1.0);
            vec2 edge = on.w < 0.01 ? vec2(0.0) : (on.xy / on.w * 0.5 + 0.5) * size - at;
            vec2 over = length(edge) < 1.0e-4 ? normalize(next - at + 1.0e-6) : normalize(vec2(-edge.y, edge.x));
            if (dot(over, next - at) < 0.0) over = -over;
            float far = dot(over, next - at);
            if (far < 1.0e-4) continue;
            // (a pixel of the screen, in blocks; and how far past this what is looked at is)
            float one = 1.0 / (far * PIXELS), reach = 1.0 / PIXELS;
            float border = base[k] + beside[k] * 0.5;
            bool thin = lines ? one * across > 0.5 : far < 1.5;
            if (thin) {
                // (too thin there to tell: just the pixel of the screen past this one, or as many as it is wide)
                float past = max(1.5, across);
                next = vec2(pixel) + 0.5 + over * past;
                reach = one * past;
            } else if (lines) {
                // (only right by where blocks and halves of them end: not every hole in a leaf)
                float left = (side > 0.0 ? ceil(grid[k]) - grid[k] : grid[k] - floor(grid[k])) * 0.5;
                if (left > max(Edges.y, one * across)) continue;
                border = base[k] + side * left;
                reach = max(one, 0.02);
                vec3 past = base;
                past[k] = border + side * reach;
                vec4 there = Forward * vec4(past, 1.0);
                if (there.w < 0.01) continue;
                next = (there.xy / there.w * 0.5 + 0.5) * size;
            } else {
                float line = grid[k] + side / PIXELS;
                if (abs(line - floor(line + 0.5)) > 0.03) continue;
            }
            // (whether the side round the corner is turned to the camera too: then the one turned more to it has the line)
            bool facing = side * border < 0.0;
            if (facing ? Edges.x < 1.5 || abs(border) - (thin ? reach : 0.0) > plane : Edges.x > 2.5) continue;
            if (next.x < 0.0 || next.y < 0.0 || next.x >= size.x || next.y >= size.y) continue;
            float depth = texelFetch(Sampler0, ivec2(next), 0).r;
            if (depth >= 1.0) return true;
            if (dot(world(ivec2(next), depth) - raw, out_of) < -min(reach * 0.2, 0.3) - error) return true;
        }
    }
    return false;
}

// Whether this pixel of a lifted block's side shows the starfield by itself: low down, in the gap above the block beside it.
bool gap(ivec2 pixel, vec3 place) {
    vec4 block = texelFetch(Sampler3, pixel, 0);
    float top = floor(block.b * 255.0 + 0.5);
    if (top < 0.5) return false;
    // (which of its block's pixels it is, from the bottom up)
    return mod(floor((place.y + Eye.y) * PIXELS - block.r - floor(block.g * 255.0 + 0.5) + 0.25), 16.0) < top;
}

void main() {
    ivec2 pixel = ivec2(gl_FragCoord.xy);
    float depth = texelFetch(Sampler0, pixel, 0).r;
    // (the sky and the void: nothing there)
    if (depth >= 1.0) discard;
    vec3 place = world(pixel, depth);
    // (to the pixels of the screen beside it)
    vec3 across = along(pixel, depth, place, ivec2(1, 0)), up = along(pixel, depth, place, ivec2(0, 1));
    vec2 seen = screen;
    vec3 raw = place, sides;
    vec3 by_grid = snapped(pixel, place, across, up, sides);
    float size;
    vec3 middle_of = own_pixel(pixel, place, by_grid, size);
    // (unless a pixel of the screen is the bigger)
    bool whole = length(place) * 0.0015 < size;
    if (whole) {
        place = middle_of;
        vec4 middle = Forward * vec4(place, 1.0);
        if (middle.w > 0.01) seen = middle.xy / middle.w * 0.5 + 0.5;
    }
    // (about a pixel of the screen, there)
    float soft = max(0.01, length(place) * 0.0015);
    float join = max(JOIN, soft * 8.0);

    // All of a pixel, or none of it
    vec2 here = inside(place, join);
    bool alone = here.x < 0.0;
    if (alone && !(whole && gap(pixel, by_grid))) discard;

    // The white edge, one pixel wide, all white or not at all: the pixels with one beside them, on the same side of the
    // block, that the starfield doesn't cover (the block's pixels, or the screen's where those are the bigger)
    float white = 0.0;
    if (!alone && here.y > 0.0) {
        float least = here.x;
        // (which ways the pixels go on the side it is on: straight along the block, or level and up it if it is tilted)
        vec3 one = sides.x > 0.5 ? vec3(1.0, 0.0, 0.0) : vec3(0.0, 1.0, 0.0), two = sides.z > 0.5 ? vec3(0.0, 0.0, 1.0) : vec3(0.0, 1.0, 0.0);
        if (sides.x + sides.y + sides.z > 2.5) {
            vec3 facing = cross(across, up);
            one = normalize(vec3(-facing.z, 0.0, facing.x) + vec3(1.0e-9, 0.0, 0.0));
            two = normalize(cross(facing, one));
        }
        for (int k = 0; whole && k < 2; k++) {
            vec3 beside = (k == 0 ? one : two) * size;
            least = min(least, min(inside(place + beside, join).x, inside(place - beside, join).x));
        }
        for (int k = 0; k < 2; k++) {
            vec3 beside = k == 0 ? across : up;
            float far = length(beside);
            // (a long way off: another block altogether, past the edge of this one)
            if (far < size || far > soft * 60.0) continue;
            least = min(least, min(inside(place + beside, join).x, inside(place - beside, join).x));
        }
        if (least < 0.0) white = 1.0;
    }
    if (!alone && white < 1.0 && pokes(pixel, raw, whole ? by_grid : raw, sides)) {
        white = 1.0;
        if (Edges.y != 0.0) seen = screen;
    }

    // (the stars by the screen's own pixels, not the blocks': they are far off behind the blocks, not painted on them)
    vec4 projected = vec4(screen, 0.0, 1.0);
    vec3 color = textureProj(Sampler1, projected).rgb * COLORS[0];
    for (int i = 0; i < PORTAL_LAYERS; i++) {
        color += textureProj(Sampler2, projected * end_portal_layer(float(i + 1))).rgb * COLORS[i];
    }
    fragColor = vec4(mix(color, edge_white(seen), white), 1.0);
}
