package me.gv0id.arbalests.entity.effect;

import me.gv0id.arbalests.entity.ModEntityType;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
//? if <1.21.6 {
import net.minecraft.nbt.CompoundTag;
//?}

import java.util.function.Predicate;

/// Client-only carrier for a Copper Disc's underwater sonic boom ring. Particles are drawn after the water, so the water's
/// surface hides anything under it from above; entities are drawn before it, so a ring drawn by this entity shows
/// through the water like a fish does. Never saved, never sent: the client adds it to its own world.
public class WakeRingEntity extends Entity {
    /// The ring (a client particle, ticked and drawn through this entity).
    public Object ring;
    /// Ticks the ring; false once it is done. Set by the client.
    public static Predicate<Object> TICK_RING = ring -> false;
    /// Ids for these entities, apart from the ones the server hands out.
    private static int nextId = -1_000_000;

    public WakeRingEntity(EntityType<? extends WakeRingEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /// Adds a ring at (x, y, z) to the client's world.
    public static void spawn(Level level, double x, double y, double z, Object ring) {
        WakeRingEntity entity = new WakeRingEntity(ModEntityType.WAKE_RING, level);
        entity.setId(nextId--);
        if (nextId > -1000) nextId = -1_000_000;
        // (its box, which decides when it's on screen, is centred on the ring: the ring draws itself where it is)
        entity.setPos(x, y - ModEntityType.WAKE_RING.getHeight() / 2.0, z);
        entity.ring = ring;
        // (a dedicated server loads this class too, without any of the client's: none of those in what it says it takes)
        ((net.minecraft.client.multiplayer.ClientLevel) level).addEntity(entity);
    }

    @Override
    public void tick() {
        if (this.ring == null || !TICK_RING.test(this.ring)) this.discard();
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    //? if >=1.21.2 {
    @Override
    public boolean hurtServer(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }
    //?}

    //? if >=1.21.6 {
    /*@Override
    protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput output) {
    }
    *///?} else {
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
    //?}
}
