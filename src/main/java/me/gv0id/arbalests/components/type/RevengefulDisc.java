package me.gv0id.arbalests.components.type;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/// Marks a copper disc as a Revengeful Disc: a Cosmic Disc taken from the player who made it, who it now turns on.
public record RevengefulDisc(UUID previousOwner, String name) {
    public static final Codec<RevengefulDisc> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("previous_owner").forGetter(RevengefulDisc::previousOwner),
            Codec.STRING.fieldOf("name").forGetter(RevengefulDisc::name)
    ).apply(instance, RevengefulDisc::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, RevengefulDisc> PACKET_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, RevengefulDisc::previousOwner,
            ByteBufCodecs.STRING_UTF8, RevengefulDisc::name,
            RevengefulDisc::new
    );
}
