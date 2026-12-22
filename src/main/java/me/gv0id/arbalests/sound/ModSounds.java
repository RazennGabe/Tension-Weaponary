package me.gv0id.arbalests.sound;

import me.gv0id.arbalests.Arbalests;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/// The mod's own sounds. The Copper Disc's are from Kenney's Impact Sounds (CC0, kenney.nl): see
/// assets/arbalests/sounds/copper_disc/LICENSE-Kenney-Impact-Sounds-CC0.txt.
public final class ModSounds {
    /// Bouncing off a block: a thin copper plate.
    public static final SoundEvent COPPER_DISC_BOUNCE = register("entity.copper_disc.bounce");
    /// Hitting a mob: a heavier metal strike.
    public static final SoundEvent COPPER_DISC_HIT = register("entity.copper_disc.hit");
    /// Being deflected: a heavy plate.
    public static final SoundEvent COPPER_DISC_DEFLECT = register("entity.copper_disc.deflect");
    /// Turning back to its owner: a ringing bell strike.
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
