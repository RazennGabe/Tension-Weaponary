package me.gv0id.arbalests.datagen.enchantments;

//? if fabric {

import me.gv0id.arbalests.enchantment.ModEnchantments;
import me.gv0id.arbalests.registry.tag.ModEnchantmentTypeTags;
import me.gv0id.arbalests.registry.tag.ModItemTypeTags;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.AddValue;

public class ModEnchantmentGen {
    public static void bootstrap(BootstrapContext<Enchantment> registerable){

        HolderGetter<Enchantment> enchantments = registerable.lookup(Registries.ENCHANTMENT);
        HolderGetter<Item> items = registerable.lookup(Registries.ITEM);

        register(
                registerable,
                ModEnchantments.STRAFE_CHARGE,
                Enchantment.enchantment(
                        Enchantment.definition(
                                items.getOrThrow(ModItemTypeTags.DEADBEAT_ENCHANTABLE),
                                4,
                                2,
                                Enchantment.constantCost(15),
                                Enchantment.constantCost(50),
                                6,
                                EquipmentSlotGroup.MAINHAND
                        ))
                        .exclusiveWith(enchantments.getOrThrow(ModEnchantmentTypeTags.DEADBEAT_CHARGE_ENCHANTMENTS))
        );
        register(
                registerable,
                ModEnchantments.FAST_BALL,
                Enchantment.enchantment(
                        Enchantment.definition(
                                items.getOrThrow(ModItemTypeTags.DEADBEAT_ENCHANTABLE),
                                8,
                                3,
                                Enchantment.dynamicCost(1, 9),
                                Enchantment.dynamicCost(15, 10),
                                2,
                                EquipmentSlotGroup.MAINHAND
                        ))
                        .exclusiveWith(enchantments.getOrThrow(ModEnchantmentTypeTags.DEADBEAT_SPECIAL_EXCLUSIVE_SET))
                        .exclusiveWith(enchantments.getOrThrow(ModEnchantmentTypeTags.SHOTVARIETY_ENCHANTMENTS))
        );
        register(
                registerable,
                ModEnchantments.SLOW_BALL,
                Enchantment.enchantment(
                                Enchantment.definition(
                                        items.getOrThrow(ModItemTypeTags.DEADBEAT_ENCHANTABLE),
                                        4,
                                        1,
                                        Enchantment.constantCost(20),
                                        Enchantment.constantCost(50),
                                        4,
                                        EquipmentSlotGroup.MAINHAND
                                ))
                        .exclusiveWith(enchantments.getOrThrow(ModEnchantmentTypeTags.SHOTVARIETY_ENCHANTMENTS))
        );
        register(registerable,
                ModEnchantments.BEGGARS_BACKFIRE,
                Enchantment.enchantment(
                        Enchantment.definition(
                                items.getOrThrow(ModItemTypeTags.DEADBEAT_ENCHANTABLE),
                                3,
                                3,
                                Enchantment.dynamicCost(10,9),
                                Enchantment.dynamicCost(20, 10),
                                6,
                                EquipmentSlotGroup.MAINHAND
                        ))
                        .exclusiveWith(enchantments.getOrThrow(ModEnchantmentTypeTags.DEADBEAT_SPECIAL_EXCLUSIVE_SET))
                        .withEffect(EnchantmentEffectComponents.PROJECTILE_SPREAD, new AddValue(LevelBasedValue.perLevel(12.0F)))
                        .withSpecialEffect(EnchantmentEffectComponents.CROSSBOW_CHARGE_TIME, new AddValue(LevelBasedValue.perLevel(4F)))
        );



        /*
        register(registerable, BEGGARS_BEST_FRIEND, Enchantment.builder(Enchantment.definition(

        )));
         */

    }

    private static void register(BootstrapContext<Enchantment> registry, ResourceKey<Enchantment> key, Enchantment.Builder builder){
        //? if >=1.21.11 {
        /*registry.register(key,builder.build(key.identifier()));
        *///?} else {
        registry.register(key,builder.build(key.location()));
        //?}
    }
}
//?}
