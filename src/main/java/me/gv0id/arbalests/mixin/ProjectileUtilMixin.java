package me.gv0id.arbalests.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import me.gv0id.arbalests.entity.projectile.MusicDiscEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/// Copper Discs are easier to hit with projectiles, and hit them more easily: between a disc and another projectile,
/// the one being hit counts as MusicDiscEntity.PROJECTILE_HIT_MARGIN bigger across and PROJECTILE_HIT_MARGIN_TALL
/// up and down (mobs and blocks are not
/// affected).
@Mixin(ProjectileUtil.class)
public class ProjectileUtilMixin {

    @WrapOperation(
            method = "getEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getBoundingBox()Lnet/minecraft/world/phys/AABB;")
    )
    private static AABB arbalests$widerDiscHitbox(Entity candidate, Operation<AABB> original, @Local(argsOnly = true) Entity mover) {
        AABB box = original.call(candidate);
        boolean discAndProjectile = candidate instanceof MusicDiscEntity && mover instanceof Projectile
                || mover instanceof MusicDiscEntity && candidate instanceof Projectile;
        return discAndProjectile ? box.inflate(MusicDiscEntity.PROJECTILE_HIT_MARGIN, MusicDiscEntity.PROJECTILE_HIT_MARGIN_TALL, MusicDiscEntity.PROJECTILE_HIT_MARGIN) : box;
    }
}
