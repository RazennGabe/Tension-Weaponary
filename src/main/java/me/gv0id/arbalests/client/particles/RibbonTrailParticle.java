package me.gv0id.arbalests.client.particles;

import com.mojang.blaze3d.vertex.VertexConsumer;
import me.gv0id.arbalests.client.render.ClientCompat;
import me.gv0id.arbalests.particle.RibbonTrailEffect;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/// A ribbon that follows an entity's path and always faces the camera.
///
/// Every tick it records where the entity is; each frame it draws one continuous strip through those points, ending at the
/// entity's interpolated position, smoothed with a Catmull-Rom curve. Along its length it narrows and fades with the age
/// of each point, so the tail shrinks back smoothly once the entity stops or is gone. The texture runs across the width
/// (u) and along the length (v).
public class RibbonTrailParticle extends ArbParticle {
    private static final int FULL_BRIGHT = 15728880;
    /// Spans are split into pieces of about this length, in blocks, so curves stay smooth.
    private static final double STEP = 0.2;
    private static final int MAX_STEPS = 8;

    private record Point(Vec3 pos, float time, float width) {}

    private final List<Point> points = new ArrayList<>();
    private Entity target;
    private final float width;
    private final int length;
    private final float endWidth;
    private final float startAlpha;
    private final float endAlpha;

    protected RibbonTrailParticle(ClientLevel level, Entity target, SpriteSet sprites, RibbonTrailEffect effect, Style style) {
        super(level, target.getX(), target.getY(), target.getZ(), sprites);
        this.target = target;
        this.width = effect.width();
        this.length = Math.max(1, effect.length());
        this.endWidth = style.endWidth;
        this.startAlpha = style.startAlpha * effect.alpha();
        this.endAlpha = style.endAlpha * effect.alpha();
        this.setColor(effect.red(), effect.green(), effect.blue());
        this.gravity = 0.0F;
        this.hasPhysics = false;
        this.lifetime = Integer.MAX_VALUE;
        this.record();
    }

    private Vec3 anchor(float partialTick) {
        return this.target.getEyePosition(partialTick);
    }

    private float sourceWidth() {
        return this.target instanceof RibbonTrailEffect.Source source ? Math.max(0.0F, source.trailWidth()) : 1.0F;
    }

    private void record() {
        Vec3 pos = this.anchor(1.0F);
        if (!this.points.isEmpty() && this.points.getLast().pos.distanceToSqr(pos) < 1.0E-6) {
            return;
        }
        this.points.add(new Point(pos, this.age, this.width * this.sourceWidth()));
        this.setPos(pos.x, pos.y, pos.z);
    }

    @Override
    public void tick() {
        this.age++;
        if (this.target != null && (this.target.isRemoved() || this.target.level() != this.level)) {
            this.target = null;
        }
        if (this.target != null) {
            this.record();
        }
        // Keep the newest point past the tail's end, so the tail can be clipped between it and the next one.
        while (this.points.size() > 1 && this.age - 1 - this.points.get(1).time > this.length) {
            this.points.removeFirst();
        }
        if (this.target == null && (this.points.size() < 2 || this.age - 1 - this.points.getLast().time > this.length)) {
            this.remove();
        }
    }

