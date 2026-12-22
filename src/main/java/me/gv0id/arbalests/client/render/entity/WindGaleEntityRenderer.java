package me.gv0id.arbalests.client.render.entity;

import me.gv0id.arbalests.client.render.ClientCompat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import me.gv0id.arbalests.entity.projectile.AbstractWindGaleEntity;
import net.minecraft.client.model.WindChargeModel;
import net.minecraft.client.model.geom.ModelLayers;
//? if <26.1 {
import net.minecraft.client.renderer.MultiBufferSource;
//?}
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class WindGaleEntityRenderer extends EntityRenderer<AbstractWindGaleEntity, EntityRenderState> {
    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/projectiles/wind_charge.png");
    private final WindChargeModel model;

    public WindGaleEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new WindChargeModel(context.bakeLayer(ModelLayers.WIND_CHARGE));
    }

    @Override
    //? if >=1.21.11 {
    /*public void submit(EntityRenderState state, PoseStack matrices, net.minecraft.client.renderer.SubmitNodeCollector vertexConsumers, net.minecraft.client.renderer.state.CameraRenderState cameraState) {
        int light = state.lightCoords;
    *///?} else {
    public void render(EntityRenderState state, PoseStack matrices, MultiBufferSource vertexConsumers, int light) {
    //?}
        //? if >=1.21.11 {
        /*RenderType renderType = net.minecraft.client.renderer.rendertype.RenderTypes.breezeWind(TEXTURE, this.getXOffset(state.ageInTicks) % 1.0F, 0.0F);
        *///?} else {
        RenderType renderType = RenderType.breezeWind(TEXTURE, this.getXOffset(state.ageInTicks) % 1.0F, 0.0F);
        //?}
        ClientCompat.model(vertexConsumers, this.model, state, matrices, renderType, light);
        //? if >=1.21.11 {
        /*super.submit(state, matrices, vertexConsumers, cameraState);
        *///?} else {
        super.render(state, matrices, vertexConsumers, light);
        //?}
    }

    protected float getXOffset(float tickDelta) {
        return tickDelta * 0.03F;
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }
}
