package me.gv0id.arbalests.client.particles;

import me.gv0id.arbalests.client.particles.cosmic.*;
import me.gv0id.arbalests.client.particles.experimental.LazerBeamParticle;
import me.gv0id.arbalests.client.particles.fireball.*;
import me.gv0id.arbalests.client.particles.snow.SnowFlakeParticle;
import me.gv0id.arbalests.client.particles.snow.SnowGustEmitterParticle;
import me.gv0id.arbalests.client.particles.snow.SnowGustParticle;
import net.minecraft.client.particle.GustParticle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;

public class ModParticles {
    /// How opaque the Copper Disc's shockwave rings start.
    private static final float DISC_RING_ALPHA = 0.6F;


    /// Disc trails lie in the disc's plane, narrow to a point and fade out completely.
    static RibbonTrailParticle.Factory defaultDiscFactory(SpriteSet spriteProvider){
        return new RibbonTrailParticle.Factory(spriteProvider, new RibbonTrailParticle.Style(0.0F, 1.0F, 0.0F, true));
    }


    /// Implemented by each loader (Fabric ParticleFactoryRegistry / NeoForge RegisterParticleProvidersEvent).
    /// Same shape as vanilla's (private) ParticleEngine.SpriteParticleRegistration
    @FunctionalInterface
    public interface SpriteFactory<T extends ParticleOptions> {
        ParticleProvider<T> create(SpriteSet sprites);
    }

    public interface Registrar {
        /// Provider built from the particle's sprite set (textures from assets/arbalests/particles/<id>.json)
        <T extends ParticleOptions> void register(ParticleType<T> type, SpriteFactory<T> factory);
        /// Provider without sprites
        <T extends ParticleOptions> void register(ParticleType<T> type, ParticleProvider<T> provider);
    }

