package me.gv0id.arbalests.mixin;

import me.gv0id.arbalests.effect.ModEffects;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MobEffectInstance.class)
public class StatusEffectInstanceMixin {

    @Unique
    LivingEntity entity;

    //? if >=1.21.11 {
    /*@Inject(method = "tickServer", at = @At("HEAD"))
    void updateInject(net.minecraft.server.level.ServerLevel level, LivingEntity entity, Runnable overwriteCallback, CallbackInfoReturnable<Boolean> cir){
    *///?} else {
    @Inject(method = "tick", at = @At("HEAD"))
    void updateInject(LivingEntity entity, Runnable overwriteCallback, CallbackInfoReturnable<Boolean> cir){
    //?}
        this.entity = entity;
    }

    @Final
    @Shadow
    private Holder<MobEffect> effect;

    @Inject(method = "tickDownDuration", at = @At("HEAD"), cancellable = true)
    //? if >=1.21.11 {
    /*void updateDurationInject(org.spongepowered.asm.mixin.injection.callback.CallbackInfo cir){
    *///?} else {
    void updateDurationInject(CallbackInfoReturnable<Integer> cir){
    //?}
        // entity is only known once update() ran; hidden effects tick without it
        if ( entity != null && effect.equals(ModEffects.STRAFE) &&
                !(
                    entity.isInWater() ||
                    entity.onGround()  ||
                    entity.isFallFlying()||
                    entity.isPassenger() ||
                    entity.isVisuallySwimming() ||
                    entity.onClimbable() ||
                    entity.isInWater()  ||
                    entity.onGround() ||
                    (entity instanceof Player player && player.getAbilities().flying)
                )
        )
        {
            cir.cancel();
        }
    }
}
