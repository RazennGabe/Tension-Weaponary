package me.gv0id.arbalests.entity;

import me.gv0id.arbalests.entity.projectile.*;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;


public class ModEntityType {

    public static final EntityType<NetherStarProjectileEntity> NETHER_STAR_PROJECTILE = register(
            "nether_star_projectile",
            EntityType.Builder.<NetherStarProjectileEntity>of(NetherStarProjectileEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .eyeHeight(0.125F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
    );

    public static final EntityType<SonicBoomProjectile> SONIC_BOOM_PROJECTILE = register(
            "sonic_boom_projectile",
            EntityType.Builder.<SonicBoomProjectile>of(SonicBoomProjectile::new, MobCategory.MISC)
                    .sized(2F, 2F)
                    .eyeHeight(1.0F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
    );

    public static final EntityType<WindGaleEntity> WIND_GALE = register(
            "wind_gale",
            EntityType.Builder.<WindGaleEntity>of(WindGaleEntity::new, MobCategory.MISC)
                    .sized(0.3125F, 0.3125F)
                    .eyeHeight(0.0F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
    );
    public static final EntityType<MusicDiscEntity> MUSIC_DISC = register(
            "music_disc_entity",
            EntityType.Builder.<MusicDiscEntity>of(MusicDiscEntity::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F)
                    .eyeHeight(0.2F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
    );
    public static final  EntityType<EndCrystalProjectileEntity> END_CRYSTAL_PROJECTILE = register(
            "end_crystal_projectile",
            EntityType.Builder.<EndCrystalProjectileEntity>of(EndCrystalProjectileEntity::new, MobCategory.MISC)
                    .sized(1.2F,1.2F)
                    .eyeHeight(0.6F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
    );


    public static final EntityType<CustomEnderPearlEntity> CUSTOM_ENDER_PEARL = register(
            "custom_ender_pearl",
            EntityType.Builder.<CustomEnderPearlEntity>of(CustomEnderPearlEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .eyeHeight(0.125F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
    );

    public static final EntityType<SnowProjectileEntity> CUSTOM_SNOWBALL = register(
            "custom_snowball",
            EntityType.Builder.<SnowProjectileEntity>of(SnowProjectileEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
    );

    public static final EntityType<CustomFireBallEntity> CUSTOM_FIREBALL = register(
            "custom_fireball",
            EntityType.Builder.<CustomFireBallEntity>of(CustomFireBallEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
    );

    public static final EntityType<CustomEggProjectileEntity> CUSTOM_EGG = register(
            "custom_egg",
            EntityType.Builder.<CustomEggProjectileEntity>of(CustomEggProjectileEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
    );

    /// Client-only: draws a disc's underwater sonic boom so it shows through the water (see WakeRingEntity).
    public static final EntityType<me.gv0id.arbalests.entity.effect.WakeRingEntity> WAKE_RING = register(
            "wake_ring",
            EntityType.Builder.<me.gv0id.arbalests.entity.effect.WakeRingEntity>of(me.gv0id.arbalests.entity.effect.WakeRingEntity::new, MobCategory.MISC)
                    .sized(2.0F, 2.0F)
                    .noSave()
                    .noSummon()
                    .fireImmune()
                    .clientTrackingRange(0)
                    .updateInterval(20)
    );

    /// Client-only: the starfield sphere of a Cosmic Disc being claimed (see CosmicSphereEntity).
    public static final EntityType<me.gv0id.arbalests.entity.effect.CosmicSphereEntity> COSMIC_SPHERE = register(
            "cosmic_sphere",
            EntityType.Builder.<me.gv0id.arbalests.entity.effect.CosmicSphereEntity>of(me.gv0id.arbalests.entity.effect.CosmicSphereEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .noSave()
                    .noSummon()
                    .fireImmune()
                    .clientTrackingRange(0)
                    .updateInterval(20)
    );

    private static <T extends Entity> EntityType<T> register(ResourceKey<EntityType<?>> key, EntityType.Builder<T> type) {
        //? if >=1.21.2 {
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, type.noLootTable().build(key));
        //?} else {
        /*return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, type.build(key.location().toString()));
        *///?}
    }

    private static ResourceKey<EntityType<?>> keyOf(String id) {
        return ResourceKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("arbalests",id));
    }

    private static <T extends Entity> EntityType<T> register(String id, EntityType.Builder<T> type) {
        return register(keyOf(id), type);
    }



    /// Forces class loading so every entry is registered during mod init (before registries freeze).
    public static void init() {
    }
}
