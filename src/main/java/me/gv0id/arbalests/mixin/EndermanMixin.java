package me.gv0id.arbalests.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.gv0id.arbalests.entity.projectile.MusicDiscEntity;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/// A true Cosmic Disc is the one projectile an enderman can't dodge: it takes the hit, then teleports away, and the
/// disc goes with it.
//? if >=26.3 {
/*@Mixin(net.minecraft.world.entity.monster.Enderman.class)
*///?} else {
@Mixin(net.minecraft.world.entity.monster.EnderMan.class)
//?}
public abstract class EndermanMixin {
    @Shadow
    protected abstract boolean teleport();

    private static boolean arbalests$trueCosmicDisc(DamageSource source) {
        return source.getDirectEntity() instanceof MusicDiscEntity disc && disc.isCosmicDisc();
    }

    //? if >=1.21.2 {
    @WrapOperation(method = "hurtServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/damagesource/DamageSource;is(Lnet/minecraft/tags/TagKey;)Z"))
    //?} else {
    /*@WrapOperation(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/damagesource/DamageSource;is(Lnet/minecraft/tags/TagKey;)Z"))
    *///?}
    private boolean arbalests$noDodge(DamageSource source, TagKey<DamageType> tag, Operation<Boolean> original) {
        return !arbalests$trueCosmicDisc(source) && original.call(source, tag);
    }

    //? if >=1.21.2 {
    @Inject(method = "hurtServer", at = @At("RETURN"))
    private void arbalests$takeDisc(net.minecraft.server.level.ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
    //?} else {
    /*@Inject(method = "hurt", at = @At("RETURN"))
    private void arbalests$takeDisc(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
    *///?}
        if (!cir.getReturnValue() || !arbalests$trueCosmicDisc(source)) return;
        Entity self = (Entity) (Object) this;
        if (self.level().isClientSide() || !self.isAlive()) return;
        Entity disc = source.getDirectEntity();
        if (this.teleport()) {
            // (the disc arrives just above it, still flying)
            disc.teleportTo(self.getX(), self.getY() + self.getBbHeight() * 0.6, self.getZ());
        }
    }
}
