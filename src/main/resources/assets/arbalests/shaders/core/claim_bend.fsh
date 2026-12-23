#version 150

// What is on the screen, bent round the edges of a claim's circles as light is round a black hole (see ClaimBend): just
// outside an edge shows what lies further in, squeezed together toward it, less and less further out; and just inside it,
// the other way round, less so.

#define EDGES 6

// The screen as it was
uniform sampler2D Sampler0;
// How big it is and where the circles' middle is (GUI pixels, from the bottom left)
uniform vec2 Size;
uniform vec2 Middle;
// Each edge (Count of them): how far out it is, how far it bends right by it, and over how far that wears off (GUI pixels)
uniform vec3 Edge[EDGES];
uniform float Count;
// How much of that there is inside them (share)
uniform float Inside;

in vec2 screen;

out vec4 fragColor;

void main() {
    vec2 away = screen * Size - Middle;
    float r = length(away), from = r;
    for (int k = 0; k < EDGES; k++) {
        if (float(k) >= Count) break;
        float past = r - Edge[k].x;
        from -= Edge[k].y * exp(-abs(past) / Edge[k].z) * (past >= 0.0 ? 1.0 : -Inside);
    }
    vec2 at = (Middle + away * (from / max(r, 0.001))) / Size;
    // (past the screen's sides there is nothing to show: it is turned back at them)
    at = 1.0 - abs(1.0 - mod(at, 2.0));
    fragColor = vec4(texture(Sampler0, at).rgb, 1.0);
}
