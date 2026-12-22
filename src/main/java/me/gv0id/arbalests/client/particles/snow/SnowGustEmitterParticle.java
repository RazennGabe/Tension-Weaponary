package me.gv0id.arbalests.client.particles.snow;

import me.gv0id.arbalests.particle.ModParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.NoRenderParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class SnowGustEmitterParticle extends NoRenderParticle {
    private final int interval;

    protected SnowGustEmitterParticle(ClientLevel clientWorld, double d, double e, double f, int interval, int maxAge) {
        super(clientWorld, d, e, f);
        me.gv0id.arbalests.client.render.ExplosionShakes.at(d, e, f, me.gv0id.arbalests.client.render.ExplosionShakes.SNOW);
        this.lifetime = maxAge;
        this.interval = interval;
        this.level.addParticle(ModParticles.SNOW_GUST, d, e, f, 0.0, 0.0, 0.0);
        for (int i = 0; i < 20; i++) {
            Vec3 r = new Vec3(
                    Mth.lerp(this.random.nextDouble(), -0.6, 0.6),
                    Mth.lerp(this.random.nextDouble(), -0.6, 0.6),
                    Mth.lerp(this.random.nextDouble(), -0.6, 0.6)
            );
            this.level.addParticle(ModParticles.SNOW_FLAKE, this.x + r.x, this.y + r.y, this.z + r.z, r.x * 3, r.y * 3, r.z * 3);
        }
    }

    @Override
    public void tick() {
        for (int i = 0; i < 15; i++) {
            Vec3 r = new Vec3(
                    Mth.lerp(this.random.nextDouble(), -0.6, 0.6),
                    Mth.lerp(this.random.nextDouble(), -0.6, 0.6),
                    Mth.lerp(this.random.nextDouble(), -0.6, 0.6)
            );
            this.level.addParticle(ModParticles.SNOW_FLAKE, this.x + r.x, this.y + r.y, this.z + r.z, r.x * 3, r.y * 3, r.z * 3);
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
            return new SnowGustEmitterParticle(world, x, y, z, this.interval, this.maxAge);
        }
    }
}