    @Override
    public void render(VertexConsumer vertexConsumer, Camera camera, float tickDelta) {
        // Entities are drawn one tick behind, between their last two positions: match that.
        float now = this.age - 1 + tickDelta;
        List<Point> path = new ArrayList<>(this.points.size() + 1);
        for (Point point : this.points) {
            if (point.time <= now) path.add(point);
        }
        if (this.target != null) {
            path.add(new Point(this.anchor(tickDelta), now, this.width * this.sourceWidth()));
        }
        // Clip the tail where its points reach the end of their life.
        while (path.size() > 1 && now - path.get(1).time >= this.length) {
            path.removeFirst();
        }
        if (path.size() < 2) return;
        Point oldest = path.getFirst();
        if (now - oldest.time > this.length) {
            Point next = path.get(1);
            float t = (now - this.length - oldest.time) / Math.max(1.0E-4F, next.time - oldest.time);
            path.set(0, new Point(oldest.pos.lerp(next.pos, t), now - this.length, Mth.lerp(t, oldest.width, next.width)));
        }

        List<Point> curve = smooth(path);
        Vec3 cameraPos = ClientCompat.position(camera);
        int count = curve.size();
        Vec3[] left = new Vec3[count];
        Vec3[] right = new Vec3[count];
        float[] alpha = new float[count];
        float[] v = new float[count];
        Vec3 lastSide = null;
        for (int i = 0; i < count; i++) {
            Point point = curve.get(i);
            Vec3 tangent = curve.get(Math.min(i + 1, count - 1)).pos.subtract(curve.get(Math.max(i - 1, 0)).pos);
            Vec3 side = tangent.cross(cameraPos.subtract(point.pos));
            if (side.lengthSqr() < 1.0E-10) {
                side = lastSide != null ? lastSide : new Vec3(0, 1, 0);
            } else {
                side = side.normalize();
            }
            lastSide = side;
            float life = Mth.clamp((now - point.time) / this.length, 0.0F, 1.0F);
            double half = point.width * Mth.lerp(life, 1.0F, this.endWidth) * 0.5;
            Vec3 pos = point.pos.subtract(cameraPos);
            left[i] = pos.add(side.scale(half));
            right[i] = pos.subtract(side.scale(half));
            alpha[i] = Mth.lerp(life, this.startAlpha, this.endAlpha);
            v[i] = Mth.lerp(life, this.getV0(), this.getV1());
        }

        float u0 = this.getU0();
        float u1 = this.getU1();
        for (int i = 0; i < count - 1; i++) {
            if (alpha[i] <= 0.0F && alpha[i + 1] <= 0.0F) continue;
            // Wound to face the camera, for render types that cull back faces
            this.vertex(vertexConsumer, left[i], u0, v[i], alpha[i]);
            this.vertex(vertexConsumer, left[i + 1], u0, v[i + 1], alpha[i + 1]);
            this.vertex(vertexConsumer, right[i + 1], u1, v[i + 1], alpha[i + 1]);
            this.vertex(vertexConsumer, right[i], u1, v[i], alpha[i]);
        }
    }

    /// Catmull-Rom through the points, so the trail curves instead of bending at each tick's position.
    private static List<Point> smooth(List<Point> path) {
        List<Point> out = new ArrayList<>();
        int n = path.size();
        for (int i = 0; i < n - 1; i++) {
            Point p1 = path.get(i);
            Point p2 = path.get(i + 1);
            Vec3 p0 = i > 0 ? path.get(i - 1).pos : p1.pos.scale(2).subtract(p2.pos);
            Vec3 p3 = i + 2 < n ? path.get(i + 2).pos : p2.pos.scale(2).subtract(p1.pos);
            int steps = Mth.clamp((int) Math.ceil(p1.pos.distanceTo(p2.pos) / STEP), 1, MAX_STEPS);
            out.add(p1);
            for (int s = 1; s < steps; s++) {
                float t = (float) s / steps;
                out.add(new Point(catmullRom(p0, p1.pos, p2.pos, p3, t), Mth.lerp(t, p1.time, p2.time), Mth.lerp(t, p1.width, p2.width)));
            }
        }
        out.add(path.getLast());
        return out;
    }

    private static Vec3 catmullRom(Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, double t) {
        double t2 = t * t;
        double t3 = t2 * t;
        return p1.scale(2)
                .add(p2.subtract(p0).scale(t))
                .add(p0.scale(2).subtract(p1.scale(5)).add(p2.scale(4)).subtract(p3).scale(t2))
                .add(p1.scale(3).subtract(p0).subtract(p2.scale(3)).add(p3).scale(t3))
                .scale(0.5);
    }

    private void vertex(VertexConsumer consumer, Vec3 pos, float u, float v, float alpha) {
        consumer.addVertex((float) pos.x, (float) pos.y, (float) pos.z).setUv(u, v).setColor(this.rCol, this.gCol, this.bCol, alpha).setLight(FULL_BRIGHT);
    }

    @Override
    public int getLightColor(float tint) {
        return FULL_BRIGHT;
    }

    /// How a kind of trail narrows and fades from its head (start) to its tail (end).
    public record Style(float endWidth, float startAlpha, float endAlpha) {}

    public static class Factory implements ParticleProvider<RibbonTrailEffect> {
        private final SpriteSet sprites;
        private final Style style;

        public Factory(SpriteSet sprites, Style style) {
            this.sprites = sprites;
            this.style = style;
        }

        //? if >=1.21.11 {
        /*public Particle createParticle(RibbonTrailEffect effect, ClientLevel level, double x, double y, double z, double dx, double dy, double dz, net.minecraft.util.RandomSource random) {
        *///?} else {
        public Particle createParticle(RibbonTrailEffect effect, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
        //?}
            Entity target = level.getEntity(effect.entity());
            return target == null ? null : new RibbonTrailParticle(level, target, this.sprites, effect, this.style);
        }
    }
}
