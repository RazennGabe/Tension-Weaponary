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
    /// Its colour and how strong it is (0-255), and how many cells across the screen it is worked out in.
    private static final int GREEN = 0x30FF60;
    private static final int ALPHA = 0x60;
    private static final int CELLS = 160;

    private ClaimOverlay() {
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
            double oo = ox * ox + oy * oy + oz * oz;
            boolean insideThird = oo < third * (double) third;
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
                        double dd = dx * dx + dy * dy + dz * dz;
                        double od = ox * dx + oy * dy + oz * dz;
                        green = insideThird || (od < 0.0 && od * od - dd * (oo - third * (double) third) > 0.0);
                        if (green && dy * k > 0.0) {
                            // Onto the ground in front: not green there inside the second circle
                            double s = k / dy;
                            double gx = eye.x + dx * s - at.x, gz = eye.z + dz * s - at.z;
                            if (gx * gx + gz * gz < second * (double) second) green = false;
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
