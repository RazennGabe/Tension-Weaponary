package me.gv0id.arbalests.client.particles;

import me.gv0id.arbalests.client.render.ClientCompat;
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
import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.client.render.RenderLayer;
import me.gv0id.arbalests.particle.TrailParticleEffect;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;

public class ShadedProjectileTrailParticle extends ArbParticle {
    @Override
    protected boolean isCosmic() {
        return true;
    }

    private final SpriteSet spriteProvider;
    float roll;
    float yaw;
    float pitch;

    float prevRoll;
    float prevYaw;
    float prevPitch;

    Vec3 position;
    Vec3 prevPosition;

    float startGap;
    float endGap;
    float gap;
    float prevGap;

    float prevAlpha;
    float startAlpha;
    float endAlpha;

    int index;

    ArrayList<Vec3> prevPositions = new ArrayList<>();
    ArrayList<Quaternionf> angles = new ArrayList<>();
    ArrayList<Quaternionf> angles2 = new ArrayList<>();
    ArrayList<Float> tickDeltas = new ArrayList<>();

    protected ShadedProjectileTrailParticle(ClientLevel clientWorld, double d, double e, double f, SpriteSet spriteProvider) {
        super(clientWorld, d, e, f, spriteProvider);
        this.spriteProvider = spriteProvider;
        this.setSpriteFromAge(spriteProvider);
        this.lifetime = 30;
        this.quadSize = 1.0F;
        this.setSize(1.0F, 1.0F);
    }

    @Override
    public int getLightColor(float tint) {
        return 15728880;
    }

    public void setStartGap(float start, float end){
        this.startGap = start;
        this.endGap = end;
        this.gap = start;
        this.prevGap = start;
    }

    public void setStartAlpha(float start, float end){
        this.startAlpha = start;
        this.endAlpha = end;
        this.alpha = start;
        this.prevAlpha = start;
    }

    @Override
    public void tick() {
        this.prevGap = this.gap;
        this.prevAlpha = this.alpha;

        if (this.gap == this.lifetime - 1){
            this.gap = this.endGap;
        }
        else {
            this.gap = Mth.lerp(((float) this.age+1) / ((float) this.lifetime), this.startGap, this.endGap);
        }

        this.alpha = Mth.lerp(((float) this.age+1) / ((float) this.lifetime), this.startAlpha, this.endAlpha);

        //this.alpha -= 1F /this.maxAge;
        if (this.age++ >= this.lifetime) {
            this.remove();
        } else {
            this.setSpriteFromAge(this.spriteProvider);
        }
    }

    public void setStart(Vec3 pos, Vec3 angles){
        this.prevPosition = pos;

        Quaternionf quaternionf = Axis.YP.rotationDegrees((float) angles.y - 90.0F)
                .mul(Axis.ZP.rotationDegrees((float) angles.z + 90.0F));

        Quaternionf quaternionf1 = new Quaternionf(quaternionf).mul(Axis.YP.rotationDegrees(90.0F));

        this.angles.add(quaternionf);
        this.angles2.add(quaternionf1);
        this.prevPositions.add(pos);
        this.tickDeltas.add(0.0F);
    }

    protected float getGap(float tickDelta){
        float headGap = this.startGap - (( this.startGap / Math.min(this.age + this.index, this.lifetime)) * Math.min(this.age, this.lifetime));
        //float tailGap = this.startGap - (( this.startGap / this.maxAge) * Math.min(Math.max(this.maxAge - this.index, 0) + this.age, this.maxAge));
        float tailGap = this.startGap - (( this.startGap / Math.min(this.age + this.index, this.lifetime)) * Math.min(this.age + 1, this.lifetime));
        return tickDelta == 0? tailGap : tickDelta == 1F? headGap : Mth.lerp(tickDelta, tailGap, headGap);
    }


