package me.gv0id.arbalests.client.render;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import me.gv0id.arbalests.entity.projectile.MusicDiscEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/// The ground round a new Cosmic Disc waiting for its owner quakes as they come near: the top blocks of the ground
/// round it are taken out of the terrain (see RenderRegionMixin) and drawn by the disc instead (see
/// MusicDiscEntityRenderer). Some of them at a time, changing as it goes, bob up a little each on its own; each of
/// its shockwaves runs out through the ground as a wave, lifting the blocks it passes (not every one). Looking at the
/// disc shakes the camera a little, a shockwave more. Purely visual, on this client.
public final class QuakingGround {
    /// Blocks taken out of the terrain (BlockPos#asLong), read by the threads that build chunk meshes.
    public static final Set<Long> HIDDEN = ConcurrentHashMap.newKeySet();
    private static final Map<Integer, Quake> QUAKES = new HashMap<>();

    /// How far round the disc the ground quakes (blocks; its island reaches 7), how far down the ground is looked for.
    private static final int RADIUS = 11;
    private static final int DEPTH = 3;
    private static final float TURN_SPEED = 0.025F;
    /// A shockwave's wave through the ground: how high (blocks, at most), how fast it runs out (blocks a tick), how
    /// wide it is (blocks) and the share of blocks it lifts.
    private static final float WAVE = 0.3F;
    private static final float WAVE_SPEED = 0.45F;
    /// How far out a shockwave's ring of starfield runs (blocks). The blocks it lifts come up this far behind it, down to a
    /// third this far out, and stop before it does: this far out at most, much sooner some ways out than others.
    private static final float WAVE_REACH = 28.0F;
    private static final float WAVE_BEHIND = 3.5F;
    private static final float WAVE_FALLOFF = 14.0F;
    private static final float WAVE_LIFTS = 22.0F;
    /// How uneven the blocks a shockwave lifts are, in how strongly (never in when: they keep to their distance behind it):
    /// by which way out they are, and each of its own (shares, more or less than the rest).
    private static final float WAVE_BEND = 0.6F;
    private static final float WAVE_ROUGH = 0.7F;
    private static final float WAVE_WIDTH = 1.1F;
    private static final float WAVE_SHARE = 0.6F;
    /// Ticks the copies are still drawn after the blocks go back into the terrain (until its mesh is rebuilt).
    private static final int LINGER = 20;
    /// The camera shake looking at the disc (degrees: far, right by it) and with a shockwave; within how far.
    private static final float LOOK_SHAKE = 0.06F;
    private static final float LOOK_SHAKE_NEAR = 0.18F;
    private static final float WAVE_SHAKE = 0.15F;
    private static final float WAVE_SHAKE_NEAR = 0.7F;
    private static final double SHAKE_RANGE = 24.0;

    public record Block(BlockPos pos, BlockState state, float distance, float speed, float phase, float speed2, float phase2, float turnSpeed, float turnPhase,
                        float cosmicSpeed, float cosmicPhase) {
    }

    /// A block of the ground a crack runs through, out past the quaking blocks: it stays in the terrain, a copy of it
    /// drawn over it, lifted, as the wave passes. How far along the crack it is (blocks), how strong the crack is there.
    private record Cracked(BlockPos pos, BlockState state, float along, float strength, float speed, float phase) {
    }

    /// A block as drawn now: where it is, how far up, and whether it shows the end's starfield.
    public record Drawn(BlockPos pos, BlockState state, float lift, boolean cosmic) {
    }

    /// The most of a lifted block's side that shows the starfield, up from the block beside it (pixels).
    public static final int SIDE_PIXELS = 3;

    /// The share of the time a block shows the starfield at most (right by the disc, its owner right by it), and how
    /// slowly blocks take turns at it.
    private static final float COSMIC_SPEED = 0.02F;
    /// The starfield spreads out round the disc as its owner closes in: a circle this wide (blocks) with them right by
    /// it, breathing in and out a little; each shockwave's front runs out through the ground as a ring of it too.
    private static final float COSMIC_REACH = 5.5F;
    private static final float COSMIC_BREATH = 0.5F;
    private static final float COSMIC_FRONT = 1.4F;

    /// How far out a shockwave this old is (blocks): slow while small, faster the bigger, WAVE_SPEED over all of it.
    private static float front(float age) {
        return WAVE_REACH * me.gv0id.arbalests.entity.projectile.CosmicClaim.opening(age * WAVE_SPEED / WAVE_REACH);
    }

    /// How far either side of a shockwave's front its ring of starfield reaches: thinner the further out it has run.
    public static float frontHalf(float front) {
        return COSMIC_FRONT * Math.max(0.0F, 1.0F - front / WAVE_REACH);
    }

    /// The one block right under the disc is always up, this high (blocks, with its owner right by).
    private static final float CENTER_RISE = 0.95F;
    /// Round it blocks pop up and sink again at random, by themselves or two or three side by side: how high at most (right
    /// by the disc; less and less, along this curve, down to nothing this far out, blocks), how long one takes about
    /// (ticks), and how likely each block is to set one off each time that comes round.
    private static final float POP_RISE = 0.85F;
    private static final float POP_REACH = 10.0F;
    private static final float POP_STEEP = 1.2F;
    private static final float POP_TIME = 45.0F;
    private static final float POP_CHANCE = 0.13F;
    /// The one or two blocks up right round the disc: how high at most (blocks), and how long each is (ticks).
    private static final float RING_RISE = 0.7F;
    private static final float RING_TIME = 90.0F;

