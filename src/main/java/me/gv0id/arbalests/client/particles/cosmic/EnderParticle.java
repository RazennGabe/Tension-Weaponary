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
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import me.gv0id.arbalests.client.render.RenderLayer;

public class EnderParticle extends ArbParticle {
    @Override
    protected boolean isCosmic() {
        return true;
    }

    private final SpriteSet spriteProvider;
    private final float deaccel = 0.40F;
    private final float gravity = 0F;

    protected EnderParticle(ClientLevel world, double x, double y, double z, SpriteSet spriteProvider) {
        super(world, x, y, z, spriteProvider);
        this.spriteProvider = spriteProvider;
        this.setSpriteFromAge(spriteProvider);
        this.lifetime = (int) (this.random.nextFloat() * 8);
        this.quadSize = (float) Mth.lerp(Math.random(), 0.3, 0.7);
        Vec3 r = new Vec3 (
                Mth.lerp(this.random.nextDouble(), -0.6, 0.6),
                Mth.lerp(this.random.nextDouble(), -0.6, 0.6),
                Mth.lerp(this.random.nextDouble(), -0.6, 0.6)
                );
        this.xo = this.x + r.x;
        this.yo = this.y + r.y;
        this.zo = this.z + r.z;
        this.setPos(this.x + r.x, this.y + r.x, this.z + r.x);
        this.setParticleSpeed(r.x * 3, r.y * 3, r.z * 3);

        float rand = this.random.nextFloat();
        this.setColor(
                Mth.lerp( rand, 1F, 0.8F),
                Mth.lerp( rand, 1F, 0.8F),
                Mth.lerp( rand, 1F, 0.2F)
        );

        //this.setBoundingBoxSpacing(1.0F, 1.0F);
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

        //this.alpha = 1.0F - (float)this.age / (float)this.maxAge;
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
            return new EnderParticle(clientWorld, d, e, f, this.spriteProvider);
        }
    }
}
