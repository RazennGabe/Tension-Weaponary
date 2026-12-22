package me.gv0id.arbalests.client.render.entity;

import me.gv0id.arbalests.client.render.ClientCompat;
import com.mojang.blaze3d.vertex.PoseStack;
import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.client.render.entity.model.EndCrystalProjectilEntityModel;
import me.gv0id.arbalests.client.render.entity.model.HighlightModels;
import me.gv0id.arbalests.client.render.entity.state.EndCrystalProjectileEntityRenderState;
import me.gv0id.arbalests.entity.projectile.EndCrystalProjectileEntity;
import net.minecraft.client.Camera;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
//? if <26.1 {
import net.minecraft.client.renderer.MultiBufferSource;
//?}
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;

public class EndCrystalProjectileEntityRenderer extends EntityRenderer<EndCrystalProjectileEntity, EndCrystalProjectileEntityRenderState> {
    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/end_crystal/end_crystal.png");
    private static final RenderType END_CRYSTAL = ClientCompat.entityCutoutNoCull(TEXTURE);
    private final EndCrystalProjectilEntityModel model;


    public final ModelPart highlight;

    public EndCrystalProjectileEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.5F;
        //? if >=1.21.2 {
        this.model = new EndCrystalProjectilEntityModel(context.bakeLayer(ModelLayers.END_CRYSTAL));
        //?} else {
        /*this.model = new EndCrystalProjectilEntityModel(EndCrystalProjectilEntityModel.getTexturedModelData().bakeRoot());
        *///?}
        this.highlight = HighlightModels.getSpecialTexturedModelData();
    }

    @Override
    //? if >=1.21.11 {
    /*public void submit(EndCrystalProjectileEntityRenderState endCrystalProjectileEntityRenderState, PoseStack matrixStack, net.minecraft.client.renderer.SubmitNodeCollector vertexConsumerProvider, net.minecraft.client.renderer.state.CameraRenderState cameraState) {
        int i = endCrystalProjectileEntityRenderState.lightCoords;
    *///?} else {
    public void render(EndCrystalProjectileEntityRenderState endCrystalProjectileEntityRenderState, PoseStack matrixStack, MultiBufferSource vertexConsumerProvider, int i) {
    //?}
        matrixStack.pushPose();
        matrixStack.scale(2.0F, 2.0F, 2.0F);
        matrixStack.translate(0.0F, -1.2F, 0.0F);



        ClientCompat.model(vertexConsumerProvider, this.model, endCrystalProjectileEntityRenderState, matrixStack, END_CRYSTAL, i);
        matrixStack.popPose();
        /*
        Vec3d vec3d = endCrystalProjectileEntityRenderState.beamOffset;
        if (vec3d != null) {
            float f = getYOffset(endCrystalProjectileEntityRenderState.age);
            float g = (float)vec3d.x;
            float h = (float)vec3d.y;
            float j = (float)vec3d.z;
            matrixStack.translate(vec3d);
            EnderDragonEntityRenderer.renderCrystalBeam(-g, -h + f, -j, endCrystalProjectileEntityRenderState.age, matrixStack, vertexConsumerProvider, i);
        }
        */

        if (!endCrystalProjectileEntityRenderState.invisible)
            //? if >=1.21.11 {
        /*super.submit(endCrystalProjectileEntityRenderState, matrixStack, vertexConsumerProvider, cameraState);
        *///?} else {
        super.render(endCrystalProjectileEntityRenderState, matrixStack, vertexConsumerProvider, i);
        //?}

        Camera camera = ClientCompat.camera();
        float mod = 0.8f;
        float p = (float) Math.sin(endCrystalProjectileEntityRenderState.ageInTicks * mod);
        p *= 0.1F;
        float m = -ClientCompat.yRot(camera);

        float alpha = 1.0F;
        float r = 1.0F;
        float g = 1.0F;
        float b = 1.0F;

        int col;
        if (endCrystalProjectileEntityRenderState.ownedByLocalPlayer){
            col = ARGB.colorFromFloat(0.2f,1F,1F,1F);
            alpha = 0.2f;
            r = 1F;
            g = 1F;
            b = 1F;
        }
        else {
            col = ARGB.colorFromFloat(0.6f,1F,0.180F,0.180F);
            alpha = 0.6f;
            r = 1F;
            g = 0.180F;
            b = 0.180F;
        }
        matrixStack.pushPose();
        matrixStack.translate(0,0.6F,0);
        matrixStack.scale(1.4F , 1.4F, 1.4F);
        matrixStack.mulPose(new Quaternionf().rotationYXZ(m * (float) (Math.PI / 180.0), ClientCompat.xRot(camera) * (float) (Math.PI / 180.0), (float)Math.PI));

        ClientCompat.part(vertexConsumerProvider, this.highlight, matrixStack, ClientCompat.translucent(HighlightModels.SPECIAL_HIGHLIGHT_TEXTURE), 15728880, ARGB.colorFromFloat(alpha, r, g, b));
        matrixStack.popPose();

        int maxFuse = 600;
        float maxScale = 2.0F;
        //float maxRotation = 360F;



        if (endCrystalProjectileEntityRenderState.fuse < 60) {
            if (endCrystalProjectileEntityRenderState.fuse < 20) {
                r = 1F;
                alpha = 1.0F;
                g = 0F;
                b = 0F;
            }
            else {
                r = 1F;
                b = 0F;
                alpha = Mth.lerp(((float) endCrystalProjectileEntityRenderState.fuse - 20F) / 40F , 1.0F, 0.6F);
                g = Mth.lerp(((float) endCrystalProjectileEntityRenderState.fuse - 20F) / 40F , 0.0F, 1.0F);
            }
        }
        else if(endCrystalProjectileEntityRenderState.fuse < 120){
            r = 1F;
            g = 1F;
            alpha = Mth.lerp((float) (endCrystalProjectileEntityRenderState.fuse - 60) / 60F, 0.6F, 0.2F);
            b = Mth.lerp((float) (endCrystalProjectileEntityRenderState.fuse - 60) / 60F, 0.0F, 1.0F);
        }
        else {
            r = 1F;
            g = 1F;
            b = 1F;
            alpha = 0.2F;
        }

        float scale = (maxScale) * (float)Math.pow(maxFuse - endCrystalProjectileEntityRenderState.fuse, 10) / (float)Math.pow(maxFuse,10);
        scale = maxScale - scale;
        //float rotation = (maxRotation) * (float)Math.pow(maxFuse - endCrystalProjectileEntityRenderState.fuse, 3) / (float)Math.pow(maxFuse,3);


        if (!endCrystalProjectileEntityRenderState.invisible && scale > 0.01F) {
        matrixStack.pushPose();
        matrixStack.translate(0,0.6F,0);
        matrixStack.scale(scale , scale, scale);
        matrixStack.mulPose(new Quaternionf().rotationYXZ(m * (float) (Math.PI / 180.0), ClientCompat.xRot(camera) * (float) (Math.PI / 180.0), 0)); //rotation * (float) (Math.PI / 180)));
        ClientCompat.part(vertexConsumerProvider, this.highlight, matrixStack, ClientCompat.translucent(HighlightModels.FUSE_HIGHLIGHT_TEXTURE), 15728880, ARGB.colorFromFloat(alpha, r, g, b));
        matrixStack.popPose();
        }

    }

    public static float getYOffset(float f) {
        float g = Mth.sin(f * 0.2F) / 2.0F + 0.5F;
        g = (g * g + g) * 0.4F;
        return g - 1.4F;
    }

    public EndCrystalProjectileEntityRenderState createRenderState() {
        return new EndCrystalProjectileEntityRenderState();
    }

    @Override
    public void extractRenderState(EndCrystalProjectileEntity endCrystalEntity, EndCrystalProjectileEntityRenderState endCrystalProjectileEntityRenderState, float f) {
        super.extractRenderState(endCrystalEntity, endCrystalProjectileEntityRenderState, f);
        endCrystalProjectileEntityRenderState.invisible = endCrystalEntity.explode;
        endCrystalProjectileEntityRenderState.ageInTicks = (float)endCrystalEntity.endCrystalAge + f;
        endCrystalProjectileEntityRenderState.showsBottom = endCrystalEntity.shouldShowBottom();
        endCrystalProjectileEntityRenderState.ownedByLocalPlayer = endCrystalEntity.getOwner() instanceof LocalPlayer;
        // fuseTimer counts down, so interpolate towards the next tick (it used to add the tick delta and go backwards)
        endCrystalProjectileEntityRenderState.fuse = Math.max(endCrystalEntity.fuseTimer - f, 0F);
        //Arbalests.LOGGER.info("Fuse Timer: {}", endCrystalProjectileEntityRenderState.fuse);
    }
}
