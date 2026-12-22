package me.gv0id.arbalests.client.render;

/// A small, quickly fading shake of the camera (not of where the player aims), added by CameraMixin.
public final class CameraShake {
    /// Strength (degrees at the start) and how long it lasts (seconds).
    private static float strength;
    private static float duration;
    private static long start;

    private CameraShake() {
    }

    public static void start(float degrees, float seconds) {
        strength = degrees;
        duration = seconds;
        start = System.nanoTime();
    }

    /// A shake from an explosion at x, y, z: strongest (degrees) on top of it, fading to nothing at range blocks. It
    /// only replaces a shake going on now if it is stronger than what is left of that one.
    public static void explosion(double x, double y, double z, float degrees, double range, float seconds) {
        net.minecraft.client.Camera camera = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera();
        //? if >=1.21.11 {
        /*net.minecraft.world.phys.Vec3 eye = camera.position();
        *///?} else {
        net.minecraft.world.phys.Vec3 eye = camera.getPosition();
        //?}
        double distance = eye.distanceTo(new net.minecraft.world.phys.Vec3(x, y, z));
        if (distance >= range) return;
        float wanted = (float) (degrees * (1.0 - distance / range));
        if (wanted > remaining()) start(wanted, seconds);
    }

    /// What is left of the shake going on now (degrees).
    private static float remaining() {
        if (strength <= 0.0F) return 0.0F;
        float t = (System.nanoTime() - start) / 1.0E9F;
        if (t >= duration) return 0.0F;
        float left = 1.0F - t / duration;
        return strength * left * left;
    }

    /// The offset to add to the camera's yaw (axis 0) or pitch (axis 1) right now.
    public static float offset(int axis) {
        if (strength <= 0.0F) return 0.0F;
        float t = (System.nanoTime() - start) / 1.0E9F;
        if (t >= duration) {
            strength = 0.0F;
            return 0.0F;
        }
        float left = 1.0F - t / duration;
        float amplitude = strength * left * left;
        return axis == 0 ? amplitude * (float) Math.sin(t * 95.0) : amplitude * 0.6F * (float) Math.cos(t * 73.0);
    }
}
