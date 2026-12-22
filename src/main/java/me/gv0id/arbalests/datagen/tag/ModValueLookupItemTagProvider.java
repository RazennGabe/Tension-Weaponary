package me.gv0id.arbalests.datagen.tag;

//? if fabric {

import me.gv0id.arbalests.item.ModItems;
import me.gv0id.arbalests.registry.tag.ModItemTypeTags;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

public class ModValueLookupItemTagProvider extends FabricTagProvider.ItemTagProvider {

    public ModValueLookupItemTagProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> completableFuture, @Nullable BlockTagProvider blockTagProvider) {
        super(output, completableFuture, blockTagProvider);
    }

    public ModValueLookupItemTagProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> completableFuture) {
        super(output, completableFuture);
    }

    private ValueTagAppender<net.minecraft.world.item.Item> valueTag(net.minecraft.tags.TagKey<net.minecraft.world.item.Item> key) {
        //? if >=26.1 {
        /*var builder = this.builder(key);
        return new ValueTagAppender<>(value -> builder.add(net.minecraft.core.registries.BuiltInRegistries.ITEM.getResourceKey(value).orElseThrow()), builder::addTag);
        *///?} else {
        var builder = getOrCreateTagBuilder(key);
        return new ValueTagAppender<>(builder::add, builder::addTag);
        //?}
    }

    @Override
    protected void addTags(HolderLookup.Provider wrapperLookup) {
        valueTag(ModItemTypeTags.DISCS)
                .add(

                        Items.MUSIC_DISC_13,
                        Items.MUSIC_DISC_11,
                        Items.MUSIC_DISC_BLOCKS,
                        Items.MUSIC_DISC_CAT,
                        Items.MUSIC_DISC_5,
                        Items.MUSIC_DISC_CHIRP,
                        Items.MUSIC_DISC_CREATOR,
                        Items.MUSIC_DISC_CREATOR_MUSIC_BOX,
                        Items.MUSIC_DISC_FAR,
                        Items.MUSIC_DISC_MALL,
                        Items.MUSIC_DISC_MELLOHI,
                        Items.MUSIC_DISC_OTHERSIDE,
                        Items.MUSIC_DISC_PIGSTEP,
                        Items.MUSIC_DISC_PRECIPICE,
                        Items.MUSIC_DISC_RELIC,
                        Items.MUSIC_DISC_STAL,
                        Items.MUSIC_DISC_STRAD,
                        Items.MUSIC_DISC_WAIT,
                        Items.MUSIC_DISC_WARD
                );
        valueTag(ItemTags.ARROWS);
        valueTag(ModItemTypeTags.DEADBEAT_PROJECTILE)
                .addTag(ItemTags.ARROWS)
                .add(
                        Items.FIREWORK_ROCKET,
                        Items.WIND_CHARGE,
                        Items.SNOWBALL,
                        Items.EGG,
                        Items.ENDER_PEARL,
                        Items.FIRE_CHARGE,
                        ModItems.COPPER_DISC,
                        Items.END_CRYSTAL
                );
        valueTag(ItemTags.CROSSBOW_ENCHANTABLE);
        valueTag(ModItemTypeTags.IGNORE_EXTRA_LAYER_GLINT)
                .add(
                        ModItems.DEADBEAT_CROSSBOW
                );
        valueTag(ModItemTypeTags.DEADBEAT_ENCHANTABLE)
                .add(
                        ModItems.DEADBEAT_CROSSBOW
                );
        valueTag(ItemTags.DURABILITY_ENCHANTABLE)
                .add(
                        ModItems.DEADBEAT_CROSSBOW
                );
    }
}
//?}
