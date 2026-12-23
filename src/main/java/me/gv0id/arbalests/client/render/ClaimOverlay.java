package me.gv0id.arbalests.client.render;

import me.gv0id.arbalests.entity.projectile.CosmicClaim;
import me.gv0id.arbalests.entity.projectile.MusicDiscEntity;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/// The green of a Cosmic Disc's third sphere as it is claimed (see CosmicClaim): over the screen wherever the view
/// passes through the sphere, but for the ground inside the second circle. Worked out over the screen in small cells:
/// each cell's ray through the sphere and onto the ground (flat, at the disc's height).
public final class ClaimOverlay {
    /// Its colour and how strong it is (0-255), and how many cells across the screen it is worked out in: a dark
    /// green, so it darkens what it covers as much as it tints it.
    private static final int GREEN = 0x0C3A16;
    private static final int ALPHA = 0x70;
    private static final int CELLS = 160;

    private ClaimOverlay() {
    }

    /// Where along a view ray (from o, off the sphere's middle, along d; up to end) it is inside a sphere of radius r:
    /// {from, to}, or null if it never is.
    private static double[] through(double ox, double oy, double oz, double dx, double dy, double dz, float r, double end) {
        double a = dx * dx + dy * dy + dz * dz, b = ox * dx + oy * dy + oz * dz, c = ox * ox + oy * oy + oz * oz - r * (double) r;
        double disc = b * b - a * c;
        if (disc <= 0.0) return null;
        double root = Math.sqrt(disc);
        double from = Math.max(0.0, (-b - root) / a), to = Math.min(end, (-b + root) / a);
        return from < to ? new double[] {from, to} : null;
    }

    //? if >=26.1 {
    /*public static void render(net.minecraft.client.gui.GuiGraphicsExtractor graphics, float partialTick) {
    *///?} else {
    public static void render(net.minecraft.client.gui.GuiGraphics graphics, float partialTick) {
    //?}
        if (QuakingGround.CLAIMING.isEmpty()) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;
        Camera camera = minecraft.gameRenderer.getMainCamera();
        //? if >=1.21.11 {
        /*Vec3 eye = camera.position();
        org.joml.Vector3fc look = camera.forwardVector(), up = camera.upVector(), left = camera.leftVector();
        *///?} else {
        Vec3 eye = camera.getPosition();
        org.joml.Vector3f look = camera.getLookVector(), up = camera.getUpVector(), left = camera.getLeftVector();
        //?}
        int width = graphics.guiWidth(), height = graphics.guiHeight();
        double tanY = Math.tan(Math.toRadians(minecraft.options.fov().get()) / 2.0);
        double tanX = tanY * width / (double) height;
        for (MusicDiscEntity disc : QuakingGround.CLAIMING.values()) {
            if (disc.level() != minecraft.level) continue;
            float t = disc.claimTime(partialTick);
            if (t < CosmicClaim.LAND || t >= CosmicClaim.CLOSED) continue;
            float third = CosmicClaim.third(t), second = CosmicClaim.second(t);
            Vec3 at = disc.getPosition(partialTick);
            double ox = eye.x - at.x, oy = eye.y - (at.y + 0.5), oz = eye.z - at.z;
            // (none of it seen from inside the second circle)
            if (ox * ox + oz * oz < second * (double) second) continue;
            // The ground: a flat plane at the disc's height
            double k = at.y - eye.y;
            int cell = Math.max(1, width / CELLS);
            int colour = (ALPHA << 24) | GREEN;
            for (int y = 0; y < height; y += cell) {
                double v = 1.0 - 2.0 * (y + cell * 0.5) / height;
                int runFrom = -1;
                for (int x = 0; x <= width; x += cell) {
                    boolean green = false;
                    if (x < width) {
                        double u = 2.0 * (x + cell * 0.5) / width - 1.0;
                        // The ray (u right, v up): left points left, so right is -left
                        double dx = look.x() - u * tanX * left.x() + v * tanY * up.x();
                        double dy = look.y() - u * tanX * left.y() + v * tanY * up.y();
                        double dz = look.z() - u * tanX * left.z() + v * tanY * up.z();
                        // Green where the view passes through the third sphere outside the second (both round the
                        // disc), up to where it meets the ground
                        double end = dy * k > 0.0 ? k / dy : Double.MAX_VALUE;
                        double[] in3 = through(ox, oy, oz, dx, dy, dz, third, end);
                        if (in3 != null) {
                            double[] in2 = through(ox, oy, oz, dx, dy, dz, second, end);
                            green = in2 == null || in2[0] > in3[0] + 1.0E-3 || in2[1] < in3[1] - 1.0E-3;
                        }
                    }
                    if (green && runFrom < 0) runFrom = x;
                    if (!green && runFrom >= 0) {
                        graphics.fill(runFrom, y, Math.min(x, width), Math.min(y + cell, height), colour);
                        runFrom = -1;
                    }
                }
            }
        }
    }
}
