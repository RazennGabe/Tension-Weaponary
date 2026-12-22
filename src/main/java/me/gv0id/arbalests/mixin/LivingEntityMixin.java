package me.gv0id.arbalests.mixin;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin extends EntityMixin {
    @Shadow protected boolean jumping;
    @Shadow public abstract void jumpFromGround();

    @Shadow public abstract boolean hasEffect(Holder<MobEffect> effect);

    @Inject(
            method = "jumpFromGround",
            at = @At("HEAD")
    )
    void jumpInjectHead(CallbackInfo ci){
        this.arbalests_coyoteTime = 0;
    }

    @Invoker("getFrictionInfluencedSpeed")
    public abstract float callGetMovementSpeed(float slipperiness);


}


