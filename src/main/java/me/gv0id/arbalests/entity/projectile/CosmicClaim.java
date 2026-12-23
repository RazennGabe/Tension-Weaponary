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
    public static final int LAND = 60;
    public static final int BOUNCE = 12;
    public static final float BOUNCE_HEIGHT = 0.3F;
    /// X: how far the Core and the Veil spread on the click (blocks); the shells start at twice it.
    public static final float SIZE = 80.0F;
    /// How long the Veil takes to spread (ticks), and how far ahead of it the Core keeps (blocks).
    public static final int SECOND_GROW = 12;
    public static final float CORE_AHEAD = 8.0F;
    /// How long the Veil takes to close in over the ground (ticks), and how steeply (fast, then slow).
    public static final int CLOSING = 30;
    /// How long the Core takes (ticks): setting off with the Veil, slower, so a ring of starfield is left between them.
    public static final int CORE_CLOSING = 42;
    public static final double CLOSE_K = 2.0;
    /// The circles on the screen: the Veil (nothing on it), then the shells, inside out (green, really dark purple, one
    /// that turns the colours round, really dark green). Each closes in from 2X once the one inside it has closed, the last meeting the disc as it lands. Only
    /// two are ever seen, the one closing and the next all round it, which fades in as that one goes from 2X down to X.
    /// The shells' colour (RGB: what is seen through
    /// one is multiplied by it, as through coloured glass) and how strong (0 to 1).
    public static final int LAYERS = 4;
    /// The one that turns the colours round (no colour of its own).
    public static final int INVERTS = 2;
    public static final int[] LAYER_COLOUR = {0x4FBF63, 0x6B3F9C, 0xFFFFFF, 0x2A7A42};
    /// How long each circle takes to close in, of what the one before it took: quicker and quicker, all of them one after
    /// the other in LAND. And how steeply each does (fast, then slow).
    public static final double SHELL_QUICKENS = 0.85;
    /// The Veil, quicker than that (of what it would take).
    public static final double VEIL_TIME = 0.7;
    /// How much of LAND the circles spend closing (0 to 1). The rest the colours stay all over the screen, each as long as
    /// it takes for all of them to be seen for the same time, from fading in to closed.
    public static final double SHELL_CLOSING = 0.53;
    public static final double SHELL_K = 2.1;
    /// How far X reaches on the screen (from its middle to its corners: 1): short of them, so the first shell is seen
    /// fading in round the Veil.
    public static final float SCREEN = 0.7F;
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
        return closing(s, CLOSE_K);
    }

    private static float closing(float s, double k) {
        if (s <= 0.0F) return 1.0F;
        if (s >= 1.0F) return 0.0F;
        return (float) ((Math.exp(-k * s) - Math.exp(-k)) / (1.0 - Math.exp(-k)));
    }

    /// How much of its closing it takes to halve (0 to 1): a circle from 2X to X, while the next one fades in.
    private static final float HALVED = (float) (-Math.log(0.5 + 0.5 * Math.exp(-SHELL_K)) / SHELL_K);

    /// When shell k starts closing in (-1: the Veil on the screen; over the ground it sets off with the first), and when it
    /// has: the last as the disc lands.
    public static float shellCloses(int k) {
        return CLOSES[k + 1][0];
    }

    private static final float[][] CLOSES = closes();

    private static float[][] closes() {
        double[] took = new double[LAYERS + 1];
        double all = 0.0;
        for (int k = 0; k <= LAYERS; k++) all += took[k] = k == 0 ? VEIL_TIME : Math.pow(SHELL_QUICKENS, k);
        // (a colour is seen as the circle before it closes, as it stays, and as its own closes)
        double seen = 1.0 - SHELL_CLOSING;
        for (int k = 0; k <= LAYERS; k++) {
            took[k] *= SHELL_CLOSING / all;
            if (k > 0) seen += took[k - 1] + took[k];
        }
        seen /= LAYERS;
        double[][] at = new double[LAYERS + 1][2];
        double end = 0.0;
        for (int k = 0; k <= LAYERS; k++) {
            at[k][0] = k == 0 ? 0.0 : end + Math.max(0.0, seen - took[k - 1] - took[k]);
            end = at[k][1] = at[k][0] + took[k];
        }
        float[][] closes = new float[LAYERS + 1][2];
        for (int k = 0; k <= LAYERS; k++) for (int i = 0; i < 2; i++) closes[k][i] = (float) (LAND * at[k][i] / end);
        return closes;
    }

    /// How much of its closing a shell has done (0 to 1).
    private static float shellClosed(float t, int k) {
        float from = CLOSES[k + 1][0];
        return Math.max(0.0F, Math.min(1.0F, (t - from) / (CLOSES[k + 1][1] - from)));
    }

    /// The Veil's radius (blocks): spreading out to X, then closing in with the first shell (at half its size).
    public static float second(float t) {
        if (t < 0.0F) return 0.0F;
        if (t < shellCloses(0)) return SIZE * rising(Math.min(1.0F, t / SECOND_GROW));
        return SIZE * closing((t - shellCloses(0)) / CLOSING);
    }

    /// A shell's radius (blocks; -1: the Veil's, on the screen).
    public static float layer(float t, int k) {
        return 2.0F * SIZE * closing(shellClosed(t, k), SHELL_K);
    }

    /// How far a shell has faded in (0 to 1), taking over from the one inside it all round that one's circle.
    public static float layerShows(float t, int k) {
        return Math.min(1.0F, shellClosed(t, k - 1) / HALVED);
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
