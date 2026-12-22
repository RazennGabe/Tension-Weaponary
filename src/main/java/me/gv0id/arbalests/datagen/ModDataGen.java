package me.gv0id.arbalests.datagen;

//? if fabric {

import me.gv0id.arbalests.datagen.enchantments.ModEnchantmentGen;
import me.gv0id.arbalests.datagen.models.ModModelProvider;
import me.gv0id.arbalests.datagen.tag.ModValueLookupEnchantmentTagProvider;
import me.gv0id.arbalests.datagen.tag.ModValueLookupEntityTagProvider;
import me.gv0id.arbalests.datagen.tag.ModValueLookupItemTagProvider;
import me.gv0id.arbalests.datagen.recipes.ModRecipesProvider;
import me.gv0id.arbalests.enchantment.ModEnchantments;
import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;

public class ModDataGen implements DataGeneratorEntrypoint {
    @Override
    public void onInitializeDataGenerator(FabricDataGenerator fabricDataGenerator) {
        FabricDataGenerator.Pack pack = fabricDataGenerator.createPack();
        // 1.21.1 reuses the 1.21.4 item models (see build.fabric.gradle.kts)
        //? if >=1.21.4 {
        pack.addProvider(ModModelProvider::new);
        //?} else {
        /**///?}
        pack.addProvider(ModValueLookupEntityTagProvider::new);
        pack.addProvider(ModValueLookupItemTagProvider::new);
        pack.addProvider(ModValueLookupEnchantmentTagProvider::new);
        pack.addProvider(ModRecipesProvider::new);
        pack.addProvider(ModRegistryDataGeneration::new);
    }

    @Override
    public void buildRegistry(RegistrySetBuilder registryBuilder) {
        registryBuilder.add(Registries.ENCHANTMENT, ModEnchantmentGen::bootstrap);
    }
}
//?}
