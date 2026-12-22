package me.gv0id.arbalests.mixin.client;

import me.gv0id.arbalests.client.render.ClientCompat;

import com.mojang.blaze3d.vertex.PoseStack;
import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.client.render.entity.model.HighlightModels;
import me.gv0id.arbalests.helper.EntityInterface;
import me.gv0id.arbalests.helper.EntityRenderStateInterface;
import net.minecraft.client.Camera;
import net.minecraft.client.model.geom.ModelPart;
//? if <26.1 {
import net.minecraft.client.renderer.MultiBufferSource;
//?}
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(net.minecraft.client.renderer.entity.EntityRenderer.class)
public abstract class EntityRendererMixin<T extends Entity, S extends EntityRenderState> {

    @Unique
    private static final ResourceLocation TEXTURE = Arbalests.identifierOf("textures/entity/target.png");

    @Unique
    public final ModelPart target = HighlightModels.getTaggedTextureModelData();

    protected EntityRendererMixin(EntityRenderDispatcher dispatcher) {
        this.entityRenderDispatcher = dispatcher;
    }

    //? if >=1.21.2 {
    @Inject( method = "extractRenderState", at = @At("TAIL"))
    public void updateRenderStateInject(T entity, S state, float tickDelta, CallbackInfo ci){
        ((EntityRenderStateInterface) state).arbalests$setTag(((EntityInterface) entity).arbalests$isTagged());
    }
    //?}

    @Mutable
    @Final
    @Shadow protected final EntityRenderDispatcher entityRenderDispatcher;

    //? if >=1.21.11 {
    /*@Inject( method = "submit", at = @At("TAIL"))
    public void renderInject(S state, PoseStack matrixStack, net.minecraft.client.renderer.SubmitNodeCollector vertexConsumerProvider, net.minecraft.client.renderer.state.CameraRenderState cameraState, CallbackInfo ci){
    *///?} else if >=1.21.2 {
    @Inject( method = "render", at = @At("TAIL"))
    public void renderInject(S state, PoseStack matrixStack, MultiBufferSource vertexConsumerProvider, int light, CallbackInfo ci){
    //?} else {
    /*@Inject( method = "render(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At("TAIL"))
    public void renderInject(T entity, float yaw, float tickDelta, PoseStack matrixStack, MultiBufferSource vertexConsumerProvider, int light, CallbackInfo ci){
    *///?}
        //? if >=1.21.2 {
        boolean tagged = ((EntityRenderStateInterface) state).arbalests$isTagged();
        //?} else {
        /*boolean tagged = ((EntityInterface) entity).arbalests$isTagged();
        *///?}
        if (tagged){
            Camera camera = ClientCompat.camera();
            matrixStack.pushPose();
            matrixStack.translate(0,1F,0);
            matrixStack.scale(1.4F , 1.4F, 1.4F);
            matrixStack.mulPose(new Quaternionf().rotationYXZ(-ClientCompat.yRot(camera) * (float) (Math.PI / 180.0), ClientCompat.xRot(camera) * (float) (Math.PI / 180.0), (float)Math.PI));
            ClientCompat.part(vertexConsumerProvider, this.target, matrixStack, ClientCompat.translucent(TEXTURE), 15728880, ARGB.colorFromFloat(1F, 1F, 1F, 1F));
            matrixStack.popPose();
        }
    }



}
