package me.gv0id.arbalests.mixin.client;

//? if <1.21.4 {
/*import com.mojang.blaze3d.vertex.PoseStack;
import me.gv0id.arbalests.client.render.item.LegacyItemModels;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/// Draws this mod's items from their item model definitions on 1.21.1 (see LegacyItemModels).
@Mixin(ItemRenderer.class)
public class ItemRendererMixin {
    @Inject(method = "getModel", at = @At("HEAD"))
    private void arbalests$captureHolder(ItemStack stack, @Nullable Level level, @Nullable LivingEntity entity, int seed,
                                        CallbackInfoReturnable<BakedModel> cir) {
        LegacyItemModels.capture(stack, level, entity, seed);
    }

    @Inject(method = "render(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IILnet/minecraft/client/resources/model/BakedModel;)V",
            at = @At("HEAD"), cancellable = true)
    private void arbalests$renderDefinition(ItemStack stack, ItemDisplayContext context, boolean leftHand, PoseStack poseStack,
                                            MultiBufferSource buffers, int light, int overlay, BakedModel model, CallbackInfo ci) {
        // A Cosmic Disc is drawn through the cosmic shader everywhere (in hand, in the inventory)
        if (me.gv0id.arbalests.entity.projectile.CosmicDiscs.is(stack) && me.gv0id.arbalests.client.particles.CosmicParticles.useShader()) {
            MultiBufferSource base = buffers;
            net.minecraft.client.renderer.RenderType cosmic = me.gv0id.arbalests.client.render.ClientCompat.endCutout(
                    net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS);
            buffers = type -> base.getBuffer(cosmic);
        }
        if (!stack.isEmpty() && LegacyItemModels.render(stack, context, leftHand, poseStack, buffers, light, overlay)) {
            ci.cancel();
        }
    }
}
*///?} else {
import org.spongepowered.asm.mixin.Mixin;

/// Item model definitions exist from 1.21.4 on: nothing to change.
@Mixin(net.minecraft.client.Minecraft.class)
public class ItemRendererMixin {
}
//?}
