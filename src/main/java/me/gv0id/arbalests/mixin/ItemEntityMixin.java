package me.gv0id.arbalests.mixin;

import me.gv0id.arbalests.entity.projectile.CosmicDiscs;
import me.gv0id.arbalests.entity.projectile.MusicDiscEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/// A Cosmic Disc never lies about as an item (dropped, or from its owner's death): it lies as a disc instead,
/// which only its owner can take, or goes through a portal to wait for them if they aren't there.
@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void arbalests$cosmicDisc(CallbackInfo ci) {
        ItemEntity self = (ItemEntity) (Object) this;
        if (!(self.level() instanceof ServerLevel level)) return;
        ItemStack stack = self.getItem();
        if (!CosmicDiscs.is(stack)) return;
        ServerPlayer owner = CosmicDiscs.onlineOwner(level.getServer(), stack);
        if (owner == null || owner.level() != level) {
            CosmicDiscs.portalAway(level, self.position(), stack.copy());
        } else {
            MusicDiscEntity disc = new MusicDiscEntity(level, owner, stack.copy(), 0, false, true);
            disc.setPos(self.getX(), self.getY() + 0.25, self.getZ());
            disc.ground();
            disc.setDeltaMovement(self.getDeltaMovement());
            level.addFreshEntity(disc);
        }
        self.discard();
        ci.cancel();
    }
}
