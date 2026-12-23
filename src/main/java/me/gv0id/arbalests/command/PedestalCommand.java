package me.gv0id.arbalests.command;

import com.mojang.brigadier.CommandDispatcher;
import me.gv0id.arbalests.entity.projectile.CosmicDiscs;
import me.gv0id.arbalests.item.ModItems;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/// /arbalests pedestal: makes the player a new True Cosmic Disc waiting on its pedestal out on one of the End's big
/// islands, as one made by blowing up an end crystal would, gives them its Cosmic Compass, and tells them where it is
/// (click to go there). For trying the pedestal and the claim out.
/// /arbalests cutscene [x y z]: plays all of a claim there (or where it is run), for show: nothing is made or given.
public final class PedestalCommand {
    /// How far out in the End the pedestal goes (blocks from the middle: among the outer islands).
    private static final double NEAREST = 1200.0;
    private static final double FURTHEST = 1600.0;

    private PedestalCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("arbalests")
                //? if >=1.21.11 {
                /*.requires(Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)))
                *///?} else {
                .requires(source -> source.hasPermission(2))
                //?}
                .then(Commands.literal("pedestal").executes(context -> pedestal(context.getSource().getPlayerOrException())))
                .then(Commands.literal("cutscene").executes(context -> cutscene(context.getSource(), context.getSource().getPosition()))
                        .then(Commands.argument("pos", net.minecraft.commands.arguments.coordinates.Vec3Argument.vec3())
                                .executes(context -> cutscene(context.getSource(), net.minecraft.commands.arguments.coordinates.Vec3Argument.getVec3(context, "pos"))))));
    }

    private static int cutscene(CommandSourceStack source, net.minecraft.world.phys.Vec3 pos) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerLevel level = source.getLevel();
        if (!Level.isInSpawnableBounds(BlockPos.containing(pos))) {
            source.sendFailure(Component.literal("That is outside the world."));
            return 0;
        }
        me.gv0id.arbalests.entity.projectile.MusicDiscEntity.show(level, pos, source.getPlayerOrException());
        source.sendSuccess(() -> Component.literal(String.format(java.util.Locale.ROOT, "Playing the claim at %.1f %.1f %.1f", pos.x, pos.y, pos.z)), false);
        return 1;
    }

    private static int pedestal(ServerPlayer player) {
        ServerLevel end = player.level().getServer().getLevel(Level.END);
        if (end == null) {
            player.sendSystemMessage(Component.literal("There is no End on this server."));
            return 0;
        }
        ItemStack disc = CosmicDiscs.make(new ItemStack(ModItems.COPPER_DISC), player);
        // Its compass: a recovery compass (theirs if they carry one, else a new one) bound to it
        int slot = CosmicDiscs.recoveryCompass(player);
        if (slot < 0) {
            if (!player.getInventory().add(new ItemStack(Items.RECOVERY_COMPASS))) {
                player.sendSystemMessage(Component.literal("No room for the compass."));
                return 0;
            }
            slot = CosmicDiscs.recoveryCompass(player);
        }
        double angle = player.getRandom().nextDouble() * Math.PI * 2.0;
        double out = NEAREST + player.getRandom().nextDouble() * (FURTHEST - NEAREST);
        BlockPos spot = CosmicDiscs.onBigIsland(end, BlockPos.containing(Math.cos(angle) * out, 64.0, Math.sin(angle) * out));
        CosmicDiscs.bindCompass(player, slot, spot, disc);
        CosmicDiscs.defer(player.level().getServer(), end, spot, disc);
        String tp = "/execute in minecraft:the_end run tp @s " + spot.getX() + " " + (spot.getY() + 3) + " " + spot.getZ();
        //? if >=1.21.5 {
        /*ClickEvent click = new ClickEvent.RunCommand(tp);
        *///?} else {
        ClickEvent click = new ClickEvent(ClickEvent.Action.RUN_COMMAND, tp);
        //?}
        player.sendSystemMessage(Component.literal("Pedestal made in the End at " + spot.getX() + " " + spot.getY() + " " + spot.getZ() + " ")
                .append(Component.literal("[Teleport]").withStyle(Style.EMPTY.withClickEvent(click).withUnderlined(true)
                        .withColor(net.minecraft.ChatFormatting.LIGHT_PURPLE))));
        return 1;
    }
}
