package me.gv0id.arbalests.mixin;

import com.google.common.collect.Multimaps;
import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.effect.ModEffects;
import me.gv0id.arbalests.entity.attribute.ModEntityAttributes;
import me.gv0id.arbalests.particle.ModParticles;
import me.gv0id.arbalests.particle.RecisableTrailParticleEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PowderSnowBlock;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;
import java.util.HashMap;
import java.util.Objects;
import java.util.function.Predicate;

import static java.lang.Math.*;
import static java.lang.Math.PI;

@Mixin(Player.class)
public abstract class PlayerEntityMixin extends LivingEntityMixin {
    @Shadow
    public abstract boolean isSwimming();

    @Unique
    float maxAirVelocity = 40;

    @Unique
    Vec3 prevPrevPos = null;

    @Unique
    Vec3 prevPos = null;

    @Unique
    int trailIndex = 0;
    /*
    @Inject(method = "aiStep", at = @At("RETURN"))
    void tickInject(CallbackInfo ci){

        if (prevPos == null){
            prevPrevPos = this.getEyePosition().subtract(getDeltaMovement().multiply(2));
            prevPos = this.getEyePosition().subtract(getDeltaMovement());
        }

        Collection<StatusEffectInstance> temp = ((PlayerEntity)(Object)this).getStatusEffects();
        boolean ret = true;
        for ( StatusEffectInstance inst : temp ){
            if(inst.equals(ModEffects.STRAFE)){
                ret = false;
            }
        }
        if (!ret) {
            Arbalests.logSide(((PlayerEntity)(Object)this).level());

            ((PlayerEntity)(Object)this).level().addParticle(
                    RecisableTrailParticleEffect.create(
                            ModParticles.EXPERIMENTAL_TRAIL, ColorHelper.fromFloats(1F,0F,0.807F,0.607F),
                            10,2f,
                            this.prevPos, this.prevPrevPos,
                            trailIndex++
                    ), this.getEyePosition().x, this.getEyePosition().y,this.getEyePosition().z,0,0,0
            );
        }
        else{
            trailIndex = 0;
        }

        prevPrevPos = prevPos;
        prevPos = this.getEyePosition();
    }
     */



    @Inject(method = "createAttributes", at = @At("RETURN"), cancellable = true)
    private static void createPlayerAttributesMixin(CallbackInfoReturnable<AttributeSupplier.Builder> cir){
        cir.setReturnValue(cir.getReturnValue().add(ModEntityAttributes.STRAFE_JUMP,0.0));
    }

    /// A jammed elytra glides slower (movement is the client's, so this runs there too).
    @Inject(method = "travel", at = @At("TAIL"))
    public void arbalests$jammedElytra(Vec3 movementInput, CallbackInfo ci) {
        Player player = (Player) (Object) this;
        if (player.isFallFlying() && player.hasEffect(me.gv0id.arbalests.effect.ModEffects.ELYTRA_JAMMED)) {
            player.setDeltaMovement(player.getDeltaMovement().scale(me.gv0id.arbalests.effect.ModEffects.ELYTRA_JAM_DRAG));
        }
    }

    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    public void travelInject(Vec3 movementInput, CallbackInfo ci) {
        if (this.travel(movementInput)) {
            ci.cancel();
        }
    }

    @Unique
    public boolean travel(Vec3 movementInput){

        Player player = (Player)(Object)this;

        if (!player.level().isClientSide() ||
                player.isFallFlying() ||
                player.getAbilities().flying ||
                player.isPassenger() ||
                player.isVisuallySwimming() ||
                player.onClimbable() ||
                player.isInWater()  ||
                player.onGround() ||
                player.isFullyFrozen()
        ) {
            trailIndex = 0;
            return false;
        }

        // (Previously compared StatusEffectInstance to RegistryEntry, which is never equal, so strafing never activated.)
        if (!player.hasEffect(ModEffects.STRAFE)) {
            trailIndex = 0;
            return false;
        }

        if (prevPos == null){
            prevPrevPos = this.getEyePosition().subtract(getDeltaMovement().scale(2));
            prevPos = this.getEyePosition().subtract(getDeltaMovement());
        }

        /*
        ((PlayerEntity)(Object)this).level().addParticle(
                RecisableTrailParticleEffect.create(
                        ModParticles.EXPERIMENTAL_TRAIL, ColorHelper.fromFloats(1F,0F,0.807F,0.607F),
                        30,2f,
                        this.prevPos, this.prevPrevPos,
                        trailIndex++
                ), this.getEyePosition().x, this.getEyePosition().y,this.getEyePosition().z,0,0,0
        );
        */

        prevPrevPos = prevPos;
        prevPos = this.getEyePosition();
        return travelQuake(player,movementInput);
    }

