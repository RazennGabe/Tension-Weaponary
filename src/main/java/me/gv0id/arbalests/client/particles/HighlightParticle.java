package me.gv0id.arbalests.client.particles;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import com.mojang.blaze3d.vertex.VertexConsumer;
import me.gv0id.arbalests.particle.HighlightParticleEffect;

public class HighlightParticle extends ArbParticle {
    private final SpriteSet spriteProvider;
    public float initScale = 1.0F;
    public float scaleBobStrength = 0.1F;
    public float scaleBobTime = 10F;


    public HighlightParticle(ClientLevel world, double x, double y, double z, SpriteSet spriteProvider) {
        super(world, x, y, z, spriteProvider);
        this.spriteProvider = spriteProvider;
        this.setSpriteFromAge(spriteProvider);
        this.lifetime = 10;
        this.quadSize = initScale;
        this.setSize(1.0F, 1.0F);
    }

    @Override
    public int getLightColor(float tint) {
        return 15728880;
    }

    @Override
    public void tick() {
        this.alpha -= 1F /this.lifetime;
        this.quadSize = initScale + ((this.age % scaleBobTime) * scaleBobStrength);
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

    public static class Factory implements ParticleProvider<HighlightParticleEffect> {
        private final SpriteSet spriteProvider;

        public Factory(SpriteSet spriteProvider) {
            this.spriteProvider = spriteProvider;
        }


        //? if >=1.21.11 {
        /*public Particle createParticle(HighlightParticleEffect parameters, ClientLevel world, double x, double y, double z, double velocityX, double velocityY, double velocityZ, net.minecraft.util.RandomSource random) {
        *///?} else {
        public Particle createParticle(HighlightParticleEffect parameters, ClientLevel world, double x, double y, double z, double velocityX, double velocityY, double velocityZ) {
        //?}
            HighlightParticle highlightParticle = new HighlightParticle(world, x, y, z, this.spriteProvider);
            highlightParticle.setColor(parameters.getRed(), parameters.getGreen(), parameters.getBlue());
            highlightParticle.setAlpha(parameters.getAlpha());
            return  highlightParticle;
        }
    }
}

