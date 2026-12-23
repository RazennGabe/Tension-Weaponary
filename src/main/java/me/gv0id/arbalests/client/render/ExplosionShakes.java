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

    /// A cosmic explosion is seen (and felt) from anywhere it is on screen: full strength up close, still a third
    /// of it however far; up close it shakes even unseen. scale: smaller for a portal's.
    public static void cosmic(double x, double y, double z, float scale) {
        float[] shake = SHAKES[COSMIC];
        double distance = CameraShake.eye().distanceTo(new net.minecraft.world.phys.Vec3(x, y, z));
        boolean near = distance < 24.0;
        if (!near && !CameraShake.inView(x, y, z)) return;
        float strength = (float) (shake[0] * Math.max(1.0 / 3.0, 1.0 - distance / shake[1]));
        CameraShake.offer(strength * scale, shake[2]);
    }

    /// A Cosmic Disc claimed, as its far shockwave gets to the camera from this far off (blocks): hardest near by (degrees),
    /// half that from CLAIM_HALVED blocks, less and less beyond; but rolling on longer (seconds) the further off.
    private static final float CLAIM = 3.0F;
    private static final double CLAIM_HALVED = 2000.0;

    public static void claimed(double distance) {
        float left = (float) (1.0 / (1.0 + distance / CLAIM_HALVED));
        CameraShake.offer(CLAIM * left, 2.0F - 1.2F * left);
    }

    /// While it is looked at, from however far, before that gets there and after: a tremble (degrees), as looking at the
    /// disc waiting gives (see QuakingGround), hardly any from far off.
    private static final float CLAIM_LOOK = 0.18F;
    private static final float CLAIM_LOOK_FAR = 0.06F;

    public static void claimLooked(net.minecraft.world.phys.Vec3 middle, double distance) {
        if (!CameraShake.inView(middle.x, middle.y, middle.z)) return;
        CameraShake.offer(CLAIM_LOOK_FAR + (CLAIM_LOOK - CLAIM_LOOK_FAR) * (float) (1.0 / (1.0 + distance / CLAIM_HALVED)), 0.3F);
    }

    public static void at(double x, double y, double z, int kind) {
        float[] shake = SHAKES[kind];
        CameraShake.explosion(x, y, z, shake[0], shake[1], shake[2]);
    }
}
