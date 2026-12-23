package me.gv0id.arbalests.client.render;

/// What is on the screen bent round the edges of a claim's circles, as light is round a black hole (core/claim_bend), before
/// ClaimOverlay draws them over it. On 1.21.1 for now.
final class ClaimBend {
    private ClaimBend() {
    }

    //? if <1.21.2 {
    /*private static com.mojang.blaze3d.pipeline.RenderTarget copy;

    /// Bends it round (cx, cy) (GUI pixels), at these edges (see CosmicClaim.bends).
    static void render(int width, int height, double cx, double cy, java.util.List<float[]> edges) {
        net.minecraft.client.renderer.ShaderInstance shader = RenderLayer.claimBendShader;
        if (shader == null || edges.isEmpty()) return;
        // A copy of the screen: it can't be read from while it is being drawn into
        com.mojang.blaze3d.pipeline.RenderTarget main = net.minecraft.client.Minecraft.getInstance().getMainRenderTarget();
        boolean mac = net.minecraft.client.Minecraft.ON_OSX;
        if (copy == null) {
            copy = new com.mojang.blaze3d.pipeline.TextureTarget(main.width, main.height, false, mac);
            copy.setFilterMode(org.lwjgl.opengl.GL11.GL_LINEAR);
        } else if (copy.width != main.width || copy.height != main.height) {
            copy.resize(main.width, main.height, mac);
            copy.setFilterMode(org.lwjgl.opengl.GL11.GL_LINEAR);
        }
        com.mojang.blaze3d.platform.GlStateManager._glBindFramebuffer(org.lwjgl.opengl.GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
        com.mojang.blaze3d.platform.GlStateManager._glBindFramebuffer(org.lwjgl.opengl.GL30.GL_DRAW_FRAMEBUFFER, copy.frameBufferId);
        com.mojang.blaze3d.platform.GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, copy.width, copy.height,
                org.lwjgl.opengl.GL11.GL_COLOR_BUFFER_BIT, org.lwjgl.opengl.GL11.GL_NEAREST);
        main.bindWrite(false);

        com.mojang.blaze3d.systems.RenderSystem.disableDepthTest();
        com.mojang.blaze3d.systems.RenderSystem.depthMask(false);
        com.mojang.blaze3d.systems.RenderSystem.disableCull();
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        com.mojang.blaze3d.systems.RenderSystem.colorMask(true, true, true, false);
        com.mojang.blaze3d.systems.RenderSystem.setShader(() -> RenderLayer.claimBendShader);
        com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(0, copy.getColorTextureId());
        shader.safeGetUniform("Size").set((float) width, (float) height);
        shader.safeGetUniform("Middle").set((float) cx, (float) (height - cy));
        shader.safeGetUniform("Inside").set((float) me.gv0id.arbalests.entity.projectile.CosmicClaim.BENDS_INSIDE);
        int count = Math.min(6, edges.size());
        for (int k = 0; k < count; k++) shader.safeGetUniform("Edge[" + k + "]").set(edges.get(k)[0], edges.get(k)[1], edges.get(k)[2], edges.get(k)[3]);
        shader.safeGetUniform("Count").set((float) count);
        com.mojang.blaze3d.vertex.BufferBuilder screen = com.mojang.blaze3d.vertex.Tesselator.getInstance().begin(
                com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION);
        screen.addVertex(-1.0F, -1.0F, 0.0F);
        screen.addVertex(1.0F, -1.0F, 0.0F);
        screen.addVertex(1.0F, 1.0F, 0.0F);
        screen.addVertex(-1.0F, 1.0F, 0.0F);
        com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(screen.buildOrThrow());

        com.mojang.blaze3d.systems.RenderSystem.colorMask(true, true, true, true);
        com.mojang.blaze3d.systems.RenderSystem.enableCull();
        com.mojang.blaze3d.systems.RenderSystem.depthMask(true);
        com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
    }
    *///?}
}
