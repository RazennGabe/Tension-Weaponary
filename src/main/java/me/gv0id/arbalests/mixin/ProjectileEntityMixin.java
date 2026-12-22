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
        // The projectile that was hit counts as the deflector (vanilla passes the hit entity)
        boolean deflected = original.call(instance, deflection, (Projectile)(Object)this, owner, fromAttack);
        // A disc knocking another projectile away (a disc being knocked away plays it itself)
        if (deflected && (Object)this instanceof me.gv0id.arbalests.entity.projectile.MusicDiscEntity disc
                && !(instance instanceof me.gv0id.arbalests.entity.projectile.MusicDiscEntity)) {
            disc.projectileDeflectSound();
        }
        return deflected;
    }

}
