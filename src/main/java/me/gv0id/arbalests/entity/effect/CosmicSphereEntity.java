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

/// Client-only: the shockwave of a Cosmic Disc being claimed. A sphere of the end's starfield grows out from where it
/// lay, far, its inside face showing; every block it takes in shows the starfield. A moment after it is done growing a
/// second sphere follows it out from the middle, putting everything back as it goes. Drawn by CosmicSphereRenderer.
/// Never saved, never sent.
public class CosmicSphereEntity extends Entity {
    /// How fast the first sphere grows and how far (blocks a tick, blocks); when the second sets off after it (ticks)
    /// and how fast it grows.
    public static final float SPEED = 1.6F;
    public static final float MAX_RADIUS = 48.0F;
    public static final int CLEAR_AFTER = 50;
    public static final float CLEAR_SPEED = 2.0F;
    /// The blocks taken in so far (open to the air: the others can't be seen), nearest first; those before cleared
    /// are put back.
    public final List<BlockPos> blocks = new ArrayList<>();
    public final List<BlockState> states = new ArrayList<>();
    public int cleared;
    private float scanned = -1.0F;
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

    /// The first sphere's radius now (blocks).
    public float radius(float partialTick) {
        return Math.min(MAX_RADIUS, (this.tickCount + partialTick) * SPEED);
    }

    /// The second sphere's radius now (blocks; below 0 before it sets off).
    public float clearRadius(float partialTick) {
        return (this.tickCount + partialTick - CLEAR_AFTER) * CLEAR_SPEED;
    }

    @Override
    public void tick() {
        float clear = this.clearRadius(0.0F);
        if (clear > MAX_RADIUS + 1.0F) {
            this.discard();
            return;
        }
        float radius = this.radius(0.0F);
        if (radius > this.scanned) {
            this.takeIn(this.scanned, radius);
            this.scanned = radius;
        }
        while (this.cleared < this.blocks.size() && this.distance(this.blocks.get(this.cleared)) < clear) this.cleared++;
    }

    private double distance(BlockPos pos) {
        double ox = pos.getX() + 0.5 - this.getX(), oy = pos.getY() + 0.5 - this.getY(), oz = pos.getZ() + 0.5 - this.getZ();
        return Math.sqrt(ox * ox + oy * oy + oz * oz);
    }

    /// Takes in the open blocks from inner (exclusive) to outer blocks out, nearest first.
    private void takeIn(float inner, float outer) {
        BlockPos centre = this.blockPosition();
        int reach = (int) Math.ceil(outer);
        double in2 = inner < 0.0F ? -1.0 : inner * (double) inner, out2 = outer * (double) outer;
        List<BlockPos> found = new ArrayList<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                double h2 = dx * (double) dx + dz * (double) dz;
                if (h2 > out2) continue;
                int high = (int) Math.floor(Math.sqrt(out2 - h2));
                int low = in2 - h2 < 0.0 ? 0 : (int) Math.floor(Math.sqrt(in2 - h2)) + 1;
                for (int dy = low; dy <= high; dy++) {
                    double d2 = h2 + dy * (double) dy;
                    if (d2 <= in2 || d2 > out2) continue;
                    this.consider(pos.set(centre.getX() + dx, centre.getY() + dy, centre.getZ() + dz), found);
                    if (dy != 0) this.consider(pos.set(centre.getX() + dx, centre.getY() - dy, centre.getZ() + dz), found);
                }
            }
        }
        found.sort(java.util.Comparator.comparingDouble(this::distance));
        for (BlockPos p : found) {
            this.blocks.add(p);
            this.states.add(this.level().getBlockState(p));
        }
    }

    private void consider(BlockPos.MutableBlockPos pos, List<BlockPos> found) {
        BlockState state = this.level().getBlockState(pos);
        if (state.isAir() || state.getRenderShape() != RenderShape.MODEL || !this.open(pos)) return;
        found.add(pos.immutable());
    }

    /// Whether a block can be seen: something next to it is air.
    private boolean open(BlockPos pos) {
        for (net.minecraft.core.Direction side : net.minecraft.core.Direction.values()) {
            if (this.level().getBlockState(pos.relative(side)).isAir()) return true;
        }
        return false;
    }

    /// Drawn from any distance, whether its middle is in view or not (its spheres reach far round it).
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    //? if <1.21.2 {
    /*@Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(MAX_RADIUS + 1.0);
    }
    *///?}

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
