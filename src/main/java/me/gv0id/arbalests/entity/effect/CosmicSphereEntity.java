package me.gv0id.arbalests.entity.effect;

import java.util.ArrayList;
import java.util.List;
import me.gv0id.arbalests.entity.ModEntityType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
//? if <1.21.6 {
import net.minecraft.nbt.CompoundTag;
//?}

/// Client-only: the shockwave of a Cosmic Disc being claimed, a sphere growing out from where it lay. The blocks its
/// shell passes through show the end's starfield as it goes (drawn by CosmicSphereRenderer). Never saved, never sent.
public class CosmicSphereEntity extends Entity {
    /// How fast it grows (blocks a tick), how big it gets and how thick its shell is (blocks).
    public static final float SPEED = 0.7F;
    public static final float MAX_RADIUS = 16.0F;
    public static final float SHELL = 1.5F;
    /// The blocks in its shell now (open to the air: the others can't be seen).
    public final List<BlockPos> shell = new ArrayList<>();
    public final List<BlockState> states = new ArrayList<>();
    private static int nextId = -2_000_000;

    public CosmicSphereEntity(EntityType<? extends CosmicSphereEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /// Adds a sphere growing from (x, y, z) to the client's world.
    public static void spawn(net.minecraft.client.multiplayer.ClientLevel level, double x, double y, double z) {
        CosmicSphereEntity entity = new CosmicSphereEntity(ModEntityType.COSMIC_SPHERE, level);
        entity.setId(nextId--);
        if (nextId > -1_000_100) nextId = -2_000_000;
        entity.setPos(x, y, z);
        level.addEntity(entity);
    }

    public float radius(float partialTick) {
        return (this.tickCount + partialTick) * SPEED;
    }

    @Override
    public void tick() {
        float radius = this.radius(0.0F);
        if (radius - SHELL > MAX_RADIUS) {
            this.discard();
            return;
        }
        this.shell.clear();
        this.states.clear();
        float inner = Math.max(0.0F, radius - SHELL);
        float outer = Math.min(radius, MAX_RADIUS);
        int reach = (int) Math.ceil(outer) + 1;
        double cx = this.getX(), cy = this.getY(), cz = this.getZ();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                for (int dy = -reach; dy <= reach; dy++) {
                    pos.set(Math.floor(cx) + dx, Math.floor(cy) + dy, Math.floor(cz) + dz);
                    double ox = pos.getX() + 0.5 - cx, oy = pos.getY() + 0.5 - cy, oz = pos.getZ() + 0.5 - cz;
                    double d = Math.sqrt(ox * ox + oy * oy + oz * oz);
                    if (d < inner || d > outer) continue;
                    BlockState state = this.level().getBlockState(pos);
                    if (state.isAir() || state.getRenderShape() != RenderShape.MODEL || !this.open(pos)) continue;
                    this.shell.add(pos.immutable());
                    this.states.add(state);
                }
            }
        }
    }

    /// Whether a block can be seen: something next to it is air.
    private boolean open(BlockPos pos) {
        for (net.minecraft.core.Direction side : net.minecraft.core.Direction.values()) {
            if (this.level().getBlockState(pos.relative(side)).isAir()) return true;
        }
        return false;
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
