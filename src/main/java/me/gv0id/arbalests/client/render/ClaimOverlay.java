package me.gv0id.arbalests.client.render;

import me.gv0id.arbalests.entity.projectile.CosmicClaim;
import me.gv0id.arbalests.entity.projectile.MusicDiscEntity;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/// The shells closing in on a Cosmic Disc as it is claimed (see CosmicClaim), drawn flat on the screen: each a circle
/// round where the disc is on the screen, as big as the shell looks from here, the Veil's circle cut out of its
/// middle.
public final class ClaimOverlay {
    /// How far ahead of the view the disc must be for its circles to be drawn (blocks).
    private static final double NEAREST = 0.5;

    private ClaimOverlay() {
    }

    /// A circle of radius r round (cx, cy), but for the circle of radius hole in its middle, row by row.
    //? if >=26.1 {
    /*private static void circle(net.minecraft.client.gui.GuiGraphicsExtractor graphics, int width, int height, double cx, double cy, double r, double hole, int colour) {
    *///?} else {
    private static void circle(net.minecraft.client.gui.GuiGraphics graphics, int width, int height, double cx, double cy, double r, double hole, int colour) {
    //?}
        if (r <= hole) return;
        int top = Math.max(0, (int) Math.floor(cy - r)), bottom = Math.min(height, (int) Math.ceil(cy + r));
        for (int y = top; y < bottom; y++) {
            double dy = y + 0.5 - cy;
            double outer2 = r * r - dy * dy;
            if (outer2 <= 0.0) continue;
            double outer = Math.sqrt(outer2);
            int from = clamp((int) Math.round(cx - outer), width), to = clamp((int) Math.round(cx + outer), width);
            double inner2 = hole * hole - dy * dy;
            if (inner2 <= 0.0) {
                if (from < to) graphics.fill(from, y, to, y + 1, colour);
                continue;
            }
            double inner = Math.sqrt(inner2);
            int holeFrom = clamp((int) Math.round(cx - inner), width), holeTo = clamp((int) Math.round(cx + inner), width);
            if (from < holeFrom) graphics.fill(from, y, holeFrom, y + 1, colour);
            if (holeTo < to) graphics.fill(holeTo, y, to, y + 1, colour);
        }
    }

    private static int clamp(int x, int width) {
        return Math.max(0, Math.min(width, x));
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
        org.joml.Vector3fc look = camera.getLookVector(), up = camera.getUpVector(), left = camera.getLeftVector();
        //?}
        int width = graphics.guiWidth(), height = graphics.guiHeight();
        double tanY = Math.tan(Math.toRadians(minecraft.options.fov().get()) / 2.0);
        double tanX = tanY * width / (double) height;
        for (MusicDiscEntity disc : QuakingGround.CLAIMING.values()) {
            if (disc.level() != minecraft.level) continue;
            float t = disc.claimTime(partialTick);
            if (t >= CosmicClaim.LAND) continue;
            float second = CosmicClaim.second(t);
            Vec3 at = disc.getPosition(partialTick);
            double ox = eye.x - at.x, oy = eye.y - (at.y + 0.5), oz = eye.z - at.z;
            // (none of it seen from inside the second circle)
            if (ox * ox + oz * oz < second * (double) second) continue;
            // Where the disc is on the screen, and how far ahead of the view (none of it with the disc behind)
            double rx = -ox, ry = -oy, rz = -oz;
            double ahead = rx * look.x() + ry * look.y() + rz * look.z();
            if (ahead < NEAREST) continue;
            double across = -(rx * left.x() + ry * left.y() + rz * left.z()), high = rx * up.x() + ry * up.y() + rz * up.z();
            double cx = width / 2.0 * (1.0 + across / ahead / tanX), cy = height / 2.0 * (1.0 - high / ahead / tanY);
            // (blocks there to GUI pixels)
            double scale = height / 2.0 / tanY / ahead;
            double hole = second * scale;
            for (int layer = 0; layer < CosmicClaim.LAYERS; layer++) {
                int alpha = (int) (CosmicClaim.LAYER_ALPHA * CosmicClaim.layerShows(t, layer));
                if (alpha <= 0) continue;
                circle(graphics, width, height, cx, cy, CosmicClaim.layer(t, layer) * scale, hole, (alpha << 24) | CosmicClaim.LAYER_COLOUR[layer]);
            }
        }
    }
}
