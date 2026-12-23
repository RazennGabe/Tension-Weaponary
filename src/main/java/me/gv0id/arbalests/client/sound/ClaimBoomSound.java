package me.gv0id.arbalests.client.sound;

import me.gv0id.arbalests.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/// The boom of a claimed Cosmic Disc (see CosmicSphereEntity): the End's sky flash, from where it goes off, as loud
/// however far off (it is seen from anywhere too), as its shockwave gets there.
public final class ClaimBoomSound extends AbstractSoundInstance {
    private ClaimBoomSound(double x, double y, double z) {
        super(ModSounds.COPPER_DISC_COSMIC_BOOM, SoundSource.NEUTRAL, RandomSource.create());
        this.x = x;
        this.y = y;
        this.z = z;
        this.attenuation = SoundInstance.Attenuation.NONE;
    }

    public static void play(double x, double y, double z) {
        Minecraft.getInstance().getSoundManager().play(new ClaimBoomSound(x, y, z));
    }
}
