package me.gv0id.arbalests.client.render;

import me.gv0id.arbalests.entity.projectile.CosmicClaim;
import me.gv0id.arbalests.entity.projectile.MusicDiscEntity;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/// The shells closing in on a Cosmic Disc as it is claimed (see CosmicClaim), drawn flat on the screen: each a circle
/// round where the disc is on the screen, as big as the shell looks from here, the Veil's circle cut out of its
/// middle. Each is a colour filter: what is behind it shows through in its colour, darker.
public final class ClaimOverlay {
    /// How far ahead of the view the disc must be for its circles to be drawn (blocks).
    private static final double NEAREST = 0.5;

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

    /// A circle of radius r round (cx, cy), but for the circle of radius hole in its middle, row by row
    /// (rows the same as the last drawn with it).
    //? if >=26.1 {
    /*private static void circle(net.minecraft.client.gui.GuiGraphicsExtractor graphics, int width, int height, double cx, double cy, double r, double hole, int colour, boolean invert) {
    *///?} else {
    private static void circle(net.minecraft.client.gui.GuiGraphics graphics, int width, int height, double cx, double cy, double r, double hole, int colour, boolean invert) {
    //?}
        if (r <= hole) return;
        int top = Math.max(0, (int) Math.floor(cy - r)), bottom = Math.min(height, (int) Math.ceil(cy + r));
        // (the stretch of rows being put together: from which row, and its spans: from, hole from, hole to, to)
        int start = top, a = 0, b = 0, c = 0, d = 0;
        for (int y = top; y <= bottom; y++) {
            int from = 0, holeFrom = 0, holeTo = 0, to = 0;
            double dy = y + 0.5 - cy, outer2 = r * r - dy * dy;
            if (y < bottom && outer2 > 0.0) {
                double outer = Math.sqrt(outer2), inner = Math.sqrt(Math.max(0.0, hole * hole - dy * dy));
                from = clamp(cx - outer, width);
                holeFrom = clamp(cx - inner, width);
                holeTo = clamp(cx + inner, width);
                to = clamp(cx + outer, width);
            }
            if (y < bottom && from == a && holeFrom == b && holeTo == c && to == d) continue;
            if (b == c) {
                if (a < d) graphics.fill(invert ? INVERT : FILTER, a, start, d, y, colour);
            } else {
                if (a < b) graphics.fill(invert ? INVERT : FILTER, a, start, b, y, colour);
                if (c < d) graphics.fill(invert ? INVERT : FILTER, c, start, d, y, colour);
            }
            start = y;
            a = from;
            b = holeFrom;
            c = holeTo;
            d = to;
        }
    }

    private static int clamp(double x, int width) {
        return (int) Math.round(Math.max(0.0, Math.min(width, x)));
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
            Vec3 at = disc.getPosition(partialTick);
            double ox = eye.x - at.x, oy = eye.y - (at.y + 0.5), oz = eye.z - at.z;
            // Where the disc is on the screen, and how far ahead of the view (none of it with the disc behind)
            double rx = -ox, ry = -oy, rz = -oz;
            double ahead = rx * look.x() + ry * look.y() + rz * look.z();
            if (ahead < NEAREST) continue;
            double across = -(rx * left.x() + ry * left.y() + rz * left.z()), high = rx * up.x() + ry * up.y() + rz * up.z();
            double cx = width / 2.0 * (1.0 + across / ahead / tanX), cy = height / 2.0 * (1.0 - high / ahead / tanY);
            // (blocks to GUI pixels: the Veil and the shells belong to the screen, not the world, so X takes up as
            // much of it wherever they are seen from; only from far off are they as small as they would look)
            double scale = Math.min(CosmicClaim.SCREEN * Math.sqrt(width * (double) width + height * (double) height) / 2.0 / CosmicClaim.SIZE, height / 2.0 / tanY / ahead);
            //? if <1.21.2 {
            /*// (all in one go, not each stretch drawn on its own)
            graphics.drawManaged(() -> shells(graphics, width, height, cx, cy, t, scale));
            *///?} else {
            shells(graphics, width, height, cx, cy, t, scale);
            //?}
            //? if >=1.21.2 && <1.21.6 {
            graphics.flush();
            //?}
        }
    }

    //? if >=26.1 {
    /*private static void shells(net.minecraft.client.gui.GuiGraphicsExtractor graphics, int width, int height, double cx, double cy, float t, double scale) {
    *///?} else {
    private static void shells(net.minecraft.client.gui.GuiGraphics graphics, int width, int height, double cx, double cy, float t, double scale) {
    //?}
        // From the innermost circle still closing out: each one's colour within it, up to the one inside it
        int k = -1;
        while (k < CosmicClaim.LAYERS && CosmicClaim.layer(t, k) <= 0.0F) k++;
        if (k >= CosmicClaim.LAYERS) return;
        // (to past the furthest corner)
        double all = Math.abs(cx) + Math.abs(cy) + width + height, hole = 0.0;
        while (true) {
            double r = Math.min(all, CosmicClaim.layer(t, k) * scale);
            ring(graphics, width, height, cx, cy, r, hole, CosmicClaim.filter(k), k == CosmicClaim.INVERTS ? 1.0F : 0.0F);
            hole = r;
            if (k + 1 >= CosmicClaim.LAYERS || t <= CosmicClaim.shellCloses(k + 1)) break;
            k++;
        }
        // All round the outermost, the next one's colour coming on
        float next = CosmicClaim.layerShows(t, k + 1);
        ring(graphics, width, height, cx, cy, all, hole, CosmicClaim.mix(CosmicClaim.filter(k), CosmicClaim.filter(k + 1), next),
                k == CosmicClaim.INVERTS ? 1.0F - next : k + 1 == CosmicClaim.INVERTS ? next : 0.0F);
    }

    /// A ring of a colour (as a filter), its colours turned round this much (0 to 1).
    //? if >=26.1 {
    /*private static void ring(net.minecraft.client.gui.GuiGraphicsExtractor graphics, int width, int height, double cx, double cy, double r, double hole, int colour, float turned) {
    *///?} else {
    private static void ring(net.minecraft.client.gui.GuiGraphics graphics, int width, int height, double cx, double cy, double r, double hole, int colour, float turned) {
    //?}
        if (colour != 0xFFFFFF) circle(graphics, width, height, cx, cy, r, hole, 0xFF000000 | colour, false);
        if (turned > 0.0F) circle(graphics, width, height, cx, cy, r, hole, 0xFF000000 | CosmicClaim.mix(0, 0xFFFFFF, turned), true);
    }
}
