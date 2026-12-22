package me.gv0id.arbalests.mixin.client;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
//? if >=1.21.6 {
/*import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
*///?} else {
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;

/// Limits how many copies of each of this mod's sounds play at once: past the budget, a new copy stops the oldest
/// one still playing (so a flurry of disc hits stays a few clear sounds, and the game's sound channels don't run out).
@Mixin(SoundManager.class)
public abstract class SoundManagerMixin {
    /// Copies of one sound that can play at once; song notes get a few more (chords, several discs).
    @Unique
    private static final int ARBALESTS_SOUND_BUDGET = 3;
    @Unique
    private static final int ARBALESTS_NOTE_BUDGET = 6;

    @Unique
    private final Map<ResourceLocation, ArrayDeque<SoundInstance>> arbalests$playing = new HashMap<>();

    @Shadow
    public abstract void stop(SoundInstance sound);

    @Shadow
    public abstract boolean isActive(SoundInstance sound);

    //? if >=1.21.6 {
    /*@Inject(method = "play", at = @At("HEAD"))
    private void arbalests$limitStacking(SoundInstance sound, CallbackInfoReturnable<?> ci) {
    *///?} else {
    @Inject(method = "play", at = @At("HEAD"))
    private void arbalests$limitStacking(SoundInstance sound, CallbackInfo ci) {
    //?}
        //? if >=1.21.11 {
        /*ResourceLocation id = sound.getIdentifier();
        *///?} else {
        ResourceLocation id = sound.getLocation();
        //?}
        if (!"arbalests".equals(id.getNamespace())) return;
        ArrayDeque<SoundInstance> playing = this.arbalests$playing.computeIfAbsent(id, key -> new ArrayDeque<>());
        playing.removeIf(instance -> !this.isActive(instance));
        int budget = id.getPath().startsWith("disc_note.") ? ARBALESTS_NOTE_BUDGET : ARBALESTS_SOUND_BUDGET;
        while (playing.size() >= budget) {
            this.stop(playing.removeFirst());
        }
        playing.addLast(sound);
    }
}
