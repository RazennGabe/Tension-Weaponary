package me.gv0id.arbalests.client.render;

/// The Cosmic Disc's starfield over the world as one pass over the whole screen, straight after the terrain and before
/// anything that moves: a shader works out where each pixel is from its depth, and shows the starfield if that is within
/// the band round the disc (core/starfield_legacy). Everything in view is covered, undersides and all, for the same work
/// however far it reaches. Up to 26.1; 26.2 on, and shader packs, get it block by block (see QuakingGround and
/// CosmicSphereRenderer), as does any version it once fails on.
public final class StarfieldPass {
    private static boolean active;

    private StarfieldPass() {
    }

    /// Whether the starfield is drawn this way (as of the last frame): then nothing is to be drawn block by block, the
    /// quaking ground included (it is drawn here, under the starfield).
    public static boolean active() {
        return active;
    }

    //? if <26.2 {
    private static com.mojang.blaze3d.pipeline.RenderTarget depth;

    /// After the terrain, the camera's rotation in the model view matrix.
    public static void render(net.minecraft.client.Camera camera, float partialTick) {
        if (failed) return;
        try {
            all(camera, partialTick);
        } catch (RuntimeException e) {
            // (better block by block than not at all, or no game)
            me.gv0id.arbalests.Arbalests.LOGGER.error("Can't draw the starfield over the whole screen, drawing it block by block", e);
            failed = true;
            active = false;
        }
    }

    private static boolean failed;

    private static boolean runs(net.minecraft.client.Minecraft minecraft) {
        return minecraft.level != null && me.gv0id.arbalests.client.particles.CosmicParticles.useShader()
                && !me.gv0id.arbalests.client.particles.CosmicParticles.shaderPackInUse() && loaded();
    }

    /// Whether there may be any starfield to draw this frame.
    static boolean wanted() {
        net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
        if (failed || minecraft.level == null) return false;
        return (me.gv0id.arbalests.entity.effect.CosmicSphereEntity.alive(minecraft.level).iterator().hasNext() || !QuakingGround.discs(minecraft.level).isEmpty()) && runs(minecraft);
    }

    private static void all(net.minecraft.client.Camera camera, float partialTick) {
        net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
        active = runs(minecraft);
        if (!active) return;
        net.minecraft.world.phys.Vec3 eye = ClientCompat.position(camera);
        java.util.List<me.gv0id.arbalests.entity.projectile.MusicDiscEntity> discs = QuakingGround.discs(minecraft.level);
        java.util.List<QuakingGround.Drawn> lifted = new java.util.ArrayList<>();
        for (me.gv0id.arbalests.entity.projectile.MusicDiscEntity disc : discs) lifted.addAll(QuakingGround.drawn(disc, partialTick));
        // (not those behind the camera)
        //? if >=1.21.11 {
        /*org.joml.Vector3fc look = camera.forwardVector();
        *///?} else {
        org.joml.Vector3fc look = camera.getLookVector();
        //?}
        lifted.removeIf(block -> (block.pos().getX() + 0.5 - eye.x) * look.x() + (block.pos().getY() + 0.5 - eye.y) * look.y() + (block.pos().getZ() + 0.5 - eye.z) * look.z() < -2.0);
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
        // A copy of the depth: it can't be read from while it is being drawn into
        com.mojang.blaze3d.pipeline.RenderTarget main = minecraft.getMainRenderTarget();
        copy(main);
        grid(boxes(eye, lifted));
        org.joml.Matrix4f forward = new org.joml.Matrix4f(projection()).mul(com.mojang.blaze3d.systems.RenderSystem.getModelViewMatrix());
        starfield(main, forward, new org.joml.Matrix4f(forward).invert(), eye, bands);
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
        // (drawn now: the starfield goes by their depth, and their own pixels)
        TerrainPixels.again();
        try {
            buffers.endBatch();
        } finally {
            TerrainPixels.end();
        }
    }

