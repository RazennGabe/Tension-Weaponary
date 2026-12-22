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

public record HighlightParticleEffect (ParticleType<HighlightParticleEffect> type, int color) implements ParticleOptions {

    public static MapCodec<HighlightParticleEffect> createCodec(ParticleType<HighlightParticleEffect> type) {
        return RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                                ExtraCodecs.RGB_COLOR_CODEC.fieldOf("color").forGetter(HighlightParticleEffect::color)
                        )
                        .apply(instance, (color) -> new HighlightParticleEffect(type,color))
        );
    }

    public static StreamCodec<? super ByteBuf, HighlightParticleEffect> createPacketCodec(ParticleType<HighlightParticleEffect> type) {
        return StreamCodec.composite(
                ByteBufCodecs.INT,
                HighlightParticleEffect::color,
                (color) -> new HighlightParticleEffect(type,color)
        );
    }


    public float getRed() { return (float) ARGB.red(this.color) / 255.0F; }

    public float getGreen() {
        return (float)ARGB.green(this.color) / 255.0F;
    }

    public float getBlue() {
        return (float)ARGB.blue(this.color) / 255.0F;
    }

    public float getAlpha() {
        return (float)ARGB.alpha(this.color) / 255.0F;
    }

    public static HighlightParticleEffect create(ParticleType<HighlightParticleEffect> type, int color) {
        return new HighlightParticleEffect(type, color);
    }

    public static HighlightParticleEffect create(ParticleType<HighlightParticleEffect> type,float alpha, float r, float g, float b) {
        return create(type, ARGB.colorFromFloat(alpha, r, g, b));
    }

    @Override
    public ParticleType<?> getType() {
        return this.type;
    }

}
