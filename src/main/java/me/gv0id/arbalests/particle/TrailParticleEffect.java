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
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public record TrailParticleEffect(ParticleType<TrailParticleEffect> type, int color, Vec3 RYP, Vec3 prev_RYP, Vec3 pos, Vec3 prev_pos, int index) implements ParticleOptions {

    public static MapCodec<TrailParticleEffect> createCodec(ParticleType<TrailParticleEffect> type) {
        return RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                                ExtraCodecs.RGB_COLOR_CODEC.fieldOf("color").forGetter(TrailParticleEffect::color),
                                Vec3.CODEC.fieldOf("roll_yaw_pitch").forGetter(TrailParticleEffect::prev_RYP),
                                Vec3.CODEC.fieldOf("previous_roll_yaw_pitch").forGetter(TrailParticleEffect::RYP),
                                Vec3.CODEC.fieldOf("pos").forGetter(TrailParticleEffect::prev_pos),
                                Vec3.CODEC.fieldOf("previous_pos").forGetter(TrailParticleEffect::pos),
                                ExtraCodecs.POSITIVE_INT.fieldOf("index").forGetter(TrailParticleEffect::index)
                        )
                        .apply(instance, (color, RYP, prev_RYP, pos, prev_pos, index) -> new TrailParticleEffect(type,color,RYP,prev_RYP, pos, prev_pos, index))
        );
    }

    public static StreamCodec<? super ByteBuf, TrailParticleEffect> createPacketCodec(ParticleType<TrailParticleEffect> type) {
        return StreamCodec.composite(
                ByteBufCodecs.INT,
                TrailParticleEffect::color,
                Vec3.STREAM_CODEC,
                TrailParticleEffect::RYP,
                Vec3.STREAM_CODEC,
                TrailParticleEffect::prev_RYP,
                Vec3.STREAM_CODEC,
                TrailParticleEffect::pos,
                Vec3.STREAM_CODEC,
                TrailParticleEffect::prev_pos,
                ByteBufCodecs.INT,
                TrailParticleEffect::index,
                (color, RYP, prev_RYP, pos, prev_pos, index) -> new TrailParticleEffect(type,color,RYP,prev_RYP, pos, prev_pos, index)
        );
    }

    public int getIndex() { return this.index; }

    // Position

    public Vec3 getPos() { return this.pos; }

    public Vec3 getPrevPos() { return this.prev_pos; }

    // Roll, Yaw, Pitch

    public Vec3 getRYP() { return this.RYP; }

    public float getRoll() { return (float)this.RYP.x; }
    public float getYaw() { return (float)this.RYP.y; }
    public float getPitch() { return (float)this.RYP.z; }

    public Vec3 getPrevRYP() { return this.prev_RYP; }

    public float getPrevRoll() { return (float)this.prev_RYP.x; }
    public float getPrevYaw() { return (float)this.prev_RYP.y; }
    public float getPrevPitch() { return (float)this.prev_RYP.z; }

    public float getLerpedRoll(float tickDelta) {
        return tickDelta == 1.0F ? this.getRoll() : Mth.rotLerp(tickDelta, this.getPrevRoll(), this.getRoll());
    }
    public float getLerpedYaw(float tickDelta) {
        return tickDelta == 1.0F ? this.getYaw() : Mth.rotLerp(tickDelta, this.getPrevYaw(), this.getYaw());
    }
    public float getLerpedPitch(float tickDelta) {
        return tickDelta == 1.0F ? this.getPitch() : Mth.rotLerp(tickDelta, this.getPrevPitch(), this.getPitch());
    }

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

    public static TrailParticleEffect create(ParticleType<TrailParticleEffect> type, int color, Vec3 RYP, Vec3 prev_RYP, Vec3 pos, Vec3 prev_pos, int index) {
        return new TrailParticleEffect(type, color, RYP, prev_RYP, pos, prev_pos, index);
    }

    public static TrailParticleEffect create(ParticleType<TrailParticleEffect> type, float r, float g, float b, float roll, float yaw, float pitch, float previousRoll, float previousYaw, float previousPitch, Vec3 pos, Vec3 prev_pos, int index) {
        return create(type, ARGB.colorFromFloat(1.0F, r, g, b), new Vec3(roll, yaw, pitch), new Vec3(previousRoll,previousYaw, previousPitch), pos, prev_pos, index);
    }

    @Override
    public ParticleType<TrailParticleEffect> getType() {
        return this.type;
    }
}
