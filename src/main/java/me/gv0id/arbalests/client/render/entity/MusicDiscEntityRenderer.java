package me.gv0id.arbalests.client.render.entity;

import me.gv0id.arbalests.client.render.ClientCompat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.client.particles.HighlightParticle;
import me.gv0id.arbalests.client.render.entity.model.HighlightModels;
import me.gv0id.arbalests.client.render.entity.state.MusicDiscEntityState;
import me.gv0id.arbalests.entity.projectile.MusicDiscEntity;
import net.minecraft.client.Camera;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.LocalPlayer;
//? if <26.1 {
import net.minecraft.client.renderer.MultiBufferSource;
//?}
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public class MusicDiscEntityRenderer extends EntityRenderer<MusicDiscEntity,MusicDiscEntityState> {
    public static final int GLOW_FRAME_BLOCK_LIGHT = 5;
    private final ItemModelResolver itemModelManager;

    private static ResourceLocation TEXTURE = Arbalests.identifierOf("textures/entity/highlight.png");


    private final EntityRenderDispatcher renderDispatcher;
    private final ModelPart highlight;
    private final ModelPart lightCircle;

    public MusicDiscEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemModelManager = context.getItemModelResolver();
        this.renderDispatcher = context.getEntityRenderDispatcher();
        this.highlight = getHighlightTexturedModelData().bakeRoot();
        this.lightCircle = HighlightModels.getCircleTexturedModelData();
    }


    @Override
    //? if >=1.21.9 {
    /*public void submit(MusicDiscEntityState musicDiscEntityState, PoseStack matrixStack, net.minecraft.client.renderer.SubmitNodeCollector vertexConsumerProvider, net.minecraft.client.renderer.state.CameraRenderState cameraState) {
        int i = musicDiscEntityState.lightCoords;
    *///?} else {
    public void render(MusicDiscEntityState musicDiscEntityState, PoseStack matrixStack, MultiBufferSource vertexConsumerProvider, int i) {
    //?}
        //? if >=1.21.9 {
        /*super.submit(musicDiscEntityState, matrixStack, vertexConsumerProvider, cameraState);
        *///?} else {
        super.render(musicDiscEntityState, matrixStack, vertexConsumerProvider, i);
        //?}
        this.drawWetTrails(musicDiscEntityState, vertexConsumerProvider);
        if (!musicDiscEntityState.quake.isEmpty()) this.drawQuake(musicDiscEntityState, matrixStack, vertexConsumerProvider);
        matrixStack.pushPose();

        matrixStack.translate(0, MusicDiscEntity.RENDER_HEIGHT + musicDiscEntityState.floatUp, 0);

        // Turn the item's face (its Z axis) to the disc's normal; the spin below turns it within that plane
        Vec3 normal = musicDiscEntityState.normal;
        matrixStack.mulPose(new Quaternionf().rotationTo(0.0F, 0.0F, 1.0F, (float) normal.x, (float) normal.y, (float) normal.z));

        if (!musicDiscEntityState.itemRenderState.isEmpty()) {
            matrixStack.mulPose(Axis.ZP.rotationDegrees(musicDiscEntityState.rotation));
            int j = this.getLight(musicDiscEntityState.glow, 15728880, i);
            matrixStack.scale(0.5F, 0.5F, 0.5F);
            //? if <1.21.9 {
            if (musicDiscEntityState.cosmicShader) {
                // The cosmic disc through the cosmic shader: its black shows the end's starfield
                RenderType cosmicType = ClientCompat.endCutout(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS);
                MultiBufferSource base = vertexConsumerProvider;
                ClientCompat.item(type -> base.getBuffer(cosmicType), musicDiscEntityState.itemRenderState, matrixStack, j);
            } else
            //?}
            ClientCompat.item(vertexConsumerProvider, musicDiscEntityState.itemRenderState, matrixStack, j);
        }
        matrixStack.popPose();


        // The halo; gone once instability has broken it
        if (!musicDiscEntityState.onGround && !musicDiscEntityState.broken){
            Camera camera = ClientCompat.camera();
            float mod = 0.8f;
            float p = (float) Math.sin(musicDiscEntityState.ageInTicks * mod);
            p *= 0.1F;
            float m = -ClientCompat.yRot(camera);

            // White (or red, for someone else's disc), turning yellow then orange and stronger as it gets unstable
            float f = musicDiscEntityState.instability;
            int tint = MusicDiscEntity.instabilityColour(f);
            float tr = ((tint >> 16) & 0xFF) / 255F, tg = ((tint >> 8) & 0xFF) / 255F, tb = (tint & 0xFF) / 255F;
            int col;
            if (musicDiscEntityState.cosmicDisc) {
                // A Cosmic Disc: no halo to wear down, just a soft green shadow
                col = ARGB.colorFromFloat(0.45F, 0.12F, 0.55F, 0.36F);
                f = 0.0F;
            }
            else if (musicDiscEntityState.special) {
                // A special disc: a rainbow halo, running round the colours
                int rgb = java.awt.Color.HSBtoRGB(musicDiscEntityState.ageInTicks * 0.05F, 0.7F, 1.0F);
                col = ARGB.colorFromFloat(0.6F, ((rgb >> 16) & 0xFF) / 255F, ((rgb >> 8) & 0xFF) / 255F, (rgb & 0xFF) / 255F);
            }
            else if (musicDiscEntityState.owner instanceof LocalPlayer){
                col = ARGB.colorFromFloat(0.2f + 0.3f * f, tr, tg, tb);
            }
            else {
                col = ARGB.colorFromFloat(0.6f, Mth.lerp(f, 1F, tr), Mth.lerp(f, 0.180F, tg), Mth.lerp(f, 0.180F, tb));
            }
            matrixStack.pushPose();
            matrixStack.translate(0,0.15,0);
            matrixStack.scale(1.4F , 1.4F, 1.4F);
            matrixStack.mulPose(new Quaternionf().rotationYXZ(m * (float) (Math.PI / 180.0), ClientCompat.xRot(camera) * (float) (Math.PI / 180.0), (float)Math.PI));
            // It shakes harder the closer it is to breaking
            float shake = f * f * HALO_SHAKE;
            if (shake > 0.0F) {
                float age = musicDiscEntityState.ageInTicks;
                matrixStack.translate(Mth.sin(age * 13.7F) * shake, Mth.sin(age * 17.3F + 1.9F) * shake, 0.0F);
                matrixStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(age * 11.1F + 4.2F) * shake * HALO_SHAKE_TWIST));
            }
            ClientCompat.part(vertexConsumerProvider, this.highlight, matrixStack, ClientCompat.translucent(HighlightModels.CIRCLE_HIGHLIGHT_TEXTURE), 15728880, col);
            matrixStack.popPose();
        }
    }



    /// How far the halo shakes when about to break (in its own size), and how much it twists with it (degrees per unit).
    private static final float HALO_SHAKE = 0.17F;
    private static final float HALO_SHAKE_TWIST = 20.0F;

    /// Trails in water, drawn here (before the water) rather than as particles (after it, hidden by its surface).
    //? if >=1.21.9 {
    /*private void drawWetTrails(MusicDiscEntityState state, net.minecraft.client.renderer.SubmitNodeCollector out) {
        Camera camera = ClientCompat.camera();
        for (me.gv0id.arbalests.client.particles.RibbonTrailParticle trail : state.wetTrails) {
            RenderType type = trail.isCosmic() && me.gv0id.arbalests.client.particles.CosmicParticles.useShader()
                    ? ClientCompat.endCutout(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_PARTICLES)
                    : ClientCompat.translucent(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_PARTICLES);
            out.submitCustomGeometry(new PoseStack(), type, (pose, consumer) -> trail.renderBeforeWater(consumer, camera, state.partialTick));
        }
    }
    *///?} else {
    private void drawWetTrails(MusicDiscEntityState state, MultiBufferSource buffers) {
        Camera camera = ClientCompat.camera();
        for (me.gv0id.arbalests.client.particles.RibbonTrailParticle trail : state.wetTrails) {
            RenderType type = trail.isCosmic() && me.gv0id.arbalests.client.particles.CosmicParticles.useShader()
                    ? ClientCompat.endCutout(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_PARTICLES)
                    : ClientCompat.translucent(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_PARTICLES);
            com.mojang.blaze3d.vertex.VertexConsumer consumer = buffers.getBuffer(type);
            //? if <1.21.4 {
            /*consumer = new WakeRingRenderer.EntityVertices(consumer);
            *///?}
            trail.renderBeforeWater(consumer, camera, state.partialTick);
        }
    }
    //?}

    /// The marked copy of each cosmic disc's stack (see CopperDiscCosmicProperty), kept while the stack stays the same.
    private static final java.util.Map<MusicDiscEntity, ItemStack[]> COSMIC_STACKS = new java.util.WeakHashMap<>();

    private static ItemStack cosmicStack(MusicDiscEntity disc, ItemStack stack) {
        ItemStack[] cached = COSMIC_STACKS.get(disc);
        if (cached == null || cached[0] != stack) {
            cached = new ItemStack[] {stack, me.gv0id.arbalests.client.property.bool.CopperDiscCosmicProperty.mark(stack)};
            COSMIC_STACKS.put(disc, cached);
        }
        return cached[1];
    }

    public static LayerDefinition getHighlightTexturedModelData() {
        MeshDefinition modelData = new MeshDefinition();
        PartDefinition modelPartData = modelData.getRoot();
        modelPartData.addOrReplaceChild("highlight", CubeListBuilder.create().texOffs(0, 16).addBox(-8.0F, -8.0F, 0.0F, 16.0F, 16.0F, 0.0F, new CubeDeformation(1F)), PartPose.ZERO);
        return LayerDefinition.create(modelData, 16, 16);
    }

    private int getLight(boolean glow, int glowLight, int regularLight) {
        return glow ? glowLight : regularLight;
    }




    @Override
    public Vec3 getRenderOffset(MusicDiscEntityState itemFrameEntityRenderState) {
        return Vec3.ZERO;
    }


    @Override
    public MusicDiscEntityState createRenderState() {
        return new MusicDiscEntityState();
    }

    @Override
    public void extractRenderState(MusicDiscEntity musicDiscEntity, MusicDiscEntityState musicDiscEntityState, float f) {
        super.extractRenderState(musicDiscEntity, musicDiscEntityState, f);
        musicDiscEntityState.yaw = musicDiscEntity.getYRot(f);
        musicDiscEntityState.pitch = musicDiscEntity.getXRot(f);
        musicDiscEntityState.normal = musicDiscEntity.getDiscNormal(f);
        musicDiscEntityState.direction = musicDiscEntity.getDeltaMovement().normalize();
        ItemStack itemStack = musicDiscEntity.getStack();
        // A cosmic disc draws as the cosmic disc item model
        boolean cosmic = musicDiscEntity.isCosmic() || musicDiscEntity.isCosmicDisc();
        musicDiscEntityState.cosmicDisc = musicDiscEntity.isCosmicDisc() || musicDiscEntity.isRevengeful();
        if (cosmic) itemStack = cosmicStack(musicDiscEntity, itemStack);
        musicDiscEntityState.cosmicShader = cosmic && !me.gv0id.arbalests.client.property.bool.CosmicBakedProperty.baked();
        this.itemModelManager.updateForNonLiving(musicDiscEntityState.itemRenderState, itemStack, ItemDisplayContext.FIXED, musicDiscEntity);
        musicDiscEntityState.rotation = musicDiscEntity.getSpin(f);
        musicDiscEntityState.glow = musicDiscEntity.getType() == EntityType.GLOW_ITEM_FRAME;
        musicDiscEntityState.owner = musicDiscEntity.getOwner();
        musicDiscEntityState.onGround = musicDiscEntity.ground;
        musicDiscEntityState.instability = musicDiscEntity.instabilityFraction();
        musicDiscEntityState.broken = musicDiscEntity.isUnstable();
        musicDiscEntityState.special = musicDiscEntity.isSpecial();
        musicDiscEntityState.wetTrails = me.gv0id.arbalests.client.particles.RibbonTrailParticle.wetTrails(musicDiscEntity);
        musicDiscEntityState.partialTick = f;
        musicDiscEntityState.floatUp = 0.0F;
        if (musicDiscEntity.isInert() && musicDiscEntity.isCosmicDisc()) {
            // A waiting Cosmic Disc whose owner nears floats up off the ground, bobbing, tipping up onto its edge and
            // turning round on it, quicker the nearer they are
            float near = musicDiscEntity.ownerNearness();
            float age = musicDiscEntity.tickCount + f;
            if (near > 0.0F) {
                musicDiscEntityState.floatUp = musicDiscEntity.restingFloat() + Mth.sin(age * 0.08F) * 0.1F * near;
                float tilt = MusicDiscEntity.ramp(near) * Mth.HALF_PI;
                float turn = age * (0.02F + 0.1F * near);
                musicDiscEntityState.normal = new Vec3(Mth.sin(tilt) * Mth.cos(turn), Mth.cos(tilt), Mth.sin(tilt) * Mth.sin(turn));
            }
        }
        musicDiscEntityState.quake = me.gv0id.arbalests.client.render.QuakingGround.drawn(musicDiscEntity, f);
        musicDiscEntityState.at = musicDiscEntity.getPosition(f);
        if (!musicDiscEntityState.quake.isEmpty()) {
            int[] light = new int[musicDiscEntityState.quake.size()];
            for (int k = 0; k < light.length; k++) {
                net.minecraft.core.BlockPos above = musicDiscEntityState.quake.get(k).pos().above();
                // (from 26.1 the block is lit from the level as it is drawn)
                //? if <26.1 {
                light[k] = net.minecraft.client.renderer.LevelRenderer.getLightColor(musicDiscEntity.level(), above);
                //?}
            }
            musicDiscEntityState.quakeLight = light;
        }
    }

    //? if >=26.3 {
    /*@Override
    protected net.minecraft.world.phys.AABB getBoundingBoxForCulling(MusicDiscEntity disc, float partialTick) {
        return disc.isInert() && disc.isCosmicDisc() ? disc.cullingBox() : super.getBoundingBoxForCulling(disc, partialTick);
    }
    *///?} else if >=1.21.2 {
    @Override
    protected net.minecraft.world.phys.AABB getBoundingBoxForCulling(MusicDiscEntity disc) {
        return disc.isInert() && disc.isCosmicDisc() ? disc.cullingBox() : super.getBoundingBoxForCulling(disc);
    }
    //?}

    /// The quaking ground round a waiting Cosmic Disc (see QuakingGround), each block where it is, lifted.
    //? if >=1.21.9 {
    /*private void drawQuake(MusicDiscEntityState state, PoseStack poseStack, net.minecraft.client.renderer.SubmitNodeCollector collector) {
    *///?} else {
    private void drawQuake(MusicDiscEntityState state, PoseStack poseStack, MultiBufferSource buffers) {
    //?}
        for (int k = 0; k < state.quake.size(); k++) {
            me.gv0id.arbalests.client.render.QuakingGround.Drawn block = state.quake.get(k);
            poseStack.pushPose();
            poseStack.translate(block.pos().getX() - state.at.x, block.pos().getY() + block.lift() - state.at.y, block.pos().getZ() - state.at.z);
            //? if >=26.1 {
            /*net.minecraft.client.renderer.block.MovingBlockRenderState moving = new net.minecraft.client.renderer.block.MovingBlockRenderState();
            net.minecraft.client.multiplayer.ClientLevel level = net.minecraft.client.Minecraft.getInstance().level;
            moving.randomSeedPos = block.pos();
            moving.blockPos = block.pos().above();
            moving.blockState = block.state();
            moving.biome = level.getBiome(block.pos());
            moving.cardinalLighting = level.cardinalLighting();
            moving.lightEngine = level.getLightEngine();
            //? if >=26.2 {
            collector.submitMovingBlock(poseStack, moving, 0);
            //?} else {
            /^collector.submitMovingBlock(poseStack, moving);
            ^///?}
            *///?} else if >=1.21.9 {
            /*collector.submitBlock(poseStack, block.state(), state.quakeLight[k], OverlayTexture.NO_OVERLAY, 0);
            *///?} else {
            // (some through the end portal's starfield instead: see QuakingGround)
            MultiBufferSource into = block.cosmic() ? type -> buffers.getBuffer(ClientCompat.endPortal()) : buffers;
            net.minecraft.client.Minecraft.getInstance().getBlockRenderer().renderSingleBlock(block.state(), poseStack, into, state.quakeLight[k], OverlayTexture.NO_OVERLAY);
            //?}
            poseStack.popPose();
        }
    }
}
