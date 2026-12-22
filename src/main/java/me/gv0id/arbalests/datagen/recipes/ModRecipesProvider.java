package me.gv0id.arbalests.datagen.recipes;

//? if fabric {

import me.gv0id.arbalests.item.ModItems;
import me.gv0id.arbalests.item.potion.ModPotions;
import net.minecraft.resources.ResourceLocation;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class ModRecipesProvider extends FabricRecipeProvider {

    public ModRecipesProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
        super(output, registriesFuture);
    }

    //? if >=1.21.2 {
    @Override
    //? if >=26.3 {
    /*protected RecipeProvider createRecipeProvider(HolderLookup.Provider registryLookup,
                                                  net.minecraft.data.worldgen.BootstrapContext<net.minecraft.world.item.crafting.Recipe<?>> recipes,
                                                  net.minecraft.data.worldgen.BootstrapContext<net.minecraft.advancements.Advancement> advancements) {
        return new RecipeProvider(recipes, advancements) {
    *///?} else {
    protected RecipeProvider createRecipeProvider(HolderLookup.Provider registryLookup, RecipeOutput exporter) {
        return new RecipeProvider(registryLookup, exporter) {
    //?}
            @Override
            public void buildRecipes() {
                shaped(RecipeCategory.COMBAT, ModItems.ECHO_CRYSTAL, 1)
                        .pattern(" E ")
                        .pattern("ECE")
                        .pattern(" E ")
                        .define('E', Items.ECHO_SHARD)
                        .define('C', Items.AMETHYST_SHARD)
                        .unlockedBy("has_echo_shard", has(Items.ECHO_SHARD))
                        .unlockedBy("has_amethyst_shard", has(Items.AMETHYST_SHARD))
                        .save(output);
                oreSmelting(
                        List.of(Items.TRIAL_KEY),
                        RecipeCategory.BREWING,
                        //? if >=26.1 {
                        /*net.minecraft.world.item.crafting.CookingBookCategory.MISC,
                        *///?}
                        ModItems.CURSED_COPPER_NUGGET,
                        1F,
                        350,
                        "cursed_copper_nugget_extraction"
                );
                shaped(RecipeCategory.COMBAT, ModItems.DEADBEAT_CROSSBOW, 1)
                        .pattern("NCN")
                        .pattern("STS")
                        .pattern(" N ")
                        .define('N', ModItems.CURSED_COPPER_NUGGET)
                        .define('C', Items.COPPER_INGOT)
                        .define('S', Items.STRING)
                        .define('T', Items.TRIPWIRE_HOOK)
                        .unlockedBy("has_copper", has(Items.COPPER_INGOT))
                        .save(output);
                shaped(RecipeCategory.COMBAT, ModItems.COPPER_DISC, 1)
                        .pattern(" N ")
                        .pattern("NCN")
                        .pattern(" N ")
                        .define('N', ModItems.CURSED_COPPER_NUGGET)
                        .define('C', Items.COPPER_INGOT)
                        .unlockedBy("has_copper", has(Items.COPPER_INGOT))
                        .save(output);
                //? if >=26.3 {
                /*// Brewing is data driven from 26.3: the two mixes in every bottle, and the splash and lingering
                // versions of the mod's potions (vanilla only makes those for its own potions)
                for (Item container : List.of(Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION)) {
                    brew(net.minecraft.data.recipes.BrewingRecipeBuilder.brewingMix(container,
                            net.minecraft.world.item.alchemy.Potions.WIND_CHARGED, Items.FERMENTED_SPIDER_EYE, ModPotions.UNSTABLE_STRAFE_POTION));
                    brew(net.minecraft.data.recipes.BrewingRecipeBuilder.brewingMix(container,
                            ModPotions.UNSTABLE_STRAFE_POTION, Items.OMINOUS_BOTTLE, ModPotions.STRAFE_POTION));
                }
                for (var potion : List.of(ModPotions.UNSTABLE_STRAFE_POTION, ModPotions.STRAFE_POTION)) {
                    brew(net.minecraft.data.recipes.BrewingRecipeBuilder.brewingContainerTransform(Items.POTION, potion, Items.GUNPOWDER, Items.SPLASH_POTION));
                    brew(net.minecraft.data.recipes.BrewingRecipeBuilder.brewingContainerTransform(Items.SPLASH_POTION, potion, Items.DRAGON_BREATH, Items.LINGERING_POTION));
                }
                *///?}
            }
            //? if >=26.3 {
            /*private void brew(net.minecraft.data.recipes.BrewingRecipeBuilder recipe) {
                recipe.save(output, net.minecraft.resources.ResourceKey.create(Registries.RECIPE,
                        ResourceLocation.fromNamespaceAndPath(me.gv0id.arbalests.Arbalests.MOD_ID, recipe.defaultId().identifier().getPath())));
            }
            *///?}
        };
    }
    //?} else {
    /*@Override
    public void buildRecipes(RecipeOutput output) {
        net.minecraft.data.recipes.ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.ECHO_CRYSTAL, 1)
                .pattern(" E ")
                .pattern("ECE")
                .pattern(" E ")
                .define('E', Items.ECHO_SHARD)
                .define('C', Items.AMETHYST_SHARD)
                .unlockedBy("has_echo_shard", has(Items.ECHO_SHARD))
                .unlockedBy("has_amethyst_shard", has(Items.AMETHYST_SHARD))
                .save(output);
        oreSmelting(
                output,
                List.of(Items.TRIAL_KEY),
                RecipeCategory.BREWING,
                ModItems.CURSED_COPPER_NUGGET,
                1F,
                350,
                "cursed_copper_nugget_extraction"
        );
        net.minecraft.data.recipes.ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.DEADBEAT_CROSSBOW, 1)
                .pattern("NCN")
                .pattern("STS")
                .pattern(" N ")
                .define('N', ModItems.CURSED_COPPER_NUGGET)
                .define('C', Items.COPPER_INGOT)
                .define('S', Items.STRING)
                .define('T', Items.TRIPWIRE_HOOK)
                .unlockedBy("has_copper", has(Items.COPPER_INGOT))
                .save(output);
        net.minecraft.data.recipes.ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.COPPER_DISC, 1)
                .pattern(" N ")
                .pattern("NCN")
                .pattern(" N ")
                .define('N', ModItems.CURSED_COPPER_NUGGET)
                .define('C', Items.COPPER_INGOT)
                .unlockedBy("has_copper", has(Items.COPPER_INGOT))
                .save(output);
    }
    *///?}

    @Override
    public String getName() {
        return "FabricDocsReferenceRecipeProvider";
    }
}
//?}
