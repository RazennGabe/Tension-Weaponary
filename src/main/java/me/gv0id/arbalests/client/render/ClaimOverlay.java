package me.gv0id.arbalests.client.render;

import me.gv0id.arbalests.entity.projectile.CosmicClaim;
import me.gv0id.arbalests.entity.projectile.MusicDiscEntity;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/// The layers closing in on a Cosmic Disc as it is claimed (see CosmicClaim): each over the screen wherever the view
/// passes through it, but for the ground inside the second circle. Worked out over the screen in small cells:
/// each cell's ray through the sphere and onto the ground (flat, at the disc's height).
public final class ClaimOverlay {
    /// How many cells across the screen it is worked out in (the layers' colours are CosmicClaim's).
    private static final int CELLS = 160;
    /// How far under the disc's height the ground can be and still end a view ray there (blocks).
    private static final double GROUND_BELOW = 6.0;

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
            if (t >= CosmicClaim.LAND) continue;
            float second = CosmicClaim.second(t);
            Vec3 at = disc.getPosition(partialTick);
            double ox = eye.x - at.x, oy = eye.y - (at.y + 0.5), oz = eye.z - at.z;
            // (none of it seen from inside the second circle)
            if (ox * ox + oz * oz < second * (double) second) continue;
            // The ground: a flat plane at the disc's height
            double k = at.y - eye.y;
            int cell = Math.max(1, width / CELLS);
            // Each cell's ray, and where it meets the ground (the plane at the disc's height, only where there is ground
            // under that spot: over the void it goes on)
            int columns = (width + cell - 1) / cell, rows = (height + cell - 1) / cell;
            double[][] rays = new double[columns * rows][];
            for (int row = 0; row < rows; row++) {
                double v = 1.0 - 2.0 * (row * cell + cell * 0.5) / height;
                for (int column = 0; column < columns; column++) {
                    double u = 2.0 * (column * cell + cell * 0.5) / width - 1.0;
                    // (u right, v up: left points left, so right is -left)
                    double dx = look.x() - u * tanX * left.x() + v * tanY * up.x();
                    double dy = look.y() - u * tanX * left.y() + v * tanY * up.y();
                    double dz = look.z() - u * tanX * left.z() + v * tanY * up.z();
                    double end = Double.MAX_VALUE;
                    if (dy * k > 0.0) {
                        double s = k / dy;
                        int gx = net.minecraft.util.Mth.floor(eye.x + dx * s), gz = net.minecraft.util.Mth.floor(eye.z + dz * s);
                        int ground = minecraft.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, gx, gz);
                        if (ground >= at.y - GROUND_BELOW) end = s;
                    }
                    rays[row * columns + column] = new double[] {dx, dy, dz, end};
                }
            }
            for (int layer = 0; layer < CosmicClaim.LAYER_MAX.length; layer++) {
                float radius = CosmicClaim.layer(t, layer);
                // Not seen from inside it; from outside, coming into view as it closes in, fully there by the time it
                // has closed in past this camera (so to whoever it passes, it is already its darkening)
                double distance = Math.sqrt(ox * ox + oy * oy + oz * oz);
                if (distance < radius) continue;
                float max = CosmicClaim.LAYER_MAX[layer];
                float shows = (float) Math.min(1.0, (max - radius) / Math.max(1.0, max - distance));
                int alpha = (int) (CosmicClaim.LAYER_ALPHA * shows);
                if (alpha <= 0) continue;
                int colour = (alpha << 24) | CosmicClaim.LAYER_COLOUR[layer];
                for (int row = 0, y = 0; y < height; row++, y += cell) {
                    int runFrom = -1;
                    for (int column = 0, x = 0; x <= width; column++, x += cell) {
                        boolean shown = false;
                        if (x < width) {
                            double[] ray = rays[row * columns + column];
                            double dx = ray[0], dy = ray[1], dz = ray[2], end = ray[3];
                            // Where the view passes through the layer outside the second circle, up to the ground
                            double[] in = through(ox, oy, oz, dx, dy, dz, radius, end);
                            if (in != null) {
                                double[] in2 = through(ox, oy, oz, dx, dy, dz, second, end);
                                shown = in2 == null || in2[0] > in[0] + 1.0E-3 || in2[1] < in[1] - 1.0E-3;
                            }
                        }
                        if (shown && runFrom < 0) runFrom = x;
                        if (!shown && runFrom >= 0) {
                            graphics.fill(runFrom, y, Math.min(x, width), Math.min(y + cell, height), colour);
                            runFrom = -1;
                        }
                    }
                }
            }
        }
    }
}
