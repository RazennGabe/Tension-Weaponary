package me.gv0id.arbalests.mixin.client;

import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.2 && <1.21.4 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.MeshData;
import me.gv0id.arbalests.client.render.RenderLayer;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.spongepowered.asm.mixin.injection.At;
*///?}

/// 1.21.2 - 1.21.3: the particle engine draws each batch with whatever shader is set, and nothing vanilla draws into
/// the CUSTOM batch's buffer, so the cosmic particles go there (see ArbParticle) and this draws that batch with the
/// end-portal shader. Empty on the other versions.
@Mixin(ParticleEngine.class)
public abstract class ParticleEngineCosmicMixin {
    //? if >=1.21.2 && <1.21.4 {
    /*@WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/BufferUploader;drawWithShader(Lcom/mojang/blaze3d/vertex/MeshData;)V"))
    private void arbalests$drawCosmic(MeshData mesh, Operation<Void> draw, @Local ParticleRenderType type) {
        if (type != ParticleRenderType.CUSTOM) {
            draw.call(mesh);
            return;
        }
        RenderType cosmic = RenderLayer.END_CUTOUT.apply(TextureAtlas.LOCATION_PARTICLES);
        cosmic.setupRenderState();
        draw.call(mesh);
        cosmic.clearRenderState();
    }
    *///?}
}
