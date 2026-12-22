package me.gv0id.arbalests.particle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.Entity;

/// A trail that follows an entity: spawn it once and it records the entity's path until the entity is gone, then fades out.
///
/// @param color  ARGB tint (alpha scales the trail's opacity)
/// @param entity id of the entity to follow
/// @param width  width of the trail at its head, in blocks
/// @param length how long a point of the path stays in the trail, in ticks
public record RibbonTrailEffect(ParticleType<RibbonTrailEffect> type, int color, int entity, float width, int length) implements ParticleOptions {

    public static MapCodec<RibbonTrailEffect> createCodec(ParticleType<RibbonTrailEffect> type) {
        return RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.INT.fieldOf("color").forGetter(RibbonTrailEffect::color),
                Codec.INT.fieldOf("entity").forGetter(RibbonTrailEffect::entity),
                Codec.FLOAT.fieldOf("width").forGetter(RibbonTrailEffect::width),
                Codec.INT.fieldOf("length").forGetter(RibbonTrailEffect::length)
        ).apply(instance, (color, entity, width, length) -> new RibbonTrailEffect(type, color, entity, width, length)));
    }

    public static StreamCodec<? super ByteBuf, RibbonTrailEffect> createPacketCodec(ParticleType<RibbonTrailEffect> type) {
        return StreamCodec.composite(
                ByteBufCodecs.INT, RibbonTrailEffect::color,
                ByteBufCodecs.VAR_INT, RibbonTrailEffect::entity,
                ByteBufCodecs.FLOAT, RibbonTrailEffect::width,
                ByteBufCodecs.VAR_INT, RibbonTrailEffect::length,
                (color, entity, width, length) -> new RibbonTrailEffect(type, color, entity, width, length)
        );
    }

    public static RibbonTrailEffect of(ParticleType<RibbonTrailEffect> type, int color, Entity entity, float width, int length) {
        return new RibbonTrailEffect(type, color, entity.getId(), width, length);
    }

    /// Spawns the trail for `entity`, which must be on the client. Call it every tick: it only spawns once per entity.
    public static void attach(ParticleType<RibbonTrailEffect> type, int color, Entity entity, float width, int length) {
        if (!entity.level().isClientSide()) return;
        java.util.Map<Entity, java.lang.ref.WeakReference<Entity>> attachedOfType = ATTACHED.computeIfAbsent(type, t -> new java.util.WeakHashMap<>());
        java.lang.ref.WeakReference<Entity> attached = attachedOfType.get(entity);
        if (attached != null && attached.get() == entity) return;
        // Entities are equal by id, and ids are reused (another server, a rejoin): replace the old key, not just its value
        attachedOfType.remove(entity);
        attachedOfType.put(entity, new java.lang.ref.WeakReference<>(entity));
        entity.level().addParticle(of(type, color, entity, width, length), entity.getX(), entity.getY(), entity.getZ(), 0, 0, 0);
    }

    /// Entities that already have their trail; weak, so they are dropped with the entity.
    private static final java.util.Map<ParticleType<RibbonTrailEffect>, java.util.Map<Entity, java.lang.ref.WeakReference<Entity>>> ATTACHED = new java.util.HashMap<>();

    /// Implemented by entities whose trail changes width as they fly: 1 is the trail's full width, 0 hides it.
    public interface Source {
        float trailWidth();

        /// The width of one of its trails, for an entity that carries more than one.
        default float trailWidth(ParticleType<RibbonTrailEffect> type) {
            return this.trailWidth();
        }

        /// Where the trail starts, if not at the entity's eyes: the point its renderer draws around.
        default net.minecraft.world.phys.Vec3 trailOrigin(float partialTick) {
            return null;
        }

        /// The normal of the entity's plane, for flat trails, if the entity keeps its own; else its yaw and pitch.
        default net.minecraft.world.phys.Vec3 trailNormal(float partialTick) {
            return null;
        }
    }

    public float red() { return (this.color >> 16 & 0xFF) / 255.0F; }
    public float green() { return (this.color >> 8 & 0xFF) / 255.0F; }
    public float blue() { return (this.color & 0xFF) / 255.0F; }
    public float alpha() { return (this.color >>> 24) / 255.0F; }

    @Override
    public ParticleType<RibbonTrailEffect> getType() {
        return this.type;
    }
}
