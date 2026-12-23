package me.gv0id.arbalests.client.render;

//? if >=1.21.6 && <1.21.11 {
/*import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.ScissorState;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import me.gv0id.arbalests.Arbalests;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.TheEndPortalRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector4f;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.function.Function;
*///?} else if >=1.21.5 && <1.21.6 {
/*import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import me.gv0id.arbalests.Arbalests;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.TheEndPortalRenderer;
import net.minecraft.resources.ResourceLocation;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.function.Function;
*///?} else if >=1.21.2 && <1.21.5 {
import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.mixin.client.ShaderProgramKeysMixin;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.ShaderDefines;
import net.minecraft.client.renderer.ShaderProgram;
import net.minecraft.client.renderer.blockentity.TheEndPortalRenderer;
import net.minecraft.resources.ResourceLocation;
import java.util.function.Function;

import static net.minecraft.client.renderer.RenderStateShard.*;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
//?}

/// Custom end-portal style render type used by the "cosmic" particles: the particle texture's black pixels show a moving
/// starfield (shaders/core/rendertype_end_cutout).
public class RenderLayer {
    //? if >=1.21.6 && <1.21.11 {
    /*public static final ResourceLocation STARS = Arbalests.identifierOf("textures/particle/white_stars.png");

    // From 1.21.6 shaders read uniform blocks: the transforms, the projection and the globals (GameTime)
    public static final RenderPipeline END_CUTOUT_PIPELINE = RenderPipeline.builder()
            .withLocation(Arbalests.identifierOf("pipeline/end_cutout"))
            .withVertexShader(Arbalests.identifierOf("core/end_cutout"))
            .withFragmentShader(Arbalests.identifierOf("core/end_cutout"))
            .withSampler("Sampler0")
            .withSampler("Sampler1")
            .withSampler("Sampler2")
            .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
            .withUniform("Projection", UniformType.UNIFORM_BUFFER)
            .withUniform("Globals", UniformType.UNIFORM_BUFFER)
            .withShaderDefine("PORTAL_LAYERS", 15)
            .withBlend(BlendFunction.TRANSLUCENT)
            .withVertexFormat(DefaultVertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS)
            .build();

    public static final Function<ResourceLocation, RenderType> END_CUTOUT = Util.memoize(PipelineType::endCutout);

    /// Translucent, lit by the lightmap, one sided: what RenderType.translucentParticle was up to 1.21.8.
    public static final Function<ResourceLocation, RenderType> TRANSLUCENT = Util.memoize(PipelineType::translucent);

    /// RenderType's factory for pipeline types isn't public, so this is a type of its own: the same drawing as
    /// vanilla's composite types, into the particles target, with the given textures bound to Sampler0 and on.
    private static final class PipelineType extends RenderType {
        private final RenderPipeline renderPipeline;

        static RenderType endCutout(ResourceLocation texture) {
            return new PipelineType("arbalests_end_cutout", END_CUTOUT_PIPELINE,
                    MultiTextureStateShard.builder()
                            .add(texture, false)
                            .add(TheEndPortalRenderer.END_SKY_LOCATION, false)
                            .add(STARS, false)
                            .build(),
                    false);
        }

        static RenderType translucent(ResourceLocation texture) {
            return new PipelineType("arbalests_translucent", RenderPipelines.TRANSLUCENT_PARTICLE,
                    MultiTextureStateShard.builder().add(texture, false).build(), true);
        }

        PipelineType(String name, RenderPipeline pipeline, MultiTextureStateShard textures, boolean lightmap) {
            super(name, 1536, false, true,
                    () -> {
                        textures.setupRenderState();
                        if (lightmap) LIGHTMAP.setupRenderState();
                    },
                    () -> {
                        textures.clearRenderState();
                        if (lightmap) LIGHTMAP.clearRenderState();
                    });
            this.renderPipeline = pipeline;
        }

        @Override
        public VertexFormat format() {
            return this.renderPipeline.getVertexFormat();
        }

        @Override
        public VertexFormat.Mode mode() {
            return this.renderPipeline.getVertexFormatMode();
        }

        public RenderPipeline getRenderPipeline() {
            return this.renderPipeline;
        }

        public RenderPipeline pipeline() {
            return this.renderPipeline;
        }

        @Override
        public void draw(MeshData mesh) {
            this.setupRenderState();
            GpuBufferSlice transforms = RenderSystem.getDynamicUniforms().writeTransform(
                    RenderSystem.getModelViewMatrix(), new Vector4f(1.0F, 1.0F, 1.0F, 1.0F),
                    new org.joml.Vector3f(), RenderSystem.getTextureMatrix(), RenderSystem.getShaderLineWidth());
            try (mesh) {
                GpuBuffer vertices = this.renderPipeline.getVertexFormat().uploadImmediateVertexBuffer(mesh.vertexBuffer());
                RenderSystem.AutoStorageIndexBuffer indexBuffer = RenderSystem.getSequentialBuffer(mesh.drawState().mode());
                GpuBuffer indices = indexBuffer.getBuffer(mesh.drawState().indexCount());
                // The particles target (only separate with Fabulous graphics), else the main one
                RenderTarget target = net.minecraft.client.Minecraft.getInstance().levelRenderer.getParticlesTarget();
                if (target == null) target = net.minecraft.client.Minecraft.getInstance().getMainRenderTarget();
                GpuTextureView color = RenderSystem.outputColorTextureOverride != null ? RenderSystem.outputColorTextureOverride : target.getColorTextureView();
                GpuTextureView depth = target.useDepth
                        ? (RenderSystem.outputDepthTextureOverride != null ? RenderSystem.outputDepthTextureOverride : target.getDepthTextureView())
                        : null;
                try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder()
                        .createRenderPass(() -> "Arbalests " + this.getName(), color, OptionalInt.empty(), depth, OptionalDouble.empty())) {
                    pass.setPipeline(this.renderPipeline);
                    ScissorState scissor = RenderSystem.getScissorStateForRenderTypeDraws();
                    if (scissor.enabled()) pass.enableScissor(scissor.x(), scissor.y(), scissor.width(), scissor.height());
                    RenderSystem.bindDefaultUniforms(pass);
                    pass.setUniform("DynamicTransforms", transforms);
                    pass.setVertexBuffer(0, vertices);
                    for (int i = 0; i < 12; i++) {
                        GpuTextureView texture = RenderSystem.getShaderTexture(i);
                        if (texture != null) pass.bindSampler("Sampler" + i, texture);
                    }
                    pass.setIndexBuffer(indices, indexBuffer.type());
                    pass.drawIndexed(0, 0, mesh.drawState().indexCount(), 1);
                }
            }
            this.clearRenderState();
        }
    }
    *///?} else if >=1.21.5 && <1.21.6 {
    /*public static final ResourceLocation STARS = Arbalests.identifierOf("textures/particle/white_stars.png");

    // 1.21.5 draws with render pipelines; vanilla's end portal is one too, with the same uniforms
    public static final RenderPipeline END_CUTOUT_PIPELINE = RenderPipeline.builder()
            .withLocation(Arbalests.identifierOf("pipeline/end_cutout"))
            .withVertexShader(Arbalests.identifierOf("core/rendertype_end_cutout"))
            .withFragmentShader(Arbalests.identifierOf("core/rendertype_end_cutout"))
            .withSampler("Sampler0")
            .withSampler("Sampler1")
            .withSampler("Sampler2")
            .withUniform("ModelViewMat", UniformType.MATRIX4X4)
            .withUniform("ProjMat", UniformType.MATRIX4X4)
            .withUniform("TextureMat", UniformType.MATRIX4X4)
            .withUniform("GameTime", UniformType.FLOAT)
            .withShaderDefine("PORTAL_LAYERS", 15)
            .withBlend(BlendFunction.TRANSLUCENT)
            .withVertexFormat(DefaultVertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS)
            .build();

    public static final Function<ResourceLocation, RenderType> END_CUTOUT = Util.memoize(EndCutout::new);

    /// RenderType's factory for pipeline types is private, so this is its own type: the same drawing as vanilla's
    /// composite types, with the particle texture, the end sky and the stars bound to Sampler0-2.
    private static final class EndCutout extends RenderType {
        EndCutout(ResourceLocation texture) {
            this(MultiTextureStateShard.builder()
                    .add(texture, false, false)
                    .add(TheEndPortalRenderer.END_SKY_LOCATION, false, false)
                    .add(STARS, false, false)
                    .build());
        }

        private EndCutout(MultiTextureStateShard textures) {
            super("arbalests_end_cutout", 1536, false, false, textures::setupRenderState, textures::clearRenderState);
        }

        @Override
        public RenderPipeline getRenderPipeline() {
            return END_CUTOUT_PIPELINE;
        }

        @Override
        public VertexFormat format() {
            return END_CUTOUT_PIPELINE.getVertexFormat();
        }

        @Override
        public VertexFormat.Mode mode() {
            return END_CUTOUT_PIPELINE.getVertexFormatMode();
        }

        @Override
        public RenderTarget getRenderTarget() {
            return PARTICLES_TARGET.getRenderTarget();
        }

        @Override
        public void draw(MeshData mesh) {
            this.setupRenderState();
            try (mesh) {
                GpuBuffer vertices = END_CUTOUT_PIPELINE.getVertexFormat().uploadImmediateVertexBuffer(mesh.vertexBuffer());
                RenderSystem.AutoStorageIndexBuffer indexBuffer = RenderSystem.getSequentialBuffer(mesh.drawState().mode());
                GpuBuffer indices = indexBuffer.getBuffer(mesh.drawState().indexCount());
                RenderTarget target = this.getRenderTarget();
                try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                        target.getColorTexture(), OptionalInt.empty(), target.useDepth ? target.getDepthTexture() : null, OptionalDouble.empty())) {
                    pass.setPipeline(END_CUTOUT_PIPELINE);
                    pass.setVertexBuffer(0, vertices);
                    for (int i = 0; i < 3; i++) {
                        GpuTexture texture = RenderSystem.getShaderTexture(i);
                        if (texture != null) pass.bindSampler("Sampler" + i, texture);
                    }
                    pass.setIndexBuffer(indices, indexBuffer.type());
                    pass.drawIndexed(0, mesh.drawState().indexCount());
                }
            }
            this.clearRenderState();
        }
    }
    *///?} else if >=1.21.2 && <1.21.5 {
    public static final ResourceLocation STARS = Arbalests.identifierOf("textures/particle/white_stars.png");

