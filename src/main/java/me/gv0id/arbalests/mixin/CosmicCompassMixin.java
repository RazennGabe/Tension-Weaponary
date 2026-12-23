package me.gv0id.arbalests.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/// Using a Cosmic Compass commands its Cosmic Disc: right click sends it after what you point at (pointing at
/// nothing, it comes back); sneaking, it teleports before you; sneaking twice quickly, into your inventory.
@Mixin(Item.class)
public class CosmicCompassMixin {
    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    //? if >=1.21.2 {
    private void arbalests$cosmicCompass(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<net.minecraft.world.InteractionResult> cir) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.has(me.gv0id.arbalests.components.ModDataComponentTypes.COSMIC_COMPASS)) return;
        if (player instanceof ServerPlayer server) me.gv0id.arbalests.entity.projectile.CosmicDiscs.useCompass(server, stack);
        cir.setReturnValue(net.minecraft.world.InteractionResult.SUCCESS);
    }
    //?} else {
    /*private void arbalests$cosmicCompass(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<net.minecraft.world.InteractionResultHolder<ItemStack>> cir) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.has(me.gv0id.arbalests.components.ModDataComponentTypes.COSMIC_COMPASS)) return;
        if (player instanceof ServerPlayer server) me.gv0id.arbalests.entity.projectile.CosmicDiscs.useCompass(server, stack);
        cir.setReturnValue(net.minecraft.world.InteractionResultHolder.sidedSuccess(stack, level.isClientSide()));
    }
    *///?}
}
