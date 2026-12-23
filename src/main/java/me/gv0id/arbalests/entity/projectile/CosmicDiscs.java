package me.gv0id.arbalests.entity.projectile;

import com.mojang.serialization.Codec;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import me.gv0id.arbalests.components.ModDataComponentTypes;
import me.gv0id.arbalests.components.type.CosmicOwner;
import me.gv0id.arbalests.util.CosmicPortal;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/// Cosmic Discs: copper discs bound for good to the player who made one (by blowing up an end crystal with a cosmic
/// disc). Wherever one can't be (its owner is offline, it fell into the void, someone else has it), it goes through
/// a cosmic portal and waits here until it can come back to its owner.
public final class CosmicDiscs {
    private static final String FILE = "arbalests_cosmic_discs.dat";
    /// Discs waiting for their owner, by owner, for the server they belong to.
    private static final Map<UUID, List<ItemStack>> WAITING = new HashMap<>();
    /// Each player's claimed Cosmic Disc (the one they last picked up): the only one of theirs that works.
    private static final Map<UUID, UUID> CLAIMED = new HashMap<>();
    /// Cosmic Discs (entity ids) that went home when their chunk unloaded: the copy saved there is dropped on load.
    private static final java.util.Set<UUID> GONE = new java.util.HashSet<>();
    /// Where each Cosmic Disc is, by disc id, for its Cosmic Compass: its entity (as last seen), the player carrying
    /// it, or the spot it is bound for.
    private static final Map<UUID, Track> TRACKS = new java.util.concurrent.ConcurrentHashMap<>();
    private static boolean tracksDirty;

    private record Track(@Nullable UUID entity, @Nullable UUID holder, net.minecraft.core.GlobalPos pos, ItemStack stack) {
    }

    /// New Cosmic Discs bound for a spot in the End nobody has been to yet: placed (with their island) once someone
    /// gets there and it has generated, so making one never generates the End on the spot.
    private static final List<Pending> PENDING = java.util.Collections.synchronizedList(new ArrayList<>());

    private record Pending(net.minecraft.core.BlockPos pos, ItemStack stack) {
    }
    private static @Nullable MinecraftServer loadedFor;

    private CosmicDiscs() {
    }

    public static boolean is(ItemStack stack) {
        return stack.has(ModDataComponentTypes.COSMIC_OWNER);
    }

    public static @Nullable UUID owner(ItemStack stack) {
        CosmicOwner owner = stack.get(ModDataComponentTypes.COSMIC_OWNER);
        return owner == null ? null : owner.owner();
    }

    public static boolean ownedBy(ItemStack stack, Player player) {
        UUID owner = owner(stack);
        return owner != null && owner.equals(player.getUUID());
    }

    /// The disc made Cosmic, for good, bound to its maker.
    public static ItemStack make(ItemStack stack, Player maker) {
        ItemStack cosmic = stack.copyWithCount(1);
        // (the music disc it carried is gone: a Cosmic Disc has only the End's sounds)
        cosmic.set(DataComponents.CHARGED_PROJECTILES, net.minecraft.world.item.component.ChargedProjectiles.EMPTY);
        cosmic.set(ModDataComponentTypes.COSMIC_OWNER, new CosmicOwner(maker.getUUID(), maker.getName().getString(), UUID.randomUUID()));
        cosmic.set(DataComponents.ITEM_NAME, Component.translatable("item.arbalests.cosmic_disc"));
        cosmic.set(DataComponents.RARITY, Rarity.EPIC);
        return cosmic;
    }

    /// A Cosmic or Revengeful Disc.
    public static boolean isBound(ItemStack stack) {
        return is(stack) || isRevengeful(stack);
    }

    public static @Nullable UUID discId(ItemStack stack) {
        CosmicOwner owner = stack.get(ModDataComponentTypes.COSMIC_OWNER);
        return owner == null ? null : owner.disc();
    }

    /// A Cosmic Disc entity is gone for good (picked up, claimed, broken, sent through a portal): it is no longer where
    /// its track says, so the compass mustn't bring it back from there.
    public static void removed(MusicDiscEntity disc) {
        UUID id = discId(disc.getStack());
        if (id == null || !(disc.level() instanceof ServerLevel level)) return;
        load(level.getServer());
        Track track = TRACKS.get(id);
        if (track != null && disc.getUUID().equals(track.entity())) {
            TRACKS.remove(id);
            tracksDirty = true;
        }
    }

    /// A Cosmic Disc entity reports where it is (every half second).
    public static void track(MusicDiscEntity disc) {
        UUID id = discId(disc.getStack());
        if (id == null || !(disc.level() instanceof ServerLevel level)) return;
        load(level.getServer());
        Track old = TRACKS.get(id);
        net.minecraft.core.GlobalPos pos = net.minecraft.core.GlobalPos.of(level.dimension(), disc.blockPosition());
        TRACKS.put(id, new Track(disc.getUUID(), null, pos, disc.getStack().copy()));
        if (old == null || !disc.getUUID().equals(old.entity()) || !old.pos().dimension().equals(pos.dimension())
                || old.pos().pos().getX() >> 4 != pos.pos().getX() >> 4 || old.pos().pos().getZ() >> 4 != pos.pos().getZ() >> 4) {
            tracksDirty = true;
        }
    }

