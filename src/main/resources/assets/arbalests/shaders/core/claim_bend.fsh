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

// How far out what shows this far out is from (right at r it tells which side of each edge it is on)
float bent(float to, float r) {
    float from = to;
    for (int k = 0; k < EDGES; k++) {
        if (float(k) >= Count) break;
        from -= Edge[k].y * exp(-abs(to - Edge[k].x) / Edge[k].z) * (r >= Edge[k].x ? 1.0 : -Inside);
    }
    return from;
}

void main() {
    vec2 away = screen * Size - Middle;
    float r = max(length(away), 0.001);
    // (four looks across each pixel: right by an edge a lot is squeezed into one)
    float pixel = fwidth(screen.x) * Size.x;
    vec3 seen = vec3(0.0);
    for (int look = 0; look < 4; look++) {
        float out_ = r + (float(look) - 1.5) * 0.25 * pixel;
        vec2 at = (Middle + away * (bent(out_, r) / r)) / Size;
        // (past the screen's sides there is nothing to show: it is turned back at them)
        at = 1.0 - abs(1.0 - mod(at, 2.0));
        seen += texture(Sampler0, at).rgb;
    }
    fragColor = vec4(seen * 0.25, 1.0);
}
