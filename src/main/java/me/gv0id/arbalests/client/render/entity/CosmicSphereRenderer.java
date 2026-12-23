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
        public float wall, flicker, spin;
        /// The order it burns away in (see burns), once it does.
        public float[] burns;
    }

    /// How finely the spheres are drawn (around, and from top to bottom).
    private static final int SEGMENTS = 96;
    private static final int RINGS = 48;
    /// And while its wall burns away.
    private static final int BURN_SEGMENTS = 192;
    private static final int BURN_RINGS = 96;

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
        if (state.wall < 1.0F && entity.burns == null) entity.burns = burns(entity.unrest());
        state.burns = entity.burns;
        state.spin = far ? entity.spin(partialTick) : 0.0F;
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
            out.submitCustomGeometry(poseStack, within ? ClientCompat.darkQuads() : band, (pose, v) -> wall(v, pose.pose(), state, within, false));
            if (!within && state.wall < 1.0F) out.submitCustomGeometry(poseStack, ClientCompat.darkQuads(), (pose, v) -> wall(v, pose.pose(), state, false, true));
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
            MultiBufferSource into = white > 0.0F ? type -> new Tinted(buffers.getBuffer(ClientCompat.lightning()), white(ox - sight.x(), oy - sight.y(), oz - sight.z(), white)) : starfield;
            net.minecraft.client.Minecraft.getInstance().getBlockRenderer().renderSingleBlock(odd.state(), poseStack, into, 0xF000F0, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
        poseStack.popPose();
        // Its wall just past the outer edge
        if (state.wall > 0.0F) {
            boolean within = within(state);
            wall(buffers.getBuffer(within ? ClientCompat.darkQuads() : band), poseStack.last().pose(), state, within, false);
            if (!within && state.wall < 1.0F) wall(buffers.getBuffer(ClientCompat.darkQuads()), poseStack.last().pose(), state, false, true);
            if (!within) outline(buffers.getBuffer(ClientCompat.darkQuads()), poseStack.last().pose(), state);
        }
    }

    //?}

    /// All black: the cosmic shader shows the starfield over all of it.
    private static final net.minecraft.resources.ResourceLocation STARFIELD_MASK = me.gv0id.arbalests.Arbalests.identifierOf("textures/misc/starfield_mask.png");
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
    /// How much more is made of its wall far off (0: none, 1: as big on the screen however far), and from how far off
    /// (blocks): any nearer it is as big as it is.
    private static final double EXAGGERATED = 0.5;
    private static final double EXAGGERATED_FROM = 1200.0;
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

    /// Whether the camera is within its wall.
    private static boolean within(State state) {
        ClientCompat.Sight sight = ClientCompat.sight(state.cx, state.cy, state.cz);
        double r = state.radius;
        return sight.x() * sight.x() + sight.y() * sight.y() + sight.z() * sight.z() < r * r;
    }

    /// Its wall: the starfield from outside, black from within. Further off than anything is drawn, it is brought nearer
    /// and smaller, looking the same: seen from anywhere. At the end it goes piece by piece.
    private static void wall(com.mojang.blaze3d.vertex.VertexConsumer out, org.joml.Matrix4f pose, State state, boolean within, boolean edge) {
        ClientCompat.Sight sight = ClientCompat.sight(state.cx, state.cy, state.cz);
        double away = away(sight), r = within ? state.radius + WALL_PAST : shown(state, away), nearer = nearer(away, r);
        boolean burning = !within && state.wall < 1.0F;
        // (what burns next: white; hardly any while it has hardly begun)
        float burnt = state.wall, white = burnt - BURNING * Math.min(1.0F, (1.0F - burnt) / 0.15F);
        int rings = burning ? BURN_RINGS : RINGS, segments = burning ? BURN_SEGMENTS : SEGMENTS;
        for (int i = 0; i < rings; i++) {
            double a0 = Math.PI * i / rings - Math.PI / 2, a1 = Math.PI * (i + 1) / rings - Math.PI / 2;
            // (turning as it burns)
            double t0 = burning ? turned(state.spin, a0) : 0.0, t1 = burning ? turned(state.spin, a1) : 0.0;
            for (int j = 0; j < segments; j++) {
                double b0 = 2 * Math.PI * j / segments, b1 = 2 * Math.PI * (j + 1) / segments;
                if (!within) {
                    // (only what of it faces the camera)
                    double a = (a0 + a1) / 2, b = (b0 + b1 + t0 + t1) / 2;
                    if (Math.cos(a) * Math.cos(b) * sight.x() + Math.sin(a) * sight.y() + Math.cos(a) * Math.sin(b) * sight.z() < r - r * 0.01 - 1.0) continue;
                }
                float[][] piece = {point(state, sight, r, nearer, a0, b0 + t0), point(state, sight, r, nearer, a0, b1 + t0),
                        point(state, sight, r, nearer, a1, b1 + t1), point(state, sight, r, nearer, a1, b0 + t1)};
                if (burning) {
                    int at = i * (segments + 1) + j, up = at + segments + 1;
                    float[] burns = {state.burns[at], state.burns[at + 1], state.burns[up + 1], state.burns[up]};
                    for (int c = 0; c < 4; c++) piece[c] = new float[] {piece[c][0], piece[c][1], piece[c][2], burns[c]};
                    piece = edge ? cut(cut(piece, burnt, true), white, false) : cut(piece, white, true);
                }
                // (in fours, the last corner twice where there are only three; both ways round: whichever way it is seen from)
                for (int k = 1; k + 1 < piece.length; k += 2) {
                    float[] p0 = piece[0], p1 = piece[k], p2 = piece[k + 1], p3 = piece[Math.min(k + 2, piece.length - 1)];
                    for (float[] p : new float[][] {p0, p1, p2, p3, p3, p2, p1, p0}) {
                        if (within) out.addVertex(pose, p[0], p[1], p[2]).setColor(DARK_RED, DARK_GREEN, DARK_BLUE, (int) (255 * state.wall));
                        else if (edge) {
                            int tint = white(p[0] - state.ox - sight.x(), p[1] - state.oy - sight.y(), p[2] - state.oz - sight.z(), 1.0F);
                            out.addVertex(pose, p[0], p[1], p[2]).setColor(tint >> 16 & 0xFF, tint >> 8 & 0xFF, tint & 0xFF, 255);
                        } else corner(out, pose, 0, p[0], p[1], p[2]);
                    }
                }
            }
        }
    }

    /// What of a piece (its corners: where, and when each burns) burns before this, or after.
    private static float[][] cut(float[][] piece, float at, boolean before) {
        int in = 0;
        for (float[] p : piece) if (p[3] < at == before) in++;
        if (in == piece.length) return piece;
        if (in == 0) return new float[0][];
        List<float[]> left = new java.util.ArrayList<>(8);
        for (int k = 0; k < piece.length; k++) {
            float[] p = piece[k], q = piece[(k + 1) % piece.length];
            if (p[3] < at == before) left.add(p);
            if (p[3] < at != q[3] < at) {
                float s = (at - p[3]) / (q[3] - p[3]);
                left.add(new float[] {p[0] + (q[0] - p[0]) * s, p[1] + (q[1] - p[1]) * s, p[2] + (q[2] - p[2]) * s, at});
            }
        }
        return left.toArray(new float[0][]);
    }

    /// How wide the white edge of its burning holes is (share of the wall), and how many holes across it, about.
    private static final float BURNING = 0.05F;
    private static final double BURN_HOLES = 3.6;
    /// Its holes are streaks winding round it: how much flatter than wide, and how far round they lean from its foot to
    /// its top (radians); and how much quicker its top turns than halfway up (and its foot slower, share).
    private static final double STREAKS = 1.7;
    private static final double LEANS = 1.2;
    private static final double TWISTS = 0.5;
    /// How much it burns from its top down (0: anywhere at once; the more, the straighter the edge it burns along).
    private static final double DOWNWARD = 0.4;
    /// How broken up it gets as it burns, into islands of their own (0: hardly, 1: all crumbs).
    private static final double ISLANDS = 0.55;

    /// How far round it has turned this high up (radians).
    private static double turned(float spin, double a) {
        return 2 * Math.PI * spin * (1.0 + TWISTS * (2.0 * Math.sin(a) - 1.0));
    }

    /// The order its wall burns away in: for each corner of its pieces, how much of the wall is left when it goes (0 to 1).
    /// In ragged streaks, from its top down.
    private static float[] burns(int seed) {
        float[] burns = new float[(BURN_RINGS + 1) * (BURN_SEGMENTS + 1)];
        List<Integer> above = new java.util.ArrayList<>();
        for (int i = 0; i <= BURN_RINGS; i++) {
            double a = Math.PI * i / BURN_RINGS - Math.PI / 2;
            for (int j = 0; j <= BURN_SEGMENTS; j++) {
                double b = 2 * Math.PI * (j % BURN_SEGMENTS) / BURN_SEGMENTS;
                double lean = b - LEANS * Math.sin(a);
                double x = Math.cos(a) * Math.cos(lean), y = STREAKS * Math.sin(a), z = Math.cos(a) * Math.sin(lean);
                burns[i * (BURN_SEGMENTS + 1) + j] = (float) ((1.0 - ISLANDS) * lumps(x, y, z, BURN_HOLES, seed) + ISLANDS * lumps(x, y, z, BURN_HOLES * 2.3, seed + 1) + 0.06 * lumps(x, y, z, BURN_HOLES * 5.0, seed + 2) + DOWNWARD * Math.sin(a));
                if (i >= BURN_RINGS / 2 && j < BURN_SEGMENTS) above.add(i * (BURN_SEGMENTS + 1) + j);
            }
        }
        // (spread so that as much of it is gone as should be, going by the half above ground)
        above.sort(java.util.Comparator.comparingDouble(k -> burns[k]));
        float[] sizes = new float[above.size()], shares = new float[above.size()];
        double all = 0.0;
        for (int k = 0; k < sizes.length; k++) {
            sizes[k] = burns[above.get(k)];
            shares[k] = (float) (all += Math.cos(Math.PI * (above.get(k) / (BURN_SEGMENTS + 1)) / BURN_RINGS - Math.PI / 2));
        }
        for (int k = 0; k < burns.length; k++) {
            int at = java.util.Arrays.binarySearch(sizes, burns[k]);
            burns[k] = (float) (shares[Math.min(sizes.length - 1, at < 0 ? -at - 1 : at)] / all);
        }
        return burns;
    }

    /// When the wall goes that way from its middle.
    private static float burnsAt(float[] burns, float spin, double x, double y, double z) {
        double a = Math.asin(Math.max(-1.0, Math.min(1.0, y))), turn = (Math.atan2(z, x) - turned(spin, a)) / (2 * Math.PI);
        double i = (a / Math.PI + 0.5) * BURN_RINGS, j = (turn - Math.floor(turn)) * BURN_SEGMENTS;
        int i0 = Math.min(BURN_RINGS - 1, (int) i), j0 = Math.min(BURN_SEGMENTS - 1, (int) j), at = i0 * (BURN_SEGMENTS + 1) + j0, up = at + BURN_SEGMENTS + 1;
        double s = i - i0, t = j - j0;
        return (float) ((burns[at] * (1 - t) + burns[at + 1] * t) * (1 - s) + (burns[up] * (1 - t) + burns[up + 1] * t) * s);
    }

    /// Smooth random lumps in space, this many to 1 (0 to 1).
    private static double lumps(double x, double y, double z, double many, int seed) {
        x = x * many + 100.0; y = y * many + 100.0; z = z * many + 100.0;
        int ix = (int) x, iy = (int) y, iz = (int) z;
        double all = 0.0;
        for (int c = 0; c < 8; c++) {
            int cx = c & 1, cy = c >> 1 & 1, cz = c >> 2;
            double sx = x - ix, sy = y - iy, sz = z - iz;
            sx = sx * sx * (3 - 2 * sx); sy = sy * sy * (3 - 2 * sy); sz = sz * sz * (3 - 2 * sz);
            int h = (ix + cx) * 374761393 + (iy + cy) * 668265263 + (iz + cz) * 1274126177 + seed * 69069;
            h = (h ^ h >>> 13) * 1274126177;
            h ^= h >>> 16;
            all += (h & 0xFFFF) / 65535.0 * (cx == 1 ? sx : 1 - sx) * (cy == 1 ? sy : 1 - sy) * (cz == 1 ? sz : 1 - sz);
        }
        return all;
    }

    private static double away(ClientCompat.Sight sight) {
        return Math.sqrt(sight.x() * sight.x() + sight.y() * sight.y() + sight.z() * sight.z());
    }

    private static int chunks() {
        return net.minecraft.client.Minecraft.getInstance().options.getEffectiveRenderDistance() * 16;
    }

    /// How big it is drawn from outside, this far off: from too far to see the ground it goes over it flickers, and from a
    /// long way off it is made more of, the more the further off.
    private static double shown(State state, double away) {
        double r = Math.max(0.05, state.radius - WALL_SHORT), plain = CosmicSphereEntity.MAX_RADIUS + chunks();
        return away > plain ? Math.min(away * 0.95, r * state.flicker * Math.pow(Math.max(1.0, away / EXAGGERATED_FROM), EXAGGERATED)) : r;
    }

    /// How much nearer it is brought (what is drawn stops four times as far off as the chunks do).
    private static double nearer(double away, double r) {
        return Math.min(1.0, chunks() * 3.5 / (away + r));
    }

    /// The white line round it, as seen from outside: a ring where the camera's sight just touches it.
    private static void outline(com.mojang.blaze3d.vertex.VertexConsumer out, org.joml.Matrix4f pose, State state) {
        ClientCompat.Sight sight = ClientCompat.sight(state.cx, state.cy, state.cz);
        double away = away(sight), r = shown(state, away), nearer = nearer(away, r);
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
            if (state.wall < 1.0F) {
                // (gone where the wall under it has burnt away)
                double cos = Math.cos((t0 + t1) / 2) * round, sin = Math.sin((t0 + t1) / 2) * round;
                if (burnsAt(state.burns, state.spin, (nx * middle + ax * cos + bx * sin) / r, (ny * middle + ay * cos + by * sin) / r, (nz * middle + az * cos + bz * sin) / r) >= state.wall) continue;
            }
            double[][] corners = {{t0, from}, {t0, to}, {t1, to}, {t1, from}};
            for (int i = 0; i < 8; i++) {
                double[] c = corners[i < 4 ? i : 7 - i];
                double cos = Math.cos(c[0]) * c[1], sin = Math.sin(c[0]) * c[1];
                double x = nx * middle + ax * cos + bx * sin - sight.x(), y = ny * middle + ay * cos + by * sin - sight.y(), z = nz * middle + az * cos + bz * sin - sight.z();
                int white = white(x, y, z, 1.0F);
                out.addVertex(pose, (float) (state.ox + sight.x() + x * nearer), (float) (state.oy + sight.y() + y * nearer), (float) (state.oz + sight.z() + z * nearer))
                        .setColor(white >> 16 & 0xFF, white >> 8 & 0xFF, white & 0xFF, 255);
            }
        }
    }

    /// A point of its wall, from where the entity is.
    private static float[] point(State state, ClientCompat.Sight sight, double r, double nearer, double a, double b) {
        double x = r * Math.cos(a) * Math.cos(b), y = r * Math.sin(a), z = r * Math.cos(a) * Math.sin(b);
        return new float[] {(float) (state.ox + sight.x() + (x - sight.x()) * nearer), (float) (state.oy + sight.y() + (y - sight.y()) * nearer),
                (float) (state.oz + sight.z() + (z - sight.z()) * nearer)};
    }
}
