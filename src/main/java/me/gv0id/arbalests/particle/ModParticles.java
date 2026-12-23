package me.gv0id.arbalests.particle;

import com.mojang.serialization.MapCodec;
import me.gv0id.arbalests.Arbalests;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import java.util.function.Function;

public class ModParticles{


    public static final ModParticleType STRAFE = register("strafe", true);
    public static final ModParticleType LIGHT_FLASH = register("light_flash", true);
    public static final ModParticleType SMALL_LIGHT_FLASH = register("small_light_flash", true);
    /// A returning disc's flash (x speed: the disc's entity id), and a cosmic one's.
    public static final ModParticleType RETURN_FLASH = register("return_flash", true);
    public static final ModParticleType RETURN_COSMIC_FLASH = register("return_cosmic_flash", true);
    public static final ModParticleType BOOM = register("boom", true);
    public static final ModParticleType RED_BOOM = register("red_boom", true);

    public static final ModParticleType COSMIC_EXPANDING_BOOM = register("cosmic_expanding_boom", true);
    public static final ParticleType<AngularColoredParticleEffect> COSMIC_ANGULAR_BOOM = register("cosmic_angular_boom", true, AngularColoredParticleEffect::createCodec, AngularColoredParticleEffect::createPacketCodec);

    public static final ParticleType<ColoredParticleEffect> COLORED_BOOM = register("colored_boom", true, ColoredParticleEffect::createCodec, ColoredParticleEffect::createPacketCodec);
    public static final ParticleType<AngularColoredParticleEffect> STREAK = register("streak", true, AngularColoredParticleEffect::createCodec, AngularColoredParticleEffect::createPacketCodec);
    public static final ParticleType<AngularColoredParticleEffect> ANGULAR_BOOM = register("angular_boom", true, AngularColoredParticleEffect::createCodec, AngularColoredParticleEffect::createPacketCodec);
    /// Shockwave ring of a Copper Disc struck by a player, facing its new direction.
    public static final ParticleType<AngularColoredParticleEffect> DISC_BOOM = register("disc_boom", true, AngularColoredParticleEffect::createCodec, AngularColoredParticleEffect::createPacketCodec);
    // The strike animation in cosmic colours (its black shows the end's starfield): a flick
    public static final ParticleType<AngularColoredParticleEffect> COSMIC_STRIKE = register("cosmic_strike", true, AngularColoredParticleEffect::createCodec, AngularColoredParticleEffect::createPacketCodec);
    /// Hitting another projectile, or being hit by one: the strike animation in the disc's colour.
    public static final ParticleType<AngularColoredParticleEffect> DISC_CLASH_BOOM = register("disc_clash_boom", true, AngularColoredParticleEffect::createCodec, AngularColoredParticleEffect::createPacketCodec);
    /// The sonic boom ring with a player's strike: white, like the strike.
    public static final ParticleType<AngularColoredParticleEffect> DISC_STRIKE_RING = register("disc_strike_ring", true, AngularColoredParticleEffect::createCodec, AngularColoredParticleEffect::createPacketCodec);
    // The shaded cosmic shockwave, sized by its spawner: a cosmic disc's rings
    public static final ParticleType<AngularColoredParticleEffect> COSMIC_RING = register("cosmic_ring", true, AngularColoredParticleEffect::createCodec, AngularColoredParticleEffect::createPacketCodec);
    /// A waiting Cosmic Disc's shockwave: a cosmic ring that lasts longer.
    public static final ParticleType<AngularColoredParticleEffect> COSMIC_RESTING_RING = register("cosmic_resting_ring", true, AngularColoredParticleEffect::createCodec, AngularColoredParticleEffect::createPacketCodec);
    // A flick's sonic boom: runs through the rainbow from the colour it is given
    public static final ParticleType<AngularColoredParticleEffect> DISC_RAINBOW_RING = register("disc_rainbow_ring", true, AngularColoredParticleEffect::createCodec, AngularColoredParticleEffect::createPacketCodec);
    /// Setting off toward a target, a tick after locking on: white and small.
    public static final ParticleType<AngularColoredParticleEffect> DISC_LOCK_RING = register("disc_lock_ring", true, AngularColoredParticleEffect::createCodec, AngularColoredParticleEffect::createPacketCodec);
    /// Skipping on water: flat on the surface.
    public static final ParticleType<AngularColoredParticleEffect> DISC_WATER_BOOM = register("disc_water_boom", true, AngularColoredParticleEffect::createCodec, AngularColoredParticleEffect::createPacketCodec);
    /// Hitting a mob and flying on to the next target, a tick later, facing the new way.
    public static final ParticleType<AngularColoredParticleEffect> DISC_TARGET_BOOM = register("disc_target_boom", true, AngularColoredParticleEffect::createCodec, AngularColoredParticleEffect::createPacketCodec);
    /// Flying fast underwater, in the water's colour; its size (times the base) rides in the previous-roll slot.
    public static final ParticleType<AngularColoredParticleEffect> DISC_WAKE_BOOM = register("disc_wake_boom", true, AngularColoredParticleEffect::createCodec, AngularColoredParticleEffect::createPacketCodec);
    /// Bouncing off a block: smaller and quicker still, flat on the block's face.
    public static final ParticleType<AngularColoredParticleEffect> DISC_WALL_BOOM = register("disc_wall_boom", true, AngularColoredParticleEffect::createCodec, AngularColoredParticleEffect::createPacketCodec);

