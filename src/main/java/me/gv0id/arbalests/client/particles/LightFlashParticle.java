package me.gv0id.arbalests.client.particles;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;

public class LightFlashParticle extends ArbParticle {
    private final SpriteSet spriteProvider;


    protected LightFlashParticle(ClientLevel world, double x, double y, double z, SpriteSet spriteProvider) {
        super(world, x, y, z, spriteProvider);
        this.spriteProvider = spriteProvider;
        this.setSpriteFromAge(spriteProvider);
        this.lifetime = 7;
        this.quadSize = 4.0F;
        float a = (float)Math.random() * (float) (Math.PI * 2);
        this.roll = a;
        this.oRoll = a;
        this.setSize(1.0F, 1.0F);
    }

    @Override
    public int getLightColor(float tint) {
        return 15728880;
    }

    @Override
    public void tick() {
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
            LightFlashParticle lightFlashParticle = new LightFlashParticle(clientWorld, d, e, f, this.spriteProvider);
            //lightFlashParticle.angle = (float)Math.random() * (float) (Math.PI * 2);
            return lightFlashParticle;
        }
    }

    public static class SmallFactory implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet field_50230;

        public SmallFactory(SpriteSet spriteProvider) {
            this.field_50230 = spriteProvider;
        }

        //? if >=1.21.11 {
        /*public Particle createParticle(SimpleParticleType simpleParticleType, ClientLevel clientWorld, double d, double e, double f, double g, double h, double i, net.minecraft.util.RandomSource random) {
        *///?} else {
        public Particle createParticle(SimpleParticleType simpleParticleType, ClientLevel clientWorld, double d, double e, double f, double g, double h, double i) {
        //?}
            Particle particle = new LightFlashParticle(clientWorld, d, e, f, this.field_50230);
            particle.scale(0.15F);
            return particle;
        }
    }
}
