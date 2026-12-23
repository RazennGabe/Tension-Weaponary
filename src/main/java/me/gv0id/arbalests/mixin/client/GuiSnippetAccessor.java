package me.gv0id.arbalests.mixin.client;

import org.spongepowered.asm.mixin.Mixin;

//? if >=1.21.5 && <26.4 {
/*import org.spongepowered.asm.mixin.gen.Accessor;

/// What vanilla's flat GUI pipelines are built from, for the claim's colour filter (see ClaimOverlay).
@Mixin(net.minecraft.client.renderer.RenderPipelines.class)
public interface GuiSnippetAccessor {
    @Accessor("GUI_SNIPPET")
    //? if >=26.3 {
    /^static com.mojang.renderpearl.api.pipeline.RenderPipeline.Snippet arbalests$guiSnippet() {
    ^///?} else {
    static com.mojang.blaze3d.pipeline.RenderPipeline.Snippet arbalests$guiSnippet() {
    //?}
        throw new AssertionError();
    }
}
*///?} else {
/// (only needed from 1.21.5 to 26.3)
@Mixin(net.minecraft.client.Minecraft.class)
public interface GuiSnippetAccessor {
}
//?}
