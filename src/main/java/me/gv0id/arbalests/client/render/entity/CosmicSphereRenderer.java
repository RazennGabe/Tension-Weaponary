package me.gv0id.arbalests.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import me.gv0id.arbalests.client.render.ClientCompat;
import me.gv0id.arbalests.entity.effect.CosmicSphereEntity;
//? if <26.1 {
import net.minecraft.client.renderer.MultiBufferSource;
//?}
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/// Draws a CosmicSphereEntity: its spheres, and the blocks it has taken in over again, a hair bigger, through the
/// end's starfield (on the versions before 1.21.9 for now).
public class CosmicSphereRenderer extends EntityRenderer<CosmicSphereEntity, CosmicSphereRenderer.State> {
    public static class State extends EntityRenderState {
        public List<BlockPos> blocks = List.of();
        public List<BlockState> states = List.of();
        public int from, to;
        public double cx, cy, cz;
        public float radius, clearRadius;
        public boolean growing;
    }

    /// How finely the spheres are drawn (around, and from top to bottom).
    private static final int SEGMENTS = 48;
    private static final int RINGS = 24;

    /// How much bigger than the block itself its starfield copy is drawn (so it covers it).
    private static final float COVER = 1.004F;

    public CosmicSphereRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CosmicSphereEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.blocks = entity.blocks;
        state.states = entity.states;
        state.from = entity.cleared;
        state.to = entity.blocks.size();
        state.radius = entity.radius(partialTick);
        state.growing = state.radius < CosmicSphereEntity.MAX_RADIUS;
        state.clearRadius = entity.clearRadius(partialTick);
        state.cx = entity.getX();
        state.cy = entity.getY();
        state.cz = entity.getZ();
    }

    // Always drawn (its blocks reach far past its own box)
    //? if >=26.3 {
    /*@Override
    protected AABB getBoundingBoxForCulling(CosmicSphereEntity entity, float partialTick) {
        return entity.getBoundingBox().inflate(CosmicSphereEntity.MAX_RADIUS + 1.0);
    }
    *///?} else if >=1.21.2 {
    @Override
    protected AABB getBoundingBoxForCulling(CosmicSphereEntity entity) {
        return entity.getBoundingBox().inflate(CosmicSphereEntity.MAX_RADIUS + 1.0);
    }
    //?}

    @Override
    //? if >=1.21.9 {
    /*public void submit(State state, PoseStack poseStack, net.minecraft.client.renderer.SubmitNodeCollector out, net.minecraft.client.renderer.state.CameraRenderState cameraState) {
    }
    *///?} else {
    public void render(State state, PoseStack poseStack, MultiBufferSource buffers, int light) {
        MultiBufferSource starfield = type -> buffers.getBuffer(ClientCompat.endPortal());
        // The spheres themselves, their inside face showing too: the first as it grows, the second as it follows
        com.mojang.blaze3d.vertex.VertexConsumer out = buffers.getBuffer(ClientCompat.endPortal());
        if (state.growing) sphere(out, poseStack.last().pose(), state.radius);
        if (state.clearRadius > 0.0F) sphere(out, poseStack.last().pose(), state.clearRadius);
        for (int k = state.from; k < state.to && k < state.blocks.size(); k++) {
            BlockPos pos = state.blocks.get(k);
            poseStack.pushPose();
            poseStack.translate(pos.getX() + 0.5 - state.cx, pos.getY() + 0.5 - state.cy, pos.getZ() + 0.5 - state.cz);
            poseStack.scale(COVER, COVER, COVER);
            poseStack.translate(-0.5, -0.5, -0.5);
            net.minecraft.client.Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state.states.get(k), poseStack, starfield, 0xF000F0, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
    }
    //?}

    /// A sphere of radius r round the origin, both faces (so it shows from inside as well).
    private static void sphere(com.mojang.blaze3d.vertex.VertexConsumer out, org.joml.Matrix4f pose, float r) {
        for (int i = 0; i < RINGS; i++) {
            double a0 = Math.PI * i / RINGS - Math.PI / 2, a1 = Math.PI * (i + 1) / RINGS - Math.PI / 2;
            for (int j = 0; j < SEGMENTS; j++) {
                double b0 = 2 * Math.PI * j / SEGMENTS, b1 = 2 * Math.PI * (j + 1) / SEGMENTS;
                float[] p00 = point(r, a0, b0), p01 = point(r, a0, b1), p11 = point(r, a1, b1), p10 = point(r, a1, b0);
                vertex(out, pose, p00); vertex(out, pose, p01); vertex(out, pose, p11); vertex(out, pose, p10);
                vertex(out, pose, p10); vertex(out, pose, p11); vertex(out, pose, p01); vertex(out, pose, p00);
            }
        }
    }

    private static float[] point(float r, double a, double b) {
        return new float[] {(float) (r * Math.cos(a) * Math.cos(b)), (float) (r * Math.sin(a)), (float) (r * Math.cos(a) * Math.sin(b))};
    }

    private static void vertex(com.mojang.blaze3d.vertex.VertexConsumer out, org.joml.Matrix4f pose, float[] p) {
        out.addVertex(pose, p[0], p[1], p[2]);
    }
}
