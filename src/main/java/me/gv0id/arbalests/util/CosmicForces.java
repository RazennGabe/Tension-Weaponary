package me.gv0id.arbalests.util;

import java.util.Map;
import java.util.WeakHashMap;
import me.gv0id.arbalests.entity.effect.CosmicSphereEntity;
import me.gv0id.arbalests.entity.projectile.CosmicClaim;
import me.gv0id.arbalests.entity.projectile.CosmicDiscs;
import me.gv0id.arbalests.entity.projectile.MusicDiscEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/// What a waiting or claimed Cosmic Disc does to how things move round it. Waiting: things weigh less near it. As it comes
/// down: its owner is drawn in and all else pushed out, and right by it things float slowly up; not once it has touched
/// down. As it goes off: whatever is within the starfield (see CosmicSphereEntity) floats up, more strongly, and gets its
/// weight back after that has gone by; and the far shockwave shoves whatever it passes.
/// Each player's own game moves them (see QuakingGround and CosmicSphereEntity), the server all else.
public final class CosmicForces {
    /// How far off it draws in and pushes out as it comes down, and lifts (blocks); how fast at most (blocks a tick), and
    /// how long until it does so in full (ticks). Steeply more toward the middle, as is all of this.
    private static final double RANGE = 16.0;
    private static final double DRAWS = 0.25;
    private static final double PUSHES = 0.3;
    private static final float SETS_IN = 8.0F;
    /// How fast things float up right by it as it comes down, and within the starfield (blocks a tick); how long that takes
    /// to wear off once the starfield has gone by (ticks).
    private static final double RISE = 0.06;
    private static final double SPHERE_RISE = 0.2;
    private static final float WEARS_OFF = 40.0F;
    /// Waiting: how far off things weigh less (blocks), and how much of their weight is gone at most (share).
    private static final double WAITING_RANGE = 8.0;
    private static final float WAITING_LIFT = 0.7F;
    /// How much steeper than its ramp the lift comes on: all of it a little way out from the middle already.
    private static final float LIFT_FULL = 1.8F;
    /// How far below where the starfield leaves things the ground may be without hurting them (blocks, on top of the usual).
    private static final int SOFT = 5;
    /// How quickly things get to the speed they float at (share of what is missing, a tick).
    private static final double EASES = 0.15;
    /// How far the far shockwave shoves (blocks): this to SHOVE_FULL blocks out, quickly less to that at SHOVE_LESS, and
    /// hardly any at SHOVE_ENDS, the last of it.
    private static final double SHOVES = 2.0;
    private static final double SHOVES_LESS = 1.0;
    private static final double SHOVES_LAST = 0.1;
    private static final double SHOVE_FULL = 70.0;
    private static final double SHOVE_LESS = 400.0;
    private static final double SHOVE_ENDS = 1000.0;
    private static final double SHOVE_STEEP = 4.0;

    /// The share of its speed a thing keeps each tick, on the ground and in the air.
    private static final double KEEPS_GROUND = 0.546;
    private static final double KEEPS_AIR = 0.91;

    /// Which of its ticks each thing (the server's) last felt any of this in: once a tick, however time runs where it is.
    private static final Map<Entity, Integer> FELT = new WeakHashMap<>();

    private CosmicForces() {
    }

    /// A waiting disc, or one coming down, moving something for a tick.
    public static void disc(MusicDiscEntity disc, float claim, Entity entity) {
        double distance = entity.position().distanceTo(disc.position());
        if (claim < 0.0F) {
            lift(entity, WAITING_LIFT * full(distance, WAITING_RANGE), 0.0);
            return;
        }
        if (claim >= CosmicClaim.LAND || distance >= RANGE) return;
        float in = Math.min(1.0F, claim / SETS_IN);
        boolean owner = entity instanceof Player player && CosmicDiscs.ownedBy(disc.getStack(), player);
        double dx = entity.getX() - disc.getX(), dz = entity.getZ() - disc.getZ(), out = Math.sqrt(dx * dx + dz * dz);
        if (out > 1.0E-3) {
            double speed = in * MusicDiscEntity.ramp((float) (1.0 - distance / RANGE)) * (owner ? -DRAWS * Math.min(1.0, out / 1.5) : PUSHES);
            // (as much as keeps it at that speed)
            double adds = speed * (1.0 - (entity.onGround() ? KEEPS_GROUND : KEEPS_AIR));
            entity.setDeltaMovement(entity.getDeltaMovement().add(dx / out * adds, 0.0, dz / out * adds));
        }
        lift(entity, in * full(distance, RANGE), RISE);
    }

    private static float full(double distance, double range) {
        return Math.min(1.0F, LIFT_FULL * MusicDiscEntity.ramp((float) (1.0 - distance / range)));
    }

    /// The starfield of an explosion this many ticks old, lifting something for a tick.
    public static void sphere(Vec3 centre, float age, Entity entity) {
        lift(entity, within(entity.position().distanceTo(centre), age), SPHERE_RISE);
    }

    /// How much of the starfield's lift there is this far out: all within it, wearing off after.
    private static float within(double distance, float age) {
        if (distance > CosmicSphereEntity.radiusAt(age)) return 0.0F;
        return CosmicClaim.closing((age - CosmicSphereEntity.clearedAt(distance)) / WEARS_OFF);
    }

