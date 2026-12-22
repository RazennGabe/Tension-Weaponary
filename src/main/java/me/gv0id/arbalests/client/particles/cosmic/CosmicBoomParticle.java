package me.gv0id.arbalests.client.particles.cosmic;

import me.gv0id.arbalests.client.particles.ArbParticle;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
//? if <26.1 {
import net.minecraft.client.renderer.MultiBufferSource;
//?}
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import me.gv0id.arbalests.client.render.RenderLayer;

public class CosmicBoomParticle extends ArbParticle {
    @Override
    protected boolean isCosmic() {
        return true;
    }

    private final SpriteSet spriteProvider;


    protected CosmicBoomParticle(ClientLevel world, double x, double y, double z, SpriteSet spriteProvider) {
        super(world, x, y, z, spriteProvider);
        this.spriteProvider = spriteProvider;
        this.setSpriteFromAge(spriteProvider);
        this.lifetime = 9;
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
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;

        this.setParticleSpeed(this.xd * 0.6, this.yd * 0.6, this.zd * 0.6);

        move(this.xd, this.yd, this.zd);
        if (this.age++ >= this.lifetime) {
            this.remove();
        } else {
            this.setSpriteFromAge(this.spriteProvider);
        }
    }



    @Override
    public void render(VertexConsumer vertexConsumer, Camera camera, float tickDelta) {

        super.render(vertexConsumer, camera, tickDelta);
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
            CosmicBoomParticle lightFlashParticle = new CosmicBoomParticle(clientWorld, d, e, f, this.spriteProvider);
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
            Particle particle = new CosmicBoomParticle(clientWorld, d, e, f, this.field_50230);
            particle.scale(0.15F);
            particle.setLifetime(7);
            return particle;
        }
    }

    public static class SparkFactory implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet spriteProvider;

        public SparkFactory(SpriteSet spriteProvider) {
            this.spriteProvider = spriteProvider;
        }

        //? if >=1.21.11 {
        /*public Particle createParticle(SimpleParticleType simpleParticleType, ClientLevel clientWorld, double d, double e, double f, double g, double h, double i, net.minecraft.util.RandomSource random) {
        *///?} else {
        public Particle createParticle(SimpleParticleType simpleParticleType, ClientLevel clientWorld, double d, double e, double f, double g, double h, double i) {
        //?}
            CosmicBoomParticle smokeParticle = new CosmicBoomParticle(clientWorld, d, e, f, this.spriteProvider);
            smokeParticle.scale(0.05F);
            smokeParticle.setLifetime((int)Mth.lerp(clientWorld.getRandom().nextFloat(), 5.0F, 10.0F));
            smokeParticle.setParticleSpeed(g, h, i);
            return smokeParticle;
        }
    }

    
}
