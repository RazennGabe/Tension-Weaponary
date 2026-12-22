package me.gv0id.arbalests.client.particles;

//? if >=1.21.11 {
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
            collector.submitCustomGeometry(new PoseStack(), ClientCompat.translucent(TextureAtlas.LOCATION_PARTICLES), (pose, vertexConsumer) -> {
                for (ArbParticle particle : this.particles) {
                    particle.render(vertexConsumer, this.camera, this.tickDelta);
                }
            });
        }

        @Override
        public void clear() {
        }
    }
}
*///?}
