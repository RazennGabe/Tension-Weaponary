package me.gv0id.arbalests.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.gv0id.arbalests.client.render.QuakingGround;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/// Blocks of quaking ground round a waiting Cosmic Disc are left out of the terrain's mesh (the disc draws them).
@Mixin(SectionCompiler.class)
public class SectionCompilerMixin {
    //? if >=1.21.6 {
    /*@WrapOperation(method = "compile", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/chunk/RenderSectionRegion;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState arbalests$quaking(net.minecraft.client.renderer.chunk.RenderSectionRegion region, BlockPos pos, Operation<BlockState> original) {
    *///?} else {
    @WrapOperation(method = "compile", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/chunk/RenderChunkRegion;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState arbalests$quaking(net.minecraft.client.renderer.chunk.RenderChunkRegion region, BlockPos pos, Operation<BlockState> original) {
    //?}
        if (!QuakingGround.HIDDEN.isEmpty() && QuakingGround.HIDDEN.contains(pos.asLong())) return Blocks.AIR.defaultBlockState();
        return original.call(region, pos);
    }
}
