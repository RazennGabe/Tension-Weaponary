package me.gv0id.arbalests.entity.projectile;

/// The timeline of a new Cosmic Disc being claimed by its owner (ticks since they clicked it), shared by the server
/// (what happens when) and the client (how it looks):
///
/// 1. A second circle grows out from it (slow, then fast), clearing the starfield of the first (the one round it while
///    it waited). It floats slowly down to the ground, the ground settling back, the shockwaves still coming (no
///    knockback).
/// 2. Out past everything in view are three more layers: green, a really dark purple and a really dark green (each
///    darkening and tinting what is inside it). They start unseen; closing in they come into view to anyone they
///    have not reached yet, fully there by the time they pass them (never seen from inside). As it falls they close
///    in on it one after another (the second circle first, the first circle with the green), all of them
///    meeting at the very spot it lands just as it touches down: LAND.
/// 3. LAND: a shockwave and a little bounce; EXPAND: a band of starfield sweeps out over the ground (see
///    CosmicSphereEntity).
/// 4. FADE: the disc's own effects die away, its sparks stop. FLY: it floats to its owner, into their inventory.
public final class CosmicClaim {
    public static final int LAND = 120;
    public static final int BOUNCE = 12;
    public static final float BOUNCE_HEIGHT = 0.3F;
    public static final int SECOND_GROW = 30;
    public static final float SECOND_MAX = 160.0F;
    /// How far the Core (the starfield round the disc) spreads as it is claimed, the Veil close behind it (blocks), and
    /// how far ahead of the Veil it keeps as they spread.
    public static final float CORE_MAX = 24.0F;
    public static final float CORE_AHEAD = 3.0F;
    /// How long each closes in for (ticks), and when each is closed (the second circle, then the layers out).
    public static final int CLOSING = 50;
    public static final int SECOND_CLOSED = LAND - 30;
    /// The layers, inside out: how big they start (blocks), when they are closed, their colour (RGB) and how strong.
    public static final float LAYER_START = 190.0F;
    public static final float[] LAYER_MAX = {LAYER_START, LAYER_START, LAYER_START};
    /// Closing in, a layer starts to show at LAYER_APPEARS blocks, fully there by LAYER_SHOWN (never from inside it).
    public static final float LAYER_APPEARS = 100.0F;
    public static final float LAYER_SHOWN = 60.0F;
    public static final int[] LAYER_CLOSED = {LAND - 20, LAND - 10, LAND};
    public static final int[] LAYER_COLOUR = {0x0C3A16, 0x1C0628, 0x031806};
    public static final int LAYER_ALPHA = 0x70;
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
        double k = 4.0;
        return (float) ((Math.exp(-k * s) - Math.exp(-k)) / (1.0 - Math.exp(-k)));
    }

    /// Closing in by closed, over CLOSING ticks, from max.
    private static float closingIn(float t, float max, int closed) {
        return max * closing((t - (closed - CLOSING)) / CLOSING);
    }

    /// The second circle's radius (blocks).
    public static float second(float t) {
        if (t < 0.0F) return 0.0F;
        if (t < SECOND_GROW) return SECOND_MAX * rising(t / SECOND_GROW);
        return closingIn(t, SECOND_MAX, SECOND_CLOSED);
    }

    /// How much of a layer shows at its size now (0 to 1).
    public static float layerShows(float t, int k) {
        float r = layer(t, k);
        if (r <= 0.0F) return 0.0F;
        return Math.max(0.0F, Math.min(1.0F, (LAYER_APPEARS - r) / (LAYER_APPEARS - LAYER_SHOWN)));
    }

    /// A layer's radius (blocks).
    public static float layer(float t, int k) {
        if (t < 0.0F) return 0.0F;
        return closingIn(t, LAYER_MAX[k], LAYER_CLOSED[k]);
    }


    /// The Core's radius, from what it was as the disc waited: spreading out just ahead of the Veil (which clears it
    /// behind), then closing in with the first layer.
    public static float first(float t, float waiting) {
        float veil = t < SECOND_GROW ? SECOND_MAX * rising(Math.max(0.0F, t) / SECOND_GROW) : SECOND_MAX;
        float core = Math.max(waiting, Math.min(CORE_MAX, veil + CORE_AHEAD));
        return Math.min(core, layer(t, 0));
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
