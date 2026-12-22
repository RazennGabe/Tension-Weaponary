package me.gv0id.arbalests.effect;

import me.gv0id.arbalests.particle.ModParticles;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

public class StrafeEffect extends MobEffect {
    protected StrafeEffect(MobEffectCategory category, int color) {
        super(category, color, ModParticles.STRAFE);
    }



    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return super.shouldApplyEffectTickThisTick(duration, amplifier);
    }
}
