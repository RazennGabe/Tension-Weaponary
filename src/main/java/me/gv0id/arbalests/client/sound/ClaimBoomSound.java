package me.gv0id.arbalests.client.sound;

import me.gv0id.arbalests.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/// The boom of a claimed Cosmic Disc (see CosmicSphereEntity), from where it goes off, as its shockwave gets there. From
/// far off, as loud however far (it is seen from anywhere too): the End's sky flash, a hit with a blast deep under it, and a
/// rumble rolling on after it has gone by, trailing off (some twenty seconds in all). Near by, another: see near.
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

    /// The whole boom, as its shockwave gets to someone this far off (blocks): near by a sound of its own, from the middle
    /// of it, going over into the far one round FAR blocks (gone by FAR + BLEND, the far one from FAR - BLEND on).
    public static void play(double x, double y, double z, double distance) {
        double over = Math.max(0.0, Math.min(1.0, (distance - FAR + BLEND) / (2.0 * BLEND)));
        // (as loud all the way across)
        near(x, y, z, (float) Math.cos(over * Math.PI / 2.0));
        roll(x, y, z, (float) Math.sin(over * Math.PI / 2.0));
    }

    private static final double FAR = 200.0;
    private static final double BLEND = 50.0;

    private static void near(double x, double y, double z, float loud) {
        if (loud < 0.01F) return;
        var sounds = Minecraft.getInstance().getSoundManager();
        sounds.play(new ClaimBoomSound(ModSounds.COSMIC_BLAST_SMASH, loud, 0.7F, x, y, z));
        sounds.play(new ClaimBoomSound(ModSounds.COSMIC_BLAST_DEEP, 0.45F * loud, 0.5F, x, y, z));
        sounds.playDelayed(new ClaimBoomSound(ModSounds.COSMIC_BLAST_WIND, loud, 0.55F, x, y, z), 1);
        sounds.playDelayed(new ClaimBoomSound(ModSounds.COSMIC_BLAST_SWEEP, loud, 0.5F, x, y, z), 2);
        sounds.playDelayed(new ClaimBoomSound(ModSounds.COSMIC_BLAST_ECHO, 0.55F * loud, 0.6F, x, y, z), 3);
        // (as its inner edge sets off, putting everything back)
        sounds.playDelayed(new ClaimBoomSound(ModSounds.COSMIC_BLAST_BACK, 0.9F * loud, 0.55F, x, y, z), me.gv0id.arbalests.entity.effect.CosmicSphereEntity.CLEAR_AFTER);
    }

    private static void roll(double x, double y, double z, float loud) {
        if (loud < 0.01F) return;
        var sounds = Minecraft.getInstance().getSoundManager();
        sounds.play(new ClaimBoomSound(ModSounds.COPPER_DISC_COSMIC_BOOM, loud, 1.0F, x, y, z));
        sounds.play(new ClaimBoomSound(ModSounds.COSMIC_WAVE_HIT, 0.8F * loud, 0.6F, x, y, z));
        sounds.play(new ClaimBoomSound(ModSounds.COSMIC_WAVE_BLAST, loud, 0.5F, x, y, z));
        // (one roll of it into the next, each softer; at half speed each goes on for about fifteen seconds)
        sounds.playDelayed(new ClaimBoomSound(ModSounds.COSMIC_WAVE_RUMBLE, loud, 0.55F, x, y, z), 6);
        sounds.playDelayed(new ClaimBoomSound(ModSounds.COSMIC_WAVE_RUMBLE, 0.6F * loud, 0.5F, x, y, z), 60);
        sounds.playDelayed(new ClaimBoomSound(ModSounds.COSMIC_WAVE_RUMBLE, 0.35F * loud, 0.5F, x, y, z), 130);
    }
}
