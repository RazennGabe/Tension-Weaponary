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

/// Draws a CosmicSphereEntity: the blocks in its shell over again, a hair bigger, through the end's starfield (on the
/// versions before 1.21.9 for now).
public class CosmicSphereRenderer extends EntityRenderer<CosmicSphereEntity, CosmicSphereRenderer.State> {
    public static class State extends EntityRenderState {
        public List<BlockPos> shell = List.of();
        public List<BlockState> states = List.of();
        public double cx, cy, cz;
    }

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
        state.shell = List.copyOf(entity.shell);
        state.states = List.copyOf(entity.states);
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
        for (int k = 0; k < state.shell.size(); k++) {
            BlockPos pos = state.shell.get(k);
            poseStack.pushPose();
            poseStack.translate(pos.getX() + 0.5 - state.cx, pos.getY() + 0.5 - state.cy, pos.getZ() + 0.5 - state.cz);
            poseStack.scale(COVER, COVER, COVER);
            poseStack.translate(-0.5, -0.5, -0.5);
            net.minecraft.client.Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state.states.get(k), poseStack, starfield, 0xF000F0, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
    }
    //?}
}
