package me.gv0id.arbalests.effect;

import me.gv0id.arbalests.entity.projectile.WindGaleEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.windcharge.WindCharge;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;


public class InstantExplosionStatusEffect extends MobEffect {
    public InstantExplosionStatusEffect(MobEffectCategory statusEffectCategory, int color ) {
        super(statusEffectCategory, color);
    }

    @Override
    public boolean isInstantenous() {
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration >= 1;
    }

    @Override
    //? if >=1.21.2 {
    public void applyInstantenousEffect(ServerLevel world, @Nullable Entity effectEntity, @Nullable Entity attacker, LivingEntity target, int amplifier, double proximity) {
        super.applyInstantenousEffect(world, effectEntity, attacker, target, amplifier, proximity);
    //?} else {
    /*public void applyInstantenousEffect(@Nullable Entity effectEntity, @Nullable Entity attacker, LivingEntity target, int amplifier, double proximity) {
        super.applyInstantenousEffect(effectEntity, attacker, target, amplifier, proximity);
        if (!(target.level() instanceof ServerLevel world)) return;
    *///?}


        WindCharge windCharge;
        WindGaleEntity windGale;
        if (attacker != null){
            windGale = new WindGaleEntity(attacker, world, target.getBlockX(), target.getBlockY(), target.getBlockZ(), Vec3.ZERO,1.4F,1.0F);
        }
        else {
            windGale = new WindGaleEntity(world, target.getBlockX(), target.getBlockY(), target.getBlockZ(), Vec3.ZERO,1.4F,1.0F);
        }
        Vec3 offset = Vec3.ZERO;
        if (target.getDeltaMovement().lengthSqr() > 0){
            offset = target.getDeltaMovement();
            Vec2 temp = new Vec2((float)offset.x,(float)offset.z);
            temp = temp.normalized().negated();
            offset = new Vec3(temp.x,0,temp.y);
        }

        windGale.createExplosion(target.position().add(offset));

        /*
        world.createExplosion(
                windGale,
                null,
                EXPLOSION_BEHAVIOR,
                target.getBlockX() + offset.x,
                target.getBlockY() + offset.y,
                target.getBlockZ() + offset.z,
                5F,
                false,
                World.ExplosionSourceType.TRIGGER,
                ParticleTypes.GUST_EMITTER_SMALL,
                ParticleTypes.GUST_EMITTER_LARGE,
                SoundEvents.ENTITY_WIND_CHARGE_WIND_BURST
            );
         */
    }
}
