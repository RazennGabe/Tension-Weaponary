package me.gv0id.arbalests.entity.damage;

import net.minecraft.core.RegistryAccess;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

public class ModDamageSources extends DamageSources{

    public ModDamageSources(RegistryAccess registryManager) {
        super(registryManager);
    }

    public DamageSource COPPER_DISC(Entity source, @Nullable Entity attacker) {
        return this.source(ModDamageTypes.SONIC_BOOM, source, attacker);
    }

    public DamageSource SONIC_BOOM(Entity source, @Nullable Entity attacker) {
        return this.source(ModDamageTypes.SONIC_BOOM, source, attacker);
    }


}