    @Override
    public void render(VertexConsumer vertexConsumer, Camera camera, float tickDelta) {
        //super.render(vertexConsumer,camera,tickDelta);

        if (this.age == 0){
            if (this.prevPositions.isEmpty()) {
                setStart(this.prevPosition, new Vec3(this.prevRoll, this.prevYaw, this.prevPitch));
            }
            else if (this.tickDeltas.getLast() != tickDelta) {
                float yaw = Mth.lerp(tickDelta, this.prevYaw, this.yaw);
                float pitch = Mth.lerp(tickDelta, this.prevPitch, this.pitch);

                Quaternionf quaternionf = Axis.YP.rotationDegrees(yaw - 90.0F)
                        .mul(Axis.ZP.rotationDegrees(pitch + 90.0F));

                Quaternionf quaternionf1 = new Quaternionf(quaternionf).mul(Axis.YP.rotationDegrees(90.0F));


                float pX;
                float pY;
                float pZ;
                pX = (float) Mth.lerp(tickDelta, this.prevPosition.x, this.position.x);
                pY = (float) Mth.lerp(tickDelta, this.prevPosition.y, this.position.y);
                pZ = (float) Mth.lerp(tickDelta, this.prevPosition.z, this.position.z);
                Vec3 pos = new Vec3(pX, pY, pZ);

                if (this.roll != 0.0F) {
                    quaternionf.rotateZ(Mth.lerp(tickDelta, this.oRoll, this.roll));
                }

                this.angles.add(quaternionf);
                this.angles2.add(quaternionf1);
                this.prevPositions.add(pos);
                this.tickDeltas.add(tickDelta);
            }
        }
        else if (!this.tickDeltas.isEmpty()  && this.tickDeltas.getLast() != 1){
            Quaternionf quaternionf = Axis.YP.rotationDegrees(this.yaw - 90.0F)
                    .mul(Axis.ZP.rotationDegrees(this.pitch + 90.0F));

            Quaternionf quaternionf1 = new Quaternionf(quaternionf).mul(Axis.YP.rotationDegrees(90.0F));

            Vec3 pos = new Vec3(this.position.x, this.position.y, this.position.z);

            if (this.roll != 0.0F) {
                quaternionf.rotateZ(Mth.lerp(1F, this.oRoll, this.roll));
            }

            this.angles.add(quaternionf);
            this.angles2.add(quaternionf1);
            this.prevPositions.add(pos);
            this.tickDeltas.add(1F);
        }

        renderTrailQuads(vertexConsumer, camera);


        //this.method_60373(vertexConsumer, camera, quaternionf, tickDelta);
    }
    protected void renderTrailQuads(VertexConsumer vertexConsumer, Camera camera){
        for (int i = 0; i < this.prevPositions.size() - 1; i++) {
            this.addQuad(vertexConsumer, camera, i);
        }
    }

