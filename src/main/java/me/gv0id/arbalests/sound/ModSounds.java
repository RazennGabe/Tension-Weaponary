package me.gv0id.arbalests.sound;

import me.gv0id.arbalests.Arbalests;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/// The mod's own sounds, all CC0: the Copper Disc's from Kenney's Impact Sounds (kenney.nl), the deflection from
/// BMacZero's Metal Impact Sounds (opengameart.org), see CREDITS-deflect.txt and
/// assets/arbalests/sounds/copper_disc/LICENSE-Kenney-Impact-Sounds-CC0.txt.
public final class ModSounds {
    /// Bouncing off a block: a thin copper plate.
    public static final SoundEvent COPPER_DISC_BOUNCE = register("entity.copper_disc.bounce");
    /// Hitting a mob: a heavier metal strike.
    public static final SoundEvent COPPER_DISC_HIT = register("entity.copper_disc.hit");
    /// Being deflected: a ringing metal bing, bong or clink.
    public static final SoundEvent COPPER_DISC_DEFLECT = register("entity.copper_disc.deflect");
    /// Turning back to its owner: always the long, reverberating bong of the deflection sounds.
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
