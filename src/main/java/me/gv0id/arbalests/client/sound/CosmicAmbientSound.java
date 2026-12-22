package me.gv0id.arbalests.client.sound;

import me.gv0id.arbalests.entity.projectile.MusicDiscEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/// The End's sound (its music) following a cosmic disc: it fades in as the disc turns cosmic and fades out once the
/// disc stops being cosmic (or is gone).
public final class CosmicAmbientSound extends AbstractTickableSoundInstance {
    private static final float MAX_VOLUME = 1.0F;
    private static final float FADE_IN = 0.1F;
    private static final float FADE_OUT = 0.05F;

    private final MusicDiscEntity disc;

    private CosmicAmbientSound(MusicDiscEntity disc) {
        super(SoundEvents.MUSIC_END.value(), SoundSource.NEUTRAL, disc.getRandom());
        this.disc = disc;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.01F;
        this.pitch = 1.0F;
        this.follow();
    }

    public static void start(MusicDiscEntity disc) {
        Minecraft.getInstance().getSoundManager().play(new CosmicAmbientSound(disc));
    }

    private void follow() {
        this.x = this.disc.getX();
        this.y = this.disc.getY();
        this.z = this.disc.getZ();
    }

    @Override
    public void tick() {
        boolean on = !this.disc.isRemoved() && this.disc.isCosmic();
        if (!this.disc.isRemoved()) this.follow();
        this.volume = on ? Math.min(MAX_VOLUME, this.volume + FADE_IN) : this.volume - FADE_OUT;
        if (this.volume <= 0.0F) this.stop();
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }
}
