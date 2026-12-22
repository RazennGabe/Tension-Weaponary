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
    /// Width of the transparent border on each side of the disc trail textures (2 of 16 pixels).
    private static final float TEXTURE_BORDER = 2.0F / 16.0F;

    /// Part of the trail's length, at the tail, over which it fades out.
    private static final float FADE_OUT = 0.25F;

    /// Part of the trail's length, from the head, over which it fades in.
    private static final float FADE_IN = 0.15F;

    /// How far each of a flat trail's two arcs curves out of its plane, relative to its half width (0 is flat).
    private static final double BOW = 0.3;
    /// Bow of the round trails: a flattened round tube (1.0 would be a full circle).
    private static final double ROUND_BOW = 0.6;
    /// Rows across a flat trail's arc (one more than the strips it is made of).
    private static final int ARC_ROWS = 7;

    /// `side` and `normal` are the entity's own axes, for trails that lie in the entity's plane; null for camera-facing ones.
    private record Point(Vec3 pos, float time, float width, Vec3 side, Vec3 normal) {
        Point(Vec3 pos, float time, float width) {
            this(pos, time, width, null, null);
        }

        Point at(Vec3 pos, float time, float width) {
            return new Point(pos, time, width, this.side, this.normal);
        }
    }

    private final List<Point> points = new ArrayList<>();
    private Entity target;
    private final float width;
    private final int length;
    private final float endWidth;
    private final float startAlpha;
    private final float endAlpha;
    /// Whether the trail has a closed cross-section: a lens (flat trails) or a circle (round ones).
    private final boolean flat;
    private final boolean round;
    /// How far each half of the cross-section bulges, relative to its half width: 1 is a circle.
    private final double bow;
    /// Transparent border on each side of the texture, left out across the cross-section.
    private final float textureBorder;
    /// Round trails: the last point's normal, carried along the path so the tube never twists.
    private Vec3 lastNormal;

    protected RibbonTrailParticle(ClientLevel level, Entity target, SpriteSet sprites, RibbonTrailEffect effect, Style style) {
        super(level, target.getX(), target.getY(), target.getZ(), sprites);
        this.target = target;
        BY_TARGET.computeIfAbsent(target, t -> new ArrayList<>()).add(new java.lang.ref.WeakReference<>(this));
        this.type = effect.type();
        this.width = effect.width();
        this.length = Math.max(1, effect.length());
        this.endWidth = style.endWidth;
        this.startAlpha = style.startAlpha * effect.alpha();
        this.endAlpha = style.endAlpha * effect.alpha();
        this.flat = style.flat || style.round;
        this.round = style.round;
        this.bow = style.round ? ROUND_BOW : BOW;
        this.textureBorder = style.round ? 0.0F : TEXTURE_BORDER;
        this.setColor(effect.red(), effect.green(), effect.blue());
        this.gravity = 0.0F;
        this.hasPhysics = false;
        this.lifetime = Integer.MAX_VALUE;
        this.record();
    }

    private Vec3 anchor(float partialTick) {
        if (this.target instanceof RibbonTrailEffect.Source source) {
            Vec3 origin = source.trailOrigin(partialTick);
            if (origin != null) return origin;
        }
        return this.target.getEyePosition(partialTick);
    }

    /// A point of the path; flat trails also take the entity's orientation (the same rotation its renderer uses).
    private Point point(Vec3 pos, float time, float yaw, float pitch, float partialTick) {
        float width = this.width * this.sourceWidth();
        if (!this.flat) return new Point(pos, time, width);
        if (this.round) {
            Vec3 normal = this.carryNormal(pos);
            return new Point(pos, time, width, normal, normal);
        }
        if (this.target instanceof RibbonTrailEffect.Source source) {
            Vec3 normal = source.trailNormal(partialTick);
            // The side is worked out along the path when drawing
            if (normal != null) return new Point(pos, time, width, normal, normal);
        }
        org.joml.Quaternionf rotation = new org.joml.Quaternionf()
                .rotationY((yaw - 90.0F) * Mth.DEG_TO_RAD)
                .rotateZ((pitch + 90.0F) * Mth.DEG_TO_RAD)
                .rotateY(90.0F * Mth.DEG_TO_RAD);
        org.joml.Vector3f side = rotation.transform(new org.joml.Vector3f(1, 0, 0));
        org.joml.Vector3f normal = rotation.transform(new org.joml.Vector3f(0, 0, 1));
        return new Point(pos, time, width, new Vec3(side.x, side.y, side.z), new Vec3(normal.x, normal.y, normal.z));
    }

    /// The normal for a new point of a round trail: the last one, minus its part along the step from the last point
    /// (parallel transport), so it turns only as much as the path does. Starts from straight up.
    private Vec3 carryNormal(Vec3 pos) {
        Vec3 normal = this.lastNormal != null ? this.lastNormal : new Vec3(0.0, 1.0, 0.0);
        if (!this.points.isEmpty()) {
            Vec3 step = pos.subtract(this.points.getLast().pos);
            if (step.lengthSqr() > 1.0E-10) {
                Vec3 direction = step.normalize();
                Vec3 carried = normal.subtract(direction.scale(normal.dot(direction)));
                if (carried.lengthSqr() < 1.0E-4) {
                    carried = direction.cross(Math.abs(direction.x) < 0.9 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 0.0, 1.0));
                }
                normal = carried.normalize();
            }
        }
        return normal;
    }

    private float sourceWidth() {
        return this.target instanceof RibbonTrailEffect.Source source ? Math.max(0.0F, source.trailWidth(this.type)) : 1.0F;
    }

    /// The trail's particle type (an entity can carry trails of more than one), and whether it's cosmic.
    private net.minecraft.core.particles.ParticleType<RibbonTrailEffect> type;
    private boolean cosmic;

    @Override
    public boolean isCosmic() {
        return this.cosmic;
    }

    private void record() {
        Vec3 pos = this.anchor(1.0F);
        if (!this.points.isEmpty() && this.points.getLast().pos.distanceToSqr(pos) < 1.0E-6) {
            return;
        }
        Point point = this.point(pos, this.age, this.target.getYRot(), this.target.getXRot(), 1.0F);
        if (this.round) this.lastNormal = point.normal;
        this.points.add(point);
        this.setPos(pos.x, pos.y, pos.z);
    }

    /// Each entity's trails, so its renderer can draw them when they're in water.
    private static final java.util.Map<Entity, List<java.lang.ref.WeakReference<RibbonTrailParticle>>> BY_TARGET = new java.util.WeakHashMap<>();
    /// Whether any of the trail is in water. Particles are drawn after the water, whose surface then hides them from
    /// above; a wet trail is drawn by its entity's renderer instead, before the water (like WakeRingEntity's rings).
    private boolean wet;
    private boolean viaEntity;

    /// The live trails of an entity that are in water (for its renderer to draw with `renderBeforeWater`).
    public static List<RibbonTrailParticle> wetTrails(Entity entity) {
        List<java.lang.ref.WeakReference<RibbonTrailParticle>> trails = BY_TARGET.get(entity);
        if (trails == null) return List.of();
        List<RibbonTrailParticle> wet = new ArrayList<>();
        trails.removeIf(ref -> {
            RibbonTrailParticle trail = ref.get();
            if (trail == null || !trail.isAlive() || trail.target != entity) return true;
            if (trail.wet) wet.add(trail);
            return false;
        });
        return wet;
    }

    private boolean drawnByEntity() {
        return this.wet && this.target != null && !this.target.isRemoved();
    }

    /// Draws the trail from its entity's renderer (positions are camera-relative, as for a particle).
    public void renderBeforeWater(VertexConsumer vertexConsumer, Camera camera, float tickDelta) {
        this.viaEntity = true;
        try {
            this.render(vertexConsumer, camera, tickDelta);
        } finally {
            this.viaEntity = false;
        }
    }

    private void updateWet() {
        boolean wet = this.target != null && this.target.isInWater();
        for (int i = 0; !wet && i < this.points.size(); i++) {
            wet = this.level.getFluidState(net.minecraft.core.BlockPos.containing(this.points.get(i).pos)).is(net.minecraft.tags.FluidTags.WATER);
        }
        this.wet = wet;
    }

    @Override
    public void tick() {
        this.age++;
        if (this.target != null && (this.target.isRemoved() || this.target.level() != this.level)) {
            this.target = null;
        }
        this.updateWet();
        // A cosmic trail goes at once when its disc stops being cosmic, rather than trailing off
        if (this.cosmic && this.target != null && this.sourceWidth() <= 0.0F) {
            this.remove();
            return;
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
        if (this.drawnByEntity() && !this.viaEntity) return;
        // Entities are drawn one tick behind, between their last two positions: match that.
        float now = this.age - 1 + tickDelta;
        List<Point> path = new ArrayList<>(this.points.size() + 1);
        for (Point point : this.points) {
            if (point.time <= now) path.add(point);
        }
        if (this.target != null) {
            path.add(this.point(this.anchor(tickDelta), now, this.target.getViewYRot(tickDelta), this.target.getViewXRot(tickDelta), tickDelta));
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
            path.set(0, next.at(oldest.pos.lerp(next.pos, t), now - this.length, Mth.lerp(t, oldest.width, next.width)));
        }

        List<Point> curve = smooth(path);
        Vec3 cameraPos = ClientCompat.position(camera);
        int count = curve.size();
        // Distance of each point from the head, along the trail: the trail narrows and fades by it, so its end always
        // closes into a point (a triangle) whatever the speed, and the texture runs along it evenly
        double[] fromHead = new double[count];
        for (int i = count - 2; i >= 0; i--) {
            fromHead[i] = fromHead[i + 1] + curve.get(i).pos.distanceTo(curve.get(i + 1).pos);
        }
        double total = Math.max(fromHead[0], 1.0E-6);
        // Rows across the trail, from one edge to the other: one flat strip, or for flat trails two shallow arcs, one
        // on each side of the entity's plane, meeting at the edges (a lens-shaped cross-section)
        int across = this.flat ? ARC_ROWS : 2;
        int surfaces = this.flat ? 2 : 1;
        Vec3[][][] rows = new Vec3[surfaces][across][count];
        float[] alpha = new float[count];
        float[] v = new float[count];
        Vec3[] centers = new Vec3[count];
        Vec3 lastSide = null;
        for (int i = 0; i < count; i++) {
            Point point = curve.get(i);
            Vec3 side;
            Vec3 normal = null;
            float life = (float) (fromHead[i] / total);
            double half = point.width * Mth.lerp(life, 1.0F, this.endWidth) * 0.5;
            if (point.side != null) {
                // Lies in the entity's plane: across the path, within the plane. Kept pointing the same way as the
                // last point's, so the lens never flips over between two points.
                normal = point.normal;
                Vec3 tangent = tangent(curve.get(Math.max(i - 1, 0)).pos, point.pos, curve.get(Math.min(i + 1, count - 1)).pos);
                side = tangent.cross(normal);
                if (side.lengthSqr() < 1.0E-10) {
                    side = lastSide != null ? lastSide : point.side;
                }
                side = side.normalize();
                if (lastSide != null && side.dot(lastSide) < 0) {
                    side = side.scale(-1);
                }
                normal = side.cross(tangent.lengthSqr() < 1.0E-10 ? normal.cross(side) : tangent);
                normal = normal.lengthSqr() < 1.0E-10 ? point.normal : normal.normalize();
            } else {
                Vec3 tangent = tangent(curve.get(Math.max(i - 1, 0)).pos, point.pos, curve.get(Math.min(i + 1, count - 1)).pos);
                side = tangent.cross(cameraPos.subtract(point.pos));
                if (side.lengthSqr() < 1.0E-10) {
                    side = lastSide != null ? lastSide : new Vec3(0, 1, 0);
                } else {
                    side = side.normalize();
                }
            }
            lastSide = side;
            Vec3 pos = point.pos.subtract(cameraPos);
            centers[i] = pos;
            for (int sf = 0; sf < surfaces; sf++) {
                if (normal == null || half <= 1.0E-6) {
                    for (int r = 0; r < across; r++) {
                        rows[sf][r][i] = pos.add(side.scale(half * (1 - 2.0 * r / (across - 1))));
                    }
                } else {
                    // Circular arc through both edges whose middle rises BOW * half out of the plane, above it for the
                    // first surface and below it for the second. Rows are evenly spaced by angle, so evenly by length
                    // along the arc, and the texture spreads evenly across it.
                    Vec3 out = sf == 0 ? normal : normal.scale(-1);
                    double rise = half * this.bow;
                    double radius = (half * half + rise * rise) / (2 * rise);
                    double spread = Math.asin(half / radius);
                    for (int r = 0; r < across; r++) {
                        double angle = spread * (1 - 2.0 * r / (across - 1));
                        rows[sf][r][i] = pos.add(side.scale(radius * Math.sin(angle))).add(out.scale(radius * (Math.cos(angle) - Math.cos(spread))));
                    }
                }
            }
            // The width closes the tail into a point; fading out only near the very end keeps that point visible
            // (fading along the whole length made the narrow tip nearly clear, so the end looked cut off square)
            alpha[i] = Mth.lerp(Mth.clamp((life - (1.0F - FADE_OUT)) / FADE_OUT, 0.0F, 1.0F), this.startAlpha, this.endAlpha);
            // Fades in over the first stretch behind the head, so it doesn't start at full opacity on the projectile
            alpha[i] *= Mth.clamp(life / FADE_IN, 0.0F, 1.0F);
            v[i] = Mth.lerp(life, this.getV0(), this.getV1());
        }

        if (this.flat) {
            this.renderLens(vertexConsumer, rows, centers, alpha, v, across, count);
            return;
        }
        float[] u = new float[across];
        for (int r = 0; r < across; r++) {
            u[r] = Mth.lerp((float) r / (across - 1), this.getU0(), this.getU1());
        }
        for (int i = 0; i < count - 1; i++) {
            if (alpha[i] <= 0.0F && alpha[i + 1] <= 0.0F) continue;
            for (int r = 0; r < across - 1; r++) {
                // Wound to face the camera, for render types that cull back faces
                this.quad(vertexConsumer, rows[0][r][i], rows[0][r][i + 1], rows[0][r + 1][i + 1], rows[0][r + 1][i], u[r], u[r + 1], v[i], v[i + 1], alpha[i], alpha[i + 1]);
            }
        }
    }

    /// Flat trails: the cross-section is one closed loop (the upper arc, then the lower arc back), a lens around the
    /// entity's plane. Only the faces whose outside faces the camera are drawn, so it is a single solid shape and its
    /// inside never shows.
    private void renderLens(VertexConsumer consumer, Vec3[][][] rows, Vec3[] centers, float[] alpha, float[] v, int across, int count) {
        int loop = 2 * (across - 1);
        Vec3[][] ring = new Vec3[loop][];
        for (int k = 0; k < loop; k++) {
            // Upper arc from one edge to the other, then the lower arc back; the edges are shared
            ring[k] = k < across ? rows[0][k] : rows[1][loop - k];
        }
        // The texture is fixed to the lens: each arc runs across it from one rim to the other, so the rim (where the
        // arcs meet) always shows the texture's edge, and the middle of each arc its middle. The transparent border
        // columns are left out, so the arcs meet on the painted edge instead of a see-through gap.
        float u0 = Mth.lerp(this.textureBorder, this.getU0(), this.getU1());
        float u1 = Mth.lerp(1.0F - this.textureBorder, this.getU0(), this.getU1());
        float[] uAt = new float[loop];
        for (int k = 0; k < loop; k++) {
            int row = k < across ? k : loop - k;
            uAt[k] = Mth.lerp((float) row / (across - 1), u0, u1);
        }
        float[][] u = new float[loop][count];
        for (int k = 0; k < loop; k++) java.util.Arrays.fill(u[k], uAt[k]);
        for (int i = 0; i < count - 1; i++) {
            if (alpha[i] <= 0.0F && alpha[i + 1] <= 0.0F) continue;
            Vec3 center = centers[i].add(centers[i + 1]).scale(0.5);
            for (int k = 0; k < loop; k++) {
                int n = (k + 1) % loop;
                Vec3 a0 = ring[k][i], a1 = ring[k][i + 1], b1 = ring[n][i + 1], b0 = ring[n][i];
                Vec3 mid = a0.add(a1).add(b1).add(b0).scale(0.25);
                Vec3 faceNormal = a1.subtract(a0).cross(b1.subtract(a0)).add(b1.subtract(a0).cross(b0.subtract(a0)));
                double outward = faceNormal.dot(mid.subtract(center));
                double towardCamera = -faceNormal.dot(mid);
                if (outward * towardCamera <= 0) continue;
                if (towardCamera > 0) {
                    this.corner(consumer, a0, u[k][i], v[i], alpha[i]);
                    this.corner(consumer, a1, u[k][i + 1], v[i + 1], alpha[i + 1]);
                    this.corner(consumer, b1, u[n][i + 1], v[i + 1], alpha[i + 1]);
                    this.corner(consumer, b0, u[n][i], v[i], alpha[i]);
                } else {
                    this.corner(consumer, b0, u[n][i], v[i], alpha[i]);
                    this.corner(consumer, b1, u[n][i + 1], v[i + 1], alpha[i + 1]);
                    this.corner(consumer, a1, u[k][i + 1], v[i + 1], alpha[i + 1]);
                    this.corner(consumer, a0, u[k][i], v[i], alpha[i]);
                }
            }
        }
    }

    private void corner(VertexConsumer consumer, Vec3 pos, float u, float v, float alpha) {
        this.vertex(consumer, pos, u, v, alpha);
    }

    private void quad(VertexConsumer consumer, Vec3 a0, Vec3 a1, Vec3 b1, Vec3 b0, float ua, float ub, float v0, float v1, float alpha0, float alpha1) {
        this.vertex(consumer, a0, ua, v0, alpha0);
        this.vertex(consumer, a1, ua, v1, alpha1);
        this.vertex(consumer, b1, ub, v1, alpha1);
        this.vertex(consumer, b0, ub, v0, alpha0);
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
                Point point = p2.at(catmullRom(p0, p1.pos, p2.pos, p3, t), Mth.lerp(t, p1.time, p2.time), Mth.lerp(t, p1.width, p2.width));
                if (p1.normal != null && p2.normal != null) {
                    // Turn the entity's plane gradually between the two points instead of jumping at p2
                    Vec3 normal = p1.normal.lerp(p2.normal.dot(p1.normal) < 0 ? p2.normal.scale(-1) : p2.normal, t);
                    if (normal.lengthSqr() > 1.0E-6) point = new Point(point.pos, point.time, point.width, normal.normalize(), normal.normalize());
                }
                out.add(point);
            }
        }
        out.add(path.getLast());
        return out;
    }

    /// Centripetal Catmull-Rom between p1 and p2 (t from 0 to 1). Unlike the uniform kind it never overshoots into
    /// a loop or a cusp when the points are unevenly spaced, as they are around a bounce, so the trail can't fold.
    private static Vec3 catmullRom(Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, double t) {
        double k0 = 0.0;
        double k1 = k0 + knot(p0, p1);
        double k2 = k1 + knot(p1, p2);
        double k3 = k2 + knot(p2, p3);
        double k = Mth.lerp(t, k1, k2);
        Vec3 a1 = blend(p0, p1, k0, k1, k);
        Vec3 a2 = blend(p1, p2, k1, k2, k);
        Vec3 a3 = blend(p2, p3, k2, k3, k);
        Vec3 b1 = blend(a1, a2, k0, k2, k);
        Vec3 b2 = blend(a2, a3, k1, k3, k);
        return blend(b1, b2, k1, k2, k);
    }

    /// Direction of the path at `at`: the directions from the point before and to the point after, weighted evenly
    /// whatever the distances, so a short step next to a long one doesn't swing it.
    private static Vec3 tangent(Vec3 before, Vec3 at, Vec3 after) {
        Vec3 in = at.subtract(before);
        Vec3 out = after.subtract(at);
        Vec3 sum = (in.lengthSqr() > 1.0E-12 ? in.normalize() : Vec3.ZERO).add(out.lengthSqr() > 1.0E-12 ? out.normalize() : Vec3.ZERO);
        return sum.lengthSqr() > 1.0E-8 ? sum : after.subtract(before);
    }

    private static double knot(Vec3 a, Vec3 b) {
        return Math.max(Math.sqrt(a.distanceTo(b)), 1.0E-4);
    }

    private static Vec3 blend(Vec3 a, Vec3 b, double ka, double kb, double k) {
        return a.scale((kb - k) / (kb - ka)).add(b.scale((k - ka) / (kb - ka)));
    }

    private void vertex(VertexConsumer consumer, Vec3 pos, float u, float v, float alpha) {
        consumer.addVertex((float) pos.x, (float) pos.y, (float) pos.z).setUv(u, v).setColor(this.rCol, this.gCol, this.bCol, alpha).setLight(FULL_BRIGHT);
    }

    @Override
    public int getLightColor(float tint) {
        return FULL_BRIGHT;
    }

    /// How a kind of trail narrows and fades from its head (start) to its tail (end). A flat trail lies in its entity's
    /// plane (as the disc's does) instead of facing the camera.
    /// `flat`: a lens lying in the entity's plane (discs). `round`: a round tube (anything else that flies).
    /// Neither: a flat strip facing the camera.
    public record Style(float endWidth, float startAlpha, float endAlpha, boolean flat, boolean round) {
        public Style(float endWidth, float startAlpha, float endAlpha, boolean flat) {
            this(endWidth, startAlpha, endAlpha, flat, false);
        }

        public Style(float endWidth, float startAlpha, float endAlpha) {
            this(endWidth, startAlpha, endAlpha, false, false);
        }
    }

    public static class Factory implements ParticleProvider<RibbonTrailEffect> {
        private final SpriteSet sprites;
        private final Style style;
        private boolean cosmic;

        public Factory(SpriteSet sprites, Style style) {
            this.sprites = sprites;
            this.style = style;
        }

        /// A cosmic texture: its black shows the end's starfield (see CosmicParticles).
        public Factory cosmic() {
            this.cosmic = true;
            return this;
        }

        //? if >=1.21.9 {
        /*public Particle createParticle(RibbonTrailEffect effect, ClientLevel level, double x, double y, double z, double dx, double dy, double dz, net.minecraft.util.RandomSource random) {
        *///?} else {
        public Particle createParticle(RibbonTrailEffect effect, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
        //?}
            Entity target = level.getEntity(effect.entity());
            if (target == null) return null;
            RibbonTrailParticle particle = new RibbonTrailParticle(level, target, this.sprites, effect, this.style);
            particle.cosmic = this.cosmic;
            return particle;
        }
    }
}
