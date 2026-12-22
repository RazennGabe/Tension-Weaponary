package me.gv0id.arbalests.entity.projectile;

import me.gv0id.arbalests.util.Compat;
import me.gv0id.arbalests.entity.ModEntityType;
import me.gv0id.arbalests.particle.ModParticles;
import me.gv0id.arbalests.particle.RecisableTrailParticleEffect;
import me.gv0id.arbalests.particle.TrailParticleEffect;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class CustomEggProjectileEntity extends ThrowableItemProjectile {
    private Vec3 previousEyePos;
    private Vec3 previousPreviousEyePos;
    private int trailIndex = 0;
    private static final EntityDimensions EMPTY_DIMENSIONS = EntityDimensions.fixed(0.0F, 0.0F);

    public CustomEggProjectileEntity(EntityType<? extends CustomEggProjectileEntity> entityType, Level world) {
        super(entityType, world);
    }

    public CustomEggProjectileEntity(Level world, LivingEntity owner, ItemStack stack) {
        //? if >=1.21.2 {
        super(ModEntityType.CUSTOM_EGG, owner, world, stack);
        //?} else {
        /*super(ModEntityType.CUSTOM_EGG, owner, world);
        this.setItem(stack);
        *///?}
    }

    public CustomEggProjectileEntity(Level world, double x, double y, double z, ItemStack stack) {
        //? if >=1.21.2 {
        super(ModEntityType.CUSTOM_EGG, x, y, z, world, stack);
        //?} else {
        /*super(ModEntityType.CUSTOM_EGG, x, y, z, world);
        this.setItem(stack);
        *///?}
    }

    @Override
    public void tick() {
        super.tick();

        if (this.previousEyePos == null){
            previousEyePos = this.getEyePosition().subtract(this.getDeltaMovement().normalize());
        }
        if (this.previousPreviousEyePos == null){
            previousPreviousEyePos = this.previousEyePos.subtract(this.getDeltaMovement().normalize());
        }

        if (this.tickCount > 1){
            this.level().addParticle(
                    RecisableTrailParticleEffect.create(
                            ModParticles.EXPERIMENTAL_TRAIL, ARGB.colorFromFloat(1F,0.874F,0.807F,0.607F),
                            10,1F,
                            this.previousEyePos, this.previousPreviousEyePos,
                            trailIndex++
                    ), this.getEyePosition().x, this.getEyePosition().y,this.getEyePosition().z,0,0,0
            );
        }

        this.previousPreviousEyePos = this.previousEyePos;
        this.previousEyePos = this.getEyePosition();
    }

    @Override
    public void handleEntityEvent(byte status) {
        if (status == EntityEvent.DEATH) {
            double d = 0.08;

            for (int i = 0; i < 8; i++) {
                this.level()
                        .addParticle(
                                Compat.itemParticle(this.getItem()),
                                this.getX(),
                                this.getY(),
                                this.getZ(),
                                ((double)this.random.nextFloat() - 0.5) * 0.08,
                                ((double)this.random.nextFloat() - 0.5) * 0.08,
                                ((double)this.random.nextFloat() - 0.5) * 0.08
                        );
            }
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult entityHitResult) {
        super.onHitEntity(entityHitResult);

        entityHitResult.getEntity().push(this.getDeltaMovement().scale(0.5F));
        entityHitResult.getEntity().hurt(this.damageSources().thrown(this, this.getOwner()), 1.0F);
    }

    @Override
    protected void onHit(HitResult hitResult) {
        super.onHit(hitResult);
        if (!this.level().isClientSide()) {
            if (this.random.nextInt(8) == 0) {
                int i = 1;
                if (this.random.nextInt(32) == 0) {
                    i = 4;
                }

                for (int j = 0; j < i; j++) {
                    Chicken chickenEntity = Compat.create(EntityType.CHICKEN, this.level());
                    if (chickenEntity != null) {
                        chickenEntity.setAge(-24000);
                        Compat.snapTo(chickenEntity, this.getX(), this.getY(), this.getZ(), this.getYRot(), 0.0F);
                        if (!chickenEntity.fudgePositionAfterSizeChange(EMPTY_DIMENSIONS)) {
                            break;
                        }

                        this.level().addFreshEntity(chickenEntity);
                    }
                }
            }

            this.level().broadcastEntityEvent(this, EntityEvent.DEATH);
            this.discard();
        }
    }

    @Override
    protected Item getDefaultItem() {
        return Items.EGG;
    }
}
