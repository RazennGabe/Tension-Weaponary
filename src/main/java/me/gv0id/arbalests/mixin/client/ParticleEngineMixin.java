package me.gv0id.arbalests.mixin.client;

import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.11 {
/*import me.gv0id.arbalests.client.particles.ArbParticleGroup;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.ParticlesRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.Map;
*///?}

/// Registers and renders {@link me.gv0id.arbalests.client.particles.ArbParticleGroup} (1.21.9+ only; empty before).
@Mixin(ParticleEngine.class)
public abstract class ParticleEngineMixin {
    //? if >=1.21.11 {
    /*@Shadow @Final private Map<ParticleRenderType, ParticleGroup<?>> particles;

    @Inject(method = "createParticleGroup", at = @At("HEAD"), cancellable = true)
    private void arbalests$createGroup(ParticleRenderType type, CallbackInfoReturnable<ParticleGroup<?>> cir) {
        if (type == ArbParticleGroup.TYPE) {
            cir.setReturnValue(new ArbParticleGroup((ParticleEngine) (Object) this));
        }
    }

    @Inject(method = "extract", at = @At("TAIL"))
    private void arbalests$extract(ParticlesRenderState state, Frustum frustum, Camera camera, float tickDelta, CallbackInfo ci) {
        ParticleGroup<?> group = this.particles.get(ArbParticleGroup.TYPE);
        if (group != null && !group.isEmpty()) {
            state.add(group.extractRenderState(frustum, camera, tickDelta));
        }
    }
    *///?}
}
