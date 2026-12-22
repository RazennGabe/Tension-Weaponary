package me.gv0id.arbalests.entity.projectile;

import me.gv0id.arbalests.util.Compat;
import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.effect.ModEffects;
import me.gv0id.arbalests.entity.ModEntityType;
import me.gv0id.arbalests.item.custom.CopperDiscItem;
import me.gv0id.arbalests.particle.ModParticles;
import me.gv0id.arbalests.particle.RecisableTrailParticleEffect;
import me.gv0id.arbalests.particle.TrailParticleEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Endermite;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.windcharge.BreezeWindCharge;
import net.minecraft.world.entity.projectile.windcharge.WindCharge;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SimpleExplosionDamageCalculator;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

public class CustomEnderPearlEntity extends ThrownEnderpearl{
    private static final float ENDER_KNOCKBACK_POWER = 3.0F;
    private final float ENDER_EXPLOSION_POWER = 2.0F;
    private static final SimpleExplosionDamageCalculator EXPLOSION_BEHAVIOR = new SimpleExplosionDamageCalculator(
            true, false, Optional.of(ENDER_KNOCKBACK_POWER), BuiltInRegistries.BLOCK.get(BlockTags.BLOCKS_WIND_CHARGE_EXPLOSIONS).map(Function.identity())
    );

    Vec3 previousPreviousEyePos;
    Vec3 previousEyePos;
    int trailIndex = 0;

    public CustomEnderPearlEntity(EntityType<? extends ThrownEnderpearl> entityType, Level world) {
        super(entityType, world);
    }

    public CustomEnderPearlEntity(Level world, LivingEntity owner, ItemStack stack) {
        super(ModEntityType.CUSTOM_ENDER_PEARL,world);
        this.setOwner(owner);
        this.setItem(stack);
        this.setPos(owner.getX(), owner.getEyeY() - 0.1F, owner.getZ());
    }

    protected Entity hitEntity = null;

    @Override
    public void tick() {
        super.tick();
        spawnParticles();
    }

