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

/// The flash of a disc turning back, left where it turned (it doesn't follow the disc) as its animation plays: the same size on
/// screen however far off it is. Hidden while a block stands between, except a true Cosmic Disc's, which shows through.
public class ReturnFlashParticle extends ArbParticle {
    private final boolean cosmic;
    private final int discId;

    protected ReturnFlashParticle(ClientLevel level, double x, double y, double z, int discId, boolean cosmic, SpriteSet sprites) {
        super(level, x, y, z, sprites);
        this.discId = discId;
        this.cosmic = cosmic;
        Entity entity = level.getEntity(discId);
        this.throughBlocks = entity instanceof MusicDiscEntity disc && disc.isCosmicDisc();
        this.spot = new Vec3(x, y + MusicDiscEntity.RENDER_HEIGHT, z);
        this.lifetime = LIFETIME;
        this.sprites = sprites;
        this.setSpriteFromAge(sprites);
        // (turned a random way, as the other flashes are)
        this.roll = this.oRoll = (float) (Math.random() * Math.PI * 2.0);
        this.hasPhysics = false;
        this.gravity = 0.0F;
    }

    private final boolean throughBlocks;
    private final SpriteSet sprites;
    /// Where the disc turned back: the flash stays there.
    private final Vec3 spot;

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
        else this.setSpriteFromAge(this.sprites);
    }

    @Override
    public void render(VertexConsumer vertexConsumer, Camera camera, float tickDelta) {
        //? if >=1.21.9 {
        /*Vec3 cam = camera.position();
        *///?} else {
        Vec3 cam = camera.getPosition();
        //?}
        Vec3 to = this.spot.subtract(cam);
        double distance = to.length();
        if (distance < MIN_DISTANCE) return;
        boolean blocked = this.level.clip(new ClipContext(cam, this.spot, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE,
                net.minecraft.world.phys.shapes.CollisionContext.empty())).getType() == HitResult.Type.BLOCK;
        // (only a true Cosmic Disc's shows through blocks)
        if (blocked && !this.throughBlocks) return;
        // In sight: where it is. Behind a block: just in front of the camera on the line to it, so it shows through.
        // Either way its size goes with its distance from the camera, so it is the same size on screen at any distance.
        double drawnAt = blocked ? NEAR : distance;
        Vec3 point = cam.add(to.scale(drawnAt / distance));
        this.xo = this.x = point.x;
        this.yo = this.y = point.y;
        this.zo = this.z = point.z;
        // (fades in over its first few blocks out; the animation does the rest)
        this.alpha = (float) Mth.clamp((distance - MIN_DISTANCE) / FADE_IN, 0.0, 1.0);
        this.rCol = this.gCol = this.bCol = 1.0F;
        this.quadSize = (float) (SCREEN_SIZE * drawnAt);
        super.render(vertexConsumer, camera, tickDelta);
    }

    /// Half its width over its distance from the camera (about 3.5 degrees across), how close in front of the camera
    /// it is drawn behind a block, the distance under which it isn't shown (then fades in over FADE_IN blocks), and
    /// how long it stays (ticks).
    private static final float SCREEN_SIZE = 0.03F;
    private static final double NEAR = 0.5;
    private static final double MIN_DISTANCE = 40.0;
    private static final double FADE_IN = 8.0;
    private static final int LIFETIME = 7;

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
