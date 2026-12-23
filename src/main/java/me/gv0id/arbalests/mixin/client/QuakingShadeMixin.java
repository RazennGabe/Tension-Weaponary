package me.gv0id.arbalests.mixin.client;

import me.gv0id.arbalests.client.render.QuakingGround;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/// The blocks of quaking ground taken out of the terrain (see RenderRegionMixin; all of them full blocks) still shade it
/// as they would standing there: without that the ground round them lost its soft shadows, with a seam where they began.
@Mixin(BlockBehaviour.BlockStateBase.class)
public class QuakingShadeMixin {
    @Unique
    private static boolean arbalests$takenOut(BlockGetter level, BlockPos pos) {
        //? if >=1.21.6 {
        /*return !QuakingGround.HIDDEN.isEmpty() && level instanceof net.minecraft.client.renderer.chunk.RenderSectionRegion && QuakingGround.HIDDEN.contains(pos.asLong());
        *///?} else {
        return !QuakingGround.HIDDEN.isEmpty() && level instanceof net.minecraft.client.renderer.chunk.RenderChunkRegion && QuakingGround.HIDDEN.contains(pos.asLong());
        //?}
    }

    @Inject(method = "getShadeBrightness", at = @At("HEAD"), cancellable = true)
    private void arbalests$shade(BlockGetter level, BlockPos pos, CallbackInfoReturnable<Float> cir) {
        if (arbalests$takenOut(level, pos)) cir.setReturnValue(0.2F);
    }

    //? if <1.21.2 {
    /*@Inject(method = "isViewBlocking", at = @At("HEAD"), cancellable = true)
    private void arbalests$blocksView(BlockGetter level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (arbalests$takenOut(level, pos)) cir.setReturnValue(true);
    }

    @Inject(method = "getLightBlock", at = @At("HEAD"), cancellable = true)
    private void arbalests$blocksLight(BlockGetter level, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        if (arbalests$takenOut(level, pos)) cir.setReturnValue(15);
    }
    *///?}
}
