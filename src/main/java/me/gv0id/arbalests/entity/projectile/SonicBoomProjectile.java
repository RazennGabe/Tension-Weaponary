package me.gv0id.arbalests.entity.projectile;

import me.gv0id.arbalests.util.Compat;
import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.entity.ModEntityType;
import me.gv0id.arbalests.item.ModItems;
import me.gv0id.arbalests.particle.AngularColoredParticleEffect;
import me.gv0id.arbalests.particle.ColoredParticleEffect;
import me.gv0id.arbalests.particle.ModParticles;
import me.gv0id.arbalests.particle.RecisableTrailParticleEffect;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class SonicBoomProjectile extends AbstractArrow {
    protected double ownerKnockback = 1;
    protected boolean ignoreOwnerArmor = false;

    protected double knockback = 4;
    protected boolean ignoreArmor = false;

    public float speed = 5F;
    public Vec3 direction = new Vec3(0,0,0);

    // Entities already hit by this boom. The piercing loop in PersistentProjectileEntity#applyCollision keeps
    // searching for entity collisions until none is left; without excluding already-hit entities it hits the
    // same target forever (server freeze) whenever the target survives the hit.
    private final it.unimi.dsi.fastutil.ints.IntOpenHashSet hitEntities = new it.unimi.dsi.fastutil.ints.IntOpenHashSet();

    @Override
    protected boolean canHitEntity(Entity entity) {
        return !this.hitEntities.contains(entity.getId()) && super.canHitEntity(entity);
    }

    public SonicBoomProjectile(EntityType<? extends SonicBoomProjectile> entityType, Level world) {
        super(entityType, world);
        this.setNoGravity(true);
        this.tickCount = 0;
    }

    public SonicBoomProjectile(Level world, LivingEntity owner, double OwnerKnockback, boolean ignoreOwnerArmor, float speed, Vec3 direction) {
        super(ModEntityType.SONIC_BOOM_PROJECTILE, owner, world, ModItems.ECHO_CRYSTAL.getDefaultInstance(), null);
        this.ownerKnockback = OwnerKnockback;
        this.ignoreOwnerArmor = ignoreOwnerArmor;
        this.setNoGravity(true);
        this.tickCount = 0;
        this.setYRot(owner.getYRot());
        this.setXRot(owner.getXRot());
        this.flyDist = speed;
        this.direction = direction;
        Vec3 p = this.position();
        this.setPosRaw(p.x, p.y - (owner.getEyeHeight(owner.getPose())/2) - 0.5, p.z);

        Vec3 spd = this.direction.normalize().scale(this.flyDist);
        this.setDeltaMovement(spd);

        if (this.level() instanceof ServerLevel serverWorld){
            Vec3 vec3d = this.getEyePosition();

            Vec3 vec3d2 = this.getEyePosition().add(this.getDeltaMovement().scale(2));
            Vec3 dir = this.getDeltaMovement().normalize();
            vec3d = vec3d.add(dir.scale(0.5F));
            double multiplier = (this.getDeltaMovement().length() * 2) / 15;



            serverWorld.sendParticles(ColoredParticleEffect
                            .create(ModParticles.COLORED_BOOM, ARGB.colorFromFloat(1F, 0.2F, 1F, 1F)),
                    vec3d.x, vec3d.y, vec3d.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);

            for (int i = 0; i < 15; i++) {
                Vec3 vec3d3 = vec3d.add(dir.scale(((double)i + 1) * multiplier));
                serverWorld.sendParticles(ParticleTypes.SONIC_BOOM,
                        vec3d3.x(), vec3d3.y(), vec3d3.z(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }

            serverWorld.sendParticles(RecisableTrailParticleEffect
                            .create(ModParticles.SONIC_BEAM,
                                    ARGB.white(1F),
                                    16, 1F,
                                    vec3d, vec3d.subtract(dir), 0),
                    vec3d2.x(), vec3d2.y(), vec3d2.z(), 1, 0.0D, 0.0D, 0.0D, 0.0D);

            // Sound
            Holder<SoundEvent> registryEntry = Holder.direct(SoundEvents.WARDEN_SONIC_BOOM);
            long l = this.level().getRandom().nextLong();
            this.level().playSeededSound(null, vec3d.x, vec3d.y, vec3d.z, registryEntry, SoundSource.PLAYERS, 3.0F, 1.0F, l);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
    }

    // TODO : Locked rotation sonic booms (better sonic boom vfx) and actual piercing effect

    @Override
    public void tick() {

        Vec3 speed = this.direction.normalize().scale(this.flyDist);
        this.setDeltaMovement(speed);

        if(this.tickCount > 1) {
            this.discard();
        }
        else {

        }
        super.tick();
    }

    @Override
    //? if >=1.21.2 {
    protected boolean isAffectedByBlocks() {
        return false;
    }
    //?} else {
    /*protected void checkInsideBlocks() {
    }
    *///?}

    @Override
    protected void onHitBlock(BlockHitResult blockHitResult) {
    }

    @Override
    protected void onHit(HitResult hitResult) {
        HitResult.Type type = hitResult.getType();
        if (type == HitResult.Type.ENTITY) {
            EntityHitResult entityHitResult = (EntityHitResult)hitResult;
            Entity entity = entityHitResult.getEntity();
            if (Compat.isType(entity, EntityTypeTags.REDIRECTABLE_PROJECTILE) && entity instanceof Projectile projectileEntity) {
                Compat.deflect(projectileEntity, ProjectileDeflection.AIM_DEFLECT, this.getOwner(), this.getOwner(), true);
            }
            this.onHitEntity((EntityHitResult)hitResult);
        } else if (type == HitResult.Type.BLOCK) {
            this.onHitBlock((BlockHitResult)hitResult);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult entityHitResult) {
        this.hitEntities.add(entityHitResult.getEntity().getId());
        if (this.level() instanceof ServerLevel serverWorld){
            Entity entity = entityHitResult.getEntity();
            if (entity == this.getOwner()) {
                return;
            }
            if (entity instanceof LivingEntity livingEntity) {
                Compat.hurt(livingEntity, serverWorld, serverWorld.damageSources().sonicBoom(getOwner()),25F);
                Vec3 vel = this.getDeltaMovement().normalize();

                double strength = this.knockback;
                if(!this.ignoreArmor) {
                    strength *= Math.max(0.0, 1.0 - livingEntity.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
                }
                vel = vel.scale(strength);
                livingEntity.setDeltaMovement(livingEntity.getDeltaMovement().add(vel));
            }
        }
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return ModItems.ECHO_CRYSTAL.getDefaultInstance();
    }
}
