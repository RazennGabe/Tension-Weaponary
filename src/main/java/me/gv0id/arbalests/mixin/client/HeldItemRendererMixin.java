package me.gv0id.arbalests.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.item.ModItems;
import me.gv0id.arbalests.item.custom.DeadbeatCrossbowItem;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
//? if <26.1 {
import net.minecraft.client.renderer.MultiBufferSource;
//?}
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public class HeldItemRendererMixin {

    //? if >=26.3 {
    /*// From 26.3 the first-person code draws from render states. Its crossbow branch does what the code below did
    // by hand, so let it take the Deadbeat Crossbow too (the charge times are already worked out for any item).
    @WrapOperation(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Ljava/lang/Object;)Z"))
    private boolean arbalests$deadbeatIsCrossbow(ItemStack stack, Object item, Operation<Boolean> original) {
        return original.call(stack, item) || (item == Items.CROSSBOW && stack.is(ModItems.DEADBEAT_CROSSBOW));
    }

    @WrapOperation(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/CrossbowItem;isCharged(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean arbalests$deadbeatCharged(ItemStack stack, Operation<Boolean> original) {
        return stack.is(ModItems.DEADBEAT_CROSSBOW) ? DeadbeatCrossbowItem.isCharged(stack) : original.call(stack);
    }
    *///?} else {
    @Shadow
    private void applyItemArmTransform(PoseStack matrices, HumanoidArm arm, float equipProgress){}

    //? if >=1.21.11 {
    /*@Shadow
    private void swingArm(float swingProgress, PoseStack matrices, int armX, HumanoidArm arm){}
    *///?} else if >=1.21.4 {
    @Shadow
    private void swingArm(float swingProgress, float equipProgress, PoseStack matrices, int armX, HumanoidArm arm){}
    //?} else {
    /*@Shadow
    private void applyItemArmAttackTransform(PoseStack matrices, HumanoidArm arm, float swingProgress){}

    /// What ItemInHandRenderer#swingArm does from 1.21.4 on; before that it is inlined.
    private void swingArm(float swingProgress, float equipProgress, PoseStack matrices, int armX, HumanoidArm arm) {
        float x = -0.4F * Mth.sin(Mth.sqrt(swingProgress) * (float) Math.PI);
        float y = 0.2F * Mth.sin(Mth.sqrt(swingProgress) * (float) (Math.PI * 2));
        float z = -0.2F * Mth.sin(swingProgress * (float) Math.PI);
        matrices.translate(armX * x, y, z);
        this.applyItemArmTransform(matrices, arm, equipProgress);
        this.applyItemArmAttackTransform(matrices, arm, swingProgress);
    }
    *///?}

    @Inject(
            method = "renderArmWithItem",
            at = @At("HEAD"),
            cancellable = true
    )
    //? if >=1.21.9 {
    /*private void renderFirstPersonItemInject(AbstractClientPlayer player, float tickDelta, float pitch, InteractionHand hand, float swingProgress, ItemStack item, float equipProgress, PoseStack matrices, net.minecraft.client.renderer.SubmitNodeCollector vertexConsumers, int light, CallbackInfo ci){
    *///?} else {
    private void renderFirstPersonItemInject(AbstractClientPlayer player, float tickDelta, float pitch, InteractionHand hand, float swingProgress, ItemStack item, float equipProgress, PoseStack matrices, MultiBufferSource vertexConsumers, int light, CallbackInfo ci){
    //?}
        if (!player.isScoping()) {
            boolean bl = hand == InteractionHand.MAIN_HAND;
            HumanoidArm arm = bl ? player.getMainArm() : player.getMainArm().getOpposite();
            if (!item.isEmpty() && !item.has(DataComponents.MAP_ID) && item.is(ModItems.DEADBEAT_CROSSBOW)){
                matrices.pushPose();
                boolean bl2 = DeadbeatCrossbowItem.isCharged(item);

                boolean bl3 = arm == HumanoidArm.RIGHT;
                int i = bl3 ? 1 : -1;
                if (!bl2 && player.isUsingItem() && player.getUseItemRemainingTicks() > 0 && player.getUsedItemHand() == hand) {
                    this.applyItemArmTransform(matrices, arm, equipProgress);
                    matrices.translate((float)i * -0.4785682F, -0.094387F, 0.05731531F);
                    matrices.mulPose(Axis.XP.rotationDegrees(-11.935F));
                    matrices.mulPose(Axis.YP.rotationDegrees((float)i * 65.3F));
                    matrices.mulPose(Axis.ZP.rotationDegrees((float)i * -9.785F));
                    float f = (float)item.getUseDuration(player) - ((float)player.getUseItemRemainingTicks() - tickDelta + 1.0F);
                    float g = f / (float)CrossbowItem.getChargeDuration(item, player);
                    if (g > 1.0F) {
                        g = 1.0F;
                    }

                    if (g > 0.1F) {
                        float h = Mth.sin((f - 0.1F) * 1.3F);
                        float j = g - 0.1F;
                        float k = h * j;
                        matrices.translate(k * 0.0F, k * 0.004F, k * 0.0F);
                    }

                    matrices.translate(g * 0.0F, g * 0.0F, g * 0.04F);
                    matrices.scale(1.0F, 1.0F, 1.0F + g * 0.2F);
                    matrices.mulPose(Axis.YN.rotationDegrees((float)i * 45.0F));
                } else {
                    // since 1.21.11 swingArm no longer applies the hand position itself
                    //? if >=1.21.11 {
                    /*this.applyItemArmTransform(matrices, arm, equipProgress);
                    this.swingArm(swingProgress, matrices, i, arm);
                    *///?} else {
                    this.swingArm(swingProgress, equipProgress, matrices, i, arm);
                    //?}
                    if (bl2 && swingProgress < 0.001F && bl) {
                        matrices.translate((float)i * -0.641864F, 0.0F, 0.0F);
                        matrices.mulPose(Axis.YP.rotationDegrees((float)i * 10.0F));
                    }
                }

                //? if >=1.21.5 {
                /*((ItemInHandRenderer)(Object)this).renderItem(
                        player,
                        item,
                        bl3 ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND,
                        matrices,
                        vertexConsumers,
                        light
                );
                *///?} else {
                ((ItemInHandRenderer)(Object)this).renderItem(
                        player,
                        item,
                        bl3 ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND,
                        !bl3,
                        matrices,
                        vertexConsumers,
                        light
                );
                //?}

                ci.cancel();
                matrices.popPose();
            }
        }
    }
//?}
}
