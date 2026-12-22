package me.gv0id.arbalests.client.particles.cosmic;

import me.gv0id.arbalests.particle.ModParticles;
import me.gv0id.arbalests.particle.AngularColoredParticleEffect;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.NoRenderParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.core.particles.SimpleParticleType;

public class CosmicBoomEmiterParticle extends NoRenderParticle {
    private final double deviation;
    private final int interval;



    CosmicBoomEmiterParticle(ClientLevel world, double x, double y, double z, double deviation, int maxAge, int interval) {
        super(world, x, y, z, 0.0, 0.0, 0.0);
        me.gv0id.arbalests.client.render.ExplosionShakes.at(x, y, z, me.gv0id.arbalests.client.render.ExplosionShakes.COSMIC);
        this.deviation = deviation;
        this.lifetime = maxAge;
        this.interval = interval;
        this.level.addParticle(ModParticles.COSMIC_EXPANDING_BOOM, x, y, z, 0.0, 0.0, 0.0);
        this.level.addParticle(ModParticles.COSMIC_BOOM, x, y, z, 0.0, 0.0, 0.0);
        this.level.addParticle(AngularColoredParticleEffect.create(ModParticles.COSMIC_ANGULAR_BOOM, 0.838F,0.834F, 1F, 0F,0F,0F,0F,0F,0F), x, y, z, 0.0, 0.0, 0.0);
    }

    @Override
    public void tick() {
        if (this.age % (this.interval + 1) == 0) {
            for (int i = 0; i < 16; i++) {
                float mult = this.random.nextDouble() > 0.8f ? 3.0f : 1.0f;
                double d = this.x + (this.random.nextDouble() - this.random.nextDouble()) * (this.deviation + mult);
                double e = this.y + (this.random.nextDouble() - this.random.nextDouble()) * (this.deviation + mult);
                double f = this.z + (this.random.nextDouble() - this.random.nextDouble()) * (this.deviation + mult);

                this.level.addParticle(ModParticles.SMALL_COSMIC_BOOM, d, e, f, (double)((float)this.age / (float)this.lifetime), 0.0, 0.0);
            }
        }

        if (this.age++ == this.lifetime) {
            this.remove();
        }
    }

    public static class Factory implements ParticleProvider<SimpleParticleType> {
        private final double deviation;
        private final int maxAge;
        private final int interval;

        public Factory(double deviation, int maxAge, int interval) {
            this.deviation = deviation;
            this.maxAge = maxAge;
            this.interval = interval;
        }

        //? if >=1.21.9 {
        /*public Particle createParticle(SimpleParticleType simpleParticleType, ClientLevel clientWorld, double d, double e, double f, double g, double h, double i, net.minecraft.util.RandomSource random) {
        *///?} else {
        public Particle createParticle(SimpleParticleType simpleParticleType, ClientLevel clientWorld, double d, double e, double f, double g, double h, double i) {
        //?}
            return new CosmicBoomEmiterParticle(clientWorld, d, e, f, this.deviation, this.maxAge, this.interval);
        }
    }
}
