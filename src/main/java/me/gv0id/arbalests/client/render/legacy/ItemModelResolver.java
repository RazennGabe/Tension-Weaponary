package me.gv0id.arbalests.client.render.legacy;

//? if <1.21.2 {
/*import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/// 1.21.1 stand-in for vanilla's item model resolver (fills an ItemStackRenderState).
public class ItemModelResolver {
    public void updateForNonLiving(ItemStackRenderState state, ItemStack stack, ItemDisplayContext context, Entity entity) {
        state.stack = stack;
        state.context = context;
        state.level = entity.level();
        state.seed = entity.getId();
    }
}
*///?}
