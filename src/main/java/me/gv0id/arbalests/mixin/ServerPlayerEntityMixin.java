package me.gv0id.arbalests.mixin;

import me.gv0id.arbalests.util.Compat;

import com.google.common.collect.Multimaps;
import com.mojang.authlib.GameProfile;
import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.effect.ModEffects;
import me.gv0id.arbalests.entity.attribute.ModEntityAttributes;
import me.gv0id.arbalests.entity.projectile.CustomFireBallEntity;
import me.gv0id.arbalests.entity.projectile.SnowProjectileEntity;
import me.gv0id.arbalests.registry.tag.ModEntityTypeTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerEntityMixin extends Player {

    //? if >=1.21.6 {
    /*public ServerPlayerEntityMixin(Level world, GameProfile gameProfile) {
        super(world, gameProfile);
    }
    *///?} else {
    public ServerPlayerEntityMixin(Level world, BlockPos pos, float yaw, GameProfile gameProfile) {
        super(world, pos, yaw, gameProfile);
    }
    //?}

    /// Cosmic Discs waiting for this player come back once they are somewhere safe.
    @Inject(method = "tick", at = @At("TAIL"))
    void arbalests$cosmicDiscs(CallbackInfo ci) {
        me.gv0id.arbalests.entity.projectile.CosmicDiscs.tickPlayer((ServerPlayer) (Object) this);
        me.gv0id.arbalests.util.TimeDilation.tickPlayer((ServerPlayer) (Object) this);
        // A jammed elytra works again a while after landing
        net.minecraft.world.effect.MobEffectInstance jam = this.getEffect(ModEffects.ELYTRA_JAMMED);
        if (jam != null && jam.isInfiniteDuration() && (this.onGround() || this.isInWater())) {
            this.removeEffect(ModEffects.ELYTRA_JAMMED);
            this.addEffect(new MobEffectInstance(ModEffects.ELYTRA_JAMMED, ModEffects.ELYTRA_JAM_AFTER_LANDING, 0, false, true, true));
        }
    }

    @Inject(method = "onExplosionHit", at = @At("TAIL"))
    void onExplodeResetFall(Entity entity, CallbackInfo ci){
        //? if >=26.1 {
        /*this.setIgnoreFallDamageFromCurrentImpulse(entity != null && Compat.isType(entity, ModEntityTypeTags.RESET_FALL), this.position());
        *///?} else {
        this.setIgnoreFallDamageFromCurrentImpulse(entity != null && Compat.isType(entity, ModEntityTypeTags.RESET_FALL));
        //?}
        if (entity != null && (Compat.isType(entity, ModEntityTypeTags.STRAFE_JUMP) || entity instanceof CustomFireBallEntity)){
            if (!this.hasEffect(ModEffects.STRAFE)) {
                this.addEffect(new MobEffectInstance(ModEffects.STRAFE,5,0,true,true,true));
            }
        }
    }
}