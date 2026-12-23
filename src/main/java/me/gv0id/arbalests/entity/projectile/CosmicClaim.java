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
/// 3. LAND: a shockwave and a little bounce; EXPAND: a band of starfield sweeps out over the ground (see
///    CosmicSphereEntity).
/// 4. FADE: the disc's own effects die away, its sparks stop. FLY: it floats to its owner, into their inventory.
public final class CosmicClaim {
    public static final int LAND = 140;
    public static final int BOUNCE = 12;
    public static final float BOUNCE_HEIGHT = 0.3F;
    /// X: how far the Core and the Veil spread on the click (blocks); the shells start at twice it.
    public static final float SIZE = 80.0F;
    /// How long the Veil takes to spread (ticks), and how far ahead of it the Core keeps (blocks).
    public static final int SECOND_GROW = 30;
    public static final float CORE_AHEAD = 8.0F;
    /// How long the Veil and each shell take to close in (ticks), and how steeply (fast, then slow).
    public static final int CLOSING = 60;
    /// How long the Core takes (ticks): setting off with the Veil, slower, so a ring of starfield is left between them.
    public static final int CORE_CLOSING = 90;
    public static final double CLOSE_K = 2.0;
    /// The shells, inside out (green, really dark purple, really dark green): each starts closing in from 2X as the
    /// one inside it gets down to X, the last meeting the disc as it lands; each fading in
    /// by itself. Their colour (RGB: what is seen through
    /// one is multiplied by it, as through coloured glass) and how strong (0 to 1).
    public static final int LAYERS = 3;
    public static final int[] LAYER_COLOUR = {0x4FBF63, 0x6B3F9C, 0x2A7A42};
    /// How long each takes to fade in (ticks).
    public static final float LAYER_FADE = 12.0F;
    public static final float LAYER_STRENGTH = 0.9F;
    public static final int EXPAND = LAND + 2;
    public static final int FADE = EXPAND + 60;
    public static final int FADE_TIME = 30;
    public static final int FLY = FADE + FADE_TIME;

    private CosmicClaim() {
    }

    /// Slow, then fast (0 to 1 for 0 to 1).
    public static float rising(float s) {
        return MusicDiscEntity.ramp(s);
    }

    /// Fast, then slow, down from 1 to 0 (for 0 to 1).
    public static float closing(float s) {
        if (s <= 0.0F) return 1.0F;
        if (s >= 1.0F) return 0.0F;
        double k = CLOSE_K;
        return (float) ((Math.exp(-k * s) - Math.exp(-k)) / (1.0 - Math.exp(-k)));
    }

    /// How long closing takes to halve (ticks): a shell from 2X to X, when the next one sets off.
    private static final float HALVED = (float) (-Math.log(0.5 + 0.5 * Math.exp(-CLOSE_K)) / CLOSE_K) * CLOSING;

    /// When shell k starts closing in (the Veil with the first): the last is closed as the disc lands.
    public static float shellCloses(int k) {
        return LAND - CLOSING - (LAYERS - 1 - k) * HALVED;
    }

    /// The Veil's radius (blocks): spreading out to X, then closing in with the first shell (at half its size).
    public static float second(float t) {
        if (t < 0.0F) return 0.0F;
        if (t < shellCloses(0)) return SIZE * rising(Math.min(1.0F, t / SECOND_GROW));
        return SIZE * closing((t - shellCloses(0)) / CLOSING);
    }

    /// A shell's radius (blocks).
    public static float layer(float t, int k) {
        if (t < shellCloses(k)) return 2.0F * SIZE;
        return 2.0F * SIZE * closing((t - shellCloses(k)) / CLOSING);
    }

    /// When the Veil, closing in, passes someone this far from the disc (ticks; blocks across): they see no shell before.
    private static float veilPasses(double distance) {
        double end = Math.exp(-CLOSE_K);
        double size = Math.min(1.0, distance / SIZE);
        return shellCloses(0) + CLOSING * (float) (-Math.log(size * (1.0 - end) + end) / CLOSE_K);
    }

    /// How much of a shell shows (0 to 1) to someone this far from the disc: each fades in by itself as it starts
    /// closing in, or, if the Veil only passes them later, from then on, one after the other.
    public static float layerShows(float t, int k, double distance) {
        if (layer(t, k) <= 0.0F) return 0.0F;
        float from = Math.max(shellCloses(k), veilPasses(distance) + k * LAYER_FADE);
        return Math.max(0.0F, Math.min(1.0F, (t - from) / LAYER_FADE));
    }

    /// The Core's radius, from what it was as the disc waited: spreading out to X just ahead of the Veil (which
    /// clears it behind), then closing in from the same moment as the Veil, slower.
    public static float first(float t, float waiting) {
        float veil = SIZE * rising(Math.max(0.0F, Math.min(1.0F, t / SECOND_GROW)));
        // (from its own size as it waited, not all at once)
        float ahead = waiting + (CORE_AHEAD - waiting) * Math.max(0.0F, Math.min(1.0F, t / 10.0F));
        float core = Math.min(SIZE, veil + ahead);
        return core * closing((t - shellCloses(0)) / CORE_CLOSING);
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

    /// How strong the disc's own effects still are (1 until FADE, down to 0 by FLY).
    public static float fade(float t) {
        if (t < FADE) return 1.0F;
        return Math.max(0.0F, 1.0F - (t - FADE) / FADE_TIME);
    }
}
