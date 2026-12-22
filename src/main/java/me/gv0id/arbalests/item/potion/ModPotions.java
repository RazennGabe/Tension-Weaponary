package me.gv0id.arbalests.item.potion;

import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.effect.InstantExplosionStatusEffect;
import me.gv0id.arbalests.effect.ModEffects;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.alchemy.Potion;

public class ModPotions {

    public static final Holder<Potion> STRAFE_POTION = registerPotion("strafe_potion", new Potion("strafe_potion",new MobEffectInstance(ModEffects.STRAFE, 1200,0)));
    public static final Holder<Potion> UNSTABLE_STRAFE_POTION = registerPotion("unstable_strafe_potion", new Potion("unstable_strafe_potion",new MobEffectInstance(ModEffects.UNSTABLE_STRAFE_EXPLOSION, 1))); // Explode a WIND GALE on its feet

    private static Holder<Potion> registerPotion(String name, Potion potion){
        return Registry.registerForHolder(BuiltInRegistries.POTION, ResourceLocation.fromNamespaceAndPath(Arbalests.MOD_ID,name),potion);
    }

    public static void registerPotions() {

    }
}
