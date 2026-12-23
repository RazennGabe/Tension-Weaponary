package me.gv0id.arbalests.client.render;

//? if <1.21.9 {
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

    //? if <1.21.9 {
    /// Draws the block at pos (the pose at its corner, where it is lifted to).
    public static void draw(BlockAndTintGetter level, BlockPos pos, BlockState state, PoseStack poseStack, MultiBufferSource buffers) {
        BlockRenderDispatcher blocks = Minecraft.getInstance().getBlockRenderer();
        com.mojang.blaze3d.vertex.VertexConsumer out = buffers.getBuffer(ItemBlockRenderTypes.getMovingBlockRenderType(state));
        BlockAndTintGetter raised = new Raised(level, pos);
        //? if >=1.21.5 {
        /*blocks.getModelRenderer().tesselateBlock(raised, blocks.getBlockModel(state).collectParts(RandomSource.create(state.getSeed(pos))), state, pos, poseStack, out, false, OverlayTexture.NO_OVERLAY);
        *///?} else {
        blocks.getModelRenderer().tesselateBlock(raised, blocks.getBlockModel(state), state, pos, poseStack, out, false, RandomSource.create(), state.getSeed(pos), OverlayTexture.NO_OVERLAY);
        //?}
    }

    /// The level as a block lifted out of the ground sees it: beside and below it, what is a block further up (its top is
    /// lit as it was in the ground, its sides by the air they come up into, not as if still buried).
    private record Raised(BlockAndTintGetter level, BlockPos pos) implements BlockAndTintGetter {
        private BlockPos seen(BlockPos at) {
            return at.getY() <= this.pos.getY() && !at.equals(this.pos) ? at.above() : at;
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
