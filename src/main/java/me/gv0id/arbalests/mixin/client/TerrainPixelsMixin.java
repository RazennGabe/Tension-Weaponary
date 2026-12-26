package me.gv0id.arbalests.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
//? if <26.2 {
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}

/// The second picture the terrain is drawn into beside its colour, for the Cosmic Disc's starfield (see TerrainPixels, which
/// also does without: none of this has to work).
//? if >=26.2 {
/*@Mixin(net.minecraft.client.Minecraft.class)
public class TerrainPixelsMixin {
}
*///?} else if >=1.21.6 {
/*@Mixin(net.minecraft.client.renderer.chunk.ChunkSectionsToRender.class)
public class TerrainPixelsMixin {
    @Inject(method = "renderGroup", require = 0, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lcom/mojang/blaze3d/systems/CommandEncoder;createRenderPass(Ljava/util/function/Supplier;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalInt;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalDouble;)Lcom/mojang/blaze3d/systems/RenderPass;"))
    private void arbalests$begin(CallbackInfo ci, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup group) {
        if (group == net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup.OPAQUE) me.gv0id.arbalests.client.render.TerrainPixels.begin(true);
    }

    @Inject(method = "renderGroup", require = 0, at = @At("RETURN"))
    private void arbalests$end(CallbackInfo ci) {
        me.gv0id.arbalests.client.render.TerrainPixels.end();
    }
}
*///?} else {
@Mixin(net.minecraft.client.renderer.LevelRenderer.class)
public class TerrainPixelsMixin {
    //? if >=1.21.5 {
    /*@Inject(method = "renderSectionLayer", require = 0, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lcom/mojang/blaze3d/systems/CommandEncoder;createRenderPass(Lcom/mojang/blaze3d/textures/GpuTexture;Ljava/util/OptionalInt;Lcom/mojang/blaze3d/textures/GpuTexture;Ljava/util/OptionalDouble;)Lcom/mojang/blaze3d/systems/RenderPass;"))
    *///?} else {
    @Inject(method = "renderSectionLayer", require = 0, at = @At("HEAD"))
    //?}
    private void arbalests$begin(net.minecraft.client.renderer.RenderType layer, double x, double y, double z, org.joml.Matrix4f view, org.joml.Matrix4f projection, CallbackInfo ci) {
        boolean first = layer == net.minecraft.client.renderer.RenderType.solid();
        if (first || layer == net.minecraft.client.renderer.RenderType.cutoutMipped() || layer == net.minecraft.client.renderer.RenderType.cutout()) me.gv0id.arbalests.client.render.TerrainPixels.begin(first);
    }

    @Inject(method = "renderSectionLayer", require = 0, at = @At("RETURN"))
    private void arbalests$end(CallbackInfo ci) {
        me.gv0id.arbalests.client.render.TerrainPixels.end();
    }
}
//?}
