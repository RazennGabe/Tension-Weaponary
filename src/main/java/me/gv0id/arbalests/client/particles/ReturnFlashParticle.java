package me.gv0id.arbalests.client.particles;

import me.gv0id.arbalests.entity.projectile.MusicDiscEntity;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.vertex.VertexConsumer;

/// The flash of a disc coming back, seen from where it is: the same size on screen however far off it is. Drawn just
/// in front of the camera on the line to the disc (so blocks round the disc never cut into it); hidden while a block
/// stands between, except a true Cosmic Disc's, which shows through. Lives one tick: the disc sends one every tick.
public class ReturnFlashParticle extends ArbParticle {
    private final boolean cosmic;
    private final int discId;

    protected ReturnFlashParticle(ClientLevel level, double x, double y, double z, int discId, boolean cosmic, SpriteSet sprites) {
        super(level, x, y, z, sprites);
        this.discId = discId;
        this.cosmic = cosmic;
        this.lifetime = 0;
        this.hasPhysics = false;
        this.gravity = 0.0F;
    }

    @Override
    public boolean isCosmic() {
        return this.cosmic;
    }

    @Override
    public int getLightColor(float tint) {
        return 15728880;
    }

    @Override
    public void tick() {
        if (this.age++ >= this.lifetime) this.remove();
    }

    @Override
    public void render(VertexConsumer vertexConsumer, Camera camera, float tickDelta) {
        Entity entity = this.level.getEntity(this.discId);
        if (!(entity instanceof MusicDiscEntity disc) || disc.isRemoved()) return;
        //? if >=1.21.9 {
        /*Vec3 cam = camera.position();
        *///?} else {
        Vec3 cam = camera.getPosition();
        //?}
        Vec3 at = disc.getPosition(tickDelta).add(0.0, MusicDiscEntity.RENDER_HEIGHT, 0.0);
        Vec3 to = at.subtract(cam);
        double distance = to.length();
        if (distance < MIN_DISTANCE) return;
        if (!disc.isCosmicDisc() && this.level.clip(new ClipContext(cam, at, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE,
                net.minecraft.world.phys.shapes.CollisionContext.empty())).getType() == HitResult.Type.BLOCK) return;
        Vec3 near = cam.add(to.scale(NEAR / distance));
        this.xo = this.x = near.x;
        this.yo = this.y = near.y;
        this.zo = this.z = near.z;
        // (fades in over its first few blocks out)
        this.alpha = (float) Mth.clamp((distance - MIN_DISTANCE) / FADE_IN, 0.0, 1.0);
        this.quadSize = (float) (SCREEN_SIZE * NEAR);
        super.render(vertexConsumer, camera, tickDelta);
    }

    /// Half its width over its distance (so about 3 degrees across), how close in front of the camera it is drawn, and
    /// the distance under which it isn't shown (then fades in over FADE_IN blocks).
    private static final float SCREEN_SIZE = 0.03F;
    private static final double NEAR = 0.5;
    private static final double MIN_DISTANCE = 4.0;
    private static final double FADE_IN = 4.0;

    public static class Factory implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        private final boolean cosmic;

        public Factory(SpriteSet sprites, boolean cosmic) {
            this.sprites = sprites;
            this.cosmic = cosmic;
        }

        public static Factory plain(SpriteSet sprites) {
            return new Factory(sprites, false);
        }

        public static Factory cosmic(SpriteSet sprites) {
            return new Factory(sprites, true);
        }

        //? if >=1.21.9 {
        /*public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double id, double h, double i, net.minecraft.util.RandomSource random) {
        *///?} else {
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double id, double h, double i) {
        //?}
            return new ReturnFlashParticle(level, x, y, z, (int) id, this.cosmic, this.sprites);
        }
    }
}
