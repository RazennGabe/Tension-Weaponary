package me.gv0id.arbalests.mixin.client;

import me.gv0id.arbalests.client.render.CameraShake;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/// Adds CameraShake to the camera's rotation (only what is seen; the player's aim is untouched).
@Mixin(Camera.class)
public class CameraMixin {
    @ModifyVariable(method = "setRotation", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float arbalests$shakeYaw(float yRot) {
        return yRot + CameraShake.offset(0);
    }

    @ModifyVariable(method = "setRotation", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private float arbalests$shakePitch(float xRot) {
        return xRot + CameraShake.offset(1);
    }
}
