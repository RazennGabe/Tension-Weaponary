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
            float claim = musicDiscEntity.claimTime(f);
            float upright = claim >= 0.0F ? me.gv0id.arbalests.entity.projectile.CosmicClaim.upright(claim) : 1.0F;
            if (claim >= 0.0F) {
                // Claimed: floating slowly down, a little bounce as it lands (then flat, still)
                float bob = Mth.sin(age * 0.08F) * 0.1F * near * upright;
                musicDiscEntityState.floatUp = me.gv0id.arbalests.entity.projectile.CosmicClaim.height(claim, musicDiscEntity.restingFloat() + bob);
            }
            if (near > 0.0F && upright > 0.0F) {
                if (claim < 0.0F) musicDiscEntityState.floatUp = musicDiscEntity.restingFloat() + Mth.sin(age * 0.08F) * 0.1F * near;
                float tilt = MusicDiscEntity.ramp(near) * Mth.HALF_PI * upright;
                float turn = age * (0.02F + 0.1F * near);
                musicDiscEntityState.normal = new Vec3(Mth.sin(tilt) * Mth.cos(turn), Mth.cos(tilt), Mth.sin(tilt) * Mth.sin(turn));
            }
        }
        // (all of it drawn already where the starfield is drawn over the whole screen: see StarfieldPass)
        boolean drawn = me.gv0id.arbalests.client.render.StarfieldPass.active();
        musicDiscEntityState.quake = drawn ? java.util.List.of() : me.gv0id.arbalests.client.render.QuakingGround.drawn(musicDiscEntity, f);
        musicDiscEntityState.starfield = drawn ? null : me.gv0id.arbalests.client.render.QuakingGround.starfield(musicDiscEntity, f);
        musicDiscEntityState.open = drawn ? java.util.List.of() : me.gv0id.arbalests.client.render.QuakingGround.open(musicDiscEntity);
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
            net.minecraft.client.Minecraft.getInstance().getBlockRenderer().renderSingleBlock(block.state(), poseStack, buffers, state.quakeLight[k], OverlayTexture.NO_OVERLAY);
            //?}
            poseStack.popPose();
        }
        // The starfield over them, cut to its circle (see QuakingGround): the cosmic shader where it runs, vanilla's end
        // portal otherwise
        if (state.starfield != null && !state.starfield.none()) {
            RenderType type = me.gv0id.arbalests.client.particles.CosmicParticles.useShader() ? ClientCompat.endCutout(STARFIELD_MASK) : ClientCompat.endPortal();
            //? if >=1.21.9 {
            /*collector.submitCustomGeometry(poseStack, type, (pose, out) -> starfieldOver(state, pose.pose(), out));
            *///?} else {
            starfieldOver(state, poseStack.last().pose(), buffers.getBuffer(type));
            //?}
        }
    }

    /// All black: the cosmic shader shows the starfield over all of it.
    private static final ResourceLocation STARFIELD_MASK = Arbalests.identifierOf("textures/misc/starfield_mask.png");
    /// The pieces a block's faces are cut into where the starfield's edge crosses them (blocks), each then cut straight
    /// along the edge; and how far off the block the starfield is drawn (so it shows over it).
    private static final float STARFIELD_PIECE = 1.0F / 8.0F;
    /// The same out where the edge is wide enough to be all but straight across a piece, and from how far out (blocks).
    private static final float STARFIELD_PIECE_FAR = 1.0F / 2.0F;
    private static final float STARFIELD_FAR = 10.0F;
    private static final float STARFIELD_OVER = 0.003F;

    /// The starfield over the ground round the disc: a sphere of it (see QuakingGround.Starfield), over every side of
    /// the blocks in it that the camera can see (the quaking ones where they are lifted to), cut along its edge.
    private static void starfieldOver(MusicDiscEntityState state, org.joml.Matrix4f pose, VertexConsumer out) {
        me.gv0id.arbalests.client.render.QuakingGround.Starfield field = state.starfield;
        float[][] bands = field.bands();
        ClientCompat.Sight sight = ClientCompat.sight(state.at.x, state.at.y, state.at.z);
        for (me.gv0id.arbalests.client.render.QuakingGround.Open block : state.open) {
            float lift = block.quaking() >= 0 && block.quaking() < state.quake.size() ? state.quake.get(block.quaking()).lift() : 0.0F;
            float x0 = (float) (block.pos().getX() - state.at.x), y0 = (float) (block.pos().getY() + lift - state.at.y), z0 = (float) (block.pos().getZ() - state.at.z);
            if (covers(field, x0, y0, z0, x0 + 1.0F, y0 + 1.0F, z0 + 1.0F) < 0 || !sight.shows(x0 + 0.5, y0 + 0.5, z0 + 0.5)) continue;
            // (further off it stands out more: depth is told apart less finely there)
            double away = sight.distance(x0 + 0.5, y0 + 0.5, z0 + 0.5);
            float e = STARFIELD_OVER + (float) (away * away * 2.0E-6), x1 = x0 + 1.0F, y1 = y0 + 1.0F, z1 = z0 + 1.0F;
            int f = block.faces();
            // (down, up, north, south, west, east: a corner, then its two edges)
            if ((f & 1) != 0 && sight.y() < y0) cell(out, pose, field, bands, x0, y0 - e, z0, 1, 0, 0, 0, 0, 1, 1.0F);
            if ((f & 2) != 0 && sight.y() > y1) cell(out, pose, field, bands, x0, y1 + e, z0, 1, 0, 0, 0, 0, 1, 1.0F);
            if ((f & 4) != 0 && sight.z() < z0) cell(out, pose, field, bands, x0, y0, z0 - e, 1, 0, 0, 0, 1, 0, 1.0F);
            if ((f & 8) != 0 && sight.z() > z1) cell(out, pose, field, bands, x0, y0, z1 + e, 1, 0, 0, 0, 1, 0, 1.0F);
            if ((f & 16) != 0 && sight.x() < x0) cell(out, pose, field, bands, x0 - e, y0, z0, 0, 0, 1, 0, 1, 0, 1.0F);
            if ((f & 32) != 0 && sight.x() > x1) cell(out, pose, field, bands, x1 + e, y0, z0, 0, 0, 1, 0, 1, 0, 1.0F);
        }
    }

    /// Whether the starfield covers all of a box round here (1), none of it (-1), or some (0).
    private static int covers(me.gv0id.arbalests.client.render.QuakingGround.Starfield field, float x0, float y0, float z0, float x1, float y1, float z1) {
        double nx = Math.max(0.0F, Math.max(x0, -x1)), ny = Math.max(0.0F, Math.max(y0, -y1)), nz = Math.max(0.0F, Math.max(z0, -z1));
        double fx = Math.max(Math.abs(x0), Math.abs(x1)), fy = Math.max(Math.abs(y0), Math.abs(y1)), fz = Math.max(Math.abs(z0), Math.abs(z1));
        return field.covers(Math.sqrt(nx * nx + ny * ny + nz * nz), Math.sqrt(fx * fx + fy * fy + fz * fz));
    }

    /// A square of a block's side (from its corner o along u and v, size long): what of it is inside the starfield. Where
    /// the edge crosses it, it is quartered down to STARFIELD_PIECE, and those cut along the edge.
    private static void cell(VertexConsumer out, org.joml.Matrix4f pose, me.gv0id.arbalests.client.render.QuakingGround.Starfield field, float[][] bands,
                             float ox, float oy, float oz, float ux, float uy, float uz, float vx, float vy, float vz, float size) {
        float ax = ux * size, ay = uy * size, az = uz * size, bx = vx * size, by = vy * size, bz = vz * size;
        int covers = covers(field, ox, oy, oz, ox + ax + bx, oy + ay + by, oz + az + bz);
        if (covers < 0) return;
        if (covers == 0 && size > (ox * ox + oy * oy + oz * oz > STARFIELD_FAR * STARFIELD_FAR ? STARFIELD_PIECE_FAR : STARFIELD_PIECE)) {
            float half = size / 2.0F;
            for (int k = 0; k < 4; k++) {
                float a = (k & 1) * half, b = (k >> 1) * half;
                cell(out, pose, field, bands, ox + ux * a + vx * b, oy + uy * a + vy * b, oz + uz * a + vz * b, ux, uy, uz, vx, vy, vz, half);
            }
            return;
        }
        float[][] square = {{ox, oy, oz}, {ox + ax, oy + ay, oz + az}, {ox + ax + bx, oy + ay + by, oz + az + bz}, {ox + bx, oy + by, oz + bz}};
        if (covers > 0) {
            piece(out, pose, square);
            return;
        }
        for (float[] band : bands) {
            if (band[0] >= band[1]) continue;
            float[][] cut = cut(square, band[1], -1.0F);
            if (band[0] > 0.0F) cut = cut(cut, band[0], 1.0F);
            if (cut.length >= 3) piece(out, pose, cut);
        }
    }

    /// The part of a flat piece further from the middle than r (side 1), or nearer (side -1).
    private static float[][] cut(float[][] p, float r, float side) {
        java.util.List<float[]> kept = new java.util.ArrayList<>(p.length + 2);
        for (int k = 0; k < p.length; k++) {
            float[] a = p[k], b = p[(k + 1) % p.length];
            float da = side * (length(a) - r), db = side * (length(b) - r);
            if (da >= 0.0F) kept.add(a);
            if (da >= 0.0F != db >= 0.0F) {
                float s = da / (da - db);
                kept.add(new float[] {a[0] + (b[0] - a[0]) * s, a[1] + (b[1] - a[1]) * s, a[2] + (b[2] - a[2]) * s});
            }
        }
        return kept.toArray(new float[0][]);
    }

    private static float length(float[] p) {
        return (float) Math.sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]);
    }

    /// A flat piece, as squares fanned out from its first corner, both faces.
    private static void piece(VertexConsumer out, org.joml.Matrix4f pose, float[][] p) {
        for (int k = 1; k + 1 < p.length; k += 2) {
            float[] a = p[0], b = p[k], c = p[k + 1], d = p[Math.min(k + 2, p.length - 1)];
            corner(out, pose, a); corner(out, pose, b); corner(out, pose, c); corner(out, pose, d);
            corner(out, pose, d); corner(out, pose, c); corner(out, pose, b); corner(out, pose, a);
        }
    }

    private static void corner(VertexConsumer out, org.joml.Matrix4f pose, float[] p) {
        out.addVertex(pose, p[0], p[1], p[2]).setUv(0.5F, 0.5F);
    }
}
