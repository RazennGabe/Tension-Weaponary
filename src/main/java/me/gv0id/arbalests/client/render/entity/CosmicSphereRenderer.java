package me.gv0id.arbalests.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import me.gv0id.arbalests.client.render.ClientCompat;
import me.gv0id.arbalests.entity.effect.CosmicSphereEntity;
//? if <26.1 {
import net.minecraft.client.renderer.MultiBufferSource;
//?}
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.AABB;

/// Draws a CosmicSphereEntity: its spheres, and the blocks it has taken in over again, a hair bigger, through the
/// end's starfield.
public class CosmicSphereRenderer extends EntityRenderer<CosmicSphereEntity, CosmicSphereRenderer.State> {
    public static class State extends EntityRenderState {
        public int[] xs = {}, ys = {}, zs = {};
        public float[] distances = {};
        public byte[] faces = {};
        public List<CosmicSphereEntity.Odd> odd = List.of();
        public int from, to;
        public double cx, cy, cz;
        public float radius, clearRadius, outer, inner;
    }

    /// How finely the spheres are drawn (around, and from top to bottom).
    private static final int SEGMENTS = 48;
    private static final int RINGS = 24;

    /// How much bigger than the block itself its starfield copy is drawn (so it covers it).
    private static final float COVER = 1.004F;

