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
        this(world, x, y, z, deviation, maxAge, interval, true);
        me.gv0id.arbalests.client.render.ExplosionShakes.cosmic(x, y, z, 1.0F);
    }

    /// (small: a portal's small cosmic explosion, only the cosmic booms and a smaller burst)
    CosmicBoomEmiterParticle(ClientLevel world, double x, double y, double z, double deviation, int maxAge, int interval, boolean full) {
        this(world, x, y, z, deviation, maxAge, interval, full, 1.0F);
    }

    /// (size: its burst's, against an ordinary one's)
    CosmicBoomEmiterParticle(ClientLevel world, double x, double y, double z, double deviation, int maxAge, int interval, boolean full, float size) {
        super(world, x, y, z, 0.0, 0.0, 0.0);
        this.deviation = deviation;
        this.lifetime = maxAge;
        this.interval = interval;
        // (always shown: the burst may be drawn far off, standing in for an explosion further away)
        if (full) {
            this.level.addAlwaysVisibleParticle(ModParticles.COSMIC_EXPANDING_BOOM, true, x, y, z, 0.0, 0.0, 0.0);
            this.level.addAlwaysVisibleParticle(ModParticles.COSMIC_BOOM, true, x, y, z, 0.0, 0.0, 0.0);
        }
        AngularColoredParticleEffect burst = AngularColoredParticleEffect.create(ModParticles.COSMIC_ANGULAR_BOOM, 0.838F,0.834F, 1F, 0F,0F,0F,0F,0F,0F);
        if (size == 1.0F) {
            this.level.addAlwaysVisibleParticle(burst, true, x, y, z, 0.0, 0.0, 0.0);
            return;
        }
        Particle sized = net.minecraft.client.Minecraft.getInstance().particleEngine.createParticle(burst, x, y, z, 0.0, 0.0, 0.0);
        if (sized != null) sized.scale(size);
    }

    @Override
    public void tick() {
        if (this.age % (this.interval + 1) == 0) {
            for (int i = 0; i < 16; i++) {
                float mult = this.random.nextDouble() > 0.8f ? 3.0f : 1.0f;
                double d = this.x + (this.random.nextDouble() - this.random.nextDouble()) * (this.deviation + mult);
                double e = this.y + (this.random.nextDouble() - this.random.nextDouble()) * (this.deviation + mult);
                double f = this.z + (this.random.nextDouble() - this.random.nextDouble()) * (this.deviation + mult);

                this.level.addAlwaysVisibleParticle(ModParticles.SMALL_COSMIC_BOOM, true, d, e, f, (double)((float)this.age / (float)this.lifetime), 0.0, 0.0);
            }
        }

        if (this.age++ == this.lifetime) {
            this.remove();
        }
    }

    /// The flash and shake of a Cosmic Disc claimed (see CosmicSphereEntity): the further off it is, the harder it shakes,
    /// most from FAR_MOST blocks on. Its flash is an ordinary cosmic explosion's, standing in nearer by from far off as a
    /// far explosion does, and smaller the further off, down to FLASH_LEAST of that (never bigger: the bursts grow by their
    /// size squared, and ran away to an enormous size).
    private static final double FAR_LEAST = 64.0, FAR_MOST = 2000.0;
    private static final float FLASH_LEAST = 0.5F;

    public static void claimed(ClientLevel level, double x, double y, double z) {
        net.minecraft.world.phys.Vec3 eye = me.gv0id.arbalests.client.render.CameraShake.eye();
        net.minecraft.world.phys.Vec3 to = new net.minecraft.world.phys.Vec3(x, y, z).subtract(eye);
        double distance = to.length();
        float far = (float) Math.max(0.0, Math.min(1.0, Math.log(Math.max(1.0, distance) / FAR_LEAST) / Math.log(FAR_MOST / FAR_LEAST)));
        me.gv0id.arbalests.client.render.CameraShake.offer(3.0F + 3.0F * far, 0.8F + 1.2F * far);
        if (distance <= FAR_LEAST) return;
        net.minecraft.world.phys.Vec3 at = eye.add(to.scale(Math.min(1.0, FarFactory.PROXY_DISTANCE / distance)));
        float size = (float) Math.max(FLASH_LEAST, Math.min(1.0, FarFactory.PROXY_DISTANCE / distance));
        net.minecraft.client.particle.ParticleEngine engine = net.minecraft.client.Minecraft.getInstance().particleEngine;
        for (SimpleParticleType type : new SimpleParticleType[] {ModParticles.COSMIC_EXPANDING_BOOM, ModParticles.COSMIC_BOOM}) {
            Particle boom = engine.createParticle(type, at.x, at.y, at.z, 0.0, 0.0, 0.0);
            if (boom != null) boom.scale(size);
        }
        engine.add(new CosmicBoomEmiterParticle(level, at.x, at.y, at.z, 2.0 * size, 6, 0, false, size));
    }

    /// Seen from far off: the explosion stands in as a small cosmic explosion no further than PROXY_DISTANCE from the
    /// camera, along the way to the real one, so it keeps a least size on screen and shows whether or not its chunk is
    /// loaded (or within the far plane). A portal's is always the small one, wherever it is.
    public static class FarFactory implements ParticleProvider<SimpleParticleType> {
        private static final double PROXY_DISTANCE = 96.0;
        private final boolean portal;

        public FarFactory(boolean portal) {
            this.portal = portal;
        }

        //? if >=1.21.9 {
        /*public Particle createParticle(SimpleParticleType simpleParticleType, ClientLevel clientWorld, double d, double e, double f, double g, double h, double i, net.minecraft.util.RandomSource random) {
        *///?} else {
        public Particle createParticle(SimpleParticleType simpleParticleType, ClientLevel clientWorld, double d, double e, double f, double g, double h, double i) {
        //?}
            net.minecraft.world.phys.Vec3 eye = me.gv0id.arbalests.client.render.CameraShake.eye();
            net.minecraft.world.phys.Vec3 to = new net.minecraft.world.phys.Vec3(d, e, f).subtract(eye);
            double distance = to.length();
            net.minecraft.world.phys.Vec3 at = distance > PROXY_DISTANCE ? eye.add(to.scale(PROXY_DISTANCE / distance)) : new net.minecraft.world.phys.Vec3(d, e, f);
            me.gv0id.arbalests.client.render.ExplosionShakes.cosmic(d, e, f, this.portal ? 0.35F : 1.0F);
            return this.portal || distance > PROXY_DISTANCE
                    ? new CosmicBoomEmiterParticle(clientWorld, at.x, at.y, at.z, this.portal ? 1.0 : 2.0, 6, 0, false)
                    : new CosmicBoomEmiterParticle(clientWorld, at.x, at.y, at.z, 5, 6, 0, true);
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
