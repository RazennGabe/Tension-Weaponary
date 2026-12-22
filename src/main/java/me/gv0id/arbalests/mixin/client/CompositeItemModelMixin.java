package me.gv0id.arbalests.mixin.client;
//? if >=1.21.2 {

import me.gv0id.arbalests.item.ModItems;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.CompositeModel;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(CompositeModel.class)
public abstract class CompositeItemModelMixin {

    @Shadow
    private final List<ItemModel> models;

    protected CompositeItemModelMixin(List<ItemModel> models) {
        this.models = models;
    }


    @Inject(
            method = "update",
            at = @At("HEAD"),
            cancellable = true
    )
    void updateInject(ItemStackRenderState state, ItemStack stack, ItemModelResolver resolver, ItemDisplayContext transformationMode, ClientLevel world,
                    //? if >=1.21.11 {
                    /*net.minecraft.world.entity.ItemOwner user,
                    *///?} else {
                    LivingEntity user,
                    //?}
                    int seed, CallbackInfo ci){
        if ( stack.is(ModItems.DEADBEAT_CROSSBOW)){
            boolean glint = stack.hasFoil();
            if (glint){
                ItemStack stk = stack.copy();
                state.ensureCapacity(this.models.size());
                int i = 0;
                for (ItemModel itemModel : this.models) {
                    if (i == 1 ){
                        stk.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                    }
                    else {
                        stk.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
                    }
                    i++;
                    itemModel.update(state, stk, resolver, transformationMode, world, user, seed);
                }
                ci.cancel();
            }
        }
    }
}
//?} else {
/*import org.spongepowered.asm.mixin.Mixin;

/// Nothing to change on this version.
@Mixin(net.minecraft.client.Minecraft.class)
public class CompositeItemModelMixin {
}
*///?}
