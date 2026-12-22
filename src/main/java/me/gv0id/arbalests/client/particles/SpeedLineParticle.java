package me.gv0id.arbalests.client.particles;

import com.mojang.blaze3d.vertex.VertexConsumer;
import me.gv0id.arbalests.client.render.ClientCompat;
import me.gv0id.arbalests.particle.ModParticles;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/// A thin streak left in the air beside a fast projectile, along its flight: it stays where it was left, and its tail
/// catches up with its head as it fades. The particle's speed (as spawned) is the projectile's velocity.
public class SpeedLineParticle extends ArbParticle {
    /// Slowest projectile, in blocks per tick, that leaves speed lines, and the speed at which it leaves the most.
    private static final double MIN_SPEED = 0.7;
    private static final double FULL_SPEED = 2.0;
    private static final int LIFETIME = 5;

    private final Vec3 direction;
    private final float length;
    private final float halfWidth;

    protected SpeedLineParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, sprites);
        Vec3 velocity = new Vec3(vx, vy, vz);
        double speed = velocity.length();
        this.direction = speed > 1.0E-6 ? velocity.scale(1.0 / speed) : new Vec3(0, 0, 1);
        this.length = (float) Mth.clamp(speed * (1.2 + this.random.nextFloat() * 0.8), 0.4, 4.0);
        this.halfWidth = 0.012F + this.random.nextFloat() * 0.01F;
        this.lifetime = LIFETIME + this.random.nextInt(3);
        this.xd = 0.0;
        this.yd = 0.0;
        this.zd = 0.0;
        this.gravity = 0.0F;
        this.hasPhysics = false;
        this.alpha = 0.55F + this.random.nextFloat() * 0.25F;
    }

    /// Leaves speed lines around `entity` this tick, if it flies fast enough; client side, once per tick.
    public static void spawnAround(ClientLevel level, Entity entity) {
        Vec3 velocity = entity.position().subtract(entity.xo, entity.yo, entity.zo);
        double speed = velocity.length();
        if (speed < MIN_SPEED) return;
        RandomSource random = level.getRandom();
        double amount = Math.min(1.0, (speed - MIN_SPEED) / (FULL_SPEED - MIN_SPEED)) * 2.0;
        int count = (int) amount + (random.nextDouble() < amount - (int) amount ? 1 : 0);
        if (count == 0) return;
        Vec3 forward = velocity.scale(1.0 / speed);
        Vec3 up = Math.abs(forward.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 side = forward.cross(up).normalize();
        up = side.cross(forward);
        double radius = Math.max(0.25, entity.getBbWidth() * 0.6);
        Vec3 center = entity.getBoundingBox().getCenter();
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double distance = radius * (1.0 + random.nextDouble() * 1.2);
            // Somewhere along this tick's move, so fast projectiles don't leave the lines in steps
            Vec3 at = center.subtract(velocity.scale(random.nextDouble()))
                    .add(side.scale(Math.cos(angle) * distance))
                    .add(up.scale(Math.sin(angle) * distance));
            level.addParticle(ModParticles.SPEED_LINE, at.x, at.y, at.z, velocity.x, velocity.y, velocity.z);
        }
    }

    @Override
    public int getLightColor(float partialTick) {
        return 15728880;
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
        }
    }

    @Override
    public void render(VertexConsumer consumer, Camera camera, float partialTick) {
        float life = Mth.clamp((this.age + partialTick) / this.lifetime, 0.0F, 1.0F);
        // The tail catches up with the head, and the line fades
        float shown = this.length * (1.0F - life * 0.85F);
        float alpha = this.alpha * (1.0F - life * life);
        if (alpha <= 0.01F) return;
        Vec3 cam = ClientCompat.position(camera);
        Vec3 head = new Vec3(this.x - cam.x, this.y - cam.y, this.z - cam.z);
        Vec3 tail = head.subtract(this.direction.scale(shown));
        // Face the camera, turning about the line
        Vec3 side = this.direction.cross(head.add(tail).scale(0.5));
        if (side.lengthSqr() < 1.0E-8) return;
        side = side.normalize().scale(this.halfWidth);
        float u0 = this.getU0();
        float u1 = this.getU1();
        float v0 = this.getV0();
        float v1 = this.getV1();
        int light = this.getLightColor(partialTick);
        this.vertex(consumer, tail.subtract(side), u0, v1, alpha, light);
        this.vertex(consumer, tail.add(side), u0, v0, alpha, light);
        this.vertex(consumer, head.add(side), u1, v0, alpha, light);
        this.vertex(consumer, head.subtract(side), u1, v1, alpha, light);
        // And from the other side
        this.vertex(consumer, head.subtract(side), u1, v1, alpha, light);
        this.vertex(consumer, head.add(side), u1, v0, alpha, light);
        this.vertex(consumer, tail.add(side), u0, v0, alpha, light);
        this.vertex(consumer, tail.subtract(side), u0, v1, alpha, light);
    }

    private void vertex(VertexConsumer consumer, Vec3 at, float u, float v, float alpha, int light) {
        consumer.addVertex((float) at.x, (float) at.y, (float) at.z).setUv(u, v).setColor(this.rCol, this.gCol, this.bCol, alpha).setLight(light);
    }

    public static class Factory implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Factory(SpriteSet sprites) {
            this.sprites = sprites;
        }

        //? if >=1.21.9 {
        /*public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz, RandomSource random) {
        *///?} else {
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
        //?}
            return new SpeedLineParticle(level, x, y, z, vx, vy, vz, this.sprites);
        }
    }
}
