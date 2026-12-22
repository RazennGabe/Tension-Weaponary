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
