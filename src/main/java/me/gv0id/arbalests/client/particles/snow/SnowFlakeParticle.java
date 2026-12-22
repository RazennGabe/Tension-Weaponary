package me.gv0id.arbalests.client.particles.snow;

import me.gv0id.arbalests.client.particles.ArbParticle;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class SnowFlakeParticle extends ArbParticle {
    private final SpriteSet spriteProvider;
    private final float deaccel = 0.60F;
    private final float gravity = 0.02F;

    protected SnowFlakeParticle(ClientLevel world, double x, double y, double z, SpriteSet spriteProvider) {
        super(world, x, y, z, spriteProvider);
        this.spriteProvider = spriteProvider;
        this.setSpriteFromAge(spriteProvider);
        this.lifetime = 6;
        this.quadSize = (float) Mth.lerp(Math.random(), 0.3, 0.7);

        float rand = this.random.nextFloat();
        this.setColor(
                Mth.lerp( rand, 0.462F, 0.937F),
                Mth.lerp( rand, 0.831F, 0.984F),
                Mth.lerp( rand, 0.956F, 0.956F)
        );

        //this.setBoundingBoxSpacing(1.0F, 1.0F);
    }

    protected SnowFlakeParticle(ClientLevel world, Vec3 pos, SpriteSet spriteProvider, Vec3 speed){
        this(world, pos.x, pos.y, pos.z, spriteProvider);
        this.setParticleSpeed(speed.x, speed.y, speed.z);
    }

    @Override
    public int getLightColor(float tint) {
        return 15728880;
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;

        this.move(this.xd, this.yd, this.zd);
        this.setParticleSpeed(this.xd * deaccel, this.yd * deaccel, this.zd * deaccel);
        this.yd -= gravity;

        this.alpha = 1.0F - (float)this.age / (float)this.lifetime;
        if (this.age++ >= this.lifetime) {
            this.remove();
        } else {
            this.setSpriteFromAge(this.spriteProvider);
        }
    }

    public static class Factory implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet spriteProvider;

        public Factory(SpriteSet spriteProvider) {
            this.spriteProvider = spriteProvider;
        }

        //? if >=1.21.11 {
        /*public Particle createParticle(SimpleParticleType simpleParticleType, ClientLevel clientWorld, double d, double e, double f, double g, double h, double i, net.minecraft.util.RandomSource random) {
        *///?} else {
        public Particle createParticle(SimpleParticleType simpleParticleType, ClientLevel clientWorld, double d, double e, double f, double g, double h, double i) {
        //?}
            SnowFlakeParticle snowFlakeParticle = new SnowFlakeParticle(clientWorld, d, e, f, this.spriteProvider);
            snowFlakeParticle.setParticleSpeed(g, h, i);
            return snowFlakeParticle;

        }
    }
}
