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
import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.particle.RecisableTrailParticleEffect;
import me.gv0id.arbalests.particle.TrailParticleEffect;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;

public class ExperimentalProjectileTrailParticle extends ArbParticle {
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

    int index;

    ArrayList<Vec3> vertexPoint;
    ArrayList<Vec3> positionList = new ArrayList<>();
    ArrayList<Float> tickDeltas = new ArrayList<>();

    protected ExperimentalProjectileTrailParticle(ClientLevel clientWorld, double d, double e, double f, SpriteSet spriteProvider) {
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

    public void setStart(Vec3 pos){
        this.positionList.add(new Vec3(pos.x,pos.y,pos.z));
        this.tickDeltas.add(0.0F);
    }

    protected float headDelta(){
        float amount =  Math.min(this.age + this.index + 1, this.lifetime);
        float pos = Math.min(this.age, amount);
        return pos / amount;
    }

    protected float tailDelta(){
        float amount =  Math.min(this.age + this.index + 1, this.lifetime);
        float pos = Math.min(this.age, amount);
        return (pos + 1) / amount;
    }

    public float getAlpha(float tickDelta){
        float halpha = Mth.lerp(headDelta(), this.startAlpha, this.endAlpha);
        float talpha = Mth.lerp(tailDelta(), this.startAlpha, this.endAlpha);

        return tickDelta == 0? talpha : tickDelta == 1F? halpha : Mth.lerp(tickDelta, talpha, halpha);
    }


    public float getGap(float tickDelta){
        float hgap = Mth.lerp(headDelta(), this.startGap, this.endGap);
        float tgap = Mth.lerp(tailDelta(), this.startGap, this.endGap);

        return tickDelta == 0? tgap : tickDelta == 1F? hgap : Mth.lerp(tickDelta, tgap, hgap);
    }

    @Override
    public void render(VertexConsumer vertexConsumer, Camera camera, float tickDelta) {
        //super.render(vertexConsumer,camera,tickDelta);
        vertexPoint = new ArrayList<>();
        if (this.age == 0 && (this.tickDeltas.isEmpty() || tickDelta >= this.tickDeltas.getLast())) // Create trail points on 1st tick
        {
            if (this.positionList.isEmpty()) // Ensure 1st point is set to the starting position
            {
                setStart(this.position);
            } else if (this.tickDeltas.getLast() != tickDelta) // Ensure there is no repetition of the same point and creates all other points
            {
                Vec3 pos = new Vec3(
                        Mth.lerp(tickDelta, this.position.x, this.x),
                        Mth.lerp(tickDelta, this.position.y, this.y),
                        Mth.lerp(tickDelta, this.position.z, this.z)
                );

                this.positionList.add(pos);
                this.tickDeltas.add(tickDelta);
            }
        } else if (!this.tickDeltas.isEmpty() && this.tickDeltas.getLast() != 1) // Ensure the last point is set to the ending position
        {
            this.positionList.add(new Vec3(this.x, this.y, this.z));
            this.tickDeltas.add(1F);
        }

        renderTrailQuads(vertexConsumer, camera);


        //this.method_60373(vertexConsumer, camera, quaternionf, tickDelta);
    }
    protected void renderTrailQuads(VertexConsumer vertexConsumer, Camera camera){

        Vec3 cameraPos = ClientCompat.position(camera);
        // Calculate the vertex points for the trail
        for (int i = 0; i < this.positionList.size(); i++) {
            this.RotatePoints(vertexConsumer, cameraPos, i);
        }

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
                        this.getLightColor(this.tickDeltas.get(i)),
                        getAlpha(this.tickDeltas.get(i)), getAlpha(this.tickDeltas.get(i+1))
                );
            }
        }

    }

    protected void renderQuad(VertexConsumer vertexConsumer, Vec3 posA1, Vec3 posA2, Vec3 posB1, Vec3 posB2, float u1, float u2, float v1, float v2, int light, float alpha1 ,float alpha2){
        this.addVertex(vertexConsumer, posA2, u1, v1, light, alpha1);
        this.addVertex(vertexConsumer, posA1, u2, v1, light, alpha1);
        this.addVertex(vertexConsumer, posB1, u2, v2, light, alpha2);
        this.addVertex(vertexConsumer, posB2, u1, v2, light, alpha2);
    }

    protected void RotatePoints(VertexConsumer vertexConsumer, Vec3 cameraPos, int index){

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

        float gapSize = getGap(this.tickDeltas.get(index)) * this.getQuadSize(this.tickDeltas.get(index));

        vertexPoint.add(pos.add(
                normal.scale(
                        gapSize
                )).subtract(cameraPos)
        );
        vertexPoint.add(pos.add(
                normal.scale(
                        -gapSize
                )).subtract(cameraPos)
        );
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
            ExperimentalProjectileTrailParticle streakParticle = new ExperimentalProjectileTrailParticle(clientWorld, d, e, f, this.spriteProvider);
            streakParticle.setColor(parameters.getRed(),parameters.getGreen(), parameters.getBlue());
            streakParticle.position = parameters.getPos();
            streakParticle.prevPosition = parameters.getPrevPos();
            streakParticle.index = parameters.getIndex();

            streakParticle.lifetime = parameters.age();
            streakParticle.setStartGap((this.startSize / 2) * parameters.getSize() , (this.endSize / 2) * parameters.getSize());
            streakParticle.setStartAlpha(this.startAlpha * parameters.getAlpha(), this.endAlpha * parameters.getAlpha());
            return streakParticle;
        }
    }
}
