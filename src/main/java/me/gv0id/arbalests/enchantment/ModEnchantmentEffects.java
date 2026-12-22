package me.gv0id.arbalests.enchantment;

import com.mojang.serialization.MapCodec;
import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.registry.tag.ModItemTypeTags;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;

public class ModEnchantmentEffects {
    private static MapCodec<? extends EnchantmentEntityEffect> registryEntityEffect(String name, MapCodec<? extends  EnchantmentEntityEffect> codec){
        return Registry.register(BuiltInRegistries.ENCHANTMENT_ENTITY_EFFECT_TYPE, Arbalests.identifierOf(name), codec);
    }

    public static void registerEnchantmentEffects() {
        Arbalests.LOGGER.info("Registering enchantments for:" + Arbalests.MOD_ID);

    }
}
