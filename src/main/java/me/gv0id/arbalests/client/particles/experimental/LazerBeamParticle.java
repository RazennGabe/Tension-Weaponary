package me.gv0id.arbalests.client.particles.experimental;

import me.gv0id.arbalests.client.render.ClientCompat;
import me.gv0id.arbalests.client.particles.ArbParticle;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import me.gv0id.arbalests.particle.RecisableTrailParticleEffect;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;

public class LazerBeamParticle extends ArbParticle {
    private final SpriteSet spriteProvider;

    Vec3 position;
    Vec3 prevPosition;

    float startGap;
    float endGap;
    float gap;
    float prevGap;

    float prevAlpha;
    float startAlpha;
    float endAlpha;

    float edgePorcentage;
    float maxEdgeSize;

    ArrayList<Vec3> vertexPoint;
    ArrayList<Vec3> positionList = new ArrayList<>();
    ArrayList<Float> tickDeltas = new ArrayList<>();

    protected LazerBeamParticle(ClientLevel clientWorld, double d, double e, double f, SpriteSet spriteProvider) {
        super(clientWorld, d, e, f, spriteProvider);
        this.spriteProvider = spriteProvider;
        this.setSpriteFromAge(spriteProvider);
        this.lifetime = 30;
        this.quadSize = 1.0F;
        this.setSize(1.0F, 1.0F);

        this.edgePorcentage = 5;
        this.maxEdgeSize = 0.5F;
    }

    @Override
    public int getLightColor(float tint) {
        return 15728880;
    }


    public void setGap(float start, float end){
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
        //this.world.addParticle(ParticleTypes.FLAME, this.x, this.y, this.z, 0, 0, 0);

        if (this.gap == this.lifetime - 1){
            this.gap = this.endGap;
        }
        else {
            this.gap = Mth.lerp(((float) this.age+1) / ((float) this.lifetime), this.startGap, this.endGap);
        }

        this.alpha = Mth.lerp(((float) this.age+1) / ((float) this.lifetime), this.startAlpha, this.endAlpha);

        //this.alpha -= 1F /this.maxAge;\
        this.age++;
        if (this.age >= this.lifetime) {
            this.remove();
        } else {
            this.setSpriteFromAge(this.spriteProvider);
        }
    }

    @Override
    public void render(VertexConsumer vertexConsumer, Camera camera, float tickDelta) {
        vertexPoint = new ArrayList<>();

        Vec3 pos = new Vec3(this.x, this.y, this.z);

        double length = pos.subtract(this.position).length();
        double size = (edgePorcentage / 100) * length;
        if (size > maxEdgeSize){
            size = maxEdgeSize;
        }

        Vec3 vec3d = new Vec3(this.x, this.y, this.z).subtract(position).normalize();

        if (this.positionList.isEmpty()){
            this.positionList.add(position);
            this.tickDeltas.add(0F);
            this.positionList.add(position.add(vec3d.scale(size)));
            this.tickDeltas.add((float)(size / length));

            this.positionList.add(pos.subtract(vec3d.scale(size)));
            this.tickDeltas.add((float)((1.0F) - (size / length)));
            this.positionList.add(pos);
            this.tickDeltas.add(1F);
        }


        renderTrailQuads(vertexConsumer, camera);


        //this.method_60373(vertexConsumer, camera, quaternionf, tickDelta);
    }

