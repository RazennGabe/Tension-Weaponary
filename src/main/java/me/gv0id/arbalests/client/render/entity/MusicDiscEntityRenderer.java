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
        // The cosmic trail: vanilla's end portal starfield along the last ticks of flight
        if (musicDiscEntityState.cosmicTrail.size() > 1) {
            java.util.List<Vec3> trail = musicDiscEntityState.cosmicTrail;
            Vec3 cameraAt = ClientCompat.position(ClientCompat.camera()).subtract(musicDiscEntityState.x, musicDiscEntityState.y, musicDiscEntityState.z);
            // The mod's cosmic shader (the black middle of the ender trail texture shows its starfield), or vanilla's
            // end portal where the cosmic particles are baked (shader packs, versions without the custom shader)
            boolean ours = me.gv0id.arbalests.client.particles.CosmicParticles.useShader();
            RenderType type = ours ? ClientCompat.endCutout(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_PARTICLES) : ClientCompat.endPortal();
            float[] uv = ours ? me.gv0id.arbalests.client.particles.CosmicParticles.spriteCentre("ender_trail") : new float[] {0.0F, 0.0F};
            //? if >=1.21.9 {
            /*vertexConsumerProvider.submitCustomGeometry(matrixStack, type, (pose, consumer) -> cosmicTrail(trail, cameraAt, pose, consumer, uv));
            vertexConsumerProvider.submitCustomGeometry(matrixStack, ClientCompat.lightning(), (pose, consumer) -> cosmicOutline(trail, cameraAt, pose, consumer));
            *///?} else {
            cosmicTrail(trail, cameraAt, matrixStack.last(), vertexConsumerProvider.getBuffer(type), uv);
            cosmicOutline(trail, cameraAt, matrixStack.last(), vertexConsumerProvider.getBuffer(ClientCompat.lightning()));
            // Drawn now, with the entities: left in the shared buffer it may only be drawn at the end of the frame,
            // after the water, which then hides it wherever it's underwater
            if (vertexConsumerProvider instanceof MultiBufferSource.BufferSource batched) {
                batched.endBatch(type);
                batched.endBatch(ClientCompat.lightning());
            }
            //?}
        }

        matrixStack.pushPose();

        matrixStack.translate(0, MusicDiscEntity.RENDER_HEIGHT, 0);

        // Turn the item's face (its Z axis) to the disc's normal; the spin below turns it within that plane
        Vec3 normal = musicDiscEntityState.normal;
        matrixStack.mulPose(new Quaternionf().rotationTo(0.0F, 0.0F, 1.0F, (float) normal.x, (float) normal.y, (float) normal.z));

        if (!musicDiscEntityState.itemRenderState.isEmpty()) {
            matrixStack.mulPose(Axis.ZP.rotationDegrees(musicDiscEntityState.rotation));
            int j = this.getLight(musicDiscEntityState.glow, 15728880, i);
            matrixStack.scale(0.5F, 0.5F, 0.5F);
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
            if (musicDiscEntityState.special) {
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
            ClientCompat.part(vertexConsumerProvider, this.highlight, matrixStack, ClientCompat.translucent(HighlightModels.CIRCLE_HIGHLIGHT_TEXTURE), 15728880, col);
            matrixStack.popPose();
        }
    }



    /// Half the cosmic trail's width at the disc; it narrows to a point at its tail.
    private static final float COSMIC_TRAIL_WIDTH = 0.22F;

    /// A ribbon through the points, facing the camera, as quads (both windings, so it shows from either side).
    private static void cosmicTrail(java.util.List<Vec3> points, Vec3 camera, PoseStack.Pose pose, VertexConsumer out, float[] uv) {
        int count = points.size();
        Vec3[] left = new Vec3[count];
        Vec3[] right = new Vec3[count];
        for (int i = 0; i < count; i++) {
            Vec3 point = points.get(i);
            Vec3 along = points.get(Math.min(i + 1, count - 1)).subtract(points.get(Math.max(i - 1, 0)));
            Vec3 side = along.cross(camera.subtract(point));
            side = side.lengthSqr() < 1.0E-8 ? new Vec3(0.0, 1.0, 0.0) : side.normalize();
            double half = COSMIC_TRAIL_WIDTH * i / (double) (count - 1);
            left[i] = point.add(side.scale(half));
            right[i] = point.subtract(side.scale(half));
        }
        for (int i = 0; i < count - 1; i++) {
            Vec3 a = left[i], b = right[i], c = right[i + 1], d = left[i + 1];
            vertex(out, pose, a, uv); vertex(out, pose, b, uv); vertex(out, pose, c, uv); vertex(out, pose, d, uv);
            vertex(out, pose, d, uv); vertex(out, pose, c, uv); vertex(out, pose, b, uv); vertex(out, pose, a, uv);
        }
    }

    /// Width of the cosmic trail's outline (at the disc; it narrows with the trail), and its colour (a pale blue glow,
    /// like the cosmic strike's rim).
    private static final float COSMIC_OUTLINE_WIDTH = 0.05F;
    private static final float OUTLINE_R = 0.7F, OUTLINE_G = 0.85F, OUTLINE_B = 1.0F, OUTLINE_A = 0.9F;

    /// The outline: a thin strip along each edge of the cosmic trail, just outside it.
    private static void cosmicOutline(java.util.List<Vec3> points, Vec3 camera, PoseStack.Pose pose, VertexConsumer out) {
        int count = points.size();
        Vec3[][] edges = new Vec3[4][count];
        for (int i = 0; i < count; i++) {
            Vec3 point = points.get(i);
            Vec3 along = points.get(Math.min(i + 1, count - 1)).subtract(points.get(Math.max(i - 1, 0)));
            Vec3 side = along.cross(camera.subtract(point));
            side = side.lengthSqr() < 1.0E-8 ? new Vec3(0.0, 1.0, 0.0) : side.normalize();
            double t = i / (double) (count - 1);
            double inner = COSMIC_TRAIL_WIDTH * t;
            double outer = inner + COSMIC_OUTLINE_WIDTH * t;
            edges[0][i] = point.add(side.scale(inner));
            edges[1][i] = point.add(side.scale(outer));
            edges[2][i] = point.subtract(side.scale(inner));
            edges[3][i] = point.subtract(side.scale(outer));
        }
        for (int e = 0; e < 4; e += 2) {
            for (int i = 0; i < count - 1; i++) {
                Vec3 a = edges[e][i], b = edges[e + 1][i], c = edges[e + 1][i + 1], d = edges[e][i + 1];
                glow(out, pose, a); glow(out, pose, b); glow(out, pose, c); glow(out, pose, d);
                glow(out, pose, d); glow(out, pose, c); glow(out, pose, b); glow(out, pose, a);
            }
        }
    }

    private static void glow(VertexConsumer out, PoseStack.Pose pose, Vec3 at) {
        out.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(OUTLINE_R, OUTLINE_G, OUTLINE_B, OUTLINE_A);
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, Vec3 at, float[] uv) {
        out.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setUv(uv[0], uv[1]);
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
        this.itemModelManager.updateForNonLiving(musicDiscEntityState.itemRenderState, itemStack, ItemDisplayContext.FIXED, musicDiscEntity);
        musicDiscEntityState.rotation = musicDiscEntity.getSpin(f);
        musicDiscEntityState.glow = musicDiscEntity.getType() == EntityType.GLOW_ITEM_FRAME;
        musicDiscEntityState.owner = musicDiscEntity.getOwner();
        musicDiscEntityState.onGround = musicDiscEntity.ground;
        musicDiscEntityState.instability = musicDiscEntity.instabilityFraction();
        musicDiscEntityState.broken = musicDiscEntity.isUnstable();
        musicDiscEntityState.special = musicDiscEntity.isSpecial();
        java.util.Collection<Vec3> trail = musicDiscEntity.getCosmicTrail();
        if (trail.isEmpty()) {
            musicDiscEntityState.cosmicTrail = java.util.List.of();
        } else {
            Vec3 at = new Vec3(musicDiscEntityState.x, musicDiscEntityState.y + MusicDiscEntity.RENDER_HEIGHT, musicDiscEntityState.z);
            java.util.List<Vec3> points = new java.util.ArrayList<>(trail.size() + 1);
            for (Vec3 point : trail) points.add(point.subtract(musicDiscEntityState.x, musicDiscEntityState.y, musicDiscEntityState.z));
            points.add(at.subtract(musicDiscEntityState.x, musicDiscEntityState.y, musicDiscEntityState.z));
            musicDiscEntityState.cosmicTrail = points;
        }
    }
}