    /// Takes this share of something's weight off it, and has it rise toward this speed (blocks a tick) as much.
    private static void lift(Entity entity, float share, double rise) {
        if (share < 0.005F) return;
        double weight = entity.getGravity();
        if (weight <= 0.0) return;
        Vec3 v = entity.getDeltaMovement();
        double y = v.y + weight * share;
        y += Math.max(0.0, rise * share - y) * EASES * share;
        entity.setDeltaMovement(v.x, y, v.z);
    }

    /// The far shockwave passing something: shoves it outward, as many blocks as it does this far out.
    public static void shove(Vec3 centre, Entity entity) {
        double blocks = shoves(entity.position().distanceTo(centre));
        double dx = entity.getX() - centre.x, dz = entity.getZ() - centre.z, out = Math.sqrt(dx * dx + dz * dz);
        if (blocks <= 0.0 || out < 1.0E-3) return;
        Vec3 v = entity.getDeltaMovement();
        double speed, up = v.y;
        if (entity.onGround()) {
            // (off the ground a little, so its feet don't hold it)
            up = 0.1 * blocks;
            speed = blocks / carries(up);
        } else {
            boolean gliding = entity instanceof net.minecraft.world.entity.LivingEntity living && living.isFallFlying();
            speed = blocks * (gliding ? 0.01 : 1.0 - KEEPS_AIR);
        }
        entity.setDeltaMovement(v.x + dx / out * speed, up, v.z + dz / out * speed);
    }

    private static double shoves(double distance) {
        if (distance > SHOVE_ENDS) return 0.0;
        if (distance <= SHOVE_FULL) return SHOVES;
        if (distance <= SHOVE_LESS) {
            double s = (distance - SHOVE_FULL) / (SHOVE_LESS - SHOVE_FULL), last = Math.exp(-SHOVE_STEEP);
            return SHOVES_LESS + (SHOVES - SHOVES_LESS) * (Math.exp(-SHOVE_STEEP * s) - last) / (1.0 - last);
        }
        return SHOVES_LESS * Math.pow(SHOVES_LAST / SHOVES_LESS, (distance - SHOVE_LESS) / (SHOVE_ENDS - SHOVE_LESS));
    }

    /// How far something set off from the ground at 1 block a tick gets in all, going up this fast.
    private static double carries(double up) {
        double far = 0.0, speed = 1.0, y = 0.0;
        for (int tick = 0; tick < 60 && speed > 0.01; tick++) {
            far += speed;
            y += up;
            speed *= tick == 0 || y <= 0.0 ? KEEPS_GROUND : KEEPS_AIR;
            if (y <= 0.0) y = up = 0.0;
            else up = (up - 0.08) * 0.98;
        }
        return far;
    }

    /// The server's part, each of the disc's ticks: all but players moved, and nothing hurt falling from where it floated to.
    /// shoved: how far out the far shockwave was last time; returns how far it is now.
    public static double tick(ServerLevel level, MusicDiscEntity disc, float claim, double shoved) {
        if (claim < CosmicClaim.LAND) {
            double range = claim < 0.0F ? WAITING_RANGE : RANGE;
            for (Entity entity : level.getEntities(disc, new AABB(disc.position(), disc.position()).inflate(range), CosmicForces::moves)) {
                if (entity.position().distanceTo(disc.position()) < range) entity.resetFallDistance();
                if (entity instanceof Player || !feels(entity)) continue;
                disc(disc, claim, entity);
                if (entity.tickCount % 4 == 0) tell(entity);
            }
            return 0.0;
        }
        float age = claim - CosmicClaim.EXPAND;
        if (age < 0.0F) return 0.0;
        Vec3 centre = disc.position().add(0.0, 0.5, 0.0);
        double far = CosmicSphereEntity.farRadiusAt(age), near = CosmicSphereEntity.radiusAt(age);
        for (Entity entity : level.getAllEntities()) {
            if (!moves(entity)) continue;
            double distance = entity.position().distanceTo(centre);
            if (distance > far) continue;
            if (distance <= near) {
                // (still up as all of it is over: the rest of the way down doesn't hurt either)
                if (entity.onGround()) entity.resetFallDistance();
                else entity.fallDistance = -SOFT;
            }
            if (entity instanceof Player) continue;
            if (distance > shoved) {
                shove(centre, entity);
                tell(entity);
            }
            if (distance <= near && feels(entity)) {
                sphere(centre, age, entity);
                if (entity.tickCount % 4 == 0) tell(entity);
            }
        }
        return far;
    }

    /// Has the clients told how it moves now (some things they are seldom told of otherwise).
    private static void tell(Entity entity) {
        //? if >=1.21.11 {
        /*entity.needsSync = true;
        *///?} else {
        entity.hasImpulse = true;
        //?}
    }

    private static boolean feels(Entity entity) {
        Integer last = FELT.put(entity, entity.tickCount);
        return last == null || last != entity.tickCount;
    }

    /// Whether any of this moves it.
    public static boolean moves(Entity entity) {
        return entity.isAlive() && !entity.isSpectator() && !entity.isPassenger() && !(entity instanceof MusicDiscEntity)
                && !(entity instanceof Player player && player.getAbilities().flying);
    }
}
