package me.gv0id.arbalests.util;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/// What of the ground can be seen from above and from the sides, column by column (from the heightmap: far less work than
/// looking through every block).
public final class Surface {
    /// How far down from the top of a column its open side is followed (blocks).
    private static final int DEEP = 24;

    private Surface() {
    }

    public interface Seen {
        /// A block that can be seen (pos changes after): whole, a full block, faces its sides open to the air (a bit for
        /// each Direction, by its 3D data value); or not whole, faces 0 (plants and such).
        void block(BlockPos pos, BlockState state, boolean whole, int faces);
    }

    private static int top(Level level, int x, int z) {
        return level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
    }

    /// The seen blocks of a column, from its top down to the lowest of the ones next to it. Nothing where this client
    /// doesn't have the chunk.
    public static void column(Level level, int x, int z, Seen seen) {
        if (!level.getChunkSource().hasChunk(x >> 4, z >> 4)) return;
        int top = top(level, x, z);
        int north = top(level, x, z - 1), south = top(level, x, z + 1), west = top(level, x - 1, z), east = top(level, x + 1, z);
        int low = Math.min(Math.min(north, south), Math.min(west, east));
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean ground = false, covered = false;
        for (int y = top - 1; y >= top - DEEP && (!ground || y >= low); y--) {
            BlockState state = level.getBlockState(pos.set(x, y, z));
            boolean whole = !state.isAir() && state.isCollisionShapeFullBlock(level, pos);
            if (!state.isAir() && state.getRenderShape() == RenderShape.MODEL) {
                // (up, north, south, west, east)
                int open = !whole ? 0 : (covered ? 0 : 2) | (north <= y ? 4 : 0) | (south <= y ? 8 : 0) | (west <= y ? 16 : 0) | (east <= y ? 32 : 0);
                if (!whole || open != 0) seen.block(pos, state, whole, open);
            }
            covered = whole;
            ground |= whole;
        }
    }
}
