package me.gv0id.arbalests.entity.projectile;

import me.gv0id.arbalests.util.SaveData;
import me.gv0id.arbalests.util.Compat;
import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.entity.ModEntityType;
import me.gv0id.arbalests.particle.ColoredParticleEffect;
import me.gv0id.arbalests.particle.ModParticles;
import me.gv0id.arbalests.particle.AngularColoredParticleEffect;
import me.gv0id.arbalests.particle.RecisableTrailParticleEffect;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SimpleExplosionDamageCalculator;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.function.Function;

public class EndCrystalProjectileEntity extends AbstractHurtingProjectile {
    public double BOUNCE_STRENGTH = 0.6D;
    public float DRAG = 0.98F;
    public float WATER_DRAG = 0.8F;
    public float DEFLECT_SPEED = 0.5F;
    public int endCrystalAge;
    public int EXPLOSION_FREEZE_TIME = 2;
    public int tickFreezed = -1;
    public boolean explode = false;

    private Vec3 previousEyePos;
    private Vec3 previousPreviousEyePos;
    private int trailIndex = 0;

    private static final EntityDataAccessor<Boolean> SHOW_BOTTOM = SynchedEntityData.defineId(EndCrystalProjectileEntity.class, EntityDataSerializers.BOOLEAN);
    // The fuse drives the client-side pulse animation, so it has to be synced (it used to be server-only).
    private static final EntityDataAccessor<Integer> FUSE = SynchedEntityData.defineId(EndCrystalProjectileEntity.class, EntityDataSerializers.INT);

    public static final int MAX_FUSE_TIMER = 600;
    public int fuseTimer = MAX_FUSE_TIMER;



    public EndCrystalProjectileEntity(EntityType<? extends EndCrystalProjectileEntity> entityType, Level world) {
        super(entityType, world);
        this.setNoGravity(true);
        this.endCrystalAge = this.random.nextInt(100000);
        accelerationPower = 0;
    }

    public EndCrystalProjectileEntity(Level world, Entity owner){
        this(ModEntityType.END_CRYSTAL_PROJECTILE, world);
        this.setOwner(owner);
        Vec3 ownerEyePos = owner.getEyePosition();
        this.setPos(ownerEyePos.x,ownerEyePos.y - 1, ownerEyePos.z);
    }

    @Override
    protected float getInertia() { return DRAG; }

    @Override
    protected float getLiquidInertia() {
        return WATER_DRAG;
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }

