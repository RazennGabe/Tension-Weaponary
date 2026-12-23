package me.gv0id.arbalests.client.particles;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.joml.Quaternionf;
//? if >=1.21.9 {
/*import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.state.QuadParticleRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
*///?} else if >=1.21.2 {
import com.mojang.blaze3d.vertex.PoseStack;
import me.gv0id.arbalests.client.render.RenderLayer;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.TextureAtlas;
//?} else {
/*import net.minecraft.client.particle.TextureSheetParticle;
*///?}

/// Base class for the mod's textured particles.
///
/// Particles draw themselves through `render(VertexConsumer, Camera, float)` like they did up to 1.21.8: the default draws a
/// camera facing quad and subclasses override it (or `renderRotatedQuad`) for custom geometry. From 1.21.9 vanilla only
/// accepts plain quads, so there every ArbParticle goes through {@link ArbParticleGroup}, which replays these calls.
public abstract class ArbParticle
        //? if >=1.21.9 {
        /*extends SingleQuadParticle {
        *///?} else {
        extends TextureSheetParticle {
        //?}

    protected ArbParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        //? if >=1.21.9 {
        /*super(level, x, y, z, sprites.get(0, 1));
        *///?} else {
        super(level, x, y, z);
        this.setSprite(sprites.get(0, 1));
        //?}
    }

    protected ArbParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites) {
        //? if >=1.21.9 {
        /*super(level, x, y, z, dx, dy, dz, sprites.get(0, 1));
        *///?} else {
        super(level, x, y, z, dx, dy, dz);
        this.setSprite(sprites.get(0, 1));
        //?}
    }

    /// Cosmic particles fill their black pixels with a starfield: through the custom end-portal shader, or with the baked
    /// copies of their textures (see {@link CosmicParticles}).
    public boolean isCosmic() {
        return false;
    }

    /// Drawn this many times further from the camera than it is, and as many times bigger: it looks the same, but is behind
    /// what is nearer (for one standing in for something far off).
    private float farther = 1.0F;

    public void drawFarther(float times) {
        this.farther = times;
    }

    /// Where it is drawn, along one axis from the camera.
    protected float drawn(float offset) {
        return offset * this.farther;
    }

    @Override
    public float getQuadSize(float tickDelta) {
        return super.getQuadSize(tickDelta) * this.farther;
    }

    //? if <1.21.9 {
    @Override
    protected void renderRotatedQuad(VertexConsumer vertexConsumer, Quaternionf quaternionf, float x, float y, float z, float tickDelta) {
        super.renderRotatedQuad(vertexConsumer, quaternionf, this.drawn(x), this.drawn(y), this.drawn(z), tickDelta);
    }
    //?}

    private TextureAtlasSprite drawnSprite() {
        return this.isCosmic() ? CosmicParticles.sprite(this.sprite) : this.sprite;
    }

    @Override
    protected float getU0() {
        return this.drawnSprite().getU0();
    }

    @Override
    protected float getU1() {
        return this.drawnSprite().getU1();
    }

    @Override
    protected float getV0() {
        return this.drawnSprite().getV0();
    }

    @Override
    protected float getV1() {
        return this.drawnSprite().getV1();
    }

    //? if >=1.21.9 {
    /*@Override
    public ParticleRenderType getGroup() {
        return ArbParticleGroup.TYPE;
    }

    @Override
    protected SingleQuadParticle.Layer getLayer() {
        return SingleQuadParticle.Layer.TRANSLUCENT;
    }

    @Override
    public void extract(QuadParticleRenderState state, Camera camera, float tickDelta) {
        // Drawn by ArbParticleGroup instead
    }

    public void render(VertexConsumer vertexConsumer, Camera camera, float tickDelta) {
        Quaternionf quaternionf = new Quaternionf();
        this.getFacingCameraMode().setRotation(quaternionf, camera, tickDelta);
        if (this.roll != 0.0F) {
            quaternionf.rotateZ(Mth.lerp(tickDelta, this.oRoll, this.roll));
        }
        this.renderRotatedQuad(vertexConsumer, camera, quaternionf, tickDelta);
    }

    protected void renderRotatedQuad(VertexConsumer vertexConsumer, Camera camera, Quaternionf quaternionf, float tickDelta) {
        Vec3 cam = camera.position();
        float x = (float) (Mth.lerp(tickDelta, this.xo, this.x) - cam.x());
        float y = (float) (Mth.lerp(tickDelta, this.yo, this.y) - cam.y());
        float z = (float) (Mth.lerp(tickDelta, this.zo, this.z) - cam.z());
        this.renderRotatedQuad(vertexConsumer, quaternionf, x, y, z, tickDelta);
    }

    protected void renderRotatedQuad(VertexConsumer vertexConsumer, Quaternionf quaternionf, float x, float y, float z, float tickDelta) {
        x = this.drawn(x);
        y = this.drawn(y);
        z = this.drawn(z);
        float size = this.getQuadSize(tickDelta);
        float u0 = this.getU0();
        float u1 = this.getU1();
        float v0 = this.getV0();
        float v1 = this.getV1();
        int light = this.getLightColor(tickDelta);
        this.quadVertex(vertexConsumer, quaternionf, x, y, z, 1.0F, -1.0F, size, u1, v1, light);
        this.quadVertex(vertexConsumer, quaternionf, x, y, z, 1.0F, 1.0F, size, u1, v0, light);
        this.quadVertex(vertexConsumer, quaternionf, x, y, z, -1.0F, 1.0F, size, u0, v0, light);
        this.quadVertex(vertexConsumer, quaternionf, x, y, z, -1.0F, -1.0F, size, u0, v1, light);
    }

    private void quadVertex(VertexConsumer vertexConsumer, Quaternionf quaternionf, float x, float y, float z, float dx, float dy, float size, float u, float v, int light) {
        Vector3f pos = new Vector3f(dx, dy, 0.0F).rotate(quaternionf).mul(size).add(x, y, z);
        vertexConsumer.addVertex(pos.x(), pos.y(), pos.z()).setUv(u, v).setColor(this.rCol, this.gCol, this.bCol, this.alpha).setLight(light);
    }
    *///?} else if >=1.21.4 {
    @Override
    public ParticleRenderType getRenderType() {
        return this.isCosmic() && CosmicParticles.useShader() ? ParticleRenderType.CUSTOM : ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    public void renderCustom(PoseStack poseStack, MultiBufferSource bufferSource, Camera camera, float tickDelta) {
        this.render(bufferSource.getBuffer(RenderLayer.END_CUTOUT.apply(TextureAtlas.LOCATION_PARTICLES)), camera, tickDelta);
    }
    //?} else if >=1.21.2 {
    /*// Cosmic particles go in the CUSTOM batch, which ParticleEngineCosmicMixin draws with the end-portal shader
    @Override
    public ParticleRenderType getRenderType() {
        return this.isCosmic() && CosmicParticles.useShader() ? ParticleRenderType.CUSTOM : ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
    *///?} else {
    /*// Cosmic particles go in the CUSTOM batch, which ParticleEngineCosmicMixin draws with the end-portal shader
    @Override
    public ParticleRenderType getRenderType() {
        return this.isCosmic() && CosmicParticles.useShader() ? ParticleRenderType.CUSTOM : ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
    *///?}
}
