package me.gv0id.arbalests.client.particles.fireball;

import me.gv0id.arbalests.particle.AngularColoredParticleEffect;
import me.gv0id.arbalests.particle.ColoredParticleEffect;
import me.gv0id.arbalests.particle.ModParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.NoRenderParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;

public class FireBoomEmitterParticle extends NoRenderParticle {
    private final int interval;

    protected FireBoomEmitterParticle(ClientLevel clientWorld, double d, double e, double f, int interval, int maxAge) {
        super(clientWorld, d, e, f);
        me.gv0id.arbalests.client.render.ExplosionShakes.at(d, e, f, me.gv0id.arbalests.client.render.ExplosionShakes.FIRE_BOOM);
        this.lifetime = maxAge;
        this.interval = interval;
        this.level.addParticle(ModParticles.FIRE_BOOM, d, e, f, 0.0, 0.0, 0.0);
        if (this.level.clip(
                new ClipContext(new Vec3(this.x,this.y,this.z),new Vec3(this.x,this.y,this.z).add(0,-5,0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty())
        ).getType() == HitResult.Type.BLOCK){
            this.level.addParticle(AngularColoredParticleEffect.create(ModParticles.ANGULAR_BOOM, ARGB.colorFromFloat(1.0F,0.1F, 0.0F, 0.0F), Vec3.ZERO, Vec3.ZERO ), d, e, f, 0.0, 0.0, 0.0);
        }
        this.level.addParticle(ColoredParticleEffect.create(ModParticles.COLORED_BOOM, ARGB.colorFromFloat(1.0F,0.1F, 0.0F, 0.0F)), d, e, f, 0.0, 0.0, 0.0);
        for (int i = 0; i < 40; i++) {

            Vec3 r = new Vec3 (
                    Mth.lerp(this.random.nextDouble(), -0.6, 0.6),
                    Mth.lerp(this.random.nextDouble(), -0.6, 0.6),
                    Mth.lerp(this.random.nextDouble(), -0.6, 0.6)
            );

            this.level.addParticle(ModParticles.FIRE, this.x + r.x, this.y + r.y, this.z + r.z, r.x * 3, r.y * 3, r.z * 3);
            float rng = (this.random.nextFloat());
            if (rng > 0.5){
                this.level.addParticle(
                        ParticleTypes.SMOKE,
                        this.x + (this.random.nextDouble() - 0.5F),
                        this.y + (this.random.nextDouble() - 0.5F),
                        this.z + (this.random.nextDouble() - 0.5F),
                        (this.random.nextFloat() - 0.5F),
                        (this.random.nextFloat() - 0.5F),
                        (this.random.nextFloat() - 0.5F)
                );
            }
        }
    }

    @Override
    public void tick() {
        for (int i = 0; i < 35; i++) {
            Vec3 r = new Vec3 (
                    Mth.lerp(this.random.nextDouble(), -0.6, 0.6),
                    Mth.lerp(this.random.nextDouble(), -0.6, 0.6),
                    Mth.lerp(this.random.nextDouble(), -0.6, 0.6)
            );

            this.level.addParticle(ModParticles.FIRE, this.x + r.x, this.y + r.y, this.z + r.z, r.x * 3, r.y * 3, r.z * 3);

            float rng = (this.random.nextFloat());
            if (rng > 0.7){
                this.level.addParticle(
                        ParticleTypes.SMOKE,
                        this.x + (this.random.nextDouble() - 0.5F),
                        this.y + (this.random.nextDouble() - 0.5F),
                        this.z + (this.random.nextDouble() - 0.5F),
                        (this.random.nextFloat() - 0.5F) / 2,
                        (this.random.nextFloat() - 0.5F) / 2,
                        (this.random.nextFloat() - 0.5F) / 2
                );
            }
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
            return new FireBoomEmitterParticle(world, x, y, z, this.interval, this.maxAge);
        }
    }
}
