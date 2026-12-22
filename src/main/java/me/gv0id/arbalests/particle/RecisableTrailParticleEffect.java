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
import net.minecraft.world.phys.Vec3;

public record RecisableTrailParticleEffect(ParticleType<RecisableTrailParticleEffect> type, int color, int age, float size, Vec3 pos, Vec3 prev_pos, int index) implements ParticleOptions {

    public static MapCodec<RecisableTrailParticleEffect> createCodec(ParticleType<RecisableTrailParticleEffect> type) {
        return RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                                ExtraCodecs.RGB_COLOR_CODEC.fieldOf("color").forGetter(RecisableTrailParticleEffect::color),
                                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("age").forGetter(RecisableTrailParticleEffect::age),
                                ExtraCodecs.NON_NEGATIVE_FLOAT.fieldOf("size").forGetter(RecisableTrailParticleEffect::size),
                                Vec3.CODEC.fieldOf("pos").forGetter(RecisableTrailParticleEffect::prev_pos),
                                Vec3.CODEC.fieldOf("previous_pos").forGetter(RecisableTrailParticleEffect::pos),
                                ExtraCodecs.POSITIVE_INT.fieldOf("index").forGetter(RecisableTrailParticleEffect::index)
                        )
                        .apply(instance, (color, RYP, prev_RYP, pos, prev_pos, index) -> new RecisableTrailParticleEffect(type,color,RYP,prev_RYP, pos, prev_pos, index))
        );
    }

    public static StreamCodec<? super ByteBuf, RecisableTrailParticleEffect> createPacketCodec(ParticleType<RecisableTrailParticleEffect> type) {
        return StreamCodec.composite(
                ByteBufCodecs.INT,
                RecisableTrailParticleEffect::color,
                ByteBufCodecs.INT,
                RecisableTrailParticleEffect::age,
                ByteBufCodecs.FLOAT,
                RecisableTrailParticleEffect::size,
                Vec3.STREAM_CODEC,
                RecisableTrailParticleEffect::pos,
                Vec3.STREAM_CODEC,
                RecisableTrailParticleEffect::prev_pos,
                ByteBufCodecs.INT,
                RecisableTrailParticleEffect::index,
                (color, age, size, pos, prev_pos, index) -> new RecisableTrailParticleEffect(type,color,age,size, pos, prev_pos, index)
        );
    }

    public int getIndex() { return this.index; }

    // Position

    public Vec3 getPos() { return this.pos; }

    public Vec3 getPrevPos() { return this.prev_pos; }

    // Age

    public int getAge() { return this.age; }

    // Size

    public float getSize() { return this.size; }

    // Color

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

    // Factory methods

    public static RecisableTrailParticleEffect create(ParticleType<RecisableTrailParticleEffect> type, int color, int age, float size, Vec3 pos, Vec3 prev_pos, int index) {
        return new RecisableTrailParticleEffect(type, color, age, size, pos, prev_pos, index);
    }

    public static RecisableTrailParticleEffect create(ParticleType<RecisableTrailParticleEffect> type, float r, float g, float b, int age, float size, Vec3 pos, Vec3 prev_pos, int index) {
        return create(type, ARGB.colorFromFloat(1.0F, r, g, b), age, size, pos, prev_pos, index);
    }

    @Override
    public ParticleType<RecisableTrailParticleEffect> getType() {
        return this.type;
    }
}
