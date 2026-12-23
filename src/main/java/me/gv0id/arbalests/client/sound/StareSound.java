package me.gv0id.arbalests.client.sound;

import me.gv0id.arbalests.client.render.CameraShake;
import me.gv0id.arbalests.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/// What is heard while looking at a claimed Cosmic Disc's explosion from far off (see CosmicSphereEntity): glitches, more and
/// more of them the longer it goes on, and something eerier under them. Looking away, they die away.
public final class StareSound extends AbstractTickableSoundInstance {
    /// How long from one glitch to the next as it begins and as it ends, and from one eerie sound to the next (ticks; at
    /// least half as long).
    private static final float GAP_FIRST = 26.0F;
    private static final float GAP_LAST = 9.0F;
    private static final float GAP_EERIE = 70.0F;
    /// How long they take to die away, looking away, and to come back (ticks).
    private static final float FADE = 8.0F;

    /// One explosion's: when its next ones come (its ticks).
    public static final class Watch {
        private float glitch = 12.0F;
        private float eerie = 20.0F;

        /// Each tick it can be looked at from far off (on: how far along it is, 0 to 1).
        public void tick(Vec3 at, int age, float on) {
            if (!CameraShake.inView(at.x, at.y, at.z)) return;
            if (age >= this.glitch) {
                this.glitch = age + pause(GAP_FIRST + (GAP_LAST - GAP_FIRST) * on);
                play(ModSounds.COSMIC_BLAST_STARE_GLITCH, 0.7F + 0.5F * (float) Math.random(), at);
            }
            if (age >= this.eerie) {
                this.eerie = age + pause(GAP_EERIE);
                play(ModSounds.COSMIC_BLAST_STARE, 0.7F + 0.25F * (float) Math.random(), at);
            }
        }
    }

    private StareSound(SoundEvent sound, float pitch, Vec3 at) {
        super(sound, SoundSource.NEUTRAL, net.minecraft.util.RandomSource.create());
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

    @Override
    public void tick() {
        float to = CameraShake.inView(this.x, this.y, this.z) ? 1.0F : 0.0F;
        this.volume += Math.max(-1.0F / FADE, Math.min(1.0F / FADE, to - this.volume));
    }
}