    protected void addQuad(VertexConsumer vertexConsumer, Camera camera, int index){



        Vec3 pos1 = this.prevPositions.get(index);
        Vec3 pos2 = this.prevPositions.get(index + 1);
        float tickDelta1 = this.tickDeltas.get(index);
        float tickDelta2 = this.tickDeltas.get(index + 1);

        Quaternionf angle1 = new Quaternionf(this.angles.get(index));
        Quaternionf angle1Rot = new Quaternionf(this.angles2.get(index));
        Quaternionf angle2 = new Quaternionf(this.angles.get(index + 1));
        Quaternionf angle2Rot = new Quaternionf(this.angles2.get(index + 1));

        //angle1 = t1;
        //angle2 = t2;


        //angle1 = angle1.rotationYXZ((float) Math.PI - camera.getYaw() * (float) (Math.PI / 180.0), -camera.getPitch() * (float) (Math.PI / 180.0),roll1 * (float) (Math.PI / 180.0));
        //angle2 = angle2.rotationYXZ((float) Math.PI - camera.getYaw() * (float) (Math.PI / 180.0), -camera.getPitch() * (float) (Math.PI / 180.0),roll2 * (float) (Math.PI / 180.0));

        /*
        angle1 = angle1.mul(RotationAxis.POSITIVE_Z.rotation((camera.getYaw() - MathHelper.lerp(tickDelta1, this.prevYaw, this.yaw))));
        angle2 = angle2.mul(RotationAxis.POSITIVE_Z.rotation((camera.getYaw() - MathHelper.lerp(tickDelta1, this.prevYaw, this.yaw))));
         */

        float j = this.getQuadSize(tickDelta1);
        float j2 = this.getQuadSize(tickDelta2);
        float k = this.getU0();
        float l = this.getU1();
        float m = this.getV0();
        float n = this.getV1();
        int o = this.getLightColor(tickDelta1);
        int o2 = this.getLightColor(tickDelta2);

        pos1 = pos1.subtract(ClientCompat.position(camera));
        pos2 = pos2.subtract(ClientCompat.position(camera));

        this.addVertex(vertexConsumer, angle1, (float) pos1.x, (float) pos1.y, (float) pos1.z, getGap(tickDelta1),0F, j, k, Mth.lerp(tickDelta1, n, m), o, Mth.lerp(tickDelta1, this.alpha, this.prevAlpha));
        this.addVertex(vertexConsumer, angle1, (float) pos1.x, (float) pos1.y, (float) pos1.z, -getGap(tickDelta1),0F, j, l, Mth.lerp(tickDelta1, n, m), o, Mth.lerp(tickDelta1, this.alpha, this.prevAlpha));
        this.addVertex(vertexConsumer, angle2, (float) pos2.x, (float) pos2.y, (float) pos2.z, -getGap(tickDelta2),0F, j2, l, Mth.lerp(tickDelta2, n, m), o2, Mth.lerp(tickDelta2, this.alpha, this.prevAlpha));
        this.addVertex(vertexConsumer, angle2, (float) pos2.x, (float) pos2.y, (float) pos2.z, getGap(tickDelta2),0F, j2, k, Mth.lerp(tickDelta2, n, m), o2, Mth.lerp(tickDelta2, this.alpha, this.prevAlpha));

        this.addVertex(vertexConsumer, angle2, (float) pos2.x, (float) pos2.y, (float) pos2.z, getGap(tickDelta2),0F, j2, k, Mth.lerp(tickDelta2, n, m), o2, Mth.lerp(tickDelta2, this.alpha, this.prevAlpha));
        this.addVertex(vertexConsumer, angle2, (float) pos2.x, (float) pos2.y, (float) pos2.z, -getGap(tickDelta2),0F, j2, l, Mth.lerp(tickDelta2, n, m), o2, Mth.lerp(tickDelta2, this.alpha, this.prevAlpha));
        this.addVertex(vertexConsumer, angle1, (float) pos1.x, (float) pos1.y, (float) pos1.z, -getGap(tickDelta1),0F, j, l, Mth.lerp(tickDelta1, n, m), o, Mth.lerp(tickDelta1, this.alpha, this.prevAlpha));
        this.addVertex(vertexConsumer, angle1, (float) pos1.x, (float) pos1.y, (float) pos1.z, getGap(tickDelta1),0F, j, k, Mth.lerp(tickDelta1, n, m), o, Mth.lerp(tickDelta1, this.alpha, this.prevAlpha));

        this.addVertex(vertexConsumer, angle1Rot, (float) pos1.x, (float) pos1.y, (float) pos1.z, getGap(tickDelta1),0F, j, k, Mth.lerp(tickDelta1, n, m), o, Mth.lerp(tickDelta1, this.alpha, this.prevAlpha));
        this.addVertex(vertexConsumer, angle1Rot, (float) pos1.x, (float) pos1.y, (float) pos1.z, -getGap(tickDelta1),0F, j, l, Mth.lerp(tickDelta1, n, m), o, Mth.lerp(tickDelta1, this.alpha, this.prevAlpha));
        this.addVertex(vertexConsumer, angle2Rot, (float) pos2.x, (float) pos2.y, (float) pos2.z, -getGap(tickDelta2),0F, j2, l, Mth.lerp(tickDelta2, n, m), o2, Mth.lerp(tickDelta2, this.alpha, this.prevAlpha));
        this.addVertex(vertexConsumer, angle2Rot, (float) pos2.x, (float) pos2.y, (float) pos2.z, getGap(tickDelta2),0F, j2, k, Mth.lerp(tickDelta2, n, m), o2, Mth.lerp(tickDelta2, this.alpha, this.prevAlpha));

        this.addVertex(vertexConsumer, angle2Rot, (float) pos2.x, (float) pos2.y, (float) pos2.z, getGap(tickDelta2),0F, j2, k, Mth.lerp(tickDelta2, n, m), o2, Mth.lerp(tickDelta2, this.alpha, this.prevAlpha));
        this.addVertex(vertexConsumer, angle2Rot, (float) pos2.x, (float) pos2.y, (float) pos2.z, -getGap(tickDelta2),0F, j2, l, Mth.lerp(tickDelta2, n, m), o2, Mth.lerp(tickDelta2, this.alpha, this.prevAlpha));
        this.addVertex(vertexConsumer, angle1Rot, (float) pos1.x, (float) pos1.y, (float) pos1.z, -getGap(tickDelta1),0F, j, l, Mth.lerp(tickDelta1, n, m), o, Mth.lerp(tickDelta1, this.alpha, this.prevAlpha));
        this.addVertex(vertexConsumer, angle1Rot, (float) pos1.x, (float) pos1.y, (float) pos1.z, getGap(tickDelta1),0F, j, k, Mth.lerp(tickDelta1, n, m), o, Mth.lerp(tickDelta1, this.alpha, this.prevAlpha));
    }

