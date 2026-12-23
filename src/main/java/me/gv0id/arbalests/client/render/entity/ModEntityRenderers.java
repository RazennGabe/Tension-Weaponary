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
        me.gv0id.arbalests.entity.projectile.MusicDiscEntity.QUAKE_TICK = me.gv0id.arbalests.client.render.QuakingGround::tick;
        me.gv0id.arbalests.entity.projectile.MusicDiscEntity.QUAKE_FORGET = me.gv0id.arbalests.client.render.QuakingGround::forget;
        me.gv0id.arbalests.entity.projectile.MusicDiscEntity.COSMIC_AMBIENT = me.gv0id.arbalests.client.sound.CosmicAmbientSound::start;
        registrar.register(ModEntityType.WIND_GALE, WindGaleEntityRenderer::new);
        registrar.register(ModEntityType.MUSIC_DISC, MusicDiscEntityRenderer::new);
        registrar.register(ModEntityType.END_CRYSTAL_PROJECTILE, EndCrystalProjectileEntityRenderer::new);
        registrar.register(ModEntityType.CUSTOM_ENDER_PEARL, ThrownItemRenderer::new);
        registrar.register(ModEntityType.CUSTOM_SNOWBALL, ThrownItemRenderer::new);
        registrar.register(ModEntityType.CUSTOM_FIREBALL, context -> new ThrownItemRenderer<>(context, 3.0F, true));
        registrar.register(ModEntityType.CUSTOM_EGG, ThrownItemRenderer::new);
        registrar.register(ModEntityType.SONIC_BOOM_PROJECTILE, SonicBoomProjectileRenderer::new);
        registrar.register(ModEntityType.WAKE_RING, WakeRingRenderer::new);
        registrar.register(ModEntityType.COSMIC_SPHERE, CosmicSphereRenderer::new);
        // A little screen shake for everyone who sees a flick land or a cosmic disc boom: within 32 blocks, in front
        // of them, nothing in the way; less the further off it is
        me.gv0id.arbalests.entity.projectile.MusicDiscEntity.SHAKE = (disc, degrees) -> {
            net.minecraft.client.player.LocalPlayer player = net.minecraft.client.Minecraft.getInstance().player;
            if (player == null) return;
            net.minecraft.world.phys.Vec3 to = disc.position().subtract(player.getEyePosition());
            double distance = to.length();
            if (distance > 32.0) return;
            if (distance > 2.0 && (to.scale(1.0 / distance).dot(player.getLookAngle()) < 0.3 || !player.hasLineOfSight(disc))) return;
            float strength = (float) (degrees * (1.0 - distance / 40.0));
            me.gv0id.arbalests.client.render.CameraShake.start(strength, 0.25F);
        };
        me.gv0id.arbalests.entity.effect.WakeRingEntity.TICK_RING = ring -> {
            me.gv0id.arbalests.client.particles.AngularBoomlParticle particle = (me.gv0id.arbalests.client.particles.AngularBoomlParticle) ring;
            particle.tick();
            return particle.isAlive();
        };
    }
}
