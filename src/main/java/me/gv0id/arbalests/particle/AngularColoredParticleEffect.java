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

public record AngularColoredParticleEffect(ParticleType<AngularColoredParticleEffect> type, int color, Vec3 RYP, Vec3 prev_RYP) implements ParticleOptions {

    public static MapCodec<AngularColoredParticleEffect> createCodec(ParticleType<AngularColoredParticleEffect> type) {
        return RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                                ExtraCodecs.RGB_COLOR_CODEC.fieldOf("color").forGetter(AngularColoredParticleEffect::color),
                                Vec3.CODEC.fieldOf("roll_yaw_pitch").forGetter(AngularColoredParticleEffect::prev_RYP),
                                Vec3.CODEC.fieldOf("previous_roll_yaw_pitch").forGetter(AngularColoredParticleEffect::RYP)
                        )
                        .apply(instance, (color, RYP, prev_RYP) -> new AngularColoredParticleEffect(type,color,RYP,prev_RYP))
                );
    }

    public static StreamCodec<? super ByteBuf, AngularColoredParticleEffect> createPacketCodec(ParticleType<AngularColoredParticleEffect> type) {
        return StreamCodec.composite(
                ByteBufCodecs.INT,
                AngularColoredParticleEffect::color,
                Vec3.STREAM_CODEC,
                AngularColoredParticleEffect::RYP,
                Vec3.STREAM_CODEC,
                AngularColoredParticleEffect::prev_RYP,
                (color, RYP, prev_RYP) -> new AngularColoredParticleEffect(type,color,RYP,prev_RYP)
        );
    }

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

    public static AngularColoredParticleEffect create(ParticleType<AngularColoredParticleEffect> type, int color, Vec3 RYP, Vec3 prev_RYP) {
        return new AngularColoredParticleEffect(type, color, RYP, prev_RYP);
    }

    public static AngularColoredParticleEffect create(ParticleType<AngularColoredParticleEffect> type, float r, float g, float b, float roll, float yaw, float pitch, float previousRoll, float previousYaw, float previousPitch) {
        return create(type, ARGB.colorFromFloat(1.0F, r, g, b), new Vec3(roll, yaw, pitch), new Vec3(previousRoll,previousYaw, previousPitch));
    }

    @Override
    public ParticleType<?> getType() {
        return this.type;
    }


}
