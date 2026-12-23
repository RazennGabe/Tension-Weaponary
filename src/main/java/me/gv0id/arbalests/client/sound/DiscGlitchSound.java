package me.gv0id.arbalests.client.sound;

import java.util.HashMap;
import java.util.Map;

import me.gv0id.arbalests.entity.projectile.MusicDiscEntity;
import me.gv0id.arbalests.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/// What a waiting Cosmic Disc sounds like: the void breathing round it all the time, and glitches, one now and then, more
/// often the nearer whoever hears them is. As its owner clicks it both die away under a build-up, which leaves a moment of
/// silence before it goes off (see ClaimBoomSound).
public final class DiscGlitchSound extends AbstractTickableSoundInstance {
    /// How far off they are heard (blocks; as attenuation_distance in sounds.json), and how long from one glitch to the next
    /// at most, right by the disc and that far off (ticks; at least half as long).
    private static final double RANGE = 24.0;
    private static final int GAP_NEAR = 60;
    private static final int GAP_FAR = 180;
    /// How long after the click whatever is still sounding takes to die away (ticks), and the breath to come in.
    private static final float FADE = 30.0F;
    private static final float COME_IN = 40.0F;
    /// How often a breath that isn't there is started anew (ticks).
    private static final int RETRY = 20;

    /// By disc: when its next glitch comes (the disc's ticks), and its breath.
    private static final Map<Integer, Integer> NEXT = new HashMap<>();
    private static final Map<Integer, DiscGlitchSound> HUMS = new HashMap<>();

    private enum Kind { HUM, GLITCH, RAMP_UP }

    private final MusicDiscEntity disc;
    private final Kind kind;
    private int age;

    private DiscGlitchSound(MusicDiscEntity disc, SoundEvent sound, float pitch, Kind kind) {
        super(sound, SoundSource.NEUTRAL, disc.getRandom());
        this.disc = disc;
        this.kind = kind;
        this.pitch = pitch;
        if (kind == Kind.HUM) {
            this.looping = true;
            this.delay = 0;
            this.volume = 0.0F;
        }
        this.follow();
    }

    /// Each client tick of a waiting disc (claim: ticks since its owner clicked it, below 0 before that).
    public static void tick(MusicDiscEntity disc, float claim) {
        if (claim >= 0.0F) {
            // (still there to be told by: not begun yet. Come upon later, it is too late to start it)
            if (NEXT.remove(disc.getId()) != null && claim < 5.0F) play(new DiscGlitchSound(disc, ModSounds.COSMIC_DISC_RAMP_UP, 1.0F, Kind.RAMP_UP));
            return;
        }
        net.minecraft.world.entity.Entity viewer = Minecraft.getInstance().getCameraEntity();
        if (viewer == null) return;
        double distance = viewer.position().distanceTo(disc.position());
        if (distance < RANGE && disc.tickCount % RETRY == 0) breathe(disc);
        Integer next = NEXT.get(disc.getId());
        // (sooner, come nearer since)
        if (next == null || next - disc.tickCount > gap(distance)) NEXT.put(disc.getId(), disc.tickCount + wait(distance));
        else if (disc.tickCount >= next) {
            NEXT.put(disc.getId(), disc.tickCount + wait(distance));
            if (distance < RANGE) play(new DiscGlitchSound(disc, ModSounds.COSMIC_DISC_GLITCH, 0.9F + 0.2F * (float) Math.random(), Kind.GLITCH));
        }
    }

    public static void forget(MusicDiscEntity disc) {
        NEXT.remove(disc.getId());
        DiscGlitchSound hum = HUMS.remove(disc.getId());
        if (hum != null) hum.stop();
    }

    private static void breathe(MusicDiscEntity disc) {
        DiscGlitchSound hum = HUMS.get(disc.getId());
        // (gone too when the sounds were reloaded)
        if (hum != null && !hum.isStopped() && Minecraft.getInstance().getSoundManager().isActive(hum)) return;
        hum = new DiscGlitchSound(disc, ModSounds.COSMIC_DISC_HUM, 1.0F, Kind.HUM);
        HUMS.put(disc.getId(), hum);
        play(hum);
    }

    private static int gap(double distance) {
        return (int) (GAP_NEAR + (GAP_FAR - GAP_NEAR) * Math.min(1.0, distance / RANGE));
    }

    private static int wait(double distance) {
        return (int) (gap(distance) * (0.5 + 0.5 * Math.random()));
    }

    private static void play(DiscGlitchSound sound) {
        Minecraft.getInstance().getSoundManager().play(sound);
    }

    private void follow() {
        this.x = this.disc.getX();
        this.y = this.disc.getY();
        this.z = this.disc.getZ();
    }

    /// (the breath comes in from nothing)
    @Override
    public boolean canStartSilent() {
        return this.kind == Kind.HUM;
    }

    @Override
    public void tick() {
        if (!this.disc.isRemoved()) this.follow();
        if (this.kind == Kind.RAMP_UP) return;
        float claim = this.disc.claimTime(0.0F);
        float loud = claim >= 0.0F ? Math.max(0.0F, 1.0F - claim / FADE) : 1.0F;
        if (this.kind == Kind.HUM) {
            loud *= Math.min(1.0F, ++this.age / COME_IN);
            // (picked up, broken or left behind)
            if (this.disc.isRemoved() || !this.disc.isInert()) this.stop();
        }
        this.volume = loud;
        if (claim >= FADE) this.stop();
    }
}
