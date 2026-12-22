package me.gv0id.arbalests.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/// Hit by a Cosmic Disc while flying with an elytra: no rocket boosts and slower gliding, until a while after landing
/// (see the player mixins).
public class ElytraJammedEffect extends MobEffect {
    protected ElytraJammedEffect(MobEffectCategory category, int color) {
        super(category, color);
    }
}
