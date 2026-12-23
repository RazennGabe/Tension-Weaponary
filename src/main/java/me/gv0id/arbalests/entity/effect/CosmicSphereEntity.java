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
/// sweeps out over the ground from where it lay, white at both its edges, its wall just past its outer edge, starfield from
/// outside and black from within: its
/// outer edge grows out first, every block it takes in showing the starfield, then its inner edge sets off after it,
/// faster, putting everything back, and catches it up just as it gets as far as it goes: the band closes, and it is gone.
/// Drawn by CosmicSphereRenderer. Never saved, never sent. A dedicated server loads this class too, without any of the
/// client's: none of those may be in what its methods take or return, nor be handed on as something they extend.
public class CosmicSphereEntity extends Entity {
    /// How fast the first sphere grows over all of it (slow while small, faster the bigger) and how far (blocks a tick, blocks); when the second sets off after it (ticks).
    public static final float SPEED = 4.0F;
    public static final float MAX_RADIUS = 300.0F;
    public static final int CLEAR_AFTER = 25;
    /// It would be all grown after GROWS ticks; but from this share of them on it loses its speed, evenly, still just as it
    /// gets to its full size.
    private static final float GROWS = MAX_RADIUS / SPEED;
    public static final float SLOWS = 0.8F;
    private static final float SLOWS_AT = me.gv0id.arbalests.entity.projectile.CosmicClaim.opening(SLOWS);
    /// (twice as long as at the speed it had, for what was left)
    private static final float SLOWING = 2.0F * GROWS * (1.0F - SLOWS_AT)
            / ((me.gv0id.arbalests.entity.projectile.CosmicClaim.opening(SLOWS + 0.005F) - me.gv0id.arbalests.entity.projectile.CosmicClaim.opening(SLOWS - 0.005F)) / 0.01F);
    /// When it is at its full size, and the second catches it up (ticks).
    public static final float MEET = Math.max(CLEAR_AFTER + 1.0F, GROWS * SLOWS + SLOWING);
    /// The last of it, both edges and the dark sphere fading as they meet (ticks), and when it is gone.
    public static final int FADING = 5;
    /// The far shockwave, a ring of starfield setting off with it and always ahead of it: when (ticks);
    /// how fast it sets off (blocks a tick), how much quicker it gets every tick (share) and the fastest it goes; and how
    /// far either side its ring reaches (blocks, and a share of how far out it is) and the widest it gets in all. It runs on
    /// without end: for each player, until it is over them and out of their sight.
    public static final int FAR_AFTER = 0;
    public static final float FAR_FIRST = 2.1F;
    public static final float FAR_QUICKENS = 0.0286F;
    public static final float FAR_FASTEST = 40.0F;
    public static final float FAR_HALF = 2.0F;
    public static final float FAR_THICKENS = 0.05F;
    public static final float FAR_WIDEST = 100.0F;
    /// When it is at its fastest (ticks after it sets off), and how far out it is then.
    private static final float FAR_STEADY = (float) Math.log(FAR_FASTEST / FAR_FIRST) / FAR_QUICKENS;
    private static final float FAR_STEADY_AT = (FAR_FASTEST - FAR_FIRST) / FAR_QUICKENS;
    /// Seen from far off, its wall keeps its full size a while (HOLDS ticks), then flickers, hardly at first and harder all
    /// along (LINGERS ticks), getting smaller, as if about to collapse on itself: lots of small flutters (how much of its
    /// size, and ticks each) and now and then a big lurch, mostly inward (how much of its size at most; one in most
    /// stretches of LURCH_EVERY ticks), no two booms the same. COLLAPSES: how much smaller it gets in all; then it bursts
    /// out to BURSTS times its full size (BURST_TIME ticks), slowing as it gets there, and falls back in on itself, slowly
    /// at first and quicker and quicker, down to nothing (COMPRESS_TIME ticks), solid to the last.
    /// From its very start, though, it ripples a little, slowly and softly (RIPPLES of its size, RIPPLE_TIME ticks each).
    public static final float RIPPLES = 0.07F;
    public static final float RIPPLE_TIME = 6.0F;
    public static final float HOLDS = 4.0F;
    public static final float LINGERS = 20.0F;
    public static final float FLUTTERS = 0.2F;
    public static final float FLUTTER_TIME = 3.2F;
    public static final float LURCHES = 0.32F;
    public static final float LURCH_EVERY = 7.0F;
    public static final float COLLAPSES = 0.25F;
    public static final float BURSTS = 1.0F;
    /// Its last burst never gets past its full size, whatever its flickers: held back over the last of it (share).
    public static final float HELD = 0.01F;
    /// The burst's own flicker, tiny and soft (how much of its size at most, and ticks each).
    public static final float BURST_FLUTTERS = 0.03F;
    public static final float BURST_FLUTTER_TIME = 2.8F;
    public static final float BURST_TIME = 6.0F;
    public static final float COMPRESS_TIME = 10.0F;
    /// How much quicker it falls in at the end than at first.
    private static final float COMPRESS_QUICKENS = 2.4F;
    /// When all but its far shockwave is gone.
    public static final int GONE = (int) Math.ceil(MEET + HOLDS + LINGERS + BURST_TIME + COMPRESS_TIME);
    /// The furthest its blocks are looked for, where they are drawn one by one.
    private static final float SCANNED = MAX_RADIUS;
    /// Its middle. The entity itself stays by the camera: it runs and is drawn wherever that is, however far off its
    /// middle is and whether anything is loaded there.
    public net.minecraft.world.phys.Vec3 centre = net.minecraft.world.phys.Vec3.ZERO;

