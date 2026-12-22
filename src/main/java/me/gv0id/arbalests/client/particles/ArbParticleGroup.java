package me.gv0id.arbalests.client.particles;

//? if >=1.21.9 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import me.gv0id.arbalests.client.render.ClientCompat;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.state.ParticleGroupRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import java.util.List;

/// Draws {@link ArbParticle}s, whose geometry is not limited to single camera facing quads. Registered in
/// ParticleEngine by ParticleEngineMixin.
public class ArbParticleGroup extends ParticleGroup<ArbParticle> {
    public static final ParticleRenderType TYPE = new ParticleRenderType("ARBALESTS");

    public ArbParticleGroup(ParticleEngine engine) {
        super(engine);
    }

    @Override
    public ParticleGroupRenderState extractRenderState(Frustum frustum, Camera camera, float tickDelta) {
        return new State(List.copyOf(this.particles), camera, tickDelta);
    }

    record State(List<ArbParticle> particles, Camera camera, float tickDelta) implements ParticleGroupRenderState {
        @Override
        public void submit(SubmitNodeCollector collector, CameraRenderState cameraState) {
            if (this.particles.isEmpty()) return;
            // Cosmic particles go through the end-portal shader unless a shader pack wants the baked textures
            boolean shader = CosmicParticles.useShader();
            boolean anyCosmic = false;
            boolean anyPlain = false;
            for (ArbParticle particle : this.particles) {
                if (shader && particle.isCosmic()) anyCosmic = true;
                else anyPlain = true;
            }
            if (anyPlain) {
                collector.submitCustomGeometry(new PoseStack(), ClientCompat.translucent(TextureAtlas.LOCATION_PARTICLES), (pose, vertexConsumer) -> {
                    for (ArbParticle particle : this.particles) {
                        if (!(shader && particle.isCosmic())) particle.render(vertexConsumer, this.camera, this.tickDelta);
                    }
                });
            }
            if (anyCosmic) {
                collector.submitCustomGeometry(new PoseStack(), ClientCompat.endCutout(TextureAtlas.LOCATION_PARTICLES), (pose, vertexConsumer) -> {
                    for (ArbParticle particle : this.particles) {
                        if (particle.isCosmic()) particle.render(vertexConsumer, this.camera, this.tickDelta);
                    }
                });
            }
        }

        @Override
        public void clear() {
        }
    }
}
*///?}
