package me.gv0id.arbalests.entity.projectile;

/// The timeline of a new Cosmic Disc being claimed by its owner (ticks since they clicked it), shared by the server
/// (what happens when) and the client (how it looks):
///
/// 1. On the click it floats slowly down to the ground, the ground settling back, the shockwaves still coming (no
///    knockback).
/// 2. The Core (starfield) and the Veil spread out together to X, and stop. Three shells wait at 2X, unseen: green, a
///    really dark purple and a really dark green (each darkening and tinting what is inside it). The Veil closes in
///    with the green one; as it gets down to X the purple starts closing in from 2X, then likewise the last, which
///    meets the disc at the very spot it lands just as it touches down: LAND. The Core sets off with the
///    Veil, slower.
/// 3. LAND: shockwaves of starfield run out over the ground, and a little bounce; then EXPAND: a band of starfield sweeps out over the ground (see
///    CosmicSphereEntity).
/// 4. FADE: the disc's own effects die away, its sparks stop. OVER: all of it is
///    over, and nothing left there (its owner has had it in their inventory since EXPAND).
public final class CosmicClaim {
    public static final int LAND = 48;
    public static final int BOUNCE = 12;
    public static final float BOUNCE_HEIGHT = 0.3F;
    /// X: how far the Core and the Veil spread on the click (blocks); the shells start at twice it.
    public static final float SIZE = 80.0F;
    /// How long the Veil takes to spread (ticks), and how far ahead of it the Core keeps (blocks).
    public static final int SECOND_GROW = 8;
    public static final float CORE_AHEAD = 8.0F;
    /// How long before the disc lands the Veil is closed over the ground (ticks): a bit before the Core, a ring of its
    /// starfield left between them all the way in. And how steeply both close in (fast, then slow).
    public static final int VEIL_BEFORE = 4;
    public static final double CLOSE_K = 2.0;
    /// The circles on the screen: the Veil (nothing on it), then the shells, inside out (green, really dark purple, one
    /// that turns the colours round, really dark green). Each closes in from past the edges of the
    /// screen once the one inside it has, the next one's colour behind it, the last meeting the disc as it lands.
    /// The shells' colour (RGB: what is seen through
    /// one is multiplied by it, as through coloured glass) and how strong (0 to 1).
    public static final int LAYERS = 4;
    /// The one that turns the colours round (no colour of its own).
    public static final int INVERTS = 2;
    public static final int[] LAYER_COLOUR = {0x4FBF63, 0x6B3F9C, 0xFFFFFF, 0x2A7A42};
    /// How long the Veil and the first shell take to close in (ticks), how much of what the one before it took each one
    /// after does, how far into one's closing the next sets off (1: once it has closed, so only two colours are ever
    /// seen; less: some of them closing at once), and how steeply
    /// they do (fast, then slow).
    public static final float SHELL_TIME = 9.5F;
    public static final double SHELL_QUICKENS = 0.85;
    public static final float SHELL_NEXT = 1.0F;
    public static final double SHELL_K = 2.1;
    /// How far X reaches on the screen (from its middle to its corners: 1); each circle sets off from twice that, or from
    /// the furthest corner from the disc where that is further; but from the sphere's edge (SEEN_SPHERE) where that is nearer.
    public static final float SCREEN = 0.7F;
    public static final float LAYER_STRENGTH = 0.9F;
    /// All of it is within one sphere round the disc, this big (blocks): the whole screen from in it or right by it, smaller
    /// the further off, as anything is. And from further off than SEEN_FULL (blocks) all of it is fainter, evenly: quickly
    /// at first, then ever more slowly (SEEN_FADES: how much so), down to nothing at SEEN_LAST.
    public static final double SEEN_SPHERE = 1230.0;
    public static final float SEEN_FULL = 300.0F;
    public static final float SEEN_LAST = 6000.0F;
    public static final double SEEN_FADES = 3.0;
    /// The colours turned round get fainter red, green and blue each at its own pace (more: sooner): all at once, they would
    /// all be the same flat grey half way.
    public static final double[] SEEN_TURNS = {5.0, 2.2, 0.9};

