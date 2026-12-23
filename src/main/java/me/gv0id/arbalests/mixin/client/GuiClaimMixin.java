package me.gv0id.arbalests.mixin.client;

import me.gv0id.arbalests.client.render.ClaimOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/// The green of a Cosmic Disc being claimed, over the world but under the rest of the screen (see ClaimOverlay): with
/// the camera's overlays (a pumpkin's, the vignette) on 26.1 on, before the whole screen before that.
//? if >=26.3 {
/*@Mixin(net.minecraft.client.gui.Hud.class)
*///?} else {
@Mixin(net.minecraft.client.gui.Gui.class)
//?}
public class GuiClaimMixin {
    //? if >=26.4 {
    /*@Inject(method = "extractCameraOverlays", at = @At("HEAD"))
    private void arbalests$claimGreen(net.minecraft.client.gui.GuiGraphicsExtractor graphics, CallbackInfo ci) {
        ClaimOverlay.render(graphics, net.minecraft.client.Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false));
    }
    *///?} else if >=26.1 {
    /*@Inject(method = "extractCameraOverlays", at = @At("HEAD"))
    private void arbalests$claimGreen(net.minecraft.client.gui.GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker delta, CallbackInfo ci) {
        ClaimOverlay.render(graphics, delta.getGameTimeDeltaPartialTick(false));
    }
    *///?} else {
    @Inject(method = "render", at = @At("HEAD"))
    private void arbalests$claimGreen(net.minecraft.client.gui.GuiGraphics graphics, net.minecraft.client.DeltaTracker delta, CallbackInfo ci) {
        ClaimOverlay.render(graphics, delta.getGameTimeDeltaPartialTick(false));
    }
    //?}
}