    private void follow() {
        net.minecraft.world.phys.Vec3 eye = me.gv0id.arbalests.client.render.CameraShake.eye();
        this.setPos(eye.x, eye.y, eye.z);
        this.xo = this.xOld = this.getX();
        this.yo = this.yOld = this.getY();
        this.zo = this.zOld = this.getZ();
    }

    /// How far out the middle of the far shockwave's ring is (blocks; below 0 when there is none), and how far either side.
    public float farRadius(float partialTick) {
        return farRadiusAt(this.tickCount + partialTick);
    }

    public static float farRadiusAt(float age) {
        age -= FAR_AFTER;
        if (age <= 0.0F) return -1.0F;
        return age < FAR_STEADY ? FAR_FIRST / FAR_QUICKENS * (float) Math.expm1(FAR_QUICKENS * age) : FAR_STEADY_AT + (age - FAR_STEADY) * FAR_FASTEST;
    }

    public float farHalf(float partialTick) {
        float radius = this.farRadius(partialTick);
        return Math.min(FAR_WIDEST / 2.0F, FAR_HALF + FAR_THICKENS * radius)
                * Math.max(0.0F, Math.min(1.0F, (this.tickCount + partialTick - FAR_AFTER) / 7.0F));
    }

    /// How far its ring is past the camera, all of it (blocks; below 0: still on its way, or going over).
    private double farPast() {
        return this.farRadius(0.0F) - this.farHalf(0.0F) - me.gv0id.arbalests.client.render.CameraShake.eye().distanceTo(this.centre);
    }

    /// Whether any of its ring may be in sight: near enough to the camera for the ground under it to be drawn.
    public boolean farInSight(float partialTick) {
        double off = me.gv0id.arbalests.client.render.CameraShake.eye().distanceTo(this.centre) - this.farRadius(partialTick);
        return Math.abs(off) <= this.farHalf(partialTick) + sight();
    }

    /// The furthest the ground is drawn (blocks; to the corners of the chunks, and some up or down).
    private static double sight() {
        return net.minecraft.client.Minecraft.getInstance().options.getEffectiveRenderDistance() * 16 * 1.5 + 64.0;
    }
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

    /// From this far off (blocks) it is heard going off, softly, before its boom gets there.
    private static final double FAR_HEARD = 60.0;

