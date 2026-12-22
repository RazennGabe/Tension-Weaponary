package me.gv0id.arbalests.components.type;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public record ArbalestCooldown(float seconds, Optional<ResourceLocation> cooldownGroup) {
    public static final Codec<ArbalestCooldown> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                            ExtraCodecs.POSITIVE_FLOAT.fieldOf("seconds").forGetter(ArbalestCooldown::seconds),
                            ResourceLocation.CODEC.optionalFieldOf("cooldown_group").forGetter(ArbalestCooldown::cooldownGroup)
                    )
                    .apply(instance, ArbalestCooldown::new)
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, ArbalestCooldown> PACKET_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT,
            ArbalestCooldown::seconds,
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs::optional),
            ArbalestCooldown::cooldownGroup,
            ArbalestCooldown::new
    );

    public ArbalestCooldown(float seconds) {
        this(seconds, Optional.empty());
    }

    public int getCooldownTicks() {
        return (int)(this.seconds * 20.0F);
    }

    public void set(ItemStack stack, LivingEntity user) {
        if (user instanceof Player playerEntity) {
            //? if >=1.21.2 {
            playerEntity.getCooldowns().addCooldown(stack, this.getCooldownTicks());
            //?} else {
            /*playerEntity.getCooldowns().addCooldown(stack.getItem(), this.getCooldownTicks());
            *///?}
        }
    }
}
