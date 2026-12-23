package me.gv0id.arbalests.util;

import java.util.ArrayList;
import java.util.List;
import me.gv0id.arbalests.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces;
import net.minecraft.world.phys.Vec3;

/// A claimed Cosmic Disc's explosion, echoing out of the overworld's end portals.
public final class PortalEcho {
    /// How long after the explosion (ticks), and how far it is heard from an opened portal and one that isn't (blocks).
    public static final int AFTER = 20;
    public static final int OPENED_HEARD = 400;
    public static final int UNOPENED_HEARD = 200;
    /// How far from where a stronghold starts its portal may be (blocks).
    private static final int STRONGHOLD_REACH = 160;
    /// Portal blocks and frames no further apart than this are one portal's (blocks).
    private static final double APART = 8.0;

    private static final class Portal {
        private final BlockPos first;
        private Vec3 sum = Vec3.ZERO;
        private int count;
        private boolean opened;

        private Portal(BlockPos first) {
            this.first = first;
        }

        private Vec3 middle() {
            return this.sum.scale(1.0 / this.count);
        }
    }

    private PortalEcho() {
    }

    public static void play(MinecraftServer server) {
        ServerLevel level = server.overworld();
        List<ServerPlayer> players = level.players();
        if (players.isEmpty()) return;
        List<Portal> portals = new ArrayList<>();
        loaded(level, players, portals);
        strongholds(level, players, portals);
        for (Portal portal : portals) {
            Vec3 at = portal.middle();
            level.playSound(null, at.x, at.y, at.z, portal.opened ? ModSounds.COSMIC_PORTAL_ECHO_OPENED : ModSounds.COSMIC_PORTAL_ECHO,
                    SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
    }

    /// All those in the chunks loaded round the players, whoever built them.
    private static void loaded(ServerLevel level, List<ServerPlayer> players, List<Portal> portals) {
        java.util.Set<ChunkAccess> looked = new java.util.HashSet<>();
        int reach = (OPENED_HEARD >> 4) + 1;
        for (ServerPlayer player : players) {
            int x = player.getBlockX() >> 4, z = player.getBlockZ() >> 4;
            for (int dx = -reach; dx <= reach; dx++) for (int dz = -reach; dz <= reach; dz++) {
                ChunkAccess chunk = level.getChunkSource().getChunkNow(x + dx, z + dz);
                if (chunk != null && looked.add(chunk)) look(chunk, portals);
            }
        }
    }

    /// Those in strongholds where nothing is loaded: by where the strongholds are, read as they were saved (nothing is
    /// made there that wasn't yet).
    private static void strongholds(ServerLevel level, List<ServerPlayer> players, List<Portal> portals) {
        if (!(level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).getOrThrow(BuiltinStructureSets.STRONGHOLDS).value().placement()
                instanceof ConcentricRingsStructurePlacement rings)) return;
        List<ChunkPos> starts = level.getChunkSource().getGeneratorState().getRingPositionsFor(rings);
        if (starts == null) return;
        for (ChunkPos start : starts) {
            if (!near(players, start.getMiddleBlockX(), start.getMiddleBlockZ(), OPENED_HEARD + STRONGHOLD_REACH)) continue;
            ChunkAccess chunk = level.getChunk(start.getMinBlockX() >> 4, start.getMinBlockZ() >> 4, ChunkStatus.STRUCTURE_STARTS);
            for (StructureStart stronghold : chunk.getAllStarts().values()) for (StructurePiece piece : stronghold.getPieces()) {
                if (piece instanceof StrongholdPieces.PortalRoom) room(level, players, piece.getBoundingBox(), portals);
            }
        }
    }

    private static void room(ServerLevel level, List<ServerPlayer> players, BoundingBox room, List<Portal> portals) {
        BlockPos middle = room.getCenter();
        if (!near(players, middle.getX(), middle.getZ(), OPENED_HEARD)) return;
        boolean made = true;
        for (int x = room.minX() >> 4; x <= room.maxX() >> 4; x++) for (int z = room.minZ() >> 4; z <= room.maxZ() >> 4; z++) {
            // (looked at already)
            if (level.getChunkSource().getChunkNow(x, z) != null) continue;
            ChunkAccess chunk = level.getChunk(x, z, ChunkStatus.EMPTY);
            look(chunk, portals);
            made &= chunk.getPersistedStatus().isOrAfter(ChunkStatus.FEATURES);
        }
        // Not made yet: it will be there
        if (!made && portals.stream().noneMatch(portal -> room.isInside(portal.first))) add(portals, middle, false);
    }

    private static boolean near(List<ServerPlayer> players, int x, int z, int reach) {
        for (ServerPlayer player : players) {
            double dx = player.getX() - x, dz = player.getZ() - z;
            if (dx * dx + dz * dz <= (double) reach * reach) return true;
        }
        return false;
    }

    private static boolean isPart(BlockState state) {
        return state.is(Blocks.END_PORTAL) || state.is(Blocks.END_PORTAL_FRAME);
    }

    private static void look(ChunkAccess chunk, List<Portal> portals) {
        LevelChunkSection[] sections = chunk.getSections();
        for (int k = 0; k < sections.length; k++) {
            if (sections[k].hasOnlyAir() || !sections[k].maybeHas(PortalEcho::isPart)) continue;
            int bottom = chunk.getSectionYFromSectionIndex(k) << 4;
            for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                BlockState state = sections[k].getBlockState(x, y, z);
                if (isPart(state)) add(portals, new BlockPos(chunk.getPos().getMinBlockX() + x, bottom + y, chunk.getPos().getMinBlockZ() + z), state.is(Blocks.END_PORTAL));
            }
        }
    }

    private static void add(List<Portal> portals, BlockPos at, boolean opened) {
        Portal of = null;
        for (Portal portal : portals) if (portal.first.distSqr(at) <= APART * APART) of = portal;
        if (of == null) portals.add(of = new Portal(at));
        of.sum = of.sum.add(Vec3.atCenterOf(at));
        of.count++;
        of.opened |= opened;
    }
}
