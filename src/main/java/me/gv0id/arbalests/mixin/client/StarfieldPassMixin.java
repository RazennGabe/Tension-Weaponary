package me.gv0id.arbalests.mixin.client;

import org.spongepowered.asm.mixin.Mixin;

//? if <1.21.2 {
/*import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/// The Cosmic Disc's starfield, once the terrain is drawn and before any entity is (see StarfieldPass).
@Mixin(net.minecraft.client.renderer.LevelRenderer.class)
public class StarfieldPassMixin {
    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;applyModelViewMatrix()V", ordinal = 0, shift = At.Shift.AFTER))
    private void arbalests$starfield(net.minecraft.client.DeltaTracker delta, boolean outline, net.minecraft.client.Camera camera, net.minecraft.client.renderer.GameRenderer gameRenderer,
                                     net.minecraft.client.renderer.LightTexture lightTexture, org.joml.Matrix4f view, org.joml.Matrix4f projection, CallbackInfo ci) {
        // (false: standing still while the game is frozen, as the discs do; it went back and forth over the same tick)
        me.gv0id.arbalests.client.render.StarfieldPass.render(camera, delta.getGameTimeDeltaPartialTick(false));
    }
}
*///?} else {
/// (only on 1.21.1 for now)
@Mixin(net.minecraft.client.Minecraft.class)
public class StarfieldPassMixin {
}
//?}
