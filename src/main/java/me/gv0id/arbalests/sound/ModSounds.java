package me.gv0id.arbalests.sound;

import me.gv0id.arbalests.Arbalests;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/// The mod's own sounds, all CC0, from Kenney's Impact Sounds and BMacZero's Metal Impact Sounds: see
/// assets/arbalests/sounds/copper_disc/CREDITS.txt.
public final class ModSounds {
    /// Being thrown: a tin knock.
    public static final SoundEvent COPPER_DISC_THROW = register("entity.copper_disc.throw");
    /// Bouncing off a block: a metal thud or clink.
    public static final SoundEvent COPPER_DISC_BOUNCE = register("entity.copper_disc.bounce");
    /// Skipping off water: a light knock.
    public static final SoundEvent COPPER_DISC_WATER_BOUNCE = register("entity.copper_disc.water_bounce");
    /// Hitting a mob: a heavier metal strike.
    public static final SoundEvent COPPER_DISC_HIT = register("entity.copper_disc.hit");
    /// Being deflected, or deflecting another projectile: a light glass tap.
    public static final SoundEvent COPPER_DISC_DEFLECT = register("entity.copper_disc.deflect");
    /// A pick-like strike, under the turn-back sound and a deflection by a player.
    public static final SoundEvent COPPER_DISC_STRIKE = register("entity.copper_disc.strike");
    /// Turning back to its owner: a glass strike.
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
