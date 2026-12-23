package me.gv0id.arbalests.sound;

import me.gv0id.arbalests.Arbalests;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/// The mod's own sounds, all CC0, from Kenney's Impact Sounds: see
/// assets/arbalests/sounds/copper_disc/CREDITS.txt.
public final class ModSounds {
    /// Being thrown: a heavy bell, played quietly under the vanilla trident throw.
    public static final SoundEvent COPPER_DISC_THROW = register("entity.copper_disc.throw");
    /// Bouncing off or landing on a block: a heavy glass impact.
    public static final SoundEvent COPPER_DISC_BOUNCE = register("entity.copper_disc.bounce");
    /// Skipping off water: a light knock.
    public static final SoundEvent COPPER_DISC_WATER_BOUNCE = register("entity.copper_disc.water_bounce");
    /// Hitting a mob: a heavy plate, played quietly.
    public static final SoundEvent COPPER_DISC_HIT = register("entity.copper_disc.hit");
    /// Being deflected, or deflecting another projectile: a light glass tap.
    public static final SoundEvent COPPER_DISC_DEFLECT = register("entity.copper_disc.deflect");
    /// A pick-like strike: the sound of turning back, and under a deflection by a player.
    public static final SoundEvent COPPER_DISC_STRIKE = register("entity.copper_disc.strike");
    /// The halo breaking at full instability: vanilla's glass break, and the amethyst break as a chime under it.
    public static final SoundEvent COPPER_DISC_SHATTER = register("entity.copper_disc.shatter");
    public static final SoundEvent COPPER_DISC_SHATTER_CHIME = register("entity.copper_disc.shatter_chime");
    /// A flick: a quick swish, with a bell chime under it (CC0, from OpenGameArt; see the sounds' CREDITS.txt).
    public static final SoundEvent COPPER_DISC_FLICK = register("entity.copper_disc.flick");
    public static final SoundEvent COPPER_DISC_FLICK_CHIME = register("entity.copper_disc.flick_chime");
    /// A cosmic disc's boom: the End's sky flash, carried by the mod so it plays before 1.21.9 too.
    public static final SoundEvent COPPER_DISC_COSMIC_BOOM = register("entity.copper_disc.cosmic_boom");
    /// The glitch of something going through a cosmic portal.
    public static final SoundEvent COSMIC_PORTAL_GLITCH = register("entity.cosmic_portal.glitch");
    /// A claimed disc's explosion echoing out of an end portal, opened or not (see PortalEcho).
    public static final SoundEvent COSMIC_PORTAL_ECHO_OPENED = register("entity.cosmic_portal.echo_opened", me.gv0id.arbalests.util.PortalEcho.OPENED_HEARD);
    public static final SoundEvent COSMIC_PORTAL_ECHO = register("entity.cosmic_portal.echo", me.gv0id.arbalests.util.PortalEcho.UNOPENED_HEARD);

    /// The far shockwave of a claimed Cosmic Disc getting to whoever hears it (see ClaimBoomSound): the hit of it, the blast
    /// under that, and its rumble trailing off (all vanilla's).
    public static final SoundEvent COSMIC_WAVE_HIT = register("entity.cosmic_wave.hit");
    public static final SoundEvent COSMIC_WAVE_BLAST = register("entity.cosmic_wave.blast");
    public static final SoundEvent COSMIC_WAVE_RUMBLE = register("entity.cosmic_wave.rumble");
    /// The same from near by, in the middle of it: one deep explosion.
    public static final SoundEvent COSMIC_BLAST_NEAR = register("entity.cosmic_blast.near");
    /// The flash of it, heard at once from far off: the End's sky flash, made much louder.
    public static final SoundEvent COSMIC_BLAST_FAR_FLASH = register("entity.cosmic_blast.far_flash");
    /// Heard only while looking at it from far off (see StareSound): glitches, and what is eerier.
    public static final SoundEvent COSMIC_BLAST_STARE_GLITCH = register("entity.cosmic_blast.stare_glitch");
    public static final SoundEvent COSMIC_BLAST_STARE = register("entity.cosmic_blast.stare");
    /// A waiting Cosmic Disc: the void breathing round it all the time, the glitches heard now and then, and the build-up as
    /// it is claimed.
    public static final SoundEvent COSMIC_DISC_HUM = register("entity.cosmic_disc.hum");
    public static final SoundEvent COSMIC_DISC_GLITCH = register("entity.cosmic_disc.glitch");
    public static final SoundEvent COSMIC_DISC_RAMP_UP = register("entity.cosmic_disc.ramp_up");

    private ModSounds() {
    }

    /// One heard to just this far off (blocks; sounds.json has it too, for how it fades).
    private static SoundEvent register(String name, float range) {
        return Registry.register(BuiltInRegistries.SOUND_EVENT, Arbalests.identifierOf(name),
                SoundEvent.createFixedRangeEvent(Arbalests.identifierOf(name), range));
    }

    private static SoundEvent register(String name) {
        return Registry.register(BuiltInRegistries.SOUND_EVENT, Arbalests.identifierOf(name),
                SoundEvent.createVariableRangeEvent(Arbalests.identifierOf(name)));
    }

    /// Loads the class, registering the sounds.
    public static void init() {
    }
}