    /// Each second for each player: their carried Cosmic Discs are where they are, and their Cosmic Compasses point
    /// to their discs.
    private static void tickCompasses(ServerPlayer player) {
        net.minecraft.world.entity.player.Inventory inventory = player.getInventory();
        net.minecraft.core.GlobalPos here = net.minecraft.core.GlobalPos.of(player.level().dimension(), player.blockPosition());
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            UUID id = is(stack) ? discId(stack) : null;
            if (id != null) TRACKS.put(id, new Track(null, player.getUUID(), here, stack.copy()));
        }
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            UUID id = stack.get(ModDataComponentTypes.COSMIC_COMPASS);
            if (id == null) continue;
            Track track = TRACKS.get(id);
            net.minecraft.core.GlobalPos target = track == null ? null : track.pos();
            if (track != null && track.holder() != null) {
                ServerPlayer holder = player.level().getServer().getPlayerList().getPlayer(track.holder());
                target = holder == null ? null : net.minecraft.core.GlobalPos.of(holder.level().dimension(), holder.blockPosition());
            }
            net.minecraft.world.item.component.LodestoneTracker now = stack.get(DataComponents.LODESTONE_TRACKER);
            java.util.Optional<net.minecraft.core.GlobalPos> want = java.util.Optional.ofNullable(target);
            if (now == null || !now.target().equals(want)) {
                stack.set(DataComponents.LODESTONE_TRACKER, new net.minecraft.world.item.component.LodestoneTracker(want, false));
            }
        }
    }

    /// Using a Cosmic Compass calls its Cosmic Disc back to the player (its owner): loaded in their dimension it flies
    /// back to them; from anywhere else it comes through a cosmic portal. Returns whether it came.
    public static boolean summon(ServerPlayer user, ItemStack compass) {
        UUID id = compass.get(ModDataComponentTypes.COSMIC_COMPASS);
        MinecraftServer server = user.level().getServer();
        if (id == null || server == null) return false;
        load(server);
        // Waiting for its owner: it comes now
        List<ItemStack> waiting = WAITING.get(user.getUUID());
        if (waiting != null) {
            for (java.util.Iterator<ItemStack> it = waiting.iterator(); it.hasNext(); ) {
                ItemStack stack = it.next();
                if (!id.equals(discId(stack))) continue;
                it.remove();
                save(server);
                arrive(user, stack);
                return true;
            }
        }
        Track track = TRACKS.get(id);
        if (track == null || track.holder() != null || !ownedBy(track.stack(), user)) return false;
        ItemStack stack = track.stack().copy();
        if (track.entity() != null) {
            ServerLevel level = server.getLevel(track.pos().dimension());
            net.minecraft.world.entity.Entity entity = level == null ? null : level.getEntity(track.entity());
            // Loaded where its owner is, and theirs (claimed): it just turns and flies back to them
            if (entity instanceof MusicDiscEntity disc && disc.isAlive() && level == user.level() && !disc.isInert()) {
                disc.recall(user);
                return true;
            }
            // Anywhere else (another dimension, inactive): through a portal
            if (entity instanceof MusicDiscEntity disc && disc.isAlive()) {
                CosmicPortal.boom(level, disc.position());
                stack = disc.getStack().copy();
                disc.discard();
            } else {
                // Out where nothing is loaded: the copy saved there vanishes when it loads
                GONE.add(track.entity());
            }
        } else {
            PENDING.removeIf(pending -> id.equals(discId(pending.stack())));
        }
        TRACKS.remove(id);
        save(server);
        arrive(user, stack);
        return true;
    }

    /// What a Cosmic Compass's use tells its disc: GO after what its owner points at (with nothing there, come back
    /// flying); TELEPORT before them, hanging there; TAKE into their inventory.
    public enum Command { GO, TELEPORT, TAKE }

    /// When each player last sneak-used a Cosmic Compass (game time): twice in quick succession takes the disc.
    private static final Map<UUID, Long> LAST_SNEAK_USE = new HashMap<>();
    private static final long DOUBLE_USE_TICKS = 10;

    /// A Cosmic Compass used: by sneaking, teleports its disc before the player (twice quickly: into their inventory);
    /// otherwise sends it after what they point at. Returns whether anything happened.
    public static boolean useCompass(ServerPlayer user, ItemStack compass) {
        if (!user.isShiftKeyDown()) return command(user, compass, Command.GO);
        long now = user.level().getGameTime();
        Long last = LAST_SNEAK_USE.put(user.getUUID(), now);
        boolean twice = last != null && now - last <= DOUBLE_USE_TICKS;
        if (twice) LAST_SNEAK_USE.remove(user.getUUID());
        return command(user, compass, twice ? Command.TAKE : Command.TELEPORT);
    }

    /// How far the compass looks for what its owner points at (blocks), and how far before them a teleported disc
    /// hangs.
    private static final double POINT_RANGE = 128.0;
    private static final double HOVER_AHEAD = 2.5;

    public static boolean command(ServerPlayer user, ItemStack compass, Command command) {
        UUID id = compass.get(ModDataComponentTypes.COSMIC_COMPASS);
        MinecraftServer server = user.level().getServer();
        if (id == null || server == null) return false;
        load(server);
        ServerLevel here = (ServerLevel) user.level();
        // Find it: flying (or lying) about where they are, or anywhere else (taken out of there)
        MusicDiscEntity disc = null;
        ItemStack stack = null;
        List<ItemStack> waiting = WAITING.get(user.getUUID());
        if (waiting != null) {
            for (java.util.Iterator<ItemStack> it = waiting.iterator(); it.hasNext(); ) {
                ItemStack one = it.next();
                if (!id.equals(discId(one))) continue;
                it.remove();
                stack = one;
                break;
            }
        }
        if (stack == null) {
            Track track = TRACKS.get(id);
            if (track == null || track.holder() != null || !ownedBy(track.stack(), user)) return false;
            // (one not claimed yet, waiting where it was made or still to be put there, isn't the compass's to move: it
            // has to be claimed by hand first)
            if (!claimed(server, track.stack())) return false;
            if (track.entity() != null) {
                ServerLevel level = server.getLevel(track.pos().dimension());
                net.minecraft.world.entity.Entity entity = level == null ? null : level.getEntity(track.entity());
                if (entity instanceof MusicDiscEntity found && found.isAlive()) {
                    if (found.isInert()) return false;
                    if (level == here) {
                        disc = found;
                    } else {
                        CosmicPortal.boom(level, found.position());
                        stack = found.getStack().copy();
                        found.discard();
                    }
                } else if (level == null || level.areEntitiesLoaded(
                        //? if >=26.1 {
                        /*net.minecraft.world.level.ChunkPos.pack(track.pos().pos())
                        *///?} else {
                        net.minecraft.world.level.ChunkPos.asLong(track.pos().pos())
                        //?}
                )) {
                    // Not there, though where it was is loaded: something took it (picked up just now, say): it isn't
                    // the compass's to bring back (that would make a second one)
                    TRACKS.remove(id);
                    save(server);
                    return false;
                } else {
                    // Out where nothing is loaded: the copy saved there vanishes when it loads
                    GONE.add(track.entity());
                    stack = track.stack().copy();
                }
            } else {
                PENDING.removeIf(pending -> id.equals(discId(pending.stack())));
                stack = track.stack().copy();
            }
        }
        if (disc == null) TRACKS.remove(id);
        save(server);
        Vec3 eye = user.getEyePosition();
        Vec3 look = user.getLookAngle();
        switch (command) {
            case TAKE -> {
                if (disc != null) {
                    CosmicPortal.boom(here, disc.position());
                    stack = disc.getStack().copy();
                    disc.discard();
                    TRACKS.remove(id);
                }
                boolean room = user.getInventory().getFreeSlot() >= 0;
                if (room && user.getInventory().add(stack)) {
                    CosmicPortal.boom(here, eye.add(look.scale(HOVER_AHEAD)));
                } else {
                    arrive(user, stack);
                }
            }
            case TELEPORT -> {
                Vec3 at = hoverSpot(user);
                if (disc != null) {
                    CosmicPortal.boom(here, disc.position());
                } else {
                    disc = new MusicDiscEntity(here, user, stack, 0, true, true);
                    here.addFreshEntity(disc);
                }
                disc.hoverAt(user, at);
                CosmicPortal.boom(here, at);
            }
            case GO -> {
                Vec3 end = eye.add(look.scale(POINT_RANGE));
                net.minecraft.world.phys.BlockHitResult block = here.clip(new net.minecraft.world.level.ClipContext(eye, end,
                        net.minecraft.world.level.ClipContext.Block.OUTLINE, net.minecraft.world.level.ClipContext.Fluid.NONE, user));
                Vec3 reach = block.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? end : block.getLocation();
                net.minecraft.world.entity.Entity target = null;
                double best = reach.distanceToSqr(eye);
                for (net.minecraft.world.entity.Entity entity : here.getEntities(user, user.getBoundingBox().expandTowards(look.scale(POINT_RANGE)).inflate(1.0))) {
                    if (!(entity instanceof net.minecraft.world.entity.LivingEntity) || !entity.isAlive() || entity.isSpectator()) continue;
                    var hit = entity.getBoundingBox().inflate(0.3).clip(eye, reach);
                    if (hit.isPresent() && hit.get().distanceToSqr(eye) < best) {
                        best = hit.get().distanceToSqr(eye);
                        target = entity;
                    }
                }
                if (target == null && block.getType() == net.minecraft.world.phys.HitResult.Type.MISS) {
                    // Pointing at nothing: it comes back (flying, or through a portal from afar)
                    if (disc != null) disc.recall(user);
                    else arrive(user, stack);
                    return true;
                }
                if (disc == null) {
                    // From afar: out of a portal by them first
                    Vec3 at = arrivalSpot(user);
                    CosmicPortal.boom(here, at);
                    disc = new MusicDiscEntity(here, user, stack, 0, true, true);
                    disc.setPos(at.x, at.y, at.z);
                    here.addFreshEntity(disc);
                }
                disc.sendTo(user, target, reach.subtract(look.scale(0.5)));
            }
        }
        return true;
    }

    /// Where a Cosmic Compass points: the spot its tracker holds, for a recovery compass that has one.
    public static @Nullable net.minecraft.core.GlobalPos cosmicCompassTarget(ItemStack stack) {
        if (!stack.is(net.minecraft.world.item.Items.RECOVERY_COMPASS)) return null;
        net.minecraft.world.item.component.LodestoneTracker tracker = stack.get(DataComponents.LODESTONE_TRACKER);
        return tracker == null ? null : tracker.target().orElse(null);
    }

    public static void markGone(MinecraftServer server, UUID entity) {
        load(server);
        if (GONE.add(entity)) save(server);
    }

    /// Whether this disc entity went home when unloaded (forgotten once asked: it is about to vanish).
    public static boolean wasGone(MinecraftServer server, UUID entity) {
        load(server);
        if (GONE.isEmpty() || !GONE.remove(entity)) return false;
        save(server);
        return true;
    }

    /// Whether the player carries a Cosmic Disc of their own.
    public static boolean carriesOwn(Player player) {
        net.minecraft.world.entity.player.Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (is(stack) && ownedBy(stack, player)) return true;
        }
        return false;
    }

    /// The inventory slot of a recovery compass the player carries, or -1.
    public static int recoveryCompass(Player player) {
        net.minecraft.world.entity.player.Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).is(net.minecraft.world.item.Items.RECOVERY_COMPASS)) return i;
        }
        return -1;
    }

    /// The recovery compass becomes a Cosmic Compass: it points to where the Cosmic Disc was made, in the End, and
    /// spins anywhere else.
    /// Turns a recovery compass into a Cosmic Compass tied to the disc (made in place: one compass).
    public static void makeCompass(ItemStack compass, ItemStack disc) {
        compass.set(DataComponents.ITEM_NAME, Component.translatable("item.arbalests.cosmic_compass"));
        compass.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        compass.set(DataComponents.RARITY, Rarity.EPIC);
        UUID id = discId(disc);
        if (id != null) compass.set(ModDataComponentTypes.COSMIC_COMPASS, id);
    }

    /// Whether this is a recovery compass that a Cosmic Disc can be tied to (not one tied already).
    public static boolean compassFor(ItemStack compass) {
        return compass.is(net.minecraft.world.item.Items.RECOVERY_COMPASS) && !compass.has(ModDataComponentTypes.COSMIC_COMPASS);
    }

    public static void bindCompass(Player player, int slot, net.minecraft.core.BlockPos at, ItemStack disc) {
        net.minecraft.world.entity.player.Inventory inventory = player.getInventory();
        // (still a recovery compass: the client points it at the tracker's spot, see RecoveryCompassMixin)
        ItemStack compass = new ItemStack(net.minecraft.world.item.Items.RECOVERY_COMPASS);
        compass.set(DataComponents.LODESTONE_TRACKER, new net.minecraft.world.item.component.LodestoneTracker(
                java.util.Optional.of(net.minecraft.core.GlobalPos.of(net.minecraft.world.level.Level.END, at)), false));
        compass.set(DataComponents.ITEM_NAME, Component.translatable("item.arbalests.cosmic_compass"));
        UUID id = discId(disc);
        if (id != null) compass.set(ModDataComponentTypes.COSMIC_COMPASS, id);
        compass.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        compass.set(DataComponents.RARITY, Rarity.EPIC);
        ItemStack old = inventory.getItem(slot);
        if (old.getCount() <= 1) {
            inventory.setItem(slot, compass);
        } else {
            old.shrink(1);
            if (!inventory.add(compass)) {
                player.level().addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), compass));
            }
        }
    }

    /// Puts a new Cosmic Disc down at spot: on a small End island raised there, or, on or by a structure, on whatever
    /// is under it (falling if that is nothing). Runs as the chunk is populated, or on a loaded world.
    private static void place(net.minecraft.world.level.WorldGenLevel level, net.minecraft.core.BlockPos spot, ItemStack stack) {
        int cx = spot.getX() >> 4, cz = spot.getZ() >> 4;
        boolean nearStructure = false;
        for (int dx = -1; dx <= 1 && !nearStructure; dx++) {
            for (int dz = -1; dz <= 1 && !nearStructure; dz++) {
                try {
                    if (level.getChunk(cx + dx, cz + dz).getAllReferences().values().stream().anyMatch(refs -> !refs.isEmpty())) nearStructure = true;
                } catch (RuntimeException outsideRegion) {
                    // (only the chunks round it are reachable while populating)
                }
            }
        }
        Vec3 at;
        int ground = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, spot.getX(), spot.getZ());
        if (nearStructure || ground > level.getMinY() + 1) {
            // On or by a structure, or on land (one of the big islands): on whatever is there
            at = new Vec3(spot.getX() + 0.5, (nearStructure ? Math.max(ground, spot.getY()) : ground) + 0.25, spot.getZ() + 0.5);
        } else {
            island(level, spot);
            at = new Vec3(spot.getX() + 0.5, spot.getY() + 1.25, spot.getZ() + 0.5);
        }
        MusicDiscEntity disc = new MusicDiscEntity(level.getLevel(), at.x, at.y, at.z, stack);
        disc.becomeInert();
        level.addFreshEntity(disc);
    }

    /// Somewhere on one of the End's big outer islands near spot (out past the void round the main island if it is in
    /// it): found from the End's terrain as it will generate, nothing generated for it. Spot itself if none is found.
    public static net.minecraft.core.BlockPos onBigIsland(ServerLevel end, net.minecraft.core.BlockPos spot) {
        double x = spot.getX(), z = spot.getZ();
        double out = Math.sqrt(x * x + z * z);
        if (out < OUTER_ISLANDS) {
            // In the void round the main island: on out the same way, past its edge
            double angle = out < 1.0 ? end.getRandom().nextDouble() * Math.PI * 2.0 : Math.atan2(z, x);
            double to = OUTER_ISLANDS + end.getRandom().nextDouble() * 200.0;
            x = Math.cos(angle) * to;
            z = Math.sin(angle) * to;
        }
        net.minecraft.world.level.chunk.ChunkGenerator generator = end.getChunkSource().getGenerator();
        net.minecraft.world.level.levelgen.RandomState random = end.getChunkSource().randomState();
        // Out in rings round it, the nearest first: a spot with land under it and all round it (inside an island)
        for (int ring = 0; ring <= SEARCH_RINGS; ring++) {
            int around = ring == 0 ? 1 : (int) Math.ceil(2.0 * Math.PI * ring);
            double offset = end.getRandom().nextDouble();
            for (int k = 0; k < around; k++) {
                double angle = (k + offset) * 2.0 * Math.PI / around;
                int px = (int) Math.floor(x + Math.cos(angle) * ring * SEARCH_STEP), pz = (int) Math.floor(z + Math.sin(angle) * ring * SEARCH_STEP);
                int top = landAt(generator, random, end, px, pz);
                if (top < 0) continue;
                if (landAt(generator, random, end, px + INSIDE, pz) < 0 || landAt(generator, random, end, px - INSIDE, pz) < 0
                        || landAt(generator, random, end, px, pz + INSIDE) < 0 || landAt(generator, random, end, px, pz - INSIDE) < 0) continue;
                return new net.minecraft.core.BlockPos(px, top, pz);
            }
        }
        return new net.minecraft.core.BlockPos((int) Math.floor(x), spot.getY(), (int) Math.floor(z));
    }

    /// The top of the End's ground at x, z as it will generate, or -1 if there is none (or too little).
    private static int landAt(net.minecraft.world.level.chunk.ChunkGenerator generator, net.minecraft.world.level.levelgen.RandomState random,
                              ServerLevel end, int x, int z) {
        int top = generator.getFirstOccupiedHeight(x, z, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, end, random);
        return top > LAND_ABOVE ? top : -1;
    }

    /// Where the End's outer islands begin (blocks out); how the search for one goes out (rings, blocks between them);
    /// how far land must reach round a spot (blocks: inside an island, not on its edge); how high land must be.
    private static final double OUTER_ISLANDS = 1100.0;
    private static final int SEARCH_RINGS = 24;
    private static final int SEARCH_STEP = 24;
    private static final int INSIDE = 12;
    private static final int LAND_ABOVE = 30;

    /// A small End island, its flat top at top, narrowing downward (like the End's own small islands).
    private static void island(net.minecraft.world.level.WorldGenLevel end, net.minecraft.core.BlockPos top) {
        net.minecraft.util.RandomSource random = end.getRandom();
        net.minecraft.world.level.block.state.BlockState stone = net.minecraft.world.level.block.Blocks.END_STONE.defaultBlockState();
        float radius = 4.0F + random.nextInt(3);
        for (int y = 0; radius > 0.5F; y--) {
            int reach = (int) Math.ceil(radius);
            for (int x = -reach; x <= reach; x++) {
                for (int z = -reach; z <= reach; z++) {
                    if (x * x + z * z > (radius + 1.0F) * (radius + 1.0F)) continue;
                    net.minecraft.core.BlockPos at = top.offset(x, y, z);
                    if (end.getBlockState(at).isAir()) end.setBlock(at, stone, 2);
                }
            }
            radius -= 1.0F + random.nextFloat() * 0.5F;
        }
    }

    public static boolean isRevengeful(ItemStack stack) {
        return stack.has(ModDataComponentTypes.REVENGEFUL);
    }

    /// Who a Revengeful Disc turns on: the maker it was taken from.
    public static @Nullable UUID previousOwner(ItemStack stack) {
        me.gv0id.arbalests.components.type.RevengefulDisc revengeful = stack.get(ModDataComponentTypes.REVENGEFUL);
        return revengeful == null ? null : revengeful.previousOwner();
    }

    /// An inactive Cosmic Disc whose owner has claimed another, caught in a cosmic explosion someone else set off,
    /// wakes as a Revengeful Disc: theirs now, turned on its maker.
    public static boolean canTurn(MinecraftServer server, ItemStack stack, Player by) {
        CosmicOwner owner = stack.get(ModDataComponentTypes.COSMIC_OWNER);
        if (owner == null || owner.owner().equals(by.getUUID())) return false;
        load(server);
        UUID claimed = CLAIMED.get(owner.owner());
        return claimed != null && !claimed.equals(owner.disc());
    }

    public static ItemStack makeRevengeful(ItemStack stack) {
        CosmicOwner owner = stack.get(ModDataComponentTypes.COSMIC_OWNER);
        ItemStack revengeful = stack.copyWithCount(1);
        revengeful.remove(ModDataComponentTypes.COSMIC_OWNER);
        if (owner != null) revengeful.set(ModDataComponentTypes.REVENGEFUL, new me.gv0id.arbalests.components.type.RevengefulDisc(owner.owner(), owner.name()));
        revengeful.set(DataComponents.ITEM_NAME, Component.translatable("item.arbalests.revengeful_disc"));
        revengeful.set(DataComponents.RARITY, Rarity.EPIC);
        return revengeful;
    }

    /// Whether the player has a claimed Cosmic Disc (then they can't make another).
    public static boolean hasClaimed(MinecraftServer server, Player player) {
        load(server);
        return CLAIMED.containsKey(player.getUUID());
    }

    /// Whether this is its owner's claimed disc (any other of theirs lies inactive).
    public static boolean claimed(MinecraftServer server, ItemStack stack) {
        CosmicOwner owner = stack.get(ModDataComponentTypes.COSMIC_OWNER);
        if (owner == null) return false;
        load(server);
        return owner.disc().equals(CLAIMED.get(owner.owner()));
    }

    /// Its owner picked it up: it is their claimed disc now, and any other of theirs goes inactive.
    public static void claim(MinecraftServer server, ItemStack stack) {
        CosmicOwner owner = stack.get(ModDataComponentTypes.COSMIC_OWNER);
        if (owner == null) return;
        load(server);
        if (owner.disc().equals(CLAIMED.get(owner.owner()))) return;
        CLAIMED.put(owner.owner(), owner.disc());
        save(server);
    }

    public static @Nullable ServerPlayer onlineOwner(MinecraftServer server, ItemStack stack) {
        UUID owner = owner(stack);
        return owner == null ? null : server.getPlayerList().getPlayer(owner);
    }

    /// Where its owner can take it: alive, not a spectator, and not falling into the void.
    public static boolean safe(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && player.getY() > player.level().getMinY() + 1.0
                && (player.onGround() || player.isInWater() || player.getAbilities().flying || player.getDeltaMovement().y > -0.5);
    }

    /// Sends a disc away from where it is through a cosmic portal: to its owner, if they are online and safe, else
    /// to wait for them.
    public static void portalAway(ServerLevel from, Vec3 pos, ItemStack stack) {
        CosmicPortal.boom(from, pos);
        ServerPlayer owner = onlineOwner(from.getServer(), stack);
        if (owner != null && safe(owner)) arrive(owner, stack);
        else waitFor(from.getServer(), stack);
    }

    /// Brought back before its owner (online, safe) through a portal to hang still there, not picked up (see
    /// MusicDiscEntity#hoverAt); with them away, it waits for them as through any portal.
    public static void hoverBack(ServerLevel from, Vec3 pos, ItemStack stack) {
        CosmicPortal.boom(from, pos);
        ServerPlayer owner = onlineOwner(from.getServer(), stack);
        if (owner == null || !safe(owner)) {
            waitFor(from.getServer(), stack);
            return;
        }
        ServerLevel level = (ServerLevel) owner.level();
        Vec3 at = hoverSpot(owner);
        MusicDiscEntity disc = new MusicDiscEntity(level, owner, stack, 0, true, true);
        level.addFreshEntity(disc);
        disc.hoverAt(owner, at);
        CosmicPortal.boom(level, at);
    }

    /// Where a disc brought before its owner hangs.
    public static Vec3 hoverSpot(ServerPlayer owner) {
        return owner.getEyePosition().add(owner.getLookAngle().scale(HOVER_AHEAD)).subtract(0.0, MusicDiscEntity.RENDER_HEIGHT, 0.0);
    }

    /// The disc comes out of a cosmic portal by its owner and flies to them.
    public static void arrive(ServerPlayer owner, ItemStack stack) {
        arrive(owner, stack, arrivalSpot(owner));
    }

    /// Where a disc comes out by its owner: a few blocks from their eyes, a random way round.
    public static Vec3 arrivalSpot(ServerPlayer owner) {
        double angle = owner.getRandom().nextDouble() * Math.PI * 2.0;
        return owner.getEyePosition().add(Math.cos(angle) * 3.0, 1.0, Math.sin(angle) * 3.0);
    }

    public static void arrive(ServerPlayer owner, ItemStack stack, Vec3 at) {
        ServerLevel level = (ServerLevel) owner.level();
        CosmicPortal.boom(level, at);
        MusicDiscEntity disc = new MusicDiscEntity(level, owner, stack, 0, true, true);
        disc.setPos(at.x, at.y, at.z);
        disc.portalArrived();
        level.addFreshEntity(disc);
    }

    private static void waitFor(MinecraftServer server, ItemStack stack) {
        load(server);
        UUID id = discId(stack);
        if (id != null && TRACKS.remove(id) != null) tracksDirty = true;
        UUID owner = owner(stack);
        if (owner == null) return;
        WAITING.computeIfAbsent(owner, k -> new ArrayList<>()).add(stack.copy());
        save(server);
    }

    /// Sends a new Cosmic Disc to the End at pos. Nothing is generated for it now: it is put down as that chunk is
    /// populated by world generation, or, if the chunk was made already, right away (loading it from disk).
    public static void defer(MinecraftServer server, ServerLevel end, net.minecraft.core.BlockPos pos, ItemStack stack) {
        load(server);
        Pending pending = new Pending(pos.immutable(), stack.copy());
        int cx = pos.getX() >> 4, cz = pos.getZ() >> 4;
        net.minecraft.world.level.ChunkPos chunk = new net.minecraft.world.level.ChunkPos(cx, cz);
        if (end.hasChunk(cx, cz)) {
            place(end, pending.pos(), pending.stack());
            return;
        }
        PENDING.add(pending);
        UUID id = discId(stack);
        if (id != null) TRACKS.put(id, new Track(null, null, net.minecraft.core.GlobalPos.of(net.minecraft.world.level.Level.END, pending.pos()), pending.stack()));
        save(server);
        end.getChunkSource().chunkMap.read(chunk).thenAcceptAsync(saved -> {
            // Already generated (saved complete): loaded and put down now; otherwise world generation does it
            if (saved.isEmpty() || !String.valueOf(saved.get().get("Status")).contains("full")) return;
            if (!PENDING.remove(pending)) return;
            end.getChunk(cx, cz);
            place(end, pending.pos(), pending.stack());
            save(server);
        }, server);
    }

    /// As world generation populates a chunk of the End: puts down any new Cosmic Disc bound for it.
    public static void populate(net.minecraft.world.level.WorldGenLevel level, net.minecraft.world.level.chunk.ChunkAccess chunk) {
        if (PENDING.isEmpty() || level.getLevel().dimension() != net.minecraft.world.level.Level.END) return;
        net.minecraft.world.level.ChunkPos at = chunk.getPos();
        List<Pending> here = new ArrayList<>();
        synchronized (PENDING) {
            for (java.util.Iterator<Pending> it = PENDING.iterator(); it.hasNext(); ) {
                Pending pending = it.next();
                if (at.equals(new net.minecraft.world.level.ChunkPos(pending.pos().getX() >> 4, pending.pos().getZ() >> 4))) {
                    here.add(pending);
                    it.remove();
                }
            }
        }
        if (here.isEmpty()) return;
        for (Pending pending : here) place(level, pending.pos(), pending.stack());
        MinecraftServer server = level.getLevel().getServer();
        server.execute(() -> save(server));
    }

    /// Every second for each player: any disc waiting for them comes back once they are somewhere safe.
    public static void tickPlayer(ServerPlayer player) {
        if (player.tickCount % 20 != 0) return;
        MinecraftServer server = player.level().getServer();
        if (server == null) return;
        load(server);
        tickCompasses(player);
        if (tracksDirty && player.tickCount % 200 == 0) save(server);
        List<ItemStack> waiting = WAITING.get(player.getUUID());
        if (waiting == null || waiting.isEmpty() || !safe(player)) return;
        WAITING.remove(player.getUUID());
        save(server);
        for (ItemStack stack : waiting) arrive(player, stack);
    }

    private static Path file(MinecraftServer server) {
        return server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve(FILE);
    }

    private static final Codec<List<ItemStack>> STACKS = ItemStack.CODEC.listOf();

    private static void load(MinecraftServer server) {
        if (loadedFor == server) return;
        loadedFor = server;
        WAITING.clear();
        CLAIMED.clear();
        PENDING.clear();
        GONE.clear();
        TRACKS.clear();
        Path file = file(server);
        if (!Files.isRegularFile(file)) return;
        try {
            CompoundTag tag = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
            var ops = server.registryAccess().createSerializationContext(NbtOps.INSTANCE);
            //? if >=1.21.5 {
            /*for (String key : tag.keySet()) {
            *///?} else {
            for (String key : tag.getAllKeys()) {
            //?}
                if (key.equals("claimed") || key.equals("pending") || key.equals("gone") || key.equals("tracks")) continue;
                Tag list = tag.get(key);
                if (list == null) continue;
                STACKS.parse(ops, list).result().ifPresent(stacks -> WAITING.put(UUID.fromString(key), new ArrayList<>(stacks)));
            }
            if (tag.get("claimed") instanceof CompoundTag claimed) {
                //? if >=1.21.5 {
                /*for (String key : claimed.keySet()) {
                    claimed.getString(key).ifPresent(disc -> CLAIMED.put(UUID.fromString(key), UUID.fromString(disc)));
                }
                *///?} else {
                for (String key : claimed.getAllKeys()) CLAIMED.put(UUID.fromString(key), UUID.fromString(claimed.getString(key)));
                //?}
            }
            if (tag.get("tracks") instanceof net.minecraft.nbt.ListTag tracks) {
                for (Tag entry : tracks) {
                    if (!(entry instanceof CompoundTag one) || !(one.get("disc") instanceof net.minecraft.nbt.IntArrayTag disc)) continue;
                    Tag pos = one.get("pos");
                    Tag stack = one.get("stack");
                    if (pos == null || stack == null) continue;
                    UUID entity = one.get("entity") instanceof net.minecraft.nbt.IntArrayTag e ? net.minecraft.core.UUIDUtil.uuidFromIntArray(e.getAsIntArray()) : null;
                    var where = net.minecraft.core.GlobalPos.CODEC.parse(ops, pos).result();
                    var item = ItemStack.CODEC.parse(ops, stack).result();
                    if (where.isPresent() && item.isPresent()) {
                        TRACKS.put(net.minecraft.core.UUIDUtil.uuidFromIntArray(disc.getAsIntArray()), new Track(entity, null, where.get(), item.get()));
                    }
                }
            }
            if (tag.get("gone") instanceof net.minecraft.nbt.ListTag gone) {
                for (Tag entry : gone) {
                    if (entry instanceof net.minecraft.nbt.IntArrayTag ints && ints.size() == 4) GONE.add(net.minecraft.core.UUIDUtil.uuidFromIntArray(ints.getAsIntArray()));
                }
            }
            if (tag.get("pending") instanceof net.minecraft.nbt.ListTag pending) {
                for (Tag entry : pending) {
                    if (!(entry instanceof CompoundTag one) || !(one.get("pos") instanceof net.minecraft.nbt.IntArrayTag pos) || pos.size() != 3) continue;
                    Tag stack = one.get("stack");
                    if (stack == null) continue;
                    int[] xyz = pos.getAsIntArray();
                    ItemStack.CODEC.parse(ops, stack).result().ifPresent(item -> PENDING.add(new Pending(
                            new net.minecraft.core.BlockPos(xyz[0], xyz[1], xyz[2]), item)));
                }
            }
        } catch (Exception e) {
            me.gv0id.arbalests.Arbalests.LOGGER.warn("Couldn't read the waiting Cosmic Discs", e);
        }
    }

    private static void save(MinecraftServer server) {
        CompoundTag tag = new CompoundTag();
        var ops = server.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        WAITING.forEach((owner, stacks) -> {
            if (!stacks.isEmpty()) STACKS.encodeStart(ops, stacks).result().ifPresent(list -> tag.put(owner.toString(), list));
        });
        CompoundTag claimed = new CompoundTag();
        CLAIMED.forEach((owner, disc) -> claimed.putString(owner.toString(), disc.toString()));
        tag.put("claimed", claimed);
        net.minecraft.nbt.ListTag pending = new net.minecraft.nbt.ListTag();
        for (Pending one : List.copyOf(PENDING)) {
            CompoundTag entry = new CompoundTag();
            entry.put("pos", new net.minecraft.nbt.IntArrayTag(new int[]{one.pos().getX(), one.pos().getY(), one.pos().getZ()}));
            ItemStack.CODEC.encodeStart(ops, one.stack()).result().ifPresent(stack -> entry.put("stack", stack));
            pending.add(entry);
        }
        tag.put("pending", pending);
        net.minecraft.nbt.ListTag gone = new net.minecraft.nbt.ListTag();
        for (UUID id : GONE) gone.add(new net.minecraft.nbt.IntArrayTag(net.minecraft.core.UUIDUtil.uuidToIntArray(id)));
        tag.put("gone", gone);
        net.minecraft.nbt.ListTag tracks = new net.minecraft.nbt.ListTag();
        TRACKS.forEach((disc, track) -> {
            // (a carried disc isn't kept: it is found again in its carrier's inventory)
            if (track.holder() != null) return;
            CompoundTag entry = new CompoundTag();
            entry.put("disc", new net.minecraft.nbt.IntArrayTag(net.minecraft.core.UUIDUtil.uuidToIntArray(disc)));
            if (track.entity() != null) entry.put("entity", new net.minecraft.nbt.IntArrayTag(net.minecraft.core.UUIDUtil.uuidToIntArray(track.entity())));
            net.minecraft.core.GlobalPos.CODEC.encodeStart(ops, track.pos()).result().ifPresent(pos -> entry.put("pos", pos));
            ItemStack.CODEC.encodeStart(ops, track.stack()).result().ifPresent(stack -> entry.put("stack", stack));
            tracks.add(entry);
        });
        tag.put("tracks", tracks);
        tracksDirty = false;
        try {
            NbtIo.writeCompressed(tag, file(server));
        } catch (Exception e) {
            me.gv0id.arbalests.Arbalests.LOGGER.warn("Couldn't save the waiting Cosmic Discs", e);
        }
    }
}