    public static void register(Registrar registrar){
        registrar.register(me.gv0id.arbalests.particle.ModParticles.STRAFE, GustParticle.SmallProvider::new);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.LIGHT_FLASH, LightFlashParticle.Factory::new);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.SMALL_LIGHT_FLASH, LightFlashParticle.SmallFactory::new);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.RETURN_FLASH, ReturnFlashParticle.Factory::plain);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.RETURN_COSMIC_FLASH, ReturnFlashParticle.Factory::cosmic);

        registrar.register(me.gv0id.arbalests.particle.ModParticles.BOOM, BoomParticle.Factory::new);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.RED_BOOM, BoomParticle.RedFactory::new);

        registrar.register(me.gv0id.arbalests.particle.ModParticles.COSMIC_EXPANDING_BOOM, CosmicExpansionBoomParticle.Factory::new);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.COSMIC_ANGULAR_BOOM, CosmicAngularBoomParticle.Factory::new);

        registrar.register(me.gv0id.arbalests.particle.ModParticles.COLORED_BOOM, ColoredBoomParticle.Factory::new);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.ANGULAR_BOOM, AngularBoomlParticle.Factory::new);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.DISC_BOOM, sprites -> new AngularBoomlParticle.Factory(sprites, 0.07F, 6).faded(0.85F).fixedSize(1.07F));
        registrar.register(me.gv0id.arbalests.particle.ModParticles.COSMIC_STRIKE, sprites -> new AngularBoomlParticle.Factory(sprites, 0.07F, 6).fixedSize(1.07F).lateFade().cosmic());
        registrar.register(me.gv0id.arbalests.particle.ModParticles.DISC_RAINBOW_RING, sprites -> new AngularBoomlParticle.Factory(sprites, 0.08F, 20).faded(0.9F).lateFade().sizedByParameter().rainbow());
        registrar.register(me.gv0id.arbalests.particle.ModParticles.COSMIC_RING, sprites -> new AngularBoomlParticle.Factory(sprites, 0.08F, 7).faded(0.9F).lateFade().sizedByParameter().cosmic());
        registrar.register(me.gv0id.arbalests.particle.ModParticles.COSMIC_RESTING_RING, sprites -> new AngularBoomlParticle.Factory(sprites, 0.04F, 24).faded(0.9F).lateFade().sizedByParameter().cosmic().onGround());
        registrar.register(me.gv0id.arbalests.particle.ModParticles.DISC_CLASH_BOOM, sprites -> new AngularBoomlParticle.Factory(sprites, 0.09F, 7).faded(0.92F).fixedSize());
        registrar.register(me.gv0id.arbalests.particle.ModParticles.DISC_STRIKE_RING, sprites -> new AngularBoomlParticle.Factory(sprites, 0.08F, 6).faded(0.85F).lateFade().sizedByParameter());
        registrar.register(me.gv0id.arbalests.particle.ModParticles.DISC_LOCK_RING, sprites -> new AngularBoomlParticle.Factory(sprites, 0.025F, 6).faded(0.85F).lateFade().sizedByParameter());
        registrar.register(me.gv0id.arbalests.particle.ModParticles.DISC_TARGET_BOOM, sprites -> new AngularBoomlParticle.Factory(sprites, 0.05F, 6).faded(1.0F).lightened(0.55F).lateFade().sizedByParameter());
        registrar.register(me.gv0id.arbalests.particle.ModParticles.DISC_WAKE_BOOM, sprites -> new AngularBoomlParticle.Factory(sprites, 0.045F, 8).faded(1.0F).waterTinted().waterOnly().glowing().lateFade().sizedByParameter().beforeWater());
        registrar.register(me.gv0id.arbalests.particle.ModParticles.DISC_WATER_BOOM, sprites -> new AngularBoomlParticle.Factory(sprites, 0.06F).waterMaterial().lateFade().sizedByParameter());
        registrar.register(me.gv0id.arbalests.particle.ModParticles.DISC_WALL_BOOM, sprites -> new AngularBoomlParticle.Factory(sprites, 0.03F, 5).faded(DISC_RING_ALPHA).lateFade().sizedByParameter());

        // Snow Gust
        registrar.register(me.gv0id.arbalests.particle.ModParticles.SNOW_FLAKE, SnowFlakeParticle.Factory::new);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.SNOW_GUST, SnowGustParticle.Factory::new);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.SNOW_GUST_EMITTER, new SnowGustEmitterParticle.Factory(0, 3));

        // Fire Gust
        registrar.register(me.gv0id.arbalests.particle.ModParticles.FIRE, FireParticle.Factory::new);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.FIRE_GUST, FireGustParticle.Factory::new);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.FIRE_GUST_EMITTER, new FireGustEmitterParticle.Factory( 0, 3));

        // Ender Gust
        registrar.register(me.gv0id.arbalests.particle.ModParticles.ENDER_GUST, CosmicBoomParticle.Factory::new);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.ENDER_GUST_EMITTER, new EnderGustEmitterParticle.Factory( 0, 3));

        //
        registrar.register(me.gv0id.arbalests.particle.ModParticles.ENDER_TRAIL,
                (spriteProvider) -> new ShadedProjectileTrailParticle.Factory(spriteProvider, 0.3f, 0.0F, 1.0F, 0.0F , 14));

        //
        registrar.register(me.gv0id.arbalests.particle.ModParticles.STREAK, StreaklParticle.Factory::new);

        // Fire End Crystal Explosion
        registrar.register(me.gv0id.arbalests.particle.ModParticles.FIRE_BOOM, FireBoomParticle.Factory::new);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.FIRE_BOOM_EMITTER, new FireBoomEmitterParticle.Factory(0, 3));

        // Shaded Cosmic End Crystal Explosion
        registrar.register(me.gv0id.arbalests.particle.ModParticles.COSMIC_BOOM, CosmicBoomParticle.Factory::new);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.COSMIC_SPARK, CosmicBoomParticle.SparkFactory::new);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.COSMIC_RESTING_SPARK, CosmicBoomParticle.FloatingSparkFactory::new);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.COSMIC_SPHERE, CosmicBoomParticle.SphereFactory::new);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.COSMIC_CLAIM, CosmicBoomParticle.ClaimFactory::new);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.COSMIC_CLAIM_ECHO, CosmicBoomParticle.ClaimEchoFactory::new);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.COSMIC_MARK, CosmicBoomParticle.MarkFactory::new);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.SMALL_COSMIC_BOOM, CosmicBoomParticle.SmallFactory::new);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.COSMIC_BOOM_EMITTER, new CosmicBoomEmiterParticle.Factory( 5, 6, 0));
        registrar.register(me.gv0id.arbalests.particle.ModParticles.COSMIC_FAR_BOOM, new CosmicBoomEmiterParticle.FarFactory(false));
        registrar.register(me.gv0id.arbalests.particle.ModParticles.COSMIC_PORTAL_BOOM, new CosmicBoomEmiterParticle.FarFactory(true));

        // Sonic Boom
        registrar.register(me.gv0id.arbalests.particle.ModParticles.SONIC_BOOM, AngularSonicBoomParticle.Factory::new);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.SONIC_BEAM,
                (spriteProvider) -> new LazerBeamParticle.Factory(spriteProvider, 0.5f, -1F, 1.0F, 0.0F , 5));

        // Disc Trails
        registrar.register(me.gv0id.arbalests.particle.ModParticles.TRAIL, ModParticles::defaultDiscFactory);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.COSMIC_DISC_TRAIL, sprites -> new RibbonTrailParticle.Factory(sprites, new RibbonTrailParticle.Style(0.0F, 1.0F, 0.0F, true)).cosmic());
        registrar.register(me.gv0id.arbalests.particle.ModParticles.GENERIC_DISC_TRAIL, ModParticles::defaultDiscFactory);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.COPPER_DISC_TRAIL, ModParticles::defaultDiscFactory);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.D13_TRAIL, ModParticles::defaultDiscFactory);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.D5_TRAIL, ModParticles::defaultDiscFactory);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.CHIRP_TRAIL, ModParticles::defaultDiscFactory);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.CREATOR_TRAIL, ModParticles::defaultDiscFactory);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.CREATOR_MUSIC_BOX_TRAIL, ModParticles::defaultDiscFactory);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.FAR_TRAIL, ModParticles::defaultDiscFactory);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.MELLOHI_TRAIL, ModParticles::defaultDiscFactory);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.OTHERSIDE_TRAIL, ModParticles::defaultDiscFactory);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.PIGSTEP_TRAIL, ModParticles::defaultDiscFactory);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.PRECIPICE_TRAIL, ModParticles::defaultDiscFactory);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.RELIC_TRAIL, ModParticles::defaultDiscFactory);
        registrar.register(me.gv0id.arbalests.particle.ModParticles.WARD_TRAIL, ModParticles::defaultDiscFactory);

        // Experimental
        registrar.register(me.gv0id.arbalests.particle.ModParticles.EXPERIMENTAL_TRAIL,
                (spriteProvider) -> new RibbonTrailParticle.Factory(spriteProvider, new RibbonTrailParticle.Style(0.0F, 1.0F, 0.1F, false, true)));

    }

}
