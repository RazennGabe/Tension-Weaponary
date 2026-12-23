package me.gv0id.arbalests.mixin;

import me.gv0id.arbalests.entity.projectile.SnowProjectileEntity;
import me.gv0id.arbalests.helper.EntityInterface;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityMixin implements EntityInterface {

    /// A Cosmic Disc whose chunk unloads mid-flight goes home through a portal instead of being stuck there.
    @Inject(method = "setRemoved", at = @At("HEAD"))
    private void arbalests$cosmicDiscUnloaded(Entity.RemovalReason reason, CallbackInfo ci) {
        if (reason == Entity.RemovalReason.UNLOADED_TO_CHUNK && (Object) this instanceof me.gv0id.arbalests.entity.projectile.MusicDiscEntity disc) {
            disc.unloadedAway();
        } else if ((reason == Entity.RemovalReason.DISCARDED || reason == Entity.RemovalReason.KILLED)
                && (Object) this instanceof me.gv0id.arbalests.entity.projectile.MusicDiscEntity disc && disc.isCosmicDisc()) {
            me.gv0id.arbalests.entity.projectile.CosmicDiscs.removed(disc);
        }
    }

    @Unique
    boolean tagged;

    @Unique
    boolean justTagged;

    @Override
    public boolean arbalests$isTagged(){
        if (this.level.isClientSide()) {
            return this.tagged;
        }
        return false;
    }

    @Override
    public void arbalests$setTag(boolean b){
        if (this.level.isClientSide()) {
            this.tagged = b;
            this.justTagged = b;
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    public void tick(CallbackInfo ci){
        if (justTagged){
            justTagged = false;
        } else if (tagged) {
            tagged = false;
        }
    }

    @Shadow public abstract boolean onGround();

    @Shadow private Level level;

    @Shadow public abstract Vec3 position();

    @Shadow public abstract Vec3 getDeltaMovement();

    @Shadow public abstract Level level();

    @Shadow public abstract Vec3 getEyePosition();

    @Unique
    public int arbalests_coyoteTime;
    @Unique
    public boolean Arbalest_JumpI;

    //? if >=1.21.2 {
    @Inject(method = "setOnGroundWithMovement(ZZLnet/minecraft/world/phys/Vec3;)V",
            at = @At("TAIL")
    )
    void setMovementInject(boolean onGround, boolean horizontalCollision, Vec3 movement, CallbackInfo ci){
    //?} else {
    /*@Inject(method = "setOnGroundWithMovement(ZLnet/minecraft/world/phys/Vec3;)V",
            at = @At("TAIL")
    )
    void setMovementInject(boolean onGround, Vec3 movement, CallbackInfo ci){
    *///?}

        if (onGround) {
            arbalests_coyoteTime = 0;
        }
        else if (arbalests_coyoteTime > 0){
            arbalests_coyoteTime--;
        }
    }

    @Inject(method = "onExplosionHit", at = @At("TAIL"))
    public void onExplodedBy(@Nullable Entity entity, CallbackInfo ci){
        if ((Entity)(Object)this instanceof LivingEntity livingEntity){
            if (entity instanceof SnowProjectileEntity){
                livingEntity.setTicksFrozen(300);
            }
        }
    }
}
