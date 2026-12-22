package me.gv0id.arbalests.client.render.legacy;

//? if <1.21.2 {
/*import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/// 1.21.1 stand-in for vanilla's item render state: just remembers what to draw.
public class ItemStackRenderState {
    ItemStack stack = ItemStack.EMPTY;
    ItemDisplayContext context = ItemDisplayContext.NONE;
    @Nullable Level level;
    int seed;

    public boolean isEmpty() {
        return this.stack.isEmpty();
    }

    public void render(com.mojang.blaze3d.vertex.PoseStack poseStack, net.minecraft.client.renderer.MultiBufferSource buffers, int light, int overlay) {
        net.minecraft.client.Minecraft.getInstance().getItemRenderer()
                .renderStatic(this.stack, this.context, light, overlay, poseStack, buffers, this.level, this.seed);
    }
}
*///?}
