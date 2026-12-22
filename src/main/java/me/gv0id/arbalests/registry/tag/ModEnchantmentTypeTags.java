package me.gv0id.arbalests.registry.tag;

import me.gv0id.arbalests.Arbalests;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.enchantment.Enchantment;

public interface ModEnchantmentTypeTags {
    TagKey<Enchantment> DEADBEAT_CHARGE_ENCHANTMENTS = of("deadbeat_charge_enchantments");
    TagKey<Enchantment> SHOTVARIETY_ENCHANTMENTS = of("shotvariety_enchantments");
    TagKey<Enchantment> DEADBEAT_SPECIAL_EXCLUSIVE_SET = of("deadbeat_special_exclusive_set");


    private static TagKey<Enchantment> of(String id) {
        return TagKey.create(Registries.ENCHANTMENT, Arbalests.identifierOf(id));
    }
}
