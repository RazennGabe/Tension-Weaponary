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
    public double BOUNCE_STRENGHT = 1.0;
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
    /// Spin: how fast the disc spins (1 for a throw). With it, the disc spins faster on screen, falls less, skips on
    /// water more easily and climbs toward the surface in water, all growing exponentially with it (see spinPower).
    /// It fades slowly in flight, faster in water.
    private static final EntityDataAccessor<Float> SPIN = SynchedEntityData.defineId(MusicDiscEntity.class, EntityDataSerializers.FLOAT);
    /// Instability: goes up each time a player redirects the disc (faster for a crossbow-shot one), tinting its hits and
    /// halo from white to yellow to orange. At MAX_INSTABILITY the halo breaks in a rainbow shockwave and the disc
    /// can't be redirected any more, and breaks through shields.
    private static final EntityDataAccessor<Float> INSTABILITY = SynchedEntityData.defineId(MusicDiscEntity.class, EntityDataSerializers.FLOAT);
    /// The player who last flicked the disc (entity id), and a count of flicks: their screen shakes a little.
    private static final EntityDataAccessor<Integer> FLICKER = SynchedEntityData.defineId(MusicDiscEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FLICK_CUES = SynchedEntityData.defineId(MusicDiscEntity.class, EntityDataSerializers.INT);
    /// Cosmic: a special (flicked, tracking) disc flicked again. Until it hits or misses it goes silent, trails the
    /// end's starfield instead of its colour, hits twice as hard, breaks through shields, sets off end crystals in a
    /// cosmic boom, and brushes other projectiles off.
    private static final EntityDataAccessor<Boolean> COSMIC = SynchedEntityData.defineId(MusicDiscEntity.class, EntityDataSerializers.BOOLEAN);
    /// Special: flicked once, and tracking (its halo runs through the rainbow).
    private static final EntityDataAccessor<Boolean> SPECIAL = SynchedEntityData.defineId(MusicDiscEntity.class, EntityDataSerializers.BOOLEAN);
    /// Spent: a cosmic disc whose run is over, heading home with no trail.
    private static final EntityDataAccessor<Boolean> SPENT = SynchedEntityData.defineId(MusicDiscEntity.class, EntityDataSerializers.BOOLEAN);
    /// Whether it is curving (so clients don't start it home mid-curve either).
    private static final EntityDataAccessor<Boolean> CURVING = SynchedEntityData.defineId(MusicDiscEntity.class, EntityDataSerializers.BOOLEAN);
    /// Brought before its owner by their Cosmic Compass: it hangs there, still, for a while.
    private static final EntityDataAccessor<Boolean> HOVERING = SynchedEntityData.defineId(MusicDiscEntity.class, EntityDataSerializers.BOOLEAN);
    /// Counts a waiting Cosmic Disc's shockwaves, so clients make the ground round it jump with each.
    private static final EntityDataAccessor<Integer> RESTING_WAVES = SynchedEntityData.defineId(MusicDiscEntity.class, EntityDataSerializers.INT);
    /// The game time its owner clicked it to claim it (see CosmicClaim), NOT_CLAIMED if they haven't.
    private static final EntityDataAccessor<Integer> CLAIMED_AT = SynchedEntityData.defineId(MusicDiscEntity.class, EntityDataSerializers.INT);
    private static final int NOT_CLAIMED = Integer.MIN_VALUE;
    /// Only for show (see PedestalCommand): it acts as if its owner stood right by it, claims itself after SHOW_WAITS
    /// ticks, and is gone at the end. Never kept track of, saved or anyone's.
    private static final EntityDataAccessor<Boolean> SHOW = SynchedEntityData.defineId(MusicDiscEntity.class, EntityDataSerializers.BOOLEAN);
    private static final int SHOW_WAITS = 60;
    /// How near its maker has to be for it to fly to them at the end (blocks).
    private static final double SHOW_FLIES = 64.0;
    private int showTicks;

    public boolean isShow() {
        return this.getEntityData().get(SHOW);
    }

    /// Plays all of a Cosmic Disc's claim at pos, for show.
    public static void show(ServerLevel level, Vec3 pos, ServerPlayer by) {
        BlockPos under = BlockPos.containing(pos.x, pos.y - 0.3, pos.z);
        // (loaded, however far off)
        level.getChunk(under);
        boolean stands = !level.getBlockState(under).getCollisionShape(level, under).isEmpty();
        MusicDiscEntity disc = new MusicDiscEntity(level, pos.x, pos.y + (stands ? 0.1 : 0.0), pos.z, CosmicDiscs.make(new ItemStack(me.gv0id.arbalests.item.ModItems.COPPER_DISC), by));
        disc.becomeInert();
        disc.getEntityData().set(SHOW, true);
        if (!stands) {
            // (in the air: it stays there)
            disc.setNoGravity(true);
            disc.setDeltaMovement(Vec3.ZERO);
        }
        Compat.loadChunksAround(level, disc);
        level.addFreshEntity(disc);
    }

    @Override
    public boolean shouldBeSaved() {
        return !this.isShow() && super.shouldBeSaved();
    }

    /// Client: the ground round a waiting Cosmic Disc quakes (set by the client, a no-op on servers).
    public static java.util.function.Consumer<MusicDiscEntity> QUAKE_TICK = disc -> {};
    public static java.util.function.Consumer<MusicDiscEntity> QUAKE_FORGET = disc -> {};
    /// A Cosmic Disc just made: it only falls, and nothing but its owner picking it up does anything to it.
    private static final EntityDataAccessor<Boolean> INERT = SynchedEntityData.defineId(MusicDiscEntity.class, EntityDataSerializers.BOOLEAN);
    /// Client: whether it was coming back last tick (it flashes as it turns back).
    private boolean wasComingBack;
    /// On its way back to its owner (for the return flash clients show).
    private static final EntityDataAccessor<Boolean> COMING_BACK = SynchedEntityData.defineId(MusicDiscEntity.class, EntityDataSerializers.BOOLEAN);
    /// Coming back from a cosmic run (or a Cosmic Disc): its return flash is a cosmic spark.
    private static final EntityDataAccessor<Boolean> COMING_BACK_COSMIC = SynchedEntityData.defineId(MusicDiscEntity.class, EntityDataSerializers.BOOLEAN);
    /// A flick landed on this disc: shakes the screen of this client's player if they can see it (set by the client).
    public static java.util.function.ObjDoubleConsumer<MusicDiscEntity> SHAKE = (disc, degrees) -> {};
    private int heardFlicks = -1;
    /// A count of a cosmic disc's booms and hits: each shakes the screens of those who see it a little.
    private static final EntityDataAccessor<Integer> SHAKE_CUES = SynchedEntityData.defineId(MusicDiscEntity.class, EntityDataSerializers.INT);
    private int heardShakes = -1;
    private long lastShake = -1;
    private static final double FLICK_SHAKE_DEGREES = 0.8;
    private static final double SMALL_SHAKE_DEGREES = 0.3;

    /// The bigger shake (a halo breaking, a disc turning cosmic) for those who see it.
    private void cueBreakShake() {
        if (this.level().isClientSide()) return;
        this.getEntityData().set(FLICK_CUES, this.getEntityData().get(FLICK_CUES) + 1);
    }

    /// A small shake for those who see it (at most once a tick).
    private void cueShake() {
        if (this.level().isClientSide() || this.lastShake == this.level().getGameTime()) return;
        this.lastShake = this.level().getGameTime();
        this.getEntityData().set(SHAKE_CUES, this.getEntityData().get(SHAKE_CUES) + 1);
    }
    /// Counts bounces and hits, so clients know when to play the next piece of the disc's song.

    /// Client side: plays the carried disc's song while the disc is out (set by the client, a no-op on servers).
    public static java.util.function.Consumer<MusicDiscEntity> SONG_TICK = disc -> {};
    public static java.util.function.Consumer<MusicDiscEntity> SONG_FORGET = disc -> {};
    /// Client: starts the End's sound following a disc that just turned cosmic (it stops by itself after).
    public static java.util.function.Consumer<MusicDiscEntity> COSMIC_AMBIENT = disc -> {};
    private boolean cosmicAmbient;
    /// Client side: strikes the note the carried disc's song is on, for a bounce or hit.
    public static java.util.function.Consumer<MusicDiscEntity> SONG_HIT = disc -> {};
    /// Client side: the note played when the disc turns back.
    public static java.util.function.Consumer<MusicDiscEntity> SONG_RETURN = disc -> {};
    /// Counts the times the disc turned back, for the same reason.
    private static final EntityDataAccessor<Integer> RETURN_CUES = SynchedEntityData.defineId(MusicDiscEntity.class, EntityDataSerializers.INT);
    private int heardReturns = -1;
    /// Client side: the note played when the disc is deflected.
    public static java.util.function.Consumer<MusicDiscEntity> SONG_DEFLECT = disc -> {};
    /// Counts the times the disc was deflected, for the same reason.
    private static final EntityDataAccessor<Integer> DEFLECT_CUES = SynchedEntityData.defineId(MusicDiscEntity.class, EntityDataSerializers.INT);
    private int heardDeflects = -1;
    /// Counts bounces and hits, so clients hear each one (only those after the disc reached them).
    private static final EntityDataAccessor<Integer> SONG_CUES = SynchedEntityData.defineId(MusicDiscEntity.class, EntityDataSerializers.INT);
    private int heardCues = -1;

    private Direction facing = Direction.SOUTH;
    public float ROTATION_SPEED = 105;
    private int returnTimer;
    /// Set when the disc got stuck in a block on its way back: it then passes through blocks for the rest of it.
    private boolean passing;
    /// Ticks left passing through the block the returning disc chose to clip through (rather than bounce off).
    private int clipTicks;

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

    /// Coming to rest on a block sounds like bouncing off it.
    @Override
    protected net.minecraft.sounds.SoundEvent getDefaultHitGroundSoundEvent() {
        return me.gv0id.arbalests.sound.ModSounds.COPPER_DISC_BOUNCE;
    }

    @Override
    protected double getDefaultGravity() {
        if (this.getEntityData().get(HOVERING)) return 0.0;
        // (a Revengeful Disc in its previous owner's hands is heavy)
        if (this.revengeWeak()) return super.getDefaultGravity() * REVENGE_WEAK_GRAVITY;
        // A thrown disc glides: lighter than an arrow on the way out, and none while it homes back to its owner
        if (this.BOOMERANG && this.getOwner() != null) {
            if (this.returning()) return 0.0;
            return (DISC_GRAVITY - this.lift()) * this.spinGravity();
        }
        return super.getDefaultGravity() * this.spinGravity();
    }

    private static final double DISC_GRAVITY = 0.03;
    /// Horizontal speed (blocks per tick) at which the disc's lift holds it up completely.
    private static final double FULL_LIFT_SPEED = 1.0;

    /// Lift, like a frisbee: the disc levels out (see tickDiscNormal), and a level disc moving sideways through the air
    /// is held up, the more the faster it goes (with the square of its speed), up to all of its weight. Flying steeply
    /// up or down, it gets less: its face meets the air edge-on less.
    private double lift() {
        Vec3 velocity = this.getDeltaMovement();
        double horizontal = velocity.horizontalDistanceSqr();
        double total = velocity.lengthSqr();
        if (total < 1.0E-6) return 0.0;
        double level = Math.sqrt(horizontal / total);
        return DISC_GRAVITY * Math.min(1.0, horizontal / (FULL_LIFT_SPEED * FULL_LIFT_SPEED)) * level;
    }
    public float getSpinAmount() {
        return this.getEntityData().get(SPIN);
    }

    public void setSpinAmount(float spin) {
        this.spinAmount = Math.max(0.0F, spin);
        this.getEntityData().set(SPIN, this.spinAmount);
    }

    /// The server's spin; the synced copy is only updated when it has changed enough to notice.
    private float spinAmount = THROW_SPIN;

    /// What spin does, exponential in it: 0 without spin, 1 at a throw's spin, e^spin - 1 over e - 1 above.
    private double spinPower() {
        double spin = this.level().isClientSide() ? this.getSpinAmount() : this.spinAmount;
        if (this.revengeWeak()) spin *= REVENGE_WEAK_SPIN;
        return (Math.exp(spin) - 1.0) / (Math.E - 1.0);
    }

    /// Share of its weight a spinning disc still feels: spin keeps it up.
    private double spinGravity() {
        return 1.0 / (1.0 + SPIN_GRAVITY * this.spinPower());
    }

    private void tickSpinAmount(boolean inWater) {
        if (this.level().isClientSide() || this.inGroundTime > 0) return;
        this.spinAmount *= inWater ? SPIN_KEEP_WATER : SPIN_KEEP;
        if (Math.abs(this.spinAmount - this.getEntityData().get(SPIN)) > 0.02F) this.getEntityData().set(SPIN, this.spinAmount);
    }

    public float getInstability() {
        return this.getEntityData().get(INSTABILITY);
    }

    /// How far along to breaking (0 to 1).
    public float instabilityFraction() {
        return Math.min(1.0F, this.getInstability() / MAX_INSTABILITY);
    }

    /// Broken: can't be redirected, breaks through shields.
    public boolean isUnstable() {
        return this.getInstability() >= MAX_INSTABILITY;
    }

    /// No song: a cosmic disc, or one whose halo has broken.
    public boolean songMuted() {
        return this.isCosmic() || this.isUnstable() || this.isSpent() || this.isBound();
    }

    /// Set for a disc shot from the crossbow: it breaks after MAX_CROSSBOW_REDIRECTS redirects.
    private boolean fromCrossbow;

    public void markCrossbowShot() {
        this.fromCrossbow = true;
    }

    /// White, then yellow, then orange as the disc gets more unstable (f from 0 to 1).
    public static int instabilityColour(float f) {
        float g, b;
        if (f < 0.5F) {
            float t = f / 0.5F;
            g = Mth.lerp(t, 1.0F, 0.92F);
            b = Mth.lerp(t, 1.0F, 0.3F);
        } else {
            float t = (f - 0.5F) / 0.5F;
            g = Mth.lerp(t, 0.92F, 0.5F);
            b = Mth.lerp(t, 0.3F, 0.1F);
        }
        return 255 << 16 | (int) (g * 255) << 8 | (int) (b * 255);
    }

    /// A player redirected the disc: more unstable, faster and spinning faster; at the limit, it breaks.
    private void redirectedByPlayer() {
        // (a Cosmic Disc has no halo to wear down)
        if (this.isUnstable() || this.isCosmicDisc() || this.isRevengeful()) return;
        float step = this.fromCrossbow ? MAX_INSTABILITY / MAX_CROSSBOW_REDIRECTS : 1.0F;
        float instability = Math.min(MAX_INSTABILITY, this.getInstability() + step);
        this.getEntityData().set(INSTABILITY, instability);
        this.setDeltaMovement(this.getDeltaMovement().scale(1.0 + SPEED_PER_INSTABILITY * instability));
        this.setSpinAmount(this.spinAmount + SPIN_PER_INSTABILITY * step);
        if (instability >= MAX_INSTABILITY) this.breakHalo();
    }

    /// The halo breaks: one big rainbow sonic boom, running through the colours. From then on it is a rainbow disc, the
    /// same as a flicked one but with its halo broken instead of empowered.
    private void breakHalo() {
        if (this.isCosmicDisc() || this.isRevengeful()) return;
        this.cueBreakShake();
        this.setTheme(THEME_RAINBOW);
        this.chain.clear();
        Vec3 d = this.getDeltaMovement();
        Vec3 at = this.position().add(0.0, RENDER_HEIGHT, 0.0);
        if (this.hitEye != Vec3.ZERO && this.hitEye.distanceToSqr(at) < 16.0) at = this.effectPos(d);
        int colour = java.awt.Color.HSBtoRGB(this.random.nextFloat(), 0.7F, 1.0F) & 0xFFFFFF;
        // Always with the strike animation, just ahead of the ring
        Vec3 ahead = d.lengthSqr() < 1.0E-6 ? Vec3.ZERO : d.normalize().scale(STRIKE_EFFECT_AHEAD);
        this.effectSlow = SLOW_HIT_EFFECTS;
        this.sendShockwave(ModParticles.DISC_BOOM, d, at.add(ahead), 0.0F, colour);
        this.sendShockwave(ModParticles.DISC_RAINBOW_RING, d, at, RAINBOW_RING_SIZE, colour);
        this.effectSlow = 1.0F;
        // (the hit that broke it sends no strike of its own on top)
        this.haloBrokeAt = this.level().getGameTime();
        this.discSound(me.gv0id.arbalests.sound.ModSounds.COPPER_DISC_SHATTER, 1.0F, 1.3F + this.random.nextFloat() * 0.2F);
        this.discSound(me.gv0id.arbalests.sound.ModSounds.COPPER_DISC_SHATTER_CHIME, 1.0F, 0.8F);
    }

    // - - - Flicks - - -
    // Hitting the disc and turning away right after (look aside, hit, look back): the disc goes the way it was hit,
    // with a rainbow strike, then curves onto a target picked far along the way the player ends up looking.

    /// Ticks left before a player's hit is settled, who hit it, where they looked and where it was then, and how
    /// things stood before the hit.
    private int pendingHitTicks;
    private @Nullable Player pendingHitter;
    private Vec3 hitLook = Vec3.ZERO;
    private Vec3 hitPos = Vec3.ZERO;
    private @Nullable Entity hitPreviousOwner;
    private boolean hitWasTracking;
    /// Whether that hit could reflect it into a cosmic disc: a rainbow disc whose halo still holds (a broken one has
    /// no halo to reflect; a flick on it only starts a new curve).
    private boolean hitCanReflect;
    /// The flick target it curves toward, the closest it has come, and ticks spent tracking.
    private @Nullable Entity trackTarget;
    private double trackClosest;
    private int trackTicks;
    /// Ticks since a disc went cosmic; COSMIC_RUN_LIMIT at most (15 seconds), extensions or not.
    private int cosmicRunTicks;
    private static final int COSMIC_RUN_LIMIT = 300;
    /// Heading home with no hitbox (knocked out of a flick track): passes through everything, can't be redirected.
    private boolean ghost;


    public boolean isGhost() {
        return this.ghost;
    }

    public boolean isTracking() {
        return this.trackTarget != null || this.trackHeading != null;
    }

    /// With no flick target: the way the player ended up looking, which it curves onto instead.
    private @Nullable Vec3 trackHeading;

    private void stopTracking() {
        this.endTracking(true);
    }

    /// Stops curving. A cosmic disc's run is over then too (unless spend is false, for a hit that may go on to the
    /// next): it is spent.
    private void endTracking(boolean spend) {
        boolean wasCosmic = this.isCosmic();
        boolean wasTracking = this.isTracking();
        this.trackTarget = null;
        this.trackHeading = null;
        this.trackPoint = null;
        this.sentOut = false;
        if (this.level().isClientSide()) return;
        // Back to a speed it can fly (and come home) at: a curve leaves it far faster than a throw, which made it
        // circle round its owner on the way back
        if (wasTracking && this.getDeltaMovement().length() > AFTER_CURVE_SPEED) {
            this.setDeltaMovement(this.getDeltaMovement().normalize().scale(AFTER_CURVE_SPEED));
        }
        this.getEntityData().set(COSMIC, false);
        if (wasCosmic && spend) this.spend();
    }

    /// A spent cosmic disc: no trail, nothing redirects it, and it heads home to its owner through everything. A true
    /// Cosmic Disc only heads home.
    private void spend() {
        // (a true Cosmic Disc keeps its halo: it comes home as it is, and its owner can still deflect it)
        if (!this.isCosmicDisc()) {
            this.getEntityData().set(SPENT, true);
            this.ghost = true;
        }
        this.BOOMERANG = true;
        this.dealtDamage = 0;
        this.countDown = 0;
        // Already on its way back: the cosmic boom now (otherwise it comes as it turns back)
        if (this.returning() && this.theme == THEME_COSMIC && !this.level().isClientSide()) {
            this.lockRing(ModParticles.DISC_STRIKE_RING, SPENT_RETURN_RING_SIZE); this.endFlashSound(1.0F);
            this.setTheme(THEME_NONE);
        }
    }

    public boolean isSpent() {
        return this.getEntityData().get(SPENT);
    }

    /// The style of its effects: plain, the rainbow (flicked, special) or cosmic (a special disc reflected). It lasts
    /// for the rest of the flight (the return included), until a plain redirect or it lands.
    private static final int THEME_NONE = 0, THEME_RAINBOW = 1, THEME_COSMIC = 2;
    private int theme = THEME_NONE;

    private void setTheme(int theme) {
        this.theme = theme;
        this.getEntityData().set(SPECIAL, theme == THEME_RAINBOW);
    }

    public boolean isSpecial() {
        return this.getEntityData().get(SPECIAL);
    }

    public boolean isCosmic() {
        return this.getEntityData().get(COSMIC);
    }

    /// Loses its flick target (and so stops being special or cosmic), e.g. when an ender pearl swaps it away.
    public void loseTarget() {
        this.stopTracking();
    }

    public static boolean isCrystal(Entity entity) {
        return entity instanceof net.minecraft.world.entity.boss.enderdragon.EndCrystal || entity instanceof EndCrystalProjectileEntity;
    }

    /// Projectiles a cosmic disc pays no mind to: they meet it as they would anything else.
    public static boolean brushedOff(Entity entity) {
        return (entity instanceof AbstractArrow && !(entity instanceof MusicDiscEntity))
                || entity instanceof net.minecraft.world.entity.projectile.windcharge.AbstractWindCharge
                || entity instanceof net.minecraft.world.entity.projectile.Fireball
                || entity instanceof net.minecraft.world.entity.projectile.Snowball
                || entity instanceof SnowProjectileEntity
                || entity instanceof net.minecraft.world.entity.projectile.ThrownEgg;
    }

    /// A cosmic disc meeting an end crystal: a cosmic boom that takes both.
    public void crystalBoom(Entity crystal) {
        // The cosmic disc it becomes (if it does) is made first
        if (this.level() instanceof ServerLevel madeIn && !this.isCosmicDisc() && this.isCosmic()) this.becomeCosmicDisc(madeIn);
        me.gv0id.arbalests.util.CosmicPortal.causer = this.flicker != null ? this.flicker : this.getOwner() instanceof Player thrower ? thrower : null;
        // A true Cosmic Disc going home through it takes the explosion's ender pearls along, to where it comes out
        ServerPlayer home = null;
        Vec3 homeAt = null;
        if (this.level() instanceof ServerLevel server && this.isCosmicDisc()) {
            home = CosmicDiscs.onlineOwner(server.getServer(), this.getStack());
            if (home != null && CosmicDiscs.safe(home)) {
                homeAt = CosmicDiscs.arrivalSpot(home);
                me.gv0id.arbalests.util.CosmicPortal.pearlLevel = (ServerLevel) home.level();
                me.gv0id.arbalests.util.CosmicPortal.pearlTarget = homeAt;
            }
        }
        try {
            this.crystalExplosion(crystal);
        } finally {
            me.gv0id.arbalests.util.CosmicPortal.causer = null;
            me.gv0id.arbalests.util.CosmicPortal.pearlLevel = null;
            me.gv0id.arbalests.util.CosmicPortal.pearlTarget = null;
        }
        if (this.level() instanceof ServerLevel server && this.isCosmicDisc()) {
            // A Cosmic Disc goes back to its owner through a small cosmic explosion
            if (homeAt != null) {
                me.gv0id.arbalests.util.CosmicPortal.boom(server, this.position());
                CosmicDiscs.arrive(home, this.getStack(), homeAt);
            } else {
                CosmicDiscs.portalAway(server, this.position(), this.getStack());
            }
        }
        this.discard();
    }

    private void crystalExplosion(Entity crystal) {
        Entity owner = this.getOwner();
        if (crystal instanceof EndCrystalProjectileEntity projectile) {
            projectile.cosmicExplosion(this.damageSources().explosion(this, owner), owner == null ? this : owner);
        } else {
            crystal.discard();
            Compat.explode(this.level(), this, this.damageSources().explosion(this, owner), null,
                    crystal.getX(), crystal.getY(), crystal.getZ(), 6.0F, false, Level.ExplosionInteraction.BLOCK,
                    ModParticles.COSMIC_BOOM_EMITTER, ModParticles.COSMIC_BOOM_EMITTER,
                    net.minecraft.core.Holder.direct(net.minecraft.sounds.SoundEvents.DRAGON_FIREBALL_EXPLODE));
            this.level().playSound(null, crystal.getX(), crystal.getY(), crystal.getZ(), net.minecraft.sounds.SoundEvents.TOTEM_USE,
                    net.minecraft.sounds.SoundSource.PLAYERS, 5.5F, 1.0F);
            if (this.level() instanceof ServerLevel server) me.gv0id.arbalests.util.CosmicPortal.cosmicExplosion(server, crystal.position());
        }
    }

    /// The cosmic disc that blew up an end crystal is drawn through to the End, at the matching spot, and is a
    /// Cosmic Disc from then on, its maker's alone. Just made, it only falls (and with no End yet, it is lost).
    /// With a recovery compass on its maker, the compass is bound to where it lands, and a small End island is raised
    /// there for it to land on (unless that is on or by a structure, where it lands on what is there). Returns where
    /// it lands, or null when there is none.
    /// How far from where it was made a Cosmic Disc made in the End lands (blocks, a random way).
    private static final double END_RANDOM_MIN = 300.0;
    private static final double END_RANDOM_MAX = 1000.0;

    private @Nullable Vec3 becomeCosmicDisc(ServerLevel level) {
        Player maker = this.flicker != null ? this.flicker : this.getOwner() instanceof Player player ? player : null;
        // (not while they carry a Cosmic Disc of theirs: then the disc is lost as before)
        if (maker == null || CosmicDiscs.carriesOwn(maker)) return null;
        ItemStack stack = CosmicDiscs.make(this.getStack(), maker);
        ServerLevel to;
        Vec3 at;
        int compass = CosmicDiscs.recoveryCompass(maker);
        if (level.dimension() == Level.END) {
            // Made in the End itself: without a recovery compass it is lost; with one it lands somewhere at random out
            // in the End
            if (compass < 0) return null;
            to = level;
            double angle = this.random.nextDouble() * Mth.TWO_PI;
            double distance = END_RANDOM_MIN + this.random.nextDouble() * (END_RANDOM_MAX - END_RANDOM_MIN);
            at = new Vec3(this.getX() + Math.cos(angle) * distance, 64.0, this.getZ() + Math.sin(angle) * distance);
        } else {
            to = me.gv0id.arbalests.util.CosmicPortal.end(level);
            // (with a recovery compass it works before anyone has been to the End too: its spot is made when the End
            // generates there)
            if (to == null && compass >= 0) to = level.getServer().getLevel(Level.END);
            at = me.gv0id.arbalests.util.CosmicPortal.endPos(level, this.position());
            if (to == null || at == null) return null;
        }
        if (compass >= 0) {
            // Its island and resting place are made once someone gets there (nothing is generated now)
            net.minecraft.core.BlockPos spot = net.minecraft.core.BlockPos.containing(at.x, Math.max(40, Math.min(100, at.y)), at.z);
            // (on one of the End's big outer islands, found from its terrain without generating anything)
            spot = CosmicDiscs.onBigIsland(to, spot);
            CosmicDiscs.bindCompass(maker, compass, spot, stack);
            CosmicDiscs.defer(level.getServer(), to, spot, stack);
            return at;
        }
        MusicDiscEntity disc = new MusicDiscEntity(to, maker, stack, 0, false, true);
        disc.setPos(at.x, at.y, at.z);
        disc.becomeInert();
        to.addFreshEntity(disc);
        return at;
    }

    // - - - Cosmic Discs - - -

    /// Set once a Cosmic Disc came back to an owner with no room for it: it lies where it lands; moved by anyone, it
    /// goes to its owner (settled: it has come to rest).
    private boolean grounded;
    private boolean groundedSettled;
    /// Dropped out of its owner's inventory (inactive, as they claimed another): not picked up until they step off.
    public boolean untilOwnerLeaves;

    public boolean isCosmicDisc() {
        return CosmicDiscs.is(this.getStack());
    }

    public boolean isRevengeful() {
        return CosmicDiscs.isRevengeful(this.getStack());
    }

    /// A Cosmic or Revengeful Disc: keeps who it belongs to whoever hits it, and can't be redirected, only deflected.
    private boolean isBound() {
        return this.isCosmicDisc() || this.isRevengeful();
    }

    /// A Revengeful Disc thrown by the very one it was taken from: heavy, slow spinning and weak.
    public boolean revengeWeak() {
        if (!this.isRevengeful()) return false;
        Entity owner = this.getOwner();
        return owner != null && owner.getUUID().equals(CosmicDiscs.previousOwner(this.getStack()));
    }

    /// The one a Revengeful Disc was taken from, if they are near, in sight and not on its thrower's team.
    private @Nullable Entity revengeTarget() {
        if (!this.isRevengeful() || this.revengeWeak()) return null;
        java.util.UUID previous = CosmicDiscs.previousOwner(this.getStack());
        Player target = previous == null ? null : this.level().getPlayerByUUID(previous);
        if (target == null || !target.isAlive() || target.isSpectator() || target.distanceTo(this) > REVENGE_RANGE) return null;
        Entity owner = this.getOwner();
        if (owner != null && (owner == target || owner.isAlliedTo(target))) return null;
        Vec3 centre = target.getBoundingBox().getCenter();
        if (this.level().clip(new ClipContext(this.getEyePosition(), centre, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
                .getType() == HitResult.Type.BLOCK) return null;
        return target;
    }

    private static final double REVENGE_RANGE = 24.0;

    /// Moves a just-thrown disc out along the thrower's look by up to distance, short of any block in the way.
    public void startAhead(LivingEntity thrower, double distance) {
        Vec3 from = thrower.getEyePosition();
        Vec3 to = from.add(thrower.getLookAngle().scale(distance));
        BlockHitResult hit = this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, thrower));
        Vec3 end = hit.getType() == HitResult.Type.BLOCK ? hit.getLocation().subtract(thrower.getLookAngle().scale(0.3)) : to;
        if (end.distanceToSqr(from) < 1.0E-4) return;
        Vec3 at = this.position().add(end.subtract(from));
        this.setPos(at.x, at.y, at.z);
        this.xo = at.x;
        this.yo = at.y;
        this.zo = at.z;
    }

    /// Shot from a crossbow, a Cosmic Disc still comes back.
    public void comeBack() {
        this.BOOMERANG = true;
    }

    public boolean isInert() {
        return this.getEntityData().get(INERT);
    }

    public void becomeInert() {
        this.getEntityData().set(INERT, true);
        this.BOOMERANG = false;
        this.dealtDamage = 0;
        this.ghost = false;
        this.setNoGravity(false);
        this.setDeltaMovement(0.0, -0.1, 0.0);
    }

    /// Out of a cosmic portal by its owner: straight back to them, through everything.
    public void portalArrived() {
        this.ghost = true;
        this.BOOMERANG = true;
        this.dealtDamage = 0;
        this.countDown = 0;
    }

    /// Back at its owner with no room for it (or dropped as an item): it drops and lies where it lands.
    public void ground() {
        this.grounded = true;
        this.groundedSettled = false;
        this.BOOMERANG = false;
        this.ghost = false;
        this.passing = false;
        this.clipTicks = 0;
        this.returnTimer = 0;
        this.dealtDamage = 0;
        this.setNoPhysics(false);
        this.setNoGravity(false);
        this.setDeltaMovement(0.0, -0.2, 0.0);
    }

    /// A Cosmic Disc's tick, on the server, before the rest: keeps its chunks loaded, and goes through a portal when
    /// it can't stay (true: it is gone).
    /// Ticks a Cosmic Disc has been flying; after COSMIC_FLIGHT_LIMIT (15 seconds) it portals home.
    private int cosmicFlightTicks;
    private static final int COSMIC_FLIGHT_LIMIT = 300;

    /// Its chunk unloaded under it while it flew (out of everyone's reach): it comes back through a portal to hang
    /// before its owner (not picked up), and the copy saved with the chunk vanishes when loaded again.
    public void unloadedAway() {
        if (!(this.level() instanceof ServerLevel level) || !this.isCosmicDisc() || this.isInert() || this.grounded
                || this.inGroundTime > 0) return;
        // (not as the server stops: it is saved with its chunk and flies on next time)
        if (!level.getServer().isRunning()) return;
        ItemStack stack = this.getStack().copy();
        Vec3 at = this.position();
        java.util.UUID id = this.getUUID();
        // Once the unload is through: only then is the saved copy marked to vanish, so it is never lost both ways
        level.getServer().execute(() -> {
            CosmicDiscs.markGone(level.getServer(), id);
            CosmicDiscs.hoverBack(level, at, stack);
        });
    }

    /// Whether this active (flying) Cosmic Disc is out of its online owner's sight: past their render distance (less a
    /// chunk), or in another dimension.
    private boolean outOfOwnersSight(ServerLevel level) {
        if (this.isInert() || this.grounded || this.inGroundTime > 0 || this.returning() || this.hoverTicks > 0) return false;
        ServerPlayer owner = CosmicDiscs.onlineOwner(level.getServer(), this.getStack());
        if (owner == null || owner.isSpectator()) return false;
        if (owner.level() != level) return true;
        int chunks = Math.min(level.getServer().getPlayerList().getViewDistance(), owner.requestedViewDistance());
        double reach = Math.max(2, chunks - 1) * 16.0;
        double dx = this.getX() - owner.getX(), dz = this.getZ() - owner.getZ();
        return dx * dx + dz * dz > reach * reach;
    }

    private boolean tickCosmicDisc() {
        ServerLevel level = (ServerLevel) this.level();
        if (CosmicDiscs.wasGone(level.getServer(), this.getUUID())) {
            this.discard();
            return true;
        }
        if (this.tickCount % 10 == 1 && !this.isShow()) CosmicDiscs.track(this);
        if (this.outOfOwnersSight(level)) {
            // Flying out of its owner's render distance (or off in another dimension): it can't be out of sight while
            // active, so it comes back through a portal to hang before them
            me.gv0id.arbalests.util.CosmicPortal.boom(level, this.position());
            ServerPlayer owner = CosmicDiscs.onlineOwner(level.getServer(), this.getStack());
            if (owner != null && owner.level() == level) {
                Vec3 at = CosmicDiscs.hoverSpot(owner);
                this.hoverAt(owner, at);
                me.gv0id.arbalests.util.CosmicPortal.boom(level, at);
            } else {
                ItemStack stack = this.getStack().copy();
                this.discard();
                CosmicDiscs.hoverBack(level, this.position(), stack);
            }
            return true;
        }
        if (this.isInert()) {
            float claim = this.claimTime(0.0F);
            if (claim >= 0.0F) this.tickClaim(level, (int) claim);
            else this.claimTicked = -1;
            if (this.isShow() && claim < 0.0F && ++this.showTicks >= SHOW_WAITS) {
                this.getEntityData().set(CLAIMED_AT, (int) level.getGameTime());
                this.cueBreakShake();
            }
            if (this.rejectCooldown > 0) this.rejectCooldown--;
            // (its shockwaves stop once it is claimed)
            if (claim < 0.0F) this.restingWaves();
            // Time slows round it as its owner closes in (back to normal once they claim it: that keeps its own time)
            float near = claim < 0.0F ? this.ownerNearness() : 0.0F;
            if (near > 0.0F) me.gv0id.arbalests.util.TimeDilation.pulse(level, this.position(), me.gv0id.arbalests.util.TimeDilation.WAITING_RADIUS,
                    20.0F - (20.0F - me.gv0id.arbalests.util.TimeDilation.WAITING_SLOWEST) * ramp(near), 3, false);
        }
        Compat.loadChunksAround(level, this);
        if (this.getY() < level.getMinY() - 8.0) {
            // Into the void: a new one is lost there; any other is sent through to its owner until they are safe
            if (!this.isInert()) CosmicDiscs.portalAway(level, this.position(), this.getStack());
            this.discard();
            return true;
        }
        if (this.untilOwnerLeaves) {
            ServerPlayer near = CosmicDiscs.onlineOwner(level.getServer(), this.getStack());
            if (near == null || near.level() != level || !near.getBoundingBox().inflate(1.5).intersects(this.getBoundingBox())) {
                this.untilOwnerLeaves = false;
            }
        }
        if (this.isInert()) return false;
        if (!CosmicDiscs.claimed(level.getServer(), this.getStack())) {
            // Its owner claimed another: this one lies inactive again
            this.becomeInert();
            return false;
        }
        ServerPlayer owner = CosmicDiscs.onlineOwner(level.getServer(), this.getStack());
        if (owner == null) {
            // Its owner left: it goes with them, to come back when they do
            CosmicDiscs.portalAway(level, this.position(), this.getStack());
            this.discard();
            return true;
        }
        if (this.getOwner() != owner) this.setOwner(owner);
        if (this.returning() && owner.level() != level) {
            // Its owner is in another dimension: through a portal to them
            CosmicDiscs.portalAway(level, this.position(), this.getStack());
            this.discard();
            return true;
        }
        // In the air too long (out and back): it comes home through a portal instead
        if (!this.grounded && this.inGroundTime <= 0 && !this.chasingGlider() && ++this.cosmicFlightTicks > COSMIC_FLIGHT_LIMIT) {
            CosmicDiscs.portalAway(level, this.position(), this.getStack());
            this.discard();
            return true;
        }
        if (this.grounded) {
            if (this.inGroundTime > 0) this.groundedSettled = true;
            else if (this.groundedSettled) {
                CosmicDiscs.portalAway(level, this.position(), this.getStack());
                this.discard();
                return true;
            }
        }
        return false;
    }

    /// A snowball hitting a disc: it spins a lot slower, and a curving (rainbow or cosmic) one runs out sooner.
    public void snowballed() {
        this.setSpinAmount(this.spinAmount * SNOWBALL_SPIN_KEEP);
        if (this.isTracking()) this.trackTicks += SNOWBALL_TRACK_COST;
    }

    public boolean isRainbow() {
        return this.isTracking() || this.theme == THEME_RAINBOW;
    }

    /// Powder snow: going into it is like a snowball hit, and it keeps slowing the disc while it's inside.
    private void tickPowderSnow() {
        boolean inSnow = this.level().getBlockState(this.blockPosition()).is(net.minecraft.world.level.block.Blocks.POWDER_SNOW);
        if (inSnow && !this.wasInPowderSnow) this.snowballed();
        else if (inSnow) {
            this.setSpinAmount(this.spinAmount * POWDER_SNOW_SPIN_KEEP);
            if (this.isTracking()) this.trackTicks += POWDER_SNOW_TRACK_COST;
        }
        this.wasInPowderSnow = inSnow;
    }

    private boolean wasInPowderSnow;
    private static final float POWDER_SNOW_SPIN_KEEP = 0.9F;
    private static final int POWDER_SNOW_TRACK_COST = 3;

    private static final float SNOWBALL_SPIN_KEEP = 0.6F;
    /// Ticks of its curve a snowball takes off a rainbow or cosmic disc (of TRACK_MAX_TICKS).
    private static final int SNOWBALL_TRACK_COST = 25;

    /// An egg breaking on a cosmic disc turns it a little its way.
    public void eggNudge(Vec3 eggMotion) {
        Vec3 v = this.getDeltaMovement();
        double speed = v.length();
        if (speed < 1.0E-4 || eggMotion.lengthSqr() < 1.0E-8) return;
        this.setDeltaMovement(v.scale(1.0 / speed).add(eggMotion.normalize().scale(EGG_NUDGE)).normalize().scale(speed));
        this.markMoved();
    }

    private static final double EGG_NUDGE = 0.3;

    /// Each tick after a player hit it, for up to FLICK_WINDOW ticks: watches where they look. Once they've turned far
    /// enough (a flick) and stopped turning, or the window is up, the hit is settled.
    private void watchHit() {
        Player player = this.pendingHitter;
        if (player == null) {
            this.pendingHitTicks = 0;
            return;
        }
        Vec3 look = player.getLookAngle();
        if (this.hitLook.dot(look) <= FLICK_COS) this.turnSeen = true;
        if (this.hitToDisc.dot(look) < FLICK_SIDE_COS) this.sideSeen = true;
        boolean settled = this.flickReady() && this.lastLook.dot(look) >= FLICK_SETTLED_COS;
        this.lastLook = look;
        if (--this.pendingHitTicks == 0 || settled) {
            this.pendingHitTicks = 0;
            this.settleHit();
        }
    }

    /// Whether the player has turned far enough since the hit, and where they looked last tick.
    private boolean turnSeen;
    private boolean sideSeen;

    /// Whether the hit so far is a flick. Into a rainbow disc: the player turned far from where they looked as they hit
    /// it (FLICK_COS). Reflecting into a cosmic disc takes the full tech: that turn, and the disc sent off to the side,
    /// the way it goes more than 60 degrees (FLICK_SIDE_COS) from the way from the player to the disc at the hit.
    private boolean flickReady() {
        return this.hitCanReflect ? this.turnSeen && this.sideSeen : this.turnSeen;
    }

    /// A flick into a rainbow disc: the player ends up looking at least this far (cosine; about 50 degrees) from where
    /// they hit it.
    private static final double FLICK_COS = 0.64;
    /// The way from the player to the disc when they hit it, and how far off it a flick sends the disc (cosine).
    private Vec3 hitToDisc = Vec3.ZERO;
    private static final double FLICK_SIDE_COS = 0.5;
    private Vec3 lastLook = Vec3.ZERO;
    /// The look counts as stopped when it moves less than this (cosine; about 4 degrees) in a tick.
    private static final double FLICK_SETTLED_COS = 0.9975;

    /// Settles a player's hit: a flick if they turned far from where they hit it, else a plain redirect.
    private void settleHit() {
        Player player = this.pendingHitter;
        this.pendingHitter = null;
        if (player == null) return;
        Vec3 endLook = player.getLookAngle();
        this.hitEye = player.getEyePosition();
        if (this.hitLook.dot(endLook) <= FLICK_COS) this.turnSeen = true;
        if (this.hitToDisc.dot(endLook) < FLICK_SIDE_COS) this.sideSeen = true;
        // A Cosmic Disc only answers its maker's full tech; anything else deflects it home
        boolean flick = this.flickReady() && (!this.isCosmicDisc() || CosmicDiscs.ownedBy(this.getStack(), player)) && !this.isRevengeful();
        // (a Revengeful Disc can't take the tech at all: every hit deflects it home; its owner's plain hit on a Cosmic
        // Disc is a plain deflect, the special one only with the full tech)
        if (!flick && (this.isRevengeful() || this.isCosmicDisc() && !CosmicDiscs.ownedBy(this.getStack(), player))) {
            this.returnAsGhost(null);
            return;
        }
        if (flick) {
            // (a true Cosmic Disc goes straight to the cosmic run: no rainbow run first)
            boolean cosmicRun = this.hitCanReflect || this.isCosmicDisc();
            // Its effects follow the rainbow from now on, or the cosmic style once a special disc is reflected
            this.setTheme(cosmicRun ? THEME_COSMIC : THEME_RAINBOW);
            this.chain.clear();
            this.flicker = player;
            this.lookRetargeted = false;
            Entity target;
            if (cosmicRun) {
                // Flicked again while tracking: it breaks at once, and goes back for its last owner if the player
                // ends up facing them
                this.cueBreakShake();
                if (!this.isCosmicDisc()) {
                    this.getEntityData().set(INSTABILITY, MAX_INSTABILITY);
                    this.discSound(me.gv0id.arbalests.sound.ModSounds.COPPER_DISC_SHATTER, 1.0F, 1.3F + this.random.nextFloat() * 0.2F);
                    this.discSound(me.gv0id.arbalests.sound.ModSounds.COPPER_DISC_SHATTER_CHIME, 1.0F, 0.8F);
                }
                Entity back = this.hitPreviousOwner;
                boolean facingOwner = back != null && back.isAlive() && back != player && !(back instanceof Player)
                        && back.getBoundingBox().getCenter().subtract(player.getEyePosition()).normalize().dot(endLook) >= OWNER_FAVOUR_COS;
                target = facingOwner ? back : this.flickTarget(player, endLook);
                if (this.isCosmicDisc()) {
                    // (its run goes for anyone flying with an elytra first)
                    this.setTheme(THEME_COSMIC);
                    Entity glider = this.glider();
                    if (glider != null) target = glider;
                }
            } else {
                this.redirectedByPlayer();
                target = this.flickTarget(player, endLook);
            }
            if (cosmicRun) this.cosmicStrike();
            else this.rainbowStrike();
            if (cosmicRun) {
                // Deflecting a special disc: it turns cosmic, and everyone who sees it gets a little screen shake
                this.getEntityData().set(COSMIC, true);
                this.getEntityData().set(FLICKER, player.getId());
            }
            this.discSound(me.gv0id.arbalests.sound.ModSounds.COPPER_DISC_FLICK, 1.0F, 0.95F + this.random.nextFloat() * 0.1F);
            this.discSound(me.gv0id.arbalests.sound.ModSounds.COPPER_DISC_FLICK_CHIME, 0.8F, 1.2F + this.random.nextFloat() * 0.2F);
            // It curves onto its target, or with none onto the way the player ended up looking
            this.trackTarget = target;
            this.overshootTurns = 0;
            this.trackHeading = target == null ? endLook.normalize() : null;
            this.trackClosest = Double.MAX_VALUE;
            this.trackTicks = 0;
            this.cosmicRunTicks = 0;
            return;
        }
        // (a true Cosmic Disc's halo never breaks: on a run it is deflected like any other time)
        if (this.hitWasTracking && !this.isCosmicDisc()) {
            // A plain hit while it tracked a flick target (a deflect): its halo breaks, and it goes back to its owner,
            // passing through everything
            if (!this.isUnstable()) {
                this.getEntityData().set(INSTABILITY, MAX_INSTABILITY);
                this.breakHalo();
            }
            this.returnAsGhost(this.hitPreviousOwner);
            return;
        }
        // A plain redirect: more unstable, then locks onto the nearest target (and plain effects again)
        this.setTheme(THEME_NONE);
        this.redirectedByPlayer();
        Entity target = this.targetNearest(player, null, null);
        if (target != null) {
            Vec3 targetPos = new Vec3(target.getEyePosition().x, (target.position().y + target.getEyePosition().y) / 2, target.getEyePosition().z);
            this.setDeltaMovement(targetPos.subtract(this.position()).normalize().scale(this.getDeltaMovement().length()));
            this.lockRing(ModParticles.DISC_LOCK_RING, REDIRECT_RING_SIZE);
        } else {
            this.setDeltaMovement(this.getDeltaMovement().scale(1.3));
        }
        this.markMoved();
        this.strike(instabilityColour(this.instabilityFraction()));
    }

    /// Where the player's hit effects go: where the disc was hit, moved on along its way until at least
    /// HIT_EFFECT_CLEARANCE from the hitter's eyes, so they aren't drawn right in their face.
    private Vec3 effectPos(Vec3 way) {
        Vec3 at = this.hitPos;
        if (way.lengthSqr() < 1.0E-6) return at;
        Vec3 step = way.normalize().scale(0.1);
        for (int i = 0; i < 40 && at.distanceTo(this.hitEye) < HIT_EFFECT_CLEARANCE; i++) at = at.add(step);
        return at;
    }

    private Vec3 hitEye = Vec3.ZERO;
    /// How hard the effects being sent shake as they play (blocks), and the most a redirect's strike does.
    private float effectShake;
    /// How much longer the effects being sent play (times; 1 as registered). Carried in the previous pitch.
    private float effectSlow = 1.0F;
    /// The player hit effects of a halo breaking and of a rainbow strike play this much slower.
    private static final float SLOW_HIT_EFFECTS = 1.6F;
    private static final float STRIKE_SHAKE = 0.12F;
    /// The game tick its halo broke on (its effects stand in for that hit's strike).
    private long haloBrokeAt = -1;
    private static final double HIT_EFFECT_CLEARANCE = 1.6;

    /// The strike animation and its sonic boom ring where the player hit it, facing its way now.
    private void strike(int colour) {
        if (this.haloBrokeAt == this.level().getGameTime()) return;
        Vec3 d = this.getDeltaMovement();
        Vec3 at = this.effectPos(d);
        Vec3 ahead = d.lengthSqr() < 1.0E-6 ? Vec3.ZERO : d.normalize().scale(STRIKE_EFFECT_AHEAD);
        // They shake as they play, harder the more unstable the disc
        float f = this.instabilityFraction();
        this.effectShake = f * STRIKE_SHAKE;
        this.shockwave(ModParticles.DISC_BOOM, d, at.add(ahead), 0.0F, colour);
        this.shockwave(ModParticles.DISC_STRIKE_RING, d, at, 0.0F, colour);
        this.effectShake = 0.0F;
    }

    /// A flick's strike: the strike in a random hue, with rings running on through the rainbow from it.
    private void rainbowStrike() {
        if (this.haloBrokeAt == this.level().getGameTime()) return;
        float hue = this.random.nextFloat();
        Vec3 d = this.getDeltaMovement();
        Vec3 at = this.effectPos(d);
        int colour = java.awt.Color.HSBtoRGB(hue, 0.7F, 1.0F) & 0xFFFFFF;
        // The strike animation, and one big, slow sonic boom running through the rainbow
        Vec3 ahead = d.lengthSqr() < 1.0E-6 ? Vec3.ZERO : d.normalize().scale(STRIKE_EFFECT_AHEAD);
        this.effectSlow = SLOW_HIT_EFFECTS;
        this.sendShockwave(ModParticles.DISC_BOOM, d, at.add(ahead), 0.0F, colour);
        this.sendShockwave(ModParticles.DISC_RAINBOW_RING, d, at, RAINBOW_RING_SIZE, colour);
        this.effectSlow = 1.0F;
    }

    /// A flick's sonic boom (its size against a strike's), and the smaller one after it.
    private static final float RAINBOW_RING_SIZE = 2.6F;
    private static final float RAINBOW_ECHO_SIZE = 0.9F;
    private int echoTicks;
    private Vec3 echoAt = Vec3.ZERO;
    private Vec3 echoFacing = Vec3.ZERO;
    private float echoHue;

    private void tickEcho() {
        if (this.echoTicks <= 0 || --this.echoTicks > 0) return;
        this.sendShockwave(ModParticles.DISC_RAINBOW_RING, this.echoFacing, this.echoAt, RAINBOW_ECHO_SIZE,
                java.awt.Color.HSBtoRGB(this.echoHue, 0.7F, 1.0F) & 0xFFFFFF);
    }

    /// Deflecting a special disc (it turns cosmic): the cosmic strike animation, the shaded cosmic shockwave in a
    /// random pale hue, and a small cosmic boom.
    private void cosmicStrike() {
        float hue = this.random.nextFloat();
        Vec3 d = this.getDeltaMovement();
        Vec3 at = this.effectPos(d);
        Vec3 ahead = d.lengthSqr() < 1.0E-6 ? Vec3.ZERO : d.normalize().scale(STRIKE_EFFECT_AHEAD);
        this.effectSlow = SLOW_HIT_EFFECTS;
        this.sendShockwave(ModParticles.COSMIC_STRIKE, d, at.add(ahead), 0.0F, 0xFFFFFF);
        this.sendShockwave(ModParticles.COSMIC_ANGULAR_BOOM, d, at, 0.0F, java.awt.Color.HSBtoRGB(hue, 0.35F, 1.0F) & 0xFFFFFF);
        this.effectSlow = 1.0F;
    }

    /// A flick's target: the living thing nearest the line the player ends up looking along, within FLICK_CONE of it
    /// and FLICK_RANGE of them (much further than a plain redirect looks).
    /// The crystal (an end crystal or a thrown one) nearest the middle of a player's look, within CRYSTAL_LOOK_COS of
    /// it and in sight; null if none.
    private @Nullable Entity crystalInLook(Player player, Vec3 look) {
        Vec3 eye = player.getEyePosition();
        Entity best = null;
        double bestCos = CRYSTAL_LOOK_COS;
        for (Entity entity : this.level().getEntities(player, player.getBoundingBox().inflate(FLICK_RANGE))) {
            if (!isCrystal(entity) || !entity.isAlive()) continue;
            Vec3 to = entity.getBoundingBox().getCenter().subtract(eye);
            double distance = to.length();
            if (distance > FLICK_RANGE || distance < 1.0E-3) continue;
            double cos = to.dot(look) / distance;
            if (cos <= bestCos) continue;
            if (this.level().clip(new net.minecraft.world.level.ClipContext(eye, entity.getBoundingBox().getCenter(),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, player)).getType()
                    != net.minecraft.world.phys.HitResult.Type.MISS) continue;
            bestCos = cos;
            best = entity;
        }
        return best;
    }

    /// Looking at a crystal: within this of the look (cosine; about 8 degrees).
    private static final double CRYSTAL_LOOK_COS = 0.99;

    private @Nullable Entity flickTarget(Player player, Vec3 look) {
        Vec3 eye = player.getEyePosition();
        Entity best = null;
        double bestCos = FLICK_CONE_COS;
        for (Entity entity : this.level().getEntities(player, player.getBoundingBox().inflate(FLICK_RANGE))) {
            if (!(entity instanceof LivingEntity) || !entity.isAlive() || entity == this || entity.isSpectator()
                    || this.chain.contains(entity.getId()) || this.skipsPlayer(entity)) continue;
            Vec3 to = entity.getBoundingBox().getCenter().subtract(eye);
            double distance = to.length();
            if (distance > FLICK_RANGE || distance < 1.0E-3) continue;
            double cos = to.dot(look) / distance;
            if (cos > bestCos) {
                bestCos = cos;
                best = entity;
            }
        }
        return best;
    }

    /// The thrower of a disc out flying that is held to a range (none for a disc sent off by its owner's compass, a
    /// true Cosmic Disc, one coming home, lying about, waiting to be claimed or passing through things), or null.
    @Nullable
    private Entity rangeOwner() {
        // (sent off by its owner's compass, it goes as far as they pointed; a true Cosmic Disc has its own rule, see
        // outOfOwnersSight)
        if (this.sentOut || this.isCosmicDisc()) return null;
        if (this.returning() || this.isInert() || this.grounded || this.inGroundTime > 0 || this.ghost) return null;
        Entity owner = this.getOwner();
        return owner == null || owner.level() != this.level() ? null : owner;
    }

    /// Holds a disc out flying to its thrower: past TECH_LEASH blocks (GLIDER_LEASH chasing an elytra flier) it is
    /// pulled back toward them, harder the further out; at the edge of their render distance it ricochets back as off
    /// a wall; still out there a while after, it gives up and comes home.
    private void tickRange() {
        Entity owner = this.rangeOwner();
        if (owner == null) {
            this.outOfRangeTicks = 0;
            this.rangeBounces = 0;
            return;
        }
        Vec3 away = this.position().subtract(owner.position());
        double distance = away.length();
        double leash = this.chasingGlider() ? GLIDER_LEASH : TECH_LEASH;
        if (distance <= leash) {
            this.outOfRangeTicks = 0;
            this.rangeBounces = 0;
            return;
        }
        Vec3 home = away.scale(-1.0 / distance);
        // The pull home
        double pull = Math.min(RANGE_PULL_MAX, RANGE_PULL * (distance - leash) / leash);
        this.setDeltaMovement(this.getDeltaMovement().add(home.scale(pull)));
        if (this.trackHeading != null) this.trackHeading = this.trackHeading.add(home.scale(pull * 2.0)).normalize();
        this.markMoved();
        double sight = this.ownersSight(owner);
        if (distance <= sight) {
            this.outOfRangeTicks = 0;
            return;
        }
        // Past their render distance: ricochet back (once it heads out), and if it is still out there a while later,
        // come home
        if (this.getDeltaMovement().dot(away) > 0.0) {
            this.bounceOffLeash();
            this.rangeBounces++;
        }
        if (++this.outOfRangeTicks > RANGE_GIVE_UP_TICKS || this.rangeBounces > RANGE_GIVE_UP_BOUNCES) {
            this.outOfRangeTicks = 0;
            this.rangeBounces = 0;
            this.stopTracking();
            this.BOOMERANG = true;
            this.countDown = 0;
        }
    }

    /// How far its thrower sees (blocks): their render distance less a chunk; 128 for anyone else.
    private double ownersSight(Entity owner) {
        if (owner instanceof ServerPlayer player && this.level() instanceof ServerLevel level) {
            int chunks = Math.min(level.getServer().getPlayerList().getViewDistance(), player.requestedViewDistance());
            return Math.max(2, chunks - 1) * 16.0;
        }
        return 128.0;
    }

    private int outOfRangeTicks;
    private int rangeBounces;
    /// The pull home past the leash (speed added a tick, per leash length further out; at most).
    private static final double RANGE_PULL = 0.06;
    private static final double RANGE_PULL_MAX = 0.12;
    /// Out of its thrower's sight this long (ticks), or ricocheted back this many times, it comes home.
    private static final int RANGE_GIVE_UP_TICKS = 20;
    private static final int RANGE_GIVE_UP_BOUNCES = 2;

    /// Bounces the disc back in off the edge of its range: what of its speed heads away from its thrower is turned
    /// round, with a wall bounce's boom and sound. A run goes on, its way turned the same (a target past the edge is
    /// let go).
    private void bounceOffLeash() {
        Entity owner = this.getOwner();
        if (owner == null) return;
        Vec3 normal = owner.position().subtract(this.position()).normalize();
        Vec3 velocity = this.getDeltaMovement();
        double out = velocity.dot(normal);
        Vec3 bounced = velocity.subtract(normal.scale(2.0 * out));
        this.setDeltaMovement(bounced);
        if (this.trackTarget != null && this.trackTarget.distanceTo(owner) > this.ownersSight(owner)) {
            this.trackTarget = null;
            this.trackHeading = bounced.normalize();
        } else if (this.trackHeading != null) {
            this.trackHeading = this.trackHeading.subtract(normal.scale(2.0 * this.trackHeading.dot(normal))).normalize();
        }
        Vec3 at = this.position().add(0.0, RENDER_HEIGHT, 0.0);
        this.shockwave(ModParticles.DISC_WALL_BOOM, normal, at);
        this.discSound(me.gv0id.arbalests.sound.ModSounds.COPPER_DISC_BOUNCE, 0.8F, 0.9F + this.random.nextFloat() * 0.2F);
        this.markMoved();
    }

    private static final double TECH_LEASH = 64.0;
    private static final double GLIDER_LEASH = 128.0;

    /// Curving onto the flick target, faster every tick, until it hits or misses (starts getting further away).
    private void tickTracking() {
        if (this.sharpTurnCooldown > 0) this.sharpTurnCooldown--;
        // A plain disc's cosmic run is over after COSMIC_RUN_LIMIT, however much its hits and bounces add to it
        // (time spent chasing an elytra flier doesn't count: that lasts until it catches or loses them)
        if (this.isCosmic() && this.isTracking() && !this.chasingGlider() && ++this.cosmicRunTicks > COSMIC_RUN_LIMIT) {
            this.stopTracking();
            return;
        }
        if (this.isTracking() && this.BOOMERANG && (this.dealtDamage < 1 || this.countDown < 1)) {
            // Heading home already: a curve would fight the way back
            this.stopTracking();
            return;
        }
        Entity target = this.trackTarget;
        if (target == null) {
            if (this.trackHeading != null) this.tickHeading(this.trackHeading);
            return;
        }
        boolean chasing = this.isGlider(target) && this.huntsGliders();
        if (++this.trackTicks > this.trackMaxTicks() && !chasing) {
            this.stopTracking();
            return;
        }
        // (one that landed is let go)
        if (!target.isAlive() || target.level() != this.level() || target instanceof Player && this.skipsPlayer(target)) {
            // Its target is gone: a new way from its flicker's look, or it stops curving
            if (!this.lookRetarget()) this.stopTracking();
            return;
        }
        Vec3 to = target.getBoundingBox().getCenter().subtract(this.position().add(0.0, RENDER_HEIGHT, 0.0));
        double distance = to.length();
        if (distance > this.trackClosest + TRACK_MISS_MARGIN && !chasing && this.isCosmic()
                && this.overshootTurns < COSMIC_OVERSHOOT_TURNS && this.sharpTurnCooldown <= 0) {
            // A cosmic disc that overshot its target cuts straight back round onto it, with a cosmic strike
            this.overshootTurns++;
            this.sharpTurnCooldown = COSMIC_SHARP_COOLDOWN;
            Vec3 back = to.normalize();
            this.sendShockwave(ModParticles.COSMIC_STRIKE, back,
                    this.position().add(0.0, RENDER_HEIGHT, 0.0).subtract(back.scale(COSMIC_SHARP_STRIKE_BEHIND)), 0.0F, 0xFFFFFF);
            this.cueShake();
            this.setDeltaMovement(back.scale(Math.max(this.getDeltaMovement().length(), TRACK_MIN_SPEED)));
            this.trackClosest = distance;
            this.markMoved();
            return;
        }
        if (distance > this.trackClosest + TRACK_MISS_MARGIN && !chasing) {
            // Missed: a cosmic disc goes on to the next one, anything else stops curving
            this.chain.add(target.getId());
            Entity next = this.isCosmic() ? this.nextChainTarget() : null;
            if (next == null) {
                // Nothing left: it picks a new way from where its flicker looks (a rainbow disc once), or stops
                if (!this.lookRetarget()) this.stopTracking();
                return;
            }
            this.trackTarget = next;
            this.overshootTurns = 0;
            this.trackClosest = Double.MAX_VALUE;
            return;
        }
        this.trackClosest = Math.min(this.trackClosest, distance);
        this.cosmicBooms();
        Vec3 velocity = this.getDeltaMovement();
        double speed = Math.min(TRACK_MAX_SPEED, Math.max(velocity.length(), TRACK_MIN_SPEED) * TRACK_ACCELERATION);
        Vec3 way = target.isInWater() ? to.normalize() : this.overWater(to.normalize());
        if (way == null) {
            this.stopTracking();
            return;
        }
        Vec3 heading = velocity.lengthSqr() < 1.0E-6 ? way : velocity.normalize();
        // A cosmic disc closing in on a mob cuts sharply onto it, with a cosmic strike left behind it; then it can't
        // again for a while
        boolean sharp = this.isCosmic() && distance < COSMIC_SHARP_RANGE && this.sharpTurnCooldown <= 0
                && heading.dot(way) < COSMIC_SHARP_NEEDED_COS;
        double turn = sharp ? COSMIC_SHARP_TURN : TRACK_TURN;
        Vec3 turned = heading.scale(1.0 - turn).add(way.scale(turn));
        if (turned.lengthSqr() < 1.0E-6) turned = to;
        if (sharp) {
            this.sharpTurnCooldown = COSMIC_SHARP_COOLDOWN;
            Vec3 now = turned.normalize();
            this.sendShockwave(ModParticles.COSMIC_STRIKE, now,
                    this.position().add(0.0, RENDER_HEIGHT, 0.0).subtract(now.scale(COSMIC_SHARP_STRIKE_BEHIND)), 0.0F, 0xFFFFFF);
            this.cueShake();
        }
        this.setDeltaMovement(turned.normalize().scale(speed));
        this.markMoved();
    }

    /// Curving onto a way to go (a flick with no target), faster every tick, until it hits something or times out.
    private void tickHeading(Vec3 aim) {
        if (this.trackPoint != null) {
            // Sent to a spot by its owner's compass: on to it, until it gets there
            Vec3 to = this.trackPoint.subtract(this.position().add(0.0, RENDER_HEIGHT, 0.0));
            if (to.length() < POINT_REACHED) {
                this.stopTracking();
                this.compassBlast(this.position().add(0.0, RENDER_HEIGHT, 0.0));
                return;
            }
            aim = to.normalize();
            this.trackHeading = aim;
        }
        Vec3 way = this.overWater(aim);
        if (++this.trackTicks > this.trackMaxTicks() || way == null) {
            this.stopTracking();
            return;
        }
        this.cosmicBooms();
        Vec3 velocity = this.getDeltaMovement();
        // A cosmic disc that has come round onto its way has finished that move: it takes a new one from its flicker's
        // look (a target there, or the way they look)
        if (this.isCosmic() && velocity.lengthSqr() > 1.0E-6 && velocity.normalize().dot(way) >= HEADING_DONE_COS && this.trackTicks % 10 == 0) {
            if (this.lookRetarget()) return;
        }
        double speed = Math.min(TRACK_MAX_SPEED, Math.max(velocity.length(), TRACK_MIN_SPEED) * TRACK_ACCELERATION);
        Vec3 heading = velocity.lengthSqr() < 1.0E-6 ? way : velocity.normalize();
        Vec3 turned = heading.scale(1.0 - TRACK_TURN).add(way.scale(TRACK_TURN));
        if (turned.lengthSqr() < 1.0E-6) turned = way;
        this.setDeltaMovement(turned.normalize().scale(speed));
        this.markMoved();
    }

    /// At the water's surface (in it, or just above it) a curve never steers down into it, only along it (null if
    /// the way left is too little to follow, so it stops curving); elsewhere the way as it is.
    private @Nullable Vec3 overWater(Vec3 way) {
        if (way.y >= 0.0) return way;
        BlockPos at = this.blockPosition();
        boolean water = this.isInWater() || this.level().getFluidState(at).is(net.minecraft.tags.FluidTags.WATER)
                || this.level().getFluidState(at.below()).is(net.minecraft.tags.FluidTags.WATER);
        if (!water) return way;
        Vec3 flat = new Vec3(way.x, 0.0, way.z);
        return flat.lengthSqr() < 0.04 ? null : flat.normalize();
    }

    /// Who last flicked it, and whether a rainbow disc has had its one new way from their look.
    private @Nullable Player flicker;
    private boolean lookRetargeted;
    /// Fastest a disc flies on once its curve is over (blocks per tick).
    private static final double AFTER_CURVE_SPEED = 1.6;
    /// A heading counts as reached within this (cosine; about 8 degrees).
    private static final double HEADING_DONE_COS = 0.99;

    /// A new way from where its flicker looks: the target nearest their look (as a flick picks), or with none the way
    /// they look. A rainbow disc gets this once, a cosmic one each time. Returns whether it took one.
    private boolean lookRetarget() {
        Player player = this.flicker;
        if (player == null || !player.isAlive() || player.level() != this.level()) return false;
        if (!this.isCosmic() && this.lookRetargeted) return false;
        this.lookRetargeted = true;
        Vec3 look = player.getLookAngle();
        // A cosmic disc goes for a crystal its flicker looks at, before anything else
        Entity target = this.glider();
        if (target == null && this.isCosmic()) target = this.crystalInLook(player, look);
        if (target == null) target = this.flickTarget(player, look);
        this.trackTarget = target;
        this.overshootTurns = 0;
        this.trackHeading = target == null ? look.normalize() : null;
        this.trackClosest = Double.MAX_VALUE;
        this.lockRing(ModParticles.DISC_STRIKE_RING, REDIRECT_RING_SIZE);
        return true;
    }

    /// Cosmic sparks following a cosmic disc (client side): one or two a tick, spread along the stretch it just flew,
    /// drifting off a little.
    private void cosmicSparks() {
        Vec3 at = this.position().add(0.0, RENDER_HEIGHT, 0.0);
        Vec3 velocity = this.getDeltaMovement();
        int count = 1 + this.random.nextInt(2);
        for (int i = 0; i < count; i++) {
            Vec3 back = velocity.scale(-this.random.nextDouble());
            double sx = (this.random.nextDouble() - 0.5) * 0.4, sy = (this.random.nextDouble() - 0.5) * 0.4, sz = (this.random.nextDouble() - 0.5) * 0.4;
            this.level().addParticle(ModParticles.COSMIC_SPARK, at.x + back.x + sx, at.y + back.y + sy, at.z + back.z + sz,
                    sx * 0.5, sy * 0.5, sz * 0.5);
        }
    }

    /// A new Cosmic Disc waiting where it was made (on its island): cosmic sparks fly up and away from the ground round it now and then,
    /// more the nearer its owner is.
    private void restingSparks() {
        float near = this.ownerNearness();
        // Few far off, ramping up steeply as its owner closes in
        float chance = RESTING_SPARK_CHANCE + ramp(near) * (RESTING_SPARK_NEAR - RESTING_SPARK_CHANCE);
        for (; chance > 0.0F; chance -= 1.0F) {
            if (this.random.nextFloat() > chance) return;
            // From the ground round it, up and away from it
            double angle = this.random.nextDouble() * Mth.TWO_PI;
            double reach = RESTING_SPARK_INNER + this.random.nextDouble() * (RESTING_SPARK_OUTER - RESTING_SPARK_INNER);
            double cos = Math.cos(angle), sin = Math.sin(angle);
            // Rising faster the nearer its owner is
            double rise = Mth.lerp(near, RESTING_SPARK_RISE, RESTING_SPARK_RISE_NEAR);
            this.level().addParticle(ModParticles.COSMIC_RESTING_SPARK, this.getX() + cos * reach, this.getY() + 0.05, this.getZ() + sin * reach,
                    cos * RESTING_SPARK_DRIFT * (0.5 + this.random.nextDouble()),
                    rise * (0.7 + this.random.nextDouble() * 0.6),
                    sin * RESTING_SPARK_DRIFT * (0.5 + this.random.nextDouble()));
        }
    }

    /// How near the owner of this (resting) Cosmic Disc is: 0 at OWNER_NEAR blocks or further (or not here), up to 1
    /// on top of it.
    public int restingWaveCount() {
        return this.getEntityData().get(RESTING_WAVES);
    }

    /// The curve everything round a waiting Cosmic Disc comes on along as its owner closes in (0 to 1 for 0 to 1):
    /// exponential, hardly anything until they are close, then steeply more.
    public static float ramp(float x) {
        if (x <= 0.0F) return 0.0F;
        if (x >= 1.0F) return 1.0F;
        return (float) ((Math.exp(RAMP * x) - 1.0) / (Math.exp(RAMP) - 1.0));
    }

    private static final double RAMP = 4.0;

    public float ownerNearness() {
        if (this.isShow()) return 1.0F;
        java.util.UUID owner = CosmicDiscs.owner(this.getStack());
        Player player = owner == null ? null : this.level().getPlayerByUUID(owner);
        if (player == null || player.isSpectator()) return 0.0F;
        double distance = player.distanceTo(this);
        return (float) Mth.clamp(1.0 - distance / OWNER_NEAR, 0.0, 1.0);
    }

    /// A resting Cosmic Disc whose owner is near: now and then a cosmic shockwave with a little screen shake, more
    /// often the nearer they are (every RESTING_WAVE_FAR ticks at the edge, RESTING_WAVE_NEAR right by it).
    private void restingWaves() {
        float near = this.ownerNearness();
        if (near <= 0.0F) {
            this.restingWaveIn = 0;
            return;
        }
        if (--this.restingWaveIn > 0) return;
        // Coming on quicker and quicker as its owner gets nearer
        this.restingWaveIn = Math.round(Mth.lerp(ramp(near), RESTING_WAVE_FAR, RESTING_WAVE_NEAR));
        // Flat on the ground under it (at the disc's height it seemed to lift off as it spread)
        Vec3 at = this.position().add(0.0, 0.04, 0.0);
        // (the screen shake with it is the client's, see QuakingGround)
        this.sendShockwave(ModParticles.COSMIC_RESTING_RING, new Vec3(0.0, 1.0, 0.0), at, RESTING_WAVE_SIZE * (0.6F + ramp(near) * 0.9F), 0xFFFFFF);
        this.getEntityData().set(RESTING_WAVES, this.getEntityData().get(RESTING_WAVES) + 1);
        this.endFlashSound(0.3F + near * 0.5F);
    }

    private int restingWaveIn;
    /// Chance a tick that a resting Cosmic Disc gives off a spark, with its owner far and right by it (past 1: more
    /// than one a tick); how fast one rises and drifts (blocks per tick).
    private static final float RESTING_SPARK_CHANCE = 0.05F;
    private static final float RESTING_SPARK_NEAR = 1.6F;
    private static final double RESTING_SPARK_RISE = 0.035;
    private static final double RESTING_SPARK_RISE_NEAR = 0.1;
    private static final double RESTING_SPARK_DRIFT = 0.03;
    /// The ring of ground round it the sparks come from (blocks from it).
    private static final double RESTING_SPARK_INNER = 0.3;
    private static final double RESTING_SPARK_OUTER = 1.2;
    /// How near its owner has to be for a resting Cosmic Disc to stir (blocks).
    private static final double OWNER_NEAR = 24.0;
    private static final int RESTING_WAVE_FAR = 80;
    private static final int RESTING_WAVE_NEAR = 14;
    private static final float RESTING_WAVE_SIZE = 1.5F;

    /// A cosmic disc sets off cosmic sonic booms now and then as it flies.
    private void cosmicBooms() {
        if (!this.isCosmic() || this.trackTicks % COSMIC_BOOM_EVERY != 0) return;
        this.shockwave(ModParticles.DISC_STRIKE_RING, this.getDeltaMovement(), this.position().add(0.0, RENDER_HEIGHT, 0.0), COSMIC_BOOM_SIZE);
        this.endFlashSound(COSMIC_BOOM_VOLUME);
    }

    /// The sound of a cosmic boom: the End's sky flash (the mod's own copy, so it plays on every version).
    private void endFlashSound(float volume) {
        if (this.level().isClientSide()) return;
        if (this.isCosmicDisc()) {
            // A true Cosmic Disc's is heard much further off (a sound reaches 16 blocks a point of volume past 1), and
            // further still by its owner
            float pitch = 0.9F + this.random.nextFloat() * 0.3F;
            Player owner = this.getOwner() instanceof Player player ? player : null;
            this.level().playSound(owner, this.getX(), this.getY(), this.getZ(), me.gv0id.arbalests.sound.ModSounds.COPPER_DISC_COSMIC_BOOM,
                    net.minecraft.sounds.SoundSource.NEUTRAL, Math.max(volume, COSMIC_DISC_SOUND_RANGE / 16.0F), pitch);
            if (owner instanceof net.minecraft.server.level.ServerPlayer player && player.level() == this.level()
                    && player.distanceToSqr(this) < COSMIC_DISC_OWNER_SOUND_RANGE * COSMIC_DISC_OWNER_SOUND_RANGE) {
                player.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(
                        net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(me.gv0id.arbalests.sound.ModSounds.COPPER_DISC_COSMIC_BOOM),
                        net.minecraft.sounds.SoundSource.NEUTRAL, this.getX(), this.getY(), this.getZ(),
                        Math.max(volume, COSMIC_DISC_OWNER_SOUND_RANGE / 16.0F), pitch, this.random.nextLong()));
            }
            return;
        }
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), me.gv0id.arbalests.sound.ModSounds.COPPER_DISC_COSMIC_BOOM,
                net.minecraft.sounds.SoundSource.NEUTRAL,
                volume, 0.9F + this.random.nextFloat() * 0.3F);
    }

    /// How far a true Cosmic Disc's cosmic sound is heard (blocks), and by its owner.
    private static final float COSMIC_DISC_SOUND_RANGE = 64.0F;
    private static final float COSMIC_DISC_OWNER_SOUND_RANGE = 128.0F;
    private static final int COSMIC_BOOM_EVERY = 8;
    private static final float COSMIC_BOOM_SIZE = 0.9F;
    private static final float COSMIC_BOOM_VOLUME = 0.6F;

    /// What a flicked disc has hit (or missed) on this run, by entity id, so it goes on to others.
    private final java.util.Set<Integer> chain = new java.util.HashSet<>();
    /// Enemies a rainbow disc goes into, one after another.
    private static final int RAINBOW_CHAIN = 5;
    /// How far a chaining disc looks for the next one.
    private static final double CHAIN_RANGE = 24.0;

    /// The nearest living thing the disc can see within CHAIN_RANGE that it hasn't hit this run (not its owner).
    private @Nullable Entity nextChainTarget() {
        Entity glider = this.glider();
        if (glider != null) return glider;
        Entity revenge = this.revengeTarget();
        if (revenge != null && !this.chain.contains(revenge.getId())) return revenge;
        Vec3 from = this.position().add(0.0, RENDER_HEIGHT, 0.0);
        Entity owner = this.getOwner();
        Entity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Entity entity : this.level().getEntities(this, this.getBoundingBox().inflate(CHAIN_RANGE))) {
            if (!(entity instanceof LivingEntity) || !entity.isAlive() || entity.isSpectator() || entity == owner
                    || entity instanceof net.minecraft.world.entity.decoration.ArmorStand || this.chain.contains(entity.getId())
                    || this.skipsPlayer(entity)) continue;
            Vec3 centre = entity.getBoundingBox().getCenter();
            double distance = centre.distanceTo(from);
            if (distance > CHAIN_RANGE || distance >= bestDistance) continue;
            if (this.level().clip(new net.minecraft.world.level.ClipContext(from, centre, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS) continue;
            best = entity;
            bestDistance = distance;
        }
        return best;
    }

    /// Back to its owner with no hitbox (through mobs, players and projectiles), unredirectable until caught.
    /// Called back by its owner's Cosmic Compass: it turns (or lifts off the ground) and flies home to them, passing
    /// through everything on the way.
    /// Sent off by its owner's Cosmic Compass after something they pointed at (or to a spot): a run like a flick's,
    /// not held back by the edge of its range, and then home.
    public void sendTo(Player owner, @Nullable Entity target, Vec3 point) {
        this.freshFlight(owner);
        this.chain.clear();
        this.flicker = owner;
        this.trackTarget = target;
        this.trackPoint = target == null ? point : null;
        Vec3 aim = (target == null ? point : target.getBoundingBox().getCenter()).subtract(this.position().add(0.0, RENDER_HEIGHT, 0.0));
        Vec3 way = aim.lengthSqr() < 1.0E-6 ? owner.getLookAngle() : aim.normalize();
        this.trackHeading = target == null ? way : null;
        this.trackClosest = Double.MAX_VALUE;
        this.trackTicks = 0;
        this.cosmicRunTicks = 0;
        this.overshootTurns = 0;
        this.sentOut = true;
        this.setDeltaMovement(way.scale(Math.max(this.getDeltaMovement().length(), TRACK_MIN_SPEED)));
        // A cosmic spark where they pointed (not a strike's burst at the disc)
        if (this.level() instanceof ServerLevel server) {
            Vec3 mark = target == null ? point : target.getBoundingBox().getCenter();
            Compat.sendFar(server, ModParticles.COSMIC_MARK, mark.x, mark.y, mark.z, 1, 0, 0, 0, 0);
        }
        this.markMoved();
    }

    /// Where its owner's compass sent it: a small cosmic blast, hurting a little and knocking things back (not its
    /// owner, nor any block).
    private void compassBlast(Vec3 at) {
        if (!(this.level() instanceof ServerLevel server)) return;
        Entity owner = this.getOwner();
        me.gv0id.arbalests.util.CosmicPortal.boom(server, at);
        net.minecraft.world.damagesource.DamageSource source = this.damageSources().explosion(this, owner);
        for (LivingEntity living : server.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(BLAST_RADIUS))) {
            if (living == owner || !living.isAlive()) continue;
            Vec3 centre = living.getBoundingBox().getCenter();
            double distance = centre.distanceTo(at);
            if (distance > BLAST_RADIUS) continue;
            float f = (float) (1.0 - distance / BLAST_RADIUS);
            Compat.hurt(living, server, source, BLAST_DAMAGE * f);
            Vec3 away = centre.subtract(at);
            away = away.lengthSqr() < 1.0E-6 ? Vec3.ZERO : away.normalize();
            living.push(away.x * BLAST_KNOCKBACK * f, BLAST_LIFT * f, away.z * BLAST_KNOCKBACK * f);
            //? if >=26.3 {
            /*living.needsSync = true;
            *///?} else {
            living.hurtMarked = true;
            //?}
        }
    }

    /// The compass blast: how far it reaches (blocks), how much it hurts and knocks back at most (in the middle).
    private static final double BLAST_RADIUS = 3.5;
    private static final float BLAST_DAMAGE = 4.0F;
    private static final double BLAST_KNOCKBACK = 0.9;
    private static final double BLAST_LIFT = 0.35;

    /// Brought before its owner by their Cosmic Compass: it hangs still at that spot for HOVER_TICKS (to be hit away),
    /// then comes home.
    public void hoverAt(Player owner, Vec3 at) {
        // (its run over first: ending one sends it home, and the fresh flight takes that back)
        this.stopTracking();
        this.freshFlight(owner);
        this.setPos(at.x, at.y, at.z);
        this.xo = at.x;
        this.yo = at.y;
        this.zo = at.z;
        this.setDeltaMovement(Vec3.ZERO);
        this.hoverTicks = HOVER_TICKS;
        this.getEntityData().set(HOVERING, true);
        this.markMoved();
    }

    /// Out flying anew for its owner: not on its way home, nor lying about.
    private void freshFlight(Player owner) {
        this.setOwner(owner);
        this.grounded = false;
        this.groundedSettled = false;
        this.setInGround(false);
        this.ghost = false;
        this.BOOMERANG = true;
        this.dealtDamage = 3;
        this.countDown = LIFE_CYCLE * 2;
        this.returnTimer = 0;
        this.passing = false;
        this.clipTicks = 0;
        this.flightTicks = 0;
        this.returnHits.clear();
        this.hoverTicks = 0;
        this.getEntityData().set(HOVERING, false);
        this.getEntityData().set(SPENT, false);
    }

    private int hoverTicks;
    private static final int HOVER_TICKS = 100;
    /// A spot its owner's compass sent it to, and whether it was sent (so goes past the edge of its range).
    private @Nullable Vec3 trackPoint;
    private boolean sentOut;
    /// How near a spot it was sent to counts as there (blocks).
    private static final double POINT_REACHED = 1.5;

    public void recall(Player owner) {
        this.hoverTicks = 0;
        this.getEntityData().set(HOVERING, false);
        this.grounded = false;
        this.groundedSettled = false;
        this.setInGround(false);
        // (no gravity on the way home: see getDefaultGravity)
        this.returnAsGhost(owner);
        this.markMoved();
    }

    private void returnAsGhost(@Nullable Entity owner) {
        if (owner != null) this.setOwner(owner);
        this.ghost = true;
        this.BOOMERANG = true;
        this.dealtDamage = 0;
        this.countDown = 0;
        this.stopTracking();
    }

    /// A special (flicked) disc's damage and a cosmic one's (times), and the share of a cosmic hit that gets through
    /// a shield.
    private static final float SPECIAL_DAMAGE = 1.5F;
    private static final float COSMIC_DAMAGE = 2.0F;
    /// A Cosmic Disc's damage (times), always, on top of the rest.
    private static final float COSMIC_DISC_DAMAGE = 1.5F;
    /// A Cosmic Disc's hit (before enchantments and its cosmic run's bonus).
    private static final float COSMIC_DISC_HIT_DAMAGE = 6.0F;
    /// A Revengeful Disc thrown by the one it was taken from: its damage (times), weight (times) and spin (times).
    private static final float REVENGE_WEAK_DAMAGE = 0.5F;
    private static final double REVENGE_WEAK_GRAVITY = 2.0;
    private static final double REVENGE_WEAK_SPIN = 0.3;
    /// A Revengeful Disc's effects: all but black.
    private static final int REVENGE_DARK = 0x140C18;
    private static final float COSMIC_SHIELD_DAMAGE = 0.2F;

    /// Ticks the game waits to see where a player ends up looking after hitting the disc.
    private static final int FLICK_WINDOW = 3;
    /// A flick's target: up to this far from the player, within this cone (cosine; about 20 degrees) of their look.
    private static final double FLICK_RANGE = 48.0;
    private static final double FLICK_CONE_COS = 0.94;
    /// A second flick goes back for the last owner if the player faces within this (cosine; about 35 degrees) of them.
    private static final double OWNER_FAVOUR_COS = 0.82;
    /// Tracking: share of the way it turns toward the target each tick, speed gained each tick (times), its least
    /// and most speed, how much further than its closest it can get before it has missed, and the longest it tracks.
    private static final double TRACK_TURN = 0.3;
    /// Within this of its target (blocks) a cosmic disc turns this much of the way each tick.
    private static final double COSMIC_SHARP_RANGE = 8.0;
    private static final double COSMIC_SHARP_TURN = 0.85;
    /// A sharp turn is only taken when the target is off its heading by more than this (cosine; about 25 degrees),
    /// then not again for COSMIC_SHARP_COOLDOWN ticks; its strike is left this far behind the disc.
    private static final double COSMIC_SHARP_NEEDED_COS = 0.9;
    private static final int COSMIC_SHARP_COOLDOWN = 20;
    /// Times a cosmic disc cuts back onto a target it overshot before it gives it up (for the next).
    private static final int COSMIC_OVERSHOOT_TURNS = 2;
    private int overshootTurns;
    private static final double COSMIC_SHARP_STRIKE_BEHIND = 0.6;
    private int sharpTurnCooldown;

    /// A cosmic disc never goes after players.
    private boolean skipsPlayer(Entity entity) {
        // (a Cosmic Disc's run does go after someone flying with an elytra)
        if (this.huntsGliders() && this.isGlider(entity)) return false;
        return entity instanceof Player && (this.theme == THEME_COSMIC || this.isCosmic());
    }

    // - - - Elytra hunting - - -
    // A Cosmic Disc on a cosmic run locks onto players flying with an elytra before anything else, follows them as long
    // as it takes, and instead of hurting them jams their elytra.

    private boolean chasingGlider() {
        return this.trackTarget != null && this.huntsGliders() && this.isGlider(this.trackTarget);
    }

    private boolean huntsGliders() {
        return this.isCosmicDisc() && (this.isCosmic() || this.theme == THEME_COSMIC);
    }

    private boolean isGlider(Entity entity) {
        if (!(entity instanceof Player player) || !player.isFallFlying() || !player.isAlive() || player.isSpectator()) return false;
        Entity owner = this.getOwner();
        return owner == null || owner != player && !owner.isAlliedTo(player);
    }

    /// The nearest player flying with an elytra in sight, within FLICK_RANGE.
    private @Nullable Entity glider() {
        if (!this.huntsGliders()) return null;
        Vec3 from = this.position().add(0.0, RENDER_HEIGHT, 0.0);
        Entity best = null;
        double bestDistance = FLICK_RANGE;
        for (Player player : this.level().players()) {
            // (one already jammed, or already hit on this run, is left be)
            if (!this.isGlider(player) || this.chain.contains(player.getId())
                    || player.hasEffect(me.gv0id.arbalests.effect.ModEffects.ELYTRA_JAMMED)) continue;
            Vec3 centre = player.getBoundingBox().getCenter();
            double distance = centre.distanceTo(from);
            if (distance >= bestDistance) continue;
            if (this.level().clip(new ClipContext(from, centre, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
                    .getType() == HitResult.Type.BLOCK) continue;
            best = player;
            bestDistance = distance;
        }
        return best;
    }
    private static final double TRACK_ACCELERATION = 1.06;
    private static final double TRACK_MIN_SPEED = 0.8;
    private static final double TRACK_MAX_SPEED = 3.5;
    private static final double TRACK_MISS_MARGIN = 1.5;
    private static final int TRACK_MAX_TICKS = 100;
    /// A cosmic disc's run lasts twice as long.
    private static final int COSMIC_MAX_TICKS = 200;

    private int trackMaxTicks() {
        return this.isCosmic() ? COSMIC_MAX_TICKS : TRACK_MAX_TICKS;
    }

    /// Instability at which the halo breaks; redirects a crossbow-shot disc takes to get there.
    public static final float MAX_INSTABILITY = 10.0F;
    private static final float MAX_CROSSBOW_REDIRECTS = 3.0F;
    /// Each redirect speeds the disc up by this share per point of instability (so the 10th is 1.5 times).
    private static final double SPEED_PER_INSTABILITY = 0.05;
    /// Spin added per point of instability gained.
    private static final float SPIN_PER_INSTABILITY = 0.12F;
    /// The rainbow shockwave: rings, the first one's size, and how much bigger each next one is.
    private static final int RAINBOW_RINGS = 7;
    private static final float RAINBOW_BASE_SIZE = 1.0F;
    private static final float RAINBOW_SIZE_STEP = 0.3F;

    /// Spin of a thrown disc, and of one shot from the crossbow.
    public static final float THROW_SPIN = 1.0F;
    public static final float CROSSBOW_SPIN = 3.5F;
    /// Share of its spin a disc keeps each tick in the air (about half after 10 seconds), and in water.
    private static final float SPIN_KEEP = 0.9965F;
    private static final float SPIN_KEEP_WATER = 0.96F;
    /// Share of its spin a disc keeps each time it skips on water.
    private static final float SPIN_KEEP_SKIP = 0.9F;
    /// How strongly spin holds the disc up: its weight is divided by 1 + this × spin power.
    private static final double SPIN_GRAVITY = 0.25;
    /// Speed toward the surface (blocks per tick) a spinning disc gains each tick in water, per spin power, at full
    /// sideways speed (WATER_LIFT_SPEED or more).
    private static final double SPIN_WATER_LIFT = 0.008;
    private static final double WATER_LIFT_SPEED = 0.6;
    /// How much spin helps a skip: the disc skips as if this much (plus this much more per spin power) as fast.
    private static final double SKIP_SPIN_BASE = 0.4;
    private static final double SKIP_SPIN_GAIN = 0.6;
    /// Most the disc turns on screen in a tick, in degrees (past half a turn it would seem to spin backwards).
    private static final float MAX_SPIN_STEP = 170.0F;

    /// Degrees the disc turns each tick: its spin's worth.
    private float spinStep() {
        float spin = this.level().isClientSide() ? this.getSpinAmount() : this.spinAmount;
        return Math.min(MAX_SPIN_STEP, ROTATION_SPEED * spin);
    }

    /// Set by the crossbow: a sonic boom where the disc leaves it, on its first tick.
    private boolean launchBoom;

    public void launchBoom() {
        this.launchBoom = true;
    }

    /// Hitting a block slower than this (blocks per tick) ends the bouncing.
    private static final double MIN_BOUNCE_SPEED = 0.3;
    /// Ticks a returning disc waits for a missing owner (a relog) before it gives up and falls.
    private static final int OWNER_GRACE_TICKS = 100;
    private int ownerMissingTicks;

    public MusicDiscEntity(Level world, double x, double y, double z, ItemStack stack) {
        super(ModEntityType.MUSIC_DISC, x, y, z, world, stack, null);
        // (the stack is synced data: without it the disc lost what it was, a Cosmic Disc drawing and acting as a plain one)
        setPickupItemStack(stack);
        this.entityData.set(ITEM_STACK, stack);
        setAsStackHolder(stack);
        defaultBoundingBox = this.getBoundingBox();
    }

    private boolean isOwnerAlive() {
        Entity entity = this.getOwner();
        return entity != null && entity.isAlive() && (!(entity instanceof ServerPlayer) || !entity.isSpectator());
    }

    @Override
    public void tick() {
        this.movedAt = this.level().getGameTime();
        if (this.level().isClientSide() && this.getEntityData().get(CLAIMED_AT) != NOT_CLAIMED) this.claimTicks++;
        if (this.isInert() && this.claimTime(0.0F) >= CosmicClaim.FLY) {
            this.flyToOwner();
            return;
        }
        if (!this.level().isClientSide() && this.isCosmicDisc() && this.tickCosmicDisc()) return;
        if (!this.level().isClientSide() && this.hoverTicks > 0) {
            // Hanging before its owner: still, its flight time not running
            this.setDeltaMovement(Vec3.ZERO);
            this.flightTicks = 0;
            this.countDown = LIFE_CYCLE * 2;
            if (--this.hoverTicks <= 0) this.getEntityData().set(HOVERING, false);
        }
        if (!this.level().isClientSide()) {
            this.tickEcho();
            this.tickPowderSnow();
            if (this.pendingHitTicks > 0) this.watchHit();
            this.tickRange();
            this.tickTracking();
            this.getEntityData().set(CURVING, this.isTracking());
        }
        if (this.getStack() == null || this.getStack().getItem() == Items.AIR) {
            this.discard();
        }
        if (this.inGroundTime > 4) {
            if (this.theme != THEME_NONE && !this.level().isClientSide()) this.setTheme(THEME_NONE);
            this.dealtDamage = 0;
            this.ground = true;
        }
        if (this.level().isClientSide()) {
            this.tickSpin();
            // A cosmic disc's trail (attached once; it narrows away when the disc stops being cosmic)
            if ((this.isCosmic() || this.isCosmicDisc()) && this.inGroundTime < 1 && !this.isInert()) RibbonTrailEffect.attach(ModParticles.COSMIC_DISC_TRAIL, 0xFFFFFFFF, this, 0.5F, 8);
            if (this.isCosmic() && this.inGroundTime < 1) this.cosmicSparks();
            if (this.isInert() && this.isCosmicDisc() && this.claimTime(0.0F) < CosmicClaim.FADE) this.restingSparks();
            QUAKE_TICK.accept(this);
            if (this.isCosmic() && !this.cosmicAmbient) COSMIC_AMBIENT.accept(this);
            this.cosmicAmbient = this.isCosmic();
            if (this.heardCues < 0) this.heardCues = this.getEntityData().get(SONG_CUES);
            if (this.heardReturns < 0) this.heardReturns = this.getEntityData().get(RETURN_CUES);
            if (this.heardDeflects < 0) this.heardDeflects = this.getEntityData().get(DEFLECT_CUES);
            if (this.heardFlicks < 0) this.heardFlicks = this.getEntityData().get(FLICK_CUES);
            if (this.heardShakes < 0) this.heardShakes = this.getEntityData().get(SHAKE_CUES);
            if (!this.getRecord().isEmpty()) SONG_TICK.accept(this);
        }
        if (this.inGroundTime < 1){
            float rotation = this.getEntityData().get(ROTATION);
            this.getEntityData().set(ROTATION, (rotation + this.spinStep()) % 360);
            this.ground = false;

            //this.setVelocity(this.getVelocity().add(0,Math.min( (float)(ROTATION_SPEED * (this.getVelocity().lengthSquared()) / 1000), 0.04),0));
        }
        Entity owner = this.getOwner();
        if (BOOMERANG && owner != null && this.inGroundTime > 0 && !this.returning()) {
            // Stuck in a block on the way out (a corner, a thin block): head back right away
            this.countDown = 0;
        }
        // After a relog the disc can tick before its owner is back in the world: give the owner a moment to show up
        this.ownerMissingTicks = owner == null ? this.ownerMissingTicks + 1 : 0;
        if (BOOMERANG && (dealtDamage < 1 || countDown < 1) && owner == null && this.ownerMissingTicks > OWNER_GRACE_TICKS
                && !this.level().isClientSide()) {
            // Nobody to return to (the owner left for good): stop flying and fall like a dropped arrow. It can be
            // stuck inside a block it was passing through, so let go of that too.
            this.BOOMERANG = false;
            this.passing = false;
            this.setNoPhysics(false);
            this.setNoGravity(false);
            this.setInGround(false);
        }
        if ( BOOMERANG && (dealtDamage < 1 || countDown < 1) && owner != null
                && !(this.level().isClientSide() && this.getEntityData().get(CURVING))){
            if (!this.isOwnerAlive()) {
                if (this.level() instanceof ServerLevel serverWorld && this.isCosmicDisc()) {
                    // (a Cosmic Disc waits through a portal for its owner to be back)
                    CosmicDiscs.portalAway(serverWorld, this.position(), this.getStack());
                } else if (this.level() instanceof ServerLevel serverWorld && this.pickup == Pickup.ALLOWED) {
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

                // Solid on the way back: at each block it hits it either bounces or clips through (see onHitBlock).
                // While clipping it passes through until it is out of the blocks again.
                if (this.inGroundTime > 0) this.passing = true;
                boolean inBlocks = this.isNoPhysics() && !this.level().noCollision(this, this.getBoundingBox());
                boolean passThrough = this.passing || this.clipTicks > 0 || inBlocks;
                if (this.clipTicks > 0) this.clipTicks--;
                if (passThrough && !this.isNoPhysics()) this.setInGround(false);
                this.setNoPhysics(passThrough);
                if (passThrough && !this.level().isClientSide()) {
                    // Arrows passing through blocks hit nothing: look for entities along this tick's move
                    EntityHitResult hit = this.findHitEntity(this.position(), this.position().add(this.getDeltaMovement()));
                    if (hit != null) this.returnHit(hit.getEntity());
                }
                Vec3 vec3d = returnSpot(owner).add(Compat.unitVec(owner.getNearestViewDirection()).scale(0.5)).subtract(this.getEyePosition());
                //this.setPos(this.getX(), this.getY() + vec3d.y * 0.015 * (double)returnSpeed, this.getZ());
                double d = 0.05 * (double)returnSpeed;
                if (this.distanceTo(owner) <= 2) this.setDeltaMovement(this.getDeltaMovement().scale(0.05));
                this.setDeltaMovement(this.getDeltaMovement().scale(0.95).add(vec3d.normalize().scale(d)));
                if (this.returnTimer == 0 && !this.level().isClientSide()) {
                    // Turning back: snaps toward its owner at the speed it had, with a sonic boom just behind it
                    Vec3 toOwner = returnSpot(owner).subtract(this.position());
                    if (toOwner.lengthSqr() > 1.0E-6) {
                        this.setDeltaMovement(toOwner.normalize().scale(this.getDeltaMovement().length()));
                        this.markMoved();
                    }
                    // (a spent cosmic disc turns back with a cosmic boom, its last cosmic effect: plain from then on,
                    // water booms included)
                    if (this.isSpent() && this.theme == THEME_COSMIC) {
                        this.lockRing(ModParticles.DISC_STRIKE_RING, SPENT_RETURN_RING_SIZE); this.endFlashSound(1.0F);
                        this.setTheme(THEME_NONE);
                    } else {
                        this.lockRing(ModParticles.DISC_STRIKE_RING, RETURN_RING_SIZE);
                    }
                    // A disc with a record also plays its song's note (on the clients)
                    // Quietly, and always heard by the owner
                    this.ownerAlwaysHears(me.gv0id.arbalests.sound.ModSounds.COPPER_DISC_STRIKE, STRIKE_VOLUME, 1.0F + this.random.nextFloat() * 0.2F);
                    if (!this.getRecord().isEmpty()) this.getEntityData().set(RETURN_CUES, this.getEntityData().get(RETURN_CUES) + 1);
                }

                this.returnTimer++;
            }
        }

        // (its flight time doesn't run out while it curves: it would start heading home mid-curve, and the pull home
        // against the curve's pull ahead left it circling a point out in front)
        boolean curving = this.level().isClientSide() ? this.getEntityData().get(CURVING) : this.isTracking();
        if (dealtDamage > 0 && countDown > 0 && !curving){
            countDown--;
        }
        if (BOOMERANG && !this.returning() && !curving && ++this.flightTicks >= MAX_FLIGHT_TICKS) {
            countDown = 0;
        }
        super.tick();
        if (!this.level().isClientSide()) {
            boolean back = this.returning() && !this.isInert() && this.inGroundTime < 1;
            if (this.getEntityData().get(COMING_BACK) != back) {
                // (its cosmic run is over by the time it turns back: the theme it kept says it was one)
                if (back) this.getEntityData().set(COMING_BACK_COSMIC, this.isCosmicDisc() || this.isCosmic() || this.theme == THEME_COSMIC || this.isSpent());
                this.getEntityData().set(COMING_BACK, back);
            }
        } else {
            boolean back = this.getEntityData().get(COMING_BACK);
            if (back && !this.wasComingBack && !this.isRemoved()) {
                // Turning back: a flash left where it turned, seen from afar (a cosmic spark for a cosmic one)
                boolean cosmicFlash = this.isCosmicDisc() || this.getEntityData().get(COMING_BACK_COSMIC);
                this.level().addParticle(cosmicFlash ? ModParticles.RETURN_COSMIC_FLASH : ModParticles.RETURN_FLASH,
                        this.getX(), this.getY(), this.getZ(), this.getId(), 0.0, 0.0);
            }
            this.wasComingBack = back;
        }
        // (and where it got to this tick, before the next: a chunk it just flew into ticks it too)
        if (!this.level().isClientSide() && this.isCosmicDisc() && !this.isRemoved()) Compat.loadChunksAround((ServerLevel) this.level(), this);
        if (this.level().isClientSide()) {
            this.tickDiscNormal();
        }
        // A tick after leaving the crossbow: the sonic boom where the disc actually is, facing the way it flies
        if (this.launchBoom && !this.level().isClientSide()) {
            this.launchBoom = false;
            this.shockwave(ModParticles.DISC_STRIKE_RING, this.getDeltaMovement(), this.position().add(0.0, RENDER_HEIGHT, 0.0), 0.0F);
        }
        // The game only notices water at the start of a tick, so a disc that just dived in would sit a whole tick under
        // the surface before skipping (dipping its trail into the water): check where it is now
        boolean inWater = this.isInWater() || this.level().getFluidState(this.blockPosition()).is(net.minecraft.tags.FluidTags.WATER);
        this.tickSpinAmount(inWater);
        if (inWater){
            if (!wasInWater && !this.isNoPhysics() && this.skipOnWater()) {
                wasInWater = false;
            } else {
                // Breaking through the surface
                if (!wasInWater) this.surfaceRing();
                wasInWater = true;
                this.wakeRings();
                // A spinning disc planes up toward the surface, the more the faster it goes sideways
                if (!this.isNoPhysics() && !this.level().isClientSide()) {
                    double sideways = Math.min(1.0, this.getDeltaMovement().horizontalDistance() / WATER_LIFT_SPEED);
                    this.setDeltaMovement(this.getDeltaMovement().add(0.0, SPIN_WATER_LIFT * this.spinPower() * sideways, 0.0));
                }
            }
        } else if (inGroundTime < 1){
            wasInWater = false;
            spawnParticles(1);
        }


    }

    public boolean returning(){
        return this.returnTimer > 0;
    }

    @Nullable
    @Override
    protected EntityHitResult findHitEntity(Vec3 currentPosition, Vec3 nextPosition) {
        if (this.ghost) return null;
        if (this.dealtDamage < 1 && !this.returning()) return null;
        EntityHitResult hit = super.findHitEntity(currentPosition, nextPosition);
        if (hit != null && this.returning() && (hit.getEntity() == this.getOwner() || this.returnHits.contains(hit.getEntity().getId()))) {
            return null;
        }
        return hit;
    }

    public Vec3 bounce( BlockHitResult blockHitResult,Vec3 entityVel, double bounceStrenght){

        Vec3 DdirVec = Compat.unitVec(blockHitResult.getDirection());

        return entityVel.multiply(
                (DdirVec.x == 0) || (Math.signum(entityVel.x) == DdirVec.x) ? 1 : -1,
                (DdirVec.y == 0) || (Math.signum(entityVel.y) == DdirVec.y) ? 1 : -1,
                (DdirVec.z == 0) || (Math.signum(entityVel.z) == DdirVec.z) ? 1 : -1
        ).scale(bounceStrenght);
    }

    /// Only struck straight on (a melee hit) redirects the disc: damage that only traces back to someone (their
    /// explosion, their firework...) would otherwise send it where they are looking, with the strike effect, though
    /// nobody hit it.
    @Override
    //? if >=1.21.2 {
    public boolean hurtServer(net.minecraft.server.level.ServerLevel world, net.minecraft.world.damagesource.DamageSource source, float amount) {
    //?} else {
    /*public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
    *///?}
        if (source.getEntity() != null && source.getDirectEntity() != source.getEntity()) return false;
        // Halo broken (a cosmic disc's too), spent, or heading home through everything: nothing can hit it
        if (this.isUnstable() || this.isSpent() || this.ghost || this.isInert() || this.grounded) return false;
        //? if >=1.21.2 {
        return super.hurtServer(world, source, amount);
        //?} else {
        /*return super.hurt(source, amount);
        *///?}
    }

    /// A player's attack passes it by entirely while nothing can hit it (on the client too, so it isn't predicted).
    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        if (this.isCosmicDisc() && (this.isInert() || this.grounded)) {
            // Lying where it came to rest: someone else moving it sends it to its owner
            if (this.grounded && !this.isInert() && this.level() instanceof ServerLevel server && attacker instanceof Player player
                    && !CosmicDiscs.ownedBy(this.getStack(), player)) {
                CosmicDiscs.portalAway(server, this.position(), this.getStack());
                this.discard();
            }
            return true;
        }
        return this.isUnstable() || this.isSpent() || this.ghost || super.skipAttackInteraction(attacker);
    }

    //? if >=1.21.9 {
    /*private @Nullable Entity lastDeflector;

    @Override
    public boolean deflect(ProjectileDeflection deflection, @Nullable Entity deflector, @Nullable net.minecraft.world.entity.EntityReference<Entity> owner, boolean fromAttack) {
        if (!this.deflectableBy(deflector)) return false;
        this.lastDeflector = deflector;
        return super.deflect(deflection, deflector, owner, fromAttack);
    }

    @Override
    protected void onDeflection(boolean fromAttack) {
        this.onDeflection(this.lastDeflector, fromAttack);
    }
    *///?}

    //? if <1.21.9 {
    @Override
    public boolean deflect(ProjectileDeflection deflection, @Nullable Entity deflector, @Nullable Entity owner, boolean fromAttack) {
        if (!this.deflectableBy(deflector)) return false;
        return super.deflect(deflection, deflector, owner, fromAttack);
    }
    //?}

    /// Only its owner can hit a Cosmic Disc: anything else (other players, projectiles) doesn't move it.
    private boolean deflectableBy(@Nullable Entity deflector) {
        if (!this.isCosmicDisc()) return true;
        return deflector instanceof Player player && CosmicDiscs.ownedBy(this.getStack(), player);
    }

    //? if <1.21.9
    @Override
    protected void onDeflection(@Nullable Entity deflector, boolean fromAttack) {
        //? if <1.21.9
        super.onDeflection(deflector, fromAttack);
        dealtDamage = 3;
        countDown = LIFE_CYCLE * 2;
        this.hoverTicks = 0;
        this.getEntityData().set(HOVERING, false);
        lastAffected = null;
        returnTimer = 0;
        passing = false;
        clipTicks = 0;
        flightTicks = 0;
        interactedWithJukebox = false;
        returnHits.clear();
        // Who it belonged to, and whether it was tracking a flick target, before this hit
        Entity previousOwner = this.getOwner();
        // (a rainbow disc counts as special for its whole flight, whoever it's after, if anyone)
        boolean wasTracking = this.isTracking() || this.theme == THEME_RAINBOW;
        this.stopTracking();
        this.pendingHitTicks = 0;

        // (a Cosmic Disc only ever belongs to its maker)
        if(deflector instanceof Projectile projectile && !this.isBound()) this.setOwner(projectile.getOwner());
        if(deflector instanceof Player playerEntity && !this.isBound()) this.setOwner(playerEntity);

        if (pDmg < MAX_DAMAGE){
            pDmg++;
        }

        // A player's hit is settled a tick later (see settleHit): it may turn out to be a flick
        Entity target = deflector instanceof Projectile || deflector instanceof Player ? null : targetNearest(this.getOwner(), null,null);
        if (deflector instanceof Player && !this.level().isClientSide()) {
            // For now it flies where the player looked as they hit it
        }
        else if (deflector instanceof Projectile shot && (shot.getOwner() != null || shot.getDeltaMovement().lengthSqr() > 1.0E-6)) {
            // Struck by another projectile (an arrow...): like vanilla's aim deflection, sent where the shooter is
            // looking, with no target lock (or the way the projectile flew, if it has no shooter)
            Vec3 way = shot.getOwner() != null ? shot.getOwner().getLookAngle() : shot.getDeltaMovement();
            this.setDeltaMovement(way.normalize().scale(PROJECTILE_DEFLECT_SPEED));
        }
        else if (target != null){
            Vec3 targetPos = new Vec3(target.getEyePosition().x, (target.position().y + target.getEyePosition().y) / 2, target.getEyePosition().z);
            double vel = this.getDeltaMovement().length();
            this.setDeltaMovement(targetPos.add(this.position().reverse()).normalize().scale(vel * 1));
            // Locking onto its first target: the small sonic boom ring
            this.lockRing(ModParticles.DISC_LOCK_RING, REDIRECT_RING_SIZE);
        }
        else {
            this.setDeltaMovement(this.getDeltaMovement().scale(1.3));
        }

        this.setNoPhysics(false);
        this.setBoundingBox(defaultBoundingBox);
        // A disc with a record also plays its song's note (on the clients)
        if (!this.level().isClientSide()) {
            this.deflectSound();
            // Knocked by another disc: the coloured redirect ring; by any other projectile: the coloured strike
            if (deflector instanceof Projectile && !(deflector instanceof MusicDiscEntity)) this.clashRing();
            if (deflector instanceof Player player) {
                // Struck by a player: spinning at least as fast as when thrown
                this.setSpinAmount(Math.max(this.spinAmount, THROW_SPIN));
                this.discSound(me.gv0id.arbalests.sound.ModSounds.COPPER_DISC_STRIKE, STRIKE_VOLUME, 1.0F + this.random.nextFloat() * 0.2F);
                // Settled next tick, once it's clear where the player ends up looking
                this.pendingHitTicks = FLICK_WINDOW;
                this.pendingHitter = player;
                this.hitLook = player.getLookAngle();
                this.lastLook = this.hitLook;
                this.turnSeen = false;
                this.sideSeen = false;
                this.hitPos = this.position().add(0.0, RENDER_HEIGHT, 0.0);
                // A flick sends the disc off to the side: measured against the way from the player to the disc here
                Vec3 toDisc = this.hitPos.subtract(player.getEyePosition());
                this.hitToDisc = toDisc.lengthSqr() > 1.0E-6 ? toDisc.normalize() : this.hitLook;
                this.hitPreviousOwner = previousOwner;
                this.hitWasTracking = wasTracking;
                // (a Cosmic Disc takes the full tech every time)
                this.hitCanReflect = wasTracking && !this.isUnstable() || this.isCosmicDisc();
            }
            else if ((wasTracking || this.isBound()) && deflector instanceof Projectile) {
                // Knocked by a projectile while tracking a flick target: back to its owner, passing through everything
                this.returnAsGhost(previousOwner);
            }
            if (!this.getRecord().isEmpty()) this.getEntityData().set(DEFLECT_CUES, this.getEntityData().get(DEFLECT_CUES) + 1);
        }
    }

    /// Two discs meeting bounce off each other like two equal balls: the parts of their velocities along the line
    /// between them swap, the rest is kept, so neither loses speed overall. Vanilla would instead aim-deflect the one
    /// that was hit (at speed 1, whatever it had) and treat it as a mob hit for the other (which nearly stops it).
    @Override
    protected void onHit(HitResult hitResult) {
        // A cosmic disc, or any whose halo has broken, sets off end crystals and brushes other projectiles off
        if (this.isUnstable() && !this.ghost && hitResult instanceof EntityHitResult cosmicHit) {
            Entity hit = cosmicHit.getEntity();
            if (isCrystal(hit)) {
                if (!this.level().isClientSide()) this.crystalBoom(hit);
                return;
            }
            if (brushedOff(hit)) {
                // The other projectile meets it as it would anything: arrows glance off, charges and fireballs go
                // off, snowballs and eggs break (an egg nudging it a little)
                if (!this.level().isClientSide()) ((me.gv0id.arbalests.mixin.ProjectileInvoker) hit).arbalests$onHit(new EntityHitResult(this));
                return;
            }
        }
        if (hitResult instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof MusicDiscEntity other) {
            if (!this.level().isClientSide() && !this.isTracking() && !other.isTracking()) this.collideWith(other);
            return;
        }
        super.onHit(hitResult);
    }

    /// Game time of this disc's last tick (so a clash can tell whether the other disc has moved yet this tick).
    private long movedAt = -1;
    /// The disc this one last bounced off, and until when it ignores it (while they're still overlapping).
    private @Nullable Entity clashedWith;
    private long clashedUntil;

    @Override
    protected boolean canHitEntity(Entity entity) {
        if (entity == this.clashedWith && this.level().getGameTime() <= this.clashedUntil) return false;
        if (this.ghost || this.isInert()) return false;
        // A chaining disc passes what it already hit
        if (this.isTracking() && this.chain.contains(entity.getId())) return false;
        // A disc tracking a flick target is safe from other discs (and leaves them be)
        if (entity instanceof MusicDiscEntity other && (this.isTracking() || other.isTracking() || other.ghost)) return false;
        return super.canHitEntity(entity);
    }

    private void collideWith(MusicDiscEntity other) {
        // Where both discs are at the moment they come closest during this tick (each moving in a straight line from
        // where it started the tick; the other one may or may not have moved yet): the rings go halfway between them,
        // and the plane through there, square to the line joining them, is what they bounce off
        long now = this.level().getGameTime();
        Vec3 aStart = new Vec3(this.xo, this.yo, this.zo);
        Vec3 aMove = this.getDeltaMovement();
        boolean otherMoved = other.movedAt == now;
        Vec3 bStart = otherMoved ? new Vec3(other.xo, other.yo, other.zo) : other.position();
        Vec3 bMove = otherMoved ? other.position().subtract(bStart) : other.getDeltaMovement();
        Vec3 gap0 = aStart.subtract(bStart);
        Vec3 gapRate = aMove.subtract(bMove);
        double rate = gapRate.lengthSqr();
        double t = rate < 1.0E-9 ? 0.0 : Math.max(0.0, Math.min(1.0, -gap0.dot(gapRate) / rate));
        Vec3 a = aStart.add(aMove.scale(t));
        Vec3 b = bStart.add(bMove.scale(t));
        Vec3 normal = a.subtract(b);
        if (normal.lengthSqr() < 1.0E-6) normal = this.getDeltaMovement().subtract(other.getDeltaMovement()).reverse();
        if (normal.lengthSqr() < 1.0E-6) return;
        normal = normal.normalize();
        Vec3 relative = this.getDeltaMovement().subtract(other.getDeltaMovement());
        double closing = -relative.dot(normal);
        // Already moving apart (a graze, or still touching after the last bounce): leave them be
        if (closing <= 0.0) return;
        Vec3 exchange = normal.scale(closing);
        this.setDeltaMovement(this.getDeltaMovement().add(exchange));
        other.setDeltaMovement(other.getDeltaMovement().subtract(exchange));
        Vec3 meet = a.add(b).scale(0.5);
        // Each disc just off its own side of the plane
        Vec3 at = meet.add(normal.scale(SURFACE_GAP));
        //? if <1.21.2 {
        // This version's arrow tick still moves the disc by its speed after the hit: start that move from the plane
        this.setPos(at.subtract(this.getDeltaMovement()));
        //?} else {
        /*this.setPos(at);
        *///?}
        Vec3 otherAt = meet.subtract(normal.scale(SURFACE_GAP));
        // (if it has yet to move this tick, from where that move ends on the plane)
        if (!otherMoved) otherAt = otherAt.subtract(other.getDeltaMovement());
        other.setPos(otherAt);
        // Not hitting each other again while their (projectile-widened) boxes still overlap
        long until = now + CLASH_IGNORE_TICKS;
        this.clashedWith = other;
        this.clashedUntil = until;
        other.clashedWith = this;
        other.clashedUntil = until;
        this.markMoved();
        other.markMoved();
        this.addFlightTime();
        other.addFlightTime();

        this.deflectSound();
        // One ring per disc in its own colour, both at the middle between them along the line joining them, each
        // nudged toward its own disc (so they don't overlap and fight), bigger the faster they met
        float size = impactSize(closing, CLASH_REFERENCE_SPEED);
        // On the plane they bounced off, lying across the line joining them
        Vec3 middle = meet.add(0.0, RENDER_HEIGHT, 0.0);
        this.shockwave(ModParticles.DISC_TARGET_BOOM, normal, middle.add(normal.scale(CLASH_RING_GAP)), size);
        other.shockwave(ModParticles.DISC_TARGET_BOOM, normal.reverse(), middle.subtract(normal.scale(CLASH_RING_GAP)), size);
        if (!this.getRecord().isEmpty()) this.getEntityData().set(DEFLECT_CUES, this.getEntityData().get(DEFLECT_CUES) + 1);
        if (!other.getRecord().isEmpty()) other.getEntityData().set(DEFLECT_CUES, other.getEntityData().get(DEFLECT_CUES) + 1);
    }

    @Override
    public boolean canBeHitByProjectile() {
        return super.canBeHitByProjectile();
    }

    @Override
    protected void onHitBlock(BlockHitResult blockHitResult) {
        // A curving disc bounces off and keeps curving onto its target (each bounce adding to its run); one heading
        // off with no target ends its curve there, except a cosmic one, which takes a new way from its flicker's look.
        // (Every block hit used to end the curve, which sent a cosmic disc home well before its run was over.)
        if (this.isTracking()) {
            if (this.trackTarget != null) this.trackClosest = Double.MAX_VALUE;
            else if (!(this.isCosmic() && this.lookRetarget())) this.stopTracking();
        }


        if (!interactedWithJukebox && this.level() instanceof ServerLevel
                && this.level().getBlockEntity(blockHitResult.getBlockPos()) instanceof JukeboxBlockEntity jukebox) {
            this.swapWithJukebox(jukebox);
        }

        Vec3 vel = this.getDeltaMovement();
        boolean slow = vel.length() < MIN_BOUNCE_SPEED;
        if (this.returning() && this.getOwner() != null) {
            // On the way back it only glances off blocks, until it starts passing through them; too slow to get
            // clear (stuck in a corner) and it passes through right away
            // After a moment it may clip through instead: when the aimed bounce would leave it pointing further
            // from its owner than it already is (a lower cosine to the owner), it keeps going straight through
            Vec3 bounced = this.bounced(blockHitResult, vel, RETURN_BOUNCE, this.getOwner());
            if (this.returnTimer >= RETURN_SOLID_TICKS
                    && this.alignment(vel, blockHitResult.getLocation()) >= this.alignment(bounced, blockHitResult.getLocation())) {
                this.clipThrough();
            } else {
                this.bounceOff(blockHitResult, vel, RETURN_BOUNCE, this.getOwner());
                if (slow) this.passing = true;
            }
        } else if (BOOMERANG && this.getOwner() != null) {
            // A thrown disc bounces with no limit on the count: it heads back when its flight time runs out, and each
            // bounce adds a little of it (up to the cap). One that has slowed down too much (rattling in a corner,
            // sliding along the ground) heads back now.
            this.bounceOff(blockHitResult, vel, BOUNCE_STRENGHT);
            if (slow) {
                this.countDown = 0;
            } else {
                this.addFlightTime();
            }
        } else if (vel.lengthSqr() > 0.5 && dealtDamage > 0) {
            this.bounceOff(blockHitResult, vel, BOUNCE_STRENGHT);
            this.addFlightTime();
            dealtDamage--;
        } else {
            // A dropped disc that is too slow, or out of bounces: comes to rest like an arrow
            dealtDamage = 0;
            super.onHitBlock(blockHitResult);
        }
    }

    /// Bounces off the face it hit. Vanilla's arrow hit isn't run (it moves the disc back, stops it and sticks it in
    /// the block): the block still gets its hit, the disc is put just off the face, out of the block, and leaves
    /// with the part of its speed along the face kept (BOUNCE_FRICTION) and the part into the face reversed (scaled by `strength`).
    private void bounceOff(BlockHitResult hit, Vec3 velocity, double strength) {
        this.bounceOff(hit, velocity, strength, null);
    }

    /// Where a disc coming home heads for: its owner's shoulder height, a little under their eyes.
    private static Vec3 returnSpot(Entity owner) {
        return owner.getEyePosition().subtract(0.0, owner.getBbHeight() * RETURN_BELOW_EYES, 0.0);
    }

    /// How far under the eyes a disc comes home (of its owner's height: about 0.36 blocks for a player).
    private static final double RETURN_BELOW_EYES = 0.2;

    /// The cosine between a direction and the line from a point to the owner's eyes: 1 straight at them, -1 away.
    private double alignment(Vec3 direction, Vec3 from) {
        Entity owner = this.getOwner();
        if (owner == null || direction.lengthSqr() < 1.0E-8) return -1.0;
        Vec3 toOwner = owner.getEyePosition().subtract(from);
        if (toOwner.lengthSqr() < 1.0E-8) return 1.0;
        return direction.dot(toOwner) / Math.sqrt(direction.lengthSqr() * toOwner.lengthSqr());
    }

    /// Keeps flying as it was, through the block it hit, until it is out of the blocks again.
    private void clipThrough() {
        this.clipTicks = CLIP_TICKS;
        this.setNoPhysics(true);
        this.setInGround(false);
        this.markMoved();
    }

    /// As above, and with a target, the bounce is steered toward it (RETURN_AIM of the way), keeping its speed and
    /// never back into the face it hit.
    private void bounceOff(BlockHitResult hit, Vec3 velocity, double strength, @Nullable Entity aimAt) {
        net.minecraft.world.level.block.state.BlockState state = this.level().getBlockState(hit.getBlockPos());
        state.onProjectileHit(this.level(), state, hit, this);
        Vec3 face = Compat.unitVec(hit.getDirection());
        Vec3 bounced = this.bounced(hit, velocity, strength, aimAt);
        Vec3 contact = hit.getLocation().add(face.scale(SURFACE_GAP));
        //? if <1.21.2 {
        // This version's arrow tick still moves the disc by its speed after the hit: start that move from the contact
        this.setPos(contact.subtract(bounced));
        //?} else {
        /*this.setPos(contact);
        *///?}
        this.setDeltaMovement(bounced);
        this.setInGround(false);
        this.markMoved();
        this.impactSound(me.gv0id.arbalests.sound.ModSounds.COPPER_DISC_BOUNCE, 0.8F, 1.0F + this.random.nextFloat() * 0.3F);
        // Flat on the face it hit, just off it
        this.shockwave(ModParticles.DISC_WALL_BOOM, face, hit.getLocation().add(face.scale(0.02)),
                impactSize(Math.abs(velocity.dot(face)), WALL_REFERENCE_SPEED));
    }

    /// The strike animation in the disc's colour, for a clash with another projectile (sent from the server).
    public void clashRing() {
        this.strikeEffect(ModParticles.DISC_CLASH_BOOM);
    }

    /// The ring for setting off toward a target or turning back: the player-strike sonic boom, right away, a little
    /// behind the disc, facing its new way.
    private void lockRing(net.minecraft.core.particles.ParticleType<me.gv0id.arbalests.particle.AngularColoredParticleEffect> type, float size) {
        Vec3 d = this.getDeltaMovement();
        Vec3 behind = d.lengthSqr() < 1.0E-6 ? Vec3.ZERO : d.normalize().scale(-LOCK_RING_BEHIND);
        this.shockwave(type, d, this.position().add(0.0, RENDER_HEIGHT, 0.0).add(behind), size);
    }

    /// The strike animation, a little ahead of the disc along the way it now flies.
    private void strikeEffect(net.minecraft.core.particles.ParticleType<me.gv0id.arbalests.particle.AngularColoredParticleEffect> type) {
        Vec3 d = this.getDeltaMovement();
        Vec3 ahead = d.lengthSqr() < 1.0E-6 ? Vec3.ZERO : d.normalize().scale(STRIKE_EFFECT_AHEAD);
        this.shockwave(type, d, this.position().add(0.0, RENDER_HEIGHT, 0.0).add(ahead));
    }

    /// A shockwave ring at the disc, facing the way it now flies (sent from the server).
    private void shockwave(net.minecraft.core.particles.ParticleType<me.gv0id.arbalests.particle.AngularColoredParticleEffect> type) {
        this.shockwave(type, this.getDeltaMovement(), this.position().add(0.0, RENDER_HEIGHT, 0.0));
    }

    /// A small ring flat on the water where the disc broke through its surface.
    private void surfaceRing() {
        BlockPos pos = this.blockPosition();
        for (int i = 0; i < 3 && !this.level().getFluidState(pos.above()).isEmpty(); i++) pos = pos.above();
        net.minecraft.world.level.material.FluidState fluid = this.level().getFluidState(pos);
        if (!fluid.is(net.minecraft.tags.FluidTags.WATER) || !this.level().getFluidState(pos.above()).isEmpty()) return;
        double surface = pos.getY() + fluid.getHeight(this.level(), pos);
        this.waterRing(surface, waterImpactSize(Math.abs(this.getDeltaMovement().y)));
    }

    /// A ring lying flat on the water: one just above the surface, seen from above, and one just under it, seen from
    /// underwater (the water surface hides each from the other side).
    private void waterRing(double surface, float size) {
        Vec3 up = new Vec3(0.0, 1.0, 0.0);
        this.shockwave(ModParticles.DISC_WATER_BOOM, up, new Vec3(this.getX(), surface + 0.01, this.getZ()), size);
        this.shockwave(ModParticles.DISC_WATER_BOOM, up, new Vec3(this.getX(), surface - 0.01, this.getZ()), size);
    }

    /// A ring's size for an impact: 1 at the reference speed, in proportion to it, within 0.4 and 3.
    /// Water rings grow gently with speed: 0.75 times base, plus 0.35 for every WATER_REFERENCE_SPEED down, between
    /// 0.6 and 1.6 times base.
    private static float waterImpactSize(double speed) {
        return (float) Math.max(0.6, Math.min(1.6, 0.75 + 0.35 * speed / WATER_REFERENCE_SPEED));
    }

    private static float impactSize(double speed, double reference) {
        return (float) Math.max(0.4, Math.min(3.0, speed / reference));
    }

    /// Rings in the water's colour while it flies fast underwater, every WAKE_INTERVAL ticks, bigger the faster.
    private void wakeRings() {
        double speed = this.getDeltaMovement().length();
        if (speed < WAKE_MIN_SPEED || this.tickCount % WAKE_INTERVAL != 0) return;
        Vec3 at = this.position().add(0.0, RENDER_HEIGHT, 0.0);
        float size = (float) Math.min(WAKE_MAX_SIZE, WAKE_SIZE * speed / WAKE_MIN_SPEED);
        // Only fully underwater: the whole ring (its quad reaches 6 x 0.03 x size from the middle) below the surface
        if (this.waterDepth(at) < 6.0 * 0.03 * size) return;
        this.shockwave(ModParticles.DISC_WAKE_BOOM, this.getDeltaMovement(), at, size);
    }

    /// How deep a point is under the water's surface above it (0 if it isn't in water).
    private double waterDepth(Vec3 at) {
        BlockPos pos = BlockPos.containing(at);
        if (!this.level().getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER)) return 0.0;
        BlockPos top = pos;
        for (int i = 0; i < 8 && this.level().getFluidState(top.above()).is(net.minecraft.tags.FluidTags.WATER); i++) top = top.above();
        double surface = top.getY() + this.level().getFluidState(top).getHeight(this.level(), top);
        return surface - at.y;
    }

    /// A shockwave ring at a point, its face toward the given direction.
    private void shockwave(net.minecraft.core.particles.ParticleType<me.gv0id.arbalests.particle.AngularColoredParticleEffect> type, Vec3 facing, Vec3 at) {
        this.shockwave(type, facing, at, 0.0F);
    }

    /// As above; size is passed to rings that are sized by their spawner (0 for none).
    private void shockwave(net.minecraft.core.particles.ParticleType<me.gv0id.arbalests.particle.AngularColoredParticleEffect> type, Vec3 facing, Vec3 at, float size) {
        // White for impacts (struck by a player, hitting a block), otherwise the colour of the disc it carries
        int colour = type == ModParticles.DISC_BOOM || type == ModParticles.DISC_STRIKE_RING || type == ModParticles.DISC_LOCK_RING || type == ModParticles.DISC_WALL_BOOM ? 0xFFFFFF : this.music().getAccentColor();
        this.shockwave(type, facing, at, size, colour);
    }

    private void shockwave(net.minecraft.core.particles.ParticleType<me.gv0id.arbalests.particle.AngularColoredParticleEffect> type, Vec3 facing, Vec3 at, float size, int colour) {
        float base = baseScale(type);
        if (this.theme == THEME_NONE || base <= 0.0F) {
            this.sendShockwave(type, facing, at, size, colour);
            return;
        }
        // Themed: the same effect in the rainbow (cycling rings) or the cosmic style, about the same size
        boolean water = type == ModParticles.DISC_WATER_BOOM || type == ModParticles.DISC_WAKE_BOOM;
        float ringSize = (size > 0.0F ? size : 1.0F) * base / THEMED_RING_SCALE;
        float hue = this.random.nextFloat();
        // (a rainbow water ring keeps the water's look under it; a cosmic one replaces it)
        if (water && this.theme == THEME_RAINBOW) this.sendShockwave(type, facing, at, size, colour);
        if (this.theme == THEME_RAINBOW) {
            int rainbow = java.awt.Color.HSBtoRGB(hue, 0.7F, 1.0F) & 0xFFFFFF;
            if (type == ModParticles.DISC_BOOM) this.sendShockwave(type, facing, at, size, rainbow);
            else this.sendShockwave(ModParticles.DISC_RAINBOW_RING, facing, at, water ? ringSize * 0.6F : ringSize, rainbow);
        } else {
            this.cueShake();
            if (type == ModParticles.DISC_BOOM) {
                this.sendShockwave(ModParticles.COSMIC_STRIKE, facing, at, size, 0xFFFFFF);
            } else {
                this.sendShockwave(ModParticles.COSMIC_RING, facing, at, ringSize,
                        java.awt.Color.HSBtoRGB(hue, 0.35F, 1.0F) & 0xFFFFFF);
            }
        }
    }

    /// The scale of the rings a theme swaps in (the rainbow and cosmic rings).
    private static final float THEMED_RING_SCALE = 0.08F;

    /// The scale of each plain disc effect (as registered for its particle), to size its themed stand-in alike; 0
    /// for effects that are left as they are.
    private static float baseScale(net.minecraft.core.particles.ParticleType<me.gv0id.arbalests.particle.AngularColoredParticleEffect> type) {
        if (type == ModParticles.DISC_BOOM) return 0.07F;
        if (type == ModParticles.DISC_CLASH_BOOM) return 0.09F;
        if (type == ModParticles.DISC_STRIKE_RING) return 0.08F;
        if (type == ModParticles.DISC_LOCK_RING) return 0.025F;
        if (type == ModParticles.DISC_TARGET_BOOM) return 0.05F;
        if (type == ModParticles.DISC_WALL_BOOM) return 0.03F;
        if (type == ModParticles.DISC_WATER_BOOM) return 0.06F;
        if (type == ModParticles.DISC_WAKE_BOOM) return 0.045F;
        return 0.0F;
    }

    private void sendShockwave(net.minecraft.core.particles.ParticleType<me.gv0id.arbalests.particle.AngularColoredParticleEffect> type, Vec3 facing, Vec3 at, float size, int colour) {
        if (!(this.level() instanceof ServerLevel server)) return;
        // A disc's effects slow time round them a touch, a moment (not as it is claimed: that keeps its own time)
        if (this.claimTime(0.0F) < 0.0F) me.gv0id.arbalests.util.TimeDilation.effect(server, at);
        Vec3 d = facing;
        if (d.lengthSqr() < 1.0E-6) return;
        d = d.normalize();
        // The ring's face points along (-sin p sin y, cos p, -sin p cos y) for pitch p and yaw y, in degrees
        float pitch = (float) Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, d.y))));
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, -d.z));
        // Nudged a random hair along its facing, so two rings in the same place never sit at exactly the same depth
        at = at.add(d.scale(DEPTH_JITTER_MIN + this.random.nextDouble() * (DEPTH_JITTER_MAX - DEPTH_JITTER_MIN)));
        // Shaken off where it should be: a little for a rainbow disc, more the closer the halo is to breaking; never
        // for cosmic effects
        boolean cosmic = this.theme == THEME_COSMIC || type == ModParticles.COSMIC_STRIKE || type == ModParticles.COSMIC_ANGULAR_BOOM
                || type == ModParticles.COSMIC_RING || type == ModParticles.COSMIC_RESTING_RING;
        if (!cosmic) {
            float f = this.instabilityFraction();
            double shake = this.theme == THEME_RAINBOW ? RAINBOW_EFFECT_SHAKE : f * f * UNSTABLE_EFFECT_SHAKE;
            if (shake > 0.0) at = at.add((this.random.nextDouble() - 0.5) * 2.0 * shake,
                    (this.random.nextDouble() - 0.5) * 2.0 * shake, (this.random.nextDouble() - 0.5) * 2.0 * shake);
        }
        if (this.isRevengeful()) colour = REVENGE_DARK;
        // Strike animations turn a random way within their plane each time
        float roll = type == ModParticles.DISC_BOOM || type == ModParticles.COSMIC_STRIKE ? this.random.nextFloat() * Mth.TWO_PI : 0.0F;
        var effect = me.gv0id.arbalests.particle.AngularColoredParticleEffect.create(type,
                ((colour >> 16) & 0xFF) / 255F, ((colour >> 8) & 0xFF) / 255F, (colour & 0xFF) / 255F, roll, yaw, pitch, size, this.effectShake, this.effectSlow);
        // Cosmic effects show as far as the disc does
        if (this.theme == THEME_COSMIC || type == ModParticles.COSMIC_STRIKE || type == ModParticles.COSMIC_ANGULAR_BOOM) {
            Compat.sendFar(server, effect, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        } else {
            server.sendParticles(effect, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
    }

    /// How far (blocks, at most, along each axis) a rainbow disc's effects and a nearly broken disc's are shaken off.
    private static final double RAINBOW_EFFECT_SHAKE = 0.1;
    private static final double UNSTABLE_EFFECT_SHAKE = 0.35;

    /// The velocity after bouncing off the hit face; with a target, steered toward it.
    private Vec3 bounced(BlockHitResult hit, Vec3 velocity, double strength, @Nullable Entity aimAt) {
        Vec3 face = Compat.unitVec(hit.getDirection());
        Vec3 into = face.scale(velocity.dot(face));
        Vec3 along = velocity.subtract(into);
        Vec3 bounced = along.scale(BOUNCE_FRICTION).subtract(into.scale(strength));
        if (aimAt != null && bounced.lengthSqr() > 1.0E-6) {
            Vec3 toTarget = aimAt.getEyePosition().subtract(hit.getLocation());
            if (toTarget.lengthSqr() > 1.0E-6) {
                double speed = bounced.length();
                Vec3 steered = bounced.normalize().scale(1.0 - RETURN_AIM).add(toTarget.normalize().scale(RETURN_AIM));
                // Out of the face, at least a little
                double out = steered.dot(face);
                if (out < 0.1) steered = steered.add(face.scale(0.1 - out));
                bounced = steered.normalize().scale(speed);
            }
        }
        return bounced;
    }

    /// Skips off the water's surface like a flat stone when it comes in shallow and fast: put back on the surface,
    /// bounced up. Returns whether it skipped.
    private boolean skipOnWater() {
        // Curving onto something underwater: it breaks through the surface instead
        if (this.trackTarget != null && this.trackTarget.isInWater()) return false;
        Vec3 velocity = this.getDeltaMovement();
        double horizontal = velocity.horizontalDistance();
        if (velocity.y >= 0.0 || horizontal < 1.0E-4 || -velocity.y > horizontal * SKIP_MAX_SLOPE) return false;
        // The flatter it comes in, the slower it can be and still skip
        double steepness = Math.min(1.0, -velocity.y / (horizontal * SKIP_MAX_SLOPE));
        // Spin helps it skip: it counts as faster the more it spins (and slower with little spin)
        double grip = SKIP_SPIN_BASE + SKIP_SPIN_GAIN * this.spinPower();
        if (horizontal * grip < SKIP_MIN_SPEED_FLAT + (SKIP_MIN_SPEED_STEEP - SKIP_MIN_SPEED_FLAT) * steepness) return false;
        BlockPos pos = this.blockPosition();
        net.minecraft.world.level.material.FluidState fluid = this.level().getFluidState(pos);
        if (!fluid.is(net.minecraft.tags.FluidTags.WATER)) {
            pos = pos.below();
            fluid = this.level().getFluidState(pos);
            if (!fluid.is(net.minecraft.tags.FluidTags.WATER)) return false;
        }
        // Only off the top of the water, not deeper down
        if (!this.level().getFluidState(pos.above()).isEmpty()) return false;
        double surface = pos.getY() + fluid.getHeight(this.level(), pos);
        // Back to where this tick's move crossed the surface (not where it ended up, under it)
        double x = this.getX(), z = this.getZ();
        if (this.yo > surface && this.yo > this.getY()) {
            double t = Math.max(0.0, Math.min(1.0, (this.yo - surface) / (this.yo - this.getY())));
            x = Mth.lerp(t, this.xo, this.getX());
            z = Mth.lerp(t, this.zo, this.getZ());
        }
        this.setPos(x, surface + SURFACE_GAP, z);
        // The flatter it comes in, the flatter it leaves: a shallow skim bounces up only a little, a steep one almost
        // as steeply as it came
        double rebound = SKIP_FLAT_REBOUND + (1.0 - SKIP_FLAT_REBOUND) * steepness;
        this.setDeltaMovement(velocity.x * SKIP_FRICTION, -velocity.y * BOUNCE_STRENGHT * rebound, velocity.z * SKIP_FRICTION);
        this.markMoved();
        this.discSound(SoundEvents.GENERIC_SPLASH, 0.3F, 1.6F + this.random.nextFloat() * 0.2F);
        this.discSound(me.gv0id.arbalests.sound.ModSounds.COPPER_DISC_WATER_BOUNCE, 0.8F, 1.0F + this.random.nextFloat() * 0.2F);
        // A ring lying flat on the water where it skipped
        this.waterRing(surface, waterImpactSize(-velocity.y));
        // Water thrown up from where it skipped, more the harder it hit
        if (this.level() instanceof ServerLevel serverLevel) {
            int drops = SKIP_SPLASH_DROPS + (int) (SKIP_SPLASH_DROPS * Math.min(3.0, -velocity.y / WATER_REFERENCE_SPEED + horizontal));
            serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.SPLASH, this.getX(), surface + 0.05, this.getZ(),
                    drops, 0.25, 0.05, 0.25, 0.1);
            serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.FISHING, this.getX(), surface + 0.05, this.getZ(),
                    drops / 3, 0.15, 0.0, 0.15, 0.05);
        }
        // Skipping on water keeps it going longer than a bounce off a block
        this.addFlightTime(SKIP_TIME);
        this.flightTicks = Math.max(0, this.flightTicks - SKIP_TIME);
        this.setSpinAmount(this.spinAmount * SPIN_KEEP_SKIP);
        return true;
    }

    /// Hitting a jukebox swaps records with it: the jukebox's record (if any) comes out onto the disc, and the
    /// first record the disc carries (if any) goes in and plays. Once per throw. The jukebox handles its own state
    /// and song; the disc's item, as shown and as picked back up, gets the new records.
    private void swapWithJukebox(JukeboxBlockEntity jukebox) {
        ItemStack stack = this.getStack();
        ChargedProjectiles carried = stack.get(DataComponents.CHARGED_PROJECTILES);
        ArrayList<ItemStack> records = new ArrayList<>(carried == null ? java.util.List.of() : me.gv0id.arbalests.util.Compat.items(carried));
        ItemStack old = jukebox.getTheItem().copy();
        if (old.isEmpty() && records.isEmpty()) return;
        if (!old.isEmpty()) jukebox.splitTheItem(1);
        if (!records.isEmpty()) jukebox.setTheItem(records.removeFirst());
        if (!old.isEmpty()) records.add(old);
        ItemStack updated = stack.copy();
        updated.set(DataComponents.CHARGED_PROJECTILES, Compat.chargedProjectiles(records));
        this.setHeldItemStack(updated);
        this.setPickupItemStack(updated.copy());
        this.interactedWithJukebox = true;
    }

    /// The music disc this disc carries (empty if none).
    /// Whether it lies on or is stuck in a block.
    public boolean atRest() {
        return this.inGroundTime > 0;
    }

    public ItemStack getRecord() {
        if (this.isBound()) return ItemStack.EMPTY;
        ChargedProjectiles records = this.getStack().get(DataComponents.CHARGED_PROJECTILES);
        if (records == null) return ItemStack.EMPTY;
        java.util.List<ItemStack> items = me.gv0id.arbalests.util.Compat.items(records);
        return items.isEmpty() ? ItemStack.EMPTY : items.getFirst();
    }

    /// The sound of a deflection: the disc knocked away by anything, or knocking another projectile away.
    public void deflectSound() {
        this.discSound(me.gv0id.arbalests.sound.ModSounds.COPPER_DISC_DEFLECT, 1.0F, 0.9F + this.random.nextFloat() * 0.2F);
    }

    /// Hitting a mob: the heavy plate is loud, so it plays quieter.
    private static final float HIT_VOLUME = 0.4F;
    /// The mining strike under the turn-back sound and a player's deflection: kept low.
    private static final float STRIKE_VOLUME = 0.3F;

    /// Plays a sound of the disc for everyone around, from the disc.
    private void discSound(net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        if (this.level().isClientSide()) return;
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), sound, this.getSoundSource(), volume, pitch);
    }

    /// Plays a sound of the disc that its owner always hears, however far away: for them it plays where they are;
    /// everyone else hears it from the disc.
    private void ownerAlwaysHears(net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        if (this.level().isClientSide()) return;
        net.minecraft.world.entity.player.Player except = this.getOwner() instanceof ServerPlayer owner ? owner : null;
        this.level().playSound(except, this.getX(), this.getY(), this.getZ(), sound, this.getSoundSource(), volume, pitch);
        if (except instanceof ServerPlayer owner && owner.level() == this.level()) {
            Vec3 ear = owner.getEyePosition();
            owner.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(
                    net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), this.getSoundSource(),
                    ear.x, ear.y, ear.z, volume, pitch, this.random.nextLong()));
        }
    }

    /// The sound of a bounce or hit: the given sound, and with a record, the note its song is on (played on the
    /// clients).
    private void impactSound(net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        if (this.level().isClientSide()) return;
        if (!this.getRecord().isEmpty()) this.getEntityData().set(SONG_CUES, this.getEntityData().get(SONG_CUES) + 1);
        this.discSound(sound, volume, pitch);
    }

    @Override
    public void onClientRemoval() {
        super.onClientRemoval();
        SONG_FORGET.accept(this);
        QUAKE_FORGET.accept(this);
    }

    /// Sends the changed speed to clients right away.
    private void markMoved() {
        //? if >=1.21.11 {
        /*this.needsSync = true;
        *///?} else {
        this.hasImpulse = true;
        //?}
    }

    /// Flight time each bounce (off a block or water) adds, and the most flight time it can have left.
    private static final float BOUNCE_TIME = 6;
    private static final float MAX_COUNTDOWN = 30;
    /// Flight time a skip on water adds; it also pushes back the MAX_FLIGHT_TICKS limit by as much.
    private static final int SKIP_TIME = 15;
    /// Water drops thrown up by a gentle skip (a hard one throws up to four times as many).
    private static final int SKIP_SPLASH_DROPS = 6;
    /// Longest the disc flies out before it returns, however much it bounces.
    private static final int MAX_FLIGHT_TICKS = 100;
    /// On the way back it bounces off blocks for this long, then passes through them.
    private static final int RETURN_SOLID_TICKS = 20;
    /// How hard it bounces off blocks on the way back.
    private static final double RETURN_BOUNCE = 1.0;
    /// How much of the way a bounce on the way back is turned toward the owner.
    private static final double RETURN_AIM = 0.6;
    /// How long a clip lasts at least; it goes on while the disc is still inside blocks.
    private static final int CLIP_TICKS = 2;

    private int flightTicks;
    /// Entities already hit on the way back, so each is hit once.
    private final java.util.Set<Integer> returnHits = new java.util.HashSet<>();

    private void addFlightTime() {
        this.addFlightTime(BOUNCE_TIME);
    }

    private void addFlightTime(float ticks) {
        if (!this.returning()) {
            this.countDown = Math.min(this.countDown + ticks, MAX_COUNTDOWN);
        }
        // A curving disc's run is extended the same way, in proportion (its time left up to half again its length)
        if (this.isTracking()) {
            int max = this.trackMaxTicks();
            int extend = Math.round(ticks * max / (LIFE_CYCLE * 2));
            this.trackTicks = Math.max(this.trackTicks - extend, -max / 2);
        }
    }

    /// Hit on the way back: damage and knockback, without turning the disc from its way home.
    private void returnHit(Entity entity) {
        if (entity == this.getOwner() || !this.returnHits.add(entity.getId())) return;
        Entity owner = this.getOwner();
        DamageSource damageSource = this.damageSources().trident(entity, owner == null ? this : owner);
        float damage = this.pDmg;
        if (this.level() instanceof ServerLevel serverWorld) {
            damage = EnchantmentHelper.modifyDamage(serverWorld, Objects.requireNonNull(this.getWeaponItem()), entity, damageSource, damage);
        }
        if (this.strike(entity, damageSource, damage) && entity instanceof LivingEntity livingEntity) {
            this.doKnockback(livingEntity, damageSource);
            this.doPostHurtEffects(livingEntity);
        }
        this.impactSound(me.gv0id.arbalests.sound.ModSounds.COPPER_DISC_HIT, HIT_VOLUME, 1.1F);
    }

    /// How far off a surface a bounce puts the disc.
    private static final double SURFACE_GAP = 0.05;
    /// Speed kept along a block's face when bouncing off it.
    private static final double BOUNCE_FRICTION = 1.0;
    /// Steepest dive (down per horizontal) that still skips off water.
    private static final double SKIP_MAX_SLOPE = 1.2;
    /// Share of its vertical speed a skip off water gives back at the flattest angle (all of it at the steepest).
    private static final double SKIP_FLAT_REBOUND = 0.3;
    /// Horizontal speed kept by each skip off water.
    private static final double SKIP_FRICTION = 0.98;
    /// Speed kept each tick underwater (arrows keep 0.6).
    private static final float WATER_INERTIA = 0.9F;
    /// Underwater wake rings: from this speed (blocks per tick), every this many ticks.
    private static final double WAKE_MIN_SPEED = 0.6;
    /// How far ahead of the disc (blocks) the strike animation appears.
    private static final double STRIKE_EFFECT_AHEAD = 0.4;
    /// How far behind the disc the ring for setting off toward a target appears.
    private static final double LOCK_RING_BEHIND = 0.2;
    /// Size of the turning-back ring, and of the rings for redirecting toward a target, against their full size.
    private static final float RETURN_RING_SIZE = 0.8F;
    /// The cosmic boom a spent cosmic disc turns back with.
    private static final float SPENT_RETURN_RING_SIZE = 1.6F;
    private static final float REDIRECT_RING_SIZE = 0.65F;
    /// Impact speeds (blocks per tick) at which the rings have their base size: two discs closing on each other,
    /// into a block's face, and down onto water.
    private static final double CLASH_REFERENCE_SPEED = 2.0;
    /// A cosmic disc's margin for projectiles, every way.
    public static final double COSMIC_PROJECTILE_HIT_MARGIN = 2.0;
    /// How much bigger (blocks, each side) a disc and another projectile count as when one hits the other: across, and
    /// (more) up and down.
    public static final double PROJECTILE_HIT_MARGIN = 0.6;
    public static final double PROJECTILE_HIT_MARGIN_TALL = 0.9;
    /// Speed (blocks per tick) a disc leaves at when another projectile knocks it.
    private static final double PROJECTILE_DEFLECT_SPEED = 1.3;
    /// How far each disc's clash ring sits from the middle, toward its own disc.
    private static final double CLASH_RING_GAP = 0.0001;
    /// Range of the random nudge (blocks) along a ring's facing, against z-fighting.
    private static final double DEPTH_JITTER_MIN = 1.0E-7;
    private static final double DEPTH_JITTER_MAX = 1.0E-4;
    /// Ticks two discs that bounced off each other ignore each other for.
    private static final int CLASH_IGNORE_TICKS = 3;
    private static final double WALL_REFERENCE_SPEED = 1.0;
    private static final double WATER_REFERENCE_SPEED = 0.6;
    private static final int WAKE_INTERVAL = 6;
    /// A wake ring's size at the slowest speed that makes one, and the biggest it gets.
    private static final double WAKE_SIZE = 0.6;
    private static final double WAKE_MAX_SIZE = 1.5;
    /// Slowest horizontal speed (blocks per tick) that still skips: coming in flat, and at the steepest angle.
    private static final double SKIP_MIN_SPEED_FLAT = 0.1;
    private static final double SKIP_MIN_SPEED_STEEP = 0.35;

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
        boolean cosmic = this.isCosmic();
        // Curving (the tech) chains on to the next; any rainbow disc hits harder
        boolean special = this.isTracking();
        boolean rainbow = special || this.theme == THEME_RAINBOW;
        // (sent at it by its owner's compass: it blows up a little on getting there)
        boolean arrived = this.sentOut && entity == this.trackTarget;
        this.endTracking(false);
        if (arrived) this.compassBlast(entity.getBoundingBox().getCenter());
        if (this.returning()) {
            this.returnHit(entity);
            return;
        }
        if (entity.equals(lastAffected))
            return;
        // Broken: it knocks a raised shield out of its holder's hands, and stops there
        if (!cosmic && this.isUnstable() && entity instanceof LivingEntity living && Compat.breakShield(living)) {
            this.lastAffected = entity;
            this.setDeltaMovement(Vec3.ZERO);
            this.deflectSound();
            return;
        }

        countDown = LIFE_CYCLE;
        Entity lastTarget = lastAffected;
        lastAffected = entity;
        float f = this.isCosmicDisc() ? COSMIC_DISC_HIT_DAMAGE : pDmg;
        Entity owner = this.getOwner();
        DamageSource damageSource = this.damageSources().trident(entity, (owner == null ? this : owner));
        if (this.level() instanceof ServerLevel serverWorld) {
            f = EnchantmentHelper.modifyDamage(serverWorld, Objects.requireNonNull(this.getWeaponItem()), entity, damageSource, f);
        }

        if (this.isRevengeful()) f *= this.revengeWeak() ? REVENGE_WEAK_DAMAGE : COSMIC_DISC_DAMAGE;
        if (cosmic) {
            this.cueShake();
            // Cosmic: hits harder, and through a raised shield, knocking it down (at a fifth of the damage)
            f *= COSMIC_DAMAGE;
            if (entity instanceof LivingEntity living && Compat.breakShield(living)) f *= COSMIC_SHIELD_DAMAGE;
        } else if (rainbow) {
            f *= SPECIAL_DAMAGE;
        }

        this.dealtDamage--;
        boolean jam = this.huntsGliders() && this.isGlider(entity);
        if (jam) {
            // An elytra flier is not hurt: their elytra is jammed (no rockets, slower) until they land and a while after
            ((Player) entity).addEffect(new net.minecraft.world.effect.MobEffectInstance(me.gv0id.arbalests.effect.ModEffects.ELYTRA_JAMMED,
                    net.minecraft.world.effect.MobEffectInstance.INFINITE_DURATION, 0, false, true, true));
            this.cosmicStrike();
            this.discSound(me.gv0id.arbalests.sound.ModSounds.COPPER_DISC_SHATTER_CHIME, 1.0F, 0.6F);
        } else if (this.strike(entity, damageSource, f)) {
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


        // Chaining: a rainbow disc goes on into up to RAINBOW_CHAIN enemies, a cosmic one through every one it can
        // reach until it runs out of time or of enemies
        if (special || cosmic) {
            this.chain.add(entity.getId());
            Entity next = cosmic || this.chain.size() < RAINBOW_CHAIN ? this.nextChainTarget() : null;
            if (next != null) {
                if (!cosmic) {
                    // A rainbow disc turns off what it hit toward the next
                    Vec3 to = next.getBoundingBox().getCenter().subtract(this.position().add(0.0, RENDER_HEIGHT, 0.0));
                    this.setDeltaMovement(to.normalize().scale(Math.max(this.getDeltaMovement().length(), TRACK_MIN_SPEED)));
                    this.lockRing(ModParticles.DISC_STRIKE_RING, REDIRECT_RING_SIZE);
                    this.markMoved();
                }
                // (a cosmic disc pierces on, curving to the next)
                this.trackTarget = next;
                this.overshootTurns = 0;
                this.trackHeading = null;
                this.trackClosest = Double.MAX_VALUE;
                if (cosmic) this.getEntityData().set(COSMIC, true);
                this.impactSound(me.gv0id.arbalests.sound.ModSounds.COPPER_DISC_HIT, HIT_VOLUME, 1.0F);
                return;
            }
            // Out of targets before its last: it picks a new way from where its flicker looks (a rainbow disc once)
            if ((cosmic || this.chain.size() < RAINBOW_CHAIN) && this.lookRetarget()) {
                if (cosmic) this.getEntityData().set(COSMIC, true);
                this.impactSound(me.gv0id.arbalests.sound.ModSounds.COPPER_DISC_HIT, HIT_VOLUME, 1.0F);
                return;
            }
            if (cosmic) {
                // Nothing in reach to go on to: it keeps flying the way it goes, still cosmic, until its run runs out
                Vec3 way = this.getDeltaMovement();
                this.trackHeading = way.lengthSqr() > 1.0E-6 ? way.normalize() : null;
                if (this.trackHeading != null) {
                    this.getEntityData().set(COSMIC, true);
                } else {
                    this.spend();
                }
                this.impactSound(me.gv0id.arbalests.sound.ModSounds.COPPER_DISC_HIT, HIT_VOLUME, 1.0F);
                return;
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
            if (target != null) this.lockRing(ModParticles.DISC_STRIKE_RING, REDIRECT_RING_SIZE);
            this.impactSound(me.gv0id.arbalests.sound.ModSounds.COPPER_DISC_HIT, HIT_VOLUME, 1.0F);
        }
        else {
            countDown = 0;
        }

    }

    protected Entity targetNearest(Entity owner, Entity imune, Entity lastTarget){
        // A Revengeful Disc goes for the one it was taken from before anything else
        Entity revenge = this.revengeTarget();
        if (revenge != null && revenge != imune) return revenge;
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
        // (a one of a kind disc with nowhere to go stays out: see hasRoom)
        if (this.isBound() && !hasRoom(player, this.getPickupItem())) return false;
        if (parryCountDown <= 0 || !BOOMERANG){
            return super.tryPickup(player) || (this.isNoPhysics() || this.returning()) && this.ownedBy(player) && player.getInventory().add(this.getPickupItem());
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

    /// Whether the stack really fits in the player's inventory. (In creative, adding to a full inventory says it
    /// worked and throws the stack away: a one of a kind disc mustn't be taken that way.)
    private static boolean hasRoom(Player player, ItemStack stack) {
        return player.getInventory().getFreeSlot() >= 0 || player.getInventory().getSlotWithRemainingSpace(stack) >= 0;
    }

    /// The disc hitting something, now (its damage source names the one hit as the direct entity, so what is hit
    /// learns which disc it was from here: see EndermanMixin).
    private boolean strike(Entity entity, DamageSource source, float amount) {
        MusicDiscEntity before = STRIKING;
        STRIKING = this;
        try {
            return Compat.hurtOrSimulate(entity, source, amount);
        } finally {
            STRIKING = before;
        }
    }

    /// The disc whose hit is being dealt right now (server thread), if any.
    public static @Nullable MusicDiscEntity STRIKING;

    @Override
    public void playerTouch(Player player) {
        // (vanilla touches what is within a block of the player: a disc lying about is only taken from right by them;
        // one coming back is still caught as it reaches them)
        if (!this.returning() && !player.getBoundingBox().inflate(PICKUP_REACH).intersects(this.getBoundingBox())) return;
        this.touchedBy(player);
    }

    /// How far round a player a disc lying about is picked up (blocks).
    private static final double PICKUP_REACH = 0.3;

    /// A new Cosmic Disc waiting where it was made is easier to aim at for the right click that claims it.
    @Override
    public float getPickRadius() {
        // (floating up off the ground as its owner nears: the reach to it grows to take it in)
        return this.isInert() && this.isCosmicDisc() ? CLAIM_AIM_RADIUS + this.restingFloat() : super.getPickRadius();
    }

    /// How high a waiting Cosmic Disc floats off the ground (blocks): rising as its owner closes in, RESTING_FLOAT
    /// with them right by it.
    public float restingFloat() {
        float near = this.ownerNearness();
        return RESTING_FLOAT * ramp(near);
    }

    private static final float RESTING_FLOAT = 1.6F;
    /// How far up and down it bobs as it floats (blocks), and how long about one bob takes (ticks).
    private static final float BOB = 0.26F;
    private static final float BOB_TIME = 75.0F;

    /// How far off its floating height it is just now, bobbing: never quite the same twice.
    public float bob(float age) {
        float at = age * Mth.TWO_PI / BOB_TIME + this.getId() % 100;
        return BOB * ramp(this.ownerNearness()) * (0.75F * Mth.sin(at + 0.7F * Mth.sin(at * 0.27F)) + 0.25F * Mth.sin(at * 0.43F + 2.0F));
    }

    /// How fast a waiting one turns (radians a tick) with its owner far and right by it, and how long about one of its
    /// cycles takes (ticks): nearly still, then whirling round, then slowing down again.
    private static final float TURN_FAR = 0.02F;
    private static final float TURN_NEAR = 0.12F;
    private static final float TURN_CYCLE = 110.0F;
    private float turned;
    private float turnedAt = -1.0F;

    /// How far round a waiting one has turned (radians): added up as it goes, so it never jumps.
    public float turned(float age) {
        float ticks = this.turnedAt < 0.0F ? 0.0F : Math.max(0.0F, Math.min(5.0F, age - this.turnedAt));
        this.turnedAt = age;
        float at = age * Mth.TWO_PI / TURN_CYCLE + this.getId() % 100;
        // (each cycle longer or shorter than the last, and stronger or weaker)
        float cycle = 0.5F + 0.5F * Mth.sin(at + 1.4F * Mth.sin(at * 0.31F));
        float fast = 0.2F + (1.9F + 0.7F * Mth.sin(at * 0.23F + 1.0F)) * cycle * cycle + 0.15F * Mth.sin(at * 2.3F + 2.0F * Mth.sin(at * 0.37F));
        this.turned = (this.turned + ticks * Math.max(0.05F, fast) * Mth.lerp(this.ownerNearness(), TURN_FAR, TURN_NEAR)) % Mth.TWO_PI;
        return this.turned;
    }

    private static final float CLAIM_AIM_RADIUS = 0.6F;

    /// How far out the cracks in the ground round it run (blocks; as QuakingGround.CRACK_REACH, client only).
    private static final double CRACKS_REACH = 80.0;

    /// A waiting Cosmic Disc draws the quaking ground round it: it is drawn while any of that is in view.
    public net.minecraft.world.phys.AABB cullingBox() {
        // (the ground it draws: the cracks, and its starfield as it is claimed)
        double reach = Math.max(CosmicClaim.SIZE, CRACKS_REACH) + 1.5;
        return this.isInert() && this.isCosmicDisc() ? this.getBoundingBox().inflate(reach, reach, reach) : this.getBoundingBox();
    }

    //? if <1.21.2 {
    /*@Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        return this.isInert() && this.isCosmicDisc() ? this.cullingBox() : super.getBoundingBoxForCulling();
    }
    *///?}

    /// A new Cosmic Disc waiting where it was made can be aimed at (to claim it with a right click).
    @Override
    public boolean isPickable() {
        return this.isInert() && this.isCosmicDisc() || super.isPickable();
    }

    //? if >=26.1 {
    /*@Override
    public net.minecraft.world.InteractionResult interact(Player player, net.minecraft.world.InteractionHand hand, Vec3 location) {
    *///?} else {
    @Override
    public net.minecraft.world.InteractionResult interact(Player player, net.minecraft.world.InteractionHand hand) {
    //?}
        if (!this.isInert() || !this.isCosmicDisc() || this.isShow() || !CosmicDiscs.ownedBy(this.getStack(), player)) {
            return net.minecraft.world.InteractionResult.PASS;
        }
        if (!this.level().isClientSide() && this.claimTime(0.0F) < 0.0F) {
            if (!hasRoom(player, this.getPickupItem())) {
                // No room for it: it throws them back, with its strongest shockwave
                if (this.rejectCooldown <= 0) this.reject(player);
                return net.minecraft.world.InteractionResult.FAIL;
            }
            // Its owner claims it with a right click: it comes down, and to them, through all of CosmicClaim
            this.getEntityData().set(CLAIMED_AT, (int) this.level().getGameTime());
            this.cueBreakShake();
        }
        return net.minecraft.world.InteractionResult.SUCCESS;
    }

    /// Ticks since its owner clicked it to claim it (with partialTick), below 0 if they haven't.
    public float claimTime(float partialTick) {
        int at = this.getEntityData().get(CLAIMED_AT);
        if (at == NOT_CLAIMED) return -1.0F;
        // (a client counts for itself: its clock is never quite the server's, and is put right every second)
        if (this.level().isClientSide()) return Math.max(0.0F, this.claimTicks + partialTick);
        return Math.max(0.0F, (int) this.level().getGameTime() - at + partialTick);
    }

    /// On a client, the ticks since it heard of the claim.
    private int claimTicks = -1;
    /// On the server, the claim's time as of the last tick (some may be skipped where time is slowed).
    private int claimTicked = -1;

    private boolean claimGets(int at, int t) {
        return this.claimTicked < at && t >= at;
    }

    /// What happens when, as it is claimed (see CosmicClaim).
    private void tickClaim(ServerLevel level, int t) {
        if (this.claimGets(CosmicClaim.LAND, t)) {
            // Touching down: a shockwave (the little bounce is the client's)
            this.sendShockwave(ModParticles.COSMIC_RESTING_RING, new Vec3(0.0, 1.0, 0.0), this.position().add(0.0, 0.04, 0.0), RESTING_WAVE_SIZE * 2.5F, 0xFFFFFF);
            this.getEntityData().set(RESTING_WAVES, this.getEntityData().get(RESTING_WAVES) + 1);
            this.endFlashSound(1.0F);
        }
        if (this.claimGets(CosmicClaim.EXPAND, t)) {
            // All of it closed in on it: a band of starfield sweeps out over the ground
            // (for everyone there, however far, its sound with it: see ClaimBoomSound)
            Vec3 middle = this.position().add(0.0, 0.5, 0.0);
            me.gv0id.arbalests.util.CosmicPortal.send(level, ModParticles.COSMIC_SPHERE, middle, -1.0);
        }
        if (!this.isShow() && this.claimGets(CosmicClaim.FLY - 1, t)) {
            // About to come to them: only if they are here (else it goes back to waiting)
            ServerPlayer owner = CosmicDiscs.onlineOwner(level.getServer(), this.getStack());
            if (owner == null || owner.level() != level || owner.isSpectator()) this.getEntityData().set(CLAIMED_AT, NOT_CLAIMED);
        }
        this.claimTicked = t;
    }

    /// Claimed: it floats to its owner, through anything, and into their inventory as it gets to them.
    private void flyToOwner() {
        this.tickCount++;
        this.xo = this.getX();
        this.yo = this.getY();
        this.zo = this.getZ();
        java.util.UUID id = CosmicDiscs.owner(this.getStack());
        Player owner = id == null ? null : this.level().getPlayerByUUID(id);
        if (this.isShow() && !this.level().isClientSide() && (owner == null || !owner.isAlive() || owner.isSpectator()
                || owner.distanceTo(this) > SHOW_FLIES || returnSpot(owner).distanceTo(this.position().add(0.0, RENDER_HEIGHT, 0.0)) < CLAIM_REACHED)) {
            // Only for show: gone, nothing given
            this.discard();
            return;
        }
        if (owner == null) {
            if (!this.level().isClientSide()) this.getEntityData().set(CLAIMED_AT, NOT_CLAIMED);
            return;
        }
        Vec3 to = returnSpot(owner).subtract(this.position().add(0.0, RENDER_HEIGHT, 0.0));
        double distance = to.length();
        if (distance < CLAIM_REACHED) {
            if (this.level().isClientSide()) return;
            ItemStack taken = this.getPickupItem();
            if (this.level().getServer() != null) CosmicDiscs.claim(this.level().getServer(), taken);
            if (hasRoom(owner, taken) && owner.getInventory().add(taken)) {
                owner.take(this, 1);
                this.discard();
            } else {
                // Filled up on the way: it throws them back, and waits
                this.getEntityData().set(CLAIMED_AT, NOT_CLAIMED);
                this.reject(owner);
            }
            return;
        }
        double speed = Math.min(CLAIM_FLY_FASTEST, CLAIM_FLY_SPEED + distance * 0.06);
        Vec3 step = to.scale(Math.min(1.0, speed / distance));
        this.setDeltaMovement(step);
        this.setPos(this.getX() + step.x, this.getY() + step.y, this.getZ() + step.z);
    }

    /// Clicked by its owner with no room for it: its strongest shockwave, throwing them back.
    private void reject(Player player) {
        this.rejectCooldown = 20;
        Vec3 at = this.position().add(0.0, 0.04, 0.0);
        this.sendShockwave(ModParticles.COSMIC_RESTING_RING, new Vec3(0.0, 1.0, 0.0), at, RESTING_WAVE_SIZE * 3.5F, 0xFFFFFF);
        this.getEntityData().set(RESTING_WAVES, this.getEntityData().get(RESTING_WAVES) + 1);
        this.endFlashSound(1.4F);
        Vec3 away = player.position().subtract(this.position()).multiply(1.0, 0.0, 1.0);
        away = away.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : away.normalize();
        player.push(away.x * REJECT_KNOCKBACK, REJECT_LIFT, away.z * REJECT_KNOCKBACK);
        //? if >=26.3 {
        /*player.needsSync = true;
        *///?} else {
        player.hurtMarked = true;
        //?}
    }

    private int rejectCooldown;
    private static final double REJECT_KNOCKBACK = 1.6;
    private static final double REJECT_LIFT = 0.55;
    /// How near its owner a claimed disc floats before it is theirs (blocks), and how fast it floats (blocks a tick).
    private static final double CLAIM_REACHED = 0.8;
    private static final double CLAIM_FLY_SPEED = 0.08;
    private static final double CLAIM_FLY_FASTEST = 0.6;

    private void touchedBy(Player player) {
        if (this.isRevengeful()) {
            // Anyone can take a Revengeful Disc lying about but the one it was taken from
            java.util.UUID previous = CosmicDiscs.previousOwner(this.getStack());
            boolean wasTheirs = player.getUUID().equals(previous);
            if (this.inGroundTime > 0 && !wasTheirs && !this.level().isClientSide() && this.shakeTime <= 0
                    && hasRoom(player, this.getPickupItem()) && player.getInventory().add(this.getPickupItem())) {
                player.take(this, 1);
                this.discard();
                return;
            }
            if (wasTheirs && !this.returning()) return;
        }
        if (this.isCosmicDisc()) {
            // Only its owner takes a Cosmic Disc, whenever it reaches them; back with no room for it, it drops
            if (this.level().isClientSide() || !CosmicDiscs.ownedBy(this.getStack(), player)) return;
            // (one that just dropped out of its owner's inventory waits until they step off it)
            if (this.untilOwnerLeaves) return;
            // (a new one, waiting where it was made, is claimed with a right click: see interact)
            if (this.isInert()) return;
            if (!this.returning() && !this.grounded && this.inGroundTime < 1) return;
            ItemStack taken = this.getPickupItem();
            if (this.level().getServer() != null) CosmicDiscs.claim(this.level().getServer(), taken);
            if (hasRoom(player, taken) && player.getInventory().add(taken)) {
                player.take(this, 1);
                this.discard();
            } else if (this.returning()) {
                this.ground();
            }
            return;
        }
        if (this.ownedBy(player) && this.returning()) {
            // Vanilla only picks up arrows stuck in a block or passing through blocks; a returning disc is caught
            // whenever it reaches its owner, solid or not
            if (!this.level().isClientSide() && this.shakeTime <= 0 && this.tryPickup(player)) {
                player.take(this, 1);
                this.discard();
            }
        } else if (this.ownedBy(player) || this.getOwner() == null) {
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
            this.spin += this.spinStep();
        }
    }

    /// The normal of the disc's face, on the client. It is carried along the flight path: each tick it only loses
    /// the part along the new direction of flight, so the disc stays in the plane of its motion and turns only as
    /// much as the path does. Yaw and pitch, worked out from the velocity, swing wildly when it flies straight up or
    /// down, or bounces back, and the disc and its trail twisted with them.
    private Vec3 discNormal;
    private Vec3 discNormalO;
    /// How much of the way to level the disc turns each tick.
    private static final double LEVELLING = 0.12;

    private void tickDiscNormal() {
        if (this.discNormal == null) {
            this.discNormal = new Vec3(0.0, 1.0, 0.0);
        }
        this.discNormalO = this.discNormal;
        Vec3 velocity = this.getDeltaMovement();
        if (this.inGroundTime < 1 && velocity.lengthSqr() > 1.0E-6) {
            Vec3 direction = velocity.normalize();
            // It tries to fly level, face up, which is what gives it lift: each tick it turns part of the way there
            Vec3 up = this.discNormal.y < 0.0 ? new Vec3(0.0, -1.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
            Vec3 levelled = this.discNormal.scale(1.0 - LEVELLING).add(up.scale(LEVELLING));
            Vec3 normal = levelled.subtract(direction.scale(levelled.dot(direction)));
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
        // Everything the flight depends on, so a disc loaded back (a relog, a chunk reload) carries on as it was
        data.putBoolean("Boomerang", this.BOOMERANG);
        data.putInt("HitsLeft", this.dealtDamage);
        data.putFloat("CountDown", this.countDown);
        data.putInt("ReturnTimer", this.returnTimer);
        data.putInt("FlightTicks", this.flightTicks);
        data.putFloat("Damage", this.pDmg);
        data.putBoolean("JukeboxUsed", this.interactedWithJukebox);
        data.putFloat("Spin", this.spinAmount);
        data.putFloat("Instability", this.getInstability());
        data.putBoolean("FromCrossbow", this.fromCrossbow);
        data.putBoolean("Inert", this.isInert());
        data.putBoolean("Grounded", this.grounded);
        data.putBoolean("GroundedSettled", this.groundedSettled);
        data.putStack("Item", this.getStack());
        if (!this.getStack().isEmpty()) {
            data.putFloat("ItemRotation", this.getRotation());
        }
    }

    private void loadExtra(SaveData data) {
        this.BOOMERANG = data.getBoolean("Boomerang", this.BOOMERANG);
        this.getEntityData().set(INERT, data.getBoolean("Inert", false));
        this.grounded = data.getBoolean("Grounded", false);
        this.groundedSettled = data.getBoolean("GroundedSettled", false);
        this.dealtDamage = data.getInt("HitsLeft", this.dealtDamage);
        this.countDown = data.getFloat("CountDown", this.countDown);
        this.returnTimer = data.getInt("ReturnTimer", this.returnTimer);
        this.flightTicks = data.getInt("FlightTicks", this.flightTicks);
        this.pDmg = data.getFloat("Damage", this.pDmg);
        this.interactedWithJukebox = data.getBoolean("JukeboxUsed", this.interactedWithJukebox);
        this.setSpinAmount(data.getFloat("Spin", this.spinAmount));
        this.getEntityData().set(INSTABILITY, data.getFloat("Instability", 0.0F));
        this.fromCrossbow = data.getBoolean("FromCrossbow", this.fromCrossbow);
        ItemStack itemStack = data.getStack("Item");
        this.setHeldItemStack(itemStack);
        if (!itemStack.isEmpty()) {
            this.setRotation(data.getFloat("ItemRotation", 0.0F));
        }
    }

    @Override
    public void tickDespawn() {
        // A Cosmic Disc never despawns (a new one waits for its owner as long as it takes)
        if (this.isCosmicDisc()) return;
        if (this.pickup != Pickup.ALLOWED) {
            super.tickDespawn();
        }
    }

    @Override
    protected float getWaterInertia() {
        return WATER_INERTIA;
    }

    public int getColor() {
        return 15170646;
    }

    /// The trail only grows while the disc flies: not once it is stuck in the ground or in water.
    @Override
    public float trailWidth() {
        // Once a disc has been cosmic it has no normal trail for the rest of its flight
        if (this.isCosmic()) this.beenCosmic = true;
        else if (this.inGroundTime > 4) this.beenCosmic = false;
        return this.inGroundTime < 1 && !this.isCosmic() && !this.isSpent() && !this.beenCosmic && !this.isCosmicDisc() ? 1.0F : 0.0F;
    }

    /// Slower than this (blocks per tick) a Cosmic Disc draws no trail: lying about, it would trail on the spot.
    private static final double TRAIL_MIN_SPEED = 0.05;

    /// Whether it has been cosmic on this flight (client side, for its trail).
    private boolean beenCosmic;

    @Override
    public float trailWidth(ParticleType<RibbonTrailEffect> type) {
        // The cosmic trail shows underwater too
        if (type == ModParticles.COSMIC_DISC_TRAIL) return this.inGroundTime < 1 && !this.isInert()
                && this.getDeltaMovement().lengthSqr() > TRAIL_MIN_SPEED * TRAIL_MIN_SPEED && (this.isCosmic() || this.isCosmicDisc()) ? 1.0F : 0.0F;
        return this.trailWidth();
    }

    /// The music disc it carries (or none), which sets its trail and colours.
    private CopperDiscItem.Music music() {
        ArrayList<ItemStack> list = new ArrayList<>(me.gv0id.arbalests.util.Compat.items(Objects.requireNonNull(getStack().get(DataComponents.CHARGED_PROJECTILES))));
        return CopperDiscItem.getMusic(list.isEmpty()? null : list.getFirst());
    }

    private void spawnParticles(int amount) {
        if (amount <= 0) return;
        CopperDiscItem.Music music = this.music();
        RibbonTrailEffect.attach(music.getParticleType(), this.isRevengeful() ? REVENGE_DARK : music.getColor(), this, 0.5F, 8);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SONG_CUES, 0);
        builder.define(RETURN_CUES, 0);
        builder.define(DEFLECT_CUES, 0);
        builder.define(ITEM_STACK, getDefaultPickupItem());
        builder.define(ROTATION, 0F);
        builder.define(SPIN, THROW_SPIN);
        builder.define(INSTABILITY, 0.0F);
        builder.define(FLICKER, -1);
        builder.define(FLICK_CUES, 0);
        builder.define(SHAKE_CUES, 0);
        builder.define(COSMIC, false);
        builder.define(SPECIAL, false);
        builder.define(SPENT, false);
        builder.define(CURVING, false);
        builder.define(INERT, false);
        builder.define(COMING_BACK, false);
        builder.define(HOVERING, false);
        builder.define(RESTING_WAVES, 0);
        builder.define(CLAIMED_AT, NOT_CLAIMED);
        builder.define(SHOW, false);
        builder.define(COMING_BACK_COSMIC, false);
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
        if (data.equals(CLAIMED_AT) && this.level().isClientSide()) {
            // (come across already claimed: as far on as it is)
            int at = this.getEntityData().get(CLAIMED_AT);
            this.claimTicks = at == NOT_CLAIMED || this.tickCount > 0 ? -1 : Math.max(-1, (int) this.level().getGameTime() - at);
        }
        if (data.equals(SONG_CUES) && this.level().isClientSide()) {
            int cues = this.getEntityData().get(SONG_CUES);
            if (this.heardCues >= 0 && cues > this.heardCues) SONG_HIT.accept(this);
            this.heardCues = cues;
        }
        if (data.equals(RETURN_CUES) && this.level().isClientSide()) {
            int returns = this.getEntityData().get(RETURN_CUES);
            if (this.heardReturns >= 0 && returns > this.heardReturns) SONG_RETURN.accept(this);
            this.heardReturns = returns;
        }
        if (data.equals(SHAKE_CUES) && this.level().isClientSide()) {
            int shakes = this.getEntityData().get(SHAKE_CUES);
            if (this.heardShakes >= 0 && shakes > this.heardShakes) SHAKE.accept(this, SMALL_SHAKE_DEGREES);
            this.heardShakes = shakes;
        }
        if (data.equals(FLICK_CUES) && this.level().isClientSide()) {
            int flicks = this.getEntityData().get(FLICK_CUES);
            if (this.heardFlicks >= 0 && flicks > this.heardFlicks) SHAKE.accept(this, FLICK_SHAKE_DEGREES);
            this.heardFlicks = flicks;
        }
        if (data.equals(DEFLECT_CUES) && this.level().isClientSide()) {
            int deflects = this.getEntityData().get(DEFLECT_CUES);
            if (this.heardDeflects >= 0 && deflects > this.heardDeflects) SONG_DEFLECT.accept(this);
            this.heardDeflects = deflects;
        }
    }

    public ItemStack getStack(){
        return this.getEntityData().get(ITEM_STACK);
    }
}
