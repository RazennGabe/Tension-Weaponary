package me.gv0id.arbalests.entity.projectile;

import me.gv0id.arbalests.util.Compat;
import me.gv0id.arbalests.entity.ModEntityType;
import me.gv0id.arbalests.particle.ModParticles;
import me.gv0id.arbalests.particle.RecisableTrailParticleEffect;
import me.gv0id.arbalests.particle.TrailParticleEffect;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.entity.projectile.windcharge.WindCharge;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SimpleExplosionDamageCalculator;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import java.util.Optional;
import java.util.function.Function;

public class SnowProjectileEntity extends ThrowableItemProjectile {
    private static final float ICE_KNOCKBACK_POWER = 3.0F;
    private final float ICE_EXPLOSION_POWER = 2.0F;
    private static SimpleExplosionDamageCalculator EXPLOSION_BEHAVIOR = new SimpleExplosionDamageCalculator(
                false, true, Optional.of(ICE_KNOCKBACK_POWER), BuiltInRegistries.BLOCK.get(BlockTags.BLOCKS_WIND_CHARGE_EXPLOSIONS).map(Function.identity())
            );
    private Entity lastDeflectedEntity;
    private Vec3 previousEyePos;
    private Vec3 previousPreviousEyePos;
    private int trailIndex = 0;

    public SnowProjectileEntity(EntityType<? extends SnowProjectileEntity> entityType, Level world) {
        super(entityType, world);
    }

    public SnowProjectileEntity(Level world, LivingEntity owner, ItemStack stack) {
        //? if >=1.21.2 {
        super(ModEntityType.CUSTOM_SNOWBALL, owner, world, stack);
        //?} else {
        /*super(ModEntityType.CUSTOM_SNOWBALL, owner, world);
        this.setItem(stack);
        *///?}
    }

    public SnowProjectileEntity(Level world, double x, double y, double z, ItemStack stack) {
        //? if >=1.21.2 {
        super(ModEntityType.CUSTOM_SNOWBALL, x, y, z, world, stack);
        //?} else {
        /*super(ModEntityType.CUSTOM_SNOWBALL, x, y, z, world);
        this.setItem(stack);
        *///?}
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 p = this.getEyePosition();
        for (int i = 0; i < 3; i++) {
            Vec3 r = new Vec3(
                    Mth.lerp(this.random.nextDouble(), -0.6, 0.6),
                    Mth.lerp(this.random.nextDouble(), -0.6, 0.6),
                    Mth.lerp(this.random.nextDouble(), -0.6, 0.6)
            );
            float velR = (float) Mth.lerp(this.random.nextDouble(), -2F, 0F);
            Vec3 velocity = this.getDeltaMovement().scale(velR);
            this.level().addParticle(ModParticles.SNOW_FLAKE, p.x + (r.x * 0.5) + velocity.x  , p.y + (r.y * 0.5) + velocity.y, p.z + (r.z * 0.5) + velocity.z,r.x * 0.5,r.y * 0.5,r.z * 0.5);
        }

        if (this.previousEyePos == null){
            previousEyePos = this.getEyePosition().subtract(this.getDeltaMovement().normalize());
        }
        if (this.previousPreviousEyePos == null){
            previousPreviousEyePos = this.previousEyePos.subtract(this.getDeltaMovement().normalize());
        }

        if (this.tickCount > 1){
            this.level().addParticle(
                    RecisableTrailParticleEffect.create(
                            ModParticles.EXPERIMENTAL_TRAIL, ARGB.colorFromFloat(1F,0.9F,0.9F,1F),
                            10, 1F,
                            this.previousEyePos, this.previousPreviousEyePos,
                            trailIndex++
                    ), this.getEyePosition().x, this.getEyePosition().y,this.getEyePosition().z,0,0,0
            );
        }

        this.previousPreviousEyePos = this.previousEyePos;
        this.previousEyePos = this.getEyePosition();
    }

    @Override
    protected ProjectileDeflection hitTargetOrDeflectSelf(HitResult hitResult) {
        if (hitResult.getType() == HitResult.Type.ENTITY) {
            EntityHitResult entityHitResult = (EntityHitResult)hitResult;
            Entity entity = entityHitResult.getEntity();



            if (entity instanceof WindGaleEntity|| entity instanceof WindCharge){
                iceExplosion(entity.position(),this);
                entity.discard();
            }

            ProjectileDeflection projectileDeflection = entity.deflection(this);
            if (projectileDeflection != ProjectileDeflection.NONE) {
                if (entity != this.lastDeflectedEntity && Compat.deflect(this, projectileDeflection, entity, this.getOwner(), false)) {
                    this.lastDeflectedEntity = entity;
                }

                return projectileDeflection;
            }
        } else if (this.shouldBounceOnWorldBorder() && hitResult instanceof BlockHitResult blockHitResult && blockHitResult.isWorldBorderHit()) {
            ProjectileDeflection projectileDeflection2 = ProjectileDeflection.REVERSE;
            if (Compat.deflect(this, projectileDeflection2, null, this.getOwner(), false)) {
                this.setDeltaMovement(this.getDeltaMovement().scale(0.2));
                return projectileDeflection2;
            }
        }

        this.onHit(hitResult);
        return ProjectileDeflection.NONE;
    }

    public void iceExplosion(Vec3 pos, Entity entity){
        Compat.explode(
                        this.level(),
                        entity,
                        null,
                        EXPLOSION_BEHAVIOR,
                        pos.x(),
                        pos.y(),
                        pos.z(),
                        ICE_EXPLOSION_POWER,
                        false,
                        Level.ExplosionInteraction.TRIGGER,
                        ModParticles.SNOW_GUST_EMITTER,
                        ModParticles.SNOW_GUST_EMITTER,
                        SoundEvents.WIND_CHARGE_BURST
                );
        entity.discard();
    }


    @Override
    protected Item getDefaultItem() {
        return Items.SNOWBALL;
    }

    private ParticleOptions getParticleParameters() {
        ItemStack itemStack = this.getItem();
        return (ParticleOptions)(itemStack.isEmpty() ? ParticleTypes.ITEM_SNOWBALL : Compat.itemParticle(itemStack));
    }

    @Override
    public void handleEntityEvent(byte status) {
        if (status == EntityEvent.DEATH) {
            ParticleOptions particleEffect = this.getParticleParameters();

            for (int i = 0; i < 8; i++) {
                this.level().addParticle(particleEffect, this.getX(), this.getY(), this.getZ(), 0.0, 0.0, 0.0);
            }
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult entityHitResult) {
        super.onHitEntity(entityHitResult);
        Entity entity = entityHitResult.getEntity();

        if (entity != this.getOwner()){
            int f = entity.isFullyFrozen() ? (int) Math.min(400, entity.getTicksFrozen() * 2) : 200;
            int i = (entity.isFullyFrozen() ? 2 : 1 ) * (entity instanceof Blaze ? 5 : 2);
            entity.clearFire();
            entity.push(this.getDeltaMovement().scale(0.2));
            entity.setTicksFrozen(f);
            entity.hurt(this.damageSources().thrown(this, this.getOwner()), (float)i);
        }

    }

    @Override
    protected void onHit(HitResult hitResult) {
        super.onHit(hitResult);
        if (!this.level().isClientSide()) {
            this.level().broadcastEntityEvent(this, EntityEvent.DEATH);
            this.discard();
        }
    }
}
