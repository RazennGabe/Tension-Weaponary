package me.gv0id.arbalests.util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.network.protocol.game.ClientboundTickingStatePacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/// Time running slower near some things: a cosmic explosion, a waiting Cosmic Disc, a disc's effects. Each is a pulse
/// round a point: at most down to its slowest tick rate in the middle, back to normal at its edge (and, for a fading
/// one, over its life). Things there tick slower on the server (they skip ticks); a player there gets their own
/// game's tick rate lowered (the vanilla tick rate sync, sent to them alone), so they see and move in slow motion.
public final class TimeDilation {
    private record Pulse(ResourceKey<Level> dimension, Vec3 at, double radius, float slowest, int duration, long start, boolean fades) {
    }

    private static final List<Pulse> PULSES = new ArrayList<>();
    /// How far through its next tick each slowed thing is (a tick is taken when this reaches 1).
    private static final Map<Entity, float[]> PROGRESS = new WeakHashMap<>();
    /// The tick rate each player was last sent.
    private static final Map<UUID, Float> SENT = new HashMap<>();
    /// Normal speed: no slower than this counts as normal (ticks a second).
    private static final float NORMAL = 20.0F;

    /// A cosmic explosion: slowest in the middle, wearing off over a few seconds.
    public static final float EXPLOSION_SLOWEST = 6.0F;
    public static final double EXPLOSION_RADIUS = 32.0;
    public static final int EXPLOSION_TICKS = 60;
    /// A waiting Cosmic Disc with its owner right by it (less as they are further off).
    public static final float WAITING_SLOWEST = 12.0F;
    public static final double WAITING_RADIUS = 16.0;
    /// A disc's effects (its shockwaves and booms): a touch slower, a moment.
    public static final float EFFECT_SLOWEST = 18.5F;
    public static final double EFFECT_RADIUS = 6.0;
    public static final int EFFECT_TICKS = 10;

    private TimeDilation() {
    }

    /// Slows time round a point, down to slowest ticks a second in its middle, for duration ticks: fading out over
    /// them if it fades, otherwise all at once at the end (kept up by being sent again).
    public static void pulse(ServerLevel level, Vec3 at, double radius, float slowest, int duration, boolean fades) {
        if (slowest >= NORMAL) return;
        PULSES.add(new Pulse(level.dimension(), at, radius, slowest, duration, level.getGameTime(), fades));
    }

    public static void explosion(ServerLevel level, Vec3 at) {
        pulse(level, at, EXPLOSION_RADIUS, EXPLOSION_SLOWEST, EXPLOSION_TICKS, true);
    }

    public static void effect(ServerLevel level, Vec3 at) {
        pulse(level, at, EFFECT_RADIUS, EFFECT_SLOWEST, EFFECT_TICKS, true);
    }

    /// The tick rate at a point now (ticks a second; NORMAL if nothing slows it).
    public static float tickRate(ServerLevel level, Vec3 at) {
        if (PULSES.isEmpty()) return NORMAL;
        long now = level.getGameTime();
        float rate = NORMAL;
        for (int k = PULSES.size() - 1; k >= 0; k--) {
            Pulse pulse = PULSES.get(k);
            long age = now - pulse.start();
            if (age >= pulse.duration() || age < 0) {
                PULSES.remove(k);
                continue;
            }
            if (pulse.dimension() != level.dimension()) continue;
            double distance = pulse.at().distanceTo(at);
            if (distance >= pulse.radius()) continue;
            float close = (float) (1.0 - distance / pulse.radius());
            float fade = pulse.fades() ? 1.0F - age / (float) pulse.duration() : 1.0F;
            rate = Math.min(rate, NORMAL - (NORMAL - pulse.slowest()) * close * fade);
        }
        return rate;
    }

    /// Whether an entity (not a player: their own game is slowed instead) skips this tick, being somewhere slowed.
    public static boolean skips(ServerLevel level, Entity entity) {
        if (PULSES.isEmpty() || entity instanceof Player) return false;
        float rate = tickRate(level, entity.position());
        if (rate >= NORMAL - 0.01F) {
            PROGRESS.remove(entity);
            return false;
        }
        float[] progress = PROGRESS.computeIfAbsent(entity, e -> new float[1]);
        progress[0] += rate / NORMAL;
        if (progress[0] >= 1.0F) {
            progress[0] -= 1.0F;
            return false;
        }
        return true;
    }

    /// Each tick for each player: their game's tick rate follows how slowed it is where they are.
    public static void tickPlayer(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level) || level.getServer() == null) return;
        float normal = level.getServer().tickRateManager().tickrate();
        float rate = Math.min(normal, normal * tickRate(level, player.position()) / NORMAL);
        Float sent = SENT.get(player.getUUID());
        float last = sent == null ? normal : sent;
        if (Math.abs(rate - last) < 0.05F && !(rate == normal && last != normal)) return;
        SENT.put(player.getUUID(), rate);
        player.connection.send(new ClientboundTickingStatePacket(rate, level.getServer().tickRateManager().isFrozen()));
    }
}