    public CosmicSphereRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CosmicSphereEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.xs = entity.xs;
        state.ys = entity.ys;
        state.zs = entity.zs;
        state.distances = entity.distances;
        state.faces = entity.faces;
        state.odd = entity.odd;
        state.from = entity.cleared;
        state.to = entity.count;
        if (me.gv0id.arbalests.client.render.StarfieldPass.active()) {
            // (all but the dark sphere drawn already: see StarfieldPass)
            state.to = state.from;
            state.odd = List.of();
        }
        state.radius = entity.radius(partialTick);
        state.clearRadius = entity.clearRadius(partialTick);
        state.outer = entity.outerShows(partialTick);
        state.inner = entity.innerShows(partialTick);
        state.cx = entity.getX();
        state.cy = entity.getY();
        state.cz = entity.getZ();
    }

    // Always drawn (its blocks reach far past its own box)
    //? if >=26.3 {
    /*@Override
    protected AABB getBoundingBoxForCulling(CosmicSphereEntity entity, float partialTick) {
        return entity.getBoundingBox().inflate(CosmicSphereEntity.MAX_RADIUS + 1.0);
    }
    *///?} else if >=1.21.2 {
    @Override
    protected AABB getBoundingBoxForCulling(CosmicSphereEntity entity) {
        return entity.getBoundingBox().inflate(CosmicSphereEntity.MAX_RADIUS + 1.0);
    }
    //?}

    @Override
    //? if >=1.21.9 {
    /*public void submit(State state, PoseStack poseStack, net.minecraft.client.renderer.SubmitNodeCollector out, net.minecraft.client.renderer.state.CameraRenderState cameraState) {
        // The blocks' open sides as plain cubes: the band through our cosmic shader where it runs (vanilla's end portal
        // otherwise), its edges white (added on), and the dark sphere just past the outer edge
        var band = me.gv0id.arbalests.client.particles.CosmicParticles.useShader() ? ClientCompat.endCutout(STARFIELD_MASK) : ClientCompat.endPortal();
        out.submitCustomGeometry(poseStack, band, (pose, v) -> cubes(state, pose.pose(), v, false));
        out.submitCustomGeometry(poseStack, ClientCompat.lightning(), (pose, v) -> cubes(state, pose.pose(), v, true));
        if (state.outer > 0.0F) {
            int alpha = (int) (DARK * state.outer);
            out.submitCustomGeometry(poseStack, ClientCompat.darkQuads(), (pose, v) -> sphere(v, pose.pose(), state.radius + DARK_PAST, alpha));
        }
    }
    *///?} else {
    public void render(State state, PoseStack poseStack, MultiBufferSource buffers, int light) {
        // The band itself through our cosmic shader where it runs (vanilla's end portal otherwise); its edges white
        net.minecraft.client.renderer.RenderType band = me.gv0id.arbalests.client.particles.CosmicParticles.useShader()
                ? ClientCompat.endCutout(STARFIELD_MASK) : ClientCompat.endPortal();
        cubes(state, poseStack.last().pose(), buffers.getBuffer(band), false);
        cubes(state, poseStack.last().pose(), buffers.getBuffer(ClientCompat.lightning()), true);
        // The plants and such, by their models (near enough to tell)
        ClientCompat.Sight sight = ClientCompat.sight(state.cx, state.cy, state.cz);
        MultiBufferSource starfield = type -> buffers.getBuffer(band);
        for (CosmicSphereEntity.Odd odd : state.odd) {
            if (odd.distance() < state.clearRadius || odd.distance() > state.radius) continue;
            double ox = odd.pos().getX() + 0.5 - state.cx, oy = odd.pos().getY() + 0.5 - state.cy, oz = odd.pos().getZ() + 0.5 - state.cz;
            if (sight.distance(ox, oy, oz) > ODD_SEEN || !sight.shows(ox, oy, oz)) continue;
            float white = whiteness(state, odd.distance());
            poseStack.pushPose();
            poseStack.translate(ox, oy, oz);
            poseStack.scale(COVER, COVER, COVER);
            poseStack.translate(-0.5, -0.5, -0.5);
            MultiBufferSource into = white > 0.0F ? type -> new Tinted(buffers.getBuffer(ClientCompat.lightning()), white(ox - sight.x(), oy - sight.y(), oz - sight.z(), white)) : starfield;
            net.minecraft.client.Minecraft.getInstance().getBlockRenderer().renderSingleBlock(odd.state(), poseStack, into, 0xF000F0, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
        // The dark sphere just past the outer edge, its inside face showing too
        if (state.outer > 0.0F) {
            int alpha = (int) (DARK * state.outer);
            sphere(buffers.getBuffer(ClientCompat.darkQuads()), poseStack.last().pose(), state.radius + DARK_PAST, alpha);
        }
    }

    //?}

    /// All black: the cosmic shader shows the starfield over all of it.
    private static final net.minecraft.resources.ResourceLocation STARFIELD_MASK = me.gv0id.arbalests.Arbalests.identifierOf("textures/misc/starfield_mask.png");
    /// How deep the white edges are (blocks); how dark the sphere past the outer edge is (0-255), and how far past it.
    private static final double EDGE = 1.2;
    private static final int DARK = 150;
    private static final float DARK_PAST = 1.0F;

    /// How white a block of the band this far out is: at its edges, as much as they still show (0 elsewhere).
    private static float whiteness(State state, double distance) {
        float white = 0.0F;
        if (state.radius - distance < EDGE) white = Math.max(white, state.outer);
        if (state.clearRadius > 0.0F && distance - state.clearRadius < EDGE) white = Math.max(white, state.inner);
        return white;
    }

    /// How far from the camera the band's plants and such are drawn (blocks).
    private static final double ODD_SEEN = 64.0;

    /// The band's whole blocks, those of their open sides the camera can see: the white edges' (white), or the rest (the
    /// starfield).
    private static void cubes(State state, org.joml.Matrix4f pose, com.mojang.blaze3d.vertex.VertexConsumer out, boolean white) {
        ClientCompat.Sight sight = ClientCompat.sight(state.cx, state.cy, state.cz);
        if (!white) {
            for (int k = state.from; k < state.to; k++) if (whiteness(state, state.distances[k]) <= 0.0F) cube(state, sight, pose, out, k, 0.0F);
            return;
        }
        // (they go by distance, near enough: the edges are at its two ends)
        int k = state.from;
        for (; k < state.to && state.distances[k] < state.clearRadius + EDGE + 2.0; k++) {
            float shows = whiteness(state, state.distances[k]);
            if (shows > 0.0F) cube(state, sight, pose, out, k, shows);
        }
        for (int j = state.to - 1; j >= k && state.distances[j] > state.radius - EDGE - 2.0; j--) {
            float shows = whiteness(state, state.distances[j]);
            if (shows > 0.0F) cube(state, sight, pose, out, j, shows);
        }
    }

    private static void cube(State state, ClientCompat.Sight sight, org.joml.Matrix4f pose, com.mojang.blaze3d.vertex.VertexConsumer out, int k, float shows) {
        float x = (float) (state.xs[k] - state.cx), y = (float) (state.ys[k] - state.cy), z = (float) (state.zs[k] - state.cz);
        if (!sight.shows(x + 0.5, y + 0.5, z + 0.5)) return;
        int open = state.faces[k];
        int c = shows > 0.0F ? white(x - sight.x(), y - sight.y(), z - sight.z(), shows) : 0;
        // Further off it stands out more from the block (depth is told apart less finely there)
        double away = sight.distance(x + 0.5, y + 0.5, z + 0.5);
        float g = (COVER - 1.0F) / 2.0F + (float) (away * away * 2.0E-6);
        float x0 = x - g, y0 = y - g, z0 = z - g, x1 = x + 1 + g, y1 = y + 1 + g, z1 = z + 1 + g;
        // (up, north, south, west, east, by Direction's 3D data value; each wound to face out)
        if ((open & 2) != 0 && sight.y() > y1) {
            corner(out, pose, c, x0, y1, z0); corner(out, pose, c, x0, y1, z1); corner(out, pose, c, x1, y1, z1); corner(out, pose, c, x1, y1, z0);
        }
        if ((open & 4) != 0 && sight.z() < z0) {
            corner(out, pose, c, x0, y0, z0); corner(out, pose, c, x0, y1, z0); corner(out, pose, c, x1, y1, z0); corner(out, pose, c, x1, y0, z0);
        }
        if ((open & 8) != 0 && sight.z() > z1) {
            corner(out, pose, c, x0, y0, z1); corner(out, pose, c, x1, y0, z1); corner(out, pose, c, x1, y1, z1); corner(out, pose, c, x0, y1, z1);
        }
        if ((open & 16) != 0 && sight.x() < x0) {
            corner(out, pose, c, x0, y0, z0); corner(out, pose, c, x0, y0, z1); corner(out, pose, c, x0, y1, z1); corner(out, pose, c, x0, y1, z0);
        }
        if ((open & 32) != 0 && sight.x() > x1) {
            corner(out, pose, c, x1, y0, z0); corner(out, pose, c, x1, y1, z0); corner(out, pose, c, x1, y1, z1); corner(out, pose, c, x1, y0, z1);
        }
    }

    /// The white of the edges, this much of it, seen this way from the camera: a touch blue here, a touch purple there (as
    /// the cosmic particles are), drifting (as in starfield_legacy.fsh).
    private static int white(double x, double y, double z, float shows) {
        double away = Math.max(1.0E-3, Math.sqrt(x * x + y * y + z * z));
        double time = (System.nanoTime() / 1_000_000L % 3_600_000L) / 1000.0;
        double a = Math.sin(6.2831853 * ((x + z) / away * 0.9 + y / away * 0.6 + time * 0.25));
        double b = Math.sin(6.2831853 * ((z - x) / away * 0.5 + y / away * 0.9 + time * 0.16));
        double purple = 0.5 + 0.3 * a + 0.2 * b;
        int red = (int) (255 * shows * (0.70 + 0.15 * purple)), green = (int) (255 * shows * (0.83 - 0.07 * purple)), blue = (int) (255 * shows);
        return red << 16 | green << 8 | blue;
    }

    private static void corner(com.mojang.blaze3d.vertex.VertexConsumer out, org.joml.Matrix4f pose, int c, float x, float y, float z) {
        out.addVertex(pose, x, y, z).setColor(c >> 16 & 0xFF, c >> 8 & 0xFF, c & 0xFF, 255).setUv(0.5F, 0.5F);
    }

    //? if <1.21.9 {
    /// Passes everything on, its colour scaled (for the white edges fading away, drawn added on).
    private record Tinted(com.mojang.blaze3d.vertex.VertexConsumer out, int white) implements com.mojang.blaze3d.vertex.VertexConsumer {
        @Override
        public com.mojang.blaze3d.vertex.VertexConsumer addVertex(float x, float y, float z) {
            this.out.addVertex(x, y, z);
            return this;
        }

        @Override
        public com.mojang.blaze3d.vertex.VertexConsumer setColor(int r, int g, int b, int a) {
            this.out.setColor(r * (this.white >> 16 & 0xFF) / 255, g * (this.white >> 8 & 0xFF) / 255, b * (this.white & 0xFF) / 255, a);
            return this;
        }

        @Override
        public com.mojang.blaze3d.vertex.VertexConsumer setUv(float u, float v) {
            this.out.setUv(u, v);
            return this;
        }

        @Override
        public com.mojang.blaze3d.vertex.VertexConsumer setUv1(int u, int v) {
            this.out.setUv1(u, v);
            return this;
        }

        @Override
        public com.mojang.blaze3d.vertex.VertexConsumer setUv2(int u, int v) {
            this.out.setUv2(u, v);
            return this;
        }

        @Override
        public com.mojang.blaze3d.vertex.VertexConsumer setNormal(float x, float y, float z) {
            this.out.setNormal(x, y, z);
            return this;
        }
    }

    //?}

    /// A sphere of radius r round the origin, both faces (so it shows from inside as well), black at this alpha.
    private static void sphere(com.mojang.blaze3d.vertex.VertexConsumer out, org.joml.Matrix4f pose, float r, int alpha) {
        for (int i = 0; i < RINGS; i++) {
            double a0 = Math.PI * i / RINGS - Math.PI / 2, a1 = Math.PI * (i + 1) / RINGS - Math.PI / 2;
            for (int j = 0; j < SEGMENTS; j++) {
                double b0 = 2 * Math.PI * j / SEGMENTS, b1 = 2 * Math.PI * (j + 1) / SEGMENTS;
                float[] p00 = point(r, a0, b0), p01 = point(r, a0, b1), p11 = point(r, a1, b1), p10 = point(r, a1, b0);
                vertex(out, pose, p00, alpha); vertex(out, pose, p01, alpha); vertex(out, pose, p11, alpha); vertex(out, pose, p10, alpha);
                vertex(out, pose, p10, alpha); vertex(out, pose, p11, alpha); vertex(out, pose, p01, alpha); vertex(out, pose, p00, alpha);
            }
        }
    }

    private static float[] point(float r, double a, double b) {
        return new float[] {(float) (r * Math.cos(a) * Math.cos(b)), (float) (r * Math.sin(a)), (float) (r * Math.cos(a) * Math.sin(b))};
    }

    private static void vertex(com.mojang.blaze3d.vertex.VertexConsumer out, org.joml.Matrix4f pose, float[] p, int alpha) {
        out.addVertex(pose, p[0], p[1], p[2]).setColor(0, 0, 0, alpha);
    }
}
