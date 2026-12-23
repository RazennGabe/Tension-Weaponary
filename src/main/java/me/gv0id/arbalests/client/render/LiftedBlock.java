package me.gv0id.arbalests.client.render;

//? if <26.1 {
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
//?}

/// A block of the ground lifted up out of it, lit just as the terrain round it is: each side by the light on it, shaded
/// as the terrain's sides are, with its soft shadows (drawn like an item, all one light, it stood out from the ground).
public final class LiftedBlock {
    private LiftedBlock() {
    }

    //? if >=26.1 && <26.2 {
    /*/// Draws the block at pos (the pose at its corner, where it is lifted to), as the game draws a block being moved.
    public static void draw(net.minecraft.client.multiplayer.ClientLevel level, net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state,
                            com.mojang.blaze3d.vertex.PoseStack poseStack, net.minecraft.client.renderer.MultiBufferSource buffers) {
        net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
        net.minecraft.client.renderer.block.MovingBlockRenderState moving = new net.minecraft.client.renderer.block.MovingBlockRenderState();
        moving.randomSeedPos = pos;
        moving.blockPos = pos.above();
        moving.blockState = state;
        moving.biome = level.getBiome(pos);
        moving.cardinalLighting = level.cardinalLighting();
        moving.lightEngine = level.getLightEngine();
        new net.minecraft.client.renderer.block.ModelBlockRenderer(true, false, minecraft.getBlockColors()).tesselateBlock((x, y, z, quad, instance) -> {
            poseStack.pushPose();
            poseStack.translate(x, y, z);
            buffers.getBuffer(switch (quad.materialInfo().layer()) {
                case SOLID -> net.minecraft.client.renderer.rendertype.RenderTypes.solidMovingBlock();
                case CUTOUT -> net.minecraft.client.renderer.rendertype.RenderTypes.cutoutMovingBlock();
                case TRANSLUCENT -> net.minecraft.client.renderer.rendertype.RenderTypes.translucentMovingBlock();
            }).putBakedQuad(poseStack.last(), quad, instance);
            poseStack.popPose();
        }, 0.0F, 0.0F, 0.0F, moving, moving.blockPos, state, minecraft.getModelManager().getBlockStateModelSet().get(state), state.getSeed(pos));
    }
    *///?}

    //? if <26.1 {
    /// Draws the block at pos (the pose at its corner, where it is lifted to).
    public static void draw(BlockAndTintGetter level, BlockPos pos, BlockState state, PoseStack poseStack, MultiBufferSource buffers) {
        BlockRenderDispatcher blocks = Minecraft.getInstance().getBlockRenderer();
        com.mojang.blaze3d.vertex.VertexConsumer out = buffers.getBuffer(ItemBlockRenderTypes.getMovingBlockRenderType(state));
        BlockAndTintGetter raised = new Raised(level, pos);
        //? if >=1.21.5 {
        /*blocks.getModelRenderer().tesselateBlock(raised, blocks.getBlockModel(state).collectParts(RandomSource.create(state.getSeed(pos))), state, pos, poseStack, out, true, OverlayTexture.NO_OVERLAY);
        *///?} else {
        blocks.getModelRenderer().tesselateBlock(raised, blocks.getBlockModel(state), state, pos, poseStack, out, true, RandomSource.create(), state.getSeed(pos), OverlayTexture.NO_OVERLAY);
        //?}
    }

    /// The level as a block lifted out of the ground sees it. A side of it that is open to the air anyway is lit by just
    /// what is there, as in the terrain; one that was buried comes up into the air, and sees beside and below it what is a
    /// block further up (not as if still buried).
    private static final class Raised implements BlockAndTintGetter {
        private final BlockAndTintGetter level;
        private final BlockPos pos;
        /// The side being drawn, and whether it was buried.
        private Direction side;
        private boolean buried;

        private Raised(BlockAndTintGetter level, BlockPos pos) {
            this.level = level;
            this.pos = pos.immutable();
        }

        private BlockPos seen(BlockPos at) {
            return this.buried && at.getY() <= this.pos.getY() && !at.equals(this.pos) ? at.above() : at;
        }

        /// Which side of the block is up against there (null: none).
        private Direction beside(BlockPos at) {
            if (at.distManhattan(this.pos) != 1) return null;
            for (Direction way : Direction.values()) {
                if (at.getX() - this.pos.getX() == way.getStepX() && at.getY() - this.pos.getY() == way.getStepY() && at.getZ() - this.pos.getZ() == way.getStepZ()) return way;
            }
            return null;
        }

        @Override
        public float getShade(Direction side, boolean shaded) {
            return this.level.getShade(side, shaded);
        }

        @Override
        public LevelLightEngine getLightEngine() {
            return this.level.getLightEngine();
        }

        @Override
        public int getBrightness(LightLayer layer, BlockPos at) {
            return this.level.getBrightness(layer, this.seen(at));
        }

        @Override
        public int getBlockTint(BlockPos at, ColorResolver resolver) {
            return this.level.getBlockTint(at, resolver);
        }

        @Override
        public BlockEntity getBlockEntity(BlockPos at) {
            return null;
        }

        @Override
        public BlockState getBlockState(BlockPos at) {
            // (each side starts with a look at what is against it, to tell whether it shows: they all do)
            Direction way = this.beside(at);
            if (way != null && way != this.side) {
                this.side = way;
                this.buried = this.level.getBlockState(at).isSolidRender(
                        //? if <1.21.2 {
                        /*this.level, at
                        *///?}
                );
                return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
            }
            return this.level.getBlockState(this.seen(at));
        }

        @Override
        public FluidState getFluidState(BlockPos at) {
            return this.level.getFluidState(this.seen(at));
        }

        @Override
        public int getHeight() {
            return this.level.getHeight();
        }

        //? if >=1.21.2 {
        @Override
        public int getMinY() {
            return this.level.getMinY();
        }
        //?} else {
        /*@Override
        public int getMinBuildHeight() {
            return this.level.getMinBuildHeight();
        }
        *///?}
    }
    //?}
}
