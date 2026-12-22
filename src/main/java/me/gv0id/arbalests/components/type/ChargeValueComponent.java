package me.gv0id.arbalests.components.type;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;

public record ChargeValueComponent(int value, int points) {
    public static final ChargeValueComponent DEFAULT = new ChargeValueComponent(0, 0);

    public static final Codec<ChargeValueComponent> CODEC = RecordCodecBuilder.create(
            instanse -> instanse.group(
                    ExtraCodecs.NON_NEGATIVE_INT.fieldOf("charge_value").forGetter(ChargeValueComponent::value),
                    ExtraCodecs.NON_NEGATIVE_INT.fieldOf("charge_points").forGetter(ChargeValueComponent::points)
            ).apply(instanse, ChargeValueComponent::new)
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, ChargeValueComponent> PACKET_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT,
            ChargeValueComponent::value,
            ByteBufCodecs.INT,
            ChargeValueComponent::points,
            ChargeValueComponent::new
    );
}
