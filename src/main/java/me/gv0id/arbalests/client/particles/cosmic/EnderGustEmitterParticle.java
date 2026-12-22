package me.gv0id.arbalests.client.particles.cosmic;

import me.gv0id.arbalests.particle.ModParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.NoRenderParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import org.jetbrains.annotations.Nullable;

public class EnderGustEmitterParticle extends NoRenderParticle {
    private final int interval;

    protected EnderGustEmitterParticle(ClientLevel clientWorld, double d, double e, double f, int interval, int maxAge) {
        super(clientWorld, d, e, f);
        me.gv0id.arbalests.client.render.ExplosionShakes.at(d, e, f, me.gv0id.arbalests.client.render.ExplosionShakes.ENDER);
        this.lifetime = maxAge;
        this.interval = interval;
        this.level.addParticle(ModParticles.ENDER_GUST, d, e, f, 0.0, 0.0, 0.0);
        for (int i = 0; i < 10; i++) {
            double td = this.x + (this.random.nextDouble() - this.random.nextDouble()) * 4;
            double te = this.y + (this.random.nextDouble() - this.random.nextDouble()) * 4;
            double tf = this.z + (this.random.nextDouble() - this.random.nextDouble()) * 4;
            this.level.addParticle(ModParticles.SMALL_COSMIC_BOOM, td, te, tf, (double)((float)this.age / (float)this.lifetime), 0.0, 0.0);
        }

        for (int i = 0; i < 30; i++) {
            double td = this.x + (this.random.nextDouble() - this.random.nextDouble()) * 4;
            double te = this.y + (this.random.nextDouble() - this.random.nextDouble()) * 4;
            double tf = this.z + (this.random.nextDouble() - this.random.nextDouble()) * 4;
            this.level.addParticle(ParticleTypes.PORTAL, td, te, tf, (double)((float)this.age / (float)this.lifetime), 0.0, 0.0);
        }

    }

    @Override
    public void tick() {
        for (int i = 0; i < 5; i++) {
            double d = this.x + (this.random.nextDouble() - this.random.nextDouble()) * 3;
            double e = this.y + (this.random.nextDouble() - this.random.nextDouble()) * 3;
            double f = this.z + (this.random.nextDouble() - this.random.nextDouble()) * 3;
            this.level.addParticle(ModParticles.SMALL_COSMIC_BOOM, d, e, f, (double)((float)this.age / (float)this.lifetime), 0.0, 0.0);
        }

        for (int i = 0; i < 15; i++) {
            double d = this.x + (this.random.nextDouble() - this.random.nextDouble()) * 3;
            double e = this.y + (this.random.nextDouble() - this.random.nextDouble()) * 3;
            double f = this.z + (this.random.nextDouble() - this.random.nextDouble()) * 3;
            this.level.addParticle(ParticleTypes.PORTAL, d, e, f, (double)((float)this.age / (float)this.lifetime), 0.0, 0.0);
        }

        if (this.age++ == this.lifetime) {
            this.remove();
        }
    }

    public static class Factory implements ParticleProvider<SimpleParticleType> {
        private final int interval;
        private final int maxAge;

        public Factory(int interval, int maxAge) {
            this.interval = interval;
            this.maxAge = maxAge;
        }


        @Override
        //? if >=1.21.9 {
        /*public @Nullable Particle createParticle(SimpleParticleType parameters, ClientLevel world, double x, double y, double z, double velocityX, double velocityY, double velocityZ, net.minecraft.util.RandomSource random) {
        *///?} else {
        public @Nullable Particle createParticle(SimpleParticleType parameters, ClientLevel world, double x, double y, double z, double velocityX, double velocityY, double velocityZ) {
        //?}
            return new EnderGustEmitterParticle(world, x, y, z, this.interval, this.maxAge);
        }
    }
}
