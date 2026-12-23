package me.gv0id.arbalests.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import me.gv0id.arbalests.client.render.QuakingGround;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/// The outline of the block looked at, and the cracks of one being mined, go up and down with it where a waiting Cosmic Disc lifts it (see QuakingGround).
@Mixin(net.minecraft.client.renderer.LevelRenderer.class)
public class HitOutlineMixin {
    //? if >=26.2 {
    /*private static final String OUTLINE = "submitHitOutline";
    *///?} else {
    private static final String OUTLINE = "renderHitOutline";
    //?}

    @Inject(method = OUTLINE, at = @At("HEAD"))
    //? if >=26.1 {
    /*private void arbalests$lift(CallbackInfo ci, @Local(argsOnly = true) PoseStack poseStack, @Local(argsOnly = true) net.minecraft.client.renderer.state.level.BlockOutlineRenderState outline) {
        net.minecraft.core.BlockPos pos = outline.pos();
    *///?} else if >=1.21.9 {
    /*private void arbalests$lift(CallbackInfo ci, @Local(argsOnly = true) PoseStack poseStack, @Local(argsOnly = true) net.minecraft.client.renderer.state.BlockOutlineRenderState outline) {
        net.minecraft.core.BlockPos pos = outline.pos();
    *///?} else {
    private void arbalests$lift(CallbackInfo ci, @Local(argsOnly = true) PoseStack poseStack, @Local(argsOnly = true) net.minecraft.core.BlockPos pos) {
    //?}
        poseStack.pushPose();
        poseStack.translate(0.0F, QuakingGround.lifted(pos), 0.0F);
    }

    @Inject(method = OUTLINE, at = @At("RETURN"))
    private void arbalests$lifted(CallbackInfo ci, @Local(argsOnly = true) PoseStack poseStack) {
        poseStack.popPose();
    }

    //? if >=26.1 {
    /*private static final String MINED = "submitBlockDestroyAnimation";
    *///?} else if >=1.21.2 {
    private static final String MINED = "renderBlockDestroyAnimation";
    //?} else {
    /*private static final String MINED = "renderLevel";
    *///?}

    @ModifyArg(method = MINED, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(DDD)V"), index = 1)
    private double arbalests$mined(double x, double y, double z) {
        //? if >=1.21.11 {
        /*net.minecraft.world.phys.Vec3 camera = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().position();
        *///?} else {
        net.minecraft.world.phys.Vec3 camera = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        //?}
        // (where it is drawn is its corner, seen from the camera)
        return y + QuakingGround.lifted(net.minecraft.core.BlockPos.containing(x + camera.x + 0.5, y + camera.y + 0.5, z + camera.z + 0.5));
    }
}
