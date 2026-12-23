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
        java.util.List<QuakingGround.Drawn> lifted = new java.util.ArrayList<>();
        for (me.gv0id.arbalests.entity.projectile.MusicDiscEntity disc : discs) lifted.addAll(QuakingGround.drawn(disc, partialTick));
        // (not those behind the camera)
        org.joml.Vector3f look = camera.getLookVector();
        lifted.removeIf(block -> (block.pos().getX() + 0.5 - eye.x) * look.x + (block.pos().getY() + 0.5 - eye.y) * look.y + (block.pos().getZ() + 0.5 - eye.z) * look.z < -2.0);
        quake(minecraft, eye, lifted);
        // All of it in one go, as one shape: where stretches of it meet they are one, edged only round the outside
        java.util.List<Band> bands = new java.util.ArrayList<>();
        for (me.gv0id.arbalests.entity.effect.CosmicSphereEntity sphere : me.gv0id.arbalests.entity.effect.CosmicSphereEntity.alive(minecraft.level)) {
            net.minecraft.world.phys.Vec3 middle = sphere.centre.subtract(eye);
            if (sphere.clearRadius(partialTick) < sphere.radius(partialTick)) bands.add(new Band(middle, sphere.clearRadius(partialTick), sphere.radius(partialTick), 1.0F, 1.0F));
            // (the far one, running out ahead of it; nothing to draw while it is out of sight, on its way or gone by)
            float far = sphere.farRadius(partialTick), half = sphere.farHalf(partialTick);
            if (far > 0.0F && half > 0.0F && sphere.farInSight(partialTick)) bands.add(new Band(middle, far - half, far + half, 1.0F, 1.0F));
        }
        for (me.gv0id.arbalests.entity.projectile.MusicDiscEntity disc : discs) {
            QuakingGround.Starfield field = QuakingGround.starfield(disc, partialTick);
            net.minecraft.world.phys.Vec3 middle = disc.getPosition(partialTick).subtract(eye);
            if (field.radius() > Math.max(0.0F, field.clear())) bands.add(new Band(middle, field.clear(), field.radius(), 1.0F, 1.0F));
            for (int k = 0; k < field.fronts().length; k++) {
                float front = field.fronts()[k], half = field.halves()[k];
                if (half > 0.0F) bands.add(new Band(middle, front - half, front + half, 1.0F, 1.0F));
            }
        }
        if (bands.isEmpty() && lifted.stream().noneMatch(block -> block.lift() * 16.0F >= 1.0F)) return;
        begin(minecraft, eye, lifted);
        draw(bands);
        end();
    }

    /// A stretch of the starfield: its middle (from the camera), from and to (blocks from it), how white its edges are.
    private record Band(net.minecraft.world.phys.Vec3 middle, float from, float to, float whiteFrom, float whiteTo) {
    }

    /// The most of them drawn (as the shader has).
    private static final int BANDS = 12;

    /// The quaking ground, each block where it is, lifted.
    private static void quake(net.minecraft.client.Minecraft minecraft, net.minecraft.world.phys.Vec3 eye, java.util.List<QuakingGround.Drawn> blocks) {
        if (blocks.isEmpty()) return;
        net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        com.mojang.blaze3d.vertex.PoseStack poseStack = new com.mojang.blaze3d.vertex.PoseStack();
        for (QuakingGround.Drawn block : blocks) {
            poseStack.pushPose();
            poseStack.translate(block.pos().getX() - eye.x, block.pos().getY() + block.lift() - eye.y, block.pos().getZ() - eye.z);
            LiftedBlock.draw(minecraft.level, block.pos(), block.state(), poseStack, buffers);
            poseStack.popPose();
        }
        // (drawn now: the starfield goes by their depth)
        buffers.endBatch();
    }

    /// How far off its place in the texture's grid each lifted block is, into the colour of the depth's copy: a pixel's
    /// share (0 to 1, red) and whole pixels (green) wherever one of them is what shows, so the shader can follow their own;
    /// and up to which of its pixels each side shows the starfield anyway (blue): low in the gap it opens above the block
    /// beside it, no more than half of what sticks out (but a pixel at least).
    private static void grid(net.minecraft.world.phys.Vec3 eye, java.util.List<QuakingGround.Drawn> lifted) {
        depth.bindWrite(false);
        com.mojang.blaze3d.systems.RenderSystem.clearColor(0.0F, 0.0F, 0.0F, 0.0F);
        com.mojang.blaze3d.systems.RenderSystem.clear(org.lwjgl.opengl.GL11.GL_COLOR_BUFFER_BIT, net.minecraft.client.Minecraft.ON_OSX);
        com.mojang.blaze3d.vertex.BufferBuilder boxes = com.mojang.blaze3d.vertex.Tesselator.getInstance().begin(
                com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR);
        java.util.Map<Long, Float> lifts = new java.util.HashMap<>();
        for (QuakingGround.Drawn block : lifted) lifts.merge(block.pos().asLong(), block.lift(), Math::max);
        net.minecraft.client.multiplayer.ClientLevel level = net.minecraft.client.Minecraft.getInstance().level;
        // (the sides in the order of the corners below)
        net.minecraft.core.Direction[] sides = {null, null, net.minecraft.core.Direction.NORTH, net.minecraft.core.Direction.SOUTH, net.minecraft.core.Direction.WEST, net.minecraft.core.Direction.EAST};
        for (QuakingGround.Drawn block : lifted) {
            if (block.lift() <= 0.0F) continue;
            double x = block.pos().getX() - eye.x, y = block.pos().getY() + block.lift() - eye.y, z = block.pos().getZ() - eye.z;
            // (just outside the block: further off, depth is told apart less finely)
            float g = 0.002F + (float) ((x * x + y * y + z * z) * 2.0E-6);
            float x0 = (float) x - g, y0 = (float) y - g, z0 = (float) z - g, x1 = (float) x + 1 + g, y1 = (float) y + 1 + g, z1 = (float) z + 1 + g;
            float share = net.minecraft.util.Mth.frac(block.lift() * 16.0F), whole = Math.min(255, (int) (block.lift() * 16.0F)) / 255.0F;
            float[][] corners = {
                    {x0, y1, z0}, {x0, y1, z1}, {x1, y1, z1}, {x1, y1, z0}, {x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1},
                    {x0, y0, z0}, {x0, y1, z0}, {x1, y1, z0}, {x1, y0, z0}, {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1},
                    {x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}, {x0, y1, z0}, {x1, y0, z0}, {x1, y1, z0}, {x1, y1, z1}, {x1, y0, z1}};
            for (int side = 0; side < 6; side++) {
                float starry = 0.0F;
                if (sides[side] != null) {
                    net.minecraft.core.BlockPos beside = block.pos().relative(sides[side]);
                    float out = (block.lift() - lifts.getOrDefault(beside.asLong(), 0.0F)) * 16.0F;
                    if (out >= 1.0F && level.getBlockState(beside).isSolidRender(level, beside)) {
                        // (none on one up more than a whole block: it is on what comes up under it)
                        starry = Math.max(0, 16 - (int) out + Math.min(QuakingGround.SIDE_PIXELS, Math.max(1, (int) out / 2))) / 255.0F;
                    }
                }
                for (int k = side * 4; k < side * 4 + 4; k++) boxes.addVertex(corners[k][0], corners[k][1], corners[k][2]).setColor(share, whole, starry, 1.0F);
            }
        }
        com.mojang.blaze3d.vertex.MeshData mesh = boxes.build();
        if (mesh == null) return;
        com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
        com.mojang.blaze3d.systems.RenderSystem.depthFunc(org.lwjgl.opengl.GL11.GL_LEQUAL);
        com.mojang.blaze3d.systems.RenderSystem.depthMask(false);
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        com.mojang.blaze3d.systems.RenderSystem.enableCull();
        com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorShader);
        com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(mesh);
    }

    private static void begin(net.minecraft.client.Minecraft minecraft, net.minecraft.world.phys.Vec3 eye, java.util.List<QuakingGround.Drawn> lifted) {
        com.mojang.blaze3d.pipeline.RenderTarget main = minecraft.getMainRenderTarget();
        // A copy of the depth: it can't be read from while it is being drawn into
        if (depth == null) depth = new com.mojang.blaze3d.pipeline.TextureTarget(main.width, main.height, true, net.minecraft.client.Minecraft.ON_OSX);
        else if (depth.width != main.width || depth.height != main.height) depth.resize(main.width, main.height, net.minecraft.client.Minecraft.ON_OSX);
        //? if neoforge {
        /^// (only copied between the same formats)
        if (main.isStencilEnabled() && !depth.isStencilEnabled()) depth.enableStencil();
        ^///?}
        depth.copyDepthFrom(main);
        grid(eye, lifted);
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
        com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(3, depth.getColorTextureId());
        org.joml.Matrix4f forward = new org.joml.Matrix4f(com.mojang.blaze3d.systems.RenderSystem.getProjectionMatrix())
                .mul(com.mojang.blaze3d.systems.RenderSystem.getModelViewMatrix());
        RenderLayer.starfieldShader.safeGetUniform("Forward").set(forward);
        RenderLayer.starfieldShader.safeGetUniform("Inverse").set(new org.joml.Matrix4f(forward).invert());
        // (where the camera is in its block)
        RenderLayer.starfieldShader.safeGetUniform("Eye").set((float) net.minecraft.util.Mth.frac(eye.x), (float) net.minecraft.util.Mth.frac(eye.y), (float) net.minecraft.util.Mth.frac(eye.z));
    }

    private static void draw(java.util.List<Band> bands) {
        net.minecraft.client.renderer.ShaderInstance shader = RenderLayer.starfieldShader;
        int count = Math.min(BANDS, bands.size());
        for (int k = 0; k < count; k++) {
            Band band = bands.get(k);
            shader.safeGetUniform("Middle[" + k + "]").set((float) band.middle().x, (float) band.middle().y, (float) band.middle().z);
            shader.safeGetUniform("Band[" + k + "]").set(Math.max(0.0F, band.from()), band.to(), band.whiteFrom(), band.whiteTo());
        }
        shader.safeGetUniform("Edges").set(me.gv0id.arbalests.client.ClientSettings.blockEdges(), me.gv0id.arbalests.client.ClientSettings.blockEdgeWidth());
        shader.safeGetUniform("Count").set((float) count);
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
