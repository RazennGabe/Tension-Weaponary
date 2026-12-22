package me.gv0id.arbalests.mixin;

import me.gv0id.arbalests.entity.ModEntityType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Objects;

@Mixin(AbstractArrow.class)
public abstract class PersistentProjectileEntityMixin extends Projectile {

    public PersistentProjectileEntityMixin(EntityType<? extends Projectile> entityType, Level world) {
        super(entityType, world);
    }

    @Shadow
    private void setPierceLevel(byte level){
    }
    @Shadow
    public byte getPierceLevel(){
        return (byte) 50;
    }

    @Shadow
    protected EntityHitResult findHitEntity(Vec3 currentPosition, Vec3 nextPosition) {
        return null;
    }


    @Inject(method = "Lnet/minecraft/world/entity/projectile/AbstractArrow;<init>(Lnet/minecraft/world/entity/EntityType;DDDLnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)V", at = @At("TAIL"))
    private void arbalests$init(EntityType type, double x, double y, double z, Level world, ItemStack stack, ItemStack weapon, CallbackInfo ci) {
        if (type == ModEntityType.SONIC_BOOM_PROJECTILE) {
            setPierceLevel((byte) 50);
        }
    }

    // On 1.21.1 arrows move inside tick(): there the sonic boom ignores block collisions instead.

    //? if >=1.21.2 {
    @Inject( method = "Lnet/minecraft/world/entity/projectile/AbstractArrow;stepMoveAndHit(Lnet/minecraft/world/phys/BlockHitResult;)V", at = @At("HEAD"), cancellable = true)
    private void arbalests$onBlockCollision(BlockHitResult blockHitResult, CallbackInfo ci) {
        if (((Object) this) instanceof AbstractArrow) {
            if (((AbstractArrow) (Object) this).getType() == ModEntityType.SONIC_BOOM_PROJECTILE) {
                ci.cancel();

                Vec3 endPos = this.position().add(this.getDeltaMovement());
                while (this.isAlive()) {
                    Vec3 vec3d = this.position();
                    EntityHitResult entityHitResult = this.findHitEntity(vec3d, endPos);
                    Vec3 vec3d2 = ((HitResult) Objects.requireNonNullElse(entityHitResult, blockHitResult)).getLocation();
                    this.setPos(vec3d2);
                    this.applyEffectsFromBlocks(vec3d, vec3d2);
                    if (this.portalProcess != null && this.portalProcess.isInsidePortalThisTick()) {
                        this.handlePortal();
                    }

                    if (entityHitResult == null) {
                        if (this.isAlive() && blockHitResult.getType() != HitResult.Type.MISS) {
                            this.hitTargetOrDeflectSelf(blockHitResult);
                            //? if >=1.21.11 {
                            /*this.needsSync = true;
                            *///?} else {
                            this.hasImpulse = true;
                            //?}
                        }
                        break;
                    } else if (this.isAlive() && !this.noPhysics) {
                        ProjectileDeflection projectileDeflection = this.hitTargetOrDeflectSelf(entityHitResult);
                        //? if >=1.21.11 {
                        /*this.needsSync = true;
                        *///?} else {
                        this.hasImpulse = true;
                        //?}
                        if (this.getPierceLevel() > 0 && projectileDeflection == ProjectileDeflection.NONE) {
                            continue;
                        }
                        break;
                    }
                }
            }
        }
    }
    //?} else {
    /*@com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;clip(Lnet/minecraft/world/level/ClipContext;)Lnet/minecraft/world/phys/BlockHitResult;"))
    private BlockHitResult arbalests$passThroughBlocks(Level level, net.minecraft.world.level.ClipContext context,
                                                      com.llamalad7.mixinextras.injector.wrapoperation.Operation<BlockHitResult> original) {
        if (this.getType() == ModEntityType.SONIC_BOOM_PROJECTILE) {
            Vec3 end = context.getTo();
            return BlockHitResult.miss(end, net.minecraft.core.Direction.getNearest(end.x, end.y, end.z), net.minecraft.core.BlockPos.containing(end));
        }
        return original.call(level, context);
    }

    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/shapes/VoxelShape;"))
    private net.minecraft.world.phys.shapes.VoxelShape arbalests$neverInGround(net.minecraft.world.level.block.state.BlockState state,
                                                                              net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos,
                                                                              com.llamalad7.mixinextras.injector.wrapoperation.Operation<net.minecraft.world.phys.shapes.VoxelShape> original) {
        return this.getType() == ModEntityType.SONIC_BOOM_PROJECTILE ? net.minecraft.world.phys.shapes.Shapes.empty() : original.call(state, level, pos);
    }
    *///?}

    /// Bubbles of a disc in water come from the rendered disc, RENDER_HEIGHT above its position.
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = {"tick", "addBubbleParticles"}, require = 0, at = @At(value = "INVOKE",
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
