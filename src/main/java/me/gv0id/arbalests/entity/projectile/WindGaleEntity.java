package me.gv0id.arbalests.entity.projectile;

import me.gv0id.arbalests.util.SaveData;
import me.gv0id.arbalests.util.Compat;
import me.gv0id.arbalests.entity.ModEntityType;
import me.gv0id.arbalests.particle.ModParticles;
import me.gv0id.arbalests.particle.RecisableTrailParticleEffect;
import me.gv0id.arbalests.particle.TrailParticleEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SimpleExplosionDamageCalculator;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.function.Function;

public class WindGaleEntity extends AbstractWindGaleEntity {
    
    private float KNOCKBACK_POWER = 1.0F;
    private float EXPLOSION_POWER = 3.0F;
    private static final float MAX_RENDER_DISTANCE_WHEN_NEWLY_SPAWNED = Mth.square(3.5F);
    private int deflectCooldown = 5;

    private final float ICE_KNOCKBACK_POWER = 3.0F;
    private final float ICE_EXPLOSION_POWER = 2.0F;

    // Experimental Shit
    private Vec3 previousPreviousEyePos;
    private Vec3 previousEyePos;
    private int trailIndex = 0;

    public ExplosionDamageCalculator EXPLOSION_BEHAVIOR = new SimpleExplosionDamageCalculator(
            true, false, Optional.of(KNOCKBACK_POWER), BuiltInRegistries.BLOCK.get(BlockTags.BLOCKS_WIND_CHARGE_EXPLOSIONS).map(Function.identity())
    );
    
    public WindGaleEntity(EntityType<? extends AbstractWindGaleEntity> entityType, Level world) {
        super(entityType, world);
    }

    public WindGaleEntity(Player player, Level world, double x, double y, double z) {
        super(ModEntityType.WIND_GALE, world, player, x, y, z);
    }

    public WindGaleEntity( Level world, double x, double y, double z, Vec3 velocity,float knockback,float explosionPower) {
        super(ModEntityType.WIND_GALE, x, y, z, velocity, world);
        KNOCKBACK_POWER = knockback;
        EXPLOSION_POWER = explosionPower;
        previousEyePos = this.position().subtract(velocity.normalize());
        previousPreviousEyePos = this.previousEyePos.subtract(velocity.normalize());
    }

    public WindGaleEntity(Entity owner, Level world, double x, double y, double z, Vec3 velocity,float knockback,float explosionPower) {
        super(owner,ModEntityType.WIND_GALE, x, y, z, velocity, world);
        KNOCKBACK_POWER = knockback;
        EXPLOSION_POWER = explosionPower;

    }

    public WindGaleEntity(Level world, double x, double y, double z, Vec3 velocity) {
        super(ModEntityType.WIND_GALE, x, y, z, velocity, world);
    }

    //? if >=1.21.11 {
    /*@Override
    protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput output) {
        super.addAdditionalSaveData(output);
        this.saveExtra(SaveData.of(output));
    }

    @Override
    protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput input) {
        super.readAdditionalSaveData(input);
        this.loadExtra(SaveData.of(input));
    }
    *///?} else {
    @Override
    public void addAdditionalSaveData(CompoundTag nbt) {
        super.addAdditionalSaveData(nbt);
        this.saveExtra(SaveData.of(nbt, this.registryAccess()));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag nbt) {
        super.readAdditionalSaveData(nbt);
        this.loadExtra(SaveData.of(nbt, this.registryAccess()));
    }
    //?}

    private void saveExtra(SaveData data) {
        data.putFloat("knockback", KNOCKBACK_POWER);
        data.putFloat("power", EXPLOSION_POWER);
    }

    private void loadExtra(SaveData data) {
        KNOCKBACK_POWER = data.getFloat("knockback", KNOCKBACK_POWER);
        EXPLOSION_POWER = data.getFloat("power", EXPLOSION_POWER);
    }


