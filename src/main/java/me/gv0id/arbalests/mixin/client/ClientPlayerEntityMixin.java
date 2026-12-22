package me.gv0id.arbalests.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.enchantment.ModEnchantments;
import me.gv0id.arbalests.mixin.PlayerEntityMixin;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;

@Mixin(LocalPlayer.class)
public abstract class ClientPlayerEntityMixin extends PlayerEntityMixin {

    @Inject(
            method = "aiStep",
            at = @At("HEAD")
    )
    void tickMovementInject(CallbackInfo ci){
        if (this.Arbalest_JumpI && !this.isSwimming()){
            this.jumpFromGround();
            this.arbalests_coyoteTime = 0;
            this.Arbalest_JumpI = false;
        }else if(this.arbalests_coyoteTime > 0 && !this.isSwimming() && !this.onGround() && this.jumping){
            this.jumpFromGround();
            this.arbalests_coyoteTime = 0;
        }
    }

    @WrapOperation(
            //? if >=1.21.11 {
            /*method = "modifyInput",
            *///?} else {
            method = "aiStep",
            //?}
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z", ordinal = 0)
    )
    private boolean tickMovementWrap(LocalPlayer instance, Operation<Boolean> original){
        ArrayList<Holder<Enchantment>> enchants = new ArrayList<>(instance.getMainHandItem().getEnchantments().keySet());
        for (Holder<Enchantment> echantment : enchants){
            if (echantment.is(ModEnchantments.STRAFE_CHARGE)){
                return false;
            }
        }
        return original.call(instance);
    }

    @WrapOperation(
            method = "canStartSprinting",
            //? if >=1.21.11 {
            /*at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isSlowDueToUsingItem()Z", ordinal = 0)
            *///?} else {
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z", ordinal = 0)
            //?}
    )
    private boolean canStartSprintingWrap(LocalPlayer instance, Operation<Boolean> original){
        ItemEnchantments itemEnchantmentsComponent = instance.getMainHandItem().getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : itemEnchantmentsComponent.entrySet()){
            if (entry.getKey().is(ModEnchantments.STRAFE_CHARGE) && entry.getIntValue() > 1){
                return false;
            }
        }
        return original.call(instance);
    }
}
