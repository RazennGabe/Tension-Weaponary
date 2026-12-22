package me.gv0id.arbalests.loader;

//? if fabric {
import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.enchantment.ModEnchantments;
import me.gv0id.arbalests.item.ModItems;
import me.gv0id.arbalests.registry.tag.ModItemTypeTags;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.item.v1.EnchantmentEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.registry.FabricBrewingRecipeRegistryBuilder;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

public class ArbalestsFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        Arbalests.init();

        BuiltInRegistries.CREATIVE_MODE_TAB.registryKeySet().forEach(tab ->
                ItemGroupEvents.modifyEntriesEvent(tab).register(entries ->
                        ModItems.fillCreativeTab(tab, new ModItems.CreativeTabOutput() {
                            @Override
                            public void addAfter(ItemStack anchor, ItemStack stack) {
                                entries.addAfter(anchor, stack);
                            }

                            @Override
                            public void add(ItemStack stack) {
                                entries.accept(stack);
                            }
                        })));

        FabricBrewingRecipeRegistryBuilder.BUILD.register(ModItems::registerBrewing);

        EnchantmentEvents.ALLOW_ENCHANTING.register((enchantment, target, context) ->
                target.is(ModItemTypeTags.DEADBEAT_ENCHANTABLE) && ModEnchantments.isExtraDeadbeatEnchantment(enchantment)
                        ? TriState.TRUE
                        : TriState.DEFAULT);
    }
}
//?}
