package me.gv0id.arbalests.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Projectile.class)
public class ProjectileEntityMixin {

    @WrapOperation(
            method  = "onHit",
            at = @At(
                    value = "INVOKE",
                    //? if >=1.21.9 {
                    /*target = "Lnet/minecraft/world/entity/projectile/Projectile;deflect(Lnet/minecraft/world/entity/projectile/ProjectileDeflection;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/EntityReference;Z)Z"
                    *///?} else {
                    target = "Lnet/minecraft/world/entity/projectile/Projectile;deflect(Lnet/minecraft/world/entity/projectile/ProjectileDeflection;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Z)Z"
                    //?}
            )
    )
    //? if >=1.21.9 {
    /*boolean onColisionWrap(Projectile instance, ProjectileDeflection deflection, Entity deflector, net.minecraft.world.entity.EntityReference<Entity> owner, boolean fromAttack, Operation<Boolean> original){
    *///?} else {
    boolean onColisionWrap(Projectile instance, ProjectileDeflection deflection, Entity deflector, Entity owner, boolean fromAttack, Operation<Boolean> original){
    //?}
        // A cosmic disc pays other projectiles no mind (they go on to meet it as anything else); an egg turns it a
        // little, and an end crystal goes off in a cosmic boom
        // (the same for any disc whose halo has broken)
        if (instance instanceof me.gv0id.arbalests.entity.projectile.MusicDiscEntity cosmic && cosmic.isUnstable() && !cosmic.isGhost()) {
            if (!cosmic.level().isClientSide()) {
                if ((Object) this instanceof me.gv0id.arbalests.entity.projectile.EndCrystalProjectileEntity crystal) cosmic.crystalBoom(crystal);
                else if ((Object) this instanceof net.minecraft.world.entity.projectile.ThrownEgg egg) cosmic.eggNudge(egg.getDeltaMovement());
            }
            return false;
        }
        // A disc with a broken halo, a spent one, or one heading home through everything can't be redirected
        if (instance instanceof me.gv0id.arbalests.entity.projectile.MusicDiscEntity hit && (hit.isUnstable() || hit.isSpent() || hit.isGhost())) return false;
        // The projectile that was hit counts as the deflector (vanilla passes the hit entity)
        boolean deflected = original.call(instance, deflection, (Projectile)(Object)this, owner, fromAttack);
        // A disc knocking another projectile away (a disc being knocked away plays it itself)
        if (deflected && (Object)this instanceof me.gv0id.arbalests.entity.projectile.MusicDiscEntity disc
                && !(instance instanceof me.gv0id.arbalests.entity.projectile.MusicDiscEntity)) {
            disc.deflectSound();
            disc.clashRing();
        }
        return deflected;
    }


    /// Arrows pass through a disc whose halo has broken (a cosmic one still knocks them away).
    @org.spongepowered.asm.mixin.injection.Inject(method = "canHitEntity", at = @At("HEAD"), cancellable = true)
    private void arbalests$passBrokenDiscs(Entity entity, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof net.minecraft.world.entity.projectile.AbstractArrow
                && !((Object) this instanceof me.gv0id.arbalests.entity.projectile.MusicDiscEntity)
                && entity instanceof me.gv0id.arbalests.entity.projectile.MusicDiscEntity disc && disc.isUnstable() && !disc.isCosmic()) {
            cir.setReturnValue(false);
        }
    }

    /// Bubbles of a disc in water come from the rendered disc, RENDER_HEIGHT above its position.
    @WrapOperation(method = "addBubbleParticles", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"))
    private void arbalests$discBubbles(net.minecraft.world.level.Level level, net.minecraft.core.particles.ParticleOptions particle,
                                       double x, double y, double z, double dx, double dy, double dz,
                                       com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
        if ((Object) this instanceof me.gv0id.arbalests.entity.projectile.MusicDiscEntity
                && particle == net.minecraft.core.particles.ParticleTypes.BUBBLE) {
            y += me.gv0id.arbalests.entity.projectile.MusicDiscEntity.RENDER_HEIGHT;
        }
        original.call(level, particle, x, y, z, dx, dy, dz);
    }
}