    /// Round the edge of that sphere, and of each circle in it, what is on the screen is bent as light is round a black hole
    /// (see ClaimBend): how far right by it, and over how far that wears off (against the circle's radius, or half the
    /// screen's diagonal where that is less), how much of it there is inside the circle (share),
    /// and how far it is turned right by it, always clockwise (radians).
    public static final double BENDS = 0.42;
    public static final double BENDS_OVER = 0.016;
    public static final double BENDS_INSIDE = 0.35;
    public static final double BENDS_TURN = 0.6;
    /// How long that takes to come on as the first sets off (ticks).
    private static final float BENDS_IN = 4.0F;

    /// Seen whole, from far off, the first circle isn't left by the Veil closing in: it grows out from the disc, from the click
    /// until the next sets off. How much of its size it has (0 to 1).
    public static float grows(float t) {
        return opening(Math.max(0.0F, Math.min(1.0F, t / shellCloses(0))));
    }

    /// Each edge it is bent at: how far out, how far it is bent there, over how far that wears off and how far it is
    /// turned. With the sphere's edge
    /// (or the furthest corner) this far out, a circle this many times as big as layer() says, and half the screen's diagonal;
    /// whole: whether all of the sphere is seen.
    public static java.util.List<float[]> bends(float t, double edge, double scale, double half, double shows, boolean whole) {
        java.util.List<float[]> bends = new java.util.ArrayList<>();
        if (t >= EXPAND) {
            for (int inner = 0; inner < 2; inner++) {
                double s = flash(t, inner == 1);
                bend(bends, edge * s, 1.0 - s * s, half, shows);
            }
            return bends;
        }
        if (whole && t <= shellCloses(0)) {
            bend(bends, edge * grows(t), 1.0, half, shows);
            return bends;
        }
        float first = shellCloses(-1);
        if (t <= first || t >= LAND) return bends;
        // (the sphere's own, until the last circle sets off from it and takes it along)
        boolean last = t > shellCloses(LAYERS - 1);
        double in = whole ? 1.0 : Math.min(1.0F, (t - first) / BENDS_IN);
        if (!last) bend(bends, edge, in, half, shows);
        for (int k = whole ? 0 : -1; k < LAYERS && t > shellCloses(k); k++) {
            double r = Math.min(edge, layer(t, k) * scale);
            // (the others' as they leave it)
            bend(bends, r, k == LAYERS - 1 ? 1.0 : Math.min(1.0, (1.0 - r / edge) * 4.0), half, shows);
        }
        return bends;
    }

    private static void bend(java.util.List<float[]> bends, double r, double share, double half, double shows) {
        double size = Math.min(r, half), much = share * Math.sqrt(shows);
        if (size * much > 0.1) bends.add(new float[]{(float) r, (float) (BENDS * size * much), (float) (BENDS_OVER * size), (float) (BENDS_TURN * much)});
    }

    /// How big that sphere looks from this far off (its radius on the screen, against how far off the screen is).
    public static double sphere(double distance) {
        return distance <= SEEN_SPHERE ? Double.POSITIVE_INFINITY : SEEN_SPHERE / Math.sqrt(distance * distance - SEEN_SPHERE * SEEN_SPHERE);
    }

    /// How strong it is from this far off (1 to 0).
    public static double seen(double distance) {
        return closing((float) ((distance - SEEN_FULL) / (SEEN_LAST - SEEN_FULL)), SEEN_FADES);
    }

