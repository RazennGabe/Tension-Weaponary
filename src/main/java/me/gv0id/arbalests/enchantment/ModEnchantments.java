package me.gv0id.arbalests.enchantment;

import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.registry.tag.ModItemTypeTags;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

public class ModEnchantments {

    public static final ResourceKey<Enchantment> BEGGARS_BACKFIRE = ResourceKey.create(Registries.ENCHANTMENT, Arbalests.identifierOf("beggars_backfire"));
    public static final ResourceKey<Enchantment> FAST_BALL = ResourceKey.create(Registries.ENCHANTMENT, Arbalests.identifierOf("fast_ball"));
    public static final ResourceKey<Enchantment> SLOW_BALL = ResourceKey.create(Registries.ENCHANTMENT, Arbalests.identifierOf("slow_ball"));
    public static final ResourceKey<Enchantment> STRAFE_CHARGE = ResourceKey.create(Registries.ENCHANTMENT, Arbalests.identifierOf("strafe_charge"));

    public static void init(){
    }

    /// Vanilla enchantments that may also go on the deadbeat crossbow (its crossbow tag is not used, so
    /// Piercing etc. stay excluded). Hooked through Fabric's ALLOW_ENCHANTING event and NeoForge's
    /// IItemExtension#supportsEnchantment.
    public static boolean isExtraDeadbeatEnchantment(Holder<Enchantment> enchantment) {
        return enchantment.is(Enchantments.QUICK_CHARGE) || enchantment.is(Enchantments.MULTISHOT);
    }
}
