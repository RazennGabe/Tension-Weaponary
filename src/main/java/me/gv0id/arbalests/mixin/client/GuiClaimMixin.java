package me.gv0id.arbalests.mixin.client;

import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
//? if <26.1 {
import me.gv0id.arbalests.client.render.ClaimOverlay;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}

/// The green of a Cosmic Disc being claimed, over the world but under the rest of the screen (see ClaimOverlay; not on
/// 26.1 and later yet).
@Mixin(Gui.class)
public class GuiClaimMixin {
    //? if <26.1 {
    @Inject(method = "render", at = @At("HEAD"))
    private void arbalests$claimGreen(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
        ClaimOverlay.render(graphics, delta.getGameTimeDeltaPartialTick(false));
    }
    //?}
}