    /// Adds a sphere growing from (x, y, z) to the client's world.
    public static void spawn(Level level, double x, double y, double z) {
        CosmicSphereEntity entity = new CosmicSphereEntity(ModEntityType.COSMIC_SPHERE, level);
        entity.setId(nextId--);
        if (nextId > -1_000_100) nextId = -2_000_000;
        entity.centre = new net.minecraft.world.phys.Vec3(x, y, z);
        entity.follow();
        ((net.minecraft.client.multiplayer.ClientLevel) level).addEntity(entity);
        ALIVE.add(entity);
        // (not right by it: the whole boom is there within a second)
        if (me.gv0id.arbalests.client.render.CameraShake.eye().distanceTo(entity.centre) > FAR_HEARD) me.gv0id.arbalests.client.sound.ClaimBoomSound.far(x, y, z);
    }

    /// Only tells of a claim going on, for the screens of those too far off for the disc itself to be there (see
    /// ClaimOverlay): from the click on, until all of that is over. Nothing to see or hear itself.
    private boolean tells;
    /// (or only sounds, in the End, as an explosion elsewhere does from far off)
    private boolean sounds;
    private static final List<CosmicSphereEntity> TOLD = new ArrayList<>();

    public static void tell(Level level, double x, double y, double z, boolean sounds) {
        CosmicSphereEntity entity = new CosmicSphereEntity(ModEntityType.COSMIC_SPHERE, level);
        entity.setId(nextId--);
        if (nextId > -1_000_100) nextId = -2_000_000;
        entity.tells = true;
        entity.sounds = sounds;
        entity.centre = new net.minecraft.world.phys.Vec3(x, y, z);
        entity.follow();
        ((net.minecraft.client.multiplayer.ClientLevel) level).addEntity(entity);
        if (!sounds) TOLD.add(entity);
    }

    public static List<CosmicSphereEntity> told(Level level) {
        TOLD.removeIf(entity -> entity.isRemoved() || entity.level() != level);
        return TOLD;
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
        if (age <= 0.0F) return 0.0F;
        if (age < GROWS * SLOWS) return MAX_RADIUS * me.gv0id.arbalests.entity.projectile.CosmicClaim.opening(age / GROWS);
        float left = Math.max(0.0F, 1.0F - (age - GROWS * SLOWS) / SLOWING);
        return MAX_RADIUS * (1.0F - (1.0F - SLOWS_AT) * left * left);
    }

    /// The second sphere's radius now (blocks; below 0 before it sets off).
    public float clearRadius(float partialTick) {
        return MAX_RADIUS * me.gv0id.arbalests.entity.projectile.CosmicClaim.opening((this.tickCount + partialTick - CLEAR_AFTER) / (MEET - CLEAR_AFTER));
    }

    /// How much of the outer edge (and the dark sphere past it) and of the inner edge still shows (1 to 0).
    public float outerShows(float partialTick) {
        return Math.max(0.0F, Math.min(1.0F, (MEET - this.tickCount - partialTick) / FADING));
    }

    /// How much of its wall shows from far off: all of it, until it has fallen in to nothing.
    public float farShows(float partialTick) {
        return this.compressing(partialTick) < 1.0F ? 1.0F : 0.0F;
    }

    /// How far along falling back in on itself it is (0 to 1).
    private float compressing(float partialTick) {
        return Math.max(0.0F, Math.min(1.0F, (this.tickCount + partialTick - MEET - HOLDS - LINGERS - BURST_TIME) / COMPRESS_TIME));
    }

    /// How big its wall is from far off, against its size (1: as it is).
    public float flicker(float partialTick) {
        float size = this.unheld(partialTick), over = size - 1.0F + HELD;
        // (its last burst held back harder and harder as it gets to its full size; its flickers before that aren't)
        boolean bursting = this.tickCount + partialTick >= MEET + HOLDS + LINGERS;
        return bursting && over > 0.0F ? 1.0F - HELD * (float) Math.exp(-over / HELD) : size;
    }

