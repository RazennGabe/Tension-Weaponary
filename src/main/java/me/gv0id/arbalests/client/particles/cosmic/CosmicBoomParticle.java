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
    public boolean isCosmic() {
        return true;
    }

    private final SpriteSet spriteProvider;
    /// Floats: keeps rising slowly (losing little of its speed a tick) where a spark from a boom stops at once.
    boolean floating;
    /// Floating up out of the ground from here (y): it starts this deep in it (blocks), all starfield, one with the
    /// block's own, and has its white outline only once it is this far clear of it.
    private double ground;
    private static final double DEEP = 0.12;
    private static final double CLEAR = 0.15;
    /// Its sprites: this many all starfield, then as many outlined.
    private static final int FLOAT_SPRITES = 7;

    private void floatSprite() {
        int k = Math.min(FLOAT_SPRITES - 1, this.age * FLOAT_SPRITES / Math.max(1, this.lifetime));
        this.setSprite(this.spriteProvider.get(this.y < this.ground + CLEAR ? k : k + FLOAT_SPRITES, FLOAT_SPRITES * 2 - 1));
    }

    private static final double FLOAT_RISE_DRAG = 0.985;
    private static final double FLOAT_DRIFT_DRAG = 0.93;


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

        if (this.floating) this.setParticleSpeed(this.xd * FLOAT_DRIFT_DRAG, this.yd * FLOAT_RISE_DRAG, this.zd * FLOAT_DRIFT_DRAG);
        else this.setParticleSpeed(this.xd * 0.6, this.yd * 0.6, this.zd * 0.6);

        move(this.xd, this.yd, this.zd);
        if (this.age++ >= this.lifetime) {
            this.remove();
        } else if (this.floating) {
            this.floatSprite();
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

        //? if >=1.21.9 {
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

        //? if >=1.21.9 {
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

        //? if >=1.21.9 {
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

    /// A spark floating up out of the ground round a waiting Cosmic Disc (sent from its surface, see QuakingGround):
    /// long-lived, rising slowly and steadily.
    public static class FloatingSparkFactory implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet spriteProvider;

        public FloatingSparkFactory(SpriteSet spriteProvider) {
            this.spriteProvider = spriteProvider;
        }

        //? if >=1.21.9 {
        /*public Particle createParticle(SimpleParticleType simpleParticleType, ClientLevel clientWorld, double d, double e, double f, double g, double h, double i, net.minecraft.util.RandomSource random) {
        *///?} else {
        public Particle createParticle(SimpleParticleType simpleParticleType, ClientLevel clientWorld, double d, double e, double f, double g, double h, double i) {
        //?}
            CosmicBoomParticle spark = new CosmicBoomParticle(clientWorld, d, e - DEEP, f, this.spriteProvider);
            spark.ground = e;
            // (through the block it comes out of)
            spark.hasPhysics = false;
            spark.scale(0.05F);
            spark.floating = true;
            spark.setLifetime((int) Mth.lerp(clientWorld.getRandom().nextFloat(), 30.0F, 50.0F));
            spark.setParticleSpeed(g, h, i);
            spark.floatSprite();
            return spark;
        }
    }

    /// No particle: sets off a Cosmic Disc's claiming sphere where it is sent (see CosmicSphereEntity).
    public static class SphereFactory implements ParticleProvider<SimpleParticleType> {
        public SphereFactory(SpriteSet spriteProvider) {
        }

        //? if >=1.21.9 {
        /*public Particle createParticle(SimpleParticleType simpleParticleType, ClientLevel clientWorld, double d, double e, double f, double g, double h, double i, net.minecraft.util.RandomSource random) {
        *///?} else {
        public Particle createParticle(SimpleParticleType simpleParticleType, ClientLevel clientWorld, double d, double e, double f, double g, double h, double i) {
        //?}
            me.gv0id.arbalests.entity.effect.CosmicSphereEntity.spawn(clientWorld, d, e, f);
            return null;
        }
    }

    /// Tells of a claim (see CosmicSphereEntity.told).
    public static class ClaimFactory implements ParticleProvider<SimpleParticleType> {
        public ClaimFactory(SpriteSet spriteProvider) {
        }

        //? if >=1.21.9 {
        /*public Particle createParticle(SimpleParticleType simpleParticleType, ClientLevel clientWorld, double d, double e, double f, double g, double h, double i, net.minecraft.util.RandomSource random) {
        *///?} else {
        public Particle createParticle(SimpleParticleType simpleParticleType, ClientLevel clientWorld, double d, double e, double f, double g, double h, double i) {
        //?}
            me.gv0id.arbalests.entity.effect.CosmicSphereEntity.tell(clientWorld, d, e, f, false);
            return null;
        }
    }

    /// A claim's explosion heard in the End (see CosmicSphereEntity.tell).
    public static class ClaimEchoFactory implements ParticleProvider<SimpleParticleType> {
        public ClaimEchoFactory(SpriteSet spriteProvider) {
        }

        //? if >=1.21.9 {
        /*public Particle createParticle(SimpleParticleType simpleParticleType, ClientLevel clientWorld, double d, double e, double f, double g, double h, double i, net.minecraft.util.RandomSource random) {
        *///?} else {
        public Particle createParticle(SimpleParticleType simpleParticleType, ClientLevel clientWorld, double d, double e, double f, double g, double h, double i) {
        //?}
            me.gv0id.arbalests.entity.effect.CosmicSphereEntity.tell(clientWorld, d, e, f, true);
            return null;
        }
    }

    /// A big cosmic spark, still, marking where a Cosmic Compass sent its disc.
    public static class MarkFactory implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet spriteProvider;

        public MarkFactory(SpriteSet spriteProvider) {
            this.spriteProvider = spriteProvider;
        }

        //? if >=1.21.9 {
        /*public Particle createParticle(SimpleParticleType simpleParticleType, ClientLevel clientWorld, double d, double e, double f, double g, double h, double i, net.minecraft.util.RandomSource random) {
        *///?} else {
        public Particle createParticle(SimpleParticleType simpleParticleType, ClientLevel clientWorld, double d, double e, double f, double g, double h, double i) {
        //?}
            CosmicBoomParticle mark = new CosmicBoomParticle(clientWorld, d, e, f, this.spriteProvider);
            mark.scale(0.25F);
            mark.setLifetime(14);
            mark.setParticleSpeed(0.0, 0.0, 0.0);
            return mark;
        }
    }
}
