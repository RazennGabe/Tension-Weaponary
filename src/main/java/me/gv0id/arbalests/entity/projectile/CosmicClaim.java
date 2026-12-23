package me.gv0id.arbalests.entity.projectile;

/// The timeline of a new Cosmic Disc being claimed by its owner (ticks since they clicked it), shared by the server
/// (what happens when) and the client (how it looks):
///
/// 1. A second circle grows out on the ground from it (slow, then fast), clearing the starfield of the first (the one
///    round it while it waited). It floats slowly down to the ground, the shockwaves still coming (no knockback).
/// 2. LAND: it touches down, with a shockwave and a little bounce. The third sphere is there at once, bigger than
///    anything in view: everything in it shows green, but for the ground inside the second circle.
/// 3. The second circle quickly closes back in, the third sphere just after it; once that is down to the first
///    circle, the first closes in with it, a band of green and starfield squeezing in on the disc.
/// 4. EXPAND: all of it gone, a band of starfield sweeps out over the ground (see CosmicSphereEntity).
/// 5. FADE: the disc's own effects die away, its sparks stop. FLY: it floats to its owner, into their inventory.
public final class CosmicClaim {
    public static final int LAND = 60;
    public static final int BOUNCE = 12;
    public static final float BOUNCE_HEIGHT = 0.3F;
    public static final int SECOND_GROW = 30;
    public static final float SECOND_MAX = 160.0F;
    public static final float THIRD_MAX = 150.0F;
    public static final int SECOND_CLOSES = LAND + 30;
    public static final int THIRD_CLOSES = SECOND_CLOSES + 8;
    public static final int CLOSING = 30;
    public static final int CLOSED = THIRD_CLOSES + CLOSING;
    public static final int EXPAND = CLOSED + 4;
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

    /// The second circle's radius (on the ground, blocks).
    public static float second(float t) {
        if (t < 0.0F) return 0.0F;
        if (t < SECOND_GROW) return SECOND_MAX * rising(t / SECOND_GROW);
        if (t < SECOND_CLOSES) return SECOND_MAX;
        return SECOND_MAX * closing((t - SECOND_CLOSES) / CLOSING);
    }

    /// The third sphere's radius (blocks; 0 before it lands).
    public static float third(float t) {
        if (t < LAND) return 0.0F;
        if (t < THIRD_CLOSES) return THIRD_MAX;
        return THIRD_MAX * closing((t - THIRD_CLOSES) / CLOSING);
    }

    /// The first circle's radius, from what it was as the disc waited: closing in with the third sphere.
    public static float first(float t, float waiting) {
        if (t < THIRD_CLOSES) return waiting;
        return Math.min(waiting, third(t));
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