    protected void renderTrailQuads(VertexConsumer vertexConsumer, Camera camera){

        Vec3 cameraPos = ClientCompat.position(camera);
        // Calculate the vertex points for the trail

        this.RotatePoints(vertexConsumer, cameraPos, 0, 0);
        this.RotatePoints(vertexConsumer, cameraPos, this.gap, 1);
        this.RotatePoints(vertexConsumer, cameraPos, this.gap, 2);
        this.RotatePoints(vertexConsumer, cameraPos, 0, 3);

        if (this.positionList.size() > 2){
            for (int i = 0; i < this.positionList.size() - 1; i++) {
                /*
                if (i != 1){
                    continue;
                }
                 */
                float k = this.getU0();
                float l = this.getU1();
                float m = this.getV0();
                float n = this.getV1();
                renderQuad(vertexConsumer,
                        this.vertexPoint.get(i * 2),
                        this.vertexPoint.get((i * 2) + 1),
                        this.vertexPoint.get((i * 2) + 2),
                        this.vertexPoint.get((i * 2) + 3),
                        k, l, Mth.lerp(this.tickDeltas.get(i),m,n), Mth.lerp(this.tickDeltas.get(i+1),m,n),
                        this.getLightColor(1F),
                        alpha, alpha
                );
            }
        }

    }

    protected void RotatePoints(VertexConsumer vertexConsumer, Vec3 cameraPos,float gap, int index){

        // Calculate the normal of the path for gap == 0
        if (gap == 0){
            vertexPoint.add((this.positionList.get(index)).subtract(cameraPos));
            vertexPoint.add((this.positionList.get(index)).subtract(cameraPos));
            return;
        }

        if (gap < 0){
            gap = -gap;
        }

        // Calculate the normal of the path
        Vec3 prevPos;
        if (index == 0){
            prevPos = this.prevPosition;
        }
        else {
            prevPos = this.positionList.get(index - 1);
        }
        Vec3 pos = this.positionList.get(index);

        Vec3 pathDirection = this.positionList.get(index).subtract(prevPos).normalize();

        Vec3 normal = pathDirection.cross(cameraPos.subtract(pos.add(prevPos).scale(0.5))).normalize();
        //normal = new Vec3d(1,0 ,0);

        vertexPoint.add(pos.add(
                normal.scale(
                        gap
                )).subtract(cameraPos)
        );
        vertexPoint.add(pos.add(
                normal.scale(
                        -gap
                )).subtract(cameraPos)
        );
    }

    protected void renderQuad(VertexConsumer vertexConsumer, Vec3 posA1, Vec3 posA2, Vec3 posB1, Vec3 posB2, float u1, float u2, float v1, float v2, int light, float alpha1 ,float alpha2){
        this.addVertex(vertexConsumer, posA2, u1, v1, light, alpha1);
        this.addVertex(vertexConsumer, posA1, u2, v1, light, alpha1);
        this.addVertex(vertexConsumer, posB1, u2, v2, light, alpha2);
        this.addVertex(vertexConsumer, posB2, u1, v2, light, alpha2);
    }

    private void addVertex(
            VertexConsumer vertexConsumer, Vec3 pos, float u, float v, int light, float alpha
    ){
        vertexConsumer.addVertex((float) pos.x, (float) pos.y, (float) pos.z).setUv(u, v).setColor(this.rCol, this.gCol, this.bCol, alpha).setLight(light);
    }

    public static class Factory implements ParticleProvider<RecisableTrailParticleEffect> {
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
        /*public Particle createParticle(RecisableTrailParticleEffect parameters, ClientLevel clientWorld, double d, double e, double f, double g, double h, double i, net.minecraft.util.RandomSource random) {
        *///?} else {
        public Particle createParticle(RecisableTrailParticleEffect parameters, ClientLevel clientWorld, double d, double e, double f, double g, double h, double i) {
        //?}
            LazerBeamParticle lazerBeamParticle = new LazerBeamParticle(clientWorld, d, e, f, this.spriteProvider);
            lazerBeamParticle.setColor(parameters.getRed(),parameters.getGreen(), parameters.getBlue());
            lazerBeamParticle.position = parameters.getPos();
            lazerBeamParticle.prevPosition = parameters.getPrevPos();

            lazerBeamParticle.lifetime = parameters.age();
            lazerBeamParticle.setGap((this.startSize / 2) * parameters.getSize() , (this.endSize / 2) * parameters.getSize());
            lazerBeamParticle.setStartAlpha(this.startAlpha * parameters.getAlpha(), this.endAlpha * parameters.getAlpha());
            return lazerBeamParticle;
        }
    }
}