    /// A tint (RGB) this strong: in even steps to the eye (a share of its strength, not of the way to white).
    public static int tinted(int colour, double shows) {
        int mixed = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            mixed |= (int) Math.round(255.0 * Math.pow(Math.max(1, colour >> shift & 255) / 255.0, shows)) << shift;
        }
        return mixed;
    }

    /// How much each colour is turned round (RGB) with it this strong.
    public static int turned(double shows) {
        int mixed = 0;
        for (int k = 0; k < 3; k++) mixed |= (int) Math.round(255.0 * Math.pow(shows, SEEN_TURNS[k])) << 16 - 8 * k;
        return mixed;
    }

    /// The shockwaves as it lands, no two alike and in no order: how long before the big one goes off (ticks); how far each
    /// runs (blocks), how long after landing it sets off and how long it takes to get there (ticks); how thick a ring of
    /// starfield it is as it sets off (blocks), and how long until it has thinned away to nothing (ticks). Some are still
    /// there as the big one goes off: it swallows them as it gets to them, and they are gone.
    public static final int SHOCK_TIME = 16;
    public static final float[] SHOCK_SIZES = {80.0F, 67.0F, 46.0F, 38.0F, 30.0F};
    public static final float[] SHOCK_WAITS = {0.0F, 2.5F, 0.5F, 1.5F, 0.0F};
    public static final float[] SHOCK_TIMES = {54.0F, 14.0F, 42.0F, 10.0F, 38.0F};
    public static final float[] SHOCK_THICKS = {4.0F, 1.8F, 6.0F, 2.4F, 3.4F};
    public static final float[] SHOCK_FADES = {70.0F, 13.0F, 56.0F, 9.5F, 48.0F};
    public static final int EXPAND = LAND + SHOCK_TIME;
    public static final int FADE = EXPAND + 60;
    public static final int FADE_TIME = 30;
    public static final int OVER = FADE + FADE_TIME;

    /// As it goes off, one quick ring that turns the colours round runs out over the screen: how long it takes to its
    /// corners, and how long after its outer edge the inner one sets off (ticks); and when it is gone.
    public static final float FLASH_TIME = 9.0F;
    public static final float FLASH_BEHIND = 4.0F;
    public static final float FLASH_OVER = EXPAND + FLASH_TIME + FLASH_BEHIND;

    /// How far out its outer or inner edge is (0 to 1: at the corners).
    public static float flash(float t, boolean inner) {
        float s = (t - EXPAND - (inner ? FLASH_BEHIND : 0.0F)) / FLASH_TIME;
        return opening(Math.max(0.0F, Math.min(1.0F, s)));
    }

    private CosmicClaim() {
    }

    /// Slow, then fast (0 to 1 for 0 to 1).
    public static float rising(float s) {
        return MusicDiscEntity.ramp(s);
    }

    /// How everything that runs out grows (the shockwaves, the big one): 0 to 1 over s, slow while small and faster the
    /// bigger it is, and on past 1 the same way.
    public static final double OPEN_K = 2.0;

    public static float opening(float s) {
        return (float) (Math.expm1(OPEN_K * s) / Math.expm1(OPEN_K));
    }

    /// Fast, then slow, down from 1 to 0 (for 0 to 1).
    public static float closing(float s) {
        return closing(s, CLOSE_K);
    }

    private static float closing(float s, double k) {
        if (s <= 0.0F) return 1.0F;
        if (s >= 1.0F) return 0.0F;
        return (float) ((Math.exp(-k * s) - Math.exp(-k)) / (1.0 - Math.exp(-k)));
    }

    /// When shell k starts closing in (-1: the Veil, on the screen and over the ground): the last is
    /// closed as the disc lands.
    public static float shellCloses(int k) {
        float at = LAND - shellTakes(LAYERS - 1);
        for (int before = LAYERS - 2; before >= k; before--) at -= SHELL_NEXT * shellTakes(before);
        return at;
    }

    private static float shellTakes(int k) {
        return SHELL_TIME * (float) Math.pow(SHELL_QUICKENS, Math.max(0, k));
    }

    /// How much of its closing a shell has done (0 to 1).
    private static float shellClosed(float t, int k) {
        return Math.max(0.0F, Math.min(1.0F, (t - shellCloses(k)) / shellTakes(k)));
    }

    /// The Veil's radius (blocks): spreading out to X, then closing in.
    public static float second(float t) {
        if (t < 0.0F) return 0.0F;
        if (t < shellCloses(-1)) return SIZE * rising(Math.min(1.0F, t / SECOND_GROW));
        return SIZE * closing((t - shellCloses(-1)) / (LAND - VEIL_BEFORE - shellCloses(-1)));
    }

    /// A shell's radius (blocks; -1: the Veil's, on the screen).
    public static float layer(float t, int k) {
        return 2.0F * SIZE * closing(shellClosed(t, k), SHELL_K);
    }

    /// A shell's filter (RGB; the Veil's, and what is past the last: white, nothing changed).
    public static int filter(int k) {
        if (k < 0 || k >= LAYERS) return 0xFFFFFF;
        return mix(0xFFFFFF, LAYER_COLOUR[k], LAYER_STRENGTH);
    }

    public static int mix(int from, int to, float s) {
        int mixed = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int a = from >> shift & 255, b = to >> shift & 255;
            mixed |= Math.round(a + s * (b - a)) << shift;
        }
        return mixed;
    }

    /// The Core's radius, from what it was as the disc waited: spreading out to X just ahead of the Veil (which
    /// clears it behind), then closing in from the same moment as the Veil, slower: to the disc itself, just as
    /// it lands.
    public static float first(float t, float waiting) {
        float veil = SIZE * rising(Math.max(0.0F, Math.min(1.0F, t / SECOND_GROW)));
        // (from its own size as it waited, not all at once)
        float ahead = waiting + (CORE_AHEAD - waiting) * Math.max(0.0F, Math.min(1.0F, t / 10.0F));
        float core = Math.min(SIZE, veil + ahead);
        return core * closing((t - shellCloses(-1)) / (LAND - shellCloses(-1)));
    }

    /// How far out the middle of the landing's shockwave k is (blocks): slow, then faster and faster. Below 0 when it isn't there.
    public static float shock(int k, float t) {
        float age = t - LAND - SHOCK_WAITS[k];
        return age <= 0.0F || age >= SHOCK_FADES[k] ? -1.0F : SHOCK_SIZES[k] * opening(age / SHOCK_TIMES[k]);
    }

    /// How far either side of that its ring reaches.
    public static float shockHalf(int k, float t) {
        return 0.5F * SHOCK_THICKS[k] * Math.max(0.0F, 1.0F - (t - LAND - SHOCK_WAITS[k]) / SHOCK_FADES[k]);
    }

    /// The one wave of blocks behind them all: how high (blocks), how far it runs in all, how far behind that it is, and
    /// how soon the ground settles after it (blocks). Next to nothing nearer than SHOCK_CALM, where its owner stands, and
    /// strongest at SHOCK_BEST, less and less from there.
    public static final float SHOCK_LIFT = 0.8F;
    public static final float SHOCK_BLOCKS = 27.0F;
    public static final float SHOCK_BLOCKS_TIME = 34.0F;
    public static final float SHOCK_OVER = LAND + SHOCK_BLOCKS_TIME + 4.0F;
    public static final float SHOCK_BEHIND = 3.5F;
    public static final float SHOCK_TRAIL = 4.0F;
    public static final float SHOCK_CALM = 3.0F;
    public static final float SHOCK_BEST = 8.0F;
    public static final float SHOCK_CENTRE = 0.04F;

    public static float shockLift(float t, float distance) {
        if (t < LAND || t >= SHOCK_OVER) return 0.0F;
        float since = SHOCK_BLOCKS * opening((t - LAND) / SHOCK_BLOCKS_TIME) - SHOCK_BEHIND - distance;
        if (since <= 0.0F) return 0.0F;
        // (down again as the big one gets to it)
        float left = t < EXPAND ? 1.0F : Math.min(1.0F, (distance - me.gv0id.arbalests.entity.effect.CosmicSphereEntity.radiusAt(t - EXPAND)) / 2.0F);
        if (left <= 0.0F) return 0.0F;
        float s = Math.max(0.0F, Math.min(1.0F, (distance - SHOCK_CALM) / (SHOCK_BEST - SHOCK_CALM)));
        float here = SHOCK_CENTRE + (1.0F - SHOCK_CENTRE) * s * s * (3.0F - 2.0F * s);
        return SHOCK_LIFT * here * Math.min(1.0F, since / 1.5F) * (float) Math.exp(-since / SHOCK_TRAIL) * left * Math.min(1.0F, (SHOCK_OVER - t) / 4.0F);
    }

    /// The cracks in the ground as it comes down: the old ones die away, and new ones open up, each from somewhere of its own
    /// in to the middle, and fade away behind their wave, more and more of them and quicker and quicker. None opens up that
    /// would not be there before the circle that turns the colours round has closed, whenever that is (ticks).
    public static float pullStops() {
        return shellCloses(INVERTS + 1);
    }

    /// How much stronger they are then, and how near the disc they start to die down (blocks), to this much right at it.
    public static final float PULL_STRENGTH = 3.9F;
    public static final float PULL_WEAK = 3.0F;
    public static final float PULL_CENTRE = 0.1F;
    /// How far behind such a wave its crack stays up (blocks), and how long after the click all this takes to come on (ticks).
    public static final float PULL_TAIL = 3.0F;
    public static final float PULL_IN = 6.0F;

    /// How strong such a wave is this far along its crack (on top of its own strength, less the further out): stronger and
    /// stronger on its way in, then next to nothing as it gets to the middle. All gone as the disc touches down.
    public static float pull(float t, float along) {
        if (t >= LAND) return 0.0F;
        float s = Math.min(1.0F, along / PULL_WEAK);
        return (1.0F + Math.min(1.0F, t / PULL_IN) * (PULL_STRENGTH - 1.0F)) * (PULL_CENTRE + (1.0F - PULL_CENTRE) * s * s * (3.0F - 2.0F * s)) * Math.min(1.0F, (LAND - t) / 1.5F);
    }

    /// Shockwaves the other way round as it comes down: rings of starfield running in to it, one with each circle on the
    /// screen (the Veil, then the shells): setting off as it does, the same share of the way in all along, there as it closes,
    /// the last just as the disc touches down. From how far out (blocks); how far either side its ring reaches, setting off
    /// and getting there (blocks).
    public static final int INWARDS = LAYERS + 1;
    public static final float INWARD_FROM = 50.0F;
    public static final float INWARD_THIN = 0.5F;
    public static final float INWARD_THICK = 1.9F;
    /// How high the blocks come up just behind each (blocks), and how near the disc that starts to die down (blocks).
    public static final float INWARD_LIFT = 0.6F;
    public static final float INWARD_CALM = 4.0F;

    /// How far out the middle of ring k is (blocks). Below 0 when it isn't there.
    public static float inward(int k, float t) {
        float s = shellClosed(t, k - 1);
        return t < 0.0F || s <= 0.0F || s >= 1.0F ? -1.0F : INWARD_FROM * closing(s, SHELL_K);
    }

    public static float inwardHalf(int k, float t) {
        float s = shellClosed(t, k - 1);
        return (INWARD_THIN + (INWARD_THICK - INWARD_THIN) * s) * Math.min(1.0F, s / 0.15F) * Math.min(1.0F, inward(k, t) / 3.0F);
    }

    /// How far they lift a block this far out (blocks).
    public static float inwardLift(float t, float distance) {
        float most = 0.0F;
        for (int k = 0; k < INWARDS; k++) {
            float at = inward(k, t);
            if (at < 0.0F) continue;
            float off = distance - at - 1.5F;
            off /= off > 0.0F ? 3.0F : 1.3F;
            most = Math.max(most, (float) Math.exp(-off * off) * Math.min(1.0F, at / 3.0F));
        }
        return INWARD_LIFT * most * Math.min(1.0F, distance / INWARD_CALM);
    }

    /// How high the disc is, from how high it floated as it waited: floating slowly down, then a little bounce.
    public static float height(float t, float waiting) {
        if (t < LAND) return waiting * (1.0F - t / LAND);
        if (t < LAND + BOUNCE) {
            float s = (t - LAND) / BOUNCE;
            return BOUNCE_HEIGHT * 4.0F * s * (1.0F - s);
        }
        return 0.0F;
    }

    /// How much of its waiting pose (tipped on its edge, turning) the disc keeps as it floats down.
    public static float upright(float t) {
        return t < LAND ? 1.0F - t / LAND : 0.0F;
    }

    /// How strong the disc's own effects still are (1 until FADE, down to 0 by OVER).
    public static float fade(float t) {
        if (t < FADE) return 1.0F;
        return Math.max(0.0F, 1.0F - (t - FADE) / FADE_TIME);
    }
}