    public static final ShaderProgram END_CUTOUT_KEY =
            new ShaderProgram(
                    Arbalests.identifierOf("core/" + "rendertype_end_cutout"), DefaultVertexFormat.POSITION_TEX, ShaderDefines.builder().define("PORTAL_LAYERS", "15").build()
            );
    public static final RenderStateShard.ShaderStateShard END_CUTOUT_PROGRAM = new RenderStateShard.ShaderStateShard(END_CUTOUT_KEY);


    public static final Function<ResourceLocation, net.minecraft.client.renderer.RenderType> END_CUTOUT = Util.memoize(
            (texture) ->
                    net.minecraft.client.renderer.RenderType.create(
                            "end_portal",
                            DefaultVertexFormat.POSITION_TEX,
                            VertexFormat.Mode.QUADS,
                            1536,
                            false,
                            false,
                            net.minecraft.client.renderer.RenderType.CompositeState.builder()
                                    .setShaderState(END_CUTOUT_PROGRAM)
                                    .setTextureState(
                                            RenderStateShard.MultiTextureStateShard.builder()
                                                    .add(texture, false, false)
                                                    .add(TheEndPortalRenderer.END_SKY_LOCATION, false, false)
                                                    .add(STARS, false, false)
                                                    .build()
                                    )
                                    .setTexturingState(DEFAULT_TEXTURING)
                                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                                    .setOutputState(PARTICLES_TARGET)
                                    .setWriteMaskState(COLOR_DEPTH_WRITE)
                                    .createCompositeState(false)
                    )
    );
    //?}
    //? if >=1.21.11 && <26.1 {
    /*public static final net.minecraft.resources.ResourceLocation STARS = me.gv0id.arbalests.Arbalests.identifierOf("textures/particle/white_stars.png");

    // 1.21.11 shaders are GLSL 330 (core/end_cutout_330); the uniforms are the same blocks as from 1.21.6
    public static final com.mojang.blaze3d.pipeline.RenderPipeline END_CUTOUT_PIPELINE = com.mojang.blaze3d.pipeline.RenderPipeline.builder()
            .withLocation(me.gv0id.arbalests.Arbalests.identifierOf("pipeline/end_cutout"))
            .withVertexShader(me.gv0id.arbalests.Arbalests.identifierOf("core/end_cutout_330"))
            .withFragmentShader(me.gv0id.arbalests.Arbalests.identifierOf("core/end_cutout_330"))
            .withSampler("Sampler0")
            .withSampler("Sampler1")
            .withSampler("Sampler2")
            .withUniform("DynamicTransforms", com.mojang.blaze3d.shaders.UniformType.UNIFORM_BUFFER)
            .withUniform("Projection", com.mojang.blaze3d.shaders.UniformType.UNIFORM_BUFFER)
            .withUniform("Globals", com.mojang.blaze3d.shaders.UniformType.UNIFORM_BUFFER)
            .withShaderDefine("PORTAL_LAYERS", 15)
            .withBlend(com.mojang.blaze3d.pipeline.BlendFunction.TRANSLUCENT)
            .withVertexFormat(com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX, com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS)
            .build();

    /// The particle texture, the end sky and the stars on Sampler0-2.
    public static final java.util.function.Function<net.minecraft.resources.ResourceLocation, net.minecraft.client.renderer.rendertype.RenderType> END_CUTOUT = net.minecraft.util.Util.memoize(
            texture -> me.gv0id.arbalests.mixin.client.RenderTypeInvoker.arbalests$create("arbalests_end_cutout",
                    net.minecraft.client.renderer.rendertype.RenderSetup.builder(END_CUTOUT_PIPELINE)
                            .withTexture("Sampler0", texture)
                            .withTexture("Sampler1", net.minecraft.client.renderer.blockentity.AbstractEndPortalRenderer.END_SKY_LOCATION)
                            .withTexture("Sampler2", STARS)
                            .sortOnUpload()
                            .createRenderSetup()));
    *///?}
    //? if >=26.1 && <26.2 {
    /*public static final net.minecraft.resources.ResourceLocation STARS = me.gv0id.arbalests.Arbalests.identifierOf("textures/particle/white_stars.png");

    // 26.1 as 1.21.11, with the blend in a colour target state; shaders are GLSL 330 (core/end_cutout_330); the uniforms are the same blocks as from 1.21.6
    public static final com.mojang.blaze3d.pipeline.RenderPipeline END_CUTOUT_PIPELINE = com.mojang.blaze3d.pipeline.RenderPipeline.builder()
            .withLocation(me.gv0id.arbalests.Arbalests.identifierOf("pipeline/end_cutout"))
            .withVertexShader(me.gv0id.arbalests.Arbalests.identifierOf("core/end_cutout_330"))
            .withFragmentShader(me.gv0id.arbalests.Arbalests.identifierOf("core/end_cutout_330"))
            .withSampler("Sampler0")
            .withSampler("Sampler1")
            .withSampler("Sampler2")
            .withUniform("DynamicTransforms", com.mojang.blaze3d.shaders.UniformType.UNIFORM_BUFFER)
            .withUniform("Projection", com.mojang.blaze3d.shaders.UniformType.UNIFORM_BUFFER)
            .withUniform("Globals", com.mojang.blaze3d.shaders.UniformType.UNIFORM_BUFFER)
            .withShaderDefine("PORTAL_LAYERS", 15)
            .withColorTargetState(new com.mojang.blaze3d.pipeline.ColorTargetState(com.mojang.blaze3d.pipeline.BlendFunction.TRANSLUCENT))
            .withVertexFormat(com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX, com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS)
            .build();

    /// The particle texture, the end sky and the stars on Sampler0-2.
    public static final java.util.function.Function<net.minecraft.resources.ResourceLocation, net.minecraft.client.renderer.rendertype.RenderType> END_CUTOUT = net.minecraft.util.Util.memoize(
            texture -> me.gv0id.arbalests.mixin.client.RenderTypeInvoker.arbalests$create("arbalests_end_cutout",
                    net.minecraft.client.renderer.rendertype.RenderSetup.builder(END_CUTOUT_PIPELINE)
                            .withTexture("Sampler0", texture)
                            .withTexture("Sampler1", net.minecraft.client.renderer.blockentity.AbstractEndPortalRenderer.END_SKY_LOCATION)
                            .withTexture("Sampler2", STARS)
                            .sortOnUpload()
                            .createRenderSetup()));
    *///?}
    //? if >=26.2 && <26.3 {
    /*public static final net.minecraft.resources.ResourceLocation STARS = me.gv0id.arbalests.Arbalests.identifierOf("textures/particle/white_stars.png");

    // 26.2: samplers and uniforms in a bind group layout, vertex binding and topology apart; shaders are GLSL 330 (core/end_cutout_330); the uniforms are the same blocks as from 1.21.6
    public static final com.mojang.blaze3d.pipeline.RenderPipeline END_CUTOUT_PIPELINE = com.mojang.blaze3d.pipeline.RenderPipeline.builder()
            .withLocation(me.gv0id.arbalests.Arbalests.identifierOf("pipeline/end_cutout"))
            .withVertexShader(me.gv0id.arbalests.Arbalests.identifierOf("core/end_cutout_330"))
            .withFragmentShader(me.gv0id.arbalests.Arbalests.identifierOf("core/end_cutout_330"))
            .withBindGroupLayout(com.mojang.blaze3d.pipeline.BindGroupLayout.builder()
                    .withSampler("Sampler0")
                    .withSampler("Sampler1")
                    .withSampler("Sampler2")
                    .withUniform("DynamicTransforms", com.mojang.blaze3d.shaders.UniformType.UNIFORM_BUFFER)
                    .withUniform("Projection", com.mojang.blaze3d.shaders.UniformType.UNIFORM_BUFFER)
                    .withUniform("Globals", com.mojang.blaze3d.shaders.UniformType.UNIFORM_BUFFER)
                    .build())
            .withShaderDefine("PORTAL_LAYERS", 15)
            .withColorTargetState(new com.mojang.blaze3d.pipeline.ColorTargetState(com.mojang.blaze3d.pipeline.BlendFunction.TRANSLUCENT))
            .withVertexBinding(0, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX)
            .withPrimitiveTopology(com.mojang.blaze3d.PrimitiveTopology.QUADS)
            .withDepthStencilState(com.mojang.blaze3d.pipeline.DepthStencilState.DEFAULT)
            .build();

    /// The particle texture, the end sky and the stars on Sampler0-2.
    public static final java.util.function.Function<net.minecraft.resources.ResourceLocation, net.minecraft.client.renderer.rendertype.RenderType> END_CUTOUT = net.minecraft.util.Util.memoize(
            texture -> me.gv0id.arbalests.mixin.client.RenderTypeInvoker.arbalests$create("arbalests_end_cutout",
                    net.minecraft.client.renderer.rendertype.RenderSetup.builder(END_CUTOUT_PIPELINE)
                            .withTexture("Sampler0", texture)
                            .withTexture("Sampler1", net.minecraft.client.renderer.blockentity.AbstractEndPortalRenderer.END_SKY_LOCATION)
                            .withTexture("Sampler2", STARS)
                            .sortOnUpload()
                            .createRenderSetup()));
    *///?}
    //? if >=26.3 && <26.4 {
    /*public static final net.minecraft.resources.ResourceLocation STARS = me.gv0id.arbalests.Arbalests.identifierOf("textures/particle/white_stars.png");

    // 26.3 on: the uniform blocks and samplers are vanilla's bind group layouts, and the shaders GLSL with #include
    // and explicit locations (core/end_cutout_26)
    public static final com.mojang.renderpearl.api.pipeline.RenderPipeline END_CUTOUT_PIPELINE = com.mojang.renderpearl.api.pipeline.RenderPipeline.builder()
            .withLocation(me.gv0id.arbalests.Arbalests.identifierOf("pipeline/end_cutout"))
            .withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.GLOBALS)
            .withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.SAMPLER0_SAMPLER1_SAMPLER2)
            .withVertexShader(me.gv0id.arbalests.Arbalests.identifierOf("core/end_cutout_26"))
            .withFragmentShader(me.gv0id.arbalests.Arbalests.identifierOf("core/end_cutout_26"))
            .withShaderDefine("PORTAL_LAYERS", 15)
            .withColorTargetState(new com.mojang.renderpearl.api.pipeline.ColorTargetState(com.mojang.renderpearl.api.pipeline.BlendFunction.TRANSLUCENT))
            .withVertexBinding(0, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX)
            .withPrimitiveTopology(com.mojang.renderpearl.api.pipeline.PrimitiveTopology.QUADS)
            .withDepthStencilState(com.mojang.renderpearl.api.pipeline.DepthStencilState.DEFAULT)
            .build();

    /// The particle texture, the end sky and the stars on Sampler0-2 (drawn outside the order independent transparency).
    public static final java.util.function.Function<net.minecraft.resources.ResourceLocation, net.minecraft.client.renderer.rendertype.RenderType> END_CUTOUT = net.minecraft.util.Util.memoize(
            texture -> me.gv0id.arbalests.mixin.client.RenderTypeInvoker.arbalests$create("arbalests_end_cutout",
                    net.minecraft.client.renderer.rendertype.RenderSetup.builder(END_CUTOUT_PIPELINE)
                            .withTexture("Sampler0", texture)
                            .withTexture("Sampler1", net.minecraft.client.renderer.blockentity.AbstractEndPortalRenderer.END_SKY_LOCATION)
                            .withTexture("Sampler2", STARS)
                            .sortOnUpload()
                            .createRenderSetup()));
    *///?}
    //? if >=26.4 {
    /*public static final net.minecraft.resources.ResourceLocation STARS = me.gv0id.arbalests.Arbalests.identifierOf("textures/particle/white_stars.png");

    // 26.4 on (pipelines back in blaze3d, OIT aware render setups): the uniform blocks and samplers are vanilla's bind group layouts, and the shaders GLSL with #include
    // and explicit locations (core/end_cutout_26)
    public static final com.mojang.blaze3d.pipeline.RenderPipeline END_CUTOUT_PIPELINE = com.mojang.blaze3d.pipeline.RenderPipeline.builder()
            .withLocation(me.gv0id.arbalests.Arbalests.identifierOf("pipeline/end_cutout"))
            .withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.GLOBALS)
            .withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withBindGroupLayout(net.minecraft.client.renderer.BindGroupLayouts.SAMPLER0_SAMPLER1_SAMPLER2)
            .withVertexShader(me.gv0id.arbalests.Arbalests.identifierOf("core/end_cutout_26"))
            .withFragmentShader(me.gv0id.arbalests.Arbalests.identifierOf("core/end_cutout_26"))
            .withShaderDefine("PORTAL_LAYERS", 15)
            .withColorTargetState(new com.mojang.renderpearl.api.pipeline.ColorTargetState(com.mojang.renderpearl.api.pipeline.BlendFunction.TRANSLUCENT))
            .withVertexBinding(0, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX)
            .withPrimitiveTopology(com.mojang.renderpearl.api.pipeline.PrimitiveTopology.QUADS)
            .withDepthStencilState(com.mojang.renderpearl.api.pipeline.DepthStencilState.DEFAULT)
            .build();

    /// The particle texture, the end sky and the stars on Sampler0-2 (drawn outside the order independent transparency).
    public static final java.util.function.Function<net.minecraft.resources.ResourceLocation, net.minecraft.client.renderer.rendertype.RenderType> END_CUTOUT = net.minecraft.util.Util.memoize(
            texture -> me.gv0id.arbalests.mixin.client.RenderTypeInvoker.arbalests$create("arbalests_end_cutout",
                    net.minecraft.client.renderer.rendertype.RenderSetup.nonOitBuilder(END_CUTOUT_PIPELINE)
                            .withTexture("Sampler0", texture)
                            .withTexture("Sampler1", net.minecraft.client.renderer.blockentity.AbstractEndPortalRenderer.END_SKY_LOCATION)
                            .withTexture("Sampler2", STARS)
                            .sortOnUpload()
                            .createRenderSetup()));
    *///?}
    //? if <1.21.2 {
    /*public static final net.minecraft.resources.ResourceLocation STARS = me.gv0id.arbalests.Arbalests.identifierOf("textures/particle/white_stars.png");
    public static final net.minecraft.resources.ResourceLocation END_CUTOUT_SHADER_ID = me.gv0id.arbalests.Arbalests.identifierOf("rendertype_end_cutout_legacy");

    /// The cosmic shader, loaded by the loader's shader registration (null until then, or if it failed to load).
    public static net.minecraft.client.renderer.ShaderInstance endCutoutShader;

    /// The starfield over the world (see StarfieldPass), loaded the same way.
    public static final net.minecraft.resources.ResourceLocation STARFIELD_SHADER_ID = me.gv0id.arbalests.Arbalests.identifierOf("starfield_legacy");
    public static net.minecraft.client.renderer.ShaderInstance starfieldShader;
    /// The screen bent round a claim's circles (see ClaimBend), loaded the same way.
    public static final net.minecraft.resources.ResourceLocation CLAIM_BEND_SHADER_ID = me.gv0id.arbalests.Arbalests.identifierOf("claim_bend");
    public static net.minecraft.client.renderer.ShaderInstance claimBendShader;

    public static final java.util.function.Function<net.minecraft.resources.ResourceLocation, net.minecraft.client.renderer.RenderType> END_CUTOUT = net.minecraft.Util.memoize(
            texture -> net.minecraft.client.renderer.RenderType.create(
                    "arbalests_end_cutout",
                    com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX,
                    com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS,
                    1536,
                    false,
                    false,
                    net.minecraft.client.renderer.RenderType.CompositeState.builder()
                            .setShaderState(new net.minecraft.client.renderer.RenderStateShard.ShaderStateShard(() -> endCutoutShader))
                            .setTextureState(net.minecraft.client.renderer.RenderStateShard.MultiTextureStateShard.builder()
                                    .add(texture, false, false)
                                    .add(net.minecraft.client.renderer.blockentity.TheEndPortalRenderer.END_SKY_LOCATION, false, false)
                                    .add(STARS, false, false)
                                    .build())
                            .setTransparencyState(net.minecraft.client.renderer.RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                            .setOutputState(net.minecraft.client.renderer.RenderStateShard.PARTICLES_TARGET)
                            .setWriteMaskState(net.minecraft.client.renderer.RenderStateShard.COLOR_DEPTH_WRITE)
                            .createCompositeState(false)));
    *///?}
}