    private float unheld(float partialTick) {
        float since = this.tickCount + partialTick - MEET - HOLDS;
        float age = this.tickCount + partialTick;
        float ripple = RIPPLES * smooth(age / 12.0F) * this.flutter(age / RIPPLE_TIME, 6);
        if (since <= 0.0F) return 1.0F + ripple;
        float left = 1.0F - COLLAPSES;
        if (since >= LINGERS) {
            float rest = 1.0F - Math.min(1.0F, (since - LINGERS) / BURST_TIME);
            float size = left + (BURSTS - left) * (1.0F - rest * rest * rest)
                    + BURST_FLUTTERS * smooth((since - LINGERS) / 3.0F) * this.flutter(since / BURST_FLUTTER_TIME, 9);
            return size * (1.0F - (float) (Math.expm1(COMPRESS_QUICKENS * this.compressing(partialTick)) / Math.expm1(COMPRESS_QUICKENS)));
        }
        float on = since / LINGERS;
        // (ramping up from nothing, still again just as it bursts)
        float still = smooth((LINGERS - since) / 5.0F);
        return 1.0F - COLLAPSES * (float) Math.pow(on, 1.6)
                + still * (ripple + FLUTTERS * (float) Math.pow(on, 0.8) * this.flutter(since / FLUTTER_TIME, 0) + LURCHES * (float) Math.pow(on, 0.8) * this.lurch(since / LURCH_EVERY));
    }

    private static float smooth(float s) {
        s = Math.max(0.0F, Math.min(1.0F, s));
        return s * s * (3.0F - 2.0F * s);
    }

    /// This boom's own randomness.
    private final int unrest = this.random.nextInt(1000);
    private float chance(int k, int what) {
        double x = Math.sin(k * 12.9898 + what * 37.719 + this.unrest * 78.233) * 43758.5453;
        return (float) (x - Math.floor(x));
    }

    /// Smoothly from one random size to the next, one every 1 (-1 to 1).
    private float drift(float at, int what) {
        int k = (int) Math.floor(at);
        float s = at - k, from = this.chance(k, what), to = this.chance(k + 1, what);
        return 2.0F * (from + (to - from) * s * s * s * (s * (s * 6.0F - 15.0F) + 10.0F)) - 1.0F;
    }

    /// Small and all the time, in no rhythm: hurrying and dragging, calmer and wilder (-1 to 1, seldom near either).
    private float flutter(float at, int what) {
        at += 0.35F * this.drift(at * 0.37F, what + 10);
        return (0.65F * this.drift(at, what) + 0.35F * this.drift(at * 1.618F + 0.5F, what + 20)) * (0.65F + 0.35F * this.drift(at * 0.23F, what + 30));
    }

    /// Now and then, a big one: in at random, and back, quicker one way than the other (-1 to 1).
    private float lurch(float at) {
        at += this.chance(0, 7);
        int k = (int) at;
        // (never two stretches in a row without)
        if (this.chance(k, 1) > 0.6F && this.chance(k - 1, 1) <= 0.6F) return 0.0F;
        float lasts = 0.35F + 0.6F * this.chance(k, 2);
        float s = (at - k - (1.0F - lasts) * this.chance(k, 3)) / lasts;
        if (s <= 0.0F || s >= 1.0F) return 0.0F;
        float swing = (float) Math.sin(Math.PI * Math.pow(s, 0.65 + 0.8 * this.chance(k, 8)));
        return (this.chance(k, 4) < 0.7F ? -1.0F : 0.7F) * (0.4F + 0.6F * this.chance(k, 5)) * swing * swing;
    }

    public float innerShows(float partialTick) {
        return this.outerShows(partialTick);
    }

    /// Whether its sound and shake have got to the camera: they come with the far shockwave.
    private boolean heard;

    /// What it sounds like from far off (a client's only: a StareSound.Watch).
    private Object watch;

