package me.gv0id.arbalests.mixin.client;

import org.spongepowered.asm.mixin.Mixin;

//? if >=1.21.6 {
/*import org.spongepowered.asm.mixin.gen.Accessor;

/// What the screen is put together from, for the claim's soft circles (see ClaimOverlay).
//? if >=26.1 {
/^@Mixin(net.minecraft.client.gui.GuiGraphicsExtractor.class)
^///?} else {
@Mixin(net.minecraft.client.gui.GuiGraphics.class)
//?}
public interface GuiStateAccessor {
    @Accessor("guiRenderState")
    //? if >=26.1 {
    /^net.minecraft.client.renderer.state.gui.GuiRenderState arbalests$state();
    ^///?} else {
    net.minecraft.client.gui.render.state.GuiRenderState arbalests$state();
    //?}
}
*///?} else {
/// (only needed from 1.21.6 on)
@Mixin(net.minecraft.client.Minecraft.class)
public interface GuiStateAccessor {
}
//?}