    // Snow Gust
    public static final ModParticleType SNOW_FLAKE = register("snow_flake", true);
    public static final ModParticleType SNOW_GUST = register("snow_gust", true);
    public static final ModParticleType SNOW_GUST_EMITTER = register("snow_gust_emitter", true);

    // Fire Gust
    public static final ModParticleType FIRE = register("fire", true);
    public static final ModParticleType FIRE_GUST = register("fire_gust", true);
    public static final ModParticleType FIRE_GUST_EMITTER = register("fire_gust_emitter", true);

    // Ender Gust
    public static final ModParticleType ENDER_GUST = register("ender_gust", true);
    public static final ModParticleType ENDER_GUST_EMITTER = register("ender_gust_emitter", true);

    // Fire End Crystal Explosion
    public static final ModParticleType FIRE_BOOM = register("fire_boom", true);
    public static final ModParticleType FIRE_BOOM_EMITTER = register("fire_boom_emitter", true);

    // Sonic Boom
    public static final ParticleType<AngularColoredParticleEffect> SONIC_BOOM = register("sonic_boom", true, AngularColoredParticleEffect::createCodec, AngularColoredParticleEffect::createPacketCodec);
    public static final ParticleType<RecisableTrailParticleEffect> SONIC_BEAM = register("sonic_beam", true, RecisableTrailParticleEffect::createCodec, RecisableTrailParticleEffect::createPacketCodec);

    // Shaded Cosmic End Crystal Explosion
    public static final ModParticleType COSMIC_BOOM = register("cosmic_boom", false);
    public static final ModParticleType COSMIC_SPARK = register("cosmic_spark", true);
    /// A cosmic spark floating slowly up off the ground round a waiting Cosmic Disc.
    public static final ModParticleType COSMIC_RESTING_SPARK = register("cosmic_resting_spark", true);
    /// Sets off a CosmicSphereEntity where it is sent (a Cosmic Disc claimed); nothing of its own.
    public static final ModParticleType COSMIC_SPHERE = register("cosmic_sphere", true);
    /// Tells of a Cosmic Disc claimed where it is sent, however far off (see CosmicSphereEntity.told); nothing of its own.
    public static final ModParticleType COSMIC_CLAIM = register("cosmic_claim", true);
    /// The far-off sounds of a claimed disc's explosion, in the End, where it would be there; nothing of its own.
    public static final ModParticleType COSMIC_CLAIM_ECHO = register("cosmic_claim_echo", true);
    /// A big cosmic spark marking where a Cosmic Compass sent its disc.
    public static final ModParticleType COSMIC_MARK = register("cosmic_mark", true);
    public static final ModParticleType SMALL_COSMIC_BOOM = register("small_cosmic_boom", true);
    public static final ModParticleType COSMIC_BOOM_EMITTER = register("cosmic_boom_emitter", true);
    /// A cosmic explosion seen from further than the explosion itself reaches (any distance, no chunk needed).
    public static final ModParticleType COSMIC_FAR_BOOM = register("cosmic_far_boom", true);
    /// The harmless small cosmic explosion of a cosmic portal (the Cosmic Disc going through, an explosion's echo).
    public static final ModParticleType COSMIC_PORTAL_BOOM = register("cosmic_portal_boom", true);