    @Override
    protected void onHit(HitResult hitResult) {
        HitResult.Type type = hitResult.getType();
        if (type == HitResult.Type.ENTITY) {
            EntityHitResult entityHitResult = (EntityHitResult)hitResult;
            Entity entity = entityHitResult.getEntity();

            if (entity instanceof SnowProjectileEntity){
                this.iceExplosion(this.position(),entity);
                this.discard();
            }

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

    @Override
    protected ProjectileDeflection hitTargetOrDeflectSelf(HitResult hitResult) {
        if (hitResult.getType() == HitResult.Type.ENTITY) {
            EntityHitResult entityHitResult = (EntityHitResult)hitResult;
            Entity entity = entityHitResult.getEntity();

            if (entity instanceof SnowProjectileEntity){
                this.iceExplosion(this.position(),entity);
                this.discard();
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

    @Override
    public void tick() {
        super.tick();
        if (this.deflectCooldown > 0) {
            this.deflectCooldown--;
        }

        Vec3 p = this.getEyePosition();
        for (int i = 0; i < 3; i++) {
            Vec3 r = new Vec3(
                    Mth.lerp(this.random.nextDouble(), -0.6, 0.6),
                    Mth.lerp(this.random.nextDouble(), -0.6, 0.6),
                    Mth.lerp(this.random.nextDouble(), -0.6, 0.6)
            );
            float velR = (float) Mth.lerp(this.random.nextDouble(), -2F, 0F);
            Vec3 velocity = this.getDeltaMovement().scale(velR);
            this.level().addParticle(ParticleTypes.SMALL_GUST, p.x + (r.x * 0.5) + velocity.x  , p.y + (r.y * 0.5) + velocity.y, p.z + (r.z * 0.5) + velocity.z,r.x * 0.5,r.y * 0.5,r.z * 0.5);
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
                            ModParticles.EXPERIMENTAL_TRAIL, ARGB.colorFromFloat(1F,0.75F,0.75F,1F),
                            10, 1F,
                            this.previousEyePos, this.previousPreviousEyePos,
                            trailIndex++
                    ), this.position().x, this.position().y,this.position().z,0,0,0
            );
        }

        this.previousPreviousEyePos = this.previousEyePos;
        this.previousEyePos = this.getEyePosition();
    }

    @Override
    public boolean canCollideWith(Entity other) {
        return other instanceof AbstractWindGaleEntity ? false : super.canCollideWith(other);
    }

    @Override
    //? if >=1.21.11 {
    /*public boolean deflect(ProjectileDeflection deflection, @Nullable Entity deflector, @Nullable net.minecraft.world.entity.EntityReference<Entity> owner, boolean fromAttack) {
    *///?} else {
    public boolean deflect(ProjectileDeflection deflection, @Nullable Entity deflector, @Nullable Entity owner, boolean fromAttack) {
    //?}
        return this.deflectCooldown > 0 ? false : super.deflect(deflection, deflector, owner, fromAttack);
    }


    @Override
    public void createExplosion(Vec3 pos) {
        EXPLOSION_BEHAVIOR = new SimpleExplosionDamageCalculator(
                true, false, Optional.of(KNOCKBACK_POWER), BuiltInRegistries.BLOCK.get(BlockTags.BLOCKS_WIND_CHARGE_EXPLOSIONS).map(Function.identity())
        );
        Compat.explode(
                        this.level(),
                        this,
                        null,
                        EXPLOSION_BEHAVIOR,
                        pos.x(),
                        pos.y(),
                        pos.z(),
                        EXPLOSION_POWER,
                        false,
                        Level.ExplosionInteraction.TRIGGER,
                        ParticleTypes.GUST_EMITTER_SMALL,
                        ParticleTypes.GUST_EMITTER_LARGE,
                        SoundEvents.WIND_CHARGE_BURST
                );
    }

    @Override
    public void iceExplosion(Vec3 pos, Entity entity){
        EXPLOSION_BEHAVIOR = new SimpleExplosionDamageCalculator(
                false, true, Optional.of(ICE_KNOCKBACK_POWER), BuiltInRegistries.BLOCK.get(BlockTags.BLOCKS_WIND_CHARGE_EXPLOSIONS).map(Function.identity())
        );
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
    public boolean shouldRenderAtSqrDistance(double distance) {
        return this.tickCount < 2 && distance < (double)MAX_RENDER_DISTANCE_WHEN_NEWLY_SPAWNED ? false : super.shouldRenderAtSqrDistance(distance);
    }
}
