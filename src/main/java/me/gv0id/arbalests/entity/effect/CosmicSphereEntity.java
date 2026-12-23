package me.gv0id.arbalests.entity.effect;

import java.util.ArrayList;
import java.util.List;
import me.gv0id.arbalests.entity.ModEntityType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
//? if <1.21.6 {
import net.minecraft.nbt.CompoundTag;
//?}

/// Client-only: the last shockwave of a Cosmic Disc being claimed (see CosmicClaim). A band of the end's starfield
/// sweeps out over the ground from where it lay, white at both its edges, a dark sphere just past its outer edge: its
/// outer edge grows out first, every block it takes in showing the starfield, then its inner edge sets off after it,
/// faster, putting everything back, and catches it up just as it gets as far as it goes: the band closes, and it is gone.
/// Drawn by CosmicSphereRenderer. Never saved, never sent.
public class CosmicSphereEntity extends Entity {
    /// How fast the first sphere grows over all of it (slow while small, faster the bigger) and how far (blocks a tick, blocks); when the second sets off after it (ticks).
    public static final float SPEED = 4.0F;
    public static final float MAX_RADIUS = 300.0F;
    public static final int CLEAR_AFTER = 25;
    /// When the second catches the first up, as far out as it goes (ticks).
    public static final float MEET = Math.max(CLEAR_AFTER + 1.0F, MAX_RADIUS / SPEED);
    /// The last of it, both edges and the dark sphere fading as they meet (ticks), and when it is gone.
    public static final int FADING = 5;
    public static final int GONE = (int) Math.ceil(MEET);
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
        ALIVE.add(entity);
    }

    /// Those there are now.
    private static final List<CosmicSphereEntity> ALIVE = new ArrayList<>();

    public static List<CosmicSphereEntity> alive(Level level) {
        ALIVE.removeIf(entity -> entity.isRemoved() || entity.level() != level);
        return ALIVE;
    }

    /// The first sphere's radius now (blocks).
    public float radius(float partialTick) {
        return radiusAt(this.tickCount + partialTick);
    }

    public static float radiusAt(float age) {
        return age <= 0.0F ? 0.0F : Math.min(MAX_RADIUS, MAX_RADIUS * me.gv0id.arbalests.entity.projectile.CosmicClaim.opening(age / MEET));
    }

    /// The second sphere's radius now (blocks; below 0 before it sets off).
    public float clearRadius(float partialTick) {
        return MAX_RADIUS * me.gv0id.arbalests.entity.projectile.CosmicClaim.opening((this.tickCount + partialTick - CLEAR_AFTER) / (MEET - CLEAR_AFTER));
    }

    /// How much of the outer edge (and the dark sphere past it) and of the inner edge still shows (1 to 0).
    public float outerShows(float partialTick) {
        return Math.max(0.0F, Math.min(1.0F, (MEET - this.tickCount - partialTick) / FADING));
    }

    public float innerShows(float partialTick) {
        return this.outerShows(partialTick);
    }

    @Override
    public void tick() {
        float clear = this.clearRadius(0.0F);
        if (this.tickCount >= GONE) {
            this.discard();
            return;
        }
        float radius = this.radius(0.0F);
        // (its blocks aren't needed where it is drawn over the whole screen)
        if (radius > this.scanned && this.level().isClientSide() && !me.gv0id.arbalests.client.render.StarfieldPass.active()) {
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

    private void column(int x, int z, List<Found> found) {
        me.gv0id.arbalests.util.Surface.column(this.level(), x, z, (pos, state, whole, faces) ->
                found.add(new Found(x, pos.getY(), z, this.distance(x, pos.getY(), z), (byte) faces, whole ? null : state)));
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
