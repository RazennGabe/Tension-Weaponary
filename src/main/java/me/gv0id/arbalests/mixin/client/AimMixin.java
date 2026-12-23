package me.gv0id.arbalests.mixin.client;

import me.gv0id.arbalests.client.render.QuakingGround;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/// Blocks lifted round a waiting Cosmic Disc are aimed at where they are seen (see QuakingGround).
//? if >=26.1 {
/*@Mixin(Minecraft.class)
*///?} else {
@Mixin(net.minecraft.client.renderer.GameRenderer.class)
//?}
public class AimMixin {
    @Inject(method = "pick(F)V", at = @At("TAIL"))
    private void arbalests$lifted(float partialTick, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        net.minecraft.world.entity.Entity viewer = minecraft.getCameraEntity();
        if (viewer == null || minecraft.player == null || minecraft.level == null) return;
        minecraft.hitResult = QuakingGround.aimed(minecraft.hitResult, viewer.getEyePosition(partialTick), viewer.getViewVector(partialTick), minecraft.player.blockInteractionRange());
    }
}
