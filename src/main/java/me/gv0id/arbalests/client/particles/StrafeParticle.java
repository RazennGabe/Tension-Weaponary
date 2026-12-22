package me.gv0id.arbalests.client.particles;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.client.particle.SpriteSet;
import org.jetbrains.annotations.Nullable;

public class StrafeParticle extends ArbParticle {
    private final SpriteSet spriteProvider;
    private final double windConstantX;
    private final double windConstantY;
    private final double windConstantZ;

    public StrafeParticle(ClientLevel world, double x, double y, double z, SpriteSet spriteProvider) {
        super(world, x, y, z, spriteProvider);
        this.xd = 0D;
        this.yd = random.nextDouble() * 0.2D + 0.1D;
        this.zd = 0D;
        this.rCol = 1.0F;
        this.gCol = 1.0F;
        this.bCol = 1.0F;
        this.gravity = 0F;
        this.lifetime = 10;
        this.spriteProvider = spriteProvider;
        this.setSpriteFromAge(spriteProvider);

        this.windConstantX = (Math.random() - 0.5D) * 2D;
        this.windConstantY = Math.random() - 0.5D;
        this.windConstantZ = (Math.random() - 0.5D) * 2D;
    }

    @Override
    public int getLightColor(float tint) {
        float f = ((float) this.age + tint) / (float) this.lifetime;
        f = Mth.clamp(f, 0.0F, 1.0F);
        int i = super.getLightColor(tint);
        int j = i & 255;
        int k = i >> 16 & 255;
        j += (int) (f * 15.0F * 16.0F);
        if (j > 240) {
            j = 240;
        }

        return j | k << 16;
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
        } else {
            this.yd -= 0.04D * (double) this.gravity;
            this.move(this.xd, this.yd, this.zd);

            long worldTime = this.level.getGameTime();
            double windFactorX = Math.sin(worldTime * Math.PI / 2500D) * 2D;
            double windFactorY = (Math.sin(worldTime * Math.PI / 30D) * 0.1) + 1.1D;
            double windFactorZ = Math.cos(worldTime * Math.PI / 3000D) * 2D;
            float toMax = this.age / (float) lifetime;
            this.xd += (toMax * windFactorX + this.windConstantX) * 0.01D;
            this.yd += (toMax * windFactorY + this.windConstantY) * 0.005D;
            this.zd += (toMax * windFactorZ + this.windConstantZ) * 0.01D;

            this.gCol = (1F - toMax) * 0.5F;

            if (this.onGround) {
                this.xd *= 0.699999988079071D;
                this.zd *= 0.699999988079071D;
            }

            this.setSpriteFromAge(spriteProvider);
        }
    }


    public static class Factory implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet spriteProvider;

        public Factory(SpriteSet spriteProvider) {
            this.spriteProvider = spriteProvider;
        }

        @Nullable
        @Override
        //? if >=1.21.11 {
        /*public Particle createParticle(SimpleParticleType parameters, ClientLevel world, double x, double y, double z, double velocityX, double velocityY, double velocityZ, net.minecraft.util.RandomSource random) {
        *///?} else {
        public Particle createParticle(SimpleParticleType parameters, ClientLevel world, double x, double y, double z, double velocityX, double velocityY, double velocityZ) {
        //?}
            return new StrafeParticle(world, x, y, z, this.spriteProvider);
        }
    }
}
