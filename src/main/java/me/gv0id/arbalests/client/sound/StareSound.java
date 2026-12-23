package me.gv0id.arbalests.client.sound;

import me.gv0id.arbalests.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/// What is heard of a claimed Cosmic Disc's explosion from far off, for as long as it is there (see CosmicSphereEntity),
/// from its way, as loud from however far: glitches, more of them the longer it goes on, and now and then something eerier.
/// In the End too, from where it would be there.
public final class StareSound extends AbstractSoundInstance {
    /// How long from one glitch to the next as it begins and as it ends, and from one eerie sound to the next (ticks; at
    /// least half as long).
    private static final float GAP_FIRST = 70.0F;
    private static final float GAP_LAST = 36.0F;
    private static final float GAP_EERIE = 150.0F;
    /// How long after either of them the other waits at least (ticks), and how loud they are.
    private static final float APART = 26.0F;
    private static final float LOUD = 0.35F;

    /// One explosion's: when its next ones come (its ticks).
    public static final class Watch {
        private float glitch = 12.0F;
        private float eerie = 20.0F;

        /// Each tick it is there for someone far off (on: how far along it is, 0 to 1).
        public void tick(Vec3 at, int age, float on) {
            if (age >= this.glitch) {
                this.glitch = age + pause(GAP_FIRST + (GAP_LAST - GAP_FIRST) * on);
                this.eerie = Math.max(this.eerie, age + APART);
                play(ModSounds.COSMIC_BLAST_STARE_GLITCH, 0.7F + 0.5F * (float) Math.random(), at);
            }
            if (age >= this.eerie) {
                this.eerie = age + pause(GAP_EERIE);
                this.glitch = Math.max(this.glitch, age + APART);
                play(ModSounds.COSMIC_BLAST_STARE, 0.7F + 0.25F * (float) Math.random(), at);
            }
        }
    }

    private StareSound(SoundEvent sound, float pitch, Vec3 at) {
        super(sound, SoundSource.NEUTRAL, net.minecraft.util.RandomSource.create());
        this.volume = LOUD;
        this.pitch = pitch;
        this.x = at.x;
        this.y = at.y;
        this.z = at.z;
        // (as loud from however far)
        this.attenuation = SoundInstance.Attenuation.NONE;
    }

    private static float pause(float gap) {
        return gap * (0.5F + 0.5F * (float) Math.random());
    }

    private static void play(SoundEvent sound, float pitch, Vec3 at) {
        Minecraft.getInstance().getSoundManager().play(new StareSound(sound, pitch, at));
    }
}
