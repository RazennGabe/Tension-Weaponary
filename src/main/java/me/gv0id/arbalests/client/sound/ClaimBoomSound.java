package me.gv0id.arbalests.client.sound;

import me.gv0id.arbalests.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/// The boom of a claimed Cosmic Disc (see CosmicSphereEntity): the End's sky flash, from where it goes off, as loud
/// however far off (it is seen from anywhere too), as its shockwave gets there: a hit, with
/// a blast deep under it, and a rumble rolling on after it has gone by, trailing off (some twenty seconds in all).
public final class ClaimBoomSound extends AbstractSoundInstance {
    private ClaimBoomSound(net.minecraft.sounds.SoundEvent sound, float volume, float pitch, double x, double y, double z) {
        super(sound, SoundSource.NEUTRAL, RandomSource.create());
        this.volume = volume;
        this.pitch = pitch;
        this.x = x;
        this.y = y;
        this.z = z;
        this.attenuation = SoundInstance.Attenuation.NONE;
    }

    /// A waiting disc's shockwave getting to whoever hears it (see QuakingGround): the same flash, softer with distance, to
    /// this far off (blocks).
    public static void wave(net.minecraft.world.phys.Vec3 at, float range) {
        ClaimBoomSound sound = new ClaimBoomSound(ModSounds.COPPER_DISC_COSMIC_BOOM, range / 16.0F, 0.9F + (float) Math.random() * 0.3F, at.x, at.y, at.z);
        sound.attenuation = SoundInstance.Attenuation.LINEAR;
        Minecraft.getInstance().getSoundManager().play(sound);
    }

    /// Just as it goes off, long before its shockwave gets there: a small flash from its way, the same from any distance, for
    /// whoever is far off to look round at it.
    public static void far(double x, double y, double z) {
        Minecraft.getInstance().getSoundManager().play(new ClaimBoomSound(ModSounds.COPPER_DISC_COSMIC_BOOM, 0.35F, 1.2F, x, y, z));
    }

    /// The whole boom (flash: with the End's sky flash; not right by it, where it is too much).
    public static void play(double x, double y, double z, boolean flash) {
        var sounds = Minecraft.getInstance().getSoundManager();
        if (flash) sounds.play(new ClaimBoomSound(ModSounds.COPPER_DISC_COSMIC_BOOM, 1.0F, 1.0F, x, y, z));
        sounds.play(new ClaimBoomSound(ModSounds.COSMIC_WAVE_HIT, 0.8F, 0.6F, x, y, z));
        sounds.play(new ClaimBoomSound(ModSounds.COSMIC_WAVE_BLAST, 1.0F, 0.5F, x, y, z));
        // (one roll of it into the next, each softer; at half speed each goes on for about fifteen seconds)
        sounds.playDelayed(new ClaimBoomSound(ModSounds.COSMIC_WAVE_RUMBLE, 1.0F, 0.55F, x, y, z), 6);
        sounds.playDelayed(new ClaimBoomSound(ModSounds.COSMIC_WAVE_RUMBLE, 0.6F, 0.5F, x, y, z), 60);
        sounds.playDelayed(new ClaimBoomSound(ModSounds.COSMIC_WAVE_RUMBLE, 0.35F, 0.5F, x, y, z), 130);
    }
}