    private void watch(float on) {
        if (this.watch == null) this.watch = new me.gv0id.arbalests.client.sound.StareSound.Watch();
        ((me.gv0id.arbalests.client.sound.StareSound.Watch) this.watch).tick(this.centre, this.tickCount, on);
    }

    /// Whether the far shockwave has shoved this client's player.
    private boolean shoved;

    /// When its border touched this client's player (ticks old; below 0: not yet).
    private float touched = -1.0F;

    /// Flings this client's player up and back from when its border touches them, and shoves them as its far shockwave gets to them (see CosmicForces).
    private void move() {
        net.minecraft.world.entity.player.Player player = me.gv0id.arbalests.client.render.CameraShake.player();
        if (player == null) return;
        boolean moves = me.gv0id.arbalests.util.CosmicForces.moves(player);
        if (!this.shoved && this.farRadius(0.0F) >= player.position().distanceTo(this.centre)) {
            this.shoved = true;
            if (moves) me.gv0id.arbalests.util.CosmicForces.shove(this.centre, player);
        }
        if (this.touched < 0.0F && me.gv0id.arbalests.util.CosmicForces.touches(player.position().distanceTo(this.centre), this.tickCount)) {
            this.touched = this.tickCount;
            if (moves) me.gv0id.arbalests.util.CosmicForces.thrown(this.centre, player);
        }
        if (moves && this.touched >= 0.0F) me.gv0id.arbalests.util.CosmicForces.sphere(this.tickCount - this.touched, player);
    }

    private void arrive() {
        if (!this.level().isClientSide()) return;
        this.move();
        double distance = me.gv0id.arbalests.client.render.CameraShake.eye().distanceTo(this.centre);
        // (a tremble meanwhile, as long as there is a boom to look at: it stays longer from far off)
        float lasts = distance > MAX_RADIUS + sight() ? GONE : MEET;
        if (this.tickCount < lasts) {
            if (this.tickCount % 4 == 0) me.gv0id.arbalests.client.render.ExplosionShakes.claimLooked(this.centre, distance);
            if (distance > Math.max(FAR_HEARD, MAX_RADIUS)) this.watch(this.tickCount / lasts);
        }
        if (this.heard || distance > this.farRadius(0.0F)) return;
        this.heard = true;
        me.gv0id.arbalests.client.render.ExplosionShakes.claimed(distance);
        me.gv0id.arbalests.client.sound.ClaimBoomSound.play(this.centre.x, this.centre.y, this.centre.z, distance);
    }

    @Override
    public void tick() {
        if (this.tells) {
            this.follow();
            if (this.sounds) this.watch(this.tickCount / (float) GONE);
            if (this.tickCount >= (this.sounds ? GONE : me.gv0id.arbalests.entity.projectile.CosmicClaim.FLASH_OVER)) this.discard();
            return;
        }
        this.arrive();
        float clear = this.clearRadius(0.0F);
        if (this.tickCount >= GONE && (!this.level().isClientSide() || this.heard && this.farPast() > sight())) {
            this.discard();
            return;
        }
        this.follow();
        float radius = Math.min(SCANNED, this.radius(0.0F));
        // (its blocks aren't needed where it is drawn over the whole screen)
        if (radius > this.scanned && this.level().isClientSide() && !me.gv0id.arbalests.client.render.StarfieldPass.active()) {
            this.takeIn(this.scanned, radius);
            this.scanned = radius;
        }
        while (this.cleared < this.count && this.distances[this.cleared] < clear) this.cleared++;
    }

    private float distance(int x, int y, int z) {
        double ox = x + 0.5 - this.centre.x, oy = y + 0.5 - this.centre.y, oz = z + 0.5 - this.centre.z;
        return (float) Math.sqrt(ox * ox + oy * oy + oz * oz);
    }

    /// Takes in what can be seen of the ground from inner (exclusive) to outer blocks out, nearest first. Only the
    /// columns between the two are looked at, each from its top down to the lowest of the ones next to it.
    private void takeIn(float inner, float outer) {
        BlockPos centre = BlockPos.containing(this.centre);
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
        return !this.tells;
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
