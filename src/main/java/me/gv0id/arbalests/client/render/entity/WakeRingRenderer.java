package me.gv0id.arbalests.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import me.gv0id.arbalests.client.particles.AngularBoomlParticle;
import me.gv0id.arbalests.client.render.ClientCompat;
import me.gv0id.arbalests.entity.effect.WakeRingEntity;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
//? if <26.1 {
import net.minecraft.client.renderer.MultiBufferSource;
//?}
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;

/// Draws a WakeRingEntity's ring with the entities, before the water (so it shows through the water's surface).
public class WakeRingRenderer extends EntityRenderer<WakeRingEntity, WakeRingRenderer.State> {
    public static class State extends EntityRenderState {
        public AngularBoomlParticle ring;
        public float tickDelta;
    }

    public WakeRingRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(WakeRingEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.ring = entity.ring instanceof AngularBoomlParticle ring ? ring : null;
        state.tickDelta = partialTick;
    }

    @Override
    //? if >=1.21.9 {
    /*public void submit(State state, PoseStack poseStack, net.minecraft.client.renderer.SubmitNodeCollector out, net.minecraft.client.renderer.state.CameraRenderState cameraState) {
        if (state.ring == null) return;
        AngularBoomlParticle ring = state.ring;
        float tickDelta = state.tickDelta;
        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        // The ring writes camera-relative positions itself, like it does as a particle
        out.submitCustomGeometry(new PoseStack(), ClientCompat.translucent(TextureAtlas.LOCATION_PARTICLES), (pose, vertexConsumer) -> ring.render(vertexConsumer, camera, tickDelta));
    }
    *///?} else {
    public void render(State state, PoseStack poseStack, MultiBufferSource buffers, int light) {
        if (state.ring == null) return;
        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        VertexConsumer vertexConsumer = buffers.getBuffer(ClientCompat.translucent(TextureAtlas.LOCATION_PARTICLES));
        //? if <1.21.4 {
        /*// That type takes entity vertices: fill in the overlay and normal a particle doesn't write
        vertexConsumer = new EntityVertices(vertexConsumer);
        *///?}
        // The ring writes camera-relative positions itself, like it does as a particle
        state.ring.render(vertexConsumer, camera, state.tickDelta);
    }
    //?}

    //? if <1.21.4 {
    /*private record EntityVertices(VertexConsumer out) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.out.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            this.out.setColor(r, g, b, a);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            this.out.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            this.out.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            // The light comes last in a particle's vertex: finish the entity vertex
            this.out.setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
            this.out.setUv2(u, v);
            this.out.setNormal(0.0F, 1.0F, 0.0F);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    }
    *///?}
}
