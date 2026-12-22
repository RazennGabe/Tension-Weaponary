package me.gv0id.arbalests.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Projectile.class)
public class ProjectileEntityMixin {

    /// A disc with its halo broken (a cosmic one too), spent, or heading home can't be hit at all: a player's attack
    /// calls deflect directly (not through hurt), so it is refused here.
    @org.spongepowered.asm.mixin.injection.Inject(method = "deflect", at = @At("HEAD"), cancellable = true)
    private void arbalests$unhittableDisc(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof me.gv0id.arbalests.entity.projectile.MusicDiscEntity disc
                && (disc.isUnstable() || disc.isSpent() || disc.isGhost() || disc.isInert())) {
            cir.setReturnValue(false);
        }
    }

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
        // A snowball slows any disc's spin (and shortens a rainbow or cosmic one's run); it doesn't knock those off
        // their course
        if (instance instanceof me.gv0id.arbalests.entity.projectile.MusicDiscEntity snowed
                && ((Object) this instanceof net.minecraft.world.entity.projectile.Snowball
                    || (Object) this instanceof me.gv0id.arbalests.entity.projectile.SnowProjectileEntity)) {
            if (!snowed.level().isClientSide()) snowed.snowballed();
            if (snowed.isRainbow() || snowed.isCosmic() || snowed.isUnstable()) return false;
        }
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


    /// An arrow meeting a disc whose halo has broken (a cosmic one too) glances off it: it bounces off the disc's
    /// surface, losing some speed, and the disc goes on untouched.
    @org.spongepowered.asm.mixin.injection.Inject(method = "onHit", at = @At("HEAD"), cancellable = true)
    private void arbalests$glanceOffBrokenDiscs(net.minecraft.world.phys.HitResult hitResult, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (!((Object) this instanceof net.minecraft.world.entity.projectile.AbstractArrow arrow)
                || (Object) this instanceof me.gv0id.arbalests.entity.projectile.MusicDiscEntity) return;
        if (!(hitResult instanceof net.minecraft.world.phys.EntityHitResult entityHit)
                || !(entityHit.getEntity() instanceof me.gv0id.arbalests.entity.projectile.MusicDiscEntity disc)
                || !disc.isUnstable() || disc.isGhost()) return;
        net.minecraft.world.phys.Vec3 v = arrow.getDeltaMovement();
        net.minecraft.world.phys.Vec3 n = arrow.position().subtract(disc.getBoundingBox().getCenter());
        n = n.lengthSqr() < 1.0E-6 ? v.reverse().normalize() : n.normalize();
        double into = v.dot(n);
        net.minecraft.world.phys.Vec3 bounced = into < 0.0 ? v.subtract(n.scale(2.0 * into)) : v.reverse();
        arrow.setDeltaMovement(bounced.scale(GLANCE_KEEP));
        if (!arrow.level().isClientSide()) disc.deflectSound();
        ci.cancel();
    }

    /// Share of its speed an arrow keeps glancing off a disc.
    private static final double GLANCE_KEEP = 0.5;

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
