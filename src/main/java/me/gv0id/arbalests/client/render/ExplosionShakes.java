package me.gv0id.arbalests.client.render;

/// How hard the mod's own explosions shake the camera (seen from the client as their emitter particle appears).
/// The cosmic explosion is the strongest.
public final class ExplosionShakes {
    public static final int COSMIC = 0, FIRE_BOOM = 1, FIRE_GUST = 2, ENDER = 3, SNOW = 4;
    /// Per kind: degrees on top of it, range (blocks), seconds.
    private static final float[][] SHAKES = {
            {4.0F, 64.0F, 0.9F},
            {2.5F, 48.0F, 0.6F},
            {1.5F, 28.0F, 0.4F},
            {1.2F, 24.0F, 0.35F},
            {1.0F, 20.0F, 0.3F},
    };

    private ExplosionShakes() {
    }

    public static void at(double x, double y, double z, int kind) {
        float[] shake = SHAKES[kind];
        CameraShake.explosion(x, y, z, shake[0], shake[1], shake[2]);
    }
}