    /// How far off its place in the texture's grid each lifted block is, into the colour of the depth's copy: a pixel's
    /// share (0 to 1, red) and whole pixels (green) wherever one of them is what shows, so the shader can follow their own;
    /// and up to which of its pixels each side shows the starfield anyway (blue): low in the gap it opens above the block
    /// beside it, no more than half of what sticks out (but a pixel at least).
    private static com.mojang.blaze3d.vertex.MeshData boxes(net.minecraft.world.phys.Vec3 eye, java.util.List<QuakingGround.Drawn> lifted) {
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
            float share = frac(block.lift() * 16.0F), whole = Math.min(255, (int) (block.lift() * 16.0F)) / 255.0F;
            float[][] corners = {
                    {x0, y1, z0}, {x0, y1, z1}, {x1, y1, z1}, {x1, y1, z0}, {x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1},
                    {x0, y0, z0}, {x0, y1, z0}, {x1, y1, z0}, {x1, y0, z0}, {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1},
                    {x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}, {x0, y1, z0}, {x1, y0, z0}, {x1, y1, z0}, {x1, y1, z1}, {x1, y0, z1}};
            for (int side = 0; side < 6; side++) {
                float starry = 0.0F;
                if (sides[side] != null) {
                    net.minecraft.core.BlockPos beside = block.pos().relative(sides[side]);
                    float out = (block.lift() - lifts.getOrDefault(beside.asLong(), 0.0F)) * 16.0F;
                    if (out >= 1.0F && solid(level, beside)) {
                        // (none on one up more than a whole block: it is on what comes up under it)
                        starry = Math.max(0, 16 - (int) out + Math.min(QuakingGround.SIDE_PIXELS, Math.max(1, (int) out / 2))) / 255.0F;
                    }
                }
                for (int k = side * 4; k < side * 4 + 4; k++) boxes.addVertex(corners[k][0], corners[k][1], corners[k][2]).setColor(share, whole, starry, 1.0F);
            }
        }
        // (null: none)
        return boxes.build();
    }

    private static float frac(double of) {
        return (float) (of - Math.floor(of));
    }

    private static boolean solid(net.minecraft.client.multiplayer.ClientLevel level, net.minecraft.core.BlockPos pos) {
        //? if >=1.21.2 {
        return level.getBlockState(pos).isSolidRender();
        //?} else {
        /*return level.getBlockState(pos).isSolidRender(level, pos);
        *///?}
    }

    /// The whole screen, flat.
    private static com.mojang.blaze3d.vertex.MeshData screen() {
        com.mojang.blaze3d.vertex.BufferBuilder screen = com.mojang.blaze3d.vertex.Tesselator.getInstance().begin(
                com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION);
        screen.addVertex(-1.0F, -1.0F, 0.0F);
        screen.addVertex(1.0F, -1.0F, 0.0F);
        screen.addVertex(1.0F, 1.0F, 0.0F);
        screen.addVertex(-1.0F, 1.0F, 0.0F);
        return screen.buildOrThrow();
    }
    //?}

    // The copy of the depth, in the same format as the depth itself (it can only be copied between the same)
    //? if neoforge && >=1.21.4 && <26.2 {
    /*private static void copy(com.mojang.blaze3d.pipeline.RenderTarget main) {
        if (depth != null && (depth.width != main.width || depth.height != main.height || depth.useStencil != main.useStencil)) {
            depth.destroyBuffers();
            depth = null;
        }
        //? if >=1.21.5 {
        /^if (depth == null) depth = new com.mojang.blaze3d.pipeline.TextureTarget("arbalests starfield", main.width, main.height, true, main.useStencil);
        ^///?} else {
        if (depth == null) depth = new com.mojang.blaze3d.pipeline.TextureTarget(main.width, main.height, true, main.useStencil);
        //?}
        depth.copyDepthFrom(main);
    }
    *///?} else if >=1.21.2 && <26.2 {
    private static void copy(com.mojang.blaze3d.pipeline.RenderTarget main) {
        if (depth != null && (depth.width != main.width || depth.height != main.height)) {
            depth.destroyBuffers();
            depth = null;
        }
        //? if >=1.21.5 {
        /*if (depth == null) depth = new com.mojang.blaze3d.pipeline.TextureTarget("arbalests starfield", main.width, main.height, true);
        *///?} else {
        if (depth == null) depth = new com.mojang.blaze3d.pipeline.TextureTarget(main.width, main.height, true);
        //?}
        depth.copyDepthFrom(main);
    }
    //?} else if <1.21.2 {
    /*private static void copy(com.mojang.blaze3d.pipeline.RenderTarget main) {
        if (depth == null) depth = new com.mojang.blaze3d.pipeline.TextureTarget(main.width, main.height, true, net.minecraft.client.Minecraft.ON_OSX);
        else if (depth.width != main.width || depth.height != main.height) depth.resize(main.width, main.height, net.minecraft.client.Minecraft.ON_OSX);
        //? if neoforge {
        /^if (main.isStencilEnabled() && !depth.isStencilEnabled()) depth.enableStencil();
        ^///?}
        depth.copyDepthFrom(main);
    }
    *///?}

    // How the world is put on the screen: from 1.21.6 on it is only in a buffer, so it is kept as the level is drawn
    //? if >=1.21.6 && <26.2 {
    /*private static final org.joml.Matrix4f PROJECTION = new org.joml.Matrix4f();

    public static void projection(org.joml.Matrix4f projection) {
        PROJECTION.set(projection);
    }

    private static org.joml.Matrix4f projection() {
        return PROJECTION;
    }
    *///?} else if <1.21.6 {
    private static org.joml.Matrix4f projection() {
        return com.mojang.blaze3d.systems.RenderSystem.getProjectionMatrix();
    }
    //?}

    // Drawing itself: OpenGL's state up to 1.21.4, pipelines from then on (with uniform blocks from 1.21.6)
    //? if <1.21.5 {
    //? if >=1.21.2 {
    private static final net.minecraft.client.renderer.ShaderProgram STARFIELD = new net.minecraft.client.renderer.ShaderProgram(
            me.gv0id.arbalests.Arbalests.identifierOf("core/starfield"), com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION, net.minecraft.client.renderer.ShaderDefines.EMPTY);
    //?}

    private static boolean loaded() {
        //? if >=1.21.2 {
        return net.minecraft.client.Minecraft.getInstance().getShaderManager().getProgram(STARFIELD) != null;
        //?} else {
        /*return RenderLayer.starfieldShader != null;
        *///?}
    }

    private static void grid(com.mojang.blaze3d.vertex.MeshData mesh) {
        depth.bindWrite(false);
        com.mojang.blaze3d.systems.RenderSystem.clearColor(0.0F, 0.0F, 0.0F, 0.0F);
        //? if >=1.21.2 {
        com.mojang.blaze3d.systems.RenderSystem.clear(org.lwjgl.opengl.GL11.GL_COLOR_BUFFER_BIT);
        //?} else {
        /*com.mojang.blaze3d.systems.RenderSystem.clear(org.lwjgl.opengl.GL11.GL_COLOR_BUFFER_BIT, net.minecraft.client.Minecraft.ON_OSX);
        *///?}
        if (mesh == null) return;
        com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
        com.mojang.blaze3d.systems.RenderSystem.depthFunc(org.lwjgl.opengl.GL11.GL_LEQUAL);
        com.mojang.blaze3d.systems.RenderSystem.depthMask(false);
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        com.mojang.blaze3d.systems.RenderSystem.enableCull();
        //? if >=1.21.2 {
        com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.CoreShaders.POSITION_COLOR);
        //?} else {
        /*com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorShader);
        *///?}
        com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(mesh);
    }

    private static void starfield(com.mojang.blaze3d.pipeline.RenderTarget main, org.joml.Matrix4f forward, org.joml.Matrix4f inverse, net.minecraft.world.phys.Vec3 eye, java.util.List<Band> bands) {
        main.bindWrite(false);
        com.mojang.blaze3d.systems.RenderSystem.disableDepthTest();
        com.mojang.blaze3d.systems.RenderSystem.depthMask(false);
        com.mojang.blaze3d.systems.RenderSystem.disableCull();
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.blendFuncSeparate(
                com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ZERO, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
        //? if >=1.21.2 {
        net.minecraft.client.renderer.CompiledShaderProgram shader = com.mojang.blaze3d.systems.RenderSystem.setShader(STARFIELD);
        //?} else {
        /*net.minecraft.client.renderer.ShaderInstance shader = RenderLayer.starfieldShader;
        com.mojang.blaze3d.systems.RenderSystem.setShader(() -> RenderLayer.starfieldShader);
        *///?}
        com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(0, depth.getDepthTextureId());
        com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(1, net.minecraft.client.renderer.blockentity.TheEndPortalRenderer.END_SKY_LOCATION);
        com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(2, RenderLayer.STARS);
        com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(3, depth.getColorTextureId());
        TerrainPixels.sample(4, net.minecraft.client.renderer.blockentity.TheEndPortalRenderer.END_SKY_LOCATION);
        shader.safeGetUniform("Forward").set(forward);
        shader.safeGetUniform("Inverse").set(inverse);
        // (where the camera is in its block)
        shader.safeGetUniform("Eye").set(frac(eye.x), frac(eye.y), frac(eye.z));
        int count = Math.min(BANDS, bands.size());
        for (int k = 0; k < count; k++) {
            Band band = bands.get(k);
            shader.safeGetUniform("Middle[" + k + "]").set((float) band.middle().x, (float) band.middle().y, (float) band.middle().z);
            shader.safeGetUniform("Band[" + k + "]").set(Math.max(0.0F, band.from()), band.to(), band.whiteFrom(), band.whiteTo());
        }
        shader.safeGetUniform("Edges").set(me.gv0id.arbalests.client.ClientSettings.blockEdges(), me.gv0id.arbalests.client.ClientSettings.blockEdgeWidth());
        shader.safeGetUniform("Count").set((float) count);
        com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(screen());

        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        com.mojang.blaze3d.systems.RenderSystem.enableCull();
        com.mojang.blaze3d.systems.RenderSystem.depthMask(true);
        com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
    }
    //?} else if <26.2 {
    /*private static com.mojang.blaze3d.pipeline.RenderPipeline.Builder pipeline(String name) {
        return com.mojang.blaze3d.pipeline.RenderPipeline.builder()
                .withLocation(me.gv0id.arbalests.Arbalests.identifierOf("pipeline/" + name))
                //? if >=26.1 {
                /^.withDepthStencilState(new com.mojang.blaze3d.pipeline.DepthStencilState(com.mojang.blaze3d.platform.CompareOp.LESS_THAN_OR_EQUAL, false));
                ^///?} else {
                .withDepthWrite(false);
                //?}
    }

    private static com.mojang.blaze3d.pipeline.RenderPipeline.Builder over(com.mojang.blaze3d.pipeline.RenderPipeline.Builder pipeline, String shader) {
        return pipeline.withVertexShader(me.gv0id.arbalests.Arbalests.identifierOf("core/" + shader))
                .withFragmentShader(me.gv0id.arbalests.Arbalests.identifierOf("core/" + shader))
                .withSampler("Sampler0").withSampler("Sampler1").withSampler("Sampler2").withSampler("Sampler3").withSampler("Sampler4")
                .withCull(false)
                //? if >=26.1 {
                /^.withDepthStencilState(java.util.Optional.empty())
                .withColorTargetState(new com.mojang.blaze3d.pipeline.ColorTargetState(blend()))
                ^///?} else {
                .withDepthTestFunction(com.mojang.blaze3d.platform.DepthTestFunction.NO_DEPTH_TEST)
                .withBlend(blend())
                //?}
                .withVertexFormat(com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION, com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS);
    }

    private static com.mojang.blaze3d.pipeline.BlendFunction blend() {
        return new com.mojang.blaze3d.pipeline.BlendFunction(
                com.mojang.blaze3d.platform.SourceFactor.SRC_ALPHA, com.mojang.blaze3d.platform.DestFactor.ONE_MINUS_SRC_ALPHA,
                com.mojang.blaze3d.platform.SourceFactor.ZERO, com.mojang.blaze3d.platform.DestFactor.ONE);
    }

    private static boolean loaded() {
        return com.mojang.blaze3d.systems.RenderSystem.getDevice().precompilePipeline(STARFIELD).isValid()
                && com.mojang.blaze3d.systems.RenderSystem.getDevice().precompilePipeline(GRID).isValid();
    }

    private static void draw(com.mojang.blaze3d.systems.RenderPass pass, com.mojang.blaze3d.vertex.MeshData mesh, com.mojang.blaze3d.buffers.GpuBuffer vertices) {
        com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer indexBuffer = com.mojang.blaze3d.systems.RenderSystem.getSequentialBuffer(mesh.drawState().mode());
        pass.setVertexBuffer(0, vertices);
        pass.setIndexBuffer(indexBuffer.getBuffer(mesh.drawState().indexCount()), indexBuffer.type());
        //? if >=1.21.6 {
        pass.drawIndexed(0, 0, mesh.drawState().indexCount(), 1);
        //?} else {
        /^pass.drawIndexed(0, mesh.drawState().indexCount());
        ^///?}
    }
    *///?}

    //? if >=1.21.6 && <26.2 {
    /*private static final com.mojang.blaze3d.pipeline.RenderPipeline GRID = pipeline("starfield_grid")
            .withVertexShader("core/position_color").withFragmentShader("core/position_color")
            .withUniform("DynamicTransforms", com.mojang.blaze3d.shaders.UniformType.UNIFORM_BUFFER)
            .withUniform("Projection", com.mojang.blaze3d.shaders.UniformType.UNIFORM_BUFFER)
            .withVertexFormat(com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR, com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS)
            .build();
    private static final com.mojang.blaze3d.pipeline.RenderPipeline STARFIELD =
            //? if >=1.21.11 {
            /^over(pipeline("starfield"), "starfield_330")
            ^///?} else {
            over(pipeline("starfield"), "starfield")
            //?}
            .withUniform("Globals", com.mojang.blaze3d.shaders.UniformType.UNIFORM_BUFFER)
            .withUniform("Starfield", com.mojang.blaze3d.shaders.UniformType.UNIFORM_BUFFER)
            .build();
    /// What the shader's Starfield block holds: two matrices, two vectors, and two for each band (bytes).
    private static final int BLOCK = 2 * 64 + 2 * 16 + 2 * 16 * BANDS;
    private static com.mojang.blaze3d.buffers.GpuBuffer block;

    private static void grid(com.mojang.blaze3d.vertex.MeshData mesh) {
        com.mojang.blaze3d.systems.CommandEncoder encoder = com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder();
        encoder.clearColorTexture(depth.getColorTexture(), 0);
        if (mesh == null) return;
        try (mesh) {
            //? if >=1.21.11 {
            /^com.mojang.blaze3d.buffers.GpuBufferSlice transforms = com.mojang.blaze3d.systems.RenderSystem.getDynamicUniforms().writeTransform(com.mojang.blaze3d.systems.RenderSystem.getModelViewMatrix(),
                    new org.joml.Vector4f(1.0F, 1.0F, 1.0F, 1.0F), new org.joml.Vector3f(), new org.joml.Matrix4f());
            ^///?} else {
            com.mojang.blaze3d.buffers.GpuBufferSlice transforms = com.mojang.blaze3d.systems.RenderSystem.getDynamicUniforms().writeTransform(com.mojang.blaze3d.systems.RenderSystem.getModelViewMatrix(),
                    new org.joml.Vector4f(1.0F, 1.0F, 1.0F, 1.0F), new org.joml.Vector3f(), new org.joml.Matrix4f(), 1.0F);
            //?}
            com.mojang.blaze3d.buffers.GpuBuffer vertices = GRID.getVertexFormat().uploadImmediateVertexBuffer(mesh.vertexBuffer());
            // (made as big as it needs to be before the pass, not in it)
            com.mojang.blaze3d.systems.RenderSystem.getSequentialBuffer(mesh.drawState().mode()).getBuffer(mesh.drawState().indexCount());
            try (com.mojang.blaze3d.systems.RenderPass pass = encoder.createRenderPass(() -> "Arbalests starfield grid", depth.getColorTextureView(), java.util.OptionalInt.empty(),
                    depth.getDepthTextureView(), java.util.OptionalDouble.empty())) {
                pass.setPipeline(GRID);
                com.mojang.blaze3d.systems.RenderSystem.bindDefaultUniforms(pass);
                pass.setUniform("DynamicTransforms", transforms);
                draw(pass, mesh, vertices);
            }
        }
    }

    private static void starfield(com.mojang.blaze3d.pipeline.RenderTarget main, org.joml.Matrix4f forward, org.joml.Matrix4f inverse, net.minecraft.world.phys.Vec3 eye, java.util.List<Band> bands) {
        com.mojang.blaze3d.systems.CommandEncoder encoder = com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder();
        if (block == null) block = com.mojang.blaze3d.systems.RenderSystem.getDevice().createBuffer(() -> "Arbalests starfield",
                com.mojang.blaze3d.buffers.GpuBuffer.USAGE_UNIFORM | com.mojang.blaze3d.buffers.GpuBuffer.USAGE_COPY_DST, BLOCK);
        int count = Math.min(BANDS, bands.size());
        try (org.lwjgl.system.MemoryStack stack = org.lwjgl.system.MemoryStack.stackPush()) {
            com.mojang.blaze3d.buffers.Std140Builder into = com.mojang.blaze3d.buffers.Std140Builder.onStack(stack, BLOCK)
                    .putMat4f(inverse).putMat4f(forward)
                    // (where the camera is in its block)
                    .putVec4(frac(eye.x), frac(eye.y), frac(eye.z), count)
                    .putVec4(me.gv0id.arbalests.client.ClientSettings.blockEdges(), me.gv0id.arbalests.client.ClientSettings.blockEdgeWidth(), 0.0F, 0.0F);
            for (int k = 0; k < BANDS; k++) {
                if (k < count) into.putVec4((float) bands.get(k).middle().x, (float) bands.get(k).middle().y, (float) bands.get(k).middle().z, 0.0F);
                else into.putVec4(0.0F, 0.0F, 0.0F, 0.0F);
            }
            for (int k = 0; k < BANDS; k++) {
                if (k < count) into.putVec4(Math.max(0.0F, bands.get(k).from()), bands.get(k).to(), bands.get(k).whiteFrom(), bands.get(k).whiteTo());
                else into.putVec4(0.0F, 0.0F, 0.0F, 0.0F);
            }
            encoder.writeToBuffer(block.slice(), into.get());
        }
        net.minecraft.client.renderer.texture.TextureManager textures = net.minecraft.client.Minecraft.getInstance().getTextureManager();
        //? if >=1.21.11 {
        /^net.minecraft.client.renderer.texture.AbstractTexture sky = textures.getTexture(net.minecraft.client.renderer.blockentity.AbstractEndPortalRenderer.END_SKY_LOCATION), stars = textures.getTexture(RenderLayer.STARS);
        com.mojang.blaze3d.textures.GpuSampler plain = com.mojang.blaze3d.systems.RenderSystem.getSamplerCache().getClampToEdge(com.mojang.blaze3d.textures.FilterMode.NEAREST);
        ^///?} else {
        net.minecraft.client.renderer.texture.AbstractTexture sky = textures.getTexture(net.minecraft.client.renderer.blockentity.TheEndPortalRenderer.END_SKY_LOCATION), stars = textures.getTexture(RenderLayer.STARS);
        //?}
        try (com.mojang.blaze3d.vertex.MeshData mesh = screen()) {
            com.mojang.blaze3d.buffers.GpuBuffer vertices = STARFIELD.getVertexFormat().uploadImmediateVertexBuffer(mesh.vertexBuffer());
            try (com.mojang.blaze3d.systems.RenderPass pass = encoder.createRenderPass(() -> "Arbalests starfield", main.getColorTextureView(), java.util.OptionalInt.empty())) {
                pass.setPipeline(STARFIELD);
                com.mojang.blaze3d.systems.RenderSystem.bindDefaultUniforms(pass);
                pass.setUniform("Starfield", block);
                //? if >=1.21.11 {
                /^pass.bindTexture("Sampler0", depth.getDepthTextureView(), plain);
                pass.bindTexture("Sampler1", sky.getTextureView(), sky.getSampler());
                pass.bindTexture("Sampler2", stars.getTextureView(), stars.getSampler());
                pass.bindTexture("Sampler3", depth.getColorTextureView(), plain);
                pass.bindTexture("Sampler4", TerrainPixels.sampled(sky.getTextureView()), plain);
                ^///?} else {
                pass.bindSampler("Sampler0", depth.getDepthTextureView());
                pass.bindSampler("Sampler1", sky.getTextureView());
                pass.bindSampler("Sampler2", stars.getTextureView());
                pass.bindSampler("Sampler3", depth.getColorTextureView());
                pass.bindSampler("Sampler4", TerrainPixels.sampled(sky.getTextureView()));
                //?}
                draw(pass, mesh, vertices);
            }
        }
    }
    *///?} else if >=1.21.5 && <1.21.6 {
    /*private static final com.mojang.blaze3d.pipeline.RenderPipeline GRID = pipeline("starfield_grid")
            .withVertexShader("core/position_color").withFragmentShader("core/position_color")
            .withUniform("ModelViewMat", com.mojang.blaze3d.shaders.UniformType.MATRIX4X4)
            .withUniform("ProjMat", com.mojang.blaze3d.shaders.UniformType.MATRIX4X4)
            .withUniform("ColorModulator", com.mojang.blaze3d.shaders.UniformType.VEC4)
            .withVertexFormat(com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR, com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS)
            .build();
    private static final com.mojang.blaze3d.pipeline.RenderPipeline STARFIELD = uniforms(over(pipeline("starfield"), "starfield_legacy")).build();

    private static com.mojang.blaze3d.pipeline.RenderPipeline.Builder uniforms(com.mojang.blaze3d.pipeline.RenderPipeline.Builder pipeline) {
        for (int k = 0; k < BANDS; k++) {
            pipeline.withUniform("Middle[" + k + "]", com.mojang.blaze3d.shaders.UniformType.VEC3);
            pipeline.withUniform("Band[" + k + "]", com.mojang.blaze3d.shaders.UniformType.VEC4);
        }
        return pipeline.withUniform("Inverse", com.mojang.blaze3d.shaders.UniformType.MATRIX4X4)
                .withUniform("Forward", com.mojang.blaze3d.shaders.UniformType.MATRIX4X4)
                .withUniform("Eye", com.mojang.blaze3d.shaders.UniformType.VEC3)
                .withUniform("Edges", com.mojang.blaze3d.shaders.UniformType.VEC2)
                .withUniform("Count", com.mojang.blaze3d.shaders.UniformType.FLOAT)
                .withUniform("GameTime", com.mojang.blaze3d.shaders.UniformType.FLOAT);
    }

    private static void grid(com.mojang.blaze3d.vertex.MeshData mesh) {
        com.mojang.blaze3d.systems.CommandEncoder encoder = com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder();
        encoder.clearColorTexture(depth.getColorTexture(), 0);
        if (mesh == null) return;
        try (mesh) {
            com.mojang.blaze3d.buffers.GpuBuffer vertices = GRID.getVertexFormat().uploadImmediateVertexBuffer(mesh.vertexBuffer());
            com.mojang.blaze3d.systems.RenderSystem.getSequentialBuffer(mesh.drawState().mode()).getBuffer(mesh.drawState().indexCount());
            try (com.mojang.blaze3d.systems.RenderPass pass = encoder.createRenderPass(depth.getColorTexture(), java.util.OptionalInt.empty(), depth.getDepthTexture(), java.util.OptionalDouble.empty())) {
                pass.setPipeline(GRID);
                draw(pass, mesh, vertices);
            }
        }
    }

    private static void starfield(com.mojang.blaze3d.pipeline.RenderTarget main, org.joml.Matrix4f forward, org.joml.Matrix4f inverse, net.minecraft.world.phys.Vec3 eye, java.util.List<Band> bands) {
        net.minecraft.client.renderer.texture.TextureManager textures = net.minecraft.client.Minecraft.getInstance().getTextureManager();
        try (com.mojang.blaze3d.vertex.MeshData mesh = screen()) {
            com.mojang.blaze3d.buffers.GpuBuffer vertices = STARFIELD.getVertexFormat().uploadImmediateVertexBuffer(mesh.vertexBuffer());
            try (com.mojang.blaze3d.systems.RenderPass pass = com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder().createRenderPass(main.getColorTexture(), java.util.OptionalInt.empty())) {
                pass.setPipeline(STARFIELD);
                pass.setUniform("Forward", forward);
                pass.setUniform("Inverse", inverse);
                // (where the camera is in its block)
                pass.setUniform("Eye", frac(eye.x), frac(eye.y), frac(eye.z));
                int count = Math.min(BANDS, bands.size());
                for (int k = 0; k < BANDS; k++) {
                    Band band = k < count ? bands.get(k) : new Band(net.minecraft.world.phys.Vec3.ZERO, 0.0F, 0.0F, 0.0F, 0.0F);
                    pass.setUniform("Middle[" + k + "]", (float) band.middle().x, (float) band.middle().y, (float) band.middle().z);
                    pass.setUniform("Band[" + k + "]", Math.max(0.0F, band.from()), band.to(), band.whiteFrom(), band.whiteTo());
                }
                pass.setUniform("Edges", (float) me.gv0id.arbalests.client.ClientSettings.blockEdges(), (float) me.gv0id.arbalests.client.ClientSettings.blockEdgeWidth());
                pass.setUniform("Count", (float) count);
                pass.bindSampler("Sampler0", depth.getDepthTexture());
                pass.bindSampler("Sampler1", textures.getTexture(net.minecraft.client.renderer.blockentity.TheEndPortalRenderer.END_SKY_LOCATION).getTexture());
                pass.bindSampler("Sampler2", textures.getTexture(RenderLayer.STARS).getTexture());
                pass.bindSampler("Sampler3", depth.getColorTexture());
                pass.bindSampler("Sampler4", TerrainPixels.sampled(textures.getTexture(net.minecraft.client.renderer.blockentity.TheEndPortalRenderer.END_SKY_LOCATION).getTexture()));
                draw(pass, mesh, vertices);
            }
        }
    }
    *///?}
}
