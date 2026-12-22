package me.gv0id.arbalests.mixin;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FireworkRocketItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/// A jammed elytra takes no rocket boosts.
@Mixin(FireworkRocketItem.class)
public class FireworkRocketItemMixin {
    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    //? if >=1.21.2 {
    private void arbalests$jammed(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<net.minecraft.world.InteractionResult> cir) {
        if (player.isFallFlying() && player.hasEffect(me.gv0id.arbalests.effect.ModEffects.ELYTRA_JAMMED)) {
            cir.setReturnValue(net.minecraft.world.InteractionResult.FAIL);
        }
    }
    //?} else {
    /*private void arbalests$jammed(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<net.minecraft.world.InteractionResultHolder<net.minecraft.world.item.ItemStack>> cir) {
        if (player.isFallFlying() && player.hasEffect(me.gv0id.arbalests.effect.ModEffects.ELYTRA_JAMMED)) {
            cir.setReturnValue(net.minecraft.world.InteractionResultHolder.fail(player.getItemInHand(hand)));
        }
    }
    *///?}
}
