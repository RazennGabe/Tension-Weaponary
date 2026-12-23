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
/// disc goes with it. A disc on a cosmic run or a Revengeful Disc is still dodged, but goes with it too.
//? if >=26.3 {
/*@Mixin(net.minecraft.world.entity.monster.Enderman.class)
*///?} else {
@Mixin(net.minecraft.world.entity.monster.EnderMan.class)
//?}
public abstract class EndermanMixin {
    @Shadow
    protected abstract boolean teleport();

    /// The disc dealing this hit, if a disc does.
    private static @org.jetbrains.annotations.Nullable MusicDiscEntity arbalests$disc(DamageSource source) {
        if (source.getDirectEntity() instanceof MusicDiscEntity disc) return disc;
        return MusicDiscEntity.STRIKING;
    }

    private static boolean arbalests$trueCosmicDisc(DamageSource source) {
        MusicDiscEntity disc = arbalests$disc(source);
        return disc != null && disc.isCosmicDisc();
    }

    private static boolean arbalests$followsDodge(DamageSource source) {
        MusicDiscEntity disc = arbalests$disc(source);
        return disc != null && !disc.isCosmicDisc() && (disc.isCosmic() || disc.isRevengeful());
    }

    /// Where it stood when hit (to see if it teleported away).
    @org.spongepowered.asm.mixin.Unique
    private net.minecraft.world.phys.Vec3 arbalests$hitFrom;

    //? if >=1.21.2 {
    @Inject(method = "hurtServer", at = @At("HEAD"))
    private void arbalests$hitFrom(net.minecraft.server.level.ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
    //?} else {
    /*@Inject(method = "hurt", at = @At("HEAD"))
    private void arbalests$hitFrom(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
    *///?}
        this.arbalests$hitFrom = ((Entity) (Object) this).position();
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
        Entity self = (Entity) (Object) this;
        if (!cir.getReturnValue() && arbalests$followsDodge(source) && !self.level().isClientSide()
                && this.arbalests$hitFrom != null && self.position().distanceToSqr(this.arbalests$hitFrom) > 1.0) {
            // Dodged by teleporting: the disc goes with it all the same
            // (just over its head: in it, it would be hit again, and teleport again, every tick)
            arbalests$disc(source).teleportTo(self.getX(), self.getY() + self.getBbHeight() + 0.5, self.getZ());
            return;
        }
        if (!cir.getReturnValue() || !arbalests$trueCosmicDisc(source)) return;
        if (self.level().isClientSide() || !self.isAlive()) return;
        Entity disc = arbalests$disc(source);
        if (this.teleport()) {
            // (the disc arrives just above it, still flying)
            disc.teleportTo(self.getX(), self.getY() + self.getBbHeight() * 0.6, self.getZ());
        }
    }
}
