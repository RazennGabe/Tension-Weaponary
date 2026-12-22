package me.gv0id.arbalests.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/// A Cosmic Compass is a recovery compass that points to where its Cosmic Disc was made instead of to the last death
/// (in the End; anywhere else it spins, the target being in another dimension).
//? if >=1.21.11 {
/*@Mixin(net.minecraft.client.renderer.item.properties.numeric.CompassAngleState.class)
public class RecoveryCompassMixin {
    @WrapOperation(method = "calculate", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/item/properties/numeric/CompassAngleState$CompassTarget;get(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/ItemOwner;)Lnet/minecraft/core/GlobalPos;"))
    private GlobalPos arbalests$cosmicCompass(net.minecraft.client.renderer.item.properties.numeric.CompassAngleState.CompassTarget target,
                                              ClientLevel level, ItemStack stack, net.minecraft.world.entity.ItemOwner owner, Operation<GlobalPos> original) {
        GlobalPos cosmic = me.gv0id.arbalests.entity.projectile.CosmicDiscs.cosmicCompassTarget(stack);
        return cosmic != null ? cosmic : original.call(target, level, stack, owner);
    }
}
*///?} else if >=1.21.4 {
@Mixin(net.minecraft.client.renderer.item.properties.numeric.CompassAngleState.class)
public class RecoveryCompassMixin {
    @WrapOperation(method = "calculate", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/item/properties/numeric/CompassAngleState$CompassTarget;get(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/core/GlobalPos;"))
    private GlobalPos arbalests$cosmicCompass(net.minecraft.client.renderer.item.properties.numeric.CompassAngleState.CompassTarget target,
                                              ClientLevel level, ItemStack stack, net.minecraft.world.entity.Entity entity, Operation<GlobalPos> original) {
        GlobalPos cosmic = me.gv0id.arbalests.entity.projectile.CosmicDiscs.cosmicCompassTarget(stack);
        return cosmic != null ? cosmic : original.call(target, level, stack, entity);
    }
}
//?} else {
/*@Mixin(net.minecraft.client.renderer.item.CompassItemPropertyFunction.class)
public class RecoveryCompassMixin {
    @WrapOperation(method = "getCompassRotation", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/item/CompassItemPropertyFunction$CompassTarget;getPos(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/core/GlobalPos;"))
    private GlobalPos arbalests$cosmicCompass(net.minecraft.client.renderer.item.CompassItemPropertyFunction.CompassTarget target,
                                              ClientLevel level, ItemStack stack, net.minecraft.world.entity.Entity entity, Operation<GlobalPos> original) {
        GlobalPos cosmic = me.gv0id.arbalests.entity.projectile.CosmicDiscs.cosmicCompassTarget(stack);
        return cosmic != null ? cosmic : original.call(target, level, stack, entity);
    }
}
*///?}
