package me.gv0id.arbalests.client.particles.cosmic;

import me.gv0id.arbalests.client.render.ClientCompat;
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
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import me.gv0id.arbalests.client.render.RenderLayer;
import me.gv0id.arbalests.particle.AngularColoredParticleEffect;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class CosmicAngularBoomParticle extends ArbParticle {
    @Override
    public boolean isCosmic() {
        return true;
    }

    private final SpriteSet spriteProvider;
    float roll;
    float yaw;
    float pitch;

    Vec3 camera;

    protected CosmicAngularBoomParticle(ClientLevel clientWorld, double d, double e, double f, SpriteSet spriteProvider) {
        super(clientWorld, d, e, f, spriteProvider);
        this.spriteProvider = spriteProvider;
        this.setSpriteFromAge(spriteProvider);
        this.lifetime = 7;
        this.quadSize = 6.0F;
        this.setSize(1.0F, 1.0F);
    }

    @Override
    public int getLightColor(float tint) {
        return 15728880;
    }


    @Override
    public void tick() {
        this.alpha -= 1F /this.lifetime;
        // (a longer life grows it as fast, to the same size)
        this.quadSize += 0.02F * (this.quadSize * this.quadSize) * (7.0F / this.lifetime);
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
        f = this.drawn(f);
        g = this.drawn(g);
        h = this.drawn(h);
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

        public Factory(SpriteSet spriteProvider) {
            this.spriteProvider = spriteProvider;
        }

        //? if >=1.21.9 {
        /*public Particle createParticle(AngularColoredParticleEffect parameters, ClientLevel clientWorld, double d, double e, double f, double g, double h, double i, net.minecraft.util.RandomSource random) {
        *///?} else {
        public Particle createParticle(AngularColoredParticleEffect parameters, ClientLevel clientWorld, double d, double e, double f, double g, double h, double i) {
        //?}
            CosmicAngularBoomParticle streakParticle = new CosmicAngularBoomParticle(clientWorld, d, e, f, this.spriteProvider);
            streakParticle.setColor(parameters.getRed(),parameters.getGreen(), parameters.getBlue());
            streakParticle.setAlpha(parameters.getAlpha());
            streakParticle.roll = parameters.getLerpedRoll(1);
            streakParticle.yaw = parameters.getLerpedYaw(1);
            streakParticle.pitch = parameters.getLerpedPitch(1);
            // (the previous pitch carries how much longer it plays)
            float slow = parameters.getPrevPitch();
            if (slow > 1.0F && slow < 8.0F) streakParticle.lifetime = Math.round(streakParticle.lifetime * slow);
            return streakParticle;
        }
    }
}
