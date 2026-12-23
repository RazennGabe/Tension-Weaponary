package me.gv0id.arbalests.client.render;

import me.gv0id.arbalests.entity.projectile.CosmicClaim;
import me.gv0id.arbalests.entity.projectile.MusicDiscEntity;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/// The layers closing in on a Cosmic Disc as it is claimed (see CosmicClaim): each over the screen wherever the view
/// passes through it, but for the ground inside the second circle. Worked out over the screen ray by ray: each through
/// the sphere and onto the ground (flat, at the disc's height).
public final class ClaimOverlay {
    /// How many times across the screen each row is worked out (and then to the pixel where it changes).
    private static final int SAMPLES = 96;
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

    /// The view this frame: the ray through a point of the screen, and whether it shows a layer.
    private record View(Minecraft minecraft, Vec3 eye, org.joml.Vector3fc look, org.joml.Vector3fc up, org.joml.Vector3fc left,
                        int width, int height, double tanX, double tanY, double groundY, double ox, double oy, double oz,
                        float second) {
        /// The ray through (x, y) on the screen, and where it meets the ground (the plane at the disc's height, only
        /// where there is ground under that spot: over the void it goes on): {dx, dy, dz, end}.
        double[] ray(double x, double y) {
            double u = 2.0 * (x + 0.5) / this.width - 1.0, v = 1.0 - 2.0 * (y + 0.5) / this.height;
            // (u right, v up: left points left, so right is -left)
            double dx = this.look.x() - u * this.tanX * this.left.x() + v * this.tanY * this.up.x();
            double dy = this.look.y() - u * this.tanX * this.left.y() + v * this.tanY * this.up.y();
            double dz = this.look.z() - u * this.tanX * this.left.z() + v * this.tanY * this.up.z();
            double end = Double.MAX_VALUE, k = this.groundY - this.eye.y;
            if (dy * k > 0.0) {
                double s = k / dy;
                int gx = (int) Math.floor(this.eye.x + dx * s), gz = (int) Math.floor(this.eye.z + dz * s);
                int ground = this.minecraft.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, gx, gz);
                if (ground >= this.groundY - GROUND_BELOW) end = s;
            }
            return new double[] {dx, dy, dz, end};
        }

        /// Whether the ray passes through a layer of this radius outside the second circle, before the ground.
        boolean shows(double[] ray, float radius) {
            double[] in = through(this.ox, this.oy, this.oz, ray[0], ray[1], ray[2], radius, ray[3]);
            if (in == null) return false;
            double[] in2 = through(this.ox, this.oy, this.oz, ray[0], ray[1], ray[2], this.second, ray[3]);
            return in2 == null || in2[0] > in[0] + 1.0E-3 || in2[1] < in[1] - 1.0E-3;
        }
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
            View view = new View(minecraft, eye, look, up, left, width, height, tanX, tanY, at.y, ox, oy, oz, second);
            double distance = Math.sqrt(ox * ox + oy * oy + oz * oz);
            int layers = CosmicClaim.LAYERS;
            float[] radius = new float[layers];
            int[] colour = new int[layers];
            boolean any = false;
            for (int layer = 0; layer < layers; layer++) {
                radius[layer] = CosmicClaim.layer(t, layer);
                // Not seen from inside it; from outside, coming into view as it closes in (see CosmicClaim)
                int alpha = distance < radius[layer] ? 0 : (int) (CosmicClaim.LAYER_ALPHA * CosmicClaim.layerShows(t, layer));
                colour[layer] = (alpha << 24) | CosmicClaim.LAYER_COLOUR[layer];
                any |= alpha > 0;
            }
            if (!any) continue;
            // Row by row (a GUI pixel high): worked out every so often across, and where that changes, to the pixel
            int step = Math.max(1, width / SAMPLES), samples = (width + step - 1) / step + 1;
            boolean[][] shown = new boolean[layers][samples];
            for (int y = 0; y < height; y++) {
                for (int i = 0; i < samples; i++) {
                    double[] ray = view.ray(Math.min(width, i * step), y);
                    for (int layer = 0; layer < layers; layer++) shown[layer][i] = colour[layer] >>> 24 != 0 && view.shows(ray, radius[layer]);
                }
                for (int layer = 0; layer < layers; layer++) {
                    if (colour[layer] >>> 24 == 0) continue;
                    boolean[] row = shown[layer];
                    int runFrom = row[0] ? 0 : -1;
                    for (int i = 1; i < samples; i++) {
                        if (row[i] == row[i - 1]) continue;
                        // Where it changes between the two samples, to the pixel
                        int lo = (i - 1) * step, hi = Math.min(width, i * step);
                        while (hi - lo > 1) {
                            int mid = (lo + hi) >>> 1;
                            if (view.shows(view.ray(mid, y), radius[layer]) == row[i - 1]) lo = mid;
                            else hi = mid;
                        }
                        if (row[i]) runFrom = hi;
                        else {
                            graphics.fill(runFrom, y, hi, y + 1, colour[layer]);
                            runFrom = -1;
                        }
                    }
                    if (runFrom >= 0) graphics.fill(runFrom, y, width, y + 1, colour[layer]);
                }
            }
        }
    }
}
