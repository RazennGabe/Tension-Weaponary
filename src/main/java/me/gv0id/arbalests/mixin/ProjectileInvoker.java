package me.gv0id.arbalests.mixin;

import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/// Lets a cosmic disc make another projectile meet it (Projectile.onHit is protected).
@Mixin(Projectile.class)
public interface ProjectileInvoker {
    @Invoker("onHit")
    void arbalests$onHit(HitResult hitResult);
}