    @Unique
    public boolean travelQuake(Player player, Vec3 movementInput){

        // Vanilla slipperiness
        BlockPos blockPos = player.getBlockPosBelowThatAffectsMyMovement();
        float f = player.onGround() ? player.level().getBlockState(blockPos).getBlock().getFriction() : 1.0F;
        float g = f * 0.91F;
        // - - -

        // Vanilla velocity
        float moveSpeed = this.callGetMovementSpeed(f);
        maxAirVelocity = (moveSpeed / (1.0F - g)) + moveSpeed;
        //


        Vec2 tempVel = new Vec2((float)player.getDeltaMovement().x,(float)player.getDeltaMovement().z);

        // Quake movement prep
        Vec2 wishVelocity = getMovementDirection(player,new Vec2((float)movementInput.x,(float)movementInput.z));
        double wishSpeed = new Vec2(maxAirVelocity,maxAirVelocity).length();

        //
        Vec2 vel = airAccelerate(wishVelocity,wishSpeed,tempVel,wishSpeed,new Vec2(1.0f - g, 1.0f - g).length());
        player.setDeltaMovement(tempVel.x + vel.x, player.getDeltaMovement().y, tempVel.y + vel.y);
        // - - -

        player.move(MoverType.SELF, player.getDeltaMovement());

        applyGravity(player);

        return true;
    }

    @Unique
    public Vec2 airAccelerate( Vec2 wishVelocity, double wishSpeedInit, Vec2 velocity, double unchangedWishSpeed, double acceleration){

        double wishSpeed = wishSpeedInit;
        wishSpeed = min(wishSpeed, new Vec2(maxAirVelocity,maxAirVelocity).length()*0.5);
        double projectedCurrentSpeed;
        double addSpeed;
        double accelSpeed;
        // - - -
        projectedCurrentSpeed = (velocity.x * wishVelocity.x + velocity.y * wishVelocity.y);
        addSpeed = wishSpeed - projectedCurrentSpeed;
        if (addSpeed <= 0)
            return Vec2.ZERO;
        // - - -
        accelSpeed = acceleration * unchangedWishSpeed;
        if (accelSpeed > addSpeed)
            accelSpeed = addSpeed;
        // - -
        return new Vec2((float )(wishVelocity.x * accelSpeed),(float)(wishVelocity.y * accelSpeed));

    }

    @Unique
    private Vec2 getMovementDirection(Player player, Vec2 movementInput){
        float lenght = movementInput.length();
        lenght = lenght < 1.0F ? 1.0F : 1.0F / lenght;

        Vec2 mov = new Vec2(movementInput.y * lenght,movementInput.x * lenght);
        float s = (float) sin(player.getYRot() * PI / (double) 180 );
        float c = (float) cos(player.getYRot() * PI / (double) 180 );

        return new Vec2(
                mov.y * c - mov.x * s,
                mov.x * c + mov.y * s
        );
    }

    @Unique
    public void applyGravity(Player player){
        boolean isLevitating = player.hasEffect(MobEffects.LEVITATION);
        double ySpeed = player.getDeltaMovement().y;
        double gravity = -(player.hasEffect(MobEffects.SLOW_FALLING) ? Math.min(player.getGravity(), 0.01) : player.getGravity());

        if ((player.horizontalCollision)
                && (player.onClimbable() || player.getInBlockState().is(Blocks.POWDER_SNOW)
                && PowderSnowBlock.canEntityWalkOnPowderSnow(player))){
            ySpeed += 0.2;
        }
        if (player.hasEffect(MobEffects.SLOW_FALLING)){
            player.resetFallDistance();
        }
        if (isLevitating){
            ySpeed += ((double)(0.05 * (Objects.requireNonNull(player.getEffect(MobEffects.LEVITATION)).getAmplifier() + 1)) - ySpeed) * 0.2;
            player.resetFallDistance();
        }

        if (!player.level().isClientSide() ||
                player.level().getChunkSource().hasChunk(
                        SectionPos.blockToSectionCoord(
                                player.blockPosition().getX()),
                        SectionPos.blockToSectionCoord(
                                player.blockPosition().getZ())
                )
        ){
            if (!player.isNoGravity() && !isLevitating)
                ySpeed += gravity;

            double airResistance = 0.9800000190734863;
            ySpeed *= airResistance;
        }
        else{
            ySpeed = player.getY() > player.level().getMinY() ? -0.1 : 0.0;
        }
        player.setDeltaMovement(new Vec3(
                player.getDeltaMovement().x,
                ySpeed,
                player.getDeltaMovement().z
        ));

    }
}
