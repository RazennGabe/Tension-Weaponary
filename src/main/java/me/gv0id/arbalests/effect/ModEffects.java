package me.gv0id.arbalests.effect;

import me.gv0id.arbalests.Arbalests;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public class ModEffects {


    public static final Holder<MobEffect> STRAFE = registerStatusEffect(
            "strafe", new StrafeEffect(MobEffectCategory.BENEFICIAL,0x29ffa9).addAttributeModifier(Attributes.SAFE_FALL_DISTANCE, ResourceLocation.fromNamespaceAndPath(Arbalests.MOD_ID,"effect.strafe"), 10.0, AttributeModifier.Operation.ADD_VALUE)
    );
    public static final Holder<MobEffect> UNSTABLE_STRAFE_EXPLOSION = registerStatusEffect(
            "unstable_strafe_explosion", new InstantExplosionStatusEffect(MobEffectCategory.NEUTRAL, 0xe5ff8f)
    );

    private static Holder<MobEffect> registerStatusEffect(String name, MobEffect statusEffect){
        return Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, ResourceLocation.fromNamespaceAndPath(Arbalests.MOD_ID,name),statusEffect);
    }

    public static void registerEffects(){

    }
}
