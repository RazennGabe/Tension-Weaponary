package me.gv0id.arbalests.entity.projectile;

import me.gv0id.arbalests.util.SaveData;
import me.gv0id.arbalests.util.Compat;
import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.entity.ModEntityType;
import me.gv0id.arbalests.particle.ColoredParticleEffect;
import me.gv0id.arbalests.particle.ModParticles;
import me.gv0id.arbalests.particle.AngularColoredParticleEffect;
import me.gv0id.arbalests.particle.RibbonTrailEffect;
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

public class EndCrystalProjectileEntity extends AbstractHurtingProjectile implements RibbonTrailEffect.Source {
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

    //? if >=1.21.6 {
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
    //? if >=1.21.6 {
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
            Vec3 bounced = this.isRemoved() ? null : this.collideWithBody();
            if (bounced != null) {
                // Already moved up to the block this tick: let the projectile tick run without moving again
                this.setDeltaMovement(Vec3.ZERO);
                super.tick();
                this.setDeltaMovement(bounced.add(this.getDeltaMovement()));
            } else {
                super.tick();
            }
        }

        RibbonTrailEffect.attach(ModParticles.EXPERIMENTAL_TRAIL, ARGB.colorFromFloat(0.8F,1F,0.5F,0.9F), this, 1.0F, 10);
    }

    /// The trail only shows once the crystal flies fast, and widens with its speed.
    @Override
    public float trailWidth() {
        float speed = (float) this.getDeltaMovement().length();
        if (speed <= 0.3F) return 0.0F;
        return speed < 1.0F ? Mth.lerp(speed - 0.3F, 0.1F, 7.0F) / 5.0F : 1.0F;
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

    /// Collides its whole body with blocks and projectiles along this tick's move; vanilla only checks a line through
    /// its center, so the big crystal sank halfway into walls and was missed by things grazing it. With a block in
    /// the way it moves up to it and returns its bounced speed (the axes that hit reversed); otherwise null.
    private Vec3 collideWithBody() {
        Vec3 delta = this.getDeltaMovement();
        if (this.noPhysics || delta.lengthSqr() < 1.0E-7) return null;
        if (!this.level().isClientSide()) {
            Vec3 from = this.position();
            EntityHitResult hit = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(
                    this.level(), this, from, from.add(delta), this.getBoundingBox().expandTowards(delta).inflate(1.0),
                    this::canHitEntity, this.getBbWidth() / 2.0F);
            if (hit != null) {
                this.onHitEntity(hit);
                if (this.isRemoved()) return null;
            }
        }
        Vec3 allowed = Entity.collideBoundingBox(this, delta, this.getBoundingBox(), this.level(), java.util.List.of());
        boolean hitX = Math.abs(allowed.x - delta.x) > 1.0E-6;
        boolean hitY = Math.abs(allowed.y - delta.y) > 1.0E-6;
        boolean hitZ = Math.abs(allowed.z - delta.z) > 1.0E-6;
        if (!hitX && !hitY && !hitZ) return null;
        this.setPos(this.position().add(allowed));
        // Let the block it hit know (the face on the axis it hit hardest)
        double ax = hitX ? Math.abs(delta.x) : -1, ay = hitY ? Math.abs(delta.y) : -1, az = hitZ ? Math.abs(delta.z) : -1;
        net.minecraft.core.Direction.Axis axis = ay >= ax && ay >= az ? net.minecraft.core.Direction.Axis.Y : ax >= az ? net.minecraft.core.Direction.Axis.X : net.minecraft.core.Direction.Axis.Z;
        double along = delta.get(axis);
        net.minecraft.core.Direction toward = net.minecraft.core.Direction.fromAxisAndDirection(axis, along > 0 ? net.minecraft.core.Direction.AxisDirection.POSITIVE : net.minecraft.core.Direction.AxisDirection.NEGATIVE);
        double reach = (axis == net.minecraft.core.Direction.Axis.Y ? this.getBbHeight() : this.getBbWidth()) / 2.0 + 0.05;
        Vec3 center = this.getBoundingBox().getCenter();
        Vec3 touch = center.add(Compat.unitVec(toward).scale(reach));
        net.minecraft.core.BlockPos blockPos = net.minecraft.core.BlockPos.containing(touch);
        net.minecraft.world.level.block.state.BlockState state = this.level().getBlockState(blockPos);
        if (!state.isAir()) {
            state.onProjectileHit(this.level(), state, new BlockHitResult(touch, toward.getOpposite(), blockPos, false), this);
        }
        return new Vec3(hitX ? -delta.x : delta.x, hitY ? -delta.y : delta.y, hitZ ? -delta.z : delta.z).scale(BOUNCE_STRENGTH);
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
    //? if >=1.21.9 {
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

    //? if <1.21.9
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
            me.gv0id.arbalests.util.CosmicPortal.cosmicExplosion(serverWorld, this.position());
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
