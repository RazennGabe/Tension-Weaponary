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
        /// Its middle, from where the entity is (by the camera).
        public double ox, oy, oz;
        public float radius, clearRadius, outer, inner;
        /// How much of its wall shows, and how big it flickers (from far off).
        public float wall, flicker;
    }

    /// How finely the spheres are drawn (around, and from top to bottom).
    private static final int SEGMENTS = 96;
    private static final int RINGS = 48;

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
            // (all but its wall drawn already: see StarfieldPass)
            state.to = state.from;
            state.odd = List.of();
        }
        state.radius = entity.radius(partialTick);
        state.clearRadius = entity.clearRadius(partialTick);
        state.outer = entity.outerShows(partialTick);
        state.inner = entity.innerShows(partialTick);
        state.cx = entity.centre.x;
        state.cy = entity.centre.y;
        state.cz = entity.centre.z;
        // (from too far to see the ground it goes over, it stays a while after)
        boolean far = away(ClientCompat.sight(state.cx, state.cy, state.cz)) > CosmicSphereEntity.MAX_RADIUS + chunks();
        state.wall = far ? entity.farShows(partialTick) : state.outer;
        state.flicker = far ? entity.flicker(partialTick) : 1.0F;
        state.ox = state.cx - entity.getX();
        state.oy = state.cy - entity.getY();
        state.oz = state.cz - entity.getZ();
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
        // otherwise), its edges white (added on), and its wall just past the outer edge
        var band = me.gv0id.arbalests.client.particles.CosmicParticles.useShader() ? ClientCompat.endCutout(STARFIELD_MASK) : ClientCompat.endPortal();
        poseStack.pushPose();
        poseStack.translate(state.ox, state.oy, state.oz);
        out.submitCustomGeometry(poseStack, band, (pose, v) -> cubes(state, pose.pose(), v, false));
        out.submitCustomGeometry(poseStack, ClientCompat.lightning(), (pose, v) -> cubes(state, pose.pose(), v, true));
        poseStack.popPose();
        if (state.wall > 0.0F) {
            boolean within = within(state);
            out.submitCustomGeometry(poseStack, within ? ClientCompat.darkQuads() : fading(state) ? ClientCompat.endCutout(STARFIELD_FADE) : band, (pose, v) -> wall(v, pose.pose(), state, within));
            if (!within) out.submitCustomGeometry(poseStack, ClientCompat.darkQuads(), (pose, v) -> outline(v, pose.pose(), state));
        }
    }
    *///?} else {
    public void render(State state, PoseStack poseStack, MultiBufferSource buffers, int light) {
        // The band itself through our cosmic shader where it runs (vanilla's end portal otherwise); its edges white
        net.minecraft.client.renderer.RenderType band = me.gv0id.arbalests.client.particles.CosmicParticles.useShader()
                ? ClientCompat.endCutout(STARFIELD_MASK) : ClientCompat.endPortal();
        poseStack.pushPose();
        poseStack.translate(state.ox, state.oy, state.oz);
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
            MultiBufferSource into = white > 0.0F ? type -> new Tinted(buffers.getBuffer(ClientCompat.lightning()), white(state, ox - sight.x(), oy - sight.y(), oz - sight.z(), white)) : starfield;
            net.minecraft.client.Minecraft.getInstance().getBlockRenderer().renderSingleBlock(odd.state(), poseStack, into, 0xF000F0, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
        poseStack.popPose();
        // Its wall just past the outer edge
        if (state.wall > 0.0F) {
            boolean within = within(state);
            wall(buffers.getBuffer(within ? ClientCompat.darkQuads() : fading(state) ? ClientCompat.endCutout(STARFIELD_FADE) : band), poseStack.last().pose(), state, within);
            if (!within) outline(buffers.getBuffer(ClientCompat.darkQuads()), poseStack.last().pose(), state);
        }
    }

    //?}

    /// All black: the cosmic shader shows the starfield over all of it.
    private static final net.minecraft.resources.ResourceLocation STARFIELD_MASK = me.gv0id.arbalests.Arbalests.identifierOf("textures/misc/starfield_mask.png");
    /// Black too, but from see-through (left) to solid (right): how much of the starfield shows goes by where on it.
    private static final net.minecraft.resources.ResourceLocation STARFIELD_FADE = me.gv0id.arbalests.Arbalests.identifierOf("textures/misc/starfield_fade.png");

    /// Whether its wall is drawn with that: as it fades away (vanilla's end portal can't: it only gets smaller).
    private static boolean fading(State state) {
        return state.wall < 1.0F && me.gv0id.arbalests.client.particles.CosmicParticles.useShader();
    }

    /// How deep the white edges are (blocks); how far past the outer edge its wall is, from within
    /// and from outside (just short of it, so the white of the ground's edge runs along its foot).
    private static final double EDGE = 1.2;
    private static final float WALL_PAST = 1.0F;
    private static final float WALL_SHORT = 0.1F;
    /// Its white outline from outside: how wide at least (blocks: a pixel of a block; pixels of the screen), and in how
    /// many pieces.
    private static final double OUTLINE = 1.0 / 16.0;
    private static final double OUTLINE_PIXELS = 2.0;
    private static final int OUTLINE_PIECES = 192;
    /// It is as big as it is from anywhere, until too far off to make out: then no smaller than this at its full size
    /// (its radius against how far off it is: about a twentieth of the screen's height across).
    private static final double SMALLEST = 0.03;
    /// Its wall from within: black, a little green.
    private static final int DARK_RED = 1, DARK_GREEN = 9, DARK_BLUE = 4;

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
        int c = shows > 0.0F ? white(state, x - sight.x(), y - sight.y(), z - sight.z(), shows) : 0;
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
    private static int white(State state, double x, double y, double z, float shows) {
        double away = Math.max(1.0E-3, Math.sqrt(x * x + y * y + z * z));
        // (by its own age: still while the game is frozen)
        double time = state.ageInTicks / 20.0;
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

    /// Whether the camera is within its wall.
    private static boolean within(State state) {
        ClientCompat.Sight sight = ClientCompat.sight(state.cx, state.cy, state.cz);
        double r = state.radius;
        return sight.x() * sight.x() + sight.y() * sight.y() + sight.z() * sight.z() < r * r;
    }

    /// Its wall: the starfield from outside, black from within. Further off than anything is drawn, every bit of it is
    /// brought nearer, looking the same: seen from anywhere, behind all that is nearer (see ClientCompat.drawnAt).
    private static void wall(com.mojang.blaze3d.vertex.VertexConsumer out, org.joml.Matrix4f pose, State state, boolean within) {
        ClientCompat.Sight sight = ClientCompat.sight(state.cx, state.cy, state.cz);
        double away = away(sight), r = within ? state.radius + WALL_PAST : shown(state, away);
        // (where on STARFIELD_FADE it shows this much)
        float shows = ((int) (255 * state.wall) + 0.5F) / 256.0F;
        for (int i = 0; i < RINGS; i++) {
            double a0 = Math.PI * i / RINGS - Math.PI / 2, a1 = Math.PI * (i + 1) / RINGS - Math.PI / 2;
            for (int j = 0; j < SEGMENTS; j++) {
                double b0 = 2 * Math.PI * j / SEGMENTS, b1 = 2 * Math.PI * (j + 1) / SEGMENTS;
                if (!within) {
                    // (only what of it faces the camera)
                    double a = (a0 + a1) / 2, b = (b0 + b1) / 2;
                    if (Math.cos(a) * Math.cos(b) * sight.x() + Math.sin(a) * sight.y() + Math.cos(a) * Math.sin(b) * sight.z() < r - r * 0.01 - 1.0) continue;
                }
                float[] p0 = point(state, sight, r, a0, b0), p1 = point(state, sight, r, a0, b1),
                        p2 = point(state, sight, r, a1, b1), p3 = point(state, sight, r, a1, b0);
                // (both ways round: whichever way it is seen from)
                for (float[] p : new float[][] {p0, p1, p2, p3, p3, p2, p1, p0}) {
                    if (within) out.addVertex(pose, p[0], p[1], p[2]).setColor(DARK_RED, DARK_GREEN, DARK_BLUE, (int) (255 * state.wall));
                    else out.addVertex(pose, p[0], p[1], p[2]).setColor(0, 0, 0, 255).setUv(shows, 0.5F);
                }
            }
        }
    }

    private static double away(ClientCompat.Sight sight) {
        return Math.sqrt(sight.x() * sight.x() + sight.y() * sight.y() + sight.z() * sight.z());
    }

    private static int chunks() {
        return net.minecraft.client.Minecraft.getInstance().options.getEffectiveRenderDistance() * 16;
    }

    /// How big it is drawn from outside, this far off: from too far to see the ground it goes over it flickers, and from
    /// too far to make it out it is made up to a size that can be.
    private static double shown(State state, double away) {
        double r = Math.max(0.05, state.radius - WALL_SHORT), plain = CosmicSphereEntity.MAX_RADIUS + chunks();
        return away > plain ? Math.min(away * 0.95, r * state.flicker * Math.max(1.0, SMALLEST * away / CosmicSphereEntity.MAX_RADIUS)) : r;
    }

    /// The white line round it, as seen from outside: a ring where the camera's sight just touches it.
    private static void outline(com.mojang.blaze3d.vertex.VertexConsumer out, org.joml.Matrix4f pose, State state) {
        ClientCompat.Sight sight = ClientCompat.sight(state.cx, state.cy, state.cz);
        double away = away(sight), r = shown(state, away);
        if (away <= r) return;
        double nx = sight.x() / away, ny = sight.y() / away, nz = sight.z() / away;
        // (two ways across the way to it)
        double ux = Math.abs(ny) > 0.9 ? 1.0 : 0.0, uy = 1.0 - ux, along = ux * nx + uy * ny;
        double ax = ux - along * nx, ay = uy - along * ny, az = -along * nz, length = Math.sqrt(ax * ax + ay * ay + az * az);
        ax /= length; ay /= length; az /= length;
        double bx = ny * az - nz * ay, by = nz * ax - nx * az, bz = nx * ay - ny * ax;
        double middle = r * r / away, round = r * Math.sqrt(1.0 - r * r / (away * away)), distance = Math.sqrt(away * away - r * r);
        net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
        double pixel = 2.0 * Math.tan(Math.toRadians(minecraft.options.fov().get()) / 2.0) / Math.max(1, minecraft.getWindow().getHeight());
        // (from just within it: the wall is made of flat pieces)
        double from = round * 0.999, to = round + Math.max(OUTLINE, OUTLINE_PIXELS * pixel * distance);
        for (int k = 0; k < OUTLINE_PIECES; k++) {
            double t0 = 2 * Math.PI * k / OUTLINE_PIECES, t1 = 2 * Math.PI * (k + 1) / OUTLINE_PIECES;
            double[][] corners = {{t0, from}, {t0, to}, {t1, to}, {t1, from}};
            for (int i = 0; i < 8; i++) {
                double[] c = corners[i < 4 ? i : 7 - i];
                double cos = Math.cos(c[0]) * c[1], sin = Math.sin(c[0]) * c[1];
                double x = nx * middle + ax * cos + bx * sin - sight.x(), y = ny * middle + ay * cos + by * sin - sight.y(), z = nz * middle + az * cos + bz * sin - sight.z();
                int white = white(state, x, y, z, 1.0F);
                double nearer = nearer(x, y, z);
                out.addVertex(pose, (float) (state.ox + sight.x() + x * nearer), (float) (state.oy + sight.y() + y * nearer), (float) (state.oz + sight.z() + z * nearer))
                        .setColor(white >> 16 & 0xFF, white >> 8 & 0xFF, white & 0xFF, (int) (255 * state.wall));
            }
        }
    }

    /// How much nearer something this way from the camera is brought.
    private static double nearer(double x, double y, double z) {
        double distance = Math.max(1.0E-3, Math.sqrt(x * x + y * y + z * z));
        return ClientCompat.drawnAt(distance) / distance;
    }

    /// A point of its wall, from where the entity is.
    private static float[] point(State state, ClientCompat.Sight sight, double r, double a, double b) {
        double x = r * Math.cos(a) * Math.cos(b), y = r * Math.sin(a), z = r * Math.cos(a) * Math.sin(b);
        double nearer = nearer(x - sight.x(), y - sight.y(), z - sight.z());
        return new float[] {(float) (state.ox + sight.x() + (x - sight.x()) * nearer), (float) (state.oy + sight.y() + (y - sight.y()) * nearer),
                (float) (state.oz + sight.z() + (z - sight.z()) * nearer)};
    }
}
