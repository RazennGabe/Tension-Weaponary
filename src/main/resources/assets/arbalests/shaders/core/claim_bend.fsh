#version 150

// What is on the screen, bent round the edges of a claim's circles as light is round a black hole (see ClaimBend): just
// outside an edge shows what lies further in, squeezed together toward it, less and less further out; and just inside it,
// the other way round, less so. On both sides it is turned clockwise too, most right by the edge.

#define EDGES 6

// The screen as it was
uniform sampler2D Sampler0;
// How big it is and where the circles' middle is (GUI pixels, from the bottom left)
uniform vec2 Size;
uniform vec2 Middle;
// Each edge (Count of them): how far out it is, how far it bends right by it, and over how far that wears off (GUI pixels),
// and how far it is turned there (radians)
uniform vec4 Edge[EDGES];
uniform float Count;
// How much of that there is inside them (share)
uniform float Inside;

in vec2 screen;

out vec4 fragColor;

// How far out what shows this far out is from, and how far round from there (r: which side of each edge that is on)
vec2 bent(float to, float r) {
    float from = to, turn = 0.0;
    for (int k = 0; k < EDGES; k++) {
        if (float(k) >= Count) break;
        float near = exp(-abs(to - Edge[k].x) / Edge[k].z);
        from -= Edge[k].y * near * (r >= Edge[k].x ? 1.0 : -Inside);
        turn += Edge[k].w * near;
    }
    return vec2(from, turn);
}

void main() {
    vec2 away = screen * Size - Middle;
    float r = max(length(away), 0.001);
    // (eight looks across each pixel: right by an edge a lot is squeezed into one)
    float pixel = fwidth(screen.x) * Size.x;
    vec3 seen = vec3(0.0);
    for (int look = 0; look < 8; look++) {
        vec2 from = bent(r + (float(look) - 3.5) * 0.125 * pixel, r);
        // (turned clockwise: shown from further round the other way)
        float c = cos(from.y), s = sin(from.y);
        vec2 at = (Middle + vec2(c * away.x - s * away.y, s * away.x + c * away.y) * (from.x / r)) / Size;
        // (past the screen's sides there is nothing to show: it is turned back at them)
        at = 1.0 - abs(1.0 - mod(at, 2.0));
        seen += texture(Sampler0, at).rgb;
    }
    fragColor = vec4(seen * 0.125, 1.0);
}
