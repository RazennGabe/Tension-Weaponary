package me.gv0id.arbalests.client.particles;

import me.gv0id.arbalests.client.render.ClientCompat;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import me.gv0id.arbalests.particle.AngularColoredParticleEffect;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class AngularBoomlParticle extends ArbParticle {
    private final SpriteSet spriteProvider;
    float roll;
    /// How far it jumps about its place as it plays (blocks), and that place.
    float shake;
    double baseX, baseY, baseZ;
    float yaw;
    float pitch;

    Vec3 camera;
    /// Its size against the full boom (1): it grows the same way, scaled.
    float scale = 1.0F;
    /// The alpha it starts at; it fades from there to nothing over its life.
    float startAlpha = 1.0F;
    /// For textures that grow by themselves: grown only a little (4% a tick), and fading only over its last third.
    boolean fixedSize;
    /// Fades only over its last third.
    boolean lateFade;
    /// How much a fixed-size one still grows each tick.
    float growth = 1.04F;
    /// Drawn like the cosmic particles: its black shows the end's starfield.
    boolean cosmic;
    /// Runs through the rainbow over its life, from this hue (or not, if negative).
    float rainbowFrom = -1.0F;

    @Override
    public boolean isCosmic() {
        return this.cosmic;
    }

    protected AngularBoomlParticle(ClientLevel clientWorld, double d, double e, double f, SpriteSet spriteProvider) {
        super(clientWorld, d, e, f, spriteProvider);
        this.spriteProvider = spriteProvider;
        this.setSpriteFromAge(spriteProvider);
        this.lifetime = 10;
        this.quadSize = 6.0F;
        this.setSize(1.0F, 1.0F);
    }

    /// Lit by the world where it is, like the water it lies on (otherwise always fully bright).
    boolean worldLit;

    /// With worldLit: at least this light level (0 to 15), so it still shows where the world is dark.
    int minLight;

    @Override
    public int getLightColor(float tint) {
        if (!this.worldLit) return 15728880;
        int light = super.getLightColor(tint);
        int block = Math.max((light >> 4) & 0xF, this.minLight);
        int sky = Math.max((light >> 20) & 0xF, this.minLight);
        return block << 4 | sky << 20;
    }


    /// The size of a 10-tick one after each tick (from 6, each tick + 0.02 x squared).
    private static final float[] GROWN = new float[11];
    static {
        GROWN[0] = 6.0F;
        for (int k = 1; k < GROWN.length; k++) GROWN[k] = GROWN[k - 1] + 0.02F * GROWN[k - 1] * GROWN[k - 1];
    }

    /// The size of a 10-tick one after t ticks (between ticks: in between, evenly in proportion).
    private static float grown(float t) {
        if (t <= 0.0F) return GROWN[0];
        if (t >= GROWN.length - 1) return GROWN[GROWN.length - 1];
        int k = (int) t;
        return GROWN[k] * (float) Math.pow(GROWN[k + 1] / GROWN[k], t - k);
    }

    @Override
    public void tick() {
        if (this.shake > 0.0F) {
            // Jumps about its place, less as it fades
            float left = 1.0F - this.age / (float) Math.max(1, this.lifetime);
            this.setPos(this.baseX + (this.random.nextDouble() - 0.5) * 2.0 * this.shake * left,
                    this.baseY + (this.random.nextDouble() - 0.5) * 2.0 * this.shake * left,
                    this.baseZ + (this.random.nextDouble() - 0.5) * 2.0 * this.shake * left);
        }
        if (this.rainbowFrom >= 0.0F) {
            int rgb = java.awt.Color.HSBtoRGB(this.rainbowFrom + this.age / (float) this.lifetime, 0.7F, 1.0F);
            this.setColor(((rgb >> 16) & 0xFF) / 255.0F, ((rgb >> 8) & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F);
        }
        if (this.fixedSize) {
            // The texture grows by itself: only a little more on top
            this.quadSize *= this.growth;
            if (this.age > this.lifetime * 2 / 3) this.alpha -= this.startAlpha * 3.0F / this.lifetime;
            if (this.age++ >= this.lifetime) this.remove();
            else this.setSpriteFromAge(this.spriteProvider);
            return;
        }
        if (!this.lateFade) this.alpha -= this.startAlpha / this.lifetime;
        else if (this.age > this.lifetime * 2 / 3) this.alpha -= this.startAlpha * 3.0F / this.lifetime;
        // Grows along the curve a 10-tick one does, stretched or squeezed to its life (so to the same final size: worked
        // out a tick at a time over a longer life it ran away to an enormous size)
        this.quadSize = grown((this.age + 1) * 10.0F / this.lifetime) * this.scale;
        if (this.age++ >= this.lifetime) {
            this.remove();
        } else {
            this.setSpriteFromAge(this.spriteProvider);
        }
    }

    @Override
    public void render(VertexConsumer vertexConsumer, Camera camera, float tickDelta) {
        //super.render(vertexConsumer,camera,tickDelta);

        Quaternionf quaternionf = new Quaternionf();
        PoseStack matrixStack = new PoseStack();

        quaternionf = Axis.YP.rotationDegrees(this.yaw - 90.0F)
                .mul(Axis.ZP.rotationDegrees(this.pitch + 90.0F))
                .mul(Axis.YP.rotationDegrees(90.0F));

        this.camera = ClientCompat.position(camera);


        if (this.roll != 0.0F) {
            quaternionf.rotateZ(Mth.lerp(tickDelta, this.oRoll, this.roll));
        }

        this.renderRotatedQuad(vertexConsumer, camera, quaternionf, tickDelta);
    }

    @Override
    protected void renderRotatedQuad(VertexConsumer vertexConsumer, Quaternionf quaternionf, float f, float g, float h, float i) {
        float j = this.getQuadSize(i);
        float k = this.getU0();
        float l = this.getU1();
        float m = this.getV0();
        float n = this.getV1();
        int o = this.getLightColor(i);

        this.renderVertex(vertexConsumer, quaternionf, f, g, h, -1.0F, -1.0F, j, k, n, o);
        this.renderVertex(vertexConsumer, quaternionf, f, g, h, -1.0F, 1.0F, j, k, m, o);
        this.renderVertex(vertexConsumer, quaternionf, f, g, h, 1.0F, 1.0F, j, l, m, o);
        this.renderVertex(vertexConsumer, quaternionf, f, g, h, 1.0F, -1.0F, j, l, n, o);

        this.renderVertex(vertexConsumer, quaternionf, f, g, h, 1.0F, -1.0F, j, l, n, o);
        this.renderVertex(vertexConsumer, quaternionf, f, g, h, 1.0F, 1.0F, j, l, m, o);
        this.renderVertex(vertexConsumer, quaternionf, f, g, h, -1.0F, 1.0F, j, k, m, o);
        this.renderVertex(vertexConsumer, quaternionf, f, g, h, -1.0F, -1.0F, j, k, n, o);

    }

    private void renderVertex(
            VertexConsumer vertexConsumer, Quaternionf quaternionf, float f, float g, float h, float i, float j, float k, float l, float m, int n
    ) {
        Vector3f vector3f = new Vector3f(i, j, 0.0F).rotate(quaternionf).mul(k).add(f, g, h);
        vertexConsumer.addVertex(vector3f.x(), vector3f.y(), vector3f.z()).setUv(l, m).setColor(this.rCol, this.gCol, this.bCol, this.alpha).setLight(n);
    }


    public static class Factory implements ParticleProvider<AngularColoredParticleEffect> {
        private final SpriteSet spriteProvider;

        private final float scale;

        public Factory(SpriteSet spriteProvider) {
            this(spriteProvider, 1.0F);
        }

        private final int lifetime;
        private float opacity = 1.0F;
        private boolean water;

        /// Starts only this opaque.
        public Factory faded(float opacity) {
            this.opacity = opacity;
            return this;
        }

        private boolean waterOnly;
        private float shade = 1.0F;
        private float lighten;

        private boolean glowing;

        /// Lit at least half bright (light 8 of 15) even where the water is dark (the water-coloured ones are
        /// otherwise lit like the water).
        public Factory glowing() {
            this.glowing = true;
            return this;
        }

        /// The water's colour moved this far toward white, so it shows up against the water around it.
        public Factory lightened(float amount) {
            this.lighten = amount;
            return this;
        }

        /// Looks like the water's surface it lies on: the biome's water colour times the water texture's lighter
        /// streaks (vanilla water_still runs 0.65 to 1 grey, around 0.69), a little more solid than the water.
        public Factory waterMaterial() {
            this.water = true;
            this.waterOnly = true;
            this.shade = WATER_CREST;
            this.opacity = WATER_ALPHA;
            return this;
        }

        private static final float WATER_CREST = 1.0F;
        /// About as solid as the water itself (drawn at 180/255, 0.71).
        private static final float WATER_ALPHA = 0.7F;
        private boolean sized;

        /// Only the water's colour, not mixed with the disc's.
        public Factory waterOnly() {
            this.waterOnly = true;
            return this;
        }

        /// Scaled again by the effect's previous roll (a size the spawner chose).
        public Factory sizedByParameter() {
            this.sized = true;
            return this;
        }

        private boolean lateFade;

        private boolean beforeWater;

        /// Drawn with the entities, before the water, so it shows through the water's surface (see WakeRingEntity).
        public Factory beforeWater() {
            this.beforeWater = true;
            return this;
        }

        private boolean cosmic;
        private boolean rainbow;
        private boolean onGround;

        /// Not shown where the ground itself shows the shockwave (see StarfieldPass): one ring, not two over each other.
        public Factory onGround() {
            this.onGround = true;
            return this;
        }

        /// Runs through the rainbow over its life, starting from the colour it is given.
        public Factory rainbow() {
            this.rainbow = true;
            return this;
        }

        /// A cosmic texture: its black shows the end's starfield (see CosmicParticles).
        public Factory cosmic() {
            this.cosmic = true;
            return this;
        }

        /// Fades only over its last third, like the strike animation.
        public Factory lateFade() {
            this.lateFade = true;
            return this;
        }

        public Factory fixedSize() {
            return this.fixedSize(1.04F);
        }

        public Factory fixedSize(float growth) {
            this.fixedSize = true;
            this.growth = growth;
            return this;
        }

        private float growth = 1.04F;

        private boolean fixedSize;

        /// Coloured like the water where it appears (the biome's water colour, blended like the water itself).
        public Factory waterTinted() {
            this.water = true;
            return this;
        }

        public Factory(SpriteSet spriteProvider, float scale) {
            this(spriteProvider, scale, 10);
        }

        public Factory(SpriteSet spriteProvider, float scale, int lifetime) {
            this.spriteProvider = spriteProvider;
            this.scale = scale;
            this.lifetime = lifetime;
        }

        //? if >=1.21.9 {
        /*public Particle createParticle(AngularColoredParticleEffect parameters, ClientLevel clientWorld, double d, double e, double f, double g, double h, double i, net.minecraft.util.RandomSource random) {
        *///?} else {
        public Particle createParticle(AngularColoredParticleEffect parameters, ClientLevel clientWorld, double d, double e, double f, double g, double h, double i) {
        //?}
            if (this.onGround && me.gv0id.arbalests.client.render.StarfieldPass.active()) return null;
            AngularBoomlParticle streakParticle = new AngularBoomlParticle(clientWorld, d, e, f, this.spriteProvider);
            // (lightened: moved toward white; the water-tinted ones lighten the water's colour instead, below)
            float toWhite = this.water ? 0.0F : this.lighten;
            streakParticle.setColor(Mth.lerp(toWhite, parameters.getRed(), 1.0F), Mth.lerp(toWhite, parameters.getGreen(), 1.0F),
                    Mth.lerp(toWhite, parameters.getBlue(), 1.0F));
            streakParticle.setAlpha(parameters.getAlpha());
            streakParticle.roll = parameters.getLerpedRoll(1);
            streakParticle.oRoll = streakParticle.roll;
            // (the previous yaw carries how hard it shakes as it plays)
            streakParticle.shake = Math.max(0.0F, parameters.getPrevYaw());
            streakParticle.baseX = d;
            streakParticle.baseY = e;
            streakParticle.baseZ = f;
            streakParticle.yaw = parameters.getLerpedYaw(1);
            streakParticle.pitch = parameters.getLerpedPitch(1);
            streakParticle.scale = this.scale;
            streakParticle.cosmic = this.cosmic;
            if (this.rainbow) {
                float[] hsb = java.awt.Color.RGBtoHSB((int) (parameters.getRed() * 255), (int) (parameters.getGreen() * 255), (int) (parameters.getBlue() * 255), null);
                streakParticle.rainbowFrom = hsb[0];
            }
            streakParticle.quadSize *= this.scale;
            // (the previous pitch carries how much longer it plays)
            float slow = parameters.getPrevPitch();
            streakParticle.lifetime = slow > 1.0F && slow < 8.0F ? Math.round(this.lifetime * slow) : this.lifetime;
            if (this.sized && parameters.getPrevRoll() > 0.0F) {
                streakParticle.scale *= parameters.getPrevRoll();
                streakParticle.quadSize *= parameters.getPrevRoll();
            }
            streakParticle.fixedSize = this.fixedSize;
            streakParticle.lateFade = this.lateFade;
            // (played slower, it grows slower too, to the same size)
            streakParticle.growth = (float) Math.pow(this.growth, this.lifetime / (double) streakParticle.lifetime);
            if (this.water) {
                streakParticle.worldLit = true;
                if (this.glowing) streakParticle.minLight = 8;
                int colour = net.minecraft.client.renderer.BiomeColors.getAverageWaterColor(clientWorld,
                        net.minecraft.core.BlockPos.containing(d, e - 0.1, f));
                // The water's colour, mixed with the disc's (half and half unless water only)
                float wr = ((colour >> 16) & 0xFF) / 255.0F, wg = ((colour >> 8) & 0xFF) / 255.0F, wb = (colour & 0xFF) / 255.0F;
                wr = Mth.lerp(this.lighten, wr * this.shade, 1.0F);
                wg = Mth.lerp(this.lighten, wg * this.shade, 1.0F);
                wb = Mth.lerp(this.lighten, wb * this.shade, 1.0F);
                if (this.waterOnly) streakParticle.setColor(wr, wg, wb);
                else streakParticle.setColor((((colour >> 16) & 0xFF) / 255.0F + parameters.getRed()) / 2.0F,
                        (((colour >> 8) & 0xFF) / 255.0F + parameters.getGreen()) / 2.0F,
                        ((colour & 0xFF) / 255.0F + parameters.getBlue()) / 2.0F);
            }
            streakParticle.startAlpha = streakParticle.alpha * this.opacity;
            streakParticle.setAlpha(streakParticle.startAlpha);
            streakParticle.setSpriteFromAge(this.spriteProvider);
            if (this.beforeWater) {
                me.gv0id.arbalests.entity.effect.WakeRingEntity.spawn(clientWorld, d, e, f, streakParticle);
                return null;
            }
            return streakParticle;
        }
    }
}
