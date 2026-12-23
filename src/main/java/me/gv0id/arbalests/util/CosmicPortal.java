package me.gv0id.arbalests.util;

import me.gv0id.arbalests.particle.ModParticles;
import me.gv0id.arbalests.sound.ModSounds;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/// Cosmic explosions as portals to the End: seen from anywhere, echoed in the End, and the small harmless cosmic
/// explosions things go through it by.
public final class CosmicPortal {
    /// Players nearer than this see the explosion itself (the game sends it out to here).
    private static final double EXPLOSION_SEEN = 64.0;
    /// How far round a cosmic explosion ender pearls are drawn into the End.
    private static final double PEARL_RANGE = 12.0;

    private static boolean endSeen;
    /// Who set this explosion off (the player behind the cosmic disc), if anyone.
    public static @Nullable net.minecraft.world.entity.player.Player causer;
    /// Where this explosion's ender pearls go instead: with a true Cosmic Disc going home through it, to where it
    /// comes out by its owner (they take their thrower along).
    public static @Nullable ServerLevel pearlLevel;
    public static @Nullable Vec3 pearlTarget;

    private CosmicPortal() {
    }

    /// After a (real) cosmic explosion at pos: players further off see it all the same, it echoes in the End (if the
    /// End has been generated), and ender pearls round it are sent through to the End (or lost, before there is one).
    public static void cosmicExplosion(ServerLevel level, Vec3 pos) {
        // Time slows round it
        me.gv0id.arbalests.util.TimeDilation.explosion(level, pos);
        send(level, ModParticles.COSMIC_FAR_BOOM, pos, EXPLOSION_SEEN);
        @Nullable ServerLevel end = end(level);
        @Nullable Vec3 there = end == null ? null : endPos(level, pos);
        if (end != null && there != null) boom(end, there);
        // Discs caught in it: an inactive Cosmic Disc its owner has replaced wakes as a Revengeful Disc for whoever set
        // it off; a Revengeful Disc goes back through to whoever has it
        for (Entity entity : level.getEntities((Entity) null, new AABB(pos, pos).inflate(PEARL_RANGE),
                e -> e.isAlive() && e.position().distanceTo(pos) <= PEARL_RANGE
                        && e instanceof me.gv0id.arbalests.entity.projectile.MusicDiscEntity)) {
            me.gv0id.arbalests.entity.projectile.MusicDiscEntity disc = (me.gv0id.arbalests.entity.projectile.MusicDiscEntity) entity;
            net.minecraft.world.item.ItemStack stack = disc.getStack();
            if (disc.isCosmicDisc() && disc.isInert() && !disc.isShow() && !disc.isGiven() && causer instanceof ServerPlayer by
                    && me.gv0id.arbalests.entity.projectile.CosmicDiscs.canTurn(level.getServer(), stack, by)) {
                boom(level, disc.position());
                disc.discard();
                me.gv0id.arbalests.entity.projectile.CosmicDiscs.arrive(by, me.gv0id.arbalests.entity.projectile.CosmicDiscs.makeRevengeful(stack));
            } else if (disc.isRevengeful() && disc.getOwner() instanceof ServerPlayer holder && holder.isAlive()) {
                boom(level, disc.position());
                disc.discard();
                me.gv0id.arbalests.entity.projectile.CosmicDiscs.arrive(holder, stack.copy());
            }
        }
        // Pearls go to the End's obsidian platform once the dragon has been killed, if their thrower has been to the
        // End; otherwise they are lost
        ServerLevel pearlEnd = level.dimension() == Level.END ? level : end;
        var fight = pearlEnd == null ? null : pearlEnd.getDragonFight();
        boolean platform = fight != null && fight.hasPreviouslyKilledDragon();
        Vec3 pearlsTo = Vec3.atBottomCenterOf(ServerLevel.END_SPAWN_POINT).add(0.0, 1.5, 0.0);
        for (Entity pearl : level.getEntities((Entity) null, new AABB(pos, pos).inflate(PEARL_RANGE),
                e -> e.isAlive() && e.position().distanceTo(pos) <= PEARL_RANGE && isPearl(e))) {
            // (and only for someone who has been to the End before)
            if (pearlLevel != null && pearlTarget != null) {
                pearl.setDeltaMovement(Vec3.ZERO);
                teleport(pearl, pearlLevel, pearlTarget);
            } else if (platform && pearl instanceof ThrownEnderpearl thrown && thrown.getOwner() instanceof ServerPlayer thrower && visitedEnd(thrower)) {
                pearl.setDeltaMovement(Vec3.ZERO);
                teleport(pearl, pearlEnd, pearlsTo);
            } else {
                pearl.discard();
            }
        }
    }

