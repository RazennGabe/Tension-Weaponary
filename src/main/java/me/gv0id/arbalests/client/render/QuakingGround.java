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
/// round it are taken out of the terrain (see SectionCompilerMixin) and drawn by the disc instead (see
/// MusicDiscEntityRenderer), each bobbing up a little on its own, all jumping up together with each of its shockwaves.
/// Purely visual, on this client.
public final class QuakingGround {
    /// Blocks taken out of the terrain (BlockPos#asLong), read by the threads that build chunk meshes.
    public static final Set<Long> HIDDEN = ConcurrentHashMap.newKeySet();
    private static final Map<Integer, Quake> QUAKES = new HashMap<>();

    /// How far round the disc the ground quakes (blocks), how far down from it the ground is looked for.
    private static final int RADIUS = 3;
    private static final int DEPTH = 3;
    /// A block's own bobbing (blocks, with its owner right by it) and a shockwave's jump (blocks) and length (ticks).
    private static final float JITTER = 0.07F;
    private static final float WAVE = 0.28F;
    private static final float WAVE_TICKS = 12.0F;
    /// Ticks the copies are still drawn after the blocks go back into the terrain (until its mesh is rebuilt).
    private static final int LINGER = 20;

    public record Block(BlockPos pos, BlockState state, float speed, float phase, float speed2, float phase2) {
    }

    /// A block as drawn now: where it is and how far up.
    public record Drawn(BlockPos pos, BlockState state, float lift) {
    }

    private static final class Quake {
        final List<Block> blocks = new ArrayList<>();
        int lingering = -1;
        long waveAt = Long.MIN_VALUE;
        int heardWaves = -1;
        float nearness;
    }

    private QuakingGround() {
    }

    /// Each client tick of a disc.
    public static void tick(MusicDiscEntity disc) {
        Quake quake = QUAKES.get(disc.getId());
        float nearness = disc.isAlive() && disc.isInert() && disc.isCosmicDisc() ? disc.ownerNearness() : 0.0F;
        if (nearness > 0.0F && (quake == null || quake.lingering >= 0)) {
            quake = start(disc);
            QUAKES.put(disc.getId(), quake);
        }
        if (quake == null) return;
        quake.nearness = nearness;
        int waves = disc.restingWaveCount();
        if (quake.heardWaves >= 0 && waves != quake.heardWaves) quake.waveAt = disc.level().getGameTime();
        quake.heardWaves = waves;
        if (nearness <= 0.0F && quake.lingering < 0) {
            // Owner gone off: the blocks go back into the terrain (drawn still a moment, until it is rebuilt)
            unhide(disc.level(), quake);
            quake.lingering = LINGER;
        }
        if (quake.lingering >= 0 && quake.lingering-- == 0) QUAKES.remove(disc.getId());
    }

    /// The disc is gone from this client.
    public static void forget(MusicDiscEntity disc) {
        Quake quake = QUAKES.remove(disc.getId());
        if (quake != null && quake.lingering < 0) unhide(disc.level(), quake);
    }

    /// The blocks to draw for a disc now (empty if none).
    public static List<Drawn> drawn(MusicDiscEntity disc, float partialTick) {
        Quake quake = QUAKES.get(disc.getId());
        if (quake == null) return List.of();
        float time = disc.level().getGameTime() + partialTick;
        float since = time - quake.waveAt;
        float wave = since >= 0.0F && since < WAVE_TICKS ? Mth.sin((float) Math.PI * since / WAVE_TICKS) * WAVE * (0.5F + quake.nearness) : 0.0F;
        float jitter = quake.lingering >= 0 ? 0.0F : JITTER * quake.nearness;
        List<Drawn> drawn = new ArrayList<>(quake.blocks.size());
        for (Block block : quake.blocks) {
            // Its own bobbing: two slow waves of its own, up only (down would open the ground)
            float own = 0.5F + 0.25F * Mth.sin(time * block.speed() + block.phase()) + 0.25F * Mth.sin(time * block.speed2() + block.phase2());
            drawn.add(new Drawn(block.pos(), block.state(), quake.lingering >= 0 ? 0.0F : own * jitter + wave));
        }
        return drawn;
    }

    private static Quake start(MusicDiscEntity disc) {
        Quake quake = new Quake();
        Level level = disc.level();
        BlockPos at = disc.blockPosition();
        RandomSource random = RandomSource.create(disc.getId());
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                if (dx * dx + dz * dz > RADIUS * RADIUS + 1) continue;
                // The top of the ground there: a full, plain block with air over it
                for (int dy = 0; dy >= -DEPTH; dy--) {
                    BlockPos pos = at.offset(dx, dy, dz);
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir()) continue;
                    if (state.getRenderShape() == RenderShape.MODEL && state.isSolidRender(
                            //? if <1.21.2 {
                            /*level, pos
                            *///?}
                    ) && level.getBlockState(pos.above()).isAir()) {
                        quake.blocks.add(new Block(pos.immutable(), state, 0.05F + random.nextFloat() * 0.15F, random.nextFloat() * Mth.TWO_PI,
                                0.11F + random.nextFloat() * 0.2F, random.nextFloat() * Mth.TWO_PI));
                    }
                    break;
                }
            }
        }
        for (Block block : quake.blocks) HIDDEN.add(block.pos().asLong());
        dirty(level, quake);
        return quake;
    }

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
