package me.gv0id.arbalests.entity.projectile;

import me.gv0id.arbalests.util.SaveData;
import me.gv0id.arbalests.util.Compat;
import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.entity.ModEntityType;
import me.gv0id.arbalests.particle.ModParticles;
import me.gv0id.arbalests.particle.RecisableTrailParticleEffect;
import me.gv0id.arbalests.particle.TrailParticleEffect;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.windcharge.WindCharge;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SimpleExplosionDamageCalculator;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import java.util.Optional;
import java.util.function.Function;

public class CustomFireBallEntity extends Fireball {
    private float EXPLOSION_POWER = 1;
    private float KNOCKBACK_POWER = 1.0F;
    private float FIRE_EXPLOSION_POWER = 4;
    private float FIRE_KNOCKBACK_POWER = 5.0F;
    public ExplosionDamageCalculator EXPLOSION_BEHAVIOR = new SimpleExplosionDamageCalculator(
            true,
            false,
            Optional.of(KNOCKBACK_POWER),
            BuiltInRegistries.BLOCK.get(BlockTags.BLOCKS_WIND_CHARGE_EXPLOSIONS).map(Function.identity())
    );

    private Entity lastDeflectedEntity;
    private Vec3 previousEyePos;
    private Vec3 previousPreviousEyePos;
    private int trailIndex = 0;

    public CustomFireBallEntity(EntityType<? extends CustomFireBallEntity> entityType, Level world) {
        super(entityType, world);
    }

    public CustomFireBallEntity(Level world, LivingEntity owner, Vec3 velocity, int explosionPower) {
        super(ModEntityType.CUSTOM_FIREBALL, owner, velocity, world);
        this.EXPLOSION_POWER = explosionPower;
    }

    public CustomFireBallEntity(Entity owner, Level world, double x, double y, double z, Vec3 velocity,float knockback,float explosionPower) {
        super(ModEntityType.CUSTOM_FIREBALL, x, y, z, velocity, world);
        this.setOwner(owner);
        Compat.snapTo(this, x, y, z, this.getYRot(), this.getXRot());
        this.reapplyPosition();
        KNOCKBACK_POWER = knockback;
        EXPLOSION_POWER = explosionPower;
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
            this.level().addParticle(ParticleTypes.SMALL_FLAME, p.x + (r.x * 0.5) + velocity.x  , p.y + (r.y * 0.5) + velocity.y, p.z + (r.z * 0.5) + velocity.z,r.x * 0.1,r.y * 0.1,r.z * 0.1);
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
                            ModParticles.EXPERIMENTAL_TRAIL, ARGB.colorFromFloat(1F,0.9F,0.4F,0F),
                            15, 2F,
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
                fireExplosion(entity.position(),this);
                entity.discard();
                this.discard();
                return ProjectileDeflection.NONE;
            }
            else if (entity instanceof EndCrystalProjectileEntity endCrystalProjectileEntity){
                DamageSource damageSource = this.damageSources().explosion(this, this.getOwner());
                endCrystalProjectileEntity.fireExplosion(damageSource, this);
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
    protected void onHit(HitResult hitResult) {
        super.onHit(hitResult);
        if (this.level() instanceof ServerLevel serverWorld) {
            EXPLOSION_BEHAVIOR = new SimpleExplosionDamageCalculator(
                    true,
                    true,
                    Optional.of(KNOCKBACK_POWER),
                    BuiltInRegistries.BLOCK.get(BlockTags.BLOCKS_WIND_CHARGE_EXPLOSIONS).map(Function.identity())
            );



            Vec3 vec3d = this.position();
            float pow = this.EXPLOSION_POWER;
            SimpleParticleType simpleParticleType = ParticleTypes.EXPLOSION;
            SimpleParticleType simpleParticleType1 = ParticleTypes.EXPLOSION_EMITTER;
            Level.ExplosionInteraction explosionSourceType = Level.ExplosionInteraction.TRIGGER;

            if (hitResult.getType() == HitResult.Type.ENTITY ){
                Entity entity = ((EntityHitResult) hitResult).getEntity();
                if (!entity.onGround() && !entity.isInWater()){
                    serverWorld.sendParticles(ModParticles.LIGHT_FLASH, vec3d.x,vec3d.y,vec3d.z,1,0,0,0,0);
                    simpleParticleType = simpleParticleType1 = ModParticles.RED_BOOM;
                    Vec3 vec3d1 = entity.getDeltaMovement();
                    entity.setDeltaMovement(vec3d1.x,Math.max(0, vec3d1.y),vec3d1.z);
                    pow *= 1.5F;
                    explosionSourceType = Level.ExplosionInteraction.TNT;
                    EXPLOSION_BEHAVIOR = null;

                    Holder<SoundEvent> registryEntry = Holder.direct(SoundEvents.TOTEM_USE);
                    for (ServerPlayer serverPlayerEntity : serverWorld.players()){
                        serverPlayerEntity.connection.send(new ClientboundSoundPacket(registryEntry, SoundSource.PLAYERS,vec3d.x,vec3d.y,vec3d.z,5F,0.5f, serverWorld.getRandom().nextLong()));
                    }
                }
            }

            //serverWorld.spawnParticles(ModParticles.RED_BOOM, vec3d.x,vec3d.y,vec3d.z,1,0,0,0,0);


            Compat.explode(
                    this.level(),
                    this,
                    null,
                    EXPLOSION_BEHAVIOR,
                    this.getX(),
                    this.getY(),
                    this.getZ(),
                    pow,
                    true,
                    explosionSourceType,
                    simpleParticleType,
                    simpleParticleType1,
                    SoundEvents.GENERIC_EXPLODE
            );
            this.discard();
        }
    }

    public void fireExplosion(Vec3 pos, Entity me){
        EXPLOSION_BEHAVIOR = new SimpleExplosionDamageCalculator(
                true, true, Optional.of(FIRE_KNOCKBACK_POWER), BuiltInRegistries.BLOCK.get(BlockTags.BLOCKS_WIND_CHARGE_EXPLOSIONS).map(Function.identity())
        );
        Compat.explode(
                this.level(),
                this,
                null,
                EXPLOSION_BEHAVIOR,
                pos.x(),
                pos.y(),
                pos.z(),
                (float)this.FIRE_EXPLOSION_POWER,
                true,
                Level.ExplosionInteraction.TRIGGER,
                ModParticles.FIRE_GUST_EMITTER,
                ModParticles.FIRE_GUST_EMITTER,
                SoundEvents.GENERIC_EXPLODE
        );
    }

    @Override
    protected void onHitEntity(EntityHitResult entityHitResult) {
        super.onHitEntity(entityHitResult);
        if (this.level() instanceof ServerLevel serverWorld) {
            Entity var6 = entityHitResult.getEntity();
            Entity entity2 = this.getOwner();
            DamageSource damageSource = this.damageSources().fireball(this, entity2);
            Compat.hurt(var6, serverWorld, damageSource, 6.0F);
            EnchantmentHelper.doPostAttackEffects(serverWorld, var6, damageSource);
        }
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
        data.putFloat("ExplosionPower", this.EXPLOSION_POWER);
        data.putFloat("KnockbackPower", this.KNOCKBACK_POWER);
    }

    private void loadExtra(SaveData data) {
        this.EXPLOSION_POWER = data.getFloat("ExplosionPower", this.EXPLOSION_POWER);
        this.KNOCKBACK_POWER = data.getFloat("KnockbackPower", this.KNOCKBACK_POWER);
    }

}
