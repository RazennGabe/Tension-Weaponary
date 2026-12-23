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

/// Client-only: the last shockwave of a Cosmic Disc being claimed (see CosmicClaim). A band of the end's starfield
/// sweeps out over the ground from where it lay, white at both its edges, a dark sphere just past its outer edge: its
/// outer edge grows out first, every block it takes in showing the starfield, and before it is done its inner edge
/// follows, putting everything back. The outer edge (and the dark sphere) fade away, then the inner, and it is gone.
/// Drawn by CosmicSphereRenderer. Never saved, never sent.
public class CosmicSphereEntity extends Entity {
    /// How fast the first sphere grows and how far (blocks a tick, blocks); when the second sets off after it (ticks)
    /// and how fast it grows.
    public static final float SPEED = 4.0F;
    public static final float MAX_RADIUS = 200.0F;
    public static final int CLEAR_AFTER = 25;
    public static final float CLEAR_SPEED = 3.2F;
    /// When the outer edge starts fading away, the inner, how long each takes, and when it is gone (ticks).
    public static final int OUTER_FADES = 55;
    public static final int INNER_FADES = 85;
    public static final int FADING = 20;
    public static final int GONE = INNER_FADES + FADING;
    /// The whole blocks taken in so far (those at the surface: the others can't be seen), nearest first; those before
    /// cleared are put back. Where each is, how far out its middle is, and its sides open to the air (a bit for each
    /// Direction, by its 3D data value).
    public int[] xs = new int[1024], ys = new int[1024], zs = new int[1024];
    public float[] distances = new float[1024];
    public byte[] faces = new byte[1024];
    public int count;
    /// The others (plants and such), any order.
    public final List<Odd> odd = new ArrayList<>();

    public record Odd(BlockPos pos, BlockState state, float distance) {
    }

    private record Found(int x, int y, int z, float distance, byte faces, BlockState odd) {
    }

    /// Found in a column already swept, but further than the edge has got (well above or below the middle).
    private List<Found> pending = new ArrayList<>();
    /// How far down from the top of a column its open side is followed (blocks).
    private static final int DEEP = 24;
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

    /// How much of the outer edge (and the dark sphere past it) and of the inner edge still shows (1 to 0).
    public float outerShows(float partialTick) {
        return fading(this.tickCount + partialTick - OUTER_FADES);
    }

    public float innerShows(float partialTick) {
        return fading(this.tickCount + partialTick - INNER_FADES);
    }

    private static float fading(float since) {
        return since <= 0.0F ? 1.0F : Math.max(0.0F, 1.0F - since / FADING);
    }

    @Override
    public void tick() {
        float clear = this.clearRadius(0.0F);
        if (this.tickCount >= GONE) {
            this.discard();
            return;
        }
        float radius = this.radius(0.0F);
        if (radius > this.scanned) {
            this.takeIn(this.scanned, radius);
            this.scanned = radius;
        }
        while (this.cleared < this.count && this.distances[this.cleared] < clear) this.cleared++;
    }

    private float distance(int x, int y, int z) {
        double ox = x + 0.5 - this.getX(), oy = y + 0.5 - this.getY(), oz = z + 0.5 - this.getZ();
        return (float) Math.sqrt(ox * ox + oy * oy + oz * oz);
    }

    /// Takes in what can be seen of the ground from inner (exclusive) to outer blocks out, nearest first. Only the
    /// columns between the two are looked at, each from its top down to the lowest of the ones next to it.
    private void takeIn(float inner, float outer) {
        BlockPos centre = this.blockPosition();
        int reach = (int) Math.floor(outer);
        double in2 = inner < 0.0F ? -1.0 : inner * (double) inner, out2 = outer * (double) outer;
        List<Found> found = this.pending;
        for (int dx = -reach; dx <= reach; dx++) {
            int far = (int) Math.floor(Math.sqrt(out2 - dx * (double) dx));
            int near = in2 < dx * (double) dx ? 0 : (int) Math.floor(Math.sqrt(in2 - dx * (double) dx)) + 1;
            for (int dz = near; dz <= far; dz++) {
                this.column(centre.getX() + dx, centre.getZ() + dz, found);
                if (dz != 0) this.column(centre.getX() + dx, centre.getZ() - dz, found);
            }
        }
        List<Found> now = new ArrayList<>(), later = new ArrayList<>();
        for (Found f : found) (f.distance() <= outer ? now : later).add(f);
        this.pending = later;
        now.sort(java.util.Comparator.comparingDouble(Found::distance));
        for (Found f : now) {
            if (f.odd() != null) {
                this.odd.add(new Odd(new BlockPos(f.x(), f.y(), f.z()), f.odd(), f.distance()));
                continue;
            }
            if (this.count == this.xs.length) {
                int size = this.count * 2;
                this.xs = java.util.Arrays.copyOf(this.xs, size);
                this.ys = java.util.Arrays.copyOf(this.ys, size);
                this.zs = java.util.Arrays.copyOf(this.zs, size);
                this.distances = java.util.Arrays.copyOf(this.distances, size);
                this.faces = java.util.Arrays.copyOf(this.faces, size);
            }
            this.xs[this.count] = f.x();
            this.ys[this.count] = f.y();
            this.zs[this.count] = f.z();
            this.distances[this.count] = f.distance();
            this.faces[this.count++] = f.faces();
        }
    }

    private int top(int x, int z) {
        return this.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z);
    }

    private void column(int x, int z, List<Found> found) {
        // (only where this client has the chunk: past its view the world isn't there)
        if (!this.level().getChunkSource().hasChunk(x >> 4, z >> 4)) return;
        int top = this.top(x, z);
        int north = this.top(x, z - 1), south = this.top(x, z + 1), west = this.top(x - 1, z), east = this.top(x + 1, z);
        int low = Math.min(Math.min(north, south), Math.min(west, east));
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean ground = false, covered = false;
        for (int y = top - 1; y >= top - DEEP && (!ground || y >= low); y--) {
            BlockState state = this.level().getBlockState(pos.set(x, y, z));
            boolean whole = !state.isAir() && state.isCollisionShapeFullBlock(this.level(), pos);
            if (!state.isAir() && state.getRenderShape() == RenderShape.MODEL) {
                if (whole) {
                    // (up, north, south, west, east)
                    int open = (covered ? 0 : 2) | (north <= y ? 4 : 0) | (south <= y ? 8 : 0) | (west <= y ? 16 : 0) | (east <= y ? 32 : 0);
                    if (open != 0) found.add(new Found(x, y, z, this.distance(x, y, z), (byte) open, null));
                } else found.add(new Found(x, y, z, this.distance(x, y, z), (byte) 0, state));
            }
            covered = whole;
            ground |= whole;
        }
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
