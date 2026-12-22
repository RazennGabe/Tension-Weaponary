package me.gv0id.arbalests.components;

import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.components.type.ArbalestCooldown;
import me.gv0id.arbalests.components.type.ChargeValueComponent;
import me.gv0id.arbalests.components.type.DeadbeatCrossbowCharging;
import me.gv0id.arbalests.components.type.MultiChargedProjectilesComponent;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.function.UnaryOperator;

public class ModDataComponentTypes {
    public static final DataComponentType<MultiChargedProjectilesComponent> MULTI_CHARGED_PROJECTILES = register(
            "multi_charged_projectiles",
            builder -> builder
                    .persistent(MultiChargedProjectilesComponent.CODEC)
                    .networkSynchronized(MultiChargedProjectilesComponent.PACKET_CODEC)
                    .cacheEncoding()
    );

    public static final DataComponentType<ChargeValueComponent> CHARGE_VALUE = register(
            "charge_value",
            builder -> builder.persistent(ChargeValueComponent.CODEC).networkSynchronized(ChargeValueComponent.PACKET_CODEC).cacheEncoding()
    );

    public static final DataComponentType<ArbalestCooldown> ARBALEST_COOLDOWN = register(
            "arbalests:arbalest_cooldown",
            builder -> builder.persistent(ArbalestCooldown.CODEC).networkSynchronized(ArbalestCooldown.PACKET_CODEC).cacheEncoding()
    );

    public static final DataComponentType<DeadbeatCrossbowCharging> DEADBEAT_CROSSBOW_CHARGING_COMPONENT_TYPE = register(
            "arbalest:deadbeat_crossbow_charging",
            builder -> builder.persistent(DeadbeatCrossbowCharging.CODEC).networkSynchronized(DeadbeatCrossbowCharging.PACKET_CODEC).cacheEncoding()
    );

    /// A Cosmic Disc's maker: it answers to them alone.
    public static final DataComponentType<me.gv0id.arbalests.components.type.CosmicOwner> COSMIC_OWNER = register(
            "arbalests:cosmic_owner",
            builder -> builder.persistent(me.gv0id.arbalests.components.type.CosmicOwner.CODEC)
                    .networkSynchronized(me.gv0id.arbalests.components.type.CosmicOwner.PACKET_CODEC).cacheEncoding()
    );

    /// A Cosmic Compass's Cosmic Disc (its disc id): the compass points to it and calls it back.
    public static final DataComponentType<java.util.UUID> COSMIC_COMPASS = register(
            "arbalests:cosmic_compass",
            builder -> builder.persistent(net.minecraft.core.UUIDUtil.CODEC)
                    .networkSynchronized(net.minecraft.core.UUIDUtil.STREAM_CODEC.cast())
    );

    /// A Revengeful Disc's previous owner (the Cosmic Disc's maker), who it turns on.
    public static final DataComponentType<me.gv0id.arbalests.components.type.RevengefulDisc> REVENGEFUL = register(
            "arbalests:revengeful",
            builder -> builder.persistent(me.gv0id.arbalests.components.type.RevengefulDisc.CODEC)
                    .networkSynchronized(me.gv0id.arbalests.components.type.RevengefulDisc.PACKET_CODEC).cacheEncoding()
    );

    private static <T> DataComponentType<T> register(String id, UnaryOperator<DataComponentType.Builder<T>> builderOperator) {
        return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id, (builderOperator.apply(DataComponentType.builder())).build());
    }



    /// Forces class loading so every entry is registered during mod init (before registries freeze).
    public static void init() {
    }
}