    @Nullable
    @Override
    protected ParticleOptions getTrailParticle() {
        return explode? ModParticles.LIGHT_FLASH : null;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SHOW_BOTTOM, false);
        builder.define(FUSE, MAX_FUSE_TIMER);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> data) {
        super.onSyncedDataUpdated(data);
        if (FUSE.equals(data)) {
            this.fuseTimer = this.getEntityData().get(FUSE);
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
        data.putBoolean("ShowBottom", this.shouldShowBottom());
        data.putInt("Fuse", this.fuseTimer);
    }

    private void loadExtra(SaveData data) {
        this.setShowBottom(data.getBoolean("ShowBottom", this.shouldShowBottom()));
        this.setFuse(data.getInt("Fuse", this.fuseTimer));
    }


    public void setFuse(int fuse) {
        this.fuseTimer = fuse;
        this.getEntityData().set(FUSE, fuse);
    }

    @Override
    //? if >=1.21.11 {
    /*public boolean canBeCollidedWith(@Nullable Entity other) {
        return tickFreezed <= 0 && super.canBeCollidedWith(other);
    }
    *///?} else {
    public boolean canBeCollidedWith() {
        return tickFreezed <= 0 && super.canBeCollidedWith();
    }
    //?}

    @Override
    public void tick() {
        if (this.tickFreezed > 0){
            tickFreezed--;

        }
        else {
            if (explode){
                createExplosion();
            }
            this.endCrystalAge++;
            if (this.fuseTimer > 0){
                // Counted on both sides for smooth animation; the server value is re-synced every second.
                this.fuseTimer--;
                if (!this.level().isClientSide() && this.fuseTimer % 20 == 0) {
                    this.getEntityData().set(FUSE, this.fuseTimer);
                }
            }
            else if (!this.level().isClientSide() && !this.isRemoved() && !this.explode) {
                trigger(false);
            }
            super.tick();
        }

        if (this.previousEyePos == null){
            previousEyePos = this.getEyePosition().subtract(this.getDeltaMovement().normalize());
        }
        if (this.previousPreviousEyePos == null){
            previousPreviousEyePos = this.previousEyePos.subtract(this.getDeltaMovement().normalize());
        }

        float speed = (float) this.getDeltaMovement().length();
        float size = 5F;
        if (this.getDeltaMovement().length() > 0.3){
            if (speed < 1){
                size = Mth.lerp(speed - 0.3F, 0.1F, 7F);
            }
            this.level().addParticle(
                    RecisableTrailParticleEffect.create(
                            ModParticles.EXPERIMENTAL_TRAIL, ARGB.colorFromFloat(0.8F,1F,0.5F,0.9F),
                            10, size,
                            this.previousEyePos, this.previousPreviousEyePos,
                            trailIndex++
                    ), this.getEyePosition().x, this.getEyePosition().y,this.getEyePosition().z,0,0,0
            );
        }
        else{
            trailIndex = 0;
        }

        this.previousPreviousEyePos = this.previousEyePos;
        this.previousEyePos = this.getEyePosition();
    }

    private void addParticle() {
        ParticleOptions particleEffect = ModParticles.LIGHT_FLASH;
        Vec3 vec3d = this.position();
        this.level().addAlwaysVisibleParticle(particleEffect, vec3d.x, vec3d.y + 0.5, vec3d.z, 0.0, 0.0, 0.0);
    }

    public boolean shouldShowBottom() {
        return this.getEntityData().get(SHOW_BOTTOM);
    }

    public void setShowBottom(boolean showBottom) {
        this.getEntityData().set(SHOW_BOTTOM, showBottom);
    }

    @Override
    protected void onHitBlock(BlockHitResult blockHitResult) {
        super.onHitBlock(blockHitResult);

        Vec3 dirVec = Compat.unitVec(blockHitResult.getDirection());
        Vec3 entityVel = this.getDeltaMovement();
        this.setDeltaMovement(
                entityVel.multiply(
                        (dirVec.x == 0) || (Math.signum(entityVel.x) == dirVec.x) ? 1 : -1,
                        (dirVec.y == 0) || (Math.signum(entityVel.y) == dirVec.y) ? 1 : -1,
                        (dirVec.z == 0) || (Math.signum(entityVel.z) == dirVec.z) ? 1 : -1
                ).scale(BOUNCE_STRENGTH)
        );
    }

    @Override
    protected void onHitEntity(EntityHitResult entityHitResult) {
        Entity target = entityHitResult.getEntity();
        if (target instanceof Projectile){
            if (!this.isRemoved()) trigger(false);
        }
    }

    @Override
    public ProjectileDeflection deflection(Projectile projectile) {
        return  ProjectileDeflection.NONE;
    }

    @Override
    //? if >=1.21.11 {
    /*public boolean deflect(ProjectileDeflection deflection, @Nullable Entity deflector, @Nullable net.minecraft.world.entity.EntityReference<Entity> owner, boolean fromAttack) {
    *///?} else {
    public boolean deflect(ProjectileDeflection deflection, @Nullable Entity deflector, @Nullable Entity owner, boolean fromAttack) {
    //?}
        if (deflector instanceof Projectile) {
            if (!this.isRemoved()) trigger(false);
            return false;
        }

        deflection.deflect(this, deflector, this.random);
        if (!this.level().isClientSide()) {
            this.setOwner(owner);
            this.onDeflection(deflector, fromAttack);
        }
        return true;
    }

    //? if <1.21.11
    @Override
    protected void onDeflection(@Nullable Entity deflector, boolean fromAttack) {
        if (deflector instanceof LivingEntity){
            if (this.getDeltaMovement().lengthSqr() < DEFLECT_SPEED * DEFLECT_SPEED){
                this.setDeltaMovement(
                        deflector.getEyePosition().subtract(this.getEyePosition()).normalize().scale(DEFLECT_SPEED)
                );
            }
        }
    }

    @Override
    public void onExplosionHit(@Nullable Entity entity) {
        if (!this.isRemoved() && !explode) {
            trigger(true);
        }
    }

    public void trigger(boolean subExplosion){
        Vec3 vec3d = this.getEyePosition();
        this.setDeltaMovement(Vec3.ZERO);
        if (this.level() instanceof ServerLevel serverWorld){
            serverWorld.sendParticles(ModParticles.LIGHT_FLASH,vec3d.x,vec3d.y,vec3d.z,1,0,0,0,0);
            Holder<SoundEvent> registryEntry = Holder.direct(SoundEvents.EXPERIENCE_ORB_PICKUP);
            float volume = 10F;
            if (subExplosion){
                volume = 1F;
            }
            for (ServerPlayer serverPlayerEntity : serverWorld.players()){
                serverPlayerEntity.connection.send(new ClientboundSoundPacket(registryEntry,SoundSource.PLAYERS,vec3d.x,vec3d.y,vec3d.z,volume,1.5f, serverWorld.getRandom().nextLong()));
            }
        }
        //this.getWorld().addParticle(ModParticles.LIGHT_FLASH, vec3d.x, vec3d.y + 2, vec3d.z, 0.0, 0.0, 0.0);

        this.tickFreezed = EXPLOSION_FREEZE_TIME;
        this.setInvisible(true);
        this.explode = true;
    }

    public void createExplosion(){
        if (!this.isRemoved()) {
            this.remove(RemovalReason.KILLED);
            DamageSource damageSource = this.getOwner() != null ? this.damageSources().explosion(this, this.getOwner()) : null;

            if (this.level() instanceof  ServerLevel serverWorld){
                if (this.level().clip(
                        new ClipContext(this.getEyePosition(),this.position().add(0,-5,0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)
                ).getType() == HitResult.Type.BLOCK)
                {
                    serverWorld.sendParticles(AngularColoredParticleEffect.create(ModParticles.ANGULAR_BOOM,1F,1F,1F,0F,0F,0F,0F,0F,0F), this.getX(),this.getY(),this.getZ(),1,0,0,0,0);
                }
                else {
                    serverWorld.sendParticles(ColoredParticleEffect.create(ModParticles.COLORED_BOOM,1F,1F,1F,1F), this.getX(),this.getY(),this.getZ(),1,0,0,0,0);
                }
                //serverWorld.spawnParticles(AngularColoredParticleEffect.create(ModParticles.ANGULAR_BOOM,1F,1F,1F,0F,0F,0F,0F,0F,0F),this.getX(),this.getY(),this.getZ(),1,0,0,0,0);
            }
            //this.getWorld().addParticle(AngularColoredParticleEffect.create(ModParticles.ANGULAR_BOOM,1F,1F,1F,0F,0F,0F,0F,0F,0F), this.getX(), this.getY(), this.getZ(), 0.0, 0.0, 0.0);
            this.level().explode(this, damageSource, null, this.getX(), this.getY(), this.getZ(), 6.0F, false, Level.ExplosionInteraction.BLOCK);

        }
    }

    private static final float COSMIC_POWER = 5F;
    private static SimpleExplosionDamageCalculator COSMIC_EXPLOSION = new SimpleExplosionDamageCalculator(
            true, true, Optional.of(4F), BuiltInRegistries.BLOCK.get(BlockTags.ENDERMAN_HOLDABLE).map(Function.identity())
    );

    public void cosmicExplosion(DamageSource dmg, Entity entity){
        Holder<SoundEvent> registryEntry = Holder.direct(SoundEvents.DRAGON_FIREBALL_EXPLODE);

        this.discard();

        Compat.explode(
                        this.level(),
                        entity,
                        dmg,
                        null,
                        this.getX(),
                        this.getY(),
                        this.getZ(),
                        6F,
                        false,
                        Level.ExplosionInteraction.TNT,
                        ModParticles.COSMIC_BOOM_EMITTER,
                        ModParticles.COSMIC_BOOM_EMITTER,
                        registryEntry
                );
        if (this.level() instanceof ServerLevel serverWorld){
            serverWorld.playLocalSound(this.getX(), this.getY(), this.getZ(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 5.5F, 1.0F, false);
        }
    }

    public void fireExplosion(DamageSource dmg, Entity entity){

        this.discard();

        Compat.explode(
                this.level(),
                entity,
                dmg,
                null,
                this.getX(),
                this.getY(),
                this.getZ(),
                5F,
                true,
                Level.ExplosionInteraction.TRIGGER,
                ModParticles.FIRE_BOOM_EMITTER,
                ModParticles.FIRE_BOOM_EMITTER,
                SoundEvents.GENERIC_EXPLODE
        );
    }


    @Override
    //? if >=1.21.2 {
    public final boolean hurtServer(ServerLevel world, DamageSource source, float amount) {
    //?} else {
    /*public final boolean hurt(DamageSource source, float amount) {
    *///?}
        if (source.is(DamageTypes.EXPLOSION)){
            if (!this.isRemoved() && !explode) {
                trigger(true);
                return true;
            }
        }
        if (this.isInvulnerableToBase(source)) {
            return false;
        } else if (source.getEntity() instanceof EnderDragon) {
            return false;
        } else {
            return true;
        }
    }
}
