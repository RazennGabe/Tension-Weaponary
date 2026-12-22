package me.gv0id.arbalests.entity.damage;

import me.gv0id.arbalests.Arbalests;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;

public interface ModDamageTypes {
    ResourceKey<DamageType> COPPER_DISC = ResourceKey.create(Registries.DAMAGE_TYPE, Arbalests.identifierOf("copper_disc"));
    ResourceKey<DamageType> SONIC_BOOM = ResourceKey.create(Registries.DAMAGE_TYPE, Arbalests.identifierOf("sonic_boom"));
}
