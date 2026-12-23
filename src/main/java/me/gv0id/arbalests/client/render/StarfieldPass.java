package me.gv0id.arbalests.client.render;

/// The Cosmic Disc's starfield over the world as one pass over the whole screen, straight after the terrain and before
/// anything that moves: a shader works out where each pixel is from its depth, and shows the starfield if that is within
/// the band round the disc (core/starfield_legacy). Everything in view is covered, undersides and all, for the same work
/// however far it reaches. On 1.21.1 for now; other versions, and shader packs, get it block by block (see QuakingGround
/// and CosmicSphereRenderer).
public final class StarfieldPass {
    private static boolean active;

    private StarfieldPass() {
    }

    /// Whether the starfield is drawn this way (as of the last frame): then nothing is to be drawn block by block, the
    /// quaking ground included (it is drawn here, under the starfield).
    public static boolean active() {
        return active;
    }

    //? if <1.21.2 {
    /*private static com.mojang.blaze3d.pipeline.RenderTarget depth;

    /// After the terrain, the camera's rotation in the model view matrix.
    public static void render(net.minecraft.client.Camera camera, float partialTick) {
        net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
        active = RenderLayer.starfieldShader != null && minecraft.level != null
                && me.gv0id.arbalests.client.particles.CosmicParticles.useShader() && !me.gv0id.arbalests.client.particles.CosmicParticles.shaderPackInUse();
        if (!active) return;
        net.minecraft.world.phys.Vec3 eye = camera.getPosition();
        java.util.List<me.gv0id.arbalests.entity.projectile.MusicDiscEntity> discs = QuakingGround.discs(minecraft.level);
        for (me.gv0id.arbalests.entity.projectile.MusicDiscEntity disc : discs) quake(minecraft, eye, disc, partialTick);
        boolean begun = false;
        for (me.gv0id.arbalests.entity.projectile.MusicDiscEntity disc : discs) {
            QuakingGround.Starfield field = QuakingGround.starfield(disc, partialTick);
            if (field.none()) continue;
            if (!begun) begin(minecraft);
            begun = true;
            float[] fronts = {-1.0F, -1.0F, -1.0F, -1.0F};
            System.arraycopy(field.fronts(), 0, fronts, 0, Math.min(4, field.fronts().length));
            draw(disc.getPosition(partialTick).subtract(eye), field.clear(), field.radius(), 0.0F, 0.0F, fronts);
        }
        for (me.gv0id.arbalests.entity.effect.CosmicSphereEntity sphere : me.gv0id.arbalests.entity.effect.CosmicSphereEntity.alive(minecraft.level)) {
            if (!begun) begin(minecraft);
            begun = true;
            draw(sphere.position().subtract(eye), sphere.clearRadius(partialTick), sphere.radius(partialTick),
                    sphere.innerShows(partialTick), sphere.outerShows(partialTick), new float[] {-1.0F, -1.0F, -1.0F, -1.0F});
        }
        if (begun) end();
    }

    /// The quaking ground round a disc, each block where it is, lifted.
    private static void quake(net.minecraft.client.Minecraft minecraft, net.minecraft.world.phys.Vec3 eye, me.gv0id.arbalests.entity.projectile.MusicDiscEntity disc, float partialTick) {
        java.util.List<QuakingGround.Drawn> blocks = QuakingGround.drawn(disc, partialTick);
        if (blocks.isEmpty()) return;
        net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        com.mojang.blaze3d.vertex.PoseStack poseStack = new com.mojang.blaze3d.vertex.PoseStack();
        for (QuakingGround.Drawn block : blocks) {
            poseStack.pushPose();
            poseStack.translate(block.pos().getX() - eye.x, block.pos().getY() + block.lift() - eye.y, block.pos().getZ() - eye.z);
            int light = net.minecraft.client.renderer.LevelRenderer.getLightColor(minecraft.level, block.pos().above());
            minecraft.getBlockRenderer().renderSingleBlock(block.state(), poseStack, buffers, light, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
        // (drawn now: the starfield goes by their depth)
        buffers.endBatch();
    }

    private static void begin(net.minecraft.client.Minecraft minecraft) {
        com.mojang.blaze3d.pipeline.RenderTarget main = minecraft.getMainRenderTarget();
        // A copy of the depth: it can't be read from while it is being drawn into
        if (depth == null) depth = new com.mojang.blaze3d.pipeline.TextureTarget(main.width, main.height, true, net.minecraft.client.Minecraft.ON_OSX);
        else if (depth.width != main.width || depth.height != main.height) depth.resize(main.width, main.height, net.minecraft.client.Minecraft.ON_OSX);
        //? if neoforge {
        /^// (only copied between the same formats)
        if (main.isStencilEnabled() && !depth.isStencilEnabled()) depth.enableStencil();
        ^///?}
        depth.copyDepthFrom(main);
        main.bindWrite(false);

        com.mojang.blaze3d.systems.RenderSystem.disableDepthTest();
        com.mojang.blaze3d.systems.RenderSystem.depthMask(false);
        com.mojang.blaze3d.systems.RenderSystem.disableCull();
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.blendFuncSeparate(
                com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ZERO, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
        com.mojang.blaze3d.systems.RenderSystem.setShader(() -> RenderLayer.starfieldShader);
        com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(0, depth.getDepthTextureId());
        com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(1, net.minecraft.client.renderer.blockentity.TheEndPortalRenderer.END_SKY_LOCATION);
        com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(2, RenderLayer.STARS);
        RenderLayer.starfieldShader.safeGetUniform("Inverse").set(new org.joml.Matrix4f(com.mojang.blaze3d.systems.RenderSystem.getProjectionMatrix())
                .mul(com.mojang.blaze3d.systems.RenderSystem.getModelViewMatrix()).invert());
        RenderLayer.starfieldShader.safeGetUniform("FrontWidth").set(QuakingGround.COSMIC_FRONT);
    }

    private static void draw(net.minecraft.world.phys.Vec3 centre, float from, float to, float whiteFrom, float whiteTo, float[] fronts) {
        net.minecraft.client.renderer.ShaderInstance shader = RenderLayer.starfieldShader;
        shader.safeGetUniform("Centre").set((float) centre.x, (float) centre.y, (float) centre.z);
        shader.safeGetUniform("Band").set(Math.max(0.0F, from), to, whiteFrom, whiteTo);
        shader.safeGetUniform("Fronts").set(fronts[0], fronts[1], fronts[2], fronts[3]);
        com.mojang.blaze3d.vertex.BufferBuilder screen = com.mojang.blaze3d.vertex.Tesselator.getInstance().begin(
                com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION);
        screen.addVertex(-1.0F, -1.0F, 0.0F);
        screen.addVertex(1.0F, -1.0F, 0.0F);
        screen.addVertex(1.0F, 1.0F, 0.0F);
        screen.addVertex(-1.0F, 1.0F, 0.0F);
        com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(screen.buildOrThrow());
    }

    private static void end() {
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        com.mojang.blaze3d.systems.RenderSystem.enableCull();
        com.mojang.blaze3d.systems.RenderSystem.depthMask(true);
        com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
    }
    *///?}
}
