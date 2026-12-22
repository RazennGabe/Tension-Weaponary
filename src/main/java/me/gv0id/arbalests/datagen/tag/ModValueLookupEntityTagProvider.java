package me.gv0id.arbalests.datagen.tag;

//? if fabric {

import me.gv0id.arbalests.entity.ModEntityType;
import me.gv0id.arbalests.registry.tag.ModEntityTypeTags;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.EntityType;
import java.util.concurrent.CompletableFuture;

public class ModValueLookupEntityTagProvider extends FabricTagProvider.EntityTypeTagProvider {

    public ModValueLookupEntityTagProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> completableFuture) {
        super(output, completableFuture);
    }

    private ValueTagAppender<EntityType<?>> valueTag(net.minecraft.tags.TagKey<EntityType<?>> key) {
        //? if >=26.1 {
        /*var builder = this.builder(key);
        return new ValueTagAppender<>(value -> builder.add(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getResourceKey(value).orElseThrow()), builder::addTag);
        *///?} else {
        var builder = getOrCreateTagBuilder(key);
        return new ValueTagAppender<>(builder::add, builder::addTag);
        //?}
    }

    @Override
    protected void addTags(HolderLookup.Provider wrapperLookup) {
        // - - - ENTITY TAGS - - -
        // VANILLA
        valueTag(EntityTypeTags.IMPACT_PROJECTILES)
                .add(ModEntityType.WIND_GALE);
        valueTag(EntityTypeTags.REDIRECTABLE_PROJECTILE)
                .add(ModEntityType.WIND_GALE)
                .add(ModEntityType.MUSIC_DISC)
                .add(ModEntityType.END_CRYSTAL_PROJECTILE);

        // MODDED
        valueTag(ModEntityTypeTags.WIND_EXPLOSIVES)
                .add(ModEntityType.WIND_GALE)
                .add(EntityType.WIND_CHARGE)
                .add(EntityType.BREEZE_WIND_CHARGE);
        valueTag(ModEntityTypeTags.RESET_FALL)
                .add(ModEntityType.WIND_GALE)
                .add(EntityType.WIND_CHARGE)
                .add(EntityType.BREEZE_WIND_CHARGE);
        valueTag(ModEntityTypeTags.STRAFE_JUMP)
                .add(ModEntityType.WIND_GALE)
                .add(EntityType.WIND_CHARGE)
                .add(EntityType.BREEZE_WIND_CHARGE);
    }
}
//?}
