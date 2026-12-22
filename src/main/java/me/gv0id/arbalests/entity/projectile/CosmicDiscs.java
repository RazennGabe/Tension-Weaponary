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
        cosmic.set(ModDataComponentTypes.COSMIC_OWNER, new CosmicOwner(maker.getUUID(), maker.getName().getString()));
        cosmic.set(DataComponents.ITEM_NAME, Component.translatable("item.arbalests.cosmic_disc"));
        cosmic.set(DataComponents.RARITY, Rarity.EPIC);
        return cosmic;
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

    /// The disc comes out of a cosmic portal by its owner and flies to them.
    public static void arrive(ServerPlayer owner, ItemStack stack) {
        ServerLevel level = (ServerLevel) owner.level();
        double angle = level.getRandom().nextDouble() * Math.PI * 2.0;
        Vec3 at = owner.getEyePosition().add(Math.cos(angle) * 3.0, 1.0, Math.sin(angle) * 3.0);
        CosmicPortal.boom(level, at);
        MusicDiscEntity disc = new MusicDiscEntity(level, owner, stack, 0, true, true);
        disc.setPos(at.x, at.y, at.z);
        disc.portalArrived();
        level.addFreshEntity(disc);
    }

    private static void waitFor(MinecraftServer server, ItemStack stack) {
        load(server);
        UUID owner = owner(stack);
        if (owner == null) return;
        WAITING.computeIfAbsent(owner, k -> new ArrayList<>()).add(stack.copy());
        save(server);
    }

    /// Every second for each player: any disc waiting for them comes back once they are somewhere safe.
    public static void tickPlayer(ServerPlayer player) {
        if (player.tickCount % 20 != 0) return;
        MinecraftServer server = player.level().getServer();
        if (server == null) return;
        load(server);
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
                Tag list = tag.get(key);
                if (list == null) continue;
                STACKS.parse(ops, list).result().ifPresent(stacks -> WAITING.put(UUID.fromString(key), new ArrayList<>(stacks)));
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
        try {
            NbtIo.writeCompressed(tag, file(server));
        } catch (Exception e) {
            me.gv0id.arbalests.Arbalests.LOGGER.warn("Couldn't save the waiting Cosmic Discs", e);
        }
    }
}
