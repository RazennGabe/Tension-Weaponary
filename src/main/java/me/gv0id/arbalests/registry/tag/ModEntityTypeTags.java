package me.gv0id.arbalests.registry.tag;


import me.gv0id.arbalests.Arbalests;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

public interface ModEntityTypeTags {

    TagKey<EntityType<?>> WIND_EXPLOSIVES = of("wind_explosives");
    TagKey<EntityType<?>> RESET_FALL = of("reset_fall");
    TagKey<EntityType<?>> STRAFE_JUMP = of("strafe_jump");

    private static TagKey<EntityType<?>> of(String id) {
        return TagKey.create(Registries.ENTITY_TYPE, Arbalests.identifierOf(id));
    }
}
