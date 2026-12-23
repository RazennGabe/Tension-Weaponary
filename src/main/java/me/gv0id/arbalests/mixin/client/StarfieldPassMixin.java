package me.gv0id.arbalests.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
//? if <26.2 {
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}

/// The Cosmic Disc's starfield, once the terrain is drawn and before any entity is (see StarfieldPass; up to 26.1).
//? if >=26.2 {
/*@Mixin(net.minecraft.client.Minecraft.class)
public class StarfieldPassMixin {
}
*///?} else {
@Mixin(net.minecraft.client.renderer.LevelRenderer.class)
public class StarfieldPassMixin {
    // (partial ticks, false: standing still while the game is frozen, as the discs do; it went back and forth over the same tick)
    //? if >=1.21.9 {
    /*//? if >=26.1 {
    /^@Inject(method = "renderLevel", at = @At("HEAD"))
    private void arbalests$projection(com.mojang.blaze3d.resource.GraphicsResourceAllocator allocator, net.minecraft.client.DeltaTracker delta, boolean outline, net.minecraft.client.renderer.state.level.CameraRenderState camera,
                                      org.joml.Matrix4fc view, com.mojang.blaze3d.buffers.GpuBufferSlice fog, org.joml.Vector4f fogColour, boolean sky, net.minecraft.client.renderer.chunk.ChunkSectionsToRender chunks, CallbackInfo ci) {
        me.gv0id.arbalests.client.render.StarfieldPass.projection(camera.projectionMatrix);
    }
    ^///?} else {
    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void arbalests$projection(com.mojang.blaze3d.resource.GraphicsResourceAllocator allocator, net.minecraft.client.DeltaTracker delta, boolean outline, net.minecraft.client.Camera camera,
                                      org.joml.Matrix4f view, org.joml.Matrix4f projection, org.joml.Matrix4f culling, com.mojang.blaze3d.buffers.GpuBufferSlice fog, org.joml.Vector4f fogColour, boolean sky, CallbackInfo ci) {
        me.gv0id.arbalests.client.render.StarfieldPass.projection(projection);
    }
    //?}

    @Inject(method = "submitEntities", at = @At("HEAD"))
    private void arbalests$starfield(CallbackInfo ci) {
        net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
        me.gv0id.arbalests.client.render.StarfieldPass.render(minecraft.gameRenderer.getMainCamera(), minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false));
    }
    *///?} else if >=1.21.2 {
    //? if >=1.21.6 {
    /*@Inject(method = "renderLevel", at = @At("HEAD"))
    private void arbalests$projection(com.mojang.blaze3d.resource.GraphicsResourceAllocator allocator, net.minecraft.client.DeltaTracker delta, boolean outline, net.minecraft.client.Camera camera,
                                      org.joml.Matrix4f view, org.joml.Matrix4f projection, com.mojang.blaze3d.buffers.GpuBufferSlice fog, org.joml.Vector4f fogColour, boolean sky, CallbackInfo ci) {
        me.gv0id.arbalests.client.render.StarfieldPass.projection(projection);
    }
    *///?}

    @Inject(method = "renderEntities", at = @At("HEAD"))
    private void arbalests$starfield(com.mojang.blaze3d.vertex.PoseStack poseStack, net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers, net.minecraft.client.Camera camera,
                                     net.minecraft.client.DeltaTracker delta, java.util.List<net.minecraft.world.entity.Entity> entities, CallbackInfo ci) {
        me.gv0id.arbalests.client.render.StarfieldPass.render(camera, delta.getGameTimeDeltaPartialTick(false));
    }
    //?} else {
    /*@Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;applyModelViewMatrix()V", ordinal = 0, shift = At.Shift.AFTER))
    private void arbalests$starfield(net.minecraft.client.DeltaTracker delta, boolean outline, net.minecraft.client.Camera camera, net.minecraft.client.renderer.GameRenderer gameRenderer,
                                     net.minecraft.client.renderer.LightTexture lightTexture, org.joml.Matrix4f view, org.joml.Matrix4f projection, CallbackInfo ci) {
        me.gv0id.arbalests.client.render.StarfieldPass.render(camera, delta.getGameTimeDeltaPartialTick(false));
    }
    *///?}
}
//?}
