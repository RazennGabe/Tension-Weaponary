package me.gv0id.arbalests.components.type;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

public record DeadbeatCrossbowCharging(int charging, Optional<ResourceLocation> cooldownGroup) {

    public static final DeadbeatCrossbowCharging DEFAULT = new DeadbeatCrossbowCharging(0);
    public static final DeadbeatCrossbowCharging LOADED = new DeadbeatCrossbowCharging(1);
    public static final DeadbeatCrossbowCharging CHARGING = new DeadbeatCrossbowCharging(2);
    public static final DeadbeatCrossbowCharging CHARGED = new DeadbeatCrossbowCharging(3);
    public static final DeadbeatCrossbowCharging FULLYCHARGED = new DeadbeatCrossbowCharging(4);


    public static final Codec<DeadbeatCrossbowCharging> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    ExtraCodecs.NON_NEGATIVE_INT.fieldOf("charging").forGetter(DeadbeatCrossbowCharging::charging),
                    ResourceLocation.CODEC.optionalFieldOf("cooldown_group").forGetter(DeadbeatCrossbowCharging::cooldownGroup)
            ).apply(instance, DeadbeatCrossbowCharging::new)
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, DeadbeatCrossbowCharging> PACKET_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT,
            DeadbeatCrossbowCharging::charging,
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs::optional),
            DeadbeatCrossbowCharging::cooldownGroup,
            DeadbeatCrossbowCharging::new
    );


    public DeadbeatCrossbowCharging(int charging) {this(charging,Optional.empty());}

    public boolean isLoaded(){
        return charging == 1;
    }

    public boolean isCharging() {
        return charging == 2;
    }

    public boolean isCharged() {
        return charging == 3 || charging == 4;
    }

    public boolean isFullyCharged(){
        return charging == 4;
    }

    public int getValue(){
        return this.charging;
    }
}
