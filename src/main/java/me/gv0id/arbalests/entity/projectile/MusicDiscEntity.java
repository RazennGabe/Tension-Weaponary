package me.gv0id.arbalests.entity.projectile;

import me.gv0id.arbalests.util.SaveData;
import me.gv0id.arbalests.util.Compat;
import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.entity.ModEntityType;
import me.gv0id.arbalests.item.ModItems;
import me.gv0id.arbalests.item.custom.CopperDiscItem;
import me.gv0id.arbalests.particle.ModParticles;
import me.gv0id.arbalests.particle.AngularColoredParticleEffect;
import me.gv0id.arbalests.particle.RibbonTrailEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class MusicDiscEntity extends AbstractArrow implements RibbonTrailEffect.Source {
    private int dealtDamage = 3;
    private int returnSpeed = 3;
    private Entity lastAffected = null;
    public boolean interactedWithJukebox = false;
    public boolean BOOMERANG = false;
    public boolean wasInWater = false;
    public double BOUNCE_STRENGHT = 0.5;
    public float LIFE_CYCLE = 10;
    public float countDown = LIFE_CYCLE;
    public float MAX_DAMAGE = 6;
    public float pDmg = 2;

    Vec3 previousEyePos = null;
    Vec3 previousRYP = null;

    public boolean ground = false;

    public AABB defaultBoundingBox;

    public float PARRY_TIME = 3;
    public float parryCountDown = PARRY_TIME;

    public int particleIndex = 0;

    public ParticleType<RibbonTrailEffect> particleType = ModParticles.TRAIL;

    private static final EntityDataAccessor<ItemStack> ITEM_STACK = SynchedEntityData.defineId(MusicDiscEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Float> ROTATION = SynchedEntityData.defineId(MusicDiscEntity.class, EntityDataSerializers.FLOAT);

    private Direction facing = Direction.SOUTH;
    public float ROTATION_SPEED = 105;
    private int returnTimer;

    public MusicDiscEntity(EntityType<? extends MusicDiscEntity> entityType, Level world) {
        super(entityType, world);
        defaultBoundingBox = this.getBoundingBox();
    }

    public MusicDiscEntity(Level world, LivingEntity owner, ItemStack stack) {
        super(ModEntityType.MUSIC_DISC, owner, world, stack, null);
        setPickupItemStack(stack);
        this.entityData.set(ITEM_STACK,stack);
        setAsStackHolder(stack);
        defaultBoundingBox = this.getBoundingBox();
    }

    public MusicDiscEntity(Level world, LivingEntity owner, ItemStack stack,int hitAmount, boolean boomerang, boolean gravity) {
        super(ModEntityType.MUSIC_DISC, owner, world, stack, null);
        setPickupItemStack(stack);
        this.entityData.set(ITEM_STACK,stack);
        setAsStackHolder(stack);
        this.dealtDamage = hitAmount;
        this.BOOMERANG = boomerang;
        this.setNoGravity(!gravity);
        defaultBoundingBox = this.getBoundingBox();
    }

    @Override
    protected double getDefaultGravity() {
        return super.getDefaultGravity();
    }

    public MusicDiscEntity(Level world, double x, double y, double z, ItemStack stack) {
        super(ModEntityType.MUSIC_DISC, x, y, z, world, stack, stack);
        setAsStackHolder(stack);
        defaultBoundingBox = this.getBoundingBox();
    }

    private boolean isOwnerAlive() {
        Entity entity = this.getOwner();
        return entity != null && entity.isAlive() && (!(entity instanceof ServerPlayer) || !entity.isSpectator());
    }

    @Override
    public void tick() {
        if (this.getStack() == null || this.getStack().getItem() == Items.AIR) {
            this.discard();
        }
        if (this.inGroundTime > 4) {
            this.dealtDamage = 0;
            this.ground = true;
        }
        if (this.level().isClientSide()) {
            this.tickSpin();
        }
        if (this.inGroundTime < 1){
            float rotation = this.getEntityData().get(ROTATION);
            this.getEntityData().set(ROTATION, (rotation + ROTATION_SPEED) % 360);
            this.ground = false;

            //this.setVelocity(this.getVelocity().add(0,Math.min( (float)(ROTATION_SPEED * (this.getVelocity().lengthSquared()) / 1000), 0.04),0));
        }
        Entity owner = this.getOwner();
        if ( BOOMERANG && (dealtDamage < 1 || countDown < 1) && owner != null){
            if (!this.isOwnerAlive()) {
                if (this.level() instanceof ServerLevel serverWorld && this.pickup == Pickup.ALLOWED) {
                    this.spawnAtLocation(serverWorld, this.getPickupItem(), 0.1F);
                }

                this.discard();
            } else {
                if (!(owner instanceof Player) && this.position().distanceTo(owner.getEyePosition()) < (double)owner.getBbWidth() + 1.0) {
                    this.discard();
                    return;
                }
                if (parryCountDown < PARRY_TIME) {
                    parryCountDown++;
                }
                else {

                }

                this.setNoPhysics(true);
                Vec3 vec3d = owner.getEyePosition().add(Compat.unitVec(owner.getNearestViewDirection()).scale(0.5)).subtract(this.getEyePosition());
                //this.setPos(this.getX(), this.getY() + vec3d.y * 0.015 * (double)returnSpeed, this.getZ());
                double d = 0.05 * (double)returnSpeed;
                if (this.distanceTo(owner) <= 2) this.setDeltaMovement(this.getDeltaMovement().scale(0.05));
                this.setDeltaMovement(this.getDeltaMovement().scale(0.95).add(vec3d.normalize().scale(d)));
                if (this.returnTimer == 0) {
                    this.playSound(SoundEvents.TRIDENT_RETURN, 10.0F, 1.0F);
                }

                this.returnTimer++;
            }
        }

        if (dealtDamage > 0 && countDown > 0){
            countDown--;
        }
        super.tick();
        if (this.level().isClientSide()) {
            this.tickDiscNormal();
        }
        if (this.isInWater()){
            if (!wasInWater){
                boolean b = this.level().getBlockState(this.blockPosition()).isAir();
                boolean a = this.level().getBlockState(BlockPos.containing(this.position().add(0D,1D,0D))).isAir();
                double blockLevel = this.position().y - this.getBlockY();
                if (Math.abs(this.getXRot()) < 45 && (b || (!b && blockLevel > 0.1 && a))){
                    this.setDeltaMovement(this.getDeltaMovement().multiply(1,-BOUNCE_STRENGHT,1));
                }
            }

            wasInWater = true;
        } else if (inGroundTime < 1){
            spawnParticles(1);
        }


    }

    public boolean returning(){
        return this.returnTimer > 0;
    }

    @Nullable
    @Override
    protected EntityHitResult findHitEntity(Vec3 currentPosition, Vec3 nextPosition) {
        return this.dealtDamage < 1 ? null : super.findHitEntity(currentPosition, nextPosition);
    }

    public Vec3 bounce( BlockHitResult blockHitResult,Vec3 entityVel, double bounceStrenght){

        Vec3 DdirVec = Compat.unitVec(blockHitResult.getDirection());

        return entityVel.multiply(
                (DdirVec.x == 0) || (Math.signum(entityVel.x) == DdirVec.x) ? 1 : -1,
                (DdirVec.y == 0) || (Math.signum(entityVel.y) == DdirVec.y) ? 1 : -1,
                (DdirVec.z == 0) || (Math.signum(entityVel.z) == DdirVec.z) ? 1 : -1
        ).scale(bounceStrenght);
    }

    //? if >=1.21.11 {
    /*private @Nullable Entity lastDeflector;

    @Override
    public boolean deflect(ProjectileDeflection deflection, @Nullable Entity deflector, @Nullable net.minecraft.world.entity.EntityReference<Entity> owner, boolean fromAttack) {
        this.lastDeflector = deflector;
        return super.deflect(deflection, deflector, owner, fromAttack);
    }

    @Override
    protected void onDeflection(boolean fromAttack) {
        this.onDeflection(this.lastDeflector, fromAttack);
    }
    *///?}

    //? if <1.21.11
    @Override
    protected void onDeflection(@Nullable Entity deflector, boolean fromAttack) {
        //? if <1.21.11
        super.onDeflection(deflector, fromAttack);
        dealtDamage = 3;
        countDown = LIFE_CYCLE * 2;
        lastAffected = null;
        returnTimer = 0;

        if(deflector instanceof Projectile projectile) this.setOwner(projectile.getOwner());
        if(deflector instanceof Player playerEntity) this.setOwner(playerEntity);

        if (pDmg < MAX_DAMAGE){
            pDmg++;
        }

        Entity target = targetNearest(this.getOwner(), null,null);
        if (target != null){
            Vec3 targetPos = new Vec3(target.getEyePosition().x, (target.position().y + target.getEyePosition().y) / 2, target.getEyePosition().z);
            double vel = this.getDeltaMovement().length();
            this.setDeltaMovement(targetPos.add(this.position().reverse()).normalize().scale(vel * 1));
        }
        else {
            this.setDeltaMovement(this.getDeltaMovement().scale(1.3));
        }

        this.setNoPhysics(false);
        this.setBoundingBox(defaultBoundingBox);
        this.playSound(SoundEvents.TRIDENT_RETURN, 10.0F, 0.2F);
    }

    @Override
    public boolean canBeHitByProjectile() {
        return super.canBeHitByProjectile();
    }

    @Override
    protected void onHitBlock(BlockHitResult blockHitResult) {


        if (!interactedWithJukebox){
            Level world = this.level();
            BlockPos blockPos = blockHitResult.getBlockPos();
            Block block = world.getBlockState(blockPos).getBlock();
            if (block instanceof JukeboxBlock jukeboxBlock && (world.getBlockEntity(blockPos) instanceof JukeboxBlockEntity jukeboxBlockEntity)){
                ItemStack itemStack = this.getStack();
                ChargedProjectiles chargedProjectilesComponent = itemStack.get(DataComponents.CHARGED_PROJECTILES);
                assert chargedProjectilesComponent != null;
                ArrayList<ItemStack> list = new ArrayList<>(chargedProjectilesComponent.getItems());

                if (world.getBlockState(blockPos).getValue(JukeboxBlock.HAS_RECORD)){
                    if (list.isEmpty()){
                        ItemStack stack = jukeboxBlockEntity.getTheItem();
                        jukeboxBlockEntity.removeTheItem();
                        world.setBlock(blockPos, world.getBlockState(blockPos).setValue(JukeboxBlock.HAS_RECORD, Boolean.valueOf(false)), Block.UPDATE_CLIENTS);

                        itemStack.set(DataComponents.CHARGED_PROJECTILES, Compat.chargedProjectiles(stack));
                        interactedWithJukebox = true;
                    }
                    else {
                        ItemStack stack = jukeboxBlockEntity.getTheItem();
                        jukeboxBlockEntity.setSongItemWithoutPlaying(list.removeFirst());
                        jukeboxBlockEntity.tryForcePlaySong();
                        world.setBlock(blockPos, world.getBlockState(blockPos).setValue(JukeboxBlock.HAS_RECORD, Boolean.valueOf(true)), Block.UPDATE_CLIENTS);

                        list.add(stack);
                        itemStack.set(DataComponents.CHARGED_PROJECTILES, Compat.chargedProjectiles(list));
                        interactedWithJukebox = true;
                    }
                }
                else if (!list.isEmpty()){
                    jukeboxBlockEntity.setSongItemWithoutPlaying(list.removeFirst());
                    jukeboxBlockEntity.tryForcePlaySong();
                    world.setBlock(blockPos, world.getBlockState(blockPos).setValue(JukeboxBlock.HAS_RECORD, Boolean.valueOf(true)), Block.UPDATE_CLIENTS);

                    itemStack.set(DataComponents.CHARGED_PROJECTILES, Compat.chargedProjectiles(list));
                    interactedWithJukebox = true;
                }
            }
        }

        Vec3 eyePos = this.getEyePosition();
        Vec3 vel = this.getDeltaMovement();
        super.onHitBlock(blockHitResult);

        if (vel.lengthSqr() > 0.5 && dealtDamage > 0){
            this.setXRot(getXRot() + 20F * (float)(Math.random() > 0.5 ? -1 : 1));
            this.setDeltaMovement(bounce(blockHitResult,vel, BOUNCE_STRENGHT));
            this.setInGround(false);
            dealtDamage--;
        }
        else {
            dealtDamage = 0;
        }
    }

    public class EntityDist implements Comparator<EntityDist>{

        EntityDist(Entity entity, double distance){
            this.entity = entity;
            this.distance = distance;
        }

        Entity entity;
        double distance;

        public EntityDist() {
        }

        @Override
        public int compare(EntityDist entityDist, EntityDist t1) {
            return (int) Math.signum((entityDist.distance - t1.distance));
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult entityHitResult) {
        Entity entity = entityHitResult.getEntity();
        if (entity.equals(lastAffected))
            return;

        countDown = LIFE_CYCLE;
        Entity lastTarget = lastAffected;
        lastAffected = entity;
        float f = pDmg;
        Entity owner = this.getOwner();
        DamageSource damageSource = this.damageSources().trident(entity, (owner == null ? this : owner));
        if (this.level() instanceof ServerLevel serverWorld) {
            f = EnchantmentHelper.modifyDamage(serverWorld, Objects.requireNonNull(this.getWeaponItem()), entity, damageSource, f);
        }

        this.dealtDamage--;
        if (Compat.hurtOrSimulate(entity, damageSource, f)) {
            if (entity.getType() == EntityType.ENDERMAN) {
                return;
            }

            if (this.level() instanceof ServerLevel serverWorld) {
                EnchantmentHelper.doPostAttackEffectsWithItemSourceOnBreak(serverWorld, entity, damageSource, this.getWeaponItem(), item -> this.kill(serverWorld));
            }

            if (entity instanceof LivingEntity livingEntity) {
                this.doKnockback(livingEntity, damageSource);
                this.doPostHurtEffects(livingEntity);
            }
        }


        if (dealtDamage > 0){

            Vec3 vec3d;

            Entity target = targetNearest(owner,entity,lastTarget);

            if (target != null){
                Vec3 targetPos = new Vec3(target.getEyePosition().x, (target.position().y + target.getEyePosition().y) / 2, target.getEyePosition().z);
                double vel = this.getDeltaMovement().length();
                vec3d = targetPos.add(this.position().reverse()).normalize().scale(vel * 1);
            }
            else {
                Compat.deflect(this, ProjectileDeflection.REVERSE, entity, this.getOwner(), false);
                vec3d = this.getDeltaMovement().multiply(0.1, 0.3, 0.1);
                countDown = 0;
            }

            this.setDeltaMovement(vec3d);
            this.playSound(SoundEvents.TRIDENT_HIT, 1.0F, 1.0F);
        }
        else {
            countDown = 0;
        }

    }

    protected Entity targetNearest(Entity owner, Entity imune, Entity lastTarget){
        // Get every entity in box radius
        ArrayList<Entity> entities = new ArrayList<>(level().getEntities(owner, AABB.ofSize(this.position(),20,10,20)));

        // Entity HashMap
        HashMap<Float, Entity> hashMap = new HashMap<>();

        float dis;
        ArrayList<EntityDist> entList = new ArrayList<EntityDist>();
        for (Entity entity1 : entities){
            dis = 0;
            if (!entity1.equals(imune) && !entity1.equals(this) && entity1 instanceof LivingEntity){
                // last target gets lower priority
                if (entity1.equals(lastTarget)) dis = 10;
                dis += entity1.distanceTo(this);

                hashMap.put(dis, entity1);
                entList.add(new EntityDist(entity1, dis));
            }
        }

        // Sort entities by distance
        entList.sort(new EntityDist());

        Entity target = null;
        Vec3 targetPos = null;
        for (EntityDist entD : entList){
            targetPos = new Vec3(entD.entity.getEyePosition().x, (entD.entity.position().y + entD.entity.getEyePosition().y) / 2, entD.entity.getEyePosition().z);
            BlockHitResult blockHitResult = this.level().clip(new ClipContext(this.getEyePosition(), targetPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,this));
            if (blockHitResult.getType() == HitResult.Type.ENTITY || blockHitResult.getType() == HitResult.Type.MISS){
                target = entD.entity;
                break;
            }
        }

        return target;

    }

    @Override
    protected boolean tryPickup(Player player) {
        if (parryCountDown <= 0 || !BOOMERANG){
            return super.tryPickup(player) || this.isNoPhysics() && this.ownedBy(player) && player.getInventory().add(this.getPickupItem());
        }
        AABB temp = this.defaultBoundingBox.inflate(2,2,2);
        this.setBoundingBox(temp);
        this.parryCountDown -= 2;
        return false;
    }

    @Override
    public ItemStack getWeaponItem() {
        return this.getPickupItemStackOrigin();
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.COPPER_DISC);
    }

    @Override
    public void playerTouch(Player player) {
        if (this.ownedBy(player) || this.getOwner() == null) {
            super.playerTouch(player);
        }
    }

    public void setHeldItemStack(ItemStack value) {
        if (!value.isEmpty()) {
            value = value.copyWithCount(1);
        }

        this.setAsStackHolder(value);
        this.getEntityData().set(ITEM_STACK, value);
    }

    public void setRotation(float value) {
        this.getEntityData().set(ROTATION,(180 + value) % 360);
    }

    public float getRotation(){
        return this.getEntityData().get(ROTATION) - 180F;
    }

    /// The spin drawn on the client, between this tick's and the last: the synced rotation only changes once a
    /// tick, in big steps, so the client spins its own copy and the renderer interpolates it.
    private float spin;
    private float spinO;
    private boolean spinStarted;

    public float getSpin(float partialTick) {
        return Mth.lerp(partialTick, this.spinO, this.spin);
    }

    private void tickSpin() {
        if (!this.spinStarted) {
            this.spin = this.getRotation();
            this.spinStarted = true;
        }
        if (this.spin > 3600.0F) {
            this.spin -= 3600.0F;
        }
        this.spinO = this.spin;
        if (this.inGroundTime < 1) {
            this.spin += ROTATION_SPEED;
        }
    }

    /// The normal of the disc's face, on the client. It is carried along the flight path: each tick it only loses
    /// the part along the new direction of flight, so the disc stays in the plane of its motion and turns only as
    /// much as the path does. Yaw and pitch, worked out from the velocity, swing wildly when it flies straight up or
    /// down, or bounces back, and the disc and its trail twisted with them.
    private Vec3 discNormal;
    private Vec3 discNormalO;

    private void tickDiscNormal() {
        if (this.discNormal == null) {
            this.discNormal = new Vec3(0.0, 1.0, 0.0);
        }
        this.discNormalO = this.discNormal;
        Vec3 velocity = this.getDeltaMovement();
        if (this.inGroundTime < 1 && velocity.lengthSqr() > 1.0E-6) {
            Vec3 direction = velocity.normalize();
            Vec3 normal = this.discNormal.subtract(direction.scale(this.discNormal.dot(direction)));
            if (normal.lengthSqr() < 1.0E-4) {
                // Flying straight along the old normal: any face across the flight will do
                normal = direction.cross(Math.abs(direction.x) < 0.9 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 0.0, 1.0));
            }
            this.discNormal = normal.normalize();
        }
    }

    public Vec3 getDiscNormal(float partialTick) {
        if (this.discNormal == null) return new Vec3(0.0, 1.0, 0.0);
        Vec3 normal = this.discNormalO.lerp(this.discNormal, partialTick);
        return normal.lengthSqr() < 1.0E-6 ? this.discNormal : normal.normalize();
    }

    @Override
    public Vec3 trailNormal(float partialTick) {
        return this.getDiscNormal(partialTick);
    }

    /// The disc is drawn around this point, so its trail starts here too.
    @Override
    public Vec3 trailOrigin(float partialTick) {
        return this.getPosition(partialTick).add(0.0, RENDER_HEIGHT, 0.0);
    }

    /// Height above the entity's position that the renderer draws the disc at.
    public static final double RENDER_HEIGHT = 0.15;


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
        data.putStack("Item", this.getStack());
        if (!this.getStack().isEmpty()) {
            data.putFloat("ItemRotation", this.getRotation());
        }
    }

    private void loadExtra(SaveData data) {
        ItemStack itemStack = data.getStack("Item");
        this.setHeldItemStack(itemStack);
        if (!itemStack.isEmpty()) {
            this.setRotation(data.getFloat("ItemRotation", 0.0F));
        }
    }

    @Override
    public void tickDespawn() {
        if (this.pickup != Pickup.ALLOWED) {
            super.tickDespawn();
        }
    }

    public int getColor() {
        return 15170646;
    }

    /// The trail only grows while the disc flies: not once it is stuck in the ground or in water.
    @Override
    public float trailWidth() {
        return this.inGroundTime < 1 && !this.isInWater() ? 1.0F : 0.0F;
    }

    private void spawnParticles(int amount) {
        if (amount <= 0) return;
        ArrayList<ItemStack> list = new ArrayList<>(Objects.requireNonNull(getStack().get(DataComponents.CHARGED_PROJECTILES)).getItems());
        CopperDiscItem.Music music = CopperDiscItem.getMusic(list.isEmpty()? null : list.getFirst());
        RibbonTrailEffect.attach(music.getParticleType(), music.getColor(), this, 0.5F, 8);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ITEM_STACK, getDefaultPickupItem());
        builder.define(ROTATION, 0F);
    }

    private void setAsStackHolder(ItemStack stack) {
        // Item stacks only remember the entity showing them (like item frames do) before 26.1
        //? if <26.1 {
        if (!stack.isEmpty() && stack.getEntityRepresentation() != this) {
            stack.setEntityRepresentation(this);
        }
        //?}
    }


    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> data) {
        if (data.equals(ITEM_STACK)) {
            this.setAsStackHolder(this.getStack());
        }
    }

    public ItemStack getStack(){
        return this.getEntityData().get(ITEM_STACK);
    }
}
