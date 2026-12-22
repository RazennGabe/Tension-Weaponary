package me.gv0id.arbalests.client.render.entity;

import me.gv0id.arbalests.entity.ModEntityType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public final class ModEntityRenderers {
    /// Implemented by each loader (Fabric EntityRendererRegistry / NeoForge EntityRenderersEvent.RegisterRenderers).
    public interface Registrar {
        <T extends Entity> void register(EntityType<? extends T> type, EntityRendererProvider<T> provider);
    }

    private ModEntityRenderers() {
    }

    public static void register(Registrar registrar) {
        // Thrown discs play their music disc's song as they bounce and hit (client side)
        me.gv0id.arbalests.entity.projectile.MusicDiscEntity.SONG_TICK = me.gv0id.arbalests.client.sound.DiscSongPlayer::tick;
        me.gv0id.arbalests.entity.projectile.MusicDiscEntity.SONG_HIT = me.gv0id.arbalests.client.sound.DiscSongPlayer::hit;
        me.gv0id.arbalests.entity.projectile.MusicDiscEntity.SONG_RETURN = me.gv0id.arbalests.client.sound.DiscSongPlayer::turnBack;
        me.gv0id.arbalests.entity.projectile.MusicDiscEntity.SONG_DEFLECT = me.gv0id.arbalests.client.sound.DiscSongPlayer::deflect;
        me.gv0id.arbalests.entity.projectile.MusicDiscEntity.SONG_FORGET = me.gv0id.arbalests.client.sound.DiscSongPlayer::forget;
        registrar.register(ModEntityType.WIND_GALE, WindGaleEntityRenderer::new);
        registrar.register(ModEntityType.MUSIC_DISC, MusicDiscEntityRenderer::new);
        registrar.register(ModEntityType.END_CRYSTAL_PROJECTILE, EndCrystalProjectileEntityRenderer::new);
        registrar.register(ModEntityType.CUSTOM_ENDER_PEARL, ThrownItemRenderer::new);
        registrar.register(ModEntityType.CUSTOM_SNOWBALL, ThrownItemRenderer::new);
        registrar.register(ModEntityType.CUSTOM_FIREBALL, context -> new ThrownItemRenderer<>(context, 3.0F, true));
        registrar.register(ModEntityType.CUSTOM_EGG, ThrownItemRenderer::new);
        registrar.register(ModEntityType.SONIC_BOOM_PROJECTILE, SonicBoomProjectileRenderer::new);
        registrar.register(ModEntityType.WAKE_RING, WakeRingRenderer::new);
        // A little screen shake for whoever lands a flick
        me.gv0id.arbalests.entity.projectile.MusicDiscEntity.FLICK_SHAKE = id -> {
            net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
            if (minecraft.player != null && minecraft.player.getId() == id) me.gv0id.arbalests.client.render.CameraShake.start(0.8F, 0.25F);
        };
        me.gv0id.arbalests.entity.effect.WakeRingEntity.TICK_RING = ring -> {
            me.gv0id.arbalests.client.particles.AngularBoomlParticle particle = (me.gv0id.arbalests.client.particles.AngularBoomlParticle) ring;
            particle.tick();
            return particle.isAlive();
        };
    }
}
