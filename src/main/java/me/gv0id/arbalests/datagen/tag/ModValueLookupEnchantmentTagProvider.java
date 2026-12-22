package me.gv0id.arbalests.datagen.tag;

//? if fabric {

import me.gv0id.arbalests.enchantment.ModEnchantments;
import me.gv0id.arbalests.registry.tag.ModEnchantmentTypeTags;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.enchantment.Enchantments;
import java.util.concurrent.CompletableFuture;

//? if >=1.21.11 {
/*public class ModValueLookupEnchantmentTagProvider extends FabricTagProvider<net.minecraft.world.item.enchantment.Enchantment> {

    public ModValueLookupEnchantmentTagProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> completableFuture) {
        super(output, net.minecraft.core.registries.Registries.ENCHANTMENT, completableFuture);
    }

    private
    //? if >=26.2 {
    /^net.minecraft.data.tags.TagAppender<net.minecraft.world.item.enchantment.Enchantment>
    ^///?} else {
    net.minecraft.data.tags.TagAppender<net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment>, net.minecraft.world.item.enchantment.Enchantment>
    //?}
    getOrCreateTagBuilder(net.minecraft.tags.TagKey<net.minecraft.world.item.enchantment.Enchantment> tag) {
        return this.builder(tag);
    }
*///?} else {
public class ModValueLookupEnchantmentTagProvider extends FabricTagProvider.EnchantmentTagProvider {

    public ModValueLookupEnchantmentTagProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> completableFuture) {
        super(output, completableFuture);
    }
//?}

    @Override
    protected void addTags(HolderLookup.Provider wrapperLookup) {

        getOrCreateTagBuilder(ModEnchantmentTypeTags.DEADBEAT_CHARGE_ENCHANTMENTS)
                .add(ModEnchantments.STRAFE_CHARGE)
                .add(Enchantments.QUICK_CHARGE);

        getOrCreateTagBuilder(ModEnchantmentTypeTags.SHOTVARIETY_ENCHANTMENTS)
                .add(Enchantments.MULTISHOT)
                .add(ModEnchantments.FAST_BALL)
                .add(ModEnchantments.SLOW_BALL);

        getOrCreateTagBuilder(ModEnchantmentTypeTags.DEADBEAT_SPECIAL_EXCLUSIVE_SET)
                .add(Enchantments.MULTISHOT)
                .add(ModEnchantments.BEGGARS_BACKFIRE);

    }
}
//?}
