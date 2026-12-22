package me.gv0id.arbalests.particle;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ARGB;
import net.minecraft.util.ExtraCodecs;

public record ColoredParticleEffect(ParticleType<ColoredParticleEffect> type, int color) implements ParticleOptions {

    public static MapCodec<ColoredParticleEffect> createCodec(ParticleType<ColoredParticleEffect> type) {
        return RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                                ExtraCodecs.RGB_COLOR_CODEC.fieldOf("color").forGetter(ColoredParticleEffect::color)
                        )
                        .apply(instance, (color) -> new ColoredParticleEffect(type,color))
        );
    }

    public static StreamCodec<? super ByteBuf, ColoredParticleEffect> createPacketCodec(ParticleType<ColoredParticleEffect> type) {
        return StreamCodec.composite(
                ByteBufCodecs.INT,
                ColoredParticleEffect::color,
                (color) -> new ColoredParticleEffect(type,color)
        );
    }

    public static ColoredParticleEffect create(ParticleType<ColoredParticleEffect> type, int color) {
        return new ColoredParticleEffect(type, color);
    }

    public static ColoredParticleEffect create(ParticleType<ColoredParticleEffect> type, float alpha, float r, float g, float b) {
        return create(type, ARGB.colorFromFloat(alpha, r, g, b));
    }

    public float getRed() {
        return (float) ARGB.red(this.color) / 255.0F;
    }

    public float getGreen() {
        return (float) ARGB.green(this.color) / 255.0F;
    }

    public float getBlue() {
        return (float) ARGB.blue(this.color) / 255.0F;
    }

    public float getAlpha() {
        return (float) ARGB.alpha(this.color) / 255.0F;
    }

    @Override
    public ParticleType<?> getType() {
        return this.type;
    }
}
