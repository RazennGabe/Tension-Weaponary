package me.gv0id.arbalests.components.type;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/// Marks a copper disc as a Cosmic Disc, bound for good to the player who made it.
public record CosmicOwner(UUID owner, String name) {
    public static final Codec<CosmicOwner> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("owner").forGetter(CosmicOwner::owner),
            Codec.STRING.fieldOf("name").forGetter(CosmicOwner::name)
    ).apply(instance, CosmicOwner::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, CosmicOwner> PACKET_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, CosmicOwner::owner,
            ByteBufCodecs.STRING_UTF8, CosmicOwner::name,
            CosmicOwner::new
    );
}
