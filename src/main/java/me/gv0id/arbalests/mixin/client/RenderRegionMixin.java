package me.gv0id.arbalests.mixin.client;

import me.gv0id.arbalests.client.render.QuakingGround;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/// Blocks of quaking ground round a waiting Cosmic Disc are air to the terrain's mesh (the disc draws them): left out,
/// and the blocks round them built as if they weren't there (their faces against them shown, so no holes open up as
/// they lift).
//? if >=1.21.6 {
/*@Mixin(net.minecraft.client.renderer.chunk.RenderSectionRegion.class)
*///?} else {
@Mixin(net.minecraft.client.renderer.chunk.RenderChunkRegion.class)
//?}
public class RenderRegionMixin {
    @Inject(method = "getBlockState", at = @At("HEAD"), cancellable = true)
    private void arbalests$quaking(BlockPos pos, CallbackInfoReturnable<BlockState> cir) {
        if (!QuakingGround.HIDDEN.isEmpty() && QuakingGround.HIDDEN.contains(pos.asLong())) cir.setReturnValue(Blocks.AIR.defaultBlockState());
    }
}