    private void spawnParticles() {
        Vec3 p = this.getEyePosition();
        for (int i = 0; i < (int) Mth.lerp(this.random.nextDouble(), 2, 4); i++) {
            Vec3 r = new Vec3(
                    Mth.lerp(this.random.nextDouble(), -0.6, 0.6),
                    Mth.lerp(this.random.nextDouble(), -0.6, 0.6),
                    Mth.lerp(this.random.nextDouble(), -0.6, 0.6)
            );
            float velR = (float) Mth.lerp(this.random.nextDouble(), -2F, 0F);
            Vec3 velocity = this.getDeltaMovement().scale(velR);
            this.level().addParticle(ModParticles.COSMIC_SPARK, p.x + (r.x * 0.5) + velocity.x  , p.y + (r.y * 0.5) + velocity.y, p.z + (r.z * 0.5) + velocity.z,r.x,r.y,r.z);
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
                            ModParticles.EXPERIMENTAL_TRAIL, ARGB.colorFromFloat(1F,0.203F,0.6F,0.533F),
                            10, 1,
                            this.previousEyePos, this.previousPreviousEyePos,
                            trailIndex++
                    ), this.getEyePosition().x, this.getEyePosition().y,this.getEyePosition().z,0,0,0
            );
        }

        this.previousPreviousEyePos = this.previousEyePos;
        this.previousEyePos = this.getEyePosition();
    }

    @Override
    protected void onHitEntity(EntityHitResult entityHitResult) {

        this.hitEntity = entityHitResult.getEntity();
        super.onHitEntity(entityHitResult);
        entityHitResult.getEntity().hurt(this.damageSources().thrown(this, this.getOwner()), 0.0F);
    }

    @Override
    protected void onHit(HitResult hitResult) {
        projectileOnCollision(hitResult);

        for (int i = 0; i < 32; i++) {
            this.level()
                    .addParticle(
                            ParticleTypes.PORTAL, this.getX(), this.getY() + this.random.nextDouble() * 2.0, this.getZ(), this.random.nextGaussian(), 0.0, this.random.nextGaussian()
                    );
        }

        if (this.level() instanceof ServerLevel serverWorld && !this.isRemoved()) {
            Entity entity = this.getOwner();
            Entity swap = this.hitEntity;

            Vec3 shooterPos = new Vec3(this.xOld, this.yOld, this.zOld);
            Vec3 swapPos = entity.position();
            Vec3 targetVel = entity.getDeltaMovement();
            Vec3 shooterVel = entity.getDeltaMovement();
            Vec3 explosionPos = Vec3.ZERO;
            if (swap != null){
                shooterVel = swap.getDeltaMovement();
                shooterPos = swap.position();

                explosionPos = shooterPos.add(this.getDeltaMovement().normalize().reverse());
            }

            if (entity != null && isAllowedToTeleportOwner(entity, serverWorld)) {
                if (entity.isPassenger()) {
                    entity.unRide();
                }

                teleportShooter(entity,serverWorld,shooterVel,shooterPos,1.0F);
                if (swap != null){
                    teleportTarget(swap,serverWorld,targetVel,swapPos, explosionPos,3.0F,
                            entity instanceof LivingEntity livingEntity && (livingEntity.getEffect(ModEffects.STRAFE) != null));
                }
                this.discard();
                return;
            }

            this.discard();
            return;
        }
    }


    private void teleportTarget(Entity target, ServerLevel serverWorld, Vec3 targetVel, Vec3 teleportPos, Vec3 explosionPos, float damage, boolean strafe ){
        if (target instanceof ServerPlayer serverPlayerEntity) {
            if (this.isOnPortalCooldown()) {
                target.setPortalCooldown();
            }

            ServerPlayer serverPlayerEntity2 = Compat.teleportKeepMotion(serverPlayerEntity, serverWorld, teleportPos) instanceof ServerPlayer moved ? moved : null;
            if (serverPlayerEntity2 != null) {
                serverPlayerEntity2.resetFallDistance();
                serverPlayerEntity2.resetCurrentImpulseContext();
                Compat.hurt(serverPlayerEntity2, Compat.level(serverPlayerEntity), this.damageSources().enderPearl(), damage);
                if (strafe){
                    serverPlayerEntity2.addEffect(new MobEffectInstance(ModEffects.STRAFE,5,0,true,true,true));
                }
            }
            this.playSound(serverWorld, teleportPos);
        }else {
            Entity entity2 = Compat.teleport(target, serverWorld, teleportPos, targetVel, target.getYRot(), target.getXRot());
            if (entity2 != null) {
                entity2.resetFallDistance();
            }
            if (entity2 instanceof WindGaleEntity || entity2 instanceof WindCharge || entity2 instanceof BreezeWindCharge){
                enderExplosion(explosionPos,entity2);
                playEndExplosionSound(serverWorld,teleportPos);
            }
            else if (entity2 instanceof EndCrystalProjectileEntity endCrystalProjectileEntity){
                DamageSource damageSource = this.damageSources().explosion(this, this.getOwner());
                endCrystalProjectileEntity.cosmicExplosion(damageSource, this);
            }
            if (strafe && entity2 instanceof LivingEntity livingEntity){
                livingEntity.addEffect(new MobEffectInstance(ModEffects.STRAFE,5,0,true,true,true));
            }

            this.playSound(serverWorld, teleportPos);
        }

    }

    public void enderExplosion(Vec3 pos, Entity entity){
        Compat.explode(
                        this.level(),
                        entity,
                        null,
                        EXPLOSION_BEHAVIOR,
                        pos.x(),
                        pos.y(),
                        pos.z(),
                        ENDER_EXPLOSION_POWER,
                        false,
                        Level.ExplosionInteraction.TRIGGER,
                        ModParticles.ENDER_GUST_EMITTER,
                        ModParticles.ENDER_GUST_EMITTER,
                        SoundEvents.WIND_CHARGE_BURST
                );
        entity.discard();
    }

    private void teleportShooter(Entity entity, ServerLevel serverWorld, Vec3 shooterVel, Vec3 teleportPos, float damage){
        if (entity instanceof ServerPlayer serverPlayerEntity) {
            if (serverPlayerEntity.connection.isAcceptingMessages()) {
                if (this.random.nextFloat() < 0.05F && Compat.doMobSpawning(serverWorld)) {
                    Endermite endermiteEntity = Compat.create(EntityType.ENDERMITE, serverWorld);
                    if (endermiteEntity != null) {
                        Compat.snapTo(endermiteEntity, entity.getX(), entity.getY(), entity.getZ(), entity.getYRot(), entity.getXRot());
                        serverWorld.addFreshEntity(endermiteEntity);
                    }
                }

                if (this.isOnPortalCooldown()) {
                    entity.setPortalCooldown();
                }

                ServerPlayer serverPlayerEntity2 = Compat.teleportKeepMotion(serverPlayerEntity, serverWorld, teleportPos) instanceof ServerPlayer moved ? moved : null;
                if (serverPlayerEntity2 != null) {
                    serverPlayerEntity2.resetFallDistance();
                    serverPlayerEntity2.resetCurrentImpulseContext();
                    Compat.hurt(serverPlayerEntity2, Compat.level(serverPlayerEntity), this.damageSources().enderPearl(), damage);
                }

                this.playSound(serverWorld, teleportPos);
            }
        } else {
            Entity entity2 = Compat.teleport(entity, serverWorld, teleportPos, shooterVel, entity.getYRot(), entity.getXRot());
            if (entity2 != null) {
                entity2.resetFallDistance();
            }

            this.playSound(serverWorld, teleportPos);
        }
    }

    private static boolean isAllowedToTeleportOwner(Entity entity, Level world) {
        if (entity.level().dimension() == world.dimension()) {
            return !(entity instanceof LivingEntity livingEntity) ? entity.isAlive() : livingEntity.isAlive() && !livingEntity.isSleeping();
        } else {
            return entity.canUsePortal(true);
        }
    }

    private void playSound(Level world, Vec3 pos) {
        world.playSound(null, pos.x, pos.y, pos.z, SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS);
    }
    private void playEndExplosionSound(Level world, Vec3 pos) {
        world.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENDER_CHEST_OPEN, SoundSource.PLAYERS);
    }

    protected void projectileOnCollision(HitResult hitResult) {
        HitResult.Type type = hitResult.getType();
        if (type == HitResult.Type.ENTITY) {
            EntityHitResult entityHitResult = (EntityHitResult)hitResult;
            Entity entity = entityHitResult.getEntity();
            if (Compat.isType(entity, EntityTypeTags.REDIRECTABLE_PROJECTILE) && entity instanceof Projectile projectileEntity) {
                Compat.deflect(projectileEntity, ProjectileDeflection.AIM_DEFLECT, this.getOwner(), this.getOwner(), true);
            }

            this.onHitEntity(entityHitResult);
            this.level().gameEvent(GameEvent.PROJECTILE_LAND, hitResult.getLocation(), GameEvent.Context.of(this, null));
        } else if (type == HitResult.Type.BLOCK) {
            BlockHitResult blockHitResult = (BlockHitResult)hitResult;
            this.onHitBlock(blockHitResult);
            BlockPos blockPos = blockHitResult.getBlockPos();
            this.level().gameEvent(GameEvent.PROJECTILE_LAND, blockPos, GameEvent.Context.of(this, this.level().getBlockState(blockPos)));
        }
    }

}
