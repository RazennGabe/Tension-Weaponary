package me.gv0id.arbalests.mixin;

import me.gv0id.arbalests.command.PedestalCommand;
import net.minecraft.commands.Commands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/// The mod's commands, added with the vanilla ones (the same way on every loader).
@Mixin(Commands.class)
public class CommandsMixin {
    //? if >=26.4 {
    /*@Inject(method = "registerVanillaCommands", at = @At("TAIL"))
    private static void arbalests$commands(com.mojang.brigadier.CommandDispatcher<net.minecraft.commands.CommandSourceStack> dispatcher,
                                           Commands.CommandSelection selection, net.minecraft.commands.CommandBuildContext context, CallbackInfo ci) {
        PedestalCommand.register(dispatcher);
    }
    *///?} else {
    @Inject(method = "<init>", at = @At("TAIL"))
    private void arbalests$commands(CallbackInfo ci) {
        PedestalCommand.register(((Commands) (Object) this).getDispatcher());
    }
    //?}
}
