package me.gv0id.arbalests.client.render;

import me.gv0id.arbalests.entity.effect.CosmicSphereEntity;
import me.gv0id.arbalests.entity.projectile.CosmicClaim;
import me.gv0id.arbalests.entity.projectile.MusicDiscEntity;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/// The shells closing in on a Cosmic Disc as it is claimed (see CosmicClaim), drawn flat over the whole screen: which one's
/// colour goes by how far round from the disc one looks there. Each is a colour filter: what is behind it shows through in
/// its colour, darker.
public final class ClaimOverlay {
    // How the shells are drawn: what is on the screen multiplied by their colour (a filter, not paint over it)
    //? if >=26.4 {
    /*private static final com.mojang.blaze3d.pipeline.RenderPipeline FILTER_PIPELINE = com.mojang.blaze3d.pipeline.RenderPipeline.builder()
            .withLocation(me.gv0id.arbalests.Arbalests.identifierOf("pipeline/claim_filter"))
            .withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.GLOBALS)
            .withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withVertexShader("core/gui")
            .withFragmentShader("core/gui")
            .withColorTargetState(new com.mojang.renderpearl.api.pipeline.ColorTargetState(new com.mojang.renderpearl.api.pipeline.BlendFunction(
                    com.mojang.renderpearl.api.pipeline.BlendFactor.DST_COLOR, com.mojang.renderpearl.api.pipeline.BlendFactor.ZERO,
                    com.mojang.renderpearl.api.pipeline.BlendFactor.ZERO, com.mojang.renderpearl.api.pipeline.BlendFactor.ONE)))
            .withVertexBinding(0, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR)
            .withPrimitiveTopology(com.mojang.renderpearl.api.pipeline.PrimitiveTopology.QUADS)
            .build();
    private static final net.minecraft.client.gui.GuiPipeline FILTER = net.minecraft.client.gui.GuiPipeline.of(() -> FILTER_PIPELINE);
    *///?} else if >=26.3 {
    /*private static final com.mojang.renderpearl.api.pipeline.RenderPipeline FILTER = com.mojang.renderpearl.api.pipeline.RenderPipeline.builder(me.gv0id.arbalests.mixin.client.GuiSnippetAccessor.arbalests$guiSnippet())
            .withLocation(me.gv0id.arbalests.Arbalests.identifierOf("pipeline/claim_filter"))
            .withColorTargetState(new com.mojang.renderpearl.api.pipeline.ColorTargetState(new com.mojang.renderpearl.api.pipeline.BlendFunction(
                    com.mojang.renderpearl.api.pipeline.BlendFactor.DST_COLOR, com.mojang.renderpearl.api.pipeline.BlendFactor.ZERO,
                    com.mojang.renderpearl.api.pipeline.BlendFactor.ZERO, com.mojang.renderpearl.api.pipeline.BlendFactor.ONE)))
            .build();
    *///?} else if >=26.2 {
    /*private static final com.mojang.blaze3d.pipeline.RenderPipeline FILTER = com.mojang.blaze3d.pipeline.RenderPipeline.builder(me.gv0id.arbalests.mixin.client.GuiSnippetAccessor.arbalests$guiSnippet())
            .withLocation(me.gv0id.arbalests.Arbalests.identifierOf("pipeline/claim_filter"))
            .withColorTargetState(new com.mojang.blaze3d.pipeline.ColorTargetState(new com.mojang.blaze3d.pipeline.BlendFunction(
                    com.mojang.blaze3d.platform.BlendFactor.DST_COLOR, com.mojang.blaze3d.platform.BlendFactor.ZERO,
                    com.mojang.blaze3d.platform.BlendFactor.ZERO, com.mojang.blaze3d.platform.BlendFactor.ONE)))
            .build();
    *///?} else if >=1.21.5 {
    /*private static final com.mojang.blaze3d.pipeline.RenderPipeline FILTER_PIPELINE = com.mojang.blaze3d.pipeline.RenderPipeline.builder(me.gv0id.arbalests.mixin.client.GuiSnippetAccessor.arbalests$guiSnippet())
            .withLocation(me.gv0id.arbalests.Arbalests.identifierOf("pipeline/claim_filter"))
            //? if >=26.1 {
            /^.withColorTargetState(new com.mojang.blaze3d.pipeline.ColorTargetState(new com.mojang.blaze3d.pipeline.BlendFunction(
                    com.mojang.blaze3d.platform.SourceFactor.DST_COLOR, com.mojang.blaze3d.platform.DestFactor.ZERO,
                    com.mojang.blaze3d.platform.SourceFactor.ZERO, com.mojang.blaze3d.platform.DestFactor.ONE)))
            ^///?} else {
            .withBlend(new com.mojang.blaze3d.pipeline.BlendFunction(
                    com.mojang.blaze3d.platform.SourceFactor.DST_COLOR, com.mojang.blaze3d.platform.DestFactor.ZERO,
                    com.mojang.blaze3d.platform.SourceFactor.ZERO, com.mojang.blaze3d.platform.DestFactor.ONE))
            //?}
            .build();
    //? if >=1.21.6 {
    private static final com.mojang.blaze3d.pipeline.RenderPipeline FILTER = FILTER_PIPELINE;
    //?} else {
    /^private static final net.minecraft.client.renderer.RenderType FILTER = net.minecraft.client.renderer.RenderType.create("arbalests_claim_filter", 1536, FILTER_PIPELINE,
            net.minecraft.client.renderer.RenderType.CompositeState.builder().createCompositeState(false));
    ^///?}
    *///?} else {
    private static final net.minecraft.client.renderer.RenderType FILTER = net.minecraft.client.renderer.RenderType.create("arbalests_claim_filter",
            com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR, com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, 1536,
            net.minecraft.client.renderer.RenderType.CompositeState.builder()
                    .setShaderState(net.minecraft.client.renderer.RenderStateShard.RENDERTYPE_GUI_SHADER)
                    .setTransparencyState(new net.minecraft.client.renderer.RenderStateShard.TransparencyStateShard("arbalests_multiply", () -> {
                        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
                        com.mojang.blaze3d.systems.RenderSystem.blendFuncSeparate(
                                com.mojang.blaze3d.platform.GlStateManager.SourceFactor.DST_COLOR, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ZERO,
                                com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ZERO, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
                    }, () -> {
                        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
                        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
                    }))
                    .createCompositeState(false));
    //?}

    // The one that turns the colours round: white inverts what is on the screen, black leaves it, grey in between
    //? if >=26.4 {
    /*private static final com.mojang.blaze3d.pipeline.RenderPipeline INVERT_PIPELINE = com.mojang.blaze3d.pipeline.RenderPipeline.builder()
            .withLocation(me.gv0id.arbalests.Arbalests.identifierOf("pipeline/claim_invert"))
            .withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.GLOBALS)
            .withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withVertexShader("core/gui")
            .withFragmentShader("core/gui")
            .withColorTargetState(new com.mojang.renderpearl.api.pipeline.ColorTargetState(new com.mojang.renderpearl.api.pipeline.BlendFunction(
                    com.mojang.renderpearl.api.pipeline.BlendFactor.ONE_MINUS_DST_COLOR, com.mojang.renderpearl.api.pipeline.BlendFactor.ONE_MINUS_SRC_COLOR,
                    com.mojang.renderpearl.api.pipeline.BlendFactor.ZERO, com.mojang.renderpearl.api.pipeline.BlendFactor.ONE)))
            .withVertexBinding(0, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR)
            .withPrimitiveTopology(com.mojang.renderpearl.api.pipeline.PrimitiveTopology.QUADS)
            .build();
    private static final net.minecraft.client.gui.GuiPipeline INVERT = net.minecraft.client.gui.GuiPipeline.of(() -> INVERT_PIPELINE);
    *///?} else if >=26.3 {
    /*private static final com.mojang.renderpearl.api.pipeline.RenderPipeline INVERT = com.mojang.renderpearl.api.pipeline.RenderPipeline.builder(me.gv0id.arbalests.mixin.client.GuiSnippetAccessor.arbalests$guiSnippet())
            .withLocation(me.gv0id.arbalests.Arbalests.identifierOf("pipeline/claim_invert"))
            .withColorTargetState(new com.mojang.renderpearl.api.pipeline.ColorTargetState(new com.mojang.renderpearl.api.pipeline.BlendFunction(
                    com.mojang.renderpearl.api.pipeline.BlendFactor.ONE_MINUS_DST_COLOR, com.mojang.renderpearl.api.pipeline.BlendFactor.ONE_MINUS_SRC_COLOR,
                    com.mojang.renderpearl.api.pipeline.BlendFactor.ZERO, com.mojang.renderpearl.api.pipeline.BlendFactor.ONE)))
            .build();
    *///?} else if >=26.2 {
    /*private static final com.mojang.blaze3d.pipeline.RenderPipeline INVERT = com.mojang.blaze3d.pipeline.RenderPipeline.builder(me.gv0id.arbalests.mixin.client.GuiSnippetAccessor.arbalests$guiSnippet())
            .withLocation(me.gv0id.arbalests.Arbalests.identifierOf("pipeline/claim_invert"))
            .withColorTargetState(new com.mojang.blaze3d.pipeline.ColorTargetState(new com.mojang.blaze3d.pipeline.BlendFunction(
                    com.mojang.blaze3d.platform.BlendFactor.ONE_MINUS_DST_COLOR, com.mojang.blaze3d.platform.BlendFactor.ONE_MINUS_SRC_COLOR,
                    com.mojang.blaze3d.platform.BlendFactor.ZERO, com.mojang.blaze3d.platform.BlendFactor.ONE)))
            .build();
    *///?} else if >=1.21.5 {
    /*private static final com.mojang.blaze3d.pipeline.RenderPipeline INVERT_PIPELINE = com.mojang.blaze3d.pipeline.RenderPipeline.builder(me.gv0id.arbalests.mixin.client.GuiSnippetAccessor.arbalests$guiSnippet())
            .withLocation(me.gv0id.arbalests.Arbalests.identifierOf("pipeline/claim_invert"))
            //? if >=26.1 {
            /^.withColorTargetState(new com.mojang.blaze3d.pipeline.ColorTargetState(new com.mojang.blaze3d.pipeline.BlendFunction(
                    com.mojang.blaze3d.platform.SourceFactor.ONE_MINUS_DST_COLOR, com.mojang.blaze3d.platform.DestFactor.ONE_MINUS_SRC_COLOR,
                    com.mojang.blaze3d.platform.SourceFactor.ZERO, com.mojang.blaze3d.platform.DestFactor.ONE)))
            ^///?} else {
            .withBlend(new com.mojang.blaze3d.pipeline.BlendFunction(
                    com.mojang.blaze3d.platform.SourceFactor.ONE_MINUS_DST_COLOR, com.mojang.blaze3d.platform.DestFactor.ONE_MINUS_SRC_COLOR,
                    com.mojang.blaze3d.platform.SourceFactor.ZERO, com.mojang.blaze3d.platform.DestFactor.ONE))
            //?}
            .build();
    //? if >=1.21.6 {
    private static final com.mojang.blaze3d.pipeline.RenderPipeline INVERT = INVERT_PIPELINE;
    //?} else {
    /^private static final net.minecraft.client.renderer.RenderType INVERT = net.minecraft.client.renderer.RenderType.create("arbalests_claim_invert", 1536, INVERT_PIPELINE,
            net.minecraft.client.renderer.RenderType.CompositeState.builder().createCompositeState(false));
    ^///?}
    *///?} else {
    private static final net.minecraft.client.renderer.RenderType INVERT = net.minecraft.client.renderer.RenderType.create("arbalests_claim_invert",
            com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR, com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, 1536,
            net.minecraft.client.renderer.RenderType.CompositeState.builder()
                    .setShaderState(net.minecraft.client.renderer.RenderStateShard.RENDERTYPE_GUI_SHADER)
                    .setTransparencyState(new net.minecraft.client.renderer.RenderStateShard.TransparencyStateShard("arbalests_invert", () -> {
                        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
                        com.mojang.blaze3d.systems.RenderSystem.blendFuncSeparate(
                                com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR,
                                com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ZERO, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
                    }, () -> {
                        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
                        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
                    }))
                    .createCompositeState(false));
    //?}

    private ClaimOverlay() {
    }

    //? if >=26.1 {
    /*public static void render(net.minecraft.client.gui.GuiGraphicsExtractor graphics, float partialTick) {
    *///?} else {
    public static void render(net.minecraft.client.gui.GuiGraphics graphics, float partialTick) {
    //?}
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;
        // Each claim there is: the disc's own, or, where that is too far off to be here, what this client was told
        java.util.List<Claim> claims = new java.util.ArrayList<>();
        for (MusicDiscEntity disc : QuakingGround.CLAIMING.values()) {
            if (disc.level() == minecraft.level) claims.add(new Claim(disc.getPosition(partialTick).add(0.0, 0.5, 0.0), disc.claimTime(partialTick)));
        }
        int here = claims.size();
        for (CosmicSphereEntity told : CosmicSphereEntity.told(minecraft.level)) {
            boolean known = false;
            for (Claim claim : claims.subList(0, here)) known |= Math.hypot(claim.at().x - told.centre.x, claim.at().z - told.centre.z) < SAME;
            if (!known) claims.add(new Claim(told.centre, told.tickCount + partialTick));
        }
        if (claims.isEmpty()) return;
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
        for (Claim claim : claims) {
            float t = claim.t();
            Vec3 at = claim.at();
            double ox = eye.x - at.x, oy = eye.y - at.y, oz = eye.z - at.z, distance = Math.sqrt(ox * ox + oy * oy + oz * oz);
            if (distance >= CosmicClaim.SEEN_LAST || distance < 1.0E-3) continue;
            CosmicClaim.Rings rings = CosmicClaim.rings(t, distance);
            if (rings == null) continue;
            // Which way the disc is: across the screen, up it and into it
            double rx = -ox / distance, ry = -oy / distance, rz = -oz / distance;
            Sight sight = new Sight(rings, CosmicClaim.seen(distance), -(rx * left.x() + ry * left.y() + rz * left.z()),
                    rx * up.x() + ry * up.y() + rz * up.z(), rx * look.x() + ry * look.y() + rz * look.z(), width, height, tanX, tanY);
            Patches filter = new Patches(false), turn = new Patches(true);
            sight.fill(filter, turn);
            //? if <1.21.2 {
            /*// (all in one go, not each on its own)
            graphics.drawManaged(() -> {
                draw(graphics, width, height, filter);
                draw(graphics, width, height, turn);
            });
            *///?} else {
            draw(graphics, width, height, filter);
            draw(graphics, width, height, turn);
            //?}
            //? if >=1.21.2 && <1.21.6 {
            graphics.flush();
            //?}
        }
    }

    /// A claim going on: where, and since when (ticks).
    private record Claim(Vec3 at, float t) {
    }

    /// A claim this client was told of this near a disc being claimed is that one's (blocks).
    private static final double SAME = 8.0;

    /// How many of the patches it is drawn in go across the screen, where no circle goes through them.
    private static final int PATCHES = 48;

    /// A claim as seen from here: which way the disc is (across the screen, up it, into it), how strong it all is.
    private record Sight(CosmicClaim.Rings rings, double shows, double across, double high, double ahead, int width, int height, double tanX, double tanY) {
        /// How far round from the disc one looks there on the screen (the cosine of it).
        private double cosine(double x, double y) {
            double a = (2.0 * x / this.width - 1.0) * this.tanX, b = (1.0 - 2.0 * y / this.height) * this.tanY;
            return (a * this.across + b * this.high + this.ahead) / Math.sqrt(a * a + b * b + 1.0);
        }

        /// The whole screen in patches: big ones where it is all the same circle's, else each row's stretches of the same.
        private void fill(Patches filter, Patches turn) {
            int size = Math.max(8, this.width / PATCHES);
            for (int y = 0; y < this.height; y += size) for (int x = 0; x < this.width; x += size) {
                int toX = Math.min(this.width, x + size), toY = Math.min(this.height, y + size);
                int layer = this.rings.at(this.cosine(x, y));
                if (!this.holds(x, y, toX, toY) && layer == this.rings.at(this.cosine(toX, y)) && layer == this.rings.at(this.cosine(x, toY)) && layer == this.rings.at(this.cosine(toX, toY))) {
                    this.patch(filter, turn, layer, x, y, toX, toY);
                    continue;
                }
                for (int row = y; row < toY; row++) {
                    int from = x, last = this.rings.at(this.cosine(x + 0.5, row + 0.5));
                    for (int k = x + 1; k <= toX; k++) {
                        int next = k == toX ? Integer.MIN_VALUE : this.rings.at(this.cosine(k + 0.5, row + 0.5));
                        if (next == last) continue;
                        this.patch(filter, turn, last, from, row, k, row + 1);
                        from = k;
                        last = next;
                    }
                }
            }
        }

        /// Whether the disc is there, or right opposite it (a circle may be within the patch).
        private boolean holds(int x, int y, int toX, int toY) {
            if (Math.abs(this.ahead) < 1.0E-3) return false;
            double cx = this.width / 2.0 * (1.0 + this.across / this.ahead / this.tanX), cy = this.height / 2.0 * (1.0 - this.high / this.ahead / this.tanY);
            return cx >= x - 1 && cx <= toX + 1 && cy >= y - 1 && cy <= toY + 1;
        }

        private void patch(Patches filter, Patches turn, int layer, int x, int y, int toX, int toY) {
            if (layer < 0) return;
            double a = this.shows(x, y), b = this.shows(x, toY), c = this.shows(toX, toY), d = this.shows(toX, y);
            int colour = CosmicClaim.filter(layer);
            if (colour != 0xFFFFFF) filter.add(x, y, toX, toY, CosmicClaim.tinted(colour, a), CosmicClaim.tinted(colour, b), CosmicClaim.tinted(colour, c), CosmicClaim.tinted(colour, d));
            if (layer == CosmicClaim.INVERTS) turn.add(x, y, toX, toY, CosmicClaim.turned(a), CosmicClaim.turned(b), CosmicClaim.turned(c), CosmicClaim.turned(d));
        }

        private double shows(double x, double y) {
            return this.shows * CosmicClaim.toward(this.cosine(x, y));
        }
    }

    /// Patches of the screen, a colour at each of their corners (left top, left bottom, right bottom, right top).
    private static final class Patches {
        private final boolean invert;
        private int[] all = new int[8 * 1024];
        private int count;

        private Patches(boolean invert) {
            this.invert = invert;
        }

        private void add(int x, int y, int toX, int toY, int a, int b, int c, int d) {
            if (this.count == this.all.length) this.all = java.util.Arrays.copyOf(this.all, this.count * 2);
            for (int value : new int[]{x, y, toX, toY, a, b, c, d}) this.all[this.count++] = value;
        }

        private void into(com.mojang.blaze3d.vertex.VertexConsumer out, float z) {
            for (int k = 0; k < this.count; k += 8) {
                int x = this.all[k], y = this.all[k + 1], toX = this.all[k + 2], toY = this.all[k + 3];
                out.addVertex(x, y, z).setColor(0xFF000000 | this.all[k + 4]);
                out.addVertex(x, toY, z).setColor(0xFF000000 | this.all[k + 5]);
                out.addVertex(toX, toY, z).setColor(0xFF000000 | this.all[k + 6]);
                out.addVertex(toX, y, z).setColor(0xFF000000 | this.all[k + 7]);
            }
        }
    }

    //? if >=26.1 {
    /*private static void draw(net.minecraft.client.gui.GuiGraphicsExtractor graphics, int width, int height, Patches patches) {
        if (patches.count == 0) return;
        ((me.gv0id.arbalests.mixin.client.GuiStateAccessor) graphics).arbalests$state().addGuiElement(new Element(patches, new net.minecraft.client.gui.navigation.ScreenRectangle(0, 0, width, height)));
    }
    *///?} else if >=1.21.6 {
    /*private static void draw(net.minecraft.client.gui.GuiGraphics graphics, int width, int height, Patches patches) {
        if (patches.count == 0) return;
        ((me.gv0id.arbalests.mixin.client.GuiStateAccessor) graphics).arbalests$state().submitGuiElement(new Element(patches, new net.minecraft.client.gui.navigation.ScreenRectangle(0, 0, width, height)));
    }
    *///?} else if >=1.21.2 {
    private static void draw(net.minecraft.client.gui.GuiGraphics graphics, int width, int height, Patches patches) {
        if (patches.count == 0) return;
        graphics.drawSpecial(buffers -> patches.into(buffers.getBuffer(patches.invert ? INVERT : FILTER), 0.0F));
    }
    //?} else {
    /*private static void draw(net.minecraft.client.gui.GuiGraphics graphics, int width, int height, Patches patches) {
        if (patches.count == 0) return;
        patches.into(graphics.bufferSource().getBuffer(patches.invert ? INVERT : FILTER), 0.0F);
    }
    *///?}

    //? if >=1.21.6 {
    /*private record Element(Patches patches, net.minecraft.client.gui.navigation.ScreenRectangle bounds)
            //? if >=26.1 {
            /^implements net.minecraft.client.renderer.state.gui.GuiElementRenderState {
            ^///?} else {
            implements net.minecraft.client.gui.render.state.GuiElementRenderState {
            //?}
        @Override
        //? if >=1.21.9 {
        /^public void buildVertices(com.mojang.blaze3d.vertex.VertexConsumer out) {
            this.patches.into(out, 0.0F);
        }
        ^///?} else {
        public void buildVertices(com.mojang.blaze3d.vertex.VertexConsumer out, float z) {
            this.patches.into(out, z);
        }
        //?}

        @Override
        //? if >=26.4 {
        /^public net.minecraft.client.gui.GuiPipeline pipeline() {
        ^///?} else if >=26.3 {
        /^public com.mojang.renderpearl.api.pipeline.RenderPipeline pipeline() {
        ^///?} else {
        public com.mojang.blaze3d.pipeline.RenderPipeline pipeline() {
        //?}
            return this.patches.invert ? INVERT : FILTER;
        }

        @Override
        public net.minecraft.client.gui.render.TextureSetup textureSetup() {
            return net.minecraft.client.gui.render.TextureSetup.noTexture();
        }

        @Override
        public net.minecraft.client.gui.navigation.ScreenRectangle scissorArea() {
            return null;
        }
    }
    *///?}
}
