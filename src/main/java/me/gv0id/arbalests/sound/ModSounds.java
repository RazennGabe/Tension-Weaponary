package me.gv0id.arbalests.sound;

import me.gv0id.arbalests.Arbalests;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/// The mod's own sounds, all CC0, from Kenney's Impact Sounds and BMacZero's Metal Impact Sounds: see
/// assets/arbalests/sounds/copper_disc/CREDITS.txt.
public final class ModSounds {
    /// Bouncing off a block: a metal thud or clink.
    public static final SoundEvent COPPER_DISC_BOUNCE = register("entity.copper_disc.bounce");
    /// Skipping off water: a light knock.
    public static final SoundEvent COPPER_DISC_WATER_BOUNCE = register("entity.copper_disc.water_bounce");
    /// Hitting a mob: a heavier metal strike.
    public static final SoundEvent COPPER_DISC_HIT = register("entity.copper_disc.hit");
    /// Being deflected: a ringing metal bing.
    public static final SoundEvent COPPER_DISC_DEFLECT = register("entity.copper_disc.deflect");
    /// Deflecting off another projectile (either way round): a light glass tap.
    public static final SoundEvent COPPER_DISC_PROJECTILE_DEFLECT = register("entity.copper_disc.projectile_deflect");
    /// Turning back to its owner: a heavy bell strike.
    public static final SoundEvent COPPER_DISC_RETURN = register("entity.copper_disc.return");

    private ModSounds() {
    }

    private static SoundEvent register(String name) {
        return Registry.register(BuiltInRegistries.SOUND_EVENT, Arbalests.identifierOf(name),
                SoundEvent.createVariableRangeEvent(Arbalests.identifierOf(name)));
    }

    /// Loads the class, registering the sounds.
    public static void init() {
    }
}