    private void addVertex(
            VertexConsumer vertexConsumer, Quaternionf quaternionf, float f, float g, float h, float i, float j, float k, float l, float m, int n , float alpha
    ){
        Vector3f vector3f = new Vector3f(i, j, 0.0F).rotate(quaternionf).mul(k).add(f, g, h);
        vertexConsumer.addVertex(vector3f.x(), vector3f.y(), vector3f.z()).setUv(l, m).setColor(this.rCol, this.gCol, this.bCol, alpha).setLight(n);
    }


    public static class Factory implements ParticleProvider<TrailParticleEffect> {
        private final SpriteSet spriteProvider;
        float startSize;
        float endSize;
        float startAlpha;
        float endAlpha;
        int maxAge;

        public Factory(SpriteSet spriteProvider, float startSize, float endSize, float startAlpha, float endAlpha, int maxAge) {
            this.spriteProvider = spriteProvider;
            this.startSize = startSize;
            this.endSize = endSize;
            this.startAlpha = startAlpha;
            this.endAlpha = endAlpha;
            this.maxAge = maxAge;
        }

        //? if >=1.21.11 {
        /*public Particle createParticle(TrailParticleEffect parameters, ClientLevel clientWorld, double d, double e, double f, double g, double h, double i, net.minecraft.util.RandomSource random) {
        *///?} else {
        public Particle createParticle(TrailParticleEffect parameters, ClientLevel clientWorld, double d, double e, double f, double g, double h, double i) {
        //?}
            ShadedProjectileTrailParticle streakParticle = new ShadedProjectileTrailParticle(clientWorld, d, e, f, this.spriteProvider);
            streakParticle.setColor(parameters.getRed(),parameters.getGreen(), parameters.getBlue());
            streakParticle.roll = parameters.getRoll();
            streakParticle.yaw = parameters.getYaw();
            streakParticle.pitch = parameters.getPitch();
            streakParticle.prevRoll = parameters.getPrevRoll();
            streakParticle.prevYaw = parameters.getPrevYaw();
            streakParticle.prevPitch = parameters.getPrevPitch();
            streakParticle.position = parameters.getPos();
            streakParticle.prevPosition = parameters.getPrevPos();
            streakParticle.index = parameters.getIndex();

            streakParticle.lifetime = this.maxAge;
            streakParticle.setStartGap(this.startSize / 2, this.endSize / 2);
            streakParticle.setStartAlpha(this.startAlpha * parameters.getAlpha(), this.endAlpha * parameters.getAlpha());
            return streakParticle;
        }
    }
}
