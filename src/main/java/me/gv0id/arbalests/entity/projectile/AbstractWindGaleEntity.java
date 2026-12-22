package me.gv0id.arbalests.entity.projectile;

import me.gv0id.arbalests.util.Compat;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.function.Function;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SimpleExplosionDamageCalculator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public abstract class AbstractWindGaleEntity extends AbstractHurtingProjectile implements ItemSupplier {
    public static final ExplosionDamageCalculator EXPLOSION_BEHAVIOR = new SimpleExplosionDamageCalculator(
            true, false, Optional.empty(), BuiltInRegistries.BLOCK.get(BlockTags.BLOCKS_WIND_CHARGE_EXPLOSIONS).map(Function.identity())
    );
    public static final double field_52224 = 0.25;
    protected Entity lastDeflectedEntity;

    public AbstractWindGaleEntity(EntityType<? extends AbstractWindGaleEntity> entityType, Level world) {
        super(entityType, world);
        this.accelerationPower = 0.0;
    }

    public AbstractWindGaleEntity(EntityType<? extends AbstractWindGaleEntity> type, Level world, Entity owner, double x, double y, double z) {
        super(type, x, y, z, world);
        this.setOwner(owner);
        this.accelerationPower = 0.0;
    }

    public AbstractWindGaleEntity(EntityType<? extends AbstractWindGaleEntity> entityType, double d, double e, double f, Vec3 vec3d, Level world) {
        super(entityType, d, e, f, vec3d, world);
        this.accelerationPower = 0.0;
    }
    public AbstractWindGaleEntity(Entity owner, EntityType<? extends AbstractWindGaleEntity> entityType, double d, double e, double f, Vec3 vec3d, Level world) {
        super(entityType, d, e, f, vec3d, world);
        this.setOwner(owner);
        this.accelerationPower = 0.0;
    }

    @Override
    //? if >=1.21.4 {
    protected AABB makeBoundingBox(Vec3 pos) {
    //?} else {
    /*protected AABB makeBoundingBox() {
        Vec3 pos = this.position();
    *///?}
        float f = this.getType().getDimensions().width() / 2.0F;
        float g = this.getType().getDimensions().height();
        float h = 0.15F;
        return new AABB(pos.x - (double)f, pos.y - 0.15F, pos.z - (double)f, pos.x + (double)f, pos.y - 0.15F + (double)g, pos.z + (double)f);
    }

    @Override
    public boolean canCollideWith(Entity other) {
        return other instanceof AbstractWindGaleEntity ? false : super.canCollideWith(other);
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        if (entity instanceof AbstractWindGaleEntity) {
            return false;
        } else {
            return entity.getType() == EntityType.END_CRYSTAL || entity.getType() == EntityType.SNOWBALL ? false : super.canHitEntity(entity);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult entityHitResult) {
        if (entityHitResult.getEntity() instanceof Snowball || entityHitResult.getEntity() instanceof SnowProjectileEntity){
            this.iceExplosion(this.position(),entityHitResult.getEntity());
            this.discard();
            super.onHitEntity(entityHitResult);
        }
        super.onHitEntity(entityHitResult);
        if (this.level() instanceof ServerLevel serverWorld) {
            LivingEntity livingEntity2 = this.getOwner() instanceof LivingEntity livingEntity ? livingEntity : null;
            Entity entity = entityHitResult.getEntity();
            if (livingEntity2 != null) {
                livingEntity2.setLastHurtMob(entity);
            }

            DamageSource damageSource = this.damageSources().windCharge(this, livingEntity2);
            if (Compat.hurt(entity, serverWorld, damageSource, 1.0F) && entity instanceof LivingEntity livingEntity3) {
                EnchantmentHelper.doPostAttackEffects(serverWorld, livingEntity3, damageSource);
            }

            this.createExplosion(this.position());
        }
    }

    @Override
    public void push(double deltaX, double deltaY, double deltaZ) {
    }

    protected abstract void createExplosion(Vec3 pos);

    @Override
    protected void onHitBlock(BlockHitResult blockHitResult) {
        super.onHitBlock(blockHitResult);
        if (!this.level().isClientSide()) {
            Vec3i vec3i = blockHitResult.getDirection().getUnitVec3i();
            Vec3 vec3d = Vec3.atLowerCornerOf(vec3i).multiply(0.25, 0.25, 0.25);
            Vec3 vec3d2 = blockHitResult.getLocation().add(vec3d);
            this.createExplosion(vec3d2);
            this.discard();
        }
    }

    @Override
    protected void onHit(HitResult hitResult) {
        super.onHit(hitResult);
        if (!this.level().isClientSide()) {
            this.discard();
        }
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }

    @Override
    public ItemStack getItem() {
        return ItemStack.EMPTY;
    }

    @Override
    protected float getInertia() {
        return 1.0F;
    }

    @Override
    protected float getLiquidInertia() {
        return this.getInertia();
    }

    @Nullable
    @Override
    protected ParticleOptions getTrailParticle() {
        return null;
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide() && this.getBlockY() > this.level().getMaxY() + 30) {
            this.createExplosion(this.position());
            this.discard();
        } else {
            super.tick();
        }
    }

    public void iceExplosion(Vec3 pos, Entity entity){
    }
}