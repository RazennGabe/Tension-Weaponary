package me.gv0id.arbalests.registry.tag;

import me.gv0id.arbalests.Arbalests;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public interface ModItemTypeTags {
    TagKey<Item> DEADBEAT_PROJECTILE = of("deadbeat_projectile");
    TagKey<Item> DISCS = of("record_discs");

    TagKey<Item> IGNORE_EXTRA_LAYER_GLINT = of("ignore_extra_layer_glint");
    TagKey<Item> DEADBEAT_ENCHANTABLE = of("deadbeat_enchantable");

    private static TagKey<Item> of(String id) {

        return TagKey.create(Registries.ITEM, Arbalests.identifierOf(id));
    }
}
