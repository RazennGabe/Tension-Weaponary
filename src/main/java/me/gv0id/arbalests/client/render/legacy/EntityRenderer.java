package me.gv0id.arbalests.client.render.legacy;

//? if <1.21.2 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/// 1.21.1 base for this mod's entity renderers, giving them the 1.21.2+ shape: create a state, fill it from the
/// entity, then render only from the state. The renderers' code is then the same on every version.
public abstract class EntityRenderer<T extends Entity, S extends EntityRenderState> extends net.minecraft.client.renderer.entity.EntityRenderer<T> {
    private static final ResourceLocation NO_TEXTURE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");

    protected EntityRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    public abstract S createRenderState();

    public void extractRenderState(T entity, S state, float partialTick) {
        state.x = Mth.lerp(partialTick, entity.xOld, entity.getX());
        state.y = Mth.lerp(partialTick, entity.yOld, entity.getY());
        state.z = Mth.lerp(partialTick, entity.zOld, entity.getZ());
        state.ageInTicks = entity.tickCount + partialTick;
        state.partialTick = partialTick;
        state.isInvisible = entity.isInvisible();
    }

    public void render(S state, PoseStack poseStack, MultiBufferSource buffers, int light) {
    }

    public Vec3 getRenderOffset(S state) {
        return Vec3.ZERO;
    }

    @Override
    public final void render(T entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        S state = this.createRenderState();
        this.extractRenderState(entity, state, partialTick);
        state.lightCoords = light;
        this.render(state, poseStack, buffers, light);
        super.render(entity, yaw, partialTick, poseStack, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return NO_TEXTURE;
    }
}
*///?}