    /// How high each block is popped up now, by how far from the disc's own it is (see pop).
    private static float[][] pops(int seed, float time) {
        int reach = (int) POP_REACH;
        float[][] high = new float[reach * 2 + 5][reach * 2 + 5];
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                float distance = Mth.sqrt(dx * dx + dz * dz);
                if (distance >= POP_REACH || distance <= MIDDLE) continue;
                int block = seed * 4096 + (dx + 32) * 64 + dz + 32;
                float turn = time / (POP_TIME * (0.7F + 0.6F * chance(block, 0))) + chance(block, 1);
                int which = block * 31 + (int) Math.floor(turn) * 7919;
                if (chance(which, 2) >= POP_CHANCE) continue;
                float swell = Mth.sin(Mth.frac(turn) * Mth.PI);
                float up = POP_RISE * (float) Math.pow(1.0F - distance / POP_REACH, POP_STEEP) * (0.55F + 0.45F * chance(which, 3)) * swell * swell;
                // (it, and up to two more: each beside the one before, a little lower)
                int x = dx, z = dz, more = (int) (chance(which, 4) * 3.0F);
                for (int k = 0; ; k++) {
                    // (none spreading into the middle)
                    if (x * x + z * z > MIDDLE * MIDDLE) high[x + reach + 2][z + reach + 2] = Math.max(high[x + reach + 2][z + reach + 2], up);
                    if (k == more) break;
                    int way = (int) (chance(which, 5 + k) * 4.0F);
                    x = x + (way == 0 ? 1 : way == 1 ? -1 : 0);
                    z = z + (way == 2 ? 1 : way == 3 ? -1 : 0);
                    up *= 0.65F + 0.35F * chance(which, 7 + k);
                }
            }
        }
        // Right round the disc one or two are up, always: two take turns, one coming up as the other sinks, each time another
        // of the blocks there (one the sides, the other the corners)
        for (int k = 0; k < 2; k++) {
            float turn = time / RING_TIME + k * 0.5F;
            int which = seed * 131 + (int) Math.floor(turn) * 7919 + k * 101, way = (int) (chance(which, 1) * 4.0F);
            int x = way == 0 || k == 1 && way == 3 ? 1 : way == 1 || k == 1 ? -1 : 0, z = way == 2 || k == 1 && way == 0 ? 1 : way == 3 || k == 1 ? -1 : 0;
            float swell = Math.min(1.0F, 1.4F * Mth.sin(Mth.frac(turn) * Mth.PI));
            high[x + reach + 2][z + reach + 2] = RING_RISE * (0.7F + 0.3F * chance(which, 2)) * swell * swell * (3.0F - 2.0F * swell);
        }
        return high;
    }

    /// The middle, the blocks right round the disc and its own (this far out, blocks), is left alone (but for the one or two up there, see pops):
    /// everything passes it by, but for this share of the blocks each time (all the cracks start there: it would never be still).
    private static final float MIDDLE = 1.5F;
    private static final float MIDDLE_SHARE = 0.04F;

    /// The same for the cracks as a claimed disc comes down: some of them run right up to it.
    private static final float MIDDLE_SHARE_PULLED = 0.45F;

    /// Whether this wave (a number of its own) lifts a block this far out at all.
    private static boolean reaches(BlockPos pos, float distance, int wave) {
        return reaches(pos, distance, wave, 0.0F) > 0.0F;
    }

    /// How much a crack's wave does (0 to 1; pulled: how far they have turned round, 0 to 1).
    private static float reaches(BlockPos pos, float distance, int wave, float pulled) {
        if (distance > MIDDLE) return 1.0F;
        float picked = picked(pos.above(71), wave);
        return picked < MIDDLE_SHARE ? 1.0F : picked < MIDDLE_SHARE_PULLED ? pulled : 0.0F;
    }

    /// How high this block is popped up (blocks), so far from the disc's own.
    private static float pop(float[][] high, int dx, int dz) {
        if (dx == 0 && dz == 0) return CENTER_RISE;
        int middle = high.length / 2;
        return Math.abs(dx) > middle || Math.abs(dz) > middle ? 0.0F : high[dx + middle][dz + middle];
    }

    /// A number from 0 to 1 of its own for each what of each of them.
    private static float chance(int which, int what) {
        long h = which * 0x9E3779B97F4A7C15L + what * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 40) / (float) (1L << 24);
    }

    /// This client's player is slowed down round the disc, more and more toward it: how much of their speed is gone right by
    /// it (share), within how far (blocks), and in the air how much of it is gone each tick (share; so jumping is no way
    /// round it). Only its shockwaves push them back (outward, up), and that isn't slowed for as long as KNOCKED (ticks).
    private static final double SLOW = 0.75;
    private static final double SLOW_RANGE = 16.0;
    private static final double SLOW_IN_AIR = 0.2;
    private static final int KNOCKED = 12;
    private static final double WAVE_KNOCK = 0.35;
    private static final double WAVE_KNOCK_UP = 0.12;

    /// A block in reach of the starfield, its sides open to the air (or to quaking blocks, which leave the terrain): a
    /// bit for each Direction by its 3D data value; quaking, the index of its quaking copy (-1 if it isn't one).
    public record Open(BlockPos pos, int faces, int quaking) {
    }

    /// One of the cracks (with its branches): which of its waves this is (each runs along a new one), the columns it runs
    /// through (see crack), and the ground it runs through past the quaking blocks.
    private record Crack(long wave, Map<Long, float[]> columns, List<Cracked> cracked) {
    }

    /// How far crack k's waves have run by a time, all of them together (blocks): set off one crack after the other, never
    /// together, each hurrying and dragging a bit.
    private static float crackRun(int k, float time) {
        return time * CRACK_SPEED + (k * 3 % CRACKS) * CRACK_REPEAT / CRACKS + CRACK_UNEVEN * Mth.sin(time * (0.013F + 0.0017F * k) + k * 2.4F);
    }

    /// A wave running along a crack: how far along it is (blocks), how strong, how many times higher than others, and a number
    /// of its own.
    private record Wave(float at, float strength, float big, int id) {
        /// How strong it is this far along where the crack is this strong: the big one less weak far out, so it is seen coming
        /// from there, and low in the branches.
        private float along(float crack, float along) {
            if (this.big <= 1.0F) return crack;
            float far = (float) Math.exp(-along / CRACK_FADE), branch = crack / far;
            return (float) Math.sqrt(far) * branch * branch * branch;
        }

        /// How much of it there is this far along (0 to 1).
        private float here(float along, float width, float tail) {
            float off = along - this.at;
            if (this.big > 1.0F) off /= off > 0.0F ? me.gv0id.arbalests.entity.projectile.CosmicClaim.PULL_BIG_TAIL : CRACK_WIDTH;
            else off /= off > 0.0F ? tail : width;
            return this.strength * (float) Math.exp(-off * off);
        }
    }

    /// The waves along crack k now: one running out, or, claimed, short ones at random spots along it running in, and the big
    /// one along all the cracks at once.
    private static List<Wave> waves(int k, long crackWave, float time, float claim, float pullIn) {
        int id = (int) crackWave * CRACKS + k;
        float out = crackRun(k, time) - crackWave * CRACK_REPEAT;
        if (claim < 0.0F) return List.of(new Wave(out, 1.0F, 1.0F, id));
        List<Wave> waves = new ArrayList<>();
        if (pullIn < 1.0F) waves.add(new Wave(out, 1.0F - pullIn, 1.0F, id));
        for (int n = 0; n < SPOTS; n++) {
            int which = id * 131 + n;
            float ramp = (float) Math.pow((n + chance(which, 2)) / SPOTS, SPOT_RAMP);
            // (the quicker, the shorter)
            float lasts = Mth.lerp(chance(which, 1), SPOT_SHORTEST, SPOT_LONGEST) * (1.0F - 0.5F * ramp);
            // (each crack's one after the other, and still each at a time of its own)
            // (more and more of them, until no more come)
            float s = (claim - me.gv0id.arbalests.entity.projectile.CosmicClaim.PULL_STOPS * ramp) / lasts;
            if (s <= 0.0F || s >= 1.0F) continue;
            // (never where the last ones were: the ground would stay up there)
            float from = Mth.lerp((float) Math.pow(Mth.frac(chance(id, 3) + n * 0.618034F + 0.1F * chance(which, 3)), SPOT_CROWDED), SPOT_NEAREST, SPOT_FURTHEST);
            float at = from - (ranIn(claim) - ranIn(claim - lasts * s)) * (0.8F + 0.4F * chance(which, 4));
            waves.add(new Wave(at, (float) Math.sqrt(Mth.sin(s * Mth.PI)), 1.0F, id + (n + 1) * 1009));
        }
        big(waves, id, claim);
        return waves;
    }

    /// How far a short wave there from the click on would have run in by then (blocks): all of them quicker and quicker as the
    /// disc gets near the ground, from SPOT_SLOWEST on the click to SPOT_QUICKEST as the last ones come up.
    private static float ranIn(float claim) {
        double over = me.gv0id.arbalests.entity.projectile.CosmicClaim.PULL_STOPS / Math.log(SPOT_QUICKEST / SPOT_SLOWEST);
        return (float) (SPOT_SLOWEST * over * Math.exp(claim / over));
    }

    private static void big(List<Wave> waves, int id, float claim) {
        if (me.gv0id.arbalests.entity.projectile.CosmicClaim.bigAlong(claim) > 0.0F) waves.add(new Wave(CRACK_REACH * me.gv0id.arbalests.entity.projectile.CosmicClaim.bigLeft(claim), 1.0F, me.gv0id.arbalests.entity.projectile.CosmicClaim.PULL_BIG, id + 50021));
    }

    /// The short waves as the disc comes down: how many each crack has in all, how long each lasts (ticks), how far out they
    /// come up (blocks), how much more of them do so close to the disc (1: no more than elsewhere), and how fast they run in at
    /// first and in the end (blocks a tick).
    private static final int SPOTS = 26;
    /// How they come on: 1 evenly, less more and more toward the end.
    private static final double SPOT_RAMP = 0.4;
    private static final float SPOT_SHORTEST = 5.0F;
    private static final float SPOT_LONGEST = 9.0F;
    private static final float SPOT_NEAREST = 14.0F;
    private static final float SPOT_FURTHEST = 70.0F;
    private static final float SPOT_SLOWEST = 1.2F;
    private static final float SPOT_QUICKEST = 9.0F;
    private static final double SPOT_CROWDED = 1.3;

    private static final class Quake {
        final List<Block> blocks = new ArrayList<>();
        List<Open> open = new ArrayList<>();
        /// open being gathered again, a few slices a tick, over and over (chunks come in, blocks are broken and placed):
        /// what is found so far, round where, which slice is next, and the quaking blocks by where they are.
        List<Open> gathering = new ArrayList<>();
        BlockPos gatheringAt = BlockPos.ZERO;
        int slice = Integer.MAX_VALUE;
        final Map<Long, Integer> quaking = new HashMap<>();
        /// Whether every chunk its quaking blocks can be in was there when they were picked (if not, they are picked
        /// again once those chunks are in).
        boolean blocksWhole;
        /// Where the disc was when they were picked.
        BlockPos at = BlockPos.ZERO;
        /// The cracks running out now, each on a time of its own.
        final Crack[] cracks = new Crack[CRACKS];
        /// Those opening up as the disc is claimed (null: not yet).
        Crack[] fresh;
        int lingering = -1;
        /// The last few shockwaves: when each went off and which it was (to pick the blocks it lifts).
        final long[] waveAt = {Long.MIN_VALUE, Long.MIN_VALUE, Long.MIN_VALUE, Long.MIN_VALUE, Long.MIN_VALUE};
        final int[] waveNumber = new int[5];
        /// The ground past the quaking blocks that the shockwaves lift (see ground), and when it was last looked over.
        List<Cracked> ground = List.of();
        int groundAt = Integer.MIN_VALUE;
        /// Its blocks as they were last drawn.
        List<Drawn> drawn = List.of();
        float nearness;
        /// How far the starfield has spread from the disc (eased toward where it should be).
        float cosmicRadius, cosmicRadiusO;
    }

    private static final Map<Integer, Integer> HEARD_WAVES = new HashMap<>();

    /// By disc: when each of its shockwaves that hasn't got to this client's player yet went off (the disc's ticks).
    private static final Map<Integer, List<Integer>> UNHEARD = new HashMap<>();

    /// Nearer than this (blocks) the flash of a clicked disc touching down isn't heard.
    private static final double QUIET_LANDING = 60.0;

    /// The sound of each shockwave, as its ring gets to the player.
    private static void hear(MusicDiscEntity disc, float claim) {
        List<Integer> unheard = UNHEARD.get(disc.getId());
        if (unheard == null) return;
        net.minecraft.world.entity.Entity viewer = Minecraft.getInstance().getCameraEntity();
        if (viewer == null) return;
        double distance = viewer.position().distanceTo(disc.position());
        unheard.removeIf(at -> {
            float age = disc.tickCount - at;
            if (claim >= me.gv0id.arbalests.entity.projectile.CosmicClaim.LAND && claim - age >= me.gv0id.arbalests.entity.projectile.CosmicClaim.LAND - 2) {
                // Touching down: whichever of its rings gets there first (none, too far off: nothing to hear)
                boolean running = false;
                for (int k = 0; k < me.gv0id.arbalests.entity.projectile.CosmicClaim.SHOCK_SIZES.length; k++) {
                    if (me.gv0id.arbalests.entity.projectile.CosmicClaim.shock(k, claim) >= distance) {
                        // (near by it stays quiet between the build-up and the explosion)
                        if (distance > QUIET_LANDING) heard(disc);
                        return true;
                    }
                    if (claim < me.gv0id.arbalests.entity.projectile.CosmicClaim.LAND + me.gv0id.arbalests.entity.projectile.CosmicClaim.SHOCK_WAITS[k]
                            + me.gv0id.arbalests.entity.projectile.CosmicClaim.SHOCK_FADES[k]) running = true;
                }
                return !running;
            }
            // (past where its ring runs out, on at the speed it had)
            float runs = WAVE_REACH / WAVE_SPEED;
            float front = age < runs ? front(age) : WAVE_REACH + (age - runs) * (WAVE_REACH - front(runs - 1.0F));
            if (front < distance) return false;
            heard(disc);
            return true;
        });
        if (unheard.isEmpty()) UNHEARD.remove(disc.getId());
    }

    private static void heard(MusicDiscEntity disc) {
        net.minecraft.client.player.LocalPlayer player = Minecraft.getInstance().player;
        boolean own = player != null && player.getUUID().equals(me.gv0id.arbalests.entity.projectile.CosmicDiscs.owner(disc.getStack()));
        me.gv0id.arbalests.client.sound.ClaimBoomSound.wave(disc.position(), (float) (own ? MusicDiscEntity.COSMIC_DISC_OWNER_SOUND_RANGE : MusicDiscEntity.COSMIC_DISC_SOUND_RANGE));
    }

    private QuakingGround() {
    }

    /// Each client tick of a disc.
    public static void tick(MusicDiscEntity disc) {
        float claim = disc.claimTime(0.0F);
        boolean waiting = disc.isAlive() && disc.isInert() && disc.isCosmicDisc() && claim < me.gv0id.arbalests.entity.projectile.CosmicClaim.FLY;
        if (waiting && claim >= 0.0F) CLAIMING.put(disc.getId(), disc);
        else CLAIMING.remove(disc.getId());
        Integer heard = HEARD_WAVES.get(disc.getId());
        int waves = disc.restingWaveCount();
        boolean waved = waiting && heard != null && waves != heard;
        if (waiting) HEARD_WAVES.put(disc.getId(), waves);
        if (waved) UNHEARD.computeIfAbsent(disc.getId(), id -> new ArrayList<>()).add(disc.tickCount);
        hear(disc, claim);
        if (waiting) me.gv0id.arbalests.client.sound.DiscGlitchSound.tick(disc, claim);
        if (waiting) shake(disc, waved);
        if (waiting && claim < me.gv0id.arbalests.entity.projectile.CosmicClaim.FADE) sparks(disc);
        // (neither slowed nor pushed once its owner has clicked it)
        if (waiting && claim < 0.0F && disc.ownerNearness() > 0.0F) push(disc, waved);

        Quake quake = QUAKES.get(disc.getId());
        float nearness = waiting ? disc.ownerNearness() : 0.0F;
        if (nearness > 0.0F && (quake == null || quake.lingering >= 0)) {
            quake = start(disc, null);
            QUAKES.put(disc.getId(), quake);
        }
        if (quake == null) return;
        if (!quake.blocksWhole && quake.lingering < 0 && disc.tickCount % 10 == 0 && chunksIn(disc.level(), disc.blockPosition(), RADIUS + 1)) {
            // The chunks round it have come in since it started: its quaking blocks picked again, with them
            quake = again(disc, quake);
        } else if (quake.lingering < 0 && changed(disc.level(), quake)) {
            quake = again(disc, quake);
        }
        // (not needed when the starfield is drawn over the whole screen)
        if (quake.lingering < 0 && !StarfieldPass.active()) findOpen(disc.level(), disc, quake, SLICES);
        quake.nearness = nearness;
        quake.cosmicRadiusO = quake.cosmicRadius;
        quake.cosmicRadius += (COSMIC_REACH * MusicDiscEntity.ramp(nearness) - quake.cosmicRadius) * 0.08F;
        if (waved) {
            System.arraycopy(quake.waveAt, 0, quake.waveAt, 1, quake.waveAt.length - 1);
            System.arraycopy(quake.waveNumber, 0, quake.waveNumber, 1, quake.waveNumber.length - 1);
            // (the disc's own ticks here: the level's clock jumps where time is slowed)
            quake.waveAt[0] = disc.tickCount;
            quake.waveNumber[0] = waves;
        }
        if (nearness <= 0.0F && quake.lingering < 0) {
            // Owner gone off: the blocks go back into the terrain (drawn still a moment, until it is rebuilt)
            unhide(disc.level(), quake);
            quake.lingering = LINGER;
        }
        if (quake.lingering >= 0 && quake.lingering-- == 0) QUAKES.remove(disc.getId());
    }

    /// Chance a tick that the ground gives off a spark, with the disc's owner far and right by it; how fast one rises and
    /// drifts out from the disc (blocks a tick), and how far out they come from at most (blocks).
    private static final float SPARK_CHANCE = 0.02F;
    private static final float SPARK_NEAR = 0.35F;
    private static final double SPARK_RISE = 0.035;
    private static final double SPARK_RISE_NEAR = 0.1;
    private static final double SPARK_DRIFT = 0.03;
    private static final double SPARK_REACH = 11.0;

    /// Now and then a spark comes up out of a block that shows the starfield, more often the nearer the disc's owner is.
    private static void sparks(MusicDiscEntity disc) {
        RandomSource random = disc.getRandom();
        float near = disc.ownerNearness();
        if (random.nextFloat() >= Mth.lerp(MusicDiscEntity.ramp(near), SPARK_CHANCE, SPARK_NEAR)) return;
        Starfield field = starfield(disc, 0.0F);
        if (field.none()) return;
        // Somewhere on the top of one of them, where it shows
        List<net.minecraft.world.phys.Vec3> from = new ArrayList<>();
        for (Drawn block : drawn(disc, 0.0F)) {
            net.minecraft.world.phys.Vec3 at = new net.minecraft.world.phys.Vec3(block.pos().getX() + 0.15 + 0.7 * random.nextFloat(), block.pos().getY() + 1.0 + block.lift(), block.pos().getZ() + 0.15 + 0.7 * random.nextFloat());
            double out = at.distanceTo(disc.position());
            if (out > SPARK_REACH) continue;
            for (float[] band : field.bands()) {
                if (out > band[0] + 0.1 && out < band[1] - 0.1) {
                    from.add(at);
                    break;
                }
            }
        }
        if (from.isEmpty()) return;
        net.minecraft.world.phys.Vec3 at = from.get(random.nextInt(from.size()));
        net.minecraft.world.phys.Vec3 away = at.subtract(disc.position()).multiply(1.0, 0.0, 1.0).normalize().scale(SPARK_DRIFT * (0.5 + random.nextDouble()));
        disc.level().addParticle(me.gv0id.arbalests.particle.ModParticles.COSMIC_RESTING_SPARK, at.x, at.y, at.z,
                away.x, Mth.lerp(near, SPARK_RISE, SPARK_RISE_NEAR) * (0.7 + random.nextDouble() * 0.6), away.z);
    }

    /// A little shake while this client looks at the disc, more with a shockwave; less the further it is.
    private static void shake(MusicDiscEntity disc, boolean waved) {
        net.minecraft.client.player.LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        double distance = player.distanceTo(disc);
        if (distance > SHAKE_RANGE) return;
        float close = MusicDiscEntity.ramp((float) (1.0 - distance / SHAKE_RANGE));
        if (waved) CameraShake.offer(Mth.lerp(close, WAVE_SHAKE, WAVE_SHAKE_NEAR), 0.45F);
        else if (disc.tickCount % 4 == 0 && CameraShake.inView(disc.getX(), disc.getY() + MusicDiscEntity.RENDER_HEIGHT, disc.getZ())
                && player.hasLineOfSight(disc)) {
            CameraShake.offer(Mth.lerp(close, LOOK_SHAKE, LOOK_SHAKE_NEAR), 0.3F);
        }
    }

    /// Pushes this client's player away from the disc, harder the nearer they are; knocked back with a shockwave.
    private static void push(MusicDiscEntity disc, boolean waved) {
        net.minecraft.client.player.LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator() || player.getAbilities().flying) return;
        double dx = player.getX() - disc.getX(), dz = player.getZ() - disc.getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (distance > SLOW_RANGE) return;
        // Ramping up steeply toward the middle, faint out at the sides
        double close = MusicDiscEntity.ramp((float) (1.0 - distance / SLOW_RANGE));
        // (by more than one disc: the most of them)
        slowed = (float) (slowedAt == player.tickCount ? Math.max(slowed, SLOW * close) : SLOW * close);
        slowedAt = player.tickCount;
        net.minecraft.world.phys.Vec3 v = player.getDeltaMovement();
        if (waved && distance > 1.0E-3) {
            player.setDeltaMovement(v.add(dx / distance * WAVE_KNOCK * close, WAVE_KNOCK_UP * close, dz / distance * WAVE_KNOCK * close));
            knockedAt = player.tickCount;
        } else if (!player.onGround() && (player.tickCount < knockedAt || player.tickCount - knockedAt > KNOCKED)) {
            double keeps = 1.0 - SLOW_IN_AIR * close;
            player.setDeltaMovement(v.x * keeps, v.y, v.z * keeps);
        }
    }

    /// How much slower this client's player walks round a waiting disc (share), as of which of their ticks; and when a
    /// shockwave last knocked them back.
    private static float slowed;
    private static int slowedAt = Integer.MIN_VALUE / 2;
    private static int knockedAt = Integer.MIN_VALUE / 2;

    /// How much of their walking speed this player has left (1: all of it).
    public static float speedLeft(net.minecraft.world.entity.player.Player player) {
        if (player != Minecraft.getInstance().player || Math.abs(player.tickCount - slowedAt) > 2) return 1.0F;
        return 1.0F - slowed;
    }

    /// The disc is gone from this client.
    public static void forget(MusicDiscEntity disc) {
        HEARD_WAVES.remove(disc.getId());
        UNHEARD.remove(disc.getId());
        me.gv0id.arbalests.client.sound.DiscGlitchSound.forget(disc);
        Quake quake = QUAKES.remove(disc.getId());
        if (quake != null && quake.lingering < 0) unhide(disc.level(), quake);
    }

    /// Where the ground shows the end's starfield now: inside a circle round the disc (radius, blocks), and along each
    /// shockwave's front (a ring each, at these radii, frontHalf either side).
    /// Inside clear (the second circle, as it is claimed) none of it shows but such rings.
    /// halves: how far either side of each front its ring reaches.
    public record Starfield(float radius, float[] fronts, float[] halves, float clear) {
        public static final Starfield NONE = new Starfield(0.0F, new float[0], new float[0], 0.0F);

        /// The distances it shows at: from, to for each stretch of them.
        public float[][] bands() {
            float[][] bands = new float[this.fronts.length + 1][];
            bands[0] = new float[] {this.clear, this.radius};
            for (int k = 0; k < this.fronts.length; k++) {
                // (inside what is cleared, up to its edge)
                if (this.fronts[k] < this.clear) bands[k + 1] = new float[] {Math.max(0.0F, this.fronts[k] - this.halves[k]), Math.min(this.clear, this.fronts[k] + this.halves[k])};
                else bands[k + 1] = new float[] {Math.max(Math.max(this.clear, this.radius), this.fronts[k] - this.halves[k]), this.fronts[k] + this.halves[k]};
            }
            return bands;
        }

        /// Whether all distances from near to far are inside (1), none are (-1), or some are (0).
        public int covers(double near, double far) {
            boolean crossed = false;
            for (int k = 0; k < this.fronts.length; k++) if (far > this.fronts[k] - this.halves[k] && near < this.fronts[k] + this.halves[k]) crossed = true;
            if (far <= this.clear && !crossed) return -1;
            if (far < this.radius && !crossed) return near >= this.clear ? 1 : 0;
            if (near >= this.radius && !crossed) return -1;
            return 0;
        }

        public boolean none() {
            return this.radius <= 0.0F && this.fronts.length == 0;
        }
    }

    /// Discs being claimed (by id), for the green of the third sphere (see ClaimOverlay).
    public static final Map<Integer, MusicDiscEntity> CLAIMING = new java.util.concurrent.ConcurrentHashMap<>();

    public static Starfield starfield(MusicDiscEntity disc, float partialTick) {
        Quake quake = QUAKES.get(disc.getId());
        if (quake == null || quake.lingering >= 0) return Starfield.NONE;
        float time = disc.tickCount + partialTick;
        float radius = Mth.lerp(partialTick, quake.cosmicRadiusO, quake.cosmicRadius);
        if (radius > 0.05F) radius += Mth.sin(time * 0.07F) * COSMIC_BREATH * Math.min(1.0F, radius);
        float claim = disc.claimTime(partialTick);
        if (claim >= 0.0F) {
            // Claimed: the second circle clears it, the first closes in with the third sphere, the shockwaves' rings stop,
            // others run in to it
            float clear = me.gv0id.arbalests.entity.projectile.CosmicClaim.second(claim);
            radius = me.gv0id.arbalests.entity.projectile.CosmicClaim.first(claim, radius);
            if (claim >= me.gv0id.arbalests.entity.projectile.CosmicClaim.LAND) {
                // Landed: its shockwaves, rings of it running out
                int count = me.gv0id.arbalests.entity.projectile.CosmicClaim.SHOCK_SIZES.length;
                float[] shocks = new float[count], halves = new float[count];
                int n = 0;
                // (the big one swallows them as its edge has gone over them)
                float swallowed = swallowed(disc, partialTick);
                for (int k = 0; k < count; k++) {
                    float front = me.gv0id.arbalests.entity.projectile.CosmicClaim.shock(k, claim), half = me.gv0id.arbalests.entity.projectile.CosmicClaim.shockHalf(k, claim);
                    if (front < 0.0F || front + half <= swallowed) continue;
                    shocks[n] = front;
                    halves[n++] = half;
                }
                return new Starfield(0.0F, java.util.Arrays.copyOf(shocks, n), java.util.Arrays.copyOf(halves, n), 0.0F);
            }
            Starfield field = waves(quake, time, radius, clear, settled(claim));
            int out = settled(claim) > 0.0F ? field.fronts().length : 0, n = out, count = me.gv0id.arbalests.entity.projectile.CosmicClaim.INWARDS;
            float[] rings = java.util.Arrays.copyOf(field.fronts(), out + count), halves = java.util.Arrays.copyOf(field.halves(), out + count);
            for (int k = 0; k < count; k++) {
                float ring = me.gv0id.arbalests.entity.projectile.CosmicClaim.inward(k, claim);
                if (ring < 0.0F) continue;
                rings[n] = ring;
                halves[n++] = me.gv0id.arbalests.entity.projectile.CosmicClaim.inwardHalf(k, claim);
            }
            return new Starfield(radius, java.util.Arrays.copyOf(rings, n), java.util.Arrays.copyOf(halves, n), clear);
        }
        return waves(quake, time, radius, 0.0F, 1.0F);
    }

    /// The starfield round the disc with the rings of the shockwaves still running, this much of how thick they are left.
    private static Starfield waves(Quake quake, float time, float radius, float clear, float left) {
        float[] fronts = fronts(quake, time), halves = new float[fronts.length];
        for (int k = 0; k < fronts.length; k++) halves[k] = frontHalf(fronts[k]) * left;
        return new Starfield(radius, fronts, halves, clear);
    }

    /// How far out the big shockwave from where this disc lies has got (blocks; 0 before it goes off).
    private static float swallowed(MusicDiscEntity disc, float partialTick) {
        float radius = 0.0F;
        for (me.gv0id.arbalests.entity.effect.CosmicSphereEntity sphere : me.gv0id.arbalests.entity.effect.CosmicSphereEntity.alive(disc.level())) {
            if (sphere.centre.distanceToSqr(disc.position()) < 9.0) radius = Math.max(radius, sphere.radius(partialTick));
        }
        return radius;
    }

    /// How much is left of the shockwaves already out as it is claimed (no more set off): gone in a moment, not at once.
    private static float settled(float claim) {
        return claim < 0.0F ? 1.0F : Math.max(0.0F, 1.0F - claim / 8.0F);
    }

    /// How far out each of the last shockwaves is, those still running.
    private static float[] fronts(Quake quake, float time) {
        float[] fronts = new float[quake.waveAt.length];
        int n = 0;
        for (long at : quake.waveAt) {
            if (at == Long.MIN_VALUE) continue;
            float front = front(time - at);
            if (front >= 0.0F && front < WAVE_REACH) fronts[n++] = front;
        }
        return java.util.Arrays.copyOf(fronts, n);
    }

    /// The discs with quaking ground round them here.
    public static List<MusicDiscEntity> discs(Level level) {
        List<MusicDiscEntity> discs = new ArrayList<>();
        for (Integer id : QUAKES.keySet()) if (level.getEntity(id) instanceof MusicDiscEntity disc) discs.add(disc);
        return discs;
    }

    /// How far this block is lifted as it was last drawn (blocks; 0 if it isn't): for the outline of the one looked at.
    public static float lifted(BlockPos pos) {
        float lift = 0.0F;
        for (Quake quake : QUAKES.values()) {
            if (quake.lingering >= 0) continue;
            for (Drawn block : quake.drawn) if (block.lift() > lift && block.pos().equals(pos)) lift = block.lift();
        }
        return lift;
    }

    /// What the player aims at (from the eye, this way, as far as they reach): a lifted block where it is seen, if that is
    /// nearer than what was hit.
    public static net.minecraft.world.phys.HitResult aimed(net.minecraft.world.phys.HitResult hit, net.minecraft.world.phys.Vec3 eye, net.minecraft.world.phys.Vec3 way, double reach) {
        double nearest = hit == null || hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? reach * reach : Math.min(reach * reach, hit.getLocation().distanceToSqr(eye));
        net.minecraft.world.phys.Vec3 end = eye.add(way.scale(reach));
        for (Quake quake : QUAKES.values()) {
            if (quake.lingering >= 0) continue;
            for (Drawn block : quake.drawn) {
                BlockPos pos = block.pos();
                if (block.lift() < 0.02F || pos.distToCenterSqr(eye) > (reach + 3.0) * (reach + 3.0)) continue;
                net.minecraft.world.phys.BlockHitResult on = net.minecraft.world.phys.AABB.clip(List.of(new net.minecraft.world.phys.AABB(0.0, block.lift(), 0.0, 1.0, 1.0 + block.lift(), 1.0)), eye, end, pos);
                if (on == null || on.getLocation().distanceToSqr(eye) >= nearest) continue;
                nearest = on.getLocation().distanceToSqr(eye);
                // (the same spot on the block where it really is)
                hit = new net.minecraft.world.phys.BlockHitResult(on.getLocation().subtract(0.0, block.lift(), 0.0), on.getDirection(), pos, false);
            }
        }
        return hit;
    }

    /// How much of this shockwave's lift is left this far out: less and less, gone nearer or further out by which way out it
    /// is and by the block, differently every wave.
    private static float left(BlockPos middle, BlockPos pos, float distance, int wave) {
        float angle = (float) Math.atan2(pos.getZ() - middle.getZ(), pos.getX() - middle.getX());
        float bend = 0.6F * Mth.sin(angle * 2.0F - wave * 1.9F) + 0.4F * Mth.sin(angle * 5.0F + wave * 3.3F);
        float end = WAVE_LIFTS * (0.72F + 0.18F * bend + 0.1F * (2.0F * picked(pos.above(53), wave) - 1.0F));
        return distance >= end ? 0.0F : (float) (Math.exp(-distance / WAVE_FALLOFF) * Math.sqrt(1.0F - distance / end));
    }

    /// How far a block is lifted behind the rings running in to it as it is claimed.
    private static float inward(MusicDiscEntity disc, BlockPos pos, float distance, float claim) {
        int wave = disc.getId() * 31 + 11;
        if (picked(pos, wave) > WAVE_SHARE || !reaches(pos, distance, wave)) return 0.0F;
        return me.gv0id.arbalests.entity.projectile.CosmicClaim.inwardLift(claim, distance) * left(disc.blockPosition(), pos, distance, wave) * strength(disc.blockPosition(), pos, wave);
    }

    /// How far a block is lifted behind the landing's shockwave.
    private static float landing(MusicDiscEntity disc, BlockPos pos, float distance, float claim) {
        int wave = disc.getId() * 31 + 7;
        if (picked(pos, wave) > WAVE_SHARE || !reaches(pos, distance, wave)) return 0.0F;
        return me.gv0id.arbalests.entity.projectile.CosmicClaim.shockLift(claim, distance) * left(disc.blockPosition(), pos, distance, wave) * strength(disc.blockPosition(), pos, wave);
    }

    /// How strongly this shockwave lifts a block against the rest (about 1): stronger some ways out than others, and each
    /// block more or less of its own, differently every wave.
    private static float strength(BlockPos middle, BlockPos pos, int wave) {
        float angle = (float) Math.atan2(pos.getZ() - middle.getZ(), pos.getX() - middle.getX());
        float bend = 0.5F * Mth.sin(angle * 3.0F + wave * 2.4F) + 0.3F * Mth.sin(angle * 5.0F - wave * 1.7F) + 0.2F * Mth.sin(angle * 9.0F + wave * 4.1F);
        return (1.0F + WAVE_BEND * bend) * (1.0F + WAVE_ROUGH * (2.0F * picked(pos.above(37), wave) - 1.0F));
    }

    /// The blocks to draw for a disc now (empty if none).
    public static List<Drawn> drawn(MusicDiscEntity disc, float partialTick) {
        Quake quake = QUAKES.get(disc.getId());
        if (quake == null) return List.of();
        List<Drawn> drawn = new ArrayList<>(quake.blocks.size());
        if (quake.lingering >= 0) {
            for (Block block : quake.blocks) drawn.add(new Drawn(block.pos(), block.state(), 0.0F, false));
            return drawn;
        }
        float time = disc.tickCount + partialTick;
        // All of it coming on along the same steep curve as its owner closes in
        float ramp = MusicDiscEntity.ramp(quake.nearness);
        float claim = disc.claimTime(partialTick);
        // The cracks' waves run out from the disc; once claimed they turn round and run back in to it, higher, wider (they
        // are quicker), and the crack staying up a while behind them
        boolean pulled = claim >= 0.0F;
        float pullIn = pulled ? Math.min(1.0F, claim / me.gv0id.arbalests.entity.projectile.CosmicClaim.PULL_IN) : 0.0F;
        float crackRamp = Mth.lerp(pullIn, ramp, 1.0F);
        float width = CRACK_WIDTH * Mth.lerp(pullIn, 1.0F, 1.6F);
        float tail = Mth.lerp(pullIn, width, me.gv0id.arbalests.entity.projectile.CosmicClaim.PULL_TAIL);
        // (claimed: the ground settles back as it floats down)
        if (claim >= 0.0F) ramp *= me.gv0id.arbalests.entity.projectile.CosmicClaim.upright(claim);
        // (the shockwaves' lift comes on much sooner than the rest: it goes with their rings, seen from further off)
        float wave = settled(claim) * WAVE * Math.min(1.0F, quake.nearness * 5.0F) * Mth.lerp(ramp, 0.5F, 1.0F);
        boolean landed = claim >= me.gv0id.arbalests.entity.projectile.CosmicClaim.LAND && claim < me.gv0id.arbalests.entity.projectile.CosmicClaim.SHOCK_OVER;
        boolean inward = pulled && claim < me.gv0id.arbalests.entity.projectile.CosmicClaim.LAND;
        float cosmicRadius = Mth.lerp(partialTick, quake.cosmicRadiusO, quake.cosmicRadius);
        if (cosmicRadius > 0.05F) cosmicRadius += Mth.sin(time * 0.07F) * COSMIC_BREATH * Math.min(1.0F, cosmicRadius);
        // Each on its own time, along a new crack as its last wave has run out
        List<List<Wave>> waves = new ArrayList<>(CRACKS);
        for (int k = 0; k < CRACKS; k++) {
            // (claimed: along the same ones to the end)
            long crackWave = (long) Math.floor(crackRun(k, pulled ? time - claim : time) / CRACK_REPEAT);
            if (quake.cracks[k] == null || quake.cracks[k].wave() != crackWave) {
                Map<Long, float[]> columns = columns(disc.blockPosition(), k, RandomSource.create(disc.getId() * 7919L + crackWave * 104729L + k * 1299709L));
                quake.cracks[k] = new Crack(crackWave, columns, cracked(disc.level(), disc.blockPosition(), columns));
            }
            waves.add(waves(k, crackWave, time, claim, pullIn));
        }
        List<Crack> cracks = new ArrayList<>(List.of(quake.cracks));
        if (!pulled) quake.fresh = null;
        else {
            // (new ones open up for the big wave)
            if (quake.fresh == null) {
                quake.fresh = new Crack[FRESH];
                for (int k = 0; k < FRESH; k++) {
                    long own = -1L - k - CRACKS * (long) Math.floor(time - claim);
                    Map<Long, float[]> columns = columns(disc.blockPosition(), k * CRACKS / FRESH, RandomSource.create(disc.getId() * 7919L + own * 15485863L));
                    quake.fresh[k] = new Crack(own, columns, cracked(disc.level(), disc.blockPosition(), columns));
                }
            }
            for (Crack crack : quake.fresh) {
                cracks.add(crack);
                List<Wave> run = new ArrayList<>(1);
                big(run, (int) crack.wave(), claim);
                waves.add(run);
            }
        }
        // (nothing of the cracks is left where the big wave has gone over)
        float cleared = pulled && me.gv0id.arbalests.entity.projectile.CosmicClaim.bigAlong(claim) > 0.0F ? CRACK_REACH * me.gv0id.arbalests.entity.projectile.CosmicClaim.bigLeft(claim) : Float.MAX_VALUE;
        float[][] pops = pops(disc.getId() % 1000, time);
        for (Block block : quake.blocks) {
            boolean cosmic = block.distance() < cosmicRadius;
            // Its own flicker: two quicker waves of its own (so no two blocks move quite alike)
            float own = 0.6F + 0.2F * Mth.sin(time * block.speed() + block.phase()) + 0.2F * Mth.sin(time * block.speed2() + block.phase2());
            float lift = 0.0F;
            // Along the cracks: a wave running out from the middle, up each crack and its branches, weaker the further
            // it has gone (where they cross, the highest)
            long column = columnKey(block.pos().getX(), block.pos().getZ());
            float highest = 0.0F;
            for (int k = 0; k < cracks.size(); k++) {
                if (waves.get(k).isEmpty()) continue;
                float[] crack = cracks.get(k).columns().get(column);
                if (crack == null) continue;
                float on = pulled ? me.gv0id.arbalests.entity.projectile.CosmicClaim.pull(claim, crack[0]) : 1.0F;
                for (Wave run : waves.get(k)) {
                    if (run.big() <= 1.0F && crack[0] > cleared) continue;
                    float reaches = reaches(block.pos(), block.distance(), run.id(), pullIn);
                    if (reaches <= 0.0F) continue;
                    highest = Math.max(highest, risen(block.pos(), run, CRACK_LIFT * crackRamp * own * on * run.along(crack[1], crack[0]) * reaches * run.here(crack[0], width, tail), pullIn));
                }
            }
            lift += highest;
            // The shockwaves running out through the ground (dying down at once as it is claimed)
            for (int k = 0; k < quake.waveAt.length && settled(claim) > 0.0F; k++) {
                float since = time - quake.waveAt[k];
                if (quake.waveAt[k] == Long.MIN_VALUE || since < 0.0F) continue;
                float front = front(since), behind = block.distance() - front;
                if (Math.abs(behind) < frontHalf(front) * settled(claim)) cosmic = true;
                float off = (behind + WAVE_BEHIND) / WAVE_WIDTH;
                if (off < -3.0F || off > 3.0F) continue;
                if (picked(block.pos(), quake.waveNumber[k]) > WAVE_SHARE || !reaches(block.pos(), block.distance(), quake.waveNumber[k])) continue;
                float high = strength(disc.blockPosition(), block.pos(), quake.waveNumber[k]);
                lift += wave * left(disc.blockPosition(), block.pos(), block.distance(), quake.waveNumber[k]) * high * (float) Math.exp(-off * off);
            }
            if (inward) lift += inward(disc, block.pos(), block.distance(), claim);
            if (landed) lift += landing(disc, block.pos(), block.distance(), claim);
            // Those popping up, and the one under the disc, coming on as its owner closes in, every block moving on its own
            float up = pop(pops, block.pos().getX() - disc.blockPosition().getX(), block.pos().getZ() - disc.blockPosition().getZ());
            lift += up * ramp * (0.4F + own * 0.6F);
            drawn.add(new Drawn(block.pos(), block.state(), lift, cosmic));
        }
        // The cracks on past them (after them: the starfield goes by their order)
        // (a block two of them lift at once is drawn once, the higher)
        Map<BlockPos, Drawn> lifted = new HashMap<>();
        for (int k = 0; k < cracks.size(); k++) {
            // (in order along the crack: only those the wave is at are looked at)
            List<Cracked> along = cracks.get(k).cracked();
            for (Wave run : waves.get(k)) {
                for (int i = firstPast(along, run.at() - 2.5F * width); i < along.size(); i++) {
                    Cracked block = along.get(i);
                    if (block.along() > run.at() + 2.5F * tail || run.big() <= 1.0F && block.along() > cleared) break;
                    float own = 0.8F + 0.2F * Mth.sin(time * block.speed() + block.phase());
                    float on = pulled ? me.gv0id.arbalests.entity.projectile.CosmicClaim.pull(claim, block.along()) : 1.0F;
                    float lift = risen(block.pos(), run, CRACK_LIFT * crackRamp * on * run.along(block.strength(), block.along()) * run.here(block.along(), width, tail) * own, pullIn);
                    if (lift > 0.02F) lifted.merge(block.pos(), new Drawn(block.pos(), block.state(), lift, false), (a, b) -> a.lift() >= b.lift() ? a : b);
                }
            }
        }
        // The shockwaves on past them too
        if ((wave > 0.0F || inward || landed) && (quake.groundAt == Integer.MIN_VALUE || Math.abs(disc.tickCount - quake.groundAt) >= 40)) {
            quake.ground = ground(disc.level(), disc.blockPosition());
            quake.groundAt = disc.tickCount;
        }
        if (inward || landed) {
            for (Cracked block : quake.ground) {
                float lift = inward ? inward(disc, block.pos(), block.along(), claim) : landing(disc, block.pos(), block.along(), claim);
                if (lift > 0.02F) lifted.merge(block.pos(), new Drawn(block.pos(), block.state(), lift, false), (a, b) -> a.lift() >= b.lift() ? a : b);
            }
        }
        if (wave > 0.0F) {
            float aside = 2.0F * WAVE_WIDTH;
            for (int k = 0; k < quake.waveAt.length; k++) {
                float front = front(time - quake.waveAt[k]) - WAVE_BEHIND;
                if (quake.waveAt[k] == Long.MIN_VALUE || front < RADIUS - aside || front > WAVE_LIFTS + aside) continue;
                for (int i = firstPast(quake.ground, front - aside); i < quake.ground.size(); i++) {
                    Cracked block = quake.ground.get(i);
                    if (block.along() > front + aside) break;
                    if (picked(block.pos(), quake.waveNumber[k]) > WAVE_SHARE) continue;
                    float off = (block.along() - front) / WAVE_WIDTH;
                    float high = strength(disc.blockPosition(), block.pos(), quake.waveNumber[k]);
                    float lift = wave * left(disc.blockPosition(), block.pos(), block.along(), quake.waveNumber[k]) * high * (float) Math.exp(-off * off);
                    if (lift > 0.012F) lifted.merge(block.pos(), new Drawn(block.pos(), block.state(), lift, false), (a, b) -> a.lift() >= b.lift() ? a : b);
                }
            }
        }
        // (one broken or built over since: gone at once, and the ground out there looked over again)
        if (lifted.values().removeIf(block -> !there(disc.level(), block.pos(), block.state()))) {
            java.util.Arrays.fill(quake.cracks, null);
            quake.fresh = null;
            quake.groundAt = Integer.MIN_VALUE;
        }
        drawn.addAll(lifted.values());
        // (up more than a whole block: what is under it comes up with it, or there would be a gap)
        for (int k = 0, count = drawn.size(); k < count; k++) {
            Drawn block = drawn.get(k);
            if (block.lift() <= 1.0F) continue;
            BlockPos under = block.pos().below();
            BlockState state = disc.level().getBlockState(under);
            if (state.getRenderShape() != RenderShape.MODEL || !state.isCollisionShapeFullBlock(disc.level(), under)) state = block.state();
            for (float lift = block.lift() - 1.0F; lift > 0.0F; lift--) drawn.add(new Drawn(block.pos(), state, lift, false));
        }
        quake.drawn = drawn;
        return drawn;
    }

    /// The top of the ground along the cracks, out past the quaking blocks.
    private static List<Cracked> cracked(Level level, BlockPos at, Map<Long, float[]> cracks) {
        List<Cracked> cracked = new ArrayList<>();
        RandomSource random = RandomSource.create(at.asLong());
        for (Map.Entry<Long, float[]> crack : cracks.entrySet()) {
            int x = (int) (crack.getKey() >> 32), z = (int) (long) crack.getKey();
            int dx = x - at.getX(), dz = z - at.getZ();
            if (dx * dx + dz * dz <= RADIUS * RADIUS + 1 || !level.getChunkSource().hasChunk(x >> 4, z >> 4)) continue;
            Cracked block = surface(level, x, z, crack.getValue()[0], crack.getValue()[1], random);
            if (block != null) cracked.add(block);
        }
        cracked.sort(java.util.Comparator.comparingDouble(Cracked::along));
        return cracked;
    }

    /// The block at the top of the ground there, if it can be lifted (null if not).
    private static Cracked surface(Level level, int x, int z, float along, float strength, RandomSource random) {
        BlockPos pos = new BlockPos(x, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getRenderShape() != RenderShape.MODEL || !state.isCollisionShapeFullBlock(level, pos)) return null;
        return new Cracked(pos, state, along, strength, 0.08F + random.nextFloat() * 0.15F, random.nextFloat() * Mth.TWO_PI);
    }

    /// The top of the ground out past the quaking blocks, as far as the shockwaves run, in order out from the middle.
    private static List<Cracked> ground(Level level, BlockPos at) {
        List<Cracked> ground = new ArrayList<>();
        RandomSource random = RandomSource.create(at.asLong());
        int reach = Mth.ceil(WAVE_LIFTS);
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                int square = dx * dx + dz * dz, x = at.getX() + dx, z = at.getZ() + dz;
                if (square <= RADIUS * RADIUS + 1 || square > WAVE_LIFTS * WAVE_LIFTS || !level.getChunkSource().hasChunk(x >> 4, z >> 4)) continue;
                Cracked block = surface(level, x, z, Mth.sqrt(square), 1.0F, random);
                if (block != null) ground.add(block);
            }
        }
        ground.sort(java.util.Comparator.comparingDouble(Cracked::along));
        return ground;
    }

    /// The first of them at least this far along (they are in order).
    private static int firstPast(List<Cracked> cracked, float along) {
        int from = 0, to = cracked.size();
        while (from < to) {
            int middle = (from + to) >>> 1;
            if (cracked.get(middle).along() < along) from = middle + 1;
            else to = middle;
        }
        return from;
    }

    /// A number from 0 to 1 of its own for a block in a shockwave (the blocks under the share are lifted by it).
    private static float picked(BlockPos pos, int wave) {
        long h = pos.asLong() * 0x9E3779B97F4A7C15L + wave * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 40) / (float) (1L << 24);
    }

    /// The top of the ground in a column (from at): a full, plain block with air over it (null: none there).
    private static BlockPos top(Level level, BlockPos at, int dx, int dz) {
        for (int dy = 1; dy >= -DEPTH; dy--) {
            BlockPos pos = at.offset(dx, dy, dz);
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) continue;
            return state.getRenderShape() == RenderShape.MODEL && state.isSolidRender(
                    //? if <1.21.2 {
                    /*level, pos
                    *///?}
            ) && level.getBlockState(pos.above()).isAir() ? pos : null;
        }
        return null;
    }

    /// Whether any of its quaking blocks was broken, changed or built over since they were picked, or a new one is there.
    private static boolean changed(Level level, Quake quake) {
        int found = 0;
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                if (dx * dx + dz * dz > RADIUS * RADIUS + 1) continue;
                BlockPos pos = top(level, quake.at, dx, dz);
                if (pos == null) continue;
                Integer index = quake.quaking.get(pos.asLong());
                if (index == null || quake.blocks.get(index).state() != level.getBlockState(pos)) return true;
                found++;
            }
        }
        return found != quake.blocks.size();
    }

    /// Its quaking blocks picked again, as the ground is now, everything else going on as it was.
    private static Quake again(MusicDiscEntity disc, Quake quake) {
        Quake again = start(disc, quake);
        System.arraycopy(quake.waveAt, 0, again.waveAt, 0, quake.waveAt.length);
        System.arraycopy(quake.waveNumber, 0, again.waveNumber, 0, quake.waveNumber.length);
        again.cosmicRadius = quake.cosmicRadius;
        again.cosmicRadiusO = quake.cosmicRadiusO;
        again.nearness = quake.nearness;
        QUAKES.put(disc.getId(), again);
        // (those that aren't quaking any more go back into the terrain)
        for (Block block : quake.blocks) if (!again.quaking.containsKey(block.pos().asLong())) HIDDEN.remove(block.pos().asLong());
        dirty(disc.level(), quake);
        return again;
    }

    /// Whether this block is still there, with nothing built over it.
    private static boolean there(Level level, BlockPos pos, BlockState state) {
        return level.getBlockState(pos) == state && level.getBlockState(pos.above()).isAir();
    }

    /// A disc's quaking blocks picked (before: as they were until now, if they are being picked again).
    private static Quake start(MusicDiscEntity disc, Quake before) {
        Quake quake = new Quake();
        Level level = disc.level();
        BlockPos at = before == null ? disc.blockPosition() : before.at;
        quake.at = at;
        RandomSource random = RandomSource.create(disc.getId() * 31L + level.getGameTime());
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                if (dx * dx + dz * dz > RADIUS * RADIUS + 1) continue;
                BlockPos pos = top(level, at, dx, dz);
                if (pos == null) continue;
                BlockState state = level.getBlockState(pos);
                Block block = new Block(pos, state, Mth.sqrt(dx * dx + dz * dz),
                        0.08F + random.nextFloat() * 0.15F, random.nextFloat() * Mth.TWO_PI,
                        0.17F + random.nextFloat() * 0.2F, random.nextFloat() * Mth.TWO_PI,
                        TURN_SPEED * (0.6F + random.nextFloat() * 0.8F), random.nextFloat() * Mth.TWO_PI,
                        COSMIC_SPEED * (0.6F + random.nextFloat() * 0.8F), random.nextFloat() * Mth.TWO_PI);
                // (one that was there already goes on moving as it did)
                Integer was = before == null ? null : before.quaking.get(pos.asLong());
                quake.blocks.add(was != null && before.blocks.get(was).state() == state ? before.blocks.get(was) : block);
            }
        }
        for (Block block : quake.blocks) HIDDEN.add(block.pos().asLong());
        quake.blocksWhole = chunksIn(level, at, RADIUS + 1);
        for (int k = 0; k < quake.blocks.size(); k++) quake.quaking.put(quake.blocks.get(k).pos().asLong(), k);
        if (before != null && !before.open.isEmpty()) {
            // (what the starfield is over: as it was, but for what changed; gone through again over the next ticks)
            for (Open open : before.open) {
                Integer index = quake.quaking.get(open.pos().asLong());
                if (!level.getBlockState(open.pos()).isAir()) quake.open.add(new Open(open.pos(), open.faces(), index == null ? -1 : index));
            }
            for (int k = 0; k < quake.blocks.size(); k++) {
                BlockPos pos = quake.blocks.get(k).pos();
                if (!before.quaking.containsKey(pos.asLong()) && before.open.stream().noneMatch(open -> open.pos().equals(pos))) quake.open.add(new Open(pos, 63, k));
            }
        } else if (!StarfieldPass.active()) findOpen(level, disc, quake, Integer.MAX_VALUE);
        dirty(level, quake);
        return quake;
    }

    /// How many slices (a block thick) of the starfield's reach are gone through a tick.
    private static final int SLICES = 4;
    /// Within this far of the disc every block is looked through (the quaking ones and past them; blocks).
    private static final int CLOSE = 13;

    /// Every whole block the starfield's sphere can reach whose sides can be seen (the quaking blocks too): the
    /// starfield is drawn over them, as much of them as is inside it. Goes through this many more slices of it, up to
    /// the end of it.
    private static void findOpen(Level level, MusicDiscEntity disc, Quake quake, int slices) {
        int reach = (int) Math.ceil(STARFIELD_REACH);
        if (quake.slice > reach) {
            quake.slice = -reach;
            quake.gathering = new ArrayList<>(quake.open.size());
            quake.gatheringAt = disc.blockPosition();
        }
        BlockPos at = quake.gatheringAt;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(), next = new BlockPos.MutableBlockPos();
        for (int n = 0; n < slices && quake.slice <= reach; n++) {
            int dx = quake.slice++;
            int far = (int) Math.sqrt(reach * reach - dx * dx);
            for (int dz = -far; dz <= far; dz++) {
                if (Math.abs(dx) > CLOSE || Math.abs(dz) > CLOSE) {
                    // Further out, only what can be seen of the ground from above and the sides
                    me.gv0id.arbalests.util.Surface.column(level, at.getX() + dx, at.getZ() + dz, (seen, state, whole, faces) -> {
                        if (whole) quake.gathering.add(new Open(seen.immutable(), faces, -1));
                    });
                    continue;
                }
                for (int dy = -CLOSE; dy <= CLOSE; dy++) {
                    pos.set(at.getX() + dx, at.getY() + dy, at.getZ() + dz);
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir() || state.getRenderShape() != RenderShape.MODEL || !state.isCollisionShapeFullBlock(level, pos)) continue;
                    int faces = 0;
                    for (net.minecraft.core.Direction side : net.minecraft.core.Direction.values()) {
                        next.setWithOffset(pos, side);
                        if (level.getBlockState(next).isAir() || quake.quaking.containsKey(next.asLong())) faces |= 1 << side.get3DDataValue();
                    }
                    if (faces == 0) continue;
                    Integer index = quake.quaking.get(pos.asLong());
                    quake.gathering.add(new Open(pos.immutable(), faces, index == null ? -1 : index));
                }
            }
        }
        if (quake.slice > reach) quake.open = quake.gathering;
    }

    /// Whether every chunk within reach (blocks, across) of at has come in.
    private static boolean chunksIn(Level level, BlockPos at, int reach) {
        for (int cx = (at.getX() - reach) >> 4; cx <= (at.getX() + reach) >> 4; cx++) {
            for (int cz = (at.getZ() - reach) >> 4; cz <= (at.getZ() + reach) >> 4; cz++) {
                if (!level.getChunkSource().hasChunk(cx, cz)) return false;
            }
        }
        return true;
    }

    /// The blocks the starfield is drawn over for a disc now (with drawn(), whose lifts the quaking ones take).
    public static List<Open> open(MusicDiscEntity disc) {
        Quake quake = QUAKES.get(disc.getId());
        return quake == null || quake.lingering >= 0 ? List.of() : quake.open;
    }

    /// How far round the disc the starfield's sphere can reach (blocks).
    private static final float STARFIELD_REACH = me.gv0id.arbalests.entity.projectile.CosmicClaim.SIZE + 1.0F;

    /// Crack k running out through the ground from at, wandering, branching now and then, each branch weaker.
    /// By column (see columnKey): how far along its crack it is from the middle (blocks) and how strong it is there.
    private static Map<Long, float[]> columns(BlockPos at, int k, RandomSource random) {
        Map<Long, float[]> columns = new HashMap<>();
        // (anywhere in its own share of the way round, so they stay spread out)
        float heading = (k + random.nextFloat()) * Mth.TWO_PI / CRACKS;
        crack(columns, random, at.getX() + 0.5F, at.getZ() + 0.5F, heading, 0.0F, 1.0F, CRACK_REACH, 0);
        return columns;
    }

    private static void crack(Map<Long, float[]> cracks, RandomSource random, float x, float z, float heading, float along, float strength, float length, int depth) {
        for (float walked = 0.0F; walked < length; walked += 0.5F) {
            x += Mth.cos(heading) * 0.5F;
            z += Mth.sin(heading) * 0.5F;
            along += 0.5F;
            heading += (random.nextFloat() - 0.5F) * CRACK_WANDER;
            // (weaker the further out)
            float here = strength * (float) Math.exp(-along / CRACK_FADE);
            long key = columnKey(Mth.floor(x), Mth.floor(z));
            float[] there = cracks.get(key);
            if (there == null || there[0] > along) cracks.put(key, new float[] {along, Math.max(here, there == null ? 0.0F : there[1])});
            // (branching most close to the disc, into short ones; further out seldom, into ones that run on far)
            float close = (float) Math.exp(-along / CRACK_NEAR);
            if (depth < 2 && random.nextFloat() < Mth.lerp(close, CRACK_BRANCHES, CRACK_BRANCHES_NEAR)) {
                float turn = (0.5F + random.nextFloat() * 0.5F) * (random.nextBoolean() ? 1.0F : -1.0F);
                crack(cracks, random, x, z, heading + turn, along, strength * CRACK_BRANCH_STRENGTH, (length - walked) * Mth.lerp(close, 0.95F, 0.08F), depth + 1);
            }
        }
    }

    private static long columnKey(int x, int z) {
        return ((long) x << 32) | (z & 0xFFFFFFFFL);
    }

    /// How far out the cracks run (blocks along them; the quaking blocks only reach RADIUS).
    public static final float CRACK_REACH = 80.0F;
    /// The cracks: how many run out, how much they wander (radians a step), the chance a step branches, how much weaker
    /// a branch is, and how far out a crack is down to a third (blocks). Their wave: how high (blocks, at most), how
    /// fast it runs out (blocks a tick), how wide it is (blocks), and how far it runs before that crack's next sets off (blocks).
    private static final int CRACKS = 7;
    /// The new ones opening up for a claimed disc's big wave.
    private static final int FRESH = 3;
    private static final float CRACK_WANDER = 0.35F;
    private static final float CRACK_BRANCHES = 0.006F;
    /// The same right by the disc, and how far out it is most of the way down to the other (blocks).
    private static final float CRACK_BRANCHES_NEAR = 0.35F;
    private static final float CRACK_NEAR = 5.0F;
    private static final float CRACK_BRANCH_STRENGTH = 0.7F;
    private static final float CRACK_FADE = 40.0F;
    private static final float CRACK_LIFT = 0.45F;
    /// The highest a crack lifts a block (blocks), and as they run back in to a claimed disc; then some (this share) jump
    /// higher than the rest: this many times as high at least and at most, and never more than this (blocks).
    private static final float CRACK_HIGHEST = 0.95F;
    private static final float CRACK_HIGHEST_PULLED = 1.05F;
    private static final float CRACK_JUMPS = 0.22F;
    private static final float CRACK_JUMP_LEAST = 1.35F;
    private static final float CRACK_JUMP_MOST = 1.8F;
    private static final float CRACK_JUMP_HIGHEST = 1.9F;

    /// How high a block really comes up, that this wave lifts this high (pulled: how far they have turned round, 0 to 1).
    private static float risen(BlockPos pos, Wave run, float lift, float pulled) {
        float big = run.big();
        if (pulled <= 0.0F) return Math.min(CRACK_HIGHEST, lift);
        float picked = picked(pos, run.id()) / CRACK_JUMPS;
        boolean jumps = picked < 1.0F;
        float times = jumps ? Mth.lerp(picked, CRACK_JUMP_LEAST, CRACK_JUMP_MOST) : 1.0F;
        return Math.min(Mth.lerp(pulled, CRACK_HIGHEST, jumps ? CRACK_JUMP_HIGHEST : CRACK_HIGHEST_PULLED) * big, lift * big * Mth.lerp(pulled, 1.0F, times));
    }
    private static final float CRACK_SPEED = 0.6F;
    private static final float CRACK_WIDTH = 1.2F;
    private static final float CRACK_REPEAT = 84.0F;
    /// How far a crack's waves get ahead of their time or behind it (blocks), so they don't come in turn like clockwork.
    private static final float CRACK_UNEVEN = 4.0F;

    private static void unhide(Level level, Quake quake) {
        for (Block block : quake.blocks) HIDDEN.remove(block.pos().asLong());
        dirty(level, quake);
    }

    private static void dirty(Level level, Quake quake) {
        if (quake.blocks.isEmpty()) return;
        int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, y1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
        for (Block block : quake.blocks) {
            BlockPos p = block.pos();
            x0 = Math.min(x0, p.getX()); y0 = Math.min(y0, p.getY()); z0 = Math.min(z0, p.getZ());
            x1 = Math.max(x1, p.getX()); y1 = Math.max(y1, p.getY()); z1 = Math.max(z1, p.getZ());
        }
        //? if >=26.2 {
        /*Minecraft.getInstance().level.setSectionRangeDirty((x0 - 1) >> 4, (y0 - 1) >> 4, (z0 - 1) >> 4, (x1 + 1) >> 4, (y1 + 1) >> 4, (z1 + 1) >> 4);
        *///?} else {
        Minecraft.getInstance().levelRenderer.setBlocksDirty(x0, y0, z0, x1, y1, z1);
        //?}
    }
}