    /// Whether the player has been to the End (vanilla's "The End?" advancement).
    private static boolean visitedEnd(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        if (server == null) return false;
        var advancement = server.getAdvancements().get(net.minecraft.resources.ResourceLocation.withDefaultNamespace("end/root"));
        return advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone();
    }

    private static boolean isPearl(Entity entity) {
        return entity instanceof ThrownEnderpearl;
    }

    /// A small cosmic explosion that breaks and hurts nothing: a flash, the End's flash sound and a glitch. Seen
    /// from anywhere in its dimension.
    public static void boom(ServerLevel level, Vec3 pos) {
        me.gv0id.arbalests.util.TimeDilation.effect(level, pos);
        send(level, ModParticles.COSMIC_PORTAL_BOOM, pos, -1.0);
        level.playSound(null, pos.x, pos.y, pos.z, ModSounds.COPPER_DISC_COSMIC_BOOM, SoundSource.NEUTRAL, 1.2F,
                0.9F + level.getRandom().nextFloat() * 0.3F);
        level.playSound(null, pos.x, pos.y, pos.z, ModSounds.COSMIC_PORTAL_GLITCH, SoundSource.NEUTRAL, 1.0F,
                0.8F + level.getRandom().nextFloat() * 0.4F);
    }

    /// The End, if the explosion isn't in it already and it has been generated.
    public static @Nullable ServerLevel end(ServerLevel from) {
        if (from.dimension() == Level.END) return null;
        MinecraftServer server = from.getServer();
        if (!endGenerated(server)) return null;
        return server.getLevel(Level.END);
    }

    /// Where pos is in the End: the same x and z from the overworld (or any other), eight times them from the Nether.
    public static @Nullable Vec3 endPos(ServerLevel from, Vec3 pos) {
        if (from.dimension() == Level.END) return null;
        double scale = from.dimension() == Level.NETHER ? 8.0 : 1.0;
        return new Vec3(pos.x * scale, pos.y, pos.z * scale);
    }

    /// Whether anyone has been to (generated) the End yet: whether it has any saved region.
    public static boolean endGenerated(MinecraftServer server) {
        if (endSeen) return true;
        try {
            java.nio.file.Path root = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT);
            java.nio.file.Path region = net.minecraft.world.level.dimension.DimensionType.getStorageFolder(Level.END, root).resolve("region");
            if (java.nio.file.Files.isDirectory(region)) {
                try (java.util.stream.Stream<java.nio.file.Path> files = java.nio.file.Files.list(region)) {
                    endSeen = files.anyMatch(p -> p.toString().endsWith(".mca"));
                }
            }
        } catch (Exception ignored) {
        }
        // (loaded right now counts too: it may not have been saved yet)
        if (!endSeen) {
            ServerLevel end = server.getLevel(Level.END);
            endSeen = end != null && !end.players().isEmpty();
        }
        return endSeen;
    }

    /// Moves an entity to another dimension (or within one), keeping its motion.
    public static @Nullable Entity teleport(Entity entity, ServerLevel to, Vec3 pos) {
        //? if >=1.21.2 {
        return entity.teleport(new net.minecraft.world.level.portal.TeleportTransition(to, pos, entity.getDeltaMovement(),
                entity.getYRot(), entity.getXRot(), net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING));
        //?} else {
        /*return entity.changeDimension(new net.minecraft.world.level.portal.DimensionTransition(to, pos, entity.getDeltaMovement(),
                entity.getYRot(), entity.getXRot(), net.minecraft.world.level.portal.DimensionTransition.DO_NOTHING));
        *///?}
    }

    /// Sends a particle to every player in the level further than beyond, however far.
    public static void send(ServerLevel level, ParticleOptions particle, Vec3 pos, double beyond) {
        //? if >=1.21.4 {
        net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket packet = new net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket(
                particle, true, true, pos.x, pos.y, pos.z, 0.0F, 0.0F, 0.0F, 0.0F, 0);
        //?} else {
        /*net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket packet = new net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket(
                particle, true, pos.x, pos.y, pos.z, 0.0F, 0.0F, 0.0F, 0.0F, 0);
        *///?}
        for (ServerPlayer player : level.players()) {
            if (player.position().distanceTo(pos) > beyond) player.connection.send(packet);
        }
    }
}