    // Trails
    public static final ParticleType<RibbonTrailEffect> TRAIL = register("trail", true, RibbonTrailEffect::createCodec, RibbonTrailEffect::createPacketCodec);
    // Double Trail
    public static final ParticleType<TrailParticleEffect> ENDER_TRAIL = register("ender_trail", true, TrailParticleEffect::createCodec, TrailParticleEffect::createPacketCodec);
    // Disc Trails
    public static final ParticleType<RibbonTrailEffect> GENERIC_DISC_TRAIL = register("generic_disc_trail", true, RibbonTrailEffect::createCodec, RibbonTrailEffect::createPacketCodec);
    // A cosmic disc's trail: the disc trail with the end's starfield in its middle and a pale blue rim
    public static final ParticleType<RibbonTrailEffect> COSMIC_DISC_TRAIL = register("cosmic_disc_trail", true, RibbonTrailEffect::createCodec, RibbonTrailEffect::createPacketCodec);
    public static final ParticleType<RibbonTrailEffect> COPPER_DISC_TRAIL = register("copper_disc_trail", true, RibbonTrailEffect::createCodec, RibbonTrailEffect::createPacketCodec);
    public static final ParticleType<RibbonTrailEffect> D13_TRAIL = register("d13_disc_trail", true, RibbonTrailEffect::createCodec, RibbonTrailEffect::createPacketCodec);
    public static final ParticleType<RibbonTrailEffect> D5_TRAIL = register("d5_disc_trail", true, RibbonTrailEffect::createCodec, RibbonTrailEffect::createPacketCodec);
    public static final ParticleType<RibbonTrailEffect> CHIRP_TRAIL = register("chirp_disc_trail", true, RibbonTrailEffect::createCodec, RibbonTrailEffect::createPacketCodec);
    public static final ParticleType<RibbonTrailEffect> CREATOR_TRAIL = register("creator_disc_trail", true, RibbonTrailEffect::createCodec, RibbonTrailEffect::createPacketCodec);
    public static final ParticleType<RibbonTrailEffect> CREATOR_MUSIC_BOX_TRAIL = register("creator_music_box_disc_trail", true, RibbonTrailEffect::createCodec, RibbonTrailEffect::createPacketCodec);
    public static final ParticleType<RibbonTrailEffect> FAR_TRAIL = register("far_disc_trail", true, RibbonTrailEffect::createCodec, RibbonTrailEffect::createPacketCodec);
    public static final ParticleType<RibbonTrailEffect> MELLOHI_TRAIL = register("mellohi_disc_trail", true, RibbonTrailEffect::createCodec, RibbonTrailEffect::createPacketCodec);
    public static final ParticleType<RibbonTrailEffect> OTHERSIDE_TRAIL = register("otherside_disc_trail", true, RibbonTrailEffect::createCodec, RibbonTrailEffect::createPacketCodec);
    public static final ParticleType<RibbonTrailEffect> PIGSTEP_TRAIL = register("pigstep_disc_trail", true, RibbonTrailEffect::createCodec, RibbonTrailEffect::createPacketCodec);
    public static final ParticleType<RibbonTrailEffect> PRECIPICE_TRAIL = register("precipice_disc_trail", true, RibbonTrailEffect::createCodec, RibbonTrailEffect::createPacketCodec);
    public static final ParticleType<RibbonTrailEffect> RELIC_TRAIL = register("relic_disc_trail", true, RibbonTrailEffect::createCodec, RibbonTrailEffect::createPacketCodec);
    public static final ParticleType<RibbonTrailEffect> WARD_TRAIL = register("ward_disc_trail", true, RibbonTrailEffect::createCodec, RibbonTrailEffect::createPacketCodec);


    // Experimental Trail
    public static final ParticleType<RibbonTrailEffect> EXPERIMENTAL_TRAIL = register("experimental_trail", true, RibbonTrailEffect::createCodec, RibbonTrailEffect::createPacketCodec);

    public static <T extends ParticleType<?>> T register(String name, T type) {
        return Registry.register(BuiltInRegistries.PARTICLE_TYPE, ResourceLocation.fromNamespaceAndPath(Arbalests.MOD_ID, name), type);
    }

    private static <T extends ParticleOptions> ParticleType<T> register(
            String name,
            boolean alwaysShow,
            Function<ParticleType<T>, MapCodec<T>> codecGetter,
            Function<ParticleType<T>, StreamCodec<? super RegistryFriendlyByteBuf, T>> packetCodecGetter
    ) {
        return Registry.register(BuiltInRegistries.PARTICLE_TYPE, Arbalests.identifierOf(name), new ParticleType<T>(alwaysShow) {
            @Override
            public MapCodec<T> codec() {
                return (MapCodec<T>)codecGetter.apply(this);
            }

            @Override
            public StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec() {
                return (StreamCodec<? super RegistryFriendlyByteBuf, T>)packetCodecGetter.apply(this);
            }
        });
    }


    private static ModParticleType register(String name, boolean alwaysShow) {
        return Registry.register(BuiltInRegistries.PARTICLE_TYPE, ResourceLocation.fromNamespaceAndPath(Arbalests.MOD_ID, name), new ModParticleType(alwaysShow));
    }


    public static void init() {

    }
}
